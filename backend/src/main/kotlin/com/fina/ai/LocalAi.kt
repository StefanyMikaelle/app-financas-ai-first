package com.fina.ai

import com.fina.common.capitalize
import com.fina.common.parseAmount
import com.fina.common.rx
import com.fina.common.toMoney
import com.fina.finance.Categories
import com.fina.finance.ReceiptItemDto
import com.fina.finance.TransactionType
import java.math.BigDecimal
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.min

/** Offline extraction used when no AI provider key is configured (and in tests). */
object LocalAi {
    private val NUMBER_WORDS = mapOf(
        "um" to 1, "uma" to 1, "dois" to 2, "duas" to 2, "tres" to 3, "três" to 3, "quatro" to 4, "cinco" to 5,
        "seis" to 6, "sete" to 7, "oito" to 8, "nove" to 9, "dez" to 10, "onze" to 11, "doze" to 12, "quinze" to 15,
        "vinte" to 20, "trinta" to 30, "quarenta" to 40, "cinquenta" to 50, "sessenta" to 60, "setenta" to 70,
        "oitenta" to 80, "noventa" to 90, "cem" to 100, "cento" to 100, "duzentos" to 200, "trezentos" to 300,
        "quatrocentos" to 400, "quinhentos" to 500, "seiscentos" to 600, "setecentos" to 700, "oitocentos" to 800,
        "novecentos" to 900,
    )

    private const val NUM = "(\\d+(?:[.,]\\d{3})*(?:[.,]\\d{1,2})?)"
    private val AMOUNT = rx("(r\\$\\s*)?$NUM\\s*(mil\\b)?\\s*(reais|real|conto|contos|pila)?")
    private val INSTALLMENT = rx("em\\s+(\\d{1,2})\\s*(?:x|vezes|parcelas)(?:\\s+de\\s+(?:r\\$\\s*)?$NUM\\s*(mil\\b)?\\s*(?:reais|real)?)?")

    private fun extractAmount(text: String): Double {
        val installment = INSTALLMENT.find(text)
        val withoutDates = text
            .replace(INSTALLMENT, " ")
            .replace(rx("\\bdia\\s+\\d{1,2}\\b"), " ")
            .replace(rx("\\b\\d{1,2}/\\d{1,2}(?:/\\d{2,4})?\\b"), " ")
        val matches = AMOUNT.findAll(withoutDates).filter { it.groupValues[2].isNotEmpty() }.toList()
        fun value(m: MatchResult) = (parseAmount(m.groupValues[2]) ?: 0.0) * (if (m.groupValues[3].isNotEmpty()) 1000 else 1)
        matches.firstOrNull { it.groupValues[1].isNotEmpty() || it.groupValues[3].isNotEmpty() || it.groupValues[4].isNotEmpty() }
            ?.let { return value(it) }
        if (installment != null && installment.groupValues[2].isNotEmpty()) {
            val per = (parseAmount(installment.groupValues[2]) ?: 0.0) * (if (installment.groupValues[3].isNotEmpty()) 1000 else 1)
            return Math.round(installment.groupValues[1].toInt() * per * 100) / 100.0
        }
        matches.firstOrNull()?.let { return value(it) }
        return spelledAmount(withoutDates)
    }

    private fun spelledAmount(text: String): Double {
        var total = 0
        var current = 0
        var started = false
        for (word in text.split(Regex("\\s+"))) {
            val n = NUMBER_WORDS[word]
            when {
                n != null -> { current += n; started = true }
                word == "mil" -> { total += (if (current == 0) 1 else current) * 1000; current = 0; started = true }
                word == "e" && started -> continue
                started -> break
            }
        }
        return (total + current).toDouble()
    }

    fun parseSpokenTransaction(input: String, today: LocalDate): SpokenTransaction {
        val text = input.lowercase().trim()
        val type = if (rx("\\b(recebi|ganhei|entrou|caiu|salário|salario|me pagaram|vendi)\\b").containsMatchIn(text)) {
            TransactionType.ENTRADA
        } else {
            TransactionType.SAIDA
        }
        val amount = extractAmount(text)

        val date = when {
            rx("\\banteontem\\b").containsMatchIn(text) -> today.minusDays(2)
            rx("\\bontem\\b").containsMatchIn(text) -> today.minusDays(1)
            else -> rx("\\bdia\\s+(\\d{1,2})\\b").find(text)?.let { m ->
                val day = m.groupValues[1].toInt().coerceAtLeast(1)
                val candidate = today.withDayOfMonth(min(day, today.lengthOfMonth()))
                if (candidate.isAfter(today)) today.minusMonths(1).let { it.withDayOfMonth(min(day, it.lengthOfMonth())) } else candidate
            } ?: today
        }

        val installments = rx("em\\s+(\\d{1,2})\\s*(?:x|vezes|parcelas)").find(text)?.groupValues?.get(1)?.toInt()?.takeIf { it > 0 }

        val cleaned = text
            .replace(INSTALLMENT, " ")
            .replace(rx("\\b(anteontem|ontem|hoje|dia\\s+\\d{1,2})\\b"), " ")
            .replace(rx("r?\\$?\\s*\\d+(?:[.,]\\d+)*(?![\\p{L}\\d])\\s*(mil)?\\s*(reais|real|conto|contos|pila)?"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        val subject = rx("\\b(?:no|na|nos|nas|em|com|de|do|da|pro|pra|para)\\s+(.+)$").find(cleaned)?.groupValues?.get(1)
        val description = capitalize(
            (subject ?: cleaned.replace(rx("\\b(gastei|paguei|comprei|recebi|ganhei)\\b"), ""))
                .trim()
                .replace(rx("^(o|a|os|as|um|uma)\\s+"), "")
                .trim()
                .ifEmpty { if (type == TransactionType.ENTRADA) "Entrada" else "Gasto" },
        )

        return SpokenTransaction(
            type = type,
            amount = amount.toMoney(),
            date = date,
            description = description,
            categoryId = Categories.suggest(text, type),
            installments = installments,
            confidence = if (amount > 0) 0.7 else 0.3,
        )
    }

    private val UNIT_ALIASES = mapOf(
        "kg" to "kg", "kilo" to "kg", "kilos" to "kg", "quilo" to "kg", "quilos" to "kg", "g" to "g", "gramas" to "g",
        "l" to "L", "litro" to "L", "litros" to "L", "ml" to "ml", "un" to "un", "unidade" to "un", "unidades" to "un",
        "pacote" to "pct", "pacotes" to "pct", "pct" to "pct", "caixa" to "cx", "caixas" to "cx", "cx" to "cx",
        "lata" to "lata", "latas" to "lata", "duzia" to "dz", "dúzia" to "dz", "duzias" to "dz", "dúzias" to "dz",
        "garrafa" to "garrafa", "garrafas" to "garrafa",
    )

    fun parseShoppingList(input: String): ShoppingListExtraction {
        val parts = input
            .replace(Regex("^\\s*(lista( de compras)?|comprar|preciso comprar)\\s*:?", RegexOption.IGNORE_CASE), "")
            .split(Regex("\\n|(?<!\\d),|,(?!\\d)|;|\\s+e\\s+|\\s+mais\\s+", RegexOption.IGNORE_CASE))
            .map { it.replace(Regex("^\\s*(?:[-*•]|\\d+[.)])\\s*"), "").trim() }
            .filter { it.isNotEmpty() }

        val items = parts.map { part ->
            val tokens = part.lowercase().split(Regex("\\s+")).toMutableList()
            var quantity = 1.0
            var unit: String? = null
            val numeric = Regex("^(\\d+(?:[.,]\\d+)?)([a-z]+)?$").find(tokens.first())
            val word = NUMBER_WORDS[tokens.first()]
            if (numeric != null) {
                quantity = parseAmount(numeric.groupValues[1])?.takeIf { it > 0 } ?: 1.0
                tokens.removeAt(0)
                unit = UNIT_ALIASES[numeric.groupValues[2]]
            } else if (word != null) {
                quantity = word.toDouble()
                tokens.removeAt(0)
            }
            if (unit == null && tokens.isNotEmpty() && tokens.first() in UNIT_ALIASES) unit = UNIT_ALIASES[tokens.removeAt(0)]
            if (tokens.firstOrNull() == "de") tokens.removeAt(0)
            ParsedShoppingItem(capitalize(tokens.joinToString(" ").trim().ifEmpty { part }), quantity, unit)
        }
        return ShoppingListExtraction(items)
    }

    private fun item(name: String, quantity: Double, unitPrice: String, total: String) =
        ReceiptItemDto(name, quantity, BigDecimal(unitPrice), BigDecimal(total))

    private val sampleIndex = AtomicInteger()

    fun sampleReceipt(today: LocalDate): ReceiptExtraction {
        val samples = listOf(
            ReceiptExtraction(
                TransactionType.SAIDA, "Supermercado Bom Preço", "Compras do mercado", today, BigDecimal("187.40"), "mercado",
                "Cartão de débito", null,
                listOf(
                    item("Arroz 5kg", 1.0, "27.90", "27.90"), item("Leite integral", 6.0, "5.49", "32.94"),
                    item("Café 500g", 2.0, "18.90", "37.80"), item("Sabão em pó", 1.0, "24.90", "24.90"),
                    item("Frango kg", 2.5, "15.98", "39.95"), item("Banana kg", 1.6, "6.50", "10.40"),
                    item("Pão de forma", 1.0, "13.51", "13.51"),
                ),
                0.55,
            ),
            ReceiptExtraction(
                TransactionType.SAIDA, "Drogaria São Paulo", "Farmácia", today, BigDecimal("64.80"), "saude", "Pix", null,
                listOf(item("Dipirona 500mg", 1.0, "12.90", "12.90"), item("Protetor solar", 1.0, "51.90", "51.90")),
                0.55,
            ),
            ReceiptExtraction(
                TransactionType.SAIDA, "Restaurante Sabor Caseiro", "Almoço", today, BigDecimal("42.50"), "alimentacao",
                "Cartão de crédito", null,
                listOf(item("Prato executivo", 1.0, "34.50", "34.50"), item("Suco natural", 1.0, "8.00", "8.00")),
                0.55,
            ),
        )
        return samples[Math.floorMod(sampleIndex.getAndIncrement(), samples.size)]
    }

    fun sampleInvoice(today: LocalDate) = InvoiceExtraction(
        issuer = "Cartão Exemplo",
        dueDate = today.plusDays(10),
        confidence = 0.55,
        transactions = listOf(
            InvoiceLine(today.minusDays(20), "NETFLIX.COM", BigDecimal("39.90"), "assinaturas", null),
            InvoiceLine(today.minusDays(15), "UBER *TRIP", BigDecimal("23.70"), "transporte", null),
            InvoiceLine(today.minusDays(12), "MAGALU PARC 03/10", BigDecimal("149.90"), "compras", InvoiceInstallment(3, 10)),
            InvoiceLine(today.minusDays(8), "IFOOD *RESTAURANTE", BigDecimal("56.40"), "alimentacao", null),
            InvoiceLine(today.minusDays(3), "POSTO IPIRANGA", BigDecimal("180.00"), "transporte", null),
        ),
    )

    const val SAMPLE_HANDWRITTEN_LIST = "arroz, 2 litros de leite, café, 1 kg de feijão, sabão em pó, 12 ovos"

    fun run(task: AiTask, text: String?, today: LocalDate): Any = when (task) {
        AiTask.RECEIPT -> sampleReceipt(today)
        AiTask.INVOICE -> sampleInvoice(today)
        AiTask.SPOKEN_TRANSACTION -> parseSpokenTransaction(text.orEmpty(), today)
        AiTask.SHOPPING_LIST -> parseShoppingList(text?.takeIf { it.isNotBlank() } ?: SAMPLE_HANDWRITTEN_LIST)
    }
}
