package africa.samaki.marketplace.model;

public enum PaymentProvider {
    MPESA_DARAJA("Safaricom M-PESA Daraja"),
    AIRTEL_MONEY("Airtel Money"),
    MTN_MOMO("MTN Mobile Money"),
    PAYSTACK("Paystack / Bank Card"),
    SANDBOX_SIMULATOR("Sandbox Payment Simulator");

    private final String displayName;

    PaymentProvider(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
