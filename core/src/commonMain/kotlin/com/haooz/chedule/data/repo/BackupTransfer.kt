package com.haooz.chedule.data.repo

import com.haooz.chedule.data.backup.AGENDA_ITEMS_KEY
import com.haooz.chedule.data.backup.decodeCourses
import com.haooz.chedule.data.backup.decodeScheduleFolders
import com.haooz.chedule.data.backup.decodeStringList
import com.haooz.chedule.data.backup.encodeAgendaItems
import com.haooz.chedule.data.backup.encodeCourses
import com.haooz.chedule.data.backup.encodeScheduleFolders
import com.haooz.chedule.data.backup.encodeStringList
import com.haooz.chedule.data.backup.encodeTimeConfig
import com.haooz.chedule.data.backup.ensureEmptyScheduleCourseEntries
import com.haooz.chedule.data.backup.isAgendaItemsTextValid
import com.haooz.chedule.data.backup.normalizeBackupData
import com.haooz.chedule.data.backup.normalizeFullScheduleBackup
import com.haooz.chedule.data.backup.parseLongIdList
import com.haooz.chedule.data.backup.parseLegacyTimeConfigSnapshot
import com.haooz.chedule.data.backup.parseTimeConfigSnapshotOrNull
import com.haooz.chedule.data.backup.shouldPreserveRestoredFolderMembership
import com.haooz.chedule.data.backup.validateSingleScheduleCourseData
import com.haooz.chedule.data.backup.weekNotes
import com.haooz.chedule.data.backup.withValidatedFullScheduleBackup
import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.holiday.TeachingWeekReorganizationRule
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.TeachingWeekReorganization
import com.haooz.chedule.data.model.TimeConfig
import com.haooz.chedule.data.model.truncateNote
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.repo.CourseRepository.Companion.KEY_CURRENT_SCHEDULE_ID
import com.haooz.chedule.data.repo.CourseRepository.Companion.KEY_DEFAULT_FOLDER_MIGRATED
import com.haooz.chedule.data.repo.CourseRepository.Companion.KEY_SCHEDULE_FOLDERS
import com.haooz.chedule.data.repo.CourseRepository.Companion.KEY_SCHEDULE_NAMES
import com.haooz.chedule.data.repo.CourseRepository.Companion.MAX_TOTAL_WEEKS
import com.haooz.chedule.data.repo.CourseRepository.Companion.SCHEDULE_KEY_PREFIX
import com.haooz.chedule.data.repo.CourseRepository.Companion.normalizeClassStartDate
import com.haooz.chedule.data.repo.CourseRepository.Companion.parseFlexibleDate
import com.haooz.chedule.data.storage.CourseRowAnchor
import com.haooz.chedule.data.storage.StoredFolder
import com.haooz.chedule.data.storage.StoredTimeConfig
import com.haooz.chedule.data.util.todayLocalDate

/**
 * 全量备份导出/恢复与单课表导入：只在键值快照与实体表间搬运，格式定义见 ScheduleBackup。
 * 只带走课表内容键（[isScheduleContentKey]）；恢复后立刻重建实体表。
 */
internal class BackupTransfer(private val host: RepoHost) {

    /** 导出一份全量备份：课表数据 + 节假日/调休。 */
    fun exportAllPreferences(): Map<String, Any> {
        val names = host.getScheduleNames()
        val result = mutableMapOf<String, Any>()
        for ((key, value) in host.prefs.all()) {
            if (!isScheduleContentKey(key)) continue
            when (value) {
                is String -> result[key] = value
                is Int -> result[key] = value
                is Boolean -> result[key] = value
                is Float -> result[key] = value
                is Long -> result[key] = value
                is Set<*> -> {
                    @Suppress("UNCHECKED_CAST")
                    result[key] = (value as Set<String>).toList()
                }
            }
        }
        // 键不在 prefs 里也要有：恢复方靠这两个键判断「有哪些课表、当前看的是哪张」
        if (KEY_SCHEDULE_NAMES !in result) result[KEY_SCHEDULE_NAMES] = encodeStringList(names)
        if (KEY_CURRENT_SCHEDULE_ID !in result) {
            result[KEY_CURRENT_SCHEDULE_ID] = host.getCurrentScheduleId()
        }
        ensureEmptyScheduleCourseEntries(result, names)
        materializeRowBackedKeys(result, names)
        result.putAll(HolidayManager.exportAllSchedulesBackupData(names))
        // 文件夹用清洗后的结果：历史坏数据里的幽灵课表名不该跟着备份走
        result[KEY_SCHEDULE_FOLDERS] = encodeScheduleFolders(host.getScheduleFolders())
        // 日程不挂课表，只在全量备份里出现；单课表导出走 importSingleSchedule 那条路径，不经过这里。
        // 优先原样落库 JSON（逐字快照）；库里那段坏了就退回按解码结果重新编码，备份至少还能恢复
        val agenda = AgendaRepository()
        val rawAgenda = agenda.rawJsonForBackup().ifBlank { "[]" }
        result[AGENDA_ITEMS_KEY] = if (isAgendaItemsTextValid(rawAgenda)) {
            rawAgenda
        } else {
            encodeAgendaItems(agenda.getAll())
        }
        return result
    }

    fun importAllPreferences(data: Map<String, Any>) {
        // 读侧边界归一化（BackupLegacyCompat）：旧格式统一成新规范后再补名单、过校验
        val normalized = normalizeFullScheduleBackup(normalizeBackupData(data))
        val legacyTarget = normalized[KEY_CURRENT_SCHEDULE_ID] as? String
        withValidatedFullScheduleBackup(normalized, legacyTarget) { holidayBackup ->
            restoreAllPreferences(
                data = normalized,
                holidayBackup = holidayBackup,
                preserveFolderMembership = shouldPreserveRestoredFolderMembership(normalized),
            )
        }
    }

    /**
     * 单课表导入。
     *
     * 顺序不能换：**先定作息绑定，再落课程**。`schedule.time_config_id` 是 NOT NULL 外键，
     * 锚点行必须先有合法作息可指；绑定晚于课程的话，锚点只能回退到共用配置 ——
     * 两张课表从此改一套另一套跟着变。
     */
    fun importSingleSchedule(
        scheduleName: String,
        coursesData: List<Map<String, Any>>,
        timeConfigData: Any? = null,
        classStartTime: String? = null,
        currentWeek: Int? = null,
        totalWeeks: Int? = null,
        teachingWeekReorganizations: List<TeachingWeekReorganizationRule>? = null,
        smartWeekend: Boolean? = null,
        showNonCurrentWeek: Boolean? = null,
        holiday: Map<String, Any?>? = null,
    ) {
        val normalizedClassStart = classStartTime?.let {
            normalizeClassStartDate(it)
                ?: throw IllegalArgumentException("Invalid single-schedule semester start date")
        }
        val importedTotalWeeks = totalWeeks ?: 20
        require(importedTotalWeeks in 1..MAX_TOTAL_WEEKS) {
            "Invalid single-schedule semester week count"
        }
        teachingWeekReorganizations?.let { rules ->
            val error = TeachingWeekReorganization.validationError(rules, Int.MAX_VALUE)
            require(error == null) { error ?: "Invalid single-schedule teaching-week rules" }
            require(rules.isEmpty() || normalizedClassStart != null) {
                "A single-schedule reorganization requires a valid semester start date"
            }
        }
        // 调低总周数不会删已存的周次选择，备份里保留它们更安全
        validateSingleScheduleCourseData(coursesData, MAX_TOTAL_WEEKS)

        val names = host.getScheduleNames().toMutableList()
        if (scheduleName !in names) {
            names.add(scheduleName)
            host.saveScheduleNames(names)
        }

        var colorIndex = 0
        // 备份不导出课程 id，这里现造。合成键只有「课名+星期+起始节」，不含教室/教师/
        // 结束节/周次 —— 同一门课分两个实验室上（真实备份里就有）会撞 id。撞了的话
        // INSERT OR REPLACE 会把后一条覆盖掉前一条，末尾的行表自校验因尺寸不符失败，
        // 整单恢复回滚。所以撞 id 就补序号后缀，保证唯一。
        val usedCourseIds = mutableSetOf<String>()
        val courses = coursesData.mapNotNull { courseMap ->
            val name = courseMap["name"] as? String ?: return@mapNotNull null
            val classroom = courseMap["classroom"] as? String ?: ""
            val teacher = courseMap["teacher"] as? String ?: ""
            val dayOfWeek = (courseMap["dayOfWeek"] as? Number)?.toInt() ?: return@mapNotNull null
            val isCustomTime = (courseMap["isCustomTime"] as? Boolean) ?: false
            // 新规范：自定义时间课不带节次键（占位 0/0）；普通课缺节次仍按坏数据整门丢弃
            val startSection = (courseMap["startSection"] as? Number)?.toInt()
                ?: if (isCustomTime) 0 else return@mapNotNull null
            val endSection = (courseMap["endSection"] as? Number)?.toInt()
                ?: if (isCustomTime) 0 else return@mapNotNull null
            // JSON 数组元素可能是 Double/Integer，一律走 Number
            val selectedWeeks = (courseMap["selectedWeeks"] as? List<*>)
                ?.mapNotNull { (it as? Number)?.toInt() }
                ?: emptyList()
            // 旧备份只有 selectedWeeks：用 min/max 推断，weekType 无从还原保持 0
            val explicitStartWeek = (courseMap["startWeek"] as? Number)?.toInt()
            val explicitEndWeek = (courseMap["endWeek"] as? Number)?.toInt()
            val weekType = (courseMap["weekType"] as? Number)?.toInt() ?: 0
            val startWeek = explicitStartWeek ?: selectedWeeks.minOrNull() ?: 1
            val endWeek = maxOf(startWeek, explicitEndWeek ?: selectedWeeks.maxOrNull() ?: 20)

            val exportedColor = (courseMap["colorRes"] as? Number)?.toLong()
            val color = exportedColor ?: run {
                val c = Course.courseColors[colorIndex % Course.courseColors.size]
                colorIndex++
                c
            }
            val baseCourseId = "${scheduleName}_${name}_${dayOfWeek}_$startSection"
            var courseId = baseCourseId
            var idSuffix = 2
            while (!usedCourseIds.add(courseId)) {
                courseId = "${baseCourseId}_$idSuffix"
                idSuffix++
            }
            Course(
                id = courseId,
                scheduleId = scheduleName,
                name = name,
                classroom = classroom,
                teacher = teacher,
                dayOfWeek = dayOfWeek,
                startSection = startSection,
                endSection = endSection,
                isCustomTime = isCustomTime,
                customStartTime = courseMap["customStartTime"] as? String,
                customEndTime = courseMap["customEndTime"] as? String,
                startWeek = startWeek,
                endWeek = endWeek,
                weekType = weekType,
                colorRes = color,
                selectedWeeks = selectedWeeks,
                // 备注是后加字段：旧备份没有就按「无备注」处理，长度上限与入口一致
                note = ((courseMap["note"] as? String) ?: "").trim().truncateNote(),
                weekNotes = courseMap.weekNotes("weekNotes"),
            )
        }

        val alreadyBound = host.boundTimeConfigIdOrNull(scheduleName)
        val importedConfig = timeConfigData?.let { buildImportedTimeConfig(scheduleName, it) }
        if (importedConfig != null || alreadyBound == null) {
            // 备份带了作息就用它建一份新配置；没带就复制当前生效的那套
            // （解析不出来的退化路径：课表不至于没有时间配置）
            val newConfig = importedConfig
                ?: host.getTimeConfig(host.firstTimeConfigIdOrZero())
                    .copy(name = scheduleName, id = 0L)
            host.setScheduleTimeConfigId(scheduleName, host.addTimeConfig(newConfig))
        }

        val rows = host.rowStore()
            ?: error("单课表导入失败：课程行表没有接线 schedule=$scheduleName")
        rows.replaceAll(host.courseRowAnchor(scheduleName), courses)

        // 设置只写行
        if (normalizedClassStart != null || currentWeek != null || totalWeeks != null) {
            host.writeRowSettings(
                scheduleId = scheduleName,
                currentWeek = currentWeek,
                totalWeeks = totalWeeks,
                classStart = normalizedClassStart,
            )
        }
        teachingWeekReorganizations?.let { rules ->
            host.writeTeachingWeekReorganizationsRaw(
                scheduleName,
                TeachingWeekReorganization.encode(rules, Int.MAX_VALUE),
            )
        }
        smartWeekend?.let { host.setSmartWeekendFor(scheduleName, it) }
        showNonCurrentWeek?.let { host.setShowNonCurrentWeekFor(scheduleName, it) }
        holiday?.let { raw ->
            runCatching { HolidayManager.decodeBackupData(raw) }
                .getOrNull()
                ?.let { HolidayManager.restoreBackupDataFor(scheduleName, it) }
        }

        // 单课表恢复同样按开学日对齐当前周（对齐全量路径）：新规范备份不带 current_week，
        // 有开学日就重算；没有开学日时保留导入值/库内旧值兜底
        realignScheduleCurrentWeekToToday(scheduleName)

        // 全部写完之后再统一失效：中途失效会让后面的写读到刚清空的缓存再回填一次
        host.invalidateAllCaches()
        host.dispatchCourseChanged("restore", "")
    }

    // ── 导出：从表物化 ────────────────────────────────────────────────────────

    /**
     * 表管的键，一律以表为准。
     *
     * 覆盖面：课程、作息 ids 与 payload、绑定、三个设置字段、两个显示开关、重组规则。
     * **表答不出就从备份里删掉这个键**，不保留键值里的旧副本。
     */
    private fun materializeRowBackedKeys(result: MutableMap<String, Any>, names: List<String>) {
        val rows = host.rowStore()

        // 已删课表的残留键必须清掉：恢复校验会把它判成「属于未知课表」，整份备份都被拒
        if (names.isNotEmpty()) {
            // schedule_folder_map 遗留键不再随新格式导出：归一化层读侧丢弃，写侧这里清掉
            val kept = setOf(KEY_SCHEDULE_NAMES, KEY_SCHEDULE_FOLDERS)
            result.keys
                .filter { key ->
                    key.startsWith("schedule_") && key !in kept &&
                        !key.startsWith(SCHEDULE_TIME_CONFIG_PREFIX) &&
                        names.none { key.startsWith("schedule_${it}_") }
                }
                .forEach { result.remove(it) }
        }

        names.forEach { name ->
            // 读失败会抛（见 [readCoursesForBackup]）：导出一份「课表是空的」备份，
            // 恢复时等于把这张表清空，比备份失败更糟。
            val key = host.getScheduleKeyPrefix(name) + KEY_COURSES
            result[key] = encodeCourses(readCoursesForBackup(name).orEmpty())
        }

        // 作息：ids 与 payload 一起物化。表里没有配置就是没有，键值里的旧条目一并删掉。
        val configs = rows?.let {
            runCatching { it.timeConfigs() }.getOrElse { e ->
                throw IllegalStateException("备份导出：作息表读不出来", e)
            }
        }
        if (configs != null) {
            result.keys
                .filter { it.startsWith(TIME_CONFIG_PREFIX) && it != KEY_TIME_CONFIG_IDS }
                .forEach { result.remove(it) }
            val liveIds = configs.map { it.id }.filter { it > 0 }
            if (liveIds.isEmpty()) {
                result.remove(KEY_TIME_CONFIG_IDS)
            } else {
                result[KEY_TIME_CONFIG_IDS] = liveIds.joinToString(",")
                configs.mapNotNull { row ->
                    val parsed = runCatching { parseTimeConfigSnapshotOrNull(row.payload) }
                        .getOrNull() ?: return@mapNotNull null
                    "$TIME_CONFIG_PREFIX${row.id}" to
                        encodeTimeConfig(TimeConfig.sanitize(row.id, parsed))
                }.toMap().let { result.putAll(it) }
            }
        }

        // 绑定：`schedule.time_config_id` 是真相，物化成备份要的扁平键
        if (rows != null) {
            val bindings = runCatching { rows.bindings() }.getOrElse { e ->
                throw IllegalStateException("备份导出：作息绑定读不出来", e)
            }
            // 先清再整体写：已删课表的残留绑定会被恢复校验当成未知课表
            result.keys
                .filter { it.startsWith(SCHEDULE_TIME_CONFIG_PREFIX) }
                .forEach { result.remove(it) }
            bindings.forEach { (name, id) -> result["$SCHEDULE_TIME_CONFIG_PREFIX$name"] = id }
        }

        // 三个设置字段只取行里的值，**不走 getClassStartTime**：它缺值时会写今天并建行，
        // 导出过程中建行，物化到的就是默认列。
        // current_week 不导出：派生缓存，恢复时按开学日重算（realignCurrentWeekToToday）。
        names.forEach { name ->
            val prefix = host.getScheduleKeyPrefix(name)
            val row = host.rowSettingsOf(name)
            val totalWeeks = row?.totalWeeks
            val classStart = row?.classStart

            result.remove("${prefix}$KEY_CURRENT_WEEK")
            if (totalWeeks != null) result["${prefix}$KEY_TOTAL_WEEKS"] = totalWeeks
            else result.remove("${prefix}$KEY_TOTAL_WEEKS")
            if (classStart != null) result["${prefix}$KEY_CLASS_START_TIME"] = classStart
            else result.remove("${prefix}$KEY_CLASS_START_TIME")
        }

        // 显示开关：行不存在就不写。写默认值等于替用户伪造一次设置。
        names.forEach { name ->
            val prefix = host.getScheduleKeyPrefix(name)
            val display = runCatching { rows?.displaySettingsOf(name) }.getOrNull()
            if (display == null) {
                result.remove("${prefix}$KEY_SMART_WEEKEND")
                result.remove("${prefix}$KEY_SHOW_NON_CURRENT_WEEK")
                return@forEach
            }
            result["${prefix}$KEY_SMART_WEEKEND"] = display.smartWeekend
            result["${prefix}$KEY_SHOW_NON_CURRENT_WEEK"] = display.showNonCurrentWeek
        }

        // 重组规则必须走读路径：自己拼键等于「备份里永远没有这一块」
        names.forEach { name ->
            val prefix = host.getScheduleKeyPrefix(name)
            val raw = host.teachingWeekReorganizationsRawOf(name)
            if (raw == null) result.remove("${prefix}$KEY_TEACHING_WEEK_REORGANIZATIONS")
            else result["${prefix}$KEY_TEACHING_WEEK_REORGANIZATIONS"] = raw
        }
    }

    /**
     * 备份专用的课程读法。
     *
     * 与 `loadCourses` 的差别：后者把读失败当空表（界面宁可空也不能崩），备份不能 ——
     * 那会把一张有课的课表导成 `[]`，恢复时直接清空，所以读失败在这里抛。
     */
    private fun readCoursesForBackup(scheduleId: String): List<Course>? {
        val rows = host.rowStore() ?: return null
        return runCatching {
            rows.load(scheduleId)
        }.getOrElse { e ->
            throw IllegalStateException("备份导出：$scheduleId 的课程读不出来", e)
        }
    }

    // ── 恢复 ──────────────────────────────────────────────────────────────────

    /**
     * 恢复全量备份：**直接把扁平备份写进实体表**。
     *
     * prefs 只承担目录（课表名单 / 文件夹 / 当前课表指针）和功能开关，课表内容一律直接写表。
     */
    private fun restoreAllPreferences(
        data: Map<String, Any>,
        holidayBackup: Map<String, HolidayManager.BackupData>,
        preserveFolderMembership: Boolean,
    ) {
        val rows = host.rowStore()
            ?: error("恢复备份失败：课程行表没有接线")
        val names = decodeStringList((data[KEY_SCHEDULE_NAMES] as? String).orEmpty())
        if (names.isEmpty()) error("恢复备份失败：课表名单为空")

        // ① 表整体作废。外键 ON，课程 / 周次 / 重组规则跟着级联
        rows.invalidateAll()

        // ② 作息：**id 原样保留**。schedule.time_config_id 是外键，重排会让绑定指错配置。
        // 必须先落表再绑课表 —— 表刚被清空时 AUTOINCREMENT 序列也重置了，后来补建的配置
        // 会从 1 重新分配，和备份里引用的 id 撞车（撞上就是两张表共用一套作息）。
        val configs = readRestoredTimeConfigs(data).toMutableMap()
        configs.forEach { (id, config) ->
            rows.upsertTimeConfig(
                StoredTimeConfig(id, config.name, encodeTimeConfig(TimeConfig.sanitize(id, config)))
            )
        }
        // ③ 文件夹
        val folders = (data[KEY_SCHEDULE_FOLDERS] as? String)
            ?.let { raw -> runCatching { decodeScheduleFolders(raw) }.getOrNull() }
            .orEmpty()
        folders.forEachIndexed { index, folder ->
            rows.upsertFolder(
                StoredFolder(
                    id = folder.id,
                    name = folder.name,
                    schedules = folder.schedules,
                    sortOrder = index,
                )
            )
        }

        // ④ 课表：绑定 → 设置 → 课程 → 显示开关 → 重组规则
        names.forEachIndexed { index, name ->
            // 绑定缺失或指向已删配置时**必须给这张表复制一份独立配置**，不能共用别人的 id：
            // 共用之后在任一张表里改作息，另一张跟着变（「只同步了作息」那种投诉）
            val boundId = (data["$SCHEDULE_TIME_CONFIG_PREFIX$name"] as? Number)?.toLong() ?: 0L
            var configId = boundId.takeIf { it > 0 && configs.containsKey(it) } ?: 0L
            if (configId == 0L) {
                val seed = configs.values.firstOrNull()
                configId = if (seed != null) {
                    host.addTimeConfig(seed.copy(id = 0L, name = name))
                } else {
                    // 备份里一个作息都没有：现造一份默认，保证外键有目标
                    host.addTimeConfig(TimeConfig(name = name))
                }
                configs[configId] = host.getTimeConfig(configId)
            }
            val config = configs[configId] ?: host.getTimeConfig(configId)
            val totalWeeks = (data["schedule_${name}_$KEY_TOTAL_WEEKS"] as? Number)?.toInt()
                ?.coerceIn(1, MAX_TOTAL_WEEKS) ?: 20
            val currentWeek = (data["schedule_${name}_$KEY_CURRENT_WEEK"] as? Number)?.toInt() ?: 1
            val classStart = (data["schedule_${name}_$KEY_CLASS_START_TIME"] as? String)
                ?.let { normalizeClassStartDate(it) }

            val anchor = CourseRowAnchor(
                scheduleId = name,
                timeConfigId = configId,
                timeConfigName = config.name,
                timeConfigPayload = encodeTimeConfig(TimeConfig.sanitize(configId, config)),
                sortOrder = index,
                currentWeek = currentWeek,
                totalWeeks = totalWeeks,
                classStart = classStart,
            )
            // setBinding 会补齐两行外键目标并建出课表行（带三个设置值）
            rows.setBinding(anchor)
            rows.replaceAll(anchor, readRestoredCourses(data, name))

            (data["schedule_${name}_$KEY_SMART_WEEKEND"] as? Boolean)
                ?.let { rows.writeSmartWeekend(name, it) }
            (data["schedule_${name}_$KEY_SHOW_NON_CURRENT_WEEK"] as? Boolean)
                ?.let { rows.writeShowNonCurrentWeek(name, it) }
            (data["schedule_${name}_$KEY_TEACHING_WEEK_REORGANIZATIONS"] as? String)
                ?.let { rows.writeTeachingWeekReorganizations(name, it) }
        }

        // ⑤ prefs 只剩目录层，历史镜像键（time_config_* / schedule_{名}_* / 绑定）一律不留
        host.saveScheduleNames(names)
        val currentScheduleId = (data[KEY_CURRENT_SCHEDULE_ID] as? String)
            ?.takeIf { it in names } ?: names.first()
        host.prefs.edit {
            putString(KEY_CURRENT_SCHEDULE_ID, currentScheduleId)
            // 文件夹已经写在表里，不再需要旧版的一次性归档
            putBoolean(KEY_DEFAULT_FOLDER_MIGRATED, true)
            host.prefs.all().keys.filter { isLegacyMirrorKey(it) }.forEach { remove(it) }
        }

        host.invalidateAllCaches()
        HolidayManager.restoreAllSchedulesBackupData(holidayBackup, names)
        if (!preserveFolderMembership) host.migrateIntoDefaultFolder()
        // realign 读的是行里的开学日，必须排在写表之后
        realignCurrentWeekToToday()
        host.invalidateAllCaches()
        host.dispatchCourseChanged("restore", "")
    }

    /** 备份里的作息：`time_config_ids` 给顺序，`time_config_{id}` 给内容。 */
    private fun readRestoredTimeConfigs(data: Map<String, Any>): Map<Long, TimeConfig> {
        val declared = when (val raw = data[KEY_TIME_CONFIG_IDS]) {
            is String -> parseLongIdList(raw)
            is Number -> listOf(raw.toLong())
            else -> emptyList()
        }
        // 没有 ids 时退回扫键：老备份可能只带了 time_config_{id}
        val scanned = data.keys
            .filter { it.startsWith(TIME_CONFIG_PREFIX) && it != KEY_TIME_CONFIG_IDS }
            .mapNotNull { it.removePrefix(TIME_CONFIG_PREFIX).toLongOrNull() }
        return (declared + scanned).distinct().mapNotNull { id ->
            val parsed = (data["$TIME_CONFIG_PREFIX$id"] as? String)
                ?.let { parseTimeConfigSnapshotOrNull(it) } ?: return@mapNotNull null
            id to TimeConfig.sanitize(id, parsed).copy(id = id)
        }.toMap()
    }

    private fun readRestoredCourses(data: Map<String, Any>, name: String): List<Course> {
        val raw = data["schedule_${name}_$KEY_COURSES"] as? String ?: return emptyList()
        return runCatching { decodeCourses(raw) }.getOrDefault(emptyList())
            // 归属只认备份里的课表名：payload 里的 scheduleId 可能是导出方的旧值
            .map { it.copy(scheduleId = name) }
    }

    /** 表 → prefs 的写穿副本。目录键（schedule_names / schedule_folders）不算。 */
    private fun isLegacyMirrorKey(key: String): Boolean = when {
        key == KEY_SCHEDULE_NAMES || key == KEY_SCHEDULE_FOLDERS -> false
        key.startsWith(SCHEDULE_TIME_CONFIG_PREFIX) -> true
        key.startsWith(TIME_CONFIG_PREFIX) -> true
        key.startsWith(SCHEDULE_KEY_PREFIX) -> true
        else -> false
    }

    /**
     * 恢复后把「当前周」对齐到今天对应的教学周。
     *
     * `current_week` 是派生缓存（每次按开学日重算），备份里那份只是导出瞬间的快照，
     * 跨设备恢复经常对不上。开学日才是真相：有开学日就重算写回，没有就保留备份值。
     */
    private fun realignCurrentWeekToToday() {
        host.getScheduleNames().forEach { name -> realignScheduleCurrentWeekToToday(name) }
    }

    /** 单张课表按开学日 + 今天重算当前周；全量恢复逐表调用，单课表恢复只调自己那张。 */
    private fun realignScheduleCurrentWeekToToday(name: String) {
        val today = todayLocalDate()
        val row = host.rowSettingsOf(name) ?: return
        val startDate = parseFlexibleDate(row.classStart) ?: return
        val rules = host.teachingWeekReorganizationsRawOf(name)
            ?.let { raw -> runCatching { TeachingWeekReorganization.decode(raw, Int.MAX_VALUE) }.getOrNull() }
            .orEmpty()
        val week = runCatching {
            TeachingWeekReorganization.mapDate(
                semesterStartDate = startDate,
                date = today,
                rules = rules,
            ).week.toInt()
        }.getOrNull() ?: return
        // 开学前的 0 / 负数不落库：那不是「当前周」，写进去会让周次条显示异常
        if (week < 1) return
        // 学期结束后不越过总周数
        val target = week.coerceAtMost(row.totalWeeks.coerceAtLeast(1))
        if (target == row.currentWeek) return
        NexioLog.d(
            TAG,
            "恢复后按开学日校正当前周：$name ${row.currentWeek} -> $target（开学日 ${row.classStart}）",
        )
        host.writeRowSettings(name, currentWeek = target)
    }

    // ── 单课表备份里的作息 ────────────────────────────────────────────────────

    /**
     * 从单课表备份还原作息；认不出格式返回 null（调用方退回复制当前课表）。
     * 字符串/扁平 Map 双形态兼容集中在 BackupLegacyCompat.parseLegacyTimeConfigSnapshot。
     */
    private fun buildImportedTimeConfig(scheduleName: String, raw: Any): TimeConfig? =
        parseLegacyTimeConfigSnapshot(raw)?.copy(name = scheduleName, id = 0L)

    // ── 备份白名单 ────────────────────────────────────────────────────────────

    private fun isScheduleContentKey(key: String): Boolean =
        key.startsWith(SCHEDULE_KEY_PREFIX) ||
            key.startsWith(TIME_CONFIG_PREFIX) ||
            key == KEY_CURRENT_SCHEDULE_ID

    private companion object {
        const val TAG = "BackupTransfer"

        // 备份里的扁平键名。这是备份格式契约，改名等于换格式。
        const val KEY_COURSES = "courses"
        const val KEY_CURRENT_WEEK = "current_week"
        const val KEY_TOTAL_WEEKS = "total_weeks"
        const val KEY_CLASS_START_TIME = "class_start_time"
        const val KEY_TEACHING_WEEK_REORGANIZATIONS = "teaching_week_reorganizations"
        const val KEY_SMART_WEEKEND = "smart_weekend"
        const val KEY_SHOW_NON_CURRENT_WEEK = "show_non_current_week"
        const val KEY_TIME_CONFIG_IDS = "time_config_ids"
        const val TIME_CONFIG_PREFIX = "time_config_"
        const val SCHEDULE_TIME_CONFIG_PREFIX = "schedule_time_config_"
    }
}
