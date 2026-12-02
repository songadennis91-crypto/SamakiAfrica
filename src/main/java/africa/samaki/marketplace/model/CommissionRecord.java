package africa.samaki.marketplace.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "commissions", uniqueConstraints = {
    @UniqueConstraint(name = "uk_commission_order", columnNames = {"order_id"})
})
public class CommissionRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order;

    @ManyToOne(optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private User supplier;

    @Column(nullable = false, length = 40)
    private String supplierTierApplied;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal grossAmount;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal ratePercentage;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal commissionAmount;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal supplierNetAmount;

    @Column(nullable = false, length = 10)
    private String currency = "KES";

    @Column(nullable = false, length = 80)
    private String country = "Kenya";

    @Column(nullable = false)
    private boolean promoWaived = false;

    @Column(nullable = false)
    private boolean ownerExempt = false;

    @Column(nullable = false, length = 30)
    private String status = "RECOGNIZED"; // RECOGNIZED, WAIVED_PROMO, OWNER_EXEMPT, REVERSED

    private LocalDateTime recognizedAt = LocalDateTime.now();

    public CommissionRecord() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }

    public User getSupplier() { return supplier; }
    public void setSupplier(User supplier) { this.supplier = supplier; }

    public String getSupplierTierApplied() { return supplierTierApplied; }
    public void setSupplierTierApplied(String supplierTierApplied) { this.supplierTierApplied = supplierTierApplied; }

    public BigDecimal getGrossAmount() { return grossAmount; }
    public void setGrossAmount(BigDecimal grossAmount) { this.grossAmount = grossAmount; }

    public BigDecimal getRatePercentage() { return ratePercentage; }
    public void setRatePercentage(BigDecimal ratePercentage) { this.ratePercentage = ratePercentage; }

    public BigDecimal getCommissionAmount() { return commissionAmount; }
    public void setCommissionAmount(BigDecimal commissionAmount) { this.commissionAmount = commissionAmount; }

    public BigDecimal getSupplierNetAmount() { return supplierNetAmount; }
    public void setSupplierNetAmount(BigDecimal supplierNetAmount) { this.supplierNetAmount = supplierNetAmount; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public boolean isPromoWaived() { return promoWaived; }
    public void setPromoWaived(boolean promoWaived) { this.promoWaived = promoWaived; }

    public boolean isOwnerExempt() { return ownerExempt; }
    public void setOwnerExempt(boolean ownerExempt) { this.ownerExempt = ownerExempt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getRecognizedAt() { return recognizedAt; }
    public void setRecognizedAt(LocalDateTime recognizedAt) { this.recognizedAt = recognizedAt; }
}
