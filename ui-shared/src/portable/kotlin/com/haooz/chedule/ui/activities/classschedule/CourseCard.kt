package com.haooz.chedule.ui.activities.classschedule

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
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
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.appearance.CardContentAlignment
import com.haooz.chedule.data.appearance.CardTextColor
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.i18n.SchedStr
import com.haooz.chedule.ui.components.CompactExamTicketHeight
import com.haooz.chedule.ui.components.ExamTicket
import com.haooz.chedule.ui.components.LocalGlassRedrawSignal
import com.haooz.chedule.ui.components.SoftGlassSurface
import com.haooz.chedule.ui.components.rememberScheduleRevealState
import com.haooz.chedule.ui.components.softGlassBackdrop
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.theme.CourseColors
import com.haooz.chedule.ui.theme.courseCardTextColor
import com.haooz.chedule.ui.theme.rememberCourseColors
import com.haooz.chedule.ui.theme.scheduleAccentColor
import com.haooz.chedule.ui.utils.CourseCardSource
import com.haooz.chedule.ui.utils.courseCardCapture
import com.haooz.chedule.ui.utils.courseCardNoneTierBacking
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.rememberCourseCardCapture
import com.haooz.nexioui.material.LocalMaterialNoneEnabled
import com.haooz.nexioui.pressfeedback.DefaultSinkScale
import com.haooz.nexioui.pressfeedback.DefaultSinkSpec
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.time.Duration.Companion.milliseconds

// ── 跨卡共享状态 ────────────────────────────────────────────────────────────

/** 落地冲击波：中心坐标 + token，触发周围课程卡涟漪。 */
data class LandRippleSpec(
    val center: Offset = Offset.Zero,
    val token: Int = 0,
)

val LocalLandRipple = compositionLocalOf { LandRippleSpec() }

/** 正在上课的课程 id 稳定容器：写 [ids] 只让读过它的卡片重组。 */
@Stable
class OngoingCourseIdsState {
    var ids: Set<String> by mutableStateOf(emptySet())
}

private val DefaultOngoingCourseIds = OngoingCourseIdsState()

/** 非当前周页共用：ids 恒空且引用稳定。 */
val EmptyOngoingCourseIds = OngoingCourseIdsState()

/** 当前正在上课的课程 id；无计时器的宿主默认不高亮。 */
val LocalOngoingCourseIds = compositionLocalOf { DefaultOngoingCourseIds }

/** 落点收尾后要「入场强调」的课程 id；provider lambda 让每张卡只在自己的作用域读，避免整页重组。 */
val LocalEnterEmphasisCourseIds = compositionLocalOf<() -> Set<String>> { { emptySet() } }

/** 页面级共享的文本测量器：卡片不必各自持有实例，排版缓存只留一份。未提供时退回卡片自持。 */
val LocalCardTextMeasurer = staticCompositionLocalOf<TextMeasurer?> { null }

// ── 版式常量 ────────────────────────────────────────────────────────────────

/** 正在上课描边线宽；画在卡片外沿，内缘贴卡片边界。 */
private val OngoingOutlineWidth = 2.dp

/** 日程卡左边缘实色竖条宽度（dp）。 */
private const val CardBarWidthDp = 3f

/** 轻点后保持按压姿位的兜底时长：浮层正常几十毫秒内接手，超时视为展开被打断。 */
private const val PressHoldFallbackMs = 600L

/** 卡片文字区左右内边距。 */
private val ContentPaddingH = 4.dp

/** 卡片文字区上下内边距。 */
private val ContentPaddingV = 6.dp

/** 课名与地点/教师行之间的间距。 */
private val ContentInfoGap = 2.dp

/** 文字区与时间胶囊之间的间隙：胶囊已占掉边缘间距，这里只留一点呼吸。 */
private val CapsuleTextGap = 2.dp

private val CapsulePaddingV = 1.dp
private val ExamTextPaddingV = 1.dp
private val InlineTicketMaxWidth = 42.dp

private val CourseNameFontSize = 12.7.sp
private val CourseNameLineHeight = 14.2.sp
private val CourseInfoFontSize = 11.sp
private val CourseInfoLineHeight = 12.sp

private fun capsuleLineHeight(fontSizeSp: Float) = (fontSizeSp * 1.2f).sp

/** 卡面内角标/胶囊到卡片边缘的边距（手机 / 平板）。 */
private val CardEdgePaddingPhone = 4.dp
private val CardEdgePaddingTablet = 5.dp

private fun cardEdgePadding(isTablet: Boolean) =
    if (isTablet) CardEdgePaddingTablet else CardEdgePaddingPhone

// ── 课程卡 ──────────────────────────────────────────────────────────────────

/** 课表课程卡：有玻璃采样源走分层表面，否则纯色；无材质档不挂玻璃节点。[CourseCardInnerInset] 是卡面相对布局框的 2dp 内缩，落点换算中心坐标时要扣。 */
internal val CourseCardInnerInset = 2.dp

/** 恰好容下一行课名的卡高：一行课名行高 + 上下留白 + 卡面内缩，随文字缩放与密度实测，不硬编码。 */
@Composable
internal fun courseCardOneLineHeightDp(cardTextScale: Float): Float {
    val scale = cardTextScale.coerceIn(0.5f, 2.0f)
    val nameLineH = with(LocalDensity.current) { (CourseNameLineHeight * scale).toDp().value }
    return nameLineH + ContentPaddingV.value * 2 + CourseCardInnerInset.value * 2
}

@Composable
fun CourseCard(
    course: Course,
    isCurrentWeek: Boolean = true,
    isHoliday: Boolean = false,
    isCourseCancelled: Boolean = false,
    isWorkSwap: Boolean = false,
    hasMultipleCourses: Boolean = false,
    /** 本周同格课程数：>=2 表示真冲突，右下角圆点换成数字。 */
    conflictCourseCount: Int = 0,
    softGlassSurface: SoftGlassSurface? = null,
    /**
     * 实时录制版采样源（浮层用）：采样其下方此刻的绘制内容。
     * 与 [glassStyle] 配对使用，两个都非空才生效；[softGlassSurface] 优先。
     */
    glassBackdrop: GlassBackdrop? = null,
    glassStyle: SoftGlassStyle? = null,
    cardAlpha: Float = 0.12f,
    /** 有壁纸时白/黑底不透明度（卡片不透明度）。 */
    cardSurfaceAlpha: Float = 0.34f,
    /** 垫在卡片最底部的纯色；null = 不垫。 */
    solidBackingColor: Color? = null,
    cardHeightPerSection: Float = 54f,
    /** 自定义时间课显式指定高度；null 时按节次数计算。 */
    customCardHeightDp: Float? = null,
    contentPadding: PaddingValues? = null,
    cardCornerRadius: Float = 10f,
    isTablet: Boolean = false,
    cardContentAlignment: CardContentAlignment = CardContentAlignment.CENTER_CENTER,
    cardTextColor: CardTextColor = CardTextColor.COLORFUL,
    cardTextScale: Float = 1f,
    /** 覆盖课程色（无课程色板的日程卡用）；null = 按课程自身颜色/主题派生。 */
    tintOverride: Color? = null,
    /** 卡片左内缘实色竖条颜色；null = 不画。用卡色本身，不叠 alpha。 */
    leftBarColor: Color? = null,
    /** 由原始日程判定，不从科目名或座位号猜测。 */
    isExam: Boolean = false,
    /**
     * 时间轴传入真实起止分钟；未传时只有自定义时间课显示起止时间。
     * 短考试若放不下科目和票签，会成对收起时间角标。
     */
    timeStartMinute: Int? = null,
    timeEndMinute: Int? = null,
    /** 顶部/底部时间胶囊字号；课表页 8sp，今日页时间轴 9sp。 */
    timeCapsuleFontSizeSp: Float = 8f,
    showClassroom: Boolean = true,
    showTeacher: Boolean = true,
    isDragging: Boolean = false,
    disablePadding: Boolean = false,
    isDark: Boolean = isAppDarkTheme(),
    /** 非 state：滑动中坐标每帧变化，读取不触发重组。 */
    touchState: ScheduleTouchState? = null,
    onClick: (anchor: Rect) -> Unit,
    onLongPressStart: (cardLeft: Float, cardTop: Float, width: Float, height: Float) -> Unit = { _, _, _, _ -> },
    /** 截图来源：课表页 Schedule，今日页复用传 Today，避免跨来源抓错快照。 */
    captureSource: CourseCardSource = CourseCardSource.Schedule,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val capture = rememberCourseCardCapture(course.id, captureSource)
    val sectionCount = course.endSection - course.startSection + 1
    val cardHeight = (customCardHeightDp ?: (sectionCount * cardHeightPerSection)).dp
    val glassSourceReady = softGlassSurface != null || (glassBackdrop != null && glassStyle != null)
    val materialsEnabled = !LocalMaterialNoneEnabled.current
    val cornerRadius = if (isTablet) cardCornerRadius * 1.3f else cardCornerRadius
    val glassRedraw = LocalGlassRedrawSignal.current

    // 动画量惰性持有：静止卡不实例化
    val anims = remember { CardAnims() }
    var rippleAnimating by remember { mutableStateOf(false) }
    var enterAnimating by remember { mutableStateOf(false) }

    // 静止位姿坐标挂在外侧；root 位置按需换算，避免每帧 layout 回写
    val cardBoundsPx = remember { FloatArray(4) }
    val cardCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val restCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val refreshCardBounds = remember {
        {
            val coords = restCoords[0] ?: cardCoords[0]
            if (coords != null && coords.isAttached) {
                val center = coords.localToRoot(Offset(coords.size.width / 2f, coords.size.height / 2f))
                cardBoundsPx[0] = center.x
                cardBoundsPx[1] = center.y
                cardBoundsPx[2] = coords.size.width.toFloat()
                cardBoundsPx[3] = coords.size.height.toFloat()
            }
        }
    }

    var sinkPressed by remember { mutableStateOf(false) }
    var sinkActive by remember { mutableStateOf(false) }
    // 轻点后的按压兜底任务：同一次按压只留一个，避免旧任务把新按压复位
    val pressHoldJob = remember { arrayOfNulls<Job>(1) }
    LaunchedEffect(sinkPressed) {
        // 初始帧即静止态，跳过空动画
        if (!sinkPressed && !sinkActive) return@LaunchedEffect
        sinkActive = true
        anims.sinkScale.animateTo(
            targetValue = if (sinkPressed) DefaultSinkScale else 1f,
            animationSpec = DefaultSinkSpec,
        )
        if (!sinkPressed) sinkActive = false
    }
    // 卡片被浮层藏起来时复位按压：此刻不可见，不会有视觉跳变
    LaunchedEffect(isDragging) {
        if (isDragging) {
            sinkPressed = false
            sinkActive = false
            anims.sinkScale.snapTo(1f)
        }
    }

    // 落点收尾强调：id 进集合时淡入 + 轻微放大一次
    val enterEmphasisProvider = LocalEnterEmphasisCourseIds.current
    val enterEmphasis by remember(course.id, enterEmphasisProvider) {
        derivedStateOf { course.id in enterEmphasisProvider() }
    }
    LaunchedEffect(enterEmphasis) {
        if (enterEmphasis) {
            enterAnimating = true
            try {
                anims.enterProgress.snapTo(0f)
                anims.enterProgress.animateTo(1f, tween(durationMillis = 350))
            } finally {
                enterAnimating = false
            }
        } else if (anims.enterProgress.value < 1f) {
            // 强调窗口先结束：补间走到常态，别硬切
            enterAnimating = true
            try {
                anims.enterProgress.animateTo(1f, tween(durationMillis = 120))
            } finally {
                enterAnimating = false
            }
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
            // 距冲击中心越远起跳越晚，形成扩散波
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

    // 只覆盖课程色层，文字色仍走同一套对比度推导
    val baseCourseColors = rememberCourseColors(course, isDark)
    val courseColors = if (tintOverride == null) {
        baseCourseColors
    } else {
        remember(tintOverride, baseCourseColors) {
            CourseColors(tintOverride, baseCourseColors.onTint)
        }
    }

    // 只订阅「本卡是否正在上课」，集合更新时其余卡完全 skip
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
    val useMonet = NexioTheme.isDynamicColor
    val inactiveColor = cardInactiveColor(useMonet)
    val textColor = remember(
        courseColors,
        useMonet,
        inactiveColor,
        cardSurface.color,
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
            background = cardSurface.color,
            isCurrentWeek = isCurrentWeek,
            isHoliday = isHoliday,
            isCourseCancelled = isCourseCancelled,
            // 无材质档没有模糊，提亮的文字会落在近白底上，必须按无模糊推导
            hasBlur = glassSourceReady,
            isDark = isDark,
            cardTextColor = cardTextColor,
        )
    }

    val cardShape = remember(cornerRadius) { ContinuousRoundedRectangle(cornerRadius.dp) }
    // 静止卡不挂合成层：大量卡片的常驻 graphicsLayer 是滑动 draw 热点
    val needTransformLayer = sinkPressed || sinkActive || isDragging || rippleAnimating || enterAnimating
    val transformModifier = if (needTransformLayer) {
        Modifier.graphicsLayer {
            val enter = anims.enterProgress.value
            val scale = anims.sinkScale.value * anims.rippleScale.value * (0.94f + 0.06f * enter)
            scaleX = scale
            scaleY = scale
            alpha = if (isDragging) 0f else (0.4f + 0.6f * enter)
        }
    } else {
        Modifier
    }

    val baseModifier = modifier
        .fillMaxWidth()
        .height(cardHeight)
        .then(if (disablePadding) Modifier else Modifier.padding(CourseCardInnerInset))
        .onGloballyPositioned { restCoords[0] = it }
        // 描边在变换层内侧，随缩放/alpha 一起变换
        .then(transformModifier)
        .then(ongoingOutlineModifier)
        .onGloballyPositioned { cardCoords[0] = it }
        .courseCardCapture(capture, restCoords)

    val surfaceModifier = if (glassSourceReady) {
        layeringSurfaceModifier(
            baseModifier = baseModifier,
            cardShape = cardShape,
            solidBackingColor = solidBackingColor,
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
        baseModifier
            .then(if (needTransformLayer) Modifier.clip(cardShape) else Modifier)
            .background(cardSurface.solidColor(), cardShape)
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
            onSinkChange = { pressed ->
                if (pressed) pressHoldJob[0]?.cancel()
                sinkPressed = pressed
            },
            onLongPressStart = onLongPressStart,
            // 报告含按压缩放的真实位姿，浮层首帧照此绘制；按压保持到浮层接手，超时兜底
            onClick = { anchor ->
                val pressScale = anims.sinkScale.value * anims.rippleScale.value
                pressHoldJob[0] = scope.launch {
                    delay(PressHoldFallbackMs.milliseconds)
                    sinkPressed = false
                    anims.sinkScale.snapTo(1f)
                }
                onClick(anchor.scaledAboutCenter(pressScale))
            },
        ),
        contentAlignment = Alignment.Center,
    ) {
        val innerHeight = if (disablePadding) cardHeight else cardHeight - CourseCardInnerInset * 2
        val cardContent: @Composable BoxScope.() -> Unit = {
            CardContent(
                course = course,
                textColor = textColor,
                isExam = isExam,
                contentHeight = if (contentPadding == null) innerHeight else {
                    innerHeight - contentPadding.calculateTopPadding() - contentPadding.calculateBottomPadding()
                },
                hasMultipleCourses = hasMultipleCourses,
                conflictCourseCount = conflictCourseCount,
                isTablet = isTablet,
                cardContentAlignment = cardContentAlignment,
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
            )
        }
        // 实色竖条：按卡片形状裁剪后紧贴左边缘通到底，溢出被圆角裁掉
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
        if (glassSourceReady || contentPadding != null) {
            // 内容单独成合成层，与玻璃采样节点的每帧失效隔离
            var area = Modifier.matchParentSize()
            if (contentPadding != null) area = area.padding(contentPadding)
            if (glassSourceReady) area = area.graphicsLayer { }
            Box(modifier = area) {
                this.cardContent()
            }
        } else {
            this.cardContent()
        }
    }
}

/** 按压/涟漪动画量惰性持有：静止卡不实例化。 */
private class CardAnims {
    val sinkScale by lazy { Animatable(1f) }
    val rippleScale by lazy { Animatable(1f) }
    /** 落点收尾强调的入场进度：0 → 1。 */
    val enterProgress by lazy { Animatable(1f) }
}

// ── 卡面配色与玻璃表面 ──────────────────────────────────────────────────────

/** 卡面配色结果：[tint] 课程色层，[color] 压平后的最终卡面，[backing] 垫底。 */
internal class CourseCardSurfaceColors(
    /** 课程色层（带 alpha）。 */
    val tint: Color,
    /** 压平后的最终卡面（不透明）：供文字对比度推导与无玻璃档纯色卡使用。 */
    val color: Color,
    /** 叠在玻璃之上的表面色，保留 alpha，否则会盖死玻璃。 */
    val layerColor: Color,
    val backing: Color?,
) {
    /** 无玻璃档的最终卡面：垫底色与课程色压成一次绘制。 */
    fun solidColor(): Color = backing?.let { flattenStackedFills(it, color) } ?: color
}

/** 非本周/停课/调休卡的中性色；莫奈档取主题，其余固定灰。 */
@Composable
private fun cardInactiveColor(useMonet: Boolean): Color =
    if (useMonet) NexioTheme.colorScheme.onSurfaceVariantActions else Color(0xFF9E9E9E)

/**
 * 卡面配色：本周用课程色，非本周/停课/调休用灰；有玻璃时再叠一层表面色。
 * 网格卡、长按浮层、展开卡共用，保证展开前后颜色一致。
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
    // 玻璃底自带壁纸色会压淡课程色，有玻璃时着色放大一档
    val effectiveAlpha = (if (glassSourceReady) cardAlpha * 1.3f else cardAlpha).coerceIn(0f, 1f)
    val useMonet = NexioTheme.isDynamicColor
    val inactiveColor = cardInactiveColor(useMonet)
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
        // 玻璃采样源不可用（低版本安卓缺 AGSL shader）但有壁纸时表面膜仍要铺上：
        // 否则不透明度滑杆在这些机型上只改得动特殊横带，课程卡纹丝不动
        if (glassSourceReady || backing == null) overlayColor.compositeOver(surface) else surface
    }
    // 玻璃之上的表面色须与网格卡逐位一致：保留 alpha，把两层压成一层
    val layerColor = remember(overlayColor, tint, glassSourceReady) {
        if (glassSourceReady) flattenStackedFills(overlayColor, tint) else tint
    }
    return remember(tint, color, layerColor, backing) {
        CourseCardSurfaceColors(tint = tint, color = color, layerColor = layerColor, backing = backing)
    }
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
 * 柔光玻璃 modifier：实时录制采样优先（浮层需要采到当前画面），其次静态壁纸采样。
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
    /** 绝对模糊 sigma(px)；null 用样式默认值。 */
    blurSigmaPxOverride: Float? = null,
): Modifier? {
    if (!materialsEnabled) return null
    val density = LocalDensity.current
    val radiusPx = with(density) { cornerRadius.dp.toPx() }

    if (glassBackdrop != null && glassStyle != null) {
        return Modifier.softGlassBackdrop(
            backdrop = glassBackdrop,
            shape = cardShape,
            style = glassStyle,
            radiusPx = radiusPx,
            redraw = redraw,
            blurSigmaPx = blurSigmaPxOverride ?: glassStyle.smallBlurRadius,
        )
    }

    return remember(softGlassSurface, radiusPx, density, redraw) {
        softGlassSurface?.modifier(
            density = density,
            radiusPx = radiusPx,
            redraw = redraw,
            // 位图已与屏幕对齐，采样坐标即窗口坐标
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
}

/** 把「底层纯色 + 顶层纯色」的两次 SrcOver 叠加压成一次绘制。 */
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

// ── 手势 ────────────────────────────────────────────────────────────────────

/**
 * 课程卡手势：只判定轻点/长按，并把长按后的指针登记给页面级 tracker。
 * 不消费按下事件，避免挡住页内滚动；拖动位移由 tracker 接管。
 */
@Composable
private fun Modifier.courseCardGesture(
    course: Course,
    touchState: ScheduleTouchState?,
    coordinates: Array<LayoutCoordinates?>,
    /** 静止位姿坐标（变换层外侧）：轻点展开的起点。 */
    restCoordinates: Array<LayoutCoordinates?>,
    bounds: FloatArray,
    refreshBounds: () -> Unit,
    scope: CoroutineScope,
    onSinkChange: (Boolean) -> Unit,
    onLongPressStart: (Float, Float, Float, Float) -> Unit,
    onClick: (Rect) -> Unit,
): Modifier {
    // pointerInput 只在 key 变化时重启，回调与触控状态必须走 rememberUpdatedState 才能拿到最新值
    // （翻周后同一张卡可能从非本周变成本周，touchState 会由 null 变为实例）
    val latestOnClick by rememberUpdatedState(onClick)
    val latestOnLongPressStart by rememberUpdatedState(onLongPressStart)
    val latestOnSinkChange by rememberUpdatedState(onSinkChange)
    val latestTouchState by rememberUpdatedState(touchState)
    return pointerInput(course) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            latestOnSinkChange(true)
            val slop = viewConfiguration.touchSlop
            val horizontalSlop = 5.dp.toPx()
            val downRoot = rootOf(coordinates, down.position)
            var settled = false
            var tap = false

            // 计时确认长按并把指针交给 tracker
            val timer = scope.launch {
                delay(320.milliseconds)
                if (settled || latestTouchState?.multiTouch == true) return@launch
                settled = true
                latestOnSinkChange(false)
                refreshBounds()
                latestTouchState?.begin(down.id, course.id, downRoot)
                latestOnLongPressStart(bounds[0], bounds[1], bounds[2], bounds[3])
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
                    if (tap && latestTouchState?.multiTouch != true) {
                        // 锚点取静止位姿；按压状态由 onClick 调用方保持到浮层接手
                        val coords = restCoordinates[0] ?: coordinates[0]
                        val anchor = if (coords != null && coords.isAttached) {
                            val origin = coords.localToRoot(Offset.Zero)
                            Rect(origin.x, origin.y, origin.x + coords.size.width, origin.y + coords.size.height)
                        } else Rect.Zero
                        latestOnClick(anchor)
                    } else {
                        latestOnSinkChange(false)
                    }
                }
            } finally {
                timer.cancel()
                // 手势被取消（节点重启 / 卡片移除）时也要复位按压，别停在按压缩放
                if (!settled) latestOnSinkChange(false)
            }
        }
    }
}

/** 卡片本地坐标 → root：翻周/页内滚动不污染位移。 */
private fun rootOf(coordinates: Array<LayoutCoordinates?>, local: Offset): Offset {
    val coords = coordinates[0]
    return if (coords != null && coords.isAttached) coords.localToRoot(local) else local
}

/** 以中心为基准缩放矩形，与 graphicsLayer 绕中心的缩放保持一致。 */
private fun Rect.scaledAboutCenter(scale: Float): Rect {
    val s = scale.coerceIn(0.5f, 1.2f)
    if (abs(s - 1f) < 0.002f) return this
    val w = width * s
    val h = height * s
    return Rect(center.x - w / 2f, center.y - h / 2f, center.x + w / 2f, center.y + h / 2f)
}

// ── 卡面内容 ────────────────────────────────────────────────────────────────

/**
 * 卡面文字与时间胶囊的排版度量。
 *
 * 胶囊显隐判定（[CardContent]）与文字区行数分配（[CardTextColumn]）共用同一份，
 * 改字号或间距只改这里，两处不会漂移。
 */
private class CardTextMetrics(
    val nameFontSize: TextUnit,
    val nameLineHeight: TextUnit,
    val infoFontSize: TextUnit,
    val infoLineHeight: TextUnit,
    val nameLineHeightDp: Dp,
    val infoLineHeightDp: Dp,
    /** 胶囊含到卡边的间距在内的整高。 */
    val capsuleHeight: Dp,
)

@Composable
private fun rememberCardTextMetrics(
    cardTextScale: Float,
    capsuleFontSizeSp: Float,
    isTablet: Boolean,
): CardTextMetrics {
    val density = LocalDensity.current
    return remember(density, cardTextScale, capsuleFontSizeSp, isTablet) {
        val scale = cardTextScale.coerceIn(0.5f, 2.0f)
        with(density) {
            CardTextMetrics(
                nameFontSize = CourseNameFontSize * scale,
                nameLineHeight = CourseNameLineHeight * scale,
                infoFontSize = CourseInfoFontSize * scale,
                infoLineHeight = CourseInfoLineHeight * scale,
                nameLineHeightDp = (CourseNameLineHeight * scale).toDp(),
                infoLineHeightDp = (CourseInfoLineHeight * scale).toDp(),
                capsuleHeight = cardEdgePadding(isTablet) + CapsulePaddingV * 2 +
                    capsuleLineHeight(capsuleFontSizeSp).toDp(),
            )
        }
    }
}

/** 卡面内容：文字区 + 冲突指示 + 状态角标 + 起止时间胶囊。 */
@Composable
private fun BoxScope.CardContent(
    course: Course,
    textColor: Color,
    isExam: Boolean,
    contentHeight: Dp,
    hasMultipleCourses: Boolean,
    conflictCourseCount: Int,
    isTablet: Boolean,
    cardContentAlignment: CardContentAlignment,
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
) {
    // 自定义时间课用自己的起止时间；时间轴视图给所有卡传真实分钟
    val hasCustomTime = course.hasValidCustomTime()
    val topTimeText = if (hasCustomTime) {
        course.customStartTime
    } else {
        timeStartMinute?.let(::minuteText)
    }
    val bottomTimeText = if (hasCustomTime) {
        // 跨午夜标注「次日」，避免两个角标被误读为两节课
        if (course.crossesMidnightCustomTime()) {
            SchedStr.nextDayTime(course.customEndTime ?: "")
        } else {
            course.customEndTime
        }
    } else {
        timeEndMinute?.let(::minuteText)
    }

    val metrics = rememberCardTextMetrics(cardTextScale, timeCapsuleFontSizeSp, isTablet)
    val hasTopTime = !topTimeText.isNullOrBlank()
    val hasBottomTime = !bottomTimeText.isNullOrBlank()
    val hasClassroom = showClassroom && course.classroom.isNotEmpty()
    val hasTeacher = showTeacher && course.teacher.isNotEmpty()

    // 放不下正文就成对收起胶囊：阈值与文字区行数分配同源（见 CardTextMetrics）
    val showTimes = if (isExam) {
        // 短考试先保住票签和一行科目
        contentHeight >= (metrics.capsuleHeight + ExamTextPaddingV) * 2 +
            (CompactExamTicketHeight + ContentInfoGap + metrics.nameLineHeightDp)
    } else {
        // 徽标占位后课名/地点/教师仍须各容得下一行，否则收起徽标，避免挤掉正文
        val capsuleCount = (if (hasTopTime) 1 else 0) + (if (hasBottomTime) 1 else 0)
        val topPad = if (hasTopTime) CapsuleTextGap else ContentPaddingV
        val bottomPad = if (hasBottomTime) CapsuleTextGap else ContentPaddingV
        val needed = metrics.nameLineHeightDp +
            (if (hasClassroom) ContentInfoGap + metrics.infoLineHeightDp else 0.dp) +
            (if (hasTeacher) ContentInfoGap + metrics.infoLineHeightDp else 0.dp)
        contentHeight - metrics.capsuleHeight * capsuleCount - topPad - bottomPad >= needed
    }
    val topCapsule = topTimeText?.takeIf { showTimes && it.isNotBlank() }
    val bottomCapsule = bottomTimeText?.takeIf { showTimes && it.isNotBlank() }

    Column(modifier = Modifier.matchParentSize()) {
        if (topCapsule != null) {
            TimeCapsule(
                text = topCapsule,
                textColor = textColor,
                fontSizeSp = timeCapsuleFontSizeSp,
                isTablet = isTablet,
                isTopEdge = true,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            CardTextColumn(
                course = course,
                textColor = textColor,
                metrics = metrics,
                cardContentAlignment = cardContentAlignment,
                showClassroom = showClassroom,
                showTeacher = showTeacher,
                examTint = if (isExam) courseTint else null,
                hasTopCapsule = topCapsule != null,
                hasBottomCapsule = bottomCapsule != null,
            )
        }
        if (bottomCapsule != null) {
            TimeCapsule(
                text = bottomCapsule,
                textColor = textColor,
                fontSizeSp = timeCapsuleFontSizeSp,
                isTablet = isTablet,
                isTopEdge = false,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }

    ConflictIndicator(
        conflictCourseCount = conflictCourseCount,
        hasMultipleCourses = hasMultipleCourses,
        courseTint = courseTint,
        textColor = textColor,
        isDark = isDark,
        isTablet = isTablet,
    )

    val badge = resolveCourseCardBadge(
        isHoliday = isHoliday,
        isCourseCancelled = isCourseCancelled,
        isWorkSwap = isWorkSwap,
        isCurrentWeek = isCurrentWeek,
    )
    if (badge != null) {
        StatusBadge(
            badge = badge,
            courseTint = courseTint,
            textColor = textColor,
            isDark = isDark,
            isTablet = isTablet,
        )
    }
}

/**
 * 文字区：课名 + 地点 + 教师，按可用高度分配行数。
 *
 * 可用高度取父布局实测值（已扣除胶囊占位）。课名行数在组合期用 [rememberTextMeasurer]
 * 同步量出，与真实 Text 同字体、同宽、同 maxLines，首帧即最终排版。
 */
@Composable
private fun CardTextColumn(
    course: Course,
    textColor: Color,
    metrics: CardTextMetrics,
    cardContentAlignment: CardContentAlignment,
    showClassroom: Boolean,
    showTeacher: Boolean,
    examTint: Color?,
    hasTopCapsule: Boolean,
    hasBottomCapsule: Boolean,
) {
    val effectiveShowClassroom = showClassroom && course.classroom.isNotEmpty()
    val effectiveShowTeacher = showTeacher && course.teacher.isNotEmpty()

    // 短考试收起胶囊后，最小 22dp 卡扣除内缩和留白还剩 16dp
    val topPad = if (examTint != null) ExamTextPaddingV else if (hasTopCapsule) CapsuleTextGap else ContentPaddingV
    val bottomPad = if (examTint != null) ExamTextPaddingV else if (hasBottomCapsule) CapsuleTextGap else ContentPaddingV

    val density = LocalDensity.current
    val nameLineH = metrics.nameLineHeightDp.value
    val infoLineH = metrics.infoLineHeightDp.value
    val infoGapDp = ContentInfoGap.value
    val requestedInfoCount = (if (effectiveShowClassroom) 1 else 0) + (if (effectiveShowTeacher) 1 else 0)

    val sharedMeasurer = LocalCardTextMeasurer.current
    val measurer = sharedMeasurer ?: rememberTextMeasurer(cacheSize = 1)
    val baseTextStyle = LocalTextStyle.current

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
    // 文字在可用区域内的垂直排布与原对齐一致
    val verticalArrangement = when (cardContentAlignment) {
        CardContentAlignment.TOP_START,
        CardContentAlignment.TOP_CENTER -> Arrangement.Top

        CardContentAlignment.CENTER_START,
        CardContentAlignment.CENTER_CENTER -> Arrangement.Center
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        val sidePad = if (examTint != null && maxWidth < 64.dp) 2.dp else ContentPaddingH
        val textWidth = maxWidth - sidePad * 2
        val textHeight = maxHeight - topPad - bottomPad
        val ticketGap = if (hasTopCapsule || hasBottomCapsule) ContentInfoGap else 1.dp
        val ticketRowHeight = CompactExamTicketHeight + ticketGap
        val ticketAbove = examTint != null && textWidth >= 30.dp && textHeight >= ticketRowHeight + metrics.nameLineHeightDp
        // 极短的宽卡可以并排，窄列则把整行留给科目，不让票签挤掉标题。
        val ticketInline = examTint != null && !ticketAbove && textHeight >= CompactExamTicketHeight &&
            textWidth >= InlineTicketMaxWidth + ContentPaddingH + with(density) { metrics.nameFontSize.toDp() * 3 }
        val availableHeightDp = textHeight.value - if (ticketAbove) ticketRowHeight.value else 0f
        // 先保课名一行，再按整行依次容纳地点/教师：放得下才渲染，避免空间够却提前省略、
        // 或空间不够仍硬塞导致末行被截半。考试与自定义课同一口径。
        val infoCount = when {
            ticketInline -> 0
            else -> ((availableHeightDp - nameLineH) / (infoLineH + infoGapDp))
                .toInt().coerceIn(0, requestedInfoCount)
        }
        val reservedForInfo = infoCount * (infoLineH + infoGapDp)
        val nameMaxLines = if (ticketInline) 1 else
            ((availableHeightDp - reservedForInfo) / nameLineH).toInt().coerceAtLeast(1)
        // 与真实 Text 完全同宽：Box 最大宽减去 Column 左右 padding（按布局同款取整）
        val textWidthPx = constraints.maxWidth - with(density) { sidePad.roundToPx() * 2 }
        val nameLineCount = remember(
            measurer,
            course.name,
            metrics.nameFontSize,
            metrics.nameLineHeight,
            nameMaxLines,
            textWidthPx,
            baseTextStyle,
        ) {
            if (textWidthPx <= 0) {
                1
            } else {
                measurer.measure(
                    text = course.name,
                    style = baseTextStyle.merge(
                        fontSize = metrics.nameFontSize,
                        lineHeight = metrics.nameLineHeight,
                        fontWeight = FontWeight.Bold,
                    ),
                    constraints = Constraints.fixedWidth(textWidthPx),
                    maxLines = nameMaxLines,
                    overflow = TextOverflow.Ellipsis,
                ).lineCount
            }
        }
        // 课名实占行数确定后，剩余高度平分给地点/教师，至少各一行
        val infoMaxLines = if (infoCount == 0) {
            1
        } else {
            val leftover = availableHeightDp -
                nameLineCount.coerceIn(1, nameMaxLines) * nameLineH -
                infoCount * infoGapDp
            ((leftover / infoLineH).toInt() / infoCount).coerceAtLeast(1)
        }

        @Composable
        fun Subject(modifier: Modifier) {
            Text(
                text = course.name,
                fontSize = metrics.nameFontSize,
                lineHeight = metrics.nameLineHeight,
                fontWeight = FontWeight.Bold,
                color = textColor,
                textAlign = textAlign,
                maxLines = nameMaxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = modifier,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = sidePad, end = sidePad, top = topPad, bottom = bottomPad),
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment,
        ) {
            if (examTint != null && ticketAbove) {
                ExamTicket(tint = examTint, compact = true)
                Spacer(Modifier.height(ticketGap))
            }
            if (examTint != null && ticketInline) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(ContentPaddingH),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ExamTicket(tint = examTint, compact = true, modifier = Modifier.widthIn(max = InlineTicketMaxWidth))
                    Subject(Modifier.weight(1f, fill = false))
                }
            } else {
                Subject(Modifier.fillMaxWidth())
            }
            if (effectiveShowClassroom && infoCount > 0) {
                Spacer(Modifier.height(ContentInfoGap))
                Text(
                    text = "@${course.classroom}",
                    fontSize = metrics.infoFontSize,
                    lineHeight = metrics.infoLineHeight,
                    color = textColor,
                    textAlign = textAlign,
                    maxLines = infoMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (effectiveShowTeacher && infoCount == requestedInfoCount) {
                Spacer(Modifier.height(ContentInfoGap))
                Text(
                    text = course.teacher,
                    fontSize = metrics.infoFontSize,
                    lineHeight = metrics.infoLineHeight,
                    color = textColor,
                    textAlign = textAlign,
                    maxLines = infoMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** 右下角冲突指示：同格真冲突显示数量胶囊，仅其他周有课显示纯色圆点。 */
@Composable
private fun BoxScope.ConflictIndicator(
    conflictCourseCount: Int,
    hasMultipleCourses: Boolean,
    courseTint: Color,
    textColor: Color,
    isDark: Boolean,
    isTablet: Boolean,
) {
    if (conflictCourseCount >= 2) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(cardEdgePadding(isTablet))
                .heightIn(min = 11.dp)
                .clip(ContinuousCapsule())
                .background(color = cardBadgeTintBackground(courseTint))
                .padding(horizontal = 3.5.dp, vertical = 0.5.dp),
            contentAlignment = Alignment.Center,
        ) {
            BadgeText(
                text = conflictCourseCount.toString(),
                color = cardBadgeTintTextColor(textColor, isDark),
            )
        }
    } else if (hasMultipleCourses) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(cardEdgePadding(isTablet))
                .size(8.dp)
                .background(color = textColor, shape = ContinuousCapsule())
        )
    }
}

/** 右上角状态角标（休/调）；单字用正圆，多字符语言退回胶囊。 */
@Composable
private fun BoxScope.StatusBadge(
    badge: CourseCardBadge,
    courseTint: Color,
    textColor: Color,
    isDark: Boolean,
    isTablet: Boolean,
) {
    val badgeBackground = if (badge.usesWorkSwapStyle) {
        cardBadgeTintBackground(courseTint)
    } else {
        if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.08f)
    }
    val badgeTextColor = when {
        badge.usesWorkSwapStyle -> cardBadgeTintTextColor(textColor, isDark)
        isDark -> Color.White.copy(alpha = 0.4f)
        else -> Color.Black.copy(alpha = 0.4f)
    }

    if (badge.text.length == 1) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(cardEdgePadding(isTablet))
                .size(if (isTablet) 15.dp else 14.dp)
                .clip(ContinuousCapsule())
                .background(badgeBackground),
            contentAlignment = Alignment.Center,
        ) {
            BadgeText(text = badge.text, color = badgeTextColor)
        }
        return
    }

    Text(
        text = badge.text,
        fontSize = BadgeFontSize,
        fontWeight = FontWeight.Medium,
        color = badgeTextColor,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(cardEdgePadding(isTablet))
            .clip(ContinuousCapsule())
            .background(badgeBackground)
            .padding(horizontal = 3.dp, vertical = 1.dp),
        maxLines = 1,
        textAlign = TextAlign.End,
    )
}

private val BadgeFontSize = 9.sp

/** 角标/指示统一字号与字重：单行不换行。 */
@Composable
private fun BadgeText(text: String, color: Color) {
    Text(
        text = text,
        fontSize = BadgeFontSize,
        fontWeight = FontWeight.Medium,
        color = color,
        maxLines = 1,
        softWrap = false,
    )
}

/**
 * 顶部/底部时间胶囊。由调用方放进垂直布局并提供定位 modifier，因此占据真实高度；
 * 只保留到卡片边缘一侧的间距，与文字的间隙交给文字区内边距。
 */
@Composable
private fun TimeCapsule(
    text: String,
    textColor: Color,
    fontSizeSp: Float,
    isTablet: Boolean,
    isTopEdge: Boolean,
    modifier: Modifier = Modifier,
) {
    val edge = cardEdgePadding(isTablet)
    Text(
        text = text,
        fontSize = fontSizeSp.sp,
        // 显式行高：胶囊高度可控，不随平台字体默认行高膨胀
        lineHeight = capsuleLineHeight(fontSizeSp),
        color = textColor,
        modifier = modifier
            .padding(
                top = if (isTopEdge) edge else 0.dp,
                bottom = if (isTopEdge) 0.dp else edge,
            )
            .clip(ContinuousRoundedRectangle(4.dp))
            .background(textColor.copy(alpha = 0.1f))
            .padding(horizontal = 4.dp, vertical = CapsulePaddingV),
        maxLines = 1,
        textAlign = TextAlign.Center,
    )
}

/** 课程色角标底色：课程色压到 32%，不抢正文。 */
private fun cardBadgeTintBackground(courseTint: Color): Color = courseTint.copy(alpha = 0.32f)

/** 课程色角标文字色：莫奈取卡片正文色，非莫奈一律白（深色略降不透明度）。 */
@Composable
private fun cardBadgeTintTextColor(textColor: Color, isDark: Boolean): Color =
    if (NexioTheme.isDynamicColor) textColor
    else if (isDark) Color.White.copy(alpha = 0.8f) else Color.White

// ── 正在上课描边 ────────────────────────────────────────────────────────────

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
    // 形状未解出时照常显示内容，只是不描边
    cache.outline?.let { outline ->
        translate(left = -half, top = -half) {
            drawOutline(outline = outline, color = color, style = Stroke(strokeWidthPx))
        }
    }
}
