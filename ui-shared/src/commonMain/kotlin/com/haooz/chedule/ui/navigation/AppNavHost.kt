package com.haooz.chedule.ui.navigation

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import com.haooz.chedule.ui.utils.LocalContentFrozen
import com.haooz.chedule.ui.utils.LocalPageVisible
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.chedule.ui.utils.clipDuringTransition
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.chedule.ui.utils.skipDrawWhen
import com.haooz.nexioui.motion.OobeQuartOutSoftStartEasing
import com.haooz.nexioui.motion.SecondaryPageExitEasing
import com.haooz.nexioui.navigationback.SWIPE_SMOOTH_ALPHA
import com.haooz.nexioui.navigationback.rememberNavigationBack
import com.haooz.nexioui.window.toShape
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * 子页叠加层：整栈常驻组合，由单一进度驱动滑入滑出与视差。
 *
 * @param mainTransition 主界面首层进度，视差由宿主施加。
 * @param transitionState 外置栈顶进度，鸿蒙宿主逐帧读取。
 */
@Composable
fun AppNavHost(
    router: AppRouter,
    mainTransition: NavTransitionState,
    modifier: Modifier = Modifier,
    onOverlayActivityChanged: ((Boolean) -> Unit)? = null,
    transitionState: NavTransitionState? = null,
    content: @Composable (layerKey: String, AppRoute) -> Unit,
) {
    val stateHolder = rememberSaveableStateHolder()
    val scope = rememberCoroutineScope()
    val progress = transitionState ?: rememberNavTransitionState(initialValue = 1f)

    // 已出栈、仍在播放退场动画的层。
    var outgoing by remember { mutableStateOf<ExitingLayer?>(null) }

    // 与下方 backProgress 共用同一次 remember，保证跟手动画连续。
    val back = rememberNavigationBack()

    fun destroyExiting(exiting: ExitingLayer) {
        outgoing = null
        // 进度停在 0 会把新栈顶摆到屏外，须同帧拉回。
        progress.snapTo(1f)
        // 先销 key 再清 outgoing：provider 在 onDispose 写回状态，顺序反了会残留。
        stateHolder.removeState(exiting.key)
    }

    /** 从当前进度续播退场；播完才真正移除这一层。 */
    suspend fun settleExit() {
        val exiting = outgoing ?: return
        val (dur, easing) = settleOnGlobalCurve(
            fromProgress = progress.value,
            toProgress = 0f,
            fullEasing = NAV_EXIT_EASING,
            totalDuration = NAV_EXIT_DURATION,
            invertGlobal = true,
            minDuration = MIN_GESTURE_SETTLE_MS,
        )
        val finished = coroutineScope {
            val exit = async { progress.animateTo(0f, tween(dur, easing = easing)) }
            // 首层 pop 揭开的是主界面，视差由宿主施加。
            if (router.depth == 0) launch { mainTransition.animateTo(0f, tween(dur, easing = easing)) }
            exit.await()
        }
        // 收尾途中可能又 push 了新页，此时不能动新页的入场。
        if (outgoing !== exiting) return
        if (finished) {
            destroyExiting(exiting)
        } else if (progress.value <= 0f && !back.isTransitioningBack()) {
            // 手势已结束且页面完全滑出时补做移除，避免该层长期留在渲染列表。
            destroyExiting(exiting)
        }
    }

    // 导航同步须在组合期完成：LaunchedEffect 晚一帧会闪。
    var lastRoute by remember { mutableStateOf(router.current) }
    // 上次同步的整栈快照：一帧内退多层时用于算出被跳过层的 key。
    var renderedRoutes by remember { mutableStateOf(router.routes.toList()) }
    if (lastRoute !== router.current) {
        lastRoute = router.current
        val before = renderedRoutes
        renderedRoutes = router.routes.toList()
        when (router.lastDirection) {
            NavDirection.Push -> {
                val interrupted = outgoing
                // 出场未播完又 push：旧层须同帧摘除，否则会盖住新页。
                outgoing = null
                interrupted?.let { stateHolder.removeState(it.key) }
                // 同一 route 被打断时从当前进度续播，换 route 才归零推入。
                if (interrupted?.route?.id != router.current?.id) progress.snapTo(0f)
            }
            NavDirection.Pop -> {
                // 出栈仅移出列表，栈顶那层仍要播完退场，状态由 settleExit 清理。
                outgoing?.let { stateHolder.removeState(it.key) }
                // 一帧退多层时，中间层不会进 outgoing，只能在这里销 key。
                val removedKeys = if (before.size > router.routes.size) {
                    layerKeys(before, null).first.drop(router.routes.size)
                } else {
                    emptyList()
                }
                removedKeys.dropLast(1).forEach { stateHolder.removeState(it) }
                outgoing = router.lastPopped?.let { popped ->
                    ExitingLayer(
                        popped,
                        removedKeys.lastOrNull() ?: poppedLayerKey(router.routes + popped),
                    )
                }
            }
        }
    }

    // ── 预测性返回 ──
    back.handler(
        enabled = router.hasOverlay,
        onBackCompleted = { router.popBack() },
        onBackCancelled = {
            if (outgoing != null) {
                // 打断的是未播完的出场：回弹即将其播完。
                scope.launch { settleExit() }
            } else {
                val (dur, easing) = enterSettle(progress.value, MIN_GESTURE_RESTORE_MS)
                scope.launch { playEnter(progress, mainTransition, router.depth, dur, easing) }
            }
        },
    )

    // 手势期的转场进度本身走一阶低通：横移、压暗、绘制判定、收尾时长全部跟着变平滑。
    // NaN 表示不在手势中。
    var smoothedTarget by remember { mutableFloatStateOf(Float.NaN) }

    // 手势期间 backProgress 为 0..1，非手势为 null（skiko 恒为 null）。
    LaunchedEffect(Unit) {
        var gestureBase = 1f
        var mainGestureBase = 1f
        var sawGesture = false
        snapshotFlow { back.backProgress() }.collect { gestureProgress ->
            if (gestureProgress == null) {
                // 补收尾：手势结束后仍有层滑出屏外。
                if (sawGesture && outgoing != null && progress.value <= 0f) {
                    scope.launch { settleExit() }
                }
                sawGesture = false
                smoothedTarget = Float.NaN
                return@collect
            }
            if (!PredictiveBackSettings.enabled) return@collect
            if (!sawGesture) {
                sawGesture = true
                gestureBase = progress.value.coerceIn(0f, 1f)
                mainGestureBase = mainTransition.value.coerceIn(0f, 1f)
            }
            val remain = (1f - gestureProgress).coerceIn(0f, 1f)
            // snapTo 覆盖仍在执行的转场，避免下一帧把手势值盖回。
            val target = gestureBase * remain
            val snapped = if (smoothedTarget.isNaN()) {
                target
            } else {
                smoothedTarget + (target - smoothedTarget) * SWIPE_SMOOTH_ALPHA
            }
            smoothedTarget = snapped
            progress.snapTo(snapped)
            if (router.depth == 1) mainTransition.snapTo(mainGestureBase * remain)
        }
    }

    // 路由变化即起一段动画；被打断则从当前进度续播。
    LaunchedEffect(router.current) {
        if (router.lastDirection == NavDirection.Pop) {
            settleExit()
        } else {
            withFrameNanos { }
            val (dur, easing) = enterSettle(progress.value, minDuration = 0)
            playEnter(progress, mainTransition, router.depth, dur, easing)
        }
    }

    NavLayerStack(
        routes = router.routes,
        exiting = outgoing,
        progress = progress,
        stateHolder = stateHolder,
        modifier = modifier.fillMaxSize(),
        onOverlayActivityChanged = onOverlayActivityChanged,
        content = content,
    )
}

// ── 转场动画 ────────────────────────────────────────────────────────────────

/** 按当前进度续播入场；首层同时把主界面推到底。 */
private suspend fun playEnter(
    progress: NavTransitionState,
    mainTransition: NavTransitionState,
    depth: Int,
    dur: Int,
    easing: Easing,
) = coroutineScope {
    launch { progress.animateTo(1f, tween(dur, easing = easing)) }
    if (depth >= 1) launch { mainTransition.animateTo(1f, tween(dur, easing = easing)) }
}

private fun enterSettle(from: Float, minDuration: Int): Pair<Int, Easing> =
    settleOnGlobalCurve(
        fromProgress = from,
        toProgress = 1f,
        fullEasing = NAV_ENTER_EASING,
        totalDuration = NAV_ENTER_DURATION,
        invertGlobal = false,
        minDuration = minDuration,
    )

// ── 层栈渲染 ────────────────────────────────────────────────────────────────

/**
 * 整栈按顺序渲染：栈顶常画、直接下层仅在转场中画、更深层只保留组合不画。
 *
 * 层槽位只由下标决定：栈仅在尾部增删，下标稳定，`rememberSaveable` 不会重建。
 */
@Composable
private fun NavLayerStack(
    routes: List<AppRoute>,
    exiting: ExitingLayer?,
    progress: NavTransitionState,
    stateHolder: SaveableStateHolder,
    modifier: Modifier = Modifier,
    onOverlayActivityChanged: ((Boolean) -> Unit)? = null,
    content: @Composable (layerKey: String, AppRoute) -> Unit,
) {
    val (stackKeys, exitKey) = layerKeys(routes, exiting)
    val layers: List<AppRoute> = if (exiting != null) routes + exiting.route else routes
    val renderKeys: List<String> = if (exitKey != null) stackKeys + exitKey else stackKeys

    // 出场动画期间同样拦截原生输入，直到该层绘制完成。
    SideEffect { onOverlayActivityChanged?.invoke(layers.isNotEmpty()) }

    // 转场中把栈顶裁成圆角卡片；下层为被揭开的内容，不加轮廓。
    val cornerRadiusPx = rememberScreenCornerRadiiPx()
    val density = LocalDensity.current
    val clipShape = remember(cornerRadiusPx, density) {
        if (cornerRadiusPx.maxRadius > 0f) cornerRadiusPx.toShape(density) else null
    }
    val inFlight: () -> Boolean = { progress.value > 0f && progress.value < 1f }
    // 黑幕只压暗被覆盖的内容；进度精确到 1 才撤销，避免 0.999 提前归零。
    val scrimAlpha: () -> Float = {
        if (progress.value < 1f) NAV_BG_DIM * progress.value else 0f
    }

    Box(modifier) {
        val topIndex = layers.lastIndex
        for (index in layers.indices) {
            val isTop = index == topIndex
            val isDirectUnder = index == topIndex - 1
            val fraction: () -> Float = when {
                isTop -> ({ 1f - progress.value })
                isDirectUnder -> ({ -NAV_PARALLAX * progress.value })
                else -> ({ -NAV_PARALLAX })
            }
            // 直接下层不能按「0<p<1」判断：push 起始帧 p=0，栈顶仍在屏外，下层必须绘制。
            val paused: () -> Boolean = when {
                isTop -> ({ false })
                isDirectUnder -> ({ progress.value >= 1f })
                else -> ({ true })
            }
            PageLayer(
                fraction = fraction,
                paused = paused,
                clipShape = if (isTop) clipShape else null,
                scrimAlpha = if (isTop) scrimAlpha else null,
                inFlight = inFlight,
                blocked = !isTop,
            ) {
                stateHolder.SaveableStateProvider(renderKeys[index]) {
                    content(renderKeys[index], layers[index])
                }
            }
        }
    }
}

/**
 * 单层页面：按自身宽度比例横向摆位。
 *
 * 不用 `offset`（位移进入 constraints，每帧重测）或 `graphicsLayer`（离屏 layer 干扰
 * `layerBackdrop` 采样）。黑幕在 layout 外层，圆角在内层。
 */
@Composable
private fun PageLayer(
    fraction: () -> Float,
    paused: () -> Boolean,
    clipShape: Shape? = null,
    /** 非 null 时在本层内容下方绘制全屏黑幕，仅栈顶传入。 */
    scrimAlpha: (() -> Float)? = null,
    inFlight: () -> Boolean = { false },
    /** 非栈顶层：吞掉所有触摸，避免点穿到被盖住的页面。 */
    blocked: Boolean = false,
    content: @Composable () -> Unit,
) {
    val pausedLatest = rememberUpdatedState(paused)
    val visible = remember { derivedStateOf { !pausedLatest.value() } }
    val inFlightLatest = rememberUpdatedState(inFlight)
    val frozen = remember { derivedStateOf { inFlightLatest.value() } }

    Box(
        Modifier
            .fillMaxSize()
            // 被覆盖的层仅跳过绘制，事件仍会到达：须在 Initial 阶段先于子节点消费。
            .then(
                if (blocked) {
                    Modifier.pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                    .changes.forEach { it.consume() }
                            }
                        }
                    }
                } else {
                    Modifier
                },
            )
            .skipDrawWhen(paused)
            .then(
                if (scrimAlpha == null) {
                    Modifier
                } else {
                    Modifier.drawBehind {
                        val alpha = scrimAlpha()
                        if (alpha > 0.001f) drawRect(Color.Black.copy(alpha = alpha))
                    }
                },
            )
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    placeable.place((fraction() * placeable.width).roundToInt(), 0)
                }
            }
            .clipDuringTransition(clipShape, inFlight),
    ) {
        CompositionLocalProvider(
            LocalPageVisible provides visible.value,
            LocalContentFrozen provides frozen.value,
        ) { content() }
    }
}

// ── 层 key ──────────────────────────────────────────────────────────────────

/** 正在播放退场的层；key 与路由一同保存，销毁时栈可能已变化。 */
internal class ExitingLayer(val route: AppRoute, val key: String)

/**
 * 为每层分配 [SaveableStateHolder] key：首次用裸 id，重复出现依次加 `#2` / `#3`。
 *
 * 须边分配边占坑：预占会导致 key 与事后复算不一致，`removeState` 静默落空。
 */
internal fun layerKeys(routes: List<AppRoute>, exiting: ExitingLayer?): Pair<List<String>, String?> {
    val used = HashSet<String>(routes.size + 1)
    val stackKeys = routes.map { route ->
        var candidate = route.id
        var n = 2
        while (!used.add(candidate)) candidate = "${route.id}#${n++}"
        candidate
    }
    return stackKeys to exiting?.key
}

/** 出栈那层在栈内时用的 key（= 出栈前栈最后一个元素分配到的 key）。 */
internal fun poppedLayerKey(stackBeforePop: List<AppRoute>): String =
    layerKeys(stackBeforePop, null).first.last()

// ── 缓动 ────────────────────────────────────────────────────────────────────

/**
 * 在整段开/关曲线上截取 [fromProgress] 到 [toProgress] 的剩余段，
 * 供打断续播与手势吸附使用，保证中途接手时速度连续。
 *
 * [invertGlobal] 为 true 时全局进度为 `1 - easing(u)`（退场）。
 */
internal fun settleOnGlobalCurve(
    fromProgress: Float,
    toProgress: Float,
    fullEasing: Easing,
    totalDuration: Int,
    invertGlobal: Boolean,
    minDuration: Int,
): Pair<Int, Easing> {
    val from = fromProgress.coerceIn(0f, 1f)
    val to = toProgress.coerceIn(0f, 1f)
    val span = to - from
    if (abs(span) < 1e-4f) {
        return minDuration.coerceAtMost(totalDuration) to fullEasing
    }

    val eAtFrom = if (invertGlobal) 1f - from else from
    val u0 = inverseEasingTime(fullEasing, eAtFrom)
    val durationMs = ((1f - u0) * totalDuration).toInt().coerceIn(minDuration, totalDuration)

    val local = Easing { fraction ->
        val u = u0 + (1f - u0) * fraction.coerceIn(0f, 1f)
        val e = fullEasing.transform(u)
        val global = if (invertGlobal) 1f - e else e
        ((global - from) / span).coerceIn(0f, 1f)
    }
    return durationMs to local
}

/** 二分求 `easing(u) = progress` 的 u。 */
private fun inverseEasingTime(easing: Easing, progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    if (p <= 0f) return 0f
    if (p >= 1f) return 1f
    var lo = 0f
    var hi = 1f
    repeat(18) {
        val mid = (lo + hi) * 0.5f
        if (easing.transform(mid) < p) lo = mid else hi = mid
    }
    return (lo + hi) * 0.5f
}

// ── 常量 ────────────────────────────────────────────────────────────────────

internal const val NAV_ENTER_DURATION = 600
internal const val NAV_EXIT_DURATION = 320
internal const val NAV_BG_DIM = 0.42f

/** 入场：更晚进入减速，尾段更长。 */
internal val NAV_ENTER_EASING = OobeQuartOutSoftStartEasing

/** 出场：起步更缓，后段正常滑出。 */
internal val NAV_EXIT_EASING = SecondaryPageExitEasing

/** 手势吸附的最短时长：距离极小时也播放一小段，避免看起来无响应。 */
private const val MIN_GESTURE_SETTLE_MS = 100
private const val MIN_GESTURE_RESTORE_MS = 200
