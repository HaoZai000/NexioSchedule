package com.haooz.chedule.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.repo.ScheduleWeekContent
import com.haooz.chedule.i18n.ImportStr
import com.haooz.chedule.i18n.TimeCfgStr
import com.haooz.chedule.i18n.orDefaultName
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.rememberDatePickerColumnWidths
import com.haooz.chedule.ui.utils.ShiftModeRequest
import com.haooz.chedule.i18n.SettingsStr
import com.haooz.nexioui.cardexpand.CardExpand
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.chedule.ui.navigation.AppRoute
import com.haooz.chedule.ui.navigation.AppRouter
import com.haooz.chedule.ui.activities.setting.getDaysInMonth
import com.haooz.chedule.ui.activities.setting.parseDate
import com.haooz.chedule.ui.utils.FeatureLog
import com.haooz.chedule.ui.utils.LocalHostNavigation
import com.haooz.chedule.viewmodel.courseViewModel
import com.haooz.chedule.viewmodel.scheduleViewModel
import com.haooz.chedule.viewmodel.settingsViewModel
import com.haooz.chedule.viewmodel.shiftViewModel
import androidx.compose.runtime.rememberCoroutineScope
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.textfield.TextField
import com.haooz.nexioui.numberpicker.NumberPicker
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.arrowpreference.ArrowPreference
import com.haooz.nexioui.switchpreference.SwitchPreference
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.scrolledge.scrollEdge

/** 课程表（二级页）。 */
@Composable
fun ScheduleSettingsScreen(router: AppRouter) {
    val viewModel = courseViewModel()
    val scheduleViewModel = scheduleViewModel()
    val settingsViewModel = settingsViewModel()
    val shiftViewModel = shiftViewModel()

    val totalWeeks by viewModel.totalWeeks.collectAsState()
    val currentWeek by viewModel.currentWeek.collectAsState()
    val isSemesterStarted by viewModel.isSemesterStarted.collectAsState()
    val weeksWithContent by viewModel.weeksWithContent.collectAsState()
    // 与顶栏同一口径：学期内这一周没有任何课程/日程就算放假，而不是只看「超出总周数」
    val isHoliday = ScheduleWeekContent.isHoliday(currentWeek, totalWeeks, weeksWithContent)
    val classStartTime by viewModel.classStartTime.collectAsState()
    val smartWeekend by settingsViewModel.smartWeekend.collectAsState()
    val showNonCurrentWeek by settingsViewModel.showNonCurrentWeek.collectAsState()
    val isShiftMode by shiftViewModel.isShiftMode.collectAsState()

    val hapticFeedback = LocalHapticFeedback.current

    var showNewSemesterDialog by remember { mutableStateOf(false) }
    var newSemesterName by remember { mutableStateOf("") }
    var showShiftModeConfirmDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val timeRepository = remember { CourseRepository() }
    // 走「可写」入口：未绑定的课表先补绑，否则保存会把节次写进它回退到的那套配置
    var timeConfig by remember { mutableStateOf(timeRepository.getWritableCurrentTimeConfig().ensureRoutine()) }
    var showSectionPicker by remember { mutableStateOf(false) }
    var secMorning by remember { mutableIntStateOf(4) }
    var secAfternoon by remember { mutableIntStateOf(4) }
    var secEvening by remember { mutableIntStateOf(4) }
    // 从「上课时间」页改完作息返回时重新取一次，右侧作息名要跟着变
    LaunchedEffect(Unit) {
        timeConfig = timeRepository.getWritableCurrentTimeConfig().ensureRoutine()
    }
    val activeRoutineName = timeConfig.safeRoutines
        .firstOrNull { it.id == timeConfig.effectiveRoutineId() }
        ?.name
        .orEmpty()
        .orDefaultName(TimeCfgStr.defaultRoutineName, TimeCfgStr.seededRoutineName, ImportStr.defaultRoutineName)

    val (tempYearInit, tempMonthInit, tempDayInit) = remember(classStartTime) {
        parseDate(classStartTime)
    }
    var showCurrentWeekDialog by remember { mutableStateOf(false) }
    var showTotalWeeksDialog by remember { mutableStateOf(false) }
    var showStartDateDialog by remember { mutableStateOf(false) }
    var tempCurrentWeek by remember { mutableIntStateOf(currentWeek) }
    var tempTotalWeeks by remember { mutableIntStateOf(totalWeeks) }
    var tempYear by remember { mutableIntStateOf(tempYearInit) }
    var tempMonth by remember { mutableIntStateOf(tempMonthInit) }
    var tempDay by remember { mutableIntStateOf(tempDayInit) }

    val isTablet = isTabletWidth()
    val tabletHorizontalPadding = if (isTablet) 20.dp else 16.dp
    val nativeChromeInset = LocalHostNavigation.current
        ?.takeIf { it.showsNativeTabBar && !isTablet }
        ?.bottomBarInset?.toFloat()?.dp

    // 列表状态提到外壳：滚动中要给顶栏采样层补录，静止后不再录
    val listState = rememberLazyListState()

    DocumentPageScaffold(
        title = SettingsStr.scheduleSettings(),
        onBack = { router.popBack() },
        // 右侧取值 / 弹窗把手 / 作息名变化才重录，否则静止也会逐帧录整页
        recordKey = remember(
            totalWeeks, currentWeek, isSemesterStarted, classStartTime, smartWeekend,
            showNonCurrentWeek, isShiftMode, timeConfig,
            showStartDateDialog, showCurrentWeekDialog, showTotalWeeksDialog,
            showSectionPicker, showShiftModeConfirmDialog, showNewSemesterDialog,
        ) {
            listOf(
                totalWeeks, currentWeek, isSemesterStarted, classStartTime, smartWeekend,
                showNonCurrentWeek, isShiftMode, timeConfig,
                showStartDateDialog, showCurrentWeekDialog, showTotalWeeksDialog,
                showSectionPicker, showShiftModeConfirmDialog, showNewSemesterDialog,
            )
        },
        mustRecord = remember(listState) { { listState.isScrollInProgress } },
    ) { scrollBehavior, backdrop ->
        // 弹窗采样层由 DocumentPageScaffold 统一判定（平板右栏会给整页那份），这里直接用 backdrop。
        Scaffold(topBar = {}) { paddingValues ->
            val scrollBehaviorModifier = remember(scrollBehavior) {
                Modifier
                    .collapsibleTopInset(scrollBehavior)
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .then(scrollBehaviorModifier)
                    .fillMaxSize()
                    .scrollEdge(listState, scrollBehavior)
                    .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove),
                contentPadding = PaddingValues(
                    start = tabletHorizontalPadding,
                    top = paddingValues.calculateTopPadding() +
                        CollapsibleTopAppBarDefaults.CollapsedHeight +
                        pageTopExtra(isTablet, hasSmallTitle = false),
                    end = tabletHorizontalPadding,
                    bottom = nativeChromeInset?.plus(24.dp) ?: 60.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "basic") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ArrowPreference(
                                title = SettingsStr.startDate(),
                                endActions = {
                                    Text(
                                        text = classStartTime,
                                        fontSize = 14.5.sp,
                                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                        textAlign = TextAlign.End,
                                    )
                                },
                                onClick = {
                                    FeatureLog.t("设置", "start_date_dialog")
                                    val (y, m, d) = parseDate(classStartTime)
                                    tempYear = y
                                    tempMonth = m
                                    tempDay = d
                                    showStartDateDialog = true
                                },
                                holdDownState = showStartDateDialog,
                            )
                            ArrowPreference(
                                title = SettingsStr.currentWeek(),
                                endActions = {
                                    Text(
                                        text = when {
                                            !isSemesterStarted -> SettingsStr.notStarted()
                                            isHoliday -> SettingsStr.onBreak()
                                            else -> CommonStr.weekN(currentWeek)
                                        },
                                        fontSize = 14.5.sp,
                                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                        textAlign = TextAlign.End,
                                    )
                                },
                                onClick = {
                                    FeatureLog.t("设置", "current_week_dialog")
                                    tempCurrentWeek = currentWeek.coerceIn(1, totalWeeks)
                                    showCurrentWeekDialog = true
                                },
                                holdDownState = showCurrentWeekDialog,
                            )
                            ArrowPreference(
                                title = SettingsStr.totalWeeksTitle(),
                                endActions = {
                                    Text(
                                        text = SettingsStr.totalWeeksValue(totalWeeks),
                                        fontSize = 14.5.sp,
                                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                        textAlign = TextAlign.End,
                                    )
                                },
                                onClick = {
                                    FeatureLog.t("设置", "total_weeks_dialog")
                                    tempTotalWeeks = totalWeeks
                                    showTotalWeeksDialog = true
                                },
                                holdDownState = showTotalWeeksDialog,
                            )
                            ArrowPreference(
                                title = TimeCfgStr.sectionCountTitle(),
                                endActions = {
                                    Text(
                                        text = TimeCfgStr.sectionsCompactN(
                                            timeConfig.morningSections,
                                            timeConfig.afternoonSections,
                                            timeConfig.eveningSections,
                                        ),
                                        fontSize = 14.5.sp,
                                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                        textAlign = TextAlign.End,
                                    )
                                },
                                holdDownState = showSectionPicker,
                                onClick = {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                    secMorning = timeConfig.morningSections
                                    secAfternoon = timeConfig.afternoonSections
                                    secEvening = timeConfig.eveningSections
                                    showSectionPicker = true
                                },
                            )
                            ArrowPreference(
                                title = SettingsStr.classTime(),
                                endActions = {
                                    Text(
                                        text = activeRoutineName,
                                        fontSize = 14.5.sp,
                                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                        textAlign = TextAlign.End,
                                    )
                                },
                                onClick = {
                                    FeatureLog.timeConfig("open")
                                    router.navigate(AppRoute.CourseTimeSettings)
                                },
                            )
                            ArrowPreference(
                                title = SettingsStr.holidayAndWorkswap(),
                                onClick = {
                                    FeatureLog.holiday("open")
                                    router.navigate(AppRoute.HolidaySettings)
                                },
                            )
                        }
                    }
                }
                item(key = "display") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SwitchPreference(
                                title = SettingsStr.smartWeekend(),
                                summary = SettingsStr.smartWeekendSummary(),
                                checked = smartWeekend,
                                onCheckedChange = { settingsViewModel.setSmartWeekend(it) },
                            )
                            CardExpand(visible = !isShiftMode) {
                                SwitchPreference(
                                    title = SettingsStr.showNonCurrentWeek(),
                                    checked = showNonCurrentWeek,
                                    onCheckedChange = { settingsViewModel.setShowNonCurrentWeek(it) },
                                )
                            }
                        }
                    }
                }

                item(key = "other") {
                    SmallTitle(text = CommonStr.other())
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            CardExpand(visible = !isShiftMode) {
                                ArrowPreference(
                                    title = SettingsStr.shiftMode(),
                                    summary = SettingsStr.shiftModeSummary(),
                                    holdDownState = showShiftModeConfirmDialog,
                                    onClick = { showShiftModeConfirmDialog = true },
                                )
                            }
                            ArrowPreference(
                                title = SettingsStr.newSemester(),
                                summary = SettingsStr.newSemesterSummary(),
                                holdDownState = showNewSemesterDialog,
                                onClick = {
                                    FeatureLog.t("设置", "new_semester_dialog")
                                    newSemesterName = ""
                                    showNewSemesterDialog = true
                                },
                            )
                        }
                    }
                }
            }

            OverlayDialog(
                title = TimeCfgStr.sectionCountDialogTitle(),
                show = showSectionPicker,
                liquidGlassBackdrop = backdrop,
                onDismissRequest = { showSectionPicker = false },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        listOf(
                            Triple(TimeCfgStr.morning(), { v: Int -> secMorning = v }, secMorning),
                            Triple(TimeCfgStr.afternoon(), { v: Int -> secAfternoon = v }, secAfternoon),
                            Triple(TimeCfgStr.evening(), { v: Int -> secEvening = v }, secEvening),
                        ).forEach { (label, onPick, current) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = label,
                                    style = NexioTheme.textStyles.footnote1,
                                    color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                                    textAlign = TextAlign.Center,
                                )
                                NumberPicker(
                                    value = current,
                                    onValueChange = onPick,
                                    range = 0..6,
                                    visibleItemCount = 3,
                                    itemHeight = 50.dp,
                                )
                            }
                        }
                    }

                    Text(
                        TimeCfgStr.sectionsNote(),
                        fontSize = 13.sp,
                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier.padding(top = 16.dp),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showSectionPicker = false
                            },
                            modifier = Modifier.weight(1f),
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                val next = timeConfig.copy(
                                    morningSections = secMorning,
                                    afternoonSections = secAfternoon,
                                    eveningSections = secEvening,
                                )
                                timeRepository.saveTimeConfig(next)
                                // 节次数变了 → 节次到时间的映射全变，必须广播让提醒/小部件重排
                                timeRepository.notifyTimeConfigChanged()
                                timeConfig = timeRepository.getWritableCurrentTimeConfig().ensureRoutine()
                                showSectionPicker = false
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            OverlayDialog(
                title = SettingsStr.enterShiftMode(),
                summary = SettingsStr.enterShiftModeSummary(),
                show = showShiftModeConfirmDialog,
                liquidGlassBackdrop = backdrop,
                onDismissRequest = { showShiftModeConfirmDialog = false },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showShiftModeConfirmDialog = false
                            },
                            modifier = Modifier.weight(1f),
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showShiftModeConfirmDialog = false
                                coroutineScope.launch {
                                    delay(100.milliseconds)
                                    ShiftModeRequest.enter()
                                    router.popBack()
                                }
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            OverlayDialog(
                title = SettingsStr.newSemester(),
                summary = SettingsStr.newSemesterDialogSummary(),
                show = showNewSemesterDialog,
                liquidGlassBackdrop = backdrop,
                onDismissRequest = {
                    showNewSemesterDialog = false
                    newSemesterName = ""
                },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TextField(
                        value = newSemesterName,
                        onValueChange = { newSemesterName = it },
                        label = SettingsStr.newScheduleNameLabel(),
                        modifier = Modifier.fillMaxWidth(),
                        requestFocus = showNewSemesterDialog,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showNewSemesterDialog = false
                                newSemesterName = ""
                            },
                            modifier = Modifier.weight(1f),
                        )
                        FlatTextButton(
                            text = SettingsStr.create(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                val name = newSemesterName.trim()
                                when {
                                    name.isEmpty() -> showToast(SettingsStr.emptyNameToast())
                                    name in scheduleViewModel.scheduleNames.value ->
                                        showToast(SettingsStr.duplicateNameToast())
                                    else -> {
                                        scheduleViewModel.createNewSemesterSchedule(name)
                                        showNewSemesterDialog = false
                                        newSemesterName = ""
                                        showToast(SettingsStr.createdToast(name))
                                    }
                                }
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            OverlayDialog(
                title = SettingsStr.startDate(),
                show = showStartDateDialog,
                liquidGlassBackdrop = backdrop,
                onDismissRequest = { showStartDateDialog = false },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val maxDaysInMonth = remember(tempYear, tempMonth) {
                        getDaysInMonth(tempYear, tempMonth)
                    }
                    LaunchedEffect(maxDaysInMonth) {
                        if (tempDay > maxDaysInMonth) {
                            tempDay = maxDaysInMonth
                        }
                    }
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val yearRange = minOf(2024, tempYearInit)..maxOf(2030, tempYearInit)
                        val pickerWidths = rememberDatePickerColumnWidths(
                            yearLabels = yearRange.map { SettingsStr.yearN(it) },
                            monthLabels = (1..12).map { SettingsStr.monthN(it) },
                            dayLabels = (1..31).map { CommonStr.dateN(it) },
                            textStyle = NexioTheme.textStyles.title2,
                            availableWidth = maxWidth,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NumberPicker(
                                value = tempYear,
                                onValueChange = { tempYear = it },
                                range = yearRange,
                                visibleItemCount = 3,
                                itemHeight = 60.dp,
                                label = { SettingsStr.yearN(it) },
                                textStyle = NexioTheme.textStyles.title2,
                                modifier = Modifier.width(pickerWidths[0]),
                            )
                            NumberPicker(
                                value = tempMonth,
                                onValueChange = { tempMonth = it },
                                range = 1..12,
                                visibleItemCount = 3,
                                itemHeight = 60.dp,
                                label = { SettingsStr.monthN(it) },
                                wrapAround = true,
                                textStyle = NexioTheme.textStyles.title2,
                                modifier = Modifier.width(pickerWidths[1]),
                            )
                            NumberPicker(
                                value = tempDay,
                                onValueChange = { tempDay = it },
                                range = 1..maxDaysInMonth,
                                visibleItemCount = 3,
                                itemHeight = 60.dp,
                                label = { CommonStr.dateN(it) },
                                wrapAround = true,
                                textStyle = NexioTheme.textStyles.title2,
                                modifier = Modifier.width(pickerWidths[2]),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showStartDateDialog = false
                            },
                            modifier = Modifier.weight(1f),
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                val date = "${tempYear.toString().padStart(4, '0')}/" +
                                    "${tempMonth.toString().padStart(2, '0')}/" +
                                    tempDay.toString().padStart(2, '0')
                                viewModel.setClassStartTime(date)
                                showStartDateDialog = false
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            OverlayDialog(
                title = SettingsStr.selectCurrentWeek(),
                show = showCurrentWeekDialog,
                liquidGlassBackdrop = backdrop,
                onDismissRequest = { showCurrentWeekDialog = false },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    NumberPicker(
                        value = tempCurrentWeek,
                        onValueChange = { tempCurrentWeek = it },
                        range = 1..totalWeeks,
                        visibleItemCount = 3,
                        itemHeight = 60.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 0.dp, bottom = 20.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showCurrentWeekDialog = false
                            },
                            modifier = Modifier.weight(1f),
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                viewModel.setCurrentWeek(tempCurrentWeek)
                                showCurrentWeekDialog = false
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            OverlayDialog(
                title = SettingsStr.selectTotalWeeks(),
                show = showTotalWeeksDialog,
                liquidGlassBackdrop = backdrop,
                onDismissRequest = { showTotalWeeksDialog = false },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    NumberPicker(
                        value = tempTotalWeeks,
                        onValueChange = { tempTotalWeeks = it },
                        range = 1..30,
                        visibleItemCount = 3,
                        itemHeight = 60.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 0.dp, bottom = 20.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showTotalWeeksDialog = false
                            },
                            modifier = Modifier.weight(1f),
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                viewModel.setTotalWeeks(tempTotalWeeks)
                                showTotalWeeksDialog = false
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
