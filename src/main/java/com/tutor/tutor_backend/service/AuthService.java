package com.tutor.tutor_backend.service;

import com.tutor.tutor_backend.config.JwtProperties;
import com.tutor.tutor_backend.dto.*;
import com.tutor.tutor_backend.entity.*;
import com.tutor.tutor_backend.exception.*;
import com.tutor.tutor_backend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final VerificationTokenRepository verificationTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final EmailService emailService;
    private final UserActivityRepository userActivityRepository;

    @Value("${app.frontend.base-url:http://localhost:3000}")
    private String frontendBaseUrl;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    // ===================== REGISTER =====================

    @Transactional
    public ApiResponse<MessageResponse> register(RegisterRequest request) {
        // 1. Check if email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException("An account with this email already exists");
        }

        // 2. Create user (unverified)
        User user = User.builder()
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role(Role.valueOf(request.getRole().toUpperCase()))
                .provider("LOCAL")
                .isEmailVerified(false)
                .build();

        userRepository.save(user);

        // 3. Generate OTP and save
        String otp = generateOtp();
        saveVerificationToken(user, otp, TokenType.EMAIL_VERIFICATION, 5); // 5 minutes

        // 4. Send OTP email
        emailService.sendOtpEmail(user.getEmail(), otp);

        log.info("User registered: {}", user.getEmail());
        return ApiResponse.success(
                new MessageResponse("Registration successful. Please check your email for the verification code."),
                "Registration successful");
    }

    // ===================== VERIFY EMAIL =====================

    @Transactional
    public ApiResponse<AuthResponse> verifyEmail(VerifyEmailRequest request) {
        // 1. Find user
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadCredentialsException("User not found"));

        // 2. Find and validate OTP
        VerificationToken verificationToken = verificationTokenRepository
                .findByTokenAndType(request.getOtp(), TokenType.EMAIL_VERIFICATION)
                .orElseThrow(() -> new InvalidTokenException("Invalid verification code"));

        if (verificationToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new InvalidTokenException("Verification code has expired. Please request a new one.");
        }

        if (!verificationToken.getUser().getId().equals(user.getId())) {
            throw new InvalidTokenException("Invalid verification code");
        }

        // 3. Mark email as verified
        user.setEmailVerified(true);
        userRepository.save(user);

        // 4. Clean up used token
        verificationTokenRepository.deleteByUserAndType(user, TokenType.EMAIL_VERIFICATION);

        // 5. Generate tokens and return
        return ApiResponse.success(generateAuthResponse(user), "Email verified successfully");
    }

    // ===================== LOGIN =====================

    public ApiResponse<AuthResponse> login(LoginRequest request) {
        // 1. Find user
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        log.info("[LOGIN TRACE] Attempt for: {}, Role: {}, Verified: {}", user.getEmail(), user.getRole(), user.isEmailVerified());

        // 2. Validate password
        if (user.getPasswordHash() == null ||
                !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        // 3. Check email verification
        if (!user.isEmailVerified()) {
            throw new EmailNotVerifiedException("Please verify your email before logging in");
        }

        // Check if user is blocked
        if (user.isBlocked()) {
            throw new BadCredentialsException("Your account has been blocked. Please contact support.");
        }

        // 4. Log activity
        userActivityRepository.save(UserActivity.builder()
                .user(user)
                .action("LOGIN")
                .details("User logged in via email")
                .build());

        // 5. Generate tokens and return
        return ApiResponse.success(generateAuthResponse(user), "Login successful");
    }

    // ===================== SOCIAL LOGIN =====================

    @Transactional
    public ApiResponse<AuthResponse> socialLogin(SocialLoginRequest request) {
        // 1. Find or create user
        User user = userRepository.findByEmail(request.getEmail())
                .orElseGet(() -> {
                    User newUser = User.builder()
                            .email(request.getEmail())
                            .firstName(request.getFirstName())
                            .lastName(request.getLastName())
                            .role(Role.UNDEFINED)
                            .provider(request.getProvider().toUpperCase())
                            .isEmailVerified(true) // OAuth emails are pre-verified
                            .build();
                    return userRepository.save(newUser);
                });

        // Check if user is blocked
        if (user.isBlocked()) {
            throw new BadCredentialsException("Your account has been blocked. Please contact support.");
        }

        // 2. Log activity
        userActivityRepository.save(UserActivity.builder()
                .user(user)
                .action("SOCIAL_LOGIN")
                .details("User logged in via " + request.getProvider())
                .build());

        // 3. Generate tokens and return
        return ApiResponse.success(generateAuthResponse(user), "Social login successful");
    }

    // ===================== REFRESH TOKEN =====================

    @Transactional
    public ApiResponse<AuthResponse> refreshToken(RefreshTokenRequest request) {
        // 1. Find refresh token in DB
        RefreshToken storedToken = refreshTokenRepository
                .findByToken(request.getRefreshToken())
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token"));

        // 2. Check expiration
        if (storedToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            refreshTokenRepository.delete(storedToken);
            throw new InvalidTokenException("Refresh token has expired. Please log in again.");
        }

        // 3. Rotate: delete old token
        refreshTokenRepository.delete(storedToken);

        // 4. Generate new tokens
        User user = storedToken.getUser();
        if (user.isBlocked()) {
            refreshTokenRepository.delete(storedToken);
            throw new InvalidTokenException("Your account has been blocked. Please contact support.");
        }
        return ApiResponse.success(generateAuthResponse(user), "Token refreshed successfully");
    }

    // ===================== FORGOT PASSWORD =====================

    @Transactional
    public ApiResponse<MessageResponse> forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmail(request.getEmail()).orElse(null);

        // Always return success to prevent email enumeration
        if (user == null) {
            return ApiResponse.success(
                    new MessageResponse("If an account exists with this email, a reset link has been sent."),
                    "Request processed");
        }

        // Generate reset token (UUID)
        String resetToken = UUID.randomUUID().toString();
        saveVerificationToken(user, resetToken, TokenType.PASSWORD_RESET, 15); // 15 minutes

        // Send reset email
        String resetLink = frontendBaseUrl + "/reset-password?token=" + resetToken;
        emailService.sendPasswordResetEmail(user.getEmail(), resetLink);

        log.info("Password reset requested for: {}", user.getEmail());
        return ApiResponse.success(
                new MessageResponse("If an account exists with this email, a reset link has been sent."),
                "Request processed");
    }

    // ===================== RESET PASSWORD =====================

    @Transactional
    public ApiResponse<MessageResponse> resetPassword(ResetPasswordRequest request) {
        // 1. Find and validate reset token
        VerificationToken verificationToken = verificationTokenRepository
                .findByTokenAndType(request.getToken(), TokenType.PASSWORD_RESET)
                .orElseThrow(() -> new InvalidTokenException("Invalid or expired reset link"));

        if (verificationToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new InvalidTokenException("Reset link has expired. Please request a new one.");
        }

        // 2. Update password
        User user = verificationToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // 3. Revoke all refresh tokens (force logout everywhere)
        refreshTokenRepository.deleteByUser(user);

        // 4. Clean up reset token
        verificationTokenRepository.deleteByUserAndType(user, TokenType.PASSWORD_RESET);

        log.info("Password reset completed for: {}", user.getEmail());
        return ApiResponse.success(
                new MessageResponse("Password has been reset successfully. Please log in with your new password."),
                "Password reset successful");
    }

    // ===================== LOGOUT =====================

    @Transactional
    public ApiResponse<MessageResponse> logout(String refreshToken) {
        refreshTokenRepository.deleteByToken(refreshToken);
        return ApiResponse.success(new MessageResponse("Logged out successfully"), "Logout successful");
    }

    // ===================== RESEND OTP =====================

    @Transactional
    public ApiResponse<MessageResponse> resendOtp(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("User not found"));

        if (user.isEmailVerified()) {
            return ApiResponse.success(new MessageResponse("Email is already verified"), "Already verified");
        }

        // Delete old OTPs
        verificationTokenRepository.deleteByUserAndType(user, TokenType.EMAIL_VERIFICATION);

        // Generate and send new OTP
        String otp = generateOtp();
        saveVerificationToken(user, otp, TokenType.EMAIL_VERIFICATION, 5);
        emailService.sendOtpEmail(user.getEmail(), otp);

        return ApiResponse.success(new MessageResponse("A new verification code has been sent to your email."),
                "OTP resent");
    }

    @Transactional(readOnly = true)
    public ApiResponse<UserDto> getCurrentUser() {
        String email = com.tutor.tutor_backend.util.SecurityUtils.getCurrentUserEmail();
        if (email == null) {
            throw new BadCredentialsException("Authentication required");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("User not found"));

        UserDto userDto = UserDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole().name())
                .provider(user.getProvider())
                .verificationStatus(
                        user.getVerificationStatus() != null ? user.getVerificationStatus().name() : "NOT_STARTED")
                .isBlocked(user.isBlocked())
                .build();

        log.info("[SESSION TRACE] User: {}, Role: {}, Status: {}", user.getEmail(), user.getRole(),
                userDto.getVerificationStatus());

        return ApiResponse.success(userDto, "User details retrieved successfully");
    }

    @Transactional
    public ApiResponse<AuthResponse> completeOnboarding(String role) {
        // 1. Get current user from SecurityContext using Utility
        String email = com.tutor.tutor_backend.util.SecurityUtils.getCurrentUserEmail();

        if (email == null) {
            throw new BadCredentialsException("Authentication required");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("User not found"));

        // 2. Update role
        user.setRole(Role.valueOf(role.toUpperCase()));
        userRepository.save(user);

        // 3. Generate new tokens (to update role in JWT)
        return ApiResponse.success(generateAuthResponse(user), "Onboarding completed successfully");
    }

    // ===================== HELPERS =====================

    private AuthResponse generateAuthResponse(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken();

        // Save refresh token to DB
        RefreshToken refreshTokenEntity = RefreshToken.builder()
                .user(user)
                .token(refreshToken)
                .expiresAt(LocalDateTime.now().plusSeconds(
                        jwtProperties.getRefreshTokenExpirationMs() / 1000))
                .build();
        refreshTokenRepository.save(refreshTokenEntity);

        UserDto userDto = UserDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole().name())
                .provider(user.getProvider())
                .verificationStatus(
                        user.getVerificationStatus() != null ? user.getVerificationStatus().name() : "NOT_STARTED")
                .isBlocked(user.isBlocked())
                .build();

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .user(userDto)
                .build();
    }

    private String generateOtp() {
        int otp = 100_000 + SECURE_RANDOM.nextInt(900_000); // 6-digit
        return String.valueOf(otp);
    }

    private void saveVerificationToken(User user, String token, TokenType type, int expiryMinutes) {
        VerificationToken verificationToken = VerificationToken.builder()
                .user(user)
                .token(token)
                .type(type)
                .expiresAt(LocalDateTime.now().plusMinutes(expiryMinutes))
                .build();
        verificationTokenRepository.save(verificationToken);
    }
}
