<script setup lang="ts">
import { RouterView } from 'vue-router'
</script>

<template>
  <!-- shows the page that matches the URL: /login or / -->
  <RouterView />
</template>

<style>
body {
  margin: 0;
  padding: 0 16px;
  font-family: system-ui, sans-serif;
  color: #222;
}

input,
button,
select {
  font: inherit;
  padding: 6px 10px;
}

.error {
  color: #c62828;
}

.info {
  color: #555;
}
</style>