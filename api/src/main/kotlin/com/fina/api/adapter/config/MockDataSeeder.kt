package com.fina.api.adapter.config

import com.fina.api.application.port.GoalRepository
import com.fina.api.application.port.TransactionRepository
import com.fina.api.domain.Category
import com.fina.api.domain.Goal
import com.fina.api.domain.InstallmentPlanner
import com.fina.api.domain.Money
import com.fina.api.domain.TransactionDraft
import com.fina.api.domain.TransactionType
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

/** Dados mockados: 3 meses de lançamentos e 2 metas, relativos à data de hoje. Desligue com fina.seed.enabled=false. */
@Component
@ConditionalOnProperty("fina.seed.enabled", havingValue = "true")
class MockDataSeeder(
    private val transactions: TransactionRepository,
    private val goals: GoalRepository,
    private val planner: InstallmentPlanner,
    private val clock: Clock,
) : ApplicationRunner {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        val today = LocalDate.now(clock)
        val drafts = (2 downTo 0).flatMap { back -> month(YearMonth.from(today).minusMonths(back.toLong()), today) } +
            TransactionDraft(TransactionType.EXPENSE, Money.of("1800.00"), today.minusMonths(2).withDayOfMonth(15),
                "Tv 4k", Category.SHOPPING, installments = 10)
        val saved = transactions.saveAll(drafts.flatMap(planner::plan))
        goals.save(Goal(name = "Notebook", target = Money.of("4000.00"), saved = Money.of("500.00"), deadline = today.plusMonths(8)))
        goals.save(Goal(name = "Reserva de emergência", target = Money.of("3000.00"), saved = Money.of("3000.00"), deadline = today.plusMonths(2)))
        log.info("Dados mockados carregados: {} lançamentos e 2 metas.", saved.size)
    }

    private fun month(month: YearMonth, today: LocalDate): List<TransactionDraft> {
        fun day(d: Int) = month.atDay(d.coerceAtMost(month.lengthOfMonth()))
        fun e(amount: String, d: Int, desc: String, c: Category) = TransactionDraft(TransactionType.EXPENSE, Money.of(amount), day(d), desc, c)
        return listOf(
            TransactionDraft(TransactionType.INCOME, Money.of("5200.00"), day(5), "Salário", Category.SALARY),
            e("1200.00", 10, "Aluguel", Category.HOUSING),
            e("187.40", 8, "Supermercado Bom Preço", Category.MARKET),
            e("156.30", 20, "Atacadão", Category.MARKET),
            e("161.10", 12, "Restaurante Sabor Caseiro", Category.FOOD),
            e("58.90", 18, "iFood", Category.FOOD),
            e("127.50", 14, "Combustível", Category.TRANSPORT),
            e("32.80", 22, "Uber", Category.TRANSPORT),
            e("55.90", 3, "Netflix", Category.SUBSCRIPTIONS),
        ).filter { !it.date.isAfter(today) }
    }
}
