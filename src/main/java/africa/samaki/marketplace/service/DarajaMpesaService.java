package africa.samaki.marketplace.service;

import africa.samaki.marketplace.model.Payment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static java.util.Map.entry;

/**
 * Server-side Safaricom M-PESA Daraja API integration service.
 * Credentials are read exclusively from environment variables / server properties and never exposed to the client.
 */
@Service
public class DarajaMpesaService {

    private static final DateTimeFormatter TIMESTAMP_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Value("${payments.live-enabled:false}")
    private boolean livePaymentsEnabled;

    @Value("${mpesa.daraja.environment:sandbox}")
    private String environment;

    @Value("${mpesa.daraja.shortcode:174379}")
    private String shortcode;

    @Value("${mpesa.daraja.transaction-type:CustomerPayBillOnline}")
    private String transactionType;

    @Value("${mpesa.daraja.consumer-key:}")
    private String consumerKey;

    @Value("${mpesa.daraja.consumer-secret:}")
    private String consumerSecret;

    @Value("${mpesa.daraja.passkey:}")
    private String passkey;

    @Value("${mpesa.daraja.callback-url:}")
    private String callbackUrl;

    private final RestClient restClient = RestClient.create();

    public boolean isDarajaConfigured() {
        return !isBlank(consumerKey)
                && !isBlank(consumerSecret)
                && !isBlank(passkey)
                && !isBlank(shortcode)
                && !isBlank(callbackUrl);
    }

    public List<String> getMissingConfigItems() {
        List<String> missing = new ArrayList<>();
        if (!livePaymentsEnabled) missing.add("PAYMENTS_LIVE_ENABLED=true");
        if (isBlank(consumerKey)) missing.add("MPESA_CONSUMER_KEY");
        if (isBlank(consumerSecret)) missing.add("MPESA_CONSUMER_SECRET");
        if (isBlank(passkey)) missing.add("MPESA_PASSKEY");
        if (isBlank(shortcode)) missing.add("MPESA_SHORTCODE");
        if (isBlank(callbackUrl)) missing.add("MPESA_CALLBACK_URL (must be a public https URL)");
        return missing;
    }

    public String getBaseUrl() {
        return "production".equalsIgnoreCase(environment)
                ? "https://api.safaricom.co.ke"
                : "https://sandbox.safaricom.co.ke";
    }

    public String normalizeKenyanMsisdn(String rawPhone) {
        if (rawPhone == null) return "";
        String digits = rawPhone.replaceAll("[^0-9]", "");
        if (digits.startsWith("0") && digits.length() == 10) {
            return "254" + digits.substring(1);
        }
        if (digits.startsWith("7") && digits.length() == 9) {
            return "254" + digits;
        }
        if (digits.startsWith("1") && digits.length() == 9) {
            return "254" + digits;
        }
        return digits;
    }

    public StkPushResult initiateStkPush(Payment payment, String rawPhone) {
        if (!isDarajaConfigured()) {
            throw new IllegalStateException("Safaricom Daraja credentials are not configured on the server.");
        }
        String msisdn = normalizeKenyanMsisdn(rawPhone);
        if (msisdn.length() < 12) {
            throw new IllegalArgumentException("Please enter a valid Safaricom M-PESA phone number.");
        }

        String accessToken = fetchOAuthAccessToken();
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FMT);
        String password = Base64.getEncoder().encodeToString(
                (shortcode.trim() + passkey.trim() + timestamp).getBytes(StandardCharsets.UTF_8)
        );
        int wholeAmount = Math.max(1, payment.getAmount().setScale(0, RoundingMode.HALF_UP).intValue());

        // Map.ofEntries has no 10-pair limit (Map.of does), so it works for 11+ fields.
        Map<String, Object> payload = Map.ofEntries(
                entry("BusinessShortCode", shortcode.trim()),
                entry("Password", password),
                entry("Timestamp", timestamp),
                entry("TransactionType", transactionType),
                entry("Amount", wholeAmount),
                entry("PartyA", msisdn),
                entry("PartyB", shortcode.trim()),
                entry("PhoneNumber", msisdn),
                entry("CallBackURL", callbackUrl.trim()),
                entry("AccountReference", payment.getTransactionReference()),
                entry("TransactionDesc", "FishQuest " + payment.getPaymentType())
        );

        @SuppressWarnings("unchecked")
        Map<String, Object> response = restClient.post()
                .uri(getBaseUrl() + "/mpesa/stkpush/v1/processrequest")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(payload)
                .retrieve()
                .body(Map.class);

        if (response == null) {
            throw new IllegalStateException("Empty response from Safaricom Daraja STK Push.");
        }

        String checkoutRequestId = response.get("CheckoutRequestID") != null
                ? response.get("CheckoutRequestID").toString() : null;
        String responseCode = response.get("ResponseCode") != null
                ? response.get("ResponseCode").toString() : null;
        String customerMessage = response.get("CustomerMessage") != null
                ? response.get("CustomerMessage").toString() : "";

        if (!"0".equals(responseCode) || checkoutRequestId == null) {
            String errMsg = response.get("ResponseDescription") != null
                    ? response.get("ResponseDescription").toString()
                    : "M-PESA STK Push could not be accepted.";
            throw new IllegalStateException(errMsg);
        }

        return new StkPushResult(checkoutRequestId, customerMessage);
    }

    private String fetchOAuthAccessToken() {
        String creds = Base64.getEncoder().encodeToString(
                (consumerKey.trim() + ":" + consumerSecret.trim()).getBytes(StandardCharsets.UTF_8)
        );
        @SuppressWarnings("unchecked")
        Map<String, Object> tokenResp = restClient.get()
                .uri(getBaseUrl() + "/oauth/v1/generate?grant_type=client_credentials")
                .header("Authorization", "Basic " + creds)
                .retrieve()
                .body(Map.class);

        if (tokenResp == null || tokenResp.get("access_token") == null) {
            throw new IllegalStateException("Failed to obtain OAuth access token from Safaricom.");
        }
        return tokenResp.get("access_token").toString();
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    public record StkPushResult(String checkoutRequestId, String customerMessage) {}
}