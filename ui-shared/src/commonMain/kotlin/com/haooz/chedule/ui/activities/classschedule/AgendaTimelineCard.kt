package com.haooz.chedule.ui.activities.classschedule

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.appearance.CardContentAlignment
import com.haooz.chedule.data.appearance.CardTextColor
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.ui.components.SoftGlassSurface
import com.haooz.chedule.ui.theme.scheduleAccentColor
import com.haooz.chedule.ui.utils.CourseCardSource
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.glass.SoftGlassStyle

/**
 * 时间轴上的日程卡：直接复用课表那张 `CourseCard`，版式 / 玻璃 / 配色全部同源。
 *
 * 差别只有三点：颜色取日程自己的 `color`（未设置跟随强调色）、左内缘多一道实色竖条、
 * 不参与拖拽（日程是真实日期，没有「挪到别的周」）。
 * 术语对照：课程卡的教室位放 [AgendaItem.location]，教师位放 [AgendaItem.note]。
 */
@Composable
internal fun AgendaTimelineCard(
    item: AgendaItem,
    startMinute: Int,
    endMinute: Int,
    isDark: Boolean,
    cardCornerRadius: Float,
    /** 卡片高度：由分钟差算出，与课程卡共用 `customCardHeightDp` */
    cardHeightDp: Float,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false,
    softGlassSurface: SoftGlassSurface? = null,
    glassBackdrop: GlassBackdrop? = null,
    glassStyle: SoftGlassStyle? = null,
    cardAlpha: Float = 0.12f,
    cardSurfaceAlpha: Float = 0.34f,
    solidBackingColor: Color? = null,
    cardContentAlignment: CardContentAlignment = CardContentAlignment.CENTER_CENTER,
    cardTextColor: CardTextColor = CardTextColor.COLORFUL,
    cardTextScale: Float = 1f,
    /** 对应课程卡的地点 / 备注开关 */
    showLocation: Boolean = true,
    showNote: Boolean = true,
    captureSource: CourseCardSource = CourseCardSource.Schedule,
    sourceOrder: Int = -1,
    onClick: (Rect) -> Unit,
) {
    val cardModel = remember(item) { item.toCardCourse() }
    val tint = if (item.color != AgendaItem.NO_COLOR) Color(item.color) else scheduleAccentColor()

    CourseCard(
        modifier = modifier,
        course = cardModel,
        // 日程没有周次：永远按「本周生效」画
        isCurrentWeek = true,
        customCardHeightDp = cardHeightDp,
        isDark = isDark,
        softGlassSurface = softGlassSurface,
        glassBackdrop = glassBackdrop,
        glassStyle = glassStyle,
        cardAlpha = cardAlpha,
        cardSurfaceAlpha = cardSurfaceAlpha,
        solidBackingColor = solidBackingColor,
        cardCornerRadius = cardCornerRadius,
        isTablet = isTablet,
        cardContentAlignment = cardContentAlignment,
        cardTextColor = cardTextColor,
        cardTextScale = cardTextScale,
        tintOverride = tint,
        // 左内缘实色竖条：用日程自己的色，不叠 alpha
        leftBarColor = tint,
        // 上下时间胶囊就是日程自己的起止
        timeStartMinute = startMinute,
        timeEndMinute = endMinute,
        showClassroom = showLocation,
        showTeacher = showNote,
        dragEnabled = false,
        captureSource = captureSource,
        sourceOrder = sourceOrder,
        onClick = onClick,
    )
}

/** 日程 → 课程卡模型：只借版式与配色管线，不写回课程仓库。周次 / 节次填最小值仅为满足数据类。 */
internal fun AgendaItem.toCardCourse(): Course = Course(
    id = id,
    name = title,
    classroom = location,
    teacher = note,
    dayOfWeek = 1,
    startSection = 1,
    endSection = 1,
    startWeek = 1,
    endWeek = 1,
    weekType = Course.WEEK_TYPE_ALL,
    // 卡片色由 tintOverride 接管，这里只给合法值兜底
    colorRes = if (color != AgendaItem.NO_COLOR) color else Course.courseColors.first(),
    isCustomTime = true,
    customStartTime = startTime,
    customEndTime = endTime,
)
