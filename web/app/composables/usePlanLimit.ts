import type { PlanLimitDetails } from '~/types'

export function usePlanLimit() {
  const planLimit = useState<PlanLimitDetails | null>('plan-limit-modal', () => null)

  function close() {
    planLimit.value = null
  }

  return { planLimit, close }
}
