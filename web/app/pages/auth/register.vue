<script setup lang="ts">
import * as z from 'zod'
import type { AuthFormField, ButtonProps, FormSubmitEvent } from '@nuxt/ui'
import { formatCpf, isValidCpf, normalizeCpf } from '~/utils/cpf'
import { getApiErrorCode, getApiErrorMessage, getApiErrorStatus } from '~/utils/apiError'
import { googleProfileFromIdToken, useGoogleIdentity } from '~/composables/useGoogleIdentity'

const toast = useToast()
const { t } = useI18n()
const loading = ref(false)
const googleToken = ref<string | null>(null)
const googleEmail = ref<string | null>(null)
const usernameEditedByUser = ref(false)
const registerError = ref<{ message: string, cpfConflict: boolean } | null>(null)
const registerSuccessOpen = ref(false)
const registerSuccessMessage = ref('')
const { googleEnabled, requestGoogleIdToken } = useGoogleIdentity()

type AuthFormApi = {
  state: Record<string, unknown>
  formRef?: {
    setErrors: (errors: { name?: string, message: string }[]) => void
    clear: (name?: string | RegExp) => void
  }
}

const authFormRef = ref<AuthFormApi | null>(null)

function getAuthForm(): AuthFormApi | undefined {
  return authFormRef.value ?? undefined
}

function clearFieldError(name: string) {
  getAuthForm()?.formRef?.clear(name)
}

function setFieldError(name: string, message: string) {
  getAuthForm()?.formRef?.setErrors([{ name, message }])
}

const fields = computed<AuthFormField[]>(() => [{
  name: 'username',
  type: 'text',
  label: t('username'),
  placeholder: t('usernamePlaceholder'),
  autocomplete: 'name',
  required: true,
  validateOnInputDelay: 0,
  defaultValue: ''
}, {
  name: 'email',
  type: 'email',
  label: t('email'),
  placeholder: t('emailPlaceholder'),
  help: googleToken.value ? t('googleEmailLockedHint') : undefined,
  autocomplete: 'email',
  required: true,
  validateOnInputDelay: 0,
  defaultValue: ''
}, {
  name: 'cpf',
  type: 'text',
  label: t('cpf'),
  placeholder: t('cpfPlaceholder'),
  autocomplete: 'off',
  required: true,
  validateOnInputDelay: 0,
  defaultValue: ''
}, {
  name: 'password',
  type: 'password',
  label: t('password'),
  placeholder: t('passwordPlaceholder'),
  autocomplete: 'new-password',
  required: true,
  validateOnInputDelay: 0,
  defaultValue: ''
}])

function createRegisterSchema() {
  return z.object({
    username: z.string(t('usernameRequired'))
      .trim()
      .min(1, t('usernameRequired'))
      .min(2, t('usernameTooShort')),
    email: z.string(t('emailRequired'))
      .trim()
      .min(1, t('emailRequired'))
      .refine(value => !value || z.email().safeParse(value).success, t('emailInvalid')),
    cpf: z.string(t('cpfRequired'))
      .min(1, t('cpfRequired'))
      .refine(value => !value || isValidCpf(value), t('cpfInvalid')),
    password: z.string(t('passwordRequired')).min(1, t('passwordRequired')).min(8, t('passwordTooShort'))
  })
}

const schema = computed(() => createRegisterSchema())

type Schema = z.output<ReturnType<typeof createRegisterSchema>>

function setCpfValue(state: Record<string, unknown>, value: string | number) {
  state.cpf = formatCpf(String(value ?? ''))
  if (registerError.value) registerError.value = null
  clearFieldError('cpf')
}

function onUsernameInput() {
  usernameEditedByUser.value = true
}

function clearGoogleLink() {
  googleToken.value = null
  googleEmail.value = null
}

function selectGoogle() {
  requestGoogleIdToken((token) => {
    const profile = googleProfileFromIdToken(token)
    if (!profile.email) {
      toast.add({
        title: t('attention'),
        description: t('googleEmailUnknown'),
        color: 'error'
      })
      return
    }

    googleToken.value = token
    googleEmail.value = profile.email

    const form = getAuthForm()
    if (form?.state) {
      form.state.email = profile.email
      if (profile.name && (!usernameEditedByUser.value || !String(form.state.username || '').trim())) {
        form.state.username = profile.name
      }
    }
    registerError.value = null
    form?.formRef?.clear()
  })
}

const googleProviders = computed<ButtonProps[]>(() => {
  if (!googleEnabled.value) return []
  if (googleToken.value) {
    const email = googleEmail.value
    return [{
      label: email ? t('googleLinkSelected', { email }) : t('googleSelectedRemove'),
      icon: 'i-lucide-check',
      color: 'success',
      onClick: clearGoogleLink
    }]
  }
  return [{
    label: t('linkGoogleOptional'),
    icon: 'i-simple-icons-google',
    onClick: selectGoogle
  }]
})

const separator = computed(() => {
  if (!googleEnabled.value) return undefined
  return googleToken.value ? t('googleLinkAndFill') : t('googleLinkOrFill')
})

watch(
  () => {
    const state = getAuthForm()?.state
    if (!state) return []
    return [state.username, state.email, state.cpf, state.password]
  },
  () => {
    if (registerError.value) registerError.value = null
  }
)

function handleRegisterError(error: unknown) {
  const status = getApiErrorStatus(error)
  const code = getApiErrorCode(error)
  const backendMessage = getApiErrorMessage(error, '') || ''

  if (status === 409) {
    const isGoogleConflict = /google/i.test(backendMessage) || Boolean(code?.toUpperCase().includes('GOOGLE'))
    if (isGoogleConflict) {
      registerError.value = {
        message: backendMessage || t('registerFailed'),
        cpfConflict: false
      }
      return
    }

    const fieldMessage = backendMessage || t('cpfConflict')
    setFieldError('cpf', fieldMessage)
    registerError.value = {
      message: fieldMessage,
      cpfConflict: true
    }
    return
  }

  const message = backendMessage || (status === 400 ? t('registerInvalid') : t('registerFailed'))
  registerError.value = { message, cpfConflict: false }
}

async function onSubmit(payload: FormSubmitEvent<Schema>) {
  registerError.value = null
  loading.value = true
  const { $userService } = useNuxtApp()
  const email = payload.data.email.trim()
  try {
    const response = await $userService.register(
      payload.data.username.trim(),
      email,
      payload.data.password,
      normalizeCpf(payload.data.cpf),
      googleToken.value
    )
    registerSuccessMessage.value = response.message || t('registerSuccessDescription', { email })
    registerSuccessOpen.value = true
  } catch (error) {
    handleRegisterError(error)
  } finally {
    loading.value = false
  }
}

async function goToLogin() {
  registerSuccessOpen.value = false
  await navigateTo('/auth/login')
}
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
          ref="authFormRef"
          :schema="schema"
          :title="$t('registerTitle')"
          :description="$t('registerDescription')"
          icon="i-lucide-user-plus"
          :fields="fields"
          :providers="googleProviders"
          :separator="separator"
          :validate-on="['blur', 'input', 'change']"
          :validate-on-input-delay="0"
          :submit="{ label: $t('registerSubmit'), loading, block: true }"
          @submit="onSubmit"
        >
          <template #username-field="{ state }">
            <UInput
              v-model="state.username"
              type="text"
              class="w-full"
              :placeholder="$t('usernamePlaceholder')"
              autocomplete="name"
              @update:model-value="onUsernameInput"
            />
          </template>

          <template #email-field="{ state }">
            <UInput
              v-model="state.email"
              type="email"
              class="w-full"
              :placeholder="$t('emailPlaceholder')"
              autocomplete="email"
              :disabled="Boolean(googleToken)"
            />
          </template>

          <template #cpf-field="{ state }">
            <UInput
              :model-value="formatCpf(String(state.cpf || ''))"
              icon="i-lucide-id-card"
              :placeholder="$t('cpfPlaceholder')"
              inputmode="numeric"
              autocomplete="off"
              maxlength="14"
              class="w-full"
              @update:model-value="value => setCpfValue(state, value)"
            />
          </template>

          <template #validation>
            <div
              v-if="registerError"
              role="alert"
              class="rounded-xl border border-error/30 bg-error/10 p-3.5 text-sm"
            >
              <div class="flex items-start gap-2.5">
                <UIcon
                  name="i-lucide-alert-triangle"
                  class="mt-0.5 size-4 shrink-0 text-error"
                />
                <div class="min-w-0 space-y-2">
                  <p class="break-words font-medium text-default">
                    {{ registerError.message }}
                  </p>
                  <template v-if="registerError.cpfConflict">
                    <p
                      v-if="registerError.message !== $t('cpfConflictGuidance')"
                      class="break-words leading-relaxed text-muted"
                    >
                      {{ $t('cpfConflictGuidance') }}
                    </p>
                    <UButton
                      to="/auth/login"
                      size="xs"
                      variant="soft"
                      icon="i-lucide-log-in"
                      :label="$t('goToLogin')"
                    />
                  </template>
                </div>
              </div>
            </div>
          </template>

          <template #footer>
            <p class="text-sm text-muted">
              {{ $t('haveAccount') }}
              <NuxtLink to="/auth/login" class="font-medium text-primary hover:underline">
                {{ $t('login') }}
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
      v-model:open="registerSuccessOpen"
      :title="$t('registerSuccessTitle')"
      :dismissible="false"
      :close="false"
      class="max-w-md"
    >
      <template #body>
        <div class="space-y-3 text-sm">
          <p class="break-words font-medium text-default">
            {{ registerSuccessMessage }}
          </p>
          <p class="leading-relaxed text-muted">
            {{ $t('registerSuccessGuidance') }}
          </p>
        </div>
      </template>

      <template #footer>
        <div class="flex w-full justify-end">
          <UButton
            :label="$t('goToLogin')"
            icon="i-lucide-log-in"
            class="w-full sm:w-auto"
            @click="goToLogin"
          />
        </div>
      </template>
    </UModal>
  </div>
</template>
