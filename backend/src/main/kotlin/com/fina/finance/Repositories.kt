package com.fina.finance

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface TransactionRepository : JpaRepository<FinTransaction, UUID> {
    fun findByUserIdOrderByDateDescCreatedAtDesc(userId: Long): List<FinTransaction>
    fun findByIdAndUserId(id: UUID, userId: Long): FinTransaction?
    fun findByUserIdAndInstallmentGroup(userId: Long, installmentGroup: UUID): List<FinTransaction>
}

interface CategoryRuleRepository : JpaRepository<CategoryRule, Long> {
    fun findByUserId(userId: Long): List<CategoryRule>
}

interface GoalRepository : JpaRepository<Goal, UUID> {
    fun findByUserIdOrderByCreatedAtAsc(userId: Long): List<Goal>
    fun findByIdAndUserId(id: UUID, userId: Long): Goal?
}

interface ShoppingItemRepository : JpaRepository<ShoppingItem, UUID> {
    fun findByUserIdOrderByCreatedAtAsc(userId: Long): List<ShoppingItem>
    fun findByIdAndUserId(id: UUID, userId: Long): ShoppingItem?
}
