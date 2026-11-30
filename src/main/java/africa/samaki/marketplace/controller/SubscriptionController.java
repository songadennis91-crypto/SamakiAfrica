package africa.samaki.marketplace.controller;

import africa.samaki.marketplace.model.SubscriptionPackage;
import africa.samaki.marketplace.model.User;
import africa.samaki.marketplace.repository.SubscriptionPackageRepository;
import africa.samaki.marketplace.repository.UserRepository;
import africa.samaki.marketplace.service.WalletService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/subscriptions")
public class SubscriptionController {

    private final SubscriptionPackageRepository subscriptionPackageRepository;
    private final UserRepository userRepository;
    private final WalletService walletService;

    public SubscriptionController(SubscriptionPackageRepository subscriptionPackageRepository,
                                  UserRepository userRepository,
                                  WalletService walletService) {
        this.subscriptionPackageRepository = subscriptionPackageRepository;
        this.userRepository = userRepository;
        this.walletService = walletService;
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
    public String subscribe(@PathVariable String code, Principal principal, RedirectAttributes redirectAttributes) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        SubscriptionPackage pkg = subscriptionPackageRepository.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Invalid package code: " + code));

        if (user.isExemptFromFees()) {
            redirectAttributes.addFlashAttribute("infoMessage", "System Owner and Administrators are completely exempt from subscription fees.");
            return "redirect:/subscriptions";
        }

        // Activate 30-day subscription
        user.setActiveSubscriptionPlan(pkg.getName());
        LocalDateTime currentExpiry = user.getSubscribedUntil();
        if (currentExpiry != null && currentExpiry.isAfter(LocalDateTime.now())) {
            user.setSubscribedUntil(currentExpiry.plusMonths(1));
        } else {
            user.setSubscribedUntil(LocalDateTime.now().plusMonths(1));
        }
        userRepository.save(user);

        // Record financial ledger entry
        walletService.recordSubscriptionPayment(user, pkg.getName(), pkg.getMonthlyPrice(), pkg.getCurrency());

        redirectAttributes.addFlashAttribute("successMessage", "Subscribed to '" + pkg.getName() + "' successfully! Valid until " + user.getSubscribedUntil().toLocalDate());
        return "redirect:/my-wallet";
    }
}
