/**
 * 课程卡展开浮层：从被点的卡片原地展开，冲突课时先并排摊开，再切到整槽列表。
 */
package com.haooz.chedule.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.haooz.chedule.data.appearance.CardContentAlignment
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
import com.haooz.chedule.ui.utils.CourseCardCaptureRegistry
import com.haooz.chedule.ui.utils.CourseCardShot
import com.haooz.chedule.ui.utils.CourseCardSource
import com.haooz.chedule.ui.utils.captureCourseCards
import com.haooz.chedule.ui.utils.courseCardCapture
import com.haooz.chedule.ui.utils.rememberCourseCardCapture
import com.haooz.chedule.ui.utils.rememberCourseCardCaptures
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.Add
import com.haooz.nexioui.icon.extended.More
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.motion.OobeCubicOutEasing
import com.haooz.nexioui.motion.OobeQuartOutEasing
import com.haooz.nexioui.navigationback.NavigationBackHandlerFor
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.shape.Continuity
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import com.haooz.softglass.shape.toPath
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// ── 对外接口 ─────────────────────────────────────────────────────────

/** 展开态左侧时间轴样式，跟随来源视图。 */
enum class ExpandAxisMode { SECTION, TIMELINE }

/** 展开请求：课程、锚点与截图都来自同一来源视图。 */
data class CourseExpandRequest(
    val courses: List<Course>,
    /** 点按瞬间的屏幕矩形，兼作入场起点与缺失时的兜底。 */
    val anchor: Rect,
    val viewingWeek: Int,
    /** 每张卡在屏幕上的真实位置，缺失时回退到 [anchor]。 */
    val sourceAnchors: Map<String, Rect> = emptyMap(),
    /** 每张卡自己的完整截图，逐卡录制，互不覆盖。 */
    val cardShots: Map<String, CourseCardShot> = emptyMap(),
    /** 源界面的绘制顺序（从底到顶），展开后保持同一遮挡关系。 */
    val sourceLayerOrder: List<String> = emptyList(),
    val sourceCornerRadius: Dp = 10.dp,
    val axisMode: ExpandAxisMode = ExpandAxisMode.SECTION,
    val cardContentAlignment: CardContentAlignment = CardContentAlignment.CENTER_CENTER,
)

/** 展开到底时下层主内容的模糊半径（dp），由宿主按进度换算。 */
internal const val ExpandOverlayBlurDp = 12f

// ── 时长与常量 ───────────────────────────────────────────────────────

private const val ExpandInDurationMs = 500
private const val ExpandOutDurationMs = 280

/** 逐卡错落：第 index 张晚 index*step 个单卡时长出发。 */
private const val CardStaggerStep = 0.1f

/** 后续卡片退场时的缩小比例。 */
private const val ExitShrinkTo = 0.4f

/** 源卡像素的淡出终点（占整段进度的比例）。 */
private const val SnapshotFadeEnd = 0.5f
private const val StageShotFadeEnd = 0.42f

private val TargetCornerRadius = 20.dp
private val OverlapCardCornerRadius = 16.dp
private val OverlapCardMinWidth = 84.dp

/** 左侧时间列宽度，与课表网格的节次列同档。 */
private val OverlapAxisWidth = 36.dp

private val OverlapStageStartPad = 18.dp
private val OverlapStageEndPad = 16.dp
private val OverlapCardGap = 10.dp

/** 底部按钮占位高度，避免内容压到按钮上。 */
private val FabReserve = 124.dp

/** 标题区占位，纵向排布时从可用高度里预留。 */
private val OverlapHeaderReserve = 120.dp

private val AddButtonSize = 56.dp
private val AddButtonIconSize = 26.dp

/** 无截图卡入场时从上方落位的位移；不能超过卡片间距 12dp，否则会伸进上方卡片的地盘被压出硬边。 */
private val RevealLiftDp = 12.dp

private const val MinutesPerDay = 24 * 60

/** 切页弹簧：纵向更快、横向更缓。 */
private fun morphSpringX() = spring<Float>(dampingRatio = 0.82f, stiffness = 160f)
private fun morphSpringY() = spring<Float>(dampingRatio = 0.97f, stiffness = 420f)

// ── 浮层入口 ─────────────────────────────────────────────────────────

/**
 * 课程卡展开浮层。
 *
 * 同槽存在本周真冲突的课时分两段：先按真实时间并排摊开冲突卡（底部「更多」），
 * 点「更多」后上翻为整槽课程列表（底部加号）。无冲突时直接进入列表态。
 *
 * @param onProgress 形变进度（0..1），逐帧回调，供宿主同步背景模糊。
 */
@Composable
internal fun CourseExpandOverlay(
    request: CourseExpandRequest,
    onDismiss: () -> Unit,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)? = null,
    /** 底部加号，参数为第一张卡，用于预填星期与节次。 */
    onAdd: ((Course) -> Unit)? = null,
    onProgress: suspend (Float) -> Unit = {},
    /** 实时录制采样层。 */
    glassBackdrop: GlassBackdrop? = null,
    /** 玻璃样式，与 [glassBackdrop] 同时非空才绘制玻璃。 */
    glassStyle: SoftGlassStyle? = null,
    /** 无壁纸时的垫底色。 */
    glassBacking: Color? = null,
    glassTintAlpha: Float = 0.12f,
    glassSurfaceAlpha: Float = 0.34f,
    glassBlurSigmaPx: Float = 20f,
    /** 深浅色跟随页面/浮层，而非应用主题。 */
    isDark: Boolean = false,
    /** 底部按钮的玻璃采样层。 */
    addButtonBackdrop: GlassBackdrop,
    /** 节次号 -> "HH:mm-HH:mm"，用于按实际时间判定冲突。 */
    sectionTimes: Map<Int, String> = emptyMap(),
) {
    val courses = request.courses
    if (courses.isEmpty()) return

    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(0f) }
    val trans = remember { Animatable(0f) }
    val leadId = courses.first().id
    val overlapEntries = remember(request, sectionTimes) { buildOverlapEntries(request, sectionTimes) }
    val hasOverlapPage = overlapEntries.size >= 2 && overlapEntries.any { it.course.id == leadId }
    val page = remember { Animatable(if (hasOverlapPage) 0f else 1f) }
    val pageY = remember { Animatable(if (hasOverlapPage) 0f else 1f) }

    var closing by remember { mutableStateOf(false) }
    var addAfterClose by remember { mutableStateOf<Course?>(null) }
    var pageTransition by remember { mutableStateOf<Job?>(null) }
    var handoffShots by remember { mutableStateOf<Map<String, CourseCardShot>>(emptyMap()) }
    var handoffFroms by remember { mutableStateOf<Map<String, Rect>>(emptyMap()) }
    var snapshotTarget by remember { mutableStateOf<Rect?>(null) }
    var listTarget by remember { mutableStateOf<Rect?>(null) }
    val overlapRects = remember { mutableStateMapOf<String, Rect>() }
    val overlapCaptures = rememberCourseCardCaptures()
    val submitAdd by rememberUpdatedState(onAdd)

    val showAdd by remember(page) { derivedStateOf { page.value >= 0.5f } }
    val handedOff by remember(page, hasOverlapPage) {
        derivedStateOf { hasOverlapPage && page.value >= 0.995f }
    }
    // page 的 spring 尾段很长，退场时卡片需要知道自己正在离场，才能用更快的曲线淡出。
    val pageLeaving by remember(page) { derivedStateOf { page.targetValue < page.value - 1e-4f } }

    val motion = remember(scale, trans, page, pageY, closing, pageLeaving) {
        ExpandMotion(scale, trans, page, pageY, closing, pageLeaving)
    }
    val handoff = remember(handoffShots, handoffFroms) { OverlapHandoff(handoffShots, handoffFroms) }

    fun closeOverlay() {
        if (!closing) closing = true
    }

    fun transitionPage(target: Int) {
        if (closing || pageTransition?.isActive == true) return
        pageTransition = scope.launch {
            try {
                if (target == 1) {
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
                } else {
                    withFrameNanos { }
                }
                coroutineScope {
                    launch { pageY.animateTo(target.toFloat(), morphSpringY()) }
                    launch { page.animateTo(target.toFloat(), morphSpringX()) }
                }
                if (target == 0) {
                    handoffShots = emptyMap()
                    handoffFroms = emptyMap()
                }
            } finally {
                pageTransition = null
            }
        }
    }

    fun goBack() {
        if (closing) return
        if (hasOverlapPage && (page.value > 0f || handoffShots.isNotEmpty())) {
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

    // 无并排段时列表态就是第一段，直接置位。
    LaunchedEffect(hasOverlapPage) {
        if (!hasOverlapPage) {
            pageTransition?.cancel()
            page.snapTo(1f)
            pageY.snapTo(1f)
        }
    }

    // 换一张卡（含首次）时重置全部动画状态，再统一播入场。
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
        val duration = staggeredDuration(ExpandInDurationMs, overlapEntries.size)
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
        val duration = staggeredDuration(ExpandOutDurationMs, overlapEntries.size)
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
    val leadShot = request.cardShots[leadId]?.takeIf { it.srcSize.width > 1 && it.srcSize.height > 1 }
    val sourceRect = leadShot?.rect?.takeIf { it.width > 0f && it.height > 0f } ?: anchor
    // 入场用点按那一刻的位姿（含按压缩放），退场仍回静止位姿。
    val enterRect = anchor.takeIf { it.width > 0f && it.height > 0f } ?: sourceRect
    val morphable = leadShot != null && sourceRect.width > 0f && sourceRect.height > 0f
    val (compactGlass, glass) = remember(
        glassBackdrop, glassStyle, glassBacking, glassTintAlpha,
        glassSurfaceAlpha, glassBlurSigmaPx, isDark,
    ) {
        fun build(radius: Float) = courseGlass(
            cornerRadius = radius,
            backdrop = glassBackdrop,
            style = glassStyle,
            tintAlpha = glassTintAlpha,
            surfaceAlpha = glassSurfaceAlpha,
            blurSigmaPx = glassBlurSigmaPx,
            solidBacking = glassBacking,
            isDark = isDark,
        )
        build(OverlapCardCornerRadius.value) to build(TargetCornerRadius.value)
    }

    val dimColor = if (isDark) Color(0xFF2C2C2C) else Color.Black
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(dimColor.copy(alpha = (scale.value * 0.5f).coerceIn(0f, 0.5f)))
            }
            .clickable(interactionSource = interactionSource, indication = null) { closeOverlay() },
    ) {
        // 首帧还没量到目标位时，由源卡像素顶住画面。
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
                onCardMeasured = { id, rect ->
                    overlapRects[id] = rect
                    if (handoff.active) handoffFroms = handoffFroms + (id to rect)
                    if (id == leadId) snapshotTarget = rect
                },
                modifier = Modifier
                    .fillMaxSize()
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
            interactive = showAdd,
            firstTarget = listTarget,
            sectionTimes = sectionTimes,
            onLeadMeasured = { rect ->
                listTarget = rect
                snapshotTarget = rect
            },
            onBlankTap = { closeOverlay() },
            onNoteSave = onNoteSave,
            onEdit = onEdit,
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 56.dp)
                .graphicsLayer { alpha = scale.value },
            contentAlignment = Alignment.BottomCenter,
        ) {
            ExpandActionButton(
                motion = motion,
                showAdd = showAdd,
                onMore = { transitionPage(1) },
                onAdd = { requestAdd() },
                backdrop = addButtonBackdrop,
                iconTint = NexioTheme.colorScheme.onSurfaceContainer.copy(alpha = 0.8f),
            )
        }
    }
}

// ── 第二段：整槽列表 ─────────────────────────────────────────────────

/** 整槽课程列表：一行一卡，可纵向滚动。 */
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
    interactive: Boolean,
    firstTarget: Rect?,
    sectionTimes: Map<Int, String>,
    onLeadMeasured: (Rect) -> Unit,
    onBlankTap: () -> Unit,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)?,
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
    // 与同组另一门课时间重叠且周次相交的课要描红边。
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
        modifier = Modifier
            .fillMaxSize()
            .inactiveStageShield(active = interactive, onBlankTap = onBlankTap),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val viewportHeight = maxHeight
            val scrollState = rememberScrollState()
            Box(
                modifier = Modifier
                    .fillMaxSize()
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

/** 一张展开卡：按可用素材选择形变、放大淡入或收拢退场。 */
@Composable
private fun ExpandedCourseCard(
    course: Course,
    request: CourseExpandRequest,
    index: Int,
    /** 源界面绘制层级，越大越靠上。 */
    layerZ: Float,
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
        request.cardShots[course.id]?.takeIf { it.srcSize.width > 1 && it.srcSize.height > 1 }
    }
    // 截到自身像素的卡从自己的源卡位展开；仅被点卡以按压位姿起步。
    val enterFrom = when {
        isLead -> leadEnterRect
        else -> request.sourceAnchors[course.id].usable()
            ?: enterShot?.rect.usable()
            ?: leadEnterRect
    }
    // 退场统一沿「首卡列表位 → 首卡源位」收拢，避免横向错开的卡斜飞。
    val leadAnchor = request.sourceAnchors[leadId].usable() ?: request.anchor

    val mode = when {
        motion.closing && (isLead || exitShot != null) -> CardMode.MorphOut
        motion.closing -> CardMode.Collapse
        handoffActive -> CardMode.OverlapToList
        enterShot != null -> CardMode.MorphIn
        else -> CardMode.Reveal
    }
    // 并排态期间列表卡还在后面藏着，切页开始才播入场。
    val listStageOpen by remember(motion.page) {
        derivedStateOf { motion.page.value > 0.001f }
    }
    val morphingOuter = mode == CardMode.OverlapToList
    val morphClip = if (morphingOuter && handoffFrom != null) {
        ExpandClipShape(
            progressX = { motion.page.value },
            progressY = { motion.pageY.value },
            anchorWidth = handoffFrom.width,
            anchorHeight = handoffFrom.height,
            sourceRadiusPx = with(density) { OverlapCardCornerRadius.toPx() },
            targetRadiusPx = with(density) { TargetCornerRadius.toPx() },
            splitAxes = true,
        )
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (glass?.hasConflict == true && morphingOuter) {
                    Modifier.conflictOutline(
                        density = density,
                        visualRect = {
                            val base = cardRect
                            if (base == null || handoffFrom == null || motion.closing) {
                                null
                            } else {
                                morphVisualRect(
                                    base = base,
                                    from = handoffFrom,
                                    progressX = motion.page.value,
                                    progressY = motion.pageY.value,
                                )
                            }
                        },
                        visualRadiusPx = {
                            with(density) {
                                (OverlapCardCornerRadius +
                                    (TargetCornerRadius - OverlapCardCornerRadius) *
                                    motion.page.value.coerceIn(0f, 1f)).toPx()
                            }
                        },
                        alpha = {
                            glass.conflictAlpha() * (1f - snapshotAlphaAt(motion.page.value))
                        },
                    )
                } else {
                    Modifier
                }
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
                    val px = motion.page.value.coerceIn(0f, 1f)
                    val py = motion.pageY.value.coerceIn(0f, 1f)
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
                    // 走 RevealCard 的卡自带在场度，外层必须留 1，否则两份 alpha 相乘会提前淡完。
                    alpha = if (mode == CardMode.Reveal && !motion.closing) {
                        1f
                    } else {
                        motion.page.value.coerceIn(0f, 1f)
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
                motion = motion,
                glass = glass,
                onNoteSave = onNoteSave,
                onEdit = onEdit,
            )

            CardMode.Collapse -> RevealCard(
                course = course,
                viewingWeek = request.viewingWeek,
                index = index,
                motion = motion,
                visible = false,
                morphAnchor = leadAnchor,
                firstTarget = cardRect ?: firstTarget,
                glass = glass,
                onNoteSave = onNoteSave,
                onEdit = onEdit,
            )

            CardMode.OverlapToList -> {
                // 内容始终是完整编辑态，避免编辑按钮中途出现。
                CourseInfoCard(
                    course = course,
                    viewingWeek = request.viewingWeek,
                    onNoteSave = { week, text -> onNoteSave(course, week, text) },
                    onEdit = onEdit,
                    glass = glass,
                    modifier = Modifier.fillMaxWidth(),
                )
                Canvas(modifier = Modifier.matchParentSize()) {
                    val shot = handoffShot ?: return@Canvas
                    val from = handoffFrom ?: return@Canvas
                    val px = motion.page.value.coerceIn(0f, 1f)
                    val py = motion.pageY.value.coerceIn(0f, 1f)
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
                // 只认自己的实测位：拿首卡位置兜底会让第二张卡先闪在首卡处。
                target = cardRect,
                shot = enterShot,
                sourceRadius = request.sourceCornerRadius,
                motion = motion,
                glass = glass,
                onNoteSave = onNoteSave,
                onEdit = onEdit,
            )

            CardMode.Reveal -> RevealCard(
                course = course,
                viewingWeek = request.viewingWeek,
                index = index,
                motion = motion,
                visible = listStageOpen,
                morphAnchor = if (morphable) leadAnchor else null,
                firstTarget = cardRect ?: firstTarget,
                glass = glass,
                onNoteSave = onNoteSave,
                onEdit = onEdit,
            )
        }
    }
}

/** 展开卡的呈现方式，由可用素材决定。 */
private enum class CardMode {
    /** 有自身像素：整卡形变回源卡。 */
    MorphOut,

    /** 无自身像素：原地缩小淡出。 */
    Collapse,

    /** 并排窄卡 → 列表宽卡。 */
    OverlapToList,

    /** 源卡像素 → 列表卡。 */
    MorphIn,

    /** 无素材：放大上浮淡入。 */
    Reveal,
}

/** 其余卡片：入场淡入上浮，退场缩小淡出并沿首卡位移收拢。 */
@Composable
private fun RevealCard(
    course: Course,
    viewingWeek: Int,
    index: Int,
    motion: ExpandMotion,
    /** 是否该呈现：切页到列表段才置真，并排态期间保持 0 进度。 */
    visible: Boolean,
    morphAnchor: Rect?,
    firstTarget: Rect?,
    glass: CourseInfoGlass?,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)?,
) {
    val reveal = rememberCardRevealState(visible = visible, index = index - 1)
    val collapsing = motion.closing && morphAnchor != null && firstTarget != null
    val animating = reveal.isAnimating || motion.closing
    // 在场度 = 入场进度 与 切页进度 取小；退场再平方，抵消切页弹簧的长尾。
    val present: () -> Float = {
        val base = minOf(reveal.value, motion.page.value).coerceIn(0f, 1f)
        if (motion.pageLeaving) base * base else base
    }
    // 只在跨过阈值时重组，避免每帧读 page 触发组合。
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
                progress = motion.scale.value,
                trans = motion.trans.value,
            )
        }
    } else {
        { revealFrame(present(), liftPx) }
    }
    // 描边与图层共用同一帧，几何不会各算一份。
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
            .then(
                if (glass?.hasConflict == true) {
                    Modifier.conflictOutline(
                        density = density,
                        visualRect = outlineRect,
                        visualRadiusPx = { radiusPx },
                        alpha = {
                            val fade = if (active && !collapsing) present() else 1f
                            glass.conflictAlpha() * fade
                        },
                    )
                } else {
                    Modifier
                }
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
        )
    }
}

/** 形变主体：卡片按最终布局摆放，仅用图层缩放与平移压回锚点。 */
@Composable
private fun MorphCard(
    course: Course,
    viewingWeek: Int,
    anchor: Rect,
    target: Rect?,
    /** 源卡像素：只在开头一段做遮罩；为空则纯几何形变。 */
    shot: CourseCardShot?,
    sourceRadius: Dp,
    motion: ExpandMotion,
    glass: CourseInfoGlass?,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)?,
) {
    val density = LocalDensity.current
    val clipShape = ExpandClipShape(
        progressX = { motion.scale.value },
        progressY = { motion.scale.value },
        anchorWidth = anchor.width,
        anchorHeight = anchor.height,
        sourceRadiusPx = with(density) { sourceRadius.toPx() },
        targetRadiusPx = with(density) { TargetCornerRadius.toPx() },
    )
    val frame: () -> MorphFrame? = {
        target?.let { morphFrame(anchor, it, motion.scale.value, motion.trans.value) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (glass?.hasConflict == true) {
                    Modifier.conflictOutline(
                        density = density,
                        visualRect = {
                            if (target == null) null else frame()?.visualRect(target)
                        },
                        visualRadiusPx = {
                            with(density) {
                                (sourceRadius + (TargetCornerRadius - sourceRadius) *
                                    motion.scale.value.coerceIn(0f, 1f)).toPx()
                            }
                        },
                        alpha = { glass.conflictAlpha() },
                    )
                } else {
                    Modifier
                }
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
        )
        Canvas(modifier = Modifier.matchParentSize()) {
            val sourceShot = shot ?: return@Canvas
            val alpha = snapshotAlphaAt(motion.scale.value)
            if (alpha <= 0.001f) return@Canvas
            val f = frame() ?: return@Canvas
            drawCardShotInto(shot = sourceShot, dst = f.clip, alpha = alpha)
        }
    }
}

// ── 第一段：并排重叠态 ─────────────────────────────────────────────────

/** 重叠态的一门课：按真实起止分钟定位，[endMinute] 允许越过 24:00。 */
private data class OverlapEntry(
    val course: Course,
    val startMinute: Int,
    val endMinute: Int,
    /** 课表里的真实原位，退场形变回它。 */
    val sourceRect: Rect,
    /** 入场起点，仅被点的那张与 [sourceRect] 不同。 */
    val enterRect: Rect = sourceRect,
    val sourceShot: CourseCardShot?,
    /** 源界面绘制层级，越小越靠底。 */
    val layer: Int,
)

/**
 * 第一段：本周真冲突的几门课，从各自原位连贯摊开成按真实时间定位的并排卡。
 */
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
    onCardMeasured: (String, Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val viewport = maxHeight
        val statusBarTop = with(density) {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top).getTop(density).toDp()
        }
        val layout = overlapLayout(
            entries = entries,
            sectionTimes = sectionTimes,
            axisMode = axisMode,
            availableHeight = (viewport - statusBarTop - FabReserve - OverlapHeaderReserve)
                .coerceAtLeast(156.dp),
            cardSpanWidth = maxWidth - OverlapStageStartPad - OverlapStageEndPad -
                OverlapAxisWidth - OverlapCardGap,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
        ) {
            // 高度不足一屏时纵向居中；内容更高时从顶部溢出，标题不会被状态栏吃掉。
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = (viewport - statusBarTop).coerceAtLeast(0.dp))
                    .padding(start = OverlapStageStartPad, end = OverlapStageEndPad)
                    .padding(bottom = FabReserve),
                verticalArrangement = Arrangement.Center,
            ) {
                Column(modifier = Modifier.stageAlpha(motion)) {
                    Text(
                        text = HolidayStr.weekdays.getOrNull(entries.first().course.dayOfWeek - 1)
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
                    onCardMeasured = onCardMeasured,
                )
            }
        }
    }
}

/** 时间轴与并排卡的共同底板，横线贯穿两者。 */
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
    onCardMeasured: (String, Rect) -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth().height(layout.contentHeight)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .stageAlpha(motion)
                .drawBehind {
                    val lineColor = Color.White.copy(alpha = if (isDark) 0.10f else 0.16f)
                    layout.axisLines.forEach { minute ->
                        val y = layout.minuteTop(minute).toPx()
                        if (y >= 0f && y < size.height - 0.5f) {
                            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        }
                    }
                    drawLine(
                        color = lineColor,
                        start = Offset(0f, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 1f,
                    )
                },
        )
        Row(modifier = Modifier.fillMaxWidth().height(layout.contentHeight)) {
            OverlapTimeAxis(
                axisMode = axisMode,
                sectionMarks = layout.sectionMarks,
                spanStart = layout.spanStart,
                spanEnd = layout.spanEnd,
                axisTop = layout.minuteTop,
                axisHeight = layout.contentHeight,
                modifier = Modifier
                    .width(OverlapAxisWidth)
                    .height(layout.contentHeight)
                    .stageAlpha(motion),
            )
            Spacer(modifier = Modifier.width(OverlapCardGap))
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
                modifier = Modifier.weight(1f).height(layout.contentHeight),
            )
        }
    }
}

/**
 * 并排卡列：横向可滚动。
 *
 * 不用 `horizontalScroll`：它给整棵子树套 `clipToBounds`，会把飞入中的卡片切掉一截。
 */
@Composable
private fun OverlapCardColumns(
    layout: OverlapLayout,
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
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val viewportWidth = constraints.maxWidth.toFloat()
        val contentWidth = with(density) {
            (layout.columnWidth * entries.size + OverlapCardGap * (entries.size - 1)).toPx()
        }
        val maxScroll = (contentWidth - viewportWidth).coerceAtLeast(0f)
        var scrollPx by remember { mutableFloatStateOf(0f) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .scrollable(
                    state = rememberScrollableState { delta ->
                        val next = (scrollPx + delta).coerceIn(0f, maxScroll)
                        val consumed = next - scrollPx
                        scrollPx = next
                        consumed
                    },
                    orientation = Orientation.Horizontal,
                ),
        ) {
            Row(
                modifier = Modifier
                    .height(layout.contentHeight)
                    .offset { IntOffset(-scrollPx.roundToInt(), 0) },
                horizontalArrangement = Arrangement.spacedBy(OverlapCardGap),
            ) {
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
            }
        }
    }
}

/**
 * 重叠态的一门课：负责「课表原位 → 并排 slot」的开场形变。
 *
 * 并排 → 列表由列表卡本体完成，这里只提供切页那一刻的像素遮罩。
 */
@Composable
private fun OverlapCourseCard(
    entry: OverlapEntry,
    viewingWeek: Int,
    index: Int,
    staggerCount: Int,
    sourceCornerRadius: Dp,
    motion: ExpandMotion,
    morphing: Boolean,
    /** 缓存的并排落位，重挂载时撑住第一帧。 */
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
    val cardProgress = remember(motion.scale, index, staggerCount, motion.closing) {
        derivedStateOf {
            if (motion.closing) {
                staggeredProgress(
                    p = 1f - motion.scale.value,
                    index = index,
                    cardCount = staggerCount,
                    easing = OobeCubicOutEasing,
                    reversed = true,
                )
            } else {
                staggeredProgress(
                    p = motion.scale.value,
                    index = index,
                    cardCount = staggerCount,
                    easing = OobeQuartOutEasing,
                )
            }
        }
    }
    val clipShape = ExpandClipShape(
        progressX = { cardProgress.value },
        progressY = { cardProgress.value },
        anchorWidth = fromRect.width,
        anchorHeight = fromRect.height,
        sourceRadiusPx = with(density) { sourceCornerRadius.toPx() },
        targetRadiusPx = with(density) { OverlapCardCornerRadius.toPx() },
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
                // 用「盖满」比例：入场首帧高度与源卡对齐，比整卡缩进源卡更接近「长出来」。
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

/** 一节 = 上一条线和下一条线之间那段；时间直接取节次表，不靠课程猜测。 */
private data class SectionMark(
    val label: String,
    val startMinute: Int,
    val endMinute: Int,
)

/** 节次带：`top` 为该节在映射后的纵向起点（分钟）。 */
private class SectionBand(val start: Int, val end: Int, val top: Int)

/** 并排态的几何：分钟 → 纵向位置，以及每张卡的落位。 */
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

/**
 * 计算并排态几何。
 *
 * 纵向按节次带排布：带内 1:1，带间空档压成 0，跨度外线性外推，
 * 这样跨节课程不会切出中间线，也不会留空档。
 */
private fun overlapLayout(
    entries: List<OverlapEntry>,
    sectionTimes: Map<Int, String>,
    axisMode: ExpandAxisMode,
    availableHeight: Dp,
    cardSpanWidth: Dp,
): OverlapLayout {
    val spanStart = entries.minOf { it.startMinute }
    val spanEnd = entries.maxOf { it.endMinute }
    val marks = buildSectionMarks(sectionTimes, spanStart, spanEnd)

    var cursor = 0
    val bands = marks.map { mark ->
        val band = SectionBand(mark.startMinute, mark.endMinute, cursor)
        cursor += (mark.endMinute - mark.startMinute).coerceAtLeast(0)
        band
    }
    val total = cursor
    val mappedMinutes = if (bands.isEmpty()) {
        (spanEnd - spanStart).coerceAtLeast(30)
    } else {
        total + (bands.first().start - spanStart).coerceAtLeast(0) +
            (spanEnd - bands.last().end).coerceAtLeast(0)
    }
    val perMinute = (availableHeight * 0.86f / mappedMinutes.coerceAtLeast(30))
        .coerceIn(0.8.dp, 2.2.dp)

    fun rawTop(minute: Int): Dp {
        if (bands.isEmpty()) return perMinute * (minute - spanStart).toFloat()
        if (minute < bands.first().start) {
            return -perMinute * (bands.first().start - minute).toFloat()
        }
        if (minute > bands.last().end) {
            return perMinute * total.toFloat() + perMinute * (minute - bands.last().end).toFloat()
        }
        bands.forEach { band ->
            if (minute < band.start) return perMinute * band.top.toFloat()
            if (minute <= band.end) {
                return perMinute * band.top.toFloat() + perMinute * (minute - band.start).toFloat()
            }
        }
        return perMinute * total.toFloat()
    }

    // 上移使最高点贴住容器顶部。
    val minTop = entries.minOf { rawTop(it.startMinute) }.coerceAtMost(0.dp)
    val minuteTop: (Int) -> Dp = { rawTop(it) - minTop }
    val contentHeight = maxOf(minuteTop(spanEnd), entries.maxOf { minuteTop(it.endMinute) })
        .coerceAtLeast(0.dp)
    val axisMinutes = if (axisMode == ExpandAxisMode.TIMELINE) {
        hourMarks(spanStart, spanEnd)
    } else {
        marks.flatMap { listOf(it.startMinute, it.endMinute) }
    }
    val axisLines = (listOf(spanStart) + axisMinutes + listOf(spanEnd)).distinct().sorted()
    val columnWidth = maxOf(
        (cardSpanWidth - OverlapCardGap * (entries.size - 1)) / entries.size,
        OverlapCardMinWidth,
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

/** 按课程实际时段生成节次带，跨节课程不切中间线，也不会留出空档。 */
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

/**
 * 左侧时间列：节次视图标节次号与起止时刻，时间轴视图标整点刻度。
 */
@Composable
private fun OverlapTimeAxis(
    axisMode: ExpandAxisMode,
    sectionMarks: List<SectionMark>,
    spanStart: Int,
    spanEnd: Int,
    axisTop: (Int) -> Dp,
    axisHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val onSurface = Color.White.copy(alpha = 0.94f)
    val onSurfaceVariant = Color.White.copy(alpha = 0.62f)
    Box(modifier = modifier) {
        if (axisMode == ExpandAxisMode.TIMELINE) {
            hourMarks(spanStart, spanEnd).forEach { hour ->
                Text(
                    text = minuteLabel(hour),
                    fontSize = 11.sp,
                    color = onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.offset(y = axisTop(hour) + 1.dp).fillMaxWidth(),
                )
            }
        } else {
            sectionMarks.forEach { mark ->
                val startTop = axisTop(mark.startMinute)
                val bandHeight = (axisTop(mark.endMinute) - startTop)
                    .coerceAtMost((axisHeight - startTop).coerceAtLeast(0.dp))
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
                        fontSize = 10.sp,
                        color = onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = minuteLabel(mark.endMinute),
                        fontSize = 10.sp,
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

/**
 * 底部动作按钮：重叠态为「更多」，列表态为「加号」。
 *
 * 两个图标沿同一旋转进度交接，切换发生在半途，整段不回跳。
 * 图标必须走内容槽：拖动拉伸加在按钮自己的图层上，画在外面的图标跟不上。
 */
@Composable
private fun ExpandActionButton(
    motion: ExpandMotion,
    showAdd: Boolean,
    onMore: () -> Unit,
    onAdd: () -> Unit,
    backdrop: GlassBackdrop,
    iconTint: Color,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = if (showAdd) onAdd else onMore,
        backdrop = backdrop,
        contentDescription = if (showAdd) SchedStr.addCourse() else CommonStr.more(),
        buttonHeight = AddButtonSize,
        modifier = modifier,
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
}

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

// ── 重叠分组 ─────────────────────────────────────────────────────────

/**
 * 挑出该处本周真冲突的课程：本周有课，且与组内另一门课时间重叠。
 * 任一门时间解析失败则整组不进入重叠态。
 */
private fun buildOverlapEntries(
    request: CourseExpandRequest,
    sectionTimes: Map<Int, String>,
): List<OverlapEntry> {
    val courses = request.courses
    val active = courses.filter { it.isActiveInWeek(request.viewingWeek) }
    if (active.size < 2) return emptyList()
    val conflicting = active.filter { course ->
        active.any { other ->
            other.id != course.id && CourseTimeResolver.timeOverlaps(course, other, sectionTimes)
        }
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
        )
    }
    if (entries.size != conflicting.size) return emptyList()
    return entries.sortedWith(
        compareBy<OverlapEntry> { it.startMinute }
            .thenByDescending { it.layer }
            .thenBy { it.course.id }
    )
}

/** 分钟数 →「HH:mm」，跨天余数按当天时间显示。 */
private fun minuteLabel(minutes: Int): String {
    val dayMinutes = ((minutes % MinutesPerDay) + MinutesPerDay) % MinutesPerDay
    val hour = dayMinutes / 60
    val minute = dayMinutes % 60
    return "${if (hour < 10) "0$hour" else hour}:${if (minute < 10) "0$minute" else minute}"
}

/** 时间轴视图的整点刻度（含起点所在整点）。 */
private fun hourMarks(spanStart: Int, spanEnd: Int): List<Int> = buildList {
    var hour = ((spanStart + 59) / 60) * 60
    while (hour <= spanEnd) {
        add(hour)
        hour += 60
    }
}

// ── 动画时钟 ─────────────────────────────────────────────────────────

/** 浮层动画时钟，各段卡片在绘制期读取。 */
@Stable
private class ExpandMotion(
    val scale: Animatable<Float, AnimationVector1D>,
    val trans: Animatable<Float, AnimationVector1D>,
    /** 0 = 并排态，1 = 列表态。 */
    val page: Animatable<Float, AnimationVector1D>,
    val pageY: Animatable<Float, AnimationVector1D>,
    val closing: Boolean,
    /** 正在返回并排：退场曲线要更利落。 */
    val pageLeaving: Boolean,
)

/** 并排卡 → 列表卡的交接：像素与落位按课程 id 索引。 */
private class OverlapHandoff(
    private val shots: Map<String, CourseCardShot> = emptyMap(),
    private val froms: Map<String, Rect> = emptyMap(),
) {
    val active: Boolean get() = shots.isNotEmpty()
    fun shotOf(courseId: String): CourseCardShot? = shots[courseId]
    fun fromOf(courseId: String): Rect? = froms[courseId]
}

/** 错落后的整段时间轴长度。 */
private fun staggeredDuration(baseMs: Int, cardCount: Int): Int =
    (baseMs * (1f + (cardCount - 1).coerceAtLeast(0) * CardStaggerStep)).roundToInt()

/**
 * 把整段进度 [p] 换算成第 [index] 张卡的进度：先求逆拿回线性时间，再平移 index*step，最后重新缓动。
 * [reversed] 把进度翻回展开度，此时 [easing] 必须与驱动 scale 的曲线一致。
 */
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

/** 数值求解 [easing] 的逆（二分 16 次足够绘制精度）。 */
private fun inverseEasing(value: Float, easing: Easing): Float {
    var lo = 0f
    var hi = 1f
    repeat(16) {
        val mid = (lo + hi) * 0.5f
        if (easing.transform(mid) < value) lo = mid else hi = mid
    }
    return (lo + hi) * 0.5f
}

/** 源卡像素的淡出进度。 */
private fun snapshotAlphaAt(progress: Float): Float =
    (1f - progress / SnapshotFadeEnd).coerceIn(0f, 1f)

/** 并排态整体在场度：形变与切页共同决定。 */
private fun Modifier.stageAlpha(motion: ExpandMotion): Modifier = graphicsLayer {
    alpha = snapshotAlphaAt(motion.page.value) * motion.scale.value.coerceIn(0f, 1f)
}

/**
 * 非当前段的命中盾：段被隐藏时仍参与命中测试，需在 Initial 阶段吃掉指针事件，
 * 避免点击穿透到下层卡片的按钮。[active] 为真时完全放行。
 */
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
                    next.changes.forEach { it.consume() }
                    if (next.changes.any { it.positionChanged() }) moved = true
                    if (next.changes.none { it.pressed }) break
                }
                if (!moved) onBlankTap()
            }
        }
    }
}

// ── 形变几何 ─────────────────────────────────────────────────────────

/** 局部裁剪框，[left]/[top] 相对于卡片自身。 */
private data class ClipRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
) {
    val centerX: Float get() = left + width / 2f
    val centerY: Float get() = top + height / 2f
}

/** 一张卡在当前帧的位姿（自身坐标）：缩放、位移、透明度。 */
private class RevealFrame(
    val scale: Float,
    val dx: Float,
    val dy: Float,
    val alpha: Float,
)

/** 形变卡在当前帧的位姿（自身坐标）。 */
private class MorphFrame(
    val scale: Float,
    val dx: Float,
    val dy: Float,
    val clip: ClipRect,
) {
    /** 可见矩形换算回自身坐标，供描边跟随。 */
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

/** 单卡形变的一帧：等比缩放 + 居中裁切。 */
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

/** 形变几何：等比缩放 + 居中裁切，宽高可分别按进度推进。 */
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

/** 形变卡当前帧的可见矩形（自身坐标）。 */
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

/** 让锚点尺寸「盖满」目标尺寸所需的最小缩放（两轴取大，避免短边拉扁）。 */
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

/** 按进度在源圆角与目标圆角之间插值，并按缩放反算可见区域。 */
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

/** 原位卡快照：[rect] 为屏幕真实位置，绘制期才读取 [alpha]。 */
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

/** 把卡片像素铺满 [dst]。 */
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

/** 并排卡像素：画在列表卡自身的裁剪框内，随本体缩放、平移并淡出。 */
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
    drawImage(
        image = shot.bitmap,
        srcOffset = shot.srcOffset,
        srcSize = shot.srcSize,
        dstOffset = IntOffset(
            (dst.left + (dst.width - drawWidth) * 0.5f).roundToInt(),
            (dst.top + (dst.height - drawHeight) * 0.5f).roundToInt(),
        ),
        dstSize = IntSize(
            drawWidth.roundToInt().coerceAtLeast(1),
            drawHeight.roundToInt().coerceAtLeast(1),
        ),
        alpha = alpha,
    )
}

/** 冲突描边：按当前帧可见矩形与圆角绘制，不参与卡片裁剪。 */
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

/** 玻璃参数在浮层内固定，只有圆角随段位不同。 */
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

private fun LayoutCoordinates.rootRect(): Rect {
    val origin = localToRoot(Offset.Zero)
    return Rect(origin.x, origin.y, origin.x + size.width, origin.y + size.height)
}

/** 空矩形视作不可用。 */
private fun Rect?.usable(): Rect? = this?.takeIf { it.width > 0f && it.height > 0f }
