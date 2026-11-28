package com.fina.api.application.usecase

import com.fina.api.application.NotFoundException
import com.fina.api.application.port.GoalRepository
import com.fina.api.domain.Goal
import com.fina.api.domain.Money
import com.fina.api.domain.SavingPlan
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

data class GoalWithPlan(val goal: Goal, val plan: SavingPlan)

class CreateGoalUseCase(private val repository: GoalRepository, private val clock: Clock) {
    fun execute(name: String, target: Money, deadline: LocalDate): GoalWithPlan {
        val today = LocalDate.now(clock)
        require(deadline.isAfter(today)) { "O prazo da meta deve ser uma data futura." }
        val goal = repository.save(Goal(name = name.trim(), target = target, deadline = deadline))
        return GoalWithPlan(goal, goal.plan(today))
    }
}

class DepositToGoalUseCase(private val repository: GoalRepository, private val clock: Clock) {
    fun execute(goalId: UUID, amount: Money): GoalWithPlan {
        val goal = repository.findById(goalId) ?: throw NotFoundException("Meta $goalId não encontrada.")
        val updated = repository.save(goal.deposit(amount))
        return GoalWithPlan(updated, updated.plan(LocalDate.now(clock)))
    }
}

class ListGoalsUseCase(private val repository: GoalRepository, private val clock: Clock) {
    fun execute(): List<GoalWithPlan> {
        val today = LocalDate.now(clock)
        return repository.findAll().sortedBy { it.deadline }.map { GoalWithPlan(it, it.plan(today)) }
    }
}
