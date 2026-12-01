/** HyperOS 4 激活引导复刻（临时预览页）*/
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.haooz.chedule.i18n.AppLanguage
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.L10n
import com.haooz.chedule.i18n.LanguagePref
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
import com.haooz.nexioui.navigationback.NavigationBackHandlerFor
import com.haooz.nexioui.pressfeedback.SinkFeedback
import com.haooz.nexioui.textbutton.TextButton
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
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

/** AnimationConfig.eION_PORTAL = PathInterpolator(0.32, 0.94, 0.6, 1.0)。 */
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
            // 光场白化与背景淡出共用 bgOut（见下方 SideEffect），不在此单独启动，收尾才同步。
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
            // 光场白化的回退由 bgOut 驱动（SideEffect），这里不再单独补一条补间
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
        val listWidth = screenW - ListSidePadding * 2
        // 列表顶部 = statusBar(46) + actionbar(56) + lottie(10+70+6) + titleArea(96) + contentMarginTop(20)
        val headerTop = StatusBarHeight + ActionBarHeight +
            LottieMarginTop + LottieSize + LottieMarginBottom
        val listTop = headerTop + TitleHeight + ContentMarginTop
        val density = LocalDensity.current
        // 导航栏高度：底栏白底铺到屏幕最下沿，仅按钮让位；整组加 navigationBarsPadding 会露出渐变、显得不沉浸。
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        // 实时光场背景（IntelliLight + Mesh + Glow + PostProcess + 玻璃字标）——语言页上的淡出见下方 bgOut
        val elapsedMs = progress.value * TRANSITION_MILLIS

        // 返回时钟（0→1，对称曲线）：出场各段都按它算，不再拿入场的 elapsedMs 倒放。
        val exitT = if (reversing) FastOutSlowInEasing.transform(exitRt.value) else 0f

        // 背景交接：下层为引导页渐变底（OobeBackgroundBrush），上层为欢迎页光场；
        // 光场按整条过渡（1500ms）淡出，不走自身 3s 调色收束（慢一倍多，显得拖沓）。
        val bgOut = if (reversing) 1f - exitT else (elapsedMs / TRANSITION_MILLIS).coerceIn(0f, 1f)
        // 光场白化与淡出共用 bgOut：光场透明时正好白透露出渐变底，返回时同步退回原色。
        SideEffect { backdrop.settingProgress = bgOut }
        Box(
            modifier = Modifier
                .fillMaxSize()
                // 返回键采样层只录背景两层。光场淡出未结束前逐帧重录，淡出后画面静止不再录。
                .layerBackdrop(
                    glassBackdrop,
                    recordKey = started,
                    mustRecord = { started && bgOut < 1f },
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
                    .graphicsLayer { alpha = 1f - bgOut },
                // 淡出到全透明后光场不可见，停逐帧重绘；返回时 bgOut 回落自动恢复。
                active = bgOut < 1f,
            )
        }

        // 页面时间线：入场读 progress 毫秒数；返回从 BACK_CLOCK_FROM 收回 0，跳过入场尾部空转段。
        val pageMs = if (reversing) BACK_CLOCK_FROM * (1f - exitT) else elapsedMs
        // 单项入场用的时钟：返回时冻在「已完全入场」，不让各段倒着退回去（那会先挂住再猛冲）
        val entryMs = if (reversing) TRANSITION_MILLIS.toFloat() else elapsedMs

        // 形变进度（按钮 → 首项槽位）。落定后（morph == 1）首项交还给列表项：两者同位置同尺寸，硬切看不出。
        val morph = CardMorphEasing.transform((elapsedMs / MORPH_MILLIS).coerceIn(0f, 1f))
        // 首项卡片的形变进度：返回时用出场曲线直接收回按钮（起步就走，落到按钮时减速）
        val cardMorph = if (reversing) 1f - exitT else morph

        // 语言页整页淡入：alpha 0→1，430ms，eION_PORTAL（原版 583ms）。
        val pageT = IonPortalEasing.transform((pageMs / PAGE_FADE_MILLIS).coerceIn(0f, 1f))

        // 按钮阴影的几何中心跟随欢迎页玻璃按钮（圆心距底 ButtonCenterFromBottom、直径 ButtonSize）。
        // 透明度移到按钮 alpha 定义处统一计算：返回时不能再跟 progress 的末尾一段跳变。
        LaunchedEffect(screenW, screenH) {
            val px = with(density) { ButtonSize.toPx() }
            backdrop.buttonCenterX = with(density) { screenW.toPx() } / 2f
            backdrop.buttonCenterY = with(density) { screenH.toPx() } - with(density) { ButtonCenterFromBottom.toPx() }
            backdrop.buttonHalf = px / 2f
            backdrop.buttonRadius = px / 2f
        }

        // 语言页头部（movable_container 自底部滑入）：statusBar 46 + actionbar 56 + Lottie 86 + titleArea 96。
        // 标题居中、32sp、MiSans Medium、#E6000000（ProvisionPageTitleTextStyle）。
        val headerAnim: androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit = {
            if (reversing) {
                // 出场：标题与图标跟着整页往下滑走，一条对称曲线，起步就有动作、落地不硬切
                translationY = exitT * screenH.toPx() * EXIT_TRAVEL
                alpha = exitAlpha(exitT)
            } else {
                val slide = bezierSeg(pageMs, PAGE_START, LIST_ENTER_MILLIS, ListSlideEasing)
                translationY = (1f - slide) * screenH.toPx()
                alpha = bezierSeg(pageMs, PAGE_START + 40f, 200f, EnterAlphaEasing) * pageT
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

        Text(
            text = if (AppLanguage.isZh) "设置语言" else "Choose language",
            color = Color(0xE6000000),
            fontSize = 32.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.SansSerif,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = headerTop, start = 12.dp, end = 12.dp)
                .fillMaxWidth()
                .height(TitleHeight)
                .wrapContentHeight(Alignment.CenterVertically)
                .zIndex(2f)
                .graphicsLayer(headerAnim),
        )

        // 顶部 actionbar overlay：56dp，返回键换成应用通用的液体玻璃图标按钮。
        // 位置固定不动，只做淡入淡出：进场 200ms 淡入，返回时跟整页一起收掉。
        val actionBarAlpha = if (reversing) {
            exitAlpha(exitT)
        } else {
            bezierSeg(pageMs, PAGE_START + 100f, 200f, IonPortalEasing) * pageT
        }
        if (actionBarAlpha > 0.001f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = StatusBarHeight)
                    .fillMaxWidth()
                    .height(ActionBarHeight)
                    .zIndex(3f)
                    .graphicsLayer { alpha = actionBarAlpha },
            ) {
                // 引导页固定浅色：深色偏好下也给浅色玻璃，否则浅蓝底上是个黑圆
                CompositionLocalProvider(LocalForcedDarkTheme provides false) {
                    AppNexioTheme(colors = rememberAppThemeColors(isDark = false, monetEnabled = false)) {
                        IconButton(
                            onClick = { backToWelcome() },
                            backdrop = glassBackdrop,
                            icon = NexioIcons.ChevronBackward,
                            contentDescription = if (AppLanguage.isZh) "返回" else "Back",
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
                        alpha = if (reversing) exitAlpha(exitT) else pageT
                        translationY = if (reversing) exitT * screenH.toPx() * EXIT_TRAVEL else 0f
                    },
                // 底部留白跟着导航栏一起加：白底铺到了屏幕下沿，最后一张卡不能被压在底栏下面
                contentPadding = PaddingValues(
                    start = ListSidePadding,
                    end = ListSidePadding,
                    bottom = 140.dp + navBottom,
                ),
            ) {
                itemsIndexed(Languages) { index, language ->
                    if (index == 0) {
                        // 首项是真列表项（跟着列表滚动），只是形变落定前不画 —— 那段时间由形变卡片顶着。
                        // 间距与其余项一致，否则首项会贴着第二项。
                        LanguageRow(
                            text = language.label(),
                            selected = selected.pref == language.pref,
                            onClick = { selected = language },
                            onSource = { cardSources[language.pref] = it },
                            modifier = Modifier
                                .padding(bottom = CardGap)
                                .graphicsLayer { alpha = if (cardMorph >= 1f) 1f else 0f },
                        )
                        return@itemsIndexed
                    }
                    // 错峰入场；末几项压到上限，保证整条时间线内都能走完（否则滚到底时还是透明的）
                    val startMs = PAGE_START + (((index - 1) * 83 + 83).toFloat()).coerceAtMost(ROW_STAGGER_MAX)
                    // 非首项初始带 80px 模糊，200ms 内清除（eION_PORTAL）。
                    val blurPx = 80f * (1f - bezierSeg(entryMs, startMs, 200f, IonPortalEasing))
                    // 缩放 0.6→1，330ms，PTY_ID(0.4,0.8,0.74,1)
                    val scaleT = bezierSeg(entryMs, startMs, 330f, MorphEasing)
                    val rowScale = 0.6f + 0.4f * scaleT
                    val moveT = springStep(entryMs - startMs - 83f, 0.9f, 0.8f)
                    val rowTop = with(density) {
                        (listTop + CardHeight + (CardHeight + CardGap) * (index - 1)).toPx()
                    }
                    val entryTop = with(density) { (screenH - 168.8.dp).toPx() }
                    val rowTranslation = (entryTop - rowTop) * (1f - moveT)
                    val alphaT = bezierSeg(entryMs, startMs, 300f, IonPortalEasing)
                    val rowModifier = Modifier.padding(bottom = CardGap)
                    LanguageRow(
                        text = language.label(),
                        selected = selected.pref == language.pref,
                        onClick = { selected = language },
                        onSource = { cardSources[language.pref] = it },
                        modifier = rowModifier
                            .then(
                                if (blurPx > 0.5f) {
                                    Modifier.blur((blurPx / density.density).dp)
                                } else {
                                    Modifier
                                },
                            )
                            .graphicsLayer {
                                alpha = alphaT
                                scaleX = rowScale
                                scaleY = rowScale
                                translationY = rowTranslation
                            },
                    )
                }
            }
        }

        // 欢迎页圆形玻璃按钮：优先用平台原生玻璃材质（与 ROM 同一条 setMi* 管线），失败才回退 Compose 近似
        val welcomeAlpha = buttonEnter.value * (1f - easedRange(progress.value, 0f, 0.08f))
        // 返回最后一小段：首项白卡片渐变交回玻璃按钮，避免「白圆 → 玻璃」硬切
        val buttonHandoff = if (reversing) ((exitT - 0.72f) / 0.28f).coerceIn(0f, 1f) else 0f
        val buttonAlpha = if (reversing) buttonHandoff else welcomeAlpha
        // 阴影与玻璃按钮共用一条 alpha：进场随按钮淡出，返回时随按钮交接淡入。
        // 之前这里只跟 progress 的最后 8% 走，按钮还没露脸阴影就突然出现，落回首页会闪一下。
        SideEffect { backdrop.buttonShadowAlpha = buttonAlpha }
        if ((!started || reversing) && buttonAlpha > 0.01f) {
            val buttonScale = 0.8f + 0.2f * buttonEnter.value
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = (ButtonCenterFromBottom - ButtonSize / 2))
                    .size(ButtonSize)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = startTransition,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val glassActive = HyperOSPlatformGlassButton(
                    modifier = Modifier.fillMaxSize(),
                    alpha = buttonAlpha,
                    scale = buttonScale,
                    onClick = startTransition,
                )
                if (!glassActive) {
                    androidx.compose.foundation.Canvas(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = buttonAlpha
                                scaleX = buttonScale
                                scaleY = buttonScale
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
                        val dx = head * kotlin.math.cos(Math.toRadians(45.0)).toFloat()
                        val dy = head * kotlin.math.sin(Math.toRadians(45.0)).toFloat()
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
        }

        // 首项卡片：跟随完整形变（按钮位置/尺寸/圆角 → 首项槽位）。
        // morph 落定后撤掉：首项已经作为真列表项（index 0）由 LazyColumn 接管，跟着列表一起滚。
        if (started && cardMorph < 1f) {
            val arrowT = if (reversing) {
                // 收回按钮的过程中把箭头带出来：落到圆按钮时正好是完整箭头
                (1f - cardMorph / 0.28f).coerceIn(0f, 1f)
            } else {
                1f - IonPortalEasing.transform((elapsedMs / 167f).coerceIn(0f, 1f))
            }
            val w = ButtonSize + (listWidth - ButtonSize) * cardMorph
            val h = ButtonSize + (CardHeight - ButtonSize) * cardMorph
            val r = ButtonSize / 2 + (CardRadius - ButtonSize / 2) * cardMorph
            val contentAlpha = ((cardMorph - 0.8f) / 0.2f).coerceIn(0f, 1f) * pageT

            // 形变卡片的中心 Y（px）：以列表首项的实际位置为终点，形变期间列表被滚动也不会脱节
            fun centerY(d: androidx.compose.ui.unit.Density, scrollPx: Float): Float = with(d) {
                val startPx = (screenH - ButtonCenterFromBottom).toPx()
                val slotPx = (listTop + CardHeight / 2).toPx() - scrollPx
                startPx + (slotPx - startPx) * cardMorph
            }
            fun listScrollPx(d: androidx.compose.ui.unit.Density): Float =
                listState.firstVisibleItemIndex * with(d) { (CardHeight + CardGap).toPx() } +
                    listState.firstVisibleItemScrollOffset

            LanguageRow(
                text = Languages.first().label(),
                selected = selected.pref == Languages.first().pref,
                onClick = { selected = Languages.first() },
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
                    .graphicsLayer { alpha = 1f - buttonHandoff }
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
                        .graphicsLayer { alpha = 1f - buttonHandoff }
                        .size(ButtonSize)
                        .zIndex(1.6f),
                ) {
                    val shaft = 38.dp.toPx()
                    val head = 18.dp.toPx()
                    val dx = head * kotlin.math.cos(Math.toRadians(45.0)).toFloat()
                    val dy = head * kotlin.math.sin(Math.toRadians(45.0)).toFloat()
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

        // 语言页底部 Next 按钮：仅 alpha 0→1，quartOut 280ms，延迟 300ms（原版 417ms/583ms）。
        val nextT = QuartOutEasing.transform(
            ((elapsedMs - (PAGE_START + 300f)) / 280f).coerceIn(0f, 1f),
        )
        // 底栏与按钮在返回时跟着整页走，不单独淡出（否则下半屏会先空一块）
        val barAlpha = if (reversing) exitAlpha(exitT) else nextT * pageT
        val barShown = started && (reversing || nextT > 0.001f)

        // GroupButtonsPanel 底板：底部不透明白 + 上方 24dp 渐隐（provision_group_buttons_fade_height）
        // 白底一直铺到屏幕最下沿（含导航栏那一条），按钮与渐变再按导航栏高度让位
        if (barShown) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(88.dp + navBottom)
                    .graphicsLayer {
                        alpha = barAlpha
                        translationY = if (reversing) exitT * screenH.toPx() * EXIT_TRAVEL else 0f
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
                        alpha = barAlpha
                        translationY = if (reversing) exitT * screenH.toPx() * EXIT_TRAVEL else 0f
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
                        text = if (AppLanguage.isZh) "继续" else "Next",
                        backdrop = continueBackdrop,
                        enabled = nextT >= 1f && !reversing,
                        minHeight = 50.dp,
                        onClick = {
                            // 选中卡片的真实矩形与内容快照：形变起点就是它，没有就退回首项槽位
                            val source = cardSources[selected.pref] ?: LanguageCardSource(
                                bounds = with(density) {
                                    Rect(
                                        left = ListSidePadding.toPx(),
                                        top = listTop.toPx(),
                                        right = (screenW - ListSidePadding).toPx(),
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
                                alpha = barAlpha
                                translationY = if (reversing) {
                                    exitT * screenH.toPx() * EXIT_TRAVEL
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

/** 形变按钮 → 语言首项卡片后交给列表项。 */

@Composable
private fun LanguageRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: androidx.compose.ui.unit.Dp? = null,
    height: androidx.compose.ui.unit.Dp? = null,
    cornerRadius: androidx.compose.ui.unit.Dp? = null,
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