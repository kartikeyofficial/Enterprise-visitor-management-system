package com.enterprise.vms.dto;

import jakarta.validation.constraints.NotBlank;

public class DigiLockerPartnerCallbackRequest {

    @NotBlank(message = "OAuth state token is required")
    private String state;

    private String code;

    private String error;

    private String errorDescription;

    public DigiLockerPartnerCallbackRequest() {}

    public DigiLockerPartnerCallbackRequest(String state, String code) {
        this.state = state;
        this.code = code;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public String getErrorDescription() {
        return errorDescription;
    }

    public void setErrorDescription(String errorDescription) {
        this.errorDescription = errorDescription;
    }
}
