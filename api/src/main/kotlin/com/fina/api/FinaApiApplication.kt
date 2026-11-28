package com.fina.api

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class FinaApiApplication

fun main(args: Array<String>) {
    runApplication<FinaApiApplication>(*args)
}
