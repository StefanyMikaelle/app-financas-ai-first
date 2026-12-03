package com.fina.app.data

import kotlinx.serialization.Serializable

/** Espelha os DTOs de api/src/main/kotlin/com/fina/api/adapter/web/Dtos.kt (API v1, dados mockados). */

@Serializable data class CategoryDto(val id: String, val label: String, val type: String)

@Serializable
data class TransactionDto(
    val id: String,
    val type: String,
    val amount: Double,
    val date: String,
    val description: String,
    val category: String,
    val categoryLabel: String,
    val installment: String? = null,
)

@Serializable
data class RegisterTransactionRequest(
    val type: String,
    val amount: Double,
    val date: String,
    val description: String,
    val category: String? = null,
    val installments: Int = 1,
    val confirmDuplicate: Boolean = false,
)

@Serializable data class DuplicateResponse(val message: String, val existing: TransactionDto)

@Serializable data class CategoryTotal(val category: String, val label: String, val total: Double, val percent: Int)

@Serializable
data class Summary(
    val month: String,
    val income: Double,
    val expenses: Double,
    val balance: Double,
    val byCategory: List<CategoryTotal>,
)

@Serializable data class CreateGoalRequest(val name: String, val target: Double, val deadline: String)
@Serializable data class DepositRequest(val amount: Double)

@Serializable
data class Goal(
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

@Serializable data class ReadReceiptRequest(val content: String)
@Serializable data class ReceiptItem(val name: String, val quantity: Int, val total: Double)

@Serializable
data class ReceiptSuggestion(
    val merchant: String,
    val total: Double,
    val date: String,
    val confidence: Int,
    val suggestedCategory: String,
    val items: List<ReceiptItem> = emptyList(),
    val possibleDuplicate: TransactionDto? = null,
    val saved: Boolean = false,
)
