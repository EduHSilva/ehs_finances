<script setup lang="ts">
import * as z from 'zod'
import type { AuthFormField, FormSubmitEvent } from '@nuxt/ui'
import { useUser } from '~/plugins/userService'
import { getApiErrorCode, getApiErrorMessage, getApiErrorStatus } from '~/utils/apiError'
import { isValidCpf } from '~/utils/cpf'
import { googleProfileFromIdToken } from '~/composables/useGoogleIdentity'
import type { LoginResponse } from '~/services/userService'

const toast = useToast()
const loading = ref(false)
const googleLinkSubmitting = ref(false)
const { t } = useI18n()
const inviteToken = useState<string>('account-invite-token', () => '')
const { googleEnabled, requestGoogleIdToken } = useGoogleIdentity()

const googleLinkOpen = ref(false)
const googleLinkToken = ref<string | null>(null)
const googleLinkEmail = ref<string | null>(null)
const googleLinkPassword = ref('')
const googleLinkError = ref('')

function postLoginRoute() {
  return inviteToken.value ? '/settings/invites' : '/overview'
}

/** Aceita e-mail válido ou CPF válido (com ou sem máscara). */
function isValidEmailOrCpf(value: string) {
  const trimmed = value.trim()
  if (trimmed.includes('@')) return z.email().safeParse(trimmed).success
  return isValidCpf(trimmed)
}

const fields = computed<AuthFormField[]>(() => [{
  name: 'email',
  type: 'text',
  label: t('loginIdentifier'),
  placeholder: t('loginIdentifierPlaceholder'),
  help: t('loginIdentifierHelp'),
  autocomplete: 'username',
  autocapitalize: 'off',
  spellcheck: 'false',
  required: true,
  validateOnInputDelay: 0,
  defaultValue: ''
}, {
  name: 'password',
  type: 'password',
  label: t('password'),
  placeholder: t('passwordPlaceholder'),
  autocomplete: 'current-password',
  required: true,
  validateOnInputDelay: 0,
  defaultValue: ''
}])

function createLoginSchema() {
  return z.object({
    email: z.string(t('loginIdentifierRequired'))
      .trim()
      .min(1, t('loginIdentifierRequired'))
      .refine(value => !value || isValidEmailOrCpf(value), t('loginIdentifierInvalid')),
    password: z.string(t('passwordRequired')).min(1, t('passwordRequired')).min(8, t('passwordTooShort'))
  })
}

const schema = computed(() => createLoginSchema())

type Schema = z.output<ReturnType<typeof createLoginSchema>>

function loginErrorFallback() {
  return t('loginError')
}

type LoginOutcome = { kind: 'success', response: LoginResponse }
  | { kind: 'googleLinkRequired', email: string | null, tokenGmail: string }
  | { kind: 'error', status?: number, message: string }

async function performLogin(email: string | null, password: string | null, tokenGmail: string | null): Promise<LoginOutcome> {
  const { $userService } = useNuxtApp()
  try {
    const response = await $userService.login(email, password, tokenGmail)
    return { kind: 'success', response }
  } catch (error) {
    const status = getApiErrorStatus(error)
    const code = getApiErrorCode(error)
    if (tokenGmail && !password && status === 409 && code === 'GOOGLE_LINK_REQUIRED') {
      return {
        kind: 'googleLinkRequired',
        email: googleProfileFromIdToken(tokenGmail).email,
        tokenGmail
      }
    }
    return {
      kind: 'error',
      status,
      message: getApiErrorMessage(error, '') || ''
    }
  }
}

async function applyLoginSuccess(response: LoginResponse) {
  // Sem token = 202: conta sem acesso ao app, link de confirmação enviado.
  if (!response.data?.token) {
    toast.add({
      title: t('accessEmailSentTitle'),
      description: response.message || t('accessEmailSent'),
      icon: 'i-lucide-mail-check',
      color: 'info'
    })
    return
  }
  getTokenCookie().value = { token: response.data.token }
  useUser().value = response.data
  await navigateTo(postLoginRoute())
}

async function onSubmit(payload: FormSubmitEvent<Schema>) {
  loading.value = true
  try {
    const outcome = await performLogin(payload.data.email.trim(), payload.data.password, null)
    if (outcome.kind === 'success') {
      await applyLoginSuccess(outcome.response)
      return
    }
    toast.add({
      title: t('attention'),
      description: (outcome.kind === 'error' && outcome.message) || loginErrorFallback(),
      color: 'error'
    })
  } finally {
    loading.value = false
  }
}

async function handleGoogleToken(idToken: string) {
  loading.value = true
  try {
    const outcome = await performLogin(null, null, idToken)
    if (outcome.kind === 'success') {
      await applyLoginSuccess(outcome.response)
      return
    }
    if (outcome.kind === 'googleLinkRequired') {
      googleLinkToken.value = outcome.tokenGmail
      googleLinkEmail.value = outcome.email || googleProfileFromIdToken(idToken).email
      googleLinkPassword.value = ''
      googleLinkError.value = ''
      googleLinkOpen.value = true
      return
    }
    // 401 = conta Google não vinculada: orienta a entrar por senha e vincular no perfil.
    if (outcome.status === 401) {
      toast.add({
        title: t('googleNotLinkedTitle'),
        description: outcome.message || t('googleNotLinked'),
        icon: 'i-lucide-unlink',
        color: 'warning'
      })
      return
    }
    toast.add({
      title: t('attention'),
      description: outcome.message || t('googleLoginFailed'),
      color: 'error'
    })
  } finally {
    loading.value = false
  }
}

async function loginWithGoogle() {
  await requestGoogleIdToken(handleGoogleToken)
}

async function confirmGoogleLink() {
  if (!googleLinkToken.value || googleLinkSubmitting.value) return

  if (!googleLinkPassword.value) {
    googleLinkError.value = t('passwordRequired')
    return
  }

  googleLinkSubmitting.value = true
  googleLinkError.value = ''
  try {
    const outcome = await performLogin(null, googleLinkPassword.value, googleLinkToken.value)
    if (outcome.kind === 'success') {
      googleLinkOpen.value = false
      googleLinkPassword.value = ''
      await applyLoginSuccess(outcome.response)
      return
    }
    if (outcome.kind === 'error') {
      if (outcome.status === 400) {
        googleLinkError.value = outcome.message || t('googleLinkWrongPassword')
      } else if (outcome.status === 409) {
        googleLinkError.value = outcome.message || t('googleLinkConflict')
      } else if (outcome.status === 401) {
        googleLinkError.value = outcome.message || t('googleNotLinked')
      } else {
        googleLinkError.value = outcome.message || t('googleLinkError')
      }
      return
    }
    googleLinkError.value = t('googleLinkError')
  } finally {
    googleLinkSubmitting.value = false
  }
}

watch(googleLinkOpen, (open) => {
  if (open) return
  googleLinkPassword.value = ''
  googleLinkError.value = ''
  googleLinkSubmitting.value = false
})

const providers = computed(() => googleEnabled.value
  ? [{
      label: t('googleLoginAction'),
      icon: 'i-simple-icons-google',
      onClick: loginWithGoogle
    }]
  : [])
</script>

<template>
  <div class="auth-page flex min-h-screen flex-col">
    <header class="flex items-center justify-between gap-2 px-4 py-4 sm:px-6">
      <NuxtLink to="/" aria-label="Finanças" class="shrink-0">
        <BrandLogo />
      </NuxtLink>
      <UButton
        to="/"
        variant="ghost"
        color="neutral"
        icon="i-lucide-arrow-left"
        :label="$t('backToHome')"
        class="shrink-0"
      />
    </header>

    <div class="flex flex-1 items-center justify-center p-4">
      <UPageCard class="w-full max-w-md">
        <UAuthForm
          :schema="schema"
          :title="$t('loginTitle')"
          :description="$t('loginDescription')"
          icon="i-lucide-user"
          :fields="fields"
          :providers="providers"
          :validate-on="['blur', 'input', 'change']"
          :validate-on-input-delay="0"
          :separator="providers.length ? $t('or') : undefined"
          :submit="{ label: $t('loginSubmit'), loading, block: true }"
          @submit="onSubmit"
        >
          <template #password-hint>
            <a href="/user/reset-password" class="text-sm font-medium text-primary hover:underline">
              {{ $t('forgotPassword') }}
            </a>
          </template>

          <template #footer>
            <p class="text-sm text-muted">
              {{ $t('noAccount') }}
              <NuxtLink to="/auth/register" class="font-medium text-primary hover:underline">
                {{ $t('createAccount') }}
              </NuxtLink>
            </p>
          </template>
        </UAuthForm>
      </UPageCard>
    </div>

    <p class="pb-6 text-center text-xs text-muted">
      {{ $t('developedBy') }}
    </p>

    <UModal
      v-model:open="googleLinkOpen"
      :title="$t('googleLinkModalTitle')"
      :dismissible="!googleLinkSubmitting"
      class="max-w-md"
    >
      <template #body>
        <form
          class="space-y-4"
          novalidate
          @submit.prevent="confirmGoogleLink"
        >
          <p class="break-words text-sm leading-relaxed text-muted">
            <template v-if="googleLinkEmail">
              {{ $t('googleLinkModalPrompt', { email: googleLinkEmail }) }}
            </template>
            <template v-else>
              {{ $t('googleLinkModalPromptFallback') }}
            </template>
          </p>
          <UFormField
            name="googleLinkPassword"
            :label="$t('password')"
            :error="googleLinkError"
          >
            <UInput
              v-model="googleLinkPassword"
              type="password"
              class="w-full"
              :placeholder="$t('passwordPlaceholder')"
              autocomplete="current-password"
              :disabled="googleLinkSubmitting"
              @update:model-value="googleLinkError = ''"
            />
          </UFormField>
        </form>
      </template>

      <template #footer>
        <div class="flex w-full flex-col-reverse gap-2 sm:flex-row sm:justify-end">
          <UButton
            color="neutral"
            variant="ghost"
            :label="$t('cancel')"
            :disabled="googleLinkSubmitting"
            @click="googleLinkOpen = false"
          />
          <UButton
            :label="$t('googleLinkConfirm')"
            icon="i-lucide-link"
            :loading="googleLinkSubmitting"
            @click="confirmGoogleLink"
          />
        </div>
      </template>
    </UModal>
  </div>
</template>
