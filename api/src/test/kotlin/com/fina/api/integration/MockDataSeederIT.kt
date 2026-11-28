package com.fina.api.integration

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import java.time.LocalDate
import java.time.ZoneId

/** Garante que a aplicação sobe com os dados mockados prontos para demonstração. */
@SpringBootTest(properties = ["fina.seed.enabled=true", "spring.datasource.url=jdbc:h2:mem:seed;DB_CLOSE_DELAY=-1"])
@AutoConfigureMockMvc
class MockDataSeederIT {
    @Autowired lateinit var mvc: MockMvc

    @Test
    fun `sobe com 3 meses de lancamentos e 2 metas`() {
        val lastMonth = LocalDate.now(ZoneId.of("America/Sao_Paulo")).minusMonths(1).toString().take(7)
        mvc.get("/api/summary?month=$lastMonth").andExpect {
            status { isOk() }
            jsonPath("$.income") { value(5200.0) }
            jsonPath("$.byCategory.length()") { value(6) }
        }
        mvc.get("/api/goals").andExpect { jsonPath("$.length()") { value(2) } }
    }
}
