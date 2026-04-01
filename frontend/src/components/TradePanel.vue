<template>
  <section class="panel trade-panel">
    <div class="section-head">
      <div>
        <div class="eyebrow">Execution</div>
        <h3>Trading Actions</h3>
      </div>
      <div class="ticket-meta">
        <div class="mini-chip">{{ currentQuote ? `Last ${currency(currentQuote.price)}` : "Loading quote" }}</div>
        <div class="mini-chip soft">Fee {{ currency(tradeForm.fee) }}</div>
      </div>
    </div>
    <div class="ticket-strip">
      <button
        v-for="asset in marketAssets"
        :key="`quick-${asset.ticker}`"
        class="ticker-quick"
        :class="{ active: tradeForm.ticker === asset.ticker }"
        type="button"
        @click="pickAsset(asset.ticker)"
      >
        {{ asset.ticker }}
      </button>
    </div>
    <div class="trade-layout">
      <form class="trade-form" @submit.prevent="submitTrade">
        <div class="ticket-title-row">
          <div>
            <div class="eyebrow">Quick Trade</div>
            <h4>Instant Buy/Sell</h4>
          </div>
          <span class="top-chip">Market Fill</span>
        </div>
        <div class="field-grid">
          <label>
            <span>Ticker</span>
            <select v-model="tradeForm.ticker" @change="handleTickerChange">
              <option v-for="asset in marketAssets" :key="asset.ticker" :value="asset.ticker">{{ asset.ticker }} · {{ asset.name }}</option>
            </select>
          </label>
          <label>
            <span>Quantity</span>
            <input v-model.number="tradeForm.quantity" type="number" step="0.0001" min="0.0001" inputmode="decimal" />
          </label>
          <label>
            <span>Execution Price</span>
            <input :value="currency(currentQuote?.price)" type="text" readonly />
          </label>
          <label>
            <span>Fixed Fee</span>
            <input :value="currency(tradeForm.fee)" type="text" readonly />
          </label>
          <label>
            <span>Stop Loss</span>
            <input v-model.number="tradeForm.stopLossPrice" type="number" step="0.0001" min="0.0001" inputmode="decimal" placeholder="Optional" />
          </label>
          <label>
            <span>Take Profit</span>
            <input v-model.number="tradeForm.takeProfitPrice" type="number" step="0.0001" min="0.0001" inputmode="decimal" placeholder="Optional" />
          </label>
        </div>
        <div class="action-row">
          <button class="primary-pill" type="button" @click="handleBuy">Buy</button>
          <button class="secondary-pill danger" type="button" @click="handleSell">Sell</button>
        </div>
        <p class="trade-note">Instant trades use the latest market quote and a fixed fee. Quantities are customizable. Use the order ticket for custom pricing.</p>
      </form>

      <form class="trade-form order-form" @submit.prevent="submitOrder">
        <div class="ticket-title-row">
          <div>
            <div class="eyebrow">Order Ticket</div>
            <h4>Create Order</h4>
          </div>
          <span class="top-chip">Limit / Market</span>
        </div>
        <div class="field-grid">
          <label>
            <span>Ticker</span>
            <select v-model="orderForm.ticker">
              <option v-for="asset in marketAssets" :key="`order-${asset.ticker}`" :value="asset.ticker">{{ asset.ticker }} · {{ asset.name }}</option>
            </select>
          </label>
          <label>
            <span>Order Type</span>
            <select v-model="orderForm.type">
              <option value="LIMIT">LIMIT</option>
              <option value="MARKET">MARKET</option>
            </select>
          </label>
          <label>
            <span>Side</span>
            <select v-model="orderForm.side">
              <option value="BUY">BUY</option>
              <option value="SELL">SELL</option>
            </select>
          </label>
          <label>
            <span>Quantity</span>
            <input v-model.number="orderForm.quantity" type="number" step="0.0001" min="0.0001" />
          </label>
          <label>
            <span>Limit Price</span>
            <input v-model.number="orderForm.price" type="number" step="0.0001" min="0.0001" />
          </label>
          <label>
            <span>Trigger Type</span>
            <select v-model="orderForm.triggerType">
              <option value="NONE">NONE</option>
              <option value="STOP_LOSS">STOP_LOSS</option>
              <option value="TAKE_PROFIT">TAKE_PROFIT</option>
            </select>
          </label>
          <label>
            <span>Trigger Price</span>
            <input v-model.number="orderForm.triggerPrice" type="number" step="0.0001" min="0.0001" />
          </label>
          <label>
            <span>Stop Loss</span>
            <input v-model.number="orderForm.stopLossPrice" type="number" step="0.0001" min="0.0001" placeholder="Optional" />
          </label>
          <label>
            <span>Take Profit</span>
            <input v-model.number="orderForm.takeProfitPrice" type="number" step="0.0001" min="0.0001" placeholder="Optional" />
          </label>
        </div>
        <button class="secondary-pill" type="submit">Create Order</button>
      </form>
    </div>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from "vue";
import { buyAsset, createOrder, fetchMarketAssets, fetchQuote, sellAsset } from "../api/portfolio";
import { useNotice } from "../composables/useNotice";

const emit = defineEmits(["refresh"]);
const { showNotice } = useNotice();
const currentQuote = ref(null);
const marketAssets = ref([]);

const tradeForm = reactive({
  portfolioId: 1,
  ticker: "AAPL",
  quantity: 10,
  price: 0,
  fee: 1,
  stopLossPrice: null,
  takeProfitPrice: null
});

const orderForm = reactive({
  portfolioId: 1,
  ticker: "AAPL",
  type: "LIMIT",
  side: "BUY",
  quantity: 10,
  price: 175,
  triggerType: "NONE",
  triggerPrice: null,
  stopLossPrice: null,
  takeProfitPrice: null
});

const syncOrderBase = () => {
  orderForm.portfolioId = tradeForm.portfolioId;
};

const loadQuote = async (ticker = tradeForm.ticker) => {
  currentQuote.value = await fetchQuote(ticker);
  tradeForm.price = Number(currentQuote.value?.price || 0);
};

const handleTickerChange = async () => {
  orderForm.ticker = tradeForm.ticker;
  await loadQuote(tradeForm.ticker);
};

const pickAsset = async (ticker) => {
  tradeForm.ticker = ticker;
  orderForm.ticker = ticker;
  await loadQuote(ticker);
};

const currency = (value) =>
  new Intl.NumberFormat("en-US", { style: "currency", currency: "USD", maximumFractionDigits: 2 }).format(value || 0);

const protectionSummary = (stopLossPrice, takeProfitPrice) => {
  const parts = [];
  if (stopLossPrice) {
    parts.push(`Stop loss ${currency(stopLossPrice)}`);
  }
  if (takeProfitPrice) {
    parts.push(`Take profit ${currency(takeProfitPrice)}`);
  }
  return parts.length ? ` Protective orders attached: ${parts.join(", ")}.` : "";
};

const handleBuy = async () => {
  try {
    syncOrderBase();
    await loadQuote(tradeForm.ticker);
    await buyAsset({ ...tradeForm });
    showNotice({
      title: "Buy executed",
      message: `${tradeForm.ticker} was bought at ${currency(tradeForm.price)} with a fee of ${currency(tradeForm.fee)}.${protectionSummary(tradeForm.stopLossPrice, tradeForm.takeProfitPrice)}`
    });
    emit("refresh");
  } catch (error) {
    showNotice({
      title: "Buy failed",
      message: error.response?.data?.message || "Buy request failed. Please try again.",
      tone: "error",
      duration: 3200
    });
  }
};

const handleSell = async () => {
  try {
    syncOrderBase();
    await loadQuote(tradeForm.ticker);
    await sellAsset({ ...tradeForm });
    showNotice({
      title: "Sell executed",
      message: `${tradeForm.ticker} was sold at ${currency(tradeForm.price)}.`
    });
    emit("refresh");
  } catch (error) {
    showNotice({
      title: "Sell failed",
      message: error.response?.data?.message || "Sell request failed. Please review holdings and try again.",
      tone: "error",
      duration: 3200
    });
  }
};

const submitTrade = () => {};

const submitOrder = async () => {
  try {
    syncOrderBase();
    const result = await createOrder({ ...orderForm });
    showNotice({
      title: "Order created",
      message: `${orderForm.ticker} ${orderForm.side} ${orderForm.type} order status: ${result.data?.status || "PENDING"}.${protectionSummary(orderForm.stopLossPrice, orderForm.takeProfitPrice)}`
    });
    emit("refresh");
  } catch (error) {
    showNotice({
      title: "Order creation failed",
      message: error.response?.data?.message || "Unable to create order. Please review the inputs.",
      tone: "error",
      duration: 3200
    });
  }
};

onMounted(async () => {
  marketAssets.value = await fetchMarketAssets();
  if (marketAssets.value.length) {
    tradeForm.ticker = marketAssets.value[0].ticker;
    orderForm.ticker = marketAssets.value[0].ticker;
  }
  await loadQuote(tradeForm.ticker);
});
</script>
