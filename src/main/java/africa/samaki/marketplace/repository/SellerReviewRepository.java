package africa.samaki.marketplace.repository;

import africa.samaki.marketplace.model.SellerReview;
import africa.samaki.marketplace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SellerReviewRepository extends JpaRepository<SellerReview, Long> {
    List<SellerReview> findBySellerOrderByCreatedAtDesc(User seller);
    long countBySeller(User seller);
}
