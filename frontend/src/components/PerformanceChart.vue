<template>
  <section class="panel chart-panel">
    <div class="section-head">
      <div>
        <div class="eyebrow">Performance</div>
        <h3>Portfolio Value Trend</h3>
      </div>
      <div class="mini-chip">Last 7 Days</div>
    </div>
    <div class="chart-grid">
      <div v-for="point in points" :key="point.label" class="chart-col">
        <div class="chart-bar-wrap">
          <div class="chart-bar" :style="{ height: `${heightFor(point.value)}%` }"></div>
        </div>
        <span>{{ point.label }}</span>
      </div>
    </div>
  </section>
</template>

<script setup>
const props = defineProps({
  points: {
    type: Array,
    default: () => []
  }
});

const max = () => Math.max(...props.points.map((item) => Number(item.value || 0)), 1);
const heightFor = (value) => Math.round((Number(value || 0) / max()) * 100);
</script>
