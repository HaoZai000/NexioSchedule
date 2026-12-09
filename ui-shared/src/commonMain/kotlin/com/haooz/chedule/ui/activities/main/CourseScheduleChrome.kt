package com.haooz.chedule.ui.activities.main

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.haooz.chedule.ui.glass.ScheduleSoftGlassStyle
import com.haooz.chedule.i18n.ChromeStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.L10n
import com.haooz.chedule.i18n.SchedStr
import com.haooz.chedule.ui.activities.classschedule.ScheduleViewMode
import com.haooz.nexioui.dropdown.MorphDropdownMenu
import com.haooz.nexioui.dropdown.MorphDropdownMenuItem
import com.haooz.nexioui.dropdown.MorphDropdownShadowPadding
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.chedule.ui.components.PageSwitchState
import com.haooz.chedule.ui.components.topBarPageDrag
import com.haooz.chedule.ui.components.LocalChromeStartInset
import com.haooz.chedule.ui.components.tabletNavRailStartPadding
import com.haooz.chedule.ui.theme.AppNexioTheme
import com.haooz.chedule.ui.theme.rememberAppThemeColors
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.chedule.ui.utils.LocalHostNavigation
import com.haooz.chedule.ui.utils.LocalNativeTopBarHost
import com.haooz.chedule.ui.utils.hostVerticalBarEdge
import com.haooz.chedule.ui.utils.rememberAppSettingDark
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.basic.ArrowUpDown
import com.haooz.nexioui.icon.extended.Add
import com.haooz.nexioui.icon.extended.Background
import com.haooz.nexioui.icon.extended.Settings
import com.haooz.nexioui.icon.extended.Backup
import com.haooz.nexioui.icon.extended.GridView
import com.haooz.nexioui.icon.extended.More
import com.haooz.nexioui.topappbar.CollapsibleTopAppBar
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.progressiveblurtopbar.ProgressiveBlurTopBar
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topbarmaterial.rememberTopBarMaterialState
import com.haooz.nexioui.theme.NexioTheme

/** 页面内「更多」菜单的宿主状态：菜单随页面一起绘制，不再由外层 popup 槽按 pager 位移追顶栏。 */
class PageMoreMenuState(
    val show: Boolean,
    val onDismiss: () -> Unit,
    val onExpand: () -> Unit,
    val fraction: Animatable<Float, *>,
    val enabled: Boolean,
    val native: Boolean,
)

/**
 * 顶栏「更多」菜单宿主：定位、遮罩与菜单项。课程表页与今日页各一颗，收起态即 [MorphDropdownMenu] 触发按钮；
 * 宿主原生绘制的那份通过 [scheduleMoreNative] / [todayMoreNative] 关掉。
 * @param moreSlotTopPx 占位槽顶部（页面坐标 px）；传 state 而非 Float 以便在绘制期读取，首帧不因测量未完成跳动。
 */
@Composable
internal fun MorePopupMenus(
    showMorePopup: Boolean,
    onMorePopupDismiss: () -> Unit,
    onMorePopupExpand: () -> Unit = {},
    showTodayMorePopup: Boolean,
    onTodayMorePopupDismiss: () -> Unit,
    onTodayMorePopupExpand: () -> Unit = {},
    morePopupFraction: Animatable<Float, *>,
    todayMorePopupFraction: Animatable<Float, *>,
    scheduleMenuOffset: () -> Offset = { Offset.Zero },
    todayMenuOffset: () -> Offset = { Offset.Zero },
    moreSlotTopPx: MutableFloatState = remember { mutableFloatStateOf(0f) },
    scheduleMaterialAlpha: Float = 0f,
    todayMaterialAlpha: Float = 0f,
    liquidGlassBackdrop: GlassBackdrop,
    isShiftMode: Boolean = false,
    onCourseManage: () -> Unit,
    onEnterCustomize: () -> Unit,
    onMoreBackProgress: (Float) -> Unit = {},
    onMoreBackCancelled: () -> Unit = {},
    onTodayMoreBackProgress: (Float) -> Unit = {},
    onTodayMoreBackCancelled: () -> Unit = {},
    /** 平板右上角不显示「更多」：管理、外观都已在侧栏里。 */
    enabled: Boolean = true,
    viewMode: ScheduleViewMode? = null,
    onViewModeChange: (ScheduleViewMode) -> Unit = {},
    todayViewMode: ScheduleViewMode? = null,
    onTodayViewModeChange: (ScheduleViewMode) -> Unit = {},
    /** 今日页列表视图的菜单名：它只显示选中那一天，所以叫「日视图」。 */
    todayWeekModeLabel: L10n = SchedStr.viewAsDay,
    /** 课程表页的「更多」由原生宿主绘制，关掉这里的触发按钮避免从原生按钮下方露出来。 */
    scheduleMoreNative: Boolean = false,
    /** 今日页的「更多」由原生宿主绘制。 */
    todayMoreNative: Boolean = false,
    /** 主 tab 的翻页状态；收起态的「更多」按钮横划也驱动它，不能比顶栏少一截。 */
    mainTabSwipe: PageSwitchState? = null,
    /** 收起态「更多」横划松手后的落点页。 */
    onMainTabSwipeEnd: (Int) -> Unit = {},
    /** 沉浸模式：底栏没有设置圆钮，入口放到两个菜单的最后一项。 */
    immersive: Boolean = false,
    onOpenSettings: () -> Unit = {},
) {
    if (!enabled) {
        // 菜单展开时进入禁用场景（平板侧栏、课表外观、课表切换）：先收起，否则会盖在新页面上仍可点击
        LaunchedEffect(false) {
            if (showMorePopup) onMorePopupDismiss()
            if (showTodayMorePopup) onTodayMorePopupDismiss()
        }
        return
    }

    // 任一菜单展开时铺一层遮罩，点空白处一起收起
    if (showMorePopup || showTodayMorePopup) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    if (showMorePopup) onMorePopupDismiss()
                    if (showTodayMorePopup) onTodayMorePopupDismiss()
                }
        )
    }

    val density = LocalDensity.current
    // 占位槽还没测量到时，用顶栏高度兜底（状态栏 + AppBar）
    val fallbackAnchorTopPx = with(density) {
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        (if (statusBarTop > 0.dp) statusBarTop - 20.dp else 17.dp).coerceAtLeast(0.dp).toPx()
    }
    val shadowPaddingPx = with(density) { MorphDropdownShadowPadding.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                clip = false
                // 占位槽顶边减去阴影外扩，才是菜单内容顶边
                val measured = moreSlotTopPx.floatValue - shadowPaddingPx
                translationY = if (measured > 0f) measured else fallbackAnchorTopPx
            }
            .offset(x = 9.dp),
        contentAlignment = Alignment.TopEnd,
    ) {
        if (!scheduleMoreNative) {
            MorphDropdownMenu(
                show = showMorePopup,
                backdrop = liquidGlassBackdrop,
                // 收起态：这颗按钮横划也要切主 tab，否则它会独占命中把手指吃掉。
                // 只在手机端挂：平板没有横划切主 tab，挂了反而会挡住侧栏。
                modifier = if (!showMorePopup && mainTabSwipe != null) {
                    Modifier.topBarPageDrag(
                        state = mainTabSwipe,
                        onGestureEnd = onMainTabSwipeEnd,
                    )
                } else {
                    Modifier
                },
                fraction = morePopupFraction,
                onDismiss = onMorePopupDismiss,
                onBackProgress = onMoreBackProgress,
                onBackCancelled = onMoreBackCancelled,
                triggerIcon = NexioIcons.More,
                triggerContentDescription = CommonStr.more(),
                onExpand = onMorePopupExpand,
                offsetPx = scheduleMenuOffset,
                materialAlpha = scheduleMaterialAlpha,
                baseStyle = ScheduleSoftGlassStyle,
            ) {
                MoreMenuItems(
                    showCourseManage = !isShiftMode,
                    onCourseManage = onCourseManage,
                    onEnterCustomize = onEnterCustomize,
                    onDismiss = onMorePopupDismiss,
                    viewMode = viewMode,
                    onViewModeChange = onViewModeChange,
                    showSettings = immersive,
                    onOpenSettings = onOpenSettings,
                )
            }
        }
        if (!todayMoreNative) {
            MorphDropdownMenu(
                show = showTodayMorePopup,
                backdrop = liquidGlassBackdrop,
                // 收起态：这颗按钮横划也要切主 tab，否则它会独占命中把手指吃掉。
                // 只在手机端挂：平板没有横划切主 tab，挂了反而会挡住侧栏。
                modifier = if (!showTodayMorePopup && mainTabSwipe != null) {
                    Modifier.topBarPageDrag(
                        state = mainTabSwipe,
                        onGestureEnd = onMainTabSwipeEnd,
                    )
                } else {
                    Modifier
                },
                fraction = todayMorePopupFraction,
                onDismiss = onTodayMorePopupDismiss,
                onBackProgress = onTodayMoreBackProgress,
                onBackCancelled = onTodayMoreBackCancelled,
                triggerIcon = NexioIcons.More,
                triggerContentDescription = CommonStr.more(),
                onExpand = onTodayMorePopupExpand,
                offsetPx = todayMenuOffset,
                materialAlpha = todayMaterialAlpha,
                baseStyle = ScheduleSoftGlassStyle,
            ) {
                MoreMenuItems(
                    showCourseManage = true,
                    onCourseManage = onCourseManage,
                    onEnterCustomize = onEnterCustomize,
                    onDismiss = onTodayMorePopupDismiss,
                    viewMode = todayViewMode,
                    weekModeLabel = todayWeekModeLabel,
                    onViewModeChange = onTodayViewModeChange,
                    showSettings = immersive,
                    onOpenSettings = onOpenSettings,
                )
            }
        }
    }
}

/** 两个页面共用的「更多」菜单项：切换视图（置顶）、课程管理（班次模式隐藏）、课表外观。 */
@Composable
private fun MoreMenuItems(
    showCourseManage: Boolean,
    onCourseManage: () -> Unit,
    onEnterCustomize: () -> Unit,
    onDismiss: () -> Unit,
    /** 非空时最上面出现「切换视图」可展开项；副标题显示当前视图。 */
    viewMode: ScheduleViewMode? = null,
    /** 列表视图（WEEK）在菜单里的叫法；课表页是「周视图」，今日页是「日视图」。 */
    weekModeLabel: L10n = SchedStr.viewAsWeek,
    onViewModeChange: (ScheduleViewMode) -> Unit = {},
    /** 沉浸模式：底部导航收起，设置入口挪到菜单最后一项。 */
    showSettings: Boolean = false,
    onOpenSettings: () -> Unit = {},
) {
    if (viewMode != null) {
        // 可展开项：点一下在菜单之上叠出二级菜单，二级首行就是本项（箭头已转 90°）
        MorphDropdownMenuItem(
            text = SchedStr.switchView(),
            summary = if (viewMode == ScheduleViewMode.WEEK) weekModeLabel() else SchedStr.viewAsTimeline(),
            icon = { MenuIcon(NexioIcons.GridView) },
            children = {
                MorphDropdownMenuItem(
                    text = weekModeLabel(),
                    selected = viewMode == ScheduleViewMode.WEEK,
                    onClick = {
                        onDismiss()
                        onViewModeChange(ScheduleViewMode.WEEK)
                    },
                )
                MorphDropdownMenuItem(
                    text = SchedStr.viewAsTimeline(),
                    selected = viewMode == ScheduleViewMode.TIMELINE,
                    onClick = {
                        onDismiss()
                        onViewModeChange(ScheduleViewMode.TIMELINE)
                    },
                )
            },
        )
    }
    if (showCourseManage) {
        MorphDropdownMenuItem(
            text = ChromeStr.courseManage(),
            onClick = {
                onDismiss()
                onCourseManage()
            },
            icon = { MenuIcon(NexioIcons.Backup) },
        )
    }
    MorphDropdownMenuItem(
        text = ChromeStr.scheduleAppearance(),
        onClick = {
            onDismiss()
            onEnterCustomize()
        },
        icon = { MenuIcon(NexioIcons.Background) },
    )
    // 沉浸模式下底栏没有设置圆钮，入口收在这里的最后一项
    if (showSettings) {
        MorphDropdownMenuItem(
            text = CommonStr.settings(),
            onClick = {
                onDismiss()
                onOpenSettings()
            },
            icon = { MenuIcon(NexioIcons.Settings) },
        )
    }
}

@Composable
private fun MenuIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = NexioTheme.colorScheme.onSurface,
        modifier = Modifier.size(23.dp),
    )
}

/**
 * 单页顶栏的主题锁。
 *
 * 共享顶栏槽的外层主题跟随当前 tab，切页瞬间会把尚未移出屏幕的顶栏染成新主题；
 * 这里再按本页自己的主题锁一层。
 */
@Composable
internal fun PageLockedTopBarTheme(
    pageForcedDark: Boolean?,
    content: @Composable () -> Unit,
) {
    val appDark = rememberAppSettingDark()
    val pageDark = pageForcedDark ?: appDark
    val colors = rememberAppThemeColors(isDark = pageDark)
    AppNexioTheme(colors = colors) {
        CompositionLocalProvider(LocalForcedDarkTheme provides pageForcedDark) {
            content()
        }
    }
}

/**
 * 今日页顶栏。
 *
 * 与课表页同一形态：没有折叠大标题，始终一条左对齐的小标题（日期 + 星期）。
 *
 * @param title 已排版好的文案，见 [ChromeStr.dayTitle]。
 * @param visible 隐藏时 alpha 归零但仍参与测量，保证「更多」占位槽首帧就有位置。
 * @param blurResampleKey 采样层重录的指纹；[blurSampleTrack] 为当前采样位移。
 * @param onMoreSlotTop 上报「更多」占位槽坐标，由页面换算成相对页面根的局部坐标。
 * @param titleEndPadding 标题右侧额外内边距，避开折叠屏 iPhone 的竖排原生 tab bar。
 */
@Composable
internal fun TodayTopBar(
    liquidGlassBackdrop: GlassBackdrop?,
    navBarStyle: String,
    title: String,
    onJumpToDate: () -> Unit = {},
    onEnterCustomize: () -> Unit = {},
    scrollBehavior: SharedScrollBehavior? = null,
    visible: Boolean = true,
    blurResampleKey: Int = 0,
    blurSampleTrack: () -> Float = { 0f },
    onMoreSlotTop: (LayoutCoordinates) -> Unit = {},
    onMoreMaterial: (Float) -> Unit = {},
    onMoreExpand: () -> Unit = {},
    /** 主 tab 的翻页状态；顶栏横滑驱动它。null（平板 / 班次）时只拦纵向。 */
    mainTabSwipe: PageSwitchState? = null,
    /** 顶栏横滑松手后的落点页。 */
    onMainTabSwipeEnd: (Int) -> Unit = {},
    titleEndPadding: Dp = 0.dp,
    /** 日视图没有「点空白处添加」这个入口，顶栏右上角补一个「添加」按钮 */
    showAdd: Boolean = false,
    onAdd: () -> Unit = {},
    /** 当前视图；平板右上角的切换按钮读它。 */
    viewMode: ScheduleViewMode = ScheduleViewMode.WEEK,
    onViewModeChange: (ScheduleViewMode) -> Unit = {},
) {
    val backdrop = liquidGlassBackdrop ?: return
    val isRail = navBarStyle == "rail"
    // iOS 今日页右上角由原生 UIMenu 接管，Compose 侧不渲染触发按钮
    val hostOwnsTopRight = LocalHostNavigation.current != null ||
        LocalNativeTopBarHost.current?.ownsTopRight == true
    val nativeBarInset = (LocalHostNavigation.current?.topBarInset ?: 0.0).dp
    // 左对齐后标题的位置：
    // - 平板：避让侧轨后留 12dp，不抵消组件自带的 TitlePadding（抵掉会贴到轨道边）
    // - 手机：16dp + 8dp = 24dp，必须抵消那 28dp，否则文字跑到 44dp
    val titlePadding = Modifier
        .padding(start = LocalChromeStartInset.current)
        .then(
            if (isRail) {
                tabletNavRailStartPadding().padding(start = 12.dp)
            } else {
                Modifier
                    .padding(start = 24.dp)
                    .offset(x = -CollapsibleTopAppBarDefaults.TitlePadding)
            }
        )
    // 渐变遮罩与按钮玻璃读同一个材质实例
    val material = rememberTopBarMaterialState(scrollBehavior)

    ProgressiveBlurTopBar(
        backdrop = backdrop,
        topInsetAdjustment = nativeBarInset,
        noTopStatusBar = hostVerticalBarEdge(),
        // 顶栏独占命中：横划切主 tab、上下滑不滚内容，页内翻日只在内容区。
        // 只在手机端挂：平板切页走侧栏 / 顶栏胶囊，顶栏挂独占命中会把它们踢出命中路径。
        modifier = Modifier
            .graphicsLayer { alpha = if (visible) 1f else 0f }
            .then(
                if (mainTabSwipe != null) {
                    Modifier.topBarPageDrag(
                        state = mainTabSwipe,
                        onGestureEnd = onMainTabSwipeEnd,
                    )
                } else {
                    Modifier
                }
            ),
        resampleKey = blurResampleKey,
        sampleTrack = blurSampleTrack,
        // 无材质档没有模糊层，遮罩是顶栏唯一的材质，跟按钮背景一起出现
        maskAlpha = material.alpha,
    ) {
        CollapsibleTopAppBar(
            title = title,
            showLargeTitle = false,
            onTitleClick = onJumpToDate,
            titleTrailing = {
                Icon(
                    imageVector = NexioIcons.Basic.ArrowUpDown,
                    contentDescription = null,
                    modifier = Modifier.size(width = 9.dp, height = 14.dp),
                    tint = NexioTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                )
            },
            modifier = Modifier.zIndex(1f),
            scrollBehavior = scrollBehavior,
            materialState = material,
            // 始终左对齐（手机也不再居中）
            titleStartAligned = true,
            titleModifier = titlePadding.then(
                if (titleEndPadding > 0.dp) Modifier.padding(end = titleEndPadding) else Modifier
            ),
            // 平板左上角不放返回按钮
            startAction = null,
            onAlphaChanged = { backdropAlpha, _ -> onMoreMaterial(backdropAlpha) },
            endAction = { backdropAlpha, shadowAlpha ->
                if (visible) {
                    if (isRail) {
                        RailTopBarActions(
                            backdrop = backdrop,
                            backdropAlpha = backdropAlpha,
                            shadowAlpha = shadowAlpha,
                            onEnterCustomize = onEnterCustomize,
                            showAdd = showAdd,
                            onAdd = onAdd,
                            viewMode = viewMode,
                            onViewModeChange = onViewModeChange,
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (showAdd) {
                                IconButton(
                                    onClick = onAdd,
                                    backdrop = backdrop,
                                    icon = NexioIcons.Add,
                                    contentDescription = ChromeStr.addEntry(),
                                    iconSize = 23.dp,
                                    backdropAlpha = backdropAlpha,
                                    shadowAlpha = shadowAlpha,
                                )
                            }
                            // 「更多」始终靠最右，菜单对齐用它上报的位置
                            MoreSlotPlaceholder(
                                hostOwnsTopRight = hostOwnsTopRight,
                                onExpand = onMoreExpand,
                                onSlotTop = onMoreSlotTop,
                            )
                        }
                    }
                }
            },
        )
    }
}

/** 平板右上角的玻璃按钮：课程管理已在侧栏；跳转日期改成点标题，这里留添加、课表外观和「日 / 时间轴」切换。 */
@Composable
private fun RailTopBarActions(
    backdrop: GlassBackdrop,
    backdropAlpha: Float,
    shadowAlpha: Float,
    onEnterCustomize: () -> Unit,
    showAdd: Boolean = false,
    onAdd: () -> Unit = {},
    viewMode: ScheduleViewMode = ScheduleViewMode.WEEK,
    onViewModeChange: (ScheduleViewMode) -> Unit = {},
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showAdd) {
            IconButton(
                onClick = onAdd,
                backdrop = backdrop,
                icon = NexioIcons.Add,
                contentDescription = ChromeStr.addEntry(),
                iconSize = 23.dp,
                backdropAlpha = backdropAlpha,
                shadowAlpha = shadowAlpha,
            )
        }
        IconButton(
            onClick = onEnterCustomize,
            backdrop = backdrop,
            icon = NexioIcons.Background,
            contentDescription = ChromeStr.scheduleAppearance(),
            iconSize = 23.dp,
            backdropAlpha = backdropAlpha,
            shadowAlpha = shadowAlpha,
        )
        IconButton(
            onClick = {
                onViewModeChange(
                    if (viewMode == ScheduleViewMode.WEEK) {
                        ScheduleViewMode.TIMELINE
                    } else {
                        ScheduleViewMode.WEEK
                    }
                )
            },
            backdrop = backdrop,
            icon = NexioIcons.GridView,
            contentDescription =
                if (viewMode == ScheduleViewMode.WEEK) {
                    SchedStr.viewAsTimeline()
                } else {
                    SchedStr.viewAsDay()
                },
            iconSize = 23.dp,
            backdropAlpha = backdropAlpha,
            shadowAlpha = shadowAlpha,
        )
    }
}

/**
 * 「更多」占位槽：按钮由 [MorphDropdownMenu] 自己绘制（收起态即按钮），
 * 这里只提供同尺寸命中区并上报位置，供菜单对齐。
 */
@Composable
private fun MoreSlotPlaceholder(
    hostOwnsTopRight: Boolean,
    onExpand: () -> Unit,
    onSlotTop: (LayoutCoordinates) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Spacer(
        modifier = Modifier
            .size(42.dp)
            .then(
                if (hostOwnsTopRight) {
                    Modifier
                } else {
                    Modifier
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onExpand,
                        )
                        .semantics { contentDescription = CommonStr.more() }
                }
            )
            .onGloballyPositioned { onSlotTop(it) }
    )
}
