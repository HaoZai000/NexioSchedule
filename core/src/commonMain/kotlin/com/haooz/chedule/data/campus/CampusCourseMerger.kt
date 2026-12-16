package com.haooz.chedule.data.campus

import com.haooz.chedule.data.model.Course

/**
 * 通用课表合并：只替换「本功能包此前的同步课程」，手工课、其他课表/其他功能包的课程原样保留，
 * 用户在这些同步课上补的备注/自定义时间/颜色也带回新课程。
 */
object CampusCourseMerger {
    fun prefixFor(packId: String): String = "cp_${packId}_"

    fun merge(packId: String, existing: List<Course>, incoming: List<Course>): List<Course> {
        val prefix = prefixFor(packId)
        val oldById = existing.filter { it.id.startsWith(prefix) }.associateBy { it.id }
        val oldSlotIndex = existing.withIndex()
            .filter { it.value.id.startsWith(prefix) }
            .associate { it.value.slotKey() to it.value }
        val incomingIds = incoming.map { it.id }.toSet()
        val manual = existing.filter { !it.id.startsWith(prefix) }
        val synced = incoming.map { course ->
            val previous = oldById[course.id] ?: oldSlotIndex[course.slotKey()]
            if (previous == null) {
                course
            } else {
                course.copy(
                    colorRes = previous.colorRes,
                    isCustomTime = previous.isCustomTime,
                    customStartTime = previous.customStartTime,
                    customEndTime = previous.customEndTime,
                    note = previous.note,
                    weekNotes = previous.weekNotes,
                )
            }
        }
        val retained = existing.filter { it.id.startsWith(prefix) && it.id !in incomingIds }
        // 旧数据里 id 规则变了但时段相同的课程已被并入 synced，不再单独保留
        val syncedSlots = incoming.map { it.slotKey() }.toSet()
        return manual + synced + retained.filter { it.slotKey() !in syncedSlots }
    }

    private fun Course.slotKey(): String =
        listOf(name.trim(), dayOfWeek, startSection, endSection, startWeek, endWeek).joinToString("|")
}
