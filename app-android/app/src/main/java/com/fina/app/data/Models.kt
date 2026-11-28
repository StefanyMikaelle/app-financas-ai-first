package com.fina.app.data

import kotlinx.serialization.Serializable

@Serializable data class RegisterRequest(val name: String, val email: String, val password: String)
@Serializable data class LoginRequest(val email: String, val password: String)
@Serializable data class AuthResponse(val token: String, val name: String, val email: String)

@Serializable data class ReceiptItem(val name: String, val quantity: Double = 1.0, val unitPrice: Double? = null, val total: Double)
@Serializable data class Installment(val current: Int, val total: Int, val groupId: String? = null)

@Serializable
data class Transaction(
    val id: String,
    val type: String,
    val amount: Double,
    val date: String,
    val description: String,
    val merchant: String? = null,
    val categoryId: String,
    val source: String,
    val installment: Installment? = null,
    val items: List<ReceiptItem> = emptyList(),
    val aiConfidence: Double? = null,
)

@Serializable
data class TransactionDraft(
    val type: String,
    val amount: Double,
    val date: String,
    val description: String,
    val merchant: String? = null,
    val categoryId: String,
    val installments: Int = 1,
    val installmentStart: Int = 1,
    val source: String = "MANUAL",
    val items: List<ReceiptItem> = emptyList(),
    val aiConfidence: Double? = null,
)

@Serializable data class CategoryRule(val pattern: String, val categoryId: String)
@Serializable data class SaveTransactionsRequest(val drafts: List<TransactionDraft>, val learnRules: List<CategoryRule> = emptyList())
@Serializable data class SaveTransactionsResponse(val transactions: List<Transaction>, val reconciledShoppingItems: Int)

@Serializable data class Totals(val income: Double, val expense: Double, val balance: Double)
@Serializable data class CategorySlice(val categoryId: String, val label: String, val value: Double)
@Serializable data class MonthSummary(val month: String, val income: Double, val expense: Double, val balance: Double)
@Serializable
data class Dashboard(
    val month: String,
    val totals: Totals,
    val accumulatedBalance: Double,
    val byCategory: List<CategorySlice>,
    val series: List<MonthSummary>,
    val insights: List<String>,
)

@Serializable
data class GoalPlan(
    val remaining: Double, val days: Long, val months: Int, val perMonth: Double, val perWeek: Double,
    val perDay: Double, val progress: Double, val done: Boolean, val overdue: Boolean,
)
@Serializable
data class Goal(
    val id: String, val name: String, val targetAmount: Double, val savedAmount: Double,
    val targetDate: String, val plan: GoalPlan,
)
@Serializable data class GoalRequest(val name: String, val targetAmount: Double, val savedAmount: Double = 0.0, val targetDate: String)
@Serializable data class DepositRequest(val amount: Double)
@Serializable data class TextRequest(val text: String)
@Serializable data class ParsedGoal(val name: String, val targetAmount: Double, val targetDate: String? = null)
@Serializable data class Projection(val months: Int, val date: String)
@Serializable data class CategoryAverage(val categoryId: String, val label: String, val monthlyAverage: Double)
@Serializable
data class CutSimulation(
    val topCategories: List<CategoryAverage>, val categoryId: String? = null, val percent: Int,
    val monthlyCut: Double, val onlyCut: Projection? = null, val withCut: Projection? = null,
)

@Serializable
data class ShoppingItem(
    val id: String, val name: String, val quantity: Double, val unit: String? = null,
    val estimatedPrice: Double? = null, val purchased: Boolean, val paidPrice: Double? = null,
)
@Serializable data class ShoppingTotals(val estimated: Double, val paid: Double, val unknown: Int)
@Serializable data class ShoppingList(val items: List<ShoppingItem>, val totals: ShoppingTotals)
@Serializable data class NewShoppingItem(val name: String, val quantity: Double = 1.0, val unit: String? = null)
@Serializable data class AddItemsRequest(val items: List<NewShoppingItem>)
@Serializable data class UpdateItemRequest(val purchased: Boolean? = null, val quantity: Double? = null)

@Serializable data class AiRequest(val text: String? = null, val imageBase64: String? = null, val mimeType: String? = null)

@Serializable
data class ReceiptExtraction(
    val type: String, val merchant: String, val description: String? = null, val date: String, val total: Double,
    val categoryId: String, val paymentMethod: String? = null, val installments: Int? = null,
    val items: List<ReceiptItem> = emptyList(), val confidence: Double, val duplicate: Transaction? = null,
)
@Serializable data class InvoiceInstallment(val current: Int, val total: Int)
@Serializable
data class InvoiceLine(
    val date: String, val description: String, val amount: Double, val categoryId: String,
    val installment: InvoiceInstallment? = null, val duplicate: Transaction? = null,
)
@Serializable
data class InvoiceExtraction(
    val issuer: String? = null, val dueDate: String? = null, val transactions: List<InvoiceLine>, val confidence: Double,
)
@Serializable
data class SpokenTransaction(
    val type: String, val amount: Double, val date: String, val description: String, val categoryId: String,
    val installments: Int? = null, val confidence: Double, val duplicate: Transaction? = null,
)
@Serializable data class ParsedShoppingItem(val name: String, val quantity: Double, val unit: String? = null)
@Serializable data class ShoppingListExtraction(val items: List<ParsedShoppingItem>)
@Serializable data class AiResponse<T>(val mode: String, val data: T)
