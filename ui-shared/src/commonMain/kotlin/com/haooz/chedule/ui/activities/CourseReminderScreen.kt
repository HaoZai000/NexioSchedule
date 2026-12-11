package com.haooz.chedule.ui.activities

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.platform.NoopReminderController
import com.haooz.chedule.data.platform.ReminderController
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.ReminderStr
import com.haooz.nexioui.dropdown.OptionDropdownMenu
import com.haooz.nexioui.basiccomponent.BasicComponent
import com.haooz.nexioui.cardexpand.CardExpand
import com.haooz.nexioui.cardexpand.cardContentSize
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.chedule.ui.utils.TransitionLayerSnapshot
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.viewmodel.SettingsViewModel
import com.haooz.chedule.viewmodel.settingsViewModel
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.dropdown.DropdownDefaults
import com.haooz.nexioui.dropdown.DropdownEntry
import com.haooz.nexioui.dropdown.DropdownItem
import androidx.compose.material3.Icon
import com.haooz.nexioui.numberpicker.NumberPicker
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.basic.ArrowRight
import com.haooz.nexioui.divider.HorizontalDivider
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.switch.Switch
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.arrowpreference.ArrowPreference
import com.haooz.nexioui.switchpreference.SwitchPreference
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.scrolledge.scrollEdge

/** 提醒流程日志，仅在录制开启时写入。 */
private fun rlog(event: String, detail: String = "") {
    com.haooz.chedule.ui.utils.FeatureLog.reminderFlow(event, detail)
}

/** [rlog] 的惰性版本，未录制时跳过 detail 计算。 */
private fun rlog(event: String, detail: () -> String) {
    com.haooz.chedule.ui.utils.FeatureLog.reminderFlow(event, detail)
}

private val StatusGreen = ComposeColor(0xFF4CAF50)
private val StatusAmber = ComposeColor(0xFFFFB347)

private fun pad2(n: Int): String = n.toString().padStart(2, '0')

private fun pad2(hour: Int, minute: Int): String = "${pad2(hour)}:${pad2(minute)}"

/** 设置行右侧的「当前值 + 箭头」，仅展示，点击由整行处理。 */
@Composable
private fun ValueChevron(text: String, enabled: Boolean) {
    val tint = if (enabled) {
        NexioTheme.colorScheme.onSurfaceVariantActions
    } else {
        NexioTheme.colorScheme.disabledOnSurface
    }
    Row(
        modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = NexioIcons.Basic.ArrowRight,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(width = 10.dp, height = 16.dp),
        )
    }
}

/** 整行点击触发 [onRowClick]，仅右侧开关切换状态。 */
@Composable
private fun ReminderSwitchRow(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onRowClick: () -> Unit,
    endActions: @Composable RowScope.() -> Unit = {},
) {
    BasicComponent(
        title = title,
        enabled = enabled,
        onClick = onRowClick,
        endActions = {
            Row(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .align(Alignment.CenterVertically)
                    .weight(1f, fill = false),
            ) { endActions() }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        },
    )
}

/** 卡片内的待处理提示：琥珀圆点 + 说明，可带一个动作。 */
@Composable
internal fun ReminderHintRow(
    text: String,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(StatusAmber)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            fontSize = 14.sp,
            color = StatusAmber,
            modifier = Modifier.weight(1f),
        )
        if (action != null) {
            Text(
                text = action,
                fontSize = 14.sp,
                color = NexioTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(ContinuousRoundedRectangle(8.dp))
                    .clickable { onAction() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

/** 权限行右侧状态：就绪染绿，否则用次要色。 */
@Composable
private fun PermissionStatusText(good: Boolean, goodText: String, badText: String) {
    Text(
        text = if (good) goodText else badText,
        fontSize = 14.sp,
        color = if (good) StatusGreen else NexioTheme.colorScheme.onSurfaceVariantActions,
        textAlign = TextAlign.End,
    )
}

/** 可按平台隐藏的权限条目，避免显示没有对应系统概念的入口。 */
enum class ReminderPermissionRow {
    EXACT_ALARM,
    BATTERY_OPTIMIZATION,
    DND,
    AUTOSTART,
}

/**
 * 课程提醒设置页：按总开关、提醒内容、上课勿扰、通知外观、权限与增强分区排布。
 *
 * @param appearanceHost 路由层持有的通知外观浮层状态。
 */
@Composable
fun CourseReminderScreen(
    settingsViewModel: SettingsViewModel = settingsViewModel(),
    scrollBehavior: SharedScrollBehavior? = null,
    liquidGlassBackdrop: com.haooz.softglass.backdrop.GlassBackdrop? = null,
    reminderController: ReminderController = NoopReminderController,
    hiddenPermissionRows: Set<ReminderPermissionRow> = emptySet(),
    appearanceHost: ReminderAppearanceHost = remember { ReminderAppearanceHost() },
) {
    val preClassReminder by settingsViewModel.preClassReminder.collectAsState()
    val preClassReminderMinutes by settingsViewModel.preClassReminderMinutes.collectAsState()
    val preClassReminderStartSection by settingsViewModel.preClassReminderStartSection.collectAsState()
    val preClassReminderEndSection by settingsViewModel.preClassReminderEndSection.collectAsState()
    val morningSections by settingsViewModel.morningSections.collectAsState()
    val afternoonSections by settingsViewModel.afternoonSections.collectAsState()
    val eveningSections by settingsViewModel.eveningSections.collectAsState()
    val totalSections = (morningSections + afternoonSections + eveningSections).coerceAtLeast(1)
    val nextDayReminder by settingsViewModel.nextDayReminder.collectAsState()
    val nextDayReminderHour by settingsViewModel.nextDayReminderHour.collectAsState()
    val nextDayReminderMinute by settingsViewModel.nextDayReminderMinute.collectAsState()
    val classDndEnabled by settingsViewModel.classDndEnabled.collectAsState()
    val classDndMode by settingsViewModel.classDndMode.collectAsState()
    val reminderPrefs = remember { AppStorage.store("course_reminder_prefs") }
    var isIgnoringBattery by remember { mutableStateOf(true) }
    val hapticFeedback = LocalHapticFeedback.current

    val appearanceStyle = appearanceHost.style

    // 入口卡快照：浮层形变首帧用它占位。
    val entryLayer = rememberGraphicsLayer()
    var entryShotRequested by remember { mutableIntStateOf(0) }
    val entryRecorded = remember { intArrayOf(-1) }
    LaunchedEffect(entryShotRequested) {
        if (entryShotRequested == 0) return@LaunchedEffect
        while (entryRecorded[0] != entryShotRequested) withFrameNanos { }
        appearanceHost.entrySnapshot =
            if (entryLayer.size.width > 0 && entryLayer.size.height > 0) {
                TransitionLayerSnapshot(entryLayer)
            } else {
                null
            }
    }

    var showPreClassDialog by remember { mutableStateOf(false) }
    var tempMinutes by remember { mutableIntStateOf(preClassReminderMinutes) }
    var tempStartSection by remember { mutableIntStateOf(preClassReminderStartSection) }
    var tempEndSection by remember(totalSections) {
        mutableIntStateOf(
            if (preClassReminderEndSection <= 0) totalSections else preClassReminderEndSection
        )
    }
    var showTimeDialog by remember { mutableStateOf(false) }
    var tempHour by remember { mutableIntStateOf(nextDayReminderHour) }
    var tempMinute by remember { mutableIntStateOf(nextDayReminderMinute) }

    var shizukuRunning by remember { mutableStateOf(false) }
    var shizukuAuthorized by remember { mutableStateOf(false) }
    var isIslandSupported by remember { mutableStateOf(false) }

    var showIslandCard by remember { mutableStateOf(false) }
    val isHyperIsland = isIslandSupported

    val silentNeedsShizuku = reminderController.silentModeNeedsShizuku()
    val shizukuReady = shizukuRunning && shizukuAuthorized

    val shizukuInUse = (appearanceStyle == REMINDER_STYLE_ISLAND && showIslandCard) ||
        (classDndEnabled && classDndMode == ReminderController.MODE_SILENT && silentNeedsShizuku)

    var inClassEnabled by remember {
        mutableStateOf(reminderController.isInClassEnabled())
    }

    var inClassTimingMode by remember {
        mutableIntStateOf(reminderController.getInClassTimingMode())
    }
    var inClassLeadMinutes by remember {
        mutableIntStateOf(reminderController.getInClassLeadMinutes())
    }
    var showInClassTimingDialog by remember { mutableStateOf(false) }
    var tempInClassTimingMode by remember { mutableIntStateOf(inClassTimingMode) }
    var tempInClassLeadMinutes by remember { mutableIntStateOf(inClassLeadMinutes) }

    val masterEnabled = preClassReminder || nextDayReminder
    val dndSupported = reminderController.supportsDnd()

    // 总开关关闭时联动关闭勿扰与课中提醒。
    val disableMasterDependentSwitches = {
        settingsViewModel.setClassDndEnabled(false)
        inClassEnabled = false
        reminderPrefs.edit { putBoolean(ReminderController.KEY_IN_CLASS, false) }
    }
    var permissionRefreshKey by remember { mutableIntStateOf(0) }

    val onBatterySettingsResult: () -> Unit = {
        isIgnoringBattery = reminderController.isIgnoringBatteryOptimizations()
        permissionRefreshKey++
    }
    var canPostPromoted by remember { mutableStateOf(false) }
    var canScheduleExactAlarms by remember { mutableStateOf(true) }
    var dndPermissionGranted by remember { mutableStateOf(false) }

    // 回调在从系统设置返回时才触发，需读取最新的 masterEnabled。
    val onDndPermissionResult by rememberUpdatedState {
        dndPermissionGranted = reminderController.isDndPermissionGranted()
        rlog("permission_dnd_result", "granted=$dndPermissionGranted")
        permissionRefreshKey++
        if (dndPermissionGranted && masterEnabled) {
            reminderController.startReminderService()
            rlog("reminder_service", "start_after_dnd_grant")
        }
    }

    val onPromotedSettingsResult: () -> Unit = {
        canPostPromoted = reminderController.canPostPromotedNotifications()
    }

    val onExactAlarmResult by rememberUpdatedState {
        canScheduleExactAlarms = reminderController.canScheduleExactAlarms()
        rlog("permission_exact_alarm_result", "granted=$canScheduleExactAlarms")
        if (canScheduleExactAlarms && masterEnabled) {
            reminderController.startReminderService()
            rlog("reminder_service", "start_after_exact_alarm_grant")
        }
    }

    // 能力探测不受总开关约束，权限与外观摘要需显示真实状态。
    LaunchedEffect(masterEnabled) {
        rlog("page_state_snapshot") {
            "master=$masterEnabled pre=$preClassReminder next=$nextDayReminder " +
                "inClass=$inClassEnabled dnd=$classDndEnabled dndMode=$classDndMode " +
                "style=$appearanceStyle preMin=$preClassReminderMinutes " +
                "nextTime=${pad2(nextDayReminderHour, nextDayReminderMinute)}"
        }
        isIgnoringBattery = reminderController.isIgnoringBatteryOptimizations()
        canPostPromoted = reminderController.canPostPromotedNotifications()
        canScheduleExactAlarms = reminderController.canScheduleExactAlarms()
        shizukuRunning = reminderController.isShizukuRunning()
        shizukuAuthorized = reminderController.isShizukuAuthorized()
        isIslandSupported = reminderController.isIslandSupported()
        showIslandCard = isIslandSupported || reminderController.supportsLiveActivity()
        dndPermissionGranted = reminderController.isDndPermissionGranted()

        // 设备既无岛也无实况容器时，样式回落到实况通知。
        if (!showIslandCard && appearanceHost.style == REMINDER_STYLE_ISLAND) {
            appearanceHost.style = REMINDER_STYLE_LIVE
            CourseRepository().setNotificationStyle(REMINDER_STYLE_LIVE)
            settingsViewModel.setIslandNotification(false)
        }
    }

    LaunchedEffect(permissionRefreshKey) {
        if (permissionRefreshKey > 0) {
            isIgnoringBattery = reminderController.isIgnoringBatteryOptimizations()
            canPostPromoted = reminderController.canPostPromotedNotifications()
            canScheduleExactAlarms = reminderController.canScheduleExactAlarms()
            dndPermissionGranted = reminderController.isDndPermissionGranted()
            shizukuRunning = reminderController.isShizukuRunning()
            shizukuAuthorized = reminderController.isShizukuAuthorized()

            reminderController.startReminderService()
        }
    }

    var pendingPermissionAction by remember { mutableStateOf<Boolean?>(null) }

    val onNotificationPermissionResult: (Boolean) -> Unit = { granted ->
        rlog("permission_notification_result", "granted=$granted pending=$pendingPermissionAction")
        if (granted) {
            reminderController.startReminderService()
            pendingPermissionAction?.let { enable ->
                rlog("permission_notification_apply_pending", "enable=$enable")
                settingsViewModel.setPreClassReminder(enable)
                settingsViewModel.setNextDayReminder(enable)
                if (!enable) {
                    disableMasterDependentSwitches()
                }
                if (enable) {
                    reminderController.startReminderService()
                    rlog("reminder_service", "start_after_notif_grant")
                } else {
                    reminderController.stopReminderService()
                    rlog("reminder_service", "stop_after_notif_grant")
                }
            }
            pendingPermissionAction = null
        } else {
            pendingPermissionAction = null
            rlog("permission_notification_denied")
            showToast(ReminderStr.notificationPermissionRequired())
        }
    }

    /** 无通知权限时发起授权并记录待恢复的开关；返回 false 表示本次切换已中断。 */
    fun ensureNotificationPermission(want: Boolean, tag: String): Boolean {
        if (reminderController.hasNotificationPermission()) return true
        rlog("${tag}_permission_blocked", "want=$want")
        pendingPermissionAction = want
        reminderController.requestNotificationPermission(onNotificationPermissionResult)
        return false
    }

    val liquidGlassDropdownColors = DropdownDefaults.dropdownColors(
        containerColor = Color.Transparent,
        selectedContainerColor = Color.Transparent,
    )
    val isTablet = isTabletWidth()
    val tabletHorizontalPadding = if (isTablet) 20.dp else 16.dp

    // 只统计本平台实际显示的权限行。
    val pendingPermissionCount = listOf(
        reminderController.supportsPromotedNotifications && !canPostPromoted,
        ReminderPermissionRow.EXACT_ALARM !in hiddenPermissionRows && !canScheduleExactAlarms,
        ReminderPermissionRow.BATTERY_OPTIMIZATION !in hiddenPermissionRows && !isIgnoringBattery,
        ReminderPermissionRow.DND !in hiddenPermissionRows && dndSupported && !dndPermissionGranted,
        shizukuInUse && !shizukuReady,
    ).count { it }

    val appearanceSummary = when (appearanceStyle) {
        REMINDER_STYLE_PLAIN -> ReminderStr.stylePlain()
        REMINDER_STYLE_ISLAND ->
            if (isHyperIsland) ReminderStr.xiaomiSuperIsland() else ReminderStr.dynamicIsland()
        else -> ReminderStr.styleLive()
    }

    // 切样式时写仓库与 ViewModel，并重排提醒使新样式立即生效。
    val applyStyle: (Int) -> Unit = applyStyle@{ style ->
        if (style == appearanceHost.style) return@applyStyle
        rlog("notification_style", "style=$style")
        appearanceHost.style = style
        CourseRepository().setNotificationStyle(style)
        settingsViewModel.setIslandNotification(style == REMINDER_STYLE_ISLAND)
        reminderController.startReminderService()
    }

    SideEffect {
        appearanceHost.isHyperIsland = isHyperIsland
        appearanceHost.hasContainer = showIslandCard
        appearanceHost.supportsLiveActivity = reminderController.supportsLiveActivity()
        appearanceHost.canPostPromoted = canPostPromoted
        appearanceHost.shizukuRunning = shizukuRunning
        appearanceHost.shizukuAuthorized = shizukuAuthorized
        appearanceHost.onStyleChange = applyStyle
        appearanceHost.onRequestShizuku = {
            if (!shizukuRunning) {
                showToast(ReminderStr.installShizuku())
            } else {
                reminderController.requestShizukuPermission { granted ->
                    shizukuAuthorized = granted
                    if (!granted) showToast(ReminderStr.shizukuAuthFailed())
                }
            }
        }

        appearanceHost.onPrefsChanged = {
            reminderController.startReminderService()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {}
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                val listState = rememberLazyListState()
                // 间距由各卡自身的 bottom padding 提供，条件卡收起时不留空档。
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize()
                        .scrollEdge(listState, scrollBehavior)
                        .scrollEndHaptic(
                            hapticFeedbackType = HapticFeedbackType.TextHandleMove
                        )
                        .collapsibleTopInset(scrollBehavior)
                        .then(
                            scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier
                        ),
                    contentPadding = PaddingValues(
                        start = tabletHorizontalPadding,
                        top = paddingValues.calculateTopPadding() + CollapsibleTopAppBarDefaults.CollapsedHeight +
                            pageTopExtra(isTablet, hasSmallTitle = false),
                        end = tabletHorizontalPadding,
                        bottom = 120.dp
                    ),

                    verticalArrangement = Arrangement.Top
                ) {

                    // 总开关：直接展示当前提醒组合。
                    item(key = "reminder_master") {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            insideMargin = PaddingValues(0.dp)
                        ) {
                            SwitchPreference(
                                title = ReminderStr.enableReminders(),
                                checked = masterEnabled,
                                onCheckedChange = {
                                    if (!ensureNotificationPermission(it, "master_switch")) {
                                        return@SwitchPreference
                                    }
                                    rlog("master_switch", "on=$it")
                                    settingsViewModel.setPreClassReminder(it)
                                    settingsViewModel.setNextDayReminder(it)
                                    if (!it) {
                                        disableMasterDependentSwitches()
                                    }
                                    if (it) {
                                        reminderController.startReminderService()
                                        rlog("reminder_service", "start")
                                    } else {
                                        reminderController.stopReminderService()
                                        rlog("reminder_service", "stop")
                                    }
                                }
                            )
                        }
                    }

                    // 提醒内容：三个开关，当前值显示在行尾。
                    item(key = "section_reminders") {
                        SmallTitle(text = ReminderStr.sectionReminders())
                    }
                    item(key = "reminder_timing") {
                        // 结束节存 0 表示不限；存真实节数会在总节数调大后失真。
                        val reminderAllSections = preClassReminderStartSection <= 1 &&
                            (preClassReminderEndSection !in 1..<totalSections)
                        val reminderSectionLabel = when {
                            reminderAllSections -> ReminderStr.allSections()
                            preClassReminderEndSection !in 1..<totalSections ->
                                ReminderStr.sectionRangeFromN(preClassReminderStartSection)
                            preClassReminderStartSection <= 1 ->
                                ReminderStr.sectionRangeUntilN(preClassReminderEndSection)
                            else -> ReminderStr.sectionRangeN(
                                preClassReminderStartSection,
                                preClassReminderEndSection
                            )
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            insideMargin = PaddingValues(0.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                val openPreClassDialog: () -> Unit = {
                                    rlog(
                                        "preclass_settings_dialog_open",
                                        "cur=${preClassReminderMinutes}min start=$preClassReminderStartSection end=$preClassReminderEndSection"
                                    )
                                    tempMinutes = preClassReminderMinutes
                                    tempStartSection = preClassReminderStartSection
                                        .coerceIn(1, totalSections)
                                    tempEndSection =
                                        if (preClassReminderEndSection <= 0) {
                                            totalSections
                                        } else {
                                            preClassReminderEndSection
                                                .coerceIn(tempStartSection, totalSections)
                                        }
                                    showPreClassDialog = true
                                }
                                ReminderSwitchRow(
                                    title = ReminderStr.preClassReminder(),
                                    checked = preClassReminder,
                                    enabled = masterEnabled,
                                    onCheckedChange = {
                                        if (!ensureNotificationPermission(it, "preclass")) {
                                            return@ReminderSwitchRow
                                        }
                                        rlog("preclass_switch", "on=$it")
                                        settingsViewModel.setPreClassReminder(it)
                                        reminderController.startReminderService()
                                        rlog("reminder_service", "start_after_preclass")
                                    },
                                    onRowClick = openPreClassDialog,
                                    endActions = {
                                        ValueChevron(
                                            text = ReminderStr.minutesN(preClassReminderMinutes) +
                                                if (reminderAllSections) "" else " · $reminderSectionLabel",
                                            enabled = masterEnabled,
                                        )
                                    }
                                )
                                val openNextDayDialog: () -> Unit = {
                                    rlog("nextday_time_dialog_open") {
                                        "cur=${pad2(nextDayReminderHour, nextDayReminderMinute)}"
                                    }
                                    tempHour = nextDayReminderHour
                                    tempMinute = nextDayReminderMinute
                                    showTimeDialog = true
                                }
                                ReminderSwitchRow(
                                    title = ReminderStr.nextDayReminder(),
                                    checked = nextDayReminder,
                                    enabled = masterEnabled,
                                    onCheckedChange = {
                                        if (!ensureNotificationPermission(it, "nextday")) {
                                            return@ReminderSwitchRow
                                        }
                                        rlog("nextday_switch", "on=$it")
                                        settingsViewModel.setNextDayReminder(it)
                                        reminderController.startReminderService()
                                        rlog("reminder_service", "start_after_nextday")
                                    },
                                    onRowClick = openNextDayDialog,
                                    endActions = {
                                        ValueChevron(
                                            text = pad2(nextDayReminderHour, nextDayReminderMinute),
                                            enabled = masterEnabled,
                                        )
                                    }
                                )
                                val openInClassDialog: () -> Unit = {
                                    rlog(
                                        "inclass_timing_dialog_open",
                                        "mode=$inClassTimingMode lead=${inClassLeadMinutes}min"
                                    )
                                    tempInClassTimingMode = inClassTimingMode
                                    tempInClassLeadMinutes = inClassLeadMinutes
                                    showInClassTimingDialog = true
                                }
                                ReminderSwitchRow(
                                    title = ReminderStr.inClassReminder(),
                                    checked = inClassEnabled,
                                    enabled = masterEnabled,
                                    onCheckedChange = {
                                        rlog("inclass_switch", "on=$it")
                                        inClassEnabled = it
                                        reminderPrefs.edit { putBoolean(ReminderController.KEY_IN_CLASS, it) }
                                    },
                                    onRowClick = openInClassDialog,
                                    endActions = {
                                        ValueChevron(
                                            text = if (inClassTimingMode == ReminderController.IN_CLASS_TIMING_FULL) {
                                                ReminderStr.inClassTimingFull()
                                            } else {
                                                ReminderStr.beforeEndN(inClassLeadMinutes)
                                            },
                                            enabled = masterEnabled,
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // 外观卡独立成卡；浮层由路由层绘制在顶栏之上。
                    item(key = "reminder_appearance") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .graphicsLayer {
                                    alpha = if (appearanceHost.panelSettled) 0f else 1f
                                }
                                .onGloballyPositioned {
                                    appearanceHost.origin = it.boundsInWindow()
                                }
                                .drawWithContent {
                                    if (entryRecorded[0] != entryShotRequested) {
                                        entryLayer.record {
                                            this@drawWithContent.drawContent()
                                        }
                                        entryRecorded[0] = entryShotRequested
                                        drawLayer(entryLayer)
                                    } else {
                                        drawContent()
                                    }
                                },
                            insideMargin = PaddingValues(0.dp)
                        ) {
                            ArrowPreference(
                                title = ReminderStr.sectionAppearance(),
                                endActions = {
                                    Text(
                                        text = appearanceSummary,
                                        fontSize = 14.sp,
                                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                onClick = {
                                    rlog("appearance_overlay_open", "style=${appearanceHost.style}")
                                    entryShotRequested += 1
                                    appearanceHost.open()
                                }
                            )
                        }
                    }

                    if (dndSupported) {
                        // 上课勿扰：档位仅在开启后展开。
                        item(key = "section_dnd") {
                            SmallTitle(text = ReminderStr.sectionDnd())
                        }
                        item(key = "reminder_dnd") {
                            val selectMode: (Int) -> Unit = { mode ->
                                rlog("dnd_mode_select", "mode=$mode")
                                settingsViewModel.setClassDndMode(mode)

                                if (!reminderController.isDndPermissionGranted()) {
                                    rlog("dnd_mode_permission_needed", "mode=$mode")
                                    showToast(ReminderStr.dndModeNeedsPermission())
                                    reminderController.openNotificationAccessSettings { onDndPermissionResult() }
                                }
                                reminderController.startReminderService()
                                rlog("reminder_service", "start_after_dnd_mode")
                            }
                            val modeEntry = remember(
                                classDndMode,
                                silentNeedsShizuku,
                                shizukuReady
                            ) {
                                DropdownEntry(
                                    items = listOf(
                                        DropdownItem(
                                            text = ReminderStr.dndModeTotalSilence(),
                                            summary = ReminderStr.dndModeTotalSilenceSummary(),
                                            selected = classDndMode == ReminderController.MODE_DND,
                                            onClick = { selectMode(ReminderController.MODE_DND) }
                                        ),
                                        DropdownItem(
                                            text = ReminderStr.dndModeSilent(),
                                            summary = ReminderStr.dndModeSilentSummary(),
                                            selected = classDndMode == ReminderController.MODE_SILENT,
                                            onClick = { selectMode(ReminderController.MODE_SILENT) }
                                        ),
                                        DropdownItem(
                                            text = ReminderStr.dndModePriority(),
                                            summary = ReminderStr.dndModePrioritySummary(),
                                            selected = classDndMode == ReminderController.MODE_PRIORITY,
                                            onClick = { selectMode(ReminderController.MODE_PRIORITY) }
                                        )
                                    )
                                )
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                insideMargin = PaddingValues(0.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().cardContentSize()
                                ) {
                                    SwitchPreference(
                                        title = ReminderStr.autoDnd(),
                                        summary = if (!dndPermissionGranted) {
                                            ReminderStr.autoDndNeedsPermission()
                                        } else {
                                            ReminderStr.autoDndSummary()
                                        },
                                        checked = classDndEnabled,

                                        enabled = masterEnabled,
                                        onCheckedChange = { enable ->
                                            rlog("dnd_switch", "on=$enable perm=$dndPermissionGranted")
                                            settingsViewModel.setClassDndEnabled(enable)
                                            if (enable && !reminderController.isDndPermissionGranted()) {
                                                rlog("dnd_permission_launch")
                                                reminderController.openNotificationAccessSettings { onDndPermissionResult() }
                                            }
                                            reminderController.startReminderService()
                                            rlog("reminder_service", "start_after_dnd")
                                        }
                                    )
                                    CardExpand(visible = classDndEnabled && masterEnabled) {
                                        OptionDropdownMenu(
                                            title = ReminderStr.dndModeTitle(),
                                            entry = modeEntry,
                                            collapseOnSelection = true,
                                            enabled = masterEnabled,
                                            liquidGlassBackdrop = liquidGlassBackdrop,
                                            dropdownColors = liquidGlassDropdownColors,
                                        )

                                        if (!dndPermissionGranted) {
                                            ReminderHintRow(
                                                text = ReminderStr.dndMissingShort(),
                                                action = ReminderStr.grantAction(),
                                            ) {
                                                rlog("dnd_permission_launch_from_hint")
                                                try {
                                                    reminderController.openNotificationAccessSettings { onDndPermissionResult() }
                                                } catch (_: Exception) {
                                                    showToast(ReminderStr.dndPermissionManual())
                                                }
                                            }
                                        } else if (silentNeedsShizuku &&
                                            classDndMode == ReminderController.MODE_SILENT && !shizukuReady
                                        ) {
                                            if (!shizukuRunning) {
                                                ReminderHintRow(text = ReminderStr.installShizuku())
                                            } else {
                                                ReminderHintRow(
                                                    text = ReminderStr.shizukuStatus() + " · " +
                                                        ReminderStr.notAuthorized(),
                                                    action = ReminderStr.authorizeShizuku(),
                                                ) {
                                                    rlog("dnd_shizuku_launch_from_hint")
                                                    reminderController.requestShizukuPermission { granted ->
                                                        shizukuAuthorized = granted
                                                        if (!granted) showToast(ReminderStr.shizukuAuthFailed())
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 权限卡只有 Android 有：其它平台没有可授予的系统权限，渲染出来就是一排点不动的待处理
                    if (reminderController.supportsPermissionChecklist) {
                        // 权限与增强：概要行 + 分割线，权限项常显。
                        item(key = "reminder_permissions") {
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                insideMargin = PaddingValues(0.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = if (pendingPermissionCount == 0) {
                                            ReminderStr.allReady()
                                        } else {
                                            ReminderStr.pendingN(pendingPermissionCount)
                                        },
                                        fontSize = 17.sp,
                                        color = if (pendingPermissionCount == 0) {
                                            StatusGreen
                                        } else {
                                            StatusAmber
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 16.dp),
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    if (reminderController.supportsPromotedNotifications) {
                                        ArrowPreference(
                                            title = ReminderStr.liveNotificationPermission(),
                                            endActions = {
                                                PermissionStatusText(
                                                    good = canPostPromoted,
                                                    goodText = ReminderStr.authorized(),
                                                    badText = ReminderStr.notAuthorized(),
                                                )
                                            },
                                            onClick = {
                                                rlog("permission_promoted_click", "granted=$canPostPromoted")
                                                if (!canPostPromoted) {
                                                    rlog("permission_promoted_launch")

                                                    reminderController.openPromotedNotificationSettings(onPromotedSettingsResult)
                                                }
                                            }
                                        )
                                    }
                                        if (ReminderPermissionRow.EXACT_ALARM !in hiddenPermissionRows) {
                                            ArrowPreference(
                                                title = ReminderStr.exactAlarmPermission(),
                                                endActions = {
                                                    PermissionStatusText(
                                                        good = canScheduleExactAlarms,
                                                        goodText = ReminderStr.authorized(),
                                                        badText = ReminderStr.notAuthorized(),
                                                    )
                                                },
                                                onClick = {
                                                    rlog("permission_exact_alarm_click", "granted=$canScheduleExactAlarms")
                                                    if (!canScheduleExactAlarms) {
                                                        rlog("permission_exact_alarm_launch")
                                                        reminderController.openExactAlarmSettings { onExactAlarmResult() }
                                                    }
                                                }
                                            )
                                        }
                                        if (ReminderPermissionRow.BATTERY_OPTIMIZATION !in hiddenPermissionRows) {
                                            ArrowPreference(
                                                title = ReminderStr.batteryOptimization(),
                                                endActions = {
                                                    PermissionStatusText(
                                                        good = isIgnoringBattery,
                                                        goodText = ReminderStr.optimizationDisabled(),
                                                        badText = ReminderStr.optimizationNotDisabled(),
                                                    )
                                                },
                                                onClick = {
                                                    rlog("permission_battery_click", "ignoring=$isIgnoringBattery")
                                                    if (!isIgnoringBattery) {
                                                        rlog("permission_battery_launch")

                                                        reminderController.openBatteryOptimizationSettings(onBatterySettingsResult)
                                                    }
                                                }
                                            )
                                        }
                                        if (ReminderPermissionRow.DND !in hiddenPermissionRows) {
                                            ArrowPreference(
                                                title = ReminderStr.dndPermission(),
                                                endActions = {
                                                    PermissionStatusText(
                                                        good = dndPermissionGranted,
                                                        goodText = ReminderStr.authorized(),
                                                        badText = ReminderStr.notAuthorized(),
                                                    )
                                                },
                                                onClick = {
                                                    rlog("permission_dnd_click", "granted=$dndPermissionGranted")
                                                    if (!dndPermissionGranted) {
                                                        rlog("permission_dnd_launch")
                                                        try {
                                                            reminderController.openNotificationAccessSettings { onDndPermissionResult() }
                                                        } catch (_: Exception) {
                                                            showToast(ReminderStr.dndPermissionManual())
                                                        }
                                                    }
                                                }
                                            )
                                        }

                                        if (shizukuInUse) {
                                            ArrowPreference(
                                                title = ReminderStr.shizukuEntry(),
                                                summary = if (!shizukuRunning) ReminderStr.installShizuku() else null,
                                                endActions = {
                                                    Text(
                                                        text = when {
                                                            !shizukuRunning -> ReminderStr.notRunning()
                                                            !shizukuAuthorized -> ReminderStr.notAuthorized()
                                                            else -> ReminderStr.ready()
                                                        },
                                                        fontSize = 14.sp,
                                                        color = when {
                                                            !shizukuRunning -> StatusAmber
                                                            !shizukuAuthorized -> StatusAmber
                                                            else -> StatusGreen
                                                        },
                                                        textAlign = TextAlign.End,
                                                    )
                                                },
                                                onClick = {
                                                    rlog("permission_shizuku_click", "running=$shizukuRunning auth=$shizukuAuthorized")
                                                    if (!shizukuRunning) {
                                                        showToast(ReminderStr.installShizuku())
                                                    } else if (!shizukuAuthorized) {
                                                        reminderController.requestShizukuPermission { granted ->
                                                            rlog("shizuku_authorize_result", "granted=$granted")
                                                            shizukuAuthorized = granted
                                                            if (!granted) showToast(ReminderStr.shizukuAuthFailed())
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                        if (ReminderPermissionRow.AUTOSTART !in hiddenPermissionRows) {
                                            ArrowPreference(
                                                title = ReminderStr.autostartPermission(),
                                                endActions = {
                                                    Text(
                                                        text = ReminderStr.goToCheck(),
                                                        fontSize = 14.sp,
                                                        color = NexioTheme.colorScheme.onSurfaceVariantActions
                                                    )
                                                },
                                                onClick = {
                                                    rlog("permission_autostart_click")
                                                    reminderController.openAppDetailsSettings(onBatterySettingsResult)
                                                }
                                            )
                                        }
                                }
                            }
                        }
                    }

                }
            }

            OverlayDialog(
                title = ReminderStr.preClassSettings(),
                show = showPreClassDialog,
                liquidGlassBackdrop = liquidGlassBackdrop,
                onDismissRequest = { showPreClassDialog = false }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = ReminderStr.leadTimePrefix(),
                            fontSize = 17.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        NumberPicker(
                            value = tempMinutes,
                            onValueChange = { tempMinutes = it },
                            range = 1..60,
                            visibleItemCount = 3,
                            itemHeight = 44.dp,
                            label = { ReminderStr.minutesN(it) },
                            textStyle = NexioTheme.textStyles.title2,
                            wrapAround = true,
                            modifier = Modifier.width(132.dp),
                        )
                        Text(
                            text = ReminderStr.leadTimeSuffix(),
                            fontSize = 17.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = if (isAppDarkTheme()) {
                            Color.White.copy(alpha = 0.1f)
                        } else {
                            Color.Black.copy(alpha = 0.06f)
                        },
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NumberPicker(
                            value = tempStartSection,
                            onValueChange = {
                                tempStartSection = it
                                if (tempEndSection < it) tempEndSection = it
                            },
                            range = 1..totalSections,
                            visibleItemCount = 3,
                            itemHeight = 44.dp,
                            label = { ReminderStr.sectionN(it) },
                            textStyle = NexioTheme.textStyles.title2,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "-",
                            fontSize = 20.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantActions,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        NumberPicker(
                            value = tempEndSection.coerceIn(tempStartSection, totalSections),
                            onValueChange = { tempEndSection = it.coerceAtLeast(tempStartSection) },
                            range = tempStartSection..totalSections,
                            visibleItemCount = 3,
                            itemHeight = 44.dp,
                            label = { ReminderStr.sectionN(it) },
                            textStyle = NexioTheme.textStyles.title2,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = ReminderStr.sectionRangeHint(),
                        fontSize = 14.sp,
                        color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 16.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                rlog("preclass_settings_dialog_cancel")
                                showPreClassDialog = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                val start = tempStartSection.coerceIn(1, totalSections)

                                val end = tempEndSection
                                    .coerceIn(start, totalSections)
                                    .let { if (it >= totalSections) 0 else it }
                                rlog("preclass_settings_dialog_ok", "min=$tempMinutes start=$start end=$end")
                                settingsViewModel.setPreClassReminderMinutes(tempMinutes)
                                settingsViewModel.setPreClassReminderStartSection(start)
                                settingsViewModel.setPreClassReminderEndSection(end)
                                showPreClassDialog = false
                                reminderController.startReminderService()
                                rlog("reminder_service", "start_after_preclass_settings")
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            OverlayDialog(
                title = ReminderStr.reminderTiming(),
                show = showInClassTimingDialog,
                liquidGlassBackdrop = liquidGlassBackdrop,
                onDismissRequest = { showInClassTimingDialog = false }
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .padding(bottom = 16.dp)
                    ) {

                        NumberPicker(
                            value = tempInClassTimingMode,
                            onValueChange = {
                                tempInClassTimingMode = it
                            },
                            range = ReminderController.IN_CLASS_TIMING_FULL..ReminderController.IN_CLASS_TIMING_BEFORE_END,
                            visibleItemCount = 3,
                            itemHeight = 48.dp,
                            label = { mode ->
                                if (mode == ReminderController.IN_CLASS_TIMING_FULL) ReminderStr.inClassTimingFull() else ReminderStr.inClassTimingBeforeEnd()
                            },
                            textStyle = NexioTheme.textStyles.title2,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))

                        val minutesEnabled =
                            tempInClassTimingMode == ReminderController.IN_CLASS_TIMING_BEFORE_END
                        NumberPicker(
                            value = tempInClassLeadMinutes,
                            onValueChange = { if (minutesEnabled) tempInClassLeadMinutes = it },
                            range = 0..60,
                            visibleItemCount = 3,
                            itemHeight = 48.dp,
                            label = { ReminderStr.minutesN(it) },
                            textStyle = NexioTheme.textStyles.title2,
                            wrapAround = true,
                            enabled = minutesEnabled,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = if (tempInClassTimingMode == ReminderController.IN_CLASS_TIMING_FULL) {
                            ReminderStr.inClassFullDesc()
                        } else {
                            ReminderStr.inClassBeforeEndDesc(tempInClassLeadMinutes)
                        },
                        style = NexioTheme.textStyles.body2,
                        color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                rlog("inclass_timing_dialog_cancel")
                                showInClassTimingDialog = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                rlog(
                                    "inclass_timing_dialog_ok",
                                    "mode=$tempInClassTimingMode lead=${tempInClassLeadMinutes}min"
                                )
                                inClassTimingMode = tempInClassTimingMode
                                inClassLeadMinutes = tempInClassLeadMinutes
                                reminderPrefs.edit {
                                    putInt(ReminderController.KEY_IN_CLASS_TIMING_MODE, tempInClassTimingMode)
                                    putInt(ReminderController.KEY_IN_CLASS_LEAD_MINUTES, tempInClassLeadMinutes)
                                }
                                showInClassTimingDialog = false
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            OverlayDialog(
                title = ReminderStr.reminderTime(),
                show = showTimeDialog,
                liquidGlassBackdrop = liquidGlassBackdrop,
                onDismissRequest = { showTimeDialog = false }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NumberPicker(
                            value = tempHour,
                            onValueChange = { tempHour = it },
                            range = 0..23,
                            visibleItemCount = 3,
                            itemHeight = 60.dp,
                            label = { pad2(it) },
                            wrapAround = true,
                            modifier = Modifier.weight(1f)
                        )
                        Text(":",
                            style = NexioTheme.textStyles.title2,
                            fontWeight = FontWeight.Bold,
                            color = NexioTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .padding()
                                .offset(y = (-2).dp))
                        NumberPicker(
                            value = tempMinute,
                            onValueChange = { tempMinute = it },
                            range = 0..59,
                            visibleItemCount = 3,
                            itemHeight = 60.dp,
                            label = { pad2(it) },
                            wrapAround = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                rlog("nextday_time_dialog_cancel")
                                showTimeDialog = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                rlog("nextday_time_dialog_ok") {
                                    pad2(tempHour, tempMinute)
                                }
                                settingsViewModel.setNextDayReminderHour(tempHour)
                                settingsViewModel.setNextDayReminderMinute(tempMinute)
                                showTimeDialog = false
                                reminderController.startReminderService()
                                rlog("reminder_service", "start_after_nextday_time")
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
