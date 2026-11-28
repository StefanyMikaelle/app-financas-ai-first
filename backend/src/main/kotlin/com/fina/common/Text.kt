package com.fina.common

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.Normalizer
import java.text.NumberFormat
import java.util.Locale

val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

/** Regex with Unicode-aware \b, \w and \s (accented Portuguese words, non-breaking spaces). */
fun rx(pattern: String) = Regex("(?U)$pattern")

fun normalizeText(text: String): String =
    Normalizer.normalize(text.lowercase(PT_BR), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

fun capitalize(text: String) = text.replaceFirstChar { it.titlecase(PT_BR) }

/** Parses Brazilian and plain amounts: "1.500" → 1500, "1.500,90" → 1500.9, "45.90" → 45.9. */
fun parseAmount(text: String): Double? {
    val cleaned = text.replace(Regex("[^\\d,.-]"), "")
    if (cleaned.isEmpty()) return null
    val brazilian = cleaned.contains(',') || Regex("^-?[1-9]\\d{0,2}(\\.\\d{3})+$").matches(cleaned)
    val normalized = if (brazilian) cleaned.replace(".", "").replaceFirst(',', '.') else cleaned
    return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
}

fun Double.toMoney(): BigDecimal = BigDecimal.valueOf(this).setScale(2, RoundingMode.HALF_UP)

fun BigDecimal.toMoney(): BigDecimal = setScale(2, RoundingMode.HALF_UP)

fun round2(value: Double) = Math.round(value * 100) / 100.0

fun formatBRL(value: Double): String = NumberFormat.getCurrencyInstance(PT_BR).format(value).replace('\u00a0', ' ')
