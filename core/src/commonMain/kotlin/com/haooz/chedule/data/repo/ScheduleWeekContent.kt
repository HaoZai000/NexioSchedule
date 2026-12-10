package com.haooz.chedule.data.repo

import com.haooz.chedule.data.holiday.TeachingWeekReorganizationRule
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.TeachingWeekReorganization
import com.haooz.chedule.data.util.plusDays
import kotlinx.datetime.LocalDate

/**
 * 学期内「有内容」的周次：课程实际生效的周 + 日程按日期落到的教学周。
 *
 * 顶栏 / 小组件用它判断某周是否放假：只有首尾两端的空档才是假期（开学前、结课后），
 * 学期中间偶尔整周没课仍照常显示「第 N 周」。
 */
object ScheduleWeekContent {

    fun weeksWithContent(
        totalWeeks: Int,
        courses: List<Course>,
        agendaItems: List<AgendaItem>,
        semesterStartDate: LocalDate,
        rules: List<TeachingWeekReorganizationRule> = emptyList(),
    ): Set<Int> {
        if (totalWeeks < 1) return emptySet()
        val weeks = mutableSetOf<Int>()
        for (week in 1..totalWeeks) {
            if (courses.any { it.isActiveInWeek(week) }) weeks.add(week)
        }
        val semesterEnd = semesterStartDate.plusDays(totalWeeks.toLong() * 7 - 1)
        agendaItems.forEach { item ->
            if (item.repeat == null) {
                val date = runCatching { LocalDate.parse(item.date) }.getOrNull() ?: return@forEach
                val week = TeachingWeekReorganization.mapDate(semesterStartDate, date, rules).week
                if (week in 1..totalWeeks.toLong()) weeks.add(week.toInt())
                return@forEach
            }
            // 重复日程可能一路铺到学期外，判假只认学期内：扫一遍学期天数（≤ 周数 × 7）
            var date = semesterStartDate
            while (date <= semesterEnd) {
                if (item.occursOn(date)) {
                    val week = TeachingWeekReorganization.mapDate(semesterStartDate, date, rules).week
                    if (week in 1..totalWeeks.toLong()) weeks.add(week.toInt())
                }
                date = date.plusDays(1)
            }
        }
        return weeks
    }

    /** 便捷入口：按当前课表的课程、日程、开学日与总周数计算。 */
    fun weeksWithContent(repository: CourseRepository): Set<Int> {
        val totalWeeks = repository.getTotalWeeks()
        val semesterStartDate = runCatching {
            LocalDate.parse(repository.getClassStartTime().replace("/", "-"))
        }.getOrNull() ?: return emptySet()
        return weeksWithContent(
            totalWeeks = totalWeeks,
            courses = repository.getAllCourses(),
            agendaItems = AgendaRepository().getAll(),
            semesterStartDate = semesterStartDate,
            rules = repository.getTeachingWeekReorganizations(),
        )
    }

    /**
     * 周次是否属于假期：只看**首尾两端**的空档。
     * 超出总周数、或排在第一个有内容周之前、排在最后一个有内容周之后 → 放假；
     */
    fun isHoliday(week: Int, totalWeeks: Int, weeksWithContent: Set<Int>): Boolean {
        if (week < 1) return false
        // 学期没配置或课表全空：没有可参照的首尾边界，不判假
        if (totalWeeks < 1 || weeksWithContent.isEmpty()) return false
        if (week > totalWeeks) return true
        val first = weeksWithContent.min()
        val last = weeksWithContent.max()
        return week < first || week > last
    }
}
