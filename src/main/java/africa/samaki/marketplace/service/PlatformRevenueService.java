package africa.samaki.marketplace.service;

import africa.samaki.marketplace.model.OrderStatus;
import africa.samaki.marketplace.model.PlatformOperatingExpense;
import africa.samaki.marketplace.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class PlatformRevenueService {

    private final OrderRepository orderRepository;
    private final CommissionRecordRepository commissionRecordRepository;
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final PlatformOperatingExpenseRepository expenseRepository;

    public PlatformRevenueService(OrderRepository orderRepository,
                                  CommissionRecordRepository commissionRecordRepository,
                                  PaymentRepository paymentRepository,
                                  RefundRepository refundRepository,
                                  PlatformOperatingExpenseRepository expenseRepository) {
        this.orderRepository = orderRepository;
        this.commissionRecordRepository = commissionRecordRepository;
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
        this.expenseRepository = expenseRepository;
    }

    /**
     * Calculates confidential SamakiAfrica Platform Financials using ONLY real, auditable database records.
     * - Never fabricates subscription revenue or transaction counts from user registrations.
     * - GMV is strictly marketplace volume, NOT SamakiAfrica revenue.
     * - Gross Platform Revenue = Recognized Commissions + Actual Subscription Payments + Actual Promotion Payments.
     * - Net Platform Revenue = Gross Platform Revenue - (Payment Processing Fees + Processed Refunds + Operating Expenses).
     */
    public PlatformFinancialSummary getPlatformFinancials() {
        // Gross Marketplace Volume (GMV) from completed orders
        BigDecimal gmv = orderRepository.sumGrossMarketplaceValue();
        BigDecimal sellerNetEarnings = orderRepository.sumTotalSupplierNetEarnings();
        BigDecimal outstandingOrderReceivables = orderRepository.sumOutstandingOrderReceivables();

        // Total Commissions Earned from completed orders / commission ledger
        BigDecimal totalCommissions = commissionRecordRepository.sumRecognizedCommissions();
        if (totalCommissions.compareTo(BigDecimal.ZERO) == 0) {
            totalCommissions = orderRepository.sumTotalCommissionsRecognized();
        }

        // Actual Subscription Revenue collected from Payment records
        BigDecimal subscriptionRevenue = paymentRepository.sumSuccessfulByPaymentType("SUBSCRIPTION");

        // Actual Promotional Revenue collected
        BigDecimal promotionalRevenue = paymentRepository.sumSuccessfulByPaymentType("PROMOTION_BOOST");

        // Gross Platform Revenue (Belonging directly to FishQuest)
        BigDecimal grossPlatformRevenue = totalCommissions
                .add(subscriptionRevenue)
                .add(promotionalRevenue);

        // Deductions: Payment gateway fees, refunds, operating expenses
        BigDecimal processingFees = paymentRepository.sumProcessingFees();
        BigDecimal refundsTotal = refundRepository.sumProcessedRefunds();
        BigDecimal totalOperatingExpenses = expenseRepository.sumTotalOperatingExpenses();

        BigDecimal netPlatformRevenue = grossPlatformRevenue
                .subtract(processingFees)
                .subtract(refundsTotal)
                .subtract(totalOperatingExpenses);

        long completedOrders = orderRepository.countByStatus(OrderStatus.COMPLETED);

        return new PlatformFinancialSummary(
                gmv,
                sellerNetEarnings,
                outstandingOrderReceivables,
                totalCommissions,
                subscriptionRevenue,
                promotionalRevenue,
                grossPlatformRevenue,
                processingFees,
                refundsTotal,
                totalOperatingExpenses,
                netPlatformRevenue,
                completedOrders,
                "KES"
        );
    }

    /**
     * Country-by-country and currency-aware performance report (never mixes currencies without FX conversion).
     */
    public List<CountryCurrencyPerformance> getCountryPerformance() {
        List<Object[]> rows = commissionRecordRepository.summarizeByCountryAndCurrency();
        List<CountryCurrencyPerformance> result = new ArrayList<>();
        for (Object[] r : rows) {
            result.add(new CountryCurrencyPerformance(
                    (String) r[0],
                    (String) r[1],
                    ((Number) r[2]).longValue(),
                    (BigDecimal) r[3],
                    (BigDecimal) r[4]
            ));
        }
        return result;
    }

    public List<PlatformOperatingExpense> getAllExpenses() {
        return expenseRepository.findAllByOrderByExpenseDateDesc();
    }

    @Transactional
    public PlatformOperatingExpense addOperatingExpense(String title, String category, BigDecimal amount,
                                                         String billingMonth, String recordedBy, String notes) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Expense amount cannot be negative.");
        }
        if (billingMonth == null || billingMonth.isBlank()) {
            billingMonth = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        }
        PlatformOperatingExpense expense = new PlatformOperatingExpense(
                title,
                category,
                amount,
                "KES",
                billingMonth,
                recordedBy,
                notes
        );
        return expenseRepository.save(expense);
    }

    public record PlatformFinancialSummary(
            BigDecimal grossMarketplaceVolume,
            BigDecimal sellerNetEarnings,
            BigDecimal outstandingOrderReceivables,
            BigDecimal commissionRevenue,
            BigDecimal subscriptionRevenue,
            BigDecimal promotionalRevenue,
            BigDecimal grossPlatformRevenue,
            BigDecimal paymentProcessingFees,
            BigDecimal refundsTotal,
            BigDecimal operatingExpenses,
            BigDecimal netPlatformRevenue,
            long completedTransactionsCount,
            String currency
    ) {}

    public record CountryCurrencyPerformance(
            String country,
            String currency,
            long transactionCount,
            BigDecimal grossVolume,
            BigDecimal commissionEarned
    ) {}
}
