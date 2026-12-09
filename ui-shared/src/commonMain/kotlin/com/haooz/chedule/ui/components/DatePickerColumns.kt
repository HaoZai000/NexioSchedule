package com.haooz.chedule.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 年 / 月 / 日三列滚轮的列宽：先测出每列最宽文案，再把剩余宽度均分成三列共用的左右留白。
 *
 * 三列各占 1fr 时，最长的那列（如「2026年」）会把整组文案的视觉中心推离弹窗中轴；
 * 每列都用「最宽文案 + 相同留白」定宽，三列文字的外接框才会天然以中轴为中心。
 */
@Composable
internal fun rememberDatePickerColumnWidths(
    yearLabels: List<String>,
    monthLabels: List<String>,
    dayLabels: List<String>,
    textStyle: TextStyle,
    availableWidth: Dp,
): List<Dp> {
    // NumberPicker 未指定字重时按 SemiBold 渲染，测量必须与渲染保持同一口径
    val measureStyle = remember(textStyle) {
        if (textStyle.fontWeight == null) {
            textStyle.copy(fontWeight = FontWeight.SemiBold)
        } else {
            textStyle
        }
    }
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 64)
    val textWidths = remember(yearLabels, monthLabels, dayLabels, measureStyle, density) {
        fun widestWidth(labels: List<String>): Dp {
            val widestPx = labels.maxOf { label ->
                measurer.measure(label, measureStyle, maxLines = 1).size.width
            }
            return with(density) { widestPx.toDp() }
        }
        listOf(widestWidth(yearLabels), widestWidth(monthLabels), widestWidth(dayLabels))
    }
    // 剩余宽度平均分到三列的左右两侧；文字宽于可用宽时退化为 0 留白，交给中心布局对称溢出
    val remaining = (availableWidth - textWidths.fold(0.dp) { acc, width -> acc + width })
        .coerceAtLeast(0.dp)
    val sidePadding = remaining / 6
    return textWidths.map { it + sidePadding * 2 }
}
