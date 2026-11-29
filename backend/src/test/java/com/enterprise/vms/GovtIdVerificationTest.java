package com.enterprise.vms;

import com.enterprise.vms.dto.CompleteProfileRequest;
import com.enterprise.vms.dto.VerifyGovtIdRequest;
import com.enterprise.vms.dto.VisitorPassDto;
import com.enterprise.vms.model.Role;
import com.enterprise.vms.model.User;
import com.enterprise.vms.repository.UserRepository;
import com.enterprise.vms.repository.VisitorPassRepository;
import com.enterprise.vms.service.AuthService;
import com.enterprise.vms.service.HostManagementService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class GovtIdVerificationTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VisitorPassRepository passRepository;

    @Autowired
    private HostManagementService hostManagementService;

    private final String visitorEmail = "govtid.visitor@example.com";
    private Long hostUserId;

    @BeforeEach
    public void setup() {
        User visitor = userRepository.findByEmail(visitorEmail).orElseGet(() -> {
            User u = new User();
            u.setEmail(visitorEmail);
            u.setRole(Role.ROLE_VISITOR);
            u.setEmailVerified(true);
            return u;
        });
        visitor.setEmailVerified(true);
        visitor.setGovtIdVerified(false);
        visitor.setGovtIdType(null);
        visitor.setGovtIdMasked(null);
        userRepository.save(visitor);

        User host = userRepository.findByEmail("govtid.host@enterprise.com").orElseGet(() -> {
            var req = new com.enterprise.vms.dto.HostRequest();
            req.setFirstName("Host");
            req.setLastName("Lead");
            req.setEmail("govtid.host@enterprise.com");
            req.setDepartment("Security");
            req.setDesignation("Manager");
            req.setEmployeeCode("EMP-GOVT-01");
            req.setCabinNumber("Tower B - 204");
            req.setAvailable(true);
            var created = hostManagementService.createHost(req, "test");
            return userRepository.findById(created.getUserId()).orElseThrow();
        });
        hostUserId = host.getId();
    }

    @Test
    public void testInvalidGovtIdDoesNotIssueDigitalBadge() {
        CompleteProfileRequest profileReq = new CompleteProfileRequest();
        profileReq.setEmail(visitorEmail);
        profileReq.setFirstName("Amit");
        profileReq.setLastName("Verma");
        profileReq.setPhone("+91 9876543210");
        profileReq.setCompany("Acme Corp");
        profileReq.setHostId(hostUserId);
        profileReq.setPurpose("Vendor Review");
        authService.saveVisitorProfile(profileReq);

        long passCountBefore = passRepository.count();

        // Invalid Aadhar (starts with 0, wrong length, repeated digits)
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            VerifyGovtIdRequest req = buildRequest("AADHAR", "1234 5678 9012");
            authService.verifyGovernmentIdAndCreatePass(req);
        });
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            VerifyGovtIdRequest req = buildRequest("AADHAR", "2222 2222 2222");
            authService.verifyGovernmentIdAndCreatePass(req);
        });

        // Invalid PAN (wrong structure)
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            VerifyGovtIdRequest req = buildRequest("PAN", "12345ABCDE");
            authService.verifyGovernmentIdAndCreatePass(req);
        });

        // Invalid Voter ID (wrong structure)
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            VerifyGovtIdRequest req = buildRequest("VOTER_ID", "AB12345678");
            authService.verifyGovernmentIdAndCreatePass(req);
        });

        // Confirm NO Digital Badge was created on invalid ID formats
        Assertions.assertEquals(passCountBefore, passRepository.count());
        User unchangedVisitor = userRepository.findByEmail(visitorEmail).orElseThrow();
        Assertions.assertFalse(unchangedVisitor.isGovtIdVerified());
    }

    @Test
    public void testValidAadharPanAndVoterIdFormatsIssueDigitalBadge() {
        // 1. Valid Aadhar Card
        VerifyGovtIdRequest aadharReq = buildRequest("AADHAR", "5432 9876 1234");
        VisitorPassDto pass1 = authService.verifyGovernmentIdAndCreatePass(aadharReq);
        Assertions.assertTrue(pass1.isGovtIdVerified());
        Assertions.assertEquals("AADHAR", pass1.getGovtIdType());
        Assertions.assertEquals("XXXX-XXXX-1234", pass1.getGovtIdMasked());
        Assertions.assertEquals("Manager", pass1.getHostDesignation());
        Assertions.assertEquals("Tower B - 204", pass1.getHostCabin());
        Assertions.assertNotNull(pass1.getCreatedAt());
        Assertions.assertNotNull(pass1.getQrCodeBase64());

        // 2. Valid PAN Card
        VerifyGovtIdRequest panReq = buildRequest("PAN", "abcde1234f");
        VisitorPassDto pass2 = authService.verifyGovernmentIdAndCreatePass(panReq);
        Assertions.assertTrue(pass2.isGovtIdVerified());
        Assertions.assertEquals("PAN", pass2.getGovtIdType());
        Assertions.assertEquals("AB*****34F", pass2.getGovtIdMasked());

        // 3. Valid Voter ID
        VerifyGovtIdRequest voterReq = buildRequest("VOTER_ID", "xyz1234567");
        VisitorPassDto pass3 = authService.verifyGovernmentIdAndCreatePass(voterReq);
        Assertions.assertTrue(pass3.isGovtIdVerified());
        Assertions.assertEquals("VOTER_ID", pass3.getGovtIdType());
        Assertions.assertEquals("XYZ****567", pass3.getGovtIdMasked());
    }

    private VerifyGovtIdRequest buildRequest(String idType, String idNumber) {
        VerifyGovtIdRequest req = new VerifyGovtIdRequest();
        req.setEmail(visitorEmail);
        req.setIdType(idType);
        req.setIdNumber(idNumber);
        req.setHostId(hostUserId);
        req.setPurpose("Official Meeting");
        return req;
    }
}
