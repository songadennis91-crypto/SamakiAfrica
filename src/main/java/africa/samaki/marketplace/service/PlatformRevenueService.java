package africa.samaki.marketplace.service;

import africa.samaki.marketplace.model.PlatformOperatingExpense;
import africa.samaki.marketplace.model.Role;
import africa.samaki.marketplace.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PlatformRevenueService {

    private final OrderRepository orderRepository;
    private final SubscriptionPackageRepository subscriptionPackageRepository;
    private final UserRepository userRepository;
    private final PlatformOperatingExpenseRepository expenseRepository;

    public PlatformRevenueService(OrderRepository orderRepository,
                                  SubscriptionPackageRepository subscriptionPackageRepository,
                                  UserRepository userRepository,
                                  PlatformOperatingExpenseRepository expenseRepository) {
        this.orderRepository = orderRepository;
        this.subscriptionPackageRepository = subscriptionPackageRepository;
        this.userRepository = userRepository;
        this.expenseRepository = expenseRepository;
    }

    /**
     * Calculates confidential SamakiAfrica Platform Financials:
     * - GMV is strictly marketplace volume, NOT platform revenue.
     * - Platform Revenue = Recognized Commissions + Subscription Revenue + Promotional Boosts.
     * - Net Platform Revenue = Platform Revenue - Operating Expenses (such as the KSh 40k-50k server & maintenance).
     */
    public PlatformFinancialSummary getPlatformFinancials() {
        // Gross Marketplace Volume (GMV)
        BigDecimal gmv = orderRepository.sumGrossMarketplaceValue();

        // Total Commissions Earned
        BigDecimal totalCommissions = orderRepository.sumTotalCommissionsRecognized();

        // Estimated active subscription revenue based on subscribed users
        long subscribedSellers = userRepository.countByRole(Role.FISHER);
        long subscribedMiddlemen = userRepository.countByRole(Role.MIDDLEMAN);
        long subscribedRiders = userRepository.countByRole(Role.RIDER);

        BigDecimal subscriptionRevenue = BigDecimal.valueOf(subscribedSellers).multiply(new BigDecimal("1500.00"))
                .add(BigDecimal.valueOf(subscribedMiddlemen).multiply(new BigDecimal("1200.00")))
                .add(BigDecimal.valueOf(subscribedRiders).multiply(new BigDecimal("1000.00")));

        // Gross Platform Revenue (Belonging to SamakiAfrica)
        BigDecimal grossPlatformRevenue = totalCommissions.add(subscriptionRevenue);

        // Operating Expenses (Hosting, maintenance, domain, telemetry)
        BigDecimal totalOperatingExpenses = expenseRepository.sumTotalOperatingExpenses();

        // Net Platform Profit
        BigDecimal netPlatformRevenue = grossPlatformRevenue.subtract(totalOperatingExpenses);

        long completedOrders = orderRepository.countByStatus(africa.samaki.marketplace.model.OrderStatus.COMPLETED);

        return new PlatformFinancialSummary(
                gmv,
                totalCommissions,
                subscriptionRevenue,
                grossPlatformRevenue,
                totalOperatingExpenses,
                netPlatformRevenue,
                completedOrders,
                "KES"
        );
    }

    public List<PlatformOperatingExpense> getAllExpenses() {
        return expenseRepository.findAllByOrderByExpenseDateDesc();
    }

    @Transactional
    public PlatformOperatingExpense addOperatingExpense(String title, String category, BigDecimal amount,
                                                         String billingMonth, String recordedBy, String notes) {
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
            BigDecimal commissionRevenue,
            BigDecimal subscriptionRevenue,
            BigDecimal grossPlatformRevenue,
            BigDecimal operatingExpenses,
            BigDecimal netPlatformRevenue,
            long completedTransactionsCount,
            String currency
    ) {}
}
