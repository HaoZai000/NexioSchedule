package com.haooz.chedule.ui.activities.classschedule

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.haooz.chedule.data.appearance.CardContentAlignment
import com.haooz.chedule.data.appearance.CardTextColor
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.CourseTimeResolver
import com.haooz.chedule.data.model.SpecialItem
import com.haooz.chedule.data.model.pickNonCurrentWeekCourse
import com.haooz.chedule.data.util.CourseTimeSpan
import com.haooz.chedule.data.util.nowLocalTime
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.SchedStr
import com.haooz.chedule.ui.components.LocalGlassRedrawSignal
import com.haooz.chedule.ui.components.LocalPageMountStage
import com.haooz.chedule.ui.components.SoftGlassSurface
import com.haooz.chedule.ui.components.rememberRevealPresence
import com.haooz.chedule.ui.components.rememberScheduleRevealReplay
import com.haooz.chedule.ui.components.rememberScheduleRevealState
import com.haooz.chedule.ui.components.scheduleRevealLayer
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.theme.scheduleAccentColor
import com.haooz.chedule.ui.utils.CardLayerItem
import com.haooz.chedule.ui.utils.CourseCardSource
import com.haooz.chedule.ui.utils.cardLayerComparatorBy
import com.haooz.chedule.ui.utils.cardLayerItem
import com.haooz.chedule.ui.utils.cardLayerRanksOf
import com.haooz.chedule.ui.utils.pickCardRepresentative
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import com.haooz.nexioui.card.PressFeedbackType
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.Add
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import com.haooz.softglass.shape.addContinuousRoundRect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

// ── 状态容器 ────────────────────────────────────────────────────────────────

/**
 * 待添加槽位：落在哪一天的哪几节（起止节次，含首尾）。
 * 上下滑动加号卡会改起止节次。
 */
data class PendingSlotDraft(
    val day: Int,
    val startSection: Int,
    val endSection: Int,
) {
    val isEmpty: Boolean
        get() = day !in 1..7 || startSection <= 0 || endSection < startSection

    companion object {
        val Empty = PendingSlotDraft(-1, -1, -1)
    }
}

/** 待添加槽位的稳定容器：周页只持有不变对象，值变化只让加号卡浮层重组。 */
@Stable
class PendingSlotState {
    var slot: PendingSlotDraft by mutableStateOf(PendingSlotDraft.Empty)
}

/** 加号卡示意横线的上下边位置。 */
enum class PendingAddEdge { Top, Bottom }

/** 拖动加号卡时的像素边界（与目标框同一坐标系）。 */
data class PendingAddResizeLimits(
    val minTop: Float,
    val maxBottom: Float,
)

/** 拖拽中要隐藏的原卡集合；[update] 必须在组合期同步调用。 */
@Stable
class DraggingSlotsState {
    private var _slots by mutableStateOf(emptySet<Pair<String, Int>>())
    val slots: Set<Pair<String, Int>> get() = _slots

    fun update(next: Set<Pair<String, Int>>) {
        Snapshot.withoutReadObservation {
            if (_slots !== next) _slots = next
        }
    }
}

// ── 列内数据模型 ────────────────────────────────────────────────────────────

/** 一门课在本列的一帧渲染数据；包在 remember 里避免每次重组重跑分组。 */
private data class CourseRenderData(
    val course: Course,
    val isCurrentWeekCourse: Boolean,
    val hasHiddenCourses: Boolean,
    /** 与这张卡起止完全重合的本周课程数（含自己）：>=2 表示真冲突（不是「只是别的周也有课」） */
    val conflictCount: Int,
    /**
     * 同格被折叠掉、没有画出来的课。布局上只显示一张代表卡，但展开浮层要按卡取
     * 像素，所以这些课会在原位渲染一份不可见的录制副本（见 CourseCardsLayer 的渲染循环）。
     */
    val hiddenCourses: List<Course> = emptyList(),
)

/** 一张卡在列内的纵向几何（dp）：顶部位置与整卡高度。 */
private data class CustomTimeLayout(val topDp: Float, val heightDp: Float)

/** 课程卡在网格里的共享视觉参数，避免两层调用各传十几份。 */
@Stable
private data class ColumnCardStyle(
    val isDark: Boolean,
    val cardAlpha: Float,
    val cardSurfaceAlpha: Float,
    val solidBackingColor: Color?,
    val cardHeightPerSection: Float,
    val cardCornerRadius: Float,
    val isTablet: Boolean,
    val cardContentAlignment: CardContentAlignment,
    val cardTextColor: CardTextColor,
    val cardTextScale: Float,
    val showClassroom: Boolean,
    val showTeacher: Boolean,
    val softGlassSurface: SoftGlassSurface?,
)

/** 仅出像素的录制副本用：空回调是单例，不随重组换实例。 */
private val NoOpClick: (Rect) -> Unit = {}

private val NoOpLongPress: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> }

// ── 列组件 ──────────────────────────────────────────────────────────────────

@Suppress("UseOfNonLambdaOffsetOverload")
@Composable
fun DayColumn(
    dayOfWeek: Int,
    courses: List<Course>,
    onCourseClick: (Course, Rect) -> Unit,
    /** 当天日程与考试：与自定义时间课同一套落位，卡片复用 [AgendaTimelineCard]。 */
    agenda: List<AgendaItem> = emptyList(),
    onAgendaClick: (AgendaItem, Rect) -> Unit = { _, _ -> },
    expandedCourseIds: Set<String> = emptySet(),
    onEmptyLongPress: (section: Int, centerX: Float, cellTopY: Float, width: Float, height: Float) -> Unit = { _, _, _, _, _ -> },
    morningSections: Int = 4,
    afternoonSections: Int = 4,
    eveningSections: Int = 3,
    sectionTimes: Map<Int, String> = Course.defaultSectionTimes,
    grid: SpecialGridLayout,
    currentWeek: Int = 1,
    isHoliday: Boolean = false,
    holidayExemptCourseIds: Set<String> = emptySet(),
    holidayCancelledCourseIds: Set<String> = emptySet(),
    isWorkSwap: Boolean = false,
    onPendingChange: (day: Int, section: Int) -> Unit = { _, _ -> },
    softGlassSurface: SoftGlassSurface? = null,
    solidBackingColor: Color? = null,
    cardAlpha: Float = 0.12f,
    cardSurfaceAlpha: Float = 0.34f,
    cardHeightPerSection: Float = 54f,
    cardCornerRadius: Float = 10f,
    isTablet: Boolean = false,
    cardContentAlignment: CardContentAlignment = CardContentAlignment.CENTER_CENTER,
    cardTextColor: CardTextColor = CardTextColor.COLORFUL,
    cardTextScale: Float = 1f,
    showClassroom: Boolean = true,
    showTeacher: Boolean = true,
    draggingSlotsState: DraggingSlotsState? = null,
    onCourseLongPress: (course: Course, cardLeft: Float, cardTop: Float, width: Float, height: Float, currentWeek: Int) -> Unit = { _, _, _, _, _, _ -> },
    touchState: ScheduleTouchState? = null,
    isDark: Boolean = false,
    @Suppress("ModifierParameter") modifier: Modifier = Modifier,
) {
    val totalSections = morningSections + afternoonSections + eveningSections
    val hapticFeedback = LocalHapticFeedback.current
    val density = LocalDensity.current

    val parsedSectionTimes = remember(sectionTimes, totalSections) {
        parseSectionTimes(sectionTimes, totalSections)
    }
    val occupiedSections = remember(courses, parsedSectionTimes) {
        computeOccupiedSections(courses, parsedSectionTimes)
    }
    // 日程占住的节次也不算空白，否则会在日程卡底下立一张加号卡
    val agendaSections = remember(agenda, parsedSectionTimes) {
        computeAgendaSections(agenda, parsedSectionTimes)
    }
    val blockedSections = remember(occupiedSections, agendaSections) {
        occupiedSections + agendaSections
    }

    val perSectionPx = with(density) { cardHeightPerSection.dp.toPx() }
    val sectionTopPx = remember(grid, density, totalSections) {
        FloatArray(totalSections + 1) { index ->
            if (index == 0) 0f else with(density) { (grid.sectionTop[index] ?: 0f).dp.toPx() }
        }
    }

    val emptyLayerBounds = remember { FloatArray(4) }
    val emptyLayerCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val refreshEmptyLayerBounds = remember {
        {
            val coords = emptyLayerCoords[0]
            if (coords != null && coords.isAttached) {
                val position = coords.localToRoot(Offset.Zero)
                emptyLayerBounds[0] = position.x
                emptyLayerBounds[1] = position.y
                emptyLayerBounds[2] = coords.size.width.toFloat()
                emptyLayerBounds[3] = coords.size.height.toFloat()
            }
        }
    }

    // 手势协程常驻：动态数据走 updatedState 取最新值，数据变化不重启 pointerInput 打断手势
    val latestTouchState by rememberUpdatedState(touchState)
    val latestHaptic by rememberUpdatedState(hapticFeedback)
    val latestBlockedSections by rememberUpdatedState(blockedSections)
    val latestOnPendingChange by rememberUpdatedState(onPendingChange)
    val latestOnEmptyLongPress by rememberUpdatedState(onEmptyLongPress)
    val latestSectionAt by rememberUpdatedState { y: Float ->
        sectionAt(
            y,
            sectionTopPx,
            perSectionPx,
            totalSections
        )
    }
    val latestSectionTopPx by rememberUpdatedState(sectionTopPx)
    val latestPerSectionPx by rememberUpdatedState(perSectionPx)

    // 几何只读不写状态：滑动中跳过 root 换算，长按落点前再按需刷新
    val onEmptyLayerPositioned = remember {
        { coordinates: LayoutCoordinates ->
            emptyLayerCoords[0] = coordinates
            if (latestTouchState?.scrolling != true) {
                val position = coordinates.localToRoot(Offset.Zero)
                emptyLayerBounds[0] = position.x
                emptyLayerBounds[1] = position.y
                emptyLayerBounds[2] = coordinates.size.width.toFloat()
                emptyLayerBounds[3] = coordinates.size.height.toFloat()
            }
        }
    }

    val cardStyle = ColumnCardStyle(
        isDark = isDark,
        cardAlpha = cardAlpha,
        cardSurfaceAlpha = cardSurfaceAlpha,
        solidBackingColor = solidBackingColor,
        cardHeightPerSection = cardHeightPerSection,
        cardCornerRadius = cardCornerRadius,
        isTablet = isTablet,
        cardContentAlignment = cardContentAlignment,
        cardTextColor = cardTextColor,
        cardTextScale = cardTextScale,
        showClassroom = showClassroom,
        showTeacher = showTeacher,
        softGlassSurface = softGlassSurface,
    )

    Box(modifier = modifier.height(grid.totalHeight.dp)) {
        // 单节点承载所有空节次点击/长按；落点高亮由页面层遮罩负责
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned(onEmptyLayerPositioned)
                .pointerInput(dayOfWeek) {
                    detectTapGestures(
                        onTap = { offset ->
                            val section = latestSectionAt(offset.y)
                            if (section != -1 && section !in latestBlockedSections) {
                                latestOnPendingChange(dayOfWeek, section)
                            }
                        },
                        onLongPress = { offset ->
                            val section = latestSectionAt(offset.y)
                            if (section != -1 && section !in latestBlockedSections) {
                                latestHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                refreshEmptyLayerBounds()
                                latestOnEmptyLongPress(
                                    section,
                                    emptyLayerBounds[0] + emptyLayerBounds[2] / 2f,
                                    emptyLayerBounds[1] + latestSectionTopPx[section],
                                    emptyLayerBounds[2],
                                    latestPerSectionPx,
                                )
                            }
                        },
                    )
                },
        )

        // 这一列的叠压序：课程与日程一起算，走全应用同一份 cardLayerRanksOf。
        val layerRanks = remember(courses, agenda, currentWeek, sectionTimes) {
            cardLayerRanksOf(courses, agenda, currentWeek, sectionTimes)
        }

        StagedCourseCards(threshold = (dayOfWeek - 1) / 2) {
            CourseCardsLayer(
                courses = courses,
                currentWeek = currentWeek,
                layerRanks = layerRanks,
                isHoliday = isHoliday,
                holidayExemptCourseIds = holidayExemptCourseIds,
                holidayCancelledCourseIds = holidayCancelledCourseIds,
                isWorkSwap = isWorkSwap,
                morningSections = morningSections,
                afternoonSections = afternoonSections,
                eveningSections = eveningSections,
                sectionTimes = sectionTimes,
                grid = grid,
                style = cardStyle,
                draggingSlotsState = draggingSlotsState,
                expandedCourseIds = expandedCourseIds,
                touchState = touchState,
                onCourseClick = onCourseClick,
                onCourseLongPress = onCourseLongPress,
                onPendingChange = onPendingChange,
            )
        }

        // 保留原始日程交给 AgendaTimelineCard，考试票签与展开详情都依赖 exam 信息。
        AgendaCardsLayer(
            agenda = agenda,
            style = cardStyle,
            grid = grid,
            morningSections = morningSections,
            afternoonSections = afternoonSections,
            eveningSections = eveningSections,
            sectionTimes = sectionTimes,
            hiddenIds = expandedCourseIds,
            layerRanks = layerRanks,
            onAgendaClick = onAgendaClick,
        )
    }
}

/** 课卡层分批挂载：新页入窗时按列错开，躲开整页同帧组合的尖刺。 */
@Composable
private fun StagedCourseCards(threshold: Int, content: @Composable () -> Unit) {
    val stage = LocalPageMountStage.current
    if (stage != null) {
        // 只在「是否放行」翻转时重组本列，不随挂载时钟每档都重来
        val released by remember(stage, threshold) {
            derivedStateOf { stage.value >= threshold }
        }
        if (!released) return
    }
    content()
}

// ── 日程卡层 ────────────────────────────────────────────────────────────────

/** 本列日程卡层：位置与自定义时间课同一套（按真实起止折算高度），叠压取 DayColumn 算好的层序。 */
@Composable
private fun AgendaCardsLayer(
    agenda: List<AgendaItem>,
    style: ColumnCardStyle,
    grid: SpecialGridLayout,
    morningSections: Int,
    afternoonSections: Int,
    eveningSections: Int,
    sectionTimes: Map<Int, String>,
    hiddenIds: Set<String>,
    layerRanks: Map<String, Int>,
    onAgendaClick: (AgendaItem, Rect) -> Unit,
) {
    if (agenda.isEmpty()) return

    // 绘制序与课程卡同一份叠压规则（开始越早越晚画、越压在上面）。
    // 先把时间区间解析出来，解析不出来的（脏数据）直接丢掉 —— 不要在 composable 里
    // 用 `?: return@key` 提前退出：那会让 Kotlin 生成 `$$$$$NON_LOCAL_RETURN$$$$$`
    // 这个合成类，其方法名 `<anonymous>` 无法写入 dex，D8 打 APK 时直接炸。
    val items: List<Pair<AgendaItem, Pair<Int, Int>>> = remember(agenda) {
        agenda
            .mapNotNull { item -> item.minuteRange()?.let { range -> item to range } }
            .sortedWith(
                cardLayerComparatorBy { [item, range] ->
                    CardLayerItem(item.id, range.first, range.second, isActive = true)
                }
            )
    }

    // 几何一次算完，循环里只需判空
    val layouts: Map<String, CustomTimeLayout?> = remember(
        items,
        morningSections,
        afternoonSections,
        eveningSections,
        style.cardHeightPerSection,
        sectionTimes,
        grid,
    ) {
        items.associate { [item, _] ->
            item.id to computeCustomTimeLayout(
                customStart = item.startTime,
                customEnd = item.endTime,
                morningSections = morningSections,
                afternoonSections = afternoonSections,
                eveningSections = eveningSections,
                cardHeightPerSection = style.cardHeightPerSection,
                sectionTimes = sectionTimes,
                grid = grid,
            )
        }
    }

    items.forEach { [item, range] ->
        val layout = layouts[item.id]
        if (layout != null) {
            key(item.id) {
                // 回调与 Modifier 按项记忆：本层因叠压/显隐重组时，未变的日程卡仍可跳过
                val onClick = remember(item, onAgendaClick) {
                    { anchor: Rect -> onAgendaClick(item, anchor) }
                }
                val hidden = item.id in hiddenIds
                val rank = layerRanks[item.id] ?: 0
                val cardModifier = remember(layout.topDp, rank, hidden) {
                    Modifier
                        .offset(y = layout.topDp.dp)
                        // 与课程卡同一份层序：日程不永远压住课
                        .zIndex(rank.toFloat())
                        .alpha(if (hidden) 0f else 1f)
                }
                AgendaTimelineCard(
                    item = item,
                    startMinute = range.first,
                    endMinute = range.second,
                    isDark = style.isDark,
                    cardCornerRadius = style.cardCornerRadius,
                    cardHeightDp = layout.heightDp.coerceAtLeast(MIN_CARD_HEIGHT_DP),
                    isTablet = style.isTablet,
                    softGlassSurface = style.softGlassSurface,
                    cardAlpha = style.cardAlpha,
                    cardSurfaceAlpha = style.cardSurfaceAlpha,
                    solidBackingColor = style.solidBackingColor,
                    cardContentAlignment = style.cardContentAlignment,
                    cardTextColor = style.cardTextColor,
                    cardTextScale = style.cardTextScale,
                    showLocation = style.showClassroom,
                    showNote = style.showTeacher,
                    captureSource = CourseCardSource.Schedule,
                    modifier = cardModifier,
                    onClick = onClick,
                )
            }
        }
    }
}

// ── 课程卡层 ────────────────────────────────────────────────────────────────

@Composable
private fun CourseCardsLayer(
    courses: List<Course>,
    currentWeek: Int,
    layerRanks: Map<String, Int>,
    isHoliday: Boolean,
    holidayExemptCourseIds: Set<String>,
    holidayCancelledCourseIds: Set<String>,
    isWorkSwap: Boolean,
    morningSections: Int,
    afternoonSections: Int,
    eveningSections: Int,
    sectionTimes: Map<Int, String>,
    grid: SpecialGridLayout,
    style: ColumnCardStyle,
    draggingSlotsState: DraggingSlotsState?,
    expandedCourseIds: Set<String>,
    touchState: ScheduleTouchState?,
    onCourseClick: (Course, Rect) -> Unit,
    onCourseLongPress: (Course, Float, Float, Float, Float, Int) -> Unit,
    onPendingChange: (Int, Int) -> Unit,
) {
    // 拖拽状态只在本层读取：开始/结束拖拽时不必让 DayColumn 顶层整列重组
    val draggingCourseSlots = draggingSlotsState?.slots.orEmpty()

    val renderDataList = remember(
        courses,
        currentWeek,
        holidayCancelledCourseIds,
        sectionTimes,
    ) {
        buildCourseRenderData(
            courses = courses,
            currentWeek = currentWeek,
            cancelledIds = holidayCancelledCourseIds,
            sectionTimes = sectionTimes,
        )
    }

    // 课间贴顶卡按实测「一行课名」高显示，随文字缩放/密度变化，不硬编码
    val oneLineHeightDp = courseCardOneLineHeightDp(style.cardTextScale)

    // 本列每张卡（含折叠副本）的纵向几何一次算好：数据与网格几何不变时不随重组重算
    val cardLayouts = remember(
        renderDataList,
        grid,
        sectionTimes,
        style.cardHeightPerSection,
        morningSections,
        afternoonSections,
        eveningSections,
        oneLineHeightDp,
    ) {
        buildCardLayouts(
            renderDataList = renderDataList,
            morningSections = morningSections,
            afternoonSections = afternoonSections,
            eveningSections = eveningSections,
            cardHeightPerSection = style.cardHeightPerSection,
            sectionTimes = sectionTimes,
            grid = grid,
            oneLineHeightDp = oneLineHeightDp,
        )
    }

    /**
     * 本列卡片的叠压序：由 DayColumn 顶层用 [cardLayerRanksOf] 算好（课程与日程同一份，
     * 规则见 CourseCardLayering）。这里只查表，不另起一套公式。
     */
    fun layerRank(course: Course): Int = layerRanks[course.id] ?: 0

    // 身份只按 course.id：无 key 时挪走一节课会让整列串位、文字动画误判换字。
    // 拖拽浮层已接管的卡静默移除，落地后不再显形。
    val draggedIds = remember { HashSet<String>() }
    val cardPresence = rememberRevealPresence(
        renderDataList,
        silentRemoval = { it.course.id in draggedIds },
        keyOf = { it.course.id },
    )
    if (draggingCourseSlots.isNotEmpty()) {
        draggedIds.clear()
        draggedIds.addAll(draggingCourseSlots.map { it.first })
    } else if (cardPresence.none { !it.visible }) {
        draggedIds.clear()
    }

    // 被折叠的同槽课：原位补一份不可见的录制副本，展开浮层才能截到这张课
    renderDataList.forEach { renderData ->
        renderData.hiddenCourses.forEach { hidden ->
            val layout = cardLayouts[hidden.id]
            if (layout != null) {
                key("capture", hidden.id) {
                    CourseSlotCard(
                        course = hidden,
                        style = style,
                        geometry = layout,
                        hasMultipleCourses = true,
                        conflictCourseCount = renderData.conflictCount,
                        isCurrentWeekCourse = true,
                        isDragging = false,
                        isHoliday = isHoliday && hidden.id !in holidayExemptCourseIds,
                        isCourseCancelled = hidden.id in holidayCancelledCourseIds,
                        isWorkSwap = isWorkSwap,
                        touchState = touchState,
                        revealModifier = Modifier,
                        onClick = NoOpClick,
                        onLongPressStart = NoOpLongPress,
                        captureOnly = true,
                        // 副本只出像素：zIndex 压底，否则会抢走上层卡的点击
                        zIndex = -1f,
                    )
                }
            }
        }
    }

    cardPresence.forEach { presence ->
        val renderData = presence.value
        val course = renderData.course
        key(presence.key) {
            val cardReveal = rememberScheduleRevealState(
                visible = presence.visible,
                animateEnter = presence.animateEnter,
            )
            val isCurrentWeekCourse = renderData.isCurrentWeekCourse
            // 调课落地只让新状态淡入；翻周换基线不播
            val stateReveal = rememberScheduleRevealReplay(
                epoch = currentWeek,
                state = isCurrentWeekCourse,
            )
            val cardRevealAnimating = cardReveal.isAnimating
            val stateRevealAnimating = stateReveal.isAnimating
            // 显隐层 Modifier 按动画状态复用：卡片参数不变时才能跳过重组
            val revealModifier = remember(
                cardReveal,
                cardRevealAnimating,
                stateReveal,
                stateRevealAnimating,
            ) {
                when {
                    cardRevealAnimating -> Modifier.scheduleRevealLayer(cardReveal)
                    stateRevealAnimating -> Modifier.scheduleRevealLayer(stateReveal)
                    else -> Modifier
                }
            }
            val isDragging = course.id in expandedCourseIds ||
                ((course.id to currentWeek) in draggingCourseSlots && isCurrentWeekCourse)
            val cardHoliday = isHoliday && course.id !in holidayExemptCourseIds
            val isCancelled = course.id in holidayCancelledCourseIds
            // 回调按课程记忆：本层因叠压/拖拽重组时，未变的卡仍可跳过
            val openDetail = remember(course, onCourseClick, onPendingChange) {
                { anchor: Rect ->
                    onPendingChange(-1, -1)
                    onCourseClick(course, anchor)
                }
            }
            val longPress = remember(course, currentWeek, isCurrentWeekCourse, onCourseLongPress) {
                { left: Float, top: Float, width: Float, height: Float ->
                    if (isCurrentWeekCourse) {
                        onCourseLongPress(course, left, top, width, height, currentWeek)
                    }
                }
            }
            val layout = cardLayouts[course.id]
            if (layout != null) {
                // 同一张课的各分段共用一个叠压序：它们本来就该在同一层
                CourseSlotCard(
                    course = course,
                    style = style,
                    geometry = layout,
                    hasMultipleCourses = renderData.hasHiddenCourses,
                    conflictCourseCount = renderData.conflictCount,
                    isCurrentWeekCourse = isCurrentWeekCourse,
                    isDragging = isDragging,
                    isHoliday = cardHoliday,
                    isCourseCancelled = isCancelled,
                    isWorkSwap = isWorkSwap,
                    touchState = touchState,
                    revealModifier = revealModifier,
                    onClick = openDetail,
                    onLongPressStart = longPress,
                    zIndex = layerRank(course).toFloat(),
                )
            }
        }
    }
}

@Composable
private fun CourseSlotCard(
    course: Course,
    style: ColumnCardStyle,
    geometry: CustomTimeLayout,
    hasMultipleCourses: Boolean,
    conflictCourseCount: Int,
    isCurrentWeekCourse: Boolean,
    isDragging: Boolean,
    isHoliday: Boolean,
    isCourseCancelled: Boolean,
    isWorkSwap: Boolean,
    touchState: ScheduleTouchState?,
    @Suppress("ModifierParameter") revealModifier: Modifier,
    onClick: (Rect) -> Unit,
    onLongPressStart: (Float, Float, Float, Float) -> Unit,
    captureOnly: Boolean = false,
    zIndex: Float = 0f,
) {
    // 位置/层序/副本透明按几何记忆：Modifier 结构相等，卡片参数不变时可跳过重组
    val slotModifier = remember(geometry.topDp, zIndex, captureOnly) {
        Modifier
            .offset(y = geometry.topDp.dp)
            .zIndex(zIndex)
            // 画在代表卡下面，视觉上完全不可见，但逐卡录制能拿到这张课自己的像素
            .then(if (captureOnly) Modifier.alpha(0.002f) else Modifier)
    }
    CourseCard(
        modifier = slotModifier.then(revealModifier),
        course = course,
        isDark = style.isDark,
        isCurrentWeek = isCurrentWeekCourse,
        isHoliday = isHoliday,
        isCourseCancelled = isCourseCancelled,
        isWorkSwap = isWorkSwap,
        hasMultipleCourses = hasMultipleCourses,
        conflictCourseCount = conflictCourseCount,
        softGlassSurface = style.softGlassSurface,
        cardAlpha = style.cardAlpha,
        cardSurfaceAlpha = style.cardSurfaceAlpha,
        solidBackingColor = style.solidBackingColor,
        cardHeightPerSection = style.cardHeightPerSection,
        customCardHeightDp = geometry.heightDp,
        cardCornerRadius = style.cardCornerRadius,
        isTablet = style.isTablet,
        cardContentAlignment = style.cardContentAlignment,
        cardTextColor = style.cardTextColor,
        cardTextScale = style.cardTextScale,
        showClassroom = style.showClassroom,
        showTeacher = style.showTeacher,
        isDragging = isDragging,
        // 能拖的只有本周真卡：截图副本要出像素，非本周卡没有落点（拖了也只是吞掉手势）
        touchState = if (captureOnly || !isCurrentWeekCourse) null else touchState,
        onClick = if (captureOnly) NoOpClick else onClick,
        onLongPressStart = if (captureOnly) NoOpLongPress else onLongPressStart,
    )
}

// ── 列几何与分组（纯函数） ──────────────────────────────────────────────────

/** 节次表 → 每节的起止分钟；缺失或写坏的节次记 (-1, -1)。 */
private fun parseSectionTimes(
    sectionTimes: Map<Int, String>,
    totalSections: Int,
): List<Pair<Int, Int>> = List(totalSections) { index ->
    val parts = sectionTimes[index + 1]?.split("-").orEmpty()
    if (parts.size == 2) {
        parseClockMinutes(parts[0]) to parseClockMinutes(parts[1])
    } else {
        -1 to -1
    }
}

/** 普通课按节次范围占格；自定义时间课按时间区间反查覆盖的节次。 */
private fun computeOccupiedSections(
    courses: List<Course>,
    parsedSectionTimes: List<Pair<Int, Int>>,
): Set<Int> = buildSet {
    courses.forEach { course ->
        if (!course.hasValidCustomTime()) {
            for (section in course.startSection..course.endSection) add(section)
            return@forEach
        }
        val start = parseClockMinutes(course.customStartTime)
        val end = parseClockMinutes(course.customEndTime)
        if (start < 0 || end < 0 || start == end) return@forEach
        parsedSectionTimes.forEachIndexed { index, time ->
            val [sectionStart, sectionEnd] = time
            if (sectionStart >= 0 && sectionEnd >= 0 && start < sectionEnd && end > sectionStart) {
                add(index + 1)
            }
        }
        // 跨午夜（end < start）：00:00 之前的节次仍属于这门课
        if (end < start) {
            parsedSectionTimes.forEachIndexed { index, time ->
                if (time.first >= start) add(index + 1)
            }
        }
    }
}

/** 日程占住的节次：按分钟区间与节次区间求交。 */
private fun computeAgendaSections(
    agenda: List<AgendaItem>,
    parsedSectionTimes: List<Pair<Int, Int>>,
): Set<Int> = buildSet {
    agenda.forEach { item ->
        val range = item.minuteRange() ?: return@forEach
        addAll(sectionsOverlapping(range.first, range.second, parsedSectionTimes))
    }
}

/** [start, end) 这一分钟区间压到了哪些节次（半开区间，首尾相接不算占用）。 */
private fun sectionsOverlapping(
    start: Int,
    end: Int,
    parsedSectionTimes: List<Pair<Int, Int>>,
): Set<Int> = buildSet {
    parsedSectionTimes.forEachIndexed { index, time ->
        val [sectionStart, sectionEnd] = time
        if (sectionStart >= 0 && sectionEnd >= 0 && start < sectionEnd && end > sectionStart) {
            add(index + 1)
        }
    }
}

/** 节次 → y 反查：落在哪一节，空白缝里返回 -1。 */
private fun sectionAt(
    y: Float,
    sectionTopPx: FloatArray,
    perSectionPx: Float,
    totalSections: Int,
): Int {
    for (section in 1..totalSections) {
        val top = sectionTopPx[section]
        if (y >= top && y < top + perSectionPx) return section
    }
    return -1
}

/**
 * 同一格的课程归并成一张代表卡。
 *
 * 本周有课时露出这一摞的顶层（见 [pickCardRepresentative]），其余进小圆点、补录制副本；
 * 本周无课时按「谁下一次更早会上」挑一条。
 * 渲染序列走 [cardLayerComparatorBy]（本周压非本周、开始越早越在上），与 zIndex 同源。
 *
 * 分组键走 [courseSlotKey]（起止完全重合才算同一格）：只有视觉上完全叠住的两张卡
 * 才合并成一张牌并出角标；3-4 节 vs 第 4 节这种部分相交的各画各的，不提示冲突。
 */
private fun buildCourseRenderData(
    courses: List<Course>,
    currentWeek: Int,
    cancelledIds: Set<String>,
    sectionTimes: Map<Int, String>,
): List<CourseRenderData> {
    val result = mutableListOf<CourseRenderData>()
    courses
        .map { courseSlotKey(it, sectionTimes) to it }
        .groupBy({ it.first }, { it.second })
        .forEach { [_, slotCourses] ->
            val [currentWeekCourses, otherCourses] = slotCourses.partition { it.isActiveInWeek(currentWeek) }
            if (currentWeekCourses.isNotEmpty()) {
                // 露出的那张 = 这一摞的顶层（见 pickCardRepresentative）：课表里看到的就是摊开后最前面那张
                val representative = pickCardRepresentative(
                    currentWeekCourses, currentWeek, cancelledIds, sectionTimes,
                )
                val hidden = currentWeekCourses.filter { it.id != representative.id }
                result.add(
                    CourseRenderData(
                        course = representative,
                        isCurrentWeekCourse = true,
                        hasHiddenCourses = hidden.isNotEmpty() || otherCourses.isNotEmpty(),
                        // 同格本周课程数（含被折叠的）：>=2 即真冲突
                        conflictCount = currentWeekCourses.size,
                        // 只给「本周被折叠」的课补录制副本：它们此刻就在屏幕上这一格里，
                        // 位置和样式都对；别的周的课本来就不在这屏，补了也只会挪到看不见的地方。
                        hiddenCourses = hidden,
                    )
                )
            } else {
                val representative = pickNonCurrentWeekCourse(otherCourses, currentWeek) ?: return@forEach
                result.add(
                    CourseRenderData(
                        course = representative,
                        isCurrentWeekCourse = false,
                        hasHiddenCourses = otherCourses.size > 1,
                        conflictCount = 0,
                    )
                )
            }
        }
    return result.sortedWith(cardLayerComparatorBy { it.course.cardLayerItem(currentWeek, sectionTimes) })
}

/**
 * 本列所有卡（可见卡 + 折叠录制副本）的纵向几何表：按课程 id 索引。
 * 自定义时间课按分钟→y 插值（课间贴顶用同一份一行高），节次课按网格几何整卡连续绘制。
 */
private fun buildCardLayouts(
    renderDataList: List<CourseRenderData>,
    morningSections: Int,
    afternoonSections: Int,
    eveningSections: Int,
    cardHeightPerSection: Float,
    sectionTimes: Map<Int, String>,
    grid: SpecialGridLayout,
    oneLineHeightDp: Float,
): Map<String, CustomTimeLayout> {
    val layouts = HashMap<String, CustomTimeLayout>()
    fun putLayout(course: Course) {
        if (course.hasValidCustomTime()) {
            val layout = computeCustomTimeLayout(
                customStart = course.customStartTime,
                customEnd = course.customEndTime,
                morningSections = morningSections,
                afternoonSections = afternoonSections,
                eveningSections = eveningSections,
                cardHeightPerSection = cardHeightPerSection,
                sectionTimes = sectionTimes,
                grid = grid,
                oneLineHeightDp = oneLineHeightDp,
            )
            if (layout != null) layouts[course.id] = layout
        } else {
            layouts[course.id] = CustomTimeLayout(
                topDp = grid.sectionTop[course.startSection] ?: 0f,
                heightDp = sectionSpanHeightDp(
                    grid, course.startSection, course.endSection, cardHeightPerSection,
                ),
            )
        }
    }
    renderDataList.forEach { renderData ->
        putLayout(renderData.course)
        renderData.hiddenCourses.forEach(::putLayout)
    }
    return layouts
}

/** 节次课的整卡视觉高度：按网格节次顶差值算，跨午休/晚休时把分界缝与虚拟行高一并计入。 */
private fun sectionSpanHeightDp(
    grid: SpecialGridLayout,
    startSection: Int,
    endSection: Int,
    cardHeightPerSection: Float,
): Float {
    val top = grid.sectionTop[startSection] ?: 0f
    val bottom = (grid.sectionTop[endSection] ?: top) + cardHeightPerSection
    return (bottom - top).coerceAtLeast(cardHeightPerSection)
}

/** 自定义时间课在列内的纵向区间（dp）：`topDp to heightDp` */
internal fun customTimeVerticalSpanDp(
    startMinute: Int,
    endMinute: Int,
    totalSections: Int,
    sectionTimes: Map<Int, String>,
    sectionTopDp: Map<Int, Float>,
    cardHeightPerSection: Float,
    columnBottomDp: Float,
    virtualRows: List<VirtualGridRow> = emptyList(),
): Pair<Float, Float>? {
    if (startMinute < 0 || endMinute < 0 || startMinute == endMinute) return null

    // 分钟→y 锚点 = 节次起止 + 虚拟行起止，分段线性插值。
    // 休段/越界段在虚拟行内按真实时长展开；没有虚拟行的空隙也按时间线性，
    // 与调课落点的 y→分钟 反查（gridMinuteAt）保持同一口径。
    val anchors = buildList {
        for (section in 1..totalSections) {
            val parts = sectionTimes[section]?.split("-").orEmpty()
            if (parts.size != 2) continue
            val sectionStart = parseClockMinutes(parts[0])
            val sectionEnd = parseClockMinutes(parts[1])
            if (sectionStart < 0 || sectionEnd < 0) continue
            val top = sectionTopDp[section] ?: 0f
            add(sectionStart to top)
            add(sectionEnd to top + cardHeightPerSection)
        }
        virtualRows.forEach { row ->
            add(row.startMinute to row.top)
            add(row.endMinute to row.top + row.height)
        }
    }.sortedBy { it.first }.fold(mutableListOf<Pair<Int, Float>>()) { unique, anchor ->
        // 连续节次 end == 下节 start、虚拟行边界 == 节次边界：去重避免零宽插值区间
        if (unique.isNotEmpty() && unique.last().first == anchor.first) {
            unique[unique.lastIndex] = anchor
        } else {
            unique.add(anchor)
        }
        unique
    }
    if (anchors.isEmpty()) return null

    fun timeToY(minutes: Int): Float {
        // 与 SpecialGrid.timeToY 同口径：首尾之外按相邻锚点的斜率延伸，而不是直接夹到列底。
        // 尤其 minutes == 最后一个锚点（末节结束）时，底边必须落在 anchor.second：
        // 曾在此处一律返回 columnBottomDp，导致结束时间正好等于末节结束（如 20:50）的
        // 自定义时间课被从末节顶一直拉到列底（19:00-20:50 的 2 行卡撑成 4 行）。
        if (minutes <= anchors.first().first) {
            val a0 = anchors[0]
            val a1 = anchors.getOrElse(1) { a0 }
            val rate = if (a1.first > a0.first) (a1.second - a0.second) / (a1.first - a0.first) else 0f
            return (a0.second + (minutes - a0.first) * rate).coerceIn(0f, columnBottomDp)
        }
        if (minutes >= anchors.last().first) {
            val a1 = anchors.last()
            val a0 = anchors.getOrElse(anchors.lastIndex - 1) { a1 }
            val rate = if (a1.first > a0.first) (a1.second - a0.second) / (a1.first - a0.first) else 0f
            return (a1.second + (minutes - a1.first) * rate).coerceIn(0f, columnBottomDp)
        }
        for (i in 1..anchors.lastIndex) {
            if (minutes <= anchors[i].first) {
                val a0 = anchors[i - 1]
                val a1 = anchors[i]
                val span = a1.first - a0.first
                val t = if (span > 0) (minutes - a0.first).toFloat() / span else 0f
                return (a0.second + (a1.second - a0.second) * t).coerceIn(0f, columnBottomDp)
            }
        }
        return columnBottomDp
    }

    val top = timeToY(startMinute)
    // 跨午夜（结束早于开始，或落点越过 24 点）：当天没有「次日」格，画到列底
    val bottom = if (endMinute < startMinute || endMinute >= 24 * 60) {
        columnBottomDp
    } else {
        timeToY(endMinute)
    }
    return top to (bottom - top).coerceAtLeast(0f)
}

/**
 * 课程整段落在普通课间（非午/晚休分界）时，返回下一节的顶部 y；否则 null。
 * 课间两节在网格上紧贴（无缝），分钟→Y 会塌成零高，故贴下一节顶、按一行课名最小高显示。
 */
private fun normalBreakSnapTopDp(
    startMinute: Int,
    endMinute: Int,
    totalSections: Int,
    morningSections: Int,
    afternoonSections: Int,
    sectionTimes: Map<Int, String>,
    grid: SpecialGridLayout,
): Float? {
    if (endMinute <= startMinute) return null
    val dinnerAfter = morningSections + afternoonSections
    for (section in 1 until totalSections) {
        // 午/晚休分界交给虚拟行，不在这里贴顶
        if (section == morningSections || section == dinnerAfter) continue
        val gapStart = sectionEndMinute(sectionTimes, section) ?: continue
        val gapEnd = sectionStartMinute(sectionTimes, section + 1) ?: continue
        if (gapEnd <= gapStart) continue
        if (startMinute >= gapStart && endMinute <= gapEnd) {
            return grid.sectionTop[section + 1]
        }
    }
    return null
}

/** 自定义时间课按时间比例插值定位；跨午/晚休用统一分钟→Y，超范围钳到列顶/底。 */
private fun computeCustomTimeLayout(
    customStart: String?,
    customEnd: String?,
    morningSections: Int,
    afternoonSections: Int,
    eveningSections: Int,
    cardHeightPerSection: Float,
    sectionTimes: Map<Int, String>,
    grid: SpecialGridLayout,
    /** 课间贴顶卡的高度：课程卡传实测「一行课名」高，日程默认沿用最小卡高。 */
    oneLineHeightDp: Float = MIN_CARD_HEIGHT_DP,
): CustomTimeLayout? {
    val start = parseClockMinutes(customStart)
    val end = parseClockMinutes(customEnd)
    if (start < 0 || end < 0) return null
    // 整段落进普通课间（午/晚休除外）：课间在网格上没有厚度，贴下一节顶显示，高度只留一行课名
    val breakTop = normalBreakSnapTopDp(
        startMinute = start,
        endMinute = end,
        totalSections = morningSections + afternoonSections + eveningSections,
        morningSections = morningSections,
        afternoonSections = afternoonSections,
        sectionTimes = sectionTimes,
        grid = grid,
    )
    if (breakTop != null) return CustomTimeLayout(breakTop, oneLineHeightDp)
    val span = customTimeVerticalSpanDp(
        startMinute = start,
        endMinute = end,
        totalSections = morningSections + afternoonSections + eveningSections,
        sectionTimes = sectionTimes,
        sectionTopDp = grid.sectionTop,
        cardHeightPerSection = cardHeightPerSection,
        columnBottomDp = grid.totalHeight,
        virtualRows = grid.virtualRows,
    ) ?: return null
    return CustomTimeLayout(span.first, span.second)
}

// ── 加号卡与玻璃面板 ────────────────────────────────────────────────────────

/** 落点遮罩与加号卡共用一条位移曲线：换格时像同一张牌连续滑过去，不重新出现。 */
internal val CardMoveSpringSpec: SpringSpec<Float> = spring(dampingRatio = 0.95f, stiffness = 800f)

/** 拖动加号卡跨档时的弹簧：档位离散变化，视觉上连续弹过去。 */
private val DragSnapSpringSpec = spring<Float>(dampingRatio = 0.82f, stiffness = 1000f)
internal val CardEnterEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
internal val CardExitEasing = CubicBezierEasing(0.4f, 0f, 1f, 1f)
internal const val CARD_ANIM_MILLIS = 240
/** 加号卡首次出现的起始缩放：轻微放大淡入。 */
private const val PENDING_ADD_ENTER_SCALE = 0.92f

/** 加号卡在父坐标系里的目标框（像素）。 */
internal data class PendingAddCardBox(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

/**
 * 加号卡的动画宿主：调用方只给目标框与点击回调。
 * 首次出现轻微放大淡入；已有卡片时换目标复用落点遮罩的弹簧曲线连续滑过去；目标清空仅淡出。
 * 给了 [resizeLimits] 与 [onResize] 时整张卡可上下滑动：[onResize] 按整节 / 5 分钟档位
 * 回写宿主状态并返回吸附框，视觉框在档位切换时用弹簧连续弹过去。
 */
@Composable
internal fun AnimatedPendingAddCard(
    target: PendingAddCardBox?,
    isDark: Boolean,
    cardCornerRadius: Float,
    softGlassSurface: SoftGlassSurface? = null,
    resizeLimits: PendingAddResizeLimits? = null,
    onResize: ((PendingAddCardBox) -> PendingAddCardBox)? = null,
    onClick: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val left = remember { Animatable(0f) }
    val top = remember { Animatable(0f) }
    val width = remember { Animatable(0f) }
    val height = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    var lastTarget by remember { mutableStateOf<PendingAddCardBox?>(null) }
    // 拖动期间在离散吸附档位间用弹簧驱动视觉框；松手收口到最终吸附框
    var dragBase by remember { mutableStateOf<PendingAddCardBox?>(null) }
    var dragSnapped by remember { mutableStateOf<PendingAddCardBox?>(null) }
    var dragging by remember { mutableStateOf(false) }

    val hasTarget = target != null
    val mounted by remember(hasTarget) {
        derivedStateOf { hasTarget || alpha.value > 0.01f }
    }
    if (!mounted) return

    LaunchedEffect(target) {
        if (target == null) {
            alpha.animateTo(0f, tween(CARD_ANIM_MILLIS, easing = CardExitEasing))
            lastTarget = null
        } else if (dragging) {
            // 拖动中宿主随吸附结果更新 target，几何由拖动弹簧驱动，这里只记账
            lastTarget = target
        } else {
            val wasVisible = lastTarget != null && alpha.value > 0.05f
            if (!wasVisible) {
                left.snapTo(target.left)
                top.snapTo(target.top)
                width.snapTo(target.width)
                height.snapTo(target.height)
                alpha.snapTo(0f)
                scale.snapTo(PENDING_ADD_ENTER_SCALE)
                launch { alpha.animateTo(1f, tween(CARD_ANIM_MILLIS, easing = CardEnterEasing)) }
                launch { scale.animateTo(1f, tween(CARD_ANIM_MILLIS, easing = CardEnterEasing)) }
            } else {
                launch { left.animateTo(target.left, CardMoveSpringSpec) }
                launch { top.animateTo(target.top, CardMoveSpringSpec) }
                launch { width.animateTo(target.width, CardMoveSpringSpec) }
                launch { height.animateTo(target.height, CardMoveSpringSpec) }
                if (scale.value < 1f) {
                    launch { scale.animateTo(1f, tween(CARD_ANIM_MILLIS, easing = CardEnterEasing)) }
                }
                if (alpha.value < 1f) {
                    launch { alpha.animateTo(1f, tween(CARD_ANIM_MILLIS, easing = CardEnterEasing)) }
                }
            }
            lastTarget = target
        }
    }

    // 目标清空后的淡出期不响应点击/拖动：此时添加弹窗可能已经打开
    val interactive = target != null
    val resizable = interactive && resizeLimits != null && onResize != null
    // 位置/透明度由 Animatable 每帧驱动，必须读进玻璃重绘信号
    val motionRedraw: () -> Unit = remember {
        {
            left.value
            top.value
            width.value
            height.value
            alpha.value
            scale.value
        }
    }
    fun animateBoxTo(box: PendingAddCardBox, spec: AnimationSpec<Float>) {
        scope.launch {
            launch { left.animateTo(box.left, spec) }
            launch { top.animateTo(box.top, spec) }
            launch { width.animateTo(box.width, spec) }
            launch { height.animateTo(box.height, spec) }
        }
    }
    fun finishResize(openDialog: Boolean) {
        val snapped = dragSnapped
        dragBase = null
        dragSnapped = null
        dragging = false
        if (snapped != null) {
            lastTarget = snapped
            animateBoxTo(snapped, CardMoveSpringSpec)
        }
        // 滑动松手即以那一刻的最终值打开添加弹窗
        if (openDialog) onClick()
    }
    PendingAddCard(
        isDark = isDark,
        cardCornerRadius = cardCornerRadius,
        softGlassSurface = softGlassSurface,
        motionRedraw = motionRedraw,
        resizable = resizable,
        onResizeStart = {
            val current = PendingAddCardBox(left.value, top.value, width.value, height.value)
            dragBase = current
            dragSnapped = current
            dragging = true
            scope.launch {
                left.stop()
                top.stop()
                width.stop()
                height.stop()
            }
        },
        onResizeDrag = { totalDy ->
            val base = dragBase
            if (resizeLimits != null && base != null && onResize != null) {
                // 以最初落点段为锚：往上滑向上长，往下滑向下长，不松手跨过锚点可以直接切到另一侧
                val visual = clampPendingAddResize(base, totalDy, resizeLimits)
                val snapped = onResize(visual)
                // 高度只取离散档位（整节 / 5 分钟），档位切换时用弹簧连续弹到新档位
                if (snapped != dragSnapped) {
                    dragSnapped = snapped
                    animateBoxTo(snapped, DragSnapSpringSpec)
                }
            }
        },
        onResizeEnd = { finishResize(openDialog = true) },
        onResizeCancel = { finishResize(openDialog = false) },
        modifier = Modifier
            .offset { IntOffset(left.value.roundToInt(), top.value.roundToInt()) }
            .layout { measurable, _ ->
                val widthPx = width.value.roundToInt().coerceAtLeast(0)
                val heightPx = height.value.roundToInt().coerceAtLeast(0)
                val placeable = measurable.measure(Constraints.fixed(widthPx, heightPx))
                layout(widthPx, heightPx) { placeable.place(0, 0) }
            }
            .graphicsLayer {
                this.alpha = alpha.value
                scaleX = scale.value
                scaleY = scale.value
                transformOrigin = TransformOrigin.Center
            },
        onClick = { if (interactive) onClick() },
    )
}

/** 把拖动后的视觉框钳进允许的像素边界：往上滑只拉长上缘（下缘锚定原位置），往下滑只拉长下缘。 */
private fun clampPendingAddResize(
    base: PendingAddCardBox,
    dy: Float,
    limits: PendingAddResizeLimits,
): PendingAddCardBox {
    val bottom = base.top + base.height
    return if (dy <= 0f) {
        val minTop = limits.minTop.coerceAtMost(base.top)
        val newTop = (base.top + dy).coerceIn(minTop, base.top)
        base.copy(top = newTop, height = bottom - newTop)
    } else {
        val maxBottom = limits.maxBottom.coerceAtLeast(bottom)
        val newBottom = (bottom + dy).coerceIn(bottom, maxBottom)
        base.copy(height = newBottom - base.top)
    }
}

/** 加号卡上下示意横线离卡片表面的距离。 */
private val PENDING_ADD_LINE_INSET = 2.dp

/** 加号卡：网格空槽与时间轴空白点击共用同一张，外观只在这里改。 */
@Composable
internal fun PendingAddCard(
    isDark: Boolean,
    cardCornerRadius: Float,
    softGlassSurface: SoftGlassSurface? = null,
    motionRedraw: (() -> Unit)? = null,
    resizable: Boolean = false,
    onResizeStart: () -> Unit = {},
    onResizeDrag: (Float) -> Unit = {},
    onResizeEnd: () -> Unit = {},
    onResizeCancel: () -> Unit = onResizeEnd,
    @Suppress("ModifierParameter") modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val pendingColor =
        (if (NexioTheme.isDynamicColor) NexioTheme.colorScheme.primary else Color(0xFF9E9E9E))
            .copy(alpha = if (isDark) 0.13f else 0.15f)
    // 横线颜色与加号图标同源（同一个 contentColor），不做额外加浓
    val contentColor = when {
        softGlassSurface != null -> if (isDark) {
            Color(0xFFF0F0F0).copy(alpha = 0.64f)
        } else {
            Color(0xFF242424).copy(alpha = 0.5f)
        }
        NexioTheme.isDynamicColor -> NexioTheme.colorScheme.onSurfaceVariantActions
        else -> Color(0xFF9E9E9E).copy(alpha = 0.5f)
    }
    // 拖动期间会重组，回调取最新值且手势识别不能因回调换实例而重启
    val latestOnResizeStart by rememberUpdatedState(onResizeStart)
    val latestOnResizeDrag by rememberUpdatedState(onResizeDrag)
    val latestOnResizeEnd by rememberUpdatedState(onResizeEnd)
    val latestOnResizeCancel by rememberUpdatedState(onResizeCancel)

    Box(
        modifier = modifier.pointerInput(resizable) {
            if (!resizable) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val touchSlop = viewConfiguration.touchSlop
                var totalDy = 0f
                var dragStarted = false
                var released = false
                try {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial)
                            .changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            released = change.changedToUp()
                            break
                        }
                        val delta = change.position - change.previousPosition
                        if (!dragStarted) {
                            totalDy += delta.y
                            val motion = change.position - down.position
                            if (abs(motion.x) > abs(motion.y) && abs(motion.x) >= touchSlop) break
                            if (abs(totalDy) >= touchSlop) {
                                dragStarted = true
                                totalDy -= if (totalDy > 0f) touchSlop else -touchSlop
                                change.consume()
                                latestOnResizeStart()
                                latestOnResizeDrag(totalDy)
                            }
                        } else {
                            change.consume()
                            totalDy += delta.y
                            latestOnResizeDrag(totalDy)
                        }
                    }
                } finally {
                    if (dragStarted) {
                        if (released) latestOnResizeEnd() else latestOnResizeCancel()
                    }
                }
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        if (softGlassSurface != null) {
            val backdropShape = remember(cardCornerRadius) {
                ContinuousRoundedRectangle(cardCornerRadius.dp)
            }
            val origin = remember { arrayOf(Offset.Zero) }
            val glassModifier = rememberPanelGlassModifier(
                softGlassSurface = softGlassSurface,
                cornerRadius = cardCornerRadius,
                origin = { origin[0] },
                onFrame = motionRedraw,
            )
            val surfaceColor = if (NexioTheme.isDynamicColor) {
                NexioTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.64f else 0.5f)
            } else if (isDark) {
                Color(0xFF242424).copy(alpha = 0.64f)
            } else {
                Color(0xFFF0F0F0).copy(alpha = 0.5f)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 2.dp, vertical = 2.dp)
                    .onGloballyPositioned { origin[0] = it.positionInWindow() }
                    .then(glassModifier ?: Modifier)
                    .background(surfaceColor, backdropShape)
            ) {
                Card(
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = cardCornerRadius.dp,
                    insideMargin = PaddingValues(0.dp),
                    showIndication = true,
                    colors = CardDefaults.defaultColors(
                        color = Color.Transparent,
                        contentColor = contentColor,
                    ),
                    onClick = onClick,
                ) {
                    PendingAddCardBody(contentColor)
                }
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                cornerRadius = cardCornerRadius.dp,
                insideMargin = PaddingValues(0.dp),
                pressFeedbackType = PressFeedbackType.Sink,
                showIndication = true,
                colors = CardDefaults.defaultColors(
                    color = pendingColor,
                    contentColor = contentColor,
                ),
                onClick = onClick,
            ) {
                PendingAddCardBody(contentColor)
            }
        }
    }
}

/** 加号图标 + 上下示意横线：画在 Card 内容里，按压缩放时与卡片同层一起缩放、一起被轮廓裁剪。 */
@Composable
private fun PendingAddCardBody(contentColor: Color) {
    Box(modifier = Modifier.fillMaxSize()) {
        AddIcon()
        PendingAddLine(
            edge = PendingAddEdge.Top,
            lineColor = contentColor,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        PendingAddLine(
            edge = PendingAddEdge.Bottom,
            lineColor = contentColor,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** 加号卡上下缘的示意横线。 */
@Composable
private fun PendingAddLine(
    edge: PendingAddEdge,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    val isTop = edge == PendingAddEdge.Top
    Box(
        modifier = modifier
            .offset(y = if (isTop) PENDING_ADD_LINE_INSET else -PENDING_ADD_LINE_INSET)
            .size(22.dp, 2.dp)
            .background(lineColor, ContinuousRoundedRectangle(1.dp))
    )
}

@Composable
private fun AddIcon(size: Dp = 22.dp) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = NexioIcons.Add,
            contentDescription = CommonStr.add(),
            modifier = Modifier.size(size),
        )
    }
}

/** 带柔光玻璃的面板 modifier；没有采样源或平台不支持时返回 null，调用方退回纯色。 */
@Suppress("ModifierFactoryExtensionFunction")
@Composable
internal fun rememberPanelGlassModifier(
    softGlassSurface: SoftGlassSurface?,
    cornerRadius: Float,
    origin: () -> Offset,
    onFrame: (() -> Unit)? = null,
): Modifier? {
    val density = LocalDensity.current
    val radiusPx = remember(cornerRadius, density) { with(density) { cornerRadius.dp.toPx() } }
    val baseRedraw = LocalGlassRedrawSignal.current
    val redraw = remember(baseRedraw, onFrame) {
        if (onFrame == null) {
            baseRedraw
        } else {
            {
                baseRedraw()
                onFrame()
            }
        }
    }
    return remember(softGlassSurface, radiusPx, density, redraw) {
        softGlassSurface?.modifier(
            density = density,
            radiusPx = radiusPx,
            origin = origin,
            redraw = redraw,
        )
    }
}

// ── 特殊横带 ────────────────────────────────────────────────────────────────

/** 槽位键：网格与时间轴共用的「同一张牌」判据 —— **起止分钟完全重合**才算同一格。 */
internal fun courseSlotKey(course: Course, sectionTimes: Map<Int, String>): String =
    CourseTimeResolver.spanKey(course, sectionTimes)

/** 当前时刻是否落在 [startTime]~[endTime] 内；自带 30 秒节拍，只让横带重组。 */
@Composable
internal fun rememberIsOngoing(startTime: String, endTime: String): Boolean {
    var ongoing by remember(startTime, endTime) { mutableStateOf(false) }
    LaunchedEffect(startTime, endTime) {
        while (true) {
            val now = nowLocalTime()
            val nowMinutes = now.hour * 60 + now.minute
            val start = parseClockMinutes(startTime)
            val end = parseClockMinutes(endTime)
            ongoing = start >= 0 && end >= 0 && CourseTimeSpan.isActiveAt(start, end, nowMinutes)
            delay(30_000L.milliseconds)
        }
    }
    return ongoing
}

@Composable
fun SpecialBandOverlay(
    name: String,
    startTime: String,
    endTime: String,
    hasBlur: Boolean,
    isDark: Boolean,
    cardCornerRadius: Float,
    cardAlpha: Float,
    cardSurfaceAlpha: Float = 0.34f,
    isTablet: Boolean = false,
    softGlassSurface: SoftGlassSurface? = null,
    // 子块为空时退化为整条显示名称
    items: List<SpecialItem> = emptyList(),
    // 每个可见列实际显示的星期（长度 = 列数），决定子块定位与列宽
    dayRange: List<Int> = emptyList(),
) {
    val shownName = name.ifBlank { SchedStr.specialCourses() }
    val alphaFactor = cardAlpha / 0.12f
    val cornerRadius = if (isTablet) cardCornerRadius * 1.3f else cardCornerRadius
    val isOngoing = rememberIsOngoing(startTime, endTime)
    val backgroundColor = when {
        isOngoing -> scheduleAccentColor().copy(alpha = (0.16f * alphaFactor).coerceIn(0f, 1f))
        isDark -> Color.White.copy(alpha = (0.06f * alphaFactor).coerceIn(0f, 1f))
        else -> Color.Black.copy(alpha = (0.04f * alphaFactor).coerceIn(0f, 1f))
    }

    if (hasBlur) {
        val backdropShape = remember(cornerRadius) { ContinuousRoundedRectangle(cornerRadius.dp) }
        val bandAlpha = cardSurfaceAlpha.coerceIn(0f, 1f)
        val overlayColor = remember(isDark, bandAlpha) {
            if (isDark) Color.Black.copy(alpha = bandAlpha) else Color.White.copy(alpha = bandAlpha)
        }
        val surfaceColor = remember(backgroundColor, overlayColor) {
            flattenStackedFills(backgroundColor, overlayColor)
        }
        val origin = remember { arrayOf(Offset.Zero) }
        val glassModifier = rememberPanelGlassModifier(
            softGlassSurface = softGlassSurface,
            cornerRadius = cornerRadius,
            origin = { origin[0] },
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp, vertical = 2.dp)
                .onGloballyPositioned { origin[0] = it.positionInWindow() }
                .then(
                    if (glassModifier != null) {
                        Modifier.then(glassModifier).background(surfaceColor, backdropShape)
                    } else {
                        // 无壁纸 / 非 Android：直接铺表面色
                        Modifier.background(surfaceColor, backdropShape)
                    }
                )
        ) {
            SpecialBandBody(
                name = shownName,
                items = items,
                dayRange = dayRange,
                isDark = isDark,
                alphaFactor = alphaFactor,
                cornerRadius = cornerRadius,
            )
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp, vertical = 2.dp)
                .drawBehind {
                    drawPath(
                        path = Path().addContinuousRoundRect(
                            width = size.width, height = size.height,
                            cornerRadius = cornerRadius.dp.toPx(),
                        ),
                        color = backgroundColor,
                    )
                }
        ) {
            SpecialBandBody(
                name = shownName,
                items = items,
                dayRange = dayRange,
                isDark = isDark,
                alphaFactor = alphaFactor,
                cornerRadius = cornerRadius,
            )
        }
    }
}

@Composable
private fun SpecialBandBody(
    name: String,
    items: List<SpecialItem>,
    dayRange: List<Int>,
    isDark: Boolean,
    alphaFactor: Float,
    cornerRadius: Float,
) {
    if (items.isEmpty() || dayRange.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = name,
                style = NexioTheme.textStyles.body2.copy(fontWeight = FontWeight.Medium),
                color = if (isDark) Color.White.copy(alpha = 0.74f) else Color.Black.copy(alpha = 0.74f),
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    // 只画有安排的段；未排安排的星期留空，阅读为「还没排」而不是「条带断了」
    val drawn = remember(items, dayRange) {
        buildSpecialBandSegments(items, dayRange).filter { it.item != null }
    }
    val dayCount = dayRange.size
    val itemShape = remember(cornerRadius) { ContinuousRoundedRectangle((cornerRadius * 0.8f).dp) }
    val itemBackground = if (isDark) {
        Color.White.copy(alpha = (0.06f * alphaFactor).coerceIn(0f, 1f))
    } else {
        Color.Black.copy(alpha = (0.06f * alphaFactor).coerceIn(0f, 1f))
    }
    val itemTextColor = if (isDark) Color.White.copy(alpha = 0.78f) else Color.Black.copy(alpha = 0.74f)

    // 自绘 Layout 取代 BoxWithConstraints：只需按列宽比例摆位
    Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
            drawn.forEach { segment ->
                val item = segment.item
                if (item != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            // 首/尾卡外侧 +2，与内侧相邻间距 4dp 均衡
                            .padding(
                                start = if (segment.startIndex == 0) 4.dp else 2.dp,
                                end = if (segment.endIndex == dayCount - 1) 4.dp else 2.dp,
                                top = 4.dp,
                                bottom = 4.dp,
                            )
                            .clip(itemShape)
                            .background(itemBackground),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = item.name.ifBlank { SchedStr.unnamed() },
                            style = NexioTheme.textStyles.body2.copy(fontWeight = FontWeight.Medium),
                            color = itemTextColor,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val height = if (constraints.hasBoundedHeight) constraints.maxHeight else 0
        val dayWidth = constraints.maxWidth.toFloat() / dayCount
        val placeables = measurables.mapIndexed { index, measurable ->
            val span = drawn[index].endIndex - drawn[index].startIndex + 1
            measurable.measure(Constraints.fixed((dayWidth * span).roundToInt(), height))
        }
        layout(constraints.maxWidth, height) {
            placeables.forEachIndexed { index, placeable ->
                placeable.place((dayWidth * drawn[index].startIndex).roundToInt(), 0)
            }
        }
    }
}

/** 必须叠在课表行之上：空节次层会消费整列点击，下层横带收不到。 */
@Composable
fun SpecialBandClickLayer(
    items: List<SpecialItem>,
    dayRange: List<Int>,
    onItemClick: (SpecialItem) -> Unit,
    onEmptyClick: (Int) -> Unit,
) {
    if (dayRange.isEmpty()) return

    val segments = remember(items, dayRange) { buildSpecialBandSegments(items, dayRange) }
    val filled = remember(segments) { segments.filter { it.item != null } }
    val blankDays = remember(segments) {
        buildList {
            segments.forEach { segment ->
                if (segment.item != null) return@forEach
                for (index in segment.startIndex..segment.endIndex) add(index)
            }
        }
    }
    val dayCount = dayRange.size
    Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
            filled.forEach { segment ->
                val item = segment.item
                if (item != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onItemClick(item) }
                    )
                }
            }
            blankDays.forEach { index ->
                val day = dayRange[index]
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onEmptyClick(day) }
                )
            }
        },
    ) { measurables, constraints ->
        val height = if (constraints.hasBoundedHeight) constraints.maxHeight else 0
        val dayWidth = constraints.maxWidth.toFloat() / dayCount
        val placeables = measurables.mapIndexed { index, measurable ->
            val span = if (index < filled.size) {
                filled[index].endIndex - filled[index].startIndex + 1
            } else {
                1
            }
            measurable.measure(Constraints.fixed((dayWidth * span).roundToInt(), height))
        }
        layout(constraints.maxWidth, height) {
            placeables.forEachIndexed { index, placeable ->
                val startIndex = if (index < filled.size) {
                    filled[index].startIndex
                } else {
                    blankDays[index - filled.size]
                }
                placeable.place((dayWidth * startIndex).roundToInt(), 0)
            }
        }
    }
}

/** 横带里一段连续列；item 为 null 表示这段列还没排安排。 */
internal data class SpecialBandSegment(
    val item: SpecialItem?,
    val startIndex: Int,
    val endIndex: Int,
)

/**
 * 把「列 → 该列实际显示的星期」解析成横带内的连续区段。
 *
 * [columnDays] 是列位置对应的**显示星期**，不是列下标：调休日的列画的是被调星期的课，
 * 子块必须跟着显示星期走。相邻同 id 的列合成一段，不相邻的各自成段。
 */
internal fun buildSpecialBandSegments(
    items: List<SpecialItem>,
    columnDays: List<Int>,
): List<SpecialBandSegment> {
    if (columnDays.isEmpty()) return emptyList()
    val segments = mutableListOf<SpecialBandSegment>()
    columnDays.forEachIndexed { index, day ->
        val item = items.firstOrNull { day in it.startDay..it.endDay }
        val last = segments.lastOrNull()
        if (last != null && last.item?.id == item?.id && last.endIndex == index - 1) {
            segments[segments.lastIndex] = last.copy(endIndex = index)
        } else {
            segments.add(SpecialBandSegment(item, index, index))
        }
    }
    return segments
}
