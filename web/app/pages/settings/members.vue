<script setup lang="ts">
import type { AccountMember, AccountMembers } from '~/types'
import MembersList from '~/components/settings/MembersList.vue'

definePageMeta({
  middleware: 'members-owner'
})

const { $financesService } = useNuxtApp()
const { t } = useI18n()
const toast = useToast()
const { activeAccount, accounts, loadAccounts, setActiveAccount, loading: accountsLoading } = useFinancialAccounts()

const summary = ref<AccountMembers | null>(null)
const members = ref<AccountMember[]>([])
const loadingMembers = ref(false)
const membersError = ref('')
const search = ref('')
const lastInviteLink = ref('')

const inviteOpen = ref(false)
const inviteEmail = ref('')
const inviting = ref(false)
const inviteFormError = ref('')

const revokeOpen = ref(false)
const revokeTarget = ref<AccountMember | null>(null)
const revoking = ref(false)

const isOwner = computed(() => !!activeAccount.value && (activeAccount.value.role ?? 'OWNER') === 'OWNER')
const selectedAccountId = computed(() => activeAccount.value?.id ?? '')
const ownerAccounts = computed(() => accounts.value.filter(account => (account.role ?? 'OWNER') === 'OWNER'))
const ownerAccountOptions = computed(() => ownerAccounts.value.map(account => ({
  label: `${account.type} - ${account.name}`,
  value: account.id
})))
const ownerLabel = computed(() => summary.value?.ownerName || summary.value?.ownerEmail || t('accountOwner'))

const filteredMembers = computed(() => {
  const term = search.value.trim().toLowerCase()
  if (!term) return members.value
  return members.value.filter(member =>
    (member.name || '').toLowerCase().includes(term) || member.email.toLowerCase().includes(term)
  )
})

function errorText(cause: unknown, fallback: string) {
  const err = cause as { data?: { message?: string }, statusMessage?: string }
  return err.data?.message || err.statusMessage || fallback
}

function inviteLink(token: string) {
  if (!import.meta.client) return ''
  const base = useRuntimeConfig().app.baseURL || '/'
  return `${window.location.origin}${base}?invite=${token}`
}

async function loadMembers() {
  if (!isOwner.value || !selectedAccountId.value) {
    summary.value = null
    members.value = []
    return
  }
  loadingMembers.value = true
  membersError.value = ''
  try {
    const response = await $financesService.getAccountMembers(selectedAccountId.value)
    summary.value = response.data
    members.value = response.data.members ?? []
  } catch (cause) {
    membersError.value = errorText(cause, t('membersLoadError'))
  } finally {
    loadingMembers.value = false
  }
}

function changeAccount(value: string) {
  lastInviteLink.value = ''
  setActiveAccount(value)
}

function openInvite() {
  inviteEmail.value = ''
  inviteFormError.value = ''
  inviteOpen.value = true
}

async function submitInvite() {
  if (!selectedAccountId.value || inviting.value) return
  const email = inviteEmail.value.trim()
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    inviteFormError.value = t('invalidEmail')
    return
  }
  inviting.value = true
  inviteFormError.value = ''
  try {
    const response = await $financesService.inviteAccountMember(selectedAccountId.value, email)
    if (response.data?.token) lastInviteLink.value = inviteLink(response.data.token)
    inviteOpen.value = false
    toast.add({ title: t('inviteSent'), color: 'success' })
    await loadMembers()
  } catch (cause) {
    inviteFormError.value = errorText(cause, t('inviteSendError'))
  } finally {
    inviting.value = false
  }
}

async function copyText(link: string) {
  try {
    await navigator.clipboard.writeText(link)
    toast.add({ title: t('inviteLinkCopied'), color: 'success' })
  } catch {
    lastInviteLink.value = link
  }
}

async function copyInvite(member: AccountMember) {
  if (!member.token) return
  await copyText(inviteLink(member.token))
}

async function resendInvite(member: AccountMember) {
  if (!selectedAccountId.value) return
  try {
    const response = await $financesService.resendAccountInvite(selectedAccountId.value, member.id)
    if (response.data?.token) lastInviteLink.value = inviteLink(response.data.token)
    toast.add({ title: t('inviteResent'), color: 'success' })
    await loadMembers()
  } catch (cause) {
    toast.add({ title: errorText(cause, t('inviteSendError')), color: 'error' })
  }
}

function askRevoke(member: AccountMember) {
  revokeTarget.value = member
  revokeOpen.value = true
}

async function confirmRevoke() {
  if (!selectedAccountId.value || !revokeTarget.value || revoking.value) return
  revoking.value = true
  try {
    await $financesService.revokeAccountMember(selectedAccountId.value, revokeTarget.value.id)
    toast.add({ title: t('memberRemoved'), color: 'success' })
    revokeOpen.value = false
    await loadMembers()
  } catch (cause) {
    toast.add({ title: errorText(cause, t('memberRemoveError')), color: 'error' })
  } finally {
    revoking.value = false
  }
}

watch(selectedAccountId, () => {
  if (!isOwner.value) {
    navigateTo('/settings/invites')
    return
  }
  loadMembers()
})

watch(isOwner, (owner) => {
  if (!owner) {
    summary.value = null
    members.value = []
    navigateTo('/settings/invites')
  }
})

onMounted(async () => {
  try {
    await loadAccounts()
  } catch {
    // O erro de conta aparece como lista vazia/erro de membros.
  }
  if (!isOwner.value) {
    await navigateTo('/settings/invites')
    return
  }
  await loadMembers()
})
</script>

<template>
  <div v-if="isOwner" class="flex flex-col gap-4">
    <UPageCard
      v-if="ownerAccountOptions.length > 1"
      variant="subtle"
      :title="t('sharedAccount')"
      :description="t('sharedAccountSelectHelp')"
      orientation="horizontal"
    >
      <USelect
        :model-value="selectedAccountId"
        :items="ownerAccountOptions"
        :loading="accountsLoading"
        class="w-full lg:w-64 lg:ms-auto"
        @update:model-value="changeAccount"
      />
    </UPageCard>

    <UPageCard
      variant="naked"
      :title="summary?.accountName || t('members')"
      :description="t('membersDescription')"
      orientation="horizontal"
    >
      <UButton
        :label="t('invitePeople')"
        icon="i-lucide-user-plus"
        color="neutral"
        class="w-fit lg:ms-auto"
        @click="openInvite"
      />
    </UPageCard>

    <UAlert
      v-if="lastInviteLink"
      color="primary"
      variant="subtle"
      icon="i-lucide-link"
      :title="t('inviteLinkReady')"
      :description="lastInviteLink"
    >
      <template #actions>
        <UButton
          :label="t('copyInviteLink')"
          icon="i-lucide-copy"
          color="neutral"
          variant="subtle"
          @click="copyText(lastInviteLink)"
        />
      </template>
    </UAlert>

    <UAlert
      v-if="membersError"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      :title="membersError"
    />

    <UPageCard
      variant="subtle"
      :ui="{ container: 'p-0 sm:p-0 gap-y-0', wrapper: 'items-stretch', header: 'p-4 mb-0 border-b border-default' }"
    >
      <template #header>
        <div class="flex w-full flex-col gap-2 sm:flex-row sm:items-center">
          <UInput
            v-model="search"
            icon="i-lucide-search"
            :placeholder="t('searchMembers')"
            class="w-full"
          />
          <p class="text-sm whitespace-nowrap text-muted">
            {{ t('accountOwnerLabel') }}: {{ ownerLabel }}
          </p>
        </div>
      </template>

      <div
        v-if="loadingMembers"
        class="px-4 py-6 text-sm text-muted sm:px-6"
      >
        {{ t('loading') }}
      </div>
      <MembersList
        v-else
        :members="filteredMembers"
        @copy="copyInvite"
        @resend="resendInvite"
        @revoke="askRevoke"
      />
    </UPageCard>

    <UModal
      v-model:open="inviteOpen"
      :title="t('inviteMemberTitle')"
      :description="t('inviteMemberDesc')"
    >
      <template #body>
        <form
          class="space-y-4"
          @submit.prevent="submitInvite"
        >
          <UFormField
            :label="t('email')"
            name="email"
          >
            <UInput
              v-model="inviteEmail"
              type="email"
              class="w-full"
              :placeholder="t('emailPlaceholder')"
              autofocus
            />
          </UFormField>

          <p
            v-if="inviteFormError"
            class="text-sm text-error"
          >
            {{ inviteFormError }}
          </p>

          <div class="flex justify-end gap-2">
            <UButton
              :label="t('cancel')"
              color="neutral"
              variant="subtle"
              @click="inviteOpen = false"
            />
            <UButton
              :label="t('sendInvite')"
              type="submit"
              :loading="inviting"
            />
          </div>
        </form>
      </template>
    </UModal>

    <UModal
      v-model:open="revokeOpen"
      :title="revokeTarget?.status === 'PENDING' ? t('cancelInvite') : t('removeMember')"
      :description="revokeTarget?.status === 'PENDING' ? t('cancelInviteDesc') : t('removeMemberDesc')"
    >
      <template #body>
        <div class="flex justify-end gap-2">
          <UButton
            :label="t('cancel')"
            color="neutral"
            variant="subtle"
            @click="revokeOpen = false"
          />
          <UButton
            :label="revokeTarget?.status === 'PENDING' ? t('cancelInvite') : t('removeMember')"
            color="error"
            :loading="revoking"
            @click="confirmRevoke"
          />
        </div>
      </template>
    </UModal>
  </div>
</template>
