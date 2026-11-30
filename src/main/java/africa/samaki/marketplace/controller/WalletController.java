package africa.samaki.marketplace.controller;

import africa.samaki.marketplace.model.User;
import africa.samaki.marketplace.model.UserWalletTransaction;
import africa.samaki.marketplace.repository.UserRepository;
import africa.samaki.marketplace.repository.UserWalletTransactionRepository;
import africa.samaki.marketplace.service.WalletService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/my-wallet")
public class WalletController {

    private final WalletService walletService;
    private final UserRepository userRepository;
    private final UserWalletTransactionRepository transactionRepository;

    public WalletController(WalletService walletService,
                            UserRepository userRepository,
                            UserWalletTransactionRepository transactionRepository) {
        this.walletService = walletService;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
    }

    @GetMapping
    public String index(Principal principal, Model model) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();

        // Enforce STRICT PRIVACY: only records belonging to the authenticated user
        List<UserWalletTransaction> transactions = walletService.getUserLedger(user);
        WalletService.WalletSummary summary = walletService.getWalletSummary(user);

        model.addAttribute("currentUser", user);
        model.addAttribute("transactions", transactions);
        model.addAttribute("summary", summary);

        return "wallet";
    }

    @GetMapping("/receipt/{receiptNumber}")
    public String viewReceipt(@PathVariable String receiptNumber, Principal principal, Model model) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        UserWalletTransaction txn = transactionRepository.findByReceiptNumber(receiptNumber)
                .orElseThrow(() -> new IllegalArgumentException("Receipt not found: " + receiptNumber));

        // Enforce privacy: user must own this transaction or be an admin
        if (!txn.getUser().getId().equals(user.getId()) && !user.isAdmin()) {
            return "redirect:/my-wallet";
        }

        model.addAttribute("txn", txn);
        model.addAttribute("currentUser", user);
        return "wallet-receipt";
    }
}
