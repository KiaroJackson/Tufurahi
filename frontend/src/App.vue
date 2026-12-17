<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { api, CATEGORIES, tsh } from "./api";

const tab = ref("vendors"); // vendors | michango | bookings | vendorPortal
const user = ref(null);
const overview = ref(null);
const vendors = ref([]);
const campaigns = ref([]);
const selectedCampaignId = ref(null);
const bookings = ref([]);
const toasts = ref([]);

const filters = reactive({ category: "ALL", city: "all", q: "", maxPrice: "" });

const modals = reactive({
  auth: false,
  booking: false,
  addVendor: false,
  newCampaign: false,
  contribute: false,
  recordPay: false,
});

const authMode = ref("login"); // login | register
const authForm = reactive({ username: "", full_name: "", phone: "", role: "couple", password: "", error: "" });

const bookingVendor = ref(null);
const bookingForm = reactive({
  customer_name: "",
  customer_phone: "",
  event_date: "",
  event_type: "Wedding",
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
  if (!user.value) return [];
  if (user.value.role === "admin") return vendors.value;
  return vendors.value.filter((v) => v.owner_user_id === user.value.id);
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
  if (filters.city && filters.city !== "all") params.set("city", filters.city);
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
  if (isLoggedIn.value) {
    const bRes = await api("/api/bookings");
    bookings.value = bRes.bookings || [];
  } else {
    bookings.value = [];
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
  bookingVendor.value = v;
  Object.assign(bookingForm, {
    customer_name: user.value?.full_name || "",
    customer_phone: user.value?.phone || "",
    event_date: "",
    event_type: "Wedding",
    guest_count: v.capacity ? Math.min(300, v.capacity) : 250,
    budget_tsh: v.price_tsh,
    notes: "",
  });
  modals.booking = true;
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
});
</script>

<template>
  <header class="topbar">
    <div class="topbar-inner">
      <div class="brand" @click="tab = 'vendors'">
        <div class="brand-mark">HY</div>
        <div>
          <div class="brand-title">Harusi Yangu</div>
          <div class="brand-subtitle">Tanzania Wedding Directory &amp; Michango</div>
        </div>
      </div>

      <nav class="nav-tabs">
        <button class="nav-tab" :class="{ 'is-active': tab === 'vendors' }" @click="tab = 'vendors'">Vendors &amp; Halls</button>
        <button class="nav-tab" :class="{ 'is-active': tab === 'michango' }" @click="tab = 'michango'">Michango</button>
        <button v-if="isLoggedIn" class="nav-tab" :class="{ 'is-active': tab === 'bookings' }" @click="tab = 'bookings'">
          Bookings ({{ bookings.length }})
        </button>
        <button v-if="canManageVendors" class="nav-tab" :class="{ 'is-active': tab === 'vendorPortal' }" @click="tab = 'vendorPortal'">
          Vendor Portal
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
          <span class="eyebrow">TANZANIA WEDDING PLANNER</span>
          <h1>Plan Your Dream Wedding with Verified Local Vendors</h1>
          <p class="hero-sub">
            Compare Social Halls, MCs, Catering, Transport Hire, Decor, Photography, Cakes &amp; track your Michango in Tsh.
          </p>
        </div>
        <div class="hero-stats" v-if="overview">
          <div class="stat-box"><strong>{{ overview.total_vendors }}</strong><span>Verified Services</span></div>
          <div class="stat-box"><strong>7</strong><span>Categories</span></div>
          <div class="stat-box"><strong>{{ overview.total_campaigns }}</strong><span>Michango Campaigns</span></div>
        </div>
      </div>

      <!-- 7 Category Pills -->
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
          placeholder="Search hall, MC, catering, area (e.g. Mikocheni, Arusha, drone, biryani)..."
          @input="loadVendors"
        />
        <select v-model="filters.city" class="input input-sm" @change="loadVendors">
          <option value="all">All Cities</option>
          <option v-for="c in overview?.cities || []" :key="c" :value="c">{{ c }}</option>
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
            <span>⭐ {{ v.rating.toFixed(1) }}</span>
            <span v-if="v.capacity">👥 Up to {{ v.capacity }} guests</span>
          </div>
          <p class="vendor-desc">{{ v.description }}</p>
          <div class="tag-row">
            <span v-for="tag in v.highlights" :key="tag" class="tag">{{ tag }}</span>
          </div>
          <div class="vendor-footer">
            <div>
              <div class="price">{{ tsh(v.price_tsh) }}</div>
              <div class="muted small">{{ v.price_unit }} · {{ v.phone }}</div>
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
          <button v-if="canManageMichango" class="btn btn-primary" @click="modals.newCampaign = true">+ New Campaign</button>
          <button v-else class="btn btn-secondary" @click="modals.auth = true">Sign in as Couple to Create</button>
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
                    <button v-if="c.balance_tsh > 0" class="btn btn-secondary btn-sm" @click="openRecordPayment(c)">+ Payment</button>
                    <span v-else class="muted small">Settled</span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </article>
      </template>
    </section>

    <!-- BOOKINGS TAB -->
    <section v-if="tab === 'bookings' && isLoggedIn" class="stack-lg">
      <div class="section-head">
        <div>
          <h1>Booking &amp; Quote Requests</h1>
          <p class="muted">Track your wedding vendor bookings and quote confirmations.</p>
        </div>
      </div>

      <article class="card">
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Vendor</th>
                <th>Customer</th>
                <th>Event</th>
                <th class="num">Budget</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="!bookings.length">
                <td colspan="6" class="muted">No booking requests yet. Browse Vendors &amp; Halls to request a quote.</td>
              </tr>
              <tr v-for="b in bookings" :key="b.id">
                <td>
                  <strong>{{ b.vendor_name }}</strong>
                  <div class="muted small">{{ b.vendor_category }} · {{ b.vendor_city }}</div>
                </td>
                <td>
                  {{ b.customer_name }}
                  <div class="muted small">{{ b.customer_phone }}</div>
                </td>
                <td>
                  {{ b.event_type }} · {{ b.event_date }}
                  <div v-if="b.guest_count" class="muted small">{{ b.guest_count }} guests</div>
                </td>
                <td class="num">{{ tsh(b.budget_tsh) }}</td>
                <td>
                  <span class="badge" :class="b.status === 'CONFIRMED' ? 'badge-ok' : b.status === 'PENDING' ? 'badge-warn' : 'badge-danger'">
                    {{ b.status }}
                  </span>
                </td>
                <td>
                  <div class="row-gap">
                    <button v-if="canManageVendors && b.status === 'PENDING'" class="btn btn-primary btn-sm" @click="updateBooking(b, 'CONFIRMED')">Confirm</button>
                    <button v-if="canManageVendors && b.status === 'PENDING'" class="btn btn-danger btn-sm" @click="updateBooking(b, 'DECLINED')">Decline</button>
                    <button v-if="!canManageVendors && b.status === 'PENDING'" class="btn btn-ghost btn-sm" @click="updateBooking(b, 'CANCELLED')">Cancel</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </article>
    </section>

    <!-- VENDOR PORTAL TAB -->
    <section v-if="tab === 'vendorPortal' && canManageVendors" class="stack-lg">
      <div class="section-head">
        <div>
          <h1>Vendor Portal</h1>
          <p class="muted">List your Social Hall, MC, Catering, Transport, Decor, Photography, or Cake service.</p>
        </div>
        <button class="btn btn-primary" @click="modals.addVendor = true">+ Add Service Listing</button>
      </div>

      <article class="card">
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Business</th>
                <th>Category</th>
                <th>City</th>
                <th class="num">Price</th>
                <th>Verified</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="v in myVendorListings" :key="v.id">
                <td><strong>{{ v.name }}</strong><div class="muted small">{{ v.phone }}</div></td>
                <td>{{ v.category_label }}</td>
                <td>{{ v.city }}</td>
                <td class="num">{{ tsh(v.price_tsh) }} <span class="muted small">{{ v.price_unit }}</span></td>
                <td><span class="badge" :class="v.verified ? 'badge-ok' : 'badge-warn'">{{ v.verified ? "Verified" : "Pending" }}</span></td>
                <td>
                  <div class="row-gap">
                    <button v-if="user.role === 'admin'" class="btn btn-secondary btn-sm" @click="toggleVerify(v)">
                      {{ v.verified ? "Unverify" : "Verify" }}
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
        <h2>{{ authMode === "login" ? "Sign In to Harusi Yangu" : "Create Account" }}</h2>
        <button class="icon-btn" @click="modals.auth = false">&times;</button>
      </div>
      <form class="modal-body" @submit.prevent="submitAuth">
        <div class="field"><label>Username</label><input v-model="authForm.username" class="input" required /></div>
        <template v-if="authMode === 'register'">
          <div class="field"><label>Full Name / Couple Name</label><input v-model="authForm.full_name" class="input" required /></div>
          <div class="field"><label>Phone (+255...)</label><input v-model="authForm.phone" class="input" placeholder="+255 7XX XXX XXX" /></div>
          <div class="field">
            <label>Account Type</label>
            <select v-model="authForm.role" class="input">
              <option value="couple">Couple / Kamati</option>
              <option value="vendor">Wedding Vendor</option>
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
            <button type="button" class="btn btn-secondary btn-sm" @click="quickLogin('couple', 'couple123')">Couple</button>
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
              <option>Wedding</option><option>Send-off</option><option>Kitchen Party</option><option>Nikah</option><option>Engagement</option>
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
        <h2>Add Wedding Service</h2>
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
          <div class="field"><label>City / Region *</label><input v-model="vendorForm.city" class="input" required placeholder="Dar es Salaam" /></div>
          <div class="field"><label>Area / Neighborhood</label><input v-model="vendorForm.area" class="input" placeholder="Mikocheni" /></div>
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
          <div class="field span-2"><label>Campaign Title *</label><input v-model="campaignForm.title" class="input" required placeholder="Harusi ya..." /></div>
          <div class="field"><label>Couple Names *</label><input v-model="campaignForm.couple_names" class="input" required /></div>
          <div class="field"><label>Wedding Date *</label><input v-model="campaignForm.event_date" type="date" class="input" required /></div>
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

  <div class="toast-container">
    <div v-for="t in toasts" :key="t.id" class="toast" :class="t.kind">{{ t.message }}</div>
  </div>
</template>
