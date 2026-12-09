package africa.samaki.marketplace.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String phone;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    private String country;

    @Column(length = 100)
    private String region;

    @Column(length = 100)
    private String county;

    private Double latitude;

    private Double longitude;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private boolean twoFactorEnabled = false;

    @Column(length = 120)
    private String twoFactorSecret;

    @Column(length = 500)
    private String twoFactorBackupCodes; // Comma-separated backup recovery codes

    private LocalDateTime lastLoginAt;

    private LocalDateTime passwordChangedAt;

    @Enumerated(EnumType.STRING)
    @Column(length = 40)
    private SellerTier sellerTier = SellerTier.SMALL_SCALE;

    @Column(length = 150)
    private String businessName;

    @Column(nullable = false)
    private boolean verifiedSupplier = false;

    @Column(nullable = false)
    private boolean phoneVerified = false;

    @Column(length = 12)
    private String phoneVerificationCode;

    private LocalDateTime phoneVerificationSentAt;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private UserVerificationStatus verificationStatus = UserVerificationStatus.UNVERIFIED;

    @Column(length = 80)
    private String verificationDocType;

    @Column(length = 30)
    private String verificationIdLast4;

    @Column(length = 500)
    private String verificationDocUrl;

    @Column(length = 600)
    private String verificationNotes;

    private LocalDateTime verificationSubmittedAt;
    private LocalDateTime verifiedAt;

    @Column(length = 160)
    private String verifiedBy;

    @Column(nullable = false)
    private int freeIntroTradesLeft = 3;

    private LocalDateTime subscribedUntil;

    @Column(length = 60)
    private String activeSubscriptionPlan;

    @Column(length = 120)
    private String payoutAccount;

    @Column(length = 10)
    private String preferredCurrency = "KES";

    private LocalDateTime createdAt = LocalDateTime.now();

    public User() {}

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getCounty() { return county; }
    public void setCounty(String county) { this.county = county; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public boolean isTwoFactorEnabled() { return twoFactorEnabled; }
    public void setTwoFactorEnabled(boolean twoFactorEnabled) { this.twoFactorEnabled = twoFactorEnabled; }

    public String getTwoFactorSecret() { return twoFactorSecret; }
    public void setTwoFactorSecret(String twoFactorSecret) { this.twoFactorSecret = twoFactorSecret; }

    public String getTwoFactorBackupCodes() { return twoFactorBackupCodes; }
    public void setTwoFactorBackupCodes(String twoFactorBackupCodes) { this.twoFactorBackupCodes = twoFactorBackupCodes; }

    public LocalDateTime getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(LocalDateTime lastLoginAt) { this.lastLoginAt = lastLoginAt; }

    public LocalDateTime getPasswordChangedAt() { return passwordChangedAt; }
    public void setPasswordChangedAt(LocalDateTime passwordChangedAt) { this.passwordChangedAt = passwordChangedAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public SellerTier getSellerTier() { return sellerTier != null ? sellerTier : SellerTier.SMALL_SCALE; }
    public void setSellerTier(SellerTier sellerTier) { this.sellerTier = sellerTier; }

    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }

    public boolean isVerifiedSupplier() {
        return verifiedSupplier || verificationStatus == UserVerificationStatus.VERIFIED;
    }
    public void setVerifiedSupplier(boolean verifiedSupplier) {
        this.verifiedSupplier = verifiedSupplier;
        if (verifiedSupplier) {
            this.verificationStatus = UserVerificationStatus.VERIFIED;
        } else if (this.verificationStatus == UserVerificationStatus.VERIFIED) {
            this.verificationStatus = UserVerificationStatus.UNVERIFIED;
        }
    }

    public boolean isPhoneVerified() { return phoneVerified; }
    public void setPhoneVerified(boolean phoneVerified) { this.phoneVerified = phoneVerified; }

    public String getPhoneVerificationCode() { return phoneVerificationCode; }
    public void setPhoneVerificationCode(String phoneVerificationCode) { this.phoneVerificationCode = phoneVerificationCode; }

    public LocalDateTime getPhoneVerificationSentAt() { return phoneVerificationSentAt; }
    public void setPhoneVerificationSentAt(LocalDateTime phoneVerificationSentAt) { this.phoneVerificationSentAt = phoneVerificationSentAt; }

    public UserVerificationStatus getVerificationStatus() {
        if (verificationStatus != null) return verificationStatus;
        return verifiedSupplier ? UserVerificationStatus.VERIFIED : UserVerificationStatus.UNVERIFIED;
    }
    public void setVerificationStatus(UserVerificationStatus verificationStatus) {
        this.verificationStatus = verificationStatus;
        if (verificationStatus == UserVerificationStatus.VERIFIED) {
            this.verifiedSupplier = true;
        } else if (verificationStatus == UserVerificationStatus.REJECTED || verificationStatus == UserVerificationStatus.UNVERIFIED || verificationStatus == UserVerificationStatus.PENDING_REVIEW) {
            this.verifiedSupplier = false;
        }
    }

    public String getVerificationDocType() { return verificationDocType; }
    public void setVerificationDocType(String verificationDocType) { this.verificationDocType = verificationDocType; }

    public String getVerificationIdLast4() { return verificationIdLast4; }
    public void setVerificationIdLast4(String verificationIdLast4) { this.verificationIdLast4 = verificationIdLast4; }

    public String getVerificationDocUrl() { return verificationDocUrl; }
    public void setVerificationDocUrl(String verificationDocUrl) { this.verificationDocUrl = verificationDocUrl; }

    public String getVerificationNotes() { return verificationNotes; }
    public void setVerificationNotes(String verificationNotes) { this.verificationNotes = verificationNotes; }

    public LocalDateTime getVerificationSubmittedAt() { return verificationSubmittedAt; }
    public void setVerificationSubmittedAt(LocalDateTime verificationSubmittedAt) { this.verificationSubmittedAt = verificationSubmittedAt; }

    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }

    public String getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(String verifiedBy) { this.verifiedBy = verifiedBy; }

    public int getFreeIntroTradesLeft() { return freeIntroTradesLeft; }
    public void setFreeIntroTradesLeft(int freeIntroTradesLeft) { this.freeIntroTradesLeft = freeIntroTradesLeft; }

    public LocalDateTime getSubscribedUntil() { return subscribedUntil; }
    public void setSubscribedUntil(LocalDateTime subscribedUntil) { this.subscribedUntil = subscribedUntil; }

    public String getActiveSubscriptionPlan() { return activeSubscriptionPlan; }
    public void setActiveSubscriptionPlan(String activeSubscriptionPlan) { this.activeSubscriptionPlan = activeSubscriptionPlan; }

    public String getPayoutAccount() { return payoutAccount; }
    public void setPayoutAccount(String payoutAccount) { this.payoutAccount = payoutAccount; }

    public String getPreferredCurrency() { return preferredCurrency != null ? preferredCurrency : "KES"; }
    public void setPreferredCurrency(String preferredCurrency) { this.preferredCurrency = preferredCurrency; }

    public boolean isSubscriptionActive() {
        if (isExemptFromFees()) return true;
        return subscribedUntil != null && subscribedUntil.isAfter(LocalDateTime.now());
    }

    public boolean isOwner() {
        return this.role == Role.OWNER;
    }

    public boolean isSystemDeveloper() {
        return this.role == Role.SYSTEM_DEVELOPER;
    }

    public boolean isAdmin() {
        return this.role == Role.ADMIN || this.role == Role.OWNER || this.role == Role.SYSTEM_DEVELOPER;
    }

    public boolean isSeller() {
        return this.role == Role.FISHER;
    }

    public boolean isBuyer() {
        return this.role == Role.BUYER;
    }

    public boolean isMiddleman() {
        return this.role == Role.MIDDLEMAN;
    }

    public boolean isRider() {
        return this.role == Role.RIDER;
    }

    // System owner and admins are completely exempt from registration fees, subscriptions and commissions
    public boolean isExemptFromFees() {
        return this.role == Role.OWNER || this.role == Role.ADMIN || this.role == Role.SYSTEM_DEVELOPER;
    }
}
