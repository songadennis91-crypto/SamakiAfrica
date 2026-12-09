package africa.samaki.marketplace.controller;

import africa.samaki.marketplace.model.*;
import africa.samaki.marketplace.repository.PaymentRepository;
import africa.samaki.marketplace.repository.UserRepository;
import africa.samaki.marketplace.service.DarajaMpesaService;
import africa.samaki.marketplace.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.Map;

@Controller
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final DarajaMpesaService darajaMpesaService;

    public PaymentController(PaymentService paymentService,
                             PaymentRepository paymentRepository,
                             UserRepository userRepository,
                             DarajaMpesaService darajaMpesaService) {
        this.paymentService = paymentService;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.darajaMpesaService = darajaMpesaService;
    }

    @PostMapping("/order/{orderId}/initiate")
    public String initiateOrderPayment(@PathVariable Long orderId,
                                       @RequestParam(defaultValue = "MPESA_DARAJA") PaymentProvider provider,
                                       @RequestParam(required = false) String phone,
                                       Principal principal,
                                       RedirectAttributes redirectAttributes) {
        User buyer = userRepository.findByEmail(principal.getName()).orElseThrow();
        try {
            Payment payment = paymentService.initiateOrderPayment(buyer, orderId, provider, phone);
            return "redirect:/payments/checkout/" + payment.getTransactionReference();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/my-orders";
        }
    }

    @PostMapping("/listing/{listingId}/promote")
    public String initiateListingPromotion(@PathVariable Long listingId,
                                           @RequestParam(defaultValue = "MPESA_DARAJA") PaymentProvider provider,
                                           @RequestParam(required = false) String phone,
                                           Principal principal,
                                           RedirectAttributes redirectAttributes) {
        User seller = userRepository.findByEmail(principal.getName()).orElseThrow();
        try {
            Payment payment = paymentService.initiatePromotionPayment(seller, listingId, provider, phone);
            return "redirect:/payments/checkout/" + payment.getTransactionReference();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/my-listings";
        }
    }

    @GetMapping("/checkout/{reference}")
    public String checkout(@PathVariable String reference, Principal principal, Model model) {
        User currentUser = userRepository.findByEmail(principal.getName()).orElseThrow();
        Payment payment = paymentRepository.findByTransactionReference(reference)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + reference));

        if (!payment.getPayer().getId().equals(currentUser.getId())) {
            return "redirect:/my-wallet";
        }

        model.addAttribute("payment", payment);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("isSandbox", !paymentService.isLivePaymentsEnabled());
        model.addAttribute("darajaConfigured", darajaMpesaService.isDarajaConfigured());
        model.addAttribute("darajaEnvironment", paymentService.getDarajaEnvironment());
        return "payment-checkout";
    }

    @PostMapping("/checkout/{reference}/confirm-sandbox")
    public String confirmSandbox(@PathVariable String reference,
                                 @RequestParam(defaultValue = "true") boolean success,
                                 @RequestParam(required = false) String providerReceipt,
                                 Principal principal,
                                 RedirectAttributes redirectAttributes) {
        User currentUser = userRepository.findByEmail(principal.getName()).orElseThrow();
        Payment payment = paymentRepository.findByTransactionReference(reference)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + reference));

        if (!payment.getPayer().getId().equals(currentUser.getId())) {
            return "redirect:/my-wallet";
        }

        if (paymentService.isLivePaymentsEnabled()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sandbox confirmation is disabled while live payments are active.");
            return "redirect:/payments/checkout/" + reference;
        }

        Payment updated = paymentService.processPaymentCallback(reference, success, providerReceipt,
                success ? null : "Sandbox payment cancelled by user.");

        if (updated.getStatus() == PaymentStatus.SUCCESSFUL) {
            redirectAttributes.addFlashAttribute("successMessage",
                    "Payment confirmed (" + updated.getProviderReceipt() + "). Reference: " + updated.getTransactionReference());
            if ("ORDER_PAYMENT".equals(updated.getPaymentType())) {
                return "redirect:/my-orders";
            }
            return "redirect:/my-wallet";
        }

        redirectAttributes.addFlashAttribute("errorMessage", "Payment failed: " + updated.getStatusMessage());
        return "redirect:/payments/checkout/" + reference;
    }

    /**
     * Daraja / Mobile Money Callback Endpoint (idempotent against duplicate callbacks).
     */
    @PostMapping("/api/callback")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> providerCallback(@RequestParam String transactionReference,
                                                                @RequestParam(defaultValue = "true") boolean success,
                                                                @RequestParam(required = false) String providerReceipt,
                                                                @RequestParam(required = false) String failureReason) {
        Payment result = paymentService.processPaymentCallback(transactionReference, success, providerReceipt, failureReason);
        return ResponseEntity.ok(Map.of(
                "transactionReference", result.getTransactionReference(),
                "status", result.getStatus().name(),
                "idempotent", true
        ));
    }

    /**
     * Official Safaricom Daraja STK Push JSON Callback Endpoint.
     */
    @PostMapping("/api/daraja-callback")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> darajaStkCallback(@RequestBody Map<String, Object> body) {
        try {
            Payment result = paymentService.processDarajaStkCallback(body);
            return ResponseEntity.ok(Map.of(
                    "ResultCode", 0,
                    "ResultDesc", "Accepted",
                    "transactionReference", result.getTransactionReference(),
                    "status", result.getStatus().name()
            ));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of(
                    "ResultCode", 1,
                    "ResultDesc", e.getMessage() != null ? e.getMessage() : "Rejected"
            ));
        }
    }

    @GetMapping("/api/status/{reference}")
    @ResponseBody
    public ResponseEntity<?> paymentStatus(@PathVariable String reference, Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }
        User currentUser = userRepository.findByEmail(principal.getName()).orElseThrow();
        Payment payment = paymentRepository.findByTransactionReference(reference).orElse(null);
        if (payment == null || (!payment.getPayer().getId().equals(currentUser.getId()) && !currentUser.isAdmin())) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(Map.of(
                "transactionReference", payment.getTransactionReference(),
                "status", payment.getStatus().name(),
                "providerReceipt", payment.getProviderReceipt() != null ? payment.getProviderReceipt() : "",
                "statusMessage", payment.getStatusMessage() != null ? payment.getStatusMessage() : ""
        ));
    }

    @PostMapping("/admin/{id}/reconcile")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public String reconcile(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        try {
            paymentService.reconcilePayment(id, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Payment reconciled.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/operations?tab=payments";
    }

    @PostMapping("/admin/{id}/refund")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public String refund(@PathVariable Long id,
                         @RequestParam String reason,
                         Principal principal,
                         RedirectAttributes redirectAttributes) {
        try {
            paymentService.issueRefund(id, reason, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Refund processed and recorded in buyer ledger.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/operations?tab=payments";
    }
}
