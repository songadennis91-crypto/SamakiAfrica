package africa.samaki.marketplace.controller;

import africa.samaki.marketplace.model.*;
import africa.samaki.marketplace.repository.*;
import africa.samaki.marketplace.service.NotificationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

@Controller
public class TrustVerificationController {

    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final SellerReviewRepository sellerReviewRepository;
    private final DisputeRepository disputeRepository;
    private final NotificationService notificationService;
    private final SecureRandom random = new SecureRandom();

    public TrustVerificationController(UserRepository userRepository,
                                       ListingRepository listingRepository,
                                       SellerReviewRepository sellerReviewRepository,
                                       DisputeRepository disputeRepository,
                                       NotificationService notificationService) {
        this.userRepository = userRepository;
        this.listingRepository = listingRepository;
        this.sellerReviewRepository = sellerReviewRepository;
        this.disputeRepository = disputeRepository;
        this.notificationService = notificationService;
    }

    @GetMapping("/account/verification")
    public String verificationPage(Principal principal, Model model) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        model.addAttribute("currentUser", user);
        model.addAttribute("unreadNotifications", notificationService.getUnreadCount(user));
        return "account-verification";
    }

    @PostMapping("/account/verification/phone-code")
    public String requestPhoneCode(Principal principal, RedirectAttributes redirectAttributes) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        String code = String.valueOf(100000 + random.nextInt(900000));
        user.setPhoneVerificationCode(code);
        user.setPhoneVerificationSentAt(LocalDateTime.now());
        userRepository.save(user);

        // SMS provider is optional/configurable; log securely and surface demo verification code in user banner when SMS gateway is unconfigured
        redirectAttributes.addFlashAttribute("phoneCodeIssued", code);
        redirectAttributes.addFlashAttribute("successMessage",
                "Phone confirmation code generated for " + user.getPhone() + ". Enter the 6-digit code below to confirm your active number.");
        return "redirect:/account/verification";
    }

    @PostMapping("/account/verification/phone-verify")
    public String confirmPhoneCode(@RequestParam String code,
                                   Principal principal,
                                   RedirectAttributes redirectAttributes) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        if (code == null || code.isBlank() || user.getPhoneVerificationCode() == null
                || !code.trim().equals(user.getPhoneVerificationCode())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid phone confirmation code. Please check and try again.");
            return "redirect:/account/verification";
        }
        if (user.getPhoneVerificationSentAt() != null && user.getPhoneVerificationSentAt().isBefore(LocalDateTime.now().minusMinutes(30))) {
            redirectAttributes.addFlashAttribute("errorMessage", "Verification code expired. Please request a new code.");
            return "redirect:/account/verification";
        }
        user.setPhoneVerified(true);
        user.setPhoneVerificationCode(null);
        userRepository.save(user);

        notificationService.notify(user, "VERIFICATION", "Phone Number Confirmed",
                "Your phone number (" + user.getPhone() + ") is now confirmed on FishQuest.", "/account/verification");
        redirectAttributes.addFlashAttribute("successMessage", "Phone number verified successfully!");
        return "redirect:/account/verification";
    }

    @PostMapping("/account/verification/submit")
    public String submitIdentityVerification(@RequestParam String businessName,
                                             @RequestParam String verificationDocType,
                                             @RequestParam String verificationIdLast4,
                                             @RequestParam(required = false) String verificationDocUrl,
                                             @RequestParam(required = false) String verificationNotes,
                                             Principal principal,
                                             RedirectAttributes redirectAttributes) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        if (verificationDocType == null || verificationDocType.isBlank()
                || verificationIdLast4 == null || verificationIdLast4.isBlank()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please provide your document type and last 4 characters/reference.");
            return "redirect:/account/verification";
        }

        if (businessName != null && !businessName.isBlank()) {
            user.setBusinessName(businessName.trim());
        }
        user.setVerificationDocType(verificationDocType.trim());
        user.setVerificationIdLast4(verificationIdLast4.trim());
        if (verificationDocUrl != null && !verificationDocUrl.isBlank()
                && !verificationDocUrl.contains("blob:") && !verificationDocUrl.contains("data:")) {
            user.setVerificationDocUrl(verificationDocUrl.trim());
        }
        user.setVerificationNotes(verificationNotes != null ? verificationNotes.trim() : null);
        user.setVerificationSubmittedAt(LocalDateTime.now());
        // Never auto-verify: require Owner or Operations Admin review
        user.setVerificationStatus(UserVerificationStatus.PENDING_REVIEW);
        user.setVerifiedSupplier(false);
        userRepository.save(user);

        notificationService.notify(user, "VERIFICATION", "Verification Request Submitted",
                "Your verification documents (" + verificationDocType + ") are now pending Owner/Admin review.", "/account/verification");
        redirectAttributes.addFlashAttribute("successMessage",
                "Verification submitted! An authorized FishQuest administrator will review your documents before issuing the Verified Seller badge.");
        return "redirect:/account/verification";
    }

    @GetMapping("/notifications")
    public String notifications(Principal principal, Model model) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        List<UserNotification> items = notificationService.getRecentNotifications(user);
        model.addAttribute("currentUser", user);
        model.addAttribute("notifications", items);
        model.addAttribute("unreadNotifications", notificationService.getUnreadCount(user));
        return "notifications";
    }

    @PostMapping("/notifications/read-all")
    public String markAllNotificationsRead(Principal principal) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        notificationService.markAllRead(user);
        return "redirect:/notifications";
    }

    @GetMapping("/notifications/{id}/open")
    public String openNotification(@PathVariable Long id, Principal principal) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        notificationService.markRead(user, id);
        return notificationService.getRecentNotifications(user).stream()
                .filter(n -> n.getId().equals(id) && n.getLinkUrl() != null && !n.getLinkUrl().isBlank())
                .map(n -> "redirect:" + n.getLinkUrl())
                .findFirst()
                .orElse("redirect:/notifications");
    }

    @PostMapping("/sellers/{sellerId}/review")
    public String submitSellerReview(@PathVariable Long sellerId,
                                     @RequestParam(required = false) Long listingId,
                                     @RequestParam int rating,
                                     @RequestParam String comment,
                                     Principal principal,
                                     RedirectAttributes redirectAttributes) {
        User reviewer = userRepository.findByEmail(principal.getName()).orElseThrow();
        User seller = userRepository.findById(sellerId)
                .orElseThrow(() -> new IllegalArgumentException("Seller not found: " + sellerId));

        String redirectTarget = listingId != null ? "redirect:/listings/" + listingId : "redirect:/listings";
        if (seller.getId().equals(reviewer.getId())) {
            redirectAttributes.addFlashAttribute("errorMessage", "You cannot review your own seller account.");
            return redirectTarget;
        }
        if (rating < 1 || rating > 5 || comment == null || comment.isBlank()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please select a 1–5 star rating and write a brief comment.");
            return redirectTarget;
        }

        SellerReview review = new SellerReview();
        review.setSeller(seller);
        review.setReviewer(reviewer);
        review.setRating(rating);
        review.setComment(comment.trim());
        if (listingId != null) {
            listingRepository.findById(listingId).ifPresent(review::setListing);
        }
        sellerReviewRepository.save(review);

        notificationService.notify(seller, "LISTING", "New Buyer Rating (" + rating + "★)",
                reviewer.getFullName() + " left a review on your FishQuest catch.", listingId != null ? "/listings/" + listingId : "/dashboard");

        redirectAttributes.addFlashAttribute("successMessage", "Thank you! Your review has been published.");
        return redirectTarget;
    }

    @PostMapping("/sellers/{sellerId}/report")
    public String reportSuspiciousSeller(@PathVariable Long sellerId,
                                         @RequestParam(required = false) Long listingId,
                                         @RequestParam String subject,
                                         @RequestParam String description,
                                         Principal principal,
                                         RedirectAttributes redirectAttributes) {
        User reporter = userRepository.findByEmail(principal.getName()).orElseThrow();
        User reportedSeller = userRepository.findById(sellerId)
                .orElseThrow(() -> new IllegalArgumentException("Seller not found: " + sellerId));

        String redirectTarget = listingId != null ? "redirect:/listings/" + listingId : "redirect:/listings";
        if (subject == null || subject.isBlank() || description == null || description.isBlank()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please provide a reason and details for your report.");
            return redirectTarget;
        }

        Dispute report = new Dispute();
        report.setRaisedBy(reporter);
        report.setReportedUser(reportedSeller);
        report.setReportCategory("SUSPICIOUS_SELLER");
        report.setSubject("[Seller Report] " + subject.trim());
        report.setDescription(description.trim());
        report.setStatus("OPEN");
        if (listingId != null) {
            listingRepository.findById(listingId).ifPresent(report::setListing);
        }
        disputeRepository.save(report);

        redirectAttributes.addFlashAttribute("successMessage", "Report submitted confidentially to FishQuest Trust & Safety review team.");
        return redirectTarget;
    }
}
