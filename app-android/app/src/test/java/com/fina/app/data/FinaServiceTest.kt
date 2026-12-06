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

class FinaServiceEditTest {
    private val service = FinaService(InMemoryStorage(), Clock.fixed(Instant.parse("2026-12-03T12:00:00Z"), ZoneOffset.UTC))

    private suspend fun save(desc: String, amount: Double, installments: Int = 1, date: String = "2026-12-03") =
        (service.register(RegisterTransactionRequest("EXPENSE", amount, date, desc, null, installments, true)) as RegisterOutcome.Saved).transactions

    @Test fun `edita lancamento e recalcula o resumo`() = runTest {
        val t = save("Pizza", 45.90).single()
        val edited = service.updateTransaction(t.id, UpdateTransactionRequest("EXPENSE", 50.0, "2026-11-30", "Uber pro trabalho", null))
        assertEquals("TRANSPORT", edited.category)
        assertTrue(service.transactions(YearMonth.of(2026, 12)).isEmpty())
        assertEquals(50.0, service.summary(YearMonth.of(2026, 11)).expenses, 0.001)
        assertFailsWith<IllegalArgumentException> { service.updateTransaction(t.id, UpdateTransactionRequest("EXPENSE", 0.0, "2026-11-30", "x", null)) }
        assertFailsWith<IllegalArgumentException> { service.updateTransaction(t.id, UpdateTransactionRequest("INCOME", 10.0, "2026-11-30", "x", "FOOD")) }
    }

    @Test fun `exclui uma parcela ou a compra inteira`() = runTest {
        val parcels = save("Celular", 300.0, installments = 3)
        service.deleteTransaction(parcels[1].id)
        assertTrue(service.transactions(YearMonth.of(2027, 1)).isEmpty())
        assertEquals(1, service.transactions(YearMonth.of(2027, 2)).size)
        service.deleteTransaction(parcels[0].id, wholeGroup = true)
        assertTrue(service.transactions(YearMonth.of(2026, 12)).isEmpty())
        assertTrue(service.transactions(YearMonth.of(2027, 2)).isEmpty())
    }

    @Test fun `resume o ano mes a mes`() = runTest {
        save("Celular", 300.0, installments = 3)
        service.register(RegisterTransactionRequest("INCOME", 1000.0, "2026-05-10", "Salario", null, 1, false))
        val y = service.yearSummary(java.time.Year.of(2026))
        assertEquals(1000.0, y.total.income, 0.001)
        assertEquals(100.0, y.total.expenses, 0.001)
        assertEquals(12, y.months.size)
        assertEquals(1000.0, y.months[4].income, 0.001)
        assertEquals(100.0, y.months[11].expenses, 0.001)
        assertEquals(200.0, service.yearSummary(java.time.Year.of(2027)).total.expenses, 0.001)
    }

    @Test fun `edita e exclui meta`() = runTest {
        val g = service.createGoal(CreateGoalRequest("Viagem", 1200.0, "2027-12-03"))
        val edited = service.updateGoal(g.id, UpdateGoalRequest("Viagem Nordeste", 2400.0, 600.0, g.deadline))
        assertEquals(25, edited.progressPercent)
        assertFailsWith<IllegalArgumentException> { service.updateGoal(g.id, UpdateGoalRequest("Viagem", 2400.0, 0.0, "2026-01-01")) }
        assertFailsWith<IllegalArgumentException> { service.updateGoal(g.id, UpdateGoalRequest("Viagem", 2400.0, -1.0, g.deadline)) }
        service.deposit(g.id, DepositRequest(100.0))
        assertEquals(700.0, service.updateGoal(g.id, UpdateGoalRequest("Viagem", 2400.0, null, g.deadline)).saved, 0.001)
        service.deleteGoal(g.id)
        assertTrue(service.goals().isEmpty())
    }
}
