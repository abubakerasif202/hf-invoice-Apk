package com.hfremovalsadelaide.invoices.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hfremovalsadelaide.invoices.data.AnalyticsSnapshot
import com.hfremovalsadelaide.invoices.data.InvoiceStatus
import com.hfremovalsadelaide.invoices.data.InvoiceSummary
import com.hfremovalsadelaide.invoices.data.MonthlyTrendPoint
import com.hfremovalsadelaide.invoices.ui.components.HfSectionCard
import com.hfremovalsadelaide.invoices.ui.theme.EmeraldPositive
import com.hfremovalsadelaide.invoices.ui.theme.ErrorCrimson
import com.hfremovalsadelaide.invoices.ui.theme.ForestActive
import com.hfremovalsadelaide.invoices.ui.theme.ForestGreen
import com.hfremovalsadelaide.invoices.ui.theme.GoldAccent
import com.hfremovalsadelaide.invoices.ui.theme.GoldDeep
import com.hfremovalsadelaide.invoices.ui.theme.MutedSage
import com.hfremovalsadelaide.invoices.ui.theme.PureWhite
import com.hfremovalsadelaide.invoices.ui.validation.FormValidators
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class FinancialChartTab {
    MONTHLY_TOTALS,
    PAYMENT_STATUS
}

data class MonthlyChartDatum(
    val monthKey: String,
    val shortLabel: String,
    val invoiced: BigDecimal,
    val received: BigDecimal,
    val volumeCount: Int,
    val volumeUnit: String = "jobs"
) {
    val uncollected: BigDecimal
        get() = invoiced.subtract(received).max(BigDecimal.ZERO)

    val collectionPercent: Int
        get() = if (invoiced.compareTo(BigDecimal.ZERO) > 0) {
            received.multiply(BigDecimal("100"))
                .divide(invoiced, 0, RoundingMode.HALF_UP)
                .toInt()
                .coerceIn(0, 100)
        } else 0
}

data class PaymentStatusSlice(
    val key: String,
    val label: String,
    val filterStatus: InvoiceStatus?,
    val count: Int,
    val amount: BigDecimal,
    val sharePercent: Int
)

/**
 * Pure Kotlin/BigDecimal aggregation helpers for the Dashboard Financial Overview visualization.
 */
object FinancialChartDataBuilder {

    fun buildMonthlySeries(
        trends: List<MonthlyTrendPoint>,
        invoices: List<InvoiceSummary>
    ): List<MonthlyChartDatum> {
        if (trends.isNotEmpty()) {
            return trends.takeLast(6).map { pt ->
                MonthlyChartDatum(
                    monthKey = pt.month,
                    shortLabel = formatMonthLabel(pt.month),
                    invoiced = (FormValidators.parseCurrencyDisplay(pt.invoicedInclGst) ?: BigDecimal.ZERO)
                        .max(BigDecimal.ZERO),
                    received = (FormValidators.parseCurrencyDisplay(pt.paymentsReceived) ?: BigDecimal.ZERO)
                        .max(BigDecimal.ZERO),
                    volumeCount = pt.jobsCount,
                    volumeUnit = "jobs"
                )
            }
        }
        val activeInvoices = invoices.filter { it.status != InvoiceStatus.VOID && it.issuedDate.length >= 7 }
        if (activeInvoices.isEmpty()) return emptyList()
        return activeInvoices
            .groupBy { it.issuedDate.take(7) }
            .toSortedMap()
            .entries
            .toList()
            .takeLast(6)
            .map { (monthKey, group) ->
                val invoiced = group.fold(BigDecimal.ZERO) { acc, inv -> acc.add(inv.totalAmount) }
                val received = group.fold(BigDecimal.ZERO) { acc, inv -> acc.add(inv.paidAmount) }
                MonthlyChartDatum(
                    monthKey = monthKey,
                    shortLabel = formatMonthLabel(monthKey),
                    invoiced = invoiced,
                    received = received,
                    volumeCount = group.size,
                    volumeUnit = "inv"
                )
            }
    }

    fun buildPaymentStatusSlices(
        invoices: List<InvoiceSummary>,
        analytics: AnalyticsSnapshot?
    ): List<PaymentStatusSlice> {
        val activeInvoices = invoices.filter { it.status != InvoiceStatus.VOID }
        if (activeInvoices.isNotEmpty()) {
            val orderedStatuses = listOf(
                InvoiceStatus.PAID to "Paid",
                InvoiceStatus.PARTIALLY_PAID to "Partial",
                InvoiceStatus.ISSUED to "Issued",
                InvoiceStatus.OVERDUE to "Overdue",
                InvoiceStatus.DRAFT to "Draft"
            )
            val grouped = activeInvoices.groupBy { it.status }
            val rawRows = orderedStatuses.mapNotNull { (status, label) ->
                val list = grouped[status].orEmpty()
                if (list.isEmpty()) return@mapNotNull null
                val amount = list.fold(BigDecimal.ZERO) { acc, inv ->
                    acc.add(
                        when (status) {
                            InvoiceStatus.PAID -> inv.totalAmount
                            InvoiceStatus.PARTIALLY_PAID -> inv.totalAmount
                            else -> inv.totalAmount
                        }
                    )
                }
                Triple(status, label, list.size to amount)
            }
            val totalAmount = rawRows.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.third.second) }
            val totalCount = rawRows.sumOf { it.third.first }.coerceAtLeast(1)
            return rawRows.map { (status, label, pair) ->
                val (count, amount) = pair
                val pct = if (totalAmount.compareTo(BigDecimal.ZERO) > 0) {
                    amount.multiply(BigDecimal("100"))
                        .divide(totalAmount, 0, RoundingMode.HALF_UP)
                        .toInt()
                } else {
                    ((count * 100f) / totalCount).roundToInt()
                }
                PaymentStatusSlice(
                    key = status.name.lowercase(),
                    label = label,
                    filterStatus = status,
                    count = count,
                    amount = amount,
                    sharePercent = pct
                )
            }
        }

        if (analytics != null) {
            val received = (FormValidators.parseCurrencyDisplay(analytics.paymentsReceived) ?: BigDecimal.ZERO)
                .max(BigDecimal.ZERO)
            val overdue = (FormValidators.parseCurrencyDisplay(analytics.overdueBalance) ?: BigDecimal.ZERO)
                .max(BigDecimal.ZERO)
            val outstanding = (FormValidators.parseCurrencyDisplay(analytics.outstandingBalance) ?: BigDecimal.ZERO)
                .max(BigDecimal.ZERO)
            val currentUnpaid = outstanding.subtract(overdue).max(BigDecimal.ZERO)
            val total = received.add(currentUnpaid).add(overdue)
            if (total.compareTo(BigDecimal.ZERO) <= 0) return emptyList()

            return buildList {
                if (received.compareTo(BigDecimal.ZERO) > 0) {
                    add(
                        PaymentStatusSlice(
                            key = "paid",
                            label = "Paid",
                            filterStatus = InvoiceStatus.PAID,
                            count = 0,
                            amount = received,
                            sharePercent = percentOf(received, total)
                        )
                    )
                }
                if (currentUnpaid.compareTo(BigDecimal.ZERO) > 0) {
                    add(
                        PaymentStatusSlice(
                            key = "issued",
                            label = "Awaiting Payment",
                            filterStatus = InvoiceStatus.ISSUED,
                            count = 0,
                            amount = currentUnpaid,
                            sharePercent = percentOf(currentUnpaid, total)
                        )
                    )
                }
                if (overdue.compareTo(BigDecimal.ZERO) > 0) {
                    add(
                        PaymentStatusSlice(
                            key = "overdue",
                            label = "Overdue",
                            filterStatus = InvoiceStatus.OVERDUE,
                            count = analytics.overdueInvoices,
                            amount = overdue,
                            sharePercent = percentOf(overdue, total)
                        )
                    )
                }
            }
        }
        return emptyList()
    }

    fun formatMonthLabel(monthKey: String): String {
        val parts = monthKey.split("-")
        val monthNum = parts.getOrNull(1)?.toIntOrNull()
        return if (monthNum != null && monthNum in 1..12) {
            Month.of(monthNum).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        } else {
            monthKey.takeLast(5)
        }
    }

    fun formatCompactAud(value: BigDecimal): String {
        val dbl = value.toDouble()
        return when {
            dbl >= 1_000_000.0 -> String.format(Locale.US, "$%.1fM", dbl / 1_000_000.0)
            dbl >= 1_000.0 -> {
                val k = dbl / 1_000.0
                if (k >= 100.0 || k % 1.0 == 0.0) String.format(Locale.US, "$%.0fk", k)
                else String.format(Locale.US, "$%.1fk", k)
            }
            else -> String.format(Locale.US, "$%.0f", dbl)
        }
    }

    fun niceAxisMax(rawMax: Double): Double {
        if (rawMax <= 0.0) return 1000.0
        val step = when {
            rawMax <= 1_000.0 -> 250.0
            rawMax <= 5_000.0 -> 1_000.0
            rawMax <= 20_000.0 -> 5_000.0
            rawMax <= 60_000.0 -> 10_000.0
            rawMax <= 150_000.0 -> 25_000.0
            else -> 50_000.0
        }
        return ceil(rawMax / step) * step
    }

    private fun percentOf(part: BigDecimal, total: BigDecimal): Int {
        if (total.compareTo(BigDecimal.ZERO) <= 0) return 0
        return part.multiply(BigDecimal("100"))
            .divide(total, 0, RoundingMode.HALF_UP)
            .toInt()
            .coerceIn(0, 100)
    }
}

@Composable
fun FinancialOverviewCard(
    analytics: AnalyticsSnapshot?,
    invoices: List<InvoiceSummary>,
    onOpenFinanceWithStatus: (InvoiceStatus?) -> Unit,
    modifier: Modifier = Modifier
) {
    val monthlySeries = remember(analytics?.monthlyTrends, invoices) {
        FinancialChartDataBuilder.buildMonthlySeries(analytics?.monthlyTrends.orEmpty(), invoices)
    }
    val statusSlices = remember(invoices, analytics) {
        FinancialChartDataBuilder.buildPaymentStatusSlices(invoices, analytics)
    }

    if (monthlySeries.isEmpty() && statusSlices.isEmpty()) return

    var activeTab by rememberSaveable {
        mutableStateOf(
            if (monthlySeries.isNotEmpty()) FinancialChartTab.MONTHLY_TOTALS
            else FinancialChartTab.PAYMENT_STATUS
        )
    }

    HfSectionCard(
        title = "Financial Overview (AUD)",
        trailing = {
            TextButton(
                onClick = { onOpenFinanceWithStatus(null) },
                modifier = Modifier.testTag("financial_overview_view_all")
            ) {
                Text(
                    text = "Finance",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open Finance",
                    modifier = Modifier.size(15.dp)
                )
            }
        },
        modifier = modifier.testTag("financial_overview_card")
    ) {
        // Segmented pill switcher: Monthly Totals vs Payment Statuses
        if (monthlySeries.isNotEmpty() && statusSlices.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ChartModeSegment(
                        label = "Monthly Totals",
                        icon = Icons.Rounded.BarChart,
                        selected = activeTab == FinancialChartTab.MONTHLY_TOTALS,
                        onClick = { activeTab = FinancialChartTab.MONTHLY_TOTALS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("financial_chart_tab_monthly")
                    )
                    ChartModeSegment(
                        label = "Payment Status",
                        icon = Icons.Rounded.DonutLarge,
                        selected = activeTab == FinancialChartTab.PAYMENT_STATUS,
                        onClick = { activeTab = FinancialChartTab.PAYMENT_STATUS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("financial_chart_tab_status")
                    )
                }
            }
        }

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
            },
            label = "financial_chart_mode"
        ) { tab ->
            when (tab) {
                FinancialChartTab.MONTHLY_TOTALS -> {
                    InteractiveMonthlyInvoicesChart(series = monthlySeries)
                }
                FinancialChartTab.PAYMENT_STATUS -> {
                    InteractivePaymentStatusChart(
                        slices = statusSlices,
                        onFilterInFinance = onOpenFinanceWithStatus
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartModeSegment(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) ForestGreen else Color.Transparent,
        contentColor = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveMonthlyInvoicesChart(series: List<MonthlyChartDatum>) {
    var selectedIndex by remember(series) { mutableIntStateOf(series.lastIndex.coerceAtLeast(0)) }
    val safeIndex = selectedIndex.coerceIn(0, series.lastIndex.coerceAtLeast(0))
    val selected = series[safeIndex]

    val peakRaw = remember(series) {
        series.maxOfOrNull { maxOf(it.invoiced.toDouble(), it.received.toDouble()) } ?: 1000.0
    }
    val axisMax = remember(peakRaw) { FinancialChartDataBuilder.niceAxisMax(peakRaw) }
    val midAxis = axisMax / 2.0

    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val primaryBarColor = MaterialTheme.colorScheme.primary
    val secondaryBarColor = GoldAccent
    val highlightHaloColor = GoldAccent.copy(alpha = 0.16f)
    val curveColor = EmeraldPositive

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Legend row
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ChartLegendItem(color = primaryBarColor, label = "Invoiced (incl GST)")
            ChartLegendItem(color = secondaryBarColor, label = "Payments Received")
            ChartLegendItem(color = curveColor, label = "Collection Trend", isLine = true)
        }

        // Interactive Tooltip Callout for selected month
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("monthly_chart_tooltip")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selected.shortLabel} (${selected.monthKey})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${selected.collectionPercent}% collected" +
                                if (selected.volumeCount > 0) " · ${selected.volumeCount} ${selected.volumeUnit}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TooltipMetric(
                        label = "Invoiced",
                        value = InvoiceSummary.formatAud(selected.invoiced),
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    TooltipMetric(
                        label = "Received",
                        value = InvoiceSummary.formatAud(selected.received),
                        valueColor = EmeraldPositive,
                        modifier = Modifier.weight(1f)
                    )
                    TooltipMetric(
                        label = "Uncollected",
                        value = InvoiceSummary.formatAud(selected.uncollected),
                        valueColor = if (selected.uncollected.signum() > 0) GoldDeep else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Chart Area with Y-Axis scale + Interactive Canvas
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            // Left Y-axis labels
            Column(
                modifier = Modifier
                    .width(46.dp)
                    .height(164.dp)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = FinancialChartDataBuilder.formatCompactAud(BigDecimal.valueOf(axisMax)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = FinancialChartDataBuilder.formatCompactAud(BigDecimal.valueOf(midAxis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = "$0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            // Grouped bar + trend line Canvas
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(164.dp)
                    .pointerInput(series.size) {
                        detectTapGestures { offset ->
                            if (series.isNotEmpty() && size.width > 0) {
                                val groupWidth = size.width.toFloat() / series.size
                                val tapped = (offset.x / groupWidth).toInt().coerceIn(0, series.lastIndex)
                                selectedIndex = tapped
                            }
                        }
                    }
                    .testTag("monthly_invoices_canvas")
            ) {
                val count = series.size.coerceAtLeast(1)
                val groupWidth = size.width / count
                val barWidth = (groupWidth * 0.27f).coerceIn(7.dp.toPx(), 18.dp.toPx())
                val gap = (groupWidth * 0.08f).coerceAtLeast(3.dp.toPx())
                val topPad = 10.dp.toPx()
                val chartH = (size.height - topPad - 4.dp.toPx()).coerceAtLeast(1f)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

                // Dashed horizontal reference lines at 0%, 50%, 100%
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = size.height - 4.dp.toPx() - chartH * frac
                    drawLine(
                        color = gridColor.copy(alpha = if (frac == 0f) 0.9f else 0.55f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (frac == 0f) null else dashEffect
                    )
                }

                val trendPoints = mutableListOf<Offset>()
                val baselineY = size.height - 4.dp.toPx()

                for (i in series.indices) {
                    val item = series[i]
                    val isSelected = i == safeIndex
                    val groupLeft = i * groupWidth

                    if (isSelected) {
                        drawRoundRect(
                            color = highlightHaloColor,
                            topLeft = Offset(groupLeft + 2.dp.toPx(), 2.dp.toPx()),
                            size = Size((groupWidth - 4.dp.toPx()).coerceAtLeast(4f), size.height - 4.dp.toPx()),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                    }

                    val invRatio = (item.invoiced.toDouble() / axisMax).coerceIn(0.0, 1.0).toFloat()
                    val recRatio = (item.received.toDouble() / axisMax).coerceIn(0.0, 1.0).toFloat()
                    val invH = (invRatio * chartH).coerceAtLeast(if (item.invoiced.signum() > 0) 4.dp.toPx() else 0f)
                    val recH = (recRatio * chartH).coerceAtLeast(if (item.received.signum() > 0) 4.dp.toPx() else 0f)

                    val barsStartX = groupLeft + (groupWidth - (barWidth * 2 + gap)) / 2f
                    val alpha = if (isSelected) 1f else 0.72f

                    if (invH > 0f) {
                        drawRoundRect(
                            color = primaryBarColor.copy(alpha = alpha),
                            topLeft = Offset(barsStartX, baselineY - invH),
                            size = Size(barWidth, invH),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )
                    }
                    if (recH > 0f) {
                        drawRoundRect(
                            color = secondaryBarColor.copy(alpha = alpha),
                            topLeft = Offset(barsStartX + barWidth + gap, baselineY - recH),
                            size = Size(barWidth, recH),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )
                    }

                    val dotX = groupLeft + groupWidth / 2f
                    val dotY = baselineY - recH
                    trendPoints.add(Offset(dotX, dotY))
                }

                // Draw smooth received-revenue trend polyline + markers
                if (trendPoints.size >= 2) {
                    val path = Path().apply {
                        moveTo(trendPoints.first().x, trendPoints.first().y)
                        for (idx in 1 until trendPoints.size) {
                            lineTo(trendPoints[idx].x, trendPoints[idx].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = curveColor.copy(alpha = 0.85f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                trendPoints.forEachIndexed { idx, pt ->
                    val r = if (idx == safeIndex) 4.5.dp.toPx() else 3.dp.toPx()
                    drawCircle(color = PureWhite, radius = r + 1.5.dp.toPx(), center = pt)
                    drawCircle(color = if (idx == safeIndex) GoldAccent else curveColor, radius = r, center = pt)
                }
            }
        }

        // Interactive Month Selector Pills along X-axis
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 46.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            series.forEachIndexed { idx, item ->
                val isSelected = idx == safeIndex
                Surface(
                    onClick = { selectedIndex = idx },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) ForestGreen else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("monthly_bar_select_$idx")
                ) {
                    Text(
                        text = item.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InteractivePaymentStatusChart(
    slices: List<PaymentStatusSlice>,
    onFilterInFinance: (InvoiceStatus?) -> Unit
) {
    var selectedKey by remember(slices) { mutableStateOf<String?>(null) }
    val selectedSlice = slices.firstOrNull { it.key == selectedKey }
    val totalAmount = remember(slices) {
        slices.fold(BigDecimal.ZERO) { acc, s -> acc.add(s.amount) }
    }
    val totalCount = remember(slices) { slices.sumOf { it.count } }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Donut Ring + Center KPI readout
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            val donutSize = 168.dp
            Box(
                modifier = Modifier
                    .size(donutSize)
                    .testTag("payment_status_donut"),
                contentAlignment = Alignment.Center
            ) {
                val sliceProgress by animateFloatAsState(
                    targetValue = 1f,
                    animationSpec = tween(420),
                    label = "donut_sweep"
                )
                Canvas(modifier = Modifier.size(donutSize)) {
                    val strokePx = 22.dp.toPx()
                    val selectedStrokePx = 26.dp.toPx()
                    val pad = selectedStrokePx / 2f + 2.dp.toPx()
                    val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                    val topLeft = Offset(pad, pad)

                    // Background track ring
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx)
                    )

                    val denom = totalAmount.toDouble().takeIf { it > 0.0 } ?: 1.0
                    var startAngle = -90f
                    val gapDegrees = if (slices.size > 1) 2.5f else 0f

                    slices.forEach { slice ->
                        val rawSweep = ((slice.amount.toDouble() / denom) * 360.0).toFloat() * sliceProgress
                        val sweep = (rawSweep - gapDegrees).coerceAtLeast(if (slice.amount.signum() > 0) 2f else 0f)
                        val isSelected = selectedKey == null || selectedKey == slice.key
                        val sliceColor = statusSliceColor(slice.filterStatus, primaryColor)
                        drawArc(
                            color = sliceColor.copy(alpha = if (isSelected) 1f else 0.30f),
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(
                                width = if (selectedKey == slice.key) selectedStrokePx else strokePx,
                                cap = StrokeCap.Butt
                            )
                        )
                        startAngle += rawSweep
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 26.dp)
                ) {
                    Text(
                        text = selectedSlice?.label ?: "Total Billed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = FinancialChartDataBuilder.formatCompactAud(selectedSlice?.amount ?: totalAmount),
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    val sub = when {
                        selectedSlice != null && selectedSlice.count > 0 ->
                            "${selectedSlice.count} inv · ${selectedSlice.sharePercent}%"
                        selectedSlice != null ->
                            "${selectedSlice.sharePercent}% of total"
                        totalCount > 0 ->
                            "$totalCount invoices"
                        else ->
                            "Active ledger"
                    }
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        // Interactive Payment Status Breakdown Rows
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            slices.forEach { slice ->
                val isSelected = selectedKey == slice.key
                val sliceColor = statusSliceColor(slice.filterStatus, primaryColor)
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(
                        width = if (isSelected) 1.2.dp else 1.dp,
                        color = if (isSelected) GoldAccent else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedKey = if (isSelected) null else slice.key
                        }
                        .testTag("status_slice_${slice.key}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(sliceColor)
                            )
                            Column {
                                Text(
                                    text = slice.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (slice.count > 0) {
                                    Text(
                                        text = "${slice.count} ${if (slice.count == 1) "invoice" else "invoices"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = InvoiceSummary.formatAud(slice.amount),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${slice.sharePercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (selectedSlice?.filterStatus != null) {
            TextButton(
                onClick = { onFilterInFinance(selectedSlice.filterStatus) },
                modifier = Modifier
                    .align(Alignment.End)
                    .testTag("status_slice_filter_action")
            ) {
                Text(
                    text = "View ${selectedSlice.label} Invoices",
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

private fun statusSliceColor(status: InvoiceStatus?, primaryColor: Color): Color = when (status) {
    InvoiceStatus.PAID -> EmeraldPositive
    InvoiceStatus.PARTIALLY_PAID -> GoldAccent
    InvoiceStatus.ISSUED -> primaryColor
    InvoiceStatus.OVERDUE -> ErrorCrimson
    InvoiceStatus.DRAFT -> MutedSage
    InvoiceStatus.VOID, null -> ForestActive
}

@Composable
private fun TooltipMetric(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = valueColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ChartLegendItem(
    color: Color,
    label: String,
    isLine: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (isLine) {
            Box(
                modifier = Modifier
                    .width(12.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
