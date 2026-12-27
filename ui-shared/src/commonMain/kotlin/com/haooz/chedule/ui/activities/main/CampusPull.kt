package com.haooz.chedule.ui.activities.main

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.data.backup.NoopScheduleFileController
import com.haooz.chedule.data.backup.ScheduleFileController
import com.haooz.chedule.ui.activities.campus.CampusScreen
import com.haooz.chedule.ui.activities.campus.CampusService
import com.haooz.chedule.ui.components.PageSwitchState
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.theme.AppNexioTheme
import com.haooz.chedule.ui.theme.AppThemeColors
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.chedule.ui.utils.blockTouchPassThrough
import com.haooz.chedule.ui.utils.consumeAllTouches
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.ChevronForward
import com.haooz.nexioui.theme.NexioDarkColorScheme
import com.haooz.nexioui.theme.NexioLightColorScheme
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.window.ScreenCornerRadiiPx
import com.haooz.nexioui.window.addScreenCornerRect
import com.haooz.nexioui.window.toShape
import com.haooz.softglass.platform.isRenderEffectSupported
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

internal enum class CampusPhase { Home, Pulling, Rebounding, Entering, Campus, Dismissing, Leaving }

// 与进入阈值保持一致：进入用 0→0.24，退出镜像用 1→0.76。
private const val CampusPullCueSpan = 0.24f

internal class CampusPullState : NestedScrollConnection {
    var phase by mutableStateOf(CampusPhase.Home)
        private set
    val showingCampus
        get() = phase == CampusPhase.Entering || phase == CampusPhase.Campus ||
            phase == CampusPhase.Dismissing || phase == CampusPhase.Leaving
    var armed by mutableStateOf(false)
        private set
    var selectedService by mutableStateOf<CampusService?>(null)
    // 保留弹簧越过端点的位移；只有透明度、圆角、模糊使用限幅后的进度。
    var fraction by mutableFloatStateOf(0f)
        private set
    private var viewport = 0f
    private var threshold = 0f
    private var distance = 0f
    private var tracking = false
    private var reserve = 0f
    private var dismissDistance = 0f
    private var dismissTracking = false

    // 首页高度以布局为准：退场拖拽要把手指位移反解成进度，必须和绘制共用同一份高度。
    fun setViewport(heightPx: Float) {
        if (heightPx > 0f) viewport = heightPx
    }

    fun begin(heightPx: Float, reservePx: Float = 0f) {
        if (phase != CampusPhase.Home || tracking || heightPx <= 0f) return
        viewport = heightPx
        reserve = reservePx.coerceIn(0f, heightPx / 2f)
        // 下拉到窗口高度的 0.24 倍即可进入。
        threshold = heightPx * 24f / 100f
        distance = 0f
        armed = false
        fraction = 0f
        tracking = true
    }

    /**
     * 按住返回区开始往回拉。起点就是停稳时的端点，所以要按 [homeTop] 的分段映射反推进度，
     * 否则返回区那 64dp 会先空转一段才带动页面。
     */
    fun beginDismiss(reservePx: Float): Boolean {
        if (phase != CampusPhase.Campus || tracking || dismissTracking || viewport <= 0f) return false
        reserve = reservePx.coerceIn(0f, viewport / 2f)
        dismissDistance = 0f
        dismissTracking = true
        phase = CampusPhase.Dismissing
        return true
    }

    fun dismissBy(upDistance: Float) {
        if (!dismissTracking) return
        dismissDistance = (dismissDistance + upDistance).coerceIn(0f, viewport)
        fraction = fractionAt(viewport - reserve - dismissDistance)
    }

    /**
     * 松手：上甩或拖过一半就走退场，否则弹回校园页。
     * 手势被打断时按当前进度收尾（[velocityY] 传 0），页面不会停在半路。
     */
    fun endDismiss(velocityY: Float, flingPx: Float = 0f) {
        if (!dismissTracking) return
        dismissTracking = false
        dismissDistance = 0f
        val leaving = when {
            flingPx > 0f && velocityY <= -flingPx -> true
            flingPx > 0f && velocityY >= flingPx -> false
            else -> fraction <= CampusDismissKeepFraction
        }
        phase = when {
            leaving -> CampusPhase.Leaving
            fraction >= 1f -> CampusPhase.Campus
            else -> CampusPhase.Entering
        }
        if (phase == CampusPhase.Campus) fraction = 1f
    }

    // homeTop 分段映射的逆：前半屏按整屏高度，后半屏扣掉返回区。
    private fun fractionAt(top: Float): Float {
        val height = viewport
        if (height <= 0f) return 0f
        val value = when {
            top <= height * 0.5f -> top / height
            height <= 2f * reserve -> 1f
            else -> (top - reserve) / (height - 2f * reserve)
        }
        return value.coerceIn(0f, 1f)
    }

    fun cancel() {
        if (!tracking) return
        finish(released = false)
    }

    private fun drag(delta: Float) {
        // 与退场共用同一套 homeTop 分段映射，手指拉多少页面就走多少；允许一直拉到完整页面。
        val maxDistance = (viewport - reserve).coerceAtLeast(threshold)
        distance = (distance + delta).coerceIn(0f, maxDistance)
        armed = distance >= threshold
        fraction = fractionAt(distance)
        phase = if (distance > 0f) CampusPhase.Pulling else CampusPhase.Home
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        // 列表和折叠标题先消费；只认仍有手指按住时剩余的向下位移，甩到顶不累计。
        if (!tracking || source != NestedScrollSource.UserInput || available.y <= abs(available.x)) {
            return Offset.Zero
        }
        drag(available.y)
        return Offset(0f, available.y)
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (!tracking || source != NestedScrollSource.UserInput || distance == 0f || available.y >= 0f) {
            return Offset.Zero
        }
        val reverse = maxOf(available.y, -distance)
        drag(reverse)
        return Offset(0f, reverse)
    }

    override suspend fun onPreFling(available: Velocity): Velocity =
        if (phase == CampusPhase.Home) Velocity.Zero else Velocity(0f, available.y)

    fun finish(released: Boolean) {
        tracking = false
        if (phase != CampusPhase.Pulling) {
            distance = 0f
            armed = false
            return
        }
        phase = if (released && armed) CampusPhase.Entering else CampusPhase.Rebounding
        distance = 0f
        armed = false
    }

    fun open(): Boolean {
        if (phase != CampusPhase.Home || tracking) return false
        phase = CampusPhase.Entering
        return true
    }

    fun close() {
        // 拖拽中被返回手势打断时先松开手指跟踪，让随后到达的松手事件不再改判阶段。
        if (dismissTracking) dismissTracking = false
        dismissDistance = 0f
        if (phase == CampusPhase.Campus || phase == CampusPhase.Entering ||
            phase == CampusPhase.Dismissing
        ) phase = CampusPhase.Leaving
    }

    // 弹簧到位才开放交互；单测也走这里跨过动画，让阶段推进只有一处判定。
    fun arrive() {
        if (phase != CampusPhase.Entering) return
        if (fraction < 1f) fraction = 1f
        phase = CampusPhase.Campus
    }

    suspend fun settle() {
        // 起点即终点时动画块不会执行，先落到校园态，免得卡在没有交互的 Entering。
        if (phase == CampusPhase.Entering && fraction >= 1f) return arrive()
        val spec = when (phase) {
            CampusPhase.Rebounding -> tween(200, easing = LinearOutSlowInEasing)
            CampusPhase.Entering, CampusPhase.Leaving -> spring(
                dampingRatio = if (phase == CampusPhase.Entering) 0.8f else 0.84f,
                stiffness = if (phase == CampusPhase.Entering) 260f else 300f,
                visibilityThreshold = 0.0005f,
            )
            else -> return
        }
        val entering = phase == CampusPhase.Entering
        val target = if (entering) 1f else 0f
        AnimationState(fraction).animateTo(target, animationSpec = spec) {
            fraction = value
            // 首次到位就可点击，弹簧仍继续回稳；点击返回时由新的退场动画接管。
            if (entering && value >= 1f) arrive()
        }
        if (!entering) phase = CampusPhase.Home
    }
}

// settleJob 完成不会写快照；按下时直接读实时状态，避免沿用翻页动画中的缓存值。
private fun PageSwitchState.isAtRest() = !dragging && settleJob?.isActive != true &&
    !position.isRunning && abs(offsetFraction) <= 0.001f

private fun CourseScheduleAppState.canPullCampus(page: Int): Boolean {
    if (page != selectedTab || page != mainTabPosition.currentPage || isShiftMode ||
        tabletTabTransitionActive || router.hasOverlay || settingsMorphActive ||
        showShiftLoading || shiftLoadingActive || showCustomizePage || isWindowCutoutActive ||
        isCustomizeExiting || customizeCoverActive || snapshotCoverBitmap != null ||
        showSwitchSchedule || switchPreparingLayer || switchAnimRunning || switchOverlayActive ||
        expandedCardRequest != null || isDraggingCard || floatingCardVisible || isFloatingCardDragging ||
        shortcutMenuVisible || shortcutMenuCourse != null || emptyCellMenuTarget != null ||
        showMorePopup || showTodayMorePopup || morePopupFraction.value > 0f || todayMorePopupFraction.value > 0f
    ) return false
    if (useVerticalMainPager) {
        if (mainTabPosition.isAnimating || abs(mainTabPosition.offsetFraction) > 0.001f) return false
    } else if (!mainTabSwitchState.isAtRest()) return false
    return (if (page == 0) todayPageState else weekPageState).isAtRest()
}

@Composable
internal fun Modifier.campusPull(state: CourseScheduleAppState, page: Int): Modifier {
    val pull = state.campusPull
    val openLabel = CampusStr.open()
    val density = LocalDensity.current
    val reserve = with(density) { CampusReturnHeight.toPx() } + WindowInsets.navigationBars.getBottom(density)
    return this.nestedScroll(pull).semantics {
        customActions = listOf(CustomAccessibilityAction(openLabel) { state.canPullCampus(page) && pull.open() })
    }.pointerInput(state, page, reserve) {
        // 观察指针但不抢事件：区分真实松手、系统取消和滚轮；位移只由嵌套滚动提供。
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (down.isConsumed || pull.phase != CampusPhase.Home || !state.canPullCampus(page)) {
                return@awaitEachGesture
            }
            var motion = Offset.Zero
            var vertical = false
            var released = false
            try {
                while (true) {
                    // 多指按下时其他手指也会出现在 changes 里，只跟踪起始手指，避免误取消有效下拉。
                    val change = awaitPointerEvent(PointerEventPass.Initial)
                        .changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed || !state.canPullCampus(page)) break
                    if (!change.pressed) {
                        released = change.changedToUp()
                        break
                    }
                    if (!vertical) {
                        motion += change.position - change.previousPosition
                        if (motion.getDistance() < viewConfiguration.touchSlop) continue
                        if (abs(motion.x) >= abs(motion.y)) break
                        vertical = true
                        pull.begin(size.height.toFloat(), reserve)
                    }
                }
            } finally {
                if (vertical) pull.finish(released) else pull.cancel()
            }
        }
    }
}

internal val CampusReturnHeight = 64.dp
private val CampusTopRadius = 20.dp

// 拖过半程就回首页：再弹回来会让人白拖一趟。
private const val CampusDismissKeepFraction = 0.5f
private val CampusDismissFling = 200.dp

internal fun ScreenCornerRadiiPx.campusCorners(targetPx: Float, fraction: Float): ScreenCornerRadiiPx {
    val progress = fraction.coerceIn(0f, 1f)
    return copy(
        topLeft = topLeft + (targetPx - topLeft) * progress,
        topRight = topRight + (targetPx - topRight) * progress,
    )
}

// 前半段保留下拉的跟手距离，后半段为返回区留位；长屏上限制过冲距离，避免文字弹出屏幕。
private fun homeTop(height: Float, returnHeight: Float, fraction: Float): Float {
    val reserved = minOf(returnHeight, height / 2f)
    if (fraction > 1f) return height - reserved + (fraction - 1f) * minOf(height - 2f * reserved, 6f * reserved)
    return height * fraction - reserved * (2f * fraction - 1f).coerceAtLeast(0f)
}

internal val CampusPullState.homeAlpha: Float
    get() = ((1f - fraction) / 0.28f).coerceIn(0f, 1f)

@Composable
internal fun Modifier.campusHomeMotion(pull: CampusPullState, corners: ScreenCornerRadiiPx = rememberScreenCornerRadiiPx()) =
    campusHomeMotion(corners, WindowInsets.navigationBars) { pull.fraction }

/** 只变换主页合成后的画面，保持玻璃采样原点。首页和返回区都按物理四角生成 G2 轮廓。 */
internal fun Modifier.campusHomeMotion(corners: ScreenCornerRadiiPx, bars: WindowInsets? = null, fraction: () -> Float): Modifier =
    drawWithCache {
        val progress = fraction()
        if (progress == 0f || size.isEmpty()) return@drawWithCache onDrawWithContent { drawContent() }
        val returnHeight = if (bars == null) 0f else CampusReturnHeight.toPx() + bars.getBottom(this)
        val dy = homeTop(size.height, returnHeight, progress)
        val path = Path().apply {
            addScreenCornerRect(size.width, size.height, corners.campusCorners(CampusTopRadius.toPx(), progress))
        }
        onDrawWithContent {
            translate(top = dy) {
                clipPath(path) { this@onDrawWithContent.drawContent() }
            }
        }
    }

internal val CampusColors = AppThemeColors(
    isDark = true,
    isDynamicColor = false,
    colorScheme = NexioDarkColorScheme.copy(
        surface = Color(0xFF1E1E1E),
        surfaceContainer = Color(0xFF40434B),
    ),
)

internal val CampusLightColors = AppThemeColors(
    isDark = false,
    isDynamicColor = false,
    colorScheme = NexioLightColorScheme.copy(
        surface = Color(0xFFEAECF0),
        surfaceContainer = Color(0xFFF8F8F8),
    ),
)

/** 校园首页深浅色跟随应用主题解析。 */
@Composable
internal fun rememberCampusColors(): AppThemeColors {
    val dark = isAppDarkTheme()
    return remember(dark) { if (dark) CampusColors else CampusLightColors }
}

@Composable
internal fun CampusPullLayer(
    pull: CampusPullState,
    viewModel: CourseViewModel,
    filePicker: ScheduleFileController = NoopScheduleFileController,
) {
    CampusReveal(pull) {
        CampusScreen(viewModel, pull, filePicker)
    }
}

@Composable
internal fun CampusReveal(pull: CampusPullState, content: @Composable () -> Unit) {
    if (pull.phase == CampusPhase.Home) return
    val interactive = pull.phase == CampusPhase.Campus
    val haptic = LocalHapticFeedback.current
    // 到位开放交互不重启协程，否则入场弹簧刚越过 1 就会被取消。
    LaunchedEffect(if (interactive) CampusPhase.Entering else pull.phase) { pull.settle() }
    LaunchedEffect(pull.armed) {
        if (pull.armed) haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
    }
    val layer = if (interactive) Modifier.blockTouchPassThrough() else Modifier.zIndex(-1f).clearAndSetSemantics {}
    val campusColors = rememberCampusColors()
    val surface = campusColors.colorScheme.surface
    var viewportHeight by remember { mutableFloatStateOf(0f) }
    Box(Modifier.fillMaxSize().then(layer).onSizeChanged { viewportHeight = it.height.toFloat() }.drawWithContent {
        // 首页整页向上过冲时，露出的下沿由外壳底色承接，不再绘制校园页。
        if (pull.fraction > 0f) drawContent()
    }.background(surface)) {
        content()
        AppNexioTheme(campusColors) { CampusPullCue(pull, viewportHeight) }
    }
    if (pull.showingCampus && !interactive) Box(Modifier.fillMaxSize().consumeAllTouches())
}

/**
 * 下拉/上推时的跟手小提示：在露出的校园页区域中心渐显，达到阈值前再淡出。
 * 图标方向跟随手势，缩放与透明度都按当前进度直接计算，没有额外动画延迟。
 */
@Composable
private fun BoxScope.CampusPullCue(pull: CampusPullState, viewportHeightPx: Float) {
    val statusBars = WindowInsets.statusBars
    val navigationBars = WindowInsets.navigationBars
    val colors = NexioTheme.colorScheme
    val exiting = pull.showingCampus
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .graphicsLayer {
                val fraction = pull.fraction
                val progress = if (exiting) {
                    // 退出末尾：fraction 从 0.24 收向 0 时才出现。
                    ((CampusPullCueSpan - fraction) / CampusPullCueSpan).coerceIn(0f, 1f)
                } else {
                    (fraction / CampusPullCueSpan).coerceIn(0f, 1f)
                }
                val wave: Float
                val cueScale: Float
                if (exiting) {
                    // 退出：满尺寸淡入，随后缩小并淡出。
                    wave = sin(PI * progress).toFloat().coerceIn(0f, 1f)
                    cueScale = if (progress <= 0.5f) {
                        1f
                    } else {
                        1f - 0.22f * ((progress - 0.5f) * 2f)
                    }
                } else {
                    // 进入：淡入时略微放大到原尺寸，接近 0.24 淡出时保持原大小。
                    wave = sin(PI * progress).toFloat().coerceIn(0f, 1f)
                    cueScale = 0.78f + 0.22f * minOf(1f, progress * 2f)
                }
                val inset = statusBars.getTop(this).toFloat()
                val reserve = CampusReturnHeight.toPx() + navigationBars.getBottom(this)
                val exposedBottom = homeTop(viewportHeightPx, reserve, fraction)
                translationY = inset + (exposedBottom - inset) / 2f - size.height / 2f
                alpha = wave
                scaleX = cueScale
                scaleY = cueScale
            }
            .size(36.dp)
            .background(Color.White.copy(alpha = 0.4f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            NexioIcons.ChevronForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp).offset(y = if (exiting) (-1).dp else 1.dp).rotate(if (exiting) 270f else 90f),
            tint = colors.primary,
        )
    }
}

@Composable
internal fun CampusHomeFrame(pull: CampusPullState, content: @Composable () -> Unit) {
    // 仅校园首页使用专属配色，服务详情和弹窗直接继承外层应用主题。
    val colors = rememberCampusColors()
    AppNexioTheme(colors) {
        CompositionLocalProvider(LocalForcedDarkTheme provides colors.isDark) {
            CampusHomeContent(pull, content)
        }
    }
}

@Composable
private fun CampusHomeContent(pull: CampusPullState, content: @Composable () -> Unit) {
    val blurSupported = remember { isRenderEffectSupported() }
    val reduceMotion = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor == 0f
    // 与 morph 背景同款压暗色：深色 #2C2C2C，浅色黑。
    val dim = if (NexioTheme.isDark) Color(0xFF2C2C2C) else Color.Black
    // 退场拖拽要把手指位移反打进进度，高度取这里实际布局到的首页尺寸。
    Box(Modifier.fillMaxSize().onSizeChanged { pull.setViewport(it.height.toFloat()) }) {
        Box(
            Modifier.fillMaxSize().drawWithContent {
                // 只变换画面，避免服务卡记录到缩放中的 positionInRoot，点开时形变起点偏移。
                val depth = if (reduceMotion) 0f else 1f - pull.fraction
                val travel = minOf(80.dp.toPx(), size.height * 0.20f)
                val zoom = if (pull.phase == CampusPhase.Campus) 1f else 1f - 0.22f * depth.coerceIn(0f, 1f)
                translate(top = -travel * depth) {
                    scale(zoom, pivot = Offset(size.width / 2f, 0f)) {
                        this@drawWithContent.drawContent()
                    }
                }
            }.graphicsLayer {
                val progress = pull.fraction.coerceIn(0f, 1f)
                // 预览亮度按露出的实际高度算，长屏上也能在松手前看到卡片。
                val peek = (size.height * progress / 100.dp.toPx()).coerceAtMost(1f)
                alpha = (0.48f * peek + 0.8f * progress).coerceAtMost(1f)
                val blur = 8.dp.toPx() * (1f - progress) * (1f - progress)
                renderEffect = if (blurSupported && blur > 0.5f) BlurEffect(blur, blur, TileMode.Clamp) else null
            },
        ) { content() }
        // 全屏压暗/压灰层：不随页面缩放位移，页面还没放大时也铺满整个屏幕
        Box(
            Modifier.fillMaxSize().drawWithContent {
                val dimAlpha = (1f - pull.fraction.coerceIn(0f, 1f)) * 0.32f
                if (dimAlpha > 0f) drawRect(dim, alpha = dimAlpha)
            },
        )
        // 留在校园首页快照内，打开服务详情时跟随整页退到背景，不覆盖详情页。
        if (pull.showingCampus) {
            val bars = WindowInsets.navigationBars
            val density = LocalDensity.current
            val corners = rememberScreenCornerRadiiPx()
            val reserve = with(density) { CampusReturnHeight.toPx() } + bars.getBottom(density)
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    translationY = homeTop(size.height, reserve, pull.fraction)
                    shape = corners.campusCorners(CampusTopRadius.toPx(), pull.fraction).toShape(this)
                    clip = true
                }.background(if (NexioTheme.isDark) Color(0xFF484D53) else Color.White)
                    .clickable(
                        enabled = pull.phase == CampusPhase.Campus,
                        role = Role.Button,
                        onClick = pull::close,
                    ),
            ) {
                Box(Modifier.fillMaxWidth().height(CampusReturnHeight), contentAlignment = Alignment.Center) {
                    Text(
                        CampusStr.returnHome(),
                        modifier = Modifier.graphicsLayer { alpha = ((pull.fraction - 0.9f) * 10f).coerceIn(0f, 1f) },
                        fontSize = 17.sp,
                        color = NexioTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/**
 * 返回区「按住上滑跟手回首页」的手势层，挂在应用根 Box 的最上层。
 *
 * 不挂在返回条自己身上：一按住就会切到 [CampusPhase.Dismissing]，那一步要重组出全屏吃触摸层、
 * 把校园层压到课表页后面、并翻转返回条的 enabled，返回条那棵子树会被整块重建，挂在它上面的
 * pointerInput 会在 10~20ms 后丢掉指针（实测 logcat：beginDismiss 之后立刻 release、v=0、
 * 进度只推进到 0.99 就弹回）。放在层级不变的根层，拖拽期间状态怎么翻都不影响手势本身。
 */
@Composable
internal fun BoxScope.CampusDismissGesture(pull: CampusPullState) {
    val density = LocalDensity.current
    val barsBottom = WindowInsets.navigationBars.getBottom(density)
    val reserve = with(density) { CampusReturnHeight.toPx() } + barsBottom
    val fling = with(density) { CampusDismissFling.toPx() }
    // 只盖返回区那一条，不铺满全屏：手势层压着谁，谁就再也收不到触摸
    // （命中链在第一个命中它的兄弟节点处就停），铺满会连带废掉内容区里
    // 「上滑到列表底继续上推退出」那条 closeAtEnd 手势。
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(CampusReturnHeight + with(density) { barsBottom.toDp() })
            .campusDismissDrag(pull, reserve, fling),
    )
}

// 返回区按住上滑：位移反推进度让页面跟手。没过 touchSlop 前不消费，轻点由这里补上返回。
// 与其他下拉手势一致在 Initial 阶段观察：这个位置的按下/移动可能已被下层页面或 clickable 抢先消费，
// Main 阶段再读会拿到 consumed 从而整个手势被跳过，表现为「按着拖不动」。
private fun Modifier.campusDismissDrag(pull: CampusPullState, reservePx: Float, flingPx: Float): Modifier =
    pointerInput(pull, reservePx, flingPx) {
        val tracker = VelocityTracker()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (pull.phase != CampusPhase.Campus || pull.selectedService != null) return@awaitEachGesture
            tracker.resetTracking()
            tracker.addPosition(down.uptimeMillis, down.position)
            var travel = Offset.Zero
            var tracking = false
            var release: Float? = null
            var lifted = false
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial)
                    .changes.firstOrNull { it.id == down.id } ?: break
                tracker.addPosition(change.uptimeMillis, change.position)
                if (!change.pressed) {
                    if (change.changedToUp()) {
                        release = tracker.calculateVelocity().y
                        lifted = true
                    }
                    break
                }
                // 起手阶段被别人抢先消费就放弃；已经开始拖之后一律由这里接管，避免中途被拆。
                if (change.isConsumed && !tracking) break
                val delta = change.position - change.previousPosition
                if (!tracking) {
                    travel += delta
                    if (travel.getDistance() < viewConfiguration.touchSlop) continue
                    // 只认向上的竖滑；横向或下压不接管，留给页面自己处理。
                    if (travel.y > 0f || abs(travel.y) < abs(travel.x)) break
                    if (!pull.beginDismiss(reservePx)) break
                    tracking = true
                    // 扣掉起手阈值，跨过阈值的那一刻页面不会突然跳一段。
                    pull.dismissBy(-travel.y - viewConfiguration.touchSlop)
                    continue
                }
                change.consume()
                pull.dismissBy(-delta.y)
            }
            if (tracking) {
                pull.endDismiss(release ?: 0f, flingPx)
            } else if (lifted && travel.getDistance() < viewConfiguration.touchSlop &&
                pull.selectedService == null
            ) {
                // 手势层独占了这一条，轻点返回要在这里补：原来挂返回条上的 clickable 收不到了。
                pull.close()
            }
        }
    }
