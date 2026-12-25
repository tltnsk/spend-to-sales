<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { apiPost, apiPut } from '@/api'
import { IconUpload } from '@tabler/icons-vue'
import PreviousUploads from '@/components/PreviousUploads.vue'

// the answer after uploading a file
interface Upload {
  uploadId: string
  dataType: string
  fileName: string
  totalRows: number
  headers: string[]
  preview: Record<string, string>[]
  alreadyImported: boolean
}

// the answer after matching the columns
interface MappingResult {
  validRows: number
  rejectedRows: number
  errors: { rowNumber: number; error: string }[]
}

// our fields for each type of file (the same as in ingestion's MappingService)
const fields: Record<string, string[]> = {
  AD_SPEND: ['date', 'channel', 'campaign', 'amount'],
  SIGNUPS: ['date', 'name', 'email', 'phone', 'source'],
  SALES: ['date', 'name', 'email', 'phone', 'amount', 'orderId'],
}

const dataType = ref('AD_SPEND')
const file = ref<File | null>(null)

const upload = ref<Upload | null>(null)
const columns = ref<Record<string, string>>({}) // our field -> column in the file
const dateFormat = ref('d/M/yyyy')
const fileChannel = ref('') // one channel for the whole file
const result = ref<MappingResult | null>(null)
const importedRows = ref<number | null>(null)

const busy = ref(false)
const error = ref('')

// runs one step: blocks the buttons while it works and shows the error if it fails
async function run(step: () => Promise<void>) {
  busy.value = true
  error.value = ''
  try {
    await step()
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    busy.value = false
  }
}

function chooseFile(event: Event) {
  const input = event.target as HTMLInputElement
  file.value = input.files?.[0] ?? null
}

// send the file
async function uploadFile() {
  if (!file.value) {
    return
  }
  // forget the previous file
  upload.value = null
  result.value = null
  importedRows.value = null
  dateFormat.value = 'd/M/yyyy'
  fileChannel.value = ''

  const form = new FormData()
  form.append('file', file.value)
  form.append('dataType', dataType.value)
  const answer: Upload = await apiPost('/uploads', form)

  columns.value = guessColumns(answer)
  upload.value = answer
}

// "E-mail" matches our field "email", the owner chooses the rest
function guessColumns(answer: Upload) {
  const guess: Record<string, string> = {}
  for (const field of fields[answer.dataType] ?? []) {
    const match = answer.headers.find((header) => simplify(header) === simplify(field))
    guess[field] = match ?? ''
  }
  return guess
}

// "E-mail" -> "email"
function simplify(text: string) {
  return text.toLowerCase().replace(/[^a-z]/g, '')
}

//  say which column is which
async function checkRows() {
  const chosen: Record<string, string> = {}
  for (const [field, column] of Object.entries(columns.value)) {
    if (column !== '') {
      chosen[field] = column
    }
  }
  result.value = await apiPut('/uploads/' + upload.value?.uploadId + '/mapping', {
    columns: chosen,
    dateFormat: dateFormat.value,
    fileChannel: fileChannel.value,
  })
}

//  send the valid rows to attribution
async function importRows() {
  const answer = await apiPost('/uploads/' + upload.value?.uploadId + '/import')
  importedRows.value = answer.importedRows
}
</script>
<template>
  <main class="container-xl py-4">
    <h1 class="mb-4">Upload a file</h1>

    <section class="card mb-3">
      <div class="card-header">
        <h2 class="card-title">1. Choose a file</h2>
      </div>
      <form class="card-body row g-3" @submit.prevent="run(uploadFile)">
        <div class="col-md-3">
          <select v-model="dataType" class="form-select" aria-label="Type of file">
            <option value="AD_SPEND">Ad spend</option>
            <option value="SIGNUPS">Sign-ups</option>
            <option value="SALES">Sales</option>
          </select>
        </div>
        <div class="col-md-6">
          <input type="file" accept=".csv" class="form-control" aria-label="CSV file" required @change="chooseFile" />
        </div>
        <div class="col-md-3">
          <button type="submit" class="btn btn-primary w-100" :disabled="busy">
            <IconUpload class="icon" />Upload
          </button>
        </div>
      </form>
    </section>

    <p v-if="error" class="alert alert-danger">{{ error }}</p>

    <section v-if="upload && importedRows === null" class="card mb-3">
      <div class="card-header">
        <h2 class="card-title">2. Match the columns</h2>
      </div>
      <div class="card-body">
        <p v-if="upload.alreadyImported" class="alert alert-warning">
          You already imported this file. If you import it again, its numbers will be counted twice.
        </p>
        <p class="text-secondary">{{ upload.fileName }}: {{ upload.totalRows }} rows. The first ones:</p>
        <div class="table-responsive mb-4">
          <table class="table table-vcenter">
            <thead>
            <tr>
              <th v-for="header in upload.headers" :key="header">{{ header }}</th>
            </tr>
            </thead>
            <tbody>
            <tr v-for="(row, index) in upload.preview" :key="index">
              <td v-for="header in upload.headers" :key="header">{{ row[header] }}</td>
            </tr>
            </tbody>
          </table>
        </div>

        <!-- a changed choice must be checked again before importing -->
        <form class="row g-3" @submit.prevent="run(checkRows)">
          <div v-for="field in fields[upload.dataType]" :key="field" class="col-md-4">
            <label class="form-label" :for="field">{{ field }}</label>
            <select :id="field" v-model="columns[field]" class="form-select" @change="result = null">
              <option value="">(not in the file)</option>
              <option v-for="header in upload.headers" :key="header" :value="header">{{ header }}</option>
            </select>
          </div>
          <div class="col-md-4">
            <label class="form-label" for="dateFormat">date format</label>
            <select id="dateFormat" v-model="dateFormat" class="form-select" @change="result = null">
              <option value="d/M/yyyy">day first (25/09/2026)</option>
              <option value="M/d/yyyy">month first (09/25/2026)</option>
            </select>
          </div>
          <!-- a file from Facebook or Google usually has no channel column -->
          <div v-if="upload.dataType !== 'SALES'" class="col-md-4">
            <label class="form-label" for="fileChannel">one channel for the whole file (optional)</label>
            <input
                id="fileChannel"
                v-model="fileChannel"
                class="form-control"
                placeholder="e.g. Facebook"
                @input="result = null"
            />
          </div>
          <div class="col-12">
            <button type="submit" class="btn btn-primary" :disabled="busy">Check the rows</button>
          </div>
        </form>
      </div>
    </section>

    <section v-if="result && importedRows === null" class="card mb-3">
      <div class="card-header">
        <h2 class="card-title">3. Import</h2>
      </div>
      <div class="card-body">
        <p>
          <span class="badge bg-green-lt me-2">{{ result.validRows }} valid</span>
          <span class="badge bg-red-lt">{{ result.rejectedRows }} rejected</span>
        </p>
        <ul v-if="result.errors.length > 0" class="text-danger">
          <li v-for="rowError in result.errors" :key="rowError.rowNumber">
            Row {{ rowError.rowNumber }}: {{ rowError.error }}
          </li>
        </ul>
        <button class="btn btn-primary" :disabled="busy || result.validRows === 0" @click="run(importRows)">
          Import the valid rows
        </button>
      </div>
    </section>

    <p v-if="importedRows !== null" class="alert alert-success">
      Imported {{ importedRows }} rows. You can upload another file or
      <RouterLink to="/" class="alert-link">see the dashboard</RouterLink>.
    </p>

    <!-- hidden while a file is being matched, so it loads again after the import -->
    <PreviousUploads v-if="upload === null || importedRows !== null" />
  </main>
</template>