package com.hfremovalsadelaide.invoices.ui.jobs

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hfremovalsadelaide.invoices.jobs.BookingStatus
import com.hfremovalsadelaide.invoices.jobs.CompletionCertificateResult
import com.hfremovalsadelaide.invoices.jobs.CompletionDeclaration
import com.hfremovalsadelaide.invoices.jobs.Job
import com.hfremovalsadelaide.invoices.jobs.JobState
import com.hfremovalsadelaide.invoices.jobs.SignoffStatus
import com.hfremovalsadelaide.invoices.network.ApiResult
import com.hfremovalsadelaide.invoices.offline.EncryptedStore
import com.hfremovalsadelaide.invoices.offline.OfflineOpKind
import com.hfremovalsadelaide.invoices.offline.OfflineSyncQueue
import com.hfremovalsadelaide.invoices.ui.theme.HFRemovalsTheme
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class CompletionWitnessInstrumentedTest {
    @get:Rule val rule = createComposeRule()

    private val job = Job(
        id = "qa-synthetic",
        title = "Synthetic Adelaide Move",
        scheduledStart = Instant.parse("2026-12-08T00:00:00Z"),
        scheduledEnd = Instant.parse("2026-12-08T04:00:00Z"),
        dateOnly = false,
        serviceDate = "2026-12-08",
        bookingStatus = BookingStatus.CONFIRMED,
        cancelled = false,
        state = JobState.AWAITING_COMPLETION,
        signoff = SignoffStatus.NONE,
        reference = "QA-001",
        customerName = "Synthetic Customer",
        customerPhone = "0400 123 456",
        pickup = "10 King William St, Adelaide",
        destination = "42 The Parade, Norwood",
        truck = "MR Truck · 12 tonne",
        crewSize = 2,
        notes = null,
        assignees = listOf("Alex Mover", "Ben Driver"),
        actualStart = Instant.parse("2026-12-08T00:00:00Z"),
        actualFinish = Instant.parse("2026-12-08T03:00:00Z"),
        elapsedMinutes = 180,
        breakMinutes = 0,
        workingMinutes = 180,
        mandatoryCompletion = true
    )

    private val samplePreview = JSONObject(
        """{
          "hash": "${"b".repeat(64)}",
          "customerName": "Synthetic Customer",
          "staffWitness": "Alex Mover",
          "snapshot": {
            "jobReference": "QA-001",
            "truck": "MR Truck · 12 tonne",
            "crewSize": 2,
            "actual": {"workingMinutes": 180, "breakMinutes": 0},
            "financial": {
              "invoiceNumber": "HF-QA-001",
              "subtotal": "592.00",
              "gst": "59.20",
              "total": "651.20",
              "paid": "100.00",
              "depositAmount": "100.00",
              "balance": "551.20",
              "rows": [
                {"description": "2026-12-08 · Labour (3.00 hr)", "value": "444.00", "discount": false},
                {"description": "2026-12-08 · Call-out (1.00 hr)", "value": "148.00", "discount": false}
              ],
              "shifts": [{"rate": "148", "movers": 2, "callHours": "1", "callFee": "0"}]
            },
            "declaration": {
              "version": "${CompletionDeclaration.VERSION}",
              "sha256": "${CompletionDeclaration.EXPECTED_SHA256}",
              "text": ${JSONObject.quote(CompletionDeclaration.TEXT)}
            }
          }
        }"""
    )

    private fun shot(name: String) {
        val root = InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null)
        val folder = File(root, "mandatory-completion-shots").apply { mkdirs() }
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        File(folder, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun nativeWizardInspectionAndCustomerRatingFlow() {
        rule.setContent {
            HFRemovalsTheme {
                NativeCompletionWizardScreen(
                    job = job,
                    preview = samplePreview,
                    completionResult = null,
                    staffWitnessName = "Alex Mover",
                    busy = false,
                    message = null,
                    onPreview = {},
                    onCompleteOnsite = {},
                    onSubmitRemoteWitness = { _, _ -> },
                    onException = {},
                    onOpenConditionPhotos = {},
                    onDownloadCertificatePdf = {},
                    onHandoverLockChanged = {},
                    onVerifyStaffUnlock = { null },
                    requireStaffPasswordOnUnlock = false,
                    onDismiss = {}
                )
            }
        }

        rule.onNodeWithText("Step 1 of 8 · Inspection & Belongings").assertIsDisplayed()
        shot("01-native-inspection.png")

        listOf("furniture", "boxes", "placement", "assembly", "truck", "property", "priorDamage", "missingItems", "concerns")
            .forEach { key ->
                rule.onNodeWithTag("check_${key}_checked").performScrollTo().performClick()
            }
        rule.onNodeWithTag("outcome_clear").performScrollTo().performClick()
        rule.onNodeWithTag("wizard_next_payment").performScrollTo().performClick()

        rule.onNodeWithTag("payment_outstanding").performScrollTo().performClick()
        rule.onNodeWithTag("wizard_load_charges").performScrollTo().performClick()

        rule.onNodeWithText("AUD 651.20").performScrollTo().assertIsDisplayed()
        shot("02-native-charges.png")

        rule.onNodeWithTag("wizard_enter_customer_mode").performScrollTo().performClick()
        rule.onNodeWithText("How was your experience with HF Removals Adelaide today?").performScrollTo().assertIsDisplayed()
        shot("03-native-customer-rating.png")

        rule.onNodeWithTag("rating_star_5").performScrollTo().performClick()
        rule.onNodeWithTag("wizard_next_declaration").performScrollTo().performClick()
        rule.onNodeWithTag("declaration_text_body").performScrollTo().assertIsDisplayed()
        shot("04-native-declaration.png")
    }

    @Test
    fun verifiedCertificateReadyDisplaysHashAndPdfAction() {
        rule.setContent {
            HFRemovalsTheme {
                NativeCompletionWizardScreen(
                    job = job,
                    preview = samplePreview,
                    completionResult = CompletionCertificateResult(
                        jobId = job.id,
                        recordId = "CERT-QA-991",
                        sha256 = "29ff5714f6608fa2f6caa26d4d66fdb2a1b3665f05b9decfdd49e63aa93921ec",
                        certificateUrl = "/api/jobs/qa-synthetic/completion-pdf",
                        googleReviewUrl = "https://g.page/r/example/review",
                        pendingOfflineSync = false
                    ),
                    staffWitnessName = "Alex Mover",
                    busy = false,
                    message = null,
                    onPreview = {},
                    onCompleteOnsite = {},
                    onSubmitRemoteWitness = { _, _ -> },
                    onException = {},
                    onOpenConditionPhotos = {},
                    onDownloadCertificatePdf = {},
                    onHandoverLockChanged = {},
                    onVerifyStaffUnlock = { null },
                    requireStaffPasswordOnUnlock = false,
                    onDismiss = {}
                )
            }
        }

        rule.onNodeWithText("Job Completed & Certificate Verified").assertIsDisplayed()
        rule.onNodeWithTag("download_certificate_btn").assertIsDisplayed()
        shot("05-native-certificate-ready.png")
    }

    @Test
    fun completeNativeHandoverWithActualSignaturesPaymentSubmitAndCertificateDownload() {
        var submittedPayload: JSONObject? = null
        var certResult by mutableStateOf<CompletionCertificateResult?>(null)
        var locked = false
        var downloaded = false

        rule.setContent {
            HFRemovalsTheme {
                NativeCompletionWizardScreen(
                    job = job,
                    preview = samplePreview,
                    completionResult = certResult,
                    staffWitnessName = "Alex Mover",
                    busy = false,
                    message = null,
                    onPreview = {},
                    onCompleteOnsite = { payload ->
                        submittedPayload = payload
                        certResult = CompletionCertificateResult(
                            jobId = job.id,
                            recordId = "CERT-E2E-2026",
                            sha256 = "29ff5714f6608fa2f6caa26d4d66fdb2a1b3665f05b9decfdd49e63aa93921ec",
                            certificateUrl = "/api/jobs/qa-synthetic/completion-pdf",
                            googleReviewUrl = null,
                            pendingOfflineSync = false
                        )
                    },
                    onSubmitRemoteWitness = { _, _ -> },
                    onException = {},
                    onOpenConditionPhotos = {},
                    onDownloadCertificatePdf = { downloaded = true },
                    onHandoverLockChanged = { locked = it },
                    onVerifyStaffUnlock = { null },
                    requireStaffPasswordOnUnlock = false,
                    onDismiss = {}
                )
            }
        }

        // Step 1: All 9 inspection checks + clear outcome
        listOf("furniture", "boxes", "placement", "assembly", "truck", "property", "priorDamage", "missingItems", "concerns")
            .forEach { key -> rule.onNodeWithTag("check_${key}_checked").performScrollTo().performClick() }
        rule.onNodeWithTag("outcome_clear").performScrollTo().performClick()
        rule.onNodeWithTag("wizard_next_payment").performScrollTo().performClick()

        // Step 2: Split payment declaration with unverified on-site entry
        rule.onNodeWithTag("payment_split_payment").performScrollTo().performClick()
        rule.onNodeWithTag("onsite_pay_amount").performScrollTo().performTextInput("200.00")
        rule.onNodeWithTag("onsite_pay_ref").performScrollTo().performTextInput("PAYID-901")
        rule.onNodeWithTag("add_onsite_payment_btn").performScrollTo().performClick()
        rule.onNodeWithTag("wizard_load_charges").performScrollTo().performClick()

        // Step 3: Charges review -> Enter Customer Mode
        rule.onNodeWithTag("wizard_enter_customer_mode").performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue(locked)

        // Step 4: Interactive 4-star rating + comment
        rule.onNodeWithTag("rating_star_4").performScrollTo().performClick()
        rule.onNodeWithTag("customer_feedback_input").performScrollTo().performTextInput("Careful crew and smooth handover.")
        rule.onNodeWithTag("wizard_next_declaration").performScrollTo().performClick()

        // Step 5: Declaration + explicit consent checkboxes
        rule.onNodeWithTag("handover_electronic_consent").performScrollTo().performClick()
        rule.onNodeWithTag("handover_charges_ack").performScrollTo().performClick()
        rule.onNodeWithTag("wizard_next_customer_sig").performScrollTo().performClick()

        // Step 6: Real customer handwritten signature drag
        rule.onNodeWithTag("customer_signature_canvas").performScrollTo().performTouchInput {
            down(Offset(width * 0.15f, height * 0.30f))
            moveTo(Offset(width * 0.50f, height * 0.70f))
            moveTo(Offset(width * 0.85f, height * 0.35f))
            up()
        }
        rule.waitForIdle()
        shot("06-native-customer-signature.png")
        rule.onNodeWithTag("customer_signature_confirm").performScrollTo().performClick()

        // Step 7: Distinct real staff witness signature drag + submit
        rule.onNodeWithTag("staff_witness_signature_canvas").performScrollTo().performTouchInput {
            down(Offset(width * 0.80f, height * 0.25f))
            moveTo(Offset(width * 0.45f, height * 0.65f))
            moveTo(Offset(width * 0.15f, height * 0.75f))
            up()
        }
        rule.waitForIdle()
        shot("07-native-staff-witness.png")
        rule.onNodeWithTag("wizard_final_submit").performScrollTo().performClick()
        rule.waitForIdle()

        // Verify submitted payload integrity
        val payload = submittedPayload
        assertNotNull(payload)
        val custSig = payload!!.getString("customerSignature")
        val staffSig = payload.getString("staffSignature")
        assertTrue(custSig.startsWith("iVBORw0KGgo"))
        assertTrue(staffSig.startsWith("iVBORw0KGgo"))
        assertNotEquals(custSig, staffSig)
        assertEquals(CompletionDeclaration.EXPECTED_SHA256, payload.getString("declarationHash"))
        assertEquals(4, payload.getInt("rating"))
        assertTrue(payload.getBoolean("electronicConsent"))
        assertTrue(payload.getBoolean("chargesAcknowledged"))
        assertEquals("PAYID-901", payload.getJSONObject("review").getJSONArray("onsitePayments").getJSONObject(0).getString("reference"))
        assertEquals("pending", payload.getJSONObject("review").getJSONArray("onsitePayments").getJSONObject(0).getString("verification"))

        // Step 8: Certificate verified + download action
        rule.onNodeWithText("Job Completed & Certificate Verified").assertIsDisplayed()
        rule.onNodeWithTag("download_certificate_btn").performScrollTo().performClick()
        assertTrue(downloaded)
    }

    @Test
    fun offlineCompletionSurvivesApplicationRestartAndFlushesOnReconnect() = runBlocking {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val accountId = "qa-restart-${UUID.randomUUID()}"
        val requestId = UUID.randomUUID().toString()
        val store1 = EncryptedStore(ctx)
        val queue1 = OfflineSyncQueue(store1)
        try {
            queue1.bindAccount(accountId)
            val payload = JSONObject()
                .put("requestId", requestId)
                .put("reviewHash", "c".repeat(64))
                .put("declarationHash", CompletionDeclaration.EXPECTED_SHA256)
                .put("customerName", "Restart-Secret-Customer-99")
                .put("signer", "customer")
                .put("customerSignature", "customer-sig-marker-99")
                .put("staffSignature", "staff-sig-marker-99")
                .put("electronicConsent", true)
                .put("chargesAcknowledged", true)
                .put("rating", 3)
            queue1.enqueue(
                kind = OfflineOpKind.COMPLETION_HANDOVER,
                jobId = job.id,
                label = "Offline Customer Handover",
                payload = payload,
                idempotencyKey = requestId,
                assignmentEpoch = "epoch-restart-1"
            )
            assertEquals(1, queue1.pendingCount)
            assertTrue(job.id in queue1.pendingCompletionJobIds())

            // Confirm encrypted storage on disk does not contain plaintext sensitive customer data
            val rawDir = ctx.filesDir.resolve("hf_secure_cache")
            val onDiskAll = rawDir.listFiles().orEmpty().joinToString("\n") { it.readText() }
            assertFalse(onDiskAll.contains("Restart-Secret-Customer-99"))
            assertFalse(onDiskAll.contains("customer-sig-marker-99"))

            // Simulate full application restart with a fresh EncryptedStore + OfflineSyncQueue instance
            var flushedKey: String? = null
            var flushedKind: String? = null
            val queueAfterRestart = OfflineSyncQueue(EncryptedStore(ctx)) { body ->
                val op = body.getJSONArray("operations").getJSONObject(0)
                flushedKey = op.getString("idempotencyKey")
                flushedKind = op.getString("kind")
                val res = JSONObject()
                    .put("idempotencyKey", flushedKey)
                    .put("status", "applied")
                ApiResult.Success(JSONObject().put("results", JSONArray().put(res)))
            }
            queueAfterRestart.bindAccount(accountId)
            assertEquals(1, queueAfterRestart.pendingCount)
            assertEquals(requestId, queueAfterRestart.operations.value.single().idempotencyKey)
            assertEquals(OfflineOpKind.COMPLETION_HANDOVER, queueAfterRestart.operations.value.single().kind)

            // Reconnect and flush
            val flush = queueAfterRestart.flush() as ApiResult.Success
            assertEquals(1, flush.data.applied)
            assertEquals(0, queueAfterRestart.pendingCount)
            assertEquals(requestId, flushedKey)
            assertEquals("completion_handover", flushedKind)
        } finally {
            queue1.clearAccount(accountId)
        }
    }
}
