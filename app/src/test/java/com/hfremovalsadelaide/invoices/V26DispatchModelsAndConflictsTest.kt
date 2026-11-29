package com.hfremovalsadelaide.invoices

import com.hfremovalsadelaide.invoices.data.OperationsRepository
import com.hfremovalsadelaide.invoices.data.CalendarApplyAction
import com.hfremovalsadelaide.invoices.jobs.BookingStatus
import com.hfremovalsadelaide.invoices.jobs.DispatchFilter
import com.hfremovalsadelaide.invoices.jobs.DispatchLogic
import com.hfremovalsadelaide.invoices.jobs.Job
import com.hfremovalsadelaide.invoices.jobs.JobState
import com.hfremovalsadelaide.invoices.jobs.NotificationCategory
import com.hfremovalsadelaide.invoices.jobs.ReminderText
import com.hfremovalsadelaide.invoices.jobs.SignoffStatus
import com.hfremovalsadelaide.invoices.jobs.describeConflict
import com.hfremovalsadelaide.invoices.jobs.parseScheduleConflicts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class V26DispatchModelsAndConflictsTest {

    @Test
    fun parsesDispatchBoardCountsAndComplianceAlerts() {
        val raw = """
            {
              "todayDate": "2026-12-01",
              "counts": {
                "todayJobs": 4, "tomorrowJobs": 3, "weeklyJobs": 15, "monthlyJobs": 42,
                "confirmedBookings": 10, "pendingBookings": 2, "unassignedBookings": 1,
                "jobsInProgress": 2, "completedJobs": 20, "cancelledBookings": 1,
                "rescheduledBookings": 3, "availableTrucks": 3, "availableMovers": 6,
                "availableSubcontractors": 2, "outstandingTasks": 4, "schedulingConflicts": 1,
                "complianceAlerts": 2
              },
              "complianceAlerts": [
                {"subjectKind": "staff", "subjectName": "Taylor", "severity": "expired", "message": "Public liability expired"}
              ]
            }
        """.trimIndent()
        val snap = OperationsRepository.parseDispatchBoardSnapshot(raw)
        assertEquals("2026-12-01", snap.todayDate)
        assertEquals(4, snap.counts.todayJobs)
        assertEquals(1, snap.counts.unassignedBookings)
        assertEquals(3, snap.counts.rescheduledBookings)
        assertEquals(2, snap.counts.complianceAlerts)
        assertEquals(1, snap.complianceAlerts.size)
        assertEquals("Taylor", snap.complianceAlerts[0].subjectName)
    }

    @Test
    fun parsesAllocationRecommendationsWithPricingNoteAndCandidates() {
        val raw = """
            {
              "jobId": "job-1",
              "jobTitle": "Prospect 3BR",
              "suggestedPackage": {
                "code": "hr_16t",
                "label": "HR Truck · 16 tonne",
                "recommendedMovers": 3,
                "reasons": ["Capacity suited to 3 bedroom volume"],
                "pricingNote": "Recommendations never alter approved quotation pricing."
              },
              "vehicles": [
                {"id": "v1", "name": "Hino 16t", "score": 95, "hardBlocked": false, "reasons": ["Exact class match"], "warnings": []},
                {"id": "v2", "name": "Isuzu 12t", "score": 10, "hardBlocked": true, "reasons": [], "warnings": [{"kind": "vehicle", "reason": "Overlapping booking"}]}
              ],
              "crew": [
                {"id": "s1", "name": "Sam", "score": 88, "hardBlocked": false, "reasons": ["Available in Adelaide"], "warnings": []}
              ]
            }
        """.trimIndent()
        val recs = OperationsRepository.parseAllocationRecommendations(raw)
        assertEquals("hr_16t", recs.suggestedPackage.code)
        assertEquals(3, recs.suggestedPackage.recommendedMovers)
        assertTrue(recs.suggestedPackage.pricingNote.contains("never alter"))
        assertEquals(2, recs.vehicles.size)
        assertFalse(recs.vehicles[0].hardBlocked)
        assertTrue(recs.vehicles[1].hardBlocked)
        assertEquals(listOf("Overlapping booking"), recs.vehicles[1].warnings)
    }

    @Test
    fun parsesCalendarReconciliationFuzzySuggestionSeparately() {
        val raw = """
            {
              "liveChecked": true,
              "liveError": null,
              "discrepancies": [
                {
                  "discrepancyKey": "missing_in_app:ev-99",
                  "kind": "missing_in_app",
                  "matchConfidence": "review_suggestion",
                  "summary": "Calendar event not yet matched to an app booking",
                  "jobId": null,
                  "quoteId": "q-1",
                  "googleEventId": "ev-99",
                  "evidence": {"summary": "Move 1"},
                  "reviewStatus": "pending",
                  "resolutionNote": ""
                }
              ]
            }
        """.trimIndent()
        val recon = OperationsRepository.parseCalendarReconSnapshot(raw)
        assertTrue(recon.liveChecked)
        assertEquals(1, recon.discrepancies.size)
        assertEquals("review_suggestion", recon.discrepancies[0].matchConfidence)
        assertEquals("missing_in_app", recon.discrepancies[0].kind)
    }

    @Test
    fun parsesSubcontractorWorkspaceAndRevokedTimesheetMask() {
        val raw = """
            {
              "workspace": {
                "profile": {"staffId": "sub-1", "companyName": "Reliable Logistics", "insuranceExpired": false},
                "approvedHours": 14.5,
                "offers": [{"jobId": "j1", "title": "Pending Offer", "serviceDate": "2026-12-03", "confirmationStatus": "pending_acceptance", "vehicle": {"name": "Truck 1"}}],
                "upcomingJobs": [{"jobId": "j2", "title": "Confirmed Move", "serviceDate": "2026-12-04", "state": "scheduled", "pickup": "Norwood", "destination": "Glenelg", "assignedCrew": ["Alex"]}],
                "workHistory": [],
                "timesheets": [{"id": "ts-1", "workDate": "2026-11-28", "regularMinutes": 240, "overtimeMinutes": 30, "status": "approved", "jobTitle": "", "jobAccessRevoked": true}],
                "statements": [],
                "compliance": [{"id": "c-1", "staffId": "sub-1", "staffName": "Alex", "kind": "public_liability", "referenceNumber": "PL-9", "expiresOn": "2027-06-01", "status": "valid"}],
                "documents": [{"id": "d-1", "owner_kind": "subcontractor", "owner_id": "sub-1", "doc_kind": "insurance", "filename": "coi.pdf", "mime_type": "application/pdf", "size_bytes": 1024}]
              }
            }
        """.trimIndent()
        val ws = OperationsRepository.parseSubcontractorWorkspace(raw)
        assertEquals("Reliable Logistics", ws.profile.companyName)
        assertEquals(14.5, ws.approvedHours, 0.001)
        assertEquals(1, ws.offers.size)
        assertEquals("Truck 1", ws.offers[0].vehicleName)
        assertTrue(ws.timesheets[0].jobAccessRevoked)
        assertEquals("valid", ws.compliance[0].status)
        assertEquals("coi.pdf", ws.documents[0].filename)
    }

    @Test
    fun scheduleConflictsPreserveSeverityAndDescribeV26Kinds() {
        val body = """
            {
              "code": "schedule_conflict",
              "conflicts": [
                {"kind": "subcontractor", "subject": "Sub Partner", "severity": "hard", "otherJobId": "j2", "otherJobTitle": "Morning Move"},
                {"kind": "turnaround", "subject": "MR 12T", "severity": "advisory", "reason": "Only 20 minutes turnaround before next booking"}
              ]
            }
        """.trimIndent()
        val parsed = parseScheduleConflicts(body)
        assertEquals(2, parsed.size)
        assertEquals("hard", parsed[0].severity)
        assertEquals("advisory", parsed[1].severity)
        assertTrue(describeConflict(parsed[0]).contains("Morning Move"))
        assertTrue(describeConflict(parsed[1]).contains("20 minutes turnaround"))
    }

    @Test
    fun dispatchFilterMatchesSuburbAndV26NotificationsHaveSafePublicCopy() {
        val job = Job(
            id = "j-1",
            title = "Home Move",
            scheduledStart = null,
            scheduledEnd = null,
            dateOnly = true,
            serviceDate = "2026-12-01",
            bookingStatus = BookingStatus.CONFIRMED,
            cancelled = false,
            state = JobState.SCHEDULED,
            signoff = SignoffStatus.NONE,
            reference = null,
            customerName = "Redacted Customer",
            customerPhone = "0400000000",
            pickup = "10 The Parade, Norwood SA",
            destination = "5 Jetty Rd, Glenelg SA",
            truck = "Truck 1",
            crewSize = 2,
            notes = null,
            assignees = emptyList(),
            actualStart = null,
            actualFinish = null,
            elapsedMinutes = 0,
            breakMinutes = 0,
            workingMinutes = 0
        )
        assertTrue(DispatchLogic.matches(job, DispatchFilter(suburb = "Norwood")))
        assertFalse(DispatchLogic.matches(job, DispatchFilter(suburb = "Elizabeth")))

        val v26Cats = listOf(
            NotificationCategory.SCHEDULE_CONFLICT,
            NotificationCategory.UNASSIGNED_BOOKING,
            NotificationCategory.VEHICLE_MAINTENANCE,
            NotificationCategory.COMPLIANCE_EXPIRY,
            NotificationCategory.ASSIGNMENT_ACCEPTED,
            NotificationCategory.ASSIGNMENT_REJECTED
        )
        v26Cats.forEach { cat ->
            val pub = ReminderText.publicVersion(cat)
            val body = ReminderText.body(cat, job)
            assertTrue(pub.isNotBlank())
            assertTrue(body.isNotBlank())
            assertFalse("Lockscreen text must stay free of customer phone/address", body.contains("0400000000"))
            assertFalse("Lockscreen text must stay free of customer address", body.contains("Parade"))
        }
    }

    @Test
    fun calendarReviewSendsOnlyVersionedFindingAndExplicitAction() {
        val snapshot = OperationsRepository.parseCalendarReconSnapshot("""
            {"liveChecked":true,"discrepancies":[
              {"discrepancyKey":"quote_unlinked:q1","kind":"app_missing_from_calendar","summary":"Possible match",
               "jobId":"j1","quoteId":"q1","evidence":{"internal":"server generated"},
               "reviewVersion":"${"1".repeat(64)}","applyAction":"link_quote_to_job"},
              {"discrepancyKey":"quote_time_diff:q2:j2","kind":"changed_time","summary":"Quote date differs",
               "jobId":"j2","quoteId":"q2","reviewVersion":"${"2".repeat(64)}","applyAction":null}
            ]}
        """.trimIndent())
        val (link, reviewOnly) = snapshot.discrepancies
        assertEquals(CalendarApplyAction.LINK_QUOTE, link.applyAction)
        assertEquals(null, reviewOnly.applyAction)
        val approved = OperationsRepository.calendarReviewBody(link, "approved", "Reviewed", snapshot.liveChecked)
        assertEquals(setOf("discrepancyKey", "reviewVersion", "decision", "resolutionNote", "live"), approved.keys().asSequence().toSet())
        assertEquals("1".repeat(64), approved.getString("reviewVersion"))
        assertTrue(approved.getBoolean("live"))
        val applied = OperationsRepository.calendarReviewBody(link, "approved", "Reviewed", true, link.applyAction)
        assertEquals("link_quote_to_job", applied.getString("applyAction"))
    }
}
