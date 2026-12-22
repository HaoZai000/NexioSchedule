package com.haooz.chedule.data.caldav

import com.haooz.chedule.data.platform.HttpResult
import com.haooz.chedule.data.platform.HttpService
import com.haooz.chedule.data.platform.HttpTimeouts
import com.haooz.chedule.data.platform.createHttpService
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.ServerSocket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest

class CalDavClientTest {

    private data class Req(
        val method: String,
        val url: String,
        val body: String?,
        val headers: Map<String, String>,
        val followRedirects: Boolean,
        val maxBytes: Long,
    )

    private class FakeHttp(private val handler: (Req) -> HttpResult) : HttpService {
        val requests = mutableListOf<Req>()

        private fun respond(r: Req): HttpResult {
            requests += r
            return handler(r)
        }

        override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult =
            respond(Req("GET", url, null, headers, true, maxBytes))

        override suspend fun post(
            url: String,
            body: String,
            contentType: String,
            headers: Map<String, String>,
        ): HttpResult = respond(Req("POST", url, body, headers, true, -1))

        override suspend fun request(
            method: String,
            url: String,
            body: String?,
            contentType: String?,
            headers: Map<String, String>,
        ): HttpResult = respond(Req(method, url, body, headers, true, -1))

        override suspend fun requestEx(
            method: String,
            url: String,
            body: String?,
            contentType: String?,
            headers: Map<String, String>,
            followRedirects: Boolean,
            maxBytes: Long,
        ): HttpResult = respond(Req(method, url, body, headers, followRedirects, maxBytes))
    }

    private fun xml(body: String, code: Int = 207): HttpResult =
        HttpResult(code, body.encodeToByteArray(), finalUrl = "")

    private val principalXml = """
        <d:multistatus xmlns:d="DAV:">
          <d:response>
            <d:href>/</d:href>
            <d:propstat>
              <d:prop>
                <d:current-user-principal><d:href>/123/principal/</d:href></d:current-user-principal>
                <d:resourcetype><d:collection/></d:resourcetype>
              </d:prop>
              <d:status>HTTP/1.1 200 OK</d:status>
            </d:propstat>
          </d:response>
        </d:multistatus>
    """.trimIndent()

    private val homeXml = """
        <d:multistatus xmlns:d="DAV:" xmlns:c="urn:ietf:params:xml:ns:caldav">
          <d:response>
            <d:href>/123/principal/</d:href>
            <d:propstat>
              <d:prop><c:calendar-home-set><d:href>/123/calendars/</d:href></c:calendar-home-set></d:prop>
              <d:status>HTTP/1.1 200 OK</d:status>
            </d:propstat>
          </d:response>
        </d:multistatus>
    """.trimIndent()

    private val calendarsXml = """
        <d:multistatus xmlns:d="DAV:" xmlns:c="urn:ietf:params:xml:ns:caldav" xmlns:ical="http://apple.com/ns/ical/">
          <d:response>
            <d:href>/123/calendars/</d:href>
            <d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat>
          </d:response>
          <d:response>
            <d:href>/123/calendars/work/</d:href>
            <d:propstat>
              <d:prop>
                <d:resourcetype><d:collection/><c:calendar/></d:resourcetype>
                <d:displayname>工作</d:displayname>
                <c:supported-calendar-component-set><c:comp name="VEVENT"/></c:supported-calendar-component-set>
                <ical:calendar-color>#FF0000FF</ical:calendar-color>
              </d:prop>
              <d:status>HTTP/1.1 200 OK</d:status>
            </d:propstat>
          </d:response>
          <d:response>
            <d:href>/123/calendars/tasks/</d:href>
            <d:propstat>
              <d:prop>
                <d:resourcetype><d:collection/><c:calendar/></d:resourcetype>
                <d:displayname>提醒</d:displayname>
                <c:supported-calendar-component-set><c:comp name="VTODO"/></c:supported-calendar-component-set>
              </d:prop>
              <d:status>HTTP/1.1 200 OK</d:status>
            </d:propstat>
          </d:response>
          <d:response>
            <d:href>/123/calendars/inbox/</d:href>
            <d:propstat>
              <d:prop><d:resourcetype><c:calendar/></d:resourcetype></d:prop>
              <d:status>HTTP/1.1 200 OK</d:status>
            </d:propstat>
          </d:response>
        </d:multistatus>
    """.trimIndent()

    @Test
    fun discoversCalendarsFollowingSameSiteRedirectAndSkipsNonEventCalendars() =
        runTest {
            val http = FakeHttp { req ->
                when {
                    req.url == "https://caldav.icloud.com" ->
                        HttpResult(
                            301,
                            ByteArray(0),
                            location = "https://p01-caldav.icloud.com/",
                            headers = mapOf("location" to "https://p01-caldav.icloud.com/"),
                        )
                    req.url == "https://p01-caldav.icloud.com/" -> xml(principalXml)
                    req.url == "https://p01-caldav.icloud.com/123/principal/" -> xml(homeXml)
                    req.url == "https://p01-caldav.icloud.com/123/calendars/" -> xml(calendarsXml)
                    else -> HttpResult(404, ByteArray(0))
                }
            }
            val client = CalDavClient("https://caldav.icloud.com/", "alice", "secret", http)
            val calendars = client.discover()
            assertEquals(listOf("工作", "inbox"), calendars.map { it.displayName })
            assertEquals(
                listOf(
                    "https://p01-caldav.icloud.com/123/calendars/work/",
                    "https://p01-caldav.icloud.com/123/calendars/inbox/",
                ),
                calendars.map { it.href },
            )
            assertEquals("#FF0000FF", calendars.first().colorHex)

            // 请求顺序与头部
            assertEquals(
                listOf("PROPFIND", "PROPFIND", "PROPFIND", "PROPFIND"),
                http.requests.map { it.method },
            )
            assertEquals(
                listOf("0", "0", "0", "1"),
                http.requests.map { it.headers["Depth"] },
            )
            val auth = http.requests.first().headers["Authorization"]
            assertEquals("Basic YWxpY2U6c2VjcmV0", auth)
            assertTrue(http.requests.all { !it.followRedirects })
            assertTrue(http.requests.all { it.maxBytes > 0L })
            assertTrue(http.requests[0].body.orEmpty().contains("current-user-principal"))
            assertTrue(http.requests[2].body.orEmpty().contains("calendar-home-set"))
            // 第一跳是重定向响应，第二跳才带 Depth 0 的 PROPFIND 到新主机
            assertEquals("https://p01-caldav.icloud.com/", http.requests[1].url)
            assertEquals("https://p01-caldav.icloud.com/123/calendars/", http.requests[3].url)
        }

    @Test
    fun directCalendarCollectionReturnsItselfWithoutPrincipal() = runTest {
        val http = FakeHttp { req ->
            xml(
                """
                <d:multistatus xmlns:d="DAV:" xmlns:c="urn:ietf:params:xml:ns:caldav">
                  <d:response>
                    <d:href>/calendars/alice/work/</d:href>
                    <d:propstat>
                      <d:prop>
                        <d:resourcetype><d:collection/><c:calendar/></d:resourcetype>
                        <d:displayname>课程</d:displayname>
                      </d:prop>
                      <d:status>HTTP/1.1 200 OK</d:status>
                    </d:propstat>
                  </d:response>
                </d:multistatus>
                """.trimIndent(),
            )
        }
        val client = CalDavClient("https://dav.example.com/calendars/alice/work", "u", "p", http)
        val calendars = client.discover()
        assertEquals(1, http.requests.size)
        assertEquals("https://dav.example.com/calendars/alice/work/", calendars.single().href)
        assertEquals("课程", calendars.single().displayName)
    }

    @Test
    fun rejectsCrossSiteRedirectAndHttpsDowngrade() = runTest {
        val http = FakeHttp {
            HttpResult(
                302,
                ByteArray(0),
                location = "https://evil.example.net/cal",
                headers = mapOf("location" to "https://evil.example.net/cal"),
            )
        }
        val e = assertFailsWith<CalDavException> {
            CalDavClient("https://dav.example.com", "u", "p", http).discover()
        }
        assertEquals(CalDavErrorKind.RedirectCrossSite, e.kind)
        assertEquals("https://evil.example.net/cal", e.redirectTarget)

        val downgrade = FakeHttp {
            HttpResult(
                301,
                ByteArray(0),
                location = "http://dav.example.com/cal",
                headers = mapOf("location" to "http://dav.example.com/cal"),
            )
        }
        val d = assertFailsWith<CalDavException> {
            CalDavClient("https://dav.example.com", "u", "p", downgrade).discover()
        }
        assertEquals(CalDavErrorKind.RedirectCrossSite, d.kind)
    }

    @Test
    fun redirectLoopIsReported() = runTest {
        val http = FakeHttp {
            HttpResult(302, ByteArray(0), location = "https://dav.example.com/loop", headers = mapOf("location" to "https://dav.example.com/loop"))
        }
        val e = assertFailsWith<CalDavException> {
            CalDavClient("https://dav.example.com", "u", "p", http).discover()
        }
        assertEquals(CalDavErrorKind.RedirectLoop, e.kind)
        assertEquals(6, http.requests.size) // 1 次初始 + 5 次跟随，第 6 次超上限
    }

    @Test
    fun distinguishesDigestChallengeFromBasicUnauthorized() = runTest {
        val digest = FakeHttp {
            HttpResult(401, ByteArray(0), headers = mapOf("www-authenticate" to "Digest realm=\"Baikal\""))
        }
        val e1 = assertFailsWith<CalDavException> {
            CalDavClient("https://dav.example.com", "u", "p", digest).discover()
        }
        assertEquals(CalDavErrorKind.DigestAuthUnsupported, e1.kind)
        assertEquals(1, digest.requests.size)

        val basic = FakeHttp {
            HttpResult(401, ByteArray(0), headers = mapOf("www-authenticate" to "Basic realm=\"dav\""))
        }
        val e2 = assertFailsWith<CalDavException> {
            CalDavClient("https://dav.example.com", "u", "p", basic).discover()
        }
        assertEquals(CalDavErrorKind.Unauthorized, e2.kind)

        // 同时提供 Basic 与 Digest 时按 Basic 处理（客户端能用 Basic）
        val both = FakeHttp {
            HttpResult(
                401,
                ByteArray(0),
                headers = mapOf("www-authenticate" to "Basic realm=\"x\", Digest realm=\"x\""),
            )
        }
        val e3 = assertFailsWith<CalDavException> {
            CalDavClient("https://dav.example.com", "u", "p", both).discover()
        }
        assertEquals(CalDavErrorKind.Unauthorized, e3.kind)
    }

    @Test
    fun nonCalDavHtmlResponseIsNotCalDav() = runTest {
        val http = FakeHttp { HttpResult(200, "<html><body>login</body></html>".encodeToByteArray()) }
        val e = assertFailsWith<CalDavException> {
            CalDavClient("https://dav.example.com", "u", "p", http).discover()
        }
        assertEquals(CalDavErrorKind.NotCalDav, e.kind)
        // 失败后会再尝试 /.well-known/caldav
        assertEquals(
            listOf("https://dav.example.com", "https://dav.example.com/.well-known/caldav"),
            http.requests.map { it.url },
        )
    }

    @Test
    fun invalidUrlRejectedBeforeAnyRequest() {
        val http = FakeHttp { HttpResult(500, ByteArray(0)) }
        val e = assertFailsWith<CalDavException> { CalDavClient("ftp://example.com", "u", "p", http) }
        assertEquals(CalDavErrorKind.InvalidUrl, e.kind)
        assertTrue(http.requests.isEmpty())
    }

    @Test
    fun fetchesCalendarObjectsViaReportAndFallsBackToPropfind() = runTest {
        val icsBody = "BEGIN:VCALENDAR\r\nBEGIN:VEVENT\r\nUID:1\r\nSUMMARY:课\r\nDTSTART:20260304T080000\r\nDURATION:PT45M\r\nEND:VEVENT\r\nEND:VCALENDAR"
        val reportXml = buildString {
            append("<d:multistatus xmlns:d=\"DAV:\" xmlns:c=\"urn:ietf:params:xml:ns:caldav\">")
            append("<d:response><d:href>/cal/1.ics</d:href><d:propstat><d:prop>")
            append("<d:getetag>\"etag-1\"</d:getetag>")
            append("<c:calendar-data>").append(icsBody).append("</c:calendar-data>")
            append("</d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response></d:multistatus>")
        }
        val reportHttp = FakeHttp { xml(reportXml) }
        val client = CalDavClient("https://dav.example.com", "u", "p", reportHttp)
        val objects = client.fetchCalendarObjects(
            "https://dav.example.com/cal/",
            "20260301T000000Z",
            "20260601T000000Z",
        )
        val obj = objects.single()
        assertEquals("/cal/1.ics", obj.href)
        assertEquals("\"etag-1\"", obj.etag)
        assertEquals(icsBody, obj.icsText)
        val req = reportHttp.requests.single()
        assertEquals("REPORT", req.method)
        assertEquals("https://dav.example.com/cal/", req.url)
        assertEquals("1", req.headers["Depth"])
        assertTrue(req.body.orEmpty().contains("calendar-query"))
        assertTrue(req.body.orEmpty().contains("start=\"20260301T000000Z\""))
        assertTrue(req.body.orEmpty().contains("end=\"20260601T000000Z\""))
        assertTrue(req.body.orEmpty().contains("calendar-data"))

        val fallbackHttp = FakeHttp { req ->
            if (req.method == "REPORT") HttpResult(501, ByteArray(0))
            else xml(reportXml)
        }
        val fallbackClient = CalDavClient("https://dav.example.com", "u", "p", fallbackHttp)
        val fallbackObjects = fallbackClient.fetchCalendarObjects(
            "https://dav.example.com/cal/",
            "20260301T000000Z",
            "20260601T000000Z",
        )
        assertEquals(1, fallbackObjects.size)
        assertEquals(listOf("REPORT", "PROPFIND"), fallbackHttp.requests.map { it.method })
        assertTrue(fallbackHttp.requests[1].body.orEmpty().contains("calendar-data"))
        assertEquals("1", fallbackHttp.requests[1].headers["Depth"])

        // REPORT 与降级 PROPFIND 都拒绝 → UnsupportedReport
        val bothFail = FakeHttp { req ->
            if (req.method == "REPORT") HttpResult(501, ByteArray(0)) else HttpResult(405, ByteArray(0))
        }
        val e = assertFailsWith<CalDavException> {
            CalDavClient("https://dav.example.com", "u", "p", bothFail).fetchCalendarObjects(
                "https://dav.example.com/cal/",
                "20260301T000000Z",
                "20260601T000000Z",
            )
        }
        assertEquals(CalDavErrorKind.UnsupportedReport, e.kind)
    }

    @Test
    fun truncatedResponseReportsTooLarge() = runTest {
        val http = FakeHttp { HttpResult(207, ByteArray(0), truncated = true) }
        val e = assertFailsWith<CalDavException> {
            CalDavClient("https://dav.example.com", "u", "p", http).discover()
        }
        assertEquals(CalDavErrorKind.TooLarge, e.kind)
    }

    @Test
    fun report207ProtocolErrorIsNotSwallowedAsEmptyCalendar() = runTest {
        val errorXml = """
            <d:multistatus xmlns:d="DAV:" xmlns:c="urn:ietf:params:xml:ns:caldav">
              <d:response>
                <d:href>/cal/1.ics</d:href>
                <d:status>HTTP/1.1 500 Internal Server Error</d:status>
              </d:response>
            </d:multistatus>
        """.trimIndent()
        val http = FakeHttp { req ->
            if (req.method == "REPORT") xml(errorXml)
            else HttpResult(405, ByteArray(0))
        }
        val e = assertFailsWith<CalDavException> {
            CalDavClient("https://dav.example.com", "u", "p", http).fetchCalendarObjects(
                "https://dav.example.com/cal/",
                "20260301T000000Z",
                "20260601T000000Z",
            )
        }
        assertEquals(CalDavErrorKind.ServerError, e.kind)
        assertEquals(listOf("REPORT", "PROPFIND"), http.requests.map { it.method })
    }

    @Test
    fun malformed207FallsBackToPropfind() = runTest {
        val icsBody = "BEGIN:VCALENDAR\r\nBEGIN:VEVENT\r\nUID:1\r\nSUMMARY:课\r\n" +
            "DTSTART:20260304T080000\r\nDURATION:PT45M\r\nEND:VEVENT\r\nEND:VCALENDAR"
        val propfindXml = buildString {
            append("<d:multistatus xmlns:d=\"DAV:\" xmlns:c=\"urn:ietf:params:xml:ns:caldav\">")
            append("<d:response><d:href>/cal/1.ics</d:href><d:propstat><d:prop>")
            append("<c:calendar-data>").append(icsBody).append("</c:calendar-data>")
            append("</d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response></d:multistatus>")
        }
        val http = FakeHttp { req ->
            if (req.method == "REPORT") xml("<html>proxy error</html>")
            else xml(propfindXml)
        }
        val objects = CalDavClient("https://dav.example.com", "u", "p", http).fetchCalendarObjects(
            "https://dav.example.com/cal/",
            "20260301T000000Z",
            "20260601T000000Z",
        )
        assertEquals(1, objects.size)
        assertEquals(icsBody, objects.single().icsText)
        assertEquals(listOf("REPORT", "PROPFIND"), http.requests.map { it.method })
    }

    @Test
    fun formatUtcStampUsesUtcBasicFormat() {
        val stamp = formatCalDavUtcStamp(
            kotlinx.datetime.LocalDateTime(2026, 3, 1, 8, 0, 0),
            kotlinx.datetime.TimeZone.of("Asia/Shanghai"),
        )
        assertEquals("20260301T000000Z", stamp)
    }
}

// ── CalDavJvmHttpTest ──

/**
 * JVM 真实 HttpService 的非标准方法回归：`PROPFIND` / `REPORT` 不能走 `HttpURLConnection`（会抛 ProtocolException），
 * 由 `java.net.http.HttpClient` 分支处理；同时验证响应头收集、关闭自动重定向时 3xx 原样返回。
 */
class CalDavJvmHttpTest {

    private inner class TinyCalDavServer(
        private val status: Int,
        private val statusText: String,
        private val headers: Map<String, String>,
        private val body: String,
    ) : AutoCloseable {
        private val socket = ServerSocket(0)
        val port: Int get() = socket.localPort

        @Volatile
        var requestLine: String = ""
        @Volatile
        var receivedHeaders: Map<String, String> = emptyMap()
        @Volatile
        var receivedBody: String = ""

        private val worker = Thread {
            try {
                socket.accept().use { conn ->
                    val input = conn.getInputStream()
                    val head = readUntilHeaderEnd(input)
                    val lines = head.split("\r\n").filter { it.isNotEmpty() }
                    requestLine = lines.firstOrNull().orEmpty()
                    val map = LinkedHashMap<String, String>()
                    for (line in lines.drop(1)) {
                        val colon = line.indexOf(':')
                        if (colon > 0) map[line.substring(0, colon).trim().lowercase()] = line.substring(colon + 1).trim()
                    }
                    receivedHeaders = map
                    val length = map["content-length"]?.toIntOrNull() ?: 0
                    if (length > 0) {
                        val bytes = ByteArray(length)
                        var read = 0
                        while (read < length) {
                            val n = input.read(bytes, read, length - read)
                            if (n < 0) break
                            read += n
                        }
                        receivedBody = bytes.decodeToString(0, read)
                    }
                    val payload = body.encodeToByteArray()
                    val sb = StringBuilder("HTTP/1.1 $status $statusText\r\n")
                    headers.forEach { (k, v) -> sb.append("$k: $v\r\n") }
                    sb.append("Content-Length: ${payload.size}\r\nConnection: close\r\n\r\n")
                    val out = conn.getOutputStream()
                    out.write(sb.toString().toByteArray())
                    out.write(payload)
                    out.flush()
                }
            } catch (_: Exception) {
            }
        }.apply {
            isDaemon = true
            start()
        }

        override fun close() {
            runCatching { socket.close() }
        }
    }

    private fun readUntilHeaderEnd(input: InputStream): String {
        val out = ByteArrayOutputStream()
        var state = 0
        while (true) {
            val b = input.read()
            if (b < 0) break
            out.write(b)
            state = when {
                state == 0 && b == '\r'.code -> 1
                state == 1 && b == '\n'.code -> 2
                state == 2 && b == '\r'.code -> 3
                state == 3 && b == '\n'.code -> 4
                b == '\r'.code -> 1
                else -> 0
            }
            if (state == 4) break
        }
        return out.toString(Charsets.UTF_8.name())
    }

    @Test
    fun propfindGoesThroughJavaHttpClientWithHeadersAndBody() = runBlocking {
        val xml = "<d:multistatus xmlns:d=\"DAV:\"><d:response><d:href>/</d:href></d:response></d:multistatus>"
        TinyCalDavServer(
            status = 207,
            statusText = "Multi-Status",
            headers = mapOf(
                "Content-Type" to "application/xml; charset=utf-8",
                "WWW-Authenticate" to "Basic realm=\"dav\"",
                "X-Custom" to "hello",
            ),
            body = xml,
        ).use { server ->
            val http = createHttpService(HttpTimeouts(connectSeconds = 5, readSeconds = 5))
            val result = http.requestEx(
                method = "PROPFIND",
                url = "http://127.0.0.1:${server.port}/dav/",
                body = "<d:propfind xmlns:d=\"DAV:\"><d:prop><d:displayname/></d:prop></d:propfind>",
                contentType = "application/xml; charset=utf-8",
                headers = mapOf("Depth" to "0", "Authorization" to "Basic dXNlcjpwYXNz"),
                followRedirects = false,
                maxBytes = 1024L * 1024L,
            )
            assertEquals(207, result.code)
            assertEquals(xml, result.text)
            assertTrue(!result.truncated)
            // 响应头统一小写键
            assertEquals("Basic realm=\"dav\"", result.headers["www-authenticate"])
            assertEquals("hello", result.headers["x-custom"])
            assertEquals("application/xml; charset=utf-8", result.headers["content-type"])
            assertTrue(result.setCookies.isEmpty())

            assertTrue(server.requestLine.startsWith("PROPFIND /dav/ HTTP/1.1"))
            assertEquals("0", server.receivedHeaders["depth"])
            assertEquals("Basic dXNlcjpwYXNz", server.receivedHeaders["authorization"])
            assertEquals("application/xml; charset=utf-8", server.receivedHeaders["content-type"])
            assertTrue(server.receivedBody.contains("displayname"))
        }
    }

    @Test
    fun reportAndRedirectLocationArePreservedWhenNotFollowing() = runBlocking {
        TinyCalDavServer(
            status = 302,
            statusText = "Found",
            headers = mapOf("Location" to "https://p01-caldav.icloud.com/", "X-Marker" to "redirect"),
            body = "",
        ).use { server ->
            val http = createHttpService(HttpTimeouts(connectSeconds = 5, readSeconds = 5))
            val result: HttpResult = http.requestEx(
                method = "REPORT",
                url = "http://127.0.0.1:${server.port}/cal/",
                body = "<c:calendar-query xmlns:c=\"urn:ietf:params:xml:ns:caldav\"/>",
                contentType = "application/xml; charset=utf-8",
                headers = mapOf("Depth" to "1"),
                followRedirects = false,
                maxBytes = 1024L * 1024L,
            )
            assertEquals(302, result.code)
            assertEquals("https://p01-caldav.icloud.com/", result.location)
            assertEquals("redirect", result.headers["x-marker"])
            assertTrue(server.requestLine.startsWith("REPORT /cal/ HTTP/1.1"))
            assertEquals("1", server.receivedHeaders["depth"])
        }
    }

    @Test
    fun maxBytesTruncatesOversizedPropfindResponse() = runBlocking {
        val big = "x".repeat(5000)
        TinyCalDavServer(
            status = 207,
            statusText = "Multi-Status",
            headers = mapOf("Content-Type" to "application/xml"),
            body = big,
        ).use { server ->
            val http = createHttpService(HttpTimeouts(connectSeconds = 5, readSeconds = 5))
            val result = http.requestEx(
                method = "PROPFIND",
                url = "http://127.0.0.1:${server.port}/dav/",
                body = "<d:propfind xmlns:d=\"DAV:\"/>",
                contentType = "application/xml",
                headers = mapOf("Depth" to "0"),
                followRedirects = false,
                maxBytes = 1024L,
            )
            assertEquals(207, result.code)
            assertTrue(result.truncated, "超出 maxBytes 应标记 truncated")
            assertEquals(1024, result.bytes.size)
        }
    }
}
