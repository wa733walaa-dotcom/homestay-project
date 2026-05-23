<script setup>
import { nextTick, onMounted, onUnmounted, ref } from "vue";
import client from "../api/client";

const distEl = ref(null);
const priceEl = ref(null);
const scatterEl = ref(null);
const barCityEl = ref(null);
const loading = ref(true);
const err = ref("");
let ch1;
let ch2;
let ch3;
let ch4;

const ecTheme = {
  color: ["#0d9488", "#ea580c", "#0284c7", "#7c3aed", "#16a34a"],
  textStyle: { fontFamily: "inherit", color: "#334155" },
};

onMounted(async () => {
  loading.value = true;
  err.value = "";
  try {
    const [d, p, r] = await Promise.all([
      client.get("/analysis/distribution"),
      client.get("/analysis/price"),
      client.get("/analysis/review"),
    ]);
    const codes = [d.data.code, p.data.code, r.data.code];
    if (codes.some((c) => c === 401)) {
      err.value = "Sign in as admin to view analytics.";
      return;
    }
    if (codes.some((c) => c === 403)) {
      err.value = "Forbidden: analytics is admin-only.";
      return;
    }
    if (d.data.code !== 0 || p.data.code !== 0 || r.data.code !== 0) {
      err.value = "Analytics API returned an error";
      return;
    }

    const dd = d.data.data;
    const pd = p.data.data;
    const rd = r.data.data;
    if (!dd?.by_room_type || !pd?.by_city || !rd?.scatter || !rd?.city_review_sum) {
      err.value = "Analytics data incomplete; re-import the database.";
      return;
    }

    loading.value = false;
    await nextTick();
    if (!distEl.value || !priceEl.value || !scatterEl.value || !barCityEl.value) {
      err.value = "Chart container not ready";
      return;
    }

    const echarts = await import("echarts");
    ch1 = echarts.init(distEl.value, null, { renderer: "canvas" });
    ch1.setOption({
      ...ecTheme,
      title: { text: "Share by room type", left: "center", textStyle: { fontSize: 15, fontWeight: 700 } },
      tooltip: { trigger: "item", formatter: "{b}: {c} ({d}%)" },
      series: [
        {
          type: "pie",
          radius: ["42%", "68%"],
          avoidLabelOverlap: true,
          itemStyle: { borderRadius: 6, borderColor: "#fff", borderWidth: 2 },
          label: { fontSize: 11 },
          data: dd.by_room_type.map((x) => ({ name: x.name, value: x.count })),
        },
      ],
    });

    ch2 = echarts.init(priceEl.value);
    const cities = pd.by_city.slice(0, 12).map((x) => x.city);
    ch2.setOption({
      color: ecTheme.color,
      title: { text: "Avg price by city (Top 12)", left: "center", textStyle: { fontSize: 15, fontWeight: 700 } },
      tooltip: { trigger: "axis" },
      grid: { left: 48, right: 24, bottom: 72, top: 48 },
      xAxis: {
        type: "category",
        data: cities,
        axisLabel: { rotate: 28, fontSize: 10, color: "#64748b" },
        axisLine: { lineStyle: { color: "#e2e8f0" } },
      },
      yAxis: {
        type: "value",
        name: "Avg price",
        splitLine: { lineStyle: { type: "dashed", color: "#e2e8f0" } },
      },
      series: [
        {
          type: "bar",
          data: pd.by_city.slice(0, 12).map((x) => x.avg_price),
          barWidth: "55%",
          itemStyle: { borderRadius: [6, 6, 0, 0] },
        },
      ],
    });

    ch3 = echarts.init(scatterEl.value);
    const sc = rd.scatter;
    ch3.setOption({
      color: ecTheme.color,
      title: { text: "Reviews vs price (sample)", left: "center", textStyle: { fontSize: 15, fontWeight: 700 } },
      tooltip: {
        formatter: (p) => (Array.isArray(p.value) ? `Reviews ${p.value[0]} · Price ${p.value[1]}` : ""),
      },
      grid: { left: 52, right: 24, bottom: 40, top: 48 },
      xAxis: {
        type: "value",
        name: "Reviews",
        splitLine: { lineStyle: { type: "dashed", color: "#e2e8f0" } },
      },
      yAxis: {
        type: "value",
        name: "Price",
        splitLine: { lineStyle: { type: "dashed", color: "#e2e8f0" } },
      },
      series: [
        {
          type: "scatter",
          data: sc.map((x) => [x.reviews_count, x.price]),
          symbolSize: 8,
          itemStyle: { opacity: 0.75 },
        },
      ],
    });

    ch4 = echarts.init(barCityEl.value);
    const topC = rd.city_review_sum.slice(0, 12);
    ch4.setOption({
      color: ecTheme.color,
      title: { text: "Total reviews by city (Top 12)", left: "center", textStyle: { fontSize: 15, fontWeight: 700 } },
      tooltip: { trigger: "axis" },
      grid: { left: 48, right: 24, bottom: 56, top: 48 },
      xAxis: {
        type: "category",
        data: topC.map((x) => x.city),
        axisLabel: { rotate: 24, fontSize: 10, color: "#64748b" },
      },
      yAxis: { type: "value", name: "Reviews", splitLine: { lineStyle: { type: "dashed", color: "#e2e8f0" } } },
      series: [{ type: "bar", data: topC.map((x) => x.total_reviews), barWidth: "50%", itemStyle: { borderRadius: [6, 6, 0, 0] } }],
    });
  } catch {
    err.value = "Charts failed to load. Ensure backend is running and data is imported.";
  } finally {
    loading.value = false;
  }

  window.addEventListener("resize", resize);
});

function resize() {
  ch1?.resize();
  ch2?.resize();
  ch3?.resize();
  ch4?.resize();
}

onUnmounted(() => {
  window.removeEventListener("resize", resize);
  ch1?.dispose();
  ch2?.dispose();
  ch3?.dispose();
  ch4?.dispose();
});
</script>

<template>
  <div class="page page-wide">
    <header class="page-head">
      <h1>Analytics</h1>
      <p class="muted">Distribution, pricing, and review activity (aligned with offline ADS / Pandas themes).</p>
    </header>

    <p v-if="loading" class="card muted" style="text-align: center; padding: 2rem">Loading charts…</p>
    <p v-else-if="err" class="empty">{{ err }}</p>
    <template v-else>
      <div class="chart-grid">
        <div class="chart-card card">
          <div ref="distEl" class="chart" />
        </div>
        <div class="chart-card card">
          <div ref="priceEl" class="chart" />
        </div>
        <div class="chart-card card wide">
          <div ref="scatterEl" class="chart tall" />
        </div>
        <div class="chart-card card wide">
          <div ref="barCityEl" class="chart" />
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.page-head h1 {
  font-size: 1.65rem;
}
.chart-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 1.25rem;
}
@media (max-width: 900px) {
  .chart-grid {
    grid-template-columns: 1fr;
  }
}
.chart-card {
  padding: 0.5rem 0.25rem 0.75rem;
  overflow: hidden;
}
.chart-card.wide {
  grid-column: 1 / -1;
}
.chart {
  width: 100%;
  height: 340px;
}
.chart.tall {
  height: 380px;
}
</style>
