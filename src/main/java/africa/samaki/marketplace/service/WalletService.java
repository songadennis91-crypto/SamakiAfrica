package africa.samaki.marketplace.service;

import africa.samaki.marketplace.model.*;
import africa.samaki.marketplace.repository.UserWalletTransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class WalletService {

    private final UserWalletTransactionRepository walletRepository;
    private final SecureRandom random = new SecureRandom();

    public WalletService(UserWalletTransactionRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    /**
     * Records financial ledger entries when a fish order is successfully completed.
     */
    @Transactional
    public void recordOrderCompletion(Order order) {
        User seller = order.getListing().getFisher();
        User buyer = order.getBuyer();
        String currency = order.getListing().getCurrency();
        Long orderId = order.getId();

        String refCode = "TXN-ORD-" + orderId + "-" + System.currentTimeMillis() % 10000;
        String sellerReceipt = generateReceiptNumber("SAL");
        String buyerReceipt = generateReceiptNumber("PUR");

        // 1. Credit Seller with Gross Fish Sale
        UserWalletTransaction grossSaleTxn = new UserWalletTransaction(
                seller,
                "SALE_EARNING",
                order.getTotalPrice(),
                true,
                currency,
                refCode,
                sellerReceipt,
                "Fish Sale: " + order.getListing().getFishType() + " (" + order.getQuantityKg() + " kg)",
                orderId
        );
        walletRepository.save(grossSaleTxn);

        // 2. Deduct Platform Commission from Seller (if not promo/exempt)
        if (order.getCommissionAmount() != null && order.getCommissionAmount().compareTo(BigDecimal.ZERO) > 0) {
            String commReceipt = generateReceiptNumber("COM");
            UserWalletTransaction commTxn = new UserWalletTransaction(
                    seller,
                    "COMMISSION_DEDUCTION",
                    order.getCommissionAmount(),
                    false,
                    currency,
                    refCode + "-FEE",
                    commReceipt,
                    "SamakiAfrica Commission (" + order.getCommissionRate() + "%)",
                    orderId
            );
            walletRepository.save(commTxn);
        }

        // 3. Record Buyer Purchase Outflow
        UserWalletTransaction buyerTxn = new UserWalletTransaction(
                buyer,
                "PURCHASE_PAYMENT",
                order.getTotalPrice(),
                false,
                currency,
                refCode + "-BUY",
                buyerReceipt,
                "Fish Purchase: " + order.getListing().getFishType() + " from " + seller.getFullName(),
                orderId
        );
        walletRepository.save(buyerTxn);
    }

    /**
     * Records rider delivery earning upon confirmed delivery.
     */
    @Transactional
    public void recordDeliveryCompletion(DeliveryJob job) {
        if (job.getRider() == null) return;

        User rider = job.getRider();
        String refCode = "TXN-DEL-" + job.getId();
        String receipt = generateReceiptNumber("DEL");

        UserWalletTransaction riderTxn = new UserWalletTransaction(
                rider,
                "DELIVERY_EARNING",
                job.getDeliveryFee(),
                true,
                job.getCurrency(),
                refCode,
                receipt,
                "Delivery Service: Order #" + job.getOrder().getId() + " to " + job.getDeliveryAddress(),
                job.getOrder().getId()
        );
        walletRepository.save(riderTxn);
    }

    /**
     * Records subscription payment made by a seller, middleman, or delivery personnel.
     */
    @Transactional
    public void recordSubscriptionPayment(User user, String planName, BigDecimal amount, String currency) {
        String refCode = "TXN-SUB-" + System.currentTimeMillis() % 100000;
        String receipt = generateReceiptNumber("SUB");

        UserWalletTransaction subTxn = new UserWalletTransaction(
                user,
                "SUBSCRIPTION_PAYMENT",
                amount,
                false,
                currency != null ? currency : "KES",
                refCode,
                receipt,
                "Subscription Payment: " + planName,
                null
        );
        walletRepository.save(subTxn);
    }

    public List<UserWalletTransaction> getUserLedger(User user) {
        return walletRepository.findByUserOrderByCreatedAtDesc(user);
    }

    public WalletSummary getWalletSummary(User user) {
        BigDecimal totalCredits = walletRepository.sumCreditsByUser(user);
        BigDecimal totalDebits = walletRepository.sumDebitsByUser(user);
        BigDecimal totalCommissions = walletRepository.sumCommissionsByUser(user);
        BigDecimal grossSales = walletRepository.sumGrossSalesByUser(user);
        BigDecimal netBalance = totalCredits.subtract(totalDebits);

        return new WalletSummary(
                grossSales,
                totalCommissions,
                totalCredits,
                totalDebits,
                netBalance,
                "KES"
        );
    }

    private String generateReceiptNumber(String prefix) {
        int randomDigits = 1000 + random.nextInt(9000);
        return prefix + "-" + LocalDateTime.now().getYear() + "-" + randomDigits;
    }

    public record WalletSummary(
            BigDecimal grossSales,
            BigDecimal totalCommissionsPaid,
            BigDecimal totalInflows,
            BigDecimal totalOutflows,
            BigDecimal netBalance,
            String currency
    ) {}
}
