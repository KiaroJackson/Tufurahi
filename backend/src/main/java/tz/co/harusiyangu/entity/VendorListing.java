package tz.co.harusiyangu.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "HY_VENDORS")
public class VendorListing {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "hy_vendors_seq")
    @SequenceGenerator(name = "hy_vendors_seq", sequenceName = "HY_VENDORS_SEQ", allocationSize = 1)
    private Long id;

    @Column(name = "owner_user_id")
    private Long ownerUserId;

    // SOCIAL_HALL, MC, CATERING, TRANSPORT, DECOR, PHOTOGRAPHY, CAKES
    @Column(name = "category", nullable = false, length = 32)
    private String category;

    @Column(name = "vendor_name", nullable = false, length = 200)
    private String name;

    @Column(name = "city", nullable = false, length = 80)
    private String city;

    @Column(name = "area", length = 120)
    private String area = "";

    @Column(name = "price_tsh", nullable = false)
    private long priceTsh;

    @Column(name = "price_unit", nullable = false, length = 60)
    private String priceUnit = "per event";

    @Column(name = "guest_capacity")
    private Integer capacity;

    @Column(name = "phone", nullable = false, length = 40)
    private String phone;

    @Column(name = "description", length = 1200)
    private String description = "";

    @Column(name = "highlights", length = 400)
    private String highlights = "";

    @Column(name = "rating", nullable = false)
    private double rating = 4.8;

    @Column(name = "is_verified", nullable = false)
    private boolean verified = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(Long ownerUserId) { this.ownerUserId = ownerUserId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }
    public long getPriceTsh() { return priceTsh; }
    public void setPriceTsh(long priceTsh) { this.priceTsh = priceTsh; }
    public String getPriceUnit() { return priceUnit; }
    public void setPriceUnit(String priceUnit) { this.priceUnit = priceUnit; }
    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getHighlights() { return highlights; }
    public void setHighlights(String highlights) { this.highlights = highlights; }
    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
