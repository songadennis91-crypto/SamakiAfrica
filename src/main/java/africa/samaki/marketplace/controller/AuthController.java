package africa.samaki.marketplace.controller;

import africa.samaki.marketplace.model.*;
import africa.samaki.marketplace.repository.*;
import africa.samaki.marketplace.service.ChatService;
import africa.samaki.marketplace.service.DeliveryService;
import africa.samaki.marketplace.service.NotificationService;
import africa.samaki.marketplace.service.WalletService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;

@Controller
public class AuthController {

    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserLoginSessionRepository sessionRepository;
    private final OrderRepository orderRepository;
    private final DeliveryService deliveryService;
    private final ChatService chatService;
    private final WalletService walletService;
    private final NotificationService notificationService;
    private final SellerReviewRepository sellerReviewRepository;

    public AuthController(UserRepository userRepository,
                          ListingRepository listingRepository,
                          PasswordEncoder passwordEncoder,
                          UserLoginSessionRepository sessionRepository,
                          OrderRepository orderRepository,
                          DeliveryService deliveryService,
                          ChatService chatService,
                          WalletService walletService,
                          NotificationService notificationService,
                          SellerReviewRepository sellerReviewRepository) {
        this.userRepository = userRepository;
        this.listingRepository = listingRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionRepository = sessionRepository;
        this.orderRepository = orderRepository;
        this.deliveryService = deliveryService;
        this.chatService = chatService;
        this.walletService = walletService;
        this.notificationService = notificationService;
        this.sellerReviewRepository = sellerReviewRepository;
    }

    @GetMapping("/")
    public String home(
            @RequestParam(required = false) String buyerHub,
            @RequestParam(required = false) Double buyerLat,
            @RequestParam(required = false) Double buyerLng,
            HttpSession session,
            Principal principal,
            Model model) {
        User currentUser = principal != null ? userRepository.findByEmail(principal.getName()).orElse(null) : null;
        if (currentUser != null) {
            model.addAttribute("currentUser", currentUser);
        }

        double[] buyerCoords = resolveBuyerCoordinates(buyerHub, buyerLat, buyerLng, session, currentUser, model);

        List<Listing> recentListings = listingRepository.findTop6ByCountryIgnoreCaseAndStatusNotOrderByCreatedAtDesc("Kenya", ListingStatus.SOLD);
        if (recentListings.isEmpty()) {
            recentListings = listingRepository.findTop6ByStatusNotOrderByCreatedAtDesc(ListingStatus.SOLD);
        }
        recentListings.forEach(l -> AfricanFisheries.populateListingLocationAndDistance(l, buyerCoords[0], buyerCoords[1]));

        model.addAttribute("recentListings", recentListings);
        model.addAttribute("totalListings", listingRepository.countByCountryIgnoreCaseAndStatusNot("Kenya", ListingStatus.SOLD));
        model.addAttribute("kenyaBasins", AfricanFisheries.getKenyaBasins());
        model.addAttribute("kenyaLandingHubs", AfricanFisheries.getKenyaLandingHubs());
        model.addAttribute("kenyanRegions", AfricanFisheries.getKenyanRegions());
        model.addAttribute("kenyaGeoHubs", AfricanFisheries.getKenyaGeoHubs());
        model.addAttribute("kenyaCatalogue", AfricanFisheries.getKenyaFishCatalogue());
        model.addAttribute("majorBasins", AfricanFisheries.getMajorBasins());
        model.addAttribute("africanCountries", AfricanFisheries.getAllCountries());
        return "index";
    }

    static double[] resolveBuyerCoordinates(String buyerHub, Double buyerLat, Double buyerLng,
                                            HttpSession session, User currentUser, Model model) {
        Double resolvedLat = null;
        Double resolvedLng = null;
        String label = null;

        if (buyerLat != null && buyerLng != null) {
            resolvedLat = buyerLat;
            resolvedLng = buyerLng;
            label = (buyerHub != null && !buyerHub.isBlank()) ? buyerHub.trim() : "Your GPS Location";
        } else if (buyerHub != null && !buyerHub.isBlank()) {
            AfricanFisheries.GeoHub hub = AfricanFisheries.findGeoHub(buyerHub);
            if (hub != null) {
                resolvedLat = hub.getLatitude();
                resolvedLng = hub.getLongitude();
                label = hub.getName();
            }
        }

        if (resolvedLat != null && resolvedLng != null) {
            if (session != null) {
                session.setAttribute("buyerLat", resolvedLat);
                session.setAttribute("buyerLng", resolvedLng);
                session.setAttribute("buyerLocationLabel", label);
            }
        } else if (session != null && session.getAttribute("buyerLat") instanceof Double sLat
                && session.getAttribute("buyerLng") instanceof Double sLng) {
            resolvedLat = sLat;
            resolvedLng = sLng;
            Object sLabel = session.getAttribute("buyerLocationLabel");
            label = sLabel != null ? sLabel.toString() : "Your Location";
        } else if (currentUser != null && currentUser.getLatitude() != null && currentUser.getLongitude() != null) {
            resolvedLat = currentUser.getLatitude();
            resolvedLng = currentUser.getLongitude();
            label = currentUser.getCounty() != null ? currentUser.getCounty() : "Your Saved Location";
        } else {
            resolvedLat = -1.2864; // Default Kenya central reference (Nairobi)
            resolvedLng = 36.8172;
            label = "Nairobi";
        }

        if (model != null) {
            model.addAttribute("buyerLat", resolvedLat);
            model.addAttribute("buyerLng", resolvedLng);
            model.addAttribute("buyerLocationLabel", label);
        }
        return new double[]{resolvedLat, resolvedLng};
    }

    @GetMapping("/privacy-policy")
    public String privacyPolicy() {
        return "privacy-policy";
    }

    @GetMapping("/login")
    public String login(Principal principal) {
        if (principal != null) {
            return "redirect:/dashboard";
        }
        return "login";
    }

    private void populateSignupModel(Model model) {
        model.addAttribute("africanCountries", AfricanFisheries.getAllCountries());
        model.addAttribute("sellerTiers", SellerTier.values());
        model.addAttribute("kenyaGeoHubs", AfricanFisheries.getKenyaGeoHubs());
        model.addAttribute("kenyanRegions", AfricanFisheries.getKenyanRegions());
    }

    @GetMapping("/signup")
    public String signupForm(@RequestParam(required = false) Role role, Principal principal, Model model) {
        if (principal != null) {
            return "redirect:/dashboard";
        }
        User user = new User();
        user.setCountry("Kenya");
        user.setPreferredCurrency("KES");
        if (role == Role.FISHER || role == Role.BUYER || role == Role.MIDDLEMAN || role == Role.RIDER) {
            user.setRole(role);
        }
        model.addAttribute("user", user);
        populateSignupModel(model);
        return "signup";
    }

    @PostMapping("/signup")
    public String signup(@ModelAttribute("user") User user,
                         @RequestParam(required = false) SellerTier sellerTier,
                         Model model) {
        if (user.getRole() == null || user.getRole() == Role.ADMIN || user.getRole() == Role.OWNER || user.getRole() == Role.SYSTEM_DEVELOPER) {
            model.addAttribute("error", "Please select whether you are a Fish Seller, Buyer, Middleman or Delivery Personnel.");
            populateSignupModel(model);
            return "signup";
        }
        if (userRepository.existsByPhone(user.getPhone())) {
            model.addAttribute("error", "This phone number is already registered.");
            populateSignupModel(model);
            return "signup";
        }
        if (userRepository.existsByEmail(user.getEmail())) {
            model.addAttribute("error", "This email is already registered.");
            populateSignupModel(model);
            return "signup";
        }

        if (user.getRole() == Role.FISHER) {
            user.setSellerTier(sellerTier != null ? sellerTier : SellerTier.SMALL_SCALE);
            user.setFreeIntroTradesLeft(3); // 3 introductory free transactions
        }
        if (user.getPreferredCurrency() == null || user.getPreferredCurrency().isBlank()) {
            user.setPreferredCurrency(AfricanFisheries.getCurrencyForCountry(
                    user.getCountry() != null ? user.getCountry() : "Kenya"));
        }
        if (user.getCounty() != null && !user.getCounty().isBlank()) {
            AfricanFisheries.GeoHub hub = AfricanFisheries.findGeoHub(user.getCounty());
            if (hub != null) {
                if (user.getRegion() == null || user.getRegion().isBlank()) {
                    user.setRegion(hub.getRegion());
                }
                if (user.getLatitude() == null || user.getLongitude() == null) {
                    user.setLatitude(hub.getLatitude());
                    user.setLongitude(hub.getLongitude());
                }
            }
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        userRepository.save(user);
        return "redirect:/login?registered";
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Principal principal, Model model) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        model.addAttribute("currentUser", user);
        model.addAttribute("name", user.getFullName());
        model.addAttribute("userRole", user.getRole());
        model.addAttribute("majorBasins", AfricanFisheries.getMajorBasins());
        model.addAttribute("unreadMessagesCount", chatService.getUnreadCount(user));
        model.addAttribute("unreadNotificationsCount", notificationService.getUnreadCount(user));

        if (user.isAdmin()) {
            // ADMIN / OWNER / SYSTEM_DEVELOPER MASTER OVERVIEW
            model.addAttribute("isAdminView", true);
            model.addAttribute("isFisherView", false);
            model.addAttribute("isBuyerView", false);
            model.addAttribute("isMiddlemanView", false);
            model.addAttribute("isRiderView", false);

            long totalUsers = userRepository.count();
            long totalFishers = userRepository.countByRole(Role.FISHER);
            long totalBuyers = userRepository.countByRole(Role.BUYER);
            long totalRiders = userRepository.countByRole(Role.RIDER);
            long totalMiddlemen = userRepository.countByRole(Role.MIDDLEMAN);
            long totalListings = listingRepository.count();
            long activeListings = listingRepository.countByStatusNot(ListingStatus.SOLD);

            List<Listing> allListings = listingRepository.findAllByOrderByCreatedAtDesc();
            double totalPlatformWeightKg = allListings.stream()
                    .filter(l -> l.getStatus() != ListingStatus.SOLD)
                    .mapToDouble(l -> l.getQuantityKg() != null ? l.getQuantityKg() : 0.0)
                    .sum();

            long activeSessionsCount = sessionRepository.findAllByActiveTrueOrderByLastAccessTimeDesc().size();

            model.addAttribute("totalUsers", totalUsers);
            model.addAttribute("totalFishers", totalFishers);
            model.addAttribute("totalBuyers", totalBuyers);
            model.addAttribute("totalRiders", totalRiders);
            model.addAttribute("totalMiddlemen", totalMiddlemen);
            model.addAttribute("totalListings", totalListings);
            model.addAttribute("activeListings", activeListings);
            model.addAttribute("totalPlatformWeightKg", totalPlatformWeightKg);
            model.addAttribute("activeSessionsCount", activeSessionsCount);
            model.addAttribute("recentGlobalListings", allListings.stream().limit(12).toList());
            model.addAttribute("allUsers", userRepository.findAllByOrderByFullNameAsc());
            model.addAttribute("statuses", ListingStatus.values());
        } else if (user.getRole() == Role.FISHER) {
            // SELLER DASHBOARD
            model.addAttribute("isAdminView", false);
            model.addAttribute("isFisherView", true);
            model.addAttribute("isBuyerView", false);
            model.addAttribute("isMiddlemanView", false);
            model.addAttribute("isRiderView", false);

            List<Listing> myListings = listingRepository.findByFisherOrderByCreatedAtDesc(user);
            long activeCatches = myListings.stream().filter(l -> l.getStatus() != ListingStatus.SOLD).count();
            double totalWeightKg = myListings.stream().mapToDouble(l -> l.getQuantityKg() != null ? l.getQuantityKg() : 0.0).sum();

            long receivedOrdersCount = orderRepository.countByListing_Fisher(user);
            long pendingOrdersCount = orderRepository.findByListing_FisherAndStatusOrderByCreatedAtDesc(user, OrderStatus.PENDING).size();

            List<SellerReview> sellerReviews = sellerReviewRepository.findBySellerOrderByCreatedAtDesc(user);
            double avgRating = sellerReviews.isEmpty() ? 0.0
                    : sellerReviews.stream().mapToInt(SellerReview::getRating).average().orElse(0.0);

            model.addAttribute("myListings", myListings);
            model.addAttribute("activeCatches", activeCatches);
            model.addAttribute("totalWeightKg", totalWeightKg);
            model.addAttribute("receivedOrdersCount", receivedOrdersCount);
            model.addAttribute("pendingOrdersCount", pendingOrdersCount);
            model.addAttribute("sellerReviewCount", sellerReviews.size());
            model.addAttribute("avgSellerRating", String.format(java.util.Locale.US, "%.1f", avgRating));
            model.addAttribute("statuses", ListingStatus.values());
            model.addAttribute("walletSummary", walletService.getWalletSummary(user));
        } else if (user.getRole() == Role.MIDDLEMAN) {
            // MIDDLEMAN DASHBOARD
            model.addAttribute("isAdminView", false);
            model.addAttribute("isFisherView", false);
            model.addAttribute("isBuyerView", false);
            model.addAttribute("isMiddlemanView", true);
            model.addAttribute("isRiderView", false);

            List<Listing> availableCatches = listingRepository.findTop6ByCountryIgnoreCaseAndStatusNotOrderByCreatedAtDesc("Kenya", ListingStatus.SOLD);
            if (availableCatches.isEmpty()) {
                availableCatches = listingRepository.findTop6ByStatusNotOrderByCreatedAtDesc(ListingStatus.SOLD);
            }
            double[] buyerCoords = resolveBuyerCoordinates(null, null, null, session, user, model);
            availableCatches.forEach(l -> AfricanFisheries.populateListingLocationAndDistance(l, buyerCoords[0], buyerCoords[1]));
            model.addAttribute("availableCatches", availableCatches);
            model.addAttribute("walletSummary", walletService.getWalletSummary(user));
        } else if (user.getRole() == Role.RIDER) {
            // DELIVERY PERSONNEL DASHBOARD
            model.addAttribute("isAdminView", false);
            model.addAttribute("isFisherView", false);
            model.addAttribute("isBuyerView", false);
            model.addAttribute("isMiddlemanView", false);
            model.addAttribute("isRiderView", true);

            long availableJobsCount = deliveryService.getAvailableJobs().size();
            long myActiveJobsCount = deliveryService.getRiderJobs(user).stream()
                    .filter(j -> j.getStatus() == DeliveryStatus.ASSIGNED || j.getStatus() == DeliveryStatus.PICKED_UP)
                    .count();
            long completedDeliveriesCount = deliveryService.getRiderJobs(user).stream()
                    .filter(j -> j.getStatus() == DeliveryStatus.COMPLETED)
                    .count();

            model.addAttribute("availableJobsCount", availableJobsCount);
            model.addAttribute("myActiveJobsCount", myActiveJobsCount);
            model.addAttribute("completedDeliveriesCount", completedDeliveriesCount);
            model.addAttribute("walletSummary", walletService.getWalletSummary(user));
        } else {
            // BUYER DASHBOARD
            model.addAttribute("isAdminView", false);
            model.addAttribute("isFisherView", false);
            model.addAttribute("isBuyerView", true);
            model.addAttribute("isMiddlemanView", false);
            model.addAttribute("isRiderView", false);

            List<Listing> availableCatches = listingRepository.findTop6ByCountryIgnoreCaseAndStatusNotOrderByCreatedAtDesc("Kenya", ListingStatus.SOLD);
            if (availableCatches.isEmpty()) {
                availableCatches = listingRepository.findTop6ByStatusNotOrderByCreatedAtDesc(ListingStatus.SOLD);
            }
            double[] buyerCoords = resolveBuyerCoordinates(null, null, null, session, user, model);
            availableCatches.forEach(l -> AfricanFisheries.populateListingLocationAndDistance(l, buyerCoords[0], buyerCoords[1]));
            long myOrdersCount = orderRepository.countByBuyer(user);

            model.addAttribute("availableCatches", availableCatches);
            model.addAttribute("myOrdersCount", myOrdersCount);
            model.addAttribute("kenyaHubCount", AfricanFisheries.getKenyaGeoHubs().size());
            model.addAttribute("walletSummary", walletService.getWalletSummary(user));
        }

        return "dashboard";
    }
}
