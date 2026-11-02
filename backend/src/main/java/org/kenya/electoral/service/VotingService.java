package org.kenya.electoral.service;

import org.kenya.electoral.model.*;
import org.kenya.electoral.repository.DataStore;
import org.kenya.electoral.util.CryptoUtil;

import java.util.*;

/**
 * Core Secure Voting Workflow Service.
 *
 * Implements:
 * 1. ONE-PERSON-ONE-VOTE enforcement.
 * 2. Complete ballot secrecy (strict architectural separation between voter PII and ballot choice).
 * 3. Issuance of cryptographic Vote Receipts.
 * 4. Anonymous ballot vault storage.
 */
public class VotingService {

    private final DataStore dataStore;
    private final AuditLedgerService auditService;
    private final KevieAnomalyService kevieService;

    public VotingService(DataStore dataStore, AuditLedgerService auditService, KevieAnomalyService kevieService) {
        this.dataStore = dataStore;
        this.auditService = auditService;
        this.kevieService = kevieService;
    }

    /**
     * Submits an encrypted/anonymous ballot for a verified voter.
     */
    public synchronized Map<String, Object> castBallot(
            long voterUserId, long electionId, Map<Long, Long> positionSelections,
            String ipAddress) {

        Map<String, Object> response = new LinkedHashMap<>();

        // 1. Retrieve Voter Record
        Voter voter = dataStore.getVoterByUserId(voterUserId);
        if (voter == null) {
            response.put("success", false);
            response.put("message", "Voter profile not found for authenticated user.");
            return response;
        }

        // 2. Eligibility & Verification Check
        if (!voter.isEligible() || !"VERIFIED".equalsIgnoreCase(voter.getStatus())) {
            response.put("success", false);
            response.put("message", "VOTER INELIGIBLE: Your account has not completed citizenship verification.");
            return response;
        }

        // 3. Election Check
        Election election = dataStore.getElectionById(electionId);
        if (election == null) {
            response.put("success", false);
            response.put("message", "Selected election does not exist.");
            return response;
        }
        if (!"OPEN".equalsIgnoreCase(election.getStatus())) {
            response.put("success", false);
            response.put("message", "BALLOT REJECTED: Election is currently " + election.getStatus() + ".");
            return response;
        }

        // 4. Diaspora Policy Check
        if ("DIASPORA".equalsIgnoreCase(voter.getClassification()) && !election.isDiasporaAllowed()) {
            response.put("success", false);
            response.put("message", "DIASPORA RESTRICTION: Diaspora voting is not configured for this specific local election.");
            return response;
        }

        // 5. ONE-PERSON-ONE-VOTE Enforcement
        if (voter.hasVotedInElection(electionId)) {
            kevieService.recordVotingAnomaly("DUPLICATE_VOTE_BLOCKED: Voter ID " + voter.getVoterNumber()
                    + " attempted secondary ballot in election " + election.getCode(), voter.getVoterNumber());

            auditService.log("DUPLICATE_VOTE_BLOCKED", voter.getVoterNumber(), "VOTER",
                    "Duplicate ballot submission attempt blocked for election " + election.getCode(),
                    ipAddress, "BLOCKED");

            response.put("success", false);
            response.put("duplicateAttempt", true);
            response.put("message", "DUPLICATE VOTE BLOCKED: You have already cast your ballot for this election. One-Person-One-Vote is strictly enforced.");
            return response;
        }

        // 6. Process Selections & Deposit into Anonymous Ballot Vault
        long castTimestamp = System.currentTimeMillis();
        List<String> ballotHashes = new ArrayList<>();

        for (Map.Entry<Long, Long> entry : positionSelections.entrySet()) {
            long positionId = entry.getKey();
            long candidateId = entry.getValue();

            // Increment candidate vote if valid candidate
            if (candidateId > 0) {
                Candidate candidate = dataStore.getCandidateById(candidateId);
                if (candidate != null && candidate.getElectionId() == electionId) {
                    candidate.incrementVote();
                }
            }

            // Generate cryptographic ballot hash
            String ballotSeed = electionId + ":" + positionId + ":" + candidateId + ":" + castTimestamp + ":" + UUID.randomUUID();
            String ballotHash = CryptoUtil.sha256Hex(ballotSeed);
            ballotHashes.add(ballotHash);

            // ANONYMOUS BALLOT: zero voter identifier is saved here!
            Ballot anonymousBallot = new Ballot(
                    dataStore.nextBallotId(), electionId, positionId, candidateId,
                    ballotHash, castTimestamp, voter.getAddressLocation(), voter.getClassification()
            );
            dataStore.recordAnonymousBallot(anonymousBallot);
        }

        // 7. Mark Voter as Having Voted (Identity layer records participation only)
        voter.markVotedInElection(electionId);

        // 8. Generate Cryptographic Vote Receipt
        String receiptCode = CryptoUtil.generateReceiptCode();
        String maskedVoterId = maskVoterId(voter.getVoterNumber());
        String verificationHash = CryptoUtil.sha256Hex(receiptCode + ":" + String.join(",", ballotHashes));

        VoteReceipt receipt = new VoteReceipt(0, receiptCode, electionId, maskedVoterId, verificationHash);
        dataStore.saveVoteReceipt(receipt);

        // 9. Immutable Audit Log
        auditService.log("BALLOT_CAST", maskedVoterId, "VOTER",
                "Ballot successfully cast in election " + election.getCode() + ". Receipt issued: " + receiptCode,
                ipAddress, "SUCCESS");

        response.put("success", true);
        response.put("receiptCode", receiptCode);
        response.put("electionTitle", election.getTitle());
        response.put("maskedVoterId", maskedVoterId);
        response.put("verificationHash", verificationHash);
        response.put("issuedAt", receipt.getIssuedAt());
        response.put("message", "Your ballot has been secured and anonymized in the Ballot Vault. Thank you for voting!");

        return response;
    }

    /**
     * Verifies an issued Vote Receipt code.
     */
    public VoteReceipt verifyReceipt(String receiptCode) {
        return dataStore.getVoteReceipt(receiptCode);
    }

    private String maskVoterId(String voterNum) {
        if (voterNum == null || voterNum.length() < 4) return "******";
        int len = voterNum.length();
        return voterNum.substring(0, 2) + "****" + voterNum.substring(len - 2);
    }
}
