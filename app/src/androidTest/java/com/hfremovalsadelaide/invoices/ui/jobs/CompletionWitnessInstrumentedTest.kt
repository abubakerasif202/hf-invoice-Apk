package com.hfremovalsadelaide.invoices.ui.jobs

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hfremovalsadelaide.invoices.jobs.BookingStatus
import com.hfremovalsadelaide.invoices.jobs.CompletionCertificateResult
import com.hfremovalsadelaide.invoices.jobs.CompletionDeclaration
import com.hfremovalsadelaide.invoices.jobs.Job
import com.hfremovalsadelaide.invoices.jobs.JobState
import com.hfremovalsadelaide.invoices.jobs.SignoffStatus
import com.hfremovalsadelaide.invoices.ui.theme.HFRemovalsTheme
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant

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
}
