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
    val quoteId: String?
)

data class EnquiriesSnapshot(
    val enquiries: List<GmailEnquiryRecord>,
    val gmailConfigured: Boolean,
    val readOnly: Boolean
)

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

    suspend fun fetchEnquiries(): ApiResult<EnquiriesSnapshot> = ApiClient.get("/api/enquiries") { text ->
        val root = JSONObject(text)
        val arr = root.optJSONArray("enquiries") ?: JSONArray()
        val list = List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val parsed = o.optJSONObject("parsed_fields") ?: JSONObject()
            GmailEnquiryRecord(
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
                quoteId = o.str("quote_id")
            )
        }
        EnquiriesSnapshot(
            enquiries = list,
            gmailConfigured = root.optBoolean("gmailConfigured", false),
            readOnly = root.optBoolean("readOnly", true)
        )
    }

    suspend fun ingestEnquiry(from: String, subject: String, bodyText: String): ApiResult<String> = ApiClient.post(
        "/api/enquiries",
        JSONObject()
            .put("action", "ingest")
            .put("from", from)
            .put("subject", subject)
            .put("bodyText", bodyText)
    ) { JSONObject(it).getJSONObject("enquiry").getString("id") }

    suspend fun syncGmail(): ApiResult<Int> = ApiClient.post(
        "/api/enquiries",
        JSONObject().put("action", "sync_gmail").put("maxResults", 10)
    ) { JSONObject(it).optInt("created", 0) }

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

    suspend fun matchBankEntryToInvoice(entryId: String, invoiceId: String): ApiResult<Boolean> = ApiClient.post(
        "/api/reconciliation",
        JSONObject().put("action", "match_invoice").put("entryId", entryId).put("invoiceId", invoiceId)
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
