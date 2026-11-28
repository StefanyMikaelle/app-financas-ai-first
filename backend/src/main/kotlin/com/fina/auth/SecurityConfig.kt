package com.fina.auth

import com.fina.common.FinaProperties
import com.nimbusds.jose.jwk.source.ImmutableSecret
import com.nimbusds.jose.proc.SecurityContext
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.Customizer
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.security.web.SecurityFilterChain
import java.security.SecureRandom
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

@Configuration
class SecurityConfig(private val props: FinaProperties) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Bean
    fun jwtKey(): SecretKey {
        val secret = props.jwt.secret
        val bytes = when {
            secret.isEmpty() -> {
                log.warn("FINA_JWT_SECRET não definido: usando chave aleatória (logins expiram ao reiniciar).")
                ByteArray(32).also { SecureRandom().nextBytes(it) }
            }
            secret.length < 32 -> error("FINA_JWT_SECRET precisa ter pelo menos 32 caracteres.")
            else -> secret.toByteArray()
        }
        return SecretKeySpec(bytes, "HmacSHA256")
    }

    @Bean
    fun jwtDecoder(jwtKey: SecretKey): JwtDecoder =
        NimbusJwtDecoder.withSecretKey(jwtKey).macAlgorithm(MacAlgorithm.HS256).build()

    @Bean
    fun jwtEncoder(jwtKey: SecretKey): JwtEncoder = NimbusJwtEncoder(ImmutableSecret<SecurityContext>(jwtKey))

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests {
                it.requestMatchers("/api/auth/register", "/api/auth/login", "/api/health", "/error").permitAll()
                    .anyRequest().authenticated()
            }
            .oauth2ResourceServer { it.jwt(Customizer.withDefaults()) }
        return http.build()
    }
}
