package tz.co.harusiyangu.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "HY_SMS_LOGS")
public class SmsLog {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "hy_sms_logs_seq")
    @SequenceGenerator(name = "hy_sms_logs_seq", sequenceName = "HY_SMS_LOGS_SEQ", allocationSize = 1)
    private Long id;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    // MICHANGO_REMINDER, INVITATION_CARD
    @Column(name = "sms_type", nullable = false, length = 32)
    private String smsType;

    @Column(name = "recipient_name", nullable = false, length = 150)
    private String recipientName;

    @Column(name = "recipient_phone", nullable = false, length = 40)
    private String recipientPhone;

    @Column(name = "message_body", nullable = false, length = 1000)
    private String messageBody;

    // SIMULATED, SENT, FAILED
    @Column(name = "delivery_status", nullable = false, length = 24)
    private String deliveryStatus;

    @Column(name = "provider_name", nullable = false, length = 40)
    private String providerName;

    @Column(name = "provider_ref", length = 120)
    private String providerRef = "";

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public String getSmsType() { return smsType; }
    public void setSmsType(String smsType) { this.smsType = smsType; }
    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }
    public String getRecipientPhone() { return recipientPhone; }
    public void setRecipientPhone(String recipientPhone) { this.recipientPhone = recipientPhone; }
    public String getMessageBody() { return messageBody; }
    public void setMessageBody(String messageBody) { this.messageBody = messageBody; }
    public String getDeliveryStatus() { return deliveryStatus; }
    public void setDeliveryStatus(String deliveryStatus) { this.deliveryStatus = deliveryStatus; }
    public String getProviderName() { return providerName; }
    public void setProviderName(String providerName) { this.providerName = providerName; }
    public String getProviderRef() { return providerRef; }
    public void setProviderRef(String providerRef) { this.providerRef = providerRef; }
    public Instant getSentAt() { return sentAt; }
    public void setSentAt(Instant sentAt) { this.sentAt = sentAt; }
}
