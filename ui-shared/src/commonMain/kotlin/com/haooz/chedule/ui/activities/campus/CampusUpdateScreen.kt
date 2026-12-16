package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.campus.CampusCourseDiff
import com.haooz.chedule.data.campus.CampusLibraryScriptSource
import com.haooz.chedule.data.campus.CampusUpdateState
import com.haooz.chedule.data.campus.CampusUpdateStore
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.school.AiDockRepository
import com.haooz.chedule.data.school.ScriptRepository
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.getStringOrNull
import com.haooz.chedule.data.util.localDateTimeAt
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.ImportStr
import com.haooz.chedule.ui.activities.eduimport.applyComboSchedule
import com.haooz.chedule.ui.activities.eduimport.applyImportedScheduleConfig
import com.haooz.chedule.ui.activities.eduimport.applyPresetTimeSlots
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.LazyPageEmptyState
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.web.LocalWebHostFactory
import com.haooz.chedule.ui.web.WebHostConfig
import com.haooz.chedule.ui.web.WebHostEvents
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.chedule.viewmodel.scheduleViewModel
import com.haooz.chedule.viewmodel.settingsViewModel
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.dropdown.DropdownEntry
import com.haooz.nexioui.dropdown.DropdownItem
import com.haooz.nexioui.dropdown.OptionDropdownMenu
import com.haooz.nexioui.divider.HorizontalDivider
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.window.isTabletWidth
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.datetime.number

internal object CampusUpdateRuntime {
    var screenVisible by mutableStateOf(false)
}

private sealed interface AutoUpdateStatus {
    data object Running : AutoUpdateStatus
    data class Waiting(val message: String) : AutoUpdateStatus
}

/** 校园「更新」页：展示上次更新时间/变化，可设置自动更新频率，并自动执行脚本库脚本更新课表。 */
@Composable
internal fun CampusUpdateScreen(viewModel: CourseViewModel, onBack: () -> Unit) {
    var source by remember { mutableStateOf<CampusUpdateSource?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var state by remember { mutableStateOf(CampusUpdateStore.load()) }
    var running by remember { mutableStateOf(false) }
    var autoStarted by remember { mutableStateOf(false) }
    var sessionId by remember { mutableIntStateOf(0) }
    var runError by remember { mutableStateOf<String?>(null) }
    val scheduleViewModel = scheduleViewModel()
    val scheduleNames by scheduleViewModel.scheduleNames.collectAsState()
    val currentScheduleName by scheduleViewModel.currentScheduleName.collectAsState()

    DisposableEffect(Unit) {
        CampusUpdateRuntime.screenVisible = true
        onDispose { CampusUpdateRuntime.screenVisible = false }
    }

    LaunchedEffect(Unit) {
        // 课表来源优先脚本库脚本，其次声明式功能包的 timetable 能力
        val resolved = resolveUpdateSource()
        source = resolved
        state = CampusUpdateStore.load()
        loaded = true
    }

    LaunchedEffect(loaded, scheduleNames, currentScheduleName) {
        if (!loaded) return@LaunchedEffect
        val validTarget = state.targetScheduleId.takeIf { it in scheduleNames }
            ?: currentScheduleName.takeIf { it in scheduleNames }
            ?: scheduleNames.firstOrNull()
            ?: ""
        if (validTarget.isNotEmpty() && state.targetScheduleId != validTarget) {
            CampusUpdateStore.setTargetSchedule(validTarget)
            state = CampusUpdateStore.load()
        }
        if (!autoStarted && source != null) {
            autoStarted = true
            val latest = CampusUpdateStore.load()
            if (CampusUpdateStore.needsUpdate(latest)) {
                sessionId += 1
                running = true
            }
        }
    }

    DocumentPageScaffold(
        title = CampusService.Update.title(),
        onBack = onBack,
        recordKey = listOf(source?.packId, loaded),
    ) { behavior, _ ->
        val current = source
        when {
            !loaded -> Unit
            current == null -> CampusList(behavior) {
                item(key = "no_source") {
                    LazyPageEmptyState(
                        CampusService.Update.icon,
                        CampusStr.updateNoSourceTitle(),
                        CampusStr.updateNoSourceHint(),
                    )
                }
            }
            else -> CampusList(behavior) {
                item(key = "overview") {
                    UpdateOverviewCard(current, state)
                }
                if (scheduleNames.isNotEmpty()) {
                    item(key = "target") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            insideMargin = PaddingValues(0.dp),
                            showIndication = false,
                        ) {
                            OptionDropdownMenu(
                                title = CampusStr.updateTargetTitle(),
                                entry = DropdownEntry(
                                    items = scheduleNames.map { scheduleId ->
                                        DropdownItem(
                                            text = scheduleId,
                                            selected = scheduleId == state.targetScheduleId.ifBlank { currentScheduleName },
                                            onClick = {
                                                CampusUpdateStore.setTargetSchedule(scheduleId)
                                                state = CampusUpdateStore.load()
                                            },
                                        )
                                    },
                                ),
                                enabled = !running,
                                collapseOnSelection = true,
                            )
                        }
                    }
                }
                runError?.let { message ->
                    item(key = "run-error") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            insideMargin = PaddingValues(16.dp),
                            showIndication = false,
                        ) {
                            Text(message, style = NexioTheme.textStyles.body2, color = NexioTheme.colorScheme.error)
                        }
                    }
                }
                if (!running) {
                    item(key = "start") {
                        Card(
                            onClick = {
                                runError = null
                                sessionId += 1
                                running = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            insideMargin = PaddingValues(16.dp),
                            showIndication = true,
                        ) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = CampusStr.updateNow(),
                                    style = NexioTheme.textStyles.title4,
                                    fontWeight = FontWeight.SemiBold,
                                    color = NexioTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                } else {
                    item(key = "runner") {
                        key(sessionId) {
                            val targetScheduleId = state.targetScheduleId.ifBlank { currentScheduleName }
                            val onDone = {
                                state = CampusUpdateStore.load()
                                running = false
                            }
                            when (current) {
                                is CampusUpdateSource.Script -> AutoUpdateRunner(
                                    source = current.source,
                                    targetScheduleId = targetScheduleId,
                                    courseViewModel = viewModel,
                                    onDone = onDone,
                                    onError = { message -> runError = message },
                                )
                                is CampusUpdateSource.Pack -> PackAutoUpdateRunner(
                                    source = current.configured,
                                    targetScheduleId = targetScheduleId,
                                    courseViewModel = viewModel,
                                    onDone = onDone,
                                    onError = { message -> runError = message },
                                )
                            }
                        }
                    }
                }
                item(key = "interval") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp),
                        showIndication = false,
                    ) {
                        OptionDropdownMenu(
                            title = CampusStr.updateIntervalTitle(),
                            entry = DropdownEntry(
                                items = CampusUpdateStore.intervalOptions.map { hours ->
                                    DropdownItem(
                                        text = CampusStr.updateIntervalLabel(hours),
                                        selected = hours == state.intervalHours,
                                        onClick = {
                                            CampusUpdateStore.setIntervalHours(hours)
                                            state = CampusUpdateStore.load()
                                        },
                                    )
                                },
                            ),
                            collapseOnSelection = true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateOverviewCard(source: CampusUpdateSource, state: CampusUpdateState) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val hasHistory = state.lastUpdatedAt > 0L
    val lastText = if (hasHistory) formatTimestamp(state.lastUpdatedAt) else CampusStr.updateNever()
    val changesText = when {
        !hasHistory -> CampusStr.updateNever()
        state.lastAdded == 0 && state.lastRemoved == 0 && state.lastChanged == 0 -> CampusStr.updateNoChanges()
        else -> CampusStr.updateChanges(state.lastAdded, state.lastRemoved, state.lastChanged)
    }
    val nextText = when {
        state.intervalHours <= 0 -> CampusStr.updateManualMode()
        !hasHistory -> CampusStr.updateNextPending()
        else -> formatTimestamp(CampusUpdateStore.nextUpdateAt(state) ?: 0L)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        showIndication = false,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = CampusStr.updateSource(),
                style = styles.title4,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                text = source.displayName(),
                style = styles.footnote1,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            HorizontalDivider(color = colors.outline.copy(alpha = 0.2f))
            UpdateInfoRow(CampusStr.updateLastTime(), lastText)
            UpdateInfoRow(CampusStr.updateLastChanges(), changesText)
            if (state.lastTotal > 0) {
                UpdateInfoRow(CampusStr.updateCoursesTotal(state.lastTotal), "")
            }
            UpdateInfoRow(CampusStr.updateNext(), nextText)
        }
    }
}

@Composable
private fun UpdateInfoRow(label: String, value: String) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = styles.body2,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (value.isNotBlank()) {
            Text(
                text = value,
                style = styles.body2,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
internal fun AutoUpdateRunner(
    source: CampusLibraryScriptSource,
    targetScheduleId: String,
    courseViewModel: CourseViewModel,
    onDone: () -> Unit,
    hidden: Boolean = false,
    onWaiting: () -> Unit = {},
    onError: (String) -> Unit = {},
) {
    val webHostFactory = LocalWebHostFactory.current
    if (webHostFactory == null) {
        // 当前平台没有网页宿主：明确报错并结束本次运行，避免页面停在“更新中”
        LaunchedEffect(Unit) {
            onError(CampusStr.updateWebUnavailable())
            onDone()
        }
        if (!hidden) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(16.dp),
                showIndication = false,
            ) {
                Text(
                    text = CampusStr.updateWebUnavailable(),
                    style = NexioTheme.textStyles.body2,
                    color = NexioTheme.colorScheme.error,
                )
            }
        }
        return
    }
    val scheduleViewModel = scheduleViewModel()
    val settingsViewModel = settingsViewModel()
    val scheduleNames by scheduleViewModel.scheduleNames.collectAsState()
    val currentScheduleName by scheduleViewModel.currentScheduleName.collectAsState()
    val targetScheduleRef = rememberUpdatedState(targetScheduleId.ifBlank { currentScheduleName })

    var status by remember(source.scriptPath) { mutableStateOf<AutoUpdateStatus>(AutoUpdateStatus.Running) }
    val waitingNotified = remember(source.scriptPath) { mutableStateOf(false) }
    fun notifyWaiting() {
        if (!waitingNotified.value) {
            waitingNotified.value = true
            onWaiting()
        }
    }
    var scriptText by remember(source.scriptPath) { mutableStateOf<String?>(null) }
    val completed = remember(source.scriptPath) { mutableStateOf(false) }
    val pageFinished = remember(source.scriptPath) { mutableStateOf(false) }
    val loadKey = remember(source.scriptPath) { mutableIntStateOf(0) }
    val lastInjectedKey = remember(source.scriptPath) { mutableIntStateOf(-1) }
    val imported = remember(source.scriptPath) { mutableStateOf(false) }
    var pendingDiff by remember(source.scriptPath) { mutableStateOf<CampusCourseDiff?>(null) }

    LaunchedEffect(source.scriptPath, source.assetJsPath) {
        val text = withContext(ioDispatcher) {
            ScriptRepository(ScriptRepository.getRepoUrl())
                .ensureScript(source.resourceFolder, source.assetJsPath, source.adapterSource)
                ?.readText()
                ?: runCatching {
                    AiDockRepository.shared.ensureScript(source.assetJsPath)?.readText()
                }.getOrNull()
        }
        scriptText = text
        if (text == null) {
            status = AutoUpdateStatus.Waiting(CampusStr.updateNoScript())
            notifyWaiting()
        }
    }

    val hostPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
    val isDesktop = isTabletWidth()

    fun importCourses(courses: List<Course>) {
        val repository = CourseRepository.getInstance()
        val writeId = targetScheduleRef.value.ifBlank { repository.getCurrentScheduleId() }
        val oldCourses = runCatching { repository.getCoursesForSchedule(writeId) }.getOrDefault(emptyList())
        if (writeId.isNotBlank() && writeId != currentScheduleName) {
            scheduleViewModel.saveCoursesToSchedule(writeId, courses)
        } else {
            courseViewModel.replaceCourses(courses)
        }
        scheduleViewModel.refreshScheduleList()
        pendingDiff = CampusUpdateStore.diff(oldCourses, courses)
        imported.value = true
        showToast(ImportStr.coursesSavedN(courses.size))
    }

    fun applyImportedConfig() {
        val prefs = AppStorage.store("edu_import_prefs")
        val targetScheduleId = prefs.getStringOrNull("target_schedule_id")
        if (prefs.getStringOrNull("preset_time_slots") != null) {
            applyPresetTimeSlots(settingsViewModel, scheduleViewModel, targetScheduleId)
        }
        val hasStartDate = prefs.getStringOrNull("semester_start_date") != null
        val hasTotalWeeks = prefs.getInt("semester_total_weeks", -1) > 0
        val hasClassDuration = prefs.getInt("default_class_duration", -1) > 0
        val hasBreakDuration = prefs.getInt("default_break_duration", -1) > 0
        val hasFirstDayOfWeek = prefs.getInt("first_day_of_week", -1) > 0
        if (hasStartDate || hasTotalWeeks || hasClassDuration ||
            hasBreakDuration || hasFirstDayOfWeek
        ) {
            applyImportedScheduleConfig(courseViewModel, scheduleViewModel)
        }
        if (prefs.getStringOrNull("combo_schedule") != null) {
            applyComboSchedule(settingsViewModel, courseViewModel, scheduleViewModel, targetScheduleId)
        }
    }

    val events = remember(source.scriptPath) {
        WebHostEvents(
            onProgress = { progress ->
                if (progress >= 0.99f) {
                    if (!pageFinished.value) {
                        pageFinished.value = true
                        loadKey.intValue += 1
                    }
                } else if (progress < 0.9f) {
                    pageFinished.value = false
                }
            },
            onAlert = { title, content, _, onResult ->
                if (!completed.value) {
                    val combined = "$title $content"
                    if (combined.contains("失败") || combined.contains("错误") ||
                        combined.contains("失效") || combined.contains("找不到") ||
                        combined.contains("无法")
                    ) {
                        status = AutoUpdateStatus.Waiting(content.ifBlank { title })
                        notifyWaiting()
                    }
                }
                onResult(true)
            },
            onPrompt = { _, _, defaultText, _, onResult -> onResult(defaultText) },
            onSingleSelection = { _, items, defaultIndex, onResult ->
                val index = defaultIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
                onResult(if (items.isEmpty()) null else index)
            },
            onCoursesImported = { courses -> importCourses(courses) },
            onTaskCompleted = {
                applyImportedConfig()
                if (!completed.value) {
                    completed.value = true
                    pendingDiff?.let { CampusUpdateStore.markUpdated(it) }
                    onDone()
                }
            },
        )
    }

    val webHost = webHostFactory(
        WebHostConfig(
            importUrl = source.importUrl,
            assetJsPath = source.assetJsPath,
            resourceFolder = source.resourceFolder,
            isDesktopMode = isDesktop,
            contentTopPadding = 0.dp,
            contentBottomPadding = 0.dp,
            schoolName = source.adapterName,
            scheduleNames = scheduleNames,
            currentScheduleName = targetScheduleId.ifBlank { currentScheduleName },
            adapterSource = source.adapterSource,
        ),
        events,
    )

    LaunchedEffect(loadKey.intValue, scriptText) {
        val script = scriptText ?: return@LaunchedEffect
        if (completed.value || loadKey.intValue <= 0) return@LaunchedEffect
        if (lastInjectedKey.intValue == loadKey.intValue) return@LaunchedEffect
        lastInjectedKey.intValue = loadKey.intValue
        status = AutoUpdateStatus.Running
        val tableId = targetScheduleRef.value
        if (tableId.isNotBlank()) webHost.setImportTableId(tableId)
        val prefix = if (tableId.isNotBlank()) "window.currentTableId = ${jsStringLiteral(tableId)};\n" else ""
        webHost.evaluateJavascript(prefix + script)
    }

    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    if (hidden) {
        Box(Modifier.fillMaxSize()) {
            webHost.Content(Modifier.fillMaxSize())
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            showIndication = false,
        ) {
            Text(
                text = when (val current = status) {
                    is AutoUpdateStatus.Running -> CampusStr.updateRunning()
                    is AutoUpdateStatus.Waiting -> current.message.ifBlank { CampusStr.updateNeedLogin() }
                },
                style = styles.body2,
                color = colors.onSurface,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface),
        ) {
            webHost.Content(Modifier.fillMaxSize())
        }
    }
}

/** 用声明式功能包的 timetable 能力更新课表；不需要 WebView，桌面等平台也能自动更新。 */
@Composable
internal fun PackAutoUpdateRunner(
    source: ConfiguredTimetablePack,
    targetScheduleId: String,
    courseViewModel: CourseViewModel,
    onDone: () -> Unit,
    hidden: Boolean = false,
    onError: (String) -> Unit = {},
) {
    val scheduleViewModel = scheduleViewModel()
    val completed = remember(source.pack.id) { mutableStateOf(false) }

    LaunchedEffect(source.pack.id, targetScheduleId) {
        if (completed.value) return@LaunchedEffect
        try {
            val result = syncTimetableFromPack(
                courseViewModel = courseViewModel,
                scheduleViewModel = scheduleViewModel,
                source = source,
                targetScheduleId = targetScheduleId,
            )
            if (!hidden) showToast(ImportStr.coursesSavedN(result.courseCount))
            completed.value = true
            onDone()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            completed.value = true
            onError(e.message ?: e.toString())
            onDone()
        }
    }

    if (hidden) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        showIndication = false,
    ) {
        Text(
            text = CampusStr.updateRunning(),
            style = NexioTheme.textStyles.body2,
            color = NexioTheme.colorScheme.onSurface,
        )
    }
}

private fun formatTimestamp(epochMillis: Long): String {
    if (epochMillis <= 0L) return ""
    val time = localDateTimeAt(epochMillis)
    fun Int.pad2() = toString().padStart(2, '0')
    return "${time.year}-${time.month.number.pad2()}-${time.day.pad2()} " +
        "${time.hour.pad2()}:${time.minute.pad2()}"
}

private fun jsStringLiteral(value: String): String = buildString {
    append('"')
    for (c in value) {
        when (c) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\u2028' -> append("\\u2028")
            '\u2029' -> append("\\u2029")
            else -> append(c)
        }
    }
    append('"')
}
