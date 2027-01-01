package com.haooz.chedule.ui.activities.classschedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.SpecialBlock
import com.haooz.chedule.i18n.SchedStr
import com.haooz.chedule.ui.components.text.LocalTextMotionInstant
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.chedule.ui.theme.scheduleAccentColor
import com.haooz.nexioui.theme.NexioTheme

/** 左侧时间列宽度。横带需要留出同样宽度才能与 [DayColumn] 逐列对齐。 */
@Composable
fun scheduleSectionColumnWidth(isTablet: Boolean): Dp = if (isTablet) 56.dp else 36.dp

/**
 * 课表左侧节次时间列。
 *
 * [currentSectionProvider] 以 lambda 传入，让「当前节次」在列内订阅，避免整页网格重组；
 * [grid] 由页面层共享，独立使用时可留空自算。
 */
@Composable
fun SectionColumn(
    totalSections: Int = 11,
    morningSections: Int = 4,
    afternoonSections: Int = 4,
    eveningSections: Int = 3,
    sectionTimes: Map<Int, String> = Course.defaultSectionTimes,
    sectionNames: Map<Int, String> = emptyMap(),
    specialBlocks: List<SpecialBlock> = emptyList(),
    grid: SpecialGridLayout? = null,
    cardHeightPerSection: Float = 54f,
    showBreakDividers: Boolean = true,
    currentSectionProvider: (() -> Int)? = null,
    isTablet: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val currentSection = currentSectionProvider?.invoke() ?: -1
    val timePairs = remember(sectionTimes, totalSections) {
        (1..totalSections).map { section ->
            val raw = sectionTimes[section] ?: Course.defaultSectionTimes[section] ?: ""
            val parts = raw.split("-")
            (parts.firstOrNull() ?: "") to (parts.lastOrNull() ?: "")
        }
    }

    val effectiveGrid = grid ?: remember(
        totalSections, morningSections, afternoonSections, eveningSections,
        specialBlocks, sectionTimes, cardHeightPerSection, showBreakDividers,
    ) {
        computeSpecialGridLayout(
            morningSections = morningSections,
            afternoonSections = afternoonSections,
            eveningSections = eveningSections,
            specialBlocks = specialBlocks,
            sectionTimes = sectionTimes,
            cardHeightPerSection = cardHeightPerSection,
            dividerGap = if (showBreakDividers) BREAK_DIVIDER_HEIGHT_DP else 0,
        )
    }

    val sectionWidth = scheduleSectionColumnWidth(isTablet)

    // 时间列是静态标签：整列关掉文字动效机器，省下 节次数×3 个动画循环
    CompositionLocalProvider(LocalTextMotionInstant provides true) {
        Box(
            modifier = modifier
                .width(sectionWidth)
                .height(effectiveGrid.totalHeight.dp)
        ) {
            for (section in 1..totalSections) {
                SectionItem(
                    section = section,
                    timePairs = timePairs,
                    grid = effectiveGrid,
                    cardHeightPerSection = cardHeightPerSection,
                    currentSection = currentSection,
                    sectionNames = sectionNames,
                )
            }
            effectiveGrid.specialBands.forEach { band ->
                SpecialTimeLabel(
                    startTime = band.startTime,
                    endTime = band.endTime,
                    top = band.top,
                    height = band.height,
                    sectionWidth = sectionWidth,
                )
            }
            // 虚拟行：午休/晚休被课程压到时显示休段名与交集起止，越界行用 -/+ 占位
            effectiveGrid.virtualRows.forEach { row ->
                VirtualRowLabel(row = row, sectionWidth = sectionWidth)
            }
        }
    }
}

@Composable
private fun SectionItem(
    section: Int,
    timePairs: List<Pair<String, String>>,
    grid: SpecialGridLayout,
    cardHeightPerSection: Float,
    currentSection: Int,
    sectionNames: Map<Int, String>,
) {
    val [startTime, endTime] = timePairs[section - 1]
    val isCurrent = section == currentSection
    val highlightColor = scheduleAccentColor()
    val onSurfaceColor = NexioTheme.colorScheme.onSurface
    val onSurfaceVariantColor = NexioTheme.colorScheme.onSurfaceVariantActions
    val baseBody2 = NexioTheme.textStyles.body2
    val baseFootnote2 = NexioTheme.textStyles.footnote2

    val customName = sectionNames[section]
    val sectionStyle = remember(isCurrent, baseBody2) {
        baseBody2.copy(fontWeight = if (isCurrent) FontWeight.Medium else FontWeight.Normal)
    }
    // 自定义名称用小号 Medium，避免超出列宽
    val nameStyle = if (customName != null) {
        sectionStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium)
    } else {
        sectionStyle
    }
    val timeStyle = remember(baseFootnote2) { baseFootnote2.copy(fontSize = 10.sp) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeightPerSection.dp)
            .offset(y = (grid.sectionTop[section] ?: 0f).dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = customName ?: section.toString(),
            style = nameStyle,
            color = if (isCurrent) highlightColor else onSurfaceColor,
            textAlign = TextAlign.Center,
        )
        Text(
            text = startTime,
            style = timeStyle,
            color = if (isCurrent) highlightColor else onSurfaceVariantColor,
            textAlign = TextAlign.Center,
        )
        Text(
            text = endTime,
            style = timeStyle,
            color = if (isCurrent) highlightColor else onSurfaceVariantColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SpecialTimeLabel(
    startTime: String,
    endTime: String,
    top: Float,
    height: Float,
    sectionWidth: Dp,
) {
    val baseFootnote2 = NexioTheme.textStyles.footnote2
    val timeStyle = remember(baseFootnote2) { baseFootnote2.copy(fontSize = 10.sp) }
    val timeColor = NexioTheme.colorScheme.onSurfaceVariantActions
    Box(
        modifier = Modifier
            .width(sectionWidth)
            .height(height.dp)
            .offset(y = top.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = startTime, style = timeStyle, color = timeColor, textAlign = TextAlign.Center)
            Text(text = endTime, style = timeStyle, color = timeColor, textAlign = TextAlign.Center)
        }
    }
}

internal fun VirtualGridRow.hourRange(): String = "${startMinute / 60}-${endMinute / 60}"

/** 按实测文字高度降级，避免字号、系统缩放或译文换行挤掉结束时间。 */
@Composable
private fun VirtualRowLabel(row: VirtualGridRow, sectionWidth: Dp) {
    val name = when (row.kind) {
        VirtualRowKind.BEFORE -> "-"
        VirtualRowKind.AFTER -> "+"
        VirtualRowKind.LUNCH -> SchedStr.lunchBreak()
        VirtualRowKind.DINNER -> SchedStr.dinnerBreak()
    }
    val baseBody2 = NexioTheme.textStyles.body2
    val baseFootnote2 = NexioTheme.textStyles.footnote2
    val nameStyle = remember(baseBody2) {
        baseBody2.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
    val timeStyle = remember(baseFootnote2) { baseFootnote2.copy(fontSize = 10.sp) }
    val nameColor = NexioTheme.colorScheme.onSurface
    val timeColor = NexioTheme.colorScheme.onSurfaceVariantActions
    val compactSize = remember { TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 10.sp) }
    Layout(
        modifier = Modifier.width(sectionWidth).height(row.height.dp).offset(y = row.top.dp),
        content = {
            Text(text = name, style = nameStyle, color = nameColor, textAlign = TextAlign.Center)
            Text(
                text = "${minuteText(row.startMinute)}\n${minuteText(row.endMinute)}",
                style = timeStyle,
                color = timeColor,
                textAlign = TextAlign.Center,
                softWrap = false,
            )
            Text(
                text = row.hourRange(),
                style = timeStyle,
                color = timeColor,
                textAlign = TextAlign.Center,
                autoSize = compactSize,
                maxLines = 1,
            )
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        // 先不限高测量，避免拿到已经被行高截断的尺寸。
        val times = measurables[1].measure(Constraints())
        val compact = times.height > height || times.width > width
        val label = if (compact) null else {
            measurables[0].measure(Constraints(maxWidth = width)).takeIf { it.height + times.height <= height }
        }
        val value = if (compact) measurables[2].measure(Constraints(maxWidth = width, maxHeight = height)) else times
        val labelHeight = label?.height ?: 0
        layout(width, height) {
            val top = (height - labelHeight - value.height) / 2
            if (label != null) label.placeRelative((width - label.width) / 2, top)
            value.placeRelative((width - value.width) / 2, top + labelHeight)
        }
    }
}
