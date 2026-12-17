<script setup>
import { computed } from "vue";
import { t } from "../i18n";

const props = defineProps({
  invitation: { type: Object, required: true },
  canCheckIn: { type: Boolean, default: false },
});

const emit = defineEmits(["close", "rsvp", "checkin", "copied"]);

// Deterministic visual QR-style matrix derived from the unique invite_code for offline printing/display
const qrCells = computed(() => {
  const code = props.invitation.invite_code || "HY-000000";
  const size = 15;
  let seed = 2166136261;
  for (let i = 0; i < code.length; i++) {
    seed ^= code.charCodeAt(i);
    seed = Math.imul(seed, 16777619);
  }
  const cells = [];
  for (let r = 0; r < size; r++) {
    for (let c = 0; c < size; c++) {
      const inTL = r < 5 && c < 5;
      const inTR = r < 5 && c >= size - 5;
      const inBL = r >= size - 5 && c < 5;
      if (inTL || inTR || inBL) {
        const lr = r < 5 ? r : r - (size - 5);
        const lc = c < 5 ? c : c - (size - 5);
        const border = lr === 0 || lr === 4 || lc === 0 || lc === 4;
        const center = lr === 2 && lc === 2;
        cells.push({ r, c, on: border || center });
      } else {
        seed ^= seed << 13;
        seed ^= seed >>> 17;
        seed ^= seed << 5;
        cells.push({ r, c, on: (seed & 1) === 1 });
      }
    }
  }
  return cells;
});

const shareUrl = computed(() => `${window.location.origin}/?invite=${props.invitation.invite_code}`);

const whatsappUrl = computed(() => {
  const i = props.invitation;
  const digits = String(i.guest_phone || "").replace(/[^0-9]/g, "");
  const phone255 = digits.startsWith("0") && digits.length === 10 ? "255" + digits.slice(1) : digits;
  const msg = `KARIBU ${i.guest_name}! Umealikwa kwenye ${i.campaign_title} (${i.event_date}) - ${i.venue_name || "Tanzania"}. Kadi yako (${i.card_type}, viti ${i.seat_count}): ${i.invite_code}. Fungua e-Card: ${shareUrl.value}`;
  return `https://wa.me/${phone255}?text=${encodeURIComponent(msg)}`;
});

async function copyLink() {
  try {
    await navigator.clipboard.writeText(shareUrl.value);
    emit("copied", "E-Card link copied to clipboard!");
  } catch (_) {
    emit("copied", shareUrl.value);
  }
}

function printCard() {
  window.print();
}
</script>

<template>
  <div id="ecardModal" class="modal">
    <div class="modal-backdrop" @click="emit('close')" />
    <div class="modal-card ecard-modal">
      <div class="modal-header">
        <h2>{{ t("ecardHeading") }}</h2>
        <button class="icon-btn" @click="emit('close')">&times;</button>
      </div>

      <div class="modal-body">
        <div class="ecard-frame">
          <div class="ecard-eyebrow">KADI YA MUALIKO · ELECTRONIC INVITATION</div>
          <h2 class="ecard-couple">{{ invitation.couple_names }}</h2>
          <p class="ecard-title">{{ invitation.campaign_title }}</p>

          <div class="ecard-guest-box">
            <span class="ecard-label">{{ t("ecardGuest") }}</span>
            <strong>{{ invitation.guest_name }}</strong>
            <div class="ecard-pills">
              <span class="badge badge-gold">{{ invitation.card_type }}</span>
              <span class="badge badge-neutral">{{ invitation.seat_count }} {{ invitation.seat_count === 1 ? "Seat" : "Seats" }}</span>
              <span v-if="invitation.table_label" class="badge badge-neutral">{{ invitation.table_label }}</span>
            </div>
          </div>

          <div class="ecard-details">
            <div><span>{{ t("ecardDate") }}</span><strong>{{ invitation.event_date }}</strong></div>
            <div><span>{{ t("ecardVenue") }}</span><strong>{{ invitation.venue_name || "Dar es Salaam" }}</strong></div>
            <div><span>{{ t("ecardDress") }}</span><strong>{{ invitation.dress_code || "Formal" }}</strong></div>
          </div>

          <div class="ecard-qr-row">
            <svg viewBox="0 0 15 15" class="ecard-qr" aria-label="Invitation QR Code">
              <rect width="15" height="15" fill="#ffffff" />
              <rect
                v-for="(cell, idx) in qrCells"
                :key="idx"
                :x="cell.c"
                :y="cell.r"
                width="1"
                height="1"
                :fill="cell.on ? '#2c0b16' : 'transparent'"
              />
            </svg>
            <div class="ecard-code-info">
              <span class="ecard-label">{{ t("ecardGatePass") }}</span>
              <code class="ecard-code">{{ invitation.invite_code }}</code>
              <span class="badge" :class="invitation.checked_in ? 'badge-ok' : invitation.rsvp_status === 'ACCEPTED' ? 'badge-ok' : 'badge-warn'">
                {{ invitation.checked_in ? "✓ Checked In at Gate" : `RSVP: ${invitation.rsvp_status}` }}
              </span>
            </div>
          </div>
        </div>

        <div class="ecard-actions">
          <button type="button" class="btn btn-primary btn-sm" @click="emit('rsvp', 'ACCEPTED')">✓ {{ t("acceptRsvp") }}</button>
          <button type="button" class="btn btn-ghost btn-sm" @click="emit('rsvp', 'DECLINED')">{{ t("decline") }}</button>
          <button v-if="canCheckIn" type="button" class="btn btn-secondary btn-sm" @click="emit('checkin', !invitation.checked_in)">
            {{ invitation.checked_in ? t("undoGate") : t("checkIn") }}
          </button>
          <a :href="whatsappUrl" target="_blank" rel="noopener" class="btn btn-secondary btn-sm">WhatsApp</a>
          <button type="button" class="btn btn-secondary btn-sm" @click="copyLink">{{ t("copyLink") }}</button>
          <button type="button" class="btn btn-secondary btn-sm" @click="printCard">{{ t("printCard") }}</button>
        </div>
      </div>
    </div>
  </div>
</template>
