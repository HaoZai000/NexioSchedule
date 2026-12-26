/** 课表导入 / 导出页面；平台专有能力由宿主注入，见各参数注释。 */
package com.haooz.chedule.ui.activities

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.caldav.escapeIcsText
import com.haooz.chedule.data.caldav.foldIcsLine
import com.haooz.chedule.data.caldav.formatIcsLocation
import com.haooz.chedule.data.backup.NoopScheduleFileController
import com.haooz.chedule.data.backup.ScheduleFileController
import com.haooz.chedule.data.backup.encodeBackupJson
import com.haooz.chedule.data.backup.parseFullScheduleJson
import com.haooz.chedule.data.caldav.parseIcsFile
import com.haooz.chedule.data.holiday.HolidayBeforeCourseExclusion
import com.haooz.chedule.data.holiday.HolidayCourseExclusion
import com.haooz.chedule.data.holiday.HolidayEndCourseExclusion
import com.haooz.chedule.data.holiday.HolidayEntry
import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.holiday.TeachingWeekReorganizationRule
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.TeachingWeekReorganization
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.repo.DayScheduleResolver
import com.haooz.chedule.data.util.formatIcsTimestamp
import com.haooz.chedule.data.util.plusDays
import com.haooz.chedule.i18n.BackupStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.ImportStr
import com.haooz.nexioui.dropdown.OptionDropdownMenu
import com.haooz.nexioui.cardexpand.CardExpand
import com.haooz.chedule.ui.components.NoopWatchSyncController
import com.haooz.chedule.ui.components.ScheduleImportConfirmDialog
import com.haooz.chedule.ui.components.WatchSyncController
import com.haooz.chedule.ui.components.WatchSyncSheet
import com.haooz.chedule.ui.components.WearableExportDialog
import com.haooz.chedule.ui.components.WearableExportProgress
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.miuix.Text as Text
import com.haooz.chedule.ui.navigation.AppRoute
import com.haooz.chedule.ui.navigation.LocalAppRouter
import com.haooz.chedule.ui.screens.applyScheduleData
import com.haooz.chedule.ui.screens.applyThirdPartySharePayload
import com.haooz.chedule.ui.utils.ShareCodeFetchResult
import com.haooz.chedule.ui.utils.ThirdPartySharePayload
import com.haooz.chedule.ui.utils.ThirdPartyShareSource
import com.haooz.chedule.ui.utils.buildShareScheduleMap
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.chedule.viewmodel.ScheduleViewModel
import com.haooz.chedule.viewmodel.SettingsViewModel
import com.haooz.chedule.viewmodel.courseViewModel
import com.haooz.chedule.viewmodel.scheduleViewModel
import com.haooz.chedule.viewmodel.settingsViewModel
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.dropdown.DropdownEntry
import com.haooz.nexioui.dropdown.DropdownItem
import com.haooz.nexioui.textfield.TextField
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.arrowpreference.ArrowPreference
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.scrolledge.scrollEdge

/** 课表导入 / 导出两种页面模式。 */
enum class ScheduleDataManageMode {
    Import,
    Export,
}

/** 课表导入 / 导出 / 备份页面；由 [mode] 决定展示内容，入口页共用。 */
@Composable
fun BackupAndMigrationScreen(
    scrollBehavior: SharedScrollBehavior? = null,
    courseViewModel: CourseViewModel = courseViewModel(),
    scheduleViewModel: ScheduleViewModel = scheduleViewModel(),
    settingsViewModel: SettingsViewModel = settingsViewModel(),
    liquidGlassBackdrop: com.haooz.softglass.backdrop.GlassBackdrop? = null,
    mode: ScheduleDataManageMode = ScheduleDataManageMode.Import,
    /** pad 设置右栏：导入页去掉「导入方式」，并把口令/文件拆成两个小标题 */
    compactImport: Boolean = false,
    /** 内容顶部额外留出的高度。 */
    topExtra: Dp = 0.dp,
    /** 课表文件的选文件 / 另存为能力（Android 注入 `AndroidScheduleFileController`；桌面/iOS 用 [NoopScheduleFileController]）。 */
    scheduleFileController: ScheduleFileController = NoopScheduleFileController,
    /** 分享口令取回（Android 专有，宿主注入）；不注入时按「取回失败」处理。 */
    onFetchShareCode: suspend (code: String) -> Result<ShareCodeFetchResult> =
        { Result.failure(IllegalStateException(BackupStr.platformNotSupportedShareCodeImport())) },
    /** 第三方（WakeUp / 星链）口令抓取（Android 专有，宿主注入）。 */
    onImportThirdParty: suspend (source: ThirdPartyShareSource, code: String)
        -> Result<ThirdPartySharePayload> =
        { source, _ -> Result.failure(IllegalStateException(BackupStr.platformNotSupportedN(source.displayName))) },
    /** 口令分享导出（上传 + 出图 + 系统分享，Android 专有，宿主注入）。 */
    onShareSchedule: (scheduleName: String, onSharingChanged: (Boolean) -> Unit) -> Unit = { _, _ -> },
    /** 导出到手环（Android 专有；未连接/不支持时返回 null） */
    onExportToWearable: suspend (scheduleName: String, onProgress: (WearableExportProgress) -> Unit) -> Unit = { _, _ -> },
    /** 把失败弹窗里的日志复制到系统剪切板；各端注入，未注入时灰框不可点 */
    onCopyToClipboard: ((String) -> Unit)? = null,
    /** 导出到手表（蓝牙）：扫描 + 分片推送，宿主注入；未注入的平台走占位实现 */
    watchSyncController: WatchSyncController = NoopWatchSyncController,
    /** 同步到系统日历（Android 专有；未实现的平台保持默认值 → 点按只提示不支持） */
    onSyncToCalendar: suspend (scheduleName: String) -> CalendarSyncResult = { CalendarSyncResult.Unsupported },
    /** 是否展示「口令分享导出」（需要出图 + 系统分享能力）。 */
    showShareCodeExport: Boolean = true,
    /** 是否展示「同步到日历」（需要系统日历写入能力）。 */
    showCalendarSync: Boolean = true,
    /** 是否展示「导出到手环」（Android 专有推送通道）。 */
    showWearableExport: Boolean = true,
    /** 是否展示「导出到安卓手表」（Android 专有蓝牙通道）。 */
    showWatchExport: Boolean = true,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val isTablet = isTabletWidth()
    val tabletHorizontalPadding = if (isTablet) 20.dp else 16.dp

    var showImportConfirmDialog by remember { mutableStateOf(false) }
    var pendingImportData by remember { mutableStateOf<Map<String, Any>?>(null) }
    var pendingImportScheduleName by remember { mutableStateOf("") }
    var showShareCodeDialog by remember { mutableStateOf(false) }
    var shareCodeInput by remember { mutableStateOf("") }
    var isImportingShareCode by remember { mutableStateOf(false) }

    // WakeUp / 星链：课表导入页直接输入口令导入
    // 弹窗始终挂载、靠 show 驱动，避免 if/let 卸载导致关闭无退出动画
    var showThirdPartyCodeDialog by remember { mutableStateOf(false) }
    var thirdPartySource by remember { mutableStateOf(ThirdPartyShareSource.WakeUp) }
    var thirdPartyCodeInput by remember { mutableStateOf("") }
    var isImportingThirdParty by remember { mutableStateOf(false) }
    var pendingThirdPartyPayload by remember { mutableStateOf<ThirdPartySharePayload?>(null) }
    var showThirdPartyConfirmDialog by remember { mutableStateOf(false) }

    val scheduleNames by scheduleViewModel.scheduleNames.collectAsState()
    val currentScheduleName by scheduleViewModel.currentScheduleName.collectAsState()
    var selectedExportSchedule by remember { mutableStateOf(currentScheduleName) }

    var showShareExportConfirmDialog by remember { mutableStateOf(false) }
    var isSharingExport by remember { mutableStateOf(false) }
    // 导出到手环：进度弹窗（null = 不显示）。发送途中不响应关闭，避免「点了关以为没发」
    var wearableExportProgress by remember { mutableStateOf<WearableExportProgress?>(null) }
    var wearableExporting by remember { mutableStateOf(false) }
    // 导出到手表：面板常驻挂载（靠 show 驱动），发送途中切走也不会中断传输
    var showWatchSyncSheet by remember { mutableStateOf(false) }

    /** 选一个 JSON 备份/课表文件读入；控制器已按原文案处理取消与读取失败 */
    fun pickJsonFile() {
        scheduleFileController.openTextFile(listOf("application/json", "*/*")) { text ->
            if (text == null) return@openTextFile
            if (text.isBlank()) {
                showToast(BackupStr.fileReadFailed())
                return@openTextFile
            }
            val (success, message, data) = parseFullScheduleJson(text)
            if (success && data != null) {
                pendingImportData = data
                pendingImportScheduleName = (data["schedule_name"] as? String) ?: BackupStr.importedScheduleName()
                showImportConfirmDialog = true
            } else {
                showToast(message)
            }
        }
    }

    /** 选一个 ICS 日程文件读入 */
    fun pickIcsFile() {
        scheduleFileController.openTextFile(listOf("text/calendar", "*/*")) { text ->
            if (text == null) return@openTextFile
            if (text.isBlank()) {
                showToast(BackupStr.fileReadFailed())
                return@openTextFile
            }
            val (success, message, data) = parseIcsFile(text, emptyMessage = ImportStr.icsNoEvents())
            if (success && data != null) {
                pendingImportData = data
                pendingImportScheduleName = BackupStr.icsImportedScheduleName()
                showImportConfirmDialog = true
            } else {
                showToast(message)
            }
        }
    }

    Scaffold(
        topBar = {}
    ) { paddingValues ->
        val listState = rememberLazyListState()
        var listScrollY by remember { mutableIntStateOf(0) }
        LaunchedEffect(listState) {
            snapshotFlow { listState.firstVisibleItemScrollOffset }
                .collect { offset -> listScrollY = offset }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize()
                .scrollEdge(listState, scrollBehavior)
                .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove)
                .collapsibleTopInset(scrollBehavior)
                .then(
                    scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier
                ),
            contentPadding = PaddingValues(
                start = tabletHorizontalPadding,
                end = tabletHorizontalPadding,
                top = paddingValues.calculateTopPadding() + CollapsibleTopAppBarDefaults.CollapsedHeight +
                    pageTopExtra(isTablet, hasSmallTitle = true) + topExtra,
                bottom = 60.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (mode == ScheduleDataManageMode.Import && !compactImport) {
                item {
                    SmallTitle(
                        text = BackupStr.importMethods(),
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // LocalAppRouter.current 是 @Composable 调用，必须在组合层取
                            val aiImportRouter = LocalAppRouter.current
                            ArrowPreference(
                                title = BackupStr.aiTextImport(),
                                summary = BackupStr.aiTextImportSummary(),
                                onClick = {
                                    aiImportRouter.navigate(AppRoute.AiImport)
                                }
                            )
                            ArrowPreference(
                                title = BackupStr.educationalImport(),
                                summary = BackupStr.educationalImportSummary(),
                                onClick = {
                                    // 走路由，不再 startActivity
                                    aiImportRouter.navigate(AppRoute.EducationalImport)
                                }
                            )
                        }
                    }
                }
                // 教务系统导入下方另起一张独立卡片：CalDAV 导入走独立设置页，不与上面两条共用一张卡
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        val calDavRouter = LocalAppRouter.current
                        ArrowPreference(
                            title = BackupStr.calDavImport(),
                            summary = BackupStr.calDavImportSummary(),
                            onClick = {
                                calDavRouter.navigate(AppRoute.CalDavImport)
                            }
                        )
                    }
                }
            }

            if (mode == ScheduleDataManageMode.Import && compactImport) {
                // pad：口令
                item {
                    SmallTitle(
                        text = BackupStr.shareCodeSection(),
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ArrowPreference(
                                title = BackupStr.shareCodeImport(),
                                summary = BackupStr.shareCodeImportSummary(),
                                holdDownState = showShareCodeDialog,
                                onClick = {
                                    shareCodeInput = ""
                                    showShareCodeDialog = true
                                }
                            )
                            ArrowPreference(
                                title = BackupStr.wakeUpCodeImport(),
                                summary = BackupStr.wakeUpCodeImportSummary(),
                                holdDownState = showThirdPartyCodeDialog && thirdPartySource == ThirdPartyShareSource.WakeUp,
                                onClick = {
                                    thirdPartySource = ThirdPartyShareSource.WakeUp
                                    thirdPartyCodeInput = ""
                                    showThirdPartyCodeDialog = true
                                }
                            )
                            ArrowPreference(
                                title = BackupStr.starLinkCodeImport(),
                                summary = BackupStr.starLinkCodeImportSummary(),
                                holdDownState = showThirdPartyCodeDialog && thirdPartySource == ThirdPartyShareSource.StarLink,
                                onClick = {
                                    thirdPartySource = ThirdPartyShareSource.StarLink
                                    thirdPartyCodeInput = ""
                                    showThirdPartyCodeDialog = true
                                }
                            )
                        }
                    }
                }
                // pad：文件
                item {
                    SmallTitle(
                        text = BackupStr.fileSection(),
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ArrowPreference(
                                title = BackupStr.jsonFileImport(),
                                summary = BackupStr.jsonFileImportSummary(),
                                onClick = { pickJsonFile() }
                            )
                            ArrowPreference(
                                title = BackupStr.icsFileImport(),
                                summary = BackupStr.icsFileImportSummary(),
                                onClick = { pickIcsFile() }
                            )
                        }
                    }
                }
            } else if (mode == ScheduleDataManageMode.Import) {
                item {
                    SmallTitle(
                        text = BackupStr.fileAndCodeSection(),
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ArrowPreference(
                                title = BackupStr.shareCodeImport(),
                                summary = BackupStr.shareCodeImportSummary(),
                                holdDownState = showShareCodeDialog,
                                onClick = {
                                    shareCodeInput = ""
                                    showShareCodeDialog = true
                                }
                            )
                            ArrowPreference(
                                title = BackupStr.wakeUpCodeImport(),
                                summary = BackupStr.wakeUpCodeImportSummary(),
                                holdDownState = showThirdPartyCodeDialog && thirdPartySource == ThirdPartyShareSource.WakeUp,
                                onClick = {
                                    thirdPartySource = ThirdPartyShareSource.WakeUp
                                    thirdPartyCodeInput = ""
                                    showThirdPartyCodeDialog = true
                                }
                            )
                            ArrowPreference(
                                title = BackupStr.starLinkCodeImport(),
                                summary = BackupStr.starLinkCodeImportSummary(),
                                holdDownState = showThirdPartyCodeDialog && thirdPartySource == ThirdPartyShareSource.StarLink,
                                onClick = {
                                    thirdPartySource = ThirdPartyShareSource.StarLink
                                    thirdPartyCodeInput = ""
                                    showThirdPartyCodeDialog = true
                                }
                            )
                        }
                    }
                }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ArrowPreference(
                                title = BackupStr.jsonFileImport(),
                                summary = BackupStr.jsonFileImportSummary(),
                                onClick = { pickJsonFile() }
                            )
                            ArrowPreference(
                                title = BackupStr.icsFileImport(),
                                summary = BackupStr.icsFileImportSummary(),
                                onClick = { pickIcsFile() }
                            )
                        }
                    }
                }
            }

            if (mode == ScheduleDataManageMode.Export) {
                item {
                    SmallTitle(
                        text = BackupStr.exportSchedule(),
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            CardExpand(visible = scheduleNames.isNotEmpty()) {
                                OptionDropdownMenu(
                                    title = BackupStr.selectSchedule(),
                                    entries = listOf(
                                        DropdownEntry(
                                            items = scheduleNames.map { name ->
                                                DropdownItem(
                                                    text = name,
                                                    selected = selectedExportSchedule == name,
                                                    onClick = { selectedExportSchedule = name }
                                                )
                                            }
                                        )
                                    ),
                                    collapseOnSelection = true,
                                    liquidGlassBackdrop = liquidGlassBackdrop,
                                )
                            }
                            CardExpand(visible = scheduleNames.isEmpty()) {
                                Text(
                                    text = BackupStr.noScheduleForExport(),
                                    modifier = Modifier.padding(16.dp),
                                    color = NexioTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                    }
                }
            }

            if (mode == ScheduleDataManageMode.Export) {
                item {
                    SmallTitle(
                        text = BackupStr.exportFormat(),
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ArrowPreference(
                                title = BackupStr.jsonExport(),
                                summary = BackupStr.jsonExportSummary(),
                                onClick = {
                                    val json = buildExportJson(selectedExportSchedule)
                                    if (json != null) {
                                        scheduleFileController.saveTextFile(
                                            fileName = "${selectedExportSchedule}.json",
                                            mimeType = "application/json",
                                            content = json,
                                        )
                                    }
                                }
                            )
                            ArrowPreference(
                                title = BackupStr.icsExport(),
                                summary = BackupStr.icsExportSummary(),
                                onClick = {
                                    val ics = buildExportIcs(selectedExportSchedule)
                                    if (ics != null) {
                                        scheduleFileController.saveTextFile(
                                            fileName = "${selectedExportSchedule}.ics",
                                            mimeType = "text/calendar",
                                            content = ics,
                                        )
                                    }
                                }
                            )
                            if (showShareCodeExport) {
                                ArrowPreference(
                                    title = BackupStr.shareCodeExport(),
                                    summary = BackupStr.shareCodeExportSummary(),
                                    holdDownState = showShareExportConfirmDialog,
                                    onClick = {
                                        if (selectedExportSchedule.isBlank()) {
                                            showToast(BackupStr.selectScheduleToShareFirst())
                                        } else if (!isSharingExport) {
                                            showShareExportConfirmDialog = true
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                if (showCalendarSync || showWearableExport || showWatchExport) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            insideMargin = PaddingValues(0.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (showCalendarSync) {
                                    ArrowPreference(
                                        title = BackupStr.syncToCalendar(),
                                        summary = BackupStr.syncToCalendarSummary(),
                                        onClick = {
                                            if (selectedExportSchedule.isBlank()) {
                                                showToast(BackupStr.selectScheduleToShareFirst())
                                            } else {
                                                scope.launch {
                                                    val result = onSyncToCalendar(selectedExportSchedule)
                                                    val message = when (result) {
                                                        is CalendarSyncResult.Success ->
                                                            BackupStr.calendarSyncSuccessN(result.count)
                                                        CalendarSyncResult.PermissionDenied ->
                                                            BackupStr.calendarPermissionDenied()
                                                        CalendarSyncResult.NoWritableCalendar ->
                                                            BackupStr.calendarNoWritable()
                                                        CalendarSyncResult.Failed ->
                                                            BackupStr.calendarSyncFailed()
                                                        CalendarSyncResult.Unsupported ->
                                                            BackupStr.platformNotSupportedN(BackupStr.syncToCalendar())
                                                    }
                                                    showToast(message, longDuration = true)
                                                }
                                            }
                                        }
                                    )
                                }
                                if (showWearableExport) {
                                    ArrowPreference(
                                        title = BackupStr.exportToWearable(),
                                        summary = BackupStr.exportToWearableSummary(),
                                        onClick = {
                                            // 正在导出时忽略重复点击：弹窗还在，再发一包只会排队
                                            if (wearableExporting) return@ArrowPreference
                                            wearableExporting = true
                                            wearableExportProgress = WearableExportProgress(
                                                message = BackupStr.wearableExportPreparing(),
                                                stage = WearableExportProgress.Stage.Running,
                                            )
                                            scope.launch {
                                                try {
                                                    onExportToWearable(selectedExportSchedule) { progress ->
                                                        wearableExportProgress = progress
                                                    }
                                                } finally {
                                                    wearableExporting = false
                                                }
                                            }
                                        }
                                    )
                                }
                                if (showWatchExport) {
                                    ArrowPreference(
                                        title = BackupStr.exportToWatch(),
                                        summary = BackupStr.exportToWatchSummary(),
                                        onClick = {
                                            if (selectedExportSchedule.isBlank()) {
                                                showToast(BackupStr.selectScheduleToShareFirst())
                                            } else {
                                                showWatchSyncSheet = true
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

        }
    }

    // 撞名时弹窗自己改成「覆盖」口径：口令同步同一张表必然撞名，不能只给一句「已存在」
    ScheduleImportConfirmDialog(
        show = showImportConfirmDialog && pendingImportData != null,
        scheduleName = pendingImportScheduleName,
        onScheduleNameChange = { pendingImportScheduleName = it },
        existingNames = scheduleNames,
        liquidGlassBackdrop = liquidGlassBackdrop,
        onDismiss = {
            showImportConfirmDialog = false
            pendingImportData = null
            // 名字不清：show 变 false 后还有退出动画，清掉会让输入框文字当场消失
        },
        onConfirm = { scheduleName, overwrite ->
            val data = pendingImportData
            if (data != null) {
                val (_, message) = applyScheduleData(
                    viewModel = courseViewModel,
                    scheduleViewModel = scheduleViewModel,
                    settingsViewModel = settingsViewModel,
                    scheduleName = scheduleName,
                    data = data,
                    overwriteExisting = overwrite,
                )
                showToast(message, longDuration = true)
            }
            showImportConfirmDialog = false
            pendingImportData = null
        }
    )

    // 导出到手环：进度弹窗。失败时停住并摊开日志，成功/排队态自动收
    WearableExportDialog(
        progress = wearableExportProgress,
        scheduleName = selectedExportSchedule,
        liquidGlassBackdrop = liquidGlassBackdrop,
        onCopyLog = onCopyToClipboard,
        onDismiss = { wearableExportProgress = null },
    )

    // 导出到手表：蓝牙扫描 + 分片推送。常驻挂载，关闭只切 show，避免传输被组合销毁打断
    WatchSyncSheet(
        show = showWatchSyncSheet,
        scheduleName = selectedExportSchedule,
        controller = watchSyncController,
        onDismiss = { showWatchSyncSheet = false },
        liquidGlassBackdrop = liquidGlassBackdrop,
    )

    // 始终挂载、靠 show 驱动：避免 if 卸载导致关闭无退出动画
    OverlayDialog(
        title = BackupStr.shareCodeExport(),
        summary = BackupStr.shareExportConfirmSummaryN(selectedExportSchedule),
        show = showShareExportConfirmDialog,
        liquidGlassBackdrop = liquidGlassBackdrop,
        onDismissRequest = {
            if (!isSharingExport) {
                showShareExportConfirmDialog = false
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlatTextButton(
                text = CommonStr.cancel(),
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    showShareExportConfirmDialog = false
                },
                modifier = Modifier.weight(1f)
            )
            FlatTextButton(
                text = if (isSharingExport) BackupStr.sharing() else BackupStr.confirmShare(),
                onClick = {
                    if (isSharingExport) return@FlatTextButton
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    val name = selectedExportSchedule
                    showShareExportConfirmDialog = false
                    // 上传 + 出图 + 系统分享全是 Android 专有能力，宿主注入
                    onShareSchedule(name) { isSharingExport = it }
                },
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.weight(1f)
            )
        }
    }

    OverlayDialog(
        title = BackupStr.shareCodeImportTitle(),
        summary = BackupStr.shareCodeDialogSummary(),
        show = showShareCodeDialog,
        liquidGlassBackdrop = liquidGlassBackdrop,
        onDismissRequest = {
            if (!isImportingShareCode) {
                showShareCodeDialog = false
                shareCodeInput = ""
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TextField(
                value = shareCodeInput,
                onValueChange = { shareCodeInput = it },
                label = BackupStr.shareCodeLabel(),
                modifier = Modifier.fillMaxWidth(),
                requestFocus = showShareCodeDialog
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlatTextButton(
                    text = CommonStr.cancel(),
                    onClick = {
                        if (!isImportingShareCode) {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            showShareCodeDialog = false
                            shareCodeInput = ""
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                FlatTextButton(
                    text = if (isImportingShareCode) BackupStr.importing() else BackupStr.fetchSchedule(),
                    onClick = {
                        if (isImportingShareCode) return@FlatTextButton
                        val code = shareCodeInput.trim()
                        if (code.isBlank()) {
                            showToast(BackupStr.enterShareCode())
                            return@FlatTextButton
                        }
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        isImportingShareCode = true
                        scope.launch {
                            try {
                                onFetchShareCode(code).fold(
                                    onSuccess = { fetched ->
                                        showShareCodeDialog = false
                                        shareCodeInput = ""
                                        pendingImportData = fetched.scheduleData
                                        pendingImportScheduleName = fetched.scheduleName
                                        showImportConfirmDialog = true
                                    },
                                    onFailure = { e ->
                                        showToast(e.message ?: BackupStr.shareCodeNotFound())
                                    }
                                )
                            } finally {
                                isImportingShareCode = false
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // WakeUp / 星链口令输入（始终挂载，靠 show 驱动退出动画）
    OverlayDialog(
        title = thirdPartySource.displayName,
        summary = BackupStr.thirdPartyCodeSummaryN(thirdPartySource.inputLabel),
        show = showThirdPartyCodeDialog,
        liquidGlassBackdrop = liquidGlassBackdrop,
        onDismissRequest = {
            if (!isImportingThirdParty) {
                showThirdPartyCodeDialog = false
                thirdPartyCodeInput = ""
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TextField(
                value = thirdPartyCodeInput,
                onValueChange = { thirdPartyCodeInput = it },
                label = thirdPartySource.inputLabel,
                modifier = Modifier.fillMaxWidth(),
                requestFocus = showThirdPartyCodeDialog
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlatTextButton(
                    text = CommonStr.cancel(),
                    onClick = {
                        if (!isImportingThirdParty) {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            showThirdPartyCodeDialog = false
                            thirdPartyCodeInput = ""
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                FlatTextButton(
                    text = if (isImportingThirdParty) BackupStr.importing() else BackupStr.fetchSchedule(),
                    onClick = {
                        if (isImportingThirdParty) return@FlatTextButton
                        val source = thirdPartySource
                        val code = thirdPartyCodeInput.trim()
                        if (code.isBlank()) {
                            showToast(BackupStr.enterInputN(source.inputLabel))
                            return@FlatTextButton
                        }
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        isImportingThirdParty = true
                        scope.launch {
                            try {
                                onImportThirdParty(source, code).fold(
                                    onSuccess = { payload ->
                                        showThirdPartyCodeDialog = false
                                        thirdPartyCodeInput = ""
                                        pendingThirdPartyPayload = payload
                                        pendingImportScheduleName = when (payload.source) {
                                            ThirdPartyShareSource.WakeUp -> BackupStr.wakeUpImportedName()
                                            ThirdPartyShareSource.StarLink -> BackupStr.starLinkImportedName()
                                        }
                                        showThirdPartyConfirmDialog = true
                                    },
                                    onFailure = { e ->
                                        showToast(e.message ?: BackupStr.thirdPartyCodeInvalid(), longDuration = true)
                                    }
                                )
                            } finally {
                                isImportingThirdParty = false
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // WakeUp / 星链：确认课表名后导入（始终挂载，退出动画期间保留文案）
    val thirdPartyConfirmSourceName = pendingThirdPartyPayload?.source?.displayName.orEmpty()
    val thirdPartyConfirmCourseCount = pendingThirdPartyPayload?.courseCount ?: 0
    // WakeUp / 星链：确认课表名后导入。与「文件 / 口令导入」共用同一个确认弹窗，
    // 撞名时同样能选覆盖 —— 以前这里也是撞名即失败。
    ScheduleImportConfirmDialog(
        show = showThirdPartyConfirmDialog,
        scheduleName = pendingImportScheduleName,
        onScheduleNameChange = { pendingImportScheduleName = it },
        existingNames = scheduleNames,
        liquidGlassBackdrop = liquidGlassBackdrop,
        newScheduleSummary = {
            if (thirdPartyConfirmSourceName.isEmpty()) {
                BackupStr.importCreatesNewSchedule()
            } else {
                BackupStr.thirdPartyConfirmSummaryN(thirdPartyConfirmSourceName, thirdPartyConfirmCourseCount)
            }
        },
        onDismiss = {
            if (!isImportingThirdParty) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                showThirdPartyConfirmDialog = false
            }
        },
        onConfirm = { name, overwrite ->
            pendingThirdPartyPayload?.let { payload ->
                val (_, message) = applyThirdPartySharePayload(
                    courseViewModel = courseViewModel,
                    scheduleViewModel = scheduleViewModel,
                    settingsViewModel = settingsViewModel,
                    scheduleName = name,
                    payload = payload,
                    overwriteExisting = overwrite,
                )
                showToast(message, longDuration = true)
            }
            showThirdPartyConfirmDialog = false
        }
    )
}

private fun buildExportJson(scheduleName: String): String? {
    val repository = CourseRepository()
    val data = buildShareScheduleMap(repository, scheduleName)
    if (data == null) {
        showToast(BackupStr.exportEmptyScheduleN(scheduleName))
        return null
    }
    return encodeBackupJson(data)
}

internal fun icsDatesForCourse(
    course: Course,
    semesterStartDate: LocalDate,
    rules: List<TeachingWeekReorganizationRule>,
): List<Pair<Int, LocalDate>> {
    val weeks = course.selectedWeeks.ifEmpty { (course.startWeek..course.endWeek).toList() }
    return weeks.asSequence().filter { course.isActiveInWeek(it) }.mapNotNull { week ->
        TeachingWeekReorganization.dateForPosition(semesterStartDate, week, course.dayOfWeek, rules)
            ?.let { week to it }
    }.toList()
}

internal fun icsEffectiveDatesForCourse(
    course: Course,
    semesterStartDate: LocalDate,
    rules: List<TeachingWeekReorganizationRule>,
    entriesByYear: Map<Int, List<HolidayEntry>>,
    exclusion: HolidayEndCourseExclusion,
    sectionTimes: Map<Int, String>,
    sectionCount: Int,
    totalWeeks: Int,
    lastWeekWithCourses: Int,
    beforeExclusion: HolidayBeforeCourseExclusion = HolidayBeforeCourseExclusion(),
): List<Pair<Int, LocalDate>> {
    val candidates = (icsDatesForCourse(course, semesterStartDate, rules).map { it.second } +
        entriesByYear.values.flatten().asSequence()
            .filter { it.type == HolidayManager.TYPE_WORKSWAP }
            .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
            .toList()).distinct().sorted()
    return candidates.mapNotNull { date ->
        val position = TeachingWeekReorganization.mapDate(semesterStartDate, date, rules)
        val swap = HolidayManager.entriesForDate(entriesByYear, date)
            .firstOrNull { it.type == HolidayManager.TYPE_WORKSWAP }
        // 调休跟随的是绝对日期，按当前课表换算 (周次, 星期)；老数据无 followDate 才回退
        val followDate = swap?.followLocalDate()
        val followPosition = followDate?.let {
            TeachingWeekReorganization.mapDate(semesterStartDate, it, rules)
        }
        val weekday = followPosition?.weekday
            ?: swap?.followWeekday?.takeIf { it in 1..7 }
            // Native 上 kotlinx-datetime 自带枚举只有 isoDayNumber 扩展。
            // 两者语义相同（1=周一…7=周日），但只有 isoDayNumber 跨平台。
            ?: followDate?.dayOfWeek?.isoDayNumber
            ?: position.weekday
        val week = (followPosition?.week
            ?: swap?.followWeek?.takeIf { it > 0 }?.toLong()
            ?: position.week)
            .takeIf { it in 1L..Int.MAX_VALUE.toLong() }?.toInt() ?: return@mapNotNull null
        val allowed = DayScheduleResolver.canResolveCourseCandidates(
            position, swap, week, totalWeeks, lastWeekWithCourses,
        ) && weekday == course.dayOfWeek && course.isActiveInWeek(week)
        val resolution = HolidayCourseExclusion.resolveDayCourses(
            entriesByYear = entriesByYear,
            date = date,
            exclusion = exclusion,
            beforeExclusion = beforeExclusion,
            candidates = { if (allowed) listOf(course) else emptyList() },
            sectionTimes = { sectionTimes },
            sectionCount = { sectionCount },
        )
        (week to date).takeIf { resolution.courses.isNotEmpty() }
    }
}

internal fun icsEventUid(courseId: String, teachingWeek: Int, date: LocalDate): String =
    "$courseId-$teachingWeek-${date.toString().replace("-", "")}@nexio-schedule"

/**
 * 一条待写进系统日历的课程事件；时间与地点都按「生效日 + 节次」算好。
 *
 * ICS 导出与「同步到日历」（Android 系统日历 / 鸿蒙 calendarManager）共用同一份事件生成，
 * [location] 统一为标准化 `地点｜教师`（仅教师 `｜教师`、仅地点 `地点`），两边完全一致。
 */
data class ScheduleCalendarEvent(
    val uid: String,
    val title: String,
    val location: String,
    val description: String,
    val start: LocalDateTime,
    val end: LocalDateTime,
)

/** 「同步到日历」的结果。未实现的平台恒为 [Unsupported]。 */
sealed interface CalendarSyncResult {
    /** 写入条数（已存在而跳过的也算成功）。 */
    data class Success(val count: Int) : CalendarSyncResult
    data object PermissionDenied : CalendarSyncResult
    data object NoWritableCalendar : CalendarSyncResult
    data object Failed : CalendarSyncResult
    data object Unsupported : CalendarSyncResult
}

/**
 * 把某张课表展开成逐节课的事件列表；课表为空时弹 toast 并返回 null。
 *
 * [buildExportIcs] 和宿主的「同步到日历」都走这里，时间口径只有一份。
 * 节次时间可能越界（如 24:00），`LocalTime` 入参越界会抛异常，故夹取到 23:59。
 */
fun buildScheduleCalendarEvents(scheduleName: String): List<ScheduleCalendarEvent>? {
    val repository = CourseRepository()
    val courses = repository.getCoursesForSchedule(scheduleName)
    if (courses.isEmpty()) {
        showToast(BackupStr.exportEmptyScheduleN(scheduleName))
        return null
    }

    val sectionTimes = repository.getSectionTimes(scheduleName)
    val semesterStartDate = LocalDate.parse(repository.getClassStartTime(scheduleName).replace('/', '-'))
    val rules = repository.getTeachingWeekReorganizations(scheduleName)
    val holidayEntries = HolidayManager.loadAllByYear()
    val holidayExclusion = HolidayManager.loadEndCourseExclusion()
    val holidayBeforeExclusion =
        HolidayManager.loadBeforeCourseExclusion()
    val sectionCount = repository.getMorningSections(scheduleName) +
        repository.getAfternoonSections(scheduleName) + repository.getEveningSections(scheduleName)
    val lastWeekWithCourses = courses.maxOfOrNull {
        it.selectedWeeks.maxOrNull() ?: it.endWeek
    } ?: 0

    val events = ArrayList<ScheduleCalendarEvent>(courses.size * 8)
    for (course in courses) {
        val startSectionTime = course.getEffectiveStartTime(sectionTimes) ?: continue
        val endSectionTime = course.getEffectiveEndTime(sectionTimes) ?: continue

        val startHour = startSectionTime.substringBefore("-").substringBefore(":").toIntOrNull() ?: 8
        val startMinute = startSectionTime.substringBefore("-").substringAfter(":").toIntOrNull() ?: 0
        val endHour = endSectionTime.substringAfter("-").substringBefore(":").toIntOrNull() ?: 9
        val endMinute = endSectionTime.substringAfter("-").substringAfter(":").toIntOrNull() ?: 0

        // 为每个周次生成独立事件（避免非连续周的 RRULE 问题）
        for ((week, actualDate) in icsEffectiveDatesForCourse(
            course, semesterStartDate, rules, holidayEntries, holidayExclusion,
            sectionTimes, sectionCount, repository.getTotalWeeks(scheduleName), lastWeekWithCourses,
            holidayBeforeExclusion,
        )) {
            val startTime = LocalTime(startHour.coerceIn(0, 23), startMinute.coerceIn(0, 59), 0)
            val endTime = LocalTime(endHour.coerceIn(0, 23), endMinute.coerceIn(0, 59), 0)
            // 跨午夜课（23:00-00:30）：DTEND 必须落到次日。否则 ICS 里 end < start，
            // 日历侧显示 0/负时长；再导回本 App 还会撞 endMinutes > startMinutes 断言，
            // 导致整份 ICS 导入失败。
            val crossesMidnight = endTime <= startTime
            events += ScheduleCalendarEvent(
                uid = icsEventUid(course.id, week, actualDate),
                title = course.name,
                // 统一 LOCATION 规范：`地点｜教师`（仅教师为 `｜教师`，仅地点为 `地点`），
                // 不再用前导/尾随空格表达，也无需额外扩展属性。
                location = formatIcsLocation(course.classroom, course.teacher),
                // 备注写入 ICS DESCRIPTION / 系统日历备注，导入侧按同一口径读回课程备注
                description = course.noteForWeek(week),
                start = LocalDateTime(actualDate, startTime),
                end = LocalDateTime(
                    if (crossesMidnight) actualDate.plusDays(1) else actualDate,
                    endTime,
                ),
            )
        }
    }
    return events
}

/** 组装 ICS 文本（`DTSTART/DTEND` 用 [LocalDateTime] + [formatIcsTimestamp]）。 */
private fun buildExportIcs(scheduleName: String): String? {
    val events = buildScheduleCalendarEvents(scheduleName) ?: return null
    val lines = ArrayList<String>()
    lines += "BEGIN:VCALENDAR"
    lines += "VERSION:2.0"
    lines += "PRODID:-//Nexio Schedule//Course Schedule//CN"
    lines += "CALSCALE:GREGORIAN"
    lines += "METHOD:PUBLISH"

    for ((uid, title, location, description, start, end) in events) {
        lines += "BEGIN:VEVENT"
        lines += "UID:$uid"
        lines += "DTSTART:${start.formatIcsTimestamp()}"
        lines += "DTEND:${end.formatIcsTimestamp()}"
        lines += "RRULE:FREQ=WEEKLY;COUNT=1"
        lines += "SUMMARY:${escapeIcsText(title)}"
        if (location.isNotBlank()) lines += "LOCATION:${escapeIcsText(location)}"
        if (description.isNotBlank()) lines += "DESCRIPTION:${escapeIcsText(description)}"
        lines += "END:VEVENT"
    }

    lines += "END:VCALENDAR"
    // RFC 5545：CRLF 换行；长行按 75 字节折行；TEXT 值需转义逗号/分号/反斜杠/换行。
    return lines.joinToString("\r\n") { foldIcsLine(it) } + "\r\n"
}
