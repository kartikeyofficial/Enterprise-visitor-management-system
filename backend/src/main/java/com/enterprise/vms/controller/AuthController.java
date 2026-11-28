package com.enterprise.vms.controller;

import com.enterprise.vms.dto.*;
import com.enterprise.vms.model.User;
import com.enterprise.vms.repository.UserRepository;
import com.enterprise.vms.service.AuthService;
import com.enterprise.vms.service.DigiLockerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final DigiLockerService digiLockerService;
    private final UserRepository userRepository;

    public AuthController(AuthService authService,
                          DigiLockerService digiLockerService,
                          UserRepository userRepository) {
        this.authService = authService;
        this.digiLockerService = digiLockerService;
        this.userRepository = userRepository;
    }

    @PostMapping("/register-email")
    public ResponseEntity<ApiResponse<Map<String, Object>>> registerEmail(@Valid @RequestBody RegisterEmailRequest req) {
        Map<String, Object> result = authService.registerEmail(req.getEmail());
        return ResponseEntity.ok(ApiResponse.ok("Verification OTP dispatched to " + req.getEmail(), result));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyOtp(@Valid @RequestBody VerifyOtpRequest req) {
        AuthResponse response = authService.verifyOtp(req.getEmail(), req.getOtp());
        return ResponseEntity.ok(ApiResponse.ok("Email verified successfully", response));
    }

    @PostMapping("/complete-profile")
    public ResponseEntity<ApiResponse<VisitorPassDto>> completeProfile(@Valid @RequestBody CompleteProfileRequest req) {
        VisitorPassDto pass = authService.completeProfileAndCreatePass(req);
        return ResponseEntity.ok(ApiResponse.ok("Profile updated and visitor pass generated with QR code", pass));
    }

    @GetMapping("/digilocker/partner/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDigiLockerPartnerStatus() {
        return ResponseEntity.ok(ApiResponse.ok("DigiLocker Partner integration status", digiLockerService.getPartnerStatus()));
    }

    @PostMapping("/digilocker/partner/session")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createDigiLockerPartnerSession(
            @Valid @RequestBody DigiLockerPartnerSessionRequest req) {
        Map<String, Object> session = digiLockerService.createPartnerSession(
                req.getEmail(), req.getPassCode(), req.getRedirectUri());
        return ResponseEntity.ok(ApiResponse.ok("DigiLocker Partner OAuth2 KYC session initialized", session));
    }

    @PostMapping("/digilocker/partner/platform/authorize")
    public ResponseEntity<ApiResponse<Map<String, Object>>> authorizeDigiLockerSandboxPlatform(
            @RequestBody Map<String, Object> req) {
        String state = req.get("state") != null ? String.valueOf(req.get("state")) : null;
        String sessionId = req.get("sessionId") != null ? String.valueOf(req.get("sessionId")) : null;
        boolean consentGranted = Boolean.TRUE.equals(req.get("consentGranted"));
        String aadhaarLast4 = req.get("aadhaarLast4") != null ? String.valueOf(req.get("aadhaarLast4")) : null;
        String fullName = req.get("fullName") != null ? String.valueOf(req.get("fullName")) : null;

        Map<String, Object> result = digiLockerService.authorizeSandboxPlatform(
                state, sessionId, consentGranted, aadhaarLast4, fullName);
        return ResponseEntity.ok(ApiResponse.ok("DigiLocker platform authorization processed", result));
    }

    @PostMapping("/digilocker/partner/callback")
    public ResponseEntity<ApiResponse<Map<String, Object>>> handleDigiLockerPartnerCallback(
            @Valid @RequestBody DigiLockerPartnerCallbackRequest req) {
        Map<String, Object> result = digiLockerService.completePartnerCallback(
                req.getCode(), req.getState(), req.getError(), req.getErrorDescription());
        return ResponseEntity.ok(ApiResponse.ok("Aadhaar verified successfully via DigiLocker Partner KYC", result));
    }

    @PostMapping("/admin/send-otp")
    public ResponseEntity<ApiResponse<Map<String, Object>>> sendAdminOtp(@Valid @RequestBody RegisterEmailRequest req) {
        Map<String, Object> result = authService.sendAdminLoginOtp(req.getEmail());
        return ResponseEntity.ok(ApiResponse.ok("Admin login OTP dispatched to " + req.getEmail(), result));
    }

    @PostMapping("/admin/verify-otp")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyAdminOtp(@Valid @RequestBody VerifyOtpRequest req) {
        AuthResponse response = authService.verifyAdminLoginOtp(req.getEmail(), req.getOtp());
        return ResponseEntity.ok(ApiResponse.ok("Admin login successful", response));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest req) {
        AuthResponse response = authService.login(req);
        return ResponseEntity.ok(ApiResponse.ok("Login successful", response));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<User>> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return ResponseEntity.status(401).body(ApiResponse.error("Unauthorized"));
        }
        User user = userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return ResponseEntity.ok(ApiResponse.ok("User profile", user));
    }
}
