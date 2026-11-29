package com.fina.api.domain

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GoalTest {
    private val today = LocalDate.parse("2026-01-01")
    private val goal = Goal(name = "Notebook", target = Money.of("4000.00"), deadline = LocalDate.parse("2026-09-01"))

    @Test
    fun `calcula quanto guardar por mes semana e dia`() {
        val plan = goal.deposit(Money.of("500.00")).plan(today)
        assertEquals(Money.of("3500.00"), plan.remaining)
        assertEquals(Money.of("437.50"), plan.perMonth)
        assertEquals(12, plan.progressPercent)
    }

    @Test
    fun `meta atingida nao pede mais economia`() {
        val plan = goal.deposit(Money.of("4000.00")).plan(today)
        assertTrue(plan.completed)
        assertEquals(Money.ZERO, plan.perMonth)
    }

    @Test
    fun `prazo vencido com saldo faltando fica atrasada`() {
        assertTrue(goal.plan(LocalDate.parse("2026-10-01")).overdue)
    }

    @Test
    fun `deposito precisa ser positivo`() {
        assertThrows<IllegalArgumentException> { goal.deposit(Money.ZERO) }
    }
}
