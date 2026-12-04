package com.fina.app.domain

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

/** Fecha o mês: entradas, saídas e gastos por categoria (maior primeiro). */
class MonthlySummaryCalculator {
    fun summarize(month: YearMonth, transactions: List<Transaction>): MonthlySummary {
        val ofMonth = transactions.filter { YearMonth.from(it.date) == month }
        val expenses = ofMonth.filter { it.type == TransactionType.EXPENSE }
        val totalExpenses = expenses.map { it.amount }.sum()
        val byCategory = expenses.groupBy { it.category }
            .map { (category, list) ->
                val total = list.map { it.amount }.sum()
                CategoryTotal(category, total, if (totalExpenses.isPositive) ((total.cents * 100) / totalExpenses.cents).toInt() else 0)
            }
            .sortedByDescending { it.total }
        return MonthlySummary(
            month = month,
            income = ofMonth.filter { it.type == TransactionType.INCOME }.map { it.amount }.sum(),
            expenses = totalExpenses,
            byCategory = byCategory,
        )
    }
}
