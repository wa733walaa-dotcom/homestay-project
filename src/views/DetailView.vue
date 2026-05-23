<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import client from "../api/client";
import { trackBehavior } from "../api/behavior";
import { addToCart } from "../utils/cart";
import ListingCard from "../components/ListingCard.vue";
import PageLoader from "../components/PageLoader.vue";

const route = useRoute();
const router = useRouter();
const id = computed(() => route.params.id);
const listing = ref(null);
const similar = ref([]);
const loading = ref(true);
const err = ref("");
const imgActive = ref(0);

const tokenPresent = ref(false);
const checkIn = ref("");
const checkOut = ref("");
const bookMsg = ref("");

function refreshTokenFlag() {
  tokenPresent.value = !!localStorage.getItem("token");
}

function addDaysStr(isoDate, days) {
  const d = new Date(`${isoDate}T12:00:00`);
  d.setDate(d.getDate() + days);
  return d.toISOString().slice(0, 10);
}

const todayStr = () => new Date().toISOString().slice(0, 10);

function initBookingDates(L) {
  if (!L) return;
  const mn = L.minimum_nights != null ? Math.max(1, Number(L.minimum_nights)) : 1;
  const start = todayStr();
  checkIn.value = start;
  checkOut.value = addDaysStr(start, mn);
}

const bookNights = computed(() => {
  if (!checkIn.value || !checkOut.value || checkOut.value <= checkIn.value) return 0;
  const a = new Date(`${checkIn.value}T12:00:00`);
  const b = new Date(`${checkOut.value}T12:00:00`);
  return Math.round((b - a) / 86400000);
});

const bookTotalPreview = computed(() => {
  const L = listing.value;
  if (!L || !bookNights.value) return null;
  const unit = Number(L.price);
  if (Number.isNaN(unit)) return null;
  return (unit * bookNights.value).toFixed(2);
});

function addToCartLocal() {
  bookMsg.value = "";
  if (!tokenPresent.value) {
    router.push({ path: "/login", query: { redirect: route.fullPath } });
    return;
  }
  if (!listing.value || !bookNights.value) {
    bookMsg.value = "Please choose valid check-in and check-out dates.";
    return;
  }
  const L = listing.value;
  const unit = Number(L.price);
  if (Number.isNaN(unit)) {
    bookMsg.value = "Invalid price; cannot add to cart.";
    return;
  }
  addToCart({
    listing_id: Number(L.id),
    listing_name: L.name || "Room",
    check_in: checkIn.value,
    check_out: checkOut.value,
    nights: bookNights.value,
    unit_price: unit,
    line_total: Number(bookTotalPreview.value),
  });
  bookMsg.value = "Added to cart. Open the cart to check out and pay.";
}

function formatScore(v) {
  if (v == null || v === "" || Number.isNaN(Number(v))) return "—";
  const n = Number(v);
  return Number.isInteger(n) ? String(n) : n.toFixed(1);
}

function formatDate(iso) {
  if (!iso) return "—";
  const d = new Date(iso);
  return Number.isNaN(d.getTime()) ? iso : d.toLocaleDateString("en-US");
}

const scoreRows = computed(() => {
  const L = listing.value;
  if (!L) return [];
  return [
    { k: "review_scores_rating", label: "Overall rating", suffix: "/100", scale: 100 },
    { k: "review_scores_accuracy", label: "Accuracy", suffix: "/10", scale: 10 },
    { k: "review_scores_cleanliness", label: "Cleanliness", suffix: "/10", scale: 10 },
    { k: "review_scores_checkin", label: "Check-in", suffix: "/10", scale: 10 },
    { k: "review_scores_communication", label: "Communication", suffix: "/10", scale: 10 },
    { k: "review_scores_location", label: "Location", suffix: "/10", scale: 10 },
    { k: "review_scores_value", label: "Value", suffix: "/10", scale: 10 },
  ]
    .map((row) => ({
      label: row.label,
      value: formatScore(L[row.k]),
      suffix: row.suffix,
      raw: L[row.k],
    }))
    .filter((row) => row.raw != null && row.raw !== "");
});

async function load() {
  loading.value = true;
  err.value = "";
  imgActive.value = 0;
  try {
    const { data } = await client.get(`/listings/${id.value}`);
    if (data.code !== 0) {
      err.value = data.message || "Room not found";
      listing.value = null;
    } else {
      listing.value = data.data;
      trackBehavior(Number(data.data.id), "view");
      const s = await client.get(`/recommend/similar/${id.value}`, { params: { top_n: 6 } });
      if (s.data.code === 0) similar.value = s.data.data.items || [];
    }
  } catch {
    err.value = "Failed to load";
  } finally {
    loading.value = false;
  }
}

onMounted(() => {
  refreshTokenFlag();
  window.addEventListener("hotel-auth-changed", refreshTokenFlag);
  load();
});
watch(id, () => load());

watch(
  () => listing.value,
  (L) => {
    if (L) initBookingDates(L);
  },
  { immediate: true }
);

watch(
  () => route.fullPath,
  () => refreshTokenFlag()
);

onUnmounted(() => {
  window.removeEventListener("hotel-auth-changed", refreshTokenFlag);
});

const hue = computed(() => 160 + (Number(id.value) % 60));

const images = computed(() => (listing.value?.images?.length ? listing.value.images : []));

const PLACEHOLDER_SVG =
  "data:image/svg+xml," +
  encodeURIComponent(
    '<svg xmlns="http://www.w3.org/2000/svg" width="960" height="640"><rect fill="#334155" width="100%" height="100%"/><text x="50%" y="50%" fill="#94a3b8" font-size="24" text-anchor="middle" font-family="sans-serif">Image failed to load</text></svg>'
  );

function onImgError(e) {
  if (e.target && e.target.src !== PLACEHOLDER_SVG) {
    e.target.src = PLACEHOLDER_SVG;
  }
}
</script>

<template>
  <div class="page page-wide">
    <PageLoader v-if="loading" />
    <template v-else-if="listing">
      <div class="detail-top">
        <div class="gallery card">
          <div v-if="images.length" class="gallery-main">
            <img
              :src="images[imgActive]?.url"
              :alt="images[imgActive]?.label || 'Room photo'"
              class="gallery-hero"
              loading="lazy"
              @error="onImgError"
            />
            <p v-if="listing.images_note" class="gallery-note muted">{{ listing.images_note }}</p>
          </div>
          <div v-else class="gallery-fallback" :style="{ '--h': hue }">
            <span class="fbig">{{ (listing.name || '?').trim().charAt(0).toUpperCase() }}</span>
            <p class="muted">No photos to preview</p>
          </div>
          <div v-if="images.length > 1" class="gallery-thumbs">
            <button
              v-for="(im, i) in images"
              :key="i"
              type="button"
              class="thumb"
              :class="{ active: i === imgActive }"
              @click="imgActive = i"
            >
              <img :src="im.url" :alt="im.label" loading="lazy" @error="onImgError" />
              <span>{{ im.label }}</span>
            </button>
          </div>
        </div>

        <div class="detail-main card card-elevated">
          <div class="badges">
            <span v-if="listing.room_type" class="tag tag-primary">{{ listing.room_type }}</span>
            <span v-if="listing.property_type" class="tag">{{ listing.property_type }}</span>
            <span v-if="listing.host_is_superhost" class="tag tag-gold">Superhost</span>
            <span class="tag">Reviews {{ listing.reviews_count ?? 0 }}</span>
          </div>
          <h1 class="title">{{ listing.name }}</h1>
          <p class="loc muted">
            <template v-if="listing.city">{{ listing.city }}</template>
            <template v-if="listing.neighbourhood"> · {{ listing.neighbourhood }}</template>
            <template v-if="listing.district"> · {{ listing.district }}</template>
          </p>
          <div class="price-row">
            <span class="price big">{{ listing.price }}</span>
            <span class="muted">/ night (dataset currency)</span>
          </div>

          <div class="book-box">
            <h3 class="book-h">Book this room</h3>
            <p class="muted book-hint">
              Check-in night counts as a stay; check-out day is departure (no stay that night). Min/max nights apply and
              dates must not overlap existing bookings.
            </p>
            <template v-if="tokenPresent">
              <div class="book-fields">
                <div class="field">
                  <label>Check-in</label>
                  <input v-model="checkIn" type="date" :min="todayStr()" />
                </div>
                <div class="field">
                  <label>Check-out</label>
                  <input v-model="checkOut" type="date" :min="checkIn || todayStr()" />
                </div>
              </div>
              <p v-if="bookNights > 0 && bookTotalPreview" class="muted small book-sum">
                {{ bookNights }} night(s) · estimated total {{ bookTotalPreview }} (rate × nights)
              </p>
              <div class="book-actions">
                <button type="button" class="btn book-btn" :disabled="bookNights < 1" @click="addToCartLocal">
                  Add to cart
                </button>
                <router-link v-if="tokenPresent" to="/cart" class="btn btn-ghost book-side">View cart</router-link>
              </div>
              <p v-if="bookMsg" class="book-feedback" :class="{ ok: /cart/i.test(bookMsg) }">{{ bookMsg }}</p>
            </template>
            <p v-else class="muted small">
              <router-link to="/login">Sign in</router-link> to pick dates and add to cart.
            </p>
          </div>

          <dl class="facts facts-grid">
            <div v-if="listing.accommodates != null">
              <dt>Guests</dt>
              <dd>{{ listing.accommodates }}</dd>
            </div>
            <div v-if="listing.bedrooms != null">
              <dt>Bedrooms</dt>
              <dd>{{ listing.bedrooms }}</dd>
            </div>
            <div v-if="listing.minimum_nights != null">
              <dt>Min. nights</dt>
              <dd>{{ listing.minimum_nights }}</dd>
            </div>
            <div v-if="listing.maximum_nights != null">
              <dt>Max. nights</dt>
              <dd>{{ listing.maximum_nights }}</dd>
            </div>
            <div v-if="listing.instant_bookable != null">
              <dt>Instant book</dt>
              <dd>{{ listing.instant_bookable ? 'Yes' : 'Host approval' }}</dd>
            </div>
            <div>
              <dt>Latitude</dt>
              <dd>{{ listing.latitude ?? '—' }}</dd>
            </div>
            <div>
              <dt>Longitude</dt>
              <dd>{{ listing.longitude ?? '—' }}</dd>
            </div>
          </dl>
        </div>
      </div>

      <section v-if="scoreRows.length" class="section card">
        <h2 class="section-h">Review scores</h2>
        <p class="muted section-sub">From original dataset fields (hidden if missing)</p>
        <ul class="score-list">
          <li v-for="row in scoreRows" :key="row.label">
            <span class="slabel">{{ row.label }}</span>
            <span class="sval">{{ row.value }}{{ row.suffix }}</span>
          </li>
        </ul>
      </section>

      <section v-if="listing.amenities_list?.length" class="section card">
        <h2 class="section-h">Amenities</h2>
        <div class="amenities">
          <span v-for="(a, i) in listing.amenities_list" :key="i" class="tag amen-tag">{{ a }}</span>
        </div>
      </section>

      <section class="section card">
        <h2 class="section-h">Guest reviews</h2>
        <p class="muted section-sub">
          The source dataset has no real review text; summaries below are generated from ratings with dates and anonymous
          labels.
        </p>
        <ul v-if="listing.reviews?.length" class="review-list">
          <li v-for="rev in listing.reviews" :key="rev.id" class="review-item">
            <div class="review-head">
              <span class="guest">{{ rev.guest_label }}</span>
              <span class="stars">★ {{ rev.rating }}</span>
              <span class="muted small">{{ formatDate(rev.created_at) }}</span>
            </div>
            <p class="review-body">{{ rev.body }}</p>
          </li>
        </ul>
        <p v-else class="empty tight">No reviews. Import reviews_clean.csv after preprocessing to see entries here.</p>
      </section>

      <div class="section-title">
        <h2>Similar rooms</h2>
        <span class="muted">You may also like</span>
      </div>
      <div v-if="!similar.length" class="empty">No similar listings. Browse the list for more.</div>
      <div v-else class="grid">
        <ListingCard v-for="it in similar" :key="it.id" :listing="it" />
      </div>
    </template>
    <p v-else class="empty">{{ err || 'Room not found' }}</p>
  </div>
</template>

<style scoped>
.detail-top {
  display: grid;
  grid-template-columns: minmax(280px, 1fr) minmax(300px, 420px);
  gap: 1.25rem;
  align-items: start;
  margin-bottom: 1.25rem;
}
@media (max-width: 900px) {
  .detail-top {
    grid-template-columns: 1fr;
  }
}
.gallery {
  padding: 0;
  overflow: hidden;
}
.gallery-main {
  position: relative;
}
.gallery-hero {
  display: block;
  width: 100%;
  height: min(52vw, 360px);
  object-fit: cover;
  background: var(--border);
}
.gallery-note {
  margin: 0;
  padding: 0.5rem 1rem;
  font-size: 0.78rem;
  background: var(--surface-2);
  border-top: 1px solid var(--border);
}
.gallery-fallback {
  min-height: 220px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 2rem;
  background: linear-gradient(
    145deg,
    hsl(var(--h, 170), 42%, 38%) 0%,
    hsl(calc(var(--h, 170) + 20), 48%, 28%) 100%
  );
  color: #fff;
}
.fbig {
  font-size: 3.5rem;
  font-weight: 900;
  opacity: 0.95;
}
.gallery-thumbs {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  padding: 0.65rem 0.75rem 0.85rem;
  border-top: 1px solid var(--border);
}
.thumb {
  border: 2px solid transparent;
  border-radius: 10px;
  padding: 0;
  background: none;
  cursor: pointer;
  text-align: center;
  font-size: 0.7rem;
  color: var(--text-muted);
  max-width: 96px;
}
.thumb.active {
  border-color: var(--primary);
  color: var(--primary);
}
.thumb img {
  display: block;
  width: 88px;
  height: 56px;
  object-fit: cover;
  border-radius: 6px;
  margin-bottom: 0.2rem;
}
.detail-main {
  padding: 1.5rem 1.65rem;
}
.book-box {
  margin-bottom: 1.25rem;
  padding: 1rem 1.1rem;
  border-radius: 12px;
  background: var(--surface-2);
  border: 1px solid var(--border);
}
.book-h {
  font-size: 1.05rem;
  margin: 0 0 0.35rem;
}
.book-hint {
  font-size: 0.82rem;
  margin: 0 0 0.85rem;
  line-height: 1.5;
}
.book-fields {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem 1.25rem;
  margin-bottom: 0.65rem;
}
.book-fields .field {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
}
.book-fields label {
  font-size: 0.78rem;
  font-weight: 600;
  color: var(--text-muted);
}
.book-sum {
  margin: 0 0 0.75rem;
}
.book-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.65rem;
}
.book-btn {
  flex: 1;
  min-width: 140px;
}
.book-side {
  text-decoration: none;
  text-align: center;
  font-size: 0.9rem;
  padding: 0.5rem 1rem;
  border-radius: 10px;
  border: 1px solid var(--border);
  color: var(--text);
  background: transparent;
}
.book-side:hover {
  border-color: var(--primary);
  color: var(--primary);
}
.book-feedback {
  margin: 0.65rem 0 0;
  font-size: 0.88rem;
  color: #b45309;
}
.book-feedback.ok {
  color: #047857;
}
.badges {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
  margin-bottom: 0.75rem;
}
.tag-gold {
  background: linear-gradient(135deg, #fef3c7, #fde68a);
  color: #92400e;
  border: 1px solid #fbbf24;
}
.title {
  font-size: 1.5rem;
  margin-bottom: 0.35rem;
}
.loc {
  margin: 0 0 1rem;
}
.price-row {
  display: flex;
  align-items: baseline;
  gap: 0.5rem;
  margin-bottom: 1.25rem;
}
.price.big {
  font-size: 1.75rem;
}
.facts-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  gap: 1rem;
  margin: 0;
  padding: 1rem 0 0;
  border-top: 1px solid var(--border);
}
.facts dt {
  font-size: 0.75rem;
  font-weight: 600;
  color: var(--text-muted);
  margin: 0 0 0.2rem;
}
.facts dd {
  margin: 0;
  font-weight: 600;
}
.section {
  margin-bottom: 1.25rem;
  padding: 1.25rem 1.4rem;
}
.section-h {
  font-size: 1.15rem;
  margin: 0 0 0.35rem;
}
.section-sub {
  margin: 0 0 1rem;
  font-size: 0.85rem;
}
.score-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 0.65rem 1.25rem;
}
.score-list li {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 0.75rem;
  padding: 0.45rem 0;
  border-bottom: 1px dashed var(--border);
}
.slabel {
  font-size: 0.9rem;
  color: var(--text-muted);
}
.sval {
  font-weight: 700;
  font-size: 0.95rem;
}
.amenities {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
}
.amen-tag {
  font-size: 0.8rem;
}
.review-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 1rem;
}
.review-item {
  padding: 1rem;
  border-radius: 12px;
  background: var(--surface-2);
  border: 1px solid var(--border);
}
.review-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.5rem 1rem;
  margin-bottom: 0.5rem;
}
.guest {
  font-weight: 700;
  font-size: 0.9rem;
}
.stars {
  color: #d97706;
  font-weight: 700;
  font-size: 0.9rem;
}
.small {
  font-size: 0.8rem;
}
.review-body {
  margin: 0;
  font-size: 0.92rem;
  line-height: 1.55;
  color: var(--text);
}
.empty.tight {
  margin: 0;
  font-size: 0.9rem;
}
</style>
