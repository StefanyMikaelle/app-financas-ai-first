package com.fina.shopping

import com.fina.common.userId
import com.fina.finance.ShoppingItem
import jakarta.validation.Valid
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Size
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal
import java.util.UUID

data class ShoppingItemDto(
    val id: UUID,
    val name: String,
    val quantity: Double,
    val unit: String?,
    val estimatedPrice: BigDecimal?,
    val purchased: Boolean,
    val paidPrice: BigDecimal?,
)

data class ShoppingListDto(val items: List<ShoppingItemDto>, val totals: ShoppingTotals)

data class AddItemsRequest(@field:NotEmpty @field:Size(max = 100) val items: List<NewShoppingItem>)

data class UpdateItemRequest(val purchased: Boolean? = null, val quantity: Double? = null)

data class ReconcileRequest(val transactionId: UUID)

data class ReconcileResponse(val reconciled: Int, val list: ShoppingListDto)

@RestController
@RequestMapping("/api/shopping")
class ShoppingController(private val service: ShoppingService) {
    @GetMapping
    fun list(@AuthenticationPrincipal jwt: Jwt) = listDto(jwt.userId)

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    fun add(@AuthenticationPrincipal jwt: Jwt, @Valid @RequestBody body: AddItemsRequest): ShoppingListDto {
        service.add(jwt.userId, body.items)
        return listDto(jwt.userId)
    }

    @PatchMapping("/items/{id}")
    fun update(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestBody body: UpdateItemRequest) =
        service.update(jwt.userId, id, body.purchased, body.quantity).toDto()

    @DeleteMapping("/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID) = service.delete(jwt.userId, id)

    @DeleteMapping("/items/purchased")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun clearPurchased(@AuthenticationPrincipal jwt: Jwt) = service.clearPurchased(jwt.userId)

    @PostMapping("/reconcile")
    fun reconcile(@AuthenticationPrincipal jwt: Jwt, @RequestBody body: ReconcileRequest) =
        ReconcileResponse(service.reconcileWithTransaction(jwt.userId, body.transactionId), listDto(jwt.userId))

    private fun listDto(userId: Long): ShoppingListDto {
        val items = service.list(userId)
        return ShoppingListDto(items.map { it.toDto() }, ShoppingService.totals(items))
    }

    private fun ShoppingItem.toDto() = ShoppingItemDto(id, name, quantity, unit, estimatedPrice, purchased, paidPrice)
}
