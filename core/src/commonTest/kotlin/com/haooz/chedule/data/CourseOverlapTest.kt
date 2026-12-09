package com.haooz.chedule.data

import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.CourseTimeResolver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * 「两张卡算不算同一格」的口径。
 *
 * 产品规格：只有起止完全重合（视觉上完全叠住）才合并成一张牌并出数字/圆点；
 * 3-4 节与第 4 节这种部分相交各画各的，不提示。
 */
class CourseOverlapTest {

    private val sectionTimes = Course.defaultSectionTimes

    @Test
    fun `节次课与同起止的自定义时间课是同一格`() {
        // 默认作息第 1-2 节 = 08:00-09:40
        val imported = base(
            id = "imported",
            startSection = 1,
            endSection = 2,
            isCustomTime = true,
            customStart = "08:00",
            customEnd = "09:40",
        )
        val manual = base(id = "manual", startSection = 1, endSection = 2)

        assertTrue(CourseTimeResolver.sameSpan(imported, manual, sectionTimes))
        assertEquals(
            CourseTimeResolver.spanKey(imported, sectionTimes),
            CourseTimeResolver.spanKey(manual, sectionTimes),
        )
    }

    @Test
    fun `起始节次不同但区间相交不算同一格`() {
        val long = base(id = "A", startSection = 3, endSection = 4)
        val single = base(id = "B", startSection = 4, endSection = 4)

        assertTrue(CourseTimeResolver.timeOverlaps(long, single, sectionTimes))
        assertFalse(CourseTimeResolver.sameSpan(long, single, sectionTimes))
        assertNotEquals(
            CourseTimeResolver.spanKey(long, sectionTimes),
            CourseTimeResolver.spanKey(single, sectionTimes),
        )
    }

    @Test
    fun `同一起点但终点不同不算同一格`() {
        val short = base(id = "A", startSection = 8, endSection = 8)
        val long = base(id = "B", startSection = 8, endSection = 9)

        assertFalse(CourseTimeResolver.sameSpan(short, long, sectionTimes))
    }

    @Test
    fun `两条自定义时间部分相交不算同一格`() {
        val a = base(id = "A", isCustomTime = true, customStart = "08:00", customEnd = "09:00")
        val b = base(id = "B", isCustomTime = true, customStart = "08:30", customEnd = "09:30")

        assertTrue(CourseTimeResolver.timeOverlaps(a, b, sectionTimes))
        assertFalse(CourseTimeResolver.sameSpan(a, b, sectionTimes))
    }

    @Test
    fun `首尾相接与不相交都不算同一格`() {
        val first = base(id = "A", startSection = 1, endSection = 2)
        val next = base(id = "B", startSection = 3, endSection = 4)

        assertFalse(CourseTimeResolver.timeOverlaps(first, next, sectionTimes))
        assertFalse(CourseTimeResolver.sameSpan(first, next, sectionTimes))
    }

    @Test
    fun `相同时间不同星期的卡不算同一格`() {
        val monday = base(id = "A", dayOfWeek = 1, startSection = 3, endSection = 4)
        val tuesday = base(id = "B", dayOfWeek = 2, startSection = 3, endSection = 4)

        assertFalse(CourseTimeResolver.sameSpan(monday, tuesday, sectionTimes))
    }

    @Test
    fun `跨午夜的自定义时间按次日收尾后仍可判同一格`() {
        val a = base(id = "A", isCustomTime = true, customStart = "22:00", customEnd = "01:00")
        val b = base(id = "B", isCustomTime = true, customStart = "22:00", customEnd = "01:00")

        assertTrue(CourseTimeResolver.sameSpan(a, b, sectionTimes))
    }

    private fun base(
        id: String,
        dayOfWeek: Int = 1,
        startSection: Int = 1,
        endSection: Int = startSection,
        startWeek: Int = 1,
        endWeek: Int = 16,
        isCustomTime: Boolean = false,
        customStart: String? = null,
        customEnd: String? = null,
    ) = Course(
        id = id,
        name = id,
        classroom = "",
        teacher = "",
        dayOfWeek = dayOfWeek,
        startSection = startSection,
        endSection = endSection,
        startWeek = startWeek,
        endWeek = endWeek,
        weekType = Course.WEEK_TYPE_ALL,
        colorRes = 0L,
        isCustomTime = isCustomTime,
        customStartTime = customStart,
        customEndTime = customEnd,
    )
}
