/**
 * 课程卡展开浮层：从被点的卡片原地展开；组内有本周真冲突时先并排摊开，再切到整槽列表。
 */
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
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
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
import com.haooz.nexioui.icon.extended.ChevronBackward
import com.haooz.nexioui.icon.extended.More
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.motion.OobeCubicOutEasing
import com.haooz.nexioui.motion.OobeQuartOutEasing
import com.haooz.nexioui.navigationback.NavigationBackHandlerFor
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberCombinedBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.shape.Continuity
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import com.haooz.softglass.shape.toPath
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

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

/**
 * 切页驱动与单卡错落共用同一条缓动。
 * 驱动时长按卡数拉长到「单卡时长 × 错落倍数」，所以每张卡的时间窗恒定，卡越多只是依次延后。
 */
private val PageSwitchEasing = OobeQuartOutEasing

/** 单卡切页时长：展开（并排→列表）纵向更快，收起（列表→并排）横向更快。 */
private const val PageSwitchDurationMs = 520
private const val PageSwitchDurationYMs = 340
private const val PageSwitchBackDurationMs = 340
private const val PageSwitchBackDurationYMs = 520

/** 无像素卡退场时缩到的尺寸比例。 */
private const val ExitShrinkTo = 0.4f

/** 源卡像素淡完的位置（占整段进度的比例）：浮层首帧 0.5，并排卡 0.42。 */
private const val SnapshotFadeEnd = 0.5f
private const val StageShotFadeEnd = 0.42f

/** 列表宽卡圆角。 */
private val TargetCornerRadius = 20.dp
/** 并排窄卡圆角。 */
private val OverlapCardCornerRadius = 16.dp
/** 并排列的最小宽度：课再多也不挤成一条。 */
private val OverlapCardMinWidth = 84.dp

/** 左侧时间列宽度，与课表网格的节次列同档。 */
private val OverlapAxisWidth = 36.dp

private val OverlapStageStartPad = 18.dp
private val OverlapStageEndPad = 16.dp
private val OverlapCardGap = 10.dp

/** 并排态纵向比例：45 分钟占 100dp，比课表网格（1.2dp/分钟）更松，展开后更好读。 */
private val OverlapSectionHeight = 100.dp
private const val OverlapSectionMinutes = 45

/** 每分钟纵向长度（dp/分钟）；刻度与卡片共用它，位置才对得上。 */
private val OverlapMinuteHeight = OverlapSectionHeight / OverlapSectionMinutes.toFloat()

/** 底部按钮的占位高度，滚动内容不会被它压住。 */
private val FabReserve = 124.dp

/** 星期标题距顶部的留白。 */
private val OverlapHeaderTopSpace = 32.dp

private val AddButtonSize = 56.dp
private val AddButtonIconSize = 26.dp
/** 返回按钮与加号之间的空隙，也是绕加号旋转的最终半径增量。 */
private val ActionButtonGap = 12.dp

/** 无截图卡入场时从上方落位的位移；不能超过卡片间距 12dp，否则会伸进上方卡片的地盘被压出硬边。 */
private val RevealLiftDp = 12.dp

private const val MinutesPerDay = 24 * 60

// ── 浮层入口 ─────────────────────────────────────────────────────────

/**
 * 课程卡展开浮层。
 *
 * 组内存在本周真冲突时分两段：先按真实时间并排摊开冲突卡（底部「更多」），
 * 点「更多」后上翻为整槽课程列表（底部加号 + 返回）。无冲突时直接进列表段。
 *
 * @param onNoteSave 保存备注；第二个参数是周次，null 表示不分周的全局备注。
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
    /** 按钮采样用的底层页面层；再与浮层本体层组合，采到页面透出的内容。 */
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
    var pageTransitionSeq by remember { mutableIntStateOf(0) }
    var handoffShots by remember { mutableStateOf<Map<String, CourseCardShot>>(emptyMap()) }
    var handoffFroms by remember { mutableStateOf<Map<String, Rect>>(emptyMap()) }
    var snapshotTarget by remember { mutableStateOf<Rect?>(null) }
    var listTarget by remember { mutableStateOf<Rect?>(null) }
    val overlapRects = remember { mutableStateMapOf<String, Rect>() }
    val overlapCaptures = rememberCourseCardCaptures()
    val submitAdd by rememberUpdatedState(onAdd)

    // 整体切换进度取两轴里更慢的那个：两轴时长不同，必须等长轴播完才算完全归位。
    val pageOverall by remember(page, pageY) {
        derivedStateOf { minOf(page.value, pageY.value) }
    }
    val showAdd by remember(pageOverall) { derivedStateOf { pageOverall >= 0.5f } }
    val handedOff by remember(pageOverall, hasOverlapPage) {
        derivedStateOf { hasOverlapPage && pageOverall >= 0.995f }
    }
    // 卡片走哪条时间曲线：只在正常起步时按方向切换；被打断时沿用当前曲线，
    // 卡片进度因此始终是驱动值的连续函数，从哪打断就从哪接着走，不会跳回。
    var pageLeaving by remember { mutableStateOf(false) }

    val motion = remember(scale, trans, page, pageY, closing, pageLeaving) {
        ExpandMotion(scale, page, pageY, closing, pageLeaving)
    }
    val handoff = remember(handoffShots, handoffFroms) { OverlapHandoff(handoffShots, handoffFroms) }
    // 列表段的错落序号沿用并排段的顺序，避免两张卡切页时错落次序对不上。
    val overlapOrder = remember(overlapEntries) {
        overlapEntries.withIndex().associate { (index, entry) -> entry.course.id to index }
    }
    // 没有并排段时卡片直接进列表：按实际展示的全部课程错落。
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
        // 已经在朝这个方向走就不重启，避免同向连点把曲线重放一遍。
        if (page.targetValue == target.toFloat() && pageY.targetValue == target.toFloat()) return
        // 可打断：新方向立刻接管上一段，只有正常起步才切换卡片曲线方向。
        val interrupted = pageTransition?.isActive == true
        if (!interrupted) pageLeaving = target == 0
        pageTransition?.cancel()
        val seq = ++pageTransitionSeq
        pageTransition = scope.launch {
            try {
                if (target == 1) {
                    // 回程没播完又往前时不重拍：交接素材还在，直接复用。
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
                // 驱动与单卡错落共用同一曲线：单卡时长恒定，总时长随卡数拉长。
                // 展开纵向更快，收起横向更快，打断后同样走这套时长。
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
                // 只有最新一段播完才清引用，被打断的旧段不要清掉新段。
                if (seq == pageTransitionSeq) pageTransition = null
            }
        }
    }

    fun goBack() {
        if (closing) return
        // 返回：列表段先回并排段，并排段再退出；切页动画进行中也按当前方向反向。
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

    // 无并排段时列表段就是首屏，直接置位。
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
    // 浮层画面（含压暗）单独录一层，底部按钮放在层外：玻璃采样才不会采到自己。
    val overlayRecordLayer = rememberLayerBackdrop()
    // 页面在下、浮层在上：按钮玻璃采到浮层及其下透出的页面内容。
    val actionButtonBackdrop = rememberCombinedBackdrop(addButtonBackdrop, overlayRecordLayer)
    val listScroll = rememberScrollState()
    // 并排段的滚动状态放在浮层这一层持有：列表段期间底板会整体卸载，
    // 状态留在子里会被重置，切回来就丢了纵向/横向的滚动量。
    val overlapVerticalScroll = rememberScrollState()
    val overlapHorizontalScroll = rememberScrollState()
    // 形变期间并排段在列表段之下，时间轴要单独提到最上层重绘，这里存它的几何。
    var axisHostLayout by remember { mutableStateOf<OverlapLayout?>(null) }
    var axisHostRect by remember { mutableStateOf(Rect.Zero) }
    // 整层按量化后的可见量做 key：动画/滚动时逐帧重录，静止后不再重录。
    // 用 mustRecord 读动画值不行——弹簧尾段浮点抖动会让它每帧都“变了”，浮层因此永不停歇。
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

    // 三层叠放：录制层（压暗 + 并排态 / 列表段）→ 底部按钮。按钮 zIndex 最高，始终可点。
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
            // 压暗也属于浮层画面，放进录制层内，按钮采样时才能采到压暗后的效果。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(dimColor.copy(alpha = (scale.value * 0.5f).coerceIn(0f, 0.5f)))
                    },
            )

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
                    verticalScroll = overlapVerticalScroll,
                    horizontalScroll = overlapHorizontalScroll,
                    onCardMeasured = { id, rect ->
                        overlapRects[id] = rect
                        if (handoff.active) handoffFroms = handoffFroms + (id to rect)
                        if (id == leadId) snapshotTarget = rect
                    },
                    onAxisHost = { axisLayout, axisRect ->
                        axisHostLayout = axisLayout
                        axisHostRect = axisRect
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        // 并排段期间盖在列表段之上：纵向滚动只这一层收手势。
                        // 形变期间反过来，列表段在上，时间轴横线不会压到飞行中的卡片。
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

        // 形变期间整块并排段在列表段之下，卡片会盖住左侧刻度：
        // 按测量到的底板位置把同一份时间轴重绘到最上层，横线仍留在底板底层。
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
                    axisMode = request.axisMode,
                    sectionMarks = axisLayout.sectionMarks,
                    spanStart = axisLayout.spanStart,
                    spanEnd = axisLayout.spanEnd,
                    axisTop = axisLayout.minuteTop,
                    axisHeight = axisLayout.contentHeight,
                    modifier = Modifier
                        .offset(x = OverlapStageStartPad)
                        .width(OverlapAxisWidth)
                        .height(axisLayout.contentHeight)
                        // 与星期行、横线同一份在场度：形变过程中一起淡出，不瞬切。
                        .stageAlpha(motion),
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
    /** 错落卡片数，与并排段一致。 */
    staggerCount: Int,
    /** 课程 id → 并排段序号。 */
    staggerOrder: Map<String, Int>,
    interactive: Boolean,
    firstTarget: Rect?,
    sectionTimes: Map<Int, String>,
    /** 由浮层持有：滚动时整层录制要跟着重录，按钮玻璃才不会采到旧帧。 */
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
        modifier = modifier
            .fillMaxSize()
            // 键盘弹出时把整槽列表的可视区收上去，备注输入框由滚动容器自动带入可见区。
            .imePadding()
            .inactiveStageShield(active = interactive, onBlankTap = onBlankTap),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val viewportHeight = maxHeight
            Box(
                modifier = Modifier
                    .fillMaxSize()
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

/** 一张展开卡：按可用素材选择形变、放大淡入或收拢退场。 */
@Composable
private fun ExpandedCourseCard(
    course: Course,
    request: CourseExpandRequest,
    index: Int,
    /** 源界面绘制层级，越大越靠上。 */
    layerZ: Float,
    /** 在并排段里的序号，决定错落起步。 */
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

    // 每张卡自己的时钟：切页与退出都沿用并排段同一档错落，只延迟起步，单卡时长不变。
    // 驱动已是按卡数拉长过的 tween，这里用同一条缓动还原本卡的时间窗，卡数不再影响单卡节奏。
    val cardPage = remember(motion.page, staggerIndex, staggerCount, motion.pageLeaving) {
        derivedStateOf {
            if (motion.pageLeaving) {
                staggeredProgress(
                    p = 1f - motion.page.value,
                    index = staggerIndex,
                    cardCount = staggerCount,
                    easing = PageSwitchEasing,
                    reversed = true,
                )
            } else {
                staggeredProgress(
                    p = motion.page.value,
                    index = staggerIndex,
                    cardCount = staggerCount,
                    easing = PageSwitchEasing,
                )
            }
        }
    }
    val cardPageY = remember(motion.pageY, staggerIndex, staggerCount, motion.pageLeaving) {
        derivedStateOf {
            if (motion.pageLeaving) {
                staggeredProgress(
                    p = 1f - motion.pageY.value,
                    index = staggerIndex,
                    cardCount = staggerCount,
                    easing = PageSwitchEasing,
                    reversed = true,
                )
            } else {
                staggeredProgress(
                    p = motion.pageY.value,
                    index = staggerIndex,
                    cardCount = staggerCount,
                    easing = PageSwitchEasing,
                )
            }
        }
    }
    val cardScale = remember(motion.scale, staggerIndex, staggerCount, motion.closing) {
        derivedStateOf {
            if (motion.closing) {
                staggeredProgress(
                    p = 1f - motion.scale.value,
                    index = staggerIndex,
                    cardCount = staggerCount,
                    easing = OobeCubicOutEasing,
                    reversed = true,
                )
            } else {
                // 卡片直接进列表时也按序错落，曲线与入场 tween（OobeQuartOut）一致。
                staggeredProgress(
                    p = motion.scale.value,
                    index = staggerIndex,
                    cardCount = staggerCount,
                    easing = OobeQuartOutEasing,
                )
            }
        }
    }
    val cardMotion = CardMotion(
        closing = motion.closing,
        pageLeaving = motion.pageLeaving,
        page = cardPage,
        pageY = cardPageY,
        progress = cardScale,
        trans = cardScale,
    )
    // 并排态期间列表卡还在后面藏着，切页开始才播入场；两轴都回位才收起。
    val listStageOpen by remember(motion.page, motion.pageY) {
        derivedStateOf { minOf(motion.page.value, motion.pageY.value) > 0.001f }
    }
    val morphingOuter = mode == CardMode.OverlapToList
    val morphClip = if (morphingOuter && handoffFrom != null) {
        ExpandClipShape(
            progressX = { cardMotion.page.value },
            progressY = { cardMotion.pageY.value },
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
                            glass.conflictAlpha() * (1f - snapshotAlphaAt(cardMotion.page.value))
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
                    // 走 RevealCard 的卡自带在场度，外层必须留 1，否则两份 alpha 相乘会提前淡完。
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
                // 只认自己的实测位：拿首卡位置兜底会让第二张卡先闪在首卡处。
                target = cardRect,
                shot = enterShot,
                sourceRadius = request.sourceCornerRadius,
                motion = cardMotion,
                glass = glass,
                onNoteSave = onNoteSave,
                onEdit = onEdit,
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
    motion: CardMotion,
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
    // 在场度 = 入场进度 与 本卡切页进度 取小；退场再平方，让尾段收得更利落。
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
                progress = motion.progress.value,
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
    motion: CardMotion,
    glass: CourseInfoGlass?,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)?,
) {
    val density = LocalDensity.current
    val clipShape = ExpandClipShape(
        progressX = { motion.progress.value },
        progressY = { motion.progress.value },
        anchorWidth = anchor.width,
        anchorHeight = anchor.height,
        sourceRadiusPx = with(density) { sourceRadius.toPx() },
        targetRadiusPx = with(density) { TargetCornerRadius.toPx() },
    )
    val frame: () -> MorphFrame? = {
        target?.let { morphFrame(anchor, it, motion.progress.value, motion.trans.value) }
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
                                    motion.progress.value.coerceIn(0f, 1f)).toPx()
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
            val alpha = snapshotAlphaAt(motion.progress.value)
            if (alpha <= 0.001f) return@Canvas
            val f = frame() ?: return@Canvas
            drawCardShotInto(shot = sourceShot, dst = f.clip, alpha = alpha)
        }
    }
}

// ── 并排段：冲突卡摊开 ───────────────────────────────────────────────

/** 并排段的一门课：按真实起止分钟定位，[endMinute] 允许越过 24:00。 */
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
 * 挑出该处本周真冲突的课程：本周有课，且与组内另一门课时间重叠。
 * 任一门时间解析失败则整组不进入并排段。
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

/** 并排段：本周真冲突的几门课，从各自原位摊开成按真实时间定位的并排卡。 */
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
    onAxisHost: (OverlapLayout, Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val topInset = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
        val layout = overlapLayout(
            entries = entries,
            sectionTimes = sectionTimes,
            axisMode = axisMode,
            cardSpanWidth = maxWidth - OverlapStageStartPad - OverlapStageEndPad -
                OverlapAxisWidth - OverlapCardGap,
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
                                .padding(start = OverlapStageStartPad),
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
                            startPad = OverlapStageStartPad,
                            horizontalScroll = horizontalScroll,
                            onBoardPlaced = { rect -> onAxisHost(layout, rect) },
                            onCardMeasured = onCardMeasured,
                        )
                        Spacer(modifier = Modifier.height(FabReserve))
                    }
                }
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
    startPad: Dp,
    horizontalScroll: ScrollState,
    onCardMeasured: (String, Rect) -> Unit,
    onBoardPlaced: (Rect) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(layout.contentHeight)
            .onGloballyPositioned { coords ->
                val origin = coords.localToRoot(Offset.Zero)
                onBoardPlaced(
                    Rect(
                        left = origin.x,
                        top = origin.y,
                        right = origin.x + coords.size.width,
                        bottom = origin.y + coords.size.height,
                    ),
                )
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .stageAlpha(motion)
                .drawBehind {
                    val lineColor = Color.White.copy(alpha = if (isDark) 0.10f else 0.16f)
                    // 底板铺满整宽，横线仍按原来的左内边距起笔。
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
        // 卡片列铺满整块底板，用内容起始间距让出时间轴位置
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
            startInset = startPad + OverlapAxisWidth + OverlapCardGap,
            modifier = Modifier.fillMaxSize(),
        )
        // 时间轴压在最上层：滚动中的卡片从它下面穿过，刻度始终可读。
        // 形变期间并排段整体在列表段之下，这块会飞进卡片下面，改由浮层最上层重绘同一份刻度。
        if (!morphing) {
            OverlapTimeAxis(
                axisMode = axisMode,
                sectionMarks = layout.sectionMarks,
                spanStart = layout.spanStart,
                spanEnd = layout.spanEnd,
                axisTop = layout.minuteTop,
                axisHeight = layout.contentHeight,
                modifier = Modifier
                    .offset(x = startPad)
                    .width(OverlapAxisWidth)
                    .height(layout.contentHeight)
                    .stageAlpha(motion),
            )
        }
    }
}

/** 并排卡列：横向可滚动。 */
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
    scrollState: ScrollState,
    /** 内容左端起始间距：让出时间轴宽度，滚动时卡片可以滑进这块区域。 */
    startInset: Dp,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        // 只有列真的放不下时才启用横向滚动，否则滚动容器的裁剪会把飞入中的卡片切掉。
        val needsScroll = layout.columnWidth * entries.size +
            OverlapCardGap * (entries.size - 1) > maxWidth - startInset
        // 入场落位前不挂滚动容器：滚动容器的裁剪会把飞入中的卡片切掉。
        val entrySettled by produceState(initialValue = !needsScroll) {
            if (needsScroll) {
                snapshotFlow { motion.scale.value >= 1f }.first { it }
                value = true
            }
        }
        val scrolled = needsScroll && entrySettled
        val scroller = when {
            // 飞行阶段不挂滚动容器（避免裁切飞出的卡片），只用等量偏移承接滚动位置。
            !scrolled || motion.closing -> Modifier.offset { IntOffset(-scrollState.value, 0) }
            else -> Modifier
                .scrollEndHaptic(
                    hapticFeedbackType = HapticFeedbackType.TextHandleMove,
                    orientation = Orientation.Horizontal,
                )
                .horizontalScroll(scrollState)
        }
        Box(modifier = scroller) {
            Row(
                modifier = Modifier
                    .height(layout.contentHeight)
                    // 按无穷宽测量：否则 Row 会用剩余宽度压缩靠后的列，并把它往里挤，
                    // 导致最后一张卡在动画中偏左、落位后才归位。
                    .wrapContentWidth(align = Alignment.Start, unbounded = true),
                horizontalArrangement = Arrangement.spacedBy(OverlapCardGap),
            ) {
                // 左端间距放进滚动内容：静止位置不变，滚动时这段间距先被吃掉。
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
                // 滚到最右时保留右边距，滚动过程中则不裁在边距线上。
                if (needsScroll) {
                    Spacer(
                        modifier = Modifier.width(
                            (OverlapStageEndPad - OverlapCardGap).coerceAtLeast(0.dp),
                        ),
                    )
                }
            }
        }
    }
}

/**
 * 并排段的一门课：负责「课表原位 → 并排 slot」的开场形变。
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

/** 节次表里的一条刻度：节次号与起止分钟，时间只认节次表。 */
private data class SectionMark(
    val label: String,
    val startMinute: Int,
    val endMinute: Int,
)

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
 * 纵向按真实时间线性排布：时间轴和卡片共用同一坐标，
 * 跨午休等节次空档不会被压成一条线。
 */
private fun overlapLayout(
    entries: List<OverlapEntry>,
    sectionTimes: Map<Int, String>,
    axisMode: ExpandAxisMode,
    cardSpanWidth: Dp,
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

/** 生成落在 [spanStart, spanEnd] 内的节次刻度；跨节课程用整段起止，不拆中间线。 */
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
                    fontSize = 13.sp,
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

/**
 * 底部动作按钮：并排段为「更多」，列表段为「加号」，左侧「返回」只在由并排段进入列表段时出现。
 *
 * 「更多 / 加号」沿同一进度旋转 90° 交接（图标走内容槽，才跟得上按钮自身的图层变换）；
 * 「返回」从加号正下方（6 点）绕到正左方（9 点），半径同时变大，淡入并放大。
 */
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
    // 无并排段时页面直接就是列表，不显示返回；有并排段时直接取切页进度，与图标旋转同源。
    val backProgress = if (hasOverlapPage) motion.page.value.coerceIn(0f, 1f) else 0f
    val radius = AddButtonSize + ActionButtonGap
    Box(
        modifier = modifier
            .width(AddButtonSize * 2 + ActionButtonGap)
            .height(AddButtonSize)
            // 单按钮时左移，让加号/更多留在屏幕正中；返回按钮转出时整组归位居中。
            .offset(x = -(radius / 2) * (1f - backProgress)),
        contentAlignment = Alignment.Center,
    ) {
        IconButton(
            onClick = if (showAdd) onAdd else onMore,
            backdrop = backdrop,
            contentDescription = if (showAdd) SchedStr.addCourse() else CommonStr.more(),
            buttonHeight = AddButtonSize,
            // 加号/更多在上层，旋转贴过来时不会被返回按钮压住。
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
            // 与 HandoffIcon 同一个 page：90° 是加号正下方（6 点），180° 是正左方（9 点）。
            val radians = Math.toRadians(90.0 + 90.0 * backProgress)
            // 半径随进度增长：起步小且贴着加号，越旋越外。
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

/** 交接图标：随切页进度旋转 90°，透明度由调用方按同一进度切分。 */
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

/** 浮层动画时钟，各段卡片在绘制期读取。 */
@Stable
private class ExpandMotion(
    val scale: Animatable<Float, AnimationVector1D>,
    /** 0 = 并排段，1 = 列表段。 */
    val page: Animatable<Float, AnimationVector1D>,
    val pageY: Animatable<Float, AnimationVector1D>,
    val closing: Boolean,
    /** 正在返回并排：退场曲线要更利落。 */
    val pageLeaving: Boolean,
)

/** 单卡读到的时钟：由整段时钟按序号错落换算，切页与退出都走它。 */
private class CardMotion(
    val closing: Boolean,
    val pageLeaving: Boolean,
    val page: State<Float>,
    val pageY: State<Float>,
    /** 入场/退场的展开度；退场时已按本卡错落。 */
    val progress: State<Float>,
    val trans: State<Float>,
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

/** 源卡像素剩余不透明度：进度到 [SnapshotFadeEnd] 即淡完。 */
private fun snapshotAlphaAt(progress: Float): Float =
    (1f - progress / SnapshotFadeEnd).coerceIn(0f, 1f)

/** 并排态整体在场度：形变与切页共同决定；两轴取更慢的那个，长短轴不会提前收场。 */
private fun Modifier.stageAlpha(motion: ExpandMotion): Modifier = graphicsLayer {
    alpha = snapshotAlphaAt(minOf(motion.page.value, motion.pageY.value)) *
        motion.scale.value.coerceIn(0f, 1f)
}

/**
 * 点空白关闭：只认真正落在空白处的点击 —— 位移超过 touchSlop、
 * 或按下已被卡片 / 列表消费的，都不算。
 */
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
                    // 先判位移再消费：positionChanged() 被消费后恒为 false，滑动会误判成点击。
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
/** 形变几何：等比缩放 + 居中裁切。 */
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
    // 位置与尺寸都保留小数：先取整再被外层缩放，会把半像素误差放大成 1dp 级的错位。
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

/** 玻璃参数在浮层内共用，只有圆角随并排 / 列表两种卡不同。 */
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

/** 相对根布局的矩形；形变的起点与终点都用它。 */
private fun LayoutCoordinates.rootRect(): Rect {
    val origin = localToRoot(Offset.Zero)
    return Rect(origin.x, origin.y, origin.x + size.width, origin.y + size.height)
}

/** 空矩形视作不可用。 */
private fun Rect?.usable(): Rect? = this?.takeIf { it.width > 0f && it.height > 0f }
