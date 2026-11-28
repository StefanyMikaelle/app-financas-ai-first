package com.fina.api.domain

import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** Aponta um lançamento parecido já existente: mesmo valor, datas a até 3 dias e descrição semelhante. */
class DuplicateDetector(private val dayTolerance: Long = 3) {
    fun findDuplicate(candidate: TransactionDraft, existing: List<Transaction>): Transaction? {
        val firstAmount = candidate.amount.splitInto(candidate.installments).first()
        return existing.firstOrNull { t ->
            t.type == candidate.type &&
                (t.amount == candidate.amount || (t.installment != null && t.amount == firstAmount)) &&
                abs(ChronoUnit.DAYS.between(t.date, candidate.date)) <= dayTolerance &&
                similar(t.description, candidate.description)
        }
    }

    private fun similar(a: String, b: String): Boolean {
        val na = a.normalized()
        val nb = b.normalized()
        return na.contains(nb) || nb.contains(na)
    }
}
