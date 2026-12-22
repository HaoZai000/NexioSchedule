package com.haooz.chedule.ui.activities.campus

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CampusCookieMergeTest {
    @Test
    fun hostOfUrlNormalizesCommonForms() {
        assertEquals("qzjwxt.ynau.edu.cn", hostOfUrl("https://qzjwxt.ynau.edu.cn/sso.jsp"))
        assertEquals("example.com", hostOfUrl("http://www.example.com:8080/a?b=1"))
        assertEquals("qzjwxt.ynau.edu.cn", hostOfUrl("https://qzjwxt.ynau.edu.cn:443/jsxsd/framework/xsMainV.htmlx"))
        assertEquals("", hostOfUrl(""))
    }

    @Test
    fun mergeCookieHeadersKeepsPathScopedCookiesAndPrefersCurrentPage() {
        val merged = mergeCookieHeaders(
            currentPage = "JSESSIONID=path-jsxsd; shared=current",
            entryUrl = "shared=entry; SERVERID=s1",
        )
        assertEquals("shared=current; SERVERID=s1; JSESSIONID=path-jsxsd", merged)
        assertEquals("a=1", mergeCookieHeaders("a=1", null))
        assertEquals("a=1", mergeCookieHeaders(null, "a=1"))
        assertNull(mergeCookieHeaders(null, "  "))
    }
}
