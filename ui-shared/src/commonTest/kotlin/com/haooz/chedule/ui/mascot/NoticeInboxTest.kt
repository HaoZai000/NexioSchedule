package com.haooz.chedule.ui.mascot

import com.haooz.chedule.data.platform.Notice
import kotlin.test.*

class NoticeInboxTest {
    private val seen = mutableListOf<String>()
    private val inbox = NoticeInbox { seen.add(it.id) }
    private val news = Notice("1", "Title", "Body")

    @Test fun dismissKeepsEnvelopeAndConfirmConsumesItOnce() {
        inbox.pending = news
        assertNull(inbox.dialog)
        inbox.open()
        assertEquals(news, inbox.dialog)
        inbox.dismiss()
        assertEquals(news, inbox.pending)
        assertTrue(seen.isEmpty())
        inbox.open()
        inbox.confirm()
        inbox.confirm()
        assertEquals(listOf("1"), seen)
        assertNull(inbox.dialog)
        assertNull(inbox.pending)
    }

    @Test fun hiddenCompanionFallsBackToOneDialog() {
        inbox.pending = news
        inbox.presentFallback()
        assertEquals(news, inbox.dialog)
        assertNull(inbox.pending)
        inbox.dismiss()
        inbox.presentFallback()
        assertNull(inbox.dialog)
        assertTrue(seen.isEmpty())
    }

    @Test fun newNoticeSurvivesOlderConfirmation() {
        inbox.pending = news
        inbox.open()
        inbox.pending = news.copy(id = "2")
        inbox.confirm()
        assertEquals("2", inbox.pending?.id)
        assertEquals(listOf("1"), seen)
    }
}
