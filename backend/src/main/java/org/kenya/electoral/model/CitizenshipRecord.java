package org.kenya.electoral.model;

/**
 * Mock representation of the National Population Registration database record.
 * Used for citizen identity and eligibility verification.
 */
public class CitizenshipRecord {
    private String nationalId;
    private String fullName;
    private String dateOfBirth; // YYYY-MM-DD
    private String citizenshipStatus; // "CITIZEN_BY_BIRTH", "CITIZEN_BY_REGISTRATION", "NON_CITIZEN"
    private String countyOfOrigin;
    private boolean verified;

    public CitizenshipRecord() {}

    public CitizenshipRecord(String nationalId, String fullName, String dateOfBirth, String citizenshipStatus, String countyOfOrigin, boolean verified) {
        this.nationalId = nationalId;
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.citizenshipStatus = citizenshipStatus;
        this.countyOfOrigin = countyOfOrigin;
        this.verified = verified;
    }

    public String getNationalId() { return nationalId; }
    public void setNationalId(String nationalId) { this.nationalId = nationalId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(String dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public String getCitizenshipStatus() { return citizenshipStatus; }
    public void setCitizenshipStatus(String citizenshipStatus) { this.citizenshipStatus = citizenshipStatus; }

    public String getCountyOfOrigin() { return countyOfOrigin; }
    public void setCountyOfOrigin(String countyOfOrigin) { this.countyOfOrigin = countyOfOrigin; }

    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
}
