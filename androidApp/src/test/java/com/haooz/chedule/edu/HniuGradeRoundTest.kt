package com.haooz.chedule.edu

import org.junit.Assert.*
import org.junit.Test

class HniuGradeRoundTest {
    @Test fun rejectStaleOrReentrantCompletion() {
        val round = HniuGradeRound()
        val old = checkNotNull(round.begin("2026-2027-2"))
        val next = checkNotNull(round.begin("2010-2011-1"))
        assertFalse(round.arm(old))
        assertTrue(round.arm(next))
        assertFalse(round.arm(next))
        assertSame(next, round.take())
        assertNull(round.take())
        assertNull(round.begin("2010-2012-1"))
        val last = checkNotNull(round.begin("2010-2011-1"))
        round.reset()
        assertFalse(round.arm(last))
    }

    @Test fun allowOnlyObservedSsoHosts() {
        for (host in listOf("authserver", "ehall", "jw")) {
            assertTrue(HniuGradeRound.allowed("https://$host.hniu.cn:443/"))
        }
        for (url in listOf("http://jw.hniu.cn/", "https://jw.hniu.cn:444/",
            "https://other.invalid/", "file:///local", "about:blank")) {
            assertFalse(HniuGradeRound.allowed(url))
        }
    }

    @Test fun exactlyOneChildPostAndNoConflictingReload() {
        val result = "https://jw.hniu.cn/jsxsd/kscj/cjcx_list"
        val requests = HniuGradeRound.Requests(100)
        requests.observe(false, "GET", "https://jw.hniu.cn/icon")
        assertFalse(requests.hasSingleCandidate(120))
        requests.observe(false, "POST", result)
        assertTrue(requests.hasSingleCandidate(121))
        assertFalse(requests.hasSingleCandidate(120101))
        requests.observe(false, "POST", result)
        assertFalse(requests.hasSingleCandidate(122))
        for (method in listOf("GET", "POST")) {
            val mixed = HniuGradeRound.Requests(100)
            mixed.observe(false, "POST", result)
            mixed.observe(false, method, result + "?other")
            assertFalse(mixed.hasSingleCandidate(122))
        }
        val main = HniuGradeRound.Requests(100)
        main.observe(true, "POST", result)
        assertFalse(main.hasSingleCandidate(120))
    }
}
