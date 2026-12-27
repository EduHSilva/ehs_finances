type ApiErrorBody = {
  message?: unknown
  code?: unknown
  data?: { code?: unknown, message?: unknown }
}

type ApiErrorLike = {
  statusCode?: number
  status?: number
  data?: ApiErrorBody
  response?: {
    status?: number
    _data?: ApiErrorBody
  }
}

function errorBody(error: unknown): ApiErrorBody | null {
  const e = error as ApiErrorLike | null
  const body = e?.data ?? e?.response?._data
  return body && typeof body === 'object' ? body : null
}

export function getApiErrorStatus(error: unknown): number | undefined {
  const e = error as ApiErrorLike | null
  return e?.statusCode ?? e?.status ?? e?.response?.status
}

/** Código de erro do `DefaultResponse` (`data.code` ou `data` aninhado). */
export function getApiErrorCode(error: unknown): string | undefined {
  const body = errorBody(error)
  if (!body) return undefined
  if (typeof body.code === 'string' && body.code.trim()) return body.code.trim()
  const nested = body.data
  if (nested && typeof nested === 'object' && typeof nested.code === 'string' && nested.code.trim()) {
    return nested.code.trim()
  }
  return undefined
}

/** Extrai a `message` do `DefaultResponse` devolvido pelo backend em erros 4xx/5xx. */
export function getApiErrorMessage(error: unknown, fallback?: string): string | undefined {
  const body = errorBody(error)
  const candidates = [body?.message, body?.data?.message]
  for (const message of candidates) {
    if (typeof message === 'string' && message.trim()) return message.trim()
    if (Array.isArray(message)) {
      const joined = message.filter(item => typeof item === 'string' && item.trim()).join(' ')
      if (joined) return joined
    }
  }
  return fallback
}
