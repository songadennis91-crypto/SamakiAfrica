package africa.samaki.marketplace.repository;

import africa.samaki.marketplace.model.MediaAsset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, Long> {
    Optional<MediaAsset> findByFileName(String fileName);
}
