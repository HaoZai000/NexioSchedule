package com.haooz.chedule.data.model

import com.haooz.chedule.data.util.lengthOfMonth
import com.haooz.chedule.data.util.minusDays
import com.haooz.chedule.data.util.plusDays
import com.haooz.chedule.data.util.weeksBetween
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number

/**
 * 日程重复规则。
 *
 * 锚点是 [AgendaItem.date]：它既是第一条日程，也是所有规则的起算点（每周几、每月几号都从这里落位）。
 * 日程仍是「真实日期 + 时间」，重复只是把同一时段铺到后续日期上，不引入「第几周」这类课表坐标。
 *
 * 自定义的五种形态与用户能选的五档一一对应：
 * - [DAILY] 每 N 天；
 * - [WEEKLY] 每 N 周，周几（可多选）；
 * - [MONTHLY] 每 N 月，几号（可多选）；
 * - [MONTHLY_WEEKDAY] 每 N 月的第 k 个星期几（k = 1/2/3/最后，星期可单选一天或「周一至周五 / 周末 / 整周」）；
 * - [YEARLY] 每 N 年的某几个月（可多选），日取锚点日（「当前日」）。
 */
data class AgendaRepeat(
    /** 见 [DAILY] / [WEEKLY] / [MONTHLY] / [MONTHLY_WEEKDAY] / [YEARLY]。 */
    val unit: Int,
    /** 每 N 个 [unit]；夹在 1..99。 */
    val interval: Int = 1,
    /** [WEEKLY] 的周几、[MONTHLY_WEEKDAY] 的星期集合，1=周一 … 7=周日。 */
    val days: List<Int> = emptyList(),
    /** [MONTHLY] 的几号，1..31；当月没有这一天就跳过（31 号不会掉到 30 号）。 */
    val monthDays: List<Int> = emptyList(),
    /** [MONTHLY_WEEKDAY] 的第几个：1/2/3，[ORDINAL_LAST] = 最后一个。 */
    val ordinal: Int = 1,
    /** [YEARLY] 的几月，1..12（老字段，单月规则仍写它，读盘时作为 [months] 的兜底）。 */
    val month: Int = 0,
    /** [YEARLY] 的月份集合，1..12，可多选。 */
    val months: List<Int> = emptyList(),
    /** 结束重复的日期（含当天），ISO `yyyy-MM-dd`；与 [count] 互斥，都为空 = 永不结束。 */
    val until: String? = null,
    /** 结束重复的次数上限（含第一条），1..[MAX_COUNT]；与 [until] 互斥。 */
    val count: Int? = null,
) {
    /** 结束日期解析结果；坏值当作「没有上限」。 */
    fun untilDate(): LocalDate? = until?.let { runCatching { LocalDate.parse(it) }.getOrNull() }


    /**
     * 这条规则是否落在 [date] 上。调用方已保证 `date >= anchor`。
     *
     * 所有比较都用真实日历差（天数 / 周数 / 月数），不做「每月固定 30 天」这类近似，
     * 否则 2 月和月末会漂移。
     */
    internal fun occurs(anchor: LocalDate, date: LocalDate): Boolean {
        if (date < anchor) return false
        untilDate()?.let { until ->
            // 终点早于锚点（导入/手改的坏值）：只保留锚点这一天，别把整条日程判成不存在
            if (until < anchor) return date == anchor
            if (date > until) return false
        }
        if (!occursWithinPeriod(anchor, date)) return false
        val limit = count?.takeIf { it in 1..MAX_COUNT } ?: return true
        // 次数上限：从锚点起按周期枚举，数到 date 为止命中了几次。
        // 锚点所在周期里早于锚点的那几天不算一次（月/年规则很容易落在锚点之前）。
        var seen = 0
        for (occurrence in occurrenceSequence(anchor)) {
            if (occurrence < anchor) continue
            if (occurrence > date) return false
            seen++
            if (occurrence == date) return seen <= limit
            if (seen >= limit) return false
        }
        return false
    }

    /** 只看「周期是否对齐 + 命中条件」，不含 until / count 两个上限。 */
    private fun occursWithinPeriod(anchor: LocalDate, date: LocalDate): Boolean {
        val n = interval.coerceAtLeast(1)
        return when (unit) {
            DAILY -> anchor.daysUntil(date) % n == 0
            WEEKLY -> {
                val anchorMonday = anchor.minusDays((anchor.dayOfWeek.isoDayNumber - 1).toLong())
                val dateMonday = date.minusDays((date.dayOfWeek.isoDayNumber - 1).toLong())
                weeksBetween(anchorMonday, dateMonday) % n == 0 &&
                    date.dayOfWeek.isoDayNumber in weekdaysOrDefault(anchor)
            }
            MONTHLY -> monthsBetween(anchor, date) % n == 0 &&
                date.day in monthDaysOrDefault(anchor)
            MONTHLY_WEEKDAY -> monthsBetween(anchor, date) % n == 0 &&
                date.dayOfWeek.isoDayNumber in weekdaysOrDefault(anchor) &&
                ordinalMatches(date)
            YEARLY -> (date.year - anchor.year) % n == 0 &&
                date.month.number in monthsOrDefault(anchor) &&
                date.day == anchor.day
            else -> false
        }
    }

    /**
     * 日历 RRULE；平台没接日历时用不到，但格式与 [occurs] 必须逐条对齐。
     *
     * UNTIL 按 RFC 5545 写成 UTC 时刻（`…T235959Z` 这类）：只写日期时日历端按 UTC 零点解释，
     * 东八区「终点当天晚上」那一次会被日历丢掉，与 [occurs] 的「含当天」对不上。
     * 真机实测：HyperOS（Android 17）上只写日期会把终点当天 07:00 的那次漏掉，写成 UTC 时刻才对。
     * [zone] 是事件的时区（默认设备时区），终点取当地 23:59:59 再换算成 UTC。
     */
    fun toRrule(anchor: LocalDate, zone: TimeZone = TimeZone.currentSystemDefault()): String? {
        val base = baseRrule(anchor) ?: return null
        val until = untilDate()
        val limit = when {
            until != null -> ";UNTIL=" + until.toRruleStamp(zone)
            count != null -> ";COUNT=" + count.coerceIn(1, MAX_COUNT)
            else -> ""
        }
        return base + limit
    }

    private fun LocalDate.toRruleStamp(zone: TimeZone): String {
        val utc = atTime(23, 59, 59).toInstant(zone).toLocalDateTime(TimeZone.UTC)
        fun Int.pad2(): String = toString().padStart(2, '0')
        return "${utc.year}${utc.month.number.pad2()}${utc.day.pad2()}" +
            "T${utc.hour.pad2()}${utc.minute.pad2()}${utc.second.pad2()}Z"
    }

    private fun baseRrule(anchor: LocalDate): String? {
        val n = interval.coerceAtLeast(1)
        return when (unit) {
            DAILY -> "FREQ=DAILY;INTERVAL=$n"
            WEEKLY -> "FREQ=WEEKLY;INTERVAL=$n;BYDAY=" +
                weekdaysOrDefault(anchor).joinToString(",") { weekdayToken(it) }
            MONTHLY -> "FREQ=MONTHLY;INTERVAL=$n;BYMONTHDAY=" +
                monthDaysOrDefault(anchor).joinToString(",")
            MONTHLY_WEEKDAY -> {
                val prefix = if (ordinal == ORDINAL_LAST) "-1" else ordinal.coerceIn(1, 3).toString()
                "FREQ=MONTHLY;INTERVAL=$n;BYDAY=" +
                    weekdaysOrDefault(anchor).joinToString(",") { "$prefix${weekdayToken(it)}" }
            }
            YEARLY -> "FREQ=YEARLY;INTERVAL=$n;BYMONTH=" +
                monthsOrDefault(anchor).joinToString(",") + ";BYMONTHDAY=${anchor.day}"
            else -> null
        }
    }

    /**
     * 读盘 / 导入 / 恢复的清洗：单位不认识的整条丢掉，字段越界夹回合法范围，
     * 空集合补成锚点对应的那一个 —— 与 [AgendaItem.normalized] 同口径。
     */
    fun normalized(anchor: LocalDate): AgendaRepeat? {
        val n = interval.coerceIn(1, MAX_INTERVAL)
        val base = when (unit) {
            DAILY -> AgendaRepeat(DAILY, n)
            WEEKLY -> AgendaRepeat(WEEKLY, n, days = weekdaysOrDefault(anchor))
            MONTHLY -> AgendaRepeat(MONTHLY, n, monthDays = monthDaysOrDefault(anchor))
            MONTHLY_WEEKDAY -> AgendaRepeat(
                MONTHLY_WEEKDAY,
                n,
                days = weekdaysOrDefault(anchor),
                ordinal = ordinal.takeIf { it == ORDINAL_LAST || it in 1..3 } ?: 1,
            )
            YEARLY -> {
                val months = monthsOrDefault(anchor)
                AgendaRepeat(YEARLY, n, month = months.first(), months = months)
            }
            else -> return null
        }
        // 结束重复：日期优先，两者都不合法时回到「永不」；终点早于锚点夹回锚点，
        // 否则整条日程会连锚点当天都不出现（见 [occurs] 的终点判定）
        val cleanUntil = untilDate()?.let { if (it < anchor) anchor else it }?.toString()
        val cleanCount = count?.takeIf { it in 1..MAX_COUNT }
        return if (cleanUntil != null) {
            base.copy(until = cleanUntil, count = null)
        } else {
            base.copy(until = null, count = cleanCount)
        }
    }

    private fun weekdaysOrDefault(anchor: LocalDate): List<Int> =
        days.filter { it in 1..7 }.distinct().sorted()
            .ifEmpty { listOf(anchor.dayOfWeek.isoDayNumber) }

    private fun monthDaysOrDefault(anchor: LocalDate): List<Int> =
        monthDays.filter { it in 1..31 }.distinct().sorted().ifEmpty { listOf(anchor.day) }

    /** 从锚点起按周期生成的命中日期序列（同一周期内按日期升序），只用于数次数。 */
    private fun occurrenceSequence(anchor: LocalDate): Sequence<LocalDate> = sequence {
        val n = interval.coerceAtLeast(1)
        when (unit) {
            DAILY -> {
                var step = 0L
                while (true) {
                    yield(anchor.plusDays(step))
                    step += n
                }
            }
            WEEKLY -> {
                val weekdays = weekdaysOrDefault(anchor)
                val anchorMonday = anchor.minusDays((anchor.dayOfWeek.isoDayNumber - 1).toLong())
                var week = 0L
                while (true) {
                    val monday = anchorMonday.plusDays(week)
                    for (day in weekdays) {
                        val date = monday.plusDays((day - 1).toLong())
                        // 第一周可能落在锚点之前，那些日期不是有效命中
                        if (date >= anchor) yield(date)
                    }
                    week += 7L * n
                }
            }
            MONTHLY -> {
                val days = monthDaysOrDefault(anchor)
                var month = 0
                while (true) {
                    val base = anchor.plus(month, DateTimeUnit.MONTH)
                    for (day in days) {
                        if (day <= base.lengthOfMonth()) yield(LocalDate(base.year, base.month.number, day))
                    }
                    month += n
                }
            }
            MONTHLY_WEEKDAY -> {
                val weekdays = weekdaysOrDefault(anchor)
                var month = 0
                while (true) {
                    val base = anchor.plus(month, DateTimeUnit.MONTH)
                    for (day in weekdays) {
                        val date = ordinalDateInMonth(base.year, base.month.number, day)
                        if (date != null && date >= anchor) yield(date)
                    }
                    month += n
                }
            }
            YEARLY -> {
                val monthsOfYear = monthsOrDefault(anchor)
                var year = 0
                while (true) {
                    val y = anchor.year + year
                    for (mo in monthsOfYear) {
                        val length = daysInMonth(y, mo)
                        if (anchor.day <= length) yield(LocalDate(y, mo, anchor.day))
                    }
                    year += n
                }
            }
        }
    }

    /** [MONTHLY_WEEKDAY] 里第 [ordinal] 个星期 [weekday] 的日期；该月没有这一天时返回 null。 */
    private fun ordinalDateInMonth(year: Int, month: Int, weekday: Int): LocalDate? {
        val length = daysInMonth(year, month)
        val first = LocalDate(year, month, 1)
        val firstWeekday = first.dayOfWeek.isoDayNumber
        val offset = (weekday - firstWeekday + 7) % 7
        val day = when (ordinal) {
            ORDINAL_LAST -> {
                val last = LocalDate(year, month, length)
                last.day - ((last.dayOfWeek.isoDayNumber - weekday + 7) % 7)
            }
            else -> 1 + offset + (ordinal.coerceIn(1, 3) - 1) * 7
        }
        return day.takeIf { it in 1..length }?.let { LocalDate(year, month, it) }
    }

    private fun daysInMonth(year: Int, month: Int): Int =
        LocalDate(year, month, 1).lengthOfMonth()

    private fun monthOrDefault(anchor: LocalDate): Int =
        month.takeIf { it in 1..12 } ?: anchor.month.number

    /** [YEARLY] 的月份集合：新字段优先，缺省时回落到老的单月 [month]，再回落到锚点月。 */
    private fun monthsOrDefault(anchor: LocalDate): List<Int> =
        months.filter { it in 1..12 }.distinct().sorted()
            .ifEmpty { listOf(monthOrDefault(anchor)) }

    private fun ordinalMatches(date: LocalDate): Boolean = when (ordinal) {
        ORDINAL_LAST -> date.day + 7 > date.lengthOfMonth()
        else -> (date.day + 6) / 7 == ordinal.coerceIn(1, 3)
    }

    companion object {
        const val DAILY = 1
        const val WEEKLY = 2
        const val MONTHLY = 3
        const val MONTHLY_WEEKDAY = 4
        const val YEARLY = 5

        /** 「最后一个星期几」；[AgendaRepeat.ordinal] 的哨兵值。 */
        const val ORDINAL_LAST = -1

        /** 每 N 的上限：再大也只是「几乎不重复」，但留一个能算的范围。 */
        const val MAX_INTERVAL = 99

        /** 结束重复的次数上限（含第一条）。 */
        const val MAX_COUNT = 99

        /** 周一…周日 → RRULE 的 BYDAY 记号。 */
        private val WEEKDAY_TOKENS = listOf("MO", "TU", "WE", "TH", "FR", "SA", "SU")

        private fun weekdayToken(dayOfWeek: Int): String = WEEKDAY_TOKENS[dayOfWeek - 1]

        private fun monthsBetween(from: LocalDate, to: LocalDate): Int =
            (to.year - from.year) * 12 + (to.month.number - from.month.number)
    }
}
