package tz.co.harusiyangu.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "HY_INVITATIONS")
public class GuestInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "hy_invitations_seq")
    @SequenceGenerator(name = "hy_invitations_seq", sequenceName = "HY_INVITATIONS_SEQ", allocationSize = 1)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "campaign_id", nullable = false)
    private MichangoCampaign campaign;

    @Column(name = "invite_code", nullable = false, unique = true, length = 32)
    private String inviteCode;

    @Column(name = "guest_name", nullable = false, length = 150)
    private String guestName;

    @Column(name = "guest_phone", nullable = false, length = 40)
    private String guestPhone;

    // Single, Double, VIP, Kamati
    @Column(name = "card_type", nullable = false, length = 30)
    private String cardType = "Single";

    @Column(name = "seat_count", nullable = false)
    private int seatCount = 1;

    @Column(name = "table_label", length = 60)
    private String tableLabel = "";

    @Column(name = "dress_code", length = 120)
    private String dressCode = "Formal / Traditional Elegance";

    // PENDING, ACCEPTED, DECLINED
    @Column(name = "rsvp_status", nullable = false, length = 20)
    private String rsvpStatus = "PENDING";

    @Column(name = "invite_sent", nullable = false)
    private boolean inviteSent = false;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "checked_in", nullable = false)
    private boolean checkedIn = false;

    @Column(name = "checked_in_at")
    private Instant checkedInAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public MichangoCampaign getCampaign() { return campaign; }
    public void setCampaign(MichangoCampaign campaign) { this.campaign = campaign; }
    public String getInviteCode() { return inviteCode; }
    public void setInviteCode(String inviteCode) { this.inviteCode = inviteCode; }
    public String getGuestName() { return guestName; }
    public void setGuestName(String guestName) { this.guestName = guestName; }
    public String getGuestPhone() { return guestPhone; }
    public void setGuestPhone(String guestPhone) { this.guestPhone = guestPhone; }
    public String getCardType() { return cardType; }
    public void setCardType(String cardType) { this.cardType = cardType; }
    public int getSeatCount() { return seatCount; }
    public void setSeatCount(int seatCount) { this.seatCount = seatCount; }
    public String getTableLabel() { return tableLabel; }
    public void setTableLabel(String tableLabel) { this.tableLabel = tableLabel; }
    public String getDressCode() { return dressCode; }
    public void setDressCode(String dressCode) { this.dressCode = dressCode; }
    public String getRsvpStatus() { return rsvpStatus; }
    public void setRsvpStatus(String rsvpStatus) { this.rsvpStatus = rsvpStatus; }
    public boolean isInviteSent() { return inviteSent; }
    public void setInviteSent(boolean inviteSent) { this.inviteSent = inviteSent; }
    public Instant getSentAt() { return sentAt; }
    public void setSentAt(Instant sentAt) { this.sentAt = sentAt; }
    public boolean isCheckedIn() { return checkedIn; }
    public void setCheckedIn(boolean checkedIn) { this.checkedIn = checkedIn; }
    public Instant getCheckedInAt() { return checkedInAt; }
    public void setCheckedInAt(Instant checkedInAt) { this.checkedInAt = checkedInAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
