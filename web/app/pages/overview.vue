<script setup lang="ts">
import type { CashflowProjection, DashboardPending, DashboardSummary, PendingItem } from '~/types'
import DashLayout from '~/layouts/DashLayout.vue'
import CustomHeader from '~/components/CustomHeader.vue'

const { activeAccount, loadAccounts } = useFinancialAccounts()
const { $financesService } = useNuxtApp()
const { t, locale } = useI18n()
const toast = useToast()
const projection = ref<CashflowProjection | null>(null)
const summary = ref<DashboardSummary | null>(null)
const pending = ref<DashboardPending | null>(null)
const loading = ref(false)
const error = ref(false)

function monthKeyOf(date: Date) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`
}

const selectedMonth = ref(monthKeyOf(new Date()))
const monthOptions = computed(() => {
  const now = new Date()
  const formatter = new Intl.DateTimeFormat(locale.value === 'pt' ? 'pt-BR' : 'en-US', { month: 'long', year: 'numeric' })
  return Array.from({ length: 6 }, (_, index) => {
    const date = new Date(now.getFullYear(), now.getMonth() + index, 1)
    const label = formatter.format(date)
    return { label: label.charAt(0).toUpperCase() + label.slice(1), value: monthKeyOf(date) }
  })
})
const horizonEnd = computed(() => {
  const [year, month] = selectedMonth.value.split('-').map(Number)
  return new Date(year!, month!, 0)
})

const numberLocale = computed(() => locale.value === 'pt' ? 'pt-BR' : 'en-US')
const series = computed(() => projection.value?.series || [])
const openInvoices = computed(() => summary.value?.cards ?? { openInvoicesTotal: 0, cards: [] })
const reserveMonths = computed(() => summary.value?.livingCost.reserve?.months ?? null)
const reserveMonthsLabel = computed(() => {
  if (reserveMonths.value == null) return '—'
  const formatted = new Intl.NumberFormat(numberLocale.value, { maximumFractionDigits: 1 }).format(reserveMonths.value)
  return t('reserveMonthsValue', { count: formatted })
})
const confidenceLabel = computed(() => projection.value
  ? t(`confidence.${projection.value.confidence.toLowerCase()}`)
  : '—')

const lowestPoint = computed(() => {
  const points = series.value
  if (!points.length) return null
  return points.reduce((lowest, point) => point.balance < lowest.balance ? point : lowest, points[0]!)
})

const pendingItems = computed(() => (pending.value?.items || []).filter(item => item.kind !== 'INVOICE'))
const pendingOutflow = computed(() => pendingItems.value
  .filter(item => !item.income)
  .reduce((total, item) => total + item.amount, 0))
const pendingInflow = computed(() => pendingItems.value
  .filter(item => item.income)
  .reduce((total, item) => total + item.amount, 0))

const canConfirmPending = (item: PendingItem) =>
  item.kind === 'TRANSACTION' || item.kind === 'RECURRENCE'
const pendingStatusLabel = (item: PendingItem) =>
  t(`${item.kind === 'INVOICE' ? 'invoiceStatus' : 'transactionStatus'}.${item.status.toLowerCase()}`)

function signedCurrency(value: number) {
  const sign = value > 0 ? '+' : value < 0 ? '-' : ''
  return `${sign}${formatCurrency(Math.abs(value))}`
}

function amountClass(value: number) {
  return value > 0 ? 'text-success' : value < 0 ? 'text-error' : 'text-highlighted'
}

async function refreshProjection() {
  if (!activeAccount.value) {
    projection.value = null
    summary.value = null
    pending.value = null
    return
  }
  loading.value = true
  error.value = false
  try {
    const accountId = activeAccount.value.id
    const [projectionResponse, pendingResponse, summaryResponse] = await Promise.all([
      $financesService.getProjection(accountId, selectedMonth.value),
      $financesService.getPending(accountId, selectedMonth.value).catch(() => null),
      $financesService.getDashboardSummary(accountId, selectedMonth.value).catch(() => null)
    ])
    projection.value = projectionResponse.data
    pending.value = pendingResponse?.data || null
    summary.value = summaryResponse?.data || null
  } catch {
    error.value = true
  } finally {
    loading.value = false
  }
}

async function confirmPending(item: PendingItem) {
  if (!canConfirmPending(item)) return
  try {
    if (item.kind === 'TRANSACTION') await $financesService.confirmTransaction(item.id)
    else await $financesService.confirmRecurrence(item.id)
    toast.add({ title: t('pendingConfirmed'), color: 'success', icon: 'i-lucide-check' })
    await refreshProjection()
  } catch {
    toast.add({ title: t('pendingConfirmFailed'), color: 'error' })
  }
}

watch(() => [activeAccount.value?.id, selectedMonth.value], refreshProjection, { immediate: true })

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
    <UDashboardPanel id="overview">
      <template #header>
        <CustomHeader />
        <UDashboardToolbar>
          <div class="flex w-full flex-wrap items-center justify-between gap-3">
            <div class="min-w-0">
              <p class="font-display text-sm font-medium text-highlighted">
                {{ $t('overview') }}
              </p>
              <p class="text-xs text-muted">
                {{ $t('overviewSubtitle') }}
              </p>
            </div>
            <USelect
              v-model="selectedMonth"
              :items="monthOptions"
              class="w-44"
            />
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
          :title="$t('projectionLoadFailed')"
          :actions="[{ label: $t('retry'), onClick: refreshProjection }]"
        />
        <div
          v-else-if="loading || !projection"
          class="space-y-4"
        >
          <USkeleton class="h-28 rounded-lg" />
          <div class="grid gap-4 lg:grid-cols-3">
            <USkeleton class="h-44 rounded-lg" />
            <USkeleton class="h-44 rounded-lg" />
            <USkeleton class="h-44 rounded-lg" />
          </div>
          <USkeleton class="h-72 rounded-lg" />
        </div>
        <div
          v-else
          class="space-y-4"
        >
          <UPageCard variant="subtle">
            <div class="flex flex-wrap items-end justify-between gap-x-8 gap-y-4">
              <div class="min-w-0">
                <p class="text-xs font-medium tracking-wide text-muted uppercase">
                  {{ $t('netWorth') }}
                </p>
                <p class="mt-1 text-3xl font-semibold tabular-nums">
                  {{ formatCurrency(summary?.netWorth.current ?? projection.currentBalance) }}
                </p>
                <p class="mt-1 text-xs text-muted">
                  {{ $t('netWorthHelp') }}
                </p>
              </div>
              <div class="text-left sm:text-right">
                <p class="text-xs font-medium tracking-wide text-muted uppercase">
                  {{ $t('projectedUntil', { date: formatDate(horizonEnd) }) }}
                </p>
                <p class="mt-1 text-xl font-semibold tabular-nums text-primary">
                  {{ formatCurrency(summary?.netWorth.projected ?? projection.closingBalance) }}
                </p>
              </div>
            </div>
            <div
              v-if="openInvoices.openInvoicesTotal > 0"
              class="mt-4 flex flex-wrap items-center justify-between gap-2 border-t border-default pt-4 text-sm"
            >
              <span class="text-muted">{{ $t('openInvoicesDeducted') }}</span>
              <span class="font-medium tabular-nums text-error">
                -{{ formatCurrency(openInvoices.openInvoicesTotal) }}
              </span>
            </div>
          </UPageCard>

          <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            <UPageCard
              variant="subtle"
              :title="$t('cash')"
            >
              <p class="text-2xl font-semibold tabular-nums">
                {{ formatCurrency(summary?.cash.currentBalance ?? projection.currentBalance) }}
              </p>
              <dl class="mt-4 space-y-4 border-t border-default pt-4 text-sm">
                <div>
                  <div class="flex items-baseline justify-between gap-4">
                    <dt class="text-muted">
                      {{ $t('monthResult') }}
                    </dt>
                    <dd
                      class="font-medium tabular-nums"
                      :class="amountClass(summary?.cash.monthNet ?? 0)"
                    >
                      {{ signedCurrency(summary?.cash.monthNet ?? 0) }}
                    </dd>
                  </div>
                  <p class="mt-1 text-xs text-muted">
                    {{ $t('incomes') }} {{ formatCurrency(summary?.cash.monthIncome ?? 0) }} ·
                    {{ $t('expanses') }} {{ formatCurrency(summary?.cash.monthExpenses ?? 0) }} ·
                    {{ $t('monthResultHelp') }}
                  </p>
                </div>
                <div>
                  <div class="flex items-baseline justify-between gap-4">
                    <dt class="text-muted">
                      {{ $t('projectedClosingBalance') }}
                    </dt>
                    <dd class="font-medium tabular-nums">
                      {{ formatCurrency(summary?.cash.projectedClosingBalance ?? projection.closingBalance) }}
                    </dd>
                  </div>
                  <p class="mt-1 text-xs text-muted">
                    {{ $t('projectionHelp') }}
                  </p>
                </div>
              </dl>
            </UPageCard>

            <UPageCard
              variant="subtle"
              :title="$t('investments')"
            >
              <p class="text-2xl font-semibold tabular-nums">
                {{ formatCurrency(summary?.investments.total ?? 0) }}
              </p>
              <dl class="mt-4 space-y-4 border-t border-default pt-4 text-sm">
                <div>
                  <div class="flex items-baseline justify-between gap-4">
                    <dt class="text-muted">
                      {{ $t('monthNet') }}
                    </dt>
                    <dd
                      class="font-medium tabular-nums"
                      :class="amountClass(summary?.investments.monthNet ?? 0)"
                    >
                      {{ signedCurrency(summary?.investments.monthNet ?? 0) }}
                    </dd>
                  </div>
                  <p class="mt-1 text-xs text-muted">
                    {{ $t('contributions') }} {{ formatCurrency(summary?.investments.monthContributions ?? 0) }} ·
                    {{ $t('withdrawals') }} {{ formatCurrency(summary?.investments.monthWithdrawals ?? 0) }}
                  </p>
                </div>
                <div>
                  <div class="flex items-baseline justify-between gap-4">
                    <dt class="text-muted">
                      {{ $t('projectedClosingBalance') }}
                    </dt>
                    <dd class="font-medium tabular-nums">
                      {{ formatCurrency(summary?.investments.projectedClosingBalance ?? 0) }}
                    </dd>
                  </div>
                  <p class="mt-1 text-xs text-muted">
                    {{ $t('investmentProjectionHelp') }}
                  </p>
                </div>
              </dl>
            </UPageCard>

            <UPageCard
              variant="subtle"
              :title="$t('predictability')"
              :description="$t('predictabilityHelp')"
              class="md:col-span-2 xl:col-span-1"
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
                  <dd class="text-right">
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

          <div class="grid gap-4 lg:grid-cols-2">
            <UPageCard
              variant="subtle"
              :title="$t('openInvoices')"
              :description="$t('openInvoicesHelp')"
            >
              <div class="flex flex-wrap items-end justify-between gap-4">
                <div>
                  <p class="text-2xl font-semibold tabular-nums">
                    {{ formatCurrency(openInvoices.openInvoicesTotal) }}
                  </p>
                  <p class="mt-1 text-xs text-muted">
                    {{ $t('openInvoicesDeducted') }}
                  </p>
                </div>
                <UButton
                  v-if="openInvoices.cards.length"
                  :label="$t('manageCards')"
                  icon="i-lucide-credit-card"
                  color="neutral"
                  variant="outline"
                  to="/cards"
                />
              </div>
              <ul
                v-if="openInvoices.cards.length"
                class="mt-4 divide-y divide-default border-t border-default"
              >
                <li
                  v-for="card in openInvoices.cards"
                  :key="card.cardId"
                  class="flex items-center justify-between gap-4 py-2 text-sm"
                >
                  <span class="flex min-w-0 items-center gap-2">
                    <UIcon
                      name="i-lucide-credit-card"
                      class="shrink-0 text-muted"
                    />
                    <span class="truncate">{{ card.name }}</span>
                  </span>
                  <span class="shrink-0 font-medium tabular-nums">{{ formatCurrency(card.total) }}</span>
                </li>
              </ul>
              <p
                v-else
                class="mt-4 border-t border-default pt-4 text-sm text-muted"
              >
                {{ $t('noOpenInvoices') }}
              </p>
            </UPageCard>

            <UPageCard
              variant="subtle"
              :title="$t('pendingTransactions')"
              :description="$t('pendingTransactionsHelp')"
            >
              <div
                v-if="pendingItems.length"
                class="divide-y divide-default"
              >
                <div
                  v-for="item in pendingItems"
                  :key="`${item.kind}-${item.id}`"
                  class="flex flex-wrap items-center justify-between gap-3 py-3 first:pt-0"
                >
                  <div class="min-w-0">
                    <p class="truncate font-medium text-highlighted">
                      {{ item.title }}
                    </p>
                    <p class="text-sm text-muted">
                      {{ formatDate(item.date) }} · {{ $t(`pendingKind.${item.kind.toLowerCase()}`) }} · {{ pendingStatusLabel(item) }}
                    </p>
                  </div>
                  <div class="flex shrink-0 items-center gap-3">
                    <span :class="item.income ? 'text-success' : 'text-error'">
                      {{ item.income ? '+' : '-' }}{{ formatCurrency(item.amount) }}
                    </span>
                    <UButton
                      v-if="canConfirmPending(item)"
                      size="xs"
                      icon="i-lucide-check"
                      :label="$t('confirm')"
                      @click="confirmPending(item)"
                    />
                  </div>
                </div>
              </div>
              <p
                v-else
                class="py-6 text-center text-sm text-muted"
              >
                {{ $t('noPendingTransactions') }}
              </p>
              <div
                v-if="pendingItems.length"
                class="mt-2 flex flex-wrap gap-x-4 gap-y-1 border-t border-default pt-3 text-xs text-muted"
              >
                <span>{{ $t('incomes') }} <span class="font-medium text-success tabular-nums">{{ formatCurrency(pendingInflow) }}</span></span>
                <span>{{ $t('expanses') }} <span class="font-medium text-error tabular-nums">{{ formatCurrency(pendingOutflow) }}</span></span>
              </div>
            </UPageCard>
          </div>

          <UPageCard
            variant="subtle"
            :title="$t('projectedCashflow')"
            :description="`${$t('projectionCalculatedAt', { date: formatDate(projection.calculatedAt) })} · ${$t('projectionConfidence')}: ${confidenceLabel}`"
          >
            <CashflowChart :series="series" />
            <div class="mt-4 flex justify-end">
              <UButton
                :label="$t('viewReports')"
                icon="i-lucide-chart-line"
                color="neutral"
                variant="outline"
                to="/reports"
              />
            </div>
            <details
              v-if="projection.assumptions?.length"
              class="mt-4 border-t border-default pt-4"
            >
              <summary class="cursor-pointer text-sm font-medium text-muted">
                {{ $t('projectionAssumptions') }}
              </summary>
              <ul class="mt-2 list-disc space-y-2 pl-5 text-sm text-muted">
                <li
                  v-for="assumption in (projection.assumptions ?? [])"
                  :key="assumption"
                >
                  {{ assumption }}
                </li>
              </ul>
            </details>
          </UPageCard>
        </div>
      </template>
    </UDashboardPanel>
  </DashLayout>
</template>
