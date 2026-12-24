<script setup lang="ts">
import * as z from 'zod'
import type { AuthFormField, FormSubmitEvent } from '@nuxt/ui'
import { useUser } from '~/plugins/userService'
import { getApiErrorMessage, getApiErrorStatus } from '~/utils/apiError'

const toast = useToast()
const loading = ref(false)
const { t } = useI18n()
const inviteToken = useState<string>('account-invite-token', () => '')
const { googleEnabled, requestGoogleIdToken } = useGoogleIdentity()

function postLoginRoute() {
  return inviteToken.value ? '/settings/members' : '/overview'
}

async function loginWithGoogle() {
  await requestGoogleIdToken(submitGoogle)
}

async function submitGoogle(idToken: string) {
  const { $userService } = useNuxtApp()
  loading.value = true
  try {
    const response = await $userService.login(null, null, idToken)
    // Sem token = 202: conta sem acesso ao app, link de confirmação enviado.
    if (!response.data?.token) {
      toast.add({
        title: t('accessEmailSentTitle'),
        description: response.message || t('accessEmailSent'),
        color: 'info'
      })
      return
    }
    getTokenCookie().value = { token: response.data.token }
    useUser().value = response.data
    await navigateTo(postLoginRoute())
  } catch (error) {
    // 401 = conta Google não vinculada: orienta a entrar por senha e vincular no perfil.
    if (getApiErrorStatus(error) === 401) {
      toast.add({
        title: t('googleNotLinkedTitle'),
        description: getApiErrorMessage(error) || t('googleNotLinked'),
        color: 'error'
      })
      return
    }
    toast.add({ title: t('attention'), description: t('googleLoginFailed'), color: 'error' })
  } finally {
    loading.value = false
  }
}

const providers = computed(() => googleEnabled.value
  ? [{
      label: t('googleLoginAction'),
      icon: 'i-simple-icons-google',
      onClick: loginWithGoogle
    }]
  : [])

const fields: AuthFormField[] = [{
  name: 'email',
  type: 'email',
  label: $t('email'),
  placeholder: 'voce@email.com',
  required: true
}, {
  name: 'password',
  type: 'password',
  label: $t('password'),
  placeholder: '••••••••',
  required: true
}]

const schema = z.object({
  email: z.email('Invalid email'),
  password: z.string('Password is required').min(8, 'Must be at least 8 characters')
})

type Schema = z.output<typeof schema>

async function onSubmit(payload: FormSubmitEvent<Schema>) {
  const { $userService } = useNuxtApp()
  loading.value = true
  try {
    const response = await $userService.login(payload.data.email, payload.data.password)
    // Sem token = 202: conta sem acesso ao app, link de confirmação enviado.
    if (!response.data?.token) {
      toast.add({
        title: $t('accessEmailSentTitle'),
        description: response.message || $t('accessEmailSent'),
        color: 'info'
      })
      return
    }
    getTokenCookie().value = { token: response.data.token }
    useUser().value = response.data
    await navigateTo(postLoginRoute())
  } catch {
    toast.add({ title: $t('attention'), description: $t('loginError'), color: 'error' })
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
        <UAuthForm
          :schema="schema"
          :title="$t('loginTitle')"
          :description="$t('loginDescription')"
          icon="i-lucide-user"
          :fields="fields"
          :providers="providers"
          :separator="providers.length ? $t('or') : undefined"
          :submit="{ label: $t('loginSubmit'), loading }"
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
      Desenvolvido por EHS Solutions
    </p>
  </div>
</template>
