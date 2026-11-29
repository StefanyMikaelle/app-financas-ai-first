package com.fina.api.application.usecase

import com.fina.api.application.port.ReceiptReader
import com.fina.api.application.port.ReceiptReading
import com.fina.api.application.port.TransactionRepository
import com.fina.api.domain.Category
import com.fina.api.domain.CategorySuggester
import com.fina.api.domain.DuplicateDetector
import com.fina.api.domain.Transaction
import com.fina.api.domain.TransactionDraft
import com.fina.api.domain.TransactionType

data class ReceiptSuggestion(
    val reading: ReceiptReading,
    val suggestedCategory: Category,
    val possibleDuplicate: Transaction?,
)

/** Lê o recibo e devolve uma sugestão. Nada é salvo: o usuário confirma antes (regra do produto). */
class ReadReceiptUseCase(
    private val reader: ReceiptReader,
    private val repository: TransactionRepository,
    private val suggester: CategorySuggester,
    private val duplicates: DuplicateDetector,
) {
    fun execute(content: String): ReceiptSuggestion {
        require(content.isNotBlank()) { "Envie o conteúdo do recibo." }
        val reading = reader.read(content)
        val category = suggester.suggest(reading.merchant, TransactionType.EXPENSE)
        val draft = TransactionDraft(TransactionType.EXPENSE, reading.total, reading.date, reading.merchant, category)
        val nearby = repository.findBetween(reading.date.minusDays(3), reading.date.plusDays(3))
        return ReceiptSuggestion(reading, category, duplicates.findDuplicate(draft, nearby))
    }
}
