package africa.samaki.marketplace.repository;

import africa.samaki.marketplace.model.User;
import africa.samaki.marketplace.model.UserNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserNotificationRepository extends JpaRepository<UserNotification, Long> {
    List<UserNotification> findTop40ByRecipientOrderByCreatedAtDesc(User recipient);
    List<UserNotification> findByRecipientAndReadFalse(User recipient);
    long countByRecipientAndReadFalse(User recipient);
}
