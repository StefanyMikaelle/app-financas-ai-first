package com.fina.app.data

import com.fina.app.domain.Goal
import com.fina.app.domain.Transaction
import java.time.LocalDate
import java.util.UUID

/** Onde os lançamentos e metas ficam guardados (SQLite no celular; memória nos testes). */
interface FinaStorage {
    fun findBetween(start: LocalDate, end: LocalDate): List<Transaction>
    fun saveAll(transactions: List<Transaction>): List<Transaction>
    fun findGoals(): List<Goal>
    fun findGoal(id: UUID): Goal?
    fun saveGoal(goal: Goal): Goal
}

class InMemoryStorage : FinaStorage {
    private val transactions = mutableListOf<Transaction>()
    private val goals = linkedMapOf<UUID, Goal>()

    override fun findBetween(start: LocalDate, end: LocalDate) = transactions.filter { !it.date.isBefore(start) && !it.date.isAfter(end) }
    override fun saveAll(transactions: List<Transaction>) = transactions.also { this.transactions += it }
    override fun findGoals() = goals.values.toList()
    override fun findGoal(id: UUID) = goals[id]
    override fun saveGoal(goal: Goal) = goal.also { goals[it.id] = it }
}
