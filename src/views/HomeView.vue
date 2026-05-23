<script setup>
import { onMounted, onUnmounted, ref } from "vue";
import client from "../api/client";
import ListingCard from "../components/ListingCard.vue";
import PageLoader from "../components/PageLoader.vue";

const items = ref([]);
const loading = ref(true);
const err = ref("");
const showAnalysisCta = ref(false);

function syncAdminCta() {
  showAnalysisCta.value = localStorage.getItem("isAdmin") === "1";
}

onMounted(async () => {
  syncAdminCta();
  window.addEventListener("hotel-auth-changed", syncAdminCta);
  loading.value = true;
  err.value = "";
  try {
    const { data } = await client.get("/recommend/hot", { params: { top_n: 8 } });
    if (data.code === 0) items.value = data.data.items || [];
    else err.value = data.message || "Failed to load";
  } catch {
    err.value =
      "Cannot reach the server. Start Spring Boot (e.g. mvn spring-boot:run in backend-spring) and ensure data is imported.";
  } finally {
    loading.value = false;
  }
});

onUnmounted(() => {
  window.removeEventListener("hotel-auth-changed", syncAdminCta);
});
</script>

<template>
  <div class="page page-wide">
    <section class="hero card card-elevated">
      <div class="hero-inner">
        <div class="hero-copy">
          <p class="eyebrow">Hotel booking</p>
          <h1>Find and book hotel rooms</h1>
          <p class="lead muted">
            Browse by city, price, and room type. Sign in to book and manage orders. Admins can open analytics dashboards.
          </p>
          <div class="cta">
            <router-link to="/listings" class="btn">Browse rooms</router-link>
            <router-link v-if="showAnalysisCta" to="/analysis" class="btn secondary">Analytics (admin)</router-link>
          </div>
        </div>
        <div class="hero-stats card">
          <div class="stat">
            <span class="stat-val">Search</span>
            <span class="stat-label muted">City · price · room type</span>
          </div>
          <div class="stat">
            <span class="stat-val">ECharts</span>
            <span class="stat-label muted">Distribution · price · popularity</span>
          </div>
          <div class="stat">
            <span class="stat-val">Spring Boot</span>
            <span class="stat-label muted">REST API backend</span>
          </div>
        </div>
      </div>
    </section>

    <div class="section-title">
      <h2>Popular rooms</h2>
      <router-link to="/listings" class="muted link-more">All rooms →</router-link>
    </div>

    <PageLoader v-if="loading" />
    <p v-else-if="err" class="empty">{{ err }}</p>
    <div v-else-if="!items.length" class="empty">No room data. Import the dataset into the database first.</div>
    <div v-else class="grid">
      <ListingCard v-for="it in items" :key="it.id" :listing="it" />
    </div>
  </div>
</template>

<style scoped>
.hero {
  margin-bottom: 0.5rem;
  border: none;
  background: linear-gradient(135deg, #fff 0%, #eff6ff 100%);
}
.hero-inner {
  display: grid;
  grid-template-columns: 1fr minmax(220px, 280px);
  gap: 1.75rem;
  align-items: stretch;
}
@media (max-width: 840px) {
  .hero-inner {
    grid-template-columns: 1fr;
  }
}
.eyebrow {
  font-size: 0.75rem;
  font-weight: 700;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--primary);
  margin: 0 0 0.5rem;
}
.lead {
  margin: 0 0 1.25rem;
  max-width: 36rem;
  font-size: 1rem;
}
.cta {
  display: flex;
  flex-wrap: wrap;
  gap: 0.6rem;
}
.hero-stats {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  justify-content: center;
  background: var(--surface-2);
  border: 1px solid var(--border);
  box-shadow: none;
}
.stat-val {
  display: block;
  font-weight: 800;
  font-size: 1.05rem;
  color: var(--text);
}
.stat-label {
  font-size: 0.8rem;
}
.link-more:hover {
  text-decoration: underline;
}
</style>
