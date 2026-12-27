type GoogleTokenResponse = {
  credential?: string
}

type GoogleWindow = Window & {
  google?: {
    accounts?: {
      id?: {
        initialize: (options: {
          client_id: string
          callback: (response: GoogleTokenResponse) => void
          auto_select?: boolean
          use_fedcm_for_prompt?: boolean
          cancel_on_tap_outside?: boolean
        }) => void
        prompt: () => void
      }
    }
  }
}

async function ensureGoogleScriptLoaded(): Promise<boolean> {
  if (!import.meta.client) return false
  const w = window as GoogleWindow
  if (w.google?.accounts?.id) return true

  const existing = document.querySelector('script[src="https://accounts.google.com/gsi/client"]')
  if (existing) {
    if ((window as GoogleWindow).google?.accounts?.id) return true
    await new Promise<void>(resolve => existing.addEventListener('load', () => resolve(), { once: true }))
    return Boolean((window as GoogleWindow).google?.accounts?.id)
  }

  await new Promise<void>((resolve, reject) => {
    const script = document.createElement('script')
    script.src = 'https://accounts.google.com/gsi/client'
    script.async = true
    script.defer = true
    script.onload = () => resolve()
    script.onerror = () => reject(new Error('Failed to load Google script'))
    document.head.appendChild(script)
  })

  return Boolean((window as GoogleWindow).google?.accounts?.id)
}

type GoogleCredentialPayload = {
  email?: unknown
  name?: unknown
  given_name?: unknown
  family_name?: unknown
}

export type GoogleProfile = {
  email: string | null
  name: string | null
}

function decodeGoogleIdToken(token: string): GoogleCredentialPayload | null {
  try {
    const payload = token.split('.')[1]
    if (!payload) return null
    const normalized = payload.replace(/-/g, '+').replace(/_/g, '/')
    const padded = normalized + '='.repeat((4 - (normalized.length % 4)) % 4)
    const binary = atob(padded)
    const json = decodeURIComponent(Array.from(binary)
      .map(char => `%${char.charCodeAt(0).toString(16).padStart(2, '0')}`)
      .join(''))
    const parsed = JSON.parse(json) as unknown
    return parsed && typeof parsed === 'object' ? parsed as GoogleCredentialPayload : null
  } catch {
    return null
  }
}

/**
 * Lê e-mail e nome do payload do ID token apenas para exibição/preenchimento na UI.
 * A validação e o vínculo são sempre feitos pelo backend.
 */
export function googleProfileFromIdToken(token: string): GoogleProfile {
  const payload = decodeGoogleIdToken(token)
  if (!payload) return { email: null, name: null }

  const email = typeof payload.email === 'string' && payload.email.trim()
    ? payload.email.trim()
    : null

  const explicitName = typeof payload.name === 'string' ? payload.name.trim() : ''
  const givenName = typeof payload.given_name === 'string' ? payload.given_name.trim() : ''
  const familyName = typeof payload.family_name === 'string' ? payload.family_name.trim() : ''
  const composedName = [givenName, familyName].filter(Boolean).join(' ').trim()
  const emailPrefix = email ? email.split('@')[0]?.trim() || null : null
  const name = explicitName || composedName || emailPrefix || null

  return { email, name }
}

/** Lê o e-mail do payload do ID token apenas para exibição na interface. */
export function googleEmailFromIdToken(token: string): string | null {
  return googleProfileFromIdToken(token).email
}

/** Fluxo Google Identity Services (web): carrega o script e devolve o ID token. */
export function useGoogleIdentity() {
  const config = useRuntimeConfig()
  const { t } = useI18n()
  const toast = useToast()

  const googleEnabled = computed(() => Boolean(config.public.googleClientId))

  async function requestGoogleIdToken(onToken: (idToken: string) => Promise<void> | void): Promise<boolean> {
    if (!import.meta.client) return false
    const clientId = config.public.googleClientId
    if (!clientId) {
      toast.add({ title: t('attention'), description: t('googleUnavailable'), color: 'error' })
      return false
    }

    const loaded = await ensureGoogleScriptLoaded().catch(() => false)
    if (!loaded) {
      toast.add({ title: t('attention'), description: t('googleUnavailable'), color: 'error' })
      return false
    }

    const w = window as GoogleWindow
    w.google?.accounts?.id?.initialize({
      client_id: clientId,
      callback: async (response) => {
        const token = response.credential
        if (!token) return
        await onToken(token)
      },
      auto_select: false,
      use_fedcm_for_prompt: false,
      cancel_on_tap_outside: true
    })
    w.google?.accounts?.id?.prompt()
    return true
  }

  return { googleEnabled, requestGoogleIdToken }
}
