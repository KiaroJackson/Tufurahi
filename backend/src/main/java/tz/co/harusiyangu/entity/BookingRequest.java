package tz.co.harusiyangu.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "HY_BOOKINGS")
public class BookingRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "hy_bookings_seq")
    @SequenceGenerator(name = "hy_bookings_seq", sequenceName = "HY_BOOKINGS_SEQ", allocationSize = 1)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "vendor_id", nullable = false)
    private VendorListing vendor;

    @Column(name = "requester_user_id")
    private Long requesterUserId;

    @Column(name = "customer_name", nullable = false, length = 150)
    private String customerName;

    @Column(name = "customer_phone", nullable = false, length = 40)
    private String customerPhone;

    @Column(name = "event_date", nullable = false, length = 20)
    private String eventDate;

    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType = "Wedding";

    @Column(name = "guest_count")
    private Integer guestCount;

    @Column(name = "booking_ref", length = 32)
    private String bookingRef = "";

    @Column(name = "budget_tsh")
    private Long budgetTsh;

    @Column(name = "quoted_price_tsh")
    private Long quotedPriceTsh;

    @Column(name = "deposit_tsh")
    private Long depositTsh;

    @Column(name = "vendor_reply", length = 600)
    private String vendorReply = "";

    @Column(name = "booking_notes", length = 800)
    private String notes = "";

    @Column(name = "booking_status", nullable = false, length = 24)
    private String status = "PENDING"; // PENDING, CONFIRMED, DECLINED, CANCELLED

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getBookingRef() { return bookingRef; }
    public void setBookingRef(String bookingRef) { this.bookingRef = bookingRef; }
    public VendorListing getVendor() { return vendor; }
    public void setVendor(VendorListing vendor) { this.vendor = vendor; }
    public Long getRequesterUserId() { return requesterUserId; }
    public void setRequesterUserId(Long requesterUserId) { this.requesterUserId = requesterUserId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }
    public String getEventDate() { return eventDate; }
    public void setEventDate(String eventDate) { this.eventDate = eventDate; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public Integer getGuestCount() { return guestCount; }
    public void setGuestCount(Integer guestCount) { this.guestCount = guestCount; }
    public Long getBudgetTsh() { return budgetTsh; }
    public void setBudgetTsh(Long budgetTsh) { this.budgetTsh = budgetTsh; }
    public Long getQuotedPriceTsh() { return quotedPriceTsh; }
    public void setQuotedPriceTsh(Long quotedPriceTsh) { this.quotedPriceTsh = quotedPriceTsh; }
    public Long getDepositTsh() { return depositTsh; }
    public void setDepositTsh(Long depositTsh) { this.depositTsh = depositTsh; }
    public String getVendorReply() { return vendorReply; }
    public void setVendorReply(String vendorReply) { this.vendorReply = vendorReply; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
