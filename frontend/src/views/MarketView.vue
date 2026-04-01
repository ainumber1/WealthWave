<template>
  <AppShell title="Market Overview">
    <section class="market-terminal">
      <aside class="panel market-watchlist">
        <div class="section-head">
          <div>
            <div class="eyebrow">Watchlist</div>
            <h3>Market Watchlist</h3>
          </div>
          <div class="mini-chip soft">Auto refresh 5m</div>
        </div>

        <div v-if="loadingAssets" class="market-state">Loading market watchlist...</div>
        <div v-else-if="errorMessage" class="market-state error">
          <strong>Unable to load watchlist assets</strong>
          <p>{{ errorMessage }}</p>
          <button class="secondary-pill small-pill" type="button" @click="loadData">Retry</button>
        </div>
        <div v-else class="watchlist-stack">
          <button
            v-for="asset in assets"
            :key="asset.ticker"
            type="button"
            class="watchlist-item"
            :class="{ active: selectedTicker === asset.ticker }"
            @click="selectTicker(asset.ticker)"
          >
            <div>
              <strong>{{ asset.ticker }}</strong>
              <p>{{ asset.name }}</p>
            </div>
            <div class="watchlist-meta">
              <span>{{ currency(asset.quote?.price) }}</span>
              <em :class="Number(asset.quote?.changePercent || 0) >= 0 ? 'positive' : 'negative'">
                {{ percent(asset.quote?.changePercent) }}
              </em>
            </div>
          </button>
        </div>
      </aside>

      <section class="market-main">
        <div class="panel market-hero" v-if="selectedAsset">
          <div class="market-hero-head">
            <div>
              <div class="eyebrow">{{ selectedAsset.market }} · {{ selectedAsset.assetType }}</div>
              <h1>{{ selectedAsset.ticker }}</h1>
              <p>{{ selectedAsset.name }}</p>
            </div>
            <div class="market-hero-price">
              <strong>{{ currency(selectedAsset.quote?.price) }}</strong>
              <span :class="Number(selectedAsset.quote?.changePercent || 0) >= 0 ? 'positive' : 'negative'">
                {{ percent(selectedAsset.quote?.changePercent) }}
              </span>
            </div>
          </div>
          <div class="ticket-strip market-strip">
            <span class="mini-chip soft">5-minute market updates</span>
            <span class="mini-chip soft">{{ series?.fallback ? "Estimated market bars" : "External market bars" }}</span>
            <span class="mini-chip soft">Last synced {{ refreshLabel }}</span>
          </div>
        </div>

        <div class="panel">
          <div class="market-source">
            Market data source:
            <a :href="sourceLink" target="_blank" rel="noreferrer">{{ sourceLink }}</a>
          </div>
          <div v-if="loadingSeries" class="market-state">Loading 5-minute market bars for {{ selectedTicker }}...</div>
          <div v-else-if="seriesError" class="market-state error">
            <strong>Unable to load market chart</strong>
            <p>{{ seriesError }}</p>
            <button class="secondary-pill small-pill" type="button" @click="loadSeries">Retry</button>
          </div>
          <MarketCandlestickChart
            v-else
            :ticker="selectedTicker"
            :candles="series?.candles || []"
            :fallback="Boolean(series?.fallback)"
            :refresh-label="refreshLabel"
          />
        </div>
      </section>
    </section>
  </AppShell>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from "vue";
import AppShell from "../components/AppShell.vue";
import MarketCandlestickChart from "../components/MarketCandlestickChart.vue";
import { fetchMarketAssets, fetchMarketSeries } from "../api/portfolio";

const assets = ref([]);
const selectedTicker = ref("TSLA");
const series = ref(null);
const loadingAssets = ref(false);
const loadingSeries = ref(false);
const errorMessage = ref("");
const seriesError = ref("");
const refreshTime = ref(null);
let refreshTimer = null;
let activeSeriesRequest = 0;

const selectedAsset = computed(() => assets.value.find((item) => item.ticker === selectedTicker.value) || null);
const sourceLink = computed(() => `https://c4rm9elh30.execute-api.us-east-1.amazonaws.com/default/cachedPriceData?ticker=${selectedTicker.value}`);
const refreshLabel = computed(() =>
  refreshTime.value
    ? new Intl.DateTimeFormat("zh-CN", { hour: "2-digit", minute: "2-digit", second: "2-digit" }).format(refreshTime.value)
    : "--:--:--"
);

const loadAssets = async () => {
  loadingAssets.value = true;
  errorMessage.value = "";
  try {
    assets.value = await fetchMarketAssets();
    if (!assets.value.some((item) => item.ticker === selectedTicker.value) && assets.value.length) {
      selectedTicker.value = assets.value[0].ticker;
    }
  } catch (error) {
    errorMessage.value = error.response?.data?.message || error.message || "Unable to load watchlist assets. Please try again.";
  } finally {
    loadingAssets.value = false;
  }
};

const loadSeries = async () => {
  const requestId = activeSeriesRequest + 1;
  activeSeriesRequest = requestId;
  loadingSeries.value = true;
  seriesError.value = "";
  try {
    const response = await fetchMarketSeries(selectedTicker.value);
    if (requestId !== activeSeriesRequest) {
      return;
    }
    series.value = response;
    refreshTime.value = new Date();
  } catch (error) {
    if (requestId !== activeSeriesRequest) {
      return;
    }
    seriesError.value = error.response?.data?.message || error.message || "Unable to load market chart. Please try again.";
  } finally {
    if (requestId === activeSeriesRequest) {
      loadingSeries.value = false;
    }
  }
};

const loadData = async () => {
  await loadAssets();
  await loadSeries();
};

const selectTicker = async (ticker) => {
  selectedTicker.value = ticker;
  await loadSeries();
};

const currency = (value) =>
  new Intl.NumberFormat("zh-CN", { style: "currency", currency: "USD", maximumFractionDigits: 2 }).format(value || 0);
const percent = (value) => `${(Number(value || 0) * 100).toFixed(2)}%`;

const msUntilNextFiveMinuteMark = () => {
  const now = new Date();
  const next = new Date(now);
  next.setSeconds(0, 0);
  next.setMinutes(Math.floor(now.getMinutes() / 5) * 5 + 5);
  return Math.max(next.getTime() - now.getTime(), 1000);
};

const scheduleRefresh = () => {
  if (refreshTimer) {
    window.clearTimeout(refreshTimer);
  }
  refreshTimer = window.setTimeout(async () => {
    await loadAssets();
    await loadSeries();
    scheduleRefresh();
  }, msUntilNextFiveMinuteMark());
};

onMounted(async () => {
  await loadData();
  scheduleRefresh();
});

onBeforeUnmount(() => {
  if (refreshTimer) {
    window.clearTimeout(refreshTimer);
  }
});
</script>
