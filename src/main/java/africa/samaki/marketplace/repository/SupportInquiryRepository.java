package africa.samaki.marketplace.repository;

import africa.samaki.marketplace.model.SupportInquiry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupportInquiryRepository extends JpaRepository<SupportInquiry, Long> {
    List<SupportInquiry> findAllByOrderByCreatedAtDesc();
}
