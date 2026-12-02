package com.hfremovalsadelaide.invoices.charges

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChargeReviewTest {

    private val logged = LabourSegment(
        date = "2026-12-01", start = "10:00", finish = "19:00", breakMinutes = 0, hoursOverride = "",
        movers = 4, rate = "238", truck = "HR Truck", tax = TaxTreatment.EXCLUSIVE,
        timeSource = FigureSource.TIME_LOG, rateSource = FigureSource.RATE_CARD, moversSource = FigureSource.BOOKING
    )

    private fun review(vararg segments: LabourSegment) = ChargeReview(
        jobId = "job-1",
        customer = ReviewCustomer(null, "Synthetic Customer", "", "", FigureSource.BOOKING),
        jobReference = "TEST-0001", serviceDate = "2026-12-01", segments = segments.toList(),
        callOut = CallOut.NONE, extras = emptyList()
    )

    @Test
    fun `scenario 2 - splitting 10am to 7pm at 4_30pm gives 6_5 and 2_5 hours`() {
        val split = review(logged).splitSegment(0, "16:30", movers = 2, rate = "148", rateSource = FigureSource.RATE_CARD)

        assertEquals(listOf("10:00" to "16:30", "16:30" to "19:00"), split.segments.map { it.start to it.finish })
        assertEquals(listOf(4, 2), split.segments.map { it.movers })
        assertEquals(listOf("6.5", "2.5"), split.segments.map { it.hours().stripTrailingZeros().toPlainString() })
        assertEquals(FigureSource.RATE_CARD, split.segments[1].rateSource)
        assertEquals(FigureSource.MANUAL, split.segments[1].moversSource)
        assertTrue(split.validate().isEmpty())
    }

    @Test
    fun `a split keeps the recorded break on the first segment when it fits`() {
        val split = review(logged.copy(breakMinutes = 30)).splitSegment(0, "16:30", 2, "148", FigureSource.MANUAL)
        assertEquals(listOf(30, 0), split.segments.map { it.breakMinutes })
    }

    @Test
    fun `a split outside the segment is refused`() {
        val r = review(logged)
        assertEquals(r, r.splitSegment(0, "09:30", 2, "148", FigureSource.MANUAL))
        assertEquals(r, r.splitSegment(0, "19:00", 2, "148", FigureSource.MANUAL))
        assertEquals(r, r.splitSegment(0, "4:30pm", 2, "148", FigureSource.MANUAL))
    }

    @Test
    fun `a split clears any manual hours so each part uses its own times`() {
        val split = review(logged.copy(hoursOverride = "8")).splitSegment(0, "16:30", 2, "148", FigureSource.MANUAL)
        assertTrue(split.segments.all { it.hoursOverride.isBlank() })
    }

    @Test
    fun `scenario 1 - editing hours and adding a call-out hour is recorded as a manual edit`() {
        val edited = review(logged.copy(start = "09:00", finish = "13:00"))
            .updateSegment(0) { it.copy(hoursOverride = "3") }
            .withCallOut(CallOut(hours = "1", fee = "0", source = FigureSource.MANUAL))

        assertEquals(FigureSource.MANUAL, edited.segments[0].timeSource)
        assertEquals("3", edited.segments[0].hours().stripTrailingZeros().toPlainString())
        assertEquals("1", edited.callOut.hours)
    }

    @Test
    fun `changing the service date moves the labour lines on that date`() {
        val moved = review(logged, logged.copy(start = "19:00", finish = "20:00", date = "2026-12-02")).withServiceDate("2026-12-03")
        assertEquals(listOf("2026-12-03", "2026-12-02"), moved.segments.map { it.date })
        assertEquals("2026-12-03", moved.serviceDate)
    }

    @Test
    fun `validation names each problem the server would reject`() {
        val bad = review(logged.copy(breakMinutes = 600, rate = "abc", movers = 0))
            .withExtras(listOf(ExtraCharge("", "1", "", "200", TaxTreatment.EXCLUSIVE, source = FigureSource.MANUAL)))
            .withCustomer(ReviewCustomer(null, " ", "", "", FigureSource.MANUAL))
        val errors = bad.validate()
        assertTrue(errors.any { it.contains("customer", ignoreCase = true) })
        assertTrue(errors.any { it.contains("break", ignoreCase = true) })
        assertTrue(errors.any { it.contains("rate", ignoreCase = true) })
        assertTrue(errors.any { it.contains("movers", ignoreCase = true) })
        assertTrue(errors.any { it.contains("description", ignoreCase = true) })
    }

    @Test
    fun `a review with nothing chargeable is not valid`() {
        assertFalse(review().validate().isEmpty())
    }
}
