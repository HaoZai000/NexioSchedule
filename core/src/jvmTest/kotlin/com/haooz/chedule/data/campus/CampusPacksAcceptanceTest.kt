package com.haooz.chedule.data.campus

import com.haooz.chedule.data.platform.HttpResult
import com.haooz.chedule.data.platform.HttpService
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Before
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/** 逐个加载真实云端通用包，用代表性教务响应做端到端验收（需设置环境变量 CAMPUS_PACKS_DIR）。 */
class CampusPacksAcceptanceTest {
    private val packsDir: File? = System.getenv("CAMPUS_PACKS_DIR")?.let(::File)

    @Before
    fun requirePackRepository() {
        assumeTrue("CAMPUS_PACKS_DIR not set; skipping live campus pack acceptance", packsDir?.isDirectory == true)
    }

    private fun pack(id: String): CampusPack {
        val dir = packsDir ?: error("CAMPUS_PACKS_DIR not set")
        return CampusPackParser.parsePack(File(dir, "packs/$id.json").readText())
    }

    private fun credentials(pack: CampusPack, draft: Map<String, String>): Map<String, String> =
        CampusPackStore.resolve(pack, emptyMap(), draft)

    private data class Req(val method: String, val url: String, val body: String?, val headers: Map<String, String>)

    private class FakeHttp(private val handler: (Req) -> String) : HttpService {
        val requests = mutableListOf<Req>()
        private fun respond(r: Req): HttpResult {
            synchronized(requests) { requests += r }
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
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds, emptyList())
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
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds, emptyList())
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
        val http = FakeHttp { r ->
            when {
                r.url.contains("xskbcx_cxXsgrkb.html") -> """{"kbList":[{"kcmc":"操作系统","kcbh":"CS301","jxbmc":"1班","xm":"李老师","cdmc":"B101","jcs":"1-2","xqj":"1","zcd":"1-2周"}]}"""
                r.url.contains("cjcx_cxDgXscj.html") -> """{"items":[{"kcmc":"操作系统","cj":"92","jd":"4.0","xf":"3.0","xqmmc":"第一学期"}]}"""
                r.url.contains("kscx_cxXsksxxIndex.html") -> """{"items":[{"kcmc":"操作系统","ksmc":"期末考试","kssj":"2026-01-05 08:00","cdmc":"B101","zwh":"12"}]}"""
                else -> "404"
            }
        }
        val pack = pack("zfsoft")
        val creds = credentials(pack, mapOf("baseUrl" to "https://jw.example/jwglxt", "xh" to "2024001", "cookie" to "JSESSIONID=x", "xnm" to "2025", "xqm" to "3", "weeks" to "2"))
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds, emptyList())
        assertEquals("2025-3", result.term)
        val c = courses.single()
        assertEquals("操作系统", c.name); assertEquals(listOf(1, 2), c.selectedWeeks); assertEquals("B101", c.classroom)
        assertTrue(http.requests.any { it.url.contains("xskbcx_cxXsgrkb.html") && it.url.contains("gnmkdm=N2151") && it.headers["Cookie"] == "JSESSIONID=x" })
        assertTrue(http.requests[0].body.orEmpty().contains("xnm=2025") && http.requests[0].body.orEmpty().contains("xqm=3"))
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
        val (courses, _) = CampusPackRuntime(http).syncTimetable(pack, creds, emptyList())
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
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds, emptyList())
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
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds, emptyList())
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
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds, emptyList())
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
        val (courses, _) = CampusPackRuntime(http).syncTimetable(pack, creds, emptyList())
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
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds, emptyList())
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
        val (courses, _) = CampusPackRuntime(http).syncTimetable(pack, creds, emptyList())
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
        val (courses, _) = CampusPackRuntime(http).syncTimetable(pack, creds, emptyList())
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
        assertEquals(listOf("任意选修课", "专业核心课", "公共课", "艺术、体育类", "“四史”教育类", "数字素养类"), parsed.map { it["title"] })
        assertEquals(listOf("10", "15.50", "43", "2", "1", "2"), parsed.map { it["required"] })
        assertEquals(listOf("毕业学分要求", "毕业学分要求", "毕业学分要求", "公选课学分要求", "公选课学分要求", "公选课学分要求"), parsed.map { it["group"] })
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
            assertTrue(spec.check!!.eval(mapOf("body" to alert), pack.defs) == false, "fafu_jsxy $id should reject alert page")
            val message = (spec.message?.eval(mapOf("body" to alert), pack.defs) as? String).orEmpty()
            assertTrue(message.contains("教学质量评价"), "fafu_jsxy $id message=$message")
            assertTrue(spec.check!!.eval(mapOf("body" to "<table><tr><td>课程</td></tr></table>"), pack.defs) == true)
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
                else -> "404"
            }
        }
        val creds = credentials(pack, mapOf("cookie" to "SESSION=test", "baseUrl" to "https://ywtb.swu.edu.cn", "semester" to ""))
        val runtime = CampusPackRuntime(http)
        val (courses, result) = runtime.syncTimetable(pack, creds, emptyList())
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
    }
}
