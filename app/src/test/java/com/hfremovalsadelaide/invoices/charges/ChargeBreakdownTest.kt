package com.hfremovalsadelaide.invoices.charges

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Expected figures are golden values produced by the backend's own `lib/money.ts` `calculate()` on the same
 * inputs (hf-invoice-generator origin/main 6dd35ec). The preview must agree with the server to the cent.
 */
class ChargeBreakdownTest {

    private fun seg(
        start: String,
        finish: String,
        rate: String = "148",
        movers: Int = 2,
        hours: String = "",
        breakMinutes: Int = 0,
        tax: TaxTreatment = TaxTreatment.EXCLUSIVE
    ) = LabourSegment(
        date = "2026-12-01", start = start, finish = finish, breakMinutes = breakMinutes, hoursOverride = hours,
        movers = movers, rate = rate, truck = "MR Truck", tax = tax,
        timeSource = FigureSource.TIME_LOG, rateSource = FigureSource.RATE_CARD, moversSource = FigureSource.BOOKING
    )

    private fun review(
        segments: List<LabourSegment>,
        callOut: CallOut = CallOut.NONE,
        extras: List<ExtraCharge> = emptyList()
    ) = ChargeReview(
        jobId = "job-1",
        customer = ReviewCustomer(existingId = "c1", name = "Synthetic Customer", phone = "", email = "", source = FigureSource.BOOKING),
        jobReference = "TEST-0001", serviceDate = "2026-12-01", segments = segments, callOut = callOut, extras = extras
    )

    private fun wrapping(tax: TaxTreatment = TaxTreatment.EXCLUSIVE) =
        ExtraCharge("Wrapping", "1", "", "200", tax, source = FigureSource.MANUAL)

    @Test
    fun `scenario 1 - three working hours and one call-out hour are two lines at the approved rate`() {
        val r = review(
            listOf(seg("09:00", "13:00", hours = "3")),
            callOut = CallOut(hours = "1", fee = "0", source = FigureSource.MANUAL)
        )
        val b = ChargeBreakdown.of(r, GstRegistration.REGISTERED)

        assertEquals(listOf(LineKind.LABOUR, LineKind.CALL_OUT), b.rows.map { it.kind })
        assertEquals("3.000000", b.rows[0].quantity); assertEquals("148", b.rows[0].rate); assertEquals("444.00", b.rows[0].value)
        assertEquals("1", b.rows[1].quantity); assertEquals("148", b.rows[1].rate); assertEquals("148.00", b.rows[1].value)
        assertEquals("592.00", b.subtotal); assertEquals("59.20", b.gst); assertEquals("651.20", b.total)
    }

    @Test
    fun `scenario 1 without GST registration charges no GST`() {
        val r = review(
            listOf(seg("09:00", "13:00", hours = "3", tax = TaxTreatment.NONE)),
            callOut = CallOut(hours = "1", fee = "0", source = FigureSource.MANUAL)
        )
        val b = ChargeBreakdown.of(r, GstRegistration.UNREGISTERED)
        assertEquals("592.00", b.subtotal); assertEquals("0.00", b.gst); assertEquals("592.00", b.total)
    }

    @Test
    fun `scenario 2 - split crew gives 6_5 and 2_5 hours at each segment rate`() {
        val r = review(listOf(seg("10:00", "16:30", rate = "238", movers = 4), seg("16:30", "19:00", rate = "148", movers = 2)))
        val b = ChargeBreakdown.of(r, GstRegistration.REGISTERED)

        assertEquals(listOf("6.500000", "2.500000"), b.rows.map { it.quantity })
        assertEquals(listOf("1547.00", "370.00"), b.rows.map { it.value })
        assertEquals("1917.00", b.subtotal); assertEquals("191.70", b.gst); assertEquals("2108.70", b.total)
        assertEquals("9", b.hours.stripTrailingZeros().toPlainString())
    }

    @Test
    fun `scenario 2 with a recorded break on the first segment`() {
        val r = review(listOf(seg("10:00", "16:30", rate = "238", movers = 4, breakMinutes = 30), seg("16:30", "19:00", rate = "148", movers = 2)))
        val b = ChargeBreakdown.of(r, GstRegistration.REGISTERED)
        assertEquals(listOf("1428.00", "370.00"), b.rows.map { it.value })
        assertEquals("1798.00", b.subtotal); assertEquals("179.80", b.gst); assertEquals("1977.80", b.total)
    }

    @Test
    fun `scenario 3 - wrapping is its own line with exclusive GST`() {
        val b = ChargeBreakdown.of(review(listOf(seg("09:00", "13:00")), extras = listOf(wrapping())), GstRegistration.REGISTERED)
        assertEquals(LineKind.EXTRA, b.rows.last().kind)
        assertEquals("Wrapping", b.rows.last().description); assertEquals("200.00", b.rows.last().value)
        assertEquals("792.00", b.subtotal); assertEquals("79.20", b.gst); assertEquals("871.20", b.total)
    }

    @Test
    fun `scenario 3 - GST-inclusive wrapping and labour`() {
        val b = ChargeBreakdown.of(
            review(listOf(seg("09:00", "13:00", tax = TaxTreatment.INCLUSIVE)), extras = listOf(wrapping(TaxTreatment.INCLUSIVE))),
            GstRegistration.REGISTERED
        )
        assertEquals("720.00", b.subtotal); assertEquals("72.00", b.gst); assertEquals("792.00", b.total)
    }

    @Test
    fun `unconfirmed GST registration treats every line as no GST, like the server`() {
        val b = ChargeBreakdown.of(review(listOf(seg("09:00", "13:00")), extras = listOf(wrapping())), GstRegistration.UNCONFIRMED)
        assertTrue(b.rows.all { it.tax == TaxTreatment.NONE })
        assertEquals("792.00", b.subtotal); assertEquals("0.00", b.gst); assertEquals("792.00", b.total)
    }

    @Test
    fun `odd minutes, call-out fee, inclusive items and a discount round exactly like the server`() {
        val r = review(
            listOf(seg("08:07", "11:58", rate = "157.5", breakMinutes = 13, tax = TaxTreatment.INCLUSIVE)),
            callOut = CallOut(hours = "0", fee = "45.55", source = FigureSource.RATE_CARD),
            extras = listOf(
                ExtraCharge("Boxes", "7", "", "3.35", TaxTreatment.INCLUSIVE, source = FigureSource.BOOKING),
                ExtraCharge("Discount", "1", "", "20", TaxTreatment.EXCLUSIVE, discount = true, source = FigureSource.MANUAL)
            )
        )
        val b = ChargeBreakdown.of(r, GstRegistration.REGISTERED)
        assertEquals(listOf("572.25", "45.55", "23.45", "-20.00"), b.rows.map { it.value })
        assertEquals("3.633333", b.rows[0].quantity)
        assertEquals(LineKind.CALL_OUT_FEE, b.rows[1].kind)
        assertEquals("562.95", b.subtotal); assertEquals("56.30", b.gst); assertEquals("619.25", b.total)
    }

    @Test
    fun `call-out is charged once, on the first labour segment, at that segment's rate`() {
        val r = review(
            listOf(seg("10:00", "16:30", rate = "238", movers = 4), seg("16:30", "19:00", rate = "148", movers = 2)),
            callOut = CallOut(hours = "1", fee = "0", source = FigureSource.RATE_CARD)
        )
        val b = ChargeBreakdown.of(r, GstRegistration.REGISTERED)
        assertEquals(listOf(LineKind.LABOUR, LineKind.CALL_OUT, LineKind.LABOUR), b.rows.map { it.kind })
        assertEquals("238", b.rows[1].rate); assertEquals("238.00", b.rows[1].value)
    }
}
