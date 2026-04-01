<template>
  <section class="market-chart-panel">
    <div class="section-head market-chart-head">
      <div>
        <div class="eyebrow">Market History</div>
        <h3>{{ ticker }} Price Monitor</h3>
        <p class="chart-subtitle">{{ visibleRangeLabel }}</p>
      </div>
      <div class="ticket-meta">
        <div class="mini-chip">{{ latestLabel }}</div>
        <div class="mini-chip soft">{{ fallback ? "Estimated series" : "Live series" }}</div>
        <div class="mini-chip soft">Refreshed {{ refreshLabel || "--:--:--" }}</div>
      </div>
    </div>
    <div v-if="candles.length" class="market-chart-stage">
      <div class="market-stat-strip">
        <article class="market-stat-card">
          <span>Last</span>
          <strong>{{ price(lastClose) }}</strong>
          <em :class="lastChange >= 0 ? 'positive' : 'negative'">{{ signedPercent(lastChangeRatio) }}</em>
        </article>
        <article class="market-stat-card">
          <span>Visible Range</span>
          <strong>{{ price(sessionLow) }} - {{ price(sessionHigh) }}</strong>
          <em>{{ price(sessionHigh - sessionLow) }}</em>
        </article>
        <article class="market-stat-card">
          <span>Latest Bar</span>
          <strong>O {{ price(lastCandle?.open) }} · C {{ price(lastCandle?.close) }}</strong>
          <em>H {{ price(lastCandle?.high) }} · L {{ price(lastCandle?.low) }}</em>
        </article>
        <article class="market-stat-card">
          <span>Volume</span>
          <strong>{{ volume(totalVisibleVolume) }}</strong>
          <em>{{ visibleCandles.length }} intervals in view</em>
        </article>
      </div>
      <svg class="candle-svg" viewBox="0 0 1120 520" preserveAspectRatio="none">
        <g>
          <line
            v-for="line in priceGridLines"
            :key="`grid-${line.y}`"
            x1="72"
            :x2="1028"
            :y1="line.y"
            :y2="line.y"
            class="candle-grid"
          />
          <text
            v-for="line in priceGridLines"
            :key="`label-${line.y}`"
            x="1040"
            :y="line.y + 4"
            class="axis-label price-axis-label"
          >
            {{ price(line.value) }}
          </text>
        </g>
        <g>
          <line
            v-for="separator in daySeparators"
            :key="separator.x"
            :x1="separator.x"
            :x2="separator.x"
            y1="28"
            y2="470"
            class="session-separator"
          />
        </g>
        <g v-for="bar in plottedCandles" :key="bar.timestamp">
          <rect
            :x="bar.volumeX"
            :y="bar.volumeY"
            :width="volumeBarWidth"
            :height="bar.volumeHeight"
            :class="['volume-bar', bar.up ? 'up' : 'down']"
            rx="2"
          />
          <line
            :x1="bar.center"
            :x2="bar.center"
            :y1="bar.highY"
            :y2="bar.lowY"
            :class="['candle-wick', bar.up ? 'up' : 'down']"
          />
          <rect
            :x="bar.x"
            :y="Math.min(bar.openY, bar.closeY)"
            :width="bar.width"
            :height="Math.max(Math.abs(bar.openY - bar.closeY), 2)"
            :class="['candle-body', bar.up ? 'up' : 'down']"
            rx="3"
          />
        </g>
        <g v-if="lastClose">
          <line x1="72" x2="1028" :y1="lastPriceY" :y2="lastPriceY" class="last-price-line" />
          <text x="1040" :y="lastPriceY - 6" class="last-price-label">{{ price(lastClose) }}</text>
        </g>
        <g>
          <text v-for="label in xAxisLabels" :key="label.x" :x="label.x" y="500" class="axis-label">
            {{ label.text }}
          </text>
        </g>
      </svg>
    </div>
    <div v-else class="market-state">No market data available.</div>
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
  },
  refreshLabel: {
    type: String,
    default: ""
  }
});

const chartLeft = 72;
const chartRight = 1028;
const priceTop = 28;
const priceBottom = 322;
const volumeTop = 356;
const volumeBottom = 470;

const visibleCandles = computed(() => props.candles.slice(-72));
const values = computed(() => visibleCandles.value.flatMap((item) => [Number(item.high || 0), Number(item.low || 0)]));
const maxPrice = computed(() => Math.max(...values.value, 1));
const minPrice = computed(() => Math.min(...values.value, 0));
const priceRange = computed(() => Math.max(maxPrice.value - minPrice.value, 1));
const paddedMaxPrice = computed(() => maxPrice.value + priceRange.value * 0.06);
const paddedMinPrice = computed(() => Math.max(minPrice.value - priceRange.value * 0.06, 0));
const paddedRange = computed(() => Math.max(paddedMaxPrice.value - paddedMinPrice.value, 1));
const maxVolume = computed(() => Math.max(...visibleCandles.value.map((item) => Number(item.volume || 0)), 1));

const scalePriceY = (value) =>
  priceBottom - ((Number(value) - paddedMinPrice.value) / paddedRange.value) * (priceBottom - priceTop);
const scaleVolumeY = (value) =>
  volumeBottom - (Number(value || 0) / maxVolume.value) * (volumeBottom - volumeTop);

const plottedCandles = computed(() => {
  if (!visibleCandles.value.length) {
    return [];
  }
  const spacing = (chartRight - chartLeft) / visibleCandles.value.length;
  const candleWidth = Math.max(Math.min(spacing * 0.62, 14), 5);
  const volumeBarWidth = Math.max(Math.min(spacing * 0.72, 16), 4);
  return visibleCandles.value.map((item, index) => {
    const center = chartLeft + spacing * index + spacing / 2;
    const open = Number(item.open || 0);
    const close = Number(item.close || 0);
    const volumeValue = Number(item.volume || 0);
    const volumeY = scaleVolumeY(volumeValue);
    return {
      timestamp: item.timestamp,
      x: center - candleWidth / 2,
      center,
      width: candleWidth,
      volumeX: center - volumeBarWidth / 2,
      volumeHeight: Math.max(volumeBottom - volumeY, 1),
      volumeY,
      up: close >= open,
      openY: scalePriceY(open),
      closeY: scalePriceY(close),
      highY: scalePriceY(item.high),
      lowY: scalePriceY(item.low)
    };
  });
});

const volumeBarWidth = computed(() => plottedCandles.value[0]?.width || 8);
const lastCandle = computed(() => visibleCandles.value[visibleCandles.value.length - 1] || null);
const firstVisibleCandle = computed(() => visibleCandles.value[0] || null);
const lastClose = computed(() => Number(lastCandle.value?.close || 0));
const sessionHigh = computed(() => Math.max(...visibleCandles.value.map((item) => Number(item.high || 0)), 0));
const sessionLow = computed(() => Math.min(...visibleCandles.value.map((item) => Number(item.low || 0)), sessionHigh.value || 0));
const totalVisibleVolume = computed(() => visibleCandles.value.reduce((sum, item) => sum + Number(item.volume || 0), 0));
const lastChange = computed(() => {
  const open = Number(lastCandle.value?.open || 0);
  return lastClose.value - open;
});
const lastChangeRatio = computed(() => {
  const open = Number(lastCandle.value?.open || 0);
  return open ? lastChange.value / open : 0;
});

const latestLabel = computed(() => {
  const latest = lastCandle.value;
  if (!latest?.timestamp) {
    return "Waiting feed";
  }
  return `${latest.timestamp.slice(5, 16)} UTC`;
});

const lastPriceY = computed(() => scalePriceY(lastClose.value));

const priceGridLines = computed(() => {
  return Array.from({ length: 5 }, (_, index) => {
    const ratio = index / 4;
    const value = paddedMaxPrice.value - paddedRange.value * ratio;
    const y = priceTop + (priceBottom - priceTop) * ratio;
    return { y, value };
  });
});

const daySeparators = computed(() => {
  const separators = [];
  for (let index = 1; index < plottedCandles.value.length; index += 1) {
    const currentDay = visibleCandles.value[index]?.timestamp?.slice(0, 10);
    const previousDay = visibleCandles.value[index - 1]?.timestamp?.slice(0, 10);
    if (currentDay && previousDay && currentDay !== previousDay) {
      separators.push({ x: plottedCandles.value[index].center - (plottedCandles.value[index].width / 2) - 4 });
    }
  }
  return separators;
});

const xAxisLabels = computed(() => {
  if (!visibleCandles.value.length) {
    return [];
  }
  const points = [0, Math.floor(visibleCandles.value.length / 3), Math.floor((visibleCandles.value.length * 2) / 3), visibleCandles.value.length - 1];
  return points.map((index) => {
    const candle = plottedCandles.value[index];
    const raw = visibleCandles.value[index]?.timestamp || "";
    return {
      x: candle?.center || 0,
      text: `${raw.slice(5, 10)} ${raw.slice(11, 16)}`
    };
  });
});

const visibleRangeLabel = computed(() => {
  if (!firstVisibleCandle.value?.timestamp || !lastCandle.value?.timestamp) {
    return "Recent market activity";
  }
  return `${firstVisibleCandle.value.timestamp.slice(0, 16)} -> ${lastCandle.value.timestamp.slice(0, 16)}`;
});

const price = (value) => {
  const amount = Number(value || 0);
  return new Intl.NumberFormat("en-US", {
    style: "currency",
    currency: "USD",
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  }).format(amount);
};

const signedPercent = (value) => {
  const amount = Number(value || 0) * 100;
  return `${amount >= 0 ? "+" : ""}${amount.toFixed(2)}%`;
};

const volume = (value) => {
  const amount = Number(value || 0);
  if (amount >= 1_000_000) {
    return `${(amount / 1_000_000).toFixed(2)}M`;
  }
  if (amount >= 1_000) {
    return `${(amount / 1_000).toFixed(1)}K`;
  }
  return amount.toFixed(0);
};
</script>
