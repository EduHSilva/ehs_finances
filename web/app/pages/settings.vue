<script setup lang="ts">
import type { NavigationMenuItem } from '@nuxt/ui'
import DashLayout from '~/layouts/DashLayout.vue'

const { t } = useI18n()
const { activeAccount } = useFinancialAccounts()

const isOwner = computed(() => (activeAccount.value?.role ?? 'OWNER') === 'OWNER')

const links = computed<NavigationMenuItem[][]>(() => [[
  {
    label: t('preferences'),
    icon: 'i-lucide-user',
    to: '/settings',
    exact: true
  },
  {
    label: t('subscription'),
    icon: 'i-lucide-sparkles',
    to: '/settings/plan'
  },
  ...(isOwner.value
    ? [{
        label: t('members'),
        icon: 'i-lucide-users',
        to: '/settings/members'
      }]
    : []),
  {
    label: t('incomingInvites'),
    icon: 'i-lucide-mail',
    to: '/settings/invites'
  },
  {
    label: t('notifications'),
    icon: 'i-lucide-bell',
    to: '/settings/notifications'
  },
  {
    label: t('security'),
    icon: 'i-lucide-shield',
    to: '/settings/security'
  }
]])
</script>

<template>
  <DashLayout>
    <UDashboardPanel
      id="settings"
      :ui="{ body: 'lg:py-12' }"
    >
      <template #header>
        <UDashboardNavbar :title="t('settings')" class="app-navbar">
          <template #leading>
            <UDashboardSidebarCollapse />
          </template>
        </UDashboardNavbar>

        <UDashboardToolbar>
          <!-- NOTE: The `-mx-1` class is used to align with the `DashboardSidebarCollapse` button here. -->
          <UNavigationMenu
            :items="links"
            highlight
            class="-mx-1 flex-1 overflow-x-auto"
          />
        </UDashboardToolbar>
      </template>

      <template #body>
        <div class="flex flex-col gap-4 sm:gap-6 lg:gap-12 w-full lg:max-w-2xl mx-auto">
          <NuxtPage />
        </div>
      </template>
    </UDashboardPanel>
  </DashLayout>
</template>
