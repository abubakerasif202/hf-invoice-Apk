package com.hfremovalsadelaide.invoices.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hfremovalsadelaide.invoices.R
import com.hfremovalsadelaide.invoices.data.AnalyticsSnapshot
import com.hfremovalsadelaide.invoices.data.MonthlyTrendPoint
import com.hfremovalsadelaide.invoices.data.OperationsSnapshot
import com.hfremovalsadelaide.invoices.jobs.Job
import com.hfremovalsadelaide.invoices.jobs.JobFormat
import com.hfremovalsadelaide.invoices.jobs.JobState
import com.hfremovalsadelaide.invoices.jobs.JobsSnapshot
import com.hfremovalsadelaide.invoices.ui.PlatformUiState
import com.hfremovalsadelaide.invoices.ui.components.EmptyStateCard
import com.hfremovalsadelaide.invoices.ui.components.HfSectionCard
import com.hfremovalsadelaide.invoices.ui.components.OfflineAndSyncBanner
import com.hfremovalsadelaide.invoices.ui.components.SkeletonListPlaceholder
import com.hfremovalsadelaide.invoices.ui.components.StatusBadge
import com.hfremovalsadelaide.invoices.ui.theme.EmeraldPositive
import com.hfremovalsadelaide.invoices.ui.theme.ForestActive
import com.hfremovalsadelaide.invoices.ui.theme.ForestCanopy
import com.hfremovalsadelaide.invoices.ui.theme.ForestGreen
import com.hfremovalsadelaide.invoices.ui.theme.GoldAccent
import com.hfremovalsadelaide.invoices.ui.theme.GoldShimmer
import com.hfremovalsadelaide.invoices.ui.theme.PureWhite
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
private fun DashboardHeader(
    name: String,
    subtitle: String,
    unreadCount: Int,
    onRefresh: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(ForestCanopy, ForestGreen, ForestActive)))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            val stackActions = maxWidth < 52.dp + 144.dp + 160.dp * LocalDensity.current.fontScale
            val actions: @Composable () -> Unit = {
                DashboardHeaderActions(unreadCount, onRefresh, onOpenNotifications, onOpenSettings)
            }
            if (stackActions) {
                Column(horizontalAlignment = Alignment.End) {
                    DashboardIdentity(name, null, Modifier.fillMaxWidth())
                    DashboardSubtitle(subtitle, Modifier.fillMaxWidth())
                    actions()
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    DashboardIdentity(name, subtitle, Modifier.weight(1f))
                    actions()
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Brush.horizontalGradient(listOf(GoldAccent.copy(alpha = 0.35f), GoldAccent, GoldAccent.copy(alpha = 0.35f))))
        )
    }
}

@Composable
private fun DashboardIdentity(name: String, subtitle: String?, modifier: Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = PureWhite,
            border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.9f)),
            shadowElevation = 2.dp,
            modifier = Modifier.size(44.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.hf_logo),
                contentDescription = "HF Removals Adelaide",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) DashboardSubtitle(subtitle)
        }
    }
}

@Composable
private fun DashboardSubtitle(subtitle: String, modifier: Modifier = Modifier) {
    Text(
        text = subtitle,
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = GoldShimmer
    )
}

@Composable
private fun DashboardHeaderActions(
    unreadCount: Int,
    onRefresh: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row {
        IconButton(onClick = onRefresh, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh dashboard", tint = PureWhite)
        }
        IconButton(onClick = onOpenNotifications, modifier = Modifier.size(48.dp).testTag("dashboard_notifications_btn")) {
            BadgedBox(
                badge = {
                    if (unreadCount > 0) {
                        Badge(containerColor = GoldAccent, contentColor = ForestCanopy) {
                            Text(unreadCount.coerceAtMost(9).toString())
                        }
                    }
                }
            ) {
                Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", tint = PureWhite)
            }
        }
        IconButton(onClick = onOpenSettings, modifier = Modifier.size(48.dp).testTag("dashboard_settings_btn")) {
            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = PureWhite)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    platformState: PlatformUiState,
    jobsSnapshot: JobsSnapshot?,
    jobsLoading: Boolean,
    onRefreshAll: () -> Unit,
    onOpenSignIn: () -> Unit = {},
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenOfflineQueue: () -> Unit,
    onOpenJob: (String) -> Unit,
    onNavigateJobsDispatch: () -> Unit,
    onNavigateNewInvoice: () -> Unit,
    onNavigateQuickInvoice: () -> Unit = {},
    onNavigateAnalytics: () -> Unit,
    onNavigateTimesheets: () -> Unit,
    onViewCalendar: () -> Unit = {},
    onAddCustomer: () -> Unit = {},
    onCreateQuotation: () -> Unit = {},
    onSyncBookings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val user = platformState.user
    val analytics = platformState.analytics
    val today = LocalDate.now(JobFormat.zone)
    val todayJobs = jobsSnapshot?.jobs
        ?.filter { !it.cancelled && JobFormat.coversDate(it, today) }
        ?.sortedBy { it.effectiveStart }
        .orEmpty()
    val upcomingJobs = jobsSnapshot?.jobs
        ?.filter { job ->
            !job.cancelled && !JobFormat.coversDate(job, today) &&
                JobFormat.datesCovered(job).any { it.isAfter(today) }
        }
        ?.sortedBy { it.effectiveStart }
        ?.take(4)
        .orEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("dashboard_screen")
    ) {
        DashboardHeader(
            name = user?.name ?: "HF Removals",
            subtitle = "${user?.role?.displayLabel ?: "Operations & Dispatch"} · ${JobFormat.day(today)}",
            unreadCount = platformState.unreadNotificationsCount,
            onRefresh = onRefreshAll,
            onOpenNotifications = onOpenNotifications,
            onOpenSettings = onOpenSettings
        )

        OfflineAndSyncBanner(
            isOffline = platformState.isOffline,
            pendingCount = platformState.pendingOfflineCount,
            conflictCount = platformState.conflictOfflineCount,
            syncBusy = platformState.syncBusy,
            onSyncNow = onSyncNow,
            onOpenQueue = onOpenOfflineQueue
        )

        if (jobsLoading && jobsSnapshot == null && analytics == null) {
            SkeletonListPlaceholder(count = 4)
            return
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 920.dp)
            ) {
                // Sign-in prompt when no authenticated user session is loaded
                if (user == null) {
                    item(key = "sign_in_prompt") {
                        HfSectionCard(title = "Sign In Required") {
                            Text(
                                text = "Sign in with your HF Removals staff or administrator account to load live bookings, dispatch, customers, and invoices.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onOpenSignIn,
                                shape = MaterialTheme.shapes.small,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ForestGreen,
                                    contentColor = PureWhite
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("dashboard_sign_in_btn")
                            ) {
                                Text("Sign In to Workspace", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Executive Financial Hero Card (for owners/admins with reports.read) OR crew KPI grid
                item(key = "kpis") {
                    if (analytics != null && user?.can("reports.read") == true) {
                        ExecutiveFinancialHeroCard(
                            analytics = analytics,
                            onOpenAnalytics = onNavigateAnalytics
                        )
                    } else {
                        DashboardKpiGrid(
                            platformState = platformState,
                            jobsSnapshot = jobsSnapshot,
                            analytics = analytics
                        )
                    }
                }


                // Quick Actions strip
                item(key = "quick_actions") {
                    val chipColors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        leadingIconContentColor = MaterialTheme.colorScheme.primary
                    )
                    val chipBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("QUICK ACTIONS", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().testTag("quick_actions_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AssistChip(
                                onClick = onNavigateJobsDispatch,
                                leadingIcon = { Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                label = { Text(if (user?.can("jobs.assign") == true) "Assign Crew" else "My Schedule") },
                                colors = chipColors,
                                border = chipBorder,
                                modifier = Modifier.testTag("quick_action_dispatch")
                            )
                            if (user != null) {
                                AssistChip(
                                    onClick = onViewCalendar,
                                    leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    label = { Text("Calendar") },
                                    colors = chipColors,
                                    border = chipBorder,
                                    modifier = Modifier.testTag("quick_action_calendar")
                                )
                            }
                            if (user?.can("calendar.sync") == true) {
                                AssistChip(
                                    onClick = onSyncBookings,
                                    leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    label = { Text("Sync Bookings") },
                                    colors = chipColors,
                                    border = chipBorder,
                                    modifier = Modifier.testTag("quick_action_sync_bookings")
                                )
                            }
                            if (user?.can("crm.manage") == true) {
                                AssistChip(
                                    onClick = onAddCustomer,
                                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    label = { Text("Add Customer") },
                                    colors = chipColors,
                                    border = chipBorder,
                                    modifier = Modifier.testTag("quick_action_add_customer")
                                )
                                AssistChip(
                                    onClick = onCreateQuotation,
                                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    label = { Text("New Quotation") },
                                    colors = chipColors,
                                    border = chipBorder,
                                    modifier = Modifier.testTag("quick_action_new_quote")
                                )
                            }
                            if (user?.can("invoices.manage") == true) {
                                AssistChip(
                                    onClick = onNavigateQuickInvoice,
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            tint = GoldAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    label = { Text("Quick Invoice", fontWeight = FontWeight.SemiBold) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = ForestGreen,
                                        labelColor = PureWhite,
                                        leadingIconContentColor = GoldAccent
                                    ),
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                                    modifier = Modifier.testTag("quick_action_quick_invoice")
                                )
                                AssistChip(
                                    onClick = onNavigateNewInvoice,
                                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    label = { Text("New Invoice") },
                                    colors = chipColors,
                                    border = chipBorder
                                )
                            }
                            if (user?.can("reports.read") == true) {
                                AssistChip(
                                    onClick = onNavigateAnalytics,
                                    leadingIcon = { Icon(Icons.Rounded.Analytics, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    label = { Text("Reports & GST") },
                                    colors = chipColors,
                                    border = chipBorder
                                )
                            }
                            AssistChip(
                                onClick = onNavigateTimesheets,
                                leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                label = { Text("Timesheets") },
                                colors = chipColors,
                                border = chipBorder
                            )
                        }
                    }
                }

                // Live operations snapshot (server-computed; absent when the backend predates it)
                val operations = analytics?.operations
                if (operations != null && user?.can("reports.read") == true) {
                    item(key = "operations") {
                        OperationsOverview(
                            operations = operations,
                            jobsSnapshot = jobsSnapshot,
                            onOpenDispatch = onNavigateJobsDispatch
                        )
                    }
                }

                // Revenue trend visualization (Owners / Admins with analytics.read)
                if (analytics != null && user?.can("reports.read") == true && analytics.monthlyTrends.isNotEmpty()) {
                    item(key = "revenue_chart") {
                        HfSectionCard(title = "Monthly Invoiced vs Received (AUD)") {
                            RevenueTrendChart(trends = analytics.monthlyTrends)
                            if (analytics.truckUtilisation.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Fleet Utilisation",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val maxMins = analytics.truckUtilisation.maxOfOrNull { it.workingMinutes }?.coerceAtLeast(60) ?: 60
                                analytics.truckUtilisation.take(4).forEach { truck ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                truck.truck,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                "${truck.jobs} jobs · ${JobFormat.duration(truck.workingMinutes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { (truck.workingMinutes.toFloat() / maxMins.toFloat()).coerceIn(0f, 1f) },
                                            color = MaterialTheme.colorScheme.primary,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Operational Alerts (only genuine alerts reported by server)
                val conflictCount = jobsSnapshot?.conflicts?.size ?: 0
                val missingCount = jobsSnapshot?.missingInfoIds?.size ?: 0
                val fleetAlerts = platformState.fleet?.alerts.orEmpty()
                val fleetOverlaps = platformState.fleet?.overlaps.orEmpty()
                val pendingPortal = platformState.crm?.portalSubmissions?.count { it.status == "pending_review" } ?: 0

                if (conflictCount > 0 || missingCount > 0 || fleetAlerts.isNotEmpty() || fleetOverlaps.isNotEmpty() || pendingPortal > 0) {
                    item(key = "alerts") {
                        HfSectionCard(
                            title = "Attention Required",
                            trailing = {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = GoldAccent)
                            }
                        ) {
                            if (conflictCount > 0 || fleetOverlaps.isNotEmpty()) {
                                Text(
                                    "• ${maxOf(conflictCount, fleetOverlaps.size)} potential truck/crew overlap(s) detected on Dispatch Board",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            if (missingCount > 0) {
                                Text(
                                    "• $missingCount booking(s) missing truck, crew, pickup, or confirmation details",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            fleetAlerts.take(3).forEach { alert ->
                                Text(
                                    "• ${alert.vehicleName}: ${alert.message}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            if (pendingPortal > 0) {
                                Text(
                                    "• $pendingPortal customer portal submission(s) waiting for staff review",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Today's Schedule (Modern Vertical Booking Timeline)
                item(key = "today_header") {
                    SectionHeadingRow(
                        title = "Today's Schedule (${todayJobs.size})",
                        subtitle = JobFormat.longDay(today)
                    )
                }

                if (todayJobs.isEmpty()) {
                    item(key = "today_empty") {
                        EmptyStateCard(
                            icon = Icons.Rounded.CalendarMonth,
                            title = "No jobs scheduled today",
                            message = "Open the Jobs calendar or Dispatch Board to check upcoming bookings."
                        )
                    }
                } else {
                    itemsIndexed(todayJobs, key = { _, job -> job.id }) { index, job ->
                        TodayJobTimelineCard(
                            job = job,
                            isLast = index == todayJobs.lastIndex,
                            onClick = { onOpenJob(job.id) }
                        )
                    }
                }

                // Upcoming Moves preview
                if (upcomingJobs.isNotEmpty()) {
                    item(key = "upcoming_header") {
                        SectionHeadingRow(
                            title = "Upcoming Moves (${upcomingJobs.size})",
                            subtitle = "Next confirmed & tentative relocations"
                        )
                    }
                    itemsIndexed(upcomingJobs, key = { _, job -> "upcoming_${job.id}" }) { index, job ->
                        TodayJobTimelineCard(
                            job = job,
                            isLast = index == upcomingJobs.lastIndex,
                            showDateLabel = true,
                            onClick = { onOpenJob(job.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeadingRow(title: String, subtitle: String? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(GoldAccent)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ExecutiveFinancialHeroCard(
    analytics: AnalyticsSnapshot,
    onOpenAnalytics: () -> Unit
) {
    val invoicedDouble = analytics.revenueInvoicedInclGst.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val receivedDouble = analytics.paymentsReceived.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val collectionRatio = if (invoicedDouble > 0.0) (receivedDouble / invoicedDouble).toFloat().coerceIn(0f, 1f) else 0f
    val collectionPct = (collectionRatio * 100f).roundToInt()

    Surface(
        shape = MaterialTheme.shapes.large,
        shadowElevation = 4.dp,
        border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenAnalytics)
            .testTag("executive_financial_hero")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(ForestCanopy, ForestGreen, ForestActive)))
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FINANCIAL PERFORMANCE",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldShimmer,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PureWhite.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${analytics.jobsToday} Jobs Today",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Invoiced (incl GST)",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite.copy(alpha = 0.78f)
                    )
                    AutoFitHeroCurrency(
                        text = "$${analytics.revenueInvoicedInclGst}",
                        color = PureWhite
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Collection Rate",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "$collectionPct% collected",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldShimmer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { collectionRatio },
                        color = GoldAccent,
                        trackColor = PureWhite.copy(alpha = 0.18f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(PureWhite.copy(alpha = 0.14f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Payments Received",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.76f)
                        )
                        AutoFitSubCurrency(
                            text = "$${analytics.paymentsReceived}",
                            color = Color(0xFFB8EBD2)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(38.dp)
                            .background(PureWhite.copy(alpha = 0.16f))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Outstanding",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.76f)
                        )
                        AutoFitSubCurrency(
                            text = "$${analytics.outstandingBalance}",
                            color = GoldShimmer
                        )
                        if (analytics.overdueInvoices > 0) {
                            Text(
                                text = "${analytics.overdueInvoices} overdue · $${analytics.overdueBalance}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFC1BA),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoFitHeroCurrency(text: String, color: Color) {
    val baseStyle = MaterialTheme.typography.displaySmall
    var style by remember(text, baseStyle) { mutableStateOf(baseStyle) }
    Text(
        text = text,
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
        onTextLayout = { layout ->
            if (layout.hasVisualOverflow && style.fontSize > 18.sp) {
                style = style.copy(fontSize = style.fontSize * 0.9f)
            }
        }
    )
}

@Composable
private fun AutoFitSubCurrency(text: String, color: Color) {
    val baseStyle = MaterialTheme.typography.titleLarge
    var style by remember(text, baseStyle) { mutableStateOf(baseStyle) }
    Text(
        text = text,
        style = style,
        color = color,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        softWrap = false,
        onTextLayout = { layout ->
            if (layout.hasVisualOverflow && style.fontSize > 13.sp) {
                style = style.copy(fontSize = style.fontSize * 0.9f)
            }
        }
    )
}

@Composable
private fun DashboardKpiGrid(
    platformState: PlatformUiState,
    jobsSnapshot: JobsSnapshot?,
    analytics: AnalyticsSnapshot?
) {
    val user = platformState.user
    val cards = if (analytics != null && user?.can("reports.read") == true) {
        listOf(
            KpiCardData("Invoiced (incl GST)", "$${analytics.revenueInvoicedInclGst}", false),
            KpiCardData("Payments Received", "$${analytics.paymentsReceived}", false),
            KpiCardData(
                "Outstanding",
                "$${analytics.outstandingBalance}",
                analytics.overdueInvoices > 0,
                hint = if (analytics.overdueInvoices > 0) "${analytics.overdueInvoices} overdue · $${analytics.overdueBalance}" else null
            ),
            KpiCardData("Jobs Today", analytics.jobsToday.toString(), false)
        )
    } else {
        listOf(
            KpiCardData("Today", (jobsSnapshot?.todayConfirmed?.size ?: 0).toString(), false),
            KpiCardData("In Progress", (jobsSnapshot?.inProgress?.size ?: 0).toString(), false),
            KpiCardData("Upcoming", (jobsSnapshot?.upcoming?.size ?: 0).toString(), false),
            KpiCardData(
                "Sign-off Due",
                (jobsSnapshot?.awaitingSignoff?.size ?: 0).toString(),
                (jobsSnapshot?.awaitingSignoff?.isNotEmpty() == true)
            )
        )
    }

    KpiCardGrid(cards)
}

@Composable
private fun KpiCardGrid(cards: List<KpiCardData>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        cards.chunked(2).forEach { rowItems ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { card ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = if (card.highlight) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (card.highlight) GoldAccent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = card.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                minLines = 2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val baseValueStyle = MaterialTheme.typography.titleLarge
                            var valueStyle by remember(card.value, baseValueStyle) { mutableStateOf(baseValueStyle) }
                            Text(
                                text = card.value,
                                style = valueStyle,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                onTextLayout = { layout ->
                                    if (layout.hasVisualOverflow && valueStyle.fontSize > 14.sp) {
                                        valueStyle = valueStyle.copy(fontSize = valueStyle.fontSize * 0.9f)
                                    }
                                }
                            )
                            if (card.hint != null) {
                                Text(
                                    text = card.hint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OperationsOverview(operations: OperationsSnapshot, jobsSnapshot: JobsSnapshot?, onOpenDispatch: () -> Unit) {
    HfSectionCard(title = "Operations Summary") {
        KpiCardGrid(operationsTiles(operations))
        val titleOf = { id: String -> jobsSnapshot?.jobs?.firstOrNull { it.id == id }?.title?.ifBlank { null } ?: "Booking" }
        operations.crewConflicts.take(3).forEach { c ->
            Text(
                text = "• ${titleOf(c.jobA)} overlaps ${titleOf(c.jobB)} (${c.reasons.joinToString(" + ")})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.clickable(onClick = onOpenDispatch)
            )
        }
        if (operations.crewConflicts.size > 3) {
            Text(
                text = "+${operations.crewConflicts.size - 3} more conflicts on the Dispatch Board",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        operations.maintenanceDue.take(3).forEach { m ->
            Text(
                text = "• ${m.message}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun operationsTiles(o: OperationsSnapshot): List<KpiCardData> = listOf(
    KpiCardData("Confirmed Today", o.confirmedToday.toString(), false, o.tentativeToday.takeIf { it > 0 }?.let { "+$it tentative" }),
    KpiCardData("Confirmed Tomorrow", o.confirmedTomorrow.toString(), false, o.tentativeTomorrow.takeIf { it > 0 }?.let { "+$it tentative" }),
    KpiCardData("Active Jobs", o.activeJobs.toString(), false),
    KpiCardData(
        "Unassigned",
        o.unassignedBookings.toString(),
        o.unassignedBookings > 0,
        if (o.unassignedBookings > 0) "${o.unassignedCrew} need crew · ${o.unassignedTruck} need truck" else null
    ),
    KpiCardData(
        "Trucks Available",
        "${o.trucksAvailableToday} of ${o.trucksTotal}",
        false,
        "${o.trucksOnJobsToday} on jobs · ${o.trucksUnavailable} unavailable"
    ),
    KpiCardData(
        "Staff Scheduled",
        o.staffScheduledToday.toString(),
        false,
        buildList {
            add("${o.staffWorkingNow} working now")
            if (o.staffOnLeaveToday > 0) add("${o.staffOnLeaveToday} on leave")
        }.joinToString(" · ")
    ),
    KpiCardData("Crew Conflicts", o.crewConflicts.size.toString(), o.crewConflicts.isNotEmpty()),
    KpiCardData("Maintenance Due", o.maintenanceDue.size.toString(), o.maintenanceDue.isNotEmpty(), "Rego 30d · service 14d")
)

private data class KpiCardData(val label: String, val value: String, val highlight: Boolean, val hint: String? = null)

@Composable
private fun RevenueTrendChart(trends: List<MonthlyTrendPoint>) {
    val recent = trends.takeLast(6)
    val invoicedValues = recent.map { it.invoicedInclGst.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 }
    val paidValues = recent.map { it.paymentsReceived.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 }
    val peak = (invoicedValues + paidValues).maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot("Invoiced", ForestActive)
            LegendDot("Payments", GoldAccent)
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .padding(top = 6.dp)
        ) {
            val groupCount = recent.size.coerceAtLeast(1)
            val groupWidth = size.width / groupCount
            val barWidth = (groupWidth * 0.28f).coerceAtLeast(8.dp.toPx())
            val gap = (groupWidth * 0.08f).coerceAtLeast(3.dp.toPx())
            val chartH = size.height - 6.dp.toPx()

            // Subtle horizontal reference gridlines
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                val y = size.height - chartH * frac
                drawLine(
                    color = gridColor.copy(alpha = 0.55f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            for (i in recent.indices) {
                val invH = ((invoicedValues[i] / peak) * chartH).toFloat().coerceAtLeast(4f)
                val paidH = ((paidValues[i] / peak) * chartH).toFloat().coerceAtLeast(4f)
                val baseX = i * groupWidth + (groupWidth - (barWidth * 2 + gap)) / 2f

                drawRoundRect(
                    color = ForestActive,
                    topLeft = Offset(baseX, size.height - invH),
                    size = Size(barWidth, invH),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = GoldAccent,
                    topLeft = Offset(baseX + barWidth + gap, size.height - paidH),
                    size = Size(barWidth, paidH),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            recent.forEach { pt ->
                Text(
                    text = pt.month.takeLast(5),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TodayJobTimelineCard(
    job: Job,
    isLast: Boolean,
    showDateLabel: Boolean = false,
    onClick: () -> Unit
) {
    val dotColor = when (job.state) {
        JobState.IN_PROGRESS, JobState.PAUSED -> GoldAccent
        JobState.COMPLETED -> EmeraldPositive
        else -> MaterialTheme.colorScheme.primary
    }
    val startTimeText = remember(job.effectiveStart, showDateLabel) {
        val instant = job.effectiveStart
        if (instant == null) "TBC"
        else if (showDateLabel) JobFormat.day(instant.atZone(JobFormat.zone).toLocalDate())
        else JobFormat.time(instant)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left timeline rail
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(if (showDateLabel) 58.dp else 52.dp).fillMaxHeight()
        ) {
            Text(
                text = startTimeText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .padding(top = 4.dp)
                        .background(MaterialTheme.colorScheme.outline)
                )
            }
        }

        // Right booking card
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onClick)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = job.title.ifBlank { "Untitled Job" },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusBadge(
                        label = job.state.server.replace('_', ' ').uppercase(),
                        containerColor = if (job.state == JobState.IN_PROGRESS || job.state == JobState.PAUSED) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        contentColor = if (job.state == JobState.IN_PROGRESS || job.state == JobState.PAUSED) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                }

                if (!job.pickup.isNullOrBlank()) {
                    Text(
                        text = "${job.pickup} → ${job.destination ?: "TBC"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = job.truck ?: "Unassigned truck",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (job.assignees.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.People,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = job.assignees.joinToString(", "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
