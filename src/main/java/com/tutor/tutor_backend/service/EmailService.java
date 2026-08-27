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
        """
        .formatted(otp);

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
        """
        .formatted(resetLink);

    sendEmail(toEmail, subject, htmlContent);
  }

  /**
   * Send an email notifying the tutor that verification slots are available.
   */
  public void sendSlotAllocationEmail(String toEmail, String frontendUrl) {
    String subject = "Action Required: Choose Your Verification Slot - Tutor Platform";
    String htmlContent = """
        <div style="font-family: 'Segoe UI', Arial, sans-serif; max-width: 480px; margin: 0 auto; padding: 32px;">
          <h2 style="color: #1a1a2e; margin-bottom: 8px;">Verification Call Scheduling</h2>
          <p style="color: #555; font-size: 15px;">Our admin team has allocated time slots for your verification call. Please log in to choose a slot that works for you.</p>
          <div style="text-align: center; margin: 32px 0;">
            <a href="%s/login" style="background: #4f46e5; color: white; padding: 14px 32px; border-radius: 8px; text-decoration: none; font-weight: 600; font-size: 15px;">View Slots & Book</a>
          </div>
          <p style="color: #888; font-size: 13px;">During this call, we will verify your identity and documents. Please have them ready.</p>
        </div>
        """
        .formatted(frontendUrl);

    sendEmail(toEmail, subject, htmlContent);
  }

  /**
   * Send an email notifying the tutor that their profile has been verified.
   */
  public void sendTutorVerifiedEmail(String toEmail, String frontendUrl, String tutorName) {
    String subject = "Congratulations! You are verified - Tutor Platform";
    String htmlContent = """
        <div style="font-family: 'Segoe UI', Arial, sans-serif; max-width: 480px; margin: 0 auto; padding: 32px;">
          <h2 style="color: #1a1a2e; margin-bottom: 8px;">Welcome to the Platform, %s!</h2>
          <p style="color: #555; font-size: 15px;">Your documents and identity have been successfully verified. Your tutor profile is now fully active.</p>
          <div style="text-align: center; margin: 32px 0;">
            <a href="%s/login" style="background: #10b981; color: white; padding: 14px 32px; border-radius: 8px; text-decoration: none; font-weight: 600; font-size: 15px;">Go to Dashboard</a>
          </div>
          <p style="color: #888; font-size: 13px;">You can now start accepting students, setting your schedule, and tracking your earnings.</p>
        </div>
        """
        .formatted(tutorName, frontendUrl);

    sendEmail(toEmail, subject, htmlContent);
  }

  /**
   * Send an email to the tutor confirming their booked verification call.
   */
  public void sendBookingConfirmationEmail(String toEmail, String startTime, String meetingLink,
      String meetingPassword) {
    String subject = "Confirmed: Your Verification Call Details - Tutor Platform";

    String passwordSection = (meetingPassword != null && !meetingPassword.isBlank())
        ? "<p style='color: #555; font-size: 15px;'><strong>Meeting Password:</strong> <code style='background: #f1f1f1; padding: 2px 6px; border-radius: 4px;'>"
            + meetingPassword + "</code></p>"
        : "";

    String htmlContent = """
        <div style="font-family: 'Segoe UI', Arial, sans-serif; max-width: 480px; margin: 0 auto; padding: 32px;">
          <h2 style="color: #1a1a2e; margin-bottom: 8px;">Call Details Confirmed</h2>
          <p style="color: #555; font-size: 15px;">Your verification call has been scheduled for:</p>
          <div style="background: #f8fafc; border-left: 4px solid #4f46e5; padding: 16px; margin: 24px 0;">
            <p style="margin: 0; color: #1e293b; font-weight: 600; font-size: 16px;">%s</p>
          </div>
          <p style="color: #555; font-size: 15px;"><strong>Meeting Link:</strong> <a href="%s" style="color: #4f46e5;">Open Google Meet</a></p>
          %s
          <p style="color: #888; font-size: 13px; margin-top: 32px;">Please ensure you have a stable internet connection and your identification documents ready for the camera.</p>
        </div>
        """
        .formatted(startTime, meetingLink, passwordSection);

    sendEmail(toEmail, subject, htmlContent);
  }

  public void sendVerifyNowEmailToAdmins(String tutorEmail, String tutorName, String phoneNumber, String governmentIdUrl) {
    String subject = "New Tutor Verification Request - " + tutorName;
    String htmlContent = """
        <div style="font-family: 'Segoe UI', Arial, sans-serif; max-width: 480px; margin: 0 auto; padding: 32px;">
          <h2 style="color: #1a1a2e; margin-bottom: 8px;">New Verification Request</h2>
          <p style="color: #555; font-size: 15px;">A tutor has requested immediate verification.</p>
          <ul style="color: #555; font-size: 15px;">
             <li><strong>Name:</strong> %s</li>
             <li><strong>Email:</strong> %s</li>
             <li><strong>Phone:</strong> %s</li>
          </ul>
          <p style="color: #555; font-size: 15px;"><strong>Government ID:</strong> <a href="%s" style="color: #4f46e5;">View Document</a></p>
          <p style="color: #888; font-size: 13px;">Please verify this tutor offline and approve them in the admin panel.</p>
        </div>
        """
        .formatted(tutorName, tutorEmail, phoneNumber != null ? phoneNumber : "N/A", governmentIdUrl);

    sendEmail("vr4507@gmail.com", subject, htmlContent);
    sendEmail("sgangadhar.tech@gmail.com", subject, htmlContent);
  }

  private void sendEmail(String toEmail, String subject, String htmlContent) {
    try {
      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.set("api-key", brevoProperties.getApiKey());

      Map<String, Object> body = Map.of(
          "sender", Map.of(
              "name", brevoProperties.getSenderName(),
              "email", brevoProperties.getSenderEmail()),
          "to", List.of(Map.of("email", toEmail)),
          "subject", subject,
          "htmlContent", htmlContent);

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
