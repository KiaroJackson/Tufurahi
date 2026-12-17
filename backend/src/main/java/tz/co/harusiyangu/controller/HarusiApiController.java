package tz.co.harusiyangu.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import tz.co.harusiyangu.entity.UserAccount;
import tz.co.harusiyangu.service.AuthService;
import tz.co.harusiyangu.service.CommunicationService;
import tz.co.harusiyangu.service.HarusiService;

@RestController
@RequestMapping("/api")
public class HarusiApiController {

    private final AuthService authService;
    private final HarusiService harusiService;
    private final CommunicationService commService;

    public HarusiApiController(
            AuthService authService,
            HarusiService harusiService,
            CommunicationService commService
    ) {
        this.authService = authService;
        this.harusiService = harusiService;
        this.commService = commService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "ok", "app", "Harusi Yangu");
    }

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        return harusiService.getOverview();
    }

    // --- Auth ---

    @PostMapping("/auth/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, Object> payload) {
        Map<String, Object> res = authService.register(payload);
        return withSessionCookie(HttpStatus.CREATED, (String) res.get("token"), Map.of("user", res.get("user")));
    }

    @PostMapping("/auth/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, Object> payload) {
        String u = payload.get("username") == null ? "" : String.valueOf(payload.get("username"));
        String p = payload.get("password") == null ? "" : String.valueOf(payload.get("password"));
        Map<String, Object> res = authService.login(u, p);
        return withSessionCookie(HttpStatus.OK, (String) res.get("token"), Map.of("user", res.get("user")));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Map<String, Object>> logout(HttpServletRequest request) {
        authService.logout(request);
        ResponseCookie clear = ResponseCookie.from(AuthService.SESSION_COOKIE, "")
                .httpOnly(true).sameSite("Lax").path("/").maxAge(0).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, clear.toString())
                .body(Map.of("logged_out", true));
    }

    @GetMapping("/auth/me")
    public Map<String, Object> me(HttpServletRequest request) {
        UserAccount u = authService.getSessionUser(request);
        return Map.of("user", u == null ? Map.of() : authService.serializeUser(u), "authenticated", u != null);
    }

    // --- Vendors ---

    @GetMapping("/vendors")
    public Map<String, Object> listVendors(
            @RequestParam(defaultValue = "ALL") String category,
            @RequestParam(defaultValue = "all") String city,
            @RequestParam(defaultValue = "all") String area,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) Long maxPrice
    ) {
        return Map.of("vendors", harusiService.listVendors(category, city, area, q, maxPrice));
    }

    @GetMapping("/vendors/manage")
    public Map<String, Object> listManagedVendors(HttpServletRequest request) {
        UserAccount actor = authService.requireAuth(request, "vendor", "admin");
        return Map.of("vendors", harusiService.listManagedVendors(actor));
    }

    @GetMapping("/vendors/{id}")
    public Map<String, Object> getVendor(@PathVariable Long id) {
        return Map.of("vendor", harusiService.getVendor(id));
    }

    @GetMapping("/vendors/{id}/reviews")
    public Map<String, Object> listVendorReviews(@PathVariable Long id) {
        return Map.of("reviews", harusiService.listVendorReviews(id));
    }

    @PostMapping("/vendors")
    public ResponseEntity<Map<String, Object>> createVendor(
            HttpServletRequest request,
            @RequestBody Map<String, Object> payload
    ) {
        UserAccount actor = authService.requireAuth(request, "vendor", "admin");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("vendor", harusiService.createVendor(payload, actor)));
    }

    @PutMapping("/vendors/{id}/verify")
    public Map<String, Object> verifyVendor(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> payload
    ) {
        authService.requireAuth(request, "admin");
        boolean verified = payload.get("verified") == null || Boolean.parseBoolean(String.valueOf(payload.get("verified")));
        return Map.of("vendor", harusiService.toggleVerifyVendor(id, verified));
    }

    @DeleteMapping("/vendors/{id}")
    public Map<String, Object> deleteVendor(HttpServletRequest request, @PathVariable Long id) {
        UserAccount actor = authService.requireAuth(request, "vendor", "admin");
        harusiService.deleteVendor(id, actor);
        return Map.of("deleted", true);
    }

    // --- Bookings ---

    @PostMapping("/bookings")
    public ResponseEntity<Map<String, Object>> createBooking(
            HttpServletRequest request,
            @RequestBody Map<String, Object> payload
    ) {
        UserAccount actor = authService.requireAuth(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("booking", harusiService.createBooking(payload, actor)));
    }

    @GetMapping("/bookings")
    public Map<String, Object> listBookings(HttpServletRequest request) {
        UserAccount actor = authService.requireAuth(request);
        return Map.of("bookings", harusiService.listBookings(actor));
    }

    @PutMapping("/bookings/{id}/status")
    public Map<String, Object> updateBookingStatus(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> payload
    ) {
        UserAccount actor = authService.requireAuth(request);
        return Map.of("booking", harusiService.updateBookingStatus(id, payload, actor));
    }

    @PostMapping("/bookings/{id}/review")
    public ResponseEntity<Map<String, Object>> submitReview(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> payload
    ) {
        UserAccount actor = authService.requireAuth(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("review", harusiService.submitReview(id, payload, actor)));
    }

    // --- Michango Campaigns & Contributions ---

    @GetMapping("/campaigns")
    public Map<String, Object> listCampaigns() {
        return Map.of("campaigns", harusiService.listCampaigns());
    }

    @GetMapping("/campaigns/{id}")
    public Map<String, Object> getCampaign(@PathVariable Long id) {
        return Map.of("campaign", harusiService.getCampaign(id));
    }

    @PostMapping("/campaigns")
    public ResponseEntity<Map<String, Object>> createCampaign(
            HttpServletRequest request,
            @RequestBody Map<String, Object> payload
    ) {
        UserAccount actor = authService.requireAuth(request, "couple", "admin");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("campaign", harusiService.createCampaign(payload, actor)));
    }

    @PostMapping("/campaigns/{id}/contributions")
    public ResponseEntity<Map<String, Object>> addContribution(
            @PathVariable Long id,
            @RequestBody Map<String, Object> payload
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("campaign", harusiService.addContribution(id, payload)));
    }

    @PutMapping("/contributions/{id}/pay")
    public Map<String, Object> recordPayment(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> payload
    ) {
        authService.requireAuth(request, "couple", "admin");
        return Map.of("campaign", harusiService.recordPayment(id, payload));
    }

    @GetMapping(value = "/campaigns/{id}/export.csv", produces = "text/csv; charset=utf-8")
    public ResponseEntity<String> exportMichango(@PathVariable Long id) {
        String csv = harusiService.exportMichangoCsv(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"harusi-michango-" + id + ".csv\"")
                .body(csv);
    }

    // --- SMS Reminders for Michango ---

    @PostMapping("/campaigns/{id}/reminders/sms")
    public Map<String, Object> sendMichangoReminders(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> payload
    ) {
        authService.requireAuth(request, "couple", "admin");
        return commService.sendMichangoReminders(id, payload == null ? Map.of() : payload);
    }

    @GetMapping("/campaigns/{id}/sms-logs")
    public Map<String, Object> listSmsLogs(@PathVariable Long id) {
        return Map.of("logs", commService.listSmsLogs(id));
    }

    // --- Electronic Invitation Cards & Broadcasting ---

    @GetMapping("/campaigns/{id}/invitations")
    public Map<String, Object> listInvitations(@PathVariable Long id) {
        return commService.listInvitations(id);
    }

    @PostMapping("/campaigns/{id}/invitations")
    public ResponseEntity<Map<String, Object>> createInvitations(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> payload
    ) {
        authService.requireAuth(request, "couple", "admin");
        return ResponseEntity.status(HttpStatus.CREATED).body(commService.createInvitations(id, payload));
    }

    @PostMapping("/campaigns/{id}/invitations/broadcast")
    public Map<String, Object> broadcastInvitations(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> payload
    ) {
        authService.requireAuth(request, "couple", "admin");
        return commService.broadcastInvitations(id, payload == null ? Map.of() : payload);
    }

    @GetMapping("/invitations/code/{code}")
    public Map<String, Object> getInvitationByCode(@PathVariable String code) {
        return Map.of("invitation", commService.getInvitationByCode(code));
    }

    @PutMapping("/invitations/{id}/rsvp")
    public Map<String, Object> updateRsvp(
            @PathVariable Long id,
            @RequestBody Map<String, Object> payload
    ) {
        String status = payload.get("rsvp_status") == null ? "" : String.valueOf(payload.get("rsvp_status"));
        return Map.of("invitation", commService.updateRsvp(id, status));
    }

    @PutMapping("/invitations/{id}/checkin")
    public Map<String, Object> toggleCheckIn(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> payload
    ) {
        authService.requireAuth(request, "couple", "admin");
        boolean checkedIn = payload.get("checked_in") == null || Boolean.parseBoolean(String.valueOf(payload.get("checked_in")));
        return Map.of("invitation", commService.toggleCheckIn(id, checkedIn));
    }

    @DeleteMapping("/invitations/{id}")
    public Map<String, Object> deleteInvitation(HttpServletRequest request, @PathVariable Long id) {
        authService.requireAuth(request, "couple", "admin");
        commService.deleteInvitation(id);
        return Map.of("deleted", true);
    }

    private ResponseEntity<Map<String, Object>> withSessionCookie(HttpStatus status, String token, Map<String, Object> body) {
        ResponseCookie cookie = ResponseCookie.from(AuthService.SESSION_COOKIE, token)
                .httpOnly(true).sameSite("Lax").path("/")
                .maxAge(Duration.ofHours(AuthService.SESSION_TTL_HOURS)).build();
        return ResponseEntity.status(status).header(HttpHeaders.SET_COOKIE, cookie.toString()).body(body);
    }
}
