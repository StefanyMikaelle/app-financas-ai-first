package com.fina.app.ui

import androidx.compose.ui.graphics.Color
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

val PT_BR: Locale = Locale.forLanguageTag("pt-BR")
private val currency = NumberFormat.getCurrencyInstance(PT_BR)
private val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val monthFormat = DateTimeFormatter.ofPattern("MMM/yy", PT_BR)

fun formatQty(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString().replace('.', ',')

fun brl(value: Double): String = currency.format(value).replace('\u00a0', ' ')
fun formatDate(iso: String): String = runCatching { LocalDate.parse(iso.take(10)).format(dateFormat) }.getOrDefault(iso)
fun monthLabel(key: String): String = runCatching { YearMonth.parse(key).format(monthFormat) }.getOrDefault(key)

/** "1.500,90", "45.90" or "45,9" → number. */
fun parseAmount(text: String): Double? {
    val cleaned = text.replace(Regex("[^\\d,.]"), "")
    if (cleaned.isEmpty()) return null
    val brazilian = cleaned.contains(',') || Regex("^[1-9]\\d{0,2}(\\.\\d{3})+$").matches(cleaned)
    return (if (brazilian) cleaned.replace(".", "").replaceFirst(',', '.') else cleaned).toDoubleOrNull()
}

data class CategoryUi(val id: String, val label: String, val color: Color, val income: Boolean)

object CategoriesUi {
    val all = listOf(
        CategoryUi("mercado", "Mercado", Color(0xFF16A34A), false),
        CategoryUi("alimentacao", "Alimentação", Color(0xFFF97316), false),
        CategoryUi("transporte", "Transporte", Color(0xFF0EA5E9), false),
        CategoryUi("moradia", "Moradia", Color(0xFF8B5CF6), false),
        CategoryUi("saude", "Saúde", Color(0xFFEF4444), false),
        CategoryUi("educacao", "Educação", Color(0xFFEAB308), false),
        CategoryUi("lazer", "Lazer", Color(0xFFEC4899), false),
        CategoryUi("assinaturas", "Assinaturas", Color(0xFF6366F1), false),
        CategoryUi("compras", "Compras", Color(0xFF14B8A6), false),
        CategoryUi("outros", "Outros", Color(0xFF64748B), false),
        CategoryUi("salario", "Salário", Color(0xFF22C55E), true),
        CategoryUi("outras_entradas", "Outras entradas", Color(0xFF10B981), true),
    )
    private val byId = all.associateBy { it.id }
    fun of(id: String) = byId[id] ?: all[9]
    fun forType(type: String) = all.filter { it.income == (type == "ENTRADA") }
}
