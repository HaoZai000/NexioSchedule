package com.haooz.chedule.data.campus

import com.haooz.chedule.data.InMemoryAppFile
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.platform.AppFiles
import com.haooz.chedule.data.platform.HttpResult
import com.haooz.chedule.data.platform.HttpService
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class CampusPackTest {
    @Test
    fun verifiedLocalPackIsTemporaryAndIsolatesEvenTheSameSchoolId() {
        AppFiles.init(InMemoryAppFile.root())
        AppStorage.init { InMemoryKeyValueStore() }
        val repo = CampusPackRepository.shared
        CampusPackRepository.packFile("demo").writeBytes(packJson.encodeToByteArray())
        AppStorage.store("campus_packs").edit { putStringSet("installed", setOf("demo")) }
        repo.selectPack("demo")
        val saved = mapOf("baseUrl" to "https://example.test", "userId" to "saved", "key" to "fixture")
        CampusPackStore.save("demo", saved)
        val before = CampusPackStore.activeSource()
        val previous = listOf(CampusRecord("saved", emptyList()))
        CampusGradeStore.save(previous)
        CampusCreditsStore.save(previous)
        CampusSyncTime.markSynced(CampusSyncTime.GRADES, 10)
        CampusUpdateStore.setIntervalHours(12)
        CampusUpdateStore.setTargetSchedule("old")
        val oldState = CampusUpdateStore.load()
        val stores = listOf("campus_packs", "campus_update", "campus_grades", "campus_credits", "campus_sync")
        fun snapshot() = stores.associateWith { AppStorage.store(it).all() }
        val original = snapshot()
        try {
            val pack = repo.loadDebugPack(packJson)
            assertTrue(repo.debugValues.isEmpty())
            assertEquals(saved, repo.selectedAccount()?.credentials)
            val local = saved + ("userId" to "temporary")
            repo.saveDebug(pack, local)
            val account = assertNotNull(repo.selectedAccount())
            assertTrue(account.temporary && account.pack === pack && account.local?.sessions !== CampusSessionCache.shared)
            assertEquals(local, account.credentials)
            assertTrue(account.source != before && account.source == CampusPackStore.activeSource())
            assertEquals(saved, CampusPackStore.get("demo"))
            assertTrue(CampusGradeStore.load().isEmpty() && CampusCreditsStore.load().isEmpty())
            assertEquals(0L, CampusSyncTime.lastSyncedAt(CampusSyncTime.GRADES))
            val records = listOf(CampusRecord("temporary", emptyList()))
            CampusGradeStore.save(records)
            CampusCreditsStore.save(records)
            CampusSyncTime.markSynced(CampusSyncTime.GRADES, 30)
            CampusUpdateStore.setIntervalHours(6)
            CampusUpdateStore.setTargetSchedule("manual")
            assertEquals(0, CampusUpdateStore.load().intervalHours)
            assertEquals(records, CampusGradeStore.load())
            assertEquals(records, CampusCreditsStore.load())
            assertEquals(original, snapshot())
            repo.resetDebug(pack)
            assertEquals(saved, repo.selectedAccount()?.credentials)
            repo.closeDebug()
            val other = repo.loadDebugPack(packJson.replace("\"id\":\"demo\"", "\"id\":\"other\""))
            repo.saveDebug(other, local)
            assertEquals("other", repo.selectedPackId())
            assertEquals("demo", CampusPackRepository().selectedPackId())
            assertTrue(CampusGradeStore.load().isEmpty())
        } finally {
            repo.closeDebug()
        }
        assertEquals(before, CampusPackStore.activeSource())
        assertEquals(previous, CampusGradeStore.load())
        assertEquals(previous, CampusCreditsStore.load())
        assertEquals(10L, CampusSyncTime.lastSyncedAt(CampusSyncTime.GRADES))
        assertEquals(oldState, CampusUpdateStore.load())
        assertEquals(original, snapshot())
    }

    @Test
    fun campusSyncOwnershipAndConsent() {
        assertTrue(CampusSyncCoordinator.needsOverwriteConfirmation(true, 1))
        assertEquals(false, CampusSyncCoordinator.needsOverwriteConfirmation(true, 0))
        assertEquals(false, CampusSyncCoordinator.needsOverwriteConfirmation(false, 1))
        for ((short, long) in listOf("fafu" to "fafu_jsxy", "lyu" to "lyu_webvpn", "kingosoft" to "kingosoft_web")) {
            for ((owner, other) in listOf(short to long, long to short)) {
                val course = CampusCourseMerger.prefixFor(owner) + "0123456789abcdef"
                val exam = CampusExamSync.prefixFor(owner) + "0123456789abcdef"
                assertTrue(CampusCourseMerger.owns(course, owner))
                assertTrue(CampusExamSync.owns(exam, owner))
                assertEquals(false, CampusCourseMerger.owns(course, other))
                assertEquals(false, CampusExamSync.owns(exam, other))
            }
        }
    }

    @Test
    fun strictPackAndVersionContract() {
        assertFailsWith<IllegalArgumentException> { CampusPackParser.parsePack(packJson.replace("\"protocol_version\":2,", "")) }
        assertFailsWith<IllegalArgumentException> { CampusPackParser.parsePack(packJson.replace("\"timetable\",\"kind\"", "\"other\",\"kind\"")) }
        assertTrue(CampusPackRepository.newer("1.10.0", "1.9.9"))
        assertEquals(false, CampusPackRepository.newer("1.1.1", "1.1.2"))
        val credentials = CampusPackStore.resolve(CampusPackParser.parsePack(packJson), emptyMap(),
            mapOf("userId" to "sample", "baseUrl" to "https://example.test", "key" to "  x. "))
        assertEquals("  x. ", credentials["key"])
    }

    @Test
    fun failedTimetableCheckStopsBeforeMapping() = runTest {
        val pack = CampusPackParser.parsePack(packJson.replace("\"probe\":true", "\"check\":\"false\",\"error\":\"rejected\",\"probe\":true"))
        val http = FakeHttp { _, _, _ -> "{}" }
        val error = assertFailsWith<IllegalStateException> {
            CampusPackRuntime(http).syncTimetable(pack, mapOf("userId" to "sample", "baseUrl" to "https://example.test"))
        }
        assertEquals("rejected", error.message)
        assertEquals(1, http.requests.size)
    }

    @Test
    fun cachesFollowSelectedAccountAndDebugCannotRemoveInstalledPack() {
        AppFiles.init(InMemoryAppFile.root())
        AppStorage.init { InMemoryKeyValueStore() }
        AppStorage.store("campus_packs").edit { putStringSet("installed", setOf("demo", "other")) }
        val repo = CampusPackRepository.shared
        repo.selectPack("demo")
        CampusPackStore.save("demo", mapOf("userId" to "sample"))
        CampusGradeStore.save(listOf(CampusRecord("sample", emptyList(), emptyMap())))
        repo.selectPack("other")
        assertTrue(CampusGradeStore.load().isEmpty())
        repo.selectPack("demo")
        assertEquals(1, CampusGradeStore.load().size)
        repo.loadDebugPack(packJson)
        assertTrue(repo.debugValues.isEmpty())
        repo.uninstall("demo")
        assertEquals("sample", CampusPackStore.get("demo")["userId"])
        CampusPackStore.save("demo", mapOf("userId" to "new"))
        assertTrue(CampusGradeStore.load().isEmpty())
    }

    @Test
    fun cookieScopeSurvivesSessionSnapshot() = runTest {
        val jar = CookieJar()
        jar.absorb("https://a.example.test/app/login", listOf("a=one; Secure; Path=/app", "b=two; Path=/"))
        val copied = CookieJar(jar.snapshot())
        assertEquals("a=one; b=two", copied.header("https://a.example.test/app/home"))
        assertEquals("b=two", copied.header("https://a.example.test/apple"))
        assertEquals("", copied.header("https://b.example.test/app"))
        assertEquals("", copied.header("http://a.example.test/app"))
        copied.absorb("https://a.example.test/app", listOf("a=gone; Path=/app; Max-Age=0"))
        assertEquals("b=two", copied.header("https://a.example.test/app"))
    }

    @Test
    fun domainCookiesSurviveSnapshotsRenewalAndDeletionAcrossHosts() = runTest {
        val vpn = "https://vpn.school.edu.cn:443/app/login"
        val jw = "https://jw.school.edu.cn/app/home"
        val jar = CookieJar()
        jar.absorb(vpn, listOf(
            "local=one; Path=/",
            "sid=one; Domain=.School.EDU.CN; Path=/app/; Secure",
            "narrow=one; Domain=vpn.school.edu.cn; Path=/",
        ))
        val restored = CookieJar(jar.snapshot())
        assertEquals("sid=one", restored.header(jw))
        assertEquals("sid=one", restored.header("https://school.edu.cn/app/"))
        assertEquals("sid=one", restored.header("https://a.jw.school.edu.cn:8443/app/x"))
        assertEquals("sid=one; narrow=one", restored.header("https://a.vpn.school.edu.cn/app/x"))
        for (url in listOf("http://jw.school.edu.cn/app/home", "https://otherschool.edu.cn/app/home",
            "https://school.edu.cn.other.test/app/", "https://jw.school.edu.cn/application")) {
            assertEquals("", restored.header(url), url)
        }
        restored.absorb(jw, listOf("sid=two; Domain=school.edu.cn; Path=/app/"))
        assertEquals("sid=two; local=one; narrow=one", restored.header(vpn))
        restored.absorb(vpn, listOf("sid=gone; Max-Age=0; Domain=school.edu.cn; Path=/app/"))
        assertEquals("", restored.header(jw))
        assertEquals("local=one; narrow=one", restored.header(vpn))
    }

    @Test
    fun rejectInvalidAndPublicCookieDomains() = runTest {
        val jar = CookieJar()
        for (suffix in listOf("cn", "edu.cn", "com.cn", "gov.cn", "net.cn", "org.cn", "ac.cn",
            "co.uk", "github.io", "school.ck", "bad..test", "-bad.test")) {
            jar.absorb("https://vpn.$suffix/", listOf("sid=x; Domain=$suffix"))
        }
        for (host in listOf("127.0.0.1", "[::1]", "localhost")) {
            jar.absorb("https://$host/", listOf("sid=x; Domain=$host"))
        }
        jar.absorb("https://vpn.school.test/", listOf(
            "sid=x; Domain=otherschool.test", "sid=x; Domain=ool.test", "sid=x; Domain=..school.test",
            "__Host-sid=x; Domain=school.test; Secure; Path=/",
        ))
        assertTrue(jar.snapshot().isEmpty())
        jar.absorb("https://vpn.www.ck/", listOf("sid=ok; Domain=www.ck"))
        assertEquals("sid=ok", jar.header("https://jw.www.ck/"))
    }

    @Test
    fun portalRenewalCannotExpandImportedScope() = runTest {
        val url = "https://jw.school.edu.cn/app/"
        val jar = CookieJar.forWebLogin(url, "sid=old")
        jar.absorb(url, listOf("sid=new; Domain=school.edu.cn; Path=/"))
        assertEquals("sid=new", jar.header(url))
        assertEquals("", jar.header("https://vpn.school.edu.cn/app/"))
        assertEquals("", jar.header("https://jw.school.edu.cn/"))
    }

    @Test
    fun cookieOriginIgnoresPortAndNormalizesDefaultPorts() = runTest {
        assertEquals(
            CampusOrigin.parse("https://a.example.test/app/home"),
            CampusOrigin.parse("https://a.example.test:443/app/home"),
        )
        assertEquals(CampusOrigin.parse("http://a.example.test/app"), CampusOrigin.parse("http://a.example.test:80/app"))
        assertTrue(CampusOrigin.parse("https://a.example.test/app").key != CampusOrigin.parse("https://a.example.test:8443/app").key)

        val jar = CookieJar()
        jar.absorb("https://a.example.test:443/app/login", listOf("sid=one; Secure; Path=/app"))
        assertEquals("sid=one", jar.header("https://a.example.test/app/home"))
        assertEquals("sid=one", jar.header("https://a.example.test:443/app/home"))
        assertEquals("sid=one", jar.header("https://a.example.test:8443/app/home"))
        assertEquals("", jar.header("http://a.example.test:443/app/home"))

        // 旧版快照里带端口的 origin 仍能匹配。
        val legacy = CookieJar(listOf(CampusCookie("https://a.example.test:443", "/app", "sid", "old", Long.MAX_VALUE)))
        assertEquals("sid=old", legacy.header("https://a.example.test/app/home"))

        val portal = CookieJar.forWebLogin("https://zhjw.example.edu.cn/jwglxt/", "JSESSIONID=two")
        assertEquals("JSESSIONID=two", portal.header("https://zhjw.example.edu.cn:443/jwglxt/x"))
        assertEquals("", portal.header("https://other.example.edu.cn/jwglxt/x"))

        val httpJar = CookieJar()
        httpJar.absorb("http://b.example.test:80/login", listOf("x=1; Path=/"))
        assertEquals("x=1", httpJar.header("http://b.example.test/s"))
    }

    @Test
    fun webLoginAcceptsDefaultPortUrls() {
        val portal = CampusWebLogin(
            entry = "https://auth.fafu.edu.cn/",
            target = "https://jw.fafu.edu.cn/jwglxt/",
            guide = CampusLocalizedText(mapOf("zh-CN" to "登录后进入教务")),
        )
        assertTrue(portal.accepts("https://jw.fafu.edu.cn:443/jwglxt/x?y=1"))
        assertTrue(portal.accepts("https://jw.fafu.edu.cn/jwglxt/x"))
        assertFalse(portal.accepts("https://jw.fafu.edu.cn:8443/jwglxt/x"))
        assertFalse(portal.accepts("http://jw.fafu.edu.cn:443/jwglxt/x"))
    }

    @Test
    fun webLoginRequiresAnExactCatalogueApprovalOutsideEduCn() = runTest {
        AppFiles.init(InMemoryAppFile.root())
        AppStorage.init { InMemoryKeyValueStore() }
        val entry = "https://portal.example.cn/"
        val target = "https://jw.example.cn/jsxsd/"
        val pair = """{"entry":"$entry","target":"$target"}"""
        var index = """{"protocol_version":2,"packs":[{"id":"demo","version":"1.0.0",
            "path":"packs/demo/standard.json"}],"webLoginApprovals":{"demo":$pair}}"""
        val json = """{"protocol_version":2,"id":"demo","version":"1.0.0",
            "webLogin":{"entry":"$entry","guide":"进入教务"},
            "fields":[{"key":"cookie","kind":"secret"},{"key":"baseUrl","kind":"url","default":"$target"}],
            "prepare":[{"request":{"url":"baseUrl"},"check":"true"}],
            "capabilities":[{"id":"timetable","kind":"timetable","request":{"url":"baseUrl"},
              "once":true,"rows":"body","term":"'term'","maxSections":"12",
              "row":{"name":"row['name']","code":"''","day":"1","weeks":"[1]","sections":"[1]"}}]}"""
        val repo = CampusPackRepository(listOf("https://packs.example"), FakeHttp { _, url, _ ->
            when {
                url.endsWith("/index.json") -> index
                url.endsWith("/standard.json") -> json
                else -> "404"
            }
        })
        assertFailsWith<IllegalArgumentException> { repo.loadDebugPack(json) }
        val catalogue = repo.refreshCatalogue()
        assertFailsWith<IllegalArgumentException> {
            CampusPackParser.parsePack(json.replaceFirst("{", """{"webLoginApprovals":{"demo":$pair},"""))
        }
        for (bad in listOf(
            json.replace("demo", "other"), json.replace("portal.", "other."),
            json.replace("demo", " demo"), json.replace(target, "$target "),
            json.replace(target, "https://jw.example.cn/"), json.replace("进入教务", " "),
            json.replace("jw.example.cn", "jw.other.cn"), json.replace(entry, "https://portal.example.edu.cn/"),
        )) assertFailsWith<IllegalArgumentException> { repo.loadDebugPack(bad) }
        for (bad in listOf(
            index.replace("https:", "http:"), index.replace("jw.example", "jw.other"),
            index.replace("example.cn", "edu.cn"), index.replace("example.cn", "com.cn"),
            index.replace(target, target + "../"),
            index.replace(entry, entry + "?x=1"), index.replace(".cn/", ".cn:443/"),
        )) assertFailsWith<IllegalArgumentException> { CampusPackParser.parseCatalogue(bad) }

        val portal = assertNotNull(repo.loadDebugPack(json).webLogin)
        assertTrue(portal.accepts(target + "list.do"))
        for (url in listOf(entry, "https://jw.example.cn/other/", target + "../", target + "%2e%2e/")) {
            assertFalse(portal.accepts(url))
        }
        repo.closeDebug()
        assertEquals(portal, repo.downloadPack(catalogue.packs.single()).webLogin)
        val offline = CampusPackRepository()
        assertEquals(portal, offline.installedPack("demo")?.webLogin)
        index = index.replace("""{"demo":$pair}""", "{}")
        assertFailsWith<IllegalStateException> { repo.updateInstalledPack(assertNotNull(repo.installedPack("demo"))) }
        assertNull(offline.installedPack("demo"))
        assertFailsWith<IllegalArgumentException> { repo.loadDebugPack(json) }
    }

    @Test
    fun credentialsMigrateOnlyAfterVerifiedReadback() {
        AppStorage.init { InMemoryKeyValueStore() }
        val store = AppStorage.store("campus_packs")
        store.edit { putString("v:demo:example", "sample") }
        var available = false
        CampusPackStore.cipher = object : CampusCredentialCipher {
            override fun seal(packId: String, data: String) = data.reversed()
            override fun open(packId: String, data: String): String {
                check(available)
                return data.reversed()
            }
        }
        try {
            assertEquals("sample", CampusPackStore.get("demo")["example"])
            assertTrue("v:demo:example" in store.all())
            available = true
            assertEquals("sample", CampusPackStore.get("demo")["example"])
            assertTrue("v:demo:example" !in store.all())
            assertEquals("sample", CampusPackStore.get("demo")["example"])
            CampusPackStore.clear("demo")
            assertTrue(CampusPackStore.get("demo").isEmpty())
        } finally {
            CampusPackStore.cipher = null
        }
    }

    private val encodeParamExpr =
        """fn(plain, key) { let shift = int(((len(plain) + 2) / 3 * 6) % len(key)); let digits = join(map(range(len(plain)), fn(i) { padStart(str((charCodeAt(plain, i) + charCodeAt(key, i % len(key)) + shift) % 1000), 3, "0") }), ""); join(map(chunk(digits, 9), fn(piece) { takeLast(padStart(base36(piece), 6, "0"), 6) }), "") }"""
    private val encodeParam2Expr =
        """fn(plain) { let h = md5(plain); let filtered = join(map(range(len(h)), fn(i) { (i == 2 || i == 9 || i == 16 || i == 24) ? "" : charAt(h, i) }), ""); md5(filtered) }"""

    private val catalogueJson = """
        {"protocol_version":2,"packs":[
          {"id":"demo","name":{"zh-CN":"示例教务","en":"Demo"},"description":"直连","version":"2.0.0",
           "maintainer":"Nexio","capabilities":[{"id":"timetable","title":{"zh-CN":"学期课表"}}],
           "path":"packs/demo.json"},
          {"id":"bad","name":"越界","version":"2.0.0","capabilities":[{"id":"timetable"}],
           "path":"../evil.json"},
          {"id":"nofile","name":"缺路径","version":"2.0.0","capabilities":[{"id":"timetable"}]}
        ]}
    """.trimIndent()

    private val packJson: String
        get() = """
        {"protocol_version":2,"id":"demo","name":{"zh-CN":"示例教务","en":"Demo"},"version":"2.0.0",
         "maintainer":"Nexio",
         "fields":[
           {"key":"baseUrl","kind":"url","label":{"zh-CN":"教务地址"}},
           {"key":"userId","label":{"zh-CN":"学号"}},
           {"key":"key","kind":"secret","label":{"zh-CN":"密钥"}}
         ],
         "defs":{"encodeParam":${jsonString(encodeParamExpr)},"encodeParam2":${jsonString(encodeParam2Expr)}},
         "capabilities":[
           {"id":"timetable","kind":"timetable","title":{"zh-CN":"学期课表"},"action":{"zh-CN":"同步课表"},
            "request":{"method":"GET","url":"trim(baseUrl) + \"/plan\"",
              "body":{"uid":"trim(userId)","week":"week != null ? str(week) : \"\""}},
            "probe":true,"totalWeeks":"int(body[\"total\"])","weekNumber":"int(body[\"week\"])",
            "term":"str(body[\"term\"])","maxSections":"int(body[\"maxjc\"])",
            "days":["mon","tue"],
            "row":{"name":"trim(str(row[\"n\"]))","code":"trim(str(row[\"c\"]))","group":"str(row[\"g\"])",
              "teacher":"str(row[\"t\"])","room":"str(row[\"r\"])",
              "sections":"sections(str(row[\"jcdm\"]), str(row[\"jcxx\"]))","note":"str(row[\"bz\"])"}},
           {"id":"grades","kind":"records","title":{"zh-CN":"学期成绩"},"action":{"zh-CN":"查询成绩"},
            "request":{"method":"GET","url":"trim(baseUrl) + \"/grades\"","body":{"uid":"trim(userId)"}},
            "rows":"largestRows(body)","title":"学期成绩","rowTitle":"pick(row, [\"kcmc\"])",
            "columns":[{"label":{"zh-CN":"成绩"},"expr":"pick(row, [\"cj\"])"}]}
         ]}
        """.trimIndent()

    private fun jsonString(text: String): String = "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

    @Test
    fun catalogueSkipsInvalidPacksAndRejectsFutureProtocol() {
        val catalogue = CampusPackParser.parseCatalogue(catalogueJson)
        assertEquals(2, catalogue.protocolVersion)
        assertEquals(listOf("demo"), catalogue.packs.map { it.id })
        val summary = catalogue.packs.single()
        assertEquals("示例教务", summary.name.resolve("zh-CN"))
        assertEquals("Demo", summary.name.resolve("en"))
        assertEquals(listOf("timetable"), summary.capabilities.map { it.id })

        val future = CampusPackParser.parseCatalogue("""{"protocol_version":9,"packs":[]}""")
        assertTrue(future.packs.isEmpty())
    }

    @Test
    fun packParserValidatesFieldsExpressionsAndCapabilities() {
        val pack = CampusPackParser.parsePack(packJson)
        assertEquals("demo", pack.id)
        assertEquals(listOf("baseUrl", "userId", "key"), pack.fields.map { it.key })
        assertEquals(CampusFieldKind.SECRET, pack.fields.last().kind)
        assertNotNull(pack.timetableCapability())
        assertEquals(listOf("timetable", "grades"), pack.capabilities.map { it.id })
        assertEquals("查询成绩", pack.recordsCapabilities().single().action.resolve("zh-CN"))

        assertFailsWith<IllegalArgumentException> {
            CampusPackParser.parsePack(packJson.replace("\"id\":\"demo\"", "\"id\":\"../x\""))
        }
        assertFailsWith<IllegalArgumentException> {
            CampusPackParser.parsePack(packJson.replace("\"protocol_version\":2", "\"protocol_version\":9"))
        }
        assertFailsWith<IllegalArgumentException> {
            CampusPackParser.parsePack(packJson.replace("\"kind\":\"records\"", "\"kind\":\"weird\""))
        }
        assertFailsWith<IllegalArgumentException> {
            CampusPackParser.parsePack(packJson.replace("\"totalWeeks\":\"int(body[\\\"total\\\"])\"", "\"totalWeeks\":\"\""))
        }
    }

    @Test
    fun expressionsComputeBasicsAndGuardAgainstRunawayLoops() {
        fun eval(src: String) = CampusExpr.parse(src).eval(emptyMap())
        assertEquals(7L, eval("1 + 2 * 3"))
        assertEquals("ab-3", eval("let a = \"ab\"; a + \"-\" + str(3)"))
        assertEquals(listOf(1L, 4L, 9L), eval("map(range(1, 4), fn(x) { x * x })"))
        assertEquals("000a", eval("padStart(base36(\"10\"), 4, \"0\")"))
        assertEquals(2L, eval("3 > 2 ? 2 : 0"))
        assertEquals("a,b", eval("join([\"a\", \"b\"], \",\")"))
        assertEquals("d41d8cd98f00b204e9800998ecf8427e", eval("md5(\"\")"))
        assertEquals(true, eval("has([1, 3, 5], 3)"))
        assertEquals(false, eval("has([1, 3], 2)"))
        assertEquals(20L, eval("max(12, 20)"))
        assertEquals(5L, eval("min(5, 9)"))
        assertEquals(listOf(1L, 2L, 3L), eval("weekRanges(\"1-3周\")"))
        assertEquals(listOf(1L, 3L, 5L), eval("weekRanges(\"1-5周(单)\")"))
        assertEquals(listOf(2L, 4L), eval("weekRanges(\"1-4（双）\")"))
        assertEquals(listOf(1L, 2L, 4L), eval("weekRanges(\"1-2,4（周）\")"))
        assertEquals(emptyList<Long>(), eval("weekRanges(\"待定\")"))
        assertEquals(listOf(1L, 4L), eval("sections(\"1,4\", \"\")"))
        assertEquals(listOf(3L, 5L), eval("sections(\"\", \"3-5\")"))
        assertNull(eval("sections(\"x\", \"\")"))
        assertEquals(2L, eval("indexOf(\"abcd\", \"c\")"))
        assertEquals(-1L, eval("indexOf(\"abcd\", \"z\")"))
        assertEquals("a-b-c", eval("regexReplace(\"a12b3c\", \"\\\\d+\", \"-\")"))
        val grid = eval("map(htmlGrid(\"<table><tr><td rowspan=2>A</td><td>B</td></tr><tr><td>C</td></tr></table>\"), fn(c) { c['row'] + ':' + c['col'] + ':' + c['text'] })")
        assertEquals(listOf("0:0:A", "0:1:B", "1:1:C"), grid)
        assertFailsWith<CampusEvalException> { eval("range(1000000)") }
        assertFailsWith<CampusEvalException> { CampusExpr.parse("1 +") }
    }

    @Test
    fun kingosoftCodecExpressionsMatchPr119Vector() {
        val pack = CampusPackParser.parsePack(packJson)
        val plain = "userid=demo&usertype=STU&week=2"
        val param = CampusExpr.parse("encodeParam(\"$plain\", \"test-key\")").eval(emptyMap(), pack.defs)
        val param2 = CampusExpr.parse("encodeParam2(\"$plain\")").eval(emptyMap(), pack.defs)
        assertEquals("3w1jje3u7tsh2prvg33icsak2prw7g3x8r3k3sgylg36f8lk2l0du23mh8fu000049", param)
        assertEquals("b1ed72579c1aeb42f564550e655fe84d", param2)
    }

    private class FakeHttp(private val handler: (method: String, url: String, body: String?) -> String) : HttpService {
        val requests = mutableListOf<Triple<String, String, String?>>()

        override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult =
            respond("GET", url, null)

        override suspend fun post(
            url: String, body: String, contentType: String, headers: Map<String, String>,
        ): HttpResult = respond("POST", url, body)

        override suspend fun request(
            method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>,
        ): HttpResult = respond(method, url, body)

        private fun respond(method: String, url: String, body: String?): HttpResult {
            synchronized(requests) { requests += Triple(method, url, body) }
            val text = handler(method, url, body)
            return if (text == "404") HttpResult(404, ByteArray(0)) else HttpResult(200, text.encodeToByteArray())
        }
    }

    @Test
    fun repositoryDownloadsToLocalCacheThenAppReadsIt() = runTest {
        AppFiles.init(InMemoryAppFile.root())
        AppStorage.init { InMemoryKeyValueStore() }
        val base = "https://packs.example/campus-packs"
        val http = FakeHttp { _, url, _ ->
            when (url) {
                "$base/index.json" -> catalogueJson.replace(
                    """{"id":"timetable","title":{"zh-CN":"学期课表"}}""",
                    """{"id":"timetable","title":{"zh-CN":"学期课表"}},{"id":"grades","title":"学期成绩"}""",
                )
                "$base/packs/demo.json" -> packJson
                else -> "404"
            }
        }
        val repository = CampusPackRepository(remotes = listOf(base), http = http)
        assertNull(repository.cachedCatalogue())

        val catalogue = repository.refreshCatalogue()
        assertEquals("demo", catalogue.packs.single().id)
        assertEquals(1, repository.cachedCatalogue()?.packs?.size)

        assertNull(repository.installedPack("demo"))
        val downloaded = repository.downloadPack(catalogue.packs.single())
        assertEquals("demo", downloaded.id)
        assertTrue(CampusPackRepository.packFile("demo").exists())

        // 重新建一个仓库实例（不联网）也能从本地读到已下载的包
        val local = CampusPackRepository(remotes = listOf("https://offline.example"), http = FakeHttp { _, _, _ -> "404" })
        assertEquals("demo", local.installedPack("demo")?.id)
        assertEquals(listOf("demo"), local.installedPacks().map { it.id })

        val pack = local.installedPack("demo")!!
        val saved = CampusPackStore.resolve(pack, emptyMap(), mapOf("baseUrl" to "https://jw.example/", "userId" to "2024001", "key" to "k"))
        assertEquals("https://jw.example/", saved["baseUrl"])
        CampusPackStore.save("demo", saved)
        // 密钥留空沿用已保存值，其余字段更新
        val updated = CampusPackStore.resolve(pack, CampusPackStore.get("demo"), mapOf("baseUrl" to "https://jw.example", "userId" to "2024002", "key" to ""))
        assertEquals("k", updated["key"])
        assertEquals("2024002", updated["userId"])

        local.uninstall("demo")
        assertNull(local.installedPack("demo"))
        assertTrue(CampusPackStore.get("demo").isEmpty())
    }

    @Test
    fun bundledCatalogueSeedsLocalCacheOnFirstLaunch() = runTest {
        AppFiles.init(InMemoryAppFile.root(), readAsset = { path ->
            if (path == CampusPackRepository.BUNDLED_CATALOGUE_ASSET) catalogueJson.toByteArray()
            else error("未知内置资源: $path")
        })
        AppStorage.init { InMemoryKeyValueStore() }
        val repository = CampusPackRepository(remotes = listOf("https://offline.example"), http = FakeHttp { _, _, _ -> "404" })

        // 本地无缓存时从内置 asset 引导并落盘
        assertEquals("demo", repository.cachedCatalogue()?.packs?.single()?.id)
        assertTrue(CampusPackRepository.catalogueFile().exists())
        // 构建时已拉过最新目录，首启不再判定为需要联网更新
        assertTrue(!repository.catalogueNeedsRefresh())
    }

    @Test
    fun bundledCatalogueWithHigherProtocolIsIgnored() = runTest {
        AppFiles.init(InMemoryAppFile.root(), readAsset = { """{"protocol_version":999,"packs":[]}""".toByteArray() })
        AppStorage.init { InMemoryKeyValueStore() }
        val repository = CampusPackRepository(remotes = listOf("https://offline.example"), http = FakeHttp { _, _, _ -> "404" })
        assertNull(repository.cachedCatalogue())
        assertTrue(!CampusPackRepository.catalogueFile().exists())
    }

    @Test
    fun configValidationRequiresFieldsAndValidUrl() {
        val pack = CampusPackParser.parsePack(packJson)
        assertFailsWith<IllegalArgumentException> {
            CampusPackStore.resolve(pack, emptyMap(), mapOf("baseUrl" to "ftp://jw.example", "userId" to "1", "key" to "k"))
        }
        assertFailsWith<IllegalArgumentException> {
            CampusPackStore.resolve(pack, emptyMap(), mapOf("baseUrl" to "https://jw.example", "userId" to "", "key" to "k"))
        }
        val stored = mapOf("key" to "old", "baseUrl" to "https://jw.example")
        val draft = mapOf("baseUrl" to "https://jw.example", "userId" to "1", "key" to "")
        assertEquals("old", CampusPackStore.resolve(pack, stored, draft)["key"])
        val changed = draft + ("baseUrl" to "https://other.example")
        assertFailsWith<IllegalArgumentException> { CampusPackStore.resolve(pack, stored, changed) }
        assertEquals("new", CampusPackStore.resolve(pack, stored, changed + ("key" to "new"))["key"])
        assertFailsWith<IllegalArgumentException> {
            CampusPackStore.resolve(pack, emptyMap(), changed + mapOf("key" to "new", "baseUrl" to "https://name@jw.example"))
        }
    }

    @Test
    fun downloadRejectsMismatchedPackId() = runTest {
        AppFiles.init(InMemoryAppFile.root())
        AppStorage.init { InMemoryKeyValueStore() }
        val base = "https://packs.example/campus-packs"
        val http = FakeHttp { _, url, _ ->
            if (url == "$base/packs/demo.json") packJson.replace("\"id\":\"demo\"", "\"id\":\"other\"") else "404"
        }
        val repository = CampusPackRepository(remotes = listOf(base), http = http)
        val summary = CampusPackSummary(
            "demo", CampusLocalizedText(mapOf("zh-CN" to "示例")), CampusLocalizedText(emptyMap()), "2.0.0", "", emptyList(), "packs/demo.json",
        )
        assertFailsWith<IllegalStateException> { repository.downloadPack(summary) }
        assertNull(repository.installedPack("demo"))
    }

    @Test
    fun runtimeSyncsTimetableFromDeclarativePack() = runTest {
        val pack = CampusPackParser.parsePack(packJson)
        val http = FakeHttp { _, url, _ ->
            when {
                url.endsWith("/grades?uid=2024001") ->
                    """{"data":[{"kcmc":"高等数学","cj":"95","zzz":"x"},{"kcmc":"","cj":"1"}]}"""
                url.contains("week=1") -> weekJson(week = 1, withSports = false)
                url.contains("week=2") -> weekJson(week = 2, withSports = true)
                url.endsWith("/plan") && !url.contains("week=") -> weekJson(week = 0, withSports = false)
                url.endsWith("week=") -> weekJson(week = 0, withSports = false)
                else -> "404"
            }
        }
        val runtime = CampusPackRuntime(http)
        val creds = mapOf("baseUrl" to "https://jw.example", "userId" to "2024001", "key" to "k")

        val (first, result) = runtime.syncTimetable(pack, creds)
        assertEquals(2, result.totalWeeks)
        assertEquals("2026-1", result.term)
        assertEquals(2, result.courseCount)
        assertEquals(2, first.size)

        val math = first.single { it.name == "高等数学" }
        assertEquals(1, math.dayOfWeek)
        assertEquals(1, math.startSection)
        assertEquals(2, math.endSection)
        assertEquals("A101", math.classroom)
        assertEquals("张老师", math.teacher)
        assertEquals(listOf(1, 2), math.selectedWeeks)
        assertEquals(1, math.startWeek)
        assertEquals(2, math.endWeek)
        assertTrue(math.id.startsWith("cp_demo_"))

        val sports = first.single { it.name == "体育" }
        assertEquals(2, sports.dayOfWeek)
        assertEquals(listOf(2), sports.selectedWeeks)

        // 探测一次 + 按周拉取，周次来自包内的表达式
        val planUrls = http.requests.map { it.second }.filter { it.contains("/plan?") }
        assertEquals(3, planUrls.size)
        assertTrue(planUrls.any { it.endsWith("week=1") })
        assertTrue(planUrls.any { it.endsWith("week=2") })
        assertTrue(planUrls.any { it.endsWith("week=") })

        val records = runtime.loadRecords(pack, pack.recordsCapabilities().single(), creds)
        assertEquals(listOf(CampusRecord("高等数学", listOf("成绩 95"))), records)
    }

    private class RecordingHttp(private val handler: (method: String, url: String, body: String?) -> String) : HttpService {
        val requests = mutableListOf<Triple<String, String, String?>>()
        val headers = mutableListOf<Map<String, String>>()

        override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult =
            respond("GET", url, null, headers)

        override suspend fun post(
            url: String, body: String, contentType: String, headers: Map<String, String>,
        ): HttpResult = respond("POST", url, body, headers)

        override suspend fun request(
            method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>,
        ): HttpResult = respond(method, url, body, headers)

        private fun respond(method: String, url: String, body: String?, headers: Map<String, String>): HttpResult {
            synchronized(requests) {
                requests += Triple(method, url, body)
                this.headers += headers
            }
            val text = handler(method, url, body)
            return if (text == "404") HttpResult(404, ByteArray(0)) else HttpResult(200, text.encodeToByteArray())
        }
    }

    private val qiangzhiStylePackJson = """
        {"protocol_version":2,"id":"qz","name":"强智示例","version":"1.0.0",
         "fields":[{"key":"baseUrl","kind":"url","label":"接口"},{"key":"xh","label":"学号"},{"key":"pwd","kind":"secret","label":"密码"}],
         "prepare":[
           {"request":{"method":"GET","url":"trim(baseUrl)","body":[["method","'authUser'"],["xh","trim(xh)"],["pwd","trim(pwd)"]]},
            "check":"str(body['token']) != ''","message":"str(body['msg'])",
            "error":"登录失败","outputs":[["token","str(body['token'])"]]},
           {"request":{"method":"GET","url":"trim(baseUrl)","headers":{"token":"str(token)"},"body":[["method","'getCurrentTime'"],["currDate","today()"]]},
            "outputs":[["termId","str(body['xnxqh'])"],["currentWeek","str(body['zc'])"]]}
         ],
         "capabilities":[
           {"id":"timetable","kind":"timetable","title":"课表","action":"同步课表",
            "request":{"method":"GET","url":"trim(baseUrl)","headers":{"token":"str(token)"},
              "body":[["method","'getKbcxAzc'"],["xh","trim(xh)"],["xnxqid","str(termId)"],["zc","str(week)"]]},
            "probe":false,
            "totalWeeks":"let cw = str(currentWeek); cw == '' ? 2 : (int(cw) > 2 ? int(cw) : 2)",
            "term":"str(termId)","maxSections":"12","rows":"body",
            "row":{
              "day":"let t = trim(str(row['kcsj'])); len(t) >= 5 ? int(substring(t, 0, 1)) : 0",
              "name":"trim(str(row['kcmc']))","code":"str(row['kcbh'])","group":"''",
              "teacher":"str(row['jsxm'])","room":"str(row['jsmc'])",
              "sections":"let t = trim(str(row['kcsj'])); len(t) >= 5 ? [int(substring(t, 1, 3)), int(substring(t, 3, 5))] : null",
              "note":"''"}},
           {"id":"grades","kind":"records","title":"成绩","action":"查询成绩",
            "request":{"method":"GET","url":"trim(baseUrl)","headers":{"token":"str(token)"},"body":[["method","'getCjcx'"]]},
            "rows":"largestRows(body)","rowTitle":"pick(row, ['kcmc'])",
            "columns":[{"label":"成绩","expr":"pick(row, ['zcj'])"}]}
         ]}
    """.trimIndent()

    @Test
    fun prepareAuthAndFlatRowsSyncLikeQiangzhi() = runTest {
        val pack = CampusPackParser.parsePack(qiangzhiStylePackJson)
        assertEquals(2, pack.prepare.size)
        assertNull(pack.timetableCapability()?.weekNumber)
        assertNotNull(pack.timetableCapability()?.rows)

        val http = RecordingHttp { _, url, _ ->
            when {
                url.contains("method=authUser") -> """{"flag":"1","token":"TK123"}"""
                url.contains("method=getCurrentTime") -> """{"xnxqh":"2025-2026-1","zc":"3"}"""
                url.contains("method=getKbcxAzc") && url.contains("zc=1") ->
                    """[{"kcmc":"数据结构","kcbh":"CS201","jsxm":"王老师","jsmc":"教1-203","kcsj":"50304","sjbz":""}]"""
                url.contains("method=getKbcxAzc") -> "null"
                url.contains("method=getCjcx") -> """[{"kcmc":"数据结构","zcj":"92","xf":"4"}]"""
                else -> "404"
            }
        }
        val runtime = CampusPackRuntime(http)
        val creds = mapOf("baseUrl" to "https://jw.example/app.do", "xh" to "2024001", "pwd" to "secret")

        val (courses, result) = runtime.syncTimetable(pack, creds)
        assertEquals("2025-2026-1", result.term)
        assertEquals(3, result.totalWeeks)
        val course = courses.single()
        assertEquals("数据结构", course.name)
        assertEquals(5, course.dayOfWeek)
        assertEquals(3, course.startSection)
        assertEquals(4, course.endSection)
        assertEquals(listOf(1), course.selectedWeeks)
        assertEquals("教1-203", course.classroom)
        assertEquals("王老师", course.teacher)
        assertTrue(course.id.startsWith("cp_qz_"))

        // 预请求顺序 + 后续请求带上 token
        assertTrue(http.requests[0].second.contains("method=authUser"))
        assertTrue(http.requests[1].second.contains("method=getCurrentTime"))
        assertTrue(http.requests[1].second.contains("currDate="))
        val timetableHeaders = http.requests.indices
            .filter { http.requests[it].second.contains("method=getKbcxAzc") }
            .map { http.headers[it]["token"] }
        assertEquals(listOf("TK123", "TK123", "TK123"), timetableHeaders)

        // 记录能力同样先走预请求取 token
        val records = runtime.loadRecords(pack, pack.recordsCapabilities().single(), creds)
        assertEquals(listOf(CampusRecord("数据结构", listOf("成绩 92"))), records)
        assertEquals("TK123", http.headers.last()["token"])
    }

    @Test
    fun missingWeekListIsNotAnEmptyWeek() = runTest {
        val pack = CampusPackParser.parsePack(qiangzhiStylePackJson.replace("\"rows\":\"body\"", "\"rows\":\"body['list']\""))
        val http = RecordingHttp { _, url, _ ->
            when {
                url.contains("method=authUser") -> """{"flag":"1","token":"sample"}"""
                url.contains("method=getCurrentTime") -> """{"xnxqh":"2025-2026-1","zc":"2"}"""
                url.contains("zc=1") -> """{"list":[{"kcmc":"Sample","kcsj":"50304"}]}"""
                else -> "{}"
            }
        }
        assertFailsWith<IllegalStateException> {
            CampusPackRuntime(http).syncTimetable(pack, mapOf("baseUrl" to "https://example.test", "xh" to "x", "pwd" to "y"))
        }
    }

    @Test
    fun prepareCheckFailureSurfacesServerMessage() = runTest {
        val pack = CampusPackParser.parsePack(qiangzhiStylePackJson)
        val http = RecordingHttp { _, url, _ ->
            if (url.contains("method=authUser")) """{"flag":"0","msg":"用户名或密码有误"}""" else "404"
        }
        val error = assertFailsWith<IllegalStateException> {
            CampusPackRuntime(http).syncTimetable(
                pack, mapOf("baseUrl" to "https://jw.example/app.do", "xh" to "1", "pwd" to "bad"),
            )
        }
        assertEquals("用户名或密码有误", error.message)
        assertEquals(1, http.requests.size)
    }

    @Test
    fun flatRowsTimetableRequiresRowDayAndEitherDaysOrRows() {
        assertFailsWith<IllegalArgumentException> {
            CampusPackParser.parsePack(
                qiangzhiStylePackJson.replace("\"probe\":false,", "\"probe\":false,\"days\":[\"mon\"],")
            )
        }
        assertFailsWith<IllegalArgumentException> {
            CampusPackParser.parsePack(
                qiangzhiStylePackJson.replace(
                    "\"day\":\"let t = trim(str(row['kcsj'])); len(t) >= 5 ? int(substring(t, 0, 1)) : 0\",",
                    "",
                )
            )
        }
    }

    @Test
    fun largestRowsPrefersFlatRowsOnTie() {
        val body = mapOf(
            "data" to listOf(
                mapOf(
                    "jxl" to "一教",
                    "jsList" to listOf(mapOf("jsmc" to "A101", "jzwmc" to "一教", "yxzws" to "60")),
                )
            )
        )
        val rows = CampusExpr.parse("largestRows(body)").eval(mapOf("body" to body)) as List<*>
        assertEquals(1, rows.size)
        assertEquals("A101", (rows[0] as Map<*, *>)["jsmc"])
    }

    @Test
    fun weekRangesSupportsFullWidthAndParity() {
        assertEquals(listOf(1L, 2L, 3L, 4L), CampusExpr.parse("weekRanges('1-4（周）')").eval(emptyMap()))
        assertEquals(listOf(1L, 3L, 5L, 2L, 4L, 6L), CampusExpr.parse("weekRanges('1-5单,2-6双')").eval(emptyMap()))
        assertEquals(5L, CampusExpr.parse("has([1, 3, 5], 3) ? max(3, 5) : min(3, 5)").eval(emptyMap()))
    }

    @Test
    fun emptyTimetableFallbackProtectsEvenBlankFieldsAndAllowsIndependentOverrides() = runTest {
        fun spec(candidates: String) = CampusPackParser.parsePack("""
            {"protocol_version":2,"id":"fallback","version":"1.0.0",
             "fields":[{"key":"baseUrl","kind":"url"},{"key":"termId","required":false}],
             "defs":{"termOverride":"'first'"},
             "capabilities":[{"id":"timetable","kind":"timetable","title":"课表",
               "request":{"method":"GET","url":"baseUrl + '/' + termOverride"},
               "once":true,"probe":false,"term":"termOverride","maxSections":"12",
               "fallback":{"candidates":"$candidates"},"rows":"body",
               "row":{"name":"row['name']","code":"''","sections":"[1,2]","day":"1","weeks":"[1]"}}]}
        """.trimIndent())
        val http = FakeHttp { _, url, _ -> if (url.endsWith("/first")) "[]" else """[{"name":"Math"}]""" }
        val runtime = CampusPackRuntime(http)
        val base = spec("[{'termId':'second'}]")
        val values = CampusPackStore.resolve(base, emptyMap(), mapOf("baseUrl" to "https://jw.test"))
        assertEquals("", values["termId"])
        for (pack in listOf(base, spec("[{'body':'second'}]"), spec("[1]"))) {
            val error = assertFailsWith<IllegalArgumentException> { runtime.syncTimetable(pack, values) }
            assertTrue(!error.message.isNullOrBlank() && error.message != "Failed requirement.")
        }
        assertEquals(3, http.requests.size)
        val (courses, result) = runtime.syncTimetable(spec("[{'termOverride':'second'}]"), values)
        assertEquals("second", result.term)
        assertEquals("Math", courses.single().name)
    }

    @Test
    fun onceModeTimetableExpandsRowWeeksAndSendsCookie() = runTest {
        val json = """
            {"protocol_version":2,"id":"zfstyle","version":"1.0.0",
             "fields":[{"key":"baseUrl","kind":"url","label":"URL"},{"key":"xh","label":"xh"},{"key":"cookie","kind":"secret","label":"cookie"},{"key":"weeks","label":"weeks","default":"20"}],
             "defs":{"termName":"'2026-3'"},
             "prepare":[{"request":{"method":"GET","url":"baseUrl + '/login'"},"outputs":[["sid","pick(body, ['sid'])"]]}],
             "capabilities":[
               {"id":"timetable","kind":"timetable","title":{"zh-CN":"课表"},"action":"同步",
                "request":{"method":"POST","url":"baseUrl + '/kb?su=' + xh","headers":{"Cookie":"trim(cookie)"},"body":{"xnm":"'2026'"}},
                "once":true,"probe":false,"totalWeeks":"int(weeks)","term":"termName","maxSections":"14",
                "rows":"largestRows(body)",
                "row":{"name":"pick(row, ['kcmc'])","code":"pick(row, ['kcbh'])","teacher":"pick(row, ['xm'])",
                       "room":"pick(row, ['cdmc'])","sections":"sections(pick(row, ['jcs']), '')",
                       "day":"int(pick(row, ['xqj']))","weeks":"weekRanges(pick(row, ['zcd']))"}}
             ]}
        """.trimIndent()
        val pack = CampusPackParser.parsePack(json)
        assertEquals("课表", pack.timetableCapability()!!.title.resolve("zh-CN"))
        var kbCalls = 0
        var kbBody = ""
        var kbCookie: String? = null
        val http = object : HttpService {
            override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult =
                HttpResult(200, """{"rows":[{"kcmc":"高数","d":1}]}""".encodeToByteArray())
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult =
                HttpResult(200, ByteArray(0))
            override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>): HttpResult =
                if (url.endsWith("/login")) {
                    HttpResult(200, """{"sid":"s1"}""".encodeToByteArray(), setCookies = listOf("JSESSIONID=abc; Path=/; HttpOnly", "lang=zh; Expires=Wed, 21 Oct 2026 07:28:00 GMT"))
                } else {
                    kbCalls++
                    kbBody = body.orEmpty()
                    kbCookie = headers["Cookie"]
                    HttpResult(200, """{"kbList":[{"kcmc":"操作系统","kcbh":"CS301","xm":"李老师","cdmc":"B-101","xqj":"1","jcs":"1-2","zcd":"1-16(周)"},{"kcmc":"体育","kcbh":"PE100","xm":"赵老师","cdmc":"操场","xqj":"3","jcs":"5-6","zcd":"1-15周(单)"}]}""".encodeToByteArray())
                }
        }
        val creds = mapOf("baseUrl" to "https://jw.example", "xh" to "2024001", "cookie" to "JSESSIONID=ABC", "weeks" to "20")
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds)
        assertEquals(1, kbCalls)
        assertTrue(kbBody.contains("xnm=2026"))
        assertEquals("JSESSIONID=ABC", kbCookie)
        assertEquals(20, result.totalWeeks)
        val os = courses.single { it.name == "操作系统" }
        assertEquals((1..16).toList(), os.selectedWeeks)
        assertEquals(1, os.dayOfWeek)
        assertEquals(1, os.startSection)
        assertEquals(2, os.endSection)
        val pe = courses.single { it.name == "体育" }
        assertEquals(listOf(1, 3, 5, 7, 9, 11, 13, 15), pe.selectedWeeks)
        assertEquals(3, pe.dayOfWeek)
        assertEquals(5, pe.startSection)
    }

    @Test
    fun mergeAdjacentJoinsConsecutivePeriods() = runTest {
        val json = """
            {"protocol_version":2,"id":"cxstyle","version":"1.0.0",
             "fields":[{"key":"baseUrl","kind":"url"},{"key":"term","label":"t"}],
             "capabilities":[
               {"id":"timetable","kind":"timetable","title":{"zh-CN":"课表"},
                "request":{"method":"GET","url":"baseUrl + '/kb'"},"once":true,"mergeAdjacent":true,"probe":false,
                "totalWeeks":"2","term":"'2025-2026-1'","maxSections":"12","rows":"largestRows(body)",
                "row":{"name":"stripTags(pick(row, ['n']))","code":"pick(row, ['id'])","teacher":"pick(row, ['t'])","room":"pick(row, ['r'])",
                       "sections":"[int(pick(row, ['p'])), int(pick(row, ['p']))]","day":"int(pick(row, ['d']))","weeks":"weekRanges(pick(row, ['w']))"}},
               {"id":"grades","kind":"records","title":{"zh-CN":"成绩"},"action":{"zh-CN":"查询"},
                "request":{"method":"GET","url":"baseUrl + '/grades'"},
                "rows":"filter(largestRows(body), fn(r) { str(r['term']) == '2025-2026-1' })",
                "rowTitle":"pick(row, ['n'])","columns":[{"label":{"zh-CN":"成绩"},"expr":"pick(row, ['s'])"}]}
             ]}
        """.trimIndent()
        val pack = CampusPackParser.parsePack(json)
        val http = object : HttpService {
            override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult =
                HttpResult(200, (if (url.endsWith("/kb"))
                    """{"data":[{"n":"<font>高数</font>","id":"1","t":"张","r":"A1","d":1,"p":1,"w":"1-2周"},{"n":"高数","id":"1","t":"张","r":"A1","d":1,"p":2,"w":"1-2周"},{"n":"高数","id":"1","t":"张","r":"A1","d":1,"p":5,"w":"1-2周"}]}"""
                else
                    """{"data":[{"n":"高数","s":"90","term":"2025-2026-1"},{"n":"旧课","s":"80","term":"2024-2025-2"}]}""").encodeToByteArray())
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult = error("unused")
            override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>): HttpResult = get(url, headers, 0)
        }
        val runtime = CampusPackRuntime(http)
        val creds = mapOf("baseUrl" to "https://x.edu", "term" to "")
        val (courses, _) = runtime.syncTimetable(pack, creds)
        assertTrue(courses.any { it.name == "高数" && it.startSection == 1 && it.endSection == 2 }, "merged: ${courses.map { it.name + " " + it.startSection + "-" + it.endSection }}")
        assertTrue(courses.none { it.name.contains("<") }, "tags stripped")
        // 第 1-2 节与第 5 节不相邻，不合并
        assertEquals(2, courses.count { it.name == "高数" })
        val grades = runtime.loadRecords(pack, pack.recordsCapabilities().first(), creds)
        assertEquals(listOf("高数"), grades.map { it.title })
    }

    @Test
    fun rawHtmlPrepareAndRegexBuiltins() = runTest {
        assertEquals("202520", CampusExpr.parse("regexFirst('<option value=\"202520\" selected=\"selected\">x</option>', '(?is)<option[^>]*value=\"([^\"]+)\"[^>]*selected')").eval(emptyMap()))
        assertEquals(listOf("1", "2"), CampusExpr.parse("regexAll('a1b2', '(\\d)')").eval(emptyMap()))
        assertEquals(listOf("a", "b"), CampusExpr.parse("split('a,b', ',')").eval(emptyMap()))
        assertEquals(true, CampusExpr.parse("contains('<select id=\"xnxqdm\">', 'xnxqdm')").eval(emptyMap()))
        val json = """
            {"protocol_version":2,"id":"rawtest","version":"1.0.0",
             "fields":[{"key":"baseUrl","kind":"url"}],
             "prepare":[{"request":{"method":"GET","url":"baseUrl + '/week.page'","raw":true},
                         "check":"contains(body, 'xnxqdm')","error":"未登录",
                         "outputs":[["pageTerm","regexFirst(body, '(?is)<option[^>]*value=\"([^\"]+)\"[^>]*selected')"]]}],
             "capabilities":[
               {"id":"timetable","kind":"timetable","title":{"zh-CN":"课表"},
                "request":{"method":"GET","url":"baseUrl + '/kb?term=' + str(pageTerm)"},
                "once":true,"probe":false,"totalWeeks":"1","term":"str(pageTerm)","maxSections":"12",
                "rows":"largestRows(body)",
                "row":{"name":"pick(row, ['n'])","code":"''","sections":"[1, 2]","day":"pick(row, ['d'])","weeks":"[1]"}}
             ]}
        """.trimIndent()
        val pack = CampusPackParser.parsePack(json)
        var kbUrl = ""
        val http = object : HttpService {
            override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult =
                HttpResult(200, """<select id="xnxqdm"><option value="202420">旧</option><option value="202520" selected="selected">新</option></select>""".encodeToByteArray())
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult = error("unused")
            override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>): HttpResult {
                if (url.contains("/kb")) {
                    kbUrl = url
                    return HttpResult(200, """{"rows":[{"n":"高数","d":1}]}""".encodeToByteArray())
                }
                return get(url, headers, 0)
            }
        }
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, mapOf("baseUrl" to "https://x.edu"))
        assertEquals("202520", result.term)
        assertTrue(kbUrl.endsWith("/kb?term=202520"))
        assertEquals(listOf("高数"), courses.map { it.name })
    }

    @Test
    fun timetableParsesStartDateAndTimeSlots() = runTest {
        val json = """
            {"protocol_version":2,"id":"slot_test","version":"1","fields":[{"key":"baseUrl","kind":"url"}],
             "capabilities":[
               {"id":"timetable","kind":"timetable","title":"课表",
                "request":{"method":"GET","url":"baseUrl + '/kb'"},
                "once":true,"probe":false,"totalWeeks":"20","term":"'2026-2027-1'","maxSections":"12",
                "startDate":"'2026-08-31'",
                "timeSlots":"['8:00-8:45', {number: 2, startTime: '09:00', endTime: '09:45'}]",
                "rows":"[{'name':'高数','day':1}]",
                "row":{"name":"pick(row, ['name'])","code":"''","sections":"[1, 2]","day":"pick(row, ['day'])","weeks":"[1]"}}
             ]}
        """.trimIndent()
        val pack = CampusPackParser.parsePack(json)
        val http = object : HttpService {
            override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult =
                HttpResult(200, "ok".encodeToByteArray())
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult = error("unused")
            override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>): HttpResult =
                HttpResult(200, "ok".encodeToByteArray())
        }
        val (_, result) = CampusPackRuntime(http).syncTimetable(pack, mapOf("baseUrl" to "https://x.edu"))
        assertEquals("2026-08-31", result.startDate)
        assertEquals(
            listOf(CampusTimeSlot(1, "08:00", "08:45"), CampusTimeSlot(2, "09:00", "09:45")),
            result.timeSlots,
        )
        assertEquals("08:00-08:45", result.timeSlots.first().range)
    }

    @Test
    fun onceTimetableInfersTotalWeeksFromCourseWeeks() = runTest {
        val json = """
            {"protocol_version":2,"id":"infer_test","version":"1","fields":[{"key":"baseUrl","kind":"url"}],
             "capabilities":[
               {"id":"timetable","kind":"timetable","title":"课表",
                "request":{"method":"GET","url":"baseUrl + '/kb'"},
                "once":true,"probe":false,"term":"'2026-2027-1'","maxSections":"12",
                "rows":"[{'name':'高数','day':1,'weeks':[1,16]}]",
                "row":{"name":"pick(row, ['name'])","code":"''","sections":"[1, 2]","day":"pick(row, ['day'])","weeks":"row['weeks']"}}
             ]}
        """.trimIndent()
        val pack = CampusPackParser.parsePack(json)
        val http = object : HttpService {
            override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult =
                HttpResult(200, "ok".encodeToByteArray())
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult = error("unused")
            override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>): HttpResult =
                HttpResult(200, "ok".encodeToByteArray())
        }
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, mapOf("baseUrl" to "https://x.edu"))
        assertEquals(16, result.totalWeeks)
        assertEquals(listOf(1, 16), courses.single().selectedWeeks)
    }

    @Test
    fun objectLiteralsFlatMapAndIndexParam() {
        val eval = { src: String -> CampusExpr.parse(src).eval(emptyMap()) }
        assertEquals(mapOf("a" to 1L, "b" to "x"), eval("{ a: 1, 'b': 'x' }"))
        assertEquals(listOf(10L, 11L, 20L, 21L), eval("flatMap([10, 20], fn(x) { [x, x + 1] })"))
        assertEquals(listOf(5L, 7L), eval("filter([5, 6, 7], fn(x, i) { i != 1 })"))
        assertEquals(listOf(mapOf("n" to "a", "i" to 0L), mapOf("n" to "b", "i" to 1L)), eval("[{n: 'a', i: 0}, {n: 'b', i: 1}]"))
    }

    @Test
    fun sectionsSupportsDashAndComma() {
        assertEquals(listOf(1L, 2L), CampusExpr.parse("sections('1,2', '')").eval(emptyMap()))
        assertEquals(listOf(1L, 2L), CampusExpr.parse("sections('1-2', '')").eval(emptyMap()))
        assertEquals(listOf(3L, 4L), CampusExpr.parse("sections('', '3-4')").eval(emptyMap()))
    }

    @Test
    fun todayBuiltinReturnsIsoDate() {
        val today = CampusExpr.parse("today()").eval(emptyMap()) as String
        assertTrue(Regex("""\d{4}-\d{2}-\d{2}""").matches(today))
    }

    @Test
    fun recordColumnsExposeSemanticFieldsAndExamSyncMapsToAgenda() = runTest {
        val json = """
            {"protocol_version":2,"id":"demo_exam","name":"考试","version":"1","fields":[{"key":"baseUrl","label":"地址"}],
             "capabilities":[{"id":"exams","kind":"records","title":"考试","request":{"url":"baseUrl + '/exam'"},
              "rows":"body['rows']","rowTitle":"row['name']",
              "columns":[
                {"key":"time","label":{"zh-CN":"时间"},"expr":"row['time']"},
                {"key":"location","label":{"zh-CN":"地点"},"expr":"row['room']"},
                {"key":"seat","label":{"zh-CN":"座位号"},"expr":"row['seat']"}
              ]}]}
        """.trimIndent()
        val pack = CampusPackParser.parseSpec(json)
        val http = object : HttpService {
            override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult =
                HttpResult(200, "".encodeToByteArray())
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult = error("unused")
            override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>): HttpResult =
                HttpResult(200, """{"rows":[{"name":"高等数学","time":"2026年1月10日 09:00-11:00","room":"A101","seat":"12"}]}""".encodeToByteArray())
        }
        val records = CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().first(), mapOf("baseUrl" to "https://x.edu"))
        assertEquals("2026年1月10日 09:00-11:00", records.single().fields["time"])
        assertEquals("A101", records.single().fields["location"])
        val items = CampusExamSync.toAgendaItems(pack.id, records, now = 123L)
        val item = items.single()
        assertEquals("高等数学", item.title)
        assertEquals("2026-01-10", item.date)
        assertEquals("09:00", item.startTime)
        assertEquals("11:00", item.endTime)
        assertEquals("A101", item.location)
        assertEquals("12", item.exam?.seat)
        assertTrue(item.id.startsWith("cp_exam_demo_exam_"))
        assertEquals("2026-01-05", CampusExamSync.parseExamTime("2026/1/5 9:00")?.date)
        assertEquals("09:00", CampusExamSync.parseExamTime("2026/1/5 9:00")?.start)
        assertNull(CampusExamSync.parseExamTime("暂未安排"))
    }

    @Test
    fun creditsSummaryReadsFieldsAndFallsBackToDetails() {
        val records = listOf(
            CampusRecord("高数", listOf("成绩 95", "学分 4"), fields = mapOf("score" to "95", "credits" to "4")),
            CampusRecord("英语", listOf("成绩 80", "学分 3"), fields = mapOf("score" to "80", "credits" to "3")),
            CampusRecord("物理", listOf("成绩 50", "学分 5"), fields = mapOf("score" to "50", "credits" to "5")),
            CampusRecord("选修", listOf("成绩 合格", "学分 1")),
        )
        val summary = CampusCredits.summarize(records)
        assertEquals(8.0, summary.earned)
        assertEquals(13.0, summary.total)
        assertEquals(3, summary.passedCount)
        assertEquals(1, summary.failedCount)
        assertEquals("8", CampusCredits.formatCredit(summary.earned))
    }

    @Test
    fun gbkHtmlDecodedAndSecondTableSelectedByHtmlGrids() = runTest {
        val json = """
            {"protocol_version":2,"id":"gbk_demo","name":"GBK","version":"1","fields":[{"key":"baseUrl","label":"地址"}],
             "capabilities":[{"id":"grades","kind":"records","title":"成绩","request":{"url":"baseUrl + '/score'","raw":true},
              "rows":"flatMap(htmlGrids(body), fn(g) { let cells = g['cells']; let h = filter(cells, fn(c) { c['row'] == 0 && contains(c['text'], '课程名称') }); let r = filter(cells, fn(c) { c['row'] == 1 }); len(h) > 0 && len(r) > 0 ? [{ v: r[0]['text'], s: r[1]['text'] }] : [] })",
              "rowTitle":"row['v']","columns":[{"key":"score","label":{"zh-CN":"成绩"},"expr":"row['s']"}]}]}
        """.trimIndent()
        val pack = CampusPackParser.parseSpec(json)
        val html = "<html><head><meta charset=\"gb2312\"></head><body><table><tr><td>布局</td></tr></table><table><tr><td>课程名称</td><td>成绩</td></tr><tr><td>高等数学</td><td>92</td></tr></table></body></html>"
        val http = object : HttpService {
            override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult = HttpResult(200, java.nio.charset.Charset.forName("GBK").let { html.toByteArray(it) })
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult = error("unused")
            override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>): HttpResult =
                HttpResult(200, java.nio.charset.Charset.forName("GBK").let { html.toByteArray(it) })
        }
        val records = CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().first(), mapOf("baseUrl" to "https://x.edu"))
        assertEquals(1, records.size)
        assertEquals("高等数学", records.single().title)
        assertEquals("92", records.single().fields["score"])
    }


    @Test
    fun captchaModelMustBeDeclaredByPackAndOldVendorBuiltinIsRemoved() {
        // 验证码模型必须由功能包声明，应用不内置模型
        assertFailsWith<CampusEvalException> {
            CampusExpr.parse("zfCaptcha(body)").eval(mapOf("body" to byteArrayOf(1, 2, 3)))
        }
        assertFailsWith<CampusEvalException> {
            CampusExpr.parse("captcha(body, 'missing')").eval(mapOf("body" to byteArrayOf(1, 2, 3)))
        }
        // 验证码模型必须完整合法，否则整个包解析失败，避免运行到登录时才报错
        assertFailsWith<IllegalArgumentException> {
            CampusPackParser.parsePack(
                """{"protocol_version":2,"id":"bad_captcha","name":"坏模型","version":"1","fields":[],
                    "captcha_models":{"m":{"alphabet":"01","char_count":1,"weights_base64":"not-base64!!"}},
                    "capabilities":[{"id":"t","kind":"records","title":"x","request":{"method":"GET","url":"'http://x'"},
                      "rows":"[]","rowTitle":"''"}]}"""
            )
        }
        assertFailsWith<IllegalArgumentException> {
            CampusPackParser.parsePack(
                """{"protocol_version":2,"id":"bad_captcha2","name":"坏模型","version":"1","fields":[],
                    "captcha_models":{"m":{"alphabet":"01","char_count":1,"weights_base64":"AAAAAA=="}},
                    "capabilities":[{"id":"t","kind":"records","title":"x","request":{"method":"GET","url":"'http://x'"},
                      "rows":"[]","rowTitle":"''"}]}"""
            )
        }
    }

    @Test
    fun loginBlockRetriesCaptchaKeepsSessionAndRunsPrepareAndCapability() = runTest {
        val json = """
            {"protocol_version":2,"id":"login_demo","name":"登录示例","version":"2.0.0",
             "fields":[{"key":"baseUrl","label":"地址"},{"key":"username","label":"学号"},{"key":"password","kind":"secret","label":"密码"}],
             "defs":{"xmParam":"contains(xm, '%') ? xm : urlEncode(xm, 'gbk')"},
             "login":{"attempts":2,
              "steps":[
               {"request":{"method":"GET","url":"trim(baseUrl) + '/default2.aspx'","raw":true,"charset":"utf-8"},
                "outputs":[["sBase","let m = regexFirst(finalUrl, '^(https?://[^/]+/\\([^)]+\\))', 1); len(m) > 0 ? m : trim(baseUrl)"],["vs","regexFirst(body, 'name=\"__VIEWSTATE\" value=\"([^\"]+)\"', 1)"]]},
               {"request":{"method":"GET","url":"sBase + '/CheckCode.aspx'","binary":true},
                "check":"len(body) == 2","outputs":[["code","'abcd'"]]},
               {"request":{"method":"POST","url":"sBase + '/default2.aspx'","raw":true,"charset":"gbk",
                "body":{"__VIEWSTATE":"vs","txtUserName":"trim(username)","TextBox2":"trim(password)","txtSecretCode":"code","RadioButtonList1":"'学生'"}},
                "outputs":[["sBase","let m = regexFirst(finalUrl, '^(https?://[^/]+/\\([^)]+\\))', 1); len(m) > 0 ? m : sBase"]]}
              ],
              "success":"(contains(finalUrl, 'xs_main.aspx') || contains(body, 'xs_main.aspx')) && !contains(body, 'txtSecretCode')",
              "error":"login failed"},
             "prepare":[{"request":{"method":"GET","url":"sBase + '/xs_main.aspx?xh=' + trim(username)","raw":true},
               "check":"!contains(body, 'txtSecretCode')",
               "outputs":[["xm","regexFirst(body, 'xm=([^&\"\\s>]+)', 1)"]]}],
             "capabilities":[{"id":"grades","kind":"records","title":"成绩",
               "request":{"method":"GET","url":"sBase + '/grades?xh=' + trim(username) + '&xm=' + xmParam"},
               "rows":"body['items']","rowTitle":"row['n']","columns":[{"key":"score","label":{"zh-CN":"成绩"},"expr":"row['s']"}]}]}
        """.trimIndent()
        val pack = CampusPackParser.parseSpec(json)
        var loginPageCalls = 0
        var postCalls = 0
        val requested = mutableListOf<String>()
        val http = object : HttpService {
            override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult = error("unused")
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult = error("unused")
            override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>): HttpResult {
                requested += "$method $url"
                when {
                    url.endsWith("/default2.aspx") && method == "GET" -> {
                        loginPageCalls++
                        val token = if (loginPageCalls == 1) "tok1" else "tok2"
                        val html = "<input type=\"hidden\" name=\"__VIEWSTATE\" value=\"VS$loginPageCalls\" />"
                        return HttpResult(200, html.encodeToByteArray(), finalUrl = "http://x.edu/($token)/default2.aspx")
                    }
                    url.endsWith("/CheckCode.aspx") -> return HttpResult(200, byteArrayOf(1, 2), finalUrl = url)
                    url.endsWith("/default2.aspx") && method == "POST" -> {
                        postCalls++
                        if (postCalls == 1) {
                            return HttpResult(200, "<input name=\"txtSecretCode\" value=\"\" />".encodeToByteArray(), finalUrl = url)
                        }
                        return HttpResult(200, "<html>xs_main.aspx 欢迎</html>".encodeToByteArray(), finalUrl = "http://x.edu/(tok2)/xs_main.aspx?xh=123")
                    }
                    url.contains("/xs_main.aspx?xh=") -> {
                        val html = "<a href=\"xskbcx.aspx?xh=123&xm=%D5%C5%C8%FD&gnmkdm=N121603\">课表</a>"
                        return HttpResult(200, html.encodeToByteArray(), finalUrl = url)
                    }
                    url.contains("/grades?") -> return HttpResult(200, "{\"items\":[{\"n\":\"高数\",\"s\":\"95\"}]}".encodeToByteArray(), finalUrl = url)
                }
                error("unexpected request $method $url body=$body")
            }
        }
        val records = CampusPackRuntime(http).loadRecords(
            pack, pack.recordsCapabilities().first(),
            mapOf("baseUrl" to "http://x.edu", "username" to "123", "password" to "pw"),
        )
        assertEquals(1, records.size)
        assertEquals("高数", records.single().title)
        assertEquals("95", records.single().fields["score"])
        assertEquals(2, loginPageCalls)
        assertEquals(2, postCalls)
        assertTrue(requested.any { it.contains("/(tok2)/xs_main.aspx?xh=123") })
        assertTrue(requested.any { it.contains("/(tok2)/grades?xh=123&xm=%D5%C5%C8%FD") }, requested.joinToString("\n"))
        assertTrue(requested.any { it.startsWith("POST") && it.contains("/(tok2)/default2.aspx") })
    }

    @Test
    fun loginStopsOnFatalServerMessageAndSurfacesIt() = runTest {
        val json = """
            {"protocol_version":2,"id":"login_fatal","name":"登录失败","version":"1.0.0",
             "fields":[{"key":"baseUrl","label":"地址"},{"key":"username","label":"学号"},{"key":"password","kind":"secret","label":"密码"}],
             "login":{"attempts":4,
              "steps":[
               {"request":{"method":"GET","url":"trim(baseUrl) + '/default2.aspx'","raw":true},
                "outputs":[["sBase","trim(baseUrl)"]]},
               {"request":{"method":"POST","url":"sBase + '/default2.aspx'","raw":true,
                "body":{"txtUserName":"trim(username)","TextBox2":"trim(password)"}}}
              ],
              "success":"contains(body, 'xs_main.aspx')",
              "message":"let a = regexFirst(body, \"alert\\\\(\\\\'([^\\\\']+)\\\\'\\\\)\", 1); len(a) > 0 ? a : ''",
              "stop":"contains(body, '密码错误') || contains(body, '锁定')",
              "error":"generic login failed"},
             "capabilities":[{"id":"grades","kind":"records","title":"成绩",
               "request":{"method":"GET","url":"sBase + '/grades'"},
               "rows":"body['items']","rowTitle":"row['n']","columns":[{"key":"score","label":{"zh-CN":"成绩"},"expr":"row['s']"}]}]}
        """.trimIndent()
        val pack = CampusPackParser.parseSpec(json)
        var posts = 0
        val http = object : HttpService {
            override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult = error("unused")
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult = error("unused")
            override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>): HttpResult {
                return when {
                    method == "GET" -> HttpResult(200, "<input name=\"__VIEWSTATE\" />".encodeToByteArray(), finalUrl = url)
                    else -> {
                        posts++
                        val html = "<script language='javascript'>alert('密码错误，账号已锁定');</script>"
                        HttpResult(200, html.encodeToByteArray(), finalUrl = url)
                    }
                }
            }
        }
        val error = assertFailsWith<IllegalStateException> {
            CampusPackRuntime(http).loadRecords(
                pack, pack.recordsCapabilities().first(),
                mapOf("baseUrl" to "http://x.edu", "username" to "123", "password" to "bad"),
            )
        }
        assertEquals("密码错误，账号已锁定", error.message)
        assertEquals(1, posts)
    }

    @Test
    fun recordCheckSurfacesServerAlertInsteadOfEmptyList() = runTest {
        val json = """
            {"protocol_version":2,"id":"gate","name":"查询拦截","version":"1.0.0",
             "fields":[{"key":"baseUrl","label":"地址"}],
             "capabilities":[
              {"id":"grades","title":"成绩","kind":"records","action":"查成绩",
               "request":{"method":"GET","url":"trim(baseUrl) + '/grades'","raw":true,"charset":"utf-8"},
               "check":"!contains(body, 'alert(')",
               "message":"let a = regexFirst(body, \"alert\\('([^']+)'\\)\", 1); len(a) > 0 ? a : ''",
               "error":"查询失败",
               "rows":"[]","rowTitle":"'x'","columns":[]}
             ]}
        """.trimIndent()
        val pack = CampusPackParser.parseSpec(json)
        val http = object : HttpService {
            override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult =
                HttpResult(200, "<script>alert('请先完成教学质量评价');</script>".encodeToByteArray(), finalUrl = url)
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult =
                error("unexpected post")
            override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>): HttpResult =
                get(url, headers, maxBytes = 0)
        }
        val error = assertFailsWith<IllegalStateException> {
            CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().single(), mapOf("baseUrl" to "http://x.edu"))
        }
        assertEquals("请先完成教学质量评价", error.message)
    }

    @Test
    fun creditRequirementsMatchGradesByTypeAndCategory() {
        val requirements = listOf(
            CampusRecord("任意选修课", emptyList(), mapOf("required" to "10", "group" to "毕业学分要求")),
            CampusRecord("公共课", emptyList(), mapOf("required" to "43", "group" to "毕业学分要求")),
            CampusRecord("“四史”教育类", emptyList(), mapOf("required" to "1", "group" to "公选课学分要求")),
        )
        val grades = listOf(
            CampusRecord("党课", emptyList(), mapOf("type" to "任意选修课", "category" to "“四史”教育类", "credits" to "1.5", "score" to "87")),
            CampusRecord("体育1", emptyList(), mapOf("type" to "公共课", "credits" to "1.0", "score" to "76")),
            CampusRecord("挂科课", emptyList(), mapOf("type" to "公共课", "credits" to "2.0", "score" to "45")),
        )
        val progress = CampusCredits.requirements(requirements, grades)
        assertEquals(3, progress.size)
        val byTitle = progress.associateBy { it.title }
        assertEquals(1.5, byTitle.getValue("任意选修课").earned)
        assertEquals(1.0, byTitle.getValue("公共课").earned)
        assertEquals(1.5, byTitle.getValue("“四史”教育类").earned)
        assertEquals(0.0, byTitle.getValue("“四史”教育类").remaining)
        assertEquals(42.0, byTitle.getValue("公共课").remaining)
    }

    @Test
    fun packWithoutCapabilitiesIsRejected() {
        val catalogue = CampusPackParser.parseCatalogue(
            """{"protocol_version":2,"packs":[{"id":"nocap","name":"无能力学校","version":"1.0.0","category":"school","path":"packs/nocap.json"}]}"""
        )
        assertEquals(listOf("nocap"), catalogue.packs.map { it.id })
        assertTrue(catalogue.packs.single().capabilities.isEmpty())
        assertFailsWith<IllegalArgumentException> {
            CampusPackParser.parsePack(
                """{"protocol_version":2,"id":"nocap","name":"无能力学校","version":"1.0.0","category":"school",
                    "fields":[{"key":"studentId","label":"学号"}],
                    "library":{"school_id":"demo","adapter_id":"A1","asset_js_path":"resources/demo/a.js"}}"""
            )
        }
    }

    @Test
    fun thirdPartyRecordsCapabilityAndCreditsMatchKeyWorkWithoutAppChanges() = runTest {
        // 模拟第三方新学校：自定义能力 id（classrooms）+ 非中文分组名 + 显式 match 键
        val json = """
            {"protocol_version":2,"id":"third_party","name":"第三方学校","version":"1.0.0",
             "fields":[{"key":"token","kind":"secret","label":"令牌"}],
             "capabilities":[
              {"id":"classrooms","kind":"records","title":"空教室查询","action":"查询空教室",
               "request":{"method":"GET","url":"'https://jw.example/rooms'","headers":{"Authorization":"trim(token)"}},
               "rows":"body['rooms']","rowTitle":"row['room']",
               "columns":[{"label":"容量","expr":"row['cap']"},{"key":"building","label":"楼栋","expr":"row['building']"}]},
              {"id":"grades","kind":"records","title":"成绩","action":"查成绩",
               "request":{"method":"GET","url":"'https://jw.example/grades'","headers":{"Authorization":"trim(token)"}},
               "rows":"body['grades']","rowTitle":"row['course']",
               "columns":[{"key":"score","expr":"row['score']"},{"key":"credits","expr":"row['credit']"},
                 {"key":"category","expr":"row['category']"},{"key":"type","expr":"row['type']"}]},
              {"id":"credits","kind":"records","title":"学分要求","action":"查要求",
               "request":{"method":"GET","url":"'https://jw.example/req'","headers":{"Authorization":"trim(token)"}},
               "rows":"body['req']","rowTitle":"row['name']",
               "columns":[{"key":"required","expr":"row['need']"},{"key":"group","expr":"row['group']"},
                 {"key":"match","expr":"row['match']"}]}
             ]}
        """.trimIndent()
        val pack = CampusPackParser.parseSpec(json)
        val http = object : HttpService {
            override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult = error("unused")
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult = error("unused")
            override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>): HttpResult {
                assertEquals("Bearer abc", headers["Authorization"])
                val text = when {
                    url.endsWith("/rooms") -> """{"rooms":[{"room":"A101","cap":"60","building":"一教"}]}"""
                    url.endsWith("/grades") -> """{"grades":[{"course":"数学","score":"88","credit":"4","category":"SCI","type":"MATH"}]}"""
                    else -> """{"req":[{"name":"SCI","need":"12","group":"Science requirements","match":"category"},{"name":"英语","need":"8","group":"Language requirements","match":"title"}]}"""
                }
                return HttpResult(200, text.encodeToByteArray())
            }
        }
        val runtime = CampusPackRuntime(http)
        val creds = mapOf("token" to "Bearer abc")
        val rooms = pack.recordsCapabilities().first { it.id == "classrooms" }
        val roomRecords = runtime.loadRecords(pack, rooms, creds)
        assertEquals(listOf("A101"), roomRecords.map { it.title })
        assertEquals("一教", roomRecords.single().fields["building"])
        assertEquals(listOf("容量 60", "楼栋 一教"), roomRecords.single().details)

        val grades = runtime.loadRecords(pack, pack.recordsCapabilities().first { it.id == "grades" }, creds)
        val requirements = runtime.loadRecords(pack, pack.recordsCapabilities().first { it.id == "credits" }, creds)
        val progress = CampusCredits.requirements(requirements, grades).associateBy { it.title }
        assertEquals(4.0, progress.getValue("SCI").earned)
        assertEquals(0.0, progress.getValue("英语").earned)
        // 无「毕业学分要求/公选课学分要求」分组时，总览回退到第一组
        assertEquals(listOf("SCI"), CampusCredits.primary(progress.values.toList()).map { it.title })
    }

    @Test
    fun timetableMaxSectionsBoundsCoursesAndIsVisibleToExpressions() = runTest {
        val json = """
            {"protocol_version":2,"id":"sections_demo","name":"节次","version":"1","fields":[],
             "capabilities":[{"id":"timetable","kind":"timetable","title":"课表",
              "request":{"method":"GET","url":"'https://jw.example/kb'"},
              "once":true,"probe":false,"totalWeeks":"2","term":"'2026-1'","maxSections":"4",
              "rows":"body['rows']",
              "row":{"day":"row['day']","weeks":"[1, 2]","name":"row['name'] + '-' + str(maxSections)",
                "code":"row['code']","teacher":"''","room":"''","sections":"row['sections']","note":"''"}}]}
        """.trimIndent()
        val pack = CampusPackParser.parsePack(json)
        val http = object : HttpService {
            override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult = error("unused")
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult = error("unused")
            override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>): HttpResult =
                HttpResult(200, """{"rows":[{"day":1,"name":"高数","code":"M1","sections":[1,2]},{"day":1,"name":"超界课","code":"X1","sections":[5,6]}]}""".encodeToByteArray())
        }
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, emptyMap())
        assertEquals(1, courses.size)
        assertEquals("高数-4", courses.single().name)
        assertEquals("2026-1", result.term)
    }

    @Test
    fun examSyncUsesExamNameKey() {
        val records = listOf(
            CampusRecord("高等数学", listOf("考试类型 闭卷", "时间 2026-01-10 09:00-11:00"), mapOf("examName" to "闭卷", "time" to "2026-01-10 09:00-11:00")),
        )
        val item = CampusExamSync.toAgendaItems("p", records, now = 1L).single()
        assertEquals("闭卷", item.note)
    }

    private fun weekJson(week: Int, withSports: Boolean): String {
        val math = """{"n":"高等数学","c":"C1","g":"1班","t":"张老师","r":"A101","jcdm":"1,2","jcxx":"","bz":""}"""
        val sports = """{"n":"体育","c":"C2","g":"2班","t":"李老师","r":"操场","jcdm":"","jcxx":"3-4","bz":"跑鞋"}"""
        val mon = """[$math]"""
        val tue = if (withSports) """[$sports]""" else "[]"
        return """{"total":2,"week":$week,"term":"2026-1","maxjc":10,"mon":$mon,"tue":$tue}"""
    }

    @Test
    fun syncTimeExpiresAfter24Hours() {
        AppStorage.init { InMemoryKeyValueStore() }
        val now = 1_000_000_000_000L
        assertTrue(CampusSyncTime.isStale(CampusSyncTime.GRADES, now))
        CampusSyncTime.markSynced(CampusSyncTime.GRADES, now)
        assertEquals(false, CampusSyncTime.isStale(CampusSyncTime.GRADES, now + 23L * 60 * 60 * 1000))
        assertEquals(true, CampusSyncTime.isStale(CampusSyncTime.GRADES, now + 24L * 60 * 60 * 1000))
        CampusSyncTime.clear(CampusSyncTime.GRADES)
        assertTrue(CampusSyncTime.isStale(CampusSyncTime.GRADES, now))
    }

    @Test
    fun gradeStorePersistsAndReloadsRecords() {
        AppStorage.init { InMemoryKeyValueStore() }
        assertTrue(CampusGradeStore.load().isEmpty())
        val records = listOf(
            CampusRecord("高等数学", listOf("成绩 95", "学分 4"), mapOf("score" to "95", "credits" to "4")),
            CampusRecord("大学英语", listOf("成绩 88", "学分 2"), mapOf("score" to "88", "credits" to "2")),
        )
        CampusGradeStore.save(records)
        assertEquals(records, CampusGradeStore.load())
        CampusGradeStore.clear()
        assertTrue(CampusGradeStore.load().isEmpty())
    }

    @Test
    fun timetableRowCustomTimesOverrideSlotsAndGuardMerging() = runTest {
        val json = """
            {"protocol_version":2,"id":"row_time","version":"1","fields":[],
             "capabilities":[{"id":"timetable","kind":"timetable","title":"课表",
              "request":{"method":"GET","url":"'https://jw.example/kb'"},
              "once":true,"mergeAdjacent":true,"probe":false,"totalWeeks":"4","term":"'2026-1'","maxSections":"12",
              "rows":"body['rows']",
              "row":{"name":"row['name']","code":"row['code']","teacher":"row['teacher']","room":"row['room']",
                "sections":"row['sections']","day":"row['day']","weeks":"row['weeks']",
                "startTime":"row['startTime']","endTime":"row['endTime']"}}]}
        """.trimIndent()
        val pack = CampusPackParser.parsePack(json)
        val responseBody = """
            {"rows":[
              {"name":"实验课","code":"E1","teacher":"王","room":"实验楼","sections":[3,4],"day":2,"weeks":[1],"startTime":"10:20","endTime":"12:00"},
              {"name":"实验课","code":"E1","teacher":"王","room":"实验楼","sections":[3,4],"day":2,"weeks":[1],"startTime":"10:20","endTime":"11:50"},
              {"name":"主课","code":"M1","teacher":"张","room":"A1","sections":[1,1],"day":1,"weeks":[1],"startTime":"08:00","endTime":"08:45"},
              {"name":"主课","code":"M1","teacher":"张","room":"A1","sections":[2,2],"day":1,"weeks":[1],"startTime":"08:45","endTime":"09:30"},
              {"name":"普通课","code":"P1","teacher":"李","room":"B1","sections":[5,6],"day":3,"weeks":[1],"startTime":"8:00","endTime":"7:00"},
              {"name":"普通课","code":"P2","teacher":"李","room":"B2","sections":[5,6],"day":3,"weeks":[1],"startTime":"8:00"},
              {"name":"超界课","code":"X1","teacher":"李","room":"B3","sections":[13,14],"day":4,"weeks":[1]}
            ]}
        """.trimIndent()
        val http = object : HttpService {
            override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult = error("unused")
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult = error("unused")
            override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>): HttpResult =
                HttpResult(200, responseBody.encodeToByteArray(), finalUrl = url)
        }
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, emptyMap())
        assertEquals(1, result.skippedRows)
        val lab = courses.filter { it.name == "实验课" }
        assertEquals(2, lab.size, "同节次真实时间不同不得合并: $lab")
        assertEquals(setOf("10:20" to "12:00", "10:20" to "11:50"), lab.map { it.customStartTime to it.customEndTime }.toSet())
        assertTrue(lab.all { it.isCustomTime && it.startSection == 3 && it.endSection == 4 })
        val main = courses.single { it.name == "主课" }
        assertEquals(1, main.startSection)
        assertEquals(2, main.endSection)
        assertTrue(main.isCustomTime)
        assertEquals("08:00", main.customStartTime)
        assertEquals("09:30", main.customEndTime)
        val normal = courses.filter { it.name == "普通课" }
        assertEquals(2, normal.size)
        assertTrue(normal.none { it.isCustomTime || it.customStartTime != null || it.customEndTime != null })
    }

    @Test
    fun creditsKeepExplicitDoneWhenGradesCannotMatchOrSummaryRecord() {
        val requirements = listOf(
            CampusRecord("毕业学分要求", emptyList(), mapOf("required" to "160", "group" to "毕业学分要求", "done" to "98")),
            CampusRecord("通识必修", emptyList(), mapOf("required" to "40", "group" to "毕业学分要求", "match" to "category", "done" to "25")),
            CampusRecord("公共课", emptyList(), mapOf("required" to "43", "group" to "毕业学分要求", "match" to "type", "done" to "99")),
            CampusRecord("坏数据", emptyList(), mapOf("required" to "10", "group" to "其他", "done" to "-1")),
        )
        val grades = listOf(
            CampusRecord("体育", emptyList(), mapOf("type" to "公共课", "category" to "其他", "credits" to "2", "score" to "80")),
        )
        val byTitle = CampusCredits.requirements(requirements, grades).associateBy { it.title }
        assertEquals(98.0, byTitle.getValue("毕业学分要求").earned)
        assertEquals(25.0, byTitle.getValue("通识必修").earned)
        // match 能匹配到有效成绩时仍以成绩汇总为准，不被 done 覆盖
        assertEquals(2.0, byTitle.getValue("公共课").earned)
        assertEquals(0.0, byTitle.getValue("坏数据").earned)
    }

    @Test
    fun capabilityExpressionsSeeHttpStatusAndFinalUrl() = runTest {
        val json = """
            {"protocol_version":2,"id":"env_test","version":"1","fields":[],
             "capabilities":[
              {"id":"timetable","kind":"timetable","title":"课表",
               "request":{"method":"GET","url":"'https://jw.example/kb'"},
               "once":true,"probe":false,"totalWeeks":"1","term":"'2026-1'","maxSections":"12",
               "rows":"httpStatus == 200 && contains(finalUrl, '/kb-redirect') ? [{'name': '课表-' + str(httpStatus), 'day': 1}] : []",
               "row":{"name":"row['name']","code":"''","sections":"[1,2]","day":"row['day']","weeks":"[1]"}},
              {"id":"grades","kind":"records","title":"成绩","action":"查成绩",
               "request":{"method":"GET","url":"'https://jw.example/grades'","raw":true},
               "check":"httpStatus == 200 && contains(finalUrl, '/grades-redirect')",
               "rows":"[{'n': trim(body), 's': str(httpStatus), 'u': finalUrl}]",
               "rowTitle":"row['n']",
               "columns":[{"key":"score","label":"成绩","expr":"row['s'] + '|' + row['u']"}]}
             ]}
        """.trimIndent()
        val pack = CampusPackParser.parsePack(json)
        val http = object : HttpService {
            override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult = error("unused")
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult = error("unused")
            override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>): HttpResult =
                when {
                    url.endsWith("/kb") -> HttpResult(200, """{"name":"高数"}""".encodeToByteArray(), finalUrl = "https://jw.example/kb-redirect")
                    else -> HttpResult(200, "数学".encodeToByteArray(), finalUrl = "https://jw.example/grades-redirect")
                }
        }
        val runtime = CampusPackRuntime(http)
        val (courses, _) = runtime.syncTimetable(pack, emptyMap())
        assertEquals(listOf("课表-200"), courses.map { it.name })
        val record = runtime.loadRecords(pack, pack.recordsCapabilities().single(), emptyMap()).single()
        assertEquals("数学", record.title)
        assertEquals("200|https://jw.example/grades-redirect", record.fields["score"])
    }

    @Test
    fun multiSegmentDiffKeepsDistinctSegmentsWithoutFalseChanges() {
        fun course(id: String, room: String, startWeek: Int, endWeek: Int, weeks: List<Int>, customStart: String? = null) = Course(
            id = id, name = "高等数学", classroom = room, teacher = "张老师",
            dayOfWeek = 1, startSection = 1, endSection = 2,
            startWeek = startWeek, endWeek = endWeek, weekType = Course.WEEK_TYPE_ALL,
            colorRes = 0L, selectedWeeks = weeks,
            isCustomTime = customStart != null, customStartTime = customStart,
            customEndTime = customStart?.let { "10:30" },
        )
        val old = listOf(
            course("a", "A101", 1, 8, (1..8).toList(), "08:00"),
            course("b", "B202", 9, 16, (9..16).toList()),
            course("c", "C303", 1, 16, listOf(2, 4, 6)),
        )
        val same = old.reversed()
        val unchanged = CampusUpdateStore.diff(old, same)
        assertEquals(CampusCourseDiff(added = 0, removed = 0, changed = 0, total = 3), unchanged)
        val moved = listOf(old[0].copy(classroom = "D404"), old[1], old[2])
        val changed = CampusUpdateStore.diff(old, moved)
        assertEquals(1, changed.added)
        assertEquals(1, changed.removed)
        assertEquals(1, changed.changed)
        assertEquals(3, changed.total)
    }

    @Test
    fun scoreValuesRoundToAtMostTwoDecimals() = runTest {
        assertEquals("60.95", CampusCredits.formatScore("60.948"))
        assertEquals("61", CampusCredits.formatScore("60.996"))
        assertEquals("85.5", CampusCredits.formatScore("85.500"))
        assertEquals("0.13", CampusCredits.formatScore("0.125"))
        assertEquals("100", CampusCredits.formatScore("100"))
        assertEquals("优秀", CampusCredits.formatScore(" 优秀 "))
        assertEquals("成绩 60.95", CampusCredits.formatDetail("成绩 60.948"))
        assertEquals("补考成绩 60.95", CampusCredits.formatDetail("补考成绩 60.948"))
        assertEquals("学分 2.345", CampusCredits.formatDetail("学分 2.345"))
        assertTrue(CampusCredits.isFailed("59.994"))
        assertFalse(CampusCredits.isFailed("59.995"))
        assertEquals("85.56", CampusCredits.formatCredit(85.555))
    }

    @Test
    fun recordsNormalizeScoreColumnsToAtMostTwoDecimals() = runTest {
        val json = """
            {"protocol_version":2,"id":"score_fmt","version":"1","fields":[],
             "capabilities":[{"id":"grades","kind":"records","title":"成绩",
              "request":{"url":"'https://x.edu/g'","raw":true},
              "rows":"[{'n':'高等数学','s':'60.948','c':'2.345'}]","rowTitle":"row['n']",
              "columns":[{"key":"score","label":"成绩","expr":"row['s']"},
                {"label":"补考成绩","expr":"row['s']"},
                {"key":"credits","label":"学分","expr":"row['c']"}]}]}
        """.trimIndent()
        val pack = CampusPackParser.parseSpec(json)
        val http = object : HttpService {
            override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult = error("unused")
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>): HttpResult = error("unused")
            override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>): HttpResult =
                HttpResult(200, "{}".encodeToByteArray())
        }
        val record = CampusPackRuntime(http).loadRecords(pack, pack.recordsCapabilities().single(), emptyMap()).single()
        assertEquals("60.95", record.fields["score"])
        assertEquals("2.345", record.fields["credits"])
        assertEquals(listOf("成绩 60.95", "补考成绩 60.95", "学分 2.345"), record.details)
    }

    @Test
    fun queryOptionsSourceFollowsDependencies() = runTest {
        val base = CampusPackParser.parsePack(packJson)
        val json = """
            {"protocol_version":2,"id":"demo","version":"2.0.0",
             "authProfiles":{"academic":{"mode":"standard"}},
             "capabilities":[{"id":"classrooms","kind":"records","auth":"academic","title":"空教室查询",
              "action":"查询空教室",
              "parameters":[
                {"key":"campus","label":"校区","default":"1","widget":"dropdown","options":[{"value":"1","label":"北碚校区"}]},
                {"key":"building","label":"教学楼","default":"","widget":"dropdown","options":[{"value":"","label":"全部"},{"value":"08","label":"08教"}]},
                {"key":"floor","label":"楼层","default":"","widget":"dialog","options":[{"value":"","label":"全部楼层"}],
                 "optionsSource":{"method":"GET","url":"trim(baseUrl) + '/room/floorList'",
                  "headers":{"Cookie":"trim(userId)"},
                  "body":{"campusCode":"trim(query['campus'])","buildingCode":"trim(query['building'])"},
                  "dependsOn":["campus","building"],
                  "check":"str(body['code']) == '40001' && body['content'] != null",
                  "rows":"body['content']","value":"str(row['value'])","label":"str(row['label'])"}}],
              "request":{"url":"trim(baseUrl) + '/rooms'"},"rows":"[]","rowTitle":"row",
              "columns":[{"expr":"row"}]}]}
        """.trimIndent()
        val extension = CampusExtension.parse(base, json)
        val profile = extension.profiles.getValue("academic")
        val spec = profile.pack.recordsCapabilities().single()
        val floor = spec.parameters.first { it.key == "floor" }
        val http = FakeHttp { _, url, _ ->
            check("campusCode=1" in url && "buildingCode=08" in url) { url }
            """{"code":"40001","content":[{"value":"3","label":"3楼"},{"value":"6","label":"6楼"}]}"""
        }
        val options = CampusPackRuntime(http, CampusSessionCache()).loadQueryOptions(
            profile.pack, spec, floor,
            mapOf("baseUrl" to "https://example.test", "userId" to "sid=1"),
            mapOf("campus" to "1", "building" to "08"),
        )
        assertEquals(listOf("3" to "3楼", "6" to "6楼"), options.map { it.value to it.label.resolve("zh-CN") })
    }
}
