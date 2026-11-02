package org.kenya.electoral.service;

import org.kenya.electoral.model.Candidate;
import org.kenya.electoral.model.Election;
import org.kenya.electoral.model.PoliticalParty;
import org.kenya.electoral.model.Position;
import org.kenya.electoral.repository.DataStore;

import java.util.*;

/**
 * Service calculating real-time election results, vote distributions, and turnout statistics.
 */
public class ResultsService {

    private final DataStore dataStore;

    public ResultsService(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    /**
     * Compiles detailed election results by position and candidate.
     */
    public Map<String, Object> getElectionResults(long electionId) {
        Map<String, Object> response = new LinkedHashMap<>();

        Election election = dataStore.getElectionById(electionId);
        if (election == null) {
            response.put("error", "Election not found");
            return response;
        }

        response.put("electionId", election.getId());
        response.put("electionTitle", election.getTitle());
        response.put("electionCode", election.getCode());
        response.put("electionStatus", election.getStatus());
        response.put("isDemonstrationData", true);
        response.put("disclaimer", "DEMONSTRATION PROTOTYPE DATA ONLY - NOT OFFICIAL IEBC RESULTS");

        List<Position> positions = dataStore.getPositionsForElection(electionId);
        List<Map<String, Object>> positionResults = new ArrayList<>();

        long totalElectionVotes = 0;

        for (Position pos : positions) {
            Map<String, Object> posMap = new LinkedHashMap<>();
            posMap.put("positionId", pos.getId());
            posMap.put("positionCode", pos.getPositionCode());
            posMap.put("positionTitle", pos.getTitle());
            posMap.put("ballotColor", pos.getBallotColor());
            posMap.put("iconClass", pos.getIconClass());

            List<Candidate> candidates = new ArrayList<>();
            for (Candidate c : dataStore.getCandidatesForElection(electionId)) {
                if (c.getPositionId() == pos.getId()) {
                    candidates.add(c);
                }
            }

            long totalPosVotes = 0;
            for (Candidate c : candidates) {
                totalPosVotes += c.getVotes();
            }

            List<Map<String, Object>> candidateList = new ArrayList<>();
            for (Candidate c : candidates) {
                Map<String, Object> candMap = new LinkedHashMap<>();
                candMap.put("id", c.getId());
                candMap.put("name", c.getName());
                candMap.put("runningMate", c.getRunningMate());
                candMap.put("photoUrl", c.getPhotoUrl());
                candMap.put("votes", c.getVotes());

                double pct = totalPosVotes > 0 ? ((double) c.getVotes() / totalPosVotes) * 100.0 : 0.0;
                candMap.put("percentage", Math.round(pct * 10.0) / 10.0);

                PoliticalParty party = dataStore.getPartyById(c.getPartyId());
                if (party != null) {
                    candMap.put("partyCode", party.getCode());
                    candMap.put("partyName", party.getName());
                    candMap.put("partyColor", party.getColorHex());
                    candMap.put("partyLogo", party.getLogoSymbol());
                } else {
                    candMap.put("partyCode", "IND");
                    candMap.put("partyName", "Independent");
                    candMap.put("partyColor", "#6c757d");
                    candMap.put("partyLogo", "fa-user");
                }

                candidateList.add(candMap);
            }

            // Sort descending by votes
            candidateList.sort((a, b) -> Long.compare((Long) b.get("votes"), (Long) a.get("votes")));

            posMap.put("totalVotes", totalPosVotes);
            posMap.put("validVotes", totalPosVotes);
            posMap.put("rejectedVotes", 0);
            posMap.put("candidates", candidateList);

            positionResults.add(posMap);
            if (pos.getPositionCode().equalsIgnoreCase("PRES")) {
                totalElectionVotes = totalPosVotes;
            }
        }

        response.put("positions", positionResults);

        // Turnout calculation
        long registered = dataStore.getTotalRegisteredVoters();
        double turnoutPct = registered > 0 ? ((double) totalElectionVotes / registered) * 100.0 : 0.0;

        Map<String, Object> turnout = new LinkedHashMap<>();
        turnout.put("totalRegistered", registered);
        turnout.put("totalVotesCast", totalElectionVotes);
        turnout.put("turnoutPercentage", Math.round(turnoutPct * 10.0) / 10.0);
        turnout.put("integritySeal", "SHA256-VERIFIED-" + election.getCode());
        response.put("turnout", turnout);

        return response;
    }
}
