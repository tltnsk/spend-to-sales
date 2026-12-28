<script setup lang="ts">
defineProps<{ percent: number }>()
</script>

<template>
  <div class="ring">
    <svg viewBox="0 0 56 56" width="56">
      <circle class="track" cx="28" cy="28" r="24" />
      <circle
          v-if="percent > 0"
          cx="28"
          cy="28"
          r="24"
          stroke="currentColor"
          pathLength="100"
          :stroke-dasharray="percent + ' 200'"
      />
    </svg>
    <slot />
  </div>
</template>

<style scoped>
.ring {
  display: grid;
  place-items: center;
}

/* the ring and the icon are in the same place */
.ring > * {
  grid-area: 1 / 1;
}

circle {
  fill: none;
  stroke-width: 5;
  stroke-linecap: round;
  transform: rotate(-90deg);
  transform-origin: center;
}

.track {
  stroke: var(--tblr-border-color);
}
</style>