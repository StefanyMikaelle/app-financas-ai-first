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
import com.fina.app.ui.currentMonth
import java.time.YearMonth

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = Settings(app)

    var baseUrl by mutableStateOf(
        settings.baseUrl(BuildConfig.DEFAULT_API_URL).takeIf(ApiFactory::isValidUrl) ?: BuildConfig.DEFAULT_API_URL,
    ); private set
    /** Mês aberto na aba Lançamentos; o Recibo muda para o mês do lançamento salvo. */
    var transactionsMonth by mutableStateOf(currentMonth()); private set
    var api: FinaApi = ApiFactory.create(baseUrl); private set
    /** Incrementado após salvar algo, para as telas recarregarem. */
    var dataVersion by mutableStateOf(0); private set

    /** Retorna false (e não salva) se o endereço não for uma URL http(s) válida. */
    fun changeBaseUrl(url: String): Boolean {
        if (!ApiFactory.isValidUrl(url)) return false
        baseUrl = ApiFactory.normalizeUrl(url)
        settings.saveBaseUrl(baseUrl)
        api = ApiFactory.create(baseUrl)
        changed()
        return true
    }

    fun showTransactionsOf(month: YearMonth) { transactionsMonth = month }

    suspend fun register(request: RegisterTransactionRequest): RegisterOutcome =
        ApiFactory.register(api, request).also { if (it is RegisterOutcome.Saved) changed() }

    fun changed() { dataVersion++ }
}
