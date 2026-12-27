package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.campus.CampusPack
import com.haooz.chedule.data.campus.CampusPackRepository
import com.haooz.chedule.data.campus.CampusPackRuntime
import com.haooz.chedule.data.campus.CampusQueryOption
import com.haooz.chedule.data.campus.CampusQueryParam
import com.haooz.chedule.data.campus.CampusQueryWidget
import com.haooz.chedule.data.campus.CampusRecord
import com.haooz.chedule.data.campus.CampusRecordsSpec
import com.haooz.chedule.data.campus.CampusTimeSlot
import com.haooz.chedule.data.campus.dependencyOrder
import com.haooz.chedule.data.campus.parseQueryRange
import com.haooz.chedule.data.platform.DisplayLang
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.util.formatHourMinute
import com.haooz.chedule.data.util.minusDays
import com.haooz.chedule.data.util.parseHourMinute
import com.haooz.chedule.data.util.plusDays
import com.haooz.chedule.data.util.suspendRunCatching
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.CourseEditStr
import com.haooz.chedule.ui.components.LazyPageEmptyState
import com.haooz.chedule.ui.components.SettingInputRow
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.nexioui.arrowpreference.ArrowPreference
import com.haooz.nexioui.basiccomponent.BasicComponent
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import com.haooz.nexioui.dropdown.DropdownEntry
import com.haooz.nexioui.dropdown.DropdownItem
import com.haooz.nexioui.dropdown.OptionDropdownMenu
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.basic.Check
import com.haooz.nexioui.numberpicker.NumberPicker
import com.haooz.nexioui.overlaydialog.LocalOverlayDialogBackdrop
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.progressindicator.CircularProgressIndicator
import com.haooz.nexioui.segmentedcontrol.SegmentedControl
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.shape.ContinuousCapsule
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.number

/** 通用记录查看页：任何 records 能力（成绩、考试、学分或包自定义能力）都走同一套渲染。 */
@Composable
internal fun PackRecordsView(
    behavior: SharedScrollBehavior,
    pack: CampusPack,
    spec: CampusRecordsSpec,
    credentials: Map<String, String>,
    backdrop: GlassBackdrop? = null,
) {
    val repository = CampusPackRepository.shared
    val debug = repository.isDebugPack(pack.id)
    key(pack.id, pack.version, spec.id, credentials, debug) {
        val runtime = remember {
            if (debug) CampusPackRuntime(sessionCache = repository.debugSessions) else CampusPackRuntime()
        }
        val form = remember { CampusQueryForm(spec.parameters, todayLocalDate()) }
        var submitted by remember { mutableStateOf(if (spec.parameters.isEmpty()) emptyMap<String, String>() else null) }
        var reload by remember { mutableIntStateOf(0) }
        var records by remember { mutableStateOf(emptyList<CampusRecord>()) }
        var loading by remember { mutableStateOf(submitted != null) }
        var error by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(reload) {
            val values = submitted ?: return@LaunchedEffect
            loading = true
            error = null
            records = suspendRunCatching {
                withContext(ioDispatcher) { runtime.loadRecords(pack, spec, credentials, values) }
            }.onFailure { error = briefCampusError(CampusStr.refreshFailed, it) }.getOrDefault(emptyList())
            loading = false
        }

        val filters = remember { QueryFilters(form) }
        filters.Load(runtime, pack, spec, credentials)
        val groups = remember(records, DisplayLang.tag) {
            if (spec.id == "classrooms") campusRoomBuildingGroups(records) else null
        }
        val colors = NexioTheme.colorScheme
        val styles = NexioTheme.textStyles
        CampusList(behavior) {
            filters.fields(this, !loading, backdrop) {
                submitted = form.submission()
                records = emptyList()
                reload++
            }
            if (submitted == null) return@CampusList
            if (loading) item(key = "records-loading") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }
            }
            error?.let { message ->
                item(key = "records-error") {
                    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp), showIndication = false) {
                        Text(message, style = styles.body2, color = colors.error)
                    }
                }
            }
            if (!loading && error == null && records.isEmpty()) {
                item(key = "records-empty") {
                    LazyPageEmptyState(if (spec.id == "classrooms") CampusIcons.rooms else CampusIcons.grades, CampusStr.packNoData(), spec.title.resolve())
                }
            }
            if (groups != null) {
                groups.forEachIndexed { buildingIndex, building ->
                    building.floors.forEachIndexed { floorIndex, floorGroup ->
                        item(key = "room-floor:$buildingIndex:$floorIndex") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (floorIndex == 0) {
                                    SmallTitle(text = building.label)
                                }
                                CampusRoomFloorCard(floorGroup)
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(records, key = { index, _ -> "record:$index" }) { _, record ->
                    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp), showIndication = false) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = record.title,
                                style = styles.title4,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                            if (record.details.isNotEmpty()) {
                                Text(
                                    text = record.details.joinToString(" · "),
                                    style = styles.body2,
                                    color = colors.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                }
            }
        }
        filters.Dialogs(backdrop)
    }
}

internal class CampusQueryForm(val parameters: List<CampusQueryParam>, val today: LocalDate) {
    private val ordered = parameters.dependencyOrder()
    private val inputs = mutableStateMapOf<String, String>()
    private val dynamic = mutableStateMapOf<String, List<CampusQueryOption>>()
    var slots by mutableStateOf(emptyList<CampusTimeSlot>())

    init {
        for (param in ordered) {
            inputs[param.key] = param.initialValue(today)
            if (param.optionsSource == null && param.options.isNotEmpty()) reconcile(param)
        }
    }

    operator fun get(param: CampusQueryParam) = inputs.getValue(param.key)

    fun options(param: CampusQueryParam) = (param.options + dynamic[param.key].orEmpty())
        .filter { option -> option.visibleWhen.all { (k, v) -> inputs[k]?.trim() == v } }
        .distinctBy { it.value }

    fun loaded(param: CampusQueryParam, options: List<CampusQueryOption>) {
        dynamic[param.key] = options
        val previous = get(param)
        reconcile(param)
        if (previous != get(param)) cascade(param.key)
    }

    private fun reconcile(param: CampusQueryParam) {
        val available = options(param)
        if (available.none { it.value == get(param) }) {
            inputs[param.key] = available.firstOrNull { it.value == param.defaultValue }?.value
                ?: available.firstOrNull()?.value.orEmpty()
        }
    }

    fun change(param: CampusQueryParam, value: String) {
        val previous = inputs.put(param.key, value)
        if (previous?.trim() != value.trim()) cascade(param.key)
    }

    private fun cascade(key: String) {
        val changed = mutableSetOf(key)
        for (param in ordered) {
            val previous = get(param)
            if (param.optionsSource?.dependsOn.orEmpty().any { it in changed }) {
                dynamic.remove(param.key)
                inputs[param.key] = param.defaultValue
            } else if (param.options.any { option -> option.visibleWhen.keys.any { it in changed } }) {
                reconcile(param)
            }
            if (previous != get(param)) changed += param.key
        }
    }

    val complete get() = parameters.all { !it.required || get(it).isNotBlank() }

    fun submission() = parameters.associate { param ->
        val value = get(param).trim()
        param.key to if (param.widget == CampusQueryWidget.TIME && ':' in value) {
            checkNotNull(campusCustomTimeToPeriodRange(value, slots))
        } else value
    }
}

private data class TimeRange(val start: LocalTime, val end: LocalTime) {
    fun periods(slots: List<CampusTimeSlot>): IntRange? {
        if (start >= end) return null
        val from = start.formatHourMinute()
        val until = end.formatHourMinute()
        val matches = slots.indices.filter { slots[it].end > from && slots[it].start < until }
        return if (matches.isEmpty()) null else matches.first()..matches.last()
    }

    fun label() = "${start.formatHourMinute()}-${end.formatHourMinute()}"
}

private fun parseTimeRange(raw: String): TimeRange? {
    val start = parseHourMinute(raw.substringBefore('-')) ?: return null
    val end = parseHourMinute(raw.substringAfter('-', "")) ?: return null
    return TimeRange(start, end)
}

internal fun campusCustomTimeToPeriodRange(raw: String, slots: List<CampusTimeSlot>): String? {
    val range = parseTimeRange(raw)?.periods(slots) ?: return null
    return "${slots[range.first].number}-${slots[range.last].number}"
}

/** 空教室等查询的日期卡片：固定周一到周日表头 + 当前周/下一周两行日期。 */
@Composable
internal fun CampusDatePickerCard(
    value: String,
    today: LocalDate,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val weekStart = remember(today) { today.minusDays(today.dayOfWeek.ordinal.toLong()) }
    val dateRows = remember(weekStart) {
        listOf(
            (0..6).map { weekStart.plusDays(it.toLong()) },
            (7..13).map { weekStart.plusDays(it.toLong()) },
        )
    }
    val weekdayLabels = remember(DisplayLang.tag) {
        listOf(
            CommonStr.weekdayMon, CommonStr.weekdayTue, CommonStr.weekdayWed,
            CommonStr.weekdayThu, CommonStr.weekdayFri, CommonStr.weekdaySat, CommonStr.weekdaySun,
        ).map { it() }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(12.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                weekdayLabels.forEach { label ->
                    Text(
                        text = label,
                        style = styles.footnote1,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                dateRows.forEach { rowDates ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        rowDates.forEach { date ->
                            val selected = value == date.toString()
                            val isToday = date == today
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(ContinuousCapsule())
                                    .background(
                                        when {
                                            selected -> colors.primary
                                            isToday -> colors.tertiaryContainer
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable(enabled = enabled) { onSelect(date.toString()) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${date.month.number}/${date.day}",
                                    style = styles.body2,
                                    fontWeight = if (selected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                                    color = when {
                                        selected -> colors.onPrimary
                                        isToday -> colors.onTertiaryContainer
                                        else -> colors.onSurface
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CampusRangePicker(
    bounds: IntRange,
    selection: IntRange,
    label: (Int) -> String = { it.toString() },
    onChange: (IntRange) -> Unit,
) {
    Row(Modifier.fillMaxWidth()) {
        for (first in listOf(true, false)) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (first) CourseEditStr.start() else CourseEditStr.end(),
                    style = NexioTheme.textStyles.footnote1,
                    color = NexioTheme.colorScheme.onSurfaceVariantActions,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                )
                NumberPicker(
                    value = if (first) selection.first else selection.last,
                    onValueChange = {
                        onChange(if (first) it..maxOf(it, selection.last) else selection.first..it)
                    },
                    label = label,
                    range = if (first) bounds else selection.first..bounds.last,
                    visibleItemCount = 3,
                    itemHeight = 50.dp,
                )
            }
        }
    }
}

@Composable
private fun ClockPicker(value: LocalTime, modifier: Modifier, onChange: (LocalTime) -> Unit) {
    val minutes = remember(value.minute) { ((0..59 step 5).toList() + value.minute).distinct().sorted() }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        for (hour in listOf(true, false)) {
            if (!hour) Text(":", style = NexioTheme.textStyles.paragraph, fontWeight = FontWeight.Bold)
            NumberPicker(
                value = if (hour) value.hour else minutes.indexOf(value.minute),
                onValueChange = {
                    onChange(if (hour) LocalTime(it, value.minute) else LocalTime(value.hour, minutes[it]))
                },
                range = if (hour) 0..23 else minutes.indices,
                visibleItemCount = 3,
                itemHeight = 60.dp,
                label = { (if (hour) it else minutes[it]).toString().padStart(2, '0') },
                wrapAround = true,
                textStyle = NexioTheme.textStyles.title2,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** 时间筛选弹窗：节次 / 具体时间二选一，具体时间排版对齐自定义上课时间弹窗。 */
@Composable
internal fun CampusTimeFilterDialog(
    show: Boolean,
    title: String,
    currentValue: String,
    required: Boolean,
    slots: List<CampusTimeSlot>,
    backdrop: GlassBackdrop?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    if (slots.isEmpty()) return
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    val initial = remember(currentValue, slots) {
        val range = parseQueryRange(currentValue)
        val start = slots.indexOfFirst { it.number == range?.first }.coerceAtLeast(0)
        val end = slots.indexOfFirst { it.number == range?.last }
        start..(if (end < start) minOf(start + 1, slots.lastIndex) else end)
    }
    fun times(range: IntRange) = TimeRange(
        LocalTime.parse(slots[range.first].start),
        LocalTime.parse(slots[range.last].end),
    )
    var periods by remember(show, currentValue, slots) { mutableStateOf(initial) }
    var time by remember(show, currentValue, slots) { mutableStateOf(parseTimeRange(currentValue) ?: times(initial)) }
    var custom by remember(show, currentValue) { mutableStateOf(':' in currentValue) }
    var error by remember(show) { mutableStateOf<String?>(null) }

    fun select(index: Int) {
        if (custom == (index == 1)) return
        if (custom) periods = time.periods(slots) ?: periods else time = times(periods)
        custom = index == 1
        error = null
    }

    OverlayDialog(title = title, show = show, onDismissRequest = onDismiss, liquidGlassBackdrop = backdrop) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            val glass = LocalOverlayDialogBackdrop.current ?: backdrop
            val options = listOf(CampusStr.filterPeriods(), CampusStr.filterExactTime())
            if (glass != null) {
                SegmentedControl(
                    options = options,
                    selectedIndex = if (custom) 1 else 0,
                    onSelect = ::select,
                    backdrop = glass,
                    surfaceAlpha = 0f,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                )
            } else {
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    options.forEachIndexed { index, label ->
                        FlatTextButton(text = label, onClick = { select(index) }, modifier = Modifier.weight(1f))
                    }
                }
            }
            if (custom) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ClockPicker(time.start, Modifier.weight(1f)) { time = time.copy(start = it); error = null }
                    Text("–", style = styles.title2)
                    ClockPicker(time.end, Modifier.weight(1f)) { time = time.copy(end = it); error = null }
                }
            } else {
                CampusRangePicker(slots.indices, periods, { slots[it].number.toString() }) { periods = it }
            }
            error?.let { Text(it, style = styles.footnote1, color = colors.error, modifier = Modifier.padding(top = 8.dp)) }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FlatTextButton(
                    text = if (required) CommonStr.cancel() else CampusStr.paramAll(),
                    onClick = { if (required) onDismiss() else onConfirm("") },
                    modifier = Modifier.weight(1f),
                )
                FlatTextButton(
                    text = CampusStr.filterConfirm(),
                    onClick = {
                        when {
                            !custom -> onConfirm("${slots[periods.first].number}-${slots[periods.last].number}")
                            time.start >= time.end -> error = CampusStr.filterTimeInvalid()
                            time.periods(slots) == null -> error = CampusStr.filterTimeOutside()
                            else -> onConfirm(time.label())
                        }
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

internal class QueryFilters(private val form: CampusQueryForm) {
    private val dates = form.parameters.filter { it.widget == CampusQueryWidget.DATE }
    private val others = form.parameters - dates.toSet()
    private val loading = mutableStateMapOf<String, Boolean>()
    private val failures = mutableStateMapOf<String, Boolean>()
    private val retries = mutableStateMapOf<String, Int>()
    private var active by mutableStateOf<CampusQueryParam?>(null)
    private var show by mutableStateOf(false)

    @Composable
    fun Load(runtime: CampusPackRuntime, pack: CampusPack, spec: CampusRecordsSpec, credentials: Map<String, String>) {
        if (others.any { it.widget == CampusQueryWidget.TIME }) {
            Fetch("@slots", emptyList(), { runtime.loadQueryTimeSlots(pack, credentials).also { check(it.isNotEmpty()) } }) {
                form.slots = it
            }
        }
        for (param in others) {
            val source = param.optionsSource ?: continue
            val query = form.submission()
            Fetch(param.key, source.dependsOn.map(query::getValue), {
                runtime.loadQueryOptions(pack, spec, param, credentials, query)
            }) { form.loaded(param, it) }
        }
    }

    @Composable
    private fun <T> Fetch(key: String, dependencies: List<String>, request: suspend () -> T, apply: (T) -> Unit) {
        LaunchedEffect(key, dependencies, retries[key]) {
            loading[key] = true
            failures.remove(key)
            suspendRunCatching { withContext(ioDispatcher) { request() } }
                .onSuccess(apply)
                .onFailure { failures[key] = true }
            loading.remove(key)
        }
    }

    fun fields(
        list: LazyListScope,
        enabled: Boolean,
        backdrop: GlassBackdrop?,
        keyPrefix: String = "",
        submit: () -> Unit,
    ) = with(list) {
        for (param in dates) {
            item(key = "${keyPrefix}parameter-date:${param.key}") {
                CampusDatePickerCard(form[param], form.today, enabled) { form.change(param, it) }
            }
        }
        if (others.isNotEmpty()) item(key = "${keyPrefix}parameters") {
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
                Column {
                    for (param in others) Field(param, enabled && loading[param.key] != true, backdrop)
                }
            }
        }
        if (failures.isNotEmpty()) item(key = "${keyPrefix}parameters-error") {
            FlatTextButton(
                text = CampusStr.filterRetry(),
                onClick = { failures.keys.toList().forEach { retries[it] = (retries[it] ?: 0) + 1 } },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (form.parameters.isNotEmpty()) item(key = "${keyPrefix}parameters-submit") {
            FlatTextButton(
                text = CampusStr.extraSearch(),
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled && loading.isEmpty() && form.complete,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                cornerRadius = 20.dp,
                minHeight = 48.dp,
                onClick = submit,
            )
        }
    }

    @Composable
    private fun Field(param: CampusQueryParam, enabled: Boolean, backdrop: GlassBackdrop?) {
        val label = param.label.resolve()
        val value = form[param]
        when (param.widget) {
            CampusQueryWidget.TEXT -> SettingInputRow(
                label = label,
                value = value,
                onValueChange = { form.change(param, it) },
                keyboardType = KeyboardType.Text,
                enabled = enabled,
                hint = if (param.required) "" else CampusStr.extraOptional(),
            )
            CampusQueryWidget.DROPDOWN -> {
                val options = form.options(param)
                OptionDropdownMenu(
                    entry = DropdownEntry(items = options.map { option ->
                        DropdownItem(
                            text = option.label.resolve(),
                            selected = option.value == value,
                            onClick = { form.change(param, option.value) },
                        )
                    }),
                    title = label,
                    modifier = Modifier.fillMaxWidth(),
                    maxHeight = 360.dp,
                    enabled = enabled && options.isNotEmpty(),
                    liquidGlassBackdrop = backdrop,
                )
            }
            CampusQueryWidget.DATE -> Unit
            else -> ArrowPreference(
                title = label,
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled && (param.widget != CampusQueryWidget.TIME || form.slots.isNotEmpty()),
                endActions = {
                    Text(summary(param), style = NexioTheme.textStyles.body2,
                        color = NexioTheme.colorScheme.onSurfaceVariantActions)
                },
                onClick = { active = param; show = true },
            )
        }
    }

    private fun summary(param: CampusQueryParam): String {
        val value = form[param]
        if (param.widget == CampusQueryWidget.DIALOG) {
            return form.options(param).firstOrNull { it.value == value }?.label?.resolve() ?: CampusStr.paramAll()
        }
        if (value.isEmpty()) return CampusStr.paramAll()
        val range = parseQueryRange(value) ?: return value.replace("-", " - ")
        if (param.widget == CampusQueryWidget.TIME) {
            val start = form.slots.firstOrNull { it.number == range.first }
            val end = form.slots.firstOrNull { it.number == range.last }
            if (start != null && end != null) return "${start.start} - ${end.end}"
        }
        return CampusStr.paramRange(range.first, range.last)
    }

    @Composable
    fun Dialogs(backdrop: GlassBackdrop?) {
        val param = active ?: return
        val value = form[param]
        val confirm: (String) -> Unit = { form.change(param, it); show = false }
        val title = param.label.resolve()
        if (param.widget == CampusQueryWidget.TIME) {
            CampusTimeFilterDialog(show, title, value, param.required, form.slots, backdrop, { show = false }, confirm)
            return
        }
        OverlayDialog(title = title, show = show, onDismissRequest = { show = false }, liquidGlassBackdrop = backdrop) {
            Column(Modifier.fillMaxWidth()) {
                val isRange = param.widget == CampusQueryWidget.RANGE
                var draft by remember(param, show) {
                    mutableStateOf(if (isRange && value.isBlank()) {
                        "${param.min}-${if (param.min == param.max) param.min else param.min + 1}"
                    } else value)
                }
                if (isRange) {
                    val range = requireNotNull(parseQueryRange(draft))
                    CampusRangePicker(param.min..param.max, range) { draft = "${it.first}-${it.last}" }
                } else {
                    Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                        for (option in form.options(param)) {
                            BasicComponent(
                                title = option.label.resolve(),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { draft = option.value },
                                endActions = {
                                    if (draft == option.value) {
                                        Icon(NexioIcons.Basic.Check, null, tint = NexioTheme.colorScheme.primary)
                                    }
                                },
                            )
                        }
                    }
                }
                val canClear = isRange && !param.required
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlatTextButton(
                        text = if (canClear) CampusStr.paramAll() else CommonStr.cancel(),
                        onClick = { if (canClear) confirm("") else show = false },
                        modifier = Modifier.weight(1f),
                    )
                    FlatTextButton(
                        text = CommonStr.ok(),
                        onClick = { confirm(draft) },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

internal data class CampusRoomFloorGroup(
    val label: String,
    val records: List<CampusRecord>,
)

internal data class CampusRoomBuildingGroup(
    val label: String,
    val floors: List<CampusRoomFloorGroup>,
)

/** 空教室记录按校区+楼栋分组、楼栋内按楼层聚合；缺少语义列时返回 null 走通用卡片。 */
internal fun campusRoomBuildingGroups(records: List<CampusRecord>): List<CampusRoomBuildingGroup>? {
    if (records.any { it.fields["building"].isNullOrBlank() || it.fields["floor"].isNullOrBlank() }) return null
    return records.groupBy { it.fields["campus"].orEmpty().trim() to it.fields.getValue("building").trim() }
        .map { (place, rows) ->
            val title = place.toList().filter(String::isNotBlank).joinToString(" · ")
            val floors = rows.groupBy { floorDisplayLabel(it.fields.getValue("floor")) }
                .map { (label, rooms) -> CampusRoomFloorGroup(label, rooms) }
                .sortedWith(compareBy({ floorSortKey(it.label) }, { it.label }))
            CampusRoomBuildingGroup(title, floors)
        }
}

private fun floorDisplayLabel(raw: String): String {
    val text = raw.trim()
    return if (Regex("""^\d+$""").matches(text)) CampusStr.roomFloor(text) else text
}

private fun floorSortKey(label: String): Int =
    Regex("""\d+""").find(label)?.value?.toIntOrNull() ?: Int.MAX_VALUE

private fun campusRoomSummary(record: CampusRecord): String {
    val usage = record.fields["usage"].orEmpty().trim()
    val capacity = record.fields["capacity"].orEmpty().trim()
    return buildList {
        if (usage.isNotBlank()) add(usage)
        if (capacity.isNotBlank()) add(CampusStr.roomCapacity(capacity))
    }.joinToString("｜")
}

@Composable
internal fun CampusRoomFloorCard(floor: CampusRoomFloorGroup) {
    val colors = NexioTheme.colorScheme
    val styles = NexioTheme.textStyles
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
        showIndication = false,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = floor.label,
                style = styles.body2,
                color = colors.onSurfaceVariantSummary,
                modifier = Modifier.padding(start = 6.dp),
            )
            floor.records.chunked(3).forEach { rowRecords ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowRecords.forEach { record ->
                        Card(
                            modifier = Modifier.weight(1f),
                            cornerRadius = 10.dp,
                            insideMargin = PaddingValues(10.dp),
                            colors = CardDefaults.defaultColors(color = colors.secondary),
                            showIndication = false,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = record.title,
                                    style = styles.body2,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val summary = campusRoomSummary(record)
                                if (summary.isNotBlank()) {
                                    Text(
                                        text = summary,
                                        style = styles.footnote1,
                                        color = colors.onSurfaceVariantSummary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    repeat(3 - rowRecords.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
