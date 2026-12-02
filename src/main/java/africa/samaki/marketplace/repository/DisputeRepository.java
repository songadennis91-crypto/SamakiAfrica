package africa.samaki.marketplace.repository;

import africa.samaki.marketplace.model.Dispute;
import africa.samaki.marketplace.model.Order;
import africa.samaki.marketplace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DisputeRepository extends JpaRepository<Dispute, Long> {
    List<Dispute> findByRaisedByOrderByCreatedAtDesc(User raisedBy);
    List<Dispute> findByOrderOrderByCreatedAtDesc(Order order);
    List<Dispute> findAllByOrderByCreatedAtDesc();
    long countByStatus(String status);
}
