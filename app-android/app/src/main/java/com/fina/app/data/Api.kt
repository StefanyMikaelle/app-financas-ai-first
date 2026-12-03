package com.fina.app.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/** Endpoints da Fina API v1 (api/.../adapter/web/Controllers.kt). */
interface FinaApi {
    @GET("api/categories") suspend fun categories(): List<CategoryDto>
    @GET("api/summary") suspend fun summary(@Query("month") month: String? = null): Summary
    @GET("api/transactions") suspend fun transactions(@Query("month") month: String? = null): List<TransactionDto>
    @POST("api/transactions") suspend fun register(@Body body: RegisterTransactionRequest): List<TransactionDto>
    @GET("api/goals") suspend fun goals(): List<Goal>
    @POST("api/goals") suspend fun createGoal(@Body body: CreateGoalRequest): Goal
    @POST("api/goals/{id}/deposits") suspend fun deposit(@Path("id") id: String, @Body body: DepositRequest): Goal
    @POST("api/receipts/read") suspend fun readReceipt(@Body body: ReadReceiptRequest): ReceiptSuggestion
}

/** Resultado de POST /api/transactions: 201 salvo, 409 possível repetido, ou erro. */
sealed interface RegisterOutcome {
    data class Saved(val transactions: List<TransactionDto>) : RegisterOutcome
    data class Duplicate(val message: String, val existing: TransactionDto) : RegisterOutcome
    data class Failed(val message: String) : RegisterOutcome
}

object ApiFactory {
    val json = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }

    fun create(baseUrl: String): FinaApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(normalizeUrl(baseUrl))
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(FinaApi::class.java)
    }

    fun isValidUrl(url: String): Boolean = normalizeUrl(url).toHttpUrlOrNull() != null

    fun normalizeUrl(url: String): String = url.trim().let { if (it.endsWith("/")) it else "$it/" }

    suspend fun register(api: FinaApi, request: RegisterTransactionRequest): RegisterOutcome = try {
        RegisterOutcome.Saved(api.register(request))
    } catch (e: HttpException) {
        val body = e.response()?.errorBody()?.string().orEmpty()
        val duplicate = if (e.code() == 409) parseDuplicate(body) else null
        duplicate?.let { RegisterOutcome.Duplicate(it.message, it.existing) }
            ?: RegisterOutcome.Failed(errorMessage(e.code(), body))
    } catch (e: Exception) {
        RegisterOutcome.Failed(messageOf(e))
    }

    fun parseDuplicate(body: String): DuplicateResponse? =
        runCatching { json.decodeFromString(DuplicateResponse.serializer(), body) }.getOrNull()

    /** A API responde erros em ProblemDetail (RFC 9457): a mensagem fica em "detail". */
    fun errorMessage(code: Int, body: String): String = runCatching {
        val obj = json.parseToJsonElement(body) as JsonObject
        ((obj["detail"] ?: obj["message"]) as JsonPrimitive).content
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Erro $code no servidor."

    fun messageOf(e: Throwable): String = when (e) {
        is HttpException -> errorMessage(e.code(), e.response()?.errorBody()?.string().orEmpty())
        is java.io.IOException -> "Sem conexão com a API. Confira o endereço e se o backend está rodando (./gradlew bootRun)."
        else -> e.message ?: "Erro inesperado."
    }
}
