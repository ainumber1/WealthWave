<template>
  <AppShell title="Transactions & Orders">
    <section class="table-hero">
      <div>
        <div class="eyebrow">Chronicle</div>
        <h1>Transaction History</h1>
      </div>
      <div class="top-chip">Portfolio 1</div>
    </section>

    <div class="transactions-grid">
      <section class="panel">
        <div class="section-head">
          <div>
            <div class="eyebrow">Trades</div>
            <h3>Trade History</h3>
          </div>
          <div class="mini-chip soft">Activity Feed</div>
        </div>
        <div class="filter-bar compact">
          <label>
            <span>Type</span>
            <select v-model="tradeFilters.type" @change="loadTransactions(1)">
              <option value="">All</option>
              <option value="BUY">BUY</option>
              <option value="SELL">SELL</option>
            </select>
          </label>
          <label>
            <span>Ticker</span>
            <input v-model.trim="tradeFilters.ticker" placeholder="AAPL" @keyup.enter="loadTransactions(1)" />
          </label>
          <button class="secondary-pill small-pill" type="button" @click="loadTransactions(1)">Filter</button>
        </div>
        <div class="timeline">
          <article v-for="item in transactions.records || []" :key="item.id" class="timeline-row">
            <div class="timeline-date">{{ formatTime(item.tradeTime) }}</div>
            <div class="timeline-card">
              <div class="timeline-head">
                <strong>{{ item.assetName }}</strong>
                <span class="mini-chip" :class="item.type === 'BUY' ? 'buy' : 'sell'">{{ item.type }}</span>
              </div>
              <p>{{ item.ticker }} · {{ number(item.quantity) }} shares · {{ currency(item.price) }}</p>
              <small>Amount {{ currency(item.amount) }} · Fee {{ currency(item.fee) }}</small>
            </div>
          </article>
        </div>
        <div class="pager">
          <button class="secondary-pill small-pill" type="button" :disabled="tradePage <= 1" @click="loadTransactions(tradePage - 1)">Previous</button>
          <span>Page {{ tradePage }} / {{ tradeTotalPages }}</span>
          <button class="secondary-pill small-pill" type="button" :disabled="tradePage >= tradeTotalPages" @click="loadTransactions(tradePage + 1)">Next</button>
        </div>
      </section>

      <section class="panel">
        <div class="section-head">
          <div>
            <div class="eyebrow">Orders</div>
            <h3>Order Book</h3>
          </div>
          <div class="mini-chip soft">Working Orders</div>
        </div>
        <div class="filter-bar compact">
          <label>
            <span>Status</span>
            <select v-model="orderFilters.status" @change="loadOrders(1)">
              <option value="">All</option>
              <option value="PENDING">PENDING</option>
              <option value="FILLED">FILLED</option>
              <option value="CANCELLED">CANCELLED</option>
            </select>
          </label>
          <label>
            <span>Ticker</span>
            <input v-model.trim="orderFilters.ticker" placeholder="TSLA" @keyup.enter="loadOrders(1)" />
          </label>
          <button class="secondary-pill small-pill" type="button" @click="loadOrders(1)">Filter</button>
        </div>
        <div class="order-stack">
          <article v-for="order in orders.records || []" :key="order.orderId" class="order-row">
            <div>
              <strong>{{ order.ticker }}</strong>
              <p>{{ order.type }} · {{ order.side }}</p>
            </div>
            <div class="order-meta">
              <span>{{ number(order.quantity) }}</span>
              <span>{{ currency(order.price) }}</span>
              <em class="top-chip">{{ order.status }}</em>
              <small v-if="order.stopLossPrice || order.takeProfitPrice" class="order-protection">
                {{ order.stopLossPrice ? `SL ${currency(order.stopLossPrice)}` : "" }}
                {{ order.takeProfitPrice ? ` TP ${currency(order.takeProfitPrice)}` : "" }}
              </small>
              <button
                v-if="order.status === 'PENDING'"
                class="secondary-pill danger small-pill"
                type="button"
                @click="handleCancel(order.orderId)"
              >
                Cancel
              </button>
            </div>
          </article>
        </div>
        <div class="pager">
          <button class="secondary-pill small-pill" type="button" :disabled="orderPage <= 1" @click="loadOrders(orderPage - 1)">Previous</button>
          <span>Page {{ orderPage }} / {{ orderTotalPages }}</span>
          <button class="secondary-pill small-pill" type="button" :disabled="orderPage >= orderTotalPages" @click="loadOrders(orderPage + 1)">Next</button>
        </div>
      </section>
    </div>
  </AppShell>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import AppShell from "../components/AppShell.vue";
import { cancelOrder, fetchOrders, fetchTransactions } from "../api/portfolio";
import { useNotice } from "../composables/useNotice";

const transactions = ref({ records: [], total: 0 });
const orders = ref({ records: [], total: 0 });
const tradeFilters = reactive({ type: "", ticker: "" });
const orderFilters = reactive({ status: "", ticker: "" });
const tradePage = ref(1);
const orderPage = ref(1);
const pageSize = 6;
const { showNotice } = useNotice();

const loadTransactions = async (page = tradePage.value) => {
  tradePage.value = page;
  transactions.value = await fetchTransactions(1, {
    page,
    pageSize,
    type: tradeFilters.type || undefined,
    ticker: tradeFilters.ticker || undefined
  });
};

const loadOrders = async (page = orderPage.value) => {
  orderPage.value = page;
  orders.value = await fetchOrders(1, {
    page,
    pageSize,
    status: orderFilters.status || undefined,
    ticker: orderFilters.ticker || undefined
  });
};

const handleCancel = async (orderId) => {
  await cancelOrder(orderId);
  showNotice({
    title: "Order cancelled",
    message: `Order #${orderId} was cancelled before execution.`
  });
  await loadOrders(orderPage.value);
};

const tradeTotalPages = computed(() => Math.max(Math.ceil((transactions.value.total || 0) / pageSize), 1));
const orderTotalPages = computed(() => Math.max(Math.ceil((orders.value.total || 0) / pageSize), 1));

const currency = (value) =>
  new Intl.NumberFormat("en-US", { style: "currency", currency: "USD", maximumFractionDigits: 2 }).format(value || 0);
const number = (value) => Number(value || 0).toFixed(4);
const formatTime = (value) =>
  value ? new Intl.DateTimeFormat("en-US", { dateStyle: "medium", timeStyle: "short" }).format(new Date(value)) : "-";

onMounted(async () => {
  await loadTransactions();
  await loadOrders();
});
</script>
