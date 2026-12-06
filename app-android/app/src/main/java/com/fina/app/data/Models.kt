package com.fina.app.data

/** Modelos que as telas exibem; mesmos campos dos DTOs da API v1 (api/.../adapter/web/Dtos.kt). */

data class CategoryDto(val id: String, val label: String, val type: String)

data class TransactionDto(
    val id: String,
    val type: String,
    val amount: Double,
    val date: String,
    val description: String,
    val category: String,
    val categoryLabel: String,
    val installment: String? = null,
    val installmentGroup: String? = null,
)

data class RegisterTransactionRequest(
    val type: String,
    val amount: Double,
    val date: String,
    val description: String,
    val category: String? = null,
    val installments: Int = 1,
    val confirmDuplicate: Boolean = false,
)

data class UpdateTransactionRequest(
    val type: String,
    val amount: Double,
    val date: String,
    val description: String,
    val category: String? = null,
)

data class CategoryTotal(val category: String, val label: String, val total: Double, val percent: Int)

data class Summary(
    val month: String,
    val income: Double,
    val expenses: Double,
    val balance: Double,
    val byCategory: List<CategoryTotal>,
)

/** [total] tem month = "AAAA"; [months] tem os 12 meses do ano. */
data class YearSummaryDto(val year: Int, val total: Summary, val months: List<Summary>)

data class CreateGoalRequest(val name: String, val target: Double, val deadline: String)
data class DepositRequest(val amount: Double)
/** saved = null mantém o valor guardado atual (assim um depósito recente não é sobrescrito). */
data class UpdateGoalRequest(val name: String, val target: Double, val saved: Double?, val deadline: String)

data class GoalDto(
    val id: String,
    val name: String,
    val target: Double,
    val saved: Double,
    val deadline: String,
    val remaining: Double,
    val perMonth: Double,
    val perWeek: Double,
    val perDay: Double,
    val progressPercent: Int,
    val completed: Boolean,
    val overdue: Boolean,
)
