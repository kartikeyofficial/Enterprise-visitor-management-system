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
        if (!userRepository.existsByEmail(testEmail)) {
            User user = new User();
            user.setEmail(testEmail);
            user.setFirstName("Raj");
            user.setLastName("Kumar");
            user.setPhone("+91 9876543210");
            user.setRole(Role.ROLE_VISITOR);
            user.setEmailVerified(true);
            userRepository.save(user);
        }
    }

    @Test
    public void testTwoPhaseDigiLockerFlow() {
        // Phase 1: Initiate with 12-digit Aadhaar
        Map<String, Object> initResult = digiLockerService.initiateVerification(testEmail, "543298761234");
        Assertions.assertEquals("ENTER_PIN", initResult.get("status"));
        Assertions.assertFalse(initResult.containsKey("demoOtp"), "demoOtp must NOT be exposed");
        Assertions.assertNotNull(initResult.get("txnId"));
        Assertions.assertEquals("XXXX-XXXX-1234", initResult.get("maskedAadhaar"));
        Assertions.assertTrue(initResult.get("maskedPhone").toString().contains("3210"));

        String txnId = (String) initResult.get("txnId");

        // Phase 2: Enter DigiLocker Security PIN -> Triggers OTP to Aadhaar-registered mobile
        Map<String, Object> pinResult = digiLockerService.verifyPinAndSendAadhaarOtp(testEmail, txnId, "123456");
        Assertions.assertEquals("OTP_SENT", pinResult.get("status"));
        Assertions.assertFalse(pinResult.containsKey("otp"), "OTP must not be returned in API response");
        Assertions.assertTrue(pinResult.get("message").toString().contains("dispatched"));

        // Phase 3: Final verification with OTP
        DigiLockerVerification verification = digiLockerService.verifyConsentAndAadhaar(testEmail, txnId, "123456", "246810");
        Assertions.assertNotNull(verification);
        Assertions.assertEquals("VERIFIED", verification.getStatus());
        Assertions.assertEquals("XXXX-XXXX-1234", verification.getAadhaarMasked());

        // Verify User updated
        User user = userRepository.findByEmail(testEmail).orElseThrow();
        Assertions.assertTrue(user.isAadhaarVerified());
    }
}
