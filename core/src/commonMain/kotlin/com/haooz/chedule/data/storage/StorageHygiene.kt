package com.haooz.chedule.data.storage

import com.haooz.chedule.data.platform.NexioLog

/**
 * 1.6.7 及更早的「课表级作息」键后缀。
 *
 * 作息搬进 `time_config` 表之后就没人读了，但旧版本会一直把它们留在库里：
 * 每张课表十来个键，删过几次课表就是上百个 —— `prefs.all()` 每次全量复制，
 * 备份导出、节假日加载、迁移都要走一遍。这是「越升级越卡」的主要来源之一。
 *
 * ⚠ `active_routine` 不在里面：`syncRoutineAfterDateChange` 还在读写它。
 */
internal val LEGACY_DEAD_KEY_SUFFIXES = setOf(
    "morning_start", "morning_start_min",
    "afternoon_start", "afternoon_start_min",
    "evening_start", "evening_start_min",
    "morning_sections", "afternoon_sections", "evening_sections",
    "class_duration", "short_break", "section_times",
    "long_break_enabled",
    "long_break_morning", "long_break_morning_section",
    "long_break_afternoon", "long_break_afternoon_section",
    "long_break_evening", "long_break_evening_section",
    "quick_time_enabled",
    "today_show_wallpaper",
)

/**
 * 版本升级后的数据体检：**只留标准数据**，清掉历史残留。
 *
 * 起因是「越升级越卡」：历次改版留下的死键、已删课表的残留键、孤儿作息、
 * 孤儿课程行、meta 里的导入标记，没人清就一直躺着。清一次是幂等的，
 * 判据不足时（课表名单读不出来）整轮跳过 —— 这份名单是「什么该留」的唯一依据。
 *
 * 白名单原则：**只删「确定不属于任何现存课表」的东西**。课程、作息、文件夹、
 * 用户设置一律不碰，宁可留着脏数据也不误删。
 */
internal class StorageHygiene(
    private val prefs: KeyValueStore,
    private val rows: CourseRowStore?,
    private val scheduleNames: () -> List<String>,
    private val scheduleKeyPrefix: (String) -> String,
) {

    data class Report(
        val droppedPrefKeys: Int,
        val droppedMetaKeys: Int,
        val droppedSchedules: Int,
        val droppedRows: Map<String, Int>,
    ) {
        val isEmpty: Boolean
            get() = droppedPrefKeys == 0 && droppedMetaKeys == 0 &&
                droppedSchedules == 0 && droppedRows.values.all { it == 0 }

        override fun toString(): String = buildString {
            append("pref=$droppedPrefKeys meta=$droppedMetaKeys schedule=$droppedSchedules")
            val rowsText = droppedRows.filterValues { it > 0 }
            if (rowsText.isNotEmpty()) append(" rows=$rowsText")
        }
    }

    fun run(): Report {
        val names = scheduleNames().filter { it.isNotBlank() }
        // 课表名单读不出来时整轮不动手：它是「什么该留」的唯一依据，
        // 空名单会让下面的差集把所有东西判成孤儿。
        if (names.isEmpty()) {
            NexioLog.w(TAG, "升级体检跳过：课表名单为空，判据不足")
            return Report(0, 0, 0, emptyMap())
        }
        val prefixes = names.map { scheduleKeyPrefix(it) }.toSet()
        val liveConfigIds = parseConfigIds(prefs.getString(KEY_TIME_CONFIG_IDS, ""))

        val droppedPrefs = prunePrefKeys(names, prefixes, liveConfigIds)
        val droppedMeta = pruneMeta(names)
        val droppedSchedules = pruneSchedules(names)
        val droppedRows = purgeOrphanRows()

        return Report(droppedPrefs, droppedMeta, droppedSchedules, droppedRows)
    }

    // ── prefs ─────────────────────────────────────────────────────────────────

    /**
     * 死键清理。判定顺序有讲究：
     *
     * 1. `schedule_time_config_{名}` 必须先于 `schedule_` 前缀判断，否则现存课表的绑定会被当成
     *    「不属于任何课表的残留」删掉 —— 那张表就没作息了；
     * 2. 死键后缀要先于 `schedule_` 前缀判断，否则**现存课表**身上的 1.6.7 作息键会被前缀放过，
     *    而它们才是数量最多、最该清的那批。
     */
    private fun prunePrefKeys(names: List<String>, prefixes: Set<String>, liveConfigIds: Set<Long>): Int {
        val snapshot = prefs.all()
        val removable = snapshot.keys.filter { key ->
            when {
                key in GLOBAL_KEYS -> false
                // 坏 JSON 留档：只用于人工排查，跟着版本一起清
                key == KEY_CORRUPT_COURSES -> true
                key.startsWith(SCHEDULE_TIME_CONFIG_PREFIX) ->
                    key.removePrefix(SCHEDULE_TIME_CONFIG_PREFIX) !in names
                LEGACY_DEAD_KEY_SUFFIXES.any { key.endsWith("_$it") } -> true
                key.startsWith(SCHEDULE_KEY_PREFIX) -> prefixes.none { key.startsWith(it) }
                key.startsWith(TIME_CONFIG_PREFIX) -> {
                    val id = key.removePrefix(TIME_CONFIG_PREFIX).toLongOrNull()
                    id != null && id !in liveConfigIds
                }
                else -> false
            }
        }
        if (removable.isEmpty()) return 0
        prefs.edit { removable.forEach { remove(it) } }
        return removable.size
    }

    // ── 行表 ──────────────────────────────────────────────────────────────────

    /** `courses_imported:{课表}` 指向已经不存在的课表时，标记本身就是脏数据。 */
    private fun pruneMeta(names: List<String>): Int {
        val store = rows ?: return 0
        val keys = runCatching { store.metaKeys() }.getOrNull() ?: return 0
        val removable = keys.filter { key ->
            key.startsWith(META_IMPORTED_PREFIX) &&
                key.removePrefix(META_IMPORTED_PREFIX) !in names
        }
        removable.forEach { runCatching { store.deleteMetaKey(it) } }
        return removable.size
    }

    /** 课表已从 `schedule_names` 里删掉，但行还在（课程由外键级联）。 */
    private fun pruneSchedules(names: List<String>): Int {
        val store = rows ?: return 0
        val rowIds = runCatching { store.allScheduleIds() }.getOrNull() ?: return 0
        if (rowIds.isEmpty()) return 0
        val orphanIds = rowIds.filter { it !in names }
        // 全是孤儿 = 名单和表对不上（名单可能是坏的），判据可疑，不动手
        if (orphanIds.isEmpty() || orphanIds.size == rowIds.size) return 0
        orphanIds.forEach { runCatching { store.deleteSchedule(it) } }
        return orphanIds.size
    }

    private fun purgeOrphanRows(): Map<String, Int> {
        val store = rows ?: return emptyMap()
        return runCatching { store.purgeOrphanRows() }
            .onFailure { NexioLog.w(TAG, "升级体检：孤儿行清理失败（已跳过）", it) }
            .getOrDefault(emptyMap())
    }

    /** `time_config_ids` 有逗号分隔 / JSON 数组两种历史写法。 */
    private fun parseConfigIds(raw: String): Set<Long> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptySet()
        return if (trimmed.startsWith("[")) {
            runCatching { com.haooz.chedule.data.backup.decodeLongList(trimmed) }
                .getOrDefault(emptyList())
                .toSet()
        } else {
            trimmed.split(",").mapNotNull { it.trim().toLongOrNull() }.toSet()
        }
    }

    private companion object {
        const val TAG = "StorageHygiene"

        const val SCHEDULE_KEY_PREFIX = "schedule_"
        const val SCHEDULE_TIME_CONFIG_PREFIX = "schedule_time_config_"
        const val TIME_CONFIG_PREFIX = "time_config_"
        const val KEY_TIME_CONFIG_IDS = "time_config_ids"
        const val KEY_CORRUPT_COURSES = "courses_corrupt"
        const val META_IMPORTED_PREFIX = "courses_imported:"

        /**
         * 全局键，不是「某张课表的残留」。`schedule_names/schedule_folders` 也以
         * `schedule_` 开头，不排除会被前缀判断整条删掉 —— 那是把用户所有课表从目录里抹掉。
         */
        val GLOBAL_KEYS = setOf(
            "schedule_names",
            "schedule_folders",
            "schedule_folder_map",
            "current_schedule_id",
            "current_time_config_id",
            "time_config_ids",
            "default_folder_migrated",
        )
    }
}
