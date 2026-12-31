package com.haooz.chedule.ui.activities.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.toArgb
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
import com.haooz.chedule.ui.mascot.NoticeInbox
import com.haooz.chedule.data.platform.NoticeFetcher
import com.haooz.chedule.ui.mascot.LocalMascot
import com.haooz.chedule.ui.mascot.LocalMascotPage
import com.haooz.chedule.ui.mascot.MascotPage
import com.haooz.chedule.ui.mascot.CompanionTabFade
import com.haooz.chedule.ui.mascot.MascotHome
import com.haooz.chedule.ui.mascot.SpeechGlass
import com.haooz.chedule.ui.mascot.MascotPrefs
import com.haooz.chedule.data.platform.randomUuidV4
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.i18n.ChromeStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.SchedStr
import com.haooz.chedule.ui.activities.classschedule.AppMinuteClock
import com.haooz.chedule.ui.activities.classschedule.LandRippleSpec
import com.haooz.chedule.ui.activities.classschedule.LocalAppMinuteClock
import com.haooz.chedule.ui.activities.classschedule.LocalLandRipple
import com.haooz.chedule.ui.activities.classschedule.MainScheduleScreen
import com.haooz.chedule.ui.activities.classschedule.SchedulePageChrome
import com.haooz.chedule.ui.activities.classschedule.ScheduleViewMode
import com.haooz.chedule.ui.activities.classschedule.millisUntilNextMinute
import com.haooz.chedule.ui.activities.classschedule.nowMinuteOfDay
import com.haooz.chedule.ui.activities.today.TodayCardCornerRadius
import com.haooz.chedule.ui.activities.today.TodayPageChrome
import com.haooz.chedule.ui.activities.today.LocalBriefingVisible
import com.haooz.chedule.ui.activities.today.TodayScreen
import com.haooz.chedule.ui.components.BackToNowFloatingButton
import com.haooz.chedule.ui.components.HorizontalPageSwitch
import com.haooz.chedule.ui.components.LiquidNavigationRail
import com.haooz.chedule.ui.components.LocalChromeStartInset
import com.haooz.chedule.ui.components.LocalPageStartPadding
import com.haooz.chedule.ui.components.PageSwitchState
import com.haooz.chedule.ui.components.PublishNativeBottomBar
import com.haooz.chedule.ui.components.ScheduleBottomBar
import com.haooz.chedule.ui.components.ShareImportDialog
import com.haooz.chedule.ui.components.SoftGlassSurface
import com.haooz.chedule.ui.components.TabletNavSamplingTracker
import com.haooz.chedule.ui.components.TabletNavSideState
import com.haooz.chedule.ui.components.UpdateDialog
import com.haooz.chedule.ui.components.WALLPAPER_BRIGHTNESS_SETTLE_MS
import com.haooz.chedule.ui.components.scheduleBottomBarHeight
import com.haooz.chedule.ui.components.tabletNavExpandSampleTrack
import com.haooz.chedule.ui.components.tabletNavRailStartPadding
import com.haooz.chedule.ui.navigation.AppRoute
import com.haooz.chedule.ui.navigation.LocalAppRouter
import com.haooz.chedule.ui.navigation.LocalMainLayerRedrawSignal
import com.haooz.chedule.ui.screens.CourseExpandRequest
import com.haooz.chedule.ui.screens.ExpandAxisMode
import com.haooz.chedule.ui.screens.ShiftScheduleScreen
import com.haooz.chedule.ui.screens.TabletCourseManagePane
import com.haooz.chedule.ui.screens.TabletSwitchSchedulePane
import com.haooz.chedule.ui.theme.AppNexioTheme
import com.haooz.chedule.ui.theme.rememberAppThemeColors
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.CourseCardSource
import com.haooz.chedule.ui.utils.CourseCardSourceKey
import com.haooz.chedule.ui.utils.FeatureLog
import com.haooz.chedule.ui.utils.LocalCourseCardCaptures
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.chedule.ui.utils.LocalHostNavigation
import com.haooz.chedule.ui.utils.LocalNativeBottomBarHost
import com.haooz.chedule.ui.utils.LocalNativeTopBarHost
import com.haooz.chedule.ui.utils.NativeTopBarGroup
import com.haooz.chedule.ui.utils.NativeTopBarHost
import com.haooz.chedule.ui.utils.NativeTopBarMenuItem
import com.haooz.chedule.ui.utils.NativeTopBarState
import com.haooz.chedule.ui.utils.ScreenCornerRadiiPx
import com.haooz.chedule.ui.utils.TodayViewMode
import com.haooz.chedule.ui.utils.bottomFloatingPadding
import com.haooz.chedule.ui.utils.buildShareScheduleMap
import com.haooz.chedule.ui.utils.captureCourseCards
import com.haooz.chedule.ui.utils.hostVerticalBarEdge
import com.haooz.chedule.ui.utils.selectCourseCardCaptures
import com.haooz.chedule.ui.utils.rememberCourseCardCaptures
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.numberpicker.NumberPicker
import com.haooz.nexioui.overlaydialog.NexioPopupHost
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.overscroll.LocalOverScrollState
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults.CollapsedHeight
import com.haooz.nexioui.window.addScreenCornerRect
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.backdrop.backdrops.LayerBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.colorControls
import com.haooz.softglass.platform.isRenderEffectSupported
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import com.haooz.nexioui.motion.LiveMirroredMorphBackdrop

/** 其余弹窗退场动画最长约 320ms；延迟 420ms 摘采样层，那时屏幕上已无玻璃 */
private const val OVERLAY_GLASS_RELEASE_DELAY_MS = 420L

private fun companionPage(index: Int, shift: Boolean): Int = when {
    shift && index == 0 -> 1
    !shift && index in 0..1 -> index
    else -> -1
}

private const val BACK_TO_NOW_BUD_OUT_DAMPING = 0.75f
private const val BACK_TO_NOW_BUD_OUT_STIFFNESS = 10.8f * 10.8f
private const val BACK_TO_NOW_BUD_BACK_DAMPING = 0.92f
private const val BACK_TO_NOW_BUD_BACK_STIFFNESS = 18f * 18f

/**
 * 主内容层：整屏 Box（模糊/裁切/快照录制）+ Scaffold + 各页内容。
 * 层级自下而上：共享壁纸 → 页面内容（顶栏/菜单在页面内随页平移）→ 底栏 → 侧栏/弹窗宿主。
 */
@Composable
internal fun CourseScheduleAppMainContent(
    state: CourseScheduleAppState,
    useNativeDetailBackdrop: Boolean,
    displayAppearance: AppearanceConfig,
    chromeBackdrop: GlassBackdrop,
    scheduleGlassStyle: SoftGlassStyle,
    /** 采样层重录指纹：结构量变化时强制重录一帧 */
    liquidGlassRecordKey: List<Any?>,
    pageMustRecord: () -> Boolean,
    wallpaperImage: ImageBitmap?,
    /** 课表外观页编辑前的壁纸（退出前一直显示这一张） */
    originalWallpaperImage: ImageBitmap?,
    softGlassSurface: SoftGlassSurface?,
) {
    with(state) {
        val density = densityProvider
        val mainUiStyle by settingsViewModel.mainUiStyle.collectAsState()
        val immersiveUi = mainUiStyle == "沉浸" && navBarStyle != "rail"
        LaunchedEffect(immersiveUi) {
            if (immersiveUi && settingsMorphActive) {
                settingsButtonRect = null
                settingsCardSnapshot = null
            }
        }
        val immersiveRouter = LocalAppRouter.current
        val openSettingsEntry: () -> Unit = {
            if (immersiveUi) immersiveRouter.navigate(AppRoute.Settings) else openSettingsMorph()
        }
        val mainTabSwipe: PageSwitchState? =
            if (useVerticalMainPager || isShiftMode || mainPagerPageCount <= 1) {
                null
            } else {
                mainTabSwitchState
            }
        val onMainTabSwipeEnd: (Int) -> Unit = { target ->
            if (selectedTab != target) selectedTab = target
        }
        // 每张课程卡的真实屏幕位置（course.id -> Rect）
        val courseCardCaptures = rememberCourseCardCaptures()
        val captureViewport = remember(windowInfo.containerSize) {
            val size = windowInfo.containerSize
            Rect(0f, 0f, size.width.toFloat(), size.height.toFloat())
        }
        val expandGeneration = remember { intArrayOf(0) }
        // 网格卡片的实际圆角（与 CourseCard 内的算法一致）
        val cardCornerRadiusDp =
            (displayAppearance.cardCornerRadius * if (isTablet) 1.3f else 1f).dp
        // ── 采样源 ────────────────────────────────────────────────────────────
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

        // 整屏录制包含页间位移；横向切换的两张主页只录各自的局部内容。
        val liquidGlassMustRecord: () -> Boolean = remember(pageMustRecord, mainTabPosition) {
            { pageMustRecord() || mainTabPosition.isAnimating }
        }
        val homeMustRecord = if (mainTabSwipe != null) pageMustRecord else liquidGlassMustRecord

        // 无材质档：玻璃全关，内容层不挂采样层。
        fun pageContentLayer(backdrop: LayerBackdrop): Modifier =
            if (AppMaterialSettings.isNoneTier()) Modifier
            else Modifier.layerBackdrop(backdrop, liquidGlassRecordKey, liquidGlassMustRecord)

        /** 今日页与课表页共用的展开请求：截图、锚点与层序都由调用方按同一份规则算好。 */
        suspend fun expandCourseCards(
            courses: List<Course>,
            anchor: Rect,
            week: Int,
            sourceLayerOrder: List<String>,
            sourceCornerRadius: Dp,
            axisMode: ExpandAxisMode,
            sourceTag: CourseCardSource,
        ) {
            val generation = ++expandGeneration[0]
            // 这一摞里可能混着日程合成的卡：按 id 认回去，详情按日程渲染
            val agendas = courses.mapNotNull { card ->
                viewModel.agendaItems.value.firstOrNull { it.id == card.id }?.let { card.id to it }
            }.toMap()
            val ids = courses.map { it.id }
            val captures = selectCourseCardCaptures(
                courseCardCaptures, ids, anchor, sourceTag, captureViewport,
            )
            val shots = captureCourseCards(captures)
            if (generation != expandGeneration[0]) return
            val sourceAnchors = captures.mapValues { (_, capture) ->
                capture.boundsInRoot(captureViewport) ?: capture.rect
            }.filterValues { it.width > 0f && it.height > 0f }
            addExpandedCardOverlay(CourseExpandRequest(
                courses = courses,
                anchor = anchor,
                viewingWeek = week,
                sourceAnchors = sourceAnchors,
                sourceScope = captures.values.firstOrNull()?.scope,
                sourceCaptures = captures,
                cardShots = shots,
                // 层序照搬源界面：展开就是「刚才看到的那一叠」原样摊开，
                // 不因为点了哪张就把它提到最上面。
                sourceLayerOrder = sourceLayerOrder,
                sourceCornerRadius = sourceCornerRadius,
                axisMode = axisMode,
                cardContentAlignment = displayAppearance.cardContentAlignment,
                agendas = agendas,
            ))
        }

        /** 展开期间要藏起来的源卡：按展开时的页面作用域收口，只藏那一周/那一天那张 */
        val sourceHideKeys = expandedCardOverlays.flatMap { entry ->
            val request = entry.request
            val scope = request.sourceScope ?: return@flatMap emptyList()
            request.sourceAnchors.keys.map { id -> CourseCardSourceKey(scope, id) }
        }.toSet()
        var lateHideKeys by remember { mutableStateOf(emptySet<CourseCardSourceKey>()) }
        LaunchedEffect(sourceHideKeys) {
            if (sourceHideKeys.isEmpty()) {
                lateHideKeys = emptySet()
            } else {
                withFrameNanos { }
                lateHideKeys = sourceHideKeys
            }
        }
        /** 展开：比请求晚一帧 关闭：**必须同帧生效** */
        val hiddenSourceKeys = if (sourceHideKeys.isEmpty()) emptySet() else lateHideKeys.intersect(sourceHideKeys)

        // 长按菜单在宿主模糊层下方，只对主内容单独模糊。
        fun currentBackdropBlurDp(): Float =
            if (shortcutMenuBlurRadius.value > 0.01f) shortcutMenuBlurRadius.value else 0f

        /**
         * 松手后按落点写库并收尾浮层。必须在周页落定后调（[CourseScheduleAppState.awaitWeekLanding]），
         * 否则读到的几何属于上一页；[source] 为 null 表示这一枪已被收掉，只收尾不写库。
         */
        fun commitCourseDrop(source: Course?, week: Int) {
            refreshPendingDropTarget()
            val target = pendingDropTarget
            setPendingDropTarget(null)
            // 分钟级落位自己会吸附浮层，后面的网格分支必须让开
            val minuteHandled =
                scheduleViewMode == ScheduleViewMode.TIMELINE ||
                    (source != null && source.hasValidCustomTime())
            if (scheduleViewMode == ScheduleViewMode.TIMELINE) {
                commitTimelineDragDrop(source, week)
            } else if (source != null && source.hasValidCustomTime()) {
                commitWeekMinuteDrop(source, week)
            }
            // 落页超时（几何仍属于别的页）时落点不可信，宁可吸回原位
            val geometryWeek = gridGeometry?.pageWeek
            val geometryIsCurrent =
                geometryWeek == null || geometryWeek == currentViewingWeek
            if (scheduleViewMode != ScheduleViewMode.TIMELINE &&
                !minuteHandled &&
                source != null && target != null &&
                geometryIsCurrent
            ) {
                // 列→数据坐标：几何用列，写库用数据坐标
                val [targetDay, targetWeek] = dataPositionForColumn(target.first)
                val sectionSpan = source.endSection - source.startSection
                val targetStart = target.second
                val targetEnd = targetStart + sectionSpan
                // 同格按数据坐标判：调课日列里原地拖动不算跨天
                val sameSlot =
                    source.dayOfWeek == targetDay &&
                        week == targetWeek &&
                        source.startSection == targetStart &&
                        source.endSection == targetEnd
                if (!sameSlot) {
                    viewModel.moveCourseForWeek(
                        source.id,
                        week,
                        targetDay,
                        targetStart,
                        targetEnd,
                        targetWeek,
                    )
                    // 单周调课可能拆分/合并出新 id，按目标位重收并隐藏防叠影
                    draggingCourseSlots = viewModel.getCoursesAtSlot(
                        targetWeek,
                        targetDay,
                        targetStart,
                        targetEnd
                    )
                        .filter { it.isActiveInWeek(targetWeek) }
                        .map { it.id to targetWeek }
                        .toSet()
                    snapFloatingCardToTarget(target.first, targetStart, sectionSpan)
                    flashSourceResidue(source, week)
                } else {
                    snapFloatingCardToOrigin()
                }
            } else if (scheduleViewMode != ScheduleViewMode.TIMELINE &&
                source != null && !minuteHandled
            ) {
                // 无落点（网格外/超节次/休课日/落页超时）同样吸回原位，不凭空消失
                snapFloatingCardToOrigin()
            } else if (scheduleViewMode != ScheduleViewMode.TIMELINE) {
                dismissFloatingCard()
            }
        }
        LaunchedEffect(mainTabPosition, weekPageState, todayPageState) {
            snapshotFlow {
                Triple(mainTabPosition.currentPage, weekPageState.currentPage, todayPageState.currentPage)
            }.collect {
                expandGeneration[0]++
                expandedCardRequest = null
            }
        }
        LaunchedEffect(expandedCardRequest == null) {
            // 展开时由浮层 morph 实时背景状态推送（见 onBackdrop）；这里只管
            // 被动关闭（切页、外部置空）时的兜底复位。
            if (expandedCardRequest == null) {
                coroutineScope {
                    launch {
                        managePageBlurRadius.animateTo(
                            0f,
                            animationSpec = tween(180, easing = FastOutSlowInEasing),
                        )
                    }
                    launch {
                        expandBackgroundScale.animateTo(
                            1f,
                            animationSpec = tween(180, easing = FastOutSlowInEasing),
                        )
                    }
                    launch {
                        expandBackgroundDimAlpha.animateTo(
                            0f,
                            animationSpec = tween(180, easing = FastOutSlowInEasing),
                        )
                    }
                }
            }
        }

        // 顶栏/底栏层用独立追踪器：复用主追踪器会双倍扣减 rail 续录帧计数
        val chromeBarNavSampling = remember { TabletNavSamplingTracker() }
        val chromeBarMustRecord = remember(
            scheduleScrollState,
            todayListScrollInProgress,
            weekPageState,
            todayPageState,
            mainTabPosition,
        ) {
            var lastWeekSettled = -1
            var lastTodaySettled = -1
            {
                // 落页瞬间补录一帧（draw 期读 settledPage，不进组合）
                val ws = weekPageState.settledPage
                val ts = todayPageState.settledPage
                val settledChanged = ws != lastWeekSettled || ts != lastTodaySettled
                lastWeekSettled = ws
                lastTodaySettled = ts
                chromeBarNavSampling.moved() ||
                        scheduleScrollState.isScrollInProgress ||
                        todayListScrollInProgress.value ||
                        weekPageState.isAnimating ||
                        todayPageState.isAnimating ||
                        mainTabPosition.isAnimating ||
                        settledChanged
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
                        cutoutMainScale.value != 1f ||
                        customizeExitScale.value != 1f ||
                        sheetOffsetY.value != 0f
            }
        }
        // 设置页和课程展开共用页面级模糊。绘制时读原始半径，宿主接管后只跳过 Compose 这一遍。
        fun pageBlurDp(): Float = maxOf(managePageBlurRadius.value, settingsPageBlurRadius.value)

        LiveMirroredMorphBackdrop(
            shrink = { minOf(settingsBackgroundScale.value, expandBackgroundScale.value) },
            blurRadiusPx = { if (useNativeDetailBackdrop) 0f else pageBlurDp() * density.density },
            backgroundColor = NexioTheme.colorScheme.surface,
            dimAlpha = { maxOf(settingsBackgroundDimAlpha.value, expandBackgroundDimAlpha.value) },
            dimColor = if (appSettingDark) Color(0xFF2C2C2C) else Color.Black,
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (mainLayerNeeded) {
                        Modifier.graphicsLayer {
                            val blurAnim = currentBackdropBlurDp()
                            // Android 12+ 才支持 renderEffect，低版本退化为无模糊
                            renderEffect = if (blurAnim > 0.01f && isRenderEffectSupported()) {
                                // 外层同名 Density 会遮蔽隐式 receiver，不能用 blurAnim * density
                                val blurPx = blurAnim.dp.toPx()
                                BlurEffect(null, blurPx, blurPx, TileMode.Clamp)
                            } else null
                            val exitScale = if (isCustomizeExiting) customizeExitScale.value else 1f
                            val cutoutScale = cutoutMainScale.value
                            // 退出搭配页且开洞激活时只用 cutoutScale；否则叠加退出缩放，避免闪烁
                            val baseScale = if (isCustomizeExiting && isWindowCutoutActive) {
                                cutoutScale
                            } else {
                                exitScale * cutoutScale
                            }
                            // 设置页 morph 的缩放/镜像/整屏模糊由外层 LiveMirroredMorphBackdrop 负责
                            scaleX = baseScale
                            scaleY = baseScale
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
                        if (settingsMorphCoversMain) return@drawWithContent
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
                        hostNavigation?.updateDetailBackgroundBlur(pageBlurDp())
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
            val nativeBarHost = LocalNativeTopBarHost.current
            if (hostNav != null) {
                SideEffect {
                    hostNav.scheduleViewIsTimeline = scheduleViewMode == ScheduleViewMode.TIMELINE
                    hostNav.todayViewIsTimeline = todayViewMode == TodayViewMode.TIMELINE
                    hostNav.onScheduleViewModeChange = { isTimeline ->
                        applyScheduleViewMode(
                            if (isTimeline) ScheduleViewMode.TIMELINE else ScheduleViewMode.WEEK
                        )
                    }
                    hostNav.onTodayViewModeChange = { isTimeline ->
                        applyTodayViewMode(
                            if (isTimeline) TodayViewMode.TIMELINE else TodayViewMode.WEEK
                        )
                    }
                }
            }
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
                    onScheduleViewTimeline = { hostNav?.onScheduleViewModeChange?.invoke(it) },
                    onTodayViewTimeline = { hostNav?.onTodayViewModeChange?.invoke(it) },
                    onCourseManage = { nativeBarRouter.navigate(AppRoute.CourseManage) },
                    onEnterCustomize = enterCustomizePage,
                )
            }
            // 底栏语义发布点同样在 Scaffold 之外：宿主接管时 bottomBar 槽只是空 Box，
            // 写进那个分支等于一次都不发，宿主拿不到状态就整条不画。
            val nativeBottomBarHost = LocalNativeBottomBarHost.current
            if (nativeBottomBarHost?.ownsBottomBar == true && navBarStyle != "rail" &&
                !nativeBottomBar && !immersiveUi
            ) {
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
            val stage = LocalMascot.current
            val inbox = remember(privacyConsented) { NoticeInbox(NoticeFetcher::markSeen) }
            val notice = inbox.dialog
            var updateDialogShowing by remember { mutableStateOf(false) }
            // 今日页「跳转日期」弹窗状态在页内，需上报到这里才会挂底栏采样层
            var todayDatePickerShowing by remember { mutableStateOf(false) }
            val otherGlassWanted = showJumpWeekDialog ||
                showAddDialog ||
                notice != null ||
                sharedFileIntent != null ||
                showDeleteConfirmDialog ||
                showPasteRangeDialog ||
                updateDialogShowing ||
                todayDatePickerShowing ||
                // 展开大卡的玻璃采最上层（含底栏），展开期间要挂底栏采样层。
                expandedCardRequest != null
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
            // 添加课程弹窗采整屏（含顶栏/底栏）：只在它显示期间挂全屏采样层，退场延时内保留。
            var addCourseGlassActive by remember { mutableStateOf(showAddDialog) }
            if (showAddDialog && !addCourseGlassActive) addCourseGlassActive = true
            LaunchedEffect(showAddDialog) {
                if (showAddDialog) return@LaunchedEffect
                delay(OVERLAY_GLASS_RELEASE_DELAY_MS.milliseconds)
                addCourseGlassActive = false
            }
            val scaffoldContent = @Composable {
                Scaffold(
                    modifier = Modifier
                        .consumeWindowInsets(PaddingValues(top = nativeBarInset))
                        .then(
                            if (addCourseGlassActive && !AppMaterialSettings.isNoneTier()) {
                                Modifier.layerBackdrop(
                                    fullScreenBackdrop,
                                    recordKey = liquidGlassRecordKey,
                                    mustRecord = liquidGlassMustRecord,
                                )
                            } else Modifier
                        ),
                    bottomBar = {
                        // 平板导航在叠层；这里不占 Scaffold bottomBar，避免全屏挡住内容滚动。
                        // 沉浸模式整条不渲染，Scaffold 自动不留底部空位。
                        if (navBarStyle != "rail" && !nativeBottomBar && !immersiveUi) {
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
                                        // 设置临时改为从圆钮 morph 进全屏页，不再走路由滑动
                                        onOpenSettings = { openSettingsMorph() },
                                        onSettingsBounds = { settingsButtonRect = it },
                                        pressFrozen = { settingsPressFrozen },
                                        liquidGlassBackdrop = chromeBackdrop,
                                        settingsLayer = settingsButtonLayer,
                                        // 按冻结后、进形变前那一帧才录按钮本体
                                        recordSettingsSnapshot = {
                                            settingsPressFrozen && !settingsMorphActive
                                        },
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
                            // 亮度滑杆靠 ColorFilter 跟手变亮；卡片玻璃走 shader 采样增益实时跟手，这里只防抖壁纸录制层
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
                            // 换/删壁纸后：壁纸层补录几帧（解码与布局可能晚一帧到），
                            // 录完再让顶栏糊层重建采样。否则顶栏会一直画着那份空样本 ——
                            // 表现就是「顶部渐变模糊消失」，重启应用才恢复。
                            val wallpaperForceFrames = remember { intArrayOf(0) }
                            val wallpaperMustRecord: () -> Boolean = remember {
                                {
                                    val f = wallpaperForceFrames[0]
                                    if (f > 0) wallpaperForceFrames[0] = f - 1
                                    f > 0
                                }
                            }
                            LaunchedEffect(wallpaperLayerRecordKey) {
                                wallpaperForceFrames[0] = 12
                                railForceRecordFrames[0] = 12
                                delay(360.milliseconds)
                                railBlurResampleEpoch.intValue++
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
                                                mustRecord = wallpaperMustRecord,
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
                            // 页内内容与顶栏同速，但共享壁纸固定在窗口上，要让糊层自己跟踪横移。
                            val barSampleTrack: () -> Float = remember(mainTabSwipe, showSharedWallpaperLayer) {
                                if (mainTabSwipe == null || !showSharedWallpaperLayer) {
                                    tabletNavExpandSampleTrack
                                } else {
                                    { tabletNavExpandSampleTrack() + mainTabSwipe.visual }
                                }
                            }
                            // 课表页与排班页共用顶栏参数，只有内容/主题/模式不同
                            @Composable
                            fun scheduleChrome(
                                contentBackdrop: LayerBackdrop,
                                forcedDarkTheme: Boolean?,
                                shiftMode: Boolean,
                                onCourseManage: () -> Unit,
                            ) = SchedulePageChrome(
                                viewingWeek = currentViewingWeek,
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
                                blurSampleTrack = barSampleTrack,
                                contentRecordKey = liquidGlassRecordKey,
                                contentMustRecord = if (shiftMode) liquidGlassMustRecord else homeMustRecord,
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
                                                    CompositionLocalProvider(
                                                        LocalForcedDarkTheme provides todayForced,
                                                        LocalBriefingVisible provides remember {
                                                            { selectedTab == 0 || mainTabPosition.isAnimating ||
                                                                (tabletTabTransitionActive && tabletTransitionFrom == 0) }
                                                        },
                                                        LocalCourseCardCaptures provides courseCardCaptures,
                                                    ) {
                                                        val todayPageRouter = LocalAppRouter.current
                                                        TodayScreen(
                                                            viewModel = viewModel,
                                                            settingsViewModel = settingsViewModel,
                                                            mainTabSwipe = mainTabSwipe,
                                                            onMainTabSwipeEnd = onMainTabSwipeEnd,
                                                            immersive = immersiveUi,
                                                            onOpenSettings = openSettingsEntry,
                                                            courseCardCaptures = courseCardCaptures,
                                                            holidayDataTick = resumeCount,
                                                            onCourseExpand = { courses, anchor, week, sourceLayerOrder ->
                                                                coroutineScope.launch {
                                                                    expandCourseCards(
                                                                        courses, anchor, week, sourceLayerOrder,
                                                                        // 今日页时间轴已复用课表页 CourseCard，圆角跟着同一份外观设置
                                                                        // （含平板 ×1.3），形变起点才对得上卡面。
                                                                        sourceCornerRadius =
                                                                            if (todayViewMode == TodayViewMode.TIMELINE) {
                                                                                cardCornerRadiusDp
                                                                            } else {
                                                                                TodayCardCornerRadius
                                                                            },
                                                                        axisMode = if (todayViewMode == TodayViewMode.TIMELINE) {
                                                                            ExpandAxisMode.TIMELINE
                                                                        } else {
                                                                            ExpandAxisMode.SECTION
                                                                        },
                                                                        sourceTag = CourseCardSource.Today,
                                                                    )
                                                                }
                                                            },
                                                            hiddenSourceKeys = hiddenSourceKeys,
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
                                                            appearance = displayAppearance,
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
                                                                onViewModeChange = { mode ->
                                                                    applyTodayViewMode(
                                                                        when (mode) {
                                                                            ScheduleViewMode.WEEK -> TodayViewMode.WEEK
                                                                            ScheduleViewMode.TIMELINE -> TodayViewMode.TIMELINE
                                                                        }
                                                                    )
                                                                },
                                                                titleEndPadding = titleEndPadding,
                                                                blurResampleKey = railBlurResampleEpoch.intValue,
                                                                blurSampleTrack = barSampleTrack,
                                                                contentRecordKey = liquidGlassRecordKey,
                                                                contentMustRecord = homeMustRecord,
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
                                                    CompositionLocalProvider(
                                                        LocalForcedDarkTheme provides scheduleForced,
                                                        LocalCourseCardCaptures provides courseCardCaptures,
                                                    ) {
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
                                                                mainTabSwipe = mainTabSwipe,
                                                                onMainTabSwipeEnd = onMainTabSwipeEnd,
                                                                immersive = immersiveUi,
                                                                onOpenSettings = openSettingsEntry,
                                                                scheduleViewMode = scheduleViewMode,
                                                                onScheduleViewModeChange = { applyScheduleViewMode(it) },
                                                                timelineDragProbe = timelineDragProbe,
                                                                // 顶栏与内容共用同一份越界状态（顶栏材质判据需要）
                                                                overScrollState = mainOverScrollState,
                                                                jumpNeighbor = weekJumpNeighbor,
                                                                draggingCourseSlots = draggingCourseSlots,
                                                                // 落点收尾强调：卡片各自读
                                                                enterEmphasisCourseIds = { animateInCourseIds },
                                                                onCourseExpand = { courses, anchor, week, sourceLayerOrder ->
                                                                    coroutineScope.launch {
                                                                        expandCourseCards(
                                                                            courses, anchor, week, sourceLayerOrder,
                                                                            sourceCornerRadius = cardCornerRadiusDp,
                                                                            axisMode = if (scheduleViewMode == ScheduleViewMode.TIMELINE) {
                                                                                ExpandAxisMode.TIMELINE
                                                                            } else {
                                                                                ExpandAxisMode.SECTION
                                                                            },
                                                                            sourceTag = CourseCardSource.Schedule,
                                                                        )
                                                                    }
                                                                },
                                                                hiddenSourceKeys = hiddenSourceKeys,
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
                                                                    // 时间轴/自定义时间课按实测值定位，节次几何无意义
                                                                    val measuredAnchor = course.hasValidCustomTime() ||
                                                                        scheduleViewMode == ScheduleViewMode.TIMELINE
                                                                    // 浮层照常起：原卡隐藏、浮层顶在原地
                                                                    dragSession++
                                                                    isDraggingCard = true
                                                                    floatingCardVisible = true
                                                                    // 新一轮长按：还没开始拖，高光先关
                                                                    isFloatingCardDragging = false
                                                                    draggingCourseSlots =
                                                                        setOf(course.id to currentWeek)
                                                                    draggedCardCourse = course
                                                                    draggedWeek = currentWeek
                                                                    // 跨午休/晚修课整卡连续绘制，锚点取整课视觉几何（含分界缝与虚拟行高）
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
                                                                    // 由卡片实测 X 反推所在列：数据星期在调课日列对不上列。
                                                                    // 时间轴没有网格几何，改问时间轴的列登记。
                                                                    draggedColumnDay =
                                                                        if (scheduleViewMode == ScheduleViewMode.TIMELINE) {
                                                                            timelineDragProbe.columnAt(
                                                                                weekPageState.currentPage,
                                                                                anchorCenter.x,
                                                                            ) ?: course.dayOfWeek
                                                                        } else {
                                                                            geom?.dayBounds?.entries
                                                                                ?.firstOrNull { [_, b] ->
                                                                                    b.size >= 2 && left >= b[0] && left <= b[1]
                                                                                }?.key ?: course.dayOfWeek
                                                                        }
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
                                                                    // 浮层已被收掉时不再按残留落点写库；高光先淡出，不等结算
                                                                    val source =
                                                                        draggedCardCourse.takeIf { isFloatingCardDragging }
                                                                    isFloatingCardDragging = false
                                                                    stopEdgeAutoPage()
                                                                    val week = draggedWeek
                                                                    val session = dragSession
                                                                    coroutineScope.launch {
                                                                        if (source != null) {
                                                                            // 滑周后松手页面常还在吸附，等它落定再算落点
                                                                            awaitWeekLanding()
                                                                            // 等落页的空档浮层被收掉、又起了新一轮长按：作废
                                                                            if (!floatingCardVisible ||
                                                                                draggedCardCourse?.id != source.id ||
                                                                                dragSession != session
                                                                            ) {
                                                                                return@launch
                                                                            }
                                                                        }
                                                                        commitCourseDrop(source, week)
                                                                    }
                                                                },
                                                                onCourseDragCancel = { _ ->
                                                                    isFloatingCardDragging = false
                                                                    stopEdgeAutoPage()
                                                                    setPendingDropTarget(null)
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
                                                                        // 真拖起来才出遮罩
                                                                        if (floatingCardVisible &&
                                                                            isFloatingCardDragging &&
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
                                                                        isFloatingCardDragging &&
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
                                val petPage = remember { MascotPage() }
                                CompositionLocalProvider(
                                    LocalPageStartPadding provides pageStartModifier,
                                    LocalAppMinuteClock provides appMinuteClock,
                                    LocalMascotPage provides petPage,
                                ) {
                                    // 只接今日和课程表的后代滚动；排班、侧栏其他页和弹层不参与。
                                    val pageModifier = if (!isShiftMode && page in 0..1 && page == selectedTab && !otherGlassActive) {
                                        Modifier.campusPull(state, page)
                                    } else Modifier
                                    Box(petPage.frame.then(pageModifier)) {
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
                    val shouldShowBackToNowFab =
                            isPhoneChrome &&
                            !isShiftMode &&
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
                    // 沿用底栏的间距算法：按钮悬在底栏胶囊上方，底栏间距变了这里要跟着变。
                    // 沉浸模式没有底栏，直接贴安全区。
                    val backToNowBottomPadding = when {
                        nativeBottomBar -> hostNavigation!!.bottomBarInset.toFloat().dp + 8.dp
                        immersiveUi -> bottomFloatingPadding()
                        else -> bottomFloatingPadding() + 56.dp
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        val budAnim = remember { Animatable(0f) }
                        var budPresent by remember { mutableStateOf(false) }
                        LaunchedEffect(shouldShowBackToNowFab) {
                            if (shouldShowBackToNowFab) {
                                budPresent = true
                                budAnim.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = BACK_TO_NOW_BUD_OUT_DAMPING,
                                        stiffness = BACK_TO_NOW_BUD_OUT_STIFFNESS,
                                        visibilityThreshold = 0.002f,
                                    ),
                                )
                            } else if (budPresent) {
                                budAnim.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = BACK_TO_NOW_BUD_BACK_DAMPING,
                                        stiffness = BACK_TO_NOW_BUD_BACK_STIFFNESS,
                                        visibilityThreshold = 0.002f,
                                    ),
                                )
                                budPresent = false
                            }
                        }
                        if (budPresent) {
                            // 采样层只供弹窗等浮层合成采样，动画期间无需逐帧重录：只在起/止稳态各录一次。
                            val recordGate = remember { BackToNowRecordGate() }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    // 原生 chrome 上报的 occupied region 已含安全区
                                    .padding(bottom = backToNowBottomPadding)
                                    .zIndex(20f)
                            ) {
                                Box(
                                    modifier = Modifier.then(
                                        if (AppMaterialSettings.isNoneTier()) {
                                            Modifier
                                        } else {
                                            Modifier.layerBackdrop(
                                                backToNowSampleBackdrop,
                                                recordKey = backToNowLabel,
                                                mustRecord = { recordGate.shouldRecord(budAnim.value) },
                                            )
                                        }
                                    )
                                ) {
                                    BackToNowFloatingButton(
                                        backdrop = chromeBackdrop,
                                        label = backToNowLabel,
                                        budProgress = { budAnim.value },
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
                    val updatePageRouter = LocalAppRouter.current
                    UpdateDialog(
                        updateController = updateController ?: NoopUpdateController,
                        resumeCount = state.resumeCount,
                        liquidGlassBackdrop = overlayGlassBackdrop,
                        onShowChanged = { updateDialogShowing = it },
                        // 「前往更新」跳到更新页，下载与安装都在那边完成。
                        onGoToUpdate = {
                            updatePageRouter.navigate(AppRoute.UpdateSettings)
                        },
                    )
                    var jumpWeekTemp by remember { mutableIntStateOf(1) }
                    val hapticFeedback = LocalHapticFeedback.current
                    LaunchedEffect(showJumpWeekDialog) {
                        if (showJumpWeekDialog) {
                            jumpWeekTemp = currentViewingWeek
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
                    // 节点常驻组合树、仅 show 控显隐，退出动画才能播完；notice 在 Scaffold 之外声明，供采样层先读
                    LaunchedEffect(privacyConsented) {
                        // 未同意隐私政策前不触网
                        if (!privacyConsented) return@LaunchedEffect
                        val n = NoticeFetcher.fetch()
                        if (n != null && NoticeFetcher.shouldShow(n)) {
                            inbox.pending = n
                        }
                    }
                    // 公告到达不打开采样层。只有用户点信封，或已关闭陪伴功能，才展开弹窗。
                    val deliverByPet = MascotPrefs.enabled && stage != null
                    LaunchedEffect(inbox.pending, deliverByPet, stage?.onboarding) {
                        if (inbox.pending != null && !deliverByPet && stage?.onboarding != true) {
                            inbox.presentFallback()
                        }
                    }
                    // 对话只消费顶栏已有的主页采样。无需为了说话开启弹窗录制或录制小奈自身。
                    val speechGlass = if (deliverByPet && AppMaterialSettings.glassEffectsEnabled()) {
                        remember(chromeBackdrop, scheduleGlassStyle) { SpeechGlass(chromeBackdrop, scheduleGlassStyle) }
                    } else null
                    // 设置覆盖的是整个主页。保留同一个演员，跟随主页一起缩放、模糊和揭开。
                    // 退出动画完全结束前不接手势、不投递问候或节日首演。
                    if (deliverByPet && !showCustomizePage && !showSwitchSchedule && !isWindowCutoutActive &&
                        !campusPull.showingCampus) {
                        val target = companionPage(selectedTab, isShiftMode)
                        val from = if (navBarStyle != "rail") target else companionPage(
                            if (tabletTabTransitionActive) tabletTransitionFrom else mainTabPosition.currentPage,
                            isShiftMode,
                        )
                        val owner = if (target >= 0) target else from
                        // 侧栏先写选中页，随后才启动交叉动画。此间仍是旧页的完整首帧。
                        val tabFade = if ((from >= 0) != (target >= 0)) {
                            CompanionTabFade(TabletTabTransitionSpec.SCALE_MIN) {
                                val p = if (tabletTabTransitionActive) tabletTabTransition.floatValue
                                    else if (mainTabPosition.currentPage == selectedTab) 1f else 0f
                                if (target >= 0) p else 1f - p
                            }
                        } else null
                        MascotHome(
                            glass = speechGlass,
                            tab = owner,
                            tabFade = tabFade,
                            pager = if (owner == 0) todayPageState else weekPageState,
                            homePage = if (owner == 0) todayMaxDateOffset else currentWeek - 1,
                            scrolling = scheduleScrollState.isScrollInProgress || todayListScrollInProgress.value,
                            paused = settingsMorphActive || immersiveRouter.hasVisibleOverlay ||
                                otherGlassActive || showMorePopup || showTodayMorePopup ||
                                shortcutMenuVisible || floatingCardVisible,
                            switching = mainTabPosition.isAnimating || tabletTabTransitionActive ||
                                selectedTab != mainTabPosition.currentPage,
                            tabPosition = {
                                if (tabletTabTransitionActive) {
                                    tabletTransitionFrom + (selectedTab - tabletTransitionFrom) * tabletTabTransition.floatValue
                                } else mainTabPosition.currentPage + mainTabPosition.offsetFraction
                            },
                            notice = inbox.pending,
                            onNotice = inbox::open,
                            dataVersion = dataVersion,
                            times = configuredSectionTimes,
                        )
                    }
                    OverlayDialog(
                        title = notice?.title,
                        summary = notice?.content?.ifBlank { null },
                        show = notice != null,
                        liquidGlassBackdrop = overlayGlassBackdrop,
                        onDismissRequest = inbox::dismiss
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (notice != null) {
                                FlatTextButton(
                                    text = CommonStr.done(),
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                        inbox.confirm()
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
                    // 顶栏槽与内容槽共用一个越界实例，玻璃采样层才能跟着回弹重录（材质判据不看它）。
                    LocalOverScrollState provides mainOverScrollState,
                ) {
                    scaffoldContent()
                }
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
    onScheduleViewTimeline: (Boolean) -> Unit,
    onTodayViewTimeline: (Boolean) -> Unit,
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
            NativeTopBarMenuItem("todayViewWeek", SchedStr.viewAsDay()),
            NativeTopBarMenuItem("todayViewTimeline", SchedStr.viewAsTimeline()),
            NativeTopBarMenuItem("courseManage", ChromeStr.courseManage()),
            NativeTopBarMenuItem("customize", ChromeStr.scheduleAppearance()),
        )
    }
    val scheduleMenu = remember(isShiftMode) {
        buildList {
            add(NativeTopBarMenuItem("scheduleViewWeek", SchedStr.viewAsWeek()))
            add(NativeTopBarMenuItem("scheduleViewTimeline", SchedStr.viewAsTimeline()))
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
                "scheduleViewWeek" -> onScheduleViewTimeline(false)
                "scheduleViewTimeline" -> onScheduleViewTimeline(true)
                "todayViewWeek" -> onTodayViewTimeline(false)
                "todayViewTimeline" -> onTodayViewTimeline(true)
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


/** 返回今日采样层录制节流：仅在速度稳态（0 或 1）各录一次，动画过渡中不重录。 */
private class BackToNowRecordGate {
    private var lastSettled = Float.NaN
    fun shouldRecord(bud: Float): Boolean {
        val settled = when {
            bud >= 1f -> 1f
            bud <= 0f -> 0f
            else -> return false
        }
        if (settled == lastSettled) return false
        lastSettled = settled
        return true
    }
}
