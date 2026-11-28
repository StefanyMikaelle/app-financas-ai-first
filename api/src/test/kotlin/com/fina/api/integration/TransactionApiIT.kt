package com.fina.api.integration

import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import kotlin.test.assertEquals

class TransactionApiIT : IntegrationTest() {
    private fun tv(confirm: Boolean = false) =
        """{"type":"EXPENSE","amount":1800.00,"date":"$today","description":"Tv 4k","installments":10,"confirmDuplicate":$confirm}"""

    @Test
    fun `registra compra parcelada e lista no mes`() {
        postJson("/api/transactions", tv()).andExpect {
            status { isCreated() }
            jsonPath("$.length()") { value(10) }
            jsonPath("$[0].amount") { value(180.0) }
            jsonPath("$[0].category") { value("SHOPPING") }
            jsonPath("$[0].installment") { value("1/10") }
        }
        mvc.get("/api/transactions?month=${today.toString().take(7)}").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(1) }
        }
        assertEquals(10, transactions.count())
    }

    @Test
    fun `avisa repeticao com 409 e salva quando confirmado`() {
        postJson("/api/transactions", tv()).andExpect { status { isCreated() } }
        postJson("/api/transactions", tv()).andExpect {
            status { isConflict() }
            jsonPath("$.existing.description") { value("Tv 4k") }
        }
        postJson("/api/transactions", tv(confirm = true)).andExpect { status { isCreated() } }
        assertEquals(20, transactions.count())
    }

    @Test
    fun `valida entrada invalida com 400`() {
        postJson("/api/transactions", """{"type":"EXPENSE","amount":0,"date":"$today","description":""}""")
            .andExpect { status { isBadRequest() } }
        postJson("/api/transactions", """{"type":"XPTO"}""").andExpect { status { isBadRequest() } }
    }

    @Test
    fun `recusa categoria que nao combina com o tipo com 422`() {
        postJson("/api/transactions", """{"type":"INCOME","amount":10,"date":"$today","description":"x","category":"MARKET"}""")
            .andExpect {
                status { isUnprocessableContent() }
                jsonPath("$.detail") { value("A categoria Mercado não combina com o tipo INCOME.") }
            }
    }

    @Test
    fun `resume o mes por categoria`() {
        postJson("/api/transactions", """{"type":"INCOME","amount":5000,"date":"$today","description":"Salário"}""")
        postJson("/api/transactions", """{"type":"EXPENSE","amount":1200,"date":"$today","description":"Aluguel"}""")
        postJson("/api/transactions", """{"type":"EXPENSE","amount":300,"date":"$today","description":"Supermercado"}""")
        mvc.get("/api/summary?month=${today.toString().take(7)}").andExpect {
            status { isOk() }
            jsonPath("$.income") { value(5000.0) }
            jsonPath("$.expenses") { value(1500.0) }
            jsonPath("$.balance") { value(3500.0) }
            jsonPath("$.byCategory[0].label") { value("Moradia") }
            jsonPath("$.byCategory[0].percent") { value(80) }
        }
    }
}
