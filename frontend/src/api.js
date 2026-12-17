export async function api(path, options = {}) {
  const res = await fetch(path, {
    credentials: "include",
    headers: { "Content-Type": "application/json", ...(options.headers || {}) },
    ...options,
  });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    const err = new Error(data.error || `Request failed (${res.status})`);
    err.status = res.status;
    throw err;
  }
  return data;
}

export function tsh(amount) {
  const num = Number(amount) || 0;
  return `Tsh ${Math.round(num).toLocaleString()}`;
}

export const CATEGORIES = [
  { key: "ALL", label: "All Services", icon: "✨" },
  { key: "SOCIAL_HALL", label: "Social Halls & Venues", icon: "🏛️" },
  { key: "MC", label: "MC & Sound", icon: "🎤" },
  { key: "CATERING", label: "Catering", icon: "🍽️" },
  { key: "TRANSPORT", label: "Transport Hire", icon: "🚘" },
  { key: "DECOR", label: "Decor & Florals", icon: "💐" },
  { key: "PHOTOGRAPHY", label: "Photography", icon: "📸" },
  { key: "CAKES", label: "Event Cakes", icon: "🎂" },
  { key: "MAIDS", label: "Attire, Maids & Glam", icon: "👗" },
  { key: "E_INVITATIONS", label: "E-Invitations & Cards", icon: "💌" },
];

export const EVENT_TYPES = [
  "Wedding (Harusi)",
  "Send-off",
  "Kitchen Party",
  "Birthday Party",
  "Graduation",
  "Corporate Event / Conference",
  "Engagement / Mahari",
  "Nikah / Religious Ceremony",
  "Anniversary / Family Celebration",
  "Baby Shower / Kipaimara",
];
