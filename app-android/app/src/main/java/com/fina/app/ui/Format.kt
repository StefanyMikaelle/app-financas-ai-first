package com.fina.app.ui

import androidx.compose.ui.graphics.Color
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

val PT_BR: Locale = Locale.forLanguageTag("pt-BR")
/** Mesmo fuso do relógio da API (UseCaseConfig), para "hoje" e "mês atual" baterem com o backend. */
val SAO_PAULO: ZoneId = ZoneId.of("America/Sao_Paulo")
private val currency = NumberFormat.getCurrencyInstance(PT_BR)
private val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val monthFormat = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", PT_BR)
private val shortMonthFormat = DateTimeFormatter.ofPattern("MMM/yy", PT_BR)

fun today(): LocalDate = LocalDate.now(SAO_PAULO)
fun currentMonth(): YearMonth = YearMonth.now(SAO_PAULO)

fun brl(value: Double): String = currency.format(value).replace('\u00a0', ' ')
fun formatDate(iso: String): String = runCatching { LocalDate.parse(iso.take(10)).format(dateFormat) }.getOrDefault(iso)
fun monthLabel(month: YearMonth): String = month.format(monthFormat).replaceFirstChar { it.uppercase(PT_BR) }
fun shortMonthLabel(month: YearMonth): String = month.format(shortMonthFormat)

/**
 * "1.500,90", "1,234.56", "45.90" ou "45,9" → número com no máximo 2 casas.
 * Com vírgula e ponto juntos, o último é o separador decimal. Negativos e textos com letras são rejeitados (null).
 */
fun parseAmount(text: String): Double? {
    val cleaned = text.replace(Regex("[\\s\u00A0\u202F]"), "").removePrefix("R$").trimEnd('.', ',')
    if (cleaned.isEmpty() || !Regex("^[\\d,.]+$").matches(cleaned)) return null
    val decimal = when {
        cleaned.contains(',') && cleaned.contains('.') -> if (cleaned.lastIndexOf(',') > cleaned.lastIndexOf('.')) ',' else '.'
        cleaned.contains(',') -> ','
        Regex("^[1-9]\\d{0,2}(\\.\\d{3})+$").matches(cleaned) -> null
        else -> '.'
    }
    val thousands = if (decimal == ',') '.' else ','
    val normalized = cleaned.replace(thousands.toString(), "").let { if (decimal == null) it.replace(".", "") else it.replace(decimal, '.') }
    if (normalized.count { it == '.' } > 1) return null
    return normalized.toBigDecimalOrNull()?.setScale(2, RoundingMode.HALF_UP)?.toDouble()
}

fun amountText(value: Double): String = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',')

data class CategoryUi(val id: String, val label: String, val color: Color, val income: Boolean)

/** As 12 categorias do enum Category da API. */
object CategoriesUi {
    val all = listOf(
        CategoryUi("MARKET", "Mercado", Color(0xFF16A34A), false),
        CategoryUi("FOOD", "Alimentação", Color(0xFFF97316), false),
        CategoryUi("TRANSPORT", "Transporte", Color(0xFF0EA5E9), false),
        CategoryUi("HOUSING", "Moradia", Color(0xFF8B5CF6), false),
        CategoryUi("HEALTH", "Saúde", Color(0xFFEF4444), false),
        CategoryUi("EDUCATION", "Educação", Color(0xFFEAB308), false),
        CategoryUi("LEISURE", "Lazer", Color(0xFFEC4899), false),
        CategoryUi("SUBSCRIPTIONS", "Assinaturas", Color(0xFF6366F1), false),
        CategoryUi("SHOPPING", "Compras", Color(0xFF14B8A6), false),
        CategoryUi("OTHER_EXPENSE", "Outros", Color(0xFF64748B), false),
        CategoryUi("SALARY", "Salário", Color(0xFF22C55E), true),
        CategoryUi("OTHER_INCOME", "Outras entradas", Color(0xFF10B981), true),
    )
    private val byId = all.associateBy { it.id }
    fun of(id: String) = byId[id] ?: all[9]
    fun forType(type: String) = all.filter { it.income == (type == "INCOME") }
}
