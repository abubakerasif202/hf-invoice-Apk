package com.hfremovalsadelaide.invoices.charges

import com.hfremovalsadelaide.invoices.jobs.JobsGateway
import com.hfremovalsadelaide.invoices.jobs.JobsResult
import com.hfremovalsadelaide.invoices.jobs.JobsSnapshot
import com.hfremovalsadelaide.invoices.jobs.Job
import com.hfremovalsadelaide.invoices.jobs.NotificationCategory
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DraftInvoiceServiceTest {

    /** A synthetic backend: it stores invoices like /api/manage and can lose the reply after committing. */
    private class Backend : JobsGateway {
        enum class Reply { OK, LOST_AFTER_COMMIT, LOST_BEFORE_COMMIT, REJECT, ERROR_AFTER_COMMIT }

        val invoices = linkedMapOf<String, JSONObject>()
        val customersCreated = mutableListOf<String>()
        var reply = Reply.OK
        /** Lookups that still miss a committed save, as when a serverless commit lands just after the timeout. */
        var lookupsBeforeVisible = 0
        var recordsOffline = false
        var offlineAfterSave = false
        var gst = "registered"
        private var pendingVisible: Pair<String, JSONObject>? = null
        var saves = 0
        var updates = 0

        override suspend fun invoiceDraft(id: String): JobsResult<JSONObject> = JobsResult.Success(
            JSONObject(
                """{"jobId":"$id","warnings":[],"newCustomer":{"name":"Synthetic Customer","phone":"0400 000 000"},
                "input":{"customerId":"","job":"$id","serviceFrom":"2026-12-01","serviceTo":"2026-12-01","internal":"Created from job $id","terms":"Pay by the due date",
                "days":[{"date":"2026-12-01","start":"09:00","finish":"13:00","breakMinutes":0,"increment":1,"hours":"","rate":"148","movers":2,"truck":"MR Truck","callHours":"0","callFee":"0","tax":"exclusive","note":""}],
                "items":[]}}"""
            )
        )

        override suspend fun invoiceRecords(): JobsResult<JSONObject> {
            if (recordsOffline) return JobsResult.Failure("No connection.", connectionUnavailable = true)
            pendingVisible?.let { (id, data) ->
                if (lookupsBeforeVisible-- <= 0) { invoices[id] = data; pendingVisible = null }
            }
            val records = JSONArray()
            invoices.forEach { (id, data) ->
                val b = ChargeBreakdown.of(ChargeReviewJson.fromSavedRecord(JSONObject().put("data", data), emptyMap()), GstRegistration.from(gst))
                records.put(
                    JSONObject().put("id", id).put("number", data.getString("number")).put("status", data.optString("_status", "Draft"))
                        .put("data", data).put("totals", JSONObject().put("subtotal", b.subtotal).put("gst", b.gst).put("total", b.total))
                )
            }
            return JobsResult.Success(
                JSONObject().put("config", JSONObject().put("gst", gst).put("defaultTax", "exclusive"))
                    .put("customers", JSONArray(customersCreated.map { JSONObject().put("id", it).put("data", JSONObject().put("name", "Synthetic Customer")) }))
                    .put("records", records)
            )
        }

        override suspend fun saveInvoiceDraft(input: JSONObject, newCustomer: JSONObject?): JobsResult<String> {
            saves++
            if (reply == Reply.REJECT) return JobsResult.Failure("Select an existing customer.")
            if (reply == Reply.LOST_BEFORE_COMMIT) return JobsResult.Failure("No connection.", connectionUnavailable = true)
            val data = JSONObject(input.toString())
            if (data.optString("customerId").isBlank() && newCustomer != null) {
                val cid = "cust-${customersCreated.size + 1}"; customersCreated += cid; data.put("customerId", cid)
            }
            val id = "inv-${invoices.size + (if (pendingVisible == null) 0 else 1) + 1}"
            data.put("number", "HF-20261201-INV-${100 + saves}")
            if (lookupsBeforeVisible > 0) pendingVisible = id to data else invoices[id] = data
            if (offlineAfterSave) recordsOffline = true
            return when (reply) {
                Reply.LOST_AFTER_COMMIT -> JobsResult.Failure("No connection.", connectionUnavailable = true)
                Reply.ERROR_AFTER_COMMIT -> JobsResult.Failure("Request failed (504).")
                else -> JobsResult.Success(JSONObject().put("id", id).toString())
            }
        }

        override suspend fun updateInvoiceDraft(id: String, input: JSONObject): JobsResult<String> {
            updates++
            val old = invoices[id] ?: return JobsResult.Failure("Invoice not found.")
            // The server validates customerId as a UUID and never creates a customer on update.
            if (input.optString("customerId").isBlank()) return JobsResult.Failure("customerId: Invalid UUID")
            invoices[id] = JSONObject(input.toString()).put("number", old.getString("number"))
            return JobsResult.Success(JSONObject().put("id", id).toString())
        }

        override suspend fun snapshot(): JobsResult<JobsSnapshot> = JobsResult.Failure("n/a")
        override suspend fun detail(id: String): JobsResult<Job> = JobsResult.Failure("n/a")
        override suspend fun sync(): JobsResult<String> = JobsResult.Failure("n/a")
        override suspend fun act(id: String, action: String): JobsResult<String> = JobsResult.Failure("n/a")
        override suspend fun correct(id: String, field: String, atIso: String, reason: String): JobsResult<String> = JobsResult.Failure("n/a")
        override suspend fun signoff(id: String, customerName: String, pngBase64: String): JobsResult<String> = JobsResult.Failure("n/a")
        override suspend fun skipSignoff(id: String, reason: String): JobsResult<String> = JobsResult.Failure("n/a")
        override suspend fun notificationPreferences(): JobsResult<Map<NotificationCategory, Boolean>> = JobsResult.Failure("n/a")
        override suspend fun savePreferences(prefs: Map<NotificationCategory, Boolean>): JobsResult<String> = JobsResult.Failure("n/a")
    }

    private val waits = mutableListOf<Long>()
    private fun service(b: Backend) = DraftInvoiceService(b, pause = { waits += it }, newToken = { "attempt-${waits.size}-${b.saves}" })

    private suspend fun open(s: DraftInvoiceService): ChargeReviewSession =
        (s.open("job-1", "TEST-0001") as DraftOpen.Ready).session

    private fun ChargeReviewSession.withWrapping() = copy(
        review = review.withExtras(listOf(ExtraCharge("Wrapping", "1", "", "200", TaxTreatment.EXCLUSIVE, source = FigureSource.MANUAL)))
    )

    @Test
    fun `scenario 3 - a save whose reply is lost is found on the server, so retrying creates no second draft`() = runTest {
        val b = Backend().apply { reply = Backend.Reply.LOST_AFTER_COMMIT }
        val s = service(b)
        val outcome = s.save(open(s).withWrapping())

        val saved = (outcome as DraftSave.Saved).session
        assertEquals(1, b.invoices.size); assertEquals(1, b.saves)
        assertEquals("inv-1", saved.savedInvoice?.id)
        assertTrue(saved.notice!!.contains("already saved", ignoreCase = true))

        b.reply = Backend.Reply.OK
        val again = s.save(saved) as DraftSave.Saved
        assertEquals(1, b.invoices.size); assertEquals(1, b.saves); assertEquals(1, b.updates)
        assertEquals("inv-1", again.session.savedInvoice?.id)
    }

    @Test
    fun `a commit that becomes visible only on the second lookup is still found before a retry is offered`() = runTest {
        val b = Backend().apply { reply = Backend.Reply.LOST_AFTER_COMMIT; lookupsBeforeVisible = 1 }
        val s = service(b)
        val outcome = s.save(open(s))
        assertTrue(outcome is DraftSave.Saved)
        assertEquals(listOf(DraftInvoiceService.RECHECK_DELAY_MS), waits)
        assertEquals(1, b.invoices.size)
    }

    @Test
    fun `a save that never reached the server is reported as not saved only after two lookups`() = runTest {
        val b = Backend().apply { reply = Backend.Reply.LOST_BEFORE_COMMIT }
        val s = service(b)
        val outcome = s.save(open(s))
        assertTrue(outcome is DraftSave.NotSaved)
        assertEquals(1, waits.size)
        b.reply = Backend.Reply.OK
        val retried = s.save((outcome as DraftSave.NotSaved).session) as DraftSave.Saved
        assertEquals(1, b.invoices.size); assertEquals("inv-1", retried.session.savedInvoice?.id)
    }

    @Test
    fun `when the server cannot be reached to check, the outcome is unknown and retry checks first`() = runTest {
        val b = Backend().apply { reply = Backend.Reply.LOST_AFTER_COMMIT; offlineAfterSave = true }
        val s = service(b)
        val unknown = s.save(open(s))
        assertTrue(unknown is DraftSave.Unknown)
        assertEquals(1, b.saves)

        b.recordsOffline = false; b.reply = Backend.Reply.OK
        val resolved = s.save((unknown as DraftSave.Unknown).session) as DraftSave.Saved
        assertEquals(1, b.saves); assertEquals(1, b.invoices.size)
        assertEquals("inv-1", resolved.session.savedInvoice?.id)
    }

    @Test
    fun `after the first save the server's customer is used, so later saves never create another customer`() = runTest {
        val b = Backend()
        val s = service(b)
        val saved = (s.save(open(s)) as DraftSave.Saved).session
        assertEquals("cust-1", saved.review.customer.existingId)
        s.save(saved.copy(review = saved.review.withJobReference("TEST-0001 corrected")))
        assertEquals(listOf("cust-1"), b.customersCreated)
        assertEquals("TEST-0001 corrected", b.invoices.getValue("inv-1").getString("description"))
    }

    @Test
    fun `scenario 3 - reopening the job's saved draft restores its breakdown instead of drafting again`() = runTest {
        val b = Backend()
        val s = service(b)
        s.save(open(s).withWrapping())

        val reopened = (s.open("job-1", "TEST-0001") as DraftOpen.Ready).session
        assertEquals("inv-1", reopened.savedInvoice?.id)
        assertEquals(listOf("Wrapping"), reopened.review.extras.map { it.description })
        assertEquals("871.20", ChargeBreakdown.of(reopened.review, reopened.gst).total)
        assertEquals("871.20", reopened.savedInvoice?.totals?.total)
    }

    @Test
    fun `an issued invoice for the job blocks a second draft`() = runTest {
        val b = Backend()
        val s = service(b)
        s.save(open(s))
        b.invoices.getValue("inv-1").put("_status", "Issued")
        val blocked = s.open("job-1", "TEST-0001")
        assertTrue(blocked is DraftOpen.Blocked)
        assertTrue((blocked as DraftOpen.Blocked).message.contains("HF-20261201-INV-101"))
    }

    @Test
    fun `the saved server totals are the authority and a difference from the preview is surfaced`() = runTest {
        val b = Backend()
        val s = service(b)
        val session = open(s).withWrapping()
        b.gst = "unregistered"
        val saved = (s.save(session) as DraftSave.Saved).session
        assertEquals("792.00", saved.savedInvoice?.totals?.total)
        assertTrue(saved.discrepancy!!.contains("871.20") && saved.discrepancy!!.contains("792.00"))
    }

    @Test
    fun `a server rejection is shown and nothing is counted as saved`() = runTest {
        val b = Backend().apply { reply = Backend.Reply.REJECT }
        val s = service(b)
        val outcome = s.save(open(s))
        assertTrue(outcome is DraftSave.Rejected)
        assertEquals(
            "Select an existing customer. Saving again checks the server first and will not create a second draft.",
            (outcome as DraftSave.Rejected).message
        )
        assertTrue(b.invoices.isEmpty()); assertTrue(waits.isEmpty())
    }

    @Test
    fun `invalid charges are refused before anything is sent`() = runTest {
        val b = Backend()
        val s = service(b)
        val bad = open(s).let { it.copy(review = it.review.updateSegment(0) { seg -> seg.copy(rate = "") }) }
        assertTrue(s.save(bad) is DraftSave.Rejected)
        assertEquals(0, b.saves)
    }

    @Test
    fun `a new draft is not sent unless the server can first be checked for an earlier attempt`() = runTest {
        val b = Backend()
        val s = service(b)
        val session = open(s)
        b.recordsOffline = true
        val outcome = s.save(session)
        assertTrue(outcome is DraftSave.NotSaved)
        assertEquals(0, b.saves)
    }

    @Test
    fun `a draft created elsewhere for the job since the review opened is not duplicated`() = runTest {
        val b = Backend()
        val s = service(b)
        val mine = open(s)
        val theirs = open(service(b)).copy(attemptToken = "someone-else")
        s.save(theirs)
        val outcome = s.save(mine)
        assertTrue(outcome is DraftSave.Rejected)
        assertEquals(1, b.invoices.size)
    }

    @Test
    fun `a confirmed save whose read-back failed can still be updated without a second customer`() = runTest {
        val b = Backend().apply { offlineAfterSave = true }
        val s = service(b)
        val saved = (s.save(open(s)) as DraftSave.Saved).session
        assertTrue(saved.review.customer.isNew)

        b.recordsOffline = false
        val updated = s.save(saved.copy(review = saved.review.withJobReference("REF-2"))) as DraftSave.Saved
        assertEquals("cust-1", updated.session.review.customer.existingId)
        assertEquals(listOf("cust-1"), b.customersCreated); assertEquals(1, b.invoices.size); assertEquals(1, b.updates)
        assertEquals("cust-1", b.invoices.getValue("inv-1").getString("customerId"))
    }

    @Test
    fun `a server error after the draft was committed is found instead of reported as not saved`() = runTest {
        val b = Backend().apply { reply = Backend.Reply.ERROR_AFTER_COMMIT }
        val s = service(b)
        val outcome = s.save(open(s))
        assertTrue(outcome is DraftSave.Saved)
        assertEquals(1, b.invoices.size)
    }

    @Test
    fun `the customer can be changed to another existing customer`() = runTest {
        val b = Backend().apply { customersCreated += "cust-7" }
        val s = service(b)
        val session = open(s)
        assertEquals("Synthetic Customer", session.customers["cust-7"])

        val picked = session.copy(review = session.review.withCustomer(ReviewCustomer("cust-7", "Synthetic Customer", "", "", FigureSource.MANUAL)))
        assertTrue(s.save(picked) is DraftSave.Saved)
        assertEquals("cust-7", b.invoices.getValue("inv-1").getString("customerId"))
        assertEquals("no customer is created when an existing one is chosen", listOf("cust-7"), b.customersCreated)
    }

    @Test
    fun `opening needs the server, so an existing draft is never missed while offline`() = runTest {
        val b = Backend().apply { recordsOffline = true }
        val opened = service(b).open("job-1", "TEST-0001")
        assertTrue(opened is DraftOpen.Failed)
        assertNull((opened as? DraftOpen.Ready)?.session)
    }
}
