import { navigateTo, useState } from '#imports'
import type { PlanLimitDetails } from '~/types'
import { getTokenCookie } from './util'

type FetchOptions = Parameters<typeof $fetch>[1]

type FetchErrorLike = {
  statusCode?: number
  status?: number
  data?: unknown
  response?: { status?: number, _data?: unknown }
}

/** Lê o corpo JSON do erro tanto no formato do `$fetch` quanto no `response._data`. */
function errorBody(error: FetchErrorLike): Record<string, unknown> | null {
  const body = error.data ?? error.response?._data
  return body && typeof body === 'object' ? body as Record<string, unknown> : null
}

/**
 * `$fetch` com o tratamento de sessão dos sites EHS: 401 limpa o token e volta
 * para o login. 403 é permissão negada e não derruba a sessão.
 *
 * 402 `PLAN_LIMIT_EXCEEDED` abre o modal global de upgrade, mas o erro original
 * continua sendo relançado para as telas tratarem como antes.
 */
export async function apiFetch<T = unknown>(url: string, options: FetchOptions = {}): Promise<T> {
  try {
    return await $fetch<T>(url, options)
  } catch (cause) {
    const error = cause as FetchErrorLike
    const status = error.statusCode ?? error.status ?? error.response?.status

    if (status === 401 && !url.includes('/auth/login')) {
      getTokenCookie().value = null
      await navigateTo('/auth/login')
    }

    const body = errorBody(error)
    if (status === 402 && body?.code === 'PLAN_LIMIT_EXCEEDED') {
      const planLimit = useState<PlanLimitDetails | null>('plan-limit-modal', () => null)
      planLimit.value = {
        code: 'PLAN_LIMIT_EXCEEDED',
        feature: typeof body.feature === 'string' ? body.feature : undefined,
        limit: typeof body.limit === 'number' ? body.limit : undefined,
        current: typeof body.current === 'number' ? body.current : null,
        message: typeof body.message === 'string' ? body.message : undefined
      }
    }

    throw cause
  }
}
