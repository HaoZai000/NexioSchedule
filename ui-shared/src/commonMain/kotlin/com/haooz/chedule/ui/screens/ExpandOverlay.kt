/** 课程卡展开浮层 */
package com.haooz.chedule.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.haooz.chedule.data.appearance.CardContentAlignment
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.CourseTimeResolver
import com.haooz.chedule.data.util.parseHmMinutes
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.HolidayStr
import com.haooz.chedule.i18n.SchedStr
import com.haooz.chedule.ui.components.CourseInfoCard
import com.haooz.chedule.ui.components.CourseInfoGlass
import com.haooz.chedule.ui.components.rememberCardRevealState
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.utils.CardLayerItem
import com.haooz.chedule.ui.utils.CourseCardCaptureRegistry
import com.haooz.chedule.ui.utils.CourseCardShot
import com.haooz.chedule.ui.utils.CourseCardSource
import com.haooz.chedule.ui.utils.captureCourseCards
import com.haooz.chedule.ui.utils.cardLayerOrder
import com.haooz.chedule.ui.utils.courseCardCapture
import com.haooz.chedule.ui.utils.rememberCourseCardCapture
import com.haooz.chedule.ui.utils.rememberCourseCardCaptures
import com.haooz.chedule.ui.utils.screenWidthDp
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.Add
import com.haooz.nexioui.icon.extended.ChevronBackward
import com.haooz.nexioui.icon.extended.More
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.motion.OobeCubicOutEasing
import com.haooz.nexioui.motion.OobeQuartOutEasing
import com.haooz.nexioui.navigationback.NavigationBackHandlerFor
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.LayerBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberCombinedBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.shape.Continuity
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import com.haooz.softglass.shape.toPath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// ── 对外接口 ─────────────────────────────────────────────────────────

/** 展开态时间轴样式 */
enum class ExpandAxisMode { SECTION, TIMELINE }

/** 展开请求 */
data class CourseExpandRequest(
    val courses: List<Course>,
    /** 点按瞬间的屏幕矩形 */
    val anchor: Rect,
    val viewingWeek: Int,
    /** 每张卡的屏幕位置 */
    val sourceAnchors: Map<String, Rect> = emptyMap(),
    /** 每张卡自己的截图 */
    val cardShots: Map<String, CourseCardShot> = emptyMap(),
    /** 源界面绘制顺序（从底到顶） */
    val sourceLayerOrder: List<String> = emptyList(),
    val sourceCornerRadius: Dp = 10.dp,
    val axisMode: ExpandAxisMode = ExpandAxisMode.SECTION,
    val cardContentAlignment: CardContentAlignment = CardContentAlignment.CENTER_CENTER,
    /** 非空时这些卡是日程（键 = 卡片 id = 日程 id）：详情按日程语义渲染。用 Map 是因为一摞里可能有多条。 */
    val agendas: Map<String, AgendaItem> = emptyMap(),
) {
    /** 这张卡对应的日程（课程卡返回 null） */
    fun agendaOf(courseId: String): AgendaItem? = agendas[courseId]
}

/** 下层主内容的模糊半径（dp） */
internal const val ExpandOverlayBlurDp = 12f

/**
 * 日程 → 展开卡的版式载体：只借 [Course] 的字段与配色管线，不写回课程仓库。
 *
 * id 沿用日程自己的（截图注册表按 id 索引，形变起点才对得上），周次填当前查看周以免灰化。
 */
internal fun AgendaItem.toExpandCourse(viewingWeek: Int): Course = Course(
    id = id,
    name = title,
    classroom = location,
    // 备注在详情里单独成块，教师位留空，否则同一段文字会出现两次
    teacher = "",
    dayOfWeek = 1,
    startSection = 1,
    endSection = 1,
    startWeek = viewingWeek,
    endWeek = viewingWeek,
    weekType = Course.WEEK_TYPE_ALL,
    colorRes = if (color != AgendaItem.NO_COLOR) color else Course.courseColors.first(),
    isCustomTime = true,
    customStartTime = startTime,
    customEndTime = endTime,
)

/**
 * 展开时一起摊开的一摞卡：点中的那张在首位（形变从它起）。
 */
internal data class ExpandCardChain(
    val courses: List<Course>,
    /** 源界面绘制顺序（从底到顶） */
    val sourceOrder: List<String>,
)

/**
 * 把「同一时刻叠着的一摞」摊成一条链：课程与日程按时间区间混算，不分类型。
 */
internal fun buildExpandCardChain(
    target: Course,
    courses: List<Course>,
    agenda: List<AgendaItem>,
    week: Int,
    sectionTimes: Map<Int, String>,
): ExpandCardChain {
    CourseTimeResolver.minuteRange(target, sectionTimes)
        ?: return ExpandCardChain(listOf(target), listOf(target.id))

    fun startOf(course: Course) =
        CourseTimeResolver.minuteRange(course, sectionTimes)?.first ?: 0

    val candidates = buildList {
        courses.forEach { course ->
            if (course.id != target.id &&
                CourseTimeResolver.minuteRange(course, sectionTimes) != null
            ) {
                add(course)
            }
        }
        agenda.forEach { item ->
            if (item.id != target.id && item.minuteRange() != null) {
                add(item.toExpandCourse(week))
            }
        }
    }

    val group = mutableListOf<Course>()
    val visited = mutableSetOf(target.id)
    val queue = mutableListOf(target)
    var head = 0
    while (head < queue.size) {
        val current = queue[head++]
        candidates.forEach { other ->
            if (other.id in visited) return@forEach
            if (CourseTimeResolver.timeOverlaps(current, other, sectionTimes)) {
                visited += other.id
                group += other
                queue += other
            }
        }
    }

    val rest = group.sortedWith(compareBy({ startOf(it) }, { it.id }))
    val all = listOf(target) + rest
    val order = cardLayerOrder(
        all.map { course ->
            val range = CourseTimeResolver.minuteRange(course, sectionTimes)
            CardLayerItem(
                id = course.id,
                startMinute = range?.first ?: startOf(course),
                endMinute = range?.second ?: (startOf(course) + 45),
                isActive = course.isActiveInWeek(week),
            )
        }
    )
    return ExpandCardChain(all, order)
}

// ── 时长与常量 ───────────────────────────────────────────────────────

private const val ExpandInDurationMs = 500
private const val ExpandOutDurationMs = 280

/** 逐卡错落步长 */
private const val CardStaggerStep = 0.1f

/** 切页与单卡错落共用缓动 */
private val PageSwitchEasing = OobeQuartOutEasing

/** 单卡切页时长 */
private const val PageSwitchDurationMs = 520
private const val PageSwitchDurationYMs = 340
private const val PageSwitchBackDurationMs = 340
private const val PageSwitchBackDurationYMs = 520

/** 无像素卡退场缩放比例 */
private const val ExitShrinkTo = 0.4f

/** 源卡像素淡完的进度 */
private const val SnapshotFadeEnd = 0.5f
private const val StageShotFadeEnd = 0.42f

/** 列表宽卡圆角 */
private val TargetCornerRadius = 20.dp
/** 并排窄卡圆角 */
private val OverlapCardCornerRadius = 16.dp
/** 并排列最小宽度 */
private val OverlapCardMinWidth = 84.dp

/** 平板并排卡最小宽度 */
private val OverlapCardMinWidthTablet = 120.dp

/** 左侧时间列宽度 */
private val OverlapAxisWidth = 36.dp

private val OverlapStageStartPad = 18.dp
private val OverlapStageEndPad = 16.dp
private val OverlapCardGap = 10.dp

/** 裁切区上下预留的飞行余量 */
private val OverlapFlightPad = 160.dp

/** 并排态纵向比例（45 分钟 = 100dp） */
private val OverlapSectionHeight = 100.dp
private const val OverlapSectionMinutes = 45

/** 每分钟纵向长度（dp/分钟） */
private val OverlapMinuteHeight = OverlapSectionHeight / OverlapSectionMinutes.toFloat()

/** 底部按钮的占位高度 */
private val FabReserve = 124.dp

/** 星期标题距顶部留白 */
private val OverlapHeaderTopSpace = 32.dp

private val AddButtonSize = 56.dp
private val AddButtonIconSize = 26.dp
/** 返回按钮与加号的间距 */
private val ActionButtonGap = 12.dp

/** 无截图卡入场上浮位移 */
private val RevealLiftDp = 12.dp

/** 课程详情全屏浮层的高光描边倍率：厚度与方向光都比网格卡 ×1.2，其它材质参数不动。 */
private const val DETAIL_RIM_GAIN = 1.2f

private const val MinutesPerDay = 24 * 60

// ── 浮层入口 ─────────────────────────────────────────────────────────

/** 课程卡展开浮层 */
@Composable
internal fun CourseExpandOverlay(
    request: CourseExpandRequest,
    onDismiss: () -> Unit,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)? = null,
    /** 底部加号 */
    onAdd: ((Course) -> Unit)? = null,
    onProgress: suspend (Float) -> Unit = {},
    /** 实时录制采样层 */
    glassBackdrop: GlassBackdrop? = null,
    /** 玻璃样式，需 [glassBackdrop] 非空 */
    glassStyle: SoftGlassStyle? = null,
    /** 无壁纸时的垫底色 */
    glassBacking: Color? = null,
    glassTintAlpha: Float = 0.12f,
    glassSurfaceAlpha: Float = 0.34f,
    glassBlurSigmaPx: Float = 20f,
    /** 深浅色跟随页面/浮层 */
    isDark: Boolean = false,
    /** 按钮采样用的页面层 */
    addButtonBackdrop: GlassBackdrop,
    /** 浮层自己这层的录制层（压暗 + 大卡） */
    recordBackdrop: LayerBackdrop? = null,
    /** 节次号 -> "HH:mm-HH:mm" */
    sectionTimes: Map<Int, String> = emptyMap(),
) {
    val courses = request.courses
    if (courses.isEmpty()) return

    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(0f) }
    val trans = remember { Animatable(0f) }
    val leadId = courses.first().id
    val overlapEntries = remember(request, sectionTimes) { buildOverlapEntries(request, sectionTimes) }
    // 日程与课程同一规则：同一时段叠着的卡先摊开，再进详情
    val hasOverlapPage = overlapEntries.size >= 2 &&
        overlapEntries.any { it.course.id == leadId }
    val page = remember { Animatable(if (hasOverlapPage) 0f else 1f) }
    val pageY = remember { Animatable(if (hasOverlapPage) 0f else 1f) }

    var closing by remember { mutableStateOf(false) }
    var addAfterClose by remember { mutableStateOf<Course?>(null) }
    var pageTransition by remember { mutableStateOf<Job?>(null) }
    var pageTransitionSeq by remember { mutableIntStateOf(0) }
    var handoffShots by remember { mutableStateOf<Map<String, CourseCardShot>>(emptyMap()) }
    var handoffFroms by remember { mutableStateOf<Map<String, Rect>>(emptyMap()) }
    var snapshotTarget by remember { mutableStateOf<Rect?>(null) }
    var listTarget by remember { mutableStateOf<Rect?>(null) }
    val overlapRects = remember { mutableStateMapOf<String, Rect>() }
    val overlapCaptures = rememberCourseCardCaptures()
    val submitAdd by rememberUpdatedState(onAdd)

    // 切换进度取两轴更慢者
    val pageOverall by remember(page, pageY) {
        derivedStateOf { minOf(page.value, pageY.value) }
    }
    val showAdd by remember(pageOverall) { derivedStateOf { pageOverall >= 0.5f } }
    val handedOff by remember(pageOverall, hasOverlapPage) {
        derivedStateOf { hasOverlapPage && pageOverall >= 0.995f }
    }
    // 仅正常起步时切换曲线方向
    var pageLeaving by remember { mutableStateOf(false) }

    val motion = remember(scale, trans, page, pageY, closing, pageLeaving) {
        ExpandMotion(scale, page, pageY, closing, pageLeaving)
    }
    val handoff = remember(handoffShots, handoffFroms) { OverlapHandoff(handoffShots, handoffFroms) }
    // 列表段沿用并排段错落序号
    val overlapOrder = remember(overlapEntries) {
        overlapEntries.withIndex().associate { (index, entry) -> entry.course.id to index }
    }
    val directOrder = remember(courses) {
        courses.withIndex().associate { (index, course) -> course.id to index }
    }
    val listStaggerCount = if (hasOverlapPage) overlapEntries.size else courses.size
    val listStaggerOrder = if (hasOverlapPage) overlapOrder else directOrder

    fun closeOverlay() {
        if (!closing) closing = true
    }

    fun transitionPage(target: Int) {
        if (closing) return
        // 同向连点不重启
        if (page.targetValue == target.toFloat() && pageY.targetValue == target.toFloat()) return
        // 打断时新方向立即接管
        val interrupted = pageTransition?.isActive == true
        if (!interrupted) pageLeaving = target == 0
        pageTransition?.cancel()
        val seq = ++pageTransitionSeq
        pageTransition = scope.launch {
            try {
                if (target == 1) {
                    // 反向复用已有交接素材
                    if (!handoff.active) {
                        val slots = overlapEntries.mapNotNull { overlapRects[it.course.id] }
                        val nearAnchor = if (slots.isEmpty()) {
                            overlapEntries.first().sourceRect
                        } else {
                            Rect(
                                left = slots.minOf { it.left },
                                top = slots.minOf { it.top },
                                right = slots.maxOf { it.right },
                                bottom = slots.maxOf { it.bottom },
                            )
                        }
                        val captured = captureCourseCards(
                            registry = overlapCaptures,
                            courseIds = overlapEntries.map { it.course.id },
                            nearAnchor = nearAnchor,
                            preferredSource = CourseCardSource.ExpandStage,
                        )
                        handoffFroms = captured.mapValues { (id, shot) -> overlapRects[id] ?: shot.rect }
                        handoffShots = captured
                    }
                } else if (!interrupted) {
                    withFrameNanos { }
                }
                val xDuration = if (target == 1) PageSwitchDurationMs else PageSwitchBackDurationMs
                val yDuration = if (target == 1) PageSwitchDurationYMs else PageSwitchBackDurationYMs
                coroutineScope {
                    launch {
                        pageY.animateTo(
                            target.toFloat(),
                            tween(
                                staggeredDuration(yDuration, listStaggerCount),
                                easing = PageSwitchEasing,
                            ),
                        )
                    }
                    launch {
                        page.animateTo(
                            target.toFloat(),
                            tween(
                                staggeredDuration(xDuration, listStaggerCount),
                                easing = PageSwitchEasing,
                            ),
                        )
                    }
                }
                if (target == 0) {
                    handoffShots = emptyMap()
                    handoffFroms = emptyMap()
                }
            } finally {
                // 仅最新一段可清引用
                if (seq == pageTransitionSeq) pageTransition = null
            }
        }
    }

    fun goBack() {
        if (closing) return
        if (hasOverlapPage &&
            (page.value > 0f || page.targetValue > 0f || handoffShots.isNotEmpty())
        ) {
            transitionPage(0)
        } else {
            closing = true
        }
    }

    fun requestAdd() {
        val add = submitAdd
        if (!closing && add != null) {
            addAfterClose = courses.first()
            closing = true
        }
    }

    NavigationBackHandlerFor(enabled = true, onBackCompleted = { goBack() }, onBackCancelled = {})

    LaunchedEffect(hasOverlapPage) {
        if (!hasOverlapPage) {
            pageTransition?.cancel()
            page.snapTo(1f)
            pageY.snapTo(1f)
        }
    }

    LaunchedEffect(leadId) {
        pageTransition?.cancel()
        closing = false
        addAfterClose = null
        handoffShots = emptyMap()
        handoffFroms = emptyMap()
        page.snapTo(if (hasOverlapPage) 0f else 1f)
        pageY.snapTo(if (hasOverlapPage) 0f else 1f)
        withFrameNanos { }
        scale.snapTo(0f)
        trans.snapTo(0f)
        val duration = staggeredDuration(ExpandInDurationMs, listStaggerCount)
        coroutineScope {
            launch { scale.animateTo(1f, tween(duration, easing = OobeQuartOutEasing)) }
            launch { trans.animateTo(1f, tween(duration, easing = OobeQuartOutEasing)) }
        }
    }

    LaunchedEffect(closing) {
        if (!closing) return@LaunchedEffect
        pageTransition?.cancel()
        handoffShots = emptyMap()
        handoffFroms = emptyMap()
        val duration = staggeredDuration(ExpandOutDurationMs, listStaggerCount)
        coroutineScope {
            launch { scale.animateTo(0f, tween(duration, easing = OobeCubicOutEasing)) }
            launch { trans.animateTo(0f, tween(duration, easing = OobeCubicOutEasing)) }
        }
        addAfterClose?.let { submitAdd?.invoke(it) }
        addAfterClose = null
        onDismiss()
    }

    val reportProgress by rememberUpdatedState(onProgress)
    LaunchedEffect(Unit) {
        snapshotFlow { scale.value }.collect { reportProgress(it) }
    }

    val anchor = request.anchor
    val sourceRadius = request.sourceCornerRadius
    val leadShot = request.cardShots[leadId].pixelShot()
    val sourceRect = leadShot?.rect?.takeIf { it.width > 0f && it.height > 0f } ?: anchor
    // 入场用点按位姿，退场用静止位姿
    val enterRect = anchor.takeIf { it.width > 0f && it.height > 0f } ?: sourceRect
    val morphable = leadShot != null && sourceRect.width > 0f && sourceRect.height > 0f
    // 全屏详情卡的高光描边比网格卡 ×1.2：edgeWidth 决定描边厚度，两档方向光决定亮度
    val detailGlassStyle = remember(glassStyle) {
        glassStyle?.copy(
            edgeWidth = glassStyle.edgeWidth * DETAIL_RIM_GAIN,
            lightIntensity = glassStyle.lightIntensity * DETAIL_RIM_GAIN,
            lightOppositeIntensity = glassStyle.lightOppositeIntensity * DETAIL_RIM_GAIN,
        )
    }
    // 并排卡与列表卡共用同一份提亮后的描边样式，切页时不能跳档
    val (compactGlass, glass) = remember(
        glassBackdrop, detailGlassStyle, glassBacking, glassTintAlpha,
        glassSurfaceAlpha, glassBlurSigmaPx, isDark,
    ) {
        fun build(radius: Float) = courseGlass(
            cornerRadius = radius,
            backdrop = glassBackdrop,
            style = detailGlassStyle,
            tintAlpha = glassTintAlpha,
            surfaceAlpha = glassSurfaceAlpha,
            blurSigmaPx = glassBlurSigmaPx,
            solidBacking = glassBacking,
            isDark = isDark,
        )
        build(OverlapCardCornerRadius.value) to build(TargetCornerRadius.value)
    }

    val dimColor = if (isDark) Color(0xFF2C2C2C) else Color.Black
    // 按钮放在录制层外，避免玻璃自采样
    val overlayRecordLayer = recordBackdrop ?: rememberLayerBackdrop()
    val actionButtonBackdrop = rememberCombinedBackdrop(addButtonBackdrop, overlayRecordLayer)
    val listScroll = rememberScrollState()
    // 滚动状态须由浮层持有，底板卸载不丢
    val overlapVerticalScroll = rememberScrollState()
    val overlapHorizontalScroll = rememberScrollState()
    // 时间轴几何，供最上层重绘
    var axisHostLayout by remember { mutableStateOf<OverlapLayout?>(null) }
    var axisHostRect by remember { mutableStateOf(Rect.Zero) }
    var axisHostStartPad by remember { mutableStateOf(OverlapStageStartPad) }
    // 量化可见量作 key，静止后停录
    val overlayRecordKey = remember(
        (scale.value * 100f).toInt(),
        (page.value * 100f).toInt(),
        (pageY.value * 100f).toInt(),
        (trans.value * 100f).toInt(),
        listScroll.value,
    ) {
        listOf(
            (scale.value * 100f).toInt(),
            (page.value * 100f).toInt(),
            (pageY.value * 100f).toInt(),
            (trans.value * 100f).toInt(),
            listScroll.value,
        )
    }

    // 录制层在下，按钮最上层始终可点
    Box(
        modifier = Modifier
            .fillMaxSize()
            .tapToDismiss { closeOverlay() },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(overlayRecordLayer, recordKey = overlayRecordKey),
        ) {
            // 压暗须在录制层内
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(dimColor.copy(alpha = (scale.value * 0.5f).coerceIn(0f, 0.5f)))
                    },
            )

            // 首帧由源卡像素顶住
            if (leadShot != null && !hasOverlapPage && enterRect.width > 0f) {
                SourceCardShot(
                    shot = leadShot,
                    rect = enterRect,
                    radius = sourceRadius,
                    alpha = { if (snapshotTarget == null) 1f else 0f },
                )
            }

            if (hasOverlapPage && !handedOff) {
                OverlapStage(
                    entries = overlapEntries,
                    viewingWeek = request.viewingWeek,
                    sourceCornerRadius = sourceRadius,
                    motion = motion,
                    overlapRects = overlapRects,
                    captureRegistry = overlapCaptures,
                    morphing = handoff.active,
                    isDark = isDark,
                    axisMode = request.axisMode,
                    cardContentAlignment = request.cardContentAlignment,
                    sectionTimes = sectionTimes,
                    compactGlass = compactGlass,
                    verticalScroll = overlapVerticalScroll,
                    horizontalScroll = overlapHorizontalScroll,
                    onCardMeasured = { id, rect ->
                        overlapRects[id] = rect
                        if (handoff.active) handoffFroms = handoffFroms + (id to rect)
                        if (id == leadId) snapshotTarget = rect
                    },
                    onAxisHost = { axisLayout, axisRect, axisStartPad ->
                        axisHostLayout = axisLayout
                        axisHostRect = axisRect
                        axisHostStartPad = axisStartPad
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        // 静止按 showAdd 换层，形变期列表在上
                        .zIndex(if (showAdd || handoff.active) 0f else 1f)
                        .inactiveStageShield(active = !showAdd, onBlankTap = { closeOverlay() }),
                )
            }

            CourseListStage(
                request = request,
                motion = motion,
                glass = glass,
                leadId = leadId,
                leadSourceRect = sourceRect,
                leadEnterRect = enterRect,
                morphable = morphable,
                handoff = handoff,
                staggerCount = listStaggerCount,
                staggerOrder = listStaggerOrder,
                interactive = showAdd,
                firstTarget = listTarget,
                sectionTimes = sectionTimes,
                scrollState = listScroll,
                onLeadMeasured = { rect ->
                    listTarget = rect
                    snapshotTarget = rect
                },
                onBlankTap = { closeOverlay() },
                onNoteSave = onNoteSave,
                onEdit = onEdit,
                modifier = Modifier.zIndex(if (showAdd || handoff.active) 1f else 0f),
            )
        }

        // 按底板矩形在最上层重绘时间轴
        val axisLayout = axisHostLayout
        if (handoff.active && !handedOff && axisLayout != null && axisHostRect.width > 0f) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            axisHostRect.left.roundToInt(),
                            axisHostRect.top.roundToInt(),
                        )
                    }
                    .zIndex(2f),
            ) {
                OverlapTimeAxis(
                    layout = axisLayout,
                    axisMode = request.axisMode,
                    modifier = Modifier.timeAxisPlacement(
                        startPad = axisHostStartPad,
                        height = axisLayout.contentHeight,
                        motion = motion,
                    ),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(2f)
                .padding(bottom = 56.dp)
                .imePadding()
                .graphicsLayer { alpha = scale.value },
            contentAlignment = Alignment.BottomCenter,
        ) {
            ExpandActionButton(
                motion = motion,
                showAdd = showAdd,
                hasOverlapPage = hasOverlapPage,
                onMore = { transitionPage(1) },
                onAdd = { requestAdd() },
                onBack = { goBack() },
                backdrop = actionButtonBackdrop,
                iconTint = NexioTheme.colorScheme.onSurfaceContainer.copy(alpha = 0.8f),
            )
        }
    }
}

// ── 列表段：整槽课程 ─────────────────────────────────────────────────

/** 整槽课程列表 */
@Composable
private fun CourseListStage(
    request: CourseExpandRequest,
    motion: ExpandMotion,
    glass: CourseInfoGlass?,
    leadId: String,
    leadSourceRect: Rect,
    leadEnterRect: Rect,
    morphable: Boolean,
    handoff: OverlapHandoff,
    /** 错落卡片数 */
    staggerCount: Int,
    /** 课程 id → 并排段序号 */
    staggerOrder: Map<String, Int>,
    interactive: Boolean,
    firstTarget: Rect?,
    sectionTimes: Map<Int, String>,
    /** 由浮层持有，随滚动重录 */
    scrollState: ScrollState,
    onLeadMeasured: (Rect) -> Unit,
    onBlankTap: () -> Unit,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val layerIndex = remember(request.sourceLayerOrder) {
        request.sourceLayerOrder.withIndex().associate { (index, id) -> id to index }
    }
    val courses = remember(request.courses, request.viewingWeek, sectionTimes, layerIndex) {
        request.courses.sortedWith(
            compareBy<Course> { if (it.isActiveInWeek(request.viewingWeek)) 0 else 1 }
                .thenBy { CourseTimeResolver.startMinutes(it, sectionTimes) ?: (it.startSection * 60) }
                .thenByDescending { layerIndex[it.id] ?: Int.MIN_VALUE }
                .thenBy { it.id }
        )
    }
    // 列表段的冲突描边按「学期内任一周有交集」算，与并排段（只认本周）不同口径：
    // 这里是长期提示——第 14 周点开概率论，仍该看到它和只在第 13 周出现的课撞过。
    val conflictIds = remember(request.courses, sectionTimes) {
        request.courses.filter { course ->
            request.courses.any { other ->
                other.id != course.id &&
                    CourseTimeResolver.timeOverlaps(course, other, sectionTimes) &&
                    CourseTimeResolver.weeksIntersect(course, other)
            }
        }.mapTo(mutableSetOf()) { it.id }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            // 键盘弹出时抬高可视区
            .imePadding()
            .inactiveStageShield(active = interactive, onBlankTap = onBlankTap),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val viewportHeight = maxHeight
            // 与并排段共用左侧淡出，仅形变期挂载
            val fadeInset = stageFadeInset(overlapContentStartPad())
            val fadeMask = if (handoff.active) {
                Modifier.leftFadeMask(motion, fadeInset, tablet = isTabletWidth())
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(fadeMask)
                    .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove)
                    .verticalScroll(scrollState),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .heightIn(min = viewportHeight)
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                ) {
                    Spacer(modifier = Modifier.height(80.dp))
                    courses.forEachIndexed { index, course ->
                        key(course.id) {
                            ExpandedCourseCard(
                                course = course,
                                request = request,
                                index = index,
                                layerZ = (layerIndex[course.id] ?: -index).toFloat(),
                                staggerIndex = staggerOrder[course.id]
                                    ?: (staggerCount - 1).coerceAtLeast(0),
                                staggerCount = staggerCount,
                                motion = motion,
                                leadId = leadId,
                                leadSourceRect = leadSourceRect,
                                leadEnterRect = leadEnterRect,
                                morphable = morphable,
                                handoff = handoff,
                                firstTarget = firstTarget,
                                glass = glass?.withConflict(course.id in conflictIds) {
                                    if (motion.closing) {
                                        (motion.scale.value / 0.3f).coerceIn(0f, 1f)
                                    } else {
                                        motion.scale.value
                                    }
                                },
                                onLeadMeasured = onLeadMeasured,
                                onNoteSave = onNoteSave,
                                onEdit = onEdit,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(140.dp))
                }
            }
        }
    }
}

/** 一张展开卡 */
@Composable
private fun ExpandedCourseCard(
    course: Course,
    request: CourseExpandRequest,
    index: Int,
    /** 源界面绘制层级 */
    layerZ: Float,
    /** 并排段序号 */
    staggerIndex: Int,
    staggerCount: Int,
    motion: ExpandMotion,
    leadId: String,
    leadSourceRect: Rect,
    leadEnterRect: Rect,
    morphable: Boolean,
    handoff: OverlapHandoff,
    firstTarget: Rect?,
    glass: CourseInfoGlass?,
    onLeadMeasured: (Rect) -> Unit,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)?,
) {
    val density = LocalDensity.current
    var cardRect by remember { mutableStateOf<Rect?>(null) }
    val isLead = course.id == leadId
    val handoffShot = handoff.shotOf(course.id)
    val handoffFrom = handoff.fromOf(course.id)
    val handoffActive = handoffShot != null && handoffFrom != null

    val exitShot = if (motion.closing) request.cardShots[course.id] else null
    val exitAnchor = request.sourceAnchors[course.id].usable() ?: leadSourceRect
    val enterShot = if (motion.closing) {
        null
    } else {
        request.cardShots[course.id].pixelShot()
    }
    // 被点卡以按压位姿起步
    val enterFrom = when {
        isLead -> leadEnterRect
        else -> request.sourceAnchors[course.id].usable()
            ?: enterShot?.rect.usable()
            ?: leadEnterRect
    }
    // 退场统一沿首卡位收拢
    val leadAnchor = request.sourceAnchors[leadId].usable() ?: request.anchor

    val mode = when {
        motion.closing && (isLead || exitShot != null) -> CardMode.MorphOut
        motion.closing -> CardMode.Collapse
        handoffActive -> CardMode.OverlapToList
        handoff.active -> CardMode.Reveal
        enterShot != null -> CardMode.MorphIn
        else -> CardMode.Reveal
    }

    // 每卡仅延迟起步，单卡时长不变
    val cardPage = rememberPageProgress(
        driver = motion.page,
        leaving = motion.pageLeaving,
        index = staggerIndex,
        cardCount = staggerCount,
    )
    val cardPageY = rememberPageProgress(
        driver = motion.pageY,
        leaving = motion.pageLeaving,
        index = staggerIndex,
        cardCount = staggerCount,
    )
    val cardScale = rememberSpreadProgress(
        driver = motion.scale,
        closing = motion.closing,
        index = staggerIndex,
        cardCount = staggerCount,
    )
    val cardMotion = CardMotion(
        closing = motion.closing,
        pageLeaving = motion.pageLeaving,
        page = cardPage,
        pageY = cardPageY,
        progress = cardScale,
        trans = cardScale,
    )
    // 切页开始才播入场，两轴回位才收起
    val listStageOpen by remember(motion.page, motion.pageY) {
        derivedStateOf { minOf(motion.page.value, motion.pageY.value) > 0.001f }
    }
    val morphingOuter = mode == CardMode.OverlapToList
    val morphClip = if (morphingOuter && handoffFrom != null) {
        cardClipShape(
            density = density,
            progressX = { cardMotion.page.value },
            progressY = { cardMotion.pageY.value },
            anchorWidth = handoffFrom.width,
            anchorHeight = handoffFrom.height,
            sourceRadius = OverlapCardCornerRadius,
            targetRadius = TargetCornerRadius,
            splitAxes = true,
        )
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .conflictOutlineIf(
                enabled = glass?.hasConflict == true && morphingOuter,
                density = density,
                visualRect = {
                    val base = cardRect
                    if (base == null || handoffFrom == null || motion.closing) {
                        null
                    } else {
                        morphVisualRect(
                            base = base,
                            from = handoffFrom,
                            progressX = cardMotion.page.value,
                            progressY = cardMotion.pageY.value,
                        )
                    }
                },
                visualRadiusPx = {
                    with(density) {
                        (OverlapCardCornerRadius +
                            (TargetCornerRadius - OverlapCardCornerRadius) *
                            cardMotion.page.value.coerceIn(0f, 1f)).toPx()
                    }
                },
                alpha = {
                    (glass?.conflictAlpha() ?: 0f) *
                        (1f - snapshotAlphaAt(cardMotion.page.value))
                },
            )
            .zIndex(layerZ)
            .onGloballyPositioned { coords ->
                val rect = coords.rootRect()
                cardRect = rect
                if (isLead) onLeadMeasured(rect)
            }
            .graphicsLayer {
                if (morphingOuter) {
                    val base = cardRect
                    if (base == null || handoffFrom == null || morphClip == null ||
                        base.width <= 0f || base.height <= 0f
                    ) {
                        alpha = 0f
                        return@graphicsLayer
                    }
                    val px = cardMotion.page.value.coerceIn(0f, 1f)
                    val py = cardMotion.pageY.value.coerceIn(0f, 1f)
                    val geometry = morphGeometry(
                        width = size.width,
                        height = size.height,
                        anchorWidth = handoffFrom.width,
                        anchorHeight = handoffFrom.height,
                        progressX = px,
                        progressY = py,
                    )
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                    scaleX = geometry.scale
                    scaleY = geometry.scale
                    translationX = (handoffFrom.center.x - base.center.x) * (1f - px)
                    translationY = (handoffFrom.center.y - base.center.y) * (1f - py)
                    shape = morphClip
                    clip = true
                    alpha = 1f
                } else {
                    // RevealCard 自带在场度，外层 alpha 留 1
                    alpha = if (mode == CardMode.Reveal && !motion.closing) {
                        1f
                    } else {
                        cardMotion.page.value.coerceIn(0f, 1f)
                    }
                }
            }
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        when (mode) {
            CardMode.MorphOut -> MorphCard(
                course = course,
                viewingWeek = request.viewingWeek,
                anchor = exitAnchor,
                target = cardRect ?: firstTarget,
                shot = exitShot,
                sourceRadius = request.sourceCornerRadius,
                motion = cardMotion,
                glass = glass,
                onNoteSave = onNoteSave,
                onEdit = onEdit,
                agenda = request.agendaOf(course.id),
            )

            CardMode.Collapse -> RevealCard(
                course = course,
                viewingWeek = request.viewingWeek,
                index = index,
                motion = cardMotion,
                visible = false,
                morphAnchor = leadAnchor,
                firstTarget = cardRect ?: firstTarget,
                glass = glass,
                onNoteSave = onNoteSave,
                onEdit = onEdit,
                agenda = request.agendaOf(course.id),
            )

            CardMode.OverlapToList -> {
                CourseInfoCard(
                    course = course,
                    viewingWeek = request.viewingWeek,
                    onNoteSave = { week, text -> onNoteSave(course, week, text) },
                    onEdit = onEdit,
                    glass = glass,
                    modifier = Modifier.fillMaxWidth(),
                    agenda = request.agendaOf(course.id),
                )
                Canvas(modifier = Modifier.matchParentSize()) {
                    val shot = handoffShot ?: return@Canvas
                    val from = handoffFrom ?: return@Canvas
                    val px = cardMotion.page.value.coerceIn(0f, 1f)
                    val py = cardMotion.pageY.value.coerceIn(0f, 1f)
                    val geometry = morphGeometry(
                        width = size.width,
                        height = size.height,
                        anchorWidth = from.width,
                        anchorHeight = from.height,
                        progressX = px,
                        progressY = py,
                    )
                    drawMorphMask(
                        shot = shot,
                        dst = geometry.clip,
                        alpha = snapshotAlphaAt(px),
                        outerScale = geometry.scale,
                    )
                }
            }

            CardMode.MorphIn -> MorphCard(
                course = course,
                viewingWeek = request.viewingWeek,
                anchor = enterFrom,
                // 仅用自身实测位，不用兜底
                target = cardRect,
                shot = enterShot,
                sourceRadius = request.sourceCornerRadius,
                motion = cardMotion,
                glass = glass,
                onNoteSave = onNoteSave,
                onEdit = onEdit,
                agenda = request.agendaOf(course.id),
            )

            CardMode.Reveal -> RevealCard(
                course = course,
                viewingWeek = request.viewingWeek,
                index = index,
                motion = cardMotion,
                visible = listStageOpen,
                morphAnchor = if (morphable) leadAnchor else null,
                firstTarget = cardRect ?: firstTarget,
                glass = glass,
                onNoteSave = onNoteSave,
                onEdit = onEdit,
                agenda = request.agendaOf(course.id),
            )
        }
    }
}

/** 展开卡呈现方式 */
private enum class CardMode {
    /** 整卡形变回源卡 */
    MorphOut,

    /** 原地缩小淡出 */
    Collapse,

    /** 并排窄卡 → 列表宽卡 */
    OverlapToList,

    /** 源卡像素 → 列表卡 */
    MorphIn,

    /** 放大上浮淡入 */
    Reveal,
}

/** 无素材卡片 */
@Composable
private fun RevealCard(
    course: Course,
    viewingWeek: Int,
    index: Int,
    motion: CardMotion,
    /** 是否呈现 */
    visible: Boolean,
    morphAnchor: Rect?,
    firstTarget: Rect?,
    glass: CourseInfoGlass?,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)?,
    /** 非空：详情按日程展示 */
    agenda: AgendaItem? = null,
) {
    val reveal = rememberCardRevealState(visible = visible, index = index - 1)
    val collapsing = motion.closing && morphAnchor != null && firstTarget != null
    val animating = reveal.isAnimating || motion.closing
    // 退场时平方加速
    val present: () -> Float = {
        val base = minOf(reveal.value, motion.page.value).coerceIn(0f, 1f)
        if (motion.pageLeaving) base * base else base
    }
    // 按阈值重组，避免逐帧组合
    val staging by remember(motion.page) { derivedStateOf { motion.page.value < 0.999f } }
    val active = collapsing || animating || staging

    val density = LocalDensity.current
    val liftPx = with(density) { RevealLiftDp.toPx() }
    val radiusPx = with(density) { TargetCornerRadius.toPx() }
    var nodeSize by remember { mutableStateOf(IntSize.Zero) }

    val frame: () -> RevealFrame = if (morphAnchor != null && firstTarget != null && motion.closing) {
        {
            collapseFrame(
                anchor = morphAnchor,
                target = firstTarget,
                progress = motion.progress.value,
                trans = motion.trans.value,
            )
        }
    } else {
        { revealFrame(present(), liftPx) }
    }
    // 描边与图层共用同一帧
    val outlineRect: () -> Rect? = {
        val width = nodeSize.width.toFloat()
        val height = nodeSize.height.toFloat()
        if (width < 1f || height < 1f) {
            null
        } else {
            val f = frame()
            Rect(
                left = width / 2f + f.dx - width * f.scale / 2f,
                top = height / 2f + f.dy - height * f.scale / 2f,
                right = width / 2f + f.dx + width * f.scale / 2f,
                bottom = height / 2f + f.dy + height * f.scale / 2f,
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .conflictOutlineIf(
                enabled = glass?.hasConflict == true,
                density = density,
                visualRect = outlineRect,
                visualRadiusPx = { radiusPx },
                alpha = {
                    val fade = if (active && !collapsing) present() else 1f
                    (glass?.conflictAlpha() ?: 0f) * fade
                },
            )
            .onSizeChanged { nodeSize = it }
            .then(
                if (active) {
                    Modifier.graphicsLayer {
                        val f = frame()
                        alpha = f.alpha
                        translationX = f.dx
                        translationY = f.dy
                        scaleX = f.scale
                        scaleY = f.scale
                    }
                } else {
                    Modifier
                }
            ),
    ) {
        CourseInfoCard(
            course = course,
            viewingWeek = viewingWeek,
            onNoteSave = { week, text -> onNoteSave(course, week, text) },
            onEdit = onEdit,
            glass = glass,
            agenda = agenda,
        )
    }
}

/** 形变主体 */
@Composable
private fun MorphCard(
    course: Course,
    viewingWeek: Int,
    anchor: Rect,
    target: Rect?,
    /** 源卡像素（可为空） */
    shot: CourseCardShot?,
    sourceRadius: Dp,
    motion: CardMotion,
    glass: CourseInfoGlass?,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)?,
    /** 非空：详情按日程展示 */
    agenda: AgendaItem? = null,
) {
    val density = LocalDensity.current
    val clipShape = cardClipShape(
        density = density,
        progressX = { motion.progress.value },
        progressY = { motion.progress.value },
        anchorWidth = anchor.width,
        anchorHeight = anchor.height,
        sourceRadius = sourceRadius,
        targetRadius = TargetCornerRadius,
    )
    val frame: () -> MorphFrame? = {
        target?.let { morphFrame(anchor, it, motion.progress.value, motion.trans.value) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .conflictOutlineIf(
                enabled = glass?.hasConflict == true,
                density = density,
                visualRect = {
                    if (target == null) null else frame()?.visualRect(target)
                },
                visualRadiusPx = {
                    with(density) {
                        (sourceRadius + (TargetCornerRadius - sourceRadius) *
                            motion.progress.value.coerceIn(0f, 1f)).toPx()
                    }
                },
                alpha = { glass?.conflictAlpha() ?: 0f },
            )
            .graphicsLayer {
                shape = clipShape
                clip = true
                val f = frame()
                if (f == null) {
                    alpha = 0f
                    return@graphicsLayer
                }
                transformOrigin = TransformOrigin(0.5f, 0.5f)
                scaleX = f.scale
                scaleY = f.scale
                translationX = f.dx
                translationY = f.dy
            },
    ) {
        CourseInfoCard(
            course = course,
            viewingWeek = viewingWeek,
            onNoteSave = { week, text -> onNoteSave(course, week, text) },
            onEdit = onEdit,
            glass = glass,
            agenda = agenda,
        )
        Canvas(modifier = Modifier.matchParentSize()) {
            val sourceShot = shot ?: return@Canvas
            val alpha = snapshotAlphaAt(motion.progress.value)
            if (alpha <= 0.001f) return@Canvas
            val f = frame() ?: return@Canvas
            drawCardShotInto(shot = sourceShot, dst = f.clip, alpha = alpha)
        }
    }
}

// ── 并排段：冲突卡摊开 ───────────────────────────────────────────────

/** 并排段的一门课，endMinute 可跨 24:00 */
private data class OverlapEntry(
    val course: Course,
    val startMinute: Int,
    val endMinute: Int,
    /** 课表原位 */
    val sourceRect: Rect,
    /** 入场起点 */
    val enterRect: Rect = sourceRect,
    val sourceShot: CourseCardShot?,
    /** 源界面绘制层级 */
    val layer: Int,
    /** 非空：这张卡是日程（窄卡也画日期徽标与竖条） */
    val agenda: AgendaItem? = null,
)

/**
 * 本周真冲突：两张卡**都**在查看周生效，且时间真的相交。
 *
 * 只比时间是不够的 —— 同一格里淡显的"别周的课"和本周课永远叠在一起，
 * 那是「这一格还有别的课」，不是冲突：网格的数字徽标（`TimelineSlot.conflictCount`）
 * 也只数本周有效的课，别周有课只画一个圆点。按时间硬判会让浮层白摊开一屏。
 */
private fun Course.isConflictInWeek(
    other: Course,
    week: Int,
    sectionTimes: Map<Int, String>,
): Boolean = other.id != id &&
    isActiveInWeek(week) &&
    other.isActiveInWeek(week) &&
    CourseTimeResolver.timeOverlaps(this, other, sectionTimes)

/**
 * 挑出本周真冲突的课程，摊成并排段。
 *
 * 与列表段的冲突描边（`conflictIds`，按「学期内任一周有交集」）刻意不同口径：
 * 描红是"这门课学期内撞过别的课"的长期提示，并排是"现在这一格要不要摊开"的即时判定。
 * 非本周的卡不进并排，但仍留在列表里（[buildExpandCardChain] 收的是整摞），
 * 所以它不会凭空蒸发，只是不再抢第一屏。
 */
private fun buildOverlapEntries(
    request: CourseExpandRequest,
    sectionTimes: Map<Int, String>,
): List<OverlapEntry> {
    val courses = request.courses
    if (courses.size < 2) return emptyList()
    val week = request.viewingWeek
    val conflicting = courses.filter { course ->
        courses.any { other -> course.isConflictInWeek(other, week, sectionTimes) }
    }
    if (conflicting.size < 2) return emptyList()
    val layerOrder = request.sourceLayerOrder.ifEmpty { courses.map { it.id } }
    val leadId = courses.firstOrNull()?.id
    val entries = conflicting.mapNotNull { course ->
        val (start, end) = CourseTimeResolver.minuteRange(course, sectionTimes)
            ?: return@mapNotNull null
        val rest = request.cardShots[course.id]?.rect
            ?: request.sourceAnchors[course.id]?.takeIf { it.width > 0f && it.height > 0f }
            ?: request.anchor
        OverlapEntry(
            course = course,
            startMinute = start,
            endMinute = end,
            sourceRect = rest,
            enterRect = if (course.id == leadId &&
                request.anchor.width > 0f && request.anchor.height > 0f
            ) {
                request.anchor
            } else {
                rest
            },
            sourceShot = request.cardShots[course.id],
            layer = layerOrder.indexOf(course.id).takeIf { it >= 0 } ?: conflicting.indexOf(course),
            agenda = request.agendaOf(course.id),
        )
    }
    if (entries.size != conflicting.size) return emptyList()
    return entries.sortedWith(
        compareBy<OverlapEntry> { it.startMinute }
            .thenByDescending { it.layer }
            .thenBy { it.course.id }
    )
}

/** 并排段：冲突卡摊开 */
@Composable
private fun OverlapStage(
    entries: List<OverlapEntry>,
    viewingWeek: Int,
    sourceCornerRadius: Dp,
    motion: ExpandMotion,
    overlapRects: Map<String, Rect>,
    captureRegistry: CourseCardCaptureRegistry,
    morphing: Boolean,
    isDark: Boolean,
    axisMode: ExpandAxisMode,
    cardContentAlignment: CardContentAlignment,
    sectionTimes: Map<Int, String>,
    compactGlass: CourseInfoGlass?,
    verticalScroll: ScrollState,
    horizontalScroll: ScrollState,
    onCardMeasured: (String, Rect) -> Unit,
    onAxisHost: (OverlapLayout, Rect, Dp) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 外侧距离取内容页两倍，不缩窄视口
    val isTablet = isTabletWidth()
    val contentStartPad = overlapContentStartPad()
    val contentEndPad = OverlapStageEndPad + (contentStartPad - OverlapStageStartPad)
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val topInset = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
        val stageHeight = maxHeight
        val layout = overlapLayout(
            entries = entries,
            sectionTimes = sectionTimes,
            axisMode = axisMode,
            cardSpanWidth = maxWidth - (contentStartPad - OverlapStageStartPad) * 2 -
                OverlapStageStartPad - OverlapStageEndPad - OverlapAxisWidth - OverlapCardGap,
            minColumnWidth = if (isTablet) OverlapCardMinWidthTablet else OverlapCardMinWidth,
        )

        Column(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
                val viewportHeight = maxHeight
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove)
                        .verticalScroll(verticalScroll),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = viewportHeight),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Spacer(modifier = Modifier.height(topInset + OverlapHeaderTopSpace))
                        Column(
                            modifier = Modifier
                                .stageAlpha(motion)
                                .padding(start = contentStartPad),
                        ) {
                            Text(
                                text = HolidayStr.weekdays
                                    .getOrNull(entries.first().course.dayOfWeek - 1)
                                    ?.invoke().orEmpty(),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.96f),
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = SchedStr.overlapCoursesN(entries.size),
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.6f),
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        OverlapBoard(
                            layout = layout,
                            entries = entries,
                            viewingWeek = viewingWeek,
                            sourceCornerRadius = sourceCornerRadius,
                            motion = motion,
                            overlapRects = overlapRects,
                            captureRegistry = captureRegistry,
                            morphing = morphing,
                            isDark = isDark,
                            axisMode = axisMode,
                            cardContentAlignment = cardContentAlignment,
                            compactGlass = compactGlass,
                            startPad = contentStartPad,
                            endPad = contentEndPad,
                            horizontalScroll = horizontalScroll,
                            stageHeight = stageHeight,
                            onBoardPlaced = { rect -> onAxisHost(layout, rect, contentStartPad) },
                            onCardMeasured = onCardMeasured,
                        )
                        Spacer(modifier = Modifier.height(FabReserve))
                    }
                }
            }
        }
    }
}

/** 时间轴与并排卡的共同底板 */
@Composable
private fun OverlapBoard(
    layout: OverlapLayout,
    entries: List<OverlapEntry>,
    viewingWeek: Int,
    sourceCornerRadius: Dp,
    motion: ExpandMotion,
    overlapRects: Map<String, Rect>,
    captureRegistry: CourseCardCaptureRegistry,
    morphing: Boolean,
    isDark: Boolean,
    axisMode: ExpandAxisMode,
    cardContentAlignment: CardContentAlignment,
    compactGlass: CourseInfoGlass?,
    startPad: Dp,
    /** 内容右端留白 */
    endPad: Dp,
    horizontalScroll: ScrollState,
    /** 舞台高度，用于撑够裁切区 */
    stageHeight: Dp,
    onCardMeasured: (String, Rect) -> Unit,
    onBoardPlaced: (Rect) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(layout.contentHeight)
            .onGloballyPositioned { coords -> onBoardPlaced(coords.rootRect()) },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .stageAlpha(motion)
                .drawBehind {
                    val lineColor = Color.White.copy(alpha = if (isDark) 0.10f else 0.16f)
                    val left = startPad.toPx()
                    layout.axisLines.forEach { minute ->
                        val y = layout.minuteTop(minute).toPx()
                        if (y >= 0f && y < size.height - 0.5f) {
                            drawLine(lineColor, Offset(left, y), Offset(size.width, y), strokeWidth = 1f)
                        }
                    }
                    drawLine(
                        color = lineColor,
                        start = Offset(left, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 1f,
                    )
                },
        )
        OverlapCardColumns(
            layout = layout,
            entries = entries,
            viewingWeek = viewingWeek,
            sourceCornerRadius = sourceCornerRadius,
            motion = motion,
            overlapRects = overlapRects,
            captureRegistry = captureRegistry,
            morphing = morphing,
            cardContentAlignment = cardContentAlignment,
            compactGlass = compactGlass,
            onCardMeasured = onCardMeasured,
            scrollState = horizontalScroll,
            startInset = stageFadeInset(startPad),
            endInset = endPad,
            modifier = Modifier
                // 只占底板高度，撑高的裁切区不参与布局
                .detachedHeight(layout.contentHeight)
                .fillMaxWidth()
                .requiredHeight(maxOf(stageHeight, layout.contentHeight) + OverlapFlightPad * 2)
                // 上移半个余量，使裁切区上下都能容纳飞行
                .offset(y = -OverlapFlightPad),
        )
        // 时间轴压最上层，形变期由浮层重绘
        if (!morphing) {
            OverlapTimeAxis(
                layout = layout,
                axisMode = axisMode,
                modifier = Modifier.timeAxisPlacement(
                    startPad = startPad,
                    height = layout.contentHeight,
                    motion = motion,
                ),
            )
        }
    }
}

/** 子项可超出该高度绘制，但布局只占 [height]。 */
private fun Modifier.detachedHeight(height: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(
        constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity),
    )
    layout(placeable.width, height.toPx().roundToInt()) {
        placeable.placeRelative(0, 0)
    }
}

/** 并排卡列 */
@Composable
private fun OverlapCardColumns(    layout: OverlapLayout,
    entries: List<OverlapEntry>,
    viewingWeek: Int,
    sourceCornerRadius: Dp,
    motion: ExpandMotion,
    overlapRects: Map<String, Rect>,
    captureRegistry: CourseCardCaptureRegistry,
    morphing: Boolean,
    cardContentAlignment: CardContentAlignment,
    compactGlass: CourseInfoGlass?,
    onCardMeasured: (String, Rect) -> Unit,
    scrollState: ScrollState,
    /** 内容左端起始间距 */
    startInset: Dp,
    /** 内容右端留白 */
    endInset: Dp,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val needsScroll = layout.columnWidth * entries.size +
            OverlapCardGap * (entries.size - 1) > maxWidth - startInset
        Box(
            modifier = Modifier
                .fillMaxSize()
                .leftFadeMask(motion, startInset, tablet = isTabletWidth())
                .scrollEndHaptic(
                    hapticFeedbackType = HapticFeedbackType.TextHandleMove,
                    orientation = Orientation.Horizontal,
                )
                .horizontalScroll(scrollState),
        ) {
            Row(
                modifier = Modifier
                    // 回补裁切区的上移量
                    .offset(y = OverlapFlightPad)
                    .height(layout.contentHeight)
                    // 需无穷宽测量，否则末列被压缩
                    .wrapContentWidth(align = Alignment.Start, unbounded = true),
                horizontalArrangement = Arrangement.spacedBy(OverlapCardGap),
            ) {
                // 左端间距须在滚动内容内
                Spacer(modifier = Modifier.width((startInset - OverlapCardGap).coerceAtLeast(0.dp)))
                entries.forEachIndexed { index, entry ->
                    Box(
                        modifier = Modifier
                            .width(layout.columnWidth)
                            .height(layout.contentHeight)
                            .zIndex(entry.layer.toFloat()),
                    ) {
                        OverlapCourseCard(
                            entry = entry,
                            viewingWeek = viewingWeek,
                            index = index,
                            staggerCount = entries.size,
                            sourceCornerRadius = sourceCornerRadius,
                            motion = motion,
                            morphing = morphing,
                            initialSlot = overlapRects[entry.course.id],
                            captureRegistry = captureRegistry,
                            glass = compactGlass,
                            contentAlignment = cardContentAlignment,
                            onMeasured = { rect -> onCardMeasured(entry.course.id, rect) },
                            modifier = Modifier
                                .offset(y = layout.topOf(entry))
                                .fillMaxWidth()
                                .height(layout.heightOf(entry)),
                        )
                    }
                }
                // 最右保留对称右留白
                if (needsScroll) {
                    Spacer(
                        modifier = Modifier.width(
                            (endInset - OverlapCardGap).coerceAtLeast(0.dp),
                        ),
                    )
                }
            }
        }
    }
}

/** 并排段的一门课 */
@Composable
private fun OverlapCourseCard(
    entry: OverlapEntry,
    viewingWeek: Int,
    index: Int,
    staggerCount: Int,
    sourceCornerRadius: Dp,
    motion: ExpandMotion,
    morphing: Boolean,
    /** 缓存的并排落位 */
    initialSlot: Rect?,
    captureRegistry: CourseCardCaptureRegistry,
    glass: CourseInfoGlass?,
    contentAlignment: CardContentAlignment,
    onMeasured: (Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    var slotRect by remember { mutableStateOf(initialSlot) }
    val density = LocalDensity.current
    val fromRect = if (motion.closing) entry.sourceRect else entry.enterRect
    val cardProgress = rememberSpreadProgress(
        driver = motion.scale,
        closing = motion.closing,
        index = index,
        cardCount = staggerCount,
    )
    val clipShape = cardClipShape(
        density = density,
        progressX = { cardProgress.value },
        progressY = { cardProgress.value },
        anchorWidth = fromRect.width,
        anchorHeight = fromRect.height,
        sourceRadius = sourceCornerRadius,
        targetRadius = OverlapCardCornerRadius,
    )
    val capture = rememberCourseCardCapture(
        courseId = entry.course.id,
        source = CourseCardSource.ExpandStage,
        drawOrder = index,
        registry = captureRegistry,
    )

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val rect = coords.rootRect()
                slotRect = rect
                onMeasured(rect)
            }
            .graphicsLayer {
                val slot = slotRect
                if (slot == null) {
                    alpha = 0f
                    return@graphicsLayer
                }
                val progress = cardProgress.value
                // 用盖满比例，首帧与源卡对齐
                val start = startScaleOf(fromRect, size)
                val scaleNow = start + (1f - start) * progress
                scaleX = scaleNow
                scaleY = scaleNow
                translationX = (fromRect.center.x - slot.center.x) * (1f - progress)
                translationY = (fromRect.center.y - slot.center.y) * (1f - progress)
                shape = clipShape
                clip = true
                transformOrigin = TransformOrigin(0.5f, 0.5f)
                alpha = if (morphing) 0f else 1f
            }
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        Box(modifier = Modifier.fillMaxSize().courseCardCapture(capture)) {
            CourseInfoCard(
                course = entry.course,
                viewingWeek = viewingWeek,
                glass = glass,
                compact = true,
                compactContentAlignment = contentAlignment,
                // 窄卡也要认得出是日程（日期徽标 + 竖条）
                agenda = entry.agenda,
                modifier = Modifier.fillMaxSize(),
            )
        }
        val shot = entry.sourceShot
        if (shot != null) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = (1f - cardProgress.value / StageShotFadeEnd).coerceIn(0f, 1f)
                    },
            ) {
                val start = startScaleOf(fromRect, size)
                val dstWidth = (shot.srcSize.width / start).coerceAtLeast(1f)
                val dstHeight = (shot.srcSize.height / start).coerceAtLeast(1f)
                drawImage(
                    image = shot.bitmap,
                    srcOffset = shot.srcOffset,
                    srcSize = shot.srcSize,
                    dstOffset = IntOffset(
                        ((size.width - dstWidth) * 0.5f).roundToInt(),
                        ((size.height - dstHeight) * 0.5f).roundToInt(),
                    ),
                    dstSize = IntSize(dstWidth.roundToInt(), dstHeight.roundToInt()),
                )
            }
        }
    }
}

/** 节次表刻度 */
private data class SectionMark(
    val label: String,
    val startMinute: Int,
    val endMinute: Int,
)

/** 并排态几何 */
private class OverlapLayout(
    val sectionMarks: List<SectionMark>,
    val axisLines: List<Int>,
    val spanStart: Int,
    val spanEnd: Int,
    val columnWidth: Dp,
    val contentHeight: Dp,
    val minuteTop: (Int) -> Dp,
) {
    fun topOf(entry: OverlapEntry): Dp = minuteTop(entry.startMinute)
    fun heightOf(entry: OverlapEntry): Dp = minuteTop(entry.endMinute) - minuteTop(entry.startMinute)
}

/** 计算并排态几何 */
private fun overlapLayout(
    entries: List<OverlapEntry>,
    sectionTimes: Map<Int, String>,
    axisMode: ExpandAxisMode,
    cardSpanWidth: Dp,
    minColumnWidth: Dp = OverlapCardMinWidth,
): OverlapLayout {
    val spanStart = entries.minOf { it.startMinute }
    val spanEnd = entries.maxOf { it.endMinute }
    val marks = buildSectionMarks(sectionTimes, spanStart, spanEnd)

    val minuteTop: (Int) -> Dp = { OverlapMinuteHeight * (it - spanStart).toFloat() }
    val contentHeight = minuteTop(spanEnd)
    val axisMinutes = if (axisMode == ExpandAxisMode.TIMELINE) {
        hourMarks(spanStart, spanEnd)
    } else {
        marks.flatMap { listOf(it.startMinute, it.endMinute) }
    }
    val axisLines = (listOf(spanStart) + axisMinutes + listOf(spanEnd)).distinct().sorted()
    val columnWidth = maxOf(
        (cardSpanWidth - OverlapCardGap * (entries.size - 1)) / entries.size,
        minColumnWidth,
    )
    return OverlapLayout(
        sectionMarks = marks,
        axisLines = axisLines,
        spanStart = spanStart,
        spanEnd = spanEnd,
        columnWidth = columnWidth,
        contentHeight = contentHeight,
        minuteTop = minuteTop,
    )
}

/** 生成范围内的节次刻度 */
private fun buildSectionMarks(
    sectionTimes: Map<Int, String>,
    spanStart: Int,
    spanEnd: Int,
): List<SectionMark> = sectionTimes.mapNotNull { (section, range) ->
    val parts = range.split("-")
    val start = parts.getOrNull(0)?.trim()?.takeIf { it.isNotEmpty() }?.let(::parseHmMinutes)
        ?: return@mapNotNull null
    val rawEnd = parts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }?.let(::parseHmMinutes)
        ?: return@mapNotNull null
    val end = if (rawEnd <= start) rawEnd + MinutesPerDay else rawEnd
    if (end > spanStart && start < spanEnd) SectionMark(section.toString(), start, end) else null
}.sortedBy { it.startMinute }

/** 分钟数 →「HH:mm」 */
private fun minuteLabel(minutes: Int): String {
    val dayMinutes = ((minutes % MinutesPerDay) + MinutesPerDay) % MinutesPerDay
    val hour = dayMinutes / 60
    val minute = dayMinutes % 60
    return "${if (hour < 10) "0$hour" else hour}:${if (minute < 10) "0$minute" else minute}"
}

/** 整点刻度 */
private fun hourMarks(spanStart: Int, spanEnd: Int): List<Int> = buildList {
    var hour = ((spanStart + 59) / 60) * 60
    while (hour <= spanEnd) {
        add(hour)
        hour += 60
    }
}

/** 左侧时间列 */
@Composable
private fun OverlapTimeAxis(
    layout: OverlapLayout,
    axisMode: ExpandAxisMode,
    modifier: Modifier = Modifier,
) {
    val onSurface = Color.White.copy(alpha = 0.94f)
    val onSurfaceVariant = Color.White.copy(alpha = 0.62f)
    Box(modifier = modifier) {
        if (axisMode == ExpandAxisMode.TIMELINE) {
            hourMarks(layout.spanStart, layout.spanEnd).forEach { hour ->
                Text(
                    text = minuteLabel(hour),
                    fontSize = 13.sp,
                    color = onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.offset(y = layout.minuteTop(hour) + 1.dp).fillMaxWidth(),
                )
            }
        } else {
            layout.sectionMarks.forEach { mark ->
                val startTop = layout.minuteTop(mark.startMinute)
                val bandHeight = (layout.minuteTop(mark.endMinute) - startTop)
                    .coerceAtMost((layout.contentHeight - startTop).coerceAtLeast(0.dp))
                if (bandHeight <= 0.dp) return@forEach
                Column(
                    modifier = Modifier
                        .offset(y = startTop)
                        .fillMaxWidth()
                        .height(bandHeight),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = mark.label,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = minuteLabel(mark.startMinute),
                        fontSize = 11.sp,
                        color = onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = minuteLabel(mark.endMinute),
                        fontSize = 11.sp,
                        color = onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

// ── 底部按钮 ─────────────────────────────────────────────────────────

/** 底部动作按钮（更多 / 加号 / 返回） */
@Composable
private fun ExpandActionButton(
    motion: ExpandMotion,
    showAdd: Boolean,
    hasOverlapPage: Boolean,
    onMore: () -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
    backdrop: GlassBackdrop,
    iconTint: Color,
    modifier: Modifier = Modifier,
) {
    // 无并排段时不显示返回
    val backProgress = if (hasOverlapPage) motion.page.value.coerceIn(0f, 1f) else 0f
    val radius = AddButtonSize + ActionButtonGap
    Box(
        modifier = modifier
            .width(AddButtonSize * 2 + ActionButtonGap)
            .height(AddButtonSize)
            // 单按钮时左移保持居中
            .offset(x = -(radius / 2) * (1f - backProgress)),
        contentAlignment = Alignment.Center,
    ) {
        IconButton(
            onClick = if (showAdd) onAdd else onMore,
            backdrop = backdrop,
            contentDescription = if (showAdd) SchedStr.addCourse() else CommonStr.more(),
            buttonHeight = AddButtonSize,
            // 加号/更多须在上层
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .zIndex(1f),
        ) {
            HandoffIcon(
                icon = NexioIcons.More,
                tint = iconTint,
                motion = motion,
                alpha = { (1f - (it - 0.38f) / 0.24f).coerceIn(0f, 1f) },
            )
            HandoffIcon(
                icon = NexioIcons.Add,
                tint = iconTint,
                motion = motion,
                alpha = { ((it - 0.38f) / 0.24f).coerceIn(0f, 1f) },
            )
        }
        if (backProgress > 0.001f) {
            // 90° 为 6 点方向，180° 为 9 点方向
            val radians = (90.0 + 90.0 * backProgress) * PI / 180.0
            val currentRadius = radius * (0.2f + 0.8f * backProgress)
            val dx = (currentRadius.value.toDouble() * cos(radians)).toFloat().dp
            val dy = (currentRadius.value.toDouble() * sin(radians)).toFloat().dp
            IconButton(
                onClick = onBack,
                backdrop = backdrop,
                contentDescription = CommonStr.back(),
                buttonHeight = AddButtonSize,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = radius / 2 + dx, y = dy)
                    .graphicsLayer {
                        alpha = backProgress
                        scaleX = 0.6f + 0.4f * backProgress
                        scaleY = 0.6f + 0.4f * backProgress
                    },
            ) {
                Icon(
                    imageVector = NexioIcons.ChevronBackward,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier
                        .size(AddButtonIconSize)
                        .offset(x = (-2).dp),
                )
            }
        }
    }
}

/** 交接图标（随切页旋转 90°） */
@Composable
private fun HandoffIcon(
    icon: ImageVector,
    tint: Color,
    motion: ExpandMotion,
    alpha: (Float) -> Float,
) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier
            .size(AddButtonIconSize)
            .graphicsLayer {
                val progress = motion.page.value
                rotationZ = 90f * progress
                this.alpha = alpha(progress)
            },
    )
}

// ── 动画时钟 ─────────────────────────────────────────────────────────

/** 浮层动画时钟 */
@Stable
private class ExpandMotion(
    val scale: Animatable<Float, AnimationVector1D>,
    /** 0 = 并排段，1 = 列表段 */
    val page: Animatable<Float, AnimationVector1D>,
    val pageY: Animatable<Float, AnimationVector1D>,
    val closing: Boolean,
    /** 正在返回并排 */
    val pageLeaving: Boolean,
)

/** 单卡时钟 */
private class CardMotion(
    val closing: Boolean,
    val pageLeaving: Boolean,
    val page: State<Float>,
    val pageY: State<Float>,
    /** 本卡展开度 */
    val progress: State<Float>,
    val trans: State<Float>,
)

/** 并排卡 → 列表卡交接 */
private class OverlapHandoff(
    private val shots: Map<String, CourseCardShot> = emptyMap(),
    private val froms: Map<String, Rect> = emptyMap(),
) {
    val active: Boolean get() = shots.isNotEmpty()
    fun shotOf(courseId: String): CourseCardShot? = shots[courseId]
    fun fromOf(courseId: String): Rect? = froms[courseId]
}

/** 错落后的整段时长 */
private fun staggeredDuration(baseMs: Int, cardCount: Int): Int =
    (baseMs * (1f + (cardCount - 1).coerceAtLeast(0) * CardStaggerStep)).roundToInt()

/** 切页单卡进度；打断后须连续 */
@Composable
private fun rememberPageProgress(
    driver: Animatable<Float, AnimationVector1D>,
    leaving: Boolean,
    index: Int,
    cardCount: Int,
): State<Float> = remember(driver, leaving, index, cardCount) {
    derivedStateOf {
        if (leaving) {
            staggeredProgress(1f - driver.value, index, cardCount, PageSwitchEasing, reversed = true)
        } else {
            staggeredProgress(driver.value, index, cardCount, PageSwitchEasing)
        }
    }
}

/** 展开度错落 */
@Composable
private fun rememberSpreadProgress(
    driver: Animatable<Float, AnimationVector1D>,
    closing: Boolean,
    index: Int,
    cardCount: Int,
): State<Float> = remember(driver, closing, index, cardCount) {
    derivedStateOf {
        if (closing) {
            staggeredProgress(1f - driver.value, index, cardCount, OobeCubicOutEasing, reversed = true)
        } else {
            staggeredProgress(driver.value, index, cardCount, OobeQuartOutEasing)
        }
    }
}

/** 舞台在场度 */
private fun stageAlphaValue(motion: ExpandMotion): Float =
    snapshotAlphaAt(minOf(motion.page.value, motion.pageY.value)) *
        motion.scale.value.coerceIn(0f, 1f)

/** 滚层左侧淡出边界 */
private fun stageFadeInset(contentStartPad: Dp): Dp =
    contentStartPad + OverlapAxisWidth + OverlapCardGap

/** 时间列绝对定位 */
private fun Modifier.timeAxisPlacement(
    startPad: Dp,
    height: Dp,
    motion: ExpandMotion,
): Modifier = this
    .offset(x = startPad)
    .width(OverlapAxisWidth)
    .height(height)
    .stageAlpha(motion)

/** 左缘淡出（DstIn 反向插值） */
private fun Modifier.leftFadeMask(
    motion: ExpandMotion,
    inset: Dp,
    tablet: Boolean,
): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val width = size.width
        val insetPx = inset.toPx().coerceAtMost(width)
        if (insetPx <= 0f) return@drawWithContent
        val alpha = stageAlphaValue(motion)
        if (alpha <= 0f) return@drawWithContent
        val fadeEnd = insetPx / width
        val erase = Color.Black.copy(alpha = 1f - alpha)
        // 平板两段式，手机整体渐变
        val brush = if (tablet) {
            Brush.horizontalGradient(
                0f to erase,
                fadeEnd * 0.5f to erase,
                fadeEnd to Color.Black,
                1f to Color.Black,
            )
        } else {
            Brush.horizontalGradient(
                0f to erase,
                fadeEnd * 0.5f to Color.Black.copy(alpha = 1f - alpha * 0.75f),
                fadeEnd to Color.Black,
                1f to Color.Black,
            )
        }
        drawRect(brush = brush, blendMode = BlendMode.DstIn)
    }

/** 并排段内容起点（平板取内容页两倍） */
@Composable
private fun overlapContentStartPad(): Dp = if (isTabletWidth()) {
    (((screenWidthDp() - 600).coerceIn(0, 600) / 600f * 108 + 20) * 2).dp
        .coerceAtLeast(OverlapStageStartPad)
} else {
    OverlapStageStartPad
}

/** 整段进度 → 单卡进度 */
private fun staggeredProgress(
    p: Float,
    index: Int,
    cardCount: Int,
    easing: Easing,
    reversed: Boolean = false,
): Float {
    val stretch = 1f + (cardCount - 1).coerceAtLeast(0) * CardStaggerStep
    if (stretch <= 1f) {
        val value = p.coerceIn(0f, 1f)
        return if (reversed) 1f - value else value
    }
    val linear = inverseEasing(p.coerceIn(0f, 1f), easing) * stretch
    val local = (linear - index * CardStaggerStep).coerceIn(0f, 1f)
    val eased = easing.transform(local)
    return if (reversed) 1f - eased else eased
}

/** 数值求解缓动逆函数 */
private fun inverseEasing(value: Float, easing: Easing): Float {
    var lo = 0f
    var hi = 1f
    repeat(16) {
        val mid = (lo + hi) * 0.5f
        if (easing.transform(mid) < value) lo = mid else hi = mid
    }
    return (lo + hi) * 0.5f
}

/** 源卡像素剩余不透明度 */
private fun snapshotAlphaAt(progress: Float): Float =
    (1f - progress / SnapshotFadeEnd).coerceIn(0f, 1f)

/** 并排态整体在场度 */
private fun Modifier.stageAlpha(motion: ExpandMotion): Modifier = graphicsLayer {
    alpha = stageAlphaValue(motion)
}

/** 点空白关闭 */
private fun Modifier.tapToDismiss(onTap: () -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var moved = down.isConsumed
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id }
            if (change != null &&
                (change.position - down.position).getDistance() > viewConfiguration.touchSlop
            ) {
                moved = true
            }
            if (event.changes.none { it.pressed }) break
        }
        if (!moved) onTap()
    }
}

/** 非当前段命中盾 */
private fun Modifier.inactiveStageShield(
    active: Boolean,
    onBlankTap: () -> Unit,
): Modifier = pointerInput(active) {
    if (active) return@pointerInput
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val down = event.changes.firstOrNull { it.changedToDown() }
            if (down != null) {
                event.changes.forEach { it.consume() }
                var moved = false
                while (true) {
                    val next = awaitPointerEvent(PointerEventPass.Initial)
                    // 先判位移再消费，否则滑动误判点击
                    if (next.changes.any { it.position != it.previousPosition }) moved = true
                    next.changes.forEach { it.consume() }
                    if (next.changes.none { it.pressed }) break
                }
                if (!moved) onBlankTap()
            }
        }
    }
}

// ── 形变几何 ─────────────────────────────────────────────────────────

/** 局部裁剪框（相对卡片自身） */
private data class ClipRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
) {
    val centerX: Float get() = left + width / 2f
    val centerY: Float get() = top + height / 2f
}

/** 卡在当前帧的位姿 */
private class RevealFrame(
    val scale: Float,
    val dx: Float,
    val dy: Float,
    val alpha: Float,
)

/** 形变卡的当前帧位姿 */
private class MorphFrame(
    val scale: Float,
    val dx: Float,
    val dy: Float,
    val clip: ClipRect,
) {
    /** 可见矩形（自身坐标） */
    fun visualRect(base: Rect): Rect {
        val cx = base.width / 2f + (clip.centerX - base.width / 2f) * scale + dx
        val cy = base.height / 2f + (clip.centerY - base.height / 2f) * scale + dy
        val w = clip.width * scale
        val h = clip.height * scale
        return Rect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
    }
}

private fun collapseFrame(anchor: Rect, target: Rect, progress: Float, trans: Float): RevealFrame {
    val p = progress.coerceIn(0f, 1f)
    return RevealFrame(
        scale = ExitShrinkTo + (1f - ExitShrinkTo) * p,
        dx = (anchor.center.x - target.center.x) * (1f - trans),
        dy = (anchor.center.y - target.center.y) * (1f - trans),
        alpha = p,
    )
}

private fun revealFrame(present: Float, liftPx: Float): RevealFrame = RevealFrame(
    scale = 0.92f + 0.08f * present,
    dx = 0f,
    dy = (1f - present) * -liftPx,
    alpha = present,
)

/** 单卡形变的一帧 */
private fun morphFrame(anchor: Rect, target: Rect, progress: Float, trans: Float): MorphFrame {
    val p = progress.coerceIn(0f, 1f)
    val start = startScale(anchor.width, anchor.height, Size(target.width, target.height))
    return MorphFrame(
        scale = start + (1f - start) * p,
        dx = (anchor.center.x - target.center.x) * (1f - trans),
        dy = (anchor.center.y - target.center.y) * (1f - trans),
        clip = clipRectAt(p, target.width, target.height, anchor.width, anchor.height, start),
    )
}

/** 形变几何 */
private class MorphGeometry(val scale: Float, val clip: ClipRect)

private fun morphGeometry(
    width: Float,
    height: Float,
    anchorWidth: Float,
    anchorHeight: Float,
    progressX: Float,
    progressY: Float,
): MorphGeometry {
    val visualWidth = anchorWidth + (width - anchorWidth) * progressX
    val visualHeight = anchorHeight + (height - anchorHeight) * progressY
    val scale = maxOf(
        visualWidth / width.coerceAtLeast(1f),
        visualHeight / height.coerceAtLeast(1f),
    ).coerceAtLeast(0.01f)
    return MorphGeometry(
        scale = scale,
        clip = ClipRect(
            left = (width - visualWidth / scale) * 0.5f,
            top = (height - visualHeight / scale) * 0.5f,
            width = visualWidth / scale,
            height = visualHeight / scale,
        ),
    )
}

/** 形变卡可见矩形 */
private fun morphVisualRect(base: Rect, from: Rect, progressX: Float, progressY: Float): Rect {
    val px = progressX.coerceIn(0f, 1f)
    val py = progressY.coerceIn(0f, 1f)
    val geometry = morphGeometry(base.width, base.height, from.width, from.height, px, py)
    val cx = base.width / 2f +
        (geometry.clip.centerX - base.width / 2f) * geometry.scale +
        (from.center.x - base.center.x) * (1f - px)
    val cy = base.height / 2f +
        (geometry.clip.centerY - base.height / 2f) * geometry.scale +
        (from.center.y - base.center.y) * (1f - py)
    val w = geometry.clip.width * geometry.scale
    val h = geometry.clip.height * geometry.scale
    return Rect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
}

/** 盖满目标所需的最小缩放 */
private fun startScale(anchorWidth: Float, anchorHeight: Float, size: Size): Float = maxOf(
    anchorWidth / size.width.coerceAtLeast(1f),
    anchorHeight / size.height.coerceAtLeast(1f),
).coerceAtLeast(0.01f)

private fun startScaleOf(anchor: Rect, size: Size): Float =
    startScale(anchor.width, anchor.height, size)

private fun clipRectAt(
    p: Float,
    width: Float,
    height: Float,
    anchorWidth: Float,
    anchorHeight: Float,
    startScale: Float,
): ClipRect {
    val scale = startScale + (1f - startScale) * p
    val clipWidth = (anchorWidth / scale + (width - anchorWidth / scale) * p).coerceIn(0f, width)
    val clipHeight = (anchorHeight / scale + (height - anchorHeight / scale) * p).coerceIn(0f, height)
    return ClipRect(
        left = (width - clipWidth) * 0.5f,
        top = (height - clipHeight) * 0.5f,
        width = clipWidth,
        height = clipHeight,
    )
}

/** 形变裁剪轮廓 */
private class ExpandClipShape(
    private val progressX: () -> Float,
    private val progressY: () -> Float,
    private val anchorWidth: Float,
    private val anchorHeight: Float,
    private val sourceRadiusPx: Float,
    private val targetRadiusPx: Float,
    private val splitAxes: Boolean = false,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val px = progressX().coerceIn(0f, 1f)
        val py = progressY().coerceIn(0f, 1f)
        val geometry = if (splitAxes) {
            morphGeometry(size.width, size.height, anchorWidth, anchorHeight, px, py)
        } else {
            val start = startScale(anchorWidth, anchorHeight, size)
            MorphGeometry(
                scale = start + (1f - start) * px,
                clip = clipRectAt(px, size.width, size.height, anchorWidth, anchorHeight, start),
            )
        }
        val visualRadius = sourceRadiusPx + (targetRadiusPx - sourceRadiusPx) * px
        val radius = (visualRadius / geometry.scale)
            .coerceIn(0f, minOf(geometry.clip.width, geometry.clip.height) * 0.5f)
        val clip = geometry.clip
        if (radius <= 0f) {
            return Outline.Rectangle(Rect(clip.left, clip.top, clip.left + clip.width, clip.top + clip.height))
        }
        val path = Continuity.Default
            .createRoundedRectanglePathSegments(
                width = clip.width.toDouble(),
                height = clip.height.toDouble(),
                topLeft = radius.toDouble(),
                topRight = radius.toDouble(),
                bottomRight = radius.toDouble(),
                bottomLeft = radius.toDouble(),
            )
            .toPath()
        path.translate(Offset(clip.left, clip.top))
        return Outline.Generic(path)
    }
}

/** 卡片裁剪轮廓（可双轴推进） */
private fun cardClipShape(
    density: Density,
    progressX: () -> Float,
    progressY: () -> Float,
    anchorWidth: Float,
    anchorHeight: Float,
    sourceRadius: Dp,
    targetRadius: Dp,
    splitAxes: Boolean = false,
): ExpandClipShape = ExpandClipShape(
    progressX = progressX,
    progressY = progressY,
    anchorWidth = anchorWidth,
    anchorHeight = anchorHeight,
    sourceRadiusPx = with(density) { sourceRadius.toPx() },
    targetRadiusPx = with(density) { targetRadius.toPx() },
    splitAxes = splitAxes,
)

/** 原位卡快照 */
@Composable
private fun SourceCardShot(
    shot: CourseCardShot,
    rect: Rect,
    radius: Dp,
    alpha: () -> Float,
) {
    if (rect.width <= 0f || rect.height <= 0f) return
    val density = LocalDensity.current
    Canvas(
        modifier = Modifier
            .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
            .size(
                width = with(density) { rect.width.toDp() },
                height = with(density) { rect.height.toDp() },
            )
            .clip(ContinuousRoundedRectangle(radius))
            .graphicsLayer { this.alpha = alpha() },
    ) {
        drawCardShotInto(shot, ClipRect(0f, 0f, size.width, size.height), 1f)
    }
}

/** 把卡片像素铺满 [dst] */
private fun DrawScope.drawCardShotInto(
    shot: CourseCardShot,
    dst: ClipRect,
    alpha: Float,
) {
    if (alpha <= 0.001f || dst.width < 1f || dst.height < 1f) return
    drawImage(
        image = shot.bitmap,
        srcOffset = shot.srcOffset,
        srcSize = IntSize(
            shot.srcSize.width.coerceAtLeast(1),
            shot.srcSize.height.coerceAtLeast(1),
        ),
        dstOffset = IntOffset(dst.left.roundToInt(), dst.top.roundToInt()),
        dstSize = IntSize(
            dst.width.roundToInt().coerceAtLeast(1),
            dst.height.roundToInt().coerceAtLeast(1),
        ),
        alpha = alpha,
    )
}

/** 并排卡像素遮罩 */
private fun DrawScope.drawMorphMask(
    shot: CourseCardShot,
    dst: ClipRect,
    alpha: Float,
    outerScale: Float = 1f,
) {
    val srcWidth = shot.srcSize.width
    val srcHeight = shot.srcSize.height
    if (alpha <= 0.001f || srcWidth < 2 || srcHeight < 2) return
    val drawWidth = srcWidth / outerScale
    val drawHeight = srcHeight / outerScale
    // 位置保留小数，避免缩放放大误差
    val left = dst.left + (dst.width - drawWidth) * 0.5f
    val top = dst.top + (dst.height - drawHeight) * 0.5f
    val pixelWidth = drawWidth.roundToInt().coerceAtLeast(1)
    val pixelHeight = drawHeight.roundToInt().coerceAtLeast(1)
    translate(left = left, top = top) {
        scale(
            scaleX = drawWidth / pixelWidth,
            scaleY = drawHeight / pixelHeight,
            pivot = Offset.Zero,
        ) {
            drawImage(
                image = shot.bitmap,
                srcOffset = shot.srcOffset,
                srcSize = shot.srcSize,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(pixelWidth, pixelHeight),
                alpha = alpha,
            )
        }
    }
}

/** 冲突描边（不参与裁剪） */
private fun Modifier.conflictOutline(
    density: Density,
    visualRect: () -> Rect?,
    visualRadiusPx: () -> Float,
    alpha: () -> Float,
): Modifier = drawWithContent {
    drawContent()
    val rect = visualRect()
    val a = alpha().coerceIn(0f, 1f)
    if (rect == null || a <= 0.001f || rect.width < 1f || rect.height < 1f) return@drawWithContent
    val stroke = 2.dp.toPx()
    val radius = with(density) { (visualRadiusPx() + stroke / 2f).toDp() }
    val outline = ContinuousRoundedRectangle(radius).createOutline(
        Size(rect.width + stroke, rect.height + stroke), layoutDirection, density,
    )
    val color = Color(0xFFF44336).copy(alpha = a)
    val style = Stroke(width = stroke)
    val topLeft = Offset(rect.left - stroke / 2f, rect.top - stroke / 2f)
    when (outline) {
        is Outline.Generic -> drawPath(outline.path.apply { translate(topLeft) }, color, style = style)
        is Outline.Rounded -> drawRoundRect(
            color = color,
            topLeft = topLeft,
            size = Size(rect.width + stroke, rect.height + stroke),
            cornerRadius = CornerRadius(visualRadiusPx() + stroke / 2f),
            style = style,
        )
        else -> Unit
    }
}

/** 按需挂冲突描边 */
private fun Modifier.conflictOutlineIf(
    enabled: Boolean,
    density: Density,
    visualRect: () -> Rect?,
    visualRadiusPx: () -> Float,
    alpha: () -> Float,
): Modifier = if (enabled) {
    conflictOutline(density, visualRect, visualRadiusPx, alpha)
} else {
    this
}

/** 浮层玻璃参数 */
private fun courseGlass(
    cornerRadius: Float,
    backdrop: GlassBackdrop?,
    style: SoftGlassStyle?,
    tintAlpha: Float,
    surfaceAlpha: Float,
    blurSigmaPx: Float,
    solidBacking: Color?,
    isDark: Boolean,
): CourseInfoGlass? {
    if (backdrop == null && style == null && solidBacking == null) return null
    return CourseInfoGlass(
        softGlassSurface = null,
        backdrop = backdrop,
        style = style,
        tintAlpha = tintAlpha,
        surfaceAlpha = surfaceAlpha,
        blurSigmaPx = blurSigmaPx,
        solidBacking = solidBacking,
        cornerRadius = cornerRadius,
        isDark = isDark,
    )
}

/** 相对根布局的矩形 */
private fun LayoutCoordinates.rootRect(): Rect {
    val origin = localToRoot(Offset.Zero)
    return Rect(origin.x, origin.y, origin.x + size.width, origin.y + size.height)
}

/** 空矩形视为不可用 */
private fun Rect?.usable(): Rect? = this?.takeIf { it.width > 0f && it.height > 0f }

/** 有实际像素的截图 */
private fun CourseCardShot?.pixelShot(): CourseCardShot? =
    this?.takeIf { it.srcSize.width > 1 && it.srcSize.height > 1 }
