package com.tutor.tutor_backend.config;

import com.tutor.tutor_backend.interceptor.MaintenanceModeInterceptor;
import com.tutor.tutor_backend.interceptor.RateLimitInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final RateLimitInterceptor rateLimitInterceptor;
    private final MaintenanceModeInterceptor maintenanceModeInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Enforce rate limiting on all auth endpoints to prevent spam
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/api/v1/auth/**");

        // Enforce the MAINTENANCE_MODE platform setting. Auth and admin routes stay
        // open so an administrator can log in and turn maintenance back off.
        registry.addInterceptor(maintenanceModeInterceptor)
                .addPathPatterns("/api/v1/**")
                // Webhooks are excluded too: payments keep settling during
                // maintenance, and a 503 would make the gateway retry a
                // notification we could simply have recorded.
                .excludePathPatterns("/api/v1/auth/**", "/api/v1/admin/**", "/api/v1/webhooks/**");
    }
}
