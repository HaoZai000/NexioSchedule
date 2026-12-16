package com.haooz.chedule.ui.activities.campus

import com.haooz.chedule.data.campus.CampusCourseDiff
import com.haooz.chedule.data.campus.CampusExamSync
import com.haooz.chedule.data.campus.CampusPack
import com.haooz.chedule.data.campus.CampusPackRepository
import com.haooz.chedule.data.campus.CampusPackRuntime
import com.haooz.chedule.data.campus.CampusPackStore
import com.haooz.chedule.data.campus.CampusRecord
import com.haooz.chedule.data.campus.CampusRecordsSpec
import com.haooz.chedule.data.campus.CampusTimetableSpec
import com.haooz.chedule.data.campus.CampusTimeSlot
import com.haooz.chedule.data.campus.CampusTimetableSyncResult
import com.haooz.chedule.data.campus.CampusUpdateStore
import com.haooz.chedule.data.platform.DisplayLang
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.chedule.viewmodel.ScheduleViewModel
import com.haooz.chedule.viewmodel.SettingsViewModel
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.withContext

internal data class ConfiguredRecordsPack(
    val pack: CampusPack,
    val spec: CampusRecordsSpec,
    val credentials: Map<String, String>,
)

internal data class ConfiguredTimetablePack(
    val pack: CampusPack,
    val spec: CampusTimetableSpec,
    val credentials: Map<String, String>,
)

/** 多个功能包都提供同一能力时，优先最近打开/选中的包，否则取列表第一个，避免两所学校的记录混在一起。 */
private fun <T> preferSelected(items: List<T>, packId: (T) -> String): List<T> {
    if (items.size <= 1) return items
    val selected = CampusPackRepository.shared.selectedPackId()
    return listOf(items.firstOrNull { packId(it) == selected } ?: items.first())
}

/** 找出已安装、已填完必填配置且声明了指定记录能力（grades/exams/credits/自定义）的功能包。 */
internal fun configuredRecordsPacks(capabilityId: String): List<ConfiguredRecordsPack> {
    val all = CampusPackRepository.shared.installedPacks()
        .filter { CampusPackStore.isConfigured(it) }
        .mapNotNull { pack ->
            val spec = pack.recordsCapabilities().firstOrNull { it.id == capabilityId }
                ?: return@mapNotNull null
            ConfiguredRecordsPack(pack, spec, CampusPackStore.get(pack.id))
        }
        .sortedBy { it.pack.id }
    return preferSelected(all) { it.pack.id }
}

/** 当前已配置的功能包中是否有能力提供指定记录类型。 */
internal fun hasConfiguredRecordsCapability(capabilityId: String): Boolean =
    configuredRecordsPacks(capabilityId).isNotEmpty()

/** 自动拉取某类记录；未配置对应功能包时抛出可直接展示的提示。 */
internal suspend fun fetchRecordsForCapability(capabilityId: String): List<CampusRecord> {
    val packs = configuredRecordsPacks(capabilityId)
    if (packs.isEmpty()) throw IllegalStateException(CampusStr.packMissingForService())
    val runtime = CampusPackRuntime()
    return withContext(ioDispatcher) {
        packs.flatMap { runtime.loadRecords(it.pack, it.spec, it.credentials) }
    }
}

/** 拉取考试并写入本地日程（按功能包前缀整份替换，保留手动添加的考试）。返回写入场次数。 */
internal suspend fun syncExamsFromPacks(viewModel: CourseViewModel): Int {
    val packs = configuredRecordsPacks("exams")
    if (packs.isEmpty()) throw IllegalStateException(CampusStr.packMissingForService())
    val runtime = CampusPackRuntime()
    var total = 0
    for (configured in packs) {
        val records = withContext(ioDispatcher) {
            runtime.loadRecords(configured.pack, configured.spec, configured.credentials)
        }
        val items = CampusExamSync.toAgendaItems(configured.pack.id, records)
        viewModel.replaceAgendaPrefix(CampusExamSync.prefixFor(configured.pack.id), items)
        total += items.size
    }
    return total
}

/** 已安装、已配置且声明了 timetable 能力的功能包。 */
internal fun configuredTimetablePacks(): List<ConfiguredTimetablePack> {
    val all = CampusPackRepository.shared.installedPacks()
        .filter { CampusPackStore.isConfigured(it) }
        .mapNotNull { pack ->
            val spec = pack.timetableCapability() ?: return@mapNotNull null
            ConfiguredTimetablePack(pack, spec, CampusPackStore.get(pack.id))
        }
        .sortedBy { it.pack.id }
    return preferSelected(all) { it.pack.id }
}

/** 解析课表更新来源：已配置的 timetable 功能包。 */
internal suspend fun resolveUpdateSource(): ConfiguredTimetablePack? =
    configuredTimetablePacks().firstOrNull()

/**
 * 用声明式功能包的 timetable 能力同步课表并写入目标课表。
 * 合并由 [CampusPackRuntime.syncTimetable] 完成：只替换本功能包的同步课程，手工课与其他包课程保留。
 */
internal suspend fun syncTimetableFromPack(
    courseViewModel: CourseViewModel,
    scheduleViewModel: ScheduleViewModel,
    source: ConfiguredTimetablePack,
    targetScheduleId: String,
    recordUpdate: Boolean = true,
    settingsViewModel: SettingsViewModel? = null,
): CampusTimetableSyncResult {
    val repository = CourseRepository.getInstance()
    val writeId = targetScheduleId.ifBlank { repository.getCurrentScheduleId() }
    val oldCourses = withContext(ioDispatcher) {
        runCatching { repository.getCoursesForSchedule(writeId) }.getOrDefault(emptyList())
    }
    val (merged, result) = try {
        withContext(ioDispatcher) {
            CampusPackRuntime().syncTimetable(source.pack, source.credentials, oldCourses)
        }
    } catch (e: CancellationException) {
        throw e
    }
    writeScheduleCourses(courseViewModel, scheduleViewModel, writeId, merged)
    // 功能包可声明 startDate：写入目标课表的开学日与总周数，避免同步完课程但周次对不上日历
    val isCurrentSchedule = writeId == repository.getCurrentScheduleId()
    val normalizedStart = CourseRepository.normalizeClassStartDate(result.startDate)
    if (normalizedStart != null) {
        if (isCurrentSchedule) {
            courseViewModel.setClassStartTime(normalizedStart)
        } else if (writeId.isNotBlank()) {
            repository.setClassStartTime(writeId, normalizedStart)
        }
    }
    if (result.totalWeeks in 1..CourseRepository.MAX_TOTAL_WEEKS) {
        if (isCurrentSchedule) {
            courseViewModel.setTotalWeeks(result.totalWeeks)
        } else if (writeId.isNotBlank()) {
            repository.setTotalWeeks(writeId, result.totalWeeks)
        }
    }
    if (result.timeSlots.isNotEmpty() && writeId.isNotBlank()) {
        applyCampusTimeSlots(settingsViewModel, repository, writeId, isCurrentSchedule, result.timeSlots)
    }
    if (recordUpdate) {
        CampusUpdateStore.markUpdated(CampusUpdateStore.diff(oldCourses, merged))
    }
    return result
}


/** 功能包声明 timeSlots 时按目标课表现有节数拆入早/中/晚作息；脚本导入与直连同步共用同一套数据模型。 */
private fun applyCampusTimeSlots(
    settingsViewModel: SettingsViewModel?,
    repository: CourseRepository,
    scheduleId: String,
    isCurrentSchedule: Boolean,
    slots: List<CampusTimeSlot>,
) {
    val morningSections = repository.getMorningSections(scheduleId)
    val afternoonSections = repository.getAfternoonSections(scheduleId)
    val eveningSections = repository.getEveningSections(scheduleId)
    val morning = LinkedHashMap<Int, String>()
    val afternoon = LinkedHashMap<Int, String>()
    val evening = LinkedHashMap<Int, String>()
    for (slot in slots) {
        val range = slot.range
        when {
            slot.number <= morningSections -> morning[slot.number] = range
            slot.number <= morningSections + afternoonSections -> afternoon[slot.number - morningSections] = range
            slot.number <= morningSections + afternoonSections + eveningSections ->
                evening[slot.number - morningSections - afternoonSections] = range
        }
    }
    if (isCurrentSchedule && settingsViewModel != null) {
        if (morning.isNotEmpty()) settingsViewModel.saveMorningTimes(morning)
        if (afternoon.isNotEmpty()) settingsViewModel.saveAfternoonTimes(afternoon)
        if (evening.isNotEmpty()) settingsViewModel.saveEveningTimes(evening)
        return
    }
    if (morning.isNotEmpty()) repository.savePeriodTimes("morning", morning, scheduleId)
    if (afternoon.isNotEmpty()) repository.savePeriodTimes("afternoon", afternoon, scheduleId)
    if (evening.isNotEmpty()) repository.savePeriodTimes("evening", evening, scheduleId)
    if (isCurrentSchedule) repository.notifyTimeConfigChanged()
}

/**
 * 把同步后的课程写入目标课表；目标不是当前课表时临时切换写入再切回，不改变用户当前课表。
 * 返回本次变化的课程差异（用于更新页展示）。
 */
internal fun writeScheduleCourses(
    courseViewModel: CourseViewModel,
    scheduleViewModel: ScheduleViewModel,
    writeId: String,
    courses: List<com.haooz.chedule.data.model.Course>,
): CampusCourseDiff {
    val repository = CourseRepository.getInstance()
    val target = writeId.ifBlank { repository.getCurrentScheduleId() }
    val oldCourses = runCatching { repository.getCoursesForSchedule(target) }.getOrDefault(emptyList())
    if (target.isNotBlank() && target != scheduleViewModel.currentScheduleName.value) {
        scheduleViewModel.saveCoursesToSchedule(target, courses)
    } else {
        courseViewModel.replaceCourses(courses)
    }
    scheduleViewModel.refreshScheduleList()
    return CampusUpdateStore.diff(oldCourses, courses)
}