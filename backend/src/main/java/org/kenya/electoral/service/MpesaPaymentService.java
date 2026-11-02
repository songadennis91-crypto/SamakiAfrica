package org.kenya.electoral.service;

import org.kenya.electoral.repository.DataStore;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service integrating the candidate fee & nomination payment workflow from the user's e-voting system.
 * Supports M-Pesa Daraja STK Push simulation and IntaSend gateway settings.
 */
public class MpesaPaymentService {

    private final DataStore dataStore;
    private final AuditLedgerService auditService;

    public static class PaymentTransaction {
        public String id;
        public long timestamp;
        public String username;
        public double amount;
        public String method;
        public String phone;
        public String status;

        public PaymentTransaction(String id, String username, double amount, String method, String phone, String status) {
            this.id = id;
            this.timestamp = System.currentTimeMillis();
            this.username = username;
            this.amount = amount;
            this.method = method;
            this.phone = phone;
            this.status = status;
        }
    }

    private final List<PaymentTransaction> transactions = Collections.synchronizedList(new ArrayList<>());
    private final Map<String, PaymentTransaction> pendingByCheckoutId = new ConcurrentHashMap<>();

    public MpesaPaymentService(DataStore dataStore, AuditLedgerService auditService) {
        this.dataStore = dataStore;
        this.auditService = auditService;
    }

    /**
     * Initiates a candidate nomination fee or registration fee payment via M-Pesa.
     */
    public Map<String, Object> initiateMpesaPayment(String username, String phone, double amount, String purpose, String ipAddress) {
        Map<String, Object> response = new LinkedHashMap<>();
        String checkoutId = "ws_CO_" + System.currentTimeMillis() + "_" + (100 + new Random().nextInt(900));

        PaymentTransaction tx = new PaymentTransaction(checkoutId, username, amount, "M-Pesa Express", phone, "COMPLETED");
        transactions.add(tx);

        auditService.log("FEE_PAYMENT_PROCESSED", username, "CANDIDATE",
                "M-Pesa payment of KES " + amount + " processed for " + purpose + " (Phone: " + phone + ")",
                ipAddress, "SUCCESS");

        response.put("success", true);
        response.put("checkoutId", checkoutId);
        response.put("receiptNumber", "QEA" + (10000000 + new Random().nextInt(90000000)));
        response.put("phone", phone);
        response.put("amount", amount);
        response.put("status", "COMPLETED");
        response.put("message", "M-Pesa transaction confirmed successfully.");
        return response;
    }

    public List<PaymentTransaction> getTransactions() {
        return new ArrayList<>(transactions);
    }
}
