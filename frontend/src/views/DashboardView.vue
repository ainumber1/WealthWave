<template>
  <AppShell title="Portfolio Overview" @open-trade="scrollToTrade">
    <section v-if="state.loaded" class="dashboard-shell">
      <section class="panel dashboard-hero-panel">
        <div class="dashboard-hero-copy">
          <div class="eyebrow">Total Portfolio Value</div>
          <div class="dashboard-hero-row">
            <h1>{{ formatMoney(portfolio.totalValue) }}</h1>
            <label class="currency-switch">
              <span>Display Currency</span>
              <select v-model="selectedCurrency">
                <option v-for="option in currencyOptions" :key="option.code" :value="option.code">
                  {{ option.label }}
                </option>
              </select>
            </label>
          </div>
          <div class="hero-profit" :class="profitTone(portfolio.profit)">
            {{ signedMoney(portfolio.profit) }} · {{ percent(portfolio.profitRate) }}
          </div>
          <section class="hero-line-panel">
            <div class="hero-line-head">
              <div>
                <span class="eyebrow">Portfolio Value Trend</span>
                <strong>{{ basisLabel }} to latest mark</strong>
              </div>
              <span class="mini-chip soft">{{ latestRefreshLabel }}</span>
            </div>
            <svg
              v-if="portfolioLineSeries.length"
              class="hero-line-chart"
              viewBox="0 0 860 240"
              role="img"
              aria-label="Total portfolio value trend"
            >
              <defs>
                <linearGradient id="portfolio-line-fill" x1="0" x2="0" y1="0" y2="1">
                  <stop offset="0%" stop-color="rgba(10, 33, 59, 0.24)" />
                  <stop offset="100%" stop-color="rgba(10, 33, 59, 0.02)" />
                </linearGradient>
              </defs>
              <path :d="portfolioAreaPath" class="hero-line-area"></path>
              <path :d="portfolioLinePath" class="hero-line-stroke"></path>
              <circle
                v-for="point in portfolioLineSeries"
                :key="point.label"
                :cx="point.x"
                :cy="point.y"
                r="4"
                class="hero-line-dot"
              ></circle>
              <text
                v-for="point in portfolioLineSeries"
                :key="`${point.label}-label`"
                :x="point.x"
                y="228"
                class="hero-line-label"
              >
                {{ point.label }}
              </text>
            </svg>
          </section>
        </div>
        <div class="dashboard-summary-grid">
          <SummaryCard label="Available Cash" :value="formatMoney(portfolio.cash)" hint="Ready for contributions and rebalancing" />
          <SummaryCard label="Holdings Value" :value="formatMoney(portfolio.holdingsValue)" hint="Latest marked market value" />
          <SummaryCard label="Total Cost" :value="formatMoney(portfolio.cost)" hint="Combined invested basis" tone="muted" />
        </div>
      </section>

      <div class="dashboard-main-grid">
        <section class="panel dashboard-performance-panel">
          <div class="section-head dashboard-performance-head">
            <div>
              <div class="eyebrow">Performance</div>
              <h3>Performance History</h3>
            </div>
            <div class="dashboard-pill-row">
              <span class="dashboard-period-pill">1W</span>
              <span class="dashboard-period-pill active">1M</span>
              <span class="dashboard-period-pill">1Y</span>
              <span class="dashboard-period-pill">ALL</span>
            </div>
          </div>
          <div class="dashboard-class-row">
            <button
              v-for="option in assetClassOptions"
              :key="option.value"
              type="button"
              class="dashboard-class-pill"
              :class="{ active: activeAssetClass === option.value }"
              @click="activeAssetClass = option.value"
            >
              {{ option.label }}
            </button>
          </div>
          <div class="dashboard-bar-chart">
            <div
              v-for="point in performanceBars"
              :key="point.label"
              class="dashboard-bar-col"
            >
              <div class="dashboard-bar-track">
                <div
                  class="dashboard-bar-fill"
                  :class="{ emphasized: point.emphasized }"
                  :style="{ height: `${point.height}%` }"
                ></div>
              </div>
              <span>{{ point.label }}</span>
            </div>
          </div>
        </section>

        <section class="panel dashboard-activity-panel">
          <div class="section-head">
            <div>
              <div class="eyebrow">Activity</div>
              <h3>Recent Activity</h3>
            </div>
            <div class="mini-chip soft">{{ activeAssetClassLabel }}</div>
          </div>
          <div class="dashboard-activity-list">
            <article v-for="item in recentActivity" :key="item.title + item.timestamp" class="dashboard-activity-item">
              <div class="dashboard-activity-icon" :class="item.tone">{{ item.icon }}</div>
              <div class="dashboard-activity-copy">
                <div class="dashboard-activity-head">
                  <strong>{{ item.title }}</strong>
                  <span>{{ item.timestamp }}</span>
                </div>
                <p>{{ item.subtitle }}</p>
                <em :class="item.amount >= 0 ? 'positive' : 'negative'">
                  {{ signedMoney(item.amount) }}
                </em>
              </div>
            </article>
          </div>
        </section>

        <section class="panel dashboard-allocation-panel">
          <div class="section-head">
            <div>
              <div class="eyebrow">Allocation</div>
              <h3>Portfolio Allocation</h3>
            </div>
          </div>
          <div class="dashboard-allocation-body">
            <div class="dashboard-donut-shell" :style="{ background: allocationGradient }">
              <div class="dashboard-donut-core">
                <strong>{{ allocationRiskScore }}%</strong>
                <span>Risk</span>
              </div>
            </div>
            <div class="dashboard-allocation-list">
              <div v-for="item in allocationItems" :key="item.label" class="dashboard-allocation-item">
                <div class="dashboard-allocation-label">
                  <i :style="{ background: item.color }"></i>
                  <strong>{{ item.label }}</strong>
                </div>
                <span>{{ item.percentLabel }}</span>
              </div>
            </div>
          </div>
        </section>

        <section class="panel holdings-preview">
          <div class="section-head">
            <div>
              <div class="eyebrow">Holdings</div>
              <h3>Top Holdings</h3>
            </div>
            <div class="mini-chip soft">Live Positions</div>
          </div>
          <div class="holding-stack">
            <article v-for="holding in topHoldings" :key="holding.ticker" class="holding-row">
              <div>
                <strong>{{ holding.assetName }}</strong>
                <p>{{ holding.ticker }} · {{ holding.assetType }}</p>
              </div>
              <div class="holding-metrics">
                <span>{{ formatMoney(holding.marketValue) }}</span>
                <em :class="profitTone(holding.profit)">{{ signedMoney(holding.profit) }}</em>
              </div>
            </article>
          </div>
        </section>
      </div>

      <div ref="tradeAnchor">
        <TradePanel @refresh="loadData" />
      </div>
    </section>
  </AppShell>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import AppShell from "../components/AppShell.vue";
import SummaryCard from "../components/SummaryCard.vue";
import TradePanel from "../components/TradePanel.vue";
import { usePortfolioMarketModel } from "../composables/usePortfolioMarketModel";

const currencyOptions = [
  { code: "USD", label: "USD · US Dollar", rate: 1, locale: "en-US", currency: "USD" },
  { code: "CNY", label: "CNY · Chinese Yuan", rate: 6.88, locale: "zh-CN", currency: "CNY" },
  { code: "EUR", label: "EUR · Euro", rate: 0.859, locale: "de-DE", currency: "EUR" },
  { code: "GBP", label: "GBP · British Pound", rate: 0.746, locale: "en-GB", currency: "GBP" },
  { code: "USDT", label: "USDT · Tether", rate: 1, locale: "en-US", currency: null }
];

const assetClassOptions = [
  { value: "STOCK", label: "Stocks" },
  { value: "BOND", label: "Bonds" },
  { value: "CRYPTO", label: "Crypto" },
  { value: "CASH", label: "Cash" },
  { value: "FUND", label: "Funds" }
];
const {
  state,
  refreshModel,
  startLivePricing,
  portfolioSummary,
  allocationItems,
  allocationGradient,
  allocationRiskScore,
  performanceHistoryByType,
  recentActivityByType,
  topHoldings,
  basisDate,
  normalizedHoldings
} = usePortfolioMarketModel();

const portfolio = computed(() => portfolioSummary.value);
const selectedCurrency = ref("USD");
const activeAssetClass = ref("STOCK");
const tradeAnchor = ref(null);
const route = useRoute();
const router = useRouter();
let stopLivePricing = null;

const activeCurrency = computed(() => currencyOptions.find((item) => item.code === selectedCurrency.value) || currencyOptions[0]);
const activeAssetClassLabel = computed(() => assetClassOptions.find((item) => item.value === activeAssetClass.value)?.label || "Stocks");
const basisLabel = computed(() =>
  new Date(`${basisDate}T00:00:00`).toLocaleDateString("en-US", { month: "long", day: "numeric", year: "numeric" })
);
const latestRefreshLabel = computed(() => {
  if (!state.latestRefreshAt) {
    return `${activeAssetClassLabel.value} Focus`;
  }
  return `Latest sync ${new Date(state.latestRefreshAt).toLocaleTimeString("en-US", { hour: "numeric", minute: "2-digit" })}`;
});

const portfolioHistory = computed(() => {
  const holdings = normalizedHoldings.value || [];
  const datedSeries = holdings
    .filter((item) => item.assetType !== "CASH" && item.history?.length)
    .map((item) => ({
      quantity: Number(item.quantity || 0),
      points: item.history
    }));

  if (!datedSeries.length) {
    return [];
  }

  const cashValue = Number(portfolio.value?.cash || 0);
  const labels = datedSeries[0].points.map((point) => point.date);

  return labels.map((date, index) => {
    const holdingsValue = datedSeries.reduce((sum, item) => {
      const point = item.points[index] || item.points[item.points.length - 1];
      return sum + Number(point?.close || 0) * item.quantity;
    }, 0);
    return {
      date,
      value: holdingsValue + cashValue
    };
  });
});

const portfolioLineSeries = computed(() => {
  const points = portfolioHistory.value;
  if (!points.length) {
    return [];
  }

  const values = points.map((point) => Number(point.value || 0));
  const max = Math.max(...values, 1);
  const min = Math.min(...values);
  const range = Math.max(max - min, 1);

  return points.map((point, index) => {
    const x = 28 + (index / Math.max(points.length - 1, 1)) * 804;
    const y = 24 + (1 - (Number(point.value || 0) - min) / range) * 156;
    return {
      ...point,
      label: point.date.slice(5).replace("-", "/"),
      x: Number(x.toFixed(2)),
      y: Number(y.toFixed(2))
    };
  });
});

const portfolioLinePath = computed(() => {
  if (!portfolioLineSeries.value.length) {
    return "";
  }
  return portfolioLineSeries.value
    .map((point, index) => `${index === 0 ? "M" : "L"} ${point.x} ${point.y}`)
    .join(" ");
});

const portfolioAreaPath = computed(() => {
  if (!portfolioLineSeries.value.length) {
    return "";
  }
  const first = portfolioLineSeries.value[0];
  const last = portfolioLineSeries.value[portfolioLineSeries.value.length - 1];
  return `${portfolioLinePath.value} L ${last.x} 196 L ${first.x} 196 Z`;
});

const loadData = async () => {
  await refreshModel({ force: true });
};

const performanceBars = computed(() => {
  const series = performanceHistoryByType.value[activeAssetClass.value] || [];
  const values = series.map((point) => Number(point.value || 0));
  const max = Math.max(...values, 1);

  return series.map((point, index) => ({
    label: point.label,
    value: point.value || 0,
    height: Math.max(Math.round(((point.value || 0) / max) * 100), 12),
    emphasized: index >= 7
  }));
});

const recentActivity = computed(() => {
  return recentActivityByType.value[activeAssetClass.value] || [];
});

const convertMoney = (value) => Number(value || 0) * activeCurrency.value.rate;

const formatMoney = (value) => {
  const amount = convertMoney(value);
  if (activeCurrency.value.code === "USDT") {
    return `${amount.toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })} USDT`;
  }
  return new Intl.NumberFormat(activeCurrency.value.locale, {
    style: "currency",
    currency: activeCurrency.value.currency,
    maximumFractionDigits: 2
  }).format(amount);
};

const signedMoney = (value) => {
  const amount = Number(value || 0);
  return `${amount >= 0 ? "+" : "-"}${formatMoney(Math.abs(amount))}`;
};

const percent = (value) => `${(Number(value || 0) * 100).toFixed(2)}%`;
const profitTone = (value) => (Number(value || 0) >= 0 ? "positive" : "negative");

const scrollToTrade = () => {
  tradeAnchor.value?.scrollIntoView({ behavior: "smooth", block: "start" });
};

onMounted(async () => {
  await loadData();
  stopLivePricing = startLivePricing();
});

onUnmounted(() => {
  if (stopLivePricing) {
    stopLivePricing();
    stopLivePricing = null;
  }
});

watch(
  () => route.query.focus,
  async (focus) => {
    if (focus === "trade") {
      requestAnimationFrame(() => scrollToTrade());
      const nextQuery = { ...route.query };
      delete nextQuery.focus;
      delete nextQuery.t;
      await router.replace({ path: route.path, query: nextQuery });
    }
  },
  { immediate: true }
);
</script>
