<script setup lang="ts">
const { t } = useI18n()
const toast = useToast()
const { loadAccounts } = useFinancialAccounts()
const {
  token: inviteToken,
  invites: incomingInvites,
  loading: invitesLoading,
  pending: invitePending,
  feedback: inviteFeedback,
  error: inviteActionError,
  load: loadInvites,
  accept: acceptInvite,
  decline: declineInvite,
  acceptById,
  declineById
} = useAccountInvites()

async function acceptSharedInvite() {
  if (await acceptInvite()) {
    toast.add({ title: t('inviteAccepted'), color: 'success' })
    await loadAccounts(true).catch(() => {})
  }
}

async function declineSharedInvite() {
  if (await declineInvite()) {
    toast.add({ title: t('inviteDeclined'), color: 'neutral' })
  }
}

async function acceptIncomingInvite(id: string) {
  if (await acceptById(id)) {
    toast.add({ title: t('inviteAccepted'), color: 'success' })
    await loadAccounts(true).catch(() => {})
  }
}

async function declineIncomingInvite(id: string) {
  if (await declineById(id)) {
    toast.add({ title: t('inviteDeclined'), color: 'neutral' })
  }
}

onMounted(async () => {
  try {
    await loadAccounts()
  } catch {
    // Contas são recarregadas ao aceitar um convite; a lista de convites segue independente.
  }
  await loadInvites()
})
</script>

<template>
  <div class="flex flex-col gap-4">
    <UPageCard
      variant="naked"
      :title="t('incomingInvites')"
      :description="t('incomingInvitesPageDescription')"
      orientation="horizontal"
    />

    <UAlert
      v-if="inviteToken"
      color="primary"
      variant="subtle"
      icon="i-lucide-users"
      :title="t('sharedInviteReceived')"
      :description="t('sharedInviteReceivedDesc')"
    >
      <template #actions>
        <UButton
          :label="t('acceptInvite')"
          :loading="invitePending"
          @click="acceptSharedInvite"
        />
        <UButton
          :label="t('declineInvite')"
          color="neutral"
          variant="subtle"
          :disabled="invitePending"
          @click="declineSharedInvite"
        />
      </template>
    </UAlert>

    <UAlert
      v-if="inviteFeedback"
      color="success"
      variant="subtle"
      icon="i-lucide-check"
      :title="inviteFeedback"
    />

    <UAlert
      v-if="inviteActionError"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      :title="inviteActionError"
    />

    <UPageCard
      variant="subtle"
      :ui="{ container: 'p-0 sm:p-0 gap-y-0', wrapper: 'items-stretch', header: 'p-4 mb-0 border-b border-default' }"
    >
      <template #header>
        <p class="text-sm font-medium text-highlighted">
          {{ t('incomingInvites') }}
        </p>
      </template>

      <div
        v-if="invitesLoading"
        class="px-4 py-6 text-sm text-muted sm:px-6"
      >
        {{ t('loading') }}
      </div>
      <ul
        v-else-if="incomingInvites.length"
        class="divide-y divide-default"
      >
        <li
          v-for="invite in incomingInvites"
          :key="invite.id"
          class="flex flex-wrap items-center justify-between gap-3 px-4 py-3 sm:px-6"
        >
          <div class="min-w-0 text-sm">
            <p class="text-highlighted font-medium truncate">
              {{ invite.accountName }}
            </p>
            <p class="text-muted truncate">
              {{ t('inviteFrom', { owner: invite.ownerName || invite.ownerEmail || t('accountOwner') }) }}
            </p>
            <p v-if="invite.expiresAt" class="text-xs text-muted">
              {{ t('inviteExpiresAt', { date: invite.expiresAt.slice(0, 10) }) }}
            </p>
          </div>
          <div class="flex items-center gap-2">
            <UButton
              :label="t('acceptInvite')"
              size="xs"
              :loading="invitePending"
              @click="acceptIncomingInvite(invite.id)"
            />
            <UButton
              :label="t('declineInvite')"
              size="xs"
              color="neutral"
              variant="subtle"
              :disabled="invitePending"
              @click="declineIncomingInvite(invite.id)"
            />
          </div>
        </li>
      </ul>
      <div
        v-else
        class="px-4 py-6 text-sm text-muted sm:px-6"
      >
        {{ t('noIncomingInvites') }}
      </div>
    </UPageCard>
  </div>
</template>
