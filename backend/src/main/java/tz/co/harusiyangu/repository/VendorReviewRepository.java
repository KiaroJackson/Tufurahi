package tz.co.harusiyangu.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tz.co.harusiyangu.entity.VendorReview;

public interface VendorReviewRepository extends JpaRepository<VendorReview, Long> {
    List<VendorReview> findByVendorIdOrderByIdDesc(Long vendorId);
    boolean existsByBookingId(Long bookingId);
}
