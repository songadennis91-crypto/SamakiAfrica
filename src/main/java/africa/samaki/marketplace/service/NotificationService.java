package africa.samaki.marketplace.service;

import africa.samaki.marketplace.model.User;
import africa.samaki.marketplace.model.UserNotification;
import africa.samaki.marketplace.repository.UserNotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final UserNotificationRepository notificationRepository;

    public NotificationService(UserNotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void notify(User recipient, String category, String title, String message, String linkUrl) {
        if (recipient == null) return;
        UserNotification n = new UserNotification();
        n.setRecipient(recipient);
        n.setCategory(category != null ? category : "SYSTEM");
        n.setTitle(title);
        n.setMessage(message);
        n.setLinkUrl(linkUrl);
        notificationRepository.save(n);
    }

    public List<UserNotification> getRecentNotifications(User user) {
        if (user == null) return List.of();
        return notificationRepository.findTop40ByRecipientOrderByCreatedAtDesc(user);
    }

    public long getUnreadCount(User user) {
        if (user == null) return 0;
        return notificationRepository.countByRecipientAndReadFalse(user);
    }

    @Transactional
    public void markAllRead(User user) {
        if (user == null) return;
        List<UserNotification> unread = notificationRepository.findByRecipientAndReadFalse(user);
        if (!unread.isEmpty()) {
            unread.forEach(n -> n.setRead(true));
            notificationRepository.saveAll(unread);
        }
    }

    @Transactional
    public void markRead(User user, Long notificationId) {
        if (user == null || notificationId == null) return;
        notificationRepository.findById(notificationId).ifPresent(n -> {
            if (n.getRecipient().getId().equals(user.getId()) && !n.isRead()) {
                n.setRead(true);
                notificationRepository.save(n);
            }
        });
    }
}
