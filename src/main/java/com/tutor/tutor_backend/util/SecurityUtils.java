package com.tutor.tutor_backend.util;

import com.tutor.tutor_backend.entity.User;
import com.tutor.tutor_backend.entity.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Security Utilities
 * Helper methods for extracting authentication details from the SecurityContext.
 */
public class SecurityUtils {

    /**
     * Get the email of the currently authenticated user.
     * @return Email as string or null if not authenticated.
     */
    public static String getCurrentUserEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || 
            authentication.getPrincipal().equals("anonymousUser")) {
            return null;
        }
        return authentication.getName();
    }

    /**
     * Check if the current user has a specific role.
     * @param role Target role.
     * @return boolean.
     */
    public static boolean hasRole(Role role) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return false;
        
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role.name()));
    }
}
