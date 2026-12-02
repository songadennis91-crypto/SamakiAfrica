package africa.samaki.marketplace.repository;

import africa.samaki.marketplace.model.Order;
import africa.samaki.marketplace.model.Payout;
import africa.samaki.marketplace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PayoutRepository extends JpaRepository<Payout, Long> {
    List<Payout> findBySupplierOrderByCreatedAtDesc(User supplier);
    List<Payout> findAllByOrderByCreatedAtDesc();
    Optional<Payout> findByOrder(Order order);
    Optional<Payout> findByPayoutReference(String payoutReference);
}
