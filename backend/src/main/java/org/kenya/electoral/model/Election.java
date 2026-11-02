package org.kenya.electoral.model;

/**
 * Represents an election configured on the platform.
 * Supports configurable national, local, diaspora, and institutional elections.
 */
public class Election {
    private long id;
    private String code; // e.g. "GE-2027"
    private String title;
    private String description;
    private String electionType; // "GENERAL", "BY_ELECTION", "STUDENT", "ORGANIZATION"
    private String status; // "DRAFT", "OPEN", "CLOSED", "ARCHIVED"
    private String startDate;
    private String endDate;
    private boolean diasporaAllowed;
    private long createdAt;

    public Election() {
        this.status = "OPEN";
        this.diasporaAllowed = true;
        this.createdAt = System.currentTimeMillis();
    }

    public Election(long id, String code, String title, String description, String electionType,
                    String status, String startDate, String endDate, boolean diasporaAllowed) {
        this.id = id;
        this.code = code;
        this.title = title;
        this.description = description;
        this.electionType = electionType;
        this.status = status;
        this.startDate = startDate;
        this.endDate = endDate;
        this.diasporaAllowed = diasporaAllowed;
        this.createdAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getElectionType() { return electionType; }
    public void setElectionType(String electionType) { this.electionType = electionType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }

    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }

    public boolean isDiasporaAllowed() { return diasporaAllowed; }
    public void setDiasporaAllowed(boolean diasporaAllowed) { this.diasporaAllowed = diasporaAllowed; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
