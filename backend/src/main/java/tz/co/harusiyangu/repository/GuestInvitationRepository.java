package tz.co.harusiyangu.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tz.co.harusiyangu.entity.GuestInvitation;

public interface GuestInvitationRepository extends JpaRepository<GuestInvitation, Long> {
    List<GuestInvitation> findByCampaignIdOrderByIdDesc(Long campaignId);
    Optional<GuestInvitation> findByInviteCodeIgnoreCase(String inviteCode);
    boolean existsByInviteCodeIgnoreCase(String inviteCode);
}
