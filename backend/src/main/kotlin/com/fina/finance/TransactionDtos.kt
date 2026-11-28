package com.fina.finance

import jakarta.validation.Valid
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class InstallmentDto(val current: Int, val total: Int, val groupId: UUID?)

data class ReceiptItemDto(
    @field:NotBlank val name: String,
    val quantity: Double = 1.0,
    val unitPrice: BigDecimal? = null,
    val total: BigDecimal,
)

data class TransactionDto(
    val id: UUID,
    val type: TransactionType,
    val amount: BigDecimal,
    val date: LocalDate,
    val description: String,
    val merchant: String?,
    val categoryId: String,
    val source: TransactionSource,
    val installment: InstallmentDto?,
    val items: List<ReceiptItemDto>,
    val aiConfidence: Double?,
    val createdAt: Instant,
)

data class TransactionDraft(
    val type: TransactionType,
    @field:DecimalMin("0.01") val amount: BigDecimal,
    val date: LocalDate,
    @field:NotBlank @field:Size(max = 200) val description: String,
    @field:Size(max = 200) val merchant: String? = null,
    @field:NotBlank val categoryId: String,
    @field:Min(1) @field:Max(72) val installments: Int = 1,
    @field:Min(1) val installmentStart: Int = 1,
    val source: TransactionSource = TransactionSource.MANUAL,
    @field:Valid val items: List<ReceiptItemDto> = emptyList(),
    val aiConfidence: Double? = null,
)

data class CategoryRuleDto(@field:NotBlank val pattern: String, @field:NotBlank val categoryId: String)

data class SaveTransactionsRequest(
    @field:Valid @field:NotEmpty @field:Size(max = 200) val drafts: List<TransactionDraft>,
    @field:Valid val learnRules: List<CategoryRuleDto> = emptyList(),
)

data class SaveTransactionsResponse(val transactions: List<TransactionDto>, val reconciledShoppingItems: Int)

fun ReceiptItem.toDto() = ReceiptItemDto(name, quantity, unitPrice, total)

fun FinTransaction.toDto() = TransactionDto(
    id = id,
    type = type,
    amount = amount,
    date = date,
    description = description,
    merchant = merchant,
    categoryId = categoryId,
    source = source,
    installment = installmentTotal?.let { InstallmentDto(installmentCurrent ?: 1, it, installmentGroup) },
    items = items.map { it.toDto() },
    aiConfidence = aiConfidence,
    createdAt = createdAt,
)
