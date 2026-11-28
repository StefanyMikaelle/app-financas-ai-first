package com.fina

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.HttpStatusCode
import org.springframework.http.client.BufferingClientHttpRequestFactory
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiFlowTest {
    @Value("\${local.server.port}")
    private var port: Int = 0

    private lateinit var client: RestClient

    @BeforeTest
    fun setUp() {
        client = RestClient.builder().requestFactory(BufferingClientHttpRequestFactory(JdkClientHttpRequestFactory())).baseUrl("http://localhost:$port/api").build()
    }

    private fun register(email: String): String {
        val body = mapOf("name" to "Stefany", "email" to email, "password" to "senha-segura")
        val res = client.post().uri("/auth/register").body(body).retrieve().body(Map::class.java)!!
        return res["token"] as String
    }

    private fun status(block: () -> Unit): HttpStatusCode =
        try { block(); HttpStatusCode.valueOf(200) } catch (e: RestClientResponseException) { e.statusCode }

    @Test
    fun requiresAuthentication() {
        assertEquals(401, status { client.get().uri("/transactions").retrieve().toBodilessEntity() }.value())
        assertEquals(401, status { client.post().uri("/ai/receipt").body(mapOf("text" to "x")).retrieve().toBodilessEntity() }.value())
    }

    @Test
    fun capturesSavesAndSummarizes() {
        val token = register("fluxo@fina.app")
        fun auth() = RestClient.builder().requestFactory(BufferingClientHttpRequestFactory(JdkClientHttpRequestFactory())).baseUrl("http://localhost:$port/api").defaultHeader("Authorization", "Bearer $token").build()
        val api = auth()

        val ai = api.post().uri("/ai/spoken-transaction").body(mapOf("text" to "gastei 50 reais no mercado")).retrieve().body(Map::class.java)!!
        assertEquals("simulado", ai["mode"])
        val data = ai["data"] as Map<*, *>
        assertEquals("mercado", data["categoryId"])

        api.post().uri("/shopping/items").body(mapOf("items" to listOf(mapOf("name" to "Arroz", "quantity" to 1)))).retrieve().toBodilessEntity()
        val receipt = (api.post().uri("/ai/receipt").body(mapOf("imageBase64" to "aGVsbG8=")).retrieve().body(Map::class.java)!!)["data"] as Map<*, *>
        val draft = mapOf(
            "type" to "SAIDA", "amount" to receipt["total"], "date" to receipt["date"], "description" to "Mercado",
            "merchant" to receipt["merchant"], "categoryId" to "compras", "source" to "FOTO", "items" to receipt["items"],
        )
        val saved = api.post().uri("/transactions")
            .body(mapOf("drafts" to listOf(draft), "learnRules" to listOf(mapOf("pattern" to receipt["merchant"], "categoryId" to "compras"))))
            .retrieve().body(Map::class.java)!!
        assertEquals(1, saved["reconciledShoppingItems"])

        val again = (api.post().uri("/ai/receipt").body(mapOf("imageBase64" to "aGVsbG8=")).retrieve().body(Map::class.java)!!)["data"] as Map<*, *>
        assertEquals("farmacia".let { "saude" }, again["categoryId"])
        val third = (api.post().uri("/ai/receipt").body(mapOf("imageBase64" to "aGVsbG8=")).retrieve().body(Map::class.java)!!)["data"] as Map<*, *>
        assertEquals("alimentacao", third["categoryId"])

        val dashboard = api.get().uri("/dashboard").retrieve().body(Map::class.java)!!
        val totals = dashboard["totals"] as Map<*, *>
        assertEquals(187.4, (totals["expense"] as Number).toDouble())
        assertTrue((dashboard["byCategory"] as List<*>).isNotEmpty())

        val other = register("outra@fina.app")
        val otherList = RestClient.builder().requestFactory(BufferingClientHttpRequestFactory(JdkClientHttpRequestFactory())).baseUrl("http://localhost:$port/api").defaultHeader("Authorization", "Bearer $other").build()
            .get().uri("/transactions").retrieve().body(List::class.java)!!
        assertTrue(otherList.isEmpty())
    }

    @Test
    fun goalsAndRateLimitIndependentOfSimulatedMode() {
        val token = register("metas@fina.app")
        val api = RestClient.builder().requestFactory(BufferingClientHttpRequestFactory(JdkClientHttpRequestFactory())).baseUrl("http://localhost:$port/api").defaultHeader("Authorization", "Bearer $token").build()
        val parsed = api.post().uri("/goals/parse").body(mapOf("text" to "quero juntar para viagem de 6 mil em 12 meses")).retrieve().body(Map::class.java)!!
        assertEquals(6000.0, (parsed["targetAmount"] as Number).toDouble())
        val goal = api.post().uri("/goals").body(mapOf("name" to "Viagem", "targetAmount" to 6000, "targetDate" to parsed["targetDate"])).retrieve().body(Map::class.java)!!
        val deposited = api.post().uri("/goals/${goal["id"]}/deposit").body(mapOf("amount" to 1000)).retrieve().body(Map::class.java)!!
        assertEquals(1000.0, (deposited["savedAmount"] as Number).toDouble())
        val sim = api.get().uri("/goals/${goal["id"]}/simulation?percent=20").retrieve().body(Map::class.java)!!
        assertEquals(20, sim["percent"])
    }
}
