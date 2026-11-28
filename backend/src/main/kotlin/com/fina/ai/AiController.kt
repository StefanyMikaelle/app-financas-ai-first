package com.fina.ai

import com.fina.common.FinaProperties
import com.fina.common.userId
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.filter.OncePerRequestFilter
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/ai")
class AiController(private val service: AiService) {
    @PostMapping("/{task}")
    fun run(@AuthenticationPrincipal jwt: Jwt, @PathVariable task: String, @RequestBody body: AiRequest): AiResponse {
        val aiTask = AiTask.fromPath(task) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Tarefa desconhecida: $task")
        return service.run(jwt.userId, aiTask, body)
    }
}

/** Rejects oversized AI uploads before the body is read. */
@Component
class AiRequestSizeFilter(private val props: FinaProperties) : OncePerRequestFilter() {
    override fun shouldNotFilter(request: HttpServletRequest) = !request.requestURI.startsWith("/api/ai/")

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val length = request.contentLengthLong
        when {
            length < 0 -> response.sendError(HttpStatus.LENGTH_REQUIRED.value(), "Content-Length obrigatório.")
            length > props.ai.maxRequestBytes -> response.sendError(HttpStatus.PAYLOAD_TOO_LARGE.value(), "Requisição muito grande.")
            else -> chain.doFilter(request, response)
        }
    }
}
