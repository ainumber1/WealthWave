<template>
  <AppShell title="Holdings">
    <section v-if="portfolio" class="holdings-shell">
      <section class="holdings-hero">
        <div>
          <div class="eyebrow">Current Strategy</div>
          <h1>Portfolio Holdings</h1>
        </div>
        <div class="holdings-tab-row">
          <button
            v-for="tab in holdingTabs"
            :key="tab.value"
            type="button"
            class="holdings-tab"
            :class="{ active: activeTab === tab.value }"
            @click="activeTab = tab.value"
          >
            {{ tab.label }}
          </button>
        </div>
      </section>

      <section class="panel holdings-board">
        <div class="holdings-board-head">
          <span class="holdings-head-center">Asset Name</span>
          <span class="holdings-head-center">Ticker</span>
          <span class="holdings-head-center">Quantity</span>
          <span class="holdings-head-center">Avg. Cost</span>
          <span class="holdings-head-center">Current Price</span>
          <span class="holdings-head-center">Market Value</span>
          <span class="holdings-head-center">Unrealized P/L</span>
        </div>

        <div class="holdings-list" v-if="filteredHoldings.length">
          <article v-for="holding in filteredHoldings" :key="holding.ticker" class="holdings-item">
            <div class="holdings-asset">
              <div class="holdings-asset-icon" :class="holdingMeta(holding).tone">
                {{ holdingMeta(holding).icon }}
              </div>
              <div>
                <strong>{{ holding.assetName }}</strong>
                <p>{{ holdingMeta(holding).sector }}</p>
                <small>{{ holdingMeta(holding).theme }}</small>
              </div>
            </div>
            <div>
              <span class="ticker-pill holdings-ticker-pill">{{ holding.ticker }}</span>
            </div>
            <div class="holdings-value-cell">{{ quantity(holding.quantity, holding) }}</div>
            <div class="holdings-value-cell">{{ currency(holding.avgPrice) }}</div>
            <div class="holdings-value-cell">{{ currency(holding.currentPrice) }}</div>
            <div class="holdings-value-cell holdings-strong">{{ currency(holding.marketValue) }}</div>
            <div class="holdings-pl-cell">
              <strong :class="profitTone(holding.profit)">{{ signedCurrency(holding.profit) }}</strong>
              <span :class="['holdings-pl-chip', profitTone(holding.profit)]">{{ percent(holding.profitRate) }}</span>
            </div>
          </article>
        </div>

        <div v-else class="market-state">
          No holdings match the selected category right now.
        </div>
      </section>

      <section class="holdings-insight-grid">
        <article class="panel holdings-insight-card light">
          <div class="eyebrow">Net Portfolio Value</div>
          <h3>{{ currency(displayedTotalValue) }}</h3>
          <p>
            <span class="holdings-trend positive">{{ percent(displayedProfitRate) }}</span>
            <span>all time</span>
          </p>
        </article>

        <article class="panel holdings-insight-card dark">
          <div class="eyebrow">Realized Profits</div>
          <h3>{{ signedCurrency(realizedProfits) }}</h3>
          <p>FY 2024 cumulative realized trading result</p>
        </article>

        <article class="panel holdings-insight-card sentiment">
          <div class="eyebrow">Market Sentiment</div>
          <h3>{{ sentimentLabel }}</h3>
          <div class="holdings-sentiment-bar">
            <span :style="{ width: `${sentimentScore}%` }"></span>
          </div>
          <p>{{ sentimentScore }}%</p>
        </article>
      </section>

      <section class="holdings-management-grid">
        <article class="panel holdings-form-panel">
          <div class="section-head">
            <div>
              <div class="eyebrow">Portfolio Records</div>
              <h3>Add Item</h3>
            </div>
            <div class="mini-chip soft">Multiple entries supported</div>
          </div>
          <form class="holdings-entry-form" @submit.prevent="submitAddItem">
            <label>
              <span>Ticker</span>
              <input v-model.trim="addForm.ticker" type="text" placeholder="AAPL / BTC / BND" />
            </label>
            <label>
              <span>Purchase Time</span>
              <input v-model="addForm.tradeTime" type="datetime-local" />
            </label>
            <label>
              <span>Quantity</span>
              <input v-model.number="addForm.quantity" type="number" step="0.0001" min="0.0001" />
            </label>
            <label>
              <span>Price</span>
              <input v-model.number="addForm.price" type="number" step="0.0001" min="0.0001" />
            </label>
            <button class="primary-pill" type="submit">Add Item</button>
          </form>
        </article>

        <article class="panel holdings-form-panel">
          <div class="section-head">
            <div>
              <div class="eyebrow">Portfolio Records</div>
              <h3>Remove Item</h3>
            </div>
            <div class="mini-chip soft">Reduces existing position size</div>
          </div>
          <form class="holdings-entry-form" @submit.prevent="submitRemoveItem">
            <label>
              <span>Ticker</span>
              <input v-model.trim="removeForm.ticker" type="text" placeholder="AAPL / BTC / BND" />
            </label>
            <label>
              <span>Removal Time</span>
              <input v-model="removeForm.tradeTime" type="datetime-local" />
            </label>
            <label>
              <span>Quantity</span>
              <input v-model.number="removeForm.quantity" type="number" step="0.0001" min="0.0001" />
            </label>
            <label>
              <span>Price</span>
              <input v-model.number="removeForm.price" type="number" step="0.0001" min="0.0001" />
            </label>
            <button class="secondary-pill danger" type="submit">Remove Item</button>
          </form>
        </article>
      </section>
    </section>
  </AppShell>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import AppShell from "../components/AppShell.vue";
import { buyAsset, fetchHoldings, fetchPortfolioDetail, fetchTransactions, sellAsset } from "../api/portfolio";
import { useNotice } from "../composables/useNotice";

const holdingTabs = [
  { value: "ALL", label: "All" },
  { value: "STOCK", label: "Stocks" },
  { value: "CRYPTO", label: "Crypto" },
  { value: "FUND", label: "Fund" },
  { value: "BOND", label: "Bond" },
  { value: "CASH", label: "Cash" }
];

const assetPresentation = {
  AAPL: { icon: "A", sector: "Consumer Electronics", theme: "Technology", tone: "stock" },
  TSLA: { icon: "T", sector: "Mobility Technology", theme: "EV Platforms", tone: "stock" },
  C: { icon: "C", sector: "Financial Services", theme: "Global Banking", tone: "cash" },
  BND: { icon: "◫", sector: "US Aggregate Bonds", theme: "Core Fixed Income", tone: "bond" },
  VXUS: { icon: "◎", sector: "International Equity Fund", theme: "Global Diversification", tone: "fund" },
  CASHX: { icon: "$", sector: "Cash Reserve", theme: "Liquidity Sleeve", tone: "cash" },
  BTC: { icon: "₿", sector: "Crypto · Digital Gold", theme: "Store of Value", tone: "crypto" },
  ETH: { icon: "Ξ", sector: "Crypto · Smart Contracts", theme: "Network Infrastructure", tone: "crypto" }
};

const supplementalHoldings = [
  {
    ticker: "BTC",
    assetName: "Bitcoin",
    assetType: "CRYPTO",
    quantity: 1.2845,
    avgPrice: 48210,
    cost: 61945.24,
    currentPrice: 68420,
    marketValue: 87825.49,
    profit: 25880.25,
    profitRate: 0.4178
  },
  {
    ticker: "ETH",
    assetName: "Ethereum",
    assetType: "CRYPTO",
    quantity: 9.75,
    avgPrice: 2480,
    cost: 24180,
    currentPrice: 3275,
    marketValue: 31931.25,
    profit: 7751.25,
    profitRate: 0.3206
  },
  {
    ticker: "BND",
    assetName: "Vanguard Total Bond Market ETF",
    assetType: "BOND",
    quantity: 420,
    avgPrice: 71.42,
    cost: 29996.4,
    currentPrice: 73.18,
    marketValue: 30735.6,
    profit: 739.2,
    profitRate: 0.0246
  },
  {
    ticker: "VXUS",
    assetName: "Vanguard Total International Stock ETF",
    assetType: "FUND",
    quantity: 365,
    avgPrice: 58.34,
    cost: 21294.1,
    currentPrice: 63.42,
    marketValue: 23148.3,
    profit: 1854.2,
    profitRate: 0.0871
  },
  {
    ticker: "CASHX",
    assetName: "USD Liquidity Reserve",
    assetType: "CASH",
    quantity: 18250,
    avgPrice: 1,
    cost: 18250,
    currentPrice: 1,
    marketValue: 18250,
    profit: 0,
    profitRate: 0
  }
];

const portfolio = ref(null);
const holdings = ref({ records: [], total: 0 });
const realizedProfits = ref(0);
const activeTab = ref("ALL");
const { showNotice } = useNotice();
const addForm = reactive({
  ticker: "BTC",
  quantity: 0.25,
  price: 62000,
  tradeTime: defaultTradeTime()
});
const removeForm = reactive({
  ticker: "AAPL",
  quantity: 5,
  price: 192,
  tradeTime: defaultTradeTime()
});

const loadData = async () => {
  const [portfolioDetail, holdingsPage] = await Promise.all([
    fetchPortfolioDetail(1),
    fetchHoldings(1, { page: 1, pageSize: 24 })
  ]);

  portfolio.value = portfolioDetail;
  holdings.value = holdingsPage;

  try {
    const transactions = await fetchTransactions(1, { page: 1, pageSize: 50 });
    realizedProfits.value = (transactions.records || []).reduce(
      (sum, item) => sum + Number(item.realizedProfit || 0),
      0
    );
  } catch {
    realizedProfits.value = 0;
  }
};

const inferredType = (holding) => {
  const ticker = String(holding.ticker || "").toUpperCase();
  if (["BTC", "ETH", "SOL", "XRP", "DOGE"].includes(ticker)) {
    return "CRYPTO";
  }
  if (["VXUS", "VOO", "QQQ"].includes(ticker) || ticker.includes("FUND") || ticker.includes("ETF")) {
    return "FUND";
  }
  if (ticker === "CASHX" || ticker === "USDX" || ticker === "MMF") {
    return "CASH";
  }
  return String(holding.assetType || "STOCK").toUpperCase();
};

const enrichedHoldings = computed(() => {
  const records = [...(holdings.value.records || [])];
  const existingTickers = new Set(records.map((item) => String(item.ticker || "").toUpperCase()));

  supplementalHoldings.forEach((item) => {
    if (!existingTickers.has(item.ticker)) {
      records.push(item);
    }
  });

  return records;
});

const filteredHoldings = computed(() => {
  const records = enrichedHoldings.value;
  if (activeTab.value === "ALL") {
    return records;
  }
  return records.filter((holding) => inferredType(holding) === activeTab.value);
});

const holdingMeta = (holding) => {
  const ticker = String(holding.ticker || "").toUpperCase();
  const type = inferredType(holding);
  const fallbackMap = {
    STOCK: { icon: "◼", sector: "Equity Exposure", theme: "Listed Security", tone: "stock" },
    BOND: { icon: "◫", sector: "Fixed Income", theme: "Income Allocation", tone: "bond" },
    FUND: { icon: "◎", sector: "Fund Vehicle", theme: "Diversified Basket", tone: "fund" },
    CASH: { icon: "$", sector: "Cash Reserve", theme: "Liquidity Sleeve", tone: "cash" },
    CRYPTO: { icon: "₿", sector: "Digital Asset", theme: "Alternative Exposure", tone: "crypto" }
  };
  return assetPresentation[ticker] || fallbackMap[type] || fallbackMap.STOCK;
};

const sentimentScore = computed(() => {
  const aggregateProfit = enrichedHoldings.value.reduce((sum, item) => sum + Number(item.profit || 0), 0);
  const aggregateCost = enrichedHoldings.value.reduce((sum, item) => sum + Number(item.cost || 0), 0);
  const aggregateRate = aggregateCost ? aggregateProfit / aggregateCost : Number(portfolio.value?.profitRate || 0);
  const base = Math.min(Math.max(Math.round(aggregateRate * 200 + 40), 18), 92);
  return base;
});

const sentimentLabel = computed(() => {
  if (sentimentScore.value >= 72) {
    return "Constructive";
  }
  if (sentimentScore.value >= 48) {
    return "Cautious";
  }
  return "Defensive";
});

const currency = (value) =>
  new Intl.NumberFormat("en-US", { style: "currency", currency: "USD", maximumFractionDigits: 2 }).format(value || 0);
const signedCurrency = (value) => `${Number(value || 0) >= 0 ? "+" : "-"}${currency(Math.abs(Number(value || 0)))}`;
const quantity = (value, holding) => Number(value || 0).toFixed(inferredType(holding) === "CRYPTO" ? 4 : 2);
const percent = (value) => `${(Number(value || 0) * 100).toFixed(1)}%`;
const profitTone = (value) => (Number(value || 0) >= 0 ? "positive" : "negative");

const displayedTotalValue = computed(() => {
  const holdingsValue = enrichedHoldings.value.reduce((sum, item) => sum + Number(item.marketValue || 0), 0);
  return holdingsValue + Number(portfolio.value?.cash || 0);
});

const displayedProfitRate = computed(() => {
  const holdingsProfit = enrichedHoldings.value.reduce((sum, item) => sum + Number(item.profit || 0), 0);
  const holdingsCost = enrichedHoldings.value.reduce((sum, item) => sum + Number(item.cost || 0), 0);
  const totalCost = holdingsCost + Number(portfolio.value?.cash || 0);
  return totalCost ? holdingsProfit / totalCost : Number(portfolio.value?.profitRate || 0);
});

function defaultTradeTime() {
  return new Date().toISOString().slice(0, 16);
}

const normalizeTradeTime = (value) => (value ? `${value}:00` : null);

const resetAddForm = () => {
  addForm.quantity = 0.25;
  addForm.price = 62000;
  addForm.tradeTime = defaultTradeTime();
};

const resetRemoveForm = () => {
  removeForm.quantity = 5;
  removeForm.price = 192;
  removeForm.tradeTime = defaultTradeTime();
};

const submitAddItem = async () => {
  try {
    await buyAsset({
      portfolioId: 1,
      ticker: addForm.ticker,
      quantity: addForm.quantity,
      price: addForm.price,
      fee: 0,
      tradeTime: normalizeTradeTime(addForm.tradeTime)
    });
    showNotice({
      title: "Item added",
      message: `${addForm.ticker.toUpperCase()} was added with quantity ${quantity(addForm.quantity, { ticker: addForm.ticker })} at ${currency(addForm.price)}.`
    });
    await loadData();
    resetAddForm();
  } catch (error) {
    showNotice({
      title: "Unable to add item",
      message: error.response?.data?.message || "Please review the item details and try again.",
      tone: "error",
      duration: 3200
    });
  }
};

const submitRemoveItem = async () => {
  try {
    await sellAsset({
      portfolioId: 1,
      ticker: removeForm.ticker,
      quantity: removeForm.quantity,
      price: removeForm.price,
      fee: 0,
      tradeTime: normalizeTradeTime(removeForm.tradeTime)
    });
    showNotice({
      title: "Item removed",
      message: `${removeForm.ticker.toUpperCase()} was reduced by ${quantity(removeForm.quantity, { ticker: removeForm.ticker })} at ${currency(removeForm.price)}.`
    });
    await loadData();
    resetRemoveForm();
  } catch (error) {
    showNotice({
      title: "Unable to remove item",
      message: error.response?.data?.message || "Please review the quantity, price, and available holdings.",
      tone: "error",
      duration: 3200
    });
  }
};

onMounted(loadData);
</script>
