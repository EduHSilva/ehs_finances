package com.ehs.finances.feature.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ehs.finances.core.i18n.LocalStrings
import com.ehs.finances.core.i18n.Strings
import com.ehs.finances.core.ui.MessageEffect
import com.ehs.finances.core.ui.components.AppDropdown
import com.ehs.finances.core.ui.components.AppTextField
import com.ehs.finances.core.ui.components.ContentCard
import com.ehs.finances.core.ui.components.DropdownOption
import com.ehs.finances.core.ui.components.EmptyNote
import com.ehs.finances.core.ui.components.ErrorBanner
import com.ehs.finances.core.ui.components.FormDialog
import com.ehs.finances.core.ui.components.FormError
import com.ehs.finances.core.ui.components.LinkButton
import com.ehs.finances.core.ui.components.LoadingScreen
import com.ehs.finances.core.ui.components.MetricRow
import com.ehs.finances.core.ui.components.PredictabilityCard
import com.ehs.finances.core.ui.components.RefreshableColumn
import com.ehs.finances.core.ui.components.ScreenTitle
import com.ehs.finances.core.ui.components.SectionHeader
import com.ehs.finances.core.ui.components.SummaryMetricCard
import com.ehs.finances.core.ui.components.amountColor
import com.ehs.finances.core.ui.components.pendingKindLabel
import com.ehs.finances.core.ui.components.pendingStatusLabel
import com.ehs.finances.core.ui.components.signedMoney
import com.ehs.finances.core.ui.containerViewModel
import com.ehs.finances.core.ui.theme.FinancesTheme
import com.ehs.finances.data.model.PendingItem
import com.ehs.finances.di.LocalContainer
import com.ehs.finances.domain.ApiDates
import com.ehs.finances.domain.Money
import java.math.BigDecimal
import java.time.YearMonth

private data class Shortcut(
    val labelKey: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
fun OverviewScreen(
    onOpenReports: () -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenRecurrences: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenInvestments: () -> Unit,
    onOpenCards: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val vm: OverviewViewModel = containerViewModel {
        OverviewViewModel(it.financeState, it.financesRepository)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val container = LocalContainer.current
    val account by container.financeState.activeAccount.collectAsStateWithLifecycle()
    val strings = LocalStrings.current

    MessageEffect(message, onConsumed = vm::consumeMessage)

    var confirmTarget by remember { mutableStateOf<PendingItem?>(null) }

    RefreshableColumn(
        isRefreshing = state.refreshing,
        onRefresh = vm::refresh,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenTitle(
            title = strings["overview"],
            subtitle = strings["overviewSubtitle"],
        )

        AppDropdown(
            label = strings["projectionMonth"],
            options = OverviewViewModel.monthOptions().map { month ->
                DropdownOption(month.toString(), ApiDates.formatMonth(month, strings.locale))
            },
            selectedValue = state.month.toString(),
            onSelect = { value -> runCatching { YearMonth.parse(value) }.getOrNull()?.let(vm::setMonth) },
        )

        when {
            account == null -> ContentCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        Icons.Filled.TrendingUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(Modifier.weight(1f)) {
                        Text(strings["noAccounts"], style = MaterialTheme.typography.titleMedium)
                        Text(
                            strings["createAccountFirst"],
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                LinkButton(strings["manageAccounts"], onClick = onOpenProfile)
            }

            state.loading && state.projection == null -> LoadingScreen(strings["dashboardLoading"])

            state.error != null && state.projection == null -> ErrorBanner(
                message = state.error.orEmpty(),
                onRetry = vm::refresh,
                retryLabel = strings["retry"],
            )

            state.projection != null -> {
                val projection = state.projection!!
                val summary = state.summary
                val cash = summary?.cash
                val investments = summary?.investments

                ContentCard {
                    Text(
                        strings["netWorth"],
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        Money.format(summary?.netWorth?.current ?: projection.currentBalance, strings.locale),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        strings["netWorthHelp"],
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    // Patrimônio atual já desconta as faturas abertas; detalhamos a composição.
                    val openInvoices = summary?.cards?.openInvoicesTotal ?: 0.0
                    if (openInvoices > 0.0) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            listOf(
                                "${strings["cash"]} ${Money.format(cash?.currentBalance ?: 0.0, strings.locale)}",
                                "${strings["investments"]} ${Money.format(investments?.total ?: 0.0, strings.locale)}",
                                "− ${strings["openInvoices"]} ${Money.format(openInvoices, strings.locale)}",
                            ).joinToString("  "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = FinancesTheme.colors.border)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            strings.format(
                                "projectedUntil",
                                "date" to ApiDates.format(state.month.atEndOfMonth(), strings.locale),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            Money.format(summary?.netWorth?.projected ?: projection.closingBalance, strings.locale),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                ShortcutsCard(
                    shortcuts = listOf(
                        Shortcut("transactions", Icons.Filled.SwapHoriz, onOpenTransactions),
                        Shortcut("reports", Icons.Filled.Assessment, onOpenReports),
                        Shortcut("categories", Icons.Filled.Category, onOpenCategories),
                        Shortcut("recurrences", Icons.Filled.Repeat, onOpenRecurrences),
                        Shortcut("goals", Icons.Filled.Flag, onOpenGoals),
                        Shortcut("investments", Icons.Filled.TrendingUp, onOpenInvestments),
                        Shortcut("cards", Icons.Filled.CreditCard, onOpenCards),
                        Shortcut("profile", Icons.Filled.ManageAccounts, onOpenProfile),
                    ),
                )

                val monthNet = cash?.monthNet ?: 0.0
                SummaryMetricCard(
                    title = strings["cash"],
                    primary = Money.format(cash?.currentBalance ?: projection.currentBalance, strings.locale),
                    rows = listOf(
                        MetricRow(
                            label = strings["monthResult"],
                            value = signedMoney(monthNet, strings.locale),
                            caption = "${strings["monthIncome"]} ${Money.format(cash?.monthIncome ?: 0.0, strings.locale)} · " +
                                "${strings["monthExpense"]} ${Money.format(cash?.monthExpenses ?: 0.0, strings.locale)} · " +
                                strings["monthResultHelp"],
                            color = amountColor(monthNet),
                        ),
                        MetricRow(
                            label = strings["projectedClosingBalance"],
                            value = Money.format(cash?.projectedClosingBalance ?: projection.closingBalance, strings.locale),
                            caption = strings["projectionHelp"],
                        ),
                    ),
                )

                val investmentMonthNet = investments?.monthNet ?: 0.0
                SummaryMetricCard(
                    title = strings["investments"],
                    primary = Money.format(investments?.total ?: 0.0, strings.locale),
                    rows = listOf(
                        MetricRow(
                            label = strings["monthNet"],
                            value = signedMoney(investmentMonthNet, strings.locale),
                            caption = "${strings["contributions"]} ${Money.format(investments?.monthContributions ?: 0.0, strings.locale)} · " +
                                "${strings["withdrawals"]} ${Money.format(investments?.monthWithdrawals ?: 0.0, strings.locale)}",
                            color = amountColor(investmentMonthNet),
                        ),
                        MetricRow(
                            label = strings["projectedClosingBalance"],
                            value = Money.format(investments?.projectedClosingBalance ?: 0.0, strings.locale),
                            caption = strings["investmentProjectionHelp"],
                        ),
                    ),
                )

                PredictabilityCard(
                    projection = projection,
                    reserveMonths = summary?.livingCost?.reserve?.months,
                )

                ContentCard {
                    SectionHeader(
                        title = strings["openInvoices"],
                        subtitle = strings["openInvoicesHelp"],
                        action = if (state.hasCardPendings) {
                            { LinkButton(strings["manageCards"], onClick = onOpenCards) }
                        } else {
                            null
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    val cardsTotal = summary?.cards
                    if (cardsTotal == null || cardsTotal.cards.isEmpty()) {
                        EmptyNote(strings["noOpenInvoices"])
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                strings["cardOpenInvoices"],
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                Money.format(cardsTotal.openInvoicesTotal, strings.locale),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (cardsTotal.openInvoicesTotal > 0.0) {
                                    FinancesTheme.colors.danger
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                        cardsTotal.cards.forEach { card ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.Filled.CreditCard,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    card.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    Money.format(card.total, strings.locale),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            strings["openInvoicesDeducted"],
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                ContentCard {
                    SectionHeader(
                        title = strings["pendingItems"],
                        subtitle = strings["pendingItemsHelp"],
                        action = if (state.hasCardPendings) {
                            { LinkButton(strings["manageCards"], onClick = onOpenCards) }
                        } else {
                            null
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    val pendingItems = state.pending?.items.orEmpty()
                    if (pendingItems.isEmpty()) {
                        EmptyNote(strings["noPendingItems"])
                    } else {
                        pendingItems.forEachIndexed { index, item ->
                            if (index > 0) Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        listOfNotNull(
                                            ApiDates.format(ApiDates.parse(item.date), strings.locale),
                                            pendingKindLabel(item.kind, strings),
                                            item.cardName,
                                            item.invoiceMonth,
                                            pendingStatusLabel(item, strings),
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = (if (item.income) "+" else "-") + Money.format(item.amount, strings.locale),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (item.income) FinancesTheme.colors.success else FinancesTheme.colors.danger,
                                )
                                when {
                                    !item.canConfirm -> IconButton(onClick = onOpenCards) {
                                        Icon(
                                            Icons.Filled.CreditCard,
                                            contentDescription = strings["pendingOpenInvoice"],
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    state.confirmingId == item.id ->
                                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                    else -> IconButton(onClick = { confirmTarget = item }) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = strings["confirm"],
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    confirmTarget?.let { item ->
        ConfirmPendingDialog(
            item = item,
            strings = strings,
            onDismiss = { confirmTarget = null },
            onConfirm = { value ->
                vm.confirmPending(item, value)
                confirmTarget = null
            },
        )
    }
}

/** Grade de atalhos 4×2 da home; todos os tiles têm a mesma largura. */
@Composable
private fun ShortcutsCard(shortcuts: List<Shortcut>) {
    val strings = LocalStrings.current
    ContentCard {
        SectionHeader(strings["shortcuts"])
        Spacer(Modifier.height(10.dp))
        shortcuts.chunked(4).forEachIndexed { rowIndex, row ->
            if (rowIndex > 0) Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { shortcut ->
                    ShortcutTile(shortcut, strings, Modifier.weight(1f))
                }
                repeat(4 - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ShortcutTile(shortcut: Shortcut, strings: Strings, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(FinancesTheme.colors.primarySoft, RoundedCornerShape(14.dp))
            .clickable(onClick = shortcut.onClick)
            .padding(vertical = 12.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            shortcut.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Text(
            strings[shortcut.labelKey],
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.sp),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ConfirmPendingDialog(
    item: PendingItem,
    strings: Strings,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    val recurrence = !item.kind.equals("TRANSACTION", ignoreCase = true)
    var value by remember {
        mutableStateOf(BigDecimal.valueOf(item.amount).stripTrailingZeros().toPlainString())
    }
    var error by remember { mutableStateOf<String?>(null) }

    FormDialog(
        title = strings[if (recurrence) "confirmRecurrenceTitle" else "confirmTransactionTitle"],
        onDismiss = onDismiss,
        confirmLabel = strings["confirm"],
        onConfirm = {
            val amount = Money.parse(value)
            if (amount == null || amount <= 0.0) {
                error = "confirmValueInvalid"
            } else {
                onConfirm(amount)
            }
        },
    ) {
        Text(
            "${item.title} · ${ApiDates.format(ApiDates.parse(item.date), strings.locale)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AppTextField(
            value = value,
            onValueChange = {
                value = it
                error = null
            },
            label = strings["valueLabel"],
            keyboardType = KeyboardType.Decimal,
        )
        Text(
            strings[if (recurrence) "confirmRecurrenceHelp" else "confirmValueHelp"],
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FormError(error?.let { strings[it] })
    }
}
