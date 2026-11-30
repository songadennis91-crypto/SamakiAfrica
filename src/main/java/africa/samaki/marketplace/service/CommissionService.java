package africa.samaki.marketplace.service;

import africa.samaki.marketplace.model.Order;
import africa.samaki.marketplace.model.SellerTier;
import africa.samaki.marketplace.model.User;
import africa.samaki.marketplace.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class CommissionService {

    private final UserRepository userRepository;

    public CommissionService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Calculates the commission rate and amount for an order.
     * Tier rates:
     * - Ordinary / Small-scale fish sellers: 1.5%
     * - Middle-level fish sellers: 3.0%
     * - Wholesale / Large fish sellers: 3.5%
     *
     * Introductory Promotion:
     * - First 3 successful transactions for eligible sellers are commission-free (0.0%).
     *
     * System Owner / Admin:
     * - Completely exempt from commissions (0.0%).
     */
    public CalculationResult calculate(User seller, BigDecimal grossAmount) {
        if (seller == null || grossAmount == null || grossAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return new CalculationResult(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false, "Invalid amount or seller");
        }

        // Platform Owner & Admin exemption
        if (seller.isExemptFromFees()) {
            return new CalculationResult(grossAmount, BigDecimal.ZERO, BigDecimal.ZERO, grossAmount, false, "System Owner / Admin Exemption (0.0%)");
        }

        // Promotional free trade benefit check (3 introductory free transactions)
        if (seller.getFreeIntroTradesLeft() > 0) {
            return new CalculationResult(
                    grossAmount,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    grossAmount,
                    true,
                    "Introductory Promotion (Trade " + (4 - seller.getFreeIntroTradesLeft()) + " of 3 Free)"
            );
        }

        // Tier-based standard rates
        SellerTier tier = seller.getSellerTier() != null ? seller.getSellerTier() : SellerTier.SMALL_SCALE;
        BigDecimal rate = tier.getDefaultCommissionRate();

        BigDecimal commission = grossAmount.multiply(rate)
                .divide(new BigDecimal("100.00"), 2, RoundingMode.HALF_UP);

        BigDecimal netAmount = grossAmount.subtract(commission);

        return new CalculationResult(
                grossAmount,
                rate,
                commission,
                netAmount,
                false,
                tier.getDisplayName() + " (" + rate + "%)"
        );
    }

    /**
     * Applies the commission deduction to an order and updates the seller's intro promo trades if used.
     */
    @Transactional
    public void applyCommissionOnOrder(Order order) {
        User seller = order.getListing().getFisher();
        CalculationResult result = calculate(seller, order.getTotalPrice());

        order.setCommissionRate(result.ratePercentage());
        order.setCommissionAmount(result.commissionAmount());
        order.setSupplierNetAmount(result.supplierNetAmount());
        order.setPromoApplied(result.promoApplied());

        if (result.promoApplied() && seller.getFreeIntroTradesLeft() > 0) {
            seller.setFreeIntroTradesLeft(seller.getFreeIntroTradesLeft() - 1);
            userRepository.save(seller);
        }
    }

    public record CalculationResult(
            BigDecimal grossAmount,
            BigDecimal ratePercentage,
            BigDecimal commissionAmount,
            BigDecimal supplierNetAmount,
            boolean promoApplied,
            String rateDescription
    ) {}
}
