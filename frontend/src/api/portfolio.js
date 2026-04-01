import { http } from "./http";

export const fetchPortfolios = async () => {
  const { data } = await http.get("/portfolios");
  return data.data ?? [];
};

export const fetchPortfolioDetail = async (id) => {
  const { data } = await http.get(`/portfolios/${id}`);
  return data.data;
};

export const fetchHoldings = async (portfolioId, params = {}) => {
  const { data } = await http.get(`/portfolios/${portfolioId}/holdings`, { params });
  return data.data;
};

export const deleteHolding = async (portfolioId, ticker) => {
  const { data } = await http.delete(`/portfolios/${portfolioId}/holdings/${ticker}`);
  return data;
};

export const createPortfolio = async (payload) => {
  const { data } = await http.post("/portfolios", payload);
  return data.data;
};

export const buyAsset = async (payload) => {
  const { data } = await http.post("/transactions/buy", payload);
  return data;
};

export const sellAsset = async (payload) => {
  const { data } = await http.post("/transactions/sell", payload);
  return data;
};

export const fetchTransactions = async (portfolioId, params = {}) => {
  const { data } = await http.get("/transactions", { params: { portfolioId, ...params } });
  return data.data;
};

export const parseTransactionImage = async (file) => {
  const formData = new FormData();
  formData.append("file", file);
  const { data } = await http.post("/transactions/ocr", formData, {
    headers: {
      "Content-Type": "multipart/form-data"
    }
  });
  return data.data;
};

export const updateTransaction = async (transactionId, payload) => {
  const { data } = await http.patch(`/transactions/${transactionId}`, payload);
  return data.data;
};

export const createOrder = async (payload) => {
  const { data } = await http.post("/orders", payload);
  return data;
};

export const createProtectionOrders = async (payload) => {
  const { data } = await http.post("/orders/protection", payload);
  return data;
};

export const fetchOrders = async (portfolioId, params = {}) => {
  const { data } = await http.get("/orders", { params: { portfolioId, ...params } });
  return data.data;
};

export const cancelOrder = async (orderId) => {
  const { data } = await http.patch(`/orders/${orderId}/cancel`);
  return data;
};

export const fetchQuote = async (ticker) => {
  const { data } = await http.get("/market/quote", { params: { ticker } });
  return data.data;
};

export const fetchMarketAssets = async () => {
  const { data } = await http.get("/market/assets");
  return data.data ?? [];
};

export const fetchMarketSeries = async (ticker) => {
  const { data } = await http.get("/market/series", { params: { ticker } });
  return data.data;
};
