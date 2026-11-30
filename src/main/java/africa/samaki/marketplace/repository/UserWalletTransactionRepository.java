package africa.samaki.marketplace.repository;

import africa.samaki.marketplace.model.User;
import africa.samaki.marketplace.model.UserWalletTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserWalletTransactionRepository extends JpaRepository<UserWalletTransaction, Long> {

    List<UserWalletTransaction> findByUserOrderByCreatedAtDesc(User user);

    Optional<UserWalletTransaction> findByReceiptNumber(String receiptNumber);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM UserWalletTransaction t WHERE t.user = :user AND t.isCredit = true")
    BigDecimal sumCreditsByUser(@Param("user") User user);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM UserWalletTransaction t WHERE t.user = :user AND t.isCredit = false")
    BigDecimal sumDebitsByUser(@Param("user") User user);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM UserWalletTransaction t WHERE t.user = :user AND t.transactionType = 'COMMISSION_DEDUCTION'")
    BigDecimal sumCommissionsByUser(@Param("user") User user);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM UserWalletTransaction t WHERE t.user = :user AND t.transactionType = 'SALE_EARNING'")
    BigDecimal sumGrossSalesByUser(@Param("user") User user);
}
