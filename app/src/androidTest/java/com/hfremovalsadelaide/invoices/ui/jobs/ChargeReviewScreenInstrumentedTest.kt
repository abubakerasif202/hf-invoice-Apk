package com.hfremovalsadelaide.invoices.ui.jobs

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hfremovalsadelaide.invoices.charges.ChargeReviewJson
import com.hfremovalsadelaide.invoices.charges.ChargeReviewSession
import com.hfremovalsadelaide.invoices.charges.GstRegistration
import com.hfremovalsadelaide.invoices.charges.TaxTreatment
import com.hfremovalsadelaide.invoices.ui.theme.HFRemovalsTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * The charge review screen on a real handset, independent of the jobs list and of today's date: the acceptance
 * scenarios at the device's own density and at a large font size. Screenshots go to the QA app's files folder.
 */
@RunWith(AndroidJUnit4::class)
class ChargeReviewScreenInstrumentedTest {

    @get:Rule
    val rule = createComposeRule()

    private var saves = 0

    /** A completed 10:00–19:00 Adelaide job with four movers, as the server drafts it. Synthetic data. */
    private fun session(gst: GstRegistration): ChargeReviewSession {
        val draft = JSONObject(
            """{"jobId":"device-job-1","warnings":[],"newCustomer":{"name":"Synthetic Customer","phone":"0400 000 000"},
            "input":{"customerId":"","job":"device-job-1","serviceFrom":"2026-11-24","serviceTo":"2026-11-24","internal":"",
            "days":[{"date":"2026-11-24","start":"10:00","finish":"19:00","breakMinutes":0,"increment":1,"hours":"","rate":"238","movers":4,
            "truck":"","callHours":"0","callFee":"0","tax":"exclusive","note":""}],"items":[]}}"""
        )
        val review = ChargeReviewJson.fromDraft(draft, "TEST-0001", emptyMap())
        return ChargeReviewSession(review, gst, TaxTreatment.EXCLUSIVE, attemptToken = "device-attempt")
    }

    private fun show(gst: GstRegistration, fontScale: Float? = null) {
        var state by mutableStateOf(session(gst))
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale ?: density.fontScale)) {
                HFRemovalsTheme {
                    ChargeReviewScreen(
                        session = state,
                        busy = false,
                        rateCards = emptyList(),
                        onEdit = { edit -> state = state.copy(review = edit(state.review), unsavedChanges = true) },
                        onSave = { saves++ },
                        onPreviewPdf = {},
                        onClose = {}
                    )
                }
            }
        }
    }

    private fun item(tag: String) =
        rule.onNodeWithTag("charge_review_list").performScrollToNode(hasTestTag(tag)).let { rule.onNodeWithTag(tag) }

    private fun shot(name: String) {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "charge-review-shots")
        dir.mkdirs()
        File(dir, "$name.png").outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun splitAtHalfPastFour() {
        item("charge_split_0").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTagExists("split_at") }
        rule.onNodeWithTag("split_at").performTextInput("16:30")
        rule.onNodeWithTag("split_movers").performTextInput("2")
        rule.onNodeWithTag("split_rate").performTextInput("148")
        rule.onNodeWithTag("split_confirm").performClick()
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTagExists(tag: String) =
        onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun crewChangeAtHalfPastFourShowsTwoSegmentsAndTheirTotal() {
        show(GstRegistration.UNREGISTERED)
        shot("1-opened")
        splitAtHalfPastFour()
        item("charge_segment_hours_0").assertTextContains("6.5 hours", substring = true)
        item("charge_segment_hours_1").assertTextContains("2.5 hours", substring = true)
        rule.onNodeWithTag("charge_total").assertTextEquals("$1917.00")
        shot("2-crew-split")
        rule.onNodeWithTag("charge_save").assertIsDisplayed().performClick()
        assertEquals(1, saves)
    }

    @Test
    fun wrappingIsItsOwnLineWithGstAtLargeFont() {
        show(GstRegistration.REGISTERED, fontScale = 1.3f)
        splitAtHalfPastFour()
        item("charge_add_wrapping").performClick()
        item("charge_extra_rate_0").performTextReplacement("200")
        // 1547.00 + 370.00 + 200.00 = 2117.00 ex GST, plus 211.70 GST.
        rule.onNodeWithTag("charge_total").assertTextEquals("$2328.70")
        item("charge_breakdown")
        shot("3-wrapping-large-font")
        rule.onNodeWithTag("charge_save").assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        rule.onNodeWithTag("charge_total").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals("the total must stay on one line at a large font size", 1, layouts.single().lineCount)
    }
}
