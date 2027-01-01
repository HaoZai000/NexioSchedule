/** 添加/编辑课程对话框 - Blur版本 */
package com.haooz.chedule.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.deriveWeekFields
import com.haooz.chedule.data.model.truncateAgendaTitle
import com.haooz.chedule.ui.components.CardRevealSpec
import com.haooz.chedule.data.model.truncateAgendaLocation
import com.haooz.chedule.data.model.truncateNote
import com.haooz.chedule.data.platform.AgendaCalendarBridge
import com.haooz.chedule.data.platform.randomUuidV4
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.data.repo.CourseConflictHint
import com.haooz.chedule.i18n.AgendaStr
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.CourseEditStr
import com.haooz.chedule.i18n.NoteStr
import com.haooz.chedule.i18n.SchedStr
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.cardexpand.CardExpand
import com.haooz.chedule.ui.components.CardReveal
import com.haooz.chedule.ui.components.WeekRangeSelectGrid
import com.haooz.chedule.ui.components.WeekdayRangeSelectRow
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.chedule.ui.theme.AppNexioTheme
import com.haooz.chedule.ui.theme.rememberAppThemeColors
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.rememberImeDismiss
import com.haooz.chedule.ui.utils.rememberOpenKey
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.nexioui.button.Button
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import com.haooz.nexioui.checkbox.Checkbox
import com.haooz.nexioui.checkbox.CheckboxDefaults
import com.haooz.nexioui.colorpalette.ColorPalette
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.PaddingValues
import com.haooz.nexioui.daterangecalendar.CalendarMode
import com.haooz.nexioui.daterangecalendar.CalendarStrings
import com.haooz.nexioui.daterangecalendar.DateRangeCalendar
import com.haooz.nexioui.nativetextfield.NativeTextField
import com.haooz.nexioui.numberpicker.NumberPicker
import com.haooz.nexioui.segmentedcontrol.SegmentedControl
import com.haooz.nexioui.segmentedcontrol.SegmentedControlDefaults
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.basic.Check
import com.haooz.nexioui.icon.extended.Add
import com.haooz.nexioui.icon.extended.Close
import com.haooz.nexioui.icon.extended.Delete
import com.haooz.nexioui.icon.extended.Ok
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.nexioui.blurbottomsheet.BackdropHolder
import com.haooz.nexioui.blurbottomsheet.BlurBottomSheet
import com.haooz.nexioui.blurbottomsheet.BlurBottomSheetTablet
import com.haooz.nexioui.blurbottomsheet.LocalSheetContentBackdrop
import com.haooz.nexioui.blurbottomsheet.LocalSheetTopBarMaterial
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.arrowpreference.ArrowPreference
import com.haooz.nexioui.basiccomponent.BasicComponent
import com.haooz.softglass.shape.continuousBorder
import com.haooz.softglass.shape.continuousClip
import com.haooz.chedule.ui.components.sheetContentBottomInset
import com.haooz.chedule.ui.components.overlayCardColor

import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.scrolledge.scrollEdge

// 字段只在消费它的那张卡片内读取；已在 compose-stability.conf 声明 stable
private class AddCourseFormState(
    course: Course?,
    selectedDay: Int,
    defaultStartSection: Int,
    defaultEndSection: Int,
    defaultWeeks: Set<Int> = emptySet(),
    defaultCustomStartTime: String? = null,
    defaultCustomEndTime: String? = null,
) {
    var name by mutableStateOf(course?.name ?: "")
    var classroom by mutableStateOf(course?.classroom ?: "")
    var teacher by mutableStateOf(course?.teacher ?: "")
    // 备注：这张表单没有周次上下文，只能写「所有周」那条；按周覆盖走详情弹窗
    var note by mutableStateOf(course?.note ?: "")

    /**
     * 上课星期：添加时可以多选，一次把同一门课铺到几天；编辑时只认一天。
     * 编辑态的多选既没有意义（课已经存在，改的是它自己），又会带出「合并 / 拆行」的歧义，
     * 所以这里直接按 `course` 是否为 null 分成两套行为。
     */
    val multiSelect: Boolean = course == null

    val selectedDays: MutableSet<Int> = mutableStateSetOf<Int>().apply {
        course?.dayOfWeek?.takeIf { it in 1..7 }?.let { add(it) }
        if (isEmpty() && selectedDay in 1..7) add(selectedDay)
    }

    var startSection by mutableIntStateOf(course?.startSection ?: defaultStartSection)
    var endSection by mutableIntStateOf(course?.endSection ?: defaultEndSection)
    var selectedColor by mutableLongStateOf(course?.colorRes ?: Course.courseColors.first())
    // 有预填的自定义时间就直接以自定义时间模式打开（时间轴空白处点开走这条路）
    var isCustomTime by mutableStateOf(
        course?.isCustomTime
            ?: (defaultCustomStartTime != null && defaultCustomEndTime != null)
    )
    var customStartTime by mutableStateOf(course?.customStartTime ?: defaultCustomStartTime ?: "")
    var customEndTime by mutableStateOf(course?.customEndTime ?: defaultCustomEndTime ?: "")

    val selectedWeeks: MutableSet<Int> = mutableStateSetOf<Int>().apply {
        if (course != null) {
            if (course.selectedWeeks.isNotEmpty()) {
                addAll(course.selectedWeeks)
            } else {
                for (w in course.startWeek..course.endWeek) {
                    when (course.weekType) {
                        Course.WEEK_TYPE_ODD -> if (w % 2 == 1) add(w)
                        Course.WEEK_TYPE_EVEN -> if (w % 2 == 0) add(w)
                        else -> add(w)
                    }
                }
            }
        } else if (defaultWeeks.isNotEmpty()) {
            // 空白格添加：预选调课来源周 / 当前浏览周
            addAll(defaultWeeks)
        }
    }

    fun toggleDay(day: Int) {
        if (multiSelect) {
            if (!selectedDays.remove(day)) selectedDays.add(day)
        } else {
            selectSingleDay(day)
        }
    }

    /** 滑选：整段替换，只在已选集合之外追加由手势层自己拼好 */
    fun replaceDays(days: Set<Int>) {
        if (multiSelect) {
            selectedDays.clear()
            selectedDays.addAll(days)
        } else {
            days.firstOrNull { it in 1..7 }?.let { selectSingleDay(it) }
        }
    }

    /**
     * 编辑态单选：点哪天就搬到哪天，不会把这一天取消掉（没有「没有星期」的课）。
     * 换天仍按原逻辑清空周次，免得带着上一天选的周次一路存下去。
     */
    private fun selectSingleDay(day: Int) {
        if (selectedDays.size == 1 && day in selectedDays) return
        selectedDays.clear()
        selectedDays.add(day)
        selectedWeeks.clear()
    }

}

@Composable
fun AddCourseDialog(
    show: Boolean,
    course: Course?,
    selectedDay: Int,
    liquidGlassBackdrop: GlassBackdrop? = null,
    totalWeeks: Int = 20,
    totalSections: Int = 12,
    defaultStartSection: Int = 1,
    defaultEndSection: Int = 2,
    defaultWeeks: Set<Int> = emptySet(),
    /** 以自定义时间打开并预填起止（时间轴空白处点开时由调用方算好） */
    defaultCustomStartTime: String? = null,
    defaultCustomEndTime: String? = null,
    /**
     * 顶部是否出现「课程 / 日程」分段控件。**只有时间轴视图传 true**：
     * 网格里点到的是某一格课，那一刻没有「日程」这个选项存在的理由。
     */
    showTypeSwitch: Boolean = false,
    /** 新建日程的日期初值（时间轴点空白的那天）；null 时取今天。 */
    defaultDate: LocalDate? = null,
    /** 非空即以「日程」分段打开并带出原值。 */
    editingAgenda: AgendaItem? = null,
    getConflictHints: (dayOfWeek: Int, startSection: Int, endSection: Int, weeks: Set<Int>, excludeIds: Set<String>, startTime: String?, endTime: String?) -> List<CourseConflictHint> = { _, _, _, _, _, _, _ -> emptyList() },
    onDismiss: () -> Unit,
    onConfirm: (Course) -> Unit,
    onDelete: (String) -> Unit,
    /** 日程的保存与删除；不接这条回调的宿主（如教务预览）不会出现日程分段。 */
    onAgendaConfirm: (AgendaItem) -> Unit = {},
    onAgendaDelete: (String) -> Unit = {},
    sectionTimes: Map<Int, String> = emptyMap(),
    /** 仅新建时指定考试模式；编辑时由 [editingAgenda] 决定。 */
    newExam: Boolean = false,
    examCourses: List<Course> = emptyList(),
) {
    val isEdit = course != null
    // 表单状态只随「打开」重建，不能随 show 重置：关闭时还有退出动画
    val openKey = rememberOpenKey(show)
    val hapticFeedback = LocalHapticFeedback.current
    // 关弹窗一律先收键盘：原生输入框的键盘不会跟着弹窗一起走
    val dismissKeyboard = rememberImeDismiss()
    val dismissSheet: () -> Unit = {
        dismissKeyboard()
        onDismiss()
    }
    // 弹窗底色、卡片、二级弹窗全部取同一个「本作用域生效的深浅」：
    // 用户把课表页设成深色（跟随壁纸）时，同一张弹窗里不能一半深一半浅。
    val isDark = isAppDarkTheme()
    val appDialogColors = rememberAppThemeColors(isDark = isDark)
    // 二级弹窗在弹窗作用域外读不到 LocalSheetContentBackdrop，用非快照 holder 接收
    val sheetContentBackdropHolder = remember { BackdropHolder() }

    // 内容采样层：表单字段在绘制期比对——父级组合期解引用 form 会让整张表逐字重组。
    // 输入框、选周、配色都会改内容，滚动与卡片入场只改绘制，尺寸检查兜不住，需逐帧补录。
    val contentScroll = rememberScrollState()
    var contentRevealing by remember(openKey) { mutableStateOf(false) }
    LaunchedEffect(show, openKey) {
        contentRevealing = false
        if (!show) return@LaunchedEffect
        contentRevealing = true
        delay(
            CardRevealSpec.START_DELAY_MILLIS +
                5 * CardRevealSpec.STEP_DELAY_MILLIS +
                CardRevealSpec.ENTER_MILLIS
        )
        contentRevealing = false
    }

    // 卡片入场错开交给 CardReveal 的 index，页面不再自己维护 reveal 步进。

    // 父级组合期不解引用 form 字段，读取下沉到各卡片内部
    val form = remember(openKey) {
        AddCourseFormState(
            course,
            selectedDay,
            defaultStartSection,
            defaultEndSection,
            defaultWeeks,
            defaultCustomStartTime,
            defaultCustomEndTime,
        )
    }

    // 日程表单：与课程表单同时存在、互不回写。切到日程分段只是换一屏内容，
    // 课程那边填了一半的字段留在 form 里，切回去还在。
    val agendaForm = remember(openKey) {
        AgendaFormState(
            item = editingAgenda,
            defaultDate = defaultDate ?: todayLocalDate(),
            defaultStartTime = defaultCustomStartTime,
            defaultEndTime = defaultCustomEndTime,
            newExam = newExam,
        )
    }
    // 考试复用日程表单，但不参与「课程 / 日程」切换。
    val isExam = agendaForm.isExam
    val agendaIsEdit = agendaForm.item != null
    var editorMode by remember(openKey) { mutableIntStateOf(if (agendaIsEdit || isExam) 1 else 0) }
    val isAgendaMode = editorMode == 1
    var showAgendaDateDialog by remember(openKey) { mutableStateOf(false) }
    var showAgendaTimeDialog by remember(openKey) { mutableStateOf(false) }
    // 提醒分两级：先选「不提醒 / 开始时 / 自定义」，自定义才进轮盘
    var showAgendaReminderMenu by remember(openKey) { mutableStateOf(false) }
    var showAgendaReminderDialog by remember(openKey) { mutableStateOf(false) }
    // 重复：主菜单选「不重复 / 每天…每年 / 自定义」，自定义另开一窗，窗内用下拉选规则
    var showAgendaRepeatMenu by remember(openKey) { mutableStateOf(false) }
    var showAgendaRepeatCustom by remember(openKey) { mutableStateOf(false) }
    // 结束重复：重复卡片里的第二行，点开是独立一窗
    var showAgendaRepeatEnd by remember(openKey) { mutableStateOf(false) }
    var showAgendaDeleteDialog by remember(openKey) { mutableStateOf(false) }
    var agendaTimeError by remember(openKey) { mutableStateOf(false) }
    // 提醒轮盘的暂存值：数字 + 单位（0=分钟 1=小时 2=天），确定才写回表单
    val initialReminder = remember(openKey) { reminderParts(agendaForm.reminderMinutes) }
    var agendaTempReminderValue by remember(openKey) { mutableIntStateOf(initialReminder.first) }
    var agendaTempReminderUnit by remember(openKey) { mutableIntStateOf(initialReminder.second) }
    // 轮盘只从菜单的「自定义」进：菜单先收起，暂存值按当前值预置
    val openReminderWheel: () -> Unit = {
        val parts = reminderParts(agendaForm.reminderMinutes)
        agendaTempReminderValue = parts.first
        agendaTempReminderUnit = parts.second
        showAgendaReminderMenu = false
        showAgendaReminderDialog = true
    }
    var agendaTempStartHour by remember(openKey) { mutableIntStateOf(parseTimeHour(agendaForm.startTime)) }
    var agendaTempStartMinute by remember(openKey) { mutableIntStateOf(parseTimeMinute(agendaForm.startTime)) }
    var agendaTempEndHour by remember(openKey) { mutableIntStateOf(parseTimeHour(agendaForm.endTime)) }
    var agendaTempEndMinute by remember(openKey) { mutableIntStateOf(parseTimeMinute(agendaForm.endTime)) }

    // 自定义上课时间弹窗暂存值（只在时间弹窗内被读取）
    var showTimeDialog by remember(openKey) { mutableStateOf(false) }
    var timeError by remember(openKey) { mutableStateOf(false) }
    val initialCustomStart = course?.customStartTime ?: defaultCustomStartTime
    val initialCustomEnd = course?.customEndTime ?: defaultCustomEndTime
    var tempStartHour by remember(openKey) { mutableIntStateOf(parseTimeHour(initialCustomStart)) }
    var tempStartMinute by remember(openKey) { mutableIntStateOf(parseTimeMinute(initialCustomStart)) }
    var tempEndHour by remember(openKey) { mutableIntStateOf(parseTimeHour(initialCustomEnd)) }
    var tempEndMinute by remember(openKey) { mutableIntStateOf(parseTimeMinute(initialCustomEnd)) }

    // 勾选自定义时间时自动从节次时间预填
    LaunchedEffect(form.isCustomTime) {
        if (form.isCustomTime && form.customStartTime.isBlank() && form.customEndTime.isBlank()) {
            val sectionStart = sectionTimes[form.startSection]?.split("-")?.firstOrNull()?.trim()
            val sectionEnd = sectionTimes[form.endSection]?.split("-")?.lastOrNull()?.trim()
            if (sectionStart != null && sectionEnd != null) {
                form.customStartTime = sectionStart
                form.customEndTime = sectionEnd
                tempStartHour = parseTimeHour(sectionStart)
                tempStartMinute = parseTimeMinute(sectionStart)
                tempEndHour = parseTimeHour(sectionEnd)
                tempEndMinute = parseTimeMinute(sectionEnd)
            }
        }
    }

    // 添加时可以多选几天：冲突按天各查一遍，不能只查其中一天
    var conflictHints by remember { mutableStateOf<List<Pair<Int, CourseConflictHint>>>(emptyList()) }
    LaunchedEffect(
        form.selectedDays.toSet(),
        form.startSection,
        form.endSection,
        form.isCustomTime,
        form.customStartTime,
        form.customEndTime,
        course?.id,
        form.selectedWeeks.toSet(),
    ) {
        val startTime = if (form.isCustomTime) form.customStartTime.ifBlank { null } else null
        val endTime = if (form.isCustomTime) form.customEndTime.ifBlank { null } else null
        conflictHints = form.selectedDays.sorted().flatMap { day ->
            getConflictHints(
                day,
                form.startSection,
                form.endSection,
                form.selectedWeeks.toSet(),
                listOfNotNull(course?.id).toSet(),
                startTime,
                endTime,
            ).map { day to it }
        }
    }

    val allWeeks = remember(totalWeeks) { (1..totalWeeks).toList() }
    val oddWeeks = remember(allWeeks) { allWeeks.filter { it % 2 == 1 } }
    val evenWeeks = remember(allWeeks) { allWeeks.filter { it % 2 == 0 } }

    // 仓储只返回「已选周次里真正重叠」的那几周；没选就是空集，自然不提示。
    // 选了多天就得标明是哪天，否则两条一模一样的提示分不清周几。
    val showHintDay = form.selectedDays.size > 1
    val conflictHintText = conflictHints.joinToString("\n") { (day, hint) ->
        val weeks = hint.weeks.sorted().joinToString("、")
        if (showHintDay) {
            SchedStr.overlapHintDay(CourseEditStr.dayLabels[day - 1](), hint.courseName, weeks)
        } else {
            SchedStr.overlapHint(hint.courseName, weeks)
        }
    }

    val contentSnapshot = remember(openKey, examCourses) { arrayOfNulls<Any?>(26) }
    val contentMustRecord: () -> Boolean = remember(contentScroll, contentSnapshot) {
        {
            val now = arrayOf<Any?>(
                form.name, form.classroom, form.teacher, form.note,
                form.selectedDays.hashCode(), form.startSection, form.endSection, form.selectedColor,
                form.isCustomTime, form.customStartTime, form.customEndTime,
                form.selectedWeeks.hashCode(), conflictHintText, isDark,
                // 日程模式换的是整屏内容，不并入比对的话玻璃采样层会停在上一屏
                editorMode, agendaForm.title, agendaForm.note, agendaForm.date,
                agendaForm.startTime, agendaForm.endTime, agendaForm.selectedColor,
                agendaForm.reminderMinutes, agendaForm.repeat,
                agendaForm.location, agendaForm.seat, agendaForm.linkedCourse,
            )
            val changed = !now.contentEquals(contentSnapshot)
            if (changed) now.copyInto(contentSnapshot)
            changed || contentRevealing || contentScroll.isScrollInProgress
        }
    }

    var showSectionDialog by remember { mutableStateOf(false) }
    var showColorDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var tempStartSection by remember(openKey) { mutableIntStateOf(defaultStartSection) }
    var tempEndSection by remember(openKey) { mutableIntStateOf(defaultEndSection) }
    // 初值无关紧要：每次打开调色板前都会用当前课程色重新赋值
    var customColor by remember { mutableStateOf(Color.Transparent) }

    val onConfirmClick: () -> Unit = {
        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
        if (isAgendaMode) {
            val title = agendaForm.title.trim().truncateAgendaTitle()
            when {
                title.isEmpty() -> showToast(if (isExam) CampusStr.enterSubject() else AgendaStr.enterTitle())
                !agendaForm.acceptsTimeRange() -> showToast(agendaForm.timeErrorText())
                else -> {
                    val item = AgendaItem(
                        id = agendaForm.item?.id ?: randomUuidV4(),
                        title = title,
                        date = agendaForm.dateValue().toString(),
                        startTime = agendaForm.startTime,
                        endTime = agendaForm.endTime,
                        location = agendaForm.location.trim().truncateAgendaLocation(),
                        note = agendaForm.note.trim().truncateNote(),
                        color = agendaForm.selectedColor,
                        reminderMinutes = agendaForm.reminderMinutes,
                        repeat = if (isExam) null else agendaForm.repeat,
                        exam = agendaForm.examForSave(examCourses),
                        lastModified = Clock.System.now().toEpochMilliseconds(),
                    )
                    dismissKeyboard()
                    // 日程要落进系统日历（提醒只能挂在日历事件上）：没授权就先要，拒了就不存。
                    // 收键盘放在申请之前 —— 系统权限框弹出时键盘还托着会遮住对话框。
                    if (AgendaCalendarBridge.supported && !AgendaCalendarBridge.hasPermission()) {
                        AgendaCalendarBridge.requestPermission { granted ->
                            if (granted) {
                                onAgendaConfirm(item)
                                onDismiss()
                            } else {
                                showToast(
                                    if (isExam) CampusStr.calendarPermissionRequired()
                                    else AgendaStr.calendarPermissionRequired()
                                )
                            }
                        }
                    } else {
                        onAgendaConfirm(item)
                        onDismiss()
                    }
                }
            }
        } else if (form.name.isBlank()) {
            showToast(CourseEditStr.enterCourseName())
        } else if (form.selectedDays.isEmpty()) {
            showToast(CourseEditStr.selectCourseDay())
        } else if (form.selectedWeeks.isEmpty()) {
            showToast(CourseEditStr.selectCourseWeeks())
        } else if (form.startSection <= form.endSection) {
            val sortedWeeks = form.selectedWeeks.sorted()
            val minWeek = sortedWeeks.first()
            val maxWeek = sortedWeeks.last()
            val (weekType, weeksToSave) = deriveWeekFields(form.selectedWeeks.toSet())

            // 备注框写的是「所有周」那条。文本一改就等于重设全部周备注，
            // 详情弹窗里按周写的单周备注一并清掉；没改则原样保留。
            val newNote = form.note.trim().truncateNote()
            val noteChanged = newNote != (course?.note ?: "")

            // 添加时选中几天就落几行（一天一行，便于一次把同一门课铺到多天）；
            // 编辑时只有一天，沿用原 id 与课表归属，不涉及任何合并／拆行。
            val courses = form.selectedDays.sorted().map { day ->
                Course(
                    id = course?.id ?: randomUuidV4(),
                    name = form.name.trim(),
                    classroom = form.classroom.trim(),
                    teacher = form.teacher.trim(),
                    dayOfWeek = day,
                    startSection = form.startSection,
                    endSection = form.endSection,
                    startWeek = minWeek,
                    endWeek = maxWeek,
                    weekType = weekType,
                    colorRes = form.selectedColor,
                    selectedWeeks = weeksToSave,
                    scheduleId = course?.scheduleId ?: "",
                    isCustomTime = form.isCustomTime,
                    customStartTime = if (form.isCustomTime) form.customStartTime else null,
                    customEndTime = if (form.isCustomTime) form.customEndTime else null,
                    note = newNote,
                    weekNotes = if (noteChanged) emptyMap() else course?.weekNotes ?: emptyMap(),
                )
            }

            // 先收键盘再回调：onConfirm 之后弹窗就开始关闭动画，晚一步键盘会托在动画上
            dismissKeyboard()
            courses.forEach(onConfirm)
            onDismiss()
        }
    }
    val isTablet = isTabletWidth()
    val sheetTitle = when {
        isExam -> if (agendaIsEdit) CampusStr.editExam() else CampusStr.addExam()
        isAgendaMode -> if (agendaIsEdit) AgendaStr.editAgenda() else AgendaStr.addAgenda()
        isEdit -> CourseEditStr.editCourse()
        else -> CourseEditStr.addCourse()
    }

    // 只有时间轴新建普通安排才有「课程 / 日程」二选一。
    val typeSwitchVisible = showTypeSwitch && !isEdit && !agendaIsEdit && !isExam

    val sheetHeader: (@Composable () -> Unit)? = if (typeSwitchVisible) {
        {
            val switchBackdrop = LocalSheetContentBackdrop.current ?: liquidGlassBackdrop
            if (switchBackdrop != null) {
                SegmentedControl(
                    options = listOf(AgendaStr.typeCourse(), AgendaStr.typeAgenda()),
                    selectedIndex = editorMode,
                    onSelect = { editorMode = it },
                    backdrop = switchBackdrop,
                    surfaceAlpha = LocalSheetTopBarMaterial.current.backdropAlpha,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                )
            }
        }
    } else {
        null
    }

    // 平板与手机两套 sheet 壳子只有尺寸与边距不同，内容是同一份
    val sheetContent: @Composable () -> Unit = {
        AddCourseDialogContent(
            topInset = (if (isTablet) 56.dp else 58.dp) + SheetContentTopGap +
                if (typeSwitchVisible) {
                    SheetHeaderTopPadding + SegmentedControlDefaults.ContainerHeight + 12.dp
                } else {
                    0.dp
                },
            isEdit = isEdit,
            isDark = isDark,
            form = form,
            contentScroll = contentScroll,
            totalWeeks = totalWeeks,
            selectableWeeks = allWeeks,
            selectableOddWeeks = oddWeeks,
            selectableEvenWeeks = evenWeeks,
            conflictHintText = conflictHintText,
            mode = editorMode,
            agendaForm = agendaForm,
            examCourses = examCourses,
            onShowAgendaDateDialog = { showAgendaDateDialog = true },
            onShowAgendaTimeDialog = {
                agendaTempStartHour = parseTimeHour(agendaForm.startTime)
                agendaTempStartMinute = parseTimeMinute(agendaForm.startTime)
                agendaTempEndHour = parseTimeHour(agendaForm.endTime)
                agendaTempEndMinute = parseTimeMinute(agendaForm.endTime)
                agendaTimeError = false
                showAgendaTimeDialog = true
            },
            onShowAgendaReminderMenu = { showAgendaReminderMenu = true },
            onShowAgendaRepeatMenu = { showAgendaRepeatMenu = true },
            onShowAgendaRepeatEnd = { showAgendaRepeatEnd = true },
            onAgendaDeleteClick = { showAgendaDeleteDialog = true },
            onShowSectionDialog = {
                tempStartSection = form.startSection
                tempEndSection = form.endSection
                showSectionDialog = true
            },
            onShowColorDialog = {
                customColor = Color(form.selectedColor)
                showColorDialog = true
            },
            onShowAgendaColorDialog = {
                customColor = Color(agendaForm.selectedColor)
                showColorDialog = true
            },
            onShowTimeDialog = {
                tempStartHour = parseTimeHour(form.customStartTime)
                tempStartMinute = parseTimeMinute(form.customStartTime)
                tempEndHour = parseTimeHour(form.customEndTime)
                tempEndMinute = parseTimeMinute(form.customEndTime)
                timeError = false
                showTimeDialog = true
            },
            onDeleteClick = { showDeleteDialog = true },
        )
    }

    if (isTablet) {
        BlurBottomSheetTablet(
            show = show,
            title = sheetTitle,
            dimBackground = true,
            liquidGlassBackdrop = liquidGlassBackdrop,
            onDismissRequest = dismissSheet,
            header = sheetHeader,
            headerTopPadding = SheetHeaderTopPadding,
            onSheetContentBackdropCreated = { sheetContentBackdropHolder.value = it },
            contentRecordKey = true,
            contentMustRecord = contentMustRecord,
            startAction = {
                val material = LocalSheetTopBarMaterial.current
                IconButton(
                    onClick = {
                        dismissSheet()
                    },
                    backdrop = LocalSheetContentBackdrop.current ?: liquidGlassBackdrop!!,
                    icon = NexioIcons.Normal.Close,
                    contentDescription = CommonStr.close(),
                    modifier = Modifier.padding(start = 16.dp),
                    iconSize = 24.dp,
                    backdropAlpha = material.backdropAlpha,
                    shadowAlpha = material.shadowAlpha,
                )
            },
            endAction = {
                val material = LocalSheetTopBarMaterial.current
                IconButton(
                    onClick = onConfirmClick,
                    backdrop = LocalSheetContentBackdrop.current ?: liquidGlassBackdrop!!,
                    icon = NexioIcons.Ok,
                    contentDescription = CommonStr.ok(),
                    modifier = Modifier.padding(end = 16.dp),
                    iconSize = 25.dp,
                    backdropAlpha = material.backdropAlpha,
                    shadowAlpha = material.shadowAlpha,
                )
            },
        ) {
            sheetContent()
        }
    } else {
        BlurBottomSheet(
            show = show,
            title = sheetTitle,
            dimBackground = true,
            liquidGlassBackdrop = liquidGlassBackdrop,
            onDismissRequest = dismissSheet,
            header = sheetHeader,
            headerTopPadding = SheetHeaderTopPadding,
            isAlwaysExpanded = true,
            onSheetContentBackdropCreated = { sheetContentBackdropHolder.value = it },
            contentRecordKey = true,
            contentMustRecord = contentMustRecord,
            startAction = {
                val material = LocalSheetTopBarMaterial.current
                IconButton(
                    onClick = {
                        dismissSheet()
                    },
                    backdrop = LocalSheetContentBackdrop.current ?: liquidGlassBackdrop!!,
                    icon = NexioIcons.Normal.Close,
                    contentDescription = CommonStr.close(),
                    modifier = Modifier.padding(start = 18.dp),
                    iconSize = 24.dp,
                    backdropAlpha = material.backdropAlpha,
                    shadowAlpha = material.shadowAlpha,
                )
            },
            endAction = {
                val material = LocalSheetTopBarMaterial.current
                IconButton(
                    onClick = onConfirmClick,
                    backdrop = LocalSheetContentBackdrop.current ?: liquidGlassBackdrop!!,
                    icon = NexioIcons.Ok,
                    contentDescription = CommonStr.ok(),
                    modifier = Modifier.padding(end = 18.dp),
                    iconSize = 25.dp,
                    backdropAlpha = material.backdropAlpha,
                    shadowAlpha = material.shadowAlpha,
                )
            },
        ) {
            sheetContent()
        }
    }

    OverlayDialog(
        title = CourseEditStr.deleteCourse(),
        summary = CourseEditStr.deleteCourseConfirm(course?.name),
        show = showDeleteDialog,
        onDismissRequest = { showDeleteDialog = false },
        liquidGlassBackdrop = sheetContentBackdropHolder.value ?: liquidGlassBackdrop
    ) {
        AppNexioTheme(colors = appDialogColors) {
            CompositionLocalProvider(LocalForcedDarkTheme provides isDark) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FlatTextButton(
                        text = CommonStr.cancel(),
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            showDeleteDialog = false
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FlatTextButton(
                        text = CommonStr.delete(),
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            course?.id?.let { onDelete(it) }
                            showDeleteDialog = false
                            dismissSheet()
                        },
                        textColor = Color(0xFFF44336),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    OverlayDialog(
        title = CourseEditStr.selectSectionTitle(),
        show = showSectionDialog,
        onDismissRequest = { showSectionDialog = false },
        liquidGlassBackdrop = sheetContentBackdropHolder.value ?: liquidGlassBackdrop,
    ) {
        AppNexioTheme(colors = appDialogColors) {
            CompositionLocalProvider(LocalForcedDarkTheme provides isDark) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = CourseEditStr.start(),
                                style = NexioTheme.textStyles.footnote1,
                                color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                            )
                            // 结束 >= 开始 的夹取在同一快照里同步完成，省掉一帧延迟
                            NumberPicker(
                                value = tempStartSection,
                                onValueChange = {
                                    tempStartSection = it
                                    if (tempEndSection < it) tempEndSection = it
                                },
                                // 三段节数被调成 0 时总节数为 0，空区间会让 NumberPicker 直接崩
                                range = 1..totalSections.coerceAtLeast(1),
                                visibleItemCount = 3,
                                itemHeight = 50.dp
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = CourseEditStr.end(),
                                style = NexioTheme.textStyles.footnote1,
                                color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                            )
                            // 范围固定，拖动"开始"时不再反复重建本滚轮
                            NumberPicker(
                                value = tempEndSection,
                                onValueChange = { tempEndSection = it },
                                range = 1..totalSections.coerceAtLeast(1),
                                visibleItemCount = 3,
                                itemHeight = 50.dp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showSectionDialog = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                if (tempStartSection <= tempEndSection) {
                                    form.startSection = tempStartSection
                                    form.endSection = tempEndSection
                                }
                                showSectionDialog = false
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    OverlayDialog(
        title = CourseEditStr.selectTimeTitle(),
        show = showTimeDialog,
        onDismissRequest = { showTimeDialog = false },
        liquidGlassBackdrop = sheetContentBackdropHolder.value ?: liquidGlassBackdrop,
    ) {
        AppNexioTheme(colors = appDialogColors) {
            CompositionLocalProvider(LocalForcedDarkTheme provides isDark) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimeRangePickerGroup(
                        startHour = tempStartHour,
                        startMinute = tempStartMinute,
                        endHour = tempEndHour,
                        endMinute = tempEndMinute,
                        onStartHourChange = { tempStartHour = it; timeError = false },
                        onStartMinuteChange = { tempStartMinute = it; timeError = false },
                        onEndHourChange = { tempEndHour = it; timeError = false },
                        onEndMinuteChange = { tempEndMinute = it; timeError = false }
                    )
                    if (timeError) {
                        Text(
                            text = CourseEditStr.timeSameError(),
                            style = NexioTheme.textStyles.footnote1,
                            color = Color(0xFFF44336),
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showTimeDialog = false
                                timeError = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                val startMinutes = tempStartHour * 60 + tempStartMinute
                                val endMinutes = tempEndHour * 60 + tempEndMinute
                                // 结束不晚于开始按跨午夜处理（次日结束），只有起止完全相同才是无效输入
                                if (startMinutes != endMinutes) {
                                    form.customStartTime =
                                        formatTime(tempStartHour, tempStartMinute)
                                    form.customEndTime = formatTime(tempEndHour, tempEndMinute)
                                    timeError = false
                                    showTimeDialog = false
                                } else {
                                    timeError = true
                                }
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    OverlayDialog(
        title = CourseEditStr.selectColorTitle(),
        show = showColorDialog,
        onDismissRequest = { showColorDialog = false },
        liquidGlassBackdrop = sheetContentBackdropHolder.value ?: liquidGlassBackdrop,
    ) {
        AppNexioTheme(colors = appDialogColors) {
            CompositionLocalProvider(LocalForcedDarkTheme provides isDark) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ColorPalette(
                        color = customColor,
                        onColorChanged = { customColor = it },
                        cornerRadius = 20.dp,
                        indicatorRadius = 12.dp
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
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showColorDialog = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                // 调色板共用：按当前分段写回各自表单
                                val packed =
                                    (customColor.alpha * 255).toInt().toLong() shl 24 or
                                            ((customColor.red * 255).toInt().toLong() shl 16) or
                                            ((customColor.green * 255).toInt().toLong() shl 8) or
                                            (customColor.blue * 255).toInt().toLong()
                                if (isAgendaMode) {
                                    agendaForm.selectedColor = packed
                                } else {
                                    form.selectedColor = packed
                                }
                                showColorDialog = false
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    // ── 日程的日期 / 时间 / 删除 ──
    OverlayDialog(
        show = showAgendaDateDialog,
        onDismissRequest = { showAgendaDateDialog = false },
        insideMargin = DpSize(12.dp, 10.dp),
        liquidGlassBackdrop = sheetContentBackdropHolder.value ?: liquidGlassBackdrop,
    ) {
        AppNexioTheme(colors = appDialogColors) {
            CompositionLocalProvider(LocalForcedDarkTheme provides isDark) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 单日模式：点一下即选中并收起，不做「确定」二次确认
                    DateRangeCalendar(
                        selectedStart = agendaForm.dateValue(),
                        selectedEnd = agendaForm.dateValue(),
                        mode = CalendarMode.Single,
                        resetKey = showAgendaDateDialog,
                        strings = agendaCalendarStrings(),
                        modifier = Modifier.fillMaxWidth(),
                        onRangeSelected = { start, _ ->
                            agendaForm.date = start.toString()
                            showAgendaDateDialog = false
                        },
                    )
                }
            }
        }
    }

    OverlayDialog(
        title = AgendaStr.time(),
        show = showAgendaTimeDialog,
        onDismissRequest = { showAgendaTimeDialog = false },
        liquidGlassBackdrop = sheetContentBackdropHolder.value ?: liquidGlassBackdrop,
    ) {
        AppNexioTheme(colors = appDialogColors) {
            CompositionLocalProvider(LocalForcedDarkTheme provides isDark) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimeRangePickerGroup(
                        startHour = agendaTempStartHour,
                        startMinute = agendaTempStartMinute,
                        endHour = agendaTempEndHour,
                        endMinute = agendaTempEndMinute,
                        onStartHourChange = { agendaTempStartHour = it; agendaTimeError = false },
                        onStartMinuteChange = { agendaTempStartMinute = it; agendaTimeError = false },
                        onEndHourChange = { agendaTempEndHour = it; agendaTimeError = false },
                        onEndMinuteChange = { agendaTempEndMinute = it; agendaTimeError = false },
                        // 日程是「几点几分」的真实时刻，分钟逐格选（课程自定义时间仍 5 分一档）
                        minuteStep = AgendaMinuteStep,
                    )
                    if (agendaTimeError) {
                        Text(
                            text = agendaForm.timeErrorText(),
                            style = NexioTheme.textStyles.footnote1,
                            color = NexioTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showAgendaTimeDialog = false
                                agendaTimeError = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                val start = formatTime(agendaTempStartHour, agendaTempStartMinute)
                                val end = formatTime(agendaTempEndHour, agendaTempEndMinute)
                                if (agendaForm.acceptsTimeRange(start, end)) {
                                    agendaForm.startTime = start
                                    agendaForm.endTime = end
                                    agendaTimeError = false
                                    showAgendaTimeDialog = false
                                } else {
                                    agendaTimeError = true
                                }
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    // 提醒选择菜单：前两项是「选一个」的互斥项，用勾选；第三项要进下一级，用箭头。
    // 「不提醒」独占一张卡 —— 它与下面两项不是同类：那两项都在回答「提前多久」。
    OverlayDialog(
        title = AgendaStr.reminder(),
        show = showAgendaReminderMenu,
        onDismissRequest = { showAgendaReminderMenu = false },
        liquidGlassBackdrop = sheetContentBackdropHolder.value ?: liquidGlassBackdrop,
    ) {
        AppNexioTheme(colors = appDialogColors) {
            CompositionLocalProvider(LocalForcedDarkTheme provides isDark) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Card(modifier = Modifier.fillMaxWidth(), colors = dialogCardColors()) {
                        ReminderChoiceRow(
                            title = AgendaStr.reminderOff(),
                            selected = agendaForm.reminderMinutes == null,
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                agendaForm.reminderMinutes = null
                                showAgendaReminderMenu = false
                            },
                        )
                    }
                    Card(modifier = Modifier.fillMaxWidth(), colors = dialogCardColors()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ReminderChoiceRow(
                                title = agendaReminderText(0, isExam),
                                selected = agendaForm.reminderMinutes == 0,
                                onClick = {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                    agendaForm.reminderMinutes = 0
                                    showAgendaReminderMenu = false
                                },
                            )
                            ArrowPreference(
                                title = AgendaStr.reminderCustom(),
                                endActions = {
                                    // 已设了自定义值就显示出来，不然这一行看不出当前是多久
                                    val custom = agendaForm.reminderMinutes
                                    if (custom != null && custom != 0) {
                                        Text(
                                            text = agendaReminderText(custom),
                                            fontSize = 14.5.sp,
                                            color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                            textAlign = TextAlign.End,
                                        )
                                    }
                                },
                                onClick = openReminderWheel,
                            )
                        }
                    }
                }
            }
        }
    }

    OverlayDialog(
        title = AgendaStr.reminder(),
        show = showAgendaReminderDialog,
        onDismissRequest = { showAgendaReminderDialog = false },
        liquidGlassBackdrop = sheetContentBackdropHolder.value ?: liquidGlassBackdrop,
    ) {
        AppNexioTheme(colors = appDialogColors) {
            CompositionLocalProvider(LocalForcedDarkTheme provides isDark) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 左数字、右单位：两个轮盘都换档，范围随单位变（分钟 60 档、小时 24 档、天 30 档）
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NumberPicker(
                            value = agendaTempReminderValue,
                            onValueChange = { agendaTempReminderValue = it },
                            range = reminderValueRange(agendaTempReminderUnit),
                            visibleItemCount = 3,
                            itemHeight = 60.dp,
                            label = { it.toString() },
                            wrapAround = true,
                            textStyle = NexioTheme.textStyles.title2,
                            modifier = Modifier.weight(1f)
                        )
                        NumberPicker(
                            value = agendaTempReminderUnit,
                            onValueChange = { unit ->
                                // 换单位时把数字夹回新档位：59 分钟切到「小时」不能留成 59 小时
                                agendaTempReminderUnit = unit
                                agendaTempReminderValue =
                                    agendaTempReminderValue.coerceIn(reminderValueRange(unit))
                            },
                            range = 0..2,
                            visibleItemCount = 3,
                            itemHeight = 60.dp,
                            label = { reminderUnitLabel(it) },
                            wrapAround = true,
                            textStyle = NexioTheme.textStyles.title2,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // 「不提醒」在上一级菜单里，这里只管提前多久
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlatTextButton(
                            text = CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showAgendaReminderDialog = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FlatTextButton(
                            text = CommonStr.ok(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                agendaForm.reminderMinutes = reminderTotalMinutes(
                                    agendaTempReminderValue, agendaTempReminderUnit
                                )
                                showAgendaReminderDialog = false
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    // 重复菜单：不重复 / 每天…每年 / 自定义（另开一窗，窗内再选具体规则与参数）。
    // 与提醒同一套二级结构：先关上一层再开下一层，避免两层玻璃叠着采样。
    AgendaRepeatMenuDialog(
        show = showAgendaRepeatMenu,
        form = agendaForm,
        isDark = isDark,
        backdrop = sheetContentBackdropHolder.value ?: liquidGlassBackdrop,
        onDismiss = { showAgendaRepeatMenu = false },
        onOpenCustom = {
            showAgendaRepeatMenu = false
            showAgendaRepeatCustom = true
        },
    )

    AgendaRepeatCustomDialog(
        show = showAgendaRepeatCustom,
        form = agendaForm,
        isDark = isDark,
        backdrop = sheetContentBackdropHolder.value ?: liquidGlassBackdrop,
        onDismiss = { showAgendaRepeatCustom = false },
    )

    AgendaRepeatEndDialog(
        show = showAgendaRepeatEnd,
        form = agendaForm,
        isDark = isDark,
        backdrop = sheetContentBackdropHolder.value ?: liquidGlassBackdrop,
        onDismiss = { showAgendaRepeatEnd = false },
    )

    OverlayDialog(
        title = if (isExam) CampusStr.deleteExam() else AgendaStr.deleteAgenda(),
        summary = AgendaStr.deleteAgendaConfirm(agendaForm.item?.title.orEmpty()),
        show = showAgendaDeleteDialog,
        onDismissRequest = { showAgendaDeleteDialog = false },
        liquidGlassBackdrop = sheetContentBackdropHolder.value ?: liquidGlassBackdrop,
    ) {
        AppNexioTheme(colors = appDialogColors) {
            CompositionLocalProvider(LocalForcedDarkTheme provides isDark) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FlatTextButton(
                        text = CommonStr.cancel(),
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            showAgendaDeleteDialog = false
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FlatTextButton(
                        text = CommonStr.delete(),
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            agendaForm.item?.id?.let { onAgendaDelete(it) }
                            showAgendaDeleteDialog = false
                            dismissSheet()
                        },
                        textColor = Color(0xFFF44336),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** 日程日历的文案：与调休日历同一套「周一开始 + 年月标题」。 */
private fun agendaCalendarStrings(): CalendarStrings = CalendarStrings(
    weekdayLabels = CourseEditStr.dayLabels.map { it() },
    monthTitle = { y, m -> AgendaStr.yearMonth(y, m) },
    previousMonthContentDescription = AgendaStr.prevMonth(),
    nextMonthContentDescription = AgendaStr.nextMonth(),
    pickDateLabel = AgendaStr.date(),
    formatDate = { date -> agendaDateText(date) },
)

@Composable
private fun AddCourseDialogContent(
    isEdit: Boolean,
    isDark: Boolean,
    form: AddCourseFormState,
    contentScroll: ScrollState,
    totalWeeks: Int,
    selectableWeeks: List<Int>,
    selectableOddWeeks: List<Int>,
    selectableEvenWeeks: List<Int>,
    conflictHintText: String,
    /** 顶部常驻层（标题栏 + 分段控件）占掉的高度，滚动内容要让开 */
    topInset: Dp,
    /** 0 = 课程，1 = 日程 */
    mode: Int,
    agendaForm: AgendaFormState,
    examCourses: List<Course>,
    onShowAgendaDateDialog: () -> Unit,
    onShowAgendaTimeDialog: () -> Unit,
    /** 提醒：点开的是「不提醒 / 开始时 / 自定义」的选择菜单，不是轮盘。 */
    onShowAgendaReminderMenu: () -> Unit,
    /** 重复：点开「不重复 / 每天…每年 / 自定义」的选择菜单。 */
    onShowAgendaRepeatMenu: () -> Unit,
    /** 结束重复：点开「永不 / 时间 / 次数」的独立弹窗。 */
    onShowAgendaRepeatEnd: () -> Unit,
    onAgendaDeleteClick: () -> Unit,
    onShowSectionDialog: () -> Unit,
    onShowTimeDialog: () -> Unit,
    onShowColorDialog: () -> Unit,
    /** 日程颜色走同一调色板，暂存值从日程表单取 */
    onShowAgendaColorDialog: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val isTablet = isTabletWidth()

    // rememberUpdatedState 保证稳定引用 + 调用时拿到最新 lambda（remember{} 会冻结旧值）
    val stableOnShowSectionDialog by rememberUpdatedState(onShowSectionDialog)
    val stableOnShowTimeDialog by rememberUpdatedState(onShowTimeDialog)
    val stableOnShowColorDialog by rememberUpdatedState(onShowColorDialog)
    val stableOnDeleteClick by rememberUpdatedState(onDeleteClick)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .scrollEdge(contentScroll)
            .scrollEndHaptic(
                hapticFeedbackType = HapticFeedbackType.TextHandleMove
            )
            .verticalScroll(contentScroll)
            .padding(start = 16.dp, end = 16.dp)
            .sheetContentBottomInset(isTablet, phoneExtra = 65.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(modifier = Modifier.height(topInset))

        if (mode == 1) {
            // 日程：日期 + 起止时间 + 名称备注。不出现周次、节次、教室、教师 ——
            // 那几项都属于「课」，混进来只会让人以为日程也要选周。
            CardReveal(index = 0) {
                AgendaInfoCard(form = agendaForm, examCourses = examCourses)
            }
            CardReveal(index = 1) {
                AgendaScheduleCard(
                    form = agendaForm,
                    onShowDateDialog = onShowAgendaDateDialog,
                    onShowTimeDialog = onShowAgendaTimeDialog,
                )
            }
            var nextIndex = 2
            if (!agendaForm.isExam) {
                CardReveal(index = nextIndex++) {
                    AgendaRepeatCard(
                        form = agendaForm,
                        onShowRepeatMenu = onShowAgendaRepeatMenu,
                        onShowRepeatEnd = onShowAgendaRepeatEnd,
                    )
                }
            }
            // 提醒只在接了系统日历的平台上出现：它本质是日历事件上的 Reminders，应用不自己调度
            if (AgendaCalendarBridge.supported) {
                CardReveal(index = nextIndex++) {
                    AgendaReminderCard(
                        form = agendaForm,
                        onShowReminderDialog = onShowAgendaReminderMenu,
                    )
                }
            }
            // 日程也有卡片颜色，色板与课程同一套
            CardReveal(index = nextIndex++) {
                ColorCard(
                    title = if (agendaForm.isExam) CampusStr.examColor() else AgendaStr.color(),
                    isDark = isDark,
                    selectedColor = { agendaForm.selectedColor },
                    onSelectColor = { agendaForm.selectedColor = it },
                    onShowColorDialog = onShowAgendaColorDialog,
                )
            }
            if (agendaForm.item != null) {
                CardReveal(index = nextIndex) {
                    Button(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            onAgendaDeleteClick()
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
                            tint = Color(0xFFF44336)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (agendaForm.isExam) CampusStr.deleteExam() else AgendaStr.deleteAgenda(),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFF44336)
                        )
                    }
                }
            }
            return@Column
        }

        CardReveal(index = 0) {
            BasicInfoCard(
                isDark = isDark,
                form = form,
            )
        }

        CardReveal(index = 1) {
            WeekdayCard(
                isDark = isDark,
                form = form,
            )
        }

        CardReveal(index = 2) {
            SectionTimeCard(
                isDark = isDark,
                form = form,
                onShowTimeDialog = stableOnShowTimeDialog,
                onShowSectionDialog = stableOnShowSectionDialog,
            )
        }

        CardReveal(index = 3) {
            WeekSettingCard(
                isDark = isDark,
                form = form,
                totalWeeks = totalWeeks,
                selectableWeeks = selectableWeeks,
                selectableOddWeeks = selectableOddWeeks,
                selectableEvenWeeks = selectableEvenWeeks,
                conflictHintText = conflictHintText,
            )
        }

        CardReveal(index = 4) {
            ColorCard(
                title = CourseEditStr.courseColor(),
                isDark = isDark,
                selectedColor = { form.selectedColor },
                onSelectColor = { form.selectedColor = it },
                onShowColorDialog = stableOnShowColorDialog,
            )
        }

        if (isEdit) {
            CardReveal(index = 5) {
                Button(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        stableOnDeleteClick()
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
                        tint = Color(0xFFF44336)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        CommonStr.delete(),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFF44336)
                    )
                }
            }
        }
    }
}


/** 基本信息卡片：课程名称 / 地点 / 教师 文本框 */
@Composable
private fun BasicInfoCard(
    isDark: Boolean,
    form: AddCourseFormState,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(
            color = overlayCardColor(),
            contentColor = NexioTheme.colorScheme.onSurface
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 17.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = CourseEditStr.courseName(),
                    modifier = Modifier.weight(1f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = NexioTheme.colorScheme.onSurface
                )
                NativeTextField(
                    value = form.name,
                    onValueChange = { form.name = it },
                    modifier = Modifier.fillMaxWidth(0.65f),
                    hint = CourseEditStr.required(),
                    singleLine = true,
                    textAlign = TextAlign.End,
                    textStyle = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = CourseEditStr.location(),
                    modifier = Modifier.weight(1f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = NexioTheme.colorScheme.onSurface
                )
                NativeTextField(
                    value = form.classroom,
                    onValueChange = { form.classroom = it },
                    modifier = Modifier.fillMaxWidth(0.65f),
                    hint = CommonStr.notRequired(),
                    singleLine = true,
                    textAlign = TextAlign.End,
                    textStyle = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = CourseEditStr.teacher(),
                    modifier = Modifier.weight(1f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = NexioTheme.colorScheme.onSurface
                )
                NativeTextField(
                    value = form.teacher,
                    onValueChange = { form.teacher = it },
                    modifier = Modifier.fillMaxWidth(0.65f),
                    hint = CommonStr.notRequired(),
                    singleLine = true,
                    textAlign = TextAlign.End,
                    textStyle = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 17.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = NoteStr.noteLabel(),
                        modifier = Modifier.weight(1f),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = NexioTheme.colorScheme.onSurface
                    )
                    NativeTextField(
                        value = form.note,
                        onValueChange = { form.note = it.truncateNote() },
                        modifier = Modifier.fillMaxWidth(0.65f),
                        // 与地点/教师一致：备注也是非必填
                        hint = CommonStr.notRequired(),
                        singleLine = true,
                        textAlign = TextAlign.End,
                        textStyle = TextStyle(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}

/** 上课星期卡片：自定义时间勾选 + 星期多选行（点选 / 长按横滑） */
@Composable
private fun WeekdayCard(
    isDark: Boolean,
    form: AddCourseFormState,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(
            color = overlayCardColor(),
            contentColor = NexioTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 17.dp, horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 在 Row lambda 内读取，切换自定义时间只重组这一行
                val isCustomTime = form.isCustomTime
                Text(
                    text = CourseEditStr.classDay(),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = NexioTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Checkbox(
                    state = if (isCustomTime) ToggleableState.On else ToggleableState.Off,
                    onClick = { form.isCustomTime = !isCustomTime },
                    colors = dialogCheckboxColors(isDark),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = CourseEditStr.customTime(),
                    fontSize = 15.sp,
                    color = NexioTheme.colorScheme.onSurfaceVariantSummary
                )
            }
            // 添加：点选多天 / 长按横滑连续几天（与周次格子同一套手势）；编辑：只选一天
            WeekdayRangeSelectRow(
                selectedDays = form.selectedDays,
                isDark = isDark,
                multiSelect = form.multiSelect,
                onToggleDay = { form.toggleDay(it) },
                onReplaceDays = { form.replaceDays(it) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** 节次范围 / 上课时间卡片（勾选自定义时间后切换为时间选择） */
@Composable
private fun SectionTimeCard(
    isDark: Boolean,
    form: AddCourseFormState,
    onShowTimeDialog: () -> Unit,
    onShowSectionDialog: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(
            color = overlayCardColor(),
            contentColor = NexioTheme.colorScheme.onSurface
        )
    ) {
        // isCustomTime 只在 content lambda 内读：切换时不必重组 SectionTimeCard 本体
        CardExpand(visible = form.isCustomTime) {
            ArrowPreference(
                title = CourseEditStr.classTime(),
                endActions = {
                    Text(
                        text = "${form.customStartTime} - ${form.customEndTime}",
                        fontSize = 14.5.sp,
                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                        textAlign = TextAlign.End,
                    )
                },
                onClick = onShowTimeDialog,
            )
        }
        CardExpand(visible = !form.isCustomTime) {
            ArrowPreference(
                title = CourseEditStr.classPeriods(),
                endActions = {
                    Text(
                        text = CourseEditStr.periodsRange(form.startSection, form.endSection),
                        fontSize = 14.5.sp,
                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                        textAlign = TextAlign.End,
                    )
                },
                onClick = onShowSectionDialog,
            )
        }
    }
}

/** 周次设置卡片：全部/单周/双周勾选 + 周次网格 */
@Composable
private fun WeekSettingCard(
    isDark: Boolean,
    form: AddCourseFormState,
    totalWeeks: Int,
    selectableWeeks: List<Int>,
    selectableOddWeeks: List<Int>,
    selectableEvenWeeks: List<Int>,
    conflictHintText: String,
) {
    val noDaySelected = form.selectedDays.isEmpty()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (noDaySelected) 0.5f else 1f),
        colors = CardDefaults.defaultColors(
            color = overlayCardColor(),
            contentColor = NexioTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // derivedStateOf：结果不变时不通知读取方，点周次格子多数情况不触发整行复选框重组
            val allSelectableSelected by remember(selectableWeeks) {
                derivedStateOf { selectableWeeks.isNotEmpty() && selectableWeeks.all { it in form.selectedWeeks } }
            }
            val allSelectableOddSelected by remember(selectableOddWeeks) {
                derivedStateOf { selectableOddWeeks.all { it in form.selectedWeeks } }
            }
            val allSelectableEvenSelected by remember(selectableEvenWeeks) {
                derivedStateOf { selectableEvenWeeks.all { it in form.selectedWeeks } }
            }
            val someSelectableOddSelected by remember(selectableOddWeeks) {
                derivedStateOf { selectableOddWeeks.any { it in form.selectedWeeks } }
            }
            val someSelectableEvenSelected by remember(selectableEvenWeeks) {
                derivedStateOf { selectableEvenWeeks.any { it in form.selectedWeeks } }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 必须在 Row lambda 内算：放外层会把派生态读取抬到整卡作用域
                val hasMixedSelection = someSelectableOddSelected && someSelectableEvenSelected
                Text(
                    text = CourseEditStr.classWeeks(),
                    modifier = Modifier.weight(1f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = NexioTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            state = if (allSelectableSelected) ToggleableState.On else ToggleableState.Off,
                            onClick = if (noDaySelected) null else {
                                {
                                    if (allSelectableSelected) {
                                        form.selectedWeeks.clear()
                                    } else {
                                        form.selectedWeeks.clear()
                                        form.selectedWeeks.addAll(selectableWeeks)
                                    }
                                }
                            },
                            colors = dialogCheckboxColors(isDark),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = CourseEditStr.all(),
                            fontSize = 15.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            state = when {
                                hasMixedSelection -> ToggleableState.Off
                                allSelectableOddSelected -> ToggleableState.On
                                someSelectableOddSelected -> ToggleableState.Indeterminate
                                else -> ToggleableState.Off
                            },
                            onClick = if (noDaySelected) null else {
                                {
                                    // 必须在 clear 之前判断：先 clear 会让 allSelectableOddSelected 变 false
                                    if (hasMixedSelection || !allSelectableOddSelected) {
                                        form.selectedWeeks.clear()
                                        form.selectedWeeks.addAll(selectableOddWeeks)
                                    } else {
                                        form.selectedWeeks.clear()
                                    }
                                }
                            },
                            colors = dialogCheckboxColors(isDark),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = CourseEditStr.oddWeeks(),
                            fontSize = 15.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            state = when {
                                hasMixedSelection -> ToggleableState.Off
                                allSelectableEvenSelected -> ToggleableState.On
                                someSelectableEvenSelected -> ToggleableState.Indeterminate
                                else -> ToggleableState.Off
                            },
                            onClick = if (noDaySelected) null else {
                                {
                                    if (hasMixedSelection || !allSelectableEvenSelected) {
                                        form.selectedWeeks.clear()
                                        form.selectedWeeks.addAll(selectableEvenWeeks)
                                    } else {
                                        form.selectedWeeks.clear()
                                    }
                                }
                            },
                            colors = dialogCheckboxColors(isDark),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = CourseEditStr.evenWeeks(),
                            fontSize = 15.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 支持按住滑动选择连续区间
            WeekRangeSelectGrid(
                totalWeeks = totalWeeks,
                selectedWeeks = form.selectedWeeks.toSet(),
                enabled = !noDaySelected,
                isDark = isDark,
                onToggleWeek = { week ->
                    if (week in form.selectedWeeks) form.selectedWeeks.remove(week)
                    else form.selectedWeeks.add(week)
                },
                onReplaceWeeks = { weeks ->
                    form.selectedWeeks.clear()
                    form.selectedWeeks.addAll(weeks)
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (conflictHintText.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = conflictHintText,
                    fontSize = 12.sp,
                    color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

/** 颜色选择卡片：课程与日程共用一套色板，只有标题不同 */
@Composable
private fun ColorCard(
    title: String,
    isDark: Boolean,
    /** 读成 lambda：色块各自订阅，换色只重组那一格 */
    selectedColor: () -> Long,
    onSelectColor: (Long) -> Unit,
    onShowColorDialog: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(
            color = overlayCardColor(),
            contentColor = NexioTheme.colorScheme.onSurface
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp, horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = NexioTheme.colorScheme.onSurface
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val colorColumns = 6
                val allColors = remember { Course.courseColors }
                val totalItems = remember(allColors) { allColors.size + 1 }
                val colorRows = remember(
                    totalItems,
                    colorColumns
                ) { (totalItems + colorColumns - 1) / colorColumns }
                for (row in 0 until colorRows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (col in 0 until colorColumns) {
                            val colorIndex = row * colorColumns + col
                            if (colorIndex < allColors.size) {
                                ColorSwatch(
                                    color = allColors[colorIndex],
                                    selectedColor = selectedColor,
                                    onSelectColor = onSelectColor,
                                    isDark = isDark,
                                )
                            } else if (colorIndex == allColors.size) {
                                CustomColorSwatch(
                                    selectedColor = selectedColor,
                                    isDark = isDark,
                                    onShowColorDialog = onShowColorDialog,
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 预设颜色格子：内部订阅 selectedColor，切换颜色只重组本格 */
@Composable
private fun RowScope.ColorSwatch(
    color: Long,
    selectedColor: () -> Long,
    onSelectColor: (Long) -> Unit,
    isDark: Boolean,
) {
    val isSelected = color == selectedColor()
    val primaryColor = NexioTheme.colorScheme.primary
    val borderAlpha = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "borderAlpha"
    )
    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .pointerInput(color) {
                detectTapGestures { onSelectColor(color) }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .continuousBorder(
                    width = { if (borderAlpha.value > 0.001f) 2.dp else 0.dp },
                    color = { primaryColor.copy(alpha = borderAlpha.value) },
                    cornerRadius = 12.dp
                )
                .padding(4.dp)
                .continuousClip(8.dp)
                .background(Color(color).copy(alpha = if (isDark) 0.22f else 0.16f))
        )
    }
}

/** 自定义颜色格子（最后一个 "+"）：点击打开调色板 */
@Composable
private fun RowScope.CustomColorSwatch(
    selectedColor: () -> Long,
    isDark: Boolean,
    onShowColorDialog: () -> Unit,
) {
    val allColors = remember { Course.courseColors }
    val current = selectedColor()
    val isCustomColor = current !in allColors
    val hintColor = NexioTheme.colorScheme.onSurfaceVariantSummary
    val primaryColor = NexioTheme.colorScheme.primary
    val customBorderAlpha = animateFloatAsState(
        targetValue = if (isCustomColor) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "customBorderAlpha"
    )
    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectTapGestures { onShowColorDialog() }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .continuousBorder(
                    width = { if (customBorderAlpha.value > 0.001f) 2.dp else 0.dp },
                    color = { primaryColor.copy(alpha = customBorderAlpha.value) },
                    cornerRadius = 12.dp
                )
                .padding(4.dp)
                .continuousClip(8.dp)
                .background(
                    if (isCustomColor) Color(current).copy(alpha = if (isDark) 0.22f else 0.16f)
                    else if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!isCustomColor) {
                Icon(
                    imageVector = NexioIcons.Add,
                    contentDescription = CourseEditStr.customColorLabel(),
                    modifier = Modifier.size(18.dp),
                    tint = hintColor
                )
            }
        }
    }
}

/**
 * 时间段 时:分 双滚轮选择器。
 *
 * @param minuteStep 分钟档位间隔。日程要「几点几分」这种真实时刻，用 1（每分钟一档）；
 *   课程的自定义时间仍按 5 分钟一档的排课习惯用 5。
 */
@Composable
private fun TimeRangePickerGroup(
    startHour: Int,
    startMinute: Int,
    endHour: Int,
    endMinute: Int,
    onStartHourChange: (Int) -> Unit,
    onStartMinuteChange: (Int) -> Unit,
    onEndHourChange: (Int) -> Unit,
    onEndMinuteChange: (Int) -> Unit,
    minuteStep: Int = CourseMinuteStep,
) {
    // 起止各自的档位表：当前值若不在步长上（老数据 / 换过步长）也要补进去，
    // 否则滚轮显示的是相邻档位，与表单里真正存着的分钟数不是一回事。
    val startMinuteOptions = remember(minuteStep, startMinute) {
        minuteOptions(minuteStep, startMinute)
    }
    val endMinuteOptions = remember(minuteStep, endMinute) {
        minuteOptions(minuteStep, endMinute)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        NumberPicker(
            value = startHour,
            onValueChange = onStartHourChange,
            range = 0..23,
            visibleItemCount = 3,
            itemHeight = 60.dp,
            label = { it.toString().padStart(2, '0') },
            wrapAround = true,
            textStyle = NexioTheme.textStyles.title2,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = ":",
            style = NexioTheme.textStyles.paragraph,
            fontWeight = FontWeight.Bold,
            color = NexioTheme.colorScheme.onSurface,
            modifier = Modifier
                .padding()
                .offset(y = (-2).dp)
        )
        val sMinIdx = startMinuteOptions.indexOf(startMinute).coerceAtLeast(0)
        NumberPicker(
            value = sMinIdx,
            onValueChange = { onStartMinuteChange(startMinuteOptions[it]) },
            range = startMinuteOptions.indices,
            visibleItemCount = 3,
            itemHeight = 60.dp,
            label = { startMinuteOptions[it].toString().padStart(2, '0') },
            wrapAround = true,
            textStyle = NexioTheme.textStyles.title2,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "-",
            style = NexioTheme.textStyles.title2,
            color = NexioTheme.colorScheme.onSurface,
            modifier = Modifier.padding()
        )
        NumberPicker(
            value = endHour,
            onValueChange = onEndHourChange,
            range = 0..23,
            visibleItemCount = 3,
            itemHeight = 60.dp,
            label = { it.toString().padStart(2, '0') },
            wrapAround = true,
            textStyle = NexioTheme.textStyles.title2,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = ":",
            style = NexioTheme.textStyles.paragraph,
            fontWeight = FontWeight.Bold,
            color = NexioTheme.colorScheme.onSurface,
            modifier = Modifier
                .padding()
                .offset(y = (-2).dp)
        )
        val eMinIdx = endMinuteOptions.indexOf(endMinute).coerceAtLeast(0)
        NumberPicker(
            value = eMinIdx,
            onValueChange = { onEndMinuteChange(endMinuteOptions[it]) },
            range = endMinuteOptions.indices,
            visibleItemCount = 3,
            itemHeight = 60.dp,
            label = { endMinuteOptions[it].toString().padStart(2, '0') },
            wrapAround = true,
            textStyle = NexioTheme.textStyles.title2,
            modifier = Modifier.weight(1f)
        )
    }
}

/** 解析 "HH:mm" 中的小时，无效时返回 8 */
private fun parseTimeHour(time: String?): Int {
    if (time.isNullOrBlank()) return 8
    val parts = time.split(":")
    return parts.firstOrNull()?.toIntOrNull()?.coerceIn(0, 23) ?: 8
}

/** 解析 "HH:mm" 中的分钟，无效时返回 0 */
private fun parseTimeMinute(time: String?): Int {
    if (time.isNullOrBlank()) return 0
    val parts = time.split(":")
    return parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
}

private fun formatTime(hour: Int, minute: Int): String {
    return hour.toString().padStart(2, '0') + ":" + minute.toString().padStart(2, '0')
}

/** 自定义时间弹窗可用分钟值：课程按 5 分钟一档排课，够用且不用滚太久。 */
private const val CourseMinuteStep = 5

/** 日程是真实时刻，分钟必须逐格可选。 */
private const val AgendaMinuteStep = 1

/** 分钟档位表；当前值不在步长上时补进去，滚轮才不会显示成别的分钟。 */
private fun minuteOptions(step: Int, current: Int): List<Int> {
    val base = (0..59 step step).toList()
    return if (current in base) base else (base + current).sorted()
}

/**
 * 浮层内的大卡配色，与所有 bottom sheet / overlay dialog 的分组卡统一：
 * 浅色 6% 黑，深色 10% 白。卡内的小格子（周次格、色块、复选框底）不归这里管。
 */
@Composable
private fun dialogCardColors() = CardDefaults.defaultColors(
    color = overlayCardColor(),
    contentColor = NexioTheme.colorScheme.onSurface,
)

/** 弹窗内 checkbox 未选中底色，与分段滑块 idleColor 同步的半透明材质态。 */
@Composable
private fun dialogCheckboxColors(isDark: Boolean) = CheckboxDefaults.colors(
    uncheckedBackgroundColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f),
    disabledUncheckedBackgroundColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f),
)

/**
 * 提醒菜单里的「选一个」行：只有标题 + 勾选，没有箭头。
 *
 * 不用 ArrowPreference 是因为它恒定画右侧箭头，而这两项点了就选中并收起，
 * 后面没有下一级 —— 给个箭头等于骗人去点。
 */
@Composable
private fun ReminderChoiceRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    BasicComponent(
        title = title,
        modifier = Modifier.fillMaxWidth(),
        endActions = {
            if (selected) {
                Icon(
                    imageVector = NexioIcons.Basic.Check,
                    contentDescription = null,
                    tint = NexioTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        onClick = onClick,
    )
}

// ── 提醒轮盘：单位 0 = 分钟、1 = 小时、2 = 天 ──
/**
 * 各单位的数字档位。天从 1 起：0 天与 0 分钟表达的是同一件事（日程开始时），
 * 留两档等价选项只会让「不提醒」和「准时提醒」看起来像一回事。
 */
private fun reminderValueRange(unit: Int): IntRange = when (unit) {
    1 -> 0..AgendaItem.REMINDER_HOUR_MAX
    2 -> 1..AgendaItem.REMINDER_DAY_MAX
    else -> 0..AgendaItem.REMINDER_MINUTE_MAX
}

private fun reminderUnitLabel(unit: Int): String = when (unit) {
    1 -> AgendaStr.reminderUnitHour()
    2 -> AgendaStr.reminderUnitDay()
    else -> AgendaStr.reminderUnitMinute()
}

private fun reminderTotalMinutes(value: Int, unit: Int): Int = when (unit) {
    1 -> value * MINUTES_PER_HOUR
    2 -> value * MINUTES_PER_DAY
    else -> value
}

/** 已存的分钟数 → 轮盘的「数字 + 单位」；未设置时给 15 分钟，最常见的提前量。 */
private fun reminderParts(minutes: Int?): Pair<Int, Int> = when {
    minutes == null -> 15 to 0
    minutes == 0 -> 0 to 0
    minutes % MINUTES_PER_DAY == 0 ->
        (minutes / MINUTES_PER_DAY).coerceIn(1, AgendaItem.REMINDER_DAY_MAX) to 2
    minutes % MINUTES_PER_HOUR == 0 ->
        (minutes / MINUTES_PER_HOUR).coerceIn(0, AgendaItem.REMINDER_HOUR_MAX) to 1
    else -> minutes.coerceIn(0, AgendaItem.REMINDER_MINUTE_MAX) to 0
}

/** 标题栏与顶部常驻组件（课程 / 日程滑块）之间的竖向间距 */
private val SheetHeaderTopPadding = (-4).dp

/** 顶部常驻层（标题栏 + 滑块）与内容首卡之间的额外留白。 */
private val SheetContentTopGap = 8.dp
