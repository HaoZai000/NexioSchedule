package com.haooz.chedule.data.caldav

import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.KeyValueEditor
import com.haooz.chedule.data.util.parseHmMinutes
import com.haooz.chedule.data.util.plusDays
import com.haooz.chedule.data.util.weeksBetween
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

const val CALDAV_COURSE_ID_PREFIX = "cdav_"

data class CalDavMapResult(
    val courses: List<Course> = emptyList(),
    /** 合并/成组前的单次日程条数（写入的课程里包含的）。 */
    val occurrenceCount: Int = 0,
    /** 落在目标学期周次范围之外被忽略的日程条数（仅统计已成功解析时间的）。 */
    val ignoredOutOfRange: Int = 0,
)

/**
 * 单次日程 → 课程。
 * 时间→节次：按用户要求**零容差精确匹配**（开始分钟 == 某节次开始、结束分钟 == 某节次结束且节序不倒挂），
 * 任何对不上（含跨午夜、非整分钟、节次间隙）都建自定义时间课，保留原始钟点。
 */
fun mapOccurrencesToCourses(
    occurrences: List<CalDavOccurrence>,
    semesterMonday: LocalDate,
    totalWeeks: Int,
    sectionTimes: Map<Int, String>,
    /**
     * 是否把 UID 作为分组键的一部分。CalDAV 默认按 UID 区分同时间同名的不同系列；
     * ICS 文件导入传 false —— 导出时每个周次都是独立 UID 的 VEVENT，必须按
     * 课程名/时间/教室/教师合并成一门课并汇总周次。
     */
    groupByUid: Boolean = true,
): CalDavMapResult {
    val sections = parseSectionRanges(sectionTimes)
    val startSectionByMinute = HashMap<Int, Int>()
    val endSectionByMinute = HashMap<Int, Int>()
    for ((section, range) in sections) {
        startSectionByMinute.putIfAbsent(range.first, section)
        endSectionByMinute.putIfAbsent(range.second, section)
    }

    val groups = LinkedHashMap<GroupKey, WeekBucket>()
    var ignored = 0
    for (occ in occurrences) {
        val occMonday = mondayOf(occ.date)
        val week = weeksBetween(semesterMonday, occMonday) + 1
        if (week < 1 || week > totalWeeks) {
            ignored++
            continue
        }
        val startSection: Int
        val endSection: Int
        val isCustomTime: Boolean
        val customStart: String?
        val customEnd: String?
        val matchedStart = startSectionByMinute[occ.startMinute]
        val matchedEnd = endSectionByMinute[occ.endMinute]
        if (matchedStart != null && matchedEnd != null && matchedStart <= matchedEnd) {
            startSection = matchedStart
            endSection = matchedEnd
            isCustomTime = false
            customStart = null
            customEnd = null
        } else {
            startSection = 0
            endSection = 0
            isCustomTime = true
            customStart = formatMinutesOfDay(occ.startMinute)
            customEnd = formatMinutesOfDay(occ.endMinute)
        }
        val dayOfWeek = occ.date.dayOfWeek.isoDayNumber
        val key = GroupKey(
            uid = if (groupByUid) occ.uid else "",
            summary = occ.summary,
            classroom = occ.classroom,
            teacher = occ.teacher,
            dayOfWeek = dayOfWeek,
            startSection = startSection,
            endSection = endSection,
            isCustomTime = isCustomTime,
            customStart = customStart,
            customEnd = customEnd,
        )
        val bucket = groups.getOrPut(key) { WeekBucket(key) }
        bucket.weeks.add(week)
        bucket.occurrences++
    }

    val usedIds = HashSet<String>()
    val courses = ArrayList<Course>(groups.size)
    var occurrenceCount = 0
    for ((_, bucket) in groups) {
        val key = bucket.key
        val weeks = bucket.weeks.sorted()
        val baseId = CALDAV_COURSE_ID_PREFIX + fnv1a64Hex(
            listOf(
                key.uid, key.summary, key.dayOfWeek.toString(),
                key.startSection.toString(), key.endSection.toString(),
                key.customStart.orEmpty(), key.customEnd.orEmpty(),
                key.classroom, key.teacher,
            ).joinToString("|"),
        )
        var id = baseId
        var suffix = 2
        while (!usedIds.add(id)) {
            id = "${baseId}_$suffix"
            suffix++
        }
        occurrenceCount += bucket.occurrences
        courses.add(
            Course(
                id = id,
                name = key.summary,
                classroom = key.classroom,
                teacher = key.teacher,
                dayOfWeek = key.dayOfWeek,
                startSection = key.startSection,
                endSection = key.endSection,
                startWeek = weeks.first(),
                endWeek = weeks.last(),
                weekType = Course.WEEK_TYPE_ALL,
                colorRes = colorForName(key.summary),
                selectedWeeks = weeks,
                isCustomTime = key.isCustomTime,
                customStartTime = key.customStart,
                customEndTime = key.customEnd,
            ),
        )
    }
    return CalDavMapResult(courses = courses, occurrenceCount = occurrenceCount, ignoredOutOfRange = ignored)
}

private data class GroupKey(
    val uid: String,
    val summary: String,
    val classroom: String,
    val teacher: String,
    val dayOfWeek: Int,
    val startSection: Int,
    val endSection: Int,
    val isCustomTime: Boolean,
    val customStart: String?,
    val customEnd: String?,
)

private class WeekBucket(val key: GroupKey) {
    val weeks = LinkedHashSet<Int>()
    var occurrences = 0
}

private fun formatMinutesOfDay(totalMinutes: Int): String {
    val normalized = ((totalMinutes % 1440) + 1440) % 1440
    val h = normalized / 60
    val m = normalized % 60
    return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
}

/** "HH:mm-HH:mm" → section to (startMinute, endMinute)；坏数据忽略。 */
fun parseSectionRanges(sectionTimes: Map<Int, String>): Map<Int, Pair<Int, Int>> = buildMap {
    for ((section, raw) in sectionTimes) {
        val parts = raw.split('-')
        if (parts.size != 2) continue
        val start = parseHmMinutes(parts[0]) ?: continue
        val end = parseHmMinutes(parts[1]) ?: continue
        if (end > start) put(section, start to end)
    }
}

private fun colorForName(name: String): Long {
    val palette = Course.courseColors
    val index = (fnv1a64(name) ushr 1).mod(palette.size.toLong()).toInt()
    return palette[index]
}

fun fnv1a64(text: String): Long {
    var hash = -0x340d631b7bdddcdbL // 0xcbf29ce484222325
    for (byte in text.encodeToByteArray()) {
        hash = hash xor (byte.toLong() and 0xFF)
        hash *= 0x100000001b3L
    }
    return hash
}

fun fnv1a64Hex(text: String): String = fnv1a64(text).toULong().toString(16).padStart(16, '0')

/**
 * CalDAV 导入合并：只替换 `cdav_` 前缀课程，手工课与其他来源（教务/功能包/分享）课程原样保留；
 * 同一 ID 的旧课带回用户改过的颜色、备注（周备注）。时间/教室/教师以服务器为准。
 */
object CalDavCourseMerger {
    fun merge(existing: List<Course>, incoming: List<Course>): List<Course> {
        val oldById = existing.filter { it.id.startsWith(CALDAV_COURSE_ID_PREFIX) }.associateBy { it.id }
        val oldBySlot = existing.filter { it.id.startsWith(CALDAV_COURSE_ID_PREFIX) }
            .associateBy { slotKeyOf(it) }
        val manual = existing.filter { !it.id.startsWith(CALDAV_COURSE_ID_PREFIX) }
        val managed = incoming.map { course ->
            val previous = oldById[course.id] ?: oldBySlot[slotKeyOf(course)]
            if (previous == null) {
                course
            } else {
                course.copy(
                    colorRes = previous.colorRes,
                    note = previous.note,
                    weekNotes = previous.weekNotes,
                )
            }
        }
        return manual + managed
    }

    private fun slotKeyOf(course: Course): String = listOf(
        course.name.trim(), course.dayOfWeek, course.startSection, course.endSection,
        course.isCustomTime, course.customStartTime.orEmpty(), course.customEndTime.orEmpty(),
        course.classroom.trim(), course.teacher.trim(),
        course.startWeek, course.endWeek,
    ).joinToString("|")
}


/**
 * ICS 文件导入结果（与 CalDAV 共用解析 / 重复展开 / 零容差节次映射 / 同课合并）：
 * - 时间→节次：起止分钟必须与目标课表某节次完全相等，否则建自定义时间课；
 * - 同一门课（同名/同星期/同时间/同教室/同教师）跨周次合并成一门课并记录 selectedWeeks；
 * - [semesterMonday]/[totalWeeks] 为空时按最早一节日程反推开学日与总周数（与 CalDAV 空课表一致），
 *   传入时沿用目标课表已有学期口径（与 CalDAV 覆盖已有课表一致）。
 */
data class IcsImportPlan(
    val courses: List<Course>,
    val semesterMonday: LocalDate,
    val totalWeeks: Int,
    val occurrenceCount: Int,
    val ignoredOutOfRange: Int,
    val skippedAllDay: Int,
    val skippedCancelled: Int,
    val skippedUnsupported: Int,
    val skippedInvalid: Int,
    val truncated: Boolean = false,
)

/** 解析 ICS 文本并生成导入计划；没有可导入的定时日程（或全部无效）时返回 null。 */
fun buildIcsImportPlan(
    icsText: String,
    sectionTimes: Map<Int, String>,
    semesterMonday: LocalDate? = null,
    totalWeeks: Int? = null,
): IcsImportPlan? {
    val rawEvents = parseIcsEvents(icsText)
    if (rawEvents.isEmpty()) return null
    val events = rawEvents

    val hasExistingSemester = semesterMonday != null && totalWeeks != null
    val windowStart: LocalDate
    val windowEnd: LocalDate
    if (hasExistingSemester) {
        windowStart = semesterMonday!!
        val weeks = totalWeeks!!.coerceIn(1, CourseRepository.MAX_TOTAL_WEEKS)
        windowEnd = windowStart.plusDays(weeks * 7L - 1)
    } else {
        val dates = events.mapNotNull { event ->
            event.dtStart?.takeIf { !it.isDateOnly }?.local?.date
        }
        if (dates.isEmpty()) return null
        val earliestMonday = mondayOf(dates.min())
        val latestDate = dates.max()
        windowStart = earliestMonday
        val horizon = earliestMonday.plusDays(CourseRepository.MAX_TOTAL_WEEKS * 7L - 1)
        windowEnd = if (latestDate > horizon) latestDate else horizon
    }

    val expansion = expandIcsEvents(events, windowStart, windowEnd)
    if (expansion.occurrences.isEmpty()) return null

    val semester: LocalDate
    val weeks: Int
    if (hasExistingSemester) {
        semester = windowStart
        weeks = totalWeeks!!.coerceIn(1, CourseRepository.MAX_TOTAL_WEEKS)
    } else {
        semester = mondayOf(expansion.occurrences.minOf { it.date })
        val latest = expansion.occurrences.maxOf { it.date }
        weeks = (weeksBetween(semester, mondayOf(latest)) + 1)
            .coerceIn(1, CourseRepository.MAX_TOTAL_WEEKS)
    }

    val mapped = mapOccurrencesToCourses(
        occurrences = expansion.occurrences,
        semesterMonday = semester,
        totalWeeks = weeks,
        sectionTimes = sectionTimes,
        groupByUid = false,
    )
    if (mapped.courses.isEmpty()) return null
    return IcsImportPlan(
        courses = mapped.courses,
        semesterMonday = semester,
        totalWeeks = weeks,
        occurrenceCount = mapped.occurrenceCount,
        ignoredOutOfRange = mapped.ignoredOutOfRange,
        skippedAllDay = expansion.skippedAllDay,
        skippedCancelled = expansion.skippedCancelled,
        skippedUnsupported = expansion.skippedUnsupported,
        skippedInvalid = expansion.skippedInvalid,
        truncated = expansion.truncated,
    )
}

// ── CalDavImportStore: 导入状态本地存储 ──

/** CalDAV 导入设置与上次导入结果（本地存储，与 WebDAV 备份同样只存本机）。 */
data class CalDavImportState(
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val calendarHref: String = "",
    val calendarName: String = "",
    val targetScheduleId: String = "",
    /** 0 = 关闭定时导入；否则为小时数（见 [CalDavImportStore.intervalOptions]）。 */
    val intervalHours: Int = 0,
    val lastImportAt: Long = 0L,
    val lastAttemptAt: Long = 0L,
    /** [CalDavErrorKind] 名称；空串表示上次成功。 */
    val lastErrorKind: String = "",
    val lastErrorDetail: String = "",
    val lastAdded: Int = 0,
    val lastUpdated: Int = 0,
    val lastRemoved: Int = 0,
    val lastTotal: Int = 0,
)

object CalDavImportStore {
    private const val PREFS_NAME = "caldav_import"
    private const val KEY_SERVER = "server_url"
    private const val KEY_USERNAME = "username"
    private const val KEY_PASSWORD = "password"
    private const val KEY_CALENDAR_HREF = "calendar_href"
    private const val KEY_CALENDAR_NAME = "calendar_name"
    private const val KEY_TARGET_SCHEDULE = "target_schedule_id"
    private const val KEY_INTERVAL = "interval_hours"
    private const val KEY_LAST_IMPORT_AT = "last_import_at"
    private const val KEY_LAST_ATTEMPT_AT = "last_attempt_at"
    private const val KEY_LAST_ERROR_KIND = "last_error_kind"
    private const val KEY_LAST_ERROR_DETAIL = "last_error_detail"
    private const val KEY_ADDED = "last_added"
    private const val KEY_UPDATED = "last_updated"
    private const val KEY_REMOVED = "last_removed"
    private const val KEY_TOTAL = "last_total"

    /** 定时导入间隔选项（小时）。关 = 0，不常驻任何后台任务。 */
    val intervalOptions = listOf(6, 12, 24, 72, 168)

    /** 失败冷却：避免每次切回前台都去撞同一个坏服务器/错密码。 */
    const val FAILURE_COOLDOWN_MS = 10L * 60L * 1000L

    fun load(): CalDavImportState {
        val prefs = AppStorage.store(PREFS_NAME)
        return CalDavImportState(
            serverUrl = prefs.getString(KEY_SERVER, ""),
            username = prefs.getString(KEY_USERNAME, ""),
            password = prefs.getString(KEY_PASSWORD, ""),
            calendarHref = prefs.getString(KEY_CALENDAR_HREF, ""),
            calendarName = prefs.getString(KEY_CALENDAR_NAME, ""),
            targetScheduleId = prefs.getString(KEY_TARGET_SCHEDULE, ""),
            intervalHours = prefs.getInt(KEY_INTERVAL, 0),
            lastImportAt = prefs.getLong(KEY_LAST_IMPORT_AT, 0L),
            lastAttemptAt = prefs.getLong(KEY_LAST_ATTEMPT_AT, 0L),
            lastErrorKind = prefs.getString(KEY_LAST_ERROR_KIND, ""),
            lastErrorDetail = prefs.getString(KEY_LAST_ERROR_DETAIL, ""),
            lastAdded = prefs.getInt(KEY_ADDED, 0),
            lastUpdated = prefs.getInt(KEY_UPDATED, 0),
            lastRemoved = prefs.getInt(KEY_REMOVED, 0),
            lastTotal = prefs.getInt(KEY_TOTAL, 0),
        )
    }

    fun setServerUrl(value: String) = editString(KEY_SERVER, value.trim(), clearFailure = true)

    fun setUsername(value: String) = editString(KEY_USERNAME, value.trim(), clearFailure = true)

    fun setPassword(value: String) = editString(KEY_PASSWORD, value, clearFailure = true)

    fun setCalendar(href: String, name: String) {
        val prefs = AppStorage.store(PREFS_NAME)
        if (prefs.getString(KEY_CALENDAR_HREF, "") == href && prefs.getString(KEY_CALENDAR_NAME, "") == name) return
        prefs.edit {
            putString(KEY_CALENDAR_HREF, href)
            putString(KEY_CALENDAR_NAME, name)
            clearFailure()
        }
    }

    fun setTargetSchedule(scheduleId: String) = editString(KEY_TARGET_SCHEDULE, scheduleId)

    fun setIntervalHours(hours: Int) {
        val safe = if (hours <= 0) 0 else hours
        AppStorage.store(PREFS_NAME).edit { putInt(KEY_INTERVAL, safe) }
    }

    fun isConfiguredForImport(state: CalDavImportState): Boolean =
        state.serverUrl.isNotBlank() && state.username.isNotBlank() && state.calendarHref.isNotBlank()

    fun markImported(
        added: Int,
        updated: Int,
        removed: Int,
        total: Int,
        now: Long,
    ) {
        AppStorage.store(PREFS_NAME).edit {
            putLong(KEY_LAST_IMPORT_AT, now)
            putLong(KEY_LAST_ATTEMPT_AT, now)
            putString(KEY_LAST_ERROR_KIND, "")
            putString(KEY_LAST_ERROR_DETAIL, "")
            putInt(KEY_ADDED, added)
            putInt(KEY_UPDATED, updated)
            putInt(KEY_REMOVED, removed)
            putInt(KEY_TOTAL, total)
        }
    }

    fun markFailed(kind: String, detail: String, now: Long) {
        AppStorage.store(PREFS_NAME).edit {
            putLong(KEY_LAST_ATTEMPT_AT, now)
            putString(KEY_LAST_ERROR_KIND, kind)
            putString(KEY_LAST_ERROR_DETAIL, detail.take(200))
        }
    }

    fun needsImport(
        state: CalDavImportState = load(),
        now: Long,
    ): Boolean {
        if (state.intervalHours <= 0) return false
        if (!isConfiguredForImport(state)) return false
        if (state.lastImportAt <= 0L) return true
        val elapsed = now - state.lastImportAt
        // 用户把系统时钟往回调过：不要把下次导入无限推迟，直接按到期处理。
        if (elapsed < 0L) return true
        return elapsed >= state.intervalHours * 60L * 60L * 1000L
    }

    fun inFailureCooldown(
        state: CalDavImportState = load(),
        now: Long,
    ): Boolean {
        if (state.lastErrorKind.isEmpty()) return false
        if (state.lastAttemptAt <= 0L) return false
        val elapsed = now - state.lastAttemptAt
        if (elapsed < 0L) return false
        return elapsed < FAILURE_COOLDOWN_MS
    }

    fun nextImportAt(state: CalDavImportState): Long? {
        if (state.intervalHours <= 0) return null
        if (state.lastImportAt <= 0L) return null
        return state.lastImportAt + state.intervalHours * 60L * 60L * 1000L
    }

    private fun editString(key: String, value: String, clearFailure: Boolean = false) {
        val prefs = AppStorage.store(PREFS_NAME)
        if (prefs.getString(key, "") == value) return
        prefs.edit {
            putString(key, value)
            if (clearFailure) clearFailure()
        }
    }

    /** 修改服务器/账号/密码/日历后清掉上次失败冷却，让新配置可以立刻重试。 */
    private fun KeyValueEditor.clearFailure() {
        putLong(KEY_LAST_ATTEMPT_AT, 0L)
        putString(KEY_LAST_ERROR_KIND, "")
        putString(KEY_LAST_ERROR_DETAIL, "")
    }
}

// ── ICS 文件导入入口 ──

/**
 * 解析并校验 ICS 文本 → 可导入数据 Map（`ics_text` 为原始文本）。
 *
 * 没有可导入的定时日程（空文件、只有全天事件、已全部取消等）时返回失败，
 * 与 CalDAV 导入的「没有可导入的日程」判定一致。
 */
fun parseIcsFile(
    text: String,
    emptyMessage: String = "未找到课程事件",
): Triple<Boolean, String, Map<String, Any>?> {
    return try {
        val plan = buildIcsImportPlan(text, sectionTimes = emptyMap())
        if (plan == null || plan.courses.isEmpty()) {
            Triple(false, emptyMessage, null)
        } else {
            Triple(
                true,
                "成功",
                mapOf(
                    "schedule_name" to "ICS导入课表",
                    "ics_text" to text,
                    "settings" to emptyMap<String, Any>(),
                ),
            )
        }
    } catch (e: Exception) {
        Triple(false, "ICS解析失败: ${e.message}", null)
    }
}
