package com.fina.api.application.usecase

import com.fina.api.application.port.TransactionRepository
import com.fina.api.domain.Category
import com.fina.api.domain.CategorySuggester
import com.fina.api.domain.DuplicateDetector
import com.fina.api.domain.InstallmentPlanner
import com.fina.api.domain.Money
import com.fina.api.domain.MonthlySummary
import com.fina.api.domain.MonthlySummaryCalculator
import com.fina.api.domain.Transaction
import com.fina.api.domain.TransactionDraft
import com.fina.api.domain.TransactionType
import java.time.LocalDate
import java.time.YearMonth

data class RegisterTransactionCommand(
    val type: TransactionType,
    val amount: Money,
    val date: LocalDate,
    val description: String,
    val category: Category? = null,
    val installments: Int = 1,
    val confirmDuplicate: Boolean = false,
)

sealed interface RegisterTransactionResult {
    data class Saved(val transactions: List<Transaction>) : RegisterTransactionResult
    data class DuplicateSuspected(val existing: Transaction) : RegisterTransactionResult
}

/** Registra um gasto ou entrada: sugere categoria, avisa repetição e gera parcelas. */
class RegisterTransactionUseCase(
    private val repository: TransactionRepository,
    private val suggester: CategorySuggester,
    private val planner: InstallmentPlanner,
    private val duplicates: DuplicateDetector,
) {
    fun execute(command: RegisterTransactionCommand): RegisterTransactionResult {
        val draft = TransactionDraft(
            type = command.type,
            amount = command.amount,
            date = command.date,
            description = command.description.trim(),
            category = command.category ?: suggester.suggest(command.description, command.type),
            installments = command.installments,
        )
        if (!command.confirmDuplicate) {
            val nearby = repository.findBetween(draft.date.minusDays(3), draft.date.plusDays(3))
            duplicates.findDuplicate(draft, nearby)?.let { return RegisterTransactionResult.DuplicateSuspected(it) }
        }
        return RegisterTransactionResult.Saved(repository.saveAll(planner.plan(draft)))
    }
}

class ListTransactionsUseCase(private val repository: TransactionRepository) {
    fun execute(month: YearMonth): List<Transaction> =
        repository.findBetween(month.atDay(1), month.atEndOfMonth()).sortedByDescending { it.date }
}

class MonthlySummaryUseCase(
    private val repository: TransactionRepository,
    private val calculator: MonthlySummaryCalculator,
) {
    fun execute(month: YearMonth): MonthlySummary =
        calculator.summarize(month, repository.findBetween(month.atDay(1), month.atEndOfMonth()))
}
