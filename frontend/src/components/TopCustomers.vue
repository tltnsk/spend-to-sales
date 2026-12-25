<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { IconRepeat } from '@tabler/icons-vue'
import { apiGet } from '@/api'
import { euro } from '@/euro'

// one row from GET /api/v1/metrics/customers
interface TopCustomer {
  name: string
  channel: string | null
  orders: number
  paid: number
}

const customers = ref<TopCustomer[]>([])
const loading = ref(true)
const error = ref('')

onMounted(async () => {
  try {
    customers.value = await apiGet('/metrics/customers')
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="card mt-4">
    <div class="card-header">
      <h3 class="card-title">Top customers</h3>
    </div>

    <p v-if="loading" class="card-body mb-0">Loading...</p>
    <p v-else-if="error" class="card-body text-danger mb-0">{{ error }}</p>
    <p v-else-if="customers.length === 0" class="card-body text-secondary mb-0">
      No customers yet. Upload your sign-ups and sales first.
    </p>

    <div v-else class="table-responsive">
      <table class="table table-vcenter card-table">
        <thead>
        <tr>
          <th>Customer</th>
          <th>Came from</th>
          <th class="text-end">Orders</th>
          <th class="text-end">Paid</th>
        </tr>
        </thead>
        <tbody>
        <tr v-for="(customer, index) in customers" :key="index">
          <td class="text-nowrap">
            {{ customer.name }}
            <IconRepeat v-if="customer.orders > 1" class="icon ms-1 text-secondary" title="Returning customer" />
          </td>
          <td>{{ customer.channel ?? 'Unknown' }}</td>
          <td class="text-end">{{ customer.orders }}</td>
          <td class="text-end">{{ euro(customer.paid) }}</td>
        </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>