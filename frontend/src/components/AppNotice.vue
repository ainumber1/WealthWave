<template>
  <transition name="notice-fade">
    <div v-if="noticeState.visible" class="notice-overlay" @click="closeNotice">
      <div class="notice-card" :class="noticeState.tone" @click.stop>
        <div class="eyebrow">Operation Feedback</div>
        <h3>{{ noticeState.title }}</h3>
        <p v-if="noticeState.message">{{ noticeState.message }}</p>
        <button class="secondary-pill small-pill" type="button" @click="closeNotice">Dismiss</button>
      </div>
    </div>
  </transition>
</template>

<script setup>
import { useNotice } from "../composables/useNotice";

const { noticeState, closeNotice } = useNotice();
</script>
