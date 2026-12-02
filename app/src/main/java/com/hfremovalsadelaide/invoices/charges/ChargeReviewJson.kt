package com.hfremovalsadelaide.invoices.charges

import org.json.JSONArray
import org.json.JSONObject

/** Converts between the server's invoice JSON (`/api/jobs/:id/invoice-draft`, `/api/manage`) and [ChargeReview]. */
object ChargeReviewJson {
    private const val ATTEMPT_MARK = " · draft attempt "
    private val ATTEMPT = Regex("\\Q$ATTEMPT_MARK\\E(\\S+)$")

    private fun JSONObject.text(key: String) = if (isNull(key)) "" else optString(key, "").trim()
    private fun JSONArray?.objects(): List<JSONObject> = if (this == null) emptyList() else List(length()) { optJSONObject(it) }.filterNotNull()

    /** The draft built by the server from the job's booking, time log and rate card. Nothing is saved yet. */
    fun fromDraft(draft: JSONObject, bookingReference: String?, customers: Map<String, String>): ChargeReview {
        val input = draft.optJSONObject("input") ?: JSONObject()
        val quoted = input.text("internal").contains("(quote ")
        val rateSource = when {
            quoted -> FigureSource.QUOTE
            input.text("rateCardId").isNotBlank() -> FigureSource.RATE_CARD
            else -> FigureSource.BOOKING
        }
        val customerId = input.text("customerId").ifBlank { null }
        val newCustomer = draft.optJSONObject("newCustomer")
        val customer = ReviewCustomer(
            existingId = customerId,
            name = customerId?.let { customers[it] } ?: newCustomer?.text("name").orEmpty(),
            phone = newCustomer?.text("phone").orEmpty(),
            email = newCustomer?.text("email").orEmpty(),
            source = FigureSource.BOOKING
        )
        val days = input.optJSONArray("days").objects()
        return ChargeReview(
            jobId = draft.text("jobId").ifBlank { input.text("job") },
            customer = customer,
            jobReference = input.text("description").ifBlank { bookingReference.orEmpty() },
            serviceDate = input.text("serviceFrom"),
            segments = days.map { segment(it, FigureSource.TIME_LOG, rateSource, FigureSource.BOOKING) },
            callOut = callOut(days, rateSource),
            extras = input.optJSONArray("items").objects().map { item ->
                extra(item, if (item.text("note").startsWith("From ")) FigureSource.QUOTE else FigureSource.BOOKING)
            },
            warnings = draft.optJSONArray("warnings")?.let { a -> List(a.length()) { a.optString(it) } }.orEmpty().filter { it.isNotBlank() },
            baseInputJson = input.toString()
        )
    }

    /**
     * A draft already saved on the server, reopened with its stored breakdown. The server does not keep where each
     * figure came from, so every figure is labelled as coming from the saved draft rather than guessed.
     */
    fun fromSavedRecord(record: JSONObject, customers: Map<String, String>): ChargeReview {
        val data = record.optJSONObject("data") ?: JSONObject()
        val customerId = data.text("customerId").ifBlank { null }
        val days = data.optJSONArray("days").objects()
        return ChargeReview(
            jobId = data.text("job"),
            customer = ReviewCustomer(customerId, customerId?.let { customers[it] }.orEmpty(), "", "", FigureSource.SAVED_DRAFT),
            jobReference = data.text("description"),
            serviceDate = data.text("serviceFrom").ifBlank { days.firstOrNull()?.text("date").orEmpty() },
            segments = days.map { segment(it, FigureSource.SAVED_DRAFT, FigureSource.SAVED_DRAFT, FigureSource.SAVED_DRAFT) },
            callOut = callOut(days, FigureSource.SAVED_DRAFT),
            extras = data.optJSONArray("items").objects().map { extra(it, FigureSource.SAVED_DRAFT) },
            baseInputJson = data.toString()
        )
    }

    private fun segment(day: JSONObject, time: FigureSource, rate: FigureSource, movers: FigureSource) = LabourSegment(
        date = day.text("date"),
        start = day.text("start"),
        finish = day.text("finish"),
        breakMinutes = day.optInt("breakMinutes", 0),
        hoursOverride = day.text("hours"),
        movers = day.optInt("movers", 1),
        rate = day.text("rate").ifBlank { "0" },
        truck = day.text("truck"),
        tax = TaxTreatment.from(day.text("tax")),
        note = day.text("note"),
        increment = day.optInt("increment", 1),
        timeSource = time,
        rateSource = rate,
        moversSource = movers
    )

    /** The server stores call-out on the first service-day row; it is shown and edited as one separate charge. */
    private fun callOut(days: List<JSONObject>, source: FigureSource): CallOut {
        val hours = days.sumOf { it.text("callHours").toBigDecimalOrNull() ?: java.math.BigDecimal.ZERO }
        val fee = days.sumOf { it.text("callFee").toBigDecimalOrNull() ?: java.math.BigDecimal.ZERO }
        return if (hours.signum() == 0 && fee.signum() == 0) CallOut.NONE.copy(source = source)
        else CallOut(hours.stripTrailingZeros().toPlainString(), fee.stripTrailingZeros().toPlainString(), source)
    }

    private fun extra(item: JSONObject, source: FigureSource) = ExtraCharge(
        description = item.text("description"),
        quantity = item.text("quantity").ifBlank { "1" },
        unit = item.text("unit"),
        rate = item.text("rate").ifBlank { "0" },
        tax = TaxTreatment.from(item.text("tax")),
        discount = item.optBoolean("discount", false),
        note = item.text("note"),
        source = source
    )

    /**
     * The `data` for POST /api/manage `save`. Fields this review does not edit are carried over from the server's
     * draft. [attemptToken] marks a new draft so a save whose reply was lost can be found again.
     */
    fun toInvoiceInput(review: ChargeReview, attemptToken: String?): JSONObject {
        val input = JSONObject(review.baseInputJson)
        input.remove("newCustomer")
        val dates = review.segments.map { it.date }.filter { ChargeReview.DATE.matches(it) }.sorted()
        input.put("customerId", review.customer.existingId.orEmpty())
            .put("job", review.jobId)
            .put("description", review.jobReference.trim())
            .put("serviceFrom", dates.firstOrNull() ?: review.serviceDate)
            .put("serviceTo", dates.lastOrNull() ?: review.serviceDate)
        val internal = input.text("internal").replace(ATTEMPT, "")
        input.put("internal", if (attemptToken.isNullOrBlank()) internal else internal + ATTEMPT_MARK + attemptToken)
        input.put("days", JSONArray().apply {
            review.segments.forEachIndexed { i, s ->
                put(
                    JSONObject()
                        .put("date", s.date).put("start", s.start).put("finish", s.finish)
                        .put("breakMinutes", s.breakMinutes).put("increment", s.increment)
                        .put("hours", s.hoursOverride.trim()).put("rate", s.rate.trim()).put("movers", s.movers)
                        .put("truck", s.truck).put("tax", s.tax.server).put("note", s.note)
                        .put("callHours", if (i == 0) review.callOut.hours.trim() else "0")
                        .put("callFee", if (i == 0) review.callOut.fee.trim() else "0")
                )
            }
        })
        input.put("items", JSONArray().apply {
            review.extras.forEach { e ->
                put(
                    JSONObject()
                        .put("description", e.description.trim()).put("quantity", e.quantity.trim()).put("unit", e.unit)
                        .put("rate", e.rate.trim()).put("tax", e.tax.server).put("discount", e.discount).put("note", e.note)
                )
            }
        })
        return input
    }

    /** The new customer to create with the draft, or null when the draft uses an existing customer. */
    fun newCustomer(review: ChargeReview): JSONObject? {
        if (!review.customer.isNew) return null
        return JSONObject()
            .put("kind", "Individual").put("name", review.customer.name.trim()).put("contact", "")
            .put("email", review.customer.email.trim()).put("phone", review.customer.phone.trim())
            .put("address", "").put("abn", "").put("notes", "")
    }

    fun attemptToken(internal: String): String? = ATTEMPT.find(internal.trim())?.groupValues?.get(1)
}

data class ServerTotals(val subtotal: String, val gst: String, val total: String, val paid: String, val balance: String)

data class ServerLine(val description: String, val quantity: String, val rate: String, val tax: TaxTreatment, val value: String)

/** An invoice on the server that belongs to this job, with the server's own calculated totals. */
data class JobInvoice(
    val id: String,
    val number: String,
    val status: String,
    val internal: String,
    val totals: ServerTotals?,
    val lines: List<ServerLine>,
    val record: JSONObject
) {
    val isDraft: Boolean get() = status.equals("Draft", ignoreCase = true)
    val isVoid: Boolean get() = status.equals("Void", ignoreCase = true)
}

/** What the server says about invoicing this job: GST settings, customers and any invoice already linked to it. */
data class InvoiceContext(
    val gst: GstRegistration,
    val defaultTax: TaxTreatment,
    val customers: Map<String, String>,
    val jobInvoices: List<JobInvoice>
) {
    /** A draft already saved for this job. It is reopened instead of creating another. */
    val openDraft: JobInvoice? get() = jobInvoices.firstOrNull { it.isDraft }

    /** An issued, paid or overdue invoice for this job. A second invoice must not be drafted alongside it. */
    val blockingInvoice: JobInvoice? get() = jobInvoices.firstOrNull { !it.isDraft && !it.isVoid }

    fun findAttempt(token: String): JobInvoice? = jobInvoices.firstOrNull { ChargeReviewJson.attemptToken(it.internal) == token }
    fun findId(id: String): JobInvoice? = jobInvoices.firstOrNull { it.id == id }

    companion object {
        /** Parses GET /api/manage and keeps only the invoices whose `data.job` is [jobId]. */
        fun parse(manage: JSONObject, jobId: String): InvoiceContext {
            val config = manage.optJSONObject("config") ?: JSONObject()
            val customers = buildMap {
                val a = manage.optJSONArray("customers") ?: JSONArray()
                for (i in 0 until a.length()) {
                    val c = a.optJSONObject(i) ?: continue
                    val id = c.optString("id").takeIf { it.isNotBlank() } ?: continue
                    put(id, c.optJSONObject("data")?.optString("name").orEmpty())
                }
            }
            val records = manage.optJSONArray("records") ?: JSONArray()
            val mine = (0 until records.length()).mapNotNull { records.optJSONObject(it) }.filter {
                it.optJSONObject("data")?.optString("job") == jobId
            }.map { r ->
                val totals = r.optJSONObject("totals")
                JobInvoice(
                    id = r.optString("id"),
                    number = r.optString("number"),
                    status = r.optString("status"),
                    internal = r.optJSONObject("data")?.optString("internal").orEmpty(),
                    totals = totals?.let {
                        ServerTotals(it.optString("subtotal"), it.optString("gst"), it.optString("total"), it.optString("paid"), it.optString("balance"))
                    },
                    lines = totals?.optJSONArray("rows")?.let { rows ->
                        (0 until rows.length()).mapNotNull { rows.optJSONObject(it) }.map {
                            ServerLine(it.optString("description"), it.optString("quantity"), it.optString("rate"), TaxTreatment.from(it.optString("tax")), it.optString("value"))
                        }
                    }.orEmpty(),
                    record = r
                )
            }
            return InvoiceContext(
                gst = GstRegistration.from(config.optString("gst").ifBlank { null }),
                defaultTax = TaxTreatment.from(config.optString("defaultTax").ifBlank { null }),
                customers = customers,
                jobInvoices = mine
            )
        }
    }
}
