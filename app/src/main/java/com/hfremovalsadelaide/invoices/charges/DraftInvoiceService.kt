package com.hfremovalsadelaide.invoices.charges

import com.hfremovalsadelaide.invoices.jobs.JobsGateway
import com.hfremovalsadelaide.invoices.jobs.JobsResult
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.util.UUID

enum class SavePhase { EDITING, SAVING, SAVED, UNKNOWN }

/** One review of a completed job's charges, from opening to a saved draft invoice. */
data class ChargeReviewSession(
    val review: ChargeReview,
    val gst: GstRegistration,
    val defaultTax: TaxTreatment,
    /** Marks the draft this review creates, so a save whose reply was lost can be found on the server. */
    val attemptToken: String,
    /** The draft on the server once saved or reopened, with the server's own totals. */
    val savedInvoice: JobInvoice? = null,
    val phase: SavePhase = SavePhase.EDITING,
    val notice: String? = null,
    /** Why the last save did not complete. Cleared by the next edit or save. */
    val error: String? = null,
    /** Edits made since the draft was last saved on the server. */
    val unsavedChanges: Boolean = false,
    /** Set when the server's saved total differs from the preview. The server's figure is the one that counts. */
    val discrepancy: String? = null,
    /** Existing customers by id, so the draft can be moved to another customer. */
    val customers: Map<String, String> = emptyMap()
) {
    val preview: ChargeBreakdown get() = ChargeBreakdown.of(review, gst)
}

sealed interface DraftOpen {
    data class Ready(val session: ChargeReviewSession) : DraftOpen
    data class Blocked(val message: String) : DraftOpen
    data class Failed(val message: String) : DraftOpen
    data object AuthRequired : DraftOpen
}

sealed interface DraftSave {
    val session: ChargeReviewSession

    data class Saved(override val session: ChargeReviewSession) : DraftSave
    /** The server refused the draft, or the review is invalid. Nothing was saved. */
    data class Rejected(override val session: ChargeReviewSession, val message: String) : DraftSave
    /** Confirmed not saved: the server was checked twice and holds no draft from this attempt. Safe to retry. */
    data class NotSaved(override val session: ChargeReviewSession, val message: String) : DraftSave
    /** The reply was lost and the server could not be checked. A retry checks the server before saving again. */
    data class Unknown(override val session: ChargeReviewSession, val message: String) : DraftSave
    data class AuthRequired(override val session: ChargeReviewSession) : DraftSave
}

/**
 * Opens and saves draft invoices for completed jobs without ever creating a second draft for the same job.
 *
 * The server's `save` action has no idempotency key, so safety is enforced here: the server is checked for this
 * job's invoices before any new draft is sent, every new draft carries an attempt token, and a save whose reply is
 * lost is looked up (twice, a moment apart) before staff are told it can be retried. Drafts are never issued here.
 */
class DraftInvoiceService(
    private val gateway: JobsGateway,
    private val pause: suspend (Long) -> Unit = { delay(it) },
    private val newToken: () -> String = { UUID.randomUUID().toString() }
) {
    private sealed interface Lookup {
        data class Found(val context: InvoiceContext) : Lookup
        data class Failed(val message: String, val offline: Boolean) : Lookup
        data object AuthRequired : Lookup
    }

    private suspend fun lookup(jobId: String): Lookup = when (val r = gateway.invoiceRecords()) {
        is JobsResult.Success -> runCatching { InvoiceContext.parse(r.value, jobId) }
            .fold({ Lookup.Found(it) }, { Lookup.Failed("The server returned an unexpected response.", offline = false) })
        is JobsResult.Failure -> Lookup.Failed(r.message, r.connectionUnavailable)
        JobsResult.AuthRequired -> Lookup.AuthRequired
    }

    /** Reopens this job's saved draft, refuses when it is already invoiced, or prepares a new review. */
    suspend fun open(jobId: String, bookingReference: String?): DraftOpen {
        val context = when (val l = lookup(jobId)) {
            is Lookup.Found -> l.context
            is Lookup.Failed -> return DraftOpen.Failed(
                if (l.offline) "Connect to the internet to review charges. The app first checks the server for an invoice already made for this job."
                else l.message
            )
            Lookup.AuthRequired -> return DraftOpen.AuthRequired
        }
        context.blockingInvoice?.let { return DraftOpen.Blocked(blockedMessage(it)) }
        context.openDraft?.let { draft ->
            val review = ChargeReviewJson.fromSavedRecord(draft.record, context.customers)
            return DraftOpen.Ready(
                ChargeReviewSession(
                    review = review, gst = context.gst, defaultTax = context.defaultTax,
                    attemptToken = ChargeReviewJson.attemptToken(draft.internal) ?: newToken(),
                    savedInvoice = draft, phase = SavePhase.SAVED, customers = context.customers,
                    notice = "Reopened draft ${draft.number} saved for this job. Changes update the same draft.",
                    discrepancy = discrepancy(review, context.gst, draft)
                )
            )
        }
        return when (val r = gateway.invoiceDraft(jobId)) {
            is JobsResult.Success -> runCatching { ChargeReviewJson.fromDraft(r.value, bookingReference, context.customers) }.fold(
                { DraftOpen.Ready(ChargeReviewSession(it.copy(jobId = jobId), context.gst, context.defaultTax, newToken(), customers = context.customers)) },
                { DraftOpen.Failed("The server returned an unexpected draft.") }
            )
            is JobsResult.Failure -> DraftOpen.Failed(r.message)
            JobsResult.AuthRequired -> DraftOpen.AuthRequired
        }
    }

    suspend fun save(session: ChargeReviewSession): DraftSave {
        val errors = session.review.validate()
        if (errors.isNotEmpty()) return DraftSave.Rejected(editing(session), errors.joinToString("\n"))
        val existingId = session.savedInvoice?.id
        return if (existingId != null) update(session, existingId) else create(session)
    }

    private suspend fun create(session: ChargeReviewSession): DraftSave {
        val jobId = session.review.jobId
        // Check first: an earlier attempt may have landed, or someone else may have drafted this job meanwhile.
        when (val l = lookup(jobId)) {
            is Lookup.Found -> {
                l.context.findAttempt(session.attemptToken)?.let {
                    return adopt(session, l.context, it, "This draft was already saved as ${it.number}. Nothing was duplicated.")
                }
                l.context.blockingInvoice?.let { return DraftSave.Rejected(editing(session), blockedMessage(it)) }
                l.context.openDraft?.let {
                    return DraftSave.Rejected(
                        editing(session),
                        "Draft ${it.number} was saved for this job from another session. Close this review and open the job again to edit that draft."
                    )
                }
            }
            is Lookup.Failed -> return DraftSave.NotSaved(
                editing(session),
                if (l.offline) "Not saved. Connect to the internet and save again." else "Not saved. ${l.message}"
            )
            Lookup.AuthRequired -> return DraftSave.AuthRequired(editing(session))
        }
        val input = ChargeReviewJson.toInvoiceInput(session.review, session.attemptToken)
        return when (val r = gateway.saveInvoiceDraft(input, ChargeReviewJson.newCustomer(session.review))) {
            is JobsResult.Success -> confirm(session, idFrom(r.value))
            is JobsResult.Failure ->
                if (r.connectionUnavailable) resolveLostCreate(session)
                else resolveFailedCreate(session, r.message)
            JobsResult.AuthRequired -> DraftSave.AuthRequired(editing(session))
        }
    }

    /** Updating a saved draft writes the same record again, so retrying it can never duplicate anything. */
    private suspend fun update(session: ChargeReviewSession, id: String): DraftSave {
        // A draft saved with a new customer whose read-back failed has no customer id yet. The server created that
        // customer with the draft, so its id is read back first; a new customer is never sent again on update.
        val current = if (session.review.customer.isNew) when (val l = lookup(session.review.jobId)) {
            is Lookup.Found -> l.context.findId(id)?.let { withServerCustomer(session, l.context, it) }
                ?: return DraftSave.Rejected(editing(session), "The saved draft could not be found. Close this review and open the job again.")
            is Lookup.Failed -> return DraftSave.NotSaved(
                editing(session),
                if (l.offline) "Not saved. Connect to the internet and save again." else "Not saved. ${l.message}"
            )
            Lookup.AuthRequired -> return DraftSave.AuthRequired(editing(session))
        } else session
        val input = ChargeReviewJson.toInvoiceInput(current.review, attemptToken = null)
        return when (val r = gateway.updateInvoiceDraft(id, input)) {
            is JobsResult.Success -> confirm(current, id)
            is JobsResult.Failure ->
                if (r.connectionUnavailable) DraftSave.NotSaved(
                    editing(current),
                    "The update to ${current.savedInvoice?.number.orEmpty().ifBlank { "the draft" }} was not confirmed. Saving again is safe: it updates the same draft."
                ) else DraftSave.Rejected(editing(current), r.message)
            JobsResult.AuthRequired -> DraftSave.AuthRequired(editing(current))
        }
    }

    /**
     * The server answered with an error (for example a gateway timeout), which does not prove nothing was saved.
     * The attempt is looked up once before the error is shown.
     */
    private suspend fun resolveFailedCreate(session: ChargeReviewSession, message: String): DraftSave =
        when (val l = lookup(session.review.jobId)) {
            is Lookup.Found -> l.context.findAttempt(session.attemptToken)?.let {
                adopt(session, l.context, it, "The server reported an error, but it had saved this draft as ${it.number}. Nothing was duplicated.")
            } ?: DraftSave.Rejected(editing(session), "$message Saving again checks the server first and will not create a second draft.")
            is Lookup.Failed -> DraftSave.Unknown(
                session.copy(phase = SavePhase.UNKNOWN, notice = null),
                "The server reported an error ($message) and could not be checked afterwards. " +
                    "Saving again checks the server first and will not create a second draft."
            )
            Lookup.AuthRequired -> DraftSave.AuthRequired(editing(session))
        }

    private suspend fun resolveLostCreate(session: ChargeReviewSession): DraftSave {
        repeat(LOOKUPS_AFTER_LOST_REPLY) { attempt ->
            if (attempt > 0) pause(RECHECK_DELAY_MS)
            when (val l = lookup(session.review.jobId)) {
                is Lookup.Found -> l.context.findAttempt(session.attemptToken)?.let {
                    return adopt(session, l.context, it, "The connection dropped, but the server had already saved this draft as ${it.number}. Nothing was duplicated.")
                }
                is Lookup.Failed -> return DraftSave.Unknown(
                    session.copy(phase = SavePhase.UNKNOWN, notice = null),
                    "The connection dropped while saving, so the app cannot yet tell whether the draft was saved. " +
                        "Saving again checks the server first and will not create a second draft."
                )
                Lookup.AuthRequired -> return DraftSave.AuthRequired(editing(session))
            }
        }
        return DraftSave.NotSaved(
            editing(session),
            "The server has no record of this draft yet. Saving again checks the server first and will not create a second draft."
        )
    }

    /** After a successful save, reads the draft back so its server totals, number and customer are the ones shown. */
    private suspend fun confirm(session: ChargeReviewSession, id: String?): DraftSave {
        val l = lookup(session.review.jobId)
        val found = (l as? Lookup.Found)?.let { found ->
            (id?.let { found.context.findId(it) } ?: found.context.findAttempt(session.attemptToken))?.let { found.context to it }
        }
        if (found != null) return adopt(session, found.first, found.second, "Draft ${found.second.number} saved. Nothing has been issued or sent.")
        val placeholder = id?.let { JobInvoice(it, "", "Draft", "", null, emptyList(), JSONObject()) }
        return DraftSave.Saved(
            session.copy(
                savedInvoice = placeholder ?: session.savedInvoice, phase = SavePhase.SAVED, discrepancy = null,
                notice = "Draft saved. The server totals could not be loaded; check the draft in Invoices before issuing."
            )
        )
    }

    /** Takes the server's stored draft as the truth: its id, number, customer and totals. */
    private fun adopt(session: ChargeReviewSession, context: InvoiceContext, invoice: JobInvoice, notice: String): DraftSave.Saved {
        val adopted = withServerCustomer(session, context, invoice)
        return DraftSave.Saved(
            adopted.copy(
                gst = context.gst, defaultTax = context.defaultTax, savedInvoice = invoice,
                phase = SavePhase.SAVED, notice = notice, discrepancy = discrepancy(adopted.review, session.gst, invoice)
            )
        )
    }

    /** The stored draft's customer and fields, keeping the lines and edits in this review. */
    private fun withServerCustomer(session: ChargeReviewSession, context: InvoiceContext, invoice: JobInvoice): ChargeReviewSession {
        val data = invoice.record.optJSONObject("data") ?: JSONObject()
        val customerId = data.optString("customerId").ifBlank { null }
        val review = session.review.copy(
            customer = if (customerId != null) session.review.customer.copy(
                existingId = customerId,
                name = context.customers[customerId]?.ifBlank { null } ?: session.review.customer.name
            ) else session.review.customer,
            baseInputJson = data.toString()
        )
        return session.copy(review = review, customers = context.customers)
    }

    /** Compares the server's saved total with the preview staff saw (calculated with [previewGst]). */
    private fun discrepancy(review: ChargeReview, previewGst: GstRegistration, invoice: JobInvoice): String? {
        val serverText = invoice.totals?.total ?: return null
        val server = serverText.toBigDecimalOrNull() ?: return null
        val preview = ChargeBreakdown.of(review, previewGst).total.toBigDecimal()
        if (server.compareTo(preview) == 0) return null
        return "The server calculated a total of $$serverText, but this review previewed $${preview.toPlainString()}. " +
            "The server's total is the one on the invoice. Check the rates, GST settings and lines before issuing."
    }

    private fun editing(session: ChargeReviewSession) =
        session.copy(phase = if (session.savedInvoice != null) SavePhase.SAVED else SavePhase.EDITING)

    private fun idFrom(body: String): String? =
        runCatching { JSONObject(body).optString("id") }.getOrNull()?.takeIf { it.isNotBlank() }

    private fun blockedMessage(invoice: JobInvoice) =
        "Invoice ${invoice.number} (${invoice.status}) already exists for this job, so another draft is not created. " +
            "Open it from Invoices. Correcting an issued invoice is not available in the app yet."

    companion object {
        const val RECHECK_DELAY_MS = 3_000L
        private const val LOOKUPS_AFTER_LOST_REPLY = 2
    }
}
