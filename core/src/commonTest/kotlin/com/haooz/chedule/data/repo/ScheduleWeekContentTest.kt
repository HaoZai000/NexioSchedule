package com.haooz.chedule.data.repo

import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 「这一周算不算放假」的口径：只看首尾两端的空档。
 *
 * 典型场景：总周数设 21 周，但所有课都只在第 3-18 周上 —— 1、2、19、20、21 周显示放假中；
 * 学期中间偶尔整周没课（比如第 10 周刚好没排课）不算放假，仍显示「第 10 周」。
 */
class ScheduleWeekContentTest {

    /** 周一，第 N 周周一 = start + (N - 1) * 7 天 */
    private val semesterStart = LocalDate(2026, 9, 7)

    @Test
    fun `课只在3到18周时前后都算放假`() {
        val courses = listOf(
            course(startWeek = 3, endWeek = 18),
            course(startWeek = 5, endWeek = 16),
        )

        val weeks = ScheduleWeekContent.weeksWithContent(
            totalWeeks = 21,
            courses = courses,
            agendaItems = emptyList(),
            semesterStartDate = semesterStart,
        )

        assertEquals((3..18).toSet(), weeks)
        assertTrue(ScheduleWeekContent.isHoliday(1, 21, weeks))
        assertTrue(ScheduleWeekContent.isHoliday(2, 21, weeks))
        assertFalse(ScheduleWeekContent.isHoliday(3, 21, weeks))
        assertFalse(ScheduleWeekContent.isHoliday(18, 21, weeks))
        assertTrue(ScheduleWeekContent.isHoliday(19, 21, weeks))
        assertTrue(ScheduleWeekContent.isHoliday(20, 21, weeks))
        assertTrue(ScheduleWeekContent.isHoliday(21, 21, weeks))
    }

    @Test
    fun `中间整周没课不算放假`() {
        val courses = listOf(
            course(startWeek = 3, endWeek = 9),
            course(startWeek = 11, endWeek = 18),
        )

        val weeks = ScheduleWeekContent.weeksWithContent(
            totalWeeks = 21,
            courses = courses,
            agendaItems = emptyList(),
            semesterStartDate = semesterStart,
        )

        assertFalse(ScheduleWeekContent.isHoliday(10, 21, weeks))
        assertTrue(ScheduleWeekContent.isHoliday(2, 21, weeks))
        assertTrue(ScheduleWeekContent.isHoliday(19, 21, weeks))
    }

    @Test
    fun `只有最前最后两段空档算放假`() {
        // 有内容的周：5、6、20；中间 7-19 的空档不算假
        val courses = listOf(
            course(startWeek = 5, endWeek = 6),
            course(startWeek = 20, endWeek = 20),
        )

        val weeks = ScheduleWeekContent.weeksWithContent(
            totalWeeks = 21,
            courses = courses,
            agendaItems = emptyList(),
            semesterStartDate = semesterStart,
        )

        assertEquals(setOf(5, 6, 20), weeks)
        listOf(1, 2, 3, 4).forEach { assertTrue(ScheduleWeekContent.isHoliday(it, 21, weeks)) }
        listOf(7, 10, 15, 19).forEach { assertFalse(ScheduleWeekContent.isHoliday(it, 21, weeks)) }
        assertTrue(ScheduleWeekContent.isHoliday(21, 21, weeks))
    }

    @Test
    fun `超出总周数必定放假`() {
        val weeks = (3..18).toSet()

        assertTrue(ScheduleWeekContent.isHoliday(22, 21, weeks))
        assertTrue(ScheduleWeekContent.isHoliday(30, 21, weeks))
    }

    @Test
    fun `总周数没设置时保持原行为`() {
        assertTrue(ScheduleWeekContent.weeksWithContent(0, emptyList(), emptyList(), semesterStart).isEmpty())
        assertFalse(ScheduleWeekContent.isHoliday(3, 0, emptySet()))
    }

    @Test
    fun `课表完全为空时不把每一周都标成放假`() {
        assertFalse(ScheduleWeekContent.isHoliday(5, 21, emptySet()))
        assertFalse(ScheduleWeekContent.isHoliday(19, 21, emptySet()))
    }

    @Test
    fun `日程落到的周也算有内容`() {
        val week4 = AgendaItem(
            id = "a4",
            title = "交报告",
            date = "2026-09-28",
            startTime = "15:00",
            endTime = "16:00",
        )
        val week20 = AgendaItem(
            id = "a20",
            title = "答辩",
            date = "2027-01-18",
            startTime = "09:00",
            endTime = "10:00",
        )

        val weeks = ScheduleWeekContent.weeksWithContent(
            totalWeeks = 21,
            courses = emptyList(),
            agendaItems = listOf(week4, week20),
            semesterStartDate = semesterStart,
        )

        assertEquals(setOf(4, 20), weeks)
        assertFalse(ScheduleWeekContent.isHoliday(4, 21, weeks))
        assertFalse(ScheduleWeekContent.isHoliday(20, 21, weeks))
        // 5 夹在 4 与 20 之间，属于学期中段的空档，不算放假
        assertFalse(ScheduleWeekContent.isHoliday(5, 21, weeks))
        assertTrue(ScheduleWeekContent.isHoliday(3, 21, weeks))
        assertTrue(ScheduleWeekContent.isHoliday(21, 21, weeks))
    }

    @Test
    fun `单双周只算实际上课的那些周`() {
        val oddOnly = course(startWeek = 3, endWeek = 18, weekType = Course.WEEK_TYPE_ODD)

        val weeks = ScheduleWeekContent.weeksWithContent(
            totalWeeks = 21,
            courses = listOf(oddOnly),
            agendaItems = emptyList(),
            semesterStartDate = semesterStart,
        )

        assertEquals((3..18 step 2).toSet(), weeks)
        assertFalse(ScheduleWeekContent.isHoliday(3, 21, weeks))
        // 单周课：第 4 周没课但夹在中间，照常显示「第 4 周」
        assertFalse(ScheduleWeekContent.isHoliday(4, 21, weeks))
        assertTrue(ScheduleWeekContent.isHoliday(2, 21, weeks))
        assertTrue(ScheduleWeekContent.isHoliday(19, 21, weeks))
    }

    @Test
    fun `第0周和负数周不算放假`() {
        val weeks = (3..18).toSet()

        assertFalse(ScheduleWeekContent.isHoliday(0, 21, weeks))
        assertFalse(ScheduleWeekContent.isHoliday(-1, 21, weeks))
    }

    private fun course(
        startWeek: Int,
        endWeek: Int,
        weekType: Int = Course.WEEK_TYPE_ALL,
    ) = Course(
        id = "c$startWeek-$endWeek-$weekType",
        name = "课程",
        classroom = "",
        teacher = "",
        dayOfWeek = 1,
        startSection = 1,
        endSection = 2,
        startWeek = startWeek,
        endWeek = endWeek,
        weekType = weekType,
        colorRes = 0L,
    )
}
