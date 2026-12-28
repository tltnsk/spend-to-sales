<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { apiGet } from '@/api'
import { euro } from '@/euro'
import TopCustomers from '@/components/TopCustomers.vue'
import { IconCash, IconSpeakerphone, IconTrophy } from '@tabler/icons-vue'
import ChannelAdvice from '@/components/ChannelAdvice.vue'

// one row from GET /api/v1/metrics/channels
interface ChannelMetrics {
  channel: string
  spent: number
  payingCustomers: number
  revenue: number
  costPerCustomer: number | null
  verdict: string
}

const rows = ref<ChannelMetrics[]>([])
const loading = ref(true)
const error = ref('')

// load the table when the page opens
onMounted(async () => {
  try {
    rows.value = await apiGet('/metrics/channels')
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
})

// the numbers for the cards above the table
const totalSpent = computed(() => rows.value.reduce((sum, row) => sum + row.spent, 0))
const totalRevenue = computed(() => rows.value.reduce((sum, row) => sum + row.revenue, 0))

// the channel that earned the most after paying for the ads
const bestChannel = computed(() => {
  const good = rows.value.filter((row) => row.verdict === 'worth it')
  good.sort((a, b) => b.revenue - b.spent - (a.revenue - a.spent))
  return good[0]?.channel ?? 'None yet'
})
// the biggest amount in the chart, its bar is the longest
const biggest = computed(() => Math.max(...rows.value.flatMap((row) => [row.spent, row.revenue])))

// how long the bar is: 200 out of 400 -> "50%"
function barWidth(value: number) {
  if (value <= 0) {
    return '0%'
  }
  return (value / biggest.value) * 100 + '%'
}

// the color of the verdict
function badge(verdict: string) {
  if (verdict === 'worth it') {
    return 'status-green'
  }
  if (verdict === 'losing money') {
    return 'status-red'
  }
  return 'status-secondary'
}
</script>

<template>
  <main class="container-xl py-4">
    <h1 class="mb-4">Was each channel worth it?</h1>

    <p v-if="loading">Loading...</p>
    <p v-else-if="error" class="alert alert-danger">{{ error }}</p>

    <div v-else-if="rows.length === 0" class="card card-body text-center">
      <h3>No data yet</h3>
      <p class="text-secondary">Upload your ad spend, sign-ups and sales first.</p>
      <div>
        <RouterLink to="/upload" class="btn btn-primary">Upload a file</RouterLink>
      </div>
    </div>

    <template v-else>
      <div class="row row-cards mb-4">
        <div class="col-md-4">
          <div class="card card-body flex-row align-items-center">
            <span class="avatar rounded flex-shrink-0 bg-orange text-white me-3"><IconSpeakerphone class="icon" /></span>
            <div>
              <div class="text-secondary">Total spent</div>
              <div class="h1 mb-0">{{ euro(totalSpent) }}</div>
            </div>
          </div>
        </div>
        <div class="col-md-4">
          <div class="card card-body flex-row align-items-center">
            <span class="avatar rounded flex-shrink-0 bg-blue text-white me-3"><IconCash class="icon" /></span>
            <div>
              <div class="text-secondary">Customers paid</div>
              <div class="h1 mb-0">{{ euro(totalRevenue) }}</div>
            </div>
          </div>
        </div>
        <div class="col-md-4">
          <div class="card card-body flex-row align-items-center">
            <span class="avatar rounded flex-shrink-0 bg-green text-white me-3"><IconTrophy class="icon" /></span>
            <div>
              <div class="text-secondary">Best channel</div>
              <div class="h1 mb-0">{{ bestChannel }}</div>
            </div>
          </div>
        </div>
      </div>
      <ChannelAdvice />
      <div class="card">
        <div class="table-responsive">
          <table class="table table-vcenter card-table">
            <thead>
            <tr>
              <th>Channel</th>
              <th class="text-end">Spent</th>
              <th class="text-end">Paying customers</th>
              <th class="text-end">They paid</th>
              <th class="text-end">Cost per customer</th>
              <th>Verdict</th>
            </tr>
            </thead>
            <tbody>
            <tr v-for="row in rows" :key="row.channel">
              <td>{{ row.channel }}</td>
              <td class="text-end">{{ euro(row.spent) }}</td>
              <td class="text-end">{{ row.payingCustomers }}</td>
              <td class="text-end">{{ euro(row.revenue) }}</td>
              <td class="text-end">{{ euro(row.costPerCustomer) }}</td>
              <td>
                <span class="status-dot me-2" :class="badge(row.verdict)"></span>{{ row.verdict }}
              </td>
            </tr>
            </tbody>
          </table>
        </div>
      </div>
      <!-- two bars per channel -->
      <div class="card mt-4">
        <div class="card-header flex-wrap">
          <h3 class="card-title me-3">Spent vs. paid</h3>
          <div class="ms-md-auto">
            <span class="badge bg-yellow me-1"></span>You spent
            <span class="badge bg-blue ms-3 me-1"></span>Customers paid
          </div>
        </div>
        <div class="card-body">
          <div v-for="row in rows" :key="row.channel" class="mb-3">
            <div class="mb-1">{{ row.channel }}</div>
            <div class="bar-line">
              <div class="bar bg-yellow" :style="{ width: barWidth(row.spent) }"></div>
              <span>{{ euro(row.spent) }}</span>
            </div>
            <div class="bar-line">
              <div class="bar bg-blue" :style="{ width: barWidth(row.revenue) }"></div>
              <span>{{ euro(row.revenue) }}</span>
            </div>
          </div>
        </div>
      </div>
      <TopCustomers />
    </template>
  </main>
</template>
<style scoped>
/* one bar with its amount next to it */
.bar-line {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-right: 100px; /* space for the amount of the longest bar */
}

.bar {
  flex-shrink: 0;
  height: 12px;
  border-radius: 0 4px 4px 0;
}
</style>