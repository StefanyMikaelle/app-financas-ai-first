package com.fina.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.fina.app.AppViewModel
import com.fina.app.ui.DonutChart
import com.fina.app.ui.IncomeExpenseBars
import com.fina.app.ui.MonthSelector
import com.fina.app.ui.SectionCard
import com.fina.app.ui.brl
import com.fina.app.ui.currentMonth
import com.fina.app.ui.theme.Expense
import com.fina.app.ui.theme.Income
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.time.YearMonth

@Composable
fun DashboardScreen(vm: AppViewModel) {
    var monthText by rememberSaveable { mutableStateOf(currentMonth().toString()) }
    val month = YearMonth.parse(monthText)
    // Resumo do mês escolhido e dos 2 anteriores (GET /api/summary?month=AAAA-MM), para o gráfico de barras.
    val state = rememberLoad(vm, key = monthText) {
        coroutineScope {
            (2 downTo 0).map { back -> async { vm.api.summary(month.minusMonths(back.toLong()).toString()) } }.awaitAll()
        }
    }
    var editingUrl by rememberSaveable { mutableStateOf(false) }

    ScreenList("Fina") {
        item { MonthSelector(month) { monthText = it.toString() } }
        item { ErrorText(state.error.value) }
        val series = state.data.value
        if (series != null) {
            val s = series.last()
            item {
                SectionCard {
                    Text("Resumo do mês", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column { Text("Entradas"); Text(brl(s.income), color = Income, fontWeight = FontWeight.Bold) }
                        Column { Text("Despesas"); Text(brl(s.expenses), color = Expense, fontWeight = FontWeight.Bold) }
                        Column { Text("Saldo"); Text(brl(s.balance), fontWeight = FontWeight.Bold, color = if (s.balance < 0) Expense else Income) }
                    }
                }
            }
            item {
                SectionCard {
                    Text("Despesas por categoria", style = MaterialTheme.typography.titleMedium)
                    if (s.byCategory.isEmpty()) Text("Nenhuma despesa neste mês.") else DonutChart(s.byCategory)
                }
            }
            item {
                SectionCard {
                    Text("Entradas × despesas (3 meses)", style = MaterialTheme.typography.titleMedium)
                    IncomeExpenseBars(series)
                }
            }
        }
        item {
            SectionCard {
                Text("Servidor da API", style = MaterialTheme.typography.titleSmall)
                Text(vm.baseUrl, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { editingUrl = true }) { Text("Alterar endereço") }
            }
        }
    }

    if (editingUrl) {
        var url by rememberSaveable { mutableStateOf(vm.baseUrl) }
        var invalid by rememberSaveable { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { editingUrl = false },
            title = { Text("Endereço da API") },
            text = {
                Column {
                    Text("Emulador: http://10.0.2.2:8080/\nCelular: http://IP-DO-COMPUTADOR:8080/", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(url, { url = it; invalid = false }, singleLine = true, modifier = Modifier.fillMaxWidth(), isError = invalid)
                    if (invalid) ErrorText("Endereço inválido. Use http://HOST:8080/")
                }
            },
            confirmButton = { TextButton(onClick = { if (vm.changeBaseUrl(url)) editingUrl = false else invalid = true }) { Text("Salvar") } },
            dismissButton = { TextButton(onClick = { editingUrl = false }) { Text("Cancelar") } },
        )
    }
}
