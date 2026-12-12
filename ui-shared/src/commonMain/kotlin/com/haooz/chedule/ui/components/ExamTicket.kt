package com.haooz.chedule.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.i18n.CampusStr

internal val CompactExamTicketHeight = 14.dp

/** 缺口直接从票面扣出，透出卡片本身的玻璃或底色，不用假定壁纸颜色。 */
@Composable
internal fun ExamTicket(tint: Color, modifier: Modifier = Modifier, compact: Boolean = false) {
    val paper = tint.copy(alpha = 1f)
    val textSize = remember(compact) {
        TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = if (compact) 9.5.sp else 11.sp)
    }
    Box(
        modifier = modifier
            .height(if (compact) CompactExamTicketHeight else 18.dp)
            .widthIn(min = if (compact) 30.dp else 40.dp)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val radius = size.height * 0.2f
                val notch = size.height * 0.13f
                val face = Path().apply {
                    addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(radius)))
                }
                val punches = Path().apply {
                    addOval(Rect(Offset(0f, size.height / 2f), notch))
                    addOval(Rect(Offset(size.width, size.height / 2f), notch))
                }
                val ticket = Path.combine(PathOperation.Difference, face, punches)
                // 字形只作透明度蒙版。先画字再取票面减去字形，混合范围限定在票签自身。
                onDrawWithContent {
                    drawContent()
                    drawPath(ticket, paper, blendMode = BlendMode.SrcOut)
                }
            }
            .padding(horizontal = if (compact) 4.dp else 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = CampusStr.examLabel(),
            style = TextStyle(color = Color.White, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp),
            autoSize = textSize,
            maxLines = 1,
            softWrap = false,
        )
    }
}
