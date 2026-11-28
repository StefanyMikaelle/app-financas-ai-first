package com.fina.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.fina.app.AppViewModel
import com.fina.app.data.AddItemsRequest
import com.fina.app.data.AiRequest
import com.fina.app.data.ApiFactory
import com.fina.app.data.NewShoppingItem
import com.fina.app.data.UpdateItemRequest
import com.fina.app.ui.AiBadge
import com.fina.app.ui.SectionCard
import com.fina.app.ui.brl
import com.fina.app.ui.theme.Expense
import kotlinx.coroutines.launch

@Composable
fun ShoppingScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val state = rememberLoad(vm) { vm.api.shopping() }
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var lastMode by remember { mutableStateOf<String?>(null) }
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }

    fun read(request: suspend () -> AiRequest) {
        busy = true
        error = null
        scope.launch {
            runCatching {
                val res = vm.api.readShoppingList(request())
                lastMode = res.mode
                vm.api.addShoppingItems(AddItemsRequest(res.data.items.map { NewShoppingItem(it.name, it.quantity, it.unit) }))
            }.onSuccess { text = ""; vm.changed() }.onFailure { error = ApiFactory.messageOf(it) }
            busy = false
        }
    }

    fun readImage(uri: Uri) = read { AiRequest(imageBase64 = imageToBase64(context, uri), mimeType = "image/jpeg") }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        cameraUri?.let { if (ok) readImage(Uri.parse(it)) }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { it?.let(::readImage) }
    val voice = rememberVoiceInput(onText = { spoken -> text = spoken; read { AiRequest(text = spoken) } }, onError = { error = it })

    ScreenList("Lista de compras") {
        item {
            SectionCard {
                OutlinedTextField(
                    text, { text = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("Ex.: arroz, 2 litros de leite, café") },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(enabled = !busy && text.isNotBlank(), onClick = { val t = text; read { AiRequest(text = t) } }) { Text("Adicionar") }
                    OutlinedButton(enabled = !busy, onClick = voice) { Text("Falar") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(enabled = !busy, onClick = {
                        val uri = newCaptureUri(context)
                        cameraUri = uri.toString()
                        camera.launch(uri)
                    }) { Text("Foto da lista") }
                    OutlinedButton(enabled = !busy, onClick = {
                        gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text("Imagem") }
                }
                if (busy) CircularProgressIndicator()
                lastMode?.let { AiBadge(it) }
                ErrorText(error ?: state.error.value)
            }
        }
        val list = state.data.value ?: return@ScreenList
        item {
            SectionCard {
                Text("Estimativa: ${brl(list.totals.estimated)}", style = MaterialTheme.typography.titleMedium)
                if (list.totals.unknown > 0) Text("${list.totals.unknown} item(ns) sem preço no histórico", style = MaterialTheme.typography.bodySmall)
                if (list.totals.paid > 0) Text("Pago até agora: ${brl(list.totals.paid)}")
                Text("Ao salvar o recibo do mercado, os itens comprados são marcados aqui automaticamente.", style = MaterialTheme.typography.bodySmall)
            }
        }
        items(list.items, key = { it.id }) { item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(item.purchased, { checked ->
                    scope.launch { runCatching { vm.api.updateShoppingItem(item.id, UpdateItemRequest(purchased = checked)) }; vm.changed() }
                })
                Column(Modifier.weight(1f)) {
                    val qty = if (item.quantity % 1.0 == 0.0) item.quantity.toInt().toString() else item.quantity.toString()
                    Text(
                        "${item.name} · $qty ${item.unit ?: ""}",
                        textDecoration = if (item.purchased) TextDecoration.LineThrough else null,
                    )
                    val price = item.paidPrice?.let { "Pago ${brl(it)}" } ?: item.estimatedPrice?.let { "≈ ${brl(it)}" } ?: "Sem estimativa"
                    Text(price, style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { scope.launch { runCatching { vm.api.deleteShoppingItem(item.id) }; vm.changed() } }) {
                    Text("Remover", color = Expense)
                }
            }
        }
        if (list.items.any { it.purchased }) {
            item {
                TextButton(onClick = { scope.launch { runCatching { vm.api.clearPurchased() }; vm.changed() } }) {
                    Text("Limpar comprados")
                }
            }
        }
    }
}
