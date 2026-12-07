package com.haooz.chedule.ui.activities.today

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import com.haooz.chedule.ui.activities.classschedule.MinuteHeight
import com.haooz.chedule.ui.activities.classschedule.nowMinuteOfDay
import com.haooz.chedule.ui.activities.classschedule.rememberTimelinePlacement
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.appearance.AppearanceConfig
import com.haooz.chedule.data.appearance.AppearanceStore
import com.haooz.chedule.data.appearance.scheduleSurfaceAlpha
import com.haooz.chedule.data.appearance.CombinationDefaults
import com.haooz.chedule.data.holiday.HolidayCountdown
import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.CourseTimeResolver
import com.haooz.chedule.data.model.CourseScheduleDateBounds
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.repo.DayScheduleResolver
import com.haooz.chedule.data.util.coursePeriodCompleted
import com.haooz.chedule.data.util.coursePeriodOngoing
import com.haooz.chedule.data.util.lengthOfMonth
import com.haooz.chedule.data.util.localDateTimeAt
import com.haooz.chedule.data.util.millisBetween
import com.haooz.chedule.data.util.nowLocalTime
import com.haooz.chedule.data.util.parseHourMinute
import com.haooz.chedule.data.util.plusDays
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.i18n.ChromeStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.L10n
import com.haooz.chedule.i18n.TodayStr
import com.haooz.chedule.ui.activities.classschedule.ScheduleViewMode
import com.haooz.chedule.ui.activities.classschedule.minuteText
import com.haooz.chedule.ui.activities.classschedule.parseHmMinutes
import com.haooz.chedule.ui.activities.classschedule.sectionAtMinute
import com.haooz.chedule.ui.theme.scheduleAccentColor
import com.haooz.chedule.ui.activities.main.MorePopupMenus
import com.haooz.chedule.ui.activities.main.PageLockedTopBarTheme
import com.haooz.chedule.ui.activities.main.PageMoreMenuState
import com.haooz.chedule.ui.activities.main.PagerJumpNeighbor
import com.haooz.chedule.ui.activities.main.rememberScheduleGlassStyle
import com.haooz.chedule.ui.activities.main.TodayTopBar
import com.haooz.chedule.ui.activities.main.jumpToPageSmoothly
import com.haooz.chedule.ui.screens.CourseExpandRequest
import com.haooz.chedule.ui.screens.CourseExpandOverlay
import com.haooz.chedule.ui.screens.toExpandCourse
import com.haooz.chedule.ui.screens.ExpandAxisMode
import com.haooz.chedule.ui.components.withNoteSaved
import com.haooz.chedule.ui.components.HorizontalPageSwitch
import com.haooz.chedule.ui.components.topBarPageDrag
import com.haooz.chedule.ui.components.LocalNestedHorizontalPagerBounds
import com.haooz.chedule.ui.components.NestedHorizontalPagerBoundsState
import com.haooz.chedule.ui.components.LocalGlassRedrawSignal
import com.haooz.chedule.ui.components.PageSwitchState
import com.haooz.chedule.ui.components.softGlassBackdrop
import com.haooz.chedule.ui.components.tabletNavSamplingSignal
import com.haooz.chedule.ui.components.LocalPageStartPadding
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.LocalSoftGlassSurface
import com.haooz.chedule.ui.components.SoftGlassSurface
import com.haooz.chedule.ui.components.text.LocalTextMotionInstant
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.CourseCardCaptureRegistry
import com.haooz.chedule.ui.utils.CourseCardSource
import com.haooz.chedule.ui.utils.LocalCourseCardCaptures
import com.haooz.chedule.ui.utils.LocalHostNavigation
import com.haooz.chedule.ui.utils.captureCourseCards
import com.haooz.chedule.ui.utils.courseCardCapture
import com.haooz.chedule.ui.utils.courseCardSolidBacking
import com.haooz.chedule.ui.utils.courseCardLayerOrder
import com.haooz.chedule.ui.utils.courseCardRects
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.rememberCourseCardCapture
import com.haooz.chedule.ui.utils.rememberCourseCardCaptures
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.chedule.viewmodel.SettingsViewModel
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.LayerBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberCombinedBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.number
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.numberpicker.NumberPicker
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.overscroll.LocalOverScrollState
import com.haooz.nexioui.overscroll.OverScrollState
import com.haooz.nexioui.overscroll.overScrollVertical
import com.haooz.nexioui.scrolledge.scrollEdge
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic


/**
 * [TodayScreen.todayAssistantCard] 槽位的数据载体（页面算好传给宿主渲染）。
 * 今日助手卡依赖 Android 天气栈（Gson / 定位 / Geocoder），留在 `:androidApp` 的 `TodayAssistant.kt`；
 * 本页只负责打包数据，渲染 lambda 由宿主注入。
 */
class TodayAssistantCardData(
    val courses: List<Course>,
    val tomorrowCourses: List<Course>,
    val sectionTimes: Map<Int, String>,
    val morningSections: Int,
    val afternoonSections: Int,
    val showClassroom: Boolean,
    val showTeacher: Boolean,
    val surfaceOpacity: Float,
    val glassBackdrop: GlassBackdrop? = null,
    val glassStyle: SoftGlassStyle? = null,
)

/**
 * 今日页顶栏的宿主注入数据。
 *
 * 顶栏现在由页面自己组合（与设置页 DocumentPageScaffold 同一套口径），
 * 这里只保留页面算不出来的外部动作与几何参数；日期、是否今天等由页面内部状态直接读。
 */
class TodayPageChrome(
    val forcedDarkTheme: Boolean?,
    /** 共享壁纸采样层；页面会把「壁纸 + 本页内容」组合后给顶栏/菜单采样，避免采到自己 */
    val wallpaperBackdrop: GlassBackdrop? = null,
    /** 「更多」按钮/菜单宿主状态；null 表示不渲染 */
    val moreMenu: PageMoreMenuState? = null,
    /** 外层统一持有的本页内容采样层；null 时页面自建（独立使用 / 预览） */
    val contentBackdrop: LayerBackdrop? = null,
    val onJumpToDate: () -> Unit = {},
    val onEnterCustomize: () -> Unit = {},
    val onCourseManage: () -> Unit = {},
    /** 「更多」里的「切换视图」：切本页自己的呈现方式（与课表页视图互不影响）。 */
    val onViewModeChange: (ScheduleViewMode) -> Unit = {},
    val titleEndPadding: Dp = 0.dp,
    val blurResampleKey: Int = 0,
    val blurSampleTrack: () -> Float = { 0f },
    /** 本页内容采样层的录制指纹/强制重录谓词（与主内容层同源，滚动/动画时同步刷新） */
    val contentRecordKey: Any? = null,
    val contentMustRecord: (() -> Boolean)? = null,
)

/** 今日页列表卡片的圆角。展开形变的缩略图按它裁，才对得上原卡。 */
internal val TodayCardCornerRadius = 20.dp

/**
 * 上方固定卡的手势源：只产出手势，一个像素都不消费。
 *
 * 直接借 [ScrollState] 不行 —— 它在首次测量前把 `maxValue` 当作 `Int.MAX_VALUE`，
 * 会把折叠后剩下的位移悄悄存进自己的 value，等用户反向拖动时先「还债」再展开顶栏。
 * 这里把 `dispatchRawDelta` 恒定返回 0：位移全部经嵌套滚动上抛，卡片自身永不位移。
 */
private val HeaderGestureState: ScrollableState = object : ScrollableState by ScrollState(0) {
    override fun dispatchRawDelta(delta: Float): Float = 0f
}

/**
 * 上方固定卡的「只折叠、不滚动」惯性：卡片没有可滚内容，速度原样交回嵌套滚动，
 * 顶栏的折叠吸附（`SharedScrollBehavior.onPostFling`）照常发生，卡片上不会出现任何惯性位移。
 * 返回 0f = 一个像素都没消费。
 */
private val HeaderFoldOnlyFling = object : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float = 0f
}

/**
 * 时间轴跨天共享的滚动量。
 *
 * 时间轴恒为 00:00–24:00，每天的轴一模一样，所以「翻到明天」应当接着当前时刻往下看。
 * 每页各持一份从 0 起算的滚动状态时，新页要等落位那几帧才到「现在」，看起来就是从 0 点开始。
 *
 * [placed] 记「这一轮已经为时间轴定过位」：落过一次之后，任何一页重建（跳日、跨多页翻）
 * 都读 [value] 复原，不再把用户拽回「现在」。
 */
private class TimelineScrollMemory {
    var placed: Boolean = false
    var value: Int = 0
}

/**
 * 周视图列表跨天共享的滚动位置。
 *
 * 列表没有时间刻度，翻到新的一天从原位接着看仍然比从顶部重来自然；
 * 又没有「落位」这回事，所以不需要 [TimelineScrollMemory.placed] 那样的开关。
 */
private class ListScrollMemory {
    var index: Int = 0
    var offset: Int = 0
}

// 冲突组的竖脊 / 圆点共用同一条 6dp 槽位，中心严格对齐
private val TodayConflictSpineWidth = 3.dp
private val TodayConflictDotSize = 6.dp
// 文字起点距竖脊中心
private val TodayConflictGap = 4.dp
// 圆点中心与组头文字中心对齐：顶部留白 + 行高 16sp/2 - 圆点半径
private val TodayConflictDotTop = 9.dp
// 竖脊从圆点中心往下画，别在圆球上方多露一截
private val TodayConflictSpineTop = TodayConflictDotTop + TodayConflictDotSize / 2f

@Composable
fun BlurCard(
    cornerRadius: Dp = TodayCardCornerRadius,
    surfaceOpacity: Float,
    modifier: Modifier = Modifier,
    transitionRecording: Modifier = Modifier,
    /** 非空时把这张卡注册为逐卡截图源（传课程 id），供展开浮层取自己的完整像素。 */
    captureKey: String? = null,
    /** 本页的绘制序（0 = 最底），浮层还原遮挡关系用；-1 表示不参与。 */
    captureOrder: Int = -1,
    /** 非空时在卡片左内缘画一道实色竖条（日程卡专用） */
    leftBarColor: Color? = null,
    /** 实时采样源。只在采样层外的卡片上传，避免卡片采到自己的 RenderNode。 */
    glassBackdrop: GlassBackdrop? = null,
    glassStyle: SoftGlassStyle? = null,
    content: @Composable () -> Unit
) {
    val softGlass = LocalSoftGlassSurface.current
    val glassRedraw = LocalGlassRedrawSignal.current
    val isDark = isAppDarkTheme()
    val capture = if (captureKey == null) {
        null
    } else {
        rememberCourseCardCapture(captureKey, CourseCardSource.Today, captureOrder)
    }
    val captureModifier = if (capture == null) Modifier else Modifier.courseCardCapture(capture)
    // 竖条画在内容之后，只占左边 3dp，文字已让开
    val shape = remember(cornerRadius) { ContinuousRoundedRectangle(cornerRadius) }
    val barShape = shape
    val barModifier = if (leftBarColor == null) {
        Modifier
    } else {
        // 先按卡片形状裁一层：方头竖条贴边，溢出被圆角吃掉
        Modifier
            .clip(barShape)
            .drawWithContent {
                drawContent()
                drawRect(color = leftBarColor, size = Size(3.dp.toPx(), size.height))
            }
    }

    val density = LocalDensity.current
    val glassOrigin = remember { arrayOf(Offset.Zero) }
    val glassRadiusPx = with(density) { cornerRadius.toPx() }
    val glassModifier: Modifier? = when {
        glassBackdrop != null && glassStyle != null -> {
            Modifier.softGlassBackdrop(
                backdrop = glassBackdrop,
                shape = shape,
                style = glassStyle,
                radiusPx = glassRadiusPx,
                redraw = glassRedraw,
            )
        }
        softGlass != null -> {
            remember(softGlass, glassRadiusPx, density, glassRedraw) {
                softGlass.modifier(
                    density = density,
                    origin = { glassOrigin[0] },
                    radiusPx = glassRadiusPx,
                    redraw = glassRedraw,
                )
            }
        }
        else -> null
    }

    if (glassModifier != null) {
        val flatSurfaceColor = remember(isDark, surfaceOpacity) {
            if (isDark) Color.Black.copy(alpha = surfaceOpacity)
            else Color.White.copy(alpha = surfaceOpacity)
        }
        Box(
            modifier = modifier
                .then(captureModifier)
                .clip(shape)
                // Record inside the source clip so its live subtree cannot replace retained rows.
                .then(transitionRecording)
                .onGloballyPositioned { glassOrigin[0] = it.positionInWindow() }
                .then(glassModifier)
                .background(flatSurfaceColor, shape)
                .then(barModifier)
        ) {
            content()
        }
    } else {
        Card(
            cornerRadius = cornerRadius,
            modifier = modifier.then(captureModifier).then(barModifier),
            insideMargin = PaddingValues(0.dp)
        ) {
            content()
        }
    }
}


@Composable
private fun CourseItemContent(course: Course, sectionTimes: Map<Int, String>, pageDate: LocalDate = todayLocalDate(), showClassroom: Boolean = true, showTeacher: Boolean = true, week: Int = 0) {
    fun getSectionTimeRange(startSection: Int, endSection: Int): String {
        val startTime = sectionTimes[startSection]?.split("-")?.firstOrNull() ?: ""
        val endTime = sectionTimes[endSection]?.split("-")?.lastOrNull() ?: ""
        return if (startTime.isNotEmpty() && endTime.isNotEmpty()) {
            "$startTime - $endTime"
        } else {
            TodayStr.sectionRange(startSection, endSection)
        }
    }

    fun parseTime(timeStr: String): LocalTime? {
        return try {
            parseHourMinute(timeStr)
        } catch (_: Exception) {
            null
        }
    }

    val timeRange = if (course.hasValidCustomTime()) {
        "${course.customStartTime} - ${course.customEndTime}"
    } else {
        getSectionTimeRange(course.startSection, course.endSection)
    }
    val startTimeStr = if (course.hasValidCustomTime()) {
        course.customStartTime ?: ""
    } else {
        sectionTimes[course.startSection]?.split("-")?.firstOrNull() ?: ""
    }
    val endTimeStr = if (course.hasValidCustomTime()) {
        course.customEndTime ?: ""
    } else {
        sectionTimes[course.endSection]?.split("-")?.lastOrNull() ?: ""
    }
    val startTime = parseTime(startTimeStr)
    val endTime = parseTime(endTimeStr)

    val initialStatus = remember(pageDate, startTime, endTime) {
        val today = todayLocalDate()
        when {
            pageDate != today ->
                if (pageDate < today) "已结束" else "未开始"
            startTime == null || endTime == null -> "未知"
            else -> {
                val now = nowLocalTime()
                when {
                    now < startTime -> "未开始"
                    now > endTime -> "已结束"
                    else -> "进行中"
                }
            }
        }
    }
    var courseStatus by remember { mutableStateOf(initialStatus) }

    LaunchedEffect(startTime, endTime, pageDate) {
        val today = todayLocalDate()
        if (pageDate != today) {
            courseStatus = if (pageDate < today) "已结束" else "未开始"
            return@LaunchedEffect
        }
        if (startTime == null || endTime == null) {
            if (courseStatus != "未知") courseStatus = "未知"
            return@LaunchedEffect
        }
        // 睡到下一个状态边界再醒：不要退化成每秒轮询 —— 每行常驻一个 1Hz 协程，一页下来白烧电
        while (true) {
            val now = nowLocalTime()
            val next = when {
                now < startTime -> "未开始"
                now > endTime -> "已结束"
                else -> "进行中"
            }
            if (courseStatus != next) courseStatus = next
            if (next == "已结束") return@LaunchedEffect
            val boundary = if (next == "未开始") startTime else endTime
            delay(millisBetween(now, boundary, allowRollover = true).coerceAtLeast(1_000L).milliseconds)
        }
    }

    val statusText = when (courseStatus) {
        "未开始" -> TodayStr.notStarted()
        "已结束" -> TodayStr.ended()
        // 剩余时间在今日助手展示，这里只标状态
        "进行中" -> TodayStr.inClass()
        else -> ""
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = course.name,
                style = NexioTheme.textStyles.body1.copy(fontSize = 17.sp),
                fontWeight = FontWeight.Medium,
                color = NexioTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = buildString {
                    append(course.timeDisplayTextLocalized())
                    if (showClassroom && course.classroom.isNotEmpty()) append(" | ").append(course.classroom)
                    if (showTeacher && course.teacher.isNotEmpty()) append(" | ").append(course.teacher)
                },
                style = NexioTheme.textStyles.body2.copy(fontSize = 14.sp),
                color = NexioTheme.colorScheme.onSurfaceVariantSummary
                )
            // 备注只在今日页显示：单周备注优先，没有就回退到「所有周」那条
            val note = if (week > 0) course.noteForWeek(week) else course.note
            if (note.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = note,
                    style = NexioTheme.textStyles.body2.copy(fontSize = 13.sp),
                    color = NexioTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = timeRange,
                style = NexioTheme.textStyles.footnote1.copy(fontSize = 15.sp),
                color = NexioTheme.colorScheme.primary,
                textAlign = TextAlign.End,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = statusText,
                style = NexioTheme.textStyles.footnote2.copy(fontSize = 14.sp),
                color = when (courseStatus) {
                    "进行中" -> NexioTheme.colorScheme.primary
                    else -> NexioTheme.colorScheme.onSurfaceVariantActions
                },
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
fun TodayScreen(
    viewModel: CourseViewModel,
    settingsViewModel: SettingsViewModel,
    /** 非空时展开浮层交给宿主绘制（共享背景模糊）；null 时本页自建浮层供独立使用。 */
    onCourseExpand: ((
        courses: List<Course>, anchor: Rect, week: Int, sourceLayerOrder: List<String>
    ) -> Unit)? = null,
    /** 点日程卡：与课程同一套展开浮层；null 时本页自建浮层 */
    onAgendaExpand: ((item: AgendaItem, anchor: Rect, week: Int) -> Unit)? = null,
    expandedCourseIds: Set<String> = emptySet(),
    /** 翻日位置来源。 */
    pageState: PageSwitchState,
    /** 主 tab 的翻页状态；顶栏横滑驱动它。null（平板 / 班次）时顶栏横向不接管。 */
    mainTabSwipe: PageSwitchState? = null,
    /** 顶栏横滑松手后的落点页。 */
    onMainTabSwipeEnd: (Int) -> Unit = {},
    /** 沉浸模式：底栏收起，「更多」菜单末尾补设置入口。 */
    immersive: Boolean = false,
    onOpenSettings: () -> Unit = {},
    /** 长距跳日的借位页：让相邻页临时显示目标日期（见 PagerJumpNeighbor） */
    jumpNeighbor: PagerJumpNeighbor? = null,
    navBarStyle: String = "standard",
    onScrollYChanged: (Int) -> Unit = {},
    onListScrollInProgress: (Boolean) -> Unit = {},
    settingsScrollBehavior: SharedScrollBehavior? = null,
    onSelectedDayChanged: (Int) -> Unit = {},
    onSelectedDateChanged: (Boolean) -> Unit = {},
    scrollToTodayTrigger: Int = 0,
    jumpToDateTrigger: Int = 0,
    onJumpToDateProcessed: () -> Unit = {},
    /**
     * 课表外观快照：宿主传响应式的 `displayAppearance`，独立使用时回退到存储快照。
     * 今日页时间轴卡片复用课表页 `CourseCard`，必须读同一份配置才会跟着设置变。
     */
    appearance: AppearanceConfig? = null,
    /** 有壁纸时白/黑底不透明度（卡片不透明度） */
    cardSurfaceAlpha: Float = 0.34f,
    /** 柔光玻璃采样源（主内容层算一次，课表 / 今日共用；null = 无玻璃，卡片退回实色） */
    softGlassSurface: SoftGlassSurface? = null,
    /** 主 tab pager 的位置信号：切今日/课表时内容整体平移，必须让玻璃重绘 */
    tabRedraw: () -> Unit = {},
    /** 跳转日期弹窗的可见性上报：宿主据此准备「含底栏」的采样层，弹窗才采得到底栏 */
    onDatePickerShowChanged: (Boolean) -> Unit = {},
    // true：壁纸由主 pager 后共享层绘制，本页透明叠上，切 tab 时不随页平移
    useSharedWallpaper: Boolean = false,
    liquidGlassBackdrop: GlassBackdrop? = null,
    showClassroom: Boolean = true,
    showTeacher: Boolean = true,
    /** 主界面 resume/节假日版本变化时递增，强制今日页重读 HolidayManager */
    holidayDataTick: Int = 0,
    /** 今日助手卡（天气+智能提示）槽位：Android 宿主注入 TodayAssistantCard；null 不渲染 */
    todayAssistantCard: (@Composable (TodayAssistantCardData) -> Unit)? = null,
    /** 本页实际呈现方式：由宿主按「今日页视图」设置解析好（可独立于课表页） */
    scheduleViewMode: ScheduleViewMode = ScheduleViewMode.WEEK,
    /**
     * 越界状态：主界面注入同一实例，顶栏（Scaffold topBar 槽）与内容才读得到同一份越界量。
     * 独立使用时默认自建一份。
     */
    overScrollState: OverScrollState = remember { OverScrollState() },
    /** 顶栏宿主数据；null 时本页不画顶栏（独立使用 / 预览） */
    chrome: TodayPageChrome? = null,
    /** 逐卡截图注册表：宿主传入共享实例，独立使用时自建。 */
    courseCardCaptures: CourseCardCaptureRegistry? = null,
) {
    val todayIsDark = isAppDarkTheme()
    val captureRegistry = courseCardCaptures ?: rememberCourseCardCaptures()
    // 当前页的列表状态：draw 期直接读，滚动时同步失效；不要用异步 tick（会晚一帧、看起来在跳）
    val currentListState = remember { mutableStateOf<LazyListState?>(null) }
    // 时间轴模式下滚动发生在时间轴自己的 ScrollState 上，玻璃采样信号也要认它
    val currentTimelineScroll = remember { mutableStateOf<ScrollState?>(null) }
    val baseGlassSignal: () -> Unit = remember(pageState, overScrollState, tabRedraw, settingsScrollBehavior) {
        {
            currentListState.value?.firstVisibleItemIndex
            currentListState.value?.firstVisibleItemScrollOffset
            currentTimelineScroll.value?.value
            currentTimelineScroll.value?.isScrollInProgress
            // 标题折叠不走 LazyListState：heightOffset 与 edge.scrolledPx 才是这一段的位移来源
            settingsScrollBehavior?.state?.heightOffset
            settingsScrollBehavior?.edge?.scrolledPx
            // 回弹是图层平移，列表状态不动；不读它玻璃会停在回弹前那一帧
            settingsScrollBehavior?.edge?.overScrollPx
            settingsScrollBehavior?.currentHeightPx
            pageState.offsetFraction
            overScrollState.offset
            // nav 几何一变，整页内容横移，卡片玻璃要重新采样（唯一来源见该函数）
            tabletNavSamplingSignal()
            tabRedraw()
        }
    }
    val courses by viewModel.courses.collectAsState()
    val agendaItems by viewModel.agendaItems.collectAsState()
    val classStartTime by viewModel.classStartTime.collectAsState()
    val totalWeeks by viewModel.totalWeeks.collectAsState()
    val dataVersion by viewModel.dataVersion.collectAsState()
    val sectionTimes by settingsViewModel.sectionTimes.collectAsState()
    val morningSections by settingsViewModel.morningSections.collectAsState()
    val afternoonSections by settingsViewModel.afternoonSections.collectAsState()
    val eveningSections by settingsViewModel.eveningSections.collectAsState()
    val smartWeekend by settingsViewModel.smartWeekend.collectAsState()
    val holidayDataRevision by HolidayManager.dataRevision.collectAsState()

    // 时间轴卡片复用课表页 CourseCard，外观必须读宿主给的响应式快照。
    // 原来直接读 AppearanceStore 的静态缓存：设置页改完不会触发本页重组，参数看着「不响应」。
    val effectiveAppearance = appearance ?: AppearanceStore.cachedConfig
    val isTablet = navBarStyle == "rail"
    // 与课表页 CourseCard 的圆角算法一致（平板 ×1.3）：展开形变起点才对得上卡面。
    val timelineCardCornerRadiusDp =
        (effectiveAppearance.cardCornerRadius * if (isTablet) 1.3f else 1f).dp

    // 当日/次日课表解析用（原提醒侧解析内部 new 的就是 CourseRepository()，
    // 而 CourseRepository() 返回单例，语义等价）
    val resolveRepository = remember { CourseRepository() }

    val MAX_DATE_OFFSET = 1000
    var currentLocalDateTime by remember {
        mutableStateOf(localDateTimeAt(Clock.System.now().toEpochMilliseconds()))
    }
    val currentLocalDate = currentLocalDateTime.date
    val nextDayReminder by settingsViewModel.nextDayReminder.collectAsState()
    val nextDayReminderHour by settingsViewModel.nextDayReminderHour.collectAsState()
    val nextDayReminderMinute by settingsViewModel.nextDayReminderMinute.collectAsState()
    // 开启次日提醒后，到达提醒时间到零点前自动翻页到明天，与小组件的次日切换口径一致。
    val earlyShowThresholdMinutes =
        (nextDayReminderHour * 60 + nextDayReminderMinute).coerceIn(0, 24 * 60 - 1)
    val earlyShowActive = nextDayReminder && earlyShowThresholdMinutes > 0 &&
        currentLocalDateTime.hour * 60 + currentLocalDateTime.minute >= earlyShowThresholdMinutes
    val initialDaysOffset = pageState.currentPage - MAX_DATE_OFFSET
    val initialDate = currentLocalDate.plusDays(initialDaysOffset.toLong())
    var selectedDate by remember { mutableStateOf(initialDate) }
    var isToday by remember { mutableStateOf(initialDaysOffset == 0) }
    val scope = rememberCoroutineScope()
    var pendingDatePage by remember { mutableIntStateOf(-1) }
    var showDatePicker by remember { mutableStateOf(false) }
    LaunchedEffect(showDatePicker) { onDatePickerShowChanged(showDatePicker) }
    // 页面被销毁时（切排班模式等）要把上报复位，否则宿主的底栏采样层会一直挂着
    DisposableEffect(Unit) { onDispose { onDatePickerShowChanged(false) } }
    var expandedCardRequest by remember { mutableStateOf<CourseExpandRequest?>(null) }
    var ownExpandedIds by remember { mutableStateOf(emptySet<String>()) }
    val expandGeneration = remember { intArrayOf(0) }
    // 今日页展开始终单卡：一整天摊在眼前，点哪张展开哪张（摊开一摞是课表页的事）
    val expandTodayCourse: (Course, Rect, Int) -> Unit = { course, anchor, week ->
        val cards = listOf(course)
        val ids = listOf(course.id)
        if (onCourseExpand != null) {
            onCourseExpand(cards, anchor, week, ids)
        } else {
            val generation = ++expandGeneration[0]
            scope.launch {
                val shots = captureCourseCards(
                    captureRegistry, ids, anchor, preferredSource = CourseCardSource.Today,
                )
                if (generation != expandGeneration[0]) return@launch
                val sourceAnchors = courseCardRects(
                    captureRegistry, ids, anchor, preferredSource = CourseCardSource.Today,
                )
                ownExpandedIds = sourceAnchors.keys
                expandedCardRequest = CourseExpandRequest(
                    courses = cards,
                    anchor = anchor,
                    viewingWeek = week,
                    sourceAnchors = sourceAnchors,
                    cardShots = shots,
                    sourceLayerOrder = courseCardLayerOrder(
                        captureRegistry, ids, anchor, CourseCardSource.Today, ids,
                    ),
                    sourceCornerRadius = if (scheduleViewMode == ScheduleViewMode.TIMELINE) {
                        timelineCardCornerRadiusDp
                    } else {
                        TodayCardCornerRadius
                    },
                    // 展开态时间轴跟随来源视图
                    axisMode = if (scheduleViewMode == ScheduleViewMode.TIMELINE) {
                        ExpandAxisMode.TIMELINE
                    } else {
                        ExpandAxisMode.SECTION
                    },
                    // 展开窄卡排版跟随原卡片的外观设置
                    cardContentAlignment = effectiveAppearance.cardContentAlignment,
                    agendas = agendaItems.filter { it.id in ids }.associateBy { it.id },
                )
            }
        }
    }
    val expandTodayAgenda: (AgendaItem, Rect, Int) -> Unit = { item, anchor, week ->
        // 与课程同一条链路，单卡口径也一样
        val card = item.toExpandCourse(week)
        val cards = listOf(card)
        val ids = listOf(card.id)
        if (onCourseExpand != null) {
            onCourseExpand(cards, anchor, week, ids)
        } else {
            val generation = ++expandGeneration[0]
            scope.launch {
                val shots = captureCourseCards(
                    captureRegistry, ids, anchor, preferredSource = CourseCardSource.Today,
                )
                if (generation != expandGeneration[0]) return@launch
                val sourceAnchors = courseCardRects(
                    captureRegistry, ids, anchor, preferredSource = CourseCardSource.Today,
                )
                ownExpandedIds = sourceAnchors.keys
                expandedCardRequest = CourseExpandRequest(
                    courses = cards,
                    anchor = anchor,
                    viewingWeek = week,
                    sourceAnchors = sourceAnchors,
                    cardShots = shots,
                    sourceLayerOrder = courseCardLayerOrder(
                        captureRegistry, ids, anchor, CourseCardSource.Today, ids,
                    ),
                    sourceCornerRadius = if (scheduleViewMode == ScheduleViewMode.TIMELINE) {
                        timelineCardCornerRadiusDp
                    } else {
                        TodayCardCornerRadius
                    },
                    axisMode = ExpandAxisMode.TIMELINE,
                    cardContentAlignment = effectiveAppearance.cardContentAlignment,
                    agendas = agendaItems.filter { it.id in ids }.associateBy { it.id },
                )
            }
        }
    }
    // 形变期间藏掉源卡：宿主用宿主上报的 id，自建浮层用自己测量到的那批 id
    val expandedSourceId = (if (onCourseExpand == null) ownExpandedIds else expandedCourseIds).firstOrNull()
    LaunchedEffect(pageState.currentPage) {
        expandGeneration[0]++
        ownExpandedIds = emptySet()
        expandedCardRequest = null
    }
    var datePickerYear by remember { mutableIntStateOf(todayLocalDate().year) }
    var datePickerMonth by remember { mutableIntStateOf(todayLocalDate().month.number - 1) }
    var datePickerDay by remember { mutableIntStateOf(todayLocalDate().day) }

    LaunchedEffect(scrollToTodayTrigger) {
        if (scrollToTodayTrigger > 0 && pageState.currentPage != MAX_DATE_OFFSET) {
            // 相邻一天直接滑；跨多天借位后也只滑一页，全程连续
            pendingDatePage = MAX_DATE_OFFSET
            try {
                pageState.jumpToPageSmoothly(MAX_DATE_OFFSET, jumpNeighbor)
            } finally {
                // 落点不是目标（被打断）就立刻撤掉覆盖，别让标题卡在今天
                if (pageState.currentPage != MAX_DATE_OFFSET) pendingDatePage = -1
            }
        }
    }

    LaunchedEffect(jumpToDateTrigger) {
        if (jumpToDateTrigger > 0) {
            val now = todayLocalDate()
            datePickerYear = now.year
            datePickerMonth = now.month.number - 1
            datePickerDay = now.day
            showDatePicker = true
            onJumpToDateProcessed()
        }
    }

    // 落页后撤掉「立刻切日期」的覆盖
    LaunchedEffect(pageState.currentPage, pendingDatePage) {
        if (pendingDatePage >= 0 && pageState.currentPage == pendingDatePage) {
            pendingDatePage = -1
        }
    }

    // 跟手换日期：过半页就换（settledPage 要等 fling 停稳，翻起来标题会看着卡住）。
    // 程序化跳日期间由 [pendingDatePage] 提前钉住目标，借位也不会闪到中间那天。
    LaunchedEffect(pageState.currentPage, pendingDatePage, holidayDataTick) {
        var lastReportedDate: LocalDate? = null
        while (true) {
            val sampledAtMillis = Clock.System.now().toEpochMilliseconds()
            val sampledNow = localDateTimeAt(sampledAtMillis)
            val today = sampledNow.date
            currentLocalDateTime = sampledNow
            // 程序化跳日期间用目标页，点「今」的那一帧日期就切过去
            val anchorPage =
                if (pendingDatePage >= 0) pendingDatePage else pageState.currentPage
            val daysOffset = anchorPage - MAX_DATE_OFFSET
            val newDate = today.plusDays(daysOffset.toLong())
            if (newDate != lastReportedDate) {
                val dateChanged = newDate != selectedDate
                val nowToday = daysOffset == 0
                val shouldReportSelectedDate =
                    dateChanged || isToday != nowToday || lastReportedDate == null
                if (dateChanged) selectedDate = newDate
                if (shouldReportSelectedDate) {
                    isToday = nowToday
                    onSelectedDateChanged(nowToday)
                }
                onSelectedDayChanged(newDate.dayOfWeek.isoDayNumber)
                lastReportedDate = newDate
            }

            delay(HolidayCountdown.millisUntilNextMinute(sampledAtMillis).milliseconds)
        }
    }

    // 到达次日提醒时间后直接翻页到明天，「返回今日」按钮随之出现。
    LaunchedEffect(earlyShowActive) {
        if (earlyShowActive && pageState.currentPage == MAX_DATE_OFFSET) {
            pageState.jumpToPageSmoothly(MAX_DATE_OFFSET + 1, jumpNeighbor)
        }
    }

    // 跨过零点后所有未来页的日期都会顺延：页码回退一页，保持用户正在看的日期不变。
    var observedDate by remember { mutableStateOf(currentLocalDate) }
    LaunchedEffect(currentLocalDate) {
        if (currentLocalDate != observedDate) {
            observedDate = currentLocalDate
            if (pageState.currentPage > MAX_DATE_OFFSET) {
                pageState.snapTo(pageState.currentPage - 1)
            }
        }
    }

    val hapticFeedback = LocalHapticFeedback.current
    val surfaceDark = isAppDarkTheme()
    val p = AppMaterialSettings.cardSurfaceAlpha(cardSurfaceAlpha)
        .let { if (surfaceDark) it * CombinationDefaults.DARK_SURFACE_ALPHA_FACTOR else it }
        .coerceIn(0f, 1f)
    val courseCardOpacity = p
    val highlightCardOpacity = (p + CombinationDefaults.HIGHLIGHT_SURFACE_ALPHA_BONUS)
        .coerceIn(0f, 1f)

    val nativeChromeInset = LocalHostNavigation.current
        ?.takeIf { it.showsNativeTabBar && !isTablet }
        ?.bottomBarInset?.toFloat()?.dp
    val tabletHorizontalPadding = if (isTablet) 24.dp else 16.dp

    // 内容层只录「卡片脚下的内容」：固定格言卡和课程卡都在层外，分别从各自的兄弟层采样。
    val contentBackdrop = chrome?.contentBackdrop ?: rememberLayerBackdrop()
    val glassLayersEnabled =
        !com.haooz.chedule.ui.utils.AppMaterialSettings.isNoneTier() && chrome != null
    val wallpaperBackdrop = chrome?.wallpaperBackdrop
    val chromeBackdrop: GlassBackdrop = if (wallpaperBackdrop != null) {
        rememberCombinedBackdrop(wallpaperBackdrop, contentBackdrop)
    } else {
        contentBackdrop
    }
    // 没有壁纸时，采样层必须自己带上页面底色，否则玻璃采到的是透明空内容。
    val pageSamplingBaseColorModifier =
        if (wallpaperBackdrop == null && !useSharedWallpaper) {
            Modifier.background(NexioTheme.colorScheme.surface)
        } else {
            Modifier
        }
    val glassStyle = rememberScheduleGlassStyle(effectiveAppearance)
    val headerGlassBackdrop: GlassBackdrop? = if (glassLayersEnabled) chromeBackdrop else null
    val headerGlassStyle: SoftGlassStyle? = if (glassLayersEnabled) glassStyle else null

    // 时间轴刻度单独一层：课程卡是它的兄弟节点，采样时不会把自身 RenderNode 录进去。
    val timelineGridBackdrop = rememberLayerBackdrop()
    val timelineGlassBackdrop: GlassBackdrop? = if (glassLayersEnabled) {
        if (wallpaperBackdrop != null) {
            rememberCombinedBackdrop(wallpaperBackdrop, timelineGridBackdrop)
        } else {
            timelineGridBackdrop
        }
    } else {
        null
    }

    // 时间轴卡片走课表页那张 CourseCard：外观参数与课表页一一对应，字号额外 ×1.2。
    val timelineCardStyle = TodayTimelineStyle(
        isDark = todayIsDark,
        isTablet = isTablet,
        cornerRadius = effectiveAppearance.cardCornerRadius,
        showClassroom = showClassroom,
        showTeacher = showTeacher,
        softGlassSurface = softGlassSurface,
        glassBackdrop = timelineGlassBackdrop,
        glassStyle = if (glassLayersEnabled) glassStyle else null,
        gridBackdrop = timelineGridBackdrop,
        cardAlpha = effectiveAppearance.cardAlpha,
        cardSurfaceAlpha = AppMaterialSettings.cardSurfaceAlpha(
            effectiveAppearance.scheduleSurfaceAlpha(todayIsDark)
        ),
        solidBackingColor = courseCardSolidBacking(
            isDark = todayIsDark,
            hasWallpaper = useSharedWallpaper || chrome?.wallpaperBackdrop != null,
        ),
        cardContentAlignment = effectiveAppearance.cardContentAlignment,
        cardTextColor = effectiveAppearance.cardTextColor,
        cardTextScale = effectiveAppearance.cardTextScale * 1.2f,
    )
    val moreSlotTopPx = remember { mutableFloatStateOf(0f) }
    val moreMaterialAlpha = remember { mutableFloatStateOf(0f) }
    val pageRootCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val nestedPagerBounds = remember { NestedHorizontalPagerBoundsState() }
    // 这层只为「更多」菜单服务：菜单收起且展开动画归零就摘掉，不让顶栏每帧白录一层
    val topBarLayerWanted by remember(chrome?.moreMenu) {
        derivedStateOf {
            val menu = chrome?.moreMenu
            menu != null && (menu.show || menu.fraction.value > 0f)
        }
    }
    // 顶栏与固定卡各录一层：菜单采「壁纸 + 本页滚动内容 + 顶栏 + 格言/助手卡」。
    // 固定卡不在 contentBackdrop 里，必须单独补进菜单采样源，菜单才采得到它们。
    val topBarBackdrop = rememberLayerBackdrop()
    val headerBackdrop = rememberLayerBackdrop()
    val menuBackdrop = if (wallpaperBackdrop != null) {
        rememberCombinedBackdrop(
            wallpaperBackdrop,
            contentBackdrop,
            topBarBackdrop,
            headerBackdrop,
        )
    } else {
        rememberCombinedBackdrop(contentBackdrop, topBarBackdrop, headerBackdrop)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { pageRootCoords[0] = it }
    ) {
    Box(Modifier.fillMaxSize()) {
    CompositionLocalProvider(
        LocalSoftGlassSurface provides softGlassSurface,
        LocalOverScrollState provides overScrollState,
        LocalGlassRedrawSignal provides baseGlassSignal,
        LocalCourseCardCaptures provides captureRegistry,
        LocalNestedHorizontalPagerBounds provides nestedPagerBounds,
    ) {
    Scaffold(
        topBar = {},
        // 共享壁纸时本页必须透明，否则会盖住主 pager 后面的壁纸层
        containerColor = if (useSharedWallpaper) {
            Color.Transparent
        } else {
            NexioTheme.colorScheme.surface
        }
    ) { paddingValues ->
        // 跨天共享的纵向滚动量。今日页的时间轴恒为 00:00–24:00，每天的轴长得一模一样，
        // 所以「翻到明天」应当接着当前时刻看；每页各持一份滚动状态的话，新页会从 0 起算，
        // 落位那几帧就露在 00:00 上。这两个对象活在 pager 之外，页面重建也读得到。
        val timelineScrollMemory = remember { TimelineScrollMemory() }
        val listScrollMemory = remember { ListScrollMemory() }
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            HorizontalPageSwitch(
                state = pageState,
                // 页数：MAX_DATE_OFFSET 前后各 1000 天
                pageCount = MAX_DATE_OFFSET * 2,
                // 预组合一页
                // 现组一整页（resolveDaySchedule + 假期/调休查询 + 卡片）会把那一帧顶爆。
                beyondPageCount = 1,
                // 横向翻日由 draggable 接管，纵向归页内 LazyColumn
                modifier = Modifier.fillMaxSize(),
            ) { physicalPage ->
                // 借位页：长距跳日期间这一页按目标日期出内容，于是跨 N 天也只是一页连续位移
                val page = jumpNeighbor?.resolve(physicalPage) ?: physicalPage
                // 借位页是「同一页换数据」，整屏文字直接换，不播交叉模糊
                CompositionLocalProvider(
                    LocalTextMotionInstant provides (jumpNeighbor?.isBorrowed(physicalPage) == true)
                ) {
                // 只有当前页接管材质判据：HorizontalPageSwitch 会预组合邻页，
                // 邻页停在顶部、位置恒为 0，不能让它抢走「内容已滚到顶栏下面」这个结论。
                val pageEdge =
                    if (page == pageState.currentPage) settingsScrollBehavior?.edge else null
                val isActivePage = page == pageState.currentPage
                // 只有当前页录内容层；固定卡片在层外，采样这层时不会成环。
                val pageContentBackdropModifier =
                    if (isActivePage && chrome != null && glassLayersEnabled) {
                        Modifier.layerBackdrop(
                            backdrop = contentBackdrop,
                            recordKey = chrome.contentRecordKey,
                            mustRecord = chrome.contentMustRecord,
                        )
                    } else {
                        Modifier
                    }
                // 菜单采样层同样只能由当前页挂：邻页也挂同一个 backdrop 会让它的
                // layerCoordinates / graphicsLayer 被最后一页抢走，菜单采不到当前固定卡。
                val pageHeaderLayerModifier =
                    if (isActivePage && glassLayersEnabled) {
                        Modifier.layerBackdrop(headerBackdrop)
                    } else {
                        Modifier
                    }
                val pageListState = remember(page) {
                    LazyListState(
                        firstVisibleItemIndex = listScrollMemory.index,
                        firstVisibleItemScrollOffset = listScrollMemory.offset,
                    )
                }
                // 时间轴模式下时间轴自己的滚动状态：上方几块固定，只有它滚。
                // 初值取共享量：重建出来的页（跳日、跨多页翻）直接落在原位置。
                val pageTimelineScroll = remember(page) {
                    ScrollState(timelineScrollMemory.value)
                }
                // 上方固定卡的手势源：只产出手势、不消费位移（见文件顶部的 HeaderGestureState）。
                // 拖动卡片只会折叠/展开顶栏，绝不会带动时间轴。
                SideEffect { currentListState.value = pageListState }
                SideEffect { currentTimelineScroll.value = pageTimelineScroll }
                // 只把当前页的滚动状态报给 Activity（顶栏折叠 / 液态玻璃重录），
                // 顺手把位置记进跨天共享量：翻到别的天接着这一处看。
                LaunchedEffect(pageListState, page) {
                    snapshotFlow {
                        Triple(
                            page,
                            pageListState.isScrollInProgress,
                            pageListState.firstVisibleItemScrollOffset
                        )
                    }.collect { (p, scrolling, offset) ->
                        if (p == pageState.currentPage) {
                            onListScrollInProgress(scrolling)
                            // 停滑时上报最后一帧 offset
                            onScrollYChanged(offset)
                            // 只在真正滚动时记：静止的发射也带着「从共享量复制来的」旧值，
                            // 写回去会把另一页刚存下的位置盖掉
                            if (scrolling) {
                                listScrollMemory.index = pageListState.firstVisibleItemIndex
                                listScrollMemory.offset = offset
                            }
                        }
                    }
                }
                // 预组合的邻页建得比当前页早，它读到的共享量可能已经过时；
                // 翻到这一页时把位置对齐过去（首帧就是原位，不用等落位）。
                LaunchedEffect(page, isActivePage) {
                    if (!isActivePage) return@LaunchedEffect
                    val drifted = listScrollMemory.index != pageListState.firstVisibleItemIndex ||
                        listScrollMemory.offset != pageListState.firstVisibleItemScrollOffset
                    if (drifted) {
                        pageListState.scrollToItem(
                            listScrollMemory.index,
                            listScrollMemory.offset,
                        )
                    }
                }
                // 时间轴模式同理：滚动发生在时间轴自己身上，顶栏材质 / 玻璃重录照样要跟着它
                LaunchedEffect(pageTimelineScroll, page) {
                    snapshotFlow {
                        Triple(
                            page,
                            pageTimelineScroll.isScrollInProgress,
                            pageTimelineScroll.value
                        )
                    }.collect { (p, scrolling, offset) ->
                        if (p == pageState.currentPage) {
                            onListScrollInProgress(scrolling)
                            onScrollYChanged(offset)
                            // 落位后的位置与用户滚动都记这里。没落位之前的 0 不记 ——
                            // 那是「还没就位」，不是用户的选择。
                            if (timelineScrollMemory.placed) {
                                timelineScrollMemory.value = offset
                            }
                        }
                    }
                }
                // 与列表同理：落到这一页时把时间轴对到共享位置
                LaunchedEffect(page, isActivePage) {
                    if (!isActivePage || !timelineScrollMemory.placed) return@LaunchedEffect
                    if (pageTimelineScroll.value != timelineScrollMemory.value) {
                        pageTimelineScroll.scrollTo(timelineScrollMemory.value)
                    }
                }
                val pageDate = currentLocalDate.plusDays((page - MAX_DATE_OFFSET).toLong())
                val isPageToday = pageDate == currentLocalDate
                val countdownNow = currentLocalDateTime
                // Minute ticks and the resume tick both reread in-app holiday changes.
                // key 用日期而不是整个 LocalDateTime：分钟 tick 不该每分钟重读一次 SP
                val holidayVersion = remember(
                    dataVersion,
                    classStartTime,
                    holidayDataTick,
                    holidayDataRevision,
                    countdownNow.date,
                ) {
                    HolidayManager.getVersion()
                }
                // 与提醒/小部件同口径：假日前移除命中课程，末日仅保留命中课程，调休按映射查课
                val pageResolution = remember(
                    pageDate,
                    courses,
                    dataVersion,
                    holidayVersion,
                    classStartTime,
                    totalWeeks,
                    sectionTimes,
                    morningSections,
                    afternoonSections,
                    eveningSections,
                ) {
                    DayScheduleResolver.resolveDaySchedule(
                        date = pageDate,
                        repository = resolveRepository,
                    )
                }
                val displayWeek = pageResolution.displayWeek
                val pageCourses = remember(pageResolution, smartWeekend, dataVersion) {
                    val dayRange =
                        (1..5).toList() + settingsViewModel.getWeekendDaysForWeek(displayWeek)
                            .filter { it in 6..7 }
                    // 节假日仅在未启用末日课程例外时清空；调休补班允许覆盖智能周末隐藏
                    when {
                        pageResolution.isHolidayDate &&
                            !pageResolution.isHolidayEndCourseExclusionActive -> emptyList()
                        pageResolution.isWorkSwap || pageResolution.displayDayOfWeek in dayRange ->
                            pageResolution.courses
                        else -> emptyList()
                    }
                }
                    // 分组结果按课程 / 节次表缓存：别退化成每次重组重建 map + 三次过滤
                // 当天日程：按日期精确匹配。它不参与「有没有课」的判定，但自己就能撑起一条时间轴
                val pageAgenda = remember(agendaItems, pageDate) {
                    val key = pageDate.toString()
                    agendaItems.filter { it.date == key }
                }
                // 周视图里日程就是「自定义时间的课」：合成 Course（沿用日程 id，浮层据此认回
                // 日程语义）后按开始时刻插进当天序列，顺序即时间轴顺序，不再单开日程分区。
                val agendaById = remember(pageAgenda) { pageAgenda.associateBy { it.id } }
                val listCards = remember(pageCourses, pageAgenda, displayWeek, sectionTimes) {
                    (pageCourses + pageAgenda.map { agenda ->
                        // 列表卡要显示备注；这份 copy 只用于列表渲染，不会流回浮层
                        agenda.toExpandCourse(displayWeek).copy(note = agenda.note)
                    })
                        .sortedWith(
                            compareBy<Course> {
                                CourseTimeResolver.minuteRange(it, sectionTimes)?.first
                                    ?: Int.MAX_VALUE
                            }.thenBy {
                                CourseTimeResolver.minuteRange(it, sectionTimes)?.second
                                    ?: Int.MAX_VALUE
                            }.thenBy { it.id }
                        )
                }
                val coursePeriods = remember(listCards, sectionTimes, morningSections, afternoonSections) {
                    listCards.associateWith {
                        it.periodIndex(sectionTimes, morningSections, afternoonSections)
                    }
                }
                val morningCourses = remember(listCards, coursePeriods) {
                    listCards.filter { coursePeriods[it] == Course.PERIOD_MORNING }
                }
                val afternoonCourses = remember(listCards, coursePeriods) {
                    listCards.filter { coursePeriods[it] == Course.PERIOD_AFTERNOON }
                }
                val eveningCourses = remember(listCards, coursePeriods) {
                    listCards.filter { coursePeriods[it] == Course.PERIOD_EVENING }
                }
                // 点列表里的卡：日程走日程展开（详情卡带日期徽标与竖条），普通课照旧
                val openListCard: (Course, Rect, Int) -> Unit = { card, anchor, week ->
                    val item = agendaById[card.id]
                    if (item != null) expandTodayAgenda(item, anchor, week)
                    else expandTodayCourse(card, anchor, week)
                }
                // 冲突按全天一起判定；上午 / 下午 / 晚上只决定展示顺序，不参与判定
                val todayConflicts = remember(pageCourses, sectionTimes) {
                    buildTodayConflictInfo(pageCourses, sectionTimes)
                }

                val holidayCountdownSnapshot = remember(
                    isPageToday,
                    countdownNow.date,
                    holidayVersion,
                    dataVersion,
                    classStartTime,
                    sectionTimes,
                    morningSections,
                    afternoonSections,
                    eveningSections,
                    courses,
                    smartWeekend,
                    totalWeeks,
                ) {
                    if (!isPageToday) {
                        null
                    } else {
                        val registeredEntriesByYear = HolidayManager.loadAllByYear()
                        val holidayPeriods = HolidayCountdown.holidayPeriodsFromStoredEntries(
                            registeredEntriesByYear
                        )
                        val regularCourseDays = courses.asSequence()
                            .map { it.dayOfWeek }
                            .filter { it in 1..7 }
                            .toSet()
                        val repository = CourseRepository()
                        val courseDateBoundsResult = runCatching {
                            val semesterStartDate = LocalDate.parse(
                                repository.getClassStartTime().replace('/', '-')
                            )
                            CourseScheduleDateBounds.calculate(
                                today = countdownNow.date,
                                semesterStartDate = semesterStartDate,
                                currentWeek = repository.getLiveTeachingWeek(countdownNow.date),
                                totalWeeks = totalWeeks,
                                lastWeekWithCourses = repository.getLastWeekWithCourses(),
                                courses = courses,
                                workSwapEntries = registeredEntriesByYear.values.asSequence()
                                    .flatten()
                                    .filter { it.type == HolidayManager.TYPE_WORKSWAP }
                                    .toList(),
                                teachingWeekReorganizations = repository.getTeachingWeekReorganizations(),
                            )
                        }

                        HolidayCountdown.createSnapshotWithCourseBoundsResult(
                            today = countdownNow.date,
                            holidays = holidayPeriods,
                            courseDateBounds = courseDateBoundsResult,
                            lastClassEndAt = { date ->
                                val entriesForDate = HolidayManager.entriesForDate(
                                    registeredEntriesByYear,
                                    date,
                                )
                                val hasPotentialCourse = date.dayOfWeek.isoDayNumber in regularCourseDays ||
                                    entriesForDate.any { entry ->
                                        entry.type == HolidayManager.TYPE_WORKSWAP &&
                                            entry.matches(date.toString()) &&
                                            // 跟随的是绝对日期，按当前课表换算出星期（换课表自动变）
                                            repository.resolveWorkSwapFollow(entry)?.weekday
                                                ?.let { it in regularCourseDays } == true
                                    }
                                if (!hasPotentialCourse) {
                                    null
                                } else {
                                    val resolution = DayScheduleResolver
                                        .resolveDaySchedule(
                                            date,
                                            repository,
                                            registeredEntriesByYear,
                                        )
                                    val dayRange = (1..5).toSet() +
                                        settingsViewModel.getWeekendDaysForWeek(resolution.displayWeek)
                                            .filter { it in 6..7 }
                                    val effectiveCourses = when {
                                        resolution.isHolidayDate &&
                                            !resolution.isHolidayEndCourseExclusionActive -> emptyList()
                                        resolution.isWorkSwap || resolution.displayDayOfWeek in dayRange ->
                                            resolution.courses
                                        else -> emptyList()
                                    }

                                    effectiveCourses.mapNotNull { course ->
                                        course.getEffectiveEndTime(sectionTimes)?.let { endTime ->
                                            runCatching { parseHourMinute(endTime) }
                                                .getOrNull()
                                        }
                                    }.maxOrNull()
                                }
                            },
                        )
                    }
                }
                val holidayCountdownText = remember(holidayCountdownSnapshot, countdownNow) {
                    holidayCountdownSnapshot?.let {
                        HolidayCountdown.message(it, countdownNow)
                    }
                }

                val tomorrowCourses = remember(
                    isPageToday, pageDate, courses, dataVersion, holidayVersion, classStartTime,
                    totalWeeks, sectionTimes, morningSections, afternoonSections, eveningSections,
                ) {
                    if (!isPageToday) emptyList()
                    else {
                        // 原 forTomorrow = true 就是「今天 + 1 天」
                        val tomorrow = todayLocalDate().plusDays(1)
                        DayScheduleResolver
                            .resolveDaySchedule(date = tomorrow, repository = resolveRepository)
                            .courses
                    }
                }

                if (isTablet) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(LocalPageStartPadding.current)
                            .padding(
                                start = tabletHorizontalPadding,
                                end = tabletHorizontalPadding,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .then(pageHeaderLayerModifier)
                                .padding(
                                    top = paddingValues.calculateTopPadding() +
                                        CollapsibleTopAppBarDefaults.CollapsedHeight +
                                        pageTopExtra(isTablet, hasSmallTitle = false),
                                    bottom = nativeChromeInset?.plus(8.dp) ?: 60.dp
                                )
                                // 布局期补展开高度，避免组合期读 currentHeightPx
                                .collapsibleTopInset(settingsScrollBehavior)
                        ) {
                            if (isPageToday && holidayCountdownText != null) {
                                Text(
                                    text = holidayCountdownText,
                                    fontSize = 14.sp,
                                    color = NexioTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
                                )
                            }
                            QuoteCard(
                                pageDate = pageDate,
                                todayCourses = if (isPageToday) pageCourses else emptyList(),
                                sectionTimes = sectionTimes,
                                surfaceOpacity = highlightCardOpacity,
                                glassBackdrop = headerGlassBackdrop,
                                glassStyle = headerGlassStyle,
                            )
                            if (isPageToday) {
                                Spacer(modifier = Modifier.height(12.dp))
                                todayAssistantCard?.invoke(
                                    TodayAssistantCardData(
                                        courses = pageCourses,
                                        tomorrowCourses = tomorrowCourses,
                                        sectionTimes = sectionTimes,
                                        morningSections = morningSections,
                                        afternoonSections = afternoonSections,
                                        showClassroom = showClassroom,
                                        showTeacher = showTeacher,
                                        surfaceOpacity = highlightCardOpacity,
                                        glassBackdrop = headerGlassBackdrop,
                                        glassStyle = headerGlassStyle,
                                    )
                                )
                            }
                        }
                        if (scheduleViewMode == ScheduleViewMode.TIMELINE) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .then(pageContentBackdropModifier)
                                    .then(pageSamplingBaseColorModifier)
                                    .overScrollVertical(pageEdge),
                            ) {
                                val density = LocalDensity.current
                                // 右列没有悬浮卡片，顶距只到 pageTopExtra 档，与左栏第一张卡对齐
                                val topInset = paddingValues.calculateTopPadding() +
                                    CollapsibleTopAppBarDefaults.CollapsedHeight +
                                    pageTopExtra(isTablet, hasSmallTitle = false)
                                val topInsetPx = with(density) { topInset.toPx() }
                                val visiblePx = (constraints.maxHeight - topInsetPx).roundToInt()
                                val minuteHeightPx = with(density) { MinuteHeight.toPx() }
                                val targetScrollPx = remember(visiblePx, isPageToday) {
                                    if (!isPageToday) {
                                        0
                                    } else {
                                        todayTimelineTargetScrollPx(
                                            visibleHeightPx = visiblePx,
                                            nowMinute = nowMinuteOfDay(),
                                            minuteHeightPx = minuteHeightPx,
                                        )
                                    }
                                }
                                val handoffPending = rememberTimelinePlacement(
                                    scrollState = pageTimelineScroll,
                                    // 已经为这一天（或别的天）落过位：沿用共享量，
                                    // 不再把用户拽回「现在」
                                    targetScrollPx = if (timelineScrollMemory.placed) 0 else targetScrollPx,
                                    onPlaced = { settled ->
                                        timelineScrollMemory.placed = true
                                        timelineScrollMemory.value = settled
                                    },
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .scrollEdge(pageTimelineScroll, pageEdge, overscroll = false)
                                        .then(
                                            if (settingsScrollBehavior != null) {
                                                Modifier.nestedScroll(settingsScrollBehavior.nestedScrollConnection)
                                            } else Modifier
                                        )
                                        .scrollEndHaptic(
                                            hapticFeedbackType = HapticFeedbackType.TextHandleMove
                                        )
                                        .verticalScroll(pageTimelineScroll)
                                        .then(
                                            if (handoffPending > 0) {
                                                Modifier.offset {
                                                    val limit = pageTimelineScroll.maxValue
                                                    val settled = if (limit > 0) {
                                                        handoffPending.coerceAtMost(limit)
                                                    } else {
                                                        handoffPending
                                                    }
                                                    IntOffset(0, pageTimelineScroll.value - settled)
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .collapsibleTopInset(settingsScrollBehavior)
                                        .padding(top = topInset)
                                ) {
                                    TodayTimelineViewport(
                                        courses = pageCourses,
                                        sectionTimes = sectionTimes,
                                        isToday = isPageToday,
                                        style = timelineCardStyle.copy(
                                            isHoliday = pageResolution.isHolidayDate,
                                            isWorkSwap = pageResolution.isWorkSwap,
                                        ),
                                        onCourseClick = { course, anchor ->
                                            expandTodayCourse(course, anchor, displayWeek)
                                        },
                                        agenda = pageAgenda,
                                        onAgendaExpand = { item, anchor ->
                                            expandTodayAgenda(item, anchor, displayWeek)
                                        },
                                        onPendingAdd = { startMinute, durationMinutes ->
                                            openTodayPendingAdd(
                                                viewModel, pageDate, sectionTimes,
                                                startMinute, durationMinutes,
                                            )
                                        },
                                        expandedSourceId = expandedSourceId,
                                        endPadding = tabletHorizontalPadding,
                                        bottomPadding = nativeChromeInset?.plus(80.dp) ?: 175.dp,
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                state = pageListState,
                                modifier = Modifier
                                    .weight(1f)
                                    .then(pageContentBackdropModifier)
                                    .then(pageSamplingBaseColorModifier)
                                    .collapsibleTopInset(settingsScrollBehavior)
                                    .fillMaxHeight()
                                    .scrollEdge(pageListState, pageEdge)
                                    .scrollEndHaptic(
                                        hapticFeedbackType = HapticFeedbackType.TextHandleMove
                                    )
                                    .then(
                                        if (settingsScrollBehavior != null) Modifier.nestedScroll(settingsScrollBehavior.nestedScrollConnection) else Modifier
                                    ),
                                contentPadding = PaddingValues(
                                    top = paddingValues.calculateTopPadding() +
                                        CollapsibleTopAppBarDefaults.CollapsedHeight +
                                        pageTopExtra(isTablet, hasSmallTitle = false),
                                    bottom = nativeChromeInset?.plus(24.dp) ?: 120.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                addCourseSections(morningCourses, afternoonCourses, eveningCourses, pageCourses, isPageToday, pageDate,
                                    displayWeek, sectionTimes, courseCardOpacity, showClassroom, showTeacher,
                                    conflicts = todayConflicts,
                                    onCourseExpand = openListCard,
                                    expandedSourceId = expandedSourceId,
                                    isHolidayDate = pageResolution.isHolidayDate,
                                    pageAgenda = pageAgenda,
                                    agendaById = agendaById)
                            }
                        }
                    }
                } else if (scheduleViewMode == ScheduleViewMode.TIMELINE) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val topInset = paddingValues.calculateTopPadding() +
                            CollapsibleTopAppBarDefaults.CollapsedHeight +
                            pageTopExtra(isTablet, hasSmallTitle = false)
                        var headerHeightPx by remember(page) { mutableIntStateOf(-1) }
                        if (headerHeightPx >= 0) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .overScrollVertical(pageEdge),
                            ) {
                                val density = LocalDensity.current
                                val contentTop = topInset + with(density) { headerHeightPx.toDp() } + 12.dp
                                val contentTopPx = with(density) { contentTop.toPx() }
                                // 内容层挂在这里；下面的 TodayFixedHeader 是它的兄弟节点，不在层内。
                                // 可见区 = 卡片下沿到屏幕底；「现在」摆在这段的中间
                                val visiblePx = (constraints.maxHeight - contentTopPx).roundToInt()
                                val minuteHeightPx = with(density) { MinuteHeight.toPx() }
                                val targetScrollPx = remember(visiblePx, isPageToday) {
                                    if (!isPageToday) {
                                        0
                                    } else {
                                        todayTimelineTargetScrollPx(
                                            visibleHeightPx = visiblePx,
                                            nowMinute = nowMinuteOfDay(),
                                            minuteHeightPx = minuteHeightPx,
                                        )
                                    }
                                }
                                val handoffPending = rememberTimelinePlacement(
                                    scrollState = pageTimelineScroll,
                                    // 已经为这一天（或别的天）落过位：沿用共享量，
                                    // 不再把用户拽回「现在」
                                    targetScrollPx = if (timelineScrollMemory.placed) 0 else targetScrollPx,
                                    onPlaced = { settled ->
                                        timelineScrollMemory.placed = true
                                        timelineScrollMemory.value = settled
                                    },
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(pageContentBackdropModifier)
                                        .then(pageSamplingBaseColorModifier)
                                        .scrollEdge(pageTimelineScroll, pageEdge, overscroll = false)
                                        .then(
                                            if (settingsScrollBehavior != null) {
                                                Modifier.nestedScroll(settingsScrollBehavior.nestedScrollConnection)
                                            } else Modifier
                                        )
                                        .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove)
                                        .verticalScroll(pageTimelineScroll)
                                        .then(
                                            if (handoffPending > 0) {
                                                Modifier.offset {
                                                    val limit = pageTimelineScroll.maxValue
                                                    val settled = if (limit > 0) {
                                                        handoffPending.coerceAtMost(limit)
                                                    } else {
                                                        handoffPending
                                                    }
                                                    IntOffset(0, pageTimelineScroll.value - settled)
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .collapsibleTopInset(settingsScrollBehavior)
                                        .padding(top = contentTop)
                                ) {
                                    TodayTimelineViewport(
                                        courses = pageCourses,
                                        sectionTimes = sectionTimes,
                                        isToday = isPageToday,
                                        style = timelineCardStyle.copy(
                                            isHoliday = pageResolution.isHolidayDate,
                                            isWorkSwap = pageResolution.isWorkSwap,
                                        ),
                                        onCourseClick = { course, anchor ->
                                            expandTodayCourse(course, anchor, displayWeek)
                                        },
                                        agenda = pageAgenda,
                                        onAgendaExpand = { item, anchor ->
                                            expandTodayAgenda(item, anchor, displayWeek)
                                        },
                                        onPendingAdd = { startMinute, durationMinutes ->
                                            openTodayPendingAdd(
                                                viewModel, pageDate, sectionTimes,
                                                startMinute, durationMinutes,
                                            )
                                        },
                                        expandedSourceId = expandedSourceId,
                                        endPadding = tabletHorizontalPadding,
                                        // 与课表页 endSpacer 同一套：滚到底还留出一屏底部的让位
                                        bottomPadding = nativeChromeInset?.plus(80.dp) ?: 175.dp,
                                    )
                                }
                            }
                        }
                        TodayFixedHeader(
                            countdownText = if (isPageToday) holidayCountdownText else null,
                            pageDate = pageDate,
                            todayCourses = if (isPageToday) pageCourses else emptyList(),
                            sectionTimes = sectionTimes,
                            surfaceOpacity = highlightCardOpacity,
                            horizontalPadding = tabletHorizontalPadding,
                            showAssistant = isPageToday,
                            assistant = todayAssistantCard,
                            assistantData = TodayAssistantCardData(
                                courses = pageCourses,
                                tomorrowCourses = tomorrowCourses,
                                sectionTimes = sectionTimes,
                                morningSections = morningSections,
                                afternoonSections = afternoonSections,
                                showClassroom = showClassroom,
                                showTeacher = showTeacher,
                                surfaceOpacity = highlightCardOpacity,
                                glassBackdrop = headerGlassBackdrop,
                                glassStyle = headerGlassStyle,
                            ),
                            glassBackdrop = headerGlassBackdrop,
                            glassStyle = headerGlassStyle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(pageHeaderLayerModifier)
                                .offset(y = topInset)
                                .zIndex(1f)
                                .onGloballyPositioned { headerHeightPx = it.size.height }
                                .scrollable(
                                    state = HeaderGestureState,
                                    orientation = Orientation.Vertical,
                                    flingBehavior = HeaderFoldOnlyFling,
                                ),
                        )
                    }
                } else {
                    // 列表模式：卡片同样悬浮钉在顶栏下，列表用 contentPadding 让出卡片高度，
                    // 滚上去时内容会滑到卡片底下、再滑到顶栏底下。
                    Box(modifier = Modifier.fillMaxSize()) {
                        val topInset = paddingValues.calculateTopPadding() +
                            CollapsibleTopAppBarDefaults.CollapsedHeight +
                            pageTopExtra(isTablet, hasSmallTitle = false)
                        var headerHeightPx by remember(page) { mutableIntStateOf(-1) }
                        if (headerHeightPx >= 0) {
                            val headerHeightDp = with(LocalDensity.current) { headerHeightPx.toDp() }
                            LazyColumn(
                                state = pageListState,
                                modifier = Modifier
                                    .then(pageContentBackdropModifier)
                                    .then(pageSamplingBaseColorModifier)
                                    .collapsibleTopInset(settingsScrollBehavior)
                                    .fillMaxSize()
                                    .scrollEdge(pageListState, pageEdge)
                                    .scrollEndHaptic(
                                        hapticFeedbackType = HapticFeedbackType.TextHandleMove
                                    )
                                    .then(
                                        if (settingsScrollBehavior != null) Modifier.nestedScroll(settingsScrollBehavior.nestedScrollConnection) else Modifier
                                    ),
                                // 左右内边距下沉到各个普通 item：刻度列才不受页面内边距影响；
                                // LazyColumn 会裁掉超出自身边界的绘制，所以不能靠负 offset 把内容推出去。
                                contentPadding = PaddingValues(
                                    top = topInset + headerHeightDp + 12.dp,
                                    bottom = nativeChromeInset?.plus(80.dp) ?: 175.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                addCourseSections(
                                    morningCourses, afternoonCourses, eveningCourses, pageCourses,
                                    isPageToday, pageDate, displayWeek, sectionTimes, courseCardOpacity,
                                    showClassroom, showTeacher,
                                    conflicts = todayConflicts,
                                    onCourseExpand = openListCard,
                                    expandedSourceId = expandedSourceId,
                                    isHolidayDate = pageResolution.isHolidayDate,
                                    horizontalPadding = tabletHorizontalPadding,
                                    pageAgenda = pageAgenda,
                                    agendaById = agendaById,
                                )
                            }
                        }
                        TodayFixedHeader(
                            countdownText = if (isPageToday) holidayCountdownText else null,
                            pageDate = pageDate,
                            todayCourses = if (isPageToday) pageCourses else emptyList(),
                            sectionTimes = sectionTimes,
                            surfaceOpacity = highlightCardOpacity,
                            horizontalPadding = tabletHorizontalPadding,
                            showAssistant = isPageToday,
                            assistant = todayAssistantCard,
                            assistantData = TodayAssistantCardData(
                                courses = pageCourses,
                                tomorrowCourses = tomorrowCourses,
                                sectionTimes = sectionTimes,
                                morningSections = morningSections,
                                afternoonSections = afternoonSections,
                                showClassroom = showClassroom,
                                showTeacher = showTeacher,
                                surfaceOpacity = highlightCardOpacity,
                                glassBackdrop = headerGlassBackdrop,
                                glassStyle = headerGlassStyle,
                            ),
                            glassBackdrop = headerGlassBackdrop,
                            glassStyle = headerGlassStyle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(pageHeaderLayerModifier)
                                .offset(y = topInset)
                                .zIndex(1f)
                                .onGloballyPositioned { headerHeightPx = it.size.height }
                                .scrollable(
                                    state = HeaderGestureState,
                                    orientation = Orientation.Vertical,
                                    flingBehavior = HeaderFoldOnlyFling,
                                ),
                        )
                    }
                }
            }
            }
        }
    }


        if (onCourseExpand == null) expandedCardRequest?.let { request ->
            CourseExpandOverlay(
                request = request,
                onDismiss = {
                    expandGeneration[0]++
                    expandedCardRequest = null
                    ownExpandedIds = emptySet()
                },
                // 按钮玻璃在浮层之上再叠页面层，采到浮层下透出的页面内容
                addButtonBackdrop = chromeBackdrop,
                // 冲突标红按实际时间判（自定义时间优先），与录入提示同一口径
                sectionTimes = sectionTimes,
                onEdit = { course ->
                    val agenda = expandedCardRequest?.agendas?.get(course.id)
                    expandedCardRequest = null
                    ownExpandedIds = emptySet()
                    if (agenda != null) {
                        viewModel.showEditAgendaDialog(agenda)
                    } else {
                        viewModel.showEditDialog(course)
                    }
                },
                onAdd = { course ->
                    val agenda = expandedCardRequest?.agendas?.get(course.id)
                    if (agenda != null) {
                        // 日程详情里的加号：同一天再排一件事，时间交给用户填
                        viewModel.showAddDialog(
                            allowAgenda = true,
                            date = runCatching { LocalDate.parse(agenda.date) }.getOrNull(),
                        )
                    } else {
                        viewModel.showAddDialog(
                            course.dayOfWeek,
                            course.startSection,
                            course.endSection,
                        )
                    }
                },
                onNoteSave = { course, week, text ->
                    val agenda = expandedCardRequest?.agendas?.get(course.id)
                    if (agenda != null) {
                        // 日程只有一份备注：week 为空就是它
                        if (week == null) {
                            val updated = agenda.copy(
                                note = text,
                                lastModified = Clock.System.now().toEpochMilliseconds(),
                            )
                            viewModel.upsertAgenda(updated)
                            expandedCardRequest = expandedCardRequest?.copy(
                                agendas = (expandedCardRequest?.agendas.orEmpty()) +
                                    (updated.id to updated)
                            )
                        }
                    } else {
                        val updated = course.withNoteSaved(week, text)
                        viewModel.updateCourse(updated)
                        expandedCardRequest = expandedCardRequest?.let { current ->
                            current.copy(courses = current.courses.map {
                                if (it.id == updated.id) updated else it
                            })
                        }
                    }
                },
            )
        }

        OverlayDialog(
            title = TodayStr.jumpToDate(),
            show = showDatePicker,
            liquidGlassBackdrop = liquidGlassBackdrop,
            onDismissRequest = { showDatePicker = false }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    NumberPicker(
                        value = datePickerYear,
                        onValueChange = { datePickerYear = it },
                        range = 2024..2030,
                        visibleItemCount = 3,
                        itemHeight = 60.dp,
                        label = { TodayStr.yearN(it) },
                        textStyle = NexioTheme.textStyles.title2,
                        modifier = Modifier.weight(1f)
                    )
                    NumberPicker(
                        value = datePickerMonth,
                        onValueChange = { datePickerMonth = it },
                        range = 0..11,
                        visibleItemCount = 3,
                        itemHeight = 60.dp,
                        label = { TodayStr.monthN(it + 1) },
                        wrapAround = true,
                        textStyle = NexioTheme.textStyles.title2,
                        modifier = Modifier.weight(1f)
                    )
                    val maxDay = try {
                        LocalDate(datePickerYear, datePickerMonth + 1, 1).lengthOfMonth()
                    } catch (_: Exception) {
                        31
                    }
                    val clampedDay = datePickerDay.coerceIn(1, maxDay)
                    if (clampedDay != datePickerDay) datePickerDay = clampedDay
                    NumberPicker(
                        value = datePickerDay,
                        onValueChange = { datePickerDay = it },
                        range = 1..maxDay,
                        visibleItemCount = 3,
                        itemHeight = 60.dp,
                        label = { CommonStr.dateN(it) },
                        wrapAround = true,
                        textStyle = NexioTheme.textStyles.title2,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FlatTextButton(
                        text = CommonStr.cancel(),
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            showDatePicker = false
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FlatTextButton(
                        text = CommonStr.ok(),
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            val target =
                                LocalDate(datePickerYear, datePickerMonth + 1, datePickerDay)
                            val now = todayLocalDate()
                            val days = now.daysUntil(target)
                            val targetPage = MAX_DATE_OFFSET + days
                            scope.launch {
                                // 选日期可能跨几十上百天：借位后只滑一页，不逐页组合中间每一天
                                val dest = targetPage.coerceIn(0, MAX_DATE_OFFSET * 2 - 1)
                                // 标题日期立刻切到目标日
                                pendingDatePage = dest
                                try {
                                    pageState.jumpToPageSmoothly(dest, jumpNeighbor)
                                } finally {
                                    if (pageState.currentPage != dest) pendingDatePage = -1
                                }
                            }
                            showDatePicker = false
                        },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
    }
        // 顶栏与页面同层：翻日 / 切 tab 时跟着页面一起位移，不再由外层按页码算偏移
        chrome?.let { c ->
            PageLockedTopBarTheme(c.forcedDarkTheme) {
                Box(Modifier.then(
                    if (glassLayersEnabled && topBarLayerWanted) {
                        Modifier.layerBackdrop(topBarBackdrop)
                    } else Modifier
                )) {
                TodayTopBar(
                    liquidGlassBackdrop = chromeBackdrop,
                    mainTabSwipe = mainTabSwipe,
                    onMainTabSwipeEnd = onMainTabSwipeEnd,
                    navBarStyle = navBarStyle,
                    // 几月几号 周几，跨年才带年份
                    title = ChromeStr.dayTitle(
                        year = selectedDate.year,
                        month = selectedDate.month.number,
                        day = selectedDate.day,
                        dayOfWeek = selectedDate.dayOfWeek.isoDayNumber,
                        todayYear = todayLocalDate().year,
                    ),
                    onJumpToDate = c.onJumpToDate,
                    onEnterCustomize = c.onEnterCustomize,
                    scrollBehavior = settingsScrollBehavior,
                    visible = true,
                    blurResampleKey = c.blurResampleKey,
                    blurSampleTrack = c.blurSampleTrack,
                    onMoreSlotTop = { slot ->
                        // 换算成相对页面根的局部坐标，避免外层开洞缩放把「更多」位置算得偏高
                        val root = pageRootCoords[0]
                        if (root != null && root.isAttached && slot.isAttached) {
                            moreSlotTopPx.floatValue = root.localPositionOf(slot, Offset.Zero).y
                        }
                    },
                    onMoreMaterial = { moreMaterialAlpha.floatValue = it },
                    onMoreExpand = { c.moreMenu?.onExpand?.invoke() },
                    titleEndPadding = c.titleEndPadding,
                    // 周视图没有「点空白处添加」，顶栏补一个；时间轴视图点空白就加
                    showAdd = scheduleViewMode == ScheduleViewMode.WEEK,
                    onAdd = {
                        openTodayPendingAdd(
                            viewModel = viewModel,
                            pageDate = selectedDate,
                            sectionTimes = sectionTimes,
                            startMinute = defaultAgendaStartMinute(isToday, sectionTimes),
                            durationMinutes = AgendaItem.DEFAULT_DURATION_MINUTES,
                        )
                    },
                )
                }
                c.moreMenu?.let { menu ->
                    MorePopupMenus(
                        mainTabSwipe = mainTabSwipe,
                        onMainTabSwipeEnd = onMainTabSwipeEnd,
                        immersive = immersive,
                        onOpenSettings = onOpenSettings,
                        showMorePopup = false,
                        onMorePopupDismiss = {},
                        showTodayMorePopup = menu.show,
                        onTodayMorePopupDismiss = menu.onDismiss,
                        onTodayMorePopupExpand = menu.onExpand,
                        morePopupFraction = remember { androidx.compose.animation.core.Animatable(0f) },
                        todayMorePopupFraction = menu.fraction,
                        todayMenuOffset = { Offset.Zero },
                        moreSlotTopPx = moreSlotTopPx,
                        todayMaterialAlpha = moreMaterialAlpha.floatValue,
                        liquidGlassBackdrop = menuBackdrop,
                        enabled = menu.enabled,
                        todayMoreNative = menu.native,
                        scheduleMoreNative = true,
                        onCourseManage = c.onCourseManage,
                        onEnterCustomize = c.onEnterCustomize,
                        // 今日页菜单里的「切换视图」只切今日页自己的视图
                        todayViewMode = scheduleViewMode,
                        onTodayViewModeChange = c.onViewModeChange,
                    )
                }
            }
        }
    }
}

// 格言 = 课表场景 × 时段加菜；场景优先，时段补充
// 别的日子分两支：往后翻（未来）和往前翻（过去）说的话不一样——
// 未来是「别提前焦虑」，过去是「改不了，别沉浸」。
private enum class QuoteScene {
    DEEP_NIGHT,
    NO_CLASS,
    PAST_DAY,
    FUTURE_DAY,
    SCHEDULE_BROKEN,
    BEFORE_FIRST,
    IN_CLASS_JUST,
    IN_CLASS_MID,
    IN_CLASS_END,
    SHORT_BREAK,
    LONG_BREAK,
    AFTER_ALL,
}

private fun parseQuoteTime(timeStr: String): LocalTime? {
    return try {
        parseHourMinute(timeStr)
    } catch (_: Exception) {
        null
    }
}

private fun ceilQuoteMinutes(from: LocalTime, to: LocalTime): Int {
    // 跨午夜课（23:00-00:30）在课中时 to(00:30) < from(23:50)，按次日结束回卷
    val remain = millisBetween(from, to, allowRollover = true)
    if (remain <= 0L) return 0
    return ((remain + 59_999L) / 60_000L).toInt()
}

private data class QuoteTimeRange(
    val start: LocalTime,
    val end: LocalTime
)

private fun buildQuoteRanges(
    courses: List<Course>,
    sectionTimes: Map<Int, String>
): List<QuoteTimeRange> {
    return courses.mapNotNull { course ->
        val start = parseQuoteTime(course.getEffectiveStartTime(sectionTimes) ?: return@mapNotNull null)
        val end = parseQuoteTime(course.getEffectiveEndTime(sectionTimes) ?: return@mapNotNull null)
        if (start == null || end == null) return@mapNotNull null
        // 起止相同仍是脏数据；跨午夜课（end < start）保留，由 coursePeriodOngoing
        // 按「start→午夜」段判定，晚课时段的引言不再永远匹配不到
        if (start == end) return@mapNotNull null
        QuoteTimeRange(start, end)
    }.sortedBy { it.start }
}

private fun computeQuoteScene(
    pageDate: LocalDate,
    courses: List<Course>,
    sectionTimes: Map<Int, String>,
    now: LocalTime = nowLocalTime(),
    today: LocalDate = todayLocalDate()
): QuoteScene {
    // 别的日子分前后：往后是「还没到」，往前是「已经过去」，说的是两件事
    if (pageDate != today) {
        return if (pageDate > today) QuoteScene.FUTURE_DAY else QuoteScene.PAST_DAY
    }

    val ranges = buildQuoteRanges(courses, sectionTimes)
    // 有课但时间对不上有效区间 → 明确报「课表残缺」，不要装没课或看别的天
    if (ranges.isEmpty()) {
        return if (courses.isEmpty()) QuoteScene.NO_CLASS else QuoteScene.SCHEDULE_BROKEN
    }

    val ongoing = ranges.find { coursePeriodOngoing(it.start, it.end, now) }
    // 深夜优先让给「没在上课」的状态；晚课拖到 23 点仍按上课中（含跨午夜晚课）
    if (ongoing == null && now.hour in 23..4) return QuoteScene.DEEP_NIGHT

    if (ongoing != null) {
        val remain = ceilQuoteMinutes(now, ongoing.end)
        return when {
            remain <= 10 -> QuoteScene.IN_CLASS_END
            remain <= 30 -> QuoteScene.IN_CLASS_MID
            else -> QuoteScene.IN_CLASS_JUST
        }
    }

    val next = ranges.find { now < it.start }
    if (next != null) {
        val remain = ceilQuoteMinutes(now, next.start)
        // 跨午夜课结束点在次日，当天内不算「已上过课」
        val prev = ranges.lastOrNull { coursePeriodCompleted(it.start, it.end, now) }
        // 当天还没上过任何课 → 课前；否则是课间
        if (prev == null) return QuoteScene.BEFORE_FIRST
        return if (remain <= 15) QuoteScene.SHORT_BREAK else QuoteScene.LONG_BREAK
    }

    return QuoteScene.AFTER_ALL
}

// 时段：场景定语气，时段再加菜，整点也会换一条
private enum class QuoteTimeBand {
    DAWN,      // 5-7
    MORNING,   // 8-11
    NOON,      // 12-13
    AFTERNOON, // 14-17
    EVENING,   // 18-20
    NIGHT,     // 21-22
    LATE,      // 23-4
}

private fun quoteTimeBand(hour: Int): QuoteTimeBand = when (hour) {
    in 5..7 -> QuoteTimeBand.DAWN
    in 8..11 -> QuoteTimeBand.MORNING
    in 12..13 -> QuoteTimeBand.NOON
    in 14..17 -> QuoteTimeBand.AFTERNOON
    in 18..20 -> QuoteTimeBand.EVENING
    in 21..22 -> QuoteTimeBand.NIGHT
    else -> QuoteTimeBand.LATE
}

private fun timeExtrasFor(scene: QuoteScene, band: QuoteTimeBand): List<L10n> = when (scene) {
    QuoteScene.IN_CLASS_JUST, QuoteScene.IN_CLASS_MID, QuoteScene.IN_CLASS_END -> when (band) {
        QuoteTimeBand.DAWN -> TodayStr.extrasClassDawn
        QuoteTimeBand.MORNING -> TodayStr.extrasClassMorning
        QuoteTimeBand.NOON -> TodayStr.extrasClassNoon
        QuoteTimeBand.AFTERNOON -> TodayStr.extrasClassAfternoon
        QuoteTimeBand.EVENING -> TodayStr.extrasClassEvening
        QuoteTimeBand.NIGHT -> TodayStr.extrasClassNight
        QuoteTimeBand.LATE -> emptyList()
    }
    QuoteScene.SHORT_BREAK, QuoteScene.LONG_BREAK -> when (band) {
        QuoteTimeBand.DAWN -> TodayStr.extrasBreakDawn
        QuoteTimeBand.MORNING -> TodayStr.extrasBreakMorning
        QuoteTimeBand.NOON -> TodayStr.extrasBreakNoon
        QuoteTimeBand.AFTERNOON -> TodayStr.extrasBreakAfternoon
        QuoteTimeBand.EVENING -> TodayStr.extrasBreakEvening
        QuoteTimeBand.NIGHT -> TodayStr.extrasBreakNight
        QuoteTimeBand.LATE -> emptyList()
    }
    QuoteScene.BEFORE_FIRST, QuoteScene.NO_CLASS, QuoteScene.AFTER_ALL -> when (band) {
        QuoteTimeBand.DAWN -> TodayStr.extrasFreeDawn
        QuoteTimeBand.MORNING -> TodayStr.extrasFreeMorning
        QuoteTimeBand.NOON -> TodayStr.extrasFreeNoon
        QuoteTimeBand.AFTERNOON -> TodayStr.extrasFreeAfternoon
        QuoteTimeBand.EVENING -> TodayStr.extrasFreeEvening
        QuoteTimeBand.NIGHT -> TodayStr.extrasFreeNight
        QuoteTimeBand.LATE -> emptyList()
    }
    else -> emptyList()
}

private fun quotePoolFor(scene: QuoteScene, hour: Int): List<L10n> {
    val base = when (scene) {
        QuoteScene.DEEP_NIGHT -> TodayStr.quotesDeepNight
        QuoteScene.NO_CLASS -> TodayStr.quotesNoClass
        QuoteScene.PAST_DAY -> TodayStr.quotesPastDay
        QuoteScene.FUTURE_DAY -> TodayStr.quotesFutureDay
        QuoteScene.SCHEDULE_BROKEN -> TodayStr.quotesScheduleBroken
        QuoteScene.BEFORE_FIRST -> TodayStr.quotesBeforeFirst
        QuoteScene.IN_CLASS_JUST -> TodayStr.quotesInClassJust
        QuoteScene.IN_CLASS_MID -> TodayStr.quotesInClassMid
        QuoteScene.IN_CLASS_END -> TodayStr.quotesInClassEnd
        QuoteScene.SHORT_BREAK -> TodayStr.quotesShortBreak
        QuoteScene.LONG_BREAK -> TodayStr.quotesLongBreak
        QuoteScene.AFTER_ALL -> TodayStr.quotesAfterAll
    }
    val extras = timeExtrasFor(scene, quoteTimeBand(hour))
    if (extras.isEmpty()) return base
    // 去重，避免底池和加菜撞句
    return (base + extras).distinctBy { it() }
}

// 相当于「进程内 id」：top-level val 每进程只初始化一次，且 Android / Desktop / iOS 通用
private val quoteProcessId: Long = Random.nextLong()

@Composable
private fun QuoteCard(
    pageDate: LocalDate,
    todayCourses: List<Course>,
    sectionTimes: Map<Int, String>,
    surfaceOpacity: Float,
    glassBackdrop: GlassBackdrop? = null,
    glassStyle: SoftGlassStyle? = null,
) {
    var scene by remember {
        mutableStateOf(
            computeQuoteScene(pageDate, todayCourses, sectionTimes)
        )
    }
    var hour by remember { mutableIntStateOf(nowLocalTime().hour) }
    // 与助手同频：场景/整点切换时立刻换池。
    // 按「睡到下一分钟」而不是每秒轮询 —— 这个循环每页一个，且 computeQuoteScene 会做时间解析+排序
    LaunchedEffect(pageDate, todayCourses, sectionTimes) {
        while (true) {
            val nextScene = computeQuoteScene(pageDate, todayCourses, sectionTimes)
            if (nextScene != scene) scene = nextScene
            val nextHour = nowLocalTime().hour
            if (nextHour != hour) hour = nextHour
            delay(HolidayCountdown.millisUntilNextMinute(Clock.System.now().toEpochMilliseconds()).milliseconds)
        }
    }

    val pool = quotePoolFor(scene, hour)
    val processId = quoteProcessId
    // 同一进程同场景同时段固定一条；整点变化会自然换一条
    val quoteIndex = remember(scene, hour, processId, pool.size) {
        val seed = processId xor (scene.ordinal * 31L) xor (hour * 17L)
        (((seed % pool.size) + pool.size) % pool.size).toInt()
    }
    val quote = pool[quoteIndex]()

    BlurCard(
        surfaceOpacity = surfaceOpacity,
        modifier = Modifier.fillMaxWidth(),
        glassBackdrop = glassBackdrop,
        glassStyle = glassStyle,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                text = quote,
                style = NexioTheme.textStyles.body1.copy(fontSize = 18.sp),
                fontWeight = FontWeight.Medium,
                color = NexioTheme.colorScheme.onSurface,
            )
        }
    }
}


// 今日页分组标题：默认套椭圆（胶囊）底；冲突组头传 capsule=false 只留文字。
// textAlign：节标题默认起始对齐；空态等居中场景由调用方传 Center
@Composable
private fun CourseSectionTitle(
    text: String,
    surfaceOpacity: Float,
    modifier: Modifier = Modifier,
    style: TextStyle =
        NexioTheme.textStyles.subtitle.copy(fontWeight = FontWeight.Medium),
    textAlign: TextAlign? = null,
    capsule: Boolean = true,
) {
    val isDark = isAppDarkTheme()
    val softGlass = LocalSoftGlassSurface.current
    val glassRedraw = LocalGlassRedrawSignal.current
    // 有玻璃时用纯黑/纯白，压在毛玻璃上更干净
    val textColor = if (softGlass != null) {
        if (isDark) Color.White.copy(alpha = 0.6f) else Color.Black.copy(alpha = 0.5f)
    } else {
        Color(0xFF8F9CAE)
    }

    if (!capsule) {
        // 冲突组头只显示文字，不去胶囊底；上下留白比原胶囊口径收紧一半。
        Text(
            text = text,
            style = style,
            // 冲突提示用 summary 色，不再沿用胶囊标题的固定灰。
            color = NexioTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = textAlign,
            modifier = modifier
                .padding(vertical = 2.dp)
                .padding(horizontal = 4.dp, vertical = 2.dp),
        )
        return
    }

    if (softGlass != null) {
        val shape = ContinuousCapsule()
        val density = LocalDensity.current
        val glassOrigin = remember { arrayOf(Offset.Zero) }
        val softGlassModifier = remember(softGlass, density, glassRedraw) {
            softGlass.modifier(
                density = density,
                origin = { glassOrigin[0] },
                // 胶囊由 softGlass 的半径钳制自动得到：style.cornerRadius 会被钳到高度一半
                radiusPx = null,
                redraw = glassRedraw,
            )
        }
        val flatTitleColor = remember(isDark, surfaceOpacity) {
            if (isDark) Color.Black.copy(alpha = surfaceOpacity)
            else Color.White.copy(alpha = surfaceOpacity)
        }
        Box(
            modifier = modifier
                .padding(vertical = 6.dp)
                .clip(shape)
                .onGloballyPositioned { glassOrigin[0] = it.positionInWindow() }
                .then(softGlassModifier)
                .background(flatTitleColor, shape)
        ) {
            Text(
                text = text,
                style = style,
                color = textColor,
                textAlign = textAlign,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        return
    }

    val pillBg = if (isDark) {
        Color.White.copy(alpha = 0.1f)
    } else {
        Color.White.copy(alpha = 0.8f)
    }
    Text(
        text = text,
        style = style,
        color = textColor,
        textAlign = textAlign,
        modifier = modifier
            .padding(vertical = 6.dp)
            .clip(ContinuousCapsule())
            .background(pillBg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/**
 * 今日页顶部固定区：日期 + 倒计时 + 格言卡 + 助手卡。
 *
 * 时间轴模式下它钉在页面顶部不动（滚动只发生在下面的时间轴视口里），列表模式下当作一个 item。
 */
@Composable
private fun TodayFixedHeader(
    countdownText: String?,
    pageDate: LocalDate,
    todayCourses: List<Course>,
    sectionTimes: Map<Int, String>,
    surfaceOpacity: Float,
    horizontalPadding: Dp,
    showAssistant: Boolean,
    assistant: (@Composable (TodayAssistantCardData) -> Unit)?,
    assistantData: TodayAssistantCardData,
    glassBackdrop: GlassBackdrop? = null,
    glassStyle: SoftGlassStyle? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 日期归顶栏小标题，这里只留倒计时（没有就整块不占位）
        if (countdownText != null) {
            Text(
                text = countdownText,
                fontSize = 14.sp,
                color = NexioTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                modifier = Modifier
                    .padding(horizontal = horizontalPadding)
                    .padding(start = 12.dp, top = 8.dp),
            )
        }
        Box(modifier = Modifier.padding(horizontal = horizontalPadding)) {
            QuoteCard(
                pageDate = pageDate,
                todayCourses = todayCourses,
                sectionTimes = sectionTimes,
                surfaceOpacity = surfaceOpacity,
                glassBackdrop = glassBackdrop,
                glassStyle = glassStyle,
            )
        }
        if (showAssistant && assistant != null) {
            Box(modifier = Modifier.padding(horizontal = horizontalPadding)) {
                assistant(assistantData)
            }
        }
    }
}

/** 今日页冲突课程的一门在组内的位置；groupId 用来把连续几行并成一组。 */
private data class TodayConflictInfo(
    val groupId: Int,
    val count: Int,
    val isFirst: Boolean,
)

/** 列表的一行：普通课只有一门；冲突组是一整块（组头 + 竖脊 + 若干完整课卡）。 */
private data class TodayCourseRow(
    val key: String,
    val courses: List<Course>,
    val conflictCount: Int = 0,
)

/**
 * 按真实时间区间相交判定当天冲突，链式合并（A 交 B、B 交 C → 三条一组）。
 *
 * 只相接不算冲突，解析不出时间的课不参与。全天一次判定再按上午 / 下午 / 晚上分区展示，
 * 组头数量取该分区里实际并进这一组的卡数。
 */
private fun buildTodayConflictInfo(
    courses: List<Course>,
    sectionTimes: Map<Int, String>,
): Map<String, TodayConflictInfo> {
    val result = mutableMapOf<String, TodayConflictInfo>()
    var groupId = 0
    overlapChains(timedCourses(courses, sectionTimes)).forEach { chain ->
        // 单门课不构成冲突，也不占用组 id
        if (chain.size < 2) return@forEach
        val id = groupId++
        chain.forEachIndexed { index, item ->
            result[item.course.id] = TodayConflictInfo(
                groupId = id,
                count = chain.size,
                isFirst = index == 0,
            )
        }
    }
    return result
}

/** 把当天课按冲突分类成行；组内课程保持原顺序，组头只挂在该组第一行之前。 */
private fun buildTodayCourseRows(
    courses: List<Course>,
    conflicts: Map<String, TodayConflictInfo>,
): List<TodayCourseRow> {
    val rows = ArrayList<TodayCourseRow>(courses.size)
    var index = 0
    while (index < courses.size) {
        val course = courses[index]
        val info = conflicts[course.id]
        if (info == null || !info.isFirst) {
            rows += TodayCourseRow(course.id, listOf(course))
            index++
            continue
        }
        val grouped = ArrayList<Course>(info.count)
        grouped += course
        var next = index + 1
        while (next < courses.size && conflicts[courses[next].id]?.groupId == info.groupId) {
            grouped += courses[next]
            next++
        }
        rows += TodayCourseRow("today-conflict-${info.groupId}", grouped, grouped.size)
        index = next
    }
    return rows
}

/** 冲突组头：只有「时间冲突 · N 门」文字，不加胶囊底；圆点仍由外层竖脊槽位统一画。 */
@Composable
private fun ConflictGroupLabel(count: Int, surfaceOpacity: Float) {
    CourseSectionTitle(
        text = TodayStr.conflictHeader(count),
        surfaceOpacity = surfaceOpacity,
        style = NexioTheme.textStyles.footnote2.copy(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
        ),
        capsule = false,
    )
}

/**
 * 一个分区（上午 / 下午 / 晚上）的课程行：单门课一行，相交的几门并成一组。
 *
 * 冲突课仍逐张完整渲染，点击与展开行为不变。
 */
@Composable
private fun TodayCourseRows(
    courses: List<Course>,
    conflicts: Map<String, TodayConflictInfo>,
    sectionTimes: Map<Int, String>,
    pageDate: LocalDate,
    pageWeek: Int,
    surfaceOpacity: Float,
    showClassroom: Boolean,
    showTeacher: Boolean,
    onCourseExpand: (Course, Rect, Int) -> Unit,
    expandedSourceId: String?,
    agendaById: Map<String, AgendaItem> = emptyMap(),
) {
    val rows = remember(courses, conflicts) { buildTodayCourseRows(courses, conflicts) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            key(row.key) {
                if (row.conflictCount >= 2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                    ) {
                        // 圆点与竖脊共用 6dp 槽位：竖脊居中 3dp，圆点 TopCenter 居中，
                        // 它们的中心线就是同一个 x，不再各画各的。
                        Box(
                            modifier = Modifier
                                .width(TodayConflictDotSize)
                                .fillMaxHeight(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = TodayConflictSpineTop)
                                    .width(TodayConflictSpineWidth)
                                    .fillMaxHeight()
                                    .clip(ContinuousCapsule())
                                    .background(NexioTheme.colorScheme.error.copy(alpha = 0.5f))
                            )
                            Box(
                                modifier = Modifier
                                    .size(TodayConflictDotSize)
                                    .align(Alignment.TopCenter)
                                    .offset(y = TodayConflictDotTop)
                                    .clip(CircleShape)
                                    .background(NexioTheme.colorScheme.error)
                            )
                        }
                        // 槽位 6dp；文字起点落在竖脊中心右侧 TodayConflictGap 处
                        Spacer(
                            modifier = Modifier.width(
                                TodayConflictGap + TodayConflictSpineWidth - TodayConflictDotSize
                            )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            ConflictGroupLabel(row.conflictCount, surfaceOpacity)
                            Spacer(modifier = Modifier.height(2.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                row.courses.forEach { course ->
                                    CourseItemWithClick(
                                        course,
                                        sectionTimes,
                                        pageDate,
                                        pageWeek,
                                        surfaceOpacity,
                                        showClassroom,
                                        showTeacher,
                                        onCourseExpand,
                                        expandedSourceId,
                                        agendaById,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    CourseItemWithClick(
                        row.courses.first(),
                        sectionTimes,
                        pageDate,
                        pageWeek,
                        surfaceOpacity,
                        showClassroom,
                        showTeacher,
                        onCourseExpand,
                        expandedSourceId,
                        agendaById,
                    )
                }
            }
        }
    }
}

/** 周视图课程段：每行课程自己调 [BlurCard]，与时间轴卡同一套材质。 */
private fun LazyListScope.addCourseSections(
    morningCourses: List<Course>,
    afternoonCourses: List<Course>,
    eveningCourses: List<Course>,
    pageCourses: List<Course>,
    isPageToday: Boolean,
    pageDate: LocalDate,
    pageWeek: Int,
    sectionTimes: Map<Int, String>,
    surfaceOpacity: Float,
    showClassroom: Boolean = true,
    showTeacher: Boolean = true,
    /** 全天冲突分组结果（[buildTodayConflictInfo]），三个分区共用。 */
    conflicts: Map<String, TodayConflictInfo> = emptyMap(),
    onCourseExpand: (Course, Rect, Int) -> Unit = { _, _, _ -> },
    expandedSourceId: String? = null,
    isHolidayDate: Boolean = false,
    /** 列表本身无水平 contentPadding 时，由各课程区段自己补页面内边距 */
    horizontalPadding: Dp = 0.dp,
    /** 当天日程：已并进上面三个分区，这里只用于判断整天是否为空 */
    pageAgenda: List<AgendaItem> = emptyList(),
    /** 当天日程按 id 索引：列表卡据此画竖条、点开走日程展开 */
    agendaById: Map<String, AgendaItem> = emptyMap(),
) {
    if (morningCourses.isNotEmpty()) {
        item(key = "today-course-section-morning") {
            Column(modifier = Modifier.padding(horizontal = horizontalPadding)) {
                CourseSectionTitle(
                    text = TodayStr.morningClasses(),
                    surfaceOpacity = surfaceOpacity
                )
                TodayCourseRows(
                    morningCourses, conflicts, sectionTimes, pageDate, pageWeek,
                    surfaceOpacity, showClassroom, showTeacher, onCourseExpand, expandedSourceId,
                    agendaById,
                )
            }
        }
    }
    if (afternoonCourses.isNotEmpty()) {
        item(key = "today-course-section-afternoon") {
            Column(modifier = Modifier.padding(horizontal = horizontalPadding)) {
                CourseSectionTitle(
                    text = TodayStr.afternoonClasses(),
                    surfaceOpacity = surfaceOpacity
                )
                TodayCourseRows(
                    afternoonCourses, conflicts, sectionTimes, pageDate, pageWeek,
                    surfaceOpacity, showClassroom, showTeacher, onCourseExpand, expandedSourceId,
                    agendaById,
                )
            }
        }
    }
    if (eveningCourses.isNotEmpty()) {
        item(key = "today-course-section-evening") {
            Column(modifier = Modifier.padding(horizontal = horizontalPadding)) {
                CourseSectionTitle(
                    text = TodayStr.eveningClasses(),
                    surfaceOpacity = surfaceOpacity
                )
                TodayCourseRows(
                    eveningCourses, conflicts, sectionTimes, pageDate, pageWeek,
                    surfaceOpacity, showClassroom, showTeacher, onCourseExpand, expandedSourceId,
                    agendaById,
                )
            }
        }
    }
    if (pageCourses.isEmpty() && pageAgenda.isEmpty()) {
        item {
            Box(
                modifier = Modifier.fillMaxWidth().height(250.dp).padding(horizontal = horizontalPadding),
                contentAlignment = Alignment.Center
            ) {
                CourseSectionTitle(
                    text = when {
                        isHolidayDate && isPageToday -> TodayStr.holidayTodayRest()
                        isHolidayDate -> TodayStr.holidayOtherDay()
                        isPageToday -> TodayStr.noCourseTodayRest()
                        else -> TodayStr.noCourseOtherDay()
                    },
                    surfaceOpacity = surfaceOpacity,
                    style = NexioTheme.textStyles.body1.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun CourseItemWithClick(
    course: Course,
    sectionTimes: Map<Int, String>,
    pageDate: LocalDate,
    pageWeek: Int,
    surfaceOpacity: Float,
    showClassroom: Boolean = true,
    showTeacher: Boolean = true,
    onCourseExpand: (Course, Rect, Int) -> Unit = { _, _, _ -> },
    expandedSourceId: String? = null,
    /** 当天日程：列表里日程就是合成过的课程卡，靠 id 认回来画竖条 */
    agendaById: Map<String, AgendaItem> = emptyMap(),
) {
    val anchor = remember { arrayOf(Rect.Zero) }
    val agenda = agendaById[course.id]
    val leftBarColor = agenda?.let { item ->
        if (item.color != AgendaItem.NO_COLOR) Color(item.color) else scheduleAccentColor()
    }
    BlurCard(
        surfaceOpacity = surfaceOpacity,
        captureKey = course.id,
        leftBarColor = leftBarColor,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (course.id == expandedSourceId) 0f else 1f)
            .onGloballyPositioned { coords ->
                val origin = coords.localToRoot(Offset.Zero)
                anchor[0] = Rect(origin.x, origin.y, origin.x + coords.size.width, origin.y + coords.size.height)
            },
    ) {
        // 点击放在材质层内：涟漪落在 BlurCard 的圆角裁剪之内，不溢出四角
        Box(Modifier.fillMaxWidth().clickable { onCourseExpand(course, anchor[0], pageWeek) }) {
            CourseItemContent(course, sectionTimes, pageDate, showClassroom, showTeacher, pageWeek)
        }
    }
}

/** 周视图顶栏「添加」的默认落点：今天落到下一个整半点，别的日子落到上午第一节。 */
private fun defaultAgendaStartMinute(
    isToday: Boolean,
    sectionTimes: Map<Int, String>,
): Int {
    if (isToday) {
        // 15:26 → 15:30；23:40 → 23:30（不跨日，跨日请去表单改）
        return (((nowMinuteOfDay() + 29) / 30) * 30).coerceIn(0, 23 * 60 + 30)
    }
    val firstSection = sectionTimes.keys.minOrNull()?.let { section ->
        parseHmMinutes(sectionTimes[section]?.substringBefore("-")?.trim())
    }
    return firstSection ?: (9 * 60)
}

/**
 * 今日页时间轴点出的加号卡片 / 周视图顶栏的「添加」按钮 → 添加弹窗。
 *
 * 与课表页时间轴同一套参数：节次由落点换算（课程表单要用），起止时间由落点 + 时长给出
 * （日程表单直接拿去当初始时间），日期固定为这一页的日期 —— 日程按真实日期落位，
 * 不是按「第几周星期几」。
 */
private fun openTodayPendingAdd(
    viewModel: CourseViewModel,
    pageDate: LocalDate,
    sectionTimes: Map<Int, String>,
    startMinute: Int,
    durationMinutes: Int,
) {
    val section = sectionAtMinute(sectionTimes, startMinute)
    viewModel.showAddDialog(
        dayOfWeek = pageDate.dayOfWeek.isoDayNumber,
        startSection = section,
        endSection = section,
        customStartTime = minuteText(startMinute),
        customEndTime = minuteText((startMinute + durationMinutes) % (24 * 60)),
        allowAgenda = true,
        date = pageDate,
    )
}
