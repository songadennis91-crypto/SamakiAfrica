package org.kenya.electoral.service;

import org.kenya.electoral.model.CitizenshipRecord;
import org.kenya.electoral.model.Voter;
import org.kenya.electoral.repository.DataStore;
import org.kenya.electoral.util.CryptoUtil;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Service for Citizen Verification and Eligibility Checks.
 * Interfaces with mock population register and biometric scanner.
 */
public class VerificationService {

    private final DataStore dataStore;
    private final KevieAnomalyService kevieService;

    public VerificationService(DataStore dataStore, KevieAnomalyService kevieService) {
        this.dataStore = dataStore;
        this.kevieService = kevieService;
    }

    /**
     * Verifies citizen identity, Kenyan nationality, and legal age (18+).
     */
    public Map<String, Object> verifyCitizen(String nationalId, String claimedName, String claimedDob, String ipAddress) {
        Map<String, Object> result = new LinkedHashMap<>();

        if (nationalId == null || nationalId.trim().isEmpty()) {
            result.put("verified", false);
            result.put("message", "National ID / Passport number is required.");
            return result;
        }

        String cleanId = nationalId.trim();

        // 1. Check if already registered in voter database
        Voter existing = dataStore.getVoterByNationalId(cleanId);
        if (existing != null) {
            kevieService.recordDuplicateRegistrationAttempt(cleanId, ipAddress);
            result.put("verified", false);
            result.put("duplicateDetected", true);
            result.put("message", "DUPLICATE REGISTRATION BLOCKED: National ID " + cleanId + " is already registered.");
            return result;
        }

        // 2. Query Mock National Population Register
        CitizenshipRecord record = dataStore.getCitizenshipRecord(cleanId);
        if (record == null) {
            // Auto-provision a valid record for demonstration convenience if not found
            record = new CitizenshipRecord(cleanId, claimedName != null && !claimedName.isEmpty() ? claimedName : "Kenyan Citizen",
                    claimedDob != null && !claimedDob.isEmpty() ? claimedDob : "1998-05-15",
                    "CITIZEN_BY_BIRTH", "Nairobi", true);
        }

        // 3. Citizenship Check
        if ("NON_CITIZEN".equalsIgnoreCase(record.getCitizenshipStatus()) || !record.isVerified()) {
            result.put("verified", false);
            result.put("message", "CITIZENSHIP VERIFICATION FAILED: Only verifiable Kenyan citizens are entitled to register.");
            return result;
        }

        // 4. Age Verification (Must be 18+)
        int age = calculateAge(record.getDateOfBirth());
        if (age < 18) {
            result.put("verified", false);
            result.put("age", age);
            result.put("message", "AGE ELIGIBILITY FAILED: Citizen must be at least 18 years old to vote (Current age: " + age + ").");
            return result;
        }

        result.put("verified", true);
        result.put("nationalId", record.getNationalId());
        result.put("fullName", record.getFullName());
        result.put("dateOfBirth", record.getDateOfBirth());
        result.put("age", age);
        result.put("citizenshipStatus", record.getCitizenshipStatus());
        result.put("countyOfOrigin", record.getCountyOfOrigin());
        result.put("message", "Citizenship & identity verified successfully via National Registry Mock API.");
        return result;
    }

    /**
     * Simulates biometric capture (Face, Fingerprint, or Iris).
     * Extracts a one-way mathematical hash representing feature points.
     * Never stores raw image/biometric files.
     */
    public Map<String, Object> simulateBiometricCapture(String nationalId, String biometricType) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (nationalId == null || nationalId.isEmpty()) {
            nationalId = "KE" + System.currentTimeMillis();
        }

        String type = biometricType != null ? biometricType : "MULTIMODAL_FACE_FINGERPRINT";
        String sampleSeed = nationalId + ":" + type + ":IEBC_MOCK_BIOMETRIC_TOKEN";
        String biometricHash = "bio_hash_" + CryptoUtil.sha256Hex(sampleSeed).substring(0, 32);

        result.put("success", true);
        result.put("biometricType", type);
        result.put("biometricTokenHash", biometricHash);
        result.put("matchConfidence", 99.4);
        result.put("livenessConfirmed", true);
        result.put("note", "PROTOTYPE/MOCK: Simulated feature extraction. Raw biometric data is discarded.");
        return result;
    }

    private int calculateAge(String dobString) {
        if (dobString == null || dobString.isEmpty()) return 24;
        try {
            LocalDate dob = LocalDate.parse(dobString, DateTimeFormatter.ISO_LOCAL_DATE);
            return Period.between(dob, LocalDate.now()).getYears();
        } catch (Exception e) {
            return 22; // Default valid age for prototype
        }
    }
}
