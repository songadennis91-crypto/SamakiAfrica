package africa.samaki.marketplace.controller;

import africa.samaki.marketplace.model.*;
import africa.samaki.marketplace.repository.*;
import africa.samaki.marketplace.service.CommissionService;
import africa.samaki.marketplace.service.DeliveryService;
import africa.samaki.marketplace.service.WalletService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.Optional;

@Controller
public class OrderController {

    private final OrderRepository orderRepository;
    private final ListingRepository listingRepository;
    private final UserRepository userRepository;
    private final CommissionService commissionService;
    private final DeliveryService deliveryService;
    private final WalletService walletService;

    public OrderController(OrderRepository orderRepository,
                           ListingRepository listingRepository,
                           UserRepository userRepository,
                           CommissionService commissionService,
                           DeliveryService deliveryService,
                           WalletService walletService) {
        this.orderRepository = orderRepository;
        this.listingRepository = listingRepository;
        this.userRepository = userRepository;
        this.commissionService = commissionService;
        this.deliveryService = deliveryService;
        this.walletService = walletService;
    }

    @GetMapping("/listings/{id}/order")
    public String orderForm(@PathVariable Long id, Principal principal, Model model) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        Listing listing = listingRepository.findById(id).orElseThrow();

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

        // Pre-calculate commission and net preview for auditable records
        CommissionService.CalculationResult commCalc = commissionService.calculate(listing.getFisher(), order.getTotalPrice());
        order.setCommissionRate(commCalc.ratePercentage());
        order.setCommissionAmount(commCalc.commissionAmount());
        order.setSupplierNetAmount(commCalc.supplierNetAmount());
        order.setPromoApplied(commCalc.promoApplied());

        orderRepository.save(order);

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

            // If delivery is needed, dispatch delivery job to riders
            if (order.isDeliveryRequired()) {
                deliveryService.createDeliveryJob(order);
            }

            orderRepository.save(order);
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
            redirectAttributes.addFlashAttribute("infoMessage", "Order #" + order.getId() + " declined.");
        }
        return "redirect:/fisher/orders";
    }

    @PostMapping("/orders/{id}/dispatch")
    public String dispatch(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        Order order = orderRepository.findById(id).orElseThrow();
        if (order.getListing().getFisher().getEmail().equals(principal.getName())) {
            order.setStatus(OrderStatus.DISPATCHED);
            order.setDispatchedAt(LocalDateTime.now());
            orderRepository.save(order);
            redirectAttributes.addFlashAttribute("successMessage", "Order #" + order.getId() + " marked as Dispatched / In Transit.");
        }
        return "redirect:/fisher/orders";
    }

    @PostMapping("/orders/{id}/complete")
    public String complete(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        Order order = orderRepository.findById(id).orElseThrow();
        User currentUser = userRepository.findByEmail(principal.getName()).orElseThrow();

        // Either buyer confirms delivery or seller marks complete
        if (order.getBuyer().getId().equals(currentUser.getId()) ||
            order.getListing().getFisher().getId().equals(currentUser.getId()) ||
            currentUser.isAdmin()) {

            order.setStatus(OrderStatus.COMPLETED);
            order.setDeliveredAt(LocalDateTime.now());
            order.setCompletedAt(LocalDateTime.now());

            // Deduct commission and recognize sale
            commissionService.applyCommissionOnOrder(order);
            orderRepository.save(order);

            // Record into personal financial ledger
            walletService.recordOrderCompletion(order);

            redirectAttributes.addFlashAttribute("successMessage", "Order #" + order.getId() + " completed! Financial ledger updated.");
        }

        return currentUser.isSeller() ? "redirect:/fisher/orders" : "redirect:/my-orders";
    }

    @GetMapping("/orders/{id}/receipt")
    public String receipt(@PathVariable Long id, Principal principal, Model model) {
        Order order = orderRepository.findById(id).orElseThrow();
        User currentUser = userRepository.findByEmail(principal.getName()).orElseThrow();

        // Enforce privacy: only buyer, seller or admin can view receipt
        if (!order.getBuyer().getId().equals(currentUser.getId()) &&
            !order.getListing().getFisher().getId().equals(currentUser.getId()) &&
            !currentUser.isAdmin()) {
            return "redirect:/dashboard";
        }

        model.addAttribute("order", order);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("isBuyer", order.getBuyer().getId().equals(currentUser.getId()));
        return "order-receipt";
    }
}
