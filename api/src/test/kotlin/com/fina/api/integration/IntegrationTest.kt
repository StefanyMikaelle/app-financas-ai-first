package com.fina.api.integration

import com.fina.api.adapter.persistence.GoalJpaRepository
import com.fina.api.adapter.persistence.TransactionJpaRepository
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import java.time.LocalDate
import java.time.ZoneId

/** Sobe a aplicação inteira (H2 + JPA + MVC) sem os dados mockados, para cada teste controlar o próprio cenário. */
@SpringBootTest(properties = ["fina.seed.enabled=false"])
@AutoConfigureMockMvc
abstract class IntegrationTest {
    @Autowired lateinit var mvc: MockMvc
    @Autowired lateinit var transactions: TransactionJpaRepository
    @Autowired lateinit var goals: GoalJpaRepository

    val today: LocalDate get() = LocalDate.now(ZoneId.of("America/Sao_Paulo"))

    @BeforeEach
    fun cleanDatabase() {
        transactions.deleteAll()
        goals.deleteAll()
    }

    fun postJson(url: String, json: String) = mvc.post(url) {
        contentType = MediaType.APPLICATION_JSON
        content = json
    }
}
