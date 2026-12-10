package com.haooz.chedule.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.model.AgendaRepeat
import com.haooz.chedule.data.util.lengthOfMonth
import com.haooz.chedule.data.util.plusDays
import com.haooz.chedule.i18n.AgendaStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.CourseEditStr
import com.haooz.chedule.i18n.TodayStr
import com.haooz.chedule.ui.components.rememberDatePickerColumnWidths
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.chedule.ui.components.overlayCardColor
import com.haooz.chedule.ui.theme.AppNexioTheme
import com.haooz.chedule.ui.theme.rememberAppThemeColors
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.nexioui.arrowpreference.ArrowPreference
import com.haooz.nexioui.basiccomponent.BasicComponent
import com.haooz.nexioui.basiccomponent.BasicComponentDefaults
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import com.haooz.nexioui.daterangecalendar.CalendarMode
import com.haooz.nexioui.daterangecalendar.CalendarStrings
import com.haooz.nexioui.daterangecalendar.DateRangeCalendar
import com.haooz.nexioui.dropdown.DropdownDefaults
import com.haooz.nexioui.dropdown.DropdownEntry
import com.haooz.nexioui.dropdown.DropdownItem
import com.haooz.nexioui.dropdown.OptionDropdownMenu
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.basic.Check
import com.haooz.nexioui.numberpicker.NumberPicker
import com.haooz.nexioui.numberpicker.NumberPickerOrientation
import com.haooz.nexioui.overlaydialog.LocalNexioDialogContentBackdrop
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.shape.continuousClip
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number

// ── 选择菜单：不重复 / 预设（下拉菜单） / 自定义（另开一窗） ──

/** 四个预设档：都从锚点日起，永远每 1 天 / 周 / 月 / 年，所以锚点变了要重算。 */
private fun agendaRepeatPresets(anchor: LocalDate): List<Pair<String, AgendaRepeat>> = listOf(
    AgendaStr.repeatDaily() to AgendaRepeat(AgendaRepeat.DAILY),
    AgendaStr.repeatWeekly() to AgendaRepeat(
        AgendaRepeat.WEEKLY,
        days = listOf(anchor.dayOfWeek.isoDayNumber),
    ),
    AgendaStr.repeatMonthly() to AgendaRepeat(
        AgendaRepeat.MONTHLY,
        monthDays = listOf(anchor.day),
    ),
    AgendaStr.repeatYearly() to AgendaRepeat(
        AgendaRepeat.YEARLY,
        month = anchor.month.number,
    ),
)

@Composable
internal fun AgendaRepeatMenuDialog(
    show: Boolean,
    form: AgendaFormState,
    isDark: Boolean,
    backdrop: GlassBackdrop?,
    onDismiss: () -> Unit,
    onOpenCustom: () -> Unit,
) {
    val anchor = form.dateValue()
    val repeat = form.repeat
    val presets = remember(anchor) { agendaRepeatPresets(anchor) }
    // 不在四个预设里的重复（五种自定义）都算「自定义」，菜单上要带出它的说法
    val customActive = repeat != null && repeat !in presets.map { it.second }
    val haptic = LocalHapticFeedback.current

    RepeatDialogSurface(
        show = show,
        title = AgendaStr.repeat(),
        isDark = isDark,
        backdrop = backdrop,
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 卡片一：「不重复」独占 —— 它与下面几项不是同类，选了就结束
            Card(modifier = Modifier.fillMaxWidth(), colors = repeatCardColors()) {
                RepeatChoiceRow(
                    title = AgendaStr.repeatOff(),
                    selected = repeat == null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        form.repeat = null
                        onDismiss()
                    },
                )
            }

            // 卡片二：四个预设平铺成一列，选了就结束
            Card(modifier = Modifier.fillMaxWidth(), colors = repeatCardColors()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    presets.forEach { (label, preset) ->
                        RepeatChoiceRow(
                            title = label,
                            selected = repeat == preset,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                form.repeat = preset
                                onDismiss()
                            },
                        )
                    }
                }
            }

            // 卡片三：自定义；点卡片另开一窗选五档规则，不再原地展开
            Card(modifier = Modifier.fillMaxWidth(), colors = repeatCardColors()) {
                ArrowPreference(
                    title = AgendaStr.repeatCustom(),
                    endActions = {
                        if (customActive) {
                            Text(
                                text = agendaRepeatText(repeat, anchor),
                                fontSize = 14.sp,
                                color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                textAlign = TextAlign.End,
                            )
                        }
                    },
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onOpenCustom()
                    },
                )
            }
        }
    }
}

/**
 * 自定义重复：五档规则列表。
 *
 * 单独一个弹窗，而不是在主菜单里展开 —— 展开会把菜单顶高、还要在有限高度里塞滚动，
 * 分窗后每档都直接对应一个参数弹窗，层级更清楚。
 */
@Composable
internal fun AgendaRepeatCustomDialog(
    show: Boolean,
    form: AgendaFormState,
    isDark: Boolean,
    backdrop: GlassBackdrop?,
    onDismiss: () -> Unit,
) {
    val anchor = form.dateValue()
    val current = form.repeat
    // 频率四档：天 / 周 / 月 / 年；「每月的第几个星期」收在「月」里，用二级下拉区分
    var frequency by remember(show) {
        mutableIntStateOf(
            when (current?.unit) {
                AgendaRepeat.WEEKLY -> AgendaRepeat.WEEKLY
                AgendaRepeat.MONTHLY, AgendaRepeat.MONTHLY_WEEKDAY -> AgendaRepeat.MONTHLY
                AgendaRepeat.YEARLY -> AgendaRepeat.YEARLY
                else -> AgendaRepeat.DAILY
            }
        )
    }
    var monthByWeekday by remember(show) {
        mutableStateOf(current?.unit == AgendaRepeat.MONTHLY_WEEKDAY)
    }

    RepeatDialogSurface(
        show = show,
        title = AgendaStr.repeatCustom(),
        isDark = isDark,
        backdrop = backdrop,
        onDismiss = onDismiss,
    ) {
        val frequencyOptions = listOf(
            AgendaRepeat.DAILY to AgendaStr.repeatDayUnit(),
            AgendaRepeat.WEEKLY to AgendaStr.repeatWeekUnit(),
            AgendaRepeat.MONTHLY to AgendaStr.repeatMonthUnit(),
            AgendaRepeat.YEARLY to AgendaStr.repeatYearUnit(),
        )
        Card(modifier = Modifier.fillMaxWidth(), colors = repeatCardColors()) {
            // 重复频率：玻璃下拉菜单，弹层挂到 Scaffold 弹层宿主，采样当前弹窗 + 背后弹窗
            OptionDropdownMenu(
                title = AgendaStr.repeatRule(),
                entry = DropdownEntry(
                    items = frequencyOptions.map { (value, label) ->
                        DropdownItem(
                            text = label,
                            selected = frequency == value,
                            onClick = { frequency = value },
                        )
                    }
                ),
                dropdownColors = repeatDropdownColors(),
                liquidGlassBackdrop = LocalNexioDialogContentBackdrop.current ?: backdrop,
            )
        }

        when (frequency) {
            AgendaRepeat.WEEKLY -> WeeksParam(form, anchor, onDismiss)
            AgendaRepeat.MONTHLY -> MonthlyParam(
                form = form,
                anchor = anchor,
                backdrop = backdrop,
                initialWeekdayMode = monthByWeekday,
                onWeekdayModeChange = { monthByWeekday = it },
                onDismiss = onDismiss,
            )
            AgendaRepeat.YEARLY -> YearsParam(form, anchor, onDismiss)
            else -> DaysParam(form, onDismiss)
        }
    }
}

// ── 参数：五种自定义规则（嵌在自定义弹窗里） ──

@Composable
private fun ColumnScope.DaysParam(
    form: AgendaFormState,
    onDismiss: () -> Unit,
) {
    val current = form.repeat?.takeIf { it.unit == AgendaRepeat.DAILY }
    var interval by remember { mutableIntStateOf(current?.interval ?: 1) }
    IntervalPicker(
        value = interval,
        onValueChange = { interval = it },
        range = 1..AgendaRepeat.MAX_INTERVAL,
        unit = AgendaStr.repeatDayUnit(),
    )
    ParamButtons(
        onCancel = onDismiss,
        onConfirm = {
            form.repeat = AgendaRepeat(AgendaRepeat.DAILY, interval)
            onDismiss()
        },
    )
}

@Composable
private fun ColumnScope.WeeksParam(
    form: AgendaFormState,
    anchor: LocalDate,
    onDismiss: () -> Unit,
) {
    val current = form.repeat?.takeIf { it.unit == AgendaRepeat.WEEKLY }
    var interval by remember { mutableIntStateOf(current?.interval ?: 1) }
    val selected = remember {
        mutableStateSetOf<Int>().apply {
            addAll(current?.days.orEmpty().ifEmpty { listOf(anchor.dayOfWeek.isoDayNumber) })
        }
    }
    IntervalPicker(
        value = interval,
        onValueChange = { interval = it },
        range = 1..52,
        unit = AgendaStr.repeatWeekUnit(),
    )
    WeekdayToggleRow(
        selected = selected,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        onToggle = { day ->
            if (day in selected) {
                // 至少留一天：全取消等于「每周没有哪天」，规则就落不到任何日期上
                if (selected.size > 1) selected.remove(day)
            } else {
                selected.add(day)
            }
        },
    )
    ParamButtons(
        onCancel = onDismiss,
        onConfirm = {
            form.repeat = AgendaRepeat(
                AgendaRepeat.WEEKLY,
                interval,
                days = selected.sorted(),
            )
            onDismiss()
        },
    )
}

@Composable
private fun ColumnScope.MonthlyParam(
    form: AgendaFormState,
    anchor: LocalDate,
    backdrop: GlassBackdrop?,
    initialWeekdayMode: Boolean,
    onWeekdayModeChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val current = form.repeat
    var interval by remember {
        mutableIntStateOf(
            current?.takeIf { it.unit == AgendaRepeat.MONTHLY || it.unit == AgendaRepeat.MONTHLY_WEEKDAY }
                ?.interval ?: 1
        )
    }
    var weekdayMode by remember { mutableStateOf(initialWeekdayMode) }
    var day by remember {
        mutableIntStateOf(
            current?.takeIf { it.unit == AgendaRepeat.MONTHLY }?.monthDays?.firstOrNull() ?: anchor.day
        )
    }
    val initialWeekdayUnit = current?.takeIf { it.unit == AgendaRepeat.MONTHLY_WEEKDAY }
    var ordinalIndex by remember {
        mutableIntStateOf(AGENDA_ORDINALS.indexOf(initialWeekdayUnit?.ordinal ?: 1).coerceAtLeast(0))
    }
    var weekdayIndex by remember {
        mutableIntStateOf(
            agendaWeekdayOptions.indexOfFirst { option ->
                option == (initialWeekdayUnit?.days ?: listOf(anchor.dayOfWeek.isoDayNumber))
            }.coerceAtLeast(0)
        )
    }

    IntervalPicker(
        value = interval,
        onValueChange = { interval = it },
        range = 1..12,
        unit = AgendaStr.repeatMonthUnit(),
        orientation = NumberPickerOrientation.Horizontal,
    )
    // 滚轮与下面「按月」卡片之间留 12dp（Column 本身不带间距，全靠显式空开）
    Spacer(modifier = Modifier.height(12.dp))

    // 二级下拉：按「日期」还是按「星期」——同一轮滚轮后面接不同的选择器
    Card(modifier = Modifier.fillMaxWidth(), colors = repeatCardColors()) {
        OptionDropdownMenu(
            title = AgendaStr.repeatMonthMode(),
            entry = DropdownEntry(
                items = listOf(false to AgendaStr.repeatOnDate(), true to AgendaStr.repeatOnWeekday())
                    .map { (value, label) ->
                        DropdownItem(
                            text = label,
                            selected = weekdayMode == value,
                            onClick = {
                                weekdayMode = value
                                onWeekdayModeChange(value)
                            },
                        )
                    }
            ),
            dropdownColors = repeatDropdownColors(),
            liquidGlassBackdrop = LocalNexioDialogContentBackdrop.current ?: backdrop,
        )
    }

    if (!weekdayMode) {
        // 选日期：直接复用日程日期那个日历，点哪天就取哪天的号
        val selected = LocalDate(
            anchor.year,
            anchor.month.number,
            day.coerceIn(1, anchor.lengthOfMonth()),
        )
        DateRangeCalendar(
            selectedStart = selected,
            selectedEnd = selected,
            mode = CalendarMode.Single,
            resetKey = selected,
            strings = repeatCalendarStrings(),
            showHeader = false,
            // 日历自带内边距，再加按钮的 16dp 会多出一大块空白：这里只留顶部 12dp
            contentPadding = 0.dp,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 0.dp),
            onRangeSelected = { start, _ -> day = start.day },
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            NumberPicker(
                value = ordinalIndex,
                onValueChange = { ordinalIndex = it },
                range = 0..AGENDA_ORDINALS.lastIndex,
                visibleItemCount = 3,
                itemHeight = 56.dp,
                label = { AGENDA_ORDINAL_LABELS[it]() },
                wrapAround = true,
                textStyle = NexioTheme.textStyles.title2,
                modifier = Modifier.width(140.dp),
            )
            NumberPicker(
                value = weekdayIndex,
                onValueChange = { weekdayIndex = it },
                range = 0..agendaWeekdayOptions.lastIndex,
                visibleItemCount = 3,
                itemHeight = 56.dp,
                label = { agendaWeekdayOptionLabel(it) },
                wrapAround = true,
                textStyle = NexioTheme.textStyles.title2,
                modifier = Modifier.width(140.dp),
            )
        }
    }

    ParamButtons(
        onCancel = onDismiss,
        onConfirm = {
            form.repeat = if (weekdayMode) {
                AgendaRepeat(
                    AgendaRepeat.MONTHLY_WEEKDAY,
                    interval,
                    days = agendaWeekdayOptions[weekdayIndex],
                    ordinal = AGENDA_ORDINALS[ordinalIndex],
                )
            } else {
                AgendaRepeat(AgendaRepeat.MONTHLY, interval, monthDays = listOf(day))
            }
            onDismiss()
        },
    )
}

/** 「第几个星期」的四个值：1/2/3/最后。 */
private val AGENDA_ORDINALS = listOf(1, 2, 3, AgendaRepeat.ORDINAL_LAST)
private val AGENDA_ORDINAL_LABELS = listOf(
    { AgendaStr.repeatOrdinalFirst() },
    { AgendaStr.repeatOrdinalSecond() },
    { AgendaStr.repeatOrdinalThird() },
    { AgendaStr.repeatOrdinalLast() },
)

/** 右侧滚轮的星期选项：逐日 + 三个整体说法，与需求里的「周一…周日、周一至周五、周末、整周」一一对应。 */
private val agendaWeekdayOptions = listOf(
    listOf(1), listOf(2), listOf(3), listOf(4), listOf(5), listOf(6), listOf(7),
    (1..5).toList(), listOf(6, 7), (1..7).toList(),
)

private fun agendaWeekdayOptionLabel(index: Int): String = when (val days = agendaWeekdayOptions[index]) {
    (1..5).toList() -> AgendaStr.repeatWeekdays()
    listOf(6, 7) -> AgendaStr.repeatWeekend()
    (1..7).toList() -> AgendaStr.repeatWholeWeek()
    else -> agendaWeekdayLabel(days.first())
}

private fun repeatCalendarStrings(): CalendarStrings = CalendarStrings(
    weekdayLabels = CourseEditStr.dayLabels.map { it() },
    monthTitle = { y, m -> AgendaStr.yearMonth(y, m) },
    previousMonthContentDescription = AgendaStr.prevMonth(),
    nextMonthContentDescription = AgendaStr.nextMonth(),
    pickDateLabel = AgendaStr.date(),
    formatDate = { date -> agendaDateText(date) },
)

@Composable
private fun ColumnScope.YearsParam(
    form: AgendaFormState,
    anchor: LocalDate,
    onDismiss: () -> Unit,
) {
    val current = form.repeat?.takeIf { it.unit == AgendaRepeat.YEARLY }
    var interval by remember { mutableIntStateOf(current?.interval ?: 1) }
    // 月份可多选：老数据只有单个 month，读进来时铺成集合
    val months = remember {
        mutableStateSetOf<Int>().apply {
            addAll(
                current?.months?.filter { it in 1..12 }.orEmpty().ifEmpty {
                    listOf(current?.month?.takeIf { it in 1..12 } ?: anchor.month.number)
                }
            )
        }
    }

    IntervalPicker(
        value = interval,
        onValueChange = { interval = it },
        range = 1..10,
        unit = AgendaStr.repeatYearUnit(),
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = AgendaStr.repeatYearlyDayHint(anchor.day),
            fontSize = 13.5.sp,
            color = NexioTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp),
        )
        // 1~12 月两行六列，点一次换一次选中态
        (1..12).chunked(6).forEach { rowMonths ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowMonths.forEach { month ->
                    RepeatChip(
                        text = month.toString() + AgendaStr.repeatMonthUnit(),
                        selected = month in months,
                        onClick = {
                            if (month in months) {
                                // 至少留一个月：全取消等于每年没有月份，规则落不到任何日期
                                if (months.size > 1) months.remove(month)
                            } else {
                                months.add(month)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    ParamButtons(
        onCancel = onDismiss,
        onConfirm = {
            val picked = months.sorted()
            form.repeat = AgendaRepeat(
                AgendaRepeat.YEARLY,
                interval,
                month = picked.first(),
                months = picked,
            )
            onDismiss()
        },
    )
}

/** 结束重复的三档，直接写进规则，不做本地常量表。 */
private const val REPEAT_END_NEVER = 0
private const val REPEAT_END_DATE = 1
private const val REPEAT_END_COUNT = 2

/**
 * 结束重复：独立一窗。
 *
 * 与「自定义重复」同一套结构：顶部一格下拉选三档，下面按档位换选择器，
 * 底部取消 / 确定。暂存值在窗内，按确定才写回规则。
 */
@Composable
internal fun AgendaRepeatEndDialog(
    show: Boolean,
    form: AgendaFormState,
    isDark: Boolean,
    backdrop: GlassBackdrop?,
    onDismiss: () -> Unit,
) {
    val repeat = form.repeat
    // 不重复就没有终点：这里只是兜底，入口本身只在会重复时出现
    if (repeat == null) return

    val anchor = form.dateValue()
    var mode by remember(show) {
        mutableIntStateOf(
            when {
                repeat.untilDate() != null -> REPEAT_END_DATE
                repeat.count != null -> REPEAT_END_COUNT
                else -> REPEAT_END_NEVER
            }
        )
    }
    var count by remember(show) { mutableIntStateOf(repeat.count ?: 10) }
    val initialUntil = repeat.untilDate() ?: anchor.plusDays(365)
    var year by remember(show) { mutableIntStateOf(initialUntil.year) }
    var monthIndex by remember(show) { mutableIntStateOf(initialUntil.month.number - 1) }
    var day by remember(show) { mutableIntStateOf(initialUntil.day) }

    RepeatDialogSurface(
        show = show,
        title = AgendaStr.repeatEnd(),
        isDark = isDark,
        backdrop = backdrop,
        onDismiss = onDismiss,
    ) {
        Card(modifier = Modifier.fillMaxWidth(), colors = repeatCardColors()) {
            OptionDropdownMenu(
                title = AgendaStr.repeatEnd(),
                entry = DropdownEntry(
                    items = listOf(
                        REPEAT_END_NEVER to AgendaStr.repeatEndNever(),
                        REPEAT_END_DATE to AgendaStr.repeatEndOnDate(),
                        REPEAT_END_COUNT to AgendaStr.repeatEndAfterCount(),
                    ).map { (value, label) ->
                        DropdownItem(
                            text = label,
                            selected = mode == value,
                            onClick = { mode = value },
                        )
                    }
                ),
                dropdownColors = repeatDropdownColors(),
                liquidGlassBackdrop = LocalNexioDialogContentBackdrop.current ?: backdrop,
            )
        }

        if (mode == REPEAT_END_DATE) {
            // 时间档：年 / 月 / 日三列滚轮，与今日页「跳转日期」弹窗同一套（含列宽按可用宽度均分）
            Spacer(modifier = Modifier.height(12.dp))
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                // 已有终点可能落在很远的年份（导入数据），范围要把它包住，滚轮才不会拿到越界值
                val lastYear = maxOf(anchor.year + 20, initialUntil.year)
                val yearLabels = (anchor.year..lastYear).map { TodayStr.yearN(it) }
                val monthLabels = (1..12).map { TodayStr.monthN(it) }
                val dayLabels = (1..31).map { CommonStr.dateN(it) }
                val pickerWidths = rememberDatePickerColumnWidths(
                    yearLabels = yearLabels,
                    monthLabels = monthLabels,
                    dayLabels = dayLabels,
                    textStyle = NexioTheme.textStyles.title2,
                    availableWidth = maxWidth,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    NumberPicker(
                        value = year,
                        onValueChange = { year = it },
                        range = anchor.year..lastYear,
                        visibleItemCount = 3,
                        itemHeight = 60.dp,
                        label = { TodayStr.yearN(it) },
                        wrapAround = true,
                        textStyle = NexioTheme.textStyles.title2,
                        modifier = Modifier.width(pickerWidths[0]),
                    )
                    NumberPicker(
                        value = monthIndex,
                        onValueChange = { monthIndex = it },
                        range = 0..11,
                        visibleItemCount = 3,
                        itemHeight = 60.dp,
                        label = { TodayStr.monthN(it + 1) },
                        wrapAround = true,
                        textStyle = NexioTheme.textStyles.title2,
                        modifier = Modifier.width(pickerWidths[1]),
                    )
                    val maxDay = LocalDate(year, monthIndex + 1, 1).lengthOfMonth()
                    val clamped = day.coerceIn(1, maxDay)
                    if (clamped != day) day = clamped
                    NumberPicker(
                        value = day,
                        onValueChange = { day = it },
                        range = 1..maxDay,
                        visibleItemCount = 3,
                        itemHeight = 60.dp,
                        label = { CommonStr.dateN(it) },
                        wrapAround = true,
                        textStyle = NexioTheme.textStyles.title2,
                        modifier = Modifier.width(pickerWidths[2]),
                    )
                }
            }
        }

        if (mode == REPEAT_END_COUNT) {
            Spacer(modifier = Modifier.height(12.dp))
            NumberPicker(
                value = count,
                onValueChange = { count = it },
                range = 1..AgendaRepeat.MAX_COUNT,
                visibleItemCount = 3,
                itemHeight = 56.dp,
                label = { "$it ${AgendaStr.repeatTimesUnit()}" },
                wrapAround = true,
                textStyle = NexioTheme.textStyles.title2,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        ParamButtons(
            onCancel = onDismiss,
            onConfirm = {
                form.repeat = when (mode) {
                    REPEAT_END_DATE -> repeat.copy(
                        until = LocalDate(year, monthIndex + 1, day).toString(),
                        count = null,
                    )
                    REPEAT_END_COUNT -> repeat.copy(until = null, count = count)
                    else -> repeat.copy(until = null, count = null)
                }
                onDismiss()
            },
        )
    }
}

// ── 共用控件 ──

@Composable
private fun RepeatDialogSurface(
    show: Boolean,
    title: String,
    isDark: Boolean,
    backdrop: GlassBackdrop?,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    OverlayDialog(
        title = title,
        show = show,
        onDismissRequest = onDismiss,
        liquidGlassBackdrop = backdrop,
    ) {
        AppNexioTheme(colors = rememberAppThemeColors(isDark = isDark)) {
            CompositionLocalProvider(LocalForcedDarkTheme provides isDark) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    content()
                }
            }
        }
    }
}

/** 间隔滚轮：单位跟着数字一起放在滚轮里（「1 天」「2 周」），与上方下拉留 12dp。 */
@Composable
private fun ColumnScope.IntervalPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    unit: String,
    orientation: NumberPickerOrientation = NumberPickerOrientation.Vertical,
) {
    Spacer(modifier = Modifier.height(12.dp))
    NumberPicker(
        value = value,
        onValueChange = onValueChange,
        range = range,
        visibleItemCount = 3,
        itemHeight = 56.dp,
        label = { "$it $unit" },
        wrapAround = true,
        textStyle = NexioTheme.textStyles.title2,
        orientation = orientation,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ColumnScope.ParamButtons(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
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
                onCancel()
            },
            modifier = Modifier.weight(1f),
        )
        FlatTextButton(
            text = CommonStr.ok(),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onConfirm()
            },
            colors = ButtonDefaults.textButtonColorsPrimary(),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun RepeatChoiceRow(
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

/** 多选星期行：与课程编辑里的那一天同款胶囊，点一次换一次选中态。 */
@Composable
private fun WeekdayToggleRow(
    selected: Set<Int>,
    onToggle: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (day in 1..7) {
            RepeatChip(
                text = CourseEditStr.dayLabels[day - 1](),
                selected = day in selected,
                onClick = { onToggle(day) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun RepeatChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val isDark = NexioTheme.isDark
    val bgColor = if (selected) NexioTheme.colorScheme.primary
    else if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f)
    val textColor = if (selected) Color.White else NexioTheme.colorScheme.onSurfaceVariantSummary
    Box(
        modifier = modifier
            .height(32.dp)
            .continuousClip(10.dp)
            .background(bgColor)
            .clickable(interactionSource = null, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

/** 玻璃下拉：容器透明，否则每个选项都糊一块纯色底，玻璃等于白开。 */
@Composable
private fun repeatDropdownColors() = DropdownDefaults.dropdownColors(
    containerColor = Color.Transparent,
    selectedContainerColor = Color.Transparent,
)

@Composable
private fun repeatCardColors() = CardDefaults.defaultColors(
    color = overlayCardColor(),
    contentColor = NexioTheme.colorScheme.onSurface,
)
