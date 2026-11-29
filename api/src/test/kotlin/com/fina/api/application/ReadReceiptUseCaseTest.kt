package com.fina.api.application

import com.fina.api.application.port.ReceiptReader
import com.fina.api.application.port.ReceiptReading
import com.fina.api.application.port.TransactionRepository
import com.fina.api.application.usecase.ReadReceiptUseCase
import com.fina.api.domain.Category
import com.fina.api.domain.CategorySuggester
import com.fina.api.domain.DuplicateDetector
import com.fina.api.domain.Money
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReadReceiptUseCaseTest {
    @Test
    fun `le o recibo sugere categoria e nao salva nada`() {
        val reading = ReceiptReading("Supermercado Bom Preço", Money.of("187.40"), LocalDate.parse("2026-11-27"), emptyList(), 92)
        val repository = mockk<TransactionRepository>()
        every { repository.findBetween(any(), any()) } returns emptyList()

        val result = ReadReceiptUseCase(ReceiptReader { reading }, repository, CategorySuggester(), DuplicateDetector()).execute("foto")

        assertEquals(Category.MARKET, result.suggestedCategory)
        assertNull(result.possibleDuplicate)
        verify(exactly = 0) { repository.saveAll(any()) }
    }
}
