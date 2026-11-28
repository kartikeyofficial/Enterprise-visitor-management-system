package com.enterprise.vms.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class DigiLockerPartnerSessionRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Valid email is required")
    private String email;

    private String passCode;

    private String redirectUri;

    public DigiLockerPartnerSessionRequest() {}

    public DigiLockerPartnerSessionRequest(String email, String passCode, String redirectUri) {
        this.email = email;
        this.passCode = passCode;
        this.redirectUri = redirectUri;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassCode() {
        return passCode;
    }

    public void setPassCode(String passCode) {
        this.passCode = passCode;
    }

    public String getRedirectUri() {
        return redirectUri;
    }

    public void setRedirectUri(String redirectUri) {
        this.redirectUri = redirectUri;
    }
}
