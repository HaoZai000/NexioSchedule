/**
 * 课程信息卡：展开浮层与详情弹窗共用的卡片，包含信息行、周次徽章与就地备注编辑。
 */
package com.haooz.chedule.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.appearance.CardContentAlignment
import com.haooz.chedule.data.appearance.CardTextColor
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.truncateNote
import com.haooz.chedule.i18n.AgendaStr
import com.haooz.chedule.i18n.CommonStr
import com.haooz.chedule.i18n.NoteStr
import com.haooz.chedule.i18n.SchedStr
import com.haooz.chedule.ui.activities.classschedule.layeringSurfaceModifier
import com.haooz.chedule.ui.activities.classschedule.rememberCourseCardSurface
import com.haooz.chedule.ui.activities.classschedule.rememberGlassModifier
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.chedule.ui.theme.CourseColors
import com.haooz.chedule.ui.theme.courseCardTextColor
import com.haooz.chedule.ui.theme.scheduleAccentColor
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.chedule.ui.theme.rememberCourseColors
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import com.haooz.nexioui.card.PressFeedbackType
import com.haooz.nexioui.material.LocalMaterialNoneEnabled
import com.haooz.nexioui.nativetextfield.NativeTextField
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/**
 * 展开卡的玻璃表面参数载体；着色、表面色与采样模糊由调用方按当前页面外观给出。
 */
@Immutable
internal class CourseInfoGlass(
    val softGlassSurface: SoftGlassSurface?,
    val backdrop: GlassBackdrop?,
    val style: SoftGlassStyle?,
    /** 课程色层 alpha（本周用课程色，非本周换灰） */
    val tintAlpha: Float,
    /** 玻璃之上表面色的 alpha */
    val surfaceAlpha: Float,
    /** 采样模糊 sigma（px） */
    val blurSigmaPx: Float,
    val solidBacking: Color?,
    val cornerRadius: Float,
    val isDark: Boolean,
    /** 同组课程之间是否存在时间与周次冲突 */
    val hasConflict: Boolean = false,
    val conflictAlpha: () -> Float = { 1f },
) {
    internal fun withConflict(
        value: Boolean,
        alpha: () -> Float = { 1f },
    ): CourseInfoGlass = CourseInfoGlass(
        softGlassSurface = softGlassSurface,
        backdrop = backdrop,
        style = style,
        tintAlpha = tintAlpha,
        surfaceAlpha = surfaceAlpha,
        blurSigmaPx = blurSigmaPx,
        solidBacking = solidBacking,
        cornerRadius = cornerRadius,
        isDark = isDark,
        hasConflict = value,
        conflictAlpha = alpha,
    )
}

/**
 * 课程信息卡。`glass` 非空时使用柔光玻璃表面（与长按浮层同参数），为空时用纯色表面；
 * `compact` 生成重叠展开用的窄卡，排版与课表卡片一致。
 */
@Composable
internal fun CourseInfoCard(
    course: Course,
    viewingWeek: Int,
    onNoteSave: (week: Int?, text: String) -> Unit = { _, _ -> },
    onEdit: ((Course) -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    glass: CourseInfoGlass? = null,
    compact: Boolean = false,
    compactContentAlignment: CardContentAlignment = CardContentAlignment.CENTER_CENTER,
    /** 非空时按日程展示：徽标换日期、备注只一份、不灰化。[course] 仅作版式与配色载体。 */
    agenda: AgendaItem? = null,
    /** 形变时单独缩放内容，不影响卡面、玻璃和贴边色条。 */
    contentModifier: Modifier = Modifier,
) {
    // 日程没有周次：永远按本周生效画，避免走进灰化分支
    val isCurrentWeek = agenda != null || course.isActiveInWeek(viewingWeek)
    val glassReady = glass != null &&
        (glass.softGlassSurface != null || (glass.backdrop != null && glass.style != null))
    val materialsEnabled = !LocalMaterialNoneEnabled.current
    val glassRedraw = LocalGlassRedrawSignal.current
    val glassCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    // Card 自身的裁剪、玻璃表面与左侧竖条必须用同一圆角，否则竖条在圆角处会脱离卡片轮廓。
    val cardCornerRadius = (glass?.cornerRadius ?: 20f).dp
    val glassShape = remember(cardCornerRadius) {
        ContinuousRoundedRectangle(cardCornerRadius)
    }
    val defaultCourseColors = rememberCourseColors(course, glass?.isDark ?: isAppDarkTheme())
    // 与源卡同口径取色（未设置跟强调色），展开前后不跳色；只覆盖课程色那层
    val agendaTint = if (agenda != null) {
        if (agenda.color != AgendaItem.NO_COLOR) Color(agenda.color) else scheduleAccentColor()
    } else {
        null
    }
    val courseColors = if (agendaTint == null) {
        defaultCourseColors
    } else {
        remember(agendaTint, defaultCourseColors) {
            CourseColors(agendaTint, defaultCourseColors.onTint)
        }
    }
    val glassSurfaceColors = if (glass != null) {
        rememberCourseCardSurface(
            courseTint = courseColors.tint,
            isCurrentWeek = isCurrentWeek,
            isHoliday = false,
            isCourseCancelled = false,
            cardAlpha = glass.tintAlpha,
            cardSurfaceAlpha = glass.surfaceAlpha,
            solidBackingColor = glass.solidBacking,
            glassSourceReady = glassReady,
            materialsEnabled = materialsEnabled,
            isDark = glass.isDark,
        )
    } else {
        null
    }
    val glassModifier = if (glass != null) {
        rememberGlassModifier(
            materialsEnabled = materialsEnabled,
            softGlassSurface = glass.softGlassSurface,
            glassBackdrop = glass.backdrop,
            glassStyle = glass.style,
            cardShape = glassShape,
            cornerRadius = glass.cornerRadius,
            coords = glassCoords,
            redraw = glassRedraw,
            blurSigmaPxOverride = glass.blurSigmaPx,
        )
    } else {
        null
    }
    // 卡片自带底色，文字使用与网格卡同口径的卡面对比色；详情弹窗无玻璃时走主题色。
    val useMonet = NexioTheme.isDynamicColor
    val inactiveColor =
        if (useMonet) NexioTheme.colorScheme.onSurfaceVariantActions else Color(0xFF9E9E9E)
    val cardAccent = if (glassSurfaceColors != null && glass != null) {
        if (isCurrentWeek) {
            courseCardTextColor(
                courseColors = courseColors,
                useMonet = useMonet,
                inactiveColor = inactiveColor,
                background = glassSurfaceColors.color,
                isCurrentWeek = true,
                isHoliday = false,
                isCourseCancelled = false,
                hasBlur = glassReady,
                isDark = glass.isDark,
                cardTextColor = CardTextColor.COLORFUL,
            )
        } else {
            // 展开大卡的淡化灰过淡，改用灰底高对比色，配合整卡灰化蒙层保证可读
            if (glass.isDark) Color.White.copy(alpha = 0.88f) else Color.Black.copy(alpha = 0.82f)
        }
    } else {
        NexioTheme.colorScheme.primary
    }
    // 时间用强调色，地点/教师用次要色
    val infoText = remember(course, cardAccent) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = cardAccent, fontWeight = FontWeight.Medium)) {
                append(course.timeDisplayTextLocalized())
            }
            val extras = buildList {
                if (course.classroom.isNotEmpty()) add(course.classroom)
                if (course.teacher.isNotEmpty()) add(course.teacher)
            }
            if (extras.isNotEmpty()) {
                append("｜")
                append(extras.joinToString("｜"))
            }
        }
    }
    // 日程没有周次：徽标换日期，否则「第 3 周」会让人以为跟着教学周走
    val badgeText = if (agenda != null) {
        // 不 remember：语言切换时要跟着重组
        runCatching { LocalDate.parse(agenda.date) }.getOrNull()
            ?.let { AgendaStr.monthDay(it.month.number, it.day) }
            .orEmpty()
    } else {
        course.weekTextLocalized()
    }
    val solidCardColor = if (NexioTheme.isDynamicColor) {
        NexioTheme.colorScheme.surfaceContainerHigh
    } else if (isAppDarkTheme()) {
        Color(0xFF303030)
    } else {
        Color(0xFFFFFFFF)
    }
    // 非本周展开卡叠一层灰化蒙层，压在卡面之上、内容之下
    val grayOut = glass != null && glassSurfaceColors != null && !isCurrentWeek
    val grayScrim = if (glass?.isDark == true) {
        Color.Black.copy(alpha = 0.26f)
    } else {
        Color(0xFF757575).copy(alpha = 0.22f)
    }
    // 普通日程保留贴边色条，考试由独立票签标识。
    val isExam = agenda?.exam != null
    val barColor = if (agenda != null && !isExam) courseColors.tint else null
    val barDensity = LocalDensity.current
    // 先按圆角裁一层：溢出的部分被吃掉，看着就是贴着左边缘的一条直边
    fun leftBar(widthDp: Float): Modifier {
        val color = barColor ?: return Modifier
        val widthPx = with(barDensity) { widthDp.dp.toPx() }
        return Modifier
            .clip(glassShape)
            .drawBehind {
                drawRect(
                    color = color,
                    size = Size(widthPx, size.height),
                )
            }
    }
    val denseBar = leftBar(widthDp = 3f)
    // 并排窄卡只有 84dp，线细一档
    val compactBar = leftBar(widthDp = 2f)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                // 底色与玻璃画在 Card 之外，Card 自身保持透明，点击涟漪仍由 Card 负责
                if (glassSurfaceColors != null) {
                    layeringSurfaceModifier(
                        baseModifier = Modifier,
                        cardShape = glassShape,
                        solidBackingColor = glassSurfaceColors.backing,
                        // 玻璃真正画上时才使用带 alpha 的表面层；否则退回不透明卡面
                        surfaceColor = if (glassModifier != null) {
                            glassSurfaceColors.layerColor
                        } else {
                            glassSurfaceColors.color
                        },
                        glassModifier = glassModifier,
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (grayOut) {
                    Modifier.clip(glassShape).drawWithContent {
                        drawRect(grayScrim)
                        drawContent()
                    }
                } else {
                    Modifier
                }
            )
            .onGloballyPositioned { glassCoords[0] = it },
        cornerRadius = cardCornerRadius,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.None,
        showIndication = true,
        colors = CardDefaults.defaultColors(
            color = if (glassSurfaceColors != null) Color.Transparent else solidCardColor,
            contentColor = NexioTheme.colorScheme.onSurface,
        ),
        onClick = onClick,
    ) {
        if (compact) {
            Box(modifier = Modifier.fillMaxSize().then(compactBar).then(contentModifier)) {
                OverlapCompactContent(
                    course = course,
                    // 与课表卡片同一套卡面对比色：有玻璃时提亮、降饱和（courseCardTextColor），
                    // 直接用课程色会偏深偏艳且 morph 时跳色。
                    accent = when {
                        glass != null -> cardAccent
                        isCurrentWeek -> courseColors.tint
                        else -> inactiveColor.copy(alpha = 0.55f)
                    },
                    alignment = compactContentAlignment,
                    isExam = isExam,
                )
            }
        } else {
            Column(modifier = denseBar.then(contentModifier)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 14.dp,
                            end = 14.dp,
                            top = 14.dp,
                        ),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val badgeMaxWidth = maxWidth * 0.5f
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isExam) {
                                    ExamTicket(tint = courseColors.tint)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    text = course.name,
                                    modifier = Modifier.weight(1f),
                                    style = NexioTheme.textStyles.body1.copy(fontSize = 17.sp),
                                    fontWeight = FontWeight.Medium,
                                    color = if (glass != null) {
                                        cardAccent
                                    } else {
                                        NexioTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                WeekBadge(
                                    text = badgeText,
                                    highlighted = isCurrentWeek,
                                    accent = if (glass != null) cardAccent else null,
                                    modifier = Modifier.widthIn(max = badgeMaxWidth),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = infoText,
                                modifier = Modifier.weight(1f),
                                style = NexioTheme.textStyles.body2.copy(fontSize = 14.sp),
                                color = if (glass != null) {
                                    cardAccent.copy(alpha = cardAccent.alpha * 0.8f)
                                } else {
                                    NexioTheme.colorScheme.onSurfaceVariantSummary
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (onEdit != null) {
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = CommonStr.edit(),
                                    style = NexioTheme.textStyles.body2.copy(fontSize = 14.sp),
                                    fontWeight = FontWeight.Medium,
                                    color = cardAccent,
                                    modifier = Modifier
                                        .clip(ContinuousRoundedRectangle(8.dp))
                                        .clickable { onEdit(course) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                CourseNoteBlock(
                    course = course,
                    week = viewingWeek,
                    onSave = onNoteSave,
                    // 日程只有一份备注：不显示「仅本周」，保存走 week = null
                    agendaNote = agenda?.note,
                )
            }
        }
    }
}

/**
 * 重叠并排卡的窄卡内容：课名 / 教室 / 教师，排版与对齐跟随原课表卡片，
 * 字号采用展开态尺寸，morph 前后不跳版。
 */
@Composable
private fun BoxScope.OverlapCompactContent(
    course: Course,
    accent: Color,
    alignment: CardContentAlignment,
    isExam: Boolean,
) {
    val textAlign = when (alignment) {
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
    val contentAlignment = when (alignment) {
        CardContentAlignment.TOP_START -> Alignment.TopStart
        CardContentAlignment.TOP_CENTER -> Alignment.TopCenter
        CardContentAlignment.CENTER_START -> Alignment.CenterStart
        CardContentAlignment.CENTER_CENTER -> Alignment.Center
    }
    val secondary = accent.copy(alpha = accent.alpha * 0.82f)
    val showCustomTime = course.hasValidCustomTime()
    // 有自定义时间角标时上下让位
    val contentVPad = if (showCustomTime) 22.dp else 8.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .align(contentAlignment)
            .padding(
                start = 8.dp,
                top = contentVPad,
                end = 8.dp,
                bottom = contentVPad,
            ),
        horizontalAlignment = horizontalAlignment,
    ) {
        if (isExam) {
            ExamTicket(tint = accent, compact = true)
            Spacer(Modifier.height(4.dp))
        }
        Text(
            text = course.name,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            textAlign = textAlign,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        if (course.classroom.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "@${course.classroom}",
                fontSize = 13.sp,
                color = secondary,
                textAlign = textAlign,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (course.teacher.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = course.teacher,
                fontSize = 13.sp,
                color = secondary,
                textAlign = textAlign,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    if (showCustomTime) {
        // 与原课表卡片一致的起止时间角标，跨午夜标注「次日」
        Text(
            text = course.customStartTime.orEmpty(),
            fontSize = 12.sp,
            color = accent,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 5.dp)
                .clip(ContinuousRoundedRectangle(4.dp))
                .background(accent.copy(alpha = 0.1f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        Text(
            text = if (course.crossesMidnightCustomTime()) {
                SchedStr.nextDayTime(course.customEndTime.orEmpty())
            } else {
                course.customEndTime.orEmpty()
            },
            fontSize = 12.sp,
            color = accent,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 5.dp)
                .clip(ContinuousRoundedRectangle(4.dp))
                .background(accent.copy(alpha = 0.1f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/** 写入备注：[week] 为空表示全局备注，否则覆盖对应周。 */
internal fun Course.withNoteSaved(week: Int?, text: String): Course =
    if (week == null) {
        copy(note = text)
    } else {
        val weekNotes = weekNotes.toMutableMap()
        if (text.isEmpty()) weekNotes.remove(week) else weekNotes[week] = text
        copy(weekNotes = weekNotes)
    }

/** 周次徽章：本周用强调色底，其余保持中性灰。 */
@Composable
private fun WeekBadge(
    text: String,
    highlighted: Boolean,
    /** 非空时替换主题色（展开卡使用卡面对比色） */
    accent: Color? = null,
    modifier: Modifier = Modifier,
) {
    if (text.isBlank()) return
    val accentColor = accent ?: NexioTheme.colorScheme.primary
    val idle = NexioTheme.colorScheme.onSurfaceVariantActions
    Box(
        modifier = modifier
            .clip(ContinuousRoundedRectangle(7.dp))
            .background(
                if (highlighted) accentColor.copy(alpha = 0.12f) else idle.copy(alpha = 0.08f)
            )
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = if (highlighted) FontWeight.Medium else FontWeight.Normal,
            color = if (highlighted) accentColor else idle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 空态提示与编辑输入框共用的行高，切换时高度不跳。 */
private val NoteFieldHeight = 24.dp

/**
 * 卡片底部的备注块：点击就地编辑，保存写入当前查看的这一周，右侧只挂当前周徽标。
 */
@Composable
private fun CourseNoteBlock(
    course: Course,
    week: Int,
    onSave: (week: Int?, text: String) -> Unit,
    /** 非空 = 日程卡：备注只有这一份，不按周存、不挂「仅本周」 */
    agendaNote: String? = null,
) {
    var editing by remember(course.id) { mutableStateOf(false) }
    var draft by remember(course.id) { mutableStateOf("") }
    val haptic = LocalHapticFeedback.current
    val shown = agendaNote ?: course.noteForWeek(week)

    fun commit() {
        if (!editing) return
        val text = draft.trim()
        if (text != shown) {
            // 日程没有单周备注，写回日程本身
            onSave(if (agendaNote != null) null else week, text)
        }
        editing = false
    }

    fun startEdit() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        draft = shown
        editing = true
    }

    // 浮层关闭等场景不走失焦回调，草稿在这里兜底保存
    val latestEditing by rememberUpdatedState(editing)
    val latestDraft by rememberUpdatedState(draft)
    val latestShown by rememberUpdatedState(shown)
    // 日程备注不分周：卸载兜底保存也要走 week = null
    val latestWeek by rememberUpdatedState<Int?>(if (agendaNote != null) null else week)
    val latestSave by rememberUpdatedState(onSave)
    DisposableEffect(course.id) {
        onDispose {
            if (!latestEditing) return@onDispose
            val text = latestDraft.trim()
            if (text != latestShown) {
                latestSave(latestWeek, text)
            }
        }
    }

    // 键盘 inset 通常晚于聚焦到达；撑开后把备注块再滚进可见区，避免只留白却不滚动。
    val noteBringIntoView = remember { BringIntoViewRequester() }
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    LaunchedEffect(editing, imeBottom) {
        if (editing && imeBottom > 0.dp) {
            noteBringIntoView.bringIntoView()
        }
    }

    val accent = NexioTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .bringIntoViewRequester(noteBringIntoView)
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(bottom = 14.dp)
            .clip(ContinuousRoundedRectangle(10.dp))
            .background(
                when {
                    editing -> accent.copy(alpha = 0.06f)
                    shown.isNotBlank() -> accent.copy(alpha = 0.06f)
                    else -> NexioTheme.colorScheme.onSurfaceVariantActions.copy(alpha = 0.05f)
                }
            )
            .pointerInput(editing) {
                detectTapGestures(
                    onTap = {
                        if (editing) commit() else startEdit()
                    }
                )
            }
            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
    ) {
        if (editing || shown.isBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(NoteFieldHeight),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (editing) {
                    NoteDraftField(
                        draft = draft,
                        week = week,
                        // 与导入、服务端同一上限，入口处直接截断
                        onDraftChange = { draft = it.truncateNote() },
                        onDone = { commit() },
                        onFocusLost = { commit() },
                        // 日程备注就是全部，没有「只写本周」
                        showScope = agendaNote == null,
                    )
                } else {
                    Text(
                        text = NoteStr.addNote(),
                        fontSize = 14.sp,
                        color = NexioTheme.colorScheme.onSurfaceVariantActions,
                    )
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = NoteStr.noteLabel(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = accent,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = shown,
                    fontSize = 13.sp,
                    color = NexioTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** 备注输入框：进入即聚焦，回车或失焦保存；最右侧徽标标明只写入当前周。 */
@Composable
private fun NoteDraftField(
    draft: String,
    week: Int,
    onDraftChange: (String) -> Unit,
    onDone: () -> Unit,
    onFocusLost: () -> Unit,
    /** 是否显示「仅本周」徽标 */
    showScope: Boolean = true,
) {
    var hadFocus by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NativeTextField(
            value = draft,
            onValueChange = onDraftChange,
            modifier = Modifier.weight(1f),
            hint = NoteStr.notePlaceholder(),
            textStyle = NexioTheme.textStyles.body2.copy(
                fontSize = 14.sp,
                // 固定行高，避免 body2 默认行高比外层 24dp 容器还高、把输入框撑起来
                lineHeight = 18.sp,
                color = NexioTheme.colorScheme.onSurface,
            ),
            singleLine = true,
            requestFocus = true,
            onFocusChanged = { focused ->
                if (focused) hadFocus = true else if (hadFocus) onFocusLost()
            },
            onDone = onDone,
        )
        Spacer(modifier = Modifier.width(8.dp))
        if (showScope) Text(
            text = NoteStr.scopeThisWeek(week),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = NexioTheme.colorScheme.primary,
            maxLines = 1,
            modifier = Modifier
                .clip(ContinuousCapsule())
                .background(NexioTheme.colorScheme.primary.copy(alpha = 0.12f))
                .padding(horizontal = 8.dp, vertical = 5.dp),
        )
    }
}
