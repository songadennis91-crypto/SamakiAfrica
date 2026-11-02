package org.kenya.electoral.service;

import org.kenya.electoral.model.Role;
import org.kenya.electoral.model.User;
import org.kenya.electoral.model.Voter;
import org.kenya.electoral.repository.DataStore;
import org.kenya.electoral.security.PasswordSecurity;
import org.kenya.electoral.security.SessionManager;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Service managing user authentication, login security, and session lifecycles.
 */
public class AuthService {

    private final DataStore dataStore;
    private final AuditLedgerService auditService;
    private final KevieAnomalyService kevieService;

    public AuthService(DataStore dataStore, AuditLedgerService auditService, KevieAnomalyService kevieService) {
        this.dataStore = dataStore;
        this.auditService = auditService;
        this.kevieService = kevieService;
    }

    /**
     * Authenticates a user with username and password, returning an active session token.
     */
    public Map<String, Object> login(String username, String password, String ipAddress) {
        Map<String, Object> response = new LinkedHashMap<>();

        if (username == null || password == null) {
            response.put("success", false);
            response.put("message", "Username and password are required.");
            return response;
        }

        User user = dataStore.getUserByUsername(username.trim());
        if (user == null || !PasswordSecurity.verifyPassword(password, user.getSalt(), user.getPasswordHash())) {
            kevieService.recordFailedLogin(username, ipAddress);
            auditService.log("LOGIN_FAILED", username, "UNKNOWN",
                    "Failed authentication attempt for username: " + username, ipAddress, "BLOCKED");

            response.put("success", false);
            response.put("message", "Invalid username or password credentials.");
            return response;
        }

        if (!user.isActive()) {
            response.put("success", false);
            response.put("message", "This user account is currently deactivated or suspended.");
            return response;
        }

        // Authentication Success
        user.setLastLogin(System.currentTimeMillis());
        SessionManager.Session session = SessionManager.createSession(user);

        auditService.log("LOGIN_SUCCESS", user.getUsername(), user.getRole().name(),
                "User logged in successfully (Role: " + user.getRole().name() + ")", ipAddress, "SUCCESS");

        response.put("success", true);
        response.put("token", session.getToken());
        response.put("username", user.getUsername());
        response.put("role", user.getRole().name());
        response.put("roleDescription", user.getRole().getDescription());

        // If voter, include linked voter details
        if (user.getRole() == Role.VOTER) {
            Voter voter = dataStore.getVoterByUserId(user.getId());
            if (voter != null) {
                Map<String, Object> voterInfo = new LinkedHashMap<>();
                voterInfo.put("voterNumber", voter.getVoterNumber());
                voterInfo.put("fullName", voter.getFullName());
                voterInfo.put("nationalId", voter.getNationalId());
                voterInfo.put("classification", voter.getClassification());
                voterInfo.put("status", voter.getStatus());
                voterInfo.put("isEligible", voter.isEligible());
                voterInfo.put("votedElections", voter.getVotedElectionIds());
                response.put("voter", voterInfo);
            }
        }

        response.put("message", "Authentication successful.");
        return response;
    }

    /**
     * Validates an active session token and returns the current user profile.
     */
    public Map<String, Object> getSessionInfo(String token) {
        Map<String, Object> response = new LinkedHashMap<>();
        SessionManager.Session session = SessionManager.getSession(token);
        if (session == null) {
            response.put("authenticated", false);
            response.put("message", "Session has expired or is invalid.");
            return response;
        }

        User user = dataStore.getUserById(session.getUserId());
        response.put("authenticated", true);
        response.put("username", session.getUsername());
        response.put("role", session.getRole().name());
        response.put("roleDescription", session.getRole().getDescription());

        if (session.getRole() == Role.VOTER && user != null) {
            Voter voter = dataStore.getVoterByUserId(user.getId());
            if (voter != null) {
                Map<String, Object> voterInfo = new LinkedHashMap<>();
                voterInfo.put("voterNumber", voter.getVoterNumber());
                voterInfo.put("fullName", voter.getFullName());
                voterInfo.put("nationalId", voter.getNationalId());
                voterInfo.put("classification", voter.getClassification());
                voterInfo.put("status", voter.getStatus());
                voterInfo.put("isEligible", voter.isEligible());
                voterInfo.put("votedElections", voter.getVotedElectionIds());
                response.put("voter", voterInfo);
            }
        }
        return response;
    }

    /**
     * Terminates an active session.
     */
    public void logout(String token) {
        SessionManager.invalidate(token);
    }
}
