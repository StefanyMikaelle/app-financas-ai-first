package com.fina.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.fina.app.AppViewModel
import com.fina.app.PendingCapture
import com.fina.app.data.ApiFactory
import com.fina.app.data.CategoryRule
import com.fina.app.data.ReceiptItem
import com.fina.app.data.SaveTransactionsRequest
import com.fina.app.data.Transaction
import com.fina.app.data.TransactionDraft
import com.fina.app.ui.AiBadge
import com.fina.app.ui.CategoryPicker
import com.fina.app.ui.SectionCard
import com.fina.app.ui.brl
import com.fina.app.ui.formatDate
import com.fina.app.ui.formatQty
import com.fina.app.ui.parseAmount
import com.fina.app.ui.theme.Warning
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

/** One editable entry on the confirmation screen; [suggestedCategory] is what the AI proposed. */
private class EditableEntry(
    val key: String,
    type: String,
    amount: Double,
    date: String,
    description: String,
    val merchant: String?,
    val suggestedCategory: String,
    installments: Int,
    val installmentStart: Int,
    val items: List<ReceiptItem>,
    val duplicate: Transaction?,
    val perInstallment: Boolean,
) {
    var type by mutableStateOf(type)
    var amount by mutableStateOf(String.format(Locale.US, "%.2f", amount).replace('.', ','))
    var date by mutableStateOf(date)
    var description by mutableStateOf(description)
    var category by mutableStateOf(suggestedCategory)
    var installments by mutableStateOf(installments.toString())
    var include by mutableStateOf(duplicate == null)
}

private fun entriesOf(p: PendingCapture): List<EditableEntry> = when (p) {
    is PendingCapture.Receipt -> listOf(
        EditableEntry(
            "r", p.data.type, p.data.total, p.data.date, p.data.description ?: p.data.merchant, p.data.merchant,
            p.data.categoryId, p.data.installments ?: 1, 1, p.data.items, p.data.duplicate, false,
        ),
    )
    is PendingCapture.Invoice -> p.data.transactions.mapIndexed { i, l ->
        EditableEntry(
            "i$i", "SAIDA", l.amount, l.date, l.description, null, l.categoryId, l.installment?.total ?: 1,
            l.installment?.current ?: 1, emptyList(), l.duplicate, l.installment != null,
        )
    }
    is PendingCapture.Spoken -> listOf(
        EditableEntry(
            "s", p.data.type, p.data.amount, p.data.date, p.data.description, null, p.data.categoryId,
            p.data.installments ?: 1, 1, emptyList(), p.data.duplicate, false,
        ),
    )
}

@Composable
fun ConfirmScreen(vm: AppViewModel, onDone: () -> Unit, onCancel: () -> Unit) {
    // Captured once: vm.pending is cleared on save, which must not re-trigger onCancel mid-navigation.
    val pending = remember { vm.pending }
    if (pending == null) {
        LaunchedEffect(Unit) { onCancel() }
        return
    }
    val entries = remember(pending) { mutableStateListOf<EditableEntry>().apply { addAll(entriesOf(pending)) } }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val imageUri = (pending as? PendingCapture.Receipt)?.imageUri ?: (pending as? PendingCapture.Invoice)?.imageUri
    val confidence = when (pending) {
        is PendingCapture.Receipt -> pending.data.confidence
        is PendingCapture.Invoice -> pending.data.confidence
        is PendingCapture.Spoken -> pending.data.confidence
    }

    fun save() {
        val drafts = mutableListOf<TransactionDraft>()
        val rules = mutableListOf<CategoryRule>()
        for (e in entries.filter { it.include }) {
            val value = parseAmount(e.amount)
            val date = runCatching { LocalDate.parse(e.date) }.getOrNull()
            if (value == null || value <= 0 || date == null || e.description.isBlank()) {
                error = "Revise valor, data e descrição de \"${e.description}\"."
                return
            }
            val parts = e.installments.toIntOrNull()?.coerceIn(1, 72) ?: 1
            drafts += TransactionDraft(
                type = e.type,
                amount = if (e.perInstallment && e.type != "ENTRADA") value * parts else value,
                date = date.toString(),
                description = e.description.trim(),
                merchant = e.merchant,
                categoryId = e.category,
                installments = if (e.type == "ENTRADA") 1 else parts,
                installmentStart = if (e.perInstallment) e.installmentStart.coerceAtMost(parts) else 1,
                source = pending.source,
                items = e.items,
                aiConfidence = if (pending.mode == "ia") confidence else null,
            )
            if (e.category != e.suggestedCategory) rules += CategoryRule(e.merchant ?: e.description, e.category)
        }
        if (drafts.isEmpty()) { error = "Selecione ao menos um lançamento."; return }
        busy = true
        scope.launch {
            runCatching { vm.api.saveTransactions(SaveTransactionsRequest(drafts, rules)) }
                .onSuccess {
                    vm.pending = null
                    vm.changed()
                    if (it.reconciledShoppingItems > 0) info = "${it.reconciledShoppingItems} item(ns) da lista marcados como comprados."
                    onDone()
                }
                .onFailure { error = ApiFactory.messageOf(it) }
            busy = false
        }
    }

    ScreenList("Confirmar") {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) { AiBadge(pending.mode, confidence) }
            if (pending.mode != "ia") Text("Sem chave de IA no servidor: os dados abaixo são de exemplo.", style = MaterialTheme.typography.bodySmall)
            imageUri?.let { AsyncImage(it, null, Modifier.fillMaxWidth().heightIn(max = 220.dp)) }
        }
        if (pending is PendingCapture.Invoice) {
            item { Text("${pending.data.issuer ?: "Fatura"} · vencimento ${pending.data.dueDate?.let(::formatDate) ?: "-"}") }
        }
        itemsIndexed(entries, key = { _, e -> e.key }) { _, e -> EntryCard(e, multiple = entries.size > 1) }
        item {
            ErrorText(error)
            info?.let { Text(it) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = !busy, onClick = ::save) { Text("Salvar") }
                OutlinedButton(onClick = { vm.pending = null; onCancel() }) { Text("Descartar") }
            }
        }
    }
}

@Composable
private fun EntryCard(e: EditableEntry, multiple: Boolean) {
    SectionCard {
        if (multiple) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(e.include, { e.include = it })
                Text(e.description, fontWeight = FontWeight.SemiBold)
            }
        }
        e.duplicate?.let {
            Text(
                "Possível duplicado: ${it.description} de ${brl(it.amount)} em ${formatDate(it.date)}." +
                    if (!multiple) "" else " Desmarcado por segurança.",
                color = Warning,
            )
            if (!multiple) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(e.include, { e.include = it })
                    Text("Salvar mesmo assim")
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(e.type == "SAIDA", { e.type = "SAIDA" }, { Text("Saída") })
            FilterChip(e.type == "ENTRADA", { e.type = "ENTRADA" }, { Text("Entrada") })
        }
        OutlinedTextField(e.description, { e.description = it }, label = { Text("Descrição") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                e.amount, { e.amount = it }, label = { Text(if (e.perInstallment) "Valor da parcela" else "Valor total") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f),
            )
            OutlinedTextField(e.date, { e.date = it }, label = { Text("Data") }, modifier = Modifier.weight(1f))
        }
        if (e.type == "SAIDA") {
            OutlinedTextField(
                e.installments, { e.installments = it.filter(Char::isDigit) },
                label = { Text(if (e.perInstallment) "Parcela ${e.installmentStart} de" else "Parcelas") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            val parts = e.installments.toIntOrNull() ?: 1
            val value = parseAmount(e.amount) ?: 0.0
            if (parts > 1) {
                val each = if (e.perInstallment) value else value / parts
                val left = parts - (if (e.perInstallment) e.installmentStart else 1) + 1
                Text("$left parcela(s) de ${brl(each)} lançadas mês a mês", style = MaterialTheme.typography.bodySmall)
            }
        }
        CategoryPicker(e.type, e.category) { e.category = it }
        if (e.category != e.suggestedCategory) {
            Text("A IA vai lembrar dessa categoria nas próximas vezes.", style = MaterialTheme.typography.bodySmall)
        }
        if (e.items.isNotEmpty()) {
            Column {
                Text("Itens lidos", fontWeight = FontWeight.SemiBold)
                e.items.forEach { Text("• ${it.name} × ${formatQty(it.quantity)} = ${brl(it.total)}", style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}
