package com.fina.api.domain

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class MoneyTest {
    @Test
    fun `divide 100 reais em 3 parcelas sem perder centavos`() {
        val parts = Money.of("100.00").splitInto(3)
        assertEquals(listOf(Money(3334), Money(3333), Money(3333)), parts)
        assertEquals(Money.of("100.00"), parts.sum())
    }

    @Test
    fun `arredonda o plano de economia para cima`() {
        assertEquals(Money(334), Money(1000).divideRoundingUp(3))
    }

    @Test
    fun `converte BigDecimal com duas casas`() {
        assertEquals(Money(1999), Money.of("19.99"))
        assertEquals("19.99", Money(1999).toBigDecimal().toPlainString())
    }
}
