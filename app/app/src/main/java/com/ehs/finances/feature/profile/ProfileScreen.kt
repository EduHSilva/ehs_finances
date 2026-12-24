package com.ehs.finances.feature.profile

import android.util.Patterns
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ehs.finances.BuildConfig
import com.ehs.finances.core.i18n.AppLanguage
import com.ehs.finances.core.i18n.LocalStrings
import com.ehs.finances.core.settings.AppTheme
import com.ehs.finances.core.settings.LocalAppSettings
import com.ehs.finances.core.site.SiteUrl
import com.ehs.finances.core.ui.MessageEffect
import com.ehs.finances.core.ui.components.AppDropdown
import com.ehs.finances.core.ui.components.AppTextField
import com.ehs.finances.core.ui.components.ConfirmDialog
import com.ehs.finances.core.ui.components.ContentCard
import com.ehs.finances.core.ui.components.DropdownOption
import com.ehs.finances.core.ui.components.EmptyNote
import com.ehs.finances.core.ui.components.FormDialog
import com.ehs.finances.core.ui.components.FormError
import com.ehs.finances.core.ui.components.InitialAvatar
import com.ehs.finances.core.ui.components.LinkButton
import com.ehs.finances.core.ui.components.PrimaryButton
import com.ehs.finances.core.ui.components.BackAction
import com.ehs.finances.core.ui.components.ScreenTitle
import com.ehs.finances.core.ui.components.SectionHeader
import com.ehs.finances.core.ui.components.SwitchRow
import com.ehs.finances.core.ui.components.Tag
import com.ehs.finances.core.ui.containerViewModel
import com.ehs.finances.core.ui.resolve
import com.ehs.finances.core.ui.theme.FinancesTheme
import com.ehs.finances.data.model.AccountMember
import com.ehs.finances.data.model.FinancialAccount
import com.ehs.finances.data.model.IncomingAccountInvite
import com.ehs.finances.data.model.SubscriptionSummary
import com.ehs.finances.domain.ApiDates
import com.ehs.finances.domain.Cpf
import com.ehs.finances.domain.Money
import com.ehs.finances.feature.auth.GoogleSignIn

@Composable
fun ProfileScreen(onBack: () -> Unit) {
    val container = com.ehs.finances.di.LocalContainer.current
    val vm: ProfileViewModel = containerViewModel {
        ProfileViewModel(it.authRepository, it.financeState, it.financesRepository, it.paymentsRepository)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val accounts by container.financeState.visibleAccounts.collectAsStateWithLifecycle()
    val activeAccount by container.financeState.activeAccount.collectAsStateWithLifecycle()
    val activeAccountId by container.financeState.activeAccountId.collectAsStateWithLifecycle()
    val preferences by container.financeState.preferences.collectAsStateWithLifecycle()
    val settings = LocalAppSettings.current
    val theme by settings.theme.collectAsStateWithLifecycle()
    val language by settings.language.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val context = LocalContext.current

    val isOwner = activeAccount?.isOwner == true

    MessageEffect(message, onConsumed = vm::consumeMessage)
    LaunchedEffect(Unit) { vm.load() }
    LaunchedEffect(activeAccountId, isOwner) { vm.loadMembers() }

    var showAccountForm by remember { mutableStateOf(false) }
    var showInviteForm by remember { mutableStateOf(false) }
    var revokeTarget by remember { mutableStateOf<AccountMember?>(null) }
    var showLogout by remember { mutableStateOf(false) }
    var showUnlinkGoogle by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(
            title = strings["profile"],
            subtitle = strings["profileSubtitle"],
            action = { BackAction(onBack) },
        )

        ContentCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                InitialAvatar(name = state.username.ifBlank { state.email }, size = 54.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        state.username.ifBlank { state.email },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        state.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    state.cpf?.takeIf { it.isNotBlank() }?.let { cpf ->
                        Text(
                            text = "${strings["profileCpf"]}: ${Cpf.format(cpf)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            AppTextField(
                value = state.username,
                onValueChange = vm::setUsername,
                label = strings["profileNameLabel"],
                placeholder = strings["usernamePlaceholder"],
            )
            state.error?.let { error ->
                Spacer(Modifier.height(8.dp))
                FormError(error.resolve(strings))
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                text = if (state.saving) strings["profileSaving"] else strings["profileSave"],
                onClick = vm::saveUsername,
                loading = state.saving,
                enabled = state.username.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        PlanStatusCard(
            state = state,
            onRetry = vm::loadSubscription,
            onOpenSite = { SiteUrl.open(context) },
        )

        ContentCard {
            SectionHeader(
                title = strings["googleAccount"],
                subtitle = strings["googleAccountDesc"],
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (state.googleLinked) {
                    state.googleEmail?.takeIf { it.isNotBlank() } ?: strings["googleLinkedStatus"]
                } else {
                    strings["googleNotLinkedStatus"]
                },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = strings[if (state.googleLinked) "googleLinkedStatus" else "googleNotLinkedDescription"],
                style = MaterialTheme.typography.labelSmall,
                color = if (state.googleLinked) FinancesTheme.colors.success
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            if (state.googleLinked) {
                OutlinedButton(
                    onClick = { showUnlinkGoogle = true },
                    enabled = !state.googleBusy,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        if (state.googleBusy) strings["loading"] else strings["unlinkGoogle"],
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            } else if (GoogleSignIn.isConfigured) {
                OutlinedButton(
                    onClick = { vm.linkGoogle(context) },
                    enabled = !state.googleBusy,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(if (state.googleBusy) strings["loading"] else strings["linkGoogle"])
                }
            }
        }

        ContentCard {
            SectionHeader(
                title = strings["accounts"],
                subtitle = strings["activeAccountLabel"],
                action = {
                    OutlinedButton(
                        onClick = { showAccountForm = true },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(strings["newAccount"])
                    }
                },
            )
            Spacer(Modifier.height(10.dp))
            state.accountsError?.let { error ->
                Text(
                    error,
                    style = MaterialTheme.typography.bodySmall,
                    color = FinancesTheme.colors.danger,
                )
                Spacer(Modifier.height(8.dp))
            }
            if (accounts.isEmpty()) {
                EmptyNote(strings["noAccounts"])
                Spacer(Modifier.height(8.dp))
                Text(
                    strings["createAccountFirst"],
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                accounts.forEachIndexed { index, account ->
                    if (index > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    AccountRow(
                        account = account,
                        selected = account.id == activeAccountId,
                        onSelect = { vm.setActiveAccount(account.id) },
                    )
                }
            }
        }

        if (activeAccount != null && isOwner) {
            ContentCard {
                SectionHeader(
                    title = strings["members"],
                    subtitle = strings["membersDescription"],
                    action = {
                        OutlinedButton(
                            onClick = { showInviteForm = true },
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(strings["invitePeople"])
                        }
                    },
                )
                Spacer(Modifier.height(10.dp))
                state.membersError?.takeIf { it.isNotBlank() }?.let { error ->
                    Text(
                        error,
                        style = MaterialTheme.typography.bodySmall,
                        color = FinancesTheme.colors.danger,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                val members = state.members?.members.orEmpty()
                when {
                    state.membersLoading && members.isEmpty() -> Text(
                        strings["loading"],
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    members.isEmpty() -> EmptyNote(strings["noMembers"])
                    else -> members.forEachIndexed { index, member ->
                        if (index > 0) HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        MemberRow(
                            member = member,
                            readonly = state.memberActionRunning,
                            onResend = { vm.resendInvite(member) },
                            onRevoke = { revokeTarget = member },
                        )
                    }
                }
            }
        }

        if (state.incomingInvites.isNotEmpty()) {
            ContentCard {
                SectionHeader(
                    title = strings["incomingInvites"],
                    subtitle = strings["incomingInvitesDesc"],
                )
                Spacer(Modifier.height(10.dp))
                state.incomingInvites.forEachIndexed { index, invite ->
                    if (index > 0) HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    IncomingInviteRow(
                        invite = invite,
                        busy = state.memberActionRunning,
                        onAccept = { vm.acceptInvite(invite) },
                        onDecline = { vm.declineInvite(invite) },
                    )
                }
            }
        }

        ContentCard {
            SectionHeader(
                title = strings["preferences"],
                subtitle = strings["showBusinessAccountDescription"],
            )
            Spacer(Modifier.height(10.dp))
            SwitchRow(
                title = strings["showBusinessAccount"],
                subtitle = null,
                checked = preferences.showBusinessAccount,
                onCheckedChange = vm::setShowBusinessAccount,
            )
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SectionHeader(strings["appearance"])
            Spacer(Modifier.height(10.dp))
            SwitchRow(
                title = strings["themeLabel"],
                subtitle = strings[if (theme == AppTheme.DARK) "themeDark" else "themeLight"],
                checked = theme == AppTheme.DARK,
                onCheckedChange = { settings.toggleTheme() },
            )
            Spacer(Modifier.height(8.dp))
            SwitchRow(
                title = strings["languageLabel"],
                subtitle = if (language == AppLanguage.EN) "English" else "Português (BR)",
                checked = language == AppLanguage.EN,
                onCheckedChange = { settings.toggleLanguage() },
            )
        }

        OutlinedButton(
            onClick = { showLogout = true },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(strings["logoutAction"], color = MaterialTheme.colorScheme.error)
        }

        Text(
            text = "${strings["versionLabel"]} ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
    }

    if (showAccountForm) {
        AccountFormDialog(
            saving = state.creatingAccount,
            onDismiss = { showAccountForm = false },
            onSave = { name, type, balance ->
                vm.createAccount(name, type, balance)
                showAccountForm = false
            },
        )
    }

    if (showInviteForm) {
        InviteMemberDialog(
            loading = state.memberActionRunning,
            onDismiss = { showInviteForm = false },
            onSave = { email ->
                vm.inviteMember(email)
                showInviteForm = false
            },
        )
    }

    revokeTarget?.let { member ->
        ConfirmDialog(
            title = strings[if (member.isActive) "removeMemberTitle" else "cancelInviteTitle"],
            text = strings[if (member.isActive) "removeMemberDesc" else "cancelInviteDesc"],
            confirmLabel = strings[if (member.isActive) "removeMember" else "cancelInvite"],
            dismissLabel = strings["cancel"],
            onConfirm = {
                vm.revokeMember(member)
                revokeTarget = null
            },
            onDismiss = { revokeTarget = null },
        )
    }

    if (showUnlinkGoogle) {
        ConfirmDialog(
            title = strings["unlinkGoogleTitle"],
            text = strings["unlinkGoogleConfirm"],
            confirmLabel = strings["unlinkGoogle"],
            dismissLabel = strings["cancel"],
            onConfirm = vm::unlinkGoogle,
            onDismiss = { showUnlinkGoogle = false },
        )
    }

    if (showLogout) {
        ConfirmDialog(
            title = strings["logoutAction"],
            text = strings["logoutConfirm"],
            confirmLabel = strings["logoutAction"],
            dismissLabel = strings["cancel"],
            onConfirm = vm::logout,
            onDismiss = { showLogout = false },
        )
    }
}

@Composable
private fun PlanStatusCard(
    state: ProfileUiState,
    onRetry: () -> Unit,
    onOpenSite: () -> Unit,
) {
    val strings = LocalStrings.current
    val me = state.subscription
    val subscription = me?.subscription

    ContentCard {
        SectionHeader(
            title = strings["subscriptionTitle"],
            subtitle = strings["subscriptionWebsiteNotice"],
        )
        Spacer(Modifier.height(12.dp))

        val admin = me?.admin == true
        when {
            state.subscriptionLoading && !state.subscriptionLoaded && me == null -> Text(
                strings["loading"],
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.subscriptionError && me == null -> {
                Text(
                    strings["subscriptionLoadFailed"],
                    style = MaterialTheme.typography.bodySmall,
                    color = FinancesTheme.colors.danger,
                )
                Spacer(Modifier.height(4.dp))
                LinkButton(text = strings["retry"], onClick = onRetry)
            }
            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = when {
                            admin -> strings["subscriptionAdminPlan"]
                            subscription != null -> subscription.planName.takeIf { it.isNotBlank() }
                                ?: strings["subscriptionPaidPlan"]
                            else -> strings["subscriptionFreePlan"]
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Tag(
                        text = when {
                            admin -> strings["subscriptionAdminBadge"]
                            subscription != null -> subscriptionStatusLabel(strings, subscription.status)
                            else -> strings["subscriptionFreeBadge"]
                        },
                        color = if (me?.isPaid == true) FinancesTheme.colors.success
                        else FinancesTheme.colors.neutralInk,
                        background = if (me?.isPaid == true) FinancesTheme.colors.successSoft
                        else FinancesTheme.colors.neutralInkSoft,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when {
                        admin -> strings["subscriptionAdminDescription"]
                        subscription != null -> subscriptionDetails(strings, subscription)
                        else -> strings["subscriptionFreeDescription"]
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (subscription != null && !admin) {
                    Spacer(Modifier.height(4.dp))
                    if (subscription.cycle?.isNotBlank() == true) {
                        Text(
                            strings.format(
                                "subscriptionCycleLine",
                                "cycle" to cycleLabel(strings, subscription.cycle),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    subscription.trialEnd?.let { trialEnd ->
                        Text(
                            strings.format(
                                "subscriptionTrialEnd",
                                "date" to formatPlanDate(strings, trialEnd),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    subscription.graceUntil?.let { grace ->
                        Text(
                            strings.format(
                                "subscriptionGraceUntil",
                                "date" to formatPlanDate(strings, grace),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = FinancesTheme.colors.warning,
                        )
                    }
                    if (subscription.cancelAtPeriodEnd) {
                        Text(
                            strings.format(
                                "subscriptionCancelScheduled",
                                "date" to formatPlanDate(strings, subscription.currentPeriodEnd),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = FinancesTheme.colors.warning,
                        )
                    }
                }

                if (me != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        strings["subscriptionBenefitsTitle"],
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    PlanFeatureRow(
                        label = strings["subscriptionAccountPf"],
                        value = planLimitText(strings, me.limit("accountsPf", 1)),
                    )
                    PlanFeatureRow(
                        label = strings["subscriptionAccountPj"],
                        value = planLimitText(strings, me.limit("accountsPj", 1)),
                    )
                    PlanFeatureRow(
                        label = strings["subscriptionCardsPerAccount"],
                        value = planLimitText(strings, me.limit("cardsPerAccount", 1)),
                    )
                    PlanFeatureRow(
                        label = strings["subscriptionFeatureMembers"],
                        value = includedText(strings, me.isFeatureIncluded("memberInvites")),
                        included = me.isFeatureIncluded("memberInvites"),
                    )
                    PlanFeatureRow(
                        label = strings["subscriptionFeatureTransfers"],
                        value = includedText(strings, me.isFeatureIncluded("transfers")),
                        included = me.isFeatureIncluded("transfers"),
                    )
                    PlanFeatureRow(
                        label = strings["subscriptionFeatureImport"],
                        value = includedText(strings, me.isFeatureIncluded("statementImport")),
                        included = me.isFeatureIncluded("statementImport"),
                    )
                }
            }
        }

        if (state.subscriptionLoading && me != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                strings["loading"],
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!admin) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onOpenSite,
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(strings["subscriptionOpenSite"])
            }
        }
    }
}

@Composable
private fun PlanFeatureRow(
    label: String,
    value: String,
    included: Boolean? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = when (included) {
                true -> FinancesTheme.colors.success
                false -> MaterialTheme.colorScheme.onSurfaceVariant
                null -> MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

private fun subscriptionStatusLabel(
    strings: com.ehs.finances.core.i18n.Strings,
    status: String,
): String =
    when (status.uppercase()) {
        "PENDING" -> strings["subscriptionStatusPending"]
        "TRIALING" -> strings["subscriptionStatusTrialing"]
        "ACTIVE" -> strings["subscriptionStatusActive"]
        "GRACE" -> strings["subscriptionStatusGrace"]
        "CANCELED" -> strings["subscriptionStatusCanceled"]
        else -> status
    }

private fun cycleLabel(strings: com.ehs.finances.core.i18n.Strings, cycle: String?): String =
    when (cycle?.uppercase()) {
        "MONTHLY" -> strings["subscriptionCycleMonthly"]
        "QUARTERLY" -> strings["subscriptionCycleQuarterly"]
        "YEARLY" -> strings["subscriptionCycleYearly"]
        else -> cycle.orEmpty()
    }

private fun formatPlanDate(strings: com.ehs.finances.core.i18n.Strings, value: String?): String =
    ApiDates.format(ApiDates.parse(value), strings.locale)

private fun subscriptionDetails(
    strings: com.ehs.finances.core.i18n.Strings,
    subscription: SubscriptionSummary,
): String {
    val periodStart = subscription.currentPeriodStart?.let { formatPlanDate(strings, it) }
    val periodEnd = subscription.currentPeriodEnd?.let { formatPlanDate(strings, it) }
    return when {
        periodStart != null && periodEnd != null ->
            strings.format("subscriptionPeriodRange", "start" to periodStart, "end" to periodEnd)
        periodEnd != null -> strings.format("subscriptionPeriodEnd", "date" to periodEnd)
        else -> subscriptionStatusLabel(strings, subscription.status)
    }
}

private fun planLimitText(strings: com.ehs.finances.core.i18n.Strings, limit: Int?): String =
    if (limit == null) strings["subscriptionUnlimited"]
    else strings.format("subscriptionUpTo", "count" to limit)

private fun includedText(strings: com.ehs.finances.core.i18n.Strings, included: Boolean): String =
    strings[if (included) "subscriptionIncluded" else "subscriptionNotIncluded"]


@Composable
private fun AccountRow(
    account: FinancialAccount,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val strings = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) FinancesTheme.colors.primarySoft else MaterialTheme.colorScheme.surface,
                RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                account.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${account.type} · ${Money.format(account.balance, strings.locale)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MemberRow(
    member: AccountMember,
    readonly: Boolean,
    onResend: () -> Unit,
    onRevoke: () -> Unit,
) {
    val strings = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        InitialAvatar(name = member.name ?: member.email, size = 36.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                member.name?.takeIf { it.isNotBlank() } ?: member.email,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!member.name.isNullOrBlank()) {
                Text(
                    member.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                strings[if (member.isActive) "memberStatusActive" else "memberStatusPending"],
                style = MaterialTheme.typography.labelSmall,
                color = if (member.isActive) FinancesTheme.colors.success
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!readonly) {
            if (!member.isActive) {
                TextButton(onClick = onResend) { Text(strings["resendInvite"]) }
            }
            TextButton(onClick = onRevoke) {
                Text(strings[if (member.isActive) "removeMember" else "cancelInvite"])
            }
        }
    }
}

@Composable
private fun IncomingInviteRow(
    invite: IncomingAccountInvite,
    busy: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val strings = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                invite.accountName,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                strings.format(
                    "inviteFrom",
                    "owner" to (invite.ownerName ?: invite.ownerEmail ?: strings["accountOwner"]),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(onClick = onAccept, enabled = !busy) { Text(strings["acceptInvite"]) }
        TextButton(onClick = onDecline, enabled = !busy) { Text(strings["declineInvite"]) }
    }
}

@Composable
private fun InviteMemberDialog(
    loading: Boolean,
    onDismiss: () -> Unit,
    onSave: (email: String) -> Unit,
) {
    val strings = LocalStrings.current
    var email by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    FormDialog(
        title = strings["inviteMemberTitle"],
        onDismiss = onDismiss,
        confirmLabel = strings["sendInvite"],
        loading = loading,
        onConfirm = {
            val trimmed = email.trim()
            error = if (!Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) "emailInvalid" else null
            if (error == null) onSave(trimmed)
        },
    ) {
        AppTextField(
            value = email,
            onValueChange = { email = it; error = null },
            label = strings["emailLabel"],
            placeholder = strings["emailPlaceholder"],
            keyboardType = KeyboardType.Email,
        )
        FormError(error?.let { strings[it] })
    }
}

@Composable
private fun AccountFormDialog(
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, type: String, openingBalance: Double) -> Unit,
) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("PF") }
    var openingBalance by remember { mutableStateOf("0") }
    var error by remember { mutableStateOf<String?>(null) }

    FormDialog(
        title = strings["newAccount"],
        onDismiss = onDismiss,
        confirmLabel = strings["save"],
        loading = saving,
        onConfirm = {
            val balance = Money.parse(openingBalance)
            error = when {
                name.trim().length < 2 -> "titleRequired"
                balance == null -> "valueInvalid"
                else -> null
            }
            if (error == null) onSave(name, type, balance ?: 0.0)
        },
    ) {
        AppTextField(
            value = name,
            onValueChange = { name = it },
            label = strings["accountName"],
        )
        AppDropdown(
            label = strings["accountType"],
            options = listOf(
                DropdownOption("PF", "PF"),
                DropdownOption("PJ", "PJ"),
            ),
            selectedValue = type,
            onSelect = { type = it },
        )
        AppTextField(
            value = openingBalance,
            onValueChange = { openingBalance = it },
            label = strings["openingBalance"],
            keyboardType = KeyboardType.Decimal,
        )
        FormError(error?.let { strings[it] })
    }
}
