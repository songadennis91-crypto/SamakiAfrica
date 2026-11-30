package africa.samaki.marketplace.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "platform_operating_expenses")
public class PlatformOperatingExpense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String expenseTitle;

    @Column(nullable = false, length = 60)
    private String category; // MAINTENANCE, CLOUD_HOSTING, DOMAIN_SSL, TELECOM_API, OPERATIONS

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 10)
    private String currency = "KES";

    @Column(nullable = false, length = 20)
    private String billingMonth; // e.g. "2026-11"

    private LocalDateTime expenseDate = LocalDateTime.now();

    private String recordedBy;

    @Column(length = 500)
    private String notes;

    public PlatformOperatingExpense() {}

    public PlatformOperatingExpense(String expenseTitle, String category, BigDecimal amount, String currency,
                                    String billingMonth, String recordedBy, String notes) {
        this.expenseTitle = expenseTitle;
        this.category = category;
        this.amount = amount;
        this.currency = currency != null ? currency : "KES";
        this.billingMonth = billingMonth;
        this.recordedBy = recordedBy;
        this.notes = notes;
        this.expenseDate = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getExpenseTitle() { return expenseTitle; }
    public void setExpenseTitle(String expenseTitle) { this.expenseTitle = expenseTitle; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getBillingMonth() { return billingMonth; }
    public void setBillingMonth(String billingMonth) { this.billingMonth = billingMonth; }

    public LocalDateTime getExpenseDate() { return expenseDate; }
    public void setExpenseDate(LocalDateTime expenseDate) { this.expenseDate = expenseDate; }

    public String getRecordedBy() { return recordedBy; }
    public void setRecordedBy(String recordedBy) { this.recordedBy = recordedBy; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
