package africa.samaki.marketplace.model;

import java.math.BigDecimal;

public enum SellerTier {
    SMALL_SCALE("Ordinary / Small-scale Fish Seller", new BigDecimal("1.00")),
    MIDDLE_LEVEL("Middle-level Fish Seller", new BigDecimal("2.50")),
    WHOLESALE_LARGE("Wholesale / Large Fish Seller", new BigDecimal("3.00"));

    private final String displayName;
    private final BigDecimal defaultCommissionRate;

    SellerTier(String displayName, BigDecimal defaultCommissionRate) {
        this.displayName = displayName;
        this.defaultCommissionRate = defaultCommissionRate;
    }

    public String getDisplayName() {
        return displayName;
    }

    public BigDecimal getDefaultCommissionRate() {
        return defaultCommissionRate;
    }
}
