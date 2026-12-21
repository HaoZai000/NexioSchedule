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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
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
import com.haooz.nexioui.theme.NexioDarkColorScheme
import com.haooz.nexioui.theme.NexioLightColorScheme
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.window.ScreenCornerRadiiPx
import com.haooz.nexioui.window.addScreenCornerRect
import com.haooz.nexioui.window.toShape
import com.haooz.softglass.platform.isRenderEffectSupported
import kotlin.math.abs

internal enum class CampusPhase { Home, Pulling, Rebounding, Entering, Campus, Leaving }

internal class CampusPullState : NestedScrollConnection {
    var phase by mutableStateOf(CampusPhase.Home)
        private set
    val showingCampus get() = phase == CampusPhase.Entering || phase == CampusPhase.Campus || phase == CampusPhase.Leaving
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

    fun begin(heightPx: Float, thresholdPx: Float) {
        if (phase != CampusPhase.Home || tracking || heightPx <= 0f || thresholdPx <= 0f) return
        viewport = heightPx
        threshold = minOf(thresholdPx, heightPx * 0.42f)
        distance = 0f
        armed = false
        fraction = 0f
        tracking = true
    }

    fun cancel() {
        if (!tracking) return
        finish(released = false)
    }

    private fun drag(delta: Float) {
        // 用手指原始距离判定松手；显示距离逐渐衰减。限幅后反拉立即生效。
        distance = (distance + delta).coerceIn(0f, 2f * threshold)
        armed = distance >= threshold
        fraction = 0.72f * distance / (1f + 0.2f * distance / threshold) / viewport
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
        if (phase == CampusPhase.Campus || phase == CampusPhase.Entering) phase = CampusPhase.Leaving
    }

    suspend fun settle() {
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
            if (entering && value >= 1f && phase == CampusPhase.Entering) phase = CampusPhase.Campus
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
    return this.nestedScroll(pull).semantics {
        customActions = listOf(CustomAccessibilityAction(openLabel) { state.canPullCampus(page) && pull.open() })
    }.pointerInput(state, page) {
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
                        pull.begin(size.height.toFloat(), 168.dp.toPx())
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
    // 到位开放交互不重启协程，否则入场弹簧刚越过 1 就会被取消。
    LaunchedEffect(if (interactive) CampusPhase.Entering else pull.phase) { pull.settle() }
    val layer = if (interactive) Modifier.blockTouchPassThrough() else Modifier.zIndex(-1f).clearAndSetSemantics {}
    val surface = rememberCampusColors().colorScheme.surface
    Box(Modifier.fillMaxSize().then(layer).drawWithContent {
        // 首页整页向上过冲时，露出的下沿由外壳底色承接，不再绘制校园页。
        if (pull.fraction > 0f) drawContent()
    }.background(surface)) {
        content()
        if (!pull.showingCampus) AppNexioTheme(rememberCampusColors()) { CampusPullHint(pull) }
    }
    if (pull.showingCampus && !interactive) Box(Modifier.fillMaxSize().consumeAllTouches())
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
    Box(Modifier.fillMaxSize()) {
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
            val corners = rememberScreenCornerRadiiPx()
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    translationY = homeTop(size.height, CampusReturnHeight.toPx() + bars.getBottom(this), pull.fraction)
                    shape = corners.campusCorners(CampusTopRadius.toPx(), pull.fraction).toShape(this)
                    clip = true
                }.background(if (NexioTheme.isDark) Color(0xFF484D53) else Color.White)
                    .clickable(enabled = pull.phase == CampusPhase.Campus, role = Role.Button, onClick = pull::close),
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

@Composable
private fun CampusPullHint(pull: CampusPullState) {
    val status = WindowInsets.statusBars
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(pull.armed) {
        if (pull.armed) haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
    }
    Box(
        Modifier.fillMaxSize().graphicsLayer {
            val inset = status.getTop(this).toFloat()
            val gap = size.height * pull.fraction - inset
            translationY = inset + (gap - size.height) / 2f
            alpha = ((gap - 18.dp.toPx()) / 24.dp.toPx()).coerceIn(0f, 1f)
        },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (pull.armed) CampusStr.release() else CampusStr.pull(),
            style = NexioTheme.textStyles.body2,
            color = if (pull.armed) NexioTheme.colorScheme.primary else NexioTheme.colorScheme.onSurface,
        )
    }
}
