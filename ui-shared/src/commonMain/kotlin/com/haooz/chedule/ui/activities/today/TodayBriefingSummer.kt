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
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawSummerTerm(decor: BriefingDecor, p: DecorPalette, m: DecorMotion) {
    when (decor) {
        BriefingDecor.TERM_LIXIA -> drawLotusPond(p, m)
        BriefingDecor.TERM_XIAOMAN -> drawWheat(p, m, ripe = false)
        BriefingDecor.TERM_MANGZHONG -> drawWheat(p, m, ripe = true)
        BriefingDecor.TERM_XIAZHI -> drawSolsticeSun(p, m)
        BriefingDecor.TERM_XIAOSHU -> drawMelonSlice(p, m)
        BriefingDecor.TERM_DASHU -> drawHeatHaze(p, m)
        else -> Unit
    }
}

/** 立夏。荷叶朝右开口，叶脉裁在叶面内，花蕊夹在前后两排花瓣之间。 */
private fun DrawScope.drawLotusPond(p: DecorPalette, m: DecorMotion) {
    val pad = Path().apply {
        moveTo(0f, .55f)
        arcTo(Rect(-1f, .25f, 1f, .85f), 29f, 313f, false)
        close()
    }
    paper(pad, p.accent2)
    clipPath(pad) {
        repeat(8) { i ->
            val a = i * PI.toFloat() / 4f
            drawLine(p.accent2.ink().copy(alpha = .58f), Offset(0f, .55f),
                Offset(cos(a), .55f + .32f * sin(a)), .023f)
        }
    }
    val root = Offset(0f, .45f)
    rotate(4f * m.sway, root) {
        foldedPetal(root, 0f, 1.3f, .6f, p.accent.sunlit(.35f))
        for (side in -1..1 step 2) {
            foldedPetal(root, side * (31f + m.sway2 * 4f), 1.12f, .52f, p.accent.sunlit(.16f))
        }
        drawMatteOval(Offset(-.25f, -.055f), Size(.5f, .23f), Color(0xFFFFBE49))
        for (i in -2..2) drawCircle(Color(0xFFFFE7A1), .037f, Offset(i * .09f, -.028f + i * i * .013f))
        for (side in -1..1 step 2) {
            foldedPetal(root, side * (62f + m.sway * 4f), .96f, .44f, p.accent)
        }
        foldedPetal(root, 0f, .42f, .48f, p.accent.sunlit(.23f))
    }
    drawMatteCircle(Offset(-.59f + m.sway * .064f, .61f), .076f, p.overlay)
}

/** 小满是饱满的青麦，芒种的穗轴更斜，长芒从对应谷粒尖端延伸。 */
private fun DrawScope.drawWheat(p: DecorPalette, m: DecorMotion, ripe: Boolean) {
    val green = p.accent2
    val grain = if (ripe) p.accent.sunlit(.18f) else p.accent.mixWith(green, .45f)
    val lean = if (ripe) 15f + 4f * m.sway else -8f + 5f * m.sway
    val base = Offset(if (ripe) -.23f else .13f, .95f)
    rotate(lean, base) {
        val x = base.x
        drawLine(green.ink(), base, Offset(x, -.64f), .063f, StrokeCap.Round)
        foldedPetal(Offset(x, .89f), -56f + 6f * m.sway2, .87f, .19f, green)
        foldedPetal(Offset(x, .76f), 54f + 4f * m.sway, .74f, .18f, green.sunlit(.14f))
        val cap = Offset(x, -.56f)
        if (ripe) drawLine(grain.ink(), cap, Offset(x, -1.014f), .031f, StrokeCap.Round)
        foldedPetal(cap, 0f, .344f, .217f, grain.sunlit(.22f))
        for (i in 3 downTo 0) {
            val y = .415f - i * .235f
            for (side in -1..1 step 2) {
                val angle = side * (if (ripe) 36f else 44f)
                val joint = Offset(x, y + side * .028f)
                val length = (if (ripe) .397f else .468f) - i * .021f
                val shade = if (side < 0) grain.sunlit(.12f + i * .04f) else grain
                if (ripe) rotate(angle, joint) {
                    val end = joint - Offset(0f, length)
                    drawLine(shade.ink(.16f), end, end + Offset(-side * .052f, -.304f), .028f, StrokeCap.Round)
                }
                foldedPetal(joint, angle, length, if (ripe) .178f else .252f, shade)
            }
        }
    }
}

/** 夏至。十二片长短相间的日芒绕日盘转动，云带掠过日盘下缘。 */
private fun DrawScope.drawSolsticeSun(p: DecorPalette, m: DecorMotion) {
    val c = Offset(0f, -.069f)
    val rays = Path()
    repeat(12) { i ->
        val a = (m.spin / 6f + 30f * i) * PI.toFloat() / 180f
        val dir = Offset(cos(a), sin(a))
        val tangent = Offset(-dir.y, dir.x) * .094f
        val base = c + dir * .635f
        val tip = c + dir * (if (i % 2 == 0) .969f + .025f * m.sway2 else .826f)
        rays.moveTo(base.x - tangent.x, base.y - tangent.y)
        rays.lineTo(tip.x, tip.y)
        rays.lineTo(base.x + tangent.x, base.y + tangent.y)
        rays.close()
    }
    drawPath(rays, p.accent2)
    drawMatteCircle(c, .58f, p.accent)
    drawMatteCircle(c - Offset(.022f, .025f), .51f, p.accent2)
    drawArc(Color(0xFFFFF0B9), 196f, 70f, false, c - Offset(.41f, .41f),
        Size(.82f, .82f), style = Stroke(.053f, cap = StrokeCap.Round))
    val cloud = Offset(.25f + .17f * m.sway, .61f)
    drawCloud(cloud, .64f, p.accent.ink(.16f))
    drawCloud(cloud - Offset(.024f, .06f), .64f, Color(0xFFFFF3DA))
}

/** 小暑。瓜瓤的咬痕贯穿三层切面，瓜籽留在红瓤内，瓜皮压出暗面。 */
private fun DrawScope.drawMelonSlice(p: DecorPalette, m: DecorMotion) {
    val pivot = Offset(0f, .64f)
    rotate(6f * m.sway, pivot) {
        fun slice(radius: Float, y: Float): Path = Path().apply {
            moveTo(-radius, y)
            lineTo(.14f, y)
            quadraticTo(.19f, y + .16f, .32f, y + .118f)
            quadraticTo(.43f, y + .25f, .544f, y + .09f)
            quadraticTo(.66f, y + .12f, .689f, y)
            lineTo(radius, y)
            arcTo(Rect(-radius, y - radius, radius, y + radius), 0f, 180f, false)
            close()
        }
        val rind = p.accent2
        paper(slice(.977f, -.25f), rind.ink(.28f))
        drawPath(slice(.962f, -.328f), rind)
        drawPath(slice(.869f, -.328f), rind.sunlit(.74f))
        val flesh = slice(.788f, -.328f)
        paper(flesh, p.accent, .012f)
        clipPath(flesh) {
            for (i in -2..2) {
                val a = i * .55f
                val pos = Offset(.588f * sin(a), -.328f + .588f * cos(a))
                drawLeaf(pos, .128f, Color(0xFF483143), -i * 26f, .62f)
            }
            drawLeaf(Offset(-.29f, -.077f), .114f, Color(0xFF483143), 36f, .64f)
            drawLeaf(Offset(.084f, .004f), .118f, Color(0xFF483143), -12f, .64f)
        }
    }
    drawDrop(Offset(-.49f, -.733f + .075f * m.sway2), .208f, p.overlay)
    drawDrop(Offset(-.157f, -.814f - .053f * m.sway2), .125f, p.overlay)
}

/** 大暑。近处的沙丘挡住日盘下沿，热浪从两片坡面之间升起。 */
private fun DrawScope.drawHeatHaze(p: DecorPalette, m: DecorMotion) {
    val sun = Offset(.07f, -.25f + .054f * m.sway)
    drawCircle(p.accent.copy(alpha = .18f), .704f, sun)
    drawMatteCircle(sun, .566f, p.accent)
    drawArc(p.accent2, 183f, 90f, false, sun - Offset(.461f, .461f),
        Size(.922f, .922f), style = Stroke(.04f, cap = StrokeCap.Round))
    val ridge = Path().apply {
        moveTo(-1f, .36f)
        cubicTo(-.426f, -.21f, .27f, .35f, .953f, .24f)
        quadraticTo(.37f, 1.23f, -1f, .36f)
        close()
    }
    paper(ridge, p.accent2.sunlit(.26f))
    paper(Path().apply {
        moveTo(-.934f, .52f)
        cubicTo(-.296f, .69f, .21f, .091f, 1.01f, .257f)
        quadraticTo(.23f, 1.3f, -.934f, .52f)
        close()
    }, p.accent2)
    for (i in -1..1) {
        val phase = (m.progress2 + (i + 1) * .34f) % 1f
        val x = i * .352f
        val y = .49f - .544f * phase
        inkLine(Path().apply {
            moveTo(x, y)
            cubicTo(x + .206f, y - .112f, x - .174f, y - .216f, x, y - .39f)
        }, Color.White.copy(alpha = .87f * loopEnvelope(phase)), .055f)
    }
}
