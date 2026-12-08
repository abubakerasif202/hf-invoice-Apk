package com.hfremovalsadelaide.invoices.ui.jobs

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hfremovalsadelaide.invoices.charges.BreakdownRow
import com.hfremovalsadelaide.invoices.charges.CallOut
import com.hfremovalsadelaide.invoices.charges.ReviewCustomer
import com.hfremovalsadelaide.invoices.charges.ChargeReview
import com.hfremovalsadelaide.invoices.charges.ChargeReviewSession
import com.hfremovalsadelaide.invoices.charges.ExtraCharge
import com.hfremovalsadelaide.invoices.charges.FigureSource
import com.hfremovalsadelaide.invoices.charges.LabourSegment
import com.hfremovalsadelaide.invoices.charges.SavePhase
import com.hfremovalsadelaide.invoices.charges.TaxTreatment
import com.hfremovalsadelaide.invoices.data.RateCard
import com.hfremovalsadelaide.invoices.ui.components.HfSectionCard
import com.hfremovalsadelaide.invoices.ui.theme.AmberWarm
import com.hfremovalsadelaide.invoices.ui.theme.ErrorContainerTint
import com.hfremovalsadelaide.invoices.ui.theme.ErrorCrimson
import com.hfremovalsadelaide.invoices.ui.theme.ForestGreen
import com.hfremovalsadelaide.invoices.ui.theme.ForestSoftTint
import com.hfremovalsadelaide.invoices.ui.theme.GoldDeep
import com.hfremovalsadelaide.invoices.ui.theme.GoldSoftTint
import com.hfremovalsadelaide.invoices.ui.theme.PureWhite
import java.math.RoundingMode

private val EXTRA_PRESETS = listOf("Wrapping", "Packing materials", "Heavy item")

/**
 * Review a completed job's charges before a draft invoice is saved: customer, reference, service date, labour
 * segments (split for crew changes), call-out and approved extras, with a breakdown that mirrors the server's maths.
 * Saving creates or updates a DRAFT only; issuing and sending stay in Invoices.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChargeReviewScreen(
    session: ChargeReviewSession,
    busy: Boolean,
    rateCards: List<RateCard>,
    onEdit: ((ChargeReview) -> ChargeReview) -> Unit,
    onSave: () -> Unit,
    onPreviewPdf: (invoiceId: String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)
    val review = session.review
    val preview = session.preview
    val locked = session.phase == SavePhase.SAVING || session.phase == SavePhase.UNKNOWN
    var splitting by remember { mutableStateOf<Int?>(null) }
    var choosingCustomer by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("charge_review_screen"),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Review charges", fontWeight = FontWeight.Bold)
                        Text(
                            session.savedInvoice?.number?.takeIf { it.isNotBlank() }?.let { "Draft $it" } ?: "Before the draft invoice is saved",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose, enabled = session.phase != SavePhase.SAVING, modifier = Modifier.testTag("charge_close")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close review")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ForestGreen, titleContentColor = PureWhite, navigationIconContentColor = PureWhite)
            )
        },
        bottomBar = { SaveBar(session, busy, onSave) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).imePadding().testTag("charge_review_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { StatusMessages(session) }
            if (review.warnings.isNotEmpty()) item {
                HfSectionCard(title = "Check before saving") {
                    review.warnings.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }
            item { CustomerCard(review, locked, onChooseCustomer = { choosingCustomer = true }, onEdit = onEdit) }
            itemsIndexed(review.segments, key = { i, _ -> "segment-$i" }) { index, segment ->
                SegmentCard(
                    index = index, segment = segment, canRemove = review.segments.size > 1, locked = locked,
                    onChange = { change -> onEdit { it.updateSegment(index, change) } },
                    onSplit = { splitting = index },
                    onRemove = { onEdit { it.removeSegment(index) } }
                )
            }
            item { CallOutCard(review, locked, onEdit) }
            item { ExtrasCard(review, session.defaultTax, locked, onEdit) }
            item { BreakdownCard(session, preview.rows, onPreviewPdf) }
            item { Spacer(Modifier.heightIn(min = 24.dp)) }
        }
    }

    if (choosingCustomer) {
        CustomerPickerDialog(
            customers = session.customers,
            allowNew = session.savedInvoice == null,
            onDismiss = { choosingCustomer = false },
            onPick = { picked ->
                choosingCustomer = false
                onEdit { it.withCustomer(picked) }
            }
        )
    }

    splitting?.let { index ->
        review.segments.getOrNull(index)?.let { segment ->
            SplitCrewDialog(
                segment = segment,
                rateCards = rateCards,
                onDismiss = { splitting = null },
                onSplit = { at, movers, rate, source ->
                    splitting = null
                    onEdit { it.splitSegment(index, at, movers, rate, source) }
                }
            )
        }
    }
}

@Composable
private fun StatusMessages(session: ChargeReviewSession) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Banner(
            "Draft only. Nothing is issued or sent from here. Times are Adelaide time, as recorded on the job.",
            ForestSoftTint, ForestGreen
        )
        session.notice?.let { Banner(it, ForestSoftTint, ForestGreen, Modifier.testTag("charge_notice")) }
        session.discrepancy?.let { Banner(it, GoldSoftTint, GoldDeep, Modifier.testTag("charge_discrepancy")) }
        session.error?.let { Banner(it, ErrorContainerTint, ErrorCrimson, Modifier.testTag("charge_error")) }
    }
}

@Composable
private fun Banner(text: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    Surface(color = container, contentColor = content, shape = RoundedCornerShape(12.dp), modifier = modifier.fillMaxWidth()) {
        Text(text, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceTags(vararg tags: Pair<String, FigureSource>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        tags.forEach { (what, source) -> SourceTag("$what: ${source.label}", source) }
    }
}

@Composable
private fun SourceTag(text: String, source: FigureSource) {
    val (bg, fg) = when (source) {
        FigureSource.MANUAL -> GoldSoftTint to GoldDeep
        FigureSource.SAVED_DRAFT -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        else -> ForestSoftTint to ForestGreen
    }
    Text(
        text, color = fg, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.background(bg, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    supporting: String? = null
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, enabled = enabled, singleLine = true,
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        supportingText = supporting?.let { { Text(it) } },
        modifier = modifier
    )
}

@Composable
private fun CustomerCard(
    review: ChargeReview,
    locked: Boolean,
    onChooseCustomer: () -> Unit,
    onEdit: ((ChargeReview) -> ChargeReview) -> Unit
) {
    val c = review.customer
    HfSectionCard(title = "Customer and job") {
        SourceTags("Customer" to c.source)
        if (c.isNew) {
            Field("Customer name", c.name, { v -> onEdit { it.withCustomer(it.customer.copy(name = v, source = FigureSource.MANUAL)) } }, !locked, Modifier.fillMaxWidth().testTag("charge_customer_name"))
            Field("Phone", c.phone, { v -> onEdit { it.withCustomer(it.customer.copy(phone = v, source = FigureSource.MANUAL)) } }, !locked, Modifier.fillMaxWidth())
            Field("Email", c.email, { v -> onEdit { it.withCustomer(it.customer.copy(email = v, source = FigureSource.MANUAL)) } }, !locked, Modifier.fillMaxWidth())
            Text("A new customer record is created with the draft.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text(c.name.ifBlank { "Existing customer" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Existing customer record. Edit their details in Customers.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        OutlinedButton(onClick = onChooseCustomer, enabled = !locked, modifier = Modifier.heightIn(min = 48.dp).testTag("charge_change_customer")) {
            Text(if (c.isNew) "Use an existing customer" else "Change customer")
        }
        Field("Job reference on invoice", review.jobReference, { v -> onEdit { it.withJobReference(v) } }, !locked, Modifier.fillMaxWidth().testTag("charge_reference"))
        Field(
            "Service date (Adelaide)", review.serviceDate, { v -> onEdit { it.withServiceDate(v.trim()) } }, !locked,
            Modifier.fillMaxWidth().testTag("charge_service_date"), supporting = "YYYY-MM-DD. Labour on this date moves with it."
        )
    }
}

@Composable
private fun SegmentCard(
    index: Int,
    segment: LabourSegment,
    canRemove: Boolean,
    locked: Boolean,
    onChange: ((LabourSegment) -> LabourSegment) -> Unit,
    onSplit: () -> Unit,
    onRemove: () -> Unit
) {
    val hours = segment.hours().setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    HfSectionCard(
        title = "Labour ${index + 1} · ${segment.date}",
        modifier = Modifier.testTag("charge_segment_$index")
    ) {
        SourceTags("Hours" to segment.timeSource, "Crew" to segment.moversSource, "Rate" to segment.rateSource)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field("Start", segment.start, { v -> onChange { it.copy(start = v.trim()) } }, !locked, Modifier.weight(1f))
            Field("Finish", segment.finish, { v -> onChange { it.copy(finish = v.trim()) } }, !locked, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field("Break (min)", segment.breakMinutes.toString(), { v -> onChange { it.copy(breakMinutes = v.filter(Char::isDigit).take(4).toIntOrNull() ?: 0) } }, !locked, Modifier.weight(1f), numeric = true)
            Field(
                "Hours charged", segment.hoursOverride, { v -> onChange { it.copy(hoursOverride = v.trim()) } }, !locked,
                Modifier.weight(1f).testTag("charge_hours_$index"), numeric = true, supporting = "Blank uses times"
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field("Movers", segment.movers.toString(), { v -> onChange { it.copy(movers = v.filter(Char::isDigit).take(2).toIntOrNull() ?: 0) } }, !locked, Modifier.weight(1f), numeric = true)
            Field("Rate per hour", segment.rate, { v -> onChange { it.copy(rate = v.trim()) } }, !locked, Modifier.weight(1f).testTag("charge_rate_$index"), numeric = true)
        }
        Text(
            "$hours hours charged" + if (segment.hoursOverride.isBlank() && segment.breakMinutes > 0) " after a ${segment.breakMinutes} min break" else "",
            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ForestGreen,
            modifier = Modifier.testTag("charge_segment_hours_$index")
        )
        if (index > 0 && segment.callOut.isCharged) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Call-out on this day: ${segment.callOut.hours} h at this rate" +
                        (if ((segment.callOut.fee.toBigDecimalOrNull()?.signum() ?: 0) > 0) " + $${segment.callOut.fee} fee" else "") +
                        " (${segment.callOut.source.label})",
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).testTag("charge_segment_callout_$index")
                )
                TextButton(onClick = { onChange { it.copy(callOut = CallOut.NONE) } }, enabled = !locked, modifier = Modifier.heightIn(min = 48.dp)) { Text("Remove call-out") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onSplit, enabled = !locked, modifier = Modifier.heightIn(min = 48.dp).testTag("charge_split_$index")) { Text("Crew changed") }
            if (canRemove) TextButton(onClick = onRemove, enabled = !locked, modifier = Modifier.heightIn(min = 48.dp)) { Text("Remove") }
        }
    }
}

@Composable
private fun CallOutCard(review: ChargeReview, locked: Boolean, onEdit: ((ChargeReview) -> ChargeReview) -> Unit) {
    val first = review.segments.firstOrNull()
    HfSectionCard(title = "Call-out", modifier = Modifier.testTag("charge_callout")) {
        SourceTags("Call-out" to review.callOut.source)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field("Call-out hours", review.callOut.hours, { v -> onEdit { it.withCallOut(it.callOut.copy(hours = v.trim(), source = FigureSource.MANUAL)) } }, !locked, Modifier.weight(1f).testTag("charge_callout_hours"), numeric = true)
            Field("Call-out fee", review.callOut.fee, { v -> onEdit { it.withCallOut(it.callOut.copy(fee = v.trim(), source = FigureSource.MANUAL)) } }, !locked, Modifier.weight(1f), numeric = true)
        }
        Text(
            if (first != null) "A separate line from working hours, charged once at Labour 1's rate ($${first.rate}/h, ${first.movers} movers)."
            else "Add a labour line first. Call-out is charged at its rate.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExtrasCard(review: ChargeReview, defaultTax: TaxTreatment, locked: Boolean, onEdit: ((ChargeReview) -> ChargeReview) -> Unit) {
    fun change(index: Int, edit: (ExtraCharge) -> ExtraCharge) = onEdit { r ->
        r.withExtras(r.extras.mapIndexed { i, e -> if (i == index) edit(e).copy(source = FigureSource.MANUAL) else e })
    }
    HfSectionCard(title = "Approved extras") {
        Text("Each extra is its own invoice line. Add only charges agreed with the customer.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        review.extras.forEachIndexed { index, e ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.testTag("charge_extra_$index")) {
                HorizontalDivider()
                SourceTags("Charge" to e.source)
                Field("Description", e.description, { v -> change(index) { it.copy(description = v) } }, !locked, Modifier.fillMaxWidth().testTag("charge_extra_desc_$index"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Qty", e.quantity, { v -> change(index) { it.copy(quantity = v.trim()) } }, !locked, Modifier.weight(0.4f), numeric = true)
                    Field("Amount each", e.rate, { v -> change(index) { it.copy(rate = v.trim()) } }, !locked, Modifier.weight(0.6f).testTag("charge_extra_rate_$index"), numeric = true)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaxTreatment.entries.forEach { t ->
                        FilterChip(selected = e.tax == t, onClick = { change(index) { it.copy(tax = t) } }, enabled = !locked, label = { Text(t.label) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                    TextButton(onClick = { onEdit { r -> r.withExtras(r.extras.filterIndexed { i, _ -> i != index }) } }, enabled = !locked, modifier = Modifier.heightIn(min = 48.dp)) { Text("Remove") }
                }
            }
        }
        HorizontalDivider()
        Text("Add a charge", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            (EXTRA_PRESETS + "Other").forEach { label ->
                OutlinedButton(
                    onClick = {
                        onEdit { r -> r.withExtras(r.extras + ExtraCharge(if (label == "Other") "" else label, "1", "", "", defaultTax, source = FigureSource.MANUAL)) }
                    },
                    enabled = !locked,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("charge_add_${label.lowercase().replace(' ', '_')}")
                ) { Text(label) }
            }
        }
    }
}

@Composable
private fun BreakdownCard(session: ChargeReviewSession, rows: List<BreakdownRow>, onPreviewPdf: (String) -> Unit) {
    val preview = session.preview
    HfSectionCard(title = "Pricing breakdown", modifier = Modifier.testTag("charge_breakdown")) {
        rows.forEach { row ->
            Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Text(row.description, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text("$${row.value}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                }
                val qty = row.quantity.toBigDecimalOrNull()?.stripTrailingZeros()?.toPlainString() ?: row.quantity
                Text(
                    listOf("$qty ${row.unit.ifBlank { "×" }} @ $${row.rate}", row.tax.label, row.detail).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider()
        TotalLine("Subtotal", preview.subtotal)
        TotalLine("GST", preview.gst)
        TotalLine("Total (preview)", preview.total, strong = true, modifier = Modifier.testTag("charge_preview_total"))
        Text(session.gst.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "Preview using the server's own calculation. The server sets the invoice number and recalculates every total when the draft is saved. Quote pricing is not re-applied here.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        session.savedInvoice?.let { saved ->
            HorizontalDivider()
            Text(
                "Saved on the server" + (saved.number.takeIf { it.isNotBlank() }?.let { " as $it" } ?: ""),
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ForestGreen,
                modifier = Modifier.semantics { heading() }
            )
            saved.totals?.let { t ->
                TotalLine("Server subtotal", t.subtotal)
                TotalLine("Server GST", t.gst)
                TotalLine("Server total", t.total, strong = true, modifier = Modifier.testTag("charge_server_total"))
            } ?: Text("Server totals not loaded yet. Check the draft in Invoices.", style = MaterialTheme.typography.bodySmall, color = AmberWarm)
            OutlinedButton(
                onClick = { onPreviewPdf(saved.id) },
                enabled = !session.unsavedChanges,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("charge_preview_pdf")
            ) { Text(if (session.unsavedChanges) "Save changes to preview the PDF" else "Preview invoice PDF") }
        }
    }
}

@Composable
private fun TotalLine(label: String, value: String, modifier: Modifier = Modifier, strong: Boolean = false) {
    Row(modifier.fillMaxWidth()) {
        val style = if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge
        Text(label, Modifier.weight(1f), style = style, fontWeight = if (strong) FontWeight.Bold else FontWeight.Normal)
        Text("$$value", style = style, fontWeight = if (strong) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun SaveBar(session: ChargeReviewSession, busy: Boolean, onSave: () -> Unit) {
    val saving = session.phase == SavePhase.SAVING
    val upToDate = session.savedInvoice != null && !session.unsavedChanges && session.phase == SavePhase.SAVED
    val label = when {
        saving -> "Saving draft…"
        session.phase == SavePhase.UNKNOWN -> "Check server and retry"
        session.savedInvoice != null && session.unsavedChanges -> "Save changes to draft"
        upToDate -> "Draft saved"
        else -> "Save draft invoice"
    }
    Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // The total keeps its full width on one line; the button takes what is left, so at large font sizes
            // its label wraps instead of the amount.
            Column {
                Text("Total", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "$${session.savedInvoice?.takeIf { upToDate }?.totals?.total ?: session.preview.total}",
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                    modifier = Modifier.testTag("charge_total")
                )
            }
            Button(
                onClick = onSave,
                enabled = !busy && !saving && !upToDate,
                modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("charge_save"),
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
            ) {
                if (saving) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = PureWhite, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(label)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SplitCrewDialog(
    segment: LabourSegment,
    rateCards: List<RateCard>,
    onDismiss: () -> Unit,
    onSplit: (at: String, movers: Int, rate: String, source: FigureSource) -> Unit
) {
    var at by remember { mutableStateOf("") }
    var movers by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var rateSource by remember { mutableStateOf(FigureSource.MANUAL) }
    val moversInt = movers.toIntOrNull()
    val preview = moversInt?.let { segment.let { s -> ChargeReview("", com.hfremovalsadelaide.invoices.charges.ReviewCustomer("x", "", "", "", FigureSource.MANUAL), "", s.date, listOf(s), CallOut.NONE, emptyList()) } }
        ?.splitSegment(0, at.trim(), moversInt, rate.ifBlank { "0" }, rateSource)
    val valid = preview != null && preview.segments.size == 2 && ChargeReview.DECIMAL.matches(rate) && moversInt in 1..99
    val cards = rateCards.filter { it.active && it.effectiveTo == null && it.movers == moversInt }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crew changed during the job") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Labour ${segment.start}–${segment.finish} with ${segment.movers} movers is split into two lines at the time the crew changed (Adelaide time).", style = MaterialTheme.typography.bodyMedium)
                Field("Crew changed at (HH:mm)", at, { at = it }, true, Modifier.fillMaxWidth().testTag("split_at"))
                Field("Movers after the change", movers, { movers = it.filter(Char::isDigit).take(2) }, true, Modifier.fillMaxWidth().testTag("split_movers"), numeric = true)
                if (cards.isNotEmpty()) {
                    Text("Rate cards for $moversInt movers", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        cards.forEach { card ->
                            FilterChip(
                                selected = rateSource == FigureSource.RATE_CARD && rate == card.hourlyRate,
                                onClick = { rate = card.hourlyRate; rateSource = FigureSource.RATE_CARD },
                                label = { Text("${card.name} · $${card.hourlyRate}/h") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                Field("Rate per hour after the change", rate, { rate = it.trim(); rateSource = FigureSource.MANUAL }, true, Modifier.fillMaxWidth().testTag("split_rate"), numeric = true)
                preview?.takeIf { it.segments.size == 2 }?.let { p ->
                    Card(colors = CardDefaults.cardColors(containerColor = ForestSoftTint), border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.2f))) {
                        Column(Modifier.padding(10.dp)) {
                            p.segments.forEach { s ->
                                Text(
                                    "${s.start}–${s.finish} · ${s.movers} movers · ${s.hours().setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()} h",
                                    style = MaterialTheme.typography.bodyMedium, color = ForestGreen, modifier = Modifier.testTag("split_preview")
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSplit(at.trim(), moversInt ?: 1, rate, rateSource) }, enabled = valid, modifier = Modifier.testTag("split_confirm")) { Text("Split labour") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** Picks an existing customer for the draft, or (before the first save) a new one created with it. */
@Composable
private fun CustomerPickerDialog(
    customers: Map<String, String>,
    allowNew: Boolean,
    onDismiss: () -> Unit,
    onPick: (ReviewCustomer) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val matches = remember(query, customers) {
        customers.entries.filter { it.value.isNotBlank() && it.value.contains(query.trim(), ignoreCase = true) }
            .sortedBy { it.value.lowercase() }.take(MAX_CUSTOMER_MATCHES)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose customer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, label = { Text("Search by name") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("customer_search")
                )
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    itemsIndexed(matches, key = { _, e -> e.key }) { _, e ->
                        TextButton(
                            onClick = { onPick(ReviewCustomer(e.key, e.value, "", "", FigureSource.MANUAL)) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("customer_option_${e.key}")
                        ) { Text(e.value, Modifier.fillMaxWidth()) }
                    }
                }
                if (matches.isEmpty()) Text("No customer matches.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            if (allowNew) TextButton(onClick = { onPick(ReviewCustomer(null, query.trim(), "", "", FigureSource.MANUAL)) }) { Text("New customer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private const val MAX_CUSTOMER_MATCHES = 40