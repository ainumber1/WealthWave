import axios from "axios";

const ALPHA_VANTAGE_API_KEY = "IX3RICCQG0THVYGH";

const alphaHttp = axios.create({
  baseURL: "/alpha-vantage",
  timeout: 15000
});

const withApiKey = (params = {}) => ({
  ...params,
  apikey: ALPHA_VANTAGE_API_KEY
});

export const fetchAlphaDailySeries = async (symbol) => {
  const { data } = await alphaHttp.get("/query", {
    params: withApiKey({
      function: "TIME_SERIES_DAILY",
      symbol,
      outputsize: "compact"
    })
  });
  return data;
};

export const fetchAlphaGlobalQuote = async (symbol) => {
  const { data } = await alphaHttp.get("/query", {
    params: withApiKey({
      function: "GLOBAL_QUOTE",
      symbol
    })
  });
  return data;
};

export const fetchAlphaCryptoDailySeries = async (symbol, market = "USD") => {
  const { data } = await alphaHttp.get("/query", {
    params: withApiKey({
      function: "DIGITAL_CURRENCY_DAILY",
      symbol,
      market
    })
  });
  return data;
};
