package africa.samaki.marketplace.config;

import africa.samaki.marketplace.model.*;
import africa.samaki.marketplace.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;

@Component
@Order(1)
public class DataInitializer implements CommandLineRunner {
        @Value("${seed.password:}")
        private String seedPassword;

    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final PasswordEncoder passwordEncoder;
    private final SubscriptionPackageRepository subscriptionPackageRepository;
    private final CommissionSettingRepository commissionSettingRepository;
    private final PlatformFeeSettingRepository platformFeeSettingRepository;
    private final FinancialAuditLogRepository auditLogRepository;
    private final SecurityAuditLogRepository securityAuditLogRepository;
    private final PlatformOperatingExpenseRepository expenseRepository;

    public DataInitializer(UserRepository userRepository,
                           ListingRepository listingRepository,
                           PasswordEncoder passwordEncoder,
                           SubscriptionPackageRepository subscriptionPackageRepository,
                           CommissionSettingRepository commissionSettingRepository,
                           PlatformFeeSettingRepository platformFeeSettingRepository,
                           FinancialAuditLogRepository auditLogRepository,
                           SecurityAuditLogRepository securityAuditLogRepository,
                           PlatformOperatingExpenseRepository expenseRepository) {
        this.userRepository = userRepository;
        this.listingRepository = listingRepository;
        this.passwordEncoder = passwordEncoder;
        this.subscriptionPackageRepository = subscriptionPackageRepository;
        this.commissionSettingRepository = commissionSettingRepository;
        this.platformFeeSettingRepository = platformFeeSettingRepository;
        this.auditLogRepository = auditLogRepository;
        this.securityAuditLogRepository = securityAuditLogRepository;
        this.expenseRepository = expenseRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        // 1 & 2 & 3. Seed demo/admin users only when SEED_PASSWORD is explicitly provided
        if (seedPassword != null && !seedPassword.isBlank()) {
            // 1. Seed Platform Owner account if not existing
            if (userRepository.findByEmail("owner@samaki.africa").isEmpty()) {
                User owner = new User();
                owner.setFullName("Developer. Dennis Songah (Platform Owner)");
                owner.setEmail("owner@samaki.africa");
                owner.setPhone("+254796687221");
                owner.setPassword(passwordEncoder.encode(seedPassword));
                owner.setRole(Role.OWNER);
                owner.setCountry("Kenya");
                userRepository.save(owner);
            }

            // 2. Seed System Developer account if not existing (Independent technical developer credentials)
            if (userRepository.findByEmail("developer@samaki.africa").isEmpty()) {
                User developer = new User();
                developer.setFullName("Eng. Alex Kiprop (Lead System Developer)");
                developer.setEmail("developer@samaki.africa");
                developer.setPhone("+254700000099");
                developer.setPassword(passwordEncoder.encode(seedPassword));
                developer.setRole(Role.SYSTEM_DEVELOPER);
                developer.setCountry("Kenya");
                userRepository.save(developer);
            }

            // 3. Seed Base Marketplace Users if database empty
            if (userRepository.count() <= 2) { // only owner/developer or empty
            // Seed Fisher Kenya
            User fKenya = new User();
            fKenya.setFullName("Captain Ben Omondi");
            fKenya.setEmail("fisher.kenya@samaki.africa");
            fKenya.setPhone("+254712345678");
            fKenya.setPassword(passwordEncoder.encode(seedPassword));
            fKenya.setRole(Role.FISHER);
            fKenya.setCountry("Kenya");
            userRepository.save(fKenya);

            // Seed Fisher Tanzania
            User fTanzania = new User();
            fTanzania.setFullName(" Hassan Ali");
            fTanzania.setEmail("hassan@samaki.africa");
            fTanzania.setPhone("+255784112233");
            fTanzania.setPassword(passwordEncoder.encode(seedPassword));
            fTanzania.setRole(Role.FISHER);
            fTanzania.setCountry("Tanzania");
            userRepository.save(fTanzania);

            // Seed Fisher Nigeria
            User fNigeria = new User();
            fNigeria.setFullName("Chief Emeka Okafor");
            fNigeria.setEmail("emeka@samaki.africa");
            fNigeria.setPhone("+2348031122334");
            fNigeria.setPassword(passwordEncoder.encode(seedPassword));
            fNigeria.setRole(Role.FISHER);
            fNigeria.setCountry("Nigeria");
            userRepository.save(fNigeria);

            // Seed Fisher Senegal
            User fSenegal = new User();
            fSenegal.setFullName("El Hadj Amadou Diop");
            fSenegal.setEmail("diop@samaki.africa");
            fSenegal.setPhone("+221776554433");
            fSenegal.setPassword(passwordEncoder.encode(seedPassword));
            fSenegal.setRole(Role.FISHER);
            fSenegal.setCountry("Senegal");
            userRepository.save(fSenegal);

            // Seed Fisher Egypt
            User fEgypt = new User();
            fEgypt.setFullName("Captain Tarek Mansour");
            fEgypt.setEmail("tarek@samaki.africa");
            fEgypt.setPhone("+201023456789");
            fEgypt.setPassword(passwordEncoder.encode(seedPassword));
            fEgypt.setRole(Role.FISHER);
            fEgypt.setCountry("Egypt");
            userRepository.save(fEgypt);

            // Seed Fisher South Africa
            User fSA = new User();
            fSA.setFullName("Pieter Van Der Merwe");
            fSA.setEmail("pieter@samaki.africa");
            fSA.setPhone("+27821122334");
            fSA.setPassword(passwordEncoder.encode(seedPassword));
            fSA.setRole(Role.FISHER);
            fSA.setCountry("South Africa");
            userRepository.save(fSA);

            // Seed Default Fisher & Buyer for demo
            User defaultFisher = new User();
            defaultFisher.setFullName("Captain Dennis Omondi");
            defaultFisher.setEmail("fisher@samaki.africa");
            defaultFisher.setPhone("+254700000001");
            defaultFisher.setPassword(passwordEncoder.encode(seedPassword));
            defaultFisher.setRole(Role.FISHER);
            defaultFisher.setCountry("Kenya");
            userRepository.save(defaultFisher);

            User buyer = new User();
            buyer.setFullName("Sarah Mwangi (Lakefront Bistro)");
            buyer.setEmail("buyer@samaki.africa");
            buyer.setPhone("+254722998877");
            buyer.setPassword(passwordEncoder.encode(seedPassword));
            buyer.setRole(Role.BUYER);
            buyer.setCountry("Kenya");
            userRepository.save(buyer);

            // 1. Kenya - Lake Victoria Tilapia
            createListing(defaultFisher, "Fresh Lake Victoria Tilapia (Ngege)", "Fresh", 500.0, 2, new BigDecimal("380.00"), "KES",
                    "Kenya", "Lake Victoria", "Mbita Point Pier, Homa Bay", ListingStatus.READY,
                    "Ice-packed in insulated cooler containers. M-Pesa or Cash on inspection.",
                    "Prime dawn catch hauled off Rusinga Island deep channels. Clear eyes, firm silver scales, vacuum ice-packed.",
                    null);

            // 2. Kenya - Nile Perch Fillet
            createListing(fKenya, "Jumbo Nile Perch Fillet (Mbuta)", "Fresh", 850.0, 1, new BigDecimal("540.00"), "KES",
                    "Kenya", "Lake Victoria", "Dunga Beach (Kisumu)", ListingStatus.CAUGHT,
                    "Cold-chain refrigerated van delivery to Nairobi and Kisumu. Minimum order 30kg.",
                    "Thick-cut white meat Nile Perch caught in deep benthic channels. High Omega-3 profile, ideal for grilling and frying.",
                    null);

            // 3. Kenya - Sun-Dried Omena
            createListing(fKenya, "Lake Victoria Sun-Dried Omena", "Dried", 1200.0, 150, new BigDecimal("260.00"), "KES",
                    "Kenya", "Lake Victoria", "Usenge Beach (Siaya)", ListingStatus.READY,
                    "Clean 50kg breathable gunny sacks. Ready for dispatch to Nairobi, Nakuru, and Eldoret.",
                    "Mesh-rack sun-dried Silver Cyprinid (Omena) from Siaya waters. Clean, sand-free, and thoroughly sorted.",
                    null);

            // 4. Kenya - Lake Turkana Tilapia & Perch
            createListing(defaultFisher, "Lake Turkana Tilapia & Fillet", "Fresh", 450.0, 2, new BigDecimal("340.00"), "KES",
                    "Kenya", "Lake Turkana", "Kalokol Pier (Turkana)", ListingStatus.READY,
                    "Chilled transport from Kalokol cold hub toward Kitale and Eldoret.",
                    "Freshly landed Lake Turkana harvest, chilled immediately at Kalokol beach landing.",
                    null);

            // 5. Kenya - Mombasa Kingfish (Nguru)
            createListing(defaultFisher, "Kenyan Coastal Kingfish (Nguru Steaks)", "Fresh", 340.0, 1, new BigDecimal("720.00"), "KES",
                    "Kenya", "Indian Ocean", "Old Port Mombasa (Mombasa)", ListingStatus.READY,
                    "Ice slurry boxes at Old Port Mombasa. Same-day coastal hotel or overnight Nairobi bus cold box.",
                    "Freshly landed Kenyan Kingfish (Nguru) off Mombasa coastal reef channels.",
                    null);

            // 6. Kenya - Sagana Aquaculture Cage Catfish & Tilapia
            createListing(fKenya, "Sagana Farmed African Catfish (Kamongo)", "Fresh", 400.0, 1, new BigDecimal("420.00"), "KES",
                    "Kenya", "Aquaculture Cages & Ponds", "Sagana Aquaculture Hub (Kirinyaga)", ListingStatus.READY,
                    "Live pond pickup or fresh gutted crates for Nairobi & Mt. Kenya hotels.",
                    "Clean, aerated pond-raised Clarias catfish harvested to order in Kirinyaga County.",
                    null);

            // 7. Kenya - Indian Ocean Red Snapper
            createListing(defaultFisher, "Indian Ocean Red Snapper (Changu)", "Fresh", 280.0, 1, new BigDecimal("690.00"), "KES",
                    "Kenya", "Indian Ocean", "Malindi Old Port (Kilifi)", ListingStatus.READY,
                    "Chilled seawater slurry containers. Air freight to Wilson Airport, Nairobi or coastal collection at Malindi jetty.",
                    "Line-caught wild Red Snapper from outer coral drop-offs of the Malindi marine shelf. Vivid red sheen, prized by coastal hotels.",
                    null);

            // 8. Tanzania - Cross-border East African Regional Batch (Secondary)
            createListing(fTanzania, "Lake Tanganyika Sardines (Kapenta / Ndakala)", "Dried", 1400.0, 120, new BigDecimal("220.00"), "KES",
                    "Tanzania", "Lake Tanganyika", "Kigoma Port Pier", ListingStatus.READY,
                    "Moisture-sealed 25kg sacks. East African cross-border transit documents ready.",
                    "Clean, mesh-rack sun-dried Kapenta from Lake Tanganyika for regional East African wholesale buyers.",
                    null);
            }
        }

        // 3. Seed Subscription Packages idempotently (preserves any existing production plans)
        if (subscriptionPackageRepository.findByCode("FREE_STARTER").isEmpty()) {
            seedSubscriptionPackage("FREE_STARTER", "Free Starter Access",
                    "For all newly registered buyers and sellers to discover seafood and browse listings.",
                    "All Users",
                    new BigDecimal("0.00"), new BigDecimal("0.00"), "KES",
                    "• Free registration for all users\n• Up to 5 active catch listings\n• Standard marketplace discovery\n• Direct buyer-seller chat\n• Basic business profile",
                    true, null, null, null, 0);
        }
        if (subscriptionPackageRepository.findByCode("SELLER_PRO").isEmpty()) {
            seedSubscriptionPackage("SELLER_PRO", "All Fish Sellers Plan",
                    "Full commercial suite for small, medium, and wholesale fish sellers and aquaculture farmers.",
                    "All Fish Sellers & Farmers",
                    new BigDecimal("1500.00"), new BigDecimal("15000.00"), "KES",
                    "• Unlimited active fish catch and cage listings\n• Photos, videos, and cage telemetry tags\n• Priority marketplace showcase\n• Direct buyer negotiation chat\n• Verified Supplier badge\n• 3 commission-free introductory trades",
                    true, null, null, null, 0);
        }
        if (subscriptionPackageRepository.findByCode("MIDDLEMAN_PRO").isEmpty()) {
            seedSubscriptionPackage("MIDDLEMAN_PRO", "Middlemen & Brokers Network Plan",
                    "Engineered for fish brokers, aggregators, and commercial seafood middlemen.",
                    "Middlemen & Seafood Brokers",
                    new BigDecimal("1200.00"), new BigDecimal("12000.00"), "KES",
                    "• Broker order management and deal matching\n• Multi-landing site catch sourcing\n• Direct negotiation channel\n• Priority trade alerts across lakes and coastal ports",
                    true, null, null, null, 0);
        }
        if (subscriptionPackageRepository.findByCode("RIDER_PRO").isEmpty()) {
            seedSubscriptionPackage("RIDER_PRO", "Delivery Personnel Fleet Plan",
                    "Built for motorcycle riders, van drivers, and insulated cold-chain transporters.",
                    "Delivery Personnel & Riders",
                    new BigDecimal("1000.00"), new BigDecimal("10000.00"), "KES",
                    "• Dispatch request alerts for seafood orders\n• Pier-to-door navigation and route planning\n• Delivery fee wallet payout tracking\n• Buyer PIN delivery confirmation",
                    true, null, null, null, 0);
        }

        // 4. Seed & align Commission Settings idempotently by category & country (1.0%, 2.5%, 3.0%)
        ensureOrReduceDefaultCommission("SMALL_SCALE_SELLER", "Ordinary / Small-scale Fish Seller", "ALL",
                new BigDecimal("1.50"), new BigDecimal("1.00"),
                new BigDecimal("10.00"), new BigDecimal("5000.00"), "KES", "Small-scale artisanal fishermen and small fish farmers (1.0%)");
        ensureOrReduceDefaultCommission("MIDDLE_LEVEL_SELLER", "Middle-level Fish Seller", "ALL",
                new BigDecimal("3.00"), new BigDecimal("2.50"),
                new BigDecimal("20.00"), new BigDecimal("15000.00"), "KES", "Medium-scale fish suppliers and cooperative groups (2.5%)");
        ensureOrReduceDefaultCommission("WHOLESALE_LARGE_SELLER", "Wholesale / Large Fish Seller", "ALL",
                new BigDecimal("3.50"), new BigDecimal("3.00"),
                new BigDecimal("50.00"), new BigDecimal("50000.00"), "KES", "Commercial wholesalers and large seafood distributors (3.0%)");
        ensureCommission("FISH_MARKETPLACE", "Fish Catch Marketplace (Base)", "ALL", new BigDecimal("1.00"),
                new BigDecimal("10.00"), new BigDecimal("15000.00"), "KES", "Standard Pan-African base fish sales commission");
        ensureCommission("COLD_CHAIN_LOGISTICS", "Cold-Chain Logistics & Riders", "ALL", new BigDecimal("5.00"),
                new BigDecimal("20.00"), new BigDecimal("5000.00"), "KES", "Delivery arrangement fee");

        // 5. Seed Platform Fees if not present
        if (platformFeeSettingRepository.count() == 0) {
            seedFee("SERVICE_CHARGE", "FEATURED_LISTING_FEE", "Featured Catch Listing (7 Days)",
                    "Highlight catch on the marketplace header banner and search results", new BigDecimal("350.00"), "KES", "PER_POST");
            seedFee("SERVICE_CHARGE", "TOP_SEARCH_BOOST", "Landing Site Search Boost (3 Days)",
                    "Boost listing to the top of the selected landing site's directory", new BigDecimal("200.00"), "KES", "PER_POST");
            seedFee("SERVICE_CHARGE", "ESCROW_ASSURANCE_FEE", "Escrow Payment Protection Guarantee",
                    "Secures buyer payment in trust until fish is weighed and inspected at pier", new BigDecimal("150.00"), "KES", "PER_ORDER");
            seedFee("LOGISTICS", "DELIVERY_ARRANGE_FEE", "Cold-Chain Logistics Arrangement",
                    "Dispatches certified refrigerated van or insulated motorbike with ice pack", new BigDecimal("300.00"), "KES", "PER_ORDER");
            seedFee("AI_PREMIUM", "AI_MARKET_INTELLIGENCE", "Samaki AI Pricing Forecast & Catch Advisory",
                    "Predictive AI forecasting for landing pier spot prices and weather conditions", new BigDecimal("950.00"), "KES", "PER_MONTH");
            seedFee("ADVERTISING", "AD_BANNER_HERO", "Homepage Hero Banner Ad (Daily)",
                    "Full-width hero carousel promotional display on marketplace homepage", new BigDecimal("1200.00"), "KES", "PER_DAY");
            seedFee("ADVERTISING", "AD_SPONSORED_BRAND", "Equipment Supplier Sponsored Tile (Monthly)",
                    "Featured tile in the Fishing Gear & Feed directory for commercial suppliers", new BigDecimal("7500.00"), "KES", "PER_MONTH");
        }

        // 6. Seed Baseline Audit Log if empty
        if (auditLogRepository.count() == 0) {
            FinancialAuditLog initLog = new FinancialAuditLog(
                    "INITIALIZATION",
                    "ALL_MODULES",
                    "SYSTEM_INIT",
                    "Unconfigured",
                    "Dynamic Database-Driven Financial Model Active",
                    "System initialized initial baseline non-hardcoded pricing and commission framework",
                    "owner@samaki.africa",
                    "PAN-AFRICAN (ALL)"
            );
            auditLogRepository.save(initLog);
        }

        // 7. Seed Baseline Security Audit Log if empty
        if (securityAuditLogRepository.count() == 0) {
            SecurityAuditLog secInitLog = new SecurityAuditLog(
                    "SECURITY_SUBSYSTEM_INIT",
                    "SYSTEM",
                    "owner@samaki.africa",
                    "127.0.0.1",
                    "SUCCESS",
                    "Admin Security & Password Management module initialized with separate Owner & Developer roles."
            );
            securityAuditLogRepository.save(secInitLog);
        }

        // 8. Seed Baseline Operating Expense if empty (KSh 45,000 monthly maintenance & server infrastructure)
        if (expenseRepository.count() == 0) {
            PlatformOperatingExpense maint = new PlatformOperatingExpense(
                    "Monthly Cloud Server & Infrastructure Maintenance",
                    "MAINTENANCE",
                    new BigDecimal("45000.00"),
                    "KES",
                    LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM")),
                    "owner@samaki.africa",
                    "System server hosting, Render cloud container maintenance, PostgreSQL cluster, and domain operations."
            );
            expenseRepository.save(maint);
        }
    }

    private void seedSubscriptionPackage(String code, String name, String desc, String target,
                                         BigDecimal monthly, BigDecimal annual, String currency,
                                         String benefits, boolean active, BigDecimal promo,
                                         BigDecimal discount, LocalDateTime expiry, int trialDays) {
        SubscriptionPackage p = new SubscriptionPackage();
        p.setCode(code);
        p.setName(name);
        p.setDescription(desc);
        p.setTierTarget(target);
        p.setMonthlyPrice(monthly);
        p.setAnnualPrice(annual);
        p.setCurrency(currency);
        p.setBenefits(benefits);
        p.setActive(active);
        p.setPromoPrice(promo);
        p.setDiscountPercentage(discount);
        p.setPromoExpiryDate(expiry);
        p.setFreeTrialDays(trialDays);
        subscriptionPackageRepository.save(p);
    }

    private void ensureOrReduceDefaultCommission(String category, String label, String country,
                                                 BigDecimal previousDefaultRate, BigDecimal newRate,
                                                 BigDecimal min, BigDecimal max, String currency, String notes) {
        var existing = commissionSettingRepository.findByCategoryAndCountryCode(category, country);
        if (existing.isEmpty()) {
            seedCommission(category, label, country, newRate, min, max, currency, notes);
        } else {
            CommissionSetting s = existing.get();
            if ("owner@samaki.africa".equalsIgnoreCase(s.getUpdatedBy())
                    && s.getRatePercentage() != null
                    && s.getRatePercentage().compareTo(previousDefaultRate) == 0) {
                s.setRatePercentage(newRate);
                s.setNotes(notes);
                commissionSettingRepository.save(s);
            }
        }
    }

    private void ensureCommission(String category, String label, String country, BigDecimal rate,
                                  BigDecimal min, BigDecimal max, String currency, String notes) {
        if (commissionSettingRepository.findByCategoryAndCountryCode(category, country).isEmpty()) {
            seedCommission(category, label, country, rate, min, max, currency, notes);
        }
    }

    private void seedCommission(String category, String label, String country, BigDecimal rate,
                                BigDecimal min, BigDecimal max, String currency, String notes) {
        CommissionSetting c = new CommissionSetting();
        c.setCategory(category);
        c.setCategoryLabel(label);
        c.setCountryCode(country);
        c.setRatePercentage(rate);
        c.setMinAmount(min);
        c.setMaxAmount(max);
        c.setCurrency(currency);
        c.setActive(true);
        c.setNotes(notes);
        c.setUpdatedBy("owner@samaki.africa");
        commissionSettingRepository.save(c);
    }

    private void seedFee(String category, String key, String name, String desc,
                         BigDecimal amount, String currency, String unit) {
        PlatformFeeSetting f = new PlatformFeeSetting();
        f.setFeeCategory(category);
        f.setFeeKey(key);
        f.setName(name);
        f.setDescription(desc);
        f.setAmount(amount);
        f.setCurrency(currency);
        f.setBillingUnit(unit);
        f.setActive(true);
        f.setUpdatedBy("owner@samaki.africa");
        platformFeeSettingRepository.save(f);
    }

    private void createListing(User fisher, String fishType, String quality, Double quantityKg, Integer fishPerKg,
                               BigDecimal pricePerKg, String currency, String country, String ground, String site,
                               ListingStatus status, String terms, String desc, String img) {
        Listing l = new Listing();
        l.setFisher(fisher);
        l.setFishType(fishType);
        l.setQuality(quality);
        l.setQuantityKg(quantityKg);
        l.setFishPerKg(fishPerKg);
        l.setPricePerKg(pricePerKg);
        l.setCurrency(currency);
        l.setCountry(country);
        l.setFishingGround(ground);
        l.setLandingSite(site);
        l.setStatus(status);
        l.setTerms(terms);
        l.setDescription(desc);
        l.setImageUrl(img);
      
        //listingRepository.save(l);

    }
}
