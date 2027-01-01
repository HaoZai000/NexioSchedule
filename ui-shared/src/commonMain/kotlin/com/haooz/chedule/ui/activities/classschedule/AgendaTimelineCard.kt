package com.haooz.chedule.ui.activities.classschedule

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import com.haooz.chedule.data.appearance.CardContentAlignment
import com.haooz.chedule.data.appearance.CardTextColor
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.i18n.AppLanguage
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.ui.components.SoftGlassSurface
import com.haooz.chedule.ui.theme.scheduleAccentColor
import com.haooz.chedule.ui.utils.CourseCardSource
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.glass.SoftGlassStyle

/**
 * 网格与时间轴共用的日程卡。普通日程用左侧竖条，考试改用独立票签。
 * 教室位放地点，教师位优先显示考试座位号，其次是备注。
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
    contentPadding: PaddingValues? = null,
    onClick: (Rect) -> Unit,
) {
    val cardModel = remember(item, AppLanguage.resolved) { item.toCardCourse() }
    val isExam = item.exam != null
    val tint = if (item.color != AgendaItem.NO_COLOR) Color(item.color) else scheduleAccentColor()
    // 考试信息变更时投影出的 Course 可能相等，手势不会重启；展开时仍须拿到最新日程。
    val currentOnClick by rememberUpdatedState(onClick)

    CourseCard(
        modifier = modifier,
        course = cardModel,
        // 日程没有周次：永远按「本周生效」画
        isCurrentWeek = true,
        customCardHeightDp = cardHeightDp,
        contentPadding = contentPadding,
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
        isExam = isExam,
        leftBarColor = if (isExam) null else tint,
        // 上下时间胶囊就是日程自己的起止
        timeStartMinute = startMinute,
        timeEndMinute = endMinute,
        showClassroom = showLocation,
        showTeacher = showNote || !item.exam?.seat.isNullOrBlank(),
        captureSource = captureSource,
        onClick = { anchor -> currentOnClick(anchor) },
    )
}

/** 只借课程卡的版式；今日列表与展开详情另有备注区，避免同一段文字显示两次。 */
internal fun AgendaItem.toCardCourse(viewingWeek: Int = 1, inlineNote: Boolean = true): Course = Course(
    id = id,
    name = title,
    classroom = location,
    teacher = exam?.seat?.trim()?.takeIf { it.isNotEmpty() }?.let { CampusStr.examCardSeat(it) }
        ?: if (inlineNote) note else "",
    dayOfWeek = 1,
    startSection = 1,
    endSection = 1,
    startWeek = viewingWeek,
    endWeek = viewingWeek,
    weekType = Course.WEEK_TYPE_ALL,
    // 卡片色由 tintOverride 接管，这里只给合法值兜底
    colorRes = if (color != AgendaItem.NO_COLOR) color else Course.courseColors.first(),
    isCustomTime = true,
    customStartTime = startTime,
    customEndTime = endTime,
)
