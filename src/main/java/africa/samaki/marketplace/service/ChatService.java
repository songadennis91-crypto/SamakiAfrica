package africa.samaki.marketplace.service;

import africa.samaki.marketplace.model.ChatMessage;
import africa.samaki.marketplace.model.Listing;
import africa.samaki.marketplace.model.Order;
import africa.samaki.marketplace.model.User;
import africa.samaki.marketplace.repository.ChatMessageRepository;
import africa.samaki.marketplace.repository.ListingRepository;
import africa.samaki.marketplace.repository.OrderRepository;
import africa.samaki.marketplace.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ChatService {

    private final ChatMessageRepository chatRepository;
    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final OrderRepository orderRepository;
    private final NotificationService notificationService;

    public ChatService(ChatMessageRepository chatRepository,
                       UserRepository userRepository,
                       ListingRepository listingRepository,
                       OrderRepository orderRepository,
                       NotificationService notificationService) {
        this.chatRepository = chatRepository;
        this.userRepository = userRepository;
        this.listingRepository = listingRepository;
        this.orderRepository = orderRepository;
        this.notificationService = notificationService;
    }

    /**
     * Retrieves messages between currentUser and another user.
     * Enforces STRICT PRIVACY: only the actual participants can retrieve the conversation.
     * Admins and System Owners cannot access private conversations they are not part of.
     */
    @Transactional
    public List<ChatMessage> getConversation(User currentUser, Long partnerId) {
        User partner = userRepository.findById(partnerId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + partnerId));

        if (currentUser.getId().equals(partner.getId())) {
            throw new IllegalArgumentException("Cannot open conversation with oneself.");
        }

        List<ChatMessage> messages = chatRepository.findConversation(currentUser, partner);

        // Mark incoming messages as read
        for (ChatMessage msg : messages) {
            if (msg.getRecipient().getId().equals(currentUser.getId()) && !msg.isRead()) {
                msg.setRead(true);
                chatRepository.save(msg);
            }
        }

        return messages;
    }

    public List<User> getChatPartners(User currentUser) {
        return chatRepository.findChatPartners(currentUser);
    }

    public long getUnreadCount(User currentUser) {
        return chatRepository.countByRecipientAndIsReadFalse(currentUser);
    }

    @Transactional
    public ChatMessage sendMessage(User sender, Long recipientId, Long listingId, Long orderId,
                                  String content, String mediaUrl, String mediaType,
                                  BigDecimal offerPricePerKg) {
        if (sender.getId().equals(recipientId)) {
            throw new IllegalArgumentException("Sender and recipient cannot be the same user.");
        }

        User recipient = userRepository.findById(recipientId)
                .orElseThrow(() -> new IllegalArgumentException("Recipient not found: " + recipientId));

        ChatMessage msg = new ChatMessage();
        msg.setSender(sender);
        msg.setRecipient(recipient);
        msg.setContent(content != null && !content.isBlank() ? content.trim() : "Sent an attachment");

        if (listingId != null) {
            listingRepository.findById(listingId).ifPresent(msg::setListing);
        }
        if (orderId != null) {
            orderRepository.findById(orderId).ifPresent(msg::setOrder);
        }

        if (mediaUrl != null && !mediaUrl.isBlank()) {
            msg.setMediaUrl(mediaUrl.trim());
            msg.setMediaType(mediaType != null ? mediaType : "IMAGE");
        } else if (offerPricePerKg != null && offerPricePerKg.compareTo(BigDecimal.ZERO) > 0) {
            msg.setMediaType("PRICE_OFFER");
            msg.setOfferPricePerKg(offerPricePerKg);
        } else {
            msg.setMediaType("TEXT");
        }

        ChatMessage saved = chatRepository.save(msg);
        String link = "/messages/" + sender.getId() + (listingId != null ? "?listingId=" + listingId : "");
        notificationService.notify(recipient, "MESSAGE",
                "New message from " + sender.getFullName(),
                saved.getContent().length() > 120 ? saved.getContent().substring(0, 120) + "..." : saved.getContent(),
                link);
        return saved;
    }
}
