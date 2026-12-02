package africa.samaki.marketplace.repository;

import africa.samaki.marketplace.model.Order;
import africa.samaki.marketplace.model.Payment;
import africa.samaki.marketplace.model.PaymentStatus;
import africa.samaki.marketplace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByTransactionReference(String transactionReference);

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    Optional<Payment> findByCheckoutRequestId(String checkoutRequestId);

    List<Payment> findByPayerOrderByInitiatedAtDesc(User payer);

    List<Payment> findByOrderOrderByInitiatedAtDesc(Order order);

    List<Payment> findAllByOrderByInitiatedAtDesc();

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.paymentType = :paymentType AND p.status = africa.samaki.marketplace.model.PaymentStatus.SUCCESSFUL")
    BigDecimal sumSuccessfulByPaymentType(@Param("paymentType") String paymentType);

    @Query("SELECT p.currency, COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.paymentType = :paymentType AND p.status = africa.samaki.marketplace.model.PaymentStatus.SUCCESSFUL GROUP BY p.currency")
    List<Object[]> sumSuccessfulByPaymentTypeGroupedByCurrency(@Param("paymentType") String paymentType);

    @Query("SELECT COALESCE(SUM(p.processingFee), 0) FROM Payment p WHERE p.status = africa.samaki.marketplace.model.PaymentStatus.SUCCESSFUL")
    BigDecimal sumProcessingFees();

    long countByStatus(PaymentStatus status);
}
