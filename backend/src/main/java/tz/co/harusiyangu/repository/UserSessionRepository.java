package tz.co.harusiyangu.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tz.co.harusiyangu.entity.UserSession;

public interface UserSessionRepository extends JpaRepository<UserSession, String> {
}
