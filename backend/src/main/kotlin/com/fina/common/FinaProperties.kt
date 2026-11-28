package com.fina.common

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties("fina")
data class FinaProperties(
    val jwt: Jwt = Jwt(),
    val ai: Ai = Ai(),
) {
    data class Jwt(val secret: String = "", val ttl: Duration = Duration.ofDays(7))

    data class Ai(
        val requestsPerHour: Int = 60,
        val globalRequestsPerHour: Int = 500,
        val maxRequestBytes: Long = 12_000_000,
        val maxTextChars: Int = 5_000,
        val maxImageBase64Chars: Int = 8_000_000,
        val openai: OpenAi = OpenAi(),
        val azure: Azure = Azure(),
    )

    data class OpenAi(
        val apiKey: String = "",
        val model: String = "gpt-4o-mini",
        val baseUrl: String = "https://api.openai.com/v1",
    )

    data class Azure(
        val endpoint: String = "",
        val apiKey: String = "",
        val deployment: String = "",
        val apiVersion: String = "2024-10-21",
    )
}
