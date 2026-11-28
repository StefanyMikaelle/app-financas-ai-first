package com.fina.finance

import com.fina.auth.AppUser
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Embeddable
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OrderColumn
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Embeddable
class ReceiptItem(
    @Column(name = "item_name", nullable = false) var name: String,
    var quantity: Double,
    @Column(precision = 14, scale = 2) var unitPrice: BigDecimal?,
    @Column(name = "item_total", precision = 14, scale = 2, nullable = false) var total: BigDecimal,
)

@Entity
@Table(name = "transactions")
class FinTransaction(
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") var user: AppUser,
    @Enumerated(EnumType.STRING) @Column(nullable = false) var type: TransactionType,
    @Column(precision = 14, scale = 2, nullable = false) var amount: BigDecimal,
    @Column(name = "tx_date", nullable = false) var date: LocalDate,
    @Column(nullable = false) var description: String,
    var merchant: String?,
    @Column(nullable = false) var categoryId: String,
    @Enumerated(EnumType.STRING) @Column(nullable = false) var source: TransactionSource,
    var installmentCurrent: Int? = null,
    var installmentTotal: Int? = null,
    var installmentGroup: UUID? = null,
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "transaction_items", joinColumns = [JoinColumn(name = "transaction_id")])
    @OrderColumn(name = "position")
    var items: MutableList<ReceiptItem> = mutableListOf(),
    var aiConfidence: Double? = null,
    @Column(nullable = false) var createdAt: Instant = Instant.now(),
    @Id var id: UUID = UUID.randomUUID(),
)

@Entity
@Table(name = "category_rules")
class CategoryRule(
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") var user: AppUser,
    @Column(nullable = false) var pattern: String,
    @Column(nullable = false) var categoryId: String,
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
)

@Entity
@Table(name = "goals")
class Goal(
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") var user: AppUser,
    @Column(nullable = false) var name: String,
    @Column(precision = 14, scale = 2, nullable = false) var targetAmount: BigDecimal,
    @Column(precision = 14, scale = 2, nullable = false) var savedAmount: BigDecimal,
    @Column(nullable = false) var targetDate: LocalDate,
    @Column(nullable = false) var createdAt: Instant = Instant.now(),
    @Id var id: UUID = UUID.randomUUID(),
)

@Entity
@Table(name = "shopping_items")
class ShoppingItem(
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") var user: AppUser,
    @Column(nullable = false) var name: String,
    var quantity: Double,
    var unit: String?,
    @Column(precision = 14, scale = 2) var estimatedPrice: BigDecimal?,
    var purchased: Boolean = false,
    @Column(precision = 14, scale = 2) var paidPrice: BigDecimal? = null,
    @Column(nullable = false) var createdAt: Instant = Instant.now(),
    @Id var id: UUID = UUID.randomUUID(),
)
