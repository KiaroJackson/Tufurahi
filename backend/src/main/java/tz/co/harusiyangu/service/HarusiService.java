package tz.co.harusiyangu.service;

import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tz.co.harusiyangu.entity.*;
import tz.co.harusiyangu.exception.ApiException;
import tz.co.harusiyangu.repository.*;

@Service
public class HarusiService {

    public static final Map<String, String> CATEGORY_LABELS = new LinkedHashMap<>();
    static {
        CATEGORY_LABELS.put("SOCIAL_HALL", "Social Halls (Venues)");
        CATEGORY_LABELS.put("MC", "MC & Entertainment");
        CATEGORY_LABELS.put("CATERING", "Catering Vendors");
        CATEGORY_LABELS.put("TRANSPORT", "Transport Hire");
        CATEGORY_LABELS.put("DECOR", "Decor & Florals");
        CATEGORY_LABELS.put("PHOTOGRAPHY", "Photography & Video");
        CATEGORY_LABELS.put("CAKES", "Wedding Cakes");
        CATEGORY_LABELS.put("MAIDS", "Bridal & Maids");
        CATEGORY_LABELS.put("E_INVITATIONS", "E-Invitations & Cards");
    }

    private static final Set<String> BOOKING_STATUSES = Set.of("PENDING", "CONFIRMED", "DECLINED", "CANCELLED");

    private final VendorListingRepository vendorRepo;
    private final BookingRequestRepository bookingRepo;
    private final MichangoCampaignRepository campaignRepo;
    private final MichangoContributionRepository contribRepo;
    private final VendorReviewRepository reviewRepo;
    private final SmsLogRepository smsLogRepo;
    private final SmsGatewayService smsGateway;

    public HarusiService(
            VendorListingRepository vendorRepo,
            BookingRequestRepository bookingRepo,
            MichangoCampaignRepository campaignRepo,
            MichangoContributionRepository contribRepo,
            VendorReviewRepository reviewRepo,
            SmsLogRepository smsLogRepo,
            SmsGatewayService smsGateway
    ) {
        this.vendorRepo = vendorRepo;
        this.bookingRepo = bookingRepo;
        this.campaignRepo = campaignRepo;
        this.contribRepo = contribRepo;
        this.reviewRepo = reviewRepo;
        this.smsLogRepo = smsLogRepo;
        this.smsGateway = smsGateway;
    }

    // -----------------------------------------------------------------------
    // Vendors (7 Categories)
    // -----------------------------------------------------------------------

    public List<Map<String, Object>> listVendors(String category, String city, String area, String query, Long maxPrice) {
        String cat = str(category).toUpperCase(Locale.ROOT);
        String cty = str(city).toLowerCase(Locale.ROOT);
        String ar = str(area).toLowerCase(Locale.ROOT);
        String q = str(query).toLowerCase(Locale.ROOT);

        // Public marketplace shows ONLY verified/approved vendors and hides direct phone until booking is CONFIRMED
        return vendorRepo.findByVerifiedTrueOrderByRatingDescIdDesc().stream()
                .filter(v -> cat.isEmpty() || "ALL".equals(cat) || v.getCategory().equalsIgnoreCase(cat))
                .filter(v -> cty.isEmpty() || "all".equals(cty) || v.getCity().toLowerCase(Locale.ROOT).equals(cty))
                .filter(v -> ar.isEmpty() || "all".equals(ar) || (v.getArea() != null && v.getArea().toLowerCase(Locale.ROOT).equals(ar)))
                .filter(v -> maxPrice == null || maxPrice <= 0 || v.getPriceTsh() <= maxPrice)
                .filter(v -> q.isEmpty()
                        || v.getName().toLowerCase(Locale.ROOT).contains(q)
                        || v.getCity().toLowerCase(Locale.ROOT).contains(q)
                        || v.getArea().toLowerCase(Locale.ROOT).contains(q)
                        || v.getDescription().toLowerCase(Locale.ROOT).contains(q)
                        || v.getHighlights().toLowerCase(Locale.ROOT).contains(q))
                .map(v -> serializeVendor(v, false))
                .toList();
    }

    public List<Map<String, Object>> listManagedVendors(UserAccount actor) {
        List<VendorListing> list = "admin".equals(actor.getRole())
                ? vendorRepo.findAllByOrderByVerifiedDescRatingDescIdDesc()
                : vendorRepo.findByOwnerUserIdOrderByIdDesc(actor.getId());
        return list.stream().map(v -> serializeVendor(v, true)).toList();
    }

    public Map<String, Object> getVendor(Long id) {
        VendorListing v = vendorRepo.findById(id)
                .orElseThrow(() -> new ApiException("Vendor #" + id + " not found.", HttpStatus.NOT_FOUND));
        return serializeVendor(v, false);
    }

    @Transactional
    public Map<String, Object> createVendor(Map<String, Object> payload, UserAccount actor) {
        String cat = str(payload.get("category")).toUpperCase(Locale.ROOT);
        if (!CATEGORY_LABELS.containsKey(cat)) {
            throw new ApiException("Category must be one of: " + String.join(", ", CATEGORY_LABELS.keySet()));
        }
        String name = str(payload.get("name"));
        String city = str(payload.get("city"));
        if (city.isEmpty()) city = "Dar es Salaam";
        String phone = str(payload.get("phone"));
        if (name.isEmpty()) throw new ApiException("Vendor name is required.");
        if (phone.isEmpty()) throw new ApiException("Phone number is required.");

        long priceTsh = parseLong(payload.get("price_tsh"), "Price (Tsh)", 0);
        String unit = str(payload.get("price_unit"));
        if (unit.isEmpty()) unit = "per event";
        Integer capacity = payload.get("capacity") != null && !str(payload.get("capacity")).isEmpty()
                ? (int) parseLong(payload.get("capacity"), "Capacity", 1)
                : null;

        VendorListing v = new VendorListing();
        v.setOwnerUserId(actor.getId());
        v.setCategory(cat);
        v.setName(name);
        v.setCity(city);
        v.setArea(str(payload.get("area")));
        v.setPriceTsh(priceTsh);
        v.setPriceUnit(unit);
        v.setCapacity(capacity);
        v.setPhone(phone);
        v.setDescription(str(payload.get("description")));
        v.setHighlights(str(payload.get("highlights")));
        v.setRating(4.8);
        v.setVerified("admin".equals(actor.getRole()));
        v.setCreatedAt(Instant.now());

        return serializeVendor(vendorRepo.save(v), true);
    }

    @Transactional
    public Map<String, Object> toggleVerifyVendor(Long id, boolean verified) {
        VendorListing v = vendorRepo.findById(id)
                .orElseThrow(() -> new ApiException("Vendor #" + id + " not found.", HttpStatus.NOT_FOUND));
        v.setVerified(verified);
        return serializeVendor(vendorRepo.save(v), true);
    }

    @Transactional
    public void deleteVendor(Long id, UserAccount actor) {
        VendorListing v = vendorRepo.findById(id)
                .orElseThrow(() -> new ApiException("Vendor #" + id + " not found.", HttpStatus.NOT_FOUND));
        if (!"admin".equals(actor.getRole()) && !Objects.equals(v.getOwnerUserId(), actor.getId())) {
            throw new ApiException("You can only delete your own vendor listings.", HttpStatus.FORBIDDEN);
        }
        vendorRepo.delete(v);
    }

    // -----------------------------------------------------------------------
    // Bookings & Quote Requests
    // -----------------------------------------------------------------------

    @Transactional
    public Map<String, Object> createBooking(Map<String, Object> payload, UserAccount actor) {
        long vendorId = parseLong(payload.get("vendor_id"), "vendor_id", 1);
        VendorListing vendor = vendorRepo.findById(vendorId)
                .orElseThrow(() -> new ApiException("Vendor #" + vendorId + " not found.", HttpStatus.NOT_FOUND));

        String customerName = str(payload.get("customer_name"));
        if (customerName.isEmpty() && actor != null) customerName = actor.getFullName();
        String customerPhone = str(payload.get("customer_phone"));
        if (customerPhone.isEmpty() && actor != null) customerPhone = actor.getPhone();
        String eventDate = str(payload.get("event_date"));

        if (customerName.isEmpty()) throw new ApiException("Your name is required.");
        if (customerPhone.isEmpty()) throw new ApiException("Phone number is required.");
        if (eventDate.isEmpty()) throw new ApiException("Event date is required.");

        String eventType = str(payload.get("event_type"));
        if (eventType.isEmpty()) eventType = "Wedding";

        Integer guests = payload.get("guest_count") != null && !str(payload.get("guest_count")).isEmpty()
                ? (int) parseLong(payload.get("guest_count"), "Guest count", 1)
                : null;
        Long budget = payload.get("budget_tsh") != null && !str(payload.get("budget_tsh")).isEmpty()
                ? parseLong(payload.get("budget_tsh"), "Budget (Tsh)", 0)
                : vendor.getPriceTsh();

        BookingRequest b = new BookingRequest();
        b.setVendor(vendor);
        b.setBookingRef("HYB-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT));
        b.setRequesterUserId(actor.getId());
        b.setCustomerName(customerName);
        b.setCustomerPhone(customerPhone);
        b.setEventDate(eventDate);
        b.setEventType(eventType);
        b.setGuestCount(guests);
        b.setBudgetTsh(budget);
        b.setNotes(str(payload.get("notes")));
        b.setStatus("PENDING");
        b.setCreatedAt(Instant.now());

        return serializeBooking(bookingRepo.save(b), actor);
    }

    public List<Map<String, Object>> listBookings(UserAccount actor) {
        List<BookingRequest> list;
        if ("admin".equals(actor.getRole())) {
            list = bookingRepo.findAllByOrderByIdDesc();
        } else if ("vendor".equals(actor.getRole())) {
            list = bookingRepo.findByVendorOwnerUserIdOrderByIdDesc(actor.getId());
        } else {
            list = bookingRepo.findByRequesterUserIdOrderByIdDesc(actor.getId());
        }
        return list.stream().map(b -> serializeBooking(b, actor)).toList();
    }

    @Transactional
    public Map<String, Object> updateBookingStatus(Long id, Map<String, Object> payload, UserAccount actor) {
        BookingRequest b = bookingRepo.findById(id)
                .orElseThrow(() -> new ApiException("Booking #" + id + " not found.", HttpStatus.NOT_FOUND));
        String next = str(payload.get("status")).toUpperCase(Locale.ROOT);
        if (!BOOKING_STATUSES.contains(next)) {
            throw new ApiException("Status must be PENDING, CONFIRMED, DECLINED, or CANCELLED.");
        }
        boolean isOwnerVendor = Objects.equals(b.getVendor().getOwnerUserId(), actor.getId());
        boolean isRequester = Objects.equals(b.getRequesterUserId(), actor.getId());
        if (!"admin".equals(actor.getRole())) {
            if ("CANCELLED".equals(next) && !isRequester) {
                throw new ApiException("Only the requester or admin can cancel this booking.", HttpStatus.FORBIDDEN);
            }
            if (("CONFIRMED".equals(next) || "DECLINED".equals(next)) && !isOwnerVendor) {
                throw new ApiException("Only the vendor or admin can confirm or decline bookings.", HttpStatus.FORBIDDEN);
            }
        }

        if (payload.get("quoted_price_tsh") != null && !str(payload.get("quoted_price_tsh")).isEmpty()) {
            b.setQuotedPriceTsh(parseLong(payload.get("quoted_price_tsh"), "Quoted price (Tsh)", 0));
        } else if ("CONFIRMED".equals(next) && b.getQuotedPriceTsh() == null) {
            b.setQuotedPriceTsh(b.getBudgetTsh() != null ? b.getBudgetTsh() : b.getVendor().getPriceTsh());
        }
        if (payload.get("deposit_tsh") != null && !str(payload.get("deposit_tsh")).isEmpty()) {
            b.setDepositTsh(parseLong(payload.get("deposit_tsh"), "Deposit (Tsh)", 0));
        }
        if (payload.containsKey("vendor_reply")) {
            b.setVendorReply(str(payload.get("vendor_reply")));
        }

        b.setStatus(next);
        BookingRequest saved = bookingRepo.save(b);

        // Send SMS alert to customer when vendor CONFIRMS and unlocks direct contact
        if ("CONFIRMED".equals(next)) {
            long quote = saved.getQuotedPriceTsh() != null ? saved.getQuotedPriceTsh() : saved.getVendor().getPriceTsh();
            String msg = "HARUSI YANGU [" + saved.getBookingRef() + "]: " + saved.getVendor().getName()
                    + " has CONFIRMED your request for " + saved.getEventDate()
                    + ". Quote: Tsh " + String.format(Locale.US, "%,d", quote)
                    + (saved.getDepositTsh() != null && saved.getDepositTsh() > 0
                            ? " (Deposit: Tsh " + String.format(Locale.US, "%,d", saved.getDepositTsh()) + ")"
                            : "")
                    + ". Direct contact unlocked: " + saved.getVendor().getPhone();
            SmsGatewayService.SmsResult sms = smsGateway.sendSms(saved.getCustomerPhone(), msg);
            SmsLog log = new SmsLog();
            log.setCampaignId(0L);
            log.setSmsType("BOOKING_CONFIRMED");
            log.setRecipientName(saved.getCustomerName());
            log.setRecipientPhone(saved.getCustomerPhone());
            log.setMessageBody(msg);
            log.setDeliveryStatus(sms.status());
            log.setProviderName(sms.provider());
            log.setProviderRef(sms.reference());
            log.setSentAt(Instant.now());
            smsLogRepo.save(log);
        }

        return serializeBooking(saved, actor);
    }

    // -----------------------------------------------------------------------
    // Verified Customer Reviews (Only After CONFIRMED Booking)
    // -----------------------------------------------------------------------

    public List<Map<String, Object>> listVendorReviews(Long vendorId) {
        return reviewRepo.findByVendorIdOrderByIdDesc(vendorId).stream()
                .map(this::serializeReview)
                .toList();
    }

    @Transactional
    public Map<String, Object> submitReview(Long bookingId, Map<String, Object> payload, UserAccount actor) {
        BookingRequest b = bookingRepo.findById(bookingId)
                .orElseThrow(() -> new ApiException("Booking #" + bookingId + " not found.", HttpStatus.NOT_FOUND));
        if (!"admin".equals(actor.getRole()) && !Objects.equals(b.getRequesterUserId(), actor.getId())) {
            throw new ApiException("You can only review your own bookings.", HttpStatus.FORBIDDEN);
        }
        if (!"CONFIRMED".equals(b.getStatus())) {
            throw new ApiException("Reviews can only be submitted after a booking is CONFIRMED.");
        }
        if (reviewRepo.existsByBookingId(bookingId)) {
            throw new ApiException("You have already reviewed this booking.", HttpStatus.CONFLICT);
        }

        int rating = (int) parseLong(payload.get("rating"), "Rating", 1);
        if (rating > 5) throw new ApiException("Rating must be between 1 and 5.");

        VendorReview review = new VendorReview();
        review.setVendorId(b.getVendor().getId());
        review.setBookingId(bookingId);
        review.setReviewerName(actor.getFullName());
        review.setRating(rating);
        review.setComment(str(payload.get("comment")));
        review.setCreatedAt(Instant.now());
        VendorReview saved = reviewRepo.save(review);

        // Recalculate vendor average rating
        List<VendorReview> all = reviewRepo.findByVendorIdOrderByIdDesc(b.getVendor().getId());
        double avg = all.stream().mapToInt(VendorReview::getRating).average().orElse(4.8);
        VendorListing vendor = b.getVendor();
        vendor.setRating(Math.round(avg * 10.0) / 10.0);
        vendorRepo.save(vendor);

        return serializeReview(saved);
    }

    // -----------------------------------------------------------------------
    // Michango Campaigns & Contributions
    // -----------------------------------------------------------------------

    public List<Map<String, Object>> listCampaigns() {
        return campaignRepo.findAllByOrderByIdDesc().stream()
                .map(this::serializeCampaign)
                .toList();
    }

    public Map<String, Object> getCampaign(Long id) {
        MichangoCampaign c = campaignRepo.findById(id)
                .orElseThrow(() -> new ApiException("Michango campaign #" + id + " not found.", HttpStatus.NOT_FOUND));
        return serializeCampaign(c);
    }

    @Transactional
    public Map<String, Object> createCampaign(Map<String, Object> payload, UserAccount actor) {
        String title = str(payload.get("title"));
        String coupleNames = str(payload.get("couple_names"));
        String eventDate = str(payload.get("event_date"));
        if (title.isEmpty()) throw new ApiException("Campaign title is required.");
        if (coupleNames.isEmpty()) coupleNames = title;
        if (eventDate.isEmpty()) throw new ApiException("Event date is required.");

        long target = parseLong(payload.get("target_amount_tsh"), "Target amount (Tsh)", 1000);
        String slugBase = title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        if (slugBase.isEmpty()) slugBase = "harusi";
        String slug = slugBase;
        int n = 2;
        while (campaignRepo.existsBySlugIgnoreCase(slug)) {
            slug = slugBase + "-" + n++;
        }

        MichangoCampaign camp = new MichangoCampaign();
        camp.setOwnerUserId(actor.getId());
        camp.setSlug(slug);
        camp.setTitle(title);
        camp.setCoupleNames(coupleNames);
        camp.setEventDate(eventDate);
        camp.setVenueName(str(payload.get("venue_name")));
        camp.setTargetAmountTsh(target);
        camp.setMpesaNumber(str(payload.get("mpesa_number")));
        camp.setMixxNumber(str(payload.get("mixx_number")));
        camp.setAirtelNumber(str(payload.get("airtel_number")));
        camp.setBankDetails(str(payload.get("bank_details")));
        camp.setKamatiChair(str(payload.get("kamati_chair")));
        camp.setKamatiTreasurer(str(payload.get("kamati_treasurer")));
        camp.setStory(str(payload.get("story")));
        camp.setCreatedAt(Instant.now());

        return serializeCampaign(campaignRepo.save(camp));
    }

    @Transactional
    public Map<String, Object> addContribution(Long campaignId, Map<String, Object> payload) {
        MichangoCampaign camp = campaignRepo.findById(campaignId)
                .orElseThrow(() -> new ApiException("Michango campaign #" + campaignId + " not found.", HttpStatus.NOT_FOUND));

        String name = str(payload.get("contributor_name"));
        if (name.isEmpty()) throw new ApiException("Contributor name is required.");

        long pledged = parseLong(payload.get("pledged_tsh"), "Pledged amount (Tsh)", 1);
        long paid = payload.get("paid_tsh") != null && !str(payload.get("paid_tsh")).isEmpty()
                ? parseLong(payload.get("paid_tsh"), "Paid amount (Tsh)", 0)
                : 0L;
        if (paid > pledged) {
            pledged = paid;
        }
        String channel = str(payload.get("payment_channel"));
        if (channel.isEmpty()) channel = paid > 0 ? "M-Pesa" : "Pledge Only";

        String status = paid <= 0 ? "PLEDGED" : (paid >= pledged ? "PAID" : "PARTIAL");

        MichangoContribution c = new MichangoContribution();
        c.setCampaign(camp);
        c.setContributorName(name);
        c.setContributorPhone(str(payload.get("contributor_phone")));
        c.setPledgedTsh(pledged);
        c.setPaidTsh(paid);
        c.setPaymentChannel(channel);
        c.setReferenceCode(str(payload.get("reference_code")));
        c.setWishMessage(str(payload.get("wish_message")));
        c.setStatus(status);
        c.setCreatedAt(Instant.now());

        MichangoContribution saved = contribRepo.save(c);
        camp.getContributions().add(0, saved);
        return serializeCampaign(camp);
    }

    @Transactional
    public Map<String, Object> recordPayment(Long contributionId, Map<String, Object> payload) {
        MichangoContribution c = contribRepo.findById(contributionId)
                .orElseThrow(() -> new ApiException("Contribution #" + contributionId + " not found.", HttpStatus.NOT_FOUND));

        long addAmount = parseLong(payload.get("amount_tsh"), "Payment amount (Tsh)", 1);
        long newPaid = c.getPaidTsh() + addAmount;
        c.setPaidTsh(newPaid);
        if (newPaid > c.getPledgedTsh()) {
            c.setPledgedTsh(newPaid);
        }
        String channel = str(payload.get("payment_channel"));
        if (!channel.isEmpty()) c.setPaymentChannel(channel);
        String ref = str(payload.get("reference_code"));
        if (!ref.isEmpty()) c.setReferenceCode(ref);
        c.setStatus(newPaid >= c.getPledgedTsh() ? "PAID" : "PARTIAL");

        contribRepo.save(c);
        return getCampaign(c.getCampaign().getId());
    }

    public String exportMichangoCsv(Long campaignId) {
        MichangoCampaign camp = campaignRepo.findById(campaignId)
                .orElseThrow(() -> new ApiException("Michango campaign #" + campaignId + " not found.", HttpStatus.NOT_FOUND));
        StringBuilder sb = new StringBuilder();
        sb.append("Contributor,Phone,Pledged (Tsh),Paid (Tsh),Balance (Tsh),Channel,Reference,Status,Wish Message\n");
        for (MichangoContribution c : camp.getContributions()) {
            long balance = Math.max(0L, c.getPledgedTsh() - c.getPaidTsh());
            sb.append(csv(c.getContributorName())).append(',')
                    .append(csv(c.getContributorPhone())).append(',')
                    .append(c.getPledgedTsh()).append(',')
                    .append(c.getPaidTsh()).append(',')
                    .append(balance).append(',')
                    .append(csv(c.getPaymentChannel())).append(',')
                    .append(csv(c.getReferenceCode())).append(',')
                    .append(csv(c.getStatus())).append(',')
                    .append(csv(c.getWishMessage())).append('\n');
        }
        return sb.toString();
    }

    public static final List<String> DAR_ES_SALAAM_PLACES = List.of(
            "Ada Estate", "Bahari Beach", "Boko", "Buguruni", "Bunju", "Buza",
            "Chamazi", "Chang'ombe", "Chanika", "Dege", "Ferry", "Gezaulole",
            "Goba", "Gongo la Mboto", "Ilala", "Kariakoo", "Kawe", "Keko",
            "Kibada", "Kibamba", "Kigamboni", "Kigogo", "Kijichi", "Kijitonyama",
            "Kimara", "Kinondoni", "Kinyerezi", "Kipawa", "Kisutu", "Kitunda",
            "Kivukoni", "Kunduchi", "Kurasini", "Kwembe", "Mabibo", "Madale",
            "Magomeni", "Makongo Juu", "Makuburi", "Makumbusho", "Manzese",
            "Masaki", "Mbagala", "Mbagala Rangi Tatu", "Mbezi Beach", "Mbezi Luis",
            "Mbezi Mwisho", "Mburahati", "Mbweni", "Mikocheni", "Mji Mwema",
            "Msasani", "Mtoni", "Mwananyamala", "Mwenge", "Oysterbay", "Posta",
            "Pugu", "Regent Estate", "Riverside", "Salasala", "Segerea",
            "Shekilango", "Sinza", "Tabata", "Tandale", "Tandika", "Tegeta",
            "Temeke", "Tungi", "Ubungo", "Ukonga", "Ununio", "Upanga",
            "Victoria", "Vijibweni", "Vingunguti", "Wazo Hill", "Yombo Vituka"
    );

    public Map<String, Object> getOverview() {
        List<VendorListing> vendors = vendorRepo.findByVerifiedTrueOrderByRatingDescIdDesc();
        Map<String, Long> counts = new LinkedHashMap<>();
        CATEGORY_LABELS.keySet().forEach(k -> counts.put(k, 0L));
        Set<String> cities = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        Set<String> areas = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        areas.addAll(DAR_ES_SALAAM_PLACES);
        for (VendorListing v : vendors) {
            counts.merge(v.getCategory(), 1L, Long::sum);
            cities.add(v.getCity());
            if (v.getArea() != null && !v.getArea().isBlank()) {
                areas.add(v.getArea().trim());
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total_vendors", vendors.size());
        out.put("pending_vendors", vendorRepo.countByVerifiedFalse());
        out.put("total_campaigns", campaignRepo.count());
        out.put("total_bookings", bookingRepo.count());
        out.put("category_counts", counts);
        out.put("categories", CATEGORY_LABELS);
        out.put("cities", new ArrayList<>(cities));
        out.put("areas", new ArrayList<>(areas));
        return out;
    }

    // -----------------------------------------------------------------------
    // Serializers & Helpers
    // -----------------------------------------------------------------------

    private Map<String, Object> serializeVendor(VendorListing v, boolean includeDirectContact) {
        List<String> tags = Arrays.stream((v.getHighlights() == null ? "" : v.getHighlights()).split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        int reviewCount = reviewRepo.findByVendorIdOrderByIdDesc(v.getId()).size();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", v.getId());
        m.put("owner_user_id", v.getOwnerUserId());
        m.put("category", v.getCategory());
        m.put("category_label", CATEGORY_LABELS.getOrDefault(v.getCategory(), v.getCategory()));
        m.put("name", v.getName());
        m.put("city", v.getCity());
        m.put("area", v.getArea() == null ? "" : v.getArea());
        m.put("price_tsh", v.getPriceTsh());
        m.put("price_unit", v.getPriceUnit());
        m.put("capacity", v.getCapacity());
        m.put("contact_locked", !includeDirectContact);
        if (includeDirectContact) {
            m.put("phone", v.getPhone());
        }
        m.put("description", v.getDescription() == null ? "" : v.getDescription());
        m.put("highlights", tags);
        m.put("rating", v.getRating());
        m.put("review_count", reviewCount);
        m.put("verified", v.isVerified());
        m.put("created_at", v.getCreatedAt().toString());
        return m;
    }

    private Map<String, Object> serializeBooking(BookingRequest b, UserAccount viewer) {
        boolean confirmed = "CONFIRMED".equals(b.getStatus());
        boolean isAdminOrVendor = viewer != null && ("admin".equals(viewer.getRole())
                || Objects.equals(b.getVendor().getOwnerUserId(), viewer.getId()));
        boolean unlockVendorContact = confirmed || isAdminOrVendor;

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("booking_ref", b.getBookingRef() == null || b.getBookingRef().isEmpty() ? ("HYB-" + b.getId()) : b.getBookingRef());
        m.put("vendor_id", b.getVendor().getId());
        m.put("vendor_name", b.getVendor().getName());
        m.put("vendor_category", CATEGORY_LABELS.getOrDefault(b.getVendor().getCategory(), b.getVendor().getCategory()));
        m.put("vendor_city", b.getVendor().getCity());
        m.put("vendor_area", b.getVendor().getArea());
        m.put("contact_unlocked", unlockVendorContact);
        if (unlockVendorContact) {
            m.put("vendor_phone", b.getVendor().getPhone());
        }
        m.put("customer_name", b.getCustomerName());
        m.put("customer_phone", confirmed || isAdminOrVendor || (viewer != null && Objects.equals(b.getRequesterUserId(), viewer.getId()))
                ? b.getCustomerPhone() : "Hidden until confirmed");
        m.put("event_date", b.getEventDate());
        m.put("event_type", b.getEventType());
        m.put("guest_count", b.getGuestCount());
        m.put("budget_tsh", b.getBudgetTsh());
        m.put("quoted_price_tsh", b.getQuotedPriceTsh());
        m.put("deposit_tsh", b.getDepositTsh());
        m.put("vendor_reply", b.getVendorReply() == null ? "" : b.getVendorReply());
        m.put("notes", b.getNotes() == null ? "" : b.getNotes());
        m.put("status", b.getStatus());
        m.put("reviewed", reviewRepo.existsByBookingId(b.getId()));
        m.put("created_at", b.getCreatedAt().toString());
        return m;
    }

    private Map<String, Object> serializeReview(VendorReview r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("vendor_id", r.getVendorId());
        m.put("booking_id", r.getBookingId());
        m.put("reviewer_name", r.getReviewerName());
        m.put("rating", r.getRating());
        m.put("comment", r.getComment() == null ? "" : r.getComment());
        m.put("created_at", r.getCreatedAt().toString());
        return m;
    }

    private Map<String, Object> serializeCampaign(MichangoCampaign c) {
        long totalPledged = 0;
        long totalPaid = 0;
        List<Map<String, Object>> rows = new ArrayList<>();
        for (MichangoContribution ct : c.getContributions()) {
            totalPledged += ct.getPledgedTsh();
            totalPaid += ct.getPaidTsh();
            Map<String, Object> cm = new LinkedHashMap<>();
            cm.put("id", ct.getId());
            cm.put("contributor_name", ct.getContributorName());
            cm.put("contributor_phone", ct.getContributorPhone());
            cm.put("pledged_tsh", ct.getPledgedTsh());
            cm.put("paid_tsh", ct.getPaidTsh());
            cm.put("balance_tsh", Math.max(0L, ct.getPledgedTsh() - ct.getPaidTsh()));
            cm.put("payment_channel", ct.getPaymentChannel());
            cm.put("reference_code", ct.getReferenceCode());
            cm.put("wish_message", ct.getWishMessage());
            cm.put("status", ct.getStatus());
            cm.put("created_at", ct.getCreatedAt().toString());
            rows.add(cm);
        }
        double pct = c.getTargetAmountTsh() > 0
                ? Math.min(100.0, Math.round((totalPaid * 1000.0) / c.getTargetAmountTsh()) / 10.0)
                : 0.0;

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("slug", c.getSlug());
        m.put("title", c.getTitle());
        m.put("couple_names", c.getCoupleNames());
        m.put("event_date", c.getEventDate());
        m.put("venue_name", c.getVenueName());
        m.put("target_amount_tsh", c.getTargetAmountTsh());
        m.put("total_pledged_tsh", totalPledged);
        m.put("total_paid_tsh", totalPaid);
        m.put("outstanding_pledges_tsh", Math.max(0L, totalPledged - totalPaid));
        m.put("progress_pct", pct);
        m.put("contributor_count", rows.size());
        m.put("mpesa_number", c.getMpesaNumber());
        m.put("mixx_number", c.getMixxNumber());
        m.put("airtel_number", c.getAirtelNumber());
        m.put("bank_details", c.getBankDetails());
        m.put("kamati_chair", c.getKamatiChair());
        m.put("kamati_treasurer", c.getKamatiTreasurer());
        m.put("story", c.getStory());
        m.put("contributions", rows);
        m.put("created_at", c.getCreatedAt().toString());
        return m;
    }

    private long parseLong(Object v, String field, long min) {
        if (v == null || str(v).isEmpty()) throw new ApiException(field + " is required.");
        try {
            long parsed = Long.parseLong(str(v).replace(",", "").split("\\.")[0]);
            if (parsed < min) throw new ApiException(field + " must be at least " + min + ".");
            return parsed;
        } catch (NumberFormatException ex) {
            throw new ApiException(field + " must be a valid number.");
        }
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }

    private String csv(Object v) {
        String s = v == null ? "" : String.valueOf(v);
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
