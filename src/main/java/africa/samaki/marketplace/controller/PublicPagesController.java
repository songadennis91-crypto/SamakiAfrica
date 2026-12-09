package africa.samaki.marketplace.controller;

import africa.samaki.marketplace.model.SupportInquiry;
import africa.samaki.marketplace.model.User;
import africa.samaki.marketplace.repository.SupportInquiryRepository;
import africa.samaki.marketplace.repository.UserRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
public class PublicPagesController {

    private final UserRepository userRepository;
    private final SupportInquiryRepository supportInquiryRepository;

    public PublicPagesController(UserRepository userRepository,
                                 SupportInquiryRepository supportInquiryRepository) {
        this.userRepository = userRepository;
        this.supportInquiryRepository = supportInquiryRepository;
    }

    private void addCurrentUser(Principal principal, Model model) {
        if (principal != null) {
            userRepository.findByEmail(principal.getName())
                    .ifPresent(u -> model.addAttribute("currentUser", u));
        }
    }

    @GetMapping("/about")
    public String about(Principal principal, Model model) {
        addCurrentUser(principal, model);
        return "about";
    }

    @GetMapping("/faq")
    public String faq(Principal principal, Model model) {
        addCurrentUser(principal, model);
        return "faq";
    }

    @GetMapping("/contact")
    public String contact(Principal principal, Model model) {
        addCurrentUser(principal, model);
        if (model.getAttribute("currentUser") instanceof User u) {
            model.addAttribute("prefillName", u.getFullName());
            model.addAttribute("prefillEmail", u.getEmail());
            model.addAttribute("prefillPhone", u.getPhone());
        }
        return "contact";
    }

    @PostMapping("/contact")
    public String submitContact(@RequestParam String name,
                                @RequestParam String email,
                                @RequestParam(required = false) String phone,
                                @RequestParam String topic,
                                @RequestParam String message,
                                RedirectAttributes redirectAttributes) {
        if (name == null || name.isBlank() || email == null || email.isBlank() || message == null || message.isBlank()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please fill in your name, email address, and message.");
            return "redirect:/contact";
        }

        SupportInquiry inquiry = new SupportInquiry();
        inquiry.setName(name.trim());
        inquiry.setEmail(email.trim());
        inquiry.setPhone(phone != null ? phone.trim() : null);
        inquiry.setTopic(topic != null && !topic.isBlank() ? topic.trim() : "General Inquiry");
        inquiry.setMessage(message.trim());
        inquiry.setStatus("NEW");
        supportInquiryRepository.save(inquiry);

        redirectAttributes.addFlashAttribute("successMessage",
                "Your message (#" + inquiry.getId() + ") has been received by the FishQuest Support team.");
        return "redirect:/contact";
    }

    @GetMapping("/terms")
    public String terms(Principal principal, Model model) {
        addCurrentUser(principal, model);
        return "terms";
    }

    @GetMapping({"/policies", "/seller-guidelines", "/buyer-protection", "/delivery-policy", "/refund-policy"})
    public String policies(Principal principal, Model model) {
        addCurrentUser(principal, model);
        return "policies";
    }
}
