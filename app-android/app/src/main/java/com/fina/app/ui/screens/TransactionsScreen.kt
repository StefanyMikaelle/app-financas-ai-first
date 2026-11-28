package com.fina.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fina.app.AppViewModel
import com.fina.app.data.ApiFactory
import com.fina.app.data.SaveTransactionsRequest
import com.fina.app.data.Transaction
import com.fina.app.data.TransactionDraft
import com.fina.app.ui.CategoriesUi
import com.fina.app.ui.CategoryPicker
import com.fina.app.ui.SectionCard
import com.fina.app.ui.brl
import com.fina.app.ui.formatDate
import com.fina.app.ui.formatQty
import com.fina.app.ui.parseAmount
import com.fina.app.ui.theme.Expense
import com.fina.app.ui.theme.Income
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun TransactionsScreen(vm: AppViewModel) {
    val state = rememberLoad(vm) { vm.api.transactions() }
    var adding by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Transaction?>(null) }
    val scope = rememberCoroutineScope()

    ScreenList("Lançamentos") {
        item { Button(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Lançamento manual") } }
        item { ErrorText(state.error.value) }
        val list = state.data.value.orEmpty()
        if (list.isEmpty() && !state.loading.value) item { Text("Nenhum lançamento ainda.") }
        items(list, key = { it.id }) { t ->
            SectionCard(Modifier.clickable { selected = t }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t.description, fontWeight = FontWeight.SemiBold)
                        val parcel = t.installment?.let { " · ${it.current}/${it.total}" }.orEmpty()
                        Text("${CategoriesUi.of(t.categoryId).label} · ${formatDate(t.date)}$parcel", style = MaterialTheme.typography.bodySmall)
                    }
                    val income = t.type == "ENTRADA"
                    Text((if (income) "+ " else "- ") + brl(t.amount), color = if (income) Income else Expense, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (adding) ManualDialog(vm) { adding = false }
    selected?.let { t ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(t.description) },
            text = {
                Column {
                    Text("${brl(t.amount)} em ${formatDate(t.date)}")
                    t.merchant?.let { Text("Estabelecimento: $it") }
                    t.items.forEach { Text("• ${it.name} (${formatQty(it.quantity)}) ${brl(it.total)}", style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching { vm.api.deleteTransaction(t.id, wholeGroup = t.installment != null) }
                        selected = null
                        vm.changed()
                    }
                }) { Text(if (t.installment != null) "Excluir todas as parcelas" else "Excluir", color = Expense) }
            },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("Fechar") } },
        )
    }
}

@Composable
private fun ManualDialog(vm: AppViewModel, onClose: () -> Unit) {
    var type by remember { mutableStateOf("SAIDA") }
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var category by remember { mutableStateOf("outros") }
    var installments by remember { mutableStateOf("1") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Novo lançamento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(type == "SAIDA", { type = "SAIDA"; category = "outros" }, { Text("Saída") })
                    FilterChip(type == "ENTRADA", { type = "ENTRADA"; category = "outras_entradas" }, { Text("Entrada") })
                }
                OutlinedTextField(amount, { amount = it }, label = { Text("Valor (R$)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                OutlinedTextField(description, { description = it }, label = { Text("Descrição") })
                OutlinedTextField(date, { date = it }, label = { Text("Data (AAAA-MM-DD)") })
                if (type == "SAIDA") {
                    OutlinedTextField(installments, { installments = it.filter(Char::isDigit) }, label = { Text("Parcelas") })
                }
                CategoryPicker(type, category) { category = it }
                ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                val value = parseAmount(amount)
                val parsedDate = runCatching { LocalDate.parse(date) }.getOrNull()
                if (value == null || value <= 0 || description.isBlank() || parsedDate == null) {
                    error = "Preencha valor, descrição e data válidos."
                    return@TextButton
                }
                busy = true
                scope.launch {
                    runCatching {
                        vm.api.saveTransactions(
                            SaveTransactionsRequest(
                                listOf(
                                    TransactionDraft(
                                        type, value, parsedDate.toString(), description.trim(), categoryId = category,
                                        installments = installments.toIntOrNull()?.coerceIn(1, 72) ?: 1,
                                    ),
                                ),
                            ),
                        )
                    }.onSuccess { vm.changed(); onClose() }.onFailure { error = ApiFactory.messageOf(it) }
                    busy = false
                }
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancelar") } },
    )
}

