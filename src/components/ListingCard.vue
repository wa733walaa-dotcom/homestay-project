<script setup>
import { computed, ref, watch } from "vue";
import { trackBehavior } from "../api/behavior";

const props = defineProps({
  listing: { type: Object, required: true },
  /** Optional predicted score */
  score: { type: [Number, String], default: null },
});

const imgFailed = ref(false);
watch(
  () => props.listing?.id,
  () => {
    imgFailed.value = false;
  }
);

const coverUrl = computed(() => (props.listing?.cover_image_url || "").trim());

const initial = computed(() => {
  const n = props.listing?.name || "?";
  return n.trim().charAt(0).toUpperCase();
});

const hue = computed(() => {
  const id = Number(props.listing?.id) || 0;
  return 160 + (id % 60);
});

function onNavigateClick() {
  trackBehavior(props.listing.id, "click");
}

function onImgError() {
  imgFailed.value = true;
}
</script>

<template>
  <article class="lc card card-elevated">
    <router-link
      :to="'/listings/' + listing.id"
      class="lc-media"
      :class="{ 'lc-media--photo': coverUrl && !imgFailed }"
      :style="{ '--h': hue }"
      @click="onNavigateClick"
    >
      <img
        v-if="coverUrl"
        v-show="!imgFailed"
        class="lc-img"
        :src="coverUrl"
        alt=""
        loading="lazy"
        @error="onImgError"
      />
      <div v-if="!coverUrl || imgFailed" class="lc-fallback">
        <span class="lc-initial">{{ initial }}</span>
      </div>
      <span class="lc-shine" />
    </router-link>
    <div class="lc-body">
      <router-link :to="'/listings/' + listing.id" class="lc-title" @click="onNavigateClick">
        {{ listing.name }}
      </router-link>
      <p class="lc-loc muted">
        <span v-if="listing.city">{{ listing.city }}</span>
        <span v-if="listing.neighbourhood"> · {{ listing.neighbourhood }}</span>
      </p>
      <div class="lc-meta">
        <span v-if="listing.room_type" class="tag tag-primary">{{ listing.room_type }}</span>
        <span class="muted small">{{ listing.reviews_count ?? 0 }} reviews</span>
      </div>
      <div class="lc-foot">
        <span class="price">{{ listing.price }}</span>
        <span class="muted small">/ night</span>
        <span v-if="score != null && score !== ''" class="score">Pred. {{ score }}</span>
      </div>
    </div>
  </article>
</template>

<style scoped>
.lc {
  padding: 0;
  overflow: hidden;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}
.lc:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow);
}
.lc-media {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 132px;
  overflow: hidden;
  background: linear-gradient(
    135deg,
    hsl(var(--h, 170), 45%, 42%) 0%,
    hsl(calc(var(--h, 170) + 24), 50%, 32%) 100%
  );
  color: #fff;
  text-decoration: none;
}
.lc-media--photo {
  background: #0f172a;
}
.lc-media:hover {
  color: #fff;
  filter: brightness(1.05);
}
.lc-img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  z-index: 0;
}
.lc-fallback {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
}
.lc-initial {
  font-size: 2.5rem;
  font-weight: 800;
  opacity: 0.95;
}
.lc-shine {
  position: absolute;
  inset: 0;
  background: linear-gradient(
    120deg,
    transparent 30%,
    rgba(255, 255, 255, 0.12) 50%,
    transparent 70%
  );
  pointer-events: none;
  z-index: 2;
}
.lc-body {
  padding: 1rem 1.15rem 1.15rem;
}
.lc-title {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  font-weight: 700;
  font-size: 1rem;
  color: var(--text);
  line-height: 1.35;
  min-height: 2.7rem;
}
.lc-title:hover {
  color: var(--primary);
}
.lc-loc {
  margin: 0.35rem 0 0.5rem;
  font-size: 0.85rem;
}
.lc-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 0.35rem;
  margin-bottom: 0.65rem;
}
.lc-foot {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 0.25rem 0.75rem;
}
.small {
  font-size: 0.8rem;
}
.score {
  margin-left: auto;
  font-size: 0.8rem;
  font-weight: 600;
  color: var(--primary);
  background: var(--primary-soft);
  padding: 0.2rem 0.5rem;
  border-radius: 8px;
}
</style>
