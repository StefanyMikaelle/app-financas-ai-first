package com.fina.api.adapter.persistence

import com.fina.api.domain.Category
import com.fina.api.domain.TransactionType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "transactions", indexes = [Index(name = "idx_transactions_date", columnList = "date")])
class TransactionEntity(
    @Id val id: UUID,
    @Enumerated(EnumType.STRING) @Column(nullable = false) val type: TransactionType,
    @Column(name = "amount_cents", nullable = false) val amountCents: Long,
    @Column(nullable = false) val date: LocalDate,
    @Column(nullable = false) val description: String,
    @Enumerated(EnumType.STRING) @Column(nullable = false) val category: Category,
    val installmentNumber: Int?,
    val installmentTotal: Int?,
    val installmentGroup: UUID?,
)

@Entity
@Table(name = "goals")
class GoalEntity(
    @Id val id: UUID,
    @Column(nullable = false) val name: String,
    @Column(name = "target_cents", nullable = false) val targetCents: Long,
    @Column(name = "saved_cents", nullable = false) val savedCents: Long,
    @Column(nullable = false) val deadline: LocalDate,
)
