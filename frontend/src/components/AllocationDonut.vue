<template>
  <section class="panel allocation-panel">
    <div class="section-head">
      <div>
        <div class="eyebrow">Allocation</div>
        <h3>Asset Allocation</h3>
      </div>
    </div>
    <div class="allocation-content">
      <div class="donut-shell" :style="{ background: gradient }">
        <div class="donut-core">
          <strong>{{ totalRatio }}</strong>
          <span>Invested</span>
        </div>
      </div>
      <div class="allocation-list">
        <div v-for="item in items" :key="item.assetType" class="allocation-item">
          <div>
            <strong>{{ item.assetType }}</strong>
            <p>{{ currency(item.value) }}</p>
          </div>
          <span>{{ percent(item.ratio) }}</span>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed } from "vue";

const props = defineProps({
  items: {
    type: Array,
    default: () => []
  }
});

const palette = ["#041627", "#24517f", "#7bb4ff", "#9be2b5", "#ffd7ae"];

const gradient = computed(() => {
  if (!props.items.length) {
    return "conic-gradient(#d9eaff 0 100%)";
  }
  let offset = 0;
  const segments = props.items.map((item, index) => {
    const start = Math.round(offset * 100);
    offset += Number(item.ratio || 0);
    const end = Math.round(offset * 100);
    return `${palette[index % palette.length]} ${start}% ${end}%`;
  });
  return `conic-gradient(${segments.join(", ")})`;
});

const totalRatio = computed(() => {
  const ratio = props.items.reduce((sum, item) => sum + Number(item.ratio || 0), 0);
  return percent(ratio || 0);
});

const currency = (value) =>
  new Intl.NumberFormat("en-US", { style: "currency", currency: "USD", maximumFractionDigits: 2 }).format(value || 0);

const percent = (value) => `${(Number(value || 0) * 100).toFixed(1)}%`;
</script>
