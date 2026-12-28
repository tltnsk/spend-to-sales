<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { IconTrophy } from '@tabler/icons-vue'
import { apiGet } from '@/api'
import { euro } from '@/euro'
import MiniBars from '@/components/MiniBars.vue'
import MiniGauge from '@/components/MiniGauge.vue'
import MiniLine from '@/components/MiniLine.vue'
import MiniRing from '@/components/MiniRing.vue'

// one row from GET /api/v1/metrics/weeks
interface Week {
  week: string
  spent: number
  revenue: number
}

// the rows of the dashboard table
const props = defineProps<{ rows: { channel: string; spent: number; revenue: number; verdict: string }[] }>()

const weeks = ref<Week[]>([])

onMounted(async () => {
  try {
    weeks.value = await apiGet('/metrics/weeks')
  } catch {
    weeks.value = []
  }
})

const hasCharts = computed(() => weeks.value.length > 1)

const totalSpent = computed(() => props.rows.reduce((sum, row) => sum + row.spent, 0))
const totalRevenue = computed(() => props.rows.reduce((sum, row) => sum + row.revenue, 0))

const spentPerWeek = computed(() => weeks.value.map((week) => point(week.week, week.spent)))
const revenuePerWeek = computed(() => weeks.value.map((week) => point(week.week, week.revenue)))

// the channel that earned the most after paying for the ads
const best = computed(() => {
  const good = props.rows.filter((row) => row.verdict === 'worth it')
  good.sort((a, b) => b.revenue - b.spent - (a.revenue - a.spent))
  return good[0]
})

// one point of a small chart with its text
function point(week: string, amount: number) {
  const day = new Date(week).toLocaleDateString('en-GB', { day: 'numeric', month: 'short' })
  return { amount, label: 'Week of ' + day + ': ' + euro(amount) }
}

// 50 out of 200 -> 25
function percent(part: number, whole: number) {
  if (whole <= 0) {
    return 0
  }
  return Math.round((part / whole) * 100)
}
</script>

<template>
  <div class="row row-cards mb-4">
    <div class="col-sm-6 col-xl-3">
      <div class="card card-body h-100">
        <div class="text-secondary">Total spent</div>
        <div class="h1 mb-0">{{ euro(totalSpent) }}</div>
        <div v-if="hasCharts" class="text-secondary small mb-2">chart: last {{ weeks.length }} weeks</div>
        <MiniBars v-if="hasCharts" :points="spentPerWeek" class="spent mt-auto" />
      </div>
    </div>

    <div class="col-sm-6 col-xl-3">
      <div class="card card-body h-100">
        <div class="text-secondary">Customers paid</div>
        <div class="h1 mb-0">{{ euro(totalRevenue) }}</div>
        <div v-if="hasCharts" class="text-secondary small mb-2">chart: last {{ weeks.length }} weeks</div>
        <MiniLine v-if="hasCharts" :points="revenuePerWeek" class="paid mt-auto" />
      </div>
    </div>

    <div class="col-sm-6 col-xl-3">
      <div class="card card-body h-100">
        <div class="text-secondary">Money back</div>
        <div class="d-flex align-items-center gap-3 my-auto">
          <!-- green only if you got back at least what you spent -->
          <MiniGauge
              :percent="percent(totalRevenue, totalSpent)"
              :class="totalRevenue >= totalSpent ? 'text-green' : 'text-red'"
              class="flex-shrink-0"
          />
          <div>
            <div class="h1 mb-0">{{ totalSpent > 0 ? percent(totalRevenue, totalSpent) + '%' : '-' }}</div>
            <div class="text-secondary small">of what you spent</div>
          </div>
        </div>
      </div>
    </div>

    <div class="col-sm-6 col-xl-3">
      <div class="card card-body h-100">
        <div class="text-secondary">Best channel</div>
        <div class="d-flex align-items-center gap-3 my-auto">
          <MiniRing :percent="best ? percent(best.revenue, totalRevenue) : 0" class="text-purple flex-shrink-0">
            <IconTrophy class="icon" />
          </MiniRing>
          <div>
            <div class="h1 mb-0">{{ best?.channel ?? 'None yet' }}</div>
            <div v-if="best" class="text-secondary small">
              {{ percent(best.revenue, totalRevenue) }}% of what customers paid
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.spent {
  color: var(--tblr-yellow);
}

.paid {
  color: var(--tblr-blue);
}
</style>