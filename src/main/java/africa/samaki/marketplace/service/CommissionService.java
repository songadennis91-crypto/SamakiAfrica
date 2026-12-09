package africa.samaki.marketplace.service;

import africa.samaki.marketplace.model.*;
import africa.samaki.marketplace.repository.CommissionRecordRepository;
import africa.samaki.marketplace.repository.CommissionSettingRepository;
import africa.samaki.marketplace.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class CommissionService {

    private final UserRepository userRepository;
    private final CommissionSettingRepository commissionSettingRepository;
    private final CommissionRecordRepository commissionRecordRepository;

    public CommissionService(UserRepository userRepository,
                             CommissionSettingRepository commissionSettingRepository,
                             CommissionRecordRepository commissionRecordRepository) {
        this.userRepository = userRepository;
        this.commissionSettingRepository = commissionSettingRepository;
        this.commissionRecordRepository = commissionRecordRepository;
    }

    /**
     * Resolves the configurable commission rate for a seller tier and country.
     * Priority:
     * 1. Active country-specific CommissionSetting for the tier key (e.g., SMALL_SCALE_SELLER + Kenya)
     * 2. Active Pan-African "ALL" CommissionSetting for the tier key
     * 3. SellerTier enum default (1.0%, 2.5%, 3.0%)
     */
    public BigDecimal resolveConfigurableTierRate(SellerTier tier, String country) {
        SellerTier safeTier = tier != null ? tier : SellerTier.SMALL_SCALE;
        String categoryKey = switch (safeTier) {
            case SMALL_SCALE -> "SMALL_SCALE_SELLER";
            case MIDDLE_LEVEL -> "MIDDLE_LEVEL_SELLER";
            case WHOLESALE_LARGE -> "WHOLESALE_LARGE_SELLER";
        };
        String safeCountry = (country != null && !country.isBlank()) ? country.trim() : "Kenya";

        Optional<CommissionSetting> countryMatch = commissionSettingRepository
                .findByCategoryAndCountryCode(categoryKey, safeCountry)
                .filter(CommissionSetting::isActive);
        if (countryMatch.isPresent()) {
            return countryMatch.get().getRatePercentage();
        }

        Optional<CommissionSetting> globalMatch = commissionSettingRepository
                .findByCategoryAndCountryCode(categoryKey, "ALL")
                .filter(CommissionSetting::isActive);
        if (globalMatch.isPresent()) {
            return globalMatch.get().getRatePercentage();
        }

        return safeTier.getDefaultCommissionRate();
    }

    /**
     * Resolves the commission tier based on order weight so lower customers, middlemen, and wholesalers
     * are served in exact order:
     * - Below 1 kg (< 1.0 kg): Lower / Ordinary Customer tier (1.0%)
     * - 1 kg to 10 kg (1.0 - 10.0 kg): Middlemen tier (2.5%)
     * - Above 10 kg (> 10.0 kg): Wholesale / Large tier (3.0%)
     */
    public SellerTier resolveTierByQuantity(Double quantityKg, SellerTier fallbackTier) {
        if (quantityKg == null || quantityKg <= 0) {
            return fallbackTier != null ? fallbackTier : SellerTier.SMALL_SCALE;
        }
        if (quantityKg < 1.0) {
            return SellerTier.SMALL_SCALE;
        } else if (quantityKg <= 10.0) {
            return SellerTier.MIDDLE_LEVEL;
        } else {
            return SellerTier.WHOLESALE_LARGE;
        }
    }

    /**
     * Calculates the commission rate and amount for an order.
     * - Lower customers (< 1 kg) or Small-scale fallback: 1.0% (configurable)
     * - Middlemen (1 kg to 10 kg) or Middle-level fallback: 2.5% (configurable)
     * - Wholesalers (> 10 kg) or Wholesale/Large fallback: 3.0% (configurable)
     * - First 3 successful transactions for eligible sellers: 0.0%
     * - System Owner / Admin: 0.0% (exempt)
     */
    public CalculationResult calculate(User seller, BigDecimal grossAmount) {
        return calculate(seller, grossAmount, seller != null ? seller.getCountry() : "Kenya", null);
    }

    public CalculationResult calculate(User seller, BigDecimal grossAmount, String country) {
        return calculate(seller, grossAmount, country, null);
    }

    public CalculationResult calculate(User seller, BigDecimal grossAmount, String country, Double quantityKg) {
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

        // Order-quantity tier first (Lower <1kg: 1.0%, Middlemen 1-10kg: 2.5%, Wholesalers >10kg: 3.0%), falling back to seller tier
        SellerTier tier = resolveTierByQuantity(quantityKg, seller.getSellerTier());
        BigDecimal rate = resolveConfigurableTierRate(tier, country);

        BigDecimal commission = grossAmount.multiply(rate)
                .divide(new BigDecimal("100.00"), 2, RoundingMode.HALF_UP);

        BigDecimal netAmount = grossAmount.subtract(commission);

        String tierLabel = (quantityKg != null && quantityKg > 0)
                ? switch (tier) {
                    case SMALL_SCALE -> "Lower Customer (< 1 kg)";
                    case MIDDLE_LEVEL -> "Middlemen (1 - 10 kg)";
                    case WHOLESALE_LARGE -> "Wholesale (> 10 kg)";
                }
                : tier.getDisplayName();

        return new CalculationResult(
                grossAmount,
                rate,
                commission,
                netAmount,
                false,
                tierLabel + " (" + rate + "%)"
        );
    }

    /**
     * Applies and persists the historical commission record once per completed order.
     * Prevents duplicate commission deductions and never charges cancelled/declined/refunded orders.
     */
    @Transactional
    public void applyCommissionOnOrder(Order order) {
        if (order == null || order.getStatus() == OrderStatus.CANCELLED
                || order.getStatus() == OrderStatus.DECLINED
                || order.getStatus() == OrderStatus.REFUNDED) {
            return;
        }
        if (order.isCommissionSettled() || commissionRecordRepository.existsByOrder(order)) {
            return;
        }

        User seller = order.getListing().getFisher();
        String country = order.getListing().getCountry() != null ? order.getListing().getCountry() : seller.getCountry();
        SellerTier appliedTier = resolveTierByQuantity(order.getQuantityKg(), seller.getSellerTier());
        CalculationResult result = calculate(seller, order.getTotalPrice(), country, order.getQuantityKg());

        order.setCommissionRate(result.ratePercentage());
        order.setCommissionAmount(result.commissionAmount());
        order.setSupplierNetAmount(result.supplierNetAmount());
        order.setPromoApplied(result.promoApplied());
        order.setCommissionSettled(true);

        if (result.promoApplied() && seller.getFreeIntroTradesLeft() > 0) {
            seller.setFreeIntroTradesLeft(seller.getFreeIntroTradesLeft() - 1);
            userRepository.save(seller);
        }

        CommissionRecord record = new CommissionRecord();
        record.setOrder(order);
        record.setSupplier(seller);
        record.setSupplierTierApplied(appliedTier.name());
        record.setGrossAmount(order.getTotalPrice());
        record.setRatePercentage(result.ratePercentage());
        record.setCommissionAmount(result.commissionAmount());
        record.setSupplierNetAmount(result.supplierNetAmount());
        record.setCurrency(order.getListing().getCurrency() != null ? order.getListing().getCurrency() : "KES");
        record.setCountry(country != null ? country : "Kenya");
        record.setPromoWaived(result.promoApplied());
        record.setOwnerExempt(seller.isExemptFromFees());
        record.setStatus(seller.isExemptFromFees() ? "OWNER_EXEMPT" : (result.promoApplied() ? "WAIVED_PROMO" : "RECOGNIZED"));
        record.setRecognizedAt(LocalDateTime.now());
        commissionRecordRepository.save(record);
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
