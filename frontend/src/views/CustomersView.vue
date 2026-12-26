<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { apiGet } from '@/api'
import { euro } from '@/euro'
import ChannelBuyers from '@/components/ChannelBuyers.vue'
import WriteMessage from '@/components/WriteMessage.vue'

// one row from GET /api/v1/customers
interface Customer {
  id: string
  name: string | null
  email: string | null
  phone: string | null
  channel: string | null
  signedUp: string
  lastOrder: string | null
  orders: number
  paid: number
  group: string
}

// the tabs above the table
const groups = [
  { id: 'NEVER_BOUGHT', title: 'Never bought', hint: 'They signed up, but we found no sales for them. Send them an offer.' },
  { id: 'BOUGHT_ONCE', title: 'Bought once', hint: 'They already trust you. Invite them back.' },
  { id: 'RETURNING', title: 'Returning', hint: 'Your best customers. Thank them.' },
]

const customers = ref<Customer[]>([])
const selected = ref('NEVER_BOUGHT')
const loading = ref(true)
const error = ref('')

onMounted(async () => {
  try {
    customers.value = await apiGet('/customers')
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
})

function inGroup(group: string) {
  return customers.value.filter((customer) => customer.group === group)
}

// the customers in the open tab
const shown = computed(() => inGroup(selected.value))
const hint = computed(() => groups.find((group) => group.id === selected.value)?.hint)

// "2026-09-02" -> "2 Sept 2026"
function formatDate(value: string | null) {
  if (value === null) {
    return '-'
  }
  return new Date(value).toLocaleDateString('en-GB', { dateStyle: 'medium' })
}
</script>

<template>
  <main class="container-xl py-4">
    <h1 class="mb-4">Who are your customers?</h1>

    <p v-if="loading">Loading...</p>
    <p v-else-if="error" class="alert alert-danger">{{ error }}</p>

    <div v-else-if="customers.length === 0" class="card card-body text-center">
      <h3>No customers yet</h3>
      <p class="text-secondary">Upload your sign-ups and sales first.</p>
      <div>
        <RouterLink to="/upload" class="btn btn-primary">Upload a file</RouterLink>
      </div>
    </div>

    <div v-else class="card">
      <div class="card-header">
        <ul class="nav nav-tabs card-header-tabs">
          <li v-for="group in groups" :key="group.id" class="nav-item">
            <button class="nav-link" :class="{ active: selected === group.id }" @click="selected = group.id">
              {{ group.title }} ({{ inGroup(group.id).length }})
            </button>
          </li>
        </ul>
      </div>

      <p class="card-body text-secondary mb-0">{{ hint }}</p>

      <WriteMessage v-show="shown.length > 0" :group="selected" />

      <p v-if="shown.length === 0" class="card-body mb-0">Nobody in this group.</p>
      <div v-else class="table-responsive">
        <table class="table table-vcenter card-table">
          <thead>
          <tr>
            <th>Customer</th>
            <th>Email</th>
            <th>Phone</th>
            <th>Came from</th>
            <th>Signed up</th>
            <th>Last order</th>
            <th class="text-end">Orders</th>
            <th class="text-end">Paid</th>
          </tr>
          </thead>
          <tbody>
          <tr v-for="customer in shown" :key="customer.id">
            <td class="text-nowrap">{{ customer.name ?? '-' }}</td>
            <td>{{ customer.email ?? '-' }}</td>
            <td class="text-nowrap">{{ customer.phone ?? '-' }}</td>
            <td>{{ customer.channel ?? 'Unknown' }}</td>
            <td class="text-nowrap">{{ formatDate(customer.signedUp) }}</td>
            <td class="text-nowrap">{{ formatDate(customer.lastOrder) }}</td>
            <td class="text-end">{{ customer.orders }}</td>
            <td class="text-end">{{ euro(customer.paid) }}</td>
          </tr>
          </tbody>
        </table>
      </div>
    </div>
    <ChannelBuyers v-if="customers.length > 0" :customers="customers" />
  </main>
</template>