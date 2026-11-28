package com.fina.api.domain

import java.util.UUID

/** Transforma um lançamento em parcelas mensais. Entradas nunca são parceladas. */
class InstallmentPlanner(private val maxInstallments: Int = 72) {
    fun plan(draft: TransactionDraft): List<Transaction> {
        require(draft.installments in 1..maxInstallments) { "Parcelas devem estar entre 1 e $maxInstallments." }
        if (draft.installments == 1 || draft.type == TransactionType.INCOME) {
            return listOf(Transaction(type = draft.type, amount = draft.amount, date = draft.date,
                description = draft.description, category = draft.category))
        }
        val group = UUID.randomUUID()
        return draft.amount.splitInto(draft.installments).mapIndexed { i, part ->
            Transaction(
                type = draft.type, amount = part, date = draft.date.plusMonths(i.toLong()),
                description = draft.description, category = draft.category,
                installment = Installment(i + 1, draft.installments, group),
            )
        }
    }
}
