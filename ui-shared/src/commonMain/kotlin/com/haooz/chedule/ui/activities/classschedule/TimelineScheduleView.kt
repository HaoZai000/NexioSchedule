package com.haooz.chedule.ui.activities.classschedule

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.appearance.CardContentAlignment
import com.haooz.chedule.data.appearance.CardTextColor
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.SpecialBlock
import com.haooz.chedule.data.util.nowLocalTime
import com.haooz.chedule.ui.components.CardRevealSpec
import com.haooz.chedule.ui.components.SoftGlassSurface
import com.haooz.chedule.ui.components.rememberRevealPresence
import com.haooz.chedule.ui.components.rememberScheduleRevealReplay
import com.haooz.chedule.ui.components.rememberScheduleRevealState
import com.haooz.chedule.ui.components.scheduleRevealLayer
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.theme.scheduleAccentColor
import com.haooz.chedule.ui.utils.CourseCardSource
import com.haooz.chedule.ui.utils.cardLayerComparatorBy
import com.haooz.chedule.ui.utils.cardLayerItem
import com.haooz.chedule.ui.utils.cardLayerRanksOf
import com.haooz.chedule.ui.utils.pickCardRepresentative
import com.haooz.softglass.backdrop.backdrops.LayerBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.scrolledge.scrollEdge

/**
 * 课表页的呈现方式。
 *
 * [WEEK] 是「节次 × 星期」网格；[TIMELINE] 保持同样的星期分列与卡片，
 * 但纵轴换成真实时间，卡片位置与高度按墙钟算。
 */
enum class ScheduleViewMode { WEEK, TIMELINE }

// ── 时间轴几何 ───────────────────────────────────────────────────────

/** 每分钟的纵向高度：1.2dp → 每小时 72dp，一节 45 分钟约 54dp（与默认卡高一致）。 */
internal val MinuteHeight = 1.2.dp

/** 卡片最小高度：极短的课也要可点。 */
internal const val MIN_CARD_HEIGHT_DP = 22f

// ── 数据模型 ─────────────────────────────────────────────────────────

/** 落在时间轴上的课程块（分钟为当天 00:00 起算）。 */
internal data class TimelineSlot(
    val course: Course,
    val startMinute: Int,
    val endMinute: Int,
    /** 这一格外还有与它起止完全重合的其它课（画圆点；本周真冲突由 [conflictCount] 画数字） */
    val hasMultiple: Boolean = false,
    /** 与这张卡起止完全重合、且本周生效的课程数（含自己）：>=2 表示真冲突，圆点换成数字 */
    val conflictCount: Int = 0,
    /** 同槽被折叠的课程及其独立分钟区间，用于原位截图。 */
    val hiddenSlots: List<TimelineSlot> = emptyList(),
)

/** 时间轴的一列输入：列位置、该列实际显示的教学周、该列课程与状态标记。 */
internal data class TimelineDay(
    /** 列位置（1..7；今日页单列固定 0） */
    val day: Int,
    /** 该列实际显示的教学周（调休列是映射后的周次） */
    val displayWeek: Int,
    /** 该列实际显示的星期：调休列画的是被调星期的课，加课也要落到它上面 */
    val displayDay: Int = day,
    val courses: List<Course>,
    /** 当天的日程（按真实日期匹配），与课程同轴绘制 */
    val agenda: List<AgendaItem> = emptyList(),
    val cancelledIds: Set<String> = emptySet(),
    val exemptIds: Set<String> = emptySet(),
    val isHoliday: Boolean = false,
    val isWorkSwap: Boolean = false,
)

/**
 * 空白处点出的「待添加」槽位。
 *
 * [startMinute] 是卡片上缘的分钟，已吸附到整点 / 15 / 30 / 45（见 [addStartMinuteForTap]）。
 * 卡片仍然以点击处为中心，高度取一节课的时长 [durationMinutes]；点卡片即按这段起止新建课程。
 */
internal data class TimelinePendingAdd(
    val day: Int,
    val startMinute: Int,
    val durationMinutes: Int,
) {
    /** 卡片实际起点：钳进窗口，避免卡片探出上下边界 */
    fun startMinuteIn(windowStart: Int, windowEnd: Int): Int {
        val maxStart = (windowEnd - durationMinutes).coerceAtLeast(windowStart)
        return startMinute.coerceIn(windowStart, maxStart)
    }
}

/**
 * 落在时间轴上的一条日程。
 *
 * [lane]/[laneCount] 只有今日页读：那一页课程与日程同套区间分区、撞时段各占一列；
 * 课表页是整列宽上下叠压，不用这两个字段。
 */
internal data class TimelineAgendaSlot(
    val item: AgendaItem,
    val startMinute: Int,
    val endMinute: Int,
    val lane: Int = 0,
    val laneCount: Int = 1,
)

/** 时间轴的刻度范围：固定铺满一整天 */
internal const val TimelineDayStartMinute = 0
internal const val TimelineDayEndMinute = 24 * 60

/**
 * 整周共用一套刻度：七列各算各的会错行。
 *
 * 窗口恒为 [TimelineDayStartMinute]..[TimelineDayEndMinute]。
 */
internal data class TimelineWeek(
    val windowStart: Int,
    val windowEnd: Int,
    val byDay: Map<Int, List<TimelineSlot>>,
    val agendaByDay: Map<Int, List<TimelineAgendaSlot>> = emptyMap(),
) {
    val windowMinutes: Int get() = windowEnd - windowStart
}

/** 课程在墙钟上的区间（分钟，当天 00:00 起算）。解析失败返回 null，该课不上轴。 */
internal fun courseMinuteRange(course: Course, sectionTimes: Map<Int, String>): Pair<Int, Int>? {
    if (course.hasValidCustomTime()) {
        val s = parseHmMinutes(course.customStartTime) ?: return null
        val e = parseHmMinutes(course.customEndTime) ?: return null
        // 跨午夜截到当天 24:00（轴上没有次日刻度）
        return s to if (e <= s) 24 * 60 else e
    }
    val s = parseHmMinutes(sectionTimes[course.startSection]?.substringBefore('-')?.trim())
        ?: return null
    val e = parseHmMinutes(sectionTimes[course.endSection]?.substringAfter('-')?.trim())
        ?: return null
    if (e <= s) return null
    return s to e
}

internal fun parseHmMinutes(hm: String?): Int? {
    if (hm.isNullOrBlank()) return null
    val parts = hm.split(':')
    if (parts.size != 2) return null
    val h = parts[0].trim().toIntOrNull() ?: return null
    val m = parts[1].trim().toIntOrNull() ?: return null
    if (h !in 0..24 || m !in 0..59) return null
    return (h * 60 + m).coerceIn(0, 24 * 60)
}

/** [minute] 落在哪一节：节内取该节，节间空隙取紧接着的后一节 */
internal fun sectionAtMinute(sectionTimes: Map<Int, String>, minute: Int): Int {
    val sections = sectionTimes.entries.mapNotNull { [section, text] ->
        val parts = text.split('-')
        val start = parseHmMinutes(parts.getOrNull(0)?.trim()) ?: return@mapNotNull null
        val end = parseHmMinutes(parts.getOrNull(1)?.trim()) ?: return@mapNotNull null
        Triple(section, start, end)
    }.sortedBy { it.second }
    if (sections.isEmpty()) return 1
    // 节内：返回所在节
    sections.firstOrNull { minute in it.second..it.third }?.let { return it.first }
    // 空隙：返回开始时间晚于 minute 的最早一节
    sections.firstOrNull { it.second > minute }?.let { return it.first }
    // 晚于末节：归末节
    return sections.last().first
}

/** 落点分钟 → 起始节次：先认「正好等于某节开始」（连排作息里节末也是下一节开头），否则回退 [sectionAtMinute]。 */
internal fun sectionForDropMinute(sectionTimes: Map<Int, String>, minute: Int): Int {
    val exactStart = sectionTimes.entries.firstOrNull { [_, text] ->
        parseHmMinutes(text.substringBefore('-').trim()) == minute
    }?.key
    return exactStart ?: sectionAtMinute(sectionTimes, minute)
}

/** 一节课的分钟数（作息里该节的时长）；解析不出来按 45 分钟。 */
internal fun sectionMinutesOf(sectionTimes: Map<Int, String>, section: Int): Int {
    val text = sectionTimes[section] ?: return 45
    val start = parseHmMinutes(text.substringBefore('-').trim()) ?: return 45
    val end = parseHmMinutes(text.substringAfter('-').trim()) ?: return 45
    return (end - start).takeIf { it in 5..300 } ?: 45
}

internal fun minuteText(minute: Int): String {
    val clamped = minute.coerceIn(0, 24 * 60)
    val h = clamped / 60
    val m = clamped % 60
    return "${if (h < 10) "0$h" else "$h"}:${if (m < 10) "0$m" else "$m"}"
}

/**
 * 空白点击 → 加号卡起点：以点击处为卡片**中心**反推起点，再把起点吸附到整刻。
 *
 * 起点只能是 :00/:15/:30/:45，所以卡片中心最多偏离手指 7.5 分钟（1.2dp/分钟，约 9dp），
 * 看起来仍是「点哪出哪」；换来的卡片上下缘和真实起止对齐，点下去不会跳时间。
 */
internal fun addStartMinuteForTap(tapMinute: Int, durationMinutes: Int): Int =
    snapAddStartMinute(tapMinute - durationMinutes / 2, durationMinutes)

/**
 * 把分钟吸附到整点与一刻钟（15 分钟一档），并保证整张卡不越出当天
 * （末尾不足一刻钟时退到最后一个整刻）。
 */
internal fun snapAddStartMinute(minute: Int, durationMinutes: Int): Int {
    val maxStart = (TimelineDayEndMinute - durationMinutes).coerceAtLeast(TimelineDayStartMinute)
    val snapped = ((minute.coerceIn(TimelineDayStartMinute, TimelineDayEndMinute) + 7) / 15) * 15
    return snapped.coerceAtMost((maxStart / 15) * 15)
}

/** 拖拽落点的分钟精度：5 分钟一档，就近吸附。 */
internal fun snapToFiveMinutes(minute: Int): Int = ((minute.coerceAtLeast(0) + 2) / 5) * 5

/** 加号卡当前覆盖的分钟区间（起点 + 时长）。 */
internal data class MinutePendingSpan(val startMinute: Int, val durationMinutes: Int)

/** 以拖动后的视觉框上下缘为准吸附起止时间，只钳在当天时间轴内。 */
internal fun resizePendingMinuteSpan(
    visualStartMinute: Float,
    visualEndMinute: Float,
): MinutePendingSpan {
    val rawStart = snapToFiveMinutes(visualStartMinute.roundToInt())
    val rawEnd = snapToFiveMinutes(visualEndMinute.roundToInt())
    val start = rawStart.coerceIn(TimelineDayStartMinute, TimelineDayEndMinute)
    val end = rawEnd.coerceAtLeast(start).coerceAtMost(TimelineDayEndMinute)
    return MinutePendingSpan(start, end - start)
}

/** 拖动加号卡时的像素边界：只受当天时间轴限制，不与课程/日程避让。 */
internal fun pendingMinuteResizeLimitsPx(minuteHeightPx: Float): PendingAddResizeLimits? {
    if (minuteHeightPx <= 0f) return null
    return PendingAddResizeLimits(
        minTop = 0f,
        maxBottom = (TimelineDayEndMinute - TimelineDayStartMinute) * minuteHeightPx,
    )
}

/** 轴顶之上的容差（分钟）：超出才算拖出轴顶，避免贴边误杀。 */
internal const val TimelineDropTopToleranceMinutes = 2

/**
 * 卡片顶边 → 落点开始分钟；轴顶之上返回 null（与网格 `localY < 0` 对齐），轴底按整卡不出当天钳位。
 * 与网格「晚于末节贴末节末」的差异来自排版口径：时间轴按墙钟，落点本身就是分钟。
 */
internal fun dropStartMinuteAt(
    layoutTopY: Float,
    laneTopY: Float,
    minuteHeightPx: Float,
    durationMinutes: Int,
    windowStart: Int = TimelineDayStartMinute,
    windowEnd: Int = TimelineDayEndMinute,
): Int? {
    if (minuteHeightPx <= 0f) return null
    val minute = windowStart + ((layoutTopY - laneTopY) / minuteHeightPx).roundToInt()
    if (minute < windowStart - TimelineDropTopToleranceMinutes) return null
    val maxStart = (windowEnd - durationMinutes).coerceAtLeast(windowStart)
    return snapToFiveMinutes(minute).coerceIn(windowStart, maxStart)
}

/**
 * 节内线性映射：卡片在节内的纵向比例 → 分钟。
 * 周视图里自定义时间课按墙钟画卡片（节内线性），反过来读卡片顶边的位置就得到开始时刻。
 * 跨午夜的节按 24 小时回环算跨度。
 */
internal fun minuteAtSectionFraction(sectionStart: Int, sectionEnd: Int, fraction: Float): Int {
    val span = if (sectionEnd > sectionStart) {
        sectionEnd - sectionStart
    } else {
        sectionEnd + 24 * 60 - sectionStart
    }
    return sectionStart + (span * fraction.coerceIn(0f, 1f)).roundToInt()
}

/** 反向映射：分钟 → 节内纵向比例（0..1），与 [minuteAtSectionFraction] 同一口径。 */
internal fun sectionFractionAtMinute(sectionStart: Int, sectionEnd: Int, minute: Int): Float {
    val span = if (sectionEnd > sectionStart) {
        sectionEnd - sectionStart
    } else {
        sectionEnd + 24 * 60 - sectionStart
    }
    if (span <= 0) return 0f
    return ((minute - sectionStart).toFloat() / span).coerceIn(0f, 1f)
}

/**
 * 把一天的课程铺到时间轴上。
 *
 * 与网格同一套出牌逻辑：按 [courseSlotKey]（起止完全重合）归并成一张代表卡（同格只显一张，
 * 其余进小圆点），叠在同一时段的两张卡**整列宽上下叠压**，不拆左右分栏 —— 网格里自定义时间
 * 卡就是按时间插值压在节次卡上的（叠整齐时看着就是一张），时间轴拆成两列会与网格对不上。
 */
internal fun buildTimelineWeek(
    days: List<TimelineDay>,
    sectionTimes: Map<Int, String>,
): TimelineWeek {
    val byDay = HashMap<Int, List<TimelineSlot>>(days.size)
    val agendaByDay = HashMap<Int, List<TimelineAgendaSlot>>(days.size)

    days.forEach { day ->
        val representatives = day.courses
            .groupBy { courseSlotKey(it, sectionTimes) }
            .mapNotNull { [_, group] ->
                val course = pickCardRepresentative(
                    group, day.displayWeek, day.cancelledIds, sectionTimes,
                )
                val range = courseMinuteRange(course, sectionTimes) ?: return@mapNotNull null
                val currentWeekCourses = group.filter { it.isActiveInWeek(day.displayWeek) }
                TimelineSlot(
                    course = course,
                    startMinute = range.first,
                    endMinute = range.second,
                    hasMultiple = group.size > 1,
                    // 只数本周有效的：别周还有课不算冲突
                    conflictCount = currentWeekCourses.size,
                    hiddenSlots = currentWeekCourses
                        .filter { it.id != course.id }
                        .mapNotNull { hidden ->
                            courseMinuteRange(hidden, sectionTimes)?.let { hiddenRange ->
                                TimelineSlot(hidden, hiddenRange.first, hiddenRange.second)
                            }
                        }
                        .sortedWith(
                            cardLayerComparatorBy { it.course.cardLayerItem(day.displayWeek, sectionTimes) }
                        ),
                )
            }
            // 组合序与 zIndex 同一份规则（见 CourseCardLayering）
            .sortedWith(cardLayerComparatorBy { it.course.cardLayerItem(day.displayWeek, sectionTimes) })

        byDay[day.day] = representatives

        if (day.agenda.isNotEmpty()) {
            val agendaSlots = buildAgendaSlots(day.agenda)
            if (agendaSlots.isNotEmpty()) {
                agendaByDay[day.day] = agendaSlots
            }
        }
    }

    // 窗口与内容无关了：没课、没日程、有特殊块，都是同一根 24 小时的轴。
    return TimelineWeek(TimelineDayStartMinute, TimelineDayEndMinute, byDay, agendaByDay)
}

/**
 * 日程铺到时间轴上：与课程卡同一套堆叠规则 —— 整列宽、按分钟落位、彼此叠压。
 *
 * 今日页需要课程与日程各占一列同屏展示，那套分栏由 `buildTodayTimelineLayout` 算，不走这里。
 */
internal fun buildAgendaSlots(agenda: List<AgendaItem>): List<TimelineAgendaSlot> {
    return agenda.mapNotNull { item ->
        item.minuteRange()?.let { [start, end] -> TimelineAgendaSlot(item, start, end) }
    }
        // 与课程卡同一规则：开始越早的越晚画、越在上面
        .sortedWith(cardLayerComparatorBy { it.item.cardLayerItem() })
}

// ── 拖拽几何 ─────────────────────────────────────────────────────────

/** 节次 → 开始分钟；节次表里没有这一节时返回 null。 */
internal fun sectionStartMinute(sectionTimes: Map<Int, String>, section: Int): Int? =
    parseHmMinutes(sectionTimes[section]?.substringBefore('-')?.trim())

/** 节次 → 结束分钟；节次表里没有这一节时返回 null。 */
internal fun sectionEndMinute(sectionTimes: Map<Int, String>, section: Int): Int? =
    parseHmMinutes(sectionTimes[section]?.substringAfter('-', "")?.trim())

/** 时间轴拖拽的落点：目标列的数据坐标（调休列已映射）与吸附后的开始分钟。 */
data class MinuteDragTarget(
    /** 列星期（几何坐标）：吸附、按列找中心都用它 */
    val columnDay: Int,
    /** 数据星期：调休列与列星期不同，写库要用它 */
    val dayOfWeek: Int,
    val week: Int,
    val startMinute: Int,
)

/**
 * 时间轴拖拽的几何登记处。
 *
 * 时间轴没有「节次 × 星期」的点阵几何，落点只能按分钟算：每列把自身的 LayoutCoordinates
 * 登记进来，拖拽时用浮层卡片顶边的 root Y 反推分钟。存坐标对象而不是当场快照 ——
 * 滚动与回弹都会改变位置，读的那一刻才是准的。
 */
class TimelineDragProbe {
    private class Lane(
        val page: Int,
        val columnDay: Int,
        val dataDay: Int,
        val dataWeek: Int,
        /** 休课日列（教学周重组把这一天整列摘掉）：能命中但不能落，口径与网格一致 */
        val droppable: Boolean,
        val coords: LayoutCoordinates,
    )

    // 键是 (物理页, 列星期)：滚动时 onGloballyPositioned 每帧都会回调，用 Int 键避免每帧建 Pair
    private val lanes = mutableMapOf<Int, Lane>()

    private fun laneKey(page: Int, columnDay: Int): Int = page * 8 + columnDay

    /** 每分钟的像素高度，由时间轴页在组合期按当前密度写入。 */
    var minuteHeightPx: Float = 0f

    /** 卡面相对布局框的内缩（px），同样由时间轴页写入：浮层按卡面尺寸画，换算落点要扣掉它。 */
    var cardInsetPx: Float = 0f

    /** 卡片最小高度（px）：极短的课卡片也会撑到这么高，落点遮罩必须跟着撑，否则两者不齐。 */
    var minCardHeightPx: Float = 0f
    var windowStart: Int = TimelineDayStartMinute
    var windowEnd: Int = TimelineDayEndMinute

    /** 列按物理页登记：翻周动画期间相邻两页同时在组合，不按页分会读到邻页的列。 */
    fun registerLane(
        page: Int,
        columnDay: Int,
        dataDay: Int,
        dataWeek: Int,
        droppable: Boolean,
        coords: LayoutCoordinates,
    ) {
        val key = laneKey(page, columnDay)
        val existing = lanes[key]
        if (existing != null && existing.coords === coords &&
            existing.dataDay == dataDay && existing.dataWeek == dataWeek &&
            existing.droppable == droppable
        ) {
            return
        }
        lanes[key] = Lane(page, columnDay, dataDay, dataWeek, droppable, coords)
    }

    fun unregisterLane(page: Int, columnDay: Int) {
        lanes.remove(laneKey(page, columnDay))
    }

    /** 横坐标落在哪一列：列内距离为 0，列外取最近一列（拖到屏边也还有落点）。 */
    fun columnAt(page: Int, x: Float): Int? = laneAt(page, x)?.columnDay

    /** 解析落点：卡片顶边落在哪一列哪一分钟；轴顶之上为 null（见 [dropStartMinuteAt]）。 */
    fun resolve(
        page: Int,
        centerX: Float,
        cardTopY: Float,
        durationMinutes: Int,
    ): MinuteDragTarget? {
        if (minuteHeightPx <= 0f) return null
        val lane = laneAt(page, centerX) ?: return null
        // 休课日列整列空白，落进去的课在本页与今日页都看不见
        if (!lane.droppable) return null
        val originY = lane.coords.positionInRoot().y
        // 浮层顶边是卡面顶边，卡面比排版框内缩 cardInsetPx，扣掉才是真实排版位置
        val layoutTopY = cardTopY - cardInsetPx
        val startMinute = dropStartMinuteAt(
            layoutTopY = layoutTopY,
            laneTopY = originY,
            minuteHeightPx = minuteHeightPx,
            durationMinutes = durationMinutes,
            windowStart = windowStart,
            windowEnd = windowEnd,
        ) ?: return null
        return MinuteDragTarget(
            columnDay = lane.columnDay,
            dayOfWeek = lane.dataDay,
            week = lane.dataWeek,
            startMinute = startMinute,
        )
    }

    /** 落点遮罩的矩形（root 坐标）：本页这一列从目标分钟起，按占用的分钟数铺开。 */
    fun rectOf(page: Int, target: MinuteDragTarget, durationMinutes: Int): Rect? {
        val lane = lanes[laneKey(page, target.columnDay)] ?: return null
        if (!lane.coords.isAttached || minuteHeightPx <= 0f) return null
        val origin = lane.coords.positionInRoot()
        val top = origin.y + (target.startMinute - windowStart) * minuteHeightPx
        // 高度与卡片同一口径：按时长铺开，极短的课撑到最小卡高
        val height = (durationMinutes.coerceAtLeast(0) * minuteHeightPx)
            .coerceAtLeast(minCardHeightPx)
        return Rect(
            left = origin.x,
            top = top,
            right = origin.x + lane.coords.size.width,
            bottom = top + height,
        )
    }

    /** 落点对应卡片的中心（root 坐标）：吸附动画与落地涟漪都以它为准。 */
    fun centerOf(page: Int, target: MinuteDragTarget, cardHeightPx: Float): Offset? {
        val lane = lanes[laneKey(page, target.columnDay)] ?: return null
        if (!lane.coords.isAttached || minuteHeightPx <= 0f) return null
        val origin = lane.coords.positionInRoot()
        return Offset(
            x = origin.x + lane.coords.size.width / 2f,
            // 卡面顶边 = 布局顶边 + 内缩；加上半张卡面高就是浮层该落到的中心
            y = origin.y + cardInsetPx +
                (target.startMinute - windowStart) * minuteHeightPx + cardHeightPx / 2f,
        )
    }

    private fun laneAt(page: Int, x: Float): Lane? =
        lanes.values
            .filter { it.page == page && it.coords.isAttached }
            .minByOrNull { lane ->
                val origin = lane.coords.positionInRoot()
                val left = origin.x
                val right = origin.x + lane.coords.size.width
                when {
                    x < left -> left - x
                    x > right -> x - right
                    else -> 0f
                }
            }
}

// ── 外观参数 ─────────────────────────────────────────────────────────

/** 时间轴卡片沿用网格卡片的外观量（同一张 `CourseCard`，参数一一对应）。 */
internal data class TimelineCardStyle(
    val isDark: Boolean,
    /** 柔光玻璃采样源（Android 才有实现；null = 纯色表面）。 */
    val softGlassSurface: SoftGlassSurface?,
    val cardAlpha: Float,
    val cardSurfaceAlpha: Float,
    val solidBacking: Color?,
    val cardHeightPerSection: Float,
    val cardCornerRadius: Float,
    val cardContentAlignment: CardContentAlignment,
    val cardTextColor: CardTextColor,
    val cardTextScale: Float,
    val showClassroom: Boolean,
    val showTeacher: Boolean,
)

// ── 页面 ─────────────────────────────────────────────────────────────

/**
 * 时间轴版周页：左侧时间刻度 + 右侧按天分列，卡片仍是网格那张 `CourseCard`。
 *
 * 与网格共用滚动容器（同一个 `ScrollState`）与 `SharedScrollBehavior`，
 * 顶栏折叠、回弹与翻周手感与网格一致。
 */
@Composable
internal fun TimelineWeekGrid(
    days: List<TimelineDay>,
    sectionTimes: Map<Int, String>,
    isTablet: Boolean,
    isCurrentWeekView: Boolean,
    style: TimelineCardStyle,
    contentTopPadding: Dp,
    contentBottomPadding: Dp,
    scrollState: ScrollState,
    scrollBehavior: SharedScrollBehavior?,
    onCourseClick: (Course, Rect, Int) -> Unit,
    expandedCourseIds: Set<String> = emptySet(),
    /** 长按课程（root 坐标的卡片中心与尺寸，见 `CourseCard.onLongPressStart`） */
    onCourseLongPress: (Course, Float, Float, Float, Float, Int) -> Unit = { _, _, _, _, _, _ -> },
    /** 点空白时段：[TimelineDay] + 落点的当天分钟 */
    onEmptyTap: (TimelineDay, Int) -> Unit = { _, _ -> },
    /** 长按起浮层时要隐藏的原卡（课程 id 到教学周），与网格同源 */
    hiddenSlotsState: DraggingSlotsState? = null,
    /** 加号卡片被点：[TimelineDay] + 卡片实际起始分钟 + 时长 */
    onPendingAddClick: (TimelineDay, Int, Int) -> Unit = { _, _, _ -> },
    /** 上下滑动加号卡：回写新的起点与时长 */
    onPendingAddResize: (TimelinePendingAdd) -> Unit = {},
    /** 点日程卡片：打开全屏展开浮层（第二个参数是卡片的屏幕矩形） */
    onAgendaExpand: (AgendaItem, Rect) -> Unit = { _, _ -> },
    /** 特殊时间块（早读/午自习等），按真实时间画成横带；默认空。 */
    specialBlocks: List<SpecialBlock> = emptyList(),
    pendingAdd: TimelinePendingAdd? = null,
    /** 当前物理页号：拖拽探针按页登记列，翻周动画中不会读到邻页 */
    page: Int = 0,
    /** 时间轴拖拽的几何登记处（上层按分钟算落点） */
    dragProbe: TimelineDragProbe? = null,
    /** 教学周重组摘掉的列：能命中但不能落 */
    blockedColumns: Set<Int> = emptySet(),
    /** 页面级触控状态：自定义时间课长按后交给页面 tracker 跟手 */
    touchState: ScheduleTouchState? = null,
    @Suppress("ModifierParameter") modifier: Modifier = Modifier,
    /** 页级玻璃节点：插在「横线之下、卡片之上」，否则半透明卡片会透出横线 */
    glassBehindCards: @Composable (Modifier) -> Unit = {},
) {
    val density = LocalDensity.current
    val sectionColumnWidth = scheduleSectionColumnWidth(isTablet)
    // 周页 lambda 只传容器，拖拽集合的变化在本 composable 内订阅
    val activeHiddenSlots = hiddenSlotsState?.slots.orEmpty()
    // 当前时间：与今日页共用宿主的分钟 tick，此处只拿稳定 State 不读 .intValue
    val appMinuteClock = rememberAppMinuteClock()

    // 键取数据本身而不是 lambda：调用方的 lambda 每次重组都是新实例
    val layout = remember(days, sectionTimes) {
        buildTimelineWeek(days, sectionTimes)
    }
    // 拖拽探针的刻度口径只随密度与窗口变：写普通字段，不进重组
    val minuteHeightPx = with(density) { MinuteHeight.toPx() }
    SideEffect {
        dragProbe?.let { probe ->
            probe.minuteHeightPx = minuteHeightPx
            probe.cardInsetPx = with(density) { CourseCardInnerInset.toPx() }
            probe.minCardHeightPx = with(density) { MIN_CARD_HEIGHT_DP.dp.toPx() }
            probe.windowStart = layout.windowStart
            probe.windowEnd = layout.windowEnd
        }
    }
    val gridHeight = MinuteHeight * layout.windowMinutes.toFloat()
    // 横带与课程卡同处 TimelineAxis 的 fillMaxWidth 坐标系，外层 Column 已扣过屏边距，
    // 这里只需跳过左侧时间列；SpecialBandOverlay 内部自己留了 2dp 横缝。
    val dayRange = remember(days) { days.map { it.displayDay } }

    // 视口高度只在 BoxWithConstraints 里拿得到：纵向滚动的子内容测量时高度是无限的。
    // 有了它才能把「现在」摆到正中间。
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // 正常情况这里是有限值；万一宿主给了无界高度，退回 0（那就只对齐到「现在」不居中），
        // 不去 roundToPx 一个 Infinity。
        val viewportHeightPx = if (maxHeight.value.isFinite()) {
            with(density) { maxHeight.roundToPx() }
        } else {
            0
        }
        val nowOffsetInContentPx = remember(contentTopPadding, viewportHeightPx) {
            val topPadPx = with(density) { contentTopPadding.roundToPx() }.coerceAtLeast(0)
            val minuteHeightPx = with(density) { MinuteHeight.toPx() }
            topPadPx + (nowMinuteOfDay() * minuteHeightPx).roundToInt()
        }
        val targetScrollPx = remember(nowOffsetInContentPx, viewportHeightPx, isCurrentWeekView) {
            // 视口高度还不知道（0 / 无界）时先不算目标：等真高度到了再一次性落位
            if (!isCurrentWeekView || viewportHeightPx <= 0) return@remember 0
            (nowOffsetInContentPx - viewportHeightPx / 2).coerceAtLeast(0)
        }
        // 首帧就位：交棒机制见 [rememberTimelinePlacement]，这里只接位移
        val handoffPending = rememberTimelinePlacement(scrollState, targetScrollPx)
        // 归零后摘掉位移修饰符：留着它每滚一像素都要重放置整条内容

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .scrollEdge(scrollState, scrollBehavior)
                .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove)
                .then(
                    if (scrollBehavior != null) {
                        Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                    } else Modifier
                )
                .verticalScroll(scrollState)
                // 顶部避让顶栏、底部留白：与网格同一套算法（高度不进测量链）
                .layout { measurable, constraints ->
                    val topPad = contentTopPadding.roundToPx().coerceAtLeast(0)
                    val bottomPad = contentBottomPadding.roundToPx().coerceAtLeast(0)
                    val placeable = measurable.measure(
                        constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
                    )
                    layout(placeable.width, placeable.height + topPad + bottomPad) {
                        placeable.place(0, topPad)
                    }
                }
                // 首帧位移单独走 offset：它在**放置阶段**读滚动值，滚起来只会重放置，不会重测量
                // （把这段判断塞进上面的 layout 里，每滚一像素整条时间轴都要重新测量一遍）。
                .then(
                    if (handoffPending > 0) {
                        Modifier.offset {
                            val limit = scrollState.maxValue
                            // 按可滚范围收口：深夜「现在」超出底部时贴底，不露白
                            val settled = if (limit > 0) {
                                handoffPending.coerceAtMost(limit)
                            } else {
                                handoffPending
                            }
                            // 位移 = 滚动值 - 目标（负值 = 上推）
                            IntOffset(0, scrollState.value - settled)
                        }
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (isTablet) Modifier.padding(horizontal = 24.dp) else Modifier.padding(end = 2.dp)
                )
        ) {
            TimelineAxis(
                layout = layout,
                gridHeight = gridHeight,
                sectionColumnWidth = sectionColumnWidth,
                isShowNowLine = isCurrentWeekView,
                nowMinuteState = appMinuteClock.minute,
                isDark = style.isDark,
                glassBehindCards = glassBehindCards,
                specialBands = {
                    specialBlocks.forEach { block ->
                        val start = parseHmMinutes(block.startTime) ?: return@forEach
                        val end = parseHmMinutes(block.endTime) ?: return@forEach
                        val top = MinuteHeight * ((start - layout.windowStart).toFloat())
                        val height = (MinuteHeight * ((maxOf(end, start) - start).toFloat()))
                            .value.coerceAtLeast(MIN_CARD_HEIGHT_DP).dp
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(height)
                                .offset(y = top)
                                .padding(start = sectionColumnWidth)
                        ) {
                            SpecialBandOverlay(
                                name = block.name,
                                startTime = block.startTime,
                                endTime = block.endTime,
                                hasBlur = style.softGlassSurface != null,
                                isDark = style.isDark,
                                cardCornerRadius = style.cardCornerRadius,
                                cardAlpha = style.cardAlpha,
                                cardSurfaceAlpha = style.cardSurfaceAlpha,
                                isTablet = isTablet,
                                softGlassSurface = style.softGlassSurface,
                                items = block.safeItems,
                                dayRange = dayRange,
                            )
                        }
                    }
                },
                // 加号卡提到整条时间轴之上：跨天换位时同一张卡连续滑过去
                overlay = {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val laneCount = days.size.coerceAtLeast(1)
                        val rulerWidthPx = with(density) { sectionColumnWidth.toPx() }
                        val laneWidthPx = ((constraints.maxWidth - rulerWidthPx) / laneCount)
                            .coerceAtLeast(0f)
                        val minuteHeightPx = with(density) { MinuteHeight.toPx() }
                        val haptic = LocalHapticFeedback.current
                        val dayIndex = if (pendingAdd == null) -1 else days.indexOfFirst { it.day == pendingAdd.day }
                        val currentStart =
                            pendingAdd?.startMinuteIn(layout.windowStart, layout.windowEnd) ?: 0
                        val currentDuration = pendingAdd?.durationMinutes ?: 0
                        fun boxOf(
                            laneIndex: Int,
                            startMinute: Int,
                            durationMinutes: Int,
                        ): PendingAddCardBox {
                            val topDp = MinuteHeight * ((startMinute - layout.windowStart).toFloat())
                            val heightDp = MinuteHeight * durationMinutes.toFloat()
                            return PendingAddCardBox(
                                left = rulerWidthPx + laneIndex * laneWidthPx,
                                top = with(density) { topDp.toPx() },
                                width = laneWidthPx,
                                height = with(density) { heightDp.toPx() },
                            )
                        }

                        val target: PendingAddCardBox? = if (pendingAdd != null && dayIndex >= 0) {
                            boxOf(dayIndex, currentStart, currentDuration)
                        } else {
                            null
                        }
                        val resizeLimits = if (pendingAdd != null && dayIndex >= 0) {
                            pendingMinuteResizeLimitsPx(minuteHeightPx)
                        } else {
                            null
                        }
                        val onResize: (PendingAddCardBox) -> PendingAddCardBox =
                            { visual ->
                                if (pendingAdd == null || dayIndex < 0 || minuteHeightPx <= 0f) {
                                    visual
                                } else {
                                    val curStart = pendingAdd.startMinuteIn(layout.windowStart, layout.windowEnd)
                                    val resized = resizePendingMinuteSpan(
                                        visualStartMinute = layout.windowStart + visual.top / minuteHeightPx,
                                        visualEndMinute = layout.windowStart +
                                            (visual.top + visual.height) / minuteHeightPx,
                                    )
                                    if (resized.startMinute != curStart ||
                                        resized.durationMinutes != pendingAdd.durationMinutes
                                    ) {
                                        onPendingAddResize(
                                            pendingAdd.copy(
                                                startMinute = resized.startMinute,
                                                durationMinutes = resized.durationMinutes,
                                            )
                                        )
                                        haptic.performHapticFeedback(
                                            HapticFeedbackType.TextHandleMove
                                        )
                                    }
                                    boxOf(
                                        dayIndex,
                                        resized.startMinute,
                                        resized.durationMinutes,
                                    )
                                }
                            }
                        AnimatedPendingAddCard(
                            target = target,
                            isDark = style.isDark,
                            cardCornerRadius = style.cardCornerRadius,
                            softGlassSurface = style.softGlassSurface,
                            resizeLimits = resizeLimits,
                            onResize = if (resizeLimits != null) onResize else null,
                            onClick = {
                                val day = pendingAdd?.let { current ->
                                    days.firstOrNull { it.day == current.day }
                                }
                                if (pendingAdd != null && day != null) {
                                    onPendingAddClick(
                                        day,
                                        pendingAdd.startMinuteIn(
                                            layout.windowStart,
                                            layout.windowEnd,
                                        ),
                                        pendingAdd.durationMinutes,
                                    )
                                }
                            },
                        )
                    }
                },
            ) {
                days.forEach { day ->
                    TimelineDayLane(
                        slots = layout.byDay[day.day].orEmpty(),
                        agendaSlots = layout.agendaByDay[day.day].orEmpty(),
                        windowStart = layout.windowStart,
                        windowEnd = layout.windowEnd,
                        gridHeight = gridHeight,
                        day = day,
                        sectionTimes = sectionTimes,
                        style = style,
                        isTablet = isTablet,
                        page = page,
                        dragProbe = dragProbe,
                        blockedColumns = blockedColumns,
                        touchState = touchState,
                        onCourseClick = onCourseClick,
                        onCourseLongPress = onCourseLongPress,
                        onAgendaExpand = onAgendaExpand,
                        onEmptyTap = onEmptyTap,
                        isCourseHidden = { it.id in expandedCourseIds || (it.id to day.displayWeek) in activeHiddenSlots },
                        isAgendaHidden = { it.id in expandedCourseIds },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

/**
 * 时间轴骨架：左侧整点刻度 + 主轴竖线 + 每小时一条极淡横线 + 当前时间线。
 *
 * @param columns 主轴右侧的列（课表页是七天列，今日页一列）
 */
@Composable
internal fun TimelineAxis(
    layout: TimelineWeek,
    gridHeight: Dp,
    sectionColumnWidth: Dp,
    isShowNowLine: Boolean,
    /** 稳定 State：每分钟 tick 只重组当前时间线那个小 content */
    nowMinuteState: MutableIntState,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    glassBehindCards: @Composable (Modifier) -> Unit = {},
    /**
     * 只录刻度骨架的采样层。课程卡在层外，采样「壁纸 + 刻度」不会把自己的 RenderNode 录进去。
     * 课表页不传，今日页传页面提供的那一层。
     */
    gridBackdrop: LayerBackdrop? = null,
    /** 特殊时间块横带层（只读）；盖在横线之上、课程卡之下。默认空。 */
    specialBands: @Composable () -> Unit = {},
    /** 页级浮层（加号卡）：盖在所有列之上、当前时间线之下。默认空。 */
    overlay: @Composable BoxScope.() -> Unit = {},
    columns: @Composable RowScope.() -> Unit,
) {
    val accent = scheduleAccentColor()
    val density = LocalDensity.current
    // 每分钟的 intValue 由派生状态吃掉，只重组当前时间线那个小 content
    val showNowLine by remember(
        isShowNowLine, layout.windowStart, layout.windowEnd, nowMinuteState
    ) {
        derivedStateOf {
            isShowNowLine && nowMinuteState.intValue in layout.windowStart..layout.windowEnd
        }
    }
    // 横线口径与周视图网格线一致（深色比亮色略白一档）；时间轴视图时间列右缘另留略深 rail 作唯一主轴，两处口径独立。
    val hourLineColor = NexioTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.09f else 0.05f)
    val railColor = NexioTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.16f else 0.12f)
    val tickColor = NexioTheme.colorScheme.onSurfaceVariantActions
    val sectionWidthPx = with(density) { sectionColumnWidth.toPx() }
    val gapPx = with(density) { 2.dp.toPx() }
    val hairlinePx = with(density) { 1.dp.toPx() }.coerceAtLeast(1f)

    Box(modifier = modifier.fillMaxWidth().height(gridHeight)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (gridBackdrop != null) {
                        Modifier.layerBackdrop(
                            gridBackdrop,
                            recordKey = listOf(
                                layout.windowStart,
                                layout.windowEnd,
                                hourLineColor,
                                railColor,
                            ),
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // 每小时一条极淡横线 + 时间列右缘的主轴，卡片压在它们之上
                    .drawBehind {
                        // 最上方封边：窗口起点那条 hourLine 落在 y=0，下面的循环会跳过，单独补一条
                        drawLine(
                            color = hourLineColor,
                            start = Offset(sectionWidthPx + gapPx, hairlinePx / 2f),
                            end = Offset(size.width, hairlinePx / 2f),
                            strokeWidth = hairlinePx,
                        )
                        var hour = layout.windowStart / 60
                        while (hour <= layout.windowEnd / 60) {
                            // 末尾 24:00 落在 size.height 上，笔画会被切一半：收进半个线宽内
                            val y = ((hour * 60 - layout.windowStart) * MinuteHeight.toPx())
                                .coerceAtMost(size.height - hairlinePx / 2f)
                            if (y > hairlinePx) {
                                drawLine(
                                    color = hourLineColor,
                                    start = Offset(sectionWidthPx + gapPx, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = hairlinePx,
                                )
                            }
                            hour++
                        }
                        drawLine(
                            color = railColor,
                            start = Offset(sectionWidthPx, 0f),
                            end = Offset(sectionWidthPx, size.height),
                            strokeWidth = hairlinePx,
                        )
                    }
            )
        }
        // 玻璃在横线之后、卡片之前：卡片表面是半透明的，玻璃若画在整页最底层，横线会透出来
        glassBehindCards(Modifier.fillMaxWidth().height(gridHeight))
        // 特殊时间块横带：整段按时间定位，与课程卡同一尺度
        specialBands()
        Row(modifier = Modifier.fillMaxWidth().height(gridHeight)) {
            Box(modifier = Modifier.width(sectionColumnWidth).fillMaxHeight()) {
                var hour = layout.windowStart / 60
                while (hour <= layout.windowEnd / 60) {
                    val y = MinuteHeight * ((hour * 60 - layout.windowStart).toFloat())
                    if (y < gridHeight) {
                        Text(
                            text = minuteText(hour * 60),
                            fontSize = 11.sp,
                            color = tickColor,
                            maxLines = 1,
                            textAlign = TextAlign.End,
                            // 刻度文字排在横线下方而不是骑在线上，否则文字被线穿过
                            modifier = Modifier
                                .offset(y = y + 1.dp)
                                .fillMaxWidth()
                                .padding(end = 3.dp),
                        )
                    }
                    hour++
                }
            }
            columns()
        }
        overlay()

        // 当前时间线：单独一个组合作用域，分钟 tick 与淡入淡出都不牵动整条时间轴
        TimelineNowLine(
            show = showNowLine,
            nowMinuteState = nowMinuteState,
            windowStart = layout.windowStart,
            sectionColumnWidth = sectionColumnWidth,
            accent = accent,
        )
    }
}

/** 当前时间线：气泡右缘贴主轴，横线从主轴起画。进度与分钟 tick 只在绘制期/自身小作用域读。 */
@Composable
private fun TimelineNowLine(
    show: Boolean,
    nowMinuteState: MutableIntState,
    windowStart: Int,
    sectionColumnWidth: Dp,
    accent: Color,
) {
    val nowAlphaState = animateFloatAsState(
        targetValue = if (show) 1f else 0f,
        animationSpec = tween(CardRevealSpec.ENTER_MILLIS, easing = FastOutSlowInEasing),
        label = "timelineNowLine",
    )
    // 只有起止各翻一次的布尔进组合；透明度在 graphicsLayer 绘制期读。
    val mounted by remember { derivedStateOf { nowAlphaState.value > 0.01f } }
    val fading by remember { derivedStateOf { nowAlphaState.value < 1f } }
    if (!mounted) return
    Box(
        modifier = Modifier
            .fillMaxSize()
            // 稳态不挂图层：这是一个整天高的 Box，能省则省
            .then(
                if (fading) Modifier.graphicsLayer { alpha = nowAlphaState.value } else Modifier
            )
    ) {
        // .intValue 只在这个小作用域读，tick 不重组整条时间轴
        val minute = nowMinuteState.intValue
        val nowTop = MinuteHeight * ((minute - windowStart).toFloat())
        val bubbleInset = 2.dp
        Box(
            modifier = Modifier
                .offset(x = bubbleInset, y = nowTop - 8.dp)
                .width(sectionColumnWidth - bubbleInset)
                .height(16.dp)
                .clip(ContinuousRoundedRectangle(8.dp))
                .background(accent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = minuteText(minute),
                fontSize = 12.sp,
                color = Color.White,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
        Box(
            modifier = Modifier
                .offset(x = sectionColumnWidth, y = nowTop - 0.75.dp)
                .padding(end = 2.dp)
                .fillMaxWidth()
                .height(1.5.dp)
                .background(accent.copy(alpha = 0.85f))
        )
    }
}

/**
 * 一列时间轴：空白点击层 + 课程卡 + 待添加的加号卡片。
 */
@Composable
private fun TimelineDayLane(
    slots: List<TimelineSlot>,
    agendaSlots: List<TimelineAgendaSlot>,
    windowStart: Int,
    windowEnd: Int,
    gridHeight: Dp,
    day: TimelineDay,
    sectionTimes: Map<Int, String>,
    style: TimelineCardStyle,
    isTablet: Boolean,
    page: Int,
    dragProbe: TimelineDragProbe?,
    blockedColumns: Set<Int>,
    touchState: ScheduleTouchState?,
    onCourseClick: (Course, Rect, Int) -> Unit,
    onCourseLongPress: (Course, Float, Float, Float, Float, Int) -> Unit,
    onAgendaExpand: (AgendaItem, Rect) -> Unit,
    onEmptyTap: (TimelineDay, Int) -> Unit,
    isCourseHidden: (Course) -> Boolean,
    isAgendaHidden: (AgendaItem) -> Boolean,
    modifier: Modifier = Modifier,
) {
    // 课程与日程同一条层序：整列（含被折叠的课）按全应用同一份规则算一次，卡片只查表。
    val layerRanks = remember(day.courses, day.agenda, day.displayWeek, sectionTimes) {
        cardLayerRanksOf(day.courses, day.agenda, day.displayWeek, sectionTimes)
    }
    // 列坐标只登记一次（对象稳定，位置查询是实时的）；翻页/摘列时撤掉，避免读到幽灵列
    DisposableEffect(dragProbe, page, day.day) {
        onDispose { dragProbe?.unregisterLane(page, day.day) }
    }
    Box(
        modifier = modifier
            .height(gridHeight)
            .onGloballyPositioned { coords ->
                dragProbe?.registerLane(
                    page = page,
                    columnDay = day.day,
                    dataDay = day.displayDay,
                    dataWeek = day.displayWeek,
                    droppable = day.day !in blockedColumns,
                    coords = coords,
                )
            }
    ) {
        // 空白点击层：卡片自己消费点击，这里只接落在空时段上的点（空列也要能加课）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(day.day, slots, agendaSlots, windowStart, windowEnd) {
                    detectTapGestures { offset ->
                        val minute = windowStart + (offset.y / MinuteHeight.toPx()).toInt()
                        if (minute !in windowStart..<windowEnd) return@detectTapGestures
                        if (slots.any { minute >= it.startMinute && minute < it.endMinute }) {
                            return@detectTapGestures
                        }
                        // 日程占住的时段同样不算空白，否则会在日程卡下面偷偷立一张加号卡
                        if (agendaSlots.any { minute >= it.startMinute && minute < it.endMinute }) {
                            return@detectTapGestures
                        }
                        onEmptyTap(day, minute)
                    }
                }
        )
        // 日程卡与课程卡同一套版式与堆叠规则：整列宽、按分钟落位、层级查同一张层序表
        if (agendaSlots.isNotEmpty()) {
            agendaSlots.forEach { slot ->
                val top = MinuteHeight * ((slot.startMinute - windowStart).toFloat())
                val heightDp = (MinuteHeight * ((slot.endMinute - slot.startMinute).toFloat()))
                    .value.coerceAtLeast(MIN_CARD_HEIGHT_DP)
                AgendaTimelineCard(
                    item = slot.item,
                    startMinute = slot.startMinute,
                    endMinute = slot.endMinute,
                    isDark = style.isDark,
                    cardCornerRadius = style.cardCornerRadius,
                    cardHeightDp = heightDp,
                    isTablet = isTablet,
                    softGlassSurface = style.softGlassSurface,
                    cardAlpha = style.cardAlpha,
                    cardSurfaceAlpha = style.cardSurfaceAlpha,
                    solidBackingColor = style.solidBacking,
                    cardContentAlignment = style.cardContentAlignment,
                    cardTextColor = style.cardTextColor,
                    cardTextScale = style.cardTextScale,
                    showLocation = style.showClassroom,
                    showNote = style.showTeacher,
                    captureSource = CourseCardSource.Schedule,
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isAgendaHidden(slot.item)) 0f else 1f)
                        .offset(y = top)
                        .zIndex((layerRanks[slot.item.id] ?: 0).toFloat()),
                    onClick = { anchor -> onAgendaExpand(slot.item, anchor) },
                )
            }
        }
        // 卡片层始终组合，slots 清空时由 presence 留住旧卡播完退场
        TimelineCardsLayer(
            slots = slots,
            windowStart = windowStart,
            displayWeek = day.displayWeek,
            style = style,
            isTablet = isTablet,
            isCourseActive = { it.isActiveInWeek(day.displayWeek) },
            isCourseHoliday = { day.isHoliday && it.id !in day.exemptIds },
            isCourseCancelled = { it.id in day.cancelledIds },
            isWorkSwap = day.isWorkSwap,
            isCourseHidden = isCourseHidden,
            layerRanks = layerRanks,
            touchState = touchState,
            onCourseClick = { course, anchor -> onCourseClick(course, anchor, day.displayWeek) },
            onCourseLongPress = { course, cx, cy, w, h ->
                onCourseLongPress(course, cx, cy, w, h, day.displayWeek)
            },
        )
    }
}

/**
 * 把一组 slot 铺成卡片：位置取分钟差、高度取时长，整列宽（与网格一致）。
 *
 * 叠压的卡按上面的顺序上下覆盖，不并排分栏；卡宽就是列宽，
 * 左右各 2dp 的缝由 `CourseCard` 自己留，外面再补会比网格窄。
 */
@Composable
internal fun TimelineCardsLayer(
    slots: List<TimelineSlot>,
    windowStart: Int,
    displayWeek: Int,
    style: TimelineCardStyle,
    isTablet: Boolean,
    isCourseActive: (Course) -> Boolean,
    isCourseHoliday: (Course) -> Boolean,
    isCourseCancelled: (Course) -> Boolean,
    isWorkSwap: Boolean,
    isCourseHidden: (Course) -> Boolean = { false },
    /** 本列层序表（id → 层级）：课程与日程共用 */
    layerRanks: Map<String, Int> = emptyMap(),
    /** 页面级触控状态：自定义时间课拖拽时把指针登记给页面 tracker */
    touchState: ScheduleTouchState? = null,
    onCourseClick: (Course, Rect) -> Unit,
    onCourseLongPress: (Course, Float, Float, Float, Float) -> Unit = { _, _, _, _, _ -> },
) {
    // 隐藏副本保持真实位置与时长，并在代表卡之前绘制。
    slots.forEach { slot ->
        slot.hiddenSlots.forEach { hiddenSlot ->
            val hidden = hiddenSlot.course
            key("capture-${hidden.id}") {
                TimelineSlotCard(
                    course = hidden,
                    top = MinuteHeight * (hiddenSlot.startMinute - windowStart).toFloat(),
                    heightDp = (MinuteHeight * (hiddenSlot.endMinute - hiddenSlot.startMinute).toFloat())
                        .value.coerceAtLeast(MIN_CARD_HEIGHT_DP).dp,
                    startMinute = hiddenSlot.startMinute,
                    endMinute = hiddenSlot.endMinute,
                    style = style,
                    isTablet = isTablet,
                    isActive = true,
                    isHoliday = isCourseHoliday(hidden),
                    isCancelled = isCourseCancelled(hidden),
                    isWorkSwap = isWorkSwap,
                    hasMultiple = slot.hasMultiple,
                    conflictCount = slot.conflictCount,
                    isHidden = false,
                    revealModifier = Modifier,
                    captureOnly = true,
                    // 只用于逐卡录制，永远垫底，不能抢点击
                    zIndex = -1f,
                    onClick = { _ -> },
                    onLongPress = { _, _, _, _ -> },
                )
            }
        }
    }

    // 身份只按 course.id；状态翻转不算增删，交给 replay
    val cardPresence = rememberRevealPresence(slots) { it.course.id }
    cardPresence.forEach { presence ->
        val slot = presence.value
        val top = MinuteHeight * ((slot.startMinute - windowStart).toFloat())
        val heightDp = (MinuteHeight * ((slot.endMinute - slot.startMinute).toFloat()))
            .value.coerceAtLeast(MIN_CARD_HEIGHT_DP)
        key(presence.key) {
            val isActive = isCourseActive(slot.course)
            val cardReveal = rememberScheduleRevealState(
                visible = presence.visible,
                animateEnter = presence.animateEnter,
            )
            // 调课落地只让新状态淡入，翻周换基线不播
            val stateReveal = rememberScheduleRevealReplay(
                epoch = displayWeek,
                state = isActive,
            )
            val revealModifier = when {
                cardReveal.isAnimating -> Modifier.scheduleRevealLayer(cardReveal)
                stateReveal.isAnimating -> Modifier.scheduleRevealLayer(stateReveal)
                else -> Modifier
            }
            TimelineSlotCard(
                course = slot.course,
                top = top,
                heightDp = heightDp.dp,
                startMinute = slot.startMinute,
                endMinute = slot.endMinute,
                style = style,
                isTablet = isTablet,
                isActive = isActive,
                isHoliday = isCourseHoliday(slot.course),
                isCancelled = isCourseCancelled(slot.course),
                isWorkSwap = isWorkSwap,
                hasMultiple = slot.hasMultiple,
                conflictCount = slot.conflictCount,
                isHidden = isCourseHidden(slot.course),
                revealModifier = revealModifier,
                captureOnly = false,
                touchState = touchState,
                zIndex = (layerRanks[slot.course.id] ?: 0).toFloat(),
                onClick = { anchor -> onCourseClick(slot.course, anchor) },
                onLongPress = { cx, cy, w, h -> onCourseLongPress(slot.course, cx, cy, w, h) },
            )
        }
    }
}

/** 时间轴上一张卡：代表卡与「只作截图的副本」共用同一套外观参数。 */
@Composable
private fun TimelineSlotCard(
    course: Course,
    top: Dp,
    heightDp: Dp,
    startMinute: Int,
    endMinute: Int,
    style: TimelineCardStyle,
    isTablet: Boolean,
    isActive: Boolean,
    isHoliday: Boolean,
    isCancelled: Boolean,
    isWorkSwap: Boolean,
    hasMultiple: Boolean,
    conflictCount: Int,
    isHidden: Boolean,
    @Suppress("ModifierParameter") revealModifier: Modifier,
    captureOnly: Boolean,
    touchState: ScheduleTouchState? = null,
    /** 叠压层级：与层序表同值，越大越靠上 */
    zIndex: Float = 0f,
    onClick: (Rect) -> Unit,
    onLongPress: (Float, Float, Float, Float) -> Unit,
) {
    CourseCard(
        modifier = Modifier
            .fillMaxWidth()
            .offset(y = top)
            .zIndex(zIndex)
            .then(revealModifier)
            // 副本画在代表卡下层、几乎全透明：视觉不可见，但逐卡录制能拿到内容
            .then(if (captureOnly) Modifier.alpha(0.002f) else Modifier),
        course = course,
        // 原位隐形而非摘掉整卡，否则后续卡会串位
        isDragging = isHidden,
        // 按 customCardHeightDp 定高，与网格自定义时间课同一路径
        customCardHeightDp = heightDp.value,
        isDark = style.isDark,
        isCurrentWeek = isActive,
        isHoliday = isHoliday,
        isCourseCancelled = isCancelled,
        isWorkSwap = isWorkSwap,
        hasMultipleCourses = hasMultiple,
        conflictCourseCount = conflictCount,
        softGlassSurface = style.softGlassSurface,
        cardAlpha = style.cardAlpha,
        cardSurfaceAlpha = style.cardSurfaceAlpha,
        solidBackingColor = style.solidBacking,
        cardHeightPerSection = style.cardHeightPerSection,
        cardCornerRadius = style.cardCornerRadius,
        isTablet = isTablet,
        cardContentAlignment = style.cardContentAlignment,
        cardTextColor = style.cardTextColor,
        cardTextScale = style.cardTextScale,
        // 时间轴视图所有卡都显示顶部/底部时间
        timeStartMinute = startMinute,
        timeEndMinute = endMinute,
        showClassroom = style.showClassroom,
        showTeacher = style.showTeacher,
        // 能拖的只有本周真卡：截图副本要出像素，非本周卡没有落点（拖了也只是吞掉手势）
        touchState = if (captureOnly || !isActive) null else touchState,
        onClick = onClick,
        onLongPressStart = onLongPress,
    )
}

// ── 小工具 ───────────────────────────────────────────────────────────

/** 时间轴首帧落位的「位移交棒」（课表页与今日页共用） */
@Composable
internal fun rememberTimelinePlacement(
    scrollState: ScrollState,
    targetScrollPx: Int,
    /** 落位真的完成时回调落定的像素：今日页借此把「已落位」与位置写进跨天共享量。 */
    onPlaced: (Int) -> Unit = {},
): Int {
    // true = 已经交给真实滚动值了，之后只看用户
    val placed = remember { mutableIntStateOf(0) }
    val latestOnPlaced by rememberUpdatedState(onPlaced)

    LaunchedEffect(targetScrollPx) {
        if (placed.intValue != 0 || targetScrollPx <= 0) return@LaunchedEffect
        // 等第一轮测量给出可滚范围。用有限轮询而不是 snapshotFlow.first：
        // 内容若比视口还短，maxValue 永远是 0，挂起等条件就再也回不来了。
        var limit = 0
        var guard = 0
        while (guard++ < 8) {
            limit = scrollState.maxValue
            if (limit > 0) break
            withFrameNanos { }
        }
        val settled = targetScrollPx.coerceAtMost(limit)
        scrollState.scrollTo(settled)
        // scrollTo 落地后才摘位移：这一帧位移正好是 0，交接看不出缝
        placed.intValue = 1
        latestOnPlaced(settled)
    }

    return if (placed.intValue != 0) 0 else targetScrollPx.coerceAtLeast(0)
}

/** 今日页与课表时间轴共用的分钟时钟，宿主只起一个 tick。 */
@Stable
class AppMinuteClock {
    val minute = mutableIntStateOf(nowMinuteOfDay())
}

/** 宿主（主 pager 外层）提供；没有宿主的预览 / 独立调用自动回退到本地时钟。 */
val LocalAppMinuteClock = compositionLocalOf<AppMinuteClock?> { null }

@Composable
internal fun rememberAppMinuteClock(): AppMinuteClock {
    val provided = LocalAppMinuteClock.current
    val fallback = remember { AppMinuteClock() }
    if (provided == null) {
        LaunchedEffect(Unit) {
            while (true) {
                fallback.minute.intValue = nowMinuteOfDay()
                delay(millisUntilNextMinute().milliseconds)
            }
        }
    }
    return provided ?: fallback
}

internal fun nowMinuteOfDay(): Int {
    val now = nowLocalTime()
    return now.hour * 60 + now.minute
}

/** 距下一个整分钟还有多少毫秒（当前时间气泡按分钟翻字用）。 */
internal fun millisUntilNextMinute(): Long {
    val now = nowLocalTime()
    return (60_000L - now.second * 1000L).coerceIn(200L, 60_000L)
}
