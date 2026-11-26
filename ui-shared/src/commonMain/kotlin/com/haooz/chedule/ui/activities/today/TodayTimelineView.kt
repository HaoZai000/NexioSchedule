package com.haooz.chedule.ui.activities.today

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.appearance.CardContentAlignment
import com.haooz.chedule.data.appearance.CardTextColor
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.ui.activities.classschedule.CourseCard
import com.haooz.chedule.ui.activities.classschedule.MIN_CARD_HEIGHT_DP
import com.haooz.chedule.ui.activities.classschedule.MinuteHeight
import com.haooz.chedule.ui.activities.classschedule.TimelineAxis
import com.haooz.chedule.ui.activities.classschedule.TimelineWeek
import com.haooz.chedule.ui.activities.classschedule.rememberAppMinuteClock
import com.haooz.chedule.ui.components.SoftGlassSurface
import com.haooz.chedule.ui.utils.CourseCardSource

/** 今日页时间轴的刻度列宽：与课表页手机端一致，两页观感对齐。 */
private val TodayTimelineAxisWidth = 36.dp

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
    val windowStart: Int,
    val windowEnd: Int,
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
    if (timed.isEmpty()) return TodayTimelineLayout(8 * 60, 17 * 60, emptyList())

    val windowStart = (timed.first().startMinute / 60) * 60
    val windowEnd = (((timed.maxOf { it.endMinute } + 59) / 60) * 60)
        .coerceAtLeast(windowStart + 60)
        .coerceAtMost(24 * 60)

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

    return TodayTimelineLayout(windowStart, windowEnd, slots)
}

/**
 * 今日页的时间轴：单列（当天），左侧整点刻度，卡片按真实时长落位。
 *
 * 刻度骨架与课表页共用 [TimelineAxis]；卡片直接复用课表页 `CourseCard`，只是外观由本页
 * [TodayTimelineStyle] 装配（字号 ×1.2、时间胶囊常显）。
 */
@Composable
internal fun TodayTimelineSection(
    courses: List<Course>,
    sectionTimes: Map<Int, String>,
    isToday: Boolean,
    style: TodayTimelineStyle,
    onCourseClick: (Course, Rect) -> Unit,
    /** 宿主形变期间要隐藏的源卡 id；仍参与布局与锚点测量，只是不绘制 */
    expandedSourceId: String? = null,
    modifier: Modifier = Modifier,
) {
    // 今日页不折叠冲突课：自己按真实区间算重叠分栏
    val layout = remember(courses, sectionTimes) {
        buildTodayTimelineLayout(courses, sectionTimes)
    }
    // TimelineAxis 只读窗口起止，byDay 传空即可
    val axisLayout = remember(layout) {
        TimelineWeek(layout.windowStart, layout.windowEnd, emptyMap())
    }
    val gridHeight = MinuteHeight * (layout.windowEnd - layout.windowStart).toFloat()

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
            TodayTimelineCards(
                slots = layout.slots,
                windowStart = layout.windowStart,
                style = style,
                onCourseClick = onCourseClick,
                expandedSourceId = expandedSourceId,
            )
        }
    }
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
