package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform

/** 节气画稿采用半径为 1 的局部坐标，连同线宽和光影一起缩放。 */
internal fun DrawScope.drawSolarTermMotif(decor: BriefingDecor, c: Offset, r: Float, p: DecorPalette, m: DecorMotion) {
    if (decor == BriefingDecor.TERM_DONGZHI) {
        drawBowl(c, r, p, m, BowlFilling.Tangyuan)
        return
    }
    withTransform({
        translate(c.x, c.y)
        scale(r, r, Offset.Zero)
    }) {
        when (decor) {
            BriefingDecor.TERM_LICHUN, BriefingDecor.TERM_YUSHUI, BriefingDecor.TERM_JINGZHE,
            BriefingDecor.TERM_CHUNFEN, BriefingDecor.TERM_GUYU -> drawSpringTerm(decor, p, m)
            BriefingDecor.TERM_LIXIA, BriefingDecor.TERM_XIAOMAN, BriefingDecor.TERM_MANGZHONG,
            BriefingDecor.TERM_XIAZHI, BriefingDecor.TERM_XIAOSHU, BriefingDecor.TERM_DASHU -> drawSummerTerm(decor, p, m)
            BriefingDecor.TERM_LIQIU, BriefingDecor.TERM_CHUSHU, BriefingDecor.TERM_BAILU,
            BriefingDecor.TERM_QIUFEN, BriefingDecor.TERM_HANLU, BriefingDecor.TERM_SHUANGJIANG -> drawAutumnTerm(decor, p, m)
            BriefingDecor.TERM_LIDONG, BriefingDecor.TERM_XIAOXUE, BriefingDecor.TERM_DAXUE,
            BriefingDecor.TERM_XIAOHAN, BriefingDecor.TERM_DAHAN -> drawWinterTerm(decor, p, m)
            else -> Unit
        }
    }
}

// 暗部留色，边缘的窄描线只用于分隔相邻的同色纸片。
internal fun Color.ink(amount: Float = .28f) = mixWith(Color(0xFF24213F), amount).copy(alpha = alpha)
internal fun Color.sunlit(amount: Float = .36f) = mixWith(Color(0xFFFFF4CE), amount).copy(alpha = alpha)

internal fun DrawScope.paper(path: Path, color: Color, outline: Float = .018f) {
    val bounds = path.getBounds()
    val brush = Brush.linearGradient(
        listOf(color.sunlit(.32f), color, color.ink(.34f)), bounds.topLeft, bounds.bottomRight,
    )
    drawPath(path, brush)
    if (outline > 0f) drawPath(path, color.ink(.42f), style = Stroke(outline, join = StrokeJoin.Round))
}

internal fun DrawScope.inkLine(path: Path, color: Color, width: Float = .03f) {
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** 叶柄在原点，朝上长。叶面分成明暗两半，折痕和两侧在两端共用切点。 */
internal fun DrawScope.foldedPetal(base: Offset, angle: Float, length: Float, width: Float, color: Color) {
    rotate(angle, base) {
        val x = base.x
        val y = base.y
        val leaf = Path().apply {
            moveTo(x, y)
            cubicTo(x - width * .8f, y - length * .32f, x - width * .48f, y - length * .8f, x, y - length)
            cubicTo(x + width * .52f, y - length * .78f, x + width * .76f, y - length * .31f, x, y)
            close()
        }
        drawPath(leaf, color.sunlit(.17f))
        val fold = Path().apply {
            moveTo(x, y)
            quadraticTo(x + width * .14f, y - length * .54f, x, y - length)
            cubicTo(x + width * .52f, y - length * .78f, x + width * .76f, y - length * .31f, x, y)
            close()
        }
        drawPath(fold, color.ink(.23f))
        inkLine(leaf, color.ink(.37f), .016f)
    }
}
