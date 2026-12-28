<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ points: { amount: number; label: string }[] }>()

const biggest = computed(() => Math.max(...props.points.map((point) => point.amount)))

function barHeight(amount: number) {
  if (amount <= 0) {
    return '0%'
  }
  return (amount / biggest.value) * 100 + '%'
}

function shade(index: number) {
  return 0.4 + (0.6 * (index + 1)) / props.points.length
}
</script>

<template>
  <div class="bars">
    <div v-for="(point, index) in points" :key="point.label" class="column" :title="point.label">
      <div class="bar" :style="{ height: barHeight(point.amount), opacity: shade(index) }"></div>
    </div>
  </div>
</template>

<style scoped>
.bars {
  display: flex;
  gap: 2px;
  height: 40px;
}

.column {
  display: flex;
  flex: 1;
  align-items: flex-end;
  max-width: 48px; /* with 2 or 3 weeks the bars would be too wide */
}

.bar {
  width: 100%;
  background: currentColor;
  border-radius: 3px 3px 0 0;
}
</style>