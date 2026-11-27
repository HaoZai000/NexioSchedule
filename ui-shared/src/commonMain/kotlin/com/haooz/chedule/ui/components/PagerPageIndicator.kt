package com.haooz.chedule.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.haooz.nexioui.theme.NexioTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 跟手翻页指示器：位置用 pager 的连续页码，宽度与颜色按重合度逐帧插值。
 * 位置在 draw 阶段读取，拖动只脏这条 Canvas，不重组整页。
 */
@Composable
fun PagerPageIndicator(
    pageCount: Int,
    position: () -> Float,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (pageCount <= 1) return
    val hapticFeedback = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dotPx = with(density) { IndicatorDot.toPx() }
    val gapPx = with(density) { IndicatorGap.toPx() }
    val stretchPx = with(density) { IndicatorStretch.toPx() }
    val activeColor = NexioTheme.colorScheme.primary
    val inactiveColor = NexioTheme.colorScheme.onSurfaceVariantActions.copy(alpha = 0.12f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(pageCount) {
                detectTapGestures { offset ->
                    val page = position().coerceIn(0f, (pageCount - 1).toFloat())
                    var left = (size.width - indicatorWidth(pageCount, page, dotPx, gapPx, stretchPx)) / 2f
                    for (index in 0 until pageCount) {
                        val width = dotPx + stretchPx * indicatorWeight(index, page)
                        if (offset.x in left..(left + width)) {
                            if (index != page.roundToInt()) {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                onSelect(index)
                            }
                            break
                        }
                        left += width + gapPx
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val page = position().coerceIn(0f, (pageCount - 1).toFloat())
            var left = (size.width - indicatorWidth(pageCount, page, dotPx, gapPx, stretchPx)) / 2f
            val centerY = size.height / 2f
            for (index in 0 until pageCount) {
                val weight = indicatorWeight(index, page)
                drawRoundRect(
                    color = lerp(inactiveColor, activeColor, weight),
                    topLeft = Offset(left, centerY - dotPx / 2f),
                    size = Size(dotPx + stretchPx * weight, dotPx),
                    cornerRadius = CornerRadius(dotPx / 2f),
                )
                left += dotPx + stretchPx * weight + gapPx
            }
        }
    }
}

private fun indicatorWeight(index: Int, position: Float): Float =
    (1f - abs(position - index)).coerceIn(0f, 1f)

private fun indicatorWidth(
    pageCount: Int,
    position: Float,
    dotPx: Float,
    gapPx: Float,
    stretchPx: Float,
): Float {
    var total = gapPx * (pageCount - 1)
    for (index in 0 until pageCount) total += dotPx + stretchPx * indicatorWeight(index, position)
    return total
}

private val IndicatorDot = 6.dp
private val IndicatorGap = 6.dp
private val IndicatorStretch = 12.dp
