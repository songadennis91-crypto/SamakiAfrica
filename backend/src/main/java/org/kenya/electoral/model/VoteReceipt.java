package org.kenya.electoral.model;

/**
 * Cryptographic Vote Receipt issued to the voter after ballot submission.
 * Enables the voter to mathematically verify that their ballot was included in the election
 * without revealing which candidate they voted for.
 */
public class VoteReceipt {
    private long id;
    private String receiptCode; // e.g. KE-VOTE-2026-B817X
    private long electionId;
    private String maskedVoterId; // e.g. 25****89
    private String verificationHash;
    private long issuedAt;

    public VoteReceipt() {
        this.issuedAt = System.currentTimeMillis();
    }

    public VoteReceipt(long id, String receiptCode, long electionId, String maskedVoterId, String verificationHash) {
        this.id = id;
        this.receiptCode = receiptCode;
        this.electionId = electionId;
        this.maskedVoterId = maskedVoterId;
        this.verificationHash = verificationHash;
        this.issuedAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getReceiptCode() { return receiptCode; }
    public void setReceiptCode(String receiptCode) { this.receiptCode = receiptCode; }

    public long getElectionId() { return electionId; }
    public void setElectionId(long electionId) { this.electionId = electionId; }

    public String getMaskedVoterId() { return maskedVoterId; }
    public void setMaskedVoterId(String maskedVoterId) { this.maskedVoterId = maskedVoterId; }

    public String getVerificationHash() { return verificationHash; }
    public void setVerificationHash(String verificationHash) { this.verificationHash = verificationHash; }

    public long getIssuedAt() { return issuedAt; }
    public void setIssuedAt(long issuedAt) { this.issuedAt = issuedAt; }
}
