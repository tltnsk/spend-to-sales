<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { IconSparkles } from '@tabler/icons-vue'
import { apiGet, apiPost } from '@/api'

// one row from GET /api/v1/insights/advice
interface Advice {
  id: string
  text: string
  createdAt: string
}

const advice = ref<Advice[]>([]) // newest first
const busy = ref(false)
const error = ref('')

const latest = computed(() => advice.value[0])

// show the advice from last time
onMounted(async () => {
  try {
    advice.value = await apiGet('/insights/advice')
  } catch (e) {
    error.value = (e as Error).message
  }
})

// ask the AI to look at the numbers we have now
async function askForAdvice() {
  busy.value = true
  error.value = ''
  try {
    advice.value.unshift(await apiPost('/insights/advice'))
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    busy.value = false
  }
}

// "2026-12-26T16:40:00Z" -> "26 Dec 2026, 17:40"
function formatDate(value: string) {
  return new Date(value).toLocaleString('en-GB', { dateStyle: 'medium', timeStyle: 'short' })
}
</script>

<template>
  <div class="card mb-4">
    <div class="card-header">
      <h3 class="card-title">What should you do next?</h3>
      <button class="btn btn-primary ms-auto" :disabled="busy" @click="askForAdvice">
        <IconSparkles class="icon" />{{ busy ? 'Thinking...' : 'Get advice' }}
      </button>
    </div>
    <div class="card-body">
      <p v-if="error" class="text-danger">{{ error }}</p>
      <template v-if="latest">
        <p class="mb-2" style="white-space: pre-line">{{ latest.text }}</p>
        <small class="text-secondary">Written by AI from your numbers on {{ formatDate(latest.createdAt) }}</small>
      </template>
      <p v-else class="text-secondary mb-0">See which channel makes the most money and where to move your budget.</p>
    </div>
  </div>
</template>