<template>
  <section class="market-chart-panel">
    <div class="section-head">
      <div>
        <div class="eyebrow">5-Minute Candles</div>
        <h3>{{ ticker }}</h3>
      </div>
      <div class="ticket-meta">
        <div class="mini-chip">{{ latestLabel }}</div>
        <div class="mini-chip soft">{{ fallback ? "Fallback series" : "Live series" }}</div>
      </div>
    </div>
    <svg v-if="candles.length" class="candle-svg" viewBox="0 0 960 360" preserveAspectRatio="none">
      <g>
        <line
          v-for="line in gridLines"
          :key="line"
          x1="56"
          :x2="908"
          :y1="line"
          :y2="line"
          class="candle-grid"
        />
      </g>
      <g v-for="candle in plottedCandles" :key="candle.timestamp">
        <line
          :x1="candle.center"
          :x2="candle.center"
          :y1="candle.highY"
          :y2="candle.lowY"
          :class="['candle-wick', candle.up ? 'up' : 'down']"
        />
        <rect
          :x="candle.x"
          :y="Math.min(candle.openY, candle.closeY)"
          :width="candleWidth"
          :height="Math.max(Math.abs(candle.openY - candle.closeY), 2)"
          :class="['candle-body', candle.up ? 'up' : 'down']"
          rx="3"
        />
      </g>
      <g>
        <text v-for="label in xAxisLabels" :key="label.x" :x="label.x" y="336" class="axis-label">
          {{ label.text }}
        </text>
      </g>
    </svg>
    <div v-else class="market-state">暂无 K 线数据</div>
  </section>
</template>

<script setup>
import { computed } from "vue";

const props = defineProps({
  ticker: {
    type: String,
    default: ""
  },
  candles: {
    type: Array,
    default: () => []
  },
  fallback: {
    type: Boolean,
    default: false
  }
});

const chartTop = 22;
const chartBottom = 304;
const chartLeft = 64;
const chartRight = 900;
const candleWidth = 18;

const values = computed(() => props.candles.flatMap((item) => [Number(item.high || 0), Number(item.low || 0)]));
const maxPrice = computed(() => Math.max(...values.value, 1));
const minPrice = computed(() => Math.min(...values.value, 0));
const priceRange = computed(() => Math.max(maxPrice.value - minPrice.value, 1));

const scaleY = (value) => chartBottom - ((Number(value) - minPrice.value) / priceRange.value) * (chartBottom - chartTop);

const plottedCandles = computed(() => {
  if (!props.candles.length) {
    return [];
  }
  const spacing = (chartRight - chartLeft) / props.candles.length;
  return props.candles.map((item, index) => {
    const center = chartLeft + spacing * index + spacing / 2;
    const open = Number(item.open || 0);
    const close = Number(item.close || 0);
    return {
      timestamp: item.timestamp,
      x: center - candleWidth / 2,
      center,
      up: close >= open,
      openY: scaleY(open),
      closeY: scaleY(close),
      highY: scaleY(item.high),
      lowY: scaleY(item.low)
    };
  });
});

const latestLabel = computed(() => {
  const latest = props.candles[props.candles.length - 1];
  if (!latest?.timestamp) {
    return "Waiting feed";
  }
  return latest.timestamp.slice(11, 16);
});

const gridLines = [40, 105, 170, 235, 300];

const xAxisLabels = computed(() => {
  if (!props.candles.length) {
    return [];
  }
  const points = [0, Math.floor(props.candles.length / 3), Math.floor((props.candles.length * 2) / 3), props.candles.length - 1];
  return points.map((index) => {
    const candle = plottedCandles.value[index];
    const raw = props.candles[index]?.timestamp || "";
    return {
      x: candle?.center || 0,
      text: raw.slice(11, 16)
    };
  });
});
</script>
