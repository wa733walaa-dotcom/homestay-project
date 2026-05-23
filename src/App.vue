<script setup>
import { computed, onMounted, onUnmounted, ref } from "vue";
import { useRouter, useRoute } from "vue-router";
import { cartItemCount } from "./utils/cart";

const router = useRouter();
const route = useRoute();

const cartCount = ref(0);
function refreshCartCount() {
  cartCount.value = cartItemCount();
}

/** Bump epoch on route/storage so header re-reads localStorage (login state). */
const authEpoch = ref(0);
router.afterEach(() => {
  authEpoch.value++;
  refreshCartCount();
});

function bumpAuthFromStorage() {
  authEpoch.value++;
}

onMounted(() => {
  window.addEventListener("storage", bumpAuthFromStorage);
  window.addEventListener("hotel-auth-changed", bumpAuthFromStorage);
  window.addEventListener("hotel-cart-changed", refreshCartCount);
  bumpAuthFromStorage();
  refreshCartCount();
});
onUnmounted(() => {
  window.removeEventListener("storage", bumpAuthFromStorage);
  window.removeEventListener("hotel-auth-changed", bumpAuthFromStorage);
  window.removeEventListener("hotel-cart-changed", refreshCartCount);
});

const token = computed(() => {
  void authEpoch.value;
  return localStorage.getItem("token");
});
const username = computed(() => {
  void authEpoch.value;
  return localStorage.getItem("username") || "";
});
const isAdmin = computed(() => {
  void authEpoch.value;
  return localStorage.getItem("isAdmin") === "1";
});

const navAll = [
  { to: "/", label: "Home" },
  { to: "/listings", label: "Rooms" },
  { to: "/cart", label: "Cart", needsAuth: true },
  { to: "/admin/listings", label: "Listings admin", adminOnly: true },
  { to: "/analysis", label: "Analytics", adminOnly: true },
];

const nav = computed(() => {
  void authEpoch.value;
  return navAll.filter((item) => {
    if (item.adminOnly && !isAdmin.value) return false;
    if (item.needsAuth && !token.value) return false;
    return true;
  });
});

function logout() {
  localStorage.removeItem("token");
  localStorage.removeItem("username");
  localStorage.removeItem("isAdmin");
  bumpAuthFromStorage();
  router.push("/login");
}
</script>

<template>
  <header class="top">
    <div class="inner page-wide page">
      <router-link to="/" class="brand">
        <span class="brand-icon" aria-hidden="true">⌂</span>
        <span class="brand-text">
          <span class="brand-title">Hotel Booking</span>
          <span class="brand-sub">Browse rooms · Book online · Admin tools</span>
        </span>
      </router-link>
      <nav class="nav" aria-label="Main navigation">
        <router-link
          v-for="item in nav"
          :key="item.to"
          :to="item.to"
          class="nav-link"
          :class="{
            active:
              route.path === item.to ||
              (item.to !== '/' && item.to !== '/admin/listings' && route.path.startsWith(item.to)) ||
              (item.to === '/admin/listings' && route.path.startsWith('/admin')),
          }"
        >
          {{ item.label }}
          <span v-if="item.to === '/cart' && cartCount > 0" class="cart-badge">{{ cartCount > 99 ? "99+" : cartCount }}</span>
        </router-link>
        <router-link v-if="token" to="/profile" class="nav-link" :class="{ active: route.path === '/profile' }">
          Account
        </router-link>
      </nav>
      <div class="actions">
        <span v-if="token" class="user-pill muted" title="Signed in">{{ username || "Signed in" }}</span>
        <router-link v-if="!token" to="/login" class="btn btn-sm ghost light">Sign in</router-link>
        <router-link v-if="!token" to="/register" class="btn btn-sm light">Register</router-link>
        <button v-else type="button" class="btn btn-sm ghost light" @click="logout">Sign out</button>
      </div>
    </div>
  </header>
  <main class="app-main">
    <router-view />
  </main>
  <footer class="foot">
    <div class="page page-wide muted">
      Hotel booking demo · sample data · for learning only
    </div>
  </footer>
</template>

<style scoped>
.top {
  background: var(--header);
  color: #e0f2fe;
  box-shadow: 0 4px 20px rgba(8, 47, 73, 0.35);
  position: sticky;
  top: 0;
  z-index: 50;
}
.inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 0.75rem 1rem;
  padding-top: 0.85rem;
  padding-bottom: 0.85rem;
}
.brand {
  display: flex;
  align-items: center;
  gap: 0.65rem;
  color: #fff;
  text-decoration: none;
}
.brand:hover {
  color: #fff;
  opacity: 0.92;
}
.brand-icon {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.15);
  border-radius: 12px;
  font-size: 1.35rem;
}
.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}
.brand-title {
  font-weight: 800;
  font-size: 1.15rem;
  letter-spacing: 0.06em;
}
.brand-sub {
  font-size: 0.72rem;
  opacity: 0.85;
  font-weight: 500;
}
.nav {
  display: flex;
  flex-wrap: wrap;
  gap: 0.25rem;
  align-items: center;
}
.nav-link {
  padding: 0.45rem 0.85rem;
  border-radius: 999px;
  color: rgba(255, 255, 255, 0.82);
  font-size: 0.9rem;
  font-weight: 500;
  text-decoration: none;
  transition: background 0.15s ease, color 0.15s ease;
}
.nav-link:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.1);
  text-decoration: none;
}
.nav-link.active {
  color: #0c4a6e;
  background: #fff;
  font-weight: 600;
}
.cart-badge {
  display: inline-block;
  min-width: 1.1rem;
  margin-left: 0.25rem;
  padding: 0.05rem 0.35rem;
  border-radius: 999px;
  font-size: 0.68rem;
  font-weight: 800;
  line-height: 1.2;
  background: #f97316;
  color: #fff;
  vertical-align: middle;
}
.nav-link.active .cart-badge {
  background: #ea580c;
  color: #fff;
}
.actions {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}
.user-pill {
  font-size: 0.8rem;
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: rgba(255, 255, 255, 0.75);
}
.btn-sm {
  padding: 0.4rem 0.85rem;
  font-size: 0.85rem;
  border-radius: 999px;
}
.btn.light {
  background: #fff;
  color: #0c4a6e;
}
.btn.light:hover:not(:disabled) {
  background: #f0f9ff;
}
.btn.ghost.light {
  background: transparent;
  color: #fff;
  border: 1px solid rgba(255, 255, 255, 0.35);
}
.btn.ghost.light:hover:not(:disabled) {
  background: rgba(255, 255, 255, 0.12);
  color: #fff;
}
.app-main {
  flex: 1;
  background: var(--bg-accent);
  min-height: 0;
}
.foot {
  padding: 1rem 0 1.5rem;
  font-size: 0.8rem;
  text-align: center;
  background: var(--bg);
  border-top: 1px solid var(--border);
}
@media (max-width: 720px) {
  .inner {
    justify-content: center;
  }
  .nav {
    order: 3;
    width: 100%;
    justify-content: center;
  }
}
</style>
