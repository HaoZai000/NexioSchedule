package com.haooz.chedule.data.calendar

import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.CourseTimeResolver
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number

/** 一天的时段，按时钟粗略划分；课程相关的精细状态另由 [BriefingCoursePlan] 表达。 */
enum class BriefingDayPart {
    NIGHT,          // 23:00–05:00
    EARLY_MORNING,  // 05:00–08:00
    MORNING,        // 08:00–12:00
    NOON,           // 12:00–14:00
    AFTERNOON,      // 14:00–18:00
    EVENING,        // 18:00–23:00
}

enum class BriefingLunarFestival {
    NEW_YEARS_EVE,
    SPRING_FESTIVAL,
    LANTERN_FESTIVAL,
    DRAGON_BOAT_FESTIVAL,
    MID_AUTUMN_FESTIVAL,
    DOUBLE_NINTH_FESTIVAL,
    LABA_FESTIVAL,
}

/** 当天的主身份，优先级与旧版简报一致：元旦 > 跨年夜 > 农历节日 > 假期 > 调休 > 节气 > 周末 > 普通日。 */
sealed interface BriefingDateIdentity {
    data object NewYear : BriefingDateIdentity
    data object NewYearEve : BriefingDateIdentity
    data class LunarFestival(val festival: BriefingLunarFestival) : BriefingDateIdentity
    data class Holiday(val name: String, val dayIndex: Int, val totalDays: Int) : BriefingDateIdentity
    data object Workswap : BriefingDateIdentity
    data class SolarTerm(val term: com.haooz.chedule.data.calendar.SolarTerm) : BriefingDateIdentity
    data class Weekend(val saturday: Boolean) : BriefingDateIdentity
    data object Generic : BriefingDateIdentity
}

/** 考试的最小展示信息（分钟为当天 00:00 起算）。 */
data class BriefingExam(
    val title: String,
    val startMinutes: Int,
    val endMinutes: Int,
) {
    val startTimeText: String get() = formatMinutes(startMinutes)
    val endTimeText: String get() = formatMinutes(endMinutes)
}

internal fun formatMinutes(minutes: Int): String {
    val h = (minutes / 60).coerceIn(0, 23)
    val m = (minutes % 60).coerceIn(0, 59)
    return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
}

/** 今天考试所处的阶段；只对「今天页」有意义。 */
sealed interface BriefingExamState {
    data object None : BriefingExamState

    /** 今天还有考试，但离下一场开考还早。 */
    data class LaterToday(val nextExam: BriefingExam, val remainingCount: Int) : BriefingExamState

    /** 下一场考试在 [BriefingSituationResolver.IMMINENT_EXAM_MINUTES] 分钟内开考。 */
    data class Imminent(val exam: BriefingExam) : BriefingExamState

    /** 此刻正在考试（开始含、结束不含）；多场并行时取最早结束的那场。 */
    data class Ongoing(val exam: BriefingExam) : BriefingExamState

    /** 今天的考试都已结束。 */
    data class FinishedToday(val totalCount: Int) : BriefingExamState
}

/** 今天之后（1..7 天内）最近的一场考试。 */
data class BriefingUpcomingExam(val title: String, val daysAway: Int)

enum class BriefingCourseRhythm {
    NO_COURSES,
    BEFORE_FIRST,
    IN_CLASS,
    BETWEEN,
    AFTER_LAST,
    UNKNOWN,
}

/** 当天课程安排相对当前时刻的状态；只描述形状，不携带课名 / 节次 / 倒计时。 */
data class BriefingCoursePlan(
    val rhythm: BriefingCourseRhythm,
    val totalCount: Int,
    /** 进行中的时段（IN_CLASS），或下一节课所在时段（BEFORE_FIRST/BETWEEN）：0 上午 / 1 下午 / 2 晚上。 */
    val period: Int?,
    val hasMorning: Boolean,
    val hasAfternoon: Boolean,
    val hasEvening: Boolean,
)

data class BriefingSituation(
    val isToday: Boolean,
    val dayPart: BriefingDayPart?,
    /** 页面日期的确定性轮换种子（= epochDays）：同一日期文案稳定，相邻日期轮换表达。 */
    val variantSeed: Long,
    val identity: BriefingDateIdentity,
    /** 今天页的考试阶段；非今天页恒为 None，考试数量看 [pageExamCount]。 */
    val examState: BriefingExamState,
    /** 锚定在页面日期当天的考试数量（任意页面通用）。 */
    val pageExamCount: Int,
    val upcomingExam: BriefingUpcomingExam?,
    /** 今天页：7 天内将要开始的最近假期（含自定义条目）；假期进行中 / 非今天页 / 新年与农历节日身份为 null。 */
    val upcomingHoliday: BriefingUpcomingHoliday?,
    /** 非今天页为 null：不拿「现在几点」去描述别的日期。 */
    val coursePlan: BriefingCoursePlan?,
)

/**
 * 文案变体的确定性选择：同一页面日期 + 同一类别（salt）永远得到同一个序号，
 * 相邻日期依次轮换（步长 31 与常见变体数 2–10 互质，保证连续日期不撞同一句）。
 */
object BriefingVariation {
    fun index(seed: Long, salt: Int, count: Int): Int {
        if (count <= 1) return 0
        val mixed = seed * 31L + salt.toLong() * 17L
        return (((mixed % count) + count) % count).toInt()
    }
}

/**
 * 把「日期身份 + 当前时刻 + 当天考试 / 课程」折叠成简报卡要展示的情况。
 *
 * 纯函数、无平台依赖；时间边界以传入的 [LocalDateTime] 与课程配置的 [sectionTimes] 为准，
 * 不硬编码任何节次钟点。
 */
object BriefingSituationResolver {

    /** 开考前多少分钟内算「马上就要考试了」。 */
    const val IMMINENT_EXAM_MINUTES = 30

    /** 今天页最多预告多少天后的考试。 */
    const val UPCOMING_EXAM_MAX_DAYS = 7

    /** 今天页最多提前多少天提示下一个假期。 */
    const val UPCOMING_HOLIDAY_MAX_DAYS = 7

    fun resolve(
        date: LocalDate,
        now: LocalDateTime,
        briefing: DailyBriefing,
        exams: List<AgendaItem> = emptyList(),
        courses: List<Course> = emptyList(),
        sectionTimes: Map<Int, String> = emptyMap(),
        morningSections: Int = 2,
        afternoonSections: Int = 2,
    ): BriefingSituation {
        val isToday = date == now.date
        val variantSeed = date.toEpochDays()
        val identity = resolveDateIdentity(date, briefing)
        if (!isToday) {
            val neutralExamCount = exams.count { it.exam != null && it.anchorDate() == date }
            return BriefingSituation(
                isToday = false,
                dayPart = null,
                variantSeed = variantSeed,
                identity = identity,
                examState = BriefingExamState.None,
                pageExamCount = neutralExamCount,
                upcomingExam = null,
                upcomingHoliday = null,
                coursePlan = null,
            )
        }

        val nowMinutes = now.hour * 60 + now.minute
        val todayExams = exams.mapNotNull { item ->
            if (item.exam == null) return@mapNotNull null
            if (item.anchorDate() != date) return@mapNotNull null
            val range = item.minuteRange() ?: return@mapNotNull null
            BriefingExam(
                title = item.title,
                startMinutes = range.first,
                endMinutes = range.second,
            )
        }.sortedWith(compareBy({ it.startMinutes }, { it.endMinutes }, { it.title }))

        val examState = resolveExamState(todayExams, nowMinutes)
        val upcomingExam = if (todayExams.isEmpty()) resolveUpcomingExam(date, exams) else null
        val upcomingHoliday = resolveUpcomingHoliday(identity, briefing)
        val coursePlan = resolveCoursePlan(courses, sectionTimes, morningSections, afternoonSections, nowMinutes)

        return BriefingSituation(
            isToday = true,
            dayPart = dayPartOf(nowMinutes),
            variantSeed = variantSeed,
            identity = identity,
            examState = examState,
            pageExamCount = todayExams.size,
            upcomingExam = upcomingExam,
            upcomingHoliday = upcomingHoliday,
            coursePlan = coursePlan,
        )
    }

    fun resolveDateIdentity(date: LocalDate, briefing: DailyBriefing): BriefingDateIdentity {
        val lunar = briefing.lunar
        val isNewYearsEve = lunar != null && lunar.month == 12 && briefing.daysToLunarNewYear == 1
        return when {
            date.month.number == 1 && date.day == 1 -> BriefingDateIdentity.NewYear
            date.month.number == 12 && date.day == 31 -> BriefingDateIdentity.NewYearEve
            else -> lunarFestivalOf(lunar, isNewYearsEve)?.let(BriefingDateIdentity::LunarFestival)
                ?: briefing.holidayToday?.let {
                    BriefingDateIdentity.Holiday(it.name, it.dayIndex, it.totalDays)
                }
                ?: if (briefing.workswapToday) BriefingDateIdentity.Workswap else null
                ?: briefing.solarTermToday?.let(BriefingDateIdentity::SolarTerm)
                ?: if (date.dayOfWeek.isoDayNumber in 6..7) {
                    BriefingDateIdentity.Weekend(saturday = date.dayOfWeek.isoDayNumber == 6)
                } else {
                    BriefingDateIdentity.Generic
                }
        }
    }

    private fun lunarFestivalOf(lunar: LunarDate?, isNewYearsEve: Boolean): BriefingLunarFestival? = when {
        isNewYearsEve -> BriefingLunarFestival.NEW_YEARS_EVE
        lunar == null || lunar.isLeapMonth -> null
        lunar.month == 1 && lunar.day == 1 -> BriefingLunarFestival.SPRING_FESTIVAL
        lunar.month == 1 && lunar.day == 15 -> BriefingLunarFestival.LANTERN_FESTIVAL
        lunar.month == 5 && lunar.day == 5 -> BriefingLunarFestival.DRAGON_BOAT_FESTIVAL
        lunar.month == 8 && lunar.day == 15 -> BriefingLunarFestival.MID_AUTUMN_FESTIVAL
        lunar.month == 9 && lunar.day == 9 -> BriefingLunarFestival.DOUBLE_NINTH_FESTIVAL
        lunar.month == 12 && lunar.day == 8 -> BriefingLunarFestival.LABA_FESTIVAL
        else -> null
    }

    private fun resolveUpcomingHoliday(
        identity: BriefingDateIdentity,
        briefing: DailyBriefing,
    ): BriefingUpcomingHoliday? {
        // 假期进行中仍显示「假期第 N 天」；元旦 / 跨年夜 / 农历节日已有独立身份，防止重复或抢主句。
        if (briefing.holidayToday != null) return null
        when (identity) {
            BriefingDateIdentity.NewYear,
            BriefingDateIdentity.NewYearEve,
            is BriefingDateIdentity.LunarFestival,
            is BriefingDateIdentity.Holiday -> return null
            else -> Unit
        }
        val next = briefing.nextHoliday ?: return null
        if (next.daysAway !in 1..UPCOMING_HOLIDAY_MAX_DAYS) return null
        return next
    }

    private fun resolveExamState(exams: List<BriefingExam>, nowMinutes: Int): BriefingExamState {
        if (exams.isEmpty()) return BriefingExamState.None
        val ongoing = exams
            .filter { it.startMinutes <= nowMinutes && nowMinutes < it.endMinutes }
            .minByOrNull { it.endMinutes }
        if (ongoing != null) return BriefingExamState.Ongoing(ongoing)

        val upcoming = exams.filter { it.startMinutes > nowMinutes }
        val next = upcoming.minByOrNull { it.startMinutes }
        if (next != null) {
            val minutesUntil = next.startMinutes - nowMinutes
            return if (minutesUntil <= IMMINENT_EXAM_MINUTES) {
                BriefingExamState.Imminent(next)
            } else {
                BriefingExamState.LaterToday(next, upcoming.size)
            }
        }
        return BriefingExamState.FinishedToday(exams.size)
    }

    private fun resolveUpcomingExam(date: LocalDate, exams: List<AgendaItem>): BriefingUpcomingExam? =
        exams.asSequence()
            .filter { it.exam != null }
            .mapNotNull { item ->
                val anchor = item.anchorDate() ?: return@mapNotNull null
                val days = date.daysUntil(anchor)
                if (days !in 1..UPCOMING_EXAM_MAX_DAYS) return@mapNotNull null
                val range = item.minuteRange() ?: return@mapNotNull null
                Triple(item, anchor, days to range.first)
            }
            .sortedWith(compareBy({ it.second }, { it.third.second }, { it.first.title }))
            .firstOrNull()
            ?.let { (item, _, daysAndStart) -> BriefingUpcomingExam(item.title, daysAndStart.first) }

    private fun resolveCoursePlan(
        courses: List<Course>,
        sectionTimes: Map<Int, String>,
        morningSections: Int,
        afternoonSections: Int,
        nowMinutes: Int,
    ): BriefingCoursePlan {
        val total = courses.size
        val periods = courses.map { it.periodIndex(sectionTimes, morningSections, afternoonSections) }
        val hasMorning = periods.any { it == Course.PERIOD_MORNING }
        val hasAfternoon = periods.any { it == Course.PERIOD_AFTERNOON }
        val hasEvening = periods.any { it == Course.PERIOD_EVENING }

        fun plan(rhythm: BriefingCourseRhythm, period: Int?) = BriefingCoursePlan(
            rhythm = rhythm,
            totalCount = total,
            period = period,
            hasMorning = hasMorning,
            hasAfternoon = hasAfternoon,
            hasEvening = hasEvening,
        )

        if (total == 0) return plan(BriefingCourseRhythm.NO_COURSES, null)

        val timed = courses.mapNotNull { course ->
            val range = CourseTimeResolver.minuteRange(course, sectionTimes) ?: return@mapNotNull null
            TimedCourse(range.first, range.second, course.periodIndex(sectionTimes, morningSections, afternoonSections))
        }
        // 所有课都没有可解析时间：不臆测进行中 / 已结束，只保守说「今天有课」。
        if (timed.isEmpty()) return plan(BriefingCourseRhythm.UNKNOWN, null)

        val ongoing = timed
            .filter { it.start <= nowMinutes && nowMinutes < it.end }
            .minByOrNull { it.end }
        if (ongoing != null) return plan(BriefingCourseRhythm.IN_CLASS, ongoing.period)

        val next = timed.filter { it.start > nowMinutes }.minByOrNull { it.start }
        if (next != null) {
            val anyEnded = timed.any { it.end <= 1440 && nowMinutes >= it.end }
            val rhythm = if (anyEnded) BriefingCourseRhythm.BETWEEN else BriefingCourseRhythm.BEFORE_FIRST
            return plan(rhythm, next.period)
        }

        // 有部分课时间无法解析时，不能断言「全部上完」。
        if (timed.size < total) return plan(BriefingCourseRhythm.UNKNOWN, null)
        return plan(BriefingCourseRhythm.AFTER_LAST, null)
    }

    private fun dayPartOf(minuteOfDay: Int): BriefingDayPart = when {
        minuteOfDay < 5 * 60 || minuteOfDay >= 23 * 60 -> BriefingDayPart.NIGHT
        minuteOfDay < 8 * 60 -> BriefingDayPart.EARLY_MORNING
        minuteOfDay < 12 * 60 -> BriefingDayPart.MORNING
        minuteOfDay < 14 * 60 -> BriefingDayPart.NOON
        minuteOfDay < 18 * 60 -> BriefingDayPart.AFTERNOON
        else -> BriefingDayPart.EVENING
    }

    private data class TimedCourse(
        val start: Int,
        val end: Int,
        val period: Int,
    )
}