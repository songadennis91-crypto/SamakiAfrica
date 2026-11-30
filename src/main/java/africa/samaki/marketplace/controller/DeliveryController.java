package africa.samaki.marketplace.controller;

import africa.samaki.marketplace.model.*;
import africa.samaki.marketplace.repository.UserRepository;
import africa.samaki.marketplace.service.DeliveryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/delivery")
public class DeliveryController {

    private final DeliveryService deliveryService;
    private final UserRepository userRepository;

    public DeliveryController(DeliveryService deliveryService, UserRepository userRepository) {
        this.deliveryService = deliveryService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public String index(Principal principal, Model model) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();

        List<DeliveryJob> availableJobs = deliveryService.getAvailableJobs();
        List<DeliveryJob> myJobs = deliveryService.getRiderJobs(user);

        long activeCount = myJobs.stream()
                .filter(j -> j.getStatus() == DeliveryStatus.ASSIGNED || j.getStatus() == DeliveryStatus.PICKED_UP)
                .count();

        long completedCount = myJobs.stream()
                .filter(j -> j.getStatus() == DeliveryStatus.COMPLETED)
                .count();

        model.addAttribute("currentUser", user);
        model.addAttribute("availableJobs", availableJobs);
        model.addAttribute("myJobs", myJobs);
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("completedCount", completedCount);

        return "delivery";
    }

    @PostMapping("/{id}/accept")
    public String accept(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        try {
            deliveryService.acceptJob(id, user);
            redirectAttributes.addFlashAttribute("successMessage", "Delivery job #" + id + " assigned to you! Proceed to pier for pickup.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/delivery";
    }

    @PostMapping("/{id}/pickup")
    public String markPickup(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        try {
            deliveryService.markPickedUp(id, user);
            redirectAttributes.addFlashAttribute("successMessage", "Job #" + id + " marked as Picked Up. Safe transit!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/delivery";
    }

    @PostMapping("/{id}/confirm")
    public String confirmDelivery(@PathVariable Long id,
                                  @RequestParam String confirmationPin,
                                  Principal principal,
                                  RedirectAttributes redirectAttributes) {
        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        try {
            deliveryService.confirmDelivery(id, user, confirmationPin);
            redirectAttributes.addFlashAttribute("successMessage", "Delivery confirmed with buyer PIN! Delivery fee credited to your wallet.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/delivery";
    }
}
