package com.haooz.chedule.ui.activities.today

import com.haooz.chedule.ui.components.PageMountGate
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.haooz.chedule.data.appearance.CardContentAlignment
import com.haooz.chedule.data.appearance.CardTextColor
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.ui.activities.classschedule.AgendaTimelineCard
import com.haooz.chedule.ui.activities.classschedule.AnimatedPendingAddCard
import com.haooz.chedule.ui.activities.classschedule.CourseCard
import com.haooz.chedule.ui.activities.classschedule.MIN_CARD_HEIGHT_DP
import com.haooz.chedule.ui.activities.classschedule.MinuteHeight
import com.haooz.chedule.ui.activities.classschedule.PendingAddCardBox
import com.haooz.chedule.ui.activities.classschedule.TimelineAgendaSlot
import com.haooz.chedule.ui.activities.classschedule.TimelineAxis
import com.haooz.chedule.ui.activities.classschedule.TimelineDayEndMinute
import com.haooz.chedule.ui.activities.classschedule.TimelineDayStartMinute
import com.haooz.chedule.ui.activities.classschedule.TimelineWeek
import com.haooz.chedule.ui.activities.classschedule.addStartMinuteForTap
import com.haooz.chedule.ui.activities.classschedule.parseHmMinutes
import com.haooz.chedule.ui.activities.classschedule.pendingMinuteResizeLimitsPx
import com.haooz.chedule.ui.activities.classschedule.rememberAppMinuteClock
import com.haooz.chedule.ui.activities.classschedule.resizePendingMinuteSpan
import com.haooz.chedule.ui.components.SoftGlassSurface
import com.haooz.chedule.ui.utils.CardLayerItem
import com.haooz.chedule.ui.utils.CourseCardSource
import com.haooz.chedule.ui.utils.cardLayerComparatorBy
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.LayerBackdrop
import com.haooz.softglass.glass.SoftGlassStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/** 今日页时间轴的刻度列宽：与课表页手机端一致，两页观感对齐。 */
private val TodayTimelineAxisWidth = 36.dp

/**
 * 今日页空白点出的加号卡片：卡片以点击处为中心，起点吸附到整点与一刻钟
 * （与课表页时间轴同一口径，见 [addStartMinuteForTap]），高度按一节课算。
 */
private data class TodayPendingAdd(
    val startMinute: Int,
    val durationMinutes: Int,
)

/**
 * 今日页时间轴的卡片外观：与课表页 `CourseCard` 一一对应，字号由 [cardTextScale] 额外 ×1.2。
 *
 * [cornerRadius] 由宿主传当前外观配置（平板 ×1.3），展开形变的起点才对得上卡面；
 * 缺省值只在单独预览本页时兜底。
 */
internal data class TodayTimelineStyle(
    val isDark: Boolean,
    val isTablet: Boolean = false,
    val cornerRadius: Float = TodayCardCornerRadius.value,
    val showClassroom: Boolean = true,
    val showTeacher: Boolean = true,
    // 以下与课表页 CourseCard 一一对应：今日页时间轴直接复用同一张卡的外观
    val softGlassSurface: SoftGlassSurface? = null,
    /** 课程卡实时采样源：壁纸 + 只录刻度骨架的那一层。 */
    val glassBackdrop: GlassBackdrop? = null,
    val glassStyle: SoftGlassStyle? = null,
    /** 只录刻度骨架的层，挂在 TimelineAxis 内部；课程卡在层外采样它。 */
    val gridBackdrop: LayerBackdrop? = null,
    val cardAlpha: Float = 0.12f,
    val cardSurfaceAlpha: Float = 0.34f,
    val solidBackingColor: Color? = null,
    val cardContentAlignment: CardContentAlignment = CardContentAlignment.CENTER_CENTER,
    val cardTextColor: CardTextColor = CardTextColor.COLORFUL,
    /** 已经乘过 1.2 的最终字号倍率（课表页当前倍率 × 1.2）。 */
    val cardTextScale: Float = 1f,
    val isCurrentWeek: Boolean = true,
    val isHoliday: Boolean = false,
    val isWorkSwap: Boolean = false,
    val isCourseCancelled: Boolean = false,
)

/** 今日页时间轴课程块：同一重叠组里的课各占一列，不折叠成代表卡。 */
private data class TodayTimelineSlot(
    val course: Course,
    val startMinute: Int,
    val endMinute: Int,
    val lane: Int,
    val laneCount: Int,
)

/** 今日页时间轴上的一条：课程与日程共用同一套区间分区，撞时段各占一列。 */
private data class TodayLaneEntry(
    val id: String,
    val startMinute: Int,
    val endMinute: Int,
    val course: Course? = null,
    val agenda: AgendaItem? = null,
)

private data class TodayTimelineLayout(
    val courses: List<TodayTimelineSlot>,
    val agenda: List<TimelineAgendaSlot>,
)

/**
 * 今日页自己的时间轴布局：按真实时间区间找重叠链，链内做区间分区分配列。
 *
 * 课表页的 `buildTimelineWeek` 会把同槽课折成一张代表卡 + 数字角标；今日页要完整展示，
 * 所以这里不复用那套折叠，只把重叠的课横向分栏，非重叠的课仍占满整行。
 *
 * 日程与课程同链同分区：各算各的分栏会在撞时段时互相压掉半张，共用一套列号就一人一半。
 */
private fun buildTodayTimelineLayout(
    courses: List<Course>,
    sectionTimes: Map<Int, String>,
    agenda: List<AgendaItem>,
): TodayTimelineLayout {
    val entries = buildList {
        timedCourses(courses, sectionTimes).forEach { timed ->
            add(
                TodayLaneEntry(
                    id = timed.course.id,
                    startMinute = timed.startMinute,
                    endMinute = timed.endMinute,
                    course = timed.course,
                )
            )
        }
        agenda.forEach { item ->
            val range = item.minuteRange() ?: return@forEach
            add(
                TodayLaneEntry(
                    id = item.id,
                    startMinute = range.first,
                    endMinute = range.second,
                    agenda = item,
                )
            )
        }
    }.sortedWith(compareBy({ it.startMinute }, { it.endMinute }, { it.id }))
    if (entries.isEmpty()) return TodayTimelineLayout(emptyList(), emptyList())

    // 重叠链：相邻两条相交才算同链，首尾相接不算（与 `overlapChains` 同口径）
    val chains = ArrayList<List<TodayLaneEntry>>()
    var chain = ArrayList<TodayLaneEntry>()
    var chainEnd = -1
    entries.forEach { entry ->
        if (chain.isEmpty() || entry.startMinute < chainEnd) {
            chain += entry
            if (entry.endMinute > chainEnd) chainEnd = entry.endMinute
        } else {
            chains += chain
            chain = arrayListOf(entry)
            chainEnd = entry.endMinute
        }
    }
    if (chain.isNotEmpty()) chains += chain

    val courseSlots = ArrayList<TodayTimelineSlot>(entries.size)
    val agendaSlots = ArrayList<TimelineAgendaSlot>(agenda.size)
    chains.forEach { group ->
        // 区间分区：能复用空出来的列就复用，不能才新开一列，避免链式重叠全挤成 N 列
        val laneEnds = ArrayList<Int>()
        val lanes = IntArray(group.size)
        group.forEachIndexed { index, entry ->
            val reusable = laneEnds.indexOfFirst { it <= entry.startMinute }
            lanes[index] = if (reusable >= 0) {
                laneEnds[reusable] = entry.endMinute
                reusable
            } else {
                laneEnds.add(entry.endMinute)
                laneEnds.lastIndex
            }
        }
        val laneCount = laneEnds.size.coerceAtLeast(1)
        group.forEachIndexed { index, entry ->
            val course = entry.course
            val agendaItem = entry.agenda
            when {
                course != null -> courseSlots += TodayTimelineSlot(
                    course = course,
                    startMinute = entry.startMinute,
                    endMinute = entry.endMinute,
                    lane = lanes[index],
                    laneCount = laneCount,
                )

                agendaItem != null -> agendaSlots += TimelineAgendaSlot(
                    item = agendaItem,
                    startMinute = entry.startMinute,
                    endMinute = entry.endMinute,
                    lane = lanes[index],
                    laneCount = laneCount,
                )
            }
        }
    }

    return TodayTimelineLayout(courseSlots, agendaSlots)
}

/**
 * 今日页时间轴的内容段：00:00–24:00 整段一次铺开，自己不滚动。
 *
 * 滚动交给页面（手机整页、平板右栏），固定卡片悬浮其上，内容可滚到卡片底下、再滚到顶栏底下；
 * 落位因此在页面层做，见 [todayTimelineTargetScrollPx]。
 */
@Composable
internal fun TodayTimelineViewport(
    courses: List<Course>,
    sectionTimes: Map<Int, String>,
    isToday: Boolean,
    style: TodayTimelineStyle,
    onCourseClick: (Course, Rect) -> Unit,
    agenda: List<AgendaItem> = emptyList(),
    onAgendaExpand: (AgendaItem, Rect) -> Unit = { _, _ -> },
    onPendingAdd: (startMinute: Int, durationMinutes: Int) -> Unit = { _, _ -> },
    expandedSourceIds: Set<String> = emptySet(),
    /** 右侧页面间距：左侧刻度贴边不动，只给卡片区右边留出边距 */
    endPadding: Dp = 0.dp,
    /**
     * 底部留白：24:00 之后还要能再往上滚这么一段，滚到底时最后一条刻度不会贴着屏幕边。
     * 取课表页同一个 `endSpacer`，两页滚到底的手感才一致。
     */
    bottomPadding: Dp = 0.dp,
    @Suppress("ModifierParameter") modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        TodayTimelineSection(
            courses = courses,
            sectionTimes = sectionTimes,
            isToday = isToday,
            style = style,
            onCourseClick = onCourseClick,
            agenda = agenda,
            onAgendaExpand = onAgendaExpand,
            onPendingAdd = onPendingAdd,
            expandedSourceIds = expandedSourceIds,
            modifier = Modifier.padding(end = endPadding),
        )
        if (bottomPadding > 0.dp) {
            Spacer(modifier = Modifier.fillMaxWidth().height(bottomPadding))
        }
    }
}

/**
 * 时间轴落位目标：把「现在」摆到可见区（顶栏与固定卡片之下那一段）正中。
 *
 * 内容从 00:00 起算，滚动值即「滚出视野的分钟数」，所以只看可见高度；
 * 顶部留白由页面用 padding 承担。
 */
internal fun todayTimelineTargetScrollPx(
    visibleHeightPx: Int,
    nowMinute: Int,
    minuteHeightPx: Float,
): Int {
    if (visibleHeightPx <= 0) return 0
    val nowOffset = (nowMinute * minuteHeightPx).roundToInt()
    return (nowOffset - visibleHeightPx / 2).coerceAtLeast(0)
}

/**
 * 今日页的时间轴：单列（当天），左侧整点刻度，卡片按真实时长落位。
 *
 * 刻度骨架与课表页共用 [TimelineAxis]；课程卡直接复用课表页 `CourseCard`，
 * 日程卡 `AgendaTimelineCard` 是同一张卡，两者同链同分区、撞时段各占一列。
 *
 * 点空白先立一张加号卡片，再点它才打开添加弹窗 —— 与课表页时间轴同一套两步交互，
 * 那一步是「确认这里真的要点」，省掉误触。
 */
@Composable
internal fun TodayTimelineSection(
    courses: List<Course>,
    sectionTimes: Map<Int, String>,
    isToday: Boolean,
    style: TodayTimelineStyle,
    onCourseClick: (Course, Rect) -> Unit,
    /** 当天的日程，按开始时间排好；调用方按日期过滤后传入。 */
    agenda: List<AgendaItem> = emptyList(),
    onAgendaExpand: (AgendaItem, Rect) -> Unit = { _, _ -> },
    /** 加号卡片被点：起始分钟 + 时长（打开添加弹窗，滑块默认停在「课程」）。 */
    onPendingAdd: (startMinute: Int, durationMinutes: Int) -> Unit = { _, _ -> },
    /** 宿主形变期间要隐藏的源卡 id；仍参与布局与锚点测量，只是不绘制 */
    expandedSourceIds: Set<String> = emptySet(),
    @Suppress("ModifierParameter") modifier: Modifier = Modifier,
) {
    // 加号卡片只在本页有效；翻日/换数据不保留（那已经是另一天了）
    var pendingAdd by remember { mutableStateOf<TodayPendingAdd?>(null) }
    val pendingAddScope = rememberCoroutineScope()

    // 今日页不折叠冲突课：按真实区间算重叠分栏，日程与课程同链同分区
    val courseLayout = remember(courses, sectionTimes, agenda) {
        buildTodayTimelineLayout(courses, sectionTimes, agenda)
    }
    val agendaSlots = courseLayout.agenda
    // 与课表页时间轴同口径：整根轴恒为 00:00–24:00，不随当天有几节课伸缩
    val windowStart = TimelineDayStartMinute
    val windowEnd = TimelineDayEndMinute
    // TimelineAxis 只读窗口起止，byDay 传空即可
    val axisLayout = remember(windowStart, windowEnd) {
        TimelineWeek(windowStart, windowEnd, emptyMap())
    }
    val gridHeight = MinuteHeight * (windowEnd - 0).toFloat()
    val density = LocalDensity.current
    val minuteHeightPx = with(density) { MinuteHeight.toPx() }

    // 与课表时间轴共用宿主的分钟时钟，本页不再单独起 tick
    val appMinuteClock = rememberAppMinuteClock()

    PageMountGate(threshold = 3) {
    TimelineAxis(
        layout = axisLayout,
        gridHeight = gridHeight,
        sectionColumnWidth = TodayTimelineAxisWidth,
        isShowNowLine = isToday,
        nowMinuteState = appMinuteClock.minute,
        isDark = style.isDark,
        modifier = modifier,
        gridBackdrop = style.gridBackdrop,
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxHeight()) {
            val cardWidthPx = with(density) { maxWidth.toPx() }
            // 空白点击层：卡片自己消费点击，这里只接落在空时段上的点
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(courseLayout, agendaSlots, windowStart, windowEnd, minuteHeightPx) {
                        detectTapGestures { offset ->
                            val minute =
                                0 + (offset.y / minuteHeightPx).toInt()
                            if (minute !in 0..<windowEnd) return@detectTapGestures
                            if (courseLayout.courses.any {
                                    minute >= it.startMinute && minute < it.endMinute
                                }
                            ) {
                                return@detectTapGestures
                            }
                            if (agendaSlots.any {
                                    minute >= it.startMinute && minute < it.endMinute
                                }
                            ) {
                                return@detectTapGestures
                            }
                            val duration = todaySectionMinutes(sectionTimes, minute)
                            pendingAdd = TodayPendingAdd(
                                startMinute = addStartMinuteForTap(minute, duration),
                                durationMinutes = duration,
                            )
                        }
                    }
            )
            PageMountGate(threshold = 4) {
            TodayTimelineCardLayer(
                courseSlots = courseLayout.courses,
                agendaSlots = agendaSlots,
                windowStart = windowStart,
                style = style,
                onCourseClick = onCourseClick,
                onAgendaExpand = onAgendaExpand,
                expandedSourceIds = expandedSourceIds,
            )
            }
            // 加号卡：首次出现轻微放大淡入，换时段时同一张卡沿落点遮罩曲线滑过去；
            // 上下滑动整张卡调整起止时间（5 分钟一档，只受当天时间窗限制）
            val haptic = LocalHapticFeedback.current

            fun pendingBox(startMinute: Int, durationMinutes: Int): PendingAddCardBox {
                val topDp = MinuteHeight * ((startMinute - windowStart).toFloat())
                val heightDp = MinuteHeight * durationMinutes.toFloat()
                return PendingAddCardBox(
                    left = 0f,
                    top = with(density) { topDp.toPx() },
                    width = cardWidthPx,
                    height = with(density) { heightDp.toPx() },
                )
            }

            fun pendingStartOf(add: TodayPendingAdd): Int =
                add.startMinute.coerceIn(
                    windowStart,
                    (windowEnd - add.durationMinutes).coerceAtLeast(windowStart),
                )

            val pendingTarget = pendingAdd?.let { add ->
                pendingBox(pendingStartOf(add), add.durationMinutes)
            }
            val pendingResizeLimits = pendingAdd?.let {
                pendingMinuteResizeLimitsPx(minuteHeightPx)
            }
            val pendingResize: (PendingAddCardBox) -> PendingAddCardBox =
                { visual ->
                    val cur = pendingAdd
                    if (cur == null || minuteHeightPx <= 0f) {
                        visual
                    } else {
                        val curStart = pendingStartOf(cur)
                        val resized = resizePendingMinuteSpan(
                            visualStartMinute = visual.top / minuteHeightPx,
                            visualEndMinute = (visual.top + visual.height) / minuteHeightPx,
                        )
                        if (resized.startMinute != curStart ||
                            resized.durationMinutes != cur.durationMinutes
                        ) {
                            pendingAdd = TodayPendingAdd(
                                startMinute = resized.startMinute,
                                durationMinutes = resized.durationMinutes,
                            )
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        pendingBox(resized.startMinute, resized.durationMinutes)
                    }
                }
            AnimatedPendingAddCard(
                target = pendingTarget,
                isDark = style.isDark,
                cardCornerRadius = style.cornerRadius,
                softGlassSurface = style.softGlassSurface,
                resizeLimits = pendingResizeLimits,
                onResize = if (pendingResizeLimits != null) pendingResize else null,
                onClick = {
                    val add = pendingAdd
                    if (add != null) {
                        val startMinute = pendingStartOf(add)
                        val duration = add.durationMinutes
                        onPendingAdd(startMinute, duration)
                        // 弹窗开场期间卡片保留在最终位置，随后再淡出
                        pendingAddScope.launch {
                            delay(300.milliseconds)
                            if (pendingAdd == add) pendingAdd = null
                        }
                    }
                },
            )
        }
    }
    }
}

/**
 * 一小节的分钟数：加号卡片按「点下那一分钟的所在节」取高度，
 * 落在节间空隙时取紧接着的后一节（与课表页 `sectionAtMinute` 同口径）。
 */
private fun todaySectionMinutes(
    sectionTimes: Map<Int, String>,
    minute: Int,
): Int {
    val sections = sectionTimes.values.mapNotNull { text ->
        // 与课表页同口径，允许 24:00（写全天最后一节时不退回 45 分钟）
        val start = parseHmMinutes(text.substringBefore('-').trim()) ?: return@mapNotNull null
        val end = parseHmMinutes(text.substringAfter('-').trim()) ?: return@mapNotNull null
        start to end
    }.sortedBy { it.first }
    // 节内取该节；落在节间空隙取紧接着的后一节；晚于末节归末节
    val hit = sections.firstOrNull { minute in it.first..it.second }
        ?: sections.firstOrNull { it.first > minute }
        ?: sections.lastOrNull()
    return hit?.let { (it.second - it.first).takeIf { d -> d in 5..300 } } ?: 45
}

/**
 * 时间轴卡片层：课程与日程同一层、同一条绘制序列。
 *
 * 顺序走全应用唯一的 [cardLayerComparatorBy]（开始越早越在上、同开始短卡在上、再按 id），
 * 浮层 sourceLayerOrder 同规则。
 */
private data class TodayLayerEntry(
    val startMinute: Int,
    val endMinute: Int,
    val id: String,
    val course: TodayTimelineSlot? = null,
    val agenda: TimelineAgendaSlot? = null,
)

@Composable
private fun TodayTimelineCardLayer(
    courseSlots: List<TodayTimelineSlot>,
    agendaSlots: List<TimelineAgendaSlot>,
    windowStart: Int,
    style: TodayTimelineStyle,
    onCourseClick: (Course, Rect) -> Unit,
    onAgendaExpand: (AgendaItem, Rect) -> Unit,
    expandedSourceIds: Set<String>,
) {
    if (courseSlots.isEmpty() && agendaSlots.isEmpty()) return
    val entries = remember(courseSlots, agendaSlots) {
        buildList {
            courseSlots.forEach {
                add(TodayLayerEntry(it.startMinute, it.endMinute, it.course.id, course = it))
            }
            agendaSlots.forEach {
                add(TodayLayerEntry(it.startMinute, it.endMinute, it.item.id, agenda = it))
            }
        }.sortedWith(
            cardLayerComparatorBy { entry ->
                // 今日页只画当天的课，没有「非本周」淡显，一律按本周参与排序
                CardLayerItem(
                    id = entry.id,
                    startMinute = entry.startMinute,
                    endMinute = entry.endMinute,
                    isActive = true,
                )
            }
        )
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
        entries.forEachIndexed { order, entry ->
            val top = MinuteHeight * ((entry.startMinute - windowStart).toFloat())
            val heightDp = (MinuteHeight * ((entry.endMinute - entry.startMinute).toFloat()))
                .value.coerceAtLeast(MIN_CARD_HEIGHT_DP)
            val laneCount = (entry.course?.laneCount ?: entry.agenda?.laneCount ?: 1)
            val lane = entry.course?.lane ?: entry.agenda?.lane ?: 0
            val laneWidth = maxWidth / laneCount.toFloat()
            val cardModifier = Modifier
                .width(laneWidth)
                .offset(x = laneWidth * lane.toFloat(), y = top)
                .zIndex(order.toFloat())
            val course = entry.course
            val agenda = entry.agenda
            if (course != null) {
                TodayTimelineCard(
                    slot = course,
                    style = style,
                    onClick = { anchor -> onCourseClick(course.course, anchor) },
                    modifier = cardModifier
                        .alpha(if (course.course.id in expandedSourceIds) 0f else 1f),
                )
            } else if (agenda != null) {
                AgendaTimelineCard(
                    item = agenda.item,
                    startMinute = agenda.startMinute,
                    endMinute = agenda.endMinute,
                    isDark = style.isDark,
                    cardCornerRadius = style.cornerRadius,
                    cardHeightDp = heightDp,
                    isTablet = style.isTablet,
                    softGlassSurface = style.softGlassSurface,
                    glassBackdrop = style.glassBackdrop,
                    glassStyle = style.glassStyle,
                    cardAlpha = style.cardAlpha,
                    cardSurfaceAlpha = style.cardSurfaceAlpha,
                    solidBackingColor = style.solidBackingColor,
                    cardContentAlignment = style.cardContentAlignment,
                    cardTextColor = style.cardTextColor,
                    cardTextScale = style.cardTextScale,
                    showLocation = style.showClassroom,
                    showNote = style.showTeacher,
                    captureSource = CourseCardSource.Today,
                    onClick = { anchor -> onAgendaExpand(agenda.item, anchor) },
                    modifier = cardModifier
                        .alpha(if (agenda.item.id in expandedSourceIds) 0f else 1f),
                )
            }
        }
    }
}

/**
 * 今日页时间轴上的课程块：直接复用课表页那张 `CourseCard`，
 * 颜色 / 字体 / 排版与课表页完全一致，只有字号倍率额外乘 1.2（由 [style.cardTextScale] 传入）。
 */
@Composable
private fun TodayTimelineCard(
    slot: TodayTimelineSlot,
    style: TodayTimelineStyle,
    onClick: (Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val heightDp = (slot.endMinute - slot.startMinute) * MinuteHeight.value
    CourseCard(
        course = slot.course,
        isCurrentWeek = style.isCurrentWeek,
        isHoliday = style.isHoliday,
        isWorkSwap = style.isWorkSwap,
        isCourseCancelled = style.isCourseCancelled,
        customCardHeightDp = heightDp,
        softGlassSurface = style.softGlassSurface,
        glassBackdrop = style.glassBackdrop,
        glassStyle = style.glassStyle,
        cardAlpha = style.cardAlpha,
        cardSurfaceAlpha = style.cardSurfaceAlpha,
        solidBackingColor = style.solidBackingColor,
        cardCornerRadius = style.cornerRadius,
        isTablet = style.isTablet,
        cardContentAlignment = style.cardContentAlignment,
        cardTextColor = style.cardTextColor,
        cardTextScale = style.cardTextScale,
        // 时间轴视图所有卡都显示顶部/底部时间
        timeStartMinute = slot.startMinute,
        timeEndMinute = slot.endMinute,
        timeCapsuleFontSizeSp = 9f,
        showClassroom = style.showClassroom,
        showTeacher = style.showTeacher,
        isDark = style.isDark,
        captureSource = CourseCardSource.Today,
        modifier = modifier,
        onClick = onClick,
    )
}
