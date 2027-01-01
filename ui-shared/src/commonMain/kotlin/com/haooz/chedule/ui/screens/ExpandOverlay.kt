/** 课程卡展开浮层 */
package com.haooz.chedule.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.ime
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
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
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
import com.haooz.chedule.ui.activities.classschedule.toCardCourse
import com.haooz.chedule.ui.components.CourseInfoCard
import com.haooz.chedule.ui.components.CourseInfoGlass
import com.haooz.chedule.ui.components.rememberCardRevealState
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.utils.CourseCardCapture
import com.haooz.chedule.ui.utils.CourseCardCaptureRegistry
import com.haooz.chedule.ui.utils.CourseCardCaptureScope
import com.haooz.chedule.ui.utils.CourseCardShot
import com.haooz.chedule.ui.utils.CourseCardSource
import com.haooz.chedule.ui.utils.captureCourseCards
import com.haooz.chedule.ui.utils.cardLayerComparatorBy
import com.haooz.chedule.ui.utils.cardLayerDisplayComparatorBy
import com.haooz.chedule.ui.utils.cardLayerItem
import com.haooz.chedule.ui.utils.cardLayerOrder
import com.haooz.chedule.ui.utils.courseCardCapture
import com.haooz.chedule.ui.utils.rememberCourseCardCapture
import com.haooz.chedule.ui.utils.rememberCourseCardCaptures
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.chedule.ui.utils.screenWidthDp
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.Add
import com.haooz.nexioui.icon.extended.ChevronBackward
import com.haooz.nexioui.icon.extended.More
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.motion.MORPH_BACKGROUND_DIM_LIGHT_CARD
import com.haooz.nexioui.motion.MORPH_OPEN_MILLIS
import com.haooz.nexioui.motion.MORPH_OPEN_TRANS_MILLIS
import com.haooz.nexioui.motion.OobeFifthpowerOutEasing
import com.haooz.nexioui.motion.OobeQuartOutEasing
import com.haooz.nexioui.motion.ExitPassthrough
import com.haooz.nexioui.motion.morphAboveBackdrop
import com.haooz.nexioui.motion.morphDimAlpha
import com.haooz.nexioui.motion.rememberDrivenMorphTransition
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
import com.haooz.softglass.melt.glassTransform
import com.haooz.softglass.platform.isRenderEffectSupported
import com.haooz.softglass.shape.Continuity
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

// ── 对外接口 ─────────────────────────────────────────────────────────

/** 展开态时间轴样式 */
enum class ExpandAxisMode { SECTION, TIMELINE }

/** 展开请求 */
data class CourseExpandRequest(
    val courses: List<Course>,
    /** 点按瞬间的屏幕矩形 */
    val anchor: Rect,
    val viewingWeek: Int,
    /** 每张卡的屏幕位置（展开瞬间兜底） */
    val sourceAnchors: Map<String, Rect> = emptyMap(),
    /** 展开时的源卡页面作用域：隐藏与回查落点只认这一页 */
    val sourceScope: CourseCardCaptureScope? = null,
    /** 展开时选中的源卡实例：退出/续开期间实时取位置 */
    val sourceCaptures: Map<String, CourseCardCapture> = emptyMap(),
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
internal fun AgendaItem.toExpandCourse(viewingWeek: Int): Course =
    toCardCourse(viewingWeek, inlineNote = false)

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

    // 层序项必须按「这条到底是课还是日程」来取：日程在源界面一律算本周，
    // 拿 toExpandCourse 出来的 Course 去问 isActiveInWeek 会把它当成别周的课压到最底下。
    val agendaById = agenda.associateBy { it.id }
    fun Course.layerItem() = agendaById[id]?.cardLayerItem() ?: cardLayerItem(week, sectionTimes)

    // 除点中那张外一律按叠压序排（与本叠在源界面的压法一致），点中的那张永远在首位当形变起点。
    val rest = group.sortedWith(cardLayerComparatorBy { it.layerItem() })
    val all = listOf(target) + rest
    return ExpandCardChain(all, cardLayerOrder(all.map { it.layerItem() }))
}

// ── 时长与常量 ───────────────────────────────────────────────────────

/** 整段开合统一变速，保留原曲线和弹簧越界幅度。 */
private const val ExpandSpeed = 1.12f
private const val ExitStaggerMs = 28

/**
 * 仅用于并排与列表互切，落位后轻微回弹。
 */
private val PageSwitchSpec = spring(
    dampingRatio = 0.78f,
    stiffness = 220f,
    visibilityThreshold = 0.0025f,
)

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

/** 返回按钮水滴登场 / 收回曲线：与搜索框水滴（GlassBud）同一组弹簧 */
private val BackDropExpandSpec = spring(
    dampingRatio = 0.75f,
    stiffness = 10.8f * 10.8f,
    visibilityThreshold = 0.001f,
)
private val BackDropCollapseSpec = spring(
    dampingRatio = 0.92f,
    stiffness = 18f * 18f,
    visibilityThreshold = 0.001f,
)
/** 水滴起始尺寸占最终直径的比例（同「返回今日」水滴 seed） */
private const val BackDropSeedScale = 0.32f
/** 水滴起点朝主按钮方向的偏移（同「返回今日」水滴上扬距离） */
private val BackDropDipDp = 24.dp
/** 返回图标出现时的最大模糊半径（同搜索框水滴图标） */
private val BackDropIconMaxBlur = 8.dp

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
    /** 实时背景状态：缩放、模糊进度、压暗 alpha；由库内 morph 聚合后同步给宿主。 */
    onBackdrop: ((scale: Float, blur: Float, dimAlpha: Float) -> Unit)? = null,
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
    /** 退出动画开始：宿主借此放开挡触摸层，让手势原生落到下层实时页面。 */
    onExitStart: () -> Unit = {},
    /** 退出中被源卡点击反向续开：宿主借此撤回退出态。 */
    onReopen: () -> Unit = {},
    /** 外层叠加的新请求落到仍在退出的同一浮层上：递增触发续开，复用当前动画进度。 */
    reopenSignal: Int = 0,
    /** 仅层序最高的浮层注册返回处理，避免退出中的旧实例抢走系统返回。 */
    backEnabled: Boolean = true,
    useNativeDetailBackdrop: Boolean = false,
) {
    val courses = request.courses
    if (courses.isEmpty()) return

    val scope = rememberCoroutineScope()
    val leadId = courses.first().id
    val liveImeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val currentImeBottom = rememberUpdatedState(liveImeBottom)
    // 退出期间冻结 IME 留白：编辑备注时弹键盘会把卡片顶起，点空白退出后键盘收起若继续改
    // imePadding，卡片布局基座会在形变途中下移，导致退回源卡的落点整体偏移。
    var closingImeBottom by remember(leadId) { mutableStateOf<Dp?>(null) }
    val windowInfo = LocalWindowInfo.current
    val screenWidth = windowInfo.containerSize.width.toFloat()
    val screenHeight = windowInfo.containerSize.height.toFloat()
    val screenCorners = rememberScreenCornerRadiiPx()
    val anchor = request.anchor
    val sourceRadius = request.sourceCornerRadius
    val leadShot = request.cardShots[leadId].pixelShot()
    val sourceRect = leadShot?.rect?.takeIf { it.width > 0f && it.height > 0f } ?: anchor
    // 入场用点按位姿，退场用静止位姿
    val enterRect = anchor.takeIf { it.width > 0f && it.height > 0f } ?: sourceRect
    val morphable = leadShot != null && sourceRect.width > 0f && sourceRect.height > 0f
    val captureViewport = remember(screenWidth, screenHeight) {
        Rect(0f, 0f, screenWidth, screenHeight)
    }
    // 源卡实时位置：已挂载按实时坐标算，完全滑出屏幕停在上次可见位置，回收后退回最后位置。
    fun liveSourceAnchor(courseId: String): Rect {
        val live = request.sourceCaptures[courseId]?.boundsInRoot(captureViewport)
        return (live ?: request.sourceAnchors[courseId] ?: enterRect)
            .takeIf { it.width > 0f && it.height > 0f } ?: enterRect
    }
    val clock = remember(leadId) { ExpandClock() }
    val scale = clock.scale
    val overlapEntries = remember(request, sectionTimes) { buildOverlapEntries(request, sectionTimes) }
    // 日程与课程同一规则：同一时段叠着的卡先摊开，再进详情
    val hasOverlapPage = overlapEntries.size >= 2 &&
        overlapEntries.any { it.course.id == leadId }
    val page = remember(leadId, hasOverlapPage) { Animatable(if (hasOverlapPage) 0f else 1f) }
    var listRequested by remember(page) { mutableStateOf(!hasOverlapPage) }

    var closing by remember(leadId) { mutableStateOf(false) }
    val listImeBottom = if (closing) closingImeBottom ?: liveImeBottom else liveImeBottom
    var reopenRequested by remember(leadId) { mutableStateOf(false) }
    var addAfterClose by remember { mutableStateOf<Course?>(null) }
    var pageTransition by remember { mutableStateOf<Job?>(null) }
    var handoffShots by remember { mutableStateOf<Map<String, CourseCardShot>>(emptyMap()) }
    var handoffFroms by remember { mutableStateOf<Map<String, Rect>>(emptyMap()) }
    var snapshotTarget by remember { mutableStateOf<Rect?>(null) }
    var listTarget by remember { mutableStateOf<Rect?>(null) }
    val overlapRects = remember { mutableStateMapOf<String, Rect>() }
    val overlapCaptures = rememberCourseCardCaptures()
    val submitAdd by rememberUpdatedState(onAdd)
    val currentOnExitStart by rememberUpdatedState(onExitStart)
    val currentOnReopen by rememberUpdatedState(onReopen)
    val dimDark = NexioTheme.isDark

    // 只在指针事件/点击时读取，避免进度过半触发整层重组与命中盾重启
    val addMode = remember(page) { derivedStateOf { page.value >= 0.5f } }
    // 弹簧会越过终点，完全停稳后才卸载并排层。
    // 由切页协程在落定时显式置位，不在组合期读 page.isRunning / page.value，
    // 避免动画起止以外的状态翻转让整个浮层重组。
    var handedOff by remember(page) { mutableStateOf(false) }
    val motion = remember(clock, page, closing) { ExpandMotion(clock, page, closing) }
    val handoff = remember(handoffShots, handoffFroms) { OverlapHandoff(handoffShots, handoffFroms) }
    // 列表段沿用并排段错落序号
    val overlapOrder = remember(overlapEntries) {
        overlapEntries.withIndex().associate { [index, entry] -> entry.course.id to index }
    }
    val directOrder = remember(courses) {
        courses.withIndex().associate { [index, course] -> course.id to index }
    }
    val listStaggerCount = if (hasOverlapPage) overlapEntries.size else courses.size
    val listStaggerOrder = if (hasOverlapPage) overlapOrder else directOrder
    val backdropProgress by remember(clock, listStaggerCount) {
        derivedStateOf { clock.backdropProgress(listStaggerCount) }
    }
    // 列表段始终压在并排段上层：切页期间层级不翻转，避免父布局中途重排
    val listOnTop = listRequested || handoff.active
    val listStageMorphing = handoff.active && !handedOff
    // 列表段卡片是否应当呈现：并排流程里由交接接管点亮，直开流程常亮；不读时间进度
    val listStageVisible = !hasOverlapPage || handoff.active

    // 原生背景不缩放，玻璃采样也须使用原倍率。卡片自身和背景模糊仍跟随展开进度。
    val backgroundTransformProgress = { if (useNativeDetailBackdrop) 0f else backdropProgress }
    val morph = rememberDrivenMorphTransition(
        cardLeft = enterRect.left,
        cardTop = enterRect.top,
        cardWidth = enterRect.width,
        cardHeight = enterRect.height,
        screenHeight = screenHeight,
        screenCornerRadius = screenCorners,
        startCornerRadiusDp = sourceRadius.value,
        progress = { backdropProgress },
        backgroundScaleProgress = backgroundTransformProgress,
        backgroundDimProgress = backgroundTransformProgress,
        closing = { closing },
        onReopen = {
            reopenRequested = true
            closing = false
            currentOnReopen()
        },
        sourceBounds = { liveSourceAnchor(leadId) },
    )
    LaunchedEffect(reopenSignal) {
        if (reopenSignal > 0 && closing) morph.reopen()
    }
    val sourceScaleState = morph.sourceScale
    val sourceScale: () -> Float = remember(sourceScaleState) {
        { sourceScaleState.value.coerceIn(0.01f, 1f) }
    }
    val screenCenterX = screenWidth * 0.5f
    val screenCenterY = screenHeight * 0.5f
    if (onBackdrop != null) {
        val reportBackdrop by rememberUpdatedState(onBackdrop)
        LaunchedEffect(morph.state, morph.backgroundScale, morph.backgroundBlur, dimDark) {
            snapshotFlow {
                Triple(
                    morph.backgroundScale.value,
                    morph.backgroundBlur.value,
                    morph.state.value.bgAlpha,
                )
            }.collect { [scale, blur, bgAlpha] ->
                reportBackdrop(
                    scale,
                    blur,
                    bgAlpha.morphDimAlpha(dimDark, MORPH_BACKGROUND_DIM_LIGHT_CARD),
                )
            }
        }
    }

    fun beginClose() {
        if (closing) return
        closingImeBottom = currentImeBottom.value
        closing = true
        currentOnExitStart()
    }

    fun closeOverlay() {
        beginClose()
    }

    fun transitionPage(toList: Boolean) {
        if (closing || listRequested == toList) return
        // 截图期间也记住目标，反向操作可立即取消等待。取消协程前保留弹簧速度。
        listRequested = toList
        if (!toList) handedOff = false
        val velocity = page.velocity
        pageTransition?.cancel()
        pageTransition = scope.launch {
            if (toList && !handoff.active) {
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
                handoffFroms = captured.mapValues { [id, shot] -> overlapRects[id] ?: shot.rect }
                handoffShots = captured
                // 交接快照先落一帧再起动画，避免拍快照与动画首帧挤在同一帧卡顿
                withFrameNanos { }
            } else if (!toList && handedOff) {
                // 先让并排卡在原来的滚动位置重新测量，再沿同一条轨迹返回。
                withFrameNanos { }
            }
            page.animateTo(if (toList) 1f else 0f, PageSwitchSpec, initialVelocity = velocity)
            if (toList) {
                if (listRequested && !closing && page.value >= 1f) handedOff = true
            } else {
                handoffShots = emptyMap()
                handoffFroms = emptyMap()
            }
        }
    }

    fun goBack() {
        if (closing) return
        if (hasOverlapPage && (listRequested || page.value > 0f || handoffShots.isNotEmpty())) {
            transitionPage(toList = false)
        } else {
            beginClose()
        }
    }

    fun requestAdd() {
        val add = submitAdd
        if (!closing && add != null) {
            addAfterClose = courses.first()
            beginClose()
        }
    }

    NavigationBackHandlerFor(enabled = backEnabled, onBackCompleted = { goBack() }, onBackCancelled = {})

    LaunchedEffect(page) {
        pageTransition?.cancel()
        handoffShots = emptyMap()
        handoffFroms = emptyMap()
    }

    // 收起会取消入场，冻结每张卡当前的尺寸与纵向位置，再从这里退回。
    LaunchedEffect(clock, closing) {
        pageTransition?.cancel()
        handoffShots = emptyMap()
        handoffFroms = emptyMap()
        if (!closing) {
            addAfterClose = null
            if (reopenRequested) {
                reopenRequested = false
                clock.reopen()
            } else {
                // 首帧留给初始化：浮层挂载后的测量、采样层与源卡快照先在起点位姿上屏，
                // 不消费这一帧进度；等它过去再起时钟，动画就不会跑在还没就绪的画面上。
                withFrameNanos { }
                withFrameNanos { }
                clock.open()
            }
        } else {
            clock.close(listStaggerCount)
            addAfterClose?.let { submitAdd?.invoke(it) }
            addAfterClose = null
            onDismiss()
        }
    }

    // 全屏详情卡的高光描边比网格卡 ×1.2：edgeWidth 决定描边厚度，两档方向光决定亮度
    val detailGlassStyle = remember(glassStyle) {
        glassStyle?.copy(
            edgeWidth = glassStyle.edgeWidth * DETAIL_RIM_GAIN,
            lightIntensity = glassStyle.lightIntensity * DETAIL_RIM_GAIN,
            lightOppositeIntensity = glassStyle.lightOppositeIntensity * DETAIL_RIM_GAIN,
        )
    }
    // 退出穿透（NexioUI ExitPassthrough）会把浮层内容层整体平移出命中测试；
    // 采样层在平移子树之外的玻璃会带上这个位移，采样落空导致材质消失，这里抵消平移。
    // 同时底层页面被 morph 绕屏幕中心缩放，采样层录的仍是未缩放内容，需按当前背景倍率补偿。
    val backgroundScale: () -> Float = remember(morph) { { morph.backgroundScale.value } }
    val screenCenter = remember(screenCenterX, screenCenterY) {
        Offset(screenCenterX, screenCenterY)
    }
    val samplingGlassBackdrop = remember(glassBackdrop, backgroundScale, screenCenter) {
        glassBackdrop?.let {
            DisplacedSamplingBackdrop(
                BackgroundScaledBackdrop(it, backgroundScale, screenCenter)
            ) { closing }
        }
    }
    // 并排卡与列表卡共用同一份提亮后的描边样式，切页时不能跳档
    val [compactGlass, glass] = remember(
        samplingGlassBackdrop, detailGlassStyle, glassBacking, glassTintAlpha,
        glassSurfaceAlpha, glassBlurSigmaPx, isDark,
    ) {
        fun build(radius: Float) = courseGlass(
            cornerRadius = radius,
            backdrop = samplingGlassBackdrop,
            style = detailGlassStyle,
            tintAlpha = glassTintAlpha,
            surfaceAlpha = glassSurfaceAlpha,
            blurSigmaPx = glassBlurSigmaPx,
            solidBacking = glassBacking,
            isDark = isDark,
        )
        build(OverlapCardCornerRadius.value) to build(TargetCornerRadius.value)
    }

    // 按钮放在录制层外，避免玻璃自采样
    val fallbackRecordLayer = rememberLayerBackdrop()
    val overlayRecordLayer = recordBackdrop ?: fallbackRecordLayer
    // 按钮玻璃采样页面层（在退出穿透平移子树之外）需同样抵消位移；浮层自录层同在子树内不用补
    val buttonPageBackdrop = remember(addButtonBackdrop, backgroundScale, screenCenter) {
        DisplacedSamplingBackdrop(
            BackgroundScaledBackdrop(addButtonBackdrop, backgroundScale, screenCenter)
        ) { closing }
    }
    val actionButtonBackdrop = rememberCombinedBackdrop(buttonPageBackdrop, overlayRecordLayer)
    val listScroll = rememberScrollState()
    // 滚动状态须由浮层持有，底板卸载不丢
    val overlapVerticalScroll = rememberScrollState()
    val overlapHorizontalScroll = rememberScrollState()
    // 时间轴几何，供最上层重绘
    var axisHostLayout by remember { mutableStateOf<OverlapLayout?>(null) }
    var axisHostRect by remember { mutableStateOf(Rect.Zero) }
    var axisHostStartPad by remember { mutableStateOf(OverlapStageStartPad) }
    // 量化可见量作录制指纹：mustRecord 在绘制期读值，进度变化不再重组整个浮层
    val overlayRecordGate = remember(page, clock, listScroll) {
        OverlayRecordGate(page, clock, listScroll) { backdropProgress }
    }

    // 退出期间照常播放自己的退场动画，但把交互层移出命中测试，手势原生穿透到下层页面。
    ExitPassthrough(
        active = { closing },
        modifier = Modifier
            .fillMaxSize()
            // 外层根同时承载层序与上层并行形变的整屏模糊/压暗；放内部会被外层宿主挡住 zIndex。
            .morphAboveBackdrop(morph, dimLightMax = MORPH_BACKGROUND_DIM_LIGHT_CARD),
        live = true,
    ) {
    // 录制层在下，按钮最上层始终可点
    Box(
        modifier = Modifier
            .fillMaxSize()
            .tapToDismiss { closeOverlay() },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(
                    overlayRecordLayer,
                    recordKey = overlayRecordGate,
                    mustRecord = overlayRecordGate.mustRecord,
                ),
        ) {
            // 首帧由源卡像素顶住
            if (leadShot != null && !hasOverlapPage && enterRect.width > 0f) {
                SourceCardShot(
                    shot = leadShot,
                    rect = enterRect,
                    radius = sourceRadius,
                    sourceScale = sourceScale,
                    screenCenterX = screenCenterX,
                    screenCenterY = screenCenterY,
                    alpha = { if (snapshotTarget == null) 1f else 0f },
                )
            }

            if (hasOverlapPage && !handedOff) {
                OverlapStage(
                    entries = overlapEntries,
                    viewingWeek = request.viewingWeek,
                    sourceCornerRadius = sourceRadius,
                    motion = motion,
                    sourceAnchor = { id -> liveSourceAnchor(id) },
                    sourceScale = sourceScale,
                    screenCenterX = screenCenterX,
                    screenCenterY = screenCenterY,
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
                        // 退场透传把内容层移出命中测试，root 坐标会整体偏移；退场沿用关闭前的落位
                        if (!closing) {
                            if (overlapRects[id] != rect) overlapRects[id] = rect
                            if (handoff.active && handoffFroms[id] != rect) {
                                handoffFroms = handoffFroms + (id to rect)
                            }
                            if (id == leadId) snapshotTarget = rect
                        }
                    },
                    onAxisHost = { axisLayout, axisRect, axisStartPad ->
                        if (!closing) {
                            axisHostLayout = axisLayout
                            axisHostRect = axisRect
                            axisHostStartPad = axisStartPad
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(if (listOnTop) 0f else 1f)
                        .inactiveStageShield(
                            active = { page.value < 0.5f },
                            onBlankTap = { closeOverlay() },
                        ),
                )
            }

            CourseListStage(
                request = request,
                motion = motion,
                glass = glass,
                leadId = leadId,
                leadEnterRect = enterRect,
                sourceAnchor = { id -> liveSourceAnchor(id) },
                sourceScale = sourceScale,
                screenCenterX = screenCenterX,
                screenCenterY = screenCenterY,
                morphable = morphable,
                handoff = handoff,
                staggerCount = listStaggerCount,
                staggerOrder = listStaggerOrder,
                interactive = { addMode.value },
                stageMorphing = listStageMorphing,
                listStageVisible = listStageVisible,
                firstTarget = listTarget,
                sectionTimes = sectionTimes,
                imeBottom = listImeBottom,
                scrollState = listScroll,
                onLeadMeasured = { rect ->
                    if (!closing) {
                        listTarget = rect
                        snapshotTarget = rect
                    }
                },
                onBlankTap = { closeOverlay() },
                onNoteSave = onNoteSave,
                onEdit = onEdit,
                modifier = Modifier.zIndex(if (listOnTop) 1f else 0f),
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
                        staggerCount = overlapEntries.size,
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
                showAdd = { addMode.value },
                describeAdd = listRequested,
                hasOverlapPage = hasOverlapPage,
                backExpanded = hasOverlapPage && listRequested,
                onMore = { transitionPage(toList = true) },
                onAdd = { requestAdd() },
                onBack = { goBack() },
                backdrop = actionButtonBackdrop,
                iconTint = NexioTheme.colorScheme.onSurfaceContainer.copy(alpha = 0.8f),
            )
        }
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
    leadEnterRect: Rect,
    sourceAnchor: (String) -> Rect,
    sourceScale: () -> Float,
    screenCenterX: Float,
    screenCenterY: Float,
    morphable: Boolean,
    handoff: OverlapHandoff,
    /** 错落卡片数 */
    staggerCount: Int,
    /** 课程 id → 并排段序号 */
    staggerOrder: Map<String, Int>,
    interactive: () -> Boolean,
    /** 仅交接形变期挂左侧淡出遮罩与保持层，静止列表不占离屏层 */
    stageMorphing: Boolean,
    /** 列表卡入场开关，由切页目标/交接态驱动 */
    listStageVisible: Boolean,
    firstTarget: Rect?,
    sectionTimes: Map<Int, String>,
    /** 列表区底部 IME 留白；退出时固定为关闭瞬间的值，避免键盘收起改变卡片布局基座 */
    imeBottom: Dp,
    /** 由浮层持有，随滚动重录 */
    scrollState: ScrollState,
    onLeadMeasured: (Rect) -> Unit,
    onBlankTap: () -> Unit,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val layerIndex = remember(request.sourceLayerOrder) {
        request.sourceLayerOrder.withIndex().associate { [index, id] -> id to index }
    }
    val courses = remember(request.courses, request.sourceLayerOrder) {
        request.courses.sortedWith(
            cardLayerDisplayComparatorBy(request.sourceLayerOrder) { it.id }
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

    // 编辑时缩小滚动视口，让输入框能滚到键盘上方。退出时将冻结的留白移到滚动内容
    // 内部，保持卡片位置和滚动范围不变，同时让滚动裁剪和淡出蒙层覆盖整个回落路径。
    val exitInset = if (motion.closing) imeBottom else 0.dp
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = imeBottom - exitInset)
            .inactiveStageShield(active = interactive, onBlankTap = onBlankTap),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val viewportHeight = (maxHeight - exitInset).coerceAtLeast(0.dp)
            // 与并排段共用左侧淡出，仅形变期挂载
            val fadeInset = stageFadeInset(overlapContentStartPad())
            val fadeMask = if (stageMorphing) {
                Modifier.leftFadeMask(
                    motion,
                    fadeInset,
                    tablet = isTabletWidth(),
                    staggerCount = staggerCount,
                )
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(fadeMask)
                    .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove)
                    .verticalScroll(scrollState)
                    .padding(bottom = exitInset),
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
                                leadEnterRect = leadEnterRect,
                                sourceAnchor = sourceAnchor,
                                sourceScale = sourceScale,
                                screenCenterX = screenCenterX,
                                screenCenterY = screenCenterY,
                                morphable = morphable,
                                handoff = handoff,
                                listStageVisible = listStageVisible,
                                holdRevealLayer = stageMorphing,
                                firstTarget = firstTarget,
                                glass = glass?.withConflict(course.id in conflictIds) {
                                    if (motion.closing) {
                                        (motion.clock.scale.value / 0.3f).coerceIn(0f, 1f)
                                    } else {
                                        motion.clock.scale.value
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
    leadEnterRect: Rect,
    sourceAnchor: (String) -> Rect,
    sourceScale: () -> Float,
    screenCenterX: Float,
    screenCenterY: Float,
    morphable: Boolean,
    handoff: OverlapHandoff,
    listStageVisible: Boolean,
    holdRevealLayer: Boolean,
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
    val exitAnchor: () -> Rect = { sourceAnchor(course.id) }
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
    // 退场统一沿首卡位收拢（实时跟源卡）
    val leadAnchor: () -> Rect = { sourceAnchor(leadId) }

    val mode = when {
        motion.closing && (isLead || exitShot != null) -> CardMode.MorphOut
        motion.closing -> CardMode.Collapse
        handoffActive -> CardMode.OverlapToList
        handoff.active -> CardMode.Reveal
        enterShot != null -> CardMode.MorphIn
        else -> CardMode.Reveal
    }

    // 各卡从同一弹簧取进度。纵向稍领先，反向时原路返回，不切换进度公式。
    val cardPage = remember(motion.page, staggerIndex, staggerCount) {
        val lag = 0.6f * staggerIndex / (staggerCount - 1).coerceAtLeast(2)
        derivedStateOf { staggeredProgress(motion.page.value.coerceIn(0f, 1f), lag) }
    }
    val cardPageY = remember(cardPage) {
        derivedStateOf { staggeredProgress(cardPage.value, -0.36f) }
    }
    val spread = rememberSpreadProgress(motion.clock, staggerIndex, staggerCount)
    val cardMotion = CardMotion(
        closing = motion.closing,
        page = cardPage,
        pageY = cardPageY,
        progress = spread.scale,
        trans = spread.transY,
    )
    val morphingOuter = mode == CardMode.OverlapToList
    val morphClip = if (morphingOuter && handoffFrom != null) {
        cardClipShape(
            density = density,
            progressX = { cardMotion.page.value },
            progressY = { cardMotion.pageY.value },
            anchor = { handoffFrom },
            sourceRadius = OverlapCardCornerRadius,
            targetRadius = TargetCornerRadius,
        )
    } else {
        null
    }

    val conflictStrokePath = remember { Path() }
    // 形变矩阵挂在外层：卡面与红色描边共用同一份位移与缩放，回弹时描边不可能留在原地。
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(layerZ)
            .onGloballyPositioned { coords ->
                if (!motion.closing) {
                    val rect = coords.rootRect()
                    cardRect = rect
                    if (isLead) onLeadMeasured(rect)
                }
            }
            .graphicsLayer {
                if (morphingOuter) {
                    val base = cardRect
                    if (base == null || handoffFrom == null ||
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
                    // 回弹只带动整张卡，不让裁切框和文字交接也跟着反向播放。
                    val overshoot = pageBounce(motion.page.value)
                    scaleX = geometry.scale * bounceScale(overshoot)
                    scaleY = scaleX
                    translationX = (handoffFrom.center.x - base.center.x) * (1f - px - overshoot)
                    translationY = (handoffFrom.center.y - base.center.y) * (1f - py - overshoot)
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
        // 卡面层：形变期裁到当前可见区域。裁切单独一层，描边才不会被一起裁掉。
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    if (morphingOuter && morphClip != null) {
                        shape = morphClip
                        clip = true
                    }
                },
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
                    sourceScale = sourceScale,
                    screenCenterX = screenCenterX,
                    screenCenterY = screenCenterY,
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
                    holdLayer = false,
                    morphAnchor = leadAnchor,
                    firstTarget = cardRect ?: firstTarget,
                    sourceScale = sourceScale,
                    screenCenterX = screenCenterX,
                    screenCenterY = screenCenterY,
                    glass = glass,
                    onNoteSave = onNoteSave,
                    onEdit = onEdit,
                    agenda = request.agendaOf(course.id),
                )

                CardMode.OverlapToList -> {
                    val from = checkNotNull(handoffFrom)
                    CourseInfoCard(
                        course = course,
                        viewingWeek = request.viewingWeek,
                        onNoteSave = { week, text -> onNoteSave(course, week, text) },
                        onEdit = onEdit,
                        glass = glass,
                        contentModifier = Modifier.fitMorphContent({ from }, cardPage, cardPageY),
                        agenda = request.agendaOf(course.id),
                    )
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val shot = handoffShot ?: return@Canvas
                        val px = cardPage.value
                        val alpha = 1f - handoffFade(px / 0.48f)
                        if (alpha <= 0f) return@Canvas
                        val py = cardPageY.value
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
                            alpha = alpha,
                            outerScale = geometry.scale,
                        )
                    }
                }

                CardMode.MorphIn -> MorphCard(
                    course = course,
                    viewingWeek = request.viewingWeek,
                    anchor = { enterFrom },
                    // 仅用自身实测位，不用兜底
                    target = cardRect,
                    shot = enterShot,
                    sourceRadius = request.sourceCornerRadius,
                    motion = cardMotion,
                    sourceScale = sourceScale,
                    screenCenterX = screenCenterX,
                    screenCenterY = screenCenterY,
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
                    visible = listStageVisible,
                    holdLayer = holdRevealLayer,
                    morphAnchor = if (morphable) leadAnchor else null,
                    firstTarget = cardRect ?: firstTarget,
                    sourceScale = sourceScale,
                    screenCenterX = screenCenterX,
                    screenCenterY = screenCenterY,
                    glass = glass,
                    onNoteSave = onNoteSave,
                    onEdit = onEdit,
                    agenda = request.agendaOf(course.id),
                )
            }
        }
        // 红色冲突描边：与卡面同一层、同一份缩放，画在裁切框外圈，冲过落点时跟着一起走。
        if (morphingOuter && glass?.hasConflict == true) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val from = handoffFrom ?: return@Canvas
                val px = cardMotion.page.value.coerceIn(0f, 1f)
                val py = cardMotion.pageY.value.coerceIn(0f, 1f)
                val a = glass.conflictAlpha() * listContentAlpha(cardMotion.page.value)
                if (a <= 0.001f || size.minDimension < 1f) return@Canvas
                val overshoot = pageBounce(cardMotion.page.value)
                val geometry = morphGeometry(
                    width = size.width,
                    height = size.height,
                    anchorWidth = from.width,
                    anchorHeight = from.height,
                    progressX = px,
                    progressY = py,
                )
                // 这一层随后按 k 缩放，描边与圆角都按同一倍率折算，落到屏幕上仍是 2dp
                val k = (geometry.scale * bounceScale(overshoot)).coerceAtLeast(0.001f)
                val strokeLocal = 2.dp.toPx() / k
                val inflate = strokeLocal / 2f
                val bounce = bounceScale(overshoot)
                val radiusLocal = (
                    (OverlapCardCornerRadius +
                        (TargetCornerRadius - OverlapCardCornerRadius) * px).toPx() * bounce / k
                    ).coerceIn(0f, minOf(geometry.clip.width, geometry.clip.height) * 0.5f)
                val clip = geometry.clip
                val ring = Rect(
                    left = clip.left - inflate,
                    top = clip.top - inflate,
                    right = clip.left + clip.width + inflate,
                    bottom = clip.top + clip.height + inflate,
                )
                conflictStrokePath.buildContinuousRoundedRect(
                    ring.width,
                    ring.height,
                    radiusLocal + inflate,
                )
                conflictStrokePath.translate(ring.topLeft)
                drawPath(
                    path = conflictStrokePath,
                    color = Color(0xFFF44336).copy(alpha = a),
                    style = Stroke(width = strokeLocal),
                )
            }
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
    /** 切页尚未落定：保留图层跟随 page 进度，不因入场动画先结束而撤层 */
    holdLayer: Boolean,
    morphAnchor: (() -> Rect)?,
    firstTarget: Rect?,
    sourceScale: () -> Float,
    screenCenterX: Float,
    screenCenterY: Float,
    glass: CourseInfoGlass?,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)?,
    /** 非空：详情按日程展示 */
    agenda: AgendaItem? = null,
) {
    val reveal = rememberCardRevealState(visible = visible, index = index - 1)
    val collapsing = motion.closing && morphAnchor != null && firstTarget != null
    val animating = reveal.isAnimating || motion.closing
    val present: () -> Float = { minOf(reveal.value, motion.page.value).coerceIn(0f, 1f) }
    val active = collapsing || animating || holdLayer

    val density = LocalDensity.current
    val liftPx = with(density) { RevealLiftDp.toPx() }
    val radiusPx = with(density) { TargetCornerRadius.toPx() }
    var nodeSize by remember { mutableStateOf(IntSize.Zero) }

    val frame: () -> RevealFrame = if (morphAnchor != null && firstTarget != null && motion.closing) {
        {
            collapseFrame(
                anchor = morphAnchor().scaledAroundCenter(sourceScale(), screenCenterX, screenCenterY),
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
    anchor: () -> Rect,
    target: Rect?,
    /** 源卡像素（可为空） */
    shot: CourseCardShot?,
    sourceRadius: Dp,
    motion: CardMotion,
    sourceScale: () -> Float,
    screenCenterX: Float,
    screenCenterY: Float,
    glass: CourseInfoGlass?,
    onNoteSave: (Course, Int?, String) -> Unit,
    onEdit: ((Course) -> Unit)?,
    /** 非空：详情按日程展示 */
    agenda: AgendaItem? = null,
) {
    val density = LocalDensity.current
    val scaledAnchor: () -> Rect = {
        anchor().scaledAroundCenter(sourceScale(), screenCenterX, screenCenterY)
    }
    val clipShape = cardClipShape(
        density = density,
        progressX = { motion.progress.value },
        progressY = { motion.progress.value },
        anchor = scaledAnchor,
        sourceRadius = sourceRadius,
        targetRadius = TargetCornerRadius,
    )
    val frame: () -> MorphFrame? = {
        target?.let { morphFrame(scaledAnchor(), it, motion.progress.value, motion.trans.value) }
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
                        val p = motion.progress.value
                        (sourceRadius + (TargetCornerRadius - sourceRadius) *
                            p.coerceIn(0f, 1f)).toPx() * exitBounceScale(p)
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
            contentModifier = Modifier.fitMorphContent(scaledAnchor, motion.progress),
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
        val [start, end] = CourseTimeResolver.minuteRange(course, sectionTimes)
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
        cardLayerDisplayComparatorBy(layerOrder) { it.course.id }
    )
}

/** 并排段：冲突卡摊开 */
@Composable
private fun OverlapStage(
    entries: List<OverlapEntry>,
    viewingWeek: Int,
    sourceCornerRadius: Dp,
    motion: ExpandMotion,
    sourceAnchor: (String) -> Rect,
    sourceScale: () -> Float,
    screenCenterX: Float,
    screenCenterY: Float,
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
                                .stageAlpha(motion, entries.size)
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
                            sourceAnchor = sourceAnchor,
                            sourceScale = sourceScale,
                            screenCenterX = screenCenterX,
                            screenCenterY = screenCenterY,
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
    sourceAnchor: (String) -> Rect,
    sourceScale: () -> Float,
    screenCenterX: Float,
    screenCenterY: Float,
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
            // 交接期并排卡由列表卡形变接管，只剪掉底板；标题仍走自己的 stageAlpha 淡出
            .then(
                if (morphing) {
                    Modifier.graphicsLayer { alpha = 0f }
                } else {
                    Modifier
                }
            )
            .onGloballyPositioned { coords -> onBoardPlaced(coords.rootRect()) },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .stageAlpha(motion, entries.size)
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
            sourceAnchor = sourceAnchor,
            sourceScale = sourceScale,
            screenCenterX = screenCenterX,
            screenCenterY = screenCenterY,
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
                    staggerCount = entries.size,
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
    sourceAnchor: (String) -> Rect,
    sourceScale: () -> Float,
    screenCenterX: Float,
    screenCenterY: Float,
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
                .leftFadeMask(
                    motion,
                    startInset,
                    tablet = isTabletWidth(),
                    staggerCount = entries.size,
                )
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
                            sourceAnchor = sourceAnchor,
                            sourceScale = sourceScale,
                            screenCenterX = screenCenterX,
                            screenCenterY = screenCenterY,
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
    sourceAnchor: (String) -> Rect,
    sourceScale: () -> Float,
    screenCenterX: Float,
    screenCenterY: Float,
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
    val fromRect: () -> Rect = {
        val raw = if (motion.closing) sourceAnchor(entry.course.id) else entry.enterRect
        raw.scaledAroundCenter(sourceScale(), screenCenterX, screenCenterY)
    }
    val spread = rememberSpreadProgress(motion.clock, index, staggerCount)
    val cardProgress = spread.scale
    val clipShape = cardClipShape(
        density = density,
        progressX = { cardProgress.value },
        progressY = { cardProgress.value },
        anchor = fromRect,
        sourceRadius = sourceCornerRadius,
        targetRadius = OverlapCardCornerRadius,
    )
    val capture = rememberCourseCardCapture(
        courseId = entry.course.id,
        source = CourseCardSource.ExpandStage,
        registry = captureRegistry,
    )

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                if (!motion.closing) {
                    val rect = coords.rootRect()
                    slotRect = rect
                    onMeasured(rect)
                }
            }
            .graphicsLayer {
                val slot = slotRect
                if (slot == null) {
                    alpha = 0f
                    return@graphicsLayer
                }
                val frame = morphFrame(fromRect(), slot, cardProgress.value, spread.transY.value)
                scaleX = frame.scale
                scaleY = frame.scale
                translationX = frame.dx
                translationY = frame.dy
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
                contentModifier = Modifier.fitMorphContent(fromRect, cardProgress),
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
                val p = cardProgress.value
                val a = fromRect()
                val geometry = morphGeometry(size.width, size.height, a.width, a.height, p, p)
                drawCardShotInto(shot, geometry.clip, 1f)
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
): List<SectionMark> = sectionTimes.mapNotNull { [section, range] ->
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
    /** 点击时判定当前是加号还是更多，避免组合期订阅进度 */
    showAdd: () -> Boolean,
    /** 无障碍描述按切页目标切换，不随时间进度重组 */
    describeAdd: Boolean,
    hasOverlapPage: Boolean,
    backExpanded: Boolean,
    onMore: () -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
    backdrop: GlassBackdrop,
    iconTint: Color,
    modifier: Modifier = Modifier,
) {
    val backAppear = remember(hasOverlapPage) {
        Animatable(if (backExpanded) 1f else 0f)
    }
    // 返回钮是否还挂着：收合动画跑完才卸载，避免组合期读 backAppear 导致每帧重组
    var backMounted by remember { mutableStateOf(backExpanded) }
    LaunchedEffect(backExpanded) {
        if (backExpanded) {
            backMounted = true
            // 并排 → 列表首帧在拍快照，水滴动画晚一帧起步避免同帧卡顿
            withFrameNanos { }
            backAppear.animateTo(1f, BackDropExpandSpec)
        } else {
            backAppear.animateTo(0f, BackDropCollapseSpec)
            backMounted = false
        }
    }
    val backSampleBackdrop = remember(backdrop, backAppear) {
        ScaleCompensatedBackdrop(backdrop) { backAppear.value }
    }
    Box(
        modifier = modifier
            .width(AddButtonSize * 2 + ActionButtonGap)
            .height(AddButtonSize)
            // 单按钮时左移保持居中（布局期读 motion.page，不引起组合）
            .offset {
                val p = if (hasOverlapPage) motion.page.value.coerceIn(0f, 1f) else 0f
                IntOffset((-(AddButtonSize + ActionButtonGap).toPx() / 2f * (1f - p)).roundToInt(), 0)
            },
        contentAlignment = Alignment.Center,
    ) {
        IconButton(
            onClick = { if (showAdd()) onAdd() else onMore() },
            backdrop = backdrop,
            contentDescription = if (describeAdd) SchedStr.addCourse() else CommonStr.more(),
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
        if (hasOverlapPage && backMounted) {
            IconButton(
                onClick = onBack,
                backdrop = backSampleBackdrop,
                contentDescription = CommonStr.back(),
                buttonHeight = AddButtonSize,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .glassTransform {
                        // 照抄「返回今日」水滴：seed 缩放 + 14dp 偏移 + 快速淡入，
                        // 横向镜像（起点朝主按钮一侧、枢轴在主按钮方向）；绘制期读动画量
                        val progress = backAppear.value.coerceIn(0f, 1.1f)
                        val scale = BackDropSeedScale + (1f - BackDropSeedScale) * progress
                        transformOrigin = TransformOrigin(1.5f, 0.5f)
                        scaleX = scale
                        scaleY = scale
                        translationX = BackDropDipDp.toPx() * (1f - progress)
                        alpha = (progress / 0.12f).coerceIn(0f, 1f)
                        clip = false
                    },
            ) {
                Icon(
                    imageVector = NexioIcons.ChevronBackward,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier
                        .size(AddButtonIconSize)
                        .offset(x = (-2).dp)
                        .graphicsLayer {
                            val out = backAppear.value.coerceIn(0f, 1f)
                            val revealT = ((out - 0.5f) / 0.4f).coerceIn(0f, 1f)
                            alpha = revealT * revealT * (3f - 2f * revealT)
                            val blurDp = BackDropIconMaxBlur * (1f - out)
                            renderEffect = if (blurDp > 0.05.dp && isRenderEffectSupported()) {
                                val px = blurDp.toPx()
                                BlurEffect(null, px, px, TileMode.Clamp)
                            } else null
                        },
                )
            }
        }
    }
}

/** 退出穿透位移补偿 */
private const val ExitPassthroughDisplacementPx = -1_000_000f

private class DisplacedSamplingBackdrop(
    private val delegate: GlassBackdrop,
    private val displaced: () -> Boolean,
) : GlassBackdrop {
    override val isCoordinatesDependent: Boolean get() = delegate.isCoordinatesDependent
    override val contentVersion: Int get() = delegate.contentVersion

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        if (!displaced()) {
            with(delegate) { drawBackdrop(density, coordinates, layerBlock) }
            return
        }
        withTransform({ translate(ExitPassthroughDisplacementPx, 0f) }) {
            with(delegate) { drawBackdrop(density, coordinates, layerBlock) }
        }
    }
}

/** 给被背景缩放图层缩小的页面采样做补偿 */
private class BackgroundScaledBackdrop(
    private val delegate: GlassBackdrop,
    private val scale: () -> Float,
    private val screenCenter: Offset,
) : GlassBackdrop {
    override val isCoordinatesDependent: Boolean get() = delegate.isCoordinatesDependent
    override val contentVersion: Int get() = delegate.contentVersion

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        val s = scale().coerceIn(0.01f, 1f)
        if (coordinates == null || abs(s - 1f) <= 0.0001f) {
            with(delegate) { drawBackdrop(density, coordinates, layerBlock) }
            return
        }
        val origin = coordinates.positionInRoot()
        val pivot = Offset(screenCenter.x - origin.x, screenCenter.y - origin.y)
        withTransform({ scale(s, s, pivot) }) {
            with(delegate) { drawBackdrop(density, coordinates, layerBlock) }
        }
    }
}

/** 给被外层图层缩放的玻璃做采样补偿 */
private class ScaleCompensatedBackdrop(
    private val delegate: GlassBackdrop,
    private val scale: () -> Float,
) : GlassBackdrop {
    override val isCoordinatesDependent: Boolean get() = delegate.isCoordinatesDependent
    override val contentVersion: Int get() = delegate.contentVersion

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        val s = scale().coerceAtLeast(0.01f)
        if (abs(s - 1f) <= 0.0001f) {
            with(delegate) { drawBackdrop(density, coordinates, layerBlock) }
            return
        }
        withTransform({ scale(1f / s, 1f / s, Offset.Zero) }) {
            with(delegate) { drawBackdrop(density, coordinates, layerBlock) }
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

/** 每段只跑一个线性时钟。错峰在时间域做，避免逐卡反解已经缓动过的进度。 */
@Stable
internal class ExpandClock {
    private val enter = Animatable(0f)
    private val exit = Animatable(0f)
    // 退出途中被源卡点击反向续开：从当前每张卡的位置沿展开曲线补回全屏。
    private val reopen = Animatable(0f)
    private var resumeFrom by mutableStateOf<ResumeSnapshot?>(null)
    // 续开途中再次收起：从当前每张卡的位置沿原收回弹簧落回。
    private var fallFrom by mutableStateOf<ResumeSnapshot?>(null)
    private var lastCount = 1

    // 与 NexioUI MorphTransition 的两组收回弹簧一致；所有卡共享轨迹，只错开采样时间。
    private fun returnSpring(damping: Float, stiffness: Float) = TargetBasedAnimation(
        animationSpec = spring(dampingRatio = damping, stiffness = stiffness, visibilityThreshold = 0.0006f),
        typeConverter = Float.VectorConverter,
        initialValue = 1f,
        targetValue = 0f,
    )

    private val scaleSpring = returnSpring(0.78f, 250f)
    private val transSpring = returnSpring(0.85f, 200f)
    private val springNanos = maxOf(scaleSpring.durationNanos, transSpring.durationNanos)
    private fun exitDuration(count: Int) =
        ((springNanos + 999_999L) / 1_000_000L).toInt() + (count - 1).coerceAtLeast(0) * ExitStaggerMs

    val elapsed: Float get() = resumeFrom?.let { reopen.value } ?: (enter.value + exit.value)
    // 只有卡片可以越过原位，压暗、模糊和按钮透明度不能为负。
    val scale = derivedStateOf { progress(0, 1).coerceIn(0f, 1f) }

    private fun timeline(durationMs: Int) =
        tween<Float>((durationMs / ExpandSpeed).roundToInt(), easing = LinearEasing)

    suspend fun open() {
        resumeFrom = null
        fallFrom = null
        reopen.snapTo(0f)
        exit.snapTo(0f)
        enter.animateTo(1f, timeline(MORPH_OPEN_MILLIS))
    }

    suspend fun close(count: Int) {
        lastCount = count
        if (reopen.value > 0f || resumeFrom != null) {
            // 续开途中再收起：先从当前混合位置起，再沿收回弹簧落回原位。
            val snapshot = snapshotCurrent(count)
            fallFrom = snapshot
            resumeFrom = null
            reopen.snapTo(0f)
            enter.snapTo(1f)
            exit.snapTo(0f)
            exit.animateTo(1f, timeline(exitDuration(count)))
            fallFrom = null
            exit.snapTo(0f)
            enter.snapTo(0f)
            return
        }
        if (enter.value <= 0f) return
        exit.animateTo(1f, timeline(exitDuration(count)))
        resumeFrom = null
        fallFrom = null
        reopen.snapTo(0f)
        exit.snapTo(0f)
        enter.snapTo(0f)
    }

    /** 退出途中反向续开：以当前各卡位置为起点，沿原有展开曲线回到全屏。 */
    suspend fun reopen() {
        if (resumeFrom != null) return
        val count = lastCount.coerceAtLeast(1)
        val snapshot = snapshotCurrent(count)
        resumeFrom = snapshot
        fallFrom = null
        reopen.snapTo(0f)
        enter.snapTo(1f)
        exit.snapTo(0f)
        reopen.animateTo(
            1f,
            timeline(MORPH_OPEN_MILLIS),
        )
        resumeFrom = null
        reopen.snapTo(0f)
        enter.snapTo(1f)
        exit.snapTo(0f)
    }

    /** 背景跟末张卡展开，收起时从当前强度立即退回，不等末张卡起步。 */
    fun backdropProgress(count: Int): Float {
        // 多卡错峰时背景与首卡进度不同，连续换向时独立交接。
        resumeFrom?.let { return resumeProgress(it.backdrop, vertical = false).coerceIn(0f, 1f) }
        fallFrom?.let { return (it.backdrop * remaining(0, 1, vertical = false)).coerceIn(0f, 1f) }
        if (count <= 1 || enter.value >= 1f) return scale.value
        val last = openProgress(count - 1, count, vertical = false)
        return (last * remaining(0, 1, vertical = false)).coerceIn(0f, 1f)
    }

    private fun resumeProgress(from: Float, vertical: Boolean): Float {
        val eased = if (vertical) {
            OobeFifthpowerOutEasing.transform(
                (reopen.value * MORPH_OPEN_MILLIS / MORPH_OPEN_TRANS_MILLIS).coerceIn(0f, 1f)
            )
        } else {
            OobeQuartOutEasing.transform(reopen.value.coerceIn(0f, 1f))
        }
        return from + (1f - from) * eased
    }

    fun progress(index: Int, count: Int, vertical: Boolean = false): Float {
        resumeFrom?.let { return resumeProgress(it.value(index, vertical), vertical) }
        fallFrom?.let { snapshot ->
            val from = snapshot.value(index, vertical)
            return from * remainingAt(index, count, vertical, exit.value)
        }
        return openProgress(index, count, vertical) * remaining(index, count, vertical)
    }

    private fun snapshotCurrent(count: Int): ResumeSnapshot {
        val scaleFrom = FloatArray(count)
        val transFrom = FloatArray(count)
        for (i in 0 until count) {
            scaleFrom[i] = progress(i, count, vertical = false)
            transFrom[i] = progress(i, count, vertical = true)
        }
        return ResumeSnapshot(scaleFrom, transFrom, backdropProgress(count))
    }

    /** 与 MorphTransition 一致：水平位置随尺寸，纵向位移先到。两轴从同一毫秒起步。 */
    private fun openProgress(index: Int, count: Int, vertical: Boolean): Float {
        val lag = 0.84f * index / (count - 1).coerceAtLeast(2)
        val time = staggeredProgress(enter.value, lag)
        return if (vertical) {
            val y = (time * MORPH_OPEN_MILLIS / MORPH_OPEN_TRANS_MILLIS).coerceAtMost(1f)
            OobeFifthpowerOutEasing.transform(y)
        } else {
            OobeQuartOutEasing.transform(time)
        }
    }

    private fun remaining(index: Int, count: Int, vertical: Boolean): Float =
        remainingAt(index, count, vertical, exit.value)

    private fun remainingAt(index: Int, count: Int, vertical: Boolean, exitValue: Float): Float {
        if (exitValue <= 0f) return 1f
        val localMs = exitValue * exitDuration(count) - index * ExitStaggerMs
        if (localMs <= 0f) return 1f
        val trajectory = if (vertical) transSpring else scaleSpring
        return trajectory.getValueFromNanos(localMs.roundToInt() * 1_000_000L)
    }
}

private class ResumeSnapshot(
    private val scaleFrom: FloatArray,
    private val transFrom: FloatArray,
    val backdrop: Float,
) {
    fun value(index: Int, vertical: Boolean): Float {
        val arr = if (vertical) transFrom else scaleFrom
        return if (index in arr.indices) arr[index] else 1f
    }
}

/** 浮层动画时钟 */
@Stable
private class ExpandMotion(
    val clock: ExpandClock,
    /** 0 = 并排段，1 = 列表段 */
    val page: Animatable<Float, AnimationVector1D>,
    val closing: Boolean,
)

/** 单卡时钟 */
private class CardMotion(
    val closing: Boolean,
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

/** 浮层录制指纹：绘制期读进度并量化，避免进度驱动组合期重组 */
private class OverlayRecordGate(
    private val page: Animatable<Float, AnimationVector1D>,
    private val clock: ExpandClock,
    private val scroll: ScrollState,
    private val backdropProgress: () -> Float,
) {
    private var lastKey: Long = Long.MIN_VALUE

    val mustRecord: () -> Boolean = {
        val key = (((clock.elapsed * 100f).toInt().toLong() and 0xFFFF) shl 48) or
            (((page.value * 100f).toInt().toLong() and 0xFFFF) shl 32) or
            (((backdropProgress() * 100f).toInt().toLong() and 0xFFFF) shl 16) or
            (scroll.value.toLong() and 0xFFFF)
        if (key != lastKey) {
            lastKey = key
            true
        } else {
            false
        }
    }
}

/** 同帧起步和落位；正值让后排稍慢，负值让纵向领先。 */
private fun staggeredProgress(t: Float, lag: Float): Float = t * (1f - lag * (1f - t))

private class SpreadProgress(clock: ExpandClock, index: Int, count: Int) {
    val scale = derivedStateOf { clock.progress(index, count) }
    val transY = derivedStateOf { clock.progress(index, count, vertical = true) }
}

@Composable
private fun rememberSpreadProgress(clock: ExpandClock, index: Int, count: Int): SpreadProgress =
    remember(clock, index, count) { SpreadProgress(clock, index, count) }

/**
 * 舞台在场度。压暗、标题、时间轴和网格线走同一条节奏：跟着末张卡展开，
 * 收起时也不等末张卡起步，和背景压暗完全对齐。
 */
private fun stageAlphaValue(motion: ExpandMotion, staggerCount: Int): Float =
    snapshotAlphaAt(motion.page.value) *
        motion.clock.backdropProgress(staggerCount).coerceIn(0f, 1f)

/** 滚层左侧淡出边界 */
private fun stageFadeInset(contentStartPad: Dp): Dp =
    contentStartPad + OverlapAxisWidth + OverlapCardGap

/** 时间列绝对定位 */
private fun Modifier.timeAxisPlacement(
    startPad: Dp,
    height: Dp,
    motion: ExpandMotion,
    /** 并排卡数，决定跟随哪张卡 */
    staggerCount: Int,
): Modifier = this
    .offset(x = startPad)
    .width(OverlapAxisWidth)
    .height(height)
    .stageAlpha(motion, staggerCount)

/** 左缘淡出（DstIn 反向插值） */
private fun Modifier.leftFadeMask(
    motion: ExpandMotion,
    inset: Dp,
    tablet: Boolean,
    /** 并排卡数，决定跟随哪张卡 */
    staggerCount: Int,
): Modifier = this
    .graphicsLayer {
        // 只有遮罩真正生效的那段（并排 → 列表前半程）才开离屏层
        compositingStrategy = if (stageAlphaValue(motion, staggerCount) > 0f) {
            CompositingStrategy.Offscreen
        } else {
            CompositingStrategy.Auto
        }
    }
    .drawWithContent {
        drawContent()
        val width = size.width
        val insetPx = inset.toPx().coerceAtMost(width)
        if (insetPx <= 0f) return@drawWithContent
        val alpha = stageAlphaValue(motion, staggerCount)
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

/** 源卡像素剩余不透明度 */
private fun snapshotAlphaAt(progress: Float): Float =
    (1f - progress / SnapshotFadeEnd).coerceIn(0f, 1f)

/** 并排态整体在场度 */
private fun Modifier.stageAlpha(motion: ExpandMotion, staggerCount: Int): Modifier = graphicsLayer {
    alpha = stageAlphaValue(motion, staggerCount)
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

/** 非当前段命中盾；active 在事件期读取，切页过半不重启手势检测 */
private fun Modifier.inactiveStageShield(
    active: () -> Boolean,
    onBlankTap: () -> Unit,
): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        var shielding = false
        var moved = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (!shielding) {
                if (active()) continue
                shielding = true
                moved = false
                event.changes.forEach { it.consume() }
                continue
            }
            // 先判位移再消费，否则滑动误判点击
            if (event.changes.any { it.position != it.previousPosition }) moved = true
            event.changes.forEach { it.consume() }
            if (event.changes.none { it.pressed }) {
                shielding = false
                if (!moved) onBlankTap()
            }
        }
    }
}

// ── 形变几何 ─────────────────────────────────────────────────────────

/** 局部裁剪框（相对卡片自身） */
internal data class ClipRect(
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
internal class MorphFrame(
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
        dx = (anchor.center.x - target.center.x) * (1f - p),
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

/** 源卡在共享背景里会绕屏幕中心缩放；落点/起点按同一倍率换算。 */
private fun Rect.scaledAroundCenter(scale: Float, centerX: Float, centerY: Float): Rect {
    val s = scale.coerceIn(0.01f, 1f)
    if (s == 1f) return this
    val w = width * s
    val h = height * s
    val cx = centerX + (center.x - centerX) * s
    val cy = centerY + (center.y - centerY) * s
    return Rect(cx - w * 0.5f, cy - h * 0.5f, cx + w * 0.5f, cy + h * 0.5f)
}

/** 收起弹簧的负半波同时带动位移和整卡缩放，幅度与 MorphTransition 一致。 */
private fun exitBounceScale(progress: Float): Float = 1f + progress.coerceIn(-0.03f, 0f)

/** 单卡形变的一帧 */
internal fun morphFrame(anchor: Rect, target: Rect, progress: Float, transY: Float): MorphFrame {
    val p = progress.coerceAtMost(1f)
    val geometry = morphGeometry(target.width, target.height, anchor.width, anchor.height, p, p)
    return MorphFrame(
        scale = geometry.scale * exitBounceScale(p),
        dx = (anchor.center.x - target.center.x) * (1f - p),
        dy = (anchor.center.y - target.center.y) * (1f - transY),
        clip = geometry.clip,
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
    // 越过落点后固定裁切和快照比例，让外层矩阵带着整张卡一起回弹。
    val widthP = progressX.coerceAtLeast(0f)
    val heightP = progressY.coerceAtLeast(0f)
    val visualWidth = (anchorWidth + (width - anchorWidth) * widthP).coerceAtLeast(1f)
    val visualHeight = (anchorHeight + (height - anchorHeight) * heightP).coerceAtLeast(1f)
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

/** 窄卡快照先退，详情文字稍后再起，避免两套标题同时清晰可见。 */
private fun listContentAlpha(progress: Float): Float = handoffFade((progress - 0.2f) / 0.42f)

private fun handoffFade(fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** 卡面要盖满裁切框，文字则要完整放进框内，避免细长课程卡展开时左右截字。 */
private fun Modifier.fitMorphContent(
    anchor: () -> Rect,
    progress: State<Float>,
    pageY: State<Float>? = null,
): Modifier = graphicsLayer {
    val p = progress.value
    if (pageY != null) alpha = listContentAlpha(p)
    if (p >= 1f || size.isEmpty()) return@graphicsLayer
    val a = anchor()
    val clip = morphGeometry(size.width, size.height, a.width, a.height, p, pageY?.value ?: p).clip
    val fit = minOf(clip.width / size.width, clip.height / size.height)
    scaleX = fit
    scaleY = fit
}

/** 弹簧越过落点的量：正为冲过列表端，负为退回并排端。卡面与描边共用同一口径。 */
private fun pageBounce(progress: Float): Float = progress - progress.coerceIn(0f, 1f)

/** 越界时的轻微放大倍率；卡面与描边必须同倍率，否则回弹一冲描边就脱开。 */
private fun bounceScale(overshoot: Float): Float = 1f + abs(overshoot) * 0.4f


/** 形变裁剪轮廓 */
private class ExpandClipShape(
    private val progressX: () -> Float,
    private val progressY: () -> Float,
    private val anchor: () -> Rect,
    private val sourceRadiusPx: Float,
    private val targetRadiusPx: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        // 回弹期仅外层矩阵改变。一次取完整源矩形，避免重复遍历布局坐标。
        val px = progressX().coerceIn(0f, 1f)
        val py = progressY().coerceIn(0f, 1f)
        val source = anchor()
        val cached = lastOutline
        if (cached != null && lastSize == size && lastAnchorSize == source.size &&
            lastX == px && lastY == py
        ) return cached
        val geometry = morphGeometry(size.width, size.height, source.width, source.height, px, py)
        val visualRadius = sourceRadiusPx + (targetRadiusPx - sourceRadiusPx) * px
        val radius = (visualRadius / geometry.scale)
            .coerceIn(0f, minOf(geometry.clip.width, geometry.clip.height) * 0.5f)
        val clip = geometry.clip
        val outline = if (radius <= 0f) {
            Outline.Rectangle(Rect(clip.left, clip.top, clip.left + clip.width, clip.top + clip.height))
        } else {
            path.buildContinuousRoundedRect(clip.width, clip.height, radius)
            path.translate(Offset(clip.left, clip.top))
            Outline.Generic(path)
        }
        lastSize = size
        lastAnchorSize = source.size
        lastX = px
        lastY = py
        lastOutline = outline
        return outline
    }

    private val path = Path()
    private var lastSize = Size.Zero
    private var lastAnchorSize = Size.Zero
    private var lastX = Float.NaN
    private var lastY = Float.NaN
    private var lastOutline: Outline? = null
}

/** 连续圆角矩形写入可复用路径，避免绘制期逐帧分配 Path */
private fun Path.buildContinuousRoundedRect(width: Float, height: Float, radius: Float) {
    rewind()
    if (width <= 0f || height <= 0f) return
    val r = radius.coerceIn(0f, minOf(width, height) * 0.5f)
    val segments = Continuity.Default.createRoundedRectanglePathSegments(
        width = width.toDouble(),
        height = height.toDouble(),
        topLeft = r.toDouble(),
        topRight = r.toDouble(),
        bottomRight = r.toDouble(),
        bottomLeft = r.toDouble(),
    )
    if (segments.isEmpty()) return
    val start = segments.first().from
    moveTo(start.x.toFloat(), start.y.toFloat())
    segments.forEach { it.drawTo(this) }
}

/** 卡片裁剪轮廓（可双轴推进） */
private fun cardClipShape(
    density: Density,
    progressX: () -> Float,
    progressY: () -> Float,
    anchor: () -> Rect,
    sourceRadius: Dp,
    targetRadius: Dp,
): ExpandClipShape = ExpandClipShape(
    progressX = progressX,
    progressY = progressY,
    anchor = anchor,
    sourceRadiusPx = with(density) { sourceRadius.toPx() },
    targetRadiusPx = with(density) { targetRadius.toPx() },
)

/** 原位卡快照 */
@Composable
private fun SourceCardShot(
    shot: CourseCardShot,
    rect: Rect,
    radius: Dp,
    sourceScale: () -> Float,
    screenCenterX: Float,
    screenCenterY: Float,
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
            .graphicsLayer {
                val s = sourceScale()
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(
                    pivotFractionX = if (rect.width > 0f) (screenCenterX - rect.left) / rect.width else 0.5f,
                    pivotFractionY = if (rect.height > 0f) (screenCenterY - rect.top) / rect.height else 0.5f,
                )
                this.alpha = alpha()
            }
            .clip(ContinuousRoundedRectangle(radius)),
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
