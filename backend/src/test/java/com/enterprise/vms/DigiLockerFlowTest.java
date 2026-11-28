package com.enterprise.vms;

import com.enterprise.vms.model.DigiLockerVerification;
import com.enterprise.vms.model.Role;
import com.enterprise.vms.model.User;
import com.enterprise.vms.repository.UserRepository;
import com.enterprise.vms.service.DigiLockerService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.util.Map;

@SpringBootTest
public class DigiLockerFlowTest {

    @Autowired
    private DigiLockerService digiLockerService;

    @Autowired
    private UserRepository userRepository;

    private final String testEmail = "test.visitor@example.com";

    @BeforeEach
    public void setup() {
        User user = userRepository.findByEmail(testEmail).orElseGet(() -> {
            User u = new User();
            u.setEmail(testEmail);
            u.setFirstName("Raj");
            u.setLastName("Kumar");
            u.setPhone("+91 9876543210");
            u.setRole(Role.ROLE_VISITOR);
            u.setEmailVerified(true);
            return u;
        });
        user.setEmailVerified(true);
        user.setAadhaarVerified(false);
        userRepository.save(user);
    }

    @Test
    public void testPartnerOAuth2DigiLockerFlow() {
        // 1. Verify Partner configuration status
        Map<String, Object> status = digiLockerService.getPartnerStatus();
        Assertions.assertEquals("sandbox", status.get("partnerMode"));
        Assertions.assertEquals(true, status.get("apiKeyConfigured"));
        Assertions.assertFalse(status.get("maskedApiKey").toString().isBlank());

        // 2. Create DigiLocker Partner KYC OAuth2 session after visitor details
        Map<String, Object> sessionResult = digiLockerService.createPartnerSession(
                testEmail, "VMS-20261128-DEMO01", "http://localhost:4200/digilocker/callback");

        Assertions.assertNotNull(sessionResult.get("sessionId"));
        Assertions.assertNotNull(sessionResult.get("state"));
        String authUrl = sessionResult.get("authorizationUrl").toString();
        Assertions.assertTrue(authUrl.contains("/digilocker/platform"));
        Assertions.assertTrue(authUrl.contains("code_challenge="));
        Assertions.assertTrue(authUrl.contains("response_type=code"));

        String state = sessionResult.get("state").toString();
        String sessionId = sessionResult.get("sessionId").toString();

        // 3. Dedicated DigiLocker platform authorizes consent and redirects with auth code
        Map<String, Object> platformResp = digiLockerService.authorizeSandboxPlatform(
                state, sessionId, true, "8899", "Raj Kumar");
        String redirectUrl = platformResp.get("redirectUrl").toString();
        Assertions.assertTrue(redirectUrl.contains("code=DL_AUTH_"));
        Assertions.assertTrue(redirectUrl.contains("state=" + state));

        // Extract code from redirectUrl query
        String query = URI.create(redirectUrl).getQuery();
        String authCode = null;
        for (String param : query.split("&")) {
            String[] kv = param.split("=", 2);
            if ("code".equals(kv[0])) {
                authCode = kv[1];
                break;
            }
        }
        Assertions.assertNotNull(authCode);

        // 4. Complete OAuth2 callback & fetch e-KYC
        Map<String, Object> callbackResp = digiLockerService.completePartnerCallback(authCode, state, null, null);
        Assertions.assertEquals("VERIFIED", callbackResp.get("status"));

        DigiLockerVerification verification = (DigiLockerVerification) callbackResp.get("verification");
        Assertions.assertNotNull(verification);
        Assertions.assertEquals("VERIFIED", verification.getStatus());
        Assertions.assertEquals("XXXX-XXXX-8899", verification.getAadhaarMasked());

        User user = userRepository.findByEmail(testEmail).orElseThrow();
        Assertions.assertTrue(user.isAadhaarVerified());
    }
}
