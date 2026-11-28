package com.fina.app.data

import retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface FinaApi {
    @POST("api/auth/register") suspend fun register(@Body body: RegisterRequest): AuthResponse
    @POST("api/auth/login") suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("api/dashboard") suspend fun dashboard(@Query("month") month: String?): Dashboard
    @GET("api/transactions") suspend fun transactions(@Query("month") month: String? = null): List<Transaction>
    @POST("api/transactions") suspend fun saveTransactions(@Body body: SaveTransactionsRequest): SaveTransactionsResponse
    @PUT("api/transactions/{id}") suspend fun updateTransaction(@Path("id") id: String, @Body body: TransactionDraft): Transaction
    @DELETE("api/transactions/{id}") suspend fun deleteTransaction(@Path("id") id: String, @Query("wholeGroup") wholeGroup: Boolean)

    @GET("api/goals") suspend fun goals(): List<Goal>
    @POST("api/goals") suspend fun createGoal(@Body body: GoalRequest): Goal
    @POST("api/goals/{id}/deposit") suspend fun deposit(@Path("id") id: String, @Body body: DepositRequest): Goal
    @DELETE("api/goals/{id}") suspend fun deleteGoal(@Path("id") id: String)
    @POST("api/goals/parse") suspend fun parseGoal(@Body body: TextRequest): ParsedGoal
    @GET("api/goals/{id}/simulation")
    suspend fun simulate(@Path("id") id: String, @Query("categoryId") categoryId: String?, @Query("percent") percent: Int): CutSimulation

    @GET("api/shopping") suspend fun shopping(): ShoppingList
    @POST("api/shopping/items") suspend fun addShoppingItems(@Body body: AddItemsRequest): ShoppingList
    @PATCH("api/shopping/items/{id}") suspend fun updateShoppingItem(@Path("id") id: String, @Body body: UpdateItemRequest): ShoppingItem
    @DELETE("api/shopping/items/{id}") suspend fun deleteShoppingItem(@Path("id") id: String)
    @DELETE("api/shopping/items/purchased") suspend fun clearPurchased()

    @POST("api/ai/receipt") suspend fun readReceipt(@Body body: AiRequest): AiResponse<ReceiptExtraction>
    @POST("api/ai/invoice") suspend fun readInvoice(@Body body: AiRequest): AiResponse<InvoiceExtraction>
    @POST("api/ai/spoken-transaction") suspend fun readSpoken(@Body body: AiRequest): AiResponse<SpokenTransaction>
    @POST("api/ai/shopping-list") suspend fun readShoppingList(@Body body: AiRequest): AiResponse<ShoppingListExtraction>
}

object ApiFactory {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }

    fun create(baseUrl: String, token: () -> String?, onUnauthorized: () -> Unit): FinaApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder().apply {
                    token()?.let { header("Authorization", "Bearer $it") }
                }.build()
                chain.proceed(request).also { if (it.code == 401 && token() != null) onUnauthorized() }
            }
            .build()
        return Retrofit.Builder()
            .baseUrl(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(FinaApi::class.java)
    }

    private val errorJson = Json { ignoreUnknownKeys = true }

    /** Turns Spring's error body ({"message": ...}) or network failures into a Portuguese message. */
    fun messageOf(e: Throwable): String = when (e) {
        is HttpException -> runCatching {
            val body = e.response()?.errorBody()?.string().orEmpty()
            errorJson.parseToJsonElement(body).let { (it as kotlinx.serialization.json.JsonObject)["message"] }
                ?.let { (it as kotlinx.serialization.json.JsonPrimitive).content }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Erro ${e.code()} no servidor."
        is java.io.IOException -> "Sem conexão com o servidor. Verifique o endereço e se o backend está rodando."
        else -> e.message ?: "Erro inesperado."
    }
}
