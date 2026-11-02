package org.kenya.electoral.model;

/**
 * Immutable-style cryptographic audit ledger entry.
 * Uses SHA-256 hash chaining to ensure mathematical tamper evidence.
 */
public class AuditLogEntry {
    private long id;
    private long blockIndex;
    private long timestamp;
    private String eventType; // e.g. "VOTER_REGISTRATION", "BALLOT_SUBMISSION", "LOGIN_ATTEMPT"
    private String userId;
    private String role;
    private String actionDescription;
    private String ipAddress;
    private String status; // "SUCCESS", "BLOCKED", "ALERT"
    private String prevHash;
    private String currentHash;

    public AuditLogEntry() {
        this.timestamp = System.currentTimeMillis();
        this.status = "SUCCESS";
    }

    public AuditLogEntry(long id, long blockIndex, long timestamp, String eventType, String userId,
                         String role, String actionDescription, String ipAddress, String status,
                         String prevHash, String currentHash) {
        this.id = id;
        this.blockIndex = blockIndex;
        this.timestamp = timestamp;
        this.eventType = eventType;
        this.userId = userId;
        this.role = role;
        this.actionDescription = actionDescription;
        this.ipAddress = ipAddress;
        this.status = status;
        this.prevHash = prevHash;
        this.currentHash = currentHash;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getBlockIndex() { return blockIndex; }
    public void setBlockIndex(long blockIndex) { this.blockIndex = blockIndex; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getActionDescription() { return actionDescription; }
    public void setActionDescription(String actionDescription) { this.actionDescription = actionDescription; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPrevHash() { return prevHash; }
    public void setPrevHash(String prevHash) { this.prevHash = prevHash; }

    public String getCurrentHash() { return currentHash; }
    public void setCurrentHash(String currentHash) { this.currentHash = currentHash; }
}
