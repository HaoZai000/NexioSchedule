package com.haooz.chedule.ui.activities.classschedule

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.appearance.CardContentAlignment
import com.haooz.chedule.data.appearance.CardTextColor
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.i18n.SchedStr
import com.haooz.chedule.ui.components.LocalGlassRedrawSignal
import com.haooz.chedule.ui.components.SoftGlassSurface
import com.haooz.chedule.ui.components.rememberScheduleRevealState
import com.haooz.chedule.ui.components.softGlassBackdrop
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.chedule.ui.theme.CourseColors
import com.haooz.chedule.ui.theme.courseCardTextColor
import com.haooz.chedule.ui.theme.rememberCourseColors
import com.haooz.chedule.ui.theme.scheduleAccentColor
import com.haooz.chedule.ui.utils.CourseCardSource
import com.haooz.chedule.ui.utils.courseCardCapture
import com.haooz.chedule.ui.utils.courseCardNoneTierBacking
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.rememberCourseCardCapture
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.haooz.nexioui.material.LocalMaterialNoneEnabled
import com.haooz.nexioui.theme.NexioTheme

/** 落地冲击波：中心坐标 + token，触发周围课程卡涟漪。 */
data class LandRippleSpec(
    val center: Offset = Offset.Zero,
    val token: Int = 0,
)

/** 课程卡动画量惰性持有：静止卡永不实例化。 */
private class CardAnims {
    val sinkScale by lazy { Animatable(1f) }
    val rippleScale by lazy { Animatable(1f) }
}

val LocalLandRipple = compositionLocalOf { LandRippleSpec() }

/** 正在上课的课程 id 稳定容器：写 [ids] 只让读过的卡片重组。 */
@Stable
class OngoingCourseIdsState {
    var ids: Set<String> by mutableStateOf(emptySet())
}

private val DefaultOngoingCourseIds = OngoingCourseIdsState()

/** 非当前周页共用：ids 恒空且引用稳定。 */
val EmptyOngoingCourseIds = OngoingCourseIdsState()

/** 当前正在上课的课程 id；无计时器的宿主默认不高亮。 */
val LocalOngoingCourseIds = compositionLocalOf { DefaultOngoingCourseIds }

/** 描边画在卡片外沿，内缘贴卡片边界。 */
private val OngoingOutlineWidth = 2.dp

/** 日程卡左边缘实色竖条：宽度与内容让位（dp）。 */
private const val CardBarWidthDp = 3f
private const val CardBarContentInsetDp = 9f

/** 轻点后保持按压姿位的兜底时长：正常流程浮层几十毫秒就接手，超时说明展开被打断。 */
private const val PressHoldFallbackMs = 600L

/**
 * 课表课程卡。
 *
 * 两条渲染路径由采样源决定：有玻璃采样源时走「白/黑垫底 + 课程色 + 柔光玻璃」，
 * 否则退回纯色表面。无材质档不挂任何玻璃节点。
 */
@Composable
fun CourseCard(
    course: Course,
    isCurrentWeek: Boolean = true,
    isHoliday: Boolean = false,
    isCourseCancelled: Boolean = false,
    isWorkSwap: Boolean = false,
    hasMultipleCourses: Boolean = false,
    /** 本周同格课程数：>=2 表示真冲突，右下角的圆点换成数字。 */
    conflictCourseCount: Int = 0,
    softGlassSurface: SoftGlassSurface? = null,
    /**
     * 实时录制版采样源（浮层用）：采样它下面此刻画了什么，才能把课程卡一起录进来。
     * 与 [glassStyle] 配对使用，两个都非空才生效；[softGlassSurface] 优先。
     */
    glassBackdrop: GlassBackdrop? = null,
    glassStyle: SoftGlassStyle? = null,
    cardAlpha: Float = 0.12f,
    /** 有壁纸时白/黑底不透明度（卡片不透明度）。 */
    cardSurfaceAlpha: Float = 0.34f,
    /** 垫在卡片最底部的纯色；null = 不垫（网格里的卡片走默认）。 */
    solidBackingColor: Color? = null,
    cardHeightPerSection: Float = 54f,
    /** 自定义时间课显式指定高度；null 时按节次数算。 */
    customCardHeightDp: Float? = null,
    cardCornerRadius: Float = 10f,
    isTablet: Boolean = false,
    cardContentAlignment: CardContentAlignment = CardContentAlignment.CENTER_CENTER,
    cardTextColor: CardTextColor = CardTextColor.COLORFUL,
    cardTextScale: Float = 1f,
    /** 覆盖课程色：日程卡这种没有课程色板的卡用；null = 按课程自身颜色/主题派生。 */
    tintOverride: Color? = null,
    /** 卡片左内缘实色竖条的颜色；null = 不画。用卡色本身，不叠 alpha（否则被壁纸吃掉）。 */
    leftBarColor: Color? = null,
    /**
     * 时间轴视图传卡片真实起止分钟：这张卡的顶部/底部时间角标会始终显示。
     * null 时只有自定义时间课显示自己的起止时间（不再受卡片高度限制）。
     */
    timeStartMinute: Int? = null,
    timeEndMinute: Int? = null,
    /** 顶部/底部时间胶囊字号；课表页 8sp，今日页时间轴传 9sp。 */
    timeCapsuleFontSizeSp: Float = 8f,
    showClassroom: Boolean = true,
    showTeacher: Boolean = true,
    isDragging: Boolean = false,
    /** 长按后是否允许接着拖动调课；自定义时间课无处可落，传 false。 */
    dragEnabled: Boolean = true,
    disablePadding: Boolean = false,
    isDark: Boolean = isAppDarkTheme(),
    // 非 state：滑动中坐标每帧变，读取不触发重组
    touchState: ScheduleTouchState? = null,
    onClick: (anchor: Rect) -> Unit,
    onLongPressStart: (cardLeft: Float, cardTop: Float, width: Float, height: Float) -> Unit = { _, _, _, _ -> },
    /**
     * 这张卡在本视图里的绘制序（0 = 最底），只在截图注册表里用。
     * 同槽完全重合时展开浮层按它还原源界面的遮挡关系。
     */
    sourceOrder: Int = -1,
    /** 截图来源：课表页 Schedule，今日页复用这张卡时传 Today，避免跨来源抓错快照。 */
    captureSource: CourseCardSource = CourseCardSource.Schedule,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val capture = rememberCourseCardCapture(course.id, captureSource, sourceOrder)
    val sectionCount = course.endSection - course.startSection + 1
    val cardHeight = (customCardHeightDp ?: (sectionCount * cardHeightPerSection)).dp
    val glassSourceReady = softGlassSurface != null || (glassBackdrop != null && glassStyle != null)
    val materialsEnabled = !LocalMaterialNoneEnabled.current
    // 有玻璃采样源才走分层表面；无材质档由宿主/兜底垫色处理，不能并进来
    val layeredSurface = glassSourceReady
    val cornerRadius = if (isTablet) cardCornerRadius * 1.3f else cardCornerRadius
    val localDensity = LocalDensity.current
    // 滚动/翻页信号：让玻璃的采样原点按帧跟手
    val glassRedraw = LocalGlassRedrawSignal.current

    // 缩放 / 涟漪两个动画量惰性持有，静止卡不建
    val anims = remember { CardAnims() }
    var rippleAnimating by remember { mutableStateOf(false) }
    val cardBoundsPx = remember { FloatArray(4) }
    // 只缓存布局坐标，root 位置按需现算
    val cardCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    // 静止位姿：挂在变换层**外侧**，不含按压/涟漪缩放。展开形变的起点要用它，
    // 否则按住时的 0.96 缩放会被当成卡片真实位置，缩略图整体小一圈、还带偏移。
    val restCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val refreshCardBounds = {
        // 同样避开按压变换层：长按菜单/拖拽锚点要的是静止位姿
        val coords = restCoords[0] ?: cardCoords[0]
        if (coords != null && coords.isAttached) {
            val center = coords.localToRoot(Offset(coords.size.width / 2f, coords.size.height / 2f))
            cardBoundsPx[0] = center.x
            cardBoundsPx[1] = center.y
            cardBoundsPx[2] = coords.size.width.toFloat()
            cardBoundsPx[3] = coords.size.height.toFloat()
        }
    }

    var sinkPressed by remember { mutableStateOf(false) }
    var sinkActive by remember { mutableStateOf(false) }
    LaunchedEffect(sinkPressed) {
        // 首帧是非按压态，直接收摊：否则每张卡会白跑一次 spring + 两次重组
        if (!sinkPressed && !sinkActive) return@LaunchedEffect
        sinkActive = true
        anims.sinkScale.animateTo(
            targetValue = if (sinkPressed) 0.94f else 1f,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 600f),
        )
        if (!sinkPressed) sinkActive = false
    }
    // 卡片被浮层藏起来（isDragging）时收拾按压：这时它不可见，复位不会有跳变
    LaunchedEffect(isDragging) {
        if (isDragging) {
            sinkPressed = false
            sinkActive = false
            anims.sinkScale.snapTo(1f)
        }
    }

    val landRipple = LocalLandRipple.current
    val lastRippleToken = remember { mutableIntStateOf(landRipple.token) }
    if (landRipple.token != 0) {
        LaunchedEffect(landRipple.token) {
            if (landRipple.token == lastRippleToken.intValue) return@LaunchedEffect
            lastRippleToken.intValue = landRipple.token
            refreshCardBounds()
            val cx = cardBoundsPx[0]
            val cy = cardBoundsPx[1]
            if (cx == 0f && cy == 0f) return@LaunchedEffect
            val distance = hypot(cx - landRipple.center.x, cy - landRipple.center.y)
            val delayMs = if (distance < 90f) 0L else ((distance - 90f) * 0.3f).toLong().coerceAtMost(400L)
            if (delayMs > 0) delay(delayMs.milliseconds)
            rippleAnimating = true
            try {
                anims.rippleScale.animateTo(1.08f, tween(80, easing = FastOutSlowInEasing))
                anims.rippleScale.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
            } finally {
                rippleAnimating = false
            }
        }
    }

    val baseCourseColors = rememberCourseColors(course, isDark)
    // 只换「课程色」那层，文字色仍走同一套对比度推导
    val courseColors = if (tintOverride == null) {
        baseCourseColors
    } else {
        remember(tintOverride, baseCourseColors) {
            CourseColors(tintOverride, baseCourseColors.onTint)
        }
    }

    // 只订阅「本卡是否正在上课」，30 秒节拍换集合时其余卡完全 skip
    val ongoingIdsState = LocalOngoingCourseIds.current
    val isOngoing by remember(course.id, ongoingIdsState) {
        derivedStateOf { course.id in ongoingIdsState.ids }
    }
    val ongoingReveal = rememberScheduleRevealState(isOngoing && !isDragging)
    val outlineCache = remember { OutlineCache() }
    val outlineCornerRadius = cornerRadius.dp + OngoingOutlineWidth / 2f
    val accentColor = scheduleAccentColor()
    val ongoingOutlineModifier = if (isOngoing || ongoingReveal.isActive) {
        Modifier.drawWithContent {
            val progress = ongoingReveal.value
            if (progress <= 0f) {
                drawContent()
                return@drawWithContent
            }
            drawOngoingOutline(
                cache = outlineCache,
                cornerRadius = outlineCornerRadius,
                color = accentColor.copy(alpha = accentColor.alpha * progress),
            )
        }
    } else {
        Modifier
    }

    val cardSurface = rememberCourseCardSurface(
        courseTint = courseColors.tint,
        isCurrentWeek = isCurrentWeek,
        isHoliday = isHoliday,
        isCourseCancelled = isCourseCancelled,
        cardAlpha = cardAlpha,
        cardSurfaceAlpha = cardSurfaceAlpha,
        solidBackingColor = solidBackingColor,
        glassSourceReady = glassSourceReady,
        materialsEnabled = materialsEnabled,
        isDark = isDark,
    )
    val cardColor = cardSurface.tint
    val cardBacking = cardSurface.backing
    val monetCardBackground = cardSurface.color
    val useMonet = NexioTheme.isDynamicColor
    val inactiveColor =
        if (useMonet) NexioTheme.colorScheme.onSurfaceVariantActions else Color(0xFF9E9E9E)
    val textColor = remember(
        courseColors,
        useMonet,
        inactiveColor,
        monetCardBackground,
        isCurrentWeek,
        isHoliday,
        isCourseCancelled,
        glassSourceReady,
        isDark,
        cardTextColor,
    ) {
        courseCardTextColor(
            courseColors = courseColors,
            useMonet = useMonet,
            inactiveColor = inactiveColor,
            background = monetCardBackground,
            isCurrentWeek = isCurrentWeek,
            isHoliday = isHoliday,
            isCourseCancelled = isCourseCancelled,
            // 无材质档没有模糊，必须 false，否则字被提亮后落在近白底上几乎看不见
            hasBlur = glassSourceReady,
            isDark = isDark,
            cardTextColor = cardTextColor,
        )
    }

    val cardShape = remember(cornerRadius) { ContinuousRoundedRectangle(cornerRadius.dp) }
    // 静止卡不挂变换层：几十张×两页的合成层是滑动 draw 热点
    val needTransformLayer = sinkPressed || sinkActive || isDragging || rippleAnimating
    val transformModifier = if (needTransformLayer) {
        Modifier.graphicsLayer {
            val scale = anims.sinkScale.value * anims.rippleScale.value
            scaleX = scale
            scaleY = scale
            alpha = if (isDragging) 0f else 1f
        }
    } else {
        Modifier
    }

    val baseModifier = modifier
        .fillMaxWidth()
        .height(cardHeight)
        .then(
            if (disablePadding) Modifier else Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
        )
        .onGloballyPositioned { restCoords[0] = it }
        // 描边挂在变换层内侧，缩放/alpha 一起跟随
        .then(transformModifier)
        .then(ongoingOutlineModifier)
        // 只存坐标：布局期不再逐卡 localToRoot，消费点自己 refreshCardBounds
        .onGloballyPositioned { cardCoords[0] = it }
        // 截图矩形也取静止位姿：按压缩放是 graphicsLayer，层内节点的 localToRoot
        // 会把 0.94 算进去，量出来比真卡小一圈还往内缩，退场落点就偏了。
        .courseCardCapture(capture, restCoords)

    val surfaceModifier = if (layeredSurface) {
        layeringSurfaceModifier(
            baseModifier = baseModifier,
            cardShape = cardShape,
            solidBackingColor = solidBackingColor,
            // 白/黑底 + 课程色压成一次 drawRect（保留 alpha，玻璃才透得出来）
            surfaceColor = cardSurface.layerColor,
            glassModifier = rememberGlassModifier(
                materialsEnabled = materialsEnabled,
                softGlassSurface = softGlassSurface,
                glassBackdrop = glassBackdrop,
                glassStyle = glassStyle,
                cardShape = cardShape,
                cornerRadius = cornerRadius,
                coords = cardCoords,
                redraw = glassRedraw,
            ),
        )
    } else {
        val filledCardColor = remember(cardBacking, cardColor) {
            if (cardBacking != null) flattenStackedFills(cardBacking, cardColor) else cardColor
        }
        baseModifier
            .then(if (needTransformLayer) Modifier.clip(cardShape) else Modifier)
            .background(filledCardColor, cardShape)
    }

    Box(
        modifier = surfaceModifier.courseCardGesture(
            course = course,
            touchState = touchState,
            coordinates = cardCoords,
            restCoordinates = restCoords,
            bounds = cardBoundsPx,
            refreshBounds = refreshCardBounds,
            scope = scope,
            dragEnabled = dragEnabled,
            onSinkChange = { sinkPressed = it },
            onLongPressStart = onLongPressStart,
            // 反补偿：报告此刻**屏幕上那个位姿**（按压 0.94 缩过一圈），浮层第一帧
            // 直接照着它画，抬手后不会先弹大再飞。按压姿位保持到卡片被浮层藏起来，
            // 让交接那一帧尺寸完全一致；万一展开被打断（切页），超时自己松开。
            onClick = { anchor ->
                val pressScale = anims.sinkScale.value * anims.rippleScale.value
                scope.launch {
                    delay(PressHoldFallbackMs)
                    sinkPressed = false
                    anims.sinkScale.snapTo(1f)
                }
                onClick(anchor.scaledAboutCenter(pressScale))
            },
        ),
        contentAlignment = Alignment.Center,
    ) {
        val cardContent: @Composable BoxScope.() -> Unit = {
            CardContent(
                course = course,
                textColor = textColor,
                hasMultipleCourses = hasMultipleCourses,
                conflictCourseCount = conflictCourseCount,
                isTablet = isTablet,
                cardContentAlignment = cardContentAlignment,
                cardHeightDp = cardHeight.value,
                isHoliday = isHoliday,
                isWorkSwap = isWorkSwap,
                isCurrentWeek = isCurrentWeek,
                showClassroom = showClassroom,
                showTeacher = showTeacher,
                cardTextScale = cardTextScale,
                timeStartMinute = timeStartMinute,
                timeEndMinute = timeEndMinute,
                timeCapsuleFontSizeSp = timeCapsuleFontSizeSp,
                isDark = isDark,
                isCourseCancelled = isCourseCancelled,
                courseTint = courseColors.tint,
                // 左侧要让出竖条的位置，否则线压在文字上
                startPaddingDp = if (leftBarColor != null) CardBarContentInsetDp else 4f,
            )
        }
        // 实色竖条：方头、紧贴左边缘、通到底。先按卡片形状裁一层，
        // 溢出被圆角吃掉，看着就是从边缘长出来的一条直边
        if (leftBarColor != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(cardShape)
                    .drawBehind {
                        drawRect(
                            color = leftBarColor,
                            size = Size(CardBarWidthDp.dp.toPx(), size.height),
                        )
                    },
            )
        }
        if (layeredSurface) {
            // 内容单独成层：采样节点每帧失效会触发整页 draw pass
            Box(modifier = Modifier.matchParentSize().graphicsLayer { }) {
                this.cardContent()
            }
        } else {
            this.cardContent()
        }
    }
}

/** 「调」这类课程色角标的底色：课程色压到 32%，压在卡面上不抢正文。 */
private fun cardBadgeTintBackground(courseTint: Color): Color = courseTint.copy(alpha = 0.32f)

/** 课程色角标的文字色：莫奈取卡片正文色，非莫奈一律白（深色卡略降不透明度）。 */
@Composable
private fun cardBadgeTintTextColor(textColor: Color, isDark: Boolean): Color =
    if (NexioTheme.isDynamicColor) textColor
    else if (isDark) Color.White.copy(alpha = 0.8f) else Color.White

/** 卡面两层的配色结果：`tint` 是课程色那一层，`color` 是最终卡面，`backing` 是垫底。 */
internal class CourseCardSurfaceColors(
    /** 课程色那一层（本身带 alpha） */
    val tint: Color,
    /** 压平后的最终卡面（不透明）：给文字对比度和无玻璃档的纯色卡用 */
    val color: Color,
    /** 叠在玻璃之上的表面色，**保留 alpha**：不透明的话会把整块玻璃盖死 */
    val layerColor: Color,
    val backing: Color?,
)

/**
 * 卡面配色：本周用课程色、非本周/停课/调休用灰；有玻璃时再叠一层表面色。
 *
 * 网格卡、长按浮层、点开的展开卡共用同一套，展开卡才不会和它长出来的那张卡颜色对不上。
 */
@Composable
internal fun rememberCourseCardSurface(
    courseTint: Color,
    isCurrentWeek: Boolean,
    isHoliday: Boolean,
    isCourseCancelled: Boolean,
    cardAlpha: Float,
    cardSurfaceAlpha: Float,
    solidBackingColor: Color?,
    glassSourceReady: Boolean,
    materialsEnabled: Boolean,
    isDark: Boolean,
): CourseCardSurfaceColors {
    // 玻璃底自带壁纸色会把课程色压淡，有玻璃时把着色放大一档
    val effectiveAlpha = (if (glassSourceReady) cardAlpha * 1.3f else cardAlpha).coerceIn(0f, 1f)
    val useMonet = NexioTheme.isDynamicColor
    val inactiveColor =
        if (useMonet) NexioTheme.colorScheme.onSurfaceVariantActions else Color(0xFF9E9E9E)
    val tint = remember(
        courseTint,
        inactiveColor,
        isCurrentWeek,
        isHoliday,
        isCourseCancelled,
        effectiveAlpha,
    ) {
        if (isCurrentWeek && !isHoliday && !isCourseCancelled) {
            courseTint.copy(alpha = effectiveAlpha)
        } else {
            inactiveColor.copy(alpha = effectiveAlpha * 0.7f)
        }
    }
    val themeBackground = NexioTheme.colorScheme.background
    // 无壁纸时由宿主给页底色；无材质档有壁纸时自己补同值的一层
    val backing = solidBackingColor
        ?: if (!materialsEnabled) courseCardNoneTierBacking(isDark) else null
    val overlayColor = (if (isDark) Color.Black else Color.White)
        .copy(alpha = cardSurfaceAlpha.coerceIn(0f, 1f))
    val color = remember(tint, backing, themeBackground, glassSourceReady, overlayColor) {
        val base = backing?.compositeOver(themeBackground) ?: themeBackground
        val surface = tint.compositeOver(base)
        if (glassSourceReady) overlayColor.compositeOver(surface) else surface
    }
    // 玻璃之上那层表面色要和网格卡逐位一致：保留 alpha，只把两层压成一层
    val layerColor = remember(overlayColor, tint, glassSourceReady) {
        if (glassSourceReady) flattenStackedFills(overlayColor, tint) else tint
    }
    return CourseCardSurfaceColors(
        tint = tint,
        color = color,
        layerColor = layerColor,
        backing = backing,
    )
}

/** 分层表面：垫底纯色 → 柔光玻璃 → 表面色，顺序不可对调。 */
internal fun layeringSurfaceModifier(
    baseModifier: Modifier,
    cardShape: ContinuousRoundedRectangle,
    solidBackingColor: Color?,
    surfaceColor: Color,
    glassModifier: Modifier?,
): Modifier = baseModifier
    .then(
        if (solidBackingColor != null) Modifier.background(solidBackingColor, cardShape) else Modifier
    )
    .then(glassModifier ?: Modifier)
    .background(surfaceColor, cardShape)

/**
 * 柔光玻璃 modifier：静态壁纸采样优先，其次浮层用的实时录制层。
 * 无材质档或没有采样源时返回 null，调用方退回纯色。
 */
@Composable
internal fun rememberGlassModifier(
    materialsEnabled: Boolean,
    softGlassSurface: SoftGlassSurface?,
    glassBackdrop: GlassBackdrop?,
    glassStyle: SoftGlassStyle?,
    cardShape: ContinuousRoundedRectangle,
    cornerRadius: Float,
    coords: Array<LayoutCoordinates?>,
    redraw: () -> Unit,
    /** 绝对模糊 sigma(px)；null 用样式里那份 */
    blurSigmaPxOverride: Float? = null,
): Modifier? {
    if (!materialsEnabled) return null
    val density = LocalDensity.current
    val radiusPx = with(density) { cornerRadius.dp.toPx() }

    val staticModifier = remember(softGlassSurface, radiusPx, density, redraw) {
        softGlassSurface?.modifier(
            density = density,
            radiusPx = radiusPx,
            redraw = redraw,
            // 位图已与屏幕对齐，采样坐标就是窗口坐标
            origin = {
                val layout = coords[0]
                if (layout != null && layout.isAttached) {
                    layout.positionInWindow()
                } else {
                    Offset.Zero
                }
            },
        )
    }
    if (staticModifier != null || glassBackdrop == null || glassStyle == null) return staticModifier
    // 浮层走实时录制：采样它下面的真实像素，课程卡才能透过玻璃露出来
    return Modifier.softGlassBackdrop(
        backdrop = glassBackdrop,
        shape = cardShape,
        style = glassStyle,
        radiusPx = radiusPx,
        redraw = redraw,
        blurSigmaPx = blurSigmaPxOverride ?: glassStyle.smallBlurRadius,
    )
}

/**
 * 课程卡手势：只判定轻点/长按，并把长按后的指针登记给页面级 tracker。
 *
 * 不消费按下事件，避免挡住页内滚动；真拖起来后的位移由 tracker 接管。
 */
private fun Modifier.courseCardGesture(
    course: Course,
    touchState: ScheduleTouchState?,
    coordinates: Array<LayoutCoordinates?>,
    /** 静止位姿坐标（变换层外侧）：轻点展开的起点用它 */
    restCoordinates: Array<LayoutCoordinates?>,
    bounds: FloatArray,
    refreshBounds: () -> Unit,
    scope: CoroutineScope,
    dragEnabled: Boolean,
    onSinkChange: (Boolean) -> Unit,
    onLongPressStart: (Float, Float, Float, Float) -> Unit,
    onClick: (Rect) -> Unit,
): Modifier = pointerInput(course, dragEnabled) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        onSinkChange(true)
        val slop = viewConfiguration.touchSlop
        val horizontalSlop = 5.dp.toPx()
        val downRoot = rootOf(coordinates, down.position)
        var settled = false
        var tap = false

        // 计时只做一件事：确认长按并把指针交给 tracker
        val timer = scope.launch {
            delay(320.milliseconds)
            if (settled || touchState?.multiTouch == true) return@launch
            settled = true
            onSinkChange(false)
            refreshBounds()
            if (dragEnabled && touchState != null) touchState.begin(down.id, course.id, downRoot)
            onLongPressStart(bounds[0], bounds[1], bounds[2], bounds[3])
        }
        try {
            // 320ms 内抬手 = 轻点；横滑主导 / 位移超容差 = 让给翻页与滚动
            while (!settled) {
                val change = awaitPointerEvent(PointerEventPass.Final)
                    .changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    tap = (change.position - down.position).getDistance() < slop
                    break
                }
                val dx = change.position.x - down.position.x
                val dy = change.position.y - down.position.y
                if (abs(dx) > horizontalSlop && abs(dx) > abs(dy) * 1.2f) break
                if (hypot(dx, dy) > slop) break
            }
            if (!settled) {
                settled = true
                if (tap && touchState?.multiTouch != true) {
                    // 用静止位姿：抬手瞬间卡片还在按压缩放中间态，拿它当起点会小一圈。
                    // 按压状态先不松——由 onClick 的调用方保持到浮层接手，否则抬手先弹大。
                    val coords = restCoordinates[0] ?: coordinates[0]
                    val anchor = if (coords != null && coords.isAttached) {
                        val origin = coords.localToRoot(Offset.Zero)
                        Rect(origin.x, origin.y, origin.x + coords.size.width, origin.y + coords.size.height)
                    } else Rect.Zero
                    onClick(anchor)
                } else {
                    onSinkChange(false)
                }
            }
        } finally {
            timer.cancel()
        }
    }
}

/** 卡片本地坐标 → root：翻周 / 页内滚动都不会污染位移。 */
private fun rootOf(coordinates: Array<LayoutCoordinates?>, local: Offset): Offset {
    val coords = coordinates[0]
    return if (coords != null && coords.isAttached) coords.localToRoot(local) else local
}

/**
 * 以中心为基准缩一圈。按压/涟漪缩放是 graphicsLayer 绕中心做的，把静止矩形按同一
 * 中心、同一比例缩一下，就得到屏上真实看起来的那块区域。
 */
private fun Rect.scaledAboutCenter(scale: Float): Rect {
    val s = scale.coerceIn(0.5f, 1.2f)
    if (abs(s - 1f) < 0.002f) return this
    val w = width * s
    val h = height * s
    return Rect(center.x - w / 2f, center.y - h / 2f, center.x + w / 2f, center.y + h / 2f)
}

@Composable
private fun BoxScope.CardContent(
    course: Course,
    textColor: Color,
    hasMultipleCourses: Boolean,
    conflictCourseCount: Int,
    isTablet: Boolean,
    cardContentAlignment: CardContentAlignment,
    cardHeightDp: Float,
    isHoliday: Boolean,
    isWorkSwap: Boolean,
    isCurrentWeek: Boolean,
    showClassroom: Boolean,
    showTeacher: Boolean,
    cardTextScale: Float,
    timeStartMinute: Int?,
    timeEndMinute: Int?,
    timeCapsuleFontSizeSp: Float,
    isDark: Boolean,
    isCourseCancelled: Boolean,
    courseTint: Color,
    /** 左侧内容让位：给左内缘实色竖条腾位置 */
    startPaddingDp: Float = 4f,
) {
    val textScale = cardTextScale.coerceIn(0.5f, 2.0f)
    val infoFontSize = 11.sp * textScale
    val infoLineHeight = 12.sp * textScale
    val courseNameFontSize = 12.7.sp * textScale
    val courseNameLineHeight = 14.2.sp * textScale

    val effectiveShowClassroom = showClassroom && course.classroom.isNotEmpty()
    val effectiveShowTeacher = showTeacher && course.teacher.isNotEmpty()

    // 卡片高度能放下几行就几行
    val density = LocalDensity.current
    val availableHeightDp = cardHeightDp - 16f
    val courseNameLineH = with(density) { courseNameLineHeight.toDp().value }
    val infoLineH = with(density) { infoLineHeight.toDp().value }
    // 课名与地点/教师之间留一点边距，避免几行文字糊成一团（用户反馈）
    val infoGapDp = 2f
    val infoCount = (if (effectiveShowClassroom) 1 else 0) + (if (effectiveShowTeacher) 1 else 0)
    val reservedForInfo = infoCount * (infoLineH + infoGapDp)
    val nameMaxLines =
        ((availableHeightDp - reservedForInfo) / courseNameLineH).toInt().coerceAtLeast(1)

    // 课名实际占几行决定地点/教师还能换行到几行：剩余高度平分给两者，至少各留一行
    var nameLineCount by remember(course.name, courseNameFontSize, nameMaxLines) {
        mutableIntStateOf(1)
    }
    val infoMaxLines = if (infoCount == 0) {
        1
    } else {
        val leftover = availableHeightDp -
            nameLineCount.coerceIn(1, nameMaxLines) * courseNameLineH -
            infoCount * infoGapDp
        ((leftover / infoLineH).toInt() / infoCount).coerceAtLeast(1)
    }

    val textAlign = when (cardContentAlignment) {
        CardContentAlignment.TOP_START,
        CardContentAlignment.CENTER_START -> TextAlign.Start

        CardContentAlignment.TOP_CENTER,
        CardContentAlignment.CENTER_CENTER -> TextAlign.Center
    }
    val horizontalAlignment = if (textAlign == TextAlign.Center) {
        Alignment.CenterHorizontally
    } else {
        Alignment.Start
    }
    val contentAlignment = when (cardContentAlignment) {
        CardContentAlignment.TOP_START -> Alignment.TopStart
        CardContentAlignment.TOP_CENTER -> Alignment.TopCenter
        CardContentAlignment.CENTER_START -> Alignment.CenterStart
        CardContentAlignment.CENTER_CENTER -> Alignment.Center
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .align(contentAlignment)
            .padding(
                start = startPaddingDp.dp,
                end = 4.dp,
                top = 6.dp,
                bottom = 6.dp,
            ),
        horizontalAlignment = horizontalAlignment,
    ) {
        Text(
            text = course.name,
            fontSize = courseNameFontSize,
            lineHeight = courseNameLineHeight,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = textAlign,
            maxLines = nameMaxLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { nameLineCount = it.lineCount },
            modifier = Modifier.fillMaxWidth(),
        )
        if (effectiveShowClassroom) {
            Spacer(Modifier.height(infoGapDp.dp))
            Text(
                text = "@${course.classroom}",
                fontSize = infoFontSize,
                lineHeight = infoLineHeight,
                color = textColor,
                textAlign = textAlign,
                maxLines = infoMaxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (effectiveShowTeacher) {
            Spacer(Modifier.height(infoGapDp.dp))
            Text(
                text = course.teacher,
                fontSize = infoFontSize,
                lineHeight = infoLineHeight,
                color = textColor,
                textAlign = textAlign,
                maxLines = infoMaxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (conflictCourseCount >= 2) {
        // 同格真有两节课：圆点换成「这儿叠了几节」，配色与「调」角标完全一致
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(if (isTablet) 6.dp else 5.dp)
                .heightIn(min = 11.dp)
                .clip(ContinuousCapsule())
                .background(color = cardBadgeTintBackground(courseTint))
                .padding(horizontal = 3.5.dp, vertical = 0.5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = conflictCourseCount.toString(),
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                color = cardBadgeTintTextColor(textColor, isDark),
                maxLines = 1,
                softWrap = false,
            )
        }
    } else if (hasMultipleCourses) {
        // 只是别的周还有课：保持纯色圆点
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(if (isTablet) 6.dp else 5.dp)
                .size(8.dp)
                .background(color = textColor, shape = ContinuousCapsule())
        )
    }

    val badge = resolveCourseCardBadge(
        isHoliday = isHoliday,
        isCourseCancelled = isCourseCancelled,
        isWorkSwap = isWorkSwap,
        isCurrentWeek = isCurrentWeek,
    )
    if (badge != null) {
        val badgeBackground = if (badge.usesWorkSwapStyle) {
            cardBadgeTintBackground(courseTint)
        } else {
            if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.08f)
        }
        Text(
            text = badge.text,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            color = when {
                badge.usesWorkSwapStyle -> cardBadgeTintTextColor(textColor, isDark)
                isDark -> Color.White.copy(alpha = 0.4f)
                else -> Color.Black.copy(alpha = 0.4f)
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(if (isTablet) 6.dp else 5.dp)
                .clip(ContinuousRoundedRectangle(4.dp))
                .background(badgeBackground)
                .padding(horizontal = 2.dp, vertical = 1.dp),
            maxLines = 1,
            textAlign = TextAlign.End,
        )
    }

    // 自定义时间课用自己的起止时间；时间轴视图会给所有卡传真实分钟，也一并在上下显示。
    // 不再有「卡片够高才显示」的限制。
    val hasCustomTime = course.hasValidCustomTime()
    val topTimeText = if (hasCustomTime) {
        course.customStartTime
    } else {
        timeStartMinute?.let(::minuteText)
    }
    val bottomTimeText = if (hasCustomTime) {
        // 跨午夜标注「次日」，否则两个角标看着像两节课
        if (course.crossesMidnightCustomTime()) {
            SchedStr.nextDayTime(course.customEndTime ?: "")
        } else {
            course.customEndTime
        }
    } else {
        timeEndMinute?.let(::minuteText)
    }
    if (!topTimeText.isNullOrBlank()) {
        TimeCapsule(topTimeText, Alignment.TopCenter, isTablet, textColor, timeCapsuleFontSizeSp)
    }
    if (!bottomTimeText.isNullOrBlank()) {
        TimeCapsule(bottomTimeText, Alignment.BottomCenter, isTablet, textColor, timeCapsuleFontSizeSp)
    }
}

/** 卡片顶部/底部的时间胶囊：时间轴视图所有卡都显示，自定义时间课不受高度限制。 */
@Composable
private fun BoxScope.TimeCapsule(
    text: String,
    alignment: Alignment,
    isTablet: Boolean,
    textColor: Color,
    fontSizeSp: Float,
) {
    Text(
        text = text,
        fontSize = fontSizeSp.sp,
        color = textColor,
        modifier = Modifier
            .align(alignment)
            .padding(if (isTablet) 6.dp else 5.dp)
            .clip(ContinuousRoundedRectangle(4.dp))
            .background(textColor.copy(alpha = 0.1f))
            .padding(horizontal = 4.dp, vertical = 1.dp),
        maxLines = 1,
        textAlign = TextAlign.Center,
    )
}

/** 把「底下一层纯色 + 上面一层纯色」的两次 SrcOver 叠加压成一次 drawRect。 */
internal fun flattenStackedFills(bottom: Color, top: Color): Color {
    val bottomAlpha = bottom.alpha
    val topAlpha = top.alpha
    val alpha = 1f - (1f - bottomAlpha) * (1f - topAlpha)
    if (alpha <= 0f) return Color.Transparent
    val bottomWeight = bottomAlpha * (1f - topAlpha) / alpha
    val topWeight = topAlpha / alpha
    return Color(
        red = bottom.red * bottomWeight + top.red * topWeight,
        green = bottom.green * bottomWeight + top.green * topWeight,
        blue = bottom.blue * bottomWeight + top.blue * topWeight,
        alpha = alpha,
    )
}

/** 超椭圆 outline 构建昂贵：仅尺寸/圆角/布局方向变化时重建。 */
internal class OutlineCache {
    var width: Float = Float.NaN
    var height: Float = Float.NaN
    var radius: Float = Float.NaN
    var layoutDirection: LayoutDirection = LayoutDirection.Ltr
    var outline: Outline? = null
}

/** 卡片外沿的主题色描边；outline 外扩一个线宽再平移回来，内缘贴住卡片边界。 */
private fun ContentDrawScope.drawOngoingOutline(
    cache: OutlineCache,
    cornerRadius: Dp,
    color: Color,
) {
    val strokeWidthPx = OngoingOutlineWidth.toPx()
    val half = strokeWidthPx / 2f
    val sizeChanged = cache.width != size.width ||
        cache.height != size.height ||
        cache.radius != cornerRadius.value ||
        cache.layoutDirection != layoutDirection
    if (sizeChanged) {
        cache.outline = ContinuousRoundedRectangle(cornerRadius).createOutline(
            size.copy(width = size.width + strokeWidthPx, height = size.height + strokeWidthPx),
            layoutDirection,
            this,
        )
        cache.width = size.width
        cache.height = size.height
        cache.radius = cornerRadius.value
        cache.layoutDirection = layoutDirection
    }
    drawContent()
    // 形状没解出来也照常显示卡片内容，只是不描边
    cache.outline?.let { outline ->
        translate(left = -half, top = -half) {
            drawOutline(outline = outline, color = color, style = Stroke(strokeWidthPx))
        }
    }
}
