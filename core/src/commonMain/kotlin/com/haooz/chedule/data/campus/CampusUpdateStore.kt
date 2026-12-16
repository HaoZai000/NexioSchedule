package com.haooz.chedule.data.campus

import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.storage.AppStorage
import kotlin.time.Clock

/** 校园课表自动更新设置与上次更新结果。 */
data class CampusUpdateState(
    val intervalHours: Int = 24,
    val targetScheduleId: String = "",
    val lastUpdatedAt: Long = 0L,
    val lastAdded: Int = 0,
    val lastRemoved: Int = 0,
    val lastChanged: Int = 0,
    val lastTotal: Int = 0,
)

data class CampusCourseDiff(
    val added: Int,
    val removed: Int,
    val changed: Int,
    val total: Int,
)

object CampusUpdateStore {
    private const val PREFS_NAME = "campus_update"
    private const val KEY_INTERVAL = "interval_hours"
    private const val KEY_TARGET_SCHEDULE = "target_schedule_id"
    private const val KEY_LAST_AT = "last_updated_at"
    private const val KEY_ADDED = "last_added"
    private const val KEY_REMOVED = "last_removed"
    private const val KEY_CHANGED = "last_changed"
    private const val KEY_TOTAL = "last_total"

    /** 自动更新间隔选项（小时）；0 表示仅手动更新。 */
    val intervalOptions = listOf(0, 6, 12, 24, 72, 168)

    fun load(): CampusUpdateState {
        val prefs = AppStorage.store(PREFS_NAME)
        return CampusUpdateState(
            intervalHours = prefs.getInt(KEY_INTERVAL, 24),
            targetScheduleId = prefs.getString(KEY_TARGET_SCHEDULE, ""),
            lastUpdatedAt = prefs.getLong(KEY_LAST_AT, 0L),
            lastAdded = prefs.getInt(KEY_ADDED, 0),
            lastRemoved = prefs.getInt(KEY_REMOVED, 0),
            lastChanged = prefs.getInt(KEY_CHANGED, 0),
            lastTotal = prefs.getInt(KEY_TOTAL, 0),
        )
    }

    fun setIntervalHours(hours: Int) {
        val safe = hours.coerceAtLeast(0)
        AppStorage.store(PREFS_NAME).edit { putInt(KEY_INTERVAL, safe) }
    }

    fun setTargetSchedule(scheduleId: String) {
        AppStorage.store(PREFS_NAME).edit { putString(KEY_TARGET_SCHEDULE, scheduleId) }
    }

    fun markUpdated(diff: CampusCourseDiff, now: Long = Clock.System.now().toEpochMilliseconds()) {
        AppStorage.store(PREFS_NAME).edit {
            putLong(KEY_LAST_AT, now)
            putInt(KEY_ADDED, diff.added)
            putInt(KEY_REMOVED, diff.removed)
            putInt(KEY_CHANGED, diff.changed)
            putInt(KEY_TOTAL, diff.total)
        }
    }

    fun needsUpdate(
        state: CampusUpdateState = load(),
        now: Long = Clock.System.now().toEpochMilliseconds(),
    ): Boolean {
        if (state.intervalHours <= 0) return false
        if (state.lastUpdatedAt <= 0L) return true
        return now - state.lastUpdatedAt >= state.intervalHours * 60L * 60L * 1000L
    }

    fun nextUpdateAt(state: CampusUpdateState): Long? {
        if (state.intervalHours <= 0 || state.lastUpdatedAt <= 0L) return null
        return state.lastUpdatedAt + state.intervalHours * 60L * 60L * 1000L
    }

    fun diff(old: List<Course>, new: List<Course>): CampusCourseDiff {
        val oldFull = old.groupingBy(::fullKey).eachCount()
        val newFull = new.groupingBy(::fullKey).eachCount()
        val added = newFull.entries.sumOf { (key, count) ->
            (count - (oldFull[key] ?: 0)).coerceAtLeast(0)
        }
        val removed = oldFull.entries.sumOf { (key, count) ->
            (count - (newFull[key] ?: 0)).coerceAtLeast(0)
        }
        val oldByBase = old.groupBy(::baseKey)
        val newByBase = new.groupBy(::baseKey)
        val changed = newByBase.entries.count { (base, newList) ->
            val oldList = oldByBase[base] ?: return@count false
            oldList.map(::detailKey).sorted() != newList.map(::detailKey).sorted()
        }
        return CampusCourseDiff(added = added, removed = removed, changed = changed, total = new.size)
    }

    private fun baseKey(course: Course): String =
        "${course.name}|${course.dayOfWeek}|${course.startSection}|${course.endSection}"

    private fun detailKey(course: Course): String =
        "${course.teacher}|${course.classroom}|${course.weekType}|${course.startWeek}|${course.endWeek}|" +
            "${course.selectedWeeks.joinToString(",")}|${course.isCustomTime}|${course.customStartTime}|${course.customEndTime}"

    private fun fullKey(course: Course): String = "${baseKey(course)}|${detailKey(course)}"
}
