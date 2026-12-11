/**
 * 首次启动引导的页面层：语言页、设置页，以及两者之间的横向 3D 翻转。
 *
 * 语言页与设置页各自持有状态，互不共享；欢迎页与整体时序见 OnboardingFlow.kt。
 */
package com.haooz.chedule.ui.activities.oobe

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.haooz.chedule.data.platform.PrivacyConsent
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.i18n.AppLanguage
import com.haooz.chedule.i18n.ChromeStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.L10n
import com.haooz.chedule.i18n.LanguagePref
import com.haooz.chedule.i18n.LanguageStore
import com.haooz.chedule.i18n.MiscStr
import com.haooz.chedule.i18n.OnboardingStr
import com.haooz.chedule.i18n.PreferenceStr
import com.haooz.chedule.ui.activities.PrivacyPolicyScreen
import com.haooz.chedule.ui.activities.main.TabletTabTransitionSpec
import com.haooz.nexioui.textbutton.TextButton
import com.haooz.nexioui.dropdown.OptionDropdownMenu
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.text.miuix.Text
import com.haooz.chedule.ui.navigation.NAV_ENTER_DURATION
import com.haooz.chedule.ui.navigation.NAV_ENTER_EASING
import com.haooz.chedule.ui.navigation.NAV_EXIT_DURATION
import com.haooz.chedule.ui.navigation.NAV_EXIT_EASING
import com.haooz.chedule.ui.navigation.NAV_PARALLAX
import com.haooz.chedule.ui.navigation.NAV_BG_DIM
import com.haooz.chedule.ui.navigation.rememberNavTransitionState
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.KEY_TODAY_INFO_CARDS
import com.haooz.chedule.ui.utils.LocalLocationPermissionRequester
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.chedule.ui.utils.clipDuringTransition
import com.haooz.chedule.ui.utils.isAndroidPlatform
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.chedule.ui.utils.screenWidthDp
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.nexioui.window.toShape
import com.haooz.chedule.uishared.resources.Res
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.platform.isRenderEffectSupported
import io.github.alexzhirkevich.compottie.Lottie
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import io.github.alexzhirkevich.compottie.rememberLottieComposition
import io.github.alexzhirkevich.compottie.rememberLottiePainter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.checkbox.Checkbox
import com.haooz.nexioui.checkbox.CheckboxDefaults
import com.haooz.nexioui.dropdown.DropdownDefaults
import com.haooz.nexioui.dropdown.DropdownEntry
import com.haooz.nexioui.dropdown.DropdownItem
import androidx.compose.material3.Icon
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.switch.Switch
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.ChevronBackward
import com.haooz.nexioui.icon.extended.ChevronForward
import com.haooz.nexioui.switchpreference.SwitchPreference
import com.haooz.nexioui.navigationback.NavigationBackHandlerFor
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.DpOffset
import com.haooz.chedule.ui.theme.AppNexioTheme
import com.haooz.chedule.ui.theme.rememberAppThemeColors
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.nexioui.iconbutton.IconButton

/** 与设置页共用的偏好文件名。 */
private const val PREFS_APP = "app_preferences"

/** 默认首页的持久化取值，与设置页保持一致。 */
private const val HOMEPAGE_TODAY = "今日"
private const val HOMEPAGE_SCHEDULE = "课程表"

/** 引导页正文配色：浅色渐变底，固定黑字。 */
private val TitleColor = Color(0xFF000000)
private val SummaryColor = Color(0x66000000)

/** 引导页底色。语言卡翻成整屏页时翻转层要原样重铺一遍，故提为共用。 */
internal val OobeBackgroundBrush = Brush.verticalGradient(
    listOf(Color(0xFFE3EEFF), Color(0xFFEFF6FF), Color(0xFFF8FBFF)),
)

/**
 * 底色对应的实色（取渐变中间那一档）。
 *
 * 玻璃按钮采样的是页面这一层，必须有东西可采；完成页把渐变让给流光后，
 * 下面还得垫一层不透明的实色，否则玻璃采到的是透明。
 */
private val OobeBackgroundBase = Color(0xFFEFF6FF)

/**
 * OOBE 左右留白：手机沿用各元素的原值，平板按屏宽渐进加大
 * 600dp 以下不动，600～1200dp 渐进增加最多 216dp
 */
@Composable
internal fun oobeHorizontalPadding(base: Dp): Dp {
    if (!isTabletWidth()) return base
    val extra = ((screenWidthDp() - 600).coerceIn(0, 600) / 600f * 216).dp
    return base + extra
}

// 引导的展示条件与隐私政策同意状态完全等价：未同意「当前版本」就先走引导。
// 递增 PrivacyConsent.CURRENT_VERSION 即让全部用户重新经历一次引导，

/** 单页形态，决定正文布局。 */
private enum class OobeKind { Language, Terms, Basic, Toggle, Finish }

/** 引导中的一页。 */
private class OobeStep(
    /** `files/lottie` 下的素材名（不含扩展名）；空串表示无插图。 */
    val asset: String,
    val title: L10n,
    val desc: L10n,
    val kind: OobeKind,
    /** 开关类页面的选项文案。 */
    val toggle: L10n? = null,
)

private val LanguageStep = OobeStep(
    "language",
    OnboardingStr.languageTitle,
    OnboardingStr.languageDesc,
    OobeKind.Language,
)

private val TermsStep = OobeStep(
    "terms",
    OnboardingStr.termsTitle,
    OnboardingStr.termsDesc,
    OobeKind.Terms,
)

private val BasicStep = OobeStep(
    "basic_settings",
    OnboardingStr.basicTitle,
    OnboardingStr.basicDesc,
    OobeKind.Basic,
)

private val LocationStep = OobeStep(
    "location",
    OnboardingStr.locationTitle,
    OnboardingStr.locationDesc,
    OobeKind.Toggle,
    OnboardingStr.locationSwitch,
)

private val FinishStep = OobeStep(
    "",
    OnboardingStr.finishTitle,
    OnboardingStr.finishDesc,
    OobeKind.Finish,
)

/**
 * 设置页的页序：位置服务只在开启天气时出现。
 *
 * 两份表都是常量，避免每次重组重建列表。
 */
private val SetupStepsWithLocation = listOf(TermsStep, BasicStep, LocationStep, FinishStep)
private val SetupStepsWithoutLocation = listOf(TermsStep, BasicStep, FinishStep)

private fun oobeSetupSteps(weatherOn: Boolean): List<OobeStep> =
    if (weatherOn) SetupStepsWithLocation else SetupStepsWithoutLocation

/**
 * 设置页自身的状态，与欢迎页、语言页互不影响。
 *
 * 开关初值直接读当前偏好，进引导时看到的就是实际生效值。
 */
internal class OobeSetupState {

    private val appPrefs = AppStorage.store(PREFS_APP)
    private val repository = CourseRepository.getInstance()

    var step by mutableIntStateOf(0)
    var agreed by mutableStateOf(false)
    var locationOn by mutableStateOf(true)

    var weatherOn by mutableStateOf(appPrefs.getBoolean(KEY_TODAY_INFO_CARDS, true))
    var predictiveBackOn by mutableStateOf(
        appPrefs.getBoolean(PredictiveBackSettings.KEY_PREDICTIVE_BACK_ANIMATION, true)
    )
    var defaultHomepage by mutableStateOf(repository.getDefaultHomepage())
    var mainUiStyle by mutableStateOf(repository.getMainUiStyle())
    var materialLevel by mutableStateOf(AppMaterialSettings.level)

    /** 默认首页立刻落盘：选择结果要在引导结束后仍然生效。 */
    fun selectDefaultHomepage(value: String) {
        defaultHomepage = value
        repository.setDefaultHomepage(value)
    }

    /** 主界面风格同样立刻落盘：默认 / 沉浸。 */
    fun selectMainUiStyle(value: String) {
        mainUiStyle = value
        repository.setMainUiStyle(value)
    }
}

/** 当前是否停在最后的「欢迎使用」页。 */
internal fun OobeSetupState.isFinishStep(): Boolean {
    val steps = oobeSetupSteps(weatherOn)
    return steps[step.coerceIn(0, steps.lastIndex)].kind == OobeKind.Finish
}

/**
 * 语言页：只有两张语言卡，选中即通知宿主。
 *
 * @param hidden 正在翻出去的那张卡，由翻转层重画，原位留白
 * @param onPick 选中回调，携带该卡在窗口中的矩形，供翻转层起翻
 * @param onRootPositioned 页面上报自身 root 坐标，翻转层据此把卡片矩形换算到本地坐标
 */
@Composable
internal fun OnboardingLanguageScreen(
    hidden: LanguagePref?,
    onBack: () -> Unit,
    onPick: (LanguagePref, Rect) -> Unit,
    onRootPositioned: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 卡片矩形只在点击时读一次，用普通 Map：写快照状态只会带来无意义的失效与开销
    val cardRects = remember { mutableMapOf<LanguagePref, Rect>() }
    val actionBarBackdrop = rememberLayerBackdrop()

    Column(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { onRootPositioned(it.positionInRoot()) }
            .background(OobeBackgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        OobeActionBar(showBack = true, backdrop = actionBarBackdrop, onBack = onBack)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            StandardPage(LanguageStep, playLottie = true) {
                LanguageCard(
                    hidden = hidden,
                    onSelect = { pref -> cardRects[pref]?.let { onPick(pref, it) } },
                    onBounds = { pref, rect -> cardRects[pref] = rect },
                )
            }
        }
    }
}

/**
 * 设置页：协议与声明 → 基础设置 → 位置服务（仅开启天气时）→ 完成页；页内切换与平板主 tab 同套参数（新旧两页交叉缩放、淡变、模糊）。
 * @param onFinishRequest 点击「开始使用」，退场动画由宿主统一处理
 * @param onReachedFinishPage 完成页入场结束后回调，宿主据此开始加载主界面
 * @param settled 形变是否已落定；落定前底部按钮不可点
 * @param playLottie 顶部插图是否可以开播：跟随形变进度提前放行，不必等整段动画落定
 * @param mainContentLoaded 主界面是否已加载完成，完成页的「开始使用」等它加载完才出现
 */
@Composable
internal fun OnboardingSetupScreen(
    state: OobeSetupState,
    onBack: () -> Unit,
    onFinishRequest: () -> Unit,
    onReachedFinishPage: () -> Unit = {},
    settled: Boolean = true,
    playLottie: Boolean = true,
    mainContentLoaded: Boolean = true,
    modifier: Modifier = Modifier,
) {
    // 关闭天气时定位页不出现、页数会变，索引在这里夹一次，避免越界
    val steps = oobeSetupSteps(state.weatherOn)
    val lastStep = steps.lastIndex
    val stepIndex = state.step.coerceIn(0, lastStep)
    val current = steps[stepIndex]

    var shownStep by remember { mutableIntStateOf(stepIndex) }
    var fromStep by remember { mutableIntStateOf(-1) }
    var everSwitched by remember { mutableStateOf(false) }
    val stepProgress = remember(shownStep) {
        Animatable(if (everSwitched) 0f else 1f)
    }
    LaunchedEffect(stepIndex) {
        if (stepIndex == shownStep) return@LaunchedEffect
        everSwitched = true
        fromStep = shownStep
        shownStep = stepIndex
    }
    LaunchedEffect(stepProgress) {
        stepProgress.animateTo(
            1f,
            tween(TabletTabTransitionSpec.DURATION_MS, easing = FastOutSlowInEasing),
        )
        fromStep = -1
    }

    val shown = steps[shownStep.coerceIn(0, lastStep)]
    val finishIncoming = shown.kind == OobeKind.Finish

    val requestLocationPermission = LocalLocationPermissionRequester.current
    val blurSupported = remember { isRenderEffectSupported() }

    // 完成页的按钮要等主界面加载完；其它页的按钮跟内容一起淡入，不必等形变落定
    // （contentAlpha 在形变 60% 就满，等落定会先亮着文字、再单独冒一个按钮出来）
    val buttonVisible = current.kind != OobeKind.Finish || mainContentLoaded
    val buttonAlpha by animateFloatAsState(
        targetValue = if (buttonVisible) 1f else 0f,
        animationSpec = tween(320),
        label = "oobePrimaryButtonAlpha",
    )

    // 完成页入场结束再通知宿主加载主界面，避免两套动画抢同一段帧
    LaunchedEffect(current.kind) {
        if (current.kind == OobeKind.Finish) {
            delay(FINISH_ANNOUNCE_DELAY_MILLIS.toLong().milliseconds)
            onReachedFinishPage()
        }
    }

    // 隐私政策在本层内就地展开，不走宿主路由，避免返回键被两处处理。
    var policyPresent by remember { mutableStateOf(false) }
    var policyOpen by remember { mutableStateOf(false) }
    val policyProgress = rememberNavTransitionState(initialValue = 0f)
    val policyInFlight = remember(policyProgress) {
        { policyProgress.value > 0f && policyProgress.value < 1f }
    }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenCorners = rememberScreenCornerRadiiPx()
    val policyClipShape = remember(screenCorners, density) {
        if (screenCorners.maxRadius > 0f) screenCorners.toShape(density) else null
    }

    fun openPolicy() {
        policyPresent = true
        policyOpen = true
        policyProgress.snapTo(0f)
        scope.launch {
            policyProgress.animateTo(1f, tween(NAV_ENTER_DURATION, easing = NAV_ENTER_EASING))
        }
    }

    fun closePolicy() {
        policyOpen = false
        scope.launch {
            val finished =
                policyProgress.animateTo(0f, tween(NAV_EXIT_DURATION, easing = NAV_EXIT_EASING))
            if (finished) policyPresent = false
        }
    }

    NavigationBackHandlerFor(
        enabled = !policyOpen && current.kind != OobeKind.Finish && state.step > 0,
        onBackCompleted = { state.step-- },
        onBackCancelled = {},
    )
    NavigationBackHandlerFor(
        enabled = policyOpen,
        onBackCompleted = { closePolicy() },
        onBackCancelled = {},
    )

    // 下拉菜单的采样源：录下引导层自身（渐变底 + 卡片），弹窗按这层做玻璃
    val dropdownBackdrop = rememberLayerBackdrop()
    // 页内开关、同意态、默认首页、主界面风格、材质档与深浅色都不经过动画，靠指纹补录那一帧即可
    val darkTheme = isAppDarkTheme()
    val dropdownRecordKey = remember(
        shownStep,
        fromStep,
        finishIncoming,
        darkTheme,
        state.agreed,
        state.weatherOn,
        state.locationOn,
        state.predictiveBackOn,
        state.defaultHomepage,
        state.mainUiStyle,
        state.materialLevel,
    ) {
        listOf(
            shownStep,
            fromStep,
            finishIncoming,
            darkTheme,
            state.agreed,
            state.weatherOn,
            state.locationOn,
            state.predictiveBackOn,
            state.defaultHomepage,
            state.mainUiStyle,
            state.materialLevel,
        )
    }
    // 切页动画在绘制期推进，按上一帧的进度判断变化即可在落定帧补录；
    // 完成页的流光与字标常驻逐帧，只有它需要一直录
    val dropdownMustRecord: () -> Boolean = remember(stepProgress, finishIncoming) {
        var lastProgress = Float.NaN
        {
            val p = stepProgress.value
            val moved = p != lastProgress
            lastProgress = p
            finishIncoming || moved
        }
    }

    // 透明 Scaffold 只为给基础设置里的下拉菜单提供本地弹窗宿主（引导层在应用根 Scaffold 之外）
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // 下层：引导页本身，随转场向左让出
            Box(
                Modifier
                    .fillMaxSize()
                    // 被完全盖住时停绘；层仍留在组合里，状态不丢
                    .drawWithContent { if (policyProgress.value < 1f) drawContent() }
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height) {
                            placeable.place(
                                (-NAV_PARALLAX * policyProgress.value * placeable.width).roundToInt(),
                                0,
                            )
                        }
                    },
            ) {
                // 整屏录一层：不透明的渐变底必须在层内，玻璃按钮才采得到东西。
                // 形变期间也挂采样层，否则顶栏返回键采不到背景、没有玻璃效果。
                Box(
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(
                            dropdownBackdrop,
                            recordKey = dropdownRecordKey,
                            mustRecord = dropdownMustRecord,
                        ),
                ) {
                    // 实色垫底：底部玻璃按钮采样的是这一层，整层透明会让它采到空气、
                    // 渲染成一块没有内容的玻璃。所有页面都垫，完成页叠在上面的流光也才有底
                    Box(Modifier.fillMaxSize().background(OobeBackgroundBase))

                    // 普通步骤的底色；完成页把它让给流光，随切页进度淡出而不是硬切
                    Box(
                        Modifier.fillMaxSize().drawBehind {
                            val a = if (finishIncoming) 1f - stepProgress.value else 1f
                            if (a > 0.001f) drawRect(OobeBackgroundBrush, alpha = a)
                        },
                    )

                    // 完成页用首页那套 HyperOS 光场（与欢迎页同一渲染链），随切页进度淡入；
                    // 流光与字标（光场 shader 绘制）都须留在这一层，玻璃按钮才采得到。
                    if (finishIncoming) {
                        val finishGlowState = remember {
                            HyperOSBackdropState().apply {
                                // 完成页不要重播入场，直接停在欢迎页流光的稳定态。
                                lightProgress = 1f
                                rippleProgress = 1f
                                rippleOpacity = 1f
                                waveProgress = 1.2f
                                waveOpacity = 0.8f
                                waveCenterY = 0.5f
                                // 字标交给光场：与欢迎页同一套纹理/流光，停在入场完成态
                                logoOpacity = 1f
                                logoScale = 1f
                                logoYRef = 0f
                                buttonShadowAlpha = 0f
                                settingProgress = 0f
                            }
                        }
                        Box(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = stepProgress.value },
                        ) {
                            HyperOSWelcomeBackdrop(
                                state = finishGlowState,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        OobeFinishHero(
                            desc = shown.desc,
                            progress = { stepProgress.value },
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            val from = fromStep
                            if (from in steps.indices) {
                                OobeStepPage(
                                    step = steps[from],
                                    state = state,
                                    backdrop = dropdownBackdrop,
                                    old = true,
                                    progress = { stepProgress.value },
                                    blurSupported = blurSupported,
                                    // 与当前页共用同一条开播时机（形变到 1/3 行程即可）
                                    playLottie = playLottie,
                                    onOpenPrivacyPolicy = { openPolicy() },
                                )
                            }
                            OobeStepPage(
                                step = shown,
                                state = state,
                                backdrop = dropdownBackdrop,
                                old = false,
                                progress = { stepProgress.value },
                                blurSupported = blurSupported,
                                playLottie = playLottie,
                                onOpenPrivacyPolicy = { openPolicy() },
                            )

                            // 同意行叠在本页最下方：属于页面内部，但不占滚动布局
                            if (shown.kind == OobeKind.Terms) {
                                TermsAgreeRow(
                                    agreed = state.agreed,
                                    onAgreedChange = { state.agreed = it },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .zIndex(2f)
                                        .graphicsLayer { alpha = stepProgress.value }
                                        .padding(bottom = 16.dp),
                                )
                            }
                        }

                        // 给悬浮在底部的按钮留出高度，避免遮住内容
                        Spacer(Modifier.height(50.dp + 38.dp))
                    }
                }

                // 返回键与「继续」共用 dropdownBackdrop，且都置于录制层外，避免按钮入采样源形成循环采样。
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
                ) {
                    OobeActionBar(
                        showBack = current.kind != OobeKind.Finish,
                        backdrop = dropdownBackdrop,
                        onBack = {
                            if (stepIndex == 0) onBack() else state.step = stepIndex - 1
                        },
                    )
                }

                OobePrimaryButton(
                    text = if (current.kind == OobeKind.Finish) {
                        OnboardingStr.start()
                    } else {
                        OnboardingStr.next()
                    },
                    backdrop = dropdownBackdrop,
                    // 按钮在形变途中就露出来了，但那时页面还没铺满、下层语言页也点得到，
                    // 所以要等落定才可点
                    enabled = settled && buttonVisible &&
                        (current.kind != OobeKind.Terms || state.agreed),
                    // 「开始使用」：白色填充 + 黑色文字
                    primary = true,
                    fillColor = if (current.kind == OobeKind.Finish) Color.White else null,
                    textColor = if (current.kind == OobeKind.Finish) Color(0xFF000000) else null,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        // 完成页等主界面加载完再轻微上浮淡入；其它页 alpha 早已是 1，
                        // 跟着外层 contentAlpha 一起露脸
                        .graphicsLayer {
                            alpha = buttonAlpha
                            translationY = (1f - buttonAlpha) * 10.dp.toPx()
                        },
                    onClick = {
                        if (current.kind == OobeKind.Finish) {
                            onFinishRequest()
                        } else {
                            // 协议页点继续即视为同意隐私政策：同意入口只在这里
                            if (current.kind == OobeKind.Terms) {
                                PrivacyConsent.setConsented()
                            }
                            // 位置服务页：开关开着才弹系统权限，关着不打扰
                            if (current.kind == OobeKind.Toggle && state.locationOn) {
                                requestLocationPermission()
                            }
                            state.step = (stepIndex + 1).coerceAtMost(lastStep)
                        }
                    },
                )
            }

            if (policyPresent) {
                // 黑幕只压暗下层，不压当前页
                Box(
                    Modifier.fillMaxSize().drawBehind {
                        val a = if (policyProgress.value < 1f) {
                            NAV_BG_DIM * policyProgress.value
                        } else {
                            0f
                        }
                        if (a > 0.001f) drawRect(Color.Black.copy(alpha = a))
                    },
                )
                // 上层：隐私政策全文，转场期间裁屏幕圆角
                Box(
                    Modifier
                        .fillMaxSize()
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            layout(placeable.width, placeable.height) {
                                placeable.place(
                                    ((1f - policyProgress.value) * placeable.width).roundToInt(),
                                    0,
                                )
                            }
                        }
                        .clipDuringTransition(policyClipShape, policyInFlight),
                ) {
                    PolicyOverlay(onClose = { closePolicy() })
                }
            }
        }
    }
}

/** 完成页入场到「通知宿主加载主界面」之间的等待（毫秒）。 */
private const val FINISH_ANNOUNCE_DELAY_MILLIS = 420

/** 应用内《隐私政策》全文页，盖在引导之上；返回只关这一层。 */
@Composable
private fun PolicyOverlay(onClose: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            // 这一层成为命中目标，点击不会落到下面的引导页。
            // 只占位、不消费事件：消费会把页内滚动当成「被父级抢走」而取消
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                }
            },
    ) {
        // 与路由里的隐私政策页同一套壳：顶部材质模糊、标题与返回都由它提供
        DocumentPageScaffold(
            title = ChromeStr.privacyPolicy(),
            onBack = onClose,
        ) { scrollBehavior, _ ->
            PrivacyPolicyScreen(scrollBehavior = scrollBehavior)
        }
    }
}

/** 切页中的一页：与平板端主 tab 转场同参数（旧页缩到 0.98、模糊升起、淡出）。 */
@Composable
private fun OobeStepPage(
    step: OobeStep,
    state: OobeSetupState,
    backdrop: GlassBackdrop,
    old: Boolean,
    progress: () -> Float,
    blurSupported: Boolean,
    playLottie: Boolean,
    onOpenPrivacyPolicy: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            // 新页压在旧页之上，交叉时不被旧页盖住
            .zIndex(if (old) 0f else 1f)
            .graphicsLayer {
                val p = progress()
                val min = TabletTabTransitionSpec.SCALE_MIN
                alpha = if (old) 1f - p else p
                val scale = if (old) 1f + (min - 1f) * p else min + (1f - min) * p
                scaleX = scale
                scaleY = scale
                val blurDp = TabletTabTransitionSpec.MAX_BLUR_DP * if (old) p else (1f - p)
                renderEffect = if (blurSupported && blurDp > 0.01f) {
                    val blurPx = blurDp.dp.toPx()
                    BlurEffect(null, blurPx, blurPx, TileMode.Clamp)
                } else {
                    null
                }
            },
    ) {
        OobeStepContent(step, state, backdrop, playLottie, onOpenPrivacyPolicy)
    }
}

/** 设置页里单页的正文。 */
@Composable
private fun OobeStepContent(
    page: OobeStep,
    state: OobeSetupState,
    backdrop: GlassBackdrop,
    playLottie: Boolean,
    onOpenPrivacyPolicy: () -> Unit,
) {
    when (page.kind) {
        OobeKind.Terms -> StandardPage(
            page,
            playLottie = playLottie,
            content = { TermsCard(onOpenPrivacyPolicy = onOpenPrivacyPolicy) },
        )

        OobeKind.Basic -> StandardPage(
            page,
            playLottie = playLottie,
            content = { BasicSettingsCard(state, backdrop) },
        )

        OobeKind.Toggle -> StandardPage(
            page,
            playLottie = playLottie,
            content = {
                ToggleCard(
                    label = page.toggle ?: page.title,
                    checked = state.locationOn,
                    onCheckedChange = { state.locationOn = it },
                )
            },
        )

        // 完成页字标由光场 shader 绘制，这里不画内容
        OobeKind.Finish -> Unit

        // 语言页是独立页面，不会走到这里
        OobeKind.Language -> Unit
    }
}

/**
 * 完成页说明文字：字标由光场 shader 画（与欢迎页同一套），中心在 41%，
 * 行高约 47dp，说明落在字标下方。坐标按整屏算，不吃安全区。
 *
 * @param progress 切页进度，整页按它淡入
 */
@Composable
private fun OobeFinishHero(
    desc: L10n,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            // 进度只在绘制阶段读，淡入不触发重组
            .graphicsLayer { alpha = progress() },
    ) {
        Text(
            text = desc(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = maxHeight * 0.41f + 13.dp + 74.dp)
                .padding(horizontal = oobeHorizontalPadding(32.dp)),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            color = SummaryColor,
        )
    }
}

/**
 * 基础设置：天气单独一张卡（它决定后面还有没有位置服务页），其余选项一张卡。
 *
 * 卡片内顺序：应用材质效果 → 主界面风格 → 默认首页 → 预测性返回动画。
 * 所有开关立即写盘——引导里改的就是真实偏好，不是草稿。
 */
@Composable
private fun BasicSettingsCard(
    state: OobeSetupState,
    backdrop: GlassBackdrop,
) {
    val appPrefs = remember { AppStorage.store(PREFS_APP) }
    // 与设置页同一套：容器透明，玻璃底交给采样层
    val glassDropdownColors = DropdownDefaults.dropdownColors(
        containerColor = Color.Transparent,
        selectedContainerColor = Color.Transparent,
    )
    // 与设置页同口径：玻璃能力不完整（Android < 33）时档位锁进无材质
    val materialLocked = !AppMaterialSettings.isGlassCapable()
    val effectiveMaterialLevel =
        if (materialLocked) AppMaterialSettings.NONE else state.materialLevel

    Column(modifier = Modifier.fillMaxWidth()) {
        Card(modifier = Modifier.fillMaxWidth()) {
            SwitchPreference(
                title = PreferenceStr.showWeather(),
                summary = PreferenceStr.showWeatherSummary(),
                checked = state.weatherOn,
                onCheckedChange = {
                    state.weatherOn = it
                    appPrefs.edit { putBoolean(KEY_TODAY_INFO_CARDS, it) }
                },
            )
        }
        // 提示写在卡片外：下一页才要定位权限，先说明一句，免得到时候突然弹窗
        if (state.weatherOn) {
            Text(
                text = OnboardingStr.weatherLocationHint(),
                modifier = Modifier
                    .fillMaxWidth()
                    // 18dp 与卡片内标题文字左缘对齐
                    .padding(start = 18.dp, end = 18.dp, top = 8.dp),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = SummaryColor,
            )
        }
        Spacer(Modifier.height(10.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            // 平台锁定档位时不给切换入口（鸿蒙：玻璃能力固定），与设置页一致
            if (AppMaterialSettings.lockedLevel == null) {
                fun selectAppMaterial(value: String) {
                    AppMaterialSettings.apply(value)
                    state.materialLevel = AppMaterialSettings.level
                    appPrefs.edit {
                        putString(AppMaterialSettings.KEY_APP_MATERIAL, state.materialLevel)
                    }
                }
                val appMaterialEntry = DropdownEntry(
                    items = if (materialLocked) {
                        // 锁定态只留无材质一项，其余档位点不到
                        listOf(
                            DropdownItem(
                                text = AppMaterialSettings.labelOf(AppMaterialSettings.NONE),
                                selected = effectiveMaterialLevel == AppMaterialSettings.NONE,
                                onClick = { selectAppMaterial(AppMaterialSettings.NONE) },
                            )
                        )
                    } else {
                        // 与设置页同构：玻璃两档收进二级，平衡 / 无材质直接平铺
                        listOf(
                            DropdownItem(
                                text = PreferenceStr.glassTexture(),
                                summary = listOf(
                                    AppMaterialSettings.BEST,
                                    AppMaterialSettings.LIQUID,
                                ).firstOrNull { it == effectiveMaterialLevel }
                                    ?.let { AppMaterialSettings.labelOf(it) },
                                children = listOf(
                                    AppMaterialSettings.BEST,
                                    AppMaterialSettings.LIQUID,
                                ).map { value ->
                                    DropdownItem(
                                        text = AppMaterialSettings.labelOf(value),
                                        selected = effectiveMaterialLevel == value,
                                        onClick = { selectAppMaterial(value) },
                                    )
                                },
                            ),
                            DropdownItem(
                                text = AppMaterialSettings.labelOf(AppMaterialSettings.BALANCED),
                                selected = effectiveMaterialLevel == AppMaterialSettings.BALANCED,
                                onClick = { selectAppMaterial(AppMaterialSettings.BALANCED) },
                            ),
                            DropdownItem(
                                text = AppMaterialSettings.labelOf(AppMaterialSettings.NONE),
                                selected = effectiveMaterialLevel == AppMaterialSettings.NONE,
                                onClick = { selectAppMaterial(AppMaterialSettings.NONE) },
                            ),
                        )
                    }
                )
                OptionDropdownMenu(
                    title = PreferenceStr.appMaterialEffect(),
                    // summary 为空时自动显示当前选中档位；锁定态给出原因
                    summary = if (materialLocked) PreferenceStr.materialLockedSummary() else null,
                    entry = appMaterialEntry,
                    collapseOnSelection = true,
                    renderInRootScaffold = false,
                    liquidGlassBackdrop = backdrop,
                    dropdownColors = glassDropdownColors,
                )
            }
            OptionDropdownMenu(
                title = PreferenceStr.mainUiStyle(),
                summary = PreferenceStr.mainUiStyleSummary(),
                entry = DropdownEntry(
                    items = listOf(
                        DropdownItem(
                            text = PreferenceStr.mainUiStyleDefault(),
                            selected = state.mainUiStyle == "默认",
                            onClick = { state.selectMainUiStyle("默认") },
                        ),
                        DropdownItem(
                            text = PreferenceStr.mainUiStyleImmersive(),
                            selected = state.mainUiStyle == "沉浸",
                            onClick = { state.selectMainUiStyle("沉浸") },
                        ),
                    )
                ),
                collapseOnSelection = true,
                renderInRootScaffold = false,
                liquidGlassBackdrop = backdrop,
                dropdownColors = glassDropdownColors,
            )
            OptionDropdownMenu(
                title = PreferenceStr.defaultHomepage(),
                summary = PreferenceStr.defaultHomepageSummary(),
                entry = DropdownEntry(
                    items = listOf(
                        DropdownItem(
                            text = CommonStr.today(),
                            selected = state.defaultHomepage == HOMEPAGE_TODAY,
                            onClick = { state.selectDefaultHomepage(HOMEPAGE_TODAY) },
                        ),
                        DropdownItem(
                            text = PreferenceStr.schedule(),
                            selected = state.defaultHomepage == HOMEPAGE_SCHEDULE,
                            onClick = { state.selectDefaultHomepage(HOMEPAGE_SCHEDULE) },
                        ),
                    )
                ),
                collapseOnSelection = true,
                renderInRootScaffold = false,
                liquidGlassBackdrop = backdrop,
                dropdownColors = glassDropdownColors,
            )
            // 只有 Android 有系统返回手势的进度源，其它宿主拨了也没有动画
            if (isAndroidPlatform) {
                SwitchPreference(
                    title = PreferenceStr.predictiveBack(),
                    summary = PreferenceStr.predictiveBackSummary(),
                    checked = state.predictiveBackOn,
                    onCheckedChange = {
                        state.predictiveBackOn = it
                        PredictiveBackSettings.enabled = it
                        appPrefs.edit {
                            putBoolean(PredictiveBackSettings.KEY_PREDICTIVE_BACK_ANIMATION, it)
                        }
                    },
                )
            }
        }
    }
}

/** 顶栏：与设置语言页同一颗液态玻璃返回键，56dp 高、左侧 16dp。 */
@Composable
private fun OobeActionBar(
    showBack: Boolean,
    backdrop: GlassBackdrop,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBack) {
            // 引导阶段固定浅色，跟语言页返回键保持一致
            CompositionLocalProvider(LocalForcedDarkTheme provides false) {
                AppNexioTheme(colors = rememberAppThemeColors(isDark = false, monetEnabled = false)) {
                    IconButton(
                        onClick = onBack,
                        backdrop = backdrop,
                        icon = NexioIcons.ChevronBackward,
                        contentDescription = OnboardingStr.back(),
                        iconSize = 24.dp,
                        iconOffset = DpOffset(x = (-2).dp, y = 0.dp),
                        iconTint = Color(0xE6000000),
                        performHapticFeedback = false,
                    )
                }
            }
        }
    }
}

/** 底部按钮：复用应用的玻璃文字按钮，左右 28dp（与设置语言页一致）、距底 38dp。 */
@Composable
private fun OobePrimaryButton(
    text: String,
    backdrop: GlassBackdrop,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    fillColor: Color? = null,
    textColor: Color? = null,
    onClick: () -> Unit,
) {
    TextButton(
        text = text,
        enabled = enabled,
        backdrop = backdrop,
        primary = primary,
        fillColor = fillColor,
        textColor = textColor,
        minHeight = 50.dp,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = oobeHorizontalPadding(28.dp))
            .padding(bottom = 38.dp),
    )
}

/** 普通页骨架：62dp 留白 → 70dp 插图 → 标题块 → 内容区。 */
@Composable
private fun StandardPage(
    step: OobeStep,
    playLottie: Boolean,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 与设置语言页对齐的起点留白；此 Column 在 safeDrawing 内，状态栏与顶栏高度已扣除，故为 62dp。
        Spacer(Modifier.height(62.dp))
        // 固定占位：Lottie 异步解析，解析完前什么都不画；让它自己撑开会让整页跳一下
        Box(Modifier.size(70.dp)) {
            if (step.asset.isNotEmpty()) {
                // 页面露脸前不开播：形变浮层组合更早，从首帧播会在展开结束时停在末帧（常为空）。
                HyperLottie(
                    asset = step.asset,
                    modifier = Modifier.fillMaxSize(),
                    active = playLottie,
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp)
                .padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (step.kind == OobeKind.Language) {
                CyclingHeading(step)
            } else {
                Text(
                    text = step.title(),
                    fontSize = 32.sp,
                    lineHeight = 42.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.SansSerif,
                    textAlign = TextAlign.Center,
                    color = Color(0xE6000000),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = step.desc(),
                    modifier = Modifier.padding(horizontal = 16.dp),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                    color = SummaryColor,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                // 各页卡片左右 28dp 起，宽屏按 OOBE 同一口径渐进加大
                .padding(horizontal = oobeHorizontalPadding(28.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(20.dp))
            content()
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * 语言页标题：中英文轮播。
 *
 * 先淡出、隐藏后再换语言、再淡入，两行不重叠。这里不走 [L10n.invoke]（那只按当前
 * 应用语言取一条），而是用 raw() 取原文，同一屏就能先显示中文再切到英文。
 */
@Composable
private fun CyclingHeading(step: OobeStep) {
    var showZh by remember { mutableStateOf(true) }
    var visible by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(HEADING_HOLD_MILLIS.toLong().milliseconds)
            visible = false
            delay(HEADING_FADE_OUT_MILLIS.toLong().milliseconds)
            showZh = !showZh
            visible = true
            delay(HEADING_FADE_IN_MILLIS.toLong().milliseconds)
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(
            if (visible) HEADING_FADE_IN_MILLIS else HEADING_FADE_OUT_MILLIS,
        ),
        label = "oobeLanguageHeading",
    )
    // 中英两行宽度不同：撑满宽度并居中，切换时锚点在中心
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { this.alpha = alpha },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = step.title.raw(showZh),
            fontSize = 32.sp,
            lineHeight = 42.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            color = TitleColor,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = step.desc.raw(showZh),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            color = SummaryColor,
        )
    }
}

/** 语言标题轮播：每段停留时长与淡出/淡入时长（毫秒）。 */
private const val HEADING_HOLD_MILLIS = 3200
private const val HEADING_FADE_OUT_MILLIS = 240
private const val HEADING_FADE_IN_MILLIS = 420

/** 最小 60dp 的卡片行：17sp 文案 + 可选副标题 + 右侧控件。 */
@Composable
private fun OobeRow(
    label: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, fontSize = 17.sp, color = TitleColor)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(text = subtitle, fontSize = 14.sp, color = SummaryColor)
            }
        }
        trailing?.invoke()
    }
}

@Composable
private fun LanguageCard(
    hidden: LanguagePref?,
    onSelect: (LanguagePref) -> Unit,
    onBounds: (LanguagePref, Rect) -> Unit,
) {
    // 每种语言一张独立卡片，语言页没有选中态
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LanguageCardItem(LanguagePref.ZH, OnboardingStr.chinese, hidden, onSelect, onBounds)
        LanguageCardItem(LanguagePref.ZH_TW, OnboardingStr.chineseTraditionalTw, hidden, onSelect, onBounds)
        LanguageCardItem(LanguagePref.ZH_HK, OnboardingStr.chineseTraditionalHk, hidden, onSelect, onBounds)
        LanguageCardItem(LanguagePref.JA, OnboardingStr.japanese, hidden, onSelect, onBounds)
        LanguageCardItem(LanguagePref.EN, OnboardingStr.english, hidden, onSelect, onBounds)
    }
}

@Composable
private fun LanguageCardItem(
    pref: LanguagePref,
    label: L10n,
    hidden: LanguagePref?,
    onSelect: (LanguagePref) -> Unit,
    onBounds: (LanguagePref, Rect) -> Unit,
) {
    Card(
        modifier = Modifier
            // 翻转层要按这张卡的真实矩形起翻
            .onGloballyPositioned { onBounds(pref, it.boundsInRoot()) }
            // 正在翻出去的那张由翻转层重画，原位留白，免得同时看到两张
            .graphicsLayer { alpha = if (hidden == pref) 0f else 1f },
    ) {
        OobeRow(label = label(), onClick = { onSelect(pref) }, trailing = {})
    }
}

/** 写入语言设置：全局语言 + 持久化一次完成。 */
internal fun selectLanguage(pref: LanguagePref) {
    AppLanguage.set(pref)
    LanguageStore.save(pref)
}

@Composable
private fun TermsCard(onOpenPrivacyPolicy: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        OobeRow(
            label = MiscStr.privacyPolicyLink(),
            onClick = onOpenPrivacyPolicy,
            trailing = {
                Icon(
                    imageVector = NexioIcons.ChevronForward,
                    contentDescription = null,
                    tint = Color(0x33000000),
                    modifier = Modifier.size(20.dp),
                )
            },
        )
    }
}

/** 协议页底部的同意行：复选框 + 文案整体居中，贴在「继续」按钮上方。 */
@Composable
private fun TermsAgreeRow(
    agreed: Boolean,
    onAgreedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = oobeHorizontalPadding(18.dp)),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            state = if (agreed) ToggleableState.On else ToggleableState.Off,
            onClick = { onAgreedChange(!agreed) },
            colors = CheckboxDefaults.colors(
                uncheckedBackgroundColor = Color(0xFFF2F2F2),
                uncheckedForegroundColor = SummaryColor,
            ),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = OnboardingStr.agreeTerms(),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = TitleColor,
        )
    }
}

@Composable
private fun ToggleCard(label: L10n, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        OobeRow(
            label = label(),
            trailing = { Switch(checked = checked, onCheckedChange = onCheckedChange) },
        )
    }
}

/** Lottie JSON 文本缓存：切页回来不重复读资源。 */
private object LottieJson {

    private val cache = mutableMapOf<String, String>()

    suspend fun load(asset: String): String {
        cache[asset]?.let { return it }
        val text = Res.readBytes("files/lottie/$asset.json").decodeToString()
        cache[asset] = text
        return text
    }
}

/**
 * 原样播放 APK 里的 Lottie 素材，只播一次并停在末帧。
 * @param active 页面露脸前保持 false，避免组合时即播完、露出时只剩静止末帧；翻回 true 会重播。
 */
@Composable
internal fun HyperLottie(
    asset: String,
    modifier: Modifier = Modifier,
    active: Boolean = true,
) {
    val json by produceState<String?>(initialValue = null, asset) {
        value = runCatching { LottieJson.load(asset) }.getOrNull()
    }
    val text = json ?: return

    val composition by rememberLottieComposition(LottieCompositionSpec.JsonString(text))
    val painter = rememberLottiePainter(
        composition = composition,
        isPlaying = active,
        // 返回再进来要重播，不能接着上次停下的末帧
        restartOnPlay = true,
        iterations = 1,
        useCompositionFrameRate = true,
        // 动画里的图层会画到合成边界之外，默认会被裁掉
        clipToCompositionBounds = false,
    )
    Lottie(
        painter = painter,
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Fit,
    )
}
