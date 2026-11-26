/**
 * 课程卡展开浮层：从被点的卡片原地形变展开，冲突课时先摊成并排卡，再切到整槽列表。
 */
package com.haooz.chedule.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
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

/** 展开态左侧时间轴的样式，跟随来源视图：节次号或整点刻度。 */
enum class ExpandAxisMode { SECTION, TIMELINE }

/** 展开请求：课程、锚点与截图都来自同一来源视图。 */
data class CourseExpandRequest(
    val courses: List<Course>,
    val anchor: Rect,
    val viewingWeek: Int,
    /** 每张卡在屏幕上的真实位置，缺失时回退到 [anchor]。 */
    val sourceAnchors: Map<String, Rect> = emptyMap(),
    /** 每张卡自己的完整截图，逐卡录制，互不覆盖。 */
    val cardShots: Map<String, CourseCardShot> = emptyMap(),
    /** 源界面的绘制顺序（从底到顶），展开后保持同一遮挡关系。 */
    val sourceLayerOrder: List<String> = emptyList(),
    /** 源卡片圆角，跟随外观设置。 */
    val sourceCornerRadius: Dp = 10.dp,
    val axisMode: ExpandAxisMode = ExpandAxisMode.SECTION,
    /** 原卡片的内容对齐设置，窄卡沿用。 */
    val cardContentAlignment: CardContentAlignment = CardContentAlignment.CENTER_CENTER,
)

/** 后续卡片退场时的缩小比例。 */
private const val ExitShrinkTo = 0.4f

/** 展开卡圆角。 */
private val TargetCornerRadius = 20.dp

/** 浮层打开时长，入场形变、位移与切页共用。 */
private const val ExpandInDurationMs = 500

/** 浮层关闭时长，退场形变、位移与切页共用。 */
private const val ExpandOutDurationMs = 280

/** 切页弹簧：纵向更快、横向更缓。 */
private fun morphSpringX() = spring<Float>(dampingRatio = 0.82f, stiffness = 160f)
private fun morphSpringY() = spring<Float>(dampingRatio = 0.97f, stiffness = 420f)

/** 源卡像素的淡出终点。 */
private const val SNAPSHOT_FADE_END = 0.5f

/**
 * 逐卡错落系数：第 index 张卡晚 index*step 个单卡时长出发。
 *
 * 错落只延迟开始时间，单卡时长恒定，整段时间轴按 [staggeredDuration] 相应拉长。
 */
private const val CardStaggerStep = 0.1f

/** 错落后的整段时间轴长度。 */
private fun staggeredDuration(baseMs: Int, cardCount: Int): Int =
    (baseMs * (1f + (cardCount - 1).coerceAtLeast(0) * CardStaggerStep)).roundToInt()

/**
 * 把整段进度 [p] 换算成第 [index] 张卡的进度。
 *
 * 错落作用在线性时间上：先求逆拿回线性时间，再平移 index*step，最后重新缓动；
 * 这样每张卡都跑满一个完整单卡时长。关闭时 [reversed] 会把进度翻回展开度，
 * 且求逆用的 [easing] 必须与驱动 scale 的曲线一致。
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
        val v = p.coerceIn(0f, 1f)
        return if (reversed) 1f - v else v
    }
    val t = inverseEasing(p.coerceIn(0f, 1f), easing) * stretch
    val local = (t - index * CardStaggerStep).coerceIn(0f, 1f)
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

/** 展开到底时下层主内容的模糊半径（dp），由宿主按进度换算。 */
internal const val ExpandOverlayBlurDp = 12f

/** 源卡像素的淡出曲线。 */
private fun snapshotAlphaAt(progress: Float): Float =
    (1f - progress / SNAPSHOT_FADE_END).coerceIn(0f, 1f)

/**
 * 非当前段的命中盾：段被隐藏时仍参与命中测试，需在 Initial 阶段吃掉指针事件，
 * 避免点击穿透到下层卡片的按钮。`active` 为真时完全放行。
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

// ── 重叠态（第一段）─────────────────────────────────────────────────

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
    /** 底部加号，参数为第一张卡，用于预填星期与节次 */
    onAdd: ((Course) -> Unit)? = null,
    onProgress: suspend (Float) -> Unit = {},
    /** 实时录制采样层 */
    glassBackdrop: GlassBackdrop? = null,
    /** 玻璃样式，与 [glassBackdrop] 同时非空才绘制玻璃 */
    glassStyle: SoftGlassStyle? = null,
    /** 无壁纸时的垫底色 */
    glassBacking: Color? = null,
    /** 课程色着色度 */
    glassTintAlpha: Float = 0.12f,
    /** 玻璃之上表面色的不透明度 */
    glassSurfaceAlpha: Float = 0.34f,
    /** 采样模糊 sigma(px) */
    glassBlurSigmaPx: Float = 20f,
    /** 深浅色需跟随页面/浮层，而非应用主题 */
    isDark: Boolean = false,
    /** 底部按钮的玻璃采样层 */
    addButtonBackdrop: GlassBackdrop,
    /** 节次号 -> "HH:mm-HH:mm"，用于按实际时间判定冲突 */
    sectionTimes: Map<Int, String> = emptyMap(),
) {
    if (request.courses.isEmpty()) return
    val scale = remember { Animatable(0f) }
    val trans = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    var addAfterClose by remember { mutableStateOf<Course?>(null) }
    var pageTransition by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val submitAdd by rememberUpdatedState(onAdd)
    val requestAdd: () -> Unit = {
        val callback = submitAdd
        if (!closing && callback != null) {
            addAfterClose = request.courses.first()
            closing = true
        }
    }

    val firstCourseId = request.courses.first().id
    val overlapEntries = remember(
        request.courses, request.viewingWeek, sectionTimes, request.sourceAnchors,
        request.cardShots, request.sourceLayerOrder, request.anchor
    ) {
        buildOverlapEntries(
            request.courses, request.viewingWeek, sectionTimes,
            request.sourceAnchors, request.cardShots, request.sourceLayerOrder, request.anchor,
        )
    }
    val hasOverlapPage = overlapEntries.size >= 2 &&
        overlapEntries.any { it.course.id == firstCourseId }
    val page = remember { Animatable(if (hasOverlapPage) 0f else 1f) }
    val pageState = page.asState()
    val pageY = remember { Animatable(if (hasOverlapPage) 0f else 1f) }
    val pageYState = pageY.asState()
    val showAdd by remember(pageState) { derivedStateOf { pageState.value >= 0.5f } }
    val overlapHandedOff by remember(pageState) {
        derivedStateOf { hasOverlapPage && pageState.value >= 0.995f }
    }
    val overlapCaptureRegistry = rememberCourseCardCaptures()
    var morphShots by remember { mutableStateOf<Map<String, CourseCardShot>>(emptyMap()) }
    var morphFroms by remember { mutableStateOf<Map<String, Rect>>(emptyMap()) }
    val morphing = morphShots.isNotEmpty()
    LaunchedEffect(hasOverlapPage) {
        if (!hasOverlapPage) {
            pageTransition?.cancel()
            page.snapTo(1f)
            pageY.snapTo(1f)
        }
    }

    var snapshotTarget by remember { mutableStateOf<Rect?>(null) }
    var listTarget by remember { mutableStateOf<Rect?>(null) }
    val overlapRects = remember { mutableStateMapOf<String, Rect>() }
    val closeOnBlank: () -> Unit = { if (!closing) closing = true }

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
                        registry = overlapCaptureRegistry,
                        courseIds = overlapEntries.map { it.course.id },
                        nearAnchor = nearAnchor,
                        preferredSource = CourseCardSource.ExpandStage,
                    )
                    morphFroms = captured.mapValues { (id, shot) -> overlapRects[id] ?: shot.rect }
                    morphShots = captured
                } else {
                    withFrameNanos { }
                }
                coroutineScope {
                    launch { pageY.animateTo(target.toFloat(), morphSpringY()) }
                    launch { page.animateTo(target.toFloat(), morphSpringX()) }
                }
                if (target == 0) {
                    morphShots = emptyMap()
                    morphFroms = emptyMap()
                }
            } finally {
                pageTransition = null
            }
        }
    }

    val requestBack: () -> Unit = {
        if (!closing && hasOverlapPage && (page.value > 0f || morphShots.isNotEmpty())) {
            transitionPage(0)
        } else if (!closing) {
            closing = true
        }
    }
    NavigationBackHandlerFor(
        enabled = true,
        onBackCompleted = requestBack,
        onBackCancelled = {},
    )

    val anchor = request.anchor
    val sourceRadius = request.sourceCornerRadius
    val sourceShot = request.cardShots[firstCourseId]
        ?.takeIf { it.srcSize.width > 1 && it.srcSize.height > 1 }
    val sourceRect = sourceShot?.rect?.takeIf { it.width > 0f && it.height > 0f } ?: anchor
    // 入场起点：点按那一刻屏幕上的位姿（按压缩放已折算进来）。截图矩形是静止位姿，
    // 直接拿它当起点，第一帧就比原卡大一圈；退场仍回 sourceRect。
    val enterRect = anchor.takeIf { it.width > 0f && it.height > 0f } ?: sourceRect
    val morphable = sourceShot != null && sourceRect.width > 0f && sourceRect.height > 0f
    val conflictCourseIds = remember(request.courses, sectionTimes) {
        request.courses.filter { course ->
            request.courses.any { other ->
                other.id != course.id &&
                    CourseTimeResolver.timeOverlaps(course, other, sectionTimes) &&
                    CourseTimeResolver.weeksIntersect(course, other)
            }
        }.mapTo(mutableSetOf()) { it.id }
    }
    val sourceLayerIndex = remember(request.sourceLayerOrder) {
        request.sourceLayerOrder.withIndex().associate { (index, id) -> id to index }
    }
    val listCourses = remember(request.courses, request.viewingWeek, sectionTimes, sourceLayerIndex) {
        request.courses.sortedWith(
            compareBy<Course> { if (it.isActiveInWeek(request.viewingWeek)) 0 else 1 }
                .thenBy { CourseTimeResolver.startMinutes(it, sectionTimes) ?: (it.startSection * 60) }
                .thenByDescending { sourceLayerIndex[it.id] ?: Int.MIN_VALUE }
                .thenBy { it.id }
        )
    }
    fun glassFor(cornerRadius: Float): CourseInfoGlass? =
        if (glassBackdrop != null || glassStyle != null || glassBacking != null) {
            CourseInfoGlass(
                softGlassSurface = null,
                backdrop = glassBackdrop,
                style = glassStyle,
                tintAlpha = glassTintAlpha,
                surfaceAlpha = glassSurfaceAlpha,
                blurSigmaPx = glassBlurSigmaPx,
                solidBacking = glassBacking,
                cornerRadius = cornerRadius,
                isDark = isDark,
                hasConflict = false,
            )
        } else {
            null
        }
    val compactGlass = remember(
        glassBackdrop, glassStyle, glassBacking, glassTintAlpha,
        glassSurfaceAlpha, glassBlurSigmaPx, isDark,
    ) {
        glassFor(OverlapCardCornerRadius.value)
    }
    val glass = remember(
        glassBackdrop, glassStyle, glassBacking, glassTintAlpha,
        glassSurfaceAlpha, glassBlurSigmaPx, isDark,
    ) {
        glassFor(TargetCornerRadius.value)
    }

    LaunchedEffect(firstCourseId) {
        pageTransition?.cancel()
        closing = false
        addAfterClose = null
        morphShots = emptyMap()
        morphFroms = emptyMap()
        page.snapTo(if (hasOverlapPage) 0f else 1f)
        pageY.snapTo(if (hasOverlapPage) 0f else 1f)
        withFrameNanos { }
        scale.snapTo(0f)
        trans.snapTo(0f)
        val inMs = staggeredDuration(ExpandInDurationMs, overlapEntries.size)
        coroutineScope {
            launch { scale.animateTo(1f, tween(inMs, easing = OobeQuartOutEasing)) }
            launch { trans.animateTo(1f, tween(inMs, easing = OobeQuartOutEasing)) }
        }
    }
    LaunchedEffect(closing) {
        if (!closing) return@LaunchedEffect
        pageTransition?.cancel()
        morphShots = emptyMap()
        morphFroms = emptyMap()
        val outMs = staggeredDuration(ExpandOutDurationMs, overlapEntries.size)
        coroutineScope {
            launch { scale.animateTo(0f, tween(outMs, easing = OobeCubicOutEasing)) }
            launch { trans.animateTo(0f, tween(outMs, easing = OobeCubicOutEasing)) }
        }
        addAfterClose?.let { course -> submitAdd?.invoke(course) }
        addAfterClose = null
        onDismiss()
    }
    val progressCallback by rememberUpdatedState(onProgress)
    LaunchedEffect(Unit) {
        snapshotFlow { scale.value }.collect { progressCallback(it) }
    }

    val scaleState = scale.asState()
    val transState = trans.asState()
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val dimAlpha = (scaleState.value * 0.5f).coerceIn(0f, 0.5f)
                drawRect(
                    if (isDark) Color(0xFF2C2C2C).copy(alpha = dimAlpha)
                    else Color.Black.copy(alpha = dimAlpha)
                )
            }
            .clickable(interactionSource = interactionSource, indication = null) { closeOnBlank() },
    ) {
        if (sourceShot != null && !hasOverlapPage && enterRect.width > 0f) {
            SourceCardShot(
                shot = sourceShot,
                // 与抬手瞬间的卡对齐：首帧量不到目标时由它顶住画面
                rect = enterRect,
                radius = sourceRadius,
                alpha = { if (snapshotTarget == null) 1f else 0f },
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val viewportHeight = maxHeight

            // ── 第一段：重叠态（切页走完后撤掉，由列表段那几张卡无缝接手交互）──
            if (hasOverlapPage && !overlapHandedOff) {
                OverlapStage(
                    entries = overlapEntries,
                    viewingWeek = request.viewingWeek,
                    dayOfWeek = overlapEntries.first().course.dayOfWeek,
                    sourceCornerRadius = sourceRadius,
                    scale = scaleState,
                    closing = closing,
                    page = pageState,
                    overlapRects = overlapRects,
                    captureRegistry = overlapCaptureRegistry,
                    morphing = morphing,
                    isDark = isDark,
                    axisMode = request.axisMode,
                    cardContentAlignment = request.cardContentAlignment,
                    sectionTimes = sectionTimes,
                    // 并排卡不画冲突描边：它本身就是「这里有冲突」的呈现，再加红边只是噪点
                    compactGlass = compactGlass,
                    onCardMeasured = { id, rect ->
                        overlapRects[id] = rect
                        if (morphing) morphFroms = morphFroms + (id to rect)
                        if (id == firstCourseId) snapshotTarget = rect
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .inactiveStageShield(active = !showAdd, onBlankTap = closeOnBlank),
                )
            }

            // ── 第二段：整槽列表（一行一卡） ──
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .inactiveStageShield(active = showAdd, onBlankTap = closeOnBlank),
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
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
                            listCourses.forEachIndexed { index, course ->
                                key(course.id) {
                                    ExpandedCourseCard(
                                        course = course,
                                        viewingWeek = request.viewingWeek,
                                        index = index,
                                        layerZ = (sourceLayerIndex[course.id] ?: -index).toFloat(),
                                        anchor = anchor,
                                        sourceAnchors = request.sourceAnchors,
                                        cardShots = request.cardShots,
                                        sourceShot = sourceShot,
                                        sourceRect = sourceRect,
                                        enterRect = enterRect,
                                        morphable = morphable,
                                        firstTarget = listTarget,
                                        sourceRadius = sourceRadius,
                                        scale = scaleState,
                                        trans = transState,
                                        closing = closing,
                                        glass = glass?.withConflict(
                                            conflictCourseIds.contains(course.id),
                                        ) {
                                            if (closing) {
                                                (scaleState.value / 0.3f).coerceIn(0f, 1f)
                                            } else {
                                                scaleState.value
                                            }
                                        },
                                        morphShot = morphShots[course.id],
                                        morphFrom = morphFroms[course.id],
                                        morphProgress = pageState,
                                        morphProgressY = pageYState,
                                        morphTargetId = firstCourseId,
                                        page = pageState,
                                        onTargetMeasured = { rect ->
                                            if (course.id == firstCourseId) {
                                                listTarget = rect
                                                snapshotTarget = rect
                                            }
                                        },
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

            // ── 底部按钮：重叠态是「更多」，列表态变回加号（转 90° 时换图标，加号对称不会跳） ──
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 56.dp)
                    .graphicsLayer { alpha = scaleState.value },
                contentAlignment = Alignment.BottomCenter,
            ) {
                ExpandActionButton( 
                    page = pageState,
                    showAdd = showAdd,
                    onMore = { transitionPage(1) },
                    onAdd = requestAdd,
                    backdrop = addButtonBackdrop,
                    iconTint = NexioTheme.colorScheme.onSurfaceContainer.copy(alpha = 0.8f),
                )
            }
        }
    }
}

// ── 重叠态 ───────────────────────────────────────────────────────────

/** 重叠卡圆角与 [CourseInfoCard] 的紧凑模式一致。 */
private val OverlapCardCornerRadius = 16.dp

/** 窄卡最小列宽；再窄就横滚而不是继续压。 */
private val OverlapCardMinWidth = 84.dp

/** 左侧时间列宽度：跟课表网格的节次列同一档（手机 36dp）。 */
private val OverlapAxisWidth = 36.dp

/** 重叠态内容距屏幕左右边、卡片之间、以及起始时刻到卡片的间距。 */
private val OverlapStageStartPad = 18.dp
private val OverlapStageEndPad = 16.dp
private val OverlapCardGap = 10.dp

private const val MinutesPerDay = 24 * 60

/** 重叠态的一门课：按真实起止分钟定位，[endMinute] 允许越过 24:00。 */
private data class OverlapEntry(
    val course: Course,
    val startMinute: Int,
    val endMinute: Int,
    /** 课表里的真实原位，退场形变回它。 */
    val sourceRect: Rect,
    /** 入场起点（点按时的位姿），仅被点的那张与 [sourceRect] 不同。 */
    val enterRect: Rect = sourceRect,
    /** 这张卡自己的截图，开场显示、形变中淡出。 */
    val sourceShot: CourseCardShot?,
    /** 源界面的绘制层级，越小越靠底。 */
    val layer: Int,
)

/**
 * 第一段：本周真冲突的几门课，从各自原位连贯摊开成按真实时间定位的并排卡。
 *
 * 卡片量到目标矩形后用 graphicsLayer 从源位连续缩放、位移到目标位，错落出发。
 */
@Composable
private fun OverlapStage(
    entries: List<OverlapEntry>,
    viewingWeek: Int,
    dayOfWeek: Int,
    sourceCornerRadius: Dp,
    scale: State<Float>,
    /** 关闭方向，决定错落求逆使用哪条曲线。 */
    closing: Boolean,
    /** 切页进度，标题与轴陪衬据此淡出。 */
    page: State<Float>,
    /** 并排卡的缓存落位。 */
    overlapRects: Map<String, Rect>,
    /** 并排卡自身的截图源。 */
    captureRegistry: CourseCardCaptureRegistry,
    /** 是否正在切页，非切页时并排卡恒不透明。 */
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
        val viewport = maxHeight
        val density = LocalDensity.current
        val statusBarTop = with(density) {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top).getTop(density).toDp()
        }
        val fabReserve = 124.dp
        val available = (viewport - statusBarTop - fabReserve - 120.dp).coerceAtLeast(156.dp)
        val innerWidth = (maxWidth - OverlapStageStartPad - OverlapStageEndPad - OverlapAxisWidth - OverlapCardGap)
        val spanStart = entries.minOf { it.startMinute }
        val spanEnd = entries.maxOf { it.endMinute }
        val span = (spanEnd - spanStart).coerceAtLeast(30)
        val sectionMarks = remember(sectionTimes, spanStart, spanEnd) {
            buildSectionMarks(sectionTimes, spanStart, spanEnd)
        }
        val sectionBands = sectionMarks.map { mark ->
            val startTop = sectionMarks.takeWhile { it.startMinute < mark.startMinute }
                .sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) }
            Triple(startTop, mark.startMinute, mark.endMinute)
        }
        val sectionTotal = sectionBands.sumOf { (_, s, e) -> (e - s).coerceAtLeast(0) }
        val firstStart = sectionBands.firstOrNull()?.second ?: spanStart
        val lastEnd = sectionBands.lastOrNull()?.third ?: spanEnd
        val mappedMinutes = if (sectionBands.isEmpty()) span else
            sectionTotal + (firstStart - spanStart).coerceAtLeast(0) + (spanEnd - lastEnd).coerceAtLeast(0)
        val perMinute = (available * 0.86f / mappedMinutes.coerceAtLeast(30)).coerceIn(0.8.dp, 2.2.dp)
        val rawTop: (Int) -> Dp = { minute ->
            if (sectionBands.isEmpty()) {
                perMinute * (minute - spanStart).toFloat()
            } else when {
                minute < firstStart -> -perMinute * (firstStart - minute).toFloat()
                minute > lastEnd -> perMinute * sectionTotal + perMinute * (minute - lastEnd).toFloat()
                else -> {
                    val band = sectionBands.firstOrNull { (_, s, e) -> minute in s..e }
                    if (band != null) {
                        val (offset, s, _) = band
                        perMinute * offset + perMinute * (minute - s).toFloat()
                    } else {
                        perMinute * sectionBands.first { (_, s, _) -> minute < s }.first
                    }
                }
            }
        }
        val minTop = entries.minOf { rawTop(it.startMinute) }.coerceAtMost(0.dp)
        val minuteToTop: (Int) -> Dp = { rawTop(it) - minTop }
        val tops = entries.map { minuteToTop(it.startMinute) }
        val heights = entries.map { minuteToTop(it.endMinute) - minuteToTop(it.startMinute) }
        val contentHeight = maxOf(
            minuteToTop(spanEnd),
            entries.maxOf { minuteToTop(it.endMinute) },
        ).coerceAtLeast(0.dp)
        val axisLines = remember(axisMode, sectionTimes, spanStart, spanEnd, sectionMarks) {
            val minutes = if (axisMode == ExpandAxisMode.TIMELINE) {
                hourMarks(spanStart, spanEnd)
            } else {
                sectionMarks.flatMap { listOf(it.startMinute, it.endMinute) }
            }
            (listOf(spanStart) + minutes + listOf(spanEnd)).distinct().sorted()
        }
        val columnWidth = maxOf(
            (innerWidth - OverlapCardGap * (entries.size - 1)) / entries.size,
            OverlapCardMinWidth,
        )
        val cardsScroll = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = (viewport - statusBarTop).coerceAtLeast(0.dp))
                    .padding(start = OverlapStageStartPad, end = OverlapStageEndPad)
                    .padding(bottom = fabReserve),
                verticalArrangement = Arrangement.Center,
            ) {
                Column(
                    modifier = Modifier.graphicsLayer {
                        alpha = snapshotAlphaAt(page.value) * scale.value.coerceIn(0f, 1f)
                    },
                ) {
                    Text(
                        text = HolidayStr.weekdays.getOrNull(dayOfWeek - 1)?.invoke().orEmpty(),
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
                Box(modifier = Modifier.fillMaxWidth().height(contentHeight)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = snapshotAlphaAt(page.value) * scale.value.coerceIn(0f, 1f) }
                            .drawBehind {
                                val lineColor = Color.White.copy(alpha = if (isDark) 0.10f else 0.16f)
                                axisLines.forEach { minute ->
                                    val y = minuteToTop(minute).toPx()
                                    if (y < size.height - 0.5f && y >= 0f) {
                                        drawLine(
                                            color = lineColor,
                                            start = Offset(0f, y),
                                            end = Offset(size.width, y),
                                            strokeWidth = 1f,
                                        )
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
                    Row(modifier = Modifier.fillMaxWidth().height(contentHeight)) {
                        OverlapTimeAxis(
                            axisMode = axisMode,
                            sectionMarks = sectionMarks,
                            spanStart = spanStart,
                            spanEnd = spanEnd,
                            axisTop = minuteToTop,
                            axisHeight = contentHeight,
                            modifier = Modifier
                                .width(OverlapAxisWidth)
                                .height(contentHeight)
                                .graphicsLayer {
                                    alpha = snapshotAlphaAt(page.value) * scale.value.coerceIn(0f, 1f)
                                },
                        )
                        Spacer(modifier = Modifier.width(OverlapCardGap))
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(contentHeight)
                                .horizontalScroll(cardsScroll),
                            horizontalArrangement = Arrangement.spacedBy(OverlapCardGap),
                        ) {
                            entries.forEachIndexed { index, entry ->
                                Box(
                                    modifier = Modifier
                                        .width(columnWidth)
                                        .height(contentHeight)
                                        .zIndex(entry.layer.toFloat()),
                                ) {
                                    OverlapCourseCard(
                                        entry = entry,
                                        viewingWeek = viewingWeek,
                                        index = index,
                                        staggerCount = entries.size,
                                        sourceRect = entry.sourceRect,
                                        enterRect = entry.enterRect,
                                        sourceShot = entry.sourceShot,
                                        sourceCornerRadius = sourceCornerRadius,
                                        scale = scale,
                                        closing = closing,
                                        morphing = morphing,
                                        initialSlot = overlapRects[entry.course.id],
                                        captureRegistry = captureRegistry,
                                        glass = compactGlass,
                                        contentAlignment = cardContentAlignment,
                                        onMeasured = { rect -> onCardMeasured(entry.course.id, rect) },
                                        modifier = Modifier
                                            .offset(y = tops[index])
                                            .fillMaxWidth()
                                            .height(heights[index]),
                                    )
                                }
                            }
                        }
                    }
                }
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

/** 按课程实际时段生成节次带，跨节课程不切中间线，也不会留出空档。 */
private fun buildSectionMarks(
    sectionTimes: Map<Int, String>,
    spanStart: Int,
    spanEnd: Int,
): List<SectionMark> = sectionTimes.mapNotNull { (section, range) ->
    val parts = range.split("-")
    val start = parts.getOrNull(0)?.trim()?.takeIf { it.isNotEmpty() }?.let(::parseHmMinutes)
    val rawEnd = parts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }?.let(::parseHmMinutes)
    val end = if (start != null && rawEnd != null && rawEnd <= start) rawEnd + MinutesPerDay else rawEnd
    if (start != null && end != null && end > spanStart && start < spanEnd) {
        SectionMark(section.toString(), start, end)
    } else null
}.sortedBy { it.startMinute }

/**
 * 左侧时间列：节次视图标节次号与起止时刻，时间轴视图标整点刻度。
 * 横线由外层整行容器绘制，才能贯穿时间列与所有卡片。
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
    sourceRect: Rect,
    /** 入场起点，退场仍回 [sourceRect]。 */
    enterRect: Rect = sourceRect,
    sourceShot: CourseCardShot?,
    sourceCornerRadius: Dp,
    scale: State<Float>,
    closing: Boolean,
    morphing: Boolean,
    /** 缓存的并排落位，重挂载时撑住第一帧。 */
    initialSlot: Rect? = null,
    captureRegistry: CourseCardCaptureRegistry,
    glass: CourseInfoGlass?,
    contentAlignment: CardContentAlignment,
    onMeasured: (Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    var slotRect by remember { mutableStateOf(initialSlot) }
    val density = LocalDensity.current
    val fromRect = if (closing) sourceRect else enterRect
    val cardProgress = remember(scale, index, staggerCount, closing) {
        derivedStateOf {
            if (closing) {
                staggeredProgress(
                    1f - scale.value, index, staggerCount, OobeCubicOutEasing, reversed = true,
                )
            } else {
                staggeredProgress(scale.value, index, staggerCount, OobeQuartOutEasing)
            }
        }
    }
    val clipShape = remember(fromRect, sourceCornerRadius, cardProgress) {
        ExpandClipShape(
            progress = cardProgress,
            anchorWidth = fromRect.width,
            anchorHeight = fromRect.height,
            sourceRadiusPx = with(density) { sourceCornerRadius.toPx() },
            targetRadiusPx = with(density) { OverlapCardCornerRadius.toPx() },
        )
    }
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
                val enter = cardProgress.value
                val enterScale = startScaleOf(fromRect, size)
                val now = enterScale + (1f - enterScale) * enter
                scaleX = now
                scaleY = now
                translationX = (fromRect.center.x - slot.center.x) * (1f - enter)
                translationY = (fromRect.center.y - slot.center.y) * (1f - enter)
                shape = clipShape
                clip = true
                transformOrigin = TransformOrigin(0.5f, 0.5f)
                alpha = if (morphing) 0f else 1f
            }
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .courseCardCapture(capture)
        ) {
            CourseInfoCard(
                course = entry.course,
                viewingWeek = viewingWeek,
                glass = glass,
                compact = true,
                compactContentAlignment = contentAlignment,
                modifier = Modifier.fillMaxSize(),
            )
        }
        val shot = sourceShot
        if (shot != null) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = (1f - cardProgress.value / 0.42f).coerceIn(0f, 1f)
                    }
            ) {
                val start = if (fromRect.width > 0f && fromRect.height > 0f) {
                    startScaleOf(fromRect, size)
                } else 1f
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

/** 并排卡像素：画在列表卡自身的局部裁剪框内，随本体缩放、平移并淡出。 */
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
    val left = dst.left + (dst.width - drawWidth) * 0.5f
    val top = dst.top + (dst.height - drawHeight) * 0.5f
    drawImage(
        image = shot.bitmap,
        srcOffset = shot.srcOffset,
        srcSize = shot.srcSize,
        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
        dstSize = IntSize(drawWidth.roundToInt().coerceAtLeast(1), drawHeight.roundToInt().coerceAtLeast(1)),
        alpha = alpha,
    )
}

// ── 第二段：列表卡 ───────────────────────────────────────────────────

/**
 * 一张展开卡。
 *
 * 并排 → 列表沿用与 [MorphCard] 相同的算法：同一张列表卡从并排落位连续长回自己的落位，
 * 快照只作开头一帧的像素遮罩。无并排落位的卡放大上移淡入。
 *
 * 落位量在没有图层的外层 Box 上，形变只发生在图层内。
 */
@Composable
private fun ExpandedCourseCard(
    course: Course,
    viewingWeek: Int,
    index: Int,
    /** 源界面绘制层级，越大越靠上。 */
    layerZ: Float,
    anchor: Rect,
    /** 每张卡的真实原位，退场各自飞回。 */
    sourceAnchors: Map<String, Rect>,
    /** 逐卡截图，退场按自己的像素缩回。 */
    cardShots: Map<String, CourseCardShot>,
    /** 被点卡的截图，取不到时退化为淡入。 */
    sourceShot: CourseCardShot?,
    /** 源卡原位，截图缺失时兜底。 */
    sourceRect: Rect,
    /** 入场起点（点按时折算按压后的位姿）。 */
    enterRect: Rect,
    morphable: Boolean,
    firstTarget: Rect?,
    sourceRadius: Dp,
    scale: State<Float>,
    trans: State<Float>,
    closing: Boolean,
    glass: CourseInfoGlass?,
    /** 并排卡像素，仅作形变开头一帧的遮罩。 */
    morphShot: CourseCardShot?,
    /** 本卡在并排态的落位。 */
    morphFrom: Rect?,
    /** 横向进度：宽度、横向位移与遮罩淡出。 */
    morphProgress: State<Float>,
    /** 纵向进度：高度与纵向位移。 */
    morphProgressY: State<Float>,
    /** 被点卡 id，列表排序后未必在首位。 */
    morphTargetId: String,
    page: State<Float>,
    onTargetMeasured: (Rect) -> Unit,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)?,
) {
    val density = LocalDensity.current
    var cardRect by remember { mutableStateOf<Rect?>(null) }
    val cardProgress = remember(morphProgress) {
        derivedStateOf { morphProgress.value.coerceIn(0f, 1f) }
    }
    val cardProgressY = remember(morphProgressY) {
        derivedStateOf { morphProgressY.value.coerceIn(0f, 1f) }
    }
    val morphClip = remember(morphFrom, cardProgress, cardProgressY) {
        if (morphFrom == null) null else ExpandClipShape(
            progressX = cardProgress,
            progressY = cardProgressY,
            anchorWidth = morphFrom.width,
            anchorHeight = morphFrom.height,
            sourceRadiusPx = with(density) { OverlapCardCornerRadius.toPx() },
            targetRadiusPx = with(density) { TargetCornerRadius.toPx() },
            splitAxes = true,
        )
    }
    val revealLiftPx = with(density) { 36.dp.toPx() }
    val exitShot = if (closing) cardShots[course.id] else null
    val exitAnchor = sourceAnchors[course.id]?.takeIf { it.width > 0f && it.height > 0f }
        ?: sourceRect
    // 截到自身像素的卡都从自己的源卡位连续展开；仅被点卡以按压位姿起步
    val enterShot = if (closing) null else cardShots[course.id]
        ?.takeIf { it.srcSize.width > 1 && it.srcSize.height > 1 }
    val enterFrom = if (course.id == morphTargetId) {
        enterRect
    } else {
        sourceAnchors[course.id]?.takeIf { it.width > 0f && it.height > 0f }
            ?: enterShot?.rect?.takeIf { it.width > 0f && it.height > 0f }
            ?: enterRect
    }
    // 退场统一沿「首卡列表位 → 首卡源位」收缩，避免横向错开的卡斜飞
    val leadAnchor = sourceAnchors[morphTargetId]
        ?.takeIf { it.width > 0f && it.height > 0f }
        ?: anchor
    val conflictVisualRect: () -> Rect? = {
        val base = cardRect
        if (base == null || closing) {
            null
        } else if (morphFrom != null && morphShot != null) {
            val px = cardProgress.value.coerceIn(0f, 1f)
            val py = cardProgressY.value.coerceIn(0f, 1f)
            val geo = morphGeometry(
                base.width, base.height, morphFrom.width, morphFrom.height, px, py,
            )
            val tx = (morphFrom.center.x - base.center.x) * (1f - px)
            val ty = (morphFrom.center.y - base.center.y) * (1f - py)
            val clipCx = geo.clip.left + geo.clip.width / 2f
            val clipCy = geo.clip.top + geo.clip.height / 2f
            val cx = base.width / 2f + (clipCx - base.width / 2f) * geo.scale + tx
            val cy = base.height / 2f + (clipCy - base.height / 2f) * geo.scale + ty
            val w = geo.clip.width * geo.scale
            val h = geo.clip.height * geo.scale
            Rect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        } else {
            Rect(0f, 0f, base.width, base.height)
        }
    }
    val conflictRadiusPx: () -> Float = {
        val px = cardProgress.value.coerceIn(0f, 1f)
        with(density) {
            (OverlapCardCornerRadius + (TargetCornerRadius - OverlapCardCornerRadius) * px).toPx()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (glass?.hasConflict == true) {
                    Modifier.conflictOutline(density, conflictVisualRect, conflictRadiusPx) {
                        glass.conflictAlpha() *
                            if (morphFrom != null && morphShot != null) {
                                1f - snapshotAlphaAt(page.value)
                            } else page.value
                    }
                } else Modifier
            )
            .zIndex(layerZ)
            .onGloballyPositioned { coords ->
                val rect = coords.rootRect()
                cardRect = rect
                onTargetMeasured(rect)
            }
            .graphicsLayer {
                if (morphFrom != null && morphShot != null) {
                    val base = cardRect
                    if (base == null || base.width <= 0f || base.height <= 0f) {
                        alpha = 0f
                        return@graphicsLayer
                    }
                    val px = cardProgress.value.coerceIn(0f, 1f)
                    val py = cardProgressY.value.coerceIn(0f, 1f)
                    val geometry = morphGeometry(
                        size.width, size.height, morphFrom.width, morphFrom.height, px, py,
                    )
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                    scaleX = geometry.scale
                    scaleY = geometry.scale
                    translationX = (morphFrom.center.x - base.center.x) * (1f - px)
                    translationY = (morphFrom.center.y - base.center.y) * (1f - py)
                    if (morphClip != null) {
                        shape = morphClip
                        clip = true
                    }
                    alpha = 1f
                    return@graphicsLayer
                }
                val p = page.value.coerceIn(0f, 1f)
                alpha = p
                translationY = revealLiftPx * (1f - p)
            }
            .pointerInput(Unit) { detectTapGestures { /* 吞掉，不关闭 */ } },
    ) {
        when {
            // 有自身像素的卡整卡形变回源卡，退场保持连贯收回而非淡出
            closing && (course.id == morphTargetId || exitShot != null) -> MorphCard(
                course = course,
                viewingWeek = viewingWeek,
                anchor = exitAnchor,
                target = cardRect ?: firstTarget,
                shot = exitShot,
                sourceRadius = sourceRadius,
                scale = scale,
                trans = trans,
                glass = glass,
                onNoteSave = onNoteSave,
                onEdit = onEdit,
            )
            // 没有自身像素可用时只能缩小淡出，位移仍朝首卡原卡收拢
            closing -> RevealCard(
                course = course,
                viewingWeek = viewingWeek,
                index = index,
                closing = true,
                morphAnchor = leadAnchor,
                firstTarget = cardRect ?: firstTarget,
                scale = scale,
                trans = trans,
                glass = glass,
                onNoteSave = onNoteSave,
                onEdit = onEdit,
            )
            morphFrom != null && morphShot != null -> {
                // 并排窄卡 → 列表宽卡。内容始终保持完整编辑态，避免编辑按钮中途出现
                CourseInfoCard(
                    course = course,
                    viewingWeek = viewingWeek,
                    onNoteSave = { week, text -> onNoteSave(course, week, text) },
                    onEdit = onEdit,
                    glass = glass,
                    modifier = Modifier.fillMaxWidth(),
                )
                Canvas(modifier = Modifier.matchParentSize()) {
                    val px = cardProgress.value.coerceIn(0f, 1f)
                    val py = cardProgressY.value.coerceIn(0f, 1f)
                    val geometry = morphGeometry(
                        size.width, size.height, morphFrom.width, morphFrom.height, px, py,
                    )
                    drawMorphMask(
                        shot = morphShot,
                        dst = geometry.clip,
                        alpha = snapshotAlphaAt(px),
                        outerScale = geometry.scale,
                    )
                }
            }
            enterShot != null -> MorphCard(
                course = course,
                viewingWeek = viewingWeek,
                anchor = enterFrom,
                // 只认自己的实测位：拿首卡的位置兜底会让第二张卡先闪在首卡处
                target = cardRect,
                shot = enterShot,
                sourceRadius = sourceRadius,
                scale = scale,
                trans = trans,
                glass = glass,
                onNoteSave = onNoteSave,
                onEdit = onEdit,
            )
            else -> RevealCard(
                course = course,
                viewingWeek = viewingWeek,
                index = index,
                closing = closing,
                morphAnchor = if (morphable) leadAnchor else null,
                firstTarget = cardRect ?: firstTarget,
                scale = scale,
                trans = trans,
                glass = glass,
                onNoteSave = onNoteSave,
                onEdit = onEdit,
            )
        }
    }
}

/**
 * 其余卡片：入场淡入上浮，退场缩小淡出并沿首卡位移收拢。
 */
@Composable
private fun RevealCard(
    course: Course,
    viewingWeek: Int,
    index: Int,
    closing: Boolean,
    morphAnchor: Rect?,
    firstTarget: Rect?,
    scale: State<Float>,
    trans: State<Float>,
    glass: CourseInfoGlass?,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)?,
) {
    val reveal = rememberCardRevealState(visible = !closing, index = index - 1)
    val collapseAnchor = morphAnchor
    val collapsing = closing && collapseAnchor != null && firstTarget != null
    val transform = if (collapsing) {
        Modifier.graphicsLayer {
            val p = scale.value
            val t = trans.value
            val s = ExitShrinkTo + (1f - ExitShrinkTo) * p
            scaleX = s
            scaleY = s
            translationX = (collapseAnchor.center.x - firstTarget.center.x) * (1f - t)
            translationY = (collapseAnchor.center.y - firstTarget.center.y) * (1f - t)
            alpha = p.coerceIn(0f, 1f)
        }
    } else if (reveal.isAnimating || closing) {
        Modifier.graphicsLayer {
            val p = reveal.value
            alpha = p
            translationY = (1f - p) * -40.dp.toPx()
            val cardScale = 0.92f + 0.08f * p
            scaleX = cardScale
            scaleY = cardScale
        }
    } else {
        Modifier
    }
    Box(modifier = transform.fillMaxWidth()) {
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
    /** 源卡像素：只在开头一段做遮罩；没有（课表折叠掉的课）就纯几何形变。 */
    shot: CourseCardShot?,
    sourceRadius: Dp,
    scale: State<Float>,
    trans: State<Float>,
    glass: CourseInfoGlass?,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)?,
) {
    val density = LocalDensity.current
    val clipShape = remember(anchor, sourceRadius) {
        ExpandClipShape(
            progress = scale,
            anchorWidth = anchor.width,
            anchorHeight = anchor.height,
            sourceRadiusPx = with(density) { sourceRadius.toPx() },
            targetRadiusPx = with(density) { TargetCornerRadius.toPx() },
        )
    }
    val conflictVisualRect: () -> Rect? = {
        val t = target
        if (t == null) null else {
            val p = scale.value.coerceIn(0f, 1f)
            val start = startScaleOf(anchor, Size(t.width, t.height))
            val current = start + (1f - start) * p
            val clip = clipRectAt(p, t.width, t.height, anchor.width, anchor.height, start)
            val tx = (anchor.center.x - t.center.x) * (1f - trans.value)
            val ty = (anchor.center.y - t.center.y) * (1f - trans.value)
            val clipCx = clip.left + clip.width / 2f
            val clipCy = clip.top + clip.height / 2f
            val cx = t.width / 2f + (clipCx - t.width / 2f) * current + tx
            val cy = t.height / 2f + (clipCy - t.height / 2f) * current + ty
            val w = clip.width * current
            val h = clip.height * current
            Rect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        }
    }
    val conflictRadiusPx: () -> Float = {
        val p = scale.value.coerceIn(0f, 1f)
        with(density) {
            (sourceRadius + (TargetCornerRadius - sourceRadius) * p).toPx()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (glass?.hasConflict == true) {
                    Modifier.conflictOutline(density, conflictVisualRect, conflictRadiusPx) {
                        glass.conflictAlpha()
                    }
                } else Modifier
            )
            .graphicsLayer {
                shape = clipShape
                clip = true
                if (target == null) {
                    alpha = 0f
                    return@graphicsLayer
                }
                val start = startScaleOf(anchor, size)
                val p = scale.value
                val current = start + (1f - start) * p
                transformOrigin = TransformOrigin(0.5f, 0.5f)
                scaleX = current
                scaleY = current
                translationX = (anchor.center.x - target.center.x) * (1f - trans.value)
                translationY = (anchor.center.y - target.center.y) * (1f - trans.value)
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
            val p = scale.value
            val alphaNow = snapshotAlphaAt(p)
            if (alphaNow <= 0.001f) return@Canvas
            val start = startScaleOf(anchor, size)
            drawCardShotInto(
                shot = sourceShot,
                dst = clipRectAt(p, size.width, size.height, anchor.width, anchor.height, start),
                alpha = alphaNow,
            )
        }
    }
}

// ── 底部按钮 ─────────────────────────────────────────────────────────

/** 加号按钮的直径（与底栏设置按钮同尺寸） */
private val AddButtonSize = 56.dp

/**
 * 底部动作按钮：重叠态为「更多」，列表态为「加号」。
 * 两个图标沿同一旋转进度交接，切换发生在半途，整段不回跳。
 */
@Composable
private fun ExpandActionButton(
    page: State<Float>,
    showAdd: Boolean,
    onMore: () -> Unit,
    onAdd: () -> Unit,
    backdrop: GlassBackdrop,
    iconTint: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        IconButton(
            onClick = if (showAdd) onAdd else onMore,
            backdrop = backdrop,
            icon = if (showAdd) NexioIcons.Add else NexioIcons.More,
            contentDescription = if (showAdd) SchedStr.addCourse() else CommonStr.more(),
            buttonHeight = AddButtonSize,
            iconSize = 26.dp,
            iconTint = Color.Transparent,
        )
        Icon(
            imageVector = NexioIcons.More,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer {
                    val p = page.value
                    rotationZ = 90f * p
                    alpha = (1f - (p - 0.38f) / 0.24f).coerceIn(0f, 1f)
                },
        )
        Icon(
            imageVector = NexioIcons.Add,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer {
                    val p = page.value
                    rotationZ = 90f * p
                    alpha = ((p - 0.38f) / 0.24f).coerceIn(0f, 1f)
                },
        )
    }
}

// ── 重叠分组 ─────────────────────────────────────────────────────────

/**
 * 挑出该处本周真冲突的课程：本周有课，且与组内另一门课时间重叠。
 * 任一门时间解析失败则整组不进入重叠态。
 */
private fun buildOverlapEntries(
    courses: List<Course>,
    week: Int,
    sectionTimes: Map<Int, String>,
    sourceAnchors: Map<String, Rect>,
    cardShots: Map<String, CourseCardShot>,
    sourceLayerOrder: List<String>,
    fallbackAnchor: Rect,
): List<OverlapEntry> {
    val active = courses.filter { it.isActiveInWeek(week) }
    if (active.size < 2) return emptyList()
    val conflicting = active.filter { course ->
        active.any { other ->
            other.id != course.id && CourseTimeResolver.timeOverlaps(course, other, sectionTimes)
        }
    }
    if (conflicting.size < 2) return emptyList()
    val layerOrder = sourceLayerOrder.ifEmpty { courses.map { it.id } }
    val clickedId = courses.firstOrNull()?.id
    val entries = conflicting.mapNotNull { course ->
        CourseTimeResolver.minuteRange(course, sectionTimes)?.let { (start, end) ->
            val rest = cardShots[course.id]?.rect
                ?: sourceAnchors[course.id]
                    ?.takeIf { it.width > 0f && it.height > 0f }
                ?: fallbackAnchor
            OverlapEntry(
                course = course,
                startMinute = start,
                endMinute = end,
                sourceRect = rest,
                // 被点卡以点按时的位姿起步，与抬手瞬间的卡一致
                enterRect = if (course.id == clickedId &&
                    fallbackAnchor.width > 0f && fallbackAnchor.height > 0f
                ) fallbackAnchor else rest,
                sourceShot = cardShots[course.id],
                layer = layerOrder.indexOf(course.id).takeIf { it >= 0 }
                    ?: conflicting.indexOf(course),
            )
        }
    }
    return if (entries.size == conflicting.size) {
        entries.sortedWith(
            compareBy<OverlapEntry> { it.startMinute }
                .thenByDescending { it.layer }
                .thenBy { it.course.id }
        )
    } else emptyList()
}

/** 分钟数 →「HH:mm」，跨天余数按当天时间显示。 */
private fun minuteLabel(minutes: Int): String {
    val dayMinutes = ((minutes % MinutesPerDay) + MinutesPerDay) % MinutesPerDay
    val hour = dayMinutes / 60
    val minute = dayMinutes % 60
    val hh = if (hour < 10) "0$hour" else hour.toString()
    val mm = if (minute < 10) "0$minute" else minute.toString()
    return "$hh:$mm"
}

/** 时间轴视图的整点刻度（含起点所在整点）。 */
private fun hourMarks(spanStart: Int, spanEnd: Int): List<Int> = buildList {
    var hour = ((spanStart + 59) / 60) * 60
    while (hour <= spanEnd) {
        add(hour)
        hour += 60
    }
}

// ── 形变几何 ─────────────────────────────────────────────────────────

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

private data class ClipRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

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
    val clipWidth = (anchorWidth / scale + (width - anchorWidth / scale) * p)
        .coerceIn(0f, width)
    val clipHeight = (anchorHeight / scale + (height - anchorHeight / scale) * p)
        .coerceIn(0f, height)
    return ClipRect(
        left = (width - clipWidth) * 0.5f,
        top = (height - clipHeight) * 0.5f,
        width = clipWidth,
        height = clipHeight,
    )
}

/** 冲突描边：按当前帧可见矩形与 G2 圆角绘制，不参与卡片裁剪。 */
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
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(visualRadiusPx() + stroke / 2f),
            style = style,
        )
        else -> Unit
    }
}

/** 形变几何：等比缩放 + 居中裁切，宽高可分别按进度推进。 */
private data class MorphGeometry(val scale: Float, val clip: ClipRect)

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

/** 按进度在源圆角与目标圆角之间插值，并按缩放反算可见区域。 */
private class ExpandClipShape(
    private val progressX: State<Float>,
    private val progressY: State<Float>,
    private val anchorWidth: Float,
    private val anchorHeight: Float,
    private val sourceRadiusPx: Float,
    private val targetRadiusPx: Float,
    private val splitAxes: Boolean = false,
) : Shape {
    constructor(
        progress: State<Float>,
        anchorWidth: Float,
        anchorHeight: Float,
        sourceRadiusPx: Float,
        targetRadiusPx: Float,
    ) : this(progress, progress, anchorWidth, anchorHeight, sourceRadiusPx, targetRadiusPx)

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val px = progressX.value.coerceIn(0f, 1f)
        val py = progressY.value.coerceIn(0f, 1f)
        val geometry = if (splitAxes) {
            morphGeometry(size.width, size.height, anchorWidth, anchorHeight, px, py)
        } else {
            val start = startScale(anchorWidth, anchorHeight, size)
            MorphGeometry(
                scale = start + (1f - start) * px,
                clip = clipRectAt(px, size.width, size.height, anchorWidth, anchorHeight, start),
            )
        }
        val scale = geometry.scale
        val clip = geometry.clip
        val visualRadius = sourceRadiusPx + (targetRadiusPx - sourceRadiusPx) * px
        val radius = (visualRadius / scale)
            .coerceIn(0f, minOf(clip.width, clip.height) * 0.5f)
        if (radius <= 0f) {
            return Outline.Rectangle(Rect(clip.left, clip.top, clip.left + clip.width, clip.top + clip.height))
        }
        val path = Continuity.Default
            .createRoundedRectanglePathSegments(
                width = clip.width.toDouble(), height = clip.height.toDouble(),
                topLeft = radius.toDouble(), topRight = radius.toDouble(),
                bottomRight = radius.toDouble(), bottomLeft = radius.toDouble(),
            )
            .toPath()
        path.translate(Offset(clip.left, clip.top))
        return Outline.Generic(path)
    }
}

private fun LayoutCoordinates.rootRect(): Rect {
    val origin = localToRoot(Offset.Zero)
    return Rect(origin.x, origin.y, origin.x + size.width, origin.y + size.height)
}
