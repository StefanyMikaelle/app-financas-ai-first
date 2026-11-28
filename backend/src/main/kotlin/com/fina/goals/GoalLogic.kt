package com.fina.goals

import com.fina.common.parseAmount
import com.fina.common.rx
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

data class GoalPlan(
    val remaining: Double,
    val days: Long,
    val months: Int,
    val perMonth: Double,
    val perWeek: Double,
    val perDay: Double,
    val progress: Double,
    val done: Boolean,
    val overdue: Boolean,
)

data class Projection(val months: Int, val date: LocalDate)

data class ParsedGoal(val name: String, val targetAmount: Double, val targetDate: LocalDate?)

object GoalLogic {
    private val MONTHS = linkedMapOf(
        "janeiro" to 1, "fevereiro" to 2, "março" to 3, "marco" to 3, "abril" to 4, "maio" to 5, "junho" to 6,
        "julho" to 7, "agosto" to 8, "setembro" to 9, "outubro" to 10, "novembro" to 11, "dezembro" to 12,
    )

    private fun up(v: Double) = ceil(v * 100) / 100

    fun plan(targetAmount: Double, savedAmount: Double, targetDate: LocalDate, today: LocalDate): GoalPlan {
        val remaining = max(0.0, targetAmount - savedAmount)
        val between = ChronoUnit.DAYS.between(today, targetDate)
        val days = max(1L, between)
        val months = max(1.0, days / 30.44)
        val weeks = max(1.0, days / 7.0)
        return GoalPlan(
            remaining = remaining,
            days = days,
            months = ceil(months).toInt(),
            perMonth = up(remaining / months),
            perWeek = up(remaining / weeks),
            perDay = up(remaining / days),
            progress = if (targetAmount > 0) min(1.0, savedAmount / targetAmount) else 0.0,
            done = remaining == 0.0,
            overdue = between < 0 && remaining > 0,
        )
    }

    fun projectCompletion(remaining: Double, monthlySaving: Double, today: LocalDate): Projection? {
        if (monthlySaving <= 0) return null
        val months = ceil(remaining / monthlySaving).toInt()
        return Projection(months, today.plusMonths(months.toLong()))
    }

    /** "Quero comprar um notebook de 4 mil até dezembro" → name, amount, deadline. */
    fun parse(input: String, today: LocalDate): ParsedGoal {
        val text = input.lowercase()
        val monthNames = MONTHS.keys.joinToString("|")
        val amountText = text
            .replace(rx("em\\s+\\d{1,2}\\s+mes\\w*"), " ")
            .replace(rx("\\b(?:$monthNames|até|ate|em)\\s*(?:/|\\s+de\\s+|\\s+)20\\d{2}\\b(?!\\s*(?:reais|mil|k)\\b)"), " ")
            .replace(rx("(?:r\\$\\s*)?\\d+(?:[.,]\\d+)*\\s*(?:mil\\b|k\\b)?\\s*(?:reais)?\\s*(?:por|ao|/)\\s*(?:m[eê]s|semana|dia)"), " ")
        val candidates = rx("(r\\$\\s*)?(\\d+(?:[.,]\\d{3})*(?:[.,]\\d{1,2})?)\\s*(mil\\b|k\\b)?\\s*(reais)?").findAll(amountText).map { m ->
            val g = m.groupValues
            val marked = g[1].isNotEmpty() || g[3].isNotEmpty() || g[4].isNotEmpty()
            marked to (parseAmount(g[2]) ?: 0.0) * (if (g[3].isNotEmpty()) 1000 else 1)
        }.toList()
        val targetAmount = candidates.firstOrNull { it.first }?.second ?: candidates.maxOfOrNull { it.second } ?: 0.0

        var targetDate: LocalDate? = null
        val monthName = MONTHS.keys.firstOrNull { rx("\\b$it\\b").containsMatchIn(text) }
        val year = rx("\\b(20\\d{2})\\b").find(text)?.groupValues?.get(1)?.toInt()
        if (monthName != null) {
            val month = MONTHS.getValue(monthName)
            val y = year ?: if (month <= today.monthValue) today.year + 1 else today.year
            targetDate = LocalDate.of(y, month, 1).withDayOfMonth(LocalDate.of(y, month, 1).lengthOfMonth())
        } else {
            rx("em\\s+(\\d{1,2})\\s+mes").find(text)?.let { targetDate = today.plusMonths(it.groupValues[1].toLong()) }
        }

        val nameMatch = rx(
            "(?:comprar|juntar para|guardar para|economizar para|meta de|meta:)\\s+(?:um|uma|o|a)?\\s*(.+?)" +
                "(?=\\s+(?:de|por|até|ate|em|no valor)\\s+(?:r\\$\\s*)?\\d|\\s+(?:até|ate|em)\\s|$)",
        ).find(text)
        val raw = nameMatch?.groupValues?.get(1)?.trim().orEmpty()
        return ParsedGoal(raw.replaceFirstChar { it.uppercase() }, targetAmount, targetDate)
    }
}
