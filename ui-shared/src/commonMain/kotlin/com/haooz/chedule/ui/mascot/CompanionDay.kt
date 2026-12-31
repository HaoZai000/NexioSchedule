package com.haooz.chedule.ui.mascot

import androidx.compose.runtime.*
import com.haooz.chedule.data.calendar.DailyBriefing
import com.haooz.chedule.data.calendar.DailyBriefingResolver
import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.model.CourseTimeResolver
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.repo.DayScheduleResolver
import com.haooz.chedule.i18n.L10n
import com.haooz.chedule.i18n.MascotStr
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

internal data class Lesson(val name: String, val start: Int, val end: Int)
internal data class CompanionDay(
    val lessons: List<Lesson>,
    val calendar: DailyBriefing,
    val complete: Boolean,
) {
    val ranges = lessons.map { it.start to it.end }
}

@Composable
internal fun rememberCompanionDay(date: LocalDate, revision: Int, times: Map<Int, String>? = null): CompanionDay? {
    val holidays by HolidayManager.dataRevision.collectAsState()
    var data by remember(date, revision, times, holidays) { mutableStateOf<CompanionDay?>(null) }
    LaunchedEffect(date, revision, times, holidays) {
        data = withContext(ioDispatcher) {
            val repo = CourseRepository()
            val entries = HolidayManager.loadAllByYear()
            val calendar = DailyBriefingResolver.resolve(date, entries.values.flatten(), HolidayManager.entriesForDate(entries, date))
            val day = DayScheduleResolver.resolveDaySchedule(date, repo, entries)
            val periods = times ?: repo.getEffectiveTimeConfig().calculateSectionTimes()
            val courses = if (day.isHolidayDate && !day.isHolidayEndCourseExclusionActive) emptyList() else day.courses
            val lessons = courses.mapNotNull { course ->
                val (start, end) = CourseTimeResolver.minuteRange(course, periods) ?: return@mapNotNull null
                Lesson(course.name, start, end)
            }
            CompanionDay(lessons, calendar, courses.size == lessons.size)
        }
    }
    return data
}

internal fun timeLabel(minute: Int): String =
    (minute / 60 % 24).toString().padStart(2, '0') + ":" + (minute % 60).toString().padStart(2, '0')

internal class DayFact(val template: L10n, private vararg val args: Any) {
    fun text() = template(*args)
}

/** 仅在主动聊天时求值。课程时段有缺失时不能断定首末节、空课或空档。 */
internal fun CompanionDay.facts(now: LocalDateTime): List<DayFact> = buildList {
    val minute = now.hour * 60 + now.minute
    if (complete && lessons.isNotEmpty()) {
        val next = lessons.filter { it.start > minute }.minByOrNull { it.start }
        val currentEnd = lessons.filter { minute in it.start until it.end }.maxOfOrNull { it.end }
        val finish = lessons.maxOf { it.end }
        if (currentEnd != null) {
            if (next == null) add(DayFact(MascotStr.last, timeLabel(currentEnd)))
            if (currentEnd - minute in 1..30) add(DayFact(MascotStr.endsIn, currentEnd - minute))
        }
        if (next != null) {
            if (next.name.isNotBlank()) add(DayFact(MascotStr.next, next.name.take(28).dropLastWhile { it.isHighSurrogate() }, timeLabel(next.start)))
            if (currentEnd == null) {
                val wait = next.start - minute
                if (wait in 1..90) add(DayFact(if (wait <= 10) MascotStr.soon else MascotStr.gap, wait))
                if (next.start == lessons.minOf { it.start }) add(DayFact(MascotStr.firstAt, timeLabel(next.start)))
            } else if (next.start - currentEnd in 5..90) {
                add(DayFact(MascotStr.between, next.start - currentEnd))
            }
            add(DayFact(MascotStr.finishAt, timeLabel(finish)))
        } else if (currentEnd == null) add(DayFact(MascotStr.done))
    }
    val holiday = calendar.holidayToday
    if (holiday != null) add(DayFact(MascotStr.festivalHi, holiday.name))
    else if (complete && lessons.isEmpty()) add(DayFact(MascotStr.free))
    calendar.nextHoliday?.takeIf { it.daysAway in 1..7 }?.let {
        add(DayFact(MascotStr.holidaySoon, it.daysAway, it.name))
    }
}

@Composable
internal fun rememberFriendDays(date: LocalDate): Int {
    val today = date.toEpochDays()
    val store = MascotPrefs.store
    val first = remember { store.getLong("first_day", today) }
    LaunchedEffect(Unit) { if (!store.contains("first_day")) store.edit { putLong("first_day", first) } }
    return (today - first + 1).coerceAtLeast(1).toInt()
}
