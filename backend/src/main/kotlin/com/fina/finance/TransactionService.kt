package com.fina.finance

import com.fina.auth.AppUser
import com.fina.auth.AppUserRepository
import com.fina.common.normalizeText
import com.fina.common.toMoney
import com.fina.shopping.ShoppingService
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.abs

@Service
class TransactionService(
    private val transactions: TransactionRepository,
    private val rules: CategoryRuleRepository,
    private val users: AppUserRepository,
    private val shopping: ShoppingService,
) {
    @Transactional(readOnly = true)
    fun list(userId: Long, month: YearMonth? = null): List<FinTransaction> =
        transactions.findByUserIdOrderByDateDescCreatedAtDesc(userId)
            .filter { month == null || YearMonth.from(it.date) == month }

    @Transactional(readOnly = true)
    fun rulesOf(userId: Long): List<CategoryRule> = rules.findByUserId(userId)

    @Transactional
    fun save(userId: Long, request: SaveTransactionsRequest): SaveTransactionsResponse {
        val user = users.getReferenceById(userId)
        request.drafts.forEach { requireCategory(it.categoryId) }
        val saved = transactions.saveAll(request.drafts.flatMap { buildTransactions(user, it) })
        request.learnRules.forEach { learnRule(user, it) }
        val receiptItems = saved.flatMap { it.items }
        val reconciled = if (receiptItems.isEmpty()) 0 else shopping.reconcile(userId, receiptItems)
        return SaveTransactionsResponse(saved.map { it.toDto() }, reconciled)
    }

    @Transactional
    fun update(userId: Long, id: UUID, draft: TransactionDraft): FinTransaction {
        requireCategory(draft.categoryId)
        val tx = find(userId, id)
        tx.type = draft.type
        tx.amount = draft.amount.toMoney()
        tx.date = draft.date
        tx.description = draft.description.trim()
        tx.merchant = draft.merchant?.trim()?.ifEmpty { null }
        tx.categoryId = draft.categoryId
        return tx
    }

    @Transactional
    fun delete(userId: Long, id: UUID, wholeGroup: Boolean) {
        val tx = find(userId, id)
        val group = tx.installmentGroup
        if (wholeGroup && group != null) transactions.deleteAll(transactions.findByUserIdAndInstallmentGroup(userId, group))
        else transactions.delete(tx)
    }

    @Transactional(readOnly = true)
    fun findDuplicate(userId: Long, amount: BigDecimal, date: LocalDate, name: String?): FinTransaction? =
        findDuplicate(transactions.findByUserIdOrderByDateDescCreatedAtDesc(userId), amount, date, name)

    fun find(userId: Long, id: UUID) =
        transactions.findByIdAndUserId(id, userId) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Lançamento não encontrado.")

    private fun learnRule(user: AppUser, dto: CategoryRuleDto) {
        requireCategory(dto.categoryId)
        val pattern = dto.pattern.trim()
        val existing = rules.findByUserId(user.id!!).firstOrNull { normalizeText(it.pattern) == normalizeText(pattern) }
        if (existing != null) existing.categoryId = dto.categoryId
        else rules.save(CategoryRule(user = user, pattern = pattern, categoryId = dto.categoryId))
    }

    private fun requireCategory(id: String) {
        if (!Categories.isValid(id)) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Categoria inválida: $id")
    }

    companion object {
        /** Splits installments in cents so the parts always add up to the total; income is never split. */
        fun buildTransactions(user: AppUser, draft: TransactionDraft): List<FinTransaction> {
            val total = draft.installments.coerceAtLeast(1)
            val items = draft.items.map { ReceiptItem(it.name.trim(), it.quantity, it.unitPrice?.toMoney(), it.total.toMoney()) }
            fun base(amount: BigDecimal, date: LocalDate) = FinTransaction(
                user = user,
                type = draft.type,
                amount = amount,
                date = date,
                description = draft.description.trim(),
                merchant = draft.merchant?.trim()?.ifEmpty { null },
                categoryId = draft.categoryId,
                source = draft.source,
                items = items.toMutableList(),
                aiConfidence = draft.aiConfidence,
            )
            if (total == 1 || draft.type == TransactionType.ENTRADA) return listOf(base(draft.amount.toMoney(), draft.date))

            val start = draft.installmentStart.coerceIn(1, total)
            val group = UUID.randomUUID()
            val cents = draft.amount.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).longValueExact()
            val baseCents = cents / total
            val remainder = cents - baseCents * total
            return (start..total).mapIndexed { i, current ->
                val partCents = baseCents + if (current <= remainder) 1 else 0
                base(BigDecimal.valueOf(partCents, 2), draft.date.plusMonths(i.toLong())).apply {
                    installmentCurrent = current
                    installmentTotal = total
                    installmentGroup = group
                    if (i > 0) this.items = mutableListOf()
                }
            }
        }

        fun findDuplicate(list: List<FinTransaction>, amount: BigDecimal, date: LocalDate, name: String?): FinTransaction? {
            val key = compact(name)
            return list.firstOrNull { t ->
                if (t.amount.subtract(amount).abs() > BigDecimal("0.01")) return@firstOrNull false
                if (abs(ChronoUnit.DAYS.between(t.date, date)) > 3) return@firstOrNull false
                val other = compact(t.merchant ?: t.description)
                key.isEmpty() || other.isEmpty() || other.contains(key.take(6)) || key.contains(other.take(6))
            }
        }

        private fun compact(text: String?) = normalizeText(text ?: "").replace(Regex("[^a-z0-9]"), "")
    }
}
