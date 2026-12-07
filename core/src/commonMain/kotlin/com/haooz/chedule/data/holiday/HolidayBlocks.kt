package com.haooz.chedule.data.holiday

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

// ── 节假日与调休 · 假期区间查询（放假提醒通知用）──────────────────────

/** 一段连续假期的概览：[startDate, endDate] 闭区间，[name] 取该段首日的假期名 */
data class HolidayBlock(
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
)

object HolidayBlocks {
    data class HolidayPeriod(
        val startDate: LocalDate,
        val endDate: LocalDate,
    )

    fun holidayPeriodsFromStoredEntries(
        entriesByYear: Map<Int, List<HolidayEntry>>,
    ): List<HolidayPeriod> = entriesByYear.flatMap { (storageYear, entries) ->
        entries.asSequence()
            .filter { it.type == HolidayEntry.TYPE_HOLIDAY }
            .mapNotNull { entry ->
                val start = runCatching { LocalDate.parse(entry.date) }.getOrNull()
                    ?: return@mapNotNull null
                val end = runCatching { LocalDate.parse(entry.endDate.ifBlank { entry.date }) }
                    .getOrNull() ?: return@mapNotNull null
                if (end < start || storageYear > end.year) return@mapNotNull null
                val firstEligibleDate = if (storageYear > start.year) {
                    LocalDate(storageYear, 1, 1)
                } else {
                    start
                }
                if (firstEligibleDate > end) null
                else HolidayPeriod(firstEligibleDate, end)
            }
            .toList()
    }

    /**
     * 目标日所在的那一段连续假期；目标日不是假期时返回 null。
     *
     * 相邻两段记录（如中秋 + 国庆）算同一段假期，中间只隔一个非假日也算同一段。
     */
    fun holidayBlockAt(
        entriesByYear: Map<Int, List<HolidayEntry>>,
        date: LocalDate,
    ): HolidayBlock? {
        val period = mergeHolidayPeriods(holidayPeriodsFromStoredEntries(entriesByYear))
            .firstOrNull { date >= it.startDate && date <= it.endDate }
            ?: return null
        val name = HolidayEntries.entriesForDate(entriesByYear, period.startDate)
            .firstOrNull { it.type == HolidayEntry.TYPE_HOLIDAY }?.name.orEmpty()
        return HolidayBlock(name = name, startDate = period.startDate, endDate = period.endDate)
    }

    private fun mergeHolidayPeriods(holidays: List<HolidayPeriod>): List<HolidayPeriod> {
        val merged = mutableListOf<HolidayPeriod>()
        holidays.filter { it.endDate >= it.startDate }
            .sortedBy { it.startDate }
            .forEach { holiday ->
                val previous = merged.lastOrNull()
                if (previous == null ||
                    previous.endDate.daysUntil(holiday.startDate).toLong() > 1L
                ) {
                    merged += holiday
                } else {
                    merged[merged.lastIndex] = previous.copy(
                        endDate = maxOf(previous.endDate, holiday.endDate)
                    )
                }
            }
        return merged
    }
}
