import { computed, reactive, readonly } from "vue";
import { fetchAlphaCryptoDailySeries, fetchAlphaDailySeries, fetchAlphaGlobalQuote } from "../api/alphaVantage";
import { fetchHoldings, fetchPortfolioDetail, fetchTransactions } from "../api/portfolio";

const PORTFOLIO_ID = 1;
const BASIS_DATE = "2026-03-01";
const HISTORY_POINTS = 12;
const QUOTE_REFRESH_MS = 90000;
const HISTORY_CACHE_MS = 1000 * 60 * 60 * 12;
const QUOTE_CACHE_MS = 1000 * 60 * 15;

const seededAssets = {
  BTC: { ticker: "BTC", assetName: "Bitcoin", assetType: "CRYPTO", quantity: 1.2845 },
  ETH: { ticker: "ETH", assetName: "Ethereum", assetType: "CRYPTO", quantity: 9.75 },
  BND: { ticker: "BND", assetName: "Vanguard Total Bond Market ETF", assetType: "BOND", quantity: 420 },
  VXUS: { ticker: "VXUS", assetName: "Vanguard Total International Stock ETF", assetType: "FUND", quantity: 365 }
};

const assetPresentation = {
  AAPL: { icon: "A", sector: "Consumer Electronics", theme: "Technology", tone: "stock", assetType: "STOCK", assetName: "Apple Inc." },
  TSLA: { icon: "T", sector: "Mobility Technology", theme: "EV Platforms", tone: "stock", assetType: "STOCK", assetName: "Tesla, Inc." },
  C: { icon: "C", sector: "Financial Services", theme: "Global Banking", tone: "stock", assetType: "STOCK", assetName: "Citigroup Inc." },
  BND: { icon: "◫", sector: "US Aggregate Bonds", theme: "Core Fixed Income", tone: "bond", assetType: "BOND", assetName: "Vanguard Total Bond Market ETF" },
  VXUS: { icon: "◎", sector: "International Equity Fund", theme: "Global Diversification", tone: "fund", assetType: "FUND", assetName: "Vanguard Total International Stock ETF" },
  CASHX: { icon: "$", sector: "Cash Reserve", theme: "Liquidity Sleeve", tone: "cash", assetType: "CASH", assetName: "USD Liquidity Reserve" },
  BTC: { icon: "₿", sector: "Crypto · Digital Gold", theme: "Store of Value", tone: "crypto", assetType: "CRYPTO", assetName: "Bitcoin" },
  ETH: { icon: "Ξ", sector: "Crypto · Smart Contracts", theme: "Network Infrastructure", tone: "crypto", assetType: "CRYPTO", assetName: "Ethereum" }
};

const classDisplay = {
  STOCK: "Stocks",
  BOND: "Bonds",
  CRYPTO: "Crypto",
  CASH: "Cash",
  FUND: "Funds"
};

const allocationPalette = {
  STOCK: "#061a2f",
  BOND: "#b7d2f4",
  CASH: "#8ca3c1",
  CRYPTO: "#0d9149",
  FUND: "#5f7ea5"
};

const state = reactive({
  loading: false,
  loaded: false,
  latestRefreshAt: "",
  portfolio: null,
  holdings: [],
  transactions: [],
  historyByTicker: {},
  latestByTicker: {},
  errors: []
});

const historyCache = new Map();
const quoteCache = new Map();
let refreshPromise = null;
let liveTimer = null;
let liveConsumers = 0;

const readCached = (cache, key, ttl) => {
  const entry = cache.get(key);
  if (!entry) {
    return null;
  }
  if (Date.now() - entry.timestamp > ttl) {
    cache.delete(key);
    return null;
  }
  return entry.value;
};

const writeCached = (cache, key, value) => {
  cache.set(key, { value, timestamp: Date.now() });
  return value;
};

const inferredType = (holding) => {
  const ticker = String(holding?.ticker || "").toUpperCase();
  if (ticker === "CASHX" || ticker === "USDX" || ticker === "MMF") {
    return "CASH";
  }
  if (["BTC", "ETH", "SOL", "XRP", "DOGE"].includes(ticker)) {
    return "CRYPTO";
  }
  if (["BND", "AGG", "TLT", "IEF"].includes(ticker)) {
    return "BOND";
  }
  if (["VXUS", "VOO", "QQQ"].includes(ticker) || ticker.includes("ETF") || ticker.includes("FUND")) {
    return "FUND";
  }
  return String(holding?.assetType || assetPresentation[ticker]?.assetType || "STOCK").toUpperCase();
};

const isCryptoTicker = (ticker) => inferredType({ ticker }) === "CRYPTO";

const parseEquitySeries = (payload) => {
  const rows = payload?.["Time Series (Daily)"];
  if (!rows) {
    return [];
  }
  return Object.entries(rows)
    .map(([date, values]) => ({
      date,
      close: Number(values["4. close"] || 0)
    }))
    .sort((a, b) => a.date.localeCompare(b.date));
};

const parseCryptoSeries = (payload) => {
  const rows = payload?.["Time Series (Digital Currency Daily)"];
  if (!rows) {
    return [];
  }
  return Object.entries(rows)
    .map(([date, values]) => ({
      date,
      close: Number(values["4b. close (USD)"] || values["4a. close (USD)"] || values["4. close"] || 0)
    }))
    .sort((a, b) => a.date.localeCompare(b.date));
};

const resolveBasisPoint = (series = []) => {
  if (!series.length) {
    return null;
  }
  const exactOrNext = series.find((item) => item.date >= BASIS_DATE);
  return exactOrNext || series[series.length - 1];
};

const tailPoints = (series = [], count = HISTORY_POINTS) => series.slice(-count);

const normalizeHistoryPoints = (series = []) => {
  const points = tailPoints(series);
  if (!points.length) {
    return [];
  }
  const first = Number(points[0]?.close || 1);
  return points.map((point) => ({
    date: point.date,
    close: Number(point.close || 0),
    normalized: first ? Number(point.close || 0) / first : 1
  }));
};

const buildFlatSeries = (startValue = 1) => {
  return Array.from({ length: HISTORY_POINTS }, (_, index) => ({
    label: `P${index + 1}`,
    value: Number(startValue || 1)
  }));
};

const fetchTickerHistory = async (ticker) => {
  const cached = readCached(historyCache, ticker, HISTORY_CACHE_MS);
  if (cached) {
    return cached;
  }

  try {
    const payload = isCryptoTicker(ticker)
      ? await fetchAlphaCryptoDailySeries(ticker)
      : await fetchAlphaDailySeries(ticker);
    const series = isCryptoTicker(ticker) ? parseCryptoSeries(payload) : parseEquitySeries(payload);
    return writeCached(historyCache, ticker, series);
  } catch {
    return [];
  }
};

const fetchLatestTickerPrice = async (ticker, fallbackPrice = 0) => {
  const cached = readCached(quoteCache, ticker, QUOTE_CACHE_MS);
  if (cached != null) {
    return cached;
  }

  try {
    if (isCryptoTicker(ticker)) {
      const series = state.historyByTicker[ticker] || (await fetchTickerHistory(ticker));
      const latest = Number(series[series.length - 1]?.close || fallbackPrice || 0);
      return writeCached(quoteCache, ticker, latest);
    }

    const payload = await fetchAlphaGlobalQuote(ticker);
    const latest = Number(payload?.["Global Quote"]?.["05. price"] || fallbackPrice || 0);
    return writeCached(quoteCache, ticker, latest);
  } catch {
    return Number(fallbackPrice || 0);
  }
};

const buildSeededHoldings = (backendRecords = [], portfolioCash = 0) => {
  const existing = new Set(backendRecords.map((item) => String(item.ticker || "").toUpperCase()));
  const seeded = Object.values(seededAssets)
    .filter((item) => !existing.has(item.ticker))
    .map((item) => ({ ...item }));

  return [
    ...backendRecords,
    ...seeded,
    {
      ticker: "CASHX",
      assetName: assetPresentation.CASHX.assetName,
      assetType: "CASH",
      quantity: Number(portfolioCash || 0),
      avgPrice: 1,
      cost: Number(portfolioCash || 0),
      currentPrice: 1,
      marketValue: Number(portfolioCash || 0),
      profit: 0,
      profitRate: 0
    }
  ];
};

const refreshModel = async ({ force = false } = {}) => {
  if (refreshPromise && !force) {
    return refreshPromise;
  }

  refreshPromise = (async () => {
    state.loading = true;
    state.errors = [];

    const [portfolio, holdingsPage, transactionsPage] = await Promise.all([
      fetchPortfolioDetail(PORTFOLIO_ID),
      fetchHoldings(PORTFOLIO_ID, { page: 1, pageSize: 50 }),
      fetchTransactions(PORTFOLIO_ID, { page: 1, pageSize: 100 })
    ]);

    state.portfolio = portfolio;
    state.transactions = transactionsPage?.records || [];
    state.holdings = buildSeededHoldings(holdingsPage?.records || [], portfolio?.cash || 0);

    const tickers = state.holdings
      .map((item) => String(item.ticker || "").toUpperCase())
      .filter((ticker) => ticker && ticker !== "CASHX");

    const uniqueTickers = [...new Set(tickers)];
    const historyEntries = await Promise.all(uniqueTickers.map(async (ticker) => [ticker, await fetchTickerHistory(ticker)]));
    state.historyByTicker = Object.fromEntries(historyEntries);

    const quoteEntries = await Promise.all(
      uniqueTickers.map(async (ticker) => {
        const fallback = state.holdings.find((item) => String(item.ticker || "").toUpperCase() === ticker)?.currentPrice || 0;
        return [ticker, await fetchLatestTickerPrice(ticker, fallback)];
      })
    );
    state.latestByTicker = Object.fromEntries(quoteEntries);
    state.latestRefreshAt = new Date().toISOString();
    state.loaded = true;
    state.loading = false;
    refreshPromise = null;
  })().catch((error) => {
    state.loading = false;
    refreshPromise = null;
    throw error;
  });

  return refreshPromise;
};

const refreshLatestPrices = async () => {
  if (!state.loaded) {
    return refreshModel();
  }

  const entries = await Promise.all(
    normalizedHoldings.value
      .filter((item) => item.ticker !== "CASHX")
      .map(async (item) => [item.ticker, await fetchLatestTickerPrice(item.ticker, item.currentPrice)])
  );

  state.latestByTicker = {
    ...state.latestByTicker,
    ...Object.fromEntries(entries)
  };
  state.latestRefreshAt = new Date().toISOString();
};

const normalizedHoldings = computed(() => {
  return (state.holdings || []).map((holding) => {
    const ticker = String(holding.ticker || "").toUpperCase();
    const type = inferredType(holding);
    const presentation = assetPresentation[ticker] || {};
    const series = state.historyByTicker[ticker] || [];
    const basisPoint = resolveBasisPoint(series);
    const fallbackAvgPrice = Number(holding.avgPrice || holding.cost || 0);
    const avgPrice = type === "CASH" ? 1 : Number(fallbackAvgPrice || basisPoint?.close || 0);
    const quantity = Number(holding.quantity || 0);
    const currentPrice = type === "CASH"
      ? 1
      : Number(state.latestByTicker[ticker] || series[series.length - 1]?.close || holding.currentPrice || avgPrice || 0);
    const cost = Number(holding.cost || quantity * avgPrice || 0);
    const marketValue = type === "CASH" ? Number(state.portfolio?.cash || 0) : quantity * currentPrice;
    const profit = marketValue - cost;
    const profitRate = cost ? profit / cost : 0;

    return {
      ...holding,
      ticker,
      assetName: holding.assetName || presentation.assetName || ticker,
      assetType: type,
      quantity,
      avgPrice,
      cost,
      currentPrice,
      marketValue,
      profit,
      profitRate,
      basisDate: basisPoint?.date || BASIS_DATE,
      basisPrice: Number(basisPoint?.close || avgPrice || 0),
      history: normalizeHistoryPoints(series)
    };
  });
});

const holdingsByType = computed(() => {
  return normalizedHoldings.value.reduce((acc, item) => {
    const key = item.assetType;
    if (!acc[key]) {
      acc[key] = [];
    }
    acc[key].push(item);
    return acc;
  }, {});
});

const portfolioSummary = computed(() => {
  const cashHolding = normalizedHoldings.value.find((item) => item.assetType === "CASH");
  const holdingsExCash = normalizedHoldings.value.filter((item) => item.assetType !== "CASH");
  const cash = Number(cashHolding?.marketValue || state.portfolio?.cash || 0);
  const holdingsValue = holdingsExCash.reduce((sum, item) => sum + Number(item.marketValue || 0), 0);
  const totalValue = holdingsValue + cash;
  const cost = holdingsExCash.reduce((sum, item) => sum + Number(item.cost || 0), 0) + cash;
  const profit = totalValue - cost;

  return {
    description: "Live pricing refreshes the portfolio while the March 2026 basis anchors unrealized performance.",
    cash,
    holdingsValue,
    totalValue,
    cost,
    profit,
    profitRate: cost ? profit / cost : 0
  };
});

const allocationItems = computed(() => {
  const total = Math.max(portfolioSummary.value.totalValue, 1);
  return Object.entries(classDisplay).map(([type, label]) => {
    const value = (holdingsByType.value[type] || []).reduce((sum, item) => sum + Number(item.marketValue || 0), 0);
    return {
      key: type,
      label,
      ratio: value / total,
      value,
      color: allocationPalette[type],
      percentLabel: `${((value / total) * 100).toFixed(0)}%`
    };
  });
});

const allocationGradient = computed(() => {
  let offset = 0;
  const stops = allocationItems.value.map((item) => {
    const start = Math.round(offset * 100);
    offset += item.ratio;
    const end = Math.round(offset * 100);
    return `${item.color} ${start}% ${end}%`;
  });
  return `conic-gradient(${stops.join(", ")})`;
});

const allocationRiskScore = computed(() => {
  const riskWeights = { STOCK: 0.82, BOND: 0.32, CRYPTO: 0.94, CASH: 0.08, FUND: 0.48 };
  return Math.round(
    allocationItems.value.reduce((sum, item) => sum + item.ratio * (riskWeights[item.key] || 0.4), 0) * 100
  );
});

const performanceHistoryByType = computed(() => {
  return Object.keys(classDisplay).reduce((result, type) => {
    const members = (holdingsByType.value[type] || []).filter((item) => item.history?.length);
    if (!members.length) {
      if (type === "CASH") {
        result[type] = buildFlatSeries(1);
      } else {
        result[type] = [];
      }
      return result;
    }

    const weighted = members.map((item) => ({
      weight: Number(item.cost || item.marketValue || 0),
      points: item.history
    }));
    const denominator = Math.max(weighted.reduce((sum, item) => sum + item.weight, 0), 1);
    const labels = tailPoints(weighted[0].points, HISTORY_POINTS).map((point) =>
      point.date.slice(5).replace("-", " ")
    );

    result[type] = labels.map((label, index) => {
      const value = weighted.reduce((sum, item) => {
        const point = item.points[index] || item.points[item.points.length - 1];
        return sum + item.weight * Number(point?.normalized || 1);
      }, 0) / denominator;
      return { label, value };
    });
    return result;
  }, {});
});

const recentActivityByType = computed(() => {
  const transactionActivity = Object.keys(classDisplay).reduce((result, type) => {
    const items = state.transactions
      .filter((item) => inferredType(item) === type)
      .sort((a, b) => new Date(b.tradeTime) - new Date(a.tradeTime))
      .slice(0, 4)
      .map((item) => ({
        title: `${item.type === "BUY" ? "Added" : "Reduced"} ${item.ticker}`,
        subtitle: `${Number(item.quantity || 0).toFixed(inferredType(item) === "CRYPTO" ? 4 : 2)} units at ${Number(item.price || 0).toLocaleString("en-US", {
          style: "currency",
          currency: "USD",
          maximumFractionDigits: 2
        })}`,
        amount: item.type === "BUY" ? -Math.abs(Number(item.amount || 0)) : Math.abs(Number(item.amount || 0)),
        timestamp: new Date(item.tradeTime).toLocaleDateString("en-US", { month: "short", day: "numeric" }),
        icon: type === "CRYPTO" ? "₿" : type === "BOND" ? "◫" : type === "FUND" ? "◎" : type === "CASH" ? "$" : "◆",
        tone: type.toLowerCase()
      }));
    result[type] = items;
    return result;
  }, {});

  Object.keys(classDisplay).forEach((type) => {
    if (transactionActivity[type]?.length) {
      return;
    }

    transactionActivity[type] = (holdingsByType.value[type] || [])
      .filter((item) => item.assetType !== "CASH")
      .slice(0, 4)
      .map((item) => ({
        title: `Marked ${item.ticker}`,
        subtitle: `Latest price synced against ${item.basisDate} basis`,
        amount: item.profit,
        timestamp: "LIVE",
        icon: type === "CRYPTO" ? "₿" : type === "BOND" ? "◫" : type === "FUND" ? "◎" : type === "CASH" ? "$" : "◆",
        tone: type.toLowerCase()
      }));

    if (!transactionActivity[type].length && type === "CASH") {
      transactionActivity[type] = [
        {
          title: "Cash reserve synced",
          subtitle: "Available cash reflected from the live portfolio balance",
          amount: Number(state.portfolio?.cash || 0),
          timestamp: "LIVE",
          icon: "$",
          tone: "cash"
        }
      ];
    }
  });

  return transactionActivity;
});

const topHoldings = computed(() =>
  normalizedHoldings.value
    .filter((item) => item.assetType !== "CASH")
    .sort((a, b) => Number(b.marketValue || 0) - Number(a.marketValue || 0))
    .slice(0, 4)
);

const realizedProfits = computed(() =>
  (state.transactions || []).reduce((sum, item) => sum + Number(item.realizedProfit || 0), 0)
);

const sentimentScore = computed(() => {
  const base = Math.min(Math.max(Math.round(portfolioSummary.value.profitRate * 200 + 40), 18), 92);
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

export const usePortfolioMarketModel = () => {
  const startLivePricing = () => {
    liveConsumers += 1;
    if (!liveTimer) {
      liveTimer = setInterval(() => {
        refreshLatestPrices().catch(() => {});
      }, QUOTE_REFRESH_MS);
    }

    return () => {
      liveConsumers = Math.max(liveConsumers - 1, 0);
      if (!liveConsumers && liveTimer) {
        clearInterval(liveTimer);
        liveTimer = null;
      }
    };
  };

  return {
    state: readonly(state),
    refreshModel,
    refreshLatestPrices,
    startLivePricing,
    normalizedHoldings,
    portfolioSummary,
    allocationItems,
    allocationGradient,
    allocationRiskScore,
    performanceHistoryByType,
    recentActivityByType,
    topHoldings,
    realizedProfits,
    sentimentScore,
    sentimentLabel,
    assetPresentation,
    inferredType,
    classDisplay,
    basisDate: BASIS_DATE
  };
};
