package com.fina.api.adapter.web

import com.fina.api.application.usecase.CreateGoalUseCase
import com.fina.api.application.usecase.DepositToGoalUseCase
import com.fina.api.application.usecase.ListGoalsUseCase
import com.fina.api.application.usecase.ListTransactionsUseCase
import com.fina.api.application.usecase.MonthlySummaryUseCase
import com.fina.api.application.usecase.ReadReceiptUseCase
import com.fina.api.application.usecase.RegisterTransactionCommand
import com.fina.api.application.usecase.RegisterTransactionResult
import com.fina.api.application.usecase.RegisterTransactionUseCase
import com.fina.api.domain.Category
import com.fina.api.domain.Money
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.Clock
import java.time.YearMonth
import java.util.UUID

/** Controllers finos: convertem HTTP <-> comando e delegam ao caso de uso. Nenhuma regra de negócio aqui. */
@RestController
@RequestMapping("/api/transactions")
class TransactionController(
    private val register: RegisterTransactionUseCase,
    private val list: ListTransactionsUseCase,
    private val clock: Clock,
) {
    @GetMapping
    fun list(@RequestParam(required = false) month: YearMonth?) =
        list.execute(month ?: YearMonth.now(clock)).map(TransactionResponse::of)

    @PostMapping
    fun register(@Valid @RequestBody body: RegisterTransactionRequest): ResponseEntity<Any> {
        val command = RegisterTransactionCommand(
            body.type, Money.of(body.amount), body.date, body.description, body.category, body.installments, body.confirmDuplicate,
        )
        return when (val result = register.execute(command)) {
            is RegisterTransactionResult.Saved ->
                ResponseEntity.status(HttpStatus.CREATED).body(result.transactions.map(TransactionResponse::of))
            is RegisterTransactionResult.DuplicateSuspected ->
                ResponseEntity.status(HttpStatus.CONFLICT).body(DuplicateResponse(
                    "Parece repetido. Envie confirmDuplicate=true para salvar mesmo assim.",
                    TransactionResponse.of(result.existing),
                ))
        }
    }
}

@RestController
@RequestMapping("/api/summary")
class SummaryController(private val summary: MonthlySummaryUseCase, private val clock: Clock) {
    @GetMapping
    fun summary(@RequestParam(required = false) month: YearMonth?) = SummaryResponse.of(summary.execute(month ?: YearMonth.now(clock)))
}

@RestController
@RequestMapping("/api/categories")
class CategoryController {
    @GetMapping
    fun list() = Category.entries.map { CategoryResponse(it, it.label, it.type) }
}

@RestController
@RequestMapping("/api/goals")
class GoalController(
    private val create: CreateGoalUseCase,
    private val deposit: DepositToGoalUseCase,
    private val list: ListGoalsUseCase,
) {
    @GetMapping
    fun list() = list.execute().map(GoalResponse::of)

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody body: CreateGoalRequest) = GoalResponse.of(create.execute(body.name, Money.of(body.target), body.deadline))

    @PostMapping("/{id}/deposits")
    fun deposit(@PathVariable id: UUID, @Valid @RequestBody body: DepositRequest) = GoalResponse.of(deposit.execute(id, Money.of(body.amount)))
}

@RestController
@RequestMapping("/api/receipts")
class ReceiptController(private val read: ReadReceiptUseCase) {
    @PostMapping("/read")
    fun read(@Valid @RequestBody body: ReadReceiptRequest) = ReceiptSuggestionResponse.of(read.execute(body.content))
}
