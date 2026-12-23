package com.haooz.chedule.data.campus

import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.platform.HttpResult
import com.haooz.chedule.data.platform.HttpService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/** 校园导入的课程颜色只按课程名分配：同名的不同教学班/备注必须同色。 */
class CampusCourseColorTest {
    private val packJson = """
        {"protocol_version":2,"id":"col","name":"颜色示例","version":"1.0.0",
         "fields":[{"key":"baseUrl","kind":"url","label":"接口"}],
         "capabilities":[
           {"id":"timetable","kind":"timetable","title":"课表","action":"同步课表",
            "request":{"method":"GET","url":"trim(baseUrl)"},
            "once":true,"probe":false,
            "term":"'2025-1'","maxSections":"12","rows":"body",
            "row":{
              "day":"int(row['day'])","name":"trim(str(row['name']))","code":"str(row['code'])",
              "group":"str(row['group'])","teacher":"str(row['teacher'])","room":"str(row['room'])",
              "sections":"sections(str(row['jcs']), '')","note":"str(row['note'])","weeks":"row['weeks']"}}
         ]}
    """.trimIndent()

    private class FakeHttp(private val body: String) : HttpService {
        override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult =
            HttpResult(200, body.encodeToByteArray())

        override suspend fun post(
            url: String, body: String, contentType: String, headers: Map<String, String>,
        ): HttpResult = HttpResult(200, this.body.encodeToByteArray())

        override suspend fun request(
            method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>,
        ): HttpResult = HttpResult(200, this.body.encodeToByteArray())
    }

    private fun expectedColor(name: String): Long = Course.colorForName(name)

    @Test
    fun sameNameCoursesShareColorRegardlessOfCodeAndNote() = runTest {
        val pack = CampusPackParser.parsePack(packJson)
        val body = """
            [
              {"day":1,"name":"高等数学","code":"A1","group":"","teacher":"张老师","room":"A101","jcs":"1-2","note":"理论","weeks":[1,2]},
              {"day":3,"name":"高等数学","code":"A2","group":"","teacher":"李老师","room":"B202","jcs":"3-4","note":"实验","weeks":[1,2]},
              {"day":2,"name":"线性代数","code":"B1","group":"","teacher":"王老师","room":"C303","jcs":"1-2","note":"","weeks":[1,2]}
            ]
        """.trimIndent()
        val (courses, _) = CampusPackRuntime(FakeHttp(body)).syncTimetable(pack, mapOf("baseUrl" to "https://jw.example"))

        val math = courses.filter { it.name == "高等数学" }
        assertEquals(2, math.size)
        assertEquals(1, math.map { it.colorRes }.distinct().size, "同名课程不应因代码/备注不同分到不同颜色")
        assertEquals(expectedColor("高等数学"), math.first().colorRes)
        assertEquals(expectedColor("线性代数"), courses.single { it.name == "线性代数" }.colorRes)
    }

    @Test
    fun mergeNormalizesLegacyMultiColorsAndKeepsUniformCustomColor() {
        val palette = Course.courseColors
        fun course(
            id: String,
            name: String,
            color: Long,
            day: Int = 1,
            room: String = "A101",
        ) = Course(
            id = id,
            name = name,
            classroom = room,
            teacher = "",
            dayOfWeek = day,
            startSection = 1,
            endSection = 2,
            startWeek = 1,
            endWeek = 16,
            weekType = Course.WEEK_TYPE_ALL,
            colorRes = color,
        )

        // 旧版按课程代码分色：同名两门课颜色不一致，重新同步后应统一成按课名算出的颜色
        val legacyMath1 = course("cp_col_1", "高等数学", palette[7], day = 1)
        val legacyMath2 = course("cp_col_2", "高等数学", palette[2], day = 3, room = "B202")
        // 用户把「线性代数」改成了统一的颜色：同名颜色一致，应视为自定义色保留
        val customColor = 0xFF123456L
        val customLinear1 = course("cp_col_3", "线性代数", customColor, day = 2)
        val customLinear2 = course("cp_col_4", "线性代数", customColor, day = 4, room = "D404")
        val manual = course("manual_1", "体育", palette[0])

        val incoming = listOf(
            course("cp_col_1", "高等数学", expectedColor("高等数学"), day = 1),
            course("cp_col_2", "高等数学", expectedColor("高等数学"), day = 3, room = "B202"),
            course("cp_col_3", "线性代数", expectedColor("线性代数"), day = 2),
            course("cp_col_4", "线性代数", expectedColor("线性代数"), day = 4, room = "D404"),
        )
        val merged = CampusCourseMerger.merge("col", listOf(legacyMath1, legacyMath2, customLinear1, customLinear2, manual), incoming)

        val math = merged.filter { it.name == "高等数学" }
        assertEquals(listOf(expectedColor("高等数学")), math.map { it.colorRes }.distinct())
        val linear = merged.filter { it.name == "线性代数" }
        assertEquals(listOf(customColor), linear.map { it.colorRes }.distinct())
        assertEquals(palette[0], merged.single { it.name == "体育" }.colorRes)
    }
}