package org.kenya.electoral.service;

import org.kenya.electoral.model.Election;
import org.kenya.electoral.model.Position;
import org.kenya.electoral.repository.DataStore;

import java.util.*;

/**
 * Service managing configurable elections, voting timelines, and electoral positions.
 */
public class ElectionService {

    private final DataStore dataStore;
    private final AuditLedgerService auditService;

    public ElectionService(DataStore dataStore, AuditLedgerService auditService) {
        this.dataStore = dataStore;
        this.auditService = auditService;
    }

    public Collection<Election> getAllElections() {
        return dataStore.getAllElections();
    }

    public Election getElectionById(long id) {
        return dataStore.getElectionById(id);
    }

    public List<Position> getPositionsForElection(long electionId) {
        return dataStore.getPositionsForElection(electionId);
    }

    /**
     * Creates a new configurable election with positions.
     */
    public synchronized Election createElection(
            String code, String title, String description, String electionType,
            String startDate, String endDate, boolean diasporaAllowed,
            String adminUser, String ipAddress) {

        long id = dataStore.nextElectionId();
        Election election = new Election(id, code, title, description, electionType, "OPEN",
                startDate, endDate, diasporaAllowed);
        dataStore.saveElection(election);

        auditService.log("ELECTION_CREATED", adminUser, "ELECTION_ADMINISTRATOR",
                "New election created: " + title + " (" + code + "), Type: " + electionType, ipAddress, "SUCCESS");

        return election;
    }

    /**
     * Adds an electoral position to an election.
     */
    public Position addPosition(long electionId, String positionCode, String title, int order, int maxSelect) {
        return addPosition(electionId, positionCode, title, order, maxSelect, "#0284c7", "fa-check-to-slot");
    }

    public Position addPosition(long electionId, String positionCode, String title, int order, int maxSelect, String ballotColor, String iconClass) {
        long id = dataStore.nextPositionId();
        Position position = new Position(id, electionId, positionCode, title, order, maxSelect, ballotColor, iconClass);
        dataStore.savePosition(position);
        return position;
    }

    /**
     * Toggles or updates election status (e.g. OPEN, CLOSED, ARCHIVED).
     */
    public boolean updateStatus(long electionId, String newStatus, String adminUser, String ipAddress) {
        Election election = dataStore.getElectionById(electionId);
        if (election == null) return false;

        String oldStatus = election.getStatus();
        election.setStatus(newStatus.toUpperCase());

        auditService.log("ELECTION_STATUS_CHANGE", adminUser, "ELECTION_ADMINISTRATOR",
                "Election " + election.getCode() + " status changed from " + oldStatus + " to " + newStatus,
                ipAddress, "SUCCESS");
        return true;
    }
}
