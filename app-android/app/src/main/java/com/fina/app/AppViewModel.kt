package com.fina.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.fina.app.data.FinaService
import com.fina.app.data.RegisterOutcome
import com.fina.app.data.RegisterTransactionRequest
import com.fina.app.data.SqliteStorage
import com.fina.app.ui.currentMonth
import java.time.Clock
import java.time.YearMonth
import java.time.ZoneId

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val store = FinaService(SqliteStorage(app), Clock.system(ZoneId.systemDefault()))

    /** Mês aberto na aba Lançamentos; muda para o mês do lançamento recém-salvo. */
    var transactionsMonth by mutableStateOf(currentMonth()); private set
    /** Incrementado após salvar algo, para as telas recarregarem. */
    var dataVersion by mutableStateOf(0); private set

    fun showTransactionsOf(month: YearMonth) { transactionsMonth = month }

    suspend fun register(request: RegisterTransactionRequest): RegisterOutcome =
        store.register(request).also { if (it is RegisterOutcome.Saved) changed() }

    fun changed() { dataVersion++ }
}
