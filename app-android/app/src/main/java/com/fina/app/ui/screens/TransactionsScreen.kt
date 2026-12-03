package com.fina.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fina.app.AppViewModel
import com.fina.app.data.RegisterOutcome
import com.fina.app.data.RegisterTransactionRequest
import com.fina.app.data.TransactionDto
import com.fina.app.ui.CategoryPicker
import com.fina.app.ui.DuplicateDialog
import com.fina.app.ui.MonthSelector
import com.fina.app.ui.SectionCard
import com.fina.app.ui.TransactionRow
import com.fina.app.ui.parseAmount
import com.fina.app.ui.today
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun TransactionsScreen(vm: AppViewModel) {
    val month = vm.transactionsMonth
    val state = rememberLoad(vm, key = month) { vm.api.transactions(month.toString()) }
    var adding by remember { mutableStateOf(false) }
    var lastSaved by remember { mutableStateOf<String?>(null) }

    ScreenList("Lançamentos") {
        item { Button(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Novo lançamento") } }
        lastSaved?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
        item { MonthSelector(month) { vm.showTransactionsOf(it) } }
        item { ErrorText(state.error.value) }
        val list = state.data.value.orEmpty()
        if (list.isEmpty() && !state.loading.value && state.error.value == null) item { Text("Nenhum lançamento neste mês.") }
        items(list, key = { it.id }) { t -> SectionCard { TransactionRow(t) } }
    }

    if (adding) {
        TransactionDialog(vm, onClose = { adding = false }) { saved ->
            adding = false
            val first = saved.first()
            lastSaved = if (saved.size > 1) "Salvo em ${saved.size} parcelas (${first.categoryLabel})." else "Salvo em ${first.categoryLabel}."
            vm.showTransactionsOf(YearMonth.from(LocalDate.parse(first.date)))
        }
    }
}

@Composable
private fun TransactionDialog(vm: AppViewModel, onClose: () -> Unit, onSaved: (List<TransactionDto>) -> Unit) {
    var type by remember { mutableStateOf("EXPENSE") }
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(today().toString()) }
    var category by remember { mutableStateOf<String?>(null) }
    var installments by remember { mutableStateOf("1") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var duplicateOf by remember { mutableStateOf<Pair<RegisterTransactionRequest, TransactionDto>?>(null) }
    val scope = rememberCoroutineScope()

    fun send(request: RegisterTransactionRequest) {
        busy = true
        scope.launch {
            when (val outcome = vm.register(request)) {
                is RegisterOutcome.Saved -> onSaved(outcome.transactions)
                is RegisterOutcome.Duplicate -> duplicateOf = request to outcome.existing
                is RegisterOutcome.Failed -> error = outcome.message
            }
            busy = false
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Novo lançamento") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(type == "EXPENSE", { type = "EXPENSE"; category = null }, { Text("Despesa") })
                    FilterChip(type == "INCOME", { type = "INCOME"; category = null; installments = "1" }, { Text("Entrada") })
                }
                OutlinedTextField(
                    amount, { amount = it }, label = { Text("Valor (R$)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                OutlinedTextField(description, { description = it }, label = { Text("Descrição") }, singleLine = true)
                OutlinedTextField(date, { date = it }, label = { Text("Data (AAAA-MM-DD)") }, singleLine = true)
                if (type == "EXPENSE") {
                    OutlinedTextField(
                        installments, { installments = it.filter(Char::isDigit) }, label = { Text("Parcelas (1 a 72)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                Text("Categoria", style = MaterialTheme.typography.labelLarge)
                CategoryPicker(type, category) { category = it }
                ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                val value = parseAmount(amount)
                val parsedDate = runCatching { LocalDate.parse(date.trim()) }.getOrNull()
                val count = installments.toIntOrNull()
                if (value == null || description.isBlank() || parsedDate == null) {
                    error = "Preencha valor, descrição e data (AAAA-MM-DD)."
                    return@TextButton
                }
                if (count == null) {
                    error = "Parcelas: informe um número de 1 a 72."
                    return@TextButton
                }
                // Validações de valor, parcelas e categoria ficam com a API (400/422) e aparecem aqui.
                send(RegisterTransactionRequest(type, value, parsedDate.toString(), description.trim(), category, count))
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancelar") } },
    )

    duplicateOf?.let { (request, existing) ->
        DuplicateDialog(
            existing,
            onConfirm = { duplicateOf = null; send(request.copy(confirmDuplicate = true)) },
            onDismiss = { duplicateOf = null },
        )
    }
}
