package com.tutor.tutor_backend.config;

import com.tutor.tutor_backend.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CorsConfigurationSource corsConfigurationSource;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 1. Enable CORS with our config
                .cors(cors -> cors.configurationSource(corsConfigurationSource))

                // 2. Disable CSRF — stateless JWT-based auth
                .csrf(csrf -> csrf.disable())

                // 3. Stateless session — no server-side sessions
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // 4. Route-level authorization — defense in depth
                .authorizeHttpRequests(auth -> auth
                        // ── Public ──────────────────────────────────────────
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        // Gateway callbacks carry no session; they authenticate
                        // themselves with an HMAC signature over the raw body.
                        .requestMatchers(org.springframework.http.HttpMethod.POST,
                                "/api/v1/webhooks/**")
                        .permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/v1/tutors/**").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/v1/reviews/**").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET,
                                "/api/v1/booking/student/tutors/*/slots")
                        .permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET,
                                "/api/v1/booking/student/tutors/*/packages")
                        .permitAll()

                        // ── Admin-only ─────────────────────────────────────
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")

                        // ── Teacher/Tutor endpoints ─────────────────────────
                        .requestMatchers("/api/v1/tutor/**").hasRole("TEACHER")
                        .requestMatchers("/api/v1/booking/tutor/**").hasRole("TEACHER")

                        // ── Student endpoints ───────────────────────────────
                        .requestMatchers("/api/v1/booking/student/**").hasAnyAuthority("ROLE_STUDENT", "STUDENT")
                        .requestMatchers("/api/v1/payment/**").hasAnyAuthority("ROLE_STUDENT", "STUDENT")

                        // ── Everything else requires any authenticated user ──
                        .anyRequest().authenticated())

                // 5. Register JWT filter before Spring's default auth filter
                .addFilterBefore(jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}