/** 应用更新页，更新能力经 UpdateController 注入。 */
package com.haooz.chedule.ui.activities

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.platform.NoopUpdateController
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.UpdateController
import com.haooz.chedule.data.platform.UpdateRelease
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.getStringOrNull
import com.haooz.chedule.data.util.isoLocalDateTimeText
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.i18n.AboutStr
import com.haooz.chedule.i18n.ChromeStr
import com.haooz.chedule.ui.activities.setting.LocalTabletSettingsPaneChrome
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.releaseNotes
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.data.ChangelogEntry
import com.haooz.chedule.ui.data.changelogData
import com.haooz.chedule.ui.glass.ScheduleSoftGlassStyle
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.ScreenCornerRadiiPx
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.chedule.uishared.resources.Res
import com.haooz.chedule.uishared.resources.about_app_icon
import com.haooz.nexioui.arrowpreference.ArrowPreference
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import com.haooz.nexioui.cardexpand.CardExpand
import com.haooz.nexioui.dropdown.computeDragTransform
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.ChevronForward
import com.haooz.nexioui.interaction.InteractiveHighlight
import com.haooz.nexioui.interaction.ProvideGlassPressLight
import com.haooz.nexioui.motion.ArcBendAxis
import com.haooz.nexioui.motion.ArcBendShape
import com.haooz.nexioui.motion.MORPH_BACKGROUND_DIM
import com.haooz.nexioui.motion.MORPH_BACKGROUND_DIM_LIGHT
import com.haooz.nexioui.motion.arcBend
import com.haooz.nexioui.motion.morphSourceExclusion
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.scrolledge.scrollEdge
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.window.isTabletWidth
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
import com.haooz.softglass.melt.glassTransform
import com.haooz.softglass.platform.isRenderEffectSupported
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.number
import org.jetbrains.compose.resources.painterResource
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

/** 相机距离（乘以 density 转成像素），越小透视越强。 */
private const val HeroFlipCamera = 40f

/**
 * 版本卡 → 日志页的两段弯曲，复用引导页的通用形变。
 */

/** 正面卡的最大弯曲幅度（相对半轴）。 */
private const val HeroChangelogFrontBend = 0.35f

/** 背面日志页的收缩基准（dp），还需按屏幕宽高比补偿。 */
private const val HeroChangelogBackCurveDp = 110f

/** 弯曲强度：两端为 0、中段最大，与下潜共用同一条 sin(πp) 时间线。 */
private fun heroFlipCurve(p: Float): Float = sin(PI.toFloat() * p)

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

/** 版本卡形变源 id：从版本卡翻进日志页拍背景快照时整块排除（含其下展开的日志卡）。 */
internal const val UPDATE_CHANGELOG_SOURCE_ID = "update-changelog-entry"

@Suppress("UnusedBoxWithConstraintsScope")
@Composable
fun UpdateSettingsScreen(
    scrollBehavior: SharedScrollBehavior? = null,
    /** 更新能力控制器；无平台实现时使用 [NoopUpdateController]。 */
    updateController: UpdateController = NoopUpdateController,
    /** 从版本卡翻进完整更新日志，由路由层在卡片位置展开整页。 */
    onOpenChangelog: (UpdateChangelogOrigin) -> Unit = {},
    /** 页面级模糊进度（dp）。 */
    pageBlur: Animatable<Float, AnimationVector1D>? = null,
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

    /** 已下载安装包的绝对路径；commonMain 无平台文件类型，以 String 传递。 */
    var downloadedFile by remember { mutableStateOf<String?>(null) }
    /** 安装器已拉起：挡住重复点击。 */
    var installing by remember { mutableStateOf(false) }

    // 底部悬浮按钮：唯一的状态源。白 → 蓝 → 褪色 → 进度长满 → 蓝，进度本身就长在按钮填充上。
    var actionStage by remember { mutableStateOf(UpdateActionStage.Check) }
    /** 蓝层浓度：0 = 白玻璃、1 = 蓝玻璃，「检查中 → 立即更新」整块渐变只动这一个值。 */
    val actionMix = remember { Animatable(0f) }
    /** 蓝层从左露出的比例：褪色由 1 收到 0，下载再由 0 涨到 1。 */
    val actionCover = remember { Animatable(1f) }
    /** 褪色走完才换成「下载中 x%」，否则倒计时会从 100% 往回跳。 */
    var downloadFadeDone by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (autoCheckUpdate) {
            val lastCheckDate = prefs.getString("last_check_date", "")
            val today = todayIsoDate()
            if (lastCheckDate != today) {
                isChecking = true
                // 失败不写当日日期与 has_update，保留旧缓存，留给下次进入/回到前台重试。
                var checkFailed = false
                val [update, release] = withContext(ioDispatcher) {
                    try {
                        updateController.checkForUpdate(effectiveDownloadSource, updateChannel)
                    } catch (e: Exception) {
                        NexioLog.e("UpdateSettings", AboutStr.checkUpdateFailed(), e)
                        checkFailed = true
                        Pair(false, null)
                    }
                }
                if (!checkFailed) {
                    hasUpdate = update
                    latestRelease = release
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
                isChecking = false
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
    // 悬浮按钮自己会避开导航栏，列表底衬同量加高，最后一张卡才不会被压在按钮下面。
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    /** 检查更新：底部按钮的主操作，成功后按钮变蓝并换成「立即更新」。 */
    fun checkUpdateNow() {
        if (actionStage == UpdateActionStage.Checking) return
        hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
        isChecking = true
        coroutineScope.launch {
            // 失败（网络/解析）不写当日日期与 has_update，保留旧缓存，提示重试。
            var checkFailed = false
            val [update, release] = withContext(ioDispatcher) {
                try {
                    updateController.checkForUpdate(effectiveDownloadSource, updateChannel)
                } catch (e: Exception) {
                    NexioLog.e("UpdateSettings", AboutStr.checkUpdateFailed(), e)
                    checkFailed = true
                    Pair(false, null)
                }
            }
            if (checkFailed) {
                isChecking = false
                showToast(AboutStr.checkUpdateFailedNetwork())
                return@launch
            }
            hasUpdate = update
            latestRelease = release
            isChecking = false
            actionStage = if (update && release != null) {
                UpdateActionStage.UpdateAvailable
            } else {
                UpdateActionStage.Check
            }
            prefs.edit {
                putBoolean("has_update", update)
                putString("last_check_date", todayIsoDate())
            }
            if (update && release != null) {
                updateController.persistRelease(release)
                updateController.rememberApkDigest(release.tagName, release.apkSha256, release.apkSize)
            } else {
                showToast(AboutStr.upToDate())
            }
        }
    }

    /**
     * 「立即更新」：褪色后进度直接长在按钮填充上，下完转「立即安装」。
     *
     * 本地已有一份校验通过的包时直接进安装，不再走网络。
     */
    fun startDownloadFromButton() {
        hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
        val tag = latestRelease?.tagName
        if (tag.isNullOrBlank()) {
            showToast(AboutStr.versionInfoNotFound())
            return
        }
        downloadFadeDone = false
        actionStage = UpdateActionStage.Downloading
        coroutineScope.launch {
            val cached = withContext(ioDispatcher) { updateController.hasValidApk(tag) }
            if (cached) {
                downloadedFile = updateController.localApkPath(tag)
                actionCover.animateTo(1f, tween(240, easing = LinearEasing))
                actionStage = UpdateActionStage.Install
                return@launch
            }
            // 缓存里可能没有下载地址（release 先建、APK 后传），resolveApkUrl 会回源补齐。
            val apkUrl = withContext(ioDispatcher) {
                updateController.resolveApkUrl(tag, effectiveDownloadSource, updateChannel)
            }
            if (apkUrl.isNullOrBlank()) {
                showToast(AboutStr.getDownloadUrlFailedSettings(), longDuration = true)
                actionStage = UpdateActionStage.UpdateAvailable
                return@launch
            }
            try {
                val file = updateController.downloadApk(apkUrl, tag) { progress ->
                    // 回调节奏不匀，用短补间跟随；填充始终等于真实下载比例。
                    coroutineScope.launch {
                        actionCover.animateTo(progress.coerceIn(0f, 1f), tween(200, easing = LinearEasing))
                    }
                }
                downloadedFile = file
                actionCover.animateTo(1f, tween(320, easing = LinearEasing))
                actionStage = UpdateActionStage.Install
            } catch (e: Exception) {
                showToast(AboutStr.downloadFailedN(e.message), longDuration = true)
                actionStage = UpdateActionStage.UpdateAvailable
            }
        }
    }

    /** 「立即安装」：真实态交给系统安装器；演示态只回到起点再走一遍。 */
    fun installFromButton() {
        hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
        if (installing) return
        val file = downloadedFile
        if (file == null) {
            showToast(AboutStr.versionInfoNotFound())
            return
        }
        installing = true
        updateController.installApk(
            apkPath = file,
            onInstallingChanged = {},
            onFinished = {
                // 静默安装完成或系统安装器已拉起：按钮回到初始态，避免连点重复拉安装器。
                installing = false
                downloadedFile = null
                actionStage = UpdateActionStage.Check
            },
        )
    }

    // 变蓝只动浓度（整块渐变）；褪色与下载进度动露出比例（右→左收、左→右长满）。
    LaunchedEffect(actionStage) {
        when (actionStage) {
            UpdateActionStage.Check,
            UpdateActionStage.Checking,
            -> actionMix.animateTo(0f, tween(320, easing = FastOutSlowInEasing))
            UpdateActionStage.UpdateAvailable -> {
                actionMix.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
                // 下载失败退回这里时填充要补满，否则按钮停在灰白段。
                actionCover.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
                downloadFadeDone = false
            }
            UpdateActionStage.Install -> {
                actionMix.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
                actionCover.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
            }
            UpdateActionStage.Downloading -> {
                // 手快时变蓝可能还没走完，先补齐，避免褪色途中浓度还在爬。
                launch { actionMix.animateTo(1f, tween(180, easing = LinearEasing)) }
                actionCover.animateTo(0f, tween(460, easing = FastOutSlowInEasing))
                // 进度由下载回调推进；这里只负责把填充清零。
                downloadFadeDone = true
            }
        }
    }
    val heroEntry = remember(currentVersion) { changelogFor(currentVersion) }
    /** 有新版本、已拿到 release 且不在检查中。 */
    val heroHasUpdate = hasUpdate && latestRelease != null && !isChecking
    /** 版本卡矩形：点「更新日志」时交给路由层，从这张卡原位展开整页。 */
    val heroRectRef = remember { HeroRectRef() }
    /** 版本卡下面那张日志卡的内容；演示阶段用示例日志，真实态优先解析 release 正文。 */
    val changelogCard = remember(heroEntry, latestRelease) {
        changelogCardContent(heroEntry, latestRelease)
    }
    Scaffold(
        topBar = {}
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
        ) {
            // 底部按钮是玻璃，但它也在这一页里：直接拿整页的采样层会把自己上一帧的像素吸进去。
            // 所以列表单独录一层，按钮在层外采样——层里只有列表，不存在自采样。
            val actionBackdrop = rememberLayerBackdrop()
            val actionGlassOn = !AppMaterialSettings.isNoneTier()
            val listState = rememberLazyListState()
            // 层里只有日志列表：内容变化只来自滚动与日志本身，静止时重录等于让按钮玻璃空转重画
            val actionMustRecord: () -> Boolean = remember(listState) {
                var lastIndex = -1
                var lastOffset = -1
                {
                    val index = listState.firstVisibleItemIndex
                    val offset = listState.firstVisibleItemScrollOffset
                    val moved = index != lastIndex || offset != lastOffset
                    lastIndex = index
                    lastOffset = offset
                    moved
                }
            }
            // 只模糊列表这层；日志页形变层与顶栏各自绘制。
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
                // 采样层里要有页面底色：按钮底下大多是没卡片的空白，不铺底玻璃就采到「空」。
                Box(
                    modifier = Modifier.fillMaxSize().then(
                        if (actionGlassOn) {
                            Modifier.layerBackdrop(
                                actionBackdrop,
                                recordKey = changelogCard,
                                mustRecord = actionMustRecord,
                            )
                        } else {
                            Modifier
                        }
                    )
                ) {
                    if (actionGlassOn) {
                        Box(Modifier.fillMaxSize().background(NexioTheme.colorScheme.surface))
                    }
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
                            // 给悬浮按钮（50dp + 30dp 底距 + 导航栏）留出高度，滚到底不被压住。
                            bottom = 60.dp + 50.dp + 20.dp + navBarBottom
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "hero") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .morphSourceExclusion(UPDATE_CHANGELOG_SOURCE_ID)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                HeroCardPlaceholder(
                                    version = currentVersion,
                                    entry = heroEntry,
                                    hasUpdate = heroHasUpdate,
                                    checking = isChecking,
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
                                    )
                                }

                                // 检查到新版本后，更新日志紧跟在版本卡下面展开，复用 CardExpand（高度 spring + 模糊散尽）。
                                CardExpand(visible = heroHasUpdate && changelogCard != null) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        changelogCard?.let { content -> ChangelogCard(content = content) }
                                    }
                                }
                            }
                        }

                        // 前往应用商店更新放在最后。
                        if (updateController.canOpenAppStore) {
                            item(key = "store") {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    insideMargin = PaddingValues(0.dp)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        // 应用商店更新：仅 Android 支持，与 Release 下载链路并存。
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
            }

            // 底部悬浮按钮：在列表之外，不参与内容层模糊。
            UpdateActionButton(
                stage = actionStage,
                mix = { actionMix.value },
                cover = { actionCover.value },
                backdrop = if (actionGlassOn) actionBackdrop else null,
                fading = actionStage == UpdateActionStage.Downloading && !downloadFadeDone,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = tabletHorizontalPadding + 16.dp,
                        end = tabletHorizontalPadding + 16.dp,
                    )
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp),
                onClick = {
                    when (actionStage) {
                        UpdateActionStage.Check -> checkUpdateNow()
                        UpdateActionStage.UpdateAvailable -> startDownloadFromButton()
                        UpdateActionStage.Install -> installFromButton()
                        // 检查中 / 下载中不可打断。
                        UpdateActionStage.Checking,
                        UpdateActionStage.Downloading,
                        -> Unit
                    }
                },
            )
        }
    }
}

/** 底部悬浮按钮的五个阶段；只有 Check / UpdateAvailable / Install 可点。 */
private enum class UpdateActionStage { Check, Checking, UpdateAvailable, Downloading, Install }

/** 玻璃采样层的 shader 通道 key。 */
private const val UpdateActionGlassKey = "NexioUpdateActionButton"

/** 未填充那一段灰白的不透明度：留一丝底色，别糊成死白。 */
private const val UpdateActionTrackAlpha = 0.94f

/**
 * 更新页底部悬浮主按钮：胶囊 50dp，单层柔光玻璃，投影由玻璃自绘。
 *
 * [mix] 蓝色浓度：0 白 → 1 蓝，整块渐变（[UpdateActionStage.Checking] → 立即更新）。
 * [cover] 蓝色从左铺开的比例：点「立即更新」先 1→0 褪成灰白，再 0→1 长满作下载进度。
 * 未覆盖段在玻璃上补灰白；文字画两遍，白字按 [cover] 裁切、透明度跟 [mix]。
 */
@Composable
private fun UpdateActionButton(
    stage: UpdateActionStage,
    mix: () -> Float,
    cover: () -> Float,
    backdrop: GlassBackdrop?,
    modifier: Modifier = Modifier,
    /** 正在褪色：文案仍是「立即更新」，等填充归零才开始报百分比。 */
    fading: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = remember { ContinuousCapsule() }
    val isDark = isAppDarkTheme()
    val blue = NexioTheme.colorScheme.primary
    // 百分比只在整数位变化时重组文案；进度曲线本身不进组合
    val percent = remember {
        derivedStateOf { (cover().coerceIn(0f, 1f) * 100f).roundToInt() }
    }
    val label = when (stage) {
        UpdateActionStage.Check -> AboutStr.checkForUpdates()
        UpdateActionStage.Checking -> AboutStr.heroChecking()
        UpdateActionStage.UpdateAvailable -> AboutStr.updateNow()
        UpdateActionStage.Downloading -> if (fading) {
            AboutStr.updateNow()
        } else {
            AboutStr.downloadingPercent(percent.value)
        }
        UpdateActionStage.Install -> AboutStr.installNow()
    }
    val enabled = stage == UpdateActionStage.Check ||
        stage == UpdateActionStage.UpdateAvailable ||
        stage == UpdateActionStage.Install
    val interactionSource = remember { MutableInteractionSource() }
    // 按压跟手：与 nexioui TextButton 同一套（按下微放大、拖动沿方向拉伸、位移带 tanh 阻尼）。
    val animationScope = rememberCoroutineScope()
    val effectsOn = AppMaterialSettings.glassEffectsEnabled()
    val highlight = remember(animationScope, backdrop) {
        InteractiveHighlight(
            animationScope = animationScope,
            isDark = { isDark },
            useGlassLight = { AppMaterialSettings.glassEffectsEnabled() && backdrop != null },
        )
    }
    val glassBlurDp = AppMaterialSettings.glassBlurDp()
    // 深浅色各配一套：浅色是「开始使用」的白，深色不能还压白玻璃（会糊成脏灰），走深面 + 白字。
    val idleFill = if (isDark) Color(0xFF2E2E32) else Color.White
    // 蓝色走玻璃填充色：整块渐变时颜色本身经过玻璃着色，边上那圈材质光不会丢。
    val glassStyle = AppMaterialSettings.chromeGlassStyle(
        base = ScheduleSoftGlassStyle,
        isDark = isDark,
        fill = CustomizeFill(idleFill),
        tone = BrightTone,
    )
    // drawBackdrop 按引用比较 lambda，每帧新建会重录采样层；蓝色浓度 mix 在绘制期插值进 style。
    val glassEffects: GlassEffectScope.() -> Unit = remember(effectsOn, glassBlurDp, glassStyle, blue, idleFill) {
        {
            if (effectsOn) {
                blur(glassBlurDp.dp.toPx())
                runtimeShaderEffect(
                    key = UpdateActionGlassKey,
                    shaderString = SOFT_GLASS_LIVE_SHADER,
                    uniformShaderName = "content",
                ) {
                    val m = mix().coerceIn(0f, 1f)
                    applySoftGlass(
                        style = if (m <= 0f) {
                            glassStyle
                        } else {
                            glassStyle.copy(fill = CustomizeFill(lerp(idleFill, blue, m)))
                        },
                        width = size.width,
                        height = size.height,
                    )
                }
            }
        }
    }
    // 只有「还没被蓝色填到的那一段」画在玻璃之上，是灰白；蓝色部分是玻璃本色，不额外盖东西。
    // 没填到的那段比页面底色压暗一档：蓝条压上去才有厚度，不至于跟白底糊在一起。
    val trackColor = if (isDark) Color(0xFF34343A) else Color(0xFFE0E3E8)
    val surface: DrawScope.() -> Unit = remember(effectsOn, trackColor, blue, idleFill) {
        {
            val m = mix().coerceIn(0f, 1f)
            val c = cover().coerceIn(0f, 1f)
            // 无材质档没有 shader 底色，这里补一层，否则会透出背景。
            if (!effectsOn) drawRect(lerp(idleFill, blue, m))
            if (c < 0.999f) {
                clipRect(left = size.width * c) {
                    drawRect(trackColor, alpha = UpdateActionTrackAlpha)
                }
            }
        }
    }
    val glassModifier = if (backdrop != null) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = glassEffects,
            layerBlock = {},
            onDrawSurface = surface,
            melt = effectsOn,
        )
    } else {
        Modifier.clip(shape).drawBehind { surface() }
    }
    val measurer = rememberTextMeasurer()
    val baseTextStyle = LocalTextStyle.current
    val textStyle = remember(baseTextStyle) {
        baseTextStyle.merge(TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Medium))
    }
    val textLayout = remember(label, textStyle) {
        measurer.measure(AnnotatedString(label), textStyle, maxLines = 1)
    }
    ProvideGlassPressLight(highlight) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                // 与引导页「开始使用」同高：50dp 写死，文案 17sp 单行算得下。
                .height(50.dp)
                .glassTransform {
                    // 长条必须传 shapeAspectRatio = 1f，否则纵向拉伸会被比例惩罚吃掉。
                    clip = false
                    val drag = computeDragTransform(
                        width = size.width,
                        height = size.height,
                        fraction = 1f,
                        pressProgress = highlight.pressProgress,
                        offset = highlight.offset,
                        shapeAspectRatio = 1f,
                    )
                    scaleX = drag.scaleX
                    scaleY = drag.scaleY
                    translationX = drag.translationX
                    translationY = drag.translationY
                }
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                )
                // 文案是画出来的，没有 Text 节点，读屏要靠这里补。
                .semantics {
                    contentDescription = label
                    role = Role.Button
                },
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .then(glassModifier)
                    // 光斑画在玻璃之上，手势只观察不消费，点击仍归外层 clickable。
                    .then(highlight.modifier)
                    .then(if (enabled) highlight.gestureModifier else Modifier)
            )
            Box(
                Modifier
                    .matchParentSize()
                    .drawBehind {
                        val topLeft = Offset(
                            x = (size.width - textLayout.size.width) / 2f,
                            y = (size.height - textLayout.size.height) / 2f,
                        )
                        drawText(textLayout, color = if (isDark) Color.White else Color(0xFF000000), topLeft = topLeft)
                        val c = cover().coerceIn(0f, 1f)
                        val m = mix().coerceIn(0f, 1f)
                        clipRect(right = size.width * c) {
                            drawText(textLayout, color = Color.White.copy(alpha = m), topLeft = topLeft)
                        }
                    },
            )
        }
    }
}

/** 列表中的版本卡：只画正面并接收点击。 */
@Composable
private fun HeroCardPlaceholder(
    version: String,
    entry: ChangelogEntry?,
    hasUpdate: Boolean,
    checking: Boolean,
    onBoundsChanged: (Rect) -> Unit,
    onOpenChangelog: () -> Unit,
) {
    // 首帧轻微抬起，仅动内层，外层矩形保持稳定。
    val enter = rememberCardEnter()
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
                .cardEnterLayer(enter.value)
        ) {
            HeroCardFace(sheenOnEnter = true, highlighted = hasUpdate) { glass ->
                HeroCardFront(
                    version = version,
                    entry = entry,
                    hasUpdate = hasUpdate,
                    checking = checking,
                    glass = glass,
                    onOpenChangelog = onOpenChangelog,
                )
            }
        }
    }
}

/** 版本卡进场：520ms 淡入，同时上抬 6dp、0.99→1 回正。 */
@Composable
private fun rememberCardEnter(animateIn: Boolean = true): Animatable<Float, AnimationVector1D> {
    val enter = remember { Animatable(if (animateIn) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animateIn) enter.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }
    return enter
}

/** 把 [rememberCardEnter] 的进度落到图层上；日志卡的展开由 `CardExpand` 负责。 */
private fun Modifier.cardEnterLayer(progress: Float): Modifier = graphicsLayer {
    alpha = progress
    translationY = (1f - progress) * 6.dp.toPx()
    val scale = 0.99f + 0.01f * progress
    scaleX = scale
    scaleY = scale
}

/** 版本卡下面那张日志卡的内容：版本号、日期、逐条说明。 */
private data class ChangelogCardContent(
    val version: String,
    val date: String,
    val items: List<String>,
)

/**
 * 日志卡取数：优先解析 release 正文（Gitee 纯文本 / GitHub Markdown），
 * body 为空时才退回本地 changelogData。
 */
private fun changelogCardContent(
    entry: ChangelogEntry?,
    release: UpdateRelease?,
): ChangelogCardContent? {
    val notes = releaseNotes(release?.body.orEmpty())
    if (notes.isNotEmpty()) {
        return ChangelogCardContent(
            version = release?.tagName.orEmpty(),
            // created_at 带时区偏移（Gitee 为 +08:00），换算成系统本地时间。
            date = isoLocalDateTimeText(release?.createdAt.orEmpty()).orEmpty(),
            items = notes,
        )
    }
    return entry?.let {
        ChangelogCardContent(it.version, it.date, it.changes.map { change -> change() })
    }
}

/** 版本卡下面那张更新日志卡。 */
@Composable
private fun ChangelogCard(content: ChangelogCardContent) {
    val onCard = NexioTheme.colorScheme.onSurface
    val summary = NexioTheme.colorScheme.onSurfaceVariantSummary
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayVersion(content.version),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.1).sp,
                    color = onCard,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = content.date,
                    fontSize = 12.sp,
                    letterSpacing = 0.3.sp,
                    color = summary,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.height(13.dp))
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                content.items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(summary.copy(alpha = 0.5f))
                        )
                        Spacer(modifier = Modifier.width(9.dp))
                        Text(
                            text = item,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = onCard.copy(alpha = 0.88f),
                        )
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
    onClose: () -> Unit,
) {
    val cardRect = origin.rect
    val densityScope = LocalDensity.current
    val screenCorners = rememberScreenCornerRadiiPx()
    val maxCurvePx = with(densityScope) { HeroChangelogBackCurveDp.dp.toPx() }
    val frontCardGone by remember { derivedStateOf { flip() >= 0.5f } }
    // 与其它形变页一致：深色用 0xFF2C2C2C。
    val dimDark = isAppDarkTheme()
    val dimColor = if (dimDark) ComposeColor(0xFF2C2C2C) else ComposeColor.Black
    val dimMax = if (dimDark) MORPH_BACKGROUND_DIM else MORPH_BACKGROUND_DIM_LIGHT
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
        val cardHeightDp = with(densityScope) { cardHeight.toDp() }
        val revealShape = remember(cardWidth, cardHeight, screenWidth, screenCorners) {
            ChangelogRevealShape(grow, cardWidth, cardHeight, screenWidth, screenCorners)
        }

        // 背景压暗随翻转加深，并拦截更新页的点击。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = (flip() * dimMax).coerceIn(0f, dimMax) }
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
            val borderPulse = pulse.animateFloat(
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
                    // 无限呼吸只在绘制期读：alpha 作用在仅含描边的空盒上，与直接改描边色等价
                    .graphicsLayer { alpha = borderPulse.value / 0.32f }
                    .border(
                        width = 1.dp,
                        color = NexioTheme.colorScheme.primary.copy(alpha = 0.32f),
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

        // 底部：左侧状态胶囊（纯状态，不可点），右侧更新日志入口（跳转整页）。
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UpdateStatusAction(
                hasUpdate = hasUpdate,
                checking = checking,
                glass = glass,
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
 * 正面状态胶囊：发现新版本 / 检查中 / 暂无更新，三态同尺寸，避免版式跳动。
 *
 * 纯状态展示，不接收点击；跳日志页走右侧 [ChangelogLink]。
 */
@Composable
private fun UpdateStatusAction(
    hasUpdate: Boolean,
    checking: Boolean,
    glass: GlassBackdrop?,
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
    Row(
        modifier = surfaceModifier.padding(horizontal = 18.dp, vertical = 8.dp),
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
