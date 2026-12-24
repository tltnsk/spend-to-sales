<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { apiPost, apiPut } from '@/api'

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
  <main class="upload">
    <header>
      <h1>Upload a file</h1>
      <RouterLink to="/">Back to the dashboard</RouterLink>
    </header>

    <h2>1. Choose a file</h2>
    <form @submit.prevent="run(uploadFile)">
      <select v-model="dataType" aria-label="Type of file">
        <option value="AD_SPEND">Ad spend</option>
        <option value="SIGNUPS">Sign-ups</option>
        <option value="SALES">Sales</option>
      </select>
      <input type="file" accept=".csv" aria-label="CSV file" required @change="chooseFile" />
      <button type="submit" :disabled="busy">Upload</button>
    </form>

    <p v-if="error" class="error">{{ error }}</p>

    <section v-if="upload && importedRows === null">
      <h2>2. Match the columns</h2>
      <p v-if="upload.alreadyImported" class="error">
        You already imported this file. If you import it again, its numbers will be counted twice.
      </p>
      <p class="info">{{ upload.fileName }}: {{ upload.totalRows }} rows. The first ones:</p>
      <table>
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

      <form @submit.prevent="run(checkRows)">
        <!-- a changed column must be checked again before importing -->
        <label v-for="field in fields[upload.dataType]" :key="field">
          {{ field }}
          <select v-model="columns[field]" @change="result = null">
            <option value="">(not in the file)</option>
            <option v-for="header in upload.headers" :key="header" :value="header">{{ header }}</option>
          </select>
        </label>
        <label>
          date format
          <select v-model="dateFormat" @change="result = null">
            <option value="d/M/yyyy">day first (25/09/2026)</option>
            <option value="M/d/yyyy">month first (09/25/2026)</option>
          </select>
        </label>
        <!-- a file from Facebook or Google usually has no channel column -->
        <label v-if="upload.dataType !== 'SALES'">
          one channel for the whole file (optional)
          <input v-model="fileChannel" placeholder="e.g. Facebook" @input="result = null" />
        </label>
        <button type="submit" :disabled="busy">Check the rows</button>
      </form>
    </section>

    <section v-if="result && importedRows === null">
      <h2>3. Import</h2>
      <p>{{ result.validRows }} valid rows, {{ result.rejectedRows }} rejected.</p>
      <ul v-if="result.errors.length > 0" class="error">
        <li v-for="rowError in result.errors" :key="rowError.rowNumber">
          Row {{ rowError.rowNumber }}: {{ rowError.error }}
        </li>
      </ul>
      <button :disabled="busy || result.validRows === 0" @click="run(importRows)">
        Import the valid rows
      </button>
    </section>

    <p v-if="importedRows !== null" class="done">
      Imported {{ importedRows }} rows. You can upload another file or
      <RouterLink to="/">see the dashboard</RouterLink>.
    </p>
  </main>
</template>

<style scoped>
.upload {
  max-width: 900px;
  margin: 40px auto;
}

header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

form {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 12px;
}

label {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

table {
  width: 100%;
  margin-bottom: 16px;
  border-collapse: collapse;
}

th,
td {
  padding: 6px 10px;
  border-bottom: 1px solid #ddd;
  text-align: left;
}

.done {
  color: #1a7f37;
  font-weight: bold;
}
</style>