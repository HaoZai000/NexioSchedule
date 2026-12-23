package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.campus.CampusCourseDiff
import com.haooz.chedule.data.campus.CampusCredits
import com.haooz.chedule.data.campus.CampusCreditsStore
import com.haooz.chedule.data.campus.CampusExamSync
import com.haooz.chedule.data.campus.CampusGradeStore
import com.haooz.chedule.data.campus.CampusPack
import com.haooz.chedule.data.campus.CampusPackRepository
import com.haooz.chedule.data.campus.CampusPackRuntime
import com.haooz.chedule.data.campus.CampusPackStore
import com.haooz.chedule.data.campus.CampusRecord
import com.haooz.chedule.data.campus.CampusRecordsSpec
import com.haooz.chedule.data.campus.CampusSyncTime
import com.haooz.chedule.data.campus.CampusTimeSlot
import com.haooz.chedule.data.campus.CampusTimetableSpec
import com.haooz.chedule.data.campus.CampusTimetableSyncResult
import com.haooz.chedule.data.campus.CampusUpdateStore
import com.haooz.chedule.data.model.CampusTerm
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.L
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.LazyPageEmptyState
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.chedule.viewmodel.ScheduleViewModel
import com.haooz.chedule.viewmodel.SettingsViewModel
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.divider.HorizontalDivider
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.theme.NexioTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlin.coroutines.cancellation.CancellationException

/** 成绩页：展示本地缓存的成绩，进入时自动刷新并在右上角提供手动刷新。 */
@Composable
internal fun CampusGradesScreen(onBack: () -> Unit) {
    CampusRecordsPage(
        service = CampusService.Grades,
        creditSummary = false,
        onBack = onBack,
    )
}

/** 学分页：存在 credits 能力时展示学分要求，否则展示成绩汇总。 */
@Composable
internal fun CampusCreditsScreen(onBack: () -> Unit) {
    if (hasConfiguredRecordsCapability("credits")) {
        CampusCreditRequirementsScreen(onBack)
    } else {
        CampusRecordsPage(
            service = CampusService.Credits,
            creditSummary = true,
            onBack = onBack,
        )
    }
}

/** 独立学分要求页：拉取 credits 能力，并用成绩记录计算每项已修与剩余学分。 */
@Composable
private fun CampusCreditRequirementsScreen(onBack: () -> Unit) {
    var requirements by remember { mutableStateOf(CampusCreditsStore.load()) }
    var grades by remember { mutableStateOf(CampusGradeStore.load()) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        if (refreshing) return
        refreshing = true
        error = null
        scope.launch {
            try {
                val fresh = fetchRecordsForCapability("credits")
                CampusCreditsStore.save(fresh)
                CampusSyncTime.markSynced(CampusSyncTime.CREDITS)
                requirements = fresh
                if (hasConfiguredRecordsCapability("grades")) {
                    runCatching { fetchRecordsForCapability("grades") }
                        .onSuccess { freshGrades ->
                            CampusGradeStore.save(freshGrades)
                            CampusSyncTime.markSynced(CampusSyncTime.GRADES)
                            grades = freshGrades
                        }
                }
                showToast(CampusStr.creditsUpdated())
            } catch (e: Exception) {
                val message = briefCampusError(CampusStr.refreshFailed, e)
                error = message
                showToast(message)
            } finally {
                refreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        val creditsStale = hasConfiguredRecordsCapability("credits") &&
            CampusSyncTime.isStale(CampusSyncTime.CREDITS)
        val gradesStale = hasConfiguredRecordsCapability("grades") &&
            CampusSyncTime.isStale(CampusSyncTime.GRADES)
        if (creditsStale || gradesStale) {
            refresh()
        }
    }

    DocumentPageScaffold(
        title = CampusService.Credits.title(),
        onBack = onBack,
        recordKey = listOf(requirements, grades, refreshing, error),
        endAction = { alpha, shadow, backdrop ->
            CampusRefreshAction(
                loading = refreshing,
                backdrop = backdrop,
                backdropAlpha = alpha,
                shadowAlpha = shadow,
                contentDescription = CampusStr.refreshCredits(),
                onClick = { refresh() },
            )
        },
    ) { behavior, _ ->
        val colors = NexioTheme.colorScheme
        val progress = remember(requirements, grades) { CampusCredits.requirements(requirements, grades) }
        val groups = remember(progress) { progress.groupBy { it.group } }
        CampusList(behavior) {
            error?.let { message ->
                item(key = "refresh-error") {
                    Card(
                        onClick = {},
                        showIndication = false,
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(16.dp),
                    ) {
                        Text(message, style = NexioTheme.textStyles.body2, color = colors.error)
                    }
                }
            }
            when {
                requirements.isEmpty() -> item(key = "empty") {
                    LazyPageEmptyState(CampusService.Credits.icon, CampusStr.packNoData(), CampusService.Credits.emptyHint())
                }
                else -> {
                    item(key = "credit-requirement-summary") { CreditRequirementSummary(progress) }
                    groups.forEach { [group, items] ->
                        items.forEachIndexed { index, item ->
                            item(key = "credit-req:$group:$index") {
                                Column {
                                    if (index == 0) SmallTitle(text = creditGroupLabel(group))
                                    CreditRequirementRow(item)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun creditGroupLabel(group: String): String {
    val label = when (group) {
        "毕业学分要求" -> CampusStr.creditGroupGraduation
        "公选课学分要求" -> CampusStr.creditGroupPublic
        else -> L(group, group)
    }
    return label()
}

@Composable
private fun CreditRequirementSummary(progress: List<CampusCredits.RequirementProgress>) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val primary = CampusCredits.primary(progress)
    val earned = primary.sumOf { it.earned }
    val required = primary.sumOf { it.required }
    Card(
        onClick = {},
        showIndication = false,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                CampusStr.creditRequirementSummary(
                    CampusCredits.formatCredit(earned),
                    CampusCredits.formatCredit(required),
                ),
                style = styles.title4,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                CampusStr.packResultCount(progress.size),
                style = styles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun CreditRequirementRow(item: CampusCredits.RequirementProgress) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val met = item.remaining <= 1e-9
    Card(
        onClick = {},
        showIndication = false,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    item.title,
                    style = styles.title4,
                    color = colors.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (met) CampusStr.creditsMet() else CampusStr.creditsRemaining(CampusCredits.formatCredit(item.remaining)),
                    style = styles.body2,
                    color = if (met) colors.onSurfaceVariantSummary else colors.error,
                )
            }
            Text(
                CampusStr.creditProgressValue(
                    CampusCredits.formatCredit(item.earned),
                    CampusCredits.formatCredit(item.required),
                ),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (met) colors.primary else colors.onSurface,
            )
        }
    }
}

@Composable
private fun CampusRecordsPage(
    service: CampusService,
    creditSummary: Boolean,
    onBack: () -> Unit,
) {
    var records by remember { mutableStateOf(CampusGradeStore.load()) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val today = todayLocalDate()

    fun refresh() {
        if (refreshing) return
        refreshing = true
        error = null
        scope.launch {
            try {
                val fresh = fetchRecordsForCapability("grades")
                CampusGradeStore.save(fresh)
                CampusSyncTime.markSynced(CampusSyncTime.GRADES)
                records = fresh
                showToast(if (service == CampusService.Credits) CampusStr.creditsUpdated() else CampusStr.gradesUpdated())
            } catch (e: Exception) {
                val message = briefCampusError(CampusStr.refreshFailed, e)
                error = message
                showToast(message)
            } finally {
                refreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        val gradesStale = hasConfiguredRecordsCapability("grades") &&
            CampusSyncTime.isStale(CampusSyncTime.GRADES)
        if (gradesStale) {
            refresh()
        }
    }

    DocumentPageScaffold(
        title = service.title(),
        onBack = onBack,
        recordKey = listOf(service, records, refreshing, error),
        endAction = { alpha, shadow, backdrop ->
            CampusRefreshAction(
                loading = refreshing,
                backdrop = backdrop,
                backdropAlpha = alpha,
                shadowAlpha = shadow,
                contentDescription = CampusStr.refreshGrades(),
                onClick = { refresh() },
            )
        },
    ) { behavior, _ ->
        val colors = NexioTheme.colorScheme
        val sections = remember(records, today) { gradeSections(records, today) }
        CampusList(behavior) {
            error?.let { message ->
                item(key = "refresh-error") {
                    Card(
                        onClick = {},
                        showIndication = false,
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(16.dp),
                    ) {
                        Text(message, style = NexioTheme.textStyles.body2, color = colors.error)
                    }
                }
            }
            when {
                records.isEmpty() -> item(key = "empty") {
                    LazyPageEmptyState(service.icon, CampusStr.packNoData(), service.emptyHint())
                }
                creditSummary -> {
                    item(key = "credit-summary") { CreditSummaryCard(records) }
                    gradeSectionList(sections) { record -> CreditRow(record) }
                }
                else -> gradeSectionList(sections) { record -> GradeRow(record) }
            }
        }
    }
}

private fun LazyListScope.gradeSectionList(
    sections: List<GradeSection>,
    row: @Composable (CampusRecord) -> Unit,
) {
    sections.forEachIndexed { sectionIndex, section ->
        itemsIndexed(section.records, key = { index, _ -> "grade:$sectionIndex:$index" }) { index, record ->
            // 标题和首张卡共用一个列表项，避免叠加列表的 12dp 间距。
            Column {
                if (sectionIndex > 0 && index == 0) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp))
                }
                if (index == 0) SmallTitle(text = section.label)
                row(record)
            }
        }
    }
}

@Composable
private fun GradeRow(record: CampusRecord) {
    val score = CampusCredits.scoreOf(record)
    RecordRow(
        record = record,
        trailing = score.takeIf { it.isNotBlank() },
        trailingFontSize = 20.sp,
        failed = CampusCredits.isFailed(score),
        metaExcludedPrefixes = listOf("成绩 ", "Score ", "Grade ", "学期 ", "Term "),
    )
}

@Composable
private fun CreditRow(record: CampusRecord) {
    val trailing = CampusCredits.creditsOf(record)?.let { CampusStr.creditsValue(CampusCredits.formatCredit(it)) }
    RecordRow(
        record = record,
        trailing = trailing,
        trailingFontSize = 17.sp,
        failed = CampusCredits.isFailed(CampusCredits.scoreOf(record)),
        metaExcludedPrefixes = listOf("学分 ", "Credits ", "Credit ", "学期 ", "Term "),
    )
}

@Composable
private fun RecordRow(
    record: CampusRecord,
    trailing: String?,
    trailingFontSize: TextUnit,
    failed: Boolean,
    metaExcludedPrefixes: List<String>,
) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val meta = record.details.filterNot { detail ->
        metaExcludedPrefixes.any { detail.startsWith(it) }
    }.joinToString(" · ")
    Card(
        onClick = {},
        showIndication = false,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    record.title,
                    style = styles.title4,
                    color = colors.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (meta.isNotBlank()) {
                    Text(
                        meta,
                        style = styles.body2,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                Text(
                    trailing,
                    fontSize = trailingFontSize,
                    fontWeight = FontWeight.SemiBold,
                    color = if (failed) colors.error else colors.primary,
                )
            }
        }
    }
}

@Composable
private fun CreditSummaryCard(records: List<CampusRecord>) {
    val summary = remember(records) { CampusCredits.summarize(records) }
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    Card(
        onClick = {},
        showIndication = false,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                CampusStr.creditsEarnedOfTotal(
                    CampusCredits.formatCredit(summary.earned),
                    CampusCredits.formatCredit(summary.total),
                ),
                style = styles.title4,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    CampusStr.gradesCount(summary.courseCount),
                    style = styles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
                if (summary.failedCount > 0) {
                    Text(
                        CampusStr.creditsFailedCount(summary.failedCount),
                        style = styles.footnote1,
                        color = colors.error,
                    )
                }
            }
        }
    }
}

internal data class GradeSection(
    val label: String,
    val term: CampusTerm,
    val records: List<CampusRecord>,
)

internal fun gradeSections(records: List<CampusRecord>, today: LocalDate): List<GradeSection> {
    val current = CampusTerm.of(today)
    data class Bucket(val label: String, val term: CampusTerm, val records: MutableList<CampusRecord>)
    val buckets = LinkedHashMap<String, Bucket>()
    for (record in records) {
        val raw = recordTerm(record)
        val term = parseGradeTerm(raw) ?: current
        val label = raw.ifEmpty { term.label() }
        val key = "$label|${term.year}|${term.season}"
        buckets.getOrPut(key) { Bucket(label, term, ArrayList()) }.records += record
    }
    return buckets.values.sortedByDescending { it.term }.map { GradeSection(it.label, it.term, it.records) }
}

internal fun parseGradeTerm(raw: String): CampusTerm? {
    val text = raw.trim()
    if (text.isEmpty()) return null
    academicTermRegex.find(text)?.let { match ->
        val startYear = match.groupValues[1].toIntOrNull() ?: return@let
        val semester = semesterOf(match.groupValues[3]) ?: return@let
        return if (semester == 1) {
            CampusTerm(startYear, CampusTerm.Season.AutumnWinter)
        } else {
            CampusTerm(startYear + 1, CampusTerm.Season.SpringSummer)
        }
    }
    singleTermRegex.find(text)?.let { match ->
        val year = match.groupValues[1].toIntOrNull() ?: return@let
        val semester = semesterOf(match.groupValues[2]) ?: return@let
        return if (semester == 1) {
            CampusTerm(year, CampusTerm.Season.AutumnWinter)
        } else {
            CampusTerm(year + 1, CampusTerm.Season.SpringSummer)
        }
    }
    return null
}

private fun semesterOf(raw: String): Int? = when (raw) {
    "1", "一" -> 1
    "2", "二" -> 2
    else -> null
}

private fun recordTerm(record: CampusRecord): String =
    record.value("term", listOf("学期", "Term", "学年学期"))

private val academicTermRegex =
    Regex("""(\d{4})\s*[-–—~至/]\s*(\d{4})\D*?(?:第)?\s*([12一二])\s*(?:学期)?""")
private val singleTermRegex =
    Regex("""(\d{4})\D+?(?:第)?\s*([12一二])\s*(?:学期)?""")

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
    for ((pack, spec, credentials) in packs) {
        val records = withContext(ioDispatcher) {
            runtime.loadRecords(pack, spec, credentials)
        }
        val items = CampusExamSync.toAgendaItems(pack.id, records)
        viewModel.replaceAgendaPrefix(CampusExamSync.prefixFor(pack.id), items)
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
 * 用声明式功能包的 timetable 能力同步课表并写入选中课表。
 * 首次同步整表覆盖；后续同步只更新同步课程，保留手动添加的课程及备注等用户修改。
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
    val firstSync = !CampusUpdateStore.hasSynced(writeId)
    val [synced, result] = try {
        withContext(ioDispatcher) {
            CampusPackRuntime().syncTimetable(
                source.pack,
                source.credentials,
                existingCourses = if (firstSync) emptyList() else oldCourses,
            )
        }
    } catch (e: CancellationException) {
        throw e
    }
    writeScheduleCourses(courseViewModel, scheduleViewModel, writeId, synced)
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
        CampusUpdateStore.markUpdated(CampusUpdateStore.diff(oldCourses, synced), scheduleId = writeId)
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
