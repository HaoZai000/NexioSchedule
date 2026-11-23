package com.haooz.chedule.ui.activities.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.pager.VerticalPager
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.haooz.chedule.data.appearance.AppearanceConfig
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.platform.NoopUpdateController
import com.haooz.chedule.data.platform.Notice
import com.haooz.chedule.data.platform.NoticeFetcher
import com.haooz.chedule.data.platform.randomUuidV4
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.i18n.ChromeStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.ui.activities.classschedule.AppMinuteClock
import com.haooz.chedule.ui.activities.classschedule.LandRippleSpec
import com.haooz.chedule.ui.activities.classschedule.LocalAppMinuteClock
import com.haooz.chedule.ui.activities.classschedule.LocalLandRipple
import com.haooz.chedule.ui.activities.classschedule.MainScheduleScreen
import com.haooz.chedule.ui.activities.classschedule.SchedulePageChrome
import com.haooz.chedule.ui.activities.classschedule.ScheduleViewMode
import com.haooz.chedule.ui.activities.classschedule.millisUntilNextMinute
import com.haooz.chedule.ui.activities.classschedule.nowMinuteOfDay
import com.haooz.chedule.ui.activities.today.TodayPageChrome
import com.haooz.chedule.ui.activities.today.TodayScreen
import com.haooz.chedule.ui.components.HorizontalPageSwitch
import com.haooz.chedule.ui.components.SoftGlassSurface
import com.haooz.chedule.ui.components.WALLPAPER_BRIGHTNESS_SETTLE_MS
import com.haooz.chedule.ui.components.BackToNowFloatingButton
import com.haooz.chedule.ui.components.LiquidNavigationRail
import com.haooz.chedule.ui.components.LocalChromeStartInset
import com.haooz.chedule.ui.components.LocalPageStartPadding
import com.haooz.chedule.ui.components.PublishNativeBottomBar
import com.haooz.chedule.ui.components.ScheduleBottomBar
import com.haooz.chedule.ui.components.scheduleBottomBarHeight
import com.haooz.chedule.ui.components.ShareImportDialog
import com.haooz.chedule.ui.components.TabletNavSamplingTracker
import com.haooz.chedule.ui.components.TabletNavSideState
import com.haooz.chedule.ui.components.UpdateDialog
import com.haooz.chedule.ui.components.tabletNavExpandSampleTrack
import com.haooz.chedule.ui.components.tabletNavRailStartPadding
import com.haooz.chedule.ui.navigation.AppRoute
import com.haooz.chedule.ui.navigation.LocalAppRouter
import com.haooz.chedule.ui.navigation.LocalMainLayerRedrawSignal
import com.haooz.chedule.ui.screens.AddCourseDialog
import com.haooz.chedule.ui.screens.ShiftScheduleScreen
import com.haooz.chedule.ui.screens.TabletCourseManagePane
import com.haooz.chedule.ui.screens.TabletSwitchSchedulePane
import com.haooz.chedule.ui.theme.AppNexioTheme
import com.haooz.chedule.ui.theme.rememberAppThemeColors
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.FeatureLog
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.chedule.ui.utils.LocalHostNavigation
import com.haooz.chedule.ui.utils.LocalNativeTopBarHost
import com.haooz.chedule.ui.utils.LocalNativeBottomBarHost
import com.haooz.chedule.ui.utils.NativeTopBarGroup
import com.haooz.chedule.ui.utils.NativeTopBarHost
import com.haooz.chedule.ui.utils.NativeTopBarMenuItem
import com.haooz.chedule.ui.utils.NativeTopBarState
import com.haooz.chedule.ui.utils.hostVerticalBarEdge
import com.haooz.chedule.ui.utils.ScreenCornerRadiiPx
import com.haooz.chedule.ui.utils.TodayViewMode
import com.haooz.nexioui.window.addScreenCornerRect
import com.haooz.chedule.ui.utils.bottomFloatingPadding
import com.haooz.chedule.ui.utils.buildShareScheduleMap
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.LayerBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.colorControls
import com.haooz.softglass.platform.isRenderEffectSupported
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults.CollapsedHeight
import com.haooz.nexioui.numberpicker.NumberPicker
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.overlaydialog.NexioPopupHost
import com.haooz.nexioui.overlaydialog.OverlayDialog

import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.overscroll.LocalOverScrollState

/** 其余弹窗退场动画最长约 320ms；延迟 420ms 摘采样层，那时屏幕上已无玻璃 */
private const val OVERLAY_GLASS_RELEASE_DELAY_MS = 420L

/**
 * 主内容层：整屏 Box（模糊/裁切/快照录制）+ Scaffold + 各页内容。
 * 层级自下而上：共享壁纸 → 页面内容（顶栏/菜单在页面内随页平移）→ 底栏 → 侧栏/弹窗宿主。
 * 参数只放外壳算好的局部值，其余走 [CourseScheduleAppState]；多为普通字段、靠外壳重组带新值，
 * 因此不能拆成只传 state 的独立 composable。
 */
@Composable
internal fun CourseScheduleAppMainContent(
    state: CourseScheduleAppState,
    displayAppearance: AppearanceConfig,
    chromeBackdrop: GlassBackdrop,
    /** 采样层重录指纹：结构量变化时强制重录一帧 */
    liquidGlassRecordKey: List<Any?>,
    liquidGlassMustRecord: () -> Boolean,
    wallpaperImage: ImageBitmap?,
    /** 课表外观页编辑前的壁纸（退出前一直显示这一张） */
    originalWallpaperImage: ImageBitmap?,
    softGlassSurface: SoftGlassSurface?,
) {
    with(state) {
        val density = densityProvider
        // ── 采样源 ────────────────────────────────────────────────────────────
        // 柔光采样源由外壳统一创建：网格、分界带、落点遮罩、长按/交换浮层共用同一实例。
        // 卡片玻璃在 draw 期按窗口坐标采样；祖先层只平移不重绘子树时 positionInWindow
        // 变了却没人重画，玻璃就贴着旧像素走。滚动/翻页/侧栏伸缩逐帧订阅；二级页转场是
        // 整层平移，卡片要相对不动，只在归位后由 mainLayerRedraw() 补一帧。
        val mainLayerRedraw = LocalMainLayerRedrawSignal.current
        val tabGlassRedraw: () -> Unit = remember(mainTabPosition, mainLayerRedraw) {
            {
                // 主 tab pager 平移与落定页
                mainTabPosition.offsetFraction
                mainTabPosition.currentPage
                todayPageState.settledPage
                weekPageState.settledPage
                // 侧栏展开/收起：页内留白在 layout 期插值，卡片跟着横移
                TabletNavSideState.expanded
                TabletNavSideState.expandProgress.floatValue
                // 退出二级页归位后补一帧；转场中信号不变，卡片不会自己漂
                mainLayerRedraw()
            }
        }

        // 无材质档：玻璃全关，内容层不挂采样层。
        fun pageContentLayer(backdrop: LayerBackdrop): Modifier =
            if (AppMaterialSettings.isNoneTier()) Modifier
            else Modifier.layerBackdrop(backdrop, liquidGlassRecordKey, liquidGlassMustRecord)

        /** 调课/覆盖/粘贴后，原位置露出的非本周课程淡入放大 */
        fun flashAnimateIn(ids: Set<String>) {
            animateInCourseIds = ids
            coroutineScope.launch {
                delay(350.milliseconds)
                animateInCourseIds = emptySet()
            }
        }

        // 下层实时模糊半径（dp）：长按菜单优先，其次详情 morph；与宿主口径一致
        fun currentDetailBlurDp(): Float =
            if (shortcutMenuBlurRadius.value > 0.01f) shortcutMenuBlurRadius.value
            // 宿主已压系统 material（iOS）时不叠第二层；长按菜单不走宿主，仍走上面那支
            else if (hostNavigation?.ownsDetailBackdropBlur == true) 0f
            // 快照层已自己模糊
            else if (detailBackgroundSnapshot != null) 0f
            else managePageBlurRadius.value

        // 顶栏/底栏层用独立追踪器：复用主追踪器会双倍扣减 rail 续录帧计数
        val chromeBarNavSampling = remember { TabletNavSamplingTracker() }
        val chromeBarMustRecord = remember(
            scheduleScrollState,
            todayListScrollInProgress,
            weekPageState,
            todayPageState,
            mainTabPosition,
        ) {
            {
                chromeBarNavSampling.moved() ||
                        scheduleScrollState.isScrollInProgress ||
                        todayListScrollInProgress.value ||
                        weekPageState.isAnimating ||
                        todayPageState.isAnimating ||
                        mainTabPosition.isAnimating
            }
        }

        // 是否需要给主内容层挂离屏合成/圆角裁切，只看几何变换
        val mainLayerNeeded by remember {
            derivedStateOf {
                isCustomizeExiting ||
                        isWindowCutoutActive ||
                        showSwitchSchedule ||
                        showCustomizePage ||
                        shortcutMenuBlurRadius.value > 0.01f ||
                        // 宿主接管模糊时该半径不产生 renderEffect，别为此白开全屏离屏层
                        (managePageBlurRadius.value > 0.01f &&
                                hostNavigation?.ownsDetailBackdropBlur != true) ||
                        cutoutMainScale.value != 1f ||
                        customizeExitScale.value != 1f ||
                        sheetOffsetY.value != 0f
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (mainLayerNeeded) {
                        Modifier.graphicsLayer {
                            val blurAnim = currentDetailBlurDp()
                            // Android 12+ 才支持 renderEffect，低版本退化为无模糊
                            renderEffect = if (blurAnim > 0.01f && isRenderEffectSupported()) {
                                // 外层同名 Density 会遮蔽隐式 receiver，不能用 blurAnim * density
                                val blurPx = blurAnim.dp.toPx()
                                BlurEffect(null, blurPx, blurPx, TileMode.Clamp)
                            } else null
                            val exitScale = if (isCustomizeExiting) customizeExitScale.value else 1f
                            val cutoutScale = cutoutMainScale.value
                            // 退出搭配页且开洞激活时只用 cutoutScale；否则叠加退出缩放，避免闪烁
                            val effectiveScale = if (isCustomizeExiting && isWindowCutoutActive) {
                                cutoutScale
                            } else {
                                exitScale * cutoutScale
                            }
                            scaleX = effectiveScale
                            scaleY = effectiveScale
                            // 与 CustomizeScheduleScreen 共享同一 Animatable，像素级同帧
                            val sheetScale = cutoutMainScale.value
                            val sheetScaleProg =
                                ((sheetScale - 0.65f) / (1f - 0.65f)).coerceIn(0f, 1f)
                            val contentOffsetY = sheetOffsetY.value * (1f - sheetScaleProg)
                            translationY = contentOffsetY
                            // graphicsLayer 块在绘制阶段执行，顺手把位移推给宿主
                            pushCutoutChromeOffset((contentOffsetY / density.density).toDouble())
                            if (isCustomizeExiting) {
                                transformOrigin = TransformOrigin(0.5f, 0.58f)
                            }
                            if (isWindowCutoutActive) {
                                // 裁剪中心比例由搭配页传回，保证两层完全对齐
                                transformOrigin = TransformOrigin(cutoutCenterXRatio, cutoutCenterYRatio)
                            }
                        }
                    } else {
                        Modifier
                    }
                )
                .then(
                    // 下层不再缩放，无需按缩放重裁圆角；仅搭配页退出时裁成屏幕圆角
                    Modifier.drawWithContent {
                        val animClipPx =
                            if (isCustomizeExiting) screenCornerRadius else ScreenCornerRadiiPx.Zero
                        if (animClipPx.maxRadius > 0f) {
                            val path = Path().apply {
                                addScreenCornerRect(
                                    width = size.width,
                                    height = size.height,
                                    corners = animClipPx
                                )
                            }
                            clipPath(path) {
                                this@drawWithContent.drawContent()
                            }
                        } else {
                            drawContent()
                        }
                    }
                )
                .then(
                    Modifier.drawWithContent {
                        // 逐帧把模糊半径推给宿主（iOS 原生 chrome 与弹窗层不在本层内）
                        hostNavigation?.updateDetailBackgroundBlur(managePageBlurRadius.value)
                        // 快照层已盖住主内容，动画期间跳过整棵树的重绘与玻璃重采样
                        if (detailBackgroundSnapshot != null) return@drawWithContent
                        if (showSwitchSchedule &&
                            !switchPreparingLayer &&
                            mainSnapshotRequester.lastRecordedToken == mainSnapshotToken
                        ) {
                            return@drawWithContent
                        }
                        // 仅在被请求时录制一帧，避免每帧重绘整棵主内容树
                        if (mainSnapshotRequester.lastRecordedToken != mainSnapshotToken) {
                            screenGraphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            mainSnapshotRequester.lastRecordedToken = mainSnapshotToken
                            drawLayer(screenGraphicsLayer)
                        } else {
                            drawContent()
                        }
                    }
                )
        ) {
            val hostNav = LocalHostNavigation.current
            val nativeBarInset = (hostNav?.topBarInset ?: 0.0).dp
            // 横屏摄像头安全区宽度：只用于页内留白，不缩容器
            val startInsetDp = WindowInsets.safeDrawing.only(WindowInsetsSides.Left).union(
                WindowInsets(
                    left = (hostNav?.leftSafeAreaInset ?: 0.0).toFloat().dp,
                    right = 0.dp,
                )
            ).asPaddingValues().calculateLeftPadding(LocalLayoutDirection.current)
            // 右侧避让量：右下角竖排的原生 tab bar 占的空间（折叠屏 iPhone 折叠态）。
            val titleEndPadding = (hostNav?.rightSafeAreaInset ?: 0.0).toFloat().dp
            // 原生右上角按钮的唯一发布点：今日/课表各一组，跟随主 pager 平移；
            // 按钮位移只在这里读，重组不外溢到整页
            val nativeBarHost = LocalNativeTopBarHost.current
            if (nativeBarHost?.ownsTopRight == true) {
                val nativeBarRouter = LocalAppRouter.current
                PublishNativeTopBarButtons(
                    host = nativeBarHost,
                    position = mainTabPosition,
                    vertical = useVerticalMainPager,
                    isTablet = isTablet,
                    isShiftMode = isShiftMode,
                    screenWidthDp = with(androidx.compose.ui.platform.LocalDensity.current) {
                        screenWPx.toDp().value
                    },
                    screenHeightDp = with(androidx.compose.ui.platform.LocalDensity.current) {
                        screenHPx.toDp().value
                    },
                    titleEndPadding = titleEndPadding,
                    onSwitchSchedule = { openScheduleLibrary() },
                    onJumpWeek = { viewModel.showJumpWeekDialog() },
                    onJumpToDate = { todayJumpToDateTrigger++ },
                    onCourseManage = { nativeBarRouter.navigate(AppRoute.CourseManage) },
                    onEnterCustomize = enterCustomizePage,
                )
            }
            // 底栏语义发布点同样在 Scaffold 之外：宿主接管时 bottomBar 槽只是空 Box，
            // 写进那个分支等于一次都不发，宿主拿不到状态就整条不画。
            val nativeBottomBarHost = LocalNativeBottomBarHost.current
            if (nativeBottomBarHost?.ownsBottomBar == true && navBarStyle != "rail" && !nativeBottomBar) {
                val nativeBottomBarRouter = LocalAppRouter.current
                PublishNativeBottomBar(
                    host = nativeBottomBarHost,
                    isShiftMode = isShiftMode,
                    selectedTab = selectedTab,
                    onTabSelected = onMainTabSelected,
                    onOpenSettings = { nativeBottomBarRouter.navigate(AppRoute.Settings) },
                )
            }
            // 底栏层按需挂载：有浮层采「比底栏更高一层」时才挂，否则滚动帧白录一条全宽条带。
            // 顶栏已下放到页面内随内容层录制，这里不再单独挂。
            // 这些开关提前到 Scaffold 之外订阅：Scaffold 最后才组 content，那时底栏已组完。
            val showJumpWeekDialog by viewModel.showJumpWeekDialog.collectAsState()
            val showAddDialog by viewModel.showAddDialog.collectAsState()
            var notice by remember { mutableStateOf<Notice?>(null) }
            var updateDialogShowing by remember { mutableStateOf(false) }
            // 今日页「跳转日期」弹窗状态在页内，需上报到这里才会挂底栏采样层
            var todayDatePickerShowing by remember { mutableStateOf(false) }
            val otherGlassWanted = showJumpWeekDialog ||
                showAddDialog ||
                notice != null ||
                sharedFileIntent != null ||
                showDeleteConfirmDialog ||
                showPasteRangeDialog ||
                showRescheduleConflictDialog ||
                updateDialogShowing ||
                todayDatePickerShowing
            // 其余弹窗退场后屏幕上已无玻璃，按固定延时摘采样层即可
            var otherGlassActive by remember { mutableStateOf(otherGlassWanted) }
            if (otherGlassWanted && !otherGlassActive) otherGlassActive = true
            LaunchedEffect(otherGlassWanted) {
                if (otherGlassWanted) return@LaunchedEffect
                delay(OVERLAY_GLASS_RELEASE_DELAY_MS.milliseconds)
                otherGlassActive = false
            }
            // 无材质档不挂底栏加层；「更多」菜单采的是页面内组合层，也不需要它
            val overlayGlassActive = otherGlassActive && !AppMaterialSettings.isNoneTier()
            val scaffoldContent = @Composable {
                Scaffold(
                    modifier = Modifier
                        .consumeWindowInsets(PaddingValues(top = nativeBarInset)),
                    bottomBar = {
                        // 平板导航在叠层；这里不占 Scaffold bottomBar，避免全屏挡住内容滚动
                        if (navBarStyle != "rail" && !nativeBottomBar) {
                            if (LocalNativeBottomBarHost.current?.ownsBottomBar == true) {
                                // 宿主画底栏（ArkUI）：这里只留同高空位，否则最后一行会被盖住；
                                // 语义由上面的 PublishNativeBottomBar 发布，这里不画任何像素。
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(scheduleBottomBarHeight())
                                )
                            } else {
                                // 底栏单独录一层供弹窗玻璃采样；没挂时 layerCoordinates 为 null，
                                // 组合采样自动退化成「只有内容」，即收起态。
                                Box(
                                    modifier = if (overlayGlassActive) {
                                        // 用独立的 mustRecord：共用主谓词会双倍扣减续录帧计数
                                        Modifier.layerBackdrop(
                                            backdrop = bottomBarSampleBackdrop,
                                            recordKey = liquidGlassRecordKey,
                                            mustRecord = chromeBarMustRecord,
                                        )
                                    } else {
                                        Modifier
                                    }
                                ) {
                                    ScheduleBottomBar(
                                        navBarStyle = navBarStyle,
                                        isShiftMode = isShiftMode,
                                        selectedTab = selectedTab,
                                        onTabSelected = onMainTabSelected,
                                        // 设置是二级页：只压栈，不切 pager
                                        onOpenSettings = { router.navigate(AppRoute.Settings) },
                                        liquidGlassBackdrop = chromeBackdrop,
                                    )
                                }
                            }
                        }
                    },
                    // 弹层宿主：侧栏排在 NexioPopupHost 之前，弹窗及蒙层才能盖住侧栏
                    popupHost = {
                        if (navBarStyle == "rail") {
                            // 与底栏共用切页状态机：平板转场、连点打断、位置兜底都在里面
                            val onTabletTabSelected: (Int) -> Unit = onMainTabSelected
                            LiquidNavigationRail(
                                selectedTab = selectedTab,
                                onTabSelected = onTabletTabSelected,
                                backdrop = chromeBackdrop,
                                isShiftMode = isShiftMode,
                                // 侧栏遮罩圆角由宿主注入（同一份 px）
                                screenCornerRadiusPx = screenCornerRadius.maxRadius,
                                onSidebarExpandedChange = {
                                    TabletNavSideState.expanded = it
                                },
                                showBackToNow = !isShiftMode &&
                                        !showDetail &&
                                        !showCustomizePage &&
                                        !showSwitchSchedule &&
                                        !isWindowCutoutActive &&
                                        !shortcutMenuVisible &&
                                        !floatingCardVisible &&
                                        when (selectedTab) {
                                            0 -> !todayIsToday
                                            1 -> !isViewingCurrentWeek
                                            else -> false
                                        },
                                onBackToNow = {
                                    if (selectedTab == 0) {
                                        scrollToTodayTrigger++
                                    } else {
                                        coroutineScope.launch { jumpToWeek(currentWeek) }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = startInsetDp),
                            )
                        }
                        NexioPopupHost()
                    }
                ) {
                    // 详情 morph 时源卡片继续画；网格只依赖 VM，不门控壁纸加载。
                    // 整页录制会把顶栏/菜单也录进去形成循环采样：内容由各页自己录，壁纸独占一层。
                    Box(modifier = Modifier.fillMaxSize()) {
                        // 共享壁纸层铺满全屏（含侧栏下），切页时钉死不动：
                        // 设置页靠不透明圆角面滑过来盖住它。
                        val sharedWallpaperBitmap =
                            if (showCustomizePage && !isWindowCutoutActive) originalWallpaperBitmap
                            else wallpaperBitmap
                        val sharedWallpaperOffset =
                            if (showCustomizePage && !isWindowCutoutActive) originalWallpaperOffset
                            else wallpaperOffset
                        val sharedWallpaperScale =
                            if (showCustomizePage && !isWindowCutoutActive) originalWallpaperScale
                            else wallpaperScale
                        // derivedStateOf：pager 每帧改 offset 时不重组父层
                        val showSharedWallpaperLayer by remember(
                            isShiftMode,
                            sharedWallpaperBitmap,
                            showCustomizePage,
                            mainTabPosition,
                            navBarStyle,
                            selectedTab,
                        ) {
                            derivedStateOf {
                                // 搭配页/开洞编辑：必须始终显示壁纸层，否则选完壁纸「没反应」
                                if (showCustomizePage && sharedWallpaperBitmap != null) {
                                    return@derivedStateOf true
                                }
                                val page = mainTabPosition.currentPage
                                val off = abs(mainTabPosition.offsetFraction)
                                // 平板全程可见：侧栏玻璃采的就是这层，缺页会采到空白（深色块）；
                                // 手机在今日/课表页铺，切回时随滑动提前铺上。
                                val onMainPage = navBarStyle == "rail" || page != 2 || off > 0.01f
                                !isShiftMode && sharedWallpaperBitmap != null && onMainPage
                            }
                        }
                        if (showSharedWallpaperLayer && sharedWallpaperBitmap != null) {
                            // 页滑走露出的空隙由背景色垫住，侧栏下不出漏
                            val wallpaperPadColor =
                                NexioTheme.colorScheme.surface
                            // 亮度滑杆靠 ColorFilter 跟手变亮；玻璃采样层防抖到停手后补一帧
                            val brightness = displayAppearance.wallpaperBrightness
                            var settledBrightness by remember { mutableFloatStateOf(brightness) }
                            LaunchedEffect(brightness) {
                                if (settledBrightness == brightness) return@LaunchedEffect
                                delay(WALLPAPER_BRIGHTNESS_SETTLE_MS.milliseconds)
                                settledBrightness = brightness
                            }
                            // 壁纸层只跟壁纸自身状态走；页面平移/切页不该让它重录
                            val wallpaperLayerRecordKey = remember(
                                sharedWallpaperBitmap,
                                sharedWallpaperOffset,
                                sharedWallpaperScale,
                                settledBrightness,
                                displayAppearance.wallpaperBlur,
                                wallpaperPadColor,
                            ) {
                                var key = sharedWallpaperBitmap.hashCode()
                                key = 31 * key + sharedWallpaperOffset.hashCode()
                                key = 31 * key + sharedWallpaperScale.hashCode()
                                key = 31 * key + settledBrightness.hashCode()
                                key = 31 * key + displayAppearance.wallpaperBlur.hashCode()
                                key = 31 * key + wallpaperPadColor.value.toLong().hashCode()
                                key
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(wallpaperPadColor)
                                    .clipToBounds()
                                    .then(
                                        // 无材质档壁纸层不录，直接画
                                        if (AppMaterialSettings.isNoneTier()) {
                                            Modifier
                                        } else {
                                            Modifier.layerBackdrop(
                                                backdrop = wallpaperBackdrop,
                                                recordKey = wallpaperLayerRecordKey,
                                            )
                                        }
                                    )
                            ) {
                                val sharedMinScale =
                                    remember(sharedWallpaperBitmap, screenWPx, screenHPx) {
                                        if (sharedWallpaperBitmap.width > 0 && sharedWallpaperBitmap.height > 0) {
                                            val fit = minOf(
                                                screenWPx / sharedWallpaperBitmap.width,
                                                screenHPx / sharedWallpaperBitmap.height
                                            )
                                            val cover = maxOf(
                                                screenWPx / sharedWallpaperBitmap.width,
                                                screenHPx / sharedWallpaperBitmap.height
                                            )
                                            if (fit > 0f) cover / fit else 1f
                                        } else 1f
                                    }
                                val sharedBrightness = displayAppearance.wallpaperBrightness
                                val sharedBrightnessFilter = remember(sharedBrightness) {
                                    if (sharedBrightness != 0f) {
                                        val b = (1f + sharedBrightness / 50f).coerceIn(0f, 2f)
                                        ColorFilter.colorMatrix(
                                            ColorMatrix(
                                                floatArrayOf(
                                                    b, 0f, 0f, 0f, 0f,
                                                    0f, b, 0f, 0f, 0f,
                                                    0f, 0f, b, 0f, 0f,
                                                    0f, 0f, 0f, 1f, 0f
                                                )
                                            )
                                        )
                                    } else null
                                }
                                val sharedBlurEffect = remember(displayAppearance.wallpaperBlur) {
                                    val blurRadiusPx = 24f * density.density
                                    if (displayAppearance.wallpaperBlur && blurRadiusPx > 0f && isRenderEffectSupported()) {
                                        BlurEffect(null, blurRadiusPx, blurRadiusPx, TileMode.Clamp)
                                    } else null
                                }
                                Image(
                                    bitmap = sharedWallpaperBitmap,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            val s = maxOf(sharedWallpaperScale, sharedMinScale)
                                            scaleX = s
                                            scaleY = s
                                            clip = true // 裁在自身 bounds 内，避免画进侧栏
                                            // 切页时壁纸静止，设置页以不透明面滑过来盖住
                                            translationX = sharedWallpaperOffset.x
                                            translationY = sharedWallpaperOffset.y
                                            renderEffect = sharedBlurEffect
                                        },
                                    contentScale = ContentScale.Fit,
                                    colorFilter = sharedBrightnessFilter
                                )
                            }
                        }

                        Box(modifier = Modifier.fillMaxSize()) {
                            // 课表页与排班页共用顶栏参数，只有内容/主题/模式不同
                            @Composable
                            fun scheduleChrome(
                                contentBackdrop: LayerBackdrop,
                                forcedDarkTheme: Boolean?,
                                shiftMode: Boolean,
                                onCourseManage: () -> Unit,
                            ) = SchedulePageChrome(
                                currentWeek = currentWeek,
                                totalWeeks = totalWeeks,
                                isHoliday = viewingIsHoliday,
                                dayRange = dayRange,
                                currentDayOfWeek = currentDayOfWeek,
                                weekDates = weekDates,
                                isReorganized = teachingWeekRules.isNotEmpty(),
                                forcedDarkTheme = forcedDarkTheme,
                                wallpaperBackdrop = if (showSharedWallpaperLayer) wallpaperBackdrop else null,
                                contentBackdrop = contentBackdrop,
                                moreMenu = PageMoreMenuState(
                                    show = showMorePopup,
                                    onDismiss = { showMorePopup = false },
                                    onExpand = { showMorePopup = true },
                                    fraction = morePopupFraction,
                                    enabled = navBarStyle != "rail" && hostNavigation == null,
                                    native = LocalNativeTopBarHost.current?.ownsTopRight == true,
                                ),
                                onOpenSwitchSchedule = { openScheduleLibrary() },
                                onJumpWeek = { viewModel.showJumpWeekDialog() },
                                onEnterCustomize = enterCustomizePage,
                                onCourseManage = onCourseManage,
                                isShiftMode = shiftMode,
                                titleEndPadding = titleEndPadding,
                                blurResampleKey = railBlurResampleEpoch.intValue,
                                blurSampleTrack = tabletNavExpandSampleTrack,
                                contentRecordKey = liquidGlassRecordKey,
                                contentMustRecord = liquidGlassMustRecord,
                            )

                            // 主 tab 只由底栏/侧栏点击切换，关闭手势翻页；方向与原生宿主/rail 一致。
                            // pager 不整体内缩：避让交给各页，折叠屏 iPhone 右下角是竖排原生 tab bar
                            val pageRightInset = (hostNav?.rightSafeAreaInset ?: 0.0).toFloat().dp
                            val pageInsetModifier = if (pageRightInset > 0.dp) {
                                Modifier.padding(end = pageRightInset)
                            } else {
                                Modifier
                            }
                            val mainPagerModifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(mainContentNestedScroll)
                            val mainPagerPageKey: (Int) -> String = { page ->
                                if (isShiftMode) "shift-$page" else "main-$page"
                            }
                            // 每页自己留白，pager 容器保持全屏，左右滑动不裁内容
                            val pageStartModifier = Modifier
                                .padding(start = startInsetDp)
                                .then(
                                    if (navBarStyle == "rail") tabletNavRailStartPadding()
                                    else Modifier
                                )
                            val mainPagerPageBody: @Composable (Int) -> Unit = { page ->
                                if (!isShiftMode) {
                                    when (page) {
                                        0 -> {
                                            // 内容避让右侧安全区；壁纸/页面背景仍铺到屏幕边缘
                                            Box(Modifier.fillMaxSize().then(pageInsetModifier)) {
                                                // 今日页主题预先固定，切 tab 不闪一帧
                                                val todayForced =
                                                    if (captureThemeActive) captureThemeIsDark else todayPageForcedDark
                                                val todayDark = todayForced ?: appSettingDark
                                                val todayThemeColors =
                                                    rememberAppThemeColors(isDark = todayDark)
                                                AppNexioTheme(colors = todayThemeColors) {
                                                    CompositionLocalProvider(LocalForcedDarkTheme provides todayForced) {
                                                        val todayPageRouter = LocalAppRouter.current
                                                        TodayScreen(
                                                            viewModel = viewModel,
                                                            settingsViewModel = settingsViewModel,
                                                            hiddenCourseIds = hiddenCourseIds,
                                                            holidayDataTick = resumeCount,
                                                            onCourseClick = { c, l, t, w, h, layer, hideId, week ->
                                                                openCourseDetail(
                                                                    courses = c,
                                                                    cardLeft = l,
                                                                    cardTop = t,
                                                                    cardWidth = w,
                                                                    cardHeight = h,
                                                                    cardLayer = layer,
                                                                    fromToday = true,
                                                                    courseIdToHide = hideId,
                                                                    targetWeek = week,
                                                                )
                                                            },
                                                            pageState = todayPageState,
                                                            jumpNeighbor = todayJumpNeighbor,
                                                            navBarStyle = navBarStyle,
                                                            onScrollYChanged = { _ -> },
                                                            settingsScrollBehavior = todayScrollBehavior,
                                                            onSelectedDayChanged = {
                                                                todaySelectedDayOfWeek = it
                                                            },
                                                            onSelectedDateChanged = {
                                                                todayIsToday = it
                                                            },
                                                            scrollToTodayTrigger = scrollToTodayTrigger,
                                                            jumpToDateTrigger = todayJumpToDateTrigger,
                                                            onJumpToDateProcessed = {
                                                                todayJumpToDateTrigger = 0
                                                            },
                                                            onDatePickerShowChanged = {
                                                                todayDatePickerShowing = it
                                                            },
                                                            useSharedWallpaper = !isShiftMode && wallpaperBitmap != null,
                                                            softGlassSurface = softGlassSurface,
                                                            tabRedraw = tabGlassRedraw,
                                                            cardSurfaceAlpha = displayAppearance.cardSurfaceAlpha,
                                                            // 这个参数只给「跳转日期」弹窗用：弹窗要采到底栏，
                                                            // 必须用含底栏的组合层，而不是本页内容层。
                                                            liquidGlassBackdrop = overlayGlassBackdrop,
                                                            showClassroom = displayAppearance.showClassroom,
                                                            showTeacher = displayAppearance.showTeacher,
                                                            onListScrollInProgress = {
                                                                todayListScrollInProgress.value = it
                                                            },
                                                            // 今日助手卡留在 :androidApp（天气/定位/Geocoder），通过槽位注入
                                                            todayAssistantCard = todayAssistantCard,
                                                            // 今日页视图独立于课表页：周网格 / 时间轴
                                                            scheduleViewMode = when (todayViewMode) {
                                                                TodayViewMode.WEEK -> ScheduleViewMode.WEEK
                                                                TodayViewMode.TIMELINE -> ScheduleViewMode.TIMELINE
                                                            },
                                                            // 顶栏与内容共用同一份越界状态（顶栏材质判据需要）
                                                            overScrollState = mainOverScrollState,
                                                            chrome = TodayPageChrome(
                                                                forcedDarkTheme = todayForced,
                                                                wallpaperBackdrop = if (showSharedWallpaperLayer) wallpaperBackdrop else null,
                                                                contentBackdrop = todayContentBackdrop,
                                                                moreMenu = PageMoreMenuState(
                                                                    show = showTodayMorePopup,
                                                                    onDismiss = { showTodayMorePopup = false },
                                                                    onExpand = { showTodayMorePopup = true },
                                                                    fraction = todayMorePopupFraction,
                                                                    enabled = navBarStyle != "rail" && hostNavigation == null,
                                                                    native = LocalNativeTopBarHost.current?.ownsTopRight == true,
                                                                ),
                                                                onJumpToDate = { todayJumpToDateTrigger++ },
                                                                onEnterCustomize = enterCustomizePage,
                                                                onCourseManage = {
                                                                    todayPageRouter.navigate(AppRoute.CourseManage)
                                                                },
                                                                titleEndPadding = titleEndPadding,
                                                                blurResampleKey = railBlurResampleEpoch.intValue,
                                                                blurSampleTrack = tabletNavExpandSampleTrack,
                                                                contentRecordKey = liquidGlassRecordKey,
                                                                contentMustRecord = liquidGlassMustRecord,
                                                            ),
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        1 -> {
                                            // 内容避让右侧安全区；壁纸/页面背景仍铺到屏幕边缘
                                            Box(Modifier.fillMaxSize().then(pageInsetModifier)) {
                                                val scheduleForced =
                                                    if (captureThemeActive) captureThemeIsDark else wallpaperForcedDark
                                                val scheduleDark = scheduleForced ?: appSettingDark
                                                val scheduleThemeColors =
                                                    rememberAppThemeColors(isDark = scheduleDark)
                                                AppNexioTheme(colors = scheduleThemeColors) {
                                                    CompositionLocalProvider(LocalForcedDarkTheme provides scheduleForced) {
                                                        CompositionLocalProvider(
                                                            LocalLandRipple provides LandRippleSpec(
                                                                center = landRippleCenter,
                                                                token = landRippleToken
                                                            )
                                                        ) {
                                                            val schedulePageRouter = LocalAppRouter.current
                                                            MainScheduleScreen(
                                                                viewModel = viewModel,
                                                                settingsViewModel = settingsViewModel,
                                                                pageState = weekPageState,
                                                                scheduleViewMode = scheduleViewMode,
                                                                // 顶栏与内容共用同一份越界状态（顶栏材质判据需要）
                                                                overScrollState = mainOverScrollState,
                                                                jumpNeighbor = weekJumpNeighbor,
                                                                hiddenCourseIds = hiddenCourseIds,
                                                                draggingCourseSlots = draggingCourseSlots,
                                                                onCourseClick = { c, l, t, w, h, layer, hideId, week ->
                                                                    openCourseDetail(
                                                                        courses = c,
                                                                        cardLeft = l,
                                                                        cardTop = t,
                                                                        cardWidth = w,
                                                                        cardHeight = h,
                                                                        cardLayer = layer,
                                                                        fromToday = false,
                                                                        courseIdToHide = hideId,
                                                                        targetWeek = week,
                                                                    )
                                                                },
                                                                onEmptyLongPress = { day, section, centerX, cellTopY, width, _, addDay, addWeek ->
                                                                    shortcutMenuCourse = null
                                                                    emptyCellMenuTarget =
                                                                        EmptyCellMenuTarget(
                                                                            columnDay = day,
                                                                            section = section,
                                                                            addDay = addDay,
                                                                            addWeek = addWeek,
                                                                        )
                                                                    shortcutMenuVisible = true
                                                                    shortcutMenuPosition = Offset(
                                                                        centerX - width / 2f,
                                                                        cellTopY
                                                                    )
                                                                    shortcutMenuAnchorWidth = width
                                                                },
                                                                onCourseLongPress = longPress@{ course, left, top, width, height, currentWeek ->
                                                                    // 非本周的灰卡不给长按菜单：它只是「这格以后会上什么」的占位
                                                                    if (!course.isActiveInWeek(currentWeek)) return@longPress
                                                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                    // 时间轴/自定义时间课按实测值定位，节次几何无意义；
                                                                    // 时间轴卡 dragEnabled=false，浮层起来也拖不动
                                                                    val measuredAnchor = course.hasValidCustomTime() ||
                                                                        scheduleViewMode == ScheduleViewMode.TIMELINE
                                                                    // 浮层照常起：原卡隐藏、浮层顶在原地
                                                                    isDraggingCard = true
                                                                    floatingCardVisible = true
                                                                    // 新一轮长按：还没开始拖，高光先关
                                                                    isFloatingCardDragging = false
                                                                    draggingCourseSlots =
                                                                        setOf(course.id to currentWeek)
                                                                    draggedCardCourse = course
                                                                    draggedWeek = currentWeek
                                                                    // 跨午休/晚修课以整课视觉几何为锚点，避免长按在分段卡片上时中心偏移
                                                                    val geom = gridGeometry
                                                                    val anchorCenter: Offset
                                                                    val anchorSize: Offset
                                                                    if (geom != null) {
                                                                        val div = dividerPxFor(geom)
                                                                        val fullH =
                                                                            courseVisualHeightPx(
                                                                                geom,
                                                                                course.startSection,
                                                                                course.endSection,
                                                                                div
                                                                            )
                                                                        val bounds =
                                                                            geom.dayBounds[course.dayOfWeek]
                                                                                ?: geom.dayBounds.values.firstOrNull()
                                                                        // 宽度用卡片回调的实测宽（含列内 2dp padding），不用整列 dayBounds
                                                                        val topRel = sectionTopPx(
                                                                            geom,
                                                                            course.startSection,
                                                                            div
                                                                        )
                                                                        // X 用卡片实测 left：调课日数据星期 ≠ 列星期，
                                                                        // dayBounds[course.dayOfWeek] 会取到隔壁列
                                                                        anchorCenter = when {
                                                                            measuredAnchor ->
                                                                            Offset(left, top)

                                                                            bounds != null && bounds.size >= 3 ->
                                                                                Offset(
                                                                                    left,
                                                                                    bounds[2] + topRel + fullH / 2f
                                                                                )

                                                                            else ->
                                                                                Offset(left, top)
                                                                        }
                                                                        anchorSize =
                                                                            if (measuredAnchor) {
                                                                            Offset(width, height)
                                                                            } else {
                                                                                Offset(width, fullH)
                                                                            }
                                                                    } else {
                                                                        anchorCenter = Offset(left, top)
                                                                        anchorSize =
                                                                            Offset(width, height)
                                                                    }
                                                                    draggedCardPosition = anchorCenter
                                                                    // 由卡片实测 X 反推所在列：数据星期在调课日列对不上列
                                                                    draggedColumnDay =
                                                                        geom?.dayBounds?.entries
                                                                            ?.firstOrNull { (_, b) ->
                                                                                b.size >= 2 && left >= b[0] && left <= b[1]
                                                                            }?.key ?: course.dayOfWeek
                                                                    dragMotion.reset()
                                                                    floatingOffsetX.floatValue = 0f
                                                                    floatingOffsetY.floatValue = 0f
                                                                    draggedCardSize = anchorSize
                                                                    shortcutMenuCourse = course
                                                                    emptyCellMenuTarget = null
                                                                    shortcutMenuVisible = true
                                                                    shortcutMenuPosition =
                                                                        Offset(
                                                                            anchorCenter.x - anchorSize.x / 2f,
                                                                            anchorCenter.y - anchorSize.y / 2f
                                                                        )
                                                                    shortcutMenuAnchorWidth =
                                                                        anchorSize.x
                                                                    shortcutMenuAllowCopy = scheduleViewMode != ScheduleViewMode.TIMELINE
                                                                },
                                                                onCourseDragStart = { _ ->
                                                                    // 位移超 touchSlop 才回调：亮高光、收菜单、算落点
                                                                    isFloatingCardDragging = true
                                                                    shortcutMenuVisible = false
                                                                    coroutineScope.launch {
                                                                        delay(220.milliseconds)
                                                                        shortcutMenuCourse = null
                                                                    }
                                                                    refreshPendingDropTarget()
                                                                },
                                                                onCourseDrag = { _, offsetX, offsetY ->
                                                                    // 卡片停在左右边缘热区 → 自动翻周
                                                                    updateEdgeAutoPage(
                                                                        fingerX = draggedCardPosition.x + offsetX,
                                                                        // 真拖起来才判热区：
                                                                        // 刚进拖拽态时最右列离屏边不到 40dp
                                                                        enabled = isFloatingCardDragging && !isPasteFlight
                                                                    )
                                                                    // 跟手 1:1；offset 只进 graphicsLayer，速度进 holder
                                                                    val now = monotonicNow()
                                                                    if (dragMotion.lastTimeMs != 0L) {
                                                                        val dt =
                                                                            (now - dragMotion.lastTimeMs).coerceAtLeast(
                                                                                1L
                                                                            )
                                                                        dragMotion.velocityX =
                                                                            (offsetX - dragMotion.lastOffsetX) / dt * 1000f
                                                                        dragMotion.velocityY =
                                                                            (offsetY - dragMotion.lastOffsetY) / dt * 1000f
                                                                    }
                                                                    dragMotion.lastTimeMs = now
                                                                    dragMotion.lastOffsetX = offsetX
                                                                    dragMotion.lastOffsetY = offsetY
                                                                    floatingOffsetX.floatValue = offsetX
                                                                    floatingOffsetY.floatValue = offsetY
                                                                    // 落点按浮层中心对网格算（仅跨格时写 state，避免逐帧重组课表）
                                                                    refreshPendingDropTarget()
                                                                },
                                                                onCourseDragEnd = { _ ->
                                                                    // 浮层可能已被返回键/点空白/切页收掉：
                                                                    // 只收尾，不按残留落点写库
                                                                    val dropAborted = !isFloatingCardDragging
                                                                    // 手指已离开：高光立刻开始淡出，不等下面的退场动画
                                                                    isFloatingCardDragging = false
                                                                    stopEdgeAutoPage()
                                                                    // 几何可能已换页：落点重算一次，
                                                                    // 否则会写到上一页的周次
                                                                    refreshPendingDropTarget()
                                                                    // 只结束拖拽浮层；菜单已在起拖时收掉
                                                                    val source = if (dropAborted) null else draggedCardCourse
                                                                    val target = pendingDropTarget
                                                                    val week = draggedWeek
                                                                    setPendingDropTarget(null)
                                                                    // 翻周未停时落点属于上一页，写库会写错周，
                                                                    // 宁可吸回原位。
                                                                    // 不能用 isAnimating 判断：拖拽期间它可能一直为真，
                                                                    // 会误拦所有落点。几何页与浏览周一致才说明
                                                                    // gridGeometry 已属于当前页。

                                                                    val geometryWeek = gridGeometry?.pageWeek
                                                                    val geometryIsCurrent =
                                                                        geometryWeek == null ||
                                                                            geometryWeek == currentViewingWeek
                                                                    if (source != null && target != null &&
                                                                        geometryIsCurrent
                                                                    ) {
                                                                        // 列→数据坐标：调课日列显示的是 followWeekday/followWeek 的课，
                                                                        // 冲突检测与写库必须用数据坐标，几何/动画仍用列
                                                                        val (targetDay, targetWeek) =
                                                                            dataPositionForColumn(target.first)
                                                                        val sectionSpan =
                                                                            source.endSection - source.startSection
                                                                        val targetStart = target.second
                                                                        val targetEnd =
                                                                            targetStart + sectionSpan
                                                                        // 同格按数据坐标判：调课日列里原地拖动不再被误判成跨天
                                                                        val sameSlot =
                                                                            source.dayOfWeek == targetDay &&
                                                                                    week == targetWeek &&
                                                                                    source.startSection == targetStart &&
                                                                                    source.endSection == targetEnd
                                                                        if (!sameSlot) {
                                                                            val conflicts =
                                                                                viewModel.getCoursesAtSlot(
                                                                                    targetWeek,
                                                                                    targetDay,
                                                                                    targetStart,
                                                                                    targetEnd
                                                                                ).filter {
                                                                                    it.id != source.id && it.isActiveInWeek(
                                                                                        targetWeek
                                                                                    )
                                                                                }
                                                                            if (conflicts.isEmpty()) {
                                                                                viewModel.moveCourseForWeek(
                                                                                    source.id,
                                                                                    week,
                                                                                    targetDay,
                                                                                    targetStart,
                                                                                    targetEnd,
                                                                                    targetWeek
                                                                                )
                                                                                // 单周调课可能拆分/合并出新 id，按目标位重收并隐藏防叠影
                                                                                draggingCourseSlots =
                                                                                    viewModel.getCoursesAtSlot(
                                                                                        targetWeek,
                                                                                        targetDay,
                                                                                        targetStart,
                                                                                        targetEnd
                                                                                    )
                                                                                        .filter {
                                                                                            it.isActiveInWeek(
                                                                                                targetWeek
                                                                                            )
                                                                                        }
                                                                                        .map { it.id to targetWeek }
                                                                                        .toSet()
                                                                                snapFloatingCardToTarget(
                                                                                    target.first,
                                                                                    targetStart,
                                                                                    sectionSpan
                                                                                )
                                                                                // 原位置露出的非本周课程淡入放大
                                                                                val sourceCourses =
                                                                                    viewModel.getCoursesAtSlot(
                                                                                        week,
                                                                                        source.dayOfWeek,
                                                                                        source.startSection,
                                                                                        source.endSection
                                                                                    ).filter {
                                                                                        it.id != source.id && !it.isActiveInWeek(
                                                                                            week
                                                                                        )
                                                                                    }
                                                                                if (sourceCourses.isNotEmpty()) {
                                                                                    flashAnimateIn(
                                                                                        sourceCourses.map { it.id }.toSet()
                                                                                    )
                                                                                }
                                                                            } else {
                                                                                // 浮层连贯移到目标卡上方悬停等用户选择
                                                                                pendingConflictCourse =
                                                                                    conflicts.first()
                                                                                setPendingDropTarget(
                                                                                    target.first to targetStart
                                                                                )
                                                                                // 新冲突从第一步开始，清掉上一轮可能残留的两步状态
                                                                                pendingConflictResolution = null
                                                                                conflictConfirmResolution = null
                                                                                showRescheduleConflictDialog =
                                                                                    true
                                                                                val hoverTargetCenter =
                                                                                    computeTargetCenter(
                                                                                        target.first,
                                                                                        targetStart,
                                                                                        sectionSpan
                                                                                    )
                                                                                if (hoverTargetCenter != null) {
                                                                                    coroutineScope.launch {
                                                                                        stopConflictHover()
                                                                                        isConflictHover =
                                                                                            true
                                                                                        isSnapping =
                                                                                            true
                                                                                        // 拖拽位移已在 floatingOffset*
                                                                                        val sectionHPx =
                                                                                            gridGeometry?.sectionHeightPx
                                                                                                ?: 0f
                                                                                        val floatH =
                                                                                            (sectionSpan + 1) * sectionHPx
                                                                                        val gap =
                                                                                            with(density) {
                                                                                                10.dp.toPx()
                                                                                            }
                                                                                        val hoverOffsetX =
                                                                                            hoverTargetCenter.x -
                                                                                                    draggedCardPosition.x
                                                                                        val hoverOffsetY =
                                                                                            hoverTargetCenter.y -
                                                                                                    draggedCardPosition.y -
                                                                                                    floatH - gap
                                                                                        val settleEase =
                                                                                            CubicBezierEasing(
                                                                                                0.32f,
                                                                                                0.72f,
                                                                                                0.28f,
                                                                                                1f
                                                                                            )
                                                                                        val jobX =
                                                                                            launch {
                                                                                                animateFloatState(
                                                                                                    floatingOffsetX,
                                                                                                    hoverOffsetX,
                                                                                                    tween(
                                                                                                        durationMillis = 420,
                                                                                                        easing = settleEase
                                                                                                    )
                                                                                                )
                                                                                            }
                                                                                        val jobY =
                                                                                            launch {
                                                                                                animateFloatState(
                                                                                                    floatingOffsetY,
                                                                                                    hoverOffsetY,
                                                                                                    tween(
                                                                                                        durationMillis = 420,
                                                                                                        easing = settleEase
                                                                                                    )
                                                                                                )
                                                                                            }
                                                                                        val jobScale =
                                                                                            launch {
                                                                                                floatingScale.animateTo(
                                                                                                    1.08f,
                                                                                                    tween(
                                                                                                        durationMillis = 420
                                                                                                    )
                                                                                                )
                                                                                            }
                                                                                        jobX.join(); jobY.join(); jobScale.join()
                                                                                        val bobAmp =
                                                                                            with(density) {
                                                                                                4.dp.toPx()
                                                                                            }
                                                                                        conflictHoverBobJob =
                                                                                            launch {
                                                                                                while (true) {
                                                                                                    animateFloatState(
                                                                                                        floatingOffsetY,
                                                                                                        hoverOffsetY + bobAmp,
                                                                                                        tween(
                                                                                                            durationMillis = 1400,
                                                                                                            easing = FastOutSlowInEasing
                                                                                                        )
                                                                                                    )
                                                                                                    animateFloatState(
                                                                                                        floatingOffsetY,
                                                                                                        hoverOffsetY - bobAmp,
                                                                                                        tween(
                                                                                                            durationMillis = 1400,
                                                                                                            easing = FastOutSlowInEasing
                                                                                                        )
                                                                                                    )
                                                                                                }
                                                                                            }
                                                                                    }
                                                                                } else {
                                                                                    coroutineScope.launch {
                                                                                        floatingScale.animateTo(
                                                                                            1f,
                                                                                            tween(
                                                                                                durationMillis = 180
                                                                                            )
                                                                                        )
                                                                                        delay(180.milliseconds)
                                                                                        isDraggingCard =
                                                                                            false
                                                                                        floatingCardVisible =
                                                                                            false
                                                                                        draggingCourseSlots =
                                                                                            emptySet()
                                                                                        floatingOffsetX.floatValue =
                                                                                            0f
                                                                                        floatingOffsetY.floatValue =
                                                                                            0f
                                                                                    }
                                                                                }
                                                                            }
                                                                        } else {
                                                                            snapFloatingCardToOrigin()
                                                                        }
                                                                    } else if (source != null) {
                                                                        // 无落点（网格外/超节次/休课日/翻周中）同样吸回原位，不凭空消失

                                                                        stopConflictHover()
                                                                        snapFloatingCardToOrigin()
                                                                    } else {
                                                                        dismissFloatingCard()
                                                                    }
                                                                },
                                                                onCourseDragCancel = { _ ->
                                                                    // 周页被回收/手势被系统抢走：
                                                                    // 手指跟丢了，绝不能按最后的落点写库。
                                                                    isFloatingCardDragging = false
                                                                    stopEdgeAutoPage()
                                                                    setPendingDropTarget(null)
                                                                    stopConflictHover()
                                                                    dismissFloatingCard()
                                                                },
                                                                wallpaperBitmap = if (showCustomizePage && !isWindowCutoutActive) originalWallpaperImage else wallpaperImage,
                                                                wallpaperOffset = if (showCustomizePage && !isWindowCutoutActive) originalWallpaperOffset else wallpaperOffset,
                                                                wallpaperScale = if (showCustomizePage && !isWindowCutoutActive) originalWallpaperScale else wallpaperScale,
                                                                useSharedWallpaper = !isShiftMode && wallpaperBitmap != null,
                                                                isWallpaperEditing = isWindowCutoutActive,
                                                                onWallpaperOffsetChange = {
                                                                    wallpaperOffset = it
                                                                },
                                                                onWallpaperScaleChange = {
                                                                    wallpaperScale = it
                                                                },
                                                                appearance = displayAppearance,
                                                                liquidGlassBackdrop = chromeBackdrop,
                                                                softGlassSurface = softGlassSurface,
                                                                tabRedraw = tabGlassRedraw,
                                                                onGridGeometryChange = { geom ->
                                                                    gridGeometry = geom
                                                                    // 翻周停下 / 页内滚停后几何换页
                                                                    if (isFloatingCardDragging) {
                                                                        refreshPendingDropTarget()
                                                                    }
                                                                },
                                                                // 落点高亮按 lambda 传：组合期不求值
                                                                dropHighlight = {
                                                                    // pendingDropTarget 是普通字段，订阅此信号
                                                                    dropTargetRevision
                                                                    val emptyTarget =
                                                                        emptyCellMenuTarget
                                                                    if (emptyTarget != null && shortcutMenuVisible) {
                                                                        emptyTarget.columnDay to (emptyTarget.section..emptyTarget.section)
                                                                    } else {
                                                                        val target = pendingDropTarget
                                                                        val source = draggedCardCourse
                                                                        // 真拖起来才出遮罩；
                                                                        // 松手后的冲突悬停/确认也要保留落点
                                                                        if (floatingCardVisible &&
                                                                            (isFloatingCardDragging || pendingConflictCourse != null) &&
                                                                            target != null && source != null
                                                                        ) {
                                                                            val sectionSpan =
                                                                                source.endSection - source.startSection
                                                                            target.first to (target.second..(target.second + sectionSpan))
                                                                        } else null
                                                                    }
                                                                },
                                                                dropHighlightOrigin = {
                                                                    dropTargetRevision
                                                                    val source = draggedCardCourse
                                                                    if (floatingCardVisible &&
                                                                        (isFloatingCardDragging || pendingConflictCourse != null) &&
                                                                        source != null && !isPasteFlight
                                                                    ) {
                                                                        // 高亮画在网格列上：调课日列要用列星期，不能用数据星期
                                                                        draggedColumnDay to (source.startSection..source.endSection)
                                                                    } else {
                                                                        val emptyTarget =
                                                                            emptyCellMenuTarget
                                                                        if (emptyTarget != null && shortcutMenuVisible) {
                                                                            emptyTarget.columnDay to (emptyTarget.section..emptyTarget.section)
                                                                        } else null
                                                                    }
                                                                },
                                                                // 边缘驻留（即将自动翻周）：周 pager 据此在空闲驻留期预组合邻页
                                                                edgeDwellHint = { edgeAutoPageDirection != 0 },
                                                                scheduleScrollBehavior = scheduleScrollBehavior,
                                                                externalScrollState = scheduleScrollState,
                                                                externalShowCourseDetail = scheduleShowCourseDetail,
                                                                externalSelectedCourse = scheduleSelectedCourse,
                                                                externalSelectedCourses = scheduleSelectedCourses,
                                                                chrome = scheduleChrome(
                                                                    contentBackdrop = scheduleContentBackdrop,
                                                                    forcedDarkTheme = scheduleForced,
                                                                    shiftMode = false,
                                                                    onCourseManage = {
                                                                        schedulePageRouter.navigate(AppRoute.CourseManage)
                                                                    },
                                                                ),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        2 -> {
                                            // 设置页始终跟应用主题，不被壁纸锁深色
                                            val settingsDark = appSettingDark
                                            val settingsThemeColors =
                                                rememberAppThemeColors(isDark = settingsDark)
                                            // 与今日/课表同一套壳：整页不铺 surface，
                                            // 背景交给壳层（共享壁纸），侧栏才采到一致的底色。
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .then(settingsPageClipModifier)
                                                    .then(pageContentLayer(settingsContentBackdrop))
                                            ) {
                                                AppNexioTheme(colors = settingsThemeColors) {

                                                    CompositionLocalProvider(LocalForcedDarkTheme provides null) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .then(pageInsetModifier)
                                                        ) {
                                                            RenderSettingsPane(
                                                                settingsPane,
                                                                SettingsPaneArgs(
                                                                    viewModel = viewModel,
                                                                    scheduleViewModel = scheduleViewModel,
                                                                    settingsViewModel = settingsViewModel,
                                                                    shiftViewModel = shiftViewModel,
                                                                    isShiftMode = false,
                                                                    onExitShiftMode = {},
                                                                    onEnterShiftMode = {
                                                                        FeatureLog.shift("enter_loading")
                                                                        showShiftLoading = true
                                                                        isExitingShift = false
                                                                    },
                                                                    navBarStyle = navBarStyle,
                                                                    settingsScrollBehavior = settingsScrollBehavior,
                                                                    liquidGlassBackdrop = chromeBackdrop,
                                                                    showUpdateSettings = showUpdateSettings,
                                                                )
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        3 -> {
                                            // 组合与否由平板页面宿主决定（按需 + 转场留住旧页）；
                                            // 这里不能按 currentPage 自裁，否则退场旧页变空白。
                                            Box(
                                                Modifier
                                                    .fillMaxSize()
                                                    .then(pageContentLayer(courseManageContentBackdrop))
                                            ) {
                                                TabletCourseManagePane(
                                                    viewModel = viewModel,
                                                    settingsViewModel = settingsViewModel,
                                                    liquidGlassBackdrop = chromeBackdrop,
                                                )
                                            }
                                        }

                                        4 -> {
                                            val shareRepository =
                                                remember { CourseRepository() }
                                            Box(
                                                Modifier
                                                    .fillMaxSize()
                                                    .then(pageContentLayer(switchScheduleContentBackdrop))
                                            ) {
                                                TabletSwitchSchedulePane(
                                                    viewModel = viewModel,
                                                    scheduleViewModel = scheduleViewModel,
                                                    settingsViewModel = settingsViewModel,
                                                    onShareSchedule = { name, changed ->
                                                        onShareSchedule?.invoke(name, changed)
                                                    },
                                                    isScheduleShareable = { name ->
                                                        buildShareScheduleMap(
                                                            shareRepository,
                                                            name
                                                        ) != null
                                                    },
                                                    onSaveScheduleImage = onSaveScheduleImage,
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    when (page) {
                                        0 -> Box(Modifier.fillMaxSize().then(pageInsetModifier)) {
                                                // 内容避让右侧安全区；壁纸/页面背景仍铺到屏幕边缘
                                                val shiftPageRouter = LocalAppRouter.current
                                                ShiftScheduleScreen(
                                                    shiftViewModel = shiftViewModel,
                                                    settingsViewModel = settingsViewModel,
                                                    pageState = weekPageState,
                                                    pageCount = totalWeeks,
                                                    scheduleDataVersion = dataVersion,
                                                    cardHeightPerSection = currentAppearance().cardHeight,
                                                    scheduleScrollBehavior = scheduleScrollBehavior,
                                                    isInFreeformWindow = isInFreeformWindow,
                                                    titleBarHeight = 56.dp,
                                                    liquidGlassBackdrop = chromeBackdrop,
                                                    chrome = scheduleChrome(
                                                        contentBackdrop = shiftContentBackdrop,
                                                        forcedDarkTheme = wallpaperForcedDark,
                                                        shiftMode = true,
                                                        onCourseManage = {
                                                            shiftPageRouter.navigate(AppRoute.CourseManage)
                                                        },
                                                    ),
                                                )
                                        }

                                        1 -> Box(modifier = settingsPageClipModifier) {
                                            // 卡片面铺满整屏，列表内容再避让右侧安全区（口径同手机设置页）
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    // background 在 padding 之前，让卡片面铺到屏幕边缘
                                                    .background(NexioTheme.colorScheme.surface)
                                                    .then(pageInsetModifier)
                                            ) {
                                                RenderSettingsPane(
                                                    settingsPane,
                                                    SettingsPaneArgs(
                                                        viewModel = viewModel,
                                                        scheduleViewModel = scheduleViewModel,
                                                        settingsViewModel = settingsViewModel,
                                                        shiftViewModel = shiftViewModel,
                                                        isShiftMode = true,
                                                        onExitShiftMode = {
                                                            FeatureLog.shift("exit_loading")
                                                            showShiftLoading = true
                                                            isExitingShift = true
                                                        },
                                                        onEnterShiftMode = {
                                                            showShiftLoading = true
                                                            isExitingShift = false
                                                        },
                                                        navBarStyle = navBarStyle,
                                                        settingsScrollBehavior = settingsScrollBehavior,
                                                        liquidGlassBackdrop = chromeBackdrop,
                                                        showUpdateSettings = showUpdateSettings,
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            // 今日页与课表时间轴共用同一个分钟时钟，全 App 只起一个 tick
                            val appMinuteClock = remember { AppMinuteClock() }
                            LaunchedEffect(Unit) {
                                while (true) {
                                    appMinuteClock.minute.intValue = nowMinuteOfDay()
                                    delay(millisUntilNextMinute().milliseconds)
                                }
                            }
                            val mainPagerPageContent: @Composable (Int) -> Unit = { page ->
                                CompositionLocalProvider(
                                    LocalPageStartPadding provides pageStartModifier,
                                    LocalAppMinuteClock provides appMinuteClock,
                                ) {
                                    // 页面容器一律铺满，避让只发生在内容层
                                    Box(Modifier.fillMaxSize()) {
                                        mainPagerPageBody(page)
                                    }
                                }
                            }
                            // 竖排分支不预组合邻页：Compose 从「当前页+1」数
                            // beyondViewportPageCount 页，不夹回 pageCount
                            // （折叠屏 iPhone 实测越界崩溃）。
                            // 平板页面组合交给下方宿主，pager 只当位置源、每页留透明占位。

                            val verticalPager = verticalMainPagerState
                            // 只在竖排分支启用：退回自绘平移时页面已在窗口里，
                            // 再挂宿主会组合两遍
                            val tabletHosted = isTablet && !isShiftMode &&
                                    useVerticalMainPager && verticalPager != null
                            if (useVerticalMainPager && verticalPager != null) {
                                VerticalPager(
                                    state = verticalPager,
                                    modifier = mainPagerModifier,
                                    key = mainPagerPageKey,
                                    userScrollEnabled = false,
                                    beyondViewportPageCount = 0,
                                ) { page ->
                                    if (tabletHosted) {
                                        // 内容在宿主层；这里只让 pager 保留这一页的位置
                                        Box(Modifier.fillMaxSize())
                                    } else {
                                        mainPagerPageContent(page)
                                    }
                                }
                            } else {
                                // 手机切 tab：自绘平移，关闭手势
                                HorizontalPageSwitch(
                                    state = mainTabSwitchState,
                                    pageCount = mainPagerPageCount,
                                    modifier = mainPagerModifier,
                                    swipeEnabled = false,
                                ) { page -> mainPagerPageContent(page) }
                            }
                            if (tabletHosted) {
                                val transitionProgress = remember {
                                    { tabletTabTransition.floatValue }
                                }
                                TabletMainTabPages(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .nestedScroll(mainContentNestedScroll),
                                    currentPage = mainTabPosition.currentPage,
                                    fromPage = tabletTransitionFrom,
                                    active = tabletTabTransitionActive,
                                    progress = transitionProgress,
                                    pageCount = mainPagerPageCount,
                                    content = mainPagerPageContent,
                                )
                            }
                        }
                    }

                    // 仅手机端显示：不在当前周/天时常驻；
                    // Pad 顶栏已有返回按钮，不叠加
                    val isPhoneChrome = navBarStyle != "rail"
                    val shouldShowBackToNowFab = isPhoneChrome &&
                            !isShiftMode &&
                            !showDetail &&
                            !showCustomizePage &&
                            !showSwitchSchedule &&
                            !isWindowCutoutActive &&
                            !shortcutMenuVisible &&
                            !floatingCardVisible &&
                            when (selectedTab) {
                                0 -> !todayIsToday
                                1 -> !isViewingCurrentWeek
                                else -> false
                            }
                    val backToNowLabel = ChromeStr.todayBadge()
                    // 沿用底栏的间距算法：按钮悬在底栏胶囊上方，底栏间距变了这里要跟着变
                    val backToNowBottomPadding = if (nativeBottomBar) {
                        hostNavigation!!.bottomBarInset.toFloat().dp + 8.dp
                    } else bottomFloatingPadding() + 56.dp
                    Box(modifier = Modifier.fillMaxSize()) {
                        // None 转场 + 手动 appear + clip=false，
                        // 避免收拢尺寸时把阴影裁掉
                        AnimatedVisibility(
                            visible = shouldShowBackToNowFab,
                            enter = EnterTransition.None,
                            exit = ExitTransition.None,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                // 原生 chrome 上报的 occupied region 已含安全区
                                .padding(bottom = backToNowBottomPadding)
                                .zIndex(20f)
                        ) {
                            val appear by transition.animateFloat(
                                transitionSpec = {
                                    if (targetState == EnterExitState.Visible) {
                                        tween(durationMillis = 320, easing = FastOutSlowInEasing)
                                    } else {
                                        tween(durationMillis = 200, easing = FastOutSlowInEasing)
                                    }
                                },
                                label = "BackToNowAppear"
                            ) { if (it == EnterExitState.Visible) 1f else 0f }

                            // 与底栏同属底部 chrome：单独录一层进组合，弹窗采底栏时连带采到它；

                            // 按钮自身采样源是 chromeBackdrop，不含本层，不会自采样。
                            Box(
                                modifier = Modifier.then(
                                    if (AppMaterialSettings.isNoneTier()) {
                                        Modifier
                                    } else {
                                        Modifier.layerBackdrop(backToNowSampleBackdrop)
                                    }
                                )
                            ) {
                                BackToNowFloatingButton(
                                    backdrop = chromeBackdrop,
                                    label = backToNowLabel,
                                    modifier = Modifier.graphicsLayer {
                                        transformOrigin = TransformOrigin(0.5f, 1f)
                                        scaleX = 0.6f + 0.4f * appear
                                        scaleY = 0.6f + 0.4f * appear
                                        alpha = appear
                                        clip = false
                                    },
                                    onClick = {
                                        if (selectedTab == 0) {
                                            scrollToTodayTrigger++
                                        } else {
                                            // 标题立刻切到本周，再滑一页过去
                                            coroutineScope.launch { jumpToWeek(currentWeek) }
                                        }
                                    },
                                )
                            }
                        }

                    }

                    // 宿主把分享 Intent 摊平成 SharedFileIntent，并提供读 uri 全文的回调
                    ShareImportDialog(
                        shareIntent = sharedFileIntent,
                        onShareIntentConsumed = onShareIntentConsumed,
                        readSharedFileText = { uriString -> onReadSharedFileText?.invoke(uriString) },
                        courseViewModel = viewModel,
                        scheduleViewModel = scheduleViewModel,
                        settingsViewModel = settingsViewModel,
                        liquidGlassBackdrop = overlayGlassBackdrop,
                    )

                    // 更新能力（检查/下载/校验/安装）由宿主注入
                    UpdateDialog(
                        updateController = updateController ?: NoopUpdateController,
                        liquidGlassBackdrop = overlayGlassBackdrop,
                        onShowChanged = { updateDialogShowing = it },
                    )

                    var jumpWeekTemp by remember { mutableIntStateOf(1) }
                    val hapticFeedback = LocalHapticFeedback.current
                    LaunchedEffect(showJumpWeekDialog) {
                        if (showJumpWeekDialog) {
                            jumpWeekTemp = weekPageState.currentPage + 1
                        }
                    }
                    OverlayDialog(
                        title = ChromeStr.jumpToWeek(),
                        show = showJumpWeekDialog,
                        liquidGlassBackdrop = overlayGlassBackdrop,
                        onDismissRequest = { viewModel.hideJumpWeekDialog() }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            NumberPicker(
                                value = jumpWeekTemp,
                                onValueChange = { jumpWeekTemp = it },
                                range = 1..totalWeeks,
                                visibleItemCount = 3,
                                itemHeight = 60.dp,
                                textStyle = NexioTheme.textStyles.title2,
                                label = { CommonStr.weekN(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 20.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FlatTextButton(
                                    text = CommonStr.cancel(),
                                    onClick = {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                        viewModel.hideJumpWeekDialog()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                FlatTextButton(
                                    text = CommonStr.ok(),
                                    onClick = {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                        viewModel.hideJumpWeekDialog()
                                        coroutineScope.launch {
                                            // 跳周同样立刻切标题，不等落页
                                            jumpToWeek(jumpWeekTemp)
                                        }
                                    },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    val editingCourse by viewModel.editingCourse.collectAsState()
                    val selectedStartSection by viewModel.selectedStartSection.collectAsState()
                    val selectedEndSection by viewModel.selectedEndSection.collectAsState()
                    val editingStartSection =
                        editingCourse?.startSection ?: selectedStartSection
                    val editingEndSection = editingCourse?.endSection ?: selectedEndSection
                    val addDialogSectionTimes by settingsViewModel.sectionTimes.collectAsState()

                    // 弹层在 popupHost 里天然吃页面主题，这里不再套主题，
                    // 否则底色与卡片会分裂。
                    val addDialogDefaultWeeks by viewModel.addDialogDefaultWeeks.collectAsState()
                    val addDialogCustomTime by viewModel.addDialogCustomTime.collectAsState()
                    AddCourseDialog(
                        show = showAddDialog,
                        course = editingCourse,
                        selectedDay = viewModel.selectedDay.collectAsState().value,
                        liquidGlassBackdrop = overlayGlassBackdrop,
                        totalWeeks = totalWeeks,
                        totalSections = totalSections,
                        defaultStartSection = editingStartSection,
                        defaultEndSection = editingEndSection,
                        defaultWeeks = addDialogDefaultWeeks,
                        defaultCustomStartTime = addDialogCustomTime?.first,
                        defaultCustomEndTime = addDialogCustomTime?.second,
                        getOccupiedWeeks = { dayOfWeek, startSection, endSection, excludeIds, startTime, endTime ->
                            viewModel.getOccupiedWeeks(
                                dayOfWeek = dayOfWeek,
                                startSection = startSection,
                                endSection = endSection,
                                excludeIds = excludeIds.toSet(),
                                startTime = startTime,
                                endTime = endTime
                            )
                        },
                        onDismiss = { viewModel.hideDialog() },
                        onConfirm = { course ->
                            if (editingCourse != null) {
                                viewModel.updateCourse(course)
                            } else {
                                viewModel.addCourse(course)
                            }
                        },
                        onDelete = { courseId ->
                            viewModel.deleteCourse(courseId)
                        },
                        sectionTimes = addDialogSectionTimes
                    )
                    DeleteWeekCourseDialog(
                        show = showDeleteConfirmDialog,
                        course = deleteConfirmCourse,
                        week = draggedWeek,
                        viewModel = viewModel,
                        liquidGlassBackdrop = overlayGlassBackdrop,
                        hapticFeedback = hapticFeedback,
                        onDismiss = { showDeleteConfirmDialog = false },
                    )
                    PasteRangeDialog(
                        show = showPasteRangeDialog,
                        courseName = copiedCourseForPaste?.name ?: "",
                        liquidGlassBackdrop = overlayGlassBackdrop,
                        hapticFeedback = hapticFeedback,
                        onPaste = { allWeeks ->
                            val meta = copiedCourseForPaste
                            val target = pasteRangeTarget
                            if (meta != null && target != null) {
                                // 写库用调课映射后的数据坐标；飞行/几何用列星期
                                val day = target.dataDay
                                val section = target.section
                                val span = (meta.endSection - meta.startSection).coerceAtLeast(0)
                                val endSection = section + span
                                // 「当前周」=该格所属教学周；调课日为 followWeek
                                val pasteWeek = target.dataWeek
                                if (endSection > totalSections) {
                                    showToast(ChromeStr.pasteNoSpace())
                                } else {
                                    val conflicts = viewModel.getCoursesAtSlot(
                                        pasteWeek,
                                        day,
                                        section,
                                        endSection
                                    )
                                        .filter { it.isActiveInWeek(pasteWeek) }
                                    if (conflicts.isNotEmpty()) {
                                        showToast(ChromeStr.pasteTargetOccupied())
                                    } else {
                                        val pasted = if (allWeeks) {
                                            meta.copy(
                                                id = randomUuidV4(),
                                                dayOfWeek = day,
                                                startSection = section,
                                                endSection = endSection,
                                                scheduleId = "",
                                                isCustomTime = false,
                                                customStartTime = null,
                                                customEndTime = null,
                                                lastModified = kotlin.time.Clock.System.now()
                                                    .toEpochMilliseconds()
                                            )
                                        } else {
                                            meta.copy(
                                                id = randomUuidV4(),
                                                dayOfWeek = day,
                                                startSection = section,
                                                endSection = endSection,
                                                startWeek = pasteWeek,
                                                endWeek = pasteWeek,
                                                weekType = Course.WEEK_TYPE_ALL,
                                                selectedWeeks = emptyList(),
                                                scheduleId = "",
                                                isCustomTime = false,
                                                customStartTime = null,
                                                customEndTime = null,
                                                lastModified = kotlin.time.Clock.System.now()
                                                    .toEpochMilliseconds()
                                            )
                                        }
                                        // 落地后再写入课程
                                        playPasteFlightAnimation(
                                            meta,
                                            target.columnDay,
                                            section
                                        ) {
                                            viewModel.addCourse(pasted)
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                        }
                                    }
                                }
                            }
                            showPasteRangeDialog = false
                            pasteRangeTarget = null
                        },
                        onDismiss = {
                            showPasteRangeDialog = false
                            pasteRangeTarget = null
                        },
                    )
                    // 第一步只选处理方式；覆盖/交换不直接写库，
                    // 等退出动画结束再开第二步确认弹窗
                    RescheduleConflictDialog(
                        show = showRescheduleConflictDialog,
                        liquidGlassBackdrop = overlayGlassBackdrop,
                        hapticFeedback = hapticFeedback,
                        onCancel = {
                            pendingConflictResolution = null
                            conflictConfirmResolution = null
                            showRescheduleConflictDialog = false
                            pendingConflictCourse = null
                            // 取消 = 不落课，浮层按相邻页锚点飞回源周方向
                            flyFloatingCardHome()
                        },
                        onChooseOverwrite = {
                            pendingConflictResolution = ConflictResolution.OVERWRITE
                            showRescheduleConflictDialog = false
                        },
                        onChooseSwap = {
                            pendingConflictResolution = ConflictResolution.SWAP
                            showRescheduleConflictDialog = false
                        },
                        onDismissFinished = {
                            val resolution = pendingConflictResolution
                            if (resolution != null) {
                                pendingConflictResolution = null
                                conflictConfirmResolution = resolution
                            }
                        },
                    )
                    // 第二步写明具体操作，确认后才写库
                    RescheduleConflictConfirmDialog(
                        show = conflictConfirmResolution != null,
                        resolution = conflictConfirmResolution ?: ConflictResolution.OVERWRITE,
                        source = draggedCardCourse,
                        target = pendingConflictCourse,
                        // 写库走数据坐标；flyFloatingCardToDropTarget 仍读列坐标算几何
                        dropTarget = pendingDropTarget?.let {
                            dataPositionForColumn(it.first).first to it.second
                        },
                        dropTargetWeek = pendingDropTarget?.let {
                            dataPositionForColumn(it.first).second
                        } ?: draggedWeek,
                        draggedWeek = draggedWeek,
                        viewModel = viewModel,
                        liquidGlassBackdrop = overlayGlassBackdrop,
                        hapticFeedback = hapticFeedback,
                        onCancel = {
                            // pendingConflictCourse 留到退出动画结束再清，
                            // 否则关闭时 summary 会突变
                            conflictConfirmResolution = null
                            pendingConflictResolution = null
                            flyFloatingCardHome()
                        },
                        onOverwriteResolved = {
                            // 同上：数据留到 onDismissFinished 再清，保证退出时文案稳定
                            conflictConfirmResolution = null
                            pendingConflictResolution = null
                            val source = draggedCardCourse
                            val target = pendingDropTarget
                            if (source != null && target != null) {
                                val (targetDay, targetWeek) = dataPositionForColumn(target.first)
                                val span = source.endSection - source.startSection
                                val atTarget = viewModel.getCoursesAtSlot(
                                    targetWeek, targetDay, target.second, target.second + span
                                )
                                draggingCourseSlots = atTarget
                                    .filter { it.isActiveInWeek(targetWeek) }
                                    .map { it.id to targetWeek }
                                    .toSet()
                            }
                            flyFloatingCardToDropTarget()
                        },
                        onSwapResolved = {
                            conflictConfirmResolution = null
                            pendingConflictResolution = null
                            val conflict = pendingConflictCourse
                            val source = draggedCardCourse
                            val target = pendingDropTarget
                            val week = draggedWeek
                            if (source != null && target != null) {
                                val (targetDay, targetWeek) = dataPositionForColumn(target.first)
                                val span = source.endSection - source.startSection
                                // 目标位按目标周次收、源位按 draggedWeek 收（调课日两者可能不同）
                                val atTarget = viewModel.getCoursesAtSlot(
                                    targetWeek, targetDay, target.second, target.second + span
                                ).filter { it.isActiveInWeek(targetWeek) }
                                val atSource = viewModel.getCoursesAtSlot(
                                    week, source.dayOfWeek, source.startSection, source.endSection
                                ).filter { it.isActiveInWeek(week) }
                                draggingCourseSlots =
                                    (atTarget.map { it.id to targetWeek } +
                                            atSource.map { it.id to week }).toSet()
                            }
                            if (conflict != null) {
                                flySwapCards(conflict)
                            } else {
                                dismissFloatingCard()
                            }
                        },
                        onOverwrite = { ids -> flashAnimateIn(ids) },
                        onSwap = { ids -> flashAnimateIn(ids) },
                        onDismissFinished = {
                            // 完全退出后再清冲突数据，动画期间文案不变
                            pendingConflictCourse = null
                            pendingConflictResolution = null
                            conflictConfirmResolution = null
                        },
                    )
                    // 节点常驻组合树、仅 show 控显隐，退出动画才能播完；notice 在 Scaffold 之外声明，供采样层先读
                    LaunchedEffect(privacyConsented) {
                        // 未同意隐私政策前不触网
                        if (!privacyConsented) return@LaunchedEffect
                        val n = NoticeFetcher.fetch()
                        if (n != null && NoticeFetcher.shouldShow(n)) {
                            notice = n
                        }
                    }
                    OverlayDialog(
                        title = notice?.title,
                        summary = notice?.content?.ifBlank { null },
                        show = notice != null,
                        liquidGlassBackdrop = overlayGlassBackdrop,
                        onDismissRequest = { notice = null },
                        onDismissFinished = { notice = null }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            notice?.let { n ->
                                FlatTextButton(
                                    text = CommonStr.done(),
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                        NoticeFetcher.markSeen(n)
                                        notice = null
                                    }
                                )
                            }
                        }
                    }
                    // 高光节点只需边长 = min(短边, 250dp)×0.5 的正方形：
                    // 径向遮罩在半径外恒为 0，整屏节点要多付两次全屏离屏。
                    val glowRadiusPx = remember(windowInfo.containerSize, density) {
                        val container = windowInfo.containerSize
                        val shortSide = minOf(container.width, container.height).toFloat()
                        val cap = with(density) { 250.dp.toPx() }
                        (if (shortSide > 0f) minOf(shortSide, cap) else cap) * 0.5f
                    }
                    // 遮罩渐变随节点尺寸固定，逐帧只读不重建（否则每帧都要新建 Brush/颜色表）
                    val glowMaskBrush = remember(glowRadiusPx) {
                        val r = glowRadiusPx.coerceAtLeast(1f)
                        Brush.radialGradient(
                            colors = listOf(Color.White, Color.White, Color.Transparent),
                            center = Offset(r, r),
                            radius = r,
                        )
                    }
                    Box(
                        Modifier
                            // 位移在 layout 阶段读 float state：不进组合，不触发重组
                            .offset {
                                IntOffset(
                                    (draggedCardPosition.x + floatingOffsetX.floatValue - glowRadiusPx)
                                        .roundToInt(),
                                    (draggedCardPosition.y + floatingOffsetY.floatValue - glowRadiusPx)
                                        .roundToInt()
                                )
                            }
                            .size(with(density) { (glowRadiusPx * 2f).coerceAtLeast(1f).toDp() })
                            .drawWithContent {
                                if (glowAlpha > 0f) {
                                    drawContext.canvas.saveLayer(
                                        Rect(0f, 0f, size.width, size.height),
                                        Paint()
                                    )
                                    drawContent()
                                    drawRect(brush = glowMaskBrush, blendMode = BlendMode.DstIn)
                                    drawContext.canvas.restore()
                                }
                            }
                            .drawBackdrop(
                                backdrop = chromeBackdrop,
                                shadow = null,
                                shape = { RectangleShape },
                                effects = { colorControls(saturation = 1.5f) },
                            )
                    )
                }
            }
            // 始终用主题包裹保持结构恒定；深浅在原地切换即可，重建实例会卡一帧
            val effectiveForcedDark = if (captureThemeActive) captureThemeIsDark else forcedDark
            val effectiveDark = effectiveForcedDark ?: appSettingDark
            val pageColors = rememberAppThemeColors(isDark = effectiveDark)
            AppNexioTheme(colors = pageColors) {
                CompositionLocalProvider(
                    LocalForcedDarkTheme provides effectiveForcedDark,
                    LocalChromeStartInset provides startInsetDp,
                    // 顶栏槽与内容槽共用一个越界实例：材质判据的「顶部下拉回弹」才成立
                    LocalOverScrollState provides mainOverScrollState,
                ) {
                    // 顶栏已移进页面、转场由页面宿主完成；这里不包整屏 graphicsLayer：
                    // 常驻 layer 会在侧栏展开重排时让玻璃采样贴着旧层走，动画乱闪

                    scaffoldContent()
                }
            }

        }
    }
}

/**
 * 鸿蒙 ArkUI 宿主右上角按钮的唯一发布点：今日/课表各一组，位移取主 tab 的 currentPage + offsetFraction。
 *
 * 顶栏按钮随主 tab 位置平移，与 Compose 侧保持同一位移口径。
 */
@Composable
private fun PublishNativeTopBarButtons(
    host: NativeTopBarHost,
    position: MainTabPosition,
    vertical: Boolean,
    isTablet: Boolean,
    isShiftMode: Boolean,
    screenWidthDp: Float,
    screenHeightDp: Float,
    titleEndPadding: Dp,
    onSwitchSchedule: () -> Unit,
    onJumpWeek: () -> Unit,
    onJumpToDate: () -> Unit,
    onCourseManage: () -> Unit,
    onEnterCustomize: () -> Unit,
) {
    val buttonSize = 42.dp
    val statusBarHeight =
        if (hostVerticalBarEdge()) 0.dp
        else WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // 折叠顶栏 collapsed 高 52，按钮在其中垂直居中 ⇒ 与 Compose 侧同一中线
    val top = statusBarHeight + (CollapsedHeight - buttonSize) / 2

    val page = position.currentPage
    val fraction = position.offsetFraction
    // 与顶栏同一套 delta：今日页 0、课程表页 1（排班模式只有课程表页）
    val todayDelta = (if (isShiftMode) -1f else 0f) - page - fraction
    val scheduleDelta = (if (isShiftMode) 0f else 1f) - page - fraction

    val todayMenu = remember {
        listOf(
            NativeTopBarMenuItem("jumpToDate", ChromeStr.jumpToDate()),
            NativeTopBarMenuItem("courseManage", ChromeStr.courseManage()),
            NativeTopBarMenuItem("customize", ChromeStr.scheduleAppearance()),
        )
    }
    val scheduleMenu = remember(isShiftMode) {
        buildList {
            add(NativeTopBarMenuItem("jumpWeek", ChromeStr.jumpToWeek()))
            if (!isShiftMode) add(NativeTopBarMenuItem("courseManage", ChromeStr.courseManage()))
            add(NativeTopBarMenuItem("customize", ChromeStr.scheduleAppearance()))
        }
    }
    val state = NativeTopBarState(
        today = NativeTopBarGroup(
            showsSwitch = false,
            showsMore = !isTablet,
            menu = todayMenu,
            offsetXDp = if (vertical) 0f else todayDelta * screenWidthDp,
            offsetYDp = if (vertical) todayDelta * screenHeightDp else 0f,
        ),
        schedule = NativeTopBarGroup(
            showsSwitch = !isShiftMode && !isTablet,
            showsMore = !isTablet,
            menu = scheduleMenu,
            offsetXDp = if (vertical) 0f else scheduleDelta * screenWidthDp,
            offsetYDp = if (vertical) scheduleDelta * screenHeightDp else 0f,
        ),
        onSurfaceArgb = NexioTheme.colorScheme.onSurface.toArgb().toLong() and 0xFFFFFFFFL,
        topDp = top.value,
        sizeDp = buttonSize.value,
        spacingDp = 8f,
        rightPadDp = (16.dp + titleEndPadding).value,
    )
    SideEffect {
        host.state = state
        host.onAction = { id ->
            when (id) {
                "switchSchedule" -> onSwitchSchedule()
                "jumpWeek" -> onJumpWeek()
                "jumpToDate" -> onJumpToDate()
                "courseManage" -> onCourseManage()
                "customize" -> onEnterCustomize()
            }
        }
    }
    DisposableEffect(host) {
        onDispose {
            host.state = null
            host.onAction = null
        }
    }
}

/**
 * 平板主 tab 页面宿主：今日(0)/课程表(1) 常驻，其余页仅当前页或转场旧页时组合（不预加载）。
 * 顶栏在页面内，各槽自担缩放/模糊/alpha：旧页 1.0→SCALE_MIN + 模糊渐强 + 淡出，新页反之。
 * 角色组合期定死（隐藏/稳态/旧页/新页），仅交叉两页挂 layer；进度只在 graphicsLayer 绘制期读。
 * 隐藏页跳过绘制、place 屏外，保留组合与测量但不吃点击。
 */
@Composable
private fun TabletMainTabPages(
    modifier: Modifier,
    currentPage: Int,
    fromPage: Int,
    active: Boolean,
    progress: () -> Float,
    pageCount: Int,
    content: @Composable (Int) -> Unit,
) {
    val pages = remember(currentPage, fromPage, active, pageCount) {
        (listOf(0, 1) + listOfNotNull(
            currentPage.takeIf { it in 2 until pageCount },
            fromPage.takeIf { active && it in 2 until pageCount && it != currentPage },
        )).distinct().sorted()
    }
    Box(modifier) {
        for (page in pages) {
            key(page) {
                // 0 隐藏 / 1 稳态当前页 / 2 转场旧页 / 3 转场新页
                val role = when {
                    !active -> if (page == currentPage) 1 else 0
                    page == fromPage -> 2
                    page == currentPage -> 3
                    else -> 0
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // 新页压在退场旧页之上，交叉时不被旧页盖住
                        .zIndex(if (page == currentPage) 1f else 0f)
                        .then(
                            if (role >= 2) Modifier.graphicsLayer {
                                val p = progress()
                                val old = role == 2
                                alpha = if (old) 1f - p else p
                                val min = TabletTabTransitionSpec.SCALE_MIN
                                val s = if (old) {
                                    1f + (min - 1f) * p
                                } else {
                                    min + (1f - min) * p
                                }
                                scaleX = s
                                scaleY = s
                                val blurDp = TabletTabTransitionSpec.MAX_BLUR_DP *
                                        if (old) p else (1f - p)
                                renderEffect = if (blurDp > 0.01f && isRenderEffectSupported()) {
                                    val blurPx = blurDp.dp.toPx()
                                    BlurEffect(null, blurPx, blurPx, TileMode.Clamp)
                                } else null
                            } else Modifier
                        )
                        .drawWithContent {
                            if (role != 0) drawContent()
                        }
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            layout(placeable.width, placeable.height) {
                                if (role != 0) {
                                    placeable.place(0, 0)
                                } else {
                                    // 移出命中区，组合与测量照旧保留
                                    placeable.place(-placeable.width, 0)
                                }
                            }
                        },
                ) { content(page) }
            }
        }
    }
}
