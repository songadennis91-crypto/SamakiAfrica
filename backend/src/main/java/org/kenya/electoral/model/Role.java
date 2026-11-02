package org.kenya.electoral.model;

/**
 * System Roles for Kenya Electoral Integrity & Secure Voting Platform.
 * Supports Role-Based Access Control (RBAC).
 */
public enum Role {
    VOTER("Registered Kenyan citizen casting a ballot"),
    ELECTION_ADMINISTRATOR("Electoral official managing elections, positions, and ballots"),
    ELECTION_OBSERVER("Internal or international accredited observer with audit/results access"),
    CANDIDATE("Nominated aspirant contesting an election"),
    POLITICAL_PARTY_ADMINISTRATOR("Party agent monitoring nominations and candidate results"),
    SYSTEM_ADMINISTRATOR("Platform technical administrator managing security and K-EVIE AI");

    private final String description;

    Role(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public static Role fromString(String roleStr) {
        if (roleStr == null) return VOTER;
        try {
            return Role.valueOf(roleStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return VOTER;
        }
    }
}
