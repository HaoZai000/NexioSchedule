/**
 * 引导宿主：欢迎/语言页由 [HyperOSActivationScreen] 承担，设置页从选中的语言卡片形变展开
 * （[rememberMorphTransition] + [morphClip]），收尾缩到 0.8 + 模糊 8dp + 淡出后回调宿主。
 */
package com.haooz.chedule.ui.activities.oobe

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.withFrameNanos
import com.haooz.chedule.ui.theme.AppNexioTheme
import com.haooz.chedule.ui.theme.rememberAppThemeColors
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.chedule.ui.utils.MirroredSnapshotBackdrop
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.chedule.ui.utils.ScreenCornerRadiiPx
import com.haooz.chedule.ui.utils.TransitionLayerImage
import com.haooz.chedule.ui.utils.TransitionLayerSnapshot
import com.haooz.chedule.ui.utils.freezeSource
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.nexioui.background.BgEffectConfig
import com.haooz.nexioui.motion.MORPH_BACKGROUND_SCALE_EXIT_MILLIS
import com.haooz.nexioui.motion.MORPH_BACKGROUND_SCALE_OPEN_MILLIS
import com.haooz.nexioui.motion.MORPH_BACKGROUND_SHRINK
import com.haooz.nexioui.motion.MORPH_EXIT_MILLIS
import com.haooz.nexioui.motion.MORPH_OPEN_MILLIS
import com.haooz.nexioui.motion.OobeCubicOutEasing
import com.haooz.nexioui.motion.OobeHomeSpringEasing
import com.haooz.nexioui.motion.OobeQuartOutEasing
import com.haooz.nexioui.motion.OobeSinOutEasing
import com.haooz.nexioui.motion.morphClip
import com.haooz.nexioui.motion.rememberMorphTransition
import com.haooz.nexioui.window.toShape
import com.haooz.softglass.platform.isRenderEffectSupported
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 引导页专用流光配色：同一套流光算法，换成淡蓝色调。
 *
 * 颜色按 RGBA 四元组摊平，每组 4 个分量。
 */
internal val OobeBluePresetLight = BgEffectConfig.Config(
    points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f),
    colors1 = floatArrayOf(
        0.91f, 0.945f, 1.0f, 1.0f, 0.839f, 0.902f, 1.0f, 1.0f,
        0.918f, 0.965f, 1.0f, 1.0f, 0.812f, 0.878f, 1.0f, 1.0f,
    ),
    colors2 = floatArrayOf(
        0.749f, 0.851f, 1.0f, 1.0f, 0.89f, 0.941f, 1.0f, 1.0f,
        0.847f, 0.906f, 1.0f, 1.0f, 0.776f, 0.867f, 1.0f, 1.0f,
    ),
    colors3 = floatArrayOf(
        0.851f, 0.914f, 1.0f, 1.0f, 0.749f, 0.843f, 1.0f, 1.0f,
        0.914f, 0.953f, 1.0f, 1.0f, 0.788f, 0.875f, 1.0f, 1.0f,
    ),
    colorInterpPeriod = 6.0f,
    lightOffset = 0.1f,
    saturateOffset = 0.15f,
    pointOffset = 0.2f,
)

/** 深色版流光配色，仅在引导层需要跟随深色时使用（当前引导固定浅色，保留备用）。 */
internal val OobeBluePresetDark = BgEffectConfig.Config(
    points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f),
    colors1 = floatArrayOf(
        0.106f, 0.165f, 0.29f, 0.55f, 0.063f, 0.118f, 0.22f, 0.6f,
        0.086f, 0.161f, 0.302f, 0.6f, 0.055f, 0.102f, 0.188f, 0.6f,
    ),
    colors2 = floatArrayOf(
        0.043f, 0.098f, 0.235f, 0.6f, 0.11f, 0.18f, 0.35f, 0.55f,
        0.06f, 0.13f, 0.28f, 0.6f, 0.03f, 0.08f, 0.2f, 0.6f,
    ),
    colors3 = floatArrayOf(
        0.16f, 0.24f, 0.42f, 0.5f, 0.07f, 0.13f, 0.3f, 0.55f,
        0.13f, 0.21f, 0.4f, 0.5f, 0.05f, 0.11f, 0.26f, 0.6f,
    ),
    colorInterpPeriod = 8.0f,
    lightOffset = 0.0f,
    saturateOffset = 0.12f,
    pointOffset = 0.4f,
)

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

/** 背景快照四周的兜底色：引导页渐变（#E3EEFF → #EFF6FF → #F8FBFF）的中档。 */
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
    // 当前是否已经进到设置页；欢迎 / 语言两页由 HyperOSActivationScreen 自己管
    var page by remember { mutableStateOf(OobePage.Activation) }
    // 每次进设置页换一份新的形变实例：形变播完后内部状态不能再复用
    var setupSession by remember { mutableIntStateOf(0) }
    // 形变起点 = 选中那张语言卡片（矩形 + 圆角 + 内容快照）
    var setupSource by remember { mutableStateOf<LanguageCardSource?>(null) }
    // 设置页铺满后，下面的欢迎/语言页整层停绘：实时光场每帧都在算，盖住了就没必要再画
    var activationCovered by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val screenCornerRadius = rememberScreenCornerRadiiPx()
    val finishBlurPx = remember(density) { with(density) { OOBE_FINISH_BLUR_DP.dp.toPx() } }
    val blurSupported = remember { isRenderEffectSupported() }

    // 形变期间背景退到后面：整页快照缩到 0.9 + 12dp 模糊，露出部分用同图镜像补齐。
    // 语言页快照为静止渐变 + 列表（光场入场时已淡完），冻住不跳色。
    val bgScale = remember { Animatable(1f) }
    val bgBlur = remember { Animatable(0f) }
    val bgBlurTarget = remember(density) { with(density) { OOBE_BG_BLUR_DP.dp.toPx() } }
    val scope = rememberCoroutineScope()

    // 背景快照：整页按需录一层，缩放的是它而不是实时页
    val pageLayer = rememberGraphicsLayer()
    var pageRecordRequest by remember { mutableIntStateOf(0) }
    val pageLastRecorded = remember { intArrayOf(-1) }
    var bgSnapshot by remember { mutableStateOf<TransitionLayerSnapshot?>(null) }
    // 形变放行开关：先把起点卡态上屏、藏掉实时页、快照就位，再放开动画，首帧不会有空洞
    var morphStarted by remember { mutableStateOf(false) }
    var enteringSetup by remember { mutableStateOf(false) }

    suspend fun capturePageSnapshot(): TransitionLayerSnapshot? {
        pageRecordRequest++
        while (pageLastRecorded[0] != pageRecordRequest) withFrameNanos { }
        return if (pageLayer.size.width > 0 && pageLayer.size.height > 0) {
            TransitionLayerSnapshot(pageLayer)
        } else {
            null
        }
    }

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
    )
    // 退场缩小时按屏幕圆角裁切，四角跟屏幕形状对齐
    val finishClipShape = remember(screenCornerRadius, density) {
        if (screenCornerRadius.maxRadius > 0f) screenCornerRadius.toShape(density) else null
    }
    // 退场收尾跟真实动画走：淡出到位才结束，掉帧拖长动画时不会提前卸载引导
    LaunchedEffect(finishing) {
        if (!finishing) return@LaunchedEffect
        snapshotFlow { finishAlpha }.first { it >= 1f }
        onFinish()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 不缩放的整屏浅色底：退场缩小时四角露出的仍是引导底色，而不是下层深色 surface。
        // background 必须在 graphicsLayer 之后，否则 alpha 管不到它
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 1f - finishAlpha }
                .background(OobeBackgroundBrush),
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                // 收尾图层：背景、页面、按钮一起走，不会露出下层页面
                .graphicsLayer {
                    alpha = 1f - finishAlpha
                    val shrink = 1f - OOBE_FINISH_SHRINK * finishScale
                    scaleX = shrink
                    scaleY = shrink
                    val radius = finishBlurPx * finishScale
                    renderEffect = if (blurSupported && radius > 0.01f) {
                        BlurEffect(null, radius, radius, TileMode.Clamp)
                    } else {
                        null
                    }
                }
                // 圆角裁切须在缩放前作用于内容（置于 graphicsLayer 内层）；
                // 若裁全屏圆角再缩到 0.8，内容四角会露出直角。
                .then(
                    if (finishing && finishClipShape != null) {
                        Modifier.clip(finishClipShape)
                    } else {
                        Modifier
                    },
                )
                // 引导层独占触摸：这一层成为命中目标，下层应用收不到点击。
                // 只占位、不消费事件——消费会把页内滚动当成「被父级抢走」而取消
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                    }
                },
        ) {
            val screenWidth = constraints.maxWidth.toFloat()
            val screenHeight = constraints.maxHeight.toFloat()

            // 欢迎页 + 语言页：常驻。设置页形变时会盖在它上面，它不必卸载
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // 只在被请求时录一帧整页（形变背景用）；快照上屏期间实时页整块不画
                    .drawWithContent {
                        if (activationCovered) return@drawWithContent
                        if (pageLastRecorded[0] != pageRecordRequest) {
                            pageLayer.record { this@drawWithContent.drawContent() }
                            pageLastRecorded[0] = pageRecordRequest
                            drawLayer(pageLayer)
                        } else if (bgSnapshot == null) {
                            drawContent()
                        }
                    },
            ) {
                HyperOSActivationScreen(
                    onContinue = { pref, source ->
                        if (setupSource == null && !enteringSetup) {
                            enteringSetup = true
                            scope.launch {
                                selectLanguage(pref)
                                setupSource = source
                                setupSession++
                                morphStarted = false
                                // 先切页：形变层以「起点卡态」上屏，画面不变，
                                // 接着拍的整页快照里就是干净的语言页
                                page = OobePage.Setup
                                val snapshot = capturePageSnapshot()
                                snapshot?.freezeSource()
                                bgScale.snapTo(1f)
                                bgBlur.snapTo(0f)
                                bgSnapshot = snapshot
                                // 快照层上屏（替换实时页）后再放行动画
                                withFrameNanos { }
                                withFrameNanos { }
                                morphStarted = true
                                launch {
                                    bgScale.animateTo(
                                        targetValue = MORPH_BACKGROUND_SHRINK,
                                        animationSpec = tween(
                                            MORPH_BACKGROUND_SCALE_OPEN_MILLIS,
                                            easing = OobeQuartOutEasing,
                                        ),
                                    )
                                }
                                launch {
                                    bgBlur.animateTo(
                                        targetValue = bgBlurTarget,
                                        animationSpec = tween(MORPH_OPEN_MILLIS, easing = OobeQuartOutEasing),
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // 形变背景：整页快照缩放 + 模糊，露出部分用同一张图的镜像补齐，不缩放实时页
            val backgroundSnapshot = bgSnapshot
            if (backgroundSnapshot != null && !activationCovered) {
                MirroredSnapshotBackdrop(
                    snapshot = backgroundSnapshot,
                    shrink = { bgScale.value },
                    modifier = Modifier.fillMaxSize(),
                    backgroundColor = OOBE_BG_BASE,
                    blurRadiusPx = { bgBlur.value },
                )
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
                        onSettled = { activationCovered = it },
                        onExitStart = {
                            scope.launch {
                                launch {
                                    bgScale.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(
                                            MORPH_BACKGROUND_SCALE_EXIT_MILLIS,
                                            easing = OobeCubicOutEasing,
                                        ),
                                    )
                                }
                                launch {
                                    bgBlur.animateTo(
                                        targetValue = 0f,
                                        animationSpec = tween(MORPH_EXIT_MILLIS, easing = OobeCubicOutEasing),
                                    )
                                }
                            }
                        },
                        onClosed = {
                            // 实时页恢复绘制与快照撤下在同一帧完成，不会露出空底
                            bgSnapshot = null
                            page = OobePage.Activation
                            setupSource = null
                            enteringSetup = false
                            scope.launch {
                                // 收尾动画可能还差一两帧，直接归位，避免下次进入从 0.9 起手
                                bgScale.snapTo(1f)
                                bgBlur.snapTo(0f)
                            }
                        },
                    ) { close, settled, lottieReady ->
                        OnboardingSetupScreen(
                            state = setupState,
                            onBack = close,
                            onFinishRequest = {
                                finishing = true
                                onFinishStart()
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
 * 设置页的卡片 → 全屏形变浮层：graphicsLayer 管缩放/位移/锚点，[morphClip] 裁形状，内容按 contentAlpha 淡入；
 * 退出由 [rememberMorphTransition] 收回卡片。头 1/3 行程另画源卡内容快照，避免文字与对勾在起手帧消失。
 *
 * @param source 起点卡片：根坐标矩形 + 实际圆角 + 内容快照
 * @param started 是否放行展开：宿主先上屏起点卡态、切到背景快照后置 true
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
    onClosed: () -> Unit,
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
    )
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
            // 独占触摸：形变没铺满时，下面语言页的「继续」也点不到
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                }
            }
            .drawBehind {
                // 压暗随进度单调加深；铺满那一帧直接不画（页面已不透明盖住全屏）
                val s = morph.state.value
                if (s.progress < 1f && s.bgAlpha > 0.001f) {
                    drawRect(Color.Black.copy(alpha = s.bgAlpha))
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
                .background(Color.White),
        ) {
            // 源卡内容快照在形变开头顶着（snapshotAlpha 于 1/3 行程归零）；按原宽高比铺满页宽贴左上角，
            // 收起时正好落回卡片原位。
            source.snapshot?.let { snapshot ->
                val aspect = remember(snapshot) {
                    val w = snapshot.layer.size.width
                    val h = snapshot.layer.size.height
                    if (w > 0 && h > 0) w.toFloat() / h else 1f
                }
                TransitionLayerImage(
                    snapshot = snapshot,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .clip(ContinuousRoundedRectangle(source.cornerRadius))
                        .graphicsLayer { alpha = morph.state.value.snapshotAlpha },
                    contentScale = ContentScale.FillBounds,
                    alignment = Alignment.TopStart,
                )
            }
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
