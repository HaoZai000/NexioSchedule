package com.haooz.chedule.ui.activities.today

import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.appearance.CardContentAlignment
import com.haooz.chedule.data.appearance.CardTextColor
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.ui.activities.classschedule.AgendaTimelineCard
import com.haooz.chedule.ui.activities.classschedule.CourseCard
import com.haooz.chedule.ui.activities.classschedule.MIN_CARD_HEIGHT_DP
import com.haooz.chedule.ui.activities.classschedule.MinuteHeight
import com.haooz.chedule.ui.activities.classschedule.PendingAddCard
import com.haooz.chedule.ui.activities.classschedule.TimelineAgendaSlot
import com.haooz.chedule.ui.activities.classschedule.TimelineDayEndMinute
import com.haooz.chedule.ui.activities.classschedule.TimelineDayStartMinute
import com.haooz.chedule.ui.activities.classschedule.TimelineAxis
import com.haooz.chedule.ui.activities.classschedule.TimelineWeek
import com.haooz.chedule.ui.activities.classschedule.buildAgendaSlots
import com.haooz.chedule.ui.activities.classschedule.nowMinuteOfDay
import com.haooz.chedule.ui.activities.classschedule.rememberAppMinuteClock
import com.haooz.chedule.ui.components.SoftGlassSurface
import com.haooz.chedule.ui.utils.CourseCardSource
import kotlin.math.roundToInt

/** 今日页时间轴的刻度列宽：与课表页手机端一致，两页观感对齐。 */
private val TodayTimelineAxisWidth = 36.dp

/** 今日页空白点出的加号卡片：中心落在点下的那一分钟，高度按一节课算。 */
private data class TodayPendingAdd(
    val centerMinute: Int,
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

private data class TodayTimelineLayout(
    val slots: List<TodayTimelineSlot>,
)

/**
 * 今日页自己的时间轴布局：按真实时间区间找重叠链，链内做区间分区分配列。
 *
 * 课表页的 `buildTimelineWeek` 会把同槽课折成一张代表卡 + 数字角标；今日页要完整展示，
 * 所以这里不复用那套折叠，只把重叠的课横向分栏，非重叠的课仍占满整行。
 */
private fun buildTodayTimelineLayout(
    courses: List<Course>,
    sectionTimes: Map<Int, String>,
): TodayTimelineLayout {
    val timed = timedCourses(courses, sectionTimes)
    if (timed.isEmpty()) return TodayTimelineLayout(emptyList())

    val slots = ArrayList<TodayTimelineSlot>(timed.size)
    overlapChains(timed).forEach { chain ->
        // 区间分区：能复用空出来的列就复用，不能才新开一列，避免链式重叠全挤成 N 列
        val laneEnds = ArrayList<Int>()
        val lanes = IntArray(chain.size)
        chain.forEachIndexed { index, item ->
            val reusable = laneEnds.indexOfFirst { it <= item.startMinute }
            lanes[index] = if (reusable >= 0) {
                laneEnds[reusable] = item.endMinute
                reusable
            } else {
                laneEnds.add(item.endMinute)
                laneEnds.lastIndex
            }
        }
        chain.forEachIndexed { index, item ->
            slots += TodayTimelineSlot(
                course = item.course,
                startMinute = item.startMinute,
                endMinute = item.endMinute,
                lane = lanes[index],
                laneCount = laneEnds.size,
            )
        }
    }

    return TodayTimelineLayout(slots)
}

/**
 * 今日页时间轴的**滚动视口**：时间轴自己滚，页面上方那几块（日期 / 格言卡 / 助手卡）钉住不动。
 *
 * 内容顶部就是 00:00，没有别的东西垫在前面，所以「把现在摆到正中」的目标滚动量可以在测量前
 * 直接算出来 —— 与课表页同一套落位法：先用放置相位位移顶上还没滚过去的那一段（位移 + 真实滚动
 * 恒等于目标值），`scrollTo` 生效后位移自然归零。首帧画的就是最终位置，不闪也不跳。
 */
@Composable
internal fun TodayTimelineViewport(
    courses: List<Course>,
    sectionTimes: Map<Int, String>,
    isToday: Boolean,
    style: TodayTimelineStyle,
    scrollState: ScrollState,
    onCourseClick: (Course, Rect) -> Unit,
    agenda: List<AgendaItem> = emptyList(),
    onAgendaClick: (AgendaItem) -> Unit = {},
    onPendingAdd: (startMinute: Int, durationMinutes: Int) -> Unit = { _, _ -> },
    expandedSourceId: String? = null,
    /** 右侧页面间距：左侧刻度贴边不动，只给卡片区右边留出边距 */
    endPadding: Dp = 0.dp,
    /**
     * 底部留白：24:00 之后还要能再往上滚这么一段，滚到底时最后一条刻度不会贴着屏幕边。
     * 取课表页同一个 `endSpacer`，两页滚到底的手感才一致（高度不进居中计算，只在内容尾部补）。
     */
    bottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val viewportHeightPx = if (maxHeight.value.isFinite()) {
            with(density) { maxHeight.roundToPx() }
        } else {
            0
        }
        // 只有「今天」需要落位：别的日子没有「现在」这条线，老老实实从 00:00 开始
        val targetScrollPx = remember(viewportHeightPx, isToday) {
            if (!isToday) return@remember 0
            val nowOffsetPx = (nowMinuteOfDay() * with(density) { MinuteHeight.toPx() }).roundToInt()
            (nowOffsetPx - viewportHeightPx / 2).coerceAtLeast(0)
        }
        val handoff = remember { intArrayOf(targetScrollPx) }

        LaunchedEffect(targetScrollPx) {
            if (targetScrollPx <= 0 || handoff[0] <= 0) return@LaunchedEffect
            // 测量前 maxValue 还是 0，此时 scrollTo 会被钳回顶部
            var guard = 0
            while (scrollState.maxValue < targetScrollPx && guard++ < 8) {
                withFrameNanos { }
            }
            scrollState.scrollTo(targetScrollPx.coerceAtMost(scrollState.maxValue.coerceAtLeast(0)))
            handoff[0] = 0
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .offset {
                    val pending = handoff[0]
                    val shift = if (pending > 0) (pending - scrollState.value).coerceAtLeast(0) else 0
                    IntOffset(0, -shift)
                }
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                TodayTimelineSection(
                    courses = courses,
                    sectionTimes = sectionTimes,
                    isToday = isToday,
                    style = style,
                    onCourseClick = onCourseClick,
                    agenda = agenda,
                    onAgendaClick = onAgendaClick,
                    onPendingAdd = onPendingAdd,
                    expandedSourceId = expandedSourceId,
                    modifier = Modifier.padding(end = endPadding),
                )
                // 底部留白必须加在**滚动内容**里（视口外加 padding 只会缩视口，滚到底反而更贴边）
                if (bottomPadding > 0.dp) {
                    Spacer(modifier = Modifier.fillMaxWidth().height(bottomPadding))
                }
            }
        }
    }
}

/**
 * 今日页的时间轴：单列（当天），左侧整点刻度，卡片按真实时长落位。
 *
 * 刻度骨架与课表页共用 [TimelineAxis]；课程卡直接复用课表页 `CourseCard`，
 * 日程卡用 `AgendaTimelineCard`，两者同轴、撞时段时日程让道分栏。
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
    onAgendaClick: (AgendaItem) -> Unit = {},
    /** 加号卡片被点：起始分钟 + 时长（打开添加弹窗，滑块默认停在「课程」）。 */
    onPendingAdd: (startMinute: Int, durationMinutes: Int) -> Unit = { _, _ -> },
    /** 宿主形变期间要隐藏的源卡 id；仍参与布局与锚点测量，只是不绘制 */
    expandedSourceId: String? = null,
    modifier: Modifier = Modifier,
) {
    // 加号卡片只在本页有效；翻日/换数据不保留（那已经是另一天了）
    var pendingAdd by remember { mutableStateOf<TodayPendingAdd?>(null) }

    // 今日页不折叠冲突课：自己按真实区间算重叠分栏
    val courseLayout = remember(courses, sectionTimes) {
        buildTodayTimelineLayout(courses, sectionTimes)
    }
    val agendaSlots = remember(agenda, courseLayout) {
        buildAgendaSlots(
            agenda = agenda,
            courseRanges = courseLayout.slots.map { it.startMinute to it.endMinute },
        )
    }
    // 与课表页时间轴同口径：整根轴恒为 00:00–24:00，不随当天有几节课伸缩
    val windowStart = TimelineDayStartMinute
    val windowEnd = TimelineDayEndMinute
    // TimelineAxis 只读窗口起止，byDay 传空即可
    val axisLayout = remember(windowStart, windowEnd) {
        TimelineWeek(windowStart, windowEnd, emptyMap())
    }
    val gridHeight = MinuteHeight * (windowEnd - windowStart).toFloat()
    val density = LocalDensity.current
    val minuteHeightPx = with(density) { MinuteHeight.toPx() }
    val sectionTimesSnapshot = sectionTimes

    // 与课表时间轴共用宿主的分钟时钟，本页不再单独起 tick
    val appMinuteClock = rememberAppMinuteClock()

    TimelineAxis(
        layout = axisLayout,
        gridHeight = gridHeight,
        sectionColumnWidth = TodayTimelineAxisWidth,
        isShowNowLine = isToday,
        nowMinuteState = appMinuteClock.minute,
        isDark = style.isDark,
        modifier = modifier,
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // 空白点击层：卡片自己消费点击，这里只接落在空时段上的点
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(courseLayout, agendaSlots, windowStart, windowEnd, minuteHeightPx) {
                        detectTapGestures { offset ->
                            val minute =
                                windowStart + (offset.y / minuteHeightPx).toInt()
                            if (minute !in windowStart..<windowEnd) return@detectTapGestures
                            if (courseLayout.slots.any {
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
                            pendingAdd = TodayPendingAdd(
                                centerMinute = minute,
                                durationMinutes = todaySectionMinutes(
                                    sectionTimesSnapshot,
                                    minute,
                                ),
                            )
                        }
                    }
            )
            TodayTimelineCards(
                slots = courseLayout.slots,
                windowStart = windowStart,
                style = style,
                onCourseClick = onCourseClick,
                expandedSourceId = expandedSourceId,
            )
            TodayAgendaCards(
                slots = agendaSlots,
                windowStart = windowStart,
                style = style,
                onAgendaClick = onAgendaClick,
            )
            pendingAdd?.let { add ->
                val startMinute = (add.centerMinute - add.durationMinutes / 2)
                    .coerceIn(windowStart, (windowEnd - add.durationMinutes).coerceAtLeast(windowStart))
                val top = MinuteHeight * ((startMinute - windowStart).toFloat())
                val heightDp = (MinuteHeight * add.durationMinutes.toFloat())
                    .value.coerceAtLeast(MIN_CARD_HEIGHT_DP)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = top)
                        .height(heightDp.dp)
                ) {
                    PendingAddCard(
                        isDark = style.isDark,
                        cardCornerRadius = style.cornerRadius,
                        softGlassSurface = style.softGlassSurface,
                        modifier = Modifier.fillMaxSize(),
                        onClick = {
                            val duration = add.durationMinutes
                            pendingAdd = null
                            onPendingAdd(startMinute, duration)
                        },
                    )
                }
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
        val start = parseMinutesOrNull(text.substringBefore('-').trim()) ?: return@mapNotNull null
        val end = parseMinutesOrNull(text.substringAfter('-').trim()) ?: return@mapNotNull null
        start to end
    }.sortedBy { it.first }
    // 节内取该节；落在节间空隙取紧接着的后一节；晚于末节归末节
    val hit = sections.firstOrNull { minute in it.first..it.second }
        ?: sections.firstOrNull { it.first > minute }
        ?: sections.lastOrNull()
    return hit?.let { (it.second - it.first).takeIf { d -> d in 5..300 } } ?: 45
}

private fun parseMinutesOrNull(text: String): Int? {
    val parts = text.split(':')
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

/** 当天的课按真实时间落位；重叠的课在同一时段左右分栏，各自完整显示。 */
@Composable
private fun TodayTimelineCards(
    slots: List<TodayTimelineSlot>,
    windowStart: Int,
    style: TodayTimelineStyle,
    onCourseClick: (Course, Rect) -> Unit,
    expandedSourceId: String?,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
        slots.forEachIndexed { index, slot ->
            val top = MinuteHeight * ((slot.startMinute - windowStart).toFloat())
            val heightDp = (MinuteHeight * ((slot.endMinute - slot.startMinute).toFloat()))
                .value.coerceAtLeast(MIN_CARD_HEIGHT_DP)
            val laneWidth = maxWidth / slot.laneCount.toFloat()
            TodayTimelineCard(
                slot = slot,
                style = style,
                captureOrder = index,
                // CourseCard 自己上报的是卡面（去内边距后）的 root 矩形，正好给展开形变当起点
                onClick = { anchor -> onCourseClick(slot.course, anchor) },
                modifier = Modifier
                    .alpha(if (slot.course.id == expandedSourceId) 0f else 1f)
                    .width(laneWidth)
                    .offset(x = laneWidth * slot.lane.toFloat(), y = top),
            )
        }
    }
}

/** 日程卡层：与课程同轴，撞时段时按分栏让道。 */
@Composable
private fun TodayAgendaCards(
    slots: List<TimelineAgendaSlot>,
    windowStart: Int,
    style: TodayTimelineStyle,
    onAgendaClick: (AgendaItem) -> Unit,
) {
    if (slots.isEmpty()) return
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
        slots.forEach { slot ->
            val top = MinuteHeight * ((slot.startMinute - windowStart).toFloat())
            val heightDp = (MinuteHeight * ((slot.endMinute - slot.startMinute).toFloat()))
                .value.coerceAtLeast(MIN_CARD_HEIGHT_DP)
            val laneWidth = maxWidth / slot.laneCount.toFloat()
            AgendaTimelineCard(
                item = slot.item,
                startMinute = slot.startMinute,
                endMinute = slot.endMinute,
                isDark = style.isDark,
                cardCornerRadius = style.cornerRadius,
                onClick = { onAgendaClick(slot.item) },
                modifier = Modifier
                    .width(laneWidth)
                    .offset(x = laneWidth * slot.lane.toFloat(), y = top)
                    .height(heightDp.dp),
            )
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
    captureOrder: Int,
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
        dragEnabled = false,
        captureSource = CourseCardSource.Today,
        sourceOrder = captureOrder,
        modifier = modifier,
        onClick = onClick,
    )
}
