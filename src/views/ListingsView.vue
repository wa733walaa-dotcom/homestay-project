<script setup>
import { computed, nextTick, onMounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import client from "../api/client";
import ListingCard from "../components/ListingCard.vue";
import PageLoader from "../components/PageLoader.vue";

const route = useRoute();
const router = useRouter();

const items = ref([]);
const total = ref(0);
const page = ref(1);
const pageSize = 12;
const city = ref("");
const q = ref("");
const loading = ref(false);
const err = ref("");
const jumpInput = ref("");
/** Skip duplicate fetch when we initiated router.replace */
let syncingRouteQuery = false;

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize)));

function applyRouteQuery() {
  const raw = route.query.page;
  const parsed =
    raw != null && raw !== ""
      ? parseInt(Array.isArray(raw) ? raw[0] : String(raw), 10)
      : 1;
  page.value = Number.isFinite(parsed) && parsed >= 1 ? parsed : 1;
  const qq = route.query.q;
  q.value = typeof qq === "string" ? qq : "";
  const cc = route.query.city;
  city.value = typeof cc === "string" ? cc : "";
}

function writeRouteQuery() {
  const query = {};
  if (page.value > 1) query.page = String(page.value);
  if (q.value.trim()) query.q = q.value.trim();
  if (city.value.trim()) query.city = city.value.trim();
  syncingRouteQuery = true;
  router.replace({ path: "/listings", query }).finally(() => {
    nextTick(() => {
      syncingRouteQuery = false;
    });
  });
}

async function load() {
  loading.value = true;
  err.value = "";
  try {
    const { data } = await client.get("/listings", {
      params: {
        page: page.value,
        page_size: pageSize,
        city: city.value.trim() || undefined,
        q: q.value.trim() || undefined,
      },
    });
    if (data.code === 0) {
      items.value = data.data.items;
      total.value = data.data.total;
      const max = Math.max(1, Math.ceil(total.value / pageSize));
      if (page.value > max) {
        page.value = max;
        writeRouteQuery();
        await load();
        return;
      }
    } else err.value = data.message || "Failed to load";
  } catch {
    err.value = "Network error or server is down";
  } finally {
    loading.value = false;
  }
}

onMounted(() => {
  applyRouteQuery();
  jumpInput.value = String(page.value);
  load();
});

watch(
  () => route.query,
  () => {
    if (syncingRouteQuery) return;
    applyRouteQuery();
    jumpInput.value = String(page.value);
    load();
  },
  { deep: true }
);

function search() {
  page.value = 1;
  jumpInput.value = "1";
  writeRouteQuery();
  load();
}

function goToPage(n) {
  const max = totalPages.value;
  const clamped = Math.min(max, Math.max(1, Math.floor(n)));
  page.value = clamped;
  jumpInput.value = String(clamped);
  writeRouteQuery();
  load();
}

function submitJump() {
  const n = parseInt(String(jumpInput.value).trim(), 10);
  if (!Number.isFinite(n)) return;
  goToPage(n);
}
</script>

<template>
  <div class="page page-wide">
    <header class="page-head">
      <h1>Hotel rooms</h1>
      <p class="muted">Filter by keyword and city. Data comes from the imported database.</p>
    </header>

    <div class="toolbar card">
      <div class="row">
        <div class="field inline">
          <label>Keyword</label>
          <input v-model="q" placeholder="Search room name" @keyup.enter="search" />
        </div>
        <div class="field inline">
          <label>City</label>
          <input v-model="city" placeholder="e.g. Paris (exact match)" @keyup.enter="search" />
        </div>
        <button class="btn" type="button" :disabled="loading" @click="search">Search</button>
        <button class="btn secondary" type="button" :disabled="loading" @click="q = ''; city = ''; search()">Reset</button>
      </div>
      <p class="toolbar-meta muted">
        <strong>{{ total }}</strong> rooms · page {{ page }} / {{ totalPages }}
      </p>
    </div>

    <PageLoader v-if="loading && !items.length" />
    <p v-else-if="err" class="empty">{{ err }}</p>
    <div v-else-if="!items.length" class="empty">No rooms match your filters. Try adjusting them.</div>
    <div v-else class="grid">
      <ListingCard v-for="it in items" :key="it.id" :listing="it" />
    </div>

    <div v-if="items.length" class="pager card">
      <button class="btn secondary" :disabled="page <= 1 || loading" type="button" @click="goToPage(page - 1)">
        Previous
      </button>
      <span class="muted">{{ page }} / {{ totalPages }}</span>
      <button
        class="btn secondary"
        :disabled="page >= totalPages || loading"
        type="button"
        @click="goToPage(page + 1)"
      >
        Next
      </button>
      <div class="pager-jump field inline">
        <label for="listing-page-jump">Go to</label>
        <input
          id="listing-page-jump"
          v-model="jumpInput"
          class="pager-jump-input"
          type="number"
          min="1"
          :max="totalPages"
          :disabled="loading"
          @keyup.enter="submitJump"
        />
        <span class="muted small">/ {{ totalPages }}</span>
        <button class="btn secondary" type="button" :disabled="loading" @click="submitJump">OK</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page-head {
  margin-bottom: 1.25rem;
}
.page-head h1 {
  font-size: 1.65rem;
}
.toolbar {
  margin-bottom: 1.5rem;
}
.row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem 1rem;
  align-items: flex-end;
}
.field.inline {
  margin: 0;
  flex: 1;
  min-width: 180px;
}
.field.inline label {
  margin-bottom: 0.25rem;
}
.toolbar-meta {
  margin: 0.85rem 0 0;
  font-size: 0.9rem;
}
.toolbar-meta strong {
  color: var(--text);
}
.pager {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: center;
  gap: 0.75rem 1rem;
  margin-top: 1.5rem;
  padding: 0.85rem 1rem;
}
.pager-jump {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 0.35rem 0.5rem;
  margin: 0;
  min-width: auto;
}
.pager-jump label {
  margin-bottom: 0.25rem;
}
.pager-jump-input {
  width: 4.5rem;
  max-width: 100%;
}
.pager-jump .small {
  margin-bottom: 0.35rem;
}
</style>
