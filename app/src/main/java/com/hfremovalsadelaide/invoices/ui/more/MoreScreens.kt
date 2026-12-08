package com.hfremovalsadelaide.invoices.ui.more

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Assistant
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.hfremovalsadelaide.invoices.auth.UserRole
import com.hfremovalsadelaide.invoices.jobs.Job
import com.hfremovalsadelaide.invoices.jobs.JobFormat
import com.hfremovalsadelaide.invoices.offline.QueueOpStatus
import com.hfremovalsadelaide.invoices.ui.MoreSection
import com.hfremovalsadelaide.invoices.ui.PlatformUiState
import com.hfremovalsadelaide.invoices.ui.PlatformViewModel
import com.hfremovalsadelaide.invoices.ui.RoleUiPolicy
import com.hfremovalsadelaide.invoices.ui.components.EmptyStateCard
import com.hfremovalsadelaide.invoices.ui.components.HfSectionCard
import com.hfremovalsadelaide.invoices.ui.components.StatusBadge
import com.hfremovalsadelaide.invoices.ui.pricing.PricingAdminScreen
import com.hfremovalsadelaide.invoices.ui.theme.ForestActive
import com.hfremovalsadelaide.invoices.ui.theme.ForestCanopy
import com.hfremovalsadelaide.invoices.ui.theme.ForestGreen
import com.hfremovalsadelaide.invoices.ui.theme.GoldAccent
import com.hfremovalsadelaide.invoices.ui.theme.GoldShimmer
import com.hfremovalsadelaide.invoices.ui.theme.PureWhite
import com.hfremovalsadelaide.invoices.ui.validation.FormValidators
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

@Composable
fun MoreRouterScreen(
    section: MoreSection,
    platformState: PlatformUiState,
    platformViewModel: PlatformViewModel,
    onSelectSection: (MoreSection) -> Unit,
    onOpenSettings: () -> Unit,
    onDownloadCsvExport: () -> Unit,
    onDownloadStatementPdf: (statementId: String) -> Unit,
    onOpenJob: (String) -> Unit,
    workspaceContent: @Composable () -> Unit,
    assignedJobs: List<Job> = emptyList(),
    onRespondAssignment: (jobId: String, decision: String) -> Unit = { _, _ -> },
    onDownloadDocument: (url: String, mimeType: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    if (section == MoreSection.WORKSPACE) {
        BackHandler { onSelectSection(MoreSection.HUB) }
        workspaceContent()
        return
    }

    if (section != MoreSection.HUB) {
        BackHandler { onSelectSection(MoreSection.HUB) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("more_screen")
    ) {
        val title = when (section) {
            MoreSection.HUB -> "Operations Hub"
            MoreSection.STAFF -> "Staff & Permissions"
            MoreSection.SUBCONTRACTOR_PORTAL -> "Subcontractor Portal"
            MoreSection.FLEET -> "Vehicles & Fleet"
            MoreSection.CALENDAR_RECON -> "Calendar Reconciliation"
            MoreSection.PRICING -> "Pricing & Service Catalogue"
            MoreSection.TIMESHEETS -> "Timesheets & Pay"
            MoreSection.RECONCILIATION -> "Payment Reconciliation"
            MoreSection.ANALYTICS -> "Reports & Analytics"
            MoreSection.DOCUMENTS -> "Document Centre"
            MoreSection.ENQUIRIES -> "Email Enquiries"
            MoreSection.ASSISTANT -> "Operations Assistant"
            MoreSection.NOTIFICATIONS -> "Notifications"
            MoreSection.OFFLINE_QUEUE -> "Offline Sync Queue"
            MoreSection.WORKSPACE -> "Workspace"
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(ForestCanopy, ForestGreen, ForestActive)))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    if (section != MoreSection.HUB) {
                        IconButton(onClick = { onSelectSection(MoreSection.HUB) }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PureWhite)
                        }
                    } else {
                        Spacer(Modifier.size(8.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
                        Text(
                            platformState.user?.let { "${it.name} · ${it.role.displayLabel}" } ?: "HF Removals Adelaide",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldShimmer
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = PureWhite)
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

        when (section) {
            MoreSection.HUB -> MoreHubGrid(platformState, onSelectSection, onOpenSettings)
            MoreSection.STAFF -> StaffScreen(platformState, platformViewModel)
            MoreSection.SUBCONTRACTOR_PORTAL -> SubcontractorPortalScreen(
                state = platformState,
                vm = platformViewModel,
                assignedJobs = assignedJobs,
                onOpenJob = onOpenJob,
                onRespondAssignment = onRespondAssignment,
                onDownloadStatementPdf = onDownloadStatementPdf,
                onDownloadDocument = onDownloadDocument
            )
            MoreSection.FLEET -> FleetScreen(platformState, platformViewModel, onDownloadDocument)
            MoreSection.CALENDAR_RECON -> CalendarReconciliationScreen(platformState, platformViewModel, onOpenJob)
            MoreSection.PRICING -> PricingAdminScreen(platformState, platformViewModel)
            MoreSection.TIMESHEETS -> TimesheetsScreen(platformState, platformViewModel, onDownloadStatementPdf)
            MoreSection.RECONCILIATION -> ReconciliationScreen(platformState, platformViewModel)
            MoreSection.ANALYTICS -> AnalyticsScreen(platformState, onDownloadCsvExport)
            MoreSection.DOCUMENTS -> DocumentCenterScreen(platformState, onDownloadDocument)
            MoreSection.ENQUIRIES -> EnquiryInboxScreen(platformState, platformViewModel, onDownloadDocument)
            MoreSection.ASSISTANT -> AssistantBriefingScreen(platformState, platformViewModel, onOpenJob)
            MoreSection.NOTIFICATIONS -> NotificationsScreen(platformState, platformViewModel, onOpenJob)
            MoreSection.OFFLINE_QUEUE -> OfflineQueueScreen(platformState, platformViewModel)
            MoreSection.WORKSPACE -> Unit
        }
    }
}

/** A count is only shown once its data has loaded, so an unloaded module never reads as a misleading zero. */
internal fun moduleCountSubtitle(count: Int?, noun: String, detail: String, loading: Boolean): String = when {
    count != null -> "$count $noun · $detail"
    loading -> "Loading… · $detail"
    else -> detail
}

private data class HubModuleItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
private fun MoreHubGrid(
    state: PlatformUiState,
    onSelectSection: (MoreSection) -> Unit,
    onOpenSettings: () -> Unit
) {
    val user = state.user

    val operationsModules = buildList {
        if (user?.role == UserRole.SUBCONTRACTOR) {
            add(
                HubModuleItem(
                    icon = Icons.Rounded.VerifiedUser,
                    title = "Subcontractor Portal",
                    subtitle = "Compliance, availability, assigned jobs & pay statements",
                    testTag = "more_subcontractor_portal",
                    onClick = { onSelectSection(MoreSection.SUBCONTRACTOR_PORTAL) }
                )
            )
        }
        if (user?.can("crm.read") == true) {
            add(
                HubModuleItem(
                    icon = Icons.Rounded.MailOutline,
                    title = "Email Enquiry Inbox",
                    subtitle = moduleCountSubtitle(
                        count = state.enquiries?.enquiries?.count { it.status == "pending_review" },
                        noun = "pending",
                        detail = "Review untrusted Gmail/email enquiries",
                        loading = state.loadingModule
                    ),
                    testTag = "more_enquiries",
                    onClick = { onSelectSection(MoreSection.ENQUIRIES) }
                )
            )
        }
        add(
            HubModuleItem(
                icon = Icons.Rounded.Assistant,
                title = "Operations Assistant & Digest",
                subtitle = moduleCountSubtitle(
                    count = state.assistant?.totalItems,
                    noun = "action items",
                    detail = state.pushStatus?.let { if (it.operational) "Push verified" else "In-app & local reminders" } ?: "Daily operational briefing",
                    loading = state.loadingModule
                ),
                testTag = "more_assistant",
                onClick = { onSelectSection(MoreSection.ASSISTANT) }
            )
        )
        if (user?.can("calendar.sync") == true) {
            add(
                HubModuleItem(
                    icon = Icons.AutoMirrored.Rounded.EventNote,
                    title = "Calendar Reconciliation",
                    subtitle = moduleCountSubtitle(
                        count = state.calendarRecon?.discrepancies?.count { it.reviewStatus == "pending" },
                        noun = "pending",
                        detail = "Read-only Google Calendar audit",
                        loading = state.loadingModule
                    ),
                    testTag = "more_calendar_recon",
                    onClick = { onSelectSection(MoreSection.CALENDAR_RECON) }
                )
            )
        }
    }

    val financeModules = buildList {
        if (user?.can("invoices.read") == true) {
            add(
                HubModuleItem(
                    icon = Icons.Rounded.AccountBalance,
                    title = "Payment Reconciliation",
                    subtitle = moduleCountSubtitle(
                        count = state.reconciliation?.summary?.let { it.unmatchedInboundCount + it.unmatchedOutboundCount },
                        noun = "unmatched",
                        detail = "Cash vs invoiced & subcontractor payouts",
                        loading = state.loadingModule
                    ),
                    testTag = "more_reconciliation",
                    onClick = { onSelectSection(MoreSection.RECONCILIATION) }
                )
            )
        }
        add(
            HubModuleItem(
                icon = Icons.Rounded.Schedule,
                title = "Timesheets & Pay Statements",
                subtitle = moduleCountSubtitle(
                    count = state.timesheets?.timesheets?.size,
                    noun = "logs",
                    detail = "Employee & subcontractor pay",
                    loading = state.loadingModule
                ),
                testTag = "more_timesheets",
                onClick = { onSelectSection(MoreSection.TIMESHEETS) }
            )
        )
        if (user?.can("reports.read") == true) {
            add(
                HubModuleItem(
                    icon = Icons.Rounded.Analytics,
                    title = "Reports, GST & CSV Export",
                    subtitle = "Revenue, collections, utilisation & repeat rate",
                    testTag = "more_analytics",
                    onClick = { onSelectSection(MoreSection.ANALYTICS) }
                )
            )
        }
        add(
            HubModuleItem(
                icon = Icons.Rounded.FolderOpen,
                title = "Document Centre",
                subtitle = moduleCountSubtitle(
                    count = state.documents.size.takeIf { state.documents.isNotEmpty() },
                    noun = "documents",
                    detail = "Job sheets, quotes, invoices, statements & CSV",
                    loading = state.loadingModule
                ),
                testTag = "more_documents",
                onClick = { onSelectSection(MoreSection.DOCUMENTS) }
            )
        )
    }

    val resourcesModules = buildList {
        if (user?.can("staff.manage") == true) {
            add(
                HubModuleItem(
                    icon = Icons.Rounded.People,
                    title = "Staff & Accounts",
                    subtitle = moduleCountSubtitle(
                        count = state.staff.size.takeIf { state.staffLoaded },
                        noun = "team members",
                        detail = "Invite, roles & revocation",
                        loading = state.loadingModule
                    ),
                    testTag = "more_staff",
                    onClick = { onSelectSection(MoreSection.STAFF) }
                )
            )
        }
        if (user?.can("fleet.read") == true) {
            add(
                HubModuleItem(
                    icon = Icons.Rounded.LocalShipping,
                    title = "Vehicles & Fleet",
                    subtitle = moduleCountSubtitle(
                        count = state.fleet?.vehicles?.size,
                        noun = "trucks",
                        detail = "Utilisation, maintenance, rego & docs",
                        loading = state.loadingModule
                    ),
                    testTag = "more_fleet",
                    onClick = { onSelectSection(MoreSection.FLEET) }
                )
            )
        }
        if (RoleUiPolicy.canViewPricingAdmin(user)) {
            add(
                HubModuleItem(
                    icon = Icons.Rounded.Tune,
                    title = "Pricing & Service Catalogue",
                    subtitle = moduleCountSubtitle(
                        count = state.serviceCatalogue.count { it.effectiveTo == null }.takeIf { state.pricingLoaded },
                        noun = "services",
                        detail = "Policies, truck rates & owner approvals",
                        loading = state.loadingModule
                    ),
                    testTag = "more_pricing",
                    onClick = { onSelectSection(MoreSection.PRICING) }
                )
            )
        }
    }

    val systemModules = listOf(
        HubModuleItem(
            icon = Icons.Rounded.Notifications,
            title = "Notifications Center",
            subtitle = "${state.unreadNotificationsCount} unread alerts",
            testTag = "more_notifications",
            onClick = { onSelectSection(MoreSection.NOTIFICATIONS) }
        ),
        HubModuleItem(
            icon = Icons.Rounded.Sync,
            title = "Offline Sync Queue",
            subtitle = "${state.pendingOfflineCount} pending · ${state.conflictOfflineCount} conflict(s)",
            testTag = "more_offline_queue",
            onClick = { onSelectSection(MoreSection.OFFLINE_QUEUE) }
        ),
        HubModuleItem(
            icon = Icons.Rounded.Language,
            title = "Classic Web Workspace",
            subtitle = "Full web console & Google Calendar connect",
            testTag = "more_workspace",
            onClick = { onSelectSection(MoreSection.WORKSPACE) }
        ),
        HubModuleItem(
            icon = Icons.Rounded.Settings,
            title = "Theme, Privacy & Account",
            subtitle = "Light / Dark theme, FLAG_SECURE privacy mode & sign-out",
            testTag = "more_settings",
            onClick = onOpenSettings
        )
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (operationsModules.isNotEmpty()) {
            item(key = "group_operations") {
                ExpandableModuleGroup(
                    title = "Operations & Dispatch",
                    modules = operationsModules
                )
            }
        }
        if (financeModules.isNotEmpty()) {
            item(key = "group_finance") {
                ExpandableModuleGroup(
                    title = "Finance, Payroll & Documents",
                    modules = financeModules
                )
            }
        }
        if (resourcesModules.isNotEmpty()) {
            item(key = "group_resources") {
                ExpandableModuleGroup(
                    title = "Team, Fleet & Pricing",
                    modules = resourcesModules
                )
            }
        }
        item(key = "group_system") {
            ExpandableModuleGroup(
                title = "Workspace & System",
                modules = systemModules
            )
        }
    }
}

@Composable
private fun ExpandableModuleGroup(
    title: String,
    modules: List<HubModuleItem>
) {
    var expanded by rememberSaveable(title) { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable { expanded = !expanded }
                .padding(vertical = 4.dp, horizontal = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(GoldAccent)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${modules.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                modules.forEach { item ->
                    MoreRowItem(
                        icon = item.icon,
                        title = item.title,
                        subtitle = item.subtitle,
                        onClick = item.onClick,
                        testTag = item.testTag
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaffScreen(state: PlatformUiState, vm: PlatformViewModel) {
    val canManage = state.user?.can("staff.manage") == true
    var showInviteDialog by remember { mutableStateOf(false) }
    var editingSubcontractor by remember { mutableStateOf<Pair<com.hfremovalsadelaide.invoices.data.StaffMember, com.hfremovalsadelaide.invoices.data.SubcontractorProfileRecord?>?>(null) }
    var complianceStaffTarget by remember { mutableStateOf<com.hfremovalsadelaide.invoices.data.StaffMember?>(null) }
    val subByStaffId = remember(state.subcontractors) { state.subcontractors.associateBy { it.staffId } }

    Column(Modifier.fillMaxSize()) {
        if (canManage) {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Button(
                    onClick = { showInviteDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Invite Staff Member")
                }
            }
        }
        state.lastInviteOrResetToken?.let { tok ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("One-time invite / reset token (share privately):", fontWeight = FontWeight.Bold)
                    Text(tok, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { vm.clearPreviews() }) { Text("Dismiss") }
                }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(state.staff, key = { it.id }) { member ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(member.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatusBadge(
                                label = if (member.active) member.role else "Revoked",
                                containerColor = if (member.active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                contentColor = if (member.active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Text("${member.email} · ${member.phone.ifBlank { "No phone" }}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${member.employmentType} · Rate: ${member.hourlyRate?.let { "$$it/hr" } ?: "Not set"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val isSub = member.employmentType == "subcontractor" || member.role == "subcontractor"
                        val subProfile = subByStaffId[member.id]
                        if (isSub && subProfile != null) {
                            Text(
                                buildString {
                                    if (subProfile.companyName.isNotBlank()) append("${subProfile.companyName} · ")
                                    append("Ins. expiry: ${subProfile.insuranceExpiry ?: "Not set"}")
                                    subProfile.paymentTermsDays?.let { append(" · Net $it d") }
                                    if (subProfile.insuranceExpired) append(" (EXPIRED)")
                                    else if (subProfile.insuranceExpiringSoon) append(" (Expiring soon)")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (subProfile.insuranceExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (canManage) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    vm.loadCompliance(member.id)
                                    complianceStaffTarget = member
                                }) {
                                    Text("Licences & Compliance")
                                }
                                if (isSub) {
                                    OutlinedButton(onClick = { editingSubcontractor = member to subProfile }) {
                                        Text("Compliance & Terms")
                                    }
                                }
                                OutlinedButton(onClick = { vm.resetStaffPassword(member.id) }) { Text("Issue Reset Token") }
                                OutlinedButton(onClick = { vm.setStaffActive(member.id, !member.active) }) {
                                    Text(if (member.active) "Revoke Access" else "Restore Access")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingSubcontractor?.let { (member, existing) ->
        SubcontractorProfileDialog(
            staffName = member.name,
            existing = existing,
            onDismiss = { editingSubcontractor = null },
            onSave = { company, contact, phone, licence, insProv, insPol, insExp, termsDays, notes ->
                editingSubcontractor = null
                vm.saveSubcontractorProfile(member.id, company, contact, phone, licence, insProv, insPol, insExp, termsDays, notes)
            }
        )
    }

    if (showInviteDialog) {
        InviteStaffDialog(
            onDismiss = { showInviteDialog = false },
            onSave = { name, email, phone, role, empType, rate ->
                showInviteDialog = false
                vm.createStaff(name, email, phone, role, empType, rate)
            }
        )
    }

    complianceStaffTarget?.let { member ->
        val memberCompliance = state.complianceRecords.filter { it.staffId == member.id }
        StaffComplianceDialog(
            staffName = member.name,
            records = memberCompliance,
            onDismiss = { complianceStaffTarget = null },
            onSave = { kind, ref, exp, verified ->
                vm.saveCompliance(member.id, kind, ref, exp, verified)
            }
        )
    }
}

@Composable
internal fun FleetScreen(
    state: PlatformUiState,
    onAddVehicle: (name: String, registration: String, vehicleClass: String, tonnes: String?) -> Unit
) = FleetScreen(
    state = state,
    vm = null,
    onDownloadDocument = { _, _ -> },
    onQuickAddVehicle = onAddVehicle
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FleetScreen(
    state: PlatformUiState,
    vm: PlatformViewModel?,
    onDownloadDocument: (url: String, mimeType: String) -> Unit,
    onQuickAddVehicle: ((name: String, registration: String, vehicleClass: String, tonnes: String?) -> Unit)? = null
) {
    val canWrite = state.user?.can("fleet.manage") == true
    val fleet = state.fleet
    var showAddVehicle by remember { mutableStateOf(false) }
    var logTarget by remember { mutableStateOf<com.hfremovalsadelaide.invoices.data.VehicleRecord?>(null) }
    var docsVehicleTarget by remember { mutableStateOf<com.hfremovalsadelaide.invoices.data.VehicleRecord?>(null) }

    Column(Modifier.fillMaxSize()) {
        if (canWrite) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { showAddVehicle = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("Add Vehicle")
                }
                OutlinedButton(onClick = { vm?.loadFleet() }) { Text("Refresh") }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().testTag("fleet_screen")
        ) {
            if (fleet != null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Text(
                            text = if (fleet.trackingConnected) "Vehicle tracking feed connected."
                            else "GPS tracking provider not connected — showing verified job & fleet log utilisation only.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
            if (fleet != null && fleet.alerts.isNotEmpty()) {
                item {
                    HfSectionCard(title = "Fleet Alerts (${fleet.alerts.size})") {
                        fleet.alerts.forEach { a ->
                            Text("• ${a.vehicleName}: ${a.message}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            if (fleet != null && fleet.overlaps.isNotEmpty()) {
                item {
                    HfSectionCard(title = "Fleet Scheduling Overlaps (${fleet.overlaps.size})") {
                        fleet.overlaps.forEach { o ->
                            Text("• ${o.vehicleName}: ${o.titles.first} / ${o.titles.second}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            if (fleet != null && fleet.utilisation.isNotEmpty()) {
                item {
                    HfSectionCard(title = "Fleet Utilisation & Costs") {
                        fleet.utilisation.forEach { u ->
                            Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${u.vehicleName} (${u.utilisationPercent}%)", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${u.scheduledJobsCount} scheduled · ${u.completedJobsCount} completed · ${u.scheduledHours}h · Fuel $${u.fuelCost} · Maint $${u.maintenanceCost} · Inspections ${u.inspectionCount}" +
                                        (u.lastInspectionOn?.let { " (last $it)" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            items(fleet?.vehicles.orEmpty(), key = { it.id }) { v ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${v.name} (${v.registration})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatusBadge(v.status, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Text("${v.vehicleClass}${v.truckCategory.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""} · ${v.capacityTonnes ?: "-"}t", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Rego: ${v.regoExpiry ?: "-"} · Service: ${v.nextServiceDate ?: "-"} · Ins: ${v.insuranceExpiry ?: "-"}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        if (v.outOfServiceReason.isNotBlank()) {
                            Text("Out of service: ${v.outOfServiceReason}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (canWrite) {
                                OutlinedButton(onClick = { logTarget = v }) {
                                    Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Add Log")
                                }
                            }
                            OutlinedButton(onClick = {
                                vm?.loadVehicleDocuments(v.id)
                                docsVehicleTarget = v
                            }) {
                                Text("Vehicle Docs")
                            }
                        }
                    }
                }
            }
            if (fleet != null && fleet.logs.isNotEmpty()) {
                item {
                    HfSectionCard(title = "Recent Maintenance, Fuel & Inspections") {
                        fleet.logs.take(12).forEach { log ->
                            val vName = fleet.vehicles.firstOrNull { it.id == log.vehicleId }?.name ?: "Truck"
                            Column(Modifier.padding(vertical = 3.dp)) {
                                Text(
                                    "$vName · ${log.kind.uppercase()} (${log.occurredOn})" +
                                        (log.inspectionPassed?.let { if (it) " · PASS" else " · FAIL" } ?: ""),
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                val detailParts = listOfNotNull(
                                    log.cost?.let { "$$it" },
                                    log.odometer?.let { "${it}km" },
                                    log.vendor.takeIf { it.isNotBlank() },
                                    log.nextDueDate?.let { "Next due $it" },
                                    log.notes.takeIf { it.isNotBlank() }
                                )
                                if (detailParts.isNotEmpty()) {
                                    Text(detailParts.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddVehicle) {
        NewVehicleDialog(
            onDismiss = { showAddVehicle = false },
            onSave = { name, rego, cls, tonnes, truckCategory, status, insExp, oosReason ->
                showAddVehicle = false
                if (vm != null) {
                    vm.saveVehicle(null, name, rego, cls, tonnes, status, null, null, "", truckCategory, insExp, oosReason)
                } else {
                    onQuickAddVehicle?.invoke(name, rego, cls, tonnes)
                }
            }
        )
    }

    logTarget?.let { v ->
        AddVehicleLogDialog(
            vehicleName = v.name,
            onDismiss = { logTarget = null },
            onSave = { kind, occurredOn, cost, odometer, vendor, notes, inspPassed, nextDue ->
                logTarget = null
                vm?.addVehicleLog(v.id, kind, occurredOn, cost, odometer, vendor, notes, inspPassed, nextDue)
            }
        )
    }

    docsVehicleTarget?.let { v ->
        val docs = state.fleetDocuments.filter { it.ownerId == v.id }
        AlertDialog(
            onDismissRequest = { docsVehicleTarget = null },
            title = { Text("${v.name} Documents") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (docs.isEmpty()) {
                        Text("No private vehicle documents uploaded for this truck.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        docs.forEach { d ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(d.filename, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                    Text("${d.docKind} · ${d.expiresOn ?: "No expiry"}", style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = { onDownloadDocument("/api/documents/ops/${d.id}", d.mimeType) }) { Text("Open") }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { docsVehicleTarget = null }) { Text("Close") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimesheetsScreen(
    state: PlatformUiState,
    vm: PlatformViewModel,
    onDownloadStatementPdf: (String) -> Unit
) {
    val tsSnap = state.timesheets
    val canApprove = state.user?.let { it.can("timesheets.approve") && it.can("wages.manage") } == true
    var showSubmitDialog by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { showSubmitDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text("Log Timesheet")
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            val statements = tsSnap?.statements.orEmpty()
            if (statements.isNotEmpty()) {
                item {
                    HfSectionCard(title = "Payment Statements") {
                        statements.forEach { st ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${st.statementNumber} · ${st.staffName}", fontWeight = FontWeight.SemiBold)
                                    Text("${st.periodStart} to ${st.periodEnd} · $${st.totalPayable}", style = MaterialTheme.typography.bodySmall)
                                }
                                OutlinedButton(onClick = { onDownloadStatementPdf(st.id) }) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("PDF")
                                }
                            }
                        }
                    }
                }
            }
            items(tsSnap?.timesheets.orEmpty(), key = { it.id }) { t ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${t.staffName} · ${t.workDate}", fontWeight = FontWeight.Bold)
                            StatusBadge(t.status, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Text(
                            "Regular: ${JobFormat.duration(t.regularMinutes)} · OT: ${JobFormat.duration(t.overtimeMinutes)} · Break: ${t.breakMinutes}m",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (canApprove && t.status == "submitted") {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { vm.approveTimesheet(t.id) }) { Text("Approve") }
                                OutlinedButton(onClick = { vm.generatePaymentStatement(t.staffId, t.workDate, t.workDate) }) {
                                    Text("Generate Statement")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSubmitDialog) {
        SubmitTimesheetDialog(
            onDismiss = { showSubmitDialog = false },
            onSave = { date, regMins, otMins, breakMins, reimb, notes ->
                showSubmitDialog = false
                vm.submitOwnTimesheet(date, regMins, otMins, breakMins, reimb, notes)
            }
        )
    }
}

@Composable
private fun AnalyticsScreen(state: PlatformUiState, onDownloadCsvExport: () -> Unit) {
    val a = state.analytics
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onDownloadCsvExport,
            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Export Financial CSV")
        }
        if (a == null) {
            EmptyStateCard(Icons.Rounded.Analytics, "No analytics loaded", "Pull from top or refresh on Dashboard.")
        } else {
            HfSectionCard(title = "Financial & GST Summary (AUD)") {
                MetricRow("Revenue Excl. GST", "$${a.revenueInvoicedExclGst}")
                MetricRow("GST Collected", "$${a.gstInvoiced}")
                MetricRow("Revenue Incl. GST", "$${a.revenueInvoicedInclGst}")
                MetricRow("Payments Received", "$${a.paymentsReceived}")
                MetricRow("Outstanding Balance", "$${a.outstandingBalance}")
                MetricRow("Overdue (${a.overdueInvoices})", "$${a.overdueBalance}")
                MetricRow("Additional Services", "$${a.additionalCharges}")
            }
            HfSectionCard(title = "Operations & CRM") {
                MetricRow("Jobs Today / This Week", "${a.jobsToday} / ${a.jobsThisWeek}")
                MetricRow("Completed Jobs", a.completedJobs.toString())
                MetricRow("Average Job Duration", JobFormat.duration(a.averageJobDurationMinutes))
                MetricRow("Total Crew Hours", "${a.crewHours} h")
                MetricRow("Repeat Customer Rate", "${(a.customerRepeatRate * 100).toInt()}%")
            }
        }
    }
}

@Composable
internal fun MetricRow(label: String, value: String) {
    val labelStyle = MaterialTheme.typography.bodyMedium
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val valueStyle = labelStyle.copy(fontWeight = FontWeight.Bold)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val valueWidth = with(density) { textMeasurer.measure(value, style = valueStyle, maxLines = 1).size.width.toDp() }
        val minLabelWidth = with(density) { (labelStyle.fontSize * 5).toDp() }
        if (maxWidth >= valueWidth + minLabelWidth + 12.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f), style = labelStyle, color = labelColor)
                Text(value, style = valueStyle, maxLines = 1, softWrap = false)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, style = labelStyle, color = labelColor)
                Text(value, Modifier.horizontalScroll(rememberScrollState()), style = valueStyle, maxLines = 1, softWrap = false)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotificationsScreen(
    state: PlatformUiState,
    vm: PlatformViewModel,
    onOpenJob: (String) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { vm.refreshNotificationsOnServer() }) {
                Text("Check for New Alerts")
            }
            if (state.unreadNotificationsCount > 0) {
                OutlinedButton(onClick = { vm.markAllNotificationsRead() }) {
                    Text("Mark All Read")
                }
            }
        }
        state.pushStatus?.let { push ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    push.note,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (state.notifications.isEmpty()) {
                item {
                    EmptyStateCard(Icons.Rounded.Notifications, "No operational alerts", "All reminders and system alerts are caught up.")
                }
            } else {
                items(state.notifications, key = { it.id }) { n ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (n.readAt == null) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.markNotificationRead(n.id)
                            val targetJobId = n.jobId ?: n.deepLink.substringAfter("jobs/", "").takeIf { it.isNotBlank() && n.deepLink.contains("jobs/") }
                            targetJobId?.let(onOpenJob)
                        }
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(n.body, style = MaterialTheme.typography.bodySmall)
                            Text(n.category.replace('_', ' '), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineQueueScreen(state: PlatformUiState, vm: PlatformViewModel) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { vm.flushOfflineQueue() },
                enabled = !state.isOffline && !state.syncBusy && state.pendingOfflineCount > 0,
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
            ) {
                Icon(Icons.Rounded.Sync, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text(if (state.syncBusy) "Syncing…" else "Sync Queued Updates")
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (state.queuedOps.isEmpty()) {
                item {
                    EmptyStateCard(Icons.Rounded.Sync, "Offline queue is empty", "Field updates recorded offline appear here with timestamps until synced.")
                }
            } else {
                items(state.queuedOps, key = { it.idempotencyKey }) { op ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(op.label, fontWeight = FontWeight.Bold)
                                StatusBadge(
                                    label = op.status.name,
                                    containerColor = if (op.status == QueueOpStatus.PENDING) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                    contentColor = if (op.status == QueueOpStatus.PENDING) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            Text("Recorded: ${op.deviceRecordedAt}", style = MaterialTheme.typography.labelSmall)
                            op.error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                            if (op.status != QueueOpStatus.PENDING) {
                                TextButton(onClick = { vm.dismissQueuedOp(op.idempotencyKey) }) { Text("Dismiss item") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InviteStaffDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("driver") }
    var empType by remember { mutableStateOf("employee") }
    var rate by remember { mutableStateOf("") }
    var attemptedSubmit by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }

    val nameError = FormValidators.validateRequired(name, "Full name")
    val emailError = FormValidators.validateEmail(email, required = true)
    val phoneError = FormValidators.validateAustralianPhone(phone, required = false)
    val rateError = FormValidators.validateMoneyAmount(rate, required = false, allowZero = false, fieldLabel = "Hourly rate")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Staff Invite") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full name *") },
                    isError = attemptedSubmit && nameError != null,
                    supportingText = if (attemptedSubmit && nameError != null) { { Text(nameError) } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Work email *") },
                    isError = attemptedSubmit && emailError != null,
                    supportingText = if (attemptedSubmit && emailError != null) { { Text(emailError) } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone") },
                    isError = attemptedSubmit && phoneError != null,
                    supportingText = if (attemptedSubmit && phoneError != null) { { Text(phoneError) } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("driver", "mover", "subcontractor", "dispatcher").forEach { r ->
                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("employee", "subcontractor").forEach { e ->
                        FilterChip(selected = empType == e, onClick = { empType = e }, label = { Text(e) })
                    }
                }
                OutlinedTextField(
                    value = rate,
                    onValueChange = { rate = it },
                    label = { Text("Hourly rate AUD (optional)") },
                    isError = attemptedSubmit && rateError != null,
                    supportingText = if (attemptedSubmit && rateError != null) { { Text(rateError) } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attemptedSubmit = true
                    if (!submitted && nameError == null && emailError == null && phoneError == null && rateError == null) {
                        submitted = true
                        val normalizedRate = rate.trim().ifBlank { null }?.let { FormValidators.parseStrictMoney(it)?.toPlainString() ?: it }
                        onSave(name.trim(), email.trim(), phone.trim(), role, empType, normalizedRate)
                    }
                },
                enabled = !submitted
            ) { Text("Create Invite") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewVehicleDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?, String, String, String?, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var rego by remember { mutableStateOf("") }
    var cls by remember { mutableStateOf("MR 12t") }
    var tonnes by remember { mutableStateOf("12") }
    var truckCategory by remember { mutableStateOf("mr_12t") }
    var status by remember { mutableStateOf("available") }
    var insuranceExpiry by remember { mutableStateOf("") }
    var outOfServiceReason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Fleet Vehicle") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Truck name (e.g. Truck 2 - Hino)") }, singleLine = true)
                OutlinedTextField(rego, { rego = it }, label = { Text("Registration plate") }, singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("small_8t" to "Small 8t", "mr_12t" to "MR 12t", "hr_16t" to "HR 16t", "three_mover" to "3-Mover").forEach { (cat, lbl) ->
                        FilterChip(
                            selected = truckCategory == cat,
                            onClick = {
                                truckCategory = cat
                                cls = lbl
                                tonnes = when (cat) {
                                    "small_8t" -> "8"
                                    "hr_16t" -> "16"
                                    else -> "12"
                                }
                            },
                            label = { Text(lbl) }
                        )
                    }
                }
                OutlinedTextField(cls, { cls = it }, label = { Text("Class (Small 8t / MR 12t / HR 16t)") }, singleLine = true)
                OutlinedTextField(tonnes, { tonnes = it }, label = { Text("Capacity tonnes") }, singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("available", "maintenance", "out_of_service").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.replace('_', ' ')) })
                    }
                }
                OutlinedTextField(insuranceExpiry, { insuranceExpiry = it }, label = { Text("Insurance expiry (YYYY-MM-DD)") }, singleLine = true)
                if (status != "available") {
                    OutlinedTextField(outOfServiceReason, { outOfServiceReason = it }, label = { Text("Maintenance / out-of-service reason") })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        rego.trim(),
                        cls.trim(),
                        tonnes.trim().ifBlank { null },
                        truckCategory,
                        status,
                        insuranceExpiry.trim().ifBlank { null },
                        outOfServiceReason.trim()
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddVehicleLogDialog(
    vehicleName: String,
    onDismiss: () -> Unit,
    onSave: (kind: String, occurredOn: String, cost: String?, odometer: Int?, vendor: String, notes: String, inspectionPassed: Boolean?, nextDueDate: String?) -> Unit
) {
    var kind by remember { mutableStateOf("service") }
    var occurredOn by remember { mutableStateOf(LocalDate.now(JobFormat.zone).toString()) }
    var cost by remember { mutableStateOf("") }
    var odometer by remember { mutableStateOf("") }
    var vendor by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var inspectionPassed by remember { mutableStateOf(true) }
    var nextDueDate by remember { mutableStateOf("") }
    var attemptedSubmit by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }

    val dateError = FormValidators.validateIsoDate(occurredOn, required = true, fieldLabel = "Log date")
    val costError = FormValidators.validateMoneyAmount(cost, required = false, allowZero = true, fieldLabel = "Cost")
    val odoError = FormValidators.validateNonNegativeInt(odometer, required = false, fieldLabel = "Odometer")
    val dueError = if (kind == "inspection" || kind == "service") {
        FormValidators.validateIsoDate(nextDueDate, required = false, fieldLabel = "Next due date")
    } else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Fleet Activity · $vehicleName") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("service", "fuel", "inspection", "rego", "repair").forEach { k ->
                        FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k) })
                    }
                }
                OutlinedTextField(
                    value = occurredOn,
                    onValueChange = { occurredOn = it },
                    label = { Text("Date (YYYY-MM-DD) *") },
                    isError = attemptedSubmit && dateError != null,
                    supportingText = if (attemptedSubmit && dateError != null) { { Text(dateError) } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it },
                    label = { Text("Cost AUD") },
                    isError = attemptedSubmit && costError != null,
                    supportingText = if (attemptedSubmit && costError != null) { { Text(costError) } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = odometer,
                    onValueChange = { odometer = it },
                    label = { Text("Odometer km") },
                    isError = attemptedSubmit && odoError != null,
                    supportingText = if (attemptedSubmit && odoError != null) { { Text(odoError) } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(vendor, { vendor = it }, label = { Text("Vendor / Workshop") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (kind == "inspection" || kind == "service") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = inspectionPassed, onClick = { inspectionPassed = true }, label = { Text("Passed") })
                        FilterChip(selected = !inspectionPassed, onClick = { inspectionPassed = false }, label = { Text("Failed / Action") })
                    }
                    OutlinedTextField(
                        value = nextDueDate,
                        onValueChange = { nextDueDate = it },
                        label = { Text("Next due date (YYYY-MM-DD)") },
                        isError = attemptedSubmit && dueError != null,
                        supportingText = if (attemptedSubmit && dueError != null) { { Text(dueError) } } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attemptedSubmit = true
                    if (!submitted && dateError == null && costError == null && odoError == null && dueError == null) {
                        submitted = true
                        val normalizedCost = cost.trim().ifBlank { null }?.let { FormValidators.parseStrictMoney(it)?.toPlainString() ?: it }
                        onSave(
                            kind,
                            occurredOn.trim(),
                            normalizedCost,
                            odometer.trim().toIntOrNull(),
                            vendor.trim(),
                            notes.trim(),
                            if (kind == "inspection") inspectionPassed else null,
                            nextDueDate.trim().ifBlank { null }
                        )
                    }
                },
                enabled = !submitted
            ) { Text("Save Log") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StaffComplianceDialog(
    staffName: String,
    records: List<com.hfremovalsadelaide.invoices.data.ComplianceRecord>,
    onDismiss: () -> Unit,
    onSave: (kind: String, referenceNumber: String, expiresOn: String?, verified: Boolean?) -> Unit,
    allowVerify: Boolean = true
) {
    var kind by remember { mutableStateOf("driver_licence") }
    var ref by remember { mutableStateOf("") }
    var expiresOn by remember { mutableStateOf("") }
    var verified by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compliance · $staffName") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                records.forEach { r ->
                    Text(
                        "${r.kind.replace('_', ' ')}: ${r.referenceNumber.ifBlank { "-" }} · ${r.status.uppercase()} (${r.expiresOn ?: "No expiry"})",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (r.status == "expired") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("driver_licence", "public_liability", "workcover", "white_card", "heavy_vehicle_licence").forEach { k ->
                        FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.replace('_', ' ')) })
                    }
                }
                OutlinedTextField(ref, { ref = it }, label = { Text("Licence / Policy number") }, singleLine = true)
                OutlinedTextField(expiresOn, { expiresOn = it }, label = { Text("Expiry (YYYY-MM-DD)") }, singleLine = true)
                if (allowVerify) {
                    FilterChip(selected = verified, onClick = { verified = !verified }, label = { Text("Mark admin verified") })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(kind, ref.trim(), expiresOn.trim().ifBlank { null }, if (allowVerify) verified else null) }) {
                Text("Save Compliance")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun SubmitTimesheetDialog(
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, Int, String, String) -> Unit
) {
    var workDate by remember { mutableStateOf(LocalDate.now(JobFormat.zone).toString()) }
    var regHours by remember { mutableStateOf("8") }
    var otHours by remember { mutableStateOf("0") }
    var breakMins by remember { mutableStateOf("30") }
    var reimb by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }
    var attemptedSubmit by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }

    val dateError = FormValidators.validateIsoDate(workDate, required = true, fieldLabel = "Work date")
    val regError = FormValidators.validateHours(regHours, required = true, allowZero = true, fieldLabel = "Regular hours")
    val otError = FormValidators.validateHours(otHours, required = false, allowZero = true, fieldLabel = "Overtime hours")
    val breakError = FormValidators.validateNonNegativeInt(breakMins, required = false, maxValue = 480, fieldLabel = "Break minutes")
    val reimbError = FormValidators.validateMoneyAmount(reimb, required = false, allowZero = true, fieldLabel = "Reimbursements")

    val regBd = regHours.trim().toBigDecimalOrNull() ?: BigDecimal.ZERO
    val otBd = otHours.trim().toBigDecimalOrNull() ?: BigDecimal.ZERO
    val zeroTotalHoursError = if (regError == null && otError == null && regBd.add(otBd).compareTo(BigDecimal.ZERO) <= 0) {
        "Enter at least some regular or overtime hours."
    } else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Submit Timesheet") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = workDate,
                    onValueChange = { workDate = it },
                    label = { Text("Date (YYYY-MM-DD) *") },
                    isError = attemptedSubmit && dateError != null,
                    supportingText = if (attemptedSubmit && dateError != null) { { Text(dateError) } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = regHours,
                    onValueChange = { regHours = it },
                    label = { Text("Regular hours *") },
                    isError = attemptedSubmit && (regError != null || zeroTotalHoursError != null),
                    supportingText = if (attemptedSubmit && (regError ?: zeroTotalHoursError) != null) {
                        { Text(regError ?: zeroTotalHoursError.orEmpty()) }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = otHours,
                    onValueChange = { otHours = it },
                    label = { Text("Overtime hours") },
                    isError = attemptedSubmit && otError != null,
                    supportingText = if (attemptedSubmit && otError != null) { { Text(otError) } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = breakMins,
                    onValueChange = { breakMins = it },
                    label = { Text("Break minutes") },
                    isError = attemptedSubmit && breakError != null,
                    supportingText = if (attemptedSubmit && breakError != null) { { Text(breakError) } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reimb,
                    onValueChange = { reimb = it },
                    label = { Text("Reimbursements AUD") },
                    isError = attemptedSubmit && reimbError != null,
                    supportingText = if (attemptedSubmit && reimbError != null) { { Text(reimbError) } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attemptedSubmit = true
                    val hasError = dateError != null || regError != null || otError != null ||
                        breakError != null || reimbError != null || zeroTotalHoursError != null
                    if (!submitted && !hasError) {
                        submitted = true
                        val sixty = BigDecimal("60")
                        val r = regBd.multiply(sixty).setScale(0, RoundingMode.HALF_UP).toInt()
                        val ot = otBd.multiply(sixty).setScale(0, RoundingMode.HALF_UP).toInt()
                        val b = breakMins.trim().toIntOrNull() ?: 0
                        val normalizedReimb = FormValidators.parseStrictMoney(reimb.ifBlank { "0" })?.toPlainString() ?: "0.00"
                        onSave(workDate.trim(), r, ot, b, normalizedReimb, notes.trim())
                    }
                },
                enabled = !submitted
            ) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SubcontractorProfileDialog(
    staffName: String,
    existing: com.hfremovalsadelaide.invoices.data.SubcontractorProfileRecord?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String?, Int?, String) -> Unit
) {
    var companyName by remember { mutableStateOf(existing?.companyName.orEmpty()) }
    var contactName by remember { mutableStateOf(existing?.contactName.orEmpty()) }
    var contactPhone by remember { mutableStateOf(existing?.contactPhone.orEmpty()) }
    var licenceNumber by remember { mutableStateOf(existing?.licenceNumber.orEmpty()) }
    var insuranceProvider by remember { mutableStateOf(existing?.insuranceProvider.orEmpty()) }
    var insurancePolicy by remember { mutableStateOf(existing?.insurancePolicy.orEmpty()) }
    var insuranceExpiry by remember { mutableStateOf(existing?.insuranceExpiry.orEmpty()) }
    var paymentTermsDays by remember { mutableStateOf(existing?.paymentTermsDays?.toString().orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Subcontractor Compliance · $staffName") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(companyName, { companyName = it }, label = { Text("Company name") }, singleLine = true)
                OutlinedTextField(contactName, { contactName = it }, label = { Text("Contact name") }, singleLine = true)
                OutlinedTextField(contactPhone, { contactPhone = it }, label = { Text("Contact phone") }, singleLine = true)
                OutlinedTextField(licenceNumber, { licenceNumber = it }, label = { Text("Licence number") }, singleLine = true)
                OutlinedTextField(insuranceProvider, { insuranceProvider = it }, label = { Text("Insurance provider") }, singleLine = true)
                OutlinedTextField(insurancePolicy, { insurancePolicy = it }, label = { Text("Insurance policy #") }, singleLine = true)
                OutlinedTextField(insuranceExpiry, { insuranceExpiry = it }, label = { Text("Insurance expiry (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(paymentTermsDays, { paymentTermsDays = it }, label = { Text("Payment terms (days 0–120)") }, singleLine = true)
                OutlinedTextField(notes, { notes = it }, label = { Text("Compliance notes") })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val terms = paymentTermsDays.trim().toIntOrNull()?.coerceIn(0, 120)
                    val exp = insuranceExpiry.trim().takeIf { Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(it) }
                    onSave(companyName, contactName, contactPhone, licenceNumber, insuranceProvider, insurancePolicy, exp, terms, notes)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
            ) { Text("Save Profile") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
