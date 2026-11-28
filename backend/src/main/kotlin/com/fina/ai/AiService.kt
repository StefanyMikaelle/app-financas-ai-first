package com.fina.ai

import com.fina.finance.Categories
import com.fina.finance.FinTransaction
import com.fina.finance.TransactionService
import com.fina.finance.toDto
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.time.LocalDate
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap

@Service
class AiService(
    private val provider: AiProvider,
    private val transactions: TransactionService,
    private val props: com.fina.common.FinaProperties,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val calls = ConcurrentHashMap<Long, ArrayDeque<Instant>>()

    fun run(userId: Long, task: AiTask, request: AiRequest): AiResponse {
        val limits = props.ai
        val text = request.text?.let { Privacy.mask(it.take(limits.maxTextChars)) }
        val image = request.imageBase64?.substringAfter("base64,")
        if (image != null && image.length > limits.maxImageBase64Chars) {
            throw ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Imagem muito grande.")
        }
        val needsImage = task == AiTask.RECEIPT || task == AiTask.INVOICE
        if (provider.configured && text.isNullOrBlank() && image == null) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Envie um texto ou uma imagem.")
        }
        if (!needsImage && !provider.configured && text.isNullOrBlank() && task == AiTask.SPOKEN_TRANSACTION) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Envie a frase do lançamento.")
        }

        val today = LocalDate.now()
        val (mode, data) = if (provider.configured) {
            acquire(userId)
            val result = try {
                provider.run(task, request.copy(text = text, imageBase64 = image), today)
            } catch (e: Exception) {
                log.warn("Falha no provedor de IA: {}", e.message)
                throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "Falha no provedor de IA. Tente novamente.")
            }
            "ia" to result
        } else {
            "simulado" to LocalAi.run(task, text, today)
        }
        return AiResponse(mode, enrich(userId, data))
    }

    /** Applies the user's learned category rules and flags likely duplicates. */
    private fun enrich(userId: Long, data: Any): Any {
        val rules = transactions.rulesOf(userId)
        val history = transactions.list(userId)
        fun dup(amount: java.math.BigDecimal, date: LocalDate, name: String?): FinTransaction? =
            TransactionService.findDuplicate(history, amount, date, name)
        fun learned(text: String, type: com.fina.finance.TransactionType, fallback: String): String {
            val suggested = Categories.suggest(text, type, rules)
            return if (suggested == Categories.fallback(type)) fallback else suggested
        }
        return when (data) {
            is ReceiptExtraction -> data.copy(
                categoryId = learned("${data.merchant} ${data.description.orEmpty()}", data.type, data.categoryId),
                duplicate = dup(data.total, data.date, data.merchant)?.toDto(),
            )
            is InvoiceExtraction -> data.copy(
                transactions = data.transactions.map { l ->
                    l.copy(
                        categoryId = learned(l.description, com.fina.finance.TransactionType.SAIDA, l.categoryId),
                        duplicate = dup(l.amount, l.date, l.description)?.toDto(),
                    )
                },
            )
            is SpokenTransaction -> data.copy(
                categoryId = learned(data.description, data.type, data.categoryId),
                duplicate = if (data.amount.signum() > 0) dup(data.amount, data.date, data.description)?.toDto() else null,
            )
            else -> data
        }
    }

    private fun acquire(userId: Long) {
        val now = Instant.now()
        val window = calls.computeIfAbsent(userId) { ArrayDeque() }
        synchronized(window) {
            while (window.isNotEmpty() && window.peekFirst().isBefore(now.minusSeconds(3600))) window.pollFirst()
            if (window.size >= props.ai.requestsPerHour) {
                throw ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Limite de leituras por IA atingido. Tente mais tarde.")
            }
            window.addLast(now)
        }
    }
}
