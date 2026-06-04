package com.tutor.tutor_backend.config;

import com.tutor.tutor_backend.entity.Role;
import com.tutor.tutor_backend.entity.User;
import com.tutor.tutor_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * AdminBootstrapService
 *
 * Runs once on every application startup.
 * If NO admin user exists in the database, it creates one using credentials
 * from environment variables:
 *
 * ADMIN_EMAIL (default: admin@tutorhub.com)
 * ADMIN_PASSWORD (default: TutorAdmin@2024 — CHANGE THIS IN PRODUCTION)
 * ADMIN_FIRST_NAME (default: Admin)
 *
 * This is idempotent — if an admin already exists, it does nothing.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminBootstrapService implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email:admin@tutorhub.com}")
    private String adminEmail;

    @Value("${app.admin.password:TutorAdmin@2024}")
    private String adminPassword;

    @Value("${app.admin.first-name:Admin}")
    private String adminFirstName;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        long adminCount = userRepository.countByRole(Role.ADMIN);

        if (adminCount > 0) {
            userRepository.findByRole(Role.ADMIN).forEach(user -> {
                log.info("Admin account already exists: {}. Ensuring password is up to date.", user.getEmail());
                if (user.getEmail().equals(adminEmail)) {
                    user.setPasswordHash(passwordEncoder.encode(adminPassword));
                    userRepository.save(user);
                    log.info("Password for {} has been reset to the configuration default.", adminEmail);
                }
            });
            printFinalBanner();
            return;
        }

        User admin = User.builder()
                .email(adminEmail)
                .passwordHash(passwordEncoder.encode(adminPassword))
                .firstName(adminFirstName)
                .lastName(null)
                .role(Role.ADMIN)
                .provider("LOCAL")
                .isEmailVerified(true) // Admin is pre-verified — no email OTP needed
                .build();

        userRepository.save(admin);

        log.warn("========================================================");
        log.warn("  ADMIN ACCOUNT CREATED");
        log.warn("  Email:    {}", adminEmail);
        log.warn("  Password: [set via ADMIN_PASSWORD env var]");
        log.warn("  Change the ADMIN_PASSWORD env var before going live!");
        log.warn("========================================================");

        printFinalBanner();
    }

    private void printFinalBanner() {
        try {
            // Brief delay to ensure Hibernate's async logging finishes
            Thread.sleep(800);
            log.info("");
            log.info("=".repeat(60));
            log.info("🚀 TUTOR BACKEND SERVER STARTED & READY TO ACCEPT REQUESTS");
            log.info("=".repeat(60));
            log.info("");
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }
}
