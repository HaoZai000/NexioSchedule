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

    @Test
    fun mergeCookieHeadersKeepsFirstOfDuplicateNamesWithinSameHeader() {
        // WebView 按路径长度降序输出：/jwglxt 的 JSESSIONID 在前，/ 的旧 JSESSIONID 在后，后者不能顶掉前者
        val merged = mergeCookieHeaders(
            currentPage = "JSESSIONID=fresh-jwglxt; route=r1; JSESSIONID=stale-root",
            entryUrl = "JSESSIONID=stale-sso; shared=e",
        )
        assertEquals("JSESSIONID=fresh-jwglxt; shared=e; route=r1", merged)
    }
}
