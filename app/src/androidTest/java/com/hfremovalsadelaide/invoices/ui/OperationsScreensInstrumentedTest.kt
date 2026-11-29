package com.hfremovalsadelaide.invoices.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hfremovalsadelaide.invoices.auth.AuthRepository
import com.hfremovalsadelaide.invoices.auth.SessionUser
import com.hfremovalsadelaide.invoices.auth.UserRole
import com.hfremovalsadelaide.invoices.data.AssistantBriefingRecord
import com.hfremovalsadelaide.invoices.data.AssistantItemRecord
import com.hfremovalsadelaide.invoices.data.BankReconciliationEntryRecord
import com.hfremovalsadelaide.invoices.data.CalendarApplyAction
import com.hfremovalsadelaide.invoices.data.CalendarDiscrepancyRecord
import com.hfremovalsadelaide.invoices.data.CalendarReconSnapshot
import com.hfremovalsadelaide.invoices.data.ComplianceRecord
import com.hfremovalsadelaide.invoices.data.DocumentCenterEntryRecord
import com.hfremovalsadelaide.invoices.data.EnquiriesSnapshot
import com.hfremovalsadelaide.invoices.data.EnquiryContact
import com.hfremovalsadelaide.invoices.data.EnquiryConversationRecord
import com.hfremovalsadelaide.invoices.data.EnquiryCustomerCandidate
import com.hfremovalsadelaide.invoices.data.EnquiryCustomerChoice
import com.hfremovalsadelaide.invoices.data.EnquiryCustomerReview
import com.hfremovalsadelaide.invoices.data.GmailEnquiryRecord
import com.hfremovalsadelaide.invoices.data.OpenInvoiceShort
import com.hfremovalsadelaide.invoices.data.PushDeliveryStatusRecord
import com.hfremovalsadelaide.invoices.data.ReconciliationOverviewRecord
import com.hfremovalsadelaide.invoices.data.ReconciliationSummaryRecord
import com.hfremovalsadelaide.invoices.data.SubcontractorJobSummary
import com.hfremovalsadelaide.invoices.data.SubcontractorOfferSummary
import com.hfremovalsadelaide.invoices.data.SubcontractorProfileRecord
import com.hfremovalsadelaide.invoices.data.SubcontractorTimesheetSummary
import com.hfremovalsadelaide.invoices.data.SubcontractorWorkspaceRecord
import com.hfremovalsadelaide.invoices.jobs.FakeJobsGateway
import com.hfremovalsadelaide.invoices.jobs.JobAssignment
import com.hfremovalsadelaide.invoices.network.ApiResult
import com.hfremovalsadelaide.invoices.offline.EncryptedStore
import com.hfremovalsadelaide.invoices.offline.OfflineSyncQueue
import com.hfremovalsadelaide.invoices.settings.ThemeMode
import com.hfremovalsadelaide.invoices.ui.invoices.IDENTICAL_PAYMENT_CONFIRM_LABEL
import com.hfremovalsadelaide.invoices.ui.invoices.IdenticalPaymentReviewDialog
import com.hfremovalsadelaide.invoices.ui.more.AssistantBriefingScreen
import com.hfremovalsadelaide.invoices.ui.more.CalendarReconciliationScreen
import com.hfremovalsadelaide.invoices.ui.more.DocumentCenterScreen
import com.hfremovalsadelaide.invoices.ui.more.EnquiryInboxScreen
import com.hfremovalsadelaide.invoices.ui.more.EnquiryCustomerReviewDialog
import com.hfremovalsadelaide.invoices.ui.more.EnquiryDetailDialog
import com.hfremovalsadelaide.invoices.ui.more.InvoiceMatchDialog
import com.hfremovalsadelaide.invoices.ui.more.ReconciliationScreen
import com.hfremovalsadelaide.invoices.ui.more.SubcontractorPortalScreen
import com.hfremovalsadelaide.invoices.ui.theme.HFRemovalsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * T5-T8 operations screens rendered with synthetic, clearly fake records. Each test captures the screen in
 * light, dark and narrow (320dp) variants into the QA app's external files dir (screens/) for visual review.
 * The PlatformViewModel is only constructed so the screens can be composed; no test taps a control that would
 * call the backend, and the offline queue sender never touches the network.
 */
@RunWith(AndroidJUnit4::class)
class OperationsScreensInstrumentedTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun user(vararg permissions: String, role: UserRole = UserRole.OWNER, id: String = "u-test") = SessionUser(
        id = id,
        name = "TEST User",
        email = "test-user@example.invalid",
        role = role,
        isLegacyAdmin = false,
        permissions = permissions.toSet()
    )

    private fun offlineViewModel(): PlatformViewModel {
        val store = EncryptedStore(context)
        val queue = OfflineSyncQueue(store) { ApiResult.NetworkError("test: offline") }
        return PlatformViewModel(AuthRepository(store, queue), queue)
    }

    private enum class Variant { LIGHT, DARK, NARROW }

    private fun captureVariants(name: String, content: @Composable () -> Unit) {
        var variant by mutableStateOf(Variant.LIGHT)
        rule.setContent {
            HFRemovalsTheme(themeMode = if (variant == Variant.DARK) ThemeMode.DARK else ThemeMode.LIGHT) {
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                    // Surface propagates its min constraints, so an extra full-size Box is needed for the 320dp clamp to apply.
                    Box(Modifier.fillMaxSize()) {
                        if (variant == Variant.NARROW) Box(Modifier.width(320.dp)) { content() } else content()
                    }
                }
            }
        }
        val dir = File(context.getExternalFilesDir(null), "screens").apply { mkdirs() }
        Variant.entries.forEach { v ->
            variant = v
            rule.waitForIdle()
            val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
            File(dir, "${name}_${v.name.lowercase()}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        variant = Variant.LIGHT
        rule.waitForIdle()
    }

    @Test
    fun subcontractorPortalShowsAcceptAndDeclineForPendingAssignment() {
        val me = user("jobs.read", role = UserRole.SUBCONTRACTOR, id = "staff-sub")
        val job = FakeJobsGateway.fixture().copy(
            title = "TEST Private Booking Title",
            truck = "TEST 6t",
            serviceDate = "2026-12-02",
            assignmentDetails = listOf(JobAssignment("staff-sub", "TEST Sub", "driver", confirmationStatus = "pending_acceptance"))
        )
        val state = PlatformUiState(
            checkingSession = false,
            user = me,
            subcontractors = listOf(
                SubcontractorProfileRecord(
                    staffId = "staff-sub", companyName = "TEST Haulage Pty Ltd (fake)", contactName = "TEST Sub",
                    contactPhone = "0400 000 000", licenceNumber = "TEST-LIC", insuranceProvider = "TEST Insurer",
                    insurancePolicy = "POL-TEST", insuranceExpiry = "2026-12-15", paymentTermsDays = 14, insuranceExpiringSoon = true
                )
            )
        )
        val responses = mutableListOf<Pair<String, String>>()
        val vm = offlineViewModel()
        captureVariants("t5_subcontractor_assignment") {
            SubcontractorPortalScreen(state, vm, listOf(job), onOpenJob = {}, onRespondAssignment = { id, d -> responses += id to d }, onDownloadStatementPdf = {})
        }
        rule.onNodeWithText("Status: pending acceptance").assertIsDisplayed()
        rule.onNodeWithText("TEST Private Booking Title").assertDoesNotExist()
        rule.onNodeWithText("TEST 6t", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Accept").performClick()
        rule.onNodeWithText("Decline").performClick()
        assertEquals(listOf("fixture-1" to "accept", "fixture-1" to "decline"), responses)
    }

    @Test
    fun enquiryInboxListsPendingEnquiryWithReviewActions() {
        val state = PlatformUiState(
            checkingSession = false,
            user = user("crm.manage"),
            enquiries = EnquiriesSnapshot(
                enquiries = listOf(
                    GmailEnquiryRecord(
                        id = "enq-1", senderName = "TEST Sender", senderEmail = "sender@example.invalid",
                        subject = "TEST enquiry: 3 bedroom move", receivedAt = "2026-11-28T01:00:00Z",
                        rawExcerpt = "Hi, this is a synthetic enquiry for QA. Moving from Testville to Fakeham on 12 Dec.",
                        status = "pending_review", parsedName = "TEST Sender", parsedPhone = "", parsedDate = "2026-12-12",
                        parsedPickup = "1 Test St, Testville", parsedDelivery = "2 Fake Rd, Fakeham", parsedMovers = 2, quoteId = null
                    ),
                    GmailEnquiryRecord(
                        id = "enq-2", senderName = "", senderEmail = "archived@example.invalid", subject = "",
                        receivedAt = "2026-11-20T01:00:00Z", rawExcerpt = "", status = "archived", parsedName = "",
                        parsedPhone = "", parsedDate = null, parsedPickup = "", parsedDelivery = "", parsedMovers = 0, quoteId = null
                    )
                ),
                gmailConfigured = false,
                readOnly = true
            )
        )
        val vm = offlineViewModel()
        captureVariants("t6_enquiry_inbox") { EnquiryInboxScreen(state, vm) }
        rule.onNodeWithTag("enquiry_inbox_screen").assertIsDisplayed()
        rule.onNodeWithTag("enquiry_card_enq-1").assertIsDisplayed()
        rule.onNodeWithText("(No subject)").assertIsDisplayed()
    }

    @Test
    fun enquiryDetailOffersCustomerReviewForAPendingEnquiry() {
        // The review action lives in the detail dialog (moved off the inbox card in 9026de0).
        val enquiry = GmailEnquiryRecord(
            id = "enq-1", senderName = "TEST Sender", senderEmail = "sender@example.invalid",
            subject = "TEST enquiry: 3 bedroom move", receivedAt = "2026-11-28T01:00:00Z",
            rawExcerpt = "Hi, this is a synthetic enquiry for QA.", status = "pending_review", parsedName = "TEST Sender",
            parsedPhone = "", parsedDate = "2026-12-12", parsedPickup = "1 Test St, Testville",
            parsedDelivery = "2 Fake Rd, Fakeham", parsedMovers = 2, quoteId = null
        )
        val reviewed = mutableListOf<String>()
        rule.setContent {
            HFRemovalsTheme {
                EnquiryDetailDialog(
                    conversation = EnquiryConversationRecord(enquiry, thread = listOf(enquiry), related = emptyList(), suggestedReply = null),
                    canWrite = true,
                    busy = false,
                    onDismiss = {},
                    onOpen = {},
                    onReviewCustomer = { reviewed += it },
                    onSetStatus = { _, _ -> },
                    onSetCategory = { _, _, _ -> },
                    onSetFollowUp = { _, _, _ -> },
                    onOpenAttachment = { _, _ -> }
                )
            }
        }
        rule.onNodeWithText("Review customer & quote").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(listOf("enq-1"), reviewed)
    }

    @Test
    fun enquiryReviewRequiresAnExplicitCustomerChoice() {
        val choices = mutableListOf<EnquiryCustomerChoice>()
        val review = EnquiryCustomerReview(
            enquiryId = "synthetic-enquiry",
            suggestedContact = EnquiryContact("Email Sender", "sender@example.invalid", ""),
            candidates = listOf(
                EnquiryCustomerCandidate("a", EnquiryContact("Customer A", "a@example.invalid", "")),
                EnquiryCustomerCandidate("b", EnquiryContact("Customer B", "b@example.invalid", ""))
            )
        )
        rule.setContent {
            HFRemovalsTheme {
                EnquiryCustomerReviewDialog(review, busy = false, onDismiss = {}, onConfirm = { choices += it })
            }
        }
        rule.onNodeWithText("Create Quote Draft").assertIsNotEnabled()
        rule.onNodeWithText("Customer B").performClick()
        rule.onNodeWithText("Create Quote Draft").performClick()
        rule.onNodeWithText("Create a new customer").performClick()
        rule.onNodeWithText("Create Quote Draft").performClick()
        assertEquals(listOf(EnquiryCustomerChoice.Existing("b"), EnquiryCustomerChoice.New), choices)
    }

    @Test
    fun partialPaymentRequiresSelectionAndConfirmation() {
        val choices = mutableListOf<String>()
        val entry = BankReconciliationEntryRecord(
            "synthetic-bank", "inbound", "2026-11-27", "25.00", "TRANSFER", "Synthetic payer", "", "unmatched", null, null
        )
        val invoices = listOf(
            OpenInvoiceShort("first", "INV-TEST-1", "Customer A", "issued", "", "100.00", "100.00"),
            OpenInvoiceShort("second", "INV-TEST-2", "Customer B", "issued", "", "100.00", "100.00")
        )
        rule.setContent {
            HFRemovalsTheme {
                InvoiceMatchDialog(entry, invoices, null, onDismiss = {}, onConfirm = { choices += it.id })
            }
        }
        rule.onNodeWithText("Confirm Match").assertIsNotEnabled()
        rule.onNodeWithText("Receipt: $25.00 · Ref: TRANSFER").assertIsDisplayed()
        rule.onNodeWithText("INV-TEST-2 · Customer B").performClick()
        assertEquals(emptyList<String>(), choices)
        rule.onNodeWithText("Confirm Match").performClick()
        assertEquals(listOf("second"), choices)
    }

    @Test
    fun identicalPaymentReviewRequiresAReasonBeforeConfirming() {
        val confirmed = mutableListOf<String>()
        var cancelled = 0
        val message = "A payment with this date, amount and reference is already recorded. (synthetic)"
        // A dialog adds a second compose root, so this renders directly instead of through captureVariants.
        rule.setContent {
            HFRemovalsTheme {
                IdenticalPaymentReviewDialog(
                    title = "Match receipt to INV-TEST-1",
                    message = message,
                    busy = false,
                    error = null,
                    onConfirm = { confirmed += it },
                    onCancel = { cancelled++ }
                )
            }
        }
        rule.onNodeWithText(message).assertIsDisplayed()
        rule.onNodeWithText(IDENTICAL_PAYMENT_CONFIRM_LABEL).assertIsNotEnabled()
        rule.onNodeWithTag("identical_payment_reason").performTextInput("short")
        rule.onNodeWithText(IDENTICAL_PAYMENT_CONFIRM_LABEL).assertIsNotEnabled()
        rule.onNodeWithTag("identical_payment_reason").performTextInput(" but now a real reason")
        rule.onNodeWithText(IDENTICAL_PAYMENT_CONFIRM_LABEL).assertIsEnabled().performClick()
        rule.onNodeWithText("Cancel").performClick()
        assertEquals(listOf("short but now a real reason"), confirmed)
        assertEquals(1, cancelled)
    }

    @Test
    fun enquiryInboxEmptyState() {
        val vm = offlineViewModel()
        captureVariants("t6_enquiry_inbox_empty") {
            EnquiryInboxScreen(PlatformUiState(checkingSession = false, user = user("crm.manage")), vm)
        }
        rule.onNodeWithText("No email enquiries").assertIsDisplayed()
    }

    @Test
    fun assistantBriefingShowsDigestAndItems() {
        val push = PushDeliveryStatusRecord(false, 0, 0, false, "polling", "TEST: FCM not configured; in-app polling only.")
        val state = PlatformUiState(
            checkingSession = false,
            user = user("jobs.assign"),
            assistant = AssistantBriefingRecord(
                generatedAt = "2026-11-29T00:00:00Z", adelaideDate = "2026-11-29", pushStatus = push,
                highPriorityCount = 1, totalItems = 2, unassignedUpcomingJobs = 1, pendingAssignmentApprovals = 1,
                pendingEnquiries = 1, pendingPortalSubmissions = 0, dueFollowUps = 0, overdueInvoices = 0,
                pendingTimesheets = 0, expiringSubcontractors = 1,
                items = listOf(
                    AssistantItemRecord("a-1", "dispatch", "high", "TEST job has no crew", "Synthetic job fixture-1 starts tomorrow with no crew.", "job", "fixture-1", true),
                    AssistantItemRecord("a-2", "compliance", "medium", "TEST insurance expiring", "Synthetic subcontractor insurance expires in 16 days.", "subcontractor", "staff-sub", false)
                )
            )
        )
        val opened = mutableListOf<String>()
        val vm = offlineViewModel()
        captureVariants("t7_assistant_briefing") { AssistantBriefingScreen(state, vm, onOpenJob = { opened += it }) }
        rule.onNodeWithText("In-App & Local Polling Only").assertIsDisplayed()
        rule.onNodeWithText("Open Job").performClick()
        assertEquals(listOf("fixture-1"), opened)
    }

    @Test
    fun assistantBriefingNotLoadedState() {
        val vm = offlineViewModel()
        captureVariants("t7_assistant_empty") {
            AssistantBriefingScreen(PlatformUiState(checkingSession = false, user = user("jobs.assign")), vm, onOpenJob = {})
        }
        rule.onNodeWithText("Briefing not loaded").assertIsDisplayed()
    }

    private fun reconciliation(entries: List<BankReconciliationEntryRecord>, invoices: List<OpenInvoiceShort>) =
        ReconciliationOverviewRecord(
            summary = ReconciliationSummaryRecord("4500.00", "3000.00", "1500.00", "800.00", "400.00", 1, 0, "3000.00", "400.00"),
            entries = entries,
            openInvoices = invoices,
            unpaidStatements = emptyList(),
            manualTransferRequired = true,
            policyNote = "TEST: bank entries are recorded manually; nothing moves money."
        )

    @Test
    fun reconciliationShowsLedgerAndEntries() {
        val state = PlatformUiState(
            checkingSession = false,
            user = user("invoices.manage", "wages.manage"),
            reconciliation = reconciliation(
                entries = listOf(
                    BankReconciliationEntryRecord("b-1", "inbound", "2026-11-27", "300.00", "TEST-REF", "TEST Customer", "", "unmatched", null, null),
                    BankReconciliationEntryRecord("b-2", "outbound", "2026-11-26", "400.00", "TEST-PAY", "TEST Sub", "", "matched", null, "st-1")
                ),
                invoices = listOf(OpenInvoiceShort("inv-1", "INV-TEST-1", "TEST Customer", "sent", "2026-12-01", "1200.00", "1200.00"))
            )
        )
        val vm = offlineViewModel()
        captureVariants("t8_reconciliation") { ReconciliationScreen(state, vm) }
        rule.onNodeWithTag("reconciliation_screen").assertIsDisplayed()
        rule.onNodeWithText("Cash vs Invoiced Ledger (AUD)").assertIsDisplayed()
    }

    /**
     * RED (reported defect): the inbound match suggestion ignores the bank reference and proposes the FIRST open
     * invoice whose balance covers the amount. A $300 receipt referenced "INV-TEST-2" (an invoice with exactly
     * $300 owing) is offered as "Match INV-TEST-1" (a $1200 invoice), steering staff to a wrong match.
     */
    @Test
    fun reconciliationSuggestsTheInvoiceNamedByTheBankReference() {
        val state = PlatformUiState(
            checkingSession = false,
            user = user("invoices.manage"),
            reconciliation = reconciliation(
                entries = listOf(
                    BankReconciliationEntryRecord("b-1", "inbound", "2026-11-27", "300.00", "INV-TEST-2", "TEST Customer B", "", "unmatched", null, null)
                ),
                invoices = listOf(
                    OpenInvoiceShort("inv-1", "INV-TEST-1", "TEST Customer A", "sent", "2026-12-01", "1200.00", "1200.00"),
                    OpenInvoiceShort("inv-2", "INV-TEST-2", "TEST Customer B", "sent", "2026-12-01", "300.00", "300.00")
                )
            )
        )
        val vm = offlineViewModel()
        rule.setContent { HFRemovalsTheme { ReconciliationScreen(state, vm) } }
        rule.onNodeWithText("Match INV-TEST-2").assertIsDisplayed()
    }

    /**
     * RED (reported defect): on a 320dp-wide screen the shared MetricRow lets a long label squeeze the amount, so the
     * "Subcontractor Approved Payables" value wraps mid-number as "$800" / ".00".
     */
    @Test
    fun reconciliationLedgerAmountsStayOnOneLineOnANarrowScreen() {
        val state = PlatformUiState(
            checkingSession = false,
            user = user("invoices.manage"),
            reconciliation = reconciliation(entries = emptyList(), invoices = emptyList())
        )
        val vm = offlineViewModel()
        rule.setContent {
            HFRemovalsTheme {
                Box(Modifier.fillMaxSize()) { Box(Modifier.width(320.dp)) { ReconciliationScreen(state, vm) } }
            }
        }
        val layouts = mutableListOf<TextLayoutResult>()
        rule.onNodeWithText("$800.00")
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals("The payables amount should not wrap", 1, layouts.single().lineCount)
    }

    @Test
    fun documentCentreFiltersByCategory() {
        val state = PlatformUiState(
            checkingSession = false,
            user = user("invoices.manage"),
            documents = listOf(
                DocumentCenterEntryRecord("d-1", "invoice", "INV-TEST-1", "TEST Customer · $1200.00", "/api/test/inv-1.pdf", "application/pdf", null),
                DocumentCenterEntryRecord("d-2", "quote", "Q-TEST-1", "TEST Customer · draft", "/api/test/q-1.pdf", "application/pdf", null),
                DocumentCenterEntryRecord("d-3", "statement", "Timesheets export", "TEST period", "/api/test/ts.csv", "text/csv", null)
            )
        )
        val downloads = mutableListOf<Pair<String, String>>()
        captureVariants("t8_document_centre") { DocumentCenterScreen(state, onDownloadDocument = { u, m -> downloads += u to m }) }
        rule.onNodeWithText("CSV").performClick()
        assertEquals(listOf("/api/test/ts.csv" to "text/csv"), downloads)
        rule.onNodeWithText("Quotes").performClick()
        rule.onNodeWithText("Q-TEST-1").assertIsDisplayed()
        rule.onNodeWithText("INV-TEST-1").assertDoesNotExist()
        rule.onNodeWithText("Completion").performClick()
        rule.onNodeWithText("No documents in this category").assertIsDisplayed()
    }

    @Test
    fun calendarReconciliationShowsFuzzyReviewSuggestionAndActions() {
        var state by mutableStateOf(PlatformUiState(
            checkingSession = false,
            user = user("calendar.sync", "jobs.assign"),
            calendarRecon = CalendarReconSnapshot(
                discrepancies = listOf(
                    CalendarDiscrepancyRecord(
                        discrepancyKey = "quote_unlinked:quote-1",
                        kind = "app_missing_from_calendar",
                        matchConfidence = "review_suggestion",
                        summary = "Calendar event TEST Move awaits dispatcher confirmation",
                        jobId = "job-1",
                        quoteId = "quote-1",
                        googleEventId = "ev-qa-1",
                        evidenceJson = "{\"preferredDate\":\"2026-12-03\"}",
                        reviewStatus = "pending",
                        resolutionNote = "",
                        reviewVersion = "1".repeat(64),
                        applyAction = CalendarApplyAction.LINK_QUOTE
                    )
                ),
                liveChecked = true,
                liveError = null
            )
        ))
        val vm = offlineViewModel()
        captureVariants("v26_calendar_recon") { CalendarReconciliationScreen(state, vm, onOpenJob = {}) }
        rule.onNodeWithText("Fuzzy Review Suggestion (Unconfirmed)").assertIsDisplayed()
        rule.onNodeWithText("2026-12-03", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Approve finding").assertIsEnabled()
        rule.onNodeWithText("Approve and link quote").assertIsEnabled()
        rule.onNodeWithText("Dismiss").assertIsEnabled()
        rule.runOnIdle { state = state.copy(user = user("calendar.sync", role = UserRole.DISPATCHER)) }
        rule.onNodeWithText("Approve finding").assertIsEnabled()
        rule.onNodeWithText("Approve and link quote").assertDoesNotExist()
    }

    @Test
    fun subcontractorWorkspaceMasksRevokedTimesheetsAndShowsOffers() {
        val me = user("jobs.read", role = UserRole.SUBCONTRACTOR)
        val profile = SubcontractorProfileRecord(
            staffId = me.id, companyName = "TEST Carrier Pty Ltd", contactName = "TEST Partner",
            contactPhone = "0400 000 000", licenceNumber = "LIC-TEST", insuranceProvider = "TEST Cover",
            insurancePolicy = "POL-1", insuranceExpiry = "2027-06-01", paymentTermsDays = 14
        )
        val state = PlatformUiState(
            checkingSession = false,
            user = me,
            subcontractorWorkspace = SubcontractorWorkspaceRecord(
                profile = profile,
                approvedHours = 12.0,
                offers = listOf(SubcontractorOfferSummary("job-offer-1", "TEST Pending Offer", "2026-12-10", "pending_acceptance", "TEST Offer Truck")),
                upcomingJobs = listOf(SubcontractorJobSummary("job-up-1", "TEST Upcoming Move", "2026-12-11", "scheduled", "Norwood", "Glenelg", "MR 12T", listOf("TEST Partner"))),
                workHistory = emptyList(),
                timesheets = listOf(SubcontractorTimesheetSummary("ts-1", "2026-11-28", 240, 0, "approved", "Private Client Address", true)),
                statements = emptyList(),
                compliance = listOf(ComplianceRecord("c-1", me.id, "TEST Partner", "public_liability", "PL-123", "2027-06-01", "valid", null)),
                documents = emptyList()
            )
        )
        val vm = offlineViewModel()
        captureVariants("v26_subcontractor_workspace") {
            SubcontractorPortalScreen(state, vm, emptyList(), onOpenJob = {}, onRespondAssignment = { _, _ -> }, onDownloadStatementPdf = {})
        }
        rule.onNodeWithText("Job assignment offer").assertIsDisplayed()
        rule.onNodeWithText("TEST Pending Offer").assertDoesNotExist()
        rule.onNodeWithText("TEST Offer Truck", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Accept Offer").assertIsEnabled()
        rule.onNodeWithText("Private Client Address").assertDoesNotExist()
    }
}
