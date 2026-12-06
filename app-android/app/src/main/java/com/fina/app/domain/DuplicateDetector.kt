package com.fina.app.domain

import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** Aponta um lançamento parecido já existente: mesmo valor, datas a até 3 dias e descrição semelhante. */
class DuplicateDetector(private val dayTolerance: Long = 3) {
    fun findDuplicate(candidate: TransactionDraft, existing: List<Transaction>): Transaction? {
        val firstAmount = candidate.amount.splitInto(candidate.installments).first()
        return existing.firstOrNull { t ->
            // Só a 1ª parcela (ou um pagamento avulso) carrega a data da compra; as seguintes não servem para comparar.
            val purchaseDate = t.installment == null || t.installment.number == 1
            t.type == candidate.type &&
                (t.amount == candidate.amount ||
                    (purchaseDate && (t.amount == firstAmount || sameInstallmentTotal(t, candidate.amount)))) &&
                abs(ChronoUnit.DAYS.between(t.date, candidate.date)) <= dayTolerance &&
                similar(t.description, candidate.description)
        }
    }

    /** Parcelas guardam só o próprio valor; o total original difere de valor×n em menos de n centavos. */
    private fun sameInstallmentTotal(t: Transaction, total: Money): Boolean {
        val n = t.installment?.total ?: return false
        val diff = total.cents - t.amount.cents * n
        return diff in -(n - 1).toLong()..(n - 1).toLong()
    }

    private fun similar(a: String, b: String): Boolean {
        val na = a.normalized()
        val nb = b.normalized()
        return na.contains(nb) || nb.contains(na)
    }
}
