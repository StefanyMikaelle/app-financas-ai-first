package com.fina.app

import com.fina.app.ui.parseAmount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatTest {
    @Test fun `aceita só valores sem ambiguidade`() {
        assertEquals(1500.9, parseAmount("1.500,90")!!, 0.0)
        assertEquals(45.9, parseAmount("45.90")!!, 0.0)
        assertEquals(1234.56, parseAmount("1,234.56")!!, 0.0)
        assertEquals(1500.0, parseAmount("1.500")!!, 0.0)
        assertEquals(45.9, parseAmount("R$ 45,90")!!, 0.0)
        assertEquals(45.9, parseAmount("R$\u00A045,90")!!, 0.0)
        listOf("10,005", "abc", "-45,90", "R$ 45,90.", "1,234.", "1,234", "0.125", "0,125.00", "1.2.3,4.5")
            .forEach { assertNull(it, parseAmount(it)) }
    }
}
