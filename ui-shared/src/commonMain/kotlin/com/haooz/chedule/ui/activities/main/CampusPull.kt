package com.haooz.chedule.ui.activities.main

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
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
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.ui.activities.campus.CampusScreen
import com.haooz.chedule.ui.components.PageSwitchState
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.utils.clipDuringTransition
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.nexioui.theme.NexioTheme
import kotlin.math.abs

internal enum class CampusPhase { Home, Pulling, Rebounding, Entering, Campus, Leaving }

internal class CampusPullState : NestedScrollConnection {
    var phase by mutableStateOf(CampusPhase.Home)
        private set
    val showingCampus get() = phase == CampusPhase.Entering || phase == CampusPhase.Campus || phase == CampusPhase.Leaving
    var armed by mutableStateOf(false)
        private set
    // 只存两页之间的比例，键盘或窗口改变高度时两张全屏图层仍共用同一条接缝。
    var fraction by mutableFloatStateOf(0f)
        private set
    private var viewport = 0f
    private var threshold = 0f
    private var distance = 0f
    private var tracking = false

    fun begin(heightPx: Float, thresholdPx: Float) {
        if (phase != CampusPhase.Home || heightPx <= 0f || thresholdPx <= 0f) return
        viewport = heightPx
        threshold = minOf(thresholdPx, heightPx * 0.42f)
        tracking = true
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
        if (phase != CampusPhase.Pulling) return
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
            CampusPhase.Rebounding -> tween<Float>(200, easing = LinearOutSlowInEasing)
            CampusPhase.Entering, CampusPhase.Leaving -> spring<Float>(
                dampingRatio = if (phase == CampusPhase.Entering) 0.8f else 0.82f,
                stiffness = if (phase == CampusPhase.Entering) 260f else 300f,
                visibilityThreshold = 0.0005f,
            )
            else -> return
        }
        val entering = phase == CampusPhase.Entering
        animate(fraction, if (entering) 1f else 0f, animationSpec = spec) { value, _ -> fraction = value }
        phase = if (entering) CampusPhase.Campus else CampusPhase.Home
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
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
                    if (change.id != down.id || change.isConsumed || !state.canPullCampus(page)) break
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
                if (vertical) pull.finish(released)
            }
        }
    }
}

/** 只平移主页合成后的画面。祖先 graphicsLayer 的位移会进入卡片 positionInWindow，
 * 让中途重绘的玻璃采到另一块壁纸。裁切放在平移内侧，让四个屏幕圆角跟着主页走。 */
internal fun Modifier.campusHomeMotion(screenShape: Shape?, fraction: () -> Float): Modifier =
    drawWithContent {
        val dy = size.height * fraction()
        if (dy == 0f) drawContent() else translate(top = dy) { this@drawWithContent.drawContent() }
    }.clipDuringTransition(screenShape) { fraction() != 0f }

@Composable
internal fun CampusPullLayer(pull: CampusPullState, viewModel: CourseViewModel) {
    LaunchedEffect(pull.phase) { pull.settle() }
    if (pull.phase == CampusPhase.Home) return
    if (!pull.showingCampus) {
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
        return
    }

    // 固定的全屏命中层挡住底页；进出场时也不把点击交给移动中的校园控件。
    Box(Modifier.fillMaxSize().pointerInput(pull) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (pull.phase != CampusPhase.Campus) event.changes.forEach { it.consume() }
            }
        }
    }) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                // 两页始终相隔一屏，弹簧越过端点时也只做平移。
                translationY = size.height * pull.fraction - size.height
                clip = true
            }.background(NexioTheme.colorScheme.surface),
        ) {
            CampusScreen(viewModel, onClose = pull::close)
        }
    }
}
