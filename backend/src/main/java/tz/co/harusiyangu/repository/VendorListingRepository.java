package tz.co.harusiyangu.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tz.co.harusiyangu.entity.VendorListing;

public interface VendorListingRepository extends JpaRepository<VendorListing, Long> {
    List<VendorListing> findAllByOrderByVerifiedDescRatingDescIdDesc();
    List<VendorListing> findByVerifiedTrueOrderByRatingDescIdDesc();
    List<VendorListing> findByOwnerUserIdOrderByIdDesc(Long ownerUserId);
    long countByVerifiedFalse();
    boolean existsByCategory(String category);
    boolean existsByNameIgnoreCase(String name);
}
