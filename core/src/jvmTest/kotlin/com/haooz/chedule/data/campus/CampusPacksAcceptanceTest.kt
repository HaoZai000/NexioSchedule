package com.haooz.chedule.data.campus

import com.haooz.chedule.data.platform.HttpResult
import com.haooz.chedule.data.platform.HttpService
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/** 逐个加载真实云端通用包，用代表性教务响应做端到端验收（需设置环境变量 CAMPUS_PACKS_DIR）。 */
class CampusPacksAcceptanceTest {
    private val packsDir: File? = System.getenv("CAMPUS_PACKS_DIR")?.let(::File)
    private fun pack(id: String): CampusPack {
        val dir = packsDir ?: error("CAMPUS_PACKS_DIR not set")
        return CampusPackParser.parsePack(File(dir, "packs/$id.json").readText())
    }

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
        val http = FakeHttp { r ->
            when {
                r.url.endsWith("/wap/mycourseschedule.action") -> {
                    val week = if (r.body.orEmpty().contains("week=")) 1 else 1
                    """{"maxzc":"2","zc":"$week","xn":"2025","xq":"1","maxjc":"12","week1":[
                        {"kcmc":"高等数学","kcdm":"MATH101","skbj":"1班","rkjs":"张老师","skdd":"A101","jcdm":"1,2","jcxx":"","bz":""}
                    ],"week2":[]}"""
                }
                r.url.endsWith("/wap/mygrade.action") -> """{"rows":[{"kcmc":"高等数学","cj":"95","xf":"4","jd":"4.0","kcxz":"必修"}]}"""
                r.url.endsWith("/wap/myexamschedule.action") -> """{"rows":[{"kcmc":"高等数学","kssj":"2026-01-05 08:00","ksdd":"A101","zwh":"12"}]}"""
                else -> "404"
            }
        }
        val pack = pack("kingosoft")
        val creds = mapOf("baseUrl" to "https://jw.example/", "key" to "test-key", "userId" to "2024001", "userType" to "STU")
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds, emptyList())
        assertEquals(1, courses.size)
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
                r.url.contains("method=getKbcxAzc") -> """[{"kcmc":"数据结构","kcbh":"CS201","jxbmc":"1班","jsxm":"王老师","jsmc":"教1-203","kcsj":"10102","kkzc":"1-2周"}]"""
                r.url.contains("method=getCjcx") -> """[{"kcmc":"数据结构","zcj":"92","xf":"4","xqmc":"2025-2026-1"}]"""
                r.url.contains("method=getKscx") -> """[{"kcmc":"数据结构","ksqssj":"2026-01-06 09:00","jsmc":"教1-203","zwh":"8"}]"""
                else -> "404"
            }
        }
        val pack = pack("qiangzhi")
        val creds = mapOf("baseUrl" to "https://jw.example/app.do", "xh" to "2024001", "pwd" to "secret", "weeks" to "2")
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds, emptyList())
        assertEquals("2025-2026-1", result.term)
        val c = courses.single()
        assertEquals("数据结构", c.name); assertEquals(1, c.dayOfWeek); assertEquals(1, c.startSection); assertEquals(2, c.endSection)
        assertEquals(listOf(1, 2), c.selectedWeeks); assertEquals("教1-203", c.classroom)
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
        val creds = mapOf("baseUrl" to "https://jw.example/jwglxt", "xh" to "2024001", "cookie" to "JSESSIONID=x", "xnm" to "2025", "xqm" to "3", "weeks" to "2")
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
        val creds = mapOf("baseUrl" to "https://jw.example/admin", "xh" to "2024001", "cookie" to "JSESSIONID=y", "weeks" to "2")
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
        val creds = mapOf("baseUrl" to "https://jw.example", "cookie" to "JSESSIONID=z", "weeks" to "2")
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
        val creds = mapOf("baseUrl" to "https://eams.example/eams", "cookie" to "JSESSIONID=e", "weeks" to "2")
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
        val creds = mapOf("baseUrl" to "https://neweas.example", "token" to "X-T", "weeks" to "2")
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
        val creds = mapOf("baseUrl" to "https://jw.example", "username" to "2024001", "cookie" to "JSESSIONID=o", "weeks" to "2")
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
            <tr><th>0304</th><td></td><td>
              <div class="kbcontent1">课程乙<br><font title="周次(节次)">测试班1-2周(双)</font><br><font title="教室">教室乙</font></div>
              <div class="kbcontent" style="display:none">课程乙<br><font title="老师">教师乙</font></div>
            </td><td></td><td></td><td></td><td></td><td></td></tr>
            </table>
        """.trimIndent()
        val http = FakeHttp { r -> if (r.url.endsWith("/xskb/xskb_list.do")) kb else "404" }
        val pack = pack("jsxsd")
        val creds = mapOf("baseUrl" to "https://jw.example/jsxsd", "cookie" to "JSESSIONID=q", "xnxqid" to "2025-2026-1", "weeks" to "2")
        val (courses, result) = CampusPackRuntime(http).syncTimetable(pack, creds, emptyList())
        assertEquals("2025-2026-1", result.term)
        val a = courses.single { it.name == "课程甲" }
        assertEquals(1, a.dayOfWeek); assertEquals(1, a.startSection); assertEquals(2, a.endSection)
        assertEquals(listOf(1, 2), a.selectedWeeks); assertEquals("教师甲", a.teacher); assertEquals("教室甲", a.classroom)
        val b = courses.single { it.name == "课程乙" }
        assertEquals(2, b.dayOfWeek); assertEquals(3, b.startSection); assertEquals(4, b.endSection)
        assertEquals(listOf(2), b.selectedWeeks); assertEquals("教师乙", b.teacher); assertEquals("教室乙", b.classroom)
        val req = http.requests.single()
        assertTrue(req.body.orEmpty().contains("xnxq01id=2025-2026-1") && req.headers["Cookie"] == "JSESSIONID=q")
    }
}
