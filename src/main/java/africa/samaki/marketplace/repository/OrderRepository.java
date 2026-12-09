package africa.samaki.marketplace.repository;

import africa.samaki.marketplace.model.Order;
import africa.samaki.marketplace.model.OrderStatus;
import africa.samaki.marketplace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByBuyerOrderByCreatedAtDesc(User buyer);

    List<Order> findByListing_FisherOrderByCreatedAtDesc(User fisher);

    List<Order> findByListing_FisherAndStatusOrderByCreatedAtDesc(User fisher, OrderStatus status);

    List<Order> findAllByOrderByCreatedAtDesc();

    long countByStatus(OrderStatus status);

    long countByListing_Fisher(User fisher);

    long countByBuyer(User buyer);

    @Query("SELECT COALESCE(SUM(o.totalPrice), 0) FROM Order o WHERE o.listing.fisher = :fisher AND o.status = africa.samaki.marketplace.model.OrderStatus.COMPLETED")
    BigDecimal sumCompletedSalesByFisher(@Param("fisher") User fisher);

    @Query("SELECT COALESCE(SUM(o.commissionAmount), 0) FROM Order o WHERE o.listing.fisher = :fisher AND o.status = africa.samaki.marketplace.model.OrderStatus.COMPLETED")
    BigDecimal sumCommissionsByFisher(@Param("fisher") User fisher);

    @Query("SELECT COALESCE(SUM(o.supplierNetAmount), 0) FROM Order o WHERE o.listing.fisher = :fisher AND o.status = africa.samaki.marketplace.model.OrderStatus.COMPLETED")
    BigDecimal sumNetEarningsByFisher(@Param("fisher") User fisher);

    @Query("SELECT COALESCE(SUM(o.totalPrice), 0) FROM Order o WHERE o.status = africa.samaki.marketplace.model.OrderStatus.COMPLETED")
    BigDecimal sumGrossMarketplaceValue();

    @Query("SELECT COALESCE(SUM(o.supplierNetAmount), 0) FROM Order o WHERE o.status = africa.samaki.marketplace.model.OrderStatus.COMPLETED")
    BigDecimal sumTotalSupplierNetEarnings();

    @Query("SELECT COALESCE(SUM(o.totalPrice), 0) FROM Order o WHERE o.paymentConfirmed = false AND o.status IN (africa.samaki.marketplace.model.OrderStatus.ACCEPTED, africa.samaki.marketplace.model.OrderStatus.PAYMENT_PENDING)")
    BigDecimal sumOutstandingOrderReceivables();

    @Query("SELECT COALESCE(SUM(o.commissionAmount), 0) FROM Order o WHERE o.status = africa.samaki.marketplace.model.OrderStatus.COMPLETED")
    BigDecimal sumTotalCommissionsRecognized();
}
