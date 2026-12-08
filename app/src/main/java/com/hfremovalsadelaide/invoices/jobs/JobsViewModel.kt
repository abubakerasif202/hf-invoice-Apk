package com.hfremovalsadelaide.invoices.jobs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hfremovalsadelaide.invoices.charges.ChargeReview
import com.hfremovalsadelaide.invoices.charges.ChargeReviewSession
import com.hfremovalsadelaide.invoices.charges.DraftInvoiceService
import com.hfremovalsadelaide.invoices.charges.DraftOpen
import com.hfremovalsadelaide.invoices.charges.DraftSave
import com.hfremovalsadelaide.invoices.charges.SavePhase
import com.hfremovalsadelaide.invoices.offline.OfflineOpKind
import com.hfremovalsadelaide.invoices.offline.OfflineSyncQueue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

enum class CalendarView(val label: String) {
    AGENDA("Agenda"),
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
    DISPATCH("Dispatch")
}

enum class JobStatusFilter(val label: String) {
    ALL("All"),
    CONFIRMED("Confirmed"),
    PROVISIONAL("Provisional"),
    IN_PROGRESS("Active"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled")
}

data class CompletionCertificateResult(
    val jobId: String,
    val recordId: String? = null,
    val sha256: String? = null,
    val certificateUrl: String? = null,
    val googleReviewUrl: String? = null,
    val pendingOfflineSync: Boolean = false
)

data class JobsUiState(
    val loading: Boolean = false,
    val authRequired: Boolean = false,
    val snapshot: JobsSnapshot? = null,
    val view: CalendarView = CalendarView.AGENDA,
    val selectedDate: LocalDate = LocalDate.now(ZoneId.of("Australia/Adelaide")),
    val searchQuery: String = "",
    val statusFilter: JobStatusFilter = JobStatusFilter.ALL,
    val openJobId: String? = null,
    val busy: Boolean = false,
    val signoffJobId: String? = null,
    val completionPreview: JSONObject? = null,
    val completionResult: CompletionCertificateResult? = null,
    val customerHandoverLocked: Boolean = false,
    val pendingCompletionJobIds: Set<String> = emptySet(),
    /** The completed job's charges under review before a draft invoice is saved. */
    val chargeReview: ChargeReviewSession? = null,
    val preferences: Map<NotificationCategory, Boolean> = NotificationCategory.entries.associateWith { true },
    val isFromOfflineCache: Boolean = false,
    val inventory: JobInventoryState? = null,
    val inventoryLoading: Boolean = false,
    val scheduleConflict: ScheduleConflictPrompt? = null,
    val dispatchFilter: DispatchFilter = DispatchFilter(),
    val message: String? = null
) {
    fun filteredJobs(): List<Job> {
        val raw = snapshot?.jobs.orEmpty()
        val q = searchQuery.trim().lowercase()
        return raw.filter { job ->
            val statusMatches = when (statusFilter) {
                JobStatusFilter.ALL -> !job.cancelled
                JobStatusFilter.CONFIRMED -> !job.cancelled && job.bookingStatus == BookingStatus.CONFIRMED
                JobStatusFilter.PROVISIONAL -> !job.cancelled && job.bookingStatus != BookingStatus.CONFIRMED
                JobStatusFilter.IN_PROGRESS -> !job.cancelled && (job.state == JobState.IN_PROGRESS || job.state == JobState.PAUSED)
                JobStatusFilter.COMPLETED -> !job.cancelled && job.state == JobState.COMPLETED
                JobStatusFilter.CANCELLED -> job.cancelled
            }
            val queryMatches = q.isBlank() ||
                job.title.lowercase().contains(q) ||
                (job.customerName?.lowercase()?.contains(q) == true) ||
                (job.pickup?.lowercase()?.contains(q) == true) ||
                (job.destination?.lowercase()?.contains(q) == true) ||
                (job.reference?.lowercase()?.contains(q) == true) ||
                (job.customerPhone?.contains(q) == true) ||
                (q.any { it.isDigit() } && q.all { it.isDigit() || it in " +()-" } &&
                    job.customerPhone?.filter { it.isDigit() }?.contains(q.filter { it.isDigit() }) == true) ||
                (job.serviceDate?.lowercase()?.contains(q) == true) ||
                (job.truck?.lowercase()?.contains(q) == true) ||
                job.assignees.any { it.lowercase().contains(q) }
            statusMatches && queryMatches
        }
    }
}

class JobsViewModel(
    private val gateway: JobsGateway = JobsApi,
    private val onSnapshot: (JobsSnapshot) -> Unit = {},
    private val onPreferences: (Map<NotificationCategory, Boolean>) -> Unit = {},
    private val syncQueue: OfflineSyncQueue? = null,
    private val cacheRead: () -> String? = { null },
    private val cacheWrite: (String) -> Unit = {},
    private val isNetworkAvailable: () -> Boolean = { true },
    private val scheduleOfflineSync: () -> Unit = {},
    private val onAuthorizedSnapshot: (JobsSnapshot) -> Unit = {},
    private val draftInvoices: DraftInvoiceService = DraftInvoiceService(gateway),
    private val previewCacheRead: (jobId: String) -> String? = { null },
    private val previewCacheWrite: (jobId: String, raw: String) -> Unit = { _, _ -> }
) : ViewModel() {

    private val _state = MutableStateFlow(JobsUiState())
    val state: StateFlow<JobsUiState> = _state.asStateFlow()

    fun resetAccountState() {
        viewModelScope.coroutineContext.cancelChildren()
        _state.value = JobsUiState()
    }

    fun load() {
        if (_state.value.loading) return
        viewModelScope.launch { refresh() }
    }

    private suspend fun refresh() {
        _state.update { it.copy(loading = true) }
        if (!isNetworkAvailable()) {
            val cached = JobSnapshotCodec.decode(cacheRead())
            if (cached != null) {
                _state.update {
                    it.copy(
                        loading = false,
                        authRequired = false,
                        snapshot = cached,
                        isFromOfflineCache = true
                    )
                }
                return
            }
        }
        when (val r = gateway.snapshot()) {
            is JobsResult.Success -> {
                cacheWrite(JobSnapshotCodec.encode(r.value))
                _state.update {
                    it.copy(
                        loading = false,
                        authRequired = false,
                        snapshot = r.value,
                        isFromOfflineCache = false
                    )
                }
                onAuthorizedSnapshot(r.value)
                onSnapshot(r.value)
            }
            JobsResult.AuthRequired -> _state.update { it.copy(loading = false, authRequired = true) }
            is JobsResult.Failure -> {
                val cached = JobSnapshotCodec.decode(cacheRead())
                _state.update {
                    it.copy(
                        loading = false,
                        snapshot = it.snapshot ?: cached,
                        isFromOfflineCache = (it.snapshot ?: cached) != null,
                        message = r.message
                    )
                }
            }
        }
    }

    fun refreshJobDetail(jobId: String) {
        viewModelScope.launch {
            when (val r = gateway.detail(jobId)) {
                is JobsResult.Success -> mergeJob(r.value)
                JobsResult.AuthRequired -> _state.update { it.copy(authRequired = true) }
                is JobsResult.Failure -> _state.update { it.copy(message = r.message) }
            }
        }
    }

    private fun mergeJob(updated: Job) {
        _state.update { st ->
            val snap = st.snapshot ?: return@update st
            val exists = snap.jobs.any { it.id == updated.id }
            val nextJobs = if (exists) {
                snap.jobs.map { if (it.id == updated.id) updated else it }
            } else {
                listOf(updated) + snap.jobs
            }
            st.copy(snapshot = snap.copy(jobs = nextJobs))
        }
    }

    /** Pulls the calendar (read-only) and reloads jobs. */
    fun syncCalendar() = guarded {
        when (val r = gateway.sync()) {
            is JobsResult.Failure -> _state.update { it.copy(message = r.message) }
            JobsResult.AuthRequired -> _state.update { it.copy(authRequired = true) }
            is JobsResult.Success -> Unit
        }
        refresh()
    }

    fun act(jobId: String, action: String) = guarded {
        val currentJob = _state.value.snapshot?.jobs?.firstOrNull { it.id == jobId }
        if (!isNetworkAvailable() && syncQueue != null && action in OFFLINE_SAFE_ACTIONS) {
            enqueueTimeAction(jobId, action, currentJob)
            return@guarded
        }
        when (val r = gateway.act(jobId, action)) {
            is JobsResult.Success -> {
                refresh()
                refreshJobDetail(jobId)
                if (action == "finish" || action == "service_finish") openSignoff(jobId)
            }
            is JobsResult.Failure -> {
                if (syncQueue != null && action in OFFLINE_SAFE_ACTIONS && isConnectionError(r.message)) {
                    enqueueTimeAction(jobId, action, currentJob)
                } else {
                    _state.update { it.copy(message = r.message) }
                }
            }
            JobsResult.AuthRequired -> _state.update { it.copy(authRequired = true) }
        }
    }

    private fun enqueueTimeAction(jobId: String, action: String, job: Job?) {
        syncQueue?.enqueue(
            kind = OfflineOpKind.JOB_TIME_ACTION,
            jobId = jobId,
            label = "${job?.title?.take(28).orEmpty().ifBlank { "Job" }} · $action",
            payload = JSONObject().put("action", action),
            expectedUpdatedAt = job?.updatedAt,
            assignmentEpoch = job?.assignmentEpoch
        )
        scheduleOfflineSync()
        if (action == "service_finish") {
            say("Physical finish pending synchronisation. The job is not completed.")
            return
        }
        val nextState = when (action) {
            "start", "resume" -> JobState.IN_PROGRESS
            "pause" -> JobState.PAUSED
            "finish" -> JobState.COMPLETED
            else -> job?.state
        }
        if (job != null && nextState != null) {
            val nextWait = when (action) {
                "wait_start" -> true
                "wait_end" -> false
                else -> job.waitActive
            }
            val now = Instant.now()
            val m = job.milestones ?: JobMilestones(null, null, null)
            val nextMilestones = when (action) {
                "travelling" -> m.copy(travellingAt = m.travellingAt ?: now)
                "arrived" -> m.copy(arrivedAt = m.arrivedAt ?: now)
                else -> job.milestones
            }
            mergeJob(job.copy(state = nextState, waitActive = nextWait, milestones = nextMilestones))
        }
        if (action == "finish") _state.update { it.copy(signoffJobId = jobId) }
        say("Saved offline ($action). Will sync automatically when back online.")
    }

    /** Arrival or completion at a stop. Works offline: it is queued with an idempotency key and shown immediately. */
    fun recordStopEvent(jobId: String, stopId: String, event: String) = guarded {
        val job = _state.value.snapshot?.jobs?.firstOrNull { it.id == jobId }
        if (!isNetworkAvailable() && syncQueue != null) {
            enqueueStopEvent(job, stopId, event)
            return@guarded
        }
        when (val r = gateway.stopEvent(jobId, stopId, event)) {
            is JobsResult.Success -> {
                refresh()
                refreshJobDetail(jobId)
            }
            is JobsResult.Failure -> {
                if (syncQueue != null && isConnectionError(r.message)) enqueueStopEvent(job, stopId, event)
                else _state.update { it.copy(message = r.message) }
            }
            JobsResult.AuthRequired -> _state.update { it.copy(authRequired = true) }
        }
    }

    private fun enqueueStopEvent(job: Job?, stopId: String, event: String) {
        if (job == null) return say("Open the job again before recording this stop.")
        syncQueue?.enqueue(
            kind = OfflineOpKind.STOP_EVENT,
            jobId = job.id,
            label = "${job.title.take(28).ifBlank { "Job" }} · stop $event",
            payload = JSONObject().put("stopId", stopId).put("event", event),
            assignmentEpoch = job.assignmentEpoch
        )
        scheduleOfflineSync()
        val now = Instant.now()
        mergeJob(
            job.copy(
                stops = job.stops.map { s ->
                    if (s.id != stopId) s else if (event == "arrived") s.copy(arrivedAt = s.arrivedAt ?: now) else s.copy(completedAt = s.completedAt ?: now)
                }
            )
        )
        say("Saved offline (stop $event). Will sync automatically when back online.")
    }

    fun saveStops(jobId: String, stops: List<StopDraft>) {
        MovingDay.validate(stops)?.let { return say(it) }
        guarded {
            report(gateway.saveStops(jobId, stops), "Stops saved.")
            refreshJobDetail(jobId)
        }
    }

    fun correct(jobId: String, field: String, atIso: String, reason: String) {
        if (reason.isBlank()) return say("Enter a reason to correct a recorded time.")
        guarded {
            report(
                gateway.correct(jobId, field, atIso, reason.trim()),
                "Time corrected. The original is kept in the audit history."
            )
            refreshJobDetail(jobId)
        }
    }

    fun assignJob(
        jobId: String,
        staffAssignments: List<Triple<String?, String, String>>,
        vehicleId: String?,
        truck: String?,
        travelNotes: String,
        dispatchNotes: String,
        overrideReason: String? = null
    ) = guarded {
        val result = gateway.assignJob(jobId, staffAssignments, vehicleId, truck, travelNotes.trim(), dispatchNotes.trim(), overrideReason)
        val pending = PendingScheduleAction.Assign(staffAssignments, vehicleId, truck, travelNotes, dispatchNotes)
        if (promptIfConflict(result, jobId, pending)) return@guarded
        report(result, "Crew and vehicle assignment updated.")
        refreshJobDetail(jobId)
    }

    fun rescheduleJob(jobId: String, startIso: String, endIso: String, reason: String, overrideReason: String? = null) {
        if (startIso.isBlank() || endIso.isBlank()) return say("Enter start and end times.")
        guarded {
            val result = gateway.rescheduleJob(jobId, startIso, endIso, reason.trim(), overrideReason)
            if (promptIfConflict(result, jobId, PendingScheduleAction.Reschedule(startIso, endIso, reason))) return@guarded
            report(result, "Job rescheduled in dispatch board.")
            refreshJobDetail(jobId)
        }
    }

    /** A server-detected clash is not an error message: it opens a prompt that an authorised dispatcher can override. */
    private fun promptIfConflict(result: JobsResult<String>, jobId: String, pending: PendingScheduleAction): Boolean {
        if (result !is JobsResult.Failure || result.conflicts.isEmpty()) return false
        _state.update { it.copy(scheduleConflict = ScheduleConflictPrompt(jobId, result.conflicts, pending)) }
        return true
    }

    /** Resends the refused change with the dispatcher's written reason; the server audits it and checks the permission. */
    fun confirmScheduleOverride(reason: String) {
        val prompt = _state.value.scheduleConflict ?: return
        val trimmed = reason.trim()
        if (trimmed.length < OVERRIDE_REASON_MIN) return say("Enter a reason of at least $OVERRIDE_REASON_MIN characters.")
        _state.update { it.copy(scheduleConflict = null) }
        when (val action = prompt.retry) {
            is PendingScheduleAction.Assign -> assignJob(
                prompt.jobId, action.staffAssignments, action.vehicleId, action.truck, action.travelNotes, action.dispatchNotes, trimmed
            )
            is PendingScheduleAction.Reschedule -> rescheduleJob(prompt.jobId, action.startIso, action.endIso, action.reason, trimmed)
        }
    }

    fun dismissScheduleConflict() = _state.update { it.copy(scheduleConflict = null) }

    fun setDispatchFilter(filter: DispatchFilter) = _state.update { it.copy(dispatchFilter = filter) }

    /** Cancels a booking that has not started; the server re-checks permission and state. */
    fun cancelBooking(jobId: String, reason: String) {
        val text = reason.trim()
        if (text.isEmpty()) { say("Give a reason for cancelling this booking."); return }
        if (text.length > BookingCancel.MAX_REASON) { say("Keep the cancellation reason under ${BookingCancel.MAX_REASON} characters."); return }
        guarded { report(gateway.cancelBooking(jobId, text), "Booking cancelled.") }
    }

    fun setPriority(jobId: String, priority: JobPriority) = guarded {
        report(gateway.setPriority(jobId, priority), "Priority set to ${priority.label}.")
    }

    fun respondAssignment(jobId: String, decision: String, note: String = "") = guarded {
        report(
            gateway.respondAssignment(jobId, decision, note.trim()),
            if (decision == "accept") "Response recorded; awaiting dispatcher confirmation." else "Assignment declined."
        )
        refreshJobDetail(jobId)
    }

    fun approveAssignment(jobId: String, staffId: String?, assignee: String, decision: String, note: String = "") = guarded {
        report(
            gateway.approveAssignment(jobId, staffId, assignee, decision, note.trim()),
            if (decision == "confirm") "Assignment confirmed for $assignee." else "Assignment rejected for $assignee."
        )
        refreshJobDetail(jobId)
    }

    fun recordCrewEvent(
        jobId: String,
        memberName: String,
        eventType: String,
        customerAcknowledged: Boolean,
        acknowledgmentName: String,
        notes: String,
        at: Instant? = null
    ) {
        if (memberName.isBlank()) return say("Enter the crew member's name.")
        guarded {
            report(
                gateway.recordCrewEvent(jobId, memberName.trim(), eventType, customerAcknowledged, acknowledgmentName.trim(), notes.trim(), at),
                "Crew log updated."
            )
            refreshJobDetail(jobId)
        }
    }

    fun loadInventory(jobId: String) {
        viewModelScope.launch {
            _state.update { it.copy(inventoryLoading = true) }
            when (val r = gateway.fetchInventory(jobId)) {
                is JobsResult.Success -> _state.update { it.copy(inventoryLoading = false, inventory = r.value) }
                JobsResult.AuthRequired -> _state.update { it.copy(inventoryLoading = false, authRequired = true) }
                is JobsResult.Failure -> _state.update { it.copy(inventoryLoading = false, message = r.message) }
            }
        }
    }

    fun addRoom(jobId: String, name: String) {
        if (name.isBlank()) return say("Enter a room or zone name.")
        guarded {
            when (val r = gateway.addRoom(jobId, name.trim())) {
                is JobsResult.Success -> {
                    say("Room added.")
                    loadInventory(jobId)
                }
                is JobsResult.Failure -> say(r.message)
                JobsResult.AuthRequired -> _state.update { it.copy(authRequired = true) }
            }
        }
    }

    fun saveInventoryItem(jobId: String, item: InventoryItem) {
        if (item.name.isBlank()) return say("Enter an item description.")
        guarded {
            when (val r = gateway.saveInventoryItem(jobId, item)) {
                is JobsResult.Success -> {
                    say("Inventory item saved.")
                    loadInventory(jobId)
                }
                is JobsResult.Failure -> say(r.message)
                JobsResult.AuthRequired -> _state.update { it.copy(authRequired = true) }
            }
        }
    }

    private fun assignmentEpoch(jobId: String): String? =
        _state.value.snapshot?.jobs?.firstOrNull { it.id == jobId }?.assignmentEpoch

    fun scanBarcode(jobId: String, barcode: String, status: InventoryStatus, note: String = "") {
        val code = barcode.trim()
        if (code.length < 2) return say("Enter or scan a valid barcode / QR code.")
        guarded {
            val epoch = assignmentEpoch(jobId)
            val payload = JSONObject()
                .put("barcode", code)
                .put("status", status.serverKey)
                .put("exceptionNote", note.trim())
            if (!isNetworkAvailable() && syncQueue != null) {
                syncQueue.enqueue(OfflineOpKind.INVENTORY_SCAN, jobId, "Scan $code -> ${status.label}", payload, assignmentEpoch = epoch)
                scheduleOfflineSync()
                say("Scan saved offline. Will sync when online.")
                return@guarded
            }
            when (val r = gateway.scanBarcode(jobId, code, status, note.trim())) {
                is JobsResult.Success -> {
                    say("Carton $code updated to ${status.label}.")
                    loadInventory(jobId)
                }
                is JobsResult.Failure -> {
                    if (syncQueue != null && isConnectionError(r.message)) {
                        syncQueue.enqueue(OfflineOpKind.INVENTORY_SCAN, jobId, "Scan $code -> ${status.label}", payload, assignmentEpoch = epoch)
                        scheduleOfflineSync()
                        say("Scan saved offline. Will sync when online.")
                    } else {
                        say(r.message)
                    }
                }
                JobsResult.AuthRequired -> _state.update { it.copy(authRequired = true) }
            }
        }
    }

    fun saveConditionReport(jobId: String, report: ConditionReportItem) = guarded {
        val epoch = assignmentEpoch(jobId)
        val payload = JSONObject()
            .put("phase", report.phase)
            .put("accessConditions", report.accessConditions)
            .put("existingDamage", report.existingDamage)
            .put("delaysOrIssues", report.delaysOrIssues)
            .put("additionalServices", report.additionalServices)
            .put("checklist", JSONObject().apply { report.checklist.forEach { (k, v) -> put(k, v) } })
            .put("customerAcknowledged", report.customerAcknowledged)
            .put("acknowledgmentName", report.acknowledgmentName)
            .put("notes", report.notes)
        if (!isNetworkAvailable() && syncQueue != null) {
            syncQueue.enqueue(OfflineOpKind.CONDITION_REPORT, jobId, "${report.phase} condition report", payload, assignmentEpoch = epoch)
            scheduleOfflineSync()
            say("Condition report saved offline. Will sync automatically.")
            return@guarded
        }
        when (val r = gateway.saveConditionReport(jobId, report)) {
            is JobsResult.Success -> {
                say("Condition report (${report.phase}) saved.")
                refreshJobDetail(jobId)
            }
            is JobsResult.Failure -> {
                if (syncQueue != null && isConnectionError(r.message)) {
                    syncQueue.enqueue(OfflineOpKind.CONDITION_REPORT, jobId, "${report.phase} condition report", payload, assignmentEpoch = epoch)
                    scheduleOfflineSync()
                    say("Condition report saved offline. Will sync automatically.")
                } else {
                    say(r.message)
                }
            }
            JobsResult.AuthRequired -> _state.update { it.copy(authRequired = true) }
        }
    }

    fun uploadPhoto(jobId: String, phase: String, caption: String, imageBase64: String, inventoryItemId: String? = null) = guarded {
        val idempotencyKey = UUID.randomUUID().toString()
        val epoch = assignmentEpoch(jobId)
        val payload = JSONObject()
            .put("phase", phase)
            .put("inventoryItemId", inventoryItemId ?: JSONObject.NULL)
            .put("caption", caption.trim())
            .put("imageBase64", imageBase64)
        if (!isNetworkAvailable() && syncQueue != null) {
            syncQueue.enqueue(OfflineOpKind.JOB_PHOTO, jobId, "Photo ($phase)", payload, idempotencyKey = idempotencyKey, assignmentEpoch = epoch)
            scheduleOfflineSync()
            say("Photo queued offline. Will upload when connected.")
            return@guarded
        }
        when (val r = gateway.uploadPhoto(jobId, phase, caption.trim(), imageBase64, inventoryItemId, idempotencyKey)) {
            is JobsResult.Success -> {
                say("Photo attached securely.")
                refreshJobDetail(jobId)
            }
            is JobsResult.Failure -> {
                if (syncQueue != null && isConnectionError(r.message)) {
                    syncQueue.enqueue(OfflineOpKind.JOB_PHOTO, jobId, "Photo ($phase)", payload, idempotencyKey = idempotencyKey, assignmentEpoch = epoch)
                    scheduleOfflineSync()
                    say("Photo queued offline. Will upload when connected.")
                } else {
                    say(r.message)
                }
            }
            JobsResult.AuthRequired -> _state.update { it.copy(authRequired = true) }
        }
    }

    fun submitSignoff(
        jobId: String,
        name: String,
        pngBase64: String,
        chargesAcknowledged: Boolean = false,
        damageNotes: String = "",
        outstandingItems: String = ""
    ) {
        if (name.isBlank()) return say("Enter the customer's name.")
        if (pngBase64.isBlank()) return say("The customer must sign in the box first.")
        guarded {
            val r = gateway.signoff(
                jobId,
                name.trim(),
                pngBase64,
                chargesAcknowledged = chargesAcknowledged,
                damageNotes = damageNotes.trim(),
                outstandingItems = outstandingItems.trim()
            )
            if (r is JobsResult.Success) _state.update { it.copy(signoffJobId = null) }
            report(r, "Sign-off saved.")
        }
    }

    fun skipSignoff(
        jobId: String,
        reason: String,
        damageNotes: String = "",
        outstandingItems: String = ""
    ) = guarded {
        val r = gateway.skipSignoff(jobId, reason.trim(), damageNotes.trim(), outstandingItems.trim())
        if (r is JobsResult.Success) _state.update { it.copy(signoffJobId = null) }
        report(r, "Sign-off skipped. The job is completed but not customer-signed.")
    }

    fun openSignoff(jobId: String) {
        val cachedPreview = previewCacheRead(jobId)?.let { raw -> runCatching { JSONObject(raw) }.getOrNull() }
        _state.update {
            it.copy(
                signoffJobId = jobId,
                completionPreview = cachedPreview,
                completionResult = null,
                customerHandoverLocked = false,
                pendingCompletionJobIds = syncQueue?.pendingCompletionJobIds().orEmpty()
            )
        }
    }

    fun dismissSignoff() = _state.update {
        it.copy(
            signoffJobId = null,
            completionPreview = null,
            completionResult = null,
            customerHandoverLocked = false,
            pendingCompletionJobIds = syncQueue?.pendingCompletionJobIds().orEmpty()
        )
    }

    fun clearCompletionPreview() = _state.update { it.copy(completionPreview = null) }

    fun setCustomerHandoverLocked(locked: Boolean) = _state.update {
        it.copy(customerHandoverLocked = locked)
    }

    fun refreshPendingCompletionState() = _state.update {
        it.copy(pendingCompletionJobIds = syncQueue?.pendingCompletionJobIds().orEmpty())
    }

    fun previewCompletion(jobId: String, review: JSONObject) = guarded {
        if (!isNetworkAvailable()) {
            val cached = previewCacheRead(jobId)?.let { raw -> runCatching { JSONObject(raw) }.getOrNull() }
            if (cached != null) {
                _state.update { it.copy(completionPreview = cached) }
                say("Offline mode: displaying last verified charge snapshot for customer review.")
                return@guarded
            }
        }
        when (val result = gateway.completionReview(jobId, "preview", review)) {
            is JobsResult.Success -> {
                previewCacheWrite(jobId, result.value.toString())
                _state.update { it.copy(completionPreview = result.value) }
            }
            is JobsResult.Failure -> {
                val cached = if (isConnectionError(result.message)) {
                    previewCacheRead(jobId)?.let { raw -> runCatching { JSONObject(raw) }.getOrNull() }
                } else null
                if (cached != null) {
                    _state.update { it.copy(completionPreview = cached) }
                    say("Connection unavailable: using last verified charge snapshot for offline handover.")
                } else {
                    say(result.message)
                }
            }
            JobsResult.AuthRequired -> _state.update { it.copy(authRequired = true) }
        }
    }

    fun submitOnsiteCompletion(jobId: String, payload: JSONObject) = guarded {
        val requestId = payload.optString("requestId").ifBlank {
            UUID.randomUUID().toString().also { payload.put("requestId", it) }
        }
        val queue = syncQueue
        fun queueHandover() {
            val job = _state.value.snapshot?.jobs?.firstOrNull { it.id == jobId }
            requireNotNull(queue).enqueue(
                kind = OfflineOpKind.COMPLETION_HANDOVER,
                jobId = jobId,
                label = "${job?.title?.take(24).orEmpty().ifBlank { "Job" }} · Customer handover",
                payload = JSONObject(payload.toString()),
                idempotencyKey = requestId,
                assignmentEpoch = job?.assignmentEpoch
            )
            scheduleOfflineSync()
            _state.update {
                it.copy(
                    completionResult = CompletionCertificateResult(
                        jobId = jobId,
                        pendingOfflineSync = true
                    ),
                    pendingCompletionJobIds = queue.pendingCompletionJobIds()
                )
            }
            say("Pending Synchronisation: signed handover encrypted locally. Job will mark completed after server verification.")
        }
        if (queue != null && !isNetworkAvailable()) {
            queueHandover()
            return@guarded
        }
        when (val result = gateway.completionReview(jobId, "complete_onsite", payload)) {
            is JobsResult.Success -> {
                val data = result.value
                val cert = CompletionCertificateResult(
                    jobId = jobId,
                    recordId = data.optString("id").takeIf { it.isNotBlank() },
                    sha256 = data.optString("sha256").takeIf { it.isNotBlank() },
                    certificateUrl = data.optString("certificateUrl").takeIf { it.isNotBlank() },
                    googleReviewUrl = data.optString("googleReviewUrl").takeIf { it.isNotBlank() && it != "null" },
                    pendingOfflineSync = false
                )
                _state.update {
                    it.copy(
                        completionResult = cert,
                        pendingCompletionJobIds = syncQueue?.pendingCompletionJobIds().orEmpty()
                    )
                }
                refresh()
                refreshJobDetail(jobId)
                say("Job completed and signed certificate verified.")
            }
            is JobsResult.Failure -> {
                if (queue != null && isConnectionError(result.message)) {
                    queueHandover()
                } else {
                    say(result.message)
                }
            }
            JobsResult.AuthRequired -> _state.update { it.copy(authRequired = true) }
        }
    }

    fun submitCompletionWitness(jobId: String, review: JSONObject, signature: String) = guarded {
        val hash = _state.value.completionPreview?.optString("hash").orEmpty()
        if (hash.isBlank()) return@guarded
        val requestId = UUID.randomUUID().toString()
        val payload = JSONObject().put("review", review).put("reviewHash", hash)
            .put("staffSignature", signature).put("requestId", requestId)
        val queue = syncQueue
        fun queueWitness() {
            val job = _state.value.snapshot?.jobs?.firstOrNull { it.id == jobId }
            requireNotNull(queue).enqueue(
                kind = OfflineOpKind.COMPLETION_WITNESS,
                jobId = jobId,
                label = "Completion witness",
                payload = payload,
                idempotencyKey = requestId,
                assignmentEpoch = job?.assignmentEpoch
            )
            scheduleOfflineSync()
            dismissSignoff()
            say("Witness signature pending synchronisation. Customer sign-off and job completion remain pending.")
        }
        if (queue != null && !isNetworkAvailable()) {
            queueWitness()
            return@guarded
        }
        when (val result = gateway.completionReview(jobId, "submit", payload)) {
            is JobsResult.Success -> {
                dismissSignoff()
                say("Witness signature saved. Ask the customer to review and sign using their secure job link.")
            }
            is JobsResult.Failure -> {
                if (queue != null && isConnectionError(result.message)) queueWitness() else say(result.message)
            }
            JobsResult.AuthRequired -> _state.update { it.copy(authRequired = true) }
        }
    }

    fun requestCompletionException(jobId: String, details: JSONObject) = guarded {
        when (val result = gateway.completionException(jobId, details)) {
            is JobsResult.Success -> {
                dismissSignoff()
                refresh()
                refreshJobDetail(jobId)
                say("Completion exception is awaiting management approval.")
            }
            is JobsResult.Failure -> say(result.message)
            JobsResult.AuthRequired -> _state.update { it.copy(authRequired = true) }
        }
    }

    /**
     * Opens the charge review for a completed job. The server is checked first: a draft already saved for the job
     * is reopened with its breakdown, and a job that is already invoiced is refused rather than drafted twice.
     */
    fun requestInvoiceDraft(jobId: String) = guarded {
        val reference = _state.value.snapshot?.jobs?.firstOrNull { it.id == jobId }?.reference
        when (val opened = draftInvoices.open(jobId, reference)) {
            is DraftOpen.Ready -> _state.update { it.copy(chargeReview = opened.session) }
            is DraftOpen.Blocked -> say(opened.message)
            is DraftOpen.Failed -> say(opened.message)
            DraftOpen.AuthRequired -> _state.update { it.copy(authRequired = true) }
        }
    }

    /** Applies an edit to the review. Edits are locked while a save is running or its outcome is unknown. */
    fun editChargeReview(edit: (ChargeReview) -> ChargeReview) = _state.update { s ->
        val session = s.chargeReview ?: return@update s
        if (session.phase == SavePhase.SAVING || session.phase == SavePhase.UNKNOWN) return@update s
        val review = edit(session.review)
        if (review == session.review) return@update s
        s.copy(chargeReview = session.copy(review = review, unsavedChanges = true, error = null, notice = null, discrepancy = null))
    }

    /** Saves a DRAFT only. Invoices are never issued or sent from here, and a retry never creates a second draft. */
    fun saveChargeReview() {
        val session = _state.value.chargeReview ?: return
        if (session.phase == SavePhase.SAVING) return
        guarded {
            _state.update { it.copy(chargeReview = session.copy(phase = SavePhase.SAVING, error = null)) }
            val outcome = draftInvoices.save(session)
            val next = when (outcome) {
                is DraftSave.Saved -> outcome.session.copy(error = null, unsavedChanges = false)
                is DraftSave.Rejected -> outcome.session.copy(error = outcome.message)
                is DraftSave.NotSaved -> outcome.session.copy(error = outcome.message)
                is DraftSave.Unknown -> outcome.session.copy(error = outcome.message)
                is DraftSave.AuthRequired -> outcome.session
            }
            _state.update {
                it.copy(chargeReview = it.chargeReview?.let { next }, authRequired = it.authRequired || outcome is DraftSave.AuthRequired)
            }
            if (outcome is DraftSave.Saved) refresh()
        }
    }

    fun dismissChargeReview() = _state.update {
        if (it.chargeReview?.phase == SavePhase.SAVING) it else it.copy(chargeReview = null)
    }

    fun loadPreferences() {
        viewModelScope.launch {
            (gateway.notificationPreferences() as? JobsResult.Success)?.let { r ->
                _state.update { it.copy(preferences = r.value) }
                onPreferences(r.value)
            }
        }
    }

    fun setPreference(category: NotificationCategory, enabled: Boolean) {
        val next = _state.value.preferences + (category to enabled)
        _state.update { it.copy(preferences = next) }
        onPreferences(next)
        viewModelScope.launch { gateway.savePreferences(next) }
        _state.value.takeUnless { it.isFromOfflineCache }?.snapshot?.let(onSnapshot)
    }

    fun selectView(view: CalendarView) = _state.update { it.copy(view = view) }
    fun selectDate(date: LocalDate) = _state.update { it.copy(selectedDate = date) }
    fun onSearchQueryChanged(query: String) = _state.update { it.copy(searchQuery = query) }
    fun onStatusFilterSelected(filter: JobStatusFilter) = _state.update { it.copy(statusFilter = filter) }
    fun openJob(id: String?) {
        _state.update { it.copy(openJobId = id, inventory = if (id == null) null else it.inventory) }
        if (id != null) {
            refreshJobDetail(id)
        }
    }

    fun messageShown() = _state.update { it.copy(message = null) }

    private fun say(text: String) = _state.update { it.copy(message = text) }

    private fun isConnectionError(message: String): Boolean =
        message.contains("connection", ignoreCase = true) ||
            message.contains("network", ignoreCase = true) ||
            message.contains("timed out", ignoreCase = true)

    private suspend fun report(r: JobsResult<String>, ok: String) {
        when (r) {
            is JobsResult.Success -> { say(ok); refresh() }
            is JobsResult.Failure -> say(r.message)
            JobsResult.AuthRequired -> _state.update { it.copy(authRequired = true) }
        }
    }

    /** One server action at a time: a second tap while busy is ignored, so nothing is recorded twice. */
    private fun guarded(block: suspend () -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    companion object {
        private val OFFLINE_SAFE_ACTIONS = setOf("start", "pause", "resume", "finish", "service_finish", "wait_start", "wait_end", "travelling", "arrived")
    }
}
