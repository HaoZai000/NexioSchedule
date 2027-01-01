package com.haooz.chedule.ui.activities.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.SwitchCardSnapshotStore
import com.haooz.chedule.data.WallpaperStore
import com.haooz.chedule.data.appearance.AppearanceConfig
import com.haooz.chedule.data.appearance.AppearanceStore
import com.haooz.chedule.data.appearance.scheduleSurfaceAlpha
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.TeachingWeekReorganization
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.data.platform.showToast
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.i18n.ChromeStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.ui.activities.SwitchScheduleScreen
import com.haooz.chedule.ui.activities.classschedule.CourseCard
import com.haooz.chedule.ui.activities.classschedule.DropTargetMaskSurface
import com.haooz.chedule.ui.activities.classschedule.ScheduleViewMode
import com.haooz.chedule.ui.activities.classschedule.minuteText
import com.haooz.chedule.ui.basic.ShortcutMenu
import com.haooz.chedule.ui.basic.ShortcutMenuItem
import com.haooz.chedule.ui.basic.ShortcutMenuShadowPadding
import com.haooz.chedule.ui.components.CrossWeekDropHint
import com.haooz.chedule.ui.components.EdgeAutoPageIndicator
import com.haooz.chedule.ui.components.LocalGlassRedrawSignal
import com.haooz.chedule.ui.components.SoftGlassSurface
import com.haooz.chedule.ui.components.withNoteSaved
import com.haooz.chedule.ui.navigation.LocalAppRouter
import com.haooz.chedule.ui.navigation.SettingsRoute
import com.haooz.chedule.ui.screens.AddCourseDialog
import com.haooz.chedule.ui.screens.CombinationThumbnail
import com.haooz.chedule.ui.screens.CourseExpandOverlay
import com.haooz.chedule.ui.screens.CustomizeScheduleScreen
import com.haooz.chedule.ui.screens.ExpandOverlayBlurDp
import com.haooz.chedule.ui.screens.toExpandCourse
import com.haooz.chedule.ui.theme.AppNexioTheme
import com.haooz.chedule.ui.theme.rememberAppThemeColors
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.FeatureLog
import com.haooz.chedule.ui.utils.HostedOverlay
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.chedule.ui.utils.LocalHostOverlays
import com.haooz.chedule.ui.utils.LocalNativeDocumentChrome
import com.haooz.nexioui.motion.MorphOverlayPage
import com.haooz.nexioui.motion.morphDimAlpha
import com.haooz.chedule.ui.utils.PredictiveBackSettings
import com.haooz.nexioui.motion.TransitionLayerSnapshot
import com.haooz.chedule.ui.utils.bottomFloatingPadding
import com.haooz.chedule.ui.utils.buildShareScheduleMap
import com.haooz.chedule.ui.utils.courseCardSolidBacking
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.loadScheduleThemeMode
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.chedule.ui.utils.saveScheduleThemeMode
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.Add
import com.haooz.nexioui.icon.extended.Copy
import com.haooz.nexioui.icon.extended.Delete
import com.haooz.nexioui.icon.extended.Edit
import com.haooz.nexioui.icon.extended.Paste
import com.haooz.nexioui.interaction.InteractiveHighlight
import com.haooz.nexioui.material.NexioGlassStyle
import com.haooz.nexioui.motion.CustomizePageEasing
import com.haooz.nexioui.motion.OobeCubicOutEasing
import com.haooz.nexioui.motion.OobeHomeSpringEasing
import com.haooz.nexioui.motion.OobeQuartOutEasing
import com.haooz.nexioui.motion.OobeSinOutEasing
import com.haooz.nexioui.motion.rememberMorphTransition
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.window.addScreenCornerRect
import com.haooz.nexioui.window.toShape
import com.haooz.softglass.GlassEnvironment
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.GlassEffectScope
import com.haooz.softglass.backdrop.backdrops.rememberCombinedBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.backdrop.effects.runtimeShaderEffect
import com.haooz.softglass.glass.BrightTone
import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.glass.ThemeFill
import com.haooz.softglass.glass.applySoftGlass
import com.haooz.softglass.platform.isRenderEffectSupported
import com.haooz.softglass.shape.ContinuousCapsule
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.material3.Text as M3Text
import com.haooz.chedule.ui.components.SETTINGS_BUTTON_SOURCE_ID

/** 时间胶囊与浮层卡片的上间距。 */
private val DragTimeCapsuleGap = 4.dp

/** 时间轴调课时的开始时间胶囊 */
@Composable
private fun DragStartMinuteCapsule(
    text: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    backdrop: GlassBackdrop? = null,
) {
    val shape: Shape = ContinuousCapsule()
    val shapeBlock: () -> Shape = remember { { shape } }
    val glassOn = backdrop != null && AppMaterialSettings.glassEffectsEnabled()
    val container = if (isDark) {
        NexioTheme.colorScheme.surfaceContainer.copy(
            alpha = AppMaterialSettings.glassSurfaceAlpha(0.84f, isLight = false)
        )
    } else {
        Color(0xFFFAFAFA).copy(alpha = AppMaterialSettings.glassSurfaceAlpha(0.76f, isLight = true))
    }
    val content = if (isDark) Color.White else Color.Black.copy(alpha = 0.86f)
    val glassStyle = AppMaterialSettings.chromeGlassStyle(
        base = NexioGlassStyle,
        isDark = isDark,
        fill = ThemeFill,
        tone = BrightTone,
    )
    val glassBlur = AppMaterialSettings.glassBlurDp()
    val glassRedraw = LocalGlassRedrawSignal.current
    val effects: GlassEffectScope.() -> Unit = remember(glassBlur, glassOn, glassStyle) {
        {
            if (glassOn) {
                blur(glassBlur.dp.toPx())
                runtimeShaderEffect(
                    key = "LiveDragMinuteCapsuleGlass",
                    shaderString = SOFT_GLASS_LIVE_SHADER,
                    uniformShaderName = "content",
                ) {
                    applySoftGlass(
                        style = glassStyle,
                        width = size.width,
                        height = size.height,
                    )
                }
            }
        }
    }
    val surface: DrawScope.() -> Unit = remember(container, glassRedraw) {
        {
            glassRedraw()
            drawRect(container)
        }
    }
    val glassModifier = if (glassOn) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = shapeBlock,
            effects = effects,
            shadow = null,
            onDrawSurface = surface,
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .clip(ContinuousCapsule())
            .then(glassModifier)
            .then(if (glassOn) Modifier else Modifier.background(container, shape))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        M3Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = content,
            maxLines = 1,
        )
    }
}

/**
 * 课表主界面「浮层组」：浮动卡片 / 交换飞行、快捷菜单、课表外观页、课程展开大卡、详情页、切换课表、排班 loading。
 *
 * 层级顺序固定：课程展开大卡、详情页必须盖在弹窗层之上。
 */
@Composable
internal fun BoxScope.CourseScheduleAppOverlayLayers(
    state: CourseScheduleAppState,
    useNativeDetailBackdrop: Boolean,
    displayAppearance: AppearanceConfig,
    isEntryAnimating: Boolean,
    /** 与网格卡片同一份柔光样式（采样源不同，参数必须严格一致） */
    scheduleGlassStyle: SoftGlassStyle,
    /** 与网格卡片、落点遮罩共用的同一份柔光玻璃采样层：材质只认这一份 */
    softGlassSurface: SoftGlassSurface? = null,
) {
    with(state) {
        val density = densityProvider
        // 原生宿主分层时，拖拽卡和展开卡仍共用壁纸主题和玻璃采样源。
        val overlayEffectiveForcedDark = if (captureThemeActive) captureThemeIsDark else forcedDark
        val overlayEffectiveDark = overlayEffectiveForcedDark ?: appSettingDark
        val overlayPageColors = rememberAppThemeColors(isDark = overlayEffectiveDark)
        val hasWallpaper = wallpaperBitmap != null
        val floatSolidBacking = courseCardSolidBacking(isDark = overlayEffectiveDark, hasWallpaper = hasWallpaper)
        val overlayGlassStyle = rememberOverlayGlassStyle(scheduleGlassStyle)
        val overlayGlassBackdrop = if (hasWallpaper && !AppMaterialSettings.isNoneTier()) {
            state.overlayGlassBackdrop
        } else {
            null
        }

        val otherOverlayBlocking = floatingCardVisible ||
                shortcutMenuVisible || shortcutMenuCourse != null || emptyCellMenuTarget != null ||
                showCustomizePage || isCustomizeExiting || isWindowCutoutActive || customizeCoverActive ||
                snapshotCoverBitmap != null || showShiftLoading || shiftLoadingActive
        val floatingContent: @Composable BoxScope.() -> Unit = {
            // 拖浮层跟手高光的中心（px，非 state：只在 draw 里写，不触发额外失效）
            val glowCenterPx = remember { FloatArray(2) }
            val dragCardHighlight = remember {
                InteractiveHighlight(
                    animationScope = coroutineScope,
                    position = { _, _ ->
                        if (isFloatingCardDragging && floatingCardVisible) {
                            glowCenterPx[0] = draggedCardPosition.x + floatingOffsetX.floatValue
                            glowCenterPx[1] = draggedCardPosition.y + floatingOffsetY.floatValue
                        }
                        Offset(glowCenterPx[0], glowCenterPx[1])
                    },
                    // 按压进度由 glowAlpha 驱动（150ms 淡变），不走组件自带手势
                    pressProgressOverride = { glowAlpha },
                    isDark = { GlassEnvironment.isDark },
                )
            }
            // 浮层靠 graphicsLayer 平移，子树不会重绘；draw 期订阅这些位置量，
            // 玻璃采样原点才能逐帧跟手（否则纹理像贴纸跟着卡片走）。
            val floatingGlassRedraw: () -> Unit = remember {
                {
                    draggedCardPosition
                    floatingOffsetX.floatValue
                    floatingOffsetY.floatValue
                    floatingScale.value
                }
            }
            AppNexioTheme(colors = overlayPageColors) {
                CompositionLocalProvider(
                    LocalForcedDarkTheme provides overlayEffectiveForcedDark,
                    LocalGlassRedrawSignal provides floatingGlassRedraw,
                ) {
                    // 跟手高光：画在浮层之前（同一父级里先声明先画），压在整页之上、浮层之下
                    Box(
                        Modifier
                            .fillMaxSize()
                            .then(dragCardHighlight.modifier)
                    )
                    // 边缘自动翻周示意：放在浮层组（root），铺满整屏才能延伸到
                    // 标题/状态栏区域；退出动画里方向不能归零，否则内容直接返回空、变成硬切。
                    var lastEdgeDirection by remember { mutableIntStateOf(0) }
                    val shownEdgeDirection =
                        if (edgeAutoPageDirection != 0) {
                            edgeAutoPageDirection
                        } else {
                            lastEdgeDirection
                        }
                    SideEffect {
                        if (edgeAutoPageDirection != 0) {
                            lastEdgeDirection = edgeAutoPageDirection
                        }
                    }
                    AnimatedVisibility(
                        visible = floatingCardVisible && isFloatingCardDragging &&
                            edgeAutoPageDirection != 0,
                        enter = fadeIn(tween(durationMillis = 180)),
                        exit = fadeOut(tween(durationMillis = 180)),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            EdgeAutoPageIndicator(
                                direction = shownEdgeDirection,
                                modifier = Modifier.align(
                                    if (shownEdgeDirection < 0) {
                                        Alignment.CenterStart
                                    } else {
                                        Alignment.CenterEnd
                                    }
                                ),
                            )
                        }
                    }
                    // 跨周调课提示：放在浮层组里（主内容录制层之外），和底栏一样
                    // 从外部采样内容层。留在页面里会自己采自己的录制层，拖拽提饱和
                    // 每帧重录时胶囊会闪没。
                    val hintBottomPadding = if (nativeBottomBar) {
                        (hostNavigation?.bottomBarInset?.toFloat() ?: 0f).dp + 8.dp
                    } else {
                        bottomFloatingPadding() + 64.dp
                    }
                    AnimatedVisibility(
                        visible = floatingCardVisible && isFloatingCardDragging,
                        enter = fadeIn(tween(durationMillis = 200)),
                        exit = fadeOut(tween(durationMillis = 160)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = hintBottomPadding),
                    ) {
                        CrossWeekDropHint(
                            fromWeek = draggedWeek,
                            toWeek = currentViewingWeek,
                            backdrop = mainContentBackdrop,
                        )
                    }
                    // 分钟级落点遮罩（格子落点走网格自己的遮罩）
                    DropTargetMaskSurface(
                        target = if (isFloatingCardDragging && !isPasteFlight) {
                            minuteDropMaskBox()
                        } else {
                            null
                        },
                        origin = minuteDropOriginBox(),
                        softGlassSurface = softGlassSurface,
                        cardCornerRadius = displayAppearance.cardCornerRadius,
                        isDark = overlayEffectiveDark,
                        hasWallpaper = wallpaperBitmap != null,
                    )
                    if (floatingCardVisible) {
                        val course = draggedCardCourse
                        if (course != null) {
                            // 锚点只用长按瞬间的中心；拖拽/吸附位移走 graphicsLayer，不进组合
                            val widthPx = draggedCardSize.x
                            val geom = gridGeometry
                            val sectionH = geom?.sectionHeightPx
                                ?: with(density) { displayAppearance.cardHeight.dp.toPx() }
                            val heightPx = if (isPasteFlight) {
                                // 粘贴飞行用几何算高（源课可能不在当前周，draggedCardSize 不适用）
                                geom?.let {
                                    courseVisualHeightPx(
                                        it,
                                        course.startSection,
                                        course.endSection,
                                    )
                                } ?: ((course.endSection - course.startSection + 1) * sectionH)
                            } else {
                                draggedCardSize.y
                            }
                            val baseOffsetX = with(density) {
                                (draggedCardPosition.x - widthPx / 2f).toDp()
                            }
                            val baseOffsetY = with(density) {
                                (draggedCardPosition.y - heightPx / 2f).toDp()
                            }
                            val width = with(density) { widthPx.toDp() }
                            val height = with(density) { heightPx.toDp() }
                            LaunchedEffect(floatingCardVisible, isPasteFlight) {
                                // 粘贴飞行自行控制缩放，跳过长按入场
                                if (floatingCardVisible && !isPasteFlight) {
                                    floatingScale.snapTo(0.94f)
                                    floatingScale.animateTo(1.08f, tween(durationMillis = 120))
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .offset(x = baseOffsetX, y = baseOffsetY)
                                    .size(width = width, height = height)
                                    // 自定义时间课与时间轴卡的高度都是实测可见高，这里不能再缝一次
                                    .then(
                                        if (course.hasValidCustomTime() ||
                                            scheduleViewMode == ScheduleViewMode.TIMELINE
                                        ) {
                                            Modifier
                                        } else {
                                            Modifier.padding(vertical = 2.dp)
                                        }
                                    )
                                    .graphicsLayer {
                                        translationX = floatingOffsetX.floatValue
                                        translationY = floatingOffsetY.floatValue
                                        scaleX = floatingScale.value
                                        scaleY = floatingScale.value
                                    }
                            ) {
                                OverlayCourseCard(
                                    course = course,
                                    // 粘贴飞行强制本周样式，避免源课不在当前周飞出灰卡
                                    isCurrentWeek = isPasteFlight || course.isActiveInWeek(draggedWeek),
                                    appearance = displayAppearance,
                                    backdrop = overlayGlassBackdrop,
                                    style = overlayGlassStyle,
                                    solidBacking = floatSolidBacking,
                                    isTablet = isTablet,
                                    // 浮层 Box 高度原样传给卡片：两者高度不同时按顶部对齐，浮层视觉中心会偏上。
                                    customCardHeightDp = with(density) { heightPx.toDp().value },
                                )
                                // 分钟级调课（时间轴整列、周视图里的自定义时间课）：
                                // 卡片上方 4dp 挂着实时开始时间，松手前就能看清落到几点
                                val dragMinute = minuteDragMinute
                                if (isFloatingCardDragging && !isPasteFlight && dragMinute >= 0) {
                                    DragStartMinuteCapsule(
                                        text = minuteText(dragMinute),
                                        isDark = overlayEffectiveDark,
                                        backdrop = overlayGlassBackdrop,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            // 按自身高度上移：胶囊高度随字号变，不写死间距
                                            .graphicsLayer {
                                                translationY = -size.height - DragTimeCapsuleGap.toPx()
                                            },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            // 菜单与浮层一起收：先播退场，再清锚点。没有浮层时（空白格菜单）只收菜单。
            fun dismissShortcutMenu(after: () -> Unit) {
                shortcutMenuVisible = false
                if (floatingCardVisible || isDraggingCard) dismissFloatingCard()
                coroutineScope.launch {
                    delay(240.milliseconds)
                    after()
                }
            }

            if (shortcutMenuCourse != null || emptyCellMenuTarget != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            dismissShortcutMenu {
                                shortcutMenuCourse = null
                                emptyCellMenuTarget = null
                            }
                        }
                )
            }
            val activeShortcutCourse = shortcutMenuCourse
            val activeEmptyTarget = emptyCellMenuTarget
            if (activeShortcutCourse != null || activeEmptyTarget != null) {
                val menuItems = if (activeShortcutCourse != null) {
                    buildList {
                        add(
                            ShortcutMenuItem(
                                icon = NexioIcons.Edit,
                                label = CommonStr.edit(),
                                onClick = {
                                    FeatureLog.course("edit_shortcut")
                                    dismissShortcutMenu { shortcutMenuCourse = null }
                                    viewModel.showEditDialog(activeShortcutCourse)
                                }
                            )
                        )
                        // 自定义时间课与时间轴视图都不给「复制」：粘贴按节次跨度落位，
                        // 复制它既粘不出正确的时间段、又会让用户以为能复制出一份相同时间段的课。
                        if (shortcutMenuAllowCopy && !activeShortcutCourse.hasValidCustomTime()) {
                            add(
                                ShortcutMenuItem(
                                    icon = NexioIcons.Copy,
                                    label = CommonStr.copy(),
                                    onClick = {
                                        FeatureLog.course("copy_shortcut")
                                        copiedCourseForPaste = activeShortcutCourse
                                        dismissShortcutMenu { shortcutMenuCourse = null }
                                        showToast(CommonStr.copied())
                                    }
                                )
                            )
                        }
                        add(
                            ShortcutMenuItem(
                                icon = NexioIcons.Delete,
                                label = CommonStr.delete(),
                                onClick = {
                                    FeatureLog.course("delete_shortcut")
                                    deleteConfirmCourse = activeShortcutCourse
                                    dismissShortcutMenu { shortcutMenuCourse = null }
                                    showDeleteConfirmDialog = true
                                }
                            )
                        )
                    }
                } else {
                    val emptyDay = activeEmptyTarget?.columnDay ?: -1
                    val emptySection = activeEmptyTarget?.section ?: -1
                    val emptyAddDay = activeEmptyTarget?.addDay ?: emptyDay
                    val emptyAddWeek = activeEmptyTarget?.addWeek ?: -1
                    buildList {
                        if (copiedCourseForPaste != null) {
                            add(
                                ShortcutMenuItem(
                                    icon = NexioIcons.Paste,
                                    label = ChromeStr.paste(),
                                    onClick = {
                                        pasteRangeTarget = PasteTarget(
                                            columnDay = emptyDay,
                                            dataDay = emptyAddDay,
                                            section = emptySection,
                                            dataWeek = if (emptyAddWeek > 0) emptyAddWeek else currentViewingWeek,
                                        )
                                        showPasteRangeDialog = true
                                        dismissShortcutMenu { emptyCellMenuTarget = null }
                                    }
                                )
                            )
                        }
                        add(
                            ShortcutMenuItem(
                                icon = NexioIcons.Add,
                                label = CommonStr.add(),
                                iconSize = 24.dp,
                                onClick = {
                                    val defaultWeeks =
                                        if (emptyAddWeek > 0) setOf(emptyAddWeek) else emptySet()
                                    // 网格里也放「课程 / 日程」滑块：日程日期取这一列的日期
                                    val addWeek =
                                        if (emptyAddWeek > 0) emptyAddWeek else currentViewingWeek
                                    val addDate = runCatching {
                                        TeachingWeekReorganization.datesForTeachingWeek(
                                            LocalDate.parse(classStartTime.replace("/", "-")),
                                            addWeek,
                                            teachingWeekRules,
                                        ).getOrNull(emptyAddDay - 1)
                                    }.getOrNull()
                                    viewModel.showAddDialog(
                                        dayOfWeek = emptyAddDay,
                                        startSection = emptySection,
                                        defaultWeeks = defaultWeeks,
                                        allowAgenda = true,
                                        date = addDate,
                                    )
                                    dismissShortcutMenu { emptyCellMenuTarget = null }
                                }
                            )
                        )
                    }
                }
                AppNexioTheme(colors = overlayPageColors) {
                    CompositionLocalProvider(
                        LocalForcedDarkTheme provides overlayEffectiveForcedDark,
                    ) {
                        ShortcutMenu(
                            show = shortcutMenuVisible,
                            items = menuItems,
                            modifier = Modifier.offset(
                                // 菜单布局四周有 ShortcutMenuShadowPadding 的阴影留白，可见面板
                                // 是布局四边各内收这么多之后的区域：间距与右缘对齐都要按它换算
                                x = with(density) {
                                    shortcutMenuPosition.x.toDp() - ShortcutMenuShadowPadding
                                },
                                y = with(density) {
                                    // 普通课卡的锚点还含 2dp 格缝，可见间距 8dp 就够；自定义时间/时间轴
                                    // 的锚点是实测边界，8dp 看着像贴上去，要 16dp。
                                    // 卡片很长时会顶出屏幕，至少留在容器内
                                    val measuredAnchor = draggedCardCourse?.let {
                                        it.hasValidCustomTime() || scheduleViewMode == ScheduleViewMode.TIMELINE
                                    } == true
                                    val gap = if (measuredAnchor) 16.dp.toPx() else 8.dp.toPx()
                                    val visibleTop = shortcutMenuPosition.y - shortcutMenuSize.height +
                                        ShortcutMenuShadowPadding.toPx() - gap
                                    maxOf(visibleTop, 12.dp.toPx()).toDp()
                                }
                            ),
                            backdrop = mainContentBackdrop,
                            anchorRightPx = shortcutMenuPosition.x + shortcutMenuAnchorWidth,
                            onMeasuredSize = { width, height ->
                                shortcutMenuSize = IntSize(width, height)
                            },
                            onDismiss = {
                                dismissShortcutMenu {
                                    shortcutMenuCourse = null
                                    emptyCellMenuTarget = null
                                }
                            }
                        )
                    }
                }
            }
            if (showCustomizePage) {
                // 外观页固定深色系统栏；退出时由 dismiss/apply 恢复。
                LaunchedEffect(Unit) { onSystemBarsChanged(true, true) }
                val dismissCustomize: () -> Unit = {
                    isApplyingCustomize = false
                    // 取消时丢弃未落盘主题预览
                    pendingScheduleThemeMode = null
                    coroutineScope.launch {
                        // 动画期间保持编辑后实时状态；结束时统一恢复。仅锁定原搭配主题防跟随编辑壁纸
                        captureThemeActive = true
                        captureThemeIsDark = originalWallpaperIsLight?.let { !it }
                        // 复用进入时快照，从开洞放大回全屏盖住回退
                        customizeCoverActive = true
                        customizeCoverScale.stop()
                        customizeCoverScale.snapTo(cutoutMainScale.value)
                        customizeCoverAlpha.stop()
                        customizeCoverAlpha.snapTo(0f)
                        customizeExitScale.stop()
                        customizeExitScale.snapTo(cutoutMainScale.value)
                        customizeExitAlpha.stop()
                        customizeExitAlpha.snapTo(1f)
                        isCustomizeExiting = true
                        onSystemBarsChanged(false, false)
                    }
                }
                val applyCustomize: () -> Unit = {
                    coroutineScope.launch {
                        val bitmap = wallpaperBitmap
                        val isLight =
                            combinations.getOrNull(currentCombinationIndex)?.wallpaperIsLight
                        // 仅内存预览用
                        val capturedSnapshot = captureMainContentBitmap()
                        val saveJob = launch(ioDispatcher) {
                            // 壁纸文件独立落盘（WallpaperStore.save 是 suspend，进不了 batchSave 块）；
                            // 参数快照仍合并为一次磁盘提交
                            if (bitmap != null) {
                                WallpaperStore.save(bitmap)
                            } else {
                                // 删文件，否则旧壁纸会在重启后恢复
                                WallpaperStore.clear()
                            }
                            AppearanceStore.batchSave {
                                AppearanceStore.saveState(
                                    wallpaperOffset.x,
                                    wallpaperOffset.y,
                                    wallpaperScale,
                                    // 与当前显示尺寸绑定，旋转后可按参考屏重映射
                                    latestScreenWPx,
                                    latestScreenHPx
                                )
                                // 一次 updateStyle 写完所有外观字段：逐字段 setter 会重复读盘/落盘
                                val a = currentAppearance()
                                AppearanceStore.updateStyle {
                                    it.copy(
                                        cardBlur = a.cardBlurRadius,
                                        cardAlpha = a.cardAlpha,
                                        cardSurfaceAlpha = a.cardSurfaceAlpha,
                                        cardHeight = a.cardHeight,
                                        cardCornerRadius = a.cardCornerRadius,
                                        wallpaperBrightness = a.wallpaperBrightness,
                                        wallpaperIsLight = isLight,
                                        showBreakDividers = a.showBreakDividers,
                                        showWeekGridLines = a.showWeekGridLines,
                                        cardContentAlignment = a.cardContentAlignment,
                                        cardTextColor = a.cardTextColor,
                                        cardTextScale = a.cardTextScale,
                                        showClassroom = a.showClassroom,
                                        showTeacher = a.showTeacher,
                                        cardRefraction = a.cardRefraction,
                                        cardEdgeThickness = a.cardEdgeThickness,
                                        cardRim = a.cardRim,
                                        wallpaperBlur = a.wallpaperBlur,
                                    )
                                }
                            }
                            // 「应用」才写入偏好
                            pendingScheduleThemeMode?.let { mode ->
                                saveScheduleThemeMode(mode)
                                pendingScheduleThemeMode = null
                            }
                        }
                        // 快照仅存内存；替换前记下旧 snapshot，延迟回收
                        val replacedSnapshot = currentComb?.snapshot
                        updateCurrentCombination {
                            it.copy(
                                bitmap = bitmap,
                                offset = wallpaperOffset,
                                scale = wallpaperScale,
                                snapshot = capturedSnapshot,
                                wallpaperIsLight = isLight
                            )
                        }
                        if (replacedSnapshot !== capturedSnapshot) {
                            launch {
                                delay(32.milliseconds)
                                recycleSnapshot(
                                    replacedSnapshot,
                                    capturedSnapshot,
                                    customizeSnapshot,
                                    WallpaperStore.currentImageBitmap(),
                                    wallpaperBitmap,
                                )
                            }
                        }
                        savedWallpaperBitmap = bitmap
                        savedWallpaperOffset = wallpaperOffset
                        savedWallpaperScale = wallpaperScale
                        savedAppearance = currentAppearance()
                        saveJob.join()
                        isApplyingCustomize = true
                        // 从开洞大小（0.75）放大回全屏
                        customizeExitScale.snapTo(cutoutMainScale.value)
                        customizeExitAlpha.snapTo(1f)
                        isCustomizeExiting = true
                    }
                }
                // 须 remember：asImageBitmap() 每次新建包装对象，不 remember 会让以位图为 key 的计算每帧白跑。
                val customizeSnapshotImage = customizeSnapshot
                val customizeWallpaperImage = wallpaperBitmap
                // 搭配缩略图：页面只认「两张图」，宿主的 Combination（含 Bitmap，要做
                // remap/recycle/测光）留在这一侧，按需映射。
                val customizeThumbnails = remember(combinations) {
                    combinations.map {
                        CombinationThumbnail(
                            snapshot = it.snapshot,
                            wallpaper = it.bitmap,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = customizeExitAlpha.value
                        }
                ) {
                    CustomizeScheduleScreen(
                        snapshot = customizeSnapshotImage,
                        screenCornerRadius = screenCornerRadius,
                        onDismiss = dismissCustomize,
                        onApply = applyCustomize,
                        onThemeModePreview = { mode -> pendingScheduleThemeMode = mode },
                        onPickWallpaper = { onPickWallpaperImage?.invoke(applyPickedWallpaper) },
                        onClearWallpaper = {
                            wallpaperBitmap = null
                            wallpaperOffset = Offset.Zero
                            wallpaperScale = 1f
                            updateCurrentCombination {
                                it.copy(
                                    bitmap = null,
                                    offset = Offset.Zero,
                                    scale = 1f,
                                    wallpaperIsLight = null
                                )
                            }
                        },
                        pendingEnterCutout = pendingEnterCutout,
                        onCutoutEntered = { pendingEnterCutout = false },
                        // 视图模式：外观弹窗里切，切完即落盘（与主题档位一致）
                        scheduleViewMode = scheduleViewMode,
                        onScheduleViewModeChange = { applyScheduleViewMode(it) },
                        todayViewMode = todayViewMode,
                        onTodayViewModeChange = { applyTodayViewMode(it) },
                        combinations = customizeThumbnails,
                        currentCombinationIndex = currentCombinationIndex,
                        isExiting = isCustomizeExiting,
                        isApplying = isApplyingCustomize,
                        isApplyingCustomize = isApplyingCustomize,
                        wallpaperBitmap = customizeWallpaperImage,
                        // 「默认主题」档位读写（Android = ScheduleAppearance）
                        themeMode = { loadScheduleThemeMode() },
                        onThemeModePersist = { saveScheduleThemeMode(it) },
                        wallpaperOffset = wallpaperOffset,
                        wallpaperScale = wallpaperScale,
                        onWallpaperOffsetChange = {
                            wallpaperOffset = it
                            updateCurrentCombination { comb -> comb.copy(offset = it) }
                        },
                        onWallpaperScaleChange = {
                            wallpaperScale = it
                            updateCurrentCombination { comb -> comb.copy(scale = it) }
                        },
                        onCutoutCenterChange = { xRatio, yRatio ->
                            cutoutCenterXRatio = xRatio
                            cutoutCenterYRatio = yRatio
                        },
                        // 折叠屏竖排底栏会在右侧留一条（~84pt），开洞要整体往左让开
                        rightChromeReserved = (hostNavigation?.rightSafeAreaInset ?: 0.0) > 0.0,
                        sheetOffsetShared = sheetOffsetY,
                        // 稳定实例：currentAppearance() 每次调用都新建对象，会让外观页整页重组
                        appearance = remember(combinations, currentCombinationIndex) {
                            currentAppearance()
                        },
                        onAppearanceChange = { newAppearance ->
                            applyAppearance(newAppearance)
                        },
                        hasWallpaper = wallpaperBitmap != null,
                        previewPage = if (selectedTab == 1) 1 else 0,
                        onPreviewPageChange = { page ->
                            // 与底栏同一套切页动画：手机走弹簧平移，平板走交叉淡入缩放。
                            // 不要自己 snapTo —— rail 下会变成硬切，预览页没有过渡。
                            val target = if (page == 1) 1 else 0
                            if (selectedTab != target) onMainTabSelected(target)
                        },
                    )
                }
            }

            if (snapshotCoverBitmap != null) {
                val coverImage = remember(snapshotCoverBitmap) { snapshotCoverBitmap!! }
                Image(
                    bitmap = coverImage,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // 只作用于快照这一层，避免叠加闪烁
            if (customizeCoverActive && customizeSnapshot != null) {
                val customizeImage = remember(customizeSnapshot) { customizeSnapshot!! }
                Image(
                    bitmap = customizeImage,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = customizeCoverAlpha.value
                            scaleX = customizeCoverScale.value
                            scaleY = customizeCoverScale.value
                            transformOrigin = TransformOrigin(cutoutCenterXRatio, cutoutCenterYRatio)
                        }
                        .drawWithContent {
                            val path = Path().apply {
                                addScreenCornerRect(
                                    width = size.width,
                                    height = size.height,
                                    corners = screenCornerRadius
                                )
                            }
                            clipPath(path) {
                                this@drawWithContent.drawContent()
                            }
                        },
                    contentScale = ContentScale.Crop
                )
            }

            LaunchedEffect(isCustomizeExiting) {
                if (isCustomizeExiting) {
                    // 截不到快照（OOM）时没有退场动画，只做状态还原
                    if (customizeSnapshot != null) coroutineScope {
                        launch {
                            customizeExitScale.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    500,
                                    easing = CustomizePageEasing
                                )
                            )
                        }
                        if (!isApplyingCustomize) {
                            launch {
                                customizeCoverScale.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(
                                        500,
                                        easing = CustomizePageEasing
                                    )
                                )
                            }
                            launch {
                                customizeCoverAlpha.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(
                                        400,
                                        easing = CustomizePageEasing
                                    )
                                )
                            }
                        }
                        if (!isApplyingCustomize) {
                            launch {
                                customizeExitAlpha.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        500,
                                        easing = CustomizePageEasing
                                    )
                                )
                            }
                        }
                        launch {
                            cutoutMainScale.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    500,
                                    easing = CustomizePageEasing
                                )
                            )
                        }
                    }
                    isCustomizeExiting = false
                    showCustomizePage = false
                    val exitingSnapshot = customizeSnapshot
                    val exitingCover = snapshotCoverBitmap
                    customizeSnapshot = null
                    snapshotCoverBitmap = null
                    // combinations 可能仍持有同一 snapshot 引用，共用时不 recycle
                    val keptCombSnapshots = combinations.mapNotNull { it.snapshot }.toTypedArray()
                    val keptCombBitmaps = combinations.mapNotNull { it.bitmap }.toTypedArray()
                    recycleSnapshot(
                        exitingSnapshot,
                        exitingCover,
                        WallpaperStore.currentImageBitmap(),
                        wallpaperBitmap,
                        originalWallpaperBitmap,
                        savedWallpaperBitmap,
                        *keptCombSnapshots,
                        *keptCombBitmaps,
                    )
                    recycleSnapshot(
                        exitingCover,
                        exitingSnapshot,
                        WallpaperStore.currentImageBitmap(),
                        wallpaperBitmap,
                        originalWallpaperBitmap,
                        savedWallpaperBitmap,
                        *keptCombSnapshots,
                        *keptCombBitmaps,
                    )
                    customizeCoverActive = false
                    isWindowCutoutActive = false
                    // 原搭配已恢复，forcedDark 自然接管
                    captureThemeActive = false
                    captureThemeIsDark = null
                    if (!isApplyingCustomize) {
                        // 非应用：整体还原，覆盖编辑回调改过的字段
                        wallpaperBitmap = originalWallpaperBitmap
                        wallpaperOffset = originalWallpaperOffset
                        wallpaperScale = originalWallpaperScale
                        currentCombinationIndex = originalCombinationIndex
                        val restoreIdx = originalCombinationIndex
                        val restored = originalCombination
                        if (restoreIdx in combinations.indices && restored != null) {
                            combinations = combinations.toMutableList().also {
                                it[restoreIdx] = restored
                            }
                        }
                    }
                    isApplyingCustomize = false
                    onSystemBarsChanged(false, false)
                }
            }
        }

        val detailContent: @Composable BoxScope.() -> Unit = {
            // 展开卡参数：手动硬编码，不跟随外观设置。要调效果直接改这四个数。
            val expandCardSurfaceAlphaLight = 0f
            val expandCardSurfaceAlphaDark = 0.42f
            val expandCardBlurDpLight = 16f
            val expandCardBlurDpDark = 16f
            val topOverlayId = expandedCardOverlays.lastOrNull()?.id
            expandedCardOverlays.forEach { entry ->
                val request = entry.request
                val isTop = entry.id == topOverlayId
                key(entry.id) {
                AppNexioTheme(colors = overlayPageColors) {
                    val expandCardSurfaceAlpha =
                        if (overlayEffectiveDark) expandCardSurfaceAlphaDark else expandCardSurfaceAlphaLight
                    val expandCardBlurPx = with(density) {
                        (if (overlayEffectiveDark) expandCardBlurDpDark else expandCardBlurDpLight).dp.toPx()
                    }
                    CourseExpandOverlay(
                        request = request,
                        useNativeDetailBackdrop = useNativeDetailBackdrop,
                        onDismiss = { removeExpandedCardOverlay(entry.id) },
                        onExitStart = { entry.exiting = true },
                        reopenSignal = entry.reopenSignal,
                        // 只让最上层浮层接管系统返回
                        backEnabled = isTop,
                        // 展开卡用局部变量：有壁纸=最上层（顶栏+底栏+页），无壁纸=null 退回纯色。
                        glassBackdrop = overlayGlassBackdrop,
                        glassStyle = overlayGlassStyle,
                        glassBacking = floatSolidBacking,
                        glassTintAlpha = displayAppearance.cardAlpha,
                        glassSurfaceAlpha = expandCardSurfaceAlpha,
                        glassBlurSigmaPx = expandCardBlurPx,
                        isDark = overlayEffectiveDark,
                        // 按钮玻璃在浮层之上再叠页面层，采到浮层下透出的页面内容
                        addButtonBackdrop = state.overlayGlassBackdrop,
                        // 只有最上层录进共享采样层供编辑弹窗叠采；下层用各自局部的录制层
                        recordBackdrop = if (isTop) state.expandOverlayBackdrop else null,
                        // 冲突标红按实际时间判（自定义时间优先），与录入提示同一口径
                        sectionTimes = settingsViewModel.sectionTimes.collectAsState().value,
                        // 背景已由 morph 聚合，只让当前顶层同步，避免旧层退出时覆盖新值。
                        onBackdrop = if (!isTop) null else { scale, blur, dimAlpha ->
                            if (expandedCardOverlays.lastOrNull() === entry) {
                                managePageBlurRadius.floatValue = blur * ExpandOverlayBlurDp
                                expandBackgroundScale.floatValue = if (useNativeDetailBackdrop) 1f else scale
                                expandBackgroundDimAlpha.floatValue = if (useNativeDetailBackdrop) 0f else dimAlpha
                            }
                        },
                        onReopen = {
                            entry.exiting = false
                            promoteExpandedCardOverlay(entry)
                        },
                        onEdit = { course ->
                            // 日程卡查回自己那条；课程卡为 null
                            val agenda = request.agendaOf(course.id)
                            if (agenda != null) {
                                viewModel.showEditAgendaDialog(agenda)
                            } else {
                                viewModel.showEditDialog(course)
                            }
                        },
                        onAdd = { course ->
                            val agenda = request.agendaOf(course.id)
                            if (agenda != null) {
                                // 日程详情里的加号：同一天再排一件事，时间由用户填
                                viewModel.showAddDialog(
                                    allowAgenda = true,
                                    date = runCatching { LocalDate.parse(agenda.date) }.getOrNull(),
                                )
                            } else {
                                // 详情浮层里同样给「课程 / 日程」滑块：日程默认落在卡所在的这一天
                                val addDate = runCatching {
                                    TeachingWeekReorganization.datesForTeachingWeek(
                                        LocalDate.parse(classStartTime.replace("/", "-")),
                                        request.viewingWeek,
                                        teachingWeekRules,
                                    ).getOrNull(course.dayOfWeek - 1)
                                }.getOrNull()
                                viewModel.showAddDialog(
                                    dayOfWeek = course.dayOfWeek,
                                    startSection = course.startSection,
                                    endSection = course.endSection,
                                    allowAgenda = true,
                                    date = addDate,
                                )
                            }
                        },
                        onNoteSave = { course, week, text ->
                            val agenda = request.agendaOf(course.id)
                            if (agenda != null) {
                                // 日程只有一份备注：week == null 就是它
                                if (week == null) {
                                    val updated = agenda.copy(
                                        note = text,
                                        lastModified = Clock.System.now().toEpochMilliseconds(),
                                    )
                                    viewModel.upsertAgenda(updated)
                                    expandedCardRequest = expandedCardRequest?.copy(
                                        agendas = request.agendas + (updated.id to updated)
                                    )
                                }
                            } else {
                                val updated = course.withNoteSaved(week, text)
                                viewModel.updateCourse(updated)
                                expandedCardRequest = expandedCardRequest?.let { current ->
                                    current.copy(courses = current.courses.map {
                                        if (it.id == updated.id) updated else it
                                    })
                                }
                            }
                        },
                    )
                }
                }
            }
        }
        val detailActive = expandedCardOverlays.isNotEmpty()
        val detailTouchBlocked = { expandedCardOverlays.lastOrNull()?.exiting != true }
        if (useNativeDetailBackdrop) {
            HostedOverlay(active = otherOverlayBlocking, content = floatingContent)
            // 同层按注册顺序绘制，详情始终注册在添加和编辑弹窗之前。
            HostedOverlay(
                active = detailActive,
                abovePopups = true,
                touchBlocked = detailTouchBlocked,
                content = detailContent,
            )
        } else {
            // 就地绘制共用一层，详情退场时仍由菜单等浮层阻止触摸穿透到课表。
            HostedOverlay(
                active = otherOverlayBlocking || detailActive,
                touchBlocked = { otherOverlayBlocking || detailTouchBlocked() },
            ) {
                floatingContent()
                detailContent()
            }
        }

        // 卡片形变层要压在原生导航栏之下，不能放进弹窗层
        CompositionLocalProvider(
            LocalHostOverlays provides
                    (hostNavigation?.scheduleLibraryOverlays
                        ?: LocalHostOverlays.current),
        ) {
            HostedOverlay(active = showSwitchSchedule || switchAnimRunning || switchOverlayActive) {
                // 进入遮罩归原生控件之下管，永不进弹窗层
                if (isEntryAnimating) {
                    Box(Modifier.fillMaxSize().background(Color.Black).graphicsLayer {
                        alpha = switchReturnBgScrim.value * if (isDark) 1f else 0.6f
                    })
                }
                // 切换课表：p 在卡片↔全屏之间形变；进入 p:1→0，退出 p:0→1
                if (showSwitchSchedule) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                // iOS 上 alpha=0 的图层会跳过目标快照录制，所以留 0.001
                                alpha = if (switchPreparingLayer) 0.001f else 1f
                            }
                    ) {
                        val switchShareRepository = remember { CourseRepository() }
                        CompositionLocalProvider(
                            LocalNativeDocumentChrome provides
                                    if (nativeBottomBar && !isTablet) hostNavigation?.scheduleLibraryChrome else null,
                        ) {
                            SwitchScheduleScreen(
                                onBackStart = {
                                    switchExiting = true
                                    switchPendingReverse = false
                                    switchPreparingLayer = false
                                },
                                onBack = { cardLayer, bounds ->
                                    if (!switchExiting || (switchAnimRunning && !switchAnimForward)) {
                                        return@SwitchScheduleScreen
                                    }
                                    val wasForward = switchAnimForward
                                    switchAnimForward = false
                                    switchAnimRunning = true
                                    switchAnimJob?.cancel()
                                    switchAnimJob = coroutineScope.launch {
                                        switchMainLayerJob?.join()
                                        if (scheduleChanged) {
                                            scheduleChanged = false
                                            // 主界面内容变了（换过课表），进入前截的那张整屏图作废：
                                            // 继续用会显示旧课表。清掉后回落到 Compose 图层（底栏会缺，内容是对的）。
                                            val staleShot = mainScreenShot
                                            mainScreenShot = null
                                            recycleSnapshot(staleShot)
                                            switchReloadJob?.join()
                                            switchReloadJob = null
                                            // 直接请求录制：同一帧内会先完成数据驱动的重组再录制新内容，
                                            // 省掉额外一帧等待（旧实现 withFrameNanos 只是保险）
                                            prepareMainContentLayer()
                                        }
                                        switchOverlayActive = true
                                        switchCardBounds = bounds?.takeIf {
                                            cardLayer != null && it.width > 0f && it.height > 0f
                                        }
                                        switchCardSnapshot = cardLayer
                                        switchCardBitmap = null
                                        // 固化给**下次进入**复用（进入方向不录制任何东西）
                                        if (cardLayer != null) {
                                            launch {
                                                val layerSize = cardLayer.layer.size
                                                val src = cardLayer.bounds ?: Rect(
                                                    0f,
                                                    0f,
                                                    layerSize.width.toFloat(),
                                                    layerSize.height.toFloat(),
                                                )
                                                val cardW = src.width.toInt()
                                                val cardH = src.height.toInt()
                                                val bmp = if (cardW <= 0 || cardH <= 0) {
                                                    null
                                                } else {
                                                    runCatching {
                                                        // 只把**卡片那一块**录进一张卡片大小的小图层，再转位图
                                                        retainedSwitchCardScratchLayer.record(
                                                            density,
                                                            switchLayerLayoutDirection,
                                                            IntSize(cardW, cardH),
                                                        ) {
                                                            translate(-src.left, -src.top) {
                                                                drawLayer(cardLayer.layer)
                                                            }
                                                        }
                                                        retainedSwitchCardScratchLayer.toImageBitmap()
                                                    }.getOrNull()
                                                }
                                                if (bmp != null) {
                                                    retainedSwitchCardBitmap = bmp
                                                    // 落盘：保持到下次切换课表退出为止
                                                    SwitchCardSnapshotStore.save(bmp)
                                                }
                                            }
                                        }
                                        val remainingDuration =
                                            ((1f - switchAnimProgress.value) * 540).toInt()
                                                .coerceAtLeast(1)
                                        switchAnimProgress.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(
                                                remainingDuration,
                                                easing = OobeQuartOutEasing
                                            )
                                        )
                                        showSwitchSchedule = false
                                        FeatureLog.t("切换课表", "close", "forward=$wasForward")
                                        switchOverlayActive = false
                                        switchCardSnapshot = null
                                        switchCardBitmap = null
                                        switchCardBounds = null
                                        switchAnimRunning = false
                                        // 退出动画结束：课程表页整屏图（~12MB）用完即弃。
                                        // 先断引用再回收，免得 Compose 还持有它时被释放。
                                        val spentShot = mainScreenShot
                                        mainScreenShot = null
                                        recycleSnapshot(spentShot)
                                    }
                                },
                                onScheduleChanged = {
                                    FeatureLog.t("切换课表", "schedule_changed")
                                    switchReloadJob = viewModel.reloadCourses()
                                    scheduleChanged = true
                                    // 切换页直接改 repository，须把 ScheduleViewModel 拉回一致；摘要放 IO
                                    coroutineScope.launch(ioDispatcher) {
                                        scheduleViewModel.refreshScheduleList()
                                    }
                                },
                                onScreenReady = { cardBounds ->
                                    if (!switchPendingReverse || switchExiting) {
                                        FeatureLog.t(
                                            "切换课表",
                                            "screen_ready_stale",
                                            "pending=false"
                                        )
                                    } else {
                                        switchPendingReverse = false
                                        switchAnimForward = true
                                        switchAnimRunning = true
                                        FeatureLog.t(
                                            "切换课表",
                                            "anim_enter_start",
                                            "bounds=$cardBounds"
                                        )
                                        switchAnimJob?.cancel()
                                        val cardBoundsInScreen = Rect(
                                            left = switchContentRootX + cardBounds.left,
                                            top = switchContentRootY + cardBounds.top,
                                            right = switchContentRootX + cardBounds.right,
                                            bottom = switchContentRootY + cardBounds.bottom
                                        )
                                        switchAnimJob = coroutineScope.launch {
                                            switchMainLayerJob?.join()
                                            switchAnimProgress.snapTo(1f)
                                            switchReturnBgScrim.snapTo(0.4f)
                                            switchPreparingLayer = false
                                            switchOverlayActive = true
                                            switchCardBounds = cardBoundsInScreen.takeIf {
                                                it.width > 0f && it.height > 0f
                                            }
                                            switchCardSnapshot = null
                                            // 复用上次退出固化的卡片位图 —— 进入零录制。
                                            // 卡片区域就是课表卡片本身（不含底栏），所以这张图不用管原生 chrome；
                                            // 需要底栏的是下面第三层铺满全屏的「主内容图」。
                                            switchCardBitmap = retainedSwitchCardBitmap
                                            val remainingDuration = 320
                                            val morphExitEase =
                                                CubicBezierEasing(0.3f, 0.65f, 0.35f, 1.0f)
                                            launch {
                                                switchReturnBgScrim.animateTo(
                                                    0f,
                                                    animationSpec = tween(
                                                        remainingDuration,
                                                        easing = morphExitEase
                                                    )
                                                )
                                            }
                                            switchAnimProgress.animateTo(
                                                0f,
                                                animationSpec = tween(
                                                    remainingDuration,
                                                    easing = OobeCubicOutEasing
                                                )
                                            )
                                            FeatureLog.t(
                                                "切换课表",
                                                "anim_enter_end",
                                                "p=${switchAnimProgress.value}"
                                            )
                                            switchOverlayActive = false
                                            switchCardSnapshot = null
                                            switchCardBitmap = null
                                            switchCardBounds = null
                                            switchAnimRunning = false
                                            // mainScreenShot 此处不释放：退出方向的主内容层仍要用它，否则返回快照缺顶栏/底栏。
                                        }
                                    }
                                },
                                onContentOffset = { x, y ->
                                    switchContentRootX = x
                                    switchContentRootY = y
                                },
                                pageScale = 1f,
                                onShareSchedule = { name, changed ->
                                    onShareSchedule?.invoke(name, changed)
                                },
                                isScheduleShareable = { name ->
                                    buildShareScheduleMap(switchShareRepository, name) != null
                                },
                                onSaveScheduleImage = onSaveScheduleImage,
                                initialScheduleNames = scheduleViewModel.scheduleNames.collectAsState().value,
                                initialCurrentScheduleId = scheduleViewModel.currentScheduleName.collectAsState().value,
                                initialScheduleSummaries = scheduleViewModel.scheduleSummaries.collectAsState().value
                            )
                        }
                    }
                    // 在「保留的主内容层」与目标卡片之间做形变
                    SwitchMorphOverlay(
                        active = switchOverlayActive,
                        progress = switchAnimProgress,
                        entering = switchAnimForward,
                        cardBounds = switchCardBounds,
                        cardSnapshot = switchCardSnapshot,
                        cardBitmap = switchCardBitmap,
                        // 课程表页整屏原生图（含顶栏/底栏）。**进出两个方向都用**：
                        // 上半屏仍由 Compose 图层画（顶栏要 Compose 那版），下半屏换成这张图 ——
                        // 原生底栏不管横跨底部还是右下角竖排，都落在下半这块里。
                        nativeScreenShot = mainScreenShot,
                        mainLayer = screenGraphicsLayer,
                        screenCornerRadius = screenCornerRadius,
                        isDark = isDark,
                    )
                }

            }
        }
        HostedOverlay(active = showShiftLoading || shiftLoadingActive) {
            ShiftLoadingOverlay(
                show = showShiftLoading,
                onShiftReady = {
                    if (isExitingShift) {
                        FeatureLog.shift("exit_confirmed")
                        shiftViewModel.exitShiftMode()
                        selectedTab = 0
                        coroutineScope.launch { mainTabPosition.snapTo(0) }
                    } else {
                        FeatureLog.shift("enter_confirmed")
                        shiftViewModel.enterShiftMode()
                    }
                },
                onHide = { showShiftLoading = false },
                onActivityChanged = { shiftLoadingActive = it },
            )
        }

        // 添加 / 编辑课程弹窗：必须在最上层，盖住展开大卡、详情、切换课表等所有浮层
        val showAddDialog by viewModel.showAddDialog.collectAsState()
        val addDialogEditingCourse by viewModel.editingCourse.collectAsState()
        val addDialogSelectedStart by viewModel.selectedStartSection.collectAsState()
        val addDialogSelectedEnd by viewModel.selectedEndSection.collectAsState()
        val addDialogSectionTimes by settingsViewModel.sectionTimes.collectAsState()
        val addDialogDefaultWeeks by viewModel.addDialogDefaultWeeks.collectAsState()
        val addDialogCustomTime by viewModel.addDialogCustomTime.collectAsState()
        val addDialogAllowAgenda by viewModel.addDialogAllowAgenda.collectAsState()
        val addDialogDate by viewModel.addDialogDate.collectAsState()
        val addDialogEditingAgenda by viewModel.editingAgenda.collectAsState()
        val addDialogIsEditing =
            addDialogEditingCourse != null || addDialogEditingAgenda != null
        var addDialogSamplesOverlay by remember { mutableStateOf(false) }
        if (showAddDialog) addDialogSamplesOverlay = addDialogIsEditing
        val editingSheetGlassBackdrop = rememberCombinedBackdrop(
            state.fullScreenBackdrop,
            state.expandOverlayBackdrop,
        )
        val sheetGlassBackdrop =
            if (addDialogSamplesOverlay) editingSheetGlassBackdrop else state.fullScreenBackdrop
        HostedOverlay(
            active = showAddDialog,
            abovePopups = true,
        ) {
            AddCourseDialog(
                show = showAddDialog,
                course = addDialogEditingCourse,
                selectedDay = viewModel.selectedDay.collectAsState().value,
                liquidGlassBackdrop = sheetGlassBackdrop,
                totalWeeks = totalWeeks,
                totalSections = totalSections,
                defaultStartSection = addDialogEditingCourse?.startSection ?: addDialogSelectedStart,
                defaultEndSection = addDialogEditingCourse?.endSection ?: addDialogSelectedEnd,
                defaultWeeks = addDialogDefaultWeeks,
                defaultCustomStartTime = addDialogCustomTime?.first,
                defaultCustomEndTime = addDialogCustomTime?.second,
                // 时间轴里添加时顶部才出现「课程 / 日程」滑块（见 showAddDialog 的 allowAgenda）
                showTypeSwitch = addDialogAllowAgenda,
                defaultDate = addDialogDate,
                editingAgenda = addDialogEditingAgenda,
                examCourses = viewModel.courses.collectAsState().value,
                getConflictHints = { dayOfWeek, startSection, endSection, weeks, excludeIds, startTime, endTime ->
                    viewModel.getConflictHints(
                        dayOfWeek, startSection, endSection, weeks, excludeIds.toSet(), startTime, endTime
                    )
                },
                onDismiss = { viewModel.hideDialog() },
                onConfirm = { course ->
                    // 添加时多天会连续回调多次，每次都是一条新课程；编辑只有一条、沿用原 id
                    if (addDialogEditingCourse != null) {
                        viewModel.updateCourse(course)
                        expandedCardRequest = expandedCardRequest?.let { current ->
                            current.copy(courses = current.courses.map {
                                if (it.id == course.id) course else it
                            })
                        }
                    } else {
                        viewModel.addCourse(course)
                    }
                },
                onDelete = { courseId ->
                    viewModel.deleteCourse(courseId)
                    expandedCardRequest = null
                },
                onAgendaConfirm = { item ->
                    viewModel.upsertAgenda(item)
                    // 与课程同理：浮层读的是 request 快照，不写回就还是编辑前的样子
                    expandedCardRequest = expandedCardRequest?.let { current ->
                        if (item.id !in current.agendas) return@let current
                        current.copy(
                            agendas = current.agendas + (item.id to item),
                            courses = current.courses.map { card ->
                                if (card.id == item.id) item.toExpandCourse(current.viewingWeek) else card
                            },
                        )
                    }
                },
                onAgendaDelete = { id ->
                    viewModel.deleteAgenda(id)
                    // 与删课程同一口径：卡片没了，浮层跟着收，不留一张指向已删数据的空壳
                    expandedCardRequest = null
                },
                sectionTimes = addDialogSectionTimes,
            )
        }

        // 设置页 morph 浮层：从底栏设置圆钮长成整页。
        // 圆钮可能已经不存在（设置页里切到沉浸模式）：这时 source 给 0 尺寸，
        // morph 会走「无卡片边界」分支直接关闭，不会缩回一个已经消失的位置。
        if (settingsMorphActive) {
            val exitDensity = LocalDensity.current
            val exitBlurPx = with(exitDensity) { OOBE_EXIT_BLUR_DP.dp.toPx() }
            val exitBlurSupported = remember { isRenderEffectSupported() }
            // 退场缩小时按屏幕圆角裁切，四角跟屏幕形状对齐（与 OOBE 收尾一致）
            val exitScreenCorners = rememberScreenCornerRadiiPx()
            val exitClipShape = remember(exitScreenCorners, exitDensity) {
                if (exitScreenCorners.maxRadius > 0f) exitScreenCorners.toShape(exitDensity) else null
            }
            HostedOverlay(
                active = true,
                abovePopups = true,
                touchBlocked = { !settingsMorphExiting && !settingsMorphOpening },
            ) {
                // 普通退出：复刻 OOBE 收尾 —— 缩到 0.8、叠 8dp 模糊、SinOut 淡出
                val exitClipNeeded by remember(settingsExitScaleProgress, exitClipShape) {
                    derivedStateOf { settingsExitScaleProgress.value > 0f }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = 1f - settingsExitAlphaProgress.value
                            val radius = exitBlurPx * settingsExitScaleProgress.value
                            renderEffect = if (exitBlurSupported && radius > 0.01f) {
                                BlurEffect(null, radius, radius, TileMode.Clamp)
                            } else {
                                null
                            }
                        }
                        .graphicsLayer {
                            val shrink = 1f - OOBE_EXIT_SHRINK * settingsExitScaleProgress.value
                            scaleX = shrink
                            scaleY = shrink
                        }
                        .then(
                            if (exitClipNeeded && exitClipShape != null) {
                                Modifier.clip(exitClipShape)
                            } else {
                                Modifier
                            }
                        ),
                ) {
                SettingsMorphOverlay(
                    source = settingsButtonRect ?: Rect.Zero,
                    cardSnapshot = settingsCardSnapshot,
                    started = { settingsMorphStarted },
                    onExitStart = {
                        settingsMorphExiting = true
                        settingsMorphCoversMain = false
                    },
                    onReopen = { settingsMorphExiting = false },
                    onCoveredChange = { settingsMorphCoversMain = it },
                    settingsPane = settingsPane,
                    showUpdateSettings = showUpdateSettings,
                    // 背景模糊/缩放由 morph 统一驱动，这里只把当前值写进主界面共用的普通状态
                    backgroundScale = settingsBackgroundScale,
                    backgroundBlur = settingsPageBlurRadius,
                    backgroundDim = settingsBackgroundDimAlpha,
                    onClosed = {
                        // 源圆钮还在：交给 morph 反向缩回；已经没了（设置页里切了沉浸模式）：
                        // 不缩回任何位置，按 OOBE 收尾淡出
                        val plainExit = settingsButtonRect == null
                        coroutineScope.launch {
                            if (plainExit) {
                                val fade = launch {
                                    settingsExitAlphaProgress.animateTo(
                                        1f,
                                        tween(OOBE_EXIT_MILLIS, easing = OobeSinOutEasing),
                                    )
                                }
                                val shrink = launch {
                                    settingsExitScaleProgress.animateTo(
                                        1f,
                                        tween(OOBE_EXIT_MILLIS, easing = OobeHomeSpringEasing),
                                    )
                                }
                                fade.join()
                                shrink.join()
                            }
                            settingsPressFrozen = false
                            settingsMorphActive = false
                            settingsMorphExiting = false
                            settingsMorphCoversMain = false
                            if (plainExit) settingsButtonRect = null
                            settingsCardSnapshot = null
                            // 背景进度确保归位（正常收起由 morph 动画带回，这里兜底普通退出）
                            settingsBackgroundScale.floatValue = 1f
                            settingsPageBlurRadius.floatValue = 0f
                            settingsBackgroundDimAlpha.floatValue = 0f
                            settingsExitAlphaProgress.snapTo(0f)
                            settingsExitScaleProgress.snapTo(0f)
                        }
                    },
                )
                }
            }
        }
    }
}

/**
 * 浮层里的课程卡片：长按浮层与交换飞行的第二张共用。
 *
 * 与网格卡片是同一套渲染参数，区别只在采样源（浮层采实时录制层，能录到下面的卡片）
 * 和样式档位（只压暗一档）。两边参数必须逐字段一致，否则同一门课在浮层与网格里会有色差。
 */
@Composable
private fun OverlayCourseCard(
    course: Course,
    isCurrentWeek: Boolean,
    appearance: AppearanceConfig,
    backdrop: GlassBackdrop?,
    style: SoftGlassStyle,
    solidBacking: Color?,
    isTablet: Boolean,
    /** 非空时覆盖卡片高度（长按浮层必须与浮层 Box 同高，否则视觉中心偏上） */
    customCardHeightDp: Float? = null,
) {
    CourseCard(
        course = course,
        isCurrentWeek = isCurrentWeek,
        glassBackdrop = backdrop,
        glassStyle = style,
        cardAlpha = appearance.cardAlpha,
        cardSurfaceAlpha = AppMaterialSettings.cardSurfaceAlpha(
            appearance.scheduleSurfaceAlpha(isAppDarkTheme())
        ),
        solidBackingColor = solidBacking,
        cardHeightPerSection = appearance.cardHeight,
        customCardHeightDp = customCardHeightDp,
        cardCornerRadius = appearance.cardCornerRadius,
        isTablet = isTablet,
        cardContentAlignment = appearance.cardContentAlignment,
        cardTextColor = appearance.cardTextColor,
        cardTextScale = appearance.cardTextScale,
        showClassroom = appearance.showClassroom,
        showTeacher = appearance.showTeacher,
        disablePadding = true,
        onClick = { _ -> },
    )
}

/**
 * 设置页 morph 浮层：沿用公共 [rememberMorphTransition]，从底栏设置圆钮长成整屏设置页。
 *
 * 只改进入/退出动画，页面本体仍是同一条 [SettingsRoute]；返回时缩回圆钮再撤浮层。
 */
@Composable
private fun SettingsMorphOverlay(
    source: Rect,
    cardSnapshot: TransitionLayerSnapshot?,
    /** 先停在起点卡态，宿主挂载完浮层后再放行（lambda 传递，避免宿主组合期订阅放行状态）。 */
    started: () -> Boolean,
    /** 形变开始收起：宿主据此放开浮层对下层页面的触摸阻挡。 */
    onExitStart: () -> Unit,
    /** 收起途中被源卡点击反向续开：撤回退出态，重新挡住下层触摸。 */
    onReopen: () -> Unit,
    /** 形变完全落定后通知宿主暂停绘制底层主界面。 */
    onCoveredChange: (Boolean) -> Unit,
    settingsPane: (@Composable (SettingsPaneArgs) -> Unit)?,
    showUpdateSettings: Boolean,
    backgroundScale: MutableFloatState,
    backgroundBlur: MutableFloatState,
    backgroundDim: MutableFloatState,
    onClosed: () -> Unit,
) {
    val router = LocalAppRouter.current
    val windowInfo = LocalWindowInfo.current
    val screenWidth = windowInfo.containerSize.width.toFloat()
    val screenHeight = windowInfo.containerSize.height.toFloat()
    val screenCorners = rememberScreenCornerRadiiPx()
    val isDark = isAppDarkTheme()
    // 设置页上又压了二级/三级路由时，返回必须交给 AppNavHost 逐层出栈；
    // 这里切到 embedded 关掉 morph 自己的返回处理器与跟手，否则会被它抢走穿透到设置页。
    // 子页出栈后立即把下一次返回交给设置页，退场绘制仍由路由栈负责。
    val overlaidByRoute = router.hasOverlay
    // 放行状态只在本浮层组合期读取，状态翻转不让宿主大函数跟着重组。
    val startedNow = started()
    val morph = rememberMorphTransition(
        cardLeft = source.left,
        cardTop = source.top,
        cardWidth = source.width,
        cardHeight = source.height,
        screenWidth = screenWidth,
        screenHeight = screenHeight,
        screenCornerRadius = screenCorners,
        startCornerRadiusDp = 28f,
        onBackStart = onExitStart,
        onBack = onClosed,
        onReopen = onReopen,
        embedded = overlaidByRoute,
        autoStart = startedNow,
        predictiveBackEnabled = { PredictiveBackSettings.enabled },
        hold = true,
        sourceIds = setOf(SETTINGS_BUTTON_SOURCE_ID),
        exitFade = false,
    )

    // 形变完全落定、内容全显时通知宿主暂停绘制底层主界面；退出形变自动恢复。
    // 只在协程里观察落定状态，组合期不订阅，避免落定那一帧重建浮层组合。
    val coversMain = remember(morph) {
        derivedStateOf { morph.state.value.coversScreenOpaque }
    }
    val currentOnCoveredChange by rememberUpdatedState(onCoveredChange)
    LaunchedEffect(Unit) {
        snapshotFlow { coversMain.value }.collect { currentOnCoveredChange(it) }
    }
    DisposableEffect(morph) {
        onDispose { onCoveredChange(false) }
    }

    // morph 是背景模糊/缩放的唯一驱动，宿主这几个状态只做转接（主界面模糊也读它们）；
    // 直接写普通状态，避免每帧 Animatable.snapTo 的协程切换与互斥开销。
    LaunchedEffect(morph) {
        snapshotFlow {
            Triple(morph.backgroundScale.value, morph.backgroundBlur.value, morph.state.value.bgAlpha)
        }.collect { [scale, blur, bgAlpha] ->
            backgroundScale.floatValue = scale
            backgroundBlur.floatValue = blur * 12f
            backgroundDim.floatValue = if (isDark) bgAlpha else bgAlpha.morphDimAlpha(false)
        }
    }

    val shadowDensity = LocalDensity.current
    val shadowEffectSupported = remember { isRenderEffectSupported() }
    // 投影是 10% 透明的 24dp 大半径软阴影：按半分辨率缓冲渲染再放大，视觉几乎无差，
    // 但全屏模糊缓冲像素数降到 1/4，避免动画期间整屏阴影离屏模糊拖满 RenderThread。
    val shadowResolution = if (shadowEffectSupported) 0.5f else 1f
    val shadowBlurPx = with(shadowDensity) { 24.dp.toPx() * shadowResolution }
    val shadowSpreadPx = with(shadowDensity) { 2.dp.toPx() * shadowResolution }
    // 轮廓会跟着形变变化，但阴影的笔宽和模糊半径不变，路径与矩阵也可跨帧复用。
    val shadowPath = remember { Path() }
    val shadowMatrix = remember { Matrix() }
    val shadowStroke = remember(shadowSpreadPx) { Stroke(width = shadowSpreadPx * 2f, join = StrokeJoin.Round) }
    val shadowBlur = remember(shadowEffectSupported, shadowBlurPx) {
        if (shadowEffectSupported) BlurEffect(null, shadowBlurPx, shadowBlurPx, TileMode.Clamp) else null
    }
    // 投影只看内容淡入淡出：用 derivedState 盯 shadowAlpha，阴影消失后不再逐帧触发图层与绘制。
    val shadowAlphaState = remember(morph) {
        derivedStateOf { 1f - morph.state.value.contentAlpha }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 设置圆钮投影跟随该浮层移动，原位置按钮及阴影在形变期间整体隐藏
        Canvas(
            modifier = Modifier
                .fillMaxSize(shadowResolution)
                .graphicsLayer {
                    scaleX = 1f / shadowResolution
                    scaleY = 1f / shadowResolution
                    transformOrigin = TransformOrigin(0f, 0f)
                    val shadowAlpha = shadowAlphaState.value
                    renderEffect = if (shadowAlpha > 0.001f) shadowBlur else null
                },
        ) {
            // 圆钮投影只留在起步 / 收尾：设置页内容淡入时阴影同步淡出，展开后不再整屏空模糊。
            val shadowAlpha = shadowAlphaState.value
            if (shadowAlpha <= 0.001f) return@Canvas
            val s = morph.state.value
            // 轮廓必须在整屏坐标系里按原尺寸生成：圆角半径是绝对 px，直接拿半尺寸算会放大圆角。
            val fullWidth = size.width / shadowResolution
            val fullHeight = size.height / shadowResolution
            val localOutline = morph.clipShape.createOutline(Size(fullWidth, fullHeight), layoutDirection, this)
            shadowPath.rewind()
            when (localOutline) {
                is Outline.Rectangle -> shadowPath.addRect(localOutline.rect)
                is Outline.Rounded -> shadowPath.addRoundRect(localOutline.roundRect)
                is Outline.Generic -> shadowPath.addPath(localOutline.path)
            }
            val pivotX = fullWidth * s.anchorX
            val pivotY = fullHeight * 0.5f
            shadowMatrix.apply {
                values[0] = s.scale * shadowResolution
                values[5] = s.scale * shadowResolution
                values[12] = (pivotX * (1f - s.scale) + s.translationX) * shadowResolution
                values[13] = (pivotY * (1f - s.scale) + s.translationY) * shadowResolution
            }
            shadowPath.transform(shadowMatrix)
            val shadowColor = Color.Black.copy(alpha = 0.1f * shadowAlpha)
            drawPath(shadowPath, shadowColor)
            if (shadowSpreadPx > 0f) drawPath(shadowPath, shadowColor, style = shadowStroke)
        }
        MorphOverlayPage(
            morph = morph,
            modifier = Modifier.fillMaxSize(),
            snapshot = cardSnapshot,
            sourceShape = ContinuousCapsule(),
            backgroundColor = Color.Transparent,
        ) {
            SettingsRoute(
                router = router,
                showUpdateSettings = showUpdateSettings,
                settingsPane = settingsPane,
                onBack = { morph.close() },
            )
        }
    }
}

/** 设置页普通退出：复刻 OOBE 收尾的时长、模糊与缩小比例。 */
private const val OOBE_EXIT_MILLIS = 360
private const val OOBE_EXIT_BLUR_DP = 8f
private const val OOBE_EXIT_SHRINK = 0.2f
