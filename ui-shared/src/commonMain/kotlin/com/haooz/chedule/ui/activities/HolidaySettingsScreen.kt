package com.haooz.chedule.ui.activities

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.holiday.HolidayEntry
import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.holiday.TeachingWeekReorganizationRule
import com.haooz.chedule.data.model.TeachingWeekReorganization
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.util.lengthOfMonth
import com.haooz.chedule.data.util.minusDays
import com.haooz.chedule.data.util.plusDays
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.HolidayStr
import com.haooz.chedule.i18n.orDefaultName
import com.haooz.chedule.ui.basic.OverlayDropdownMenu
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.sheetContentBottomInset
import com.haooz.chedule.ui.components.text.miuix.Text
import com.haooz.nexioui.arrowpreference.ArrowPreference
import com.haooz.nexioui.blurbottomsheet.BackdropHolder
import com.haooz.nexioui.blurbottomsheet.BlurBottomSheet
import com.haooz.nexioui.blurbottomsheet.BlurBottomSheetTablet
import com.haooz.nexioui.blurbottomsheet.LocalBlurBottomSheetContentExpanded
import com.haooz.nexioui.blurbottomsheet.LocalSheetContentBackdrop
import com.haooz.nexioui.blurbottomsheet.LocalSheetTopBarMaterial
import com.haooz.nexioui.button.Button
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import com.haooz.nexioui.cardexpand.CardExpand
import com.haooz.nexioui.daterangecalendar.CalendarStrings
import com.haooz.nexioui.daterangecalendar.DateRangeCalendar
import com.haooz.nexioui.daterangecalendar.DualDateCalendar
import com.haooz.nexioui.dropdown.DropdownDefaults
import com.haooz.nexioui.dropdown.DropdownEntry
import com.haooz.nexioui.dropdown.DropdownItem
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.Close
import com.haooz.nexioui.icon.extended.Delete
import com.haooz.nexioui.icon.extended.Info
import com.haooz.nexioui.icon.extended.Ok
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.numberpicker.NumberPicker
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.overlaypopup.OverlayPopup
import com.haooz.nexioui.overlaypopup.PopupAlignment
import com.haooz.nexioui.overlaypopup.PopupColumn
import com.haooz.nexioui.scrolledge.scrollEdge
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.switchpreference.SwitchPreference
import com.haooz.nexioui.textfield.TextField
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import com.haooz.softglass.shape.continuousClip
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.todayIn
import kotlin.math.floor
import kotlin.time.Clock

// commonMain 没有 JVM 的 String.format（原来是 "%04d-%02d-%02d".format(...)），改用 padStart 手写零填充日期
private fun isoDate(year: Int, month: Int, day: Int): String =
    "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"

@Composable
fun HolidaySettingsScreen(
    scrollBehavior: SharedScrollBehavior?,
    liquidGlassBackdrop: GlassBackdrop?,
    year: Int,
    entries: List<HolidayEntry>,
    onYearChange: (Int) -> Unit,
    reload: () -> Unit,
    onTeachingWeekReorganizationsChanged: () -> Unit = {},
    /** 本页对应的分段：0 年度安排 / 1 其他操作（横向 pager 一页一个实例） */
    tab: Int = 0,
    /** 分段控件占掉的高度，列表要让它 */
    topExtra: Dp = 0.dp,
    /** 网络同步进行中：空态导入按钮据此显示进度 */
    syncing: Boolean = false,
    onSync: () -> Unit = {},
    // 节假日/调休/教学周数据变更后的平台副作用（重排提醒 + 勿扰 + 刷新小部件）。
    // 由 Android 宿主注入：CourseReminderHelper.onHolidayDataChanged(context)。
    // 不直接调 reminder 模块 —— 那是 Android 专有的（内部要 Context，桌面/iOS 无此概念）。
    onHolidayDataChanged: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val holidayDataRevision by HolidayManager.dataRevision.collectAsState()
    val repository = remember { CourseRepository.getInstance() }
    val currentScheduleId = repository.getCurrentScheduleId()
    val currentTotalWeeks = repository.getTotalWeeks(currentScheduleId)
    val semesterStartDate = remember(currentScheduleId) {
        runCatching {
            LocalDate.parse(repository.getClassStartTime(currentScheduleId).replace("/", "-"))
        }.getOrElse { todayLocalDate() }
    }
    var teachingWeekReorganizations by remember(currentScheduleId) {
        mutableStateOf(repository.getTeachingWeekReorganizations(currentScheduleId))
    }
    val configuredSectionCount = repository.getMorningSections(currentScheduleId) +
        repository.getAfternoonSections(currentScheduleId) +
        repository.getEveningSections(currentScheduleId)
    val endCourseExclusion = remember(holidayDataRevision) {
        HolidayManager.loadEndCourseExclusion()
    }
    val beforeCourseExclusion = remember(holidayDataRevision) {
        HolidayManager.loadBeforeCourseExclusion()
    }
    var showSectionRangeDialog by remember { mutableStateOf(false) }
    var editingBeforeCourseExclusion by remember { mutableStateOf(false) }
    var pendingStartSection by remember { mutableIntStateOf(1) }
    var pendingEndSection by remember { mutableIntStateOf(1) }
    // 编辑弹窗
    var showDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var dialogType by remember { mutableIntStateOf(HolidayManager.TYPE_HOLIDAY) }
    var editingEntry by remember { mutableStateOf<HolidayEntry?>(null) }
    var editingEntryStorageYear by remember { mutableIntStateOf(year) }
    var name by remember { mutableStateOf("") }
    var startYear by remember { mutableIntStateOf(year) }
    var startMonth by remember { mutableIntStateOf(1) }
    var startDay by remember { mutableIntStateOf(1) }
    var endYear by remember { mutableIntStateOf(year) }
    var endMonth by remember { mutableIntStateOf(1) }
    var endDay by remember { mutableIntStateOf(1) }
    // 调休日「补哪天的课」直接在日历上选绝对日期
    var followDateValue by remember { mutableStateOf<LocalDate?>(null) }
    var showTeachingWeekRuleDialog by remember { mutableStateOf(false) }
    var showTeachingWeekPicker by remember { mutableStateOf(false) }
    var showTeachingWeekDeleteConfirm by remember { mutableStateOf(false) }
    var editingTeachingWeekRuleIndex by remember { mutableIntStateOf(-1) }
    var editingWeekPickerHalf by remember { mutableIntStateOf(1) }
    var pendingOriginalWeek by remember { mutableIntStateOf(1) }
    var firstOriginalWeek by remember { mutableIntStateOf(4) }
    var secondOriginalWeek by remember { mutableIntStateOf(5) }
    var firstEndWeekday by remember { mutableIntStateOf(3) }
    // 周次选择器是从教学周弹窗里点开的二级弹窗，在弹窗作用域之外读不到
    // LocalSheetContentBackdrop，需要这样把弹窗内容 backdrop 拿出来给它做模糊采样。
    val teachingWeekSheetBackdropHolder = remember { BackdropHolder() }

    fun originalWeekDate(week: Int, weekday: Int): LocalDate? =
        TeachingWeekReorganization.dateForPosition(
            semesterStartDate,
            week,
            weekday,
            emptyList(),
        )

    fun formatDateRange(week: Int, startDay: Int, endDay: Int): String {
        val first = originalWeekDate(week, startDay) ?: return HolidayStr.dateOutOfRange()
        val last = originalWeekDate(week, endDay) ?: return HolidayStr.dateOutOfRange()
        return "${formatTeachingDate(first)}–${formatTeachingDate(last)}"
    }

    fun draftTeachingWeekRule() = TeachingWeekReorganizationRule(
        firstOriginalWeek = firstOriginalWeek,
        firstStartWeekday = 1,
        firstEndWeekday = firstEndWeekday,
        secondOriginalWeek = secondOriginalWeek,
        secondStartWeekday = firstEndWeekday + 1,
        secondEndWeekday = 7,
    )

    fun startAddingTeachingWeekRule() {
        editingTeachingWeekRuleIndex = -1
        val selected = TeachingWeekReorganization.firstAvailableStartingWeek(
            currentTotalWeeks,
            teachingWeekReorganizations,
        ) ?: run {
            showToast(HolidayStr.noWeekToReorganize())
            return
        }
        firstOriginalWeek = selected
        secondOriginalWeek = selected + 1
        firstEndWeekday = 3
        showTeachingWeekRuleDialog = true
    }

    fun startEditingTeachingWeekRule(index: Int) {
        val rule = teachingWeekReorganizations.getOrNull(index) ?: return
        editingTeachingWeekRuleIndex = index
        firstOriginalWeek = rule.firstOriginalWeek
        secondOriginalWeek = rule.secondOriginalWeek
        firstEndWeekday = rule.firstEndWeekday
        showTeachingWeekRuleDialog = true
    }

    fun openOriginalWeekPicker(half: Int) {
        editingWeekPickerHalf = half
        pendingOriginalWeek = if (half == 1) firstOriginalWeek else secondOriginalWeek
        showTeachingWeekPicker = true
    }

    fun saveTeachingWeekRule() {
        val proposed = draftTeachingWeekRule()
        val updated = teachingWeekReorganizations.toMutableList().apply {
            if (editingTeachingWeekRuleIndex in indices) removeAt(editingTeachingWeekRuleIndex)
            add(proposed)
        }.sortedBy { it.firstOriginalWeek }
        val error = TeachingWeekReorganization.validationErrorForRuleChange(
            updatedRules = updated,
            existingRules = teachingWeekReorganizations,
            changedRule = proposed,
            totalWeeks = currentTotalWeeks,
        )
        if (error != null) {
            showToast(error)
            return
        }
        if (!repository.setTeachingWeekReorganizations(
                rules = updated,
                scheduleId = currentScheduleId,
                allowExistingOutOfRangeRules = true,
                changedRule = proposed,
            )
        ) {
            showToast(HolidayStr.saveFailedUnchanged())
            return
        }
        teachingWeekReorganizations = updated
        showTeachingWeekRuleDialog = false
        showTeachingWeekDeleteConfirm = false
        onTeachingWeekReorganizationsChanged()
        onHolidayDataChanged()
    }

    fun deleteTeachingWeekRule() {
        val rule = teachingWeekReorganizations.getOrNull(editingTeachingWeekRuleIndex) ?: return
        if (!repository.removeTeachingWeekReorganization(rule, currentScheduleId)) {
            showToast(HolidayStr.deleteFailedUnchanged())
            return
        }
        val updated = teachingWeekReorganizations.toMutableList().apply {
            removeAt(editingTeachingWeekRuleIndex)
        }
        teachingWeekReorganizations = updated
        showTeachingWeekDeleteConfirm = false
        showTeachingWeekRuleDialog = false
        onTeachingWeekReorganizationsChanged()
        onHolidayDataChanged()
    }

    fun startAdding(type: Int) {
        dialogType = type
        editingEntry = null
        editingEntryStorageYear = year
        name = ""
        // 默认落在「今天」：同一年直接用今天；查看其他年份时沿用今天的月日（按该年月长收敛），
        // 不要退回 1 月 1 日 —— 一打开就停在一月并不是用户想添加的日期
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val defaultDate = if (today.year == year) {
            today
        } else {
            val day = today.day.coerceAtMost(
                LocalDate(year, today.month.number, 1).lengthOfMonth()
            )
            LocalDate(year, today.month.number, day)
        }
        startYear = defaultDate.year
        startMonth = defaultDate.month.number
        startDay = defaultDate.day
        endYear = defaultDate.year
        endMonth = defaultDate.month.number
        endDay = defaultDate.day
        followDateValue = null
        showDialog = true
    }

    fun startEditing(entry: HolidayEntry) {
        val start = runCatching { LocalDate.parse(entry.date) }.getOrNull()
            ?: LocalDate(year, 1, 1)
        val end = runCatching { LocalDate.parse(entry.endDate.ifBlank { entry.date }) }.getOrNull()
            ?: start
        dialogType = entry.type
        editingEntry = entry
        editingEntryStorageYear = year
        name = entry.name.orDefaultName(
            if (entry.type == HolidayManager.TYPE_WORKSWAP) HolidayStr.defaultWorkswapName
            else HolidayStr.defaultHolidayName
        )
        startYear = start.year
        startMonth = start.month.number
        startDay = start.day
        endYear = end.year
        endMonth = end.month.number
        endDay = end.day
        // 调休日还没配映射时，按「补班日倒序、从假期最后一个工作日往前拿」预填一个建议值。
        // 只填进弹窗不落库：用户点保存才生效，没配过的条目库里保持 -1（不会擅自改课表）。
        val suggestion = if (entry.type == HolidayManager.TYPE_WORKSWAP) {
            HolidayManager.suggestWorkSwapFollowTargets(entries)
                .firstOrNull { it.date == entry.date && it.type == HolidayManager.TYPE_WORKSWAP }
                ?.takeIf { it.followLocalDate() != null }
        } else null
        // 已存的绝对日期 → 老数据的 (周次,星期) → 建议值
        followDateValue = entry.followLocalDate()
            ?: followDate(entry.followWeek.toString(), entry.followWeekday.toString())
            ?: suggestion?.followLocalDate()
        showDialog = true
    }

    fun saveEntry() {
        val isHoliday = dialogType == HolidayManager.TYPE_HOLIDAY
        val startDate = isoDate(startYear, startMonth, startDay)
        if (runCatching { LocalDate.parse(startDate) }.isFailure) {
            showToast(HolidayStr.invalidDate())
            return
        }
        val endDate = if (isHoliday) {
            isoDate(endYear, endMonth, endDay)
        } else {
            ""
        }
        if (isHoliday && endDate < startDate) {
            showToast(HolidayStr.endBeforeStart())
            return
        }
        // 调休日必须选「补哪天的课」：直接落绝对日期
        if (!isHoliday && followDateValue == null) {
            showToast(HolidayStr.selectValidFollow())
            return
        }
        // 按开始日期所属年份落库，避免 UI 选中年与日期年不一致时 workSwap 查不到
        val entryYear = runCatching { LocalDate.parse(startDate).year }.getOrDefault(year)
        val oldYear = editingEntry?.let { editingEntryStorageYear }
        val affectedYears = buildSet {
            add(entryYear)
            oldYear?.let(::add)
        }
        val newEntry = HolidayEntry(
            date = startDate,
            endDate = endDate,
            name = name.ifBlank { if (isHoliday) HolidayStr.defaultHolidayName() else HolidayStr.defaultWorkswapName() },
            type = dialogType,
            // 存绝对日期；旧字段 followWeek/followWeekday 一律不再写入
            followDate = if (isHoliday) "" else followDateValue?.toString().orEmpty(),
            custom = true,
        )
        val saved = HolidayManager.updateEntries(affectedYears) { current ->
            val updated = current.mapValues { it.value.toMutableList() }.toMutableMap()
            editingEntry?.let { old ->
                updated[oldYear!!] = HolidayManager.withoutEntry(updated.getValue(oldYear), old)
                    .toMutableList()
            }
            val all = updated.getValue(entryYear)
            if (dialogType == HolidayManager.TYPE_WORKSWAP) {
                updated[entryYear] = HolidayManager.withoutCustomWorkSwapsOnDate(all, startDate)
                    .toMutableList()
            }
            updated.getValue(entryYear).add(newEntry)
            updated.mapValues { (_, entries) -> entries.toList() }
        }
        if (!saved) {
            showToast(HolidayStr.dataReadFailedSave(), longDuration = true)
            return
        }
        reload()
        onHolidayDataChanged()
        showDialog = false
        editingEntry = null
    }

    fun deleteEntry() {
        val deleted = editingEntry?.let { old ->
            val oldYear = editingEntryStorageYear
            HolidayManager.updateEntries(setOf(oldYear)) { current ->
                val retained = HolidayManager.withoutEntry(current.getValue(oldYear), old)
                current + (oldYear to retained)
            }
        } ?: true
        if (!deleted) {
            showToast(HolidayStr.dataReadFailedDelete(), longDuration = true)
            return
        }
        reload()
        onHolidayDataChanged()
        showDeleteConfirm = false
        showDialog = false
        editingEntry = null
    }

    // 每个分段是 pager 里独立的一页，滚动位置天然互不影响
    val listState = remember { LazyListState() }
    // 假期与调休合成一条年度时间线：用户关心的是「哪天放、哪天补」，不是它们属于哪类数据
    val annualEntries = remember(entries) {
        entries.sortedWith(compareBy({ it.date }, { it.type }))
    }
    // 年份跟着课表走：整个学期跨过哪些年，就允许配哪些年
    val semesterEndDate = semesterStartDate.plusDays((currentTotalWeeks * 7L - 1).coerceAtLeast(0L))
    val yearRange = semesterStartDate.year..semesterEndDate.year
    // 今天落在学期之外时，把选中月份拉回学期范围内
    LaunchedEffect(yearRange, year) {
        if (year !in yearRange) onYearChange(year.coerceIn(yearRange.first, yearRange.last))
    }
    val isTablet = isTabletWidth()
    val tabletHorizontalPadding = if (isTablet) 20.dp else 16.dp

    val draftRuleForPreview = draftTeachingWeekRule()
    val rulesAfterDraft = teachingWeekReorganizations.toMutableList().apply {
        if (editingTeachingWeekRuleIndex in indices) removeAt(editingTeachingWeekRuleIndex)
        add(draftRuleForPreview)
    }.sortedBy { it.firstOriginalWeek }
    val draftValidationError = TeachingWeekReorganization.validationErrorForRuleChange(
        updatedRules = rulesAfterDraft,
        existingRules = teachingWeekReorganizations,
        changedRule = draftRuleForPreview,
        totalWeeks = currentTotalWeeks,
    )
    val firstPartStartDate = originalWeekDate(firstOriginalWeek, 1)
    val firstPartEndDate = originalWeekDate(firstOriginalWeek, firstEndWeekday)
    val secondPartStartDate = originalWeekDate(secondOriginalWeek, firstEndWeekday + 1)
    val secondPartEndDate = originalWeekDate(secondOriginalWeek, 7)
    val pauseStartDate = firstPartEndDate?.plusDays(1)
    val pauseEndDate = secondPartStartDate?.minusDays(1)
    val savedFirstPartWeek = if (draftValidationError == null) firstPartStartDate?.let {
        TeachingWeekReorganization.mapDate(semesterStartDate, it, rulesAfterDraft).week
    } else null
    val savedSecondPartWeek = if (draftValidationError == null) secondPartStartDate?.let {
        TeachingWeekReorganization.mapDate(semesterStartDate, it, rulesAfterDraft).week
    } else null
    val teachingWeekRulePreview = buildTeachingWeekRulePreview(
        firstPartStartDate = firstPartStartDate,
        firstPartEndDate = firstPartEndDate,
        pauseStartDate = pauseStartDate,
        pauseEndDate = pauseEndDate,
        secondPartStartDate = secondPartStartDate,
        secondPartEndDate = secondPartEndDate,
        savedFirstPartWeek = savedFirstPartWeek,
        savedSecondPartWeek = savedSecondPartWeek,
        shiftedWeeks = (secondOriginalWeek - firstOriginalWeek).coerceAtLeast(0),
    )
    val weekPickerRules = teachingWeekReorganizations.toMutableList().apply {
        if (editingTeachingWeekRuleIndex in indices) removeAt(editingTeachingWeekRuleIndex)
    }
    val weekPickerMax = maxOf(
        TeachingWeekReorganization.maxOriginalWeek(currentTotalWeeks, weekPickerRules),
        firstOriginalWeek,
        secondOriginalWeek,
        pendingOriginalWeek,
    )
    val weekPickerDateSummary = formatDateRange(pendingOriginalWeek, 1, 7)

    Scaffold(topBar = {}) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .scrollEdge(listState, scrollBehavior)
                .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove)
                .collapsibleTopInset(scrollBehavior)
                .then(
                    scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) }
                        ?: Modifier
                ),
            contentPadding = PaddingValues(
                tabletHorizontalPadding,
                padding.calculateTopPadding() + CollapsibleTopAppBarDefaults.CollapsedHeight +
                    topExtra + pageTopExtra(isTablet, hasSmallTitle = tab == 1),
                tabletHorizontalPadding,
                60.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (tab == 0) {
                item {
                    DataManagementCard(
                        year = year,
                        yearRange = yearRange,
                        liquidGlassBackdrop = liquidGlassBackdrop,
                        onYearChange = onYearChange,
                    )
                }

                item {
                    SectionTitleRow(
                        text = HolidayStr.annualTitle(),
                        description = HolidayStr.annualDesc(),
                        liquidGlassBackdrop = liquidGlassBackdrop,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (annualEntries.isNotEmpty()) {
                            AnnualEntriesCard(
                                entries = annualEntries,
                                onEdit = { startEditing(it) },
                            )
                        } else {
                            // 空态放在「添加」之前：先告诉用户这里为什么是空的，再给一键导入
                            EmptyAnnualCard(
                                year = year,
                                syncing = syncing,
                                onSync = onSync,
                            )
                        }
                        AnnualAddCard(
                            onAddHoliday = { startAdding(HolidayManager.TYPE_HOLIDAY) },
                            onAddWorkswap = { startAdding(HolidayManager.TYPE_WORKSWAP) },
                        )
                    }
                }
            }

            if (tab == 1) {
                item {
                    SectionTitleRow(
                        text = HolidayStr.reorgTitle(),
                        description = HolidayStr.reorgDesc(),
                        liquidGlassBackdrop = liquidGlassBackdrop,
                    )
                    CardExpand(visible = teachingWeekReorganizations.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            insideMargin = PaddingValues(0.dp),
                        ) {
                            Column {
                                teachingWeekReorganizations.forEachIndexed { index, rule ->
                                    val firstRange = formatDateRange(
                                        rule.firstOriginalWeek,
                                        rule.firstStartWeekday,
                                        rule.firstEndWeekday,
                                    )
                                    val secondRange = formatDateRange(
                                        rule.secondOriginalWeek,
                                        rule.secondStartWeekday,
                                        rule.secondEndWeekday,
                                    )
                                    val targetWeek = originalWeekDate(rule.firstOriginalWeek, 1)?.let {
                                        TeachingWeekReorganization.mapDate(
                                            semesterStartDate,
                                            it,
                                            teachingWeekReorganizations,
                                        ).week
                                    }
                                    ArrowPreference(
                                        title = HolidayStr.reorgRuleN(index + 1),
                                        summary = HolidayStr.originalWeekN(rule.firstOriginalWeek) + " $firstRange + " +
                                            HolidayStr.originalWeekN(rule.secondOriginalWeek) + " $secondRange → " +
                                            (targetWeek?.let { HolidayStr.teachingWeekN(it) } ?: HolidayStr.dateOutOfRange()),
                                        onClick = { startEditingTeachingWeekRule(index) },
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.fillMaxWidth().height(12.dp))
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        ArrowPreference(
                            title = HolidayStr.addReorgRule(),
                            onClick = { startAddingTeachingWeekRule() },
                        )
                    }
                }

                item {
                    SectionTitleRow(
                        text = HolidayStr.exclusionTitle(),
                        description = HolidayStr.exclusionDesc(),
                        liquidGlassBackdrop = liquidGlassBackdrop,
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        SwitchPreference(
                            title = HolidayStr.beforeExclusionTitle(),
                            checked = beforeCourseExclusion.enabled,
                            onCheckedChange = { enabled ->
                                val updated = beforeCourseExclusion.copy(enabled = enabled)
                                if (HolidayManager.saveBeforeCourseExclusion(updated)) {
                                    onHolidayDataChanged()
                                }
                            },
                        )
                        ArrowPreference(
                            title = HolidayStr.sectionRangeLabel(),
                            summary = HolidayStr.sectionRangeN(beforeCourseExclusion.startSection, beforeCourseExclusion.endSection),
                            onClick = {
                                if (configuredSectionCount <= 0) {
                                    showToast(HolidayStr.noSectionsConfigured())
                                } else {
                                    editingBeforeCourseExclusion = true
                                    pendingStartSection = beforeCourseExclusion.startSection
                                        .coerceIn(1, configuredSectionCount)
                                    pendingEndSection = beforeCourseExclusion.endSection
                                        .coerceIn(pendingStartSection, configuredSectionCount)
                                    showSectionRangeDialog = true
                                }
                            },
                        )
                    }
                    Spacer(modifier = Modifier.fillMaxWidth().height(12.dp))
                    Card(
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        SwitchPreference(
                            title = HolidayStr.endExclusionTitle(),
                            checked = endCourseExclusion.enabled,
                            onCheckedChange = { enabled ->
                                val updated = endCourseExclusion.copy(enabled = enabled)
                                if (HolidayManager.saveEndCourseExclusion(updated)) {
                                    onHolidayDataChanged()
                                }
                            },
                        )
                        ArrowPreference(
                            title = HolidayStr.sectionRangeLabel(),
                            summary = HolidayStr.sectionRangeN(endCourseExclusion.startSection, endCourseExclusion.endSection),
                            onClick = {
                                if (configuredSectionCount <= 0) {
                                    showToast(HolidayStr.noSectionsConfigured())
                                } else {
                                    editingBeforeCourseExclusion = false
                                    pendingStartSection = endCourseExclusion.startSection.coerceIn(1,
                                        configuredSectionCount
                                    )
                                    pendingEndSection = endCourseExclusion.endSection
                                        .coerceIn(pendingStartSection, configuredSectionCount)
                                    showSectionRangeDialog = true
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    EntryEditDialog(
        show = showDialog,
        dialogTitle = if (editingEntry == null) {
            if (dialogType == HolidayManager.TYPE_HOLIDAY) {
                HolidayStr.addHoliday()
            } else {
                HolidayStr.addWorkswap()
            }
        } else {
            if (dialogType == HolidayManager.TYPE_HOLIDAY) {
                HolidayStr.editHoliday()
            } else {
                HolidayStr.editWorkswap()
            }
        },
        dialogType = dialogType,
        name = name,
        onNameChange = { name = it },
        startYear = startYear,
        startMonth = startMonth,
        startDay = startDay,
        onStartYearChange = { startYear = it },
        onStartMonthChange = { startMonth = it },
        onStartDayChange = { startDay = it },
        endYear = endYear,
        endMonth = endMonth,
        endDay = endDay,
        onEndYearChange = { endYear = it },
        onEndMonthChange = { endMonth = it },
        onEndDayChange = { endDay = it },
        followDate = followDateValue,
        onFollowDateChange = { followDateValue = it },
        yearRange = yearRange,
        dualStartsOnSecondary = editingEntry != null,
        canDelete = editingEntry != null,
        onDeleteClick = { showDeleteConfirm = true },
        onDismiss = { showDialog = false },
        onSave = { saveEntry() },
    )

    OverlayDialog(
        title = HolidayStr.deleteRecord(),
        summary = if (dialogType == HolidayManager.TYPE_HOLIDAY) {
            HolidayStr.deleteHolidayConfirm()
        } else {
            HolidayStr.deleteWorkswapConfirm()
        },
        show = showDeleteConfirm,
        liquidGlassBackdrop = liquidGlassBackdrop,
        onDismissRequest = { showDeleteConfirm = false },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FlatTextButton(
                CommonStr.cancel(),
                {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    showDeleteConfirm = false
                },
                modifier = Modifier.weight(1f),
            )
            FlatTextButton(
                CommonStr.delete(),
                { deleteEntry() },
                textColor = Color(0xFFF44336),
                modifier = Modifier.weight(1f),
            )
        }
    }

    SectionRangeDialog(
        show = showSectionRangeDialog,
        liquidGlassBackdrop = liquidGlassBackdrop,
        sectionCount = configuredSectionCount,
        startSection = pendingStartSection,
        endSection = pendingEndSection,
        onStartSectionChange = { start ->
            pendingStartSection = start
            if (pendingEndSection < start) pendingEndSection = start
        },
        onEndSectionChange = { pendingEndSection = it },
        onDismiss = { showSectionRangeDialog = false },
        onSave = {
            val rangeFitsCurrentSchedule = configuredSectionCount > 0 &&
                pendingStartSection in 1..configuredSectionCount &&
                pendingEndSection in pendingStartSection..configuredSectionCount
            val saved = rangeFitsCurrentSchedule && if (editingBeforeCourseExclusion) {
                HolidayManager.saveBeforeCourseExclusion(
                    beforeCourseExclusion.copy(
                        startSection = pendingStartSection,
                        endSection = pendingEndSection,
                    ),
                )
            } else {
                HolidayManager.saveEndCourseExclusion(
                    endCourseExclusion.copy(
                        startSection = pendingStartSection,
                        endSection = pendingEndSection,
                    ),
                )
            }
            if (saved) {
                onHolidayDataChanged()
                showSectionRangeDialog = false
            } else {
                showToast(HolidayStr.sectionRangeChanged())
            }
        },
    )

    TeachingWeekRuleEditDialog(
        show = showTeachingWeekRuleDialog,
        isEditing = editingTeachingWeekRuleIndex >= 0,
        firstWeek = firstOriginalWeek,
        firstWeekSummary = HolidayStr.originalWeekN(firstOriginalWeek) + " · " + formatDateRange(firstOriginalWeek, 1, 7),
        secondWeek = secondOriginalWeek,
        secondWeekSummary = HolidayStr.originalWeekN(secondOriginalWeek) + " · " + formatDateRange(secondOriginalWeek, 1, 7),
        firstEndWeekday = firstEndWeekday,
        onFirstEndWeekdayChange = { firstEndWeekday = it.coerceIn(1, 6) },
        onSecondStartWeekdayChange = { firstEndWeekday = (it - 1).coerceIn(1, 6) },
        onPickFirstWeek = { openOriginalWeekPicker(1) },
        onPickSecondWeek = { openOriginalWeekPicker(2) },
        preview = teachingWeekRulePreview,
        validationError = draftValidationError,
        onDelete = { showTeachingWeekDeleteConfirm = true },
        onDismiss = { showTeachingWeekRuleDialog = false },
        onSave = { saveTeachingWeekRule() },
        onSheetContentBackdropCreated = { teachingWeekSheetBackdropHolder.value = it },
    )

    TeachingWeekNumberPickerDialog(
        show = showTeachingWeekPicker,
        value = pendingOriginalWeek,
        maxWeek = weekPickerMax,
        dateRangeSummary = weekPickerDateSummary,
        liquidGlassBackdrop = teachingWeekSheetBackdropHolder.value ?: liquidGlassBackdrop,
        onValueChange = { pendingOriginalWeek = it },
        onDismiss = { showTeachingWeekPicker = false },
        onConfirm = {
            if (editingWeekPickerHalf == 1) firstOriginalWeek = pendingOriginalWeek
            else secondOriginalWeek = pendingOriginalWeek
            showTeachingWeekPicker = false
        },
    )

    OverlayDialog(
        title = HolidayStr.deleteReorgRule(),
        summary = HolidayStr.deleteReorgConfirm(),
        show = showTeachingWeekDeleteConfirm,
        liquidGlassBackdrop = liquidGlassBackdrop,
        onDismissRequest = { showTeachingWeekDeleteConfirm = false },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FlatTextButton(
                CommonStr.cancel(),
                { showTeachingWeekDeleteConfirm = false },
                modifier = Modifier.weight(1f),
            )
            FlatTextButton(
                CommonStr.delete(),
                { deleteTeachingWeekRule() },
                textColor = Color(0xFFF44336),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun formatTeachingDate(date: LocalDate): String =
    "${date.year}/${date.month.number.toString().padStart(2, '0')}/${date.day.toString().padStart(2, '0')}"

internal data class TeachingWeekRulePreview(
    val firstPartDateRange: String?,
    val pauseDateRange: String?,
    val secondPartDateRange: String?,
    val savedFirstPartWeek: String?,
    val savedSecondPartWeek: String?,
    val shiftedWeeks: Int,
)

internal fun buildTeachingWeekRulePreview(
    firstPartStartDate: LocalDate?,
    firstPartEndDate: LocalDate?,
    pauseStartDate: LocalDate?,
    pauseEndDate: LocalDate?,
    secondPartStartDate: LocalDate?,
    secondPartEndDate: LocalDate?,
    savedFirstPartWeek: Long?,
    savedSecondPartWeek: Long?,
    shiftedWeeks: Int,
): TeachingWeekRulePreview = TeachingWeekRulePreview(
    firstPartDateRange = formatTeachingDateRange(firstPartStartDate, firstPartEndDate),
    pauseDateRange = formatTeachingDateRange(pauseStartDate, pauseEndDate),
    secondPartDateRange = formatTeachingDateRange(secondPartStartDate, secondPartEndDate),
    savedFirstPartWeek = savedFirstPartWeek?.let { CommonStr.weekN(it) },
    savedSecondPartWeek = savedSecondPartWeek?.let { CommonStr.weekN(it) },
    shiftedWeeks = shiftedWeeks.coerceAtLeast(0),
)

private fun formatTeachingDateRange(startDate: LocalDate?, endDate: LocalDate?): String? {
    if (startDate == null || endDate == null || endDate < startDate) return null
    val endLabel = if (startDate.year == endDate.year) {
        "${endDate.month.number.toString().padStart(2, '0')}/${endDate.day.toString().padStart(2, '0')}"
    } else {
        formatTeachingDate(endDate)
    }
    return "${formatTeachingDate(startDate)}–$endLabel"
}

internal data class TeachingWeekRuleOutcomeLabels(
    val mergeLabel: String?,
    val shiftLabel: String,
) {
    val summaryLabel: String
        get() = listOfNotNull(mergeLabel, shiftLabel).joinToString(" · ")
}

internal fun teachingWeekRuleOutcomeLabels(
    savedFirstPartWeek: String?,
    savedSecondPartWeek: String?,
    shiftedWeeks: Int,
): TeachingWeekRuleOutcomeLabels {
    val mergedWeek = savedFirstPartWeek?.takeIf { it == savedSecondPartWeek }
    val shiftLabel = if (shiftedWeeks > 0) {
        HolidayStr.weeksShiftedN(shiftedWeeks)
    } else {
        HolidayStr.laterUnchanged()
    }
    return TeachingWeekRuleOutcomeLabels(
        mergeLabel = mergedWeek?.let { HolidayStr.mergedInto(it) },
        shiftLabel = shiftLabel,
    )
}

@Composable
private fun TeachingWeekRuleEditDialog(
    show: Boolean,
    isEditing: Boolean,
    firstWeek: Int,
    firstWeekSummary: String,
    secondWeek: Int,
    secondWeekSummary: String,
    firstEndWeekday: Int,
    onFirstEndWeekdayChange: (Int) -> Unit,
    onSecondStartWeekdayChange: (Int) -> Unit,
    onPickFirstWeek: () -> Unit,
    onPickSecondWeek: () -> Unit,
    preview: TeachingWeekRulePreview,
    validationError: String?,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onSheetContentBackdropCreated: ((GlassBackdrop?) -> Unit)? = null,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val isTablet = isTabletWidth()
    val isDark = NexioTheme.colorScheme.background.luminance() < 0.5f
    val startAction: @Composable () -> Unit = {
        val material = LocalSheetTopBarMaterial.current
        IconButton(
            onClick = {
                onDismiss()
            },
            backdrop = LocalSheetContentBackdrop.current!!,
            icon = NexioIcons.Normal.Close,
            contentDescription = CommonStr.cancel(),
            modifier = Modifier.padding(start = if (isTablet) 16.dp else 18.dp),
            iconSize = 24.dp,
            backdropAlpha = material.backdropAlpha,
            shadowAlpha = material.shadowAlpha,
        )
    }
    val endAction: @Composable () -> Unit = {
        val material = LocalSheetTopBarMaterial.current
        IconButton(
            onClick = {
                if (validationError == null) {
                    onSave()
                }
            },
            backdrop = LocalSheetContentBackdrop.current!!,
            icon = NexioIcons.Ok,
            contentDescription = if (validationError == null) CommonStr.save() else HolidayStr.cannotSave(),
            modifier = Modifier.padding(end = if (isTablet) 16.dp else 18.dp),
            iconSize = 25.dp,
            iconTint = if (validationError == null) Color.Unspecified
                else NexioTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.45f),
            enabled = validationError == null,
            backdropAlpha = material.backdropAlpha,
            shadowAlpha = material.shadowAlpha,
        )
    }
    val contentScroll = rememberScrollState()
    val sheetContent: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
                colors = CardDefaults.defaultColors(
                    // 卡底色：莫奈取色下跟随 surfaceContainerHigh（比 sheet 底亮一档，
                    // 与 AddEditCourseBottomSheet / AddCourseDialog 同一套）；非莫奈保持原硬编码
                    color = if (NexioTheme.isDynamicColor) NexioTheme.colorScheme.surfaceContainerHigh
                    else if (isDark) Color(0xFF303030) else Color(0xFFFFFFFF),
                    contentColor = NexioTheme.colorScheme.onSurface,
                ),
            ) {
                Column {
                    ArrowPreference(
                        title = HolidayStr.firstHalfWeeksLabel(),
                        summary = firstWeekSummary,
                        onClick = onPickFirstWeek,
                    )
                    TeachingWeekdayRangeSelector(
                        title = HolidayStr.firstHalfWeekdaysLabel(),
                        selectedStart = 1,
                        selectedEnd = firstEndWeekday,
                        selectableDays = 1..6,
                        onDayClick = onFirstEndWeekdayChange,
                    )
                }
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
                colors = CardDefaults.defaultColors(
                    // 同上：莫奈取色下跟随 surfaceContainerHigh
                    color = if (NexioTheme.isDynamicColor) NexioTheme.colorScheme.surfaceContainerHigh
                    else if (isDark) Color(0xFF303030) else Color(0xFFFFFFFF),
                    contentColor = NexioTheme.colorScheme.onSurface,
                ),
            ) {
                Column {
                    ArrowPreference(
                        title = HolidayStr.secondHalfWeeksLabel(),
                        summary = secondWeekSummary,
                        onClick = onPickSecondWeek,
                    )
                    TeachingWeekdayRangeSelector(
                        title = HolidayStr.secondHalfWeekdaysLabel(),
                        selectedStart = firstEndWeekday + 1,
                        selectedEnd = 7,
                        selectableDays = 2..7,
                        onDayClick = onSecondStartWeekdayChange,
                    )
                }
            }
            TeachingWeekRulePreviewCard(
                firstWeek = firstWeek,
                secondWeek = secondWeek,
                preview = preview,
                validationError = validationError,
                isDark = isDark,
            )
            if (isEditing) {
                Button(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(
                        color = if (isDark) Color.White.copy(alpha = 0.04f)
                        else Color.Black.copy(alpha = 0.04f)
                    ),
                ) {
                    Icon(
                        imageVector = NexioIcons.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = Color(0xFFF44336),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        CommonStr.delete(),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFF44336),
                    )
                }
            }
        }
    }

    // 周次、星期与预览结论共同决定卡片内容
    val contentRecordKey = remember(
        firstWeek, firstWeekSummary, secondWeek, secondWeekSummary,
        firstEndWeekday, preview, validationError, isEditing, isDark,
    ) {
        listOf(
            firstWeek, firstWeekSummary, secondWeek, secondWeekSummary,
            firstEndWeekday, preview, validationError, isEditing, isDark,
        )
    }
    val contentMustRecord: () -> Boolean = remember(contentScroll) {
        { contentScroll.isScrollInProgress }
    }

    if (isTablet) {
        BlurBottomSheetTablet(
            show = show,
            title = if (isEditing) HolidayStr.editReorgRule() else HolidayStr.addReorgRule(),
            dimBackground = true,
            onDismissRequest = onDismiss,
            startAction = startAction,
            endAction = endAction,
            onSheetContentBackdropCreated = onSheetContentBackdropCreated,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (LocalBlurBottomSheetContentExpanded.current) Modifier.fillMaxHeight()
                        else Modifier,
                    )
                    .scrollEdge(contentScroll)
                    .verticalScroll(contentScroll)
                    .padding(horizontal = 16.dp)
                    .sheetContentBottomInset(true),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Spacer(modifier = Modifier.height(56.dp))
                sheetContent()
            }
        }
    } else {
        BlurBottomSheet(
            show = show,
            title = if (isEditing) HolidayStr.editReorgRule() else HolidayStr.addReorgRule(),
            dimBackground = true,
            onDismissRequest = onDismiss,
            startAction = startAction,
            endAction = endAction,
            onSheetContentBackdropCreated = onSheetContentBackdropCreated,
            contentRecordKey = contentRecordKey,
            contentMustRecord = contentMustRecord,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (LocalBlurBottomSheetContentExpanded.current) Modifier.fillMaxHeight()
                        else Modifier,
                    )
                    .scrollEdge(contentScroll)
                    .verticalScroll(contentScroll)
                    .padding(horizontal = 16.dp)
                    .sheetContentBottomInset(false),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Spacer(modifier = Modifier.height(58.dp))
                sheetContent()
            }
        }
    }
}

@Composable
private fun TeachingWeekRulePreviewCard(
    firstWeek: Int,
    secondWeek: Int,
    preview: TeachingWeekRulePreview,
    validationError: String?,
    isDark: Boolean,
) {
    val primaryColor = NexioTheme.colorScheme.primary
    val dividerColor = NexioTheme.colorScheme.outline.copy(alpha = 0.35f)
    val outcomeLabels = teachingWeekRuleOutcomeLabels(
        savedFirstPartWeek = preview.savedFirstPartWeek,
        savedSecondPartWeek = preview.savedSecondPartWeek,
        shiftedWeeks = preview.shiftedWeeks,
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(
            // 卡底色：莫奈取色下跟随 surfaceContainerHigh（本组件只在 sheet 内使用）
            color = if (NexioTheme.isDynamicColor) NexioTheme.colorScheme.surfaceContainerHigh
            else if (isDark) Color(0xFF303030) else Color(0xFFFFFFFF),
            contentColor = NexioTheme.colorScheme.onSurface,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = HolidayStr.reorgPreview(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = NexioTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = outcomeLabels.summaryLabel,
                    modifier = Modifier
                        .clip(ContinuousRoundedRectangle(14.dp))
                        .background(primaryColor.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = primaryColor,
                    maxLines = 1,
                )
            }

            Column {
                TeachingWeekRuleTimelineItem(
                    title = HolidayStr.firstHalfOriginalWeekN(firstWeek),
                    dateRange = preview.firstPartDateRange ?: HolidayStr.dateUnavailable(),
                    markerColor = primaryColor,
                    connectorColor = dividerColor,
                    hasConnector = true,
                )
                preview.pauseDateRange?.let { dateRange ->
                    TeachingWeekRuleTimelineItem(
                        title = HolidayStr.coursesPaused(),
                        dateRange = dateRange,
                        markerColor = NexioTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.7f),
                        connectorColor = dividerColor,
                        hasConnector = true,
                    )
                }
                TeachingWeekRuleTimelineItem(
                    title = HolidayStr.secondHalfOriginalWeekN(secondWeek),
                    dateRange = preview.secondPartDateRange ?: HolidayStr.dateUnavailable(),
                    markerColor = NexioTheme.colorScheme.secondaryVariant,
                    connectorColor = dividerColor,
                    hasConnector = false,
                )
            }

            validationError?.let { error ->
                Text(
                    text = HolidayStr.cannotSaveWithError(error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ContinuousRoundedRectangle(12.dp))
                        .background(Color(0xFFF44336).copy(alpha = 0.1f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    fontSize = 13.sp,
                    color = Color(0xFFF44336),
                )
            }
        }
    }
}

@Composable
private fun TeachingWeekRuleTimelineItem(
    title: String,
    dateRange: String,
    markerColor: Color,
    connectorColor: Color,
    hasConnector: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(8.dp)
                .height(24.dp),
        ) {
            if (hasConnector) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = 12.dp)
                        .width(1.dp)
                        .height(16.dp)
                        .background(connectorColor),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(8.dp)
                    .clip(ContinuousCapsule())
                    .background(markerColor),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = NexioTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = dateRange,
            fontSize = 12.sp,
            color = NexioTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun TeachingWeekdayRangeSelector(
    title: String,
    selectedStart: Int,
    selectedEnd: Int,
    selectableDays: IntRange,
    onDayClick: (Int) -> Unit,
) {
    val isDark = NexioTheme.colorScheme.background.luminance() < 0.5f
    val daySpacing = 6.dp
    val daySpacingPx = with(LocalDensity.current) { daySpacing.toPx() }
    val haptics = LocalHapticFeedback.current
    val currentOnDayClick = rememberUpdatedState(onDayClick)
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = NexioTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = HolidayStr.continuousRange(),
                fontSize = 13.sp,
                color = NexioTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(selectableDays, daySpacingPx) {
                    val hapticTracker = TeachingWeekdayDragHapticTracker()

                    fun weekdayAt(x: Float): Int? = teachingWeekdayAtDragPosition(
                            xPx = x,
                            rowWidthPx = size.width.toFloat(),
                            spacingPx = daySpacingPx,
                            selectableDays = 1..7,
                        )

                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val day = weekdayAt(offset.x)
                            hapticTracker.begin(day)
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            day?.takeIf { it in selectableDays }?.let(currentOnDayClick.value)
                        },
                        onHorizontalDrag = { change, _ ->
                            val day = weekdayAt(change.position.x)
                            if (day != null && hapticTracker.enter(day)) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                day.takeIf { it in selectableDays }?.let(currentOnDayClick.value)
                            }
                        },
                        onDragEnd = { hapticTracker.end() },
                        onDragCancel = { hapticTracker.end() },
                    )
                },
            horizontalArrangement = Arrangement.spacedBy(daySpacing),
        ) {
            for (day in 1..7) {
                val enabled = day in selectableDays
                val selected = day in selectedStart..selectedEnd
                val backgroundColor = if (selected) NexioTheme.colorScheme.primary
                    // 未选中格子底：莫奈下 surfaceContainerHighest（比分组卡再亮一档）
                    else if (NexioTheme.isDynamicColor) NexioTheme.colorScheme.surfaceContainerHighest
                    else if (isDark) Color(0xFF363636) else Color(0xFFF2F2F2)
                val textColor = when {
                    selected -> NexioTheme.colorScheme.onPrimary
                    enabled -> NexioTheme.colorScheme.onSurfaceVariantSummary
                    else -> NexioTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.4f)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .continuousClip(10.dp)
                        .background(backgroundColor)
                        .clickable(
                            enabled = enabled,
                            interactionSource = null,
                            indication = null,
                            onClick = { onDayClick(day) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = HolidayStr.weekdayChars[day - 1](),
                        fontSize = 14.sp,
                        color = textColor,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

internal fun teachingWeekdayAtDragPosition(
    xPx: Float,
    rowWidthPx: Float,
    spacingPx: Float,
    selectableDays: IntRange,
): Int? {
    if (rowWidthPx <= 0f || spacingPx < 0f || xPx < 0f || xPx >= rowWidthPx) return null

    val cellWidthPx = (rowWidthPx - spacingPx * 6) / 7f
    if (cellWidthPx <= 0f) return null

    val cellStepPx = cellWidthPx + spacingPx
    val day = floor((xPx + spacingPx / 2f) / cellStepPx).toInt() + 1
    return day.takeIf { it in 1..7 && it in selectableDays }
}

internal class TeachingWeekdayDragHapticTracker {
    private var currentDay: Int? = null

    fun begin(day: Int?) {
        currentDay = day
    }

    fun enter(day: Int): Boolean {
        if (day == currentDay) return false
        currentDay = day
        return true
    }

    fun end() {
        currentDay = null
    }
}

@Composable
private fun TeachingWeekNumberPickerDialog(
    show: Boolean,
    value: Int,
    maxWeek: Int,
    dateRangeSummary: String,
    liquidGlassBackdrop: GlassBackdrop?,
    onValueChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val hapticFeedback = LocalHapticFeedback.current
    OverlayDialog(
        title = HolidayStr.pickOriginalWeek(),
        summary = null,
        show = show,
        liquidGlassBackdrop = liquidGlassBackdrop,
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NumberPicker(
                value = value.coerceIn(1, maxWeek),
                onValueChange = onValueChange,
                range = 1..maxWeek,
                visibleItemCount = 3,
                itemHeight = 50.dp,
                textStyle = pickerTextStyle(),
                label = { HolidayStr.originalWeekN(it) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = dateRangeSummary,
                fontSize = 14.sp,
                color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                // 父 Column 居中摆位：日期区间变长变短时要按中心收放，否则会先贴到左边
                textAlign = TextAlign.Center,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FlatTextButton(CommonStr.cancel(), onDismiss, modifier = Modifier.weight(1f))
                FlatTextButton(
                    CommonStr.ok(),
                    {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        onConfirm()
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

// ---------- 区块标题（含功能说明） ----------

@Composable
private fun SectionTitleRow(
    text: String,
    description: String,
    liquidGlassBackdrop: GlassBackdrop?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SmallTitle(
            text = text,
            modifier = Modifier.weight(1f),
        )
        InfoDropdown(
            description = description,
            liquidGlassBackdrop = liquidGlassBackdrop,
        )
    }
}

@Composable
private fun SectionRangeDialog(
    show: Boolean,
    liquidGlassBackdrop: GlassBackdrop?,
    sectionCount: Int,
    startSection: Int,
    endSection: Int,
    onStartSectionChange: (Int) -> Unit,
    onEndSectionChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    OverlayDialog(
        title = HolidayStr.pickSections(),
        show = show,
        liquidGlassBackdrop = liquidGlassBackdrop,
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = HolidayStr.startLabel(),
                        style = NexioTheme.textStyles.footnote1,
                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                    )
                    NumberPicker(
                        value = startSection.coerceIn(1, sectionCount.coerceAtLeast(1)),
                        onValueChange = onStartSectionChange,
                        range = 1..sectionCount.coerceAtLeast(1),
                        visibleItemCount = 3,
                        itemHeight = 50.dp,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = HolidayStr.endLabel(),
                        style = NexioTheme.textStyles.footnote1,
                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                    )
                    NumberPicker(
                        value = endSection.coerceIn(
                            startSection.coerceIn(1, sectionCount.coerceAtLeast(1)),
                            sectionCount.coerceAtLeast(1),
                        ),
                        onValueChange = onEndSectionChange,
                        range = startSection.coerceIn(1, sectionCount.coerceAtLeast(1))..
                            sectionCount.coerceAtLeast(1),
                        visibleItemCount = 3,
                        itemHeight = 50.dp,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FlatTextButton(
                    text = CommonStr.cancel(),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                )
                FlatTextButton(
                    text = CommonStr.ok(),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onSave()
                    },
                    enabled = sectionCount > 0,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

// ── 叹号说明弹窗的位置微调 ──────────────────────────────
// 直接改这两行即可：Y 沿展开方向偏移（向下为正、向上自动取反），
// X 水平偏移（右为正）；两者都会过窗口边界 clamp，太远会停在屏幕边缘不会跑出去。
// 已在弹层自带的 7dp/5dp 补偿之上再让 15dp/13dp，故净值为 -8dp/-8dp。
private val InfoPopupOffsetY = (-8).dp
private val InfoPopupOffsetX = (-8).dp

@Composable
private fun InfoDropdown(
    description: String,
    liquidGlassBackdrop: GlassBackdrop?,
) {
    var expanded by remember { mutableStateOf(false) }
    // 弹窗展开/退场期间硬切隐藏图标（不做过渡），与课表页「更多」菜单同一套语言。
    var triggerVisible by remember { mutableStateOf(true) }
    var triggerSize by remember { mutableStateOf(IntSize.Zero) }
    val coroutineScope = rememberCoroutineScope()
    val infoColor = NexioTheme.colorScheme.primary

    // 展开后等两帧再藏：第一帧让弹窗画出收起态，第二帧确保已上屏，否则中间会空一帧。
    LaunchedEffect(expanded) {
        if (expanded) {
            repeat(2) { withFrameNanos { } }
            triggerVisible = false
        }
    }

    // 弹窗里那份图标：没有那 8dp 尾部内边距（那是给列表对齐用的，与弹窗无关）
    val collapseIcon: @Composable () -> Unit = {
        Image(
            imageVector = NexioIcons.Info,
            contentDescription = null,
            colorFilter = ColorFilter.tint(infoColor),
            modifier = Modifier.size(20.dp),
        )
    }

    Box(
        modifier = Modifier
            .size(36.dp)

            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { expanded = !expanded },
            ),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Image(
            imageVector = NexioIcons.Info,
            contentDescription = null,
            colorFilter = ColorFilter.tint(infoColor),
            modifier = Modifier
                .padding(end = 8.dp)
                .size(20.dp)
                .onSizeChanged { triggerSize = it }
                .graphicsLayer { alpha = if (triggerVisible) 1f else 0f },
        )
        OverlayPopup(
            show = expanded,
            alignment = PopupAlignment.End,
            onDismissRequest = { expanded = false },
            onDismissFinished = {
                // 压满三帧再显示：弹窗节点撤下后渲染还要一帧才真正不画
                coroutineScope.launch {
                    repeat(3) { withFrameNanos { } }
                    triggerVisible = true
                }
            },
            anchorOffsetX = InfoPopupOffsetX,
            anchorOffsetY = InfoPopupOffsetY,
            liquidGlassBackdrop = liquidGlassBackdrop,
            // 弹窗从叹号原位长成面板，而不是从一个大圆里长出来
            collapseSize = triggerSize,
            collapseContent = collapseIcon,
        ) {
            PopupColumn {
                Text(
                    text = description,
                    fontSize = 14.2.sp,
                    color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier
                        .width(200.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        }
    }
}

// ---------- 列表区块 ----------

@Composable
private fun DataManagementCard(
    year: Int,
    yearRange: IntRange,
    liquidGlassBackdrop: GlassBackdrop?,
    onYearChange: (Int) -> Unit,
) {
    val dropdownColors = DropdownDefaults.dropdownColors(
        containerColor = Color.Transparent,
        selectedContainerColor = Color.Transparent,
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
    ) {
        OverlayDropdownMenu(
            entry = DropdownEntry(
                yearRange.map { selectedYear ->
                    DropdownItem(
                        text = selectedYear.toString(),
                        selected = selectedYear == year,
                        onClick = { onYearChange(selectedYear) },
                    )
                }
            ),
            title = HolidayStr.yearLabel(),
            collapseOnSelection = true,
            liquidGlassBackdrop = liquidGlassBackdrop,
            dropdownColors = dropdownColors,
        )
    }
}

@Composable
private fun EmptyAnnualCard(
    year: Int,
    syncing: Boolean,
    onSync: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(top = 18.dp, bottom = 14.dp, start = 14.dp, end = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = HolidayStr.emptyAnnualHint(),
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = NexioTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = HolidayStr.emptyAnnualDesc(),
                fontSize = 14.sp,
                color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onSync,
                enabled = !syncing,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (syncing) HolidayStr.syncingLabel()
                    else HolidayStr.importForYearN(year)
                )
            }
        }
    }
}

@Composable
private fun AnnualEntriesCard(
    entries: List<HolidayEntry>,
    onEdit: (HolidayEntry) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
    ) {
        Column {
            entries.forEach { entry ->
                AnnualEntryRow(entry = entry, onEdit = onEdit)
            }
        }
    }
}

@Composable
private fun AnnualEntryRow(
    entry: HolidayEntry,
    onEdit: (HolidayEntry) -> Unit,
) {
    ArrowPreference(
        title = entry.name.orDefaultName(
            if (entry.type == HolidayManager.TYPE_HOLIDAY) HolidayStr.defaultHolidayName
            else HolidayStr.defaultWorkswapName
        ),
        summary = entrySummary(entry),
        endActions = { EntryTypeTag(entry.type) },
        onClick = { onEdit(entry) },
    )
}

/** 假期 / 调休的类型标签：合并成一条时间线后靠它区分两类数据 */
@Composable
private fun EntryTypeTag(type: Int) {
    val isHoliday = type == HolidayManager.TYPE_HOLIDAY
    val color = if (isHoliday) {
        NexioTheme.colorScheme.primary
    } else {
        NexioTheme.colorScheme.onSurfaceVariantActions
    }
    Text(
        text = if (isHoliday) HolidayStr.typeHolidayTag() else HolidayStr.typeWorkswapTag(),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = color,
        modifier = Modifier
            .clip(ContinuousCapsule())
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

private fun displayDate(value: String): String {
    val parts = value.split("-")
    if (parts.size != 3) return value
    val (y, m, d) = parts
    return "${y}/${m.padStart(2, '0')}/${d.padStart(2, '0')}"
}

// 根据指定周次和星期，计算其对应的真实日期（以开学所在周的周一作为第 1 周起点）
private fun followDate(
    followWeek: String,
    followWeekday: String,
): LocalDate? {
    val week = followWeek.toIntOrNull() ?: return null
    val weekday = followWeekday.toIntOrNull() ?: return null
    if (week < 1 || weekday !in 1..7) return null
    return CourseRepository.getInstance().dateForTeachingWeekDay(week, weekday)
}

private fun entrySummary(entry: HolidayEntry): String {
    return if (entry.type == HolidayManager.TYPE_HOLIDAY) {
        val endSuffix = if (entry.endDate.isNotBlank()) {
            HolidayStr.dateRangeTo(displayDate(entry.endDate))
        } else {
            ""
        }
        "${displayDate(entry.date)}$endSuffix"
    } else {
        // 存的是绝对日期就显示日期（周次是相对课表的，写死在列表里会误导）；
        // 只有尚未迁移的老数据才回退显示周次
        val mapping = when {
            entry.followLocalDate() != null -> {
                val date = entry.followLocalDate()!!
                HolidayStr.classOnN(date.month.number, date.day)
            }
            entry.followWeek > 0 && entry.followWeekday in 1..7 ->
                HolidayStr.weekWeekdayN(entry.followWeek, HolidayStr.weekdays[entry.followWeekday - 1]())
            else -> HolidayStr.makeupPending()
        }
        "${displayDate(entry.date)} · $mapping"
    }
}

@Composable
private fun AnnualAddCard(
    onAddHoliday: () -> Unit,
    onAddWorkswap: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
    ) {
        ArrowPreference(
            title = HolidayStr.addHoliday(),
            onClick = onAddHoliday,
        )
        ArrowPreference(
            title = HolidayStr.addWorkswap(),
            onClick = onAddWorkswap,
        )
    }
}

/** 日历文案：调休/假期日历共用，连接符与日期格式跟随本地化。 */
@Composable
private fun calendarStrings(): CalendarStrings = CalendarStrings(
    weekdayLabels = HolidayStr.weekdayChars.map { it() },
    monthTitle = { y, m -> HolidayStr.yearMonthN(y, m) },
    dateSeparator = HolidayStr.makeupConnector(),
    formatDate = { date -> HolidayStr.monthDayN(date.month.number, date.day) },
    pickDateLabel = HolidayStr.pickDateShort(),
    previousMonthContentDescription = HolidayStr.prevMonth(),
    nextMonthContentDescription = HolidayStr.nextMonth(),
)

// ---------- 编辑弹窗 ----------

@Composable
private fun EntryEditDialog(
    show: Boolean,
    dialogTitle: String,
    dialogType: Int,
    name: String,
    onNameChange: (String) -> Unit,
    startYear: Int,
    startMonth: Int,
    startDay: Int,
    onStartYearChange: (Int) -> Unit,
    onStartMonthChange: (Int) -> Unit,
    onStartDayChange: (Int) -> Unit,
    endYear: Int,
    endMonth: Int,
    endDay: Int,
    onEndYearChange: (Int) -> Unit,
    onEndMonthChange: (Int) -> Unit,
    onEndDayChange: (Int) -> Unit,
    followDate: LocalDate?,
    onFollowDateChange: (LocalDate) -> Unit,
    /** 允许翻到哪几年：当前年 ±1 */
    yearRange: IntRange,
    /** 编辑已有调休时默认落在绿色（补课日），新增时默认蓝色（调休日） */
    dualStartsOnSecondary: Boolean,
    canDelete: Boolean,
    onDeleteClick: () -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    val isHoliday = dialogType == HolidayManager.TYPE_HOLIDAY
    val hapticFeedback = LocalHapticFeedback.current
    val isTablet = isTabletWidth()
    val isDark = NexioTheme.colorScheme.background.luminance() < 0.5f
    val cardColor = if (NexioTheme.isDynamicColor) NexioTheme.colorScheme.surfaceContainerHigh
    else if (isDark) Color(0xFF303030) else Color(0xFFFFFFFF)
    val canSave = name.isNotBlank()

    // 顶栏按钮：左 × 取消，右 ✓ 保存。backdrop 取 LocalSheetContentBackdrop，否则顶栏是实心色块。
    val startAction: @Composable () -> Unit = {
        val material = LocalSheetTopBarMaterial.current
        IconButton(
            onClick = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                onDismiss()
            },
            backdrop = LocalSheetContentBackdrop.current!!,
            icon = NexioIcons.Normal.Close,
            contentDescription = CommonStr.cancel(),
            modifier = Modifier.padding(start = if (isTablet) 16.dp else 18.dp),
            iconSize = 24.dp,
            backdropAlpha = material.backdropAlpha,
            shadowAlpha = material.shadowAlpha,
        )
    }
    val endAction: @Composable () -> Unit = {
        val material = LocalSheetTopBarMaterial.current
        IconButton(
            onClick = {
                if (canSave) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    onSave()
                }
            },
            backdrop = LocalSheetContentBackdrop.current!!,
            icon = NexioIcons.Ok,
            contentDescription = if (canSave) CommonStr.save() else HolidayStr.enterNameFirst(),
            modifier = Modifier.padding(end = if (isTablet) 16.dp else 18.dp),
            iconSize = 25.dp,
            iconTint = if (canSave) Color.Unspecified
                else NexioTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.45f),
            enabled = canSave,
            backdropAlpha = material.backdropAlpha,
            shadowAlpha = material.shadowAlpha,
        )
    }
    val contentScroll = rememberScrollState()
    val sheetContent: @Composable () -> Unit = {
        // 一字段一块：控件放 Card，标题走 SmallTitle。
        //
        // 两层 Column：外层管块间 12dp，内层管标题与卡片（间距 0，避免标题浮空）。
        //
        // 左对齐：外层 16dp + 标题 12dp = 28dp，与卡片内文字 padding 一致。
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
                colors = CardDefaults.defaultColors(
                    color = cardColor,
                    contentColor = NexioTheme.colorScheme.onSurface,
                ),
            ) {
                TextField(
                    name,
                    onNameChange,
                    label = HolidayStr.nameLabel(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (!isHoliday) {
                Column {
                    SmallTitle(
                        text = HolidayStr.adjustedDateLabel(),
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        // 日历自带内间距，Card 不再加边距，避免两边叠加
                        insideMargin = PaddingValues(0.dp),
                        colors = CardDefaults.defaultColors(
                            color = cardColor,
                            contentColor = NexioTheme.colorScheme.onSurface,
                        ),
                    ) {
                        DualDateCalendar(
                            primaryDate = LocalDate(startYear, startMonth, startDay),
                            secondaryDate = followDate,
                            onPrimaryChange = { date ->
                                onStartYearChange(date.year)
                                onStartMonthChange(date.month.number)
                                onStartDayChange(date.day)
                            },
                            onSecondaryChange = { date -> onFollowDateChange(date) },
                            strings = calendarStrings(),
                            resetKey = show,
                            yearRange = yearRange,
                            startWithSecondary = dualStartsOnSecondary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (isHoliday) {
                Column {
                    SmallTitle(
                        text = HolidayStr.holidayDateRangeLabel(),
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        // 日历自带内间距，Card 不再加边距，避免两边叠加
                        insideMargin = PaddingValues(0.dp),
                        colors = CardDefaults.defaultColors(
                            color = cardColor,
                            contentColor = NexioTheme.colorScheme.onSurface,
                        ),
                    ) {
                        DateRangeCalendar(
                            selectedStart = LocalDate(startYear, startMonth, startDay),
                            selectedEnd = LocalDate(endYear, endMonth, endDay),
                            strings = calendarStrings(),
                            resetKey = show,
                            yearRange = yearRange,
                            modifier = Modifier.fillMaxWidth(),
                            onRangeSelected = { start, end ->
                                onStartYearChange(start.year)
                                onStartMonthChange(start.month.number)
                                onStartDayChange(start.day)
                                if (end != null) {
                                    onEndYearChange(end.year)
                                    onEndMonthChange(end.month.number)
                                    onEndDayChange(end.day)
                                }
                            },
                        )
                    }
                }
            }

            if (canDelete) {
                Button(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        onDeleteClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        color = if (isDark) Color.White.copy(alpha = 0.04f)
                        else Color.Black.copy(alpha = 0.04f)
                    ),
                ) {
                    Icon(
                        imageVector = NexioIcons.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = Color(0xFFF44336),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        CommonStr.delete(),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFF44336),
                    )
                }
            }
        }
    }

    // 名称、日期与类型决定表单内容
    val contentRecordKey = remember(
        name, dialogType, startYear, startMonth, startDay, endYear, endMonth, endDay,
        followDate, canDelete, dualStartsOnSecondary, isDark,
    ) {
        listOf(
            name, dialogType, startYear, startMonth, startDay, endYear, endMonth, endDay,
            followDate, canDelete, dualStartsOnSecondary, isDark,
        )
    }
    val contentMustRecord: () -> Boolean = remember(contentScroll) {
        { contentScroll.isScrollInProgress }
    }

    if (isTablet) {
        BlurBottomSheetTablet(
            show = show,
            title = dialogTitle,
            dimBackground = true,
            onDismissRequest = onDismiss,
            startAction = startAction,
            endAction = endAction,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (LocalBlurBottomSheetContentExpanded.current) Modifier.fillMaxHeight()
                        else Modifier,
                    )
                    .scrollEdge(contentScroll)
                    .verticalScroll(contentScroll)
                    .padding(horizontal = 16.dp)
                    .sheetContentBottomInset(true),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Spacer(modifier = Modifier.height(56.dp))
                sheetContent()
            }
        }
    } else {
        BlurBottomSheet(
            show = show,
            title = dialogTitle,
            dimBackground = true,
            onDismissRequest = onDismiss,
            startAction = startAction,
            endAction = endAction,
            contentRecordKey = contentRecordKey,
            contentMustRecord = contentMustRecord,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (LocalBlurBottomSheetContentExpanded.current) Modifier.fillMaxHeight()
                        else Modifier,
                    )
                    .scrollEdge(contentScroll)
                    .verticalScroll(contentScroll)
                    .padding(horizontal = 16.dp)
                    .sheetContentBottomInset(false),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Spacer(modifier = Modifier.height(58.dp))
                sheetContent()
            }
        }
    }
}

@Composable
private fun pickerTextStyle() = NexioTheme.textStyles.body1.copy(
    fontSize = 22.sp,
    fontWeight = FontWeight.Medium,
)
