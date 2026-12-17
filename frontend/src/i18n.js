import { ref } from "vue";

export const lang = ref(localStorage.getItem("tufurahi_lang") || "en");

export function setLang(next) {
  lang.value = next === "sw" ? "sw" : "en";
  localStorage.setItem("tufurahi_lang", lang.value);
}

const MESSAGES = {
  en: {
    brandSub: "Dar es Salaam Events Marketplace",
    navBookings: "Bookings",
    navVendorPortal: "Vendor Portal",
    navModeration: "Moderation",
    signInReg: "Sign In / Register",
    signOut: "Sign Out",
    heroEyebrow: "DAR ES SALAAM EVENTS MARKETPLACE",
    heroTitle: "Plan Any Event Across Dar es Salaam — All in One Place",
    heroSub: "Book verified Social Halls, MCs, Catering, Transport, Decor, Photography, Cakes, Attire & Maids, and E-Card Designers for Weddings, Birthdays, Graduations, Send-offs, Corporate & Family Events in Tsh.",
    statServices: "Verified Services",
    statCategories: "Categories",
    statPlaces: "Dar Places",
    searchPlaceholder: "Search hall, MC, catering, maids, e-cards, or place (e.g. Mikocheni, Masaki, Sinza, Kigamboni)...",
    allPlaces: "All Places in Dar es Salaam",
    maxPrice: "Max price (Tsh)",
    noVendors: "No vendors match your filters. Try clearing your search.",
    verified: "Verified",
    reviews: "reviews",
    upToGuests: "Up to {n} guests",
    contactLocked: "Contact unlocks on confirmation",
    requestQuote: "Request Quote",
    // Categories
    cat_ALL: "All Services",
    cat_SOCIAL_HALL: "Social Halls & Venues",
    cat_MC: "MC & Sound",
    cat_CATERING: "Catering",
    cat_TRANSPORT: "Transport Hire",
    cat_DECOR: "Decor & Florals",
    cat_PHOTOGRAPHY: "Photography",
    cat_CAKES: "Event Cakes",
    cat_MAIDS: "Attire, Maids & Glam",
    cat_E_INVITATIONS: "E-Invitations & Cards",
    // Bookings
    bookingsTitle: "Booking & Quote Requests",
    bookingsSub: "Vendor direct Call & WhatsApp contact unlocks automatically once your request is confirmed.",
    noBookings: "No booking requests yet. Click the Tufurahi logo to browse vendors and request a quote.",
    confirmAndQuote: "Confirm & Quote",
    decline: "Decline",
    cancel: "Cancel",
    leaveReview: "Leave Review",
    reviewed: "Reviewed",
    // Vendor Portal
    moderationTitle: "Admin Vendor Moderation",
    vendorPortalTitle: "Vendor Portal",
    pendingApproval: "Pending Approval",
    addService: "+ Add Service Listing",
    approvePublish: "Approve & Publish",
    unverify: "Unverify",
    // Auth
    signInTitle: "Sign In to Tufurahi",
    createAccTitle: "Create Account",
    username: "Username",
    fullName: "Full Name / Host Name",
    phone: "Phone (+255...)",
    accountType: "Account Type",
    roleHost: "Event Host / Customer",
    roleVendor: "Event Vendor",
    password: "Password",
    signInBtn: "Sign In",
    registerBtn: "Create Account",
    switchToReg: "New here? Create an account",
    switchToLogin: "Already have an account? Sign in",
    demoAccounts: "Demo accounts:",
    sendRequest: "Send Request",
  },
  sw: {
    brandSub: "Soko la Sherehe Dar es Salaam",
    navBookings: "Maombi ya Huduma",
    navVendorPortal: "Ofisi ya Mtoa Huduma",
    navModeration: "Uhakiki",
    signInReg: "Ingia / Jisajili",
    signOut: "Toka",
    heroEyebrow: "SOKO LA SHEREHE DAR ES SALAAM",
    heroTitle: "Panga Sherehe Yoyote Dar es Salaam — Sehemu Moja",
    heroSub: "Pata Kumbi, MC, Chakula, Usafiri, Mapambo, Picha & Video, Keki, Mavazi & Wapambe, na Kadi za Kielektroniki kwa Harusi, Birthday, Mahafali, Send-off, Sherehe za Kampuni na Familia kwa Tsh.",
    statServices: "Huduma Zilizothibitishwa",
    statCategories: "Makundi",
    statPlaces: "Maeneo ya Dar",
    searchPlaceholder: "Tafuta ukumbi, MC, chakula, wapambe, kadi, au eneo (mf. Mikocheni, Masaki, Sinza, Kigamboni)...",
    allPlaces: "Maeneo Yote Dar es Salaam",
    maxPrice: "Bei ya juu (Tsh)",
    noVendors: "Hakuna mtoa huduma anayelingana na utafutaji wako.",
    verified: "Imethibitishwa",
    reviews: "maoni",
    upToGuests: "Hadi wageni {n}",
    contactLocked: "Mawasiliano hufunguka baada ya uthibitisho",
    requestQuote: "Omba Bei",
    // Categories
    cat_ALL: "Huduma Zote",
    cat_SOCIAL_HALL: "Kumbi za Sherehe",
    cat_MC: "MC & Muziki",
    cat_CATERING: "Chakula (Catering)",
    cat_TRANSPORT: "Usafiri wa Sherehe",
    cat_DECOR: "Mapambo & Maua",
    cat_PHOTOGRAPHY: "Picha & Video",
    cat_CAKES: "Keki za Sherehe",
    cat_MAIDS: "Mavazi, Wapambe & Urembo",
    cat_E_INVITATIONS: "Kadi za Kielektroniki",
    // Bookings
    bookingsTitle: "Maombi ya Huduma & Bei",
    bookingsSub: "Namba ya simu na WhatsApp ya mtoa huduma hufunguka moja kwa moja akishathibitisha ombi lako.",
    noBookings: "Hakuna maombi ya huduma bado. Bofya nembo ya Tufurahi kuchagua huduma.",
    confirmAndQuote: "Thibitisha & Tuma Bei",
    decline: "Kataa",
    cancel: "Ghairi",
    leaveReview: "Andika Maoni",
    reviewed: "Umeandika Maoni",
    // Vendor Portal
    moderationTitle: "Uhakiki wa Watoa Huduma (Admin)",
    vendorPortalTitle: "Ofisi ya Mtoa Huduma",
    pendingApproval: "Zinasubiri Uhakiki",
    addService: "+ Ongeza Huduma Mpya",
    approvePublish: "Idhinisha & Chapisha",
    unverify: "Ondoa Uthibitisho",
    // Auth
    signInTitle: "Ingia Tufurahi",
    createAccTitle: "Fungua Akaunti",
    username: "Jina la Mtumiaji",
    fullName: "Jina Kamili / Mwenye Sherehe",
    phone: "Namba ya Simu (+255...)",
    accountType: "Aina ya Akaunti",
    roleHost: "Mwenye Sherehe / Mteja",
    roleVendor: "Mtoa Huduma",
    password: "Nenosiri",
    signInBtn: "Ingia",
    registerBtn: "Fungua Akaunti",
    switchToReg: "Mgeni hapa? Fungua akaunti",
    switchToLogin: "Tayari una akaunti? Ingia",
    demoAccounts: "Akaunti za majaribio:",
    sendRequest: "Tuma Ombi",
  },
};

export function t(key, vars = {}) {
  const dict = MESSAGES[lang.value] || MESSAGES.en;
  let str = dict[key] ?? MESSAGES.en[key] ?? key;
  for (const [k, v] of Object.entries(vars)) {
    str = str.replaceAll(`{${k}}`, String(v));
  }
  return str;
}
