package com.fina.shopping

import com.fina.auth.AppUserRepository
import com.fina.common.normalizeText
import com.fina.common.round2
import com.fina.common.toMoney
import com.fina.finance.ReceiptItem
import com.fina.finance.ShoppingItem
import com.fina.finance.ShoppingItemRepository
import com.fina.finance.TransactionRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.util.UUID

data class NewShoppingItem(val name: String, val quantity: Double = 1.0, val unit: String? = null)

object ShoppingMatch {
    fun normalizeName(text: String) = normalizeText(text)
        .replace(Regex("\\b\\d+([.,]\\d+)?\\s*(kg|g|l|ml|un)\\b"), "")
        .replace(Regex("[^a-z\\s]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun firstWord(text: String) = normalizeName(text).split(" ").first()

    fun namesMatch(a: String, b: String): Boolean {
        val na = normalizeName(a)
        val nb = normalizeName(b)
        if (na.isEmpty() || nb.isEmpty()) return false
        if (na.contains(nb) || nb.contains(na)) return true
        val wa = firstWord(a)
        return wa.length >= 3 && wa == firstWord(b)
    }

    /** kg/g/ml are measures of one package, so they don't multiply the last unit price. */
    fun estimateQuantity(quantity: Double, unit: String?) =
        if (unit != null && unit.lowercase() in setOf("kg", "g", "ml")) 1.0 else quantity
}

@Service
class ShoppingService(
    private val items: ShoppingItemRepository,
    private val transactions: TransactionRepository,
    private val users: AppUserRepository,
) {
    @Transactional(readOnly = true)
    fun list(userId: Long) = items.findByUserIdOrderByCreatedAtAsc(userId)

    @Transactional
    fun add(userId: Long, newItems: List<NewShoppingItem>): List<ShoppingItem> {
        val user = users.getReferenceById(userId)
        val history = transactions.findByUserIdOrderByDateDescCreatedAtDesc(userId)
        return items.saveAll(
            newItems.filter { it.name.isNotBlank() }.map { n ->
                val quantity = if (n.quantity > 0) n.quantity else 1.0
                val unitPrice = history.firstNotNullOfOrNull { t ->
                    t.items.firstOrNull { ShoppingMatch.namesMatch(it.name, n.name) }
                        ?.let { it.unitPrice?.toDouble() ?: (it.total.toDouble() / (it.quantity.takeIf { q -> q > 0 } ?: 1.0)) }
                }
                ShoppingItem(
                    user = user,
                    name = n.name.trim().take(120),
                    quantity = quantity,
                    unit = n.unit?.trim()?.ifEmpty { null },
                    estimatedPrice = unitPrice?.let { round2(it * ShoppingMatch.estimateQuantity(quantity, n.unit)).toMoney() },
                )
            },
        )
    }

    @Transactional
    fun update(userId: Long, id: UUID, purchased: Boolean?, quantity: Double?): ShoppingItem {
        val item = find(userId, id)
        purchased?.let {
            item.purchased = it
            if (!it) item.paidPrice = null
        }
        quantity?.takeIf { it > 0 }?.let { q ->
            val old = ShoppingMatch.estimateQuantity(item.quantity, item.unit)
            val new = ShoppingMatch.estimateQuantity(q, item.unit)
            item.estimatedPrice = item.estimatedPrice?.let { (it.toDouble() / old * new).toMoney() }
            item.quantity = q
        }
        return item
    }

    @Transactional
    fun delete(userId: Long, id: UUID) = items.delete(find(userId, id))

    @Transactional
    fun clearPurchased(userId: Long) = items.deleteAll(list(userId).filter { it.purchased })

    /** Marks pending list items found in the receipt as purchased, with the price paid. */
    @Transactional
    fun reconcile(userId: Long, receiptItems: List<ReceiptItem>): Int {
        var count = 0
        val remaining = receiptItems.toMutableList()
        for (item in list(userId).filter { !it.purchased }) {
            val match = remaining.firstOrNull { ShoppingMatch.namesMatch(it.name, item.name) } ?: continue
            remaining.remove(match)
            item.purchased = true
            item.paidPrice = match.total
            count++
        }
        return count
    }

    @Transactional
    fun reconcileWithTransaction(userId: Long, transactionId: UUID): Int {
        val tx = transactions.findByIdAndUserId(transactionId, userId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Lançamento não encontrado.")
        return reconcile(userId, tx.items)
    }

    private fun find(userId: Long, id: UUID) =
        items.findByIdAndUserId(id, userId) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Item não encontrado.")

    companion object {
        fun totals(list: List<ShoppingItem>) = ShoppingTotals(
            estimated = list.mapNotNull { it.estimatedPrice }.fold(BigDecimal.ZERO, BigDecimal::add),
            paid = list.mapNotNull { it.paidPrice }.fold(BigDecimal.ZERO, BigDecimal::add),
            unknown = list.count { it.estimatedPrice == null },
        )
    }
}

data class ShoppingTotals(val estimated: BigDecimal, val paid: BigDecimal, val unknown: Int)
