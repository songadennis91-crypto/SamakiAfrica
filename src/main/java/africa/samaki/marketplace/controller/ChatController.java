package africa.samaki.marketplace.controller;

import africa.samaki.marketplace.model.ChatMessage;
import africa.samaki.marketplace.model.Listing;
import africa.samaki.marketplace.model.User;
import africa.samaki.marketplace.repository.ListingRepository;
import africa.samaki.marketplace.repository.UserRepository;
import africa.samaki.marketplace.service.ChatService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/messages")
public class ChatController {

    private final ChatService chatService;
    private final UserRepository userRepository;
    private final ListingRepository listingRepository;

    public ChatController(ChatService chatService,
                          UserRepository userRepository,
                          ListingRepository listingRepository) {
        this.chatService = chatService;
        this.userRepository = userRepository;
        this.listingRepository = listingRepository;
    }

    @GetMapping
    public String index(Principal principal, Model model) {
        User currentUser = userRepository.findByEmail(principal.getName()).orElseThrow();
        List<User> partners = chatService.getChatPartners(currentUser);

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("partners", partners);
        model.addAttribute("unreadCount", chatService.getUnreadCount(currentUser));
        return "messages";
    }

    @GetMapping("/{partnerId}")
    public String conversation(@PathVariable Long partnerId,
                               @RequestParam(required = false) Long listingId,
                               Principal principal, Model model) {
        User currentUser = userRepository.findByEmail(principal.getName()).orElseThrow();
        User partner = userRepository.findById(partnerId).orElseThrow();

        List<ChatMessage> messages = chatService.getConversation(currentUser, partnerId);
        List<User> partners = chatService.getChatPartners(currentUser);

        Listing contextListing = null;
        if (listingId != null) {
            contextListing = listingRepository.findById(listingId).orElse(null);
        }

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("partner", partner);
        model.addAttribute("messages", messages);
        model.addAttribute("partners", partners);
        model.addAttribute("contextListing", contextListing);
        model.addAttribute("unreadCount", chatService.getUnreadCount(currentUser));

        return "messages";
    }

    @GetMapping("/start/{sellerId}")
    public String startChat(@PathVariable Long sellerId,
                            @RequestParam(required = false) Long listingId,
                            Principal principal) {
        User currentUser = userRepository.findByEmail(principal.getName()).orElseThrow();
        if (currentUser.getId().equals(sellerId)) {
            return "redirect:/dashboard";
        }
        return "redirect:/messages/" + sellerId + (listingId != null ? "?listingId=" + listingId : "");
    }

    @PostMapping("/{partnerId}/send")
    public String send(@PathVariable Long partnerId,
                       @RequestParam(required = false) Long listingId,
                       @RequestParam(required = false) Long orderId,
                       @RequestParam(required = false) String content,
                       @RequestParam(required = false) String mediaUrl,
                       @RequestParam(defaultValue = "TEXT") String mediaType,
                       @RequestParam(required = false) BigDecimal offerPricePerKg,
                       Principal principal,
                       RedirectAttributes redirectAttributes) {
        User currentUser = userRepository.findByEmail(principal.getName()).orElseThrow();

        try {
            chatService.sendMessage(currentUser, partnerId, listingId, orderId, content, mediaUrl, mediaType, offerPricePerKg);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/messages/" + partnerId + (listingId != null ? "?listingId=" + listingId : "");
    }
}
