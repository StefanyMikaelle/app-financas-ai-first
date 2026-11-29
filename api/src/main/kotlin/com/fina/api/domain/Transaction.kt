package com.fina.api.domain

import java.time.LocalDate
import java.util.UUID

data class Installment(val number: Int, val total: Int, val groupId: UUID) {
    init { require(number in 1..total) { "Parcela $number fora do intervalo 1..$total." } }
}

data class Transaction(
    val id: UUID = UUID.randomUUID(),
    val type: TransactionType,
    val amount: Money,
    val date: LocalDate,
    val description: String,
    val category: Category,
    val installment: Installment? = null,
) {
    init {
        require(amount.isPositive) { "O valor deve ser maior que zero." }
        require(description.isNotBlank()) { "A descrição é obrigatória." }
        require(category.type == type) { "A categoria ${category.label} não combina com o tipo $type." }
    }
}

/** O que o usuário quer lançar, antes de virar uma ou mais transações. */
data class TransactionDraft(
    val type: TransactionType,
    val amount: Money,
    val date: LocalDate,
    val description: String,
    val category: Category,
    val installments: Int = 1,
)
