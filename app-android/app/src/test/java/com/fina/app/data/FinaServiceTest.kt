package com.fina.app.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset
import kotlin.test.assertFailsWith

/** Casos de uso locais (os mesmos da API v1), sobre um banco em memória. */
class FinaServiceTest {
    private val service = FinaService(InMemoryStorage(), Clock.fixed(Instant.parse("2026-12-03T12:00:00Z"), ZoneOffset.UTC))
    private val dec = YearMonth.of(2026, 12)

    private fun expense(desc: String, amount: Double, date: String = "2026-12-03", installments: Int = 1, confirm: Boolean = false) =
        RegisterTransactionRequest("EXPENSE", amount, date, desc, null, installments, confirm)

    @Test fun `salva gasto com categoria sugerida e aparece no resumo`() = runTest {
        val saved = service.register(expense("Pizza no sábado", 45.90)) as RegisterOutcome.Saved
        assertEquals("FOOD", saved.transactions.single().category)
        service.register(RegisterTransactionRequest("INCOME", 100.0, "2026-12-01", "Pix do freela", null, 1, false))
        val s = service.summary(dec)
        assertEquals(100.0, s.income, 0.001)
        assertEquals(45.90, s.expenses, 0.001)
        assertEquals(54.10, s.balance, 0.001)
        assertEquals(listOf("FOOD"), s.byCategory.map { it.category })
    }

    @Test fun `avisa repetido e salva quando confirmado`() = runTest {
        service.register(expense("Mercado Extra", 120.0))
        val dup = service.register(expense("mercado extra", 120.0, date = "2026-12-05"))
        assertTrue(dup is RegisterOutcome.Duplicate)
        assertTrue(service.register(expense("mercado extra", 120.0, date = "2026-12-05", confirm = true)) is RegisterOutcome.Saved)
        assertEquals(2, service.transactions(dec).size)
    }

    @Test fun `parcela em meses seguintes`() = runTest {
        val saved = service.register(expense("Celular novo", 100.0, installments = 3)) as RegisterOutcome.Saved
        assertEquals(listOf("1/3", "2/3", "3/3"), saved.transactions.map { it.installment })
        assertEquals(listOf(33.34), service.transactions(dec).map { it.amount })
        assertEquals(1, service.transactions(YearMonth.of(2027, 2)).size)
    }

    @Test fun `recusa valor zero e categoria de outro tipo`() = runTest {
        assertTrue(service.register(expense("Nada", 0.0)) is RegisterOutcome.Failed)
        val wrong = service.register(RegisterTransactionRequest("EXPENSE", 10.0, "2026-12-03", "Teste", "SALARY", 1, false))
        assertTrue(wrong is RegisterOutcome.Failed)
        assertTrue(service.transactions(dec).isEmpty())
    }

    @Test fun `cria meta, deposita e calcula plano`() = runTest {
        val goal = service.createGoal(CreateGoalRequest("Viagem", 1200.0, "2027-12-03"))
        assertEquals(100.0, goal.perMonth, 0.001)
        val after = service.deposit(goal.id, DepositRequest(600.0))
        assertEquals(50, after.progressPercent)
        assertEquals(listOf(600.0), service.goals().map { it.saved })
        assertFailsWith<IllegalArgumentException> { service.createGoal(CreateGoalRequest("Ontem", 10.0, "2026-12-02")) }
    }
}
