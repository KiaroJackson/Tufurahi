package tz.co.harusiyangu.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tz.co.harusiyangu.entity.BookingRequest;

public interface BookingRequestRepository extends JpaRepository<BookingRequest, Long> {
    List<BookingRequest> findAllByOrderByIdDesc();
    List<BookingRequest> findByRequesterUserIdOrderByIdDesc(Long userId);
    List<BookingRequest> findByVendorOwnerUserIdOrderByIdDesc(Long ownerUserId);
}
