package com.fina.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fina.app.AppViewModel
import com.fina.app.data.FinaService

class Loaded<T>(val data: MutableState<T?>, val error: MutableState<String?>, val loading: MutableState<Boolean>)

/** Loads [block] on first composition and whenever data changes elsewhere (vm.dataVersion) or [key] changes. */
@Composable
fun <T> rememberLoad(vm: AppViewModel, key: Any? = null, block: suspend () -> T): Loaded<T> {
    val state = remember(key) { Loaded<T>(mutableStateOf(null), mutableStateOf(null), mutableStateOf(true)) }
    LaunchedEffect(vm.dataVersion, key) {
        state.loading.value = true
        runCatching { block() }
            .onSuccess { state.data.value = it; state.error.value = null }
            .onFailure { state.error.value = FinaService.messageOf(it) }
        state.loading.value = false
    }
    return state
}

@Composable
fun ScreenList(title: String, content: LazyListScope.() -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier,
    ) {
        item { Text(title, style = MaterialTheme.typography.headlineSmall) }
        content()
    }
}

@Composable
fun ErrorText(message: String?) {
    if (message != null) Text(message, color = MaterialTheme.colorScheme.error)
}
