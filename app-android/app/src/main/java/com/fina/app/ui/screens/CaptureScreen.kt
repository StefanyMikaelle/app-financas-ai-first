package com.fina.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.speech.RecognizerIntent
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.fina.app.AppViewModel
import com.fina.app.PendingCapture
import com.fina.app.data.AiRequest
import com.fina.app.data.ApiFactory
import com.fina.app.ui.SectionCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/** Downscales to 1600px and re-encodes as JPEG so uploads stay well under the server's 8 MB limit. */
suspend fun imageToBase64(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 3200) sample *= 2
    val bitmap = context.contentResolver.openInputStream(uri).use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    } ?: error("Não foi possível ler a imagem.")
    val scale = 1600f / maxOf(bitmap.width, bitmap.height)
    val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true) else bitmap
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
    Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}

fun newCaptureUri(context: Context): Uri {
    val dir = File(context.cacheDir, "captures").apply { mkdirs() }
    val file = File(dir, "captura-${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

/** Launches Android's speech recognizer (pt-BR) and returns the transcript. */
@Composable
fun rememberVoiceInput(onText: (String) -> Unit, onError: (String) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(onText)
    }
    return {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale o lançamento")
        try {
            launcher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            onError("Reconhecimento de voz indisponível neste aparelho. Digite a frase.")
        }
    }
}

@Composable
fun CaptureScreen(vm: AppViewModel, onCaptured: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var kind by rememberSaveable { mutableStateOf("receipt") }
    var phrase by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }

    fun readImage(uri: Uri, source: String) {
        busy = true
        error = null
        scope.launch {
            runCatching {
                val request = AiRequest(imageBase64 = imageToBase64(context, uri), mimeType = "image/jpeg")
                if (kind == "invoice") {
                    vm.api.readInvoice(request).let { PendingCapture.Invoice(it.mode, source, it.data, uri.toString()) }
                } else {
                    vm.api.readReceipt(request).let { PendingCapture.Receipt(it.mode, source, it.data, uri.toString()) }
                }
            }.onSuccess { vm.pending = it; onCaptured() }.onFailure { error = ApiFactory.messageOf(it) }
            busy = false
        }
    }

    fun readPhrase(text: String) {
        if (text.isBlank()) return
        busy = true
        error = null
        scope.launch {
            runCatching { vm.api.readSpoken(AiRequest(text = text)) }
                .onSuccess { vm.pending = PendingCapture.Spoken(it.mode, "VOZ", it.data); onCaptured() }
                .onFailure { error = ApiFactory.messageOf(it) }
            busy = false
        }
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        cameraUri?.let { if (ok) readImage(Uri.parse(it), "FOTO") }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { readImage(it, "IMAGEM") }
    }
    val voice = rememberVoiceInput(onText = { phrase = it; readPhrase(it) }, onError = { error = it })

    ScreenList("Capturar") {
        item {
            SectionCard {
                Text("Foto ou imagem", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(kind == "receipt", { kind = "receipt" }, { Text("Recibo / nota / Pix") })
                    FilterChip(kind == "invoice", { kind = "invoice" }, { Text("Fatura do cartão") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(enabled = !busy, onClick = {
                        val uri = newCaptureUri(context)
                        cameraUri = uri.toString()
                        camera.launch(uri)
                    }) { Icon(Icons.Filled.CameraAlt, null); Text(" Câmera") }
                    OutlinedButton(enabled = !busy, onClick = {
                        gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Icon(Icons.Filled.Image, null); Text(" Galeria") }
                }
            }
        }
        item {
            SectionCard {
                Text("Falar ou digitar", style = MaterialTheme.typography.titleMedium)
                Text("Ex.: \"gastei 32 reais de uber ontem\" ou \"comprei uma TV em 10x de 180\"", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(phrase, { phrase = it }, label = { Text("Frase") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(enabled = !busy, onClick = voice) { Icon(Icons.Filled.Mic, null); Text(" Falar") }
                    OutlinedButton(enabled = !busy && phrase.isNotBlank(), onClick = { readPhrase(phrase) }) { Text("Interpretar") }
                }
            }
        }
        item {
            if (busy) Row { CircularProgressIndicator(); Text("  A IA está lendo…") }
            ErrorText(error)
        }
    }
}
