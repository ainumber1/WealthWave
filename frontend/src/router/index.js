import { createRouter, createWebHistory } from "vue-router";
import DashboardView from "../views/DashboardView.vue";
import HoldingsView from "../views/HoldingsView.vue";
import MarketView from "../views/MarketView.vue";
import TransactionsView from "../views/TransactionsView.vue";

const routes = [
  { path: "/", redirect: "/dashboard" },
  { path: "/dashboard", component: DashboardView },
  { path: "/holdings", component: HoldingsView },
  { path: "/transactions", component: TransactionsView },
  { path: "/market", component: MarketView }
];

export default createRouter({
  history: createWebHistory(),
  routes
});
