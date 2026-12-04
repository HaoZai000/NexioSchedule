package com.haooz.chedule.ui.activities

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.platform.DiagnosticRecorder
import com.haooz.chedule.data.platform.NoopDiagnosticRecorder
import com.haooz.chedule.data.platform.PrivacyConsent
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.i18n.AboutStr
import com.haooz.chedule.i18n.AppLanguage
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.LanguagePref
import com.haooz.chedule.i18n.LanguageStore
import com.haooz.chedule.ui.basic.OverlayDropdownMenu
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.effects.miuix.rememberBlurBackdrop
import com.haooz.chedule.ui.navigation.AppRoute
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.LocalContentFrozen
import com.haooz.chedule.ui.utils.LocalNativeDocumentChrome
import com.haooz.chedule.ui.utils.LocalPageVisible
import com.haooz.chedule.ui.utils.hostVerticalBarEdge
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.uishared.resources.Res
import com.haooz.chedule.uishared.resources.ic_gitee
import com.haooz.chedule.uishared.resources.ic_github
import com.haooz.nexioui.arrowpreference.ArrowPreference
import com.haooz.nexioui.background.BgEffectBackground
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import com.haooz.nexioui.cardexpand.CardExpand
import com.haooz.nexioui.dropdown.DropdownDefaults
import com.haooz.nexioui.dropdown.DropdownEntry
import com.haooz.nexioui.dropdown.DropdownItem
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.ChevronBackward
import com.haooz.nexioui.icon.extended.ChevronForward
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.progressiveblurtopbar.ProgressiveBlurTopBar
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.CollapsibleTopAppBar
import com.haooz.nexioui.topappbar.rememberSharedScrollBehavior
import com.haooz.nexioui.topbarmaterial.rememberTopBarMaterialState
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.nexioui.scrolledge.scrollEdge
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.graphics.BlendMode as ComposeBlendMode
import com.haooz.softglass.backdrop.backdrops.layerBackdrop as liquidGlassLayerBackdrop

/** 顶部留白高度（图标/名称/版本号区域下方） */
private val LogoSpacerHeight = 340.dp

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    liquidGlassBackdrop: com.haooz.softglass.backdrop.backdrops.LayerBackdrop,
    embedded: Boolean = false,
    /** 弹窗的玻璃采样层：内嵌时传全屏层，使弹窗能采样到左侧内容 */
    dialogBackdrop: GlassBackdrop? = null,
    /** 打开开源协议 / 隐私政策，由宿主决定跳转方式。 */
    onNavigate: (AppRoute) -> Unit = {},
    /** 应用版本号（宿主从 packageManager 取）；桌面/iOS 用各自来源 */
    appVersion: String = AboutStr.unknownVersion(),
    /** 应用名 */
    appName: String = AboutStr.appName(),
    /** 应用图标（已裁边的 ImageBitmap）；null 不显示（回退为首字母文本） */
    appIcon: ImageBitmap? = null,
    /** 撤回隐私同意后退出应用（Android = activity.finishAffinity）；桌面/iOS 空实现 */
    onExitApp: () -> Unit = {},
    /** 诊断录制控制器（Android = CrashLogHelper 包装）；桌面/iOS 用 NoopDiagnosticRecorder */
    diagnosticRecorder: DiagnosticRecorder = NoopDiagnosticRecorder,
    appIconShape: Shape = RectangleShape,
) {
    // Embedded panes keep their own chrome even when an ancestor has a native page.
    val nativeChrome = LocalNativeDocumentChrome.current.takeUnless { embedded }
    val nativeBarInset = (nativeChrome?.barInset ?: 0.0).dp
    val tintArgb = NexioTheme.colorScheme.primary.toArgb().toLong()
    SideEffect {
        nativeChrome?.title = AboutStr.aboutApp()
        nativeChrome?.tintArgb = tintArgb
    }

    // 弹窗默认跟随自身玻璃层；内嵌时由外层指定全屏层
    val dialogGlass: GlassBackdrop = dialogBackdrop ?: liquidGlassBackdrop
    val hapticFeedback = LocalHapticFeedback.current
    val scrollBehavior = rememberSharedScrollBehavior()
    val uriHandler = LocalUriHandler.current
    val isInDark = isAppDarkTheme()
    val layoutDirection = LocalLayoutDirection.current
    val isTablet = isTabletWidth()
    val tabletHorizontalPadding = if (isTablet) 4.dp else 0.dp

    val backdrop = rememberBlurBackdrop()
    // 无材质档玻璃全关：卡片退回标准实色，纹理模糊一并停用（采样层此时没挂，采不到东西）
    val noneTier = AppMaterialSettings.isNoneTier()
    val glassCards = backdrop != null && !noneTier
    val lazyListState = rememberLazyListState()
    val uiScope = rememberCoroutineScope()
    var recordingActive by remember { mutableStateOf(diagnosticRecorder.isRecording) }
    var canShareRecording by remember { mutableStateOf(diagnosticRecorder.hasReadyRecording) }
    var recordingElapsedSec by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var exportingCrashLog by remember { mutableStateOf(false) }

    // 恢复上次被中断的录制：Application 启动已在后台做，这里兜底等待一次再读状态
    // （ensureRecovered 是磁盘恢复，保持在 IO 调度器上；commonMain 无 Dispatchers.IO，用 :core 的 ioDispatcher）
    LaunchedEffect(Unit) {
        withContext(ioDispatcher) {
            diagnosticRecorder.ensureRecovered()
        }
        recordingActive = diagnosticRecorder.isRecording
        canShareRecording = diagnosticRecorder.hasReadyRecording
        recordingElapsedSec = (diagnosticRecorder.recordingElapsedMs() / 1000L).toInt()
    }

    // 录制倒计时；到 30 分钟自动结束并点亮分享
    LaunchedEffect(recordingActive) {
        if (!recordingActive) return@LaunchedEffect
        while (recordingActive) {
            diagnosticRecorder.ensureRecordingNotExpired()
            recordingActive = diagnosticRecorder.isRecording
            canShareRecording = diagnosticRecorder.hasReadyRecording
            recordingElapsedSec = (diagnosticRecorder.recordingElapsedMs() / 1000L).toInt()
            if (!diagnosticRecorder.isRecording) break
            kotlinx.coroutines.delay(1000.milliseconds)
        }
        canShareRecording = diagnosticRecorder.hasReadyRecording
    }

    // 顶部留白高度：spacer 与滚动进度共用同一个来源，别再两处各写一个 340
    val logoSpacerHeightPx = with(LocalDensity.current) { LogoSpacerHeight.toPx() }
    val scrollProgress by remember(lazyListState, logoSpacerHeightPx) {
        derivedStateOf {
            if (lazyListState.firstVisibleItemIndex > 0) {
                1f
            } else {
                // 只读 index + offset 两个 Int：读 layoutInfo 会在每次滚动时拉一份可见项列表，
                // 而首项恒为 logoSpacer，分母本身就是常量
                (lazyListState.firstVisibleItemScrollOffset / logoSpacerHeightPx).coerceIn(0f, 1f)
            }
        }
    }
    
    // 背景动效常开（没有任何入口会关它），但被上层页面盖住时必须停：动画循环不受 skipDrawWhen 约束。
    // 用 mutableStateOf 只会让 BgEffectBackground 的 LaunchedEffect key 与每次读取都多一层快照开销
    // 转场滑动期间也停：这层在搬位，流光继续逐帧重绘只会和滑动抢帧，落定后相位接着走。
    val dynamicBackground = LocalPageVisible.current && !LocalContentFrozen.current
    var showRepoDialog by remember { mutableStateOf(false) }
    var showRevokeDialog by remember { mutableStateOf(false) }

    val logoBlend = remember(isInDark) {
        if (isInDark) {
            listOf(
                BlendColorEntry(Color(0xe6a1a1a1), BlurBlendMode.ColorDodge),
                BlendColorEntry(Color(0x4de6e6e6), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af500), BlurBlendMode.Lab),
            )
        } else {
            listOf(
                BlendColorEntry(Color(0xcc4a4a4a), BlurBlendMode.ColorBurn),
                BlendColorEntry(Color(0xff4f4f4f), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af200), BlurBlendMode.Lab),
            )
        }
    }

    val cardBlend = remember(isInDark) {
        if (isInDark) {
            listOf(
                BlendColorEntry(Color(0x4DA9A9A9), BlurBlendMode.Luminosity),
                BlendColorEntry(Color(0x1A9C9C9C), BlurBlendMode.PlusDarker),
            )
        } else {
            listOf(
                BlendColorEntry(Color(0x340034F9), BlurBlendMode.Overlay),
                BlendColorEntry(Color(0xB3FFFFFF), BlurBlendMode.HardLight),
            )
        }
    }

    // 材质出现时机与全站统一（滚过 10dp）；那套 340dp 进度只留给背景动效
    val material = rememberTopBarMaterialState(scrollBehavior)
    Scaffold(
        modifier = Modifier.consumeWindowInsets(PaddingValues(top = nativeBarInset)),
        topBar = {
            // 内嵌到 pad 设置页右栏时，About 仍自绘顶栏糊层/遮罩/标题，仅隐藏返回按钮
            ProgressiveBlurTopBar(
                backdrop = liquidGlassBackdrop,
                topInsetAdjustment = nativeBarInset,
                noTopStatusBar = hostVerticalBarEdge(),
                // 无材质档没有模糊层：遮罩跟着返回按钮的材质一起出现
                maskAlpha = material.alpha,
            ) {
                CollapsibleTopAppBar(
                    title = AboutStr.aboutApp(),
                    largeTitle = AboutStr.aboutApp(),
                    showLargeTitle = false,
                    showSmallTitle = scrollProgress > 0.5f,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                    scrollBehavior = scrollBehavior,
                    materialState = material,
                    contentPadding = {},
                    startAction = if (embedded || nativeChrome != null) null else { backdropAlpha, shadowAlpha ->
                        IconButton(
                            onClick = { onBack() },
                            backdrop = liquidGlassBackdrop,
                            icon = NexioIcons.ChevronBackward,
                            contentDescription = CommonStr.back(),
                            performHapticFeedback = false,
                            iconSize = 24.dp,
                            iconOffset = DpOffset(x = (-2).dp, y = 0.dp),
                            backdropAlpha = backdropAlpha,
                            shadowAlpha = shadowAlpha,
                        )
                    },
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NexioTheme.colorScheme.background)
                .then(
                    // 无材质档：玻璃全关，采样录屏层不挂。
                    // 背景动效逐帧改像素，可见时照旧逐帧重录；被盖住时动效已停，
                    // 必须停止重录——内容版本一变就触发它自己的玻璃重画，整页会被带着空转。
                    if (noneTier) Modifier
                    else Modifier.liquidGlassLayerBackdrop(
                        liquidGlassBackdrop,
                        recordKey = true,
                        mustRecord = { dynamicBackground },
                    )
                )
        ) {
            BgEffectBackground(
                dynamicBackground = dynamicBackground,
                isDark = isInDark,
                isFullSize = true,
                modifier = Modifier.fillMaxSize(),
                // 背景特效采的是内容模糊录屏层，无材质档一并停录
                bgModifier = if (backdrop != null && !noneTier) {
                    Modifier.layerBackdrop(backdrop)
                } else Modifier,
                alpha = { 1f - scrollProgress },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = innerPadding.calculateTopPadding() + 72.dp,
                            start = innerPadding.calculateStartPadding(layoutDirection),
                            end = innerPadding.calculateEndPadding(layoutDirection),
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // 应用图标由宿主注入（Android 宿主负责 drawable→Bitmap→裁边→ImageBitmap）；
                    // null 时回退为首字母文本
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(100.dp)
                            .graphicsLayer {
                                val iconProgress =
                                    ((scrollProgress - 0.35f) / 0.15f).coerceIn(0f, 1f)
                                alpha = 1 - iconProgress
                                scaleX = 1 - (iconProgress * 0.05f)
                                scaleY = 1 - (iconProgress * 0.05f)
                            }
                    ) {
                        if (appIcon != null) {
                            Image(
                                bitmap = appIcon,
                                contentDescription = null,
                                modifier = Modifier.size(88.dp).clip(appIconShape),
                            )
                        } else {
                            Text(
                                text = appName.take(1),
                                color = NexioTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 42.sp,
                            )
                        }
                    }
                    Text(
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 5.dp)
                            .graphicsLayer {
                                val nameProgress =
                                    ((scrollProgress - 0.20f) / 0.15f).coerceIn(0f, 1f)
                                alpha = 1 - nameProgress
                                scaleX = 1 - (nameProgress * 0.05f)
                                scaleY = 1 - (nameProgress * 0.05f)
                            }
                            .then(
                                if (glassCards) {
                                    Modifier.textureBlur(
                                        backdrop = backdrop,
                                        shape = ContinuousRoundedRectangle(16.dp),
                                        blurRadius = 150f,
                                        colors = BlurDefaults.blurColors(blendColors = logoBlend),
                                        contentBlendMode = ComposeBlendMode.DstIn,
                                    )
                                } else {
                                    Modifier
                                },
                            ),
                        text = appName,
                        color = NexioTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        fontSize = 35.sp,
                    )
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val verProgress =
                                    ((scrollProgress - 0.05f) / 0.15f).coerceIn(0f, 1f)
                                alpha = 1 - verProgress
                                scaleX = 1 - (verProgress * 0.05f)
                                scaleY = 1 - (verProgress * 0.05f)
                            },
                        color = NexioTheme.colorScheme.onSurfaceVariantSummary,
                        text = "v$appVersion",
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                }

                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .scrollEdge(lazyListState, scrollBehavior)
                        .scrollEndHaptic(
                            hapticFeedbackType = HapticFeedbackType.TextHandleMove
                        )
                        .then(
                            Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                        ),
                    contentPadding = PaddingValues(
                        top = innerPadding.calculateTopPadding() +
                                if (WindowInsets.statusBars.asPaddingValues()
                                        .calculateTopPadding() - nativeBarInset > 0.dp
                                ) (-8).dp else (-20).dp,
                        start = innerPadding.calculateStartPadding(layoutDirection) + tabletHorizontalPadding,
                        end = innerPadding.calculateEndPadding(layoutDirection) + tabletHorizontalPadding,
                    ),
                ) {
                    item(key = "logoSpacer") {
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(LogoSpacerHeight),
                        )
                    }
                    item(key = "about") {
                        Card(
                            modifier = Modifier
                                .padding(start = 16.dp, end = 16.dp, top = 16.dp)
                                .then(
                                    if (glassCards) {
                                        Modifier.textureBlur(
                                            backdrop = backdrop,
                                            shape = ContinuousRoundedRectangle(20.dp),
                                            blurRadius = 60f,
                                            colors = BlurDefaults.blurColors(blendColors = cardBlend),
                                        )
                                    } else {
                                        Modifier
                                    },
                                ),
                            colors = if (glassCards) {
                                CardDefaults.defaultColors(Color.Transparent, Color.Transparent)
                            } else {
                                // 无材质档：卡片标准实色
                                CardDefaults.defaultColors()
                            },
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // 直接读 AppLanguage 的快照状态：切换后本行的选中态即时刷新
                                val languagePref = AppLanguage.pref
                                val languageEntry = DropdownEntry(
                                    items = listOf(
                                        DropdownItem(
                                            text = CommonStr.followSystem(),
                                            selected = languagePref == LanguagePref.SYSTEM,
                                            onClick = {
                                                AppLanguage.set(LanguagePref.SYSTEM)
                                                LanguageStore.save(LanguagePref.SYSTEM)
                                            }
                                        ),
                                        DropdownItem(
                                            text = CommonStr.simplifiedChinese(),
                                            selected = languagePref == LanguagePref.ZH,
                                            onClick = {
                                                AppLanguage.set(LanguagePref.ZH)
                                                LanguageStore.save(LanguagePref.ZH)
                                            }
                                        ),
                                        DropdownItem(
                                            text = CommonStr.traditionalChineseTw(),
                                            selected = languagePref == LanguagePref.ZH_TW,
                                            onClick = {
                                                AppLanguage.set(LanguagePref.ZH_TW)
                                                LanguageStore.save(LanguagePref.ZH_TW)
                                            }
                                        ),
                                        DropdownItem(
                                            text = CommonStr.traditionalChineseHk(),
                                            selected = languagePref == LanguagePref.ZH_HK,
                                            onClick = {
                                                AppLanguage.set(LanguagePref.ZH_HK)
                                                LanguageStore.save(LanguagePref.ZH_HK)
                                            }
                                        ),
                                        DropdownItem(
                                            text = CommonStr.japanese(),
                                            selected = languagePref == LanguagePref.JA,
                                            onClick = {
                                                AppLanguage.set(LanguagePref.JA)
                                                LanguageStore.save(LanguagePref.JA)
                                            }
                                        ),
                                        DropdownItem(
                                            text = CommonStr.english(),
                                            selected = languagePref == LanguagePref.EN,
                                            onClick = {
                                                AppLanguage.set(LanguagePref.EN)
                                                LanguageStore.save(LanguagePref.EN)
                                            }
                                        ),
                                    )
                                )
                                OverlayDropdownMenu(
                                    title = CommonStr.appLanguage(),
                                    entry = languageEntry,
                                    collapseOnSelection = true,
                                    liquidGlassBackdrop = dialogGlass,
                                    dropdownColors = DropdownDefaults.dropdownColors(
                                        containerColor = Color.Transparent,
                                        selectedContainerColor = Color.Transparent,
                                    ),
                                )
                                ArrowPreference(
                                    title = AboutStr.projectRepo(),
                                    onClick = {
                                        showRepoDialog = true
                                    }
                                )
                                ArrowPreference(
                                    title = AboutStr.license(),
                                    endActions = {
                                        Text(
                                            text = "AGPL-3.0",
                                            fontSize = 14.5.sp,
                                            color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                            textAlign = TextAlign.End,
                                        )
                                    },
                                    onClick = { onNavigate(AppRoute.License) },
                                )
                                ArrowPreference(
                                    title = AboutStr.privacyPolicy(),
                                    endActions = {
                                        Text(
                                            text = AboutStr.revokeConsent(),
                                            fontSize = 14.5.sp,
                                            color = Color(0xFFF44336),
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.clickable {
                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                                showRevokeDialog = true
                                            },
                                        )
                                    },
                                    onClick = { onNavigate(AppRoute.PrivacyPolicy) },
                                )
                            }
                        }
                    }

                    item(key = "thanks") {
                        Column(
                            modifier = Modifier
                                .padding(
                                    bottom = WindowInsets.navigationBars.asPaddingValues()
                                        .calculateBottomPadding()
                                )
                                .fillParentMaxHeight(),
                        ) {
                            var expanded by remember { mutableStateOf(true) }
                            val rotation by animateFloatAsState(
                                targetValue = if (expanded) 90f else -90f,
                                animationSpec = tween(durationMillis = 200),
                                label = "thanksRotation"
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Card(
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .clip(ContinuousRoundedRectangle(20.dp))
                                    .clickable { expanded = !expanded }
                                    .then(
                                        if (glassCards) {
                                            Modifier.textureBlur(
                                                backdrop = backdrop,
                                                shape = ContinuousRoundedRectangle(20.dp),
                                                blurRadius = 60f,
                                                colors = BlurDefaults.blurColors(blendColors = cardBlend),
                                            )
                                        } else {
                                            Modifier
                                        },
                                    ),
                                colors = if (glassCards) {
                                    CardDefaults.defaultColors(Color.Transparent, Color.Transparent)
                                } else {
                                    // 无材质档：卡片标准实色
                                    CardDefaults.defaultColors()
                                },
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = 18.dp,
                                            end = 18.dp,
                                            top = 20.dp,
                                            bottom = 17.dp
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = AboutStr.specialThanks(),
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = NexioTheme.colorScheme.onSurface
                                        )
                                        Icon(
                                            imageVector = NexioIcons.ChevronForward,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .graphicsLayer {
                                                    rotationZ = rotation
                                                },
                                            tint = NexioTheme.colorScheme.onSurfaceVariantActions
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    CardExpand(visible = expanded) {
                                        Column {
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 2.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Miuix",
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = NexioTheme.colorScheme.primary,
                                                    modifier = Modifier.clickable {
                                                        uriHandler.openUri("https://github.com/compose-miuix-ui/miuix")
                                                    }
                                                )
                                                Text(
                                                    text = "Yukonga",
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = NexioTheme.colorScheme.onSurfaceVariantActions
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 2.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "OkHttp",
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = NexioTheme.colorScheme.primary,
                                                    modifier = Modifier.clickable {
                                                        uriHandler.openUri("https://github.com/square/okhttp")
                                                    }
                                                )
                                                Text(
                                                    text = "Square",
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = NexioTheme.colorScheme.onSurfaceVariantActions
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 2.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "warehouse",
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = NexioTheme.colorScheme.primary,
                                                    modifier = Modifier.clickable {
                                                        uriHandler.openUri("https://github.com/XingHeYuZhuan/shiguang_warehouse")
                                                    }
                                                )
                                                Text(
                                                    text = "XingHeYuZhuan",
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = NexioTheme.colorScheme.onSurfaceVariantActions
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 2.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Shizuku",
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = NexioTheme.colorScheme.primary,
                                                    modifier = Modifier.clickable {
                                                        uriHandler.openUri("https://github.com/RikkaApps/Shizuku")
                                                    }
                                                )
                                                Text(
                                                    text = "RikkaApps",
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = NexioTheme.colorScheme.onSurfaceVariantActions
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 2.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "SoftGlass",
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = NexioTheme.colorScheme.primary,
                                                    modifier = Modifier.clickable {
                                                        uriHandler.openUri("https://github.com/HaoZai000/softglass")
                                                    }
                                                )
                                                Text(
                                                    text = "HaoZai000",
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = NexioTheme.colorScheme.onSurfaceVariantActions
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .then(
                                        if (glassCards) {
                                            Modifier.textureBlur(
                                                backdrop = backdrop,
                                                shape = ContinuousRoundedRectangle(20.dp),
                                                blurRadius = 60f,
                                                colors = BlurDefaults.blurColors(blendColors = cardBlend),
                                            )
                                        } else {
                                            Modifier
                                        }
                                    ),
                                colors = if (glassCards) {
                                    CardDefaults.defaultColors(Color.Transparent, Color.Transparent)
                                } else {
                                    // 无材质档：卡片标准实色
                                    CardDefaults.defaultColors()
                                },
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 16.dp)
                                ) {
                                    Text(
                                        text = AboutStr.diagRecording(),
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = NexioTheme.colorScheme.onSurface
                                    )
                                    val remainSec =
                                        ((diagnosticRecorder.maxRecordMs / 1000L) - recordingElapsedSec)
                                            .coerceAtLeast(0)
                                    val mm = remainSec / 60
                                    val ss = remainSec % 60
                                    val statusText = when {
                                        recordingActive ->
                                            // 跨平台替代 String.format("%02d")（checkKmpPurity 拦截 + Locale 字形问题）
                                            AboutStr.recordingRemaining("${mm}:${ss.toString().padStart(2, '0')}")
                                        canShareRecording ->
                                            when (diagnosticRecorder.readyReason) {
                                                "crash" -> AboutStr.diagCrashSaved()
                                                "process_killed" -> AboutStr.diagKilled()
                                                "timeout_30min" -> AboutStr.diagTimeout()
                                                else -> AboutStr.diagEnded()
                                            }
                                        else ->
                                            AboutStr.diagIdleHint()
                                    }
                                    Text(
                                        text = statusText,
                                        fontSize = 13.sp,
                                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        FlatTextButton(
                                            text = if (recordingActive) AboutStr.diagStop() else AboutStr.diagStart(),
                                            onClick = {
                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                                exportingCrashLog = true
                                                uiScope.launch {
                                                    val ok = withContext(ioDispatcher) {
                                                        if (diagnosticRecorder.isRecording) {
                                                            diagnosticRecorder.stopRecording("manual")
                                                        } else {
                                                            diagnosticRecorder.startRecording()
                                                        }
                                                    }
                                                    exportingCrashLog = false
                                                    recordingActive = diagnosticRecorder.isRecording
                                                    canShareRecording = diagnosticRecorder.hasReadyRecording
                                                    recordingElapsedSec =
                                                        (diagnosticRecorder.recordingElapsedMs() / 1000L).toInt()
                                                    showToast(when {
                                                            !ok && recordingActive -> AboutStr.diagAlreadyRecording()
                                                            ok && recordingActive -> AboutStr.diagStarted()
                                                            ok && !recordingActive -> AboutStr.diagEndedShort()
                                                            else -> AboutStr.opFailedRetry()
                                                        })
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            enabled = !exportingCrashLog,
                                            colors = if (recordingActive) {
                                                ButtonDefaults.textButtonColorsPrimary()
                                            } else {
                                                ButtonDefaults.textButtonColors()
                                            }
                                        )
                                        FlatTextButton(
                                            text = AboutStr.share(),
                                            onClick = {
                                                if (!canShareRecording) return@FlatTextButton
                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                                exportingCrashLog = true
                                                uiScope.launch {
                                                    val ok = withContext(ioDispatcher) {
                                                        diagnosticRecorder.shareReadyRecording()
                                                    }
                                                    exportingCrashLog = false
                                                    showToast(if (ok) AboutStr.shareOpened() else AboutStr.shareFailedRetry())
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            enabled = canShareRecording && !exportingCrashLog,
                                            colors = if (canShareRecording) {
                                                ButtonDefaults.textButtonColorsPrimary()
                                            } else {
                                                ButtonDefaults.textButtonColors()
                                            }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.defaultColors(
                                    color = Color.Transparent,
                                )
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = AboutStr.copyright().trimEnd(' ', '·'),
                                        fontSize = 13.sp,
                                        color = NexioTheme.colorScheme.onSurfaceVariantActions
                                    )
                                    // APP 备案号：按工信部要求在「关于」页面显著位置展示
                                    Text(
                                        text = AboutStr.icpNumber(),
                                        fontSize = 13.sp,
                                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }


        OverlayDialog(
            title = AboutStr.projectRepo(),
            show = showRepoDialog,
            liquidGlassBackdrop = dialogGlass,
            onDismissRequest = { showRepoDialog = false }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(ContinuousRoundedRectangle(18.dp))
                            .clickable {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                uriHandler.openUri("https://github.com/HaoZai000/NexioSchedule")
                            }
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Image(
                            modifier = Modifier.size(48.dp),
                            painter = painterResource(Res.drawable.ic_github),
                            contentDescription = "GitHub",
                            colorFilter = ColorFilter.tint(NexioTheme.colorScheme.onSurface)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "GitHub",
                            fontSize = 14.sp,
                            color = NexioTheme.colorScheme.onSurface
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(ContinuousRoundedRectangle(18.dp))
                            .clickable {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                uriHandler.openUri("https://gitee.com/com_haooz_account/hyper_schedule")
                            }
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Image(
                            modifier = Modifier.size(48.dp),
                            painter = painterResource(Res.drawable.ic_gitee),
                            contentDescription = "Gitee"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Gitee",
                            fontSize = 14.sp,
                            color = NexioTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                FlatTextButton(
                    text = CommonStr.done(),
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        showRepoDialog = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 撤回隐私政策同意：确认后清空同意状态并关闭整个应用
        OverlayDialog(
            title = AboutStr.revokeDialogTitle(),
            summary = AboutStr.revokeDialogSummary(),
            show = showRevokeDialog,
            liquidGlassBackdrop = dialogGlass,
            onDismissRequest = { showRevokeDialog = false }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlatTextButton(
                    text = CommonStr.cancel(),
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        showRevokeDialog = false
                    },
                    modifier = Modifier.weight(1f)
                )
                FlatTextButton(
                    text = AboutStr.revokeAndExit(),
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        PrivacyConsent.revoke()
                        showRevokeDialog = false
                        onExitApp()
                    },
                    textColor = Color(0xFFF44336),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

