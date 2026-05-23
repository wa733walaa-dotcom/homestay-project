<template>
  <div class="loader-wrap">
    <div class="loader" aria-label="Loading" />
    <span class="muted" style="margin-left: 0.75rem">{{ message }}</span>
  </div>
</template>

<script setup>
defineProps({
  message: { type: String, default: "Loading…" },
});
</script>
