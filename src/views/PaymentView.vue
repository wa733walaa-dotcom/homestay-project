<script setup>
import { computed, onMounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import client from "../api/client";

const route = useRoute();
const router = useRouter();

const ids = computed(() => {
  const s = route.query.ids;
  if (!s || typeof s !== "string") return [];
  return s
    .split(",")
    .map((x) => parseInt(x.trim(), 10))
    .filter((n) => !Number.isNaN(n));
});

const loading = ref(true);
const paying = ref(false);
const err = ref("");
const rows = ref([]);

async function load() {
  loading.value = true;
  err.value = "";
  rows.value = [];
  if (!ids.value.length) {
    loading.value = false;
    err.value = "Missing order id. Start from checkout.";
    return;
  }
  try {
    const { data } = await client.get("/bookings/me");
    if (data.code !== 0) {
      err.value = data.message || "Could not load orders";
      return;
    }
    const set = new Set(ids.value);
    rows.value = (data.data?.items || []).filter((b) => set.has(b.id));
    if (rows.value.length !== ids.value.length) {
      err.value = "Some orders are missing or not allowed.";
    }
  } catch {
    err.value = "Failed to load";
  } finally {
    loading.value = false;
  }
}

const total = computed(() => rows.value.reduce((s, b) => s + (Number(b.total_price) || 0), 0));

const allPending = computed(
  () => rows.value.length && rows.value.every((b) => b.status === "pending_payment")
);

function statusLabel(s) {
  if (s === "pending_payment") return "Pending payment";
  if (s === "paid") return "Paid";
  if (s === "cancelled") return "Cancelled";
  return s || "—";
}

onMounted(() => {
  if (!localStorage.getItem("token")) {
    router.push({ path: "/login", query: { redirect: route.fullPath } });
    return;
  }
  load();
});

watch(
  () => route.query.ids,
  () => load()
);

async function pay() {
  if (!allPending.value || paying.value) return;
  paying.value = true;
  err.value = "";
  try {
    const { data } = await client.post("/bookings/pay", { ids: ids.value });
    if (data.code !== 0) {
      err.value = data.message || "Payment failed";
      return;
    }
    router.push("/profile");
  } catch {
    err.value = "Payment request failed";
  } finally {
    paying.value = false;
  }
}
</script>

<template>
  <div class="page page-narrow">
    <header class="page-head">
      <h1>Pay order</h1>
      <p class="muted">Demo: confirm to simulate payment and mark orders as paid.</p>
    </header>

    <div v-if="loading" class="card muted">Loading…</div>
    <div v-else class="card card-elevated panel">
      <p v-if="err" class="feedback">{{ err }}</p>
      <template v-if="rows.length">
        <ul class="lines">
          <li v-for="b in rows" :key="b.id" class="line">
            <div>
              <router-link :to="'/listings/' + b.listing_id" class="title">{{
                b.listing_name || "Room #" + b.listing_id
              }}</router-link>
              <div class="muted small">
                Order #{{ b.id }} · {{ b.check_in }} — {{ b.check_out }} · {{ b.nights }} night(s)
              </div>
              <span class="st" :class="b.status">{{ statusLabel(b.status) }}</span>
            </div>
            <div class="amt">{{ Number(b.total_price).toFixed(2) }}</div>
          </li>
        </ul>
        <div class="sum">
          Total <strong>{{ total.toFixed(2) }}</strong>
        </div>
        <p v-if="rows.length && !allPending" class="muted warn-pay">Order status changed or not pending. Check Account.</p>
        <div class="actions">
          <router-link to="/profile" class="btn btn-ghost">Pay later</router-link>
          <button type="button" class="btn" :disabled="!allPending || paying" @click="pay">
            {{ paying ? "Processing…" : "Simulate payment (confirm)" }}
          </button>
        </div>
      </template>
    </div>
  </div>
</template>

<style scoped>
.page-head h1 {
  font-size: 1.65rem;
}
.panel {
  padding: 1.25rem 1.35rem 1.5rem;
}
.feedback {
  background: #fef2f2;
  color: #b91c1c;
  padding: 0.6rem 0.75rem;
  border-radius: 10px;
  font-size: 0.9rem;
  margin: 0 0 1rem;
}
.lines {
  list-style: none;
  margin: 0 0 1rem;
  padding: 0;
}
.line {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 1rem;
  padding: 0.85rem 0;
  border-bottom: 1px dashed var(--border);
}
.line:last-child {
  border-bottom: none;
}
.title {
  font-weight: 700;
  color: var(--text);
  text-decoration: none;
}
.title:hover {
  color: var(--primary);
}
.amt {
  font-weight: 800;
  font-variant-numeric: tabular-nums;
}
.st {
  display: inline-block;
  margin-top: 0.35rem;
  font-size: 0.72rem;
  font-weight: 600;
  padding: 0.12rem 0.45rem;
  border-radius: 6px;
}
.st.pending_payment {
  background: #fef3c7;
  color: #92400e;
}
.st.paid {
  background: #d1fae5;
  color: #047857;
}
.sum {
  text-align: right;
  margin-bottom: 1.25rem;
}
.sum strong {
  font-size: 1.35rem;
  font-variant-numeric: tabular-nums;
}
.warn-pay {
  margin: 0 0 1rem;
  font-size: 0.9rem;
  color: #b45309;
}
.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
  justify-content: flex-end;
}
.btn-ghost {
  text-decoration: none;
  text-align: center;
  background: transparent;
  border: 1px solid var(--border);
  color: var(--text);
}
</style>
