type ApiErrorLike = {
  statusCode?: number
  status?: number
  data?: { message?: unknown }
  response?: {
    status?: number
    _data?: { message?: unknown }
  }
}

export function getApiErrorStatus(error: unknown): number | undefined {
  const e = error as ApiErrorLike | null
  return e?.statusCode ?? e?.status ?? e?.response?.status
}

/** Extrai a `message` do `DefaultResponse` devolvido pelo backend em erros 4xx/5xx. */
export function getApiErrorMessage(error: unknown): string | undefined {
  const e = error as ApiErrorLike | null
  const message = e?.data?.message ?? e?.response?._data?.message
  return typeof message === 'string' && message.trim() ? message : undefined
}
