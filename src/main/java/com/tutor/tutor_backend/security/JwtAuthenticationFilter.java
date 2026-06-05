package com.tutor.tutor_backend.security;

import lombok.extern.slf4j.Slf4j;

import com.tutor.tutor_backend.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final com.tutor.tutor_backend.repository.UserRepository userRepository;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        // Skip auth endpoints except those that require an active user session
        String path = request.getRequestURI();
        if (path.startsWith("/api/v1/auth/") 
                && !path.endsWith("/onboarding") 
                && !path.endsWith("/logout") 
                && !path.endsWith("/me")) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            if (path.contains("/book")) {
                log.error("\u001B[31m[BOOKING ERROR] CRITICAL: No Bearer token found for path: {}\u001B[0m", path);
            }
            filterChain.doFilter(request, response);
            return;
        }

        String jwt = authHeader.substring(7);

        try {
            Claims claims = jwtService.validateToken(jwt);
            String email = claims.get("email", String.class);
            String role = claims.get("role", String.class);
            java.util.UUID id = java.util.UUID.fromString(claims.getSubject());

            // Check if the user is blocked in the database
            boolean isBlocked = userRepository.findById(id)
                    .map(com.tutor.tutor_backend.entity.User::isBlocked)
                    .orElse(true); // Treat deleted/non-existent user as blocked

            if (isBlocked) {
                log.warn("[AUTH TRACE] Blocked user attempt: {}", email);
                SecurityContextHolder.clearContext();
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json");
                com.tutor.tutor_backend.dto.ApiResponse<Void> apiResponse = com.tutor.tutor_backend.dto.ApiResponse.error("Your account has been blocked.");
                response.getWriter().write(objectMapper.writeValueAsString(apiResponse));
                return;
            }

            log.info("[AUTH TRACE] Request Path: {}, User: {}, Extracted Role: {}", path, email, role);

            var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
            CustomUserDetails principal = new CustomUserDetails(id, email, authorities);

            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    authorities);

            log.info("[AUTH TRACE] Setting Authentication in SecurityContext for: {} with Roles: {}",
                    email, authorities.stream().map(org.springframework.security.core.GrantedAuthority::getAuthority)
                            .toList());
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (JwtException e) {
            // Invalid token — do NOT set authentication; let Spring Security handle 401
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
