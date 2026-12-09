package com.haooz.chedule.data.model

import com.haooz.chedule.data.util.CourseTimeSpan
import com.haooz.chedule.data.util.parseHmMinutes

/** 节次→时间字符串的唯一解析器；自定义时间优先，非法节次返回 null。 */
object CourseTimeResolver {

    /**
     * 两门课（或「待录时段 vs 现有课」）是否在时间上重叠——全项目唯一的冲突时间判定。
     *
     * 用实际生效时间做分钟级比较：自定义起止时间优先，否则用节次表换算；任一方
     * 时间无法确定时回退节次区间比较。相邻（end == start）不算冲突。
     *
     * @param sectionTimes 全局绝对节次号 -> "HH:mm-HH:mm"
     * @param aStart/aEnd 第一组自定义时间；为空时使用对应节次表
     * @param bStart/bEnd 第二组自定义时间；为空时使用对应节次表
     */
    fun timeOverlaps(
        aStartSection: Int, aEndSection: Int, aStart: String?, aEnd: String?,
        bStartSection: Int, bEndSection: Int, bStart: String?, bEnd: String?,
        sectionTimes: Map<Int, String>,
    ): Boolean {
        val aS = effectiveMinutes(aStart, sectionTimes[aStartSection], isEnd = false)
        val aE = effectiveMinutes(aEnd, sectionTimes[aEndSection], isEnd = true)
        val bS = effectiveMinutes(bStart, sectionTimes[bStartSection], isEnd = false)
        val bE = effectiveMinutes(bEnd, sectionTimes[bEndSection], isEnd = true)
        return if (aS != null && aE != null && bS != null && bE != null) {
            CourseTimeSpan.overlaps(aS, aE, bS, bE)
        } else {
            aStartSection <= bEndSection && aEndSection >= bStartSection
        }
    }

    /** 两门课程对象的时间是否重叠（从 Course 取自定义时间/节次）。 */
    fun timeOverlaps(a: Course, b: Course, sectionTimes: Map<Int, String>): Boolean = timeOverlaps(
        a.startSection, a.endSection,
        a.customStartTime.takeIf { a.hasValidCustomTime() },
        a.customEndTime.takeIf { a.hasValidCustomTime() },
        b.startSection, b.endSection,
        b.customStartTime.takeIf { b.hasValidCustomTime() },
        b.customEndTime.takeIf { b.hasValidCustomTime() },
        sectionTimes,
    )

    /** 实际起止分钟；跨午夜的结束时间补到次日。 */
    fun minuteRange(course: Course, sectionTimes: Map<Int, String>): Pair<Int, Int>? {
        val start = effectiveMinutes(
            course.customStartTime.takeIf { course.hasValidCustomTime() },
            sectionTimes[course.startSection],
            isEnd = false,
        ) ?: return null
        val end = effectiveMinutes(
            course.customEndTime.takeIf { course.hasValidCustomTime() },
            sectionTimes[course.endSection],
            isEnd = true,
        ) ?: return null
        return start to if (end <= start) end + 24 * 60 else end
    }

    fun startMinutes(course: Course, sectionTimes: Map<Int, String>): Int? =
        minuteRange(course, sectionTimes)?.first

    /**
     * 卡片在时间轴上的「槽位键」：**起止分钟完全相同才算同一格**。
     *
     * 网格、时间轴的合并与冲突角标共用这一份
     * 时间解析不出来时退回起止节次，宁可少合并也不要合并错。
     */
    fun spanKey(course: Course, sectionTimes: Map<Int, String>): String {
        val range = minuteRange(course, sectionTimes)
            ?: return "section|${course.startSection}|${course.endSection}"
        return "time|${range.first}|${range.second}"
    }

    /** 两张卡是否在时间轴上完全重合（同一天、起止都相同）。 */
    fun sameSpan(a: Course, b: Course, sectionTimes: Map<Int, String>): Boolean {
        if (a.dayOfWeek != b.dayOfWeek) return false
        val aRange = minuteRange(a, sectionTimes) ?: return false
        val bRange = minuteRange(b, sectionTimes) ?: return false
        return aRange == bRange
    }

    /** 两门课的活跃周次是否有交集（统一用 Course.isActiveInWeek 口径）。 */
    fun weeksIntersect(a: Course, b: Course): Boolean {
        val candidates = buildSet {
            addAll(a.selectedWeeks)
            addAll(b.selectedWeeks)
            for (w in a.startWeek..a.endWeek) add(w)
            for (w in b.startWeek..b.endWeek) add(w)
        }
        return candidates.any { a.isActiveInWeek(it) && b.isActiveInWeek(it) }
    }

    /** 自定义时间非空优先，否则取节次表时间段的一端（isEnd 决定取左/右）；都拿不到返回 null。 */
    private fun effectiveMinutes(custom: String?, sectionRange: String?, isEnd: Boolean): Int? {
        val fromSection = if (isEnd) {
            sectionRange?.substringAfter("-", "")
        } else {
            sectionRange?.substringBefore("-")
        }
        val raw = custom?.takeIf { it.isNotBlank() } ?: fromSection?.trim()
        return raw?.takeIf { it.isNotBlank() }?.let(::parseHmMinutes)
    }

    /** 课程开始时间（如 "08:00"）；自定义时间优先 */
    fun getStartTime(course: Course, repository: PeriodTimeSource): String? {
        if (course.hasValidCustomTime()) return course.customStartTime
        return resolveSectionTime(course.startSection, repository)
    }

    /** 课程结束时间（如 "08:45"）；自定义时间优先 */
    fun getEndTime(course: Course, repository: PeriodTimeSource): String? {
        if (course.hasValidCustomTime()) return course.customEndTime
        return resolveSectionTime(course.endSection, repository, isEnd = true)
    }

    private fun resolveSectionTime(
        section: Int,
        repository: PeriodTimeSource,
        isEnd: Boolean = false
    ): String? {
        if (section <= 0) return null
        // 一次取到全局节次表（实现方有缓存），不要再按三个时段各取一遍——
        // 解一门课的起止时间原本要走 6 次 getPeriodTimes，每一步都要重算生效作息
        val range = repository.getSectionTimes()[section] ?: return null
        // 同一节次对应 "HH:mm-HH:mm"，起始/结束按 isEnd 取左/右
        return if (isEnd) {
            range.substringAfter("-", range).trim().ifEmpty { null }
        } else {
            range.substringBefore("-").trim().ifEmpty { null }
        }
    }

    /**
     * 上课提醒节次范围判定：换算为时间窗后按课程实际上课时间判断，自定义时间的课也能被屏蔽。
     * 节次表缺失时退回按 [Course.startSection] 比较，宁可多提醒。
     */
    fun isInReminderSections(
        course: Course,
        repository: PeriodTimeSource,
        startSection: Int,
        endSection: Int
    ): Boolean {
        if (startSection <= 1 && endSection <= 0) return true

        val sectionTimes = repository.getSectionTimes()
        val windowStart = sectionStartMinutes(sectionTimes, startSection)
        val windowEnd = if (endSection <= 0) Int.MAX_VALUE
        else sectionEndMinutes(sectionTimes, endSection)
        val courseStart = getStartTime(course, repository)?.let(::parseHmMinutes)

        if (windowStart != null && windowEnd != null &&
            courseStart != null && windowStart <= windowEnd
        ) {
            return courseStart in windowStart..windowEnd
        }

        // 时间表缺失/非法：退回按节次比较
        if (course.hasValidCustomTime()) return true
        if (course.startSection < startSection) return false
        if (endSection > 0 && course.startSection > endSection) return false
        return true
    }

    private fun sectionStartMinutes(sectionTimes: Map<Int, String>, section: Int): Int? =
        sectionTimes[section]?.substringBefore("-")?.trim()?.let(::parseHmMinutes)

    private fun sectionEndMinutes(sectionTimes: Map<Int, String>, section: Int): Int? =
        sectionTimes[section]?.substringAfter("-", "")?.trim()?.let(::parseHmMinutes)
}

/**
 * 节次→时间解析所需的最小能力集。
 *
 * 抽成接口是为了让 commonMain 不依赖 Android：`CourseRepository` 实现它，调用方
 * （CourseReminderHelper 与 4 个 widget）传实例即可，向上转型自动完成。
 */
interface PeriodTimeSource {
    /** period 取 "morning" / "afternoon" / "evening"；返回 节次 → "HH:mm-HH:mm" */
    fun getPeriodTimes(period: String): Map<Int, String>

    fun getMorningSections(): Int

    fun getAfternoonSections(): Int

    /**
     * 全局节次（1..总节数）→ "HH:mm-HH:mm"。
     *
     * 默认实现把三个时段拼起来；[CourseTimeResolver] 解一门课的时间只查一次这张表，
     * 有现成缓存的实现（[com.haooz.chedule.data.repo.CourseRepository]）可以覆盖掉这三次读取。
     */
    fun getSectionTimes(): Map<Int, String> {
        val morning = getPeriodTimes("morning")
        val afternoon = getPeriodTimes("afternoon")
        val evening = getPeriodTimes("evening")
        val morningSections = getMorningSections()
        val afternoonSections = getAfternoonSections()
        return buildMap {
            morning.forEach { (index, time) -> put(index, time) }
            afternoon.forEach { (index, time) -> put(morningSections + index, time) }
            evening.forEach { (index, time) -> put(morningSections + afternoonSections + index, time) }
        }
    }
}
