<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { apiGet } from '@/api'
import { useAuthStore } from '@/stores/auth'

// one row from GET /api/v1/metrics/channels
interface ChannelMetrics {
  channel: string
  spent: number
  payingCustomers: number
  revenue: number
  costPerCustomer: number | null
  verdict: string
}

const auth = useAuthStore()
const router = useRouter()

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

function logout() {
  auth.logout()
  router.push('/login')
}
</script>

<template>
  <main class="dashboard">
    <header>
      <h1>Was each channel worth it?</h1>
      <nav>
        <RouterLink to="/upload">Upload a file</RouterLink>
        <button @click="logout">Log out</button>
      </nav>
    </header>

    <p v-if="loading">Loading...</p>
    <p v-else-if="error" class="error">{{ error }}</p>
    <p v-else-if="rows.length === 0">No data yet. Upload your ad spend, sign-ups and sales first.</p>

    <table v-else>
      <thead>
      <tr>
        <th>Channel</th>
        <th>Spent</th>
        <th>Paying customers</th>
        <th>They paid</th>
        <th>Cost per customer</th>
        <th>Verdict</th>
      </tr>
      </thead>
      <tbody>
      <tr v-for="row in rows" :key="row.channel">
        <td>{{ row.channel }}</td>
        <td>{{ euro(row.spent) }}</td>
        <td>{{ row.payingCustomers }}</td>
        <td>{{ euro(row.revenue) }}</td>
        <td>{{ euro(row.costPerCustomer) }}</td>
        <td :class="{ good: row.verdict === 'worth it', bad: row.verdict === 'losing money' }">
          {{ row.verdict }}
        </td>
      </tr>
      </tbody>
    </table>
  </main>
</template>

<style scoped>
.dashboard {
  max-width: 900px;
  margin: 40px auto;
}

header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

table {
  width: 100%;
  border-collapse: collapse;
}

th,
td {
  padding: 8px 12px;
  border-bottom: 1px solid #ddd;
  text-align: left;
}

.good {
  color: #1a7f37;
  font-weight: bold;
}

.bad {
  color: #c62828;
  font-weight: bold;
}

nav {
  display: flex;
  align-items: center;
  gap: 16px;
}
</style>