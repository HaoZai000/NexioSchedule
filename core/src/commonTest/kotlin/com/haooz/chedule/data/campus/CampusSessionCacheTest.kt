package com.haooz.chedule.data.campus

import com.haooz.chedule.data.platform.HttpResult
import com.haooz.chedule.data.platform.HttpService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest

/** 引擎层内存会话缓存（复用/过期/失效重登/单飞并发）与记录分页的通用单测。 */
class CampusSessionCacheTest {

    private data class FakeRequest(
        val method: String,
        val url: String,
        val headers: Map<String, String>,
        val body: String?,
    )

    private class SessionFakeHttp(
        private val handler: suspend (method: String, url: String, headers: Map<String, String>, body: String?) -> HttpResult,
    ) : HttpService {
        val requests = mutableListOf<FakeRequest>()

        override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult =
            respond("GET", url, headers, null)

        override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult =
            respond("POST", url, headers, body)

        override suspend fun request(
            method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>,
        ): HttpResult = respond(method, url, headers, body)

        override suspend fun requestEx(
            method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>,
            followRedirects: Boolean,
            maxBytes: Long,
        ): HttpResult = respond(method, url, headers, body)

        private suspend fun respond(method: String, url: String, headers: Map<String, String>, body: String?): HttpResult {
            requests += FakeRequest(method, url, headers, body)
            return handler(method, url, headers, body)
        }
    }

    private fun packJson(
        id: String,
        ttlMinutes: Int = 15,
        sessionExpired: String? = null,
        pageSize: Int = 100,
    ): String {
        val sessionExpiredJson = if (sessionExpired == null) "" else
            """"sessionExpired":"${sessionExpired.replace("\\", "\\\\").replace("\"", "\\\"")}","""
        return """
        {"protocol_version":2,"id":"$id","name":{"zh-CN":"会话测试","en":"Session Test"},"version":"1.0.0",
         "maintainer":"Nexio",
         "fields":[
           {"key":"baseUrl","kind":"url","label":{"zh-CN":"地址"}},
           {"key":"username","label":{"zh-CN":"账号"}},
           {"key":"password","kind":"secret","label":{"zh-CN":"密码"}}
         ],
         "login":{
           "attempts":1,
           "steps":[
             {"request":{"method":"GET","url":"trim(baseUrl) + \"/login\""},"check":"true",
              "outputs":[["token","pick(body, ['token'])"]]}
           ],
           "success":"pick(body, ['token']) == 'T'",
           $sessionExpiredJson
           "sessionTtlMinutes":$ttlMinutes,
           "error":"登录失败"
         },
         "prepare":[
           {"request":{"method":"GET","url":"trim(baseUrl) + \"/prep\""},"check":"contains(body, 'ready')","error":"准备失败"}
         ],
         "capabilities":[
           {"id":"grades","kind":"records","title":{"zh-CN":"成绩"},"action":{"zh-CN":"查询"},
            "request":{"method":"POST","url":"trim(baseUrl) + \"/grades\"",
              "headers":{"X-Token":"token"},
              "body":{"page":"str(page)","pageSize":"str(pageSize)"}},
            "pagination":{"size":$pageSize,"total":"int(pick(body, ['totalResult']))","maxPages":10},
            "rows":"largestRows(body)","rowTitle":"pick(row, ['kcmc'])",
            "columns":[{"label":{"zh-CN":"成绩"},"expr":"pick(row, ['cj'])","key":"score"}]},
           {"id":"exams","kind":"records","title":{"zh-CN":"考试"},"action":{"zh-CN":"查询"},
            "request":{"method":"GET","url":"trim(baseUrl) + \"/exams\"","headers":{"X-Token":"token"}},
            "rows":"largestRows(body)","rowTitle":"pick(row, ['ksmc'])",
            "columns":[{"label":{"zh-CN":"时间"},"expr":"pick(row, ['kssj'])","key":"time"}]}
         ]}
        """.trimIndent()
    }

    private val creds = mapOf(
        "baseUrl" to "https://pack.test",
        "username" to "u-test",
        "password" to "p-test",
    )

    private fun json(text: String) = text.encodeToByteArray()

    private fun redirectPack(): CampusPack {
        val pack = CampusPackParser.parseSpec(packJson("login_redirect"))
        val login = requireNotNull(pack.login)
        val step = login.steps.single()
        val request = step.request.copy(
            method = "POST",
            body = listOf("form" to CampusExpr.parse("'example'")),
            headers = listOf("X-Login" to CampusExpr.parse("'initial'")),
        )
        return pack.copy(login = login.copy(steps = listOf(step.copy(request = request))), prepare = emptyList())
    }

    @Test
    fun loginRedirectToPeerSendsOnlySharedDomainCookies() = runTest {
        val http = SessionFakeHttp { _, url, _, _ ->
            when (url) {
                "https://vpn.school.edu.cn/login" -> HttpResult(
                    302, byteArrayOf(), location = "https://jw.school.edu.cn:443/app/",
                    setCookies = listOf("local=one; Path=/", "vpn=two; Domain=.school.edu.cn; Secure; Path=/"),
                )
                "https://jw.school.edu.cn:443/app/" -> HttpResult(200, json("""{"token":"T"}"""))
                else -> error("Unexpected redirect: $url")
            }
        }
        val values = creds + ("baseUrl" to "https://vpn.school.edu.cn")
        CampusPackRuntime(http, CampusSessionCache()).testLogin(redirectPack(), values)
        val next = http.requests.last()
        assertEquals("GET", next.method)
        assertEquals(null, next.body)
        assertEquals(mapOf("Cookie" to "vpn=two"), next.headers)
    }

    @Test
    fun loginKeepsHttpsForSameHostHttpLocation() = runTest {
        val http = SessionFakeHttp { _, url, _, _ ->
            when (url) {
                "https://pack.test/login" -> HttpResult(
                    302, byteArrayOf(), location = "http://pack.test/login?next=%2Fhome",
                    setCookies = listOf("SESSION=example; Secure; Path=/"),
                )
                "https://pack.test/login?next=%2Fhome" ->
                    HttpResult(303, byteArrayOf(), location = "HTTP://PACK.TEST:80/home")
                "https://pack.test/home" -> HttpResult(200, json("""{"token":"T"}"""))
                else -> error("Unexpected redirect: $url")
            }
        }
        CampusPackRuntime(http, CampusSessionCache()).testLogin(redirectPack(), creds)
        assertEquals(listOf("POST", "GET", "GET"), http.requests.map { it.method })
        assertEquals("form=example", http.requests.first().body)
        for (request in http.requests.drop(1)) {
            assertEquals(null, request.body)
            assertEquals(mapOf("Cookie" to "SESSION=example"), request.headers)
        }
    }

    @Test
    fun loginRejectsUnsafeHttpLocationsBeforeSendingAnotherRequest() = runTest {
        val pack = redirectPack()
        for ((code, location) in listOf(
            302 to "http://pack.test.other.test/home",
            302 to "http://pack.test:8080/home",
            302 to "http://pack.test:443/home",
            307 to "http://pack.test/home",
            308 to "http://pack.test/home",
        )) {
            val http = SessionFakeHttp { _, _, _, _ -> HttpResult(code, byteArrayOf(), location = location) }
            val error = assertFailsWith<IllegalStateException> {
                CampusPackRuntime(http, CampusSessionCache()).testLogin(pack, creds)
            }
            assertEquals("拒绝降级重定向", error.message)
            assertEquals(1, http.requests.size)
        }
        val http = SessionFakeHttp { _, _, _, _ -> HttpResult(301, byteArrayOf(), location = "http://pack.test/") }
        assertFailsWith<IllegalStateException> {
            CampusPackRuntime(http, CampusSessionCache()).testLogin(pack, creds + ("baseUrl" to "https://pack.test:8443"))
        }
        assertEquals(1, http.requests.size)
    }

    @Test
    fun sessionCacheReusesLoginAcrossCapabilitiesAndRuntimeInstances() = runTest {
        val pack = CampusPackParser.parseSpec(packJson("cache_reuse"))
        val grades = pack.recordsCapabilities().first { it.id == "grades" }
        val exams = pack.recordsCapabilities().first { it.id == "exams" }
        var loginCalls = 0
        var prepCalls = 0
        val http = SessionFakeHttp { _, url, headers, body ->
            when {
                url.endsWith("/login") -> {
                    loginCalls++
                    HttpResult(
                        200, json("""{"token":"T"}"""),
                        setCookies = listOf("SESSION=s$loginCalls; Path=/"),
                        finalUrl = url,
                    )
                }
                url.endsWith("/prep") -> {
                    prepCalls++
                    assertTrue(headers["Cookie"].orEmpty().contains("SESSION=s1"), "预请求应带上缓存会话的 Cookie：${headers["Cookie"]}")
                    HttpResult(200, json("ready"), finalUrl = url)
                }
                url.endsWith("/grades") -> {
                    assertEquals("T", headers["X-Token"], "缓存会话应恢复登录步骤的输出变量")
                    assertTrue(headers["Cookie"].orEmpty().contains("SESSION=s1"), headers["Cookie"].orEmpty())
                    assertTrue(body.orEmpty().contains("page=1"), body.orEmpty())
                    HttpResult(200, json("""{"totalResult":1,"items":[{"kcmc":"操作系统","cj":"92"}]}"""), finalUrl = url)
                }
                url.endsWith("/exams") -> {
                    assertEquals("T", headers["X-Token"])
                    assertTrue(headers["Cookie"].orEmpty().contains("SESSION=s1"), headers["Cookie"].orEmpty())
                    HttpResult(200, json("""{"items":[{"ksmc":"期末考试","kssj":"2026-01-05 08:00"}]}"""), finalUrl = url)
                }
                else -> HttpResult(404, ByteArray(0))
            }
        }
        val cache = CampusSessionCache()
        val runtime1 = CampusPackRuntime(http, sessionCache = cache)
        assertEquals(1, runtime1.loadRecords(pack, grades, creds).size)
        assertEquals(1, loginCalls)

        // 重新创建 runtime（等同界面里每次能力调用 new CampusPackRuntime()），仍复用同一内存会话
        val runtime2 = CampusPackRuntime(http, sessionCache = cache)
        assertEquals(1, runtime2.loadRecords(pack, grades, creds).size)
        assertEquals(1, runtime2.loadRecords(pack, exams, creds).size)
        assertEquals(1, loginCalls, "同一凭据的多个能力调用/多个 runtime 只应登录一次")
        assertEquals(3, prepCalls, "复用会话时预请求仍每次执行")
        assertEquals(1, http.requests.count { it.url.endsWith("/login") })
    }

    @Test
    fun sessionCacheExpiresAfterTtlAndLogsInAgain() = runTest {
        val pack = CampusPackParser.parseSpec(packJson("cache_expiry", ttlMinutes = 10))
        val grades = pack.recordsCapabilities().first { it.id == "grades" }
        var now = 5_000_000L
        var loginCalls = 0
        val http = SessionFakeHttp { _, url, headers, _ ->
            when {
                url.endsWith("/login") -> {
                    loginCalls++
                    HttpResult(
                        200, json("""{"token":"T"}"""),
                        setCookies = listOf("SESSION=s$loginCalls; Path=/"),
                        finalUrl = url,
                    )
                }
                url.endsWith("/prep") -> HttpResult(200, json("ready"), finalUrl = url)
                url.endsWith("/grades") -> {
                    val cookie = headers["Cookie"].orEmpty()
                    assertTrue(cookie.contains("SESSION=s$loginCalls"), "当前请求应使用最新会话：$cookie vs s$loginCalls")
                    HttpResult(200, json("""{"totalResult":1,"items":[{"kcmc":"A","cj":"90"}]}"""), finalUrl = url)
                }
                else -> HttpResult(404, ByteArray(0))
            }
        }
        val cache = CampusSessionCache()
        val runtime = CampusPackRuntime(http, sessionCache = cache, nowMillis = { now })
        assertEquals(1, runtime.loadRecords(pack, grades, creds).size)
        assertEquals(1, loginCalls)

        // 10 分钟 TTL 未到期：继续复用
        now += 10 * 60_000L - 1
        assertEquals(1, runtime.loadRecords(pack, grades, creds).size)
        assertEquals(1, loginCalls)

        // 到期后自动重新登录并换用新 Cookie
        now += 1
        assertEquals(1, runtime.loadRecords(pack, grades, creds).size)
        assertEquals(2, loginCalls, "缓存过期后应重新登录一次")
        val lastGrades = http.requests.last { it.url.endsWith("/grades") }
        assertTrue(lastGrades.headers["Cookie"].orEmpty().contains("SESSION=s2"), lastGrades.headers["Cookie"].orEmpty())
    }

    @Test
    fun sessionExpiredBy401OrLoginRedirectInvalidatesCacheAndRetriesOnce() = runTest {
        val pack = CampusPackParser.parseSpec(
            packJson(
                "cache_invalidate",
                sessionExpired = "httpStatus == 401 || contains(finalUrl, 'login_slogin')",
            )
        )
        val grades = pack.recordsCapabilities().first { it.id == "grades" }
        val exams = pack.recordsCapabilities().first { it.id == "exams" }
        var loginCalls = 0
        var validSession = ""
        var forceExpired = false
        val http = SessionFakeHttp { _, url, headers, _ ->
            val cookie = headers["Cookie"].orEmpty()
            when {
                url.endsWith("/login") -> {
                    loginCalls++
                    validSession = "SESSION=s$loginCalls"
                    HttpResult(200, json("""{"token":"T"}"""), setCookies = listOf("$validSession; Path=/"), finalUrl = url)
                }
                url.endsWith("/prep") -> HttpResult(200, json("ready"), finalUrl = url)
                url.endsWith("/grades") -> {
                    if (forceExpired || !cookie.contains(validSession)) {
                        HttpResult(401, json("expired"), finalUrl = url)
                    } else {
                        HttpResult(200, json("""{"totalResult":1,"items":[{"kcmc":"A","cj":"90"}]}"""), finalUrl = url)
                    }
                }
                url.endsWith("/exams") -> {
                    if (!cookie.contains(validSession)) {
                        // 模拟平台自动跟随重定向后的登录页（200 + 最终 URL 指向 login_slogin）
                        HttpResult(200, json("<html>login</html>"), finalUrl = "https://pack.test/login_slogin.html")
                    } else {
                        HttpResult(200, json("""{"items":[{"ksmc":"期末","kssj":"2026-01-05"}]}"""), finalUrl = url)
                    }
                }
                else -> HttpResult(404, ByteArray(0))
            }
        }
        val cache = CampusSessionCache()
        val runtime = CampusPackRuntime(http, sessionCache = cache)
        assertEquals(1, runtime.loadRecords(pack, grades, creds).size)
        assertEquals(1, loginCalls)

        // 服务端让缓存会话失效 → 成绩请求 401 → 清缓存、重新登录一次并重试成功
        validSession = "SESSION=s2"
        val gradesCountBefore = http.requests.count { it.url.endsWith("/grades") }
        val gradesRetried = runtime.loadRecords(pack, grades, creds)
        assertEquals(1, gradesRetried.size)
        assertEquals(2, loginCalls, "401 失效后应重新登录一次")
        assertEquals(gradesCountBefore + 2, http.requests.count { it.url.endsWith("/grades") }, "首次 401 + 重登后重试")

        // 登录页重定向失效 → 同样清缓存重登一次并重试成功
        validSession = "SESSION=s3"
        val examsRetried = runtime.loadRecords(pack, exams, creds)
        assertEquals(1, examsRetried.size)
        assertEquals(3, loginCalls, "被重定向回登录页后应重新登录一次")
        assertEquals(2, http.requests.count { it.url.endsWith("/exams") })

        // 重登后仍失效：只重试一次，不无限循环
        val before = loginCalls
        val gradesCountBeforeFail = http.requests.count { it.url.endsWith("/grades") }
        validSession = "SESSION=never"
        forceExpired = true
        assertFailsWith<IllegalStateException> {
            runtime.loadRecords(pack, grades, creds)
        }
        assertEquals(before + 1, loginCalls, "最多重新登录一次即停止重试")
        assertEquals(gradesCountBeforeFail + 2, http.requests.count { it.url.endsWith("/grades") }, "失败后只额外请求两次（原始 + 重登后重试一次）")
    }

    @Test
    fun sessionCacheSingleFlightPreventsConcurrentDuplicateLogins() = runTest {
        val pack = CampusPackParser.parseSpec(packJson("cache_singleflight"))
        val grades = pack.recordsCapabilities().first { it.id == "grades" }
        val exams = pack.recordsCapabilities().first { it.id == "exams" }
        var loginCalls = 0
        val http = SessionFakeHttp { _, url, headers, _ ->
            when {
                url.endsWith("/login") -> {
                    loginCalls++
                    delay(100) // 让并发协程在登录期间挂起，验证单飞互斥
                    HttpResult(200, json("""{"token":"T"}"""), setCookies = listOf("SESSION=s1; Path=/"), finalUrl = url)
                }
                url.endsWith("/prep") -> {
                    assertTrue(headers["Cookie"].orEmpty().contains("SESSION=s1"), headers["Cookie"].orEmpty())
                    HttpResult(200, json("ready"), finalUrl = url)
                }
                url.endsWith("/grades") -> HttpResult(200, json("""{"totalResult":1,"items":[{"kcmc":"A","cj":"90"}]}"""), finalUrl = url)
                url.endsWith("/exams") -> HttpResult(200, json("""{"items":[{"ksmc":"期末","kssj":"2026-01-05"}]}"""), finalUrl = url)
                else -> HttpResult(404, ByteArray(0))
            }
        }
        val cache = CampusSessionCache()
        val results = listOf(
            async { CampusPackRuntime(http, sessionCache = cache).loadRecords(pack, grades, creds) },
            async { CampusPackRuntime(http, sessionCache = cache).loadRecords(pack, exams, creds) },
            async { CampusPackRuntime(http, sessionCache = cache).loadRecords(pack, grades, creds) },
        ).awaitAll()
        assertTrue(results.all { it.size == 1 })
        assertEquals(1, loginCalls, "并发调用同一账号只应触发一次登录")
    }

    @Test
    fun recordsPaginationMergesPagesAndStopsAtTotalResult() = runTest {
        val pack = CampusPackParser.parseSpec(packJson("cache_paging", pageSize = 2))
        val grades = pack.recordsCapabilities().first { it.id == "grades" }
        val requested = mutableListOf<String>()
        val http = SessionFakeHttp { _, url, _, body ->
            when {
                url.endsWith("/login") -> HttpResult(200, json("""{"token":"T"}"""), setCookies = listOf("SESSION=s1; Path=/"), finalUrl = url)
                url.endsWith("/prep") -> HttpResult(200, json("ready"), finalUrl = url)
                url.endsWith("/grades") -> {
                    val page = Regex("(?:^|&)page=(\\d+)").find(body.orEmpty())?.groupValues?.get(1).orEmpty()
                    val size = Regex("(?:^|&)pageSize=(\\d+)").find(body.orEmpty())?.groupValues?.get(1).orEmpty()
                    requested += "$page/$size"
                    when (page) {
                        "1" -> HttpResult(200, json("""{"totalResult":5,"items":[{"kcmc":"A","cj":"90"},{"kcmc":"B","cj":"80"}]}"""), finalUrl = url)
                        "2" -> HttpResult(200, json("""{"totalResult":5,"items":[{"kcmc":"C","cj":"85"},{"kcmc":"D","cj":"70"}]}"""), finalUrl = url)
                        "3" -> HttpResult(200, json("""{"totalResult":5,"items":[{"kcmc":"E","cj":"60"}]}"""), finalUrl = url)
                        else -> HttpResult(200, json("""{"totalResult":5,"items":[]}"""), finalUrl = url)
                    }
                }
                else -> HttpResult(404, ByteArray(0))
            }
        }
        val runtime = CampusPackRuntime(http, sessionCache = CampusSessionCache())
        val records = runtime.loadRecords(pack, grades, creds)
        assertEquals(listOf("A", "B", "C", "D", "E"), records.map { it.title })
        assertEquals(listOf("1/2", "2/2", "3/2"), requested, "应按 totalResult 逐页取完并在达到总数后停止")
        assertEquals(listOf("90", "80", "85", "70", "60"), records.map { it.value("score") })
    }
}
