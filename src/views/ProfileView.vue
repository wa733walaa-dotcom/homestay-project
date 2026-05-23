<script setup>
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import client from "../api/client";

const router = useRouter();
const me = ref(null);
const msg = ref("");
const loading = ref(true);
const bookings = ref([]);
const bookingsLoading = ref(false);
const bookingsErr = ref("");
const actionId = ref(null);

function statusLabel(s) {
  if (s === "pending_payment") return "Pending payment";
  if (s === "paid") return "Paid";
  if (s === "cancelled") return "Cancelled";
  if (s === "confirmed") return "Paid";
  return s || "—";
}

function statusClass(s) {
  if (s === "pending_payment") return "pending";
  if (s === "paid" || s === "confirmed") return "paid";
  if (s === "cancelled") return "cancelled";
  return "";
}

async function loadBookings() {
  bookingsLoading.value = true;
  bookingsErr.value = "";
  try {
    const { data } = await client.get("/bookings/me");
    if (data.code === 0) bookings.value = data.data.items || [];
    else bookingsErr.value = data.message || "Could not load orders";
  } catch {
    bookingsErr.value = "Could not load orders";
  } finally {
    bookingsLoading.value = false;
  }
}

async function cancelBooking(id) {
  actionId.value = id;
  try {
    const { data } = await client.post(`/bookings/${id}/cancel`);
    if (data.code !== 0) {
      bookingsErr.value = data.message || "Cancel failed";
      return;
    }
    await loadBookings();
  } catch {
    bookingsErr.value = "Cancel request failed";
  } finally {
    actionId.value = null;
  }
}

function goPay(id) {
  router.push({ path: "/payment", query: { ids: String(id) } });
}

onMounted(async () => {
  if (!localStorage.getItem("token")) {
    router.push("/login");
    return;
  }
  loading.value = true;
  try {
    const { data } = await client.get("/user/me");
    if (data.code === 401) {
      router.push("/login");
      return;
    }
    me.value = data.data;
    localStorage.setItem("isAdmin", data.data?.is_admin ? "1" : "0");
    window.dispatchEvent(new Event("hotel-auth-changed"));
  } catch {
    msg.value = "Could not load profile";
  } finally {
    loading.value = false;
  }

  await loadBookings();
});
</script>

<template>
  <div class="page page-narrow">
    <header class="page-head">
      <h1>Account & orders</h1>
      <p class="muted">View your profile and orders. Pending orders can be paid or cancelled to free dates.</p>
    </header>

    <div v-if="loading" class="card muted">Loading…</div>
    <div v-else class="card card-elevated panel">
      <div v-if="msg" class="feedback">{{ msg }}</div>
      <div v-if="me" class="user-line">
        <span class="avatar">{{ (me.username || "?").charAt(0).toUpperCase() }}</span>
        <div>
          <div class="name">{{ me.username }}</div>
          <div class="muted small">User ID: {{ me.user_id }}</div>
        </div>
      </div>

      <div class="section bookings-section">
        <h2>My orders</h2>
        <p class="muted help">Flow: add to cart → checkout (pending) → pay (demo) → paid orders are confirmed.</p>
        <div v-if="bookingsLoading" class="muted">Loading…</div>
        <p v-else-if="bookingsErr" class="feedback">{{ bookingsErr }}</p>
        <p v-else-if="!bookings.length" class="muted">No orders yet. Browse listings and add to cart.</p>
        <ul v-else class="booking-list">
          <li v-for="b in bookings" :key="b.id" class="booking-item">
            <div class="booking-title">
              <router-link :to="'/listings/' + b.listing_id">{{ b.listing_name || "Room #" + b.listing_id }}</router-link>
            </div>
            <div class="muted small">
              Order #{{ b.id }} · {{ b.check_in }} – {{ b.check_out }} · {{ b.nights }} night(s) · total {{ b.total_price }}
            </div>
            <span class="tag-status" :class="statusClass(b.status)">{{ statusLabel(b.status) }}</span>
            <div v-if="b.status === 'pending_payment'" class="row-actions">
              <button type="button" class="btn-mini primary" @click="goPay(b.id)">Pay</button>
              <button
                type="button"
                class="btn-mini ghost"
                :disabled="actionId === b.id"
                @click="cancelBooking(b.id)"
              >
                {{ actionId === b.id ? "Working…" : "Cancel order" }}
              </button>
            </div>
          </li>
        </ul>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page-head h1 {
  font-size: 1.65rem;
}
.panel {
  padding: 1.5rem 1.5rem 1.75rem;
}
.user-line {
  display: flex;
  align-items: center;
  gap: 1rem;
  padding-bottom: 1.25rem;
  margin-bottom: 1.25rem;
  border-bottom: 1px solid var(--border);
}
.avatar {
  width: 52px;
  height: 52px;
  border-radius: 14px;
  background: var(--primary-soft);
  color: var(--primary-hover);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.35rem;
  font-weight: 800;
}
.name {
  font-weight: 700;
  font-size: 1.1rem;
}
.small {
  font-size: 0.85rem;
}
.section h2 {
  font-size: 1.05rem;
  margin-bottom: 0.5rem;
}
.help {
  font-size: 0.9rem;
  margin: 0 0 1rem;
  line-height: 1.55;
}
.feedback {
  background: #fef2f2;
  color: #b91c1c;
  padding: 0.6rem 0.75rem;
  border-radius: 10px;
  font-size: 0.9rem;
  margin-bottom: 1rem;
}
.bookings-section {
  margin-top: 0.25rem;
  padding-top: 0;
  border-top: none;
}
.booking-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}
.booking-item {
  padding: 0.85rem 1rem;
  padding-bottom: 1rem;
  border-radius: 10px;
  background: var(--surface-2);
  border: 1px solid var(--border);
  position: relative;
}
.booking-title a {
  font-weight: 700;
  color: var(--text);
  text-decoration: none;
}
.booking-title a:hover {
  color: var(--primary);
}
.tag-status {
  position: absolute;
  top: 0.65rem;
  right: 0.75rem;
  font-size: 0.75rem;
  font-weight: 600;
  padding: 0.15rem 0.45rem;
  border-radius: 6px;
}
.tag-status.paid {
  color: #047857;
  background: #d1fae5;
}
.tag-status.pending {
  color: #92400e;
  background: #fef3c7;
}
.tag-status.cancelled {
  color: #57534e;
  background: #e7e5e4;
}
.row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin-top: 0.65rem;
}
.btn-mini {
  padding: 0.35rem 0.75rem;
  font-size: 0.82rem;
  border-radius: 8px;
  border: none;
  cursor: pointer;
  font-weight: 600;
}
.btn-mini.primary {
  background: var(--primary, #0d9488);
  color: #fff;
}
.btn-mini.primary:hover {
  opacity: 0.92;
}
.btn-mini.ghost {
  background: transparent;
  border: 1px solid var(--border);
  color: var(--text-muted);
}
.btn-mini.ghost:hover:not(:disabled) {
  border-color: #b91c1c;
  color: #b91c1c;
}
.btn-mini:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
</style>
