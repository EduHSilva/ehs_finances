import { navigateTo } from '#imports'

export interface AssistantChatMessage {
  id: string
  role: 'user' | 'assistant'
  content: string
}

interface StreamEvent {
  event: string
  payload: Record<string, unknown>
}

/**
 * Conversa com o assistente de IA do Finanças. O histórico vive só nesta sessão
 * do navegador, separado por conta; o servidor não persiste nada e só consulta
 * os dados (somente leitura).
 */
export function useFinanceAssistant() {
  const config = useRuntimeConfig()
  const { t, locale } = useI18n()

  const conversations = useState<Record<string, AssistantChatMessage[]>>(
    'finance-assistant-messages', () => ({}))
  const loading = useState<boolean>('finance-assistant-loading', () => false)
  const error = useState<string | null>('finance-assistant-error', () => null)

  let controller: AbortController | null = null

  function messagesFor(accountId: string): AssistantChatMessage[] {
    if (!conversations.value[accountId]) conversations.value[accountId] = []
    return conversations.value[accountId]!
  }

  function clear(accountId: string) {
    cancel()
    conversations.value[accountId] = []
    error.value = null
  }

  function cancel() {
    controller?.abort()
    controller = null
    loading.value = false
  }

  async function send(accountId: string, text: string) {
    const content = text.trim()
    if (!content || loading.value) return
    error.value = null
    const history = messagesFor(accountId)
    history.push({ id: `user-${Date.now()}`, role: 'user', content })

    const payload = history
      .filter(message => message.content.trim())
      .slice(-9)
      .map(message => ({ role: message.role, content: message.content }))

    const assistant: AssistantChatMessage = {
      id: `assistant-${Date.now()}`,
      role: 'assistant',
      content: ''
    }
    history.push(assistant)
    loading.value = true
    controller = new AbortController()

    try {
      const base = `${config.public.apiUrl || apiOrigin()}/assistant/chat`
      const response = await fetch(base, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${getTokenCookie().value?.token || ''}`
        },
        body: JSON.stringify({ messages: payload, accountId, locale: locale.value }),
        signal: controller.signal
      })

      if (!response.ok) {
        await handleHttpError(response)
        removeIfEmpty(history, assistant)
        return
      }
      if (!response.body) {
        error.value = t('assistantError')
        removeIfEmpty(history, assistant)
        return
      }
      await consume(response.body, assistant)
      removeIfEmpty(history, assistant)
    } catch (cause) {
      if ((cause as Error)?.name === 'AbortError') {
        removeIfEmpty(history, assistant)
        return
      }
      error.value = t('assistantError')
      removeIfEmpty(history, assistant)
    } finally {
      loading.value = false
      controller = null
    }
  }

  async function consume(body: ReadableStream<Uint8Array>, assistant: AssistantChatMessage) {
    const reader = body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer = (buffer + decoder.decode(value, { stream: true })).replace(/\r\n/g, '\n')
      const parts = buffer.split('\n\n')
      buffer = parts.pop() ?? ''
      for (const part of parts) {
        const event = parseEvent(part)
        if (event) applyEvent(event, assistant)
      }
    }
    buffer += decoder.decode()
    const trailing = parseEvent(buffer.replace(/\r\n/g, '\n'))
    if (trailing) applyEvent(trailing, assistant)
  }

  function applyEvent(event: StreamEvent, assistant: AssistantChatMessage) {
    if (event.event === 'delta') {
      const text = typeof event.payload.text === 'string' ? event.payload.text : ''
      assistant.content += text
      return
    }
    if (event.event === 'error') {
      error.value = translateServerError(String(event.payload.message ?? ''))
    }
  }

  function translateServerError(message: string) {
    const normalized = message.toLowerCase()
    if (normalized.includes('sem acesso')) return t('assistantForbidden')
    if (normalized.includes('limite')) return t('assistantQuota')
    if (normalized.includes('indispon')) return t('assistantDataUnavailable')
    if (normalized.includes('configura')) return t('assistantNotConfigured')
    return t('assistantError')
  }

  async function handleHttpError(response: Response) {
    if (response.status === 401) {
      getTokenCookie().value = null
      await navigateTo('/auth/login')
      return
    }
    if (response.status === 403) {
      error.value = t('assistantForbidden')
      return
    }
    if (response.status === 429) {
      error.value = t('assistantQuota')
      return
    }
    error.value = t('assistantError')
  }

  function removeIfEmpty(history: AssistantChatMessage[], assistant: AssistantChatMessage) {
    if (assistant.content) return
    const index = history.indexOf(assistant)
    if (index >= 0) history.splice(index, 1)
  }

  function parseEvent(part: string): StreamEvent | null {
    let event = 'message'
    let data = ''
    for (const line of part.split('\n')) {
      if (line.startsWith('event:')) event = line.slice(6).trim()
      else if (line.startsWith('data:')) data += line.slice(5).trim()
    }
    if (!data) return null
    try {
      return { event, payload: JSON.parse(data) as Record<string, unknown> }
    } catch {
      return null
    }
  }

  return { conversations, messagesFor, send, cancel, clear, loading, error }
}
