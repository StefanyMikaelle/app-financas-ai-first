package com.fina.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fina.app.data.CategoryTotal
import com.fina.app.data.Summary
import com.fina.app.data.TransactionDto
import com.fina.app.ui.theme.Expense
import com.fina.app.ui.theme.Income
import java.time.YearMonth

@Composable
fun SectionCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun MonthSelector(month: YearMonth, onChange: (YearMonth) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        IconButton(onClick = { onChange(month.minusMonths(1)) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Mês anterior") }
        Text(monthLabel(month), style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = { onChange(month.plusMonths(1)) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Próximo mês") }
    }
}

/** null = deixar a API sugerir a categoria pela descrição (CategorySuggester). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryPicker(type: String, selected: String?, onSelect: (String?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text("Sugerir automaticamente") })
        CategoriesUi.forType(type).forEach { c ->
            FilterChip(selected = c.id == selected, onClick = { onSelect(c.id) }, label = { Text(c.label) })
        }
    }
}

@Composable
fun TransactionRow(t: TransactionDto) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(10.dp)) { drawCircle(CategoriesUi.of(t.category).color) }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(t.description, fontWeight = FontWeight.SemiBold)
            val parcel = t.installment?.let { " · parcela $it" }.orEmpty()
            Text("${t.categoryLabel} · ${formatDate(t.date)}$parcel", style = MaterialTheme.typography.bodySmall)
        }
        val income = t.type == "INCOME"
        Text((if (income) "+ " else "- ") + brl(t.amount), color = if (income) Income else Expense, fontWeight = FontWeight.Bold)
    }
}

/** Resposta 409 da API: mostra o lançamento parecido e deixa o usuário decidir (confirmDuplicate=true). */
@Composable
fun DuplicateDialog(existing: TransactionDto, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Parece repetido") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Já existe um lançamento parecido:")
                TransactionRow(existing)
                Text("Quer salvar mesmo assim?")
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Salvar mesmo assim") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
fun DonutChart(slices: List<CategoryTotal>, modifier: Modifier = Modifier) {
    val total = slices.sumOf { it.total }.takeIf { it > 0 } ?: return
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(130.dp)) {
            var start = -90f
            val stroke = 26.dp.toPx()
            for (s in slices) {
                val sweep = (s.total / total * 360).toFloat()
                drawArc(
                    CategoriesUi.of(s.category).color, start, sweep, false,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke),
                )
                start += sweep
            }
        }
        Column(Modifier.padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            slices.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(10.dp)) { drawCircle(CategoriesUi.of(s.category).color) }
                    Text(" ${s.label} ${s.percent}%: ${brl(s.total)}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun IncomeExpenseBars(series: List<Summary>) {
    val max = series.maxOfOrNull { maxOf(it.income, it.expenses) }?.takeIf { it > 0 } ?: 1.0
    Row(Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
        series.forEach { m ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Bar((m.income / max).toFloat(), Income)
                    Bar((m.expenses / max).toFloat(), Expense)
                }
                Text(shortMonthLabel(YearMonth.parse(m.month)), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("■ Entradas", color = Income, style = MaterialTheme.typography.labelSmall)
        Text("■ Despesas", color = Expense, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun Bar(fraction: Float, color: Color) {
    Canvas(Modifier.width(14.dp).height((100 * fraction.coerceIn(0.02f, 1f)).dp).padding(horizontal = 1.dp)) {
        drawRect(color)
    }
}
