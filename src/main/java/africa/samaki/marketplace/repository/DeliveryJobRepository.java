package africa.samaki.marketplace.repository;

import africa.samaki.marketplace.model.DeliveryJob;
import africa.samaki.marketplace.model.DeliveryStatus;
import africa.samaki.marketplace.model.Order;
import africa.samaki.marketplace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeliveryJobRepository extends JpaRepository<DeliveryJob, Long> {

    Optional<DeliveryJob> findByOrder(Order order);

    List<DeliveryJob> findByRiderOrderByCreatedAtDesc(User rider);

    List<DeliveryJob> findByStatusOrderByCreatedAtDesc(DeliveryStatus status);

    List<DeliveryJob> findByStatusInOrderByCreatedAtDesc(List<DeliveryStatus> statuses);

    long countByRiderAndStatus(User rider, DeliveryStatus status);
}
