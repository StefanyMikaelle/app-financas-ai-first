package com.fina.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fina.app.AppViewModel
import com.fina.app.data.Summary
import com.fina.app.ui.DonutChart
import com.fina.app.ui.IncomeExpenseBars
import com.fina.app.ui.MonthSelector
import com.fina.app.ui.SectionCard
import com.fina.app.ui.YearSelector
import com.fina.app.ui.brl
import com.fina.app.ui.currentMonth
import com.fina.app.ui.monthInitials
import com.fina.app.ui.monthLabel
import com.fina.app.ui.theme.Expense
import com.fina.app.ui.theme.Income
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.time.Year
import java.time.YearMonth

@Composable
fun DashboardScreen(vm: AppViewModel) {
    var yearly by rememberSaveable { mutableStateOf(false) }
    var monthText by rememberSaveable { mutableStateOf(currentMonth().toString()) }
    var yearValue by rememberSaveable { mutableStateOf(currentMonth().year) }

    ScreenList("Fina") {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!yearly, { yearly = false }, { Text("Mês") })
                FilterChip(yearly, { yearly = true }, { Text("Ano") })
            }
        }
        if (yearly) yearContent(vm, Year.of(yearValue)) { yearValue = it.value }
        else monthContent(vm, YearMonth.parse(monthText)) { monthText = it.toString() }
    }
}

private fun LazyListScope.monthContent(vm: AppViewModel, month: YearMonth, onMonth: (YearMonth) -> Unit) {
    item { MonthSelector(month, onMonth) }
    item {
        // Resumo do mês escolhido e dos 2 anteriores, para o gráfico de barras.
        val state = rememberLoad(vm, key = month) {
            coroutineScope { (2 downTo 0).map { back -> async { vm.store.summary(month.minusMonths(back.toLong())) } }.awaitAll() }
        }
        ErrorText(state.error.value)
        state.data.value?.let { series ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Totals("Resumo do mês", series.last())
                Categories(series.last(), "Nenhuma despesa neste mês.")
                SectionCard {
                    Text("Entradas × despesas (3 meses)", style = MaterialTheme.typography.titleMedium)
                    IncomeExpenseBars(series)
                }
            }
        }
    }
}

private fun LazyListScope.yearContent(vm: AppViewModel, year: Year, onYear: (Year) -> Unit) {
    item { YearSelector(year, onYear) }
    item {
        val state = rememberLoad(vm, key = year) { vm.store.yearSummary(year) }
        ErrorText(state.error.value)
        state.data.value?.let { s ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Totals("Resumo de ${s.year}", s.total)
                Categories(s.total, "Nenhuma despesa neste ano.")
                SectionCard {
                    Text("Entradas × despesas por mês", style = MaterialTheme.typography.titleMedium)
                    IncomeExpenseBars(s.months, barWidth = 9.dp) { monthInitials(YearMonth.parse(it.month)) }
                }
                SectionCard {
                    Text("Despesas mês a mês", style = MaterialTheme.typography.titleMedium)
                    s.months.forEach { m ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(monthLabel(YearMonth.parse(m.month)).substringBefore(" de "))
                            Text(brl(m.expenses), color = if (m.expenses > 0) Expense else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Totals(title: String, s: Summary) {
    SectionCard {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column { Text("Entradas"); Text(brl(s.income), color = Income, fontWeight = FontWeight.Bold) }
            Column { Text("Despesas"); Text(brl(s.expenses), color = Expense, fontWeight = FontWeight.Bold) }
            Column { Text("Saldo"); Text(brl(s.balance), fontWeight = FontWeight.Bold, color = if (s.balance < 0) Expense else Income) }
        }
    }
}

@Composable
private fun Categories(s: Summary, empty: String) {
    SectionCard {
        Text("Despesas por categoria", style = MaterialTheme.typography.titleMedium)
        if (s.byCategory.isEmpty()) Text(empty) else DonutChart(s.byCategory)
    }
}
