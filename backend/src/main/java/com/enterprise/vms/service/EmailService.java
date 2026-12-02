package com.enterprise.vms.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);
    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";
    private static final String RESEND_API_URL = "https://api.resend.com/emails";

    private final JavaMailSender mailSender;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Value("${app.mail.from:${spring.mail.username:noreply@enterprise.com}}")
    private String fromAddress;

    @Value("${app.mail.brevo-api-key:}")
    private String brevoApiKey;

    @Value("${app.mail.resend-api-key:}")
    private String resendApiKey;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider, ObjectMapper objectMapper) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.objectMapper = objectMapper;
    }

    public boolean sendOtpEmail(String recipientEmail, String otpCode) {
        return sendVerificationEmail(
                recipientEmail,
                otpCode,
                "Enterprise VMS - Your Email Verification OTP: " + otpCode,
                buildOtpEmailHtml(recipientEmail, otpCode, "Visitor Verification", "verify your visitor check-in email address")
        );
    }

    public boolean sendAdminLoginOtpEmail(String recipientEmail, String otpCode) {
        return sendVerificationEmail(
                recipientEmail,
                otpCode,
                "Enterprise VMS - Admin Login OTP: " + otpCode,
                buildOtpEmailHtml(recipientEmail, otpCode, "Administrator Sign-In", "authenticate your Admin Reception session")
        );
    }

    private boolean sendVerificationEmail(String recipientEmail, String otpCode, String subject, String htmlContent) {
        // 1. Prefer HTTPS API (Port 443) when configured — works on Render free tier where SMTP 587/465 is blocked
        if (brevoApiKey != null && !brevoApiKey.isBlank()) {
            if (sendViaBrevoApi(recipientEmail, subject, htmlContent)) {
                return true;
            }
        }

        if (resendApiKey != null && !resendApiKey.isBlank()) {
            if (sendViaResendApi(recipientEmail, subject, htmlContent)) {
                return true;
            }
        }

        // 2. Fallback to standard SMTP (localhost or paid cloud instances)
        if (mailSender != null) {
            try {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                helper.setTo(recipientEmail);
                helper.setSubject(subject);
                helper.setText(htmlContent, true);
                helper.setFrom(fromAddress, "Enterprise Visitor Management");

                mailSender.send(message);
                logger.info("OTP email successfully dispatched via SMTP to: {}", recipientEmail);
                return true;
            } catch (Exception e) {
                logger.warn("Could not dispatch email via SMTP (will continue with in-memory OTP verification): {}", e.getMessage());
            }
        } else {
            logger.warn("JavaMailSender is not initialized and no HTTP email API key is configured.");
        }

        // Dev / fallback console output when neither HTTPS email API nor SMTP succeeded
        logger.info("=================================================================");
        logger.info("  EMAIL VERIFICATION OTP FOR: {}", recipientEmail);
        logger.info("  OTP CODE: >>> {} <<<", otpCode);
        logger.info("=================================================================");
        return true;
    }

    private boolean sendViaBrevoApi(String recipientEmail, String subject, String htmlContent) {
        try {
            Map<String, Object> payload = Map.of(
                    "sender", Map.of("name", "Enterprise Visitor Management", "email", fromAddress),
                    "to", List.of(Map.of("email", recipientEmail)),
                    "subject", subject,
                    "htmlContent", htmlContent
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BREVO_API_URL))
                    .timeout(Duration.ofSeconds(15))
                    .header("accept", "application/json")
                    .header("content-type", "application/json")
                    .header("api-key", brevoApiKey.trim())
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                logger.info("OTP email dispatched via Brevo HTTPS API to: {}", recipientEmail);
                return true;
            }
            logger.warn("Brevo HTTP API returned status {}: {}", response.statusCode(), response.body());
            return false;
        } catch (Exception e) {
            logger.warn("Brevo HTTP API email dispatch failed: {}", e.getMessage());
            return false;
        }
    }

    private boolean sendViaResendApi(String recipientEmail, String subject, String htmlContent) {
        try {
            Map<String, Object> payload = Map.of(
                    "from", "Enterprise Visitor Management <" + fromAddress + ">",
                    "to", List.of(recipientEmail),
                    "subject", subject,
                    "html", htmlContent
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(RESEND_API_URL))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + resendApiKey.trim())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                logger.info("OTP email dispatched via Resend HTTPS API to: {}", recipientEmail);
                return true;
            }
            logger.warn("Resend HTTP API returned status {}: {}", response.statusCode(), response.body());
            return false;
        } catch (Exception e) {
            logger.warn("Resend HTTP API email dispatch failed: {}", e.getMessage());
            return false;
        }
    }

    private String buildOtpEmailHtml(String recipientEmail, String otpCode, String title, String purposeText) {
        return "<!DOCTYPE html>" +
                "<html><head><style>" +
                "body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #F7F7F2; margin: 0; padding: 20px; color: #2B3324; }" +
                ".container { max-width: 520px; margin: 0 auto; background: #FFFFFF; border-radius: 16px; border: 1px solid #E2E8D8; overflow: hidden; box-shadow: 0 4px 15px rgba(58, 75, 49, 0.08); }" +
                ".header { background: #3A4B31; color: #F7F7F2; padding: 28px; text-align: center; }" +
                ".header h2 { margin: 0; font-size: 22px; letter-spacing: 0.5px; }" +
                ".content { padding: 32px 28px; }" +
                ".otp-box { background: #F3F4ED; border: 2px dashed #607255; border-radius: 12px; padding: 18px; text-align: center; margin: 24px 0; }" +
                ".otp-code { font-size: 32px; font-weight: 700; letter-spacing: 6px; color: #3A4B31; margin: 0; }" +
                ".footer { background: #F7F7F2; padding: 16px; text-align: center; font-size: 12px; color: #73806B; border-top: 1px solid #E2E8D8; }" +
                "</style></head>" +
                "<body>" +
                "<div class='container'>" +
                "<div class='header'><h2>Enterprise Visitor Portal &bull; " + title + "</h2></div>" +
                "<div class='content'>" +
                "<p>Hello,</p>" +
                "<p>Use the following One-Time Password (OTP) to " + purposeText + " for <strong>" + recipientEmail + "</strong>:</p>" +
                "<div class='otp-box'><div class='otp-code'>" + otpCode + "</div></div>" +
                "<p>This OTP is valid for <strong>10 minutes</strong>. Do not share this OTP with anyone.</p>" +
                "</div>" +
                "<div class='footer'>Enterprise Visitor Management System &bull; Secure Reception Services</div>" +
                "</div></body></html>";
    }
}
