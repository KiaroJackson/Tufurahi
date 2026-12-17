<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { api, CATEGORIES, EVENT_TYPES, tsh } from "./api";
import { lang, setLang, t } from "./i18n";

const tab = ref("vendors"); // vendors | bookings | vendorPortal
const user = ref(null);
const overview = ref(null);
const vendors = ref([]);
const managedVendors = ref([]);
const portalFilter = ref("all"); // all | pending
const pendingBookingVendor = ref(null);
const bookings = ref([]);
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
});

const confirmTarget = ref(null);
const confirmForm = reactive({ quoted_price_tsh: "", deposit_tsh: "", vendor_reply: "" });

const reviewTarget = ref(null);
const reviewForm = reactive({ rating: 5, comment: "" });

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

const isLoggedIn = computed(() => Boolean(user.value && user.value.id));
const canManageVendors = computed(() => user.value && (user.value.role === "vendor" || user.value.role === "admin"));

const myVendorListings = computed(() => {
  if (portalFilter.value === "pending") {
    return managedVendors.value.filter((v) => !v.verified);
  }
  return managedVendors.value;
});

const pendingVendorCount = computed(() => managedVendors.value.filter((v) => !v.verified).length);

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
  overview.value = await api("/api/overview");
  await loadVendors();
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

onMounted(async () => {
  try {
    const me = await api("/api/auth/me");
    if (me.authenticated) user.value = me.user;
  } catch (_) {}
  await refreshAll();
});
</script>

<template>
  <header class="topbar">
    <div class="topbar-inner">
      <div class="brand" @click="tab = 'vendors'">
        <div class="brand-mark">TF</div>
        <div>
          <div class="brand-title">Tufurahi</div>
          <div class="brand-subtitle">{{ t("brandSub") }}</div>
        </div>
      </div>

      <nav v-if="isLoggedIn" class="nav-tabs">
        <button class="nav-tab" :class="{ 'is-active': tab === 'bookings' }" @click="tab = 'bookings'">
          {{ t("navBookings") }} ({{ bookings.length }})
        </button>
        <button v-if="canManageVendors" class="nav-tab" :class="{ 'is-active': tab === 'vendorPortal' }" @click="tab = 'vendorPortal'">
          {{ user.role === 'admin' ? `${t('navModeration')} (${pendingVendorCount})` : t('navVendorPortal') }}
        </button>
      </nav>

      <div class="topbar-actions">
        <div class="lang-switch" role="group" aria-label="Language">
          <button type="button" class="lang-btn" :class="{ 'is-active': lang === 'en' }" @click="setLang('en')">EN</button>
          <button type="button" class="lang-btn" :class="{ 'is-active': lang === 'sw' }" @click="setLang('sw')">SW</button>
        </div>
        <template v-if="isLoggedIn">
          <span class="user-pill">{{ user.full_name }} <strong>({{ user.role }})</strong></span>
          <button class="btn btn-ghost btn-sm" @click="logout">{{ t("signOut") }}</button>
        </template>
        <button v-else class="btn btn-gold" @click="modals.auth = true">{{ t("signInReg") }}</button>
      </div>
    </div>
  </header>

  <main class="container">
    <!-- VENDORS & HALLS TAB -->
    <section v-if="tab === 'vendors'" class="stack-lg">
      <div class="hero">
        <div>
          <span class="eyebrow">{{ t("heroEyebrow") }}</span>
          <h1>{{ t("heroTitle") }}</h1>
          <p class="hero-sub">{{ t("heroSub") }}</p>
        </div>
        <div class="hero-stats" v-if="overview">
          <div class="stat-box"><strong>{{ overview.total_vendors }}</strong><span>{{ t("statServices") }}</span></div>
          <div class="stat-box"><strong>9</strong><span>{{ t("statCategories") }}</span></div>
          <div class="stat-box"><strong>{{ (overview.areas || []).length }}</strong><span>{{ t("statPlaces") }}</span></div>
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
          <span>{{ t("cat_" + cat.key) }}</span>
        </button>
      </div>

      <!-- Filter Row -->
      <div class="filter-bar card">
        <input
          v-model="filters.q"
          class="input"
          :placeholder="t('searchPlaceholder')"
          @input="loadVendors"
        />
        <select v-model="filters.area" class="input input-sm" @change="loadVendors">
          <option value="all">{{ t("allPlaces") }}</option>
          <option v-for="a in overview?.areas || []" :key="a" :value="a">{{ a }}</option>
        </select>
        <input
          v-model="filters.maxPrice"
          type="number"
          min="0"
          step="50000"
          class="input input-sm"
          :placeholder="t('maxPrice')"
          @input="loadVendors"
        />
      </div>

      <!-- Vendor Grid -->
      <div v-if="!vendors.length" class="card muted">{{ t("noVendors") }}</div>
      <div class="vendor-grid">
        <article v-for="v in vendors" :key="v.id" class="vendor-card card">
          <div class="vendor-top">
            <span class="badge badge-cat">{{ t("cat_" + v.category) }}</span>
            <span v-if="v.verified" class="badge badge-ok">✓ {{ t("verified") }}</span>
          </div>
          <h3>{{ v.name }}</h3>
          <div class="vendor-meta">
            <span>📍 {{ v.area ? `${v.area}, ` : "" }}{{ v.city }}</span>
            <button type="button" class="link-btn" @click="openVendorReviews(v)">
              ⭐ {{ v.rating.toFixed(1) }} ({{ v.review_count || 0 }} {{ t("reviews") }})
            </button>
            <span v-if="v.capacity">👥 {{ t("upToGuests", { n: v.capacity }) }}</span>
          </div>
          <p class="vendor-desc">{{ v.description }}</p>
          <div class="tag-row">
            <span v-for="tag in v.highlights" :key="tag" class="tag">{{ tag }}</span>
          </div>
          <div class="vendor-footer">
            <div>
              <div class="price">{{ tsh(v.price_tsh) }}</div>
              <div class="muted small">{{ v.price_unit }} · 🔒 {{ t("contactLocked") }}</div>
            </div>
            <button class="btn btn-primary btn-sm" @click="openBookingModal(v)">{{ t("requestQuote") }}</button>
          </div>
        </article>
      </div>
    </section>

    <!-- BOOKINGS TAB -->
    <section v-if="tab === 'bookings' && isLoggedIn" class="stack-lg">
      <div class="section-head">
        <div>
          <h1>{{ t("bookingsTitle") }}</h1>
          <p class="muted">{{ t("bookingsSub") }}</p>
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
        <h2>{{ authMode === "login" ? t("signInTitle") : t("createAccTitle") }}</h2>
        <button class="icon-btn" @click="modals.auth = false">&times;</button>
      </div>
      <form class="modal-body" @submit.prevent="submitAuth">
        <div class="field"><label>{{ t("username") }}</label><input v-model="authForm.username" class="input" required /></div>
        <template v-if="authMode === 'register'">
          <div class="field"><label>{{ t("fullName") }}</label><input v-model="authForm.full_name" class="input" required /></div>
          <div class="field"><label>{{ t("phone") }}</label><input v-model="authForm.phone" class="input" placeholder="+255 7XX XXX XXX" /></div>
          <div class="field">
            <label>{{ t("accountType") }}</label>
            <select v-model="authForm.role" class="input">
              <option value="couple">{{ t("roleHost") }}</option>
              <option value="vendor">{{ t("roleVendor") }}</option>
            </select>
          </div>
        </template>
        <div class="field"><label>{{ t("password") }}</label><input v-model="authForm.password" type="password" class="input" required /></div>
        <p v-if="authForm.error" class="auth-error">{{ authForm.error }}</p>
        <button type="submit" class="btn btn-primary btn-block">{{ authMode === "login" ? t("signInBtn") : t("registerBtn") }}</button>
        <button type="button" class="btn btn-ghost btn-sm btn-block" @click="authMode = authMode === 'login' ? 'register' : 'login'">
          {{ authMode === "login" ? t("switchToReg") : t("switchToLogin") }}
        </button>
        <div v-if="authMode === 'login'" class="demo-row">
          <span class="muted small">{{ t("demoAccounts") }}</span>
          <div class="row-gap">
            <button type="button" class="btn btn-secondary btn-sm" @click="quickLogin('couple', 'couple123')">{{ t("roleHost") }}</button>
            <button type="button" class="btn btn-secondary btn-sm" @click="quickLogin('vendor', 'vendor123')">{{ t("roleVendor") }}</button>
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

  <div class="toast-container">
    <div v-for="t in toasts" :key="t.id" class="toast" :class="t.kind">{{ t.message }}</div>
  </div>
</template>
