<script setup lang="ts">
const props = defineProps<{
  essential: number
  recreation: number
  other: number
}>()

const { t, locale } = useI18n()

const segments = computed(() => {
  const items = [
    { key: 'ESSENTIAL', label: t('essential'), amount: Math.max(0, props.essential), color: 'var(--brand-primary)' },
    { key: 'RECREATION', label: t('recreation'), amount: Math.max(0, props.recreation), color: 'var(--brand-warning)' },
    { key: 'OTHER', label: t('otherExpenses'), amount: Math.max(0, props.other), color: 'var(--brand-neutral-400)' }
  ].filter(item => item.amount > 0)
  const total = items.reduce((sum, item) => sum + item.amount, 0)
  return items.map(item => ({ ...item, share: total ? item.amount / total * 100 : 0 }))
})

const total = computed(() => segments.value.reduce((sum, segment) => sum + segment.amount, 0))

const gradient = computed(() => {
  if (!segments.value.length) return 'conic-gradient(var(--brand-neutral-200) 0 100%)'
  let cursor = 0
  const stops = segments.value.map((segment) => {
    const start = cursor
    cursor += segment.share
    return `${segment.color} ${start}% ${cursor}%`
  })
  return `conic-gradient(from -90deg, ${stops.join(', ')})`
})

function shareLabel(share: number) {
  return `${new Intl.NumberFormat(locale.value === 'pt' ? 'pt-BR' : 'en-US', { maximumFractionDigits: 0 }).format(share)}%`
}
</script>

<template>
  <div class="flex flex-col items-center gap-6 sm:flex-row sm:items-center">
    <div
      class="relative size-40 shrink-0 rounded-full"
      :style="{ backgroundImage: gradient }"
      role="img"
      :aria-label="t('expenseComposition')"
    >
      <div class="absolute inset-6 flex flex-col items-center justify-center rounded-full bg-(--color-surface) text-center">
        <span class="text-[10px] tracking-wide text-muted uppercase">{{ t('expanses') }}</span>
        <span class="mt-1 text-sm font-semibold tabular-nums">{{ formatCurrency(total) }}</span>
      </div>
    </div>

    <ul
      v-if="segments.length"
      class="min-w-0 flex-1 space-y-3"
    >
      <li
        v-for="segment in segments"
        :key="segment.key"
        class="flex items-baseline justify-between gap-4 text-sm"
      >
        <span class="flex min-w-0 items-center gap-2">
          <span
            class="size-2 shrink-0 rounded-full"
            :style="{ backgroundColor: segment.color }"
          />
          <span class="truncate">{{ segment.label }}</span>
        </span>
        <span class="shrink-0 text-right">
          <span class="font-medium tabular-nums">{{ formatCurrency(segment.amount) }}</span>
          <span class="ml-2 text-xs text-muted">{{ shareLabel(segment.share) }}</span>
        </span>
      </li>
    </ul>
    <p
      v-else
      class="text-sm text-muted"
    >
      {{ t('noTopCategories') }}
    </p>
  </div>
</template>
