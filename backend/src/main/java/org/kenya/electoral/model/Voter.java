package org.kenya.electoral.model;

import java.util.HashSet;
import java.util.Set;

/**
 * Represents a registered voter in the official voter registry.
 * Stores voter PII, verification state, and election participation status.
 */
public class Voter {
    private long id;
    private long userId;
    private String voterNumber; // e.g. 254789
    private String nationalId;  // e.g. 12345678
    private String fullName;
    private String dateOfBirth; // YYYY-MM-DD
    private String phone;
    private String residenceCountry;
    private String addressLocation;
    private String classification; // "DOMESTIC" or "DIASPORA"
    private String diasporaMission; // e.g. "Kenya Embassy Washington DC"
    private String biometricTokenHash; // Simulated biometric feature hash (no raw biometrics stored)
    private boolean eligible;
    private String status; // "VERIFIED", "PENDING_VERIFICATION", "SUSPENDED"
    private long registeredAt;
    
    // Set of election IDs that this voter has already voted in (enforces ONE-PERSON-ONE-VOTE)
    private Set<Long> votedElectionIds = new HashSet<>();

    public Voter() {
        this.eligible = true;
        this.status = "VERIFIED";
        this.registeredAt = System.currentTimeMillis();
    }

    public Voter(long id, long userId, String voterNumber, String nationalId, String fullName,
                 String dateOfBirth, String phone, String residenceCountry, String addressLocation,
                 String classification) {
        this.id = id;
        this.userId = userId;
        this.voterNumber = voterNumber;
        this.nationalId = nationalId;
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.phone = phone;
        this.residenceCountry = residenceCountry;
        this.addressLocation = addressLocation;
        this.classification = classification != null ? classification : "DOMESTIC";
        this.diasporaMission = "";
        this.biometricTokenHash = "";
        this.eligible = true;
        this.status = "VERIFIED";
        this.registeredAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public String getVoterNumber() { return voterNumber; }
    public void setVoterNumber(String voterNumber) { this.voterNumber = voterNumber; }

    public String getNationalId() { return nationalId; }
    public void setNationalId(String nationalId) { this.nationalId = nationalId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(String dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getResidenceCountry() { return residenceCountry; }
    public void setResidenceCountry(String residenceCountry) { this.residenceCountry = residenceCountry; }

    public String getAddressLocation() { return addressLocation; }
    public void setAddressLocation(String addressLocation) { this.addressLocation = addressLocation; }

    public String getClassification() { return classification; }
    public void setClassification(String classification) { this.classification = classification; }

    public String getDiasporaMission() { return diasporaMission; }
    public void setDiasporaMission(String diasporaMission) { this.diasporaMission = diasporaMission; }

    public String getBiometricTokenHash() { return biometricTokenHash; }
    public void setBiometricTokenHash(String biometricTokenHash) { this.biometricTokenHash = biometricTokenHash; }

    public boolean isEligible() { return eligible; }
    public void setEligible(boolean eligible) { this.eligible = eligible; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(long registeredAt) { this.registeredAt = registeredAt; }

    public Set<Long> getVotedElectionIds() { return votedElectionIds; }
    public void setVotedElectionIds(Set<Long> votedElectionIds) { this.votedElectionIds = votedElectionIds; }

    public boolean hasVotedInElection(long electionId) {
        return votedElectionIds != null && votedElectionIds.contains(electionId);
    }

    public void markVotedInElection(long electionId) {
        if (this.votedElectionIds == null) {
            this.votedElectionIds = new HashSet<>();
        }
        this.votedElectionIds.add(electionId);
    }
}
