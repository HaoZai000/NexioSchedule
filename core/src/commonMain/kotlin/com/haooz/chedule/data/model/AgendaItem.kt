package com.haooz.chedule.data.model

import com.haooz.chedule.data.util.parseHmMinutes
import kotlin.time.Clock
import kotlinx.datetime.LocalDate

/**
 * 日程（事项）：按**真实日期**落位的一条安排，和课程的「周次 × 星期 × 节次」是两套坐标。
 *
 * 刻意不存星期、不存周次：调休、假期、教学周重排都不该让它换日期；
 * 排到具体某天才是用户想规划的东西（「周五 15:00 交实验报告」）。
 */
data class AgendaItem(
    val id: String,
    val title: String,
    /** ISO `yyyy-MM-dd`。用字符串而非 LocalDate：落 JSON 无需额外编码器，且与本项目其它日期字段同口径。 */
    val date: String,
    /** "HH:mm" */
    val startTime: String,
    /** "HH:mm"，可小于 [startTime]（跨午夜，轴上只画到当天 24:00） */
    val endTime: String,
    /** 地点：日程常见于「去某处做某事」，与课程教室同位但独立——日程不必属于某个教学地点。 */
    val location: String = "",
    val note: String = "",
    /** 卡片颜色（ARGB 打包 Long，与课程 `colorRes` 同口径）。[NO_COLOR] = 跟随主题强调色。 */
    val color: Long = NO_COLOR,
    /**
     * 提前提醒的分钟数；null = 不提醒，0 = 日程开始时。
     *
     * 提醒不由本应用发通知，它只是系统日历事件上那条 `Reminders` 的提前量 ——
     * 应用自己排闹钟会与日历重复响一次，且用户删掉日历事件后仍会响。
     */
    val reminderMinutes: Int? = null,
    /** 重复规则；null = 只在这一天。锚点就是 [date]，规则从这一天起算。 */
    val repeat: AgendaRepeat? = null,
    val lastModified: Long = Clock.System.now().toEpochMilliseconds(),
    /** null 为普通日程；考试同样全局可见，只在锚点当天出现，不跨午夜。 */
    val exam: ExamInfo? = null,
) {
    companion object {
        /** 与课程备注同口径：客户端输入框、导入解析、读盘清洗三处共用。 */
        const val TITLE_MAX_LENGTH = Course.NOTE_MAX_LENGTH

        /** 地点比备注短得多：一行显示不完，再长就没有意义了。 */
        const val LOCATION_MAX_LENGTH = 30

        /** 新建日程的默认时长（分钟）：一小时最像「安排一件事」而不是「一节课」。 */
        const val DEFAULT_DURATION_MINUTES = 60

        /** 「未设置颜色」：0 不与任何合法 ARGB 冲突（alpha=0 的透明色无意义）。 */
        const val NO_COLOR = 0L

        /** 提醒轮盘的档位上限：分钟 0..59、小时 0..23、天 1..30（天从 1 起，0 天与 0 分钟重复）。 */
        const val REMINDER_MINUTE_MAX = 59
        const val REMINDER_HOUR_MAX = 23
        const val REMINDER_DAY_MAX = 30
    }

    /** 锚点日期；解析失败返回 null（脏数据不参与任何日期匹配）。 */
    fun anchorDate(): LocalDate? = runCatching { LocalDate.parse(date) }.getOrNull()

    /**
     * 这条日程是否落在 [date] 上。
     *
     * 不重复就是锚点当天；带重复时委托给 [AgendaRepeat.occurs]。
     * 锚点日期解析失败返回 false（脏数据不往任何一天上铺）。
     */
    fun occursOn(date: LocalDate): Boolean {
        val anchor = anchorDate() ?: return false
        if (date < anchor) return false
        if (exam != null) return date == anchor
        val repeat = repeat ?: return date == anchor
        return repeat.occurs(anchor, date)
    }

    /**
     * 落在时间轴上的分钟区间（当天 00:00 起算）。解析失败或起止相同返回 null，这条不上轴。
     *
     * 普通日程跨午夜时截到当天 24:00；考试必须在同一天内结束。
     */
    fun minuteRange(): Pair<Int, Int>? {
        val start = parseHmMinutes(startTime) ?: return null
        val end = parseHmMinutes(endTime) ?: return null
        if (start == end || (exam != null && end < start)) return null
        return start to if (end <= start) 24 * 60 else end
    }

    /** 时长（分钟），跨午夜按次日结束算；解析失败按默认时长。 */
    fun durationMinutes(): Int {
        val range = minuteRange() ?: return DEFAULT_DURATION_MINUTES
        return (range.second - range.first).coerceAtLeast(5)
    }
}

data class ExamInfo(
    val seat: String = "",
    val summary: String = "",
    val linkedCourse: ExamCourseLink? = null,
)

data class ExamCourseLink(val id: String, val name: String)

/** 标题截断，规则同 [truncateNote]（不切半个代理对）。 */
fun String.truncateAgendaTitle(): String {
    val max = AgendaItem.TITLE_MAX_LENGTH
    if (length <= max) return this
    val cut = if (this[max - 1] in '\uD800'..'\uDBFF') max - 1 else max
    return substring(0, cut)
}

/** 地点截断，规则同上，长度上限更短（见 [AgendaItem.LOCATION_MAX_LENGTH]）。 */
fun String.truncateAgendaLocation(): String {
    val max = AgendaItem.LOCATION_MAX_LENGTH
    if (length <= max) return this
    val cut = if (this[max - 1] in '\uD800'..'\uDBFF') max - 1 else max
    return substring(0, cut)
}
