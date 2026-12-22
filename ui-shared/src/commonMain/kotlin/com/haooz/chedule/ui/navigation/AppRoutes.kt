package com.haooz.chedule.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationEndReason
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.ui.glass.ScheduleSoftGlassStyle
import com.haooz.chedule.data.backup.BackupFileController
import com.haooz.chedule.data.backup.NoopBackupFileController
import com.haooz.chedule.data.backup.NoopScheduleFileController
import com.haooz.chedule.data.backup.ScheduleFileController
import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.TimeConfig
import com.haooz.chedule.data.platform.DiagnosticRecorder
import com.haooz.chedule.data.platform.FeedbackKind
import com.haooz.chedule.data.platform.HttpTimeouts
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.NoopDiagnosticRecorder
import com.haooz.chedule.data.platform.NoopReminderController
import com.haooz.chedule.data.platform.NoopUpdateController
import com.haooz.chedule.data.platform.ReminderController
import com.haooz.chedule.data.platform.UpdateController
import com.haooz.chedule.data.platform.createHttpService
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.repo.CourseConflictHint
import com.haooz.chedule.data.util.suspendRunCatching
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.i18n.BackupStr
import com.haooz.chedule.i18n.CalDavStr
import com.haooz.chedule.i18n.ChromeStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.FeedbackStr
import com.haooz.chedule.i18n.HolidayStr
import com.haooz.chedule.i18n.ImportStr
import com.haooz.chedule.i18n.McpStr
import com.haooz.chedule.i18n.SettingsStr
import com.haooz.chedule.i18n.WeatherStr
import com.haooz.chedule.ui.activities.AboutScreen
import com.haooz.chedule.ui.activities.AiImportScreen
import com.haooz.chedule.ui.activities.AppreciateAuthorScreen
import com.haooz.chedule.ui.activities.BackupAndMigrationScreen
import com.haooz.chedule.ui.activities.BackupBottomActionState
import com.haooz.chedule.ui.activities.BackupCenterScreen
import com.haooz.chedule.ui.activities.CalDavBottomActionState
import com.haooz.chedule.ui.activities.CalDavImportScreen
import com.haooz.chedule.ui.activities.CalendarSyncResult
import com.haooz.chedule.ui.activities.ChangelogScreen
import com.haooz.chedule.ui.activities.CommunicationScreen
import com.haooz.chedule.ui.activities.CourseCardHitRegistry
import com.haooz.chedule.ui.activities.CourseManageScreen
import com.haooz.chedule.ui.activities.CourseReminderScreen
import com.haooz.chedule.ui.activities.CourseTimeSettingsScreen
import com.haooz.chedule.ui.activities.FeedbackHistoryScreen
import com.haooz.chedule.ui.activities.FeedbackRoadmapScreen
import com.haooz.chedule.ui.activities.FeedbackScreen
import com.haooz.chedule.ui.activities.HolidaySettingsScreen
import com.haooz.chedule.ui.activities.LicenseScreen
import com.haooz.chedule.ui.activities.PreferenceSettingsScreen
import com.haooz.chedule.ui.activities.PrivacyPolicyScreen
import com.haooz.chedule.ui.activities.ReminderAppearanceHost
import com.haooz.chedule.ui.activities.REMINDER_ENTRY_SOURCE_ID
import com.haooz.chedule.ui.activities.ReminderAppearanceLayer
import com.haooz.chedule.ui.activities.ReminderPermissionRow
import com.haooz.chedule.ui.activities.ScheduleDataManageMode
import com.haooz.chedule.ui.activities.TimeConfigCardBounds
import com.haooz.chedule.ui.activities.UpdateChangelogMorphLayer
import com.haooz.chedule.ui.activities.UPDATE_CHANGELOG_SOURCE_ID
import com.haooz.chedule.ui.activities.UpdateChangelogOrigin
import com.haooz.chedule.ui.activities.UpdatePreferencesScreen
import com.haooz.chedule.ui.activities.UpdateSettingsScreen
import com.haooz.chedule.ui.activities.WebDavBottomActionState
import com.haooz.chedule.ui.activities.WebDavSettingsScreen
import com.haooz.chedule.ui.activities.WidgetCustomizeOverlay
import com.haooz.chedule.ui.activities.WidgetCustomizeRequest
import com.haooz.chedule.ui.activities.WidgetIntroScreen
import com.haooz.chedule.ui.activities.eduimport.AiEduImportHistoryScreen
import com.haooz.chedule.ui.activities.eduimport.AiEduImportScreen
import com.haooz.chedule.ui.activities.eduimport.AiEduPreviewScreen
import com.haooz.chedule.ui.activities.eduimport.AiEduUrlEntryScreen
import com.haooz.chedule.ui.activities.eduimport.EduImportUpdater
import com.haooz.chedule.ui.activities.eduimport.EducationalImportScreen
import com.haooz.chedule.ui.activities.eduimport.WebImportScreen
import com.haooz.chedule.ui.activities.main.RenderSettingsPane
import com.haooz.chedule.ui.activities.main.SettingsPaneArgs
import com.haooz.chedule.ui.activities.rememberFeedbackFormState
import com.haooz.chedule.ui.activities.setting.LocalTabletSettingsPaneChrome
import com.haooz.chedule.ui.activities.setting.SettingsSearchHeader
import com.haooz.chedule.ui.activities.setting.rememberSettingsSearchState
import com.haooz.chedule.ui.activities.weather.SkyPhase
import com.haooz.chedule.ui.activities.weather.WeatherScreen
import com.haooz.chedule.ui.activities.weather.skyPhaseOrNow
import com.haooz.nexioui.dropdown.MorphDropdownMenu
import com.haooz.nexioui.dropdown.MorphDropdownMenuItem
import com.haooz.nexioui.dropdown.MorphDropdownShadowPadding
import com.haooz.chedule.ui.basic.ShortcutMenu
import com.haooz.chedule.ui.basic.ShortcutMenuItem
import com.haooz.chedule.ui.components.DocumentPageScaffold
import com.haooz.chedule.ui.components.HorizontalPageSwitch
import com.haooz.chedule.ui.components.NoopWatchSyncController
import com.haooz.chedule.ui.components.WatchSyncController
import com.haooz.chedule.ui.components.rememberPageSwitchState
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.screens.AiFeaturesScreen
import com.haooz.chedule.ui.activities.campus.CampusCookieCaptureScreen
import com.haooz.chedule.ui.activities.campus.CampusCookieCaptureSession
import com.haooz.chedule.ui.activities.courseMorphSourceId
import com.haooz.chedule.ui.screens.CourseEditScreen
import com.haooz.chedule.ui.screens.McpServiceScreen
import com.haooz.chedule.ui.screens.ScheduleSettingsScreen
import com.haooz.chedule.ui.screens.TimeConfigEditScreen
import com.haooz.chedule.ui.theme.AppNexioTheme
import com.haooz.chedule.ui.theme.rememberAppThemeColors
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.chedule.ui.utils.LocalNativeDocumentChrome
import com.haooz.nexioui.motion.MirroredSnapshotBackdrop
import com.haooz.nexioui.motion.HalfResBlurBox
import com.haooz.nexioui.motion.ParallelMorphCoordinator
import com.haooz.nexioui.motion.ParallelMorphSession
import com.haooz.nexioui.motion.rememberParallelMorphCoordinator
import com.haooz.chedule.ui.utils.NativeDocumentAction
import com.haooz.chedule.ui.utils.NativeDocumentActionEffect
import com.haooz.chedule.ui.utils.NativeDocumentOverlayEffect
import com.haooz.chedule.ui.utils.PredictiveBackAnimation
import com.haooz.chedule.ui.utils.ShareCodeFetchResult
import com.haooz.chedule.ui.utils.ShiftModeRequest
import com.haooz.chedule.ui.utils.ThirdPartySharePayload
import com.haooz.chedule.ui.utils.ThirdPartyShareSource
import com.haooz.nexioui.motion.LocalMorphSourceExclusions
import com.haooz.nexioui.motion.TransitionLayerImage
import com.haooz.nexioui.motion.TransitionLayerSnapshot
import com.haooz.nexioui.motion.freezeSource
import com.haooz.nexioui.motion.rememberMorphSourceExclusions
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.isIosPlatform
import com.haooz.chedule.ui.utils.ScreenCornerRadiiPx
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.chedule.ui.web.WebHost
import com.haooz.chedule.ui.web.WebHostConfig
import com.haooz.chedule.ui.web.WebHostEvents
import com.haooz.chedule.ui.web.WebHostFactory
import com.haooz.chedule.viewmodel.courseViewModel
import com.haooz.chedule.viewmodel.scheduleViewModel
import com.haooz.chedule.viewmodel.settingsViewModel
import com.haooz.chedule.viewmodel.shiftViewModel
import com.haooz.chedule.weather.WeatherStore
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.Delete
import com.haooz.nexioui.icon.extended.Edit
import com.haooz.nexioui.icon.extended.More
import com.haooz.nexioui.icon.extended.Ok
import com.haooz.nexioui.icon.extended.Play
import com.haooz.nexioui.icon.extended.Refresh
import com.haooz.nexioui.icon.extended.Update
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.motion.MORPH_BACKGROUND_SHRINK
import com.haooz.nexioui.motion.OobeCubicOutEasing
import com.haooz.nexioui.motion.OobeQuartOutEasing
import com.haooz.nexioui.motion.resumeTween
import com.haooz.nexioui.motion.resumeTweenBack
import com.haooz.nexioui.navigationback.NavigationBackHandlerFor
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.overlaydialog.overlayDialogBackdrop
import com.haooz.nexioui.progressindicator.CircularProgressIndicator
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.segmentedcontrol.SegmentedControl
import com.haooz.nexioui.textbutton.TextButton
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topbarmaterial.LocalTopBarMaterial
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.platform.isRenderEffectSupported
import com.haooz.softglass.shape.addContinuousRoundRect
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
// 背景缩放 1 → SHRINK 的归一化进度：续接时用它算「已经走了多少」。
private fun backdropOpenProgress(value: Float): Float =
    ((1f - value) / (1f - MORPH_BACKGROUND_SHRINK)).coerceIn(0f, 1f)

private fun backdropCloseProgress(value: Float): Float =
    ((value - MORPH_BACKGROUND_SHRINK) / (1f - MORPH_BACKGROUND_SHRINK)).coerceIn(0f, 1f)

/**
 * 路由宿主的跨平台部分：路由跳转、状态接线与 Updater 订阅，平台能力全部参数注入。
 * 本文件不可改名为 `AppRouteContent.kt`：与 `:androidApp` 同包同名会生成同名 facade 类，dex 期 class 冲突导致路由失效。
 */

// ── 路由间共用的结构件 ──

/**
 * 纯文档壳页面：标题 + 返回 + 仅消费 scrollBehavior 的正文。
 *
 * 此类页面无平台触点，`:androidApp` 直接调用对应路由，无需额外包装。
 */
@Composable
private fun DocumentRoute(
    title: String,
    router: AppRouter,
    content: @Composable (scrollBehavior: SharedScrollBehavior) -> Unit,
) {
    DocumentPageScaffold(title = title, onBack = { router.popBack() }) { scrollBehavior, _ ->
        content(scrollBehavior)
    }
}

/** 分段控件在标题下方 8dp；平板两侧 20dp，手机 16dp。 */
@Composable
private fun segmentControlModifier(): Modifier =
    Modifier
        .fillMaxWidth()
        .padding(top = 8.dp)
        .padding(horizontal = if (isTabletWidth()) 20.dp else 16.dp)

/** 底部主操作按钮：贴底居中，左右比正文再收 16dp，并避开导航栏。 */
@Composable
private fun BoxScope.BottomActionButton(
    text: String,
    backdrop: GlassBackdrop,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val horizontalPadding = if (isTabletWidth()) 20.dp else 16.dp
    TextButton(
        text = text,
        enabled = enabled,
        backdrop = backdrop,
        onClick = onClick,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(
                start = horizontalPadding + 16.dp,
                end = horizontalPadding + 16.dp,
            )
            .navigationBarsPadding()
            .padding(bottom = 20.dp),
    )
}

/**
 * 顶栏刷新按钮：载入中显示转圈，否则为 28dp 图标的玻璃按钮。
 *
 * [backdrop] 须传页面真实采样层，空层只会渲染成纯色圆，没有玻璃效果。
 */
@Composable
private fun RefreshTopBarAction(
    loading: Boolean,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    backdrop: GlassBackdrop,
    backdropAlpha: Float,
    shadowAlpha: Float,
) {
    if (loading) {
        Box(
            modifier = Modifier
                // 转圈比图标小一圈，左移上移以视觉居中
                .offset(x = (-6).dp, y = (-4).dp)
                .size(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
            )
        }
    } else {
        IconButton(
            onClick = onClick,
            backdrop = backdrop,
            icon = icon,
            contentDescription = contentDescription,
            iconSize = 28.dp,
            backdropAlpha = backdropAlpha,
            shadowAlpha = shadowAlpha,
        )
    }
}

/**
 * 教务导入路由（学校 / 适配器选择）。
 *
 * @param isInFreeformWindow Android 读 `Activity.isInMultiWindowMode`；桌面/iOS 传 false。
 */
@Composable
fun EducationalImportRoute(
    router: AppRouter,
    isInFreeformWindow: Boolean = false,
) {
    // 进入页面即触发脚本索引更新，7 天节流一次
    LaunchedEffect(Unit) { EduImportUpdater.startUpdateIfNeeded() }
    val isUpdating by EduImportUpdater.isUpdating.collectAsState()
    val dataVersion by EduImportUpdater.dataVersion.collectAsState()

    EducationalImportScreen(
        isInFreeformWindow = isInFreeformWindow,
        isUpdating = isUpdating,
        dataVersion = dataVersion,
        onForceUpdate = { EduImportUpdater.forceUpdate() },
        onFinish = { router.popBack() },
        // 使用路由自带的 router：iOS 原生文档页容器不 provide LocalAppRouter
        onOpenWebImport = { router.navigate(AppRoute.WebImport) },
        onOpenAiImport = { router.navigate(AppRoute.AiEduUrlEntry) },
    )
}

/**
 * AI 教务导入路由：由模型读取页面、调用接口并生成适配脚本。
 *
 * 网页宿主与 [WebImportRoute] 共用 [WebHost] 契约；脚本由模型现场生成，执行前被沙箱拦截，
 * 课程统一走本地预览确认。
 */
@Composable
fun AiEduImportRoute(
    router: AppRouter,
    webHostFactory: @Composable (WebHostConfig, WebHostEvents) -> WebHost,
) {
    AiEduImportScreen(
        webHostFactory = webHostFactory,
        onBack = { router.popBack() },
        onOpenPreview = { router.navigate(AppRoute.AiEduPreview) },
    )
}

/**
 * AI 教务导入第一步：输入教务网址（平板内嵌右栏，不走全屏）。
 *
 * 地址经 `AiEduUrlHolder` 交给全屏的 [AiEduImportRoute]；命中本地适配时走适配器导入页。
 */
@Composable
fun AiEduUrlEntryRoute(router: AppRouter) {
    AiEduUrlEntryScreen(
        onBack = { router.popBack() },
        onOpenHistory = { router.navigate(AppRoute.AiEduImportHistory) },
        onOpenAdapterImport = { router.navigate(AppRoute.WebImport) },
        onOpenWeb = { router.navigate(AppRoute.AiEduImport) },
    )
}

/**
 * AI 教务导入的课程预览：确认写入后，预览页与 AI 导入页一同出栈。
 *
 * 草稿经 `AiEduPreviewHolder` 传入，出栈时清空。
 */
@Composable
fun AiEduPreviewRoute(router: AppRouter) {
    DocumentPageScaffold(
        title = ImportStr.aiEduPreviewTitle(),
        onBack = { router.popBack() },
    ) { scrollBehavior, backdrop ->
        AiEduPreviewScreen(
            onImported = {
                // 先退预览页，再退 AI 导入页
                router.popBack()
                router.popBack()
            },
            scrollBehavior = scrollBehavior,
            liquidGlassBackdrop = backdrop,
        )
    }
}

/** AI 教务导入历史：AI 写过的每一版脚本。 */
@Composable
fun AiEduImportHistoryRoute(router: AppRouter) {
    DocumentRoute(title = ImportStr.aiEduHistoryTitle(), router = router) { scrollBehavior ->
        AiEduImportHistoryScreen(scrollBehavior = scrollBehavior)
    }
}

/**
 * 校园功能包获取 Cookie：独立一层从右侧推入，网页内容复用 [CampusCookieCaptureScreen] / WebViewScreen。
 * 请求经 `CampusCookieCaptureSession` 带入，捕获结果回传给登录页。
 */
@Composable
fun CampusCookieCaptureRoute(
    router: AppRouter,
    webHostFactory: WebHostFactory? = null,
) {
    val request = CampusCookieCaptureSession.request
    if (request == null) {
        LaunchedEffect(Unit) { router.popBack() }
        return
    }
    DisposableEffect(Unit) {
        onDispose { CampusCookieCaptureSession.clearRequest() }
    }
    CampusCookieCaptureScreen(
        request = request,
        webHostFactoryOverride = webHostFactory,
        onCaptured = { cookie ->
            CampusCookieCaptureSession.result = request.fieldKey to cookie
            router.popBack()
        },
        onClose = { router.popBack() },
    )
}

/**
 * 网页导入路由：教务导入第二步，独立一层从右侧推入（返回先回学校选择页）。
 * 选中项由 `EduImportSelection` 带入。
 */
@Composable
fun WebImportRoute(
    router: AppRouter,
    webHostFactory: @Composable (WebHostConfig, WebHostEvents) -> WebHost,
) {
    WebImportScreen(
        webHostFactory = webHostFactory,
        onFinish = { router.popBack() },
    )
}

/**
 * 关于页路由。版本号、应用名、应用图标与退出应用四个平台值全部参数注入。
 *
 * Android 取自 `packageManager` / `Activity.finishAffinity()`，iOS 取自 `NSBundle`，桌面给常量。
 */
@Composable
fun AboutRoute(
    router: AppRouter,
    appVersion: String = ChromeStr.unknownVersion(),
    appName: String = ChromeStr.appName(),
    appIcon: ImageBitmap? = null,
    onExitApp: () -> Unit = {},
    diagnosticRecorder: DiagnosticRecorder = NoopDiagnosticRecorder,
    appIconShape: Shape = RectangleShape,
) {
    // 平板设置右栏由左栏导航切换，不需要返回按钮；手机独立路由才需要。
    // 右栏栈 provide 了 paneChrome（hostHandlesHorizontalInsets=true），全局路由用默认值。
    val inTabletPane = LocalTabletSettingsPaneChrome.current.hostHandlesHorizontalInsets
    val pageBackdrop = rememberLayerBackdrop()
    AboutScreen(
        onBack = { router.popBack() },
        embedded = inTabletPane,
        liquidGlassBackdrop = pageBackdrop,
        dialogBackdrop = overlayDialogBackdrop(pageBackdrop),
        onNavigate = { router.navigate(it) },
        appVersion = appVersion,
        appName = appName,
        appIcon = appIcon,
        appIconShape = appIconShape,
        onExitApp = onExitApp,
        diagnosticRecorder = diagnosticRecorder,
    )
}

/** 更新日志路由。 */
@Composable
fun ChangelogRoute(router: AppRouter) {
    // 从设置搜索直接跳入时，本页在 pad 右栏局部栈中是栈底二级页，按栈深判断会隐藏返回按钮；
    // 此处强制保留返回，才能退回设置。
    val paneChrome = LocalTabletSettingsPaneChrome.current
    CompositionLocalProvider(
        LocalTabletSettingsPaneChrome provides paneChrome.copy(showBackButton = true),
    ) {
        DocumentRoute(title = ChromeStr.changelog(), router = router) { scrollBehavior ->
            ChangelogScreen(scrollBehavior = scrollBehavior)
        }
    }
}

/** 开源协议路由。 */
@Composable
fun LicenseRoute(router: AppRouter) {
    DocumentRoute(title = ChromeStr.openSourceLicenses(), router = router) { scrollBehavior ->
        LicenseScreen(scrollBehavior = scrollBehavior)
    }
}

/** 隐私政策路由。 */
@Composable
fun PrivacyPolicyRoute(router: AppRouter) {
    DocumentRoute(title = ChromeStr.privacyPolicy(), router = router) { scrollBehavior ->
        PrivacyPolicyScreen(scrollBehavior = scrollBehavior)
    }
}

/** 问题反馈路由。 */
@Composable
fun CommunicationRoute(router: AppRouter) {
    DocumentPageScaffold(title = ChromeStr.communityFeedback(), onBack = { router.popBack() }) { scrollBehavior, _ ->
        CommunicationScreen(
            scrollBehavior = scrollBehavior,
            onOpenFeedback = { router.navigate(AppRoute.Feedback) },
            onOpenRoadmap = { router.navigate(AppRoute.FeedbackRoadmap) },
        )
    }
}

/** 应用内反馈路由。 */
@Composable
fun FeedbackRoute(router: AppRouter) {
    val state = rememberFeedbackFormState()
    val scope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current

    DocumentPageScaffold(
        title = FeedbackStr.title(),
        onBack = { router.popBack() },
        // 类型选择挂在标题下方，作为顶栏下的兄弟层随大标题高度上移
        headerOverlay = { backdrop, _ ->
            if (state.submittedId == null) {
                SegmentedControl(
                    options = listOf(FeedbackStr.typeBug(), FeedbackStr.typeFeature()),
                    selectedIndex = state.kind.ordinal,
                    onSelect = { i -> state.kind = if (i == 0) FeedbackKind.Bug else FeedbackKind.Feature },
                    backdrop = backdrop,
                    surfaceAlpha = LocalTopBarMaterial.current?.alpha?.invoke() ?: 1f,
                    modifier = segmentControlModifier(),
                )
            }
        },
        overlay = { backdrop ->
            // 成功态由页内卡片给出出口，底部不再叠加提交按钮
            if (state.submittedId == null) {
                BottomActionButton(
                    text = if (state.submitting) FeedbackStr.submitting() else FeedbackStr.submit(),
                    enabled = state.canSubmit,
                    backdrop = backdrop,
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                        if (state.validateEmail()) {
                            scope.launch {
                                state.submit().onFailure { error ->
                                    showToast(error.message ?: FeedbackStr.loadFailed())
                                }
                            }
                        }
                    },
                )
            }
        },
    ) { scrollBehavior, _ ->
        FeedbackScreen(
            state = state,
            scrollBehavior = scrollBehavior,
            onOpenHistory = { router.navigate(AppRoute.FeedbackHistory) },
            onOpenRoadmap = { router.navigate(AppRoute.FeedbackRoadmap) },
            // 头部控件占掉的高度 + 间距
            topExtra = 64.dp,
        )
    }
}

/** 我的反馈路由。 */
@Composable
fun FeedbackHistoryRoute(router: AppRouter) {
    DocumentPageScaffold(
        title = FeedbackStr.historyTitle(),
        onBack = { router.popBack() },
    ) { scrollBehavior, backdrop ->
        FeedbackHistoryScreen(
            scrollBehavior = scrollBehavior,
            onWriteFeedback = { router.navigate(AppRoute.Feedback) },
            // 确认弹窗要接材质，需要页面采样层
            liquidGlassBackdrop = backdrop,
        )
    }
}

/** 开发进度路由。 */
@Composable
fun FeedbackRoadmapRoute(router: AppRouter) {
    var roadmapFilter by remember { mutableStateOf<FeedbackKind?>(null) }

    DocumentPageScaffold(
        title = FeedbackStr.roadmapTitle(),
        onBack = { router.popBack() },
        headerOverlay = { backdrop, _ ->
            SegmentedControl(
                // 0 = 全部，1 = 新功能，2 = Bug 修复
                options = listOf(
                    FeedbackStr.filterAll(),
                    FeedbackStr.filterFeature(),
                    FeedbackStr.filterBug(),
                ),
                selectedIndex = when (roadmapFilter) {
                    null -> 0
                    FeedbackKind.Feature -> 1
                    FeedbackKind.Bug -> 2
                },
                onSelect = { i ->
                    roadmapFilter = when (i) {
                        0 -> null
                        1 -> FeedbackKind.Feature
                        else -> FeedbackKind.Bug
                    }
                },
                backdrop = backdrop,
                surfaceAlpha = LocalTopBarMaterial.current?.alpha?.invoke() ?: 1f,
                modifier = segmentControlModifier(),
            )
        },
    ) { scrollBehavior, _ ->
        FeedbackRoadmapScreen(
            scrollBehavior = scrollBehavior,
            filter = roadmapFilter,
            topExtra = 64.dp,
        )
    }
}

/** 捐赠支持路由。 */
@Composable
fun AppreciateAuthorRoute(router: AppRouter) {
    DocumentRoute(title = ChromeStr.donate(), router = router) { scrollBehavior ->
        AppreciateAuthorScreen(scrollBehavior = scrollBehavior)
    }
}

/**
 * 天气详情路由。
 *
 * 无平台触点：数据由 [WeatherStore] 提供，定位权限与刷新均在数据层，本页只负责绘制。
 */
@Composable
fun WeatherRoute(router: AppRouter) {
    // recordKey 不可省略：为 null 时 layerBackdrop 会每帧录制整页（整页绘制两遍 + 顶栏玻璃重采样）。
    // 指纹只需覆盖数据、载入态与主题底色；折叠动画由脚手架的 mustRecord 负责。
    val snapshot by WeatherStore.snapshot.collectAsState()
    val loading by WeatherStore.loading.collectAsState()
    val scope = rememberCoroutineScope()
    val refresh: () -> Unit = { scope.launch { WeatherStore.requestRefresh() } }

    // 天气页主题随时段而非应用深浅色：白天恒浅色、夜间恒深色。
    // 每分钟对齐一次，跨日落时平滑切换。
    var minuteTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L.milliseconds)
            minuteTick++
        }
    }
    val night = remember(snapshot, minuteTick) { skyPhaseOrNow(snapshot) == SkyPhase.Night }
    val recordKey = remember(snapshot, loading, night) { listOf(snapshot, loading, night) }
    val weatherThemeColors = rememberAppThemeColors(isDark = night)

    // iOS 原生文档页顶栏由 Swift 绘制，Compose 顶栏不可见，故将同一动作发布给原生 chrome。
    NativeDocumentActionEffect(
        NativeDocumentAction(
            symbol = "arrow.clockwise",
            label = CommonStr.update(),
            enabled = !loading,
            busy = loading,
            onClick = refresh,
        )
    )

    // 主题须包住整个脚手架：顶栏、返回按钮、页面底色均在内部取色，只包内容层会颜色割裂。
    AppNexioTheme(colors = weatherThemeColors) {
        CompositionLocalProvider(LocalForcedDarkTheme provides night) {
            DocumentPageScaffold(
                title = WeatherStr.title(),
                onBack = { router.popBack() },
                recordKey = recordKey,
                endAction = { backdropAlpha, shadowAlpha, backdrop ->
                    RefreshTopBarAction(
                        loading = loading,
                        icon = NexioIcons.Normal.Refresh,
                        contentDescription = CommonStr.update(),
                        onClick = refresh,
                        backdrop = backdrop,
                        backdropAlpha = backdropAlpha,
                        shadowAlpha = shadowAlpha,
                    )
                },
            ) { scrollBehavior, _ ->
                WeatherScreen(scrollBehavior = scrollBehavior)
            }
        }
    }
}

/**
 * 设置二级页；平板（rail）经 pager 内嵌，不走此处。
 * 壳由 [DocumentPageScaffold] 提供返回按钮、折叠标题、页内采样层与 iOS 原生 chrome。
 * @param settingsPane 宿主装配（Android = `AndroidSettingsScreen`，iOS = `IosSettingsScreen`）；为 null 时回落共享 [com.haooz.chedule.ui.activities.setting.SettingsScreen] 默认装配。
 */
@Composable
fun SettingsRoute(
    router: AppRouter,
    showUpdateSettings: Boolean = true,
    showWidgetEntry: Boolean = true,
    settingsPane: (@Composable (SettingsPaneArgs) -> Unit)? = null,
    /** 覆盖返回动作：morph 浮层里返回要缩回按钮，不能直接出路由栈。 */
    onBack: (() -> Unit)? = null,
) {
    val shiftViewModel = shiftViewModel()
    val settingsViewModel = settingsViewModel()
    // 本页可能从普通模式或排班模式进入，状态直接读取 VM
    val isShiftMode by shiftViewModel.isShiftMode.collectAsState()
    // 设置页始终跟随应用主题，不被壁纸锁定深色。主题须包住整个 DocumentPageScaffold：
    // 顶栏材质、玻璃返回按钮、页面底色都在脚手架内取色，包在内容层会继续用外层主题。
    val settingsThemeColors =
        rememberAppThemeColors(isDark = isAppDarkTheme())
    val settingsDark = isAppDarkTheme()
    // 搜索框挂在 headerOverlay（采样层之外），避免被录入采样层后玻璃折射自身。
    val searchState = rememberSettingsSearchState()
    // morph 浮层里设置页本身不入栈；全局路由下它在栈底。两种口径都用来判断有没有子页压在设置页上。
    val routesAboveSettings = if (onBack != null) router.depth else router.depth - 1
    // 列表状态提到外壳：滚动中需为顶栏采样层补录，静止后停止录制
    val settingsListState = rememberLazyListState()
    // 设置项没有统一的数据指纹，用 SettingsViewModel 的全量重读版本兜住所有开关
    val settingsVersion by settingsViewModel.dataVersion.collectAsState()
    AppNexioTheme(colors = settingsThemeColors) {
        CompositionLocalProvider(LocalForcedDarkTheme provides null) {
            DocumentPageScaffold(
                title = CommonStr.settings(),
                onBack = { onBack?.invoke() ?: router.popBack() },
                // 主题、排班模式、搜索态、设置值任一变化才重录；null 会每帧录制整页
                recordKey = remember(settingsVersion, settingsDark, isShiftMode, searchState.query, searchState.expanded) {
                    listOf(settingsVersion, settingsDark, isShiftMode, searchState.query, searchState.expanded)
                },
                mustRecord = remember(settingsListState) { { settingsListState.isScrollInProgress } },
                headerOverlay = if (isShiftMode) null else { backdrop, _ ->
                    SettingsSearchHeader(
                        state = searchState,
                        backdrop = backdrop,
                        deferBackToStack = routesAboveSettings > 0,
                    )
                },
            ) { scrollBehavior, backdrop ->
                RenderSettingsPane(
                    settingsPane,
                    SettingsPaneArgs(
                        viewModel = courseViewModel(),
                        scheduleViewModel = scheduleViewModel(),
                        settingsViewModel = settingsViewModel,
                        shiftViewModel = shiftViewModel,
                        isShiftMode = isShiftMode,
                        settingsListState = settingsListState,
                        // loading 转场与 pager 重排只能由主界面执行，这里只投递请求并退回主界面
                        onExitShiftMode = {
                            ShiftModeRequest.exit()
                            router.popBack()
                        },
                        onEnterShiftMode = {
                            ShiftModeRequest.enter()
                            router.popBack()
                        },
                        navBarStyle = "standard",
                        settingsScrollBehavior = scrollBehavior,
                        liquidGlassBackdrop = backdrop,
                        searchState = searchState,
                        showUpdateSettings = showUpdateSettings,
                        showWidgetEntry = showWidgetEntry,
                    ),
                )
            }
        }
    }
}

/** 课程表。 */
@Composable
fun ScheduleSettingsRoute(router: AppRouter) {
    ScheduleSettingsScreen(router = router)
}

/**
 * 应用个性化路由。四个平台能力全部参数注入：定位权限检查、天气缓存清空、
 * 最近任务卡片隐藏与主题切换后的系统栏刷新。
 *
 * Android 取自 `ContextCompat` / `MainActivity`；桌面/iOS 使用默认值。
 */
@Composable
fun PreferenceSettingsRoute(
    router: AppRouter,
    hasLocationPermission: () -> Boolean = { false },
    onInvalidateWeatherCache: () -> Unit = {},
    onSetTaskExcludedFromRecents: (Boolean) -> Unit = {},
    onThemeDarkChanged: (Boolean) -> Unit = {},
    showPredictiveBackAnimation: Boolean = true,
    showHideFromRecents: Boolean = true,
    showMonetColor: Boolean = true,
) {
    DocumentPageScaffold(
        title = ChromeStr.appPreferences(),
        onBack = { router.popBack() },
    ) { scrollBehavior, backdrop ->
        // 本页可能改主题，系统栏要跟着刷新
        val isDark = isAppDarkTheme()
        LaunchedEffect(isDark) { onThemeDarkChanged(isDark) }
        PreferenceSettingsScreen(
            scrollBehavior = scrollBehavior,
            liquidGlassBackdrop = backdrop,
            hasLocationPermission = hasLocationPermission,
            onInvalidateWeatherCache = onInvalidateWeatherCache,
            onSetTaskExcludedFromRecents = onSetTaskExcludedFromRecents,
            showPredictiveBackAnimation = showPredictiveBackAnimation,
            showHideFromRecents = showHideFromRecents,
            showMonetColor = showMonetColor,
        )
    }
}

/**
 * 更新路由。
 *
 * @param updateController Android 注入 `AndroidUpdateController(context)`（检查/下载/APK 安装）；桌面/iOS 用默认 [NoopUpdateController]。
 */
@Composable
fun UpdateSettingsRoute(
    router: AppRouter,
    updateController: UpdateController = NoopUpdateController,
) {
    // 页面级模糊由脚手架挂在整页根节点（可覆盖折叠标题），此处仅持有进度源
    val pageBlur = remember { Animatable(0f) }
    // 更新日志页：由同一张卡在翻转中长成的整页，全程在本路由内完成，不 navigate、不换页。
    var changelogOrigin by remember { mutableStateOf<UpdateChangelogOrigin?>(null) }
    var changelogOpen by remember { mutableStateOf(false) }
    var changelogMounted by remember { mutableStateOf(false) }
    // 展开是否真正播完：由 grow 动画的完成回调置位，不用 grow 进度阈值近似。
    var changelogSettled by remember { mutableStateOf(false) }
    val morphExclusions = rememberMorphSourceExclusions()
    // 整页内容等翻转开始后再挂载，点击当帧只画卡片与遮罩，避免停顿
    var changelogPageReady by remember { mutableStateOf(false) }
    // 整页完成首帧布局后才放行动画，避免动画跑在空白帧上
    var changelogPageLaidOut by remember { mutableStateOf(false) }
    // 翻与长各有自己的时长：翻转 600ms 先翻完，页面缩放裁切 720ms 后收尾
    val changelogFlip = remember { Animatable(0f) }
    val changelogGrow = remember { Animatable(0f) }
    // 背景与「卡片 → 整页」动效一致：整页按需录一层，缩放与模糊作用于快照而非实时页面，
    // 四周由 MirroredSnapshotBackdrop 镜像补齐。
    val changelogPageLayer = rememberGraphicsLayer()
    var changelogRecordRequest by remember { mutableIntStateOf(0) }
    val changelogLastRecorded = remember { intArrayOf(-1) }
    var changelogBackdrop by remember { mutableStateOf<TransitionLayerSnapshot?>(null) }
    val changelogBackdropScale = remember { Animatable(1f) }
    val changelogBackdropBlur = remember { Animatable(0f) }
    val routeScope = rememberCoroutineScope()
    val routeDensity = LocalDensity.current

    suspend fun capturePageSnapshot(exclude: Set<Any> = emptySet()): TransitionLayerSnapshot? {
        if (exclude.isNotEmpty()) morphExclusions.excludeSources(exclude)
        try {
            changelogRecordRequest++
            while (changelogLastRecorded[0] != changelogRecordRequest) withFrameNanos { }
            val snapshot = if (changelogPageLayer.size.width > 0 && changelogPageLayer.size.height > 0) {
                TransitionLayerSnapshot(changelogPageLayer)
            } else {
                null
            }
            snapshot?.freezeSource()
            return snapshot
        } finally {
            if (exclude.isNotEmpty()) morphExclusions.restoreSources()
        }
    }
    LaunchedEffect(changelogOpen) {
        if (changelogOpen) {
            // 先完成日志页布局再启动动画，避免空等与空帧
            changelogPageReady = true
            snapshotFlow { changelogPageLaidOut }.first { it }
            coroutineScope {
                launch {
                    changelogFlip.animateTo(
                        1f,
                        resumeTween(changelogFlip.value, 600, OobeQuartOutEasing),
                    )
                }
                launch {
                    val result = changelogGrow.animateTo(
                        1f,
                        resumeTween(changelogGrow.value, 720, OobeQuartOutEasing),
                    )
                    if (result.endReason == AnimationEndReason.Finished) changelogSettled = true
                }
                // 背景缩放/模糊与翻转同一条曲线：1 → 0.9、0 → 12px（与连贯动画同款数值）
                launch {
                    changelogBackdropScale.animateTo(
                        MORPH_BACKGROUND_SHRINK,
                        resumeTween(
                            backdropOpenProgress(changelogBackdropScale.value),
                            600,
                            OobeQuartOutEasing,
                        ),
                    )
                }
                launch {
                    changelogBackdropBlur.animateTo(
                        12f,
                        resumeTween(changelogBackdropBlur.value / 12f, 600, OobeQuartOutEasing),
                    )
                }
            }
        } else if (changelogMounted) {
            // 开始退场即撤销落定态：clip、采样与全量列表退回动画态，避免退场首帧结构突变
            changelogSettled = false
            coroutineScope {
                launch {
                    changelogFlip.animateTo(
                        0f,
                        resumeTweenBack(changelogFlip.value, 460, OobeCubicOutEasing),
                    )
                }
                launch {
                    changelogGrow.animateTo(
                        0f,
                        resumeTweenBack(changelogGrow.value, 540, OobeCubicOutEasing),
                    )
                }
                launch {
                    changelogBackdropScale.animateTo(
                        1f,
                        resumeTween(
                            backdropCloseProgress(changelogBackdropScale.value),
                            460,
                            OobeCubicOutEasing,
                        ),
                    )
                }
                launch {
                    changelogBackdropBlur.animateTo(
                        0f,
                        resumeTween(1f - changelogBackdropBlur.value / 12f, 460, OobeCubicOutEasing),
                    )
                }
            }
            changelogMounted = false
            changelogPageReady = false
            // 快照撤掉，实时页面重新开始画
            changelogBackdrop = null
            // 下次打开是新挂的整页，等它重新布局（关闭途中又点开时则沿用上一次的结果）
            changelogPageLaidOut = false
        }
    }

    val changelogGestureBase = remember { floatArrayOf(1f, 1f, MORPH_BACKGROUND_SHRINK, 12f) }
    PredictiveBackAnimation(
        enabled = changelogMounted && changelogOpen,
        initialProgress = { changelogFlip.value },
        onGestureStart = {
            // 手势一起即退落定态：退场跟手时 clip/采样跟着回到动画态
            changelogSettled = false
            // 入场没播完就滑返回时，从各动画当前值接着走，不跳回全开
            changelogGestureBase[0] = changelogFlip.value.coerceIn(0f, 1f)
            changelogGestureBase[1] = changelogGrow.value.coerceIn(0f, 1f)
            changelogGestureBase[2] = changelogBackdropScale.value
            changelogGestureBase[3] = changelogBackdropBlur.value
        },
        onProgress = { value ->
            val remain = if (changelogGestureBase[0] > 0f) {
                (value / changelogGestureBase[0]).coerceIn(0f, 1f)
            } else 0f
            changelogFlip.snapTo(value)
            changelogGrow.snapTo(changelogGestureBase[1] * remain)
            changelogBackdropScale.snapTo(1f + (changelogGestureBase[2] - 1f) * remain)
            changelogBackdropBlur.snapTo(changelogGestureBase[3] * remain)
        },
        onDismissed = { changelogOpen = false },
        onCancelled = {
            // 手势中途取消：续播回全开状态
            routeScope.launch {
                coroutineScope {
                    // 取消：接着进场那条曲线跑完剩下的行程，不再借用收起的时长。
                    launch {
                        changelogFlip.animateTo(
                            1f, resumeTween(changelogFlip.value, 600, OobeQuartOutEasing)
                        )
                    }
                    launch {
                        val result = changelogGrow.animateTo(
                            1f, resumeTween(changelogGrow.value, 720, OobeQuartOutEasing)
                        )
                        if (result.endReason == AnimationEndReason.Finished) changelogSettled = true
                    }
                    launch {
                        changelogBackdropScale.animateTo(
                            MORPH_BACKGROUND_SHRINK,
                            resumeTween(
                                backdropOpenProgress(changelogBackdropScale.value),
                                600,
                                OobeQuartOutEasing,
                            ),
                        )
                    }
                    launch {
                        changelogBackdropBlur.animateTo(
                            12f,
                            resumeTween(
                                changelogBackdropBlur.value / 12f, 600, OobeQuartOutEasing
                            ),
                        )
                    }
                }
            }
        },
    )
    // 右上角「更多」与玻璃下拉：触发器由组件自行绘制，此处仅维护开合状态。
    var moreOpen by remember { mutableStateOf(false) }
    val moreFraction = remember { Animatable(0f) }
    val moreSlotTopPx = remember { mutableFloatStateOf(0f) }
    val moreSlotRightPx = remember { mutableFloatStateOf(0f) }
    // 需同时记录浮层位置：占位槽与浮层随页面一起平移，只有相对差值稳定；
    // 直接用槽的 root 坐标当位移会把页面平移算两遍。
    val overlayLeftPx = remember { mutableFloatStateOf(0f) }
    val overlayTopPx = remember { mutableFloatStateOf(0f) }
    val overlayWidthPx = remember { mutableFloatStateOf(0f) }
    val moreMaterialAlpha = remember { mutableFloatStateOf(1f) }
    val shadowPaddingPx = with(LocalDensity.current) { MorphDropdownShadowPadding.toPx() }
    val fallbackAnchorTopPx = with(LocalDensity.current) {
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        (if (statusBarTop > 0.dp) statusBarTop - 20.dp else 17.dp).coerceAtLeast(0.dp).toPx()
    }
    Box(modifier = Modifier.fillMaxSize()) {
        // 翻日志页背景：整页按需录制快照，缩放与模糊作用于快照；
        // 快照覆盖期间不绘制实时页面，避免缩放重排
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NexioTheme.colorScheme.surface)
                .drawWithContent {
                    if (changelogLastRecorded[0] != changelogRecordRequest) {
                        changelogPageLayer.record { this@drawWithContent.drawContent() }
                        changelogLastRecorded[0] = changelogRecordRequest
                        drawLayer(changelogPageLayer)
                    } else if (changelogBackdrop == null) {
                        drawContent()
                    }
                }
        ) {
            DocumentPageScaffold(
                title = ChromeStr.updateSettingsTitle(),
                onBack = { router.popBack() },
                pageBlurDp = { pageBlur.value },
                // 日志页接管时，顶栏（返回 / 更多）的点击先让给页面：点空白等同收起日志页。
                chromeBlocked = changelogMounted && changelogOpen,
                onChromeBlockedTap = { changelogOpen = false },
                endAction = { barAlpha, _, _ ->
                    SideEffect { moreMaterialAlpha.floatValue = barAlpha }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .onGloballyPositioned {
                                val pos = it.positionInRoot()
                                moreSlotTopPx.floatValue = pos.y
                                moreSlotRightPx.floatValue = pos.x + it.size.width
                            }
                    )
                },
                overlay = { backdrop ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (moreOpen) {
                            // 点空白收起
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) { moreOpen = false }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .onGloballyPositioned {
                                    val pos = it.positionInRoot()
                                    overlayLeftPx.floatValue = pos.x
                                    overlayTopPx.floatValue = pos.y
                                    overlayWidthPx.floatValue = it.size.width.toFloat()
                                }
                                .graphicsLayer {
                                    clip = false
                                    // 占位槽顶边减掉阴影外扩，才是菜单内容顶边（相对浮层，去掉页面平移）
                                    val measured = moreSlotTopPx.floatValue - overlayTopPx.floatValue - shadowPaddingPx
                                    translationY = if (measured > 0f) measured else fallbackAnchorTopPx
                                }
                                .offset {
                                    IntOffset(
                                        x = (
                                            moreSlotRightPx.floatValue -
                                                (overlayLeftPx.floatValue + overlayWidthPx.floatValue)
                                            ).roundToInt() + MorphDropdownShadowPadding.roundToPx(),
                                        y = 0,
                                    )
                                },
                            contentAlignment = Alignment.TopEnd,
                        ) {
                            MorphDropdownMenu(
                                show = moreOpen,
                                backdrop = backdrop,
                                fraction = moreFraction,
                                onDismiss = { moreOpen = false },
                                onExpand = {
                                    if (changelogMounted && changelogOpen) {
                                        changelogOpen = false
                                    } else {
                                        moreOpen = true
                                    }
                                },
                                triggerIcon = NexioIcons.More,
                                triggerContentDescription = CommonStr.more(),
                                materialAlpha = moreMaterialAlpha.floatValue,
                                baseStyle = ScheduleSoftGlassStyle,
                            ) {
                                MorphDropdownMenuItem(
                                    text = ChromeStr.updatePreferencesTitle(),
                                    onClick = {
                                        moreOpen = false
                                        router.navigate(AppRoute.UpdatePreferences)
                                    },
                                )
                            }
                        }
                    }
                },
            ) { scrollBehavior, _ ->
                CompositionLocalProvider(LocalMorphSourceExclusions provides morphExclusions) {
                    UpdateSettingsScreen(
                        scrollBehavior = scrollBehavior,
                        updateController = updateController,
                        pageBlur = pageBlur,
                        onOpenChangelog = { origin ->
                            changelogOrigin = origin
                            changelogPageReady = true
                            changelogMounted = true
                            routeScope.launch {
                                changelogBackdropScale.snapTo(1f)
                                changelogBackdropBlur.snapTo(0f)
                                val background = capturePageSnapshot(setOf<Any>(UPDATE_CHANGELOG_SOURCE_ID))
                                changelogBackdrop = background
                                changelogOpen = true
                            }
                        },
                    )
                }
            }
        }

        // 背景快照：按 shrink 居中缩小，四周露出部分用镜像补齐，模糊跟着同一条进度
        changelogBackdrop?.let { snapshot ->
            MirroredSnapshotBackdrop(
                snapshot = snapshot,
                shrink = { changelogBackdropScale.value },
                backgroundColor = NexioTheme.colorScheme.surface,
                blurRadiusPx = { changelogBackdropBlur.value * routeDensity.density },
            )
        }

        // 同一张卡翻出来的日志页：盖在更新页（含顶栏）之上，长满即页面本身
        val cardOrigin = changelogOrigin
        if (changelogMounted && cardOrigin != null) {
            UpdateChangelogMorphLayer(
                origin = cardOrigin,
                flip = { changelogFlip.value },
                grow = { changelogGrow.value },
                settled = changelogSettled,
                pageReady = changelogPageReady,
                onPageLaidOut = { changelogPageLaidOut = true },
                onClose = { changelogOpen = false },
            )
        }
    }
}

/** 更新设置路由（更新通道 / 下载源）。 */
@Composable
fun UpdatePreferencesRoute(router: AppRouter) {
    DocumentPageScaffold(
        title = ChromeStr.updatePreferencesTitle(),
        onBack = { router.popBack() },
    ) { scrollBehavior, backdrop ->
        UpdatePreferencesScreen(
            scrollBehavior = scrollBehavior,
            liquidGlassBackdrop = backdrop,
        )
    }
}

/** 备份中心路由；本机文件能力由宿主注入，未注入的平台只显示云端记录。 */
@Composable
fun BackupCenterRoute(
    router: AppRouter,
    backupFileController: BackupFileController = NoopBackupFileController,
    onHolidayDataChanged: () -> Unit = {},
) {
    val hapticFeedback = LocalHapticFeedback.current
    // 立即备份画在页面外的浮层上（玻璃要折射页面内容），状态由页面写入
    val bottomAction = remember { BackupBottomActionState() }
    DocumentPageScaffold(
        title = ChromeStr.scheduleBackup(),
        onBack = { router.popBack() },
        overlay = { backdrop ->
            BottomActionButton(
                text = bottomAction.busy ?: BackupStr.backupNow(),
                enabled = bottomAction.enabled,
                backdrop = backdrop,
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    bottomAction.onBackup?.invoke()
                },
            )
        },
    ) { scrollBehavior, backdrop ->
        BackupCenterScreen(
            scrollBehavior = scrollBehavior,
            liquidGlassBackdrop = backdrop,
            backupFileController = backupFileController,
            onHolidayDataChanged = onHolidayDataChanged,
            bottomAction = bottomAction,
        )
    }
}

/**
 * AI 文本导入路由。
 *
 * @param onCopyToClipboard 复制提示词到系统剪切板：Android 用 `ClipboardManager`，iOS 用 `UIPasteboard`，桌面用 `Toolkit`；默认空实现。
 */
@Composable
fun AiImportRoute(
    router: AppRouter,
    onCopyToClipboard: (String) -> Unit = {},
) {
    DocumentPageScaffold(
        title = ChromeStr.aiImport(),
        onBack = { router.popBack() },
    ) { scrollBehavior, backdrop ->
        AiImportScreen(
            onBack = { router.popBack() },
            scrollBehavior = scrollBehavior,
            liquidGlassBackdrop = backdrop,
            onCopyToClipboard = onCopyToClipboard,
        )
    }
}

/**
 * 节假日与调休路由。网络请求统一走 `:core` 的 [createHttpService]（iOS 为 NSURLSession，
 * 桌面为 OkHttp），协程调度使用 [ioDispatcher]。
 *
 * @param onHolidayDataChanged 节假日数据变更后的平台副作用（重排提醒、刷新小部件），由 Android 宿主注入。
 */
@Composable
fun HolidaySettingsRoute(
    router: AppRouter,
    onHolidayDataChanged: () -> Unit = {},
) {
    val http = remember { createHttpService(HttpTimeouts(connectSeconds = 10, readSeconds = 10)) }
    val scope = rememberCoroutineScope()
    val currentDate = remember { todayLocalDate() }
    var year by remember { mutableIntStateOf(currentDate.year) }
    var entries by remember { mutableStateOf(HolidayManager.load(year)) }
    var loading by remember { mutableStateOf(false) }
    // 两个分段同层切换（年度安排 / 其他操作），横向平移翻页，不新增页面层级
    var selectedTab by remember { mutableIntStateOf(0) }
    val pageSwitch = rememberPageSwitchState(0)
    LaunchedEffect(selectedTab) { pageSwitch.animateTo(selectedTab) }
    // 拖动时冻结胶囊滑块，松手后强制吸附
    var pillFreezeKey by remember { mutableIntStateOf(0) }
    var pillAlignKey by remember { mutableIntStateOf(0) }

    fun reload() {
        entries = HolidayManager.load(year)
    }

    fun requestYear(targetYear: Int) {
        if (loading) return
        loading = true
        scope.launch {
            try {
                val result = suspendRunCatching {
                    withContext(ioDispatcher) {
                        val response = http.get(HolidayManager.sourceUrlFor(targetYear))
                        check(response.isSuccessful) { "HTTP ${response.code}" }
                        HolidayManager.parseSourceResponseOrThrow(response.text)
                    }
                }.getOrElse {
                    NexioLog.w("HolidaySettingsRoute", "获取 $targetYear 年节假日失败", it)
                    showToast(HolidayStr.fetchFailed())
                    return@launch
                }
                val merged = HolidayManager.mergeApiEntries(targetYear, result)
                if (targetYear == year) reload()
                if (merged && result.isNotEmpty()) {
                    // API 合并后同样需重排提醒并刷新小部件，不能只改本地存储
                    onHolidayDataChanged()
                }
            } finally {
                loading = false
            }
        }
    }

    NativeDocumentActionEffect(NativeDocumentAction(
        symbol = "arrow.clockwise",
        label = if (loading) ChromeStr.updating() else CommonStr.update(),
        enabled = !loading,
        busy = loading,
        onClick = { requestYear(year) },
    ))

    DocumentPageScaffold(
        title = ChromeStr.holidaysTitle(),
        onBack = { router.popBack() },
        headerOverlay = { backdrop, _ ->
            SegmentedControl(
                options = listOf(
                    HolidayStr.tabAnnual(),
                    HolidayStr.tabOther(),
                ),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                selectOnPress = true,
                freezeKey = pillFreezeKey,
                alignKey = pillAlignKey,
                backdrop = backdrop,
                surfaceAlpha = LocalTopBarMaterial.current?.alpha?.invoke() ?: 1f,
                modifier = segmentControlModifier(),
            )
        },
        endAction = { backdropAlpha, shadowAlpha, backdrop ->
            RefreshTopBarAction(
                loading = loading,
                icon = NexioIcons.Normal.Update,
                contentDescription = CommonStr.update(),
                onClick = { requestYear(year) },
                backdrop = backdrop,
                backdropAlpha = backdropAlpha,
                shadowAlpha = shadowAlpha,
            )
        },
    ) { scrollBehavior, backdrop ->
        HorizontalPageSwitch(
            state = pageSwitch,
            pageCount = 2,
            modifier = Modifier.fillMaxSize(),
            // 手势接管：停住滑块
            onGestureStart = { pillFreezeKey++ },
            // 松手回灌落点并吸附滑块
            onGestureEnd = { page ->
                selectedTab = page
                pillAlignKey++
            },
        ) { page ->
            HolidaySettingsScreen(
                scrollBehavior = scrollBehavior,
                liquidGlassBackdrop = backdrop,
                year = year,
                entries = entries,
                onYearChange = { newYear ->
                    year = newYear
                    reload()
                },
                reload = { reload() },
                onHolidayDataChanged = onHolidayDataChanged,
                tab = page,
                topExtra = 64.dp,
                syncing = loading,
                onSync = { requestYear(year) },
            )
        }
    }
}

/**
 * 桌面小部件引导路由。
 *
 * @param onRequestWidgetRefresh Android 注入 `WidgetUpdateCache` 清缓存 + 刷新已安装小部件；桌面/iOS 默认空实现。
 * 引导弹窗文案目前为 Android 措辞，iOS 的 WidgetKit 需提为参数。
 */
@Composable
fun WidgetIntroRoute(
    router: AppRouter,
    onRequestWidgetRefresh: () -> Unit = {},
    /**
     * 拉起系统选图器为组件更换壁纸。Android 注入相册能力；
     * 桌面/iOS 默认空实现，按钮无响应但页面正常渲染。
     */
    onPickWidgetWallpaper: (widthPx: Int, heightPx: Int, onPicked: (ImageBitmap?) -> Unit) -> Unit =
        { _, _, _ -> },
    /** 「自定义」入口（换壁纸浮层）开关；鸿蒙的卡片由 ArkTS 渲染，此预览不可修改 */
    showCustomizeEntry: Boolean = true,
    /** 底部「边距样式」选择器开关：只对安卓 RemoteViews 生效 */
    showPaddingSelector: Boolean = true,
    /** 添加引导文案；null 时按平台走安卓 / iOS 默认文案 */
    guideText: String? = null,
) {
    val hapticFeedback = LocalHapticFeedback.current
    var showGuideDialog by remember { mutableStateOf(false) }
    // 自定义浮层铺满整屏（含状态栏），所以挂在脚手架外侧，而不是页面内容里
    var customizeRequest by remember { mutableStateOf<WidgetCustomizeRequest?>(null) }
    // 浮层已将小部件送回原位但尚未移除，此时可放行页面内的预览
    var customizeSettled by remember { mutableStateOf(false) }
    // 「应用」后自增，强制页面重读壁纸（换图但 key 不变时内部缓存不会失效）
    var wallpaperRevision by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize()) {
        DocumentPageScaffold(
            title = ChromeStr.widgetsTitle(),
            onBack = { router.popBack() },
            overlay = { backdrop ->
                BottomActionButton(
                    text = ChromeStr.addToHomeScreen(),
                    backdrop = backdrop,
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                        showGuideDialog = true
                    },
                )
                OverlayDialog(
                    title = ChromeStr.addWidgetTitle(),
                    show = showGuideDialog,
                    liquidGlassBackdrop = backdrop,
                    onDismissRequest = { showGuideDialog = false }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = guideText ?: if (isIosPlatform) {
                                ChromeStr.widgetGuideIos()
                            } else {
                                ChromeStr.widgetGuideAndroid()
                            },
                            fontSize = 14.sp,
                            lineHeight = 24.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantActions
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        FlatTextButton(
                            text = CommonStr.done(),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                showGuideDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
        ) { scrollBehavior, backdrop ->
            WidgetIntroScreen(
                scrollBehavior = scrollBehavior,
                liquidGlassBackdrop = backdrop,
                onRequestWidgetRefresh = onRequestWidgetRefresh,
                onCustomizeRequest = { customizeRequest = it },
                // 浮层绘制该小部件时页面需隐藏；「已回位、尚未移除」时恢复显示，
                // 避免摘除浮层当帧空白
                hiddenPage = if (customizeSettled) null else customizeRequest?.page,
                wallpaperRevision = wallpaperRevision,
                showCustomizeEntry = showCustomizeEntry,
                showPaddingSelector = showPaddingSelector,
            )
        }

        customizeRequest?.let { request ->
            WidgetCustomizeOverlay(
                request = request,
                onDismiss = {
                    customizeRequest = null
                    customizeSettled = false
                },
                onApply = {
                    customizeRequest = null
                    customizeSettled = false
                    // 桌面组件刷新会同步重绘所有已安装组件的位图（解码、模糊、编码），
                    // 须延到下一帧，避免覆盖摘除浮层当帧的绘制。
                    scope.launch {
                        withFrameNanos { }
                        onRequestWidgetRefresh()
                    }
                },
                // 页面先亮起来（和浮层那份完全重合），顺便读到刚落盘的外观
                onSettled = {
                    wallpaperRevision++
                    customizeSettled = true
                },
                onPickWallpaper = onPickWidgetWallpaper,
            )
        }
    }
}

/**
 * AI 功能路由：免费额度、自带服务商设置与各功能入口。
 */
@Composable
fun AiFeaturesRoute(router: AppRouter) {
    DocumentPageScaffold(
        title = SettingsStr.aiFeatures(),
        onBack = { router.popBack() },
    ) { scrollBehavior, backdrop ->
        AiFeaturesScreen(
            scrollBehavior = scrollBehavior,
            liquidGlassBackdrop = backdrop,
            onOpenMcp = { router.navigate(AppRoute.McpService) },
            onOpenReminder = { router.navigate(AppRoute.CourseReminder) },
            onOpenEduImport = { router.navigate(AppRoute.AiEduUrlEntry) },
            onOpenTextImport = { router.navigate(AppRoute.AiImport) },
        )
    }
}

/**
 * MCP 服务路由：本地服务开关、地址与接入说明。
 *
 * @param onCopyToClipboard 复制服务器地址；各端注入系统剪切板实现，默认空实现。
 */
@Composable
fun McpServiceRoute(
    router: AppRouter,
    onCopyToClipboard: (String) -> Unit = {},
) {
    DocumentPageScaffold(
        title = McpStr.title(),
        onBack = { router.popBack() },
    ) { scrollBehavior, _ ->
        McpServiceScreen(
            scrollBehavior = scrollBehavior,
            onCopyToClipboard = onCopyToClipboard,
        )
    }
}

/**
 * 课程提醒路由。
 *
 * @param reminderController Android 注入 `AndroidReminderController(context)`（闹钟 / 电池优化 / 权限 / 系统设置页跳转）；桌面/iOS 用 [NoopReminderController]。
 * @param testActionLabel 底部测试按钮文案，Android 按设备能力在「测试小米超级岛」/「测试实时活动」间切换后传入。
 * @param onSendTestNotification 传 null 表示该端无测试能力，不渲染按钮。
 */
@Composable
fun CourseReminderRoute(
    router: AppRouter,
    reminderController: ReminderController = NoopReminderController,
    testActionLabel: String = ChromeStr.testNotification(),
    onSendTestNotification: (() -> Unit)? = null,
    /** 本平台没有对应系统概念的权限行（鸿蒙传 EXACT_ALARM/BATTERY/DND/AUTOSTART） */
    hiddenPermissionRows: Set<ReminderPermissionRow> = emptySet(),
) {
    // 浮层状态：浮层本体画在根 Box 里（顶栏之上），与上课时间页的二级编辑页同构
    val appearance = remember { ReminderAppearanceHost() }
    val appearanceDensity = LocalDensity.current
    // 与「卡片 → 整页」同一档：12dp 的整屏模糊，缩放 0.9
    val appearanceBlurPx = remember(appearanceDensity) {
        with(appearanceDensity) { 12.dp.toPx() }
    }

    // 形变背景：整页按需录制一帧，缩放与模糊作用于快照而非实时页面，四周由镜像补齐。
    val pageLayer = rememberGraphicsLayer()
    var pageRecordRequest by remember { mutableIntStateOf(0) }
    val pageLastRecorded = remember { intArrayOf(-1) }
    var pageSnapshot by remember { mutableStateOf<TransitionLayerSnapshot?>(null) }
    val backdropScale = remember { Animatable(1f) }
    val backdropBlur = remember { Animatable(0f) }
    val morphExclusions = rememberMorphSourceExclusions()

    /** 录一帧整页并冻结成背景快照 */
    suspend fun capturePageSnapshot(exclude: Set<Any> = emptySet()): TransitionLayerSnapshot? {
        if (exclude.isNotEmpty()) morphExclusions.excludeSources(exclude)
        try {
            pageRecordRequest++
            while (pageLastRecorded[0] != pageRecordRequest) withFrameNanos { }
            val snapshot = if (pageLayer.size.width > 0 && pageLayer.size.height > 0) {
                TransitionLayerSnapshot(pageLayer)
            } else {
                null
            }
            snapshot?.freezeSource()
            return snapshot
        } finally {
            if (exclude.isNotEmpty()) morphExclusions.restoreSources()
        }
    }

    // 打开：待面板以行大小压到源行上后再拍快照（拍的时候把入口行排除出快照），快照上屏后才放行形变。
    LaunchedEffect(appearance.session) {
        if (appearance.session == 0) return@LaunchedEffect
        // 中途已收起则不再展开
        snapshotFlow { appearance.panelSettled to appearance.mounted }
            .first { [settled, mounted] -> settled || !mounted }
        if (!appearance.mounted) return@LaunchedEffect
        withFrameNanos { }
        val snapshot = capturePageSnapshot(setOf<Any>(REMINDER_ENTRY_SOURCE_ID))
        backdropScale.snapTo(1f)
        backdropBlur.snapTo(0f)
        pageSnapshot = snapshot
        withFrameNanos { }
        appearance.start()
    }

    // 浮层弹窗的采样层：录制「页面快照 + 压暗 + 面板」，只排除弹窗本身；
    // 弹窗由 Scaffold 的 popup 槽绘制，是录制节点的兄弟。范围须铺满全屏，菜单可能探出面板。
    val glassOnDraw: ContentDrawScope.() -> Unit = remember { { drawContent() } }
    val reminderGlass = rememberLayerBackdrop(recordScale = 0.5f, onDraw = glassOnDraw)
    val glassAvailable = remember { !AppMaterialSettings.isNoneTier() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (glassAvailable) {
                        // 常驻挂载，仅在菜单开合时重录：key 变化即录当帧，
                        // 收起动画期间层内仍有内容可采样，玻璃不会突然变空
                        Modifier.layerBackdrop(
                            reminderGlass,
                            recordKey = appearance.expandedMenus > 0,
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            // 录制层：整页（含折叠顶栏与底部测试按钮）。快照覆盖期间实时页面整块不画
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // 快照就位后模糊交给快照层；取不到快照时才回落到实时模糊
                        val radiusPx = if (pageSnapshot == null) backdropBlur.value else 0f
                        renderEffect = if (radiusPx > 0.01f && isRenderEffectSupported()) {
                            BlurEffect(null, radiusPx, radiusPx, TileMode.Clamp)
                        } else {
                            null
                        }
                    }
                    .background(NexioTheme.colorScheme.surface)
                    .drawWithContent {
                        if (pageLastRecorded[0] != pageRecordRequest) {
                            pageLayer.record { this@drawWithContent.drawContent() }
                            pageLastRecorded[0] = pageRecordRequest
                            drawLayer(pageLayer)
                        } else if (pageSnapshot == null) {
                            drawContent()
                        }
                    }
            ) {
                DocumentPageScaffold(
                    title = ChromeStr.courseReminders(),
                    onBack = { router.popBack() },
                    overlay = { backdrop ->
                        if (onSendTestNotification != null) {
                            BottomActionButton(
                                text = testActionLabel,
                                backdrop = backdrop,
                                onClick = onSendTestNotification,
                            )
                        }
                    },
                ) { scrollBehavior, backdrop ->
                    CompositionLocalProvider(LocalMorphSourceExclusions provides morphExclusions) {
                        CourseReminderScreen(
                            scrollBehavior = scrollBehavior,
                            liquidGlassBackdrop = backdrop,
                            reminderController = reminderController,
                            hiddenPermissionRows = hiddenPermissionRows,
                            appearanceHost = appearance,
                        )
                    }
                }
            }

            // 背景快照：缩放 + 模糊的都是它
            pageSnapshot?.let { snapshot ->
                MirroredSnapshotBackdrop(
                    snapshot = snapshot,
                    shrink = { backdropScale.value },
                    modifier = Modifier.fillMaxSize(),
                    backgroundColor = NexioTheme.colorScheme.surface,
                    blurRadiusPx = { backdropBlur.value },
                )
            }

            if (appearance.attached) {
                ReminderAppearanceLayer(
                    host = appearance,
                    glassBackdrop = if (glassAvailable) reminderGlass else null,
                    // 背景模糊/缩放由 morph 统一驱动（含续开、打断）
                    backgroundScale = backdropScale,
                    backgroundBlur = backdropBlur,
                    backgroundBlurTarget = appearanceBlurPx,
                    onClosed = {
                        pageSnapshot = null
                        appearance.entrySnapshot = null
                    },
                )
            }
        }
    }
}

/** WebDAV 配置路由：服务器参数、连接测试，以及底部「立即恢复」最新云端备份。 */
@Composable
fun WebDavSettingsRoute(
    router: AppRouter,
    backupFileController: BackupFileController = NoopBackupFileController,
    onHolidayDataChanged: () -> Unit = {},
) {
    var connected by remember { mutableStateOf(false) }
    var onTestConnection by remember { mutableStateOf({}) }
    // 「立即恢复」画在页面外的浮层上（玻璃要折射页面内容），状态由页面写入
    val bottomAction = remember { WebDavBottomActionState() }
    val hapticFeedback = LocalHapticFeedback.current

    NativeDocumentActionEffect(NativeDocumentAction(
        symbol = if (connected) "checkmark" else "play.fill",
        label = if (connected) ChromeStr.connected() else ChromeStr.testConnection(),
        successful = connected,
        onClick = { onTestConnection() },
    ))

    DocumentPageScaffold(
        title = ChromeStr.webdavBackup(),
        onBack = { router.popBack() },
        endAction = { backdropAlpha, shadowAlpha, backdrop ->
            IconButton(
                onClick = { onTestConnection() },
                backdrop = backdrop,
                icon = if (connected) NexioIcons.Ok else NexioIcons.Play,
                contentDescription = if (connected) ChromeStr.connected() else ChromeStr.testConnection(),
                backdropAlpha = backdropAlpha,
                shadowAlpha = shadowAlpha,
                iconOffset = if (!connected) DpOffset(x = 2.dp, y = 0.dp) else DpOffset.Zero,
                iconTint = if (connected) Color(0xFF4CAF50) else Color.Unspecified,
            )
        },
        overlay = { backdrop ->
            BottomActionButton(
                text = bottomAction.busy ?: BackupStr.restoreNow(),
                enabled = bottomAction.enabled,
                backdrop = backdrop,
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    bottomAction.onClick?.invoke()
                },
            )
        },
    ) { scrollBehavior, _ ->
        WebDavSettingsScreen(
            scrollBehavior = scrollBehavior,
            onConnectedChange = { connected = it },
            onTestConnectionReady = { onTestConnection = it },
            onHolidayDataChanged = onHolidayDataChanged,
            bottomAction = bottomAction,
            backupFileController = backupFileController,
        )
    }
}

/**
 * 课表导入 / 导出（共用 [BackupAndMigrationScreen]，仅 [mode] 不同）。
 *
 * [switchableModes] 非空时启用「导入导出」胶囊切换页，留空为单模式页。
 * 入口须走路由，不能是独立 Activity。
 *
 * @param scheduleFileController Android 注入 `AndroidScheduleFileController(context)`；iOS/桌面用 [NoopScheduleFileController]（点导入会提示不可用）。
 */
@Composable
fun BackupAndMigrationRoute(
    router: AppRouter,
    mode: ScheduleDataManageMode,
    /** 非空时启用胶囊切换页。 */
    switchableModes: List<ScheduleDataManageMode> = emptyList(),
    scheduleFileController: ScheduleFileController = NoopScheduleFileController,
    onFetchShareCode: suspend (code: String) -> Result<ShareCodeFetchResult> =
        { Result.failure(IllegalStateException(ChromeStr.platformUnsupported(ChromeStr.shareCodeImport()))) },
    onImportThirdParty: suspend (source: ThirdPartyShareSource, code: String)
    -> Result<ThirdPartySharePayload> =
        { source, _ -> Result.failure(IllegalStateException(ChromeStr.platformUnsupported(source.displayName))) },
    onShareSchedule: (scheduleName: String, onSharingChanged: (Boolean) -> Unit) -> Unit = { _, _ -> },
    onExportToWearable: suspend (scheduleName: String) -> String? = { null },
    watchSyncController: WatchSyncController = NoopWatchSyncController,
    onSyncToCalendar: suspend (scheduleName: String) -> CalendarSyncResult = { CalendarSyncResult.Unsupported },
    showShareCodeExport: Boolean = true,
    showCalendarSync: Boolean = true,
    showWearableExport: Boolean = true,
    showWatchExport: Boolean = true,
) {
    val switchable = switchableModes.size > 1
    val pageCount = switchableModes.size.coerceAtLeast(1)
    val initialPage = switchableModes.indexOf(mode).coerceIn(0, pageCount - 1)
    // selectedTab 由胶囊与页面手势松手写入
    var selectedTab by remember(mode) { mutableIntStateOf(initialPage) }
    val pageSwitch = rememberPageSwitchState(initialPage)
    LaunchedEffect(switchable, selectedTab, pageCount) {
        if (switchable) pageSwitch.animateTo(selectedTab.coerceIn(0, pageCount - 1))
    }
    // 拖动时冻结滑块，松手后强制吸附
    var pillFreezeKey by remember(mode) { mutableIntStateOf(0) }
    var pillAlignKey by remember(mode) { mutableIntStateOf(0) }
    val goToPage: (Int) -> Unit = { index ->
        selectedTab = index.coerceIn(0, pageCount - 1)
    }
    val title = ChromeStr.importExport()
    DocumentPageScaffold(
        title = title,
        onBack = { router.popBack() },
        headerOverlay = if (switchable) {
            { backdrop, _ ->
                SegmentedControl(
                    options = switchableModes.map { modeTabLabel(it) },
                    selectedIndex = selectedTab.coerceIn(0, switchableModes.lastIndex),
                    onSelect = goToPage,
                    selectOnPress = true,
                    freezeKey = pillFreezeKey,
                    alignKey = pillAlignKey,
                    backdrop = backdrop,
                    surfaceAlpha = LocalTopBarMaterial.current?.alpha?.invoke() ?: 1f,
                    modifier = segmentControlModifier(),
                )
            }
        } else null,
    ) { scrollBehavior, backdrop ->
        // 两页与单模式页共用参数表
        val screen: @Composable (ScheduleDataManageMode, Dp) -> Unit = { pageMode, topExtra ->
            BackupAndMigrationScreen(
                scrollBehavior = scrollBehavior,
                liquidGlassBackdrop = backdrop,
                mode = pageMode,
                topExtra = topExtra,
                scheduleFileController = scheduleFileController,
                onFetchShareCode = onFetchShareCode,
                onImportThirdParty = onImportThirdParty,
                onShareSchedule = onShareSchedule,
                onExportToWearable = onExportToWearable,
                watchSyncController = watchSyncController,
                onSyncToCalendar = onSyncToCalendar,
                showShareCodeExport = showShareCodeExport,
                showCalendarSync = showCalendarSync,
                showWearableExport = showWearableExport,
                showWatchExport = showWatchExport,
            )
        }
        if (switchable) {
            HorizontalPageSwitch(
                state = pageSwitch,
                pageCount = pageCount,
                modifier = Modifier.fillMaxSize(),
                // 手势接管：停住滑块
                onGestureStart = { pillFreezeKey++ },
                // 松手回灌落点并吸附滑块
                onGestureEnd = { page ->
                    selectedTab = page
                    pillAlignKey++
                },
            ) { page ->
                screen(switchableModes[page], 64.dp)
            }
        } else {
            screen(mode, 0.dp)
        }
    }
}

/** 导入导出页胶囊短标签。 */
private fun modeTabLabel(mode: ScheduleDataManageMode): String = when (mode) {
    ScheduleDataManageMode.Import -> ChromeStr.importTab()
    ScheduleDataManageMode.Export -> ChromeStr.exportTab()
}

/**
 * 上课时间。
 *
 * 比普通文档页多一层结构：外层 `Box` 负责背景模糊动画；
 * 二级编辑页 [TimeConfigEditScreen] 渲染在 [DocumentPageScaffold] 之外，避免被顶栏裁切。
 *
 * @param isInFreeformWindow Android 读宿主 `MainActivity` 的 Compose 状态（子页拿不到自己的 Activity 回调）；桌面/iOS 传 false。
 */
@Composable
fun CourseTimeSettingsRoute(
    router: AppRouter,
    isInFreeformWindow: Boolean = false,
) {
    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current
    val repository = remember { CourseRepository() }
    val coroutineScope = rememberCoroutineScope()

    // 与课程管理页同口径读 Compose 容器尺寸，跨平台一致
    val screenWidth = windowInfo.containerSize.width.toFloat()
    val screenHeight = windowInfo.containerSize.height.toFloat()
    // 圆角：统一从屏幕圆角入口取值，读不到时四角兜底 20dp
    val screenCornerRadius = rememberScreenCornerRadiiPx()

    var currentPage by remember { mutableStateOf("select") }
    NativeDocumentOverlayEffect(currentPage == "edit")
    // 列表状态提到外壳：滚动中需为顶栏采样层补录，静止后停止录制
    val timeListState = rememberLazyListState()
    val nativeBarInset = (LocalNativeDocumentChrome.current?.barInset ?: 0.0).dp
    var editingExitStarted by remember { mutableStateOf(false) }
    var editingConfig by remember { mutableStateOf<TimeConfig?>(null) }
    var editingRoutineId by remember { mutableStateOf<Long?>(null) }
    var editingCardBounds by remember { mutableStateOf<TimeConfigCardBounds?>(null) }
    /** 编辑页是否已放行展开动画（上屏卡态、排除源行拍完快照之后） */
    var editMorphStarted by remember { mutableStateOf(false) }
    var listRefreshTrigger by remember { mutableIntStateOf(0) }
    // 列表页持有卡片本体，这里只留快照完成转场
    var cardSnapshot by remember { mutableStateOf<TransitionLayerSnapshot?>(null) }

    // 形变背景：整页按需录制一层，缩放作用于快照而非实时页面，露出部分由镜像补齐。
    val pageLayer = rememberGraphicsLayer()
    var pageRecordRequest by remember { mutableIntStateOf(0) }
    val pageLastRecorded = remember { intArrayOf(-1) }
    var editBackgroundSnapshot by remember { mutableStateOf<TransitionLayerSnapshot?>(null) }
    val editBackgroundScale = remember { Animatable(1f) }
    val morphExclusions = rememberMorphSourceExclusions()

    /** 录一帧整页并冻结成背景快照 */
    suspend fun capturePageSnapshot(exclude: Set<Any> = emptySet()): TransitionLayerSnapshot? {
        if (exclude.isNotEmpty()) morphExclusions.excludeSources(exclude)
        try {
            pageRecordRequest++
            while (pageLastRecorded[0] != pageRecordRequest) withFrameNanos { }
            val snapshot = if (pageLayer.size.width > 0 && pageLayer.size.height > 0) {
                TransitionLayerSnapshot(pageLayer)
            } else {
                null
            }
            snapshot?.freezeSource()
            return snapshot
        } finally {
            if (exclude.isNotEmpty()) morphExclusions.restoreSources()
        }
    }

    val managePageBlurRadius = remember { Animatable(0f) }
    val editLiquidGlassBackdrop = rememberLayerBackdrop()
    var pageBoundsInWindow by remember { mutableStateOf(Rect.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { pageBoundsInWindow = it.boundsInWindow() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // 快照就位后模糊交给快照层，取不到快照时才回落实时模糊；
                    // 半径在绘制阶段计算，避免动画期间重组
                    val blurRadiusPx = if (editBackgroundSnapshot == null) {
                        managePageBlurRadius.value * density.density
                    } else {
                        0f
                    }
                    renderEffect = if (blurRadiusPx > 0.01f && isRenderEffectSupported()) {
                        BlurEffect(null, blurRadiusPx, blurRadiusPx, TileMode.Clamp)
                    } else null
                }
                .background(NexioTheme.colorScheme.surface)
                .drawWithContent {
                    if (pageLastRecorded[0] != pageRecordRequest) {
                        pageLayer.record { this@drawWithContent.drawContent() }
                        pageLastRecorded[0] = pageRecordRequest
                        drawLayer(pageLayer)
                    } else if (editBackgroundSnapshot == null) {
                        drawContent()
                    }
                }
        ) {
            DocumentPageScaffold(
                title = ChromeStr.classTimeSettings(),
                onBack = { router.popBack() },
                recordKey = remember(listRefreshTrigger, currentPage, editingRoutineId) {
                    listOf(listRefreshTrigger, currentPage, editingRoutineId)
                },
                mustRecord = remember(timeListState) { { timeListState.isScrollInProgress } },
            ) { scrollBehavior, liquidGlassBackdrop ->
                CompositionLocalProvider(LocalMorphSourceExclusions provides morphExclusions) {
                CourseTimeSettingsScreen(
                    onEditRoutine = { routine, baseConfig, bounds ->
                        editingExitStarted = false
                        editingConfig = baseConfig.effectiveFor(routine.id)
                        editingRoutineId = routine.id
                        editingCardBounds = bounds
                        cardSnapshot = bounds.snapshot
                        editMorphStarted = false
                        coroutineScope.launch {
                            if (editingExitStarted || currentPage == "edit") return@launch
                            currentPage = "edit"
                            val background = capturePageSnapshot(setOf<Any>(routine.id))
                            editBackgroundScale.snapTo(1f)
                            editBackgroundSnapshot = background
                            // 快照层写入后下一帧组合即上屏（替换实时页面）
                            withFrameNanos { }
                            editMorphStarted = true
                        }
                    },
                    refreshTrigger = listRefreshTrigger,
                    scrollBehavior = scrollBehavior,
                    liquidGlassBackdrop = liquidGlassBackdrop,
                    listState = timeListState,
                )
                }
            }
        }

        // 编辑页背景：整页快照缩放，露出部分用同一张图的镜像补齐，不缩放实时页面
        editBackgroundSnapshot?.let { background ->
            MirroredSnapshotBackdrop(
                snapshot = background,
                shrink = { editBackgroundScale.value },
                modifier = Modifier.fillMaxSize(),
                backgroundColor = NexioTheme.colorScheme.surface,
                blurRadiusPx = { managePageBlurRadius.value * density.density },
            )
        }

        // 编辑页渲染在脚手架外面
        if (currentPage == "edit") {
            editingConfig?.let { config ->
                val bounds = editingCardBounds
                // 编辑页在本页坐标里的可用区域：顶部还要让出原生栏（consumeWindowInsets 会下推内容）。
                val pageTopInsetPx = with(density) { nativeBarInset.toPx() }
                val pageWidthPx = pageBoundsInWindow.width.takeIf { it > 0f } ?: screenWidth
                val pageHeightPx = (pageBoundsInWindow.height - pageTopInsetPx)
                    .takeIf { it > 0f } ?: screenHeight
                Box(Modifier.fillMaxSize().consumeWindowInsets(PaddingValues(top = nativeBarInset))) {
                    TimeConfigEditScreen(
                        timeConfig = config,
                        routineId = editingRoutineId ?: 0L,
                        onBackStart = { editingExitStarted = true },
                        backgroundScale = editBackgroundScale,
                        backgroundBlur = managePageBlurRadius,
                        onBack = {
                            currentPage = "select"
                            editingConfig = null
                            editingRoutineId = null
                            editingCardBounds = null
                            cardSnapshot = null
                            editBackgroundSnapshot = null
                        },
                        onSave = { savedConfig ->
                            val saved = editingRoutineId?.let { routineId ->
                                repository.saveRoutine(routineId, savedConfig, savedConfig.name)
                            } ?: false
                            if (!saved) {
                                showToast(ChromeStr.saveFailedRetry())
                            }
                            listRefreshTrigger++
                        },
                        cardLeft = (bounds?.left ?: 0f) - pageBoundsInWindow.left,
                        cardTop = (bounds?.top ?: 0f) - pageBoundsInWindow.top - pageTopInsetPx,
                        cardWidth = bounds?.width ?: pageWidthPx,
                        cardHeight = bounds?.height ?: (pageHeightPx * 0.2f),
                        screenWidth = pageWidthPx,
                        screenHeight = pageHeightPx,
                        screenCornerRadius = screenCornerRadius,
                        cardStartCornerRadius = 20f,
                        cardSnapshot = cardSnapshot,
                        isFabCreation = false,
                        onDeleteRoutine = { routineId ->
                            repository.deleteRoutine(routineId)
                            listRefreshTrigger++
                        },
                        liquidGlassBackdrop = editLiquidGlassBackdrop,
                        morphStarted = editMorphStarted,
                    )
                }
            }
        }
    }
}

/** 一次课程编辑会话的业务数据：卡片几何/快照、可编辑课程与自动删除标记；生命周期由 NexioUI 协调器管理。 */
private class CourseEditPayload(
    initialCourses: List<Course>,
    val cardLeft: Float,
    val cardTop: Float,
    val cardWidth: Float,
    val cardHeight: Float,
    val cardSnapshot: TransitionLayerSnapshot?,
    initialCardColor: Color,
    val cardAlpha: Float,
) {
    var courses by mutableStateOf(initialCourses)
    var cardColor by mutableStateOf(initialCardColor)
    var pendingAutoExitDeleteIds by mutableStateOf<Set<String>>(emptySet())
}

/** 并行形变的共享背景层：在独立组合作用域里订阅快照，快照切换不重组整张课程管理页。 */
@Composable
private fun CourseEditMorphBackdrop(
    morph: ParallelMorphCoordinator<CourseEditPayload>,
) {
    val density = LocalDensity.current
    morph.backgroundSnapshot?.let { background ->
        MirroredSnapshotBackdrop(
            snapshot = background,
            shrink = { morph.backdropScale() },
            modifier = Modifier.fillMaxSize(),
            backgroundColor = NexioTheme.colorScheme.surface,
            blurRadiusPx = { morph.backdropBlur() * 12f * density.density },
        )
    }
}

/**
 * 并行会话列表宿主：订阅会话列表的增删并逐个挂载覆盖层。
 * 列表变化只重组这里，不再连带重组整条课程管理路由和背后列表。
 */
@Composable
private fun CourseEditSessionHost(
    editMorph: ParallelMorphCoordinator<CourseEditPayload>,
    windowInfo: WindowInfo,
    screenCornerRadius: ScreenCornerRadiiPx,
    sectionTimes: Map<Int, String>,
    totalWeeks: Int,
    density: Density,
    onClickBackgroundCard: (Offset) -> Unit,
    onUpdateCourse: (Course) -> Unit,
    onAddCourse: (Course) -> Unit,
    onDeleteCourse: (String) -> Unit,
    getConflictHints: (
        dayOfWeek: Int,
        startSection: Int,
        endSection: Int,
        weeks: Set<Int>,
        excludeIds: Set<String>,
        startTime: String?,
        endTime: String?,
    ) -> List<CourseConflictHint>,
) {
    val sessions = editMorph.sessions
    // 退出中的旧会话继续播完；点开的新会话在上层并行展开，新会话打开即以起点卡态上屏
    sessions.forEach { session ->
        key(session.id) {
            CourseEditSessionOverlay(
                session = session,
                editMorph = editMorph,
                windowInfo = windowInfo,
                screenCornerRadius = screenCornerRadius,
                sectionTimes = sectionTimes,
                totalWeeks = totalWeeks,
                density = density,
                onClickBackgroundCard = onClickBackgroundCard,
                onUpdateCourse = onUpdateCourse,
                onAddCourse = onAddCourse,
                onDeleteCourse = onDeleteCourse,
                getConflictHints = getConflictHints,
            )
        }
    }
}

/**
 * 单个编辑会话的覆盖层：把 `session.started` 等会话状态的读取限制在自身重组作用域内，
 * 新会话放行动画或状态切换时不会让路由和背后的课程管理列表跟着重组。
 */
@Composable
private fun CourseEditSessionOverlay(
    session: ParallelMorphSession<CourseEditPayload>,
    editMorph: ParallelMorphCoordinator<CourseEditPayload>,
    windowInfo: WindowInfo,
    screenCornerRadius: ScreenCornerRadiiPx,
    sectionTimes: Map<Int, String>,
    totalWeeks: Int,
    density: Density,
    onClickBackgroundCard: (Offset) -> Unit,
    onUpdateCourse: (Course) -> Unit,
    onAddCourse: (Course) -> Unit,
    onDeleteCourse: (String) -> Unit,
    getConflictHints: (
        dayOfWeek: Int,
        startSection: Int,
        endSection: Int,
        weeks: Set<Int>,
        excludeIds: Set<String>,
        startTime: String?,
        endTime: String?,
    ) -> List<CourseConflictHint>,
) {
    val data = session.payload
    val liquidGlassBackdrop = rememberLayerBackdrop()
    HalfResBlurBox(
        blurRadiusPx = {
            if (session.exiting) editMorph.otherBackdropBlur(session) * 12f * density.density else 0f
        },
        modifier = Modifier.fillMaxSize(),
    ) {
    CourseEditScreen(
        courses = data.courses,
        cardLeft = data.cardLeft,
        cardTop = data.cardTop,
        cardWidth = data.cardWidth,
        cardHeight = data.cardHeight,
        screenWidth = windowInfo.containerSize.width.toFloat(),
        screenHeight = windowInfo.containerSize.height.toFloat(),
        screenCornerRadius = screenCornerRadius,
        cardSnapshot = data.cardSnapshot,
        cardColor = data.cardColor,
        cardAlpha = data.cardAlpha,
        morphStartSignal = { session.started },
        onMorph = { morph -> session.attachMorph(morph) },
        onBackStart = { editMorph.onExitStart(session) },
        onReopen = { editMorph.onReopen(session) },
        onBack = { editMorph.onExitFinished(session) },
        onExitTapOutsideCard = { tap ->
            if (session.exiting) onClickBackgroundCard(tap)
        },
        cardSourceScale = { editMorph.otherBackdropScale(session) },
        onCourseUpdated = { course ->
            onUpdateCourse(course)
            data.courses = data.courses.map { if (it.id == course.id) course else it }
        },
        onCourseAdded = { course ->
            onAddCourse(course)
            data.courses += course
        },
        onDeleteCourse = { courseId ->
            if (data.courses.size > 1) {
                onDeleteCourse(courseId)
            } else {
                data.pendingAutoExitDeleteIds = setOf(courseId)
            }
            data.courses = data.courses.filter { it.id != courseId }
        },
        onColorChanged = { colorRes ->
            data.cardColor = Color(colorRes)
        },
        getConflictHints = getConflictHints,
        liquidGlassBackdrop = liquidGlassBackdrop,
        sectionTimes = sectionTimes,
        totalWeeks = totalWeeks,
    )
    }
}

/**
 * 课程管理。与 [CourseTimeSettingsRoute] 同构，但多两块必须在模糊层之外的叠加内容：
 * 快捷菜单（遮罩 + 卡片快照 + [ShortcutMenu]）与 [CourseEditScreen]。
 * 二者不能放入 `DocumentPageScaffold` 的 `overlay`（位于采样层内部），须作为根 `Box` 的
 * 兄弟节点，否则会跟随页面一起被模糊或缩放。
 *
 * @param isInFreeformWindow 自由小窗 / 分屏判定，Android 宿主注入。
 */
@Suppress("UseOfNonLambdaOffsetOverload")
@Composable
fun CourseManageRoute(
    router: AppRouter,
    isInFreeformWindow: Boolean = false,
) {
    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current
    val coroutineScope = rememberCoroutineScope()
    val courseViewModel = courseViewModel()
    val settingsViewModel = settingsViewModel()
    val sectionTimes by settingsViewModel.sectionTimes.collectAsState()
    val totalWeeks by courseViewModel.totalWeeks.collectAsState()
    // 采样层指纹：课程增删改、选中或形变态变化时才重录（recordKey 为 null 会每帧录制整页）
    val coursesVersion by courseViewModel.dataVersion.collectAsState()
    // 列表状态提到外壳：滚动中需为顶栏采样层补录，静止后停止录制
    val manageGridState = rememberLazyStaggeredGridState()

    val cardHitRegistry = remember { CourseCardHitRegistry() }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }

    // 形变背景：整页按需录制一层，缩放作用于快照而非实时页面，露出部分由镜像补齐。
    val pageLayer = rememberGraphicsLayer()
    var pageRecordRequest by remember { mutableIntStateOf(0) }
    val pageLastRecorded = remember { intArrayOf(-1) }
    val morphExclusions = rememberMorphSourceExclusions()

    var shrinkingCourseIds by remember { mutableStateOf(setOf<String>()) }
    // 本次新建的课程 id，退出本页时清理；打开过编辑的课程 id，避免误删已修改的
    var createdCourseIds by remember { mutableStateOf(setOf<String>()) }
    var editedCourseIds by remember { mutableStateOf(setOf<String>()) }

    /** 录一帧整页并冻结成背景快照；排除与恢复包在同一个 try/finally 里，取消也会恢复源绘制。 */
    suspend fun capturePageSnapshot(exclude: Set<Any> = emptySet()): TransitionLayerSnapshot? {
        if (exclude.isNotEmpty()) morphExclusions.excludeSources(exclude)
        try {
            pageRecordRequest++
            while (pageLastRecorded[0] != pageRecordRequest) withFrameNanos { }
            val snapshot = if (pageLayer.size.width > 0 && pageLayer.size.height > 0) {
                TransitionLayerSnapshot(pageLayer)
            } else {
                null
            }
            snapshot?.freezeSource()
            return snapshot
        } finally {
            if (exclude.isNotEmpty()) morphExclusions.restoreSources()
        }
    }

    // 并行形变会话与共享背景快照的通用协调交给 NexioUI；宿主只管录制、页面内容和点击穿透。
    val editMorph = rememberParallelMorphCoordinator<CourseEditPayload>(
        captureBackdrop = { exclude -> capturePageSnapshot(exclude) },
        onSessionRemoved = { session ->
            val deleteIds = session.payload.pendingAutoExitDeleteIds
            if (deleteIds.isNotEmpty()) {
                shrinkingCourseIds = shrinkingCourseIds + deleteIds
                coroutineScope.launch {
                    delay(300.milliseconds)
                    deleteIds.forEach { id -> courseViewModel.deleteCourse(id) }
                    shrinkingCourseIds = shrinkingCourseIds - deleteIds
                }
            }
        },
    )
    val hasEditScreen = editMorph.hasSessions

    /** 新建一次课程编辑：当前有未退出（挡满全屏）的会话时忽略；退出中的会话不影响。 */
    fun openEditSession(
        courses: List<Course>,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        snapshot: TransitionLayerSnapshot?,
        color: Color,
        alpha: Float,
    ) {
        if (editMorph.hasBlockingSession) return
        // 打开即视为已编辑
        editedCourseIds = editedCourseIds + courses.map { it.id }
        editMorph.open(
            sourceIds = courses.map { courseMorphSourceId(it.id) }.toSet(),
            payload = CourseEditPayload(
                initialCourses = courses,
                cardLeft = left,
                cardTop = top,
                cardWidth = width,
                cardHeight = height,
                cardSnapshot = snapshot,
                initialCardColor = color,
                cardAlpha = alpha,
            ),
        )
    }

    /** 退出中点击被旧页面的遮罩接住：把屏幕坐标按当前背景缩放换回页面坐标，命中下层卡片就打开它。 */
    fun clickBackgroundCardAt(tap: Offset) {
        if (rootSize.width <= 0 || rootSize.height <= 0) return
        val scale = editMorph.backdropScale().coerceIn(0.01f, 1f)
        val centerX = rootSize.width * 0.5f
        val centerY = rootSize.height * 0.5f
        val page = Offset(
            centerX + (tap.x - centerX) / scale,
            centerY + (tap.y - centerY) / scale,
        )
        if (page.x !in 0f..rootSize.width.toFloat() || page.y !in 0f..rootSize.height.toFloat()) return
        cardHitRegistry.clickAt(page)
    }

    var showShortcutMenu by remember { mutableStateOf(false) }
    var shortcutMenuPosition by remember { mutableStateOf(Offset.Zero) }
    var shortcutMenuCourses by remember { mutableStateOf<List<Course>>(emptyList()) }
    var shortcutMenuHeight by remember { mutableFloatStateOf(0f) }
    var shortcutMenuCardWidth by remember { mutableFloatStateOf(0f) }
    var shortcutMenuCardHeight by remember { mutableFloatStateOf(0f) }
    val shortcutMenuBlurRadius = remember { Animatable(0f) }
    val shortcutMenuCardScale = remember { Animatable(1f) }
    val shortcutMenuPageScale = remember { Animatable(1f) }
    var shortcutMenuSnapshot by remember { mutableStateOf<TransitionLayerSnapshot?>(null) }
    var editingCourse by remember { mutableStateOf<Course?>(null) }

    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var pendingDeleteCourses by remember { mutableStateOf<List<Course>>(emptyList()) }

    var courseDialogVisible by remember { mutableStateOf(false) }
    NativeDocumentOverlayEffect(hasEditScreen || showShortcutMenu || showDeleteConfirmDialog || courseDialogVisible)

    DisposableEffect(Unit) {
        onDispose {
            val coursesToDelete = createdCourseIds - editedCourseIds
            coursesToDelete.forEach { courseId: String ->
                courseViewModel.deleteCourse(courseId)
            }
        }
    }

    LaunchedEffect(showShortcutMenu) {
        if (showShortcutMenu) {
            launch { shortcutMenuBlurRadius.animateTo(10f, tween(280)) }
            launch { shortcutMenuCardScale.animateTo(1.04f, tween(280)) }
            launch { shortcutMenuPageScale.animateTo(0.98f, tween(280)) }
        } else {
            launch { shortcutMenuBlurRadius.animateTo(0f, tween(250)) }
            launch { shortcutMenuCardScale.animateTo(1f, tween(250)) }
            launch { shortcutMenuPageScale.animateTo(1f, tween(250)) }
        }
    }

    // 菜单开着时由它接管返回，否则交给 AppNavHost
    NavigationBackHandlerFor(
        enabled = showShortcutMenu,
        onBackCompleted = { showShortcutMenu = false },
        onBackCancelled = {},
    )

    // 圆角：统一从屏幕圆角入口取值，读不到时四角兜底 20dp
    val screenCornerRadius = rememberScreenCornerRadiiPx()

    // 快捷菜单采课程管理页的内容层（空层渲染不出材质）
    val shortcutMenuBackdrop = rememberLayerBackdrop()
    var managePageBackdrop by remember { mutableStateOf<GlassBackdrop?>(null) }

    Box(modifier = Modifier.fillMaxSize().onSizeChanged { rootSize = it }) {
        // 主内容（快捷菜单模糊 + 页面缩放）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // renderEffect 在绘制阶段赋半径，避免动画每帧重组整页；
                    // 编辑形变的缩放/模糊作用于背景快照，实时页面这里只处理快捷菜单
                    val blurAnim = if (shortcutMenuBlurRadius.value > 0.01f) shortcutMenuBlurRadius.value else 0f
                    renderEffect = if (blurAnim > 0.01f && isRenderEffectSupported()) {
                        val blurPx = blurAnim.dp.toPx()
                        BlurEffect(null, blurPx, blurPx, TileMode.Clamp)
                    } else null
                    scaleX = shortcutMenuPageScale.value
                    scaleY = shortcutMenuPageScale.value
                }
                .background(NexioTheme.colorScheme.surface)
                .drawWithContent {
                    // 只在被请求时录一帧整页（形变背景用）；快照覆盖期间实时页面整块不画，
                    // 但换背景快照（排除集合变了）时仍要按最新排除重录一帧。
                    if (pageLastRecorded[0] != pageRecordRequest) {
                        pageLayer.record { this@drawWithContent.drawContent() }
                        pageLastRecorded[0] = pageRecordRequest
                        drawLayer(pageLayer)
                    } else if (editMorph.backgroundSnapshot == null) {
                        drawContent()
                    }
                }
        ) {
            DocumentPageScaffold(
                title = ChromeStr.courseManage(),
                onBack = { router.popBack() },
                recordKey = remember(
                    coursesVersion, shrinkingCourseIds,
                    hasEditScreen, showShortcutMenu, showDeleteConfirmDialog,
                    courseDialogVisible, editingCourse?.id,
                ) {
                    listOf(
                        coursesVersion, shrinkingCourseIds,
                        hasEditScreen, showShortcutMenu, showDeleteConfirmDialog,
                        courseDialogVisible, editingCourse?.id,
                    )
                },
                mustRecord = remember(manageGridState) { { manageGridState.isScrollInProgress } },
            ) { scrollBehavior, liquidGlassBackdrop ->
                SideEffect { managePageBackdrop = liquidGlassBackdrop }
                CompositionLocalProvider(LocalMorphSourceExclusions provides morphExclusions) {
                    CourseManageScreen(
                        scrollBehavior = scrollBehavior,
                        gridState = manageGridState,
                        cardHitRegistry = cardHitRegistry,
                        shrinkingCourseIds = shrinkingCourseIds,
                        sectionTimes = sectionTimes,
                        onDialogVisibilityChanged = { courseDialogVisible = it },
                        onNewCourseCreated = { course ->
                            courseViewModel.addCourse(course)
                            createdCourseIds = createdCourseIds + course.id
                        },
                        onCourseUpdated = { oldName, course ->
                            courseViewModel.updateCoursesByName(oldName, course)
                        },
                        onEditDismiss = {
                            editingCourse = null
                        },
                        pendingEditCourse = editingCourse,
                        onCourseLongPressLayer = { courses, left, top, width, height, snapshot ->
                            shortcutMenuCourses = courses
                            shortcutMenuPosition = Offset(left, top)
                            shortcutMenuCardWidth = width
                            shortcutMenuCardHeight = height
                            shortcutMenuSnapshot = snapshot
                            showShortcutMenu = true
                        },
                        onDeleteCourses = { courses ->
                            coroutineScope.launch {
                                courses.forEach { course ->
                                    courseViewModel.deleteCourse(course.id)
                                }
                            }
                        },
                        deleteConfirmShow = showDeleteConfirmDialog,
                        deleteConfirmCourses = pendingDeleteCourses,
                        onDeleteConfirmDismiss = { showDeleteConfirmDialog = false },
                        onCourseClick = { courses, left, top, width, height, snapshot, color, alpha ->
                            openEditSession(courses, left, top, width, height, snapshot, color, alpha)
                        },
                        liquidGlassBackdrop = liquidGlassBackdrop,
                    )
                }
            }
        }

        // 编辑页背景：整页快照缩放，露出部分用同一张图的镜像补齐，不缩放实时页面。
        // 多个并行会话时缩放取更小、模糊取更大：A 退出中 B 展开，B 的进度追上后由 B 接管继续缩小/模糊。
        CourseEditMorphBackdrop(morph = editMorph)

        // 编辑页在模糊层之上：退出中的旧会话继续播完；点开的新会话在上层并行展开。
        // 会话列表增删只重组宿主，不牵动整条路由与背后管理列表。
        CourseEditSessionHost(
            editMorph = editMorph,
            windowInfo = windowInfo,
            screenCornerRadius = screenCornerRadius,
            sectionTimes = sectionTimes,
            totalWeeks = totalWeeks,
            density = density,
            onClickBackgroundCard = { tap -> clickBackgroundCardAt(tap) },
            onUpdateCourse = { course -> courseViewModel.updateCourse(course) },
            onAddCourse = { course -> courseViewModel.addCourse(course) },
            onDeleteCourse = { courseId -> courseViewModel.deleteCourse(courseId) },
            getConflictHints = { dayOfWeek, startSection, endSection, weeks, excludeIds, startTime, endTime ->
                courseViewModel.getConflictHints(
                    dayOfWeek, startSection, endSection, weeks, excludeIds, startTime, endTime
                )
            },
        )

        // Shortcut 菜单遮罩 + 卡片快照：收起动画期间保持挂载，布尔派生只在起止翻转，不逐帧重组
        val shortcutOverlayPresent by remember(shortcutMenuBlurRadius) {
            derivedStateOf { showShortcutMenu || shortcutMenuBlurRadius.value > 0.01f }
        }
        if (shortcutOverlayPresent) {
            val snapshot = shortcutMenuSnapshot
            val cardLeftPx = shortcutMenuPosition.x
            val cardTopPx = shortcutMenuPosition.y
            val cardW = shortcutMenuCardWidth
            val cardH = shortcutMenuCardHeight

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { showShortcutMenu = false }
            )

            // 卡片快照不参与模糊，画在最顶层
            if (snapshot != null && cardW > 0f && cardH > 0f) {
                TransitionLayerImage(
                    snapshot = snapshot,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .offset(
                            x = with(density) { cardLeftPx.toDp() },
                            y = with(density) { cardTopPx.toDp() }
                        )
                        .size(
                            width = with(density) { cardW.toDp() },
                            height = with(density) { cardH.toDp() }
                        )
                        .graphicsLayer {
                            scaleX = shortcutMenuCardScale.value
                            scaleY = shortcutMenuCardScale.value
                        }
                        // drawWithCache：Path 仅在尺寸变化时重建，避免每帧新建
                        .drawWithCache {
                            val cornerRadius = 16.dp.toPx()
                            val cardPath = Path().apply {
                                addContinuousRoundRect(
                                    width = size.width,
                                    height = size.height,
                                    cornerRadius = cornerRadius
                                )
                            }
                            onDrawWithContent {
                                clipPath(cardPath) { this@onDrawWithContent.drawContent() }
                            }
                        }
                )
            }
        }

        ShortcutMenu(
            show = showShortcutMenu,
            items = listOf(
                ShortcutMenuItem(
                    icon = NexioIcons.Edit,
                    label = CommonStr.edit(),
                    onClick = {
                        if (shortcutMenuCourses.isNotEmpty()) {
                            val courseToEdit = shortcutMenuCourses.first()
                            showShortcutMenu = false
                            coroutineScope.launch {
                                delay(260.milliseconds)
                                editingCourse = courseToEdit
                            }
                        }
                    }
                ),
                ShortcutMenuItem(
                    icon = NexioIcons.Delete,
                    label = CommonStr.delete(),
                    onClick = {
                        pendingDeleteCourses = shortcutMenuCourses.toList()
                        showShortcutMenu = false
                        coroutineScope.launch {
                            delay(260.milliseconds)
                            showDeleteConfirmDialog = true
                        }
                    }
                )
            ),
            modifier = Modifier.offset(
                x = with(density) { shortcutMenuPosition.x.toDp() - 14.dp },
                y = with(density) { shortcutMenuPosition.y.toDp() - shortcutMenuHeight.toDp() + 4.dp }
            ),
            backdrop = managePageBackdrop ?: shortcutMenuBackdrop,
            onDismiss = { showShortcutMenu = false },
            onMeasuredSize = { _, height ->
                shortcutMenuHeight = height.toFloat()
            }
        )
    }
}

/** CalDAV 日历导入路由：配置、选日历、预览确认与定时导入设置。 */
@Composable
fun CalDavImportRoute(router: AppRouter) {
    // 「开始导入」画在页面外的浮层上（玻璃要折射页面内容），状态由页面写入
    val bottomAction = remember { CalDavBottomActionState() }
    val hapticFeedback = LocalHapticFeedback.current
    val connected = bottomAction.connected

    NativeDocumentActionEffect(
        NativeDocumentAction(
            symbol = if (connected) "checkmark" else "play.fill",
            label = if (connected) ChromeStr.connected() else CalDavStr.testConnection(),
            successful = connected,
            onClick = { bottomAction.onTestConnection?.invoke() },
        ),
    )

    DocumentPageScaffold(
        title = CalDavStr.title(),
        onBack = { router.popBack() },
        endAction = { backdropAlpha, shadowAlpha, backdrop ->
            IconButton(
                onClick = { bottomAction.onTestConnection?.invoke() },
                backdrop = backdrop,
                icon = if (connected) NexioIcons.Ok else NexioIcons.Play,
                contentDescription = if (connected) ChromeStr.connected() else CalDavStr.testConnection(),
                backdropAlpha = backdropAlpha,
                shadowAlpha = shadowAlpha,
                iconOffset = if (!connected) DpOffset(x = 2.dp, y = 0.dp) else DpOffset.Zero,
                iconTint = if (connected) Color(0xFF4CAF50) else Color.Unspecified,
            )
        },
        overlay = { backdrop ->
            BottomActionButton(
                text = bottomAction.busy ?: CalDavStr.startImport(),
                enabled = bottomAction.enabled,
                backdrop = backdrop,
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    bottomAction.onClick?.invoke()
                },
            )
        },
    ) { scrollBehavior, backdrop ->
        CalDavImportScreen(
            scrollBehavior = scrollBehavior,
            liquidGlassBackdrop = backdrop,
            bottomAction = bottomAction,
        )
    }
}
