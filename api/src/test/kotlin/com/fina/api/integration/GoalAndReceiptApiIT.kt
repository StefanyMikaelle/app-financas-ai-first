package com.fina.api.integration

import com.jayway.jsonpath.JsonPath
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import java.util.UUID
import kotlin.test.assertEquals

class GoalAndReceiptApiIT : IntegrationTest() {
    @Test
    fun `cria meta deposita e acompanha o plano`() {
        val body = postJson("/api/goals", """{"name":"Notebook","target":4000,"deadline":"${today.plusYears(1)}"}""")
            .andExpect {
                status { isCreated() }
                jsonPath("$.perMonth") { value(333.34) }
                jsonPath("$.progressPercent") { value(0) }
            }.andReturn().response.contentAsString
        val id = JsonPath.read<String>(body, "$.id")

        postJson("/api/goals/$id/deposits", """{"amount":1000}""").andExpect {
            status { isOk() }
            jsonPath("$.saved") { value(1000.0) }
            jsonPath("$.progressPercent") { value(25) }
        }
        mvc.get("/api/goals").andExpect { jsonPath("$.length()") { value(1) } }
    }

    @Test
    fun `meta com prazo passado e meta inexistente`() {
        postJson("/api/goals", """{"name":"X","target":10,"deadline":"${today.minusDays(1)}"}""")
            .andExpect { status { isUnprocessableContent() } }
        postJson("/api/goals/${UUID.randomUUID()}/deposits", """{"amount":10}""").andExpect { status { isNotFound() } }
    }

    @Test
    fun `le recibo mockado e nao salva nada sem confirmacao`() {
        postJson("/api/receipts/read", """{"content":"foto-do-recibo"}""").andExpect {
            status { isOk() }
            jsonPath("$.merchant") { exists() }
            jsonPath("$.items") { isArray() }
            jsonPath("$.saved") { value(false) }
        }
        assertEquals(0, transactions.count())
    }

    @Test
    fun `lista categorias`() {
        mvc.get("/api/categories").andExpect { jsonPath("$[?(@.id=='MARKET')].label") { value("Mercado") } }
    }
}
