/** HyperOS 4 激活引导复刻 */
package com.haooz.chedule.ui.activities.oobe

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.haooz.chedule.i18n.AppLanguage
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.L10n
import com.haooz.chedule.i18n.LanguagePref
import com.haooz.chedule.i18n.OnboardingStr
import com.haooz.chedule.ui.components.text.miuix.Text
import com.haooz.chedule.ui.theme.AppNexioTheme
import com.haooz.chedule.ui.theme.rememberAppThemeColors
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.chedule.ui.utils.TransitionLayerSnapshot
import com.haooz.chedule.ui.utils.screenHeightDp
import com.haooz.chedule.uishared.resources.Res
import com.haooz.chedule.uishared.resources.hyperos_check
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.ChevronBackward
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.motion.OobeQuartOutEasing
import com.haooz.nexioui.motion.OobeSinOutEasing
import com.haooz.nexioui.navigationback.NavigationBackHandlerFor
import com.haooz.nexioui.pressfeedback.SinkFeedback
import com.haooz.nexioui.text.NexioText
import com.haooz.nexioui.textbutton.TextButton
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.platform.isRenderEffectSupported
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

// ===== 反编译常量 =====
/** morph_button_height：圆形按钮 96dp。 */
private val ButtonSize = 96.dp

/** 圆形按钮中心距屏幕底部（数字键盘安全区内）。 */
private val ButtonCenterFromBottom = 148.dp

/** list_item_min_height / miuix_theme_radius_medium：语言卡片 60dp、圆角 20dp。 */
private val CardHeight = 60.dp
private val CardRadius = 20.dp

/** language_list_item_padding_horizontal：卡片左右内边距 18dp。 */
private val CardPaddingH = 18.dp

/** language_title_min_height_portrait：标题区 96dp。 */
private val TitleHeight = 96.dp

/** 顶部 actionbar（provision_action_bar_height）。 */
private val ActionBarHeight = 56.dp

/** 语言页顶部 Lottie 图标（provision_lottie_view_size / margin top / bottom）。 */
private val LottieSize = 70.dp
private val LottieMarginTop = 10.dp
private val LottieMarginBottom = 6.dp

/** 内容容器与标题区的间距（provision_container_margin_top_common）。 */
private val ContentMarginTop = 20.dp

/** 原版固定使用 provision_status_bar_height = 46dp（沉浸态也保留）。 */
private val StatusBarHeight = 46.dp

/** 列表左右外边距：provision_container_padding_horizontal_common(16dp) + miuix_theme_padding_horizontal_common(12dp)。 */
private val ListSidePadding = 28.dp

/** 卡片垂直间距。 */
private val CardGap = 8.dp

/** AnimationConfig.PATH_INTERPOLATOR = PathInterpolator(0.4, 0.8, 0.74, 1.0)。 */
private val MorphEasing = CubicBezierEasing(0.4f, 0.8f, 0.74f, 1f)

/** AnimationConfig.eION_PORTAL = PathInterpolator(0.32, 0.94, 0.6, 1.0) */
private val IonPortalEasing = CubicBezierEasing(0.32f, 0.94f, 0.6f, 1f)

/** 整条过渡时间线 1500ms：progress 的时钟跨度，各段动画按自身区间在其中取进度。 */
private const val TRANSITION_MILLIS = 1500

/** 返回欢迎页的倒放时长 520ms：比进入快一档，返回手感才不拖。 */
private const val BACK_MILLIS = 520f

/** 返回时钟起点 1000ms：跳过入场末尾的空转段，避免返回前半程整页静止。 */
private const val BACK_CLOCK_FROM = 1000f

/** 列表项入场的错峰上限：保证每一项最晚在 1030ms 内走完，滚到列表底部时不会还停在半透明。 */
private const val ROW_STAGGER_MAX = 700f

/** 返回时整页下滑的行程（占屏高比例） */
private const val EXIT_TRAVEL = 0.62f

/** MorphingButton 形变时长（按钮 → 首项槽位） */
private const val MORPH_MILLIS = 780f

/** 返回时玻璃按钮的落位行程 */
private val ButtonSettleDrop = 92.dp

/** 首项卡片形变曲线 */
private val CardMorphEasing = CubicBezierEasing(0.35f, 0.55f, 0.4f, 1f)

/** 语言页各动画的起点：与形变后段重叠，避免整页“慢半拍”。 */
private const val PAGE_START = 0f

/** 语言页标题区入场时长 780ms（原版 HEADER_ENTER_ANIM_MS）：整页自底部推上，过短会显得生硬。 */
private const val LIST_ENTER_MILLIS = 780f

/** 语言页整页淡入 430ms（原版 congrats_fade_in 583ms）。 */
private const val PAGE_FADE_MILLIS = 430f

/** Title 容器滑入曲线：原版 bezier(0.17, 0.89, 0.32, 1.0)。 */
private val ListSlideEasing = CubicBezierEasing(0.17f, 0.89f, 0.32f, 1f)

/** 入场 alpha：bezier(0, 0, 0.58, 1)。 */
private val EnterAlphaEasing = CubicBezierEasing(0f, 0f, 0.58f, 1f)

/** FolmeEase.quadOut：1-(1-t)^2（AdmissionAnimator 的波纹/光环）。 */
private val QuadOutEasing = Easing { t -> 1f - (1f - t) * (1f - t) }

/** FolmeEase.quartOut：1-(1-t)^4（原版 Next 按钮 417ms）。 */
private val QuartOutEasing = Easing { t ->
    val inv = 1f - t
    1f - inv * inv * inv * inv
}

/** 语言页列表项：显示名 + 应用语言偏好。ROM 原版有二十多种，这里只列应用实际支持的四项。 */
private data class HyperOSLanguage(val label: L10n, val pref: LanguagePref)

/** 语言列表（应用支持的语种，顺序与 ROM 一级列表一致）。 */
private val Languages = listOf(
    HyperOSLanguage(CommonStr.simplifiedChinese, LanguagePref.ZH),
    HyperOSLanguage(CommonStr.traditionalChineseTw, LanguagePref.ZH_TW),
    HyperOSLanguage(CommonStr.traditionalChineseHk, LanguagePref.ZH_HK),
    HyperOSLanguage(CommonStr.japanese, LanguagePref.JA),
    HyperOSLanguage(CommonStr.english, LanguagePref.EN),
)

/** miuix 主色 #3482FF。 */
private val Accent = Color(0xFF3482FF)

/**
 * 语言卡片的形变起点。
 * @param bounds 根坐标中的卡片矩形（形变起落点）
 * @param cornerRadius 实际圆角；起手帧须与之一致，否则出现方角
 * @param snapshot 内容快照（底色 + 文字 + 对勾），供形变开头顶替，避免首帧文字消失
 */
data class LanguageCardSource(
    val bounds: Rect,
    val cornerRadius: androidx.compose.ui.unit.Dp,
    val snapshot: TransitionLayerSnapshot?,
)

/**
 * 欢迎页 + 语言页（HyperOS 激活流）：圆形玻璃按钮形变长大成语言首项卡片，返回时原路收回。
 * @param onContinue 点「继续」时回传选中语言与卡片形变起点，宿主据此展开下一页
 * @param onImmersiveChange 进出本页时通知宿主切换沉浸模式
 */
@Composable
fun HyperOSActivationScreen(
    onContinue: (LanguagePref, LanguageCardSource) -> Unit,
    modifier: Modifier = Modifier,
    onImmersiveChange: (Boolean) -> Unit = {},
) {
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        onImmersiveChange(true)
        onDispose { onImmersiveChange(false) }
    }

    // LogoOverlayView.dpToRefUnitsY(-199dp)：以 2608 高为参考的像素偏移。
    val logoExitTarget = (-199f * 2608f) / screenHeightDp().toFloat()

    // ---- 1:1 还原 AdmissionAnimator.start() 的时间线 ----
    val backdrop = remember { HyperOSBackdropState() }
    LaunchedEffect(Unit) {
        // lightProgress：spring(0.9, 0.6)
        launch {
            // FolmeEase.spring(0.9, 0.6)：ω₀=2π/0.6 → stiffness=ω₀²
            animate(0f, 1f, animationSpec = spring(dampingRatio = 0.9f, stiffness = 109.6622f)) { value, _ ->
                backdrop.lightProgress = value
            }
        }
        // rippleMask：quadOut(1000/850)，两条均延后 120ms 起，让光场底色先亮一瞬。
        launch {
            kotlinx.coroutines.delay(120.milliseconds)
            animate(0f, 1f, animationSpec = tween(1000, easing = QuadOutEasing)) { value, _ ->
                backdrop.rippleProgress = value
            }
        }
        launch {
            kotlinx.coroutines.delay(120.milliseconds)
            animate(0f, 1f, animationSpec = tween(850, easing = QuadOutEasing)) { value, _ ->
                backdrop.rippleOpacity = value
            }
        }
        // rippleWave：quadOut(2000/1800) delay 150，目标 1.2 / 0.8
        launch {
            kotlinx.coroutines.delay(150.milliseconds)
            animate(0f, 1.2f, animationSpec = tween(2000, easing = QuadOutEasing)) { value, _ ->
                backdrop.waveProgress = value
            }
        }
        launch {
            kotlinx.coroutines.delay(150.milliseconds)
            animate(0f, 0.8f, animationSpec = tween(1800, easing = QuadOutEasing)) { value, _ ->
                backdrop.waveOpacity = value
            }
        }
        // 光环中心 0.4425 → 0.5：spring(0.9, 0.9) delay 300
        launch {
            kotlinx.coroutines.delay(300.milliseconds)
            // FolmeEase.spring(0.9, 0.9)：stiffness=(2π/0.9)²
            animate(0.4425f, 0.5f, animationSpec = spring(dampingRatio = 0.9f, stiffness = 48.7383f)) { value, _ ->
                backdrop.waveCenterY = value
            }
        }
        // 字标入场：spring(0.9, 0.9) delay 300，opacity 0→1 / scale 0.848→1 / Y 234→0
        launch {
            kotlinx.coroutines.delay(300.milliseconds)
            animate(0f, 1f, animationSpec = spring(dampingRatio = 0.9f, stiffness = 48.7383f)) { value, _ ->
                backdrop.logoOpacity = value
                backdrop.logoScale = 0.848f + (1f - 0.848f) * value
                backdrop.logoYRef = 234f * (1f - value)
            }
        }
    }
    // scheduleButtonEnter(700)：700ms 后 alpha 0→1、scale 0.8→1，spring(0.9, 0.78)
    val buttonEnter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(700.milliseconds)
        buttonEnter.animateTo(
            1f,
            spring(dampingRatio = 0.9f, stiffness = 64.888f),
        )
    }

    val progress = remember { Animatable(0f) }
    // 返回时钟 0→1：与入场 progress 分开一条，出场各段才能用适合自己的曲线
    val exitRt = remember { Animatable(0f) }
    var started by remember { mutableStateOf(false) }
    // 倒放回欢迎页中：期间屏蔽再次进入 / 重复返回
    var reversing by remember { mutableStateOf(false) }
    // 选中项：进页面时按当前语言（或系统语言）预选，返回再进入也保留上次的选择
    var selected by remember {
        mutableStateOf(
            Languages.firstOrNull { it.pref == AppLanguage.pref }
                ?: Languages.first { it.pref == AppLanguage.systemPref },
        )
    }
    // 点卡片即刻生效：全局语言一改，标题、列表项与后续设置页文案当场按新语言重组，
    // 不必等「继续」；同时落盘，退回欢迎页再进也还是这一项。
    val pickLanguage: (LanguagePref) -> Unit = { pref ->
        val lang = Languages.firstOrNull { it.pref == pref } ?: Languages.first()
        if (selected.pref != lang.pref) {
            selected = lang
            selectLanguage(lang.pref)
        }
    }
    // 每张卡的形变起点（矩形 / 圆角 / 内容快照）：点「继续」时用选中那张
    val cardSources = remember { mutableMapOf<LanguagePref, LanguageCardSource>() }
    // 列表状态提到外层：形变期间要按首项的实际位置交接，返回后再进入也要能复位到顶部
    val listState = rememberLazyListState()
    // 顶栏返回按钮（应用通用玻璃图标按钮）的采样源：只录背景两层，按钮本身不在层里
    val glassBackdrop = rememberLayerBackdrop()
    // 底部「继续」按钮的玻璃采样源：录底栏白底 + 渐隐，按钮本身在层外
    val continueBackdrop = rememberLayerBackdrop()

    val startTransition: () -> Unit = {
        if (!started && !progress.isRunning) {
            started = true
            scope.launch { listState.scrollToItem(0) }
            // 光场白化与背景淡出共用 bgOut（见下方 graphicsLayer），不在此单独启动，收尾才同步。
            val logoExitY = backdrop.logoYRef
            scope.launch {
                // 字标退场：opacity 280ms delay 83 / scale 330ms delay 233 / Y spring(0.9,0.8) delay 83
                launch {
                    kotlinx.coroutines.delay(83.milliseconds)
                    animate(backdrop.logoOpacity, 0f, animationSpec = tween(280, easing = IonPortalEasing)) { value, _ ->
                        backdrop.logoOpacity = value
                    }
                }
                launch {
                    kotlinx.coroutines.delay(233.milliseconds)
                    animate(backdrop.logoScale, 1.1f, animationSpec = tween(330, easing = IonPortalEasing)) { value, _ ->
                        backdrop.logoScale = value
                    }
                }
                launch {
                    kotlinx.coroutines.delay(83.milliseconds)
                    // FolmeEase.spring(0.9, 0.8)：stiffness=(2π/0.8)²
                    animate(logoExitY, logoExitTarget, animationSpec = spring(dampingRatio = 0.9f, stiffness = 61.6850f)) { value, _ ->
                        backdrop.logoYRef = value
                    }
                }
                // 字标模糊：0→80，delay 167 / 250ms
                launch {
                    kotlinx.coroutines.delay(167.milliseconds)
                    animate(0f, 80f, animationSpec = tween(250, easing = IonPortalEasing)) { value, _ ->
                        backdrop.logoBlur = value
                    }
                }
                progress.animateTo(1f, tween(TRANSITION_MILLIS, easing = LinearEasing))
            }
        }
    }

    /**
     * 返回欢迎页：另起 [exitRt] 按出场曲线收回，不倒放强 ease-out 的入场曲线（会先停再猛冲）。
     * 字标与光场同步补回，避免回到欢迎页时字标为空、光场停在 #F7F7F7。
     */
    fun backToWelcome() {
        if (!started || reversing) return
        reversing = true
        val logoY = backdrop.logoYRef
        scope.launch {
            // 字标延后 90ms 再露，让页面先退开，避免两层同时动
            launch {
                kotlinx.coroutines.delay(90.milliseconds)
                launch {
                    animate(backdrop.logoOpacity, 1f, animationSpec = tween(280, easing = IonPortalEasing)) { value, _ ->
                        backdrop.logoOpacity = value
                    }
                }
                launch {
                    animate(backdrop.logoScale, 1f, animationSpec = tween(330, easing = IonPortalEasing)) { value, _ ->
                        backdrop.logoScale = value
                    }
                }
                launch {
                    animate(logoY, 0f, animationSpec = spring(dampingRatio = 0.9f, stiffness = 61.6850f)) { value, _ ->
                        backdrop.logoYRef = value
                    }
                }
                launch {
                    animate(backdrop.logoBlur, 0f, animationSpec = tween(250, easing = IonPortalEasing)) { value, _ ->
                        backdrop.logoBlur = value
                    }
                }
            }
            // 光场白化的回退由 bgOut 驱动（绘制阶段写入），这里不再单独补一条补间
            // 欢迎页玻璃按钮的显隐跟着 progress 回来
            launch { progress.animateTo(0f, tween(BACK_MILLIS.toInt(), easing = LinearEasing)) }
            exitRt.animateTo(1f, tween(BACK_MILLIS.toInt(), easing = LinearEasing))
            // 收尾对齐：progress 与 exitRt 各自跑的时长一致，这里再压一次，避免差一帧
            progress.snapTo(0f)
            exitRt.snapTo(0f)
            started = false
            reversing = false
        }
    }

    // 系统返回：语言页倒放回欢迎页；欢迎页是根页，返回交还系统（退出应用）。
    NavigationBackHandlerFor(
        enabled = started,
        onBackCompleted = { backToWelcome() },
        onBackCancelled = {},
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFFFFFFF)),
    ) {
        val screenW = maxWidth
        val screenH = maxHeight
        // 卡片左右留白按屏宽渐进加大，与引导页其它元素同一口径
        val listSidePadding = oobeHorizontalPadding(ListSidePadding)
        val listWidth = screenW - listSidePadding * 2
        // 列表顶部 = statusBar(46) + actionbar(56) + lottie(10+70+6) + titleArea(96) + contentMarginTop(20)
        val headerTop = StatusBarHeight + ActionBarHeight +
            LottieMarginTop + LottieSize + LottieMarginBottom
        val listTop = headerTop + TitleHeight + ContentMarginTop
        val density = LocalDensity.current
        // 导航栏高度：底栏白底铺到屏幕最下沿，仅按钮让位；整组加 navigationBarsPadding 会露出渐变、显得不沉浸。
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        // ---- 时间线：一律「绘制阶段再读」 ----
        fun elapsedMsNow() = progress.value * TRANSITION_MILLIS
        // 返回时钟（0→1，对称曲线）：出场各段都按它算，不再拿入场的 elapsedMs 倒放。
        fun exitTNow() = if (reversing) FastOutSlowInEasing.transform(exitRt.value) else 0f
        // 背景交接：下层为引导页渐变底（OobeBackgroundBrush），上层为欢迎页光场；
        // 光场按整条过渡（1500ms）淡出，不走自身 3s 调色收束（慢一倍多，显得拖沓）。
        fun bgOutNow() = if (reversing) 1f - exitTNow() else (elapsedMsNow() / TRANSITION_MILLIS).coerceIn(0f, 1f)
        fun pageMsNow() = if (reversing) BACK_CLOCK_FROM * (1f - exitTNow()) else elapsedMsNow()
        fun entryMsNow() = if (reversing) TRANSITION_MILLIS.toFloat() else elapsedMsNow()
        fun cardMorphNow() = if (reversing) {
            1f - exitTNow()
        } else {
            CardMorphEasing.transform((elapsedMsNow() / MORPH_MILLIS).coerceIn(0f, 1f))
        }
        fun pageTNow() = IonPortalEasing.transform((pageMsNow() / PAGE_FADE_MILLIS).coerceIn(0f, 1f))
        fun nextTNow() = QuartOutEasing.transform(((elapsedMsNow() - (PAGE_START + 300f)) / 280f).coerceIn(0f, 1f))
        fun welcomeAlphaNow() = buttonEnter.value * (1f - easedRange(progress.value, 0f, 0.08f))
        // 返回最后一小段：首项白卡片渐变交回玻璃按钮，避免「白圆 → 玻璃」硬切
        fun buttonHandoffNow() = if (reversing) ((exitTNow() - 0.72f) / 0.28f).coerceIn(0f, 1f) else 0f
        fun buttonAlphaNow() = if (reversing) buttonHandoffNow() else welcomeAlphaNow()
        fun buttonDropPx(d: Density): Float = if (reversing) {
            -with(d) { ButtonSettleDrop.toPx() } * (1f - OobeSinOutEasing.transform(buttonHandoffNow()))
        } else {
            0f
        }
        fun actionBarAlphaNow() = if (reversing) {
            exitAlpha(exitTNow())
        } else {
            bezierSeg(pageMsNow(), PAGE_START + 100f, 200f, IonPortalEasing) * pageTNow()
        }
        // 底栏与按钮在返回时跟着整页走，不单独淡出（否则下半屏会先空一块）
        fun barAlphaNow() = if (reversing) exitAlpha(exitTNow()) else nextTNow() * pageTNow()

        // 结构性布尔：每帧重算的代价只是一次纯算术，只有真正翻转时才触发一次重组。
        val backdropActive by remember { derivedStateOf { bgOutNow() < 1f } }
        val actionBarShown by remember { derivedStateOf { actionBarAlphaNow() > 0.001f } }
        val welcomeButtonShown by remember {
            derivedStateOf { (!started || reversing) && buttonAlphaNow() > 0.01f }
        }
        // 首项卡片形变落定 = 交还给列表项的时刻；组合期与绘制期读的是同一个 State，切换同帧生效
        val cardSettled by remember { derivedStateOf { started && cardMorphNow() >= 1f } }
        val barShown by remember { derivedStateOf { started && (reversing || nextTNow() > 0.001f) } }
        val nextEnabled by remember { derivedStateOf { nextTNow() >= 1f && !reversing } }

        Box(
            modifier = Modifier
                .fillMaxSize()
                // 返回键采样层只录背景两层。光场淡出未结束前逐帧重录，淡出后画面静止不再录。
                .layerBackdrop(
                    glassBackdrop,
                    recordKey = started,
                    mustRecord = { started && bgOutNow() < 1f },
                ),
        ) {
            // 静态渐变底：一直垫在最下面，光场淡完就是它
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(OobeBackgroundBrush),
            )
            HyperOSWelcomeBackdrop(
                state = backdrop,
                modifier = Modifier
                    .fillMaxSize()
                    // 光场白化 / 淡出 / 按钮阴影都挂在绘制阶段写：不再用 SideEffect，
                    // 否则为了同步这几个值就得让整页每帧重组一次。
                    .graphicsLayer {
                        val out = bgOutNow()
                        backdrop.settingProgress = out
                        backdrop.buttonShadowAlpha = buttonAlphaNow()
                        backdrop.buttonCenterY = (screenH - ButtonCenterFromBottom).toPx() + buttonDropPx(this)
                        alpha = 1f - out
                    },
                // 淡出到全透明后光场不可见，停逐帧重绘；返回时 bgOut 回落自动恢复。
                active = backdropActive,
            )
        }

        // 按钮阴影的几何中心跟随欢迎页玻璃按钮（圆心距底 ButtonCenterFromBottom、直径 ButtonSize）。
        // 圆心 Y 随返回落位逐帧变，改由光场那一层的 graphicsLayer 写（见上），这里只固定不变量。
        LaunchedEffect(screenW, screenH) {
            val px = with(density) { ButtonSize.toPx() }
            backdrop.buttonCenterX = with(density) { screenW.toPx() } / 2f
            backdrop.buttonHalf = px / 2f
            backdrop.buttonRadius = px / 2f
        }

        val headerAnim: androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit = {
            if (reversing) {
                // 出场：标题与图标跟着整页往下滑走，一条对称曲线，起步就有动作、落地不硬切
                translationY = exitTNow() * screenH.toPx() * EXIT_TRAVEL
                alpha = exitAlpha(exitTNow())
            } else {
                val slide = bezierSeg(pageMsNow(), PAGE_START, LIST_ENTER_MILLIS, ListSlideEasing)
                translationY = (1f - slide) * screenH.toPx()
                alpha = bezierSeg(pageMsNow(), PAGE_START + 40f, 200f, EnterAlphaEasing) * pageTNow()
            }
        }

        // 标题上方 Lottie（assets/language.json，70dp，播放一次）：组合从欢迎页起常驻，
        // 须按前台状态开播，否则欢迎页阶段就播完，滑入时只剩末帧。
        HyperLottie(
            asset = "language",
            // active = started && !reversing：仅首次进语言页播；进出设置页不重播，退回欢迎页再进才重播。
            active = started && !reversing,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = StatusBarHeight + ActionBarHeight + LottieMarginTop)
                .size(LottieSize)
                .zIndex(2f)
                .graphicsLayer(headerAnim),
        )

        // 标题：96dp 定高带内上下居中 + 左右居中。换语言时新旧两条都锁在同一中线上缩放淡变，
        // 不用通用 TextMotionBox —— 它按「贴顶」落字（多行正文首行不动），标题行数一变就会往上跳。
        LanguageTitleText(
            text = OnboardingStr.languageTitle(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = headerTop, start = 12.dp, end = 12.dp)
                .fillMaxWidth()
                .height(TitleHeight)
                .zIndex(2f)
                .graphicsLayer(headerAnim),
        )

        if (actionBarShown) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = StatusBarHeight)
                    .fillMaxWidth()
                    .height(ActionBarHeight)
                    .zIndex(3f)
                    .graphicsLayer { alpha = actionBarAlphaNow() },
            ) {
                // 引导页固定浅色：深色偏好下也给浅色玻璃，否则浅蓝底上是个黑圆
                CompositionLocalProvider(LocalForcedDarkTheme provides false) {
                    AppNexioTheme(colors = rememberAppThemeColors(isDark = false, monetEnabled = false)) {
                        IconButton(
                            onClick = { backToWelcome() },
                            backdrop = glassBackdrop,
                            icon = NexioIcons.ChevronBackward,
                            contentDescription = OnboardingStr.back(),
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 16.dp),
                            iconSize = 24.dp,
                            iconOffset = DpOffset(x = (-2).dp, y = 0.dp),
                            iconTint = Color(0xE6000000),
                            performHapticFeedback = false,
                        )
                    }
                }
            }
        }

        // 语言列表（AnimatedLanguageRecyclerView：首项从按钮位置交接，其余项从底部依次上浮）
        if (started) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = listTop)
                    // 入场整页淡入；返回时跟标题一起整块下滑出屏（同一套出场变换，动起来才是一页）
                    .graphicsLayer {
                        alpha = if (reversing) exitAlpha(exitTNow()) else pageTNow()
                        translationY = if (reversing) exitTNow() * screenH.toPx() * EXIT_TRAVEL else 0f
                    },
                // 底部留白跟着导航栏一起加：白底铺到了屏幕下沿，最后一张卡不能被压在底栏下面
                contentPadding = PaddingValues(
                    start = listSidePadding,
                    end = listSidePadding,
                    bottom = 140.dp + navBottom,
                ),
            ) {
                itemsIndexed(Languages) { index, language ->
                    if (index == 0) {
                        LanguageRow(
                            text = language.label(),
                            selected = selected.pref == language.pref,
                            onClick = { pickLanguage(language.pref) },
                            onSource = { cardSources[language.pref] = it },
                            modifier = Modifier
                                .padding(bottom = CardGap)
                                .graphicsLayer { alpha = if (cardSettled) 1f else 0f },
                        )
                        return@itemsIndexed
                    }
                    // 错峰入场；末几项压到上限，保证整条时间线内都能走完（否则滚到底时还是透明的）
                    val startMs = PAGE_START + (((index - 1) * 83 + 83).toFloat()).coerceAtMost(ROW_STAGGER_MAX)
                    LanguageRow(
                        text = language.label(),
                        selected = selected.pref == language.pref,
                        onClick = { pickLanguage(language.pref) },
                        onSource = { cardSources[language.pref] = it },
                        modifier = Modifier
                            .padding(bottom = CardGap)
                            .graphicsLayer {
                                val ms = entryMsNow()
                                // 非首项初始带 80px 模糊，200ms 内清除（eION_PORTAL）
                                val blurPx = 80f * (1f - bezierSeg(ms, startMs, 200f, IonPortalEasing))
                                renderEffect = if (blurPx > 0.5f) {
                                    BlurEffect(null, blurPx, blurPx, TileMode.Clamp)
                                } else {
                                    null
                                }
                                alpha = bezierSeg(ms, startMs, 300f, IonPortalEasing)
                                // 缩放 0.6→1，330ms，PTY_ID(0.4,0.8,0.74,1)
                                val rowScale = 0.6f + 0.4f * bezierSeg(ms, startMs, 330f, MorphEasing)
                                scaleX = rowScale
                                scaleY = rowScale
                                val moveT = springStep(ms - startMs - 83f, 0.9f, 0.8f)
                                val rowTop = (listTop + CardHeight + (CardHeight + CardGap) * (index - 1)).toPx()
                                val entryTop = (screenH - 168.8.dp).toPx()
                                translationY = (entryTop - rowTop) * (1f - moveT)
                            },
                    )
                }
            }
        }

        // 欢迎页圆形玻璃按钮：优先用平台原生玻璃材质（与 ROM 同一条 setMi* 管线），失败才回退 Compose 近似
        if (welcomeButtonShown) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = (ButtonCenterFromBottom - ButtonSize / 2))
                    .size(ButtonSize)
                    // 返回落位：自上方一点点滑下（跟随语言页下滑方向），与首项卡片缩回按钮同段收住
                    .graphicsLayer { translationY = buttonDropPx(this) }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = startTransition,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                WelcomeButtonContent(
                    alpha = { buttonAlphaNow() },
                    scale = { 0.8f + 0.2f * buttonEnter.value },
                    onClick = startTransition,
                )
            }
        }

        if (started && !cardSettled) {
            CardMorphOverlay(
                cardMorph = { cardMorphNow() },
                elapsedMs = { elapsedMsNow() },
                pageT = { pageTNow() },
                buttonHandoff = { buttonHandoffNow() },
                reversing = reversing,
                screenH = screenH,
                listTop = listTop,
                listWidth = listWidth,
                listState = listState,
                selectedPref = selected.pref,
                onSelect = { pickLanguage(Languages.first().pref) },
            )
        }

        // GroupButtonsPanel 底板：底部不透明白 + 上方 24dp 渐隐（provision_group_buttons_fade_height）
        // 白底一直铺到屏幕最下沿（含导航栏那一条），按钮与渐变再按导航栏高度让位
        if (barShown) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(88.dp + navBottom)
                    .graphicsLayer {
                        alpha = barAlphaNow()
                        translationY = if (reversing) exitTNow() * screenH.toPx() * EXIT_TRAVEL else 0f
                    }
                    // 录制内容只有纯白底、不随动画变化，recordKey 变化时录一次即可，无需逐帧重录。
                    .layerBackdrop(continueBackdrop, recordKey = started)
                    .background(Color.White),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 88.dp)
                    .fillMaxWidth()
                    .height(24.dp)
                    .graphicsLayer {
                        alpha = barAlphaNow()
                        translationY = if (reversing) exitTNow() * screenH.toPx() * EXIT_TRAVEL else 0f
                    }
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0f), Color.White))),
            )
        }

        if (barShown) {
            // 液态玻璃文字按钮：与设置页「继续」同一种控件，采样底栏那一层；
            // 引导阶段固定浅色，避免深色偏好下玻璃按钮变黑。
            CompositionLocalProvider(LocalForcedDarkTheme provides false) {
                AppNexioTheme(colors = rememberAppThemeColors(isDark = false, monetEnabled = false)) {
                    TextButton(
                        text = OnboardingStr.next(),
                        backdrop = continueBackdrop,
                        enabled = nextEnabled,
                        minHeight = 50.dp,
                        onClick = {
                            // 选中卡片的真实矩形与内容快照：形变起点就是它，没有就退回首项槽位
                            val source = cardSources[selected.pref] ?: LanguageCardSource(
                                bounds = with(density) {
                                    Rect(
                                        left = listSidePadding.toPx(),
                                        top = listTop.toPx(),
                                        right = (screenW - listSidePadding).toPx(),
                                        bottom = (listTop + CardHeight).toPx(),
                                    )
                                },
                                cornerRadius = CardRadius,
                                snapshot = null,
                            )
                            onContinue(selected.pref, source)
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 38.dp)
                            .width(listWidth)
                            .graphicsLayer {
                                alpha = barAlphaNow()
                                translationY = if (reversing) {
                                    exitTNow() * screenH.toPx() * EXIT_TRAVEL
                                } else {
                                    0f
                                }
                            },
                    )
                }
            }
        }
    }
}

/** 欢迎页玻璃按钮本体 */
@Composable
private fun WelcomeButtonContent(
    alpha: () -> Float,
    scale: () -> Float,
    onClick: () -> Unit,
) {
    val a = alpha()
    val s = scale()
    val glassActive = HyperOSPlatformGlassButton(
        modifier = Modifier.fillMaxSize(),
        alpha = a,
        scale = s,
        onClick = onClick,
    )
    if (!glassActive) {
        androidx.compose.foundation.Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // 显式写 this.alpha：参数名 alpha 会遮住 GraphicsLayerScope.alpha
                    this.alpha = a
                    scaleX = s
                    scaleY = s
                },
        ) {
            val r = size.minDimension / 2f
            drawCircle(Color(0x66FFFFFF), radius = r)
            val dirX = 0.5f * 0.866f
            val dirY = 0.5f * 0.866f
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.2f), Color.White),
                    start = androidx.compose.ui.geometry.Offset(
                        center.x - size.minDimension * dirX,
                        center.y - size.minDimension * dirY,
                    ),
                    end = androidx.compose.ui.geometry.Offset(
                        center.x + size.minDimension * dirX,
                        center.y + size.minDimension * dirY,
                    ),
                ),
                radius = r - 0.35.dp.toPx(),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.7.dp.toPx()),
            )
            // 箭头：MorphingButton.drawArrow
            val shaft = 38.dp.toPx()
            val head = 18.dp.toPx()
            val dx = head * kotlin.math.cos(kotlin.math.PI / 4).toFloat()
            val dy = head * kotlin.math.sin(kotlin.math.PI / 4).toFloat()
            val tipX = center.x + shaft / 2f
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(center.x - shaft / 2f, center.y)
                lineTo(tipX, center.y)
                moveTo(tipX, center.y)
                lineTo(tipX - dx, center.y - dy)
                moveTo(tipX, center.y)
                lineTo(tipX - dx, center.y + dy)
            }
            drawPath(
                path = path,
                color = Color(0xFF6B5A42),
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 3.dp.toPx(),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    join = androidx.compose.ui.graphics.StrokeJoin.Round,
                ),
            )
        }
    }
}

/**
 * 首项卡片的形变层：欢迎页玻璃按钮的位置/尺寸/圆角 → 语言列表首项槽位
 * @param cardMorph 形变进度 0→1（返回时 1→0）
 * @param buttonHandoff 返回收尾与玻璃按钮的交叉淡出进度
 */
@Composable
private fun BoxScope.CardMorphOverlay(
    cardMorph: () -> Float,
    elapsedMs: () -> Float,
    pageT: () -> Float,
    buttonHandoff: () -> Float,
    reversing: Boolean,
    screenH: Dp,
    listTop: Dp,
    listWidth: Dp,
    listState: LazyListState,
    selectedPref: LanguagePref,
    onSelect: () -> Unit,
) {
    val m = cardMorph()
    val arrowT = if (reversing) {
        // 收回按钮的过程中把箭头带出来：落到圆按钮时正好是完整箭头
        (1f - m / 0.28f).coerceIn(0f, 1f)
    } else {
        1f - IonPortalEasing.transform((elapsedMs() / 167f).coerceIn(0f, 1f))
    }
    val w = ButtonSize + (listWidth - ButtonSize) * m
    val h = ButtonSize + (CardHeight - ButtonSize) * m
    val r = ButtonSize / 2 + (CardRadius - ButtonSize / 2) * m
    val contentAlpha = ((m - 0.8f) / 0.2f).coerceIn(0f, 1f) * pageT()

    // 形变卡片的中心 Y（px）：以列表首项的实际位置为终点，形变期间列表被滚动也不会脱节
    fun centerY(d: Density, scrollPx: Float): Float = with(d) {
        val startPx = (screenH - ButtonCenterFromBottom).toPx()
        val slotPx = (listTop + CardHeight / 2).toPx() - scrollPx
        startPx + (slotPx - startPx) * m
    }
    fun listScrollPx(d: Density): Float =
        listState.firstVisibleItemIndex * with(d) { (CardHeight + CardGap).toPx() } +
            listState.firstVisibleItemScrollOffset

    LanguageRow(
        text = Languages.first().label(),
        selected = selectedPref == Languages.first().pref,
        onClick = onSelect,
        width = w,
        height = h,
        cornerRadius = r,
        contentAlpha = contentAlpha,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .offset {
                IntOffset(0, (centerY(this, listScrollPx(this)) - h.toPx() / 2).roundToInt())
            }
            // 返回收尾时与玻璃按钮交叉淡出
            .graphicsLayer { alpha = 1f - buttonHandoff() }
            .zIndex(1.5f),
    )
    // 箭头在前 167ms 淡出（返回时随卡片一起收回按钮）
    if (arrowT > 0.01f) {
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset {
                    IntOffset(0, (centerY(this, listScrollPx(this)) - ButtonSize.toPx() / 2).roundToInt())
                }
                .graphicsLayer { alpha = 1f - buttonHandoff() }
                .size(ButtonSize)
                .zIndex(1.6f),
        ) {
            val shaft = 38.dp.toPx()
            val head = 18.dp.toPx()
            val dx = head * kotlin.math.cos(kotlin.math.PI / 4).toFloat()
            val dy = head * kotlin.math.sin(kotlin.math.PI / 4).toFloat()
            val tipX = center.x + shaft / 2f
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(center.x - shaft / 2f, center.y)
                lineTo(tipX, center.y)
                moveTo(tipX, center.y)
                lineTo(tipX - dx, center.y - dy)
                moveTo(tipX, center.y)
                lineTo(tipX - dx, center.y + dy)
            }
            drawPath(
                path = path,
                color = Color(0xFF6B5A42).copy(alpha = arrowT),
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 3.dp.toPx(),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    join = androidx.compose.ui.graphics.StrokeJoin.Round,
                ),
            )
        }
    }
}

/** 标题换字时长（ms） */
private const val TITLE_MOTION_MILLIS = 280
/** 标题换字的缩放幅度 */
private const val TITLE_MOTION_SCALE = 0.05f
/** 标题换字的模糊峰值（dp） */
private val TITLE_MOTION_BLUR = 8.dp

/** 语言页标题 */
@Composable
private fun LanguageTitleText(text: String, modifier: Modifier = Modifier) {
    var shown by remember { mutableStateOf(text) }
    var outgoing by remember { mutableStateOf<String?>(null) }
    val progress = remember { Animatable(1f) }
    val blurSupported = remember { isRenderEffectSupported() }
    LaunchedEffect(text) {
        if (text == shown) return@LaunchedEffect
        // 连点换语言：接着当前进度走而不是从 0 重来，正在淡入的那条不会闪一下
        if (progress.value >= 1f) progress.snapTo(0f)
        outgoing = shown
        shown = text
        progress.animateTo(1f, tween(TITLE_MOTION_MILLIS, easing = FastOutSlowInEasing))
        outgoing = null
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        outgoing?.let { old ->
            LanguageTitleLayer(
                text = old,
                modifier = Modifier.graphicsLayer {
                    val p = progress.value
                    alpha = 1f - p
                    val s = 1f - TITLE_MOTION_SCALE * p
                    scaleX = s
                    scaleY = s
                    val blurPx = TITLE_MOTION_BLUR.toPx() * p
                    renderEffect = if (blurSupported && blurPx > 0.01f) {
                        BlurEffect(null, blurPx, blurPx, TileMode.Decal)
                    } else {
                        null
                    }
                },
            )
        }
        LanguageTitleLayer(
            text = shown,
            modifier = Modifier.graphicsLayer {
                val p = progress.value
                alpha = p
                val s = 1f - TITLE_MOTION_SCALE * (1f - p)
                scaleX = s
                scaleY = s
                val blurPx = TITLE_MOTION_BLUR.toPx() * (1f - p)
                renderEffect = if (blurSupported && blurPx > 0.01f) {
                    BlurEffect(null, blurPx, blurPx, TileMode.Decal)
                } else {
                    null
                }
            },
        )
    }
}

/** 标题的一层文字：铺满宽度、逐行居中，配合外层盒子的 Center 对齐即上下左右都居中。 */
@Composable
private fun LanguageTitleLayer(text: String, modifier: Modifier = Modifier) {
    NexioText(
        text = text,
        color = Color(0xE6000000),
        fontSize = 32.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.SansSerif,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}

/** 形变按钮 → 语言首项卡片后交给列表项。 */

@Composable
private fun LanguageRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    height: Dp? = null,
    cornerRadius: Dp? = null,
    contentAlpha: Float = 1f,
    /** 上报卡片的形变起点（根坐标矩形 + 实际圆角 + 内容快照）：宿主用它做「卡片 → 全屏」形变。 */
    onSource: ((LanguageCardSource) -> Unit)? = null,
) {
    // 优先使用 ROM 的真实卡片参数（底色/圆角/描边/字号），失败用给定默认值。
    val spec = rememberHyperOSCardSpec()
    val radius = cornerRadius ?: spec?.cornerRadius ?: CardRadius
    val shape = ContinuousRoundedRectangle(radius)
    // 卡片内容快照：整行离屏录一层，形变展开开头由它顶替；每次重组只重录一次。
    val cardLayer = rememberGraphicsLayer()
    val snapshot = remember(cardLayer) { TransitionLayerSnapshot(cardLayer) }
    val recordDirty = remember { booleanArrayOf(true) }
    SideEffect { recordDirty[0] = true }
    Row(
        modifier = modifier
            .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
            .height(height ?: spec?.height ?: CardHeight)
            // 紧跟尺寸之后：拿到的矩形就是卡片本身，不含外层 padding / 滚动位移
            .then(
                if (onSource != null) {
                    Modifier
                        .onGloballyPositioned {
                            onSource(
                                LanguageCardSource(
                                    bounds = it.boundsInRoot(),
                                    cornerRadius = radius,
                                    snapshot = snapshot,
                                ),
                            )
                        }
                        // 录在 clip / background 之外：快照里连底色和圆角一起带上，
                        // 放大到全屏时不会只剩一行悬空的文字
                        .drawWithContent {
                            if (recordDirty[0]) {
                                cardLayer.record { this@drawWithContent.drawContent() }
                                recordDirty[0] = false
                                drawLayer(cardLayer)
                            } else {
                                drawContent()
                            }
                        }
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(spec?.backgroundColor ?: Color.White)
            .then(
                if (spec != null && spec.strokeWidth.value > 0f && contentAlpha > 0.5f) {
                    Modifier.border(
                        width = spec.strokeWidth,
                        color = Color.White.copy(alpha = 0.5f),
                        shape = shape,
                    )
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = remember { SinkFeedback() },
                onClick = onClick,
            )
            .padding(horizontal = spec?.paddingH ?: CardPaddingH),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            color = (spec?.textColor ?: Color(0xFF1A1A1A)).copy(alpha = contentAlpha),
            fontSize = spec?.textSize ?: 17.sp,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Image(
                painter = painterResource(Res.drawable.hyperos_check),
                contentDescription = null,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { alpha = contentAlpha },
            )
        }
    }
}

/** 线性区间映射后套 OobeQuartOut。 */
private fun easedRange(value: Float, start: Float, end: Float): Float {
    val t = ((value - start) / (end - start)).coerceIn(0f, 1f)
    return OobeQuartOutEasing.transform(t)
}

/** 返回时整页透明度：随下滑收掉、落地前全透明；不倒放入场淡入曲线（否则到屏底才突然消失）。 */
private fun exitAlpha(t: Float): Float = (1f - t * 1.15f).coerceIn(0f, 1f)

/** 以毫秒为单位的区间取 easing。 */
private fun bezierSeg(
    elapsedMs: Float,
    startMs: Float,
    durationMs: Float,
    easing: androidx.compose.animation.core.Easing,
): Float {
    val t = ((elapsedMs - startMs) / durationMs).coerceIn(0f, 1f)
    return easing.transform(t)
}

/**
 * FolmeEase.spring(damping, response) 的阶跃响应（初速 0、mass=1）。
 * ω₀ = 2π / response，ζ = damping；与 Compose spring(stiffness=ω₀², dampingRatio=ζ) 同解。
 */
private fun springStep(elapsedMs: Float, damping: Float, response: Float): Float {
    if (elapsedMs <= 0f) return 0f
    val w0 = (2.0 * kotlin.math.PI / response).toFloat()
    val wd = w0 * kotlin.math.sqrt(1f - damping * damping)
    val t = elapsedMs / 1000f
    val decay = kotlin.math.exp(-damping * w0 * t)
    val value = 1f - decay * (
        kotlin.math.cos(wd * t) +
            (damping / kotlin.math.sqrt(1f - damping * damping)) * kotlin.math.sin(wd * t)
        )
    return value.coerceAtLeast(0f)
}