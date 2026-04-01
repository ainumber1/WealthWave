<template>
  <article class="summary-card" :class="tone">
    <div class="eyebrow">{{ label }}</div>
    <h3>{{ value }}</h3>
    <p>{{ hint }}</p>
  </article>
</template>

<script setup>
defineProps({
  label: String,
  value: String,
  hint: String,
  tone: {
    type: String,
    default: ""
  }
});
</script>
