<script setup>
import { computed, onMounted, onUnmounted, ref } from "vue";
import { useRouter } from "vue-router";
import { loadCart, removeFromCart } from "../utils/cart";

const router = useRouter();
const cart = ref({ items: [] });

function refresh() {
  cart.value = loadCart();
}

const total = computed(() =>
  cart.value.items.reduce((s, x) => s + (Number(x.line_total) || 0), 0)
);

function remove(key) {
  removeFromCart(key);
  refresh();
}

onMounted(() => {
  refresh();
  window.addEventListener("hotel-cart-changed", refresh);
});
onUnmounted(() => {
  window.removeEventListener("hotel-cart-changed", refresh);
});

function goCheckout() {
  if (!localStorage.getItem("token")) {
    router.push({ path: "/login", query: { redirect: "/checkout" } });
    return;
  }
  if (!cart.value.items.length) return;
  router.push("/checkout");
}
</script>

<template>
  <div class="page page-narrow">
    <header class="page-head">
      <h1>Cart</h1>
      <p class="muted">Add stays to the cart, check out to create pending orders, then pay to confirm your booking.</p>
    </header>

    <div v-if="!cart.items.length" class="card card-elevated empty-card">
      <p class="muted">Your cart is empty.</p>
      <router-link to="/listings" class="btn">Browse rooms</router-link>
    </div>

    <div v-else class="card card-elevated panel">
      <ul class="lines">
        <li v-for="it in cart.items" :key="it.key" class="line">
          <div class="line-main">
            <router-link :to="'/listings/' + it.listing_id" class="title">{{ it.listing_name }}</router-link>
            <div class="muted small">
              {{ it.check_in }} – {{ it.check_out }} · {{ it.nights }} night(s) · rate {{ it.unit_price }}
            </div>
          </div>
          <div class="line-sum">{{ Number(it.line_total).toFixed(2) }}</div>
          <button type="button" class="btn-text" @click="remove(it.key)">Remove</button>
        </li>
      </ul>
      <div class="foot">
        <div class="total">
          Total <strong>{{ total.toFixed(2) }}</strong>
          <span class="muted small">(dataset currency)</span>
        </div>
        <button type="button" class="btn" @click="goCheckout">Checkout</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page-head h1 {
  font-size: 1.65rem;
}
.empty-card {
  padding: 2rem;
  text-align: center;
}
.empty-card .btn {
  margin-top: 1rem;
  display: inline-block;
}
.panel {
  padding: 0;
  overflow: hidden;
}
.lines {
  list-style: none;
  margin: 0;
  padding: 0;
}
.line {
  display: grid;
  grid-template-columns: 1fr auto auto;
  gap: 0.75rem 1rem;
  align-items: center;
  padding: 1rem 1.25rem;
  border-bottom: 1px solid var(--border);
}
.title {
  font-weight: 700;
  color: var(--text);
  text-decoration: none;
}
.title:hover {
  color: var(--primary);
}
.line-sum {
  font-weight: 800;
  font-variant-numeric: tabular-nums;
}
.btn-text {
  border: none;
  background: none;
  color: var(--primary);
  cursor: pointer;
  font-size: 0.85rem;
  padding: 0.25rem 0.5rem;
}
.btn-text:hover {
  text-decoration: underline;
}
.foot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 1.1rem 1.25rem 1.25rem;
  background: var(--surface-2);
}
.total strong {
  font-size: 1.25rem;
  font-variant-numeric: tabular-nums;
}
@media (max-width: 560px) {
  .line {
    grid-template-columns: 1fr;
  }
}
</style>
