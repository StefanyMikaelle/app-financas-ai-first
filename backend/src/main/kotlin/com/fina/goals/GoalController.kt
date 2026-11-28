package com.fina.goals

import com.fina.auth.AppUserRepository
import com.fina.common.toMoney
import com.fina.common.userId
import com.fina.finance.Categories
import com.fina.finance.Goal
import com.fina.finance.GoalRepository
import com.fina.finance.Insights
import com.fina.finance.TransactionService
import jakarta.validation.Valid
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

data class GoalRequest(
    @field:NotBlank @field:Size(max = 120) val name: String,
    @field:DecimalMin("0.01") val targetAmount: BigDecimal,
    @field:DecimalMin("0") val savedAmount: BigDecimal = BigDecimal.ZERO,
    val targetDate: LocalDate,
)

data class DepositRequest(val amount: BigDecimal)

data class ParseGoalRequest(@field:NotBlank @field:Size(max = 500) val text: String)

data class GoalDto(
    val id: UUID,
    val name: String,
    val targetAmount: BigDecimal,
    val savedAmount: BigDecimal,
    val targetDate: LocalDate,
    val createdAt: Instant,
    val plan: GoalPlan,
)

data class CategoryAverage(val categoryId: String, val label: String, val monthlyAverage: Double)

data class CutSimulation(
    val topCategories: List<CategoryAverage>,
    val categoryId: String?,
    val percent: Int,
    val monthlyCut: Double,
    val onlyCut: Projection?,
    val withCut: Projection?,
)

@RestController
@RequestMapping("/api/goals")
class GoalController(
    private val goals: GoalRepository,
    private val users: AppUserRepository,
    private val transactions: TransactionService,
) {
    @GetMapping
    @Transactional(readOnly = true)
    fun list(@AuthenticationPrincipal jwt: Jwt) = goals.findByUserIdOrderByCreatedAtAsc(jwt.userId).map { it.toDto() }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    fun create(@AuthenticationPrincipal jwt: Jwt, @Valid @RequestBody body: GoalRequest): GoalDto =
        goals.save(
            Goal(
                user = users.getReferenceById(jwt.userId),
                name = body.name.trim(),
                targetAmount = body.targetAmount.toMoney(),
                savedAmount = body.savedAmount.toMoney(),
                targetDate = body.targetDate,
            ),
        ).toDto()

    @PutMapping("/{id}")
    @Transactional
    fun update(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @Valid @RequestBody body: GoalRequest): GoalDto {
        val goal = find(jwt, id)
        goal.name = body.name.trim()
        goal.targetAmount = body.targetAmount.toMoney()
        goal.savedAmount = body.savedAmount.toMoney()
        goal.targetDate = body.targetDate
        return goal.toDto()
    }

    @PostMapping("/{id}/deposit")
    @Transactional
    fun deposit(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @RequestBody body: DepositRequest): GoalDto {
        val goal = find(jwt, id)
        goal.savedAmount = goal.savedAmount.add(body.amount).max(BigDecimal.ZERO).toMoney()
        return goal.toDto()
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    fun delete(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID) = goals.delete(find(jwt, id))

    @PostMapping("/parse")
    fun parse(@Valid @RequestBody body: ParseGoalRequest) = GoalLogic.parse(body.text, LocalDate.now())

    @GetMapping("/{id}/simulation")
    @Transactional(readOnly = true)
    fun simulate(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable id: UUID,
        @RequestParam(required = false) categoryId: String?,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) percent: Int,
    ): CutSimulation {
        val goal = find(jwt, id)
        val today = LocalDate.now()
        val plan = goal.plan(today)
        val averages = Insights.averageMonthlyByCategory(transactions.list(jwt.userId), YearMonth.from(today))
        val top = averages.entries.sortedByDescending { it.value }.take(5)
            .map { CategoryAverage(it.key, Categories.label(it.key), it.value) }
        val selected = categoryId?.takeIf { it in averages } ?: top.firstOrNull()?.categoryId
        val pct = percent.coerceIn(1, 100)
        val monthlyCut = selected?.let { (averages[it] ?: 0.0) * pct / 100 } ?: 0.0
        return CutSimulation(
            topCategories = top,
            categoryId = selected,
            percent = pct,
            monthlyCut = monthlyCut,
            onlyCut = GoalLogic.projectCompletion(plan.remaining, monthlyCut, today),
            withCut = GoalLogic.projectCompletion(plan.remaining, plan.perMonth + monthlyCut, today),
        )
    }

    private fun find(jwt: Jwt, id: UUID) =
        goals.findByIdAndUserId(id, jwt.userId) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Meta não encontrada.")

    private fun Goal.plan(today: LocalDate) = GoalLogic.plan(targetAmount.toDouble(), savedAmount.toDouble(), targetDate, today)

    private fun Goal.toDto() = GoalDto(id, name, targetAmount, savedAmount, targetDate, createdAt, plan(LocalDate.now()))
}
