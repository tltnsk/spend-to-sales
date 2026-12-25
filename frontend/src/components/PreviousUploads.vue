<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { apiGet } from '@/api'

// one row from GET /api/v1/uploads
interface UploadSummary {
  uploadId: string
  fileName: string
  dataType: string
  status: string
  validRows: number | null
  rejectedRows: number | null
  createdAt: string
}

// how we show the types to the owner
const typeNames: Record<string, string> = {
  AD_SPEND: 'Ad spend',
  SIGNUPS: 'Sign-ups',
  SALES: 'Sales',
}

const uploads = ref<UploadSummary[]>([])
const loading = ref(true)
const error = ref('')

onMounted(async () => {
  try {
    uploads.value = await apiGet('/uploads')
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
})

// "2026-12-25T13:30:00Z" -> "25 Dec 2026, 14:30" (in the owner's time zone)
function formatDate(value: string) {
  return new Date(value).toLocaleString('en-GB', { dateStyle: 'medium', timeStyle: 'short' })
}
</script>

<template>
  <section class="card">
    <div class="card-header">
      <h2 class="card-title">Previous uploads</h2>
    </div>

    <p v-if="loading" class="card-body mb-0">Loading...</p>
    <p v-else-if="error" class="card-body text-danger mb-0">{{ error }}</p>
    <p v-else-if="uploads.length === 0" class="card-body text-secondary mb-0">No uploads yet.</p>

    <div v-else class="table-responsive">
      <table class="table table-vcenter card-table">
        <thead>
        <tr>
          <th>File</th>
          <th>Type</th>
          <th>Uploaded</th>
          <th class="text-end">Valid rows</th>
          <th class="text-end">Rejected rows</th>
          <th>Status</th>
        </tr>
        </thead>
        <tbody>
        <tr v-for="upload in uploads" :key="upload.uploadId">
          <td>{{ upload.fileName }}</td>
          <td class="text-nowrap">{{ typeNames[upload.dataType] }}</td>
          <td class="text-nowrap">{{ formatDate(upload.createdAt) }}</td>
          <td class="text-end">{{ upload.validRows ?? '-' }}</td>
          <td class="text-end">{{ upload.rejectedRows ?? '-' }}</td>
          <td class="text-nowrap">
            <template v-if="upload.status === 'IMPORTED'">
              <span class="status-dot status-green me-2"></span>imported
            </template>
            <template v-else>
              <span class="status-dot status-secondary me-2"></span>not imported
            </template>
          </td>
        </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>