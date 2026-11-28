package com.fina.api.application.port

import com.fina.api.domain.Goal
import com.fina.api.domain.Money
import com.fina.api.domain.Transaction
import java.time.LocalDate
import java.util.UUID

/** Portas de saída: o que os casos de uso precisam do mundo externo, sem saber como é feito (D do SOLID). */
interface TransactionRepository {
    fun saveAll(transactions: List<Transaction>): List<Transaction>
    fun findBetween(from: LocalDate, to: LocalDate): List<Transaction>
}

interface GoalRepository {
    fun save(goal: Goal): Goal
    fun findById(id: UUID): Goal?
    fun findAll(): List<Goal>
}

data class ReceiptItem(val name: String, val quantity: Int, val total: Money)

data class ReceiptReading(
    val merchant: String,
    val total: Money,
    val date: LocalDate,
    val items: List<ReceiptItem>,
    val confidence: Int,
)

/** Hoje é um mock; amanhã pode ser OpenAI/Azure sem mudar nenhum caso de uso. */
fun interface ReceiptReader {
    fun read(content: String): ReceiptReading
}
