package com.hfremovalsadelaide.invoices.data

import com.hfremovalsadelaide.invoices.charges.DraftInvoiceService
import com.hfremovalsadelaide.invoices.charges.DraftOpen
import com.hfremovalsadelaide.invoices.charges.DraftSave
import com.hfremovalsadelaide.invoices.jobs.JobState
import com.hfremovalsadelaide.invoices.jobs.JobsResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Interactive Preview lets staff practise invoicing a completed job without touching the real server. */
@RunWith(RobolectricTestRunner::class)
class PreviewDemoDraftInvoiceTest {

    @Test
    fun `the demo owner can review charges and save a draft invoice in memory`() = runTest {
        val user = PreviewDemoRepository.demoUser
        assertTrue(user.can("invoice.draft") && user.can("invoices.manage"))

        val gateway = PreviewDemoRepository.createDemoJobsGateway()
        val snapshot = (gateway.snapshot() as JobsResult.Success).value
        val completed = snapshot.jobs.first { it.state == JobState.COMPLETED && !it.cancelled }
        val service = DraftInvoiceService(gateway, pause = {})

        val session = (service.open(completed.id, completed.reference) as DraftOpen.Ready).session
        val saved = service.save(session) as DraftSave.Saved
        val reopened = (service.open(completed.id, completed.reference) as DraftOpen.Ready).session

        assertEquals(saved.session.savedInvoice?.id, reopened.savedInvoice?.id)
        assertEquals(saved.session.preview.total, reopened.preview.total)
    }
}
