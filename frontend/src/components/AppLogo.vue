<script setup lang="ts">
// how tall the logo is, in pixels
defineProps<{ height: number }>()
</script>

<template>
  <span>
    <!-- Tabler shows only the one that fits the theme -->
    <img src="/logo-black.svg" alt="spend-to-sales" :style="{ height: height + 'px' }" class="hide-theme-dark" />
    <img src="/logo-white.svg" alt="spend-to-sales" :style="{ height: height + 'px' }" class="hide-theme-light" />
  </span>
</template>