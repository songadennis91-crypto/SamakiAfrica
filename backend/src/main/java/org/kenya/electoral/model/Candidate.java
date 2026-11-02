package org.kenya.electoral.model;

/**
 * Represents an approved or registered candidate contesting an election position.
 */
public class Candidate {
    private long id;
    private long electionId;
    private long positionId;
    private long partyId;
    private String name;            // e.g. "Hon. William Ruto"
    private String runningMate;     // e.g. "Hon. Rigathi Gachagua"
    private String electoralArea;   // e.g. "National"
    private String photoUrl;        // Mock portrait image path
    private String status;          // "APPROVED", "PENDING", "REJECTED"
    private String manifestoSummary;
    private long votes;             // Dynamic vote tally

    public Candidate() {
        this.status = "APPROVED";
        this.votes = 0;
    }

    public Candidate(long id, long electionId, long positionId, long partyId, String name,
                     String runningMate, String electoralArea, String photoUrl, String status,
                     String manifestoSummary, long baselineVotes) {
        this.id = id;
        this.electionId = electionId;
        this.positionId = positionId;
        this.partyId = partyId;
        this.name = name;
        this.runningMate = runningMate != null ? runningMate : "";
        this.electoralArea = electoralArea != null ? electoralArea : "National";
        this.photoUrl = photoUrl;
        this.status = status != null ? status : "APPROVED";
        this.manifestoSummary = manifestoSummary != null ? manifestoSummary : "";
        this.votes = baselineVotes;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getElectionId() { return electionId; }
    public void setElectionId(long electionId) { this.electionId = electionId; }

    public long getPositionId() { return positionId; }
    public void setPositionId(long positionId) { this.positionId = positionId; }

    public long getPartyId() { return partyId; }
    public void setPartyId(long partyId) { this.partyId = partyId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRunningMate() { return runningMate; }
    public void setRunningMate(String runningMate) { this.runningMate = runningMate; }

    public String getElectoralArea() { return electoralArea; }
    public void setElectoralArea(String electoralArea) { this.electoralArea = electoralArea; }

    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getManifestoSummary() { return manifestoSummary; }
    public void setManifestoSummary(String manifestoSummary) { this.manifestoSummary = manifestoSummary; }

    public long getVotes() { return votes; }
    public void setVotes(long votes) { this.votes = votes; }

    public synchronized void incrementVote() {
        this.votes++;
    }
}
