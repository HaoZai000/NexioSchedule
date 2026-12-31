package com.haooz.chedule.data.campus

import com.haooz.chedule.data.model.CampusTerm
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.util.todayLocalDate
import kotlinx.datetime.daysUntil

internal enum class CampusSemesterChange { SAME, NEXT, OLDER }

/** 比较同一账号已绑定的课表。旧版没有保存学期标识，只能参考开学日和同步课程。 */
internal fun campusSemesterChange(
    previousTerm: String,
    previousStart: String?,
    result: CampusTimetableSyncResult,
    previous: List<Course>,
    incoming: List<Course>,
): CampusSemesterChange {
    val before = CampusTerm.parse(previousTerm)
    val after = CampusTerm.parse(result.term)
    if (before != null && after != null) {
        return when {
            after > before -> CampusSemesterChange.NEXT
            after < before -> CampusSemesterChange.OLDER
            else -> CampusSemesterChange.SAME
        }
    }
    val oldDate = CourseRepository.parseFlexibleDate(previousStart)
    val newDate = CourseRepository.parseFlexibleDate(result.startDate)
    if (oldDate != null && newDate != null) {
        // 学校修正开学日通常只差几天，整学期移动才拆表。
        val days = oldDate.daysUntil(newDate)
        if (days >= 90) return CampusSemesterChange.NEXT
        if (days <= -90) return CampusSemesterChange.OLDER
        return CampusSemesterChange.SAME
    }
    if (previousTerm.isNotBlank() && result.term.isNotBlank() && !previousTerm.equals(result.term, ignoreCase = true)) {
        return CampusSemesterChange.NEXT
    }

    // 部分包只返回固定占位符。按不同科目计数，避免调课、分班和周次拆分放大变化。
    if (result.skippedRows > 0) return CampusSemesterChange.SAME
    fun names(courses: List<Course>) = courses.mapTo(mutableSetOf()) { it.name.trim().lowercase() }
    val old = names(previous)
    val new = names(incoming)
    val smaller = minOf(old.size, new.size)
    return if (smaller >= 3 && old.intersect(new).size * 4 <= smaller) CampusSemesterChange.NEXT
    else CampusSemesterChange.SAME
}

internal fun newSemesterName(result: CampusTimetableSyncResult, existing: List<String>): String {
    val term = CampusTerm.parse(result.term)
        ?: CampusTerm.of(CourseRepository.parseFlexibleDate(result.startDate) ?: todayLocalDate())
    val base = "${term.startYear}-${term.startYear + 1}-${term.number}"
    if (base !in existing) return base
    return generateSequence(2) { it + 1 }.map { "$base ($it)" }.first { it !in existing }
}
