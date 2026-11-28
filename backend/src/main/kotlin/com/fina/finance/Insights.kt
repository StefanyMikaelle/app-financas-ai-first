package com.fina.finance

import com.fina.common.formatBRL
import com.fina.common.round2
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

data class Totals(val income: Double, val expense: Double, val balance: Double)

data class CategorySlice(val categoryId: String, val label: String, val value: Double)

data class MonthSummary(val month: YearMonth, val income: Double, val expense: Double, val balance: Double)

object Insights {
    fun summarize(list: List<FinTransaction>, month: YearMonth? = null): Totals {
        var income = 0.0
        var expense = 0.0
        for (t in list) {
            if (month != null && YearMonth.from(t.date) != month) continue
            if (t.type == TransactionType.ENTRADA) income += t.amount.toDouble() else expense += t.amount.toDouble()
        }
        return Totals(round2(income), round2(expense), round2(income - expense))
    }

    /** Balance up to today: future installments don't reduce what the user has now. */
    fun accumulatedBalance(list: List<FinTransaction>, today: LocalDate) =
        summarize(list.filter { !it.date.isAfter(today) }).balance

    fun spendingByCategory(list: List<FinTransaction>, month: YearMonth): List<CategorySlice> =
        list.filter { it.type == TransactionType.SAIDA && YearMonth.from(it.date) == month }
            .groupBy { it.categoryId }
            .map { (id, txs) -> CategorySlice(id, Categories.label(id), round2(txs.sumOf { it.amount.toDouble() })) }
            .sortedByDescending { it.value }

    fun lastMonths(reference: YearMonth, count: Int) = (count - 1 downTo 0).map { reference.minusMonths(it.toLong()) }

    fun monthlySeries(list: List<FinTransaction>, reference: YearMonth, count: Int = 6) =
        lastMonths(reference, count).map { m -> summarize(list, m).let { MonthSummary(m, it.income, it.expense, it.balance) } }

    fun averageMonthlyByCategory(list: List<FinTransaction>, reference: YearMonth, months: Int = 3): Map<String, Double> {
        val result = mutableMapOf<String, Double>()
        for (m in lastMonths(reference, months)) {
            for (s in spendingByCategory(list, m)) result.merge(s.categoryId, s.value / months, Double::plus)
        }
        return result.mapValues { round2(it.value) }
    }

    fun monthlyInsights(list: List<FinTransaction>, month: YearMonth): List<String> {
        val current = summarize(list, month)
        if (current.income == 0.0 && current.expense == 0.0) {
            return listOf("Ainda não há lançamentos neste mês. Fotografe um recibo ou dite um gasto para começar.")
        }
        val previousMonth = month.minusMonths(1)
        val previous = summarize(list, previousMonth)
        val slices = spendingByCategory(list, month)
        val previousSlices = spendingByCategory(list, previousMonth).associate { it.categoryId to it.value }
        val insights = mutableListOf<String>()

        if (current.income > 0) {
            val rate = current.balance / current.income
            insights += if (rate >= 0) "Você guardou ${(rate * 100).roundToInt()}% do que entrou este mês (${formatBRL(current.balance)})."
            else "Seus gastos passaram as entradas em ${formatBRL(-current.balance)}. Vale rever as maiores categorias."
        }
        slices.firstOrNull()?.takeIf { current.expense > 0 }?.let {
            insights += "${it.label} é sua maior categoria: ${formatBRL(it.value)} (${(it.value / current.expense * 100).roundToInt()}% dos gastos)."
        }
        slices.firstOrNull { s ->
            val before = previousSlices[s.categoryId] ?: 0.0
            before > 0 && s.value > before * 1.2 && s.value - before > 50
        }?.let { s ->
            insights += "${s.label} subiu ${((s.value / previousSlices.getValue(s.categoryId) - 1) * 100).roundToInt()}% em relação ao mês passado."
        }
        if (previous.expense > 0 && current.expense < previous.expense) {
            insights += "Você gastou ${formatBRL(previous.expense - current.expense)} a menos que no mês passado."
        }
        slices.firstOrNull { it.categoryId == "assinaturas" }?.let {
            insights += "Assinaturas somam ${formatBRL(it.value)}/mês — revise as que você usa pouco."
        }
        return insights
    }
}
