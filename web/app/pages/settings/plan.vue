<script setup lang="ts">
import type { BillingCycle, PlanPrice, SubscriptionPlan } from '~/types'
import {
  BILLING_CYCLES,
  CYCLE_MONTHS,
  cycleLabelKey,
  subscriptionStatusKey,
  useSubscription
} from '~/composables/useSubscription'

const { t, locale } = useI18n()
const toast = useToast()
const {
  plans,
  loading,
  plansLoading,
  loadError,
  plansError,
  checkoutBusy,
  portalBusy,
  isAdmin,
  isPaid,
  subscription,
  hasSubscription,
  load,
  loadPlans,
  checkout,
  openPortal
} = useSubscription()

const selectedCycles = reactive<Record<string, BillingCycle>>({})
const checkoutError = ref('')
const portalError = ref('')
const planHint = ref(false)
const plansAnchor = ref<HTMLElement | null>(null)

const PLAN_ORDER = ['FINANCES', 'BUDGETS', 'ALL']
const sortedPlans = computed(() => [...plans.value].sort((a, b) => {
  const ai = PLAN_ORDER.indexOf(a.code)
  const bi = PLAN_ORDER.indexOf(b.code)
  if (ai === -1 && bi === -1) return a.name.localeCompare(b.name)
  if (ai === -1) return 1
  if (bi === -1) return -1
  return ai - bi
}))

const numberLocale = computed(() => locale.value === 'pt' ? 'pt-BR' : 'en-US')

const statusColor = computed<Record<string, 'success' | 'primary' | 'warning' | 'error' | 'neutral'>>(() => ({
  ACTIVE: 'success',
  TRIALING: 'primary',
  GRACE: 'warning',
  PENDING: 'warning',
  CANCELED: 'neutral'
}))

const currentStatusColor = computed(() => {
  const status = subscription.value?.status
  return status ? (statusColor.value[status] || 'neutral') : 'neutral'
})

function formatDate(value?: string | null) {
  if (!value) return '—'
  const parsed = new Date(value)
  if (Number.isNaN(parsed.getTime())) return value
  return new Intl.DateTimeFormat(numberLocale.value, { day: '2-digit', month: '2-digit', year: 'numeric' }).format(parsed)
}

function formatPrice(price?: PlanPrice) {
  if (!price) return '—'
  return new Intl.NumberFormat(numberLocale.value, {
    style: 'currency',
    currency: price.currency || 'BRL'
  }).format(price.priceCents / 100)
}

function cycleSuffix(cycle: BillingCycle) {
  return t(`subscriptionCycleSuffix${cycle.charAt(0)}${cycle.slice(1).toLowerCase()}`)
}

function selectedCycle(plan: SubscriptionPlan): BillingCycle {
  return selectedCycles[plan.code] || 'MONTHLY'
}

function setCycle(plan: SubscriptionPlan, cycle: BillingCycle) {
  selectedCycles[plan.code] = cycle
}

function priceFor(plan: SubscriptionPlan, cycle: BillingCycle) {
  return plan.prices?.[cycle]
}

function discountPercent(plan: SubscriptionPlan, cycle: BillingCycle) {
  if (cycle === 'MONTHLY') return 0
  const monthly = plan.prices?.MONTHLY?.priceCents
  const current = plan.prices?.[cycle]?.priceCents
  if (!monthly || !current) return 0
  const full = monthly * CYCLE_MONTHS[cycle]
  if (full <= current) return 0
  return Math.round((1 - current / full) * 100)
}

function isCurrentPlan(plan: SubscriptionPlan) {
  return isPaid.value && subscription.value?.planCode === plan.code
}

function appLabel(app: string) {
  const key = `appName${app}`
  const label = t(key)
  return label === key ? app : label
}

function scrollToPlans() {
  plansAnchor.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

async function startCheckout(plan: SubscriptionPlan) {
  if (checkoutBusy.value || isAdmin.value) return
  checkoutError.value = ''
  try {
    await checkout({ planCode: plan.code, cycle: selectedCycle(plan) })
  } catch (cause) {
    checkoutError.value = cause instanceof Error ? cause.message : t('subscriptionCheckoutError')
  }
}

async function manageSubscription() {
  if (portalBusy.value || isAdmin.value) return
  portalError.value = ''
  planHint.value = false
  if (!hasSubscription.value) {
    planHint.value = true
    scrollToPlans()
    return
  }
  try {
    await openPortal()
  } catch (cause) {
    portalError.value = cause instanceof Error ? cause.message : t('subscriptionPortalError')
  }
}

function subscribeCta() {
  portalError.value = ''
  checkoutError.value = ''
  scrollToPlans()
}

async function retryPlans() {
  await loadPlans(true)
}

onMounted(async () => {
  await Promise.all([load(), loadPlans()])
})

watch(planHint, (value) => {
  if (value) {
    toast.add({ title: t('subscriptionChoosePlanFirst'), color: 'neutral', icon: 'i-lucide-info' })
  }
})
</script>

<template>
  <div class="space-y-4">
    <UPageCard
      variant="naked"
      :title="t('subscriptionTitle')"
      :description="t('subscriptionDescription')"
      orientation="horizontal"
      class="mb-4"
    >
      <UButton
        v-if="!isAdmin"
        :label="!subscription ? t('subscriptionSubscribe') : t('subscriptionUpgrade')"
        icon="i-lucide-sparkles"
        class="w-fit lg:ms-auto"
        @click="subscribeCta"
      />
    </UPageCard>

    <UAlert
      v-if="loadError"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      :title="loadError"
    >
      <template #actions>
        <UButton
          :label="t('retry')"
          color="neutral"
          variant="subtle"
          size="xs"
          @click="load(true)"
        />
      </template>
    </UAlert>

    <UPageCard
      v-else
      variant="subtle"
    >
      <div v-if="loading && !subscription" class="space-y-2">
        <USkeleton class="h-5 w-48" />
        <USkeleton class="h-4 w-72" />
      </div>

      <div v-else class="space-y-4">
        <div class="flex flex-wrap items-start justify-between gap-3">
          <div class="space-y-1">
            <p class="text-xs uppercase tracking-wide text-muted">
              {{ t('subscriptionCurrentPlan') }}
            </p>
            <p class="text-lg font-semibold text-highlighted">
              {{ isAdmin ? t('subscriptionAdminPlan') : (subscription?.planName || t('subscriptionFreePlan')) }}
            </p>
            <p v-if="!isAdmin && !subscription" class="text-sm text-muted">
              {{ t('subscriptionFreeDescription') }}
            </p>
          </div>
          <UBadge
            v-if="isAdmin"
            color="primary"
            variant="subtle"
          >
            {{ t('subscriptionAdminBadge') }}
          </UBadge>
          <UBadge
            v-else-if="subscription"
            :color="currentStatusColor"
            variant="subtle"
          >
            {{ t(subscriptionStatusKey(subscription.status)) }}
          </UBadge>
          <UBadge
            v-else
            color="neutral"
            variant="subtle"
          >
            {{ t('subscriptionStatusFree') }}
          </UBadge>
        </div>

        <UAlert
          v-if="isAdmin"
          color="primary"
          variant="subtle"
          icon="i-lucide-shield-check"
          :title="t('subscriptionAdminTitle')"
          :description="t('subscriptionAdminDescription')"
        />

        <template v-else-if="subscription">
          <div class="grid gap-2 text-sm sm:grid-cols-2">
            <div class="flex justify-between gap-3 sm:block">
              <span class="text-muted">{{ t('subscriptionCycleLabel') }}</span>
              <p class="font-medium text-highlighted">
                {{ subscription.cycle ? t(cycleLabelKey(subscription.cycle)) : '—' }}
              </p>
            </div>
            <div class="flex justify-between gap-3 sm:block">
              <span class="text-muted">{{ t('subscriptionPeriodStart') }}</span>
              <p class="font-medium text-highlighted">
                {{ formatDate(subscription.currentPeriodStart) }}
              </p>
            </div>
            <div class="flex justify-between gap-3 sm:block">
              <span class="text-muted">{{ t('subscriptionPeriodEnd') }}</span>
              <p class="font-medium text-highlighted">
                {{ formatDate(subscription.currentPeriodEnd) }}
              </p>
            </div>
            <div v-if="subscription.trialEnd" class="flex justify-between gap-3 sm:block">
              <span class="text-muted">{{ t('subscriptionTrialEnd') }}</span>
              <p class="font-medium text-highlighted">
                {{ formatDate(subscription.trialEnd) }}
              </p>
            </div>
            <div v-if="subscription.graceUntil" class="flex justify-between gap-3 sm:block">
              <span class="text-muted">{{ t('subscriptionGraceUntil') }}</span>
              <p class="font-medium text-warning">
                {{ formatDate(subscription.graceUntil) }}
              </p>
            </div>
          </div>

          <UAlert
            v-if="subscription.cancelAtPeriodEnd"
            color="warning"
            variant="subtle"
            icon="i-lucide-calendar-x"
            :title="t('subscriptionCancelScheduled')"
            :description="t('subscriptionCancelScheduledDesc', { date: formatDate(subscription.currentPeriodEnd) })"
          />
        </template>

        <UAlert
          v-if="portalError"
          color="error"
          variant="subtle"
          icon="i-lucide-triangle-alert"
          :title="portalError"
        />

        <div v-if="!isAdmin" class="flex flex-wrap gap-2">
          <UButton
            :label="hasSubscription ? t('subscriptionUpgrade') : t('subscriptionSubscribe')"
            icon="i-lucide-sparkles"
            @click="subscribeCta"
          />
          <UButton
            :label="t('subscriptionManage')"
            icon="i-lucide-external-link"
            color="neutral"
            variant="subtle"
            :loading="portalBusy"
            @click="manageSubscription"
          />
        </div>
      </div>
    </UPageCard>

    <UPageCard
      variant="subtle"
      :title="t('subscriptionCompareTitle')"
      :description="t('subscriptionCompareDescription')"
    >
      <div class="overflow-hidden rounded-lg border border-default">
        <table class="w-full text-sm">
          <thead class="bg-elevated/50 text-left text-muted">
            <tr>
              <th class="px-3 py-2 font-medium">
                {{ t('subscriptionCompareFeature') }}
              </th>
              <th class="px-3 py-2 font-medium">
                {{ t('subscriptionFreePlan') }}
              </th>
              <th class="px-3 py-2 font-medium">
                {{ t('subscriptionPaidPlan') }}
              </th>
            </tr>
          </thead>
          <tbody class="divide-y divide-default">
            <tr>
              <td class="px-3 py-2 text-highlighted">
                {{ t('subscriptionCompareAccounts') }}
              </td>
              <td class="px-3 py-2 text-muted">
                {{ t('subscriptionCompareFreeAccounts') }}
              </td>
              <td class="px-3 py-2 text-highlighted">
                <span class="inline-flex items-center gap-1">
                  <UIcon name="i-lucide-check" class="text-success" />
                  {{ t('subscriptionComparePaidAccounts') }}
                </span>
              </td>
            </tr>
            <tr>
              <td class="px-3 py-2 text-highlighted">
                {{ t('subscriptionCompareCards') }}
              </td>
              <td class="px-3 py-2 text-muted">
                {{ t('subscriptionCompareFreeCards') }}
              </td>
              <td class="px-3 py-2 text-highlighted">
                <span class="inline-flex items-center gap-1">
                  <UIcon name="i-lucide-check" class="text-success" />
                  {{ t('subscriptionComparePaidCards') }}
                </span>
              </td>
            </tr>
            <tr>
              <td class="px-3 py-2 text-highlighted">
                {{ t('subscriptionCompareMembers') }}
              </td>
              <td class="px-3 py-2 text-muted">
                <span class="inline-flex items-center gap-1">
                  <UIcon name="i-lucide-x" class="text-error" />
                  {{ t('subscriptionCompareNotIncluded') }}
                </span>
              </td>
              <td class="px-3 py-2 text-highlighted">
                <span class="inline-flex items-center gap-1">
                  <UIcon name="i-lucide-check" class="text-success" />
                  {{ t('subscriptionCompareIncluded') }}
                </span>
              </td>
            </tr>
            <tr>
              <td class="px-3 py-2 text-highlighted">
                {{ t('subscriptionCompareTransfers') }}
              </td>
              <td class="px-3 py-2 text-muted">
                <span class="inline-flex items-center gap-1">
                  <UIcon name="i-lucide-x" class="text-error" />
                  {{ t('subscriptionCompareNotIncluded') }}
                </span>
              </td>
              <td class="px-3 py-2 text-highlighted">
                <span class="inline-flex items-center gap-1">
                  <UIcon name="i-lucide-check" class="text-success" />
                  {{ t('subscriptionCompareIncluded') }}
                </span>
              </td>
            </tr>
            <tr>
              <td class="px-3 py-2 text-highlighted">
                {{ t('subscriptionCompareImport') }}
              </td>
              <td class="px-3 py-2 text-muted">
                <span class="inline-flex items-center gap-1">
                  <UIcon name="i-lucide-x" class="text-error" />
                  {{ t('subscriptionCompareNotIncluded') }}
                </span>
              </td>
              <td class="px-3 py-2 text-highlighted">
                <span class="inline-flex items-center gap-1">
                  <UIcon name="i-lucide-check" class="text-success" />
                  {{ t('subscriptionCompareIncluded') }}
                </span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </UPageCard>

    <div
      v-if="!isAdmin"
      ref="plansAnchor"
      class="space-y-4 scroll-mt-20"
    >
      <UPageCard
        variant="naked"
        :title="t('subscriptionPlansTitle')"
        :description="t('subscriptionPlansDescription')"
        orientation="horizontal"
      />

      <UAlert
        v-if="plansError"
        color="error"
        variant="subtle"
        icon="i-lucide-triangle-alert"
        :title="plansError"
      >
        <template #actions>
          <UButton
            :label="t('retry')"
            color="neutral"
            variant="subtle"
            size="xs"
            @click="retryPlans"
          />
        </template>
      </UAlert>

      <div v-if="plansLoading && !sortedPlans.length" class="space-y-3">
        <USkeleton class="h-40 w-full rounded-xl" />
        <USkeleton class="h-40 w-full rounded-xl" />
      </div>

      <UAlert
        v-if="checkoutError"
        color="error"
        variant="subtle"
        icon="i-lucide-triangle-alert"
        :title="checkoutError"
      />

      <div v-if="sortedPlans.length" class="grid gap-4">
        <UPageCard
          v-for="plan in sortedPlans"
          :key="plan.code"
          variant="subtle"
          :class="plan.code === 'FINANCES' ? 'ring-2 ring-primary/40' : ''"
        >
          <div class="space-y-4">
            <div class="flex flex-wrap items-start justify-between gap-3">
              <div class="space-y-1">
                <div class="flex flex-wrap items-center gap-2">
                  <h3 class="text-base font-semibold text-highlighted">
                    {{ plan.name }}
                  </h3>
                  <UBadge
                    v-if="plan.code === 'FINANCES'"
                    color="primary"
                    variant="subtle"
                    size="sm"
                  >
                    {{ t('subscriptionRecommended') }}
                  </UBadge>
                  <UBadge
                    v-if="isCurrentPlan(plan)"
                    color="success"
                    variant="subtle"
                    size="sm"
                  >
                    {{ t('subscriptionCurrentBadge') }}
                  </UBadge>
                </div>
                <p class="text-sm text-muted">
                  {{ plan.description }}
                </p>
              </div>
              <div class="flex flex-wrap gap-1">
                <UBadge
                  v-for="app in plan.entitledApps"
                  :key="app"
                  color="neutral"
                  variant="subtle"
                  size="sm"
                >
                  {{ appLabel(app) }}
                </UBadge>
              </div>
            </div>

            <div class="flex flex-wrap gap-2">
              <UButton
                v-for="cycle in BILLING_CYCLES"
                :key="cycle"
                :label="t(cycleLabelKey(cycle))"
                size="xs"
                :color="selectedCycle(plan) === cycle ? 'primary' : 'neutral'"
                :variant="selectedCycle(plan) === cycle ? 'solid' : 'outline'"
                @click="setCycle(plan, cycle)"
              />
            </div>

            <div class="flex flex-wrap items-end justify-between gap-3">
              <div>
                <p class="text-2xl font-semibold text-highlighted">
                  {{ formatPrice(priceFor(plan, selectedCycle(plan))) }}
                  <span class="text-sm font-normal text-muted">
                    {{ cycleSuffix(selectedCycle(plan)) }}
                  </span>
                </p>
                <p class="text-xs text-muted">
                  <template v-if="plan.trialDays > 0">
                    {{ t('subscriptionTrialDays', { days: plan.trialDays }) }}
                  </template>
                </p>
              </div>
              <UBadge
                v-if="discountPercent(plan, selectedCycle(plan)) > 0"
                color="success"
                variant="subtle"
              >
                {{ t('subscriptionDiscount', { percent: discountPercent(plan, selectedCycle(plan)) }) }}
              </UBadge>
            </div>

            <UButton
              block
              :label="isCurrentPlan(plan) ? t('subscriptionCurrentPlanButton') : (isPaid ? t('subscriptionUpgrade') : t('subscriptionSubscribe'))"
              :disabled="isCurrentPlan(plan) || checkoutBusy"
              :loading="checkoutBusy"
              @click="startCheckout(plan)"
            />
          </div>
        </UPageCard>
      </div>
    </div>

    <p class="text-xs text-muted">
      {{ t('subscriptionFooterNote') }}
    </p>
  </div>
</template>
