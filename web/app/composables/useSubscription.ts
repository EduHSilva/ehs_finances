import type { BillingCycle, CheckoutSession, SubscriptionMe, SubscriptionPlan } from '~/types'
import type { CreateCheckoutRequest, PaymentService } from '~/services/paymentService'
import { useUser } from '~/plugins/userService'
import { getApiErrorMessage } from '~/utils/apiError'

export const BILLING_CYCLES: BillingCycle[] = ['MONTHLY', 'QUARTERLY', 'YEARLY']
export const CYCLE_MONTHS: Record<BillingCycle, number> = {
  MONTHLY: 1,
  QUARTERLY: 3,
  YEARLY: 12
}

export function cycleLabelKey(cycle: string) {
  const key = `subscriptionCycle${cycle.charAt(0)}${cycle.slice(1).toLowerCase()}`
  return key
}

export function subscriptionStatusKey(status?: string | null) {
  if (!status) return 'subscriptionStatusFree'
  return `subscriptionStatus${status.charAt(0)}${status.slice(1).toLowerCase()}`
}

export function planFeatureMessageKey(feature?: string | null) {
  switch (feature) {
    case 'accountsPf':
    case 'accountsPj':
      return 'planLimitAccounts'
    case 'cardsPerAccount':
      return 'planLimitCards'
    case 'memberInvites':
      return 'planLimitMembers'
    case 'transfers':
      return 'planLimitTransfers'
    case 'statementImport':
      return 'planLimitImport'
    default:
      return 'planLimitGeneric'
  }
}

export function useSubscription() {
  const { $paymentService } = useNuxtApp()
  const service = $paymentService as unknown as PaymentService
  const { t } = useI18n()
  const user = useUser()
  const userKey = user.value?.id || 'anonymous'
  const me = useState<SubscriptionMe | null>(`subscription-me:${userKey}`, () => null)
  const plans = useState<SubscriptionPlan[]>('subscription-plans', () => [])
  const loaded = useState<boolean>(`subscription-loaded:${userKey}`, () => false)
  const plansLoaded = useState<boolean>('subscription-plans-loaded', () => false)
  const loading = useState<boolean>('subscription-loading', () => false)
  const plansLoading = useState<boolean>('subscription-plans-loading', () => false)
  const loadError = useState<string>('subscription-error', () => '')
  const plansError = useState<string>('subscription-plans-error', () => '')
  const checkoutBusy = useState<boolean>('subscription-checkout-busy', () => false)
  const portalBusy = useState<boolean>('subscription-portal-busy', () => false)

  const isAdmin = computed(() => Boolean(user.value?.roles?.includes('ADMIN')) || me.value?.admin === true)
  const finances = computed(() => me.value?.apps?.FINANCES ?? null)
  const isPaid = computed(() => isAdmin.value || finances.value?.plan === 'PAY')
  const subscription = computed(() => me.value?.subscription ?? null)
  const hasSubscription = computed(() => !!subscription.value)

  function errorMessage(cause: unknown, fallbackKey: string) {
    return getApiErrorMessage(cause) || t(fallbackKey)
  }

  async function load(force = false) {
    if (loading.value) return
    if (loaded.value && !force) return
    loading.value = true
    loadError.value = ''
    try {
      me.value = await service.getSubscriptionMe()
      loaded.value = true
    } catch (cause) {
      loadError.value = errorMessage(cause, 'subscriptionLoadError')
    } finally {
      loading.value = false
    }
  }

  async function loadPlans(force = false) {
    if (plansLoading.value) return
    if (plansLoaded.value && !force) return
    plansLoading.value = true
    plansError.value = ''
    try {
      const response = await service.getPlans()
      plans.value = Array.isArray(response) ? response : []
      plansLoaded.value = true
    } catch (cause) {
      plansError.value = errorMessage(cause, 'subscriptionPlansLoadError')
    } finally {
      plansLoading.value = false
    }
  }

  async function checkout(request: CreateCheckoutRequest): Promise<CheckoutSession | null> {
    if (checkoutBusy.value) return null
    checkoutBusy.value = true
    try {
      const session = await service.createCheckout(request)
      if (session?.url && import.meta.client) window.location.assign(session.url)
      return session
    } catch (cause) {
      throw new Error(errorMessage(cause, 'subscriptionCheckoutError'))
    } finally {
      checkoutBusy.value = false
    }
  }

  async function openPortal(): Promise<boolean> {
    if (portalBusy.value) return false
    portalBusy.value = true
    try {
      const session = await service.createPortalSession()
      if (session?.url && import.meta.client) window.location.assign(session.url)
      return true
    } catch (cause) {
      throw new Error(errorMessage(cause, 'subscriptionPortalError'))
    } finally {
      portalBusy.value = false
    }
  }

  return {
    me,
    plans,
    loaded,
    plansLoaded,
    loading,
    plansLoading,
    loadError,
    plansError,
    checkoutBusy,
    portalBusy,
    isAdmin,
    finances,
    isPaid,
    subscription,
    hasSubscription,
    load,
    loadPlans,
    checkout,
    openPortal
  }
}
