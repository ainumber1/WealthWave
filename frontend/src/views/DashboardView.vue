<template>
  <AppShell title="投资组合总览" @open-trade="scrollToTrade">
    <section class="hero-grid" v-if="portfolio">
      <div class="hero-copy">
        <div class="eyebrow">Total Portfolio Value</div>
        <h1>{{ currency(portfolio.totalValue) }}</h1>
        <div class="hero-profit" :class="profitTone(portfolio.profit)">
          {{ signedCurrency(portfolio.profit) }} / {{ percent(portfolio.profitRate) }}
        </div>
        <p>{{ portfolio.description }}</p>
        <div class="hero-ribbon">
          <span>Live Quotes</span>
          <span>{{ portfolio.holdings?.length || 0 }} Holdings</span>
          <span>Single Account Workspace</span>
        </div>
      </div>
      <div class="summary-grid">
        <SummaryCard label="可用现金" :value="currency(portfolio.cash)" hint="可用于立即买入与补仓" />
        <SummaryCard label="持仓市值" :value="currency(portfolio.holdingsValue)" hint="按实时行情计算" />
        <SummaryCard label="总成本" :value="currency(portfolio.cost)" hint="现金与持仓成本合计" tone="muted" />
      </div>
    </section>

    <div class="dashboard-grid" v-if="portfolio">
      <PerformanceChart :points="portfolio.performance || []" />
      <AllocationDonut :items="portfolio.allocations || []" />
      <section class="panel holdings-preview">
        <div class="section-head">
          <div>
            <div class="eyebrow">Holdings</div>
            <h3>重点持仓</h3>
          </div>
          <div class="mini-chip soft">Compact View</div>
        </div>
        <div class="holding-stack">
          <article v-for="holding in topHoldings" :key="holding.ticker" class="holding-row">
            <div>
              <strong>{{ holding.assetName }}</strong>
              <p>{{ holding.ticker }} · {{ holding.assetType }}</p>
            </div>
            <div class="holding-metrics">
              <span>{{ currency(holding.marketValue) }}</span>
              <em :class="profitTone(holding.profit)">{{ signedCurrency(holding.profit) }}</em>
            </div>
          </article>
        </div>
      </section>
      <div ref="tradeAnchor">
        <TradePanel @refresh="loadData" />
      </div>
    </div>
  </AppShell>
</template>

<script setup>
import { computed, onMounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import AppShell from "../components/AppShell.vue";
import SummaryCard from "../components/SummaryCard.vue";
import PerformanceChart from "../components/PerformanceChart.vue";
import AllocationDonut from "../components/AllocationDonut.vue";
import TradePanel from "../components/TradePanel.vue";
import { fetchPortfolioDetail } from "../api/portfolio";

const portfolio = ref(null);
const tradeAnchor = ref(null);
const route = useRoute();
const router = useRouter();

const loadData = async () => {
  portfolio.value = await fetchPortfolioDetail(1);
};

const topHoldings = computed(() => (portfolio.value?.holdings || []).slice(0, 4));

const currency = (value) =>
  new Intl.NumberFormat("zh-CN", { style: "currency", currency: "USD", maximumFractionDigits: 2 }).format(value || 0);

const signedCurrency = (value) => `${Number(value || 0) >= 0 ? "+" : ""}${currency(value)}`;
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
