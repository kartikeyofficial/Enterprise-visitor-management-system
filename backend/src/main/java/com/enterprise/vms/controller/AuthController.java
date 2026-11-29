package com.enterprise.vms.controller;

import com.enterprise.vms.dto.*;
import com.enterprise.vms.model.User;
import com.enterprise.vms.repository.UserRepository;
import com.enterprise.vms.service.AuthService;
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
    private final UserRepository userRepository;

    public AuthController(AuthService authService, UserRepository userRepository) {
        this.authService = authService;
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
    public ResponseEntity<ApiResponse<Map<String, Object>>> completeProfile(@Valid @RequestBody CompleteProfileRequest req) {
        Map<String, Object> result = authService.saveVisitorProfile(req);
        return ResponseEntity.ok(ApiResponse.ok("Visitor details saved. Proceed to Government ID verification.", result));
    }

    @PostMapping("/verify-govt-id")
    public ResponseEntity<ApiResponse<VisitorPassDto>> verifyGovtId(@Valid @RequestBody VerifyGovtIdRequest req) {
        VisitorPassDto pass = authService.verifyGovernmentIdAndCreatePass(req);
        return ResponseEntity.ok(ApiResponse.ok("Government ID verified and Digital Visitor Badge generated", pass));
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
