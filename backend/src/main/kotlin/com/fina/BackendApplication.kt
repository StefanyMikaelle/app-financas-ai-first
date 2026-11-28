package com.fina

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class BackendApplication

fun main(args: Array<String>) {
    // "Hoje" for dates and installments is the user's day in Brazil unless TZ is set explicitly.
    if (System.getenv("TZ").isNullOrBlank()) java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("America/Sao_Paulo"))
    runApplication<BackendApplication>(*args)
}
