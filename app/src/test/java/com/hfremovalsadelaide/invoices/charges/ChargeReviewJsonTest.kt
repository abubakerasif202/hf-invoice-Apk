package com.hfremovalsadelaide.invoices.charges

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ChargeReviewJsonTest {

    /** Shape of GET /api/jobs/:id/invoice-draft for a completed, rate-card priced job (synthetic data). */
    private fun draft(): JSONObject = JSONObject(
        """
        {"status":"draft","jobId":"job-1","warnings":["Crew changed on 2026-12-01: Sam left 16:30. Confirm the movers charged for that day."],
         "newCustomer":{"kind":"Individual","name":"Synthetic Customer","contact":"","email":"","phone":"0400 000 000","address":"","abn":"","notes":""},
         "workingMinutes":540,"waitingMinutes":0,
         "input":{"number":"","customerId":"","issued":"2026-12-01","due":"2026-12-01","serviceFrom":"2026-12-01","serviceTo":"2026-12-01",
           "job":"job-1","pickup":"1 Test St, Prospect","delivery":"2 Test Rd, Norwood","description":"","terms":"Pay by the due date","notes":"",
           "internal":"Created from job job-1","rateCardId":"rc-4",
           "days":[{"date":"2026-12-01","start":"10:00","finish":"19:00","breakMinutes":0,"increment":1,"hours":"","rate":"238","movers":4,
             "truck":"HR Truck","callHours":"1","callFee":"0","tax":"exclusive","note":"Crew changes: Sam left 16:30"}],
           "items":[{"description":"Packing · Fridge (wrap)","quantity":"1","unit":"item","rate":"35","tax":"exclusive","discount":false,"note":""}]}}
        """.trimIndent()
    )

    @Test
    fun `a server draft becomes a review with time-log hours, rate-card rate and a separate call-out`() {
        val r = ChargeReviewJson.fromDraft(draft(), bookingReference = "TEST-0001", customers = emptyMap())

        assertTrue(r.customer.isNew); assertEquals("Synthetic Customer", r.customer.name); assertEquals("0400 000 000", r.customer.phone)
        assertEquals("TEST-0001", r.jobReference); assertEquals("2026-12-01", r.serviceDate)
        val s = r.segments.single()
        assertEquals(FigureSource.TIME_LOG, s.timeSource); assertEquals(FigureSource.RATE_CARD, s.rateSource)
        assertEquals("0", s.hoursOverride.ifBlank { "0" })
        assertEquals(CallOut("1", "0", FigureSource.RATE_CARD), r.callOut)
        assertEquals(FigureSource.BOOKING, r.extras.single().source)
        assertEquals(1, r.warnings.size)
    }

    @Test
    fun `the invoice input keeps untouched fields and puts call-out on the first labour row only`() {
        val r = ChargeReviewJson.fromDraft(draft(), "TEST-0001", emptyMap())
            .splitSegment(0, "16:30", 2, "148", FigureSource.RATE_CARD)
        val input = ChargeReviewJson.toInvoiceInput(r, attemptToken = "attempt-123")

        val days = input.getJSONArray("days")
        assertEquals(2, days.length())
        assertEquals("1", days.getJSONObject(0).getString("callHours")); assertEquals("0", days.getJSONObject(1).getString("callHours"))
        assertEquals(4, days.getJSONObject(0).getInt("movers")); assertEquals(2, days.getJSONObject(1).getInt("movers"))
        assertEquals("148", days.getJSONObject(1).getString("rate"))
        assertEquals("1 Test St, Prospect", input.getString("pickup")); assertEquals("Pay by the due date", input.getString("terms"))
        assertEquals("job-1", input.getString("job")); assertEquals("TEST-0001", input.getString("description"))
        assertEquals("", input.getString("customerId"))
        assertTrue(input.getString("internal").contains("attempt-123"))
        assertEquals("2026-12-01", input.getString("serviceFrom")); assertEquals("2026-12-01", input.getString("serviceTo"))
    }

    @Test
    fun `the attempt token is replaced, never stacked`() {
        val r = ChargeReviewJson.fromDraft(draft(), null, emptyMap())
        val first = ChargeReviewJson.toInvoiceInput(r, "attempt-1")
        val again = ChargeReviewJson.toInvoiceInput(r.copy(baseInputJson = first.toString()), "attempt-2")
        assertEquals("Created from job job-1 · draft attempt attempt-2", again.getString("internal"))
        assertEquals("attempt-2", ChargeReviewJson.attemptToken(again.getString("internal")))
    }

    @Test
    fun `scenario 3 - reopening a saved draft preserves every line`() {
        val original = ChargeReviewJson.fromDraft(draft(), "TEST-0001", emptyMap())
            .splitSegment(0, "16:30", 2, "148", FigureSource.RATE_CARD)
            .withExtras(listOf(ExtraCharge("Wrapping", "1", "", "200", TaxTreatment.EXCLUSIVE, source = FigureSource.MANUAL)))
        val saved = ChargeReviewJson.toInvoiceInput(original, "attempt-1").put("customerId", "cust-9")
        val record = JSONObject().put("id", "inv-1").put("number", "HF-20261201-INV-012").put("status", "Draft").put("data", saved)

        val reopened = ChargeReviewJson.fromSavedRecord(record, customers = mapOf("cust-9" to "Synthetic Customer"))

        assertEquals(original.segments.map { listOf(it.start, it.finish, it.movers, it.rate, it.breakMinutes) },
            reopened.segments.map { listOf(it.start, it.finish, it.movers, it.rate, it.breakMinutes) })
        assertEquals(original.callOut.hours, reopened.callOut.hours)
        assertEquals(listOf("Wrapping"), reopened.extras.map { it.description })
        assertEquals(TaxTreatment.EXCLUSIVE, reopened.extras.single().tax)
        assertEquals("cust-9", reopened.customer.existingId); assertEquals("Synthetic Customer", reopened.customer.name)
        assertTrue(reopened.segments.all { it.timeSource == FigureSource.SAVED_DRAFT && it.rateSource == FigureSource.SAVED_DRAFT })
        assertEquals(
            ChargeBreakdown.of(original, GstRegistration.REGISTERED).total,
            ChargeBreakdown.of(reopened, GstRegistration.REGISTERED).total
        )
    }

    /** A saved two-day draft made on the web, where each added day carries its own call-out (verifier B1). */
    private val twoDayCallOut = JSONObject(
        """{"data":{"customerId":"c1","job":"job-1","serviceFrom":"2026-12-01","serviceTo":"2026-12-02","internal":"Made on the web","days":[
          {"date":"2026-12-01","start":"09:00","finish":"15:00","breakMinutes":0,"increment":1,"hours":"","rate":"148","movers":2,"truck":"","callHours":"1","callFee":"0","tax":"exclusive","note":""},
          {"date":"2026-12-02","start":"09:00","finish":"15:00","breakMinutes":0,"increment":1,"hours":"","rate":"198","movers":3,"truck":"","callHours":"1","callFee":"20","tax":"none","note":""}],"items":[]}}"""
    )

    @Test
    fun `saving a reopened draft keeps call-out on the day it was recorded`() {
        val r = ChargeReviewJson.fromSavedRecord(twoDayCallOut, emptyMap()).withJobReference("REF-2")
        val days = ChargeReviewJson.toInvoiceInput(r, null).getJSONArray("days")
        assertEquals("1", days.getJSONObject(0).getString("callHours")); assertEquals("0", days.getJSONObject(0).getString("callFee"))
        assertEquals("1", days.getJSONObject(1).getString("callHours")); assertEquals("20", days.getJSONObject(1).getString("callFee"))
        assertEquals("198", days.getJSONObject(1).getString("rate")); assertEquals("none", days.getJSONObject(1).getString("tax"))
        // Golden total from the server's calculate() for this record.
        assertEquals("2545.60", ChargeBreakdown.of(r, GstRegistration.REGISTERED).total)
    }

    @Test
    fun `splitting a later day does not copy its call-out onto the new part`() {
        val r = ChargeReviewJson.fromSavedRecord(twoDayCallOut, emptyMap()).splitSegment(1, "12:00", 2, "148", FigureSource.MANUAL)
        val days = ChargeReviewJson.toInvoiceInput(r, null).getJSONArray("days")
        assertEquals(listOf("1", "1", "0"), (0 until days.length()).map { days.getJSONObject(it).getString("callHours") })
    }

    @Test
    fun `removing the first day keeps the call-out recorded on the next day`() {
        val r = ChargeReviewJson.fromSavedRecord(twoDayCallOut, emptyMap()).removeSegment(0)
        assertEquals(CallOut("1", "20", FigureSource.SAVED_DRAFT), r.callOut)
        val day = ChargeReviewJson.toInvoiceInput(r, null).getJSONArray("days").getJSONObject(0)
        assertEquals("1", day.getString("callHours")); assertEquals("20", day.getString("callFee"))
    }

    @Test
    fun `a draft made on the web keeps its internal notes when updated without a token`() {
        val r = ChargeReviewJson.fromSavedRecord(twoDayCallOut, emptyMap())
        assertEquals("Made on the web", ChargeReviewJson.toInvoiceInput(r, null).getString("internal"))
    }

    @Test
    fun `overnight and fixed-price drafts keep their service end date`() {
        val overnight = JSONObject(
            """{"jobId":"j8","input":{"customerId":"c1","job":"j8","serviceFrom":"2026-12-01","serviceTo":"2026-12-02","internal":"",
            "days":[{"date":"2026-12-01","start":"22:00","finish":"02:00","breakMinutes":0,"increment":1,"hours":"","rate":"148","movers":2,"truck":"","callHours":"0","callFee":"0","tax":"exclusive","note":""}],"items":[]}}"""
        )
        val fixed = JSONObject(
            """{"jobId":"j9","newCustomer":{"name":"Pat"},"input":{"customerId":"","job":"j9","serviceFrom":"2026-12-01","serviceTo":"2026-12-02","internal":"","segment":"interstate",
            "days":[],"items":[{"description":"Agreed fixed price","quantity":"1","unit":"fixed","rate":"3000","tax":"inclusive","discount":false,"note":""}]}}"""
        )
        listOf(overnight, fixed).forEach { d ->
            val sent = ChargeReviewJson.toInvoiceInput(ChargeReviewJson.fromDraft(d, "B-1", mapOf("c1" to "X")), "t")
            assertEquals("2026-12-01", sent.getString("serviceFrom")); assertEquals("2026-12-02", sent.getString("serviceTo"))
        }
        // Moving the service date keeps the overnight span.
        val moved = ChargeReviewJson.fromDraft(overnight, null, emptyMap()).withServiceDate("2026-12-05")
        val sent = ChargeReviewJson.toInvoiceInput(moved, null)
        assertEquals("2026-12-05", sent.getString("serviceFrom")); assertEquals("2026-12-06", sent.getString("serviceTo"))
    }

    @Test
    fun `a new customer is sent only when there is no existing customer id`() {
        val r = ChargeReviewJson.fromDraft(draft(), null, emptyMap())
        assertEquals("Synthetic Customer", ChargeReviewJson.newCustomer(r)?.getString("name"))
        assertNull(ChargeReviewJson.newCustomer(r.withCustomer(r.customer.copy(existingId = "cust-9"))))
    }

    @Test
    fun `invoice context finds only this job's invoices, with server totals and the attempt token`() {
        val manage = JSONObject()
            .put("config", JSONObject().put("gst", "registered").put("defaultTax", "exclusive"))
            .put("customers", JSONArray().put(JSONObject().put("id", "cust-9").put("data", JSONObject().put("name", "Synthetic Customer"))))
            .put(
                "records", JSONArray()
                    .put(record("inv-1", "Draft", "job-1", "Created from job job-1 · draft attempt a-1", "871.20"))
                    .put(record("inv-2", "Issued", "job-2", "", "100.00"))
                    .put(record("inv-3", "Void", "job-1", "", "50.00"))
            )
        val ctx = InvoiceContext.parse(manage, jobId = "job-1")

        assertEquals(GstRegistration.REGISTERED, ctx.gst); assertEquals(TaxTreatment.EXCLUSIVE, ctx.defaultTax)
        assertEquals(listOf("inv-1", "inv-3"), ctx.jobInvoices.map { it.id })
        assertEquals("inv-1", ctx.openDraft?.id); assertNull(ctx.blockingInvoice)
        assertEquals("871.20", ctx.jobInvoices.first().totals?.total)
        assertEquals("inv-1", ctx.findAttempt("a-1")?.id); assertNull(ctx.findAttempt("a-2"))
        assertEquals("Synthetic Customer", ctx.customers["cust-9"])
    }

    @Test
    fun `an issued or paid invoice for the job blocks a new draft`() {
        val manage = JSONObject().put("config", JSONObject()).put("customers", JSONArray())
            .put("records", JSONArray().put(record("inv-4", "Partially Paid", "job-1", "", "10.00")))
        val ctx = InvoiceContext.parse(manage, "job-1")
        assertEquals("inv-4", ctx.blockingInvoice?.id); assertNull(ctx.openDraft)
        assertEquals(GstRegistration.UNCONFIRMED, ctx.gst)
        assertFalse(ctx.jobInvoices.isEmpty())
    }

    private fun record(id: String, status: String, job: String, internal: String, total: String) = JSONObject()
        .put("id", id).put("number", "HF-$id").put("status", status)
        .put("data", JSONObject().put("job", job).put("internal", internal).put("days", JSONArray()).put("items", JSONArray()))
        .put("totals", JSONObject().put("subtotal", total).put("gst", "0.00").put("total", total).put("paid", "0.00").put("balance", total))
}
