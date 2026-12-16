package com.haooz.chedule.edu

import org.junit.Assert.*
import org.junit.Test

class HniuEmptyCheckTest {
    private val check = HniuEmptyCheck()
    private val replies = mutableListOf<(String?) -> Unit>()
    private val results = mutableListOf<HniuEmptyCheck.Observation>()
    private var now = 0L
    private var visible = true
    private fun start() = check.manual({ visible }, { now }, { replies.add(it) }, { results.add(it) })
    private val stamp = "\"1000.5:2000\""

    @Test fun unchangedMarkerDoesNotProveAQueryOrTerm() {
        repeat(2) {
            start()
            replies.removeAt(0)(stamp)
            replies.removeAt(0)(stamp)
        }
        assertEquals(List(2) { HniuEmptyCheck.Observation.EMPTY_MARKER_ONLY }, results)
    }

    @Test fun replacedChildAndMissingMarkerRemainUnconfirmed() {
        start()
        replies.removeAt(0)(stamp)
        replies.removeAt(0)("\"1000.5:3000\"")
        start()
        replies.removeAt(0)("null")
        assertEquals(List(2) { HniuEmptyCheck.Observation.UNCONFIRMED }, results)
    }

    @Test fun rejectOldNavigationBackgroundTimeoutAndClose() {
        start()
        start()
        replies.removeAt(0)(stamp)
        replies.removeAt(0)(stamp)
        check.invalidate()
        replies.removeAt(0)(stamp)
        start()
        visible = false
        replies.removeAt(0)(stamp)
        visible = true
        start()
        now += 1501
        replies.removeAt(0)(stamp)
        start()
        check.close()
        replies.removeAt(0)(stamp)
        start()
        assertTrue(replies.isEmpty() && results.isEmpty())
    }
}
