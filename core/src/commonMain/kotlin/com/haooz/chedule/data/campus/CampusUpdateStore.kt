package com.haooz.chedule.data.campus

import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.KeyValueStore
import kotlin.time.Clock

/** 校园课表自动更新设置与上次更新结果。 */
data class CampusUpdateState(
    val intervalHours: Int = 0,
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
    private const val KEY_BOUND_SOURCE = "bound_source"
    private const val KEY_BOUND_TARGET = "bound_target"
    private const val KEY_BOUND_TERM = "bound_term"
    private const val KEY_BOUND_START = "bound_start"
    private const val KEY_SYNCED_SCHEDULES = "synced_schedules"

    /** 自动更新间隔选项（小时）；0 表示仅手动更新。 */
    val intervalOptions = listOf(0, 6, 12, 24, 72, 168)

    private fun settings() = CampusPackRepository.shared.activeDebug?.local?.updates ?: AppStorage.store(PREFS_NAME)

    fun savedIntervalHours() = AppStorage.store(PREFS_NAME).getInt(KEY_INTERVAL, 0)

    fun load(): CampusUpdateState {
        val prefs = settings()
        return CampusUpdateState(
            intervalHours = prefs.getInt(KEY_INTERVAL, 0),
            targetScheduleId = prefs.getString(KEY_TARGET_SCHEDULE, ""),
            lastUpdatedAt = prefs.getLong(KEY_LAST_AT, 0L),
            lastAdded = prefs.getInt(KEY_ADDED, 0),
            lastRemoved = prefs.getInt(KEY_REMOVED, 0),
            lastChanged = prefs.getInt(KEY_CHANGED, 0),
            lastTotal = prefs.getInt(KEY_TOTAL, 0),
        )
    }

    fun setIntervalHours(hours: Int) {
        if (CampusPackRepository.shared.activeDebug != null) return
        val safe = hours.coerceAtLeast(0)
        settings().edit { putInt(KEY_INTERVAL, safe) }
    }

    fun setTargetSchedule(scheduleId: String) {
        settings().edit { putString(KEY_TARGET_SCHEDULE, scheduleId) }
    }

    /** 该课表是否已经同步过：首次同步覆盖整张课表，之后只更新同步课程并保留手工内容。 */
    fun hasSynced(scheduleId: String): Boolean {
        if (scheduleId.isBlank()) return false
        return syncedSchedules(settings()).contains(scheduleId)
    }

    fun isBoundTo(source: String, target: String): Boolean {
        val prefs = settings()
        return target.isNotBlank() && source.isNotBlank() && target in syncedSchedules(prefs) &&
            prefs.getString(KEY_BOUND_SOURCE, "") == source && prefs.getString(KEY_BOUND_TARGET, "") == target
    }

    internal fun boundTerm(): String = settings().getString(KEY_BOUND_TERM, "")
    internal fun boundStart(): String = settings().getString(KEY_BOUND_START, "")

    internal fun markUpdated(
        account: CampusAccount,
        diff: CampusCourseDiff,
        scheduleId: String,
        term: String,
        start: String?,
        now: Long = Clock.System.now().toEpochMilliseconds(),
    ) {
        val prefs = account.local?.updates ?: AppStorage.store(PREFS_NAME)
        prefs.edit {
            putLong(KEY_LAST_AT, now)
            putInt(KEY_ADDED, diff.added)
            putInt(KEY_REMOVED, diff.removed)
            putInt(KEY_CHANGED, diff.changed)
            putInt(KEY_TOTAL, diff.total)
            putString(KEY_TARGET_SCHEDULE, scheduleId)
            putString(KEY_BOUND_SOURCE, account.source)
            putString(KEY_BOUND_TARGET, scheduleId)
            putString(KEY_BOUND_TERM, term)
            putString(KEY_BOUND_START, start.orEmpty())
            putString(KEY_SYNCED_SCHEDULES, (syncedSchedules(prefs) + scheduleId).joinToString("\n"))
        }
    }

    private fun syncedSchedules(prefs: KeyValueStore): Set<String> {
        val raw = prefs.getString(KEY_SYNCED_SCHEDULES, "")
        return raw.split('\n').filter { it.isNotBlank() }.toSet()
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

/**
 * 课表合并：只替换「本功能包此前的同步课程」，手工课、其他功能包的课程原样保留，
 * 用户在这些同步课上补的备注/自定义时间/颜色也带回新课程。首次同步不经过合并，直接覆盖。
 */
object CampusCourseMerger {
    fun prefixFor(packId: String): String = "cp_${packId}_"

    fun owns(id: String, packId: String): Boolean =
        id.substringBeforeLast('_', "") == "cp_$packId" && id.substringAfterLast('_').isNotEmpty()

    fun merge(packId: String, existing: List<Course>, incoming: List<Course>, targetScheduleId: String? = null): List<Course> {
        val oldSynced = existing.filter { owns(it.id, packId) }
        val oldById = oldSynced.associateBy { it.id }
        val oldSlotIndex = oldSynced.groupBy { it.slotKey() }
        val manual = existing.filter { !owns(it.id, packId) }
        // 同名课程共用一色：旧数据同名颜色一致才当作用户改过的颜色保留；
        // 旧版按课程代码分色让同名出现多色时，回落到本次按课程名算出的颜色。
        val preservedNameColors = oldSynced.groupBy { it.name }.mapNotNull { (name, list) ->
            list.map { it.colorRes }.distinct().singleOrNull()?.let { name to it }
        }.toMap()
        val synced = incoming.map { raw ->
            // 课程 id 是全库主键，跨表写入必须隔离；旧版未按课表分配的 id 沿用原值。
            val course = if (targetScheduleId == null || raw.id in oldById) raw
            else raw.copy(id = prefixFor(packId) + md5Hex("$targetScheduleId|" + raw.id).take(16))
            val previous = oldById[course.id] ?: oldSlotIndex[course.slotKey()]?.singleOrNull()
            val colorRes = preservedNameColors[course.name] ?: course.colorRes
            if (previous == null) {
                course.copy(colorRes = colorRes)
            } else {
                course.copy(
                    colorRes = colorRes,
                    isCustomTime = previous.isCustomTime,
                    customStartTime = previous.customStartTime,
                    customEndTime = previous.customEndTime,
                    note = previous.note,
                    weekNotes = previous.weekNotes,
                )
            }
        }
        return manual + synced
    }

    private fun Course.slotKey(): String =
        listOf(name.trim(), dayOfWeek, startSection, endSection, startWeek, endWeek,
            customStartTime.orEmpty(), customEndTime.orEmpty()).joinToString("|")
}
