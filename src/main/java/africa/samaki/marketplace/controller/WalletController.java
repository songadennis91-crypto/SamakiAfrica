package africa.samaki.marketplace.controller;

import africa.samaki.marketplace.model.Payment;
import africa.samaki.marketplace.model.User;
import africa.samaki.marketplace.model.UserWalletTransaction;
import africa.samaki.marketplace.repository.UserRepository;
import africa.samaki.marketplace.repository.UserWalletTransactionRepository;
import africa.samaki.marketplace.service.PaymentService;
import africa.samaki.marketplace.service.WalletService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/my-wallet")
public class WalletController {

    private final WalletService walletService;
    private final PaymentService paymentService;
    private final UserRepository userRepository;
    private final UserWalletTransactionRepository transactionRepository;

    public WalletController(WalletService walletService,
                            PaymentService paymentService,
                            UserRepository userRepository,
                            UserWalletTransactionRepository transactionRepository) {
        this.walletService = walletService;
        this.paymentService = paymentService;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
    }

    @GetMapping
    public String index(Principal principal, Model model) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();

        // Enforce STRICT PRIVACY: only financial records belonging to the currently authenticated user
        List<UserWalletTransaction> transactions = walletService.getUserLedger(user);
        WalletService.WalletSummary summary = walletService.getWalletSummary(user);
        Map<String, WalletService.CurrencyBalance> currencyBreakdown = walletService.getCurrencyBreakdown(user);
        List<Payment> payments = paymentService.getUserPayments(user);

        model.addAttribute("currentUser", user);
        model.addAttribute("transactions", transactions);
        model.addAttribute("summary", summary);
        model.addAttribute("currencyBreakdown", currencyBreakdown);
        model.addAttribute("payments", payments);

        return "wallet";
    }

    @GetMapping("/receipt/{receiptNumber}")
    public String viewReceipt(@PathVariable String receiptNumber, Principal principal, Model model) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        UserWalletTransaction txn = transactionRepository.findByReceiptNumber(receiptNumber)
                .orElseThrow(() -> new IllegalArgumentException("Receipt not found: " + receiptNumber));

        // STRICT PRIVACY: only the owning user may access their personal receipt
        if (!txn.getUser().getId().equals(user.getId())) {
            return "redirect:/my-wallet";
        }

        model.addAttribute("txn", txn);
        model.addAttribute("currentUser", user);
        return "wallet-receipt";
    }
}
