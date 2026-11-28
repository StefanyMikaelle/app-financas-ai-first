package com.fina.api.adapter.config

import com.fina.api.application.port.GoalRepository
import com.fina.api.application.port.ReceiptReader
import com.fina.api.application.port.TransactionRepository
import com.fina.api.application.usecase.CreateGoalUseCase
import com.fina.api.application.usecase.DepositToGoalUseCase
import com.fina.api.application.usecase.ListGoalsUseCase
import com.fina.api.application.usecase.ListTransactionsUseCase
import com.fina.api.application.usecase.MonthlySummaryUseCase
import com.fina.api.application.usecase.ReadReceiptUseCase
import com.fina.api.application.usecase.RegisterTransactionUseCase
import com.fina.api.domain.CategorySuggester
import com.fina.api.domain.DuplicateDetector
import com.fina.api.domain.InstallmentPlanner
import com.fina.api.domain.MonthlySummaryCalculator
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock
import java.time.ZoneId

/** Único lugar que conhece todas as peças: monta domínio e casos de uso sem anotar o núcleo com Spring. */
@Configuration
class UseCaseConfig {
    @Bean fun clock(): Clock = Clock.system(ZoneId.of("America/Sao_Paulo"))
    @Bean fun categorySuggester() = CategorySuggester()
    @Bean fun installmentPlanner() = InstallmentPlanner()
    @Bean fun duplicateDetector() = DuplicateDetector()
    @Bean fun monthlySummaryCalculator() = MonthlySummaryCalculator()

    @Bean fun registerTransaction(r: TransactionRepository, s: CategorySuggester, p: InstallmentPlanner, d: DuplicateDetector) =
        RegisterTransactionUseCase(r, s, p, d)
    @Bean fun listTransactions(r: TransactionRepository) = ListTransactionsUseCase(r)
    @Bean fun monthlySummary(r: TransactionRepository, c: MonthlySummaryCalculator) = MonthlySummaryUseCase(r, c)
    @Bean fun createGoal(r: GoalRepository, clock: Clock) = CreateGoalUseCase(r, clock)
    @Bean fun depositToGoal(r: GoalRepository, clock: Clock) = DepositToGoalUseCase(r, clock)
    @Bean fun listGoals(r: GoalRepository, clock: Clock) = ListGoalsUseCase(r, clock)
    @Bean fun readReceipt(reader: ReceiptReader, r: TransactionRepository, s: CategorySuggester, d: DuplicateDetector) =
        ReadReceiptUseCase(reader, r, s, d)
}
