<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { IconCheck, IconCopy, IconSparkles } from '@tabler/icons-vue'
import { apiGet, apiPostJson } from '@/api'

// the open tab: NEVER_BOUGHT, BOUGHT_ONCE or RETURNING
const props = defineProps<{ group: string }>()

// one row from GET /api/v1/insights/messages
interface Message {
  id: string
  group: string
  text: string
  createdAt: string
}

const messages = ref<Message[]>([]) // newest first
const offer = ref('')
const busy = ref(false)
const error = ref('')
const copiedId = ref('') // the message we copied last

// the newest message for the open tab
const latest = computed(() => messages.value.find((message) => message.group === props.group))

// show the messages from last time
onMounted(async () => {
  try {
    messages.value = await apiGet('/insights/messages')
  } catch (e) {
    error.value = (e as Error).message
  }
})

// ask the AI for a new message
async function write() {
  busy.value = true
  error.value = ''
  try {
    const message: Message = await apiPostJson('/insights/messages', { group: props.group, offer: offer.value })
    messages.value.unshift(message)
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    busy.value = false
  }
}

async function copy(message: Message) {
  await navigator.clipboard.writeText(message.text)
  copiedId.value = message.id
}
</script>

<template>
  <div class="card-body border-top-0 pt-0">
    <form class="row g-2" @submit.prevent="write">
      <div class="col-md">
        <input
            v-model="offer"
            class="form-control"
            maxlength="300"
            aria-label="Your offer"
            placeholder="Your offer (optional), e.g. 10% off all cakes until Sunday"
        />
      </div>
      <div class="col-md-auto">
        <button type="submit" class="btn btn-primary w-100" :disabled="busy">
          <IconSparkles class="icon" />{{ busy ? 'Writing...' : 'Write a message' }}
        </button>
      </div>
    </form>

    <p v-if="error" class="text-danger mt-3 mb-0">{{ error }}</p>

    <div v-if="latest" class="mt-3">
      <p class="mb-2" style="white-space: pre-line">{{ latest.text }}</p>
      <button class="btn btn-sm" @click="copy(latest)">
        <template v-if="copiedId === latest.id"><IconCheck class="icon" />Copied</template>
        <template v-else><IconCopy class="icon" />Copy</template>
      </button>
    </div>
  </div>
</template>