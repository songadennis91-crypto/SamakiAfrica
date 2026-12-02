package africa.samaki.marketplace.service;

import africa.samaki.marketplace.model.*;
import africa.samaki.marketplace.repository.OrderRepository;
import africa.samaki.marketplace.repository.UserWalletTransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class WalletService {

    private final UserWalletTransactionRepository walletRepository;
    private final OrderRepository orderRepository;
    private final SecureRandom random = new SecureRandom();

    public WalletService(UserWalletTransactionRepository walletRepository,
                         OrderRepository orderRepository) {
        this.walletRepository = walletRepository;
        this.orderRepository = orderRepository;
    }

    /**
     * Records financial ledger entries once when a fish order is successfully completed.
     * Protected against duplicate execution.
     */
    @Transactional
    public void recordOrderCompletion(Order order) {
        if (order == null || order.isLedgerRecorded()) {
            return;
        }
        User seller = order.getListing().getFisher();
        User buyer = order.getBuyer();
        String currency = order.getListing().getCurrency() != null ? order.getListing().getCurrency() : "KES";
        Long orderId = order.getId();

        String refCode = "TXN-ORD-" + orderId + "-" + (1000 + random.nextInt(9000));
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

        order.setLedgerRecorded(true);
        orderRepository.save(order);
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
        String refCode = "TXN-SUB-" + (10000 + random.nextInt(90000));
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

    /**
     * Records promotional listing boost expense for a user.
     */
    @Transactional
    public void recordPromotionPayment(User user, String promoLabel, BigDecimal amount, String currency) {
        String refCode = "TXN-PRO-" + (10000 + random.nextInt(90000));
        String receipt = generateReceiptNumber("PRO");

        UserWalletTransaction promoTxn = new UserWalletTransaction(
                user,
                "PROMOTION_EXPENSE",
                amount,
                false,
                currency != null ? currency : "KES",
                refCode,
                receipt,
                "Featured Promotion: " + promoLabel,
                null
        );
        walletRepository.save(promoTxn);
    }

    /**
     * Records refund credit into buyer's personal ledger.
     */
    @Transactional
    public void recordRefundCredit(User recipient, Refund refund) {
        String receipt = generateReceiptNumber("REF");
        UserWalletTransaction refundTxn = new UserWalletTransaction(
                recipient,
                "REFUND",
                refund.getAmount(),
                true,
                refund.getCurrency(),
                refund.getRefundReference(),
                receipt,
                "Refund Credit: " + refund.getReason(),
                refund.getOrder() != null ? refund.getOrder().getId() : null
        );
        walletRepository.save(refundTxn);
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

    /**
     * Currency-aware personal ledger breakdown so different African currencies are never mixed silently.
     */
    public Map<String, CurrencyBalance> getCurrencyBreakdown(User user) {
        List<UserWalletTransaction> txns = getUserLedger(user);
        Map<String, CurrencyBalance> map = new LinkedHashMap<>();
        for (UserWalletTransaction t : txns) {
            String curr = t.getCurrency() != null ? t.getCurrency() : "KES";
            CurrencyBalance cur = map.computeIfAbsent(curr, k -> new CurrencyBalance(k, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
            BigDecimal inflows = cur.inflows();
            BigDecimal outflows = cur.outflows();
            if (t.isCredit()) {
                inflows = inflows.add(t.getAmount());
            } else {
                outflows = outflows.add(t.getAmount());
            }
            map.put(curr, new CurrencyBalance(curr, inflows, outflows, inflows.subtract(outflows)));
        }
        return map;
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

    public record CurrencyBalance(
            String currency,
            BigDecimal inflows,
            BigDecimal outflows,
            BigDecimal net
    ) {}
}
