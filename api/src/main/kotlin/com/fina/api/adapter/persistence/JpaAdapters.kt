package com.fina.api.adapter.persistence

import com.fina.api.application.port.GoalRepository
import com.fina.api.application.port.TransactionRepository
import com.fina.api.domain.Goal
import com.fina.api.domain.Installment
import com.fina.api.domain.Money
import com.fina.api.domain.Transaction
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component
import java.time.LocalDate
import java.util.UUID

interface TransactionJpaRepository : JpaRepository<TransactionEntity, UUID> {
    fun findByDateBetween(from: LocalDate, to: LocalDate): List<TransactionEntity>
}

interface GoalJpaRepository : JpaRepository<GoalEntity, UUID>

/** Adaptador: traduz domínio <-> tabela. O domínio não conhece JPA. */
@Component
class TransactionRepositoryAdapter(private val jpa: TransactionJpaRepository) : TransactionRepository {
    override fun saveAll(transactions: List<Transaction>) = jpa.saveAll(transactions.map { it.toEntity() }).map { it.toDomain() }
    override fun findBetween(from: LocalDate, to: LocalDate) = jpa.findByDateBetween(from, to).map { it.toDomain() }
}

@Component
class GoalRepositoryAdapter(private val jpa: GoalJpaRepository) : GoalRepository {
    override fun save(goal: Goal) = jpa.save(goal.toEntity()).toDomain()
    override fun findById(id: UUID) = jpa.findById(id).orElse(null)?.toDomain()
    override fun findAll() = jpa.findAll().map { it.toDomain() }
}

private fun Transaction.toEntity() = TransactionEntity(
    id, type, amount.cents, date, description, category,
    installment?.number, installment?.total, installment?.groupId,
)

private fun TransactionEntity.toDomain(): Transaction {
    val number = installmentNumber
    val total = installmentTotal
    val group = installmentGroup
    return Transaction(
        id = id, type = type, amount = Money(amountCents), date = date, description = description, category = category,
        installment = if (number != null && total != null && group != null) Installment(number, total, group) else null,
    )
}

private fun Goal.toEntity() = GoalEntity(id, name, target.cents, saved.cents, deadline)
private fun GoalEntity.toDomain() = Goal(id, name, Money(targetCents), Money(savedCents), deadline)
