package com.haooz.chedule.data.calendar

import com.haooz.chedule.data.holiday.HolidayEntries
import com.haooz.chedule.data.holiday.HolidayEntry
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.ExamInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

class BriefingSituationTest {

    private val defaultSectionTimes = Course.defaultSectionTimes

    private fun course(
        id: String,
        startSection: Int,
        endSection: Int,
        customStart: String? = null,
        customEnd: String? = null,
    ) = Course(
        id = id,
        name = "课程$id",
        classroom = "",
        teacher = "",
        dayOfWeek = 2,
        startSection = startSection,
        endSection = endSection,
        startWeek = 1,
        endWeek = 16,
        weekType = 0,
        colorRes = 0,
        isCustomTime = customStart != null && customEnd != null,
        customStartTime = customStart,
        customEndTime = customEnd,
    )

    private fun exam(id: String, date: LocalDate, start: String, end: String, title: String = "高数") =
        AgendaItem(
            id = id,
            title = title,
            date = date.toString(),
            startTime = start,
            endTime = end,
            exam = ExamInfo(),
        )

    private fun situation(
        date: LocalDate,
        now: LocalDateTime,
        holidays: List<HolidayEntry> = emptyList(),
        exams: List<AgendaItem> = emptyList(),
        courses: List<Course> = emptyList(),
        sectionTimes: Map<Int, String> = defaultSectionTimes,
    ): BriefingSituation {
        val briefing = DailyBriefingResolver.resolve(date, holidays)
        return BriefingSituationResolver.resolve(
            date = date,
            now = now,
            briefing = briefing,
            exams = exams,
            courses = courses,
            sectionTimes = sectionTimes,
            morningSections = 6,
            afternoonSections = 6,
        )
    }

    @Test
    fun dateIdentityPriorityMatchesRealCollisions() {
        // 2026-12-22 冬至（周二）→ 节气
        val solstice = situation(LocalDate(2026, 12, 22), LocalDateTime(2026, 12, 22, 10, 0))
        assertEquals(BriefingDateIdentity.SolarTerm(SolarTerm.DONGZHI), solstice.identity)
        assertEquals(BriefingDayPart.MORNING, solstice.dayPart)

        // 2026-11-22 小雪恰逢周日 → 节气压过周末
        val termOnSunday = situation(LocalDate(2026, 11, 22), LocalDateTime(2026, 11, 22, 9, 0))
        assertEquals(BriefingDateIdentity.SolarTerm(SolarTerm.XIAOXUE), termOnSunday.identity)

        // 2027-02-06 春节（周六）且在春节假期内 → 农历节日最高
        val springFestival = situation(
            LocalDate(2027, 2, 6),
            LocalDateTime(2027, 2, 6, 9, 0),
            holidays = listOf(HolidayEntry("2027-02-05", "2027-02-13", "春节", HolidayEntry.TYPE_HOLIDAY)),
        )
        assertEquals(
            BriefingDateIdentity.LunarFestival(BriefingLunarFestival.SPRING_FESTIVAL),
            springFestival.identity,
        )

        // 2026-10-10 周六但是调休上课日 → 调休压过周末
        val workswap = situation(
            LocalDate(2026, 10, 10),
            LocalDateTime(2026, 10, 10, 9, 0),
            holidays = listOf(HolidayEntry("2026-10-10", name = "补班", type = HolidayEntry.TYPE_WORKSWAP)),
        )
        assertEquals(BriefingDateIdentity.Workswap, workswap.identity)
        assertEquals(LocalDate(2026, 10, 10).toEpochDays(), workswap.variantSeed)

        // 元旦 / 跨年夜
        assertEquals(
            BriefingDateIdentity.NewYear,
            situation(LocalDate(2027, 1, 1), LocalDateTime(2027, 1, 1, 8, 0)).identity,
        )
        assertEquals(
            BriefingDateIdentity.NewYearEve,
            situation(LocalDate(2026, 12, 31), LocalDateTime(2026, 12, 31, 20, 0)).identity,
        )
    }

    @Test
    fun prioritizedTodayEntriesPickCustomHoliday() {
        val imported = HolidayEntry("2026-11-06", name = "校庆日", type = HolidayEntry.TYPE_HOLIDAY)
        val custom = HolidayEntry("2026-11-06", name = "我自己的假期", type = HolidayEntry.TYPE_HOLIDAY, custom = true)
        val byYear = mapOf(2026 to listOf(imported, custom))
        val todayEntries = HolidayEntries.entriesForDate(byYear, LocalDate(2026, 11, 6))
        val briefing = DailyBriefingResolver.resolve(LocalDate(2026, 11, 6), listOf(imported, custom), todayEntries)
        assertEquals("我自己的假期", briefing.holidayToday?.name)
    }

    @Test
    fun examStatesFollowClockBoundaries() {
        val today = LocalDate(2026, 12, 22)
        val exams = listOf(exam("e1", today, "09:00", "11:00"))

        // 距开考 40 分钟：今天还有考试，但还不紧迫
        val later = situation(today, LocalDateTime(2026, 12, 22, 8, 20), exams = exams)
        assertIs<BriefingExamState.LaterToday>(later.examState)

        // 距开考正好 30 分钟 → 马上要考试
        val imminent = situation(today, LocalDateTime(2026, 12, 22, 8, 30), exams = exams)
        assertEquals("09:00", assertIs<BriefingExamState.Imminent>(imminent.examState).exam.startTimeText)

        // 距开考 31 分钟 → 仍是 LaterToday
        assertIs<BriefingExamState.LaterToday>(
            situation(today, LocalDateTime(2026, 12, 22, 8, 29), exams = exams).examState,
        )

        // 开考瞬间（开始含）→ 进行中
        assertIs<BriefingExamState.Ongoing>(
            situation(today, LocalDateTime(2026, 12, 22, 9, 0), exams = exams).examState,
        )
        // 结束瞬间（结束不含）→ 已结束
        val finished = situation(today, LocalDateTime(2026, 12, 22, 11, 0), exams = exams)
        assertEquals(1, assertIs<BriefingExamState.FinishedToday>(finished.examState).totalCount)
    }

    @Test
    fun multipleExamsHandleRemainingAndOverlap() {
        val today = LocalDate(2026, 12, 22)
        val exams = listOf(
            exam("e1", today, "09:00", "11:00", "高数"),
            exam("e2", today, "12:00", "14:00", "英语"),
        )
        val later = situation(today, LocalDateTime(2026, 12, 22, 8, 0), exams = exams)
        val laterState = assertIs<BriefingExamState.LaterToday>(later.examState)
        assertEquals(2, laterState.remainingCount)
        assertEquals("高数", laterState.nextExam.title)

        // 第一场考试进行中、第二场尚未开始：取进行中的那场
        val ongoing = situation(today, LocalDateTime(2026, 12, 22, 10, 0), exams = exams)
        assertEquals("高数", assertIs<BriefingExamState.Ongoing>(ongoing.examState).exam.title)

        // 两场并行时取最早结束的
        val overlapping = listOf(
            exam("a", today, "09:00", "11:30", "物理"),
            exam("b", today, "09:30", "10:40", "化学"),
        )
        val overlapState = situation(today, LocalDateTime(2026, 12, 22, 10, 0), exams = overlapping)
        assertEquals("化学", assertIs<BriefingExamState.Ongoing>(overlapState.examState).exam.title)
    }

    @Test
    fun upcomingExamOnlyWithinSevenDaysAndOnlyWhenTodayHasNone() {
        val today = LocalDate(2026, 12, 22)
        val future3 = listOf(exam("e1", LocalDate(2026, 12, 25), "09:00", "11:00", "线代"))
        val upcoming = situation(today, LocalDateTime(2026, 12, 22, 10, 0), exams = future3)
        assertEquals(BriefingUpcomingExam("线代", 3), upcoming.upcomingExam)

        val tomorrow = situation(
            today,
            LocalDateTime(2026, 12, 22, 23, 30),
            exams = listOf(exam("e1", LocalDate(2026, 12, 23), "09:00", "11:00", "线代")),
        )
        assertEquals(BriefingUpcomingExam("线代", 1), tomorrow.upcomingExam)
        assertEquals(BriefingDayPart.NIGHT, tomorrow.dayPart)

        // 第 8 天不预告
        val tooFar = situation(
            today,
            LocalDateTime(2026, 12, 22, 10, 0),
            exams = listOf(exam("e1", LocalDate(2026, 12, 30), "09:00", "11:00", "线代")),
        )
        assertNull(tooFar.upcomingExam)

        // 今天已有考试时不再预告后面的
        val todayAndFuture = situation(
            today,
            LocalDateTime(2026, 12, 22, 7, 0),
            exams = listOf(
                exam("e0", today, "14:00", "16:00", "高数"),
                exam("e1", LocalDate(2026, 12, 25), "09:00", "11:00", "线代"),
            ),
        )
        assertNull(todayAndFuture.upcomingExam)
    }

    @Test
    fun courseRhythmFollowsSectionTimes() {
        val today = LocalDate(2026, 12, 22)
        val courses = listOf(
            course("1", 1, 2),   // 08:00–09:40
            course("2", 3, 4),   // 10:00–11:40
        )

        // 07:00 第一节课前
        val before = situation(today, LocalDateTime(2026, 12, 22, 7, 0), courses = courses)
        val beforePlan = before.coursePlan!!
        assertEquals(BriefingCourseRhythm.BEFORE_FIRST, beforePlan.rhythm)
        assertEquals(2, beforePlan.totalCount)
        assertEquals(Course.PERIOD_MORNING, beforePlan.period)
        assertTrue(beforePlan.hasMorning)
        assertFalse(beforePlan.hasEvening)

        // 08:30 第一节课进行中
        val inClass = situation(today, LocalDateTime(2026, 12, 22, 8, 30), courses = courses).coursePlan!!
        assertEquals(BriefingCourseRhythm.IN_CLASS, inClass.rhythm)
        assertEquals(Course.PERIOD_MORNING, inClass.period)

        // 09:50 课间
        val between = situation(today, LocalDateTime(2026, 12, 22, 9, 50), courses = courses).coursePlan!!
        assertEquals(BriefingCourseRhythm.BETWEEN, between.rhythm)
        assertEquals(Course.PERIOD_MORNING, between.period)

        // 12:00 全部上完
        val after = situation(today, LocalDateTime(2026, 12, 22, 12, 0), courses = courses).coursePlan!!
        assertEquals(BriefingCourseRhythm.AFTER_LAST, after.rhythm)
        assertNull(after.period)

        // 没课
        val none = situation(today, LocalDateTime(2026, 12, 22, 12, 0)).coursePlan!!
        assertEquals(BriefingCourseRhythm.NO_COURSES, none.rhythm)
        assertEquals(0, none.totalCount)
    }

    @Test
    fun untimedAndMidnightCrossingCoursesAreConservative() {
        val today = LocalDate(2026, 12, 22)
        // 第 5 节默认没有时间 → 不能判断进行中/上完
        val untimed = listOf(course("1", 5, 5))
        val unknown = situation(today, LocalDateTime(2026, 12, 22, 10, 0), courses = untimed).coursePlan!!
        assertEquals(BriefingCourseRhythm.UNKNOWN, unknown.rhythm)
        assertEquals(1, unknown.totalCount)

        // 跨午夜课 23:00–00:30：次日 00:10 在今天的列表里不能算「正在上昨晚那节」
        val midnight = listOf(course("1", 1, 1, customStart = "23:00", customEnd = "00:30"))
        val afterMidnight = situation(
            today,
            LocalDateTime(2026, 12, 22, 0, 10),
            courses = midnight,
        ).coursePlan!!
        assertEquals(BriefingCourseRhythm.BEFORE_FIRST, afterMidnight.rhythm)
        assertEquals(Course.PERIOD_EVENING, afterMidnight.period)

        // 当天 23:30 则确实进行中
        val lateNight = situation(
            today,
            LocalDateTime(2026, 12, 22, 23, 30),
            courses = midnight,
        ).coursePlan!!
        assertEquals(BriefingCourseRhythm.IN_CLASS, lateNight.rhythm)
    }

    @Test
    fun nonTodayPageDisablesClockDrivenStates() {
        val pageDate = LocalDate(2026, 12, 25)
        val now = LocalDateTime(2026, 12, 22, 10, 0)
        val s = situation(
            pageDate,
            now,
            exams = listOf(
                exam("e1", pageDate, "09:00", "11:00"),
                exam("e2", pageDate, "14:00", "16:00"),
            ),
            courses = listOf(course("1", 1, 2)),
        )
        assertFalse(s.isToday)
        assertNull(s.dayPart)
        assertNull(s.coursePlan)
        assertNull(s.upcomingExam)
        assertTrue(s.examState is BriefingExamState.None)
        assertEquals(2, s.pageExamCount)
        // 2026-12-25 周五普通工作日
        assertEquals(BriefingDateIdentity.Generic, s.identity)
        assertEquals(pageDate.toEpochDays(), s.variantSeed)
    }

    @Test
    fun variantSeedIsStableAndAdjacentDatesRotate() {
        val date = LocalDate(2026, 12, 22)
        val morning = situation(date, LocalDateTime(2026, 12, 22, 10, 0))
        val afternoon = situation(date, LocalDateTime(2026, 12, 22, 15, 0))
        // 变体种子只看页面日期：同一天不同时刻/反复重组都是同一个种子
        assertEquals(date.toEpochDays(), morning.variantSeed)
        assertEquals(morning.variantSeed, afternoon.variantSeed)

        // 同一日期 + 同一类别稳定；相邻日期在常见变体数下轮换到不同序号
        val seed = date.toEpochDays()
        for (count in 2..8) {
            val a = BriefingVariation.index(seed, salt = 7, count = count)
            val again = BriefingVariation.index(seed, salt = 7, count = count)
            val nextDay = BriefingVariation.index(seed + 1, salt = 7, count = count)
            assertTrue(a in 0 until count)
            assertEquals(a, again)
            assertNotEquals(a, nextDay)
        }
        // 不同类别彼此错开
        assertNotEquals(
            BriefingVariation.index(seed, salt = 20, count = 5),
            BriefingVariation.index(seed, salt = 3, count = 5),
        )
        assertEquals(0, BriefingVariation.index(seed, salt = 7, count = 1))
    }

    @Test
    fun upcomingHolidayLinksStatutoryAndCustomEntriesWithinSevenDays() {
        val nationalDay = HolidayEntry("2026-10-01", "2026-10-07", "国庆节", HolidayEntry.TYPE_HOLIDAY)

        // 距国庆 7 天：提示；8 天：不提示
        val within = situation(
            LocalDate(2026, 9, 24),
            LocalDateTime(2026, 9, 24, 10, 0),
            holidays = listOf(nationalDay),
        )
        assertEquals(BriefingUpcomingHoliday("国庆节", 7), within.upcomingHoliday)

        val tooEarly = situation(
            LocalDate(2026, 9, 23),
            LocalDateTime(2026, 9, 23, 10, 0),
            holidays = listOf(nationalDay),
        )
        assertNull(tooEarly.upcomingHoliday)

        // 假前一天
        val eve = situation(
            LocalDate(2026, 9, 30),
            LocalDateTime(2026, 9, 30, 10, 0),
            holidays = listOf(nationalDay),
        )
        assertEquals(BriefingUpcomingHoliday("国庆节", 1), eve.upcomingHoliday)

        // 自定义假期同样参与
        val custom = HolidayEntry("2026-11-06", name = "校运会", type = HolidayEntry.TYPE_HOLIDAY, custom = true)
        val customWithin = situation(
            LocalDate(2026, 11, 1),
            LocalDateTime(2026, 11, 1, 10, 0),
            holidays = listOf(custom),
        )
        assertEquals(BriefingUpcomingHoliday("校运会", 5), customWithin.upcomingHoliday)

        // 假期进行中：不推下一个假期，仍保持假期身份（第 N 天）
        val during = situation(
            LocalDate(2026, 10, 1),
            LocalDateTime(2026, 10, 1, 10, 0),
            holidays = listOf(nationalDay),
        )
        assertNull(during.upcomingHoliday)
        val holidayIdentity = assertIs<BriefingDateIdentity.Holiday>(during.identity)
        assertEquals(1, holidayIdentity.dayIndex)
        assertEquals(7, holidayIdentity.totalDays)
    }

    @Test
    fun upcomingHolidayDoesNotCollideWithNewYearLunarOrNonTodayPages() {
        val newYear = HolidayEntry("2027-01-01", "2027-01-03", "元旦", HolidayEntry.TYPE_HOLIDAY)

        // 跨年前两天：普通日，提示元旦
        val before = situation(
            LocalDate(2026, 12, 30),
            LocalDateTime(2026, 12, 30, 10, 0),
            holidays = listOf(newYear),
        )
        assertEquals(BriefingDateIdentity.Generic, before.identity)
        assertEquals(BriefingUpcomingHoliday("元旦", 2), before.upcomingHoliday)

        // 跨年夜：已有独立身份，不再推「明天元旦」
        val eve = situation(
            LocalDate(2026, 12, 31),
            LocalDateTime(2026, 12, 31, 20, 0),
            holidays = listOf(newYear),
        )
        assertEquals(BriefingDateIdentity.NewYearEve, eve.identity)
        assertNull(eve.upcomingHoliday)

        // 元旦当天：身份优先，不重复推送
        val newYearDay = situation(
            LocalDate(2027, 1, 1),
            LocalDateTime(2027, 1, 1, 9, 0),
            holidays = listOf(newYear),
        )
        assertEquals(BriefingDateIdentity.NewYear, newYearDay.identity)
        assertNull(newYearDay.upcomingHoliday)

        // 春节等农历节日身份优先，即使后面 7 天内还有假期
        val artificial = HolidayEntry("2027-02-10", name = "测试假", type = HolidayEntry.TYPE_HOLIDAY)
        val springFestival = situation(
            LocalDate(2027, 2, 6),
            LocalDateTime(2027, 2, 6, 9, 0),
            holidays = listOf(artificial),
        )
        assertIs<BriefingDateIdentity.LunarFestival>(springFestival.identity)
        assertNull(springFestival.upcomingHoliday)

        // 非今天页保持中性：不提前预告假期
        val futurePage = situation(
            LocalDate(2026, 9, 28),
            LocalDateTime(2026, 9, 20, 10, 0),
            holidays = listOf(HolidayEntry("2026-10-01", "2026-10-07", "国庆节", HolidayEntry.TYPE_HOLIDAY)),
        )
        assertFalse(futurePage.isToday)
        assertNull(futurePage.upcomingHoliday)
    }
}
