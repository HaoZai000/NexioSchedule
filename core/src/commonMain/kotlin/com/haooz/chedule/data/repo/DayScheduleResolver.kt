package com.haooz.chedule.data.repo

import com.haooz.chedule.data.holiday.HolidayBeforeCourseExclusion
import com.haooz.chedule.data.holiday.HolidayCourseExclusion
import com.haooz.chedule.data.holiday.HolidayEndCourseExclusion
import com.haooz.chedule.data.holiday.HolidayEntry
import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.holiday.TeachingWeekPosition
import com.haooz.chedule.data.holiday.TeachingWeekReorganizationRule
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.CourseTimeResolver
import com.haooz.chedule.data.model.TeachingWeekReorganization
import com.haooz.chedule.data.util.parseHmMinutes
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

/** 某日课表解析（节假日/调休/节次排除）的纯计算；行为会影响提醒排课，改动需谨慎。 */
object DayScheduleResolver {

    /**
     * 某日课表解析结果。
     *
     * 小组件 / ContentProvider / 今日页 / 次日提醒共用。
     * 节假日默认空课，末日例外只返回命中课程；调休按 `followDate` 映射。
     */
    data class DayScheduleResolution(
        val courses: List<Course>,
        /** 实际用于查课的星期（调休映射后） */
        val displayDayOfWeek: Int,
        /** 实际用于查课的周次 */
        val displayWeek: Int,
        /** 日历上的星期（未映射） */
        val calendarDayOfWeek: Int,
        /** 目标日是否为节假日 */
        val isHolidayDate: Boolean,
        /** 目标日是否配置了调休映射 */
        val isWorkSwap: Boolean,
        /** 目标日是节假日末日，且配置启用了节次课程排除 */
        val isHolidayEndCourseExclusionActive: Boolean = false,
        /** 目标日是假期前一天，且配置启用了节次课程排除 */
        val isHolidayBeforeCourseExclusionActive: Boolean = false,
    )

    /**
     * 与主课表「当前周」对齐的目标日周次。学期起始日带手动周调整，而存下的 current_week
     * 在应用跨周未打开时不会推进；调休映射由调用方优先覆盖。
     */
    fun alignedStoredWeekForDate(repository: CourseRepository, date: LocalDate): Int =
        repository.getLiveTeachingWeek(date)

    /** 智能周末：某周里真正有课的周六 / 周日（6=周六，7=周日）。 */
    fun effectiveWeekendDays(
        semesterStartDate: LocalDate,
        week: Int,
        rules: List<TeachingWeekReorganizationRule>,
        hasCoursesOnDate: (LocalDate) -> Boolean,
    ): Set<Int> = (6..7).filterTo(mutableSetOf()) { weekday ->
        TeachingWeekReorganization
            .dateForPosition(semesterStartDate, week, weekday, rules)
            ?.let(hasCoursesOnDate) == true
    }

    fun canResolveCourseCandidates(
        datePosition: TeachingWeekPosition,
        workSwapEntry: HolidayEntry?,
        displayWeek: Int,
        totalWeeks: Int,
        lastWeekWithCourses: Int,
    ): Boolean {
        val hasTeachingPosition = !datePosition.isReorganizationPause && datePosition.weekday != null
        val explicitlyMappedPause = workSwapEntry?.let {
            it.type == HolidayManager.TYPE_WORKSWAP && it.hasFollowMapping()
        } == true
        return (hasTeachingPosition || explicitlyMappedPause) &&
            displayWeek in 1..totalWeeks && displayWeek <= lastWeekWithCourses
    }

    /**
     * 解析目标日的课表。
     *
     * @param holidayEntriesByYear 预先按年缓存的节假日条目，批量计算时传入避免重复读；
     *   为 null 时内部现读 `HolidayManager.loadAllByYear()`。
     */
    fun resolveDaySchedule(
        date: LocalDate,
        repository: CourseRepository,
        holidayEntriesByYear: Map<Int, List<HolidayEntry>>? = null,
        scheduleId: String = repository.getCurrentScheduleId(),
        timeConfig: com.haooz.chedule.data.model.TimeConfig? = null,
    ): DayScheduleResolution {
        val calendarDay = date.dayOfWeek.isoDayNumber
        val entriesByYear = holidayEntriesByYear ?: HolidayManager.loadAllByYear()
        val holidayEntries = HolidayManager.entriesForDate(entriesByYear, date)
        val targetEntry = holidayEntries.firstOrNull { it.type == HolidayManager.TYPE_WORKSWAP }
        val datePosition = repository.teachingWeekPositionForDate(date, scheduleId)
        val follow = targetEntry?.let { repository.resolveWorkSwapFollow(it, scheduleId) }
        val displayDay = follow?.weekday ?: datePosition.weekday ?: calendarDay
        val displayWeek = follow?.week
            ?: repository.getLiveTeachingWeek(date, scheduleId)
        val config = timeConfig?.effective(date) ?: repository.getEffectiveTimeConfig(scheduleId)
        // TimeConfig 与 PeriodTimeSource 是两套接口：后面排序、节次时刻、节数都要吃
        // PeriodTimeSource，统一在入口转一次，别让每条分支各自记着该用哪个。
        val source = config.asPeriodTimeSource()
        return resolveDaySchedule(
            date = date,
            entriesByYear = entriesByYear,
            // 每个课表有自己的排除规则。传入已按 date 选好的作息时，
            // 节次的起止时刻、课程排序和节数必须来自同一份快照。
            exclusion = if (timeConfig != null) HolidayManager.loadEndCourseExclusion(scheduleId)
                else HolidayManager.loadEndCourseExclusion(),
            beforeExclusion = if (timeConfig != null) HolidayManager.loadBeforeCourseExclusion(scheduleId)
                else HolidayManager.loadBeforeCourseExclusion(),
            displayDayOfWeek = displayDay,
            displayWeek = displayWeek,
            calendarDayOfWeek = calendarDay,
            isWorkSwap = follow != null,
            candidates = {
                if (timeConfig != null) {
                    // 周范围已由 repository 按目标课表及 displayWeek（含调休映射）核实。
                    repository.getCoursesForSchedule(scheduleId)
                        .filter { it.dayOfWeek == displayDay && it.isActiveInWeek(displayWeek) }
                        .sortedBy { getCourseStartTime(it, source).toMinutes() }
                } else {
                    val courses = repository.getCoursesForSchedule(scheduleId)
                    val lastWeekWithCourses = courses.maxOfOrNull {
                        if (it.selectedWeeks.isNotEmpty()) it.selectedWeeks.max() else it.endWeek
                    } ?: 0
                    if (!canResolveCourseCandidates(
                            datePosition, targetEntry, displayWeek, repository.getTotalWeeks(scheduleId),
                            lastWeekWithCourses,
                        )
                    ) {
                        emptyList()
                    } else {
                        courses.filter { it.dayOfWeek == displayDay && it.isActiveInWeek(displayWeek) }
                            .sortedBy { getCourseStartTime(it, source).toMinutes() }
                    }
                }
            },
            sectionTimes = { if (timeConfig != null) source.getSectionTimes()
                else repository.getSectionTimes(scheduleId) },
            sectionCount = { config.morningSections + config.afternoonSections + config.eveningSections },
        )
    }

    fun resolveDaySchedule(
        date: LocalDate,
        entriesByYear: Map<Int, List<HolidayEntry>>,
        exclusion: HolidayEndCourseExclusion,
        displayDayOfWeek: Int,
        displayWeek: Int,
        calendarDayOfWeek: Int,
        isWorkSwap: Boolean,
        candidates: () -> List<Course>,
        sectionTimes: () -> Map<Int, String>,
        sectionCount: () -> Int,
        beforeExclusion: HolidayBeforeCourseExclusion = HolidayBeforeCourseExclusion(),
    ): DayScheduleResolution {
        val dayResolution = HolidayCourseExclusion.resolveDayCourses(
            entriesByYear = entriesByYear,
            date = date,
            exclusion = exclusion,
            candidates = candidates,
            sectionTimes = sectionTimes,
            sectionCount = sectionCount,
            beforeExclusion = beforeExclusion,
        )
        return DayScheduleResolution(
            courses = dayResolution.courses,
            displayDayOfWeek = displayDayOfWeek,
            displayWeek = displayWeek,
            calendarDayOfWeek = calendarDayOfWeek,
            isHolidayDate = dayResolution.isHolidayDate,
            isWorkSwap = isWorkSwap,
            isHolidayEndCourseExclusionActive = dayResolution.isHolidayEndCourseExclusionActive,
            isHolidayBeforeCourseExclusionActive =
                dayResolution.isHolidayBeforeCourseExclusionActive,
        )
    }

    private fun getCourseStartTime(course: Course, source: com.haooz.chedule.data.model.PeriodTimeSource): String? =
        CourseTimeResolver.getStartTime(course, source)

    private fun com.haooz.chedule.data.model.TimeConfig.asPeriodTimeSource(): com.haooz.chedule.data.model.PeriodTimeSource =
        object : com.haooz.chedule.data.model.PeriodTimeSource {
            override fun getPeriodTimes(period: String): Map<Int, String> = this@asPeriodTimeSource.getPeriodTimes(period)
            override fun getMorningSections(): Int = this@asPeriodTimeSource.morningSections
            override fun getAfternoonSections(): Int = this@asPeriodTimeSource.afternoonSections
        }

    /** 解析失败返回 `Int.MAX_VALUE` 而非 0 —— 否则没时间的课会被排到最前面。 */
    private fun String?.toMinutes(): Int =
        this?.let(::parseHmMinutes) ?: Int.MAX_VALUE
}
