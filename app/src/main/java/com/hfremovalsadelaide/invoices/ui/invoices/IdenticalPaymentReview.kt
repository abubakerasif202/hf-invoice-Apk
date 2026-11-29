package com.hfremovalsadelaide.invoices.ui.invoices

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hfremovalsadelaide.invoices.data.IdenticalPayment
import com.hfremovalsadelaide.invoices.ui.theme.ForestGreen
import com.hfremovalsadelaide.invoices.ui.theme.PureWhite

const val IDENTICAL_PAYMENT_REASON_LABEL = "Reason this is a separate payment"
const val IDENTICAL_PAYMENT_CONFIRM_LABEL = "Confirm separate payment"

fun isIdenticalPaymentReasonValid(reason: String): Boolean = IdenticalPayment.normaliseReason(reason) != null

/**
 * The server message and reason field shown when a payment matches one already recorded (same date, amount and
 * reference). Announced politely so screen readers hear why the save did not go through.
 */
@Composable
fun IdenticalPaymentReviewSection(
    message: String,
    reason: String,
    onReasonChange: (String) -> Unit,
    enabled: Boolean,
    error: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
        modifier = modifier.fillMaxWidth().testTag("identical_payment_review")
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Possible duplicate payment",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            OutlinedTextField(
                value = reason,
                onValueChange = { onReasonChange(it.take(IdenticalPayment.MAX_REASON)) },
                enabled = enabled,
                label = { Text(IDENTICAL_PAYMENT_REASON_LABEL) },
                supportingText = { Text("At least ${IdenticalPayment.MIN_REASON} characters. Recorded in the audit trail.") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("identical_payment_reason")
            )
            error?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }
    }
}

@Composable
fun IdenticalPaymentConfirmButton(reason: String, busy: Boolean, onConfirm: (String) -> Unit) {
    val valid = isIdenticalPaymentReasonValid(reason)
    Button(
        onClick = { onConfirm(reason) },
        enabled = !busy && valid,
        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = PureWhite)
    ) { Text(IDENTICAL_PAYMENT_CONFIRM_LABEL) }
}

/** Stand-alone review for actions without their own dialog (Mark Paid, bank match). */
@Composable
fun IdenticalPaymentReviewDialog(
    title: String,
    message: String,
    busy: Boolean,
    error: String?,
    onConfirm: (String) -> Unit,
    onCancel: () -> Unit
) {
    var reason by rememberSaveable(message) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!busy) onCancel() },
        title = { Text(title) },
        text = { IdenticalPaymentReviewSection(message, reason, { reason = it }, enabled = !busy, error = error) },
        confirmButton = { IdenticalPaymentConfirmButton(reason, busy, onConfirm) },
        dismissButton = { TextButton(onClick = onCancel, enabled = !busy) { Text("Cancel") } }
    )
}
