package com.ehs.finances.feature.reports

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ehs.finances.core.i18n.LocalStrings
import com.ehs.finances.core.i18n.Strings
import com.ehs.finances.core.ui.components.BackAction
import com.ehs.finances.core.ui.components.CategoryBarRow
import com.ehs.finances.core.ui.components.ContentCard
import com.ehs.finances.core.ui.components.EmptyNote
import com.ehs.finances.core.ui.components.ErrorBanner
import com.ehs.finances.core.ui.components.ExpenseCompositionBar
import com.ehs.finances.core.ui.components.IncomeExpenseChart
import com.ehs.finances.core.ui.components.LoadingScreen
import com.ehs.finances.core.ui.components.MetricRow
import com.ehs.finances.core.ui.components.PredictabilityCard
import com.ehs.finances.core.ui.components.ProjectionChart
import com.ehs.finances.core.ui.components.ProjectionItemsCard
import com.ehs.finances.core.ui.components.RefreshableColumn
import com.ehs.finances.core.ui.components.ScreenTitle
import com.ehs.finances.core.ui.components.SectionHeader
import com.ehs.finances.core.ui.components.SegmentedToggle
import com.ehs.finances.core.ui.components.SummaryMetricCard
import com.ehs.finances.core.ui.components.amountColor
import com.ehs.finances.core.ui.components.confidenceKey
import com.ehs.finances.core.ui.components.monthLabel
import com.ehs.finances.core.ui.components.reserveMonthsValue
import com.ehs.finances.core.ui.components.signedMoney
import com.ehs.finances.core.ui.containerViewModel
import com.ehs.finances.core.ui.theme.FinancesTheme
import com.ehs.finances.data.model.DashboardReport
import com.ehs.finances.data.model.ReportTotals
import com.ehs.finances.di.LocalContainer
import com.ehs.finances.domain.ApiDates
import com.ehs.finances.domain.Money
import java.util.Locale

@Composable
fun ReportsScreen(onBack: () -> Unit) {
    val vm: ReportsViewModel = containerViewModel {
        ReportsViewModel(it.financeState, it.financesRepository)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val container = LocalContainer.current
    val account by container.financeState.activeAccount.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val locale = strings.locale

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
            title = strings["reports"],
            subtitle = strings["reportsSubtitle"],
            action = { BackAction(onBack) },
        )

        SegmentedToggle(
            options = ReportsViewModel.PERIOD_OPTIONS.map { strings.format("monthsShort", "count" to it) },
            selectedIndex = ReportsViewModel.PERIOD_OPTIONS.indexOf(state.months).coerceAtLeast(0),
            onSelect = { index -> ReportsViewModel.PERIOD_OPTIONS.getOrNull(index)?.let(vm::setMonths) },
        )

        when {
            account == null -> ContentCard {
                Text(strings["noAccounts"], style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    strings["createAccountFirst"],
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            state.loading && state.report == null -> LoadingScreen(strings["dashboardLoading"])

            state.error != null && state.report == null -> ErrorBanner(
                message = state.error.orEmpty(),
                onRetry = vm::refresh,
                retryLabel = strings["retry"],
            )

            state.report != null -> {
                val report = state.report!!
                PeriodLabel(report, strings)
                ReportsCards(state, strings, locale)
            }
        }
    }
}

@Composable
private fun PeriodLabel(report: DashboardReport, strings: Strings) {
    val from = report.fromMonth?.let { monthLabel(it, strings) }
    val to = report.toMonth?.let { monthLabel(it, strings) }
    Text(
        listOfNotNull(
            strings["reportPeriod"],
            if (from != null && to != null) "$from – $to" else null,
        ).joinToString(" · "),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ReportsCards(state: ReportsUiState, strings: Strings, locale: Locale) {
    val report = state.report ?: return
    val totals = report.totals
    val summary = state.summary
    val livingCost = summary?.livingCost
    val projection = state.projection

    // Custo médio de vida
    ContentCard {
        SectionHeader(
            title = strings["livingCost"],
            subtitle = livingCost?.monthlyAverage?.let {
                strings.format("livingCostHelp", "months" to (livingCost.months))
            },
        )
        Spacer(Modifier.height(8.dp))
        val average = livingCost?.monthlyAverage
        if (average == null) {
            Text(
                strings["livingCostInsufficient"],
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    Money.format(average, locale),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    strings["perMonth"],
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
            Text(
                strings["livingCostShortHelp"],
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = FinancesTheme.colors.border)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    strings["reserveMonths"],
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    reserveMonthsValue(livingCost?.reserve?.months, strings),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    // Resultado do período
    SummaryMetricCard(
        title = strings["periodResult"],
        subtitle = strings["periodResultHelp"],
        primary = signedMoney(totals.net, locale),
        primaryColor = amountColor(totals.net),
        rows = listOf(
            MetricRow(
                label = strings["savingsRate"],
                value = percentLabel(totals.savingsRate, totals.income, locale),
            ),
            MetricRow(
                label = strings["monthIncome"],
                value = Money.format(totals.income, locale),
            ),
            MetricRow(
                label = strings["monthExpense"],
                value = Money.format(totals.expenses, locale),
            ),
        ),
    )

    // Despesas essenciais
    SummaryMetricCard(
        title = strings["essentialExpenses"],
        subtitle = strings["essentialExpensesHelp"],
        primary = Money.format(totals.essential, locale),
        rows = listOf(
            MetricRow(
                label = strings["recreation"],
                value = Money.format(totals.recreation, locale),
            ),
            MetricRow(
                label = strings["essentialShare"],
                value = percentLabel(
                    shareOf(totals.essential, totals.expenses),
                    totals.expenses,
                    locale,
                ),
            ),
        ),
    )

    // Investimentos no período
    ContentCard {
        Text(
            strings["periodInvestments"],
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            strings["periodInvestmentsHelp"],
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            signedMoney(totals.investments, locale),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = amountColor(totals.investments),
        )
        Text(
            strings["periodInvestmentsNote"],
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = FinancesTheme.colors.border)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                strings["investmentShare"],
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                percentLabel(shareOf(totals.investments, totals.income), totals.income, locale),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    // Entradas × saídas
    ContentCard {
        SectionHeader(
            title = strings["incomeVsExpenses"],
            subtitle = strings["incomeVsExpensesHelp"],
        )
        Spacer(Modifier.height(12.dp))
        IncomeExpenseChart(report.monthly)
    }

    // Composição das despesas
    ContentCard {
        SectionHeader(
            title = strings["expenseComposition"],
            subtitle = strings["expenseCompositionHelp"],
        )
        Spacer(Modifier.height(12.dp))
        ExpenseCompositionBar(
            essential = totals.essential,
            recreation = totals.recreation,
            other = otherExpenses(totals),
        )
        if (totals.investments != 0.0) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = FinancesTheme.colors.border)
            Spacer(Modifier.height(10.dp))
            Text(
                strings.format(
                    "expenseCompositionInvestmentNote",
                    "value" to signedMoney(totals.investments, locale),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    // Principais categorias do período
    ContentCard {
        SectionHeader(
            title = strings["topCategories"],
            subtitle = strings["periodCategoriesHelp"],
        )
        Spacer(Modifier.height(8.dp))
        if (report.categories.isEmpty()) {
            EmptyNote(strings["noPeriodCategories"])
        } else {
            report.categories.forEachIndexed { index, category ->
                if (index > 0) Spacer(Modifier.height(10.dp))
                CategoryBarRow(
                    title = category.title,
                    colorHex = category.color,
                    amount = category.amount,
                    share = category.share,
                    badge = classificationLabel(category.classification, strings),
                )
            }
        }
    }

    // Projeção de caixa
    ContentCard {
        SectionHeader(
            title = strings["projectedCashflow"],
            subtitle = projection?.let {
                listOfNotNull(
                    it.calculatedAt?.let { date ->
                        strings.format(
                            "projectionCalculatedAt",
                            "date" to ApiDates.format(ApiDates.parse(date), strings.locale),
                        )
                    },
                    "${strings["projectionConfidence"]}: ${strings[confidenceKey(it.confidence)]}",
                ).joinToString(" · ")
            },
        )
        Spacer(Modifier.height(12.dp))
        if (projection == null) {
            EmptyNote(strings["noProjectionData"])
        } else {
            ProjectionChart(projection.series)
            if (projection.assumptions.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = FinancesTheme.colors.border)
                Spacer(Modifier.height(10.dp))
                Text(
                    strings["projectionAssumptions"],
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                projection.assumptions.forEach { assumption ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("•", color = MaterialTheme.colorScheme.primary)
                        Text(
                            assumption,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (projection != null) {
        PredictabilityCard(
            projection = projection,
            reserveMonths = livingCost?.reserve?.months,
        )
        ProjectionItemsCard(
            items = projection.items,
            recurrences = emptyList(),
        )
    }
}

private fun shareOf(value: Double, base: Double): Double =
    if (base > 0.0) value / base * 100.0 else 0.0

private fun percentLabel(value: Double, base: Double, locale: Locale): String {
    if (base <= 0.0) return "—"
    val rounded = kotlin.math.round(value).toInt()
    return if (kotlin.math.abs(value - rounded) < 0.05) {
        String.format(locale, "%d%%", rounded)
    } else {
        String.format(locale, "%.1f%%", value)
    }
}

private fun otherExpenses(totals: ReportTotals): Double =
    (totals.expenses - totals.essential - totals.recreation).coerceAtLeast(0.0)

/** "ESSENTIAL" → "Essencial"; classificação desconhecida não vira etiqueta. */
private fun classificationLabel(classification: String?, strings: Strings): String? {
    if (classification.isNullOrBlank()) return null
    val key = "classification${classification.lowercase().replaceFirstChar { it.uppercase() }}"
    val label = strings[key]
    return if (label == key) null else label
}
