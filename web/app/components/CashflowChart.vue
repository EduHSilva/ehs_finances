<script setup lang="ts">
const props = defineProps<{
  series: Array<{ date: string, balance: number }>
}>()

const { t } = useI18n()

const chartMin = computed(() => Math.min(0, ...props.series.map(point => point.balance)))
const chartMax = computed(() => Math.max(1, ...props.series.map(point => point.balance)))
const yAxisLabels = computed(() => [chartMax.value, (chartMax.value + chartMin.value) / 2, chartMin.value])
const lowestIndex = computed(() => props.series.reduce(
  (best, point, index) => point.balance < props.series[best]!.balance ? index : best, 0
))
</script>

<template>
  <div
    v-if="series.length"
    class="flex h-72 min-w-0 flex-col"
  >
    <div class="flex min-h-0 flex-1 gap-2">
      <div class="flex h-full w-20 shrink-0 flex-col justify-between pb-px text-right text-[10px] text-muted">
        <span
          v-for="(value, index) in yAxisLabels"
          :key="index"
        >{{ formatCurrency(value) }}</span>
      </div>
      <div class="flex min-w-0 flex-1 items-end gap-px overflow-hidden border-b border-default">
        <div
          v-for="(point, index) in series"
          :key="point.date"
          class="group relative flex h-full min-w-0 flex-1 items-end"
          :title="`${formatDate(point.date)}: ${formatCurrency(point.balance)}`"
        >
          <div
            class="w-full rounded-t transition-colors"
            :class="[
              point.balance < 0 ? 'bg-error/70 group-hover:bg-error' : 'bg-primary/70 group-hover:bg-primary',
              index === lowestIndex && point.balance < 0 ? 'ring-1 ring-error' : ''
            ]"
            :style="{ height: `${Math.max(3, (point.balance - chartMin) / (chartMax - chartMin) * 100)}%` }"
          />
        </div>
      </div>
    </div>
    <div class="relative h-6 shrink-0">
      <span
        v-for="(point, index) in series"
        v-show="index === 0 || index === series.length - 1 || index % Math.max(1, Math.floor(series.length / 6)) === 0"
        :key="`date-${point.date}`"
        class="absolute top-1 whitespace-nowrap text-[10px] text-muted"
        :class="index === 0 ? 'left-0' : index === series.length - 1 ? 'right-0' : '-translate-x-1/2'"
        :style="index === 0 || index === series.length - 1 || series.length === 1 ? undefined : { left: `${index / (series.length - 1) * 100}%` }"
      >
        {{ formatDate(point.date) }}
      </span>
    </div>
  </div>
  <p
    v-else
    class="py-12 text-center text-sm text-muted"
  >
    {{ t('noProjectionData') }}
  </p>
</template>
