/**
 * 引导宿主：欢迎/语言页由 [HyperOSActivationScreen] 承担，设置页从选中的语言卡片形变展开
 * （[rememberMorphTransition] + [morphClip]），收尾缩到 0.8 + 模糊 8dp + 淡出后回调宿主。
 */
package com.haooz.chedule.ui.activities.oobe

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.State
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.haooz.chedule.ui.theme.AppNexioTheme
import com.haooz.chedule.ui.theme.rememberAppThemeColors
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.nexioui.motion.morphDimAlpha
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.chedule.ui.utils.ScreenCornerRadiiPx
import com.haooz.nexioui.motion.morphReopenOnCardTap
import com.haooz.nexioui.motion.morphSnapshotBackground
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.nexioui.motion.OobeHomeSpringEasing
import com.haooz.nexioui.motion.OobeSinOutEasing
import com.haooz.nexioui.motion.morphClip
import com.haooz.nexioui.motion.rememberMorphTransition
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import com.haooz.nexioui.window.toShape
import com.haooz.softglass.platform.isRenderEffectSupported
import kotlinx.coroutines.launch
import com.haooz.nexioui.motion.LiveMirroredMorphBackdrop


/** 引导的两层：欢迎 + 语言（同一层，由 HyperOSActivationScreen 承担）、设置页（形变浮层）。 */
private enum class OobePage { Activation, Setup }

/** 退场时长（毫秒）：结束后才回调宿主。 */
internal const val OOBE_FINISH_MILLIS = 360

/** 退场时的最大模糊（dp）。 */
private const val OOBE_FINISH_BLUR_DP = 8f

/** 退场时整体缩小的比例。 */
private const val OOBE_FINISH_SHRINK = 0.2f

/** 形变期间背景的模糊半径（dp）：与全站其它的「纵深」转场同一档。 */
private const val OOBE_BG_BLUR_DP = 12f

/** 背景四周的兜底色：引导页渐变（#E3EEFF → #EFF6FF → #F8FBFF）的中档。 */
private val OOBE_BG_BASE = Color(0xFFEFF6FF)

/**
 * 引导层入口。
 *
 * @param onFinish 退场动画播完，引导可以撤下
 * @param onReachedFinishPage 走到完成页，宿主据此开始加载主界面
 * @param mainContentLoaded 主界面首帧已就绪，完成页的「开始使用」等它
 * @param onFinishStart 开始退场，宿主据此把主界面弹到 1
 */
@Composable
fun OnboardingFlow(
    onFinish: () -> Unit,
    onReachedFinishPage: () -> Unit = {},
    mainContentLoaded: Boolean = true,
    onFinishStart: () -> Unit = {},
) {
    // 引导固定浅色，不跟随应用/系统深色模式
    val lightColors = rememberAppThemeColors(isDark = false, monetEnabled = false)
    // 玻璃按钮等组件读 LocalForcedDarkTheme：一起锁成浅色，避免深色偏好下变黑底
    CompositionLocalProvider(LocalForcedDarkTheme provides false) {
        AppNexioTheme(colors = lightColors) {
            OnboardingFlowContent(onFinish, onReachedFinishPage, mainContentLoaded, onFinishStart)
        }
    }
}

@Composable
private fun OnboardingFlowContent(
    onFinish: () -> Unit,
    onReachedFinishPage: () -> Unit,
    mainContentLoaded: Boolean,
    onFinishStart: () -> Unit,
) {
    var page by remember { mutableStateOf(OobePage.Activation) }
    var setupSession by remember { mutableIntStateOf(0) }
    var setupSource by remember { mutableStateOf<LanguageCardSource?>(null) }
    // 语言页底部「继续」也是形变入口，续开时按它判定命中（跟页面布局走，不写死坐标）
    val continueBounds = remember { mutableStateOf(Rect.Zero) }

    val density = LocalDensity.current
    val screenCornerRadius = rememberScreenCornerRadiiPx()
    val finishBlurPx = remember(density) { with(density) { OOBE_FINISH_BLUR_DP.dp.toPx() } }
    val blurSupported = remember { isRenderEffectSupported() }

    val bgScale = remember { Animatable(1f) }
    val bgBlur = remember { Animatable(0f) }
    val bgDim = remember { Animatable(0f) }
    val bgBlurTarget = remember(density) { with(density) { OOBE_BG_BLUR_DP.dp.toPx() } }
    val scope = rememberCoroutineScope()

    // 背景不再是快照：欢迎页保持实时绘制，直接吃缩放与模糊（进度只在绘制期读）。
    // 形变放行开关：先把起点卡态上屏，再放开动画，首帧不会有空洞
    var morphStarted by remember { mutableStateOf(false) }
    var enteringSetup by remember { mutableStateOf(false) }

    // 设置页自己的状态（协议 / 基础设置 / 位置 / 完成）
    val setupState = remember { OobeSetupState() }

    // 收尾：缩放走弹簧曲线缩到 0.8，淡出走 SinOut，另叠一层模糊
    var finishing by remember { mutableStateOf(false) }
    val finishScale by animateFloatAsState(
        targetValue = if (finishing) 1f else 0f,
        animationSpec = tween(OOBE_FINISH_MILLIS, easing = OobeHomeSpringEasing),
        label = "onboardingFinishScale",
    )
    val finishAlpha by animateFloatAsState(
        targetValue = if (finishing) 1f else 0f,
        animationSpec = tween(OOBE_FINISH_MILLIS, easing = OobeSinOutEasing),
        label = "onboardingFinishAlpha",
        finishedListener = { if (it == 1f) onFinish() },
    )
    // 退场缩小时按屏幕圆角裁切，四角跟屏幕形状对齐
    val finishClipShape = remember(screenCornerRadius, density) {
        if (screenCornerRadius.maxRadius > 0f) screenCornerRadius.toShape(density) else null
    }

    // 不缩放的浅色底直接按透明度绘制，四角不露深色 surface，也不单开全屏淡出层。
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind { drawRect(OobeBackgroundBrush, alpha = 1f - finishAlpha) }
            // 命中范围不跟着退场缩小，避免连点穿透到主页，也不切换按钮的禁用色。
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (finishing) down.consume()
                }
            },
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = 1f - finishAlpha
                    val radius = finishBlurPx * finishScale
                    renderEffect = if (blurSupported && radius > 0.01f) {
                        BlurEffect(null, radius, radius, TileMode.Clamp)
                    } else {
                        null
                    }
                }
                .graphicsLayer {
                    val shrink = 1f - OOBE_FINISH_SHRINK * finishScale
                    scaleX = shrink
                    scaleY = shrink
                    if (finishing && finishClipShape != null) {
                        shape = finishClipShape
                        clip = true
                    }
                },
        ) {
            val screenWidth = constraints.maxWidth.toFloat()
            val screenHeight = constraints.maxHeight.toFloat()

            // 欢迎页 + 语言页：常驻、始终保持实时绘制；形变时缩放 + 四周镜像 + 整屏模糊
            LiveMirroredMorphBackdrop(
                shrink = { bgScale.value },
                blurRadiusPx = { bgBlur.value },
                backgroundColor = OOBE_BG_BASE,
                dimAlpha = { bgDim.value },
                dimColor = Color.Black,
            ) {
            Box(modifier = Modifier.fillMaxSize()) {
                HyperOSActivationScreen(
                    onContinueBounds = { continueBounds.value = it },
                    onContinue = { pref, source ->
                        if (setupSource == null && !enteringSetup) {
                            enteringSetup = true
                            scope.launch {
                                selectLanguage(pref)
                                setupSource = source
                                setupSession++
                                morphStarted = false
                                // 先切页：形变层以起点卡态上屏，底下的欢迎页保持实时绘制
                                page = OobePage.Setup
                                bgScale.snapTo(1f)
                                bgBlur.snapTo(0f)
                                bgDim.snapTo(0f)
                                // 形变层挂载后再放行动画
                                withFrameNanos { }
                                morphStarted = true
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            }

            // 设置页：从选中那张语言卡片形变展开，翻完就地留下；返回时缩回卡片
            val cardSource = setupSource
            if (page == OobePage.Setup && cardSource != null) {
                key(setupSession) {
                    OobeSetupMorphLayer(
                        source = cardSource,
                        started = morphStarted,
                        screenWidth = screenWidth,
                        screenHeight = screenHeight,
                        screenCornerRadius = screenCornerRadius,
                        onSettled = {},
                        onExitStart = {},
                        continueBounds = continueBounds,
                        backgroundScale = bgScale,
                        backgroundBlur = bgBlur,
                        backgroundDim = bgDim,
                        backgroundBlurTarget = bgBlurTarget,
                        onClosed = {
                            page = OobePage.Activation
                            setupSource = null
                            enteringSetup = false
                            scope.launch {
                                // 收尾动画可能还差一两帧，直接归位，避免下次进入从 0.9 起手
                                bgScale.snapTo(1f)
                                bgBlur.snapTo(0f)
                                bgDim.snapTo(0f)
                            }
                        },
                    ) { close, settled, lottieReady ->
                        OnboardingSetupScreen(
                            state = setupState,
                            onBack = close,
                            finishing = finishing,
                            onFinishRequest = {
                                // 连点可能先于下一次重组到达，直接检查宿主状态。
                                if (mainContentLoaded && !finishing) {
                                    finishing = true
                                    onFinishStart()
                                }
                            },
                            onReachedFinishPage = onReachedFinishPage,
                            settled = settled,
                            playLottie = lottieReady,
                            mainContentLoaded = mainContentLoaded,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 设置页的卡片 → 全屏形变浮层
 *
 * @param source 起点卡片：根坐标矩形 + 实际圆角 + 内容快照
 * @param started 是否放行展开：宿主先上屏起点卡态、底层实时背景接管后置 true
 * @param onExitStart 开始收起时立即回调（宿主据此撤回背景缩放/模糊）
 * @param content 页面内容，收到「收起」回调、「形变是否落定」和「插图是否可开播」
 */
@Composable
private fun OobeSetupMorphLayer(
    source: LanguageCardSource,
    started: Boolean,
    screenWidth: Float,
    screenHeight: Float,
    screenCornerRadius: ScreenCornerRadiiPx,
    onSettled: (Boolean) -> Unit,
    onExitStart: () -> Unit,
    /** 语言页底部「继续」的矩形：收起途中点它也算点回入口。 */
    continueBounds: State<Rect>,
    onClosed: () -> Unit,
    /** 背景缩放/模糊由 morph 统一驱动，这里只做转接。 */
    backgroundScale: Animatable<Float, AnimationVector1D>,
    backgroundBlur: Animatable<Float, AnimationVector1D>,
    backgroundDim: Animatable<Float, AnimationVector1D>,
    backgroundBlurTarget: Float,
    content: @Composable (close: () -> Unit, settled: Boolean, lottieReady: Boolean) -> Unit,
) {
    val morph = rememberMorphTransition(
        cardLeft = source.bounds.left,
        cardTop = source.bounds.top,
        cardWidth = source.bounds.width,
        cardHeight = source.bounds.height,
        screenWidth = screenWidth,
        screenHeight = screenHeight,
        screenCornerRadius = screenCornerRadius,
        startCornerRadiusDp = source.cornerRadius.value,
        onBackStart = onExitStart,
        onBack = onClosed,
        autoStart = started,
        predictiveBackEnabled = { PredictiveBackSettings.enabled },
        sourceIds = setOf(OOBE_LANGUAGE_CARD_SOURCE_ID),
    )
    val dimDark = isAppDarkTheme()
    // 背景缩放/模糊由 morph 统一驱动（含续开、打断），这里只做转接。
    LaunchedEffect(morph) {
        snapshotFlow {
            Triple(morph.backgroundScale.value, morph.backgroundBlur.value, morph.state.value.progress to morph.state.value.bgAlpha)
        }.collect { (scale, blur, state) ->
            backgroundScale.snapTo(scale)
            backgroundBlur.snapTo(blur * backgroundBlurTarget)
            // 铺满那一帧压暗归零（页面已不透明盖住全屏）
            backgroundDim.snapTo(if (state.first < 1f) state.second.morphDimAlpha(dimDark) else 0f)
        }
    }

    // 落定后才录玻璃层、出底部按钮；derivedStateOf 只在布尔翻转时重组，不随每帧 progress 走。
    val settled by remember { derivedStateOf { morph.state.value.progress >= 1f } }
    // 插图在 1/3 行程（源卡快照已淡完、内容淡入一半）即开播，跟着页面露脸。
    val lottieReady by remember { derivedStateOf { morph.state.value.progress >= 0.35f } }
    // 落定状态回报宿主：宿主据此停掉下层欢迎/语言页的绘制，返回缩回时再恢复
    LaunchedEffect(settled) { onSettled(settled) }
    // 卸载时一定要复位，否则返回语言页后下层还是停绘状态
    DisposableEffect(Unit) { onDispose { onSettled(false) } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // 收起途中点回入口（源卡或底部「继续」）→ 从当前位置续播展开
            .morphReopenOnCardTap(
                morph,
                hitTest = { p -> continueBounds.value.contains(p) || morph.cardBounds.contains(p) },
            )
            // 独占触摸：形变没铺满时，下面语言页的「继续」也点不到
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = morph.state.value
                    clip = false
                    transformOrigin = TransformOrigin(s.anchorX, 0.5f)
                    scaleX = s.scale
                    scaleY = s.scale
                    translationX = s.translationX
                    translationY = s.translationY
                }
                .morphClip(morph)
                // 底色须不透明，否则透出下层语言页；用白色（起手帧压在白卡片上不闪浅蓝），
                // 设置页内部再铺渐变 / 完成页流光。
                .morphSnapshotBackground(morph, source.snapshot, Color.White, ContinuousRoundedRectangle(source.cornerRadius)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = morph.state.value.contentAlpha },
            ) {
                content({ morph.close() }, settled, lottieReady)
            }
        }
    }
}
