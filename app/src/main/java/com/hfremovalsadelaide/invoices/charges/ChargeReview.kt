package com.hfremovalsadelaide.invoices.charges

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Where a figure on the review came from, so staff can see what was recorded and what was typed. */
enum class FigureSource(val label: String) {
    BOOKING("Booking"),
    TIME_LOG("Time log"),
    RATE_CARD("Rate card"),
    QUOTE("Accepted quote"),
    SAVED_DRAFT("Saved draft"),
    MANUAL("Manual edit")
}

/** Line tax treatment, as stored on the invoice (`none`, `exclusive`, `inclusive`). */
enum class TaxTreatment(val server: String, val label: String) {
    NONE("none", "No GST"),
    EXCLUSIVE("exclusive", "Plus GST"),
    INCLUSIVE("inclusive", "GST included");

    companion object {
        fun from(value: String?) = entries.firstOrNull { it.server == value } ?: NONE
    }
}

/** The company's GST registration from server settings. Only `registered` charges GST. */
enum class GstRegistration(val server: String, val label: String) {
    REGISTERED("registered", "GST registered"),
    UNREGISTERED("unregistered", "Not registered for GST — no GST charged"),
    UNCONFIRMED("unconfirmed", "GST registration not confirmed in Settings — no GST charged, and the invoice cannot be issued yet");

    companion object {
        fun from(value: String?) = entries.firstOrNull { it.server == value } ?: UNCONFIRMED
    }
}

/**
 * One block of labour at one crew size and rate. A day with a crew change is two segments on the same date.
 * Times are Adelaide wall-clock `HH:mm`, exactly as the server records them on the invoice.
 */
data class LabourSegment(
    val date: String,
    val start: String,
    val finish: String,
    val breakMinutes: Int,
    val hoursOverride: String,
    val movers: Int,
    val rate: String,
    val truck: String,
    val tax: TaxTreatment,
    val note: String = "",
    val increment: Int = 1,
    val timeSource: FigureSource,
    val rateSource: FigureSource,
    val moversSource: FigureSource,
    /**
     * Call-out recorded on this day of a saved draft. Only later days use it: the first labour line is charged
     * [ChargeReview.callOut], which staff edit as one separate charge.
     */
    val callOut: CallOut = CallOut.NONE
) {
    /** Minutes between start and finish; a finish before the start runs past midnight, as on the server. */
    fun spanMinutes(): Int? {
        val a = clockMinutes(start) ?: return null
        val b = clockMinutes(finish) ?: return null
        return (b - a + MINUTES_PER_DAY) % MINUTES_PER_DAY
    }

    /** Charged working minutes: span less the unpaid break, rounded up to the increment (server `workingMinutes`). */
    fun workingMinutes(): Int? {
        val span = spanMinutes() ?: return null
        if (breakMinutes < 0 || breakMinutes > span) return null
        val step = increment.coerceAtLeast(1)
        return ((span - breakMinutes) + step - 1) / step * step
    }

    /** Charged hours: the typed hours when given, otherwise the working time. */
    fun hours(): BigDecimal {
        if (hoursOverride.isNotBlank()) return hoursOverride.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val minutes = workingMinutes() ?: return BigDecimal.ZERO
        return BigDecimal(minutes).divide(SIXTY, MathContext.DECIMAL128)
    }

    companion object {
        const val MINUTES_PER_DAY = 1440
        private val SIXTY = BigDecimal(60)
        private val CLOCK = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$")

        fun clockMinutes(value: String): Int? =
            CLOCK.matchEntire(value)?.destructured?.let { (h, m) -> h.toInt() * 60 + m.toInt() }

        fun clockText(minutes: Int): String {
            val m = ((minutes % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
            return "%02d:%02d".format(m / 60, m % 60)
        }
    }
}

/** Call-out time and fee, kept apart from working hours and charged at the rate of the labour line it is recorded on. */
data class CallOut(val hours: String, val fee: String, val source: FigureSource) {
    val isCharged: Boolean get() = (hours.toBigDecimalOrNull()?.signum() ?: 0) > 0 || (fee.toBigDecimalOrNull()?.signum() ?: 0) > 0

    companion object {
        val NONE = CallOut("0", "0", FigureSource.BOOKING)
    }
}

/** An approved extra such as wrapping, packing materials or a heavy item, charged as its own line. */
data class ExtraCharge(
    val description: String,
    val quantity: String,
    val unit: String,
    val rate: String,
    val tax: TaxTreatment,
    val discount: Boolean = false,
    val note: String = "",
    val source: FigureSource
)

/** The invoice customer: an existing record, or a new customer the server creates with the draft. */
data class ReviewCustomer(
    val existingId: String?,
    val name: String,
    val phone: String,
    val email: String,
    val source: FigureSource
) {
    val isNew: Boolean get() = existingId.isNullOrBlank()
}

/**
 * Everything staff confirm before a draft invoice is saved. Immutable: each edit returns a new review.
 * Pricing here is a preview only; the server recalculates every total when the draft is saved.
 */
data class ChargeReview(
    val jobId: String,
    val customer: ReviewCustomer,
    val jobReference: String,
    val serviceDate: String,
    val segments: List<LabourSegment>,
    val callOut: CallOut,
    val extras: List<ExtraCharge>,
    val warnings: List<String> = emptyList(),
    /** The server's draft input, kept so fields this screen does not edit (terms, addresses, notes) are preserved. */
    val baseInputJson: String = "{}",
    /** The last service date (Adelaide). Later than [serviceDate] for overnight, multi-day and some fixed-price jobs. */
    val serviceEndDate: String = ""
) {
    fun withCustomer(value: ReviewCustomer) = copy(customer = value)
    fun withJobReference(value: String) = copy(jobReference = value)
    fun withCallOut(value: CallOut) = copy(callOut = value)
    fun withExtras(value: List<ExtraCharge>) = copy(extras = value)

    /**
     * Moves the labour on the old service date to the new one; later days of a multi-day job keep their dates.
     * The service end date moves by the same number of days, so an overnight or multi-day span is kept.
     */
    fun withServiceDate(value: String) = copy(
        serviceDate = value,
        segments = segments.map { if (it.date == serviceDate) it.copy(date = value) else it },
        serviceEndDate = shiftDate(serviceEndDate, serviceDate, value)
    )

    /** The call-out charged with the labour line at [index]: the edited call-out on the first line, the recorded one later. */
    fun callOutAt(index: Int): CallOut = if (index == 0) callOut else segments.getOrNull(index)?.callOut ?: CallOut.NONE

    /** Applies an edit and records it as manual wherever the time, crew or rate changed. */
    fun updateSegment(index: Int, edit: (LabourSegment) -> LabourSegment): ChargeReview {
        val old = segments.getOrNull(index) ?: return this
        val new = edit(old)
        val timeChanged = new.start != old.start || new.finish != old.finish || new.breakMinutes != old.breakMinutes ||
            new.hoursOverride != old.hoursOverride || new.date != old.date
        val marked = new.copy(
            timeSource = if (timeChanged) FigureSource.MANUAL else new.timeSource,
            rateSource = if (new.rate != old.rate && new.rateSource == old.rateSource) FigureSource.MANUAL else new.rateSource,
            moversSource = if (new.movers != old.movers) FigureSource.MANUAL else new.moversSource
        )
        return copy(segments = segments.toMutableList().also { it[index] = marked })
    }

    /**
     * Removes a labour line. When the first line goes, a call-out recorded on the next line becomes the call-out
     * staff edit; otherwise the call-out stays with the new first line.
     */
    fun removeSegment(index: Int): ChargeReview {
        if (index !in segments.indices) return this
        val rest = segments.filterIndexed { i, _ -> i != index }
        if (index != 0 || rest.isEmpty() || !rest[0].callOut.isCharged) return copy(segments = rest)
        return copy(callOut = rest[0].callOut, segments = rest.toMutableList().also { it[0] = it[0].copy(callOut = CallOut.NONE) })
    }

    /**
     * Splits one segment at an Adelaide clock time into two, for example four movers until 16:30 and two after.
     * The recorded break stays with the first part when it fits there. Returns this review unchanged when the
     * time is not strictly inside the segment.
     */
    fun splitSegment(index: Int, at: String, movers: Int, rate: String, rateSource: FigureSource): ChargeReview {
        val seg = segments.getOrNull(index) ?: return this
        val start = LabourSegment.clockMinutes(seg.start) ?: return this
        val span = seg.spanMinutes() ?: return this
        val cut = LabourSegment.clockMinutes(at) ?: return this
        val offset = (cut - start + LabourSegment.MINUTES_PER_DAY) % LabourSegment.MINUTES_PER_DAY
        if (offset <= 0 || offset >= span) return this
        val breakOnFirst = seg.breakMinutes <= offset
        val first = seg.copy(
            finish = at, hoursOverride = "", breakMinutes = if (breakOnFirst) seg.breakMinutes else 0,
            timeSource = FigureSource.MANUAL
        )
        val second = seg.copy(
            start = at, hoursOverride = "", breakMinutes = if (breakOnFirst) 0 else seg.breakMinutes,
            movers = movers, rate = rate, note = "", callOut = CallOut.NONE,
            timeSource = FigureSource.MANUAL, rateSource = rateSource, moversSource = FigureSource.MANUAL
        )
        return copy(segments = segments.toMutableList().also { it[index] = first; it.add(index + 1, second) })
    }

    /** Problems the server would reject, phrased for staff. Empty when the draft can be saved. */
    fun validate(): List<String> = buildList {
        if (customer.isNew && customer.name.isBlank()) add("Enter the customer's name.")
        if (segments.isEmpty() && extras.isEmpty()) add("Add a labour line or a charge before saving.")
        if (!DATE.matches(serviceDate)) add("Enter the service date.")
        segments.forEachIndexed { i, s ->
            val label = "Labour ${i + 1}"
            if (!DATE.matches(s.date)) add("$label: enter a valid date.")
            val span = s.spanMinutes()
            if (span == null) add("$label: enter start and finish as HH:mm.")
            else if (s.breakMinutes < 0 || s.breakMinutes > span) add("$label: the break is longer than the time worked.")
            if (s.hoursOverride.isNotBlank() && !DECIMAL.matches(s.hoursOverride)) add("$label: enter hours as a number.")
            if (!DECIMAL.matches(s.rate)) add("$label: enter the hourly rate as a number.")
            if (s.movers !in 1..99) add("$label: movers must be between 1 and 99.")
        }
        if (!DECIMAL.matches(callOut.hours) || !DECIMAL.matches(callOut.fee)) add("Call-out: enter hours and fee as numbers.")
        if (callOut.isCharged && segments.isEmpty()) add("Call-out needs a labour line to be charged at its rate.")
        segments.forEachIndexed { i, s ->
            if (i > 0 && (!DECIMAL.matches(s.callOut.hours) || !DECIMAL.matches(s.callOut.fee))) add("Labour ${i + 1}: the recorded call-out is not a number.")
        }
        extras.forEachIndexed { i, e ->
            if (e.description.isBlank()) add("Charge ${i + 1}: enter a description.")
            if (!DECIMAL.matches(e.quantity) || !DECIMAL.matches(e.rate)) add("Charge ${i + 1}: enter quantity and amount as numbers.")
        }
    }

    companion object {
        /** The server's money and quantity format (`lib/model.ts` `decimal`). */
        val DECIMAL = Regex("^\\d{1,7}(\\.\\d{1,4})?$")
        val DATE = Regex("^\\d{4}-\\d{2}-\\d{2}$")

        /** Moves [date] by the days between [from] and [to]; returns it unchanged when any of them is not a date. */
        fun shiftDate(date: String, from: String, to: String): String = runCatching {
            val days = java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.parse(from), java.time.LocalDate.parse(to))
            java.time.LocalDate.parse(date).plusDays(days).toString()
        }.getOrDefault(date)
    }
}

enum class LineKind { LABOUR, CALL_OUT, CALL_OUT_FEE, EXTRA }

data class BreakdownRow(
    val kind: LineKind,
    val description: String,
    val quantity: String,
    val rate: String,
    val unit: String,
    val tax: TaxTreatment,
    val value: String,
    val detail: String,
    val source: FigureSource
)

/**
 * A line-for-line port of the server's `calculate()` (`lib/money.ts`) so the preview matches the invoice to the cent.
 * The server still recalculates on save and its totals are the ones that count.
 */
data class ChargeBreakdown(
    val rows: List<BreakdownRow>,
    val subtotal: String,
    val gst: String,
    val total: String,
    val hours: BigDecimal,
    val gstRegistration: GstRegistration
) {
    companion object {
        private val MC = MathContext(50, RoundingMode.HALF_UP)
        private val SIXTY = BigDecimal(60)
        private val HUNDRED = BigDecimal(100)

        private fun dec(value: String) = value.toBigDecimalOrNull() ?: BigDecimal.ZERO

        /** Exact GST share rounded to the cent, half away from zero (server `ratioCents`). */
        private fun ratioCents(numerator: BigDecimal, divisor: Int): BigDecimal {
            val cents = numerator.abs().multiply(HUNDRED).add(BigDecimal(divisor).divide(BigDecimal(2)))
                .divide(BigDecimal(divisor), 0, RoundingMode.DOWN)
            val value = cents.divide(HUNDRED)
            return if (numerator.signum() < 0) value.negate() else value
        }

        fun of(review: ChargeReview, gst: GstRegistration): ChargeBreakdown {
            fun treatment(tax: TaxTreatment) = if (gst == GstRegistration.REGISTERED) tax else TaxTreatment.NONE
            val rows = mutableListOf<Pair<BreakdownRow, BigDecimal>>()
            review.segments.forEachIndexed { index, s ->
                val hours = s.hours()
                val exact = if (s.hoursOverride.isNotBlank()) hours.multiply(dec(s.rate), MC)
                else BigDecimal(s.workingMinutes() ?: 0).multiply(dec(s.rate), MC).divide(SIXTY, MC)
                val detail = listOf("${s.start}–${s.finish}", "${s.movers} movers", s.truck, s.note).filter { it.isNotBlank() }.joinToString(" · ")
                rows += BreakdownRow(
                    LineKind.LABOUR, "${s.date} · Labour", hours.setScale(6, RoundingMode.HALF_UP).toPlainString(), s.rate, "hr",
                    treatment(s.tax), "", detail, if (s.timeSource == FigureSource.MANUAL) FigureSource.MANUAL else s.rateSource
                ) to exact
                val call = review.callOutAt(index)
                if (dec(call.hours).signum() > 0) {
                    rows += BreakdownRow(
                        LineKind.CALL_OUT, "${s.date} · Call-out", call.hours, s.rate, "hr", treatment(s.tax), "",
                        "Charged at the labour rate above", call.source
                    ) to dec(call.hours).multiply(dec(s.rate), MC)
                }
                if (dec(call.fee).signum() > 0) {
                    rows += BreakdownRow(
                        LineKind.CALL_OUT_FEE, "${s.date} · Call-out fee", "1", call.fee, "fee", treatment(s.tax), "",
                        "", call.source
                    ) to dec(call.fee)
                }
            }
            review.extras.forEach { e ->
                rows += BreakdownRow(
                    LineKind.EXTRA, e.description, e.quantity, e.rate, e.unit, treatment(e.tax), "", e.note, e.source
                ) to dec(e.quantity).multiply(dec(e.rate), MC).let { if (e.discount) it.negate() else it }
            }

            var entered = BigDecimal.ZERO
            var inclusive = BigDecimal.ZERO
            var exclusive = BigDecimal.ZERO
            val valued = rows.map { (row, exact) ->
                val value = exact.setScale(2, RoundingMode.HALF_UP)
                entered += value
                when (row.tax) {
                    TaxTreatment.INCLUSIVE -> inclusive += value
                    TaxTreatment.EXCLUSIVE -> exclusive += value
                    TaxTreatment.NONE -> Unit
                }
                row.copy(value = value.toPlainString())
            }
            val subtotal = entered - ratioCents(inclusive, 11)
            val tax = ratioCents(inclusive.multiply(BigDecimal.TEN).add(exclusive.multiply(BigDecimal(11))), 110)
            val hours = review.segments.fold(BigDecimal.ZERO) { sum, s -> sum + s.hours() }
            return ChargeBreakdown(
                valued, subtotal.setScale(2).toPlainString(), tax.setScale(2).toPlainString(),
                (subtotal + tax).setScale(2).toPlainString(), hours, gst
            )
        }
    }
}
