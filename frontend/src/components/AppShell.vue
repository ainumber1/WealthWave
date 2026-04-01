<template>
  <div class="app-shell">
    <aside class="side-nav">
      <div class="brand-block">
        <h1>WealthWave</h1>
      </div>
      <nav class="nav-links">
        <RouterLink v-for="item in navItems" :key="item.to" :to="item.to" class="nav-link">
          <span class="nav-icon">{{ item.icon }}</span>
          <span>{{ item.label }}</span>
        </RouterLink>
      </nav>
    </aside>
    <div class="content-shell">
      <header class="top-bar">
        <div>
          <div class="eyebrow">Sovereign Gallery</div>
          <h2>{{ title }}</h2>
        </div>
        <div class="top-bar-meta">
          <div class="avatar">WW</div>
        </div>
      </header>
      <main class="page-body">
        <slot />
      </main>
    </div>
  </div>
</template>

<script setup>

const props = defineProps({
  title: {
    type: String,
    required: true
  }
});

const navItems = [
  { to: "/dashboard", label: "Dashboard", icon: "◫" },
  { to: "/holdings", label: "Holdings", icon: "◎" },
  { to: "/transactions", label: "Transactions", icon: "▤" },
  { to: "/market", label: "Market", icon: "◌" }
];
</script>
