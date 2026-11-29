package com.fina.api.bdd

import com.fina.api.adapter.persistence.GoalJpaRepository
import com.fina.api.adapter.persistence.TransactionJpaRepository
import com.jayway.jsonpath.JsonPath
import io.cucumber.java.pt.Dado
import io.cucumber.java.pt.Então
import io.cucumber.java.pt.Quando
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Passos em português: traduzem a linguagem do negócio em chamadas reais à API. */
class FinaSteps(
    private val mvc: MockMvc,
    private val transactions: TransactionJpaRepository,
    private val goals: GoalJpaRepository,
) {
    private val today = LocalDate.now(ZoneId.of("America/Sao_Paulo"))
    private var status = 0
    private var body = ""
    private val goalIds = mutableMapOf<String, String>()

    private fun reais(text: String) = BigDecimal(text.replace(".", "").replace(",", "."))

    private fun post(url: String, json: String) {
        val response = mvc.post(url) { contentType = MediaType.APPLICATION_JSON; content = json }.andReturn().response
        status = response.status
        body = response.contentAsString
    }

    private fun get(url: String) {
        val response = mvc.get(url).andReturn().response
        status = response.status
        body = response.contentAsString
    }

    private fun <T> read(path: String): T = JsonPath.read(body, path)

    private fun registerExpense(amount: String, description: String, installments: Int = 1, confirm: Boolean = false) = post(
        "/api/transactions",
        """{"type":"EXPENSE","amount":${reais(amount)},"date":"$today","description":"$description","installments":$installments,"confirmDuplicate":$confirm}""",
    )

    @Dado("que não há lançamentos registrados")
    fun semLancamentos() = transactions.deleteAll()

    @Dado("que não há metas cadastradas")
    fun semMetas() = goals.deleteAll()

    @Dado("que já registrei um gasto de {string} com a descrição {string}")
    fun jaRegistrei(amount: String, description: String) {
        registerExpense(amount, description)
        assertEquals(201, status)
    }

    @Quando("eu registro um gasto de {string} com a descrição {string} em {int} parcelas")
    fun registroParcelado(amount: String, description: String, installments: Int) = registerExpense(amount, description, installments)

    @Quando("eu registro um gasto de {string} com a descrição {string}")
    fun registro(amount: String, description: String) = registerExpense(amount, description)

    @Quando("eu confirmo o gasto de {string} com a descrição {string} mesmo parecendo repetido")
    fun confirmo(amount: String, description: String) = registerExpense(amount, description, confirm = true)

    @Então("são criadas {int} parcelas de {string}")
    fun parcelasCriadas(count: Int, amount: String) {
        assertEquals(201, status)
        assertEquals(count, read<List<Any>>("$").size)
        assertEquals(reais(amount).toDouble(), read<Number>("$[0].amount").toDouble())
    }

    @Então("a categoria sugerida é {string}")
    fun categoriaSugerida(label: String) = assertEquals(label, read<String>("$[0].categoryLabel"))

    @Então("o app avisa que o lançamento parece repetido")
    fun avisoRepetido() {
        assertEquals(409, status)
        assertTrue(read<String>("$.message").startsWith("Parece repetido"))
    }

    @Então("existe(m) {int} lançamento(s) salvo(s)")
    fun quantidadeSalva(count: Int) = assertEquals(count.toLong(), transactions.count())

    @Dado("que recebi {string} de {string} neste mês")
    fun recebi(amount: String, description: String) =
        post("/api/transactions", """{"type":"INCOME","amount":${reais(amount)},"date":"$today","description":"$description"}""")

    @Dado("que gastei {string} com {string} neste mês")
    fun gastei(amount: String, description: String) = registerExpense(amount, description)

    @Quando("eu consulto o resumo do mês")
    fun consultoResumo() = get("/api/summary?month=${today.toString().take(7)}")

    @Então("o saldo do mês é {string}")
    fun saldo(amount: String) = assertEquals(reais(amount).toDouble(), read<Number>("$.balance").toDouble())

    @Então("a categoria com maior gasto é {string} com {int}% das saídas")
    fun maiorCategoria(label: String, percent: Int) {
        assertEquals(label, read<String>("$.byCategory[0].label"))
        assertEquals(percent, read<Int>("$.byCategory[0].percent"))
    }

    @Quando("eu crio a meta {string} de {string} para daqui a {int} meses")
    fun crioMeta(name: String, target: String, months: Int) {
        post("/api/goals", """{"name":"$name","target":${reais(target)},"deadline":"${today.plusMonths(months.toLong())}"}""")
        assertEquals(201, status)
        goalIds[name] = read("$.id")
    }

    @Dado("que tenho a meta {string} de {string} para daqui a {int} meses")
    fun tenhoMeta(name: String, target: String, months: Int) = crioMeta(name, target, months)

    @Quando("eu deposito {string} na meta {string}")
    fun deposito(amount: String, name: String) = post("/api/goals/${goalIds.getValue(name)}/deposits", """{"amount":${reais(amount)}}""")

    @Então("devo guardar {string} por mês")
    fun guardarPorMes(amount: String) = assertEquals(reais(amount).toDouble(), read<Number>("$.perMonth").toDouble())

    @Então("o progresso da meta é de {int}%")
    fun progresso(percent: Int) = assertEquals(percent, read<Int>("$.progressPercent"))

    @Então("a meta está concluída e não pede mais economia")
    fun concluida() {
        assertTrue(read<Boolean>("$.completed"))
        assertEquals(0.0, read<Number>("$.perMonth").toDouble())
    }

    @Quando("eu envio a foto de um recibo")
    fun envioRecibo() = post("/api/receipts/read", """{"content":"foto-recibo-mercado.jpg"}""")

    @Então("recebo o estabelecimento, o total, os itens e uma categoria sugerida")
    fun reciboLido() {
        assertEquals(200, status)
        assertTrue(read<String>("$.merchant").isNotBlank())
        assertTrue(read<Number>("$.total").toDouble() > 0)
        assertTrue(read<List<Any>>("$.items").isNotEmpty())
        assertTrue(read<String>("$.suggestedCategory").isNotBlank())
    }
}
