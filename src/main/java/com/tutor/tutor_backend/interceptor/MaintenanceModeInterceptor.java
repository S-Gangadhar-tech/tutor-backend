package com.tutor.tutor_backend.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tutor.tutor_backend.dto.ApiResponse;
import com.tutor.tutor_backend.service.AdminSettingsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Enforces the MAINTENANCE_MODE platform setting.
 *
 * <p>When enabled, every API call is rejected with 503 except:
 * <ul>
 *   <li>CORS preflight, which must always succeed or the browser hides the real error</li>
 *   <li>{@code /api/v1/auth/**} and {@code /api/v1/admin/**} (excluded at registration),
 *       so an administrator can still sign in and switch maintenance back off</li>
 *   <li>anyone already authenticated as ROLE_ADMIN</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MaintenanceModeInterceptor implements HandlerInterceptor {

    private final AdminSettingsService adminSettingsService;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        if (!adminSettingsService.isMaintenanceMode() || isAdmin()) {
            return true;
        }

        log.debug("[MAINTENANCE] Blocked {} {}", request.getMethod(), request.getRequestURI());

        response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), ApiResponse.error(
                "The platform is temporarily down for maintenance. Please try again shortly."));
        return false;
    }

    private boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null
                && auth.isAuthenticated()
                && auth.getAuthorities().stream()
                        .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
