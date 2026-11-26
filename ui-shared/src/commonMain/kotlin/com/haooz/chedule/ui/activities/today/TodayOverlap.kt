package com.haooz.chedule.ui.activities.today

import com.haooz.chedule.data.model.Course
import com.haooz.chedule.ui.activities.classschedule.courseMinuteRange

/** 今日页一门课的真实时间区间（自定义时间优先，其次节次表）。 */
internal data class TimedCourse(
    val course: Course,
    val startMinute: Int,
    val endMinute: Int,
)

/** 解析出时间区间的课，按开始 / 结束时间、id 排序；解析不出时间的课不参与重叠判定。 */
internal fun timedCourses(
    courses: List<Course>,
    sectionTimes: Map<Int, String>,
): List<TimedCourse> = courses.mapNotNull { course ->
    courseMinuteRange(course, sectionTimes)?.let { (start, end) ->
        TimedCourse(course, start, end)
    }
}.sortedWith(
    compareBy<TimedCourse> { it.startMinute }
        .thenBy { it.endMinute }
        .thenBy { it.course.id }
)

/**
 * 把已按开始时间排序的课切成「重叠链」：链内相邻两门时间相交，链间互不相交。
 *
 * 只有真正的相交才算冲突，首尾相接不算。今日页的冲突分组与时间轴分栏共用这一份口径。
 */
internal fun overlapChains(sorted: List<TimedCourse>): List<List<TimedCourse>> {
    if (sorted.isEmpty()) return emptyList()
    val chains = ArrayList<List<TimedCourse>>()
    var chain = mutableListOf<TimedCourse>()
    var chainEnd = -1
    sorted.forEach { item ->
        if (chain.isEmpty() || item.startMinute < chainEnd) {
            chain += item
            if (item.endMinute > chainEnd) chainEnd = item.endMinute
        } else {
            chains += chain
            chain = mutableListOf(item)
            chainEnd = item.endMinute
        }
    }
    chains += chain
    return chains
}
