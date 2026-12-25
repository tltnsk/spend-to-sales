<script setup lang="ts">
import { computed } from 'vue'

// the customers page gives us its list, so we don't load it again
const props = defineProps<{
  customers: { channel: string | null; orders: number }[]
}>()

interface ChannelRow {
  channel: string
  signups: number
  buyers: number
  percent: number
}

// one row per channel, the best one first
const rows = computed(() => {
  const names = new Set(props.customers.map((customer) => customer.channel ?? 'Unknown'))
  const result = [...names].map(countChannel)
  return result.sort((a, b) => b.percent - a.percent || b.signups - a.signups)
})

// 3 people signed up and 2 of them bought -> 67%
function countChannel(channel: string): ChannelRow {
  const people = props.customers.filter((customer) => (customer.channel ?? 'Unknown') === channel)
  const buyers = people.filter((customer) => customer.orders > 0).length
  return {
    channel,
    signups: people.length,
    buyers,
    percent: Math.round((buyers / people.length) * 100),
  }
}
</script>

<template>
  <div class="card mt-4">
    <div class="card-header">
      <h3 class="card-title">Who buys after signing up?</h3>
    </div>
    <div class="card-body">
      <div v-for="row in rows" :key="row.channel" class="mb-3">
        <div class="d-flex mb-1">
          <span>{{ row.channel }}</span>
          <span class="ms-auto text-nowrap">
            <strong>{{ row.percent }}%</strong>
            <span class="text-secondary"> ({{ row.buyers }} of {{ row.signups }})</span>
          </span>
        </div>
        <div class="progress">
          <div class="progress-bar bg-blue" :style="{ width: row.percent + '%' }"></div>
        </div>
      </div>
    </div>
  </div>
</template>