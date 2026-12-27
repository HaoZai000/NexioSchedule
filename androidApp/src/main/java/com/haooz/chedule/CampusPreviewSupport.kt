package com.haooz.chedule

import com.haooz.chedule.data.campus.CampusCourseDiff
import com.haooz.chedule.data.campus.CampusCreditsStore
import com.haooz.chedule.data.campus.CampusExamSync
import com.haooz.chedule.data.campus.CampusGradeStore
import com.haooz.chedule.data.campus.CampusPackRepository
import com.haooz.chedule.data.campus.CampusPackRuntime
import com.haooz.chedule.data.campus.CampusPackStore
import com.haooz.chedule.data.campus.CampusPreviewHooks
import com.haooz.chedule.data.campus.CampusRecord
import com.haooz.chedule.data.campus.CampusSyncTime
import com.haooz.chedule.data.campus.CampusUpdateStore
import com.haooz.chedule.data.platform.HttpResult
import com.haooz.chedule.data.platform.HttpService
import com.haooz.chedule.data.repo.AgendaRepository
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.util.localDateTimeAt
import kotlinx.coroutines.runBlocking
import kotlin.time.Clock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.number

/** 仅 `campuspreview` 独立预览安装包使用：注入本地假接口与假数据，方便验证校园全部 6 个功能的 UI。 */
object CampusPreviewSupport {
    private const val PACK_ID = "swu"

    fun install() {
        CampusPreviewHooks.http = PreviewCampusHttpService()
        runBlocking {
            val repo = CampusPackRepository.shared
            val catalogue = repo.refreshCatalogue()
            val summary = catalogue.packs.firstOrNull { it.id == PACK_ID } ?: return@runBlocking
            repo.downloadPack(summary)
            repo.selectPack(PACK_ID)
            CampusPackStore.save(
                PACK_ID,
                mapOf(
                    "cookie" to "preview-cookie",
                    "baseUrl" to "https://preview.swu.invalid",
                    "semester" to "2026-2027_1",
                ),
            )
            CampusGradeStore.save(previewGrades())
            CampusCreditsStore.save(previewCredits())
            CampusSyncTime.markSynced(CampusSyncTime.GRADES)
            CampusSyncTime.markSynced(CampusSyncTime.CREDITS)
            CampusSyncTime.markSynced(CampusSyncTime.EXAMS)
            val examItems = CampusExamSync.toAgendaItems(PACK_ID, previewExamRecords())
            AgendaRepository().replaceMatching(examItems) { CampusExamSync.owns(it, PACK_ID) }
            val scheduleId = CourseRepository().getCurrentScheduleId()
            CampusUpdateStore.setTargetSchedule(scheduleId)
            CampusUpdateStore.setIntervalHours(24)
            CampusUpdateStore.markUpdated(
                CampusCourseDiff(added = 2, removed = 1, changed = 3, total = 8),
                scheduleId = scheduleId,
                source = CampusPackStore.sourceKey(PACK_ID),
            )
        }
    }

    private fun previewGrades(): List<CampusRecord> = listOf(
        grade("高等数学（上）", "2026-2027 第1学期", "MATH101", "92.5", "4", "3.8", "专业课", "考试", "数学 2601", "张明"),
        grade("大学英语", "2026-2027 第1学期", "ENG101", "78.25", "2", "2.8", "通识必修", "考试", "英语 2602", "李华"),
        grade("数字经济学", "2026-2027 第1学期", "ECON201", "88", "3", "3.5", "专业课", "考试", "经济 2601", "王芳"),
        grade("Python 程序设计", "2026-2027 第1学期", "CS101", "95", "2.5", "4.0", "专业课", "考查", "计算机 2601", "陈晨"),
        grade("体育与健康", "2026-2027 第1学期", "PE101", "83", "1", "3.0", "通识必修", "考查", "体育 2603", "赵强"),
        grade("马克思主义基本原理", "2026-2027 第1学期", "MARX101", "57.5", "3", "0", "通识必修", "考试", "马院 2601", "刘洋", note = "缓考"),
        grade("数据结构", "2025-2026 第2学期", "CS202", "91", "4", "3.7", "专业课", "考试", "计算机 2501", "周宁"),
        grade("概率论与数理统计", "2025-2026 第2学期", "MATH203", "84.5", "3", "3.1", "专业课", "考试", "数学 2502", "孙悦"),
        grade("书法鉴赏", "2025-2026 第2学期", "ART102", "96", "2", "4.0", "通识必修", "考查", "艺术 2501", "何静", category = "任意选修课", note = "公选课"),
        grade("大学生职业规划", "2025-2026 第2学期", "CARE101", "89", "1", "3.4", "通识必修", "考查", "就业 2501", "郑凯"),
    )

    private fun grade(
        name: String,
        term: String,
        code: String,
        score: String,
        credits: String,
        gpa: String,
        type: String,
        nature: String,
        teachingClass: String,
        teacher: String,
        category: String? = null,
        note: String? = null,
    ): CampusRecord = CampusRecord(
        title = name,
        details = buildList {
            addAll(listOf(
                "学期 $term", "课程代码 $code", "成绩 $score", "学分 $credits", "绩点 $gpa",
                "课程类别 $type", "考核性质 $nature", "教学班 $teachingClass", "教师 $teacher",
            ))
            if (note != null) add("备注 $note")
        },
        fields = buildMap {
            put("term", term)
            put("score", score)
            put("credits", credits)
            put("gpa", gpa)
            put("type", type)
            if (category != null) put("category", category)
            if (note != null) put("note", note)
        },
    )

    private fun previewCredits(): List<CampusRecord> = listOf(
        CampusRecord(
            "毕业总学分",
            listOf("要求学分 160", "类别 毕业学分要求", "已修学分 22.5"),
            mapOf("required" to "160", "group" to "毕业学分要求", "done" to "22.5"),
        ),
        CampusRecord(
            "专业课",
            listOf("要求学分 30", "类别 专业课程要求", "匹配维度 type"),
            mapOf("required" to "30", "group" to "专业课程要求", "match" to "type"),
        ),
        CampusRecord(
            "通识必修",
            listOf("要求学分 20", "类别 通识课程要求", "匹配维度 type"),
            mapOf("required" to "20", "group" to "通识课程要求", "match" to "type"),
        ),
        CampusRecord(
            "任意选修课",
            listOf("要求学分 10", "类别 公选课学分要求", "匹配维度 category"),
            mapOf("required" to "10", "group" to "公选课学分要求", "match" to "category"),
        ),
    )

    private fun previewExamRecords(): List<CampusRecord> {
        val now = Clock.System.now().toEpochMilliseconds()
        return listOf(
            exam("高等数学（上）", previewExamRange(now, -30, 90), "第八教学楼 201", "12", "期末考试"),
            exam("线性代数", previewExamRange(now, 59, 120), "第九教学楼 105", "07", "期末考试"),
            exam("大学物理", previewExamRange(now, 24 * 60, 120), "第十教学楼 305", "08", "期末考试"),
            exam("数字经济学", previewExamRange(now, 3 * 24 * 60, 120), "第五教学楼 102", "21", "期末考试"),
            exam("Python 程序设计", previewExamRange(now, -24 * 60, 90), "实验楼 402", "05", "课程考查"),
        )
    }

    private fun exam(title: String, time: String, location: String, seat: String, examName: String): CampusRecord =
        CampusRecord(
            title = title,
            details = emptyList(),
            fields = mapOf(
                "time" to time,
                "location" to location,
                "seat" to seat,
                "examName" to examName,
            ),
        )
}

private class PreviewCampusHttpService : HttpService {
    override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult = respond(url, null)

    override suspend fun post(
        url: String,
        body: String,
        contentType: String,
        headers: Map<String, String>,
    ): HttpResult = respond(url, body)

    override suspend fun request(
        method: String,
        url: String,
        body: String?,
        contentType: String?,
        headers: Map<String, String>,
    ): HttpResult = respond(url, body)

    override suspend fun requestEx(
        method: String,
        url: String,
        body: String?,
        contentType: String?,
        headers: Map<String, String>,
        followRedirects: Boolean,
        maxBytes: Long,
    ): HttpResult = respond(url, body)

    private fun respond(url: String, body: String?): HttpResult {
        val noScheme = url.substringAfter("://", url)
        val path = noScheme.substringAfter('/', "").substringBefore('?')
        val payload = when {
            path.endsWith("new-light-app/basic/academicSemesterList") -> SEMESTER_LIST
            path.endsWith("new-light-app/basic/weekInfo") -> WEEK_INFO
            path.endsWith("new-light-app/basic/periodList") -> PERIOD_LIST
            path.endsWith("new-light-app/schedule/query") -> {
                val week = Regex("""[?&]weekNo=(\d+)""").find(url)?.groupValues?.getOrNull(1) ?: "1"
                schedule(week)
            }
            path.endsWith("new-light-app/stuScore/pageList") -> GRADE_LIST
            path.endsWith("new-light-app/exam/pageList") -> examList()
            path.endsWith("fake/credits") -> CREDIT_LIST
            path.endsWith("fake/utilities") -> UTILITY_LIST
            path.endsWith("new-light-app/room/buildingList") -> buildingList(url)
            path.endsWith("new-light-app/room/floorList") -> floorList(url)
            path.endsWith("new-light-app/room/emptyRoomPageList") -> roomPage(body.orEmpty())
            else -> return HttpResult(404, """{"code":"404","message":"preview route not found: $path"}""".encodeToByteArray(), finalUrl = url)
        }
        return HttpResult(200, payload.encodeToByteArray(), finalUrl = url)
    }

    private fun schedule(week: String): String = """
        {"code":"40001","content":{"weekNo":$week,"academicSemesterCode":"2026-2027_1","list":[
          {"dayOfWeek":1,"courseName":"高等数学（上）","courseSelectCode":"MATH101","teachingClassName":"数学 2601","teacherName":"张明","classroomName":"第八教学楼 201","startPeriod":1,"endPeriod":2},
          {"dayOfWeek":1,"courseName":"大学英语","courseSelectCode":"ENG101","teachingClassName":"英语 2602","teacherName":"李华","classroomName":"第五教学楼 102","startPeriod":3,"endPeriod":4},
          {"dayOfWeek":3,"courseName":"数字经济学","courseSelectCode":"ECON201","teachingClassName":"经济 2601","teacherName":"王芳","classroomName":"第十教学楼 305","startPeriod":7,"endPeriod":8},
          {"dayOfWeek":4,"courseName":"Python 程序设计","courseSelectCode":"CS101","teachingClassName":"计算机 2601","teacherName":"陈晨","classroomName":"实验楼 402","startPeriod":3,"endPeriod":4},
          {"dayOfWeek":5,"courseName":"体育与健康","courseSelectCode":"PE101","teachingClassName":"体育 2603","teacherName":"赵强","classroomName":"体育馆","startPeriod":5,"endPeriod":6}
        ]}}
    """.trimIndent()

    private fun buildingList(url: String): String {
        val campus = Regex("""[?&]campusCode=([^&]+)""").find(url)?.groupValues?.getOrNull(1).orEmpty()
        return if (campus == "3") {
            """{"code":"40001","content":[{"value":"RC00","label":"荣昌第一教学楼"},{"value":"RC01","label":"荣昌第二教学楼"},{"value":"RC02","label":"荣昌实验楼"}]}"""
        } else {
            """{"code":"40001","content":[{"value":"08","label":"第八教学楼"},{"value":"09","label":"第九教学楼"},{"value":"10","label":"第十教学楼"},{"value":"31","label":"第三十一教学楼"}]}"""
        }
    }

    private fun floorList(url: String): String {
        val building = Regex("""[?&]buildingCode=([^&]+)""").find(url)?.groupValues?.getOrNull(1).orEmpty()
        val max = when (building) {
            "08" -> 6
            "RC00" -> 3
            "10" -> 5
            else -> 4
        }
        val items = (1..max).joinToString(",") { """{"value":"$it","label":"${it}楼"}""" }
        return """{"code":"40001","content":[$items]}"""
    }

    private fun roomPage(body: String): String {
        val campus = Regex("\"campusCode\"\\s*:\\s*\"([^\"]*)\"").find(body)?.groupValues?.get(1).orEmpty()
        val floorQuery = Regex("\"floorNo\"\\s*:\\s*\"([^\"]*)\"").find(body)?.groupValues?.get(1).orEmpty()
        val buildingCodes = Regex("\"buildingCodes\"\\s*:\\s*\\[([^\\]]*)\\]").find(body)?.groupValues?.get(1)
            ?.let { block -> Regex("\"([^\"]*)\"").findAll(block).map { it.groupValues[1] }.toSet() }
            .orEmpty()
        val rooms: List<Triple<String, String, String>> = if (campus == "3") {
            listOf(
                Triple("RC00", "1楼", """{"roomCode":"RC00-0101","roomName":"荣昌一教 101","campusCode":"3","campusName":"荣昌校区","buildingCode":"RC00","buildingName":"荣昌第一教学楼","floorNo":"1楼","roomUsage":"多媒体教室","capacity":80}"""),
                Triple("RC00", "2楼", """{"roomCode":"RC00-0202","roomName":"荣昌一教 202","campusCode":"3","campusName":"荣昌校区","buildingCode":"RC00","buildingName":"荣昌第一教学楼","floorNo":"2楼","roomUsage":"普通教室","capacity":60}"""),
                Triple("RC00", "2楼", """{"roomCode":"RC00-0203","roomName":"荣昌一教 203","campusCode":"3","campusName":"荣昌校区","buildingCode":"RC00","buildingName":"荣昌第一教学楼","floorNo":"2楼","roomUsage":"智慧教室","capacity":45}"""),
                Triple("RC01", "3楼", """{"roomCode":"RC01-0301","roomName":"荣昌二教 301","campusCode":"3","campusName":"荣昌校区","buildingCode":"RC01","buildingName":"荣昌第二教学楼","floorNo":"3楼","roomUsage":"智慧教室","capacity":45}"""),
            )
        } else {
            listOf(
                Triple("08", "2楼", """{"roomCode":"08-0201","roomName":"八教 201","campusCode":"1","campusName":"北碚校区","buildingCode":"08","buildingName":"第八教学楼","floorNo":"2楼","roomUsage":"普通教室","capacity":50}"""),
                Triple("08", "3楼", """{"roomCode":"08-0301","roomName":"八教 301","campusCode":"1","campusName":"北碚校区","buildingCode":"08","buildingName":"第八教学楼","floorNo":"3楼","roomUsage":"多媒体教室","capacity":60}"""),
                Triple("08", "3楼", """{"roomCode":"08-0302","roomName":"八教 302","campusCode":"1","campusName":"北碚校区","buildingCode":"08","buildingName":"第八教学楼","floorNo":"3楼","roomUsage":"多媒体教室","capacity":60}"""),
                Triple("08", "3楼", """{"roomCode":"08-0303","roomName":"八教 303","campusCode":"1","campusName":"北碚校区","buildingCode":"08","buildingName":"第八教学楼","floorNo":"3楼","roomUsage":"智慧教室","capacity":40}"""),
                Triple("08", "4楼", """{"roomCode":"08-0402","roomName":"八教 402","campusCode":"1","campusName":"北碚校区","buildingCode":"08","buildingName":"第八教学楼","floorNo":"4楼","roomUsage":"普通教室","capacity":48}"""),
                Triple("08", "4楼", """{"roomCode":"08-0403","roomName":"八教 403","campusCode":"1","campusName":"北碚校区","buildingCode":"08","buildingName":"第八教学楼","floorNo":"4楼","roomUsage":"智慧教室","capacity":40}"""),
                Triple("09", "1楼", """{"roomCode":"09-0105","roomName":"九教 105","campusCode":"1","campusName":"北碚校区","buildingCode":"09","buildingName":"第九教学楼","floorNo":"1楼","roomUsage":"智慧教室","capacity":40}"""),
                Triple("09", "1楼", """{"roomCode":"09-0106","roomName":"九教 106","campusCode":"1","campusName":"北碚校区","buildingCode":"09","buildingName":"第九教学楼","floorNo":"1楼","roomUsage":"多媒体教室","capacity":60}"""),
                Triple("09", "3楼", """{"roomCode":"09-0301","roomName":"九教 301","campusCode":"1","campusName":"北碚校区","buildingCode":"09","buildingName":"第九教学楼","floorNo":"3楼","roomUsage":"普通教室","capacity":55}"""),
                Triple("10", "5楼", """{"roomCode":"10-0501","roomName":"十教 501","campusCode":"1","campusName":"北碚校区","buildingCode":"10","buildingName":"第十教学楼","floorNo":"5楼","roomUsage":"阶梯教室","capacity":120}"""),
                Triple("10", "5楼", """{"roomCode":"10-0502","roomName":"十教 502","campusCode":"1","campusName":"北碚校区","buildingCode":"10","buildingName":"第十教学楼","floorNo":"5楼","roomUsage":"阶梯教室","capacity":120}"""),
                Triple("31", "2楼", """{"roomCode":"31-0203","roomName":"31 教 203","campusCode":"1","campusName":"北碚校区","buildingCode":"31","buildingName":"第三十一教学楼","floorNo":"2楼","roomUsage":"多媒体教室","capacity":72}"""),
                Triple("31", "2楼", """{"roomCode":"31-0204","roomName":"31 教 204","campusCode":"1","campusName":"北碚校区","buildingCode":"31","buildingName":"第三十一教学楼","floorNo":"2楼","roomUsage":"多媒体教室","capacity":72}"""),
            )
        }
        val wantedFloor = floorQuery.removeSuffix("楼")
        val filtered = rooms.filter { (building, floor, _) ->
            (buildingCodes.isEmpty() || building in buildingCodes) &&
                (wantedFloor.isEmpty() || floor.removeSuffix("楼") == wantedFloor)
        }.map { it.third }
        val list = "[${filtered.joinToString(",")}]"
        return """{"code":"40001","content":{"total":${filtered.size},"list":$list}}"""
    }

    companion object {
        private const val SEMESTER_LIST = """{"code":"40001","content":{"list":[{"code":"2026-2027_1","label":"2026-2027 第一学期","isCurrent":"YES"},{"code":"2025-2026_2","label":"2025-2026 第二学期","isCurrent":"NO"}]}}"""
        private const val WEEK_INFO = """{"code":"40001","content":{"totalWeeks":20,"startDate":"2026-08-31","endDate":"2027-01-17","currentWeekNo":17}}"""
        private const val PERIOD_LIST = """{"code":"40001","content":{"list":[
          {"periodNo":1,"startTime":"08:00:00","endTime":"08:45:00"},
          {"periodNo":2,"startTime":"08:55:00","endTime":"09:40:00"},
          {"periodNo":3,"startTime":"10:00:00","endTime":"10:45:00"},
          {"periodNo":4,"startTime":"10:55:00","endTime":"11:40:00"},
          {"periodNo":5,"startTime":"12:00:00","endTime":"12:45:00"},
          {"periodNo":6,"startTime":"12:55:00","endTime":"13:40:00"},
          {"periodNo":7,"startTime":"14:00:00","endTime":"14:45:00"},
          {"periodNo":8,"startTime":"14:55:00","endTime":"15:40:00"},
          {"periodNo":9,"startTime":"16:00:00","endTime":"16:45:00"},
          {"periodNo":10,"startTime":"16:55:00","endTime":"17:40:00"},
          {"periodNo":11,"startTime":"18:30:00","endTime":"19:15:00"},
          {"periodNo":12,"startTime":"19:25:00","endTime":"20:10:00"},
          {"periodNo":13,"startTime":"20:20:00","endTime":"21:05:00"},
          {"periodNo":14,"startTime":"21:10:00","endTime":"21:55:00"}
        ]}}"""
        private const val GRADE_LIST = """{"code":"40001","content":{"list":[
          {"courseName":"高等数学（上）","academicSemesterName":"2026-2027 第1学期","courseCode":"MATH101","scoreDisplay":"92.5","credit":"4","gradePoint":"3.8","courseCategoryName":"专业课","scoreNatureName":"考试","teachingClassName":"数学 2601","teacherName":"张明"},
          {"courseName":"大学英语","academicSemesterName":"2026-2027 第1学期","courseCode":"ENG101","scoreDisplay":"78.25","credit":"2","gradePoint":"2.8","courseCategoryName":"通识必修","scoreNatureName":"考试","teachingClassName":"英语 2602","teacherName":"李华"},
          {"courseName":"数字经济学","academicSemesterName":"2026-2027 第1学期","courseCode":"ECON201","scoreDisplay":"88","credit":"3","gradePoint":"3.5","courseCategoryName":"专业课","scoreNatureName":"考试","teachingClassName":"经济 2601","teacherName":"王芳"},
          {"courseName":"Python 程序设计","academicSemesterName":"2026-2027 第1学期","courseCode":"CS101","scoreDisplay":"95","credit":"2.5","gradePoint":"4.0","courseCategoryName":"专业课","scoreNatureName":"考查","teachingClassName":"计算机 2601","teacherName":"陈晨"},
          {"courseName":"体育与健康","academicSemesterName":"2026-2027 第1学期","courseCode":"PE101","scoreDisplay":"83","credit":"1","gradePoint":"3.0","courseCategoryName":"通识必修","scoreNatureName":"考查","teachingClassName":"体育 2603","teacherName":"赵强"},
          {"courseName":"马克思主义基本原理","academicSemesterName":"2026-2027 第1学期","courseCode":"MARX101","scoreDisplay":"57.5","credit":"3","gradePoint":"0","courseCategoryName":"通识必修","scoreNatureName":"考试","teachingClassName":"马院 2601","teacherName":"刘洋"},
          {"courseName":"数据结构","academicSemesterName":"2025-2026 第2学期","courseCode":"CS202","scoreDisplay":"91","credit":"4","gradePoint":"3.7","courseCategoryName":"专业课","scoreNatureName":"考试","teachingClassName":"计算机 2501","teacherName":"周宁"},
          {"courseName":"概率论与数理统计","academicSemesterName":"2025-2026 第2学期","courseCode":"MATH203","scoreDisplay":"84.5","credit":"3","gradePoint":"3.1","courseCategoryName":"专业课","scoreNatureName":"考试","teachingClassName":"数学 2502","teacherName":"孙悦"},
          {"courseName":"书法鉴赏","academicSemesterName":"2025-2026 第2学期","courseCode":"ART102","scoreDisplay":"96","credit":"2","gradePoint":"4.0","courseCategoryName":"通识必修","scoreNatureName":"考查","teachingClassName":"艺术 2501","teacherName":"何静"},
          {"courseName":"大学生职业规划","academicSemesterName":"2025-2026 第2学期","courseCode":"CARE101","scoreDisplay":"89","credit":"1","gradePoint":"3.4","courseCategoryName":"通识必修","scoreNatureName":"考查","teachingClassName":"就业 2501","teacherName":"郑凯"}
        ]}}"""
        private fun examList(): String {
            val now = Clock.System.now().toEpochMilliseconds()
            return """{"code":"40001","content":[
              {"courseName":"高等数学（上）","academicSemesterName":"2026-2027 第1学期","courseCode":"MATH101","startTime":"${previewExamIso(now, -30)}","endTime":"${previewExamIso(now, 60)}","buildingName":"第八教学楼","roomName":"201","examTypeName":"期末考试","examStatus":"pending"},
              {"courseName":"线性代数","academicSemesterName":"2026-2027 第1学期","courseCode":"MATH102","startTime":"${previewExamIso(now, 59)}","endTime":"${previewExamIso(now, 179)}","buildingName":"第九教学楼","roomName":"105","examTypeName":"期末考试","examStatus":"pending"},
              {"courseName":"大学物理","academicSemesterName":"2026-2027 第1学期","courseCode":"PHYS101","startTime":"${previewExamIso(now, 24 * 60)}","endTime":"${previewExamIso(now, 24 * 60 + 120)}","buildingName":"第十教学楼","roomName":"305","examTypeName":"期末考试","examStatus":"pending"},
              {"courseName":"数字经济学","academicSemesterName":"2026-2027 第1学期","courseCode":"ECON201","startTime":"${previewExamIso(now, 3 * 24 * 60)}","endTime":"${previewExamIso(now, 3 * 24 * 60 + 120)}","buildingName":"第五教学楼","roomName":"102","examTypeName":"期末考试","examStatus":"pending"},
              {"courseName":"Python 程序设计","academicSemesterName":"2026-2027 第1学期","courseCode":"CS101","startTime":"${previewExamIso(now, -24 * 60)}","endTime":"${previewExamIso(now, -24 * 60 + 90)}","buildingName":"实验楼","roomName":"402","examTypeName":"课程考查","examStatus":"done"}
            ]}"""
        }
        private const val CREDIT_LIST = """{"code":"40001","content":{"list":[
          {"title":"毕业总学分","required":"160","group":"毕业学分要求","match":"","done":"22.5"},
          {"title":"专业课","required":"30","group":"专业课程要求","match":"type","done":null},
          {"title":"通识必修","required":"20","group":"通识课程要求","match":"type","done":null},
          {"title":"任意选修课","required":"10","group":"公选课学分要求","match":"category","done":null}
        ]}}"""
        private const val UTILITY_LIST = """{"code":"40001","content":{"list":[
          {"roomName":"竹园 A 栋 302","item":"水费余额","balance":"38.60","usage":"本月 12.4 吨","updatedAt":"2026-12-27 08:30"},
          {"roomName":"竹园 A 栋 302","item":"电费余额","balance":"-12.40","usage":"本月 186.5 度","updatedAt":"2026-12-27 08:30"}
        ]}}"""
    }
}


private fun previewExamClock(dt: LocalDateTime): String =
    dt.hour.toString().padStart(2, '0') + ":" + dt.minute.toString().padStart(2, '0')

private fun previewExamDate(dt: LocalDateTime): String =
    dt.year.toString() + "-" + dt.month.number.toString().padStart(2, '0') + "-" + dt.day.toString().padStart(2, '0')

private fun previewExamRange(nowMillis: Long, offsetMinutes: Int, durationMinutes: Int): String {
    val start = localDateTimeAt(nowMillis + offsetMinutes * 60_000L)
    val end = localDateTimeAt(nowMillis + (offsetMinutes + durationMinutes) * 60_000L)
    return previewExamDate(start) + " " + previewExamClock(start) + "-" + previewExamClock(end)
}

private fun previewExamIso(nowMillis: Long, offsetMinutes: Int): String {
    val dt = localDateTimeAt(nowMillis + offsetMinutes * 60_000L)
    return previewExamDate(dt) + "T" + previewExamClock(dt) + ":00"
}
