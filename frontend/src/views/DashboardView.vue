<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { apiGet } from '@/api'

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

// 400 -> "€400.00"
function euro(value: number | null) {
  if (value === null) {
    return '-'
  }
  return value.toLocaleString('en-IE', { style: 'currency', currency: 'EUR' })
}

// the numbers for the cards above the table
const totalSpent = computed(() => rows.value.reduce((sum, row) => sum + row.spent, 0))
const totalRevenue = computed(() => rows.value.reduce((sum, row) => sum + row.revenue, 0))

// the channel that earned the most after paying for the ads
const bestChannel = computed(() => {
  const good = rows.value.filter((row) => row.verdict === 'worth it')
  good.sort((a, b) => b.revenue - b.spent - (a.revenue - a.spent))
  return good[0]?.channel ?? 'None yet'
})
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
          <div class="card card-body">
            <div class="text-secondary">Total spent</div>
            <div class="h1 mb-0">{{ euro(totalSpent) }}</div>
          </div>
        </div>
        <div class="col-md-4">
          <div class="card card-body">
            <div class="text-secondary">Customers paid</div>
            <div class="h1 mb-0">{{ euro(totalRevenue) }}</div>
          </div>
        </div>
        <div class="col-md-4">
          <div class="card card-body">
            <div class="text-secondary">Best channel</div>
            <div class="h1 mb-0">{{ bestChannel }}</div>
          </div>
        </div>
      </div>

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
    </template>
  </main>
</template>