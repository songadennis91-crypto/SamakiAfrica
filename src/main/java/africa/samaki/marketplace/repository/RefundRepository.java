package africa.samaki.marketplace.repository;

import africa.samaki.marketplace.model.Refund;
import africa.samaki.marketplace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface RefundRepository extends JpaRepository<Refund, Long> {
    List<Refund> findByRecipientOrderByCreatedAtDesc(User recipient);
    List<Refund> findAllByOrderByCreatedAtDesc();
    Optional<Refund> findByRefundReference(String refundReference);

    @Query("SELECT COALESCE(SUM(r.amount), 0) FROM Refund r WHERE r.status = 'PROCESSED'")
    BigDecimal sumProcessedRefunds();
}
