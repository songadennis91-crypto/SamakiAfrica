package org.kenya.electoral.model;

/**
 * Anonymous Stored Ballot in the secure Ballot Vault.
 *
 * CRITICAL BALLOT SECRECY PRINCIPLE:
 * This record NEVER contains the voter's ID, username, national ID, or personal details.
 * It contains only the election, position, chosen candidate ID, cryptographic ballot hash,
 * timestamp, and general demographic classification (Domestic vs Diaspora) for territorial validation.
 */
public class Ballot {
    private long id;
    private long electionId;
    private long positionId;
    private long candidateId; // 0 for Abstain / Blank ballot
    private String ballotHash; // SHA-256 integrity seal
    private long castTimestamp;
    private String electoralArea;
    private String voterClassification; // "DOMESTIC" or "DIASPORA"

    public Ballot() {
        this.castTimestamp = System.currentTimeMillis();
    }

    public Ballot(long id, long electionId, long positionId, long candidateId, String ballotHash,
                  long castTimestamp, String electoralArea, String voterClassification) {
        this.id = id;
        this.electionId = electionId;
        this.positionId = positionId;
        this.candidateId = candidateId;
        this.ballotHash = ballotHash;
        this.castTimestamp = castTimestamp;
        this.electoralArea = electoralArea != null ? electoralArea : "National";
        this.voterClassification = voterClassification != null ? voterClassification : "DOMESTIC";
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getElectionId() { return electionId; }
    public void setElectionId(long electionId) { this.electionId = electionId; }

    public long getPositionId() { return positionId; }
    public void setPositionId(long positionId) { this.positionId = positionId; }

    public long getCandidateId() { return candidateId; }
    public void setCandidateId(long candidateId) { this.candidateId = candidateId; }

    public String getBallotHash() { return ballotHash; }
    public void setBallotHash(String ballotHash) { this.ballotHash = ballotHash; }

    public long getCastTimestamp() { return castTimestamp; }
    public void setCastTimestamp(long castTimestamp) { this.castTimestamp = castTimestamp; }

    public String getElectoralArea() { return electoralArea; }
    public void setElectoralArea(String electoralArea) { this.electoralArea = electoralArea; }

    public String getVoterClassification() { return voterClassification; }
    public void setVoterClassification(String voterClassification) { this.voterClassification = voterClassification; }
}
