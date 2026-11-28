package com.enterprise.vms;

import com.enterprise.vms.dto.AuthResponse;
import com.enterprise.vms.model.OtpToken;
import com.enterprise.vms.model.Role;
import com.enterprise.vms.repository.OtpTokenRepository;
import com.enterprise.vms.service.AuthService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

@SpringBootTest
public class AdminOtpLoginTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private OtpTokenRepository otpTokenRepository;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Test
    public void testAdminOtpLoginWithoutPassword() {
        String cleanEmail = adminEmail.trim().toLowerCase();

        // 1. Dispatch Admin OTP (must not return OTP in response body)
        Map<String, Object> sendResult = authService.sendAdminLoginOtp(cleanEmail);
        Assertions.assertEquals(cleanEmail, sendResult.get("email"));
        Assertions.assertFalse(sendResult.containsKey("devOtpPreview"));

        // 2. Non-admin visitor email must be rejected for admin OTP login
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> authService.sendAdminLoginOtp("nonexistent.visitor@example.com"));

        // 3. Retrieve latest OTP token stored in DB and verify login without password
        OtpToken latestToken = otpTokenRepository.findTopByEmailAndIsUsedFalseOrderByCreatedAtDesc(cleanEmail)
                .orElseThrow();
        AuthResponse authResponse = authService.verifyAdminLoginOtp(cleanEmail, latestToken.getOtpCode());

        Assertions.assertNotNull(authResponse.getToken());
        Assertions.assertEquals(Role.ROLE_ADMIN, authResponse.getRole());
        Assertions.assertEquals(cleanEmail, authResponse.getEmail());

        // 4. Reusing the same OTP must fail
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> authService.verifyAdminLoginOtp(cleanEmail, latestToken.getOtpCode()));
    }
}
