package com.hfremovalsadelaide.invoices.ui.jobs

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.hfremovalsadelaide.invoices.jobs.Job
import com.hfremovalsadelaide.invoices.jobs.JobFormat
import com.hfremovalsadelaide.invoices.jobs.SignatureRenderer
import com.hfremovalsadelaide.invoices.ui.theme.ForestCanopy
import com.hfremovalsadelaide.invoices.ui.theme.ForestGreen
import com.hfremovalsadelaide.invoices.ui.theme.GoldAccent
import com.hfremovalsadelaide.invoices.ui.theme.PureWhite

/**
 * Shown after Finish Job.
 * Separately records work completion acknowledgment vs optional additional charges acknowledgment.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SignOffScreen(
    job: Job,
    busy: Boolean,
    onSubmit: (name: String, pngBase64: String) -> Unit,
    onSkip: (reason: String) -> Unit,
    onDismiss: () -> Unit,
    onSubmitDetailed: ((name: String, pngBase64: String, chargesAcknowledged: Boolean, damageNotes: String, outstandingItems: String) -> Unit)? = null,
    onSkipDetailed: ((reason: String, damageNotes: String, outstandingItems: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)
    var name by remember { mutableStateOf(job.customerName.orEmpty()) }
    var agreed by remember { mutableStateOf(false) }
    var chargesAcknowledged by remember { mutableStateOf(false) }
    var showExceptions by remember { mutableStateOf(false) }
    var damageNotes by remember { mutableStateOf("") }
    var outstandingItems by remember { mutableStateOf("") }
    var strokes by remember { mutableStateOf(listOf<List<Pair<Float, Float>>>()) }
    var current by remember { mutableStateOf(listOf<Pair<Float, Float>>()) }
    var box by remember { mutableStateOf(IntSize.Zero) }
    var skipping by remember { mutableStateOf(false) }
    var skipReason by remember { mutableStateOf("Customer Unavailable") }
    var otherReason by remember { mutableStateOf("") }
    val hasInk = SignatureRenderer.hasInk(strokes)

    Column(modifier.background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().background(ForestGreen).statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(com.hfremovalsadelaide.invoices.R.drawable.hf_logo),
                contentDescription = "HF Removals Adelaide logo",
                modifier = Modifier.height(48.dp).clip(RoundedCornerShape(8.dp)).testTag("signoff_logo")
            )
            Column(Modifier.padding(start = 12.dp)) {
                Text("HF REMOVALS ADELAIDE", color = GoldAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text("Job Completion & Customer Sign-Off", color = PureWhite, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "${job.customerName ?: "Customer"} · ${job.reference ?: job.title}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${job.pickup ?: "-"} -> ${job.destination ?: "-"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Time: ${job.actualStart?.let { JobFormat.time(it) } ?: "-"} to ${job.actualFinish?.let { JobFormat.time(it) } ?: "-"} · Working ${JobFormat.duration(job.workingMinutes)} (Breaks ${JobFormat.duration(job.breakMinutes)})",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (!skipping) {
                OutlinedTextField(
                    name,
                    { name = it },
                    label = { Text("Customer name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("signoff_name")
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Customer signature", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { strokes = emptyList(); current = emptyList() }, modifier = Modifier.testTag("signature_clear")) { Text("Clear") }
                }
                Canvas(
                    Modifier.fillMaxWidth().height(148.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                        .border(BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline), RoundedCornerShape(12.dp))
                        .onSizeChanged { box = it }
                        .semantics { contentDescription = "Signature box. Draw with your finger." }
                        .testTag("signature_canvas")
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { o -> current = listOf(o.x to o.y) },
                                onDrag = { change, _ -> change.consume(); current = current + (change.position.x to change.position.y) },
                                onDragEnd = { if (current.size >= 2) strokes = strokes + listOf(current); current = emptyList() },
                                onDragCancel = { current = emptyList() }
                            )
                        }
                ) {
                    (strokes + listOf(current)).filter { it.size >= 2 }.forEach { s ->
                        val path = Path().apply { moveTo(s.first().first, s.first().second); s.drop(1).forEach { lineTo(it.first, it.second) } }
                        drawPath(path, Color.Black, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = agreed, onCheckedChange = { agreed = it }, modifier = Modifier.testTag("signoff_ack"))
                    Text(
                        "Work completion summary is accurate. Signing does not waive statutory rights under Australian law and does not approve extra charges.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = chargesAcknowledged, onCheckedChange = { chargesAcknowledged = it }, modifier = Modifier.testTag("signoff_charges_ack"))
                    Text(
                        "Separate optional: confirm extra waiting/crew/packing charges discussed on site.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(onClick = { showExceptions = !showExceptions }) {
                    Text(if (showExceptions) "Hide damage / outstanding notes" else "Add damage or outstanding item notes")
                }
                if (showExceptions) {
                    OutlinedTextField(damageNotes, { damageNotes = it }, label = { Text("Damage noted (optional)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(outstandingItems, { outstandingItems = it }, label = { Text("Outstanding items or tasks (optional)") }, modifier = Modifier.fillMaxWidth())
                }

                Button(
                    onClick = {
                        val png = SignatureRenderer.toPngBase64(strokes, box.width.toFloat(), box.height.toFloat())
                        if (onSubmitDetailed != null) {
                            onSubmitDetailed(name, png, chargesAcknowledged, damageNotes, outstandingItems)
                        } else {
                            onSubmit(name, png)
                        }
                    },
                    enabled = !busy && agreed && hasInk && name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("signoff_confirm"),
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                ) { Text("Confirm and Save") }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { skipping = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("signoff_skip")) { Text("Skip Sign-Off") }
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp).testTag("signoff_later")) { Text("Decide later") }
                }
            } else {
                Text("Skip sign-off", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text("The job stays completed, but is recorded as not customer-signed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Customer Unavailable", "Customer Declined", "Other").forEach { r ->
                        FilterChip(selected = skipReason == r, onClick = { skipReason = r }, label = { Text(r) })
                    }
                }
                if (skipReason == "Other") OutlinedTextField(otherReason, { otherReason = it }, label = { Text("Reason (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(damageNotes, { damageNotes = it }, label = { Text("Damage noted (optional)") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val r = if (skipReason == "Other") otherReason else skipReason
                        if (onSkipDetailed != null) {
                            onSkipDetailed(r, damageNotes, outstandingItems)
                        } else {
                            onSkip(r)
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("signoff_skip_confirm"),
                    colors = ButtonDefaults.buttonColors(containerColor = ForestCanopy, contentColor = PureWhite)
                ) { Text("Skip and finish") }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { skipping = false }) { Text("Back to signature") }
                    TextButton(onClick = onDismiss, modifier = Modifier.testTag("signoff_later")) { Text("Decide later") }
                }
            }
        }
    }
}

private val handoverChecks = listOf(
    "furniture" to "Furniture delivered",
    "boxes" to "Boxes and belongings delivered",
    "placement" to "Agreed furniture placement",
    "assembly" to "Agreed assembly",
    "truck" to "Truck checked for remaining belongings",
    "property" to "Property checked",
    "priorDamage" to "Existing damage reports reviewed",
    "missingItems" to "Missing belongings identified",
    "concerns" to "Customer concerns discussed"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompletionWitnessScreen(
    job: Job,
    preview: org.json.JSONObject?,
    busy: Boolean,
    message: String?,
    onPreview: (org.json.JSONObject) -> Unit,
    onSubmit: (org.json.JSONObject, String) -> Unit,
    onException: (org.json.JSONObject) -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    var checks by remember(job.id) { mutableStateOf(emptyMap<String, String>()) }
    var outcome by remember(job.id) { mutableStateOf("") }
    var payment by remember(job.id) { mutableStateOf("") }
    var incident by remember(job.id) { mutableStateOf("") }
    var exceptionMode by remember(job.id) { mutableStateOf(false) }
    var category by remember(job.id) { mutableStateOf("") }
    var witness by remember(job.id) { mutableStateOf("") }
    var reason by remember(job.id) { mutableStateOf("") }

    fun review() = org.json.JSONObject()
        .put("inspection", org.json.JSONObject(checks))
        .put("outcome", outcome)
        .put("payment", payment)
        .put("incident", incident)

    val outstanding = buildList {
        addAll(handoverChecks.filter { it.first !in checks }.map { it.second })
        if (outcome.isEmpty()) add("Inspection outcome")
        if (payment.isEmpty()) add("Payment declaration")
        if (outcome == "damage_reported" && incident.isBlank()) add("Incident details")
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Customer completion", style = MaterialTheme.typography.headlineSmall)
        Text(job.reference ?: job.title, style = MaterialTheme.typography.titleMedium)
        Text(
            when {
                exceptionMode -> "Management exception"
                preview != null -> "Step 2 of 3 · Review charges and sign as witness"
                else -> "Step 1 of 3 · Inspection and payment declaration"
            },
            style = MaterialTheme.typography.titleSmall
        )
        if (!message.isNullOrBlank()) Text(message)
        if (exceptionMode) {
            CompletionChoices(category, listOf(
                "refused" to "Customer refused", "unavailable" to "Unavailable",
                "unable" to "Unable to sign", "disputed" to "Services or charges disputed"
            )) { category = it }
            OutlinedTextField(witness, { witness = it.take(160) }, label = { Text("Staff witness") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(reason, { reason = it.take(3000) }, label = { Text("Detailed reason") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { onException(org.json.JSONObject().put("category", category).put("witness", witness).put("reason", reason)) },
                enabled = !busy && category.isNotEmpty() && witness.isNotBlank() && reason.trim().length >= 10,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) { Text("Send for management approval") }
            TextButton(onClick = { exceptionMode = false }) { Text("Back to inspection") }
        } else if (preview == null) {
            Text("Offer the customer time to inspect belongings and property.")
            handoverChecks.forEach { (key, label) ->
                Text(label, style = MaterialTheme.typography.titleSmall)
                CompletionChoices(checks[key].orEmpty(), listOf(
                    "checked" to "Checked", "not_applicable" to "Not applicable", "not_inspected" to "Not inspected"
                )) { checks = checks + (key to it) }
            }
            Text("Inspection outcome", style = MaterialTheme.typography.titleMedium)
            CompletionChoices(outcome, listOf(
                "clear" to "No visible concerns reported", "damage_reported" to "Damage or missing belongings",
                "some_not_inspected" to "Some items were not inspected"
            )) { outcome = it }
            OutlinedTextField(incident, { incident = it.take(4000) },
                label = { Text("Reported damage, missing belongings or concerns") }, modifier = Modifier.fillMaxWidth())
            Text("Payment declaration", style = MaterialTheme.typography.titleMedium)
            CompletionChoices(payment, listOf(
                "ledger_reviewed" to "Verified payments reviewed", "outstanding" to "Outstanding balance",
                "pending" to "Pending verification", "commercial_account" to "Commercial account"
            )) { payment = it }
            if (outstanding.isNotEmpty()) Text("Still required: " + outstanding.joinToString(", "))
            Button(onClick = { onPreview(review()) }, enabled = !busy && outstanding.isEmpty(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Review itemised charges") }
            OutlinedButton(onClick = { exceptionMode = true }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Request management exception")
            }
        } else {
            val money = preview.optJSONObject("snapshot")?.optJSONObject("financial")
            val lines = money?.optJSONArray("rows")
            if (lines != null) repeat(lines.length()) { i ->
                val line = lines.getJSONObject(i)
                Text(line.optString("description") + " · AUD " + line.optString("value"))
            }
            if (money != null) {
                Text("GST · AUD " + money.optString("gst"))
                Text("Total · AUD " + money.optString("total"))
                Text("Received · AUD " + money.optString("paid"))
                Text("Outstanding · AUD " + money.optString("balance"), fontWeight = FontWeight.Bold)
            }
            CompletionWitnessPad(busy = busy, onSubmit = { onSubmit(review(), it) })
            Text("Step 3 of 3 · The customer reviews and signs through their secure job link.")
            TextButton(onClick = onEdit, enabled = !busy) { Text("Back to inspection") }
        }
        TextButton(onClick = onDismiss, enabled = !busy) { Text("Close completion form") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompletionChoices(selected: String, choices: List<Pair<String, String>>, setSelected: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { (key, label) ->
            FilterChip(selected = key == selected, onClick = { setSelected(key) },
                label = { Text(label) }, modifier = Modifier.heightIn(min = 48.dp))
        }
    }
}

@Composable
private fun CompletionWitnessPad(busy: Boolean, onSubmit: (String) -> Unit) {
    var box by remember { mutableStateOf(IntSize.Zero) }
    var strokes by remember { mutableStateOf(emptyList<List<Pair<Float, Float>>>()) }
    var current by remember { mutableStateOf(emptyList<Pair<Float, Float>>()) }
    Text("Staff witness signature", style = MaterialTheme.typography.titleMedium)
    Canvas(
        Modifier.fillMaxWidth().height(148.dp).background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outline)
            .onSizeChanged { box = it }
            .semantics { contentDescription = "Staff witness signature pad" }
            .pointerInput(busy) {
                if (!busy) detectDragGestures(
                    onDragStart = { current = listOf(it.x to it.y) },
                    onDrag = { change, _ ->
                        change.consume()
                        current = current + (change.position.x to change.position.y)
                    },
                    onDragEnd = {
                        if (current.size >= 2) strokes = strokes + listOf(current)
                        current = emptyList()
                    },
                    onDragCancel = { current = emptyList() }
                )
            }
    ) {
        (strokes + listOf(current)).filter { it.size >= 2 }.forEach { stroke ->
            val path = Path().apply {
                moveTo(stroke.first().first, stroke.first().second)
                stroke.drop(1).forEach { lineTo(it.first, it.second) }
            }
            drawPath(path, Color.Black, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
        }
    }
    TextButton(onClick = { strokes = emptyList(); current = emptyList() }, enabled = !busy) { Text("Clear signature") }
    val hasInk = SignatureRenderer.hasInk(strokes)
    if (!hasInk) Text("Still required: staff witness signature.")
    Button(
        onClick = { onSubmit(SignatureRenderer.toPngBase64(strokes, box.width.toFloat(), box.height.toFloat())) },
        enabled = !busy && hasInk && box.width > 0 && box.height > 0,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    ) { Text("Present for customer signature") }
}
