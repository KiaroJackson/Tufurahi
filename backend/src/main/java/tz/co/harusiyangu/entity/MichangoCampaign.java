package tz.co.harusiyangu.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "HY_MICHANGO_CAMPAIGNS")
public class MichangoCampaign {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "hy_campaigns_seq")
    @SequenceGenerator(name = "hy_campaigns_seq", sequenceName = "HY_CAMPAIGNS_SEQ", allocationSize = 1)
    private Long id;

    @Column(name = "owner_user_id")
    private Long ownerUserId;

    @Column(name = "slug", nullable = false, unique = true, length = 120)
    private String slug;

    @Column(name = "campaign_title", nullable = false, length = 200)
    private String title;

    @Column(name = "couple_names", nullable = false, length = 150)
    private String coupleNames;

    @Column(name = "event_date", nullable = false, length = 20)
    private String eventDate;

    @Column(name = "venue_name", length = 200)
    private String venueName = "";

    @Column(name = "target_amount_tsh", nullable = false)
    private long targetAmountTsh;

    @Column(name = "mpesa_number", length = 40)
    private String mpesaNumber = "";

    @Column(name = "mixx_number", length = 40)
    private String mixxNumber = "";

    @Column(name = "airtel_number", length = 40)
    private String airtelNumber = "";

    @Column(name = "bank_details", length = 250)
    private String bankDetails = "";

    @Column(name = "kamati_chair", length = 120)
    private String kamatiChair = "";

    @Column(name = "kamati_treasurer", length = 120)
    private String kamatiTreasurer = "";

    @Column(name = "story", length = 1200)
    private String story = "";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "campaign", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id DESC")
    private List<MichangoContribution> contributions = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(Long ownerUserId) { this.ownerUserId = ownerUserId; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCoupleNames() { return coupleNames; }
    public void setCoupleNames(String coupleNames) { this.coupleNames = coupleNames; }
    public String getEventDate() { return eventDate; }
    public void setEventDate(String eventDate) { this.eventDate = eventDate; }
    public String getVenueName() { return venueName; }
    public void setVenueName(String venueName) { this.venueName = venueName; }
    public long getTargetAmountTsh() { return targetAmountTsh; }
    public void setTargetAmountTsh(long targetAmountTsh) { this.targetAmountTsh = targetAmountTsh; }
    public String getMpesaNumber() { return mpesaNumber; }
    public void setMpesaNumber(String mpesaNumber) { this.mpesaNumber = mpesaNumber; }
    public String getMixxNumber() { return mixxNumber; }
    public void setMixxNumber(String mixxNumber) { this.mixxNumber = mixxNumber; }
    public String getAirtelNumber() { return airtelNumber; }
    public void setAirtelNumber(String airtelNumber) { this.airtelNumber = airtelNumber; }
    public String getBankDetails() { return bankDetails; }
    public void setBankDetails(String bankDetails) { this.bankDetails = bankDetails; }
    public String getKamatiChair() { return kamatiChair; }
    public void setKamatiChair(String kamatiChair) { this.kamatiChair = kamatiChair; }
    public String getKamatiTreasurer() { return kamatiTreasurer; }
    public void setKamatiTreasurer(String kamatiTreasurer) { this.kamatiTreasurer = kamatiTreasurer; }
    public String getStory() { return story; }
    public void setStory(String story) { this.story = story; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public List<MichangoContribution> getContributions() { return contributions; }
    public void setContributions(List<MichangoContribution> contributions) { this.contributions = contributions; }
}
