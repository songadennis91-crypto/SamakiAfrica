package africa.samaki.marketplace;

import africa.samaki.marketplace.model.*;
import africa.samaki.marketplace.repository.*;
import africa.samaki.marketplace.service.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MarketplaceUpgradeTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private ListingRepository listingRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private CommissionRecordRepository commissionRecordRepository;
    @Autowired private UserWalletTransactionRepository walletRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Autowired private CommissionService commissionService;
    @Autowired private WalletService walletService;
    @Autowired private DeliveryService deliveryService;
    @Autowired private PaymentService paymentService;
    @Autowired private ChatService chatService;
    @Autowired private PlatformRevenueService platformRevenueService;
    @Autowired private MediaAssetRepository mediaAssetRepository;
    @Autowired private DisputeRepository disputeRepository;
    @Autowired private SupportInquiryRepository supportInquiryRepository;

    private static final byte[] MINIMAL_VALID_PNG = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
            0x08, 0x06, 0x00, 0x00, 0x00, 0x1F, 0x15, (byte) 0xC4, (byte) 0x89,
            0x00, 0x00, 0x00, 0x0A, 0x49, 0x44, 0x41, 0x54,
            0x78, (byte) 0x9C, 0x63, 0x00, 0x01, 0x00, 0x00, 0x05, 0x00, 0x01,
            0x0D, 0x0A, 0x2D, (byte) 0xB4,
            0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44,
            (byte) 0xAE, 0x42, 0x60, (byte) 0x82
    };

    private String uploadTestPhoto(User seller, String filename) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", filename, "image/png", MINIMAL_VALID_PNG);
        String json = mockMvc.perform(multipart("/media/upload").file(file).with(csrf())
                        .with(user(seller.getEmail()).roles("FISHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.storage").value("persistent-db"))
                .andReturn().getResponse().getContentAsString();
        int idx = json.indexOf("/uploads/");
        assertTrue(idx > 0, "Expected permanent /uploads/ URL in response: " + json);
        int end = json.indexOf('"', idx);
        return json.substring(idx, end);
    }

    private User createUser(String prefix, Role role, SellerTier tier) {
        String uniq = UUID.randomUUID().toString().substring(0, 8);
        User u = new User();
        u.setFullName(prefix + " " + uniq);
        u.setEmail(prefix.toLowerCase() + "." + uniq + "@samaki.test");
        u.setPhone("+2547" + (10000000 + Math.abs(uniq.hashCode()) % 89999999));
        u.setPassword(passwordEncoder.encode("secret123"));
        u.setRole(role);
        u.setCountry("Kenya");
        if (tier != null) {
            u.setSellerTier(tier);
        }
        return userRepository.save(u);
    }

    private Listing createListing(User seller, BigDecimal pricePerKg, double qtyKg) {
        Listing l = new Listing();
        l.setFisher(seller);
        l.setFishType("Lake Victoria Tilapia");
        l.setQuality("Fresh");
        l.setQuantityKg(qtyKg);
        l.setMinOrderQuantityKg(5.0);
        l.setPricePerKg(pricePerKg);
        l.setCurrency("KES");
        l.setCountry("Kenya");
        l.setFishingGround("Lake Victoria");
        l.setLandingSite("Mbita Pier");
        l.setStatus(ListingStatus.READY);
        return listingRepository.save(l);
    }

    @Test
    @DisplayName("Should support free registration for Seller, Buyer, Middleman, Rider and reject Admin signup")
    void testRoleRegistrationAndAdminProtection() throws Exception {
        String uniq = UUID.randomUUID().toString().substring(0, 6);

        int phoneSuffix = 100000 + Math.abs(uniq.hashCode()) % 899999;

        // Middleman signup succeeds
        mockMvc.perform(post("/signup").with(csrf())
                        .param("role", "MIDDLEMAN")
                        .param("fullName", "Broker Test " + uniq)
                        .param("phone", "+254788" + phoneSuffix)
                        .param("country", "Kenya")
                        .param("email", "broker." + uniq + "@samaki.test")
                        .param("password", "password123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        // Admin self-registration is blocked
        mockMvc.perform(post("/signup").with(csrf())
                        .param("role", "ADMIN")
                        .param("fullName", "Fake Admin")
                        .param("phone", "+254799" + phoneSuffix)
                        .param("country", "Kenya")
                        .param("email", "fakeadmin." + uniq + "@samaki.test")
                        .param("password", "password123"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("error"));
    }

    @Test
    @DisplayName("Should calculate 1.0%, 2.5%, 3.0% commissions, honor 3 free intro trades, and prevent duplicate charges")
    void testTierCommissionsIntroPromoAndIdempotency() {
        User smallSeller = createUser("Small", Role.FISHER, SellerTier.SMALL_SCALE);
        User midSeller = createUser("Middle", Role.FISHER, SellerTier.MIDDLE_LEVEL);
        User largeSeller = createUser("Large", Role.FISHER, SellerTier.WHOLESALE_LARGE);
        User owner = userRepository.findByEmail("owner@samaki.africa").orElseThrow();

        // Owner is always 0% exempt
        CommissionService.CalculationResult ownerRes = commissionService.calculate(owner, new BigDecimal("50000.00"));
        assertEquals(0, BigDecimal.ZERO.compareTo(ownerRes.commissionAmount()));

        // Exhaust 3 free intro trades for smallSeller
        Listing listing = createListing(smallSeller, new BigDecimal("500.00"), 1000.0);
        User buyer = createUser("Buyer", Role.BUYER, null);

        for (int i = 1; i <= 3; i++) {
            Order o = new Order();
            o.setListing(listing);
            o.setBuyer(buyer);
            o.setQuantityKg(10.0);
            o.setTotalPrice(new BigDecimal("5000.00"));
            o.setStatus(OrderStatus.COMPLETED);
            orderRepository.save(o);

            commissionService.applyCommissionOnOrder(o);
            orderRepository.save(o);

            assertTrue(o.isPromoApplied(), "Trade " + i + " should use intro promo");
            assertEquals(0, BigDecimal.ZERO.compareTo(o.getCommissionAmount()));
        }
        assertEquals(0, smallSeller.getFreeIntroTradesLeft());

        // 4th trade (< 1 kg lower customer) must charge 1.0% on KES 1,000 = KES 10.00
        Order fourth = new Order();
        fourth.setListing(listing);
        fourth.setBuyer(buyer);
        fourth.setQuantityKg(0.5);
        fourth.setTotalPrice(new BigDecimal("1000.00"));
        fourth.setStatus(OrderStatus.COMPLETED);
        orderRepository.save(fourth);

        commissionService.applyCommissionOnOrder(fourth);
        orderRepository.save(fourth);
        walletService.recordOrderCompletion(fourth);

        assertFalse(fourth.isPromoApplied());
        assertEquals(0, new BigDecimal("1.00").compareTo(fourth.getCommissionRate()));
        assertEquals(0, new BigDecimal("10.00").compareTo(fourth.getCommissionAmount()));
        assertEquals(0, new BigDecimal("990.00").compareTo(fourth.getSupplierNetAmount()));

        // Duplicate invocation must NOT create a second commission or second wallet entry
        long commCountBefore = commissionRecordRepository.count();
        long walletCountBefore = walletRepository.count();
        commissionService.applyCommissionOnOrder(fourth);
        walletService.recordOrderCompletion(fourth);
        assertEquals(commCountBefore, commissionRecordRepository.count());
        assertEquals(walletCountBefore, walletRepository.count());

        // Middleman (1 to 10 kg -> 2.5%) and Wholesale (> 10 kg -> 3.0%) order quantity tiers
        CommissionService.CalculationResult midOrderRes = commissionService.calculate(smallSeller, new BigDecimal("10000.00"), "Kenya", 1.0);
        CommissionService.CalculationResult tenKgRes = commissionService.calculate(smallSeller, new BigDecimal("10000.00"), "Kenya", 10.0);
        CommissionService.CalculationResult wholesaleOrderRes = commissionService.calculate(smallSeller, new BigDecimal("10000.00"), "Kenya", 10.5);
        assertEquals(0, new BigDecimal("250.00").compareTo(midOrderRes.commissionAmount()));
        assertEquals(0, new BigDecimal("250.00").compareTo(tenKgRes.commissionAmount()));
        assertEquals(0, new BigDecimal("300.00").compareTo(wholesaleOrderRes.commissionAmount()));
    }

    @Test
    @DisplayName("Should execute full delivery workflow with PIN verification and wallet credits")
    void testDeliveryWorkflowWithPin() {
        User seller = createUser("SellerDel", Role.FISHER, SellerTier.SMALL_SCALE);
        seller.setFreeIntroTradesLeft(0);
        userRepository.save(seller);
        User buyer = createUser("BuyerDel", Role.BUYER, null);
        User rider = createUser("RiderDel", Role.RIDER, null);
        Listing listing = createListing(seller, new BigDecimal("400.00"), 100.0);

        Order order = new Order();
        order.setListing(listing);
        order.setBuyer(buyer);
        order.setQuantityKg(25.0);
        order.setTotalPrice(new BigDecimal("10000.00"));
        order.setDeliveryRequired(true);
        order.setDeliveryAddress("Kisumu Market");
        order.setStatus(OrderStatus.ACCEPTED);
        orderRepository.save(order);

        DeliveryJob job = deliveryService.createDeliveryJob(order);
        assertEquals(DeliveryStatus.REQUESTED, job.getStatus());
        assertNotNull(job.getConfirmationPin());

        deliveryService.acceptJob(job.getId(), rider);
        deliveryService.markPickedUp(job.getId(), rider);

        // Wrong PIN rejected
        assertThrows(IllegalArgumentException.class, () ->
                deliveryService.confirmDelivery(job.getId(), rider, "0000"));

        // Correct PIN completes delivery, credits seller & rider
        DeliveryJob done = deliveryService.confirmDelivery(job.getId(), rider, job.getConfirmationPin());
        assertEquals(DeliveryStatus.COMPLETED, done.getStatus());
        assertEquals(OrderStatus.COMPLETED, orderRepository.findById(order.getId()).orElseThrow().getStatus());
        assertFalse(walletService.getUserLedger(rider).isEmpty());
        assertFalse(walletService.getUserLedger(seller).isEmpty());
    }

    @Test
    @DisplayName("Should enforce idempotent payment callbacks and real (non-fabricated) platform revenue")
    void testPaymentsIdempotencyAndRealPlatformRevenue() {
        User seller = createUser("PaySeller", Role.FISHER, SellerTier.SMALL_SCALE);
        BigDecimal beforeSubRev = platformRevenueService.getPlatformFinancials().subscriptionRevenue();

        Payment subPay = paymentService.initiateSubscriptionPayment(seller, "SELLER_PRO", PaymentProvider.MPESA_DARAJA, seller.getPhone());
        assertEquals(PaymentStatus.PENDING_CONFIRMATION, subPay.getStatus());

        // Subscription revenue must NOT be counted before payment succeeds
        assertEquals(0, beforeSubRev.compareTo(platformRevenueService.getPlatformFinancials().subscriptionRevenue()));

        // First callback confirms payment and activates subscription
        Payment confirmed = paymentService.processPaymentCallback(subPay.getTransactionReference(), true, "UBA999111", null);
        assertEquals(PaymentStatus.SUCCESSFUL, confirmed.getStatus());
        assertTrue(userRepository.findById(seller.getId()).orElseThrow().isSubscriptionActive());

        // Duplicate callback is idempotent (does not add duplicate ledger entry)
        long ledgerCount = walletService.getUserLedger(seller).size();
        Payment duplicate = paymentService.processPaymentCallback(subPay.getTransactionReference(), true, "UBA999111", null);
        assertEquals(PaymentStatus.SUCCESSFUL, duplicate.getStatus());
        assertEquals(ledgerCount, walletService.getUserLedger(seller).size());

        // Subscription revenue increased by exactly KSh 1,500
        BigDecimal afterSubRev = platformRevenueService.getPlatformFinancials().subscriptionRevenue();
        assertEquals(0, beforeSubRev.add(new BigDecimal("1500.00")).compareTo(afterSubRev));
    }

    @Test
    @DisplayName("Should enforce strict privacy, RBAC, and Developer read-only controls")
    void testPrivacyAndSecurityBoundaries() throws Exception {
        User fisher = createUser("PrivFisher", Role.FISHER, SellerTier.SMALL_SCALE);
        User buyer = createUser("PrivBuyer", Role.BUYER, null);
        User owner = userRepository.findByEmail("owner@samaki.africa").orElseThrow();
        User developer = userRepository.findByEmail("developer@samaki.africa").orElseThrow();

        // 1. Ordinary users MUST be forbidden from Platform Revenue & Admin Operations
        mockMvc.perform(get("/admin/financial-control").with(user(fisher.getEmail()).roles("FISHER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/operations").with(user(buyer.getEmail()).roles("BUYER")))
                .andExpect(status().isForbidden());

        // 2. Developer can VIEW platform financials (read-only) but MUST be forbidden from modifying rates
        mockMvc.perform(get("/admin/financial-control").with(user(developer.getEmail()).roles("SYSTEM_DEVELOPER")))
                .andExpect(status().isOk());
        mockMvc.perform(post("/admin/financial-control/expenses/add").with(csrf())
                        .with(user(developer.getEmail()).roles("SYSTEM_DEVELOPER"))
                        .param("expenseTitle", "Unauthorized")
                        .param("category", "MAINTENANCE")
                        .param("amount", "1000"))
                .andExpect(status().isForbidden());

        // 3. Private user wallet receipt cannot be viewed by another user or even the system owner
        walletService.recordSubscriptionPayment(fisher, "All Fish Sellers Plan", new BigDecimal("1500.00"), "KES");
        List<UserWalletTransaction> txns = walletService.getUserLedger(fisher);
        String receipt = txns.get(0).getReceiptNumber();

        mockMvc.perform(get("/my-wallet/receipt/" + receipt).with(user(buyer.getEmail()).roles("BUYER")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/my-wallet"));

        mockMvc.perform(get("/my-wallet/receipt/" + receipt).with(user(owner.getEmail()).roles("OWNER")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/my-wallet"));

        // 4. Private chats are restricted strictly to participants
        chatService.sendMessage(buyer, fisher.getId(), null, null, "Can we agree on 350 KES/kg?", null, "TEXT", new BigDecimal("350"));
        assertEquals(1, chatService.getConversation(fisher, buyer.getId()).size());
        assertEquals(0, chatService.getConversation(owner, buyer.getId()).size());
    }

    @Test
    @DisplayName("Should focus homepage, fish catalogue, and default listings on Kenya while preserving regional filters")
    void testKenyaMarketFocusHomepageAndCatalogue() throws Exception {
        User kenyaFisher = createUser("KenyaSeller", Role.FISHER, SellerTier.SMALL_SCALE);
        User nigeriaFisher = createUser("NigeriaSeller", Role.FISHER, SellerTier.SMALL_SCALE);
        nigeriaFisher.setCountry("Nigeria");
        userRepository.save(nigeriaFisher);

        Listing keListing = createListing(kenyaFisher, new BigDecimal("420.00"), 150.0);
        keListing.setFishType("Kisumu Cage Tilapia (Ngege)");
        keListing.setLandingSite("Dunga Beach (Kisumu)");
        listingRepository.save(keListing);

        Listing ngListing = new Listing();
        ngListing.setFisher(nigeriaFisher);
        ngListing.setFishType("Lagos Atlantic Croaker");
        ngListing.setQuality("Fresh");
        ngListing.setQuantityKg(200.0);
        ngListing.setMinOrderQuantityKg(10.0);
        ngListing.setPricePerKg(new BigDecimal("900.00"));
        ngListing.setCurrency("NGN");
        ngListing.setCountry("Nigeria");
        ngListing.setFishingGround("Gulf of Guinea");
        ngListing.setLandingSite("Lagos Wharf");
        ngListing.setStatus(ListingStatus.READY);
        listingRepository.save(ngListing);

        // Homepage renders Kenya catalogue & waters, FishQuest branding, and hides non-Kenyan showcases
        String homeHtml = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(homeHtml.contains("<title>FishQuest - Kenya's Live Fish Marketplace</title>"));
        assertTrue(homeHtml.contains("Fish<span class=\"text-gradient-orange\">Quest</span>"));
        assertTrue(homeHtml.contains("47 Counties"));
        assertTrue(homeHtml.contains("Kenya Coverage"));
        assertTrue(homeHtml.contains("Kenyan Fish Catalogue"));
        assertTrue(homeHtml.contains("Kenya's Major Fishing Grounds"));
        assertTrue(homeHtml.contains("Kisumu Cage Tilapia (Ngege)"));
        assertFalse(homeHtml.contains("Benguela Upwelling"));
        assertFalse(homeHtml.contains("Lagos Atlantic Croaker"));

        // /listings defaults to Kenya
        String listingsHtml = mockMvc.perform(get("/listings"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(listingsHtml.contains("Kenya Live Fish Marketplace"));
        assertTrue(listingsHtml.contains("Kisumu Cage Tilapia (Ngege)"));
        assertFalse(listingsHtml.contains("Lagos Atlantic Croaker"));

        // /login, /signup, and /manifest.webmanifest reflect FishQuest Kenya defaults
        String loginHtml = mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(loginHtml.contains("+254712345678 or you@email.com"));
        assertTrue(loginHtml.contains("Fish<span class=\"text-gradient-orange\">Quest</span>"));

        String signupHtml = mockMvc.perform(get("/signup"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(signupHtml.contains("+254"));
        assertTrue(signupHtml.contains("KES"));
        assertTrue(signupHtml.contains("Fish<span class=\"text-gradient-orange\">Quest</span>"));

        String manifestJson = mockMvc.perform(get("/manifest.webmanifest"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(manifestJson.contains("\"FishQuest\""));

        // Regional filter still works when explicitly requested
        String allHtml = mockMvc.perform(get("/listings").param("country", "ALL"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(allHtml.contains("Lagos Atlantic Croaker"));
    }

    @Test
    @DisplayName("Should expose seller catches across all regions and calculate distance from selling location")
    void testCrossRegionVisibilityAndDistanceCalculation() throws Exception {
        User coastSeller = createUser("CoastSeller", Role.FISHER, SellerTier.SMALL_SCALE);
        User nyanzaSeller = createUser("NyanzaSeller", Role.FISHER, SellerTier.SMALL_SCALE);
        String coastPhotoUrl = uploadTestPhoto(coastSeller, "snapper.png");
        String nyanzaPhotoUrl = uploadTestPhoto(nyanzaSeller, "tilapia.png");

        mockMvc.perform(post("/listings").with(csrf())
                        .with(user(coastSeller.getEmail()).roles("FISHER"))
                        .param("fishType", "Malindi Reef Red Snapper")
                        .param("quality", "Fresh")
                        .param("quantityKg", "120")
                        .param("minOrderQuantityKg", "5")
                        .param("pricePerKg", "680")
                        .param("currency", "KES")
                        .param("country", "Kenya")
                        .param("region", "Coast Region")
                        .param("county", "Kilifi")
                        .param("sellingLocation", "Malindi Old Port Jetty")
                        .param("fishingGround", "Indian Ocean")
                        .param("landingSite", "Malindi Old Port")
                        .param("imageUrl", coastPhotoUrl)
                        .param("status", "READY"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/listings").with(csrf())
                        .with(user(nyanzaSeller.getEmail()).roles("FISHER"))
                        .param("fishType", "Dunga Beach Nile Tilapia")
                        .param("quality", "Fresh")
                        .param("quantityKg", "200")
                        .param("minOrderQuantityKg", "5")
                        .param("pricePerKg", "390")
                        .param("currency", "KES")
                        .param("country", "Kenya")
                        .param("county", "Kisumu")
                        .param("fishingGround", "Lake Victoria")
                        .param("landingSite", "Dunga Beach (Kisumu)")
                        .param("imageUrl", nyanzaPhotoUrl)
                        .param("status", "READY"))
                .andExpect(status().is3xxRedirection());

        // Both regions visible on /listings across all regions + distance calculated from Mombasa
        String mombasaViewHtml = mockMvc.perform(get("/listings")
                        .param("buyerHub", "Mombasa Old Port")
                        .param("sortBy", "distanceAsc"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(mombasaViewHtml.contains("Malindi Reef Red Snapper"));
        assertTrue(mombasaViewHtml.contains("Dunga Beach Nile Tilapia"));
        assertTrue(mombasaViewHtml.contains("from Mombasa Old Port"));
        assertTrue(mombasaViewHtml.contains("Malindi Old Port Jetty"));
        // Malindi (~105 km from Mombasa) must appear before Kisumu (~670 km from Mombasa) when sorted nearest-first
        assertTrue(mombasaViewHtml.indexOf("Malindi Reef Red Snapper") < mombasaViewHtml.indexOf("Dunga Beach Nile Tilapia"));

        // Region filter narrows cleanly to Coast Region
        String coastOnlyHtml = mockMvc.perform(get("/listings").param("region", "Coast Region"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(coastOnlyHtml.contains("Malindi Reef Red Snapper"));
        assertFalse(coastOnlyHtml.contains("Dunga Beach Nile Tilapia"));

        // Detail page displays seller place of selling, region, and distance
        Listing coastListing = listingRepository.findByFisherOrderByCreatedAtDesc(coastSeller).get(0);
        assertNotNull(coastListing.getLatitude());
        assertNotNull(coastListing.getLongitude());
        String detailHtml = mockMvc.perform(get("/listings/" + coastListing.getId())
                        .param("buyerHub", "Mombasa Old Port"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(detailHtml.contains("Malindi Old Port Jetty"));
        assertTrue(detailHtml.contains("Coast Region"));
        assertTrue(detailHtml.contains("Distance from Mombasa Old Port"));
    }

    @Test
    @DisplayName("Section 4E: Permanent multi-photo upload, validation, and cross-account buyer visibility")
    void testEndToEndPhotoUploadAndCrossAccountPersistence() throws Exception {
        User seller = createUser("PhotoSeller", Role.FISHER, SellerTier.SMALL_SCALE);
        User buyer = createUser("PhotoBuyer", Role.BUYER, null);

        // 1. Reject fake/corrupted image upload (plain text disguised as .png)
        MockMultipartFile badFile = new MockMultipartFile("file", "fake.png", "image/png",
                "not-a-real-png".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/media/upload").file(badFile).with(csrf())
                        .with(user(seller.getEmail()).roles("FISHER")))
                .andExpect(status().isBadRequest());

        // 2. Reject publishing READY listing without real uploaded photo or with blob: URL
        mockMvc.perform(post("/listings").with(csrf())
                        .with(user(seller.getEmail()).roles("FISHER"))
                        .param("fishType", "Unphotographed Tilapia")
                        .param("quality", "Fresh")
                        .param("quantityKg", "50")
                        .param("pricePerKg", "400")
                        .param("currency", "KES")
                        .param("country", "Kenya")
                        .param("fishingGround", "Lake Victoria")
                        .param("imageUrl", "blob:https://fishquest.co.ke/temp-123")
                        .param("status", "READY"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("errorMessage"));

        // 3. Upload 2 valid fish photos (camera/gallery) permanently into PostgreSQL MediaAsset
        String photo1 = uploadTestPhoto(seller, "camera_tilapia_1.png");
        String photo2 = uploadTestPhoto(seller, "gallery_tilapia_2.png");
        assertTrue(mediaAssetRepository.findByFileName(photo1.replace("/uploads/", "")).isPresent());
        assertTrue(mediaAssetRepository.findByFileName(photo2.replace("/uploads/", "")).isPresent());

        // 4. Publish listing with multiple photos
        mockMvc.perform(post("/listings").with(csrf())
                        .with(user(seller.getEmail()).roles("FISHER"))
                        .param("fishType", "Mbita Dawn Tilapia Batch")
                        .param("quality", "Fresh")
                        .param("quantityKg", "160")
                        .param("minOrderQuantityKg", "5")
                        .param("pricePerKg", "410")
                        .param("currency", "KES")
                        .param("country", "Kenya")
                        .param("county", "Homa Bay")
                        .param("fishingGround", "Lake Victoria")
                        .param("landingSite", "Mbita Point")
                        .param("imageUrl", photo1)
                        .param("galleryImageUrls", photo1 + "\n" + photo2)
                        .param("status", "READY"))
                .andExpect(status().is3xxRedirection());

        Listing saved = listingRepository.findByFisherOrderByCreatedAtDesc(seller).get(0);
        assertEquals(2, saved.getPhotoCount());
        assertEquals(photo1, saved.getEffectiveImageUrl());

        // 5. Separate Buyer account opens listing & fetches both photos (simulating another device + page refresh)
        String buyerDetailHtml = mockMvc.perform(get("/listings/" + saved.getId())
                        .with(user(buyer.getEmail()).roles("BUYER")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(buyerDetailHtml.contains(photo1));
        assertTrue(buyerDetailHtml.contains(photo2));
        assertTrue(buyerDetailHtml.contains("photoLightboxModal"));

        byte[] served1 = mockMvc.perform(get(photo1).with(user(buyer.getEmail()).roles("BUYER")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andReturn().getResponse().getContentAsByteArray();
        assertArrayEquals(MINIMAL_VALID_PNG, served1);

        byte[] served2 = mockMvc.perform(get(photo2))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andReturn().getResponse().getContentAsByteArray();
        assertArrayEquals(MINIMAL_VALID_PNG, served2);
    }

    @Test
    @DisplayName("Section 5, 9, 12: Verification workflow, buyer reviews, seller reports, rider signup & support pages")
    void testVerificationReviewsReportsRiderSignupAndCredibilityPages() throws Exception {
        User seller = createUser("VerSeller", Role.FISHER, SellerTier.SMALL_SCALE);
        User buyer = createUser("VerBuyer", Role.BUYER, null);
        User owner = userRepository.findByEmail("owner@samaki.africa").orElseThrow();

        // 1. Seller submits verification doc -> MUST stay PENDING_REVIEW (never auto-verified)
        mockMvc.perform(post("/account/verification/submit").with(csrf())
                        .with(user(seller.getEmail()).roles("FISHER"))
                        .param("businessName", "Dunga Beach Co-op")
                        .param("verificationDocType", "BMU Membership Card")
                        .param("verificationIdLast4", "4821"))
                .andExpect(status().is3xxRedirection());
        User afterSubmit = userRepository.findById(seller.getId()).orElseThrow();
        assertFalse(afterSubmit.isVerifiedSupplier());
        assertEquals(UserVerificationStatus.PENDING_REVIEW, afterSubmit.getVerificationStatus());

        // 2. Only Admin/Owner approves verification -> verifiedSupplier becomes true
        mockMvc.perform(post("/admin/operations/users/" + seller.getId() + "/tier").with(csrf())
                        .with(user(owner.getEmail()).roles("OWNER"))
                        .param("sellerTier", "SMALL_SCALE")
                        .param("verifiedSupplier", "true")
                        .param("verificationNotes", "BMU card confirmed"))
                .andExpect(status().is3xxRedirection());
        User afterApprove = userRepository.findById(seller.getId()).orElseThrow();
        assertTrue(afterApprove.isVerifiedSupplier());
        assertEquals(UserVerificationStatus.VERIFIED, afterApprove.getVerificationStatus());

        // 3. Buyer leaves review and reports suspicious seller -> Admin disputes tab renders cleanly without NPE
        Listing l = createListing(afterApprove, new BigDecimal("450.00"), 90.0);
        mockMvc.perform(post("/sellers/" + afterApprove.getId() + "/review").with(csrf())
                        .with(user(buyer.getEmail()).roles("BUYER"))
                        .param("listingId", String.valueOf(l.getId()))
                        .param("rating", "5")
                        .param("comment", "Fresh tilapia delivered with ice."))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/sellers/" + afterApprove.getId() + "/report").with(csrf())
                        .with(user(buyer.getEmail()).roles("BUYER"))
                        .param("listingId", String.valueOf(l.getId()))
                        .param("subject", "Suspicious batch claim")
                        .param("description", "Checking report handling"))
                .andExpect(status().is3xxRedirection());
        assertFalse(disputeRepository.findAll().isEmpty());

        mockMvc.perform(get("/admin/operations").param("tab", "disputes")
                        .with(user(owner.getEmail()).roles("OWNER")))
                .andExpect(status().isOk());

        // 4. Rider signup with payoutAccount & preferredCurrency + preselected ?role=RIDER
        mockMvc.perform(get("/signup").param("role", "RIDER"))
                .andExpect(status().isOk());
        String uniq = UUID.randomUUID().toString().substring(0, 6);
        int phoneSuffix = 100000 + Math.abs(uniq.hashCode()) % 899999;
        mockMvc.perform(post("/signup").with(csrf())
                        .param("role", "RIDER")
                        .param("fullName", "Rider " + uniq)
                        .param("phone", "+254777" + phoneSuffix)
                        .param("country", "Kenya")
                        .param("county", "Kisumu")
                        .param("payoutAccount", "+254777" + phoneSuffix)
                        .param("preferredCurrency", "KES")
                        .param("email", "rider." + uniq + "@fishquest.test")
                        .param("password", "password123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        // 5. Public credibility pages & contact form persistence
        for (String path : List.of("/about", "/faq", "/contact", "/terms", "/policies", "/privacy-policy")) {
            mockMvc.perform(get(path)).andExpect(status().isOk());
        }
        mockMvc.perform(post("/contact").with(csrf())
                        .param("name", "Hotel Buyer")
                        .param("email", "hotel@fishquest.test")
                        .param("phone", "+254711000111")
                        .param("topic", "Wholesale Onboarding")
                        .param("message", "We need weekly tilapia supplies in Nairobi."))
                .andExpect(status().is3xxRedirection());
        assertFalse(supportInquiryRepository.findAll().isEmpty());

        mockMvc.perform(get("/admin/operations").param("tab", "support")
                        .with(user(owner.getEmail()).roles("OWNER")))
                .andExpect(status().isOk());
    }
}
