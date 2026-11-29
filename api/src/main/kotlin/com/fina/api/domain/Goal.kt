package com.fina.api.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

data class SavingPlan(
    val remaining: Money,
    val perMonth: Money,
    val perWeek: Money,
    val perDay: Money,
    val progressPercent: Int,
    val completed: Boolean,
    val overdue: Boolean,
)

/** Meta de compra. Imutável: depositar devolve uma nova meta. */
data class Goal(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val target: Money,
    val saved: Money = Money.ZERO,
    val deadline: LocalDate,
) {
    init {
        require(name.isNotBlank()) { "O nome da meta é obrigatório." }
        require(target.isPositive) { "O valor da meta deve ser maior que zero." }
        require(saved >= Money.ZERO) { "O valor guardado não pode ser negativo." }
    }

    fun deposit(amount: Money): Goal {
        require(amount.isPositive) { "O depósito deve ser maior que zero." }
        return copy(saved = saved + amount)
    }

    fun plan(today: LocalDate): SavingPlan {
        val remaining = if (saved >= target) Money.ZERO else target - saved
        val days = ChronoUnit.DAYS.between(today, deadline)
        val overdue = days < 0 && remaining.isPositive
        val daysLeft = days.coerceAtLeast(1)
        val monthsLeft = ChronoUnit.MONTHS.between(today, deadline).coerceAtLeast(1)
        val weeksLeft = (daysLeft + 6) / 7
        return SavingPlan(
            remaining = remaining,
            perMonth = remaining.divideRoundingUp(monthsLeft),
            perWeek = remaining.divideRoundingUp(weeksLeft),
            perDay = remaining.divideRoundingUp(daysLeft),
            progressPercent = ((saved.cents * 100) / target.cents).coerceAtMost(100).toInt(),
            completed = !remaining.isPositive,
            overdue = overdue,
        )
    }
}
