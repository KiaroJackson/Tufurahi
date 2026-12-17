package tz.co.harusiyangu;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HarusiApiTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private Cookie login(String username, String password) throws Exception {
        MvcResult res = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return res.getResponse().getCookie("hy_session");
    }

    @Test
    void marketplaceBookingsAndMichangoWorkflow() throws Exception {
        // Overview lists all 9 categories and Dar es Salaam places only
        mvc.perform(get("/api/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total_vendors", greaterThanOrEqualTo(22)))
                .andExpect(jsonPath("$.cities", contains("Dar es Salaam")))
                .andExpect(jsonPath("$.areas", hasItems("Mikocheni", "Masaki", "Mbezi Beach", "Kigamboni", "Sinza")))
                .andExpect(jsonPath("$.categories.SOCIAL_HALL").value("Social Halls & Venues"))
                .andExpect(jsonPath("$.categories.CAKES").value("Event Cakes"))
                .andExpect(jsonPath("$.categories.MAIDS").value("Attire, Maids & Glam"))
                .andExpect(jsonPath("$.categories.E_INVITATIONS").value("E-Invitations & Cards"));

        mvc.perform(get("/api/vendors").param("area", "Mikocheni"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vendors", hasSize(greaterThanOrEqualTo(2))));

        mvc.perform(get("/api/vendors").param("category", "MAIDS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vendors", hasSize(greaterThanOrEqualTo(3))));

        mvc.perform(get("/api/vendors").param("category", "E_INVITATIONS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vendors", hasSize(greaterThanOrEqualTo(3))));

        // Filter Social Halls in Dar es Salaam -> verify vendor phone is LOCKED publicly
        MvcResult vendorsRes = mvc.perform(get("/api/vendors").param("category", "SOCIAL_HALL").param("city", "Dar es Salaam"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vendors", hasSize(greaterThanOrEqualTo(2))))
                .andExpect(jsonPath("$.vendors[0].contact_locked").value(true))
                .andExpect(jsonPath("$.vendors[0].phone").doesNotExist())
                .andReturn();
        long hallId = mapper.readTree(vendorsRes.getResponse().getContentAsString()).path("vendors").get(0).path("id").asLong();

        // Unauthenticated booking request rejected (login required)
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("vendor_id", hallId, "event_date", "2026-12-28"))))
                .andExpect(status().isUnauthorized());

        // Couple signs in and requests a booking -> vendor_phone stays locked while PENDING
        Cookie coupleCookie = login("couple", "couple123");
        Cookie vendorCookie = login("vendor", "vendor123");
        Cookie adminCookie = login("admin", "admin123");

        MvcResult bookRes = mvc.perform(post("/api/bookings").cookie(coupleCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "vendor_id", hallId,
                                "event_date", "2026-12-28",
                                "event_type", "Wedding",
                                "guest_count", 450,
                                "notes", "Need stage & VIP bridal suite"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.booking.status").value("PENDING"))
                .andExpect(jsonPath("$.booking.contact_unlocked").value(false))
                .andExpect(jsonPath("$.booking.vendor_phone").doesNotExist())
                .andReturn();
        long bookingId = mapper.readTree(bookRes.getResponse().getContentAsString()).path("booking").path("id").asLong();

        // Vendor confirms booking with custom quote & deposit -> unlocks direct contact + sends SMS
        mvc.perform(put("/api/bookings/" + bookingId + "/status").cookie(vendorCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "status", "CONFIRMED",
                                "quoted_price_tsh", 6000000,
                                "deposit_tsh", 1500000,
                                "vendor_reply", "Available! 25% deposit locks the hall."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.booking.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.booking.contact_unlocked").value(true))
                .andExpect(jsonPath("$.booking.vendor_phone", not(emptyString())))
                .andExpect(jsonPath("$.booking.quoted_price_tsh").value(6000000))
                .andExpect(jsonPath("$.booking.deposit_tsh").value(1500000));

        // Couple submits verified 5-star review on the confirmed booking
        mvc.perform(post("/api/bookings/" + bookingId + "/review").cookie(coupleCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("rating", 5, "comment", "Amazing ballroom and service!"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.review.rating").value(5));

        mvc.perform(get("/api/vendors/" + hallId + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviews", hasSize(1)));

        // Admin moderation: newly created vendor listing is hidden publicly until admin verifies it
        MvcResult newVendRes = mvc.perform(post("/api/vendors").cookie(vendorCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "category", "MC",
                                "name", "MC Pending Moderation Test",
                                "area", "Goba",
                                "price_tsh", 1000000,
                                "phone", "+255 711 222 333"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vendor.verified").value(false))
                .andReturn();
        long newVendId = mapper.readTree(newVendRes.getResponse().getContentAsString()).path("vendor").path("id").asLong();

        mvc.perform(get("/api/vendors").param("q", "MC Pending Moderation Test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vendors", hasSize(0)));

        mvc.perform(put("/api/vendors/" + newVendId + "/verify").cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("verified", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vendor.verified").value(true));

        mvc.perform(get("/api/vendors").param("q", "MC Pending Moderation Test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vendors", hasSize(1)));

        // Couple creates a new Michango campaign and guest submits a pledge, then pays
        MvcResult campRes = mvc.perform(post("/api/campaigns").cookie(coupleCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "title", "Harusi ya Musa & Neema",
                                "couple_names", "Musa & Neema",
                                "event_date", "2027-01-18",
                                "target_amount_tsh", 15000000,
                                "mpesa_number", "0754 999 888"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.campaign.target_amount_tsh").value(15000000))
                .andReturn();
        long campId = mapper.readTree(campRes.getResponse().getContentAsString()).path("campaign").path("id").asLong();

        // Public guest pledges 400,000 Tsh and pays 200,000 Tsh via M-Pesa
        MvcResult contribRes = mvc.perform(post("/api/campaigns/" + campId + "/contributions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "contributor_name", "Asha Omari",
                                "contributor_phone", "+255 712 444 555",
                                "pledged_tsh", 400000,
                                "paid_tsh", 200000,
                                "payment_channel", "M-Pesa",
                                "reference_code", "MP778899",
                                "wish_message", "Hongereni sana!"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.campaign.total_pledged_tsh").value(400000))
                .andExpect(jsonPath("$.campaign.total_paid_tsh").value(200000))
                .andReturn();

        JsonNode contribNode = mapper.readTree(contribRes.getResponse().getContentAsString())
                .path("campaign").path("contributions").get(0);
        long contribId = contribNode.path("id").asLong();

        // Couple records remaining 200,000 Tsh payment -> PAID
        mvc.perform(put("/api/contributions/" + contribId + "/pay").cookie(coupleCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("amount_tsh", 200000, "payment_channel", "M-Pesa"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.campaign.total_paid_tsh").value(400000))
                .andExpect(jsonPath("$.campaign.contributions[0].status").value("PAID"));

        // Export Michango CSV
        mvc.perform(get("/api/campaigns/" + campId + "/export.csv"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Asha Omari")));

        // Add another unpaid pledge & send SMS Michango reminder
        mvc.perform(post("/api/campaigns/" + campId + "/contributions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "contributor_name", "Juma Mdoe",
                                "contributor_phone", "+255 754 123 456",
                                "pledged_tsh", 250000,
                                "paid_tsh", 0
                        ))))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/campaigns/" + campId + "/reminders/sms").cookie(coupleCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sent_count").value(1))
                .andExpect(jsonPath("$.logs[0].recipient_name").value("Juma Mdoe"));

        // Create Electronic Invitation Cards (bulk), broadcast SMS, RSVP & Gate Check-In
        MvcResult invRes = mvc.perform(post("/api/campaigns/" + campId + "/invitations").cookie(coupleCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "bulk_lines", "Halima Bakari, +255 712 555 666, Double, 2, Table 2\nPeter Kimaro, +255 784 777 888, VIP, 2, VIP 1"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.created_count").value(2))
                .andExpect(jsonPath("$.summary.total_cards").value(2))
                .andReturn();

        JsonNode firstInv = mapper.readTree(invRes.getResponse().getContentAsString()).path("invitations").get(0);
        long invId = firstInv.path("id").asLong();
        String inviteCode = firstInv.path("invite_code").asText();

        // Broadcast e-cards via SMS
        mvc.perform(post("/api/campaigns/" + campId + "/invitations/broadcast").cookie(coupleCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("only_unsent", true, "base_url", "http://localhost:5174"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sent_count").value(2))
                .andExpect(jsonPath("$.summary.sent_count").value(2));

        // Public lookup by invite code, RSVP, and gate check-in
        mvc.perform(get("/api/invitations/code/" + inviteCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invitation.invite_code").value(inviteCode));

        mvc.perform(put("/api/invitations/" + invId + "/rsvp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("rsvp_status", "ACCEPTED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invitation.rsvp_status").value("ACCEPTED"));

        mvc.perform(put("/api/invitations/" + invId + "/checkin").cookie(coupleCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("checked_in", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invitation.checked_in").value(true));
    }
}
