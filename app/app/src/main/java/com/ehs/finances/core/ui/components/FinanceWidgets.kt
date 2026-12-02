package com.ehs.finances.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ehs.finances.core.i18n.LocalStrings
import com.ehs.finances.core.i18n.Strings
import com.ehs.finances.core.ui.theme.FinancesTheme
import com.ehs.finances.data.model.CashflowProjection
import com.ehs.finances.data.model.PendingItem
import com.ehs.finances.data.model.ProjectionItem
import com.ehs.finances.data.model.ProjectionPoint
import com.ehs.finances.data.model.Recurrence
import com.ehs.finances.data.model.ReportMonth
import com.ehs.finances.domain.ApiDates
import com.ehs.finances.domain.Money
import java.util.Locale
import kotlin.math.roundToInt

/** Linha rótulo → valor com legenda opcional, usada nos cartões de métrica. */
data class MetricRow(
    val label: String,
    val value: String,
    val caption: String? = null,
    val color: Color? = null,
)

@Composable
fun SummaryMetricCard(
    title: String,
    primary: String,
    rows: List<MetricRow>,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    primaryColor: Color? = null,
) {
    ContentCard(modifier = modifier) {
        Text(
            title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            primary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = primaryColor ?: MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = FinancesTheme.colors.border)
        rows.forEach { row ->
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    row.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    row.value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = row.color ?: MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                )
            }
            if (row.caption != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    row.caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Linha de categoria com barra de proporção; `badge` mostra a classificação. */
@Composable
fun CategoryBarRow(
    title: String?,
    colorHex: String?,
    amount: Double,
    share: Double,
    modifier: Modifier = Modifier,
    badge: String? = null,
) {
    val strings = LocalStrings.current
    val color = categoryColor(colorHex)
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(color, CircleShape))
            Spacer(Modifier.width(8.dp))
            Text(
                title ?: strings["uncategorized"],
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (badge != null) {
                Tag(badge, modifier = Modifier.padding(horizontal = 4.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                Money.format(amount, strings.locale),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "${share.roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(FinancesTheme.colors.border, RoundedCornerShape(2.dp)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth((share.coerceIn(0.0, 100.0) / 100.0).toFloat())
                    .fillMaxHeight()
                    .background(color, RoundedCornerShape(2.dp)),
            )
        }
    }
}

@Composable
fun ProjectionChart(series: List<ProjectionPoint>, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    if (series.isEmpty()) {
        EmptyNote(strings["noProjectionData"])
        return
    }

    val min = minOf(0.0, series.minOfOrNull { it.balance } ?: 0.0)
    val max = maxOf(1.0, series.maxOfOrNull { it.balance } ?: 1.0)
    val range = (max - min).coerceAtLeast(0.0001)
    val positive = MaterialTheme.colorScheme.primary
    val negative = FinancesTheme.colors.danger

    Column(modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
        ) {
            val bar = size.width / series.size
            series.forEachIndexed { index, point ->
                val height = ((point.balance - min) / range * size.height)
                    .toFloat()
                    .coerceAtLeast(3f)
                drawRoundRect(
                    color = if (point.balance >= 0) positive else negative,
                    topLeft = Offset(index * bar + 1f, size.height - height),
                    size = Size((bar - 2f).coerceAtLeast(1f), height),
                    cornerRadius = CornerRadius(3f, 3f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                Money.format(min, strings.locale),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                Money.format(max, strings.locale),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                ApiDates.format(ApiDates.parse(series.first().date), strings.locale),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                ApiDates.format(ApiDates.parse(series.last().date), strings.locale),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (min < 0) {
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { ((0 - min) / range).toFloat() },
                modifier = Modifier.fillMaxWidth(),
                color = negative,
                trackColor = positive,
            )
        }
    }
}

/** Cartão de previsibilidade: menor saldo projetado, meses de reserva e confiança. */
@Composable
fun PredictabilityCard(
    projection: CashflowProjection,
    reserveMonths: Double?,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val lowest = projection.series.minByOrNull { it.balance }

    ContentCard(modifier) {
        SectionHeader(
            title = strings["predictability"],
            subtitle = strings["predictabilityHelp"],
        )
        Spacer(Modifier.height(8.dp))
        if (lowest == null) {
            Text(
                strings["noProjectionData"],
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                Money.format(lowest.balance, strings.locale),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (lowest.balance < 0) FinancesTheme.colors.danger else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                strings.format(
                    "lowestBalanceOn",
                    "date" to ApiDates.format(ApiDates.parse(lowest.date), strings.locale),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            if (lowest.balance < 0) {
                ErrorBanner(
                    message = strings.format(
                        "negativeBalanceAlert",
                        "date" to ApiDates.format(ApiDates.parse(lowest.date), strings.locale),
                    ),
                )
            } else {
                Text(
                    strings["positiveBalanceNote"],
                    style = MaterialTheme.typography.labelSmall,
                    color = FinancesTheme.colors.success,
                )
            }
        }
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
                reserveMonthsValue(reserveMonths, strings),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                strings["projectionConfidence"],
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Tag(strings[confidenceKey(projection.confidence)])
        }
    }
}

/** Barras agrupadas de entradas × saídas por mês (competência). */
@Composable
fun IncomeExpenseChart(months: List<ReportMonth>, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    if (months.isEmpty()) {
        EmptyNote(strings["noProjectionData"])
        return
    }

    val max = maxOf(1.0, months.maxOfOrNull { maxOf(it.income, it.expenses) } ?: 1.0)
    val incomeColor = FinancesTheme.colors.success
    val expenseColor = FinancesTheme.colors.danger

    Column(modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
        ) {
            val slot = size.width / months.size
            val barWidth = (slot * 0.28f).coerceAtLeast(3f)
            months.forEachIndexed { index, month ->
                val center = index * slot + slot / 2
                val incomeHeight = (month.income / max * size.height).toFloat().coerceAtLeast(2f)
                val expenseHeight = (month.expenses / max * size.height).toFloat().coerceAtLeast(2f)
                drawRoundRect(
                    color = incomeColor,
                    topLeft = Offset(center - barWidth - 2f, size.height - incomeHeight),
                    size = Size(barWidth, incomeHeight),
                    cornerRadius = CornerRadius(3f, 3f),
                )
                drawRoundRect(
                    color = expenseColor,
                    topLeft = Offset(center + 2f, size.height - expenseHeight),
                    size = Size(barWidth, expenseHeight),
                    cornerRadius = CornerRadius(3f, 3f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                monthLabel(months.first().month, strings),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                monthLabel(months.last().month, strings),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ChartLegend(strings["monthIncome"], incomeColor)
            ChartLegend(strings["monthExpense"], expenseColor)
        }
    }
}

@Composable
private fun ChartLegend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Barra empilhada essencial / lazer / outras para a composição das despesas. */
@Composable
fun ExpenseCompositionBar(
    essential: Double,
    recreation: Double,
    other: Double,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val total = essential + recreation + other
    val essentialColor = MaterialTheme.colorScheme.primary
    val recreationColor = FinancesTheme.colors.warning
    val otherColor = FinancesTheme.colors.neutralInk

    Column(modifier.fillMaxWidth()) {
        if (total <= 0.0) {
            EmptyNote(strings["noPeriodCategories"])
            return@Column
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(5.dp)),
        ) {
            Row(Modifier.fillMaxHeight()) {
                Box(Modifier.weight((essential / total).toFloat().coerceAtLeast(0.0001f)).fillMaxHeight().background(essentialColor))
                Box(Modifier.weight((recreation / total).toFloat().coerceAtLeast(0.0001f)).fillMaxHeight().background(recreationColor))
                Box(Modifier.weight((other / total).toFloat().coerceAtLeast(0.0001f)).fillMaxHeight().background(otherColor))
            }
        }
        Spacer(Modifier.height(10.dp))
        CompositionRow(strings["classificationEssential"], essential, total, essentialColor)
        Spacer(Modifier.height(6.dp))
        CompositionRow(strings["classificationRecreation"], recreation, total, recreationColor)
        Spacer(Modifier.height(6.dp))
        CompositionRow(strings["otherExpenses"], other, total, otherColor)
    }
}

@Composable
private fun CompositionRow(label: String, value: Double, total: Double, color: Color) {
    val strings = LocalStrings.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        Text(
            Money.format(value, strings.locale),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            "${(value / total * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun ProjectionItemsCard(
    items: List<ProjectionItem>,
    recurrences: List<Recurrence>,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    ContentCard(modifier) {
        SectionHeader(strings["projectionItems"])
        Spacer(Modifier.height(8.dp))
        if (items.isEmpty()) {
            EmptyNote(strings["noProjectionItems"])
        } else {
            val labels = installmentLabels(items, recurrences, strings)
            items.forEachIndexed { index, item ->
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
                                projectionKindLabel(item.kind, strings),
                                labels[index],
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
                }
            }
        }
    }
}

fun signedMoney(value: Double, locale: Locale): String {
    val sign = when {
        value > 0 -> "+"
        value < 0 -> "-"
        else -> ""
    }
    return sign + Money.format(kotlin.math.abs(value), locale)
}

@Composable
fun amountColor(value: Double): Color = when {
    value > 0 -> FinancesTheme.colors.success
    value < 0 -> FinancesTheme.colors.danger
    else -> MaterialTheme.colorScheme.onSurface
}

fun reserveMonthsValue(months: Double?, strings: Strings): String {
    if (months == null) return "—"
    val value = String.format(strings.locale, "%.1f", months)
    return strings.format("reserveMonthsValue", "count" to value)
}

fun categoryColor(hex: String?): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }
        .getOrDefault(Color(0xFF64748B))

fun confidenceKey(confidence: String): String =
    "confidence${confidence.lowercase().replaceFirstChar { it.uppercase() }}"

fun projectionKindLabel(kind: String, strings: Strings): String {
    val key = "projectionKind${kind.lowercase().replaceFirstChar { it.uppercase() }}"
    val label = strings[key]
    return if (label == key) kind else label
}

/** `TRANSACTION`, `RECURRENCE`, `TRANSFER` e `INVOICE` (fatura aberta). */
fun pendingKindLabel(kind: String, strings: Strings): String {
    val key = "pendingKind${kind.lowercase().replaceFirstChar { it.uppercase() }}"
    val label = strings[key]
    return if (label == key) kind else label
}

/** Fatura/pendência sem status de lançamento não mostra a etiqueta crua. */
fun pendingStatusLabel(item: PendingItem, strings: Strings): String? {
    if (item.isInvoice || item.isTransfer) return null
    val key = "transactionStatus${item.status.lowercase().replaceFirstChar { it.uppercase() }}"
    val label = strings[key]
    return if (label == key || item.status.isBlank()) null else label
}

fun installmentLabels(
    items: List<ProjectionItem>,
    recurrences: List<Recurrence>,
    strings: Strings,
): Map<Int, String> {
    val positions = mutableMapOf<String, Int>()
    val result = mutableMapOf<Int, String>()

    items.withIndex()
        .filter { it.value.kind.equals("INSTALLMENT", ignoreCase = true) }
        .sortedBy { it.value.date ?: "" }
        .forEach { indexed ->
            val item = indexed.value
            val recurrence = recurrences.firstOrNull { candidate ->
                if (item.recurrenceId != null) {
                    candidate.id == item.recurrenceId
                } else {
                    candidate.type.equals("INSTALLMENT", ignoreCase = true) && candidate.title == item.title
                }
            }
            val total = item.installments ?: recurrence?.installments ?: return@forEach
            val group = item.recurrenceId ?: recurrence?.id ?: item.title
            val position = (positions[group] ?: item.payed ?: recurrence?.payed ?: 0) + 1
            positions[group] = position
            val current = item.installmentNumber ?: position
            result[indexed.index] = strings.format(
                "installmentProgress",
                "current" to current,
                "total" to total,
            )
        }

    return result
}

/** "2026-06" → "jun 2026" (ou "Jun 2026" no inglês). */
fun monthLabel(key: String, strings: Strings): String {
    val month = runCatching { java.time.YearMonth.parse(key) }.getOrNull() ?: return key
    val text = month.format(java.time.format.DateTimeFormatter.ofPattern("MMM yyyy", strings.locale))
    return text.replaceFirstChar { if (it.isLowerCase()) it.titlecase(strings.locale) else it.toString() }
}
