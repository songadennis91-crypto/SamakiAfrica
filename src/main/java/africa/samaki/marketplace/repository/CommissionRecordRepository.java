package africa.samaki.marketplace.repository;

import africa.samaki.marketplace.model.CommissionRecord;
import africa.samaki.marketplace.model.Order;
import africa.samaki.marketplace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface CommissionRecordRepository extends JpaRepository<CommissionRecord, Long> {

    Optional<CommissionRecord> findByOrder(Order order);

    boolean existsByOrder(Order order);

    List<CommissionRecord> findBySupplierOrderByRecognizedAtDesc(User supplier);

    @Query("SELECT COALESCE(SUM(c.commissionAmount), 0) FROM CommissionRecord c WHERE c.status = 'RECOGNIZED'")
    BigDecimal sumRecognizedCommissions();

    @Query("SELECT c.currency, COALESCE(SUM(c.commissionAmount), 0) FROM CommissionRecord c WHERE c.status = 'RECOGNIZED' GROUP BY c.currency")
    List<Object[]> sumRecognizedCommissionsByCurrency();

    @Query("SELECT c.country, c.currency, COUNT(c), COALESCE(SUM(c.grossAmount), 0), COALESCE(SUM(c.commissionAmount), 0) " +
           "FROM CommissionRecord c WHERE c.status IN ('RECOGNIZED', 'WAIVED_PROMO', 'OWNER_EXEMPT') " +
           "GROUP BY c.country, c.currency ORDER BY c.country ASC")
    List<Object[]> summarizeByCountryAndCurrency();
}
