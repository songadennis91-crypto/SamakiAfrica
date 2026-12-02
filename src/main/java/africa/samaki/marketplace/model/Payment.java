package africa.samaki.marketplace.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments", indexes = {
    @Index(name = "idx_payment_ref", columnList = "transactionReference", unique = true),
    @Index(name = "idx_payment_idempotency", columnList = "idempotencyKey", unique = true),
    @Index(name = "idx_payment_payer", columnList = "payer_id")
})
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String transactionReference;

    @Column(unique = true, length = 100)
    private String idempotencyKey;

    @ManyToOne(optional = false)
    @JoinColumn(name = "payer_id", nullable = false)
    private User payer;

    @ManyToOne
    @JoinColumn(name = "order_id")
    private Order order;

    @ManyToOne
    @JoinColumn(name = "listing_id")
    private Listing listing;

    @Column(nullable = false, length = 40)
    private String paymentType; // ORDER_PAYMENT, SUBSCRIPTION, PROMOTION_BOOST

    @Column(length = 80)
    private String planCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private PaymentProvider provider = PaymentProvider.MPESA_DARAJA;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus status = PaymentStatus.INITIATED;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(precision = 12, scale = 2)
    private BigDecimal processingFee = BigDecimal.ZERO;

    @Column(nullable = false, length = 10)
    private String currency = "KES";

    @Column(nullable = false, length = 80)
    private String country = "Kenya";

    // Masked phone number only (never store PINs or card secrets)
    @Column(length = 30)
    private String maskedPhone;

    @Column(length = 120)
    private String checkoutRequestId; // Daraja CheckoutRequestID / provider checkout ref

    @Column(length = 120)
    private String providerReceipt; // M-PESA Receipt e.g. UBA1234XYZ

    @Column(length = 500)
    private String statusMessage;

    @Column(nullable = false)
    private boolean reconciled = false;

    private LocalDateTime initiatedAt = LocalDateTime.now();
    private LocalDateTime confirmedAt;

    public Payment() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTransactionReference() { return transactionReference; }
    public void setTransactionReference(String transactionReference) { this.transactionReference = transactionReference; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }

    public User getPayer() { return payer; }
    public void setPayer(User payer) { this.payer = payer; }

    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }

    public Listing getListing() { return listing; }
    public void setListing(Listing listing) { this.listing = listing; }

    public String getPaymentType() { return paymentType; }
    public void setPaymentType(String paymentType) { this.paymentType = paymentType; }

    public String getPlanCode() { return planCode; }
    public void setPlanCode(String planCode) { this.planCode = planCode; }

    public PaymentProvider getProvider() { return provider; }
    public void setProvider(PaymentProvider provider) { this.provider = provider; }

    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public BigDecimal getProcessingFee() { return processingFee != null ? processingFee : BigDecimal.ZERO; }
    public void setProcessingFee(BigDecimal processingFee) { this.processingFee = processingFee; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getMaskedPhone() { return maskedPhone; }
    public void setMaskedPhone(String maskedPhone) { this.maskedPhone = maskedPhone; }

    public String getCheckoutRequestId() { return checkoutRequestId; }
    public void setCheckoutRequestId(String checkoutRequestId) { this.checkoutRequestId = checkoutRequestId; }

    public String getProviderReceipt() { return providerReceipt; }
    public void setProviderReceipt(String providerReceipt) { this.providerReceipt = providerReceipt; }

    public String getStatusMessage() { return statusMessage; }
    public void setStatusMessage(String statusMessage) { this.statusMessage = statusMessage; }

    public boolean isReconciled() { return reconciled; }
    public void setReconciled(boolean reconciled) { this.reconciled = reconciled; }

    public LocalDateTime getInitiatedAt() { return initiatedAt; }
    public void setInitiatedAt(LocalDateTime initiatedAt) { this.initiatedAt = initiatedAt; }

    public LocalDateTime getConfirmedAt() { return confirmedAt; }
    public void setConfirmedAt(LocalDateTime confirmedAt) { this.confirmedAt = confirmedAt; }
}
