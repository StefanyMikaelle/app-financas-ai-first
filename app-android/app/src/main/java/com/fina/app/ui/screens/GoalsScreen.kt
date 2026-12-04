package com.fina.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fina.app.AppViewModel
import com.fina.app.data.FinaService
import com.fina.app.data.CreateGoalRequest
import com.fina.app.data.DepositRequest
import com.fina.app.data.GoalDto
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
    var deadline by remember { mutableStateOf(today().plusMonths(6).toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }

    ScreenList("Metas") {
        item {
            SectionCard {
                Text("Nova meta", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(name, { name = it }, label = { Text("Nome (ex.: Viagem)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        target, { target = it }, label = { Text("Valor (R$)") }, singleLine = true, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    OutlinedTextField(deadline, { deadline = it }, label = { Text("Prazo (AAAA-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                ErrorText(error)
                Button(enabled = !creating, onClick = {
                    val amount = parseAmount(target)
                    val d = runCatching { LocalDate.parse(deadline.trim()) }.getOrNull()
                    if (name.isBlank() || amount == null || d == null) {
                        error = "Informe nome, valor e prazo (AAAA-MM-DD)."
                        return@Button
                    }
                    creating = true
                    scope.launch {
                        runCatching { vm.store.createGoal(CreateGoalRequest(name.trim(), amount, d.toString())) }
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
    SectionCard {
        Text(goal.name, style = MaterialTheme.typography.titleMedium)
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
}
