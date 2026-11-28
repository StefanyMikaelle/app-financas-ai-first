package com.fina.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fina.app.data.ApiFactory
import com.fina.app.data.FinaApi
import com.fina.app.data.InvoiceExtraction
import com.fina.app.data.ReceiptExtraction
import com.fina.app.data.SessionStore
import com.fina.app.data.SpokenTransaction
import kotlinx.coroutines.launch

/** What the AI read, waiting for the user to confirm on the Confirmar screen. */
sealed interface PendingCapture {
    val mode: String
    val source: String
    data class Receipt(override val mode: String, override val source: String, val data: ReceiptExtraction, val imageUri: String?) : PendingCapture
    data class Invoice(override val mode: String, override val source: String, val data: InvoiceExtraction, val imageUri: String?) : PendingCapture
    data class Spoken(override val mode: String, override val source: String, val data: SpokenTransaction) : PendingCapture
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SessionStore(app)

    var ready by mutableStateOf(false); private set
    var baseUrl by mutableStateOf(BuildConfig.DEFAULT_API_URL); private set
    var token by mutableStateOf<String?>(null); private set
    var userName by mutableStateOf<String?>(null); private set
    var pending by mutableStateOf<PendingCapture?>(null)
    /** Bumped after saves so screens reload their data. */
    var dataVersion by mutableStateOf(0); private set

    var api: FinaApi = buildApi(); private set

    init {
        viewModelScope.launch {
            val session = store.load(BuildConfig.DEFAULT_API_URL)
            baseUrl = session.baseUrl
            token = session.token
            userName = session.name
            api = buildApi()
            ready = true
        }
    }

    private fun buildApi() = ApiFactory.create(baseUrl, { token }, { viewModelScope.launch { logout() } })

    fun signedIn(url: String, newToken: String, name: String) {
        baseUrl = url
        token = newToken
        userName = name
        api = buildApi()
        viewModelScope.launch { store.save(url, newToken, name) }
    }

    fun apiFor(url: String) = ApiFactory.create(url, { null }, {})

    suspend fun logout() {
        token = null
        userName = null
        store.save(baseUrl, null, null)
    }

    fun changed() { dataVersion++ }
}
