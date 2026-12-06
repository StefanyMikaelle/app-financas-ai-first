package com.fina.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.fina.app.data.FinaService
import com.fina.app.data.CreateGoalRequest
import com.fina.app.data.DepositRequest
import com.fina.app.data.GoalDto
import com.fina.app.data.UpdateGoalRequest
import com.fina.app.ui.DateField
import com.fina.app.ui.amountText
import com.fina.app.ui.SectionCard
import com.fina.app.ui.brl
import com.fina.app.ui.formatDate
import com.fina.app.ui.parseAmount
import com.fina.app.ui.theme.Expense
import com.fina.app.ui.theme.Income
import com.fina.app.ui.today
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun GoalsScreen(vm: AppViewModel) {
    val state = rememberLoad(vm) { vm.store.goals() }
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf(today().plusMonths(6)) }
    var error by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }

    ScreenList("Metas") {
        item {
            SectionCard {
                Text("Nova meta", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(name, { name = it }, label = { Text("Nome (ex.: Viagem)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    target, { target = it }, label = { Text("Valor (R$)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                DateField("Prazo", deadline, Modifier.fillMaxWidth()) { deadline = it }
                ErrorText(error)
                Button(enabled = !creating, onClick = {
                    val amount = parseAmount(target)
                    if (name.isBlank() || amount == null) {
                        error = "Informe nome e valor."
                        return@Button
                    }
                    creating = true
                    scope.launch {
                        runCatching { vm.store.createGoal(CreateGoalRequest(name.trim(), amount, deadline.toString())) }
                            .onSuccess { name = ""; target = ""; error = null; vm.changed() }
                            .onFailure { error = FinaService.messageOf(it) }
                        creating = false
                    }
                }) { Text("Criar meta") }
            }
        }
        item { ErrorText(state.error.value) }
        items(state.data.value.orEmpty(), key = { it.id }) { GoalCard(vm, it) }
    }
}

@Composable
private fun GoalCard(vm: AppViewModel, goal: GoalDto) {
    val scope = rememberCoroutineScope()
    var deposit by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var depositing by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(goal.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = { editing = true }) { Text("Editar") }
            TextButton(onClick = { confirmingDelete = true }) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
        }
        Text("${brl(goal.saved)} de ${brl(goal.target)} · até ${formatDate(goal.deadline)}")
        LinearProgressIndicator(progress = { goal.progressPercent / 100f }, modifier = Modifier.fillMaxWidth())
        Text("${goal.progressPercent}% · faltam ${brl(goal.remaining)}", style = MaterialTheme.typography.bodySmall)
        when {
            goal.completed -> Text("Meta concluída!", color = Income, fontWeight = FontWeight.Bold)
            goal.overdue -> Text("Prazo vencido. Faltam ${brl(goal.remaining)}.", color = Expense)
            else -> Text("Guarde ${brl(goal.perMonth)}/mês · ${brl(goal.perWeek)}/semana · ${brl(goal.perDay)}/dia", fontWeight = FontWeight.SemiBold)
        }
        if (!goal.completed) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    deposit, { deposit = it }, label = { Text("Guardar R$") }, singleLine = true, modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                Button(enabled = !depositing, onClick = {
                    val v = parseAmount(deposit) ?: run { error = "Informe um valor."; return@Button }
                    depositing = true
                    scope.launch {
                        runCatching { vm.store.deposit(goal.id, DepositRequest(v)) }
                            .onSuccess { deposit = ""; error = null; vm.changed() }
                            .onFailure { error = FinaService.messageOf(it) }
                        depositing = false
                    }
                }) { Text("Depositar") }
            }
        }
        ErrorText(error)
    }

    if (editing) EditGoalDialog(vm, goal) { editing = false }
    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text("Excluir meta?") },
            text = { Text("A meta \"${goal.name}\" e o valor guardado nela (${brl(goal.saved)}) serão apagados.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDelete = false
                    scope.launch {
                        runCatching { vm.store.deleteGoal(goal.id) }
                            .onSuccess { vm.changed() }
                            .onFailure { error = FinaService.messageOf(it) }
                    }
                }) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun EditGoalDialog(vm: AppViewModel, goal: GoalDto, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(goal.name) }
    var target by remember { mutableStateOf(amountText(goal.target)) }
    val initialSaved = remember { amountText(goal.saved) }
    var saved by remember { mutableStateOf(initialSaved) }
    var deadline by remember { mutableStateOf(LocalDate.parse(goal.deadline)) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Editar meta") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    target, { target = it }, label = { Text("Valor da meta (R$)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                OutlinedTextField(
                    saved, { saved = it }, label = { Text("Valor já guardado (R$)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                DateField("Prazo", deadline, Modifier.fillMaxWidth()) { deadline = it }
                ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                val t = parseAmount(target)
                val savedChanged = saved != initialSaved
                val s = if (saved.isBlank()) 0.0 else parseAmount(saved)
                if (name.isBlank() || t == null || s == null) {
                    error = "Informe nome, valor da meta e valor guardado."
                    return@TextButton
                }
                busy = true
                scope.launch {
                    runCatching { vm.store.updateGoal(goal.id, UpdateGoalRequest(name.trim(), t, s.takeIf { savedChanged }, deadline.toString())) }
                        .onSuccess { vm.changed(); onClose() }
                        .onFailure { error = FinaService.messageOf(it) }
                    busy = false
                }
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancelar") } },
    )
}
