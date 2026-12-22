package com.haooz.chedule.ui.activities

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.caldav.CALDAV_COURSE_ID_PREFIX
import com.haooz.chedule.data.caldav.CalDavCalendar
import com.haooz.chedule.data.caldav.CalDavClient
import com.haooz.chedule.data.caldav.CalDavCourseMerger
import com.haooz.chedule.data.caldav.CalDavErrorKind
import com.haooz.chedule.data.caldav.CalDavException
import com.haooz.chedule.data.caldav.CalDavImportState
import com.haooz.chedule.data.caldav.CalDavImportStore
import com.haooz.chedule.data.caldav.expandIcsEvents
import com.haooz.chedule.data.caldav.formatCalDavUtcStamp
import com.haooz.chedule.data.caldav.mapOccurrencesToCourses
import com.haooz.chedule.data.caldav.mondayOf
import com.haooz.chedule.data.caldav.parseIcsEvents
import com.haooz.chedule.data.campus.CampusCourseDiff
import com.haooz.chedule.data.campus.CampusUpdateStore
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.util.atStartOfDay
import com.haooz.chedule.data.util.formatDateTimeMinute
import com.haooz.chedule.data.util.formatSlashDate
import com.haooz.chedule.data.util.localDateTimeAt
import com.haooz.chedule.data.util.minusDays
import com.haooz.chedule.data.util.plusDays
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.data.util.weeksBetween
import com.haooz.chedule.i18n.CalDavStr
import com.haooz.chedule.ui.activities.campus.writeScheduleCourses
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.chedule.viewmodel.ScheduleViewModel
import com.haooz.chedule.viewmodel.courseViewModel
import com.haooz.chedule.viewmodel.scheduleViewModel
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.cardexpand.CardExpand
import com.haooz.nexioui.dropdown.DropdownEntry
import com.haooz.nexioui.dropdown.DropdownItem
import com.haooz.nexioui.dropdown.OptionDropdownMenu
import com.haooz.nexioui.nativetextfield.NativeTextField
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.scrolledge.scrollEdge
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.switch.Switch
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.softglass.backdrop.GlassBackdrop
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.milliseconds

private fun calDavErrorText(e: Throwable): String = when (e) {
    is CalDavException -> CalDavStr.errorText(e.kind.name, calDavFailureDetail(e))
    else -> CalDavStr.errorText(null, e.message.orEmpty())
}

/** CalDAV 页底部悬浮「开始导入」按钮状态：页面写入，路由 overlay 绘制。 */
class CalDavBottomActionState {
    var busy by mutableStateOf<String?>(null)
    var enabled by mutableStateOf(false)
    var onClick: (() -> Unit)? = null
    /** 右上角连接状态：成功后显示对勾，测试中/失败显示播放图标。 */
    var connected by mutableStateOf(false)
    var onTestConnection: (() -> Unit)? = null
}

/** CalDAV 导入设置页：服务器配置 → 测试连接 → 日历选择 → 导入预览 → 定时导入。 */
@Composable
internal fun CalDavImportScreen(
    scrollBehavior: SharedScrollBehavior? = null,
    liquidGlassBackdrop: GlassBackdrop? = null,
    bottomAction: CalDavBottomActionState? = null,
    courseVm: CourseViewModel = courseViewModel(),
    scheduleVm: ScheduleViewModel = scheduleViewModel(),
) {
    val scope = rememberCoroutineScope()
    val fallbackBottomAction = remember { CalDavBottomActionState() }
    val action = bottomAction ?: fallbackBottomAction
    val scheduleNames by scheduleVm.scheduleNames.collectAsState()
    val currentScheduleName by scheduleVm.currentScheduleName.collectAsState()

    var state by remember { mutableStateOf(CalDavImportStore.load()) }
    var serverUrl by remember { mutableStateOf(state.serverUrl) }
    var username by remember { mutableStateOf(state.username) }
    var password by remember { mutableStateOf(state.password) }

    var testing by remember { mutableStateOf(false) }
    var connected by remember { mutableStateOf(false) }
    var testMessage by remember { mutableStateOf("") }
    var testIsError by remember { mutableStateOf(false) }
    var calendars by remember { mutableStateOf(emptyList<CalDavCalendar>()) }

    var importing by remember { mutableStateOf(false) }
    var plan by remember { mutableStateOf<CalDavImportPlan?>(null) }
    var showConfirm by remember { mutableStateOf(false) }
    var runError by remember { mutableStateOf<String?>(null) }

    val autoRunning = CalDavImportRuntime.autoRunning
    val busy = importing || autoRunning || testing

    DisposableEffect(Unit) {
        CalDavImportRuntime.screenVisible = true
        onDispose { CalDavImportRuntime.screenVisible = false }
    }

    LaunchedEffect(Unit) {
        val loaded = CalDavImportStore.load()
        state = loaded
        CalDavImportRuntime.intervalHours = loaded.intervalHours
    }

    LaunchedEffect(serverUrl, username, password) {
        CalDavImportStore.setServerUrl(serverUrl)
        CalDavImportStore.setUsername(username)
        CalDavImportStore.setPassword(password)
    }

    LaunchedEffect(scheduleNames, currentScheduleName) {
        if (scheduleNames.isEmpty()) return@LaunchedEffect
        val valid = state.targetScheduleId.takeIf { it in scheduleNames }
            ?: currentScheduleName.takeIf { it in scheduleNames }
            ?: scheduleNames.first()
        if (valid != state.targetScheduleId) {
            CalDavImportStore.setTargetSchedule(valid)
            state = CalDavImportStore.load()
        }
    }

    val doTestConnection: () -> Unit = {
        if (!busy) {
            testing = true
            connected = false
            testMessage = ""
            val url = serverUrl
            val user = username
            val pass = password
            scope.launch {
                try {
                    val list = withContext(ioDispatcher) { CalDavClient(url, user, pass).discover() }
                    calendars = list
                    connected = true
                    testIsError = false
                    testMessage = CalDavStr.testSuccess(list.size)
                    val current = CalDavImportStore.load()
                    val kept = list.firstOrNull { it.href == current.calendarHref } ?: list.first()
                    CalDavImportStore.setCalendar(kept.href, kept.displayName)
                    state = CalDavImportStore.load()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    calendars = emptyList()
                    connected = false
                    testIsError = true
                    testMessage = CalDavStr.testFailed(calDavErrorText(e))
                } finally {
                    testing = false
                }
            }
        }
    }

    val startImport: () -> Unit = {
        if (!busy) {
            val st = CalDavImportStore.load()
            if (!CalDavImportStore.isConfiguredForImport(st)) {
                runError = CalDavStr.configIncomplete()
            } else {
                runError = null
                importing = true
                scope.launch {
                    try {
                        val target = st.targetScheduleId.ifBlank { scheduleVm.currentScheduleName.value }
                        val built = buildCalDavImportPlan(target, st)
                        plan = built
                        showConfirm = true
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        markCalDavFailure(e)
                        state = CalDavImportStore.load()
                        runError = calDavErrorText(e)
                    } finally {
                        importing = false
                    }
                }
            }
        }
    }

    SideEffect {
        action.onClick = startImport
        action.onTestConnection = doTestConnection
        action.connected = connected
        val configReady = serverUrl.isNotBlank() && username.isNotBlank() && state.calendarHref.isNotBlank()
        action.enabled = configReady && !busy
        action.busy = when {
            autoRunning -> CalDavStr.autoRunning()
            importing -> CalDavStr.importing()
            else -> null
        }
    }

    val confirmImport: () -> Unit = {
        val pending = plan
        if (pending != null && !importing) {
            showConfirm = false
            importing = true
            scope.launch {
                try {
                    val diff = applyCalDavImportPlan(pending, courseVm, scheduleVm, record = true)
                    state = CalDavImportStore.load()
                    showToast(
                        CalDavStr.importSuccess(pending.incoming.size, diff.added, diff.changed, diff.removed),
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    markCalDavFailure(e)
                    state = CalDavImportStore.load()
                    runError = calDavErrorText(e)
                } finally {
                    importing = false
                    plan = null
                }
            }
        }
    }

    val dialogSummary = plan?.let { p ->
        buildString {
            appendLine(CalDavStr.confirmTarget(p.targetScheduleId))
            appendLine(CalDavStr.confirmCounts(p.incoming.size, p.occurrenceCount))
            appendLine(CalDavStr.confirmDiff(p.diff.added, p.diff.changed, p.diff.removed))
            if (p.ignoredOutOfRange > 0) appendLine(CalDavStr.ignoredOutOfRange(p.ignoredOutOfRange))
            if (p.skippedAllDay + p.skippedCancelled + p.skippedUnsupported + p.skippedInvalid > 0) {
                appendLine(CalDavStr.skippedDetail(p.skippedAllDay, p.skippedCancelled, p.skippedUnsupported, p.skippedInvalid))
            }
            if (p.truncated) appendLine(CalDavStr.truncatedNotice())
            val dateText = p.semesterMonday.formatSlashDate()
            append(
                if (p.isFreshSchedule) CalDavStr.semesterDerived(dateText, p.totalWeeks)
                else CalDavStr.semesterExisting(dateText, p.totalWeeks),
            )
        }.trim()
    }.orEmpty()

    val semesterText = remember(state.targetScheduleId, state.lastImportAt, scheduleNames) {
        val target = state.targetScheduleId
        if (target.isBlank() || target !in scheduleNames) {
            ""
        } else {
            val repository = CourseRepository.getInstance()
            val existing = runCatching { repository.getCoursesForSchedule(target) }.getOrDefault(emptyList())
            if (existing.isEmpty()) {
                ""
            } else {
                val start = CourseRepository.normalizeClassStartDate(repository.getClassStartTime(target)).orEmpty()
                CalDavStr.semesterExisting(start, repository.getTotalWeeks(target))
            }
        }
    }

    val isTablet = isTabletWidth()
    val horizontalPadding = if (isTablet) 20.dp else 16.dp

    Scaffold(topBar = {}) { paddingValues ->
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .scrollEdge(listState, scrollBehavior)
                .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove)
                .collapsibleTopInset(scrollBehavior)
                .then(scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier),
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = paddingValues.calculateTopPadding() + CollapsibleTopAppBarDefaults.CollapsedHeight +
                    pageTopExtra(isTablet, hasSmallTitle = true),
                bottom = 120.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 服务器配置
            item(key = "server") {
                SmallTitle(text = CalDavStr.serverSection())
                Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(horizontal = 16.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        CalDavFieldRow(
                            label = CalDavStr.serverUrl(),
                            value = serverUrl,
                            onValueChange = { serverUrl = it },
                            hint = "https://...",
                        )
                        CalDavFieldRow(
                            label = CalDavStr.username(),
                            value = username,
                            onValueChange = { username = it },
                            hint = CalDavStr.requiredHint(),
                        )
                        CalDavFieldRow(
                            label = CalDavStr.password(),
                            value = password,
                            onValueChange = { password = it },
                            hint = CalDavStr.requiredHint(),
                            password = true,
                        )
                        if (serverUrl.trim().startsWith("http://", ignoreCase = true)) {
                            Text(
                                text = CalDavStr.httpWarning(),
                                style = NexioTheme.textStyles.footnote1,
                                color = NexioTheme.colorScheme.error,
                                modifier = Modifier.padding(bottom = 14.dp),
                            )
                        }
                    }
                }
            }

            // 选择日历
            item(key = "calendar") {
                SmallTitle(text = CalDavStr.calendarSection())
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = if (calendars.isEmpty()) PaddingValues(16.dp) else PaddingValues(0.dp),
                    showIndication = false,
                ) {
                    if (calendars.isEmpty()) {
                        val hasMessage = testMessage.isNotBlank()
                        Text(
                            text = if (hasMessage) testMessage else state.calendarName.ifBlank { CalDavStr.calendarPlaceholder() },
                            style = NexioTheme.textStyles.body2,
                            color = when {
                                hasMessage && testIsError -> NexioTheme.colorScheme.error
                                hasMessage -> NexioTheme.colorScheme.primary
                                else -> NexioTheme.colorScheme.onSurfaceVariantSummary
                            },
                        )
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OptionDropdownMenu(
                                title = CalDavStr.syncCalendarLabel(),
                                entry = DropdownEntry(
                                    items = calendars.map { calendar ->
                                        DropdownItem(
                                            text = calendar.displayName,
                                            selected = calendar.href == state.calendarHref,
                                            onClick = {
                                                CalDavImportStore.setCalendar(calendar.href, calendar.displayName)
                                                state = CalDavImportStore.load()
                                            },
                                        )
                                    },
                                ),
                                enabled = !busy,
                                collapseOnSelection = true,
                                liquidGlassBackdrop = liquidGlassBackdrop,
                            )
                            if (testIsError && testMessage.isNotBlank()) {
                                Text(
                                    text = testMessage,
                                    style = NexioTheme.textStyles.footnote1,
                                    color = NexioTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 导入设置
            item(key = "import") {
                SmallTitle(text = CalDavStr.importSection())
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                    showIndication = false,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (scheduleNames.isNotEmpty()) {
                            OptionDropdownMenu(
                                title = CalDavStr.targetSchedule(),
                                entry = DropdownEntry(
                                    items = scheduleNames.map { name ->
                                        DropdownItem(
                                            text = name,
                                            selected = name == state.targetScheduleId,
                                            onClick = {
                                                CalDavImportStore.setTargetSchedule(name)
                                                state = CalDavImportStore.load()
                                            },
                                        )
                                    },
                                ),
                                enabled = !busy,
                                collapseOnSelection = true,
                                liquidGlassBackdrop = liquidGlassBackdrop,
                            )
                        }
                        if (semesterText.isNotBlank()) {
                            Text(
                                text = semesterText,
                                style = NexioTheme.textStyles.footnote1,
                                color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp),
                            )
                        }
                        runError?.let { message ->
                            Text(
                                text = message,
                                style = NexioTheme.textStyles.body2,
                                color = NexioTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            // 定时导入：开关行 + 连贯展开的频率选项
            item(key = "auto") {
                val autoEnabled = state.intervalHours > 0
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                    showIndication = false,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !busy) {
                                    val enabled = !autoEnabled
                                    val hours = if (enabled) state.intervalHours.takeIf { it > 0 } ?: 24 else 0
                                    CalDavImportStore.setIntervalHours(hours)
                                    CalDavImportRuntime.intervalHours = hours
                                    state = CalDavImportStore.load()
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = CalDavStr.autoTitle(),
                                modifier = Modifier.weight(1f),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                color = NexioTheme.colorScheme.onSurface,
                            )
                            Switch(
                                checked = autoEnabled,
                                onCheckedChange = { enabled ->
                                    val hours = if (enabled) state.intervalHours.takeIf { it > 0 } ?: 24 else 0
                                    CalDavImportStore.setIntervalHours(hours)
                                    CalDavImportRuntime.intervalHours = hours
                                    state = CalDavImportStore.load()
                                },
                                enabled = !busy,
                            )
                        }
                        CardExpand(visible = autoEnabled) {
                            OptionDropdownMenu(
                                title = CalDavStr.intervalTitle(),
                                entry = DropdownEntry(
                                    items = CalDavImportStore.intervalOptions.map { hours ->
                                        DropdownItem(
                                            text = CalDavStr.intervalLabel(hours),
                                            selected = hours == state.intervalHours,
                                            onClick = {
                                                CalDavImportStore.setIntervalHours(hours)
                                                CalDavImportRuntime.intervalHours = hours
                                                state = CalDavImportStore.load()
                                            },
                                        )
                                    },
                                ),
                                enabled = !busy,
                                collapseOnSelection = true,
                                liquidGlassBackdrop = liquidGlassBackdrop,
                            )
                        }
                    }
                }
            }
            item(key = "status") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(16.dp),
                    showIndication = false,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val hasHistory = state.lastImportAt > 0L
                        CalDavInfoRow(
                            label = CalDavStr.lastImport(),
                            value = if (hasHistory) localDateTimeAt(state.lastImportAt).formatDateTimeMinute() else CalDavStr.neverImported(),
                        )
                        if (hasHistory) {
                            CalDavInfoRow(
                                label = CalDavStr.autoResult(),
                                value = CalDavStr.resultValue(state.lastAdded, state.lastUpdated, state.lastRemoved),
                            )
                        }
                        val nextAt = CalDavImportStore.nextImportAt(state)
                        CalDavInfoRow(
                            label = CalDavStr.nextImport(),
                            value = when {
                                state.intervalHours <= 0 -> CalDavStr.autoOff()
                                nextAt == null -> CalDavStr.autoPending()
                                else -> localDateTimeAt(nextAt).formatDateTimeMinute()
                            },
                        )
                        if (state.lastErrorKind.isNotBlank() || state.lastErrorDetail.isNotBlank()) {
                            CalDavInfoRow(
                                label = CalDavStr.lastFailure(),
                                value = CalDavStr.errorText(state.lastErrorKind, state.lastErrorDetail),
                                isError = true,
                            )
                        }
                    }
                }
            }

            item(key = "note") {
                Text(
                    text = CalDavStr.locationFormatNote(),
                    style = NexioTheme.textStyles.footnote1,
                    color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                )
            }
        }
    }

    OverlayDialog(
        title = CalDavStr.confirmTitle(),
        summary = dialogSummary,
        show = showConfirm && plan != null,
        liquidGlassBackdrop = liquidGlassBackdrop,
        onDismissRequest = {
            if (!importing) {
                showConfirm = false
                plan = null
            }
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FlatTextButton(
                text = CalDavStr.cancel(),
                onClick = {
                    if (!importing) {
                        showConfirm = false
                        plan = null
                    }
                },
                modifier = Modifier.weight(1f),
            )
            FlatTextButton(
                text = if (importing) CalDavStr.importing() else CalDavStr.confirmOk(),
                onClick = { confirmImport() },
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CalDavFieldRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String = "",
    password: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = NexioTheme.colorScheme.onSurface,
        )
        NativeTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(0.62f),
            hint = hint,
            singleLine = true,
            textAlign = TextAlign.End,
            password = password && !focused,
            onFocusChanged = { focused = it },
            keyboardOptions = KeyboardOptions(
                keyboardType = if (password) KeyboardType.Password else KeyboardType.Uri,
                autoCorrectEnabled = false,
            ),
            textStyle = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Medium),
        )
    }
}

@Composable
private fun CalDavInfoRow(label: String, value: String, isError: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = NexioTheme.textStyles.body2,
            color = NexioTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = NexioTheme.textStyles.body2,
            color = if (isError) NexioTheme.colorScheme.error else NexioTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.4f),
        )
    }
}

// ── CalDavImportRunner: 导入计划/落库/自动导入宿主 ──

/** 一次导入的完整预览计划：确认弹窗与真正落库用同一份，避免二次拉取结果不一致。 */
internal data class CalDavImportPlan(
    val targetScheduleId: String,
    val existing: List<Course>,
    val incoming: List<Course>,
    val merged: List<Course>,
    val diff: CampusCourseDiff,
    /** 目标课表原本为空：按 ICS 导入同样的规则，用最早一节日程反推开学日并写回。 */
    val isFreshSchedule: Boolean,
    val semesterMonday: LocalDate,
    val totalWeeks: Int,
    val occurrenceCount: Int,
    val ignoredOutOfRange: Int,
    val skippedAllDay: Int,
    val skippedCancelled: Int,
    val skippedUnsupported: Int,
    val skippedInvalid: Int,
    val truncated: Boolean,
    val windowStart: LocalDate,
    val windowEnd: LocalDate,
)

internal sealed interface CalDavImportOutcome {
    data class Success(val plan: CalDavImportPlan, val diff: CampusCourseDiff) : CalDavImportOutcome
    data class Failure(val kind: CalDavErrorKind?, val detail: String) : CalDavImportOutcome
}

/** 目标课表为空时的日历拉取窗口：覆盖当前及下一个学期，范围之外的日程由周次换算再次过滤。 */
private const val FRESH_WINDOW_BEFORE_DAYS = 120L
private const val FRESH_WINDOW_AFTER_DAYS = 240L

/**
 * 拉取 + 解析 + 映射 + 合并，只读不写。
 * 目标课表为空走「反推开学日」语义；已有课程则沿用该课表开学日与总周数，只替换 `cdav_` 前缀课程。
 */
internal suspend fun buildCalDavImportPlan(
    targetScheduleId: String,
    state: CalDavImportState,
): CalDavImportPlan = withContext(ioDispatcher) {
    val repository = CourseRepository.getInstance()
    val target = targetScheduleId.ifBlank { repository.getCurrentScheduleId() }
    val existing = runCatching { repository.getCoursesForSchedule(target) }.getOrDefault(emptyList())
    val fresh = existing.isEmpty()

    val today = todayLocalDate()
    val windowStart: LocalDate
    val windowEnd: LocalDate
    val existingSemesterMonday: LocalDate
    val existingTotalWeeks: Int
    if (fresh) {
        windowStart = today.minusDays(FRESH_WINDOW_BEFORE_DAYS)
        windowEnd = today.plusDays(FRESH_WINDOW_AFTER_DAYS)
        existingSemesterMonday = mondayOf(today)
        existingTotalWeeks = repository.getTotalWeeks(target)
    } else {
        val startRaw = repository.getClassStartTime(target)
        val normalized = CourseRepository.normalizeClassStartDate(startRaw)
        val startDate = parseClassStartDate(normalized) ?: today
        existingSemesterMonday = mondayOf(startDate)
        existingTotalWeeks = repository.getTotalWeeks(target).coerceIn(1, CourseRepository.MAX_TOTAL_WEEKS)
        windowStart = existingSemesterMonday
        windowEnd = windowStart.plusDays(existingTotalWeeks * 7L - 1)
    }

    val client = CalDavClient(state.serverUrl, state.username, state.password)
    val startStamp = formatCalDavUtcStamp(windowStart.atStartOfDay())
    val endStamp = formatCalDavUtcStamp(windowEnd.plusDays(1).atStartOfDay())
    val objects = client.fetchCalendarObjects(state.calendarHref, startStamp, endStamp)
    val events = objects.flatMap { parseIcsEvents(it.icsText) }
    val expansion = expandIcsEvents(events, windowStart, windowEnd)

    val semesterMonday: LocalDate
    val totalWeeks: Int
    if (fresh) {
        if (expansion.occurrences.isEmpty()) throw CalDavException(CalDavErrorKind.NoEvents)
        val earliest = expansion.occurrences.minOf { it.date }
        val latest = expansion.occurrences.maxOf { it.date }
        semesterMonday = mondayOf(earliest)
        val spanWeeks = weeksBetween(semesterMonday, mondayOf(latest)) + 1
        totalWeeks = spanWeeks.coerceIn(1, CourseRepository.MAX_TOTAL_WEEKS)
    } else {
        semesterMonday = existingSemesterMonday
        totalWeeks = existingTotalWeeks
    }

    val mapped = mapOccurrencesToCourses(
        occurrences = expansion.occurrences,
        semesterMonday = semesterMonday,
        totalWeeks = totalWeeks,
        sectionTimes = repository.getSectionTimes(target),
    )
    // 已有 cdav_ 导入课时，服务器短暂返回空日历/全被过滤绝不能把旧课表清空：
    // 抛 NoEvents 让自动导入记失败（不进冷却推进上次导入），手动导入则提示原因。
    if (mapped.courses.isEmpty() && existing.any { it.id.startsWith(CALDAV_COURSE_ID_PREFIX) }) {
        throw CalDavException(CalDavErrorKind.NoEvents)
    }
    val merged = CalDavCourseMerger.merge(existing, mapped.courses)
    val diff = CampusUpdateStore.diff(existing, merged)
    CalDavImportPlan(
        targetScheduleId = target,
        existing = existing,
        incoming = mapped.courses,
        merged = merged,
        diff = diff,
        isFreshSchedule = fresh,
        semesterMonday = semesterMonday,
        totalWeeks = totalWeeks,
        occurrenceCount = mapped.occurrenceCount,
        ignoredOutOfRange = mapped.ignoredOutOfRange,
        skippedAllDay = expansion.skippedAllDay,
        skippedCancelled = expansion.skippedCancelled,
        skippedUnsupported = expansion.skippedUnsupported,
        skippedInvalid = expansion.skippedInvalid,
        truncated = expansion.truncated,
        windowStart = windowStart,
        windowEnd = windowEnd,
    )
}

/** 落库：写课程、空课表写回开学日/总周数、记录导入摘要。须在主线程调用。 */
internal fun applyCalDavImportPlan(
    plan: CalDavImportPlan,
    courseViewModel: CourseViewModel,
    scheduleViewModel: ScheduleViewModel,
    record: Boolean,
    now: Long = Clock.System.now().toEpochMilliseconds(),
): CampusCourseDiff {
    val repository = CourseRepository.getInstance()
    val diff = writeScheduleCourses(courseViewModel, scheduleViewModel, plan.targetScheduleId, plan.merged)
    if (plan.isFreshSchedule) {
        val target = plan.targetScheduleId.ifBlank { repository.getCurrentScheduleId() }
        val startText = plan.semesterMonday.formatSlashDate()
        if (target == repository.getCurrentScheduleId()) {
            courseViewModel.setClassStartTime(startText)
            courseViewModel.setTotalWeeks(plan.totalWeeks)
        } else if (target.isNotBlank()) {
            repository.setClassStartTime(target, startText)
            repository.setTotalWeeks(target, plan.totalWeeks)
        }
    }
    if (record) {
        CalDavImportStore.markImported(
            added = diff.added,
            updated = diff.changed,
            removed = diff.removed,
            total = diff.total,
            now = now,
        )
    }
    return diff
}

/** 自动导入（不弹预览）：拉取 → 落库 → 记录结果；失败记录错误与尝试时间，不抛异常。 */
internal suspend fun runCalDavAutoImport(
    courseViewModel: CourseViewModel,
    scheduleViewModel: ScheduleViewModel,
    targetScheduleId: String,
): CalDavImportOutcome {
    val now = Clock.System.now().toEpochMilliseconds()
    val state = CalDavImportStore.load()
    return try {
        val plan = buildCalDavImportPlan(targetScheduleId, state)
        val diff = applyCalDavImportPlan(plan, courseViewModel, scheduleViewModel, record = true, now = now)
        CalDavImportOutcome.Success(plan, diff)
    } catch (e: CancellationException) {
        throw e
    } catch (e: CalDavException) {
        markCalDavFailure(e, now)
        CalDavImportOutcome.Failure(e.kind, calDavFailureDetail(e))
    } catch (e: Throwable) {
        markCalDavFailure(e, now)
        CalDavImportOutcome.Failure(null, e.message.orEmpty())
    }
}

internal fun calDavFailureDetail(e: CalDavException): String =
    if (e.kind == CalDavErrorKind.RedirectCrossSite) e.redirectTarget ?: e.detail
    else e.detail.ifBlank { e.httpCode.toString() }

internal fun markCalDavFailure(e: Throwable, now: Long = Clock.System.now().toEpochMilliseconds()) {
    if (e is CalDavException) {
        CalDavImportStore.markFailed(e.kind.name, calDavFailureDetail(e), now)
    } else {
        CalDavImportStore.markFailed("", e.message.orEmpty(), now)
    }
}

private fun parseClassStartDate(normalized: String?): LocalDate? {
    val text = normalized?.trim().orEmpty()
    val digits = text.filter { it.isDigit() }
    if (digits.length < 8) return null
    val year = digits.substring(0, 4).toIntOrNull() ?: return null
    val month = digits.substring(4, 6).toIntOrNull() ?: return null
    val day = digits.substring(6, 8).toIntOrNull() ?: return null
    return runCatching { LocalDate(year, month, day) }.getOrNull()
}


internal object CalDavImportRuntime {
    /** CalDAV 页可见时不让后台自动导入抢跑，避免手动导入与自动导入同时写课表。 */
    var screenVisible by mutableStateOf(false)
    /** 定时导入间隔（小时）；0 = 关闭。页面修改后同步写入，用于让宿主重组。 */
    var intervalHours by mutableStateOf(CalDavImportStore.load().intervalHours)
    /** 自动导入运行中：页面据此禁用「开始导入」并显示进度。 */
    var autoRunning by mutableStateOf(false)
}

private data class CalDavAutoRun(val targetScheduleId: String, val id: Int)

/**
 * CalDAV 定时导入入口：与校园「自动更新课表」同一机制，不做后台轮询、不引 WorkManager。
 * 只在冷启动组合、应用回到前台（resumeCount 变化）或配置变化时判断一次：
 * 已开启定时 + 配置完整 + 距上次导入达到间隔 + 不在失败冷却期 → 立即后台导入。
 */
@Composable
internal fun CalDavAutoImportHost(courseViewModel: CourseViewModel, resumeCount: Int) {
    val intervalHours = CalDavImportRuntime.intervalHours
    if (intervalHours <= 0) return
    val scheduleVm = scheduleViewModel()
    val scheduleNames by scheduleVm.scheduleNames.collectAsState()
    val currentScheduleName by scheduleVm.currentScheduleName.collectAsState()
    var request by remember { mutableStateOf<CalDavAutoRun?>(null) }
    var nextRunId by remember { mutableIntStateOf(0) }

    LaunchedEffect(
        resumeCount,
        intervalHours,
        scheduleNames,
        currentScheduleName,
        CalDavImportRuntime.screenVisible,
    ) {
        if (CalDavImportRuntime.screenVisible || request != null) return@LaunchedEffect
        val now = Clock.System.now().toEpochMilliseconds()
        val state = CalDavImportStore.load()
        if (!CalDavImportStore.needsImport(state, now)) return@LaunchedEffect
        if (CalDavImportStore.inFailureCooldown(state, now)) return@LaunchedEffect
        val target = state.targetScheduleId.takeIf { it in scheduleNames }
            ?: currentScheduleName.takeIf { it in scheduleNames }
            ?: scheduleNames.firstOrNull().orEmpty()
        if (target.isBlank()) return@LaunchedEffect
        request = CalDavAutoRun(target, nextRunId++)
    }

    val run = request
    if (run != null) {
        LaunchedEffect(run.id) {
            CalDavImportRuntime.autoRunning = true
            try {
                // 与校园自动更新一致的 180 秒看门狗：超时直接放弃本轮，不记录成功也不推进上次导入时间
                withTimeoutOrNull(180_000L.milliseconds) {
                    runCalDavAutoImport(courseViewModel, scheduleVm, run.targetScheduleId)
                }
            } finally {
                CalDavImportRuntime.autoRunning = false
                request = null
            }
        }
    }
}
