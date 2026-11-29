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
        notes: String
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
}
