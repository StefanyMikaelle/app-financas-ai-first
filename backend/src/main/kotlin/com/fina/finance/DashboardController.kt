package com.fina.finance

import com.fina.common.userId
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.time.YearMonth

data class DashboardDto(
    val month: YearMonth,
    val totals: Totals,
    val accumulatedBalance: Double,
    val byCategory: List<CategorySlice>,
    val series: List<MonthSummary>,
    val insights: List<String>,
)

@RestController
@RequestMapping("/api/dashboard")
class DashboardController(private val transactions: TransactionService) {
    @GetMapping
    fun dashboard(@AuthenticationPrincipal jwt: Jwt, @RequestParam(required = false) month: YearMonth?): DashboardDto {
        val list = transactions.list(jwt.userId)
        val today = LocalDate.now()
        val m = month ?: YearMonth.from(today)
        return DashboardDto(
            month = m,
            totals = Insights.summarize(list, m),
            accumulatedBalance = Insights.accumulatedBalance(list, today),
            byCategory = Insights.spendingByCategory(list, m),
            series = Insights.monthlySeries(list, m),
            insights = Insights.monthlyInsights(list, m),
        )
    }
}
