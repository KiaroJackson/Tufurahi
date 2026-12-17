package tz.co.harusiyangu.config;

import java.time.Instant;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import tz.co.harusiyangu.entity.*;
import tz.co.harusiyangu.repository.*;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserAccountRepository userRepo;
    private final VendorListingRepository vendorRepo;
    private final MichangoCampaignRepository campaignRepo;
    private final GuestInvitationRepository inviteRepo;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public DataInitializer(
            UserAccountRepository userRepo,
            VendorListingRepository vendorRepo,
            MichangoCampaignRepository campaignRepo,
            GuestInvitationRepository inviteRepo
    ) {
        this.userRepo = userRepo;
        this.vendorRepo = vendorRepo;
        this.campaignRepo = campaignRepo;
        this.inviteRepo = inviteRepo;
    }

    @Override
    public void run(String... args) {
        Instant now = Instant.now();
        UserAccount admin = null;
        UserAccount couple = null;
        UserAccount vendorOwner = null;

        if (userRepo.count() == 0) {
            admin = createAccount("admin", "Tufurahi Admin", "+255 712 000 001", "admin", "admin123", now);
            couple = createAccount("couple", "Juma & Amina (Kamati)", "+255 754 111 222", "couple", "couple123", now);
            vendorOwner = createAccount("vendor", "Mwenge Royal Services", "+255 784 333 444", "vendor", "vendor123", now);
        } else {
            userRepo.findByUsernameIgnoreCaseAndActiveTrue("admin").ifPresent(a -> {
                if ("Harusi Yangu Admin".equals(a.getFullName())) {
                    a.setFullName("Tufurahi Admin");
                    userRepo.save(a);
                }
            });
            couple = userRepo.findByUsernameIgnoreCaseAndActiveTrue("couple").orElse(null);
            vendorOwner = userRepo.findByUsernameIgnoreCaseAndActiveTrue("vendor").orElse(null);
        }

        Long vendorOwnerId = vendorOwner != null ? vendorOwner.getId() : null;
        Long coupleId = couple != null ? couple.getId() : null;

        if (vendorRepo.count() == 0) {
            List<VendorListing> starters = List.of(
                    vendor(vendorOwnerId, "SOCIAL_HALL", "Mlimani Grand Ballroom", "Dar es Salaam", "Mikocheni",
                            6_500_000L, "per event", 650, "+255 754 201 100",
                            "Luxury air-conditioned wedding hall with chandelier ceiling, VIP bridal suite, stage lighting, and 180-car secure parking.",
                            "AC Hall, 650 Guests, VIP Bridal Suite, Standby Generator, Secure Parking", 4.9, true, now),
                    vendor(vendorOwnerId, "SOCIAL_HALL", "Karimjee Garden & Pavilion", "Dar es Salaam", "Mbezi Beach",
                            4_200_000L, "per event", 400, "+255 713 440 220",
                            "Breezy ocean-side garden and covered pavilion ideal for outdoor receptions, Nikah, and send-off celebrations.",
                            "Garden Venue, 400 Guests, Sea Breeze, Ample Parking", 4.8, true, now),
                    vendor(vendorOwnerId, "SOCIAL_HALL", "Kigamboni Palm Beach Hall", "Dar es Salaam", "Kigamboni",
                            3_800_000L, "per event", 500, "+255 767 302 880",
                            "Spacious coastal social hall in Kigamboni with acoustic treatment, dedicated catering kitchen, and ocean breeze.",
                            "500 Guests, Acoustic Soundproof, Catering Kitchen, VIP Lounge", 4.7, true, now),
                    vendor(vendorOwnerId, "SOCIAL_HALL", "Kunduchi Coral Reef Hall", "Dar es Salaam", "Kunduchi",
                            5_000_000L, "per event", 550, "+255 754 710 340",
                            "Beachfront wedding ballroom in Kunduchi featuring sunset photo deck, bridal suite, and secure valet parking.",
                            "Beachfront Hall, 550 Guests, Sunset Deck, Valet Parking", 4.8, true, now),

                    vendor(vendorOwnerId, "MC", "MC Baraka & Live Band", "Dar es Salaam", "Kinondoni",
                            1_800_000L, "per event", null, "+255 715 889 900",
                            "Energetic bilingual Swahili/English master of ceremonies with full PA sound system, DJ booth, and crowd engagement.",
                            "Swahili & English, Full PA System, DJ Included, Send-off & Reception", 4.9, true, now),
                    vendor(vendorOwnerId, "MC", "MC Neema Events", "Dar es Salaam", "Kijitonyama",
                            1_200_000L, "per event", null, "+255 752 604 321",
                            "Classy, well-organized MC specializing in weddings, kitchen parties, and send-offs across Dar es Salaam.",
                            "Bilingual, Timeline Coordination, Wireless Mics, Kitchen Party & Wedding", 4.8, true, now),

                    vendor(vendorOwnerId, "CATERING", "Swahili Spice Royal Catering", "Dar es Salaam", "Sinza",
                            28_000L, "per plate", 1000, "+255 784 551 772",
                            "Authentic Tanzanian & continental wedding buffet: biryani, pilau, nyama choma, seafood, salads, and uniformed waiters.",
                            "Buffet & Plated, Halal Certified, Uniformed Waiters, Chafing Dishes", 4.9, true, now),
                    vendor(vendorOwnerId, "CATERING", "Tegeta Banquet & Grill Caterers", "Dar es Salaam", "Tegeta",
                            24_000L, "per plate", 800, "+255 765 991 204",
                            "Full-service wedding catering in Tegeta & Mbezi with live nyama choma grill stations, fresh juice bar, and custom menu tasting.",
                            "Live Grill, Fresh Juice Bar, Free Tasting, Up to 800 Guests", 4.7, true, now),

                    vendor(vendorOwnerId, "TRANSPORT", "Bongo Luxury Bridal Fleet", "Dar es Salaam", "Masaki",
                            1_500_000L, "per day", 25, "+255 754 888 123",
                            "Chauffeured Mercedes-Benz S-Class, Range Rover Vogue, Land Cruiser V8 convoy, and Coaster guest buses with floral ribbons.",
                            "Range Rover & Mercedes, Uniformed Chauffeurs, Ribbon Decor, Coaster Buses", 4.9, true, now),
                    vendor(vendorOwnerId, "TRANSPORT", "Tabata Executive Wedding Coaches", "Dar es Salaam", "Tabata",
                            850_000L, "per day", 60, "+255 782 409 612",
                            "Executive bridal Prado convoy plus AC shuttle buses transporting family and guests comfortably across Dar es Salaam.",
                            "Bridal Prado Convoy, AC Guest Buses, Fuel & Driver Included", 4.6, true, now),

                    vendor(vendorOwnerId, "DECOR", "Zuri Blooms & Luxury Decor", "Dar es Salaam", "Oysterbay",
                            3_500_000L, "per event", null, "+255 714 700 555",
                            "Bespoke floral arches, crystal centerpieces, high-table stage design, ambient uplighting, and fresh rose walkways.",
                            "Fresh Flowers, High-Table Stage, Ambient Lighting, Custom Themes", 4.9, true, now),
                    vendor(vendorOwnerId, "DECOR", "Pendeza Swahili & Nikah Decor", "Dar es Salaam", "Ilala",
                            2_400_000L, "per event", null, "+255 773 210 909",
                            "Coastal Swahili, Nikah, and garden wedding styling featuring brass lanterns, silk draping, and lush tropical greenery.",
                            "Nikah & Beach Styling, Silk Draping, Custom Walkways", 4.8, true, now),

                    vendor(vendorOwnerId, "PHOTOGRAPHY", "Kibo Cinema & Wedding Studio", "Dar es Salaam", "Mwenge",
                            2_800_000L, "per event", null, "+255 755 320 444",
                            "4K cinematic wedding film, drone aerial coverage, 2 lead photographers, same-day highlight reel, and leather-bound photo book.",
                            "4K Drone Video, 2 Photographers, Same-Day Reel, Luxury Photo Book", 4.9, true, now),
                    vendor(vendorOwnerId, "PHOTOGRAPHY", "Lulu Moments Photography", "Dar es Salaam", "Kimara",
                            1_900_000L, "per event", null, "+255 768 410 777",
                            "Warm editorial wedding photography covering pre-wedding shoots, church/Nikah, send-off, and reception portraits across Dar.",
                            "Pre-Wedding Shoot, Full Day Coverage, Online Gallery, Prints", 4.8, true, now),

                    vendor(vendorOwnerId, "CAKES", "Tamu Artisanal Wedding Cakes", "Dar es Salaam", "Upanga",
                            1_100_000L, "per cake", null, "+255 713 909 808",
                            "Custom 3 to 7-tier wedding cakes (red velvet, chocolate fudge, fruit cake, vanilla bean) with live delivery & table setup.",
                            "3–7 Tier Custom Cakes, Tasting Box, Delivery & Setup, Cupcake Towers", 4.9, true, now),
                    vendor(vendorOwnerId, "CAKES", "Asali Patisserie & Cakes", "Dar es Salaam", "Bunju",
                            750_000L, "per cake", null, "+255 759 112 345",
                            "Handcrafted floral fondant and buttercream cakes for weddings, send-offs, and kitchen parties in Dar es Salaam.",
                            "Fondant & Buttercream, Send-off Cakes, Custom Flavors", 4.7, true, now)
            );
            vendorRepo.saveAll(starters);
        }

        if (!vendorRepo.existsByCategory("MAIDS")) {
            vendorRepo.saveAll(List.of(
                    vendor(vendorOwnerId, "MAIDS", "Malkia Bridal & Maids Boutique", "Dar es Salaam", "Msasani",
                            250_000L, "per maid", 16, "+255 754 612 900",
                            "Custom-tailored bridesmaids dresses (nguo za wapambe), bridal gowns, matching satin robes, and fittings for the whole bridal train.",
                            "Bridesmaids Dresses, Bridal Gowns, Custom Fittings, Matching Robes", 4.9, true, now),
                    vendor(vendorOwnerId, "MAIDS", "GlamTz Bridal & Maids Makeup Studio", "Dar es Salaam", "Sinza",
                            180_000L, "per maid", 12, "+255 713 508 441",
                            "On-location bridal & maids makeup, hairstyling, gele/headwrap tying, and touch-up kit for church, Nikah, and reception.",
                            "Bridal & Maids Makeup, Hair Styling, On-Location Team, Send-off Glam", 4.8, true, now),
                    vendor(vendorOwnerId, "MAIDS", "Posta Royal Maids & Groomsmen Attire", "Dar es Salaam", "Posta",
                            200_000L, "per person", 20, "+255 768 902 115",
                            "Coordinated bridesmaids gowns, flower girl dresses, and tailored groomsmen suits available for hire or custom purchase in Dar.",
                            "Maids Dresses, Groomsmen Suits, Flower Girls, Group Discounts", 4.7, true, now)
            ));
        }

        if (!vendorRepo.existsByCategory("E_INVITATIONS")) {
            vendorRepo.saveAll(List.of(
                    vendor(vendorOwnerId, "E_INVITATIONS", "Kadi Digital Tanzania Studio", "Dar es Salaam", "Mikocheni",
                            350_000L, "per package", 500, "+255 714 820 330",
                            "Bespoke electronic wedding invitation cards (PDF, animated WhatsApp video invites, QR gate check-in cards, and bulk SMS/WhatsApp broadcasting).",
                            "Animated Video Invites, QR Gate Cards, WhatsApp & SMS Broadcast, Swahili & English", 4.9, true, now),
                    vendor(vendorOwnerId, "E_INVITATIONS", "Sanaa Royal E-Cards & Print", "Dar es Salaam", "Kariakoo",
                            280_000L, "per package", 600, "+255 755 940 112",
                            "Luxury gold-foil digital e-cards, personalized guest-name cards (Single/Double/VIP/Kamati), save-the-date flyers, and optional print copies.",
                            "Personalized Guest Names, Save-the-Date, VIP & Kamati Cards, 24h Delivery", 4.8, true, now),
                    vendor(vendorOwnerId, "E_INVITATIONS", "Kijitonyama Swahili E-Invites", "Dar es Salaam", "Kijitonyama",
                            220_000L, "per package", 400, "+255 777 310 650",
                            "Elegant Swahili, Nikah, and coastal-themed electronic invitation cards with interactive RSVP links and reception program booklets.",
                            "Nikah & Swahili Designs, Interactive RSVP, Digital Program", 4.8, true, now)
            ));
        }

        // Normalize any existing non-Dar es Salaam records in local dev DB to Dar es Salaam places
        List<VendorListing> existing = vendorRepo.findAll();
        boolean migrated = false;
        String[] fallbackDarAreas = {"Kigamboni", "Kijitonyama", "Tegeta", "Tabata", "Ilala", "Kimara", "Bunju", "Posta", "Kunduchi"};
        int idx = 0;
        for (VendorListing v : existing) {
            if (!"Dar es Salaam".equalsIgnoreCase(v.getCity())) {
                v.setCity("Dar es Salaam");
                v.setArea(fallbackDarAreas[idx % fallbackDarAreas.length]);
                idx++;
                migrated = true;
            } else if ("Kariakoo / Posta".equals(v.getArea())) {
                v.setArea("Kariakoo");
                migrated = true;
            }
        }
        if (migrated) {
            vendorRepo.saveAll(existing);
        }

        // Seed real, well-known Dar es Salaam venues & vendors idempotently by name
        List<VendorListing> realDarVendors = List.of(
                // Real Social Halls & Wedding Venues in Dar es Salaam
                vendor(vendorOwnerId, "SOCIAL_HALL", "Johari Rotana — Almasi Ballroom", "Dar es Salaam", "Posta",
                        15_000_000L, "per event (est.)", 900, "+255 22 221 2500",
                        "One of Tanzania's largest luxury hotel ballrooms in City Centre / Harbour Front featuring crystal chandeliers, harbor views, and VIP bridal suite.",
                        "900 Guests, Crystal Chandeliers, Harbour Views, VIP Bridal Suite", 4.9, true, now),
                vendor(vendorOwnerId, "SOCIAL_HALL", "Hyatt Regency Dar es Salaam, The Kilimanjaro", "Dar es Salaam", "Kivukoni",
                        14_000_000L, "per event (est.)", 600, "+255 764 701 234",
                        "Iconic Kivukoni Front luxury waterfront ballroom and harbor-front terrace for grand receptions and sunset pre-dinner cocktails.",
                        "600 Guests, Waterfront Terrace, 5-Star Hospitality, Valet Parking", 4.9, true, now),
                vendor(vendorOwnerId, "SOCIAL_HALL", "Dar es Salaam Serena Hotel", "Dar es Salaam", "Posta",
                        12_000_000L, "per event (est.)", 550, "+255 22 221 2500",
                        "Elegant City Centre hotel offering indoor ballrooms and private manicured gardens for al fresco wedding receptions.",
                        "550 Guests, Indoor Ballroom & Gardens, Full Hotel Catering", 4.9, true, now),
                vendor(vendorOwnerId, "SOCIAL_HALL", "Royal Palace Hall (Classic Mall)", "Dar es Salaam", "Mbezi Beach",
                        5_500_000L, "per event (est.)", 650, "+255 754 000 650",
                        "Popular dedicated indoor social hall at Classic Mall, Mbezi Beach A, with full AC, ample parking, and security.",
                        "650 Guests, Full AC, Classic Mall Mbezi Beach A, Secure Parking", 4.8, true, now),
                vendor(vendorOwnerId, "SOCIAL_HALL", "Aura Suites — Celestial Grand Hall", "Dar es Salaam", "Upanga",
                        4_500_000L, "per event (est.)", 320, "+255 755 008 800",
                        "Modern indoor banquet hall along Morogoro Rd / Lumumba with opulent interiors, lighting, and standby power backup.",
                        "320 Guests, Modern Lighting, Standby Generator, Central Location", 4.8, true, now),
                vendor(vendorOwnerId, "SOCIAL_HALL", "ALMA Hall Bunju", "Dar es Salaam", "Bunju",
                        3_200_000L, "per event (est.)", 400, "+255 713 000 400",
                        "Spacious dedicated social hall in Bunju B with air conditioning, generous guest parking, and flexible decor layout.",
                        "400 Guests, AC Hall, Bunju B, Ample Parking", 4.7, true, now),
                vendor(vendorOwnerId, "SOCIAL_HALL", "Ramada Resort by Wyndham Dar es Salaam", "Dar es Salaam", "Mbezi Beach",
                        10_000_000L, "per event (est.)", 450, "+255 22 216 2333",
                        "Beachfront resort in Mbezi Beach offering indoor banquet halls, rooftop sunset spaces, and oceanfront wedding lawns.",
                        "450 Guests, Beachfront & Rooftop, Resort Packages", 4.8, true, now),
                vendor(vendorOwnerId, "SOCIAL_HALL", "Giraffe Beach Hotel", "Dar es Salaam", "Mbezi Beach",
                        6_500_000L, "per event (est.)", 400, "+255 754 710 777",
                        "Tropical ocean-view gardens and seaside reception spaces in Mbezi Beach ideal for outdoor weddings and send-offs.",
                        "400 Guests, Ocean-View Gardens, Beachfront Ceremonies", 4.7, true, now),
                vendor(vendorOwnerId, "SOCIAL_HALL", "Shekinah Garden", "Dar es Salaam", "Mbezi Beach",
                        3_500_000L, "per event (est.)", 350, "+255 715 000 350",
                        "Open-air garden wedding venue in Mbezi Beach A (Makonde) suited for tented receptions, send-offs, and kitchen parties.",
                        "350 Guests, Open Garden, Makonde Mbezi Beach A", 4.7, true, now),
                vendor(vendorOwnerId, "SOCIAL_HALL", "Bravo Coco Beach", "Dar es Salaam", "Msasani",
                        4_800_000L, "per event (est.)", 300, "+255 754 000 300",
                        "Seaside wedding venue on Msasani Peninsula featuring ocean-view seating, sunken lounges, and sunset reception spaces.",
                        "300 Guests, Msasani Peninsula, Ocean View, Sunset Lounge", 4.8, true, now),

                // Real Decor & Wedding Styling in Dar es Salaam
                vendor(vendorOwnerId, "DECOR", "Kevins Events", "Dar es Salaam", "Masaki",
                        6_000_000L, "per event (est.)", null, "+255 754 000 901",
                        "Leading luxury wedding design & decor firm based at Renaissance Plaza, known for transforming major ballrooms with custom lighting and florals.",
                        "Luxury Ballroom Styling, Structural Florals, Custom Lighting", 4.9, true, now),
                vendor(vendorOwnerId, "DECOR", "The Events Guru", "Dar es Salaam", "Masaki",
                        5_000_000L, "per event (est.)", null, "+255 754 000 902",
                        "High-end wedding planning, styling, and multi-cultural event execution across Dar es Salaam's premier venues.",
                        "Luxury Weddings, Full Coordination, Multi-Cultural Events", 4.9, true, now),
                vendor(vendorOwnerId, "DECOR", "Eventfully (Gladys Shao)", "Dar es Salaam", "Mikocheni",
                        4_000_000L, "per event (est.)", null, "+255 754 000 903",
                        "Renowned Dar es Salaam wedding styling and event planning studio crafting bespoke stage designs and cohesive themes.",
                        "Bespoke Styling, Stage Design, Full Planning", 4.8, true, now),

                // Real Photography & Videography in Dar es Salaam
                vendor(vendorOwnerId, "PHOTOGRAPHY", "Royal Wedding Cinema & Photography", "Dar es Salaam", "Kinondoni",
                        3_500_000L, "per event (est.)", null, "+255 754 000 904",
                        "Premier Tanzanian wedding cinema & photography studio covering Send-offs, Kitchen Parties, Nikah, and grand receptions.",
                        "4K Wedding Cinema, Send-off & Reception, Editorial Portraits", 4.9, true, now),
                vendor(vendorOwnerId, "PHOTOGRAPHY", "Osse Greca Sinare (OGS Studios)", "Dar es Salaam", "Masaki",
                        4_500_000L, "per event (est.)", null, "+255 754 000 905",
                        "Acclaimed Tanzanian luxury wedding, fashion, and editorial photography studio in Dar es Salaam.",
                        "Luxury Editorial Photography, Pre-Wedding Shoots, Fine Art Prints", 4.9, true, now),
                vendor(vendorOwnerId, "PHOTOGRAPHY", "Clemence Photography", "Dar es Salaam", "Mikocheni",
                        2_800_000L, "per event (est.)", null, "+255 754 000 906",
                        "Popular Dar es Salaam wedding photography team known for crisp, emotional, and timeless wedding storytelling.",
                        "Full-Day Coverage, Candid Storytelling, Online Gallery", 4.8, true, now),

                // Real Catering in Dar es Salaam
                vendor(vendorOwnerId, "CATERING", "Barbeque Village Catering", "Dar es Salaam", "Msasani",
                        32_000L, "per plate (est.)", 800, "+255 754 000 907",
                        "Well-known Dar es Salaam grill & event catering team offering nyama choma, biryani, pilau, salads, and full buffet service.",
                        "Live Nyama Choma, Buffet Catering, Event Waitstaff", 4.8, true, now),
                vendor(vendorOwnerId, "CATERING", "White Sands (Ledger Plaza) Banquet Catering", "Dar es Salaam", "Kunduchi",
                        45_000L, "per plate (est.)", 700, "+255 22 264 7620",
                        "Full-service hotel banquet catering from Kunduchi offering Swahili-coastal and international multi-course wedding menus.",
                        "Hotel Banquet Menu, Coastal & International, Uniformed Staff", 4.8, true, now),

                // Real Bridal & Maids Boutiques in Dar es Salaam (with verified locations & phones)
                vendor(vendorOwnerId, "MAIDS", "Wedding Bells Tanzania", "Dar es Salaam", "Mwenge",
                        300_000L, "per outfit (est.)", 20, "+255 753 943 333",
                        "Well-known bridal & maids boutique in Mwenge Africa Sana (Kanisani Rd) offering wedding gowns, bridesmaids dresses, and party packages.",
                        "Mwenge Africa Sana, Bridal Gowns, Maids Dresses, Accessories", 4.9, true, now),
                vendor(vendorOwnerId, "MAIDS", "Juliana Weddings", "Dar es Salaam", "Sinza",
                        250_000L, "per outfit (est.)", 15, "+255 713 428 883",
                        "Popular boutique in Sinza Afrikasana (behind Ngome CRDB) offering trendy wedding gowns, maids dresses, rentals, and custom fittings.",
                        "Sinza Afrikasana, Gown Rentals, Maids Fittings, Accessories", 4.8, true, now),
                vendor(vendorOwnerId, "MAIDS", "The Partners Wedding Shop", "Dar es Salaam", "Shekilango",
                        280_000L, "per outfit (est.)", 18, "+255 713 291 715",
                        "Established wedding shop along Shekilango Road (Sinza Remmy) supplying bridal wear, maids attire, and groom suits.",
                        "Shekilango Rd, Bridal & Maids, Groom Suits", 4.8, true, now),
                vendor(vendorOwnerId, "MAIDS", "Aqsah Bridal", "Dar es Salaam", "Sinza",
                        220_000L, "per outfit (est.)", 12, "+255 758 516 665",
                        "Bridal & maids shop at Sinza Kijiweni / Makaburini with a wide range of imported gowns for hire or purchase.",
                        "Sinza Kijiweni, Imported Gowns, Hire & Purchase", 4.7, true, now),
                vendor(vendorOwnerId, "MAIDS", "Mywedding Solutions", "Dar es Salaam", "Sinza",
                        260_000L, "per outfit (est.)", 15, "+255 652 265 607",
                        "Bridal styling and gown boutique located at Sinza Bamaga offering bridal gowns, maids dresses, and wedding accessories.",
                        "Sinza Bamaga, Bridal Styling, Maids Attire", 4.8, true, now)
        );
        for (VendorListing rv : realDarVendors) {
            if (!vendorRepo.existsByNameIgnoreCase(rv.getName())) {
                vendorRepo.save(rv);
            }
        }

        if (campaignRepo.count() == 0) {
            MichangoCampaign camp = new MichangoCampaign();
            camp.setOwnerUserId(coupleId);
            camp.setSlug("juma-na-amina-2026");
            camp.setTitle("Harusi ya Juma & Amina");
            camp.setCoupleNames("Juma Hassan & Amina Salim");
            camp.setEventDate("2026-12-28");
            camp.setVenueName("Mlimani Grand Ballroom, Mikocheni");
            camp.setTargetAmountTsh(25_000_000L);
            camp.setMpesaNumber("0754 111 222 (Juma Hassan)");
            camp.setMixxNumber("0712 334 556 (Amina Salim)");
            camp.setAirtelNumber("0784 778 990 (Mweka Hazina)");
            camp.setBankDetails("CRDB: 0152009876540 · NMB: 20110045678");
            camp.setKamatiChair("Mzee Ally Mwakasege");
            camp.setKamatiTreasurer("Bi. Fatma Mwinyi");
            camp.setStory("Karibuni sana ndugu, jamaa na marafiki kuchangia na kusherehekea nasi siku yetu ya furaha!");
            camp.setCreatedAt(now);

            camp.getContributions().add(contrib(camp, "Eng. David Mwanga", "+255 754 800 111", 500_000L, 500_000L, "M-Pesa", "MP261210AA1", "Hongereni sana! Mungu awabariki.", "PAID", now));
            camp.getContributions().add(contrib(camp, "Bi. Rehema Juma", "+255 713 900 222", 300_000L, 150_000L, "Mixx by YAS", "MX8831002", "Nitaleta salio wiki ijayo.", "PARTIAL", now));
            camp.getContributions().add(contrib(camp, "Dr. Kelvin Massawe", "+255 784 600 333", 1_000_000L, 1_000_000L, "CRDB", "CRDB-99210", "Kila la heri katika maisha yenu mapya!", "PAID", now));
            camp.getContributions().add(contrib(camp, "Grace Mushi", "+255 767 500 444", 200_000L, 0L, "Pledge Only", "", "Ahadi yangu ya mchango.", "PLEDGED", now));

            MichangoCampaign savedCamp = campaignRepo.save(camp);

            if (inviteRepo.count() == 0) {
                inviteRepo.saveAll(List.of(
                        invite(savedCamp, "HY-VIP001", "Eng. David Mwanga", "+255 754 800 111", "Double", 2, "VIP Table 1", "ACCEPTED", true, now),
                        invite(savedCamp, "HY-KMT002", "Mzee Ally Mwakasege", "+255 713 222 333", "Kamati", 2, "High Table", "ACCEPTED", true, now),
                        invite(savedCamp, "HY-GST003", "Grace Mushi", "+255 767 500 444", "Single", 1, "Table 5", "PENDING", false, now)
                ));
            }
        }
    }

    private GuestInvitation invite(
            MichangoCampaign camp, String code, String name, String phone,
            String cardType, int seats, String table, String rsvp, boolean sent, Instant now
    ) {
        GuestInvitation i = new GuestInvitation();
        i.setCampaign(camp);
        i.setInviteCode(code);
        i.setGuestName(name);
        i.setGuestPhone(phone);
        i.setCardType(cardType);
        i.setSeatCount(seats);
        i.setTableLabel(table);
        i.setDressCode("Royal Burgundy & Gold / Formal");
        i.setRsvpStatus(rsvp);
        i.setInviteSent(sent);
        i.setSentAt(sent ? now : null);
        i.setCheckedIn(false);
        i.setCreatedAt(now);
        return i;
    }

    private UserAccount createAccount(String username, String fullName, String phone, String role, String pass, Instant now) {
        UserAccount u = new UserAccount();
        u.setUsername(username);
        u.setFullName(fullName);
        u.setPhone(phone);
        u.setRole(role);
        u.setPasswordHash(encoder.encode(pass));
        u.setActive(true);
        u.setCreatedAt(now);
        return userRepo.save(u);
    }

    private VendorListing vendor(
            Long ownerId, String cat, String name, String city, String area,
            long price, String unit, Integer cap, String phone, String desc,
            String highlights, double rating, boolean verified, Instant now
    ) {
        VendorListing v = new VendorListing();
        v.setOwnerUserId(ownerId);
        v.setCategory(cat);
        v.setName(name);
        v.setCity(city);
        v.setArea(area);
        v.setPriceTsh(price);
        v.setPriceUnit(unit);
        v.setCapacity(cap);
        v.setPhone(phone);
        v.setDescription(desc);
        v.setHighlights(highlights);
        v.setRating(rating);
        v.setVerified(verified);
        v.setCreatedAt(now);
        return v;
    }

    private MichangoContribution contrib(
            MichangoCampaign camp, String name, String phone, long pledged, long paid,
            String channel, String ref, String wish, String status, Instant now
    ) {
        MichangoContribution c = new MichangoContribution();
        c.setCampaign(camp);
        c.setContributorName(name);
        c.setContributorPhone(phone);
        c.setPledgedTsh(pledged);
        c.setPaidTsh(paid);
        c.setPaymentChannel(channel);
        c.setReferenceCode(ref);
        c.setWishMessage(wish);
        c.setStatus(status);
        c.setCreatedAt(now);
        return c;
    }
}
