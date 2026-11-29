package com.fina.api.adapter.web

import com.fina.api.application.usecase.GoalWithPlan
import com.fina.api.application.usecase.ReceiptSuggestion
import com.fina.api.domain.Category
import com.fina.api.domain.MonthlySummary
import com.fina.api.domain.Transaction
import com.fina.api.domain.TransactionType
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

data class RegisterTransactionRequest(
    val type: TransactionType,
    @field:DecimalMin("0.01") @field:Digits(integer = 10, fraction = 2) val amount: BigDecimal,
    val date: LocalDate,
    @field:NotBlank @field:Size(max = 120) val description: String,
    val category: Category? = null,
    @field:Min(1) @field:Max(72) val installments: Int = 1,
    val confirmDuplicate: Boolean = false,
)

data class TransactionResponse(
    val id: UUID, val type: TransactionType, val amount: BigDecimal, val date: LocalDate, val description: String,
    val category: Category, val categoryLabel: String, val installment: String?,
) {
    companion object {
        fun of(t: Transaction) = TransactionResponse(
            t.id, t.type, t.amount.toBigDecimal(), t.date, t.description, t.category, t.category.label,
            t.installment?.let { "${it.number}/${it.total}" },
        )
    }
}

data class DuplicateResponse(val message: String, val existing: TransactionResponse)

data class CategoryResponse(val id: Category, val label: String, val type: TransactionType)

data class CategoryTotalResponse(val category: Category, val label: String, val total: BigDecimal, val percent: Int)

data class SummaryResponse(
    val month: String, val income: BigDecimal, val expenses: BigDecimal, val balance: BigDecimal,
    val byCategory: List<CategoryTotalResponse>,
) {
    companion object {
        fun of(s: MonthlySummary) = SummaryResponse(
            s.month.toString(), s.income.toBigDecimal(), s.expenses.toBigDecimal(), s.balance.toBigDecimal(),
            s.byCategory.map { CategoryTotalResponse(it.category, it.category.label, it.total.toBigDecimal(), it.percent) },
        )
    }
}

data class CreateGoalRequest(
    @field:NotBlank @field:Size(max = 80) val name: String,
    @field:DecimalMin("0.01") @field:Digits(integer = 10, fraction = 2) val target: BigDecimal,
    val deadline: LocalDate,
)

data class DepositRequest(@field:DecimalMin("0.01") @field:Digits(integer = 10, fraction = 2) val amount: BigDecimal)

data class GoalResponse(
    val id: UUID, val name: String, val target: BigDecimal, val saved: BigDecimal, val deadline: LocalDate,
    val remaining: BigDecimal, val perMonth: BigDecimal, val perWeek: BigDecimal, val perDay: BigDecimal,
    val progressPercent: Int, val completed: Boolean, val overdue: Boolean,
) {
    companion object {
        fun of(g: GoalWithPlan) = GoalResponse(
            g.goal.id, g.goal.name, g.goal.target.toBigDecimal(), g.goal.saved.toBigDecimal(), g.goal.deadline,
            g.plan.remaining.toBigDecimal(), g.plan.perMonth.toBigDecimal(), g.plan.perWeek.toBigDecimal(),
            g.plan.perDay.toBigDecimal(), g.plan.progressPercent, g.plan.completed, g.plan.overdue,
        )
    }
}

data class ReadReceiptRequest(@field:NotBlank @field:Size(max = 10_000) val content: String)

data class ReceiptItemResponse(val name: String, val quantity: Int, val total: BigDecimal)

data class ReceiptSuggestionResponse(
    val merchant: String, val total: BigDecimal, val date: LocalDate, val confidence: Int,
    val suggestedCategory: Category, val items: List<ReceiptItemResponse>, val possibleDuplicate: TransactionResponse?,
    val saved: Boolean = false,
) {
    companion object {
        fun of(s: ReceiptSuggestion) = ReceiptSuggestionResponse(
            s.reading.merchant, s.reading.total.toBigDecimal(), s.reading.date, s.reading.confidence, s.suggestedCategory,
            s.reading.items.map { ReceiptItemResponse(it.name, it.quantity, it.total.toBigDecimal()) },
            s.possibleDuplicate?.let(TransactionResponse::of),
        )
    }
}
