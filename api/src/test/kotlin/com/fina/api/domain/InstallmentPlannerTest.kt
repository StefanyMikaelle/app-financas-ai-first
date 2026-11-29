package com.fina.api.domain

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InstallmentPlannerTest {
    private val planner = InstallmentPlanner()
    private fun draft(type: TransactionType = TransactionType.EXPENSE, amount: String = "1800.00", n: Int = 10, date: String = "2026-01-31") =
        TransactionDraft(type, Money.of(amount), LocalDate.parse(date), "Tv 4k",
            if (type == TransactionType.EXPENSE) Category.SHOPPING else Category.SALARY, n)

    @Test
    fun `parcela uma compra mes a mes`() {
        val parts = planner.plan(draft())
        assertEquals(10, parts.size)
        assertEquals(Money.of("180.00"), parts.first().amount)
        assertEquals((1..10).toList(), parts.map { it.installment!!.number })
        assertEquals(1, parts.map { it.installment!!.groupId }.toSet().size)
    }

    @Test
    fun `parcela de dia 31 cai no ultimo dia de fevereiro`() {
        assertEquals(LocalDate.parse("2026-02-28"), planner.plan(draft())[1].date)
    }

    @Test
    fun `entrada nunca e parcelada`() {
        val result = planner.plan(draft(type = TransactionType.INCOME, amount = "5000.00", n = 3))
        assertEquals(1, result.size)
        assertNull(result.single().installment)
    }

    @Test
    fun `rejeita numero de parcelas fora do limite`() {
        assertThrows<IllegalArgumentException> { planner.plan(draft(n = 73)) }
    }
}
