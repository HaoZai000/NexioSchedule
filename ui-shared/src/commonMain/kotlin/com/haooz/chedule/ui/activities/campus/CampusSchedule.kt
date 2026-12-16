package com.haooz.chedule.ui.activities.campus

import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.CampusTerm
import com.haooz.chedule.data.util.parseHmMinutes
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.ChromeStr
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

internal fun CampusTerm.label(): String = when (season) {
    CampusTerm.Season.SpringSummer -> CampusStr.academicTerm(year - 1, year, 2)
    CampusTerm.Season.AutumnWinter -> CampusStr.academicTerm(year, year + 1, 1)
}

internal data class CampusSection<T>(val term: CampusTerm, val isCurrent: Boolean, val records: List<T>) {
    val heading: String? get() = if (isCurrent) null else term.label()
}

/** 先展示本学期和后续安排，再从近到远回看历史。组内保留各功能自己的排序。 */
internal fun <T> campusSections(
    records: List<T>,
    today: LocalDate,
    dateOf: (T) -> LocalDate,
): List<CampusSection<T>> {
    val current = CampusTerm.of(today)
    val grouped = records.groupBy { CampusTerm.of(dateOf(it)) }
    val (history, upcoming) = grouped.keys.partition { it < current }
    return (upcoming.sorted() + history.sortedDescending()).map { term ->
        CampusSection(term, term == current, grouped.getValue(term))
    }
}

internal enum class ExamStatus { Ongoing, Upcoming, Ended }

internal data class ExamSlot(val item: AgendaItem, val date: LocalDate, val status: ExamStatus) {
    val timeRange: String get() = "${item.startTime}–${item.endTime}"

    fun dateLabel(today: LocalDate): String =
        ChromeStr.dayTitle(date.year, date.month.number, date.day, date.dayOfWeek.ordinal + 1, today.year)
}

internal fun examSchedule(items: List<AgendaItem>, today: LocalDate, minute: Int): List<ExamSlot> {
    val slots = items.mapNotNull { item ->
        if (item.exam == null) return@mapNotNull null
        val date = item.anchorDate() ?: return@mapNotNull null
        val start = parseHmMinutes(item.startTime) ?: return@mapNotNull null
        val end = parseHmMinutes(item.endTime) ?: return@mapNotNull null
        val status = when {
            date < today || (date == today && minute >= end) -> ExamStatus.Ended
            date > today || minute < start -> ExamStatus.Upcoming
            else -> ExamStatus.Ongoing
        }
        ExamSlot(item, date, status)
    }
    // 下一场离现在最近；已结束的考试则从最近一场往回查。
    val byStart = compareBy<ExamSlot>({ it.date }, { parseHmMinutes(it.item.startTime) })
    return slots.sortedWith(compareBy<ExamSlot> { it.status }.thenComparator { a, b ->
        if (a.status == ExamStatus.Ended) byStart.compare(b, a) else byStart.compare(a, b)
    })
}
