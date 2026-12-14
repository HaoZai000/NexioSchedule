package com.haooz.chedule.ui.utils

import com.haooz.chedule.data.model.Course
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 自定义时间课在分享/单课表备份链路上的新规范契约（与 core 备份口径成对）：
 * - 写侧：自定义课不写 startSection/endSection（真实时间在 customStartTime/EndTime）；
 * - 读侧门禁：自定义课缺节次 / 0/0 / 旧真实节次都放行；普通课保持 >=1 硬校验；
 * - 遗留分钟键分支（ICS/旧分享包）不受影响。
 */
class ShareCustomTimeCodecTest {

    private fun customCourse(start: Int = 0, end: Int = 0) = Course(
        id = "custom-1",
        name = "泉北(南)一站式值班",
        classroom = "泉北（南）",
        teacher = "",
        dayOfWeek = 4,
        startSection = start,
        endSection = end,
        startWeek = 1,
        endWeek = 13,
        weekType = Course.WEEK_TYPE_ALL,
        colorRes = 4281019179L,
        isCustomTime = true,
        customStartTime = "14:00",
        customEndTime = "15:30",
    )

    private fun normalCourse(start: Int = 1, end: Int = 2) = Course(
        id = "normal-1",
        name = "高等数学",
        classroom = "A101",
        teacher = "张三",
        dayOfWeek = 1,
        startSection = start,
        endSection = end,
        startWeek = 1,
        endWeek = 16,
        weekType = Course.WEEK_TYPE_ALL,
        colorRes = 4281019179L,
    )

    private fun payload(courses: List<Map<String, Any?>>) = mapOf(
        "schedule_name" to "测试表",
        "courses" to courses,
    )

    @Test
    fun `自定义课写侧不携带节次键，普通课携带`() {
        val custom = courseToShareMap(customCourse(start = 1, end = 2))
        assertFalse(custom.containsKey("startSection"), "自定义课不应写 startSection：$custom")
        assertFalse(custom.containsKey("endSection"), "自定义课不应写 endSection")
        assertEquals(true, custom["isCustomTime"])
        assertEquals("14:00", custom["customStartTime"])

        val normal = courseToShareMap(normalCourse())
        assertEquals(1, normal["startSection"])
        assertEquals(2, normal["endSection"])
    }

    @Test
    fun `新规范自定义课（无节次键）过分享门禁`() {
        val parsed = parseShareCourses(payload(listOf(courseToShareMap(customCourse()))))
        assertEquals(1, parsed.size)
        assertEquals("泉北(南)一站式值班", parsed[0]["name"])
    }

    @Test
    fun `旧格式自定义课 0-0 与真实节次都过门禁`() {
        val zero = mapOf<String, Any?>(
            "name" to "值班", "dayOfWeek" to 4,
            "startSection" to 0, "endSection" to 0,
            "isCustomTime" to true, "customStartTime" to "14:00", "customEndTime" to "15:30",
        )
        val real = mapOf<String, Any?>(
            "name" to "值班", "dayOfWeek" to 2,
            "startSection" to 1, "endSection" to 2,
            "isCustomTime" to true, "customStartTime" to "08:00", "customEndTime" to "11:30",
        )
        assertEquals(2, parseShareCourses(payload(listOf(zero, real))).size)
    }

    @Test
    fun `普通课 0 节次或缺节次仍被拒`() {
        val zero = mapOf<String, Any?>(
            "name" to "坏课", "dayOfWeek" to 1, "startSection" to 0, "endSection" to 0,
        )
        assertFailsWith<IllegalArgumentException> { parseShareCourses(payload(listOf(zero))) }

        val missing = mapOf<String, Any?>("name" to "坏课", "dayOfWeek" to 1)
        assertFailsWith<IllegalArgumentException> { parseShareCourses(payload(listOf(missing))) }
    }

    @Test
    fun `遗留分钟键分支（ICS 旧包）不受影响`() {
        val legacyMinutes = mapOf<String, Any?>(
            "name" to "旧 ICS 课", "dayOfWeek" to 3,
            "startTotalMinutes" to 480, "endTotalMinutes" to 570,
        )
        assertEquals(1, parseShareCourses(payload(listOf(legacyMinutes))).size)

        val badMinutes = mapOf<String, Any?>(
            "name" to "坏 ICS 课", "dayOfWeek" to 3,
            "startTotalMinutes" to 570, "endTotalMinutes" to 480,
        )
        assertFailsWith<IllegalArgumentException> { parseShareCourses(payload(listOf(badMinutes))) }
    }

    @Test
    fun `分享写读往返：自定义课与普通课混合`() {
        val courses = listOf(customCourse(), normalCourse())
        val shared = payload(courses.map(::courseToShareMap))
        val parsed = parseShareCourses(shared)
        assertEquals(2, parsed.size)
        assertTrue(parsed[0]["isCustomTime"] == true)
        assertFalse(parsed[0].containsKey("startSection"))
        assertEquals(1, parsed[1]["startSection"])
    }
}