package com.haooz.chedule.edu

import com.haooz.chedule.edu.HniuQueryBoundary.Frame
import org.junit.Assert.*
import org.junit.Test

class HniuQueryBoundaryTest {
    private val gate = checkNotNull(HniuQueryBoundary.create("HNIU", "HNIU_01"))
    private val doc = Any()
    private val session = Any()
    private fun frame(origin: String? = "https://jw.hniu.cn", main: Boolean = true) =
        Frame(origin, main, doc, session)

    @Test fun otherSchoolsAndAdaptersDoNotOptIn() {
        assertNull(HniuQueryBoundary.create("OTHER", "HNIU_01"))
        assertNull(HniuQueryBoundary.create("HNIU", "OTHER"))
    }

    @Test fun onlyLatestManualRequestCanRunOnce() {
        assertNull(gate.manualRequest())
        gate.bind(frame())
        val stale = checkNotNull(gate.manualRequest())
        val fresh = checkNotNull(gate.manualRequest())
        assertNull(gate.consume(stale, frame()) { error("stale") })
        assertEquals("empty", gate.consume(fresh, frame("https://jw.hniu.cn:443")) { "empty" })
        assertNull(gate.consume(fresh, frame()) { error("duplicate") })
    }

    @Test fun rejectUnverifiedFrameBeforeAccess() {
        val invalid = listOf(frame(null), frame(main = false), frame("http://jw.hniu.cn"),
            frame("https://jw.hniu.cn:8443"), frame("https://other.invalid"),
            frame("https://jw.hniu.cn/page"))
        for (bad in invalid) {
            gate.bind(bad)
            assertNull(gate.manualRequest())
        }
        for (bad in invalid + listOf(Frame(frame().origin, true, Any(), session),
            Frame(frame().origin, true, doc, Any()))) {
            gate.bind(frame())
            val request = checkNotNull(gate.manualRequest())
            assertNull(gate.consume(request, bad) { error("unverified") })
            assertNull(gate.manualRequest())
        }
    }

    @Test fun certificateFailureCancelsAndPermanentlyCloses() {
        gate.bind(frame())
        val request = checkNotNull(gate.manualRequest())
        var cancelled = false
        gate.certificateError {
            assertNull(gate.manualRequest())
            cancelled = true
        }
        assertTrue(cancelled)
        gate.bind(frame())
        assertNull(gate.manualRequest())
        assertNull(gate.consume(request, frame()) { error("certificate") })
    }

    @Test fun navigationDisposalAndMidReadInvalidationDiscardResults() {
        gate.bind(frame())
        val stale = checkNotNull(gate.manualRequest())
        gate.invalidate()
        gate.bind(frame())
        assertNull(gate.consume(stale, frame()) { error("navigation") })
        val next = checkNotNull(gate.manualRequest())
        assertNull(gate.consume(next, frame()) { gate.invalidate(); "discard" })
        gate.close()
        gate.bind(frame())
        assertNull(gate.manualRequest())
    }
}
