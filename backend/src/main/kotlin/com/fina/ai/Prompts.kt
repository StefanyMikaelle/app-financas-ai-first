package com.fina.ai

import com.fina.finance.Categories
import java.time.LocalDate

object Prompts {
    private val categoryList = Categories.all.joinToString(", ") { "${it.id} (${it.label}, ${it.type.name.lowercase()})" }

    private val base = """
        Você é o motor de extração do Fina, um app brasileiro de finanças pessoais.
        Responda SOMENTE com um objeto JSON válido, sem markdown. Valores em reais como número (ex.: 1234.56).
        Datas no formato AAAA-MM-DD. Categorias permitidas: $categoryList.
        Nunca inclua números completos de cartão ou CPF no resultado.
    """.trimIndent()

    fun system(task: AiTask, today: LocalDate): String {
        val ctx = "$base\nHoje é $today."
        return when (task) {
            AiTask.RECEIPT -> """
                $ctx
                Leia a imagem de um recibo, cupom fiscal, nota, comprovante Pix ou boleto e retorne:
                {"type":"saida"|"entrada","merchant":string,"description":string,"date":string,"total":number,
                "categoryId":string,"paymentMethod":string?,"installments":number?,"items":[{"name":string,"quantity":number,"unitPrice":number?,"total":number}],
                "confidence":number entre 0 e 1}.
                Use "entrada" apenas se for dinheiro recebido (ex.: Pix recebido). Se a data não estiver legível, use hoje.
            """.trimIndent()
            AiTask.INVOICE -> """
                $ctx
                Leia a imagem de uma fatura de cartão de crédito e retorne todas as compras:
                {"issuer":string?,"dueDate":string?,"transactions":[{"date":string,"description":string,"amount":number,
                "categoryId":string,"installment":{"current":number,"total":number}?}],"confidence":number}.
                Detecte parcelas em formatos como "PARC 03/10", "3/10" ou "03 DE 10". Ignore pagamentos, créditos e encargos.
            """.trimIndent()
            AiTask.SPOKEN_TRANSACTION -> """
                $ctx
                Converta a frase falada pelo usuário em um lançamento:
                {"type":"saida"|"entrada","amount":number,"date":string,"description":string,"categoryId":string,"installments":number?,"confidence":number}.
                Interprete "ontem", "anteontem", "dia 15", "em 3x" etc. A descrição deve ser curta (ex.: "Uber", "Mercado").
            """.trimIndent()
            AiTask.SHOPPING_LIST -> """
                $ctx
                Extraia os itens de uma lista de compras (texto ditado, foto de lista manuscrita ou imagem/print):
                {"items":[{"name":string,"quantity":number,"unit":string?}]}.
                Normalize nomes (ex.: "leite integral"), use quantidade 1 quando não informada e unidades como "kg", "g", "L", "un", "pct", "cx".
            """.trimIndent()
        }
    }
}
