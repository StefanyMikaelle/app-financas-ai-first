package com.fina.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.fina.app.data.ApiFactory
import com.fina.app.data.DepositRequest
import com.fina.app.data.Goal
import com.fina.app.data.GoalRequest
import com.fina.app.data.TextRequest
import com.fina.app.ui.SectionCard
import com.fina.app.ui.brl
import com.fina.app.ui.formatDate
import com.fina.app.ui.parseAmount
import com.fina.app.ui.theme.Expense
import com.fina.app.ui.theme.Income
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun GoalsScreen(vm: AppViewModel) {
    val state = rememberLoad(vm) { vm.api.goals() }
    val scope = rememberCoroutineScope()
    var phrase by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().plusMonths(6).toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    val voice = rememberVoiceInput(onText = { phrase = it }, onError = { error = it })

    ScreenList("Metas") {
        item {
            SectionCard {
                Text("Nova meta", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    phrase, { phrase = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("Ex.: quero comprar um notebook de 4 mil até julho") },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = voice) { Text("Falar") }
                    OutlinedButton(enabled = phrase.isNotBlank(), onClick = {
                        scope.launch {
                            runCatching { vm.api.parseGoal(TextRequest(phrase)) }.onSuccess {
                                if (it.name.isNotBlank()) name = it.name
                                if (it.targetAmount > 0) target = brl(it.targetAmount).removePrefix("R$ ")
                                it.targetDate?.let { d -> date = d }
                            }.onFailure { error = ApiFactory.messageOf(it) }
                        }
                    }) { Text("Preencher com IA") }
                }
                OutlinedTextField(name, { name = it }, label = { Text("Nome") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        target, { target = it }, label = { Text("Valor (R$)") }, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    OutlinedTextField(date, { date = it }, label = { Text("Até (AAAA-MM-DD)") }, modifier = Modifier.weight(1f))
                }
                ErrorText(error)
                Button(enabled = !creating, onClick = {
                    val amount = parseAmount(target)
                    val d = runCatching { LocalDate.parse(date) }.getOrNull()
                    if (name.isBlank() || amount == null || amount <= 0 || d == null) {
                        error = "Informe nome, valor e data."
                        return@Button
                    }
                    creating = true
                    scope.launch {
                        runCatching { vm.api.createGoal(GoalRequest(name.trim(), amount, targetDate = d.toString())) }
                            .onSuccess { phrase = ""; name = ""; target = ""; error = null; vm.changed() }
                            .onFailure { error = ApiFactory.messageOf(it) }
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
private fun GoalCard(vm: AppViewModel, goal: Goal) {
    val scope = rememberCoroutineScope()
    var deposit by remember { mutableStateOf("") }
    var simulate by remember { mutableStateOf(false) }
    val p = goal.plan
    SectionCard {
        Text(goal.name, style = MaterialTheme.typography.titleMedium)
        Text("${brl(goal.savedAmount)} de ${brl(goal.targetAmount)} · até ${formatDate(goal.targetDate)}")
        LinearProgressIndicator(progress = { p.progress.toFloat() }, modifier = Modifier.fillMaxWidth())
        when {
            p.done -> Text("Meta concluída!", color = Income, fontWeight = FontWeight.Bold)
            p.overdue -> Text("Prazo vencido. Faltam ${brl(p.remaining)}.", color = Expense)
            else -> Text("Guarde ${brl(p.perMonth)}/mês · ${brl(p.perWeek)}/semana · ${brl(p.perDay)}/dia", fontWeight = FontWeight.SemiBold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                deposit, { deposit = it }, label = { Text("Guardar R$") }, modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            Button(onClick = {
                val v = parseAmount(deposit) ?: return@Button
                scope.launch { runCatching { vm.api.deposit(goal.id, DepositRequest(v)) }; deposit = ""; vm.changed() }
            }) { Text("Depositar") }
        }
        Row {
            TextButton(onClick = { simulate = !simulate }) { Text(if (simulate) "Fechar simulador" else "Simular cortes") }
            TextButton(onClick = { scope.launch { runCatching { vm.api.deleteGoal(goal.id) }; vm.changed() } }) {
                Text("Excluir", color = Expense)
            }
        }
        if (simulate) CutSimulator(vm, goal)
    }
}

@Composable
private fun CutSimulator(vm: AppViewModel, goal: Goal) {
    var category by remember { mutableStateOf<String?>(null) }
    var percent by remember { mutableStateOf(20f) }
    val state = rememberLoad(vm, key = category to percent.toInt()) { vm.api.simulate(goal.id, category, percent.toInt()) }
    val sim = state.data.value ?: return
    if (sim.topCategories.isEmpty()) {
        Text("Registre alguns gastos para simular cortes.")
        return
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(sim.topCategories) { c ->
            FilterChip(sim.categoryId == c.categoryId, { category = c.categoryId }, { Text("${c.label} ${brl(c.monthlyAverage)}") })
        }
    }
    Text("Cortar ${percent.toInt()}% = ${brl(sim.monthlyCut)}/mês")
    Slider(percent, { percent = it }, valueRange = 5f..100f, steps = 18)
    sim.withCut?.let { Text("Guardando o plano + o corte, você chega lá em ${it.months} mês(es) (${formatDate(it.date)}).") }
    sim.onlyCut?.let { Text("Só com o corte: ${it.months} mês(es).", style = MaterialTheme.typography.bodySmall) }
}
