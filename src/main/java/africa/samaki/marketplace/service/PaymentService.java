package africa.samaki.marketplace.service;

import africa.samaki.marketplace.model.*;
import africa.samaki.marketplace.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final SubscriptionPackageRepository subscriptionPackageRepository;
    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final RefundRepository refundRepository;
    private final PayoutRepository payoutRepository;
    private final WalletService walletService;
    private final FinancialControlService financialControlService;
    private final DarajaMpesaService darajaMpesaService;
    private final NotificationService notificationService;
    private final SecureRandom random = new SecureRandom();

    @Value("${payments.live-enabled:false}")
    private boolean livePaymentsEnabled;

    @Value("${mpesa.daraja.environment:sandbox}")
    private String darajaEnvironment;

    @Value("${mpesa.daraja.shortcode:174379}")
    private String darajaShortcode;

    public PaymentService(PaymentRepository paymentRepository,
                          OrderRepository orderRepository,
                          SubscriptionPackageRepository subscriptionPackageRepository,
                          UserRepository userRepository,
                          ListingRepository listingRepository,
                          RefundRepository refundRepository,
                          PayoutRepository payoutRepository,
                          WalletService walletService,
                          FinancialControlService financialControlService,
                          DarajaMpesaService darajaMpesaService,
                          NotificationService notificationService) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.subscriptionPackageRepository = subscriptionPackageRepository;
        this.userRepository = userRepository;
        this.listingRepository = listingRepository;
        this.refundRepository = refundRepository;
        this.payoutRepository = payoutRepository;
        this.walletService = walletService;
        this.financialControlService = financialControlService;
        this.darajaMpesaService = darajaMpesaService;
        this.notificationService = notificationService;
    }

    public boolean isLivePaymentsEnabled() {
        return livePaymentsEnabled;
    }

    public String getDarajaEnvironment() {
        return darajaEnvironment;
    }

    /**
     * Initiates a payment for an order using M-PESA Daraja (Sandbox) or regional mobile money.
     * Never stores PINs or card credentials.
     */
    @Transactional
    public Payment initiateOrderPayment(User buyer, Long orderId, PaymentProvider provider, String phone) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));

        if (!order.getBuyer().getId().equals(buyer.getId())) {
            throw new SecurityException("Not authorized to pay for this order.");
        }
        if (order.isPaymentConfirmed()) {
            throw new IllegalStateException("Order #" + orderId + " is already paid.");
        }
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.DECLINED) {
            throw new IllegalStateException("Cannot pay for a cancelled or declined order.");
        }

        Payment payment = new Payment();
        payment.setTransactionReference(generateRef("PAY-ORD"));
        payment.setIdempotencyKey("IDEMP-" + UUID.randomUUID());
        payment.setPayer(buyer);
        payment.setOrder(order);
        payment.setPaymentType("ORDER_PAYMENT");
        payment.setProvider(provider != null ? provider : PaymentProvider.MPESA_DARAJA);
        payment.setStatus(PaymentStatus.PENDING_CONFIRMATION);
        payment.setAmount(order.getTotalPrice());
        payment.setProcessingFee(calculateProcessingFee(order.getTotalPrice()));
        payment.setCurrency(order.getListing().getCurrency() != null ? order.getListing().getCurrency() : "KES");
        payment.setCountry(order.getListing().getCountry() != null ? order.getListing().getCountry() : "Kenya");
        payment.setMaskedPhone(maskPhone(phone != null && !phone.isBlank() ? phone : buyer.getPhone()));
        payment.setCheckoutRequestId("ws_CO_" + System.currentTimeMillis() + "_" + (100 + random.nextInt(900)));
        payment.setStatusMessage("STK Push / Payment request initiated in " + darajaEnvironment.toUpperCase() + " mode.");

        dispatchDarajaStkIfLive(payment, phone != null && !phone.isBlank() ? phone : buyer.getPhone());

        order.setStatus(OrderStatus.PAYMENT_PENDING);
        order.setPaymentReference(payment.getTransactionReference());
        orderRepository.save(order);

        return paymentRepository.save(payment);
    }

    /**
     * Initiates an explicit, user-authorized subscription payment.
     */
    @Transactional
    public Payment initiateSubscriptionPayment(User user, String planCode, PaymentProvider provider, String phone) {
        if (user.isExemptFromFees()) {
            throw new IllegalStateException("Platform Owner and Administrators are exempt from subscription fees.");
        }

        SubscriptionPackage pkg = subscriptionPackageRepository.findByCode(planCode)
                .orElseThrow(() -> new IllegalArgumentException("Subscription plan not found: " + planCode));

        BigDecimal amount = pkg.getEffectiveMonthlyPrice();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            // Free plan activates directly without payment gateway
            user.setActiveSubscriptionPlan(pkg.getName());
            user.setSubscribedUntil(LocalDateTime.now().plusMonths(1));
            userRepository.save(user);

            Payment freePay = new Payment();
            freePay.setTransactionReference(generateRef("PAY-FREE"));
            freePay.setIdempotencyKey("FREE-" + UUID.randomUUID());
            freePay.setPayer(user);
            freePay.setPaymentType("SUBSCRIPTION");
            freePay.setPlanCode(pkg.getCode());
            freePay.setProvider(PaymentProvider.SANDBOX_SIMULATOR);
            freePay.setStatus(PaymentStatus.SUCCESSFUL);
            freePay.setAmount(BigDecimal.ZERO);
            freePay.setCurrency(pkg.getCurrency());
            freePay.setCountry(user.getCountry() != null ? user.getCountry() : "Kenya");
            freePay.setConfirmedAt(LocalDateTime.now());
            freePay.setStatusMessage("Free starter plan activated.");
            return paymentRepository.save(freePay);
        }

        Payment payment = new Payment();
        payment.setTransactionReference(generateRef("PAY-SUB"));
        payment.setIdempotencyKey("IDEMP-" + UUID.randomUUID());
        payment.setPayer(user);
        payment.setPaymentType("SUBSCRIPTION");
        payment.setPlanCode(pkg.getCode());
        payment.setProvider(provider != null ? provider : PaymentProvider.MPESA_DARAJA);
        payment.setStatus(PaymentStatus.PENDING_CONFIRMATION);
        payment.setAmount(amount);
        payment.setProcessingFee(calculateProcessingFee(amount));
        payment.setCurrency(pkg.getCurrency() != null ? pkg.getCurrency() : "KES");
        payment.setCountry(user.getCountry() != null ? user.getCountry() : "Kenya");
        payment.setMaskedPhone(maskPhone(phone != null && !phone.isBlank() ? phone : user.getPhone()));
        payment.setCheckoutRequestId("ws_SUB_" + System.currentTimeMillis() + "_" + (100 + random.nextInt(900)));
        payment.setStatusMessage("Awaiting user authorization for " + pkg.getName());

        dispatchDarajaStkIfLive(payment, phone != null && !phone.isBlank() ? phone : user.getPhone());

        return paymentRepository.save(payment);
    }

    /**
     * Initiates a featured listing promotion payment.
     */
    @Transactional
    public Payment initiatePromotionPayment(User seller, Long listingId, PaymentProvider provider, String phone) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new IllegalArgumentException("Listing not found: " + listingId));
        if (!listing.getFisher().getId().equals(seller.getId()) && !seller.isAdmin()) {
            throw new SecurityException("Not authorized to promote this listing.");
        }

        BigDecimal promoAmount = financialControlService.getFeeByKey("FEATURED_LISTING_FEE")
                .map(PlatformFeeSetting::getAmount)
                .orElse(new BigDecimal("350.00"));

        Payment payment = new Payment();
        payment.setTransactionReference(generateRef("PAY-PRO"));
        payment.setIdempotencyKey("IDEMP-" + UUID.randomUUID());
        payment.setPayer(seller);
        payment.setListing(listing);
        payment.setPaymentType("PROMOTION_BOOST");
        payment.setProvider(provider != null ? provider : PaymentProvider.MPESA_DARAJA);
        payment.setStatus(PaymentStatus.PENDING_CONFIRMATION);
        payment.setAmount(promoAmount);
        payment.setProcessingFee(calculateProcessingFee(promoAmount));
        payment.setCurrency("KES");
        payment.setCountry(listing.getCountry() != null ? listing.getCountry() : "Kenya");
        payment.setMaskedPhone(maskPhone(phone != null && !phone.isBlank() ? phone : seller.getPhone()));
        payment.setCheckoutRequestId("ws_PRO_" + System.currentTimeMillis() + "_" + (100 + random.nextInt(900)));
        payment.setStatusMessage("Featured Catch Boost initiation (" + darajaEnvironment.toUpperCase() + ")");

        dispatchDarajaStkIfLive(payment, phone != null && !phone.isBlank() ? phone : seller.getPhone());

        return paymentRepository.save(payment);
    }

    /**
     * Verified Payment Callback Handler with strict Duplicate Callback Protection (Idempotency).
     */
    @Transactional
    public Payment processPaymentCallback(String transactionReference,
                                          boolean success,
                                          String providerReceipt,
                                          String failureReason) {
        Payment payment = paymentRepository.findByTransactionReference(transactionReference)
                .orElseThrow(() -> new IllegalArgumentException("Unknown transaction reference: " + transactionReference));

        // Duplicate callback protection: if already terminal, return idempotently without re-applying side effects
        if (payment.getStatus() == PaymentStatus.SUCCESSFUL || payment.getStatus() == PaymentStatus.REFUNDED) {
            return payment;
        }

        if (!success) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setStatusMessage(failureReason != null && !failureReason.isBlank() ? failureReason : "Payment declined or timed out.");
            Payment savedFailed = paymentRepository.save(payment);
            notificationService.notify(payment.getPayer(), "PAYMENT",
                    "Payment Failed (" + payment.getTransactionReference() + ")",
                    savedFailed.getStatusMessage(),
                    "/payments/checkout/" + payment.getTransactionReference());
            return savedFailed;
        }

        payment.setStatus(PaymentStatus.SUCCESSFUL);
        payment.setProviderReceipt(providerReceipt != null && !providerReceipt.isBlank()
                ? providerReceipt
                : "SBX" + (100000 + random.nextInt(899999)));
        payment.setConfirmedAt(LocalDateTime.now());
        payment.setStatusMessage("Confirmed via " + payment.getProvider().getDisplayName());
        paymentRepository.save(payment);

        notificationService.notify(payment.getPayer(), "PAYMENT",
                "Payment Confirmed (" + payment.getProviderReceipt() + ")",
                "Amount: " + payment.getAmount() + " " + payment.getCurrency() + " · Ref: " + payment.getTransactionReference(),
                "/my-wallet");

        // Apply post-payment side effects once
        switch (payment.getPaymentType()) {
            case "ORDER_PAYMENT" -> {
                Order order = payment.getOrder();
                if (order != null && !order.isPaymentConfirmed()) {
                    order.setPaymentConfirmed(true);
                    order.setPaymentReference(payment.getTransactionReference());
                    if (order.getStatus() == OrderStatus.PENDING
                            || order.getStatus() == OrderStatus.ACCEPTED
                            || order.getStatus() == OrderStatus.PAYMENT_PENDING) {
                        order.setStatus(OrderStatus.PAYMENT_CONFIRMED);
                    }
                    orderRepository.save(order);
                    notificationService.notify(order.getListing().getFisher(), "PAYMENT",
                            "Order #" + order.getId() + " Payment Confirmed",
                            "Buyer payment (" + payment.getAmount() + " " + payment.getCurrency() + ") confirmed. Prepare catch for handover.",
                            "/fisher/orders");
                }
            }
            case "SUBSCRIPTION" -> {
                User user = payment.getPayer();
                SubscriptionPackage pkg = subscriptionPackageRepository.findByCode(payment.getPlanCode()).orElse(null);
                String planName = pkg != null ? pkg.getName() : payment.getPlanCode();
                user.setActiveSubscriptionPlan(planName);
                LocalDateTime currentExpiry = user.getSubscribedUntil();
                if (currentExpiry != null && currentExpiry.isAfter(LocalDateTime.now())) {
                    user.setSubscribedUntil(currentExpiry.plusMonths(1));
                } else {
                    user.setSubscribedUntil(LocalDateTime.now().plusMonths(1));
                }
                userRepository.save(user);
                walletService.recordSubscriptionPayment(user, planName, payment.getAmount(), payment.getCurrency());
            }
            case "PROMOTION_BOOST" -> {
                Listing listing = payment.getListing();
                if (listing != null) {
                    listing.setFeatured(true);
                    listingRepository.save(listing);
                    walletService.recordPromotionPayment(payment.getPayer(), listing.getFishType(), payment.getAmount(), payment.getCurrency());
                }
            }
        }

        return payment;
    }

    @Transactional
    public Payment reconcilePayment(Long paymentId, String adminEmail) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentId));
        payment.setReconciled(true);
        payment.setStatusMessage((payment.getStatusMessage() != null ? payment.getStatusMessage() + " | " : "")
                + "Reconciled by " + adminEmail);
        financialControlService.logAudit("RECONCILIATION", payment.getTransactionReference(),
                "RECONCILE", "reconciled=false", "reconciled=true",
                "Payment reconciled in Financial Control", adminEmail, payment.getCountry());
        return paymentRepository.save(payment);
    }

    @Transactional
    public Refund issueRefund(Long paymentId, String reason, String adminEmail) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentId));
        if (payment.getStatus() != PaymentStatus.SUCCESSFUL) {
            throw new IllegalStateException("Only successful payments can be refunded.");
        }

        Refund refund = new Refund();
        refund.setPayment(payment);
        refund.setOrder(payment.getOrder());
        refund.setRecipient(payment.getPayer());
        refund.setAmount(payment.getAmount());
        refund.setCurrency(payment.getCurrency());
        refund.setRefundReference(generateRef("REF"));
        refund.setReason(reason != null && !reason.isBlank() ? reason : "Authorized refund");
        refund.setStatus("PROCESSED");
        refund.setApprovedBy(adminEmail);
        refund.setProcessedAt(LocalDateTime.now());
        Refund savedRefund = refundRepository.save(refund);

        payment.setStatus(PaymentStatus.REFUNDED);
        paymentRepository.save(payment);

        if (payment.getOrder() != null) {
            Order order = payment.getOrder();
            order.setStatus(OrderStatus.REFUNDED);
            orderRepository.save(order);
        }

        walletService.recordRefundCredit(payment.getPayer(), savedRefund);
        financialControlService.logAudit("REFUND", savedRefund.getRefundReference(),
                "ISSUE_REFUND", payment.getTransactionReference(), savedRefund.getAmount() + " " + savedRefund.getCurrency(),
                refund.getReason(), adminEmail, payment.getCountry());

        return savedRefund;
    }

    @Transactional
    public Payout recordSupplierPayout(Long orderId, String channel, String externalRef, String adminEmail) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new IllegalStateException("Supplier payout is only authorized after order completion.");
        }
        Optional<Payout> existing = payoutRepository.findByOrder(order);
        if (existing.isPresent()) {
            return existing.get();
        }

        Payout payout = new Payout();
        payout.setOrder(order);
        payout.setSupplier(order.getListing().getFisher());
        payout.setNetAmount(order.getSupplierNetAmount());
        payout.setCurrency(order.getListing().getCurrency() != null ? order.getListing().getCurrency() : "KES");
        payout.setPayoutReference(generateRef("POUT"));
        payout.setChannel(channel != null && !channel.isBlank() ? channel : "MPESA_B2C");
        payout.setExternalReference(externalRef);
        payout.setStatus("DISBURSED");
        payout.setAuthorizedBy(adminEmail);
        payout.setDisbursedAt(LocalDateTime.now());

        financialControlService.logAudit("PAYOUT", payout.getPayoutReference(),
                "DISBURSE", "Order #" + order.getId(), payout.getNetAmount() + " " + payout.getCurrency(),
                "Supplier net payout disbursed", adminEmail, order.getListing().getCountry());

        return payoutRepository.save(payout);
    }

    public List<Payment> getUserPayments(User user) {
        return paymentRepository.findByPayerOrderByInitiatedAtDesc(user);
    }

    public List<Payment> getAllPayments() {
        return paymentRepository.findAllByOrderByInitiatedAtDesc();
    }

    private void dispatchDarajaStkIfLive(Payment payment, String rawPhone) {
        if (!livePaymentsEnabled || payment.getProvider() != PaymentProvider.MPESA_DARAJA) {
            return;
        }
        if (!darajaMpesaService.isDarajaConfigured()) {
            throw new IllegalStateException("Live M-PESA payments are enabled, but Safaricom Daraja credentials are missing.");
        }
        DarajaMpesaService.StkPushResult stk = darajaMpesaService.initiateStkPush(payment, rawPhone);
        payment.setCheckoutRequestId(stk.checkoutRequestId());
        payment.setStatusMessage(stk.customerMessage());
    }

    @SuppressWarnings("unchecked")
    @Transactional
    public Payment processDarajaStkCallback(java.util.Map<String, Object> body) {
        Object bodyObj = body.get("Body");
        if (!(bodyObj instanceof java.util.Map<?, ?> bodyMap)) {
            throw new IllegalArgumentException("Invalid Daraja callback payload: missing Body.");
        }
        Object stkObj = bodyMap.get("stkCallback");
        if (!(stkObj instanceof java.util.Map<?, ?> stkMap)) {
            throw new IllegalArgumentException("Invalid Daraja callback payload: missing stkCallback.");
        }
        String checkoutRequestId = stkMap.get("CheckoutRequestID") != null ? stkMap.get("CheckoutRequestID").toString() : null;
        if (checkoutRequestId == null || checkoutRequestId.isBlank()) {
            throw new IllegalArgumentException("Missing CheckoutRequestID in Daraja callback.");
        }
        Payment payment = paymentRepository.findByCheckoutRequestId(checkoutRequestId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown CheckoutRequestID: " + checkoutRequestId));

        int resultCode = stkMap.get("ResultCode") instanceof Number n ? n.intValue() : -1;
        String resultDesc = stkMap.get("ResultDesc") != null ? stkMap.get("ResultDesc").toString() : "M-PESA callback received";
        String mpesaReceipt = null;
        Object metaObj = stkMap.get("CallbackMetadata");
        if (metaObj instanceof java.util.Map<?, ?> metaMap && metaMap.get("Item") instanceof java.util.List<?> items) {
            for (Object itemObj : items) {
                if (itemObj instanceof java.util.Map<?, ?> itemMap && "MpesaReceiptNumber".equals(itemMap.get("Name"))) {
                    Object val = itemMap.get("Value");
                    if (val != null) mpesaReceipt = val.toString();
                }
            }
        }
        return processPaymentCallback(payment.getTransactionReference(), resultCode == 0, mpesaReceipt, resultDesc);
    }

    private BigDecimal calculateProcessingFee(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        // Standard sandbox gateway fee estimate (0.5% capped)
        return amount.multiply(new BigDecimal("0.005")).setScale(2, RoundingMode.HALF_UP);
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.isBlank()) return "N/A";
        String clean = phone.trim();
        if (clean.length() <= 6) return "***" + clean;
        return clean.substring(0, 4) + "****" + clean.substring(clean.length() - 3);
    }

    private String generateRef(String prefix) {
        return prefix + "-" + System.currentTimeMillis() % 1000000 + "-" + (100 + random.nextInt(900));
    }
}
