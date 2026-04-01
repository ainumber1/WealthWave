<template>
  <AppShell title="持仓明细">
    <section class="table-hero" v-if="portfolio">
      <div>
        <div class="eyebrow">Current Strategy</div>
        <h1>Portfolio Holdings</h1>
      </div>
      <div class="top-chip">{{ portfolio.holdings?.length || 0 }} Assets</div>
    </section>

    <section class="panel">
      <div class="filter-bar">
        <label>
          <span>资产类型</span>
          <select v-model="filters.assetType" @change="loadData(1)">
            <option value="">全部</option>
            <option value="STOCK">股票</option>
            <option value="BOND">债券</option>
          </select>
        </label>
        <label>
          <span>Ticker</span>
          <input v-model.trim="filters.ticker" placeholder="AAPL / TSLA" @keyup.enter="loadData(1)" />
        </label>
        <button class="secondary-pill" type="button" @click="loadData(1)">筛选</button>
        <div class="mini-chip soft">Positions Grid</div>
      </div>
      <div class="table-shell">
        <table class="data-table">
          <thead>
            <tr>
              <th>资产</th>
              <th>Ticker</th>
              <th>数量</th>
              <th>均价</th>
              <th>现价</th>
              <th>市值</th>
              <th>未实现盈亏</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="holding in holdings.records || []" :key="holding.ticker">
              <td>
                <strong>{{ holding.assetName }}</strong>
                <p>{{ holding.assetType }}</p>
              </td>
              <td><span class="ticker-pill">{{ holding.ticker }}</span></td>
              <td>{{ number(holding.quantity) }}</td>
              <td>{{ currency(holding.avgPrice) }}</td>
              <td>{{ currency(holding.currentPrice) }}</td>
              <td>{{ currency(holding.marketValue) }}</td>
              <td>
                <span :class="profitTone(holding.profit)">{{ signedCurrency(holding.profit) }}</span>
                <p>{{ percent(holding.profitRate) }}</p>
              </td>
              <td>
                <button class="secondary-pill danger small-pill" type="button" @click="liquidate(holding.ticker)">
                  删除持仓
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div class="pager">
        <button class="secondary-pill small-pill" type="button" :disabled="pagination.page <= 1" @click="loadData(pagination.page - 1)">
          上一页
        </button>
        <span>第 {{ pagination.page }} / {{ totalPages }} 页，共 {{ holdings.total || 0 }} 条</span>
        <button class="secondary-pill small-pill" type="button" :disabled="pagination.page >= totalPages" @click="loadData(pagination.page + 1)">
          下一页
        </button>
      </div>
    </section>
  </AppShell>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import AppShell from "../components/AppShell.vue";
import { deleteHolding, fetchHoldings, fetchPortfolioDetail } from "../api/portfolio";
import { useNotice } from "../composables/useNotice";

const portfolio = ref(null);
const holdings = ref({ records: [], total: 0, page: 1, pageSize: 10 });
const filters = reactive({ assetType: "", ticker: "" });
const pagination = reactive({ page: 1, pageSize: 8 });
const { showNotice } = useNotice();

const loadData = async (page = pagination.page) => {
  pagination.page = page;
  portfolio.value = await fetchPortfolioDetail(1);
  holdings.value = await fetchHoldings(1, {
    page,
    pageSize: pagination.pageSize,
    assetType: filters.assetType || undefined,
    ticker: filters.ticker || undefined
  });
};

const totalPages = computed(() => Math.max(Math.ceil((holdings.value.total || 0) / pagination.pageSize), 1));

const liquidate = async (ticker) => {
  await deleteHolding(1, ticker);
  showNotice({
    title: "持仓已删除",
    message: `${ticker} 已按当前行情完成清仓并回写现金。`
  });
  await loadData(1);
};

const currency = (value) =>
  new Intl.NumberFormat("zh-CN", { style: "currency", currency: "USD", maximumFractionDigits: 2 }).format(value || 0);
const number = (value) => Number(value || 0).toFixed(4);
const signedCurrency = (value) => `${Number(value || 0) >= 0 ? "+" : ""}${currency(value)}`;
const percent = (value) => `${(Number(value || 0) * 100).toFixed(2)}%`;
const profitTone = (value) => (Number(value || 0) >= 0 ? "positive" : "negative");

onMounted(loadData);
</script>
