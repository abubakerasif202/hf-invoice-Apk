package com.hfremovalsadelaide.invoices.ui.jobs

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.hfremovalsadelaide.invoices.R
import com.hfremovalsadelaide.invoices.jobs.CompletionCertificateResult
import com.hfremovalsadelaide.invoices.jobs.CompletionDeclaration
import com.hfremovalsadelaide.invoices.jobs.Job
import com.hfremovalsadelaide.invoices.jobs.JobFormat
import com.hfremovalsadelaide.invoices.jobs.SignatureRenderer
import com.hfremovalsadelaide.invoices.ui.theme.AmberWarm
import com.hfremovalsadelaide.invoices.ui.theme.EmeraldPositive
import com.hfremovalsadelaide.invoices.ui.theme.ForestActive
import com.hfremovalsadelaide.invoices.ui.theme.ForestGreen
import com.hfremovalsadelaide.invoices.ui.theme.GoldAccent
import com.hfremovalsadelaide.invoices.ui.theme.PureWhite
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.util.UUID

enum class HandoverStep(val number: Int, val title: String, val isCustomerFacing: Boolean) {
    INSPECTION(1, "Inspection & Belongings", false),
    PAYMENT(2, "Payment Declaration", false),
    CHARGES_REVIEW(3, "Verified Hours & Charges", false),
    CUSTOMER_RATING(4, "Customer Experience", true),
    CUSTOMER_DECLARATION(5, "Customer Declaration", true),
    CUSTOMER_SIGNATURE(6, "Customer Signature", true),
    STAFF_WITNESS_SUBMIT(7, "Witness & Final Submit", true),
    CERTIFICATE_READY(8, "Completion Record", true)
}

data class OnsitePaymentEntry(
    val id: String = UUID.randomUUID().toString(),
    val method: String,
    val amount: String,
    val reference: String,
    val verification: String = "pending",
    val receivingWorker: String = "",
    val recordedAt: String = Instant.now().toString()
)

private val inspectionItems = listOf(
    "furniture" to "Furniture delivered",
    "boxes" to "Boxes and belongings delivered",
    "placement" to "Agreed furniture placement",
    "assembly" to "Agreed assembly completed",
    "truck" to "Truck checked for remaining belongings",
    "property" to "Property and access areas checked",
    "priorDamage" to "Existing damage reports reviewed",
    "missingItems" to "Missing belongings checked",
    "concerns" to "Customer concerns discussed"
)

private val inspectionOutcomes = listOf(
    "clear" to "No visible damage or concerns reported",
    "damage_reported" to "Damage reported",
    "missing_items" to "Missing belongings reported",
    "some_not_inspected" to "Items not inspected",
    "incomplete_services" to "Incomplete services",
    "disputed" to "Disputed charges"
)

private val paymentStatuses = listOf(
    "paid_in_full" to "Paid in full (verified)",
    "ledger_reviewed" to "Verified payments reviewed",
    "partial_payment" to "Partial payment",
    "split_payment" to "Split payment",
    "deposit_applied" to "Deposit applied",
    "outstanding" to "Balance outstanding",
    "commercial_account" to "Commercial account",
    "pending" to "Payment pending verification",
    "disputed" to "Payment disputed"
)

private val paymentMethods = listOf(
    "cash" to "Cash",
    "payid" to "PayID",
    "bank_transfer" to "Bank transfer",
    "card" to "Card"
)

private val ratingCategories = listOf(
    "professionalism" to "Professionalism",
    "punctuality" to "Punctuality",
    "communication" to "Communication",
    "care" to "Care of belongings"
)

private val ratingWords = listOf("Very dissatisfied", "Dissatisfied", "Average", "Satisfied", "Excellent")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NativeCompletionWizardScreen(
    job: Job,
    preview: JSONObject?,
    completionResult: CompletionCertificateResult?,
    staffWitnessName: String,
    busy: Boolean,
    message: String?,
    onPreview: (JSONObject) -> Unit,
    onCompleteOnsite: (JSONObject) -> Unit,
    onSubmitRemoteWitness: (JSONObject, String) -> Unit,
    onException: (JSONObject) -> Unit,
    onOpenConditionPhotos: () -> Unit,
    onDownloadCertificatePdf: () -> Unit,
    onHandoverLockChanged: (Boolean) -> Unit,
    onVerifyStaffUnlock: suspend (password: String) -> String?,
    requireStaffPasswordOnUnlock: Boolean = true,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var step by remember(job.id) { mutableStateOf(HandoverStep.INSPECTION) }
    var exceptionMode by remember(job.id) { mutableStateOf(false) }
    var remotePortalMode by remember(job.id) { mutableStateOf(false) }
    var showUnlockDialog by remember(job.id) { mutableStateOf(false) }
    var unlockReasonAction by remember(job.id) { mutableStateOf<(() -> Unit)?>(null) }

    // Staff Inspection & Payment state (NONE preselected!)
    var checks by remember(job.id) { mutableStateOf(emptyMap<String, String>()) }
    var outcome by remember(job.id) { mutableStateOf("") }
    var incident by remember(job.id) { mutableStateOf("") }
    var paymentStatus by remember(job.id) { mutableStateOf("") }
    var onsitePayments by remember(job.id) { mutableStateOf(emptyList<OnsitePaymentEntry>()) }
    var draftPayMethod by remember(job.id) { mutableStateOf("payid") }
    var draftPayAmount by remember(job.id) { mutableStateOf("") }
    var draftPayRef by remember(job.id) { mutableStateOf("") }
    var draftPayVerification by remember(job.id) { mutableStateOf("pending") }

    // Exception state
    var exceptionCategory by remember(job.id) { mutableStateOf("") }
    var exceptionWitness by remember(job.id) { mutableStateOf(staffWitnessName) }
    var exceptionReason by remember(job.id) { mutableStateOf("") }

    // Customer Handover state (NONE preselected!)
    var starRating by remember(job.id) { mutableStateOf<Int?>(null) }
    var ratingDeclined by remember(job.id) { mutableStateOf(false) }
    var categoryRatings by remember(job.id) { mutableStateOf(emptyMap<String, Int>()) }
    var customerFeedback by remember(job.id) { mutableStateOf("") }
    var customerName by remember(job.id) { mutableStateOf(job.customerName.orEmpty()) }
    var signerType by remember(job.id) { mutableStateOf("customer") }
    var repRelationship by remember(job.id) { mutableStateOf("") }
    var electronicConsent by remember(job.id) { mutableStateOf(false) }
    var chargesAcknowledged by remember(job.id) { mutableStateOf(false) }

    // Native Handwritten Signatures
    var customerSigBase64 by remember(job.id) { mutableStateOf("") }
    var staffSigBase64 by remember(job.id) { mutableStateOf("") }
    var signatureError by remember(job.id) { mutableStateOf<String?>(null) }
    var handoverRequestId by remember(job.id) { mutableStateOf(UUID.randomUUID().toString()) }

    // Sync navigation lock with shell whenever step changes
    LaunchedEffect(step) {
        onHandoverLockChanged(step.isCustomerFacing)
    }
    DisposableEffect(Unit) {
        onDispose { onHandoverLockChanged(false) }
    }

    // Automatically jump to CERTIFICATE_READY once completionResult arrives
    LaunchedEffect(completionResult) {
        if (completionResult != null) {
            step = HandoverStep.CERTIFICATE_READY
        }
    }

    // Automatically advance from PAYMENT to CHARGES_REVIEW when preview loads
    var requestedPreview by remember(job.id) { mutableStateOf(false) }
    LaunchedEffect(preview, requestedPreview) {
        if (preview != null && requestedPreview && step == HandoverStep.PAYMENT) {
            requestedPreview = false
            val previewCustomer = preview.optString("customerName").trim()
            if (customerName.isBlank() && previewCustomer.isNotBlank()) {
                customerName = previewCustomer
            }
            step = HandoverStep.CHARGES_REVIEW
        }
    }

    fun requestProtectedExit(action: () -> Unit) {
        if (step.isCustomerFacing) {
            if (requireStaffPasswordOnUnlock) {
                unlockReasonAction = action
                showUnlockDialog = true
            } else {
                onHandoverLockChanged(false)
                action()
            }
        } else {
            action()
        }
    }

    BackHandler {
        when {
            exceptionMode -> exceptionMode = false
            remotePortalMode -> remotePortalMode = false
            step == HandoverStep.PAYMENT -> step = HandoverStep.INSPECTION
            step == HandoverStep.CHARGES_REVIEW -> step = HandoverStep.PAYMENT
            step == HandoverStep.CUSTOMER_DECLARATION -> step = HandoverStep.CUSTOMER_RATING
            step == HandoverStep.CUSTOMER_SIGNATURE -> step = HandoverStep.CUSTOMER_DECLARATION
            step.isCustomerFacing -> requestProtectedExit {
                if (step == HandoverStep.CERTIFICATE_READY) onDismiss() else step = HandoverStep.CHARGES_REVIEW
            }
            else -> onDismiss()
        }
    }

    fun buildReviewJson(): JSONObject {
        val onsiteArr = JSONArray()
        onsitePayments.forEach { p ->
            onsiteArr.put(
                JSONObject()
                    .put("verification", p.verification)
                    .put("method", p.method)
                    .put("amount", p.amount)
                    .put("reference", p.reference)
                    .put("receivingWorker", p.receivingWorker.ifBlank { staffWitnessName })
                    .put("recordedAt", p.recordedAt)
            )
        }
        return JSONObject()
            .put("inspection", JSONObject(checks))
            .put("outcome", outcome)
            .put("incident", incident.trim())
            .put("payment", paymentStatus)
            .put("onsitePayments", onsiteArr)
    }

    val needsIncidentNotes = outcome in setOf("damage_reported", "missing_items", "incomplete_services", "disputed")
    val isDisputedFlow = outcome == "disputed" || paymentStatus == "disputed" || onsitePayments.any { it.verification == "disputed" }

    val inspectionMissing = buildList {
        addAll(inspectionItems.filter { it.first !in checks }.map { it.second })
        if (outcome.isEmpty()) add("Inspection outcome")
        if (needsIncidentNotes && incident.isBlank()) add("Incident / concern details")
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(step, exceptionMode, remotePortalMode) {
        scrollState.scrollTo(0)
    }

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("native_completion_wizard")
    ) {
        // Branded HF Executive Top Header
        Column(
            Modifier
                .fillMaxWidth()
                .background(ForestGreen)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.hf_logo),
                        contentDescription = "HF Removals Adelaide",
                        modifier = Modifier.height(42.dp).clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "HF REMOVALS ADELAIDE",
                            color = GoldAccent,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            when {
                                exceptionMode -> "Management Exception"
                                remotePortalMode -> "Remote Portal Staging"
                                else -> "Step ${step.number} of ${HandoverStep.entries.size} · ${step.title}"
                            },
                            color = PureWhite,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("wizard_step_title")
                        )
                    }
                }
                if (step.isCustomerFacing) {
                    Surface(
                        color = GoldAccent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, GoldAccent),
                        modifier = Modifier
                            .clickable {
                                requestProtectedExit {
                                    if (step == HandoverStep.CERTIFICATE_READY) onDismiss() else step = HandoverStep.CHARGES_REVIEW
                                }
                            }
                            .testTag("customer_mode_lock_pill")
                    ) {
                        Row(
                            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = "Customer handover locked", tint = GoldAccent, modifier = Modifier.size(14.dp))
                            Text("Staff Exit", color = PureWhite, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            if (!exceptionMode && !remotePortalMode) {
                LinearProgressIndicator(
                    progress = { step.number.toFloat() / HandoverStep.entries.size.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp)),
                    color = GoldAccent,
                    trackColor = PureWhite.copy(alpha = 0.2f)
                )
            }
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!message.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (exceptionMode) {
                ExceptionRequestSection(
                    category = exceptionCategory,
                    onCategoryChange = { exceptionCategory = it },
                    witness = exceptionWitness,
                    onWitnessChange = { exceptionWitness = it },
                    reason = exceptionReason,
                    onReasonChange = { exceptionReason = it },
                    busy = busy,
                    onSubmit = {
                        onException(
                            JSONObject()
                                .put("category", exceptionCategory)
                                .put("witness", exceptionWitness.trim())
                                .put("reason", exceptionReason.trim())
                        )
                    },
                    onBack = { exceptionMode = false }
                )
            } else if (remotePortalMode && preview != null) {
                RemotePortalWitnessSection(
                    busy = busy,
                    staffWitnessName = staffWitnessName,
                    onSubmit = { staffPng -> onSubmitRemoteWitness(buildReviewJson(), staffPng) },
                    onBack = { remotePortalMode = false }
                )
            } else {
                when (step) {
                    HandoverStep.INSPECTION -> {
                        JobClockSummaryCard(job)
                        SectionCard("Customer Belongings & Property Inspection") {
                            Text(
                                "Offer the customer a reasonable opportunity to inspect their belongings and the relevant property before recording any outcome.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            inspectionItems.forEach { (key, label) ->
                                Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                ChoiceChipRow(
                                    selected = checks[key].orEmpty(),
                                    choices = listOf(
                                        "checked" to "Checked",
                                        "not_applicable" to "Not applicable",
                                        "not_inspected" to "Not inspected"
                                    ),
                                    tagPrefix = "check_$key"
                                ) { checks = checks + (key to it) }
                            }
                        }

                        SectionCard("Inspection Outcome (Not Preselected)") {
                            ChoiceChipRow(
                                selected = outcome,
                                choices = inspectionOutcomes,
                                tagPrefix = "outcome"
                            ) { outcome = it }
                            OutlinedTextField(
                                value = incident,
                                onValueChange = { incident = it.take(4000) },
                                label = {
                                    Text(
                                        if (needsIncidentNotes) "Describe damage, missing items or concern (required)"
                                        else "Damage, missing belongings or concerns (optional)"
                                    )
                                },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth().testTag("wizard_incident_input")
                            )
                            OutlinedButton(
                                onClick = onOpenConditionPhotos,
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("wizard_attach_photo_btn")
                            ) {
                                Text("Capture Supporting Photos with Customer Consent (${job.photos.size})")
                            }
                        }

                        if (inspectionMissing.isNotEmpty()) {
                            Text(
                                "Still required: ${inspectionMissing.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (outcome == "disputed") {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Disputed charges or services require a recorded management exception rather than standard sign-off.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Button(
                                onClick = {
                                    exceptionCategory = "disputed"
                                    if (exceptionReason.isBlank()) exceptionReason = incident
                                    exceptionMode = true
                                },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                            ) { Text("Proceed to Management Exception") }
                        } else {
                            Button(
                                onClick = { step = HandoverStep.PAYMENT },
                                enabled = !busy && inspectionMissing.isEmpty(),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("wizard_next_payment"),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                            ) { Text("Continue to Payment Declaration") }
                        }

                        OutlinedButton(
                            onClick = { exceptionMode = true },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("wizard_request_exception")
                        ) { Text("Customer Refused / Unavailable — Request Exception") }
                    }

                    HandoverStep.PAYMENT -> {
                        SectionCard("Actual Payment Situation") {
                            Text(
                                "Select the accurate payment status. Operational job completion is tracked separately from payment settlement.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            ChoiceChipRow(
                                selected = paymentStatus,
                                choices = paymentStatuses,
                                tagPrefix = "payment"
                            ) { paymentStatus = it }
                        }

                        SectionCard("On-Site & Split Payment Declarations") {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AmberWarm.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, AmberWarm.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Unverified bank transfers and pending on-site payments are recorded for transparency only and are NEVER recognised as received until verified in accounting. Never enter card numbers or banking passwords.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            ChoiceChipRow(
                                selected = draftPayMethod,
                                choices = paymentMethods,
                                tagPrefix = "pay_method"
                            ) { draftPayMethod = it }
                            ChoiceChipRow(
                                selected = draftPayVerification,
                                choices = listOf("pending" to "Pending verification", "disputed" to "Disputed"),
                                tagPrefix = "pay_verif"
                            ) { draftPayVerification = it }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = draftPayAmount,
                                    onValueChange = { draftPayAmount = it.take(14) },
                                    label = { Text("Amount (AUD)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("onsite_pay_amount")
                                )
                                OutlinedTextField(
                                    value = draftPayRef,
                                    onValueChange = { draftPayRef = it.take(160) },
                                    label = { Text("Reference") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("onsite_pay_ref")
                                )
                            }
                            val amountValid = Regex("^\\d{1,10}(\\.\\d{1,2})?$").matches(draftPayAmount.trim()) &&
                                (draftPayAmount.trim().toDoubleOrNull() ?: 0.0) > 0.0
                            OutlinedButton(
                                onClick = {
                                    onsitePayments = onsitePayments + OnsitePaymentEntry(
                                        method = draftPayMethod,
                                        amount = draftPayAmount.trim(),
                                        reference = draftPayRef.trim(),
                                        verification = draftPayVerification,
                                        receivingWorker = staffWitnessName
                                    )
                                    draftPayAmount = ""
                                    draftPayRef = ""
                                },
                                enabled = amountValid && onsitePayments.size < 12,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add_onsite_payment_btn")
                            ) { Text("Add On-Site / Split Payment Entry") }

                            onsitePayments.forEach { entry ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "${entry.method.replace('_', ' ').uppercase()} · AUD ${entry.amount}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                "${entry.verification.replace('_', ' ')}${if (entry.reference.isNotBlank()) " · Ref ${entry.reference}" else ""} · Worker ${entry.receivingWorker.ifBlank { staffWitnessName }}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        TextButton(onClick = { onsitePayments = onsitePayments.filterNot { it.id == entry.id } }) {
                                            Text("Remove")
                                        }
                                    }
                                }
                            }
                        }

                        if (isDisputedFlow) {
                            Button(
                                onClick = {
                                    exceptionCategory = "disputed"
                                    if (exceptionReason.isBlank()) exceptionReason = incident.ifBlank { "Payment or charges disputed on site." }
                                    exceptionMode = true
                                },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                            ) { Text("Submit Disputed Payment Exception") }
                        } else {
                            Button(
                                onClick = {
                                    requestedPreview = true
                                    onPreview(buildReviewJson())
                                },
                                enabled = !busy && paymentStatus.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("wizard_load_charges"),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                            ) { Text(if (busy) "Verifying Final Charges…" else "Verify Final Hours & Charges") }
                        }
                        TextButton(onClick = { step = HandoverStep.INSPECTION }, enabled = !busy) {
                            Text("Back to Inspection")
                        }
                    }

                    HandoverStep.CHARGES_REVIEW -> {
                        val snap = preview?.optJSONObject("snapshot")
                        FinancialSummaryCard(job = job, snapshot = snap)

                        Button(
                            onClick = {
                                handoverRequestId = UUID.randomUUID().toString()
                                step = HandoverStep.CUSTOMER_RATING
                            },
                            enabled = !busy && preview != null,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("wizard_enter_customer_mode"),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                        ) { Text("Hand Phone to Customer (Enter Customer Mode)") }

                        OutlinedButton(
                            onClick = { remotePortalMode = true },
                            enabled = !busy && preview != null,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("wizard_use_remote_portal")
                        ) { Text("Send via Remote Customer Portal Instead") }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(onClick = { step = HandoverStep.PAYMENT }, enabled = !busy) { Text("Edit Payment") }
                            TextButton(
                                onClick = { onPreview(buildReviewJson()) },
                                enabled = !busy
                            ) { Text("Refresh Charges") }
                        }
                    }

                    HandoverStep.CUSTOMER_RATING -> {
                        CustomerWelcomeBanner(customerName.ifBlank { job.customerName ?: "Valued Customer" })
                        SectionCard("How was your experience with HF Removals Adelaide today?") {
                            Text(
                                "Your honest feedback helps us improve. No rating is preselected, and you may decline to rate.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                (1..5).forEach { value ->
                                    val selected = !ratingDeclined && (starRating ?: 0) >= value
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                ratingDeclined = false
                                                starRating = value
                                            }
                                            .padding(6.dp)
                                            .testTag("rating_star_$value")
                                    ) {
                                        Icon(
                                            imageVector = if (selected) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                            contentDescription = "$value star${if (value > 1) "s" else ""}",
                                            tint = if (selected) GoldAccent else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Text(
                                            "$value",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                            starRating?.takeIf { !ratingDeclined }?.let { chosen ->
                                Text(
                                    "$chosen / 5 · ${ratingWords.getOrElse(chosen - 1) { "" }}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            FilterChip(
                                selected = ratingDeclined,
                                onClick = {
                                    ratingDeclined = !ratingDeclined
                                    if (ratingDeclined) starRating = null
                                },
                                label = { Text("Decline to rate") },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("rating_declined_chip")
                            )
                        }

                        SectionCard("Optional Category Ratings & Comments") {
                            ratingCategories.forEach { (key, label) ->
                                val currentScore = categoryRatings[key]
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        (1..5).forEach { n ->
                                            val filled = (currentScore ?: 0) >= n
                                            Icon(
                                                imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                                contentDescription = "$label $n stars",
                                                tint = if (filled) GoldAccent else MaterialTheme.colorScheme.outline,
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clickable { categoryRatings = categoryRatings + (key to n) }
                                                    .padding(2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = customerFeedback,
                                onValueChange = { customerFeedback = it.take(2000) },
                                label = { Text("Optional comments or suggestions") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth().testTag("customer_feedback_input")
                            )
                        }

                        val ratingChoiceMade = ratingDeclined || starRating != null
                        if (!ratingChoiceMade) {
                            Text(
                                "Select a star rating (1–5) or tap \"Decline to rate\" to continue.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { step = HandoverStep.CUSTOMER_DECLARATION },
                            enabled = ratingChoiceMade,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("wizard_next_declaration"),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                        ) { Text("Review Charges & Declaration") }
                    }

                    HandoverStep.CUSTOMER_DECLARATION -> {
                        val snap = preview?.optJSONObject("snapshot")
                        FinancialSummaryCard(job = job, snapshot = snap, compact = true)

                        val declObj = snap?.optJSONObject("declaration")
                        val declText = declObj?.optString("text")?.takeIf {
                            it.isNotBlank() && declObj.optString("sha256") == CompletionDeclaration.EXPECTED_SHA256
                        } ?: CompletionDeclaration.TEXT
                        val declVersion = declObj?.optString("version")?.takeIf { it.isNotBlank() } ?: CompletionDeclaration.VERSION

                        SectionCard("Customer Declaration ($declVersion)") {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    declText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp).testTag("declaration_text_body")
                                )
                            }
                            Text(
                                "Declaration integrity: ${CompletionDeclaration.EXPECTED_SHA256.take(16)}…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        SectionCard("Signer Details & Consent") {
                            OutlinedTextField(
                                value = customerName,
                                onValueChange = { customerName = it.take(160) },
                                label = { Text("Customer or signer full name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("handover_customer_name")
                            )
                            ChoiceChipRow(
                                selected = signerType,
                                choices = listOf("customer" to "Customer", "representative" to "Authorised representative"),
                                tagPrefix = "signer_role"
                            ) { signerType = it }
                            if (signerType == "representative") {
                                OutlinedTextField(
                                    value = repRelationship,
                                    onValueChange = { repRelationship = it.take(160) },
                                    label = { Text("Relationship / authority to customer (required)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("handover_rep_relationship")
                                )
                            }
                            Row(
                                Modifier.fillMaxWidth().clickable { electronicConsent = !electronicConsent }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = electronicConsent,
                                    onCheckedChange = { electronicConsent = it },
                                    modifier = Modifier.testTag("handover_electronic_consent")
                                )
                                Text(
                                    "I consent to completing and signing this completion record electronically.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Row(
                                Modifier.fillMaxWidth().clickable { chargesAcknowledged = !chargesAcknowledged }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = chargesAcknowledged,
                                    onCheckedChange = { chargesAcknowledged = it },
                                    modifier = Modifier.testTag("handover_charges_ack")
                                )
                                Text(
                                    "I have reviewed the final itemised charges, GST, payments received and any outstanding balance.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        val declarationReady = customerName.isNotBlank() &&
                            electronicConsent &&
                            chargesAcknowledged &&
                            (signerType != "representative" || repRelationship.isNotBlank())

                        Button(
                            onClick = { step = HandoverStep.CUSTOMER_SIGNATURE },
                            enabled = declarationReady,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("wizard_next_customer_sig"),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                        ) { Text("Proceed to Customer Signature") }
                        TextButton(onClick = { step = HandoverStep.CUSTOMER_RATING }) { Text("Back to Rating") }
                    }

                    HandoverStep.CUSTOMER_SIGNATURE -> {
                        SectionCard("Customer Signature") {
                            Text(
                                "Signing as ${customerName.trim()}${if (signerType == "representative") " (${repRelationship.trim()})" else ""}. Draw your signature inside the box below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            NativeSignaturePad(
                                label = "Customer signature pad",
                                canvasTag = "customer_signature_canvas",
                                clearTag = "customer_signature_clear",
                                confirmLabel = "Done — Return Phone to HF Staff",
                                confirmTag = "customer_signature_confirm",
                                heightDp = 180,
                                busy = busy,
                                onConfirm = { png ->
                                    customerSigBase64 = png
                                    signatureError = null
                                    step = HandoverStep.STAFF_WITNESS_SUBMIT
                                }
                            )
                        }
                        TextButton(onClick = { step = HandoverStep.CUSTOMER_DECLARATION }) { Text("Back to Declaration") }
                    }

                    HandoverStep.STAFF_WITNESS_SUBMIT -> {
                        val snap = preview?.optJSONObject("snapshot")
                        val money = snap?.optJSONObject("financial")
                        SectionCard("Final Review & Staff Witness") {
                            SummaryLine("Job", job.reference ?: job.title)
                            SummaryLine("Customer signer", customerName.trim())
                            SummaryLine("Inspection outcome", outcome.replace('_', ' '))
                            if (incident.isNotBlank()) SummaryLine("Incident notes", incident.trim())
                            SummaryLine("Payment declaration", paymentStatus.replace('_', ' '))
                            SummaryLine("Total payable", money?.optString("total")?.let { "AUD $it" } ?: "-")
                            SummaryLine("Outstanding balance", money?.optString("balance")?.let { "AUD $it" } ?: "-")
                            SummaryLine(
                                "Customer rating",
                                if (ratingDeclined) "Declined" else "${starRating ?: "-"} / 5"
                            )
                            SummaryLine("Staff witness", staffWitnessName.ifBlank { "HF Staff" })
                            SummaryLine("Customer signature", "Captured")
                        }

                        if (!signatureError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    signatureError.orEmpty(),
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        SectionCard("Staff Witness Signature") {
                            Text(
                                "Confirm you witnessed the handover and sign below as ${staffWitnessName.ifBlank { "HF Staff" }}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            NativeSignaturePad(
                                label = "Staff witness signature pad",
                                canvasTag = "staff_witness_signature_canvas",
                                clearTag = "staff_witness_signature_clear",
                                confirmLabel = if (busy) "Verifying & Completing Job…" else "Verify & Complete Job",
                                confirmTag = "wizard_final_submit",
                                heightDp = 160,
                                busy = busy,
                                onConfirm = { staffPng ->
                                    if (staffPng == customerSigBase64) {
                                        signatureError = "Staff witness signature must be distinct from the customer signature."
                                        return@NativeSignaturePad
                                    }
                                    staffSigBase64 = staffPng
                                    signatureError = null
                                    val reviewHash = preview?.optString("hash").orEmpty()
                                    val declHash = preview?.optJSONObject("snapshot")
                                        ?.optJSONObject("declaration")
                                        ?.optString("sha256")
                                        ?.takeIf { it.isNotBlank() }
                                        ?: CompletionDeclaration.EXPECTED_SHA256
                                    val catObj = JSONObject()
                                    categoryRatings.forEach { (k, v) -> catObj.put(k, v) }
                                    val payload = JSONObject()
                                        .put("requestId", handoverRequestId)
                                        .put("review", buildReviewJson())
                                        .put("reviewHash", reviewHash)
                                        .put("declarationHash", declHash)
                                        .put("customerName", customerName.trim())
                                        .put("signer", signerType)
                                        .put("customerSignature", customerSigBase64)
                                        .put("staffSignature", staffPng)
                                        .put("electronicConsent", true)
                                        .put("chargesAcknowledged", true)
                                        .put("rating", if (ratingDeclined) "declined" else (starRating ?: 1))
                                        .put("feedback", customerFeedback.trim())
                                        .put("categories", catObj)
                                    if (signerType == "representative" && repRelationship.isNotBlank()) {
                                        payload.put("representativeRelationship", repRelationship.trim())
                                    }
                                    onCompleteOnsite(payload)
                                }
                            )
                        }
                        TextButton(onClick = { step = HandoverStep.CUSTOMER_SIGNATURE }, enabled = !busy) {
                            Text("Re-capture Customer Signature")
                        }
                    }

                    HandoverStep.CERTIFICATE_READY -> {
                        val result = completionResult
                        val context = LocalContext.current
                        if (result?.pendingOfflineSync == true) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(2.dp, AmberWarm),
                                modifier = Modifier.fillMaxWidth().testTag("pending_sync_card")
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.Sync, contentDescription = null, tint = AmberWarm)
                                        Text(
                                            "Pending Synchronisation",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = AmberWarm
                                        )
                                    }
                                    Text(
                                        "The customer and staff signatures, reviewed charges, inspection outcome, and declaration have been encrypted on this device with a durable request ID.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        "This job will remain pending until the server verifies permissions, charges, and signature integrity upon reconnection. No duplicate payment or invoice will be created.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(2.dp, EmeraldPositive),
                                modifier = Modifier.fillMaxWidth().testTag("certificate_ready_card")
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldPositive)
                                        Text(
                                            "Job Completed & Certificate Verified",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldPositive
                                        )
                                    }
                                    SummaryLine("Certificate reference", result?.recordId ?: "Verified")
                                    result?.sha256?.let { SummaryLine("Integrity SHA-256", it.take(24) + "…") }
                                    Button(
                                        onClick = onDownloadCertificatePdf,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("download_certificate_btn"),
                                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
                                    ) { Text("Download Signed Completion Certificate (PDF)") }

                                    val reviewUrl = result?.googleReviewUrl
                                    if (!reviewUrl.isNullOrBlank()) {
                                        HorizontalDivider()
                                        Text(
                                            "Optional: If you would like to share a public Google review for HF Removals Adelaide, you may open Google below. Nothing is published automatically.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(reviewUrl)))
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("optional_google_review_btn")
                                        ) { Text("Optional: Leave a Google Review") }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { requestProtectedExit(onDismiss) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("wizard_unlock_finish"),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestActive, contentColor = PureWhite)
                        ) { Text("Unlock & Return to Staff View") }
                    }
                }
            }

            if (!step.isCustomerFacing && !exceptionMode && !remotePortalMode) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Close Completion Wizard") }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showUnlockDialog) {
        StaffUnlockDialog(
            staffName = staffWitnessName,
            onVerify = onVerifyStaffUnlock,
            onUnlocked = {
                showUnlockDialog = false
                onHandoverLockChanged(false)
                unlockReasonAction?.invoke()
                unlockReasonAction = null
            },
            onCancel = {
                showUnlockDialog = false
                unlockReasonAction = null
            }
        )
    }
}

@Composable
private fun StaffUnlockDialog(
    staffName: String,
    onVerify: suspend (String) -> String?,
    onUnlocked: () -> Unit,
    onCancel: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var verifying by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!verifying) onCancel() },
        title = { Text("Staff Authentication Required") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Customer handover mode restricts access to internal business screens. Verify ${staffName.ifBlank { "staff" }} credentials to exit.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    label = { Text("Staff password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth().testTag("staff_unlock_password")
                )
                if (!error.isNullOrBlank()) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        verifying = true
                        val err = onVerify(password)
                        verifying = false
                        if (err == null) onUnlocked() else error = err
                    }
                },
                enabled = !verifying && password.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite),
                modifier = Modifier.testTag("staff_unlock_confirm")
            ) { Text(if (verifying) "Verifying…" else "Unlock") }
        },
        dismissButton = {
            TextButton(onClick = onCancel, enabled = !verifying) { Text("Stay in Customer Mode") }
        }
    )
}

@Composable
private fun CustomerWelcomeBanner(customerName: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ForestGreen,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("CUSTOMER HANDOVER MODE", color = GoldAccent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Text("Thank you, $customerName", color = PureWhite, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Please review your move details, rate your experience, read the declaration, and sign below.",
                color = PureWhite.copy(alpha = 0.88f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun JobClockSummaryCard(job: Job) {
    SectionCard("Recorded Working Hours") {
        SummaryLine("Job reference", job.reference ?: job.title)
        SummaryLine("Customer", job.customerName ?: "-")
        SummaryLine("Pickup -> Delivery", "${job.pickup ?: "-"} -> ${job.destination ?: "-"}")
        if (!job.truck.isNullOrBlank()) SummaryLine("Truck package", job.truck)
        job.crewSize?.let { SummaryLine("Booked movers", "$it movers") }
        SummaryLine("Actual start", job.actualStart?.let { JobFormat.time(it) } ?: "-")
        SummaryLine("Physical finish", job.actualFinish?.let { JobFormat.time(it) } ?: "-")
        SummaryLine(
            "Active working time",
            "${JobFormat.duration(job.workingMinutes)} (Breaks ${JobFormat.duration(job.breakMinutes)}, Waiting ${JobFormat.duration(job.waitingMinutes)})"
        )
    }
}

@Composable
private fun FinancialSummaryCard(job: Job, snapshot: JSONObject?, compact: Boolean = false) {
    val actual = snapshot?.optJSONObject("actual")
    val money = snapshot?.optJSONObject("financial")
    val rows = money?.optJSONArray("rows")
    val shifts = money?.optJSONArray("shifts")
    val onsite = money?.optJSONArray("onsitePayments")
    val balance = money?.optString("balance").orEmpty()
    val isUnpaid = (balance.toDoubleOrNull() ?: 0.0) > 0.0

    SectionCard("Final Itemised Charges & Balance") {
        val truck = snapshot?.optString("truck").orEmpty().ifBlank { job.truck.orEmpty() }
        val crewSize = snapshot?.optInt("crewSize", job.crewSize ?: 0)?.takeIf { it > 0 }
        if (truck.isNotBlank() || crewSize != null) {
            SummaryLine("Package & Crew", listOfNotNull(truck.takeIf { it.isNotBlank() }, crewSize?.let { "$it movers" }).joinToString(" · "))
        }
        if (actual != null) {
            SummaryLine(
                "Verified working time",
                "${JobFormat.duration(actual.optInt("workingMinutes", job.workingMinutes))} (Breaks ${JobFormat.duration(actual.optInt("breakMinutes", job.breakMinutes))})"
            )
        }
        if (!compact && shifts != null && shifts.length() > 0) {
            repeat(shifts.length()) { i ->
                val s = shifts.getJSONObject(i)
                val callStr = buildString {
                    if ((s.optString("callHours").toDoubleOrNull() ?: 0.0) > 0.0) append(" · Call-out ${s.optString("callHours")}h")
                    if ((s.optString("callFee").toDoubleOrNull() ?: 0.0) > 0.0) append(" · Call-out fee AUD ${s.optString("callFee")}")
                }
                SummaryLine("Agreed rate", "AUD ${s.optString("rate")}/hr · ${s.optInt("movers")} movers$callStr")
            }
        }
        if (!compact && rows != null) {
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            repeat(rows.length()) { i ->
                val line = rows.getJSONObject(i)
                val desc = line.optString("description") + if (line.optBoolean("discount")) " (Discount)" else ""
                SummaryLine(desc, "AUD ${line.optString("value")}")
            }
        }
        if (money != null) {
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            money.optString("subtotal").takeIf { it.isNotBlank() }?.let { SummaryLine("Subtotal (ex GST)", "AUD $it") }
            money.optString("discounts").takeIf { (it.toDoubleOrNull() ?: 0.0) > 0.0 }?.let { SummaryLine("Discounts", "-AUD $it") }
            SummaryLine("GST", "AUD ${money.optString("gst")}")
            SummaryLine("Total payable", "AUD ${money.optString("total")}", bold = true)
            money.optString("depositAmount").takeIf { (it.toDoubleOrNull() ?: 0.0) > 0.0 }?.let { SummaryLine("Previous deposit", "AUD $it") }
            SummaryLine("Verified payments received", "AUD ${money.optString("paid")}")
            money.optString("credited").takeIf { (it.toDoubleOrNull() ?: 0.0) > 0.0 }?.let { SummaryLine("Credits applied", "AUD $it") }
            SummaryLine(
                "Outstanding balance",
                if (isUnpaid) "AUD $balance (UNPAID)" else "AUD ${balance.ifBlank { "0.00" }} (PAID)",
                bold = true,
                highlightColor = if (isUnpaid) MaterialTheme.colorScheme.error else EmeraldPositive
            )
            if (onsite != null && onsite.length() > 0) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text("Declared on-site payments (verification status):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                repeat(onsite.length()) { i ->
                    val p = onsite.getJSONObject(i)
                    val verif = p.optString("verification")
                    val suffix = if (verif == "pending") " · NOT YET VERIFIED AS RECEIVED" else " · $verif"
                    Text(
                        "• ${p.optString("method").replace('_', ' ')} AUD ${p.optString("amount")}$suffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Text(
                "Charge snapshot unavailable. Connect to verify issued invoice charges before handover.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, bold: Boolean = false, highlightColor: Color? = null) {
    if (value.length > 34) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
                color = highlightColor ?: MaterialTheme.colorScheme.onSurface
            )
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(0.46f).padding(end = 10.dp)
            )
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
                color = highlightColor ?: MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                modifier = Modifier.weight(0.54f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceChipRow(
    selected: String,
    choices: List<Pair<String, String>>,
    tagPrefix: String,
    onSelect: (String) -> Unit
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        choices.forEach { (key, label) ->
            val isSelected = key == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(key) },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ForestGreen,
                    selectedLabelColor = PureWhite
                ),
                modifier = Modifier.heightIn(min = 48.dp).testTag("${tagPrefix}_$key")
            )
        }
    }
}

@Composable
private fun NativeSignaturePad(
    label: String,
    canvasTag: String,
    clearTag: String,
    confirmLabel: String,
    confirmTag: String,
    heightDp: Int,
    busy: Boolean,
    onConfirm: (String) -> Unit
) {
    var box by remember { mutableStateOf(IntSize.Zero) }
    var strokes by remember { mutableStateOf(emptyList<List<Pair<Float, Float>>>()) }
    var current by remember { mutableStateOf(emptyList<Pair<Float, Float>>()) }
    val hasInk = SignatureRenderer.hasInk(strokes)

    Box(
        Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(BorderStroke(1.5.dp, ForestGreen.copy(alpha = 0.6f)), RoundedCornerShape(12.dp))
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .onSizeChanged { box = it }
                .semantics { contentDescription = "$label. Draw with your finger." }
                .testTag(canvasTag)
                .pointerInput(busy) {
                    if (!busy) {
                        detectDragGestures(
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
                }
        ) {
            (strokes + listOf(current)).filter { it.size >= 2 }.forEach { stroke ->
                val path = Path().apply {
                    moveTo(stroke.first().first, stroke.first().second)
                    stroke.drop(1).forEach { lineTo(it.first, it.second) }
                }
                drawPath(path, Color(0xFF073D2F), style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        if (!hasInk && current.isEmpty()) {
            Text(
                "Sign here",
                color = Color(0xFF8A9691),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (hasInk) "Signature captured" else "Signature required",
            style = MaterialTheme.typography.bodySmall,
            color = if (hasInk) EmeraldPositive else MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(
            onClick = { strokes = emptyList(); current = emptyList() },
            enabled = !busy && hasInk,
            modifier = Modifier.testTag(clearTag)
        ) { Text("Clear signature") }
    }

    Button(
        onClick = { onConfirm(SignatureRenderer.toPngBase64(strokes, box.width.toFloat(), box.height.toFloat())) },
        enabled = !busy && hasInk && box.width > 0 && box.height > 0,
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag(confirmTag),
        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
    ) { Text(confirmLabel) }
}

@Composable
private fun ExceptionRequestSection(
    category: String,
    onCategoryChange: (String) -> Unit,
    witness: String,
    onWitnessChange: (String) -> Unit,
    reason: String,
    onReasonChange: (String) -> Unit,
    busy: Boolean,
    onSubmit: () -> Unit,
    onBack: () -> Unit
) {
    SectionCard("Controlled Management Exception") {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text(
                    "Never fabricate a customer signature or withhold customer belongings. Submit this exception for authorised management review.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
        ChoiceChipRow(
            selected = category,
            choices = listOf(
                "refused" to "Customer refused",
                "unavailable" to "Customer unavailable",
                "unable" to "Customer unable to sign",
                "disputed" to "Services or charges disputed"
            ),
            tagPrefix = "exception_cat"
        ) { onCategoryChange(it) }
        OutlinedTextField(
            value = witness,
            onValueChange = { onWitnessChange(it.take(160)) },
            label = { Text("Staff witness name (required)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("exception_witness_input")
        )
        OutlinedTextField(
            value = reason,
            onValueChange = { onReasonChange(it.take(3000)) },
            label = { Text("Detailed reason & supporting evidence (min 10 chars)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("exception_reason_input")
        )
        Button(
            onClick = onSubmit,
            enabled = !busy && category.isNotEmpty() && witness.isNotBlank() && reason.trim().length >= 10,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("exception_submit_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
        ) { Text("Submit Exception for Management Approval") }
        TextButton(onClick = onBack, enabled = !busy) { Text("Back to Inspection") }
    }
}

@Composable
private fun RemotePortalWitnessSection(
    busy: Boolean,
    staffWitnessName: String,
    onSubmit: (String) -> Unit,
    onBack: () -> Unit
) {
    SectionCard("Remote Customer Portal Handover (Alternative)") {
        Text(
            "Sign as staff witness (${staffWitnessName.ifBlank { "HF Staff" }}) to publish this verified review to the customer's secure job portal link.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        NativeSignaturePad(
            label = "Staff witness signature for remote portal",
            canvasTag = "remote_witness_canvas",
            clearTag = "remote_witness_clear",
            confirmLabel = "Stage for Remote Customer Portal",
            confirmTag = "remote_witness_submit",
            heightDp = 160,
            busy = busy,
            onConfirm = onSubmit
        )
        TextButton(onClick = onBack, enabled = !busy) { Text("Back to Charge Summary") }
    }
}
