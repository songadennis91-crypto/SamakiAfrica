package org.kenya.electoral.model;

/**
 * Citizen and official report submitted through the Fraud/Bribery Reporting Portal.
 */
public class FraudReport {
    private long id;
    private String caseNumber; // e.g. KE-REP-2026-1042
    private String category;   // "BRIBERY", "IMPERSONATION", "DUPLICATE_VOTING", "INTIMIDATION", etc.
    private String reporterContact;
    private String electoralLocation;
    private String description;
    private String status;     // "SUBMITTED", "UNDER_INVESTIGATION", "VERIFIED_FRAUD", "DISMISSED", "RESOLVED"
    private String investigatorNotes;
    private long reportedAt;
    private long updatedAt;

    public FraudReport() {
        this.status = "SUBMITTED";
        this.reportedAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
        this.investigatorNotes = "";
    }

    public FraudReport(long id, String caseNumber, String category, String reporterContact,
                       String electoralLocation, String description, String status, String investigatorNotes) {
        this.id = id;
        this.caseNumber = caseNumber;
        this.category = category;
        this.reporterContact = reporterContact != null ? reporterContact : "ANONYMOUS";
        this.electoralLocation = electoralLocation;
        this.description = description;
        this.status = status != null ? status : "SUBMITTED";
        this.investigatorNotes = investigatorNotes != null ? investigatorNotes : "";
        this.reportedAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getCaseNumber() { return caseNumber; }
    public void setCaseNumber(String caseNumber) { this.caseNumber = caseNumber; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getReporterContact() { return reporterContact; }
    public void setReporterContact(String reporterContact) { this.reporterContact = reporterContact; }

    public String getElectoralLocation() { return electoralLocation; }
    public void setElectoralLocation(String electoralLocation) { this.electoralLocation = electoralLocation; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getInvestigatorNotes() { return investigatorNotes; }
    public void setInvestigatorNotes(String investigatorNotes) { this.investigatorNotes = investigatorNotes; }

    public long getReportedAt() { return reportedAt; }
    public void setReportedAt(long reportedAt) { this.reportedAt = reportedAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
