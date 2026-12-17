package tz.co.harusiyangu.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "HY_MICHANGO_CONTRIBUTIONS")
public class MichangoContribution {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "hy_contrib_seq")
    @SequenceGenerator(name = "hy_contrib_seq", sequenceName = "HY_CONTRIB_SEQ", allocationSize = 1)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campaign_id", nullable = false)
    private MichangoCampaign campaign;

    @Column(name = "contributor_name", nullable = false, length = 150)
    private String contributorName;

    @Column(name = "contributor_phone", length = 40)
    private String contributorPhone = "";

    @Column(name = "pledged_tsh", nullable = false)
    private long pledgedTsh;

    @Column(name = "paid_tsh", nullable = false)
    private long paidTsh;

    @Column(name = "payment_channel", nullable = false, length = 40)
    private String paymentChannel = "M-Pesa";

    @Column(name = "reference_code", length = 80)
    private String referenceCode = "";

    @Column(name = "wish_message", length = 500)
    private String wishMessage = "";

    @Column(name = "contrib_status", nullable = false, length = 20)
    private String status = "PLEDGED"; // PLEDGED, PARTIAL, PAID

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public MichangoCampaign getCampaign() { return campaign; }
    public void setCampaign(MichangoCampaign campaign) { this.campaign = campaign; }
    public String getContributorName() { return contributorName; }
    public void setContributorName(String contributorName) { this.contributorName = contributorName; }
    public String getContributorPhone() { return contributorPhone; }
    public void setContributorPhone(String contributorPhone) { this.contributorPhone = contributorPhone; }
    public long getPledgedTsh() { return pledgedTsh; }
    public void setPledgedTsh(long pledgedTsh) { this.pledgedTsh = pledgedTsh; }
    public long getPaidTsh() { return paidTsh; }
    public void setPaidTsh(long paidTsh) { this.paidTsh = paidTsh; }
    public String getPaymentChannel() { return paymentChannel; }
    public void setPaymentChannel(String paymentChannel) { this.paymentChannel = paymentChannel; }
    public String getReferenceCode() { return referenceCode; }
    public void setReferenceCode(String referenceCode) { this.referenceCode = referenceCode; }
    public String getWishMessage() { return wishMessage; }
    public void setWishMessage(String wishMessage) { this.wishMessage = wishMessage; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
