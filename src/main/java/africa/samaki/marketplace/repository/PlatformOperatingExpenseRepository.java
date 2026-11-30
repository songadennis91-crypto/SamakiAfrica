package africa.samaki.marketplace.repository;

import africa.samaki.marketplace.model.PlatformOperatingExpense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface PlatformOperatingExpenseRepository extends JpaRepository<PlatformOperatingExpense, Long> {

    List<PlatformOperatingExpense> findAllByOrderByExpenseDateDesc();

    List<PlatformOperatingExpense> findByBillingMonthOrderByExpenseDateDesc(String billingMonth);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM PlatformOperatingExpense e")
    BigDecimal sumTotalOperatingExpenses();

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM PlatformOperatingExpense e WHERE e.billingMonth = :month")
    BigDecimal sumOperatingExpensesByMonth(@Param("month") String month);
}
