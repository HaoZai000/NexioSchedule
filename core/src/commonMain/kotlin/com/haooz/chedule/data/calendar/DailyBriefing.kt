package com.haooz.chedule.data.calendar

import com.haooz.chedule.data.holiday.HolidayEntry
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.number

/** 今日落在某个假期区间内的展示信息；dayIndex 从 1 起。 */
data class BriefingHolidayToday(
    val name: String,
    val dayIndex: Int,
    val totalDays: Int,
)

data class BriefingUpcomingHoliday(
    val name: String,
    val daysAway: Int,
)

data class DailyBriefing(
    val date: LocalDate,
    val lunar: LunarDate?,
    val solarTermToday: SolarTerm?,
    val nextSolarTerm: SolarTermOccurrence?,
    val holidayToday: BriefingHolidayToday?,
    val workswapToday: Boolean,
    val nextHoliday: BriefingUpcomingHoliday?,
    /** 距离下一个公历元旦；今天是元旦时为 0。 */
    val daysToNewYear: Int,
    val lunarNewYearDate: LocalDate?,
    /** 距离下一个农历正月初一（含当天）；超出农历表范围时为 null。 */
    val daysToLunarNewYear: Int?,
)

/** 把日期、节假日表折算成今日页一行简报所需的纯数据。 */
object DailyBriefingResolver {

    /**
     * @param holidays 全年份的扁平日历条目（用于向前找下一个假期）
     * @param todayEntries 已按存储优先级（自定义优先、当年 > 上一年 > 更早年份）排好序的当日条目；
     *                     不传时退回 [holidays]（测试与简单调用场景）。
     */
    fun resolve(
        date: LocalDate,
        holidays: List<HolidayEntry>,
        todayEntries: List<HolidayEntry> = holidays,
    ): DailyBriefing {
        val today = date.toString()
        val matching = todayEntries.filter { it.matches(today) }
        val holidayEntry = matching.firstOrNull { it.type == HolidayEntry.TYPE_HOLIDAY }
        val holidayToday = holidayEntry?.let { entry ->
            val start = parseDate(entry.date)
            val end = parseDate(entry.endDate.ifBlank { entry.date })
            val dayIndex = start?.let { it.daysUntil(date) + 1 }?.coerceAtLeast(1) ?: 1
            val totalDays = if (start != null && end != null && end >= start) start.daysUntil(end) + 1 else 1
            BriefingHolidayToday(entry.name, dayIndex, totalDays)
        }

        // 下一个假期看区间起点；自定义条目优先的排序交给调用方，这里只取最近的起点。
        val nextHoliday = holidays.asSequence()
            .filter { it.type == HolidayEntry.TYPE_HOLIDAY }
            .mapNotNull { entry -> parseDate(entry.date)?.let { entry to it } }
            .filter { (_, start) -> start > date }
            .minByOrNull { it.second }
            ?.let { (entry, start) -> BriefingUpcomingHoliday(entry.name, date.daysUntil(start)) }

        val newYear = if (date.month.number == 1 && date.day == 1) date else LocalDate(date.year + 1, 1, 1)
        val daysToNewYear = date.daysUntil(newYear)

        val lunarNewYearDate = ChineseCalendar.lunarNewYearOnOrAfter(date)
        val daysToLunarNewYear = lunarNewYearDate?.let { date.daysUntil(it) }

        return DailyBriefing(
            date = date,
            lunar = ChineseCalendar.toLunar(date),
            solarTermToday = ChineseCalendar.solarTermOn(date),
            nextSolarTerm = ChineseCalendar.nextSolarTermAfter(date),
            holidayToday = holidayToday,
            workswapToday = matching.any { it.type == HolidayEntry.TYPE_WORKSWAP },
            nextHoliday = nextHoliday,
            daysToNewYear = daysToNewYear,
            lunarNewYearDate = lunarNewYearDate,
            daysToLunarNewYear = daysToLunarNewYear,
        )
    }

    private fun parseDate(text: String): LocalDate? =
        runCatching { LocalDate.parse(text) }.getOrNull()
}