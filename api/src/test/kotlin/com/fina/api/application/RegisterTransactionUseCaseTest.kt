package com.fina.api.application

import com.fina.api.application.port.TransactionRepository
import com.fina.api.application.usecase.RegisterTransactionCommand
import com.fina.api.application.usecase.RegisterTransactionResult
import com.fina.api.application.usecase.RegisterTransactionUseCase
import com.fina.api.domain.Category
import com.fina.api.domain.CategorySuggester
import com.fina.api.domain.DuplicateDetector
import com.fina.api.domain.InstallmentPlanner
import com.fina.api.domain.Money
import com.fina.api.domain.Transaction
import com.fina.api.domain.TransactionType
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Test
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertIs

class RegisterTransactionUseCaseTest {
    private val repository = mockk<TransactionRepository>()
    private val useCase = RegisterTransactionUseCase(repository, CategorySuggester(), InstallmentPlanner(), DuplicateDetector())
    private val day = LocalDate.parse("2026-11-27")

    private fun command(confirm: Boolean = false) = RegisterTransactionCommand(
        type = TransactionType.EXPENSE, amount = Money.of("1800.00"), date = day,
        description = "Tv 4k", installments = 10, confirmDuplicate = confirm,
    )

    @Test
    fun `dado um gasto parcelado sem repeticao quando registrar entao salva as parcelas com categoria sugerida`() {
        every { repository.findBetween(any(), any()) } returns emptyList()
        val saved = slot<List<Transaction>>()
        every { repository.saveAll(capture(saved)) } answers { saved.captured }

        val result = useCase.execute(command())

        assertIs<RegisterTransactionResult.Saved>(result)
        assertEquals(10, saved.captured.size)
        assertEquals(Category.SHOPPING, saved.captured.first().category)
    }

    @Test
    fun `dado um lancamento parecido quando registrar sem confirmar entao avisa e nao salva`() {
        val existing = Transaction(type = TransactionType.EXPENSE, amount = Money.of("180.00"), date = day,
            description = "Tv 4k", category = Category.SHOPPING,
            installment = com.fina.api.domain.Installment(1, 10, java.util.UUID.randomUUID()))
        every { repository.findBetween(day.minusDays(3), day.plusDays(3)) } returns listOf(existing)

        val result = useCase.execute(command())

        assertEquals(RegisterTransactionResult.DuplicateSuspected(existing), result)
        verify(exactly = 0) { repository.saveAll(any()) }
    }

    @Test
    fun `quando o usuario confirma a repeticao entao salva sem consultar duplicidade`() {
        every { repository.saveAll(any()) } answers { firstArg() }

        assertIs<RegisterTransactionResult.Saved>(useCase.execute(command(confirm = true)))
        verify(exactly = 0) { repository.findBetween(any(), any()) }
    }
}
