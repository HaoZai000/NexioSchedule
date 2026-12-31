package com.haooz.chedule.data.campus

import com.haooz.chedule.data.util.parseJsonObject
import com.haooz.chedule.data.platform.HttpResult
import com.haooz.chedule.data.platform.HttpService
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Before
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import com.haooz.chedule.data.InMemoryAppFile
import com.haooz.chedule.data.platform.AppFiles
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest

/** 逐个加载真实云端通用包，用代表性教务响应做端到端验收（需设置环境变量 CAMPUS_PACKS_DIR）。 */
class CampusPacksAcceptanceTest {
    private val packsDir: File? = System.getenv("CAMPUS_PACKS_DIR")?.let(::File)
    private val catalogue by lazy { CampusPackParser.parseCatalogue(File(packsDir, "index.json").readText()) }

    @Before
    fun requirePackRepository() {
        assumeTrue("CAMPUS_PACKS_DIR not set", packsDir != null)
        val root = checkNotNull(packsDir)
        check(root.resolve("index.json").isFile && root.resolve("packs").isDirectory)
    }

    private fun pack(id: String): CampusPack {
        val dir = packsDir ?: error("CAMPUS_PACKS_DIR not set")
        return CampusPackParser.parsePack(File(dir, "packs/$id/standard.json").readText()) { catalogue }
    }

    private fun credentials(pack: CampusPack, draft: Map<String, String>): Map<String, String> =
        CampusPackStore.resolve(pack, emptyMap(), draft)

    private data class Req(val method: String, val url: String, val body: String?, val headers: Map<String, String>)

    private class FakeHttp(private val handler: (Req) -> String) : HttpService {
        /** 可选：覆盖 requestEx（手动重定向逐跳请求），返回 null 时退回 [handler]。 */
        var exHandler: ((Req) -> HttpResult?)? = null
        val requests = mutableListOf<Req>()
        private fun respond(r: Req): HttpResult {
            synchronized(requests) { requests += r }
            exHandler?.invoke(r)?.let { return it }
            val out = handler(r)
            return if (out == "404") HttpResult(404, ByteArray(0), finalUrl = r.url)
            else HttpResult(200, out.encodeToByteArray(), finalUrl = r.url)
        }
        override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long) =
            respond(Req("GET", url, null, headers))
        override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>) =
            respond(Req("POST", url, body, headers))
        override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>) =
            respond(Req(method, url, body, headers))
        override suspend fun requestEx(
            method: String,
            url: String,
            body: String?,
            contentType: String?,
            headers: Map<String, String>,
            followRedirects: Boolean,
            maxBytes: Long,
        ): HttpResult = respond(Req(method, url, body, headers))
    }

    @Test
    fun xmnyReadsStudentAndCampusFromPageAndOnlyFallsBackForValidEmptyLists() = runTest {
        val pack = pack("xmny")
        val values = credentials(pack, mapOf("cookie" to "dummy=fixture"))
        val root = "https://fjnu.jw.chaoxing.com/admin"
        val term = com.haooz.chedule.data.model.CampusTerm.of(com.haooz.chedule.data.util.todayLocalDate())
        val current = "${term.startYear}-${term.startYear + 1}-${term.number}"
        val attempts = mutableListOf<String>()
        var empty = true
        val http = FakeHttp { req ->
            assertTrue(req.url.startsWith("$root/"))
            assertEquals("dummy=fixture", req.headers["Cookie"])
            when {
                req.url == "$root/xsd/pkgl/xskb/queryKbForXsd" ->
                    """<input id="xhid" value="A+B/="><input id="xqdm" value="C&8">"""
                req.url.endsWith("/getCurrentXnxq") -> """{"ret":0,"data":"$current"}"""
                "/api/getZclistByXnxq?" in req.url -> {
                    assertTrue("xqid=C%268" in req.url)
                    """{"data":{"zclist":[{"minrq":"2026-09-07"},{}],"jcsjszList":[{"jc":"1","kssj":"8:00","jssj":"08:45"}]}}"""
                }
                "/getKspc?" in req.url -> """{"rows":[{"id":"B1"}]}"""
                "/xsd/pkgl/xskb/sdpkkbList?" in req.url -> {
                    assertTrue("&xhid=A%2BB%2F%3D&xqdm=C%268&" in req.url)
                    attempts += req.url.substringAfter("xnxq=").substringBefore('&')
                    if (empty) {
                        empty = false
                        """{"ret":0,"data":[]}"""
                    } else """{"data":[{"kcmc":"数学","xingqi":"2","djc":"1","zcstr":"1-2周"},
                        {"kcmc":"数学","xingqi":"2","djc":"2","zcstr":"1-2周"}]}"""
                }
                "/xsdQueryXscjList?" in req.url ->
                    """{"ret":0,"total":1,"data":[{"kcmc":"数学","zhcj":"88","xf":"3"}]}"""
                "/ajaxXsksList?" in req.url -> {
                    assertTrue("pcid=B1" in req.body.orEmpty())
                    """{"ret":0,"total":1,"data":[{"kcmc":"数学","kssj":"2027-01-06 09:00-11:00","jsmc":"A101"}]}"""
                }
                else -> error("Unexpected request")
            }
        }
        val runtime = CampusPackRuntime(http)
        runtime.testLogin(pack, values)
        val (courses, result) = runtime.syncTimetable(pack, values)
        assertEquals(listOf(current, result.term), attempts)
        assertTrue(result.term != current)
        assertEquals(2, courses.single().endSection)
        assertEquals(listOf(1, 2), courses.single().selectedWeeks)
        assertEquals("2026-09-07", result.startDate)
        assertEquals(1, result.timeSlots.size)
        val grades = runtime.loadRecords(pack, pack.capability("grades") as CampusRecordsSpec, values)
        assertEquals(3.0, CampusCredits.summarize(grades).earned)
        val exams = runtime.loadRecords(pack, pack.capability("exams") as CampusRecordsSpec, values)
        assertEquals("A101", CampusExamSync.toAgendaItems(pack.id, exams).single().location)
        for (code in listOf(400, 200)) {
            var count = 0
            http.exHandler = { r ->
                if ("sdpkkbList" !in r.url) null else {
                    count++
                    HttpResult(code, """{"ret":1,"data":[]}""".encodeToByteArray(), finalUrl = r.url)
                }
            }
            val error = assertFailsWith<IllegalStateException> { runtime.syncTimetable(pack, values) }
            if (code == 400) assertTrue("400" in error.message.orEmpty())
            assertEquals(1, count)
        }
    }

    @Test
    fun nucUsesSchoolSessionForTimetableGradesAndExams() = runTest {
        val pack = pack("nuc")
        val creds = credentials(pack, mapOf("cookie" to "dummy=fixture"))
        val root = "https://zhjw.nuc.edu.cn/jwglxt/"
        assertEquals(root, creds["baseUrl"])
        val http = FakeHttp { r ->
            assertTrue(r.url.startsWith(root))
            assertEquals("dummy=fixture", r.headers["Cookie"])
            when {
                "cxXskbcxIndex" in r.url ->
                    """<select id="xnm"><option value="2026"></option></select>
                       <select id="xqm"><option value="3"></option><option value="12"></option></select>"""
                "cxZcByXnxq" in r.url ->
                    """[{"zs":"1","rq":"2026-09-07"},{"zs":"2"},{"zs":"3"},{"zs":"4"}]"""
                "cxXsgrkb" in r.url ->
                    """{"kbList":[{"kcmc":"物理","xm":"王老师","cdmc":"A101","xqj":"2","jcs":"1-2","zcd":"1-4周(单)"},
                       {"kcmc":"物理","xm":"王老师","cdmc":"A101","xqj":"2","jcs":"3-4","zcd":"1-4周(单)"},
                       {"kcmc":"实验","xqj":"4","jcs":"7-8","zcd":"2,4周"},{"kcmc":"未排课"}]}"""
                "cjcx_cxXsgrcj" in r.url -> {
                    assertTrue("xnm=&xqm=" in r.body.orEmpty())
                    if ("currentPage=1" in r.body.orEmpty()) {
                        """{"totalResult":2,"items":[{"kcmc":"物理","cj":"91","xf":"3","jd":"4.0","xnmmc":"2025-2026","xqmmc":"第二学期"}]}"""
                    } else """{"totalResult":2,"items":[{"kcmc":"实验","cj":"50","xf":"1"}]}"""
                }
                "kscx_cxXsksxxIndex" in r.url ->
                    """{"items":[{"kcmc":"物理","ksmc":"期末","kssj":"2027-01-07 09:00-11:00","cdmc":"A101","zwh":"8"}]}"""
                else -> error("Unexpected request")
            }
        }
        val runtime = CampusPackRuntime(http)
        runtime.testLogin(pack, creds)
        val (courses, result) = runtime.syncTimetable(pack, creds)
        assertEquals(2, courses.size)
        assertEquals("2026-09-07", result.startDate)
        assertEquals(4, result.totalWeeks)
        val physics = courses.single { it.name == "物理" }
        assertEquals(listOf(1, 3), physics.selectedWeeks)
        assertEquals(4, physics.endSection)
        assertEquals(listOf(2, 4), courses.single { it.name == "实验" }.selectedWeeks)
        val grades = runtime.loadRecords(pack, pack.capability("grades") as CampusRecordsSpec, creds)
        assertEquals(2, grades.size)
        assertEquals("2025-2026 第二学期", grades.first().fields["term"])
        assertEquals(3.0, CampusCredits.summarize(grades).earned)
        val exams = runtime.loadRecords(pack, pack.capability("exams") as CampusRecordsSpec, creds)
        val item = CampusExamSync.toAgendaItems(pack.id, exams).single()
        assertEquals("2027-01-07", item.date)
        assertEquals("11:00", item.endTime)
        assertEquals("8", item.exam?.seat)
        assertEquals("A101", item.location)
    }

    @Test
    fun nucRejectsExpiredSessionsAndInvalidRecordPages() = runTest {
        val pack = pack("nuc")
        val creds = credentials(pack, mapOf("cookie" to "dummy=expired"))
        val expired = FakeHttp { "<html>企业微信扫码登录</html>" }
        assertFailsWith<IllegalStateException> { CampusPackRuntime(expired).testLogin(pack, creds) }
        assertEquals(1, expired.requests.size)
        val invalid = FakeHttp { r ->
            when {
                "cxXskbcxIndex" in r.url -> """<select id="xnm"><option value="2026"></option></select><select id="xqm"><option value="3"></option></select>"""
                "cxZcByXnxq" in r.url -> """[{"zs":"1","rq":"2026-09-07"}]"""
                else -> """{"error":"expired"}"""
            }
        }
        for (spec in pack.recordsCapabilities()) {
            assertFailsWith<IllegalStateException> { CampusPackRuntime(invalid).loadRecords(pack, spec, creds) }
        }
    }

    @Test
    fun nucFallsBackOnlyAfterValidEmptyResults() = runTest {
        val pack = pack("nuc")
        val creds = credentials(pack, mapOf("cookie" to "dummy=test"))
        val year = java.time.LocalDate.now().year
        val years = (year - 2..year).joinToString("") { "<option value='$it'></option>" }
        val terms = mutableListOf<String>()
        var calendar = """[{"zs":"1","zcrq":"2026-09-07"}]"""
        var timetable = """{"kbList":[]}"""
        val http = FakeHttp { r ->
            when {
                "cxXskbcxIndex" in r.url ->
                    """<select id="xnm">$years</select><select id="xqm"><option value="3"></option><option value="12"></option></select>"""
                "cxZcByXnxq" in r.url -> calendar
                "cxXsgrkb" in r.url -> {
                    terms += r.body.orEmpty()
                    if (terms.size == 3) """{"kbList":[{"kcmc":"实验","xqj":"4","jcs":"1-2","zcd":"1"}]}"""
                    else timetable
                }
                else -> error("Unexpected request")
            }
        }
        val runtime = CampusPackRuntime(http)
        assertEquals("实验", runtime.syncTimetable(pack, creds).first.single().name)
        assertEquals(3, terms.distinct().size)
        terms.clear()
        timetable = """{"kbList":null}"""
        assertFailsWith<IllegalStateException> { runtime.syncTimetable(pack, creds) }
        assertEquals(1, terms.size)
        calendar = """{"error":"expired"}"""
        assertFailsWith<IllegalStateException> { runtime.syncTimetable(pack, creds) }
        assertEquals(1, terms.size)
    }

    @Test
    fun nucOnlyRenewsTheSameSchoolSessionAfterSuccess() = runTest {
        val store = InMemoryKeyValueStore()
        AppStorage.init { store }
        val pack = pack("nuc")
        val initial = credentials(pack, mapOf("cookie" to "dummy=old"))
        CampusPackStore.save(pack.id, initial)
        var generation = "first"
        val http = FakeHttp { r ->
            assertEquals("dummy=$generation", r.headers["Cookie"])
            if ("cxZcByXnxq" in r.url) """[{"zs":"1","rq":"2026-09-07"}]""" else """{"items":[]}"""
        }
        http.exHandler = { r ->
            if ("cxXskbcxIndex" in r.url) {
                val page = """<select id="xnm"><option value="2026"></option></select><select id="xqm"><option value="3"></option></select>"""
                HttpResult(200, page.encodeToByteArray(), setCookies = listOf("dummy=$generation; Path=/; Secure"))
            } else null
        }
        val runtime = CampusPackRuntime(http)
        val validated = runtime.testLogin(pack, initial)
        assertEquals("dummy=first", validated["cookie"])
        CampusPackStore.save(pack.id, validated)
        val source = CampusPackStore.sourceKey(pack.id)
        generation = "second"
        val spec = pack.capability("exams") as CampusRecordsSpec
        assertTrue(runtime.loadRecords(pack, spec, validated).isEmpty())
        assertEquals("dummy=second", CampusPackStore.get(pack.id)["cookie"])
        assertEquals(source, CampusPackStore.sourceKey(pack.id))
        CampusPackStore.renew(pack.id, validated, "dummy=stale")
        assertEquals("dummy=second", CampusPackStore.get(pack.id)["cookie"])
        http.exHandler = { HttpResult(302, byteArrayOf(), location = "https://login.example/") }
        assertFailsWith<IllegalStateException> { runtime.testLogin(pack, validated) }
        assertEquals("dummy=second", CampusPackStore.get(pack.id)["cookie"])
        assertFailsWith<IllegalArgumentException> {
            runtime.testLogin(pack, initial + ("baseUrl" to "https://other.example/"))
        }
        CampusPackStore.clear(pack.id)
        CampusPackStore.renew(pack.id, validated + ("cookie" to "dummy=second"), "dummy=late")
        assertTrue(CampusPackStore.get(pack.id).isEmpty())
    }

    @Test
    fun nucPortalIsSeparateFromTheAcademicSession() = runTest {
        val pack = pack("nuc")
        val portal = assertNotNull(pack.webLogin)
        assertEquals("https://xmh.nuc.edu.cn/", portal.entry)
        assertEquals("https://zhjw.nuc.edu.cn/jwglxt/", portal.target)
        val json = File(packsDir, "packs/nuc/standard.json").readText()
        for (invalid in listOf("http://xmh.nuc.edu.cn/", "https://xmh.nuc.edu.cn.example.org/",
            "https://xmh.nuc.edu.cn/?redirect=external", "https://xmh.nuc.edu.cn/../")) {
            assertFailsWith<IllegalArgumentException> { CampusPackParser.parsePack(json.replace(portal.entry, invalid)) }
        }
        for (path in listOf("../other", "%2e%2e/other", "/../other", "x\\..\\other")) {
            assertTrue(!portal.accepts(portal.target + path))
        }
        val http = FakeHttp { r ->
            assertTrue(r.url.startsWith("https://zhjw.nuc.edu.cn/jwglxt/kbcx/xskbcx_cxXskbcxIndex"))
            """<select id="xnm"><option value="2026"></option></select><select id="xqm"><option value="3"></option></select>"""
        }
        val creds = credentials(pack, mapOf("cookie" to "dummy=valid"))
        assertEquals(creds, CampusPackRuntime(http).testLogin(pack, creds))
        assertEquals(1, http.requests.size)
    }

    @Test
    fun sharedClassroomsUseStandardAuthenticationAndExplicitDate() = runTest {
        val standard = pack("qiangzhi")
        val extension = CampusExtension.parse(standard, checkNotNull(packsDir).resolve("packs/qiangzhi/extension.json").readText()).profiles.getValue("academic")
        assertTrue(extension.shared && !extension.needsSetup)
        val http = FakeHttp { req ->
            when {
                "method=authUser" in req.url -> """{"flag":"1","token":"TK"}"""
                "method=getCurrentTime" in req.url -> """{"xnxqh":"2025-2026-1","zc":"2"}"""
                "method=getKxJscx" in req.url -> {
                    assertEquals("TK", req.headers["token"])
                    assertTrue("time=2026-02-01" in req.url)
                    """[{"jsmc":"A101","yxzws":"45"}]"""
                }
                else -> "404"
            }
        }
        val creds = credentials(standard, mapOf("baseUrl" to "https://example.invalid/app.do",
            "xh" to "demo", "pwd" to "example", "weeks" to "2"))
        val rows = CampusPackRuntime(http).loadRecords(extension.pack, extension.pack.recordsCapabilities().single(),
            creds, mapOf("date" to "2026-02-01"))
        assertEquals("A101", rows.single().title)
        assertEquals("45", rows.single().fields["capacity"])
    }

    @Test
    fun schoolAppLinksHaveNoCredentialsOrSubmission() {
        val base = pack("zfsoft")
        val json = """{"id":"zfsoft","protocol_version":2,"version":"1.0.0","capabilities":[
            {"kind":"app","id":"classrooms","title":"教室","appName":"示例校园",
            "packageName":"org.example.campus","guide":"选择教室"}]}"""
        val ext = CampusExtension.parse(base, json)
        assertTrue(ext.profiles.isEmpty())
        assertEquals(listOf("classrooms"), ext.actions.map { it.id })
        assertTrue(ext.actions.all { it.app?.packageName == "org.example.campus" })
        assertTrue(ext.actions.all { it.app?.webAlternative == null })
        val withWeb = json.replaceFirst(
            "\"guide\":",
            """"webAlternative":"https://example.invalid/help","webTitle":"帮助","guide":""",
        )
        assertEquals("https://example.invalid/help", CampusExtension.parse(base, withWeb).actions.first().app?.webAlternative)
        assertFailsWith<IllegalArgumentException> {
            CampusExtension.parse(base, json.replace("org.example.campus", "intent://example"))
        }
        assertFailsWith<IllegalArgumentException> {
            CampusExtension.parse(base, withWeb.replace("/help", "/help?auth=example"))
        }
    }

    @Test
    fun guptPortalLoginReachesAcademicServiceWithoutOpeningAnotherWindow() = runTest {
        val pack = pack("gupt")
        val values = credentials(pack, mapOf("cookie" to "Adust-Token=fixture; Token-Type=demo", "xh" to "sample"))
        val http = FakeHttp { r ->
            assertEquals("route=a; JSESSIONID=demo", r.headers["Cookie"])
            when {
                r.url.endsWith("/jwglxt/home") -> "ok"
                r.url.contains("Index.html") -> "xnm xqm"
                r.url.contains("cxZcByXnxq") -> """[{"zs":1,"rq":"2026-09-01"}]"""
                else -> error("Unexpected academic request")
            }
        }
        http.exHandler = { r ->
            if ("/oauth/authorize?" !in r.url) null else {
                assertTrue(r.url.endsWith("access_token=fixture"))
                HttpResult(302, byteArrayOf(), finalUrl = r.url, location = "/jwglxt/home",
                    setCookies = listOf("route=a; Path=/jwglxt", "JSESSIONID=demo; Path=/jwglxt"))
            }
        }
        CampusPackRuntime(http, CampusSessionCache()).testLogin(pack, values)
        assertEquals(4, http.requests.size)
    }

    @Test
    fun independentRoomAndUtilityServices() = runTest {
        val standard = pack("fafu")
        // 包仓库的 example_u 只覆盖混合认证，独立水费服务在此保留最小合成样例。
        val json = """
            {"protocol_version":2,"id":"fafu","version":"1.0.0",
             "authProfiles":{"living":{"mode":"independent",
               "fields":[{"key":"room","label":"房间号"},{"key":"access","kind":"secret","label":"凭证"}],
               "prepare":[{"request":{"url":"'https://living.example.invalid/profile'",
                  "headers":{"Authorization":"'Bearer ' + access"}},"check":"body['ok'] == true"}]}},
             "capabilities":[
               {"id":"water","kind":"records","title":"水费","auth":"living",
                "request":{"url":"'https://living.example.invalid/water?room=' + room",
                   "headers":{"Authorization":"'Bearer ' + access"}},
                "rows":"body['items']","rowTitle":"row['room']",
                "columns":[{"key":"balance","label":"余额","expr":"row['balance']"}]},
               {"id":"electricity","kind":"web","title":"电费","url":"https://living.example.invalid/electricity"}]}
        """.trimIndent()
        val service = CampusExtension.parse(standard, json)
        val ext = service.profiles.getValue("living")
        assertTrue(!ext.shared && ext.needsSetup)
        val creds = ext.credentials(mapOf("room" to "101", "access" to "test"))
        assertEquals(setOf("room", "access"), creds.keys)
        val http = FakeHttp { req ->
            assertTrue(req.url.startsWith("https://living.example.invalid/"))
            when {
                req.url.endsWith("/profile") -> """{"ok":true,"account":"A"}"""
                "/water?" in req.url -> """{"ok":true,"items":[{"room":"101","balance":"5.20"}]}"""
                else -> "404"
            }
        }
        val runtime = CampusPackRuntime(http)
        runtime.testLogin(ext.pack, creds)
        assertEquals(1, http.requests.size)
        val water = ext.pack.recordsCapabilities().single { it.id == "water" }
        assertEquals("5.20", runtime.loadRecords(ext.pack, water, creds).single().fields["balance"])
        assertEquals("Bearer test", http.requests.last().headers["Authorization"])
        assertEquals("https://living.example.invalid/electricity", service.actions.single { it.id == "electricity" }.url)
        val web = """{"protocol_version":2,"id":"fafu","version":"1.0.0","capabilities":[
            {"kind":"web","id":"classrooms","title":"空教室查询","url":"https://example.invalid/rooms"}]}"""
        assertEquals("https://example.invalid/rooms", CampusExtension.parse(standard, web).actions.single().url)
        assertFailsWith<IllegalArgumentException> { CampusExtension.parse(standard, web.replace("https:", "http:")) }
        assertFailsWith<IllegalArgumentException> { CampusExtension.parse(standard, web.replace("classrooms", "unsupported")) }
        assertFailsWith<IllegalArgumentException> { CampusExtension.parse(standard, web.replace("web", "submit")) }
    }

    @Test
    fun mixedProfilesUseOnlyTheSelectedIdentity() = runTest {
        AppStorage.init { InMemoryKeyValueStore() }
        val base = pack("swu").copy(id = "example_u", prepare = emptyList())
        val json = checkNotNull(packsDir).resolve("examples/example_u/extension.json").readText()
        val ext = CampusExtension.parse(base, json)
        val school = assertNotNull(ext.profileFor("classrooms"))
        val living = assertNotNull(ext.profileFor("electricity"))
        CampusPackStore.save(base.id, mapOf("cookie" to "school"))
        assertEquals(emptyMap(), school.saved())
        assertNull(living.saved())
        assertEquals(setOf("cookie"), school.credentials(emptyMap()).keys)
        assertFailsWith<IllegalArgumentException> { living.credentials(mapOf("cookie" to "other")) }
        val http = FakeHttp { req ->
            when {
                "/rooms?" in req.url -> {
                    assertNull(req.headers["Authorization"])
                    assertTrue("date=2026-02-01" in req.url)
                    """{"ok":true,"rooms":[{"name":"A101","capacity":45}]}"""
                }
                req.url.endsWith("/profile") -> {
                    assertNull(req.headers["Cookie"])
                    assertEquals("Bearer test", req.headers["Authorization"])
                    """{"ok":true}"""
                }
                "/electricity?" in req.url -> {
                    assertTrue("room=101" in req.url)
                    assertEquals("Bearer test", req.headers["Authorization"])
                    """{"ok":true,"items":[{"balance":"8.20"}]}"""
                }
                else -> error("Unexpected request")
            }
        }
        val runtime = CampusPackRuntime(http)
        val rooms = runtime.loadRecords(school.pack, school.pack.recordsCapabilities().single(),
            school.credentials(emptyMap()), mapOf("date" to "2026-02-01"))
        assertEquals("A101", rooms.single().title)
        assertEquals(1, http.requests.size)
        val values = mapOf("access" to "test")
        runtime.testLogin(living.pack, living.credentials(values))
        living.save(values)
        val saved = assertNotNull(living.saved())
        val bills = runtime.loadRecords(living.pack, living.pack.recordsCapabilities().single(),
            living.credentials(saved), mapOf("room" to "101"))
        assertEquals("8.20", bills.single().fields["balance"])
        assertNull(CampusExtension.parse(base, json.replace("2.0.0", "2.0.1")).profileFor("electricity")?.saved())
        CampusPackStore.save(base.id, mapOf("cookie" to "different"))
        assertNull(living.saved())
        assertTrue(CampusPackStore.get(living.storageId).isEmpty())
        for (broken in listOf(
            json.replace("\"auth\": \"academic\"", "\"auth\": \"missing\""),
            json.replace("\"auth\": \"academic\",", ""),
            json.replace("\"mode\": \"standard\"", "\"mode\": \"standard\", \"prepare\": []"),
            json.replace("\"authProfiles\": {", "\"authProfiles\": {\"unused\":{\"mode\":\"independent\"},"),
            json.replace("\"authProfiles\": {", "\"auth\":\"standard\",\"authProfiles\": {"),
        )) assertFailsWith<IllegalArgumentException> { CampusExtension.parse(base, broken) }
    }

    @Test
    fun independentSessionsStaySeparateEvenWithIdenticalFieldsAndHost() = runTest {
        AppStorage.init { InMemoryKeyValueStore() }
        CampusSessionCache.shared.clear()
        fun profile(name: String) = """{"mode":"independent","fields":[{"key":"access","label":"Access","kind":"secret"}],
            "login":{"steps":[{"request":{"url":"'https://example.invalid/login/$name'"},
            "outputs":[["account","body['account']"]]}],"success":"body['ok'] == true"}}"""
        fun record(id: String, name: String) = """{"kind":"records","id":"$id","auth":"$name","title":"$id",
            "request":{"url":"'https://example.invalid/$id'","headers":{"X-Account":"account"}},
            "rows":"body","rowTitle":"account","columns":[{"expr":"row"}]}"""
        val json = """{"protocol_version":2,"id":"swu","version":"2.0.0",
            "authProfiles":{"school":${profile("school")},"living":${profile("living")}},
            "capabilities":[${record("classrooms", "school")},${record("water", "living")},${record("electricity", "living")}]}"""
        val base = pack("swu")
        val ext = CampusExtension.parse(base, json)
        val academic = assertNotNull(ext.profileFor("classrooms"))
        val living = assertNotNull(ext.profileFor("electricity"))
        assertTrue(living === ext.profileFor("water"))
        val values = mapOf("access" to "same")
        academic.save(values)
        living.save(values)
        var expireLiving = false
        val count = mutableMapOf<String, Int>()
        val http = FakeHttp { error("Unexpected request") }
        http.exHandler = { req ->
            val path = req.url.substringAfterLast('/')
            if ("/login/" in req.url) {
                assertNull(req.headers["Cookie"])
                count[path] = count.getOrElse(path) { 0 } + 1
                HttpResult(200, """{"ok":true,"account":"$path"}""".encodeToByteArray(),
                    setCookies = listOf("sid=$path; Path=/"), finalUrl = req.url)
            } else {
                val group = if (path == "classrooms") "school" else "living"
                assertEquals(group, req.headers["X-Account"])
                assertEquals("sid=$group", req.headers["Cookie"])
                if (group == "living" && expireLiving) {
                    expireLiving = false
                    HttpResult(401, byteArrayOf(), finalUrl = req.url)
                } else HttpResult(200, "[1]".encodeToByteArray(), finalUrl = req.url)
            }
        }
        suspend fun query(id: String): String {
            val group = assertNotNull(ext.profileFor(id))
            val spec = group.pack.recordsCapabilities().single { it.id == id }
            return CampusPackRuntime(http).loadRecords(group.pack, spec,
                group.credentials(assertNotNull(group.saved()))).single().title
        }
        assertEquals(listOf("school", "living", "living"),
            listOf("classrooms", "electricity", "water").map { async { query(it) } }.awaitAll())
        assertEquals(mapOf("school" to 1, "living" to 1), count)
        expireLiving = true
        assertEquals("living", query("water"))
        assertEquals("school", query("classrooms"))
        assertEquals(mapOf("school" to 1, "living" to 2), count)
        living.reset()
        assertNull(living.saved())
        assertEquals(values, academic.saved())
        living.save(values)
        assertEquals("living", query("electricity"))
        assertEquals("school", query("classrooms"))
        assertEquals(mapOf("school" to 1, "living" to 3), count)
        CampusPackStore.clear(base.id)
        assertNull(living.saved())
        assertNull(academic.saved())
    }

    @Test
    fun extraFieldsDoNotCreateASecondSchoolSession() = runTest {
        AppStorage.init { InMemoryKeyValueStore() }
        val base = CampusPackParser.parseSpec("""{
            "id":"sample","protocol_version":2,"version":"1.0.0",
            "fields":[{"key":"name","label":"Name"}],
            "login":{"steps":[{"request":{"url":"'https://example.invalid/login'"}}],"success":"body['ok']"},
            "capabilities":[{"kind":"records","id":"grades","request":{"url":"'https://example.invalid/grades'"},
            "rows":"body","rowTitle":"row","columns":[{"expr":"row"}]}]}""")
        val group = CampusExtension.parse(base, """{
            "id":"sample","protocol_version":2,"version":"2.0.0",
            "authProfiles":{"school":{"mode":"standard","fields":[{"key":"room","label":"Room"}]}},
            "capabilities":[{"kind":"records","id":"water","auth":"school","title":"Water",
            "request":{"url":"'https://example.invalid/water'","body":[["room","room"]]},
            "rows":"body","rowTitle":"row","columns":[{"expr":"row"}]}]}""").profiles.getValue("school")
        val school = mapOf("name" to "demo")
        val extra = mapOf("room" to "A101")
        CampusPackStore.save(base.id, school)
        val http = FakeHttp { if (it.url.endsWith("/login")) """{"ok":true}""" else """["ok"]""" }
        val runtime = CampusPackRuntime(http)
        runtime.testLogin(base, school)
        runtime.testLogin(group.pack, group.credentials(extra))
        group.save(extra)
        assertEquals(extra, group.saved())
        runtime.loadRecords(group.pack, group.pack.recordsCapabilities().single(), group.credentials(extra))
        assertTrue(http.requests.last().url.endsWith("/water?room=A101"))
        group.reset()
        assertEquals(school, CampusPackStore.get(base.id))
        runtime.testLogin(base, school)
        assertEquals(1, http.requests.count { it.url.endsWith("/login") })
        CampusPackStore.clear(base.id)
    }

    @Test
    fun changingSchoolsOrRemovingAnExtensionClearsOnlyItsProfiles() = runTest {
        AppFiles.init(InMemoryAppFile.root())
        AppStorage.init { InMemoryKeyValueStore() }
        val root = checkNotNull(packsDir)
        val http = FakeHttp { req ->
            val path = req.url.removePrefix("https://example.invalid/")
            val file = root.resolve(path)
            if (file.isFile) file.readText() else "404"
        }
        val repo = CampusPackRepository(remotes = listOf("https://example.invalid"), http = http)
        val index = repo.refreshCatalogue()
        val summary = index.packs.single { it.id == "qiangzhi" }
        repo.downloadPack(summary)
        repo.downloadPack(index.packs.single { it.id == "swu" })
        repo.selectPack(summary.id)
        val other = "swu.extension.living"
        val keys = listOf("qiangzhi.extension", "qiangzhi.extension.living", "qiangzhi.extension.water")
        val synthetic = mapOf("fixture" to "demo")
        CampusPackStore.save(summary.id, synthetic)
        CampusPackStore.save(other, synthetic)
        fun seed() = keys.forEach { CampusPackStore.save(it, synthetic) }
        fun checkCleared() {
            keys.forEach { assertTrue(CampusPackStore.get(it).isEmpty()) }
            assertEquals(synthetic, CampusPackStore.get(summary.id))
        }
        seed()
        repo.selectPack("swu")
        checkCleared()
        assertEquals(synthetic, CampusPackStore.get(other))
        repo.selectPack(summary.id)
        seed()
        repo.downloadPack(summary.copy(extension = null, extensionDeclared = false))
        checkCleared()
        seed()
        repo.uninstall(summary.id)
        keys.forEach { assertTrue(CampusPackStore.get(it).isEmpty()) }
    }

    @Test
    fun extensionUpdatesWithoutRedownloadingStandardAndSurvivesInvalidUpdate() = runTest {
        AppFiles.init(InMemoryAppFile.root())
        AppStorage.init { InMemoryKeyValueStore() }
        val dir = checkNotNull(packsDir)
        val index = dir.resolve("index.json").readText()
        val summary = CampusPackParser.parseCatalogue(index).packs.first { it.id == "qiangzhi" }
        val extra = checkNotNull(summary.extension)
        val json = dir.resolve(extra.path).readText()
        var response = "{}"
        val http = FakeHttp { req ->
            when {
                req.url.endsWith("index.json") -> index
                req.url.endsWith(summary.path) -> dir.resolve(summary.path).readText()
                req.url.endsWith(extra.path) -> response
                else -> "404"
            }
        }
        val repo = CampusPackRepository(remotes = listOf("https://example.invalid"), http = http)
        val standard = repo.downloadPack(summary)
        assertNotNull(repo.installedPack(standard.id))
        assertNull(repo.extension(standard))
        response = json
        repo.updateInstalledPack(standard)
        assertEquals(extra.version, repo.extension(standard)?.version)
        assertEquals(1, http.requests.count { it.url.endsWith(summary.path) })
        response = "{}"
        repo.downloadPack(summary.copy(extension = extra.copy(version = "9.0.0")))
        assertEquals(extra.version, repo.extension(standard)?.version)
        repo.downloadPack(summary.copy(extension = null, extensionDeclared = false))
        assertNull(repo.extension(standard))
        assertNotNull(repo.installedPack(standard.id))
        response = json
        repo.downloadPack(summary)
        assertEquals(extra.version, repo.extension(standard)?.version)
        repo.uninstall(standard.id)
        assertNull(repo.extension(standard))
    }

    @Test
    fun allPacksParseAndDeclareNewOptionalSemantics() {
        val dir = packsDir ?: error("CAMPUS_PACKS_DIR not set")
        val files = File(dir, "packs").listFiles { f -> f.resolve("standard.json").isFile }!!.sortedBy { it.name }
        assertTrue(files.isNotEmpty())
        assertEquals(files.map { it.nameWithoutExtension }, catalogue.packs.map { it.id }.sorted())
        for (summary in catalogue.packs) {
            val current = pack(summary.id)
            assertEquals("packs/${summary.id}/standard.json", summary.path)
            val file = dir.resolve("packs/${summary.id}/extension.json")
            assertEquals(file.isFile, summary.extension != null)
            if (file.isFile) {
                val ext = CampusExtension.parse(current, file.readText())
                assertEquals(ext.version, summary.extension?.version)
                assertEquals(ext.actions.map { it.id }, summary.extension?.services)
            }
            assertEquals(summary.id, current.id)
            assertEquals(summary.version, current.version)
            assertEquals(summary.category, current.category)
            assertEquals(summary.capabilities.map { it.id }, current.capabilities.map { it.id })
        }

        val cqwu = pack("cqwu")
        val cqwuTimetable = cqwu.timetableCapability()!!
        assertNotNull(cqwuTimetable.row.startTime)
        assertNotNull(cqwuTimetable.row.endTime)
        val cqwuRow = mapOf("row" to mapOf("beginTime" to "12:10", "endTime" to "12:55"))
        assertEquals("12:10", cqwuTimetable.row.startTime.eval(cqwuRow, cqwu.defs))
        assertEquals("12:55", cqwuTimetable.row.endTime.eval(cqwuRow, cqwu.defs))
        assertTrue(cqwu.recordsCapabilities().first { it.id == "credits" }.columns.any { it.key == "done" })

        val hfut = pack("hfut")
        val hfutTimetable = hfut.timetableCapability()!!
        assertNotNull(hfutTimetable.row.startTime)
        val hfutRow = mapOf("row" to mapOf("startTime" to "0815", "endTime" to "0900"))
        assertEquals("08:15", hfutTimetable.row.startTime.eval(hfutRow, hfut.defs))
        assertEquals("09:00", hfutTimetable.row.endTime!!.eval(hfutRow, hfut.defs))
        assertNotNull(hfutTimetable.fallback)

        val xisu = pack("xisu")
        assertTrue(xisu.recordsCapabilities().first { it.id == "credits" }.columns.any { it.key == "done" })
    }

    @Test
    fun kingosoftSyncsRosterAndRecords() = runTest {
        val pack = pack("kingosoft")
        fun expectedParam(plain: String): String =
            CampusExpr.parse("encodeParam('$plain', 'test-key')").eval(emptyMap(), pack.defs) as String
        val basePlain = "userid=2024001&usertype=STU"
        val http = FakeHttp { r ->
            when {
                r.url.endsWith("/wap/mycourseschedule.action") -> {
                    val decoded = java.net.URLDecoder.decode(r.body.orEmpty(), "UTF-8")
                    val week = when (expectedParam("$basePlain&week=2")) {
                        else -> when {
                            decoded.contains("param=${expectedParam("$basePlain&week=2")}") -> 2
                            else -> 1
                        }
                    }
                    val rows = if (week == 1) """[{"kcmc":"高等数学","kcdm":"MATH101","skbj":"1班","rkjs":"张老师","skdd":"A101","jcdm":"1,2","jcxx":"","bz":""}]""" else "[]"
                    """{"maxzc":"2","zc":"$week","xn":"2025","xq":"1","maxjc":"12","week1":$rows,"week2":[]}"""
                }
                r.url.endsWith("/wap/mygrade.action") -> """{"rows":[{"kcmc":"高等数学","cj":"95","xf":"4","jd":"4.0","kcxz":"必修"}]}"""
                r.url.endsWith("/wap/myexamschedule.action") -> """{"rows":[{"kcmc":"高等数学","kssj":"2026-01-05 08:00","ksdd":"A101","zwh":"12"}]}"""
                else -> "404"
            }
        }
        val creds = credentials(pack, mapOf("baseUrl" to "https://jw.example/", "key" to "test-key", "userId" to "2024001"))
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds)
        assertEquals(1, courses.size, "courses=$courses bodies=${http.requests.map { it.body }}")
        val c = courses.single()
        assertEquals("高等数学", c.name); assertEquals(1, c.dayOfWeek); assertEquals(1, c.startSection); assertEquals(2, c.endSection)
        assertEquals("A101", c.classroom); assertEquals("张老师", c.teacher); assertEquals(listOf(1), c.selectedWeeks)
        assertEquals("2025-1", result.term)
        val body = http.requests.first { it.url.endsWith("mycourseschedule.action") }.body.orEmpty()
        assertTrue(body.contains("param=") && body.contains("param2="), "request must be signed: $body")
        val grades = CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().first { it.id == "grades" }, creds)
        assertEquals(CampusRecord("高等数学", listOf("成绩 95", "学分 4", "绩点 4.0", "性质 必修"), mapOf("score" to "95", "credits" to "4", "gpa" to "4.0", "type" to "必修")), grades.single())
        val exams = CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().first { it.id == "exams" }, creds)
        assertEquals("高等数学", exams.single().title)
        assertTrue(exams.single().fields["time"]!!.contains("2026-01-05"))
    }

    @Test
    fun qiangzhiApiSyncsTimetableAndRecords() = runTest {
        val http = FakeHttp { r ->
            when {
                r.url.contains("method=authUser") -> """{"flag":"1","token":"TK1"}"""
                r.url.contains("method=getCurrentTime") -> """{"xnxqh":"2025-2026-1","zc":"2"}"""
                r.url.contains("method=getKbcxAzc") -> """[{"kcmc":"数据结构","kcbh":"CS201","jxbmc":"1班","jsxm":"王老师","jsmc":"教1-203","kcsj":"10102","kkzc":"1-2周"},{"kcmc":"离散数学","kcbh":"CS202","jxbmc":"2班","jsxm":"赵老师","jsmc":"教2-105","kcsj":"","jcs":"3-4","xqj":"3","kkzc":"1-2周"}]"""
                r.url.contains("method=getCjcx") -> """[{"kcmc":"数据结构","zcj":"92","xf":"4","xqmc":"2025-2026-1"}]"""
                r.url.contains("method=getKscx") -> """[{"kcmc":"数据结构","ksqssj":"2026-01-06 09:00","jsmc":"教1-203","zwh":"8"}]"""
                else -> "404"
            }
        }
        val pack = pack("qiangzhi")
        val creds = credentials(pack, mapOf("baseUrl" to "https://jw.example/app.do", "xh" to "2024001", "pwd" to "secret", "weeks" to "2"))
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds)
        assertEquals("2025-2026-1", result.term)
        assertEquals(2, courses.size)
        val c = courses.single { it.name == "数据结构" }
        assertEquals(1, c.dayOfWeek); assertEquals(1, c.startSection); assertEquals(2, c.endSection)
        assertEquals(listOf(1, 2), c.selectedWeeks); assertEquals("教1-203", c.classroom)
        val c2 = courses.single { it.name == "离散数学" }
        assertEquals(3, c2.dayOfWeek); assertEquals(3, c2.startSection); assertEquals(4, c2.endSection)
        assertTrue(http.requests.drop(2).all { it.headers["token"] == "TK1" })
        val grades = CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().first { it.id == "grades" }, creds)
        assertEquals("92", grades.single().fields["score"])
        val exams = CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().first { it.id == "exams" }, creds)
        assertEquals("教1-203", exams.single().fields["location"])
    }

    @Test
    fun zfsoftJwglxtSyncsTimetableAndRecords() = runTest {
        val (year, term) = expectedAutoTerm()
        val http = FakeHttp { r ->
            when {
                r.url.contains("xskbcx_cxXskbcxIndex.html") -> """<select id="xnm"></select><select id="xqm"><option value="$term"></option></select>"""
                r.url.contains("xskbcxZccx_cxZcByXnxq.html") -> """[{"zs":"1","rq":"2025-09-01"},{"zs":"2"}]"""
                r.url.contains("xskbcx_cxXsgrkb.html") -> """{"kbList":[{"kcmc":"操作系统","kcbh":"CS301","jxbmc":"1班","xm":"李老师","cdmc":"B101","jcs":"1-2","xqj":"1","zcd":"1-2周"}]}"""
                r.url.contains("cjcx_cxDgXscj.html") -> """{"items":[{"kcmc":"操作系统","cj":"92","jd":"4.0","xf":"3.0","xqmmc":"第一学期"}]}"""
                r.url.contains("kscx_cxXsksxxIndex.html") -> """{"items":[{"kcmc":"操作系统","ksmc":"期末考试","kssj":"2026-01-05 08:00","cdmc":"B101","zwh":"12"}]}"""
                else -> "404"
            }
        }
        val pack = pack("zfsoft")
        val creds = credentials(pack, mapOf("baseUrl" to "https://jw.example/jwglxt", "xh" to "2024001", "cookie" to "JSESSIONID=x"))
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds)
        assertEquals("$year-$term", result.term)
        assertEquals(2, result.totalWeeks)
        assertEquals("2025-09-01", result.startDate)
        val c = courses.single()
        assertEquals("操作系统", c.name); assertEquals(listOf(1, 2), c.selectedWeeks); assertEquals("B101", c.classroom)
        assertTrue(http.requests.any { it.url.contains("xskbcx_cxXsgrkb.html") && it.url.contains("gnmkdm=N2151") && it.headers["Cookie"] == "JSESSIONID=x" })
        val request = http.requests.single { it.url.contains("xskbcx_cxXsgrkb.html") }
        assertTrue(request.body.orEmpty().contains("xnm=$year") && request.body.orEmpty().contains("xqm=$term"))
        val grades = CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().first { it.id == "grades" }, creds)
        assertEquals("92", grades.single().fields["score"])
        val exams = CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().first { it.id == "exams" }, creds)
        assertEquals("12", exams.single().fields["seat"])
    }

    @Test
    fun chaoxingMergesPeriodsAndLoadsGradesExams() = runTest {
        val http = FakeHttp { r ->
            when {
                r.url.contains("getCurrentXnxq") -> """{"ret":0,"data":"2025-2026-1"}"""
                r.url.contains("getKspc") -> """{"rows":[{"id":"B1","kspcmc":"期末"}]}"""
                r.url.contains("sdpkkbList") -> """{"data":[
                    {"kcmc":"<font color=red>线性代数</font>","jxbid":"J1","tmc":"王老师","croommc":"C201","djc":"1","xingqi":"1","zcstr":"1-2周"},
                    {"kcmc":"线性代数","jxbid":"J1","tmc":"王老师","croommc":"C201","djc":"2","xingqi":"1","zcstr":"1-2周"}
                ]}"""
                r.url.contains("xsdQueryXscjList") -> """{"data":[{"kcmc":"线性代数","zhcj":"88","jd":"3.7","xf":"3","xnxq":"2025-2026-1","kclb":"必修"},{"kcmc":"旧课","zhcj":"70","xnxq":"2024-2025-2"}]}"""
                r.url.contains("ajaxXsksList") -> """{"data":[{"kcmc":"线性代数","kspcmc":"期末","kssj":"2026-01-05 08:00","jsmc":"C201","zwh":"5"}]}"""
                else -> "404"
            }
        }
        val pack = pack("chaoxing")
        val creds = credentials(pack, mapOf("baseUrl" to "https://jw.example/admin", "xh" to "2024001", "cookie" to "JSESSIONID=y", "weeks" to "2"))
        val (courses, _) = CampusPackRuntime(http).syncTimetable(pack, creds)
        val c = courses.single()
        assertEquals("线性代数", c.name); assertEquals(1, c.startSection); assertEquals(2, c.endSection); assertEquals("C201", c.classroom)
        assertTrue(!c.name.contains("<"))
        assertTrue(http.requests.any { it.url.contains("sdpkkbList") && it.url.contains("xnxq=2025-2026-1") })
        val grades = CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().first { it.id == "grades" }, creds)
        assertEquals(1, grades.size); assertEquals("88", grades.single().fields["score"])
        val exams = CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().first { it.id == "exams" }, creds)
        assertEquals("5", exams.single().fields["seat"])
        val examReq = http.requests.last { it.url.contains("ajaxXsksList") }
        assertTrue(examReq.body.orEmpty().contains("pcid=B1") && examReq.body.orEmpty().contains("xnxq=2025-2026-1"), examReq.body)
    }

    @Test
    fun chengfangReadsTermPageAndRecords() = runTest {
        val http = FakeHttp { r ->
            when {
                r.url.endsWith("/week.page") -> """<select id="xnxqdm"><option value="202501" selected="selected">2025-2026-1</option></select>"""
                r.url.contains("getCalendarWeekDatas") -> """{"data":[{"kcmc":"微观经济学","kcrwdm":"KC1","kcbh":"EC1","jxbdm":"J1","teaxm":"陈老师","jxcdmc":"D101","ps":"1","pe":"2","xq":"2","zc":"1,2"}]}"""
                r.url.contains("kccjDatas") -> """{"rows":[{"kcmc":"微观经济学","cjdm":"A","zcj":"90","xf":"3","cjjd":"4.0","xnxqdm":"202501","ksxzmc":"必修"}]}"""
                r.url.contains("paginateXsksrw") -> """{"rows":[{"kcmc":"微观经济学","ksrq":"2026-01-07","kssj":"09:00","xqmc":"本部","kscdmc":"D101","zwh":"3","kslbmc":"期末"}]}"""
                else -> "404"
            }
        }
        val pack = pack("chengfang")
        val creds = credentials(pack, mapOf("baseUrl" to "https://jw.example", "cookie" to "JSESSIONID=z", "weeks" to "2"))
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds)
        assertEquals("202501", result.term)
        val c = courses.single()
        assertEquals("微观经济学", c.name); assertEquals(2, c.dayOfWeek); assertEquals(listOf(1, 2), c.selectedWeeks); assertEquals("D101", c.classroom)
        assertTrue(http.requests[0].url.endsWith("/week.page"))
        assertTrue(http.requests[1].body.orEmpty().contains("xnxqdm=202501"))
        val grades = CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().first { it.id == "grades" }, creds)
        assertEquals("90", grades.single().fields["score"])
        val exams = CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().first { it.id == "exams" }, creds)
        assertEquals("2026-01-07 09:00", exams.single().fields["time"])
    }

    @Test
    fun eamsParsesEmbeddedScriptAndMergesAdjacentPeriods() = runTest {
        val prep = """
            <script>
            var semesterCalendar({value: 202501});
            bg.form.addInput(form, "ids", "2024001");
            </script>
        """.trimIndent()
        val table = """
            <div id="manualArrangeCourseTable"></div>
            <script>
            var unitCount = 12;
            table0.marshalTable(1, 1, 20);
            var teachers = [{id: "1", name: "张老师"}];
            var actTeachers = [{id: "1", name: "张老师", lab: false}];
            var activity = new TaskActivity(actTeacherId.join(','), actTeacherName.join(','), "C1", "高等数学", "R1", "A101", "11000000000000000000");
            index = 0 * unitCount + 0; table0.activities[index][table0.activities[index].length] = activity;
            index = 0 * unitCount + 1; table0.activities[index][table0.activities[index].length] = activity;
            </script>
        """.trimIndent()
        val http = FakeHttp { r ->
            when {
                r.url.endsWith("courseTableForStd.action") -> prep
                r.url.endsWith("courseTableForStd!courseTable.action") -> table
                else -> "404"
            }
        }
        val pack = pack("eams")
        val creds = credentials(pack, mapOf("baseUrl" to "https://eams.example/eams", "cookie" to "JSESSIONID=e", "weeks" to "2"))
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds)
        assertEquals("202501", result.term)
        val c = courses.single()
        assertEquals("高等数学", c.name); assertEquals(1, c.dayOfWeek); assertEquals(1, c.startSection); assertEquals(2, c.endSection)
        assertEquals(listOf(1, 2), c.selectedWeeks); assertEquals("A101", c.classroom); assertEquals("张老师", c.teacher)
        val main = http.requests.first { it.url.endsWith("!courseTable.action") }
        assertTrue(main.body.orEmpty().contains("semester.id=202501") && main.body.orEmpty().contains("ids=2024001"), main.body)
    }

    @Test
    fun jinzhiApiSyncsTimetableGradesExams() = runTest {
        val http = FakeHttp { r ->
            when {
                r.url.endsWith("/api/exam/selectById") -> """{"code":200,"data":{"studentId":"2024001","studentName":"王同学"}}"""
                r.url.endsWith("/api/semester/list") -> """{"code":200,"data":[{"yearTermID":"202501","yearTermName":"2025-2026-1","currYearTerm":1}]}"""
                r.url.endsWith("/api/teachTask/list") -> """{"code":200,"data":[{"courName":"数字营销","courId":"MK101","courOrder":"1","teacherList":[{"teacherName":"赵老师"}],"roomId":"E201","startSection":1,"endSection":2,"itemBatchId":"B1","weekDay":1,"weekBegin":1,"weekEnd":2,"lessType":"全周"}]}"""
                r.url.endsWith("/api/grade/select") -> """{"code":200,"data":{"records":[{"courName":"数字营销","percAchieve":"91","courCredit":"2","achieveQuot":"4.0","reupFlagName":"必修"}],"pages":1}}"""
                r.url.endsWith("/api/exam/list") -> """{"code":200,"data":{"records":[{"courName":"数字营销","examDate":"2026-01-08","timeExplain":"09:00-11:00","roomId":"E201","examType":"期末","teacherList":[{"teacherName":"赵老师"}]}],"pages":1}}"""
                else -> "404"
            }
        }
        val pack = pack("jinzhi")
        val creds = credentials(pack, mapOf("baseUrl" to "https://neweas.example", "token" to "X-T", "weeks" to "2"))
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds)
        assertEquals("202501", result.term)
        val c = courses.single()
        assertEquals("数字营销", c.name); assertEquals(listOf(1, 2), c.selectedWeeks); assertEquals("赵老师", c.teacher); assertEquals("E201", c.classroom)
        assertTrue(http.requests.all { it.headers["X-Token"] == "X-T" })
        assertTrue(http.requests.any { it.url.endsWith("teachTask/list") && it.body.orEmpty().contains("\"studId\":\"2024001\"") && it.body.orEmpty().contains("\"yearTermId\":\"202501\"") })
        val grades = CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().first { it.id == "grades" }, creds)
        assertEquals("91", grades.single().fields["score"])
        val exams = CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().first { it.id == "exams" }, creds)
        assertEquals("2026-01-08 09:00-11:00", exams.single().fields["time"])
    }

    @Test
    fun zfOldParsesLegacyHtmlTable() = runTest {
        val main = """<a href="xskbcx.aspx?xh=2024001&xm=%D5%C5%C8%FD&gnmkdm=N121603">课表</a>"""
        val kb = """
            <table>
            <tr><th>节次</th><th>星期一</th><th>星期二</th><th>星期三</th><th>星期四</th><th>星期五</th><th>星期六</th><th>星期日</th></tr>
            <tr><td>1-2节</td><td>高等数学<br>1-2周[1,2节]<br>张老师<br>A101</td><td></td><td></td><td></td><td></td><td></td><td></td></tr>
            </table>
        """.trimIndent()
        val http = FakeHttp { r ->
            when {
                r.url.contains("xs_main.aspx") -> main
                r.url.contains("xskbcx.aspx") -> kb
                else -> "404"
            }
        }
        val pack = pack("zf_old")
        val creds = credentials(pack, mapOf("baseUrl" to "https://jw.example", "username" to "2024001", "cookie" to "JSESSIONID=o", "weeks" to "2"))
        val (courses, _) = CampusPackRuntime(http).syncTimetable(pack, creds)
        val c = courses.single()
        assertEquals("高等数学", c.name); assertEquals(1, c.dayOfWeek); assertEquals(1, c.startSection); assertEquals(2, c.endSection)
        assertEquals(listOf(1, 2), c.selectedWeeks); assertEquals("张老师", c.teacher); assertEquals("A101", c.classroom)
        val kbReq = http.requests.first { it.url.contains("xskbcx.aspx") }
        assertTrue(kbReq.url.contains("xm=%D5%C5%C8%FD"), kbReq.url)
        assertTrue(kbReq.headers["Cookie"] == "JSESSIONID=o")
    }

    @Test
    fun jsxsdParsesOldQiangzhiKbcontentTable() = runTest {
        val kb = """
            <table>
            <tr><th>节次</th><th>星期一</th><th>星期二</th><th>星期三</th><th>星期四</th><th>星期五</th><th>星期六</th><th>星期日</th></tr>
            <tr><th>0102</th><td>
              <div class="kbcontent1">课程甲<br><font title="周次(节次)">测试班1-2(周)</font><br><font title="教室">教室甲</font></div>
              <div class="kbcontent" style="display:none">课程甲[必修]<br><font title="老师">教师甲</font><br><font title="班级">测试班<span title="选课人数">(30)</span></font></div>
            </td><td></td><td></td><td></td><td></td><td></td><td></td></tr>
            <tr><th>第二大节</th><td></td><td>
              <div class="kbcontent1">课程乙<br><font title="周次(节次)">测试班1-2周(双)</font><br><font title="教室">教室乙</font></div>
              <div class="kbcontent" style="display:none">课程乙<br><font title="老师">教师乙</font></div>
            </td><td></td><td></td><td></td><td></td><td></td></tr>
            </table>
        """.trimIndent()
        val http = FakeHttp { r -> if (r.url.endsWith("/xskb/xskb_list.do")) kb else "404" }
        val pack = pack("jsxsd")
        val creds = credentials(pack, mapOf("baseUrl" to "https://jw.example/jsxsd", "cookie" to "JSESSIONID=q", "xnxqid" to "2025-2026-1", "weeks" to "2"))
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds)
        assertEquals("2025-2026-1", result.term)
        assertTrue(courses.any { it.name == "课程甲" }, "courses=$courses")
        val a = courses.single { it.name == "课程甲" }
        assertEquals(1, a.dayOfWeek); assertEquals(1, a.startSection); assertEquals(2, a.endSection)
        assertEquals(listOf(1, 2), a.selectedWeeks); assertEquals("教师甲", a.teacher); assertEquals("教室甲", a.classroom)
        val b = courses.single { it.name == "课程乙" }
        assertEquals(2, b.dayOfWeek); assertEquals(3, b.startSection); assertEquals(4, b.endSection)
        assertEquals(listOf(2), b.selectedWeeks); assertEquals("教师乙", b.teacher); assertEquals("教室乙", b.classroom)
        val req = http.requests.single()
        assertTrue(req.body.orEmpty().contains("xnxq01id=2025-2026-1") && req.headers["Cookie"] == "JSESSIONID=q")
    }

    @Test
    fun zfOldParsesKbcontent1WithBigSectionRow() = runTest {
        val main = """<a href="xskbcx.aspx?xh=2024001&xm=student&gnmkdm=N121603">课表</a>"""
        val kb = """
            <table>
            <tr><th>节次</th><th>星期一</th><th>星期二</th><th>星期三</th><th>星期四</th><th>星期五</th><th>星期六</th><th>星期日</th></tr>
            <tr><th>第一大节</th><td>
              <div class="kbcontent1">大学物理<br><font title="周次(节次)">测试班1-2(周)</font><br><font title="教室">S101</font></div>
              <div class="kbcontent" style="display:none">大学物理<br><font title="老师">刘老师</font><font title="周次(节次)">测试班1-2(周)</font></div>
            </td><td></td><td></td><td></td><td></td><td></td><td></td></tr>
            </table>
        """.trimIndent()
        val http = FakeHttp { r -> if (r.url.contains("xs_main.aspx")) main else if (r.url.contains("xskbcx.aspx")) kb else "404" }
        val pack = pack("zf_old")
        val creds = credentials(pack, mapOf("baseUrl" to "https://jw.example", "username" to "2024001", "cookie" to "JSESSIONID=o", "weeks" to "2"))
        val (courses, _) = CampusPackRuntime(http).syncTimetable(pack, creds)
        val c = courses.single()
        assertEquals("大学物理", c.name); assertEquals(1, c.dayOfWeek); assertEquals(1, c.startSection); assertEquals(2, c.endSection)
        assertEquals(listOf(1, 2), c.selectedWeeks); assertEquals("刘老师", c.teacher); assertEquals("S101", c.classroom)
    }

    @Test
    fun chengfangExpandsRoomWeekPairs() = runTest {
        val http = FakeHttp { r ->
            when {
                r.url.endsWith("/week.page") -> """<select id="xnxqdm"><option value="202501" selected="selected">2025-2026-1</option></select>"""
                r.url.contains("getCalendarWeekDatas") -> """{"data":[{"kcmc":"实验课","kcrwdm":"KC2","kcbh":"LAB1","jxbdm":"J2","teaxms":"孙老师","jxcdmc":"D101","jxcdmc2":"A101-1,B202-2","ps":"1","pe":"4","xq":"1","zc":"1,2"}]}"""
                else -> "404"
            }
        }
        val pack = pack("chengfang")
        val creds = credentials(pack, mapOf("baseUrl" to "https://jw.example", "cookie" to "JSESSIONID=z", "weeks" to "2"))
        val (courses, _) = CampusPackRuntime(http).syncTimetable(pack, creds)
        assertEquals(2, courses.size)
        val a = courses.single { it.classroom == "A101" }
        val b = courses.single { it.classroom == "B202" }
        assertEquals(listOf(1), a.selectedWeeks); assertEquals(listOf(2), b.selectedWeeks)
        assertEquals(1, a.startSection); assertEquals(4, a.endSection); assertEquals("孙老师", a.teacher)
    }

    @Test
    fun fafuTimetableExpressionsYieldOfficialTimeSlotsWithoutStartDate() {
        val pack = pack("fafu")
        val spec = pack.timetableCapability() ?: error("fafu timetable missing")
        assertEquals(null, spec.startDate, "FAFU should leave start date to the user")
        assertEquals(null, spec.totalWeeks, "FAFU should infer total weeks from course weeks")
        val slots = spec.timeSlots?.eval(emptyMap(), pack.defs) as? List<*>
        assertNotNull(slots)
        assertEquals(12, slots.size)
        assertEquals("08:00-08:45", slots.first())
        assertEquals("20:05-20:50", slots.last())
    }

    @Test
    fun fafuLoginSurfacesServerAlertAndStopsRetrying() {
        val pack = pack("fafu")
        val login = pack.login ?: error("fafu login missing")
        val body = "<script language='javascript'>alert('密码错误，您密码输入错误已达5次，账号已锁定无法登录，次日自动解锁！');</script>"
        val env = mapOf<String, Any?>("body" to body, "finalUrl" to "http://jwgl.fafu.edu.cn/(tok)/default2.aspx")
        val message = (login.message?.eval(env, pack.defs) as? String).orEmpty()
        assertTrue(message.contains("账号已锁定"), "message=$message")
        assertTrue((login.stop?.eval(env, pack.defs) as? Boolean) == true)
    }

    @Test
    fun fafuRecordsRecognizeTeachingEvaluationGate() {
        val pack = pack("fafu")
        val body = "<script language='javascript'>alert('你还没有进行本学期的教学质量评价,在本系统的“教学质量评价”栏中完成评价工作后，才能进入系统。');</script>"
        val env = mapOf<String, Any?>("body" to body)
        for (id in listOf("grades", "exams")) {
            val spec = pack.recordsCapabilities().first { it.id == id }
            assertNotNull(spec.check, "fafu $id missing check")
            assertTrue(spec.check.eval(env, pack.defs) == false, "fafu $id should reject alert page")
            val message = (spec.message?.eval(env, pack.defs) as? String).orEmpty()
            assertTrue(message.contains("教学质量评价"), "fafu $id message=$message")
        }
        val normal = mapOf<String, Any?>("body" to "<table><tr><td>课程</td><td>成绩</td></tr></table>")
        for (id in listOf("grades", "exams")) {
            val spec = pack.recordsCapabilities().first { it.id == id }
            assertTrue(spec.check!!.eval(normal, pack.defs) == true, "fafu $id should accept normal table")
        }
    }

    @Test
    fun fafuCreditsCapabilityParsesRequirementTables() {
        val pack = pack("fafu")
        val spec = pack.recordsCapabilities().first { it.id == "credits" }
        val body = """
            <html><body>
            <script>//alert("hello");</script>
            <div id="divDataGrid4"><table>
            <tr><td>毕业学分要求</td><td>学分</td></tr>
            <tr><td>公共基础课</td><td>&nbsp;</td></tr>
            <tr><td>任意选修课</td><td>10</td></tr>
            <tr><td>专业核心课</td><td>15.50</td></tr>
            <tr><td>公共课</td><td>43</td></tr>
            </table></div>
            <div id="divDataGrid5"><table>
            <tr><td>公选课学分要求</td><td>学分</td></tr>
            <tr><td>自然科学类</td><td>&nbsp;</td></tr>
            <tr><td>艺术、体育类</td><td>2</td></tr>
            <tr><td>“四史”教育类</td><td>1</td></tr>
            <tr><td>数字素养类</td><td>2</td></tr>
            </table></div>
            </body></html>
        """.trimIndent()
        val env = mapOf<String, Any?>("body" to body)
        assertTrue(spec.check!!.eval(env, pack.defs) == true)
        val parsed = (spec.rows.eval(env, pack.defs) as List<*>).filterIsInstance<Map<*, *>>()
        assertEquals(listOf("任意选修课", "专业核心课", "公共课", "任意选修课", "艺术、体育类", "“四史”教育类", "数字素养类"), parsed.map { it["title"] })
        assertEquals(listOf("10", "15.50", "43", "10", "2", "1", "2"), parsed.map { it["required"] })
        assertEquals(listOf("毕业学分要求", "毕业学分要求", "毕业学分要求", "公选课学分要求", "公选课分类要求", "公选课分类要求", "公选课分类要求"), parsed.map { it["group"] })
    }

    @Test
    fun fafuLargeGradeTableDoesNotExhaustExpressionSteps() {
        val pack = pack("fafu")
        val rows = buildString {
            append("<tr><th>学年学期</th><th>课程代码</th><th>课程名称</th><th>课程性质</th><th>学分</th><th>绩点</th><th>成绩</th><th>备注</th></tr>")
            repeat(240) { i ->
                append("<tr><td>2025-2026-1</td><td>C$i</td><td>课程$i</td><td>必修</td><td>2</td><td>3.0</td><td>85</td><td></td></tr>")
            }
        }
        val body = "<html><body><table id=\"Grid1\">$rows</table></body></html>"
        val spec = pack.recordsCapabilities().first { it.id == "grades" }
        val env = mapOf<String, Any?>("body" to body)
        assertTrue(spec.check!!.eval(env, pack.defs) == true)
        val parsed = spec.rows.eval(env, pack.defs) as List<*>
        assertEquals(240, parsed.size)
    }
    @Test
    fun fafuCaptchaModelDeclaredInPackRecognizesLegacyGif() {
        val pack = pack("fafu")
        val model = assertNotNull(pack.captchaModels["zf"], "fafu pack should declare captcha model")
        val gif = java.util.Base64.getDecoder().decode(
            "R0lGODlhSAAbAPcAAAAAAAAAMwAAZgAAmQAAzAAA/wArAAArMwArZgArmQArzAAr/wBVAABVMwBVZgBVmQBVzABV/wCAAACAMwCAZgCAmQCAzACA/wCqAACqMwCqZgCqmQCqzACq/wDVAADVMwDVZgDVmQDVzADV/wD/AAD/MwD/ZgD/mQD/zAD//zMAADMAMzMAZjMAmTMAzDMA/zMrADMrMzMrZjMrmTMrzDMr/zNVADNVMzNVZjNVmTNVzDNV/zOAADOAMzOAZjOAmTOAzDOA/zOqADOqMzOqZjOqmTOqzDOq/zPVADPVMzPVZjPVmTPVzDPV/zP/ADP/MzP/ZjP/mTP/zDP//2YAAGYAM2YAZmYAmWYAzGYA/2YrAGYrM2YrZmYrmWYrzGYr/2ZVAGZVM2ZVZmZVmWZVzGZV/2aAAGaAM2aAZmaAmWaAzGaA/2aqAGaqM2aqZmaqmWaqzGaq/2bVAGbVM2bVZmbVmWbVzGbV/2b/AGb/M2b/Zmb/mWb/zGb//5kAAJkAM5kAZpkAmZkAzJkA/5krAJkrM5krZpkrmZkrzJkr/5lVAJlVM5lVZplVmZlVzJlV/5mAAJmAM5mAZpmAmZmAzJmA/5mqAJmqM5mqZpmqmZmqzJmq/5nVAJnVM5nVZpnVmZnVzJnV/5n/AJn/M5n/Zpn/mZn/zJn//8wAAMwAM8wAZswAmcwAzMwA/8wrAMwrM8wrZswrmcwrzMwr/8xVAMxVM8xVZsxVmcxVzMxV/8yAAMyAM8yAZsyAmcyAzMyA/8yqAMyqM8yqZsyqmcyqzMyq/8zVAMzVM8zVZszVmczVzMzV/8z/AMz/M8z/Zsz/mcz/zMz///8AAP8AM/8AZv8Amf8AzP8A//8rAP8rM/8rZv8rmf8rzP8r//9VAP9VM/9VZv9Vmf9VzP9V//+AAP+AM/+AZv+Amf+AzP+A//+qAP+qM/+qZv+qmf+qzP+q///VAP/VM//VZv/Vmf/VzP/V////AP//M///Zv//mf//zP///wAAAAAAAAAAAAAAACH5BAEAAPwALAAAAABIABsAAAj/AIkpE0hwoMGCCA8qTMhwocOGDZXtm0ixIsUwFjNqpBdNo8ePHmFQJJYJ5D59jQYQOGVyor4WA2LGZNmypgRL+8BQVCbRZMoBHSeKw5mRHkyZMQUE3ddII7CJd2pSopiJGEUIGvVdURkt1b5hA45QTEYRbNiJKQnYqMnWIk+KE7JuJXBgotk4GW/FDMoiJt6JhwaEqrhnooCMREwSG5axnUyxWyEEdTwgasUAACg+TRvUxN2JLyzyoNhkYiGLQXb2pNgL6YAHkSke/XvyitiyMmnvcxfTCEWtMW97dJORmKaKvIPvozxAQVCzNJnKvCM2MNeK+mJeoEg5wMcGSiji/1JdsfVZuzGxTtQr+OTPAZlrI/Xtcuth+e33hc+4RAtFW3YxRtFPg02UnAX7sLGPTIP9RMBSFTE4oEosmSecOm29Vd91E9ETUwSsceUghBVRJhx7oRjFlU4TsYNFTcRYtSFQE+3x0gAITtQaAWlI+Nsm+7TyVUypTUTZKT/pRlEX+0zyEScaohVTgfucE1OO+7AnU3RmYWkdlcmNceU+V7RVkXETgbJceh0BNwCI+yDgGpUTbeXaAEr9dtSUZrqlzBsV2XmncOblt08VHe4Z04MTlbIPC4LG4coo+zTQ5z6aCEiRAIpqAhN9iUa3jxhLFmqZRT9JNtFaGdFhUpQaybfBFiFmqjiAdxkN0dYwVjEDEieXenTOEcxhaWY5FcG6jxke1TJRJR7N0FKhHGrUwkR6VCRPcTIG+1EWFBlSnkyMUhQDRcGAtIGfjHhL0SLeNqORCjU5i2m3FWHibkX57AuSHaohWpNwfR6jES1AsNAWKRoNcxxIxvb5iL8aEUUeW0JkBC5FlloERZ9w5AVSpgZVNdAnAg0zkMoxDpRMysqwrBCvApFs88sHJaPJyjsbhzOvA7VsckAAOw0KPCFET0NUWVBFIEhUTUwgUFVCTElDICItLy9XM0MvL0RURCBIVE1MIDQuMCBUcmFuc2l0aW9uYWwvL0VOIj4NCjxIVE1MPg0KCTxIRUFEPg0KCQk8dGl0bGU+Q2hlY2tDb2RlPC90aXRsZT48bWV0YSBodHRwLWVxdWl2PSJYLVVBLUNvbXBhdGlibGUiIGNvbnRlbnQ9IklFPUVtdWxhdGVJRTciPg0KCQk8bWV0YSBuYW1lPSJHRU5FUkFUT1IiIGNvbnRlbnQ9Ik1pY3Jvc29mdCBWaXN1YWwgU3R1ZGlvIC5ORVQgNy4xIj4NCgkJPG1ldGEgbmFtZT0iQ09ERV9MQU5HVUFHRSIgY29udGVudD0iVmlzdWFsIEJhc2ljIC5ORVQgNy4xIj4NCgkJPG1ldGEgbmFtZT0idnNfZGVmYXVsdENsaWVudFNjcmlwdCIgY29udGVudD0iSmF2YVNjcmlwdCI+DQoJCTxtZXRhIG5hbWU9InZzX3RhcmdldFNjaGVtYSIgY29udGVudD0iaHR0cDovL3NjaGVtYXMubWljcm9zb2Z0LmNvbS9pbnRlbGxpc2Vuc2UvaWU1Ij4NCgk8L0hFQUQ+DQoJPGJvZHkgTVNfUE9TSVRJT05JTkc9IkdyaWRMYXlvdXQiPg0KCQk8Zm9ybSBuYW1lPSJGb3JtMSIgbWV0aG9kPSJwb3N0IiBhY3Rpb249IkNoZWNrQ29kZS5hc3B4IiBpZD0iRm9ybTEiPg0KPGlucHV0IHR5cGU9ImhpZGRlbiIgbmFtZT0iX19WSUVXU1RBVEUiIHZhbHVlPSJkRHd0TmpVME16Y3lNVGsxT3pzK0ZsWE1veFNSS3N1eDJBeVpVaDYzVEFDRFBIOD0iIC8+DQoNCgkJCTxGT05UIGZhY2U9IsvOzOUiPjwvRk9OVD4NCgkJPC9mb3JtPg0KCTwvYm9keT4NCjwvSFRNTD4NCg=="
        )
        assertEquals("dv3y", LinearCaptchaRecognizer.recognize(gif, model))
        assertEquals("", LinearCaptchaRecognizer.recognize(byteArrayOf(1, 2, 3), model))
        // 表达式里的 captcha(image, model) 通过包声明的模型工作
        val code = CampusExpr.parse("captcha(body, 'zf')").eval(mapOf("body" to gif), pack.defs, pack.captchaModels) as String
        assertEquals("dv3y", code)
    }

    @Test
    fun fafuGradesCombineYearAndSemester() {
        val pack = pack("fafu")
        val body = """
            <html><body><table id="Grid1">
            <tr><th>学年</th><th>学期</th><th>课程名称</th><th>课程性质</th><th>课程归属</th><th>学分</th><th>成绩</th></tr>
            <tr><td>2025-2026</td><td>1</td><td>高等数学C1</td><td>科类基础课</td><td></td><td>5.0</td><td>74.2</td></tr>
            <tr><td>2025-2026</td><td>2</td><td>大学英语</td><td>公共课</td><td>艺术、体育类</td><td>2.0</td><td>88</td></tr>
            </table></body></html>
        """.trimIndent()
        val spec = pack.recordsCapabilities().first { it.id == "grades" }
        assertTrue(spec.prepare.isNotEmpty())
        val parsed = (spec.rows.eval(mapOf("body" to body), pack.defs) as List<*>).filterIsInstance<Map<*, *>>()
        assertEquals(listOf("2025-2026 第1学期", "2025-2026 第2学期"), parsed.map { it["term"] })
    }

    @Test
    fun fafuJsxyInfersTotalWeeksFromCourseWeeksAndParsesTimetable() {
        val pack = pack("fafu_jsxy")
        val spec = pack.timetableCapability() ?: error("fafu_jsxy timetable missing")
        assertEquals(null, spec.totalWeeks, "金山学院应与本科教务一致，由课程周次推断总周数")
        assertEquals(null, spec.startDate, "金山学院不内置开学日")
        val slots = spec.timeSlots?.eval(emptyMap(), pack.defs) as? List<*>
        assertNotNull(slots, "金山学院应内置与本部一致的作息时间")
        assertEquals(12, slots.size)
        assertEquals("08:00-08:45", slots.first())
        assertEquals("20:05-20:50", slots.last())
        val html = """
            <html><body><table id="kbtable">
            <tr><td>时间</td><td>星期一</td><td>星期二</td></tr>
            <tr><td>1-2节</td><td><div class="kbcontent">高等数学<br/>1-16周<br/>张老师<br/>A101</div></td><td></td></tr>
            </table></body></html>
        """.trimIndent()
        val parsed = (spec.rows!!.eval(mapOf("body" to html), pack.defs) as List<*>).filterIsInstance<Map<*, *>>()
        assertEquals(1, parsed.size)
        val row = parsed.single()
        assertEquals("高等数学", row["name"])
        assertEquals(1, (row["day"] as Number).toInt())
        assertEquals(1, (row["startSection"] as Number).toInt())
        assertEquals(2, (row["endSection"] as Number).toInt())
        assertEquals((1..16).toList(), (row["weeks"] as List<*>).map { (it as Number).toInt() })
        assertEquals("张老师", row["teacher"])
        assertEquals("A101", row["room"])
    }

    @Test
    fun fafuJsxySharesGuardDefsAndLoginMessage() {
        val pack = pack("fafu_jsxy")
        val alert = "<script language='javascript'>alert('你还没有进行本学期的教学质量评价，完成评价后才能进入系统。');</script>"
        for (id in listOf("grades", "exams", "credits")) {
            val spec = pack.recordsCapabilities().first { it.id == id }
            assertNotNull(spec.check, "fafu_jsxy $id missing check")
            assertTrue(spec.check.eval(mapOf("body" to alert), pack.defs) == false, "fafu_jsxy $id should reject alert page")
            val message = (spec.message?.eval(mapOf("body" to alert), pack.defs) as? String).orEmpty()
            assertTrue(message.contains("教学质量评价"), "fafu_jsxy $id message=$message")
            assertTrue(spec.check.eval(mapOf("body" to "<table><tr><td>课程</td></tr></table>"), pack.defs) == true)
        }
        val login = pack.login ?: error("fafu_jsxy login missing")
        val env = mapOf<String, Any?>(
            "body" to "<script language='javascript'>alert('密码错误，请重试');</script>",
            "finalUrl" to "http://jsxyjwgl.fafu.edu.cn/(tok)/default2.aspx",
        )
        val message = (login.message?.eval(env, pack.defs) as? String).orEmpty()
        assertTrue(message.contains("密码错误"), "message=$message")
    }

    @Test
    fun swuSyncsTimetableFromPrepareOutputsAndLoadsRecords() = runTest {
        val pack = pack("swu")
        val semesters = """{"code":"40001","message":"ok","content":{"list":[{"code":"2026-2027_1","label":"2026-2027学年第一学期","isCurrent":"YES"}]}}"""
        val weekInfo = """{"code":"40001","message":"ok","content":{"totalWeeks":2,"startDate":"2026-09-01"}}"""
        val periods = """{"code":"40001","message":"ok","content":{"list":[{"periodNo":1,"startTime":"08:00:00","endTime":"08:45:00"},{"periodNo":2,"startTime":"08:50:00","endTime":"09:35:00"}]}}"""
        fun schedule(week: Int) = if (week == 1) {
            """{"code":"40001","message":"ok","content":{"weekNo":1,"academicSemesterCode":"2026-2027_1","list":[{"dayOfWeek":1,"courseName":"高等数学","courseSelectCode":"MATH101","teachingClassName":"1班","teacherName":"张老师","classroomName":"A101","startPeriod":1,"endPeriod":2}]}}"""
        } else {
            """{"code":"40001","message":"ok","content":{"weekNo":$week,"academicSemesterCode":"2026-2027_1","list":[]}}"""
        }
        val grades = """{"code":"40001","message":"ok","content":{"list":[{"academicSemesterName":"2026-2027学年第一学期","courseCode":"MATH101","courseName":"高等数学","scoreDisplay":"95","credit":"4.0","gradePoint":"4.0","courseCategoryName":"必修","scoreNatureName":"考试","teachingClassName":"1班","teacherName":"张老师"}]}}"""
        val exams = """{"code":"40001","message":"ok","content":[{"academicSemesterName":"2026-2027学年第一学期","courseName":"高等数学","courseCode":"MATH101","startTime":"2026-12-20T09:00:00","endTime":"2026-12-20T11:00:00","buildingName":"一教","roomName":"101","examTypeName":"期末考试","examStatus":"pending"}]}"""
        val http = FakeHttp { r ->
            when {
                r.url.contains("/basic/academicSemesterList") -> semesters
                r.url.contains("/basic/weekInfo") -> weekInfo
                r.url.contains("/basic/periodList") -> periods
                r.url.contains("/schedule/query") -> {
                    val week = Regex("""weekNo=(\d+)""").find(r.url)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                    schedule(week)
                }
                r.url.contains("/stuScore/pageList") -> grades
                r.url.contains("/exam/pageList") -> exams
                "/room/buildingList" in r.url -> {
                    assertTrue("campusCode=3" in r.url)
                    """{"code":"40001","content":[{"value":"08","label":"08教"}]}"""
                }
                "/room/emptyRoomPageList" in r.url -> {
                    assertEquals("POST", r.method)
                    val expected = """{"date":"2026-09-02","campusCode":"3","buildingCodes":["08"],
                        "floorNo":"3","periodNos":[1,2],"pageNum":1,"pageSize":200}"""
                    assertEquals(parseJsonObject(expected), parseJsonObject(checkNotNull(r.body)))
                    """{"code":"40001","content":{"total":1,"list":[{"roomName":"08-0301","floorNo":"3楼"}]}}"""
                }
                else -> "404"
            }
        }
        val creds = credentials(pack, mapOf("cookie" to "SESSION=test", "baseUrl" to "https://ywtb.swu.edu.cn", "semester" to ""))
        val runtime = CampusPackRuntime(http)
        val (courses, result) = runtime.syncTimetable(pack, creds)
        assertEquals(1, courses.size)
        val c = courses.single()
        assertEquals("高等数学", c.name)
        assertEquals(1, c.dayOfWeek)
        assertEquals(1, c.startSection)
        assertEquals(2, c.endSection)
        assertEquals("A101", c.classroom)
        assertEquals("张老师", c.teacher)
        assertEquals(listOf(1), c.selectedWeeks)
        assertEquals("2026-2027_1", result.term)
        assertEquals(2, result.totalWeeks)
        assertEquals("2026-09-01", result.startDate)
        assertEquals(listOf("08:00-08:45", "08:50-09:35"), result.timeSlots.map { it.range })

        val gradesSpec = pack.recordsCapabilities().first { it.id == "grades" }
        val gradeRecords = runtime.loadRecords(pack, gradesSpec, creds)
        assertEquals(1, gradeRecords.size)
        assertEquals("高等数学", gradeRecords.single().title)
        assertEquals("95", gradeRecords.single().value("score"))
        assertEquals("4.0", gradeRecords.single().value("credits"))
        assertEquals("2026-2027学年第一学期", gradeRecords.single().value("term"))

        val examsSpec = pack.recordsCapabilities().first { it.id == "exams" }
        val examRecords = runtime.loadRecords(pack, examsSpec, creds)
        assertEquals(1, examRecords.size)
        assertEquals("2026-12-20 09:00-11:00", examRecords.single().value("time"))
        assertEquals("一教 101", examRecords.single().value("location"))
        assertEquals("期末考试", examRecords.single().value("examName"))

        val text = checkNotNull(packsDir).resolve("packs/swu/extension.json").readText()
        val service = CampusExtension.parse(pack, text).profiles.getValue("academic").pack
        val rooms = service.recordsCapabilities().single()
        val building = rooms.parameters.single { it.key == "building" }
        val query = mapOf("date" to "2026-09-02", "campus" to "3", "building" to "08", "floor" to "3楼", "period" to "1-2")
        assertEquals(result.timeSlots, runtime.loadQueryTimeSlots(service, creds))
        val option = runtime.loadQueryOptions(service, rooms, building, creds, query).single()
        assertEquals("08", option.value)
        assertEquals("08教", option.label.resolve())
        assertEquals("08-0301", runtime.loadRecords(service, rooms, creds, query).single().title)
    }

    private data class LyuTestUrls(
        val baseUrl: String = "https://sdp.lyu.edu.cn/https/webvpn3146b55e2aeee09087ebc4ebe6dbd770/jwglxt",
        val ssoEntry: String = "https://sdp.lyu.edu.cn/http/webvpn3146b55e2aeee09087ebc4ebe6dbd770/sso/jziotlogin",
        val casUrl: String = "https://sdp.lyu.edu.cn/http/webvpn7c5fdffd4314ab02b6263180f8a64d0dc2984e4a38487c6a9330e0032be9dfa1/authserver/login?service=http%3A%2F%2Fjwgl.lyu.edu.cn%2Fsso%2Fjziotlogin",
        val indexMenuUrl: String = "https://sdp.lyu.edu.cn/https/webvpn3146b55e2aeee09087ebc4ebe6dbd770/jwglxt/xtgl/index_initMenu.html",
    )

    /** 自动学期推断与包内 defs.year/termNo 同一规则：8 月后为 当年/3，否则 上一年/12。 */
    private fun expectedAutoTerm(): Pair<String, String> {
        val today = java.time.LocalDate.now()
        return if (today.monthValue >= 8) today.year.toString() to "3"
        else (today.year - 1).toString() to "12"
    }

    /** 最小可用的 lyu 登录链（真实请求顺序：generateKey → enlink login → SSO 两跳 → CAS → 菜单页）。 */
    private fun lyuLoginExHandler(
        urls: LyuTestUrls,
        loginKey: String,
        casHtml: String,
        onGenerateKey: () -> Unit = {},
    ): (Req) -> HttpResult? = { r ->
        val cookie = r.headers["Cookie"].orEmpty()
        when {
            r.url.endsWith("/enclient/api/users/client/auth/generateKey") -> {
                onGenerateKey()
                HttpResult(
                    200,
                    """{"code":200,"data":{"enToken":"a-b-$loginKey"}}""".encodeToByteArray(),
                    setCookies = listOf("access_token=tok1; Path=/"),
                    finalUrl = r.url,
                )
            }
            r.url.endsWith("/enclient/api/users/auth/login") ->
                HttpResult(
                    200,
                    """{"code":200,"data":{"token":"T"},"messages":"OK"}""".encodeToByteArray(),
                    setCookies = listOf("access_token=en1; Path=/"),
                    finalUrl = r.url,
                )
            r.url == urls.ssoEntry && !cookie.contains("GUESTSESSIONID=gs1") ->
                HttpResult(
                    302, ByteArray(0),
                    setCookies = listOf("GUESTSESSIONID=gs1; Path=/"),
                    finalUrl = r.url,
                    location = "/http/webvpn3146b55e2aeee09087ebc4ebe6dbd770/sso/jziotlogin",
                )
            r.url == urls.ssoEntry ->
                HttpResult(200, casHtml.encodeToByteArray(), setCookies = listOf("vpn_timestamp=1"), finalUrl = urls.casUrl)
            r.url == urls.casUrl ->
                HttpResult(
                    302, ByteArray(0),
                    setCookies = listOf("CASCOOKIE=c1; Path=/"),
                    finalUrl = r.url,
                    location = urls.indexMenuUrl,
                )
            r.url == urls.indexMenuUrl ->
                HttpResult(
                    200,
                    "<html><title>教学管理信息服务平台</title><script>index_initMenu</script><div>我的应用</div></html>".encodeToByteArray(),
                    setCookies = listOf("route=r1; Path=/"),
                    finalUrl = r.url,
                )
            else -> null
        }
    }

    @Test
    fun lyuLogsInWithAccountAndSyncsTimetableAndRecords() = runTest {
        val pack = pack("lyu")
        val urls = LyuTestUrls()
        val baseUrl = urls.baseUrl
        val ssoEntry = urls.ssoEntry
        val casUrl = urls.casUrl
        val ticketUrl = "https://sdp.lyu.edu.cn/http/webvpn3146b55e2aeee09087ebc4ebe6dbd770/jwglxt/ticketlogin?uid=20250001"
        val indexMenuUrl = urls.indexMenuUrl
        val username = "20250001"
        val password = "Passw0rd!test"
        val loginKey = "0123456789abcdef"
        val aesChars = "ABCDEFGHJKMNPQRSTWXYZabcdefhijkmnprstwxyz2345678"
        val casSalt = "SALT1234567890ab"
        val (autoYear, autoTerm) = expectedAutoTerm()
        val expectedEnlinkPasswd = CampusCrypto.base64Encode(
            CampusCrypto.aesCbcEncrypt(
                password.encodeToByteArray(),
                loginKey.encodeToByteArray(),
                loginKey.reversed().encodeToByteArray(),
            )
        )
        val casHtml = """<html><head><title>统一身份认证平台</title></head><body><form id="loginFromId" method="post" action="/http/webvpn7c5f/authserver/login"><input type="hidden" id="execution" name="execution" value="e1s1" /><input type="hidden" name="cllt" value="fidoLogin" /><input type="hidden" id="pwdEncryptSalt" value="$casSalt" /></form></body></html>"""
        // 页面默认选中值与日期推断冲突（页面 2025/3），自动模式应优先按日期推断出当前学年学期
        val indexHtml = """
            <select id="xnm">
              <option value="2024">2024-2025</option>
              <option value="2025" selected="selected">2025-2026</option>
            </select>
            <select id="xqm">
              <option value="12">12</option>
              <option value="3" selected="selected">3</option>
            </select>
        """.trimIndent()
        val weekJson = """[{"zcmc":"第一周","zs":"1","rq":"2026-09-01/周一"},{"zcmc":"第二周","zs":"2","rq":"2026-09-08/周一"}]"""
        // 与原拾光脚本语义对齐的混合课表：
        // - 操作系统两行同教师/教室/天/周次，节次 1-2 与 3-4 首尾相接 → 合并为 1-4（坏分段「坏分段」「待定」被跳过）
        // - 高等数学两行同教师/教室/天/节次，kcbh 与 jxbmc 不同但周次为单周[1]与[2] → 合并周次并集 [1,2]
        // - 大学英语周次全为坏分段 → 整行丢弃；大学体育缺 cdmc → filter 丢弃
        val kbJson = """{"kbList":[
            {"kcmc":"操作系统","kcbh":"CS301","jxbmc":"计算机1班","xm":"李老师","cdmc":"B101","jcs":"1-2","xqj":"1","zcd":"1-2周,坏分段"},
            {"kcmc":"操作系统","kcbh":"CS301","jxbmc":"计算机1班","xm":"李老师","cdmc":"B101","jcs":"3-4","xqj":"1","zcd":"1-2周,待定"},
            {"kcmc":"高等数学","kcbh":"MATH101","jxbmc":"数学1班","xm":"张老师","cdmc":"A201","jcs":"3-4","xqj":"3","zcd":"1-2周(单)"},
            {"kcmc":"高等数学","kcbh":"MATH102","jxbmc":"数学2班","xm":"张老师","cdmc":"A201","jcs":"3-4","xqj":"3","zcd":"2周"},
            {"kcmc":"大学英语","kcbh":"ENG101","jxbmc":"英语1班","xm":"王老师","cdmc":"C301","jcs":"1-2","xqj":"2","zcd":"待定"},
            {"kcmc":"大学体育","kcbh":"PE101","jxbmc":"体育1班","xm":"赵老师","xqj":"4","jcs":"1-2","zcd":"1-2周"}
        ]}"""
        // 全学期成绩分页：totalResult=3，第一页 2 条、第二页 1 条（字段名取自真实正方成绩 grid JS）
        val gradesPage1 = """{"totalResult":3,"items":[
            {"kcmc":"操作系统","kch":"CS301","cj":"92","jd":"4.0","xf":"3.0","xnmmc":"2025-2026","xqmmc":"1","xnm":"2025","xqm":"3","kcxzmc":"必修","kclbmc":"专业课"},
            {"kcmc":"高等数学","kch":"MATH101","cj":"88","jd":"3.7","xf":"5.0","xnmmc":"2025-2026","xqmmc":"2","xnm":"2025","xqm":"12","kcxzmc":"必修","kclbmc":"公共基础"}
        ]}"""
        val gradesPage2 = """{"totalResult":3,"items":[
            {"kcmc":"大学英语","kch":"ENG101","cj":"优秀","jd":"4.5","xf":"2.0","xnmmc":"2026-2027","xqmmc":"1","xnm":"2026","xqm":"3","kcxzmc":"选修","kclbmc":"通识"}
        ]}"""
        val examsJson = """{"totalResult":1,"items":[{"kcmc":"操作系统","ksmc":"期末考试","kssj":"2026-01-05 08:00","cdmc":"B101","zwh":"12"}]}"""
        val gradeBodies = mutableListOf<String>()

        val exHandler: (Req) -> HttpResult? = { r ->
            val cookie = r.headers["Cookie"].orEmpty()
            when {
                r.url.endsWith("/enclient/api/users/client/auth/generateKey") ->
                    HttpResult(
                        200,
                        """{"code":200,"data":{"enToken":"a-b-$loginKey"}}""".encodeToByteArray(),
                        setCookies = listOf("access_token=tok1; Path=/"),
                        finalUrl = r.url,
                    )

                r.url.endsWith("/enclient/api/users/auth/login") -> {
                    val body = r.body.orEmpty()
                    assertTrue(body.contains("\"account\":\"$username\""), body)
                    assertTrue(body.contains("\"passwd\":\"$expectedEnlinkPasswd\""), "enlink 密码应为动态 key AES-CBC 加密后的 Base64：$body")
                    assertTrue(body.contains("\"remember\":\"false\"") && body.contains("\"autoLogin\":\"false\""), body)
                    assertEquals("Bearer a-b-$loginKey", r.headers["Authorization"])
                    HttpResult(
                        200,
                        """{"code":200,"data":{"token":"T"},"messages":"OK"}""".encodeToByteArray(),
                        setCookies = listOf("access_token=en1; Path=/"),
                        finalUrl = r.url,
                    )
                }

                // SSO 入口第一跳：302 自循环并种下 GUESTSESSIONID；下一跳必须带上它才给 CAS 页
                r.url == ssoEntry && !cookie.contains("GUESTSESSIONID=gs1") ->
                    HttpResult(
                        302, ByteArray(0),
                        setCookies = listOf("GUESTSESSIONID=gs1; Path=/"),
                        finalUrl = r.url,
                        location = "/http/webvpn3146b55e2aeee09087ebc4ebe6dbd770/sso/jziotlogin",
                    )

                r.url == ssoEntry -> {
                    assertTrue(cookie.contains("access_token=en1") && cookie.contains("GUESTSESSIONID=gs1"), "SSO 跳转需带上已吸收的 Cookie：$cookie")
                    HttpResult(200, casHtml.encodeToByteArray(), setCookies = listOf("vpn_timestamp=1"), finalUrl = casUrl)
                }

                r.url == casUrl -> {
                    val form = r.body.orEmpty().split('&').associate { pair ->
                        val key = pair.substringBefore('=')
                        key to java.net.URLDecoder.decode(pair.substringAfter('='), "UTF-8")
                    }
                    assertEquals(username, form["username"])
                    assertEquals("userNameLogin", form["cllt"])
                    assertEquals("generalLogin", form["dllt"])
                    assertEquals("submit", form["_eventId"])
                    assertEquals("e1s1", form["execution"])
                    assertEquals("1", form["rmShown"])
                    assertEquals(form["password"], form["saltPassword"])
                    assertTrue(cookie.contains("GUESTSESSIONID=gs1"), "CAS 提交需带 SSO 跳转种下的 Cookie：$cookie")
                    // 验证 CAS 密文：randomString(64) + 密码，key=salt，IV 随机（这里用全零 IV 解，首块乱码但 64 字节之后必须还原出密码）
                    val plain = CampusCrypto.aesCbcDecrypt(
                        CampusCrypto.base64Decode(form["password"].orEmpty()),
                        casSalt.encodeToByteArray(),
                        ByteArray(16),
                    )
                    assertEquals(password, plain.copyOfRange(64, plain.size).decodeToString())
                    val prefixTail = plain.copyOfRange(16, 64).decodeToString()
                    assertEquals(48, prefixTail.length, "64 字符随机前缀应全由 aesChars 组成")
                    assertTrue(prefixTail.all { it in aesChars }, "前缀字符应在 encrypt.js 的 randomString 字符集内：$prefixTail")
                    HttpResult(
                        302, ByteArray(0),
                        setCookies = listOf("CASCOOKIE=c1; Path=/"),
                        finalUrl = r.url,
                        location = ticketUrl,
                    )
                }

                r.url == ticketUrl -> {
                    assertTrue(cookie.contains("CASCOOKIE=c1"), "ticket 跳转需带上 CAS 种下的 Cookie：$cookie")
                    HttpResult(302, ByteArray(0), setCookies = listOf("route=r1; Path=/"), finalUrl = r.url, location = indexMenuUrl)
                }

                r.url == indexMenuUrl ->
                    HttpResult(
                        200,
                        "<html><title>教学管理信息服务平台</title><script>index_initMenu</script><div>我的应用</div></html>".encodeToByteArray(),
                        finalUrl = r.url,
                    )

                else -> null
            }
        }
        val http = FakeHttp({ r ->
            when {
                r.url.contains("xskbcx_cxXskbcxIndex.html") -> {
                    val c = r.headers["Cookie"].orEmpty()
                    assertTrue(c.contains("route=r1") && c.contains("GUESTSESSIONID=gs1"), "登录后的会话 Cookie 应沿用到教务请求：$c")
                    indexHtml
                }
                r.url.contains("xskbcxZccx_cxZcByXnxq.html") -> weekJson
                r.url.contains("xskbcx_cxXsgrkb.html") -> kbJson
                r.url.contains("cjcx_cxXsgrcj.html") -> {
                    val body = r.body.orEmpty()
                    gradeBodies += body
                    val c = r.headers["Cookie"].orEmpty()
                    assertTrue(c.contains("access_token=en1") && c.contains("route=r1") && c.contains("CASCOOKIE=c1"), "成绩查询应复用登录会话 Cookie：$c")
                    assertTrue(Regex("(^|&)xnm=(&|$)").containsMatchIn(body), "全学期成绩查询应清空 xnm：$body")
                    assertTrue(Regex("(^|&)xqm=(&|$)").containsMatchIn(body), "全学期成绩查询应清空 xqm：$body")
                    assertTrue(body.contains("queryModel.showCount=100"), "每页应取 100 条：$body")
                    when (Regex("queryModel\\.currentPage=(\\d+)").find(body)?.groupValues?.get(1)) {
                        "1" -> gradesPage1
                        "2" -> gradesPage2
                        else -> "404"
                    }
                }
                r.url.contains("kscx_cxXsksxxIndex.html") -> {
                    val body = r.body.orEmpty()
                    val c = r.headers["Cookie"].orEmpty()
                    assertTrue(c.contains("access_token=en1") && c.contains("route=r1"), "考试查询应复用登录会话 Cookie：$c")
                    assertTrue(body.contains("xnm=$autoYear") && body.contains("xqm=$autoTerm"), "考试按自动推断的当前学期查询：$body")
                    examsJson
                }
                else -> "404"
            }
        })
        http.exHandler = exHandler
        val creds = credentials(pack, mapOf(
            "username" to username,
            "password" to password,
            "baseUrl" to baseUrl,
        ))
        val runtime = CampusPackRuntime(http, sessionCache = CampusSessionCache())

        // 1) 账号密码自动登录 + prepare（下拉选项识别 + 校历）
        runtime.testLogin(pack, creds)

        // 2) 课表同步：自动学期按日期推断（忽略页面默认选中的 2025/3），总周数与开学日来自校历
        val (courses, result) = runtime.syncTimetable(pack, creds)
        assertEquals("$autoYear-$autoTerm", result.term)
        assertEquals(2, result.totalWeeks)
        assertEquals("2026-09-01", result.startDate)

        // 3) 合并后的两门课程：相邻节次合并 + 同节次不同周次合并（单双周并集）+ 坏周次分段跳过
        assertEquals(2, courses.size, "courses=$courses")
        val os = courses.single { it.name == "操作系统" }
        assertEquals(1, os.dayOfWeek)
        assertEquals(1, os.startSection)
        assertEquals(4, os.endSection, "1-2 与 3-4 相邻节次应合并为 1-4")
        assertEquals(listOf(1, 2), os.selectedWeeks)
        assertEquals("李老师", os.teacher)
        assertEquals("B101", os.classroom)
        val math = courses.single { it.name == "高等数学" }
        assertEquals(3, math.dayOfWeek)
        assertEquals(3, math.startSection)
        assertEquals(4, math.endSection)
        assertEquals(listOf(1, 2), math.selectedWeeks, "单周与双周应合并周次并集，且不因 kcbh/jxbmc 不同拆卡")
        assertEquals("张老师", math.teacher)
        assertEquals("A201", math.classroom)
        assertTrue(courses.none { it.name == "大学英语" }, "整行周次不可识别应被跳过")
        assertTrue(courses.none { it.name == "大学体育" }, "缺教室等必需字段的行应被跳过")

        // code / group 不在 Course 模型外露，经行映射表达式对原始行校验
        val timetableSpec = pack.timetableCapability() ?: error("lyu timetable missing")
        val rowSpec = timetableSpec.row
        val osRow = mapOf(
            "kcmc" to "操作系统", "kcbh" to "CS301", "jxbmc" to "计算机1班",
            "xm" to "李老师", "cdmc" to "B101", "jcs" to "1-2", "xqj" to "1", "zcd" to "1-2周",
        )
        // 与原脚本字段集对齐：row 不取 code/group，合并键只看 name/teacher/room/day/sections/weeks
        assertEquals("", (rowSpec.code.eval(mapOf("row" to osRow), pack.defs) as? String).orEmpty())
        assertEquals("", (rowSpec.group.eval(mapOf("row" to osRow), pack.defs) as? String).orEmpty())

        // 4) 课表请求 URL / 表单 / 会话 Cookie 头
        val kbReq = http.requests.first { it.url.contains("xskbcx_cxXsgrkb.html") }
        assertTrue(kbReq.url.contains("$baseUrl/kbcx/xskbcx_cxXsgrkb.html"), kbReq.url)
        assertTrue(kbReq.url.contains("gnmkdm=N2151"), kbReq.url)
        assertTrue(kbReq.body.orEmpty().contains("xnm=$autoYear"), kbReq.body)
        assertTrue(kbReq.body.orEmpty().contains("xqm=$autoTerm"), kbReq.body)
        assertTrue(kbReq.body.orEmpty().contains("kzlx=ck"), kbReq.body)
        val kbCookie = kbReq.headers["Cookie"].orEmpty()
        assertTrue(kbCookie.contains("access_token=en1") && kbCookie.contains("route=r1") && kbCookie.contains("CASCOOKIE=c1"), kbCookie)

        // 5) 全学期成绩记录（分页合并 2 页共 3 条）与跨学期学分汇总
        val grades = runtime.loadRecords(pack, pack.recordsCapabilities().first { it.id == "grades" }, creds)
        assertEquals(3, grades.size, "grades=$grades")
        val grade = grades.single { it.title == "操作系统" }
        assertEquals("92", grade.fields["score"])
        assertEquals("3.0", grade.fields["credits"])
        assertEquals("4.0", grade.fields["gpa"])
        assertEquals("2025-2026 1", grade.fields["term"])
        assertEquals("必修", grade.fields["type"])
        assertEquals("专业课", grade.fields["category"])
        val english = grades.single { it.title == "大学英语" }
        assertEquals("优秀", english.fields["score"])
        assertEquals("2026-2027 1", english.fields["term"])
        assertEquals(listOf("1", "2"), gradeBodies.map { Regex("queryModel\\.currentPage=(\\d+)").find(it)?.groupValues?.get(1).orEmpty() })
        val credits = CampusCredits.summarize(grades)
        assertEquals(10.0, credits.earned, "跨学期已修学分应为 3.0 + 5.0 + 2.0")
        assertEquals(10.0, credits.total)
        assertEquals(3, credits.courseCount)

        // 6) 考试记录（当前自动学期）
        val exams = runtime.loadRecords(pack, pack.recordsCapabilities().first { it.id == "exams" }, creds)
        assertEquals(1, exams.size)
        val exam = exams.single()
        assertEquals("期末考试", exam.fields["examName"])
        assertTrue(exam.fields["time"].orEmpty().contains("2026-01-05"))
        assertEquals("B101", exam.fields["location"])
        assertEquals("12", exam.fields["seat"])

        // 7) 登录步骤：generateKey(无 Cookie) → enlink login → SSO 两跳（302 吸收 Cookie 后重发）→ CAS → ticket → 菜单页
        val loginRequests = http.requests.takeWhile { it.url != indexMenuUrl } + http.requests.first { it.url == indexMenuUrl }
        assertEquals(
            listOf(
                "https://sdp.lyu.edu.cn/enclient/api/users/client/auth/generateKey",
                "https://sdp.lyu.edu.cn/enclient/api/users/auth/login",
                ssoEntry, ssoEntry, casUrl, ticketUrl, indexMenuUrl,
            ),
            loginRequests.map { it.url },
        )
        assertEquals("GET", loginRequests[3].method)
        assertEquals("POST", loginRequests[4].method)
        assertEquals("GET", loginRequests[5].method)
        assertTrue(loginRequests[3].headers["Cookie"].orEmpty().contains("GUESTSESSIONID=gs1"))

        // 8) testLogin + syncTimetable + grades + exams 在同一会话缓存内只登录一次
        assertEquals(1, http.requests.count { it.url.endsWith("/enclient/api/users/client/auth/generateKey") }, "同一轮刷新应只登录一次")
        assertEquals(1, http.requests.count { it.url.endsWith("/enclient/api/users/auth/login") }, "同一轮刷新应只登录一次")
    }

    @Test
    fun lyuAutoTermFallsBackToOtherCandidateSemesterWhenPrimaryEmpty() = runTest {
        val pack = pack("lyu")
        val urls = LyuTestUrls()
        val (autoYear, autoTerm) = expectedAutoTerm()
        val otherTerm = if (autoTerm == "3") "12" else "3"
        val loginKey = "0123456789abcdef"
        val casSalt = "SALT1234567890ab"
        val casHtml = """<html><body><form><input type="hidden" id="execution" name="execution" value="e1s1" /><input type="hidden" id="pwdEncryptSalt" value="$casSalt" /></form></body></html>"""
        // 页面默认选中的是另一个学期；自动模式仍先按日期推断，且候选来自 select#xqm 的全部有效选项
        val indexHtml = """
            <select id="xnm">
              <option value="2024">2024-2025</option>
              <option value="2025" selected="selected">2025-2026</option>
            </select>
            <select id="xqm">
              <option value="">全部</option>
              <option value="3">1</option>
              <option value="12" selected="selected">2</option>
            </select>
        """.trimIndent()
        val weekJson = """[{"zcmc":"第一周","zs":"1","rq":"2026-09-01/周一"},{"zcmc":"第二周","zs":"2","rq":"2026-09-08/周一"}]"""
        val kbFallback = """{"kbList":[{"kcmc":"离散数学","xm":"孙老师","cdmc":"C303","jcs":"1-2","xqj":"2","zcd":"1-2周"}]}"""
        val timetableBodies = mutableListOf<String>()
        val calendarBodies = mutableListOf<String>()
        var loginCount = 0
        val exHandler = lyuLoginExHandler(urls, loginKey, casHtml) { loginCount++ }
        val http = FakeHttp({ r ->
            when {
                r.url.contains("xskbcx_cxXskbcxIndex.html") -> indexHtml
                r.url.contains("xskbcxZccx_cxZcByXnxq.html") -> {
                    calendarBodies += r.body.orEmpty()
                    weekJson
                }
                r.url.contains("xskbcx_cxXsgrkb.html") -> {
                    val body = r.body.orEmpty()
                    timetableBodies += body
                    val xqm = Regex("(^|&)xqm=([^&]*)").find(body)?.groupValues?.get(2).orEmpty()
                    if (xqm == autoTerm) """{"kbList":[]}""" else kbFallback
                }
                else -> "404"
            }
        })
        http.exHandler = exHandler
        val creds = credentials(pack, mapOf(
            "username" to "20250002",
            "password" to "FallbackTest1!",
            "baseUrl" to urls.baseUrl,
        ))
        val runtime = CampusPackRuntime(http, sessionCache = CampusSessionCache())
        val (courses, result) = runtime.syncTimetable(pack, creds)
        assertEquals("$autoYear-$otherTerm", result.term, "主学期空课表时应回退到 select#xqm 候选学期")
        val course = courses.single()
        assertEquals("离散数学", course.name)
        assertEquals(2, course.dayOfWeek)
        assertEquals(1, course.startSection)
        assertEquals(2, course.endSection)
        assertEquals(2, timetableBodies.size, "应先查自动推断学期，再查候选学期：$timetableBodies")
        assertTrue(timetableBodies[0].contains("xnm=$autoYear") && timetableBodies[0].contains("xqm=$autoTerm"), timetableBodies[0])
        assertTrue(timetableBodies[1].contains("xnm=$autoYear") && timetableBodies[1].contains("xqm=$otherTerm"), timetableBodies[1])
        assertEquals(2, calendarBodies.size, "回退学期应重跑预请求（校历按候选学期重取）")
        assertTrue(calendarBodies[1].contains("xnm=$autoYear") && calendarBodies[1].contains("xqm=$otherTerm"), calendarBodies[1])
        assertEquals("2026-09-01", result.startDate)
        assertEquals(1, loginCount, "同一次同步内的回退不重复登录")
    }

    @Test
    fun lyuTotalWeeksDerivedFromCalendarNotCourseMaxWeek() = runTest {
        val pack = pack("lyu")
        val urls = LyuTestUrls()
        val (autoYear, autoTerm) = expectedAutoTerm()
        val loginKey = "0123456789abcdef"
        val casSalt = "SALT1234567890ab"
        val casHtml = """<html><body><form><input type="hidden" id="execution" name="execution" value="e1s1" /><input type="hidden" id="pwdEncryptSalt" value="$casSalt" /></form></body></html>"""
        val indexHtml = """
            <select id="xnm"><option value="2026" selected="selected">2026-2027</option></select>
            <select id="xqm"><option value="3" selected="selected">1</option><option value="12">2</option></select>
        """.trimIndent()
        // 校历 20 周，但课程只上到 18 周：总周数应取校历的 20，而不是课程最大周次 18
        val weekJson = (1..20).joinToString(",", "[", "]") {
            """{"zcmc":"第${it}周","zs":"$it","rq":"2026-09-${"%02d".format((it - 1) % 28 + 1)}/周一"}"""
        }
        val kbJson = """{"kbList":[{"kcmc":"大学物理","xm":"周老师","cdmc":"D404","jcs":"3-4","xqj":"3","zcd":"1-18周"}]}"""
        val exHandler = lyuLoginExHandler(urls, loginKey, casHtml)
        val http = FakeHttp({ r ->
            when {
                r.url.contains("xskbcx_cxXskbcxIndex.html") -> indexHtml
                r.url.contains("xskbcxZccx_cxZcByXnxq.html") -> weekJson
                r.url.contains("xskbcx_cxXsgrkb.html") -> kbJson
                else -> "404"
            }
        })
        http.exHandler = exHandler
        val creds = credentials(pack, mapOf(
            "username" to "20250003",
            "password" to "CalendarTest1!",
            "baseUrl" to urls.baseUrl,
        ))
        val runtime = CampusPackRuntime(http, sessionCache = CampusSessionCache())
        val (courses, result) = runtime.syncTimetable(pack, creds)
        assertEquals("$autoYear-$autoTerm", result.term)
        assertEquals(20, result.totalWeeks, "总周数应来自校历周数，而非课程最大周次")
        val course = courses.single()
        assertEquals("大学物理", course.name)
        assertEquals((1..18).toList(), course.selectedWeeks)
        assertTrue(calendarBodiesMatch(http, "xnm=$autoYear", "xqm=$autoTerm"), "校历预请求应使用自动推断的学年学期")
    }

    private fun calendarBodiesMatch(http: FakeHttp, vararg parts: String): Boolean {
        val body = http.requests.firstOrNull { it.url.contains("xskbcxZccx_cxZcByXnxq.html") }?.body.orEmpty()
        return parts.all { body.contains(it) }
    }

    // ── XUPT（西安邮电大学：正方 V9 + 派拉 esc-sso RSA 加密 + CAS service 回跳）──
    // RSA 测试密钥与 CampusCryptoExprTest 相同（离线生成的 1024 位密钥，与真实学校无关）。

    private val xuptTestSpki =
        "MIGeMA0GCSqGSIb3DQEBAQUAA4GMADCBiAKBgHV+vXPY7uVe0nt4KaPrU3D6SMG1X2N/svKCwwD55DOb3abbf2fmkY64WXShEIBnuyHyvC4QG+8l8wSrr06JnYRLyChT4y5gf2loqkq7k5vuOFJC7fwxVaEIhhU84hGvzux24FZrM6jvY42+rV9z4VZpRQ/rnzlbe+jTwjKaLfq1AgMBAAE="
    private val xuptTestModulusHex =
        "757ebd73d8eee55ed27b7829a3eb5370fa48c1b55f637fb2f282c300f9e4339bdda6db7f67e6918eb85974a1108067bb21f2bc2e101bef25f304abaf4e899d844bc82853e32e607f6968aa4abb939bee385242edfc3155a10886153ce211afceec76e0566b33a8ef638dbead5f73e15669450feb9f395b7be8d3c2329a2dfab5"
    private val xuptTestPrivateExponentHex =
        "3f0300817f86e7360a35b344c9a72bf1bc1886e2494ce8304504c1a5e55e701b182d232c59c17ab08ac756d8062c86f50208d6c8f154b9d5a5560ce9107a97219c8398680d9ab636985865884f2fb98ba3fca97993616f798972852145a0b500e1094f2b789999b26e05dc63ddd6654b5fbc0dd7981dbc822289c29401e5af85"

    private class XuptTestUrls {
        val baseUrl = "https://zfjw.xupt.edu.cn/jwglxt"
        val ssoEntry = "https://zfjw.xupt.edu.cn/sso/xiyoulogin"
        val authLogin = "https://auth.xupt.edu.cn/esc-sso/login?service=" + java.net.URLEncoder.encode(ssoEntry, "UTF-8")
        val loginPage = "https://auth.xupt.edu.cn/esc-sso/login/page"
        val policyUrl = "https://auth.xupt.edu.cn/esc-sso/api/v3/auth/policy"
        val doLoginUrl = "https://auth.xupt.edu.cn/esc-sso/api/v3/auth/doLogin"
        val ticketUrl = "$ssoEntry?ticket=ST-1"
        val indexMenuUrl = "$baseUrl/xtgl/index_initMenu.html"
    }

    /** 最小可用的 xupt 登录链：sso 入口 → esc-sso login?service → 登录页；登录后 CAS 回跳带 ticket。 */
    private fun xuptLoginExHandler(
        urls: XuptTestUrls,
        loginHtml: String,
        loggedIn: () -> Boolean,
    ): (Req) -> HttpResult? = { r ->
        val cookie = r.headers["Cookie"].orEmpty()
        when {
            r.url == urls.ssoEntry && !cookie.contains("route=r1") ->
                HttpResult(
                    302, ByteArray(0),
                    setCookies = listOf("route=r1; Path=/"),
                    finalUrl = r.url,
                    location = urls.authLogin,
                )
            r.url == urls.authLogin && !loggedIn() ->
                HttpResult(
                    302, ByteArray(0),
                    setCookies = listOf("SESSION=s1; Path=/esc-sso"),
                    finalUrl = r.url,
                    location = urls.loginPage,
                )
            r.url == urls.loginPage ->
                HttpResult(200, loginHtml.encodeToByteArray(), finalUrl = r.url)
            r.url == urls.authLogin && loggedIn() ->
                HttpResult(302, ByteArray(0), finalUrl = r.url, location = urls.ticketUrl)
            r.url == urls.ticketUrl ->
                HttpResult(
                    302, ByteArray(0),
                    setCookies = listOf("JSESSIONID=j1; Path=/jwglxt"),
                    finalUrl = r.url,
                    location = urls.indexMenuUrl,
                )
            r.url == urls.indexMenuUrl ->
                HttpResult(
                    200,
                    "<html><title>教学管理信息服务平台</title><script>index_initMenu</script><div>我的应用</div></html>".encodeToByteArray(),
                    finalUrl = r.url,
                )
            else -> null
        }
    }

    /** doLogin 请求体校验：嵌套 JSON（bodyJson）+ RSA 密文可用测试私钥还原 + 同次 policy 的 publicKeyId。 */
    private fun xuptAssertDoLogin(r: Req, username: String, password: String) {
        val body = r.body.orEmpty()
        assertTrue(body.contains("\"authType\":\"webLocalAuth\""), body)
        assertTrue(body.contains("\"dataField\":{"), "doLogin 应为嵌套 JSON（bodyJson）：$body")
        assertTrue(body.contains("\"username\":\"$username\""), body)
        assertTrue(body.contains("\"publicKeyId\":\"kid-1\""), "publicKeyId 必须取自同次 policy 响应：$body")
        assertTrue(r.headers["Cookie"].orEmpty().contains("SESSION=s1"), "doLogin 需带登录页种下的 SESSION：${r.headers}")
        val cipherB64 = Regex("\"password\":\"([^\"]+)\"").find(body)?.groupValues?.get(1).orEmpty()
        assertTrue(cipherB64.isNotEmpty(), "缺少 RSA 密文：$body")
        val emTail = CampusCrypto.rsaRawModPow(
            CampusCrypto.base64Decode(cipherB64),
            CampusCrypto.hexDecode(xuptTestModulusHex),
            CampusCrypto.hexDecode(xuptTestPrivateExponentHex),
        )
        val em = byteArrayOf(0) + emTail
        assertEquals(2, em[1].toInt(), "PKCS#1 v1.5 块类型应为 02")
        var sep = -1
        for (i in 2 until em.size) {
            if (em[i].toInt() == 0) { sep = i; break }
        }
        assertTrue(sep >= 10, "PS 至少 8 字节")
        assertEquals(password, em.copyOfRange(sep + 1, em.size).decodeToString(), "RSA 密文应还原出原始密码")
    }

    @Test
    fun xuptLogsInWithRsaCasAndSyncsTimetableAndRecords() = runTest {
        val pack = pack("xupt")
        val urls = XuptTestUrls()
        val username = "13800000000"
        val password = "XuptTest#2026"
        val (autoYear, autoTerm) = expectedAutoTerm()
        var doLoginDone = false
        val loginHtml = """<html><head><title>西安邮电大学统一身份认证</title></head><body><div data-login-button="true">账号登录</div></body></html>"""
        // 页面默认选中值与日期推断冲突（页面 2025/3），自动模式应优先按日期推断
        val indexHtml = """
            <select id="xnm">
              <option value="2024">2024-2025</option>
              <option value="2025" selected="selected">2025-2026</option>
            </select>
            <select id="xqm">
              <option value="12">12</option>
              <option value="3" selected="selected">3</option>
              <option value="16">16</option>
            </select>
        """.trimIndent()
        val weekJson = """[{"zs":"1","rq":"2026-08-31/周一"},{"zs":"2","rq":"2026-09-07/周一"}]"""
        val rjcJson = """[{"jcmc":"1","qssj":"08:00","jssj":"08:50"},{"jcmc":"2","qssj":"08:55","jssj":"09:45"}]"""
        // 与 resources/XUPT/xupt.js 语义对齐的混合课表：
        // - 操作系统两行同教师/教室/天/周次，jcor 1-2 与 3-4 相邻 → 合并 1-4（坏分段跳过）
        // - 高等数学两行同教师/教室/天/节次，kch 不同但周次单[1]与[2] → 周次并集 [1,2]
        // - 大学英语周次全坏 → 丢弃；大学体育 cdmc=未排地点 → 保留且教室置空（xupt.js 不要求教室/教师）
        // - 军事理论缺 xm → 仍保留（教师可空）
        val kbJson = """{"kbList":[
            {"kcmc":"操作系统","kch":"CS301","jxbmc":"计算机1班","xm":"李老师","cdmc":"B101","jcor":"1-2","xqj":"1","zcd":"1-2周,坏分段","xqmc":"长安校区西区"},
            {"kcmc":"操作系统","kch":"CS301","jxbmc":"计算机1班","xm":"李老师","cdmc":"B101","jcor":"3-4","xqj":"1","zcd":"1-2周,待定","xqmc":"长安校区西区"},
            {"kcmc":"高等数学","kch":"MATH101","xm":"张老师","cdmc":"A201","jcor":"3-4","xqj":"3","zcd":"1-2周(单)"},
            {"kcmc":"高等数学","kch":"MATH102","xm":"张老师","cdmc":"A201","jcor":"3-4","xqj":"3","zcd":"2周"},
            {"kcmc":"大学英语","kch":"ENG101","xm":"王老师","cdmc":"C301","jcor":"1-2","xqj":"2","zcd":"待定"},
            {"kcmc":"大学体育","kch":"PE101","xm":"赵老师","cdmc":"未排地点","jcor":"1-2","xqj":"4","zcd":"1-2周"},
            {"kcmc":"军事理论","kch":"MIL101","cdmc":"D101","jcor":"5-6","xqj":"5","zcd":"1周"}
        ]}"""
        val gradesPage1 = """{"totalResult":3,"items":[
            {"kcmc":"操作系统","kch":"CS301","cj":"92","jd":"4.0","xf":"3.0","xnmmc":"2025-2026","xqmmc":"1","kcxzmc":"必修","kclbmc":"专业课"},
            {"kcmc":"高等数学","kch":"MATH101","cj":"88","jd":"3.7","xf":"5.0","xnmmc":"2025-2026","xqmmc":"2","kcxzmc":"必修","kclbmc":"公共基础"}
        ]}"""
        val gradesPage2 = """{"totalResult":3,"items":[
            {"kcmc":"大学英语","kch":"ENG101","cj":"优秀","jd":"4.5","xf":"2.0","xnmmc":"2026-2027","xqmmc":"1","kcxzmc":"选修","kclbmc":"通识"}
        ]}"""
        val examsJson = """{"totalResult":1,"items":[{"kcmc":"操作系统","ksmc":"期末考试","kssj":"2027-01-05 08:00","cdmc":"B101","zwh":"12"}]}"""
        val gradeBodies = mutableListOf<String>()

        val http = FakeHttp({ r ->
            when {
                r.url == urls.policyUrl ->
                    """{"code":"0","data":{"param":{"publicKey":"$xuptTestSpki","publicKeyId":"kid-1"}}}"""
                r.url == urls.doLoginUrl -> {
                    xuptAssertDoLogin(r, username, password)
                    doLoginDone = true
                    """{"code":"0","msg":"success","data":{"redirect":"/esc-sso/login","failedLogins":0}}"""
                }
                r.url.contains("xskbcx_cxXskbcxIndex.html") -> {
                    val c = r.headers["Cookie"].orEmpty()
                    assertTrue(c.contains("JSESSIONID=j1") && c.contains("route=r1"), "登录后会话 Cookie 应沿用到教务请求：$c")
                    indexHtml
                }
                r.url.contains("xskbcxZccx_cxZcByXnxq.html") -> weekJson
                r.url.contains("xskbcx_cxRjc.html") -> rjcJson
                r.url.contains("xskbcx_cxXsgrkb.html") -> kbJson
                r.url.contains("cjcx_cxXsgrcj.html") -> {
                    val body = r.body.orEmpty()
                    gradeBodies += body
                    assertTrue(r.headers["Cookie"].orEmpty().contains("JSESSIONID=j1"), "成绩查询应复用登录会话 Cookie")
                    assertTrue(Regex("(^|&)xnm=(&|$)").containsMatchIn(body), "全学期成绩查询应清空 xnm：$body")
                    assertTrue(Regex("(^|&)xqm=(&|$)").containsMatchIn(body), "全学期成绩查询应清空 xqm：$body")
                    assertTrue(body.contains("queryModel.showCount=100"), body)
                    when (Regex("queryModel\\.currentPage=(\\d+)").find(body)?.groupValues?.get(1)) {
                        "1" -> gradesPage1
                        "2" -> gradesPage2
                        else -> "404"
                    }
                }
                r.url.contains("kscx_cxXsksxxIndex.html") -> {
                    val body = r.body.orEmpty()
                    assertTrue(body.contains("xnm=$autoYear") && body.contains("xqm=$autoTerm"), "考试按自动推断学期查询：$body")
                    examsJson
                }
                else -> "404"
            }
        })
        http.exHandler = xuptLoginExHandler(urls, loginHtml) { doLoginDone }
        val creds = credentials(pack, mapOf(
            "username" to username,
            "password" to password,
            "baseUrl" to urls.baseUrl,
        ))
        val runtime = CampusPackRuntime(http, sessionCache = CampusSessionCache())

        // 1) 账号密码自动登录（RSA + CAS）+ prepare（下拉选项 + 校历 + 作息）
        runtime.testLogin(pack, creds)

        // 2) 课表同步：日期推断学期、校历开学日/总周数、作息来自 rjc 接口
        val (courses, result) = runtime.syncTimetable(pack, creds)
        assertEquals("$autoYear-$autoTerm", result.term)
        assertEquals(2, result.totalWeeks)
        assertEquals("2026-08-31", result.startDate)
        assertEquals(2, result.timeSlots.size, "作息应来自 xskbcx_cxRjc 接口：${result.timeSlots}")
        assertEquals(1, result.timeSlots[0].number)
        assertEquals("08:00", result.timeSlots[0].start)
        assertEquals("08:50", result.timeSlots[0].end)

        // 3) 合并语义与 xupt.js 对齐：相邻节次合并、周次并集、坏周次丢弃、未排地点/缺教师保留
        assertEquals(4, courses.size, "courses=$courses")
        val os = courses.single { it.name == "操作系统" }
        assertEquals(1, os.dayOfWeek)
        assertEquals(1, os.startSection)
        assertEquals(4, os.endSection, "jcor 1-2 与 3-4 相邻应合并为 1-4")
        assertEquals(listOf(1, 2), os.selectedWeeks)
        assertEquals("李老师", os.teacher)
        assertEquals("B101", os.classroom)
        val math = courses.single { it.name == "高等数学" }
        assertEquals(listOf(1, 2), math.selectedWeeks, "单双周应合并周次并集，不因 kch 不同拆卡")
        val pe = courses.single { it.name == "大学体育" }
        assertEquals("", pe.classroom, "未排地点应置空但保留课程（xupt.js 语义）")
        assertEquals("赵老师", pe.teacher)
        val mil = courses.single { it.name == "军事理论" }
        assertEquals("", mil.teacher, "xupt.js 不要求教师字段，缺 xm 仍保留")
        assertTrue(courses.none { it.name == "大学英语" }, "整行周次不可识别应被跳过")

        // 4) 课表请求 URL / 表单 / 会话 Cookie
        val kbReq = http.requests.first { it.url.contains("xskbcx_cxXsgrkb.html") }
        assertTrue(kbReq.url.contains("${urls.baseUrl}/kbcx/xskbcx_cxXsgrkb.html"), kbReq.url)
        assertTrue(kbReq.url.contains("gnmkdm=N2151"), kbReq.url)
        assertTrue(kbReq.body.orEmpty().contains("xnm=$autoYear"), kbReq.body)
        assertTrue(kbReq.body.orEmpty().contains("xqm=$autoTerm"), kbReq.body)
        assertTrue(kbReq.body.orEmpty().contains("kzlx=ck"), kbReq.body)
        assertTrue(kbReq.headers["Cookie"].orEmpty().contains("JSESSIONID=j1"), kbReq.headers.toString())

        // 5) 全学期成绩（分页 2 页共 3 条）与跨学期学分汇总
        val grades = runtime.loadRecords(pack, pack.recordsCapabilities().first { it.id == "grades" }, creds)
        assertEquals(3, grades.size, "grades=$grades")
        val grade = grades.single { it.title == "操作系统" }
        assertEquals("92", grade.fields["score"])
        assertEquals("3.0", grade.fields["credits"])
        assertEquals("2025-2026 1", grade.fields["term"])
        assertEquals(listOf("1", "2"), gradeBodies.map { Regex("queryModel\\.currentPage=(\\d+)").find(it)?.groupValues?.get(1).orEmpty() })
        val credits = CampusCredits.summarize(grades)
        assertEquals(10.0, credits.earned)
        assertEquals(3, credits.courseCount)

        // 6) 考试记录（当前自动学期）
        val exams = runtime.loadRecords(pack, pack.recordsCapabilities().first { it.id == "exams" }, creds)
        assertEquals(1, exams.size)
        assertEquals("期末考试", exams.single().fields["examName"])
        assertEquals("B101", exams.single().fields["location"])
        assertEquals("12", exams.single().fields["seat"])

        // 7) 登录请求顺序：sso 入口 → authLogin → 登录页 → policy → doLogin → CAS 回跳 → ticket → 菜单
        val loginRequests = http.requests.takeWhile { it.url != urls.indexMenuUrl } + http.requests.first { it.url == urls.indexMenuUrl }
        assertEquals(
            listOf(urls.ssoEntry, urls.authLogin, urls.loginPage, urls.policyUrl, urls.doLoginUrl, urls.authLogin, urls.ticketUrl, urls.indexMenuUrl),
            loginRequests.map { it.url },
        )
        assertEquals("POST", loginRequests[4].method)
        assertEquals("GET", loginRequests[5].method)
        assertTrue(loginRequests[5].headers["Cookie"].orEmpty().contains("SESSION=s1"), "CAS 回跳需带 esc-sso 会话 Cookie")

        // 8) 同一会话缓存内只登录一次
        assertEquals(1, http.requests.count { it.url == urls.policyUrl }, "同一轮刷新应只登录一次")
        assertEquals(1, http.requests.count { it.url == urls.doLoginUrl }, "同一轮刷新应只登录一次")
    }

    @Test
    fun xuptAutoTermFallsBackToOtherCandidateSemesterWhenPrimaryEmpty() = runTest {
        val pack = pack("xupt")
        val urls = XuptTestUrls()
        val (autoYear, autoTerm) = expectedAutoTerm()
        val otherTerm = if (autoTerm == "3") "12" else "3"
        var doLoginDone = false
        var loginCount = 0
        val loginHtml = "<html><body>西安邮电大学统一身份认证<div data-login-button>账号登录</div></body></html>"
        val indexHtml = """
            <select id="xnm"><option value="2025" selected="selected">2025-2026</option></select>
            <select id="xqm">
              <option value="">全部</option>
              <option value="3">1</option>
              <option value="12" selected="selected">2</option>
            </select>
        """.trimIndent()
        val weekJson = """[{"zs":"1","rq":"2026-08-31/周一"},{"zs":"2","rq":"2026-09-07/周一"}]"""
        val kbFallback = """{"kbList":[{"kcmc":"离散数学","xm":"孙老师","cdmc":"C303","jcor":"1-2","xqj":"2","zcd":"1-2周"}]}"""
        val timetableBodies = mutableListOf<String>()
        val calendarBodies = mutableListOf<String>()
        val http = FakeHttp({ r ->
            when {
                r.url == urls.policyUrl -> """{"code":"0","data":{"param":{"publicKey":"$xuptTestSpki","publicKeyId":"kid-1"}}}"""
                r.url == urls.doLoginUrl -> {
                    loginCount++
                    doLoginDone = true
                    """{"code":"0","msg":"success"}"""
                }
                r.url.contains("xskbcx_cxXskbcxIndex.html") -> indexHtml
                r.url.contains("xskbcxZccx_cxZcByXnxq.html") -> {
                    calendarBodies += r.body.orEmpty()
                    weekJson
                }
                r.url.contains("xskbcx_cxRjc.html") -> "[]"
                r.url.contains("xskbcx_cxXsgrkb.html") -> {
                    val body = r.body.orEmpty()
                    timetableBodies += body
                    val xqm = Regex("(^|&)xqm=([^&]*)").find(body)?.groupValues?.get(2).orEmpty()
                    if (xqm == autoTerm) """{"kbList":[]}""" else kbFallback
                }
                else -> "404"
            }
        })
        http.exHandler = xuptLoginExHandler(urls, loginHtml) { doLoginDone }
        val creds = credentials(pack, mapOf(
            "username" to "13800000001",
            "password" to "XuptFallback#1",
            "baseUrl" to urls.baseUrl,
        ))
        val runtime = CampusPackRuntime(http, sessionCache = CampusSessionCache())
        val (courses, result) = runtime.syncTimetable(pack, creds)
        assertEquals("$autoYear-$otherTerm", result.term, "主学期空课表时应回退到 select#xqm 候选学期")
        assertEquals("离散数学", courses.single().name)
        assertEquals(2, timetableBodies.size, "应先查自动推断学期，再查候选学期：$timetableBodies")
        assertTrue(timetableBodies[0].contains("xnm=$autoYear") && timetableBodies[0].contains("xqm=$autoTerm"), timetableBodies[0])
        assertTrue(timetableBodies[1].contains("xnm=$autoYear") && timetableBodies[1].contains("xqm=$otherTerm"), timetableBodies[1])
        assertEquals(2, calendarBodies.size, "回退学期应重跑预请求（校历按候选学期重取）")
        assertTrue(calendarBodies[1].contains("xnm=$autoYear") && calendarBodies[1].contains("xqm=$otherTerm"), calendarBodies[1])
        assertEquals("2026-08-31", result.startDate)
        assertEquals(1, loginCount, "同一次同步内的回退不重复登录")
    }

    @Test
    fun xuptTotalWeeksDerivedFromCalendarNotCourseMaxWeek() = runTest {
        val pack = pack("xupt")
        val urls = XuptTestUrls()
        val (autoYear, autoTerm) = expectedAutoTerm()
        var doLoginDone = false
        val loginHtml = "<html><body>西安邮电大学统一身份认证</body></html>"
        val indexHtml = """
            <select id="xnm"><option value="2026" selected="selected">2026-2027</option></select>
            <select id="xqm"><option value="3" selected="selected">1</option><option value="12">2</option></select>
        """.trimIndent()
        // 校历 20 周，课程只上到 18 周：总周数取校历 20
        val weekJson = (1..20).joinToString(",", "[", "]") {
            """{"zs":"$it","rq":"2026-08-${"%02d".format((it - 1) % 28 + 1)}/周一"}"""
        }
        val kbJson = """{"kbList":[{"kcmc":"大学物理","xm":"周老师","cdmc":"D404","jcor":"3-4","xqj":"3","zcd":"1-18周"}]}"""
        val http = FakeHttp({ r ->
            when {
                r.url == urls.policyUrl -> """{"code":"0","data":{"param":{"publicKey":"$xuptTestSpki","publicKeyId":"kid-1"}}}"""
                r.url == urls.doLoginUrl -> {
                    doLoginDone = true
                    """{"code":"0","msg":"success"}"""
                }
                r.url.contains("xskbcx_cxXskbcxIndex.html") -> indexHtml
                r.url.contains("xskbcxZccx_cxZcByXnxq.html") -> weekJson
                r.url.contains("xskbcx_cxRjc.html") -> "[]"
                r.url.contains("xskbcx_cxXsgrkb.html") -> kbJson
                else -> "404"
            }
        })
        http.exHandler = xuptLoginExHandler(urls, loginHtml) { doLoginDone }
        val creds = credentials(pack, mapOf(
            "username" to "13800000002",
            "password" to "XuptCalendar#1",
            "baseUrl" to urls.baseUrl,
        ))
        val runtime = CampusPackRuntime(http, sessionCache = CampusSessionCache())
        val (courses, result) = runtime.syncTimetable(pack, creds)
        assertEquals("$autoYear-$autoTerm", result.term)
        assertEquals(20, result.totalWeeks, "总周数应来自校历周数，而非课程最大周次")
        assertEquals((1..18).toList(), courses.single().selectedWeeks)
        assertTrue(calendarBodiesMatch(http, "xnm=$autoYear", "xqm=$autoTerm"), "校历预请求应使用自动推断的学年学期")
    }

    // ── HAUST（树维 EAMS + aTrust WebVPN + CAS RSA）──

    private class HaustTestUrls {
        val eams = "https://jwgl-haust-edu-cn-s.haust.edu.cn/eams"
        val casLogin = "https://cas.haust.edu.cn/cas/login?service=https%3A%2F%2Fvpn.haust.edu.cn%3A443%2Fpassport%2Fv1%2Fauth%2Fcas%3FsfDomain%3Dxkp"
        val publicKey = "https://cas.haust.edu.cn/cas/jwt/publicKey"
        val shortcut = "https://vpn.haust.edu.cn/portal/shortcut.html?source=auth_cas"
        val reportEnv = "https://vpn.haust.edu.cn/controller/v1/public/reportEnv?clientType=SDPBrowserClient&platform=Mac&lang=zh-CN"
        val authCheck = "https://vpn.haust.edu.cn/passport/v1/auth/authCheck?clientType=SDPBrowserClient&platform=Mac&lang=zh-CN"
        val casEams = "https://cas.haust.edu.cn/cas/login?service=https%3A%2F%2Fjwgl-haust-edu-cn-s.haust.edu.cn%2Feams%2Fsso%2Flogin.action"
        val proxy = "https://cas-haust-edu-cn-s.haust.edu.cn"
        val proxyLogin = "$proxy/cas/login?service=" + casEams.substringAfter("service=")
        val ssoTicket = "$eams/sso/login.action?targetUrl=%2FhomeExt.action&ticket=ST-haust-1"
        val home = "$eams/homeExt.action"
    }

    /** CAS 登录表单校验：execution/fp 来自同次登录页，RSA 密文可用测试私钥还原（含末尾标点）。 */
    private fun haustAssertCasPost(r: Req, username: String, password: String) {
        val body = java.net.URLDecoder.decode(r.body.orEmpty(), "UTF-8")
        assertTrue(body.contains("username=$username"), body)
        assertTrue(body.contains("execution=e1") && body.contains("fpVisitorId=fp1"), "execution/fp 必须取自同次登录页：$body")
        assertTrue(body.contains("_eventId=submit") && body.contains("captcha="), body)
        val cipherB64 = Regex("password=__RSA__([^&]+)").find(body)?.groupValues?.get(1).orEmpty()
        assertTrue(cipherB64.isNotEmpty(), "缺少 __RSA__ 前缀密文：$body")
        val emTail = CampusCrypto.rsaRawModPow(
            CampusCrypto.base64Decode(cipherB64),
            CampusCrypto.hexDecode(xuptTestModulusHex),
            CampusCrypto.hexDecode(xuptTestPrivateExponentHex),
        )
        val em = byteArrayOf(0) + emTail
        assertEquals(2, em[1].toInt(), "PKCS#1 v1.5 块类型应为 02")
        var sep = -1
        for (i in 2 until em.size) {
            if (em[i].toInt() == 0) { sep = i; break }
        }
        assertTrue(sep >= 10, "PS 至少 8 字节")
        assertEquals(password, em.copyOfRange(sep + 1, em.size).decodeToString(), "RSA 密文应还原出原始密码（含末尾标点）")
    }

    /**
     * HAUST 全链路 fake：CAS 登录页/公钥 → RSA 登录 302 shortcut（种 TGC）→ reportEnv/authCheck →
     * loginExt → sso → 代理域独立 CAS 登录 → 带 ticket 302 homeExt（种 JSESSIONID）。
     * 课表/校历按学期 id 分支，供空课表回退用例复用。
     */
    private fun haustHttp(
        urls: HaustTestUrls,
        username: String,
        password: String,
        timetableBySemester: Map<String, String>,
        calendarBySemester: Map<String, String>,
        gradesHtml: String = "",
        examsHtml: String = "",
    ): FakeHttp {
        val loginHtml = """<html><body><form id="fm1"><input type="hidden" name="execution" value="e1"/><input type="hidden" name="fpVisitorId" value="fp1"/></form></body></html>"""
        val pem = "-----BEGIN PUBLIC KEY-----\n$xuptTestSpki\n-----END PUBLIC KEY-----"
        val homeHtml = """<html><body><div id="homeExt">首页</div><a href="logoutExt.action">退出</a><a href="loginExt.action">重新登录</a></body></html>"""
        val semestersJs = """var semesters = {180:{id:180,schoolYear:"2025-2026",name:"1"},200:{id:200,schoolYear:"2025-2026",name:"2"},220:{id:220,schoolYear:"2026-2027",name:"1"},240:{id:240,schoolYear:"2026-2027",name:"2"}};"""
        val idsPage = """<html><script>bg.form.addInput(form, "ids", "546715");</script></html>"""
        var doLoginDone = false
        val http = FakeHttp({ r ->
            val cookie = r.headers["Cookie"].orEmpty()
            when {
                r.url == urls.casLogin && r.method == "GET" -> loginHtml
                r.url == urls.publicKey || r.url == "${urls.proxy}/cas/jwt/publicKey" -> pem
                r.url == urls.reportEnv -> {
                    val body = r.body.orEmpty()
                    assertTrue(body.contains("\"env\":{\"endpoint\":{\"device_id\":"), "reportEnv 应为嵌套 JSON（bodyJson）：$body")
                    assertTrue(body.contains("\"device\":{\"type\":\"browser\"}"), body)
                    val ids = Regex("\"(?:deviceId|device_id)\":\"([0-9a-f]{64})\"").findAll(body).map { it.groupValues[1] }.toList()
                    assertEquals(2, ids.size, "deviceId/device_id 应为同一个 64 位 hex：$body")
                    assertEquals(ids[0], ids[1])
                    """{"code":0,"message":"OK","data":null}"""
                }
                r.url == urls.authCheck -> {
                    assertTrue("TGC=t1" !in cookie, "CAS 主机会话不应转发给 VPN")
                    assertTrue("VPN=v1" in cookie, "authCheck 应携带 VPN 自己的会话")
                    """{"code":0,"message":"成功","data":{"sidTicket":"s1"}}"""
                }
                r.url == "${urls.eams}/dataQuery.action" && r.body.orEmpty().contains("dataType=semesterCalendar") -> semestersJs
                r.url == "${urls.eams}/dataQuery.action" && r.body.orEmpty().contains("dataType=projectId") -> "42"
                r.url == "${urls.eams}/courseTableForStd.action" -> {
                    assertTrue(cookie.contains("JSESSIONID=h1"), "教务请求应复用登录会话 Cookie：$cookie")
                    idsPage
                }
                r.url.startsWith("${urls.eams}/base/calendar-info.action") -> {
                    val sid = Regex("semesterId=(\\d+)").find(r.url)?.groupValues?.get(1).orEmpty()
                    calendarBySemester[sid] ?: "404"
                }
                r.url == "${urls.eams}/courseTableForStd!courseTable.action" -> {
                    val body = r.body.orEmpty()
                    assertTrue(cookie.contains("JSESSIONID=h1"), "课表请求应复用登录会话 Cookie：$cookie")
                    assertTrue(body.contains("setting.kind=std") && body.contains("ids=546715"), body)
                    val sid = Regex("semester\\.id=(\\d+)").find(body)?.groupValues?.get(1).orEmpty()
                    timetableBySemester[sid] ?: "404"
                }
                r.url == "${urls.eams}/teach/grade/course/person!historyCourseGrade.action" -> {
                    assertTrue(cookie.contains("JSESSIONID=h1"), "成绩请求应复用登录会话 Cookie：$cookie")
                    assertTrue(r.body.orEmpty().contains("projectType=MAJOR"), r.body.orEmpty())
                    gradesHtml.ifEmpty { "404" }
                }
                r.url.startsWith("${urls.eams}/stdExamTable!print.action") -> {
                    assertTrue(cookie.contains("JSESSIONID=h1"), "考试请求应复用登录会话 Cookie：$cookie")
                    assertTrue(r.url.contains("semester.id=220") && r.url.contains("project.id=42"), "考试应按学期+项目查询：${r.url}")
                    examsHtml.ifEmpty { "404" }
                }
                else -> "404"
            }
        })
        http.exHandler = { r ->
            val cookie = r.headers["Cookie"].orEmpty()
            when {
                r.url == urls.casLogin && r.method == "POST" -> {
                    haustAssertCasPost(r, username, password)
                    doLoginDone = true
                    HttpResult(302, ByteArray(0), setCookies = listOf("TGC=t1; Path=/cas"), finalUrl = r.url, location = urls.shortcut)
                }
                r.url == urls.shortcut ->
                    HttpResult(200, "<html><script src='shortcut_main.js'></script></html>".encodeToByteArray(),
                        setCookies = listOf("VPN=v1; Path=/; Secure"), finalUrl = r.url)
                r.url == "${urls.eams}/loginExt.action" ->
                    HttpResult(302, ByteArray(0), finalUrl = r.url, location = urls.casEams)
                r.url == urls.casEams -> {
                    assertTrue(cookie.contains("TGC=t1"), "CAS 免登回跳需带 TGC：$cookie")
                    if (doLoginDone) HttpResult(302, ByteArray(0), finalUrl = r.url, location = urls.ssoTicket)
                    else HttpResult(200, loginHtml.encodeToByteArray(), finalUrl = r.url)
                }
                r.url == urls.ssoTicket ->
                    HttpResult(302, ByteArray(0), setCookies = listOf("JSESSIONID=h1; Path=/eams"), finalUrl = r.url, location = urls.home)
                r.url == urls.home ->
                    HttpResult(200, homeHtml.encodeToByteArray(), finalUrl = r.url)
                r.url == "${urls.eams}/sso/login.action" -> {
                    assertTrue(cookie.contains("JSESSIONID=h1"), "sso 复查需带教务会话：$cookie")
                    HttpResult(302, ByteArray(0), finalUrl = r.url, location = urls.proxyLogin)
                }
                r.url == urls.proxyLogin -> {
                    assertTrue(cookie.isEmpty(), "代理域不能继承其他主机的 Cookie")
                    if (r.method == "GET") HttpResult(200, loginHtml.encodeToByteArray(), finalUrl = r.url)
                    else {
                        haustAssertCasPost(r, username, password)
                        HttpResult(302, ByteArray(0), finalUrl = r.url, location = urls.ssoTicket)
                    }
                }
                else -> null
            }
        }
        return http
    }

    private val haustSemester220Timetable = """
        var unitCount = 14;
        table0.marshalTable(1,1,20);
        var teachers = [];
        var actTeachers = [{name:"王平"}];
        index = 4*unitCount+6;
        index += 2;
        table0.activities[index] = new TaskActivity(actTeacherName.join(","),"38483(rjxy_5112042.012)","算法设计与分析<sup style='color:#333fff;'>（双语）</sup>(rjxy_5112042.012)","王平","开元公教4-306多媒体","11111111111111110000","7","8");
        var teachers = [];
        var actTeachers = [{name:"和凌云"}];
        index = 2*unitCount+2;
        table0.activities[index] = new TaskActivity(actTeacherName.join(","),"10120(rjxy_1012049.012)","线性代数B(rjxy_1012049.012)","和凌云","","01010101010100000000","3","4");
        var teachers = [];
        var actTeachers = [{name:"和凌云"}];
        index = 2*unitCount+4;
        table0.activities[index] = new TaskActivity(actTeacherName.join(","),"10120(rjxy_1012049.012)","线性代数B(rjxy_1012049.012)","和凌云","","01010101010100000000","5","6");
        var teachers = [];
        var actTeachers = [{name:"坏课程"}];
        index = 0*unitCount+0;
        table0.activities[index] = new TaskActivity(actTeacherName.join(","),"00000(BAD001)","无效课程(BAD001)","坏课程","X101","00000000000000000000","1","2");
    """.trimIndent()

    @Test
    fun haustLogsInViaWebVpnAndSyncsTimetableGradesExams() = runTest {
        val pack = pack("haust")
        val urls = HaustTestUrls()
        val username = "20260001"
        val password = "HaustTest#2026."
        val gradesHtml = """
            <div class="grid"><table id="grid1" class="gridtable">
            <thead class="gridhead"><tr><th>学年学期</th><th>课程代码</th><th>课程名称</th><th>课程类别</th><th>学分</th><th>过程性成绩</th><th>结果性成绩</th><th>最终</th><th>绩点</th><th>学分绩点</th></tr></thead>
            <tbody>
            <tr><td>2025-2026 1</td><td>rjxy_5112042</td><td>算法设计与分析</td><td>基础教育课程平台</td><td>2.5</td><td>90</td><td>85</td><td>88</td><td>3.8</td><td>9.5</td></tr>
            <tr><td>2025-2026 1</td><td>rjxy_1012049</td><td>线性代数B</td><td>基础教育课程平台</td><td>2.5</td><td>92</td><td>88</td><td>90</td><td>4.0</td><td>10.0</td></tr>
            <tr><td></td><td></td><td>合计</td><td></td><td>5</td><td></td><td></td><td></td><td></td><td>19.5</td></tr>
            </tbody></table></div>
            <table id="other" class="gridtable"><tr><th>统计时间</th><td>2026-12-17</td></tr></table>
        """.trimIndent()
        val examsHtml = """
            <table align="center"><tr><td>姓名:测试</td><td>学号:20260001</td></tr></table>
            <table class="tableStyle" align="center">
            <tr><td class="tableStyleTd">课程序号</td><td class="tableStyleTd">课程名称</td><td class="tableStyleTd">考试类别</td><td class="tableStyleTd">考试日期</td><td class="tableStyleTd">考试地点</td><td class="tableStyleTd">考场座位号</td></tr>
            <tr><td class="tableStyleTd">rjxy_5112042.012</td><td class="tableStyleTd">算法设计与分析</td><td class="tableStyleTd">期末考试</td><td class="tableStyleTd">2027-01-05 08:00</td><td class="tableStyleTd">开元公教4-306</td><td class="tableStyleTd">12</td></tr>
            <tr><td class="tableStyleTd">rjxy_2611001.008</td><td class="tableStyleTd">马克思主义基本原理</td><td class="tableStyleTd">期末考试</td><td class="tableStyleTd"><font color="BBC4C3">时间未安排</font></td><td class="tableStyleTd"><font color="BBC4C3">地点未安排</font></td><td class="tableStyleTd"><font color="BBC4C3">地点未安排</font></td></tr>
            </table>
        """.trimIndent()
        val http = haustHttp(
            urls, username, password,
            timetableBySemester = mapOf("220" to haustSemester220Timetable),
            calendarBySemester = mapOf("220" to "Aug 31, 2026~Jan 17, 2027 (20)"),
            gradesHtml = gradesHtml,
            examsHtml = examsHtml,
        )
        val creds = credentials(pack, mapOf("username" to username, "password" to password))
        val runtime = CampusPackRuntime(http, sessionCache = CampusSessionCache())

        // 1) CAS → WebVPN reportEnv/authCheck → EAMS SSO → 代理域 CAS
        runtime.testLogin(pack, creds)

        // 2) 课表：学期/校历/位图周次/sup 标签/空教室/相邻合并/坏行过滤
        val (courses, result) = runtime.syncTimetable(pack, creds)
        assertEquals("2026-2027-1", result.term)
        assertEquals(20, result.totalWeeks)
        assertEquals("2026-08-31", result.startDate)
        assertEquals(2, courses.size, "courses=$courses")
        val algo = courses.single { it.name.startsWith("算法设计与分析") }
        assertEquals("算法设计与分析（双语）", algo.name, "sup 标签应被剥离且课程名后缀 (code) 应去除")
        assertEquals(5, algo.dayOfWeek, "index=4*unitCount 应为周五，index+=2 干扰项不应计入")
        assertEquals(7, algo.startSection)
        assertEquals(8, algo.endSection)
        assertEquals((1..16).toList(), algo.selectedWeeks, "位图前 16 位为 1 → 1-16 周")
        assertEquals("王平", algo.teacher)
        assertEquals("开元公教4-306多媒体", algo.classroom)
        val math = courses.single { it.name == "线性代数B" }
        assertEquals(3, math.dayOfWeek)
        assertEquals(3, math.startSection)
        assertEquals(6, math.endSection, "3-4 与 5-6 相邻应合并为 3-6")
        assertEquals(listOf(2, 4, 6, 8, 10, 12), math.selectedWeeks, "隔周位图")
        assertEquals("", math.classroom, "空教室应保留为空")

        // 3) 成绩：动态列定位 + 合计行过滤 + 干扰表排除
        val grades = runtime.loadRecords(pack, pack.recordsCapabilities().first { it.id == "grades" }, creds)
        assertEquals(2, grades.size, "grades=$grades")
        assertEquals("算法设计与分析", grades[0].title)
        assertEquals("88", grades[0].fields["score"])
        assertEquals("90 / 85 / 9.5", grades[0].fields["note"])
        assertEquals("2025-2026 1", grades[0].fields["term"])

        // 4) 考试：准考证表（含未排考占位），按学期+项目查询
        val exams = runtime.loadRecords(pack, pack.recordsCapabilities().first { it.id == "exams" }, creds)
        assertEquals(2, exams.size, "exams=$exams")
        assertEquals("算法设计与分析", exams[0].title)
        assertEquals("2027-01-05 08:00", exams[0].fields["time"])
        assertEquals("开元公教4-306", exams[0].fields["location"])
        assertEquals("12", exams[0].fields["seat"])
        assertEquals("期末考试", exams[0].fields["examType"])
        assertEquals("马克思主义基本原理", exams[1].title)
        assertEquals("考试时间地点尚未安排", exams[1].fields["note"])
        assertTrue(!exams[1].fields.containsKey("time"), "未排考不应输出时间字段：${exams[1].fields}")

        // 5) 会话复用：全程只登录一次
        assertEquals(1, http.requests.count { it.method == "POST" && it.url == urls.casLogin }, "会话缓存应避免重复登录")
        assertEquals(1, http.requests.count { it.method == "POST" && it.url == urls.proxyLogin })
    }

    @Test
    fun haustEmptyTimetableFallsBackToCandidateSemester() = runTest {
        val pack = pack("haust")
        val urls = HaustTestUrls()
        val emptyBody = "var unitCount = 14;\ntable0.marshalTable(1,1,20);\nvar teachers = [];"
        val sem200Body = """
            var unitCount = 14;
            table0.marshalTable(1,1,19);
            var teachers = [];
            var actTeachers = [{name:"张老师"}];
            index = 0*unitCount+0;
            table0.activities[index] = new TaskActivity(actTeacherName.join(","),"20001(MATH201)","高等数学(MATH201)","张老师","A101","11111111111111111110","1","2");
        """.trimIndent()
        val http = haustHttp(
            urls, "20260002", "HaustFallback#1",
            timetableBySemester = mapOf("220" to emptyBody, "240" to emptyBody, "200" to sem200Body),
            calendarBySemester = mapOf(
                "220" to "Aug 31, 2026~Jan 17, 2027 (20)",
                "240" to "Mar 1, 2027~Jul 11, 2027 (20)",
                "200" to "Feb 23, 2026~Jul 5, 2026 (19)",
            ),
        )
        val creds = credentials(pack, mapOf("username" to "20260002", "password" to "HaustFallback#1"))
        val runtime = CampusPackRuntime(http, sessionCache = CampusSessionCache())
        val (courses, result) = runtime.syncTimetable(pack, creds)
        assertEquals("2025-2026-2", result.term, "当前学期空课表应回退到上年第 2 学期（候选顺序：同年2→上年2）")
        assertEquals(19, result.totalWeeks)
        assertEquals("2026-02-23", result.startDate)
        assertEquals((1..19).toList(), courses.single().selectedWeeks)
        val semesterPosts = http.requests.count { it.url.endsWith("/dataQuery.action") && it.body.orEmpty().contains("dataType=semesterCalendar") }
        assertTrue(semesterPosts >= 3, "回退应重跑 prepare（初始+候选240+候选200）：$semesterPosts")
        assertEquals(1, http.requests.count { it.method == "POST" && it.url == urls.casLogin }, "回退不应重新登录")
    }
}
