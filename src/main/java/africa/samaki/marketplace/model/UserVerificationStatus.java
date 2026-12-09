package africa.samaki.marketplace.model;

public enum UserVerificationStatus {
    UNVERIFIED("Unverified"),
    PENDING_REVIEW("Pending Admin Review"),
    VERIFIED("Verified"),
    REJECTED("Verification Declined");

    private final String displayName;

    UserVerificationStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
