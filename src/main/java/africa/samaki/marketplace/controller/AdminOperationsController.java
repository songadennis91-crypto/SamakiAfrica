package africa.samaki.marketplace.controller;

import africa.samaki.marketplace.model.*;
import africa.samaki.marketplace.repository.*;
import africa.samaki.marketplace.service.FinancialControlService;
import africa.samaki.marketplace.service.NotificationService;
import africa.samaki.marketplace.service.PaymentService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/admin/operations")
@PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'SYSTEM_DEVELOPER')")
public class AdminOperationsController {

    private final UserRepository userRepository;
    private final DisputeRepository disputeRepository;
    private final PaymentRepository paymentRepository;
    private final PayoutRepository payoutRepository;
    private final OrderRepository orderRepository;
    private final ListingRepository listingRepository;
    private final SupportInquiryRepository supportInquiryRepository;
    private final PaymentService paymentService;
    private final FinancialControlService financialService;
    private final NotificationService notificationService;

    public AdminOperationsController(UserRepository userRepository,
                                     DisputeRepository disputeRepository,
                                     PaymentRepository paymentRepository,
                                     PayoutRepository payoutRepository,
                                     OrderRepository orderRepository,
                                     ListingRepository listingRepository,
                                     SupportInquiryRepository supportInquiryRepository,
                                     PaymentService paymentService,
                                     FinancialControlService financialService,
                                     NotificationService notificationService) {
        this.userRepository = userRepository;
        this.disputeRepository = disputeRepository;
        this.paymentRepository = paymentRepository;
        this.payoutRepository = payoutRepository;
        this.orderRepository = orderRepository;
        this.listingRepository = listingRepository;
        this.supportInquiryRepository = supportInquiryRepository;
        this.paymentService = paymentService;
        this.financialService = financialService;
        this.notificationService = notificationService;
    }

    @GetMapping
    public String index(@RequestParam(defaultValue = "users") String tab,
                        Principal principal,
                        Model model) {
        User currentUser = userRepository.findByEmail(principal.getName()).orElseThrow();

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("activeTab", tab);
        model.addAttribute("isReadOnlyDev", currentUser.isSystemDeveloper());
        model.addAttribute("users", userRepository.findAllByOrderByFullNameAsc());
        model.addAttribute("sellerTiers", SellerTier.values());
        model.addAttribute("disputes", disputeRepository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("payments", paymentRepository.findAllByOrderByInitiatedAtDesc());
        model.addAttribute("payouts", payoutRepository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("allOrders", orderRepository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("allListings", listingRepository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("supportInquiries", supportInquiryRepository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("completedOrders", orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                .toList());

        return "admin/operations";
    }

    @PostMapping("/users/{id}/tier")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public String updateSupplierTier(@PathVariable Long id,
                                     @RequestParam SellerTier sellerTier,
                                     @RequestParam(defaultValue = "false") boolean verifiedSupplier,
                                     @RequestParam(required = false) String verificationNotes,
                                     Principal principal,
                                     RedirectAttributes redirectAttributes) {
        User target = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        String prev = target.getSellerTier().name() + " (verified=" + target.isVerifiedSupplier() + ")";
        target.setSellerTier(sellerTier);
        if (verifiedSupplier) {
            target.setVerificationStatus(UserVerificationStatus.VERIFIED);
            target.setVerifiedSupplier(true);
            target.setVerifiedAt(LocalDateTime.now());
            target.setVerifiedBy(principal.getName());
        } else {
            if (target.getVerificationStatus() == UserVerificationStatus.VERIFIED
                    || target.getVerificationStatus() == UserVerificationStatus.PENDING_REVIEW) {
                target.setVerificationStatus(UserVerificationStatus.REJECTED);
            }
            target.setVerifiedSupplier(false);
        }
        if (verificationNotes != null && !verificationNotes.isBlank()) {
            target.setVerificationNotes(verificationNotes.trim());
        }
        userRepository.save(target);

        notificationService.notify(target, "VERIFICATION",
                verifiedSupplier ? "Verified Seller Badge Approved" : "Seller Verification Update",
                verifiedSupplier
                        ? "Congratulations! Your FishQuest supplier verification has been approved by administration."
                        : ("Your supplier verification status was updated" + (verificationNotes != null && !verificationNotes.isBlank() ? ": " + verificationNotes : ".")),
                "/account/verification");

        financialService.logAudit("SUPPLIER_TIER", target.getEmail(), "UPDATE_TIER",
                prev, sellerTier.name() + " (verified=" + verifiedSupplier + ")",
                "Admin updated supplier category & verification status",
                principal.getName(), target.getCountry());

        redirectAttributes.addFlashAttribute("successMessage", "Updated supplier tier & verification for " + target.getFullName());
        return "redirect:/admin/operations?tab=users";
    }

    @PostMapping("/support/{id}/update")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public String updateSupportInquiry(@PathVariable Long id,
                                       @RequestParam String status,
                                       @RequestParam(required = false) String adminResponse,
                                       RedirectAttributes redirectAttributes) {
        SupportInquiry inq = supportInquiryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Support inquiry not found: " + id));
        inq.setStatus(status);
        if (adminResponse != null && !adminResponse.isBlank()) {
            inq.setAdminResponse(adminResponse.trim());
        }
        supportInquiryRepository.save(inq);
        redirectAttributes.addFlashAttribute("successMessage", "Support inquiry #" + id + " marked " + status);
        return "redirect:/admin/operations?tab=support";
    }

    @PostMapping("/users/{id}/toggle-active")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public String toggleUserActive(@PathVariable Long id,
                                   Principal principal,
                                   RedirectAttributes redirectAttributes) {
        User target = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        if (target.isOwner()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Platform Owner account cannot be deactivated.");
            return "redirect:/admin/operations?tab=users";
        }
        target.setActive(!target.isActive());
        userRepository.save(target);
        redirectAttributes.addFlashAttribute("successMessage", "Account status updated for " + target.getFullName());
        return "redirect:/admin/operations?tab=users";
    }

    @PostMapping("/disputes/{id}/resolve")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public String resolveDispute(@PathVariable Long id,
                                 @RequestParam String status,
                                 @RequestParam String resolutionNotes,
                                 Principal principal,
                                 RedirectAttributes redirectAttributes) {
        Dispute dispute = disputeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Dispute not found: " + id));
        dispute.setStatus(status);
        dispute.setResolutionNotes(resolutionNotes);
        dispute.setResolvedBy(principal.getName());
        dispute.setResolvedAt(LocalDateTime.now());
        disputeRepository.save(dispute);

        financialService.logAudit("DISPUTE", "DISPUTE-" + id, "RESOLVE",
                "OPEN", status, resolutionNotes, principal.getName(), "GLOBAL");

        redirectAttributes.addFlashAttribute("successMessage", "Dispute #" + id + " updated to " + status);
        return "redirect:/admin/operations?tab=disputes";
    }

    @PostMapping("/payouts/record")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public String recordPayout(@RequestParam Long orderId,
                               @RequestParam(defaultValue = "MPESA_B2C") String channel,
                               @RequestParam(required = false) String externalRef,
                               Principal principal,
                               RedirectAttributes redirectAttributes) {
        try {
            Payout payout = paymentService.recordSupplierPayout(orderId, channel, externalRef, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Supplier payout recorded: " + payout.getPayoutReference());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/operations?tab=payouts";
    }
}
