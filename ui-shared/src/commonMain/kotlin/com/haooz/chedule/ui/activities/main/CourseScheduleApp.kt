package com.haooz.chedule.ui.activities.main

import com.haooz.chedule.ui.mascot.*
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.SwitchCardSnapshotStore
import com.haooz.chedule.data.WallpaperStore
import com.haooz.chedule.data.appearance.AppearanceConfig
import com.haooz.chedule.data.appearance.CardRefractionLevel
import com.haooz.chedule.data.backup.NoopScheduleFileController
import com.haooz.chedule.data.backup.ScheduleFileController
import com.haooz.chedule.data.backup.SyncManager
import com.haooz.chedule.data.backup.WebDavManager
import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.model.TeachingWeekReorganization
import com.haooz.chedule.data.platform.UpdateController
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.util.nowLocalTime
import com.haooz.chedule.i18n.AppLanguage
import com.haooz.chedule.i18n.LanguageStore
import com.haooz.chedule.ui.activities.CalDavAutoImportHost
import com.haooz.chedule.ui.activities.campus.CampusAutoUpdateHost
import com.haooz.chedule.ui.activities.campus.CampusHomePreloader
import com.haooz.chedule.ui.activities.oobe.OnboardingFlow
import com.haooz.chedule.ui.activities.today.TodayAssistantCardData
import com.haooz.chedule.ui.components.SharedFileIntent
import com.haooz.chedule.ui.components.TabletNavSamplingTracker
import com.haooz.chedule.ui.components.TabletNavSideState
import com.haooz.chedule.ui.components.rememberPageSwitchState
import com.haooz.chedule.ui.navigation.AppRoute
import com.haooz.chedule.ui.navigation.LocalAppRouter
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.FeatureLog
import com.haooz.chedule.ui.utils.LocalHostNavigation
import com.haooz.chedule.ui.utils.LocalHostOverlays
import com.haooz.chedule.ui.utils.LocalNativeBottomBarHost
import com.haooz.chedule.ui.utils.LocalNativeTopBarHost
import com.haooz.chedule.ui.utils.ShiftModeRequest
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.rememberAppSettingDark
import com.haooz.chedule.ui.utils.rememberScheduleThemeMode
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.chedule.ui.utils.screenHeightDp
import com.haooz.chedule.ui.utils.screenWidthDp
import com.haooz.chedule.ui.web.LocalWebHostFactory
import com.haooz.chedule.ui.web.WebHostFactory
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.chedule.viewmodel.ScheduleViewModel
import com.haooz.chedule.viewmodel.SettingsViewModel
import com.haooz.chedule.viewmodel.ShiftViewModel
import com.haooz.chedule.viewmodel.courseViewModel
import com.haooz.chedule.viewmodel.scheduleViewModel
import com.haooz.chedule.viewmodel.settingsViewModel
import com.haooz.chedule.viewmodel.shiftViewModel
import com.haooz.nexioui.motion.CUSTOMIZE_COVER_FADE_MILLIS
import com.haooz.nexioui.motion.CUSTOMIZE_COVER_SCALE_MILLIS
import com.haooz.nexioui.motion.CustomizePageEasing
import com.haooz.nexioui.motion.LocalMorphSourceExclusions
import com.haooz.nexioui.motion.OOBE_HOME_ENTER_MILLIS
import com.haooz.nexioui.motion.OOBE_HOME_FADE_DELAY_MILLIS
import com.haooz.nexioui.motion.OOBE_HOME_FADE_MILLIS
import com.haooz.nexioui.motion.OobeHomeSpringEasing
import com.haooz.nexioui.motion.OobeSinOutEasing
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.rememberSharedScrollBehavior
import com.haooz.nexioui.window.isTabletWidth
import com.haooz.nexioui.window.toShape
import com.haooz.softglass.GlassEnvironment
import com.haooz.softglass.backdrop.backdrops.rememberCombinedBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.melt.GlassMeltGroup
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/** 宿主注入的位图回收：Android 主动 recycle，其余平台为 null 交给 GC；全屏快照较大，仅靠 GC 会拖慢主界面。 */
var bitmapRecycler: ((ImageBitmap) -> Unit)? = null

/** 点「课表外观」到截屏的统一等待（等按压动效结束），各入口共用，避免重复 delay。 */
internal const val CUSTOMIZE_ENTRY_DELAY_MS = 320L

/**
 * 课表主界面外壳：注入宿主能力、搭建采样层，内容交给 [CourseScheduleAppMainContent] 与 [CourseScheduleAppOverlayLayers]。
 * 平台差异通过可空参数表达，传 null 不渲染；宿主参数写入 [CourseScheduleAppState] 普通字段。
 * `resumeCount > 1` 才刷新设置与课表，避免冷启动重复全量刷新；`showUpdateSettings` 控制设置页更新入口。
 */
@Suppress("RememberReturnType")
@Composable
fun CourseScheduleApp(
    privacyConsented: Boolean = true,
    resumeCount: Int = 0,
    isInFreeformWindow: Boolean = false,
    onSystemBarsChanged: (statusDark: Boolean, navDark: Boolean) -> Unit = { _, _ -> },
    onHolidayDataChanged: () -> Unit = {},
    onPickWallpaperImage: (((ImageBitmap?) -> Unit) -> Unit)? = null,
    onShareSchedule: ((scheduleName: String, onSharingChanged: (Boolean) -> Unit) -> Unit)? = null,
    /** 学期课表预览「保存为图片」；非 Android 宿主传 `null` 隐藏下载按钮。 */
    onSaveScheduleImage: ((ImageBitmap) -> Unit)? = null,
    onReadSharedFileText: ((String) -> String?)? = null,
    sharedFileIntent: SharedFileIntent? = null,
    onShareIntentConsumed: () -> Unit = {},
    settingsPane: (@Composable (SettingsPaneArgs) -> Unit)? = null,
    todayAssistantCard: (@Composable (TodayAssistantCardData) -> Unit)? = null,
    updateController: UpdateController? = null,
    showUpdateSettings: Boolean = true,
    webHostFactory: WebHostFactory? = null,
    /** 选择本地 JSON 文件的能力（校园「调试功能包」用）；默认空实现点了无反应。 */
    scheduleFileController: ScheduleFileController = NoopScheduleFileController,
) {
    // 语言偏好只在根组合恢复一次，AppLanguage.set 自行落盘
    remember { AppLanguage.init(LanguageStore.load()) }

    // 未同意隐私政策则走引导；宿主翻转该参数可触发全员重新同意。
    var showOnboarding by remember { mutableStateOf(!privacyConsented) }
    LaunchedEffect(privacyConsented) {
        if (!privacyConsented) showOnboarding = true
    }
    // 引导到达末页前不组合主内容，首帧绘制完成后才显示「开始使用」
    var mainContentReady by remember { mutableStateOf(!showOnboarding) }
    var mainContentLoaded by remember { mutableStateOf(!showOnboarding) }
    // 退场：主界面 1.36→1 弹出并延迟淡入，裁切跟随真实动画
    var onboardingFinishing by remember { mutableStateOf(false) }
    var mainEnterClipActive by remember { mutableStateOf(false) }
    val mainEnterScale by animateFloatAsState(
        targetValue = if (onboardingFinishing || !showOnboarding) 1f else 1.36f,
        animationSpec = tween(
            OOBE_HOME_ENTER_MILLIS,
            easing = OobeHomeSpringEasing,
        ),
        label = "mainEnterScale",
        // 弹簧会越过 1 再回弹，不能按阈值或墙钟时间提前撤掉圆角。
        finishedListener = { if (it == 1f) mainEnterClipActive = false },
    )
    val mainEnterAlpha by animateFloatAsState(
        targetValue = if (onboardingFinishing || !showOnboarding) 1f else 0f,
        animationSpec = tween(
            durationMillis = OOBE_HOME_FADE_MILLIS,
            delayMillis = OOBE_HOME_FADE_DELAY_MILLIS,
            easing = OobeSinOutEasing,
        ),
        label = "mainEnterAlpha",
    )

    val viewModel: CourseViewModel = courseViewModel()
    val scheduleViewModel: ScheduleViewModel = scheduleViewModel()
    val settingsViewModel: SettingsViewModel = settingsViewModel()
    val shiftViewModel: ShiftViewModel = shiftViewModel()
    val defaultHomepage by settingsViewModel.defaultHomepage.collectAsState()
    val agendaItems by viewModel.agendaItems.collectAsState()

    // 底栏选中 tab 与主 pager 共用同一份可保存状态，进程被回收后能一起恢复。
    val selectedTabState = rememberSaveable(
        saver = Saver(
            save = { it.intValue },
            restore = { mutableIntStateOf(it) },
        )
    ) {
        mutableIntStateOf(if (defaultHomepage == "今日") 0 else 1)
    }

    val state = remember(viewModel, scheduleViewModel, settingsViewModel, shiftViewModel) {
        CourseScheduleAppState().apply {
            this.viewModel = viewModel
            this.scheduleViewModel = scheduleViewModel
            this.settingsViewModel = settingsViewModel
            this.shiftViewModel = shiftViewModel
            attachSelectedTabState(selectedTabState)
        }
    }

    // ── 1. 宿主参数（普通字段，重组期直接覆盖）──
    with(state) {
        this.privacyConsented = privacyConsented
        this.resumeCount = resumeCount
        this.isInFreeformWindow = isInFreeformWindow
        this.onSystemBarsChanged = onSystemBarsChanged
        this.onHolidayDataChanged = onHolidayDataChanged
        this.onPickWallpaperImage = onPickWallpaperImage
        this.onShareSchedule = onShareSchedule
        this.onSaveScheduleImage = onSaveScheduleImage
        this.onReadSharedFileText = onReadSharedFileText
        this.sharedFileIntent = sharedFileIntent
        this.onShareIntentConsumed = onShareIntentConsumed
        this.settingsPane = settingsPane
        this.todayAssistantCard = todayAssistantCard
        this.updateController = updateController
        this.showUpdateSettings = showUpdateSettings
    }

    // ── 2. 组合期上下文 ──
    state.hostNavigation = LocalHostNavigation.current
    val useNativeDetailBackdrop = state.hostNavigation?.ownsDetailBackdropBlur == true &&
            LocalHostOverlays.current != null
    with(state) {
        router = LocalAppRouter.current
        settingsScrollBehavior = rememberSharedScrollBehavior()
        todayScrollBehavior = rememberSharedScrollBehavior()
        scheduleScrollBehavior = rememberSharedScrollBehavior()

        isDark = isAppDarkTheme()
        // 状态栏跟页面深浅，导航栏图标跟应用设置（独立偏好，与全局主题开关隔离）
        persistedScheduleThemeMode = rememberScheduleThemeMode()
        appSettingDark = rememberAppSettingDark()

        windowInfo = LocalWindowInfo.current
        val density = LocalDensity.current
        densityProvider = density
        switchLayerLayoutDirection = LocalLayoutDirection.current
        morphLayerLayoutDirection = LocalLayoutDirection.current
        isTablet = isTabletWidth()
        screenWPx = with(density) { screenWidthDp().dp.toPx() }
        screenHPx = with(density) { screenHeightDp().dp.toPx() }
        latestScreenWPx = screenWPx
        latestScreenHPx = screenHPx
        screenCornerRadius = rememberScreenCornerRadiiPx()
        hapticFeedback = LocalHapticFeedback.current
        coroutineScope = rememberCoroutineScope()

        // ── 3. 采样层：壁纸与页内容分层录制 ──
        // 壁纸独占一层（屏幕坐标、切页静止）；页层只录本页内容，避免采到 chrome 形成循环。
        wallpaperBackdrop = rememberLayerBackdrop()
        todayContentBackdrop = rememberLayerBackdrop()
        scheduleContentBackdrop = rememberLayerBackdrop()
        shiftContentBackdrop = rememberLayerBackdrop()
        settingsContentBackdrop = rememberLayerBackdrop()
        courseManageContentBackdrop = rememberLayerBackdrop()
        switchScheduleContentBackdrop = rememberLayerBackdrop()
        val pageLayers = rememberCombinedBackdrop(
            wallpaperBackdrop,
            todayContentBackdrop,
            scheduleContentBackdrop,
            shiftContentBackdrop,
            settingsContentBackdrop,
            courseManageContentBackdrop,
            switchScheduleContentBackdrop,
        )
        mainContentBackdrop = remember(state, pageLayers) {
            MainTabBackdrop(pageLayers) { mainTabPosition }
        }
        // 「回到今日」按钮单独一层再进组合层（一层只能有一个录制点）。
        backToNowSampleBackdrop = rememberLayerBackdrop()
        // 宿主自绘底栏时 Compose 不画，摘掉底栏采样层以免空采样。
        if (LocalNativeBottomBarHost.current?.ownsBottomBar == true) {
            overlayGlassBackdrop = rememberCombinedBackdrop(
                mainContentBackdrop, backToNowSampleBackdrop
            )
        } else {
            bottomBarSampleBackdrop = rememberLayerBackdrop()
            overlayGlassBackdrop = rememberCombinedBackdrop(
                mainContentBackdrop, bottomBarSampleBackdrop, backToNowSampleBackdrop
            )
        }
        // 整屏采样层：挂在 Scaffold 外壳上，录下顶栏 + 页内容 + 底栏的合成画面。
        // 给需要采到顶栏的弹窗用；只在对应弹窗期间挂载录制，平时不产生全屏 blit。
        fullScreenBackdrop = rememberLayerBackdrop()
        // 展开浮层自录一层（压暗 + 大卡），供盖在浮层上的弹窗叠加采样。
        expandOverlayBackdrop = rememberLayerBackdrop()

        // ── 4. 数据订阅 ──
        // 这些 collect 必须留在根组合：子组合读 state 的普通字段，靠这里的重组带新值。
        totalWeeks = viewModel.totalWeeks.collectAsState().value
        currentWeek = viewModel.currentWeek.collectAsState().value
        weeksWithContent = viewModel.weeksWithContent.collectAsState().value
        classStartTime = viewModel.classStartTime.collectAsState().value
        morningSections = settingsViewModel.morningSections.collectAsState().value
        afternoonSections = settingsViewModel.afternoonSections.collectAsState().value
        eveningSections = settingsViewModel.eveningSections.collectAsState().value
        configuredSectionTimes = settingsViewModel.sectionTimes.collectAsState().value
        holidayDataRevision = HolidayManager.dataRevision.collectAsState().value
        smartWeekend = settingsViewModel.smartWeekend.collectAsState().value
        dataVersion = viewModel.dataVersion.collectAsState().value
        isShiftMode = shiftViewModel.isShiftMode.collectAsState().value

        teachingWeekRules = viewModel.teachingWeekReorganizations.collectAsState().value

        // 首帧同步装好壁纸 + 卡片参数：首帧就是用户设定，不等下一帧、不做过渡
        ensureInitialCombination()

        // 跟手高光：动画帧只写 glowAlpha，消费方在 draw 阶段读；用 animateFloatAsState().value 会让外壳逐帧重组。
        val glowProgress = remember { Animatable(if (glowShowing) 1f else 0f) }
        LaunchedEffect(glowShowing) {
            glowProgress.animateTo(
                targetValue = if (glowShowing) 1f else 0f,
                animationSpec = tween(150),
            ) { glowAlpha = value }
        }

        // 长按课程菜单整页轻模糊，空白格菜单不糊
        LaunchedEffect(shortcutMenuVisible, shortcutMenuCourse) {
            val blur = shortcutMenuVisible && shortcutMenuCourse != null
            shortcutMenuBlurRadius.animateTo(
                targetValue = if (blur) 16f else 0f,
                animationSpec = tween(if (blur) 280 else 250),
            )
        }

        // ── 5. 副作用：云同步与生命周期刷新 ──
        LaunchedEffect(privacyConsented) {
            if (!privacyConsented) return@LaunchedEffect
            val syncManager = SyncManager.getInstance()
            val repository = CourseRepository()
            val webDavManager = WebDavManager { onHolidayDataChanged() }
            syncManager.start(repository, webDavManager)
            // 备份/恢复后刷新 ViewModel 内存缓存
            syncManager.onSyncCompleted = {
                viewModel.refreshEssentialData()
                viewModel.reloadCourses()
                settingsViewModel.refreshSettings()
            }
        }

        LaunchedEffect(resumeCount) {
            // 作息按日期自动切换：跨过生效日期补一次提醒重排，只比对 prefs key，冷启动也跑
            withContext(ioDispatcher) {
                CourseRepository().syncRoutineAfterDateChange()
            }
            if (resumeCount > 1) {
                withContext(ioDispatcher) {
                    settingsViewModel.refreshSettings()
                    scheduleViewModel.refreshScheduleList()
                }
                viewModel.reloadCourses()
            }
        }

        // 节假日/调休不触发课程 reload：resume 时比对版本号，变化才 bump dataVersion
        val seenHolidayVersion = remember { mutableLongStateOf(HolidayManager.getVersion()) }
        LaunchedEffect(resumeCount, holidayDataRevision) {
            val version = HolidayManager.getVersion()
            if (version != seenHolidayVersion.longValue) {
                seenHolidayVersion.longValue = version
                // 切课表时数据重载会自行 bump；提前 bump 会让界面以旧 courses 多重组一次
                if (!showSwitchSchedule) viewModel.bumpDataVersion()
            }
        }

        // ── 6. 副作用：主题、系统栏与尺寸 ──
        val campusActive = campusPull.phase != CampusPhase.Home
        val statusDark = when {
            !campusActive -> effectiveIsDark
            else -> appSettingDark
        }
        val navDark = appSettingDark
        LaunchedEffect(statusDark, navDark, showOnboarding) {
            // 引导层锁浅色主题，系统栏图标也锁深色，否则白底栏上会浮出白图标。
            if (showOnboarding) {
                onSystemBarsChanged(false, false)
            } else {
                onSystemBarsChanged(statusDark, navDark)
            }
        }

        // 尺寸变化（含自由窗口）：把当前变换从旧屏重映射到新屏
        LaunchedEffect(screenWPx, screenHPx) {
            val [prevW, prevH] = wallpaperScreenRef
            if (prevW == screenWPx && prevH == screenHPx) return@LaunchedEffect
            val bitmap = wallpaperBitmap
            if (bitmap != null && prevW > 0f && prevH > 0f) {
                val [newOffset, newScale] = remapWallpaperForScreen(
                    wallpaperOffset, wallpaperScale, bitmap, prevW, prevH, screenWPx, screenHPx
                )
                wallpaperOffset = newOffset
                wallpaperScale = newScale
                updateCurrentCombination { it.copy(offset = newOffset, scale = newScale) }
                WallpaperStore.saveTransform(newOffset, newScale)
            }
            wallpaperScreenRef = screenWPx to screenHPx
        }

        // 开洞编辑：主内容与封面快照同帧启动，否则两层缩放错开
        LaunchedEffect(isWindowCutoutActive) {
            if (!isWindowCutoutActive) {
                cutoutMainScale.animateTo(1f, tween(400, easing = CustomizePageEasing))
                return@LaunchedEffect
            }
            val combination = combinations.getOrNull(currentCombinationIndex)
            if (combination != null) {
                // combinations 在加载/旋转时已换算到当前屏坐标系
                wallpaperBitmap = combination.bitmap
                wallpaperOffset = combination.offset
                wallpaperScale = combination.scale
                wallpaperScreenRef = latestScreenWPx to latestScreenHPx
            }
            cutoutMainScale.snapTo(0.65f)
            launch {
                cutoutMainScale.animateTo(0.75f, tween(400, easing = CustomizePageEasing))
            }
            if (customizeSnapshot == null) return@LaunchedEffect
            launch {
                customizeCoverScale.animateTo(
                    0.75f, tween(CUSTOMIZE_COVER_SCALE_MILLIS, easing = CustomizePageEasing)
                )
            }
            launch {
                delay(CUSTOMIZE_COVER_SCALE_MILLIS.toLong().milliseconds)
                customizeCoverAlpha.animateTo(
                    0f, tween(CUSTOMIZE_COVER_FADE_MILLIS, easing = FastOutSlowInEasing)
                )
                customizeCoverActive = false
            }
        }

        // ── 7. 副作用：排班模式 ──
        // 设置页只投递请求，重排在常驻底座执行；用 snapshotFlow 而非 key，避免 pending 变化重组外壳。
        LaunchedEffect(Unit) {
            snapshotFlow { ShiftModeRequest.pending }.collect { pending ->
                val target = pending ?: return@collect
                // 先消费再执行，避免重放
                ShiftModeRequest.consume()
                FeatureLog.shift(if (target) "enter_loading" else "exit_loading")
                showShiftLoading = true
                isExitingShift = !target
            }
        }

        // ── 8. 副作用：主 tab、周页与今日页位置 ──
        // 侧栏伸缩后强制续录并重采样顶栏，避免采样停留在旧帧直到切页
        LaunchedEffect(TabletNavSideState.expanded, navBarStyle) {
            if (navBarStyle != "rail") return@LaunchedEffect
            railForceRecordFrames[0] = 12
            delay(360.milliseconds)
            railBlurResampleEpoch.intValue++
        }

        // 纵向 pager 与自绘平移共用状态源；pageCount 须首帧前写入，否则首次点底栏被夹到 0。
        val tabInitial = remember(state) { selectedTab.coerceIn(0, mainPagerPageCount - 1) }
        val switchTabState = rememberPageSwitchState(tabInitial)
        val verticalTabPager = rememberPagerState(
            initialPage = tabInitial,
            pageCount = { mainPagerPageCount },
        )
        mainTabSwitchState = switchTabState
        verticalMainPagerState = verticalTabPager
        switchTabState.pageCount = mainPagerPageCount
        mainTabPosition = remember(useVerticalMainPager, switchTabState, verticalTabPager) {
            if (useVerticalMainPager) PagerMainTabPosition(verticalTabPager)
            else SwitchMainTabPosition(switchTabState)
        }
        // 容器形态切换后按当前 tab 对齐位置。
        LaunchedEffect(mainTabPosition) {
            mainTabPosition.snapTo(selectedTab.coerceIn(0, mainPagerPageCount - 1))
        }

        LaunchedEffect(mainPagerPageCount) {
            if (shiftModeInitialized && isShiftMode) return@LaunchedEffect
            val lastIndex = (mainPagerPageCount - 1).coerceAtLeast(0)
            // 页数收敛同时检查选中 tab 与当前位置，任一越界即回收
            if (selectedTab > lastIndex || mainTabPosition.currentPage > lastIndex) {
                selectedTab = lastIndex
                mainTabPosition.snapTo(lastIndex)
            }
        }

        // 侧栏点选主 tab（从二级页无转场回来时）
        LaunchedEffect(TabletNavSideState.pendingMainTab) {
            val pending = TabletNavSideState.pendingMainTab
            if (pending !in 0..4 || !shiftModeInitialized) return@LaunchedEffect
            if (pending == 2 && navBarStyle != "rail") {
                // 手机/排班的设置是二级页：深链压栈，不碰 pager
                router.navigate(AppRoute.Settings)
            } else {
                // 手机端按实际页数收敛（普通 2 页、排班 1 页）
                val target = pending.coerceAtMost(mainPagerPageCount - 1)
                selectedTab = target
                mainTabPosition.snapTo(target)
            }
            TabletNavSideState.pendingMainTab = -1
        }

        LaunchedEffect(isShiftMode) {
            if (shiftModeInitialized) {
                selectedTab = if (isShiftMode) 0 else if (defaultHomepage == "今日") 0 else 1
                mainTabPosition.snapTo(selectedTab)
            }
            shiftModeInitialized = true
        }

        // ── 9. 副作用：周页与今日页自动落位 ──
        // 自动跳周的基准页：规则变了重算默认值，但不拉回用户手动浏览的页
        autoAdvancePage = remember(
            currentWeek,
            totalWeeks,
            currentDayOfWeek,
            smartWeekend,
            dataVersion,
            teachingWeekRules,
            agendaItems,
        ) {
            if (settingsViewModel.shouldAdvanceToNextWeek(currentDayOfWeek, currentWeek, agendaItems)) {
                (basePage + 1).coerceIn(0, (totalWeeks - 1).coerceAtLeast(0))
            } else basePage
        }

        // 周页、今日页各自持有位置状态；pageCount 首帧前写入
        weekPageState = rememberPageSwitchState(autoAdvancePage).also { it.pageCount = totalWeeks }
        // 次日提醒时间之后打开应用时，今日页默认落在明天，无需从今天翻页
        val todayInitialPage = remember {
            val reminderMinutes =
                settingsViewModel.nextDayReminderHour.value * 60 +
                    settingsViewModel.nextDayReminderMinute.value
            val nowMinutes = nowLocalTime().let { it.hour * 60 + it.minute }
            val earlyShow = settingsViewModel.nextDayReminder.value &&
                reminderMinutes > 0 && nowMinutes >= reminderMinutes
            todayMaxDateOffset + if (earlyShow) 1 else 0
        }
        todayPageState = rememberPageSwitchState(todayInitialPage)
            .also { it.pageCount = todayMaxDateOffset * 2 }

        // 上一次的「周/自动页」只给下面的 effect 用：普通字段，写它不触发重组
        val lastAuto = remember { intArrayOf(currentWeek, autoAdvancePage) }
        LaunchedEffect(currentWeek, totalWeeks, autoAdvancePage) {
            val weekChanged = currentWeek != lastAuto[0]
            val onAutoPage = weekPageState.currentPage == lastAuto[1]
            if ((weekChanged || onAutoPage) && weekPageState.currentPage != autoAdvancePage) {
                weekPageState.snapTo(autoAdvancePage)
            }
            lastAuto[0] = currentWeek
            lastAuto[1] = autoAdvancePage
        }

        // 今日页首帧前定好选中那天：remember 保证只写一次，也不订阅（订阅会让每次点日期重组外壳）
        remember { if (todaySelectedDayOfWeek == 0) todaySelectedDayOfWeek = currentDayOfWeek }

        // 翻过中点时清理内层翻页，避免首页外壳为这一项副作用重新组合。
        LaunchedEffect(mainTabPosition, todayPageState, weekPageState) {
            snapshotFlow { mainTabPosition.currentPage }.collect {
                todayPageState.cancel()
                val visual = todayPageState.currentPage + todayPageState.offsetFraction
                val target = visual.roundToInt()
                if (abs(visual - target) > 0.001f) todayPageState.snapTo(target)
                weekPageState.cancel()
            }
        }

        // 跳周落页后撤掉标题覆盖。
        LaunchedEffect(weekPageState.currentPage, pendingViewingWeek) {
            if (pendingViewingWeek >= 1 && weekPageState.currentPage + 1 == pendingViewingWeek) {
                pendingViewingWeek = 0
            }
        }

        // 课程增删/调课都会 bump dataVersion，不必再单独按 courses 引用失效
        dayRange = remember(
            currentViewingWeek,
            smartWeekend,
            dataVersion,
            configuredSectionTimes,
            morningSections,
            afternoonSections,
            eveningSections,
            agendaItems,
        ) {
            (1..5).toList() + settingsViewModel.getWeekendDaysForWeek(currentViewingWeek, agendaItems)
                .filter { it in 6..7 }
        }
        weekDates = remember(currentViewingWeek, classStartTime, teachingWeekRules) {
            try {
                TeachingWeekReorganization.datesForTeachingWeek(
                    LocalDate.parse(classStartTime.replace("/", "-")),
                    currentViewingWeek,
                    teachingWeekRules,
                )
            } catch (_: Exception) {
                emptyList()
            }
        }

        // morph 逐帧复用、跨组合存活的图层
        retainedMorphLayer = rememberGraphicsLayer()
        screenGraphicsLayer = rememberGraphicsLayer()
        settingsButtonLayer = rememberGraphicsLayer()
        // 卡片转位图的临时小图层，避免整屏回读（12MB）
        retainedSwitchCardScratchLayer = rememberGraphicsLayer()
        scheduleScrollState = rememberScrollState()
        todayListState = rememberLazyListState()

        // 位图不跨进程，卡片快照需从文件读回
        LaunchedEffect(Unit) {
            if (retainedSwitchCardBitmap == null) {
                retainedSwitchCardBitmap = SwitchCardSnapshotStore.load()
            }
        }

        // ── 10. 副作用：内容区手势与宿主 chrome ──
        latestMainTabSelected = onMainTabSelected
        // 内容区手势会取消未完成的主 tab 平移并吸回当前页；连接对象固定，重建会打断手势判定。
        val cancelMainTabAnim: () -> Unit = {
            if (mainTabPosition.isAnimating || abs(mainTabPosition.offsetFraction) > 0.001f) {
                val target = mainTabPosition.currentPage
                    .coerceIn(0, (mainTabPosition.pageCount - 1).coerceAtLeast(0))
                coroutineScope.launch {
                    mainTabPosition.cancel()
                    mainTabPosition.snapTo(target)
                    // 底栏与当前页对齐，避免 tab 还停在未完成的目标页
                    if (selectedTab != target) selectedTab = target
                }
            }
        }
        mainContentNestedScroll = remember(mainTabPosition) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    // 横、纵两个方向的手势都取消未完成的切页动画
                    if (source == NestedScrollSource.UserInput &&
                        (abs(available.x) > 1f || abs(available.y) > 1f)
                    ) {
                        cancelMainTabAnim()
                    }
                    return Offset.Zero
                }
            }
        }

        // 宿主按钮回调引用固定：iOS 按引用比对，重组时新建会打断其状态
        val hostSwitchSchedule: () -> Unit = remember(state) { { openScheduleLibrary() } }
        val hostJumpWeek: () -> Unit = remember(state) { { viewModel.showJumpWeekDialog() } }
        val hostCourseManage: () -> Unit = remember(state, router) {
            { router.navigate(AppRoute.CourseManage) }
        }
        val hostEnterCustomize: () -> Unit = remember(state) { { enterCustomizePage() } }
        val hostJumpToDate: () -> Unit = remember(state) { { todayJumpToDateTrigger++ } }

        DisposableEffect(hostNavigation) {
            val host = hostNavigation
            val onTab: (Int) -> Unit = { index ->
                // 底栏最后一格是设置入口（不是 pager 页）：页号越界即设置，普通 2 页、排班 1 页均由此处理
                if (index >= mainPagerPageCount) router.navigate(AppRoute.Settings)
                else latestMainTabSelected(index)
            }
            host?.onTabSelected = onTab
            onDispose {
                host?.let {
                    if (it.onTabSelected === onTab) it.onTabSelected = null
                    it.scheduleLibraryActive = false
                    it.scheduleLibraryTransitionActive = false
                    it.onOpenSwitchSchedule = null
                    it.onJumpWeek = null
                    it.onCourseManage = null
                    it.onEnterCustomize = null
                    it.onJumpToDate = null
                    it.keepsNativeHeaderDuringCutout = false
                    it.updateDetailBackgroundBlur(0f)
                }
            }
        }

        hostNavigation?.let { host ->
            val hostTab = selectedTab
            SideEffect {
                host.selectedTab = hostTab
                host.tabCount = if (isShiftMode) 2 else 3
                host.shiftMode = isShiftMode
                // 宿主能一起模糊底栏时保留其占位，避免展开期间底部留白归零、课表跳动。
                host.showsNativeTabBar = nativeBottomBar && !showOnboarding && !campusActive &&
                        (useNativeDetailBackdrop || expandedCardRequest == null)
                host.isTabletLayout = isTablet
                host.isDark = statusDark
                // Swift 侧读这些值自行施加同一套开洞变换
                host.cutoutScale = cutoutMainScale.value
                host.cutoutCenterYRatio = cutoutCenterYRatio
                host.cutoutCenterXRatio = cutoutCenterXRatio

                host.scheduleLibraryActive =
                    nativeBottomBar && !isTablet && showSwitchSchedule && !switchExiting
                host.scheduleLibraryTransitionActive = switchPreparingLayer || switchAnimRunning ||
                        switchPendingReverse || (showSwitchSchedule && switchExiting)
                host.showsNativeHeader = nativeBottomBar && !isTablet && !isWindowCutoutActive &&
                        !showCustomizePage && (!showSwitchSchedule || switchExiting) &&
                        !showOnboarding && !campusActive
                // 外观页不清空原生顶栏：宿主按 cutoutScale 施加同一变换，右上角菜单同步移动缩小
                host.keepsNativeHeaderDuringCutout = nativeBottomBar && !isTablet &&
                        (showCustomizePage || isWindowCutoutActive)

                host.onOpenSwitchSchedule = hostSwitchSchedule
                host.onJumpWeek = hostJumpWeek
                host.onCourseManage = hostCourseManage
                host.onEnterCustomize = hostEnterCustomize
                host.onJumpToDate = hostJumpToDate
            }
        }

        // 宿主底栏绘制在 Compose 之外，无法覆盖，只能整条收起
        val nativeBottomBarHost = LocalNativeBottomBarHost.current
        val bottomBarSuppressed = campusActive || showCustomizePage || showSwitchSchedule ||
                isWindowCutoutActive || expandedCardRequest != null
        SideEffect { nativeBottomBarHost?.suppressed = bottomBarSuppressed }
        val nativeTopBarHost = LocalNativeTopBarHost.current
        if (campusActive && nativeTopBarHost != null) {
            DisposableEffect(nativeTopBarHost) {
                val previous = nativeTopBarHost.suppressed
                nativeTopBarHost.suppressed = true
                onDispose { nativeTopBarHost.suppressed = previous }
            }
        }

        // 原生 chrome 纵向位移回调引用固定，避免每帧新建让宿主比对失败
        pushCutoutChromeOffset = remember(hostNavigation) {
            { offsetY: Double -> hostNavigation?.onCutoutChromeOffsetY?.invoke(offsetY) }
        }
    }

    // ── 11. 界面 ──
    with(state) {
        // 开洞编辑器要露出下层真实主内容，外壳垫不透明深底
        val shellBackground = if (showCustomizePage) Color(0xFF1A1A1A) else NexioTheme.colorScheme.surface
        val enterClipShape = remember(screenCornerRadius, densityProvider) {
            if (screenCornerRadius.maxRadius > 0f) screenCornerRadius.toShape(densityProvider) else null
        }
        val activeEnterShape = if (mainEnterClipActive) enterClipShape else null
        val mascot = remember { MascotStage() }
        mascot.onboarding = showOnboarding
        Box(modifier = Modifier.fillMaxSize()
            .onGloballyPositioned { mascot.origin = it.positionInRoot() }
            .background(shellBackground, activeEnterShape ?: RectangleShape)) {
            // 材质档位进 remember key：切档当场重算，否则卡片模糊/折射需重启才生效
            val materialLevel = AppMaterialSettings.level
            val materialNone = materialLevel == AppMaterialSettings.NONE
            val displayAppearance = remember(
                showCustomizePage,
                isWindowCutoutActive,
                originalCombination,
                combinations,
                currentCombinationIndex,
                materialLevel,
            ) {
                // 开洞前显示已应用外观，避免快照过渡期闪编辑值
                val base = if (showCustomizePage && !isWindowCutoutActive) {
                    originalCombination?.let { AppearanceConfig.fromCombination(it) }
                        ?: currentAppearance()
                } else {
                    currentAppearance()
                }
                // 无材质档：强制关模糊/折射（设置项锁死、存档保留原值）；卡片仍采壁纸，着色照常生效
                if (materialNone) {
                    base.copy(cardBlurRadius = 0f, cardRefraction = CardRefractionLevel.OFF)
                } else {
                    base
                }
            }

            // 液态玻璃重录指纹：结构量变化才 markNeedsRecord；List 需 remember 稳定实例，
            // 颜色先读入局部变量，避免 equals 强制重录。
            val dynamicColor = NexioTheme.isDynamicColor
            val scheme = NexioTheme.colorScheme
            val themeBackdropKey = remember(
                dynamicColor,
                scheme.background,
                scheme.primary,
                scheme.secondaryContainer,
                scheme.tertiaryContainer,
            ) {
                listOf(
                    dynamicColor,
                    scheme.background,
                    scheme.primary,
                    scheme.secondaryContainer,
                    scheme.tertiaryContainer,
                )
            }
            // 手机横移的落页补录交给各采样层在绘制时处理，避免变更两张主页的结构键。
            val recordedTab = if (useVerticalMainPager || isShiftMode) {
                mainTabPosition.currentPage
            } else {
                null
            }
            val liquidGlassRecordKey = remember(
                recordedTab,
                isShiftMode,
                showCustomizePage,
                showSwitchSchedule,
                isWindowCutoutActive,
                shortcutMenuVisible,
                isDraggingCard,
                floatingCardVisible,
                dataVersion,
                agendaItems,
                currentWeek,
                totalWeeks,
                currentCombinationIndex,
                effectiveIsDark,
                wallpaperBitmap,
                TabletNavSideState.expanded,
                themeBackdropKey,
                // 编辑期这些值进 key，让各层独立补录一帧，无需 mustRecord 恒 true
                displayAppearance,
                wallpaperOffset,
                wallpaperScale,
            ) {
                listOf(
                    recordedTab, isShiftMode, showCustomizePage,
                    showSwitchSchedule, isWindowCutoutActive, shortcutMenuVisible, isDraggingCard,
                    floatingCardVisible, dataVersion, agendaItems, currentWeek, totalWeeks,
                    currentCombinationIndex, effectiveIsDark, wallpaperBitmap,
                    TabletNavSideState.expanded,
                    themeBackdropKey,
                    displayAppearance, wallpaperOffset, wallpaperScale,
                )
            }

            // 动画量用 lambda 直读；rememberUpdatedState 只包状态本身，写 .value 会在组合期读并逐帧重组
            val latestShowCustomize by rememberUpdatedState(showCustomizePage)
            val latestIsCustomizeExiting by rememberUpdatedState(isCustomizeExiting)

            // 采样层重录谓词：闭包自带比较状态，只能建一份
            val pageMustRecord: () -> Boolean = remember(
                scheduleScrollState,
                todayListScrollInProgress,
                weekPageState,
                todayPageState,
            ) {
                // 侧栏进度只在 draw 阶段读，不进组合
                val navSampling = TabletNavSamplingTracker()
                var lastBlurEpoch = -1
                // 今日页只在落定后补录：用 settledPage 而非 currentPage；
                // 初值 -1 不能在 remember 里读，否则订阅并导致每翻一页外壳重组。
                var lastTodayPage = -1
                var lastWeekPage = -1
                {
                    val epoch = railBlurResampleEpoch.intValue
                    val epochBumped = epoch != lastBlurEpoch
                    lastBlurEpoch = epoch
                    val forceRail = railForceRecordFrames[0] > 0
                    if (forceRail) railForceRecordFrames[0] = railForceRecordFrames[0] - 1
                    val todayPage = todayPageState.settledPage
                    val todayPageChanged = todayPage != lastTodayPage
                    if (todayPageChanged) lastTodayPage = todayPage
                    val weekPage = weekPageState.settledPage
                    val weekPageChanged = weekPage != lastWeekPage
                    if (weekPageChanged) lastWeekPage = weekPage

                    scheduleScrollState.isScrollInProgress ||
                            todayListScrollInProgress.value ||
                            todayPageChanged ||
                            weekPageChanged ||
                            navSampling.moved() ||
                            forceRail ||
                            epochBumped ||
                            // 回弹是内容图层的平移：滚动状态不动，不读边缘位移整页采样会停在回弹前那一帧
                            (todayScrollBehavior?.edge?.overScrollPx ?: 0f) != 0f ||
                            (scheduleScrollBehavior?.edge?.overScrollPx ?: 0f) != 0f ||
                            (latestShowCustomize && latestIsCustomizeExiting) ||
                            shortcutMenuBlurRadius.value > 0.01f ||
                            // 非静止端点视为动画进行中
                            (cutoutMainScale.value != 1f && cutoutMainScale.value != 0.75f) ||
                            sheetOffsetY.value != 0f ||
                            customizeExitScale.value != 1f ||
                            customizeCoverScale.value != 1f ||
                            customizeCoverAlpha.value != 1f
                    // 浮卡画在录制层之上、不进 backdrop，显隐由 recordKey 在起收手各补一帧
                }
            }

            // 柔光样式与静态壁纸采样源各只建一份：网格与浮层共用，避免参数漂移和双倍显存
            val scheduleGlassStyle = rememberScheduleGlassStyle(displayAppearance)
            val scheduleGlassSurface = rememberScheduleGlassSurface(
                state = state,
                scheduleGlassStyle = scheduleGlassStyle,
                wallpaperImage = wallpaperBitmap,
                originalWallpaperImage = originalWallpaperBitmap,
                wallpaperBrightness = displayAppearance.wallpaperBrightness,
                enabled = !materialNone,
            )

            if (mainContentReady) {
                val preload = if (!mainContentLoaded) {
                    // alpha 为 0 时平台可能跳过绘制，用非空布局和下一帧放行，不依赖 draw 回调。
                    val placed = remember { CompletableDeferred<Unit>() }
                    LaunchedEffect(placed) {
                        placed.await()
                        withFrameNanos { }
                        mainContentLoaded = true
                    }
                    Modifier.onPlaced {
                        if (it.size.width > 0 && it.size.height > 0) placed.complete(Unit)
                    }
                } else Modifier
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(preload)
                        .then(if (campusPull.showingCampus) Modifier.clearAndSetSemantics {} else Modifier)
                        // 放大阶段还需在固定的屏幕边界裁一次。
                        .then(if (activeEnterShape != null) Modifier.clip(activeEnterShape) else Modifier)
                        .campusHomeMotion(campusPull, screenCornerRadius)
                        .graphicsLayer {
                            // 仅在不透明完成页下面预绘一帧，随后藏到用户点击「开始使用」。
                            alpha = if (mainContentLoaded) mainEnterAlpha * campusPull.homeAlpha else 1f
                            scaleX = mainEnterScale
                            scaleY = mainEnterScale
                            // 弹簧缩到 1 以下时圆角随内容走，直接复用缩放层裁切。
                            if (activeEnterShape != null) {
                                shape = activeEnterShape
                                clip = true
                            }
                        }
                        // 外壳底色随首页一起淡出，底下的实色返回区才不会被盖住。
                        .onPlaced { mascot.home = it }
                        .observeCompanionInput(mascot)
                        .then(if (campusPull.phase != CampusPhase.Home) Modifier.background(shellBackground) else Modifier),
                ) {
                    CompositionLocalProvider(
                        LocalMorphSourceExclusions provides morphSourceExclusions,
                        LocalMascot provides mascot,
                    ) {
                        GlassMeltGroup(modifier = Modifier.fillMaxSize()) {
                            CourseScheduleAppMainContent(
                                state = state,
                                useNativeDetailBackdrop = useNativeDetailBackdrop,
                                displayAppearance = displayAppearance,
                                chromeBackdrop = mainContentBackdrop,
                                scheduleGlassStyle = scheduleGlassStyle,
                                liquidGlassRecordKey = liquidGlassRecordKey,
                                pageMustRecord = pageMustRecord,
                                wallpaperImage = wallpaperBitmap,
                                originalWallpaperImage = originalWallpaperBitmap,
                                softGlassSurface = scheduleGlassSurface,
                            )
                        }
                        // 浮层组与主界面、校园二级层各自独立注册表，互相不会把不可见的节点当成融球邻居。
                        GlassMeltGroup(modifier = Modifier.fillMaxSize()) {
                            CourseScheduleAppOverlayLayers(
                                state = state,
                                useNativeDetailBackdrop = useNativeDetailBackdrop,
                                displayAppearance = displayAppearance,
                                isEntryAnimating = showSwitchSchedule && switchAnimForward && switchAnimRunning,
                                scheduleGlassStyle = scheduleGlassStyle,
                                softGlassSurface = scheduleGlassSurface,
                            )
                        }
                    }
                }
                CompositionLocalProvider(LocalWebHostFactory provides webHostFactory) {
                    CampusHomePreloader()
                    CampusPullLayer(campusPull, viewModel, scheduleFileController)
                    // 返回区上滑手势挂在校园层之外：退场时校园层要重排到课表页后面，
                    // 挂在里面的手势会跟着被拆掉。服务全屏页打开时收起该手势，
                    // 否则它压在最上层，点击全屏页底部也会被误判成返回首页。
                    if (campusPull.showingCampus && campusPull.selectedService == null) {
                        CampusDismissGesture(campusPull)
                    }
                    CampusAutoUpdateHost(viewModel, resumeCount)
                    CalDavAutoImportHost(viewModel, resumeCount)
                }
            }

            // 首启引导盖在最上层，隐私同意在其中完成。
            if (showOnboarding) CompositionLocalProvider(LocalMascot provides mascot) {
                val motion = mascotMotionEnabled()
                OnboardingFlow(
                    onFinish = {
                        showOnboarding = false
                        onboardingFinishing = false
                    },
                    onFinishStart = {
                        // 和退场同一拍打开圆角，不等 LaunchedEffect
                        mainEnterClipActive = true
                        mascot.takeOff(motion)
                        onboardingFinishing = true
                    },
                    onReachedFinishPage = {
                        // 引导直接写仓库，已创建的首页和设置 VM 还持有上一次选择。
                        settingsViewModel.refreshSettings()
                        val target = if (isShiftMode || settingsViewModel.defaultHomepage.value == "今日") 0 else 1
                        selectedTab = target
                        mainContentReady = true
                        if (mainTabPosition.currentPage != target) {
                            coroutineScope.launch { mainTabPosition.snapTo(target) }
                        }
                    },
                    mainContentLoaded = mainContentLoaded,
                )
            }
            if (mascot.flying) MascotFlight(mascot, if (isShiftMode) 1 else selectedTab)
        }

        val hasWallpaper = campusPull.phase != CampusPhase.Campus && pageBehindHasWallpaper
        SideEffect { GlassEnvironment.update(hasWallpaper = hasWallpaper) }
    }
}
