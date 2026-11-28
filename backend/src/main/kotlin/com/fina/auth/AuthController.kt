package com.fina.auth

import com.fina.common.FinaProperties
import com.fina.common.userId
import jakarta.validation.Valid
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import com.fina.common.SlidingWindowLimiter
import java.time.Duration
import java.time.Instant

data class RegisterRequest(
    @field:NotBlank @field:Size(max = 80) val name: String,
    @field:Email @field:NotBlank val email: String,
    @field:Size(min = 8, max = 100) val password: String,
)

data class LoginRequest(@field:NotBlank val email: String, @field:NotBlank val password: String)

data class AuthResponse(val token: String, val name: String, val email: String)

data class MeResponse(val id: Long, val name: String, val email: String)

@RestController
@RequestMapping("/api")
class AuthController(
    private val users: AppUserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtEncoder: JwtEncoder,
    private val props: FinaProperties,
) {
    private val failedLogins = SlidingWindowLimiter(10, Duration.ofMinutes(15))

    @GetMapping("/health")
    fun health() = mapOf("status" to "ok")

    @PostMapping("/auth/register")
    fun register(@Valid @RequestBody body: RegisterRequest): AuthResponse {
        val email = body.email.trim().lowercase()
        if (body.password.toByteArray().size > 72) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Senha muito longa (máx. 72 bytes).")
        if (users.findByEmail(email) != null) throw ResponseStatusException(HttpStatus.CONFLICT, "E-mail já cadastrado.")
        val user = users.save(AppUser(email = email, name = body.name.trim(), passwordHash = passwordEncoder.encode(body.password)!!))
        return issue(user)
    }

    @PostMapping("/auth/login")
    fun login(@Valid @RequestBody body: LoginRequest): AuthResponse {
        val email = body.email.trim().lowercase()
        val attempt = failedLogins.tryAcquire(email)
        if (attempt == null) {
            throw ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Muitas tentativas. Tente novamente em 15 minutos.")
        }
        val user = users.findByEmail(email)
        if (user == null || !passwordEncoder.matches(body.password, user.passwordHash)) {
            throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos.")
        }
        failedLogins.release(email, attempt)
        return issue(user)
    }

    @GetMapping("/me")
    fun me(@AuthenticationPrincipal jwt: Jwt): MeResponse {
        val user = users.findById(jwt.userId).orElseThrow { ResponseStatusException(HttpStatus.UNAUTHORIZED) }
        return MeResponse(user.id!!, user.name, user.email)
    }

    private fun issue(user: AppUser): AuthResponse {
        val now = Instant.now()
        val claims = JwtClaimsSet.builder()
            .subject(user.id.toString())
            .issuedAt(now)
            .expiresAt(now.plus(props.jwt.ttl))
            .build()
        val token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).tokenValue
        return AuthResponse(token, user.name, user.email)
    }
}
