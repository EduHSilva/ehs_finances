<script setup lang="ts">
import { planFeatureMessageKey, useSubscription } from '~/composables/useSubscription'

const { t } = useI18n()
const { planLimit, close } = usePlanLimit()
const { isAdmin } = useSubscription()

const open = computed({
  get: () => Boolean(planLimit.value),
  set: (value: boolean) => {
    if (!value) close()
  }
})

const title = computed(() => t('planLimitTitle'))
const message = computed(() =>
  planLimit.value?.message || t(planFeatureMessageKey(planLimit.value?.feature))
)
const featureLabel = computed(() => t(planFeatureMessageKey(planLimit.value?.feature)))

function goToPlans() {
  close()
  navigateTo('/settings/plan')
}
</script>

<template>
  <UModal
    v-model:open="open"
    :title="title"
    :description="featureLabel"
  >
    <template #body>
      <div class="space-y-4">
        <UAlert
          color="warning"
          variant="subtle"
          icon="i-lucide-lock"
          :title="message"
        />

        <p class="text-sm text-muted">
          {{ isAdmin ? t('planLimitAdminNote') : t('planLimitUpgradeDescription') }}
        </p>

        <div class="flex justify-end gap-2">
          <UButton
            :label="t('close')"
            color="neutral"
            variant="subtle"
            @click="close"
          />
          <UButton
            v-if="!isAdmin"
            :label="t('planLimitSeePlans')"
            icon="i-lucide-sparkles"
            @click="goToPlans"
          />
        </div>
      </div>
    </template>
  </UModal>
</template>
