package com.fina.app.data

import com.fina.app.domain.Category
import com.fina.app.domain.CategorySuggester
import com.fina.app.domain.DuplicateDetector
import com.fina.app.domain.Goal
import com.fina.app.domain.InstallmentPlanner
import com.fina.app.domain.Money
import com.fina.app.domain.MonthlySummaryCalculator
import com.fina.app.domain.Transaction
import com.fina.app.domain.TransactionDraft
import com.fina.app.domain.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

sealed interface RegisterOutcome {
    data class Saved(val transactions: List<TransactionDto>) : RegisterOutcome
    data class Duplicate(val existing: TransactionDto) : RegisterOutcome
    data class Failed(val message: String) : RegisterOutcome
}

/**
 * Casos de uso da API v1 rodando dentro do app, sobre o banco local.
 * Regras inválidas lançam IllegalArgumentException com a mensagem em português.
 */
class FinaService(private val storage: FinaStorage, private val clock: Clock) {
    private val suggester = CategorySuggester()
    private val planner = InstallmentPlanner()
    private val duplicates = DuplicateDetector()
    private val summaries = MonthlySummaryCalculator()

    suspend fun transactions(month: YearMonth): List<TransactionDto> = io {
        storage.findBetween(month.atDay(1), month.atEndOfMonth()).sortedByDescending { it.date }.map(::toDto)
    }

    suspend fun summary(month: YearMonth): Summary = io {
        val s = summaries.summarize(month, storage.findBetween(month.atDay(1), month.atEndOfMonth()))
        Summary(
            month = month.toString(),
            income = s.income.toDouble(),
            expenses = s.expenses.toDouble(),
            balance = s.balance.toDouble(),
            byCategory = s.byCategory.map { CategoryTotal(it.category.name, it.category.label, it.total.toDouble(), it.percent) },
        )
    }

    suspend fun register(request: RegisterTransactionRequest): RegisterOutcome = io {
        try {
            val type = TransactionType.valueOf(request.type)
            val category = request.category?.let(Category::valueOf)
            val draft = TransactionDraft(
                type = type,
                amount = money(request.amount),
                date = LocalDate.parse(request.date),
                description = request.description.trim(),
                category = category ?: suggester.suggest(request.description, type),
                installments = request.installments,
            )
            require(draft.description.isNotBlank()) { "A descrição é obrigatória." }
            require(draft.category.type == type) { "A categoria ${draft.category.label} não combina com o tipo escolhido." }
            if (!request.confirmDuplicate) {
                val nearby = storage.findBetween(draft.date.minusDays(3), draft.date.plusDays(3))
                duplicates.findDuplicate(draft, nearby)?.let { return@io RegisterOutcome.Duplicate(toDto(it)) }
            }
            RegisterOutcome.Saved(storage.saveAll(planner.plan(draft)).map(::toDto))
        } catch (e: IllegalArgumentException) {
            RegisterOutcome.Failed(messageOf(e))
        }
    }

    suspend fun goals(): List<GoalDto> = io {
        val today = LocalDate.now(clock)
        storage.findGoals().sortedBy { it.deadline }.map { toDto(it, today) }
    }

    suspend fun createGoal(request: CreateGoalRequest): GoalDto = io {
        val today = LocalDate.now(clock)
        val deadline = LocalDate.parse(request.deadline)
        require(deadline.isAfter(today)) { "O prazo da meta deve ser uma data futura." }
        toDto(storage.saveGoal(Goal(name = request.name.trim(), target = money(request.target), deadline = deadline)), today)
    }

    suspend fun deposit(goalId: String, request: DepositRequest): GoalDto = io {
        val goal = storage.findGoal(UUID.fromString(goalId)) ?: throw IllegalArgumentException("Meta não encontrada.")
        toDto(storage.saveGoal(goal.deposit(money(request.amount))), LocalDate.now(clock))
    }

    private suspend fun <T> io(block: suspend () -> T): T = withContext(Dispatchers.IO) { block() }

    private fun money(value: Double): Money {
        val m = Money.of(BigDecimal.valueOf(value))
        require(m.isPositive) { "O valor deve ser maior que zero." }
        return m
    }

    private fun Money.toDouble() = toBigDecimal().toDouble()

    private fun toDto(t: Transaction) = TransactionDto(
        id = t.id.toString(),
        type = t.type.name,
        amount = t.amount.toDouble(),
        date = t.date.toString(),
        description = t.description,
        category = t.category.name,
        categoryLabel = t.category.label,
        installment = t.installment?.let { "${it.number}/${it.total}" },
    )

    private fun toDto(g: Goal, today: LocalDate): GoalDto {
        val p = g.plan(today)
        return GoalDto(
            id = g.id.toString(), name = g.name, target = g.target.toDouble(), saved = g.saved.toDouble(),
            deadline = g.deadline.toString(), remaining = p.remaining.toDouble(), perMonth = p.perMonth.toDouble(),
            perWeek = p.perWeek.toDouble(), perDay = p.perDay.toDouble(), progressPercent = p.progressPercent,
            completed = p.completed, overdue = p.overdue,
        )
    }

    companion object {
        fun messageOf(e: Throwable): String = e.message?.takeIf { it.isNotBlank() } ?: "Erro inesperado."
    }
}
