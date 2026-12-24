import type { BillingCycle, CheckoutSession, PortalSession, SubscriptionMe, SubscriptionPlan } from '~/types'
import { getTokenCookie } from '~/utils/util'
import { apiFetch } from '~/utils/apiFetch'

export interface PaymentServiceOptions {
  apiUrl: string | unknown
}

export interface CreateCheckoutRequest {
  planCode: string
  cycle: BillingCycle
}

export interface PaymentService {
  getPlans(): Promise<SubscriptionPlan[]>
  getSubscriptionMe(): Promise<SubscriptionMe>
  createCheckout(request: CreateCheckoutRequest): Promise<CheckoutSession>
  createPortalSession(): Promise<PortalSession>
}

/** Cliente do microserviço `payments`: respostas JSON diretas (sem `DefaultResponse`). */
export default function paymentService({ apiUrl }: PaymentServiceOptions): PaymentService {
  const baseUrl = String(apiUrl)
  const authHeaders = () => ({ Authorization: `Bearer ${getTokenCookie().value?.token || ''}` })

  return {
    getPlans: () => apiFetch(`${baseUrl}plans`, { headers: authHeaders() }),
    getSubscriptionMe: () => apiFetch(`${baseUrl}subscriptions/me`, { headers: authHeaders() }),
    createCheckout: request => apiFetch(`${baseUrl}subscriptions/checkout`, {
      headers: authHeaders(),
      method: 'POST',
      body: request
    }),
    createPortalSession: () => apiFetch(`${baseUrl}subscriptions/portal`, {
      headers: authHeaders(),
      method: 'POST'
    })
  }
}
