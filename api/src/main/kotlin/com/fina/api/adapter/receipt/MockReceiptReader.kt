package com.fina.api.adapter.receipt

import com.fina.api.application.port.ReceiptItem
import com.fina.api.application.port.ReceiptReader
import com.fina.api.application.port.ReceiptReading
import com.fina.api.domain.Money
import com.fina.api.domain.sum
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.LocalDate

/**
 * Leitor de recibos mockado: o mesmo conteúdo sempre devolve o mesmo recibo de exemplo.
 * Para usar IA real, crie outro [ReceiptReader] (ex.: OpenAiReceiptReader) e troque o bean.
 */
@Component
class MockReceiptReader(private val clock: Clock) : ReceiptReader {
    private val samples = listOf(
        "Supermercado Bom Preço" to listOf(
            ReceiptItem("Arroz 5kg", 1, Money.of("27.90")),
            ReceiptItem("Leite integral 1L", 6, Money.of("32.94")),
            ReceiptItem("Café 500g", 2, Money.of("37.80")),
            ReceiptItem("Feijão 1kg", 1, Money.of("8.99")),
        ),
        "Drogaria São Paulo" to listOf(
            ReceiptItem("Dipirona 500mg", 1, Money.of("12.50")),
            ReceiptItem("Protetor solar", 1, Money.of("59.90")),
        ),
        "Posto Shell" to listOf(ReceiptItem("Gasolina comum", 1, Money.of("200.00"))),
    )

    override fun read(content: String): ReceiptReading {
        val (merchant, items) = samples[Math.floorMod(content.hashCode(), samples.size)]
        return ReceiptReading(merchant, items.map { it.total }.sum(), LocalDate.now(clock), items, confidence = 92)
    }
}
