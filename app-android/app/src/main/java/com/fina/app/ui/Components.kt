package com.fina.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.fina.app.data.CategorySlice
import com.fina.app.data.MonthSummary
import com.fina.app.ui.theme.Expense
import com.fina.app.ui.theme.Income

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
fun AiBadge(mode: String, confidence: Double? = null) {
    val label = if (mode == "ia") "Lido pela IA" else "IA simulada (sem chave)"
    AssistChip(onClick = {}, label = { Text(label + (confidence?.let { " · ${(it * 100).toInt()}%" } ?: "")) })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryPicker(type: String, selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CategoriesUi.forType(type).forEach { c ->
            FilterChip(selected = c.id == selected, onClick = { onSelect(c.id) }, label = { Text(c.label) })
        }
    }
}

@Composable
fun DonutChart(slices: List<CategorySlice>, modifier: Modifier = Modifier) {
    val total = slices.sumOf { it.value }.takeIf { it > 0 } ?: return
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(140.dp)) {
            var start = -90f
            val stroke = 28.dp.toPx()
            for (s in slices) {
                val sweep = (s.value / total * 360).toFloat()
                drawArc(
                    CategoriesUi.of(s.categoryId).color, start, sweep, false,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke),
                )
                start += sweep
            }
        }
        Column(Modifier.padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            slices.take(6).forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(10.dp)) { drawCircle(CategoriesUi.of(s.categoryId).color) }
                    Text(" ${s.label}: ${brl(s.value)}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun IncomeExpenseBars(series: List<MonthSummary>) {
    val max = series.maxOfOrNull { maxOf(it.income, it.expense) }?.takeIf { it > 0 } ?: 1.0
    Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
        series.forEach { m ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Bar((m.income / max).toFloat(), Income)
                    Bar((m.expense / max).toFloat(), Expense)
                }
                Text(monthLabel(m.month), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun Bar(fraction: Float, color: Color) {
    Canvas(Modifier.width(10.dp).height((110 * fraction.coerceIn(0.02f, 1f)).dp).padding(horizontal = 1.dp)) {
        drawRect(color)
    }
}
