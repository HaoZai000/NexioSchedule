package com.haooz.chedule.data.repo

import com.haooz.chedule.data.model.TimeConfig
import com.haooz.chedule.data.storage.CourseRowAnchor
import com.haooz.chedule.data.storage.CourseRowStore
import com.haooz.chedule.data.storage.KeyValueStore
import com.haooz.chedule.data.storage.ScheduleFolder
import com.haooz.chedule.data.storage.ScheduleRowSettings

/** 协作者眼中的仓库：只决定「做什么、按什么顺序」；键名、缓存失效与变更通知仍在 [CourseRepository]。 */
internal interface RepoHost {

    /** 当前实现的键值存储。**不要**在这里取 `AppStorage.store(...)`：那会拿到可能已换代的实例。 */
    val prefs: KeyValueStore

    /** 课程行表；宿主没接线时为 null（桌面早期形态与部分测试）。 */
    fun rowStore(): CourseRowStore?

    // ── 课表身份 ──────────────────────────────────────────────────────────────

    fun getScheduleNames(): List<String>

    fun saveScheduleNames(names: List<String>)

    fun getCurrentScheduleId(): String

    /** `schedule_{名}_`。全库只有这一处拼接规则。 */
    fun getScheduleKeyPrefix(scheduleId: String): String

    fun getScheduleFolders(): List<ScheduleFolder>

    // ── 课表级设置（`schedule` 行的三个字段）──────────────────────────────────

    fun rowSettingsOf(scheduleId: String): ScheduleRowSettings?

    fun writeRowSettings(
        scheduleId: String,
        currentWeek: Int? = null,
        totalWeeks: Int? = null,
        classStart: String? = null,
    ): Boolean

    fun teachingWeekReorganizationsRawOf(scheduleId: String): String?

    fun writeTeachingWeekReorganizationsRaw(scheduleId: String, raw: String): Boolean

    fun setSmartWeekendFor(scheduleId: String, smart: Boolean)

    fun setShowNonCurrentWeekFor(scheduleId: String, show: Boolean)

    // ── 课程 ──────────────────────────────────────────────────────────────────

    /** 写课程行前必须先就位的外键目标。 */
    fun courseRowAnchor(scheduleId: String): CourseRowAnchor

    // ── 作息 ──────────────────────────────────────────────────────────────────

    /** 该课表绑定的配置；未绑定返回 null（不要用 `getScheduleTimeConfigId` 判断，它会回退）。 */
    fun boundTimeConfigIdOrNull(scheduleId: String): Long?

    /** 未绑定课表的兜底种子：第一个作息配置。 */
    fun firstTimeConfigIdOrZero(): Long

    fun getTimeConfig(id: Long): TimeConfig

    fun addTimeConfig(config: TimeConfig): Long

    fun setScheduleTimeConfigId(scheduleId: String, timeConfigId: Long)

    // ── 缓存与通知 ────────────────────────────────────────────────────────────

    fun invalidateAllCaches()

    fun dispatchCourseChanged(action: String, courseId: String)

    fun migrateIntoDefaultFolder()
}
