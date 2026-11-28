package com.fina.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.fina.app.AppViewModel
import com.fina.app.ui.DonutChart
import com.fina.app.ui.IncomeExpenseBars
import com.fina.app.ui.SectionCard
import com.fina.app.ui.brl
import com.fina.app.ui.monthLabel
import com.fina.app.ui.theme.Expense
import com.fina.app.ui.theme.Income
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(vm: AppViewModel) {
    val state = rememberLoad(vm) { vm.api.dashboard(null) }
    val scope = rememberCoroutineScope()
    ScreenList("Olá, ${vm.userName ?: ""}") {
        item { ErrorText(state.error.value) }
        val d = state.data.value ?: return@ScreenList
        item {
            SectionCard {
                Text("Resumo de ${monthLabel(d.month)}", style = MaterialTheme.typography.titleMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Text("Entradas"); Text(brl(d.totals.income), color = Income, fontWeight = FontWeight.Bold) }
                    Column { Text("Saídas"); Text(brl(d.totals.expense), color = Expense, fontWeight = FontWeight.Bold) }
                    Column { Text("Saldo do mês"); Text(brl(d.totals.balance), fontWeight = FontWeight.Bold) }
                }
                Text("Saldo acumulado até hoje: ${brl(d.accumulatedBalance)}", style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            SectionCard {
                Text("Gastos por categoria", style = MaterialTheme.typography.titleMedium)
                if (d.byCategory.isEmpty()) Text("Nenhum gasto neste mês ainda. Use a aba Capturar.") else DonutChart(d.byCategory)
            }
        }
        item {
            SectionCard {
                Text("Entradas × saídas (6 meses)", style = MaterialTheme.typography.titleMedium)
                IncomeExpenseBars(d.series)
            }
        }
        if (d.insights.isNotEmpty()) {
            item {
                SectionCard {
                    Text("Resumo da IA", style = MaterialTheme.typography.titleMedium)
                    d.insights.forEach { Text("• $it") }
                }
            }
        }
        item { TextButton(onClick = { scope.launch { vm.logout() } }) { Text("Sair da conta") } }
    }
}
