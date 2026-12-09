package africa.samaki.marketplace.controller;

import africa.samaki.marketplace.model.*;
import africa.samaki.marketplace.repository.*;
import africa.samaki.marketplace.service.CommissionService;
import africa.samaki.marketplace.service.DeliveryService;
import africa.samaki.marketplace.service.NotificationService;
import africa.samaki.marketplace.service.WalletService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDateTime;

@Controller
public class OrderController {

    private final OrderRepository orderRepository;
    private final ListingRepository listingRepository;
    private final UserRepository userRepository;
    private final DisputeRepository disputeRepository;
    private final CommissionService commissionService;
    private final DeliveryService deliveryService;
    private final WalletService walletService;
    private final NotificationService notificationService;

    public OrderController(OrderRepository orderRepository,
                           ListingRepository listingRepository,
                           UserRepository userRepository,
                           DisputeRepository disputeRepository,
                           CommissionService commissionService,
                           DeliveryService deliveryService,
                           WalletService walletService,
                           NotificationService notificationService) {
        this.orderRepository = orderRepository;
        this.listingRepository = listingRepository;
        this.userRepository = userRepository;
        this.disputeRepository = disputeRepository;
        this.commissionService = commissionService;
        this.deliveryService = deliveryService;
        this.walletService = walletService;
        this.notificationService = notificationService;
    }

    @GetMapping("/listings/{id}/order")
    public String orderForm(@PathVariable Long id, Principal principal, Model model, RedirectAttributes redirectAttributes) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        Listing listing = listingRepository.findById(id).orElseThrow();

        if (listing.getFisher().getId().equals(user.getId())) {
            redirectAttributes.addFlashAttribute("errorMessage", "You cannot place an order on your own fish listing.");
            return "redirect:/listings/" + id;
        }

        model.addAttribute("listing", listing);
        model.addAttribute("currentUser", user);
        return "order-form";
    }

    @PostMapping("/listings/{id}/order")
    public String placeOrder(@PathVariable Long id,
                             @RequestParam Double quantityKg,
                             @RequestParam(defaultValue = "false") boolean deliveryRequired,
                             @RequestParam(required = false) String deliveryAddress,
                             Principal principal, Model model,
                             RedirectAttributes redirectAttributes) {
        User buyer = userRepository.findByEmail(principal.getName()).orElseThrow();
        Listing listing = listingRepository.findById(id).orElseThrow();

        if (listing.getFisher().getId().equals(buyer.getId())) {
            redirectAttributes.addFlashAttribute("errorMessage", "You cannot place an order on your own listing.");
            return "redirect:/listings/" + id;
        }

        Double moq = listing.getMinOrderQuantityKg() != null ? listing.getMinOrderQuantityKg() : 1.0;

        if (listing.getStatus() == ListingStatus.SOLD || quantityKg <= 0 || quantityKg > listing.getQuantityKg()) {
            model.addAttribute("listing", listing);
            model.addAttribute("currentUser", buyer);
            model.addAttribute("error", "Please enter a valid quantity between " + moq + " kg and " + listing.getQuantityKg() + " kg.");
            return "order-form";
        }

        if (quantityKg < moq) {
            model.addAttribute("listing", listing);
            model.addAttribute("currentUser", buyer);
            model.addAttribute("error", "The minimum order quantity for this catch is " + moq + " kg.");
            return "order-form";
        }

        if (deliveryRequired && (deliveryAddress == null || deliveryAddress.isBlank())) {
            model.addAttribute("listing", listing);
            model.addAttribute("currentUser", buyer);
            model.addAttribute("error", "Please provide a delivery address or landmark for the rider.");
            return "order-form";
        }

        Order order = new Order();
        order.setListing(listing);
        order.setBuyer(buyer);
        order.setQuantityKg(quantityKg);
        order.setTotalPrice(listing.getPricePerKg().multiply(BigDecimal.valueOf(quantityKg)));
        order.setDeliveryRequired(deliveryRequired);
        order.setDeliveryAddress(deliveryAddress);
        order.setStatus(OrderStatus.PENDING);

        // Pre-calculate expected commission and net preview transparently using quantity tier (<1kg: 1.5%, 1-10kg: 3.0%, >10kg: 3.5%)
        String country = listing.getCountry() != null ? listing.getCountry() : listing.getFisher().getCountry();
        CommissionService.CalculationResult commCalc = commissionService.calculate(listing.getFisher(), order.getTotalPrice(), country, quantityKg);
        order.setCommissionRate(commCalc.ratePercentage());
        order.setCommissionAmount(commCalc.commissionAmount());
        order.setSupplierNetAmount(commCalc.supplierNetAmount());
        order.setPromoApplied(commCalc.promoApplied());

        orderRepository.save(order);

        notificationService.notify(listing.getFisher(), "ORDER",
                "New Order #" + order.getId() + " (" + quantityKg + " kg)",
                buyer.getFullName() + " requested " + quantityKg + " kg of " + listing.getFishType() + ".",
                "/fisher/orders");

        redirectAttributes.addFlashAttribute("successMessage", "Order #" + order.getId() + " placed successfully! Awaiting seller acceptance.");
        return "redirect:/my-orders";
    }

    @GetMapping("/my-orders")
    public String myOrders(Principal principal, Model model) {
        User buyer = userRepository.findByEmail(principal.getName()).orElseThrow();
        model.addAttribute("orders", orderRepository.findByBuyerOrderByCreatedAtDesc(buyer));
        model.addAttribute("currentUser", buyer);
        return "my-orders";
    }

    @GetMapping("/fisher/orders")
    public String fisherOrders(Principal principal, Model model) {
        User fisher = userRepository.findByEmail(principal.getName()).orElseThrow();
        model.addAttribute("orders", orderRepository.findByListing_FisherOrderByCreatedAtDesc(fisher));
        model.addAttribute("currentUser", fisher);
        return "fisher-orders";
    }

    @PostMapping("/orders/{id}/accept")
    public String accept(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        Order order = orderRepository.findById(id).orElseThrow();
        Listing listing = order.getListing();

        if (listing.getFisher().getEmail().equals(principal.getName())
                && (order.getStatus() == OrderStatus.PENDING || order.getStatus() == OrderStatus.ORDER_CREATED)
                && listing.getQuantityKg() >= order.getQuantityKg()) {

            order.setStatus(OrderStatus.ACCEPTED);

            double left = listing.getQuantityKg() - order.getQuantityKg();
            listing.setQuantityKg(left);
            if (left <= 0) listing.setStatus(ListingStatus.SOLD);
            listingRepository.save(listing);

            if (order.isDeliveryRequired()) {
                deliveryService.createDeliveryJob(order);
            }

            orderRepository.save(order);
            notificationService.notify(order.getBuyer(), "ORDER",
                    "Order #" + order.getId() + " Accepted by Seller",
                    listing.getFisher().getFullName() + " accepted your order of " + order.getQuantityKg() + " kg (" + listing.getFishType() + "). You can now proceed to payment.",
                    "/my-orders");
            redirectAttributes.addFlashAttribute("successMessage", "Order #" + order.getId() + " accepted!");
        }
        return "redirect:/fisher/orders";
    }

    @PostMapping("/orders/{id}/decline")
    public String decline(@PathVariable Long id,
                          @RequestParam(required = false) String reason,
                          Principal principal, RedirectAttributes redirectAttributes) {
        Order order = orderRepository.findById(id).orElseThrow();
        if (order.getListing().getFisher().getEmail().equals(principal.getName())
                && (order.getStatus() == OrderStatus.PENDING || order.getStatus() == OrderStatus.ORDER_CREATED)) {
            order.setStatus(OrderStatus.DECLINED);
            order.setCancellationReason(reason != null ? reason : "Declined by seller");
            orderRepository.save(order);
            notificationService.notify(order.getBuyer(), "ORDER",
                    "Order #" + order.getId() + " Declined",
                    order.getCancellationReason(),
                    "/my-orders");
            redirectAttributes.addFlashAttribute("infoMessage", "Order #" + order.getId() + " declined. No commission charged.");
        }
        return "redirect:/fisher/orders";
    }

    @PostMapping("/orders/{id}/cancel")
    public String cancel(@PathVariable Long id,
                         @RequestParam(required = false) String reason,
                         Principal principal, RedirectAttributes redirectAttributes) {
        Order order = orderRepository.findById(id).orElseThrow();
        User buyer = userRepository.findByEmail(principal.getName()).orElseThrow();

        if (!order.getBuyer().getId().equals(buyer.getId())) {
            return "redirect:/my-orders";
        }
        if (order.getStatus() == OrderStatus.PENDING
                || order.getStatus() == OrderStatus.ORDER_CREATED
                || order.getStatus() == OrderStatus.ACCEPTED
                || order.getStatus() == OrderStatus.PAYMENT_PENDING) {
            // Restore listing stock if already deducted upon ACCEPT
            if (order.getStatus() == OrderStatus.ACCEPTED || order.getStatus() == OrderStatus.PAYMENT_PENDING) {
                Listing listing = order.getListing();
                listing.setQuantityKg(listing.getQuantityKg() + order.getQuantityKg());
                if (listing.getStatus() == ListingStatus.SOLD && listing.getQuantityKg() > 0) {
                    listing.setStatus(ListingStatus.READY);
                }
                listingRepository.save(listing);
            }
            order.setStatus(OrderStatus.CANCELLED);
            order.setCancellationReason(reason != null && !reason.isBlank() ? reason : "Cancelled by buyer");
            orderRepository.save(order);
            redirectAttributes.addFlashAttribute("infoMessage", "Order #" + order.getId() + " cancelled. No commission charged.");
        }
        return "redirect:/my-orders";
    }

    @PostMapping("/orders/{id}/dispatch")
    public String dispatch(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        Order order = orderRepository.findById(id).orElseThrow();
        if (order.getListing().getFisher().getEmail().equals(principal.getName())
                && (order.getStatus() == OrderStatus.ACCEPTED
                    || order.getStatus() == OrderStatus.PAYMENT_CONFIRMED
                    || order.getStatus() == OrderStatus.PROCESSING)) {
            order.setStatus(OrderStatus.DISPATCHED);
            order.setDispatchedAt(LocalDateTime.now());
            orderRepository.save(order);
            notificationService.notify(order.getBuyer(), "DELIVERY",
                    "Order #" + order.getId() + " Dispatched",
                    order.getListing().getFishType() + " has been dispatched and is in transit.",
                    "/my-orders");
            redirectAttributes.addFlashAttribute("successMessage", "Order #" + order.getId() + " marked as Dispatched / In Transit.");
        }
        return "redirect:/fisher/orders";
    }

    @PostMapping("/orders/{id}/complete")
    public String complete(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        Order order = orderRepository.findById(id).orElseThrow();
        User currentUser = userRepository.findByEmail(principal.getName()).orElseThrow();

        boolean isParticipant = order.getBuyer().getId().equals(currentUser.getId())
                || order.getListing().getFisher().getId().equals(currentUser.getId());

        if (!isParticipant) {
            return "redirect:/dashboard";
        }

        // Guard against duplicate completion or completing cancelled/declined/refunded orders
        if (order.getStatus() == OrderStatus.COMPLETED
                || order.getStatus() == OrderStatus.CANCELLED
                || order.getStatus() == OrderStatus.DECLINED
                || order.getStatus() == OrderStatus.REFUNDED) {
            redirectAttributes.addFlashAttribute("infoMessage", "Order #" + order.getId() + " is already in status: " + order.getStatus());
            return currentUser.isSeller() ? "redirect:/fisher/orders" : "redirect:/my-orders";
        }

        order.setStatus(OrderStatus.COMPLETED);
        order.setDeliveredAt(LocalDateTime.now());
        order.setCompletedAt(LocalDateTime.now());

        // Idempotent commission application & ledger recording
        commissionService.applyCommissionOnOrder(order);
        orderRepository.save(order);
        walletService.recordOrderCompletion(order);

        notificationService.notify(order.getBuyer(), "ORDER",
                "Order #" + order.getId() + " Completed",
                "Transaction completed. Your electronic receipt is ready.",
                "/orders/" + order.getId() + "/receipt");
        notificationService.notify(order.getListing().getFisher(), "ORDER",
                "Order #" + order.getId() + " Completed",
                "Net settlement updated in your wallet ledger.",
                "/my-wallet");

        redirectAttributes.addFlashAttribute("successMessage", "Order #" + order.getId() + " completed! Financial ledger updated.");
        return currentUser.isSeller() ? "redirect:/fisher/orders" : "redirect:/my-orders";
    }

    @PostMapping("/orders/{id}/dispute")
    public String openDispute(@PathVariable Long id,
                              @RequestParam String subject,
                              @RequestParam String description,
                              Principal principal,
                              RedirectAttributes redirectAttributes) {
        Order order = orderRepository.findById(id).orElseThrow();
        User currentUser = userRepository.findByEmail(principal.getName()).orElseThrow();

        if (!order.getBuyer().getId().equals(currentUser.getId())
                && !order.getListing().getFisher().getId().equals(currentUser.getId())) {
            return "redirect:/dashboard";
        }

        Dispute dispute = new Dispute();
        dispute.setOrder(order);
        dispute.setRaisedBy(currentUser);
        dispute.setSubject(subject);
        dispute.setDescription(description);
        dispute.setStatus("OPEN");
        disputeRepository.save(dispute);

        order.setStatus(OrderStatus.DISPUTED);
        orderRepository.save(order);

        redirectAttributes.addFlashAttribute("infoMessage", "Dispute logged for Order #" + order.getId() + ".");
        return currentUser.isSeller() ? "redirect:/fisher/orders" : "redirect:/my-orders";
    }

    @GetMapping("/orders/{id}/receipt")
    public String receipt(@PathVariable Long id, Principal principal, Model model) {
        Order order = orderRepository.findById(id).orElseThrow();
        User currentUser = userRepository.findByEmail(principal.getName()).orElseThrow();

        // STRICT PRIVACY: Only the buyer or seller involved in this transaction can view the personal order receipt.
        // System owner / admins cannot inspect private user receipts.
        boolean isBuyer = order.getBuyer().getId().equals(currentUser.getId());
        boolean isSeller = order.getListing().getFisher().getId().equals(currentUser.getId());
        if (!isBuyer && !isSeller) {
            return "redirect:/dashboard";
        }

        model.addAttribute("order", order);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("isBuyer", isBuyer);
        return "order-receipt";
    }
}
