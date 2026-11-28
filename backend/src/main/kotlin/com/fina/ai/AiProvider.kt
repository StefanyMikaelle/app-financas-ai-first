package com.fina.ai

import com.fina.common.FinaProperties
import com.fina.common.toMoney
import com.fina.finance.Categories
import com.fina.finance.ReceiptItemDto
import com.fina.finance.TransactionType
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tools.jackson.databind.ObjectMapper
import java.math.BigDecimal
import java.time.LocalDate

/** Calls Azure OpenAI or OpenAI (chat completions, JSON mode) and sanitizes the answer. */
@Component
class AiProvider(private val props: FinaProperties, private val mapper: ObjectMapper) {
    private data class Endpoint(val url: String, val headers: Map<String, String>, val model: String?)

    private val restClient = RestClient.create()

    private val endpoint: Endpoint? = props.ai.let { ai ->
        when {
            ai.azure.endpoint.isNotBlank() && ai.azure.apiKey.isNotBlank() && ai.azure.deployment.isNotBlank() -> Endpoint(
                "${ai.azure.endpoint.trimEnd('/')}/openai/deployments/${ai.azure.deployment}/chat/completions?api-version=${ai.azure.apiVersion}",
                mapOf("api-key" to ai.azure.apiKey),
                null,
            )
            ai.openai.apiKey.isNotBlank() -> Endpoint(
                "${ai.openai.baseUrl.trimEnd('/')}/chat/completions",
                mapOf("Authorization" to "Bearer ${ai.openai.apiKey}"),
                ai.openai.model,
            )
            else -> null
        }
    }

    val configured get() = endpoint != null

    fun run(task: AiTask, request: AiRequest, today: LocalDate): Any {
        val ep = endpoint ?: error("Provedor de IA não configurado")
        val content = buildList {
            request.text?.takeIf { it.isNotBlank() }?.let { add(mapOf("type" to "text", "text" to it)) }
            request.imageBase64?.let {
                add(mapOf("type" to "image_url", "image_url" to mapOf("url" to "data:${request.mimeType ?: "image/jpeg"};base64,$it")))
            }
        }
        val body = buildMap {
            ep.model?.let { put("model", it) }
            put("temperature", 0)
            put("response_format", mapOf("type" to "json_object"))
            put("messages", listOf(mapOf("role" to "system", "content" to Prompts.system(task, today)), mapOf("role" to "user", "content" to content)))
        }
        val response = restClient.post().uri(ep.url)
            .headers { h -> ep.headers.forEach { (k, v) -> h.set(k, v) } }
            .contentType(MediaType.APPLICATION_JSON)
            .body(body)
            .retrieve()
            .body(Map::class.java) ?: emptyMap<String, Any>()
        val message = ((response["choices"] as? List<*>)?.firstOrNull() as? Map<*, *>)?.get("message") as? Map<*, *>
        val json = mapper.readValue(message?.get("content") as? String ?: "{}", Map::class.java)
        return sanitize(task, json, today)
    }

    companion object {
        private fun Any?.str() = (this as? String)?.trim()?.takeIf { it.isNotEmpty() }
        private fun Any?.num(): Double? = when (this) {
            is Number -> toDouble()
            is String -> replace(",", ".").toDoubleOrNull()
            else -> null
        }?.takeIf { it.isFinite() }
        private fun Any?.money(): BigDecimal = (num() ?: 0.0).coerceAtLeast(0.0).toMoney()
        private fun Any?.date(): LocalDate? = str()?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
        private fun Any?.type() = if (str()?.lowercase() == "entrada") TransactionType.ENTRADA else TransactionType.SAIDA
        private fun Any?.confidence() = (num() ?: 0.5).coerceIn(0.0, 1.0)
        private fun Any?.list() = (this as? List<*>).orEmpty().filterIsInstance<Map<*, *>>()
        private fun Any?.positiveInt() = num()?.toInt()?.takeIf { it > 0 }

        /** Mirrors the old Zod schemas: invalid fields fall back to safe defaults instead of failing. */
        fun sanitize(task: AiTask, json: Map<*, *>, today: LocalDate): Any = when (task) {
            AiTask.RECEIPT -> {
                val type = json["type"].type()
                ReceiptExtraction(
                    type = type,
                    merchant = json["merchant"].str() ?: "Estabelecimento",
                    description = json["description"].str(),
                    date = json["date"].date() ?: today,
                    total = json["total"].money(),
                    categoryId = Categories.sanitize(json["categoryId"].str(), type),
                    paymentMethod = json["paymentMethod"].str(),
                    installments = json["installments"].positiveInt(),
                    items = json["items"].list().mapNotNull { i ->
                        val name = i["name"].str() ?: return@mapNotNull null
                        ReceiptItemDto(name, i["quantity"].num()?.takeIf { it > 0 } ?: 1.0, i["unitPrice"].num()?.toMoney(), i["total"].money())
                    },
                    confidence = json["confidence"].confidence(),
                )
            }
            AiTask.INVOICE -> InvoiceExtraction(
                issuer = json["issuer"].str(),
                dueDate = json["dueDate"].date(),
                confidence = json["confidence"].confidence(),
                transactions = json["transactions"].list().mapNotNull { l ->
                    val description = l["description"].str() ?: return@mapNotNull null
                    val inst = l["installment"] as? Map<*, *>
                    InvoiceLine(
                        date = l["date"].date() ?: today,
                        description = description,
                        amount = l["amount"].money(),
                        categoryId = Categories.sanitize(l["categoryId"].str(), TransactionType.SAIDA),
                        installment = inst?.let { i ->
                            val current = i["current"].positiveInt()
                            val total = i["total"].positiveInt()
                            if (current != null && total != null) InvoiceInstallment(current, total) else null
                        },
                    )
                },
            )
            AiTask.SPOKEN_TRANSACTION -> {
                val type = json["type"].type()
                SpokenTransaction(
                    type = type,
                    amount = json["amount"].money(),
                    date = json["date"].date() ?: today,
                    description = json["description"].str() ?: if (type == TransactionType.ENTRADA) "Entrada" else "Gasto",
                    categoryId = Categories.sanitize(json["categoryId"].str(), type),
                    installments = json["installments"].positiveInt(),
                    confidence = json["confidence"].confidence(),
                )
            }
            AiTask.SHOPPING_LIST -> ShoppingListExtraction(
                json["items"].list().mapNotNull { i ->
                    val name = i["name"].str() ?: return@mapNotNull null
                    ParsedShoppingItem(name, i["quantity"].num()?.takeIf { it > 0 } ?: 1.0, i["unit"].str())
                },
            )
        }
    }
}
