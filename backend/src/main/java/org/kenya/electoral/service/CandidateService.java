package org.kenya.electoral.service;

import org.kenya.electoral.model.Candidate;
import org.kenya.electoral.model.PoliticalParty;
import org.kenya.electoral.repository.DataStore;

import java.util.*;

/**
 * Service managing candidate nominations, political party endorsements, and status approval.
 */
public class CandidateService {

    private final DataStore dataStore;
    private final AuditLedgerService auditService;

    public CandidateService(DataStore dataStore, AuditLedgerService auditService) {
        this.dataStore = dataStore;
        this.auditService = auditService;
    }

    public Collection<Candidate> getAllCandidates() {
        return dataStore.getAllCandidates();
    }

    public List<Candidate> getCandidatesForElection(long electionId) {
        return dataStore.getCandidatesForElection(electionId);
    }

    public Candidate getCandidateById(long id) {
        return dataStore.getCandidateById(id);
    }

    public Collection<PoliticalParty> getAllParties() {
        return dataStore.getAllParties();
    }

    /**
     * Registers a new candidate for an election seat.
     */
    public Candidate registerCandidate(
            long electionId, long positionId, long partyId, String name, String runningMate,
            String electoralArea, String photoUrl, String manifesto, String adminUser, String ipAddress) {

        long id = dataStore.nextCandidateId();
        Candidate candidate = new Candidate(id, electionId, positionId, partyId, name,
                runningMate, electoralArea, photoUrl, "APPROVED", manifesto, 0L);
        dataStore.saveCandidate(candidate);

        auditService.log("CANDIDATE_NOMINATED", adminUser, "ELECTION_ADMINISTRATOR",
                "New candidate registered: " + name + " for position ID " + positionId, ipAddress, "SUCCESS");

        return candidate;
    }

    /**
     * Registers a new political party under ORPP regulatory compliance.
     */
    public synchronized PoliticalParty registerParty(
            String code, String name, String colorHex, String logoSymbol,
            String secretaryGeneral, String headquarters, String status,
            String adminUser, String ipAddress) {

        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException("Party code/acronym cannot be empty.");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Party name cannot be empty.");
        }

        String normalizedCode = code.trim().toUpperCase();
        if (dataStore.getPartyByCode(normalizedCode) != null) {
            throw new IllegalArgumentException("Political party with code '" + normalizedCode + "' is already registered.");
        }

        long id = dataStore.nextPartyId();
        PoliticalParty party = new PoliticalParty(
                id, normalizedCode, name.trim(),
                colorHex != null && !colorHex.trim().isEmpty() ? colorHex.trim() : "#0284c7",
                logoSymbol != null && !logoSymbol.trim().isEmpty() ? logoSymbol.trim() : "fa-landmark",
                secretaryGeneral != null && !secretaryGeneral.trim().isEmpty() ? secretaryGeneral.trim() : "Party Secretariat",
                headquarters != null && !headquarters.trim().isEmpty() ? headquarters.trim() : "Nairobi, Kenya",
                status != null && !status.trim().isEmpty() ? status.trim().toUpperCase() : "FULLY_REGISTERED"
        );
        dataStore.saveParty(party);

        auditService.log("POLITICAL_PARTY_REGISTERED", adminUser, "REGISTRAR_OF_POLITICAL_PARTIES",
                "New political party officially registered: " + name + " (" + normalizedCode + ") with ORPP status: " + party.getStatus(),
                ipAddress, "SUCCESS");

        return party;
    }

    /**
     * Updates candidate nomination status (APPROVED, REJECTED, PENDING).
     */
    public boolean updateStatus(long candidateId, String status, String adminUser, String ipAddress) {
        Candidate candidate = dataStore.getCandidateById(candidateId);
        if (candidate == null) return false;

        candidate.setStatus(status.toUpperCase());
        auditService.log("CANDIDATE_STATUS_CHANGE", adminUser, "ELECTION_ADMINISTRATOR",
                "Candidate " + candidate.getName() + " nomination status updated to: " + status, ipAddress, "SUCCESS");
        return true;
    }
}
