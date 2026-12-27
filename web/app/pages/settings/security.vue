<script setup lang="ts">
import * as z from 'zod'
import type { FormError, FormSubmitEvent } from '@nuxt/ui'
import { useUser } from '~/plugins/userService'
import { getApiErrorMessage, getApiErrorStatus } from '~/utils/apiError'
import { googleProfileFromIdToken } from '~/composables/useGoogleIdentity'
import type { User } from '~/utils/types'

const toast = useToast()
const { t } = useI18n()
const user = useUser()
const { $userService } = useNuxtApp()
const { googleEnabled, requestGoogleIdToken } = useGoogleIdentity()
const googleLoading = ref(false)
const passwordSaving = ref(false)
const showUnlinkGoogle = ref(false)

const googleLinked = computed(() => Boolean(user.value?.googleLinked))
const googleEmail = computed(() => user.value?.googleEmail || '')

async function refreshUser() {
  try {
    const response = await $userService.getUser()
    if (response.data) {
      user.value = response.data
      if (response.data.token) {
        getTokenCookie().value = { token: response.data.token }
      }
    }
  } catch {
    // Mantém os dados atuais; o vínculo já foi alterado no backend.
  }
}

async function linkGoogle() {
  if (googleLoading.value) return
  await requestGoogleIdToken(async (idToken) => {
    const profile = googleProfileFromIdToken(idToken)
    const selectedEmail = profile.email?.trim() || ''
    const accountEmail = user.value?.email?.trim() || ''

    if (!selectedEmail) {
      toast.add({
        title: t('attention'),
        description: t('googleEmailUnknown'),
        color: 'error'
      })
      return
    }

    if (accountEmail && selectedEmail.toLowerCase() !== accountEmail.toLowerCase()) {
      toast.add({
        title: t('attention'),
        description: t('googleEmailMismatchProfile', { googleEmail: selectedEmail, email: accountEmail }),
        color: 'error'
      })
      return
    }

    googleLoading.value = true
    try {
      const response = await $userService.linkGoogle(idToken)
      await refreshUser()
      toast.add({
        title: response.message || t('googleLinkedSuccess'),
        color: 'success',
        icon: 'i-lucide-check'
      })
    } catch (error) {
      const status = getApiErrorStatus(error)
      const fallback = status === 409
        ? t('googleLinkConflict')
        : status === 400
          ? t('googleEmailMismatch')
          : t('googleLinkFailed')
      toast.add({
        title: t('attention'),
        description: getApiErrorMessage(error, fallback),
        color: 'error'
      })
    } finally {
      googleLoading.value = false
    }
  })
}

async function unlinkGoogle() {
  if (googleLoading.value) return
  googleLoading.value = true
  try {
    const response = await $userService.unlinkGoogle()
    await refreshUser()
    showUnlinkGoogle.value = false
    toast.add({
      title: response.message || t('googleUnlinkedSuccess'),
      color: 'success',
      icon: 'i-lucide-check'
    })
  } catch (error) {
    // 409 sem senha local: o backend explica que é preciso definir uma senha antes.
    toast.add({
      title: t('attention'),
      description: getApiErrorMessage(error, t('googleUnlinkFailed')),
      color: 'error'
    })
  } finally {
    googleLoading.value = false
  }
}

function createPasswordSchema() {
  return z.object({
    current: z.string(t('currentPasswordRequired')).min(1, t('currentPasswordRequired')).min(8, t('passwordTooShort')),
    new: z.string(t('newPasswordRequired')).min(1, t('newPasswordRequired')).min(8, t('passwordTooShort'))
  })
}

const passwordSchema = computed(() => createPasswordSchema())

type PasswordSchema = z.output<ReturnType<typeof createPasswordSchema>>

const password = reactive<PasswordSchema>({
  current: '',
  new: ''
})

const validatePassword = (state: Partial<PasswordSchema>): FormError[] => {
  const errors: FormError[] = []
  if (state.current && state.new
    && state.current.length >= 8 && state.new.length >= 8
    && state.current === state.new) {
    errors.push({ name: 'new', message: t('passwordsMustBeDifferent') })
  }
  return errors
}

async function onSubmitPassword(payload: FormSubmitEvent<PasswordSchema>) {
  if (passwordSaving.value) return
  passwordSaving.value = true
  try {
    const response = await $userService.changePassword(payload.data.current, payload.data.new)
    if (response.data) {
      const next: User = {
        ...response.data,
        token: response.data.token || user.value?.token || ''
      }
      user.value = next
      if (next.token) getTokenCookie().value = { token: next.token }
    }
    password.current = ''
    password.new = ''
    toast.add({
      title: response.message || t('passwordChangedSuccess'),
      color: 'success',
      icon: 'i-lucide-check'
    })
  } catch (error) {
    toast.add({
      title: t('attention'),
      description: getApiErrorMessage(error, t('passwordChangeFailed')),
      color: 'error'
    })
  } finally {
    passwordSaving.value = false
  }
}
</script>

<template>
  <div class="space-y-4">
    <UPageCard
      :title="t('securityPasswordTitle')"
      :description="t('securityPasswordDescription')"
      variant="subtle"
    >
      <UForm
        :schema="passwordSchema"
        :state="password"
        :validate="validatePassword"
        :validate-on="['blur', 'input', 'change']"
        :validate-on-input-delay="0"
        :loading-auto="false"
        class="flex w-full max-w-sm flex-col gap-4"
        @submit="onSubmitPassword"
      >
        <UFormField
          name="current"
          :label="t('currentPassword')"
        >
          <UInput
            v-model="password.current"
            type="password"
            :placeholder="t('currentPasswordPlaceholder')"
            autocomplete="current-password"
            :disabled="passwordSaving"
            class="w-full"
          />
        </UFormField>

        <UFormField
          name="new"
          :label="t('newPassword')"
        >
          <UInput
            v-model="password.new"
            type="password"
            :placeholder="t('newPasswordPlaceholder')"
            autocomplete="new-password"
            :disabled="passwordSaving"
            class="w-full"
          />
        </UFormField>

        <UButton
          :label="t('updatePassword')"
          class="w-full sm:w-fit"
          type="submit"
          :loading="passwordSaving"
          :disabled="passwordSaving"
        />
      </UForm>
    </UPageCard>

    <UPageCard
      :title="t('googleAccount')"
      :description="t('googleAccountDescription')"
      variant="subtle"
    >
      <div class="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div class="min-w-0 space-y-1">
          <p class="break-words text-sm font-medium text-highlighted">
            {{ googleLinked ? (googleEmail || t('googleLinkedStatus')) : t('googleNotLinkedStatus') }}
          </p>
          <p class="text-xs text-muted">
            {{ googleLinked ? t('googleLinkedStatus') : t('googleNotLinkedDescription') }}
          </p>
        </div>
        <div class="flex w-full flex-col gap-2 sm:w-auto sm:flex-row">
          <UButton
            v-if="googleLinked"
            :label="t('unlinkGoogle')"
            color="error"
            variant="outline"
            :loading="googleLoading"
            class="w-full sm:w-auto"
            @click="showUnlinkGoogle = true"
          />
          <UButton
            v-else-if="googleEnabled"
            :label="t('linkGoogle')"
            icon="i-simple-icons-google"
            :loading="googleLoading"
            class="w-full sm:w-auto"
            @click="linkGoogle"
          />
          <p v-else class="text-xs text-muted">
            {{ t('googleNotConfigured') }}
          </p>
        </div>
      </div>
    </UPageCard>

    <UPageCard
      :title="t('securityAccountTitle')"
      :description="t('securityAccountDescription')"
      class="bg-gradient-to-tl from-error/10 from-5% to-default"
    >
      <template #footer>
        <UButton
          :label="t('deleteAccount')"
          color="error"
          class="w-full sm:w-fit"
        />
      </template>
    </UPageCard>

    <UModal
      v-model:open="showUnlinkGoogle"
      :title="t('unlinkGoogleTitle')"
      :description="t('unlinkGoogleConfirm')"
      class="max-w-md"
    >
      <template #body>
        <div class="flex w-full flex-col-reverse gap-2 sm:flex-row sm:justify-end">
          <UButton
            :label="t('cancel')"
            color="neutral"
            variant="subtle"
            :disabled="googleLoading"
            @click="showUnlinkGoogle = false"
          />
          <UButton
            :label="t('unlinkGoogle')"
            color="error"
            :loading="googleLoading"
            @click="unlinkGoogle"
          />
        </div>
      </template>
    </UModal>
  </div>
</template>
