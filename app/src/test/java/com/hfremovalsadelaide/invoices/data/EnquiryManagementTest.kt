package com.hfremovalsadelaide.invoices.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** v2.5 enquiry management parsing. Synthetic data only. */
@RunWith(RobolectricTestRunner::class)
class EnquiryManagementTest {

    private val listJson = """
        {"enquiries":[{"id":"e1","sender_name":"Sam Sample","sender_email":"sam@example.test","subject":"Move quote",
          "received_at":"2026-11-20T01:00:00.000Z","status":"pending_review","raw_excerpt":"Moving house",
          "category":"residential_move","priority":"urgent","classification":{"confidence":0.75,"staffCorrected":true},
          "attachments":[{"partId":"1","filename":"plan.pdf","mimeType":"application/pdf","size":2048},
                         {"partId":"2","filename":"room.jpg","mimeType":"image/jpeg","size":10}],
          "follow_up_at":"2026-11-21T09:00:00.000Z","follow_up_note":"Call back","quote_id":null,
          "parsed_fields":{"customerName":"Sam","customerPhone":"0400 000 000","preferredDate":"2026-12-10","pickup":"Unley","delivery":"Norwood","movers":2,
            "details":{"movingDates":["2026-12-10"],"propertySize":"3 bedroom","inventory":[{"item":"fridge","quantity":2},{"item":"piano","quantity":null}],
              "accessRestrictions":["stairs"],"requestedServices":["packing"]}}}],
         "summary":{"pending":4,"urgent":1,"unanswered":2,"follow_up_due":1},
         "gmailConfigured":true,"gmailConfigIssue":null,"readOnly":true,
         "mailboxSync":{"authorisedMailboxConfigured":true,"mailbox":"enquiries@hfremovals.example","initialised":true,"running":false,
           "lastSyncedAt":"2026-11-20T02:00:00.000Z","lastError":null,"importAfter":"2026-10-30"}}
    """.trimIndent()

    @Test
    fun `parses classification, details, attachments and sync status`() {
        val snap = OperationsRepository.parseEnquiries(listJson)
        val e = snap.enquiries.single()
        assertEquals("residential_move", e.category)
        assertEquals("urgent", e.priority)
        assertEquals(0.75, e.confidence!!, 0.0001)
        assertTrue(e.staffCorrected)
        assertEquals(listOf("2 × fridge", "piano"), e.details.inventory)
        assertEquals(listOf("stairs"), e.details.accessRestrictions)
        assertEquals("3 bedroom", e.details.propertySize)
        assertEquals(2, e.attachments.size)
        assertTrue(e.attachments[0].isPdf)
        assertFalse(e.attachments[1].isPdf)
        assertEquals(1, e.attachments[1].index)
        assertEquals("2026-11-21T09:00:00.000Z", e.followUpAt)
        assertEquals(EnquirySummaryRecord(4, 1, 2, 1), snap.summary)
        assertEquals("enquiries@hfremovals.example", snap.sync?.mailbox)
        assertEquals("2026-10-30", snap.sync?.importAfter)
        assertNull(snap.sync?.lastError)
        assertNull(snap.configIssue)
    }

    @Test
    fun `older server responses without v2_5 fields still parse with safe defaults`() {
        val legacy = """{"enquiries":[{"id":"e1","subject":"Hi","status":"pending_review","raw_excerpt":"x","parsed_fields":{}}],"gmailConfigured":false,"readOnly":true}"""
        val snap = OperationsRepository.parseEnquiries(legacy)
        val e = snap.enquiries.single()
        assertEquals("other", e.category)
        assertEquals("normal", e.priority)
        assertTrue(e.attachments.isEmpty())
        assertNull(snap.sync)
        assertEquals(EnquirySummaryRecord(), snap.summary)
    }

    @Test
    fun `conversation includes thread, related enquiries and a suggested reply`() {
        val json = """
            {"enquiry":{"id":"e1","subject":"Move","status":"pending_review","category":"residential_move","parsed_fields":{}},
             "thread":[{"id":"e1","subject":"Move","raw_excerpt":"first","received_at":"2026-11-01T00:00:00Z"},
                       {"id":"e2","subject":"Re: Move","raw_excerpt":"second","received_at":"2026-11-02T00:00:00Z"}],
             "related":[{"id":"e9","subject":"Earlier move","received_at":"2026-01-01T00:00:00Z","status":"archived","category":"other"}],
             "suggestedReply":{"subject":"Re: Move","body":"Hi Sam,","missingInformation":["the delivery address"],"neverSent":true}}
        """.trimIndent()
        val c = OperationsRepository.parseConversation(json)
        assertEquals(listOf("first", "second"), c.thread.map { it.rawExcerpt })
        assertEquals("Earlier move", c.related.single().subject)
        assertEquals(listOf("the delivery address"), c.suggestedReply?.missingInformation)
        val noReply = OperationsRepository.parseConversation(
            """{"enquiry":{"id":"s","category":"spam","parsed_fields":{}},"thread":[],"related":[],"suggestedReply":null}"""
        )
        assertNull(noReply.suggestedReply)
    }

    @Test
    fun `filters build an encoded query and the default shows pending review`() {
        assertEquals("status=pending_review", EnquiryFilter().query())
        assertEquals(
            "view=unanswered&category=complaint&priority=urgent&q=O%27Brien+%26+Co",
            EnquiryFilter(view = "unanswered", status = "", category = "complaint", priority = "urgent", search = " O'Brien & Co ").query()
        )
    }

    @Test
    fun `follow-up payload clears with JSON null and caps the note`() {
        val cleared = OperationsRepository.followUpPayload("e1", null, "")
        assertTrue(cleared.isNull("followUpAt"))
        val set = OperationsRepository.followUpPayload("e1", "2026-11-21T09:00:00Z", "x".repeat(900))
        assertEquals("set_follow_up", set.getString("action"))
        assertEquals(500, set.getString("note").length)
    }

    @Test
    fun `pdf attachments open as an inline preview and other files never do`() {
        val pdf = EnquiryAttachmentRecord(0, "a.pdf", "application/pdf", 1)
        val jpg = EnquiryAttachmentRecord(3, "b.jpg", "image/jpeg", 1)
        assertEquals("/api/enquiries/attachment?enquiryId=e1&index=0&preview=1", OperationsRepository.attachmentPath("e1", pdf))
        assertEquals("/api/enquiries/attachment?enquiryId=e1&index=3", OperationsRepository.attachmentPath("e1", jpg))
        assertEquals("Office / commercial", EnquiryCategories.label("commercial_move"))
        assertEquals("made up", EnquiryCategories.label("made_up"))
    }
}
