package com.hfremovalsadelaide.invoices.ui.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assistant
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hfremovalsadelaide.invoices.ui.validation.FormValidators
import com.hfremovalsadelaide.invoices.data.BankReconciliationEntryRecord
import com.hfremovalsadelaide.invoices.data.CalendarApplyAction
import com.hfremovalsadelaide.invoices.data.EnquiryAttachmentRecord
import com.hfremovalsadelaide.invoices.data.EnquiryCategories
import com.hfremovalsadelaide.invoices.data.EnquiryContact
import com.hfremovalsadelaide.invoices.data.EnquiryConversationRecord
import com.hfremovalsadelaide.invoices.data.GmailEnquiryRecord
import com.hfremovalsadelaide.invoices.data.OperationsRepository
import com.hfremovalsadelaide.invoices.data.EnquiryCustomerChoice
import com.hfremovalsadelaide.invoices.data.EnquiryCustomerReview
import com.hfremovalsadelaide.invoices.data.OpenInvoiceShort
import com.hfremovalsadelaide.invoices.jobs.Job
import com.hfremovalsadelaide.invoices.ui.PlatformUiState
import com.hfremovalsadelaide.invoices.ui.PlatformViewModel
import com.hfremovalsadelaide.invoices.ui.components.EmptyStateCard
import com.hfremovalsadelaide.invoices.ui.components.HfSectionCard
import com.hfremovalsadelaide.invoices.ui.components.StatusBadge
import com.hfremovalsadelaide.invoices.ui.invoices.IdenticalPaymentReviewDialog
import com.hfremovalsadelaide.invoices.ui.theme.ForestGreen
import com.hfremovalsadelaide.invoices.ui.theme.PureWhite
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SubcontractorPortalScreen(
    state: PlatformUiState,
    vm: PlatformViewModel,
    assignedJobs: List<Job>,
    onOpenJob: (String) -> Unit,
    onRespondAssignment: (jobId: String, decision: String) -> Unit,
    onDownloadStatementPdf: (statementId: String) -> Unit,
    onDownloadDocument: (url: String, mimeType: String) -> Unit = { _, _ -> }
) {
    val userId = state.user?.id
    val ws = state.subcontractorWorkspace
    val profile = ws?.profile ?: state.subcontractors.firstOrNull { userId != null && it.staffId == userId }
    var showAvailabilityDialog by remember { mutableStateOf(false) }
    var showComplianceDialog by remember { mutableStateOf(false) }

    LaunchedEffect(userId) {
        if (userId != null) vm.loadSubcontractorWorkspace(null)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("subcontractor_portal_screen")
    ) {
        item {
            HfSectionCard(
                title = "My Compliance & Terms",
                trailing = {
                    if (userId != null) {
                        OutlinedButton(onClick = { showComplianceDialog = true }) { Text("Update Record") }
                    }
                }
            ) {
                if (profile == null) {
                    Text(
                        "No subcontractor business profile recorded yet. Contact dispatch/admin to update licence and insurance.",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text(profile.companyName.ifBlank { state.user?.name ?: "Subcontractor" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Contact: ${profile.contactName.ifBlank { state.user?.name ?: "-" }} (${profile.contactPhone.ifBlank { "-" }}) · Licence: ${profile.licenceNumber.ifBlank { "Not set" }}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Insurance: ${profile.insuranceProvider.ifBlank { "Not set" }} (${profile.insurancePolicy.ifBlank { "-" }}) · Expiry: ${profile.insuranceExpiry ?: "Not set"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (profile.insuranceExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                    if (profile.insuranceExpired) {
                        Text("Insurance has expired — upload/provide current certificate to remain eligible for dispatch.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    } else if (profile.insuranceExpiringSoon) {
                        Text("Insurance expires within 30 days.", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                    }
                    profile.paymentTermsDays?.let {
                        Text("Payment terms: Net $it days", style = MaterialTheme.typography.labelSmall)
                    }
                }
                val compRecords = ws?.compliance.orEmpty()
                if (compRecords.isNotEmpty()) {
                    Spacer(Modifier.size(4.dp))
                    compRecords.forEach { rec ->
                        Text(
                            "${rec.kind.replace('_', ' ')}: ${rec.referenceNumber.ifBlank { "-" }} · ${rec.status.uppercase()} (${rec.expiresOn ?: "No expiry"})",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (rec.status == "expired") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            HfSectionCard(
                title = "My Unavailability / Leave",
                trailing = {
                    OutlinedButton(onClick = { showAvailabilityDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Add")
                    }
                }
            ) {
                if (state.myAvailability.isEmpty()) {
                    Text("No unavailability blocks recorded.", style = MaterialTheme.typography.bodySmall)
                } else {
                    state.myAvailability.forEach { a ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${a.kind.uppercase()} · ${a.startsOn} to ${a.endsOn}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                if (a.note.isNotBlank()) Text(a.note, style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(onClick = { vm.removeOwnAvailability(a.id) }) { Text("Remove") }
                        }
                    }
                }
            }
        }

        if (ws != null) {
            item {
                HfSectionCard(title = "Assignment Offers (${ws.offers.size})") {
                    if (ws.offers.isEmpty()) {
                        Text("No open or pending offers.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        ws.offers.forEach { offer ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Job assignment offer", fontWeight = FontWeight.Bold)
                                    Text("${offer.serviceDate ?: "Date TBC"} · ${offer.confirmationStatus.replace('_', ' ')}", style = MaterialTheme.typography.bodySmall)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (offer.confirmationStatus == "pending_acceptance") {
                                            Button(
                                                onClick = { vm.respondToAssignmentOffer(offer.jobId, "accept") },
                                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                                            ) { Text("Accept Offer") }
                                        }
                                        if (offer.confirmationStatus in setOf("pending_acceptance", "worker_accepted", "confirmed")) {
                                            OutlinedButton(onClick = { vm.respondToAssignmentOffer(offer.jobId, "decline") }) { Text("Decline") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                HfSectionCard(title = "Confirmed Upcoming Jobs (${ws.upcomingJobs.size})") {
                    if (ws.upcomingJobs.isEmpty()) {
                        Text("No confirmed upcoming jobs.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        ws.upcomingJobs.forEach { job ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(job.title.ifBlank { "Confirmed Booking" }, fontWeight = FontWeight.Bold)
                                    Text("${job.serviceDate ?: "-"} · ${job.vehicleName ?: "Truck TBC"}", style = MaterialTheme.typography.bodySmall)
                                    if (!job.pickup.isNullOrBlank() || !job.destination.isNullOrBlank()) {
                                        Text("${job.pickup.orEmpty()} -> ${job.destination.orEmpty()}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (job.assignedCrew.isNotEmpty()) {
                                        Text("Crew: ${job.assignedCrew.joinToString(", ")}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(onClick = { onOpenJob(job.jobId) }) { Text("Open Job Sheet") }
                                }
                            }
                        }
                    }
                }
            }

            if (ws.workHistory.isNotEmpty()) {
                item {
                    HfSectionCard(title = "Work History (${ws.workHistory.size})") {
                        ws.workHistory.take(15).forEach { job ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(job.title.ifBlank { "Completed Job" }, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                    Text("${job.serviceDate ?: "-"} · ${job.state}", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(onClick = { onOpenJob(job.jobId) }) { Text("View") }
                            }
                        }
                    }
                }
            }

            item {
                HfSectionCard(title = "Timesheets · ${"%.1f".format(ws.approvedHours)}h Approved") {
                    if (ws.timesheets.isEmpty()) {
                        Text("No timesheets submitted yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        ws.timesheets.take(20).forEach { ts ->
                            val hrs = "%.1f".format((ts.regularMinutes + ts.overtimeMinutes) / 60.0)
                            val jobLabel = if (ts.jobAccessRevoked) "Assignment access revoked (historical pay record preserved)" else ts.jobTitle.ifBlank { "Shift" }
                            Text(
                                "${ts.workDate} · ${hrs}h · ${ts.status.uppercase()} · $jobLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ts.jobAccessRevoked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        } else {
            item {
                HfSectionCard(title = "Assigned Jobs & Confirmation (${assignedJobs.size})") {
                    if (assignedJobs.isEmpty()) {
                        Text("No active assigned jobs.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        assignedJobs.forEach { job ->
                            val myAssign = job.assignmentDetails.orEmpty().firstOrNull { it.staffId == userId }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val confirmed = myAssign?.confirmationStatus == "confirmed"
                                    Text(if (confirmed) job.title.ifBlank { "Booking" } else "Job assignment offer", fontWeight = FontWeight.Bold)
                                    val date = job.serviceDate ?: "Date TBC"
                                    Text(if (confirmed) "$date · ${job.truck ?: "Truck TBC"}" else date, style = MaterialTheme.typography.bodySmall)
                                    myAssign?.let {
                                        Text("Status: ${it.confirmationStatus.replace('_', ' ')}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (myAssign?.confirmationStatus == "confirmed") {
                                            OutlinedButton(onClick = { onOpenJob(job.id) }) { Text("Open Job Sheet") }
                                        }
                                        if (myAssign?.confirmationStatus == "pending_acceptance") {
                                            Button(
                                                onClick = { onRespondAssignment(job.id, "accept") },
                                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                                            ) { Text("Accept") }
                                        }
                                        if (myAssign?.confirmationStatus in setOf("pending_acceptance", "worker_accepted", "confirmed")) {
                                            OutlinedButton(onClick = { onRespondAssignment(job.id, "decline") }) { Text("Decline") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            val stmts = ws?.statements ?: state.timesheets?.statements.orEmpty()
            HfSectionCard(title = "My Payment Statements (${stmts.size})") {
                if (stmts.isEmpty()) {
                    Text("No payment statements issued yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    stmts.forEach { st ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${st.statementNumber} · ${st.status.uppercase()}", fontWeight = FontWeight.SemiBold)
                                Text("${st.periodStart} to ${st.periodEnd} · $${st.totalPayable}", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(onClick = { onDownloadStatementPdf(st.id) }) { Text("PDF") }
                        }
                    }
                }
            }
        }

        if (ws != null && ws.documents.isNotEmpty()) {
            item {
                HfSectionCard(title = "My Compliance Documents (${ws.documents.size})") {
                    ws.documents.forEach { d ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(d.filename, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                Text("${d.docKind} · ${d.expiresOn ?: "No expiry"}", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(onClick = { onDownloadDocument("/api/documents/ops/${d.id}", d.mimeType) }) { Text("Open") }
                        }
                    }
                }
            }
        }
    }

    if (showAvailabilityDialog) {
        AddAvailabilityDialog(
            onDismiss = { showAvailabilityDialog = false },
            onSave = { kind, startsOn, endsOn, note ->
                showAvailabilityDialog = false
                vm.saveOwnAvailability(kind, startsOn, endsOn, note)
            }
        )
    }

    if (showComplianceDialog && userId != null) {
        StaffComplianceDialog(
            staffName = state.user.name,
            records = ws?.compliance.orEmpty(),
            onDismiss = { showComplianceDialog = false },
            onSave = { kind, ref, exp, _ ->
                showComplianceDialog = false
                vm.saveCompliance(userId, kind, ref, exp, null)
            },
            allowVerify = false
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CalendarReconciliationScreen(
    state: PlatformUiState,
    vm: PlatformViewModel,
    onOpenJob: (String) -> Unit
) {
    LaunchedEffect(Unit) {
        if (state.calendarRecon == null) vm.loadCalendarReconciliation(false)
    }
    val recon = state.calendarRecon
    val canApply = state.user?.can("jobs.assign") == true

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("calendar_reconciliation_screen")
    ) {
        item {
            HfSectionCard(
                title = "Read-Only Google Calendar Audit",
                trailing = {
                    Button(
                        onClick = { vm.loadCalendarReconciliation(true) },
                        enabled = !state.calendarReviewBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                    ) { Text("Live Check") }
                }
            ) {
                Text(
                    "Compares read-only Google Calendar events with internal bookings without modifying Google Calendar or converting enquiries into bookings automatically.",
                    style = MaterialTheme.typography.bodySmall
                )
                recon?.liveError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
                if (state.calendarReviewBusy) Text("Checking Calendar reconciliation…", style = MaterialTheme.typography.bodySmall)
            }
        }

        val itemsList = recon?.discrepancies.orEmpty()
        if (itemsList.isEmpty()) {
            item {
                EmptyStateCard(
                    Icons.AutoMirrored.Rounded.EventNote,
                    "No discrepancies detected",
                    "Run Live Check to audit Google Calendar bookings against the app."
                )
            }
        } else {
            items(itemsList, key = { it.discrepancyKey }) { d ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                d.kind.replace('_', ' ').uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            StatusBadge(
                                label = d.reviewStatus.uppercase(),
                                containerColor = if (d.reviewStatus == "approved") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        if (d.matchConfidence == "review_suggestion") {
                            StatusBadge(
                                label = "Fuzzy Review Suggestion (Unconfirmed)",
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Text(d.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        if (d.resolutionNote.isNotBlank()) {
                            Text("Note: ${d.resolutionNote}", style = MaterialTheme.typography.labelSmall)
                        }
                        if (d.evidenceJson != "{}") {
                            Text(d.evidenceJson, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            d.jobId?.let { jId ->
                                OutlinedButton(onClick = { onOpenJob(jId) }) { Text("Open Booking") }
                            }
                            if (d.reviewStatus == "pending" && d.reviewVersion != null) {
                                OutlinedButton(
                                    enabled = !state.calendarReviewBusy,
                                    onClick = {
                                        vm.resolveCalendarDiscrepancy(d, "approved", "Reviewed in mobile dispatch console")
                                    }
                                ) { Text("Approve finding") }
                                if (canApply) d.applyAction?.let { action ->
                                    Button(
                                        enabled = !state.calendarReviewBusy,
                                        onClick = {
                                            vm.resolveCalendarDiscrepancy(d, "approved", "Reviewed in mobile dispatch console", action)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                                    ) {
                                        Text(when (action) {
                                            CalendarApplyAction.LINK_QUOTE -> "Approve and link quote"
                                            CalendarApplyAction.ACCEPT_TIME -> "Approve and apply Calendar time"
                                            CalendarApplyAction.ACCEPT_ADDRESSES -> "Approve and apply Calendar addresses"
                                        })
                                    }
                                }
                                OutlinedButton(
                                    enabled = !state.calendarReviewBusy,
                                    onClick = {
                                        vm.resolveCalendarDiscrepancy(d, "dismissed", "Dismissed in mobile dispatch console")
                                    }
                                ) { Text("Dismiss") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EnquiryInboxScreen(
    state: PlatformUiState,
    vm: PlatformViewModel,
    onDownloadDocument: (url: String, mimeType: String) -> Unit = { _, _ -> }
) {
    val canWrite = state.user?.can("crm.manage") == true
    val snap = state.enquiries
    val filter = state.enquiryFilter
    var showImport by remember { mutableStateOf(false) }
    var search by remember(filter.search) { mutableStateOf(filter.search) }

    Column(Modifier.fillMaxSize().testTag("enquiry_inbox_screen")) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                HfSectionCard(title = "Gmail (read-only)") {
                    val sync = snap?.sync
                    when {
                        snap == null -> Text("Loading…", style = MaterialTheme.typography.bodySmall)
                        !snap.gmailConfigured -> Text(
                            "Gmail is not connected: ${snap.configIssue ?: "not configured"}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error
                        )
                        else -> {
                            Text("Mailbox: ${sync?.mailbox.orEmpty()}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Last successful sync: ${sync?.lastSyncedAt?.let(::shortDateTime) ?: "never"}" +
                                    if (sync?.running == true) " · syncing now" else "",
                                style = MaterialTheme.typography.bodySmall
                            )
                            sync?.importAfter?.let { Text("Importing mail from $it onwards.", style = MaterialTheme.typography.labelSmall) }
                            sync?.lastError?.let { Text("Last problem: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                        }
                    }
                    Text(
                        "Emails are untrusted text. Nothing is sent to customers automatically.",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (canWrite) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { vm.syncGmailEnquiries() },
                                enabled = !state.loadingModule && snap?.gmailConfigured == true && snap.sync?.running != true,
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite),
                                modifier = Modifier.testTag("enquiry_refresh")
                            ) { Text("Refresh") }
                            OutlinedButton(onClick = { vm.verifyGmailConnection() }, enabled = !state.loadingModule && snap?.gmailConfigured == true) {
                                Text("Check connection")
                            }
                            OutlinedButton(onClick = { showImport = true }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Paste email")
                            }
                        }
                    }
                }
            }
            item {
                val summary = snap?.summary
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(selected = filter.view == "all" && filter.priority.isBlank(), onClick = {
                        vm.setEnquiryFilter(filter.copy(view = "all", priority = ""))
                    }, label = { Text("Awaiting review ${summary?.pending ?: ""}".trim()) })
                    FilterChip(selected = filter.priority == "urgent", onClick = {
                        vm.setEnquiryFilter(filter.copy(view = "all", priority = if (filter.priority == "urgent") "" else "urgent"))
                    }, label = { Text("Urgent ${summary?.urgent ?: ""}".trim()) })
                    FilterChip(selected = filter.view == "unanswered", onClick = {
                        vm.setEnquiryFilter(filter.copy(view = if (filter.view == "unanswered") "all" else "unanswered"))
                    }, label = { Text("Unanswered ${summary?.unanswered ?: ""}".trim()) }, modifier = Modifier.testTag("enquiry_filter_unanswered"))
                    FilterChip(selected = filter.view == "follow_up", onClick = {
                        vm.setEnquiryFilter(filter.copy(view = if (filter.view == "follow_up") "all" else "follow_up"))
                    }, label = { Text("Follow-ups due ${summary?.followUpDue ?: ""}".trim()) })
                }
            }
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it.take(100) },
                    label = { Text("Search name, email or text") },
                    singleLine = true,
                    trailingIcon = { TextButton(onClick = { vm.setEnquiryFilter(filter.copy(search = search)) }) { Text("Search") } },
                    modifier = Modifier.fillMaxWidth().testTag("enquiry_search")
                )
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    EnquiryCategories.LABELS.forEach { (key, label) ->
                        FilterChip(selected = filter.category == key, onClick = {
                            vm.setEnquiryFilter(filter.copy(category = if (filter.category == key) "" else key))
                        }, label = { Text(label) })
                    }
                    FilterChip(selected = filter.status.isBlank(), onClick = {
                        vm.setEnquiryFilter(filter.copy(status = if (filter.status.isBlank()) "pending_review" else ""))
                    }, label = { Text("Include reviewed") })
                }
            }
            val list = snap?.enquiries.orEmpty()
            if (list.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.MailOutline, "No email enquiries", "Nothing matches these filters.") }
            } else {
                items(list, key = { it.id }) { e ->
                    Card(
                        onClick = { vm.openEnquiry(e.id) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.testTag("enquiry_card_${e.id}")
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(e.subject.ifBlank { "(No subject)" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                PriorityBadge(e.priority)
                            }
                            Text("From: ${senderLabel(e)} · ${shortDateTime(e.receivedAt)}", style = MaterialTheme.typography.bodySmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusBadge(EnquiryCategories.label(e.category), MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                if (e.status != "pending_review") StatusBadge(e.status.replace('_', ' '), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                if (e.attachments.isNotEmpty()) Text("${e.attachments.size} attachment(s)", style = MaterialTheme.typography.labelSmall)
                                e.followUpAt?.let { Text("Follow up ${shortDateTime(it)}", style = MaterialTheme.typography.labelSmall) }
                            }
                            if (e.rawExcerpt.isNotBlank()) {
                                Text(e.rawExcerpt.take(200), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    state.enquiryConversation?.let { conversation ->
        EnquiryDetailDialog(
            conversation = conversation,
            canWrite = canWrite,
            busy = state.loadingModule,
            onDismiss = vm::closeEnquiry,
            onOpen = vm::openEnquiry,
            onReviewCustomer = { vm.closeEnquiry(); vm.reviewEnquiryCustomer(it) },
            onSetStatus = vm::setEnquiryStatus,
            onSetCategory = vm::setEnquiryCategory,
            onSetFollowUp = vm::setEnquiryFollowUp,
            onOpenAttachment = { id, attachment ->
                onDownloadDocument(OperationsRepository.attachmentPath(id, attachment), attachment.mimeType)
            }
        )
    }

    state.enquiryReview?.takeIf { canWrite }?.let { review ->
        EnquiryCustomerReviewDialog(
            review = review,
            busy = state.loadingModule,
            onDismiss = vm::dismissEnquiryReview,
            onConfirm = { vm.convertEnquiryToQuote(review.enquiryId, it) }
        )
    }

    if (showImport) {
        ImportEnquiryDialog(
            onDismiss = { showImport = false },
            onSave = { from, subject, body ->
                showImport = false
                vm.ingestEnquiry(from, subject, body)
            }
        )
    }
}

private fun senderLabel(e: GmailEnquiryRecord): String = when {
    e.senderName.isBlank() -> e.senderEmail
    e.senderEmail.isBlank() || e.senderName.equals(e.senderEmail, true) -> e.senderName
    else -> "${e.senderName} (${e.senderEmail})"
}.ifBlank { "Unknown sender" }

internal fun shortDateTime(iso: String): String = runCatching {
    java.time.OffsetDateTime.parse(iso).atZoneSameInstant(java.time.ZoneId.systemDefault())
        .format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", java.util.Locale.forLanguageTag("en-AU")))
}.getOrDefault(iso)

@Composable
private fun PriorityBadge(priority: String) {
    val urgent = priority == "urgent" || priority == "high"
    StatusBadge(
        priority,
        if (urgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
        if (urgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> "%.1f MB".format(java.util.Locale.ROOT, bytes / 1048576.0)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EnquiryDetailDialog(
    conversation: EnquiryConversationRecord,
    canWrite: Boolean,
    busy: Boolean,
    onDismiss: () -> Unit,
    onOpen: (String) -> Unit,
    onReviewCustomer: (String) -> Unit,
    onSetStatus: (String, String) -> Unit,
    onSetCategory: (String, String, String?) -> Unit,
    onSetFollowUp: (String, String?, String) -> Unit,
    onOpenAttachment: (String, EnquiryAttachmentRecord) -> Unit
) {
    val e = conversation.enquiry
    val context = LocalContext.current
    var reply by remember(e.id) { mutableStateOf(conversation.suggestedReply?.body.orEmpty()) }
    var followDate by remember(e.id) { mutableStateOf(e.followUpAt?.let { runCatching { java.time.OffsetDateTime.parse(it).toLocalDate().toString() }.getOrNull() }.orEmpty()) }
    var followNote by remember(e.id) { mutableStateOf(e.followUpNote) }
    var pickCategory by remember(e.id) { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(e.subject.ifBlank { "(No subject)" }) },
        text = {
            Column(
                Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()).testTag("enquiry_detail"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("From ${senderLabel(e)} · ${shortDateTime(e.receivedAt)}", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(EnquiryCategories.label(e.category), MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                    PriorityBadge(e.priority)
                    e.confidence?.let { Text("confidence ${(it * 100).toInt()}%" + if (e.staffCorrected) " · corrected" else "", style = MaterialTheme.typography.labelSmall) }
                }
                if (canWrite) TextButton(onClick = { pickCategory = !pickCategory }) { Text(if (pickCategory) "Hide category options" else "Correct category or priority") }
                if (pickCategory) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EnquiryCategories.LABELS.forEach { (key, label) ->
                            FilterChip(selected = e.category == key, enabled = !busy, onClick = { onSetCategory(e.id, key, null) }, label = { Text(label) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EnquiryCategories.PRIORITIES.forEach { p ->
                            FilterChip(selected = e.priority == p, enabled = !busy, onClick = { onSetCategory(e.id, e.category, p) }, label = { Text(p) })
                        }
                    }
                }
                Text("Extracted details (unverified)", fontWeight = FontWeight.SemiBold)
                val d = e.details
                listOf(
                    "Customer" to listOf(e.parsedName, e.parsedPhone).filter { it.isNotBlank() }.joinToString(" · "),
                    "Moving dates" to d.movingDates.joinToString(", "),
                    "Pickup" to e.parsedPickup,
                    "Delivery" to e.parsedDelivery,
                    "Property" to d.propertySize,
                    "Inventory" to d.inventory.joinToString(", "),
                    "Access" to d.accessRestrictions.joinToString(", "),
                    "Services" to d.requestedServices.joinToString(", ")
                ).forEach { (label, value) -> Text("$label: ${value.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall) }
                if (e.attachments.isNotEmpty()) {
                    Text("Attachments", fontWeight = FontWeight.SemiBold)
                    e.attachments.forEach { a ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${a.filename} (${formatSize(a.size)})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            if (canWrite && a.isPdf) TextButton(onClick = { onOpenAttachment(e.id, a) }) { Text("Open") }
                        }
                    }
                    if (e.attachments.any { !it.isPdf }) Text("Photos and other files open from the web workspace.", style = MaterialTheme.typography.labelSmall)
                }
                Text("Conversation (${conversation.thread.size})", fontWeight = FontWeight.SemiBold)
                conversation.thread.forEach { m ->
                    Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Column(Modifier.padding(8.dp)) {
                            Text("${senderLabel(m)} · ${shortDateTime(m.receivedAt)}", style = MaterialTheme.typography.labelSmall)
                            Text(m.rawExcerpt.take(1500), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (conversation.related.isNotEmpty()) {
                    Text("Earlier enquiries from this sender", fontWeight = FontWeight.SemiBold)
                    conversation.related.forEach { r ->
                        TextButton(onClick = { onOpen(r.id) }) { Text("${r.subject.ifBlank { "(No subject)" }} · ${shortDateTime(r.receivedAt)}") }
                    }
                }
                if (canWrite && e.status == "pending_review") {
                    conversation.suggestedReply?.let { suggestion ->
                        Text("Suggested reply (you send it yourself)", fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(value = reply, onValueChange = { reply = it }, minLines = 5, modifier = Modifier.fillMaxWidth().testTag("enquiry_reply"))
                        TextButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Enquiry reply", reply))
                        }) { Text("Copy reply") }
                        if (suggestion.missingInformation.isNotEmpty()) {
                            Text("Asks for: " + suggestion.missingInformation.joinToString("; "), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text("Follow-up reminder", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(value = followDate, onValueChange = { followDate = it.take(10) }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = followNote, onValueChange = { followNote = it.take(500) }, label = { Text("Note") })
                    val parsedDate = runCatching { LocalDate.parse(followDate) }.getOrNull()
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(enabled = !busy && parsedDate != null, onClick = {
                            val at = parsedDate!!.atTime(9, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toString()
                            onSetFollowUp(e.id, at, followNote)
                        }) { Text("Save reminder") }
                        if (e.followUpAt != null) OutlinedButton(enabled = !busy, onClick = { onSetFollowUp(e.id, null, "") }) { Text("Clear") }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onReviewCustomer(e.id) },
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                        ) { Text("Review customer & quote") }
                        OutlinedButton(enabled = !busy, onClick = { onSetStatus(e.id, "archived") }) { Text("Archive") }
                        OutlinedButton(enabled = !busy, onClick = { onSetStatus(e.id, "spam") }) { Text("Spam") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
internal fun EnquiryCustomerReviewDialog(
    review: EnquiryCustomerReview,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (EnquiryCustomerChoice) -> Unit
) {
    var selection by remember(review) { mutableStateOf<EnquiryCustomerChoice?>(null) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Confirm the customer") },
        text = {
            Column(
                Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()).selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Contact details from the email are unverified.")
                CustomerChoiceRow(
                    label = "Create a new customer",
                    details = contactDetails(review.suggestedContact, includeName = true),
                    selected = selection == EnquiryCustomerChoice.New,
                    enabled = !busy,
                    onClick = { selection = EnquiryCustomerChoice.New }
                )
                if (review.candidates.isNotEmpty()) {
                    Text("Possible existing customers", fontWeight = FontWeight.SemiBold)
                    review.candidates.forEach { candidate ->
                        val choice = EnquiryCustomerChoice.Existing(candidate.id)
                        CustomerChoiceRow(
                            label = candidate.contact.name.ifBlank { "Unnamed customer" },
                            details = contactDetails(candidate.contact),
                            selected = selection == choice,
                            enabled = !busy,
                            onClick = { selection = choice }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = selection != null && !busy, onClick = { selection?.let(onConfirm) }) {
                Text("Create Quote Draft")
            }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun contactDetails(contact: EnquiryContact, includeName: Boolean = false): String =
    listOf(if (includeName) contact.name else "", contact.email, contact.phone)
        .filter { it.isNotBlank() }.joinToString(" · ")

@Composable
private fun CustomerChoiceRow(label: String, details: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RadioButton(selected = selected, enabled = enabled, onClick = null)
        Column {
            Text(label, fontWeight = FontWeight.SemiBold)
            if (details.isNotBlank()) Text(details, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AssistantBriefingScreen(
    state: PlatformUiState,
    vm: PlatformViewModel,
    onOpenJob: (String) -> Unit
) {
    val briefing = state.assistant
    val push = briefing?.pushStatus ?: state.pushStatus

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("assistant_briefing_screen")
    ) {
        item {
            HfSectionCard(title = "Push & Alert Delivery Status") {
                val opLabel = if (push?.operational == true) "Push Verified & Operational" else "In-App & Local Polling Only"
                StatusBadge(
                    opLabel,
                    if (push?.operational == true) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                    if (push?.operational == true) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(push?.note ?: "Checking notification channel status…", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.verifyPushDelivery() }) { Text("Verify Push Delivery") }
                    if (state.user?.can("jobs.assign") == true) {
                        Button(
                            onClick = { vm.refreshNotificationsOnServer(); vm.loadAssistant() },
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                        ) { Text("Run Operational Scan") }
                    }
                }
            }
        }

        if (briefing == null) {
            item { EmptyStateCard(Icons.Rounded.Assistant, "Briefing not loaded", "Tap Run Operational Scan or refresh.") }
        } else {
            item {
                HfSectionCard(title = "Today's Operations Digest (${briefing.adelaideDate})") {
                    Text(
                        "${briefing.totalItems} item(s) · ${briefing.highPriorityCount} high priority",
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Unassigned jobs: ${briefing.unassignedUpcomingJobs} · Assignment approvals: ${briefing.pendingAssignmentApprovals} · Enquiries: ${briefing.pendingEnquiries} · Portal reviews: ${briefing.pendingPortalSubmissions}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Follow-ups: ${briefing.dueFollowUps} · Overdue invoices: ${briefing.overdueInvoices} · Pending timesheets: ${briefing.pendingTimesheets} · Expiring compliance: ${briefing.expiringSubcontractors}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            items(briefing.items, key = { it.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            val high = item.severity.equals("high", ignoreCase = true)
                            StatusBadge(
                                item.severity.uppercase(),
                                if (high) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                                if (high) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Text(item.detail, style = MaterialTheme.typography.bodySmall)
                        if (item.targetType == "job") {
                            OutlinedButton(onClick = { onOpenJob(item.targetId) }) { Text("Open Job") }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReconciliationScreen(state: PlatformUiState, vm: PlatformViewModel) {
    val rec = state.reconciliation
    val canWrite = state.user?.can("invoices.manage") == true
    val canWages = state.user?.can("wages.manage") == true
    var showAddEntry by remember { mutableStateOf(false) }
    var matchEntryId by remember(state.user?.id) { mutableStateOf<String?>(null) }
    var suggestedInvoiceId by remember(state.user?.id) { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().testTag("reconciliation_screen")) {
        if (canWrite) {
            Row(Modifier.fillMaxWidth().padding(16.dp)) {
                Button(
                    onClick = { showAddEntry = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Record Bank Entry")
                }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (rec == null) {
                item { EmptyStateCard(Icons.Rounded.AccountBalance, "No reconciliation data", "Refresh to load invoice and bank ledger.") }
            } else {
                item {
                    HfSectionCard(title = "Cash vs Invoiced Ledger (AUD)") {
                        Text(rec.policyNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MetricRow("Issued Invoiced Total", "$${rec.summary.issuedInvoicedTotal}")
                        MetricRow("Collected Cash (Payments)", "$${rec.summary.collectedCashTotal}")
                        MetricRow("Outstanding Receivables", "$${rec.summary.outstandingReceivables}")
                        MetricRow("Subcontractor Approved Payables", "$${rec.summary.subcontractorApprovedPayables}")
                        MetricRow("Subcontractor Paid Total", "$${rec.summary.subcontractorPaidTotal}")
                    }
                }
                items(rec.entries, key = { it.id }) { entry ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${entry.direction.uppercase()} · $${entry.amount}", fontWeight = FontWeight.Bold)
                                val (container, textColor) = when (entry.status) {
                                    "matched" -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                                    "unmatched" -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                StatusBadge(entry.status, container, textColor)
                            }
                            Text("${entry.occurredOn} · ${entry.counterparty.ifBlank { "Bank entry" }} · Ref: ${entry.reference.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                            if (canWrite && entry.status == "unmatched") {
                                if (entry.direction == "inbound") {
                                    val candidate = suggestInvoiceForBankEntry(entry.reference, entry.amount, rec.openInvoices) { it.number to it.balance }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        candidate?.let { inv ->
                                            Button(
                                                onClick = {
                                                    suggestedInvoiceId = inv.id
                                                    matchEntryId = entry.id
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                                            ) { Text("Match ${inv.number}") }
                                        }
                                        OutlinedButton(onClick = {
                                            suggestedInvoiceId = null
                                            matchEntryId = entry.id
                                        }) { Text("Select Invoice") }
                                        OutlinedButton(onClick = { vm.ignoreBankEntry(entry.id) }) { Text("Ignore") }
                                    }
                                } else if (canWages) {
                                    val stmt = rec.unpaidStatements.singleOrNull { amountsEqual(it.totalPayable, entry.amount) }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        stmt?.let { st ->
                                            Button(
                                                onClick = { vm.matchBankEntryToStatement(entry.id, st.id, entry.reference) },
                                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                                            ) { Text("Settle ${st.statementNumber}") }
                                        }
                                        OutlinedButton(onClick = { vm.ignoreBankEntry(entry.id) }) { Text("Ignore") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val matchEntry = rec?.entries?.firstOrNull { it.id == matchEntryId && it.status == "unmatched" }
    if (canWrite && rec != null && matchEntry != null) {
        InvoiceMatchDialog(
            entry = matchEntry,
            eligibleInvoices = rec.openInvoices.filter { coversReceipt(it.balance, matchEntry.amount) },
            suggestedInvoiceId = suggestedInvoiceId,
            onDismiss = { matchEntryId = null },
            onConfirm = {
                matchEntryId = null
                vm.matchBankEntryToInvoice(matchEntry.id, it.id)
            }
        )
    }

    state.bankMatchReview?.takeIf { canWrite }?.let { review ->
        val invoiceNumber = rec?.openInvoices?.firstOrNull { it.id == review.invoiceId }?.number
        IdenticalPaymentReviewDialog(
            title = "Match receipt" + (invoiceNumber?.let { " to $it" } ?: ""),
            message = review.message,
            busy = state.bankMatchBusy,
            error = review.error,
            onConfirm = vm::confirmBankMatchSeparatePayment,
            onCancel = vm::cancelBankMatchReview
        )
    }

    if (showAddEntry) {
        RecordBankEntryDialog(
            onDismiss = { showAddEntry = false },
            onSave = { dir, date, amt, ref, party, notes ->
                showAddEntry = false
                vm.recordBankEntry(dir, date, amt, ref, party, notes)
            }
        )
    }
}

@Composable
internal fun InvoiceMatchDialog(
    entry: BankReconciliationEntryRecord,
    eligibleInvoices: List<OpenInvoiceShort>,
    suggestedInvoiceId: String?,
    onDismiss: () -> Unit,
    onConfirm: (OpenInvoiceShort) -> Unit
) {
    var selection by remember(entry.id, suggestedInvoiceId) { mutableStateOf(suggestedInvoiceId) }
    val selected = eligibleInvoices.firstOrNull { it.id == selection }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Review invoice payment") },
        text = {
            Column(
                Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()).selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Receipt: $${entry.amount} · Ref: ${entry.reference.ifBlank { "Not provided" }}")
                if (entry.counterparty.isNotBlank()) Text("Payer: ${entry.counterparty}")
                if (eligibleInvoices.isEmpty()) Text("No open invoice can take this receipt.")
                eligibleInvoices.forEach { invoice ->
                    CustomerChoiceRow(
                        label = "${invoice.number} · ${invoice.customerName}",
                        details = "Outstanding: $${invoice.balance}",
                        selected = invoice.id == selection,
                        enabled = true,
                        onClick = { selection = invoice.id }
                    )
                }
            }
        },
        confirmButton = {
            Button(enabled = selected != null, onClick = { selected?.let(onConfirm) }) {
                Text("Confirm Match")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun DocumentCenterScreen(
    state: PlatformUiState,
    onDownloadDocument: (url: String, mimeType: String) -> Unit
) {
    var category by remember { mutableStateOf("all") }
    val docs = remember(state.documents, category) {
        if (category == "all") state.documents else state.documents.filter { it.category == category }
    }
    Column(Modifier.fillMaxSize().testTag("document_center_screen")) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("all" to "All", "invoice" to "Invoices", "quote" to "Quotes", "job_sheet" to "Job Sheets", "completion" to "Completion", "statement" to "Statements")
                .forEach { (key, label) ->
                    FilterChip(selected = category == key, onClick = { category = key }, label = { Text(label) })
                }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (docs.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.FolderOpen, "No documents in this category", "Authorized PDFs and exports appear here.") }
            } else {
                items(docs, key = { it.id }) { d ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(d.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(d.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(onClick = { onDownloadDocument(d.url, d.mimeType) }) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(if (d.mimeType == "text/csv") "CSV" else "PDF")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddAvailabilityDialog(
    onDismiss: () -> Unit,
    onSave: (kind: String, startsOn: String, endsOn: String, note: String) -> Unit
) {
    var kind by remember { mutableStateOf("unavailable") }
    var startsOn by remember { mutableStateOf(LocalDate.now().toString()) }
    var endsOn by remember { mutableStateOf(LocalDate.now().toString()) }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Unavailability") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("unavailable", "leave", "sick").forEach { k ->
                        FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k) })
                    }
                }
                OutlinedTextField(startsOn, { startsOn = it }, label = { Text("Starts on (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(endsOn, { endsOn = it }, label = { Text("Ends on (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(note, { note = it }, label = { Text("Reason / note") })
            }
        },
        confirmButton = {
            Button(onClick = { onSave(kind, startsOn.trim(), endsOn.trim(), note.trim()) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ImportEnquiryDialog(
    onDismiss: () -> Unit,
    onSave: (from: String, subject: String, body: String) -> Unit
) {
    var from by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Untrusted Email Enquiry") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(from, { from = it }, label = { Text("From (Name <email>)") }, singleLine = true)
                OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }, singleLine = true)
                OutlinedTextField(body, { body = it }, label = { Text("Email content (sanitized as untrusted text)") }, minLines = 4)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(from.trim(), subject.trim(), body) },
                enabled = from.isNotBlank() && subject.isNotBlank()
            ) { Text("Import for Review") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun RecordBankEntryDialog(
    onDismiss: () -> Unit,
    onSave: (direction: String, occurredOn: String, amount: String, reference: String, counterparty: String, notes: String) -> Unit
) {
    var direction by remember { mutableStateOf("inbound") }
    var occurredOn by remember { mutableStateOf(LocalDate.now().toString()) }
    var amount by remember { mutableStateOf("") }
    var reference by remember { mutableStateOf("") }
    var counterparty by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var attemptedSubmit by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }

    val dateError = FormValidators.validateIsoDate(occurredOn, required = true, fieldLabel = "Entry date")
    val amountError = FormValidators.validateMoneyAmount(amount, required = true, allowZero = false, fieldLabel = "Amount")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record External Bank Entry") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = direction == "inbound", onClick = { direction = "inbound" }, label = { Text("Inbound Receipt") })
                    FilterChip(selected = direction == "outbound", onClick = { direction = "outbound" }, label = { Text("Outbound Transfer") })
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
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount AUD *") },
                    isError = attemptedSubmit && amountError != null,
                    supportingText = if (attemptedSubmit && amountError != null) { { Text(amountError) } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(reference, { reference = it }, label = { Text("Bank reference") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(counterparty, { counterparty = it }, label = { Text("Customer / Subcontractor") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attemptedSubmit = true
                    if (!submitted && dateError == null && amountError == null) {
                        submitted = true
                        val normalized = FormValidators.parseStrictMoney(amount)?.toPlainString() ?: amount.trim()
                        onSave(direction, occurredOn.trim(), normalized, reference.trim(), counterparty.trim(), notes.trim())
                    }
                },
                enabled = !submitted
            ) { Text("Save Entry") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}


/**
 * Suggest an invoice for an inbound bank receipt. Only an invoice named in the bank reference,
 * or one whose balance exactly equals the receipt, is suggested; otherwise none, so staff are
 * never steered towards an unrelated invoice. A suggestion is never a confirmed payment.
 */
internal fun <T> suggestInvoiceForBankEntry(
    reference: String,
    amount: String,
    invoices: List<T>,
    numberAndBalance: (T) -> Pair<String, String>
): T? {
    val receipt = amount.trim().toBigDecimalOrNull()?.takeIf { it.signum() > 0 } ?: return null
    val referenced = invoices.filter { invoice ->
        val number = numberAndBalance(invoice).first.trim()
        number.isNotEmpty() &&
            Regex("(^|[^a-z0-9_-])${Regex.escape(number)}($|[^a-z0-9_-])", RegexOption.IGNORE_CASE)
                .containsMatchIn(reference)
    }
    if (referenced.isNotEmpty()) {
        val invoice = referenced.singleOrNull() ?: return null
        return invoice.takeIf { coversReceipt(numberAndBalance(it).second, amount) }
    }
    // An invoice-like reference with no verified match requires staff selection.
    if (Regex("(?i)\\bINV[-_][a-z0-9_-]+").containsMatchIn(reference)) return null
    return invoices.singleOrNull { invoice ->
        numberAndBalance(invoice).second.trim().toBigDecimalOrNull()?.compareTo(receipt) == 0
    }
}

private fun coversReceipt(balance: String, receipt: String): Boolean {
    val amount = receipt.trim().toBigDecimalOrNull()?.takeIf { it.signum() > 0 } ?: return false
    return balance.trim().toBigDecimalOrNull()?.let { it >= amount } == true
}

internal fun amountsEqual(a: String, b: String): Boolean {
    val x = a.trim().toBigDecimalOrNull() ?: return false
    val y = b.trim().toBigDecimalOrNull() ?: return false
    return x.compareTo(y) == 0
}
