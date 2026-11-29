package com.hfremovalsadelaide.invoices.data

import com.hfremovalsadelaide.invoices.network.ApiClient
import com.hfremovalsadelaide.invoices.network.ApiResult
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

data class AvailabilityEntryRecord(
    val id: String,
    val subjectId: String,
    val name: String,
    val kind: String,
    val startsOn: String,
    val endsOn: String,
    val note: String
)

data class GmailEnquiryRecord(
    val id: String,
    val senderName: String,
    val senderEmail: String,
    val subject: String,
    val receivedAt: String,
    val rawExcerpt: String,
    val status: String,
    val parsedName: String,
    val parsedPhone: String,
    val parsedDate: String?,
    val parsedPickup: String,
    val parsedDelivery: String,
    val parsedMovers: Int,
    val quoteId: String?,
    val category: String = "other",
    val priority: String = "normal",
    val confidence: Double? = null,
    val staffCorrected: Boolean = false,
    val attachments: List<EnquiryAttachmentRecord> = emptyList(),
    val followUpAt: String? = null,
    val followUpNote: String = "",
    val details: EnquiryDetailsRecord = EnquiryDetailsRecord()
)

/** Attachment metadata only. The bytes stay in Gmail until a staff member opens one. */
data class EnquiryAttachmentRecord(val index: Int, val filename: String, val mimeType: String, val size: Long) {
    val isPdf: Boolean get() = mimeType.equals("application/pdf", ignoreCase = true)
}

/** Details extracted from an untrusted email. Every value needs staff review. */
data class EnquiryDetailsRecord(
    val movingDates: List<String> = emptyList(),
    val propertySize: String = "",
    val inventory: List<String> = emptyList(),
    val accessRestrictions: List<String> = emptyList(),
    val requestedServices: List<String> = emptyList()
)

data class EnquirySummaryRecord(val pending: Int = 0, val urgent: Int = 0, val unanswered: Int = 0, val followUpDue: Int = 0)

data class GmailSyncStatusRecord(
    val mailbox: String,
    val running: Boolean,
    val initialised: Boolean,
    val lastSyncedAt: String?,
    val lastError: String?,
    val importAfter: String?
)

data class EnquiriesSnapshot(
    val enquiries: List<GmailEnquiryRecord>,
    val gmailConfigured: Boolean,
    val readOnly: Boolean,
    val summary: EnquirySummaryRecord = EnquirySummaryRecord(),
    val sync: GmailSyncStatusRecord? = null,
    val configIssue: String? = null
)

data class EnquiryFilter(
    val view: String = "all",
    val status: String = "pending_review",
    val category: String = "",
    val priority: String = "",
    val search: String = ""
) {
    fun query(): String = buildList {
        if (view != "all") add("view=$view")
        if (status.isNotBlank()) add("status=$status")
        if (category.isNotBlank()) add("category=$category")
        if (priority.isNotBlank()) add("priority=$priority")
        if (search.isNotBlank()) add("q=" + URLEncoder.encode(search.trim().take(100), Charsets.UTF_8.name()))
    }.joinToString("&")
}

data class SuggestedReplyRecord(val subject: String, val body: String, val missingInformation: List<String>)

data class EnquiryConversationRecord(
    val enquiry: GmailEnquiryRecord,
    val thread: List<GmailEnquiryRecord>,
    val related: List<GmailEnquiryRecord>,
    val suggestedReply: SuggestedReplyRecord?
)

object EnquiryCategories {
    val LABELS = linkedMapOf(
        "residential_move" to "Residential move",
        "commercial_move" to "Office / commercial",
        "interstate_move" to "Interstate",
        "packing" to "Packing",
        "booking_confirmation" to "Booking confirmation",
        "quote_follow_up" to "Quote follow-up",
        "existing_customer" to "Existing customer",
        "invoice_enquiry" to "Invoice enquiry",
        "complaint" to "Complaint",
        "spam" to "Spam",
        "other" to "Other"
    )
    val PRIORITIES = listOf("urgent", "high", "normal", "low")
    fun label(category: String) = LABELS[category] ?: category.replace('_', ' ')
}

data class EnquiryContact(val name: String, val email: String, val phone: String)

data class EnquiryCustomerCandidate(val id: String, val contact: EnquiryContact)

data class EnquiryCustomerReview(
    val enquiryId: String,
    val suggestedContact: EnquiryContact,
    val candidates: List<EnquiryCustomerCandidate>
)

sealed interface EnquiryCustomerChoice {
    data object New : EnquiryCustomerChoice
    data class Existing(val customerId: String) : EnquiryCustomerChoice
}

data class PushDeliveryStatusRecord(
    val fcmConfigured: Boolean,
    val registeredDeviceCount: Int,
    val verifiedDeviceCount: Int,
    val operational: Boolean,
    val mode: String,
    val note: String
)

data class AssistantItemRecord(
    val id: String,
    val category: String,
    val severity: String,
    val title: String,
    val detail: String,
    val targetType: String,
    val targetId: String,
    val requiresApproval: Boolean
)

data class AssistantBriefingRecord(
    val generatedAt: String,
    val adelaideDate: String,
    val pushStatus: PushDeliveryStatusRecord,
    val highPriorityCount: Int,
    val totalItems: Int,
    val unassignedUpcomingJobs: Int,
    val pendingAssignmentApprovals: Int,
    val pendingEnquiries: Int,
    val pendingPortalSubmissions: Int,
    val dueFollowUps: Int,
    val overdueInvoices: Int,
    val pendingTimesheets: Int,
    val expiringSubcontractors: Int,
    val items: List<AssistantItemRecord>
)

data class ReconciliationSummaryRecord(
    val issuedInvoicedTotal: String,
    val collectedCashTotal: String,
    val outstandingReceivables: String,
    val subcontractorApprovedPayables: String,
    val subcontractorPaidTotal: String,
    val unmatchedInboundCount: Int,
    val unmatchedOutboundCount: Int,
    val reconciledInboundTotal: String,
    val reconciledOutboundTotal: String
)

data class BankReconciliationEntryRecord(
    val id: String,
    val direction: String,
    val occurredOn: String,
    val amount: String,
    val reference: String,
    val counterparty: String,
    val notes: String,
    val status: String,
    val matchedInvoiceId: String?,
    val matchedStatementId: String?
)

data class OpenInvoiceShort(
    val id: String,
    val number: String,
    val customerName: String,
    val status: String,
    val due: String,
    val total: String,
    val balance: String
)

data class UnpaidStatementShort(
    val id: String,
    val statementNumber: String,
    val staffId: String,
    val staffName: String,
    val totalPayable: String
)

data class ReconciliationOverviewRecord(
    val summary: ReconciliationSummaryRecord,
    val entries: List<BankReconciliationEntryRecord>,
    val openInvoices: List<OpenInvoiceShort>,
    val unpaidStatements: List<UnpaidStatementShort>,
    val manualTransferRequired: Boolean,
    val policyNote: String
)

data class DocumentCenterEntryRecord(
    val id: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val url: String,
    val mimeType: String,
    val updatedAt: String?
)

data class PortalLinkRecord(
    val id: String,
    val customerId: String,
    val customerName: String,
    val jobId: String?,
    val quoteId: String?,
    val expiresAt: String,
    val revokedAt: String?,
    val lastAccessedAt: String?
)

data class DispatchAlertRecord(
    val subjectKind: String,
    val subjectName: String,
    val severity: String,
    val message: String
)

data class DispatchBoardCounts(
    val todayJobs: Int = 0,
    val tomorrowJobs: Int = 0,
    val weeklyJobs: Int = 0,
    val monthlyJobs: Int = 0,
    val confirmedBookings: Int = 0,
    val pendingBookings: Int = 0,
    val unassignedBookings: Int = 0,
    val jobsInProgress: Int = 0,
    val completedJobs: Int = 0,
    val cancelledBookings: Int = 0,
    val rescheduledBookings: Int = 0,
    val availableTrucks: Int = 0,
    val availableMovers: Int = 0,
    val availableSubcontractors: Int = 0,
    val outstandingTasks: Int = 0,
    val schedulingConflicts: Int = 0,
    val complianceAlerts: Int = 0
)

data class DispatchBoardSnapshot(
    val todayDate: String,
    val counts: DispatchBoardCounts,
    val complianceAlerts: List<DispatchAlertRecord>
)

data class SuggestedPackageRecord(
    val code: String,
    val label: String,
    val recommendedMovers: Int,
    val reasons: List<String>,
    val pricingNote: String
)

data class AllocationCandidateRecord(
    val id: String,
    val name: String,
    val score: Int,
    val hardBlocked: Boolean,
    val reasons: List<String>,
    val warnings: List<String>
)

data class AllocationRecommendationsRecord(
    val jobId: String,
    val jobTitle: String,
    val suggestedPackage: SuggestedPackageRecord,
    val vehicles: List<AllocationCandidateRecord>,
    val crew: List<AllocationCandidateRecord>
)

data class CalendarDiscrepancyRecord(
    val discrepancyKey: String,
    val kind: String,
    val matchConfidence: String,
    val summary: String,
    val jobId: String?,
    val quoteId: String?,
    val googleEventId: String?,
    val evidenceJson: String,
    val reviewStatus: String,
    val resolutionNote: String,
    val reviewVersion: String?,
    val applyAction: CalendarApplyAction?
)

enum class CalendarApplyAction(val apiValue: String) {
    LINK_QUOTE("link_quote_to_job"),
    ACCEPT_TIME("accept_calendar_time"),
    ACCEPT_ADDRESSES("accept_calendar_addresses")
}

data class CalendarReconSnapshot(
    val discrepancies: List<CalendarDiscrepancyRecord>,
    val liveChecked: Boolean,
    val liveError: String?
)

data class ComplianceRecord(
    val id: String,
    val staffId: String,
    val staffName: String,
    val kind: String,
    val referenceNumber: String,
    val expiresOn: String?,
    val status: String,
    val verifiedAt: String?
)

data class OperationalDocumentRecord(
    val id: String,
    val ownerKind: String,
    val ownerId: String,
    val docKind: String,
    val filename: String,
    val mimeType: String,
    val sizeBytes: Int,
    val expiresOn: String?
)

data class SubcontractorOfferSummary(
    val jobId: String,
    val title: String,
    val serviceDate: String?,
    val confirmationStatus: String,
    val vehicleName: String?
)

data class SubcontractorJobSummary(
    val jobId: String,
    val title: String,
    val serviceDate: String?,
    val state: String,
    val pickup: String?,
    val destination: String?,
    val vehicleName: String?,
    val assignedCrew: List<String>
)

data class SubcontractorTimesheetSummary(
    val id: String,
    val workDate: String,
    val regularMinutes: Int,
    val overtimeMinutes: Int,
    val status: String,
    val jobTitle: String,
    val jobAccessRevoked: Boolean
)

data class SubcontractorWorkspaceRecord(
    val profile: SubcontractorProfileRecord,
    val approvedHours: Double,
    val offers: List<SubcontractorOfferSummary>,
    val upcomingJobs: List<SubcontractorJobSummary>,
    val workHistory: List<SubcontractorJobSummary>,
    val timesheets: List<SubcontractorTimesheetSummary>,
    val statements: List<PaymentStatementRecord>,
    val compliance: List<ComplianceRecord>,
    val documents: List<OperationalDocumentRecord>
)

object OperationsRepository {
    private fun JSONObject.str(key: String): String? =
        if (isNull(key)) null else optString(key, "").trim().takeIf { it.isNotEmpty() }

    suspend fun fetchAvailability(mineOnly: Boolean): ApiResult<List<AvailabilityEntryRecord>> =
        ApiClient.get("/api/availability" + if (mineOnly) "?mine=1" else "") { text ->
            val arr = JSONObject(text).optJSONArray("staff") ?: JSONArray()
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                AvailabilityEntryRecord(
                    id = o.getString("id"),
                    subjectId = o.getString("subjectId"),
                    name = o.optString("name", ""),
                    kind = o.getString("kind"),
                    startsOn = o.getString("startsOn"),
                    endsOn = o.getString("endsOn"),
                    note = o.optString("note", "")
                )
            }
        }

    suspend fun addOwnAvailability(
        staffId: String,
        kind: String,
        startsOn: String,
        endsOn: String,
        note: String
    ): ApiResult<String> = ApiClient.post(
        "/api/availability",
        JSONObject()
            .put("action", "add")
            .put("subject", "staff")
            .put("subjectId", staffId)
            .put("kind", kind)
            .put("startsOn", startsOn)
            .put("endsOn", endsOn)
            .put("note", note)
    ) { JSONObject(it).getString("id") }

    suspend fun removeOwnAvailability(entryId: String): ApiResult<Boolean> = ApiClient.post(
        "/api/availability",
        JSONObject().put("action", "remove").put("subject", "staff").put("id", entryId)
    ) { true }

    internal fun parseEnquiry(o: JSONObject): GmailEnquiryRecord {
        val parsed = o.optJSONObject("parsed_fields") ?: JSONObject()
        val d = parsed.optJSONObject("details") ?: JSONObject()
        val classification = o.optJSONObject("classification") ?: JSONObject()
        fun strings(arr: JSONArray?) = if (arr == null) emptyList() else List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
        val inventory = d.optJSONArray("inventory")?.let { arr ->
            List(arr.length()) { i ->
                val item = arr.optJSONObject(i) ?: return@List ""
                val qty = if (item.isNull("quantity")) null else item.optInt("quantity")
                (if (qty != null) "$qty × " else "") + item.optString("item")
            }.filter { it.isNotBlank() }
        }.orEmpty()
        val attachments = o.optJSONArray("attachments")?.let { arr ->
            List(arr.length()) { i ->
                val a = arr.getJSONObject(i)
                EnquiryAttachmentRecord(i, a.optString("filename", "attachment"), a.optString("mimeType", "application/octet-stream"), a.optLong("size", 0))
            }
        }.orEmpty()
        return GmailEnquiryRecord(
            id = o.getString("id"),
            senderName = o.optString("sender_name", ""),
            senderEmail = o.optString("sender_email", ""),
            subject = o.optString("subject", ""),
            receivedAt = o.optString("received_at", ""),
            rawExcerpt = o.optString("raw_excerpt", ""),
            status = o.optString("status", "pending_review"),
            parsedName = parsed.optString("customerName", ""),
            parsedPhone = parsed.optString("customerPhone", ""),
            parsedDate = parsed.str("preferredDate"),
            parsedPickup = parsed.optString("pickup", ""),
            parsedDelivery = parsed.optString("delivery", ""),
            parsedMovers = parsed.optInt("movers", 2),
            quoteId = o.str("quote_id"),
            category = o.optString("category", "other"),
            priority = o.optString("priority", "normal"),
            confidence = if (classification.has("confidence")) classification.optDouble("confidence") else null,
            staffCorrected = classification.optBoolean("staffCorrected", false),
            attachments = attachments,
            followUpAt = o.str("follow_up_at"),
            followUpNote = o.optString("follow_up_note", ""),
            details = EnquiryDetailsRecord(
                movingDates = strings(d.optJSONArray("movingDates")),
                propertySize = d.optString("propertySize", ""),
                inventory = inventory,
                accessRestrictions = strings(d.optJSONArray("accessRestrictions")),
                requestedServices = strings(d.optJSONArray("requestedServices"))
            )
        )
    }

    internal fun parseEnquiries(text: String): EnquiriesSnapshot {
        val root = JSONObject(text)
        val arr = root.optJSONArray("enquiries") ?: JSONArray()
        val summary = root.optJSONObject("summary")
        val sync = root.optJSONObject("mailboxSync")?.takeIf { it.optBoolean("authorisedMailboxConfigured", false) }
        return EnquiriesSnapshot(
            enquiries = List(arr.length()) { parseEnquiry(arr.getJSONObject(it)) },
            gmailConfigured = root.optBoolean("gmailConfigured", false),
            readOnly = root.optBoolean("readOnly", true),
            summary = EnquirySummaryRecord(
                pending = summary?.optInt("pending") ?: 0,
                urgent = summary?.optInt("urgent") ?: 0,
                unanswered = summary?.optInt("unanswered") ?: 0,
                followUpDue = summary?.optInt("follow_up_due") ?: 0
            ),
            sync = sync?.let {
                GmailSyncStatusRecord(
                    mailbox = it.optString("mailbox", ""),
                    running = it.optBoolean("running", false),
                    initialised = it.optBoolean("initialised", false),
                    lastSyncedAt = it.str("lastSyncedAt"),
                    lastError = it.str("lastError"),
                    importAfter = it.str("importAfter")
                )
            },
            configIssue = root.str("gmailConfigIssue")
        )
    }

    internal fun parseConversation(text: String): EnquiryConversationRecord {
        val root = JSONObject(text)
        fun list(key: String) = root.optJSONArray(key)?.let { arr -> List(arr.length()) { parseEnquiry(arr.getJSONObject(it)) } }.orEmpty()
        val reply = root.optJSONObject("suggestedReply")?.let { r ->
            val missing = r.optJSONArray("missingInformation")
            SuggestedReplyRecord(r.optString("subject"), r.optString("body"),
                if (missing == null) emptyList() else List(missing.length()) { missing.optString(it) })
        }
        return EnquiryConversationRecord(parseEnquiry(root.getJSONObject("enquiry")), list("thread"),
            root.optJSONArray("related")?.let { arr ->
                List(arr.length()) {
                    val r = arr.getJSONObject(it)
                    parseEnquiry(r.put("sender_name", "").put("sender_email", ""))
                }
            }.orEmpty(), reply)
    }

    suspend fun fetchEnquiries(filter: EnquiryFilter = EnquiryFilter()): ApiResult<EnquiriesSnapshot> {
        val query = filter.query()
        return ApiClient.get("/api/enquiries" + if (query.isBlank()) "" else "?$query") { parseEnquiries(it) }
    }

    suspend fun fetchEnquiryConversation(enquiryId: String): ApiResult<EnquiryConversationRecord> =
        ApiClient.get("/api/enquiries?id=" + URLEncoder.encode(enquiryId, Charsets.UTF_8.name())) { parseConversation(it) }

    /** Read-only, mailbox-verified, checkpointed sync. Returns (new, already imported, finished). */
    suspend fun syncMailbox(): ApiResult<Triple<Int, Int, Boolean>> = ApiClient.post(
        "/api/enquiries",
        JSONObject().put("action", "sync_mailbox").put("maxPages", 5)
    ) { val o = JSONObject(it); Triple(o.optInt("created"), o.optInt("deduped"), o.optBoolean("complete", true)) }

    /** One token refresh and one profile read; nothing is listed, read or stored. */
    suspend fun verifyGmail(): ApiResult<String> = ApiClient.post(
        "/api/enquiries",
        JSONObject().put("action", "verify_gmail")
    ) {
        val o = JSONObject(it)
        if (o.optBoolean("ok")) "Connected to ${o.optString("mailbox")} with read-only access."
        else "The connected Google account is not the authorised HF mailbox."
    }

    internal fun followUpPayload(enquiryId: String, followUpAtIso: String?, note: String): JSONObject =
        JSONObject().put("action", "set_follow_up").put("enquiryId", enquiryId)
            .put("followUpAt", followUpAtIso ?: JSONObject.NULL).put("note", note.take(500))

    suspend fun setEnquiryFollowUp(enquiryId: String, followUpAtIso: String?, note: String): ApiResult<Boolean> =
        ApiClient.post("/api/enquiries", followUpPayload(enquiryId, followUpAtIso, note)) { true }

    suspend fun setEnquiryCategory(enquiryId: String, category: String, priority: String?): ApiResult<Boolean> = ApiClient.post(
        "/api/enquiries",
        JSONObject().put("action", "set_category").put("enquiryId", enquiryId).put("category", category).apply {
            if (priority != null) put("priority", priority)
        }
    ) { true }

    fun attachmentPath(enquiryId: String, attachment: EnquiryAttachmentRecord): String =
        "/api/enquiries/attachment?enquiryId=" + URLEncoder.encode(enquiryId, Charsets.UTF_8.name()) +
            "&index=${attachment.index}" + if (attachment.isPdf) "&preview=1" else ""

    suspend fun ingestEnquiry(from: String, subject: String, bodyText: String): ApiResult<String> = ApiClient.post(
        "/api/enquiries",
        JSONObject()
            .put("action", "ingest")
            .put("from", from)
            .put("subject", subject)
            .put("bodyText", bodyText)
    ) { JSONObject(it).getJSONObject("enquiry").getString("id") }

    suspend fun fetchEnquiryReview(enquiryId: String): ApiResult<EnquiryCustomerReview> {
        val encodedId = URLEncoder.encode(enquiryId, Charsets.UTF_8.name())
        return ApiClient.get("/api/enquiries?review=$encodedId") { parseEnquiryReview(enquiryId, it) }
    }

    internal fun parseEnquiryReview(enquiryId: String, text: String): EnquiryCustomerReview {
        val root = JSONObject(text)
        val candidates = root.getJSONArray("candidates")
        fun contact(value: JSONObject) = EnquiryContact(
            value.str("name").orEmpty(), value.str("email").orEmpty(), value.str("phone").orEmpty()
        )
        return EnquiryCustomerReview(
            enquiryId,
            contact(root.getJSONObject("suggestedCustomer")),
            List(candidates.length()) {
                val candidate = candidates.getJSONObject(it)
                EnquiryCustomerCandidate(candidate.getString("id"), contact(candidate))
            }
        )
    }

    internal fun enquiryConversionPayload(enquiryId: String, choice: EnquiryCustomerChoice): JSONObject {
        val selection = when (choice) {
            EnquiryCustomerChoice.New -> JSONObject().put("mode", "new")
            is EnquiryCustomerChoice.Existing -> JSONObject()
                .put("mode", "existing")
                .put("customerId", choice.customerId)
        }
        return JSONObject().put("action", "convert_to_quote")
            .put("enquiryId", enquiryId)
            .put("customerChoice", selection)
    }

    suspend fun convertEnquiryToQuote(enquiryId: String, choice: EnquiryCustomerChoice): ApiResult<String> =
        ApiClient.post("/api/enquiries", enquiryConversionPayload(enquiryId, choice)) {
            JSONObject(it).optString("reference", "Created")
        }

    suspend fun setEnquiryStatus(enquiryId: String, status: String): ApiResult<Boolean> = ApiClient.post(
        "/api/enquiries",
        JSONObject().put("action", "set_status").put("enquiryId", enquiryId).put("status", status)
    ) { true }

    internal fun parsePushStatus(o: JSONObject?): PushDeliveryStatusRecord? = o?.let {
        PushDeliveryStatusRecord(
            fcmConfigured = it.optBoolean("fcmConfigured", false),
            registeredDeviceCount = it.optInt("registeredDeviceCount", 0),
            verifiedDeviceCount = it.optInt("verifiedDeviceCount", 0),
            operational = it.optBoolean("operational", false),
            mode = it.optString("mode", "in_app_polling_only"),
            note = it.optString("note", "")
        )
    }

    suspend fun fetchNotificationsPushStatus(): ApiResult<PushDeliveryStatusRecord?> =
        ApiClient.get("/api/jobs/notifications") { text ->
            parsePushStatus(JSONObject(text).optJSONObject("pushStatus"))
        }

    suspend fun markAllNotificationsRead(): ApiResult<Boolean> = ApiClient.post(
        "/api/jobs/notifications",
        JSONObject().put("action", "mark_all_read")
    ) { true }

    suspend fun fetchAssistantBriefing(): ApiResult<AssistantBriefingRecord> = ApiClient.get("/api/assistant") { text ->
        val root = JSONObject(text)
        val counts = root.getJSONObject("summaryCounts")
        val push = parsePushStatus(root.optJSONObject("pushStatus")) ?: PushDeliveryStatusRecord(
            fcmConfigured = false, registeredDeviceCount = 0, verifiedDeviceCount = 0,
            operational = false, mode = "in_app_polling_only", note = "In-app polling only."
        )
        val arr = root.optJSONArray("items") ?: JSONArray()
        val items = List(arr.length()) { i ->
            val it = arr.getJSONObject(i)
            AssistantItemRecord(
                id = it.getString("id"),
                category = it.getString("category"),
                severity = it.getString("severity"),
                title = it.getString("title"),
                detail = it.getString("detail"),
                targetType = it.getString("targetType"),
                targetId = it.getString("targetId"),
                requiresApproval = it.optBoolean("requiresApproval", true)
            )
        }
        AssistantBriefingRecord(
            generatedAt = root.optString("generatedAt", ""),
            adelaideDate = root.optString("adelaideDate", ""),
            pushStatus = push,
            highPriorityCount = counts.optInt("highPriority", 0),
            totalItems = counts.optInt("totalItems", 0),
            unassignedUpcomingJobs = counts.optInt("unassignedUpcomingJobs", 0),
            pendingAssignmentApprovals = counts.optInt("pendingAssignmentApprovals", 0),
            pendingEnquiries = counts.optInt("pendingEnquiries", 0),
            pendingPortalSubmissions = counts.optInt("pendingPortalSubmissions", 0),
            dueFollowUps = counts.optInt("dueFollowUps", 0),
            overdueInvoices = counts.optInt("overdueInvoices", 0),
            pendingTimesheets = counts.optInt("pendingTimesheets", 0),
            expiringSubcontractors = counts.optInt("expiringSubcontractors", 0),
            items = items
        )
    }

    suspend fun verifyPushDelivery(): ApiResult<PushDeliveryStatusRecord?> = ApiClient.post(
        "/api/assistant",
        JSONObject().put("action", "verify_push")
    ) { parsePushStatus(JSONObject(it).optJSONObject("pushStatus")) }

    suspend fun fetchReconciliation(): ApiResult<ReconciliationOverviewRecord> = ApiClient.get("/api/reconciliation") { text ->
        val root = JSONObject(text)
        val s = root.getJSONObject("summary")
        val summary = ReconciliationSummaryRecord(
            issuedInvoicedTotal = s.optString("issuedInvoicedTotal", "0.00"),
            collectedCashTotal = s.optString("collectedCashTotal", "0.00"),
            outstandingReceivables = s.optString("outstandingReceivables", "0.00"),
            subcontractorApprovedPayables = s.optString("subcontractorApprovedPayables", "0.00"),
            subcontractorPaidTotal = s.optString("subcontractorPaidTotal", "0.00"),
            unmatchedInboundCount = s.optInt("unmatchedInboundCount", 0),
            unmatchedOutboundCount = s.optInt("unmatchedOutboundCount", 0),
            reconciledInboundTotal = s.optString("reconciledInboundTotal", "0.00"),
            reconciledOutboundTotal = s.optString("reconciledOutboundTotal", "0.00")
        )
        val eArr = root.optJSONArray("entries") ?: JSONArray()
        val entries = List(eArr.length()) { i ->
            val o = eArr.getJSONObject(i)
            BankReconciliationEntryRecord(
                id = o.getString("id"),
                direction = o.getString("direction"),
                occurredOn = o.getString("occurred_on"),
                amount = o.getString("amount"),
                reference = o.optString("reference", ""),
                counterparty = o.optString("counterparty", ""),
                notes = o.optString("notes", ""),
                status = o.getString("status"),
                matchedInvoiceId = o.str("matched_invoice_id"),
                matchedStatementId = o.str("matched_statement_id")
            )
        }
        val iArr = root.optJSONArray("openInvoices") ?: JSONArray()
        val invoices = List(iArr.length()) { i ->
            val o = iArr.getJSONObject(i)
            OpenInvoiceShort(
                id = o.getString("id"),
                number = o.getString("number"),
                customerName = o.optString("customerName", ""),
                status = o.getString("status"),
                due = o.optString("due", ""),
                total = o.optString("total", "0.00"),
                balance = o.optString("balance", "0.00")
            )
        }
        val stArr = root.optJSONArray("unpaidStatements") ?: JSONArray()
        val statements = List(stArr.length()) { i ->
            val o = stArr.getJSONObject(i)
            UnpaidStatementShort(
                id = o.getString("id"),
                statementNumber = o.getString("statement_number"),
                staffId = o.getString("staff_id"),
                staffName = o.optString("staff_name", ""),
                totalPayable = o.optString("total_payable", "0.00")
            )
        }
        ReconciliationOverviewRecord(
            summary = summary,
            entries = entries,
            openInvoices = invoices,
            unpaidStatements = statements,
            manualTransferRequired = root.optBoolean("manualTransferRequired", true),
            policyNote = root.optString("policyNote", "")
        )
    }

    suspend fun recordBankEntry(
        direction: String,
        occurredOn: String,
        amount: String,
        reference: String,
        counterparty: String,
        notes: String,
        requestId: String? = null
    ): ApiResult<String> = ApiClient.post(
        "/api/reconciliation",
        JSONObject()
            .put("action", "record_entry")
            .put("direction", direction)
            .put("occurredOn", occurredOn)
            .put("amount", amount)
            .put("reference", reference)
            .put("counterparty", counterparty)
            .put("notes", notes)
            .apply { if (!requestId.isNullOrBlank()) put("requestId", requestId) }
    ) { JSONObject(it).getString("id") }

    /** [identicalPaymentReason] confirms a receipt identical to an existing payment (top-level field). */
    internal fun buildMatchInvoicePayload(entryId: String, invoiceId: String, identicalPaymentReason: String? = null): JSONObject =
        JSONObject().put("action", "match_invoice").put("entryId", entryId).put("invoiceId", invoiceId).apply {
            val reason = identicalPaymentReason?.trim().orEmpty()
            if (reason.isNotEmpty()) put("identicalPaymentReason", reason)
        }

    suspend fun matchBankEntryToInvoice(
        entryId: String,
        invoiceId: String,
        identicalPaymentReason: String? = null
    ): ApiResult<Boolean> = ApiClient.post(
        "/api/reconciliation",
        buildMatchInvoicePayload(entryId, invoiceId, identicalPaymentReason)
    ) { true }

    suspend fun matchBankEntryToStatement(entryId: String, statementId: String, reference: String): ApiResult<Boolean> = ApiClient.post(
        "/api/reconciliation",
        JSONObject().put("action", "match_statement").put("entryId", entryId).put("statementId", statementId).put("paymentReference", reference)
    ) { true }

    suspend fun ignoreBankEntry(entryId: String): ApiResult<Boolean> = ApiClient.post(
        "/api/reconciliation",
        JSONObject().put("action", "ignore_entry").put("entryId", entryId)
    ) { true }

    suspend fun fetchDocuments(): ApiResult<List<DocumentCenterEntryRecord>> = ApiClient.get("/api/documents") { text ->
        val arr = JSONObject(text).optJSONArray("documents") ?: JSONArray()
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            DocumentCenterEntryRecord(
                id = o.getString("id"),
                category = o.getString("category"),
                title = o.getString("title"),
                subtitle = o.optString("subtitle", ""),
                url = o.getString("url"),
                mimeType = o.optString("mimeType", "application/pdf"),
                updatedAt = o.str("updatedAt")
            )
        }
    }

    suspend fun revokePortalLink(tokenId: String): ApiResult<Boolean> = ApiClient.post(
        "/api/crm",
        JSONObject().put("action", "revoke_portal_link").put("tokenId", tokenId)
    ) { true }

    suspend fun fetchDispatchBoard(
        range: String = "week",
        suburb: String = "",
        subcontractorId: String = ""
    ): ApiResult<DispatchBoardSnapshot> {
        val q = buildList {
            add("range=$range")
            if (suburb.isNotBlank()) add("suburb=" + URLEncoder.encode(suburb.trim(), Charsets.UTF_8.name()))
            if (subcontractorId.isNotBlank()) add("subcontractorId=" + URLEncoder.encode(subcontractorId, Charsets.UTF_8.name()))
        }.joinToString("&")
        return ApiClient.get("/api/dispatch?$q", ::parseDispatchBoardSnapshot)
    }

    internal fun parseDispatchBoardSnapshot(text: String): DispatchBoardSnapshot {
        val root = JSONObject(text)
        val c = root.optJSONObject("counts") ?: JSONObject()
        val aArr = root.optJSONArray("complianceAlerts") ?: JSONArray()
        val alerts = List(aArr.length()) { i ->
            val o = aArr.getJSONObject(i)
            DispatchAlertRecord(
                subjectKind = o.optString("subjectKind", ""),
                subjectName = o.optString("subjectName", ""),
                severity = o.optString("severity", "expiring"),
                message = o.optString("message", "")
            )
        }
        return DispatchBoardSnapshot(
            todayDate = root.optString("todayDate", ""),
            counts = DispatchBoardCounts(
                todayJobs = c.optInt("todayJobs"),
                tomorrowJobs = c.optInt("tomorrowJobs"),
                weeklyJobs = c.optInt("weeklyJobs"),
                monthlyJobs = c.optInt("monthlyJobs"),
                confirmedBookings = c.optInt("confirmedBookings"),
                pendingBookings = c.optInt("pendingBookings"),
                unassignedBookings = c.optInt("unassignedBookings"),
                jobsInProgress = c.optInt("jobsInProgress"),
                completedJobs = c.optInt("completedJobs"),
                cancelledBookings = c.optInt("cancelledBookings"),
                rescheduledBookings = c.optInt("rescheduledBookings"),
                availableTrucks = c.optInt("availableTrucks"),
                availableMovers = c.optInt("availableMovers"),
                availableSubcontractors = c.optInt("availableSubcontractors"),
                outstandingTasks = c.optInt("outstandingTasks"),
                schedulingConflicts = c.optInt("schedulingConflicts"),
                complianceAlerts = c.optInt("complianceAlerts")
            ),
            complianceAlerts = alerts
        )
    }

    suspend fun fetchAllocationRecommendations(jobId: String): ApiResult<AllocationRecommendationsRecord> =
        ApiClient.get("/api/dispatch?recommendFor=" + URLEncoder.encode(jobId, Charsets.UTF_8.name()), ::parseAllocationRecommendations)

    internal fun parseAllocationRecommendations(text: String): AllocationRecommendationsRecord {
        val root = JSONObject(text)
        val pkg = root.getJSONObject("suggestedPackage")
        fun parseReasons(arr: JSONArray?) = if (arr == null) emptyList() else List(arr.length()) { arr.optString(it) }
        fun parseCand(arr: JSONArray?) = if (arr == null) emptyList() else List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val wArr = o.optJSONArray("warnings")
            val warnings = if (wArr == null) emptyList() else List(wArr.length()) { w ->
                wArr.getJSONObject(w).optString("reason", wArr.getJSONObject(w).optString("kind"))
            }
            AllocationCandidateRecord(
                id = o.getString("id"),
                name = o.getString("name"),
                score = o.optInt("score", 0),
                hardBlocked = o.optBoolean("hardBlocked", false),
                reasons = parseReasons(o.optJSONArray("reasons")),
                warnings = warnings
            )
        }
        return AllocationRecommendationsRecord(
            jobId = root.getString("jobId"),
            jobTitle = root.optString("jobTitle", ""),
            suggestedPackage = SuggestedPackageRecord(
                code = pkg.optString("code", ""),
                label = pkg.optString("label", ""),
                recommendedMovers = pkg.optInt("recommendedMovers", 2),
                reasons = parseReasons(pkg.optJSONArray("reasons")),
                pricingNote = pkg.optString("pricingNote", "")
            ),
            vehicles = parseCand(root.optJSONArray("vehicles")),
            crew = parseCand(root.optJSONArray("crew"))
        )
    }

    suspend fun fetchCalendarReconciliation(live: Boolean = true): ApiResult<CalendarReconSnapshot> =
        ApiClient.get("/api/calendar-reconciliation" + if (live) "?live=1" else "", ::parseCalendarReconSnapshot)

    internal fun parseCalendarReconSnapshot(text: String): CalendarReconSnapshot {
        val root = JSONObject(text)
        val arr = root.optJSONArray("discrepancies") ?: JSONArray()
        val items = List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            CalendarDiscrepancyRecord(
                discrepancyKey = o.getString("discrepancyKey"),
                kind = o.getString("kind"),
                matchConfidence = o.optString("matchConfidence", "internal_rule"),
                summary = o.getString("summary"),
                jobId = o.str("jobId"),
                quoteId = o.str("quoteId"),
                googleEventId = o.str("googleEventId"),
                evidenceJson = o.optJSONObject("evidence")?.toString(2) ?: "{}",
                reviewStatus = o.optString("reviewStatus", "pending"),
                resolutionNote = o.str("resolutionNote").orEmpty(),
                reviewVersion = o.str("reviewVersion"),
                applyAction = CalendarApplyAction.entries.firstOrNull { it.apiValue == o.str("applyAction") }
            )
        }
        return CalendarReconSnapshot(items, root.optBoolean("liveChecked", false), root.str("liveError"))
    }

    suspend fun resolveCalendarDiscrepancy(
        item: CalendarDiscrepancyRecord,
        decision: String,
        note: String,
        live: Boolean,
        applyAction: CalendarApplyAction? = null
    ): ApiResult<Boolean> = ApiClient.post(
        "/api/calendar-reconciliation",
        calendarReviewBody(item, decision, note, live, applyAction)
    ) { true }

    internal fun calendarReviewBody(
        item: CalendarDiscrepancyRecord,
        decision: String,
        note: String,
        live: Boolean,
        applyAction: CalendarApplyAction? = null
    ): JSONObject = JSONObject()
        .put("discrepancyKey", item.discrepancyKey)
        .put("reviewVersion", requireNotNull(item.reviewVersion))
        .put("decision", decision)
        .put("resolutionNote", note)
        .put("live", live)
        .apply { applyAction?.let { put("applyAction", it.apiValue) } }

    suspend fun fetchComplianceRecords(staffId: String? = null): ApiResult<List<ComplianceRecord>> {
        val qs = if (staffId.isNullOrBlank()) "" else "?staffId=" + URLEncoder.encode(staffId, Charsets.UTF_8.name())
        return ApiClient.get("/api/compliance$qs") { text ->
            val arr = JSONObject(text).optJSONArray("records") ?: JSONArray()
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ComplianceRecord(
                    id = o.getString("id"),
                    staffId = o.getString("staffId"),
                    staffName = o.optString("staffName", ""),
                    kind = o.getString("kind"),
                    referenceNumber = o.optString("referenceNumber", ""),
                    expiresOn = o.str("expiresOn"),
                    status = o.optString("status", "pending_review"),
                    verifiedAt = o.str("verifiedAt")
                )
            }
        }
    }

    suspend fun saveComplianceRecord(
        staffId: String,
        kind: String,
        referenceNumber: String,
        expiresOn: String?,
        verified: Boolean? = null
    ): ApiResult<String> = ApiClient.post(
        "/api/compliance",
        JSONObject()
            .put("action", "save")
            .put("staffId", staffId)
            .put("kind", kind)
            .put("referenceNumber", referenceNumber)
            .put("expiresOn", expiresOn?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            .apply { if (verified != null) put("verified", verified) }
    ) { JSONObject(it).getString("id") }

    suspend fun fetchOperationalDocuments(ownerKind: String, ownerId: String): ApiResult<List<OperationalDocumentRecord>> =
        ApiClient.get("/api/documents/ops?ownerKind=$ownerKind&ownerId=" + URLEncoder.encode(ownerId, Charsets.UTF_8.name())) { text ->
            val arr = JSONObject(text).optJSONArray("documents") ?: JSONArray()
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                OperationalDocumentRecord(
                    id = o.getString("id"),
                    ownerKind = o.getString("owner_kind"),
                    ownerId = o.getString("owner_id"),
                    docKind = o.getString("doc_kind"),
                    filename = o.getString("filename"),
                    mimeType = o.getString("mime_type"),
                    sizeBytes = o.optInt("size_bytes", 0),
                    expiresOn = o.str("expires_on")
                )
            }
        }

    suspend fun fetchSubcontractorWorkspace(staffId: String? = null): ApiResult<SubcontractorWorkspaceRecord> {
        val qs = if (staffId.isNullOrBlank()) "?workspace=1" else "?workspace=1&staffId=" + URLEncoder.encode(staffId, Charsets.UTF_8.name())
        return ApiClient.get("/api/subcontractors$qs", ::parseSubcontractorWorkspace)
    }

    internal fun parseSubcontractorWorkspace(text: String): SubcontractorWorkspaceRecord {
        val ws = JSONObject(text).getJSONObject("workspace")
            val p = ws.getJSONObject("profile")
            val profile = SubcontractorProfileRecord(
                staffId = p.getString("staffId"),
                companyName = p.optString("companyName", ""),
                contactName = p.optString("contactName", ""),
                contactPhone = p.optString("contactPhone", ""),
                licenceNumber = p.optString("licenceNumber", ""),
                insuranceProvider = p.optString("insuranceProvider", ""),
                insurancePolicy = p.optString("insurancePolicy", ""),
                insuranceExpiry = p.str("insuranceExpiry"),
                paymentTermsDays = if (p.isNull("paymentTermsDays")) null else p.optInt("paymentTermsDays"),
                notes = p.optString("notes", ""),
                insuranceExpired = p.optBoolean("insuranceExpired", false),
                insuranceExpiringSoon = p.optBoolean("insuranceExpiringSoon", false)
            )
            fun parseOffers(arr: JSONArray?) = if (arr == null) emptyList() else List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                SubcontractorOfferSummary(
                    jobId = o.getString("jobId"),
                    title = o.optString("title", "Job offer"),
                    serviceDate = o.str("serviceDate"),
                    confirmationStatus = o.optString("confirmationStatus", "pending_acceptance"),
                    vehicleName = o.optJSONObject("vehicle")?.str("name")
                )
            }
            fun parseJobs(arr: JSONArray?) = if (arr == null) emptyList() else List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val crewArr = o.optJSONArray("assignedCrew")
                val crew = if (crewArr == null) emptyList() else List(crewArr.length()) { crewArr.optString(it) }
                SubcontractorJobSummary(
                    jobId = o.getString("jobId"),
                    title = o.optString("title", ""),
                    serviceDate = o.str("serviceDate"),
                    state = o.optString("state", ""),
                    pickup = o.str("pickup"),
                    destination = o.str("destination"),
                    vehicleName = o.optJSONObject("vehicle")?.str("name"),
                    assignedCrew = crew
                )
            }
            val tsArr = ws.optJSONArray("timesheets") ?: JSONArray()
            val timesheets = List(tsArr.length()) { i ->
                val o = tsArr.getJSONObject(i)
                SubcontractorTimesheetSummary(
                    id = o.getString("id"),
                    workDate = o.getString("workDate"),
                    regularMinutes = o.optInt("regularMinutes", 0),
                    overtimeMinutes = o.optInt("overtimeMinutes", 0),
                    status = o.getString("status"),
                    jobTitle = o.optString("jobTitle", ""),
                    jobAccessRevoked = o.optBoolean("jobAccessRevoked", false)
                )
            }
            val stArr = ws.optJSONArray("statements") ?: JSONArray()
            val statements = List(stArr.length()) { i ->
                val o = stArr.getJSONObject(i)
                PaymentStatementRecord(
                    id = o.getString("id"),
                    statementNumber = o.getString("statement_number"),
                    staffId = profile.staffId,
                    staffName = profile.companyName,
                    employmentType = "subcontractor",
                    periodStart = o.getString("period_start"),
                    periodEnd = o.getString("period_end"),
                    grossPay = o.optString("gross_pay", "0.00"),
                    reimbursements = o.optString("reimbursements", "0.00"),
                    totalPayable = o.optString("total_payable", "0.00"),
                    status = o.getString("status"),
                    paymentReference = o.optString("payment_reference", "")
                )
            }
            val cArr = ws.optJSONArray("compliance") ?: JSONArray()
            val comp = List(cArr.length()) { i ->
                val o = cArr.getJSONObject(i)
                ComplianceRecord(
                    id = o.getString("id"),
                    staffId = o.getString("staffId"),
                    staffName = o.optString("staffName", ""),
                    kind = o.getString("kind"),
                    referenceNumber = o.optString("referenceNumber", ""),
                    expiresOn = o.str("expiresOn"),
                    status = o.optString("status", "pending_review"),
                    verifiedAt = o.str("verifiedAt")
                )
            }
            val dArr = ws.optJSONArray("documents") ?: JSONArray()
            val docs = List(dArr.length()) { i ->
                val o = dArr.getJSONObject(i)
                OperationalDocumentRecord(
                    id = o.getString("id"),
                    ownerKind = o.getString("owner_kind"),
                    ownerId = o.getString("owner_id"),
                    docKind = o.getString("doc_kind"),
                    filename = o.getString("filename"),
                    mimeType = o.getString("mime_type"),
                    sizeBytes = o.optInt("size_bytes", 0),
                    expiresOn = o.str("expires_on")
                )
            }
        return SubcontractorWorkspaceRecord(
            profile = profile,
            approvedHours = ws.optDouble("approvedHours", 0.0),
            offers = parseOffers(ws.optJSONArray("offers")),
            upcomingJobs = parseJobs(ws.optJSONArray("upcomingJobs")),
            workHistory = parseJobs(ws.optJSONArray("workHistory")),
            timesheets = timesheets,
            statements = statements,
            compliance = comp,
            documents = docs
        )
    }
}
