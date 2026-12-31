package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import kotlin.math.PI
import kotlin.math.sin

internal enum class BowlFilling { Tangyuan, Laba }

/** 汤面与碗沿共用椭圆中心。先画后沿和勺子，再将所有食材裁进内口，最后压上前沿。 */
internal fun DrawScope.drawBowl(c: Offset, r: Float, p: DecorPalette, m: DecorMotion, filling: BowlFilling) {
    val glaze = p.accent
    val porcelain = glaze.mixWith(Color.White, .81f)
    val rim = c - Offset(0f, .035f * r)
    val foot = c + Offset(-.34f, .77f) * r
    val body = Path().apply {
        moveTo(rim.x - .93f * r, rim.y)
        cubicTo(rim.x - .88f * r, c.y + .54f * r, rim.x - .49f * r, c.y + .84f * r, c.x, c.y + .84f * r)
        cubicTo(rim.x + .49f * r, c.y + .84f * r, rim.x + .88f * r, c.y + .54f * r, rim.x + .93f * r, rim.y)
        close()
    }
    drawDecorRect(glaze.mixWith(Color.Black, .21f), foot, Size(.68f * r, .16f * r), .063f * r)
    drawPath(body, matteBrush(glaze, rim - Offset(.93f * r, 0f), Size(1.86f * r, .87f * r), shade = .24f))
    drawArc(porcelain.copy(alpha = .6f), 42f, 96f, false,
        rim - Offset(.86f, .6f) * r, Size(1.72f * r, 1.26f * r),
        style = Stroke(.035f * r, cap = StrokeCap.Round))

    val outer = Rect(rim - Offset(.94f, .4f) * r, rim + Offset(.94f, .4f) * r)
    val inner = Rect(rim - Offset(.82f, .32f) * r, rim + Offset(.82f, .32f) * r)
    drawOval(porcelain, outer.topLeft, outer.size)
    drawOval(glaze.mixWith(Color.Black, .31f), inner.topLeft, inner.size)

    // 勺柄越过后沿，下端浸入汤里。蒸汽只从左侧升起，不穿过勺柄。
    val handle = rim + Offset(.98f, -.74f) * r
    val submerged = rim + Offset(.52f, -.03f) * r
    drawLine(glaze.mixWith(Color.Black, .3f), submerged, handle, .155f * r, StrokeCap.Round)
    drawLine(porcelain, submerged, handle, .113f * r, StrokeCap.Round)
    val opening = Path().apply { addOval(inner) }
    clipPath(opening) {
        val broth = if (filling == BowlFilling.Tangyuan) Color(0xFFE4A658) else Color(0xFF913E2E)
        val surface = inner.topLeft + Offset(0f, .054f * r)
        drawMatteOval(surface, inner.size, broth)
        drawOval(porcelain.copy(alpha = .36f), rim + Offset(.47f, -.14f) * r, Size(r * .23f, r * .105f))
        when (filling) {
            BowlFilling.Tangyuan -> drawTangyuan(rim, r, m, broth)
            BowlFilling.Laba -> drawPorridge(rim, r, m)
        }
    }
    drawArc(porcelain, 0f, 180f, false, inner.topLeft, inner.size, style = Stroke(.054f * r))
    drawArc(glaze.mixWith(Color.Black, .24f), 0f, 180f, false, outer.topLeft, outer.size, style = Stroke(.032f * r))
    repeat(3) { i ->
        val u = (m.progress2 + i / 3f) % 1f
        val x = rim.x + r * (-.44f + i * .32f + .065f * sin(u * 2f * PI.toFloat()))
        val y = rim.y - r * (.42f + .33f * u)
        val steam = Path().apply {
            moveTo(x, y)
            cubicTo(x + r * .15f, y - .14f * r, x - .15f * r, y - .25f * r, x, y - .38f * r)
        }
        drawPath(steam, p.accent2.copy(alpha = .8f * loopEnvelope(u)), style = Stroke(.053f * r, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawTangyuan(rim: Offset, r: Float, m: DecorMotion, broth: Color) {
    // 后排先画，前排左右两颗遮住后排底部。水线和阴影随各自的起伏同步移动。
    repeat(3) { i ->
        val x = when (i) {
            0 -> 0f
            1 -> -.345f
            else -> .345f
        }
        val bob = .02f * sin((m.progress2 + i / 3f) * 2f * PI.toFloat())
        val center = rim + Offset(x, (if (i == 0) -.056f else .065f) + bob) * r
        val radius = r * (if (i == 0) .173f else .188f)
        val shadow = center + Offset(-.19f, .065f) * r
        drawOval(broth.mixWith(Color.Black, .18f), shadow, Size(.39f * r, .14f * r))
        drawMatteCircle(center, radius, Color(0xFFFFFCF4), shade = .16f)
        drawArc(broth.copy(alpha = .72f), 29f, 122f, false,
            center - Offset(radius, radius), Size(2f * radius, 2f * radius), style = Stroke(.047f * r))
    }
}

private fun DrawScope.drawPorridge(rim: Offset, r: Float, m: DecorMotion) {
    repeat(11) { i ->
        val x = (i % 6 - 2.5f) * .211f + if (i < 6) 0f else .106f
        val y = (if (i < 6) -.059f else .131f) + .027f * sin((m.progress2 + i * .31f) * 2f * PI.toFloat())
        val color = when (i % 3) {
            0 -> Color(0xFFFFDC92)
            1 -> Color(0xFF642739)
            else -> Color(0xFFFFF0D3)
        }
        drawMatteOval(rim + Offset(x - .076f, y - .047f) * r, Size(.152f * r, .099f * r), color)
    }
}
