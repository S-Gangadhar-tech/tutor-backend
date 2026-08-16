package com.tutor.tutor_backend.controller;

import com.tutor.tutor_backend.dto.ApiResponse;
import com.tutor.tutor_backend.dto.ChangePasswordRequest;
import com.tutor.tutor_backend.dto.NotificationPreferencesDto;
import com.tutor.tutor_backend.dto.UpdateUserSettingsRequest;
import com.tutor.tutor_backend.entity.User;
import com.tutor.tutor_backend.repository.RefreshTokenRepository;
import com.tutor.tutor_backend.repository.UserRepository;
import com.tutor.tutor_backend.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;

    @PutMapping("/settings")
    @Transactional
    public ResponseEntity<ApiResponse<String>> updateSettings(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateUserSettingsRequest request) {

        User user = currentUser(userDetails);

        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());

        userRepository.save(user);

        return ResponseEntity.ok(ApiResponse.success("Settings updated successfully"));
    }

    // ── Security ──────────────────────────────────────────────────

    @PostMapping("/change-password")
    @Transactional
    public ResponseEntity<ApiResponse<String>> changePassword(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ChangePasswordRequest request) {

        User user = currentUser(userDetails);

        // Social accounts have no local password to verify against.
        if (user.getPasswordHash() == null) {
            throw new IllegalStateException(
                    "This account signs in with " + user.getProvider()
                            + ", so it has no password to change.");
        }

        // Deliberately not BadCredentialsException: that handler rewrites every
        // message to "Invalid email or password", which is nonsense here.
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Your current password is incorrect");
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("The new password must differ from the current one");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // A password change invalidates every existing session.
        refreshTokenRepository.deleteByUser(user);

        log.info("[SECURITY] Password changed for {}", user.getEmail());
        return ResponseEntity.ok(ApiResponse.success(
                "Password updated. Please sign in again with your new password."));
    }

    @PostMapping("/logout-all")
    @Transactional
    public ResponseEntity<ApiResponse<String>> logoutAllDevices(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        User user = currentUser(userDetails);
        refreshTokenRepository.deleteByUser(user);

        log.info("[SECURITY] All sessions revoked for {}", user.getEmail());
        return ResponseEntity.ok(ApiResponse.success("Signed out of all devices"));
    }

    // ── Notification preferences ──────────────────────────────────

    @GetMapping("/notification-preferences")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<NotificationPreferencesDto>> getNotificationPreferences(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        User user = currentUser(userDetails);

        return ResponseEntity.ok(ApiResponse.success(NotificationPreferencesDto.builder()
                .notifySessions(user.isNotifySessions())
                .notifyMessages(user.isNotifyMessages())
                .notifyMarketing(user.isNotifyMarketing())
                .build(), "Notification preferences retrieved"));
    }

    @PutMapping("/notification-preferences")
    @Transactional
    public ResponseEntity<ApiResponse<NotificationPreferencesDto>> updateNotificationPreferences(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestBody NotificationPreferencesDto request) {

        User user = currentUser(userDetails);

        if (request.getNotifySessions() != null) {
            user.setNotifySessions(request.getNotifySessions());
        }
        if (request.getNotifyMessages() != null) {
            user.setNotifyMessages(request.getNotifyMessages());
        }
        if (request.getNotifyMarketing() != null) {
            user.setNotifyMarketing(request.getNotifyMarketing());
        }
        userRepository.save(user);

        return ResponseEntity.ok(ApiResponse.success(NotificationPreferencesDto.builder()
                .notifySessions(user.isNotifySessions())
                .notifyMessages(user.isNotifyMessages())
                .notifyMarketing(user.isNotifyMarketing())
                .build(), "Notification preferences updated"));
    }

    private User currentUser(CustomUserDetails userDetails) {
        if (userDetails == null) {
            throw new BadCredentialsException("Authentication required");
        }
        return userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new BadCredentialsException("User not found"));
    }
}
