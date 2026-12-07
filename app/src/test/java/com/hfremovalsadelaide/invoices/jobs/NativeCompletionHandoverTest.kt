package com.hfremovalsadelaide.invoices.jobs

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.hfremovalsadelaide.invoices.network.ApiResult
import com.hfremovalsadelaide.invoices.offline.CipherBox
import com.hfremovalsadelaide.invoices.offline.EncryptedStore
import com.hfremovalsadelaide.invoices.offline.OfflineOpKind
import com.hfremovalsadelaide.invoices.offline.OfflineSyncQueue
import com.hfremovalsadelaide.invoices.offline.QueueOpStatus
import com.hfremovalsadelaide.invoices.ui.jobs.NativeCompletionWizardScreen
import com.hfremovalsadelaide.invoices.ui.theme.HFRemovalsTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NativeCompletionHandoverTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val xorCipher = object : CipherBox {
        override fun encrypt(plainText: String): ByteArray =
            plainText.toByteArray(Charsets.UTF_8).map { (it.toInt() xor 0x3C).toByte() }.toByteArray()

        override fun decrypt(cipherBlob: ByteArray): String? =
            String(cipherBlob.map { (it.toInt() xor 0x3C).toByte() }.toByteArray(), Charsets.UTF_8)
    }

    private fun sampleJob(state: JobState = JobState.AWAITING_COMPLETION) = Job(
        id = "11111111-1111-4111-8111-111111111111",
        title = "Adelaide Move",
        scheduledStart = Instant.parse("2026-12-08T00:00:00Z"),
        scheduledEnd = Instant.parse("2026-12-08T04:00:00Z"),
        dateOnly = false,
        serviceDate = "2026-12-08",
        bookingStatus = BookingStatus.CONFIRMED,
        cancelled = false,
        state = state,
        signoff = SignoffStatus.NONE,
        reference = "HF-JOB-409",
        customerName = "Sam Taylor",
        customerPhone = "0400 000 000",
        pickup = "10 Green St, Adelaide",
        destination = "25 Gold Ave, Norwood",
        truck = "MR Truck · 12 tonne",
        crewSize = 2,
        notes = null,
        assignees = listOf("Alex Mover", "Ben Driver"),
        actualStart = Instant.parse("2026-12-08T00:00:00Z"),
        actualFinish = Instant.parse("2026-12-08T03:00:00Z"),
        elapsedMinutes = 180,
        breakMinutes = 0,
        workingMinutes = 180,
        assignmentEpoch = "epoch-1",
        mandatoryCompletion = true
    )

    private fun samplePreview() = JSONObject(
        """{
          "hash": "${"a".repeat(64)}",
          "customerName": "Sam Taylor",
          "staffWitness": "Alex Mover",
          "snapshot": {
            "jobReference": "HF-JOB-409",
            "truck": "MR Truck · 12 tonne",
            "crewSize": 2,
            "actual": {"workingMinutes": 180, "breakMinutes": 0},
            "financial": {
              "invoiceNumber": "HF-2026-009",
              "subtotal": "592.00",
              "gst": "59.20",
              "total": "651.20",
              "paid": "100.00",
              "depositAmount": "100.00",
              "balance": "551.20",
              "rows": [
                {"description": "2026-12-08 · Labour", "value": "444.00", "discount": false},
                {"description": "2026-12-08 · Call-out", "value": "148.00", "discount": false}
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

    @Test
    fun `HF-COMPLETION-V1 declaration hash matches backend verbatim`() {
        assertEquals("HF-COMPLETION-V1", CompletionDeclaration.VERSION)
        assertEquals(CompletionDeclaration.EXPECTED_SHA256, CompletionDeclaration.SHA256)
    }

    @Test
    fun `offline native handover queues encrypted evidence and preserves stale conflict without marking job completed`() = runTest {
        val ctx = RuntimeEnvironment.getApplication()
        val store = EncryptedStore(ctx, xorCipher).apply { clearAll() }
        val queue = OfflineSyncQueue(store) { body ->
            val op = body.getJSONArray("operations").getJSONObject(0)
            assertEquals("completion_handover", op.getString("kind"))
            val res = JSONObject()
                .put("idempotencyKey", op.getString("idempotencyKey"))
                .put("status", "conflict")
                .put("error", "The completion record changed. Review the updated hours and charges before signing.")
            ApiResult.Success(JSONObject().put("results", JSONArray().put(res)))
        }
        queue.bindAccount("staff-1")

        val job = sampleJob()
        val gateway = FakeCompletionGateway(job)
        var syncScheduled = false
        val vm = JobsViewModel(
            gateway = gateway,
            syncQueue = queue,
            isNetworkAvailable = { false },
            scheduleOfflineSync = { syncScheduled = true }
        )

        val payload = JSONObject()
            .put("requestId", "22222222-2222-4222-8222-222222222222")
            .put("reviewHash", "a".repeat(64))
            .put("declarationHash", CompletionDeclaration.EXPECTED_SHA256)
            .put("customerName", "Sam Taylor")
            .put("signer", "customer")
            .put("customerSignature", "c-sig")
            .put("staffSignature", "s-sig")
            .put("electronicConsent", true)
            .put("chargesAcknowledged", true)
            .put("rating", 1)

        vm.submitOnsiteCompletion(job.id, payload)
        advanceUntilIdle()

        assertTrue(syncScheduled)
        assertTrue(vm.state.value.completionResult?.pendingOfflineSync == true)
        assertTrue(job.id in vm.state.value.pendingCompletionJobIds)
        assertEquals(1, queue.pendingCount)
        assertEquals(OfflineOpKind.COMPLETION_HANDOVER, queue.operations.value.single().kind)

        // Flush receives stale reviewHash conflict -> signed evidence MUST be preserved intact in encrypted queue
        val flush = queue.flush() as ApiResult.Success
        assertEquals(1, flush.data.conflicts)
        val preserved = queue.completionConflictFor(job.id)
        assertNotNull(preserved)
        assertEquals(QueueOpStatus.CONFLICT, preserved?.status)
        assertEquals("c-sig", preserved?.payload?.getString("customerSignature"))
        assertEquals(1, preserved?.payload?.getInt("rating"))
    }

    @Test
    fun `native wizard enforces non-preselected inspection, customer lock mode, negative rating, and staff unlock`() {
        val job = sampleJob()
        val preview = samplePreview()
        var locked = false
        var unlocked = false

        composeRule.setContent {
            HFRemovalsTheme {
                NativeCompletionWizardScreen(
                    job = job,
                    preview = preview,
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
                    onHandoverLockChanged = { locked = it },
                    onVerifyStaffUnlock = { pwd -> if (pwd == "staff-secret") null else "Invalid password" },
                    requireStaffPasswordOnUnlock = true,
                    onDismiss = { unlocked = true }
                )
            }
        }

        // Step 1: Cannot continue until all 9 inspection checks + explicit outcome are selected
        composeRule.onNodeWithTag("wizard_next_payment").performScrollTo().assertIsNotEnabled()
        listOf("furniture", "boxes", "placement", "assembly", "truck", "property", "priorDamage", "missingItems", "concerns")
            .forEach { key ->
                composeRule.onNodeWithTag("check_${key}_checked").performScrollTo().performClick()
            }
        composeRule.onNodeWithTag("outcome_missing_items").performScrollTo().performClick()
        // Incident details mandatory for missing_items
        composeRule.onNodeWithTag("wizard_next_payment").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("wizard_incident_input").performScrollTo().performTextInput("Missing lamp box")
        composeRule.onNodeWithTag("wizard_next_payment").performScrollTo().assertIsEnabled().performClick()

        // Step 2: Payment declaration + split payment entry
        composeRule.onNodeWithTag("payment_partial_payment").performScrollTo().performClick()
        composeRule.onNodeWithTag("onsite_pay_amount").performScrollTo().performTextInput("200.00")
        composeRule.onNodeWithTag("add_onsite_payment_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("wizard_load_charges").performScrollTo().performClick()

        // Step 3: Charges review displays verified total and balance -> enter Customer Mode
        composeRule.onNodeWithText("AUD 651.20").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("wizard_enter_customer_mode").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(locked)

        // Step 4: Customer Rating starts unselected, allows 1-star negative rating
        composeRule.onNodeWithText("How was your experience with HF Removals Adelaide today?").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("wizard_next_declaration").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("rating_star_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("wizard_next_declaration").performScrollTo().assertIsEnabled().performClick()

        // Step 5: Verbatim HF-COMPLETION-V1 declaration displayed; checkboxes start unchecked
        composeRule.onNodeWithTag("declaration_text_body").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("wizard_next_customer_sig").performScrollTo().assertIsNotEnabled()

        // Tapping Staff Exit opens Staff Authentication dialog and rejects wrong password
        composeRule.onNodeWithTag("customer_mode_lock_pill").performClick()
        composeRule.onNodeWithTag("staff_unlock_password").performTextInput("wrong")
        composeRule.onNodeWithTag("staff_unlock_confirm").performClick()
        composeRule.waitForIdle()
        assertTrue(locked)
        assertFalse(unlocked)
    }

    private class FakeCompletionGateway(private val job: Job) : JobsGateway {
        override suspend fun snapshot(): JobsResult<JobsSnapshot> = JobsResult.Success(
            JobsSnapshot(listOf(job), emptySet(), emptySet(), emptySet(), emptySet(), emptySet(), emptySet(), emptyList(), false, null, null)
        )
        override suspend fun detail(id: String): JobsResult<Job> = JobsResult.Success(job)
        override suspend fun sync(): JobsResult<String> = JobsResult.Success("{}")
        override suspend fun act(id: String, action: String): JobsResult<String> = JobsResult.Success("{}")
        override suspend fun correct(id: String, field: String, atIso: String, reason: String): JobsResult<String> = JobsResult.Success("{}")
        override suspend fun signoff(id: String, customerName: String, pngBase64: String): JobsResult<String> = JobsResult.Success("{}")
        override suspend fun skipSignoff(id: String, reason: String): JobsResult<String> = JobsResult.Success("{}")
        override suspend fun invoiceDraft(id: String): JobsResult<JSONObject> = JobsResult.Success(JSONObject())
        override suspend fun notificationPreferences(): JobsResult<Map<NotificationCategory, Boolean>> = JobsResult.Success(emptyMap())
        override suspend fun savePreferences(prefs: Map<NotificationCategory, Boolean>): JobsResult<String> = JobsResult.Success("{}")
        override suspend fun saveInvoiceDraft(input: JSONObject, newCustomer: JSONObject?): JobsResult<String> = JobsResult.Success("{}")
    }
}
