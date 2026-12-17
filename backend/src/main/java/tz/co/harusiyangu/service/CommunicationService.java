package tz.co.harusiyangu.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tz.co.harusiyangu.entity.*;
import tz.co.harusiyangu.exception.ApiException;
import tz.co.harusiyangu.repository.*;

@Service
public class CommunicationService {

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Set<String> VALID_CARD_TYPES = Set.of("Single", "Double", "VIP", "Kamati");
    private static final Set<String> VALID_RSVP = Set.of("PENDING", "ACCEPTED", "DECLINED");
    private static final String DEFAULT_REMINDER_TEMPLATE =
            "Habari {name}, tunakukumbusha ahadi yako ya mchango wa {title} ({date}). "
            + "Salio: Tsh {balance}. Tuma kupitia {payment_info}. Asante sana!";

    private final MichangoCampaignRepository campaignRepo;
    private final GuestInvitationRepository inviteRepo;
    private final SmsLogRepository smsLogRepo;
    private final SmsGatewayService smsGateway;
    private final SecureRandom random = new SecureRandom();

    public CommunicationService(
            MichangoCampaignRepository campaignRepo,
            GuestInvitationRepository inviteRepo,
            SmsLogRepository smsLogRepo,
            SmsGatewayService smsGateway
    ) {
        this.campaignRepo = campaignRepo;
        this.inviteRepo = inviteRepo;
        this.smsLogRepo = smsLogRepo;
        this.smsGateway = smsGateway;
    }

    // -----------------------------------------------------------------------
    // SMS Reminders for Michango
    // -----------------------------------------------------------------------

    @Transactional
    public Map<String, Object> sendMichangoReminders(Long campaignId, Map<String, Object> payload) {
        MichangoCampaign camp = campaignRepo.findById(campaignId)
                .orElseThrow(() -> new ApiException("Michango campaign #" + campaignId + " not found.", HttpStatus.NOT_FOUND));

        String template = str(payload.get("template"));
        if (template.isEmpty()) template = DEFAULT_REMINDER_TEMPLATE;

        Long targetContribId = payload.get("contribution_id") != null && !str(payload.get("contribution_id")).isEmpty()
                ? Long.parseLong(str(payload.get("contribution_id")))
                : null;

        List<MichangoContribution> targets = camp.getContributions().stream()
                .filter(c -> targetContribId == null || c.getId().equals(targetContribId))
                .filter(c -> c.getPledgedTsh() > c.getPaidTsh())
                .toList();

        if (targets.isEmpty()) {
            throw new ApiException("No contributors with an unpaid pledge balance were found.");
        }

        String paymentInfo = buildPaymentInfo(camp);
        int sentCount = 0;
        int failedCount = 0;
        List<Map<String, Object>> createdLogs = new ArrayList<>();
        Instant now = Instant.now();

        for (MichangoContribution c : targets) {
            long balance = Math.max(0L, c.getPledgedTsh() - c.getPaidTsh());
            String msg = template
                    .replace("{name}", c.getContributorName())
                    .replace("{couple}", camp.getCoupleNames())
                    .replace("{title}", camp.getTitle())
                    .replace("{date}", camp.getEventDate())
                    .replace("{pledged}", String.format(Locale.US, "%,d", c.getPledgedTsh()))
                    .replace("{paid}", String.format(Locale.US, "%,d", c.getPaidTsh()))
                    .replace("{balance}", String.format(Locale.US, "%,d", balance))
                    .replace("{mpesa}", str(camp.getMpesaNumber()))
                    .replace("{mixx}", str(camp.getMixxNumber()))
                    .replace("{payment_info}", paymentInfo);

            SmsGatewayService.SmsResult res = smsGateway.sendSms(c.getContributorPhone(), msg);
            SmsLog log = new SmsLog();
            log.setCampaignId(campaignId);
            log.setSmsType("MICHANGO_REMINDER");
            log.setRecipientName(c.getContributorName());
            log.setRecipientPhone(str(c.getContributorPhone()).isEmpty() ? "(no phone)" : c.getContributorPhone());
            log.setMessageBody(msg);
            log.setDeliveryStatus(res.status());
            log.setProviderName(res.provider());
            log.setProviderRef(res.reference());
            log.setSentAt(now);
            SmsLog saved = smsLogRepo.save(log);
            createdLogs.add(serializeSmsLog(saved));

            if ("FAILED".equals(res.status())) {
                failedCount++;
            } else {
                sentCount++;
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("sent_count", sentCount);
        out.put("failed_count", failedCount);
        out.put("logs", createdLogs);
        return out;
    }

    public List<Map<String, Object>> listSmsLogs(Long campaignId) {
        return smsLogRepo.findByCampaignIdOrderByIdDesc(campaignId).stream()
                .map(this::serializeSmsLog)
                .toList();
    }

    // -----------------------------------------------------------------------
    // Electronic Invitation Cards & Broadcasting
    // -----------------------------------------------------------------------

    public Map<String, Object> listInvitations(Long campaignId) {
        MichangoCampaign camp = campaignRepo.findById(campaignId)
                .orElseThrow(() -> new ApiException("Michango campaign #" + campaignId + " not found.", HttpStatus.NOT_FOUND));
        List<GuestInvitation> list = inviteRepo.findByCampaignIdOrderByIdDesc(campaignId);

        int totalSeats = 0;
        int sentCount = 0;
        int acceptedCount = 0;
        int checkedInCount = 0;
        for (GuestInvitation inv : list) {
            totalSeats += inv.getSeatCount();
            if (inv.isInviteSent()) sentCount++;
            if ("ACCEPTED".equals(inv.getRsvpStatus())) acceptedCount++;
            if (inv.isCheckedIn()) checkedInCount++;
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("total_cards", list.size());
        summary.put("total_seats", totalSeats);
        summary.put("sent_count", sentCount);
        summary.put("accepted_count", acceptedCount);
        summary.put("checked_in_count", checkedInCount);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("summary", summary);
        out.put("invitations", list.stream().map(i -> serializeInvitation(i, camp)).toList());
        return out;
    }

    @Transactional
    public Map<String, Object> createInvitations(Long campaignId, Map<String, Object> payload) {
        MichangoCampaign camp = campaignRepo.findById(campaignId)
                .orElseThrow(() -> new ApiException("Michango campaign #" + campaignId + " not found.", HttpStatus.NOT_FOUND));

        String bulk = str(payload.get("bulk_lines"));
        String defaultDress = str(payload.get("dress_code"));
        if (defaultDress.isEmpty()) defaultDress = "Formal / Traditional Elegance";

        List<GuestInvitation> created = new ArrayList<>();
        Instant now = Instant.now();

        if (!bulk.isEmpty()) {
            // Each line: Name, Phone, CardType (optional), Seats (optional), Table (optional)
            for (String line : bulk.split("\\r?\\n")) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()) continue;
                String[] parts = trimmed.split(",");
                String gName = parts.length > 0 ? parts[0].trim() : "";
                String gPhone = parts.length > 1 ? parts[1].trim() : "";
                String cType = parts.length > 2 && !parts[2].trim().isEmpty() ? normalizeCardType(parts[2].trim()) : "Single";
                int seats = parts.length > 3 && !parts[3].trim().isEmpty() ? parseSeats(parts[3].trim(), cType) : defaultSeats(cType);
                String table = parts.length > 4 ? parts[4].trim() : "";
                if (gName.isEmpty() || gPhone.isEmpty()) {
                    throw new ApiException("Each bulk line must have at least: Guest Name, Phone");
                }
                created.add(buildInvitation(camp, gName, gPhone, cType, seats, table, defaultDress, now));
            }
            if (created.isEmpty()) {
                throw new ApiException("No valid guest lines found.");
            }
            inviteRepo.saveAll(created);
        } else {
            String gName = str(payload.get("guest_name"));
            String gPhone = str(payload.get("guest_phone"));
            if (gName.isEmpty()) throw new ApiException("Guest name is required.");
            if (gPhone.isEmpty()) throw new ApiException("Guest phone is required.");
            String cType = normalizeCardType(str(payload.get("card_type")));
            int seats = payload.get("seat_count") != null && !str(payload.get("seat_count")).isEmpty()
                    ? parseSeats(str(payload.get("seat_count")), cType)
                    : defaultSeats(cType);
            String table = str(payload.get("table_label"));
            GuestInvitation inv = buildInvitation(camp, gName, gPhone, cType, seats, table, defaultDress, now);
            created.add(inviteRepo.save(inv));
        }

        Map<String, Object> result = listInvitations(campaignId);
        result.put("created_count", created.size());
        return result;
    }

    public Map<String, Object> getInvitationByCode(String code) {
        GuestInvitation inv = inviteRepo.findByInviteCodeIgnoreCase(str(code))
                .orElseThrow(() -> new ApiException("Invitation card '" + code + "' not found.", HttpStatus.NOT_FOUND));
        return serializeInvitation(inv, inv.getCampaign());
    }

    @Transactional
    public Map<String, Object> updateRsvp(Long invitationId, String rsvpStatus) {
        GuestInvitation inv = inviteRepo.findById(invitationId)
                .orElseThrow(() -> new ApiException("Invitation #" + invitationId + " not found.", HttpStatus.NOT_FOUND));
        String next = str(rsvpStatus).toUpperCase(Locale.ROOT);
        if (!VALID_RSVP.contains(next)) {
            throw new ApiException("RSVP status must be PENDING, ACCEPTED, or DECLINED.");
        }
        inv.setRsvpStatus(next);
        return serializeInvitation(inviteRepo.save(inv), inv.getCampaign());
    }

    @Transactional
    public Map<String, Object> toggleCheckIn(Long invitationId, boolean checkedIn) {
        GuestInvitation inv = inviteRepo.findById(invitationId)
                .orElseThrow(() -> new ApiException("Invitation #" + invitationId + " not found.", HttpStatus.NOT_FOUND));
        inv.setCheckedIn(checkedIn);
        inv.setCheckedInAt(checkedIn ? Instant.now() : null);
        if (checkedIn && "PENDING".equals(inv.getRsvpStatus())) {
            inv.setRsvpStatus("ACCEPTED");
        }
        return serializeInvitation(inviteRepo.save(inv), inv.getCampaign());
    }

    @Transactional
    public void deleteInvitation(Long invitationId) {
        if (!inviteRepo.existsById(invitationId)) {
            throw new ApiException("Invitation #" + invitationId + " not found.", HttpStatus.NOT_FOUND);
        }
        inviteRepo.deleteById(invitationId);
    }

    @Transactional
    public Map<String, Object> broadcastInvitations(Long campaignId, Map<String, Object> payload) {
        MichangoCampaign camp = campaignRepo.findById(campaignId)
                .orElseThrow(() -> new ApiException("Michango campaign #" + campaignId + " not found.", HttpStatus.NOT_FOUND));

        Long singleId = payload.get("invitation_id") != null && !str(payload.get("invitation_id")).isEmpty()
                ? Long.parseLong(str(payload.get("invitation_id")))
                : null;
        boolean onlyUnsent = payload.get("only_unsent") == null || Boolean.parseBoolean(str(payload.get("only_unsent")));
        String baseUrl = str(payload.get("base_url"));
        if (baseUrl.isEmpty()) baseUrl = "http://localhost:5174";
        if (baseUrl.endsWith("/")) baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        String customNote = str(payload.get("custom_message"));

        List<GuestInvitation> targets = inviteRepo.findByCampaignIdOrderByIdDesc(campaignId).stream()
                .filter(i -> singleId == null || i.getId().equals(singleId))
                .filter(i -> singleId != null || !onlyUnsent || !i.isInviteSent())
                .toList();

        if (targets.isEmpty()) {
            throw new ApiException("No matching guests to broadcast invitations to.");
        }

        int sentCount = 0;
        int failedCount = 0;
        Instant now = Instant.now();

        for (GuestInvitation inv : targets) {
            String cardLink = baseUrl + "/?invite=" + inv.getInviteCode();
            String msg = "KARIBU " + inv.getGuestName() + "! Umealikwa kwenye " + camp.getTitle()
                    + " tarehe " + camp.getEventDate()
                    + (str(camp.getVenueName()).isEmpty() ? "" : " ukumbi wa " + camp.getVenueName())
                    + ". Kadi yako (" + inv.getCardType() + ", viti " + inv.getSeatCount() + "): "
                    + inv.getInviteCode() + " | Fungua e-Card: " + cardLink
                    + (customNote.isEmpty() ? "" : " — " + customNote);

            SmsGatewayService.SmsResult res = smsGateway.sendSms(inv.getGuestPhone(), msg);
            SmsLog log = new SmsLog();
            log.setCampaignId(campaignId);
            log.setSmsType("INVITATION_CARD");
            log.setRecipientName(inv.getGuestName());
            log.setRecipientPhone(inv.getGuestPhone());
            log.setMessageBody(msg);
            log.setDeliveryStatus(res.status());
            log.setProviderName(res.provider());
            log.setProviderRef(res.reference());
            log.setSentAt(now);
            smsLogRepo.save(log);

            if ("FAILED".equals(res.status())) {
                failedCount++;
            } else {
                inv.setInviteSent(true);
                inv.setSentAt(now);
                inviteRepo.save(inv);
                sentCount++;
            }
        }

        Map<String, Object> out = listInvitations(campaignId);
        out.put("sent_count", sentCount);
        out.put("failed_count", failedCount);
        return out;
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private GuestInvitation buildInvitation(
            MichangoCampaign camp, String name, String phone, String cardType,
            int seats, String table, String dressCode, Instant now
    ) {
        GuestInvitation inv = new GuestInvitation();
        inv.setCampaign(camp);
        inv.setInviteCode(generateInviteCode());
        inv.setGuestName(name);
        inv.setGuestPhone(phone);
        inv.setCardType(cardType);
        inv.setSeatCount(seats);
        inv.setTableLabel(table);
        inv.setDressCode(dressCode);
        inv.setRsvpStatus("PENDING");
        inv.setInviteSent(false);
        inv.setCheckedIn(false);
        inv.setCreatedAt(now);
        return inv;
    }

    private String generateInviteCode() {
        while (true) {
            StringBuilder sb = new StringBuilder("TF-");
            for (int i = 0; i < 6; i++) {
                sb.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
            }
            String code = sb.toString();
            if (!inviteRepo.existsByInviteCodeIgnoreCase(code)) {
                return code;
            }
        }
    }

    private String normalizeCardType(String raw) {
        if (raw == null || raw.isBlank()) return "Single";
        for (String valid : VALID_CARD_TYPES) {
            if (valid.equalsIgnoreCase(raw.trim())) return valid;
        }
        return "Single";
    }

    private int defaultSeats(String cardType) {
        return "Double".equalsIgnoreCase(cardType) ? 2 : 1;
    }

    private int parseSeats(String raw, String cardType) {
        try {
            int n = Integer.parseInt(raw.trim());
            return Math.max(1, Math.min(n, 20));
        } catch (NumberFormatException ex) {
            return defaultSeats(cardType);
        }
    }

    private String buildPaymentInfo(MichangoCampaign camp) {
        List<String> parts = new ArrayList<>();
        if (!str(camp.getMpesaNumber()).isEmpty()) parts.add("M-Pesa " + camp.getMpesaNumber());
        if (!str(camp.getMixxNumber()).isEmpty()) parts.add("Mixx " + camp.getMixxNumber());
        if (!str(camp.getAirtelNumber()).isEmpty()) parts.add("Airtel " + camp.getAirtelNumber());
        if (parts.isEmpty() && !str(camp.getBankDetails()).isEmpty()) parts.add(camp.getBankDetails());
        return parts.isEmpty() ? "Kamati ya Sherehe" : String.join(" / ", parts);
    }

    private Map<String, Object> serializeInvitation(GuestInvitation i, MichangoCampaign camp) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", i.getId());
        m.put("campaign_id", camp.getId());
        m.put("campaign_title", camp.getTitle());
        m.put("couple_names", camp.getCoupleNames());
        m.put("event_date", camp.getEventDate());
        m.put("venue_name", camp.getVenueName());
        m.put("invite_code", i.getInviteCode());
        m.put("guest_name", i.getGuestName());
        m.put("guest_phone", i.getGuestPhone());
        m.put("card_type", i.getCardType());
        m.put("seat_count", i.getSeatCount());
        m.put("table_label", i.getTableLabel() == null ? "" : i.getTableLabel());
        m.put("dress_code", i.getDressCode() == null ? "" : i.getDressCode());
        m.put("rsvp_status", i.getRsvpStatus());
        m.put("invite_sent", i.isInviteSent());
        m.put("sent_at", i.getSentAt() == null ? null : i.getSentAt().toString());
        m.put("checked_in", i.isCheckedIn());
        m.put("checked_in_at", i.getCheckedInAt() == null ? null : i.getCheckedInAt().toString());
        m.put("created_at", i.getCreatedAt().toString());
        return m;
    }

    private Map<String, Object> serializeSmsLog(SmsLog l) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", l.getId());
        m.put("campaign_id", l.getCampaignId());
        m.put("sms_type", l.getSmsType());
        m.put("recipient_name", l.getRecipientName());
        m.put("recipient_phone", l.getRecipientPhone());
        m.put("message_body", l.getMessageBody());
        m.put("delivery_status", l.getDeliveryStatus());
        m.put("provider_name", l.getProviderName());
        m.put("provider_ref", l.getProviderRef());
        m.put("sent_at", l.getSentAt().toString());
        return m;
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }
}
