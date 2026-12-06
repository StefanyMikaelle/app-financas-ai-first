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
/** Fuso do aparelho, para "hoje" e "mês atual". */
val ZONE: ZoneId get() = ZoneId.systemDefault()
private val currency = NumberFormat.getCurrencyInstance(PT_BR)
val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val monthFormat = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", PT_BR)
private val shortMonthFormat = DateTimeFormatter.ofPattern("MMM/yy", PT_BR)

fun today(): LocalDate = LocalDate.now(ZONE)
fun currentMonth(): YearMonth = YearMonth.now(ZONE)

fun brl(value: Double): String = currency.format(value).replace('\u00a0', ' ')
fun formatDate(iso: String): String = runCatching { LocalDate.parse(iso.take(10)).format(DATE_FORMAT) }.getOrDefault(iso)
fun monthLabel(month: YearMonth): String = month.format(monthFormat).replaceFirstChar { it.uppercase(PT_BR) }
fun shortMonthLabel(month: YearMonth): String = month.format(shortMonthFormat)
fun monthInitials(month: YearMonth): String = month.format(DateTimeFormatter.ofPattern("MMM", PT_BR)).take(3)

private val PLAIN_AMOUNT = Regex("^\\d+([.,]\\d{1,2})?$")
private val BR_GROUPED = Regex("^[1-9]\\d{0,2}(\\.\\d{3})+(,\\d{1,2})?$")
private val US_GROUPED = Regex("^[1-9]\\d{0,2}(,\\d{3})+\\.\\d{1,2}$")

/**
 * Aceita "45,9", "45.90", "1500", "1.500,90" e "1,234.56" (com ou sem "R$").
 * Qualquer outro formato (negativo, separador sobrando, 3+ casas) é rejeitado com null para não salvar um valor errado.
 */
fun parseAmount(text: String): Double? {
    val cleaned = text.replace(Regex("[\\s\u00A0\u202F]"), "").removePrefix("R$")
    val normalized = when {
        PLAIN_AMOUNT.matches(cleaned) -> cleaned.replace(',', '.')
        BR_GROUPED.matches(cleaned) -> cleaned.replace(".", "").replace(',', '.')
        US_GROUPED.matches(cleaned) -> cleaned.replace(",", "")
        else -> return null
    }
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
