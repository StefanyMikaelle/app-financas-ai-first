package com.fina.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.fina.app.data.ApiFactory
import com.fina.app.data.FinaApi
import com.fina.app.data.RegisterOutcome
import com.fina.app.data.RegisterTransactionRequest
import com.fina.app.data.Settings

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = Settings(app)

    var baseUrl by mutableStateOf(settings.baseUrl(BuildConfig.DEFAULT_API_URL)); private set
    var api: FinaApi = ApiFactory.create(baseUrl); private set
    /** Incrementado após salvar algo, para as telas recarregarem. */
    var dataVersion by mutableStateOf(0); private set

    fun changeBaseUrl(url: String) {
        baseUrl = ApiFactory.normalizeUrl(url)
        settings.saveBaseUrl(baseUrl)
        api = ApiFactory.create(baseUrl)
        changed()
    }

    suspend fun register(request: RegisterTransactionRequest): RegisterOutcome =
        ApiFactory.register(api, request).also { if (it is RegisterOutcome.Saved) changed() }

    fun changed() { dataVersion++ }
}
