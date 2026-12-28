<script setup lang="ts">
import { useUser } from '~/plugins/userService'

const user = useUser()
const { t, locale, setLocale } = useI18n()

const links = computed(() => user.value
  ? [{
      label: t('landingDashboard'),
      to: '/overview',
      size: 'xl' as const,
      trailingIcon: 'i-lucide-arrow-right'
    }]
  : [{
      label: t('login'),
      to: '/auth/login',
      size: 'xl' as const,
      color: 'neutral' as const,
      variant: 'outline' as const
    }, {
      label: t('createAccount'),
      to: '/auth/register',
      size: 'xl' as const,
      trailingIcon: 'i-lucide-arrow-right'
    }])

const features = computed(() => [{
  icon: 'i-lucide-wallet-cards',
  title: t('landingFeatureAccountsTitle'),
  description: t('landingFeatureAccountsDescription')
}, {
  icon: 'i-lucide-receipt',
  title: t('landingFeatureTransactionsTitle'),
  description: t('landingFeatureTransactionsDescription')
}, {
  icon: 'i-lucide-target',
  title: t('landingFeatureGoalsTitle'),
  description: t('landingFeatureGoalsDescription')
}, {
  icon: 'i-lucide-line-chart',
  title: t('landingFeatureProjectionTitle'),
  description: t('landingFeatureProjectionDescription')
}])
</script>

<template>
  <div class="min-h-screen bg-default">
    <header class="sticky top-0 z-10 border-b border-default bg-default/80 backdrop-blur">
      <div class="mx-auto flex w-full max-w-7xl items-center justify-between gap-4 px-6 py-4">
        <NuxtLink to="/" aria-label="Finanças">
          <BrandLogo />
        </NuxtLink>

        <div class="flex items-center gap-2 sm:gap-4">
          <a
            href="#planos"
            class="hidden text-sm font-medium text-muted hover:text-highlighted sm:inline"
          >
            {{ $t('landingNavPlans') }}
          </a>
          <div class="flex items-center gap-2">
            <button
              type="button"
              class="rounded-md border border-default px-2 py-1 text-[11px] font-semibold tracking-wide text-muted transition-colors hover:text-highlighted"
              :aria-label="locale === 'pt' ? 'Switch to English' : 'Mudar para português'"
              @click="setLocale(locale === 'pt' ? 'en' : 'pt')"
            >
              {{ locale === 'pt' ? 'EN' : 'PT' }}
            </button>
            <span
              v-if="!user"
              class="hidden sm:inline-flex"
            >
              <UButton to="/auth/login" variant="ghost" color="neutral" :label="$t('login')" />
            </span>
            <UButton
              :to="user ? '/overview' : '/auth/register'"
              :label="user ? $t('landingDashboard') : $t('createAccount')"
              :trailing-icon="user ? undefined : 'i-lucide-arrow-right'"
            />
          </div>
        </div>
      </div>
    </header>

    <UPageHero
      :headline="$t('landingHeadline')"
      :title="$t('landingTitle')"
      :description="$t('landingDescription')"
      :links="links"
    />

    <UPageSection
      :title="$t('landingFeaturesTitle')"
      :description="$t('landingFeaturesDescription')"
      :features="features"
    />

    <section
      id="planos"
      class="py-16 sm:py-24"
    >
      <div class="mx-auto w-full max-w-7xl px-6">
        <div class="mx-auto max-w-2xl text-center">
          <p class="text-xs font-semibold uppercase tracking-[0.14em] text-primary">
            {{ $t('landingNavPlans') }}
          </p>
          <h2 class="mt-3 text-3xl font-semibold tracking-[-0.02em] text-highlighted sm:text-4xl">
            {{ $t('landingPlansTitle') }}
          </h2>
          <p class="mt-4 text-base leading-relaxed text-muted">
            {{ $t('landingPlansDescription') }}
          </p>
        </div>

        <div class="mx-auto mt-10 grid max-w-5xl gap-6 lg:grid-cols-2">
          <div class="flex flex-col rounded-2xl border border-default bg-elevated/40 p-6 sm:p-8">
            <div class="flex flex-wrap items-center justify-between gap-3">
              <h3 class="text-xl font-semibold text-highlighted">
                {{ $t('landingPlanFreeName') }}
              </h3>
              <UBadge color="neutral" variant="subtle">
                {{ $t('landingPlanFreeBadge') }}
              </UBadge>
            </div>
            <p class="mt-4 flex items-baseline gap-1">
              <span class="text-4xl font-semibold tracking-tight text-highlighted">{{ $t('landingPlanFreePrice') }}</span>
              <span class="text-sm text-muted">{{ $t('landingPlanFreePricePeriod') }}</span>
            </p>
            <p class="mt-2 text-sm leading-relaxed text-muted">
              {{ $t('landingPlanFreeDescription') }}
            </p>
            <ul class="mt-6 space-y-3 text-sm">
              <li class="flex items-start gap-2.5">
                <UIcon name="i-lucide-check" class="mt-0.5 size-4 shrink-0 text-success" />
                <span>{{ $t('landingPlanFreeAccounts') }}</span>
              </li>
              <li class="flex items-start gap-2.5">
                <UIcon name="i-lucide-check" class="mt-0.5 size-4 shrink-0 text-success" />
                <span>{{ $t('landingPlanFreeCards') }}</span>
              </li>
              <li class="flex items-start gap-2.5">
                <UIcon name="i-lucide-x" class="mt-0.5 size-4 shrink-0 text-muted" />
                <span class="text-muted">{{ $t('landingPlanFreeLimits') }}</span>
              </li>
            </ul>
            <UButton
              class="mt-8 w-fit"
              :to="user ? '/overview' : '/auth/register'"
              color="neutral"
              variant="outline"
              :label="user ? $t('landingDashboard') : $t('landingPlanFreeCta')"
            />
          </div>

          <div class="flex flex-col rounded-2xl border border-primary/40 bg-primary/5 p-6 sm:p-8">
            <div class="flex flex-wrap items-center justify-between gap-3">
              <h3 class="text-xl font-semibold text-highlighted">
                {{ $t('landingPlanPaidName') }}
              </h3>
              <UBadge color="primary" variant="subtle">
                {{ $t('landingPlanPaidBadge') }}
              </UBadge>
            </div>
            <p class="mt-4 flex items-baseline gap-1">
              <span class="text-4xl font-semibold tracking-tight text-highlighted">{{ $t('landingPlanPaidPrice') }}</span>
              <span class="text-sm text-muted">{{ $t('landingPlanPaidPricePeriod') }}</span>
            </p>
            <p class="mt-2 text-sm leading-relaxed text-muted">
              {{ $t('landingPlanPaidDescription') }}
            </p>

            <div class="mt-5">
              <p class="text-xs font-semibold uppercase tracking-[0.12em] text-muted">
                {{ $t('landingPlanCyclesTitle') }}
              </p>
              <div class="mt-2 grid gap-2 sm:grid-cols-3">
                <div class="rounded-xl border border-default/70 bg-default/60 p-3">
                  <p class="text-xs font-semibold text-highlighted">
                    {{ $t('landingPlanCycleMonthlyLabel') }}
                  </p>
                  <p class="mt-1 text-xs text-muted">
                    {{ $t('landingPlanCycleMonthlyValue') }}
                  </p>
                </div>
                <div class="rounded-xl border border-default/70 bg-default/60 p-3">
                  <p class="text-xs font-semibold text-highlighted">
                    {{ $t('landingPlanCycleQuarterlyLabel') }}
                  </p>
                  <p class="mt-1 text-xs text-muted">
                    {{ $t('landingPlanCycleQuarterlyValue') }}
                  </p>
                </div>
                <div class="rounded-xl border border-default/70 bg-default/60 p-3">
                  <p class="text-xs font-semibold text-highlighted">
                    {{ $t('landingPlanCycleYearlyLabel') }}
                  </p>
                  <p class="mt-1 text-xs text-muted">
                    {{ $t('landingPlanCycleYearlyValue') }}
                  </p>
                </div>
              </div>
            </div>

            <ul class="mt-6 space-y-3 text-sm">
              <li class="flex items-start gap-2.5">
                <UIcon name="i-lucide-check" class="mt-0.5 size-4 shrink-0 text-success" />
                <span>{{ $t('landingPlanPaidAccounts') }}</span>
              </li>
              <li class="flex items-start gap-2.5">
                <UIcon name="i-lucide-check" class="mt-0.5 size-4 shrink-0 text-success" />
                <span>{{ $t('landingPlanPaidCards') }}</span>
              </li>
              <li class="flex items-start gap-2.5">
                <UIcon name="i-lucide-check" class="mt-0.5 size-4 shrink-0 text-success" />
                <span>{{ $t('landingPlanPaidMembers') }}</span>
              </li>
              <li class="flex items-start gap-2.5">
                <UIcon name="i-lucide-check" class="mt-0.5 size-4 shrink-0 text-success" />
                <span>{{ $t('landingPlanPaidTransfers') }}</span>
              </li>
              <li class="flex items-start gap-2.5">
                <UIcon name="i-lucide-check" class="mt-0.5 size-4 shrink-0 text-success" />
                <span>{{ $t('landingPlanPaidImport') }}</span>
              </li>
            </ul>

            <UButton
              class="mt-8 w-fit"
              :to="user ? '/settings/plan' : '/auth/register'"
              trailing-icon="i-lucide-arrow-right"
              :label="$t('landingPlanPaidCta')"
            />
          </div>
        </div>

        <div class="mx-auto mt-6 max-w-3xl space-y-2 text-center text-sm leading-relaxed text-muted">
          <p>{{ $t('landingPlansCombos') }}</p>
          <p>{{ $t('landingPlansNote') }}</p>
        </div>
      </div>
    </section>

    <UPageCTA
      :title="$t('landingCtaTitle')"
      :description="$t('landingCtaDescription')"
      :links="links"
      variant="subtle"
    />

    <footer class="border-t border-default">
      <div class="mx-auto flex w-full max-w-7xl flex-col items-center justify-between gap-2 px-6 py-6 text-sm text-muted sm:flex-row">
        <BrandLogo />
        <div class="flex items-center gap-3">
          <a href="/app/privacidade/" class="hover:underline">{{ $t('privacyPolicy') }}</a>
          <span>{{ new Date().getFullYear() }} · {{ $t('landingFooter') }}</span>
        </div>
      </div>
    </footer>
  </div>
</template>
