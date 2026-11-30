<script setup lang="ts">
import type { CashflowProjection, DashboardReport, DashboardSummary } from '~/types'
import DashLayout from '~/layouts/DashLayout.vue'
import CustomHeader from '~/components/CustomHeader.vue'

const { activeAccount, loadAccounts } = useFinancialAccounts()
const { $financesService } = useNuxtApp()
const { t, te, locale } = useI18n()
const report = ref<DashboardReport | null>(null)
const summary = ref<DashboardSummary | null>(null)
const projection = ref<CashflowProjection | null>(null)
const loading = ref(false)
const error = ref(false)
const months = ref(6)

const periodOptions = computed(() => [3, 6, 12].map(count => ({
  label: t('lastMonths', { count }),
  value: count
})))

const numberLocale = computed(() => locale.value === 'pt' ? 'pt-BR' : 'en-US')
const series = computed(() => projection.value?.series || [])
const lowestPoint = computed(() => {
  const points = series.value
  if (!points.length) return null
  return points.reduce((lowest, point) => point.balance < lowest.balance ? point : lowest, points[0]!)
})
const confidenceLabel = computed(() => projection.value
  ? t(`confidence.${projection.value.confidence.toLowerCase()}`)
  : '—')
const reserveMonths = computed(() => summary.value?.livingCost.reserve?.months ?? null)
const reserveMonthsLabel = computed(() => {
  if (reserveMonths.value == null) return '—'
  const formatted = new Intl.NumberFormat(numberLocale.value, { maximumFractionDigits: 1 }).format(reserveMonths.value)
  return t('reserveMonthsValue', { count: formatted })
})
const hasLivingCost = computed(() => summary.value?.livingCost.monthlyAverage != null)

const totals = computed(() => report.value?.totals ?? null)
const otherExpenses = computed(() => {
  if (!totals.value) return 0
  return Math.max(0, totals.value.expenses - totals.value.essential - totals.value.recreation)
})
const savingsRateLabel = computed(() => {
  if (!totals.value || totals.value.income <= 0) return '—'
  return `${new Intl.NumberFormat(numberLocale.value, { maximumFractionDigits: 1 }).format(totals.value.savingsRate)}%`
})
const periodLabel = computed(() => {
  if (!report.value) return ''
  const formatter = new Intl.DateTimeFormat(numberLocale.value, { month: 'short', year: 'numeric' })
  const label = (month: string) => {
    const [year, value] = month.split('-').map(Number)
    return formatter.format(new Date(year!, value! - 1, 1)).replace('.', '')
  }
  return `${label(report.value.fromMonth)} – ${label(report.value.toMonth)}`
})

function signedCurrency(value: number) {
  const sign = value > 0 ? '+' : value < 0 ? '-' : ''
  return `${sign}${formatCurrency(Math.abs(value))}`
}

function amountClass(value: number) {
  return value > 0 ? 'text-success' : value < 0 ? 'text-error' : 'text-highlighted'
}

function formatShare(share: number) {
  return new Intl.NumberFormat(numberLocale.value, { style: 'percent', maximumFractionDigits: 0 }).format(share / 100)
}

function projectionKindLabel(kind: string) {
  const key = `projectionKind.${kind.toLowerCase()}`
  return te(key) ? t(key) : kind
}

function classificationLabel(classification?: string | null) {
  if (!classification) return null
  const key = `classificationLabel.${classification.toLowerCase()}`
  return te(key) ? t(key) : null
}

async function refreshReports() {
  if (!activeAccount.value) {
    report.value = null
    summary.value = null
    projection.value = null
    return
  }
  loading.value = true
  error.value = false
  try {
    const accountId = activeAccount.value.id
    const [reportResponse, summaryResponse, projectionResponse] = await Promise.all([
      $financesService.getDashboardReports(accountId, months.value),
      $financesService.getDashboardSummary(accountId).catch(() => null),
      $financesService.getProjection(accountId).catch(() => null)
    ])
    report.value = reportResponse.data
    summary.value = summaryResponse?.data || null
    projection.value = projectionResponse?.data || null
  } catch {
    error.value = true
  } finally {
    loading.value = false
  }
}

watch(() => [activeAccount.value?.id, months.value], refreshReports, { immediate: true })

onMounted(async () => {
  try {
    await loadAccounts()
  } catch {
    error.value = true
  }
})
</script>

<template>
  <DashLayout>
    <UDashboardPanel id="reports">
      <template #header>
        <CustomHeader />
        <UDashboardToolbar>
          <div class="flex w-full flex-wrap items-center justify-between gap-3">
            <div class="min-w-0">
              <p class="font-display text-sm font-medium text-highlighted">
                {{ $t('reports') }}
              </p>
              <p class="text-xs text-muted">
                {{ $t('reportsSubtitle') }}
              </p>
            </div>
            <div class="flex items-center gap-2">
              <span
                v-if="periodLabel"
                class="text-xs text-muted"
              >{{ periodLabel }}</span>
              <USelect
                v-model="months"
                :items="periodOptions"
                class="w-40"
              />
            </div>
          </div>
        </UDashboardToolbar>
      </template>

      <template #body>
        <UAlert
          v-if="!activeAccount && !loading"
          color="neutral"
          variant="subtle"
          icon="i-lucide-wallet-cards"
          :title="$t('noAccounts')"
          :description="$t('createAccountFirst')"
        />
        <UAlert
          v-else-if="error"
          color="error"
          variant="subtle"
          icon="i-lucide-triangle-alert"
          :title="$t('reportLoadFailed')"
          :actions="[{ label: $t('retry'), onClick: refreshReports }]"
        />
        <div
          v-else-if="loading || !report"
          class="space-y-4"
        >
          <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <USkeleton class="h-32 rounded-lg" />
            <USkeleton class="h-32 rounded-lg" />
            <USkeleton class="h-32 rounded-lg" />
            <USkeleton class="h-32 rounded-lg" />
          </div>
          <USkeleton class="h-80 rounded-lg" />
          <USkeleton class="h-64 rounded-lg" />
        </div>
        <div
          v-else
          class="space-y-4"
        >
          <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <UPageCard
              variant="subtle"
              :title="$t('livingCost')"
              :description="hasLivingCost ? $t('livingCostHelp', { months: summary?.livingCost.months ?? 6 }) : undefined"
            >
              <p
                v-if="hasLivingCost"
                class="text-2xl font-semibold tabular-nums"
              >
                {{ formatCurrency(summary?.livingCost.monthlyAverage ?? 0) }}
                <span class="text-sm font-normal text-muted">{{ $t('perMonth') }}</span>
              </p>
              <p
                v-else
                class="text-sm text-muted"
              >
                {{ $t('livingCostInsufficient') }}
              </p>
              <p
                v-if="hasLivingCost"
                class="mt-1 text-[11px] text-muted"
              >
                {{ $t('livingCostShortHelp') }}
              </p>
              <dl
                v-if="hasLivingCost"
                class="mt-4 flex items-baseline justify-between gap-4 border-t border-default pt-4 text-sm"
              >
                <dt class="text-muted">
                  {{ $t('reserveMonths') }}
                </dt>
                <dd class="font-medium tabular-nums">
                  {{ reserveMonthsLabel }}
                </dd>
              </dl>
            </UPageCard>

            <UPageCard
              variant="subtle"
              :title="$t('periodResult')"
              :description="$t('periodResultHelp')"
            >
              <p
                class="text-2xl font-semibold tabular-nums"
                :class="amountClass(totals?.net ?? 0)"
              >
                {{ signedCurrency(totals?.net ?? 0) }}
              </p>
              <p class="mt-1 text-[11px] text-muted">
                {{ $t('incomes') }} {{ formatCurrency(totals?.income ?? 0) }} ·
                {{ $t('expanses') }} {{ formatCurrency(totals?.expenses ?? 0) }}
              </p>
              <dl class="mt-4 flex items-baseline justify-between gap-4 border-t border-default pt-4 text-sm">
                <dt class="text-muted">
                  {{ $t('savingsRate') }}
                </dt>
                <dd class="font-medium tabular-nums">
                  {{ savingsRateLabel }}
                </dd>
              </dl>
            </UPageCard>

            <UPageCard
              variant="subtle"
              :title="$t('essentialExpenses')"
              :description="$t('essentialExpensesHelp')"
            >
              <p class="text-2xl font-semibold tabular-nums">
                {{ formatCurrency(totals?.essential ?? 0) }}
              </p>
              <p class="mt-1 text-[11px] text-muted">
                {{ $t('recreation') }} {{ formatCurrency(totals?.recreation ?? 0) }}
              </p>
              <dl class="mt-4 flex items-baseline justify-between gap-4 border-t border-default pt-4 text-sm">
                <dt class="text-muted">
                  {{ $t('essentialShare') }}
                </dt>
                <dd class="font-medium tabular-nums">
                  {{ totals && totals.expenses > 0 ? formatShare(totals.essential / totals.expenses * 100) : '—' }}
                </dd>
              </dl>
            </UPageCard>

            <UPageCard
              variant="subtle"
              :title="$t('periodInvestments')"
              :description="$t('periodInvestmentsHelp')"
            >
              <p
                class="text-2xl font-semibold tabular-nums"
                :class="amountClass(totals?.investments ?? 0)"
              >
                {{ signedCurrency(totals?.investments ?? 0) }}
              </p>
              <p class="mt-1 text-[11px] text-muted">
                {{ $t('periodInvestmentsNote') }}
              </p>
              <dl class="mt-4 flex items-baseline justify-between gap-4 border-t border-default pt-4 text-sm">
                <dt class="text-muted">
                  {{ $t('investmentShare') }}
                </dt>
                <dd class="font-medium tabular-nums">
                  {{ totals && totals.income > 0 ? formatShare((totals.investments / totals.income) * 100) : '—' }}
                </dd>
              </dl>
            </UPageCard>
          </div>

          <UPageCard
            variant="subtle"
            :title="$t('incomeVsExpenses')"
            :description="$t('incomeVsExpensesHelp')"
          >
            <MonthlyFlowChart :months="report.monthly" />
          </UPageCard>

          <div class="grid gap-4 lg:grid-cols-2">
            <UPageCard
              variant="subtle"
              :title="$t('expenseComposition')"
              :description="$t('expenseCompositionHelp')"
            >
              <ExpenseComposition
                :essential="totals?.essential ?? 0"
                :recreation="totals?.recreation ?? 0"
                :other="otherExpenses"
              />
              <p
                v-if="(totals?.investments ?? 0) !== 0"
                class="mt-4 border-t border-default pt-4 text-xs text-muted"
              >
                {{ $t('expenseCompositionInvestmentNote', { value: signedCurrency(totals?.investments ?? 0) }) }}
              </p>
            </UPageCard>

            <UPageCard
              variant="subtle"
              :title="$t('topCategories')"
              :description="$t('periodCategoriesHelp')"
            >
              <ul
                v-if="report.categories.length"
                class="space-y-3"
              >
                <li
                  v-for="category in report.categories"
                  :key="category.categoryId || category.title || category.amount"
                >
                  <div class="flex items-baseline justify-between gap-4 text-sm">
                    <span class="flex min-w-0 items-center gap-2">
                      <span
                        class="size-2 shrink-0 rounded-full"
                        :style="{ backgroundColor: category.color || '#64748B' }"
                      />
                      <span class="truncate">{{ category.title || $t('uncategorized') }}</span>
                      <span
                        v-if="classificationLabel(category.classification)"
                        class="shrink-0 text-[10px] text-muted"
                      >{{ classificationLabel(category.classification) }}</span>
                    </span>
                    <span class="shrink-0 text-right">
                      <span class="font-medium tabular-nums">{{ formatCurrency(category.amount) }}</span>
                      <span class="ml-2 text-xs text-muted">{{ formatShare(category.share) }}</span>
                    </span>
                  </div>
                  <div class="mt-1 h-1.5 overflow-hidden rounded-full bg-elevated">
                    <div
                      class="h-full rounded-full"
                      :style="{ width: `${Math.min(100, category.share)}%`, backgroundColor: category.color || '#64748B' }"
                    />
                  </div>
                </li>
              </ul>
              <p
                v-else
                class="py-6 text-center text-sm text-muted"
              >
                {{ $t('noPeriodCategories') }}
              </p>
            </UPageCard>
          </div>

          <div class="grid gap-4 xl:grid-cols-[1.35fr_0.65fr]">
            <UPageCard
              variant="subtle"
              :title="$t('projectedCashflow')"
              :description="projection ? `${$t('projectionCalculatedAt', { date: formatDate(projection.calculatedAt) })} · ${$t('projectionConfidence')}: ${confidenceLabel}` : undefined"
            >
              <CashflowChart :series="series" />
              <details
                v-if="projection?.assumptions?.length"
                class="mt-4 border-t border-default pt-4"
              >
                <summary class="cursor-pointer text-sm font-medium text-muted">
                  {{ $t('projectionAssumptions') }}
                </summary>
                <ul class="mt-2 list-disc space-y-2 pl-5 text-sm text-muted">
                  <li
                    v-for="assumption in (projection?.assumptions ?? [])"
                    :key="assumption"
                  >
                    {{ assumption }}
                  </li>
                </ul>
              </details>
            </UPageCard>

            <UPageCard
              variant="subtle"
              :title="$t('predictability')"
              :description="$t('predictabilityHelp')"
            >
              <template v-if="lowestPoint">
                <p
                  class="text-2xl font-semibold tabular-nums"
                  :class="lowestPoint.balance < 0 ? 'text-error' : ''"
                >
                  {{ formatCurrency(lowestPoint.balance) }}
                </p>
                <p class="mt-1 text-xs text-muted">
                  {{ $t('lowestBalanceOn', { date: formatDate(lowestPoint.date) }) }}
                </p>
                <UAlert
                  v-if="lowestPoint.balance < 0"
                  class="mt-3"
                  color="error"
                  variant="subtle"
                  icon="i-lucide-triangle-alert"
                  :title="$t('negativeBalanceAlert', { date: formatDate(lowestPoint.date) })"
                />
                <p
                  v-else
                  class="mt-3 text-xs text-success"
                >
                  {{ $t('positiveBalanceNote') }}
                </p>
              </template>
              <p
                v-else
                class="text-sm text-muted"
              >
                {{ $t('noProjectionData') }}
              </p>
              <dl class="mt-4 space-y-3 border-t border-default pt-4 text-sm">
                <div class="flex items-baseline justify-between gap-4">
                  <dt class="text-muted">
                    {{ $t('projectedClosingBalance') }}
                  </dt>
                  <dd class="font-medium tabular-nums">
                    {{ projection ? formatCurrency(projection.closingBalance) : '—' }}
                  </dd>
                </div>
                <div class="flex items-baseline justify-between gap-4">
                  <dt class="text-muted">
                    {{ $t('reserveMonths') }}
                  </dt>
                  <dd class="font-medium tabular-nums">
                    {{ reserveMonthsLabel }}
                  </dd>
                </div>
                <div class="flex items-baseline justify-between gap-4">
                  <dt class="text-muted">
                    {{ $t('projectionConfidence') }}
                  </dt>
                  <dd>
                    <UBadge
                      color="neutral"
                      variant="subtle"
                    >
                      {{ confidenceLabel }}
                    </UBadge>
                  </dd>
                </div>
              </dl>
            </UPageCard>
          </div>

          <UPageCard
            variant="subtle"
            :title="$t('projectionItems')"
            :description="$t('projectionItemsHelp')"
          >
            <div
              v-if="projection?.items.length"
              class="max-h-96 divide-y divide-default overflow-y-auto"
            >
              <div
                v-for="(item, index) in (projection?.items ?? [])"
                :key="`${item.date}-${item.title}-${index}`"
                class="flex items-center justify-between gap-4 py-3"
              >
                <div class="min-w-0">
                  <p class="truncate font-medium text-highlighted">
                    {{ item.title }}
                  </p>
                  <p class="text-sm text-muted">
                    {{ formatDate(item.date) }} · {{ projectionKindLabel(item.kind) }}
                  </p>
                </div>
                <span
                  class="shrink-0"
                  :class="item.income ? 'text-success' : 'text-error'"
                >
                  {{ item.income ? '+' : '-' }}{{ formatCurrency(item.amount) }}
                </span>
              </div>
            </div>
            <p
              v-else
              class="py-6 text-center text-sm text-muted"
            >
              {{ $t('noProjectionItems') }}
            </p>
          </UPageCard>
        </div>
      </template>
    </UDashboardPanel>
  </DashLayout>
</template>
