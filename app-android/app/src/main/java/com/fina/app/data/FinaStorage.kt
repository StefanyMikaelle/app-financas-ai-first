package com.fina.app.data

import com.fina.app.domain.Goal
import com.fina.app.domain.Transaction
import java.time.LocalDate
import java.util.UUID

/** Onde os lançamentos e metas ficam guardados (SQLite no celular; memória nos testes). */
interface FinaStorage {
    fun findBetween(start: LocalDate, end: LocalDate): List<Transaction>
    fun findTransaction(id: UUID): Transaction?
    fun saveAll(transactions: List<Transaction>): List<Transaction>
    fun updateTransaction(transaction: Transaction): Transaction
    fun deleteTransaction(id: UUID)
    fun deleteInstallmentGroup(groupId: UUID)
    fun findGoals(): List<Goal>
    fun findGoal(id: UUID): Goal?
    fun saveGoal(goal: Goal): Goal
    fun deleteGoal(id: UUID)
}

class InMemoryStorage : FinaStorage {
    private val transactions = linkedMapOf<UUID, Transaction>()
    private val goals = linkedMapOf<UUID, Goal>()

    override fun findBetween(start: LocalDate, end: LocalDate) =
        transactions.values.filter { !it.date.isBefore(start) && !it.date.isAfter(end) }
    override fun findTransaction(id: UUID) = transactions[id]
    override fun saveAll(transactions: List<Transaction>) = transactions.onEach { this.transactions[it.id] = it }
    override fun updateTransaction(transaction: Transaction) = transaction.also { transactions[it.id] = it }
    override fun deleteTransaction(id: UUID) { transactions.remove(id) }
    override fun deleteInstallmentGroup(groupId: UUID) { transactions.values.removeAll { it.installment?.groupId == groupId } }
    override fun findGoals() = goals.values.toList()
    override fun findGoal(id: UUID) = goals[id]
    override fun saveGoal(goal: Goal) = goal.also { goals[it.id] = it }
    override fun deleteGoal(id: UUID) { goals.remove(id) }
}
