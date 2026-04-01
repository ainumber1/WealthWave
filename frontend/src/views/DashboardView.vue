<template>
  <AppShell title="Portfolio Overview" @open-trade="scrollToTrade">
    <section v-if="portfolio" class="dashboard-shell">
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
          <p>{{ portfolio.description }}</p>
          <div class="hero-ribbon">
            <span>Rate basis: March 2026 reference</span>
            <span>{{ topHoldings.length }} Top Holdings Tracked</span>
            <span>{{ activeAssetClassLabel }} Focus</span>
          </div>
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
import { computed, onMounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import AppShell from "../components/AppShell.vue";
import SummaryCard from "../components/SummaryCard.vue";
import TradePanel from "../components/TradePanel.vue";
import { fetchPortfolioDetail } from "../api/portfolio";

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

const assetClassProfiles = {
  STOCK: {
    share: 0.46,
    weight: 0.82,
    icon: "◆",
    activityTone: "stock",
    series: [0.68, 0.72, 0.70, 0.77, 0.82, 0.79, 0.87, 0.85, 0.93, 0.98, 0.91, 1.04],
    activities: [
      { title: "Bought NVDA", subtitle: "12 shares at a rebalance entry", amountFactor: -0.081, timestamp: "2H AGO" },
      { title: "Trimmed MSFT", subtitle: "Reduced concentration after rally", amountFactor: 0.034, timestamp: "YESTERDAY" },
      { title: "Added AAPL", subtitle: "Long-term compounder position", amountFactor: -0.052, timestamp: "MAR 29" },
      { title: "Collected Dividend", subtitle: "Equity income distribution", amountFactor: 0.008, timestamp: "MAR 26" }
    ]
  },
  BOND: {
    share: 0.18,
    weight: 0.34,
    icon: "◼",
    activityTone: "bond",
    series: [0.79, 0.81, 0.8, 0.83, 0.85, 0.84, 0.86, 0.87, 0.88, 0.9, 0.89, 0.91],
    activities: [
      { title: "Bought Treasury ETF", subtitle: "Duration added for balance", amountFactor: -0.024, timestamp: "4H AGO" },
      { title: "Coupon Posted", subtitle: "Semi-annual bond income", amountFactor: 0.006, timestamp: "YESTERDAY" },
      { title: "Rebalanced Credit Sleeve", subtitle: "Shifted toward higher quality", amountFactor: -0.012, timestamp: "MAR 28" },
      { title: "Fund Distribution", subtitle: "Monthly fixed-income payout", amountFactor: 0.004, timestamp: "MAR 24" }
    ]
  },
  CRYPTO: {
    share: 0.1,
    weight: 0.94,
    icon: "₿",
    activityTone: "crypto",
    series: [0.54, 0.62, 0.58, 0.71, 0.76, 0.73, 0.88, 0.84, 0.96, 1.05, 0.98, 1.12],
    activities: [
      { title: "Bought BTC", subtitle: "Added 0.05 BTC on weakness", amountFactor: -0.019, timestamp: "1H AGO" },
      { title: "Sold ETH", subtitle: "Scaled out after momentum run", amountFactor: 0.016, timestamp: "YESTERDAY" },
      { title: "USDT Transfer", subtitle: "Stablecoin reserve funded", amountFactor: 0.009, timestamp: "MAR 30" },
      { title: "Cold Wallet Move", subtitle: "Security allocation update", amountFactor: -0.003, timestamp: "MAR 25" }
    ]
  },
  CASH: {
    share: 0.14,
    weight: 0.08,
    icon: "$",
    activityTone: "cash",
    series: [0.9, 0.9, 0.91, 0.91, 0.92, 0.92, 0.93, 0.93, 0.94, 0.94, 0.95, 0.95],
    activities: [
      { title: "Cash Deposit", subtitle: "Bank transfer into portfolio", amountFactor: 0.083, timestamp: "TODAY" },
      { title: "Fee Sweep", subtitle: "Monthly platform and custody fees", amountFactor: -0.002, timestamp: "YESTERDAY" },
      { title: "Interest Posted", subtitle: "Cash yield accrual", amountFactor: 0.0015, timestamp: "MAR 28" },
      { title: "Reserve Updated", subtitle: "Target liquidity restored", amountFactor: 0.012, timestamp: "MAR 24" }
    ]
  },
  FUND: {
    share: 0.12,
    weight: 0.48,
    icon: "◎",
    activityTone: "fund",
    series: [0.73, 0.75, 0.76, 0.79, 0.82, 0.81, 0.84, 0.85, 0.88, 0.9, 0.92, 0.95],
    activities: [
      { title: "Bought Global Fund", subtitle: "Added diversified fund exposure", amountFactor: -0.028, timestamp: "3H AGO" },
      { title: "Distribution Received", subtitle: "Quarterly fund payout", amountFactor: 0.007, timestamp: "YESTERDAY" },
      { title: "Fund Rebalance", subtitle: "Shifted toward developed markets", amountFactor: -0.011, timestamp: "MAR 27" },
      { title: "NAV Update", subtitle: "End-of-day valuation adjustment", amountFactor: 0.004, timestamp: "MAR 23" }
    ]
  }
};

const allocationPalette = {
  STOCK: "#061a2f",
  BOND: "#b7d2f4",
  CASH: "#8ca3c1",
  CRYPTO: "#0d9149",
  FUND: "#5f7ea5"
};

const portfolio = ref(null);
const selectedCurrency = ref("USD");
const activeAssetClass = ref("STOCK");
const tradeAnchor = ref(null);
const route = useRoute();
const router = useRouter();

const activeCurrency = computed(() => currencyOptions.find((item) => item.code === selectedCurrency.value) || currencyOptions[0]);
const activeProfile = computed(() => assetClassProfiles[activeAssetClass.value]);
const activeAssetClassLabel = computed(() => assetClassOptions.find((item) => item.value === activeAssetClass.value)?.label || "Stocks");

const performanceLabels = ["01 MAY", "04 MAY", "07 MAY", "10 MAY", "13 MAY", "16 MAY", "19 MAY", "22 MAY", "24 MAY", "27 MAY", "29 MAY", "31 MAY"];

const loadData = async () => {
  portfolio.value = await fetchPortfolioDetail(1);
};

const topHoldings = computed(() => (portfolio.value?.holdings || []).slice(0, 4));

const performanceBars = computed(() => {
  const total = Number(portfolio.value?.totalValue || 0);
  const profile = activeProfile.value;
  const series = profile?.series || [];
  const values = series.map((point) => total * profile.share * point);
  const max = Math.max(...values, 1);

  return performanceLabels.map((label, index) => ({
    label,
    value: values[index] || 0,
    height: Math.max(Math.round(((values[index] || 0) / max) * 100), 12),
    emphasized: index >= 7
  }));
});

const recentActivity = computed(() => {
  const total = Number(portfolio.value?.totalValue || 0);
  const profile = activeProfile.value;
  return (profile?.activities || []).map((item) => ({
    ...item,
    icon: profile.icon,
    tone: profile.activityTone,
    amount: total * item.amountFactor
  }));
});

const allocationItems = computed(() => {
  return assetClassOptions.map((option) => {
    const profile = assetClassProfiles[option.value];
    return {
      key: option.value,
      label: option.label,
      ratio: profile.share,
      percentLabel: `${(profile.share * 100).toFixed(0)}%`,
      color: allocationPalette[option.value]
    };
  });
});

const allocationGradient = computed(() => {
  let offset = 0;
  const segments = allocationItems.value.map((item) => {
    const start = Math.round(offset * 100);
    offset += item.ratio;
    const end = Math.round(offset * 100);
    return `${item.color} ${start}% ${end}%`;
  });
  return `conic-gradient(${segments.join(", ")})`;
});

const allocationRiskScore = computed(() => {
  const weightedRisk = assetClassOptions.reduce((sum, option) => {
    const profile = assetClassProfiles[option.value];
    return sum + profile.share * profile.weight;
  }, 0);
  return Math.round(weightedRisk * 100);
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

onMounted(loadData);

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
