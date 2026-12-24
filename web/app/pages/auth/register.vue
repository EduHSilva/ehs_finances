<script setup lang="ts">
import * as z from 'zod'
import type { AuthFormField, ButtonProps, FormSubmitEvent } from '@nuxt/ui'
import { formatCpf, isValidCpf, normalizeCpf } from '~/utils/cpf'
import { getApiErrorMessage } from '~/utils/apiError'
import { googleEmailFromIdToken, useGoogleIdentity } from '~/composables/useGoogleIdentity'

const toast = useToast()
const { t } = useI18n()
const loading = ref(false)
const registeredEmail = ref('')
const googleToken = ref<string | null>(null)
const googleEmail = ref<string | null>(null)
const { googleEnabled, requestGoogleIdToken } = useGoogleIdentity()

const fields: AuthFormField[] = [{
  name: 'username',
  type: 'text',
  label: $t('username'),
  placeholder: 'Maria Silva',
  required: true
}, {
  name: 'email',
  type: 'email',
  label: $t('email'),
  placeholder: 'voce@email.com',
  required: true
}, {
  name: 'cpf',
  type: 'text',
  label: $t('cpf'),
  placeholder: '000.000.000-00',
  required: true
}, {
  name: 'password',
  type: 'password',
  label: $t('password'),
  placeholder: '••••••••',
  required: true
}]

const schema = z.object({
  username: z.string().trim().min(2, 'Must be at least 2 characters'),
  email: z.email('Invalid email'),
  cpf: z.string().refine(value => isValidCpf(value), { message: t('cpfInvalid') }),
  password: z.string('Password is required').min(8, 'Must be at least 8 characters')
})

type Schema = z.output<typeof schema>

function slotCpf(state: Record<string, unknown> | undefined): string {
  return formatCpf(String(state?.cpf ?? ''))
}

function setSlotCpf(state: Record<string, unknown> | undefined, value: unknown) {
  if (state) state.cpf = formatCpf(String(value ?? ''))
}

function clearGoogleLink() {
  googleToken.value = null
  googleEmail.value = null
}

async function selectGoogle() {
  await requestGoogleIdToken((token) => {
    googleToken.value = token
    googleEmail.value = googleEmailFromIdToken(token)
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

async function onSubmit(payload: FormSubmitEvent<Schema>) {
  const { $userService } = useNuxtApp()
  loading.value = true
  try {
    await $userService.register(
      payload.data.username,
      payload.data.email,
      payload.data.password,
      normalizeCpf(payload.data.cpf),
      googleToken.value
    )
    registeredEmail.value = payload.data.email
  } catch (error) {
    // 400/409 do backend (CPF inválido/já cadastrado, Google em conflito) vêm em `message`.
    toast.add({
      title: t('attention'),
      description: getApiErrorMessage(error) || t('registerFailed'),
      color: 'error'
    })
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page flex min-h-screen flex-col">
    <header class="flex items-center justify-between px-6 py-4">
      <NuxtLink to="/" aria-label="Finanças">
        <BrandLogo />
      </NuxtLink>
      <UButton to="/" variant="ghost" color="neutral" icon="i-lucide-arrow-left" :label="$t('backToHome')" />
    </header>

    <div class="flex flex-1 items-center justify-center p-4">
      <UPageCard class="w-full max-w-md">
        <UAlert
          v-if="registeredEmail"
          color="success"
          variant="subtle"
          icon="i-lucide-mail-check"
          :title="$t('registerSuccessTitle')"
          :description="$t('registerSuccessDescription', { email: registeredEmail })"
        >
          <template #actions>
            <UButton to="/auth/login" :label="$t('login')" size="sm" />
          </template>
        </UAlert>

        <UAuthForm
          v-else
          :schema="schema"
          :title="$t('registerTitle')"
          :description="$t('registerDescription')"
          icon="i-lucide-user-plus"
          :fields="fields"
          :providers="googleProviders"
          :separator="separator"
          :submit="{ label: $t('registerSubmit'), loading }"
          @submit="onSubmit"
        >
          <template #cpf-field="{ state }">
            <UInput
              :model-value="slotCpf(state)"
              placeholder="000.000.000-00"
              inputmode="numeric"
              autocomplete="off"
              class="w-full"
              @update:model-value="value => setSlotCpf(state, value)"
            />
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
      Desenvolvido por EHS Solutions
    </p>
  </div>
</template>
