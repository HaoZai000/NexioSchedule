package com.haooz.chedule.data.storage

import com.haooz.chedule.data.backup.decodeStringList
import com.haooz.chedule.data.backup.encodeStringList
import com.haooz.chedule.data.db.Course as CourseRow
import com.haooz.chedule.data.db.NexioDatabase
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.platform.NexioLog

/** 课程行的 SQLite 实现：一次写一个事务；upsertCourse 会级联删子表，须先写课程再写周次。 */
class SqliteCourseRowStore(private val database: NexioDatabase) : CourseRowStore {

    private val q get() = database.scheduleQueries

    override fun load(scheduleId: String): List<Course> = loadInTx(scheduleId)

    override fun replaceAll(anchor: CourseRowAnchor, courses: List<Course>) {
        database.transactionWithResult {
            ensureAnchors(anchor)
            // 先清空再灌，避免上次失败留下半截行
            q.deleteCoursesOfSchedule(anchor.scheduleId)
            courses.forEach { writeCourse(anchor.scheduleId, it) }

            // 对拍不过就抛，事务整体回滚
            val readBack = loadInTx(anchor.scheduleId)
            if (!sameCourseContent(courses, readBack)) {
                val lost = courses.size - readBack.size
                error(
                    "课程行表自校验失败（schedule=${anchor.scheduleId}）：写入 ${courses.size} 门，" +
                        "读回 ${readBack.size} 门（差 $lost），已整体回滚"
                )
            }
        }
        NexioLog.w(TAG, "课程已整表写入：schedule=${anchor.scheduleId}，${courses.size} 门")
    }

    override fun writeDiff(anchor: CourseRowAnchor, previous: List<Course>, next: List<Course>) {
        val diff = diffCourses(previous, next)
        if (diff.deleted.isEmpty() && diff.updated.isEmpty()) return

        database.transactionWithResult {
            ensureAnchors(anchor)
            diff.deleted.forEach { q.deleteCourse(it) }
            diff.updated.forEach { writeCourse(anchor.scheduleId, it) }
        }
    }

    override fun appendChecked(scheduleId: String, previous: List<Course>, additions: List<Course>) {
        database.transactionWithResult {
            check(q.selectScheduleBinding(scheduleId).executeAsOneOrNull() != null)
            check(loadInTx(scheduleId) == previous)
            for (course in additions) {
                check(course.scheduleId == scheduleId)
                check(q.importCourseOwner(course.id).executeAsOneOrNull() == null)
                writeCourse(scheduleId, course)
            }
            val actual = loadInTx(scheduleId)
            check(actual.size == previous.size + additions.size)
            check(actual.associateBy { it.id } == (previous + additions).associateBy { it.id })
        }
    }

    override fun renameSchedule(oldId: String, newId: String) {
        // 同名等于 REPLACE 自己：课程被级联删光，课表永久变空
        if (oldId == newId) return
        database.transactionWithResult {
            // 先建新锚点（外键要指向它），再搬课程，最后删旧锚点
            q.copyScheduleRow(newId, newId, oldId)
            q.moveCoursesToSchedule(newId, oldId)
            q.deleteSchedule(oldId)
        }
    }

    override fun deleteSchedule(scheduleId: String) {
        // course 由 CASCADE 跟着删
        q.deleteSchedule(scheduleId)
    }

    override fun bindingOf(scheduleId: String): Long? =
        runCatching { q.selectScheduleBinding(scheduleId).executeAsOneOrNull() }.getOrNull()

    override fun setBinding(anchor: CourseRowAnchor) {
        database.transactionWithResult {
            ensureAnchors(anchor)
            q.updateScheduleBinding(anchor.timeConfigId, anchor.scheduleId)
        }
    }

    override fun bindings(): Map<String, Long> =
        q.selectAllScheduleBindings().executeAsList().associate { it.id to it.time_config_id }

    override fun settingsOf(scheduleId: String): ScheduleRowSettings? =
        runCatching {
            q.selectScheduleSettings(scheduleId).executeAsOneOrNull()?.let {
                ScheduleRowSettings(
                    currentWeek = it.current_week.toInt(),
                    totalWeeks = it.total_weeks.toInt(),
                    classStart = it.class_start,
                )
            }
        }.getOrNull()

    override fun writeSettings(
        scheduleId: String,
        currentWeek: Int?,
        totalWeeks: Int?,
        classStart: String?,
    ) {
        q.updateScheduleSettings(
            currentWeek = currentWeek?.toLong(),
            totalWeeks = totalWeeks?.toLong(),
            classStart = classStart,
            id = scheduleId,
        )
    }

    override fun timeConfigs(): List<StoredTimeConfig> =
        q.selectAllTimeConfigs().executeAsList().map {
            StoredTimeConfig(id = it.id, name = it.name, payload = it.payload)
        }

    override fun upsertTimeConfig(row: StoredTimeConfig) {
        database.transactionWithResult {
            q.updateTimeConfigRow(name = row.name, payload = row.payload, id = row.id)
            q.insertTimeConfigRow(id = row.id, name = row.name, payload = row.payload)
        }
    }

    override fun deleteTimeConfigRow(id: Long) {
        q.deleteTimeConfig(id)
    }

    // ── 显示开关 ──────────────────────────────────────────────────────────────

    override fun displaySettingsOf(scheduleId: String): ScheduleDisplaySettings? =
        runCatching {
            q.selectScheduleDisplaySettings(scheduleId).executeAsOneOrNull()?.let {
                ScheduleDisplaySettings(
                    smartWeekend = it.smart_weekend != 0L,
                    showNonCurrentWeek = it.show_non_current_week != 0L,
                )
            }
        }.getOrNull()

    override fun writeSmartWeekend(scheduleId: String, smart: Boolean) {
        q.updateSmartWeekend(if (smart) 1L else 0L, scheduleId)
    }

    override fun writeShowNonCurrentWeek(scheduleId: String, show: Boolean) {
        q.updateShowNonCurrentWeek(if (show) 1L else 0L, scheduleId)
    }

    // ── 教学周重组规则 ────────────────────────────────────────────────────────

    override fun teachingWeekReorganizationsOf(scheduleId: String): String? =
        runCatching { q.selectTeachingWeekReorganizations(scheduleId).executeAsOneOrNull() }.getOrNull()

    override fun writeTeachingWeekReorganizations(scheduleId: String, payload: String) {
        q.upsertTeachingWeekReorganizations(scheduleId, payload)
    }

    // ── 文件夹 ────────────────────────────────────────────────────────────────

    override fun folders(): List<StoredFolder> =
        q.selectAllFolders().executeAsList().map {
            StoredFolder(
                id = it.id,
                name = it.name,
                schedules = runCatching { decodeStringList(it.payload) }.getOrDefault(emptyList()),
                sortOrder = it.sort_order.toInt(),
            )
        }

    override fun upsertFolder(row: StoredFolder) {
        val payload = encodeStringList(row.schedules)
        database.transactionWithResult {
            q.updateFolderRow(
                name = row.name,
                payload = payload,
                sortOrder = row.sortOrder.toLong(),
                id = row.id,
            )
            q.insertFolderRow(
                id = row.id,
                name = row.name,
                payload = payload,
                sortOrder = row.sortOrder.toLong(),
            )
        }
    }

    override fun deleteFolder(id: String) {
        q.deleteFolder(id)
    }

    override fun invalidateAll() {
        database.transactionWithResult {
            q.deleteAllCourses()
            q.deleteAllSchedules()
            // 课表删完才能删文件夹：folder_id 是 SET NULL，顺序反了会白跑一遍
            q.deleteAllTeachingWeekReorganizations()
            q.deleteAllFolders()
            q.deleteAllTimeConfigs()
        }
    }

    // ── 内部 ──────────────────────────────────────────────────────────────────

    /**
     * 读一个课表的全部课程（含周次 / 周备注）。
     *
     * 事务内外都可用：读的是当前连接快照，[replaceAll] 的自校验依赖这一点。
     */
    private fun loadInTx(scheduleId: String): List<Course> {
        val courses = q.selectCoursesOf(scheduleId).executeAsList()
        // 空表省掉两次查询：没有课程时这是首屏路径
        if (courses.isEmpty()) return emptyList()
        val weeks = q.selectWeeksOfSchedule(scheduleId).executeAsList()
            .groupBy({ it.course_id }, { it.week.toInt() })
        val notes = q.selectWeekNotesOfSchedule(scheduleId).executeAsList()
            .groupBy({ it.course_id }, { it.week.toInt() to it.note })
        return courses.map { row ->
            row.toCourse(
                weeks = weeks[row.id].orEmpty(),
                weekNotes = notes[row.id].orEmpty().toMap(),
            )
        }
    }

    /** 补齐外键目标行。两者都是 INSERT OR IGNORE，可重复调用。 */
    private fun ensureAnchors(anchor: CourseRowAnchor) {
        q.ensureTimeConfigRow(
            id = anchor.timeConfigId,
            name = anchor.timeConfigName,
            payload = anchor.timeConfigPayload,
        )
        q.ensureScheduleRow(
            id = anchor.scheduleId,
            name = anchor.scheduleId,
            time_config_id = anchor.timeConfigId,
            sort_order = anchor.sortOrder.toLong(),
            current_week = anchor.currentWeek.toLong(),
            total_weeks = anchor.totalWeeks.toLong(),
            class_start = anchor.classStart,
        )
    }

    /** 写一门课 + 它的周次 / 周备注。顺序见类注释。 */
    private fun writeCourse(scheduleId: String, course: Course) {
        q.upsertCourse(
            id = course.id,
            // 归属只认调用方给的课表：课程自带的 scheduleId 可能属于别的课表，
            // 跟着写会 REPLACE 掉对面同 id 的行
            schedule_id = scheduleId,
            name = course.name,
            classroom = course.classroom,
            teacher = course.teacher,
            day_of_week = course.dayOfWeek.toLong(),
            start_section = course.startSection.toLong(),
            end_section = course.endSection.toLong(),
            start_week = course.startWeek.toLong(),
            end_week = course.endWeek.toLong(),
            week_type = course.weekType.toLong(),
            color_res = course.colorRes,
            note = course.note,
            last_modified = course.lastModified,
            is_custom_time = if (course.isCustomTime) 1L else 0L,
            custom_start_time = course.customStartTime,
            custom_end_time = course.customEndTime,
        )
        // REPLACE 已级联删掉子表，这里重新写
        course.selectedWeeks.distinct().forEach { q.insertWeek(course.id, it.toLong()) }
        course.weekNotes.forEach { (week, note) -> q.insertWeekNote(course.id, week.toLong(), note) }
    }

    private fun CourseRow.toCourse(weeks: List<Int>, weekNotes: Map<Int, String>): Course = Course(
        id = id,
        name = name,
        classroom = classroom,
        teacher = teacher,
        dayOfWeek = day_of_week.toInt(),
        startSection = start_section.toInt(),
        endSection = end_section.toInt(),
        startWeek = start_week.toInt(),
        endWeek = end_week.toInt(),
        weekType = week_type.toInt(),
        colorRes = color_res,
        selectedWeeks = weeks,
        scheduleId = schedule_id,
        lastModified = last_modified,
        isCustomTime = is_custom_time != 0L,
        customStartTime = custom_start_time,
        customEndTime = custom_end_time,
        note = note,
        weekNotes = weekNotes,
    )

    private companion object {
        const val TAG = "SqliteCourseRowStore"
    }
}
