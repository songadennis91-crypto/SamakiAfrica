package org.kenya.electoral.service;

import org.kenya.electoral.model.Role;
import org.kenya.electoral.model.User;
import org.kenya.electoral.model.Voter;
import org.kenya.electoral.repository.DataStore;
import org.kenya.electoral.security.PasswordSecurity;
import org.kenya.electoral.util.CryptoUtil;

import java.util.*;

/**
 * Service managing voter registration, profile records, and diaspora classification.
 */
public class VoterService {

    private final DataStore dataStore;
    private final VerificationService verificationService;
    private final AuditLedgerService auditService;
    private final KevieAnomalyService kevieService;

    public VoterService(DataStore dataStore, VerificationService verificationService,
                        AuditLedgerService auditService, KevieAnomalyService kevieService) {
        this.dataStore = dataStore;
        this.verificationService = verificationService;
        this.auditService = auditService;
        this.kevieService = kevieService;
    }

    /**
     * Registers a new voter with credentials, citizenship verification, and diaspora classification.
     */
    public synchronized Map<String, Object> registerVoter(
            String fullName, String dateOfBirth, String nationalId, String phone,
            String residenceCountry, String addressLocation, String classification,
            String diasporaMission, String username, String password, String ipAddress) {

        Map<String, Object> response = new LinkedHashMap<>();

        // 1. Basic Validation
        if (nationalId == null || nationalId.trim().isEmpty()) {
            response.put("success", false);
            response.put("message", "National ID / Passport number is required.");
            return response;
        }
        if (username == null || username.trim().isEmpty()) {
            response.put("success", false);
            response.put("message", "Username is required for voter portal access.");
            return response;
        }
        if (password == null || password.length() < 6) {
            response.put("success", false);
            response.put("message", "Password must be at least 6 characters.");
            return response;
        }

        String cleanNatId = nationalId.trim();
        String cleanUser = username.trim().toLowerCase();

        // 2. Uniqueness Checks
        if (dataStore.getUserByUsername(cleanUser) != null) {
            response.put("success", false);
            response.put("message", "Username '" + username + "' is already taken. Please choose another.");
            return response;
        }

        if (dataStore.getVoterByNationalId(cleanNatId) != null) {
            kevieService.recordDuplicateRegistrationAttempt(cleanNatId, ipAddress);
            response.put("success", false);
            response.put("message", "DUPLICATE REGISTRATION ERROR: Citizen with National ID " + cleanNatId + " is already registered.");
            return response;
        }

        // 3. Citizenship & Age Verification Check
        Map<String, Object> verif = verificationService.verifyCitizen(cleanNatId, fullName, dateOfBirth, ipAddress);
        if (!Boolean.TRUE.equals(verif.get("verified"))) {
            response.put("success", false);
            response.put("message", verif.get("message"));
            return response;
        }

        // 4. Create User Credentials
        String salt = CryptoUtil.generateSalt();
        String hash = PasswordSecurity.hashPassword(password, salt);
        long userId = dataStore.nextUserId();
        User user = new User(userId, cleanUser, hash, salt, Role.VOTER, "", phone);
        dataStore.saveUser(user);

        // 5. Generate Voter Number and Simulated Biometric Token
        long voterId = dataStore.nextVoterId();
        String voterNumber = "254" + (100 + voterId);
        Map<String, Object> bio = verificationService.simulateBiometricCapture(cleanNatId, "MULTIMODAL_FACE_FINGERPRINT");
        String bioHash = (String) bio.get("biometricTokenHash");

        Voter voter = new Voter(voterId, userId, voterNumber, cleanNatId, fullName, dateOfBirth, phone,
                residenceCountry != null ? residenceCountry : "Kenya",
                addressLocation != null ? addressLocation : "National",
                classification != null ? classification : "DOMESTIC");
        voter.setDiasporaMission(diasporaMission != null ? diasporaMission : "");
        voter.setBiometricTokenHash(bioHash);
        voter.setStatus("VERIFIED");
        voter.setEligible(true);
        dataStore.saveVoter(voter);

        // 6. Update Platform Metrics
        dataStore.incrementRegisteredVoters();
        dataStore.incrementVerifiedCitizens();
        dataStore.incrementEligibleVoters();

        // 7. Audit Log
        auditService.log("VOTER_REGISTRATION", voterNumber, "VOTER",
                "New voter registered: " + fullName + " (" + cleanNatId + "), classification: " + classification,
                ipAddress, "SUCCESS");

        response.put("success", true);
        response.put("voterNumber", voterNumber);
        response.put("fullName", fullName);
        response.put("nationalId", cleanNatId);
        response.put("classification", voter.getClassification());
        response.put("status", "VERIFIED");
        response.put("message", "Voter registered and verified successfully! You may now sign in.");
        return response;
    }

    public Voter getVoterByUserId(long userId) {
        return dataStore.getVoterByUserId(userId);
    }

    public Voter getVoterByNumber(String voterNumber) {
        return dataStore.getVoterByVoterNumber(voterNumber);
    }

    public Collection<Voter> getAllVoters() {
        return dataStore.getAllVoters();
    }
}
