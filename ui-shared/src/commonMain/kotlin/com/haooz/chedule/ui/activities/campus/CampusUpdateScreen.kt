package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.campus.CampusCourseDiff
import com.haooz.chedule.data.campus.CampusUpdateState
import com.haooz.chedule.data.campus.CampusUpdateStore
import com.haooz.chedule.data.platform.DisplayLang
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.ImportStr
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.LazyPageEmptyState
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.chedule.viewmodel.scheduleViewModel
import com.haooz.chedule.viewmodel.settingsViewModel
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.dropdown.DropdownEntry
import com.haooz.nexioui.dropdown.DropdownItem
import com.haooz.nexioui.dropdown.OptionDropdownMenu
import com.haooz.nexioui.divider.HorizontalDivider
import com.haooz.nexioui.theme.NexioTheme
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.alpha
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.coroutines.CompletableDeferred
import com.haooz.chedule.data.campus.CampusAccount
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.overlaydialog.OverlayDialog

internal object CampusUpdateRuntime {
    var screenVisible by mutableStateOf(false)
    /** 自动更新频率（小时）；0 = 仅手动，不常驻后台更新器。与 CampusUpdateStore 保持同步。 */
    var intervalHours by mutableStateOf(CampusUpdateStore.savedIntervalHours())
}

/** 校园「更新」页：展示上次更新时间/变化，可设置自动更新频率，并自动同步功能包课表。 */
@Composable
internal fun CampusUpdateScreen(viewModel: CourseViewModel, onBack: () -> Unit) {
    var source by remember { mutableStateOf<CampusAccount?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var state by remember { mutableStateOf(CampusUpdateStore.load()) }
    var running by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<CompletableDeferred<Boolean>?>(null) }
    var summary by remember { mutableStateOf("") }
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
        val resolved = resolveUpdateSource()
        source = resolved
        state = CampusUpdateStore.load()
        CampusUpdateRuntime.intervalHours = CampusUpdateStore.savedIntervalHours()
        loaded = true
    }

    LaunchedEffect(loaded, scheduleNames, currentScheduleName) {
        if (!loaded) return@LaunchedEffect
        if (scheduleNames.isEmpty()) return@LaunchedEffect
        if (state.targetScheduleId.isNotBlank() && state.targetScheduleId !in scheduleNames) {
            runError = CampusStr.sourceChanged()
            return@LaunchedEffect
        }
        val validTarget = state.targetScheduleId.takeIf { it in scheduleNames }
            ?: currentScheduleName.takeIf { it in scheduleNames }
            ?: scheduleNames.firstOrNull()
            ?: ""
        if (validTarget.isNotEmpty() && state.targetScheduleId != validTarget) {
            CampusUpdateStore.setTargetSchedule(validTarget)
            state = CampusUpdateStore.load()
        }
        if (!autoStarted && source?.temporary == false) {
            autoStarted = true
            val latest = CampusUpdateStore.load()
            if (CampusUpdateStore.needsUpdate(latest) &&
                CampusUpdateStore.isBoundTo(checkNotNull(source).source, validTarget)
            ) {
                sessionId += 1
                running = true
            }
        }
    }

    DocumentPageScaffold(
        title = CampusService.Update.title(),
        onBack = onBack,
        recordKey = listOf(source?.pack?.id, loaded),
    ) { behavior, backdrop ->
        val current = source
        fun respond(approved: Boolean) {
            pending?.complete(approved)
            pending = null
        }
        OverlayDialog(
            title = CampusStr.overwriteTitle(),
            summary = summary,
            show = pending != null,
            liquidGlassBackdrop = backdrop,
            onDismissRequest = { respond(false) },
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FlatTextButton(text = CampusStr.overwriteCancel(), onClick = { respond(false) }, modifier = Modifier.weight(1f))
                FlatTextButton(
                    text = CampusStr.overwriteConfirm(), onClick = { respond(true) },
                    colors = ButtonDefaults.textButtonColorsPrimary(), modifier = Modifier.weight(1f),
                )
            }
        }
        // 执行器不能挂在懒列表项上，否则滚出屏幕后会取消任务或重复请求。
        if (running && current != null) {
            val target = state.targetScheduleId
            key(sessionId) {
                PackAutoUpdateRunner(
                    source = current,
                    manual = manual,
                    targetScheduleId = target,
                    courseViewModel = viewModel,
                    hidden = true,
                    onDone = { state = CampusUpdateStore.load(); running = false },
                    onError = { runError = it },
                    confirm = { count ->
                        val answer = CompletableDeferred<Boolean>()
                        summary = CampusStr.overwriteBody(target, count)
                        pending = answer
                        try { answer.await() } finally { if (pending === answer) pending = null }
                    },
                    showResult = true,
                )
            }
        }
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
                                                runError = null
                                                CampusUpdateStore.setTargetSchedule(scheduleId)
                                                state = CampusUpdateStore.load()
                                            },
                                        )
                                    },
                                ),
                                enabled = !running,
                                collapseOnSelection = true,
                                liquidGlassBackdrop = backdrop,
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
                if (running) {
                    item(key = "runner") {
                        Text(CampusStr.updateRunning(), modifier = Modifier.padding(16.dp))
                    }
                }
                if (!current.temporary) item(key = "interval") {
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
                                            CampusUpdateRuntime.intervalHours = hours
                                            state = CampusUpdateStore.load()
                                        },
                                    )
                                },
                            ),
                            collapseOnSelection = true,
                            liquidGlassBackdrop = backdrop,
                        )
                    }
                }
                if (!running) {
                    item(key = "start") {
                        FlatTextButton(
                            text = CampusStr.updateNow(),
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            cornerRadius = 20.dp,
                            minHeight = 48.dp,
                            onClick = {
                                if (state.targetScheduleId !in scheduleNames) {
                                    runError = CampusStr.sourceChanged()
                                    return@FlatTextButton
                                }
                                runError = null
                                sessionId += 1
                                manual = true
                                running = true
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateOverviewCard(source: CampusAccount, state: CampusUpdateState) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val hasHistory = state.lastUpdatedAt > 0L &&
        CampusUpdateStore.isBoundTo(source.source, state.targetScheduleId)
    val lastText = if (hasHistory) campusTimestamp(state.lastUpdatedAt) else CampusStr.updateNever()
    val changesText = when {
        !hasHistory -> CampusStr.updateNever()
        state.lastAdded == 0 && state.lastRemoved == 0 && state.lastChanged == 0 -> CampusStr.updateNoChanges()
        else -> CampusStr.updateChanges(state.lastAdded, state.lastRemoved, state.lastChanged)
    }
    val nextText = when {
        state.intervalHours <= 0 -> CampusStr.updateManualMode()
        !hasHistory -> CampusStr.updateNextPending()
        else -> campusTimestamp(CampusUpdateStore.nextUpdateAt(state) ?: 0L)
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
                text = source.pack.name.resolve(DisplayLang.tag).ifBlank { source.pack.id } +
                    if (source.temporary) " · " + CampusStr.packDebugActive() else "",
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

/** 用声明式功能包的 timetable 能力更新课表；不需要 WebView，桌面等平台也能自动更新。 */
@Composable
internal fun PackAutoUpdateRunner(
    source: CampusAccount,
    targetScheduleId: String,
    courseViewModel: CourseViewModel,
    onDone: () -> Unit,
    manual: Boolean = false,
    hidden: Boolean = false,
    showResult: Boolean = !hidden,
    confirm: suspend (Int) -> Boolean = { false },
    onError: (String) -> Unit = {},
) {
    val scheduleViewModel = scheduleViewModel()
    val settingsViewModel = settingsViewModel()
    val completed = remember(source.pack.id) { mutableStateOf(false) }

    LaunchedEffect(source.pack.id, targetScheduleId) {
        if (completed.value) return@LaunchedEffect
        try {
            val result = syncTimetableFromPack(
                courseViewModel = courseViewModel,
                scheduleViewModel = scheduleViewModel,
                source = source,
                manual = manual,
                targetScheduleId = targetScheduleId,
                settingsViewModel = settingsViewModel,
                confirm = { count -> withContext(kotlinx.coroutines.Dispatchers.Main) { confirm(count) } },
            )
            val newSchedule = result?.newScheduleId
            if (newSchedule != null) showToast(CampusStr.switchedSemester(newSchedule))
            else if (showResult && result != null) showToast(ImportStr.coursesSavedN(result.courseCount))
            completed.value = true
            onDone()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            completed.value = true
            NexioLog.w("CampusSync", "${source.pack.id} ${campusSyncTrace(e)}")
            onError(safeCampusReason(e, source.credentials.values))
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

private data class HiddenUpdateRun(
    val source: CampusAccount,
    val targetScheduleId: String,
    val id: Int,
)

/**
 * 校园课表更新入口：不打开「课表更新」页也会工作，但不做定时轮询。
 * 仅在应用回到前台（resumeCount 变化）或设置/页面状态变化时判断一次：
 * 当前时间距离上次更新已达到设定频率就立即后台同步，直接走功能包运行时，不依赖 WebView。
 */
@Composable
internal fun CampusAutoUpdateHost(courseViewModel: CourseViewModel, resumeCount: Int) {
    val intervalHours = CampusUpdateRuntime.intervalHours
    // 仅手动模式不常驻：不启动检查、也不保留任何后台更新状态
    if (intervalHours <= 0) return
    val scheduleVm = scheduleViewModel()
    val scheduleNames by scheduleVm.scheduleNames.collectAsState()
    val currentScheduleName by scheduleVm.currentScheduleName.collectAsState()
    var request by remember { mutableStateOf<HiddenUpdateRun?>(null) }
    var nextRunId by remember { mutableIntStateOf(0) }

    LaunchedEffect(resumeCount, intervalHours, scheduleNames, currentScheduleName, CampusUpdateRuntime.screenVisible) {
        if (CampusUpdateRuntime.screenVisible || request != null) return@LaunchedEffect
        val now = Clock.System.now().toEpochMilliseconds()
        val state = CampusUpdateStore.load()
        if (!CampusUpdateStore.needsUpdate(state, now)) return@LaunchedEffect
        val source = withContext(ioDispatcher) { runCatching { resolveUpdateSource() }.getOrNull() }
            ?: return@LaunchedEffect
        val target = state.targetScheduleId.takeIf { it in scheduleNames } ?: return@LaunchedEffect
        if (source.temporary || !CampusUpdateStore.isBoundTo(source.source, target)) return@LaunchedEffect
        request = HiddenUpdateRun(source, target, nextRunId++)
    }

    val run = request
    if (run != null) {
        LaunchedEffect(run.id) {
            delay(180_000L)
            if (request?.id == run.id) request = null
        }
        Box(Modifier.size(1.dp).alpha(0f)) {
            key(run.id) {
                val clear = { if (request?.id == run.id) request = null }
                PackAutoUpdateRunner(
                    source = run.source,
                    targetScheduleId = run.targetScheduleId,
                    courseViewModel = courseViewModel,
                    hidden = true,
                    onDone = clear,
                )
            }
        }
    }
}
