/** 周次 / 星期网格：点选切换 + 按住滑动选中连续区间 */
package com.haooz.chedule.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.i18n.CourseEditStr
import com.haooz.chedule.ui.components.text.material.Text as Text
import kotlin.math.max
import kotlin.math.min
import com.haooz.softglass.shape.continuousClip
import com.haooz.nexioui.theme.NexioTheme

/**
 * 周次 / 星期选择网格：单击切换该格；长按震动后拖动，把起止格之间的连续区间并入已选集合。
 * 任意格可选，冲突由表单文字提示。
 *
 * 滑选始终追加不反选，取消请单击。
 *
 * 上课星期（7 列单行）也走这里：触摸接管只有一份实现，两边不会各自漂移。
 * [multiSelect] = false 时退化成单选：按下抬起就整段替换成这一格，长按与拖动都不接管。
 */
@Composable
fun WeekRangeSelectGrid(
    totalWeeks: Int,
    selectedWeeks: Set<Int>,
    enabled: Boolean,
    isDark: Boolean,
    columns: Int = 6,
    /** 格子文案：周次是数字，上课星期是「一…日」 */
    cellLabel: (Int) -> String = { it.toString() },
    cellFontSize: TextUnit = 13.sp,
    multiSelect: Boolean = true,
    onToggleWeek: (week: Int) -> Unit,
    onReplaceWeeks: (weeks: Set<Int>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val spacing = 6.dp
    val cellHeight = 32.dp
    val rows = (totalWeeks + columns - 1) / columns

    val primaryColor = NexioTheme.colorScheme.primary
    val outlineColor = NexioTheme.colorScheme.outline
    val onSurfaceSummaryColor = NexioTheme.colorScheme.onSurfaceVariantSummary
    val defaultCardColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f)

    val cellBounds = remember(totalWeeks) { arrayOfNulls<Rect>(totalWeeks) }
    var gridWidth by remember { mutableStateOf(0) }

    // pointerInput 只以 enabled/totalWeeks/columns 为 key，手势协程不会随选中集重启。
    // 直接捕获 selectedWeeks 会拿到旧快照：第二次滑选会用空集并集，把上一段冲掉。
    val selectedWeeksState = rememberUpdatedState(selectedWeeks)
    val onToggleWeekState = rememberUpdatedState(onToggleWeek)
    val onReplaceWeeksState = rememberUpdatedState(onReplaceWeeks)

    fun weekAtApprox(pos: Offset): Int? {
        if (gridWidth <= 0) return null
        val spacingPx = with(density) { spacing.toPx() }
        val cellW = (gridWidth - spacingPx * (columns - 1)) / columns
        val cellH = with(density) { cellHeight.toPx() }
        val col = ((pos.x + spacingPx * 0.5f) / (cellW + spacingPx)).toInt()
        val row = ((pos.y + spacingPx * 0.5f) / (cellH + spacingPx)).toInt()
        if (col !in 0 until columns || row !in 0 until rows) return null
        val week = row * columns + col + 1
        return week.takeIf { it in 1..totalWeeks }
    }

    fun weekAt(pos: Offset): Int? {
        for (i in 0 until totalWeeks) {
            val r = cellBounds[i] ?: continue
            if (r.contains(pos)) return i + 1
        }
        return weekAtApprox(pos)
    }

    fun rangeSelection(anchor: Int, target: Int): Set<Int> {
        val lo = min(anchor, target)
        val hi = max(anchor, target)
        // 任意周都可选：允许课程冲突，重叠由表单文字提示
        return (lo..hi).toSet()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { gridWidth = it.width }
            .pointerInput(enabled, totalWeeks, columns, multiSelect) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    // 只有落在格子外才等抬手不消费；格子内一律可选
                    val hitWeek = weekAt(down.position)
                    if (hitWeek == null) {
                        do {
                            val event = awaitPointerEvent()
                        } while (event.changes.any { it.pressed })
                        return@awaitEachGesture
                    }
                    val downWeek: Int = hitWeek

                    if (!multiSelect) {
                        // 单选：抬起即整段替换成这一格；被父级消费（滚走了）则什么都不做
                        if (waitForUpOrCancellation() != null) {
                            onReplaceWeeksState.value(setOf(downWeek))
                        }
                        return@awaitEachGesture
                    }

                    // 阶段一：等长按且不消费事件，让上滑滚页面与滑选周次不抢同一手势。
                    var longPressed = false
                    val upOrCancel = try {
                        withTimeout(viewConfiguration.longPressTimeoutMillis) {
                            waitForUpOrCancellation()
                        }
                    } catch (_: PointerEventTimeoutCancellationException) {
                        longPressed = true
                        null
                    }
                    if (!longPressed) {
                        // 没长按就结束了：抬起即点选切换；被父级消费（滚走了）则什么都不做
                        if (upOrCancel != null) onToggleWeekState.value(downWeek)
                        return@awaitEachGesture
                    }

                    // 阶段二：长按成立后震动并接管事件，现读已选集合以保证多段滑选累加。
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    val dragBase = selectedWeeksState.value
                    var currentWeek = downWeek
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) break
                        change.consume()
                        val week = weekAt(change.position) ?: currentWeek
                        if (week != currentWeek) {
                            currentWeek = week
                            if (week == downWeek) {
                                // 滑回起点：区间塌成单周，等于什么都没加
                                onReplaceWeeksState.value(dragBase)
                            } else {
                                // 手指划过每一个周次格震动一次
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onReplaceWeeksState.value(dragBase + rangeSelection(downWeek, week))
                            }
                        }
                    }
                }
            },
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                for (col in 0 until columns) {
                    val idx = row * columns + col
                    if (idx < totalWeeks) {
                        val weekNum = idx + 1
                        WeekRangeCell(
                            label = cellLabel(weekNum),
                            fontSize = cellFontSize,
                            isSelected = weekNum in selectedWeeks,
                            enabled = enabled,
                            isDark = isDark,
                            primaryColor = primaryColor,
                            outlineColor = outlineColor,
                            onSurfaceSummaryColor = onSurfaceSummaryColor,
                            defaultCardColor = defaultCardColor,
                            onBounds = { cellBounds[weekNum - 1] = it }
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.WeekRangeCell(
    label: String,
    fontSize: TextUnit,
    isSelected: Boolean,
    enabled: Boolean,
    isDark: Boolean,
    primaryColor: Color,
    outlineColor: Color,
    onSurfaceSummaryColor: Color,
    defaultCardColor: Color,
    onBounds: (Rect) -> Unit,
) {
    val bgColor = when {
        !enabled -> defaultCardColor
        isSelected -> primaryColor
        else -> defaultCardColor
    }
    val textColor = when {
        !enabled -> if (isDark) Color(0xFF606060) else outlineColor
        isSelected -> Color.White
        else -> onSurfaceSummaryColor
    }
    Box(
        modifier = Modifier
            .weight(1f)
            .height(32.dp)
            .onGloballyPositioned { onBounds(it.boundsInParent()) }
            .continuousClip(10.dp)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = fontSize,
            color = textColor,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * 上课星期多选行：点一下切换一天，长按后横滑选中连续几天（与周次网格同一套手势）。
 * 添加课程时用多选一次铺到多天；编辑课程时 [multiSelect] = false，只认一天。
 */
@Composable
fun WeekdayRangeSelectRow(
    selectedDays: Set<Int>,
    isDark: Boolean,
    multiSelect: Boolean = true,
    onToggleDay: (Int) -> Unit,
    onReplaceDays: (Set<Int>) -> Unit,
    modifier: Modifier = Modifier,
) {
    WeekRangeSelectGrid(
        totalWeeks = 7,
        selectedWeeks = selectedDays,
        enabled = true,
        isDark = isDark,
        columns = 7,
        cellLabel = { CourseEditStr.dayLabels[it - 1]() },
        cellFontSize = 14.sp,
        multiSelect = multiSelect,
        onToggleWeek = onToggleDay,
        onReplaceWeeks = onReplaceDays,
        modifier = modifier,
    )
}
