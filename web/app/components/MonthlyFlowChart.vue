<script setup lang="ts">
const props = defineProps<{
  months: Array<{ month: string, income: number, expenses: number, net: number }>
}>()

const { t, locale } = useI18n()

const chartMax = computed(() => Math.max(1, ...props.months.flatMap(month => [month.income, month.expenses])))
const hasData = computed(() => props.months.some(month => month.income > 0 || month.expenses > 0))

function monthLabel(month: string) {
  const [year, value] = month.split('-').map(Number)
  const date = new Date(year!, value! - 1, 1)
  const label = new Intl.DateTimeFormat(locale.value === 'pt' ? 'pt-BR' : 'en-US', { month: 'short' }).format(date)
  return label.replace('.', '')
}

function fullMonthLabel(month: string) {
  const [year, value] = month.split('-').map(Number)
  return new Intl.DateTimeFormat(locale.value === 'pt' ? 'pt-BR' : 'en-US', { month: 'long', year: 'numeric' })
    .format(new Date(year!, value! - 1, 1))
}

function barHeight(value: number) {
  if (value <= 0) return '0%'
  return `${Math.max(2, value / chartMax.value * 100)}%`
}

function signedCurrency(value: number) {
  const sign = value > 0 ? '+' : value < 0 ? '-' : ''
  return `${sign}${formatCurrency(Math.abs(value))}`
}
</script>

<template>
  <div
    v-if="months.length && hasData"
    class="min-w-0"
  >
    <div class="mb-4 flex flex-wrap items-center gap-x-4 gap-y-2 text-xs text-muted">
      <span class="flex items-center gap-1.5">
        <span class="size-2 rounded-full bg-success" />
        {{ t('incomes') }}
      </span>
      <span class="flex items-center gap-1.5">
        <span class="size-2 rounded-full bg-error" />
        {{ t('expanses') }}
      </span>
      <span class="flex items-center gap-1.5">
        <span class="size-2 rounded-full bg-primary" />
        {{ t('monthResult') }}
      </span>
    </div>

    <div class="overflow-x-auto">
      <div class="flex min-w-[26rem] gap-2">
        <div class="flex w-20 shrink-0 flex-col justify-between pb-6 text-right text-[10px] text-muted">
          <span>{{ formatCurrency(chartMax) }}</span>
          <span>0</span>
        </div>

        <div class="min-w-0 flex-1">
          <div class="flex h-56 items-end gap-1 border-b border-default">
            <div
              v-for="month in months"
              :key="month.month"
              class="flex h-full min-w-0 flex-1 items-end justify-center gap-1"
              :title="`${fullMonthLabel(month.month)} — ${t('incomes')}: ${formatCurrency(month.income)} · ${t('expanses')}: ${formatCurrency(month.expenses)} · ${t('monthResult')}: ${formatCurrency(month.net)}`"
            >
              <div
                class="w-2.5 rounded-t bg-success/80 transition-colors hover:bg-success"
                :style="{ height: barHeight(month.income) }"
              />
              <div
                class="w-2.5 rounded-t bg-error/70 transition-colors hover:bg-error"
                :style="{ height: barHeight(month.expenses) }"
              />
            </div>
          </div>

          <div class="flex gap-1 pt-1">
            <div
              v-for="month in months"
              :key="`label-${month.month}`"
              class="min-w-0 flex-1 text-center"
            >
              <span
                class="block truncate text-[10px] text-muted"
                :title="fullMonthLabel(month.month)"
              >{{ monthLabel(month.month) }}</span>
              <span
                class="block truncate text-[10px] tabular-nums"
                :class="month.net > 0 ? 'text-success' : month.net < 0 ? 'text-error' : 'text-muted'"
              >
                {{ signedCurrency(month.net) }}
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
  <p
    v-else
    class="py-12 text-center text-sm text-muted"
  >
    {{ t('noMonthlyData') }}
  </p>
</template>
