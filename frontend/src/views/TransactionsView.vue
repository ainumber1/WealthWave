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
          <article
            v-for="item in transactions.records || []"
            :key="item.id"
            class="timeline-row timeline-row-selectable"
            :class="{ active: selectedTransactionId === item.id }"
            @click="selectTransaction(item)"
          >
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
        <section class="transaction-import-panel">
          <div class="section-head">
            <div>
              <div class="eyebrow">OCR Import</div>
              <h3>Import Order Screenshot</h3>
            </div>
            <div class="mini-chip soft">{{ selectedTransactionId ? `Selected #${selectedTransactionId}` : "Select a trade above" }}</div>
          </div>
          <p class="trade-note">
            Upload an order detail screenshot from a mainstream trading platform. We will extract the required fields and apply them to the selected trade record.
          </p>
          <div class="transaction-import-actions">
            <input ref="ocrInput" class="transaction-import-file" type="file" accept="image/*" @change="handleUploadImage" />
            <button class="secondary-pill" type="button" @click="triggerImagePicker">Upload Screenshot</button>
            <span class="mini-chip soft" v-if="ocrFileName">{{ ocrFileName }}</span>
          </div>
          <div class="field-grid transaction-ocr-grid">
            <label>
              <span>Ticker</span>
              <input v-model.trim="ocrForm.ticker" type="text" placeholder="AAPL" />
            </label>
            <label>
              <span>Side</span>
              <select v-model="ocrForm.type">
                <option value="BUY">BUY</option>
                <option value="SELL">SELL</option>
              </select>
            </label>
            <label>
              <span>Quantity</span>
              <input v-model.number="ocrForm.quantity" type="number" step="0.0001" min="0.0001" />
            </label>
            <label>
              <span>Price</span>
              <input v-model.number="ocrForm.price" type="number" step="0.0001" min="0.0001" />
            </label>
            <label>
              <span>Fee</span>
              <input v-model.number="ocrForm.fee" type="number" step="0.0001" min="0" />
            </label>
            <label>
              <span>Trade Time</span>
              <input v-model="ocrForm.tradeTime" type="datetime-local" />
            </label>
          </div>
          <label v-if="ocrRawText" class="transaction-ocr-raw">
            <span>OCR Text Preview</span>
            <textarea :value="ocrRawText" readonly rows="6"></textarea>
          </label>
          <div class="transaction-import-actions">
            <button
              class="primary-pill"
              type="button"
              :disabled="!selectedTransactionId"
              @click="applyOcrUpdate"
            >
              Apply to Selected Trade
            </button>
          </div>
        </section>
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
import { cancelOrder, fetchOrders, fetchTransactions, parseTransactionImage, updateTransaction } from "../api/portfolio";
import { useNotice } from "../composables/useNotice";

const transactions = ref({ records: [], total: 0 });
const orders = ref({ records: [], total: 0 });
const tradeFilters = reactive({ type: "", ticker: "" });
const orderFilters = reactive({ status: "", ticker: "" });
const tradePage = ref(1);
const orderPage = ref(1);
const pageSize = 6;
const { showNotice } = useNotice();
const selectedTransactionId = ref(null);
const ocrInput = ref(null);
const ocrFileName = ref("");
const ocrRawText = ref("");
const ocrForm = reactive({
  ticker: "",
  type: "BUY",
  quantity: 1,
  price: 0,
  fee: 0,
  tradeTime: ""
});

const loadTransactions = async (page = tradePage.value) => {
  tradePage.value = page;
  transactions.value = await fetchTransactions(1, {
    page,
    pageSize,
    type: tradeFilters.type || undefined,
    ticker: tradeFilters.ticker || undefined
  });
  if (!selectedTransactionId.value && transactions.value.records?.length) {
    selectTransaction(transactions.value.records[0]);
  }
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

const selectTransaction = (item) => {
  selectedTransactionId.value = item.id;
  ocrForm.ticker = item.ticker;
  ocrForm.type = item.type;
  ocrForm.quantity = Number(item.quantity || 0);
  ocrForm.price = Number(item.price || 0);
  ocrForm.fee = Number(item.fee || 0);
  ocrForm.tradeTime = toDateTimeLocal(item.tradeTime);
};

const toDateTimeLocal = (value) => {
  if (!value) {
    return "";
  }
  const date = new Date(value);
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  const hours = String(date.getHours()).padStart(2, "0");
  const minutes = String(date.getMinutes()).padStart(2, "0");
  return `${year}-${month}-${day}T${hours}:${minutes}`;
};

const triggerImagePicker = () => {
  ocrInput.value?.click();
};

const handleUploadImage = async (event) => {
  const file = event.target.files?.[0];
  if (!file) {
    return;
  }

  try {
    ocrFileName.value = file.name;
    const result = await parseTransactionImage(file);
    ocrForm.ticker = result.ticker || ocrForm.ticker;
    ocrForm.type = result.type || ocrForm.type;
    ocrForm.quantity = Number(result.quantity || ocrForm.quantity || 0);
    ocrForm.price = Number(result.price || ocrForm.price || 0);
    ocrForm.fee = Number(result.fee || 0);
    ocrForm.tradeTime = toDateTimeLocal(result.tradeTime);
    ocrRawText.value = result.rawText || "";
    showNotice({
      title: "Trade screenshot parsed",
      message: "The detected fields are ready to review and apply."
    });
  } catch (error) {
    showNotice({
      title: "Unable to parse screenshot",
      message: error.response?.data?.message || "OCR could not extract the required trade fields from this image.",
      tone: "error",
      duration: 3200
    });
  } finally {
    event.target.value = "";
  }
};

const applyOcrUpdate = async () => {
  if (!selectedTransactionId.value) {
    showNotice({
      title: "No trade selected",
      message: "Select a trade history item first, then apply the OCR result.",
      tone: "error",
      duration: 2800
    });
    return;
  }

  try {
    await updateTransaction(selectedTransactionId.value, {
      ticker: ocrForm.ticker,
      type: ocrForm.type,
      quantity: ocrForm.quantity,
      price: ocrForm.price,
      fee: ocrForm.fee,
      tradeTime: `${ocrForm.tradeTime}:00`
    });
    showNotice({
      title: "Trade updated",
      message: `Trade #${selectedTransactionId.value} was updated from the uploaded order screenshot.`
    });
    await loadTransactions(tradePage.value);
  } catch (error) {
    showNotice({
      title: "Unable to update trade",
      message: error.response?.data?.message || "Review the extracted values and try again.",
      tone: "error",
      duration: 3200
    });
  }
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
