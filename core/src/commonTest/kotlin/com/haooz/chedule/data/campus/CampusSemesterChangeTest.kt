package com.haooz.chedule.data.campus

import com.haooz.chedule.data.model.Course
import kotlin.test.Test
import kotlin.test.assertEquals

class CampusSemesterChangeTest {
    private fun courses(vararg names: String) = names.mapIndexed { index, name ->
        Course("cp_test_$index", name, "", "", 1, 1, 2, 1, 16, Course.WEEK_TYPE_ALL, 0L)
    }

    private val old = courses("A", "B", "C", "D")
    private val fresh = courses("A", "E", "F", "G")

    @Test
    fun comparableTermsTakePriorityOverCourseChanges() {
        fun compare(term: String, next: List<Course>) = campusSemesterChange(
            "2026-2027学年第一学期", null, CampusTimetableSyncResult(next.size, 16, term), old, next,
        )
        assertEquals(CampusSemesterChange.SAME, compare("2026-2027-1", fresh))
        assertEquals(CampusSemesterChange.NEXT, compare("2026-2027-2", old))
        assertEquals(CampusSemesterChange.OLDER, compare("2025-2026-2", fresh))
    }

    @Test
    fun oldInstallUsesStoredStartAndIgnoresSmallDateCorrections() {
        fun compare(date: String) = campusSemesterChange(
            "", "2026/09/01", CampusTimetableSyncResult(4, 16, "current", date), old, old,
        )
        assertEquals(CampusSemesterChange.SAME, compare("20260908"))
        assertEquals(CampusSemesterChange.NEXT, compare("2027-02-22"))
        assertEquals(CampusSemesterChange.OLDER, compare("2026-02-22"))
    }

    @Test
    fun fallbackRequiresLargeTurnoverAcrossDistinctSubjects() {
        fun compare(next: List<Course>, skipped: Int = 0) = campusSemesterChange(
            "", null, CampusTimetableSyncResult(next.size, 16, "current", skippedRows = skipped), old, next,
        )
        assertEquals(CampusSemesterChange.NEXT, compare(fresh))
        assertEquals(CampusSemesterChange.SAME, compare(fresh, skipped = 1))
        assertEquals(CampusSemesterChange.SAME, compare(courses("E", "E", "E", "F")))
        assertEquals(CampusSemesterChange.SAME, compare(courses("A", "B", "F", "G")))
        assertEquals(CampusSemesterChange.SAME, compare(old.map { it.copy(dayOfWeek = 5, classroom = "New") }))
    }
}
