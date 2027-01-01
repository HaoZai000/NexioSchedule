package com.haooz.chedule.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.AgendaRepeat
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.ExamCourseLink
import com.haooz.chedule.data.model.ExamInfo
import com.haooz.chedule.data.model.truncateAgendaLocation
import com.haooz.chedule.data.model.truncateAgendaTitle
import com.haooz.chedule.data.model.truncateNote
import com.haooz.chedule.data.platform.AgendaCalendarBridge
import com.haooz.chedule.data.util.parseHmMinutes
import com.haooz.chedule.i18n.AgendaStr
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.CourseEditStr
import com.haooz.chedule.i18n.SwitchStr
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.chedule.ui.components.overlayCardColor
import com.haooz.chedule.ui.utils.CourseSorting
import com.haooz.chedule.ui.utils.rememberImeDismiss
import com.haooz.nexioui.arrowpreference.ArrowPreference
import com.haooz.nexioui.blurbottomsheet.LocalSheetContentBackdrop
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import com.haooz.nexioui.dropdown.DropdownEntry
import com.haooz.nexioui.dropdown.DropdownItem
import com.haooz.nexioui.dropdown.OptionDropdownMenu
import com.haooz.nexioui.nativetextfield.NativeTextField
import com.haooz.nexioui.theme.NexioTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number

/** 新建日程的默认色：课程色板里的蓝。放文件级是因为 [AgendaFormState] 构造时就要拿到（不依赖主题）。 */
internal val DefaultAgendaColor = Course.courseColors[1]

/**
 * 日程表单状态：随弹窗「打开」重建，关闭动画期间保持原值（与课程表单同一套 openKey 机制）。
 *
 * 与课程表单分开持有：节次 / 周次 / 自定义时间对日程没有意义，
 * 挤在同一个 state 里只会让两种模式互相污染。
 */
internal class AgendaFormState(
    val item: AgendaItem?,
    private val defaultDate: LocalDate,
    defaultStartTime: String?,
    defaultEndTime: String?,
    newExam: Boolean = false,
) {
    private val exam = when {
        item != null -> item.exam
        newExam -> ExamInfo()
        else -> null
    }
    val isExam = exam != null
    var linkedCourse by mutableStateOf(exam?.linkedCourse)
        private set
    var seat by mutableStateOf(exam?.seat.orEmpty())
    var title by mutableStateOf(item?.title ?: "")
    var location by mutableStateOf(item?.location ?: "")
    var note by mutableStateOf(item?.note ?: "")
    /** ISO `yyyy-MM-dd`；界面只通过 [dateValue] 读。 */
    var date by mutableStateOf(item?.date ?: defaultDate.toString())
    var startTime by mutableStateOf(item?.startTime ?: defaultStartTime ?: "09:00")
    var endTime by mutableStateOf(item?.endTime ?: defaultEndTime ?: "10:00")
    /** 卡片颜色（ARGB 打包 Long，与课程 `colorRes` 同口径）。老数据的 [AgendaItem.NO_COLOR] 落成默认蓝。 */
    var selectedColor by mutableLongStateOf(
        item?.color?.takeIf { it != AgendaItem.NO_COLOR } ?: DefaultAgendaColor
    )
    /**
     * 提前提醒的分钟数；null = 不提醒。
     *
     * 只影响系统日历事件上那条 Reminders，应用自己不排闹钟 —— 两边都排会响两次。
     */
    var reminderMinutes by mutableStateOf(item?.reminderMinutes)
    /** 重复规则；null = 不重复。锚点取 [date]，修改日期不会重置已选规则，但规则会从新日期重新落位。 */
    var repeat by mutableStateOf(if (isExam) null else item?.repeat)

    fun selectExamCourse(course: ExamCourseLink?) {
        if (course != null && (title.isBlank() || title == linkedCourse?.name?.truncateAgendaTitle())) {
            title = course.name.truncateAgendaTitle()
        }
        linkedCourse = course
    }

    fun examForSave(courses: List<Course>): ExamInfo? {
        val link = linkedCourse?.let { saved ->
            val current = courses.firstOrNull { it.id == saved.id && it.name.isNotBlank() }
            if (current == null) saved else saved.copy(name = current.name.trim())
        }
        return exam?.copy(seat = seat.trim(), linkedCourse = link)
    }

    // 轮盘和最终保存共用校验，防止预填的考试时间绕过同日限制。普通日程仍可跨午夜。
    fun acceptsTimeRange(start: String = startTime, end: String = endTime): Boolean {
        if (!isExam) return start != end
        val startMinutes = parseHmMinutes(start) ?: return false
        val endMinutes = parseHmMinutes(end) ?: return false
        return startMinutes < endMinutes
    }

    fun timeErrorText() = if (isExam) CampusStr.examTimeError() else CourseEditStr.timeSameError()

    fun dateValue(): LocalDate =
        runCatching { LocalDate.parse(date) }.getOrElse { defaultDate }
}

/**
 * 日程表单拆成两张卡：名称/备注、日期/时间。
 *
 * 两张卡必须各自被 [com.haooz.chedule.ui.components.CardReveal] 包住 ——
 * CardReveal 内是 Box，一张里塞两个 Card 会直接叠在一起（只剩上面那张可见）。
 *
 * 日期与时间那两个二级弹窗由 **AddCourseDialog** 托管：只有它能拿到 BlurBottomSheet 的采样层
 * （`sheetContentBackdropHolder`），弹窗挂在这张表单里会拿不到玻璃背景。
 */
@Composable
internal fun AgendaInfoCard(form: AgendaFormState, examCourses: List<Course>) {
    val cardColors = agendaCardColors()
    Card(modifier = Modifier.fillMaxWidth(), colors = cardColors) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AgendaTextFieldRow(
                label = if (form.isExam) CampusStr.subject() else AgendaStr.title(),
                read = { form.title },
                onValueChange = { form.title = it },
                hint = CourseEditStr.required(),
                topPadding = 17.dp,
                bottomPadding = 14.dp,
            )
            if (form.isExam) {
                ExamCoursePicker(form, examCourses)
            }
            AgendaTextFieldRow(
                label = if (form.isExam) CampusStr.room() else AgendaStr.location(),
                read = { form.location },
                onValueChange = { form.location = it.truncateAgendaLocation() },
                hint = CommonStr.notRequired(),
                topPadding = 14.dp,
                bottomPadding = 14.dp,
            )
            if (form.isExam) {
                AgendaTextFieldRow(
                    label = CampusStr.seatNumber(),
                    read = { form.seat },
                    onValueChange = { form.seat = it },
                    hint = CommonStr.notRequired(),
                    topPadding = 14.dp,
                    bottomPadding = 14.dp,
                )
            }
            AgendaTextFieldRow(
                label = AgendaStr.note(),
                read = { form.note },
                onValueChange = { form.note = it.truncateNote() },
                hint = CommonStr.notRequired(),
                topPadding = 14.dp,
                bottomPadding = 17.dp,
            )
        }
    }
}

internal fun examCourseOptions(courses: List<Course>, selectedId: String?): List<ExamCourseLink> =
    courses.filter { it.id.isNotBlank() && it.name.isNotBlank() }
        .groupBy { it.name.trim() }
        .map { [name, group] ->
            val course = group.firstOrNull { it.id == selectedId } ?: group.first()
            ExamCourseLink(course.id, name)
        }
        .sortedWith { first, second -> CourseSorting.compareNames(first.name, second.name) }

@Composable
private fun ExamCoursePicker(form: AgendaFormState, courses: List<Course>) {
    val linked = form.linkedCourse
    val options = remember(courses, linked?.id) { examCourseOptions(courses, linked?.id) }
    val empty = options.isEmpty() && linked == null
    val dismissKeyboard = rememberImeDismiss()
    val items = buildList {
        add(DropdownItem(
            text = if (empty) SwitchStr.noCourses() else CampusStr.noLinkedCourse(),
            selected = linked == null,
            onClick = { form.selectExamCourse(null) },
        ))
        if (linked != null && options.none { it.id == linked.id }) {
            add(DropdownItem(
                text = linked.name,
                summary = CampusStr.courseOutsideTimetable(),
                selected = true,
                enabled = false,
            ))
        }
        options.forEach { course ->
            add(DropdownItem(
                text = course.name,
                selected = linked?.id == course.id,
                onClick = { form.selectExamCourse(course) },
            ))
        }
    }
    OptionDropdownMenu(
        title = CampusStr.linkedCourse(),
        entry = DropdownEntry(items = items),
        enabled = !empty,
        onExpandedChange = { expanded -> if (expanded) dismissKeyboard() },
        liquidGlassBackdrop = LocalSheetContentBackdrop.current,
    )
}

/** 日期 / 时间两行，点开各自的二级弹窗。用的是设置页同一套带箭头行。 */
@Composable
internal fun AgendaScheduleCard(
    form: AgendaFormState,
    onShowDateDialog: () -> Unit,
    onShowTimeDialog: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth(), colors = agendaCardColors()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = AgendaStr.date(),
                endActions = {
                    Text(
                        text = agendaDateText(form.dateValue()),
                        fontSize = 14.5.sp,
                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                        textAlign = TextAlign.End,
                    )
                },
                onClick = onShowDateDialog,
            )
            ArrowPreference(
                title = AgendaStr.time(),
                endActions = {
                    Text(
                        text = "${form.startTime} - ${form.endTime}",
                        fontSize = 14.5.sp,
                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                        textAlign = TextAlign.End,
                    )
                },
                onClick = onShowTimeDialog,
            )
        }
    }
}

/**
 * 提醒：单独一张卡挂在日期 / 时间下方。
 *
 * 值只写进系统日历事件的 Reminders，本应用不排闹钟，所以这张卡在没接日历的平台上直接不出现
 * （[AgendaCalendarBridge.supported]），免得给出一个永远不会响的开关。
 */
@Composable
internal fun AgendaReminderCard(
    form: AgendaFormState,
    onShowReminderDialog: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth(), colors = agendaCardColors()) {
        ArrowPreference(
            title = AgendaStr.reminder(),
            endActions = {
                Text(
                    text = agendaReminderText(form.reminderMinutes, form.isExam),
                    fontSize = 14.5.sp,
                    color = NexioTheme.colorScheme.onSurfaceVariantActions,
                    textAlign = TextAlign.End,
                )
            },
            onClick = onShowReminderDialog,
        )
    }
}

/**
 * 提醒文案：按最大整除单位还原成「提前 N 天 / 小时 / 分钟」。
 *
 * 轮盘给的是「数字 × 单位」，所以 1440 的整数倍必然是整天的值，反推不会失真。
 */
internal fun agendaReminderText(minutes: Int?, isExam: Boolean = false): String = when {
    minutes == null -> AgendaStr.reminderOff()
    minutes == 0 -> if (isExam) CampusStr.examReminderAtStart() else AgendaStr.reminderAtStart()
    minutes % MINUTES_PER_DAY == 0 -> AgendaStr.reminderLeadDay(minutes / MINUTES_PER_DAY)
    minutes % MINUTES_PER_HOUR == 0 -> AgendaStr.reminderLeadHour(minutes / MINUTES_PER_HOUR)
    else -> AgendaStr.reminderLeadMinute(minutes)
}

internal const val MINUTES_PER_HOUR = 60
internal const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR

/** 日程卡配色：与所有 bottom sheet 卡片统一。 */
@Composable
private fun agendaCardColors() = CardDefaults.defaultColors(
    color = overlayCardColor(),
    contentColor = NexioTheme.colorScheme.onSurface,
)

/**
 * 日程日期文案：中文「12月4日 周五」，英文「Dec 4 Fri」。
 *
 * 日历单元格与表单行共用这一个函数，所以星期前缀（中文的「周」）也在这里加：
 * 日历列头是单字「一…日」，正文里光一个「五」读起来像序号。
 */
internal fun agendaDateText(date: LocalDate): String {
    val weekday = AgendaStr.weekdayPrefix() +
        CourseEditStr.dayLabels[date.dayOfWeek.isoDayNumber - 1]()
    return AgendaStr.dateWithWeek(date.month.number, date.day, weekday)
}

/**
 * 重复：单独一张卡挂在日期 / 时间下方。
 *
 * 重复只改日期、不改时刻，所以和日期/时间同一套行样式；点开的是选择菜单（不重复 / 每天… / 自定义）。
 */
@Composable
internal fun AgendaRepeatCard(
    form: AgendaFormState,
    onShowRepeatMenu: () -> Unit,
    onShowRepeatEnd: () -> Unit,
) {
    val repeat = form.repeat
    val anchor = form.dateValue()
    Card(modifier = Modifier.fillMaxWidth(), colors = agendaCardColors()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = AgendaStr.repeat(),
                endActions = {
                    Text(
                        text = agendaRepeatText(repeat, anchor),
                        fontSize = 14.5.sp,
                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                        textAlign = TextAlign.End,
                    )
                },
                onClick = onShowRepeatMenu,
            )
            // 结束重复只在「会重复」时有意义：不重复就没有终点可选。点开是独立一窗。
            if (repeat != null) {
                ArrowPreference(
                    title = AgendaStr.repeatEnd(),
                    endActions = {
                        Text(
                            text = agendaRepeatEndText(repeat),
                            fontSize = 14.5.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantActions,
                            textAlign = TextAlign.End,
                        )
                    },
                    onClick = onShowRepeatEnd,
                )
            }
        }
    }
}

/** 结束重复的一行文案：永不 / 某年某月某日 / 共 N 次。 */
internal fun agendaRepeatEndText(repeat: AgendaRepeat): String {
    val until = repeat.untilDate()
    return when {
        until != null -> agendaDateText(until)
        repeat.count != null -> "${repeat.count} ${AgendaStr.repeatTimesUnit()}"
        else -> AgendaStr.repeatEndNever()
    }
}


/**
 * 重复规则摘要。
 *
 * 预设档（每天 / 每周 / 每月 / 每年）用最简说法；自定义档把「每 N …」和命中条件拼出来，
 * 让用户在关掉菜单后仍能一眼看出这条日程会铺到哪些日子。
 */
internal fun agendaRepeatText(repeat: AgendaRepeat?, anchor: LocalDate): String {
    if (repeat == null) return AgendaStr.repeatOff()
    val n = repeat.interval.coerceAtLeast(1)
    return when (repeat.unit) {
        AgendaRepeat.DAILY ->
            if (n == 1) AgendaStr.repeatDaily() else AgendaStr.repeatEveryNDays(n)
        AgendaRepeat.WEEKLY -> {
            val days = agendaRepeatDaysText(repeat.days.ifEmpty { listOf(anchor.dayOfWeek.isoDayNumber) })
            if (n == 1) AgendaStr.repeatEveryWeekOn(days) else AgendaStr.repeatEveryNWeeksOn(n, days)
        }
        AgendaRepeat.MONTHLY -> {
            val days = repeat.monthDays.ifEmpty { listOf(anchor.day) }.sorted()
                .joinToString(AgendaStr.repeatListSeparator()) { it.toString() }
            if (n == 1) AgendaStr.repeatEveryMonthOn(days) else AgendaStr.repeatEveryNMonthsOn(n, days)
        }
        AgendaRepeat.MONTHLY_WEEKDAY -> {
            val ordinal = agendaRepeatOrdinalText(repeat.ordinal)
            val days = agendaRepeatDaysText(repeat.days.ifEmpty { listOf(anchor.dayOfWeek.isoDayNumber) })
            if (n == 1) AgendaStr.repeatEveryMonthOrdinal(ordinal, days)
            else AgendaStr.repeatEveryNMonthsOrdinal(n, ordinal, days)
        }
        AgendaRepeat.YEARLY -> {
            // 月份可多选：新字段优先，老数据只有单月
            val months = repeat.months.filter { it in 1..12 }.distinct().sorted()
                .ifEmpty { listOf(repeat.month.takeIf { it in 1..12 } ?: anchor.month.number) }
            val monthsText = months.joinToString(AgendaStr.repeatListSeparator()) {
                it.toString() + AgendaStr.repeatMonthUnit()
            }
            if (n == 1) AgendaStr.repeatEveryYearOnMonths(monthsText, anchor.day)
            else AgendaStr.repeatEveryNYearsOnMonths(n, monthsText, anchor.day)
        }
        else -> AgendaStr.repeatOff()
    }
}

/** 星期集合的说法：整周 / 周一至周五 / 周末 用整体词，其余逐个列。 */
internal fun agendaRepeatDaysText(days: List<Int>): String {
    val sorted = days.filter { it in 1..7 }.distinct().sorted()
    return when (sorted) {
        (1..7).toList() -> AgendaStr.repeatWholeWeek()
        (1..5).toList() -> AgendaStr.repeatWeekdays()
        listOf(6, 7) -> AgendaStr.repeatWeekend()
        else -> sorted.joinToString(AgendaStr.repeatListSeparator()) { agendaWeekdayLabel(it) }
    }
}

internal fun agendaWeekdayLabel(dayOfWeek: Int): String =
    CourseEditStr.weekDayN(CourseEditStr.dayLabels[(dayOfWeek - 1).coerceIn(0, 6)]())

internal fun agendaRepeatOrdinalText(ordinal: Int): String = when (ordinal) {
    AgendaRepeat.ORDINAL_LAST -> AgendaStr.repeatOrdinalLast()
    2 -> AgendaStr.repeatOrdinalSecond()
    3 -> AgendaStr.repeatOrdinalThird()
    else -> AgendaStr.repeatOrdinalFirst()
}

@Composable
private fun AgendaTextFieldRow(
    label: String,
    read: () -> String,
    onValueChange: (String) -> Unit,
    hint: String,
    topPadding: Dp,
    bottomPadding: Dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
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
            value = read(),
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(0.65f),
            hint = hint,
            singleLine = true,
            textAlign = TextAlign.End,
            textStyle = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Medium),
        )
    }
}
