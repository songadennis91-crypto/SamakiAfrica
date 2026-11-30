package africa.samaki.marketplace.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_wallet_transactions", indexes = {
    @Index(name = "idx_user_wallet_user", columnList = "user_id"),
    @Index(name = "idx_user_wallet_time", columnList = "createdAt")
})
public class UserWalletTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false, length = 40)
    private String transactionType; // SALE_EARNING, COMMISSION_DEDUCTION, PURCHASE_PAYMENT, SUBSCRIPTION_PAYMENT, DELIVERY_EARNING, DELIVERY_FEE, REFUND

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount; // Positive value

    @Column(nullable = false)
    private boolean isCredit; // true = incoming funds/earning, false = deduction/expense

    @Column(nullable = false, length = 10)
    private String currency = "KES";

    @Column(nullable = false, length = 80)
    private String referenceCode;

    @Column(nullable = false, length = 80)
    private String receiptNumber;

    @Column(nullable = false, length = 500)
    private String description;

    private Long orderId;

    private LocalDateTime createdAt = LocalDateTime.now();

    public UserWalletTransaction() {}

    public UserWalletTransaction(User user, String transactionType, BigDecimal amount, boolean isCredit,
                                 String currency, String referenceCode, String receiptNumber,
                                 String description, Long orderId) {
        this.user = user;
        this.transactionType = transactionType;
        this.amount = amount;
        this.isCredit = isCredit;
        this.currency = currency != null ? currency : "KES";
        this.referenceCode = referenceCode;
        this.receiptNumber = receiptNumber;
        this.description = description;
        this.orderId = orderId;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getTransactionType() { return transactionType; }
    public void setTransactionType(String transactionType) { this.transactionType = transactionType; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public boolean isCredit() { return isCredit; }
    public void setCredit(boolean credit) { isCredit = credit; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getReferenceCode() { return referenceCode; }
    public void setReferenceCode(String referenceCode) { this.referenceCode = referenceCode; }

    public String getReceiptNumber() { return receiptNumber; }
    public void setReceiptNumber(String receiptNumber) { this.receiptNumber = receiptNumber; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
