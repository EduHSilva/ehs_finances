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

/** Lê o e-mail do payload do ID token apenas para exibição na interface. */
export function googleEmailFromIdToken(token: string): string | null {
  try {
    const payload = token.split('.')[1]
    if (!payload) return null
    const normalized = payload.replace(/-/g, '+').replace(/_/g, '/')
    const padded = normalized + '='.repeat((4 - (normalized.length % 4)) % 4)
    const parsed = JSON.parse(atob(padded)) as { email?: unknown }
    return typeof parsed.email === 'string' && parsed.email.trim() ? parsed.email : null
  } catch {
    return null
  }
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
