<script setup>
import { computed, onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import client from "../api/client";
import { clearCart, loadCart } from "../utils/cart";

const router = useRouter();
const cart = ref({ items: [] });
const loading = ref(false);
const err = ref("");

const total = computed(() =>
  cart.value.items.reduce((s, x) => s + (Number(x.line_total) || 0), 0)
);

onMounted(() => {
  if (!localStorage.getItem("token")) {
    router.push({ path: "/login", query: { redirect: "/checkout" } });
    return;
  }
  cart.value = loadCart();
  if (!cart.value.items.length) {
    router.replace("/cart");
  }
});

async function submitOrder() {
  err.value = "";
  if (!cart.value.items.length) return;
  loading.value = true;
  try {
    const items = cart.value.items.map((x) => ({
      listing_id: x.listing_id,
      check_in: x.check_in,
      check_out: x.check_out,
    }));
    const { data } = await client.post("/bookings/batch", { items });
    if (data.code !== 0) {
      err.value = data.message || "Order failed";
      return;
    }
    const rows = data.data?.items || [];
    const ids = rows.map((r) => r.id).filter((id) => id != null);
    clearCart();
    router.push({ path: "/payment", query: { ids: ids.join(",") } });
  } catch {
    err.value = "Request failed. Try again.";
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div class="page page-narrow">
    <header class="page-head">
      <h1>Confirm order</h1>
      <p class="muted">Submitting creates pending orders. Complete mock payment on the next page.</p>
    </header>

    <div class="card card-elevated panel">
      <p v-if="err" class="feedback">{{ err }}</p>
      <ul class="lines">
        <li v-for="it in cart.items" :key="it.key" class="line">
          <div>
            <div class="t">{{ it.listing_name }}</div>
            <div class="muted small">
              {{ it.check_in }} — {{ it.check_out }} · {{ it.nights }} night(s)
            </div>
          </div>
          <div class="amt">{{ Number(it.line_total).toFixed(2) }}</div>
        </li>
      </ul>
      <div class="sum">
        Total due <strong>{{ total.toFixed(2) }}</strong>
      </div>
      <div class="actions">
        <router-link to="/cart" class="btn btn-ghost">Back to cart</router-link>
        <button type="button" class="btn" :disabled="loading || !cart.items.length" @click="submitOrder">
          {{ loading ? "Submitting…" : "Place order" }}
        </button>
      </div>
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
  border: 1px solid var(--border);
  border-radius: 12px;
  overflow: hidden;
}
.line {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 1rem;
  padding: 0.85rem 1rem;
  border-bottom: 1px solid var(--border);
  background: var(--surface-2);
}
.line:last-child {
  border-bottom: none;
}
.t {
  font-weight: 700;
}
.amt {
  font-weight: 800;
  font-variant-numeric: tabular-nums;
}
.sum {
  text-align: right;
  margin-bottom: 1.25rem;
  font-size: 1rem;
}
.sum strong {
  font-size: 1.35rem;
  font-variant-numeric: tabular-nums;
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
.btn-ghost:hover {
  border-color: var(--primary);
  color: var(--primary);
}
</style>
