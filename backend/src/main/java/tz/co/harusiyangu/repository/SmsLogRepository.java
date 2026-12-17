package tz.co.harusiyangu.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tz.co.harusiyangu.entity.SmsLog;

public interface SmsLogRepository extends JpaRepository<SmsLog, Long> {
    List<SmsLog> findByCampaignIdOrderByIdDesc(Long campaignId);
}
