package com.fina.api.application

import com.fina.api.application.port.GoalRepository
import com.fina.api.application.usecase.CreateGoalUseCase
import com.fina.api.application.usecase.DepositToGoalUseCase
import com.fina.api.domain.Goal
import com.fina.api.domain.Money
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlin.test.assertEquals

class GoalUseCasesTest {
    private val repository = mockk<GoalRepository>()
    private val clock = Clock.fixed(LocalDate.parse("2026-01-01").atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant(), ZoneId.of("America/Sao_Paulo"))

    @Test
    fun `cria meta e devolve o plano de economia`() {
        every { repository.save(any()) } answers { firstArg() }
        val result = CreateGoalUseCase(repository, clock).execute("Notebook", Money.of("4000.00"), LocalDate.parse("2026-09-01"))
        assertEquals(Money.of("500.00"), result.plan.perMonth)
    }

    @Test
    fun `recusa meta com prazo no passado`() {
        assertThrows<IllegalArgumentException> {
            CreateGoalUseCase(repository, clock).execute("Notebook", Money.of("4000.00"), LocalDate.parse("2025-12-01"))
        }
    }

    @Test
    fun `deposita e recalcula o plano`() {
        val goal = Goal(name = "Viagem", target = Money.of("1000.00"), deadline = LocalDate.parse("2026-11-01"))
        every { repository.findById(goal.id) } returns goal
        every { repository.save(any()) } answers { firstArg() }
        val result = DepositToGoalUseCase(repository, clock).execute(goal.id, Money.of("250.00"))
        assertEquals(Money.of("250.00"), result.goal.saved)
        assertEquals(25, result.plan.progressPercent)
    }

    @Test
    fun `deposito em meta inexistente gera NotFound`() {
        every { repository.findById(any()) } returns null
        assertThrows<NotFoundException> { DepositToGoalUseCase(repository, clock).execute(UUID.randomUUID(), Money(100)) }
    }
}
