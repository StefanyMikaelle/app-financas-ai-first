package com.fina.ai

import com.fina.finance.ReceiptItemDto
import com.fina.finance.TransactionDto
import com.fina.finance.TransactionType
import java.math.BigDecimal
import java.time.LocalDate

enum class AiTask(val path: String) {
    RECEIPT("receipt"), INVOICE("invoice"), SPOKEN_TRANSACTION("spoken-transaction"), SHOPPING_LIST("shopping-list");

    companion object {
        fun fromPath(path: String) = entries.firstOrNull { it.path == path }
    }
}

data class AiRequest(val text: String? = null, val imageBase64: String? = null, val mimeType: String? = null)

data class AiResponse(val mode: String, val data: Any)

data class ReceiptExtraction(
    val type: TransactionType,
    val merchant: String,
    val description: String?,
    val date: LocalDate,
    val total: BigDecimal,
    val categoryId: String,
    val paymentMethod: String?,
    val installments: Int?,
    val items: List<ReceiptItemDto>,
    val confidence: Double,
    val duplicate: TransactionDto? = null,
    val kind: String = "receipt",
)

data class InvoiceInstallment(val current: Int, val total: Int)

data class InvoiceLine(
    val date: LocalDate,
    val description: String,
    val amount: BigDecimal,
    val categoryId: String,
    val installment: InvoiceInstallment?,
    val duplicate: TransactionDto? = null,
)

data class InvoiceExtraction(
    val issuer: String?,
    val dueDate: LocalDate?,
    val transactions: List<InvoiceLine>,
    val confidence: Double,
    val kind: String = "invoice",
)

data class SpokenTransaction(
    val type: TransactionType,
    val amount: BigDecimal,
    val date: LocalDate,
    val description: String,
    val categoryId: String,
    val installments: Int?,
    val confidence: Double,
    val duplicate: TransactionDto? = null,
)

data class ParsedShoppingItem(val name: String, val quantity: Double, val unit: String?)

data class ShoppingListExtraction(val items: List<ParsedShoppingItem>)
