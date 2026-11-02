package org.kenya.electoral.security;

import org.kenya.electoral.model.Role;
import org.kenya.electoral.model.User;
import org.kenya.electoral.util.CryptoUtil;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages active user authentication sessions and RBAC tokens.
 */
public class SessionManager {

    public static class Session {
        private final String token;
        private final long userId;
        private final String username;
        private final Role role;
        private final long createdAt;
        private volatile long lastAccessed;

        public Session(String token, long userId, String username, Role role) {
            this.token = token;
            this.userId = userId;
            this.username = username;
            this.role = role;
            this.createdAt = System.currentTimeMillis();
            this.lastAccessed = System.currentTimeMillis();
        }

        public String getToken() { return token; }
        public long getUserId() { return userId; }
        public String getUsername() { return username; }
        public Role getRole() { return role; }
        public long getCreatedAt() { return createdAt; }
        public long getLastAccessed() { return lastAccessed; }
        public void touch() { this.lastAccessed = System.currentTimeMillis(); }

        public boolean isExpired(long maxAgeMillis) {
            return (System.currentTimeMillis() - lastAccessed) > maxAgeMillis;
        }
    }

    private static final Map<String, Session> ACTIVE_SESSIONS = new ConcurrentHashMap<>();
    private static final long SESSION_TIMEOUT_MS = 8 * 60 * 60 * 1000L; // 8 hours

    /**
     * Creates and registers a new authenticated session for a user.
     */
    public static Session createSession(User user) {
        String token = CryptoUtil.generateSessionToken();
        Session session = new Session(token, user.getId(), user.getUsername(), user.getRole());
        ACTIVE_SESSIONS.put(token, session);
        return session;
    }

    /**
     * Retrieves an active session by token, touching lastAccessed timestamp.
     */
    public static Session getSession(String token) {
        if (token == null || token.trim().isEmpty()) return null;
        Session session = ACTIVE_SESSIONS.get(token.trim());
        if (session == null) return null;
        if (session.isExpired(SESSION_TIMEOUT_MS)) {
            ACTIVE_SESSIONS.remove(token.trim());
            return null;
        }
        session.touch();
        return session;
    }

    /**
     * Invalidates an existing session (Logout).
     */
    public static void invalidate(String token) {
        if (token != null) {
            ACTIVE_SESSIONS.remove(token.trim());
        }
    }

    /**
     * Checks if session has specific required role or SYSTEM_ADMINISTRATOR.
     */
    public static boolean hasRole(Session session, Role requiredRole) {
        if (session == null) return false;
        if (session.getRole() == Role.SYSTEM_ADMINISTRATOR) return true;
        return session.getRole() == requiredRole;
    }
}
