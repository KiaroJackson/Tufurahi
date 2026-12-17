package tz.co.harusiyangu.service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tz.co.harusiyangu.entity.UserAccount;
import tz.co.harusiyangu.entity.UserSession;
import tz.co.harusiyangu.exception.ApiException;
import tz.co.harusiyangu.repository.UserAccountRepository;
import tz.co.harusiyangu.repository.UserSessionRepository;

@Service
public class AuthService {

    public static final String SESSION_COOKIE = "hy_session";
    public static final long SESSION_TTL_HOURS = 24L;
    private static final Set<String> REGISTER_ROLES = Set.of("couple", "vendor");

    private final UserAccountRepository userRepo;
    private final UserSessionRepository sessionRepo;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecureRandom random = new SecureRandom();

    public AuthService(UserAccountRepository userRepo, UserSessionRepository sessionRepo) {
        this.userRepo = userRepo;
        this.sessionRepo = sessionRepo;
    }

    public String extractToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie c : cookies) {
            if (SESSION_COOKIE.equals(c.getName())) return c.getValue();
        }
        return null;
    }

    @Transactional
    public Map<String, Object> register(Map<String, Object> payload) {
        String username = str(payload.get("username")).toLowerCase(Locale.ROOT);
        String fullName = str(payload.get("full_name"));
        String phone = str(payload.get("phone"));
        String role = str(payload.get("role")).toLowerCase(Locale.ROOT);
        if (role.isEmpty()) role = "couple";
        String password = payload.get("password") == null ? "" : String.valueOf(payload.get("password"));

        if (username.length() < 3 || username.contains(" ")) {
            throw new ApiException("Username must be at least 3 characters with no spaces.");
        }
        if (fullName.isEmpty()) fullName = username;
        if (!REGISTER_ROLES.contains(role)) {
            throw new ApiException("Role must be 'couple' or 'vendor'.");
        }
        if (password.length() < 4) {
            throw new ApiException("Password must be at least 4 characters.");
        }
        if (userRepo.existsByUsernameIgnoreCase(username)) {
            throw new ApiException("Username '" + username + "' is already taken.", HttpStatus.CONFLICT);
        }

        UserAccount u = new UserAccount();
        u.setUsername(username);
        u.setFullName(fullName);
        u.setPhone(phone);
        u.setRole(role);
        u.setPasswordHash(encoder.encode(password));
        u.setActive(true);
        u.setCreatedAt(Instant.now());
        UserAccount saved = userRepo.save(u);
        return issueSession(saved);
    }

    @Transactional
    public Map<String, Object> login(String username, String password) {
        String uname = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        if (uname.isEmpty() || password == null || password.isEmpty()) {
            throw new ApiException("Username and password are required.");
        }
        UserAccount user = userRepo.findByUsernameIgnoreCaseAndActiveTrue(uname)
                .orElseThrow(() -> new ApiException("Invalid username or password.", HttpStatus.UNAUTHORIZED));
        if (!encoder.matches(password, user.getPasswordHash())) {
            throw new ApiException("Invalid username or password.", HttpStatus.UNAUTHORIZED);
        }
        return issueSession(user);
    }

    private Map<String, Object> issueSession(UserAccount user) {
        byte[] raw = new byte[32];
        random.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        Instant now = Instant.now();

        UserSession session = new UserSession();
        session.setToken(token);
        session.setUser(user);
        session.setCreatedAt(now);
        session.setExpiresAt(now.plus(Duration.ofHours(SESSION_TTL_HOURS)));
        sessionRepo.save(session);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("token", token);
        res.put("user", serializeUser(user));
        return res;
    }

    @Transactional
    public UserAccount getSessionUser(HttpServletRequest request) {
        String token = extractToken(request);
        if (token == null || token.isBlank()) return null;
        Optional<UserSession> opt = sessionRepo.findById(token);
        if (opt.isEmpty()) return null;
        UserSession s = opt.get();
        if (s.getExpiresAt().isBefore(Instant.now()) || !s.getUser().isActive()) {
            sessionRepo.delete(s);
            return null;
        }
        return s.getUser();
    }

    public UserAccount requireAuth(HttpServletRequest request, String... roles) {
        UserAccount user = getSessionUser(request);
        if (user == null) {
            throw new ApiException("Please sign in to continue.", HttpStatus.UNAUTHORIZED);
        }
        if (roles != null && roles.length > 0 && !Arrays.asList(roles).contains(user.getRole())) {
            throw new ApiException("You do not have permission for this action.", HttpStatus.FORBIDDEN);
        }
        return user;
    }

    @Transactional
    public void logout(HttpServletRequest request) {
        String token = extractToken(request);
        if (token != null && !token.isBlank()) {
            sessionRepo.deleteById(token);
        }
    }

    public Map<String, Object> serializeUser(UserAccount u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("full_name", u.getFullName());
        m.put("phone", u.getPhone() == null ? "" : u.getPhone());
        m.put("role", u.getRole());
        m.put("created_at", u.getCreatedAt().toString());
        return m;
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }
}
