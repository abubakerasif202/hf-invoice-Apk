package com.hfremovalsadelaide.invoices.ui.jobs

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.hfremovalsadelaide.invoices.data.AllocationRecommendationsRecord
import com.hfremovalsadelaide.invoices.data.DispatchBoardSnapshot
import com.hfremovalsadelaide.invoices.data.RateCard
import com.hfremovalsadelaide.invoices.data.StaffMember
import com.hfremovalsadelaide.invoices.data.VehicleRecord
import com.hfremovalsadelaide.invoices.jobs.JobsUiState
import com.hfremovalsadelaide.invoices.jobs.JobsViewModel

/**
 * The whole Jobs tab: calendar + dispatch board, job details, inventory & QR, condition & photos, sign-off and notification settings.
 */
@Composable
fun JobsTab(
    state: JobsUiState,
    viewModel: JobsViewModel,
    onGoToSignIn: () -> Unit,
    onDownloadCompletionPdf: (jobId: String, includePhotos: Boolean) -> Unit,
    permissions: Set<String>,
    onDownloadInventoryPdf: (jobId: String) -> Unit = {},
    onDownloadJobSheetPdf: (jobId: String) -> Unit = {},
    currentStaffId: String? = null,
    currentStaffName: String = "",
    canDispatch: Boolean = false,
    availableStaff: List<StaffMember> = emptyList(),
    availableVehicles: List<VehicleRecord> = emptyList(),
    dispatchBoard: DispatchBoardSnapshot? = null,
    allocationRecs: AllocationRecommendationsRecord? = null,
    onRequestRecommendations: (String) -> Unit = {},
    rateCards: List<RateCard> = emptyList(),
    onPreviewInvoicePdf: (invoiceId: String) -> Unit = {},
    onVerifyStaffUnlock: suspend (password: String) -> String? = { null },
    requireStaffPasswordOnUnlock: Boolean = true,
    modifier: Modifier = Modifier
) {
    val jobs = state.snapshot?.jobs.orEmpty()
    val openJob = jobs.firstOrNull { it.id == state.openJobId }
    val signoffJob = jobs.firstOrNull { it.id == state.signoffJobId }
    var showNotifications by remember { mutableStateOf(false) }
    var showInventory by remember { mutableStateOf(false) }
    var showCondition by remember { mutableStateOf(false) }
    var showAssignDialog by remember { mutableStateOf(false) }
    var showRescheduleDialog by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().then(modifier)) {
        when {
            state.chargeReview != null && openJob != null -> ChargeReviewScreen(
                session = state.chargeReview,
                busy = state.busy,
                rateCards = rateCards,
                onEdit = viewModel::editChargeReview,
                onSave = viewModel::saveChargeReview,
                onPreviewPdf = onPreviewInvoicePdf,
                onClose = viewModel::dismissChargeReview,
                modifier = Modifier.fillMaxSize()
            )

            (signoffJob?.state == com.hfremovalsadelaide.invoices.jobs.JobState.AWAITING_COMPLETION || state.completionResult != null) && signoffJob != null && "jobs.signoff" in permissions -> {
                NativeCompletionWizardScreen(
                    job = signoffJob,
                    preview = state.completionPreview,
                    completionResult = state.completionResult?.takeIf { it.jobId == signoffJob.id },
                    staffWitnessName = currentStaffName,
                    busy = state.busy,
                    message = state.message,
                    onPreview = { review -> viewModel.previewCompletion(signoffJob.id, review) },
                    onCompleteOnsite = { payload -> viewModel.submitOnsiteCompletion(signoffJob.id, payload) },
                    onSubmitRemoteWitness = { review, signature -> viewModel.submitCompletionWitness(signoffJob.id, review, signature) },
                    onException = { details -> viewModel.requestCompletionException(signoffJob.id, details) },
                    onOpenConditionPhotos = { showCondition = true },
                    onDownloadCertificatePdf = { onDownloadCompletionPdf(signoffJob.id, false) },
                    onHandoverLockChanged = viewModel::setCustomerHandoverLocked,
                    onVerifyStaffUnlock = onVerifyStaffUnlock,
                    requireStaffPasswordOnUnlock = requireStaffPasswordOnUnlock,
                    onDismiss = viewModel::dismissSignoff,
                    modifier = Modifier.fillMaxSize()
                )
                if (showCondition) {
                    JobConditionSheet(
                        job = signoffJob,
                        busy = state.busy,
                        onSaveConditionReport = { viewModel.saveConditionReport(signoffJob.id, it) },
                        onUploadPhoto = { phase, caption, b64 -> viewModel.uploadPhoto(signoffJob.id, phase, caption, b64) },
                        onDismiss = { showCondition = false }
                    )
                }
            }

            signoffJob != null && "jobs.signoff" in permissions -> SignOffScreen(
                job = signoffJob,
                busy = state.busy,
                onSubmit = { name, png -> viewModel.submitSignoff(signoffJob.id, name, png) },
                onSkip = { reason -> viewModel.skipSignoff(signoffJob.id, reason) },
                onDismiss = viewModel::dismissSignoff,
                onSubmitDetailed = { name, png, chargesAck, damage, outstanding ->
                    viewModel.submitSignoff(signoffJob.id, name, png, chargesAck, damage, outstanding)
                },
                onSkipDetailed = { reason, damage, outstanding ->
                    viewModel.skipSignoff(signoffJob.id, reason, damage, outstanding)
                },
                modifier = Modifier.fillMaxSize()
            )

            openJob != null -> {
                JobDetailScreen(
                    job = openJob,
                    busy = state.busy,
                    onBack = { viewModel.openJob(null) },
                    onAct = { viewModel.act(openJob.id, it) },
                    onCorrect = { field, at, reason -> viewModel.correct(openJob.id, field, at, reason) },
                    onOpenSignoff = { viewModel.openSignoff(openJob.id) },
                    onDownloadCompletionPdf = { includePhotos -> onDownloadCompletionPdf(openJob.id, includePhotos) },
                    onCreateInvoice = { viewModel.requestInvoiceDraft(openJob.id) },
                    canDispatch = canDispatch,
                    permissions = permissions,
                    onOpenAssign = { showAssignDialog = true },
                    onOpenReschedule = { showRescheduleDialog = true },
                    onOpenInventory = {
                        viewModel.loadInventory(openJob.id)
                        showInventory = true
                    },
                    onOpenCondition = { showCondition = true },
                    onRecordCrewEvent = { name, type, ack, ackName, notes, at ->
                        viewModel.recordCrewEvent(openJob.id, name, type, ack, ackName, notes, at)
                    },
                    onStopEvent = { stopId, event -> viewModel.recordStopEvent(openJob.id, stopId, event) },
                    onSaveStops = { viewModel.saveStops(openJob.id, it) },
                    onCancelBooking = { viewModel.cancelBooking(openJob.id, it) },
                    onDownloadJobSheetPdf = { onDownloadJobSheetPdf(openJob.id) },
                    currentStaffId = currentStaffId,
                    pendingCompletionSync = openJob.id in state.pendingCompletionJobIds,
                    onRespondAssignment = { decision, note -> viewModel.respondAssignment(openJob.id, decision, note) },
                    onApproveAssignment = { staffId, assignee, decision -> viewModel.approveAssignment(openJob.id, staffId, assignee, decision) },
                    modifier = Modifier.fillMaxSize()
                )

                if (showInventory) {
                    JobInventorySheet(
                        jobId = openJob.id,
                        jobTitle = openJob.title,
                        inventory = state.inventory,
                        loading = state.inventoryLoading,
                        busy = state.busy,
                        onAddRoom = { viewModel.addRoom(openJob.id, it) },
                        onSaveItem = { viewModel.saveInventoryItem(openJob.id, it) },
                        onScanBarcode = { code, status, note -> viewModel.scanBarcode(openJob.id, code, status, note) },
                        onDownloadInventoryPdf = { onDownloadInventoryPdf(openJob.id) },
                        onDismiss = { showInventory = false }
                    )
                }

                if (showCondition) {
                    JobConditionSheet(
                        job = openJob,
                        busy = state.busy,
                        onSaveConditionReport = { viewModel.saveConditionReport(openJob.id, it) },
                        onUploadPhoto = { phase, caption, b64 -> viewModel.uploadPhoto(openJob.id, phase, caption, b64) },
                        onDismiss = { showCondition = false }
                    )
                }

                if (showAssignDialog) {
                    AssignCrewDialog(
                        job = openJob,
                        staff = availableStaff,
                        vehicles = availableVehicles,
                        otherJobs = state.snapshot?.jobs.orEmpty(),
                        recommendations = allocationRecs?.takeIf { it.jobId == openJob.id },
                        onRequestRecommendations = { onRequestRecommendations(openJob.id) },
                        onDismiss = { showAssignDialog = false },
                        onSave = { assignments, vehicleId, truck, travel, dispatch ->
                            showAssignDialog = false
                            viewModel.assignJob(openJob.id, assignments, vehicleId, truck, travel, dispatch)
                        }
                    )
                }

                if (showRescheduleDialog) {
                    RescheduleJobDialog(
                        job = openJob,
                        onDismiss = { showRescheduleDialog = false },
                        onSave = { startIso, endIso, reason ->
                            showRescheduleDialog = false
                            viewModel.rescheduleJob(openJob.id, startIso, endIso, reason)
                        }
                    )
                }
            }

            else -> JobsScreen(
                state = state,
                onSync = viewModel::syncCalendar,
                canSyncCalendar = "calendar.sync" in permissions,
                onRefresh = viewModel::load,
                onSelectView = viewModel::selectView,
                onSelectDate = viewModel::selectDate,
                onOpenJob = viewModel::openJob,
                onGoToSignIn = onGoToSignIn,
                onOpenNotifications = { showNotifications = true },
                onSearchQueryChanged = viewModel::onSearchQueryChanged,
                onStatusFilterSelected = viewModel::onStatusFilterSelected,
                canDispatch = canDispatch,
                availableStaff = availableStaff,
                availableVehicles = availableVehicles,
                onAssignJob = viewModel::assignJob,
                onRescheduleJob = viewModel::rescheduleJob,
                onDispatchFilterChanged = viewModel::setDispatchFilter,
                onSetPriority = viewModel::setPriority,
                dispatchBoard = dispatchBoard,
                allocationRecs = allocationRecs,
                onRequestRecommendations = onRequestRecommendations,
                modifier = Modifier.fillMaxSize()
            )
        }
        state.scheduleConflict?.let { prompt ->
            ScheduleConflictDialog(
                prompt = prompt,
                canOverride = "jobs.override" in permissions,
                onConfirm = viewModel::confirmScheduleOverride,
                onDismiss = viewModel::dismissScheduleConflict
            )
        }
        if (showNotifications) {
            JobNotificationSheet(
                preferences = state.preferences,
                onToggle = viewModel::setPreference,
                onDismiss = { showNotifications = false }
            )
        }
    }
}
