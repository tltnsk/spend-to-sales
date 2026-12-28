<script setup lang="ts">
import { computed } from 'vue'

// a line through all points
const props = defineProps<{ points: { amount: number; label: string }[] }>()

const biggest = computed(() => Math.max(...props.points.map((point) => point.amount), 1))

// how wide the space between two points is
const step = computed(() => 100 / Math.max(props.points.length - 1, 1))

const line = computed(() =>
    props.points
        .map((point, index) => index * step.value + ',' + (38 - (Math.max(point.amount, 0) / biggest.value) * 36))
        .join(' '),
)
</script>

<template>
  <svg class="line" viewBox="0 0 100 40" preserveAspectRatio="none">
    <!-- the light color under the line -->
    <polygon :points="'0,40 ' + line + ' 100,40'" fill="currentColor" opacity="0.15" />
    <polyline
        :points="line"
        fill="none"
        stroke="currentColor"
        stroke-width="2"
        stroke-linejoin="round"
        vector-effect="non-scaling-stroke"
    />
    <!-- invisible columns, only for the text when you hover -->
    <rect
        v-for="(point, index) in points"
        :key="point.label"
        :x="(index - 0.5) * step"
        y="0"
        :width="step"
        height="40"
        fill="transparent"
    >
      <title>{{ point.label }}</title>
    </rect>
  </svg>
</template>

<style scoped>
.line {
  display: block;
  width: 100%;
  height: 40px;
}
</style>