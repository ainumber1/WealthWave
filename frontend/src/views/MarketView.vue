<template>
  <AppShell title="市场与行情终端">
    <section class="market-terminal">
      <aside class="panel market-watchlist">
        <div class="section-head">
          <div>
            <div class="eyebrow">Watchlist</div>
            <h3>Tradable Assets</h3>
          </div>
          <div class="mini-chip soft">Auto refresh 5m</div>
        </div>

        <div v-if="loadingAssets" class="market-state">正在加载资产列表...</div>
        <div v-else-if="errorMessage" class="market-state error">
          <strong>assets 尝试载入资源时发生错误</strong>
          <p>{{ errorMessage }}</p>
          <button class="secondary-pill small-pill" type="button" @click="loadData">重试</button>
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
            <span class="mini-chip soft">5-minute streaming cadence</span>
            <span class="mini-chip soft">{{ series?.fallback ? "Derived candles" : "External feed candles" }}</span>
            <span class="mini-chip soft">Source synced {{ refreshLabel }}</span>
          </div>
        </div>

        <div class="panel">
          <div class="market-source">
            行情源参考：
            <a :href="sourceLink" target="_blank" rel="noreferrer">{{ sourceLink }}</a>
          </div>
          <div v-if="loadingSeries" class="market-state">正在载入 {{ selectedTicker }} 的 5 分钟 K 线...</div>
          <div v-else-if="seriesError" class="market-state error">
            <strong>K 线载入失败</strong>
            <p>{{ seriesError }}</p>
            <button class="secondary-pill small-pill" type="button" @click="loadSeries">重试</button>
          </div>
          <MarketCandlestickChart
            v-else
            :ticker="selectedTicker"
            :candles="series?.candles || []"
            :fallback="Boolean(series?.fallback)"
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
    errorMessage.value = error.response?.data?.message || error.message || "市场资产加载失败，请稍后重试。";
  } finally {
    loadingAssets.value = false;
  }
};

const loadSeries = async () => {
  loadingSeries.value = true;
  seriesError.value = "";
  try {
    series.value = await fetchMarketSeries(selectedTicker.value);
    refreshTime.value = new Date();
  } catch (error) {
    seriesError.value = error.response?.data?.message || error.message || "K 线加载失败，请稍后重试。";
  } finally {
    loadingSeries.value = false;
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

onMounted(async () => {
  await loadData();
  refreshTimer = window.setInterval(async () => {
    await loadAssets();
    await loadSeries();
  }, 300000);
});

onBeforeUnmount(() => {
  if (refreshTimer) {
    window.clearInterval(refreshTimer);
  }
});
</script>
