package africa.samaki.marketplace.controller;

import africa.samaki.marketplace.model.Payment;
import africa.samaki.marketplace.model.PaymentProvider;
import africa.samaki.marketplace.model.PaymentStatus;
import africa.samaki.marketplace.model.SubscriptionPackage;
import africa.samaki.marketplace.model.User;
import africa.samaki.marketplace.repository.SubscriptionPackageRepository;
import africa.samaki.marketplace.repository.UserRepository;
import africa.samaki.marketplace.service.PaymentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/subscriptions")
public class SubscriptionController {

    private final SubscriptionPackageRepository subscriptionPackageRepository;
    private final UserRepository userRepository;
    private final PaymentService paymentService;

    public SubscriptionController(SubscriptionPackageRepository subscriptionPackageRepository,
                                  UserRepository userRepository,
                                  PaymentService paymentService) {
        this.subscriptionPackageRepository = subscriptionPackageRepository;
        this.userRepository = userRepository;
        this.paymentService = paymentService;
    }

    @GetMapping
    public String index(Principal principal, Model model) {
        List<SubscriptionPackage> packages = subscriptionPackageRepository.findByActiveTrueOrderByMonthlyPriceAsc();
        User currentUser = null;
        if (principal != null) {
            currentUser = userRepository.findByEmail(principal.getName()).orElse(null);
        }

        model.addAttribute("packages", packages);
        model.addAttribute("currentUser", currentUser);
        return "subscriptions";
    }

    @PostMapping("/{code}/subscribe")
    public String subscribe(@PathVariable String code,
                            @RequestParam(defaultValue = "MPESA_DARAJA") PaymentProvider provider,
                            @RequestParam(required = false) String phone,
                            Principal principal,
                            RedirectAttributes redirectAttributes) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();

        if (user.isExemptFromFees()) {
            redirectAttributes.addFlashAttribute("infoMessage", "System Owner and Administrators are completely exempt from subscription fees.");
            return "redirect:/subscriptions";
        }

        try {
            Payment payment = paymentService.initiateSubscriptionPayment(user, code, provider, phone);
            if (payment.getStatus() == PaymentStatus.SUCCESSFUL) {
                redirectAttributes.addFlashAttribute("successMessage", "Free Starter plan activated on your account.");
                return "redirect:/dashboard";
            }
            return "redirect:/payments/checkout/" + payment.getTransactionReference();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/subscriptions";
        }
    }
}
