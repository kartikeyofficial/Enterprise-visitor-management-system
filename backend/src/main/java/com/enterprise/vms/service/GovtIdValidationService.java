package com.enterprise.vms.service;

import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class GovtIdValidationService {

    private static final Pattern AADHAR_PATTERN = Pattern.compile("^[2-9][0-9]{11}$");
    private static final Pattern REPEATED_DIGITS_PATTERN = Pattern.compile("^(\\d)\\1{11}$");
    private static final Pattern PAN_PATTERN = Pattern.compile("^[A-Z]{5}[0-9]{4}[A-Z]$");
    private static final Pattern VOTER_ID_PATTERN = Pattern.compile("^[A-Z]{3}[0-9]{7}$");

    public record ValidatedGovtId(String idType, String maskedNumber) {}

    public ValidatedGovtId validateAndMask(String rawType, String rawNumber) {
        if (rawType == null || rawType.isBlank()) {
            throw new IllegalArgumentException("Please select a Government ID type (Aadhar Card, PAN Card, or Voter ID).");
        }
        if (rawNumber == null || rawNumber.isBlank()) {
            throw new IllegalArgumentException("Government ID number is required. Digital badge cannot be issued without a valid ID.");
        }

        String normalizedType = rawType.trim().toUpperCase(Locale.ROOT);
        return switch (normalizedType) {
            case "AADHAR", "AADHAAR" -> validateAadhar(rawNumber);
            case "PAN" -> validatePan(rawNumber);
            case "VOTER_ID" -> validateVoterId(rawNumber);
            default -> throw new IllegalArgumentException(
                    "Unsupported Government ID type. Please choose Aadhar Card, PAN Card, or Voter ID.");
        };
    }

    private ValidatedGovtId validateAadhar(String rawNumber) {
        String cleaned = rawNumber.replaceAll("[\\s-]+", "");
        if (!AADHAR_PATTERN.matcher(cleaned).matches() || REPEATED_DIGITS_PATTERN.matcher(cleaned).matches()) {
            throw new IllegalArgumentException(
                    "Invalid Aadhar Card number format. Enter a valid 12-digit Aadhar number starting with 2-9 (e.g. 5432 9876 1234) to receive your Digital Badge.");
        }
        String masked = "XXXX-XXXX-" + cleaned.substring(8);
        return new ValidatedGovtId("AADHAR", masked);
    }

    private ValidatedGovtId validatePan(String rawNumber) {
        String cleaned = rawNumber.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", "");
        if (!PAN_PATTERN.matcher(cleaned).matches()) {
            throw new IllegalArgumentException(
                    "Invalid PAN Card number format. Enter 10 characters: 5 letters + 4 digits + 1 letter (e.g. ABCDE1234F) to receive your Digital Badge.");
        }
        String masked = cleaned.substring(0, 2) + "*****" + cleaned.substring(7);
        return new ValidatedGovtId("PAN", masked);
    }

    private ValidatedGovtId validateVoterId(String rawNumber) {
        String cleaned = rawNumber.trim().toUpperCase(Locale.ROOT).replaceAll("[\\s-]+", "");
        if (!VOTER_ID_PATTERN.matcher(cleaned).matches()) {
            throw new IllegalArgumentException(
                    "Invalid Voter ID (EPIC) format. Enter 10 characters: 3 letters + 7 digits (e.g. ABC1234567) to receive your Digital Badge.");
        }
        String masked = cleaned.substring(0, 3) + "****" + cleaned.substring(7);
        return new ValidatedGovtId("VOTER_ID", masked);
    }
}
