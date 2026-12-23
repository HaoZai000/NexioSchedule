package com.haooz.chedule.data

import com.haooz.chedule.data.caldav.parseIcsFile
import com.haooz.chedule.data.caldav.buildIcsImportPlan
import com.haooz.chedule.data.caldav.formatIcsLocation
import com.haooz.chedule.data.caldav.parseIcsLocation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/**
 * ICS 文件导入回归：已统一走 CalDAV 同一套核心逻辑
 * （IcsParser → expandIcsEvents → mapOccurrencesToCourses 零容差节次匹配/自定义时间 → 跨周合并）。
 * 覆盖：精确节次 vs 差一分钟自定义时间、跨午夜、LOCATION 约定、时区、重复规则、
 * 独立 UID 的每周次事件合并、沿用已有学期口径、无事件失败路径。
 */
class IcsCodecRoundTripTest {

    private val sectionTimes = mapOf(
        1 to "08:00-09:45",
        2 to "10:00-11:45",
        3 to "14:00-15:45",
    )

    private fun ics(vararg events: List<String>): String {
        val lines = mutableListOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//test//test//CN")
        events.forEach { lines += it }
        lines += "END:VCALENDAR"
        return lines.joinToString("\r\n")
    }

    private fun event(vararg lines: String): List<String> =
        listOf("BEGIN:VEVENT") + lines.toList() + listOf("END:VEVENT")

    private fun planOf(
        text: String,
        times: Map<Int, String> = sectionTimes,
        semesterMonday: LocalDate? = null,
        totalWeeks: Int? = null,
    ) = buildIcsImportPlan(text, times, semesterMonday, totalWeeks)

    // ── 零容差节次匹配 ─────────────────────────────────────────

    @Test
    fun `起止时间与节次完全相同映射为节次课`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "UID:e1",
                        "SUMMARY:高等数学",
                        "DTSTART:20260902T080000",
                        "DTEND:20260902T094500",
                    )
                )
            )
        )
        val course = plan.courses.single()
        assertEquals("高等数学", course.name)
        assertEquals(1, course.startSection)
        assertEquals(1, course.endSection)
        assertFalse(course.isCustomTime)
        assertNull(course.customStartTime)
        assertNull(course.customEndTime)
        assertEquals(3, course.dayOfWeek) // 2026-09-02 周三
        assertEquals(listOf(1), course.selectedWeeks)
        assertEquals(LocalDate(2026, 8, 31), plan.semesterMonday)
        assertEquals(1, plan.totalWeeks)
        assertEquals(1, plan.occurrenceCount)
    }

    @Test
    fun `结束时间差一分钟不做模糊匹配而是自定义时间课`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "SUMMARY:差一分钟",
                        "DTSTART:20260902T080000",
                        "DTEND:20260902T094400",
                    )
                )
            )
        )
        val course = plan.courses.single()
        assertTrue(course.isCustomTime)
        assertEquals(0, course.startSection)
        assertEquals(0, course.endSection)
        assertEquals("08:00", course.customStartTime)
        assertEquals("09:44", course.customEndTime)
    }

    @Test
    fun `落在节次中间的时间也走自定义时间课`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "SUMMARY:半点开始",
                        "DTSTART:20260902T083000",
                        "DTEND:20260902T094500",
                    )
                )
            )
        )
        val course = plan.courses.single()
        assertTrue(course.isCustomTime)
        assertEquals("08:30", course.customStartTime)
        assertEquals("09:45", course.customEndTime)
    }

    // ── 备注 ──────────────────────────────────────────────────

    @Test
    fun `DESCRIPTION 原样填入课程备注且不从 DESCRIPTION 提取教师`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "UID:note-1",
                        "SUMMARY:高数",
                        "DESCRIPTION:教师：张老师\\n带教材和计算器",
                        "DTSTART:20260902T080000",
                        "DTEND:20260902T094500",
                    )
                )
            )
        )
        val course = plan.courses.single()
        assertEquals("", course.teacher, "教师只认 LOCATION 的 地点｜教师，不从 DESCRIPTION 兜底")
        assertEquals("教师：张老师\n带教材和计算器", course.note)
    }

    @Test
    fun `没有 DESCRIPTION 时备注为空`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "UID:note-2",
                        "SUMMARY:无备注",
                        "DTSTART:20260902T080000",
                        "DTEND:20260902T094500",
                    )
                )
            )
        )
        assertEquals("", plan.courses.single().note)
    }

    @Test
    fun `多周重复事件的 DESCRIPTION 合并后只取首条备注并截断超长内容`() {
        val longNote = "备".repeat(80)
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "UID:note-3",
                        "SUMMARY:每周课",
                        "DESCRIPTION:$longNote",
                        "DTSTART:20260902T080000",
                        "DTEND:20260902T094500",
                        "RRULE:FREQ=WEEKLY;COUNT=3",
                    )
                )
            )
        )
        val course = plan.courses.single()
        assertEquals(listOf(1, 2, 3), course.selectedWeeks)
        assertEquals(50, course.note.length)
        assertEquals(longNote.take(50), course.note)
    }

    // ── 跨午夜 ────────────────────────────────────────────────

    @Test
    fun `跨午夜课导入为自定义时间课并保留结束钟点`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "SUMMARY:夜间实验",
                        "DTSTART:20260902T230000",
                        "DTEND:20260903T003000",
                    )
                )
            )
        )
        val course = plan.courses.single()
        assertTrue(course.isCustomTime)
        assertEquals("23:00", course.customStartTime)
        assertEquals("00:30", course.customEndTime)
        assertEquals(3, course.dayOfWeek, "跨午夜仍归开始日所在星期")
    }

    // ── 自定义时间扩展属性 ─────────────────────────────────────

    @Test
    fun `X-NEXIO 扩展字段被彻底忽略不再参与解析`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "SUMMARY:忽略扩展",
                        "DTSTART:20260902T080000",
                        "DTEND:20260902T094500",
                        "LOCATION:真实场地｜真老师",
                        "X-NEXIO-CLASSROOM:旧教室",
                        "X-NEXIO-TEACHER:旧老师",
                        "X-NEXIO-CUSTOM-START:08:05",
                        "X-NEXIO-CUSTOM-END:09:35",
                    )
                )
            )
        )
        val course = plan.courses.single()
        assertEquals("真实场地", course.classroom, "不得读取 X-NEXIO-CLASSROOM")
        assertEquals("真老师", course.teacher, "不得读取 X-NEXIO-TEACHER")
        assertFalse(course.isCustomTime, "不得读取 X-NEXIO-CUSTOM-*")
        assertEquals(1, course.startSection)
        assertNull(course.customStartTime)
        assertNull(course.customEndTime)
    }

    // ── LOCATION 约定 ─────────────────────────────────────────

    @Test
    fun `只有教师时用竖线前缀表达而非前导空格`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "SUMMARY:形势与政策",
                        "DTSTART:20260902T080000",
                        "DTEND:20260902T094500",
                        "LOCATION:｜张老师",
                    )
                )
            )
        )
        val course = plan.courses.single()
        assertEquals("", course.classroom, "不该把教师名塞进教室")
        assertEquals("张老师", course.teacher)
    }

    @Test
    fun `全角竖线分隔的地点与教师`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "SUMMARY:高数",
                        "DTSTART:20260902T080000",
                        "DTEND:20260902T094500",
                        "LOCATION:教三201｜张老师",
                    )
                )
            )
        )
        val course = plan.courses.single()
        assertEquals("教三201", course.classroom)
        assertEquals("张老师", course.teacher)
    }

    @Test
    fun `半角竖线带空格分隔且地点本身含空格时不误拆`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "SUMMARY:实验",
                        "DTSTART:20260902T080000",
                        "DTEND:20260902T094500",
                        "LOCATION:A 101 | 张老师",
                    )
                )
            )
        )
        val course = plan.courses.single()
        assertEquals("A 101", course.classroom)
        assertEquals("张老师", course.teacher)
    }

    @Test
    fun `标准化 LOCATION 格式化不加多余空白与额外值且可往返`() {
        val cases = listOf(
            Triple("教三201", "张老师", "教三201｜张老师"),
            Triple("A 101", "张老师", "A 101｜张老师"),
            Triple("教三201", "", "教三201｜"),
            Triple("", "张老师", "｜张老师"),
            Triple("", "", ""),
        )
        for ((classroom, teacher, expected) in cases) {
            val formatted = formatIcsLocation(classroom, teacher)
            assertEquals(expected, formatted)
            val parsed = parseIcsLocation(formatted)
            assertEquals(classroom, parsed.classroom, "parse($formatted)")
            assertEquals(teacher, parsed.teacher, "parse($formatted)")
        }
        // 两种竖线（全角/半角，含可选空格）解析为同一结果
        listOf("教三201｜张老师", "教三201|张老师", "教三201 | 张老师").forEach { raw ->
            val parsed = parseIcsLocation(raw)
            assertEquals("教三201", parsed.classroom, raw)
            assertEquals("张老师", parsed.teacher, raw)
        }
        // 缺少分隔符不按空格猜测，两侧都视为未填写
        parseIcsLocation("教三201 张老师").let {
            assertEquals("", it.classroom)
            assertEquals("", it.teacher)
        }
        parseIcsLocation("教三201").let {
            assertEquals("", it.classroom)
            assertEquals("", it.teacher)
        }
    }

    @Test
    fun `缺少分隔符的 LOCATION 不导入教室教师`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "SUMMARY:老数据",
                        "DTSTART:20260902T080000",
                        "DTEND:20260902T094500",
                        "LOCATION:教三201 张老师",
                    )
                )
            )
        )
        val course = plan.courses.single()
        assertEquals("", course.classroom)
        assertEquals("", course.teacher)
    }

    @Test
    fun `没有任何 LOCATION 时两个字段都为空`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "SUMMARY:无地点",
                        "DTSTART:20260902T080000",
                        "DTEND:20260902T094500",
                    )
                )
            )
        )
        val course = plan.courses.single()
        assertEquals("", course.classroom)
        assertEquals("", course.teacher)
    }

    // ── 重复规则与跨周合并 ─────────────────────────────────────

    @Test
    fun `每周重复规则展开后合并成一门课并汇总周次`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "UID:weekly-1",
                        "SUMMARY:线性代数",
                        "DTSTART:20260902T080000",
                        "DTEND:20260902T094500",
                        "RRULE:FREQ=WEEKLY;COUNT=3",
                    )
                )
            )
        )
        val course = plan.courses.single()
        assertEquals(listOf(1, 2, 3), course.selectedWeeks)
        assertEquals(1, course.startWeek)
        assertEquals(3, course.endWeek)
        assertEquals(3, plan.occurrenceCount)
        assertEquals(3, plan.totalWeeks)
        assertEquals(1, course.startSection)
    }

    @Test
    fun `导出产生的独立 UID 每周次事件合并成一门课`() {
        // 导出侧每节课每个周次单独一个 VEVENT（UID 不同），导入必须按课程属性合并周次
        val plan = assertNotNull(
            planOf(
                ics(
                    event("UID:ics_a_w1", "SUMMARY:概率论", "DTSTART:20260902T080000", "DTEND:20260902T094500", "LOCATION:教1-202｜李老师"),
                    event("UID:ics_a_w2", "SUMMARY:概率论", "DTSTART:20260909T080000", "DTEND:20260909T094500", "LOCATION:教1-202｜李老师"),
                    event("UID:ics_a_w3", "SUMMARY:概率论", "DTSTART:20260916T080000", "DTEND:20260916T094500", "LOCATION:教1-202｜李老师"),
                )
            )
        )
        val course = plan.courses.single()
        assertEquals(listOf(1, 2, 3), course.selectedWeeks)
        assertEquals("教1-202", course.classroom)
        assertEquals("李老师", course.teacher)
        assertEquals(1, course.startSection)
        assertEquals(3, plan.occurrenceCount)
    }

    @Test
    fun `不同教室的同名同时段事件不合并`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event("UID:x1", "SUMMARY:实验", "DTSTART:20260902T140000", "DTEND:20260902T154500", "LOCATION:实验室A｜"),
                    event("UID:x2", "SUMMARY:实验", "DTSTART:20260909T140000", "DTEND:20260909T154500", "LOCATION:实验室B｜"),
                )
            )
        )
        assertEquals(2, plan.courses.size)
        assertEquals(setOf("实验室A", "实验室B"), plan.courses.map { it.classroom }.toSet())
        assertTrue(plan.courses.all { it.startSection == 3 && !it.isCustomTime })
    }

    @Test
    fun `沿用目标课表已有开学日与总周数`() {
        val existingMonday = LocalDate(2026, 8, 24)
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "SUMMARY:大学物理",
                        "DTSTART:20260902T100000",
                        "DTEND:20260902T114500",
                    )
                ),
                semesterMonday = existingMonday,
                totalWeeks = 16,
            )
        )
        val course = plan.courses.single()
        assertEquals(existingMonday, plan.semesterMonday)
        assertEquals(16, plan.totalWeeks)
        assertEquals(listOf(2), course.selectedWeeks, "9/2 所在周相对 8/24 开学为第 2 周")
        assertEquals(2, course.startSection)
        assertFalse(course.isCustomTime)
    }

    // ── 时区 ──────────────────────────────────────────────────

    @Test
    fun `处理时区前缀时按该时区换算到本地时间`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event(
                        "SUMMARY:带 TZID 的事件",
                        "DTSTART;TZID=Asia/Shanghai:20260902T080000",
                        "DTEND;TZID=Asia/Shanghai:20260902T094500",
                    )
                ),
                times = emptyMap(),
            )
        )
        val course = plan.courses.single()
        val expectedStart = LocalDateTime(2026, 9, 2, 8, 0)
            .toInstant(TimeZone.of("Asia/Shanghai"))
            .toLocalDateTime(TimeZone.currentSystemDefault())
        val expectedHm = "${expectedStart.hour.toString().padStart(2, '0')}:" +
            expectedStart.minute.toString().padStart(2, '0')
        assertTrue(course.isCustomTime, "节次表为空 → 建自定义时间课")
        assertEquals(expectedHm, course.customStartTime)
        assertEquals(expectedStart.date.dayOfWeek.isoDayNumber, course.dayOfWeek)
    }

    // ── 失败路径 ──────────────────────────────────────────────

    @Test
    fun `没有 VEVENT 时返回失败而不是空课表`() {
        val (ok, _, data) = parseIcsFile(ics())
        assertFalse(ok, "空日历应报「未找到课程事件」而不是成功返回空列表")
        assertNull(data)
    }

    @Test
    fun `只有全天事件时与 CalDAV 一样跳过并判为无可导入日程`() {
        val text = ics(
            event(
                "SUMMARY:校运会",
                "DTSTART;VALUE=DATE:20260902",
                "DTEND;VALUE=DATE:20260903",
            )
        )
        assertNull(planOf(text))
        val (ok, message, data) = parseIcsFile(text)
        assertFalse(ok)
        assertEquals("未找到课程事件", message)
        assertNull(data)
    }

    @Test
    fun `全天事件与定时事件混合时只导入定时事件`() {
        val plan = assertNotNull(
            planOf(
                ics(
                    event("SUMMARY:全天活动", "DTSTART;VALUE=DATE:20260902"),
                    event("UID:timed", "SUMMARY:正常课", "DTSTART:20260902T080000", "DTEND:20260902T094500"),
                )
            )
        )
        assertEquals(listOf("正常课"), plan.courses.map { it.name })
        assertEquals(1, plan.skippedAllDay)
    }

    @Test
    fun `parseIcsFile 校验通过后携带原始 ICS 文本`() {
        val text = ics(
            event("SUMMARY:高数", "DTSTART:20260902T080000", "DTEND:20260902T094500"),
        )
        val (ok, message, data) = parseIcsFile(text)
        assertTrue(ok, "校验应通过，实际：$message")
        assertEquals(text, data?.get("ics_text"))
    }
}