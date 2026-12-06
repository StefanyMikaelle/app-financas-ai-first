package com.fina.app.domain

import java.time.Year
import java.time.YearMonth

data class CategoryTotal(val category: Category, val total: Money, val percent: Int)

data class MonthlySummary(
    val month: YearMonth,
    val income: Money,
    val expenses: Money,
    val byCategory: List<CategoryTotal>,
) {
    val balance get() = income - expenses
}

data class YearSummary(
    val year: Year,
    val income: Money,
    val expenses: Money,
    val byCategory: List<CategoryTotal>,
    val months: List<MonthlySummary>,
) {
    val balance get() = income - expenses
}

/** Fecha o mês ou o ano: entradas, saídas e gastos por categoria (maior primeiro). */
class MonthlySummaryCalculator {
    fun summarize(month: YearMonth, transactions: List<Transaction>): MonthlySummary {
        val t = totals(transactions.filter { YearMonth.from(it.date) == month })
        return MonthlySummary(month, t.income, t.expenses, t.byCategory)
    }

    /** Totais do ano e um resumo para cada um dos 12 meses. */
    fun summarizeYear(year: Year, transactions: List<Transaction>): YearSummary {
        val t = totals(transactions.filter { it.date.year == year.value })
        return YearSummary(year, t.income, t.expenses, t.byCategory, (1..12).map { summarize(year.atMonth(it), transactions) })
    }

    private class Totals(val income: Money, val expenses: Money, val byCategory: List<CategoryTotal>)

    private fun totals(transactions: List<Transaction>): Totals {
        val expenses = transactions.filter { it.type == TransactionType.EXPENSE }
        val totalExpenses = expenses.map { it.amount }.sum()
        val byCategory = expenses.groupBy { it.category }
            .map { (category, list) ->
                val total = list.map { it.amount }.sum()
                CategoryTotal(category, total, if (totalExpenses.isPositive) ((total.cents * 100) / totalExpenses.cents).toInt() else 0)
            }
            .sortedByDescending { it.total }
        return Totals(transactions.filter { it.type == TransactionType.INCOME }.map { it.amount }.sum(), totalExpenses, byCategory)
    }
}
