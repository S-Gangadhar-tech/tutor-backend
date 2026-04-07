package com.tutor.tutor_backend.service;

import com.tutor.tutor_backend.config.BrevoProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final BrevoProperties brevoProperties;
    private final RestTemplate restTemplate = new RestTemplate();

    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";

    /**
     * Send a 6-digit OTP verification email.
     */
    public void sendOtpEmail(String toEmail, String otp) {
        String subject = "Your Verification Code - Tutor Platform";
        String htmlContent = """
                <div style="font-family: 'Segoe UI', Arial, sans-serif; max-width: 480px; margin: 0 auto; padding: 32px;">
                  <h2 style="color: #1a1a2e; margin-bottom: 8px;">Email Verification</h2>
                  <p style="color: #555; font-size: 15px;">Use the code below to verify your email address. This code expires in <strong>5 minutes</strong>.</p>
                  <div style="background: #f0f4ff; border-radius: 12px; padding: 24px; text-align: center; margin: 24px 0;">
                    <span style="font-size: 36px; font-weight: 700; letter-spacing: 8px; color: #1a1a2e;">%s</span>
                  </div>
                  <p style="color: #888; font-size: 13px;">If you didn't request this, you can safely ignore this email.</p>
                </div>
                """.formatted(otp);

        sendEmail(toEmail, subject, htmlContent);
    }

    /**
     * Send a password reset email with a clickable link.
     */
    public void sendPasswordResetEmail(String toEmail, String resetLink) {
        String subject = "Reset Your Password - Tutor Platform";
        String htmlContent = """
                <div style="font-family: 'Segoe UI', Arial, sans-serif; max-width: 480px; margin: 0 auto; padding: 32px;">
                  <h2 style="color: #1a1a2e; margin-bottom: 8px;">Password Reset</h2>
                  <p style="color: #555; font-size: 15px;">Click the button below to reset your password. This link expires in <strong>15 minutes</strong>.</p>
                  <div style="text-align: center; margin: 32px 0;">
                    <a href="%s" style="background: #4f46e5; color: white; padding: 14px 32px; border-radius: 8px; text-decoration: none; font-weight: 600; font-size: 15px;">Reset Password</a>
                  </div>
                  <p style="color: #888; font-size: 13px;">If you didn't request a password reset, you can safely ignore this email.</p>
                </div>
                """.formatted(resetLink);

        sendEmail(toEmail, subject, htmlContent);
    }

    private void sendEmail(String toEmail, String subject, String htmlContent) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("api-key", brevoProperties.getApiKey());

            Map<String, Object> body = Map.of(
                    "sender", Map.of(
                            "name", brevoProperties.getSenderName(),
                            "email", brevoProperties.getSenderEmail()
                    ),
                    "to", List.of(Map.of("email", toEmail)),
                    "subject", subject,
                    "htmlContent", htmlContent
            );

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            restTemplate.postForEntity(BREVO_API_URL, request, String.class);

            log.info("Email sent successfully to {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", toEmail, e.getMessage());
            // Don't throw — email failure shouldn't block the auth flow
            // In production, consider a retry queue
        }
    }
}
