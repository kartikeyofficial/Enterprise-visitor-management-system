package com.enterprise.vms.service;

import com.enterprise.vms.dto.VisitorPassDto;
import com.enterprise.vms.model.DigiLockerVerification;
import com.enterprise.vms.model.User;
import com.enterprise.vms.model.VisitorPass;
import com.enterprise.vms.repository.DigiLockerVerificationRepository;
import com.enterprise.vms.repository.UserRepository;
import com.enterprise.vms.repository.VisitorPassRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DigiLockerService {

    private static final Logger logger = LoggerFactory.getLogger(DigiLockerService.class);

    private final DigiLockerVerificationRepository verificationRepository;
    private final UserRepository userRepository;
    private final VisitorPassRepository visitorPassRepository;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;
    private final SecureRandom secureRandom = new SecureRandom();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Value("${digilocker.partner.mode:sandbox}")
    private String partnerMode;

    @Value("${digilocker.partner.api-key:}")
    private String partnerApiKey;

    @Value("${digilocker.partner.client-id:ENTERPRISE_VMS_PARTNER}")
    private String clientId;

    @Value("${digilocker.partner.client-secret:}")
    private String clientSecret;

    @Value("${digilocker.partner.authorize-url:https://digilocker.meripehchaan.gov.in/public/oauth2/1/authorize}")
    private String authorizeUrl;

    @Value("${digilocker.partner.token-url:https://digilocker.meripehchaan.gov.in/public/oauth2/1/token}")
    private String tokenUrl;

    @Value("${digilocker.partner.eaadhaar-url:https://digilocker.meripehchaan.gov.in/public/oauth2/3/xml/eaadhaar}")
    private String eaadhaarUrl;

    @Value("${digilocker.partner.redirect-uri:http://localhost:4200/digilocker/callback}")
    private String defaultRedirectUri;

    @Value("${digilocker.partner.scope:eaadhaar}")
    private String partnerScope;

    @Value("${app.frontend.url:http://localhost:4200}")
    private String frontendUrl;

    // Active OAuth2 Partner KYC sessions keyed by cryptographic state
    private final Map<String, PartnerSession> partnerSessions = new ConcurrentHashMap<>();

    @Autowired
    public DigiLockerService(DigiLockerVerificationRepository verificationRepository,
                             UserRepository userRepository,
                             VisitorPassRepository visitorPassRepository,
                             AuditLogService auditLogService,
                             @Autowired(required = false) ObjectMapper objectMapper) {
        this.verificationRepository = verificationRepository;
        this.userRepository = userRepository;
        this.visitorPassRepository = visitorPassRepository;
        this.auditLogService = auditLogService;
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper();
    }

    public static class PartnerSession {
        public final String sessionId;
        public final String state;
        public final String codeVerifier;
        public final String email;
        public final String passCode;
        public final String redirectUri;
        public final LocalDateTime createdAt;

        public String issuedSandboxCode;
        public String sandboxAadhaarLast4 = "4321";
        public String sandboxFullName;

        public PartnerSession(String sessionId,
                              String state,
                              String codeVerifier,
                              String email,
                              String passCode,
                              String redirectUri) {
            this.sessionId = sessionId;
            this.state = state;
            this.codeVerifier = codeVerifier;
            this.email = email;
            this.passCode = passCode;
            this.redirectUri = redirectUri;
            this.createdAt = LocalDateTime.now();
        }
    }

    public record EAadhaarProfile(
            String maskedAadhaar,
            String fullName,
            String dob,
            String gender,
            String address
    ) {}

    public Map<String, Object> getPartnerStatus() {
        boolean configured = partnerApiKey != null && !partnerApiKey.isBlank()
                && clientId != null && !clientId.isBlank();
        return Map.of(
                "partnerMode", normalizeMode(),
                "clientId", clientId != null ? clientId : "",
                "apiKeyConfigured", configured,
                "maskedApiKey", maskApiKey(partnerApiKey),
                "scope", partnerScope != null ? partnerScope : "eaadhaar"
        );
    }

    /**
     * Initiates a DigiLocker Partner KYC session using the configured Partner API Key and OAuth 2.0 PKCE.
     * Redirects the user to the dedicated DigiLocker platform (live MeriPehchaan or sandbox Partner Gateway)
     * rather than collecting Aadhaar/PIN/OTP in VMS.
     */
    public Map<String, Object> createPartnerSession(String email, String passCode, String redirectUriOverride) {
        validatePartnerConfiguration();

        String cleanEmail = email.trim().toLowerCase();
        User user = userRepository.findByEmail(cleanEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + cleanEmail));

        if (!user.isEmailVerified()) {
            throw new IllegalStateException("Email verification must be completed before DigiLocker KYC.");
        }

        String resolvedRedirectUri = resolveSafeRedirectUri(redirectUriOverride);
        String sessionId = "DL-PKYC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String state = generateUrlSafeToken(24);
        String codeVerifier = generateUrlSafeToken(32);
        String codeChallenge = generatePkceChallenge(codeVerifier);

        PartnerSession session = new PartnerSession(
                sessionId,
                state,
                codeVerifier,
                cleanEmail,
                passCode != null && !passCode.isBlank() ? passCode.trim() : null,
                resolvedRedirectUri
        );
        partnerSessions.put(state, session);

        String mode = normalizeMode();
        String authUrl = buildAuthorizationUrl(mode, state, codeChallenge, resolvedRedirectUri, sessionId);

        logger.info("Created DigiLocker Partner KYC session {} in {} mode for {} (Partner Client ID: {}, API Key: {})",
                sessionId, mode, cleanEmail, clientId, maskApiKey(partnerApiKey));

        auditLogService.log("DIGILOCKER_PARTNER_SESSION_CREATED", cleanEmail,
                "Created DigiLocker Partner KYC OAuth2 session " + sessionId + " (" + mode + " mode)", null);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("sessionId", sessionId);
        response.put("state", state);
        response.put("authorizationUrl", authUrl);
        response.put("partnerMode", mode);
        response.put("clientId", clientId);
        response.put("maskedApiKey", maskApiKey(partnerApiKey));
        response.put("scope", partnerScope);
        response.put("redirectUri", resolvedRedirectUri);
        return response;
    }

    /**
     * Dedicated Partner Sandbox Gateway authorization endpoint (active only when digilocker.partner.mode=sandbox).
     * Simulates the hosted DigiLocker / MeriPehchaan OAuth 2.0 consent page redirecting back with code + state.
     */
    public Map<String, Object> authorizeSandboxPlatform(String state,
                                                        String sessionId,
                                                        boolean consentGranted,
                                                        String aadhaarLast4,
                                                        String fullName) {
        if (!"sandbox".equals(normalizeMode())) {
            throw new IllegalStateException("Sandbox authorization gateway is disabled in live DigiLocker Partner mode.");
        }

        PartnerSession session = partnerSessions.get(state);
        if (session == null || isExpired(session)) {
            partnerSessions.remove(state);
            throw new IllegalArgumentException("Invalid or expired DigiLocker Partner session.");
        }
        if (sessionId != null && !sessionId.isBlank() && !session.sessionId.equals(sessionId)) {
            throw new IllegalArgumentException("DigiLocker session identifier mismatch.");
        }

        String redirectBase = session.redirectUri;
        String separator = redirectBase.contains("?") ? "&" : "?";

        if (!consentGranted) {
            String deniedUrl = redirectBase + separator
                    + "error=access_denied"
                    + "&error_description=" + urlEncode("User declined Aadhaar e-KYC consent on DigiLocker platform")
                    + "&state=" + urlEncode(state);
            return Map.of("redirectUrl", deniedUrl);
        }

        String cleanLast4 = (aadhaarLast4 != null && aadhaarLast4.replaceAll("[^0-9]", "").length() == 4)
                ? aadhaarLast4.replaceAll("[^0-9]", "")
                : "4321";

        session.sandboxAadhaarLast4 = cleanLast4;
        if (fullName != null && !fullName.isBlank()) {
            session.sandboxFullName = fullName.trim();
        }
        session.issuedSandboxCode = "DL_AUTH_" + generateUrlSafeToken(18);

        String callbackUrl = redirectBase + separator
                + "code=" + urlEncode(session.issuedSandboxCode)
                + "&state=" + urlEncode(state);

        return Map.of("redirectUrl", callbackUrl);
    }

    /**
     * Completes the OAuth 2.0 callback returned from the DigiLocker platform:
     * exchanges authorization code + PKCE verifier using the Partner API Key,
     * pulls e-Aadhaar KYC details, persists verification, and marks the visitor Aadhaar-verified.
     */
    @Transactional
    public Map<String, Object> completePartnerCallback(String code,
                                                        String state,
                                                        String error,
                                                        String errorDescription) {
        validatePartnerConfiguration();

        PartnerSession session = partnerSessions.remove(state);
        if (session == null || isExpired(session)) {
            throw new IllegalArgumentException("Invalid or expired DigiLocker OAuth state. Please restart Verify with DigiLocker.");
        }

        if (error != null && !error.isBlank()) {
            String desc = (errorDescription != null && !errorDescription.isBlank()) ? errorDescription : error;
            auditLogService.log("DIGILOCKER_PARTNER_DENIED", session.email,
                    "DigiLocker Partner KYC declined/failed (" + session.sessionId + "): " + desc, null);
            throw new IllegalArgumentException("DigiLocker verification was not completed: " + desc);
        }

        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Missing authorization code from DigiLocker platform callback.");
        }

        User user = userRepository.findByEmail(session.email)
                .orElseThrow(() -> new IllegalArgumentException("Visitor user not found: " + session.email));

        EAadhaarProfile kycProfile;
        if ("live".equals(normalizeMode())) {
            kycProfile = exchangeCodeAndFetchEAadhaar(session, code.trim());
        } else {
            if (session.issuedSandboxCode == null || !session.issuedSandboxCode.equals(code.trim())) {
                throw new IllegalArgumentException("Invalid DigiLocker authorization code for Partner sandbox session.");
            }
            String verifiedName = (session.sandboxFullName != null && !session.sandboxFullName.isBlank())
                    ? session.sandboxFullName
                    : user.getFullName();
            kycProfile = new EAadhaarProfile(
                    "XXXX-XXXX-" + session.sandboxAadhaarLast4,
                    verifiedName,
                    "Verified by UIDAI",
                    "VERIFIED",
                    "e-Aadhaar Verified Address via DigiLocker Partner KYC"
            );
        }

        DigiLockerVerification verification = new DigiLockerVerification();
        verification.setUser(user);
        verification.setAadhaarMasked(truncate(kycProfile.maskedAadhaar(), 20));
        verification.setFullName(truncate(kycProfile.fullName(), 120));
        verification.setGender(truncate(kycProfile.gender(), 10));
        verification.setDob(truncate(kycProfile.dob(), 20));
        verification.setAddress(kycProfile.address());
        verification.setTxnId(session.sessionId);
        verification.setStatus("VERIFIED");
        verification.setVerifiedAt(LocalDateTime.now());

        DigiLockerVerification saved = verificationRepository.save(verification);

        user.setAadhaarVerified(true);
        userRepository.save(user);

        VisitorPassDto passDto = resolveVisitorPass(session, user);

        auditLogService.log("DIGILOCKER_PARTNER_VERIFIED", session.email,
                "Verified Aadhaar via DigiLocker Partner KYC (" + saved.getAadhaarMasked() + ", Session: " + session.sessionId + ")",
                null);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "VERIFIED");
        result.put("email", user.getEmail());
        result.put("passCode", passDto != null ? passDto.getPassCode() : session.passCode);
        result.put("pass", passDto);
        result.put("verification", saved);
        return result;
    }

    protected EAadhaarProfile exchangeCodeAndFetchEAadhaar(PartnerSession session, String code) {
        try {
            String formBody = "code=" + urlEncode(code)
                    + "&grant_type=authorization_code"
                    + "&client_id=" + urlEncode(clientId)
                    + "&client_secret=" + urlEncode(clientSecret != null ? clientSecret : "")
                    + "&redirect_uri=" + urlEncode(session.redirectUri)
                    + "&code_verifier=" + urlEncode(session.codeVerifier);

            HttpRequest tokenRequest = HttpRequest.newBuilder()
                    .uri(URI.create(tokenUrl))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .header("Accept", "application/json")
                    .header("x-api-key", partnerApiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(formBody))
                    .build();

            HttpResponse<String> tokenResponse = httpClient.send(tokenRequest, HttpResponse.BodyHandlers.ofString());
            if (tokenResponse.statusCode() < 200 || tokenResponse.statusCode() >= 300) {
                throw new IllegalStateException("DigiLocker token exchange failed with status " + tokenResponse.statusCode());
            }

            JsonNode tokenJson = objectMapper.readTree(tokenResponse.body());
            String accessToken = tokenJson.path("access_token").asText("");
            if (accessToken.isBlank()) {
                throw new IllegalStateException("DigiLocker token response did not contain access_token");
            }

            HttpRequest eAadhaarRequest = HttpRequest.newBuilder()
                    .uri(URI.create(eaadhaarUrl))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + accessToken)
                    .header("x-api-key", partnerApiKey)
                    .header("Accept", "application/xml, application/json")
                    .GET()
                    .build();

            HttpResponse<String> eAadhaarResponse = httpClient.send(eAadhaarRequest, HttpResponse.BodyHandlers.ofString());
            if (eAadhaarResponse.statusCode() < 200 || eAadhaarResponse.statusCode() >= 300) {
                throw new IllegalStateException("DigiLocker e-Aadhaar fetch failed with status " + eAadhaarResponse.statusCode());
            }

            return parseEAadhaarPayload(eAadhaarResponse.body());
        } catch (IllegalStateException | IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to complete DigiLocker Partner e-KYC exchange: " + e.getMessage(), e);
        }
    }

    EAadhaarProfile parseEAadhaarPayload(String body) throws Exception {
        String trimmed = body != null ? body.trim() : "";
        if (trimmed.startsWith("{")) {
            JsonNode root = objectMapper.readTree(trimmed);
            String uid = root.path("uid").asText(root.path("maskedAadhaar").asText("XXXX-XXXX-0000"));
            String masked = maskUid(uid);
            String name = root.path("name").asText("Verified Visitor");
            String dob = root.path("dob").asText("Verified by UIDAI");
            String gender = root.path("gender").asText("VERIFIED");
            String address = root.path("address").asText("DigiLocker Verified Address, India");
            return new EAadhaarProfile(masked, name, dob, gender, address);
        }

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setExpandEntityReferences(false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(new ByteArrayInputStream(trimmed.getBytes(StandardCharsets.UTF_8)));

        String masked = "XXXX-XXXX-0000";
        NodeList uidDataList = doc.getElementsByTagName("UidData");
        if (uidDataList.getLength() > 0 && uidDataList.item(0) instanceof Element uidData) {
            masked = maskUid(uidData.getAttribute("uid"));
        }

        String name = "Verified Visitor";
        String dob = "Verified by UIDAI";
        String gender = "VERIFIED";
        NodeList poiList = doc.getElementsByTagName("Poi");
        if (poiList.getLength() > 0 && poiList.item(0) instanceof Element poi) {
            if (!poi.getAttribute("name").isBlank()) name = poi.getAttribute("name");
            if (!poi.getAttribute("dob").isBlank()) dob = poi.getAttribute("dob");
            if (!poi.getAttribute("gender").isBlank()) gender = poi.getAttribute("gender");
        }

        String address = "DigiLocker Verified Address, India";
        NodeList poaList = doc.getElementsByTagName("Poa");
        if (poaList.getLength() > 0 && poaList.item(0) instanceof Element poa) {
            StringBuilder sb = new StringBuilder();
            for (String attr : List.of("house", "street", "loc", "vtc", "dist", "state", "pc")) {
                String val = poa.getAttribute(attr);
                if (val != null && !val.isBlank()) {
                    if (!sb.isEmpty()) sb.append(", ");
                    sb.append(val);
                }
            }
            if (!sb.isEmpty()) {
                address = sb.toString();
            }
        }

        return new EAadhaarProfile(masked, name, dob, gender, address);
    }

    private VisitorPassDto resolveVisitorPass(PartnerSession session, User user) {
        if (visitorPassRepository == null) {
            return null;
        }
        if (session.passCode != null) {
            VisitorPass pass = visitorPassRepository.findByPassCode(session.passCode).orElse(null);
            if (pass != null) {
                return VisitorPassDto.fromEntity(pass);
            }
        }
        List<VisitorPass> passes = visitorPassRepository.findByVisitorIdOrderByCreatedAtDesc(user.getId());
        if (!passes.isEmpty()) {
            return VisitorPassDto.fromEntity(passes.get(0));
        }
        return null;
    }

    private void validatePartnerConfiguration() {
        if (partnerApiKey == null || partnerApiKey.isBlank()) {
            throw new IllegalStateException("DigiLocker Partner API key is not configured (digilocker.partner.api-key).");
        }
        if (clientId == null || clientId.isBlank()) {
            throw new IllegalStateException("DigiLocker Partner client ID is not configured (digilocker.partner.client-id).");
        }
        if ("live".equals(normalizeMode()) && (clientSecret == null || clientSecret.isBlank())) {
            throw new IllegalStateException("DigiLocker Partner client secret is required in live mode.");
        }
    }

    private String normalizeMode() {
        return "live".equalsIgnoreCase(partnerMode != null ? partnerMode.trim() : "") ? "live" : "sandbox";
    }

    private String buildAuthorizationUrl(String mode,
                                         String state,
                                         String codeChallenge,
                                         String redirectUri,
                                         String sessionId) {
        String base = "live".equals(mode)
                ? authorizeUrl
                : trimTrailingSlash(frontendUrl) + "/digilocker/platform";

        String separator = base.contains("?") ? "&" : "?";
        StringBuilder sb = new StringBuilder(base)
                .append(separator)
                .append("response_type=code")
                .append("&client_id=").append(urlEncode(clientId))
                .append("&redirect_uri=").append(urlEncode(redirectUri))
                .append("&state=").append(urlEncode(state))
                .append("&code_challenge=").append(urlEncode(codeChallenge))
                .append("&code_challenge_method=S256")
                .append("&scope=").append(urlEncode(partnerScope != null ? partnerScope : "eaadhaar"));

        if (!"live".equals(mode)) {
            sb.append("&session_id=").append(urlEncode(sessionId))
              .append("&partner_key_id=").append(urlEncode(maskApiKey(partnerApiKey)));
        }

        return sb.toString();
    }

    private String resolveSafeRedirectUri(String redirectUriOverride) {
        if (redirectUriOverride == null || redirectUriOverride.isBlank()) {
            return defaultRedirectUri;
        }
        String trimmed = redirectUriOverride.trim();
        try {
            URI parsed = URI.create(trimmed);
            String host = parsed.getHost();
            if ("localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host)) {
                return trimmed;
            }
            URI configured = URI.create(defaultRedirectUri);
            if (configured.getHost() != null && configured.getHost().equalsIgnoreCase(host)) {
                return trimmed;
            }
        } catch (Exception ignored) {
            // Fall through to defaultRedirectUri
        }
        return defaultRedirectUri;
    }

    private boolean isExpired(PartnerSession session) {
        return session.createdAt.plusMinutes(15).isBefore(LocalDateTime.now());
    }

    private String generateUrlSafeToken(int byteLength) {
        byte[] bytes = new byte[byteLength];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String generatePkceChallenge(String verifier) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute PKCE challenge", e);
        }
    }

    private String maskApiKey(String key) {
        if (key == null || key.isBlank()) return "NOT_CONFIGURED";
        String trimmed = key.trim();
        if (trimmed.length() <= 8) return "****";
        return trimmed.substring(0, 4) + "****" + trimmed.substring(trimmed.length() - 4);
    }

    private String maskUid(String uid) {
        if (uid == null || uid.isBlank()) return "XXXX-XXXX-0000";
        String trimmed = uid.trim();
        String digits = trimmed.replaceAll("[^0-9]", "");
        if (digits.length() >= 4) {
            return "XXXX-XXXX-" + digits.substring(digits.length() - 4);
        }
        return trimmed.length() <= 20 ? trimmed : trimmed.substring(0, 20);
    }

    private String truncate(String val, int maxLen) {
        if (val == null) return "";
        return val.length() <= maxLen ? val : val.substring(0, maxLen);
    }

    private String trimTrailingSlash(String val) {
        if (val == null) return "http://localhost:4200";
        return val.endsWith("/") ? val.substring(0, val.length() - 1) : val;
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value != null ? value : "", StandardCharsets.UTF_8);
    }
}
