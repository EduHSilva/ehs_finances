/** A página de membros só pode ser acessada pelo proprietário da conta ativa. */
export default defineNuxtRouteMiddleware(async () => {
  const { loadAccounts, activeAccount } = useFinancialAccounts()
  try {
    await loadAccounts()
  } catch {
    return
  }
  if (activeAccount.value && (activeAccount.value.role ?? 'OWNER') !== 'OWNER') {
    return navigateTo('/settings/invites')
  }
})
