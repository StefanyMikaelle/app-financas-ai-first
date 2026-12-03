package com.fina.app.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fina.app.AppViewModel
import com.fina.app.data.ApiFactory
import com.fina.app.data.ReadReceiptRequest
import com.fina.app.data.ReceiptSuggestion
import com.fina.app.data.RegisterOutcome
import com.fina.app.data.RegisterTransactionRequest
import com.fina.app.data.TransactionDto
import com.fina.app.ui.CategoryPicker
import com.fina.app.ui.DuplicateDialog
import com.fina.app.ui.SectionCard
import com.fina.app.ui.TransactionRow
import com.fina.app.ui.amountText
import com.fina.app.ui.brl
import com.fina.app.ui.parseAmount
import com.fina.app.ui.theme.Warning
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.time.LocalDate
import java.time.YearMonth

/**
 * Recibo: a v1 usa um leitor simulado (MockReceiptReader) que escolhe um recibo de exemplo a partir do conteúdo enviado.
 * A foto vira um hash SHA-256; a mesma foto sempre devolve o mesmo recibo. Nada é salvo até o usuário confirmar.
 */
@Composable
fun ReceiptScreen(vm: AppViewModel, onSaved: () -> Unit) {
    val scope = rememberCoroutineScope()
    var content by remember { mutableStateOf("") }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var suggestion by remember { mutableStateOf<ReceiptSuggestion?>(null) }
    // Cada leitura recria o formulário, mesmo que o leitor simulado devolva o mesmo recibo.
    var readCount by remember { mutableStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun read(text: String) {
        busy = true
        scope.launch {
            runCatching { vm.api.readReceipt(ReadReceiptRequest(text)) }
                .onSuccess { suggestion = it; readCount++; error = null }
                .onFailure { error = ApiFactory.messageOf(it) }
            busy = false
        }
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            photo = bitmap
            read("foto:" + sha256(bitmap))
        }
    }

    ScreenList("Ler recibo") {
        item {
            SectionCard {
                Text("Tire uma foto ou cole o texto do recibo. A leitura é simulada nesta versão.", style = MaterialTheme.typography.bodySmall)
                Button(enabled = !busy, onClick = { camera.launch(null) }, modifier = Modifier.fillMaxWidth()) { Text("Tirar foto do recibo") }
                OutlinedTextField(
                    content, { content = it }, label = { Text("Texto do recibo") }, modifier = Modifier.fillMaxWidth(), minLines = 2,
                )
                OutlinedButton(enabled = !busy && content.isNotBlank(), onClick = { photo = null; read(content) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Ler texto")
                }
                ErrorText(error)
            }
        }
        photo?.let { item { Image(it.asImageBitmap(), "Foto do recibo", Modifier.fillMaxWidth().height(160.dp)) } }
        suggestion?.let { s ->
            item(key = readCount) {
                ConfirmReceipt(vm, s, onCancel = { suggestion = null; photo = null }) { saved ->
                    suggestion = null; photo = null; content = ""
                    vm.showTransactionsOf(YearMonth.from(LocalDate.parse(saved.first().date)))
                    onSaved()
                }
            }
        }
    }
}

@Composable
private fun ConfirmReceipt(vm: AppViewModel, s: ReceiptSuggestion, onCancel: () -> Unit, onSaved: (List<TransactionDto>) -> Unit) {
    val scope = rememberCoroutineScope()
    var description by remember { mutableStateOf(s.merchant) }
    var amount by remember { mutableStateOf(amountText(s.total)) }
    var date by remember { mutableStateOf(s.date) }
    var category by remember { mutableStateOf<String?>(s.suggestedCategory) }
    var error by remember { mutableStateOf<String?>(null) }
    var duplicateOf by remember { mutableStateOf<Pair<RegisterTransactionRequest, TransactionDto>?>(null) }

    fun send(request: RegisterTransactionRequest) {
        scope.launch {
            when (val outcome = vm.register(request)) {
                is RegisterOutcome.Saved -> onSaved(outcome.transactions)
                is RegisterOutcome.Duplicate -> duplicateOf = request to outcome.existing
                is RegisterOutcome.Failed -> error = outcome.message
            }
        }
    }

    SectionCard {
        Text("Confira antes de salvar", style = MaterialTheme.typography.titleMedium)
        Text("Confiança da leitura: ${s.confidence}%", style = MaterialTheme.typography.bodySmall)
        s.items.forEach { Text("• ${it.quantity}x ${it.name}: ${brl(it.total)}", style = MaterialTheme.typography.bodySmall) }
        s.possibleDuplicate?.let {
            Text("Atenção: já existe um lançamento parecido.", color = Warning)
            TransactionRow(it)
        }
        OutlinedTextField(description, { description = it }, label = { Text("Descrição") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                amount, { amount = it }, label = { Text("Valor (R$)") }, singleLine = true, modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            OutlinedTextField(date, { date = it }, label = { Text("Data") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        CategoryPicker("EXPENSE", category) { category = it }
        ErrorText(error)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onCancel) { Text("Descartar") }
            Button(onClick = {
                val value = parseAmount(amount)
                val d = runCatching { LocalDate.parse(date.trim()) }.getOrNull()
                if (value == null || description.isBlank() || d == null) {
                    error = "Preencha descrição, valor e data (AAAA-MM-DD)."
                    return@Button
                }
                send(RegisterTransactionRequest("EXPENSE", value, d.toString(), description.trim(), category))
            }) { Text("Confirmar e salvar") }
        }
    }

    duplicateOf?.let { (request, existing) ->
        DuplicateDialog(existing, onConfirm = { duplicateOf = null; send(request.copy(confirmDuplicate = true)) }, onDismiss = { duplicateOf = null })
    }
}

private fun sha256(bitmap: Bitmap): String {
    val bytes = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    return MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
