
package africa.samaki.marketplace.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Listing listing;

    @ManyToOne(optional = false)
    private User buyer;

    @Column(nullable = false)
    private Double quantityKg;

    private BigDecimal totalPrice;

    private boolean deliveryRequired;

    private String deliveryAddress;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status = OrderStatus.PENDING;

    @Column(precision = 12, scale = 2)
    private BigDecimal commissionAmount = BigDecimal.ZERO;

    @Column(precision = 5, scale = 2)
    private BigDecimal commissionRate = BigDecimal.ZERO;

    @Column(precision = 12, scale = 2)
    private BigDecimal supplierNetAmount = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean promoApplied = false;

    @Column(nullable = false)
    private boolean commissionSettled = false;

    @Column(nullable = false)
    private boolean ledgerRecorded = false;

    @Column(nullable = false)
    private boolean paymentConfirmed = false;

    @Column(length = 80)
    private String paymentReference;

    private LocalDateTime dispatchedAt;

    private LocalDateTime deliveredAt;

    private LocalDateTime completedAt;

    @Column(length = 500)
    private String cancellationReason;

    @Column(length = 10)
    private String confirmationPin;

    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public Listing getListing() { return listing; }
    public void setListing(Listing listing) { this.listing = listing; }
    public User getBuyer() { return buyer; }
    public void setBuyer(User buyer) { this.buyer = buyer; }
    public Double getQuantityKg() { return quantityKg; }
    public void setQuantityKg(Double quantityKg) { this.quantityKg = quantityKg; }
    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; }
    public boolean isDeliveryRequired() { return deliveryRequired; }
    public void setDeliveryRequired(boolean deliveryRequired) { this.deliveryRequired = deliveryRequired; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public void setDeliveryAddress(String deliveryAddress) { this.deliveryAddress = deliveryAddress; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }

    public BigDecimal getCommissionAmount() { return commissionAmount != null ? commissionAmount : BigDecimal.ZERO; }
    public void setCommissionAmount(BigDecimal commissionAmount) { this.commissionAmount = commissionAmount; }

    public BigDecimal getCommissionRate() { return commissionRate != null ? commissionRate : BigDecimal.ZERO; }
    public void setCommissionRate(BigDecimal commissionRate) { this.commissionRate = commissionRate; }

    public BigDecimal getSupplierNetAmount() { return supplierNetAmount != null ? supplierNetAmount : BigDecimal.ZERO; }
    public void setSupplierNetAmount(BigDecimal supplierNetAmount) { this.supplierNetAmount = supplierNetAmount; }

    public boolean isPromoApplied() { return promoApplied; }
    public void setPromoApplied(boolean promoApplied) { this.promoApplied = promoApplied; }

    public boolean isCommissionSettled() { return commissionSettled; }
    public void setCommissionSettled(boolean commissionSettled) { this.commissionSettled = commissionSettled; }

    public boolean isLedgerRecorded() { return ledgerRecorded; }
    public void setLedgerRecorded(boolean ledgerRecorded) { this.ledgerRecorded = ledgerRecorded; }

    public boolean isPaymentConfirmed() { return paymentConfirmed; }
    public void setPaymentConfirmed(boolean paymentConfirmed) { this.paymentConfirmed = paymentConfirmed; }

    public String getPaymentReference() { return paymentReference; }
    public void setPaymentReference(String paymentReference) { this.paymentReference = paymentReference; }

    public LocalDateTime getDispatchedAt() { return dispatchedAt; }
    public void setDispatchedAt(LocalDateTime dispatchedAt) { this.dispatchedAt = dispatchedAt; }

    public LocalDateTime getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(LocalDateTime deliveredAt) { this.deliveredAt = deliveredAt; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }

    public String getConfirmationPin() { return confirmationPin; }
    public void setConfirmationPin(String confirmationPin) { this.confirmationPin = confirmationPin; }

    public LocalDateTime getCreatedAt() { return createdAt; }
}