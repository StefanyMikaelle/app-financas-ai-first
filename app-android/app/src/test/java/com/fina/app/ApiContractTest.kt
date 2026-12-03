package com.fina.app

import com.fina.app.data.ApiFactory
import com.fina.app.data.Goal
import com.fina.app.data.ReceiptSuggestion
import com.fina.app.data.Summary
import com.fina.app.ui.parseAmount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Confere que o app entende as respostas reais da API v1 (copiadas de uma execução local). */
class ApiContractTest {
    private val json = ApiFactory.json

    @Test fun `le resumo mensal`() {
        val s = json.decodeFromString(Summary.serializer(), """{"month":"2026-12","income":5350.0,"expenses":1290.4,"balance":4059.6,
            "byCategory":[{"category":"HOUSING","label":"Moradia","total":1200.0,"percent":93}]}""")
        assertEquals("HOUSING", s.byCategory.single().category)
        assertEquals(4059.6, s.balance, 0.001)
    }

    @Test fun `le meta com plano`() {
        val g = json.decodeFromString(Goal.serializer(), """{"id":"a1","name":"Viagem","target":2400.00,"saved":200.00,"deadline":"2027-12-01",
            "remaining":2200.00,"perMonth":183.34,"perWeek":42.31,"perDay":6.03,"progressPercent":8,"completed":false,"overdue":false}""")
        assertEquals(8, g.progressPercent)
    }

    @Test fun `le recibo sem repetido`() {
        val r = json.decodeFromString(ReceiptSuggestion.serializer(), """{"merchant":"Posto Shell","total":200.0,"date":"2026-12-01","confidence":88,
            "suggestedCategory":"TRANSPORT","items":[{"name":"Gasolina","quantity":1,"total":200.0}],"possibleDuplicate":null,"saved":false}""")
        assertNull(r.possibleDuplicate)
    }

    @Test fun `entende resposta 409 de repetido`() {
        val d = ApiFactory.parseDuplicate("""{"message":"Parece repetido.","existing":{"id":"x","type":"EXPENSE","amount":45.9,"date":"2026-12-01",
            "description":"Pizza","category":"FOOD","categoryLabel":"Alimentação","installment":null}}""")
        assertEquals("FOOD", d?.existing?.category)
    }

    @Test fun `mostra detail do ProblemDetail`() {
        val body = """{"type":"about:blank","title":"Unprocessable Entity","status":422,"detail":"O prazo da meta precisa ser no futuro."}"""
        assertEquals("O prazo da meta precisa ser no futuro.", ApiFactory.errorMessage(422, body))
        assertEquals("Erro 500 no servidor.", ApiFactory.errorMessage(500, "oops"))
    }

    @Test fun `converte valores digitados`() {
        assertEquals(1500.9, parseAmount("1.500,90")!!, 0.0)
        assertEquals(45.9, parseAmount("45.90")!!, 0.0)
        assertNull(parseAmount("10,005"))
        assertNull(parseAmount("abc"))
        assertEquals(1234.56, parseAmount("1,234.56")!!, 0.0)
        assertEquals(1500.0, parseAmount("1.500")!!, 0.0)
        assertEquals(45.9, parseAmount("R$ 45,90")!!, 0.0)
        assertNull(parseAmount("-45,90"))
        assertNull(parseAmount("R$ 45,90."))
        assertNull(parseAmount("1,234."))
        assertNull(parseAmount("1,234"))
        assertNull(parseAmount("0.125"))
        assertNull(parseAmount("0,125.00"))
        assertEquals(45.9, parseAmount("R$\u00A045,90")!!, 0.0)
        assertNull(parseAmount("1.2.3,4.5"))
    }

    @Test fun `rejeita endereco de API invalido`() {
        assertEquals(true, ApiFactory.isValidUrl("http://10.0.2.2:8080"))
        assertEquals(false, ApiFactory.isValidUrl(""))
        assertEquals(false, ApiFactory.isValidUrl("10.0.2.2:8080"))
    }
}
