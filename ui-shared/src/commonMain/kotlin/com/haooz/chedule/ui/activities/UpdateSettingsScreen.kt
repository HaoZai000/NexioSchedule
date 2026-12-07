/** 应用更新页，更新能力经 UpdateController 注入。 */
package com.haooz.chedule.ui.activities

import kotlinx.datetime.number

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.platform.NoopUpdateController
import com.haooz.chedule.data.platform.UpdateController
import com.haooz.chedule.data.platform.UpdateRelease
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.getStringOrNull
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.i18n.AboutStr
import com.haooz.chedule.i18n.ChromeStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.data.ChangelogEntry
import com.haooz.chedule.ui.data.changelogData
import com.haooz.chedule.ui.glass.ScheduleSoftGlassStyle
import com.haooz.nexioui.motion.ArcBendAxis
import com.haooz.nexioui.motion.ArcBendShape
import com.haooz.nexioui.motion.arcBend
import com.haooz.chedule.ui.activities.setting.LocalTabletSettingsPaneChrome
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.HostNavigationState
import com.haooz.chedule.ui.utils.ScreenCornerRadiiPx
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.chedule.uishared.resources.Res
import com.haooz.chedule.uishared.resources.about_app_icon
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.GlassEffectScope
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.backdrop.effects.runtimeShaderEffect
import com.haooz.softglass.glass.BrightTone
import com.haooz.softglass.glass.CustomizeFill
import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER
import com.haooz.softglass.glass.ThemeFill
import com.haooz.softglass.glass.applySoftGlass
import com.haooz.softglass.platform.isRenderEffectSupported
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import com.haooz.nexioui.button.Button
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import androidx.compose.material3.Icon
import com.haooz.nexioui.progressindicator.LinearProgressIndicator
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.ChevronForward
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.arrowpreference.ArrowPreference
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.navigationback.NavigationBackHandlerFor
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.motion.MORPH_BACKGROUND_DIM
import com.haooz.nexioui.scrolledge.scrollEdge
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.graphics.Color as ComposeColor

/** 版本卡宽高比（宽 / 高）。 */
private const val HeroCardAspect = 1.0f

/** 版本卡在平板端的宽度上限。 */
private val HeroCardMaxWidth = 440.dp

/** 版本卡圆角（dp），也是翻成日志页时的起始圆角。 */
private const val HeroCardCornerDp = 20f

/** 翻转角：整张卡绕自身横轴旋转的角度。 */
private const val HeroFlipDegrees = 180f

/** 翻转时的下潜深度（相对卡片高度）。 */
private const val HeroFlipDipRatio = 0.5f

/** 展开缩放的起止比例，与翻转后半程重叠。 */
private const val HeroGrowStart = 0.4f
private const val HeroGrowEnd = 1f

/** 展开相位：起点前恒为 0，之后平滑增长到 1。 */
private fun heroGrowProgress(p: Float): Float {
    val t = ((p - HeroGrowStart) / (HeroGrowEnd - HeroGrowStart)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** 翻到背面后额外增加的高度比例，用于容纳日志内容。 */
private const val HeroOpenHeightRatio = 0.12f

/** 相机距离（乘以 density 转成像素），越小透视越强。 */
private const val HeroFlipCamera = 40f

/**
 * 版本卡 → 日志页的两段弯曲，复用引导页的通用形变。
 *
 * 本页绕横轴翻转，两段都必须使用 `ArcBendAxis.Vertical`；正面走 InwardOutward，背面走 RightShrink。
 * 两段幅度基准不同，第二段的补偿见 [HeroChangelogBackCurveBoost]。
 */

/** 正面卡的最大弯曲幅度（相对半轴）。 */
private const val HeroChangelogFrontBend = 0.35f

/** 背面日志页的收缩基准（dp），还需按屏幕宽高比补偿。 */
private const val HeroChangelogBackCurveDp = 110f

/** 第二段弯曲相对基准的放大倍数；只调此常量，不改 shader 曲线。 */
private const val HeroChangelogBackCurveBoost = 2.2f

/** 弯曲强度：两端为 0、中段最大，与下潜共用同一条 sin(πp) 时间线。 */
private fun heroFlipCurve(p: Float): Float = sin(PI.toFloat() * p)

/** 开卡动效时长（位移 + 翻转）。 */
private const val HeroOpenMotionMs = 520

/** 收卡动效时长，比开卡略快。 */
private const val HeroCloseMotionMs = 380

/** 状态胶囊的柔光 shader 缓存键；尺寸与其它玻璃件不同，不能共用 uniform。 */
private const val HeroPillGlassKey = "NexioSoftGlassLiveHeroPill"

/** 今日日期，格式 `yyyy-MM-dd`。 */
private fun todayIsoDate(): String {
    val date = todayLocalDate()
    return date.year.toString().padStart(4, '0') +
        "-${date.month.number.toString().padStart(2, '0')}" +
        "-${date.day.toString().padStart(2, '0')}"
}

/** 取版本号的主.次两位；无法解析时返回 null，调用方改用完整版本号。 */
private fun majorMinorVersion(version: String): String? {
    val parts = version.trim().removePrefix("v").split('.')
    if (parts.size < 2) return null
    val major = parts[0].toIntOrNull() ?: return null
    val minor = parts[1].toIntOrNull() ?: return null
    return "$major.$minor"
}


/**
 * 版本号去掉前缀与构建号：`1.6.7-1103` / `v1.6.7` → `1.6.7`。
 *
 * 必须保留 patch 位，否则 1.6.7 与 1.6.8 会共用同一份更新日志。
 */
private fun versionCore(version: String): String? {
    val core = version.trim().removePrefix("v")
        .takeWhile { it != '-' && it != '+' }
    return core.takeIf { it.isNotEmpty() && it.all { c -> c.isDigit() || c == '.' } }
}

/** 当前版本对应的更新日志：先按完整版本号匹配，再退回「主.次」，最后取最新一条。 */
private fun changelogFor(version: String): ChangelogEntry? {
    val core = versionCore(version)
    if (core != null) {
        changelogData.firstOrNull { versionCore(it.version) == core }?.let { return it }
    }
    val key = majorMinorVersion(version) ?: return changelogData.firstOrNull()
    return changelogData.firstOrNull { majorMinorVersion(it.version) == key }
        ?: changelogData.firstOrNull()
}

/** 带 `v` 前缀的版本号；非数字版本原样返回。 */
private fun displayVersion(version: String): String {
    // 版本号为构建时间戳时只保留日期部分。
    val raw = version.trim().substringBefore('T').trim()
    val first = raw.firstOrNull() ?: return raw
    return if (first.isDigit()) "v$raw" else raw
}

/**
 * 更新日志卡片翻开期间的顶栏拦截状态。
 *
 * 顶栏绘制在页面内容之上，不拦截时点击会穿透到返回 / 更多；脚手架读取 [blocked] 决定是否拦截。
 */
class UpdateHeroChromeState {
    var blocked by mutableStateOf(false)

    /** 点击被拦截的顶栏区域时执行，等同于点击遮罩退出卡片。 */
    var onBlockedTap: (() -> Unit)? = null

    fun dismiss() {
        onBlockedTap?.invoke()
    }
}

@Composable
fun UpdateSettingsScreen(
    scrollBehavior: SharedScrollBehavior? = null,
    liquidGlassBackdrop: GlassBackdrop? = null,
    /** 更新能力控制器；无平台实现时使用 [NoopUpdateController]。 */
    updateController: UpdateController = NoopUpdateController,
    /** 从版本卡翻进完整更新日志，由路由层在卡片位置展开整页。 */
    onOpenChangelog: (UpdateChangelogOrigin) -> Unit = {},
    /** 日志页已接管屏幕：列表卡保留占位但不绘制。 */
    heroHidden: Boolean = false,
    /** 页面级模糊进度（dp）。 */
    pageBlur: Animatable<Float, AnimationVector1D>? = null,
    /** 翻开更新日志时接管顶栏点击，与路由层的脚手架共享状态。 */
    heroChrome: UpdateHeroChromeState = remember { UpdateHeroChromeState() },
) {
    val hapticFeedback = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val prefs = remember { AppStorage.store("update_settings") }

    var autoCheckUpdate by remember { mutableStateOf(prefs.getBoolean("auto_check_update", true)) }
    var updateChannel by remember {
        mutableStateOf(
            prefs.getString("update_channel", "stable")
        )
    }
    var downloadSource by remember {
        mutableStateOf(
            prefs.getString("download_source", "gitee")
        )
    }
    val effectiveDownloadSource = if (updateChannel == "beta") "gitee" else downloadSource

    // 版本号取自控制器，取不到时显示「未知」。
    val currentVersion = remember { updateController.currentVersion }

    var isChecking by remember { mutableStateOf(false) }
    var hasUpdate by remember { mutableStateOf(prefs.getBoolean("has_update", false)) }
    var latestRelease by remember {
        // getString 需要非空默认值；读取可能不存在的键用 getStringOrNull。
        val savedUrl = prefs.getStringOrNull("latest_url")
        val savedApkUrl = prefs.getStringOrNull("latest_apk_url")
        val savedTag = prefs.getStringOrNull("latest_tag")
        val savedName = prefs.getStringOrNull("latest_name")
        val savedBody = prefs.getStringOrNull("latest_body")
        val savedDate = prefs.getStringOrNull("latest_date")
        mutableStateOf(
            if (savedUrl != null && savedTag != null) UpdateRelease(
                savedTag,
                savedName ?: "",
                savedBody ?: "",
                savedUrl,
                savedApkUrl ?: "",
                savedDate ?: "",
                // 校验值统一存在 update_settings 中，按 tag 回读。
                updateController.rememberedApkSha256(savedTag),
                updateController.rememberedApkSize(savedTag)
            )
            else null
        )
    }

    var showDownloadDialog by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    /** 缓存下载地址不可用，正在回源重新解析。 */
    var isResolvingApk by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var downloadComplete by remember { mutableStateOf(false) }
    var isInstalling by remember { mutableStateOf(false) }
    /** 已下载安装包的绝对路径；commonMain 无平台文件类型，以 String 传递。 */
    var downloadedFile by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (autoCheckUpdate) {
            val lastCheckDate = prefs.getString("last_check_date", "")
            val today = todayIsoDate()
            if (lastCheckDate != today) {
                isChecking = true
                val (update, release) = withContext(ioDispatcher) {
                    updateController.checkForUpdate(effectiveDownloadSource, updateChannel)
                }
                hasUpdate = update
                latestRelease = release
                isChecking = false
                prefs.edit {
                    // KeyValueEditor 不可链式调用，必须逐条写入。
                    putString("last_check_date", today)
                    putBoolean("has_update", update)
                }
                if (update && release != null) {
                    updateController.persistRelease(release)
                    updateController.rememberApkDigest(release.tagName, release.apkSha256, release.apkSize)
                }
            }
        }
    }

    // 切换通道时清缓存，下次自动检查重新拉取。
    var cachedChannel by remember { mutableStateOf(updateChannel) }
    LaunchedEffect(updateChannel) {
        if (updateChannel == cachedChannel) return@LaunchedEffect
        cachedChannel = updateChannel
        hasUpdate = false
        latestRelease = null
        prefs.edit {
            remove("has_update")
            remove("latest_url")
            remove("latest_apk_url")
            remove("latest_tag")
            remove("latest_name")
            remove("latest_body")
            remove("latest_date")
            remove("last_check_date")
        }
    }

    val isTablet = isTabletWidth()
    val tabletHorizontalPadding = if (isTablet) 20.dp else 16.dp

    // 新版本打开态：卡片浮到屏幕中央翻转；更新日志则在原位翻成整页（见 [UpdateChangelogMorphLayer]）。
    var heroOpen by remember { mutableStateOf(false) }
    var heroMounted by remember { mutableStateOf(false) }
    // 落定后才允许点击背面按钮。
    var heroSettled by remember { mutableStateOf(false) }
    val heroEntry = remember(currentVersion) { changelogFor(currentVersion) }
    /** 有新版本、已拿到 release 且不在检查中。 */
    val heroHasUpdate = hasUpdate && latestRelease != null && !isChecking
    val heroRectRef = remember { HeroRectRef() }
    val heroProgress = remember { Animatable(0f) }
    LaunchedEffect(heroOpen) {
        if (heroOpen) {
            heroMounted = true
            heroSettled = false
            // 需在此置位：heroMounted 仅在 Scaffold 内容作用域读取，放在 SideEffect 会停留在初值。
            heroChrome.blocked = true
            // 模糊与翻转并行，共用同一曲线。
            launch {
                pageBlur?.animateTo(
                    HostNavigationState.DETAIL_BACKDROP_BLUR_DP,
                    tween(HeroOpenMotionMs, easing = FastOutSlowInEasing),
                )
            }
            heroProgress.animateTo(1f, tween(HeroOpenMotionMs, easing = FastOutSlowInEasing))
            heroSettled = true
        } else if (heroMounted) {
            heroSettled = false
            heroChrome.blocked = false
            launch {
                pageBlur?.animateTo(0f, tween(HeroCloseMotionMs, easing = FastOutSlowInEasing))
            }
            heroProgress.animateTo(0f, tween(HeroCloseMotionMs, easing = FastOutSlowInEasing))
            heroMounted = false
        }
    }
    // 点击被拦截的顶栏区域等同于点击遮罩。
    SideEffect {
        heroChrome.onBlockedTap = { heroOpen = false }
    }

    // 系统返回优先退出卡片，而非整页。
    NavigationBackHandlerFor(
        enabled = heroOpen,
        onBackCompleted = { heroOpen = false },
        onBackCancelled = {},
    )

    val scrimColor = ComposeColor.Black.copy(alpha = if (isAppDarkTheme()) 0.34f else 0.16f)

    Scaffold(
        topBar = {}
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
        ) {
            val rootHeightPx = constraints.maxHeight.toFloat()
            // 仅模糊页面内容层；浮层卡、遮罩与顶栏标题各自处理。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val blurDp = pageBlur?.value ?: 0f
                        renderEffect = if (blurDp > 0.01f && isRenderEffectSupported()) {
                            val blurPx = blurDp.dp.toPx()
                            BlurEffect(null, blurPx, blurPx, TileMode.Clamp)
                        } else null
                    }
            ) {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .scrollEdge(listState, scrollBehavior)
                        .scrollEndHaptic(
                            hapticFeedbackType = HapticFeedbackType.TextHandleMove
                        )
                        .collapsibleTopInset(scrollBehavior)
                        .then(
                            scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) }
                                ?: Modifier
                        ),
                    contentPadding = PaddingValues(
                        start = tabletHorizontalPadding,
                        end = tabletHorizontalPadding,
                        top = paddingValues.calculateTopPadding() + CollapsibleTopAppBarDefaults.CollapsedHeight +
                            pageTopExtra(isTablet, hasSmallTitle = false),
                        bottom = 60.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "hero") {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            HeroCardPlaceholder(
                                version = currentVersion,
                                entry = heroEntry,
                                hasUpdate = heroHasUpdate,
                                checking = isChecking,
                                hidden = heroMounted || heroHidden,
                                onBoundsChanged = { heroRectRef.rect = it },
                                onOpenChangelog = {
                                    val rect = heroRectRef.rect
                                    if (rect != null) {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                        onOpenChangelog(
                                            UpdateChangelogOrigin(
                                                rect = rect,
                                                version = currentVersion,
                                                entry = heroEntry,
                                                hasUpdate = heroHasUpdate,
                                                checking = isChecking,
                                            )
                                        )
                                    }
                                },
                                onOpenUpdate = {
                                    if (heroRectRef.rect != null && heroHasUpdate) {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                        heroOpen = true
                                    }
                                },
                            )
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            insideMargin = PaddingValues(0.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // 此处只负责检查更新；发现新版本后由卡片翻面进入下载流程。
                                ArrowPreference(
                                    title = AboutStr.checkForUpdates(),
                                    onClick = {
                                        if (isChecking) return@ArrowPreference
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                        isChecking = true
                                        coroutineScope.launch {
                                            val (update, release) = withContext(ioDispatcher) {
                                                updateController.checkForUpdate(effectiveDownloadSource, updateChannel)
                                            }
                                            hasUpdate = update
                                            latestRelease = release
                                            isChecking = false
                                            prefs.edit {
                                                // KeyValueEditor 不可链式调用，逐条写入。
                                                putBoolean("has_update", update)
                                                putString("last_check_date", todayIsoDate())
                                            }
                                            if (update && release != null) {
                                                updateController.persistRelease(release)
                                                updateController.rememberApkDigest(
                                                    release.tagName, release.apkSha256, release.apkSize
                                                )
                                            } else if (release == null) {
                                                showToast(AboutStr.checkUpdateFailedNetwork())
                                            } else {
                                                showToast(AboutStr.upToDate())
                                            }
                                        }
                                    }
                                )
                                // 应用商店更新：仅 Android 支持，与 Release 下载链路并存。
                                if (updateController.canOpenAppStore) {
                                    ArrowPreference(
                                        title = AboutStr.updateViaStore(),
                                        onClick = {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                            if (!updateController.openAppStore()) {
                                                showToast(AboutStr.openAppStoreFailed(), longDuration = true)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                }
            }

            // 打开态：整页压暗，卡片在屏幕中央翻转；遮罩位于页面之上、卡片之下。
            if (heroMounted) {
                val rect = heroRectRef.rect
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = heroProgress.value }
                        .background(scrimColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { heroOpen = false }
                )
                if (rect != null) {
                    HeroOpenCard(
                        modifier = Modifier.align(Alignment.TopCenter),
                        rect = rect,
                        rootHeightPx = rootHeightPx,
                        progress = { heroProgress.value },
                        version = currentVersion,
                        entry = heroEntry,
                        release = latestRelease,
                        hasUpdate = heroHasUpdate,
                        checking = isChecking,
                        interactive = heroSettled,
                        onStartUpdate = {
                            // 下载弹窗的准备：校验本地 APK 后打开弹窗。
                            heroOpen = false
                            val tag = latestRelease?.tagName
                            if (!tag.isNullOrBlank()) {
                                coroutineScope.launch {
                                    // 校验需解析 APK，放到 IO 线程。
                                    val valid = withContext(ioDispatcher) {
                                        updateController.hasValidApk(tag)
                                    }
                                    downloadedFile = if (valid) updateController.localApkPath(tag) else null
                                    downloadComplete = valid
                                    downloadProgress = if (valid) 1f else 0f
                                    isResolvingApk = false
                                    isInstalling = false
                                    showDownloadDialog = true
                                }
                            }
                        },
                        onClose = { heroOpen = false },
                    )
                }
            }

            OverlayDialog(
                title = when {
                    isInstalling -> AboutStr.installing()
                    downloadComplete -> AboutStr.downloadComplete()
                    isResolvingApk -> AboutStr.gettingDownloadUrl()
                    isDownloading -> CommonStr.downloading()
                    else -> AboutStr.newVersionFound()
                },
                summary = when {
                    isInstalling -> AboutStr.installingSummary()
                    else -> AboutStr.latestVersionN(latestRelease?.tagName ?: "")
                },
                show = showDownloadDialog,
                liquidGlassBackdrop = liquidGlassBackdrop,

                onDismissRequest = {
                    // 关闭不受安装 / 下载阻塞，避免安装器取消后弹窗卡在「安装中」。
                    showDownloadDialog = false
                    if (!isDownloading) {
                        isInstalling = false
                        downloadComplete = false
                        downloadProgress = 0f
                    }
                }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isInstalling) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else if (isResolvingApk) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = AboutStr.gettingDownloadUrlDots(),
                            fontSize = 14.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantActions
                        )
                    } else if (isDownloading) {
                        LinearProgressIndicator(
                            progress = downloadProgress,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${(downloadProgress * 100).toInt()}%",
                            fontSize = 14.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantActions,
                            textAlign = TextAlign.Center,
                        )
                    } else if (downloadComplete) {
                        Spacer(modifier = Modifier.height(0.dp))
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 始终提供关闭入口，安装中也可关闭。
                        FlatTextButton(
                            text = if (isInstalling) CommonStr.close() else CommonStr.cancel(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showDownloadDialog = false
                                downloadComplete = false
                                downloadProgress = 0f
                                isDownloading = false
                                isResolvingApk = false
                                isInstalling = false
                            }, modifier = Modifier.weight(1f)
                        )
                        if (downloadComplete && !isInstalling) {
                            Button(
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                    val file = downloadedFile ?: return@Button
                                    updateController.installApk(
                                        apkPath = file,
                                        onInstallingChanged = { isInstalling = it },
                                        onFinished = {
                                            // 安装流程已交棒，无条件收尾，避免用户取消安装后弹窗锁死。
                                            isInstalling = false
                                            downloadComplete = false
                                            showDownloadDialog = false
                                        }
                                    )
                                },
                                colors = ButtonDefaults.buttonColorsPrimary()
                            ) {
                                Text(
                                    text = AboutStr.install(),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ComposeColor.White
                                )
                            }
                        } else if (!isInstalling && !isDownloading) {
                            Button(
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                    val tag = latestRelease?.tagName
                                    if (tag.isNullOrBlank()) {
                                        showToast(AboutStr.versionInfoNotFound())
                                        showDownloadDialog = false
                                        return@Button
                                    }
                                    isDownloading = true
                                    isResolvingApk = true
                                    downloadProgress = 0f
                                    downloadComplete = false
                                    coroutineScope.launch {
                                        // 与启动弹窗共用解析逻辑：缓存为空时回源重查。
                                        val apkUrl = withContext(ioDispatcher) {
                                            updateController.resolveApkUrl(
                                                tag,
                                                effectiveDownloadSource,
                                                updateChannel
                                            )
                                        }
                                        isResolvingApk = false
                                        if (apkUrl.isNullOrBlank()) {
                                            isDownloading = false
                                            showToast(AboutStr.getDownloadUrlFailedRetry(), longDuration = true)
                                            showDownloadDialog = false
                                            return@launch
                                        }
                                        try {
                                            val file = updateController.downloadApk(apkUrl, tag) { p ->
                                                downloadProgress = p
                                            }
                                            downloadedFile = file
                                            downloadComplete = true
                                            isDownloading = false
                                        } catch (e: Exception) {
                                            showToast(AboutStr.downloadFailedN(e.message))
                                            isDownloading = false
                                            showDownloadDialog = false
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColorsPrimary()
                            ) {
                                Text(
                                    text = AboutStr.startDownload(),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ComposeColor.White
                                )
                            }
                        } else if (isDownloading) {
                            Button(
                                modifier = Modifier.weight(1f),
                                enabled = false,
                                onClick = {}) {
                                Text(
                                    text = if (isResolvingApk) AboutStr.getLink() else CommonStr.downloading(),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    // 按钮内容居中，换字时按中心收放。
                                    textAlign = TextAlign.Center,
                                    color = if (isAppDarkTheme()) ComposeColor.White else ComposeColor.Black
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 占位卡矩形，仅在点击时读取，避免滚动期间写入快照状态。 */
private class HeroRectRef {
    var rect: Rect? = null
}

/**
 * 列表中的版本卡占位，只绘制正面并接收点击；翻转由浮层完成。
 *
 * 浮层通过 [onBoundsChanged] 记录的矩形与占位对齐。
 */
@Composable
private fun HeroCardPlaceholder(
    version: String,
    entry: ChangelogEntry?,
    hasUpdate: Boolean,
    checking: Boolean,
    hidden: Boolean,
    onBoundsChanged: (Rect) -> Unit,
    onOpenChangelog: () -> Unit,
    onOpenUpdate: () -> Unit,
) {
    // 首帧轻微抬起，仅动内层，外层矩形保持稳定。
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }
    Box(
        modifier = Modifier
            .widthIn(max = HeroCardMaxWidth)
            .fillMaxWidth()
            .aspectRatio(HeroCardAspect)
            .onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) }
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    // 浮层打开时保留占位但不绘制，防止关闭后错位。
                    alpha = if (hidden) 0f else enter.value
                    translationY = (1f - enter.value) * 6.dp.toPx()
                    scaleX = 0.99f + 0.01f * enter.value
                    scaleY = 0.99f + 0.01f * enter.value
                }
        ) {
            HeroCardFace(sheenOnEnter = true, highlighted = hasUpdate) { glass ->
                HeroCardFront(
                    version = version,
                    entry = entry,
                    hasUpdate = hasUpdate,
                    checking = checking,
                    glass = glass,
                    onOpenChangelog = onOpenChangelog,
                    onOpenUpdate = onOpenUpdate,
                )
            }
        }
    }
}

/**
 * 打开态的浮层卡：从列表矩形位置滑到屏幕中央，同时整卡翻转 180°。
 *
 * 轨迹附加 `sin(πp)` 下潜，两端速度为 0。
 */
@Composable
internal fun HeroOpenCard(
    modifier: Modifier = Modifier,
    rect: Rect,
    rootHeightPx: Float,
    progress: () -> Float,
    version: String,
    entry: ChangelogEntry?,
    release: UpdateRelease?,
    hasUpdate: Boolean = false,
    checking: Boolean = false,
    interactive: Boolean = true,
    onStartUpdate: () -> Unit = {},
    onClose: () -> Unit = {},
) {
    val densityScope = LocalDensity.current
    val cardWidth = with(densityScope) { rect.width.toDp() }
    val startTop = rect.top
    val dipPx = rect.height * HeroFlipDipRatio
    val endHeightPx = rect.height * (1f + HeroOpenHeightRatio)
    // 高度随翻面进度平滑增长，布局与位移共用同一曲线以保持中心稳定。
    fun heightAt(p: Float): Float {
        val eased = p * p * (3f - 2f * p)
        return rect.height + (endHeightPx - rect.height) * eased
    }

    Box(
        modifier = modifier
            .width(cardWidth)
            .layout { measurable, constraints ->
                val h = heightAt(progress()).roundToInt()
                val placeable = measurable.measure(
                    constraints.copy(minHeight = h, maxHeight = h)
                )
                layout(placeable.width, h) {
                    placeable.place(0, 0)
                }
            }
            .graphicsLayer {
                val p = progress()
                val endTop = (rootHeightPx - heightAt(p)) / 2f
                translationY = startTop + (endTop - startTop) * p +
                    dipPx * sin(PI.toFloat() * p)
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            )
    ) {
        // 正面：绕自身横轴旋转，轴心在卡片中心。
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val deg = progress() * HeroFlipDegrees
                    cameraDistance = HeroFlipCamera * density
                    rotationX = deg
                    alpha = if (deg < 90f) 1f else 0f
                }
        ) {
            HeroCardFace(highlighted = hasUpdate) { glass ->
                HeroCardFront(
                    version = version,
                    entry = entry,
                    // 用 hasUpdate 而非 release != null：无新版本时也可能返回 release。
                    hasUpdate = hasUpdate,
                    checking = checking,
                    glass = glass,
                    // 从列表卡接着翻面，正面内容不重跑进场动画。
                    animateIn = false,
                    // 正面只在前半程可见，点击等同翻回。
                    onOpenChangelog = onClose,
                    onOpenUpdate = {},
                )
            }
        }
        // 背面：再旋转 180°，落定后为正立。
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val deg = progress() * HeroFlipDegrees
                    cameraDistance = HeroFlipCamera * density
                    rotationX = deg + HeroFlipDegrees
                    alpha = if (deg > 90f) 1f else 0f
                }
        ) {
            HeroCardFace { _ ->
                NewVersionBack(
                    release = release,
                    interactive = interactive,
                    onStartUpdate = onStartUpdate,
                )
            }
        }
    }
}

/**
 * 展开中的日志页可见区域：从卡片尺寸长到整屏，圆角同步过渡到屏幕圆角。
 *
 * 页面按整屏布局并由外层整体缩放，因此可见高度与圆角都需先除以当前缩放。
 */
private class ChangelogRevealShape(
    private val grow: () -> Float,
    private val cardWidth: Float,
    private val cardHeight: Float,
    private val screenWidth: Float,
    private val screenCorners: ScreenCornerRadiiPx,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val grown = heroGrowProgress(grow())
        val scale = (cardWidth + (screenWidth - cardWidth) * grown) / screenWidth
        val height = (cardHeight + (size.height - cardHeight) * grown) / scale
        val cardRadius = with(density) { HeroCardCornerDp.dp.toPx() }
        // 收尾取屏幕圆角；缩放后过小时以卡片圆角兜底。
        val corners = screenCorners
            .coerceAtLeast(cardRadius)
            .interpolateFrom(cardRadius, grown)
            .scaled(1f / scale)
        return Outline.Rounded(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = height,
                topLeftCornerRadius = CornerRadius(corners.topLeft, corners.topLeft),
                topRightCornerRadius = CornerRadius(corners.topRight, corners.topRight),
                bottomRightCornerRadius = CornerRadius(corners.bottomRight, corners.bottomRight),
                bottomLeftCornerRadius = CornerRadius(corners.bottomLeft, corners.bottomLeft),
            )
        )
    }
}

/**
 * 被点开的版本卡：矩形与当时绘制的内容。
 *
 * 翻转需发生在遮罩之上，因此由路由层按同一矩形重画。
 */
class UpdateChangelogOrigin(
    val rect: Rect,
    val version: String,
    val entry: ChangelogEntry?,
    val hasUpdate: Boolean,
    val checking: Boolean,
)

/**
 * 更新页 → 更新日志页的形变层：同一张卡翻转并扩展为整页。
 *
 * 正面按 [UpdateChangelogOrigin] 的矩形重画，背面为按整屏布局后再缩放的 [ChangelogScreen]；
 * 压暗、模糊与翻转共用同一进度。
 */
@Composable
internal fun UpdateChangelogMorphLayer(
    origin: UpdateChangelogOrigin,
    flip: () -> Float,
    grow: () -> Float,
    /** 展开动画播完才置位，由驱动层 animateTo 的完成回调给出。 */
    settled: Boolean,
    pageReady: Boolean = true,
    onPageLaidOut: () -> Unit = {},
    onCardReady: () -> Unit = {},
    onClose: () -> Unit,
) {
    val cardRect = origin.rect
    val densityScope = LocalDensity.current
    val screenCorners = rememberScreenCornerRadiiPx()
    val maxCurvePx = with(densityScope) { HeroChangelogBackCurveDp.dp.toPx() }
    val frontCardGone by remember { derivedStateOf { flip() >= 0.5f } }
    // 与其它形变页一致：深色用 0xFF2C2C2C。
    val dimColor = if (isAppDarkTheme()) ComposeColor(0xFF2C2C2C) else ComposeColor.Black
    var originInRoot by remember { mutableStateOf<Offset?>(null) }


    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { originInRoot = it.positionInRoot() }
    ) {
        // 首帧尚未量到位置时按 (0,0) 绘制；更新页为整屏路由，二者重合。
        val layerOrigin = originInRoot ?: Offset.Zero
        val screenWidth = constraints.maxWidth.toFloat()
        val screenHeight = constraints.maxHeight.toFloat()
        val screenWidthDp = with(densityScope) { screenWidth.toDp() }
        val screenHeightDp = with(densityScope) { screenHeight.toDp() }
        val cardWidth = cardRect.width
        val cardHeight = cardRect.height
        val cardWidthDp = with(densityScope) { cardWidth.toDp() }
        val cardHeightDp = with(densityScope) { cardHeight.toDp() }
        val revealShape = remember(cardWidth, cardHeight, screenWidth, screenCorners) {
            ChangelogRevealShape(grow, cardWidth, cardHeight, screenWidth, screenCorners)
        }

        // 背景压暗随翻转加深，并拦截更新页的点击。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = (flip() * MORPH_BACKGROUND_DIM).coerceIn(0f, MORPH_BACKGROUND_DIM) }
                .background(dimColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                )
        ) {}

        val startLeft = cardRect.left - layerOrigin.x
        val startTop = cardRect.top - layerOrigin.y
        val cardCenterX = startLeft + cardWidth / 2f
        val cardCenterY = startTop + cardHeight / 2f

        // 页面按整屏布局且只量一次，每帧只改图层变换；pageReady 之前只画卡与遮罩。
        if (pageReady) {
            Box(
                modifier = Modifier
                    .requiredSize(screenWidthDp, screenHeightDp)
                    .onGloballyPositioned {
                        // 整页完成首帧布局后才放行动画。
                        onPageLaidOut()
                    }
                    .graphicsLayer {
                        val p = flip()
                        // 0.5~1 为侧立区间：arcBend 的 RuntimeShader 在倾斜画布上会使裁切框发散，
                        // 需先离屏绘制；p = 1 时已落定，无需离屏。
                        compositingStrategy = if (p > 0.5f && p < 1f) {
                            CompositingStrategy.Offscreen
                        } else {
                            CompositingStrategy.Auto
                        }
                        val grown = heroGrowProgress(grow())
                        val scale = (cardWidth + (screenWidth - cardWidth) * grown) / screenWidth
                        // 缩放先于裁切执行，可见高度需除以缩放。
                        val visibleHeight =
                            (cardHeight + (screenHeight - cardHeight) * grown) / scale
                        // 中心随展开从卡片中心滑向屏幕中心。
                        val centerX = cardCenterX + (screenWidth / 2f - cardCenterX) * grown
                        // 与正面同一条下潜轨迹。
                        val dip = cardHeight * HeroFlipDipRatio * heroFlipCurve(p)
                        val centerY =
                            cardCenterY + (screenHeight / 2f - cardCenterY) * grown + dip
                        cameraDistance = HeroFlipCamera * density
                        // 翻转轴心为可见区域中心，而非整屏中心。
                        transformOrigin = TransformOrigin(
                            0.5f,
                            visibleHeight / 2f / screenHeight,
                        )
                        scaleX = scale
                        scaleY = scale
                        translationX = centerX - screenWidth / 2f
                        translationY = centerY - visibleHeight / 2f
                        // 与正面同一时间线：背面从 180° 转到 360°。
                        rotationX = HeroFlipDegrees * (1f + p)
                        alpha = if (p > 0.5f) 1f else 0f
                    }
                    // 第二段弯曲：日志页末段收缩，曲线与引导页一致。
                    .arcBend(
                        shape = ArcBendShape.RightShrink,
                        amplitude = { maxCurvePx * heroFlipCurve(flip()) },
                        axis = ArcBendAxis.Vertical,
                        visible = { flip() > 0.5f },
                    )
                    // 圆角裁切仅用于翻转 / 展开过程，落定后撤掉。
                    .then(if (settled) Modifier else Modifier.clip(revealShape))
                    .pointerInput(Unit) { detectTapGestures { } }
            ) {
                val paneChrome = LocalTabletSettingsPaneChrome.current
                CompositionLocalProvider(
                    LocalTabletSettingsPaneChrome provides paneChrome.copy(showBackButton = true),
                ) {
                    DocumentPageScaffold(
                        title = ChromeStr.changelog(),
                        onBack = onClose,
                    ) { scrollBehavior, _ ->
                        ChangelogScreen(scrollBehavior = scrollBehavior, settled = settled)
                    }
                }
            }
        }

        val flipBleedPx = minOf(
            startLeft,
            screenWidth - (startLeft + cardWidth),
        ).coerceAtLeast(0f).coerceAtMost(with(densityScope) { 24.dp.toPx() })
        val flipBleedDp = with(densityScope) { flipBleedPx.toDp() }
        val flipLayerWidthDp = with(densityScope) { (cardWidth + flipBleedPx * 2).toDp() }

        // 正面：压在遮罩与日志页之上，避免下潜时被遮挡。
        if (!frontCardGone) {
            Box(
                modifier = Modifier
                    .offset { IntOffset((startLeft - flipBleedPx).roundToInt(), startTop.roundToInt()) }
                    .size(flipLayerWidthDp, cardHeightDp)
                    .onGloballyPositioned {
                        onCardReady()
                    }
                    .graphicsLayer {
                        val p = flip()
                        // 同上：正面 0°→90° 同样经过侧立区间。
                        compositingStrategy = if (p > 0f && p < 0.5f) {
                            CompositingStrategy.Offscreen
                        } else {
                            CompositingStrategy.Auto
                        }
                        cameraDistance = HeroFlipCamera * density
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                        rotationX = HeroFlipDegrees * p
                        // 与背面同一条下潜轨迹。
                        translationY = cardHeight * HeroFlipDipRatio * heroFlipCurve(p)
                        alpha = if (p < 0.5f) 1f else 0f
                    }
                    .arcBend(
                        shape = ArcBendShape.InwardOutward,
                        amplitude = { HeroChangelogFrontBend * heroFlipCurve(flip()) },
                        axis = ArcBendAxis.Vertical,
                        visible = { flip() <= 0.5f },
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose,
                    )
            ) {
                // 内层按原卡片宽度排版，外层多出来的横向余量只供弯曲绘制。
                Box(modifier = Modifier.padding(horizontal = flipBleedDp).fillMaxSize()) {
                    HeroCardFace(highlighted = origin.hasUpdate, replayEnter = false) { glass ->
                        HeroCardFront(
                            version = origin.version,
                            entry = origin.entry,
                            hasUpdate = origin.hasUpdate,
                            checking = origin.checking,
                            glass = glass,
                            animateIn = false,
                            onOpenChangelog = onClose,
                            onOpenUpdate = {},
                        )
                    }
                }
            }
        }
    }
}

/** 卡片表面：中性底色、顶部微光、掠过的高光与细描边，正反两面共用。 */
@Composable
private fun HeroCardFace(
    sheenOnEnter: Boolean = false,
    highlighted: Boolean = false,
    /** 浮层替身卡不重播进场动效。 */
    replayEnter: Boolean = true,
    content: @Composable (glass: GlassBackdrop?) -> Unit,
) {
    // 与设置页普通卡片使用相同圆角。
    val shape = remember { ContinuousRoundedRectangle(20.dp) }
    val isDark = isAppDarkTheme()
    val baseCardColor = CardDefaults.defaultColors().color
    val primary = NexioTheme.colorScheme.primary
    // 掺入主色，使高光在浅色底上可见。
    val cardColor = remember(baseCardColor, primary, isDark) {
        lerp(baseCardColor, primary, if (isDark) 0.12f else 0.08f)
    }
    val onCard = NexioTheme.colorScheme.onSurface
    val glassOn = true
    val cardBackdrop = rememberLayerBackdrop { drawContent() }
    val recordKey = remember(isDark, cardColor) { listOf(isDark, cardColor) }
    // 首次进场掠过一道高光，之后约每 9 秒重复一次。
    val sheen = remember { Animatable(0f) }
    LaunchedEffect(sheenOnEnter) {
        if (sheenOnEnter) {
            sheen.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
            while (true) {
                delay(8000.milliseconds)
                sheen.snapTo(0f)
                sheen.animateTo(1f, tween(1200, easing = LinearEasing))
            }
        } else {
            sheen.snapTo(1f)
        }
    }
    // 格线随首次高光逐条显影；浮层替身卡直接落到终态，避免翻转期间逐帧重绘。
    val gridReveal = remember { Animatable(if (replayEnter) 0f else 1f) }
    LaunchedEffect(replayEnter) {
        if (replayEnter) {
            gridReveal.animateTo(1f, tween(1000, delayMillis = 100, easing = LinearEasing))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                // 内容同样裁切，避免方形 ripple 溢出圆角。
                .clip(shape)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(
                        if (glassOn) Modifier.layerBackdrop(cardBackdrop, recordKey = recordKey)
                        else Modifier
                    )
                    .clip(shape)
                    .background(cardColor)
                    .drawBehind {
                        // 顶部叠加极淡白色，模拟玻璃受光。
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color.White.copy(alpha = if (isDark) 0.045f else 0.06f),
                                0.55f to Color.Transparent,
                            )
                        )
                        // 课表格线从右上角向卡片内部渐隐。
                        val gridBrush = Brush.linearGradient(
                            colors = listOf(
                                onCard.copy(alpha = if (isDark) 0.05f else 0.035f),
                                Color.Transparent,
                            ),
                            start = Offset(size.width, 0f),
                            end = Offset(size.width * 0.34f, size.height * 0.92f),
                        )
                        val gridLeft = size.width * 0.46f
                        val gridBottom = size.height * 0.78f
                        val step = 20.dp.toPx()
                        // 格线随首次高光逐条显影：竖线从左到右，横线从上到下。
                        fun lineReveal(t: Float): Float =
                            ((gridReveal.value - t * 0.45f) / 0.55f).coerceIn(0f, 1f)
                        var gridX = gridLeft
                        while (gridX < size.width) {
                            val t = ((gridX - gridLeft) / (size.width - gridLeft)).coerceIn(0f, 1f)
                            drawLine(
                                brush = gridBrush,
                                start = Offset(gridX, 0f),
                                end = Offset(gridX, gridBottom),
                                strokeWidth = 0.6.dp.toPx(),
                                alpha = lineReveal(t),
                            )
                            gridX += step
                        }
                        var gridY = 0f
                        while (gridY < gridBottom) {
                            drawLine(
                                brush = gridBrush,
                                start = Offset(gridLeft, gridY),
                                end = Offset(size.width, gridY),
                                strokeWidth = 0.6.dp.toPx(),
                                alpha = lineReveal((gridY / gridBottom).coerceIn(0f, 1f)),
                            )
                            gridY += step
                        }
                        if (sheenOnEnter && sheen.value < 1f) {
                            val band = size.width * 0.55f
                            val startX = -band + (size.width + band * 2f) * sheen.value
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = if (isDark) 0.06f else 0.10f),
                                        Color.Transparent,
                                    ),
                                    startX = startX,
                                    endX = startX + band,
                                )
                            )
                        }
                        // 顶边高光，比四周描边更亮。
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (isDark) 0.16f else 0.40f),
                                    Color.Transparent,
                                )
                            ),
                            start = Offset(size.width * 0.06f, 0.5.dp.toPx()),
                            end = Offset(size.width * 0.94f, 0.5.dp.toPx()),
                            strokeWidth = 0.8.dp.toPx(),
                        )
                    }
                    .border(
                        width = 0.8.dp,
                        color = onCard.copy(alpha = if (isDark) 0.10f else 0.06f),
                        shape = shape,
                    )
            )
            content(if (glassOn) cardBackdrop else null)
        }
        // 有新版本时外圈主色描边缓慢呼吸。
        if (highlighted) {
            val pulse = rememberInfiniteTransition(label = "updateBorderPulse")
            val borderAlpha by pulse.animateFloat(
                initialValue = 0.12f,
                targetValue = 0.32f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1800, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "updateBorderAlpha",
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        width = 1.dp,
                        color = NexioTheme.colorScheme.primary.copy(alpha = borderAlpha),
                        shape = shape,
                    )
            )
        }
    }
}

@Composable
private fun HeroCardFront(
    version: String,
    entry: ChangelogEntry?,
    hasUpdate: Boolean,
    checking: Boolean = false,
    glass: GlassBackdrop? = null,
    animateIn: Boolean = true,
    onOpenChangelog: () -> Unit,
    onOpenUpdate: () -> Unit,
) {
    val onCard = NexioTheme.colorScheme.onSurface
    val summary = NexioTheme.colorScheme.onSurfaceVariantSummary
    val heroNumber = majorMinorVersion(version)
    // 内容晚于卡片落定；浮层替身卡直接落到终态，避免点击瞬间重新淡入。
    val lift = remember(animateIn) { Animatable(if (animateIn) 0f else 1f) }
    LaunchedEffect(animateIn) {
        if (animateIn) {
            lift.animateTo(1f, tween(520, delayMillis = 80, easing = FastOutSlowInEasing))
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeroMonogram()
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = AboutStr.appName(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.1).sp,
                    color = onCard.copy(alpha = 0.90f),
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = displayVersion(version),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.3.sp,
                    color = summary,
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Column(
            modifier = Modifier.graphicsLayer {
                alpha = lift.value
                translationY = (1f - lift.value) * 8.dp.toPx()
            }
        ) {
            if (heroNumber != null) {
                AnimatedHeroVersion(heroNumber = heroNumber, color = onCard, animateIn = animateIn)
            } else {
                Text(
                    text = displayVersion(version),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    lineHeight = 34.sp,
                    color = onCard,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (entry != null) {
                Spacer(modifier = Modifier.height(9.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.date,
                        fontSize = 12.sp,
                        letterSpacing = 0.4.sp,
                        color = onCard.copy(alpha = 0.42f),
                        maxLines = 1,
                    )
                    if (entry.changes.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(onCard.copy(alpha = 0.22f))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AboutStr.changelogItemCount(entry.changes.size),
                            fontSize = 12.sp,
                            color = onCard.copy(alpha = 0.42f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 底部：左侧状态胶囊，右侧更新日志入口。
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UpdateStatusAction(
                hasUpdate = hasUpdate,
                checking = checking,
                glass = glass,
                onClick = onOpenUpdate,
            )
            Spacer(modifier = Modifier.weight(1f))
            ChangelogLink(onClick = onOpenChangelog)
        }
    }
}

/** 版本号逐字上浮，按 30ms 错峰；仅用于主.次版本号。 */
@Composable
private fun AnimatedHeroVersion(heroNumber: String, color: Color, animateIn: Boolean = true) {
    val chars = remember(heroNumber) { heroNumber.toList() }
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = "V ",
            fontSize = 23.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.5.sp,
            color = color.copy(alpha = 0.34f),
            modifier = Modifier.alignByBaseline(),
        )
        chars.forEachIndexed { index, ch ->
            val rise = remember(heroNumber, index, animateIn) {
                Animatable(if (animateIn) 0f else 1f)
            }
            LaunchedEffect(heroNumber, index, animateIn) {
                if (animateIn) {
                    rise.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = 440,
                            delayMillis = 120 + index * 30,
                            easing = FastOutSlowInEasing,
                        ),
                    )
                }
            }
            Text(
                text = ch.toString(),
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1.5).sp,
                color = color,
                modifier = Modifier
                    .alignByBaseline()
                    // 先按自身边界裁切，再位移形成上浮遮罩。
                    .clipToBounds()
                    .graphicsLayer {
                        translationY = (1f - rise.value) * 72.dp.toPx()
                        alpha = rise.value
                    },
            )
        }
    }
}

/** 左上角应用图标，裁成与卡片一致的连续圆角并加细描边。 */
@Composable
private fun HeroMonogram() {
    val shape = remember { ContinuousRoundedRectangle(11.dp) }
    val isDark = isAppDarkTheme()
    val outline = if (isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        NexioTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    }
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(shape)
            .border(width = 0.8.dp, color = outline, shape = shape),
    ) {
        Image(
            painter = painterResource(Res.drawable.about_app_icon),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * 正面状态胶囊，三种状态共用同一尺寸，避免检查时版式跳动。
 *
 * 发现新版本时可点击并翻到新版本日志；暂无更新 / 检查中不可点击。
 */
@Composable
private fun UpdateStatusAction(
    hasUpdate: Boolean,
    checking: Boolean,
    glass: GlassBackdrop?,
    onClick: () -> Unit,
) {
    val colorScheme = NexioTheme.colorScheme
    val isDark = isAppDarkTheme()
    val actionable = hasUpdate && !checking
    val isLightTheme = !isDark
    val tint = if (actionable) Color.White else colorScheme.onSurface.copy(alpha = 0.85f)
    val label = when {
        checking -> AboutStr.heroChecking()
        hasUpdate -> AboutStr.newVersionFound()
        else -> AboutStr.heroNoUpdate()
    }
    val containerColor = if (actionable) {
        colorScheme.primary.copy(
            alpha = AppMaterialSettings.solidSurfaceAlpha(if (isLightTheme) 0.72f else 0.62f)
        )
    } else if (NexioTheme.isDynamicColor) {
        NexioTheme.colorScheme.surfaceContainer.copy(
            alpha = AppMaterialSettings.glassSurfaceAlpha(if (isLightTheme) 0.76f else 0.84f, isLightTheme)
        )
    } else if (isLightTheme) {
        Color(0xFFFAFAFA).copy(AppMaterialSettings.glassSurfaceAlpha(0.76f, isLight = true))
    } else {
        Color(0xFF242424).copy(AppMaterialSettings.glassSurfaceAlpha(0.84f, isLight = false))
    }
    val solidSurface: DrawScope.() -> Unit = remember(containerColor) {
        { drawRect(containerColor) }
    }
    val capsule = remember { ContinuousCapsule() }
    val effectsOn = AppMaterialSettings.glassEffectsEnabled()
    val glassBlur = AppMaterialSettings.glassBlurDp()
    val glassStyle = AppMaterialSettings.chromeGlassStyle(
        base = ScheduleSoftGlassStyle,
        isDark = isDark,
        // 与顶栏按钮同一 fill：中性用 ThemeFill，有新版本用 CustomizeFill(primary)。
        fill = if (actionable) CustomizeFill(colorScheme.primary) else ThemeFill,
        tone = BrightTone,
    )
    // drawBackdrop 按引用比较 lambda，每帧新建会重录采样层。
    val effects: GlassEffectScope.() -> Unit = remember(effectsOn, glassBlur, glassStyle) {
        {
            if (effectsOn) {
                blur(glassBlur.dp.toPx())
                runtimeShaderEffect(
                    key = HeroPillGlassKey,
                    shaderString = SOFT_GLASS_LIVE_SHADER,
                    uniformShaderName = "content",
                ) {
                    applySoftGlass(style = glassStyle, width = size.width, height = size.height)
                }
            }
        }
    }
    val surfaceModifier = if (glass != null) {
        Modifier.drawBackdrop(
            backdrop = glass,
            shape = { capsule },
            effects = effects,
            layerBlock = {},
            // 开 shader 时表面交给 fill，避免底色盖住折射；无材质档必须保留容器色。
            onDrawSurface = if (effectsOn) null else solidSurface,
        )
    } else {
        Modifier
            .clip(capsule)
            .background(containerColor)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(90),
        label = "heroStatusPress",
    )

    Row(
        modifier = surfaceModifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                enabled = actionable,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatusDot(
            pulsing = checking,
            tint = when {
                actionable -> Color.White
                checking -> colorScheme.primary
                else -> colorScheme.onSurface.copy(alpha = 0.30f)
            },
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (actionable) FontWeight.Medium else FontWeight.Normal,
            color = tint,
            maxLines = 1,
        )
    }
}

/** 状态点：检查中扩散涟漪；三种状态宽度一致，避免胶囊宽度跳动。 */
@Composable
private fun StatusDot(
    pulsing: Boolean,
    tint: Color,
) {
    Box(
        modifier = Modifier.size(5.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (pulsing) {
            val transition = rememberInfiniteTransition(label = "heroStatusPulse")
            val pulse by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "heroStatusPulseRing",
            )
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .graphicsLayer {
                        val scale = 1f + pulse * 1.8f
                        scaleX = scale
                        scaleY = scale
                        alpha = (1f - pulse) * 0.42f
                    }
                    .clip(CircleShape)
                    .background(tint)
            )
        }
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(tint)
        )
    }
}

/** 底部「更新日志」入口，整块圆角区域可点击。 */
@Composable
private fun ChangelogLink(onClick: () -> Unit) {
    val summary = NexioTheme.colorScheme.onSurfaceVariantSummary
    Row(
        modifier = Modifier
            .clip(ContinuousRoundedRectangle(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = AboutStr.changelog(),
            fontSize = 13.5.sp,
            color = summary,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = NexioIcons.ChevronForward,
            contentDescription = null,
            modifier = Modifier.size(13.dp),
            tint = summary
        )
    }
}

/** 更新说明轻量清洗：去掉 Markdown 标记，列表标记换成 `·`，丢弃空行。 */
private fun prettyReleaseBody(raw: String): String =
    raw.lineSequence()
        .map { it.trim().replace("**", "") }
        .filter { it.isNotEmpty() }.joinToString("\n") { line ->
            when {
                line.startsWith("- ") || line.startsWith("* ") -> "· " + line.substring(2).trim()
                line.startsWith("#") -> line.trimStart('#').trim()
                else -> line
            }
        }
        .trim()

/** 卡片背面：新版本信息与更新说明。 */
@Composable
private fun NewVersionBack(
    release: UpdateRelease?,
    interactive: Boolean,
    onStartUpdate: () -> Unit,
) {
    val colorScheme = NexioTheme.colorScheme
    val onCard = colorScheme.onSurface
    val body = prettyReleaseBody(release?.body.orEmpty())

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, top = 20.dp)
        ) {
            Text(
                text = AboutStr.newVersionFound(),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = onCard,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = buildString {
                        append(displayVersion(release?.tagName.orEmpty()))
                        val date = release?.createdAt.orEmpty()
                        if (date.isNotBlank()) append(" · ").append(date)
                    },
                    fontSize = 12.sp,
                    letterSpacing = 0.4.sp,
                    color = onCard.copy(alpha = 0.42f),
                    maxLines = 1,
                )
                if (body.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(onCard.copy(alpha = 0.22f))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = AboutStr.changelogItemCount(body.lineSequence().count { it.isNotBlank() }),
                        fontSize = 12.sp,
                        color = onCard.copy(alpha = 0.42f),
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = body.ifEmpty { AboutStr.updateHasNoNotes() },
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = onCard.copy(alpha = 0.80f),
                    maxLines = 9,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .background(onCard.copy(alpha = 0.10f))
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    enabled = interactive,
                    onClick = onStartUpdate,
                )
                .padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = AboutStr.startDownload(),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.primary,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = NexioIcons.ChevronForward,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = colorScheme.primary
            )
        }
    }
}

