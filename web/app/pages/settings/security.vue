<script setup lang="ts">
import * as z from 'zod'
import type { FormError } from '@nuxt/ui'
import { useUser } from '~/plugins/userService'
import { getApiErrorMessage } from '~/utils/apiError'

const toast = useToast()
const { t } = useI18n()
const user = useUser()
const { $userService } = useNuxtApp()
const { googleEnabled, requestGoogleIdToken } = useGoogleIdentity()
const googleLoading = ref(false)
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
      toast.add({
        title: t('attention'),
        description: getApiErrorMessage(error) || t('googleLinkFailed'),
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
      description: getApiErrorMessage(error) || t('googleUnlinkFailed'),
      color: 'error'
    })
  } finally {
    googleLoading.value = false
  }
}

const passwordSchema = z.object({
  current: z.string().min(8, 'Must be at least 8 characters'),
  new: z.string().min(8, 'Must be at least 8 characters')
})

type PasswordSchema = z.output<typeof passwordSchema>

const password = reactive<Partial<PasswordSchema>>({
  current: undefined,
  new: undefined
})

const validate = (state: Partial<PasswordSchema>): FormError[] => {
  const errors: FormError[] = []
  if (state.current && state.new && state.current === state.new) {
    errors.push({ name: 'new', message: 'Passwords must be different' })
  }
  return errors
}
</script>

<template>
  <div class="space-y-4">
    <UPageCard
      title="Password"
      description="Confirm your current password before setting a new one."
      variant="subtle"
    >
      <UForm
        :schema="passwordSchema"
        :state="password"
        :validate="validate"
        class="flex flex-col gap-4 max-w-xs"
      >
        <UFormField name="current">
          <UInput
            v-model="password.current"
            type="password"
            placeholder="Current password"
            class="w-full"
          />
        </UFormField>

        <UFormField name="new">
          <UInput
            v-model="password.new"
            type="password"
            placeholder="New password"
            class="w-full"
          />
        </UFormField>

        <UButton
          label="Update"
          class="w-fit"
          type="submit"
        />
      </UForm>
    </UPageCard>

    <UPageCard
      :title="t('googleAccount')"
      :description="t('googleAccountDescription')"
      variant="subtle"
    >
      <div class="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div class="space-y-1">
          <p class="text-sm font-medium text-highlighted">
            {{ googleLinked ? (googleEmail || t('googleLinkedStatus')) : t('googleNotLinkedStatus') }}
          </p>
          <p class="text-xs text-muted">
            {{ googleLinked ? t('googleLinkedStatus') : t('googleNotLinkedDescription') }}
          </p>
        </div>
        <div class="flex gap-2">
          <UButton
            v-if="googleLinked"
            :label="t('unlinkGoogle')"
            color="error"
            variant="outline"
            :loading="googleLoading"
            @click="showUnlinkGoogle = true"
          />
          <UButton
            v-else-if="googleEnabled"
            :label="t('linkGoogle')"
            icon="i-simple-icons-google"
            :loading="googleLoading"
            @click="linkGoogle"
          />
          <p v-else class="text-xs text-muted">
            {{ t('googleNotConfigured') }}
          </p>
        </div>
      </div>
    </UPageCard>

    <UPageCard
      title="Account"
      description="No longer want to use our service? You can delete your account here. This action is not reversible. All information related to this account will be deleted permanently."
      class="bg-gradient-to-tl from-error/10 from-5% to-default"
    >
      <template #footer>
        <UButton
          label="Delete account"
          color="error"
        />
      </template>
    </UPageCard>

    <UModal
      v-model:open="showUnlinkGoogle"
      :title="t('unlinkGoogleTitle')"
      :description="t('unlinkGoogleConfirm')"
    >
      <template #body>
        <div class="flex justify-end gap-2">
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
