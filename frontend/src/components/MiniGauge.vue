<script setup lang="ts">
// percent = how much of it is filled
const props = defineProps<{ percent: number }>()

function filled() {
  return Math.min(Math.max(props.percent, 0), 100)
}
</script>

<template>
  <svg viewBox="0 0 100 56" width="84">
    <!-- first the gray half circle, then the colored one on top -->
    <path class="track" d="M 8 50 A 42 42 0 0 1 92 50" />
    <path
        v-if="filled() > 0"
        d="M 8 50 A 42 42 0 0 1 92 50"
        stroke="currentColor"
        pathLength="100"
        :stroke-dasharray="filled() + ' 200'"
    />
  </svg>
</template>

<style scoped>
path {
  fill: none;
  stroke-width: 9;
  stroke-linecap: round;
}

.track {
  stroke: var(--tblr-border-color);
}
</style>