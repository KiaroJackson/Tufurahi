<script setup>
import { computed, onMounted, reactive, ref, watch } from "vue";
import { api, CATEGORIES, EVENT_TYPES, tsh } from "./api";
import InviteCardModal from "./components/InviteCardModal.vue";

const tab = ref("vendors"); // vendors | michango | invitations | bookings | vendorPortal
const user = ref(null);
const overview = ref(null);
const vendors = ref([]);
const managedVendors = ref([]);
const portalFilter = ref("all"); // all | pending
const pendingBookingVendor = ref(null);
const campaigns = ref([]);
const selectedCampaignId = ref(null);
const bookings = ref([]);
const invitations = ref([]);
const inviteSummary = ref({ total_cards: 0, total_seats: 0, sent_count: 0, accepted_count: 0, checked_in_count: 0 });
const smsLogs = ref([]);
const activeCard = ref(null);
const reviewsVendor = ref(null);
const vendorReviews = ref([]);
const toasts = ref([]);

const filters = reactive({ category: "ALL", area: "all", q: "", maxPrice: "" });

const modals = reactive({
  auth: false,
  booking: false,
  confirmBooking: false,
  review: false,
  viewReviews: false,
  addVendor: false,
  newCampaign: false,
  contribute: false,
  recordPay: false,
  smsReminder: false,
  addInvite: false,
  broadcastInvite: false,
});

const confirmTarget = ref(null);
const confirmForm = reactive({ quoted_price_tsh: "", deposit_tsh: "", vendor_reply: "" });

const reviewTarget = ref(null);
const reviewForm = reactive({ rating: 5, comment: "" });

const reminderForm = reactive({
  contribution_id: null,
  targetLabel: "All contributors with unpaid pledges",
  template:
    "Habari {name}, tunakukumbusha ahadi yako ya mchango wa {title} ({date}). Salio: Tsh {balance}. Tuma kupitia {payment_info}. Asante sana!",
});

const inviteMode = ref("single"); // single | bulk
const inviteForm = reactive({
  guest_name: "",
  guest_phone: "",
  card_type: "Double",
  seat_count: 2,
  table_label: "",
  dress_code: "Royal Burgundy & Gold / Formal",
  bulk_lines: "",
});

const broadcastForm = reactive({
  only_unsent: true,
  custom_message: "Tafadhali thibitisha kuhudhuria kwako (RSVP).",
});

const authMode = ref("login"); // login | register
const authForm = reactive({ username: "", full_name: "", phone: "", role: "couple", password: "", error: "" });

const bookingVendor = ref(null);
const bookingForm = reactive({
  customer_name: "",
  customer_phone: "",
  event_date: "",
  event_type: "Wedding (Harusi)",
  guest_count: 250,
  budget_tsh: "",
  notes: "",
});

const vendorForm = reactive({
  category: "SOCIAL_HALL",
  name: "",
  city: "Dar es Salaam",
  area: "",
  price_tsh: "",
  price_unit: "per event",
  capacity: "",
  phone: "",
  highlights: "",
  description: "",
});

const campaignForm = reactive({
  title: "",
  couple_names: "",
  event_date: "",
  venue_name: "",
  target_amount_tsh: 20000000,
  mpesa_number: "",
  mixx_number: "",
  airtel_number: "",
  bank_details: "",
  kamati_chair: "",
  kamati_treasurer: "",
  story: "",
});

const contribForm = reactive({
  contributor_name: "",
  contributor_phone: "",
  pledged_tsh: 100000,
  paid_tsh: 100000,
  payment_channel: "M-Pesa",
  reference_code: "",
  wish_message: "",
});

const payTarget = ref(null);
const payForm = reactive({ amount_tsh: "", payment_channel: "M-Pesa", reference_code: "" });

const isLoggedIn = computed(() => Boolean(user.value && user.value.id));
const canManageVendors = computed(() => user.value && (user.value.role === "vendor" || user.value.role === "admin"));
const canManageMichango = computed(() => user.value && (user.value.role === "couple" || user.value.role === "admin"));

const activeCampaign = computed(() => {
  if (!campaigns.value.length) return null;
  return campaigns.value.find((c) => c.id === selectedCampaignId.value) || campaigns.value[0];
});

const myVendorListings = computed(() => {
  if (portalFilter.value === "pending") {
    return managedVendors.value.filter((v) => !v.verified);
  }
  return managedVendors.value;
});

const pendingVendorCount = computed(() => managedVendors.value.filter((v) => !v.verified).length);

const weddingBudget = computed(() => {
  const confirmedTotal = bookings.value
    .filter((b) => b.status === "CONFIRMED")
    .reduce((sum, b) => sum + Number(b.quoted_price_tsh ?? b.budget_tsh ?? 0), 0);
  const depositsTotal = bookings.value
    .filter((b) => b.status === "CONFIRMED")
    .reduce((sum, b) => sum + Number(b.deposit_tsh ?? 0), 0);
  const michangoPaid = activeCampaign.value ? Number(activeCampaign.value.total_paid_tsh || 0) : 0;
  return {
    confirmedTotal,
    depositsTotal,
    michangoPaid,
    remaining: Math.max(0, confirmedTotal - michangoPaid),
  };
});

function toast(message, kind = "ok") {
  const id = Date.now() + Math.random();
  toasts.value.push({ id, message, kind });
  setTimeout(() => {
    toasts.value = toasts.value.filter((t) => t.id !== id);
  }, 3500);
}

async function loadVendors() {
  const params = new URLSearchParams();
  if (filters.category && filters.category !== "ALL") params.set("category", filters.category);
  if (filters.area && filters.area !== "all") params.set("area", filters.area);
  if (filters.q.trim()) params.set("q", filters.q.trim());
  if (filters.maxPrice) params.set("maxPrice", filters.maxPrice);
  const res = await api(`/api/vendors?${params}`);
  vendors.value = res.vendors || [];
}

async function refreshAll() {
  const [ov, campRes] = await Promise.all([api("/api/overview"), api("/api/campaigns")]);
  overview.value = ov;
  campaigns.value = campRes.campaigns || [];
  if (!selectedCampaignId.value && campaigns.value.length) {
    selectedCampaignId.value = campaigns.value[0].id;
  }
  await loadVendors();
  await loadCampaignExtras();
  if (isLoggedIn.value) {
    const bRes = await api("/api/bookings");
    bookings.value = bRes.bookings || [];
    if (canManageVendors.value) {
      const mvRes = await api("/api/vendors/manage");
      managedVendors.value = mvRes.vendors || [];
    } else {
      managedVendors.value = [];
    }
  } else {
    bookings.value = [];
    managedVendors.value = [];
  }
}

async function loadCampaignExtras() {
  if (!activeCampaign.value) {
    invitations.value = [];
    smsLogs.value = [];
    return;
  }
  const cid = activeCampaign.value.id;
  const [invRes, logRes] = await Promise.all([
    api(`/api/campaigns/${cid}/invitations`),
    api(`/api/campaigns/${cid}/sms-logs`),
  ]);
  invitations.value = invRes.invitations || [];
  inviteSummary.value = invRes.summary || { total_cards: 0, total_seats: 0, sent_count: 0, accepted_count: 0, checked_in_count: 0 };
  smsLogs.value = logRes.logs || [];
}

watch(selectedCampaignId, () => {
  loadCampaignExtras().catch(() => {});
});

function openSmsReminderModal(contrib = null) {
  reminderForm.contribution_id = contrib ? contrib.id : null;
  reminderForm.targetLabel = contrib
    ? `${contrib.contributor_name} (Balance: ${tsh(contrib.balance_tsh)})`
    : "All contributors with unpaid pledge balances";
  modals.smsReminder = true;
}

async function submitSmsReminders() {
  if (!activeCampaign.value) return;
  try {
    const payload = { template: reminderForm.template };
    if (reminderForm.contribution_id) payload.contribution_id = reminderForm.contribution_id;
    const res = await api(`/api/campaigns/${activeCampaign.value.id}/reminders/sms`, {
      method: "POST",
      body: JSON.stringify(payload),
    });
    modals.smsReminder = false;
    await loadCampaignExtras();
    toast(`SMS reminders dispatched: ${res.sent_count} sent, ${res.failed_count} failed.`);
  } catch (err) {
    toast(err.message, "error");
  }
}

async function submitInvitation() {
  if (!activeCampaign.value) return;
  try {
    const payload =
      inviteMode.value === "bulk"
        ? { bulk_lines: inviteForm.bulk_lines, dress_code: inviteForm.dress_code }
        : {
            guest_name: inviteForm.guest_name,
            guest_phone: inviteForm.guest_phone,
            card_type: inviteForm.card_type,
            seat_count: inviteForm.seat_count,
            table_label: inviteForm.table_label,
            dress_code: inviteForm.dress_code,
          };
    const res = await api(`/api/campaigns/${activeCampaign.value.id}/invitations`, {
      method: "POST",
      body: JSON.stringify(payload),
    });
    modals.addInvite = false;
    inviteForm.guest_name = "";
    inviteForm.guest_phone = "";
    inviteForm.table_label = "";
    inviteForm.bulk_lines = "";
    await loadCampaignExtras();
    toast(`Created ${res.created_count} electronic invitation card(s)!`);
  } catch (err) {
    toast(err.message, "error");
  }
}

async function broadcastInvites(singleInviteId = null) {
  if (!activeCampaign.value) return;
  try {
    const payload = {
      only_unsent: singleInviteId ? false : broadcastForm.only_unsent,
      custom_message: broadcastForm.custom_message,
      base_url: window.location.origin,
    };
    if (singleInviteId) payload.invitation_id = singleInviteId;
    const res = await api(`/api/campaigns/${activeCampaign.value.id}/invitations/broadcast`, {
      method: "POST",
      body: JSON.stringify(payload),
    });
    modals.broadcastInvite = false;
    await loadCampaignExtras();
    toast(`E-Card SMS broadcast complete: ${res.sent_count} sent, ${res.failed_count} failed.`);
  } catch (err) {
    toast(err.message, "error");
  }
}

async function handleRsvp(inv, rsvpStatus) {
  try {
    const res = await api(`/api/invitations/${inv.id}/rsvp`, {
      method: "PUT",
      body: JSON.stringify({ rsvp_status: rsvpStatus }),
    });
    if (activeCard.value && activeCard.value.id === inv.id) activeCard.value = res.invitation;
    await loadCampaignExtras();
    toast(`RSVP updated to ${rsvpStatus}.`);
  } catch (err) {
    toast(err.message, "error");
  }
}

async function handleCheckIn(inv, checkedIn) {
  try {
    const res = await api(`/api/invitations/${inv.id}/checkin`, {
      method: "PUT",
      body: JSON.stringify({ checked_in: checkedIn }),
    });
    if (activeCard.value && activeCard.value.id === inv.id) activeCard.value = res.invitation;
    await loadCampaignExtras();
    toast(checkedIn ? `${inv.guest_name} checked in at gate!` : "Check-in undone.");
  } catch (err) {
    toast(err.message, "error");
  }
}

async function deleteInvitation(inv) {
  if (!confirm(`Remove invitation for ${inv.guest_name}?`)) return;
  try {
    await api(`/api/invitations/${inv.id}`, { method: "DELETE" });
    await loadCampaignExtras();
    toast("Invitation removed.");
  } catch (err) {
    toast(err.message, "error");
  }
}

function whatsappInviteUrl(inv) {
  const digits = String(inv.guest_phone || "").replace(/[^0-9]/g, "");
  const phone255 = digits.startsWith("0") && digits.length === 10 ? "255" + digits.slice(1) : digits;
  const link = `${window.location.origin}/?invite=${inv.invite_code}`;
  const msg = `KARIBU ${inv.guest_name}! Umealikwa kwenye ${inv.campaign_title} (${inv.event_date}). Kadi (${inv.card_type}): ${inv.invite_code}. Fungua e-Card: ${link}`;
  return `https://wa.me/${phone255}?text=${encodeURIComponent(msg)}`;
}

async function submitAuth() {
  authForm.error = "";
  try {
    const endpoint = authMode.value === "login" ? "/api/auth/login" : "/api/auth/register";
    const res = await api(endpoint, { method: "POST", body: JSON.stringify({ ...authForm }) });
    user.value = res.user;
    modals.auth = false;
    authForm.password = "";
    await refreshAll();
    toast(`Karibu ${res.user.full_name} (${res.user.role})!`);
    if (pendingBookingVendor.value) {
      const target = pendingBookingVendor.value;
      pendingBookingVendor.value = null;
      openBookingModal(target);
    }
  } catch (err) {
    authForm.error = err.message;
  }
}

function quickLogin(u, p) {
  authMode.value = "login";
  authForm.username = u;
  authForm.password = p;
  submitAuth();
}

async function logout() {
  await api("/api/auth/logout", { method: "POST" }).catch(() => {});
  user.value = null;
  bookings.value = [];
  if (tab.value === "bookings" || tab.value === "vendorPortal") tab.value = "vendors";
  toast("Signed out.", "info");
}

function openBookingModal(v) {
  if (!isLoggedIn.value) {
    pendingBookingVendor.value = v;
    modals.auth = true;
    toast("Please sign in or register so you can track your quote and unlock vendor contact once confirmed.", "info");
    return;
  }
  bookingVendor.value = v;
  Object.assign(bookingForm, {
    customer_name: user.value?.full_name || "",
    customer_phone: user.value?.phone || "",
    event_date: "",
    event_type: "Wedding (Harusi)",
    guest_count: v.capacity ? Math.min(300, v.capacity) : 250,
    budget_tsh: v.price_tsh,
    notes: "",
  });
  modals.booking = true;
}

function openConfirmBookingModal(b) {
  confirmTarget.value = b;
  Object.assign(confirmForm, {
    quoted_price_tsh: b.quoted_price_tsh || b.budget_tsh || "",
    deposit_tsh: b.deposit_tsh || Math.round((Number(b.budget_tsh) || 0) * 0.25),
    vendor_reply: b.vendor_reply || "Date available! Please reach out on WhatsApp or Call to finalize.",
  });
  modals.confirmBooking = true;
}

async function submitConfirmBooking() {
  try {
    await api(`/api/bookings/${confirmTarget.value.id}/status`, {
      method: "PUT",
      body: JSON.stringify({
        status: "CONFIRMED",
        quoted_price_tsh: confirmForm.quoted_price_tsh,
        deposit_tsh: confirmForm.deposit_tsh,
        vendor_reply: confirmForm.vendor_reply,
      }),
    });
    modals.confirmBooking = false;
    toast("Booking confirmed! Direct contact unlocked & SMS alert sent to couple.");
    await refreshAll();
  } catch (err) {
    toast(err.message, "error");
  }
}

function openReviewModal(b) {
  reviewTarget.value = b;
  Object.assign(reviewForm, { rating: 5, comment: "" });
  modals.review = true;
}

async function submitReview() {
  try {
    await api(`/api/bookings/${reviewTarget.value.id}/review`, {
      method: "POST",
      body: JSON.stringify({ rating: reviewForm.rating, comment: reviewForm.comment }),
    });
    modals.review = false;
    toast("Asante! Your verified review has been published.");
    await refreshAll();
  } catch (err) {
    toast(err.message, "error");
  }
}

async function openVendorReviews(v) {
  reviewsVendor.value = v;
  vendorReviews.value = [];
  modals.viewReviews = true;
  try {
    const res = await api(`/api/vendors/${v.id}/reviews`);
    vendorReviews.value = res.reviews || [];
  } catch (_) {}
}

function bookingWhatsAppUrl(b) {
  const digits = String(b.vendor_phone || "").replace(/[^0-9]/g, "");
  const phone255 = digits.startsWith("0") && digits.length === 10 ? "255" + digits.slice(1) : digits;
  const msg = `Habari ${b.vendor_name}, nimepata uthibitisho wako kwenye Tufurahi [${b.booking_ref}] kwa tarehe ${b.event_date} (${b.event_type}). Ningependa tukamilishe booking.`;
  return `https://wa.me/${phone255}?text=${encodeURIComponent(msg)}`;
}

async function submitBooking() {
  try {
    await api("/api/bookings", {
      method: "POST",
      body: JSON.stringify({ vendor_id: bookingVendor.value.id, ...bookingForm }),
    });
    modals.booking = false;
    toast(`Booking request sent to ${bookingVendor.value.name}!`);
    await refreshAll();
  } catch (err) {
    toast(err.message, "error");
  }
}

async function updateBooking(b, status) {
  try {
    await api(`/api/bookings/${b.id}/status`, {
      method: "PUT",
      body: JSON.stringify({ status }),
    });
    toast(`Booking #${b.id} marked ${status}.`);
    await refreshAll();
  } catch (err) {
    toast(err.message, "error");
  }
}

async function submitVendor() {
  try {
    await api("/api/vendors", { method: "POST", body: JSON.stringify({ ...vendorForm }) });
    modals.addVendor = false;
    Object.assign(vendorForm, {
      category: "SOCIAL_HALL",
      name: "",
      city: "Dar es Salaam",
      area: "",
      price_tsh: "",
      price_unit: "per event",
      capacity: "",
      phone: "",
      highlights: "",
      description: "",
    });
    toast("Vendor listing published!");
    await refreshAll();
  } catch (err) {
    toast(err.message, "error");
  }
}

async function deleteVendor(v) {
  if (!confirm(`Delete vendor "${v.name}"?`)) return;
  try {
    await api(`/api/vendors/${v.id}`, { method: "DELETE" });
    toast(`Deleted ${v.name}.`);
    await refreshAll();
  } catch (err) {
    toast(err.message, "error");
  }
}

async function toggleVerify(v) {
  try {
    await api(`/api/vendors/${v.id}/verify`, {
      method: "PUT",
      body: JSON.stringify({ verified: !v.verified }),
    });
    toast(`${v.name} ${v.verified ? "unverified" : "verified"}.`);
    await refreshAll();
  } catch (err) {
    toast(err.message, "error");
  }
}

async function submitCampaign() {
  try {
    const res = await api("/api/campaigns", { method: "POST", body: JSON.stringify({ ...campaignForm }) });
    modals.newCampaign = false;
    selectedCampaignId.value = res.campaign.id;
    toast(`Michango campaign "${res.campaign.title}" created!`);
    await refreshAll();
  } catch (err) {
    toast(err.message, "error");
  }
}

async function submitContribution() {
  if (!activeCampaign.value) return;
  try {
    await api(`/api/campaigns/${activeCampaign.value.id}/contributions`, {
      method: "POST",
      body: JSON.stringify({ ...contribForm }),
    });
    modals.contribute = false;
    Object.assign(contribForm, {
      contributor_name: "",
      contributor_phone: "",
      pledged_tsh: 100000,
      paid_tsh: 100000,
      payment_channel: "M-Pesa",
      reference_code: "",
      wish_message: "",
    });
    toast("Asante! Mchango / Ahadi recorded.");
    await refreshAll();
  } catch (err) {
    toast(err.message, "error");
  }
}

function openRecordPayment(c) {
  payTarget.value = c;
  Object.assign(payForm, {
    amount_tsh: c.balance_tsh || 50000,
    payment_channel: "M-Pesa",
    reference_code: "",
  });
  modals.recordPay = true;
}

async function submitRecordPayment() {
  try {
    await api(`/api/contributions/${payTarget.value.id}/pay`, {
      method: "PUT",
      body: JSON.stringify({ ...payForm }),
    });
    modals.recordPay = false;
    toast("Payment recorded!");
    await refreshAll();
  } catch (err) {
    toast(err.message, "error");
  }
}

onMounted(async () => {
  try {
    const me = await api("/api/auth/me");
    if (me.authenticated) user.value = me.user;
  } catch (_) {}
  await refreshAll();

  const inviteCode = new URLSearchParams(window.location.search).get("invite");
  if (inviteCode) {
    try {
      const res = await api(`/api/invitations/code/${encodeURIComponent(inviteCode)}`);
      activeCard.value = res.invitation;
    } catch (_) {
      toast(`Invitation card "${inviteCode}" not found.`, "error");
    }
  }
});
</script>

<template>
  <header class="topbar">
    <div class="topbar-inner">
      <div class="brand" @click="tab = 'vendors'">
        <div class="brand-mark">TF</div>
        <div>
          <div class="brand-title">Tufurahi</div>
          <div class="brand-subtitle">Dar es Salaam Events Directory &amp; Michango</div>
        </div>
      </div>

      <nav v-if="isLoggedIn" class="nav-tabs">
        <button class="nav-tab" :class="{ 'is-active': tab === 'bookings' }" @click="tab = 'bookings'">
          Bookings ({{ bookings.length }})
        </button>
        <button v-if="canManageMichango" class="nav-tab" :class="{ 'is-active': tab === 'michango' }" @click="tab = 'michango'">
          My Event Hub
        </button>
        <button v-if="canManageMichango" class="nav-tab" :class="{ 'is-active': tab === 'invitations' }" @click="tab = 'invitations'">
          E-Invitations
        </button>
        <button v-if="canManageVendors" class="nav-tab" :class="{ 'is-active': tab === 'vendorPortal' }" @click="tab = 'vendorPortal'">
          {{ user.role === 'admin' ? `Moderation (${pendingVendorCount})` : 'Vendor Portal' }}
        </button>
      </nav>

      <div class="topbar-actions">
        <template v-if="isLoggedIn">
          <span class="user-pill">{{ user.full_name }} <strong>({{ user.role }})</strong></span>
          <button class="btn btn-ghost btn-sm" @click="logout">Sign Out</button>
        </template>
        <button v-else class="btn btn-gold" @click="modals.auth = true">Sign In / Register</button>
      </div>
    </div>
  </header>

  <main class="container">
    <!-- VENDORS & HALLS TAB -->
    <section v-if="tab === 'vendors'" class="stack-lg">
      <div class="hero">
        <div>
          <span class="eyebrow">DAR ES SALAAM EVENTS MARKETPLACE</span>
          <h1>Plan Any Event Across Dar es Salaam — All in One Place</h1>
          <p class="hero-sub">
            Book verified Social Halls, MCs, Catering, Transport, Decor, Photography, Cakes, Attire &amp; Maids, and E-Card Designers for Weddings, Birthdays, Graduations, Send-offs, Corporate &amp; Family Events in Tsh.
          </p>
        </div>
        <div class="hero-stats" v-if="overview">
          <div class="stat-box"><strong>{{ overview.total_vendors }}</strong><span>Verified Services</span></div>
          <div class="stat-box"><strong>9</strong><span>Categories</span></div>
          <div class="stat-box"><strong>{{ (overview.areas || []).length }}</strong><span>Dar Places</span></div>
        </div>
      </div>

      <!-- 9 Category Pills -->
      <div class="category-bar">
        <button
          v-for="cat in CATEGORIES"
          :key="cat.key"
          class="cat-chip"
          :class="{ 'is-active': filters.category === cat.key }"
          @click="filters.category = cat.key; loadVendors()"
        >
          <span>{{ cat.icon }}</span>
          <span>{{ cat.label }}</span>
        </button>
      </div>

      <!-- Filter Row -->
      <div class="filter-bar card">
        <input
          v-model="filters.q"
          class="input"
          placeholder="Search hall, MC, catering, maids, e-cards, or place (e.g. Mikocheni, Masaki, Sinza, Kigamboni)..."
          @input="loadVendors"
        />
        <select v-model="filters.area" class="input input-sm" @change="loadVendors">
          <option value="all">All Places in Dar es Salaam</option>
          <option v-for="a in overview?.areas || []" :key="a" :value="a">{{ a }}</option>
        </select>
        <input
          v-model="filters.maxPrice"
          type="number"
          min="0"
          step="50000"
          class="input input-sm"
          placeholder="Max price (Tsh)"
          @input="loadVendors"
        />
      </div>

      <!-- Vendor Grid -->
      <div v-if="!vendors.length" class="card muted">No vendors match your filters. Try clearing your search.</div>
      <div class="vendor-grid">
        <article v-for="v in vendors" :key="v.id" class="vendor-card card">
          <div class="vendor-top">
            <span class="badge badge-cat">{{ v.category_label }}</span>
            <span v-if="v.verified" class="badge badge-ok">✓ Verified</span>
          </div>
          <h3>{{ v.name }}</h3>
          <div class="vendor-meta">
            <span>📍 {{ v.area ? `${v.area}, ` : "" }}{{ v.city }}</span>
            <button type="button" class="link-btn" @click="openVendorReviews(v)">
              ⭐ {{ v.rating.toFixed(1) }} ({{ v.review_count || 0 }} reviews)
            </button>
            <span v-if="v.capacity">👥 Up to {{ v.capacity }} guests</span>
          </div>
          <p class="vendor-desc">{{ v.description }}</p>
          <div class="tag-row">
            <span v-for="tag in v.highlights" :key="tag" class="tag">{{ tag }}</span>
          </div>
          <div class="vendor-footer">
            <div>
              <div class="price">{{ tsh(v.price_tsh) }}</div>
              <div class="muted small">{{ v.price_unit }} · 🔒 Contact unlocks on confirmation</div>
            </div>
            <button class="btn btn-primary btn-sm" @click="openBookingModal(v)">Request Quote</button>
          </div>
        </article>
      </div>
    </section>

    <!-- MICHANGO TAB -->
    <section v-if="tab === 'michango'" class="stack-lg">
      <div class="section-head">
        <div>
          <h1>Michango &amp; Kamati Tracker</h1>
          <p class="muted">Track pledges (Ahadi), M-Pesa / Mixx by YAS / Airtel Money / Bank contributions, and well-wishes.</p>
        </div>
        <div class="row-gap">
          <select v-if="campaigns.length > 1" v-model="selectedCampaignId" class="input input-sm">
            <option v-for="c in campaigns" :key="c.id" :value="c.id">{{ c.title }}</option>
          </select>
          <button v-if="canManageMichango" class="btn btn-primary" @click="modals.newCampaign = true">+ New Event Campaign</button>
          <button v-else class="btn btn-secondary" @click="modals.auth = true">Sign in as Event Host to Create</button>
        </div>
      </div>

      <!-- EVENT BUDGET VS MICHANGO SUMMARY -->
      <div v-if="canManageMichango" class="card">
        <h3>Event Budget vs. Collected Michango</h3>
        <div class="kpi-row" style="margin-top: 0.75rem">
          <div class="kpi-mini"><span>Confirmed Vendor Quotes</span><strong>{{ tsh(weddingBudget.confirmedTotal) }}</strong></div>
          <div class="kpi-mini"><span>Deposits Required</span><strong class="warn">{{ tsh(weddingBudget.depositsTotal) }}</strong></div>
          <div class="kpi-mini"><span>Michango Collected</span><strong class="ok">{{ tsh(weddingBudget.michangoPaid) }}</strong></div>
          <div class="kpi-mini"><span>Still Needed</span><strong :class="weddingBudget.remaining > 0 ? 'warn' : 'ok'">{{ tsh(weddingBudget.remaining) }}</strong></div>
        </div>
      </div>

      <template v-if="activeCampaign">
        <div class="michango-hero card">
          <div class="michango-head">
            <div>
              <span class="eyebrow">{{ activeCampaign.event_date }} · {{ activeCampaign.venue_name || "Tanzania" }}</span>
              <h2>{{ activeCampaign.title }}</h2>
              <p class="muted">{{ activeCampaign.story }}</p>
            </div>
            <div class="row-gap">
              <button class="btn btn-primary" @click="modals.contribute = true">+ Give Mchango / Pledge</button>
              <button v-if="canManageMichango" class="btn btn-gold" @click="openSmsReminderModal(null)">📱 Send SMS Reminders</button>
              <a class="btn btn-secondary" :href="`/api/campaigns/${activeCampaign.id}/export.csv`" download>Export CSV</a>
            </div>
          </div>

          <div class="progress-wrap">
            <div class="progress-labels">
              <strong>Collected: {{ tsh(activeCampaign.total_paid_tsh) }} ({{ activeCampaign.progress_pct }}%)</strong>
              <span>Target: {{ tsh(activeCampaign.target_amount_tsh) }}</span>
            </div>
            <div class="progress-bar">
              <div class="progress-fill" :style="{ width: activeCampaign.progress_pct + '%' }" />
            </div>
          </div>

          <div class="kpi-row">
            <div class="kpi-mini"><span>Total Paid</span><strong class="ok">{{ tsh(activeCampaign.total_paid_tsh) }}</strong></div>
            <div class="kpi-mini"><span>Total Pledged (Ahadi)</span><strong>{{ tsh(activeCampaign.total_pledged_tsh) }}</strong></div>
            <div class="kpi-mini"><span>Outstanding Balance</span><strong class="warn">{{ tsh(activeCampaign.outstanding_pledges_tsh) }}</strong></div>
            <div class="kpi-mini"><span>Contributors</span><strong>{{ activeCampaign.contributor_count }}</strong></div>
          </div>

          <div class="rails-grid">
            <div v-if="activeCampaign.mpesa_number" class="rail-card"><strong>M-Pesa</strong><span>{{ activeCampaign.mpesa_number }}</span></div>
            <div v-if="activeCampaign.mixx_number" class="rail-card"><strong>Mixx by YAS</strong><span>{{ activeCampaign.mixx_number }}</span></div>
            <div v-if="activeCampaign.airtel_number" class="rail-card"><strong>Airtel Money</strong><span>{{ activeCampaign.airtel_number }}</span></div>
            <div v-if="activeCampaign.bank_details" class="rail-card"><strong>Bank (CRDB / NMB)</strong><span>{{ activeCampaign.bank_details }}</span></div>
          </div>

          <div v-if="activeCampaign.kamati_chair || activeCampaign.kamati_treasurer" class="muted small">
            <strong>Kamati:</strong>
            <span v-if="activeCampaign.kamati_chair">Mwenyekiti: {{ activeCampaign.kamati_chair }}</span>
            <span v-if="activeCampaign.kamati_treasurer"> · Mweka Hazina: {{ activeCampaign.kamati_treasurer }}</span>
          </div>
        </div>

        <article class="card">
          <h3>Contributors Ledger &amp; Wish Wall</h3>
          <div class="table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>Contributor</th>
                  <th>Channel / Ref</th>
                  <th class="num">Pledged</th>
                  <th class="num">Paid</th>
                  <th class="num">Balance</th>
                  <th>Status</th>
                  <th>Wish Message</th>
                  <th v-if="canManageMichango">Action</th>
                </tr>
              </thead>
              <tbody>
                <tr v-if="!activeCampaign.contributions.length">
                  <td colspan="8" class="muted">No contributions yet. Be the first to contribute!</td>
                </tr>
                <tr v-for="c in activeCampaign.contributions" :key="c.id">
                  <td>
                    <strong>{{ c.contributor_name }}</strong>
                    <div class="muted small">{{ c.contributor_phone }}</div>
                  </td>
                  <td>
                    {{ c.payment_channel }}
                    <div v-if="c.reference_code" class="muted small">Ref: {{ c.reference_code }}</div>
                  </td>
                  <td class="num">{{ tsh(c.pledged_tsh) }}</td>
                  <td class="num"><strong>{{ tsh(c.paid_tsh) }}</strong></td>
                  <td class="num">{{ tsh(c.balance_tsh) }}</td>
                  <td>
                    <span class="badge" :class="c.status === 'PAID' ? 'badge-ok' : c.status === 'PARTIAL' ? 'badge-warn' : 'badge-neutral'">
                      {{ c.status }}
                    </span>
                  </td>
                  <td class="small">{{ c.wish_message || "—" }}</td>
                  <td v-if="canManageMichango">
                    <div v-if="c.balance_tsh > 0" class="row-gap">
                      <button class="btn btn-secondary btn-sm" @click="openRecordPayment(c)">+ Payment</button>
                      <button class="btn btn-ghost btn-sm" @click="openSmsReminderModal(c)">📱 Remind</button>
                    </div>
                    <span v-else class="muted small">Settled</span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </article>

        <!-- SMS DELIVERY LOGS -->
        <article class="card">
          <h3>SMS Reminders &amp; Broadcast Delivery Log ({{ smsLogs.length }})</h3>
          <div class="table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>Type</th>
                  <th>Recipient</th>
                  <th>Message</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                <tr v-if="!smsLogs.length">
                  <td colspan="4" class="muted">No SMS reminders or invitation broadcasts sent yet.</td>
                </tr>
                <tr v-for="l in smsLogs" :key="l.id">
                  <td><span class="badge badge-neutral">{{ l.sms_type === 'MICHANGO_REMINDER' ? 'Michango SMS' : 'E-Card SMS' }}</span></td>
                  <td>
                    <strong>{{ l.recipient_name }}</strong>
                    <div class="muted small">{{ l.recipient_phone }}</div>
                  </td>
                  <td class="small">{{ l.message_body }}</td>
                  <td>
                    <span class="badge" :class="l.delivery_status === 'FAILED' ? 'badge-danger' : 'badge-ok'">
                      {{ l.delivery_status }} ({{ l.provider_name }})
                    </span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </article>
      </template>
    </section>

    <!-- ELECTRONIC INVITATION CARDS TAB -->
    <section v-if="tab === 'invitations'" class="stack-lg">
      <div class="section-head">
        <div>
          <h1>Electronic Invitation Cards (Kadi za Mialiko)</h1>
          <p class="muted">Generate personalized event e-cards with QR gate codes, broadcast via SMS &amp; WhatsApp, and track RSVP &amp; check-in.</p>
        </div>
        <div class="row-gap">
          <select v-if="campaigns.length > 1" v-model="selectedCampaignId" class="input input-sm">
            <option v-for="c in campaigns" :key="c.id" :value="c.id">{{ c.title }}</option>
          </select>
          <button v-if="canManageMichango" class="btn btn-primary" @click="modals.addInvite = true">+ Add Guest / Bulk Import</button>
          <button v-if="canManageMichango" class="btn btn-gold" @click="modals.broadcastInvite = true">📣 Broadcast E-Cards (SMS)</button>
          <button v-else class="btn btn-secondary" @click="modals.auth = true">Sign in as Event Host to Manage</button>
        </div>
      </div>

      <div class="kpi-row">
        <div class="kpi-mini"><span>Total Cards</span><strong>{{ inviteSummary.total_cards }}</strong></div>
        <div class="kpi-mini"><span>Total Seats</span><strong>{{ inviteSummary.total_seats }}</strong></div>
        <div class="kpi-mini"><span>SMS Broadcasted</span><strong class="ok">{{ inviteSummary.sent_count }}</strong></div>
        <div class="kpi-mini"><span>RSVP Accepted</span><strong class="ok">{{ inviteSummary.accepted_count }}</strong></div>
        <div class="kpi-mini"><span>Checked In (Getini)</span><strong class="warn">{{ inviteSummary.checked_in_count }}</strong></div>
      </div>

      <article class="card">
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Guest</th>
                <th>Card &amp; Code</th>
                <th>Table</th>
                <th>Broadcast</th>
                <th>RSVP / Gate</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="!invitations.length">
                <td colspan="6" class="muted">No electronic invitations created yet.</td>
              </tr>
              <tr v-for="inv in invitations" :key="inv.id">
                <td>
                  <strong>{{ inv.guest_name }}</strong>
                  <div class="muted small">{{ inv.guest_phone }}</div>
                </td>
                <td>
                  <span class="badge badge-cat">{{ inv.card_type }} ({{ inv.seat_count }})</span>
                  <div class="muted small"><code>{{ inv.invite_code }}</code></div>
                </td>
                <td>{{ inv.table_label || "—" }}</td>
                <td>
                  <span class="badge" :class="inv.invite_sent ? 'badge-ok' : 'badge-warn'">
                    {{ inv.invite_sent ? "Sent" : "Not Sent" }}
                  </span>
                </td>
                <td>
                  <span class="badge" :class="inv.checked_in ? 'badge-ok' : inv.rsvp_status === 'ACCEPTED' ? 'badge-ok' : inv.rsvp_status === 'DECLINED' ? 'badge-danger' : 'badge-neutral'">
                    {{ inv.checked_in ? "✓ Checked In" : inv.rsvp_status }}
                  </span>
                </td>
                <td>
                  <div class="row-gap">
                    <button class="btn btn-primary btn-sm" @click="activeCard = inv">Preview Card</button>
                    <a :href="whatsappInviteUrl(inv)" target="_blank" rel="noopener" class="btn btn-secondary btn-sm">WhatsApp</a>
                    <button v-if="canManageMichango" class="btn btn-secondary btn-sm" @click="broadcastInvites(inv.id)">SMS</button>
                    <button v-if="canManageMichango" class="btn btn-ghost btn-sm" @click="handleCheckIn(inv, !inv.checked_in)">
                      {{ inv.checked_in ? "Undo Gate" : "Check In" }}
                    </button>
                    <button v-if="canManageMichango" class="btn btn-danger btn-sm" @click="deleteInvitation(inv)">Delete</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </article>
    </section>

    <!-- BOOKINGS TAB -->
    <section v-if="tab === 'bookings' && isLoggedIn" class="stack-lg">
      <div class="section-head">
        <div>
          <h1>Booking &amp; Quote Requests</h1>
          <p class="muted">Vendor direct Call &amp; WhatsApp contact unlocks automatically once your request is confirmed.</p>
        </div>
      </div>

      <article class="card">
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Ref &amp; Vendor</th>
                <th>Customer</th>
                <th>Event</th>
                <th class="num">Quote / Deposit</th>
                <th>Status &amp; Contact</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="!bookings.length">
                <td colspan="6" class="muted">No booking requests yet. Click the Tufurahi logo to browse vendors and request a quote.</td>
              </tr>
              <tr v-for="b in bookings" :key="b.id">
                <td>
                  <code>{{ b.booking_ref }}</code>
                  <div><strong>{{ b.vendor_name }}</strong></div>
                  <div class="muted small">{{ b.vendor_category }} · {{ b.vendor_area || b.vendor_city }}</div>
                </td>
                <td>
                  {{ b.customer_name }}
                  <div class="muted small">{{ b.customer_phone }}</div>
                </td>
                <td>
                  {{ b.event_type }} · {{ b.event_date }}
                  <div v-if="b.guest_count" class="muted small">{{ b.guest_count }} guests</div>
                  <div v-if="b.vendor_reply" class="muted small"><em>"{{ b.vendor_reply }}"</em></div>
                </td>
                <td class="num">
                  <strong>{{ tsh(b.quoted_price_tsh ?? b.budget_tsh) }}</strong>
                  <div v-if="b.deposit_tsh" class="muted small">Deposit: {{ tsh(b.deposit_tsh) }}</div>
                </td>
                <td>
                  <span class="badge" :class="b.status === 'CONFIRMED' ? 'badge-ok' : b.status === 'PENDING' ? 'badge-warn' : 'badge-danger'">
                    {{ b.status }}
                  </span>
                  <div v-if="b.status === 'CONFIRMED' && b.vendor_phone" class="row-gap" style="margin-top: 0.35rem">
                    <a :href="'tel:' + b.vendor_phone" class="btn btn-primary btn-sm">📞 {{ b.vendor_phone }}</a>
                    <a :href="bookingWhatsAppUrl(b)" target="_blank" rel="noopener" class="btn btn-secondary btn-sm">💬 WhatsApp</a>
                  </div>
                  <div v-else-if="b.status === 'PENDING'" class="muted small" style="margin-top: 0.25rem">
                    🔒 Contact unlocks on confirmation
                  </div>
                </td>
                <td>
                  <div class="row-gap">
                    <button v-if="canManageVendors && b.status === 'PENDING'" class="btn btn-primary btn-sm" @click="openConfirmBookingModal(b)">Confirm &amp; Quote</button>
                    <button v-if="canManageVendors && b.status === 'PENDING'" class="btn btn-danger btn-sm" @click="updateBooking(b, 'DECLINED')">Decline</button>
                    <button v-if="!canManageVendors && b.status === 'PENDING'" class="btn btn-ghost btn-sm" @click="updateBooking(b, 'CANCELLED')">Cancel</button>
                    <button v-if="b.status === 'CONFIRMED' && !b.reviewed && !canManageVendors" class="btn btn-gold btn-sm" @click="openReviewModal(b)">⭐ Leave Review</button>
                    <span v-else-if="b.reviewed" class="muted small">✓ Reviewed</span>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </article>
    </section>

    <!-- VENDOR PORTAL & ADMIN MODERATION TAB -->
    <section v-if="tab === 'vendorPortal' && canManageVendors" class="stack-lg">
      <div class="section-head">
        <div>
          <h1>{{ user.role === 'admin' ? 'Admin Vendor Moderation' : 'Vendor Portal' }}</h1>
          <p class="muted">
            {{ user.role === 'admin' ? 'Approve pending vendor listings before they appear in the public Dar es Salaam marketplace.' : 'New listings appear publicly once verified by Admin.' }}
          </p>
        </div>
        <div class="row-gap">
          <button v-if="user.role === 'admin'" class="btn btn-sm" :class="portalFilter === 'pending' ? 'btn-gold' : 'btn-secondary'" @click="portalFilter = portalFilter === 'pending' ? 'all' : 'pending'">
            Pending Approval ({{ pendingVendorCount }})
          </button>
          <button class="btn btn-primary" @click="modals.addVendor = true">+ Add Service Listing</button>
        </div>
      </div>

      <article class="card">
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Business</th>
                <th>Category</th>
                <th>Place</th>
                <th class="num">Price</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="!myVendorListings.length">
                <td colspan="6" class="muted">No listings in this view.</td>
              </tr>
              <tr v-for="v in myVendorListings" :key="v.id">
                <td><strong>{{ v.name }}</strong><div class="muted small">{{ v.phone }}</div></td>
                <td>{{ v.category_label }}</td>
                <td>{{ v.area || v.city }}</td>
                <td class="num">{{ tsh(v.price_tsh) }} <span class="muted small">{{ v.price_unit }}</span></td>
                <td><span class="badge" :class="v.verified ? 'badge-ok' : 'badge-warn'">{{ v.verified ? "Published (Verified)" : "Pending Approval" }}</span></td>
                <td>
                  <div class="row-gap">
                    <button v-if="user.role === 'admin'" class="btn btn-primary btn-sm" @click="toggleVerify(v)">
                      {{ v.verified ? "Unverify" : "Approve & Publish" }}
                    </button>
                    <button class="btn btn-danger btn-sm" @click="deleteVendor(v)">Delete</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </article>
    </section>
  </main>

  <!-- AUTH MODAL -->
  <div v-if="modals.auth" class="modal">
    <div class="modal-backdrop" @click="modals.auth = false" />
    <div class="modal-card modal-sm">
      <div class="modal-header">
        <h2>{{ authMode === "login" ? "Sign In to Tufurahi" : "Create Account" }}</h2>
        <button class="icon-btn" @click="modals.auth = false">&times;</button>
      </div>
      <form class="modal-body" @submit.prevent="submitAuth">
        <div class="field"><label>Username</label><input v-model="authForm.username" class="input" required /></div>
        <template v-if="authMode === 'register'">
          <div class="field"><label>Full Name / Host Name</label><input v-model="authForm.full_name" class="input" required /></div>
          <div class="field"><label>Phone (+255...)</label><input v-model="authForm.phone" class="input" placeholder="+255 7XX XXX XXX" /></div>
          <div class="field">
            <label>Account Type</label>
            <select v-model="authForm.role" class="input">
              <option value="couple">Event Host / Kamati</option>
              <option value="vendor">Event Vendor</option>
            </select>
          </div>
        </template>
        <div class="field"><label>Password</label><input v-model="authForm.password" type="password" class="input" required /></div>
        <p v-if="authForm.error" class="auth-error">{{ authForm.error }}</p>
        <button type="submit" class="btn btn-primary btn-block">{{ authMode === "login" ? "Sign In" : "Create Account" }}</button>
        <button type="button" class="btn btn-ghost btn-sm btn-block" @click="authMode = authMode === 'login' ? 'register' : 'login'">
          {{ authMode === "login" ? "New here? Create an account" : "Already have an account? Sign in" }}
        </button>
        <div v-if="authMode === 'login'" class="demo-row">
          <span class="muted small">Demo accounts:</span>
          <div class="row-gap">
            <button type="button" class="btn btn-secondary btn-sm" @click="quickLogin('couple', 'couple123')">Host / Kamati</button>
            <button type="button" class="btn btn-secondary btn-sm" @click="quickLogin('vendor', 'vendor123')">Vendor</button>
            <button type="button" class="btn btn-secondary btn-sm" @click="quickLogin('admin', 'admin123')">Admin</button>
          </div>
        </div>
      </form>
    </div>
  </div>

  <!-- BOOKING MODAL -->
  <div v-if="modals.booking && bookingVendor" class="modal">
    <div class="modal-backdrop" @click="modals.booking = false" />
    <div class="modal-card">
      <div class="modal-header">
        <h2>Request Quote — {{ bookingVendor.name }}</h2>
        <button class="icon-btn" @click="modals.booking = false">&times;</button>
      </div>
      <form class="modal-body" @submit.prevent="submitBooking">
        <div class="form-grid">
          <div class="field"><label>Your Name *</label><input v-model="bookingForm.customer_name" class="input" required /></div>
          <div class="field"><label>Phone / WhatsApp *</label><input v-model="bookingForm.customer_phone" class="input" required placeholder="+255 7XX XXX XXX" /></div>
          <div class="field"><label>Event Date *</label><input v-model="bookingForm.event_date" type="date" class="input" required /></div>
          <div class="field">
            <label>Event Type</label>
            <select v-model="bookingForm.event_type" class="input">
              <option v-for="et in EVENT_TYPES" :key="et" :value="et">{{ et }}</option>
            </select>
          </div>
          <div class="field"><label>Estimated Guests</label><input v-model.number="bookingForm.guest_count" type="number" min="1" class="input" /></div>
          <div class="field"><label>Budget (Tsh)</label><input v-model.number="bookingForm.budget_tsh" type="number" min="0" class="input" /></div>
          <div class="field span-2"><label>Notes / Requirements</label><textarea v-model="bookingForm.notes" rows="3" class="input" placeholder="Tell the vendor about your venue, theme, or special requests..." /></div>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-ghost" @click="modals.booking = false">Cancel</button>
          <button type="submit" class="btn btn-primary">Send Request</button>
        </div>
      </form>
    </div>
  </div>

  <!-- ADD VENDOR MODAL -->
  <div v-if="modals.addVendor" class="modal">
    <div class="modal-backdrop" @click="modals.addVendor = false" />
    <div class="modal-card">
      <div class="modal-header">
        <h2>Add Event Service</h2>
        <button class="icon-btn" @click="modals.addVendor = false">&times;</button>
      </div>
      <form class="modal-body" @submit.prevent="submitVendor">
        <div class="form-grid">
          <div class="field">
            <label>Category *</label>
            <select v-model="vendorForm.category" class="input">
              <option v-for="c in CATEGORIES.filter((x) => x.key !== 'ALL')" :key="c.key" :value="c.key">{{ c.label }}</option>
            </select>
          </div>
          <div class="field"><label>Business Name *</label><input v-model="vendorForm.name" class="input" required /></div>
          <div class="field"><label>City *</label><input v-model="vendorForm.city" class="input" readonly /></div>
          <div class="field">
            <label>Place / Area in Dar es Salaam *</label>
            <input v-model="vendorForm.area" list="darPlaces" class="input" required placeholder="e.g. Mikocheni, Masaki, Mbagala, Goba" />
            <datalist id="darPlaces">
              <option v-for="a in overview?.areas || []" :key="a" :value="a" />
            </datalist>
          </div>
          <div class="field"><label>Starting Price (Tsh) *</label><input v-model.number="vendorForm.price_tsh" type="number" min="0" class="input" required /></div>
          <div class="field"><label>Price Unit</label><input v-model="vendorForm.price_unit" class="input" placeholder="per event / per plate / per day" /></div>
          <div class="field"><label>Phone / WhatsApp *</label><input v-model="vendorForm.phone" class="input" required placeholder="+255 7XX XXX XXX" /></div>
          <div class="field"><label>Capacity (optional)</label><input v-model.number="vendorForm.capacity" type="number" min="1" class="input" placeholder="e.g. 500" /></div>
          <div class="field span-2"><label>Highlights (comma separated)</label><input v-model="vendorForm.highlights" class="input" placeholder="AC Hall, Parking, Generator" /></div>
          <div class="field span-2"><label>Description</label><textarea v-model="vendorForm.description" rows="3" class="input" /></div>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-ghost" @click="modals.addVendor = false">Cancel</button>
          <button type="submit" class="btn btn-primary">Publish Listing</button>
        </div>
      </form>
    </div>
  </div>

  <!-- NEW CAMPAIGN MODAL -->
  <div v-if="modals.newCampaign" class="modal">
    <div class="modal-backdrop" @click="modals.newCampaign = false" />
    <div class="modal-card">
      <div class="modal-header">
        <h2>New Michango Campaign</h2>
        <button class="icon-btn" @click="modals.newCampaign = false">&times;</button>
      </div>
      <form class="modal-body" @submit.prevent="submitCampaign">
        <div class="form-grid">
          <div class="field span-2"><label>Event / Campaign Title *</label><input v-model="campaignForm.title" class="input" required placeholder="e.g. Graduation ya Neema / Harusi ya Juma & Amina" /></div>
          <div class="field"><label>Host / Celebrant Name(s) *</label><input v-model="campaignForm.couple_names" class="input" required /></div>
          <div class="field"><label>Event Date *</label><input v-model="campaignForm.event_date" type="date" class="input" required /></div>
          <div class="field"><label>Target Goal (Tsh) *</label><input v-model.number="campaignForm.target_amount_tsh" type="number" min="1000" class="input" required /></div>
          <div class="field"><label>Venue</label><input v-model="campaignForm.venue_name" class="input" /></div>
          <div class="field"><label>M-Pesa Number</label><input v-model="campaignForm.mpesa_number" class="input" /></div>
          <div class="field"><label>Mixx by YAS Number</label><input v-model="campaignForm.mixx_number" class="input" /></div>
          <div class="field"><label>Airtel Money Number</label><input v-model="campaignForm.airtel_number" class="input" /></div>
          <div class="field"><label>Bank (CRDB / NMB)</label><input v-model="campaignForm.bank_details" class="input" /></div>
          <div class="field"><label>Mwenyekiti (Chair)</label><input v-model="campaignForm.kamati_chair" class="input" /></div>
          <div class="field"><label>Mweka Hazina (Treasurer)</label><input v-model="campaignForm.kamati_treasurer" class="input" /></div>
          <div class="field span-2"><label>Welcome Message</label><textarea v-model="campaignForm.story" rows="2" class="input" /></div>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-ghost" @click="modals.newCampaign = false">Cancel</button>
          <button type="submit" class="btn btn-primary">Create Campaign</button>
        </div>
      </form>
    </div>
  </div>

  <!-- CONTRIBUTE MODAL -->
  <div v-if="modals.contribute" class="modal">
    <div class="modal-backdrop" @click="modals.contribute = false" />
    <div class="modal-card modal-sm">
      <div class="modal-header">
        <h2>Give Mchango / Pledge (Ahadi)</h2>
        <button class="icon-btn" @click="modals.contribute = false">&times;</button>
      </div>
      <form class="modal-body" @submit.prevent="submitContribution">
        <div class="field"><label>Your Name *</label><input v-model="contribForm.contributor_name" class="input" required /></div>
        <div class="field"><label>Phone</label><input v-model="contribForm.contributor_phone" class="input" placeholder="+255 7XX XXX XXX" /></div>
        <div class="form-grid">
          <div class="field"><label>Pledged (Tsh) *</label><input v-model.number="contribForm.pledged_tsh" type="number" min="1" class="input" required /></div>
          <div class="field"><label>Paid Now (Tsh)</label><input v-model.number="contribForm.paid_tsh" type="number" min="0" class="input" /></div>
        </div>
        <div class="form-grid">
          <div class="field">
            <label>Payment Channel</label>
            <select v-model="contribForm.payment_channel" class="input">
              <option>M-Pesa</option><option>Mixx by YAS</option><option>Airtel Money</option><option>Halopesa</option><option>CRDB</option><option>NMB</option><option>Cash</option><option>Pledge Only</option>
            </select>
          </div>
          <div class="field"><label>Receipt / Ref Code</label><input v-model="contribForm.reference_code" class="input" placeholder="e.g. MP2612..." /></div>
        </div>
        <div class="field"><label>Wish Message (Ujumbe)</label><textarea v-model="contribForm.wish_message" rows="2" class="input" placeholder="Hongereni sana!" /></div>
        <div class="modal-footer">
          <button type="button" class="btn btn-ghost" @click="modals.contribute = false">Cancel</button>
          <button type="submit" class="btn btn-primary">Submit Mchango</button>
        </div>
      </form>
    </div>
  </div>

  <!-- RECORD PAYMENT MODAL -->
  <div v-if="modals.recordPay && payTarget" class="modal">
    <div class="modal-backdrop" @click="modals.recordPay = false" />
    <div class="modal-card modal-sm">
      <div class="modal-header">
        <h2>Record Payment — {{ payTarget.contributor_name }}</h2>
        <button class="icon-btn" @click="modals.recordPay = false">&times;</button>
      </div>
      <form class="modal-body" @submit.prevent="submitRecordPayment">
        <p class="muted small">Remaining balance: <strong>{{ tsh(payTarget.balance_tsh) }}</strong></p>
        <div class="field"><label>Amount Received (Tsh) *</label><input v-model.number="payForm.amount_tsh" type="number" min="1" class="input" required /></div>
        <div class="field">
          <label>Channel</label>
          <select v-model="payForm.payment_channel" class="input">
            <option>M-Pesa</option><option>Mixx by YAS</option><option>Airtel Money</option><option>Halopesa</option><option>CRDB</option><option>NMB</option><option>Cash</option>
          </select>
        </div>
        <div class="field"><label>Reference Code</label><input v-model="payForm.reference_code" class="input" /></div>
        <div class="modal-footer">
          <button type="button" class="btn btn-ghost" @click="modals.recordPay = false">Cancel</button>
          <button type="submit" class="btn btn-primary">Save Payment</button>
        </div>
      </form>
    </div>
  </div>

  <!-- SMS REMINDER MODAL -->
  <div v-if="modals.smsReminder" class="modal">
    <div class="modal-backdrop" @click="modals.smsReminder = false" />
    <div class="modal-card">
      <div class="modal-header">
        <h2>Send Michango SMS Reminders</h2>
        <button class="icon-btn" @click="modals.smsReminder = false">&times;</button>
      </div>
      <form class="modal-body" @submit.prevent="submitSmsReminders">
        <p class="muted small">Recipients: <strong>{{ reminderForm.targetLabel }}</strong></p>
        <div class="field">
          <label>SMS Message Template</label>
          <textarea v-model="reminderForm.template" rows="4" class="input" required />
          <span class="muted small">Placeholders: <code>{name}</code>, <code>{balance}</code>, <code>{paid}</code>, <code>{pledged}</code>, <code>{couple}</code>, <code>{date}</code>, <code>{payment_info}</code></span>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-ghost" @click="modals.smsReminder = false">Cancel</button>
          <button type="submit" class="btn btn-primary">Send SMS Reminder(s)</button>
        </div>
      </form>
    </div>
  </div>

  <!-- ADD / BULK IMPORT INVITATION MODAL -->
  <div v-if="modals.addInvite" class="modal">
    <div class="modal-backdrop" @click="modals.addInvite = false" />
    <div class="modal-card">
      <div class="modal-header">
        <h2>Create Electronic Invitation Card(s)</h2>
        <button class="icon-btn" @click="modals.addInvite = false">&times;</button>
      </div>
      <form class="modal-body" @submit.prevent="submitInvitation">
        <div class="row-gap">
          <button type="button" class="btn btn-sm" :class="inviteMode === 'single' ? 'btn-primary' : 'btn-secondary'" @click="inviteMode = 'single'">Single Guest</button>
          <button type="button" class="btn btn-sm" :class="inviteMode === 'bulk' ? 'btn-primary' : 'btn-secondary'" @click="inviteMode = 'bulk'">Bulk Import</button>
        </div>

        <div v-if="inviteMode === 'single'" class="form-grid">
          <div class="field"><label>Guest Name *</label><input v-model="inviteForm.guest_name" class="input" required /></div>
          <div class="field"><label>Phone (+255...) *</label><input v-model="inviteForm.guest_phone" class="input" required placeholder="+255 7XX XXX XXX" /></div>
          <div class="field">
            <label>Card Type</label>
            <select v-model="inviteForm.card_type" class="input">
              <option>Single</option><option>Double</option><option>VIP</option><option>Kamati</option>
            </select>
          </div>
          <div class="field"><label>Seats</label><input v-model.number="inviteForm.seat_count" type="number" min="1" max="20" class="input" /></div>
          <div class="field"><label>Table Label</label><input v-model="inviteForm.table_label" class="input" placeholder="e.g. VIP Table 2" /></div>
          <div class="field"><label>Dress Code</label><input v-model="inviteForm.dress_code" class="input" /></div>
        </div>

        <div v-else class="field">
          <label>Paste Guests (one per line: Name, Phone, CardType, Seats, Table)</label>
          <textarea
            v-model="inviteForm.bulk_lines"
            rows="5"
            class="input"
            required
            placeholder="Halima Bakari, +255 712 555 666, Double, 2, Table 2&#10;Peter Kimaro, +255 784 777 888, VIP, 2, VIP Table 1"
          />
        </div>

        <div class="modal-footer">
          <button type="button" class="btn btn-ghost" @click="modals.addInvite = false">Cancel</button>
          <button type="submit" class="btn btn-primary">Create E-Card(s)</button>
        </div>
      </form>
    </div>
  </div>

  <!-- BROADCAST INVITATIONS MODAL -->
  <div v-if="modals.broadcastInvite" class="modal">
    <div class="modal-backdrop" @click="modals.broadcastInvite = false" />
    <div class="modal-card modal-sm">
      <div class="modal-header">
        <h2>Broadcast Electronic Invitations</h2>
        <button class="icon-btn" @click="modals.broadcastInvite = false">&times;</button>
      </div>
      <form class="modal-body" @submit.prevent="broadcastInvites(null)">
        <p class="muted small">Each guest will receive an SMS with their personalized e-Card code and link.</p>
        <label class="row-gap small">
          <input v-model="broadcastForm.only_unsent" type="checkbox" />
          <span>Send only to guests who haven't been sent their card yet</span>
        </label>
        <div class="field">
          <label>Optional Note</label>
          <input v-model="broadcastForm.custom_message" class="input" />
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-ghost" @click="modals.broadcastInvite = false">Cancel</button>
          <button type="submit" class="btn btn-gold">📣 Broadcast Now</button>
        </div>
      </form>
    </div>
  </div>

  <!-- CONFIRM QUOTE MODAL (VENDOR) -->
  <div v-if="modals.confirmBooking && confirmTarget" class="modal">
    <div class="modal-backdrop" @click="modals.confirmBooking = false" />
    <div class="modal-card modal-sm">
      <div class="modal-header">
        <h2>Confirm &amp; Send Quote</h2>
        <button class="icon-btn" @click="modals.confirmBooking = false">&times;</button>
      </div>
      <form class="modal-body" @submit.prevent="submitConfirmBooking">
        <p class="muted small">
          Confirming <strong>{{ confirmTarget.booking_ref }}</strong> for <strong>{{ confirmTarget.customer_name }}</strong> ({{ confirmTarget.event_date }}) will unlock your direct Call/WhatsApp contact and send an SMS alert.
        </p>
        <div class="field"><label>Quoted Price (Tsh) *</label><input v-model.number="confirmForm.quoted_price_tsh" type="number" min="0" class="input" required /></div>
        <div class="field"><label>Deposit Required (Tsh)</label><input v-model.number="confirmForm.deposit_tsh" type="number" min="0" class="input" /></div>
        <div class="field"><label>Message to Customer</label><textarea v-model="confirmForm.vendor_reply" rows="3" class="input" /></div>
        <div class="modal-footer">
          <button type="button" class="btn btn-ghost" @click="modals.confirmBooking = false">Cancel</button>
          <button type="submit" class="btn btn-primary">Confirm &amp; Unlock Contact</button>
        </div>
      </form>
    </div>
  </div>

  <!-- LEAVE REVIEW MODAL (COUPLE) -->
  <div v-if="modals.review && reviewTarget" class="modal">
    <div class="modal-backdrop" @click="modals.review = false" />
    <div class="modal-card modal-sm">
      <div class="modal-header">
        <h2>Review {{ reviewTarget.vendor_name }}</h2>
        <button class="icon-btn" @click="modals.review = false">&times;</button>
      </div>
      <form class="modal-body" @submit.prevent="submitReview">
        <div class="field">
          <label>Rating (1 to 5 Stars) *</label>
          <select v-model.number="reviewForm.rating" class="input">
            <option :value="5">⭐⭐⭐⭐⭐ (5 — Excellent)</option>
            <option :value="4">⭐⭐⭐⭐ (4 — Very Good)</option>
            <option :value="3">⭐⭐⭐ (3 — Good)</option>
            <option :value="2">⭐⭐ (2 — Fair)</option>
            <option :value="1">⭐ (1 — Poor)</option>
          </select>
        </div>
        <div class="field"><label>Your Review</label><textarea v-model="reviewForm.comment" rows="3" class="input" placeholder="Share your experience with other couples..." /></div>
        <div class="modal-footer">
          <button type="button" class="btn btn-ghost" @click="modals.review = false">Cancel</button>
          <button type="submit" class="btn btn-primary">Publish Review</button>
        </div>
      </form>
    </div>
  </div>

  <!-- VIEW REVIEWS MODAL -->
  <div v-if="modals.viewReviews && reviewsVendor" class="modal">
    <div class="modal-backdrop" @click="modals.viewReviews = false" />
    <div class="modal-card modal-sm">
      <div class="modal-header">
        <h2>Reviews — {{ reviewsVendor.name }}</h2>
        <button class="icon-btn" @click="modals.viewReviews = false">&times;</button>
      </div>
      <div class="modal-body">
        <p v-if="!vendorReviews.length" class="muted small">No verified reviews yet. Reviews appear after couples complete a confirmed booking.</p>
        <div v-for="r in vendorReviews" :key="r.id" class="review-item">
          <div class="row-gap" style="justify-content: space-between">
            <strong>{{ r.reviewer_name }}</strong>
            <span>{{ "⭐".repeat(r.rating) }}</span>
          </div>
          <p class="small">{{ r.comment || "Verified booking review." }}</p>
        </div>
      </div>
    </div>
  </div>

  <!-- PERSONALIZED E-CARD PREVIEW MODAL -->
  <InviteCardModal
    v-if="activeCard"
    :invitation="activeCard"
    :can-check-in="canManageMichango"
    @close="activeCard = null"
    @rsvp="(s) => handleRsvp(activeCard, s)"
    @checkin="(v) => handleCheckIn(activeCard, v)"
    @copied="(m) => toast(m)"
  />

  <div class="toast-container">
    <div v-for="t in toasts" :key="t.id" class="toast" :class="t.kind">{{ t.message }}</div>
  </div>
</template>
