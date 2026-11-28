package com.hfremovalsadelaide.invoices.data

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.hfremovalsadelaide.invoices.auth.SessionUser
import com.hfremovalsadelaide.invoices.auth.UserRole
import com.hfremovalsadelaide.invoices.jobs.BookingStatus
import com.hfremovalsadelaide.invoices.jobs.Job
import com.hfremovalsadelaide.invoices.jobs.JobAssignment
import com.hfremovalsadelaide.invoices.jobs.JobState
import com.hfremovalsadelaide.invoices.jobs.JobsApi
import com.hfremovalsadelaide.invoices.jobs.SignoffStatus
import com.hfremovalsadelaide.invoices.ui.PlatformUiState
import com.hfremovalsadelaide.invoices.ui.jobs.JobDetailScreen
import com.hfremovalsadelaide.invoices.ui.theme.HFRemovalsTheme
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OperationsT5T8Test {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun parseJobReadsAssignmentConfirmationStatusAndNote() {
        val json = JSONObject()
            .put("id", "job-t5-1")
            .put("title", "Subcontractor Move")
            .put("dateOnly", false)
            .put("bookingStatus", "confirmed")
            .put("cancelled", false)
            .put("state", "scheduled")
            .put("signoffStatus", "none")
            .put("assignees", JSONArray().put("Sam Subbie"))
            .put(
                "assignmentDetails",
                JSONArray().put(
                    JSONObject()
                        .put("staffId", "staff-sub-1")
                        .put("assignee", "Sam Subbie")
                        .put("role", "subcontractor")
                        .put("confirmationStatus", "worker_accepted")
                        .put("workerResponseNote", "Ready at 08:00")
                )
            )
        val job = JobsApi.parseJob(json)
        val assignment = job.assignmentDetails?.single()
        assertEquals("worker_accepted", assignment?.confirmationStatus)
        assertEquals("Ready at 08:00", assignment?.workerResponseNote)
    }

    @Test
    fun parsePushStatusKeepsInAppModeWhenUnverified() {
        val status = OperationsRepository.parsePushStatus(
            JSONObject()
                .put("fcmConfigured", false)
                .put("registeredDeviceCount", 1)
                .put("verifiedDeviceCount", 0)
                .put("operational", false)
                .put("mode", "in_app_polling_only")
                .put("note", "FCM credentials are not configured; reminders run via in-app feed and local background polling only.")
        )
        assertFalse(status!!.operational)
        assertEquals("in_app_polling_only", status.mode)
    }

    @Test
    fun jobDetailShowsJobSheetButtonAndDispatcherConfirmControlsForPendingAssignment() {
        val job = Job(
            id = "job-t5-2",
            title = "Glenelg Move",
            scheduledStart = null,
            scheduledEnd = null,
            dateOnly = true,
            serviceDate = "2026-12-01",
            bookingStatus = BookingStatus.CONFIRMED,
            cancelled = false,
            state = JobState.SCHEDULED,
            signoff = SignoffStatus.NONE,
            reference = "REF-1",
            customerName = "Alice",
            customerPhone = "0400000001",
            pickup = "Glenelg",
            destination = "Adelaide",
            truck = "Truck 1",
            crewSize = 2,
            notes = null,
            assignees = listOf("Sam Subbie"),
            actualStart = null,
            actualFinish = null,
            elapsedMinutes = 0,
            breakMinutes = 0,
            workingMinutes = 0,
            assignmentDetails = listOf(
                JobAssignment(
                    staffId = "sub-1",
                    assignee = "Sam Subbie",
                    role = "subcontractor",
                    confirmationStatus = "worker_accepted",
                    workerResponseNote = "Available"
                )
            )
        )
        composeRule.setContent {
            HFRemovalsTheme {
                JobDetailScreen(
                    job = job,
                    busy = false,
                    draft = null,
                    onBack = {},
                    onAct = {},
                    onCorrect = { _, _, _ -> },
                    onOpenSignoff = {},
                    onDownloadCompletionPdf = {},
                    onCreateInvoice = {},
                    onConfirmDraft = {},
                    onDismissDraft = {},
                    permissions = setOf("jobs.read", "jobs.assign"),
                    canDispatch = true,
                    currentStaffId = "dispatcher-1"
                )
            }
        }
        composeRule.onNodeWithTag("job_sheet_pdf_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("assignment_confirm_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sam Subbie (subcontractor) · worker accepted").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun workerSeesAcceptDeclineButtonsForPendingAssignment() {
        val job = Job(
            id = "job-t5-3",
            title = "Subbie Shift",
            scheduledStart = null,
            scheduledEnd = null,
            dateOnly = true,
            serviceDate = "2026-12-01",
            bookingStatus = BookingStatus.CONFIRMED,
            cancelled = false,
            state = JobState.SCHEDULED,
            signoff = SignoffStatus.NONE,
            reference = null,
            customerName = "Bob",
            customerPhone = null,
            pickup = "A",
            destination = "B",
            truck = "Truck 2",
            crewSize = 2,
            notes = null,
            assignees = listOf("Sam Subbie"),
            actualStart = null,
            actualFinish = null,
            elapsedMinutes = 0,
            breakMinutes = 0,
            workingMinutes = 0,
            assignmentDetails = listOf(
                JobAssignment(
                    staffId = "sub-1",
                    assignee = "Sam Subbie",
                    role = "subcontractor",
                    confirmationStatus = "pending_acceptance"
                )
            )
        )
        composeRule.setContent {
            HFRemovalsTheme {
                JobDetailScreen(
                    job = job,
                    busy = false,
                    draft = null,
                    onBack = {},
                    onAct = {},
                    onCorrect = { _, _, _ -> },
                    onOpenSignoff = {},
                    onDownloadCompletionPdf = {},
                    onCreateInvoice = {},
                    onConfirmDraft = {},
                    onDismissDraft = {},
                    permissions = setOf("jobs.read"),
                    canDispatch = false,
                    currentStaffId = "sub-1"
                )
            }
        }
        composeRule.onNodeWithTag("assignment_accept_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("assignment_decline_btn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun platformStateSubcontractorRoleCheck() {
        val sub = SessionUser("sub-1", "Sam", "sam@sub.test", UserRole.SUBCONTRACTOR, false, setOf("jobs.read"))
        val state = PlatformUiState(user = sub)
        assertEquals(UserRole.SUBCONTRACTOR, state.user?.role)
    }
}
