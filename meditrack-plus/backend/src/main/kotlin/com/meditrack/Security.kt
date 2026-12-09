package com.meditrack

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.stereotype.Service
import org.springframework.web.filter.OncePerRequestFilter
import java.util.Date

@Service
class JwtService(@Value("\${meditrack.jwt.secret}") secret: String) {
    private val key = Keys.hmacShaKeyFor(secret.toByteArray())

    fun generate(userId: Long): String = Jwts.builder()
        .subject(userId.toString())
        .issuedAt(Date())
        .expiration(Date(System.currentTimeMillis() + 7L * 24 * 3600 * 1000))
        .signWith(key)
        .compact()

    fun parse(token: String): Long =
        Jwts.parser().verifyWith(key).build().parseSignedClaims(token).payload.subject.toLong()
}

class JwtFilter(private val jwt: JwtService) : OncePerRequestFilter() {
    override fun doFilterInternal(req: HttpServletRequest, res: HttpServletResponse, chain: FilterChain) {
        req.getHeader("Authorization")?.takeIf { it.startsWith("Bearer ") }?.let { header ->
            try {
                val id = jwt.parse(header.substring(7))
                SecurityContextHolder.getContext().authentication =
                    UsernamePasswordAuthenticationToken(id, null, emptyList())
            } catch (_: Exception) { /* invalid token -> stays unauthenticated */ }
        }
        chain.doFilter(req, res)
    }
}

@Configuration
class SecurityConfig(private val jwt: JwtService) {
    @Bean fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun filterChain(http: HttpSecurity): SecurityFilterChain = http
        .csrf { it.disable() }
        .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
        .authorizeHttpRequests { it.requestMatchers("/api/auth/**").permitAll().anyRequest().authenticated() }
        .exceptionHandling { it.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)) }
        .addFilterBefore(JwtFilter(jwt), UsernamePasswordAuthenticationFilter::class.java)
        .build()
}
