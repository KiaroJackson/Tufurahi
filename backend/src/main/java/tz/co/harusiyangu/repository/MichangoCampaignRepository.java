package tz.co.harusiyangu.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tz.co.harusiyangu.entity.MichangoCampaign;

public interface MichangoCampaignRepository extends JpaRepository<MichangoCampaign, Long> {
    List<MichangoCampaign> findAllByOrderByIdDesc();
    Optional<MichangoCampaign> findBySlugIgnoreCase(String slug);
    boolean existsBySlugIgnoreCase(String slug);
}
