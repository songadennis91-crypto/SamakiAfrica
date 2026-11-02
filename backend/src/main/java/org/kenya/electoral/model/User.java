package org.kenya.electoral.model;

/**
 * Represents an authenticated user in the electoral platform.
 */
public class User {
    private long id;
    private String username;
    private String passwordHash;
    private String salt;
    private Role role;
    private String email;
    private String phone;
    private boolean active;
    private long createdAt;
    private long lastLogin;

    public User() {
        this.active = true;
        this.createdAt = System.currentTimeMillis();
    }

    public User(long id, String username, String passwordHash, String salt, Role role, String email, String phone) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.role = role != null ? role : Role.VOTER;
        this.email = email != null ? email : "";
        this.phone = phone != null ? phone : "";
        this.active = true;
        this.createdAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getSalt() { return salt; }
    public void setSalt(String salt) { this.salt = salt; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getLastLogin() { return lastLogin; }
    public void setLastLogin(long lastLogin) { this.lastLogin = lastLogin; }
}
