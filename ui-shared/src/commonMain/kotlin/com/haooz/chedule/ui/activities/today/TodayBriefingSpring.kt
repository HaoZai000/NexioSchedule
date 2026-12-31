package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

internal fun DrawScope.drawSpringTerm(decor: BriefingDecor, p: DecorPalette, m: DecorMotion) {
    when (decor) {
        BriefingDecor.TERM_LICHUN -> drawSwallow(p, m)
        BriefingDecor.TERM_YUSHUI -> drawSpringShower(p, m)
        BriefingDecor.TERM_JINGZHE -> drawSpringThunder(p, m)
        BriefingDecor.TERM_CHUNFEN -> drawPaperKite(p, m)
        BriefingDecor.TERM_GUYU -> drawTeaShoot(p, m)
        else -> Unit
    }
}

/** 立春。燕尾在后，远翼、白腹和近翼依次搭接。 */
private fun DrawScope.drawSwallow(p: DecorPalette, m: DecorMotion) {
    val twig = Path().apply {
        moveTo(-.92f, .86f)
        quadraticTo(-.19f, .56f, .83f, .76f)
    }
    inkLine(twig, p.accent.ink(), .055f)
    foldedPetal(Offset(-.43f, .71f), -57f + 6f * m.sway, .55f, .2f, p.accent)
    foldedPetal(Offset(.03f, .68f), 43f + 5f * m.sway, .48f, .19f, p.accent)
    foldedPetal(Offset(.48f, .71f), 60f + 4f * m.sway, .52f, .22f, p.accent2)
    val blue = Color(0xFF375477)
    rotate(5f * m.sway, Offset.Zero) {
        val far = Path().apply {
            moveTo(-.13f, -.19f)
            quadraticTo(.03f, -.64f, .58f, -.86f + .09f * m.sway2)
            quadraticTo(.33f, -.52f, .34f, -.16f)
            close()
        }
        paper(far, blue.sunlit(.22f))
        val body = Path().apply {
            moveTo(-.93f, -.14f)
            lineTo(-.4f, -.09f)
            cubicTo(-.09f, -.27f, .08f, -.43f, .35f, -.38f)
            quadraticTo(.65f, -.52f, .75f, -.28f)
            lineTo(.97f, -.22f)
            lineTo(.73f, -.16f)
            cubicTo(.53f, .1f, .09f, .18f, -.35f, .04f)
            lineTo(-.84f, .34f)
            lineTo(-.59f, .015f)
            close()
        }
        paper(body, blue)
        drawPath(Path().apply {
            moveTo(-.27f, .005f)
            quadraticTo(.06f, .035f, .5f, -.15f)
            quadraticTo(.3f, .143f, -.27f, .005f)
            close()
        }, Color(0xFFFFF5E4))
        drawCircle(Color(0xFFD87651), .09f, Offset(.57f, -.15f))
        drawCircle(Color.White, .047f, Offset(.593f, -.305f))
        drawCircle(blue.ink(), .025f, Offset(.603f, -.305f))
        val tip = -.81f + .16f * m.sway2
        paper(Path().apply {
            moveTo(.21f, -.16f)
            cubicTo(.01f, -.65f, -.37f, tip, -.9f, tip)
            quadraticTo(-.5f, tip + .24f, -.29f, -.14f)
            quadraticTo(-.05f, .03f, .21f, -.16f)
            close()
        }, blue.ink(.18f))
    }
}

/** 雨水。大水珠始终有实体，侧滴落入水面后才扩开涟漪。 */
private fun DrawScope.drawSpringShower(p: DecorPalette, m: DecorMotion) {
    val blue = p.accent
    val level = .56f + m.sway * .035f
    repeat(2) { i ->
        val w = .84f + i * .64f
        drawOval(blue.copy(alpha = .65f - i * .26f), Offset(-w / 2f, level - .12f * w),
            Size(w, .24f * w), style = Stroke(.041f))
    }
    val y = -.91f + .07f * m.sway2
    val drop = Path().apply {
        moveTo(0f, y)
        cubicTo(-.08f, y + .29f, -.48f, -.24f, -.46f, .035f)
        cubicTo(-.41f, .61f, .41f, .61f, .46f, .035f)
        cubicTo(.48f, -.24f, .08f, y + .29f, 0f, y)
        close()
    }
    paper(drop, blue)
    inkLine(Path().apply {
        moveTo(-.16f, -.26f)
        quadraticTo(-.38f, .01f, -.23f, .16f)
    }, Color.White.copy(alpha = .8f), .06f)
    drawCircle(Color.White.copy(alpha = .7f), .038f, Offset(-.115f, .246f))
    for (side in -1..1 step 2) {
        val u = (m.progress2 + if (side < 0) 0f else .5f) % 1f
        val x = .74f * side
        if (u < .65f) {
            val t = u / .65f
            drawDrop(Offset(x, -.67f + 1.12f * t * t), .195f, blue.copy(alpha = loopEnvelope(t, .2f, .1f)))
        } else {
            val t = (u - .65f) / .35f
            val w = .16f + .51f * t
            drawOval(blue.copy(alpha = loopEnvelope(t)), Offset(x - w / 2f, .54f - .14f * w), Size(w, .28f * w), style = Stroke(.034f))
        }
    }
}

/** 惊蛰。雷光映亮云底，闪电的起点藏在下层云后。 */
private fun DrawScope.drawSpringThunder(p: DecorPalette, m: DecorMotion) {
    val x = .065f * m.sway
    val light = m.sway2 * m.sway2
    val gold = p.accent.sunlit(.36f * light)
    drawCloud(Offset(x + .17f, -.41f), .82f, p.accent2.ink(.33f))
    val bolt = Path().apply {
        moveTo(-.045f, -.29f)
        lineTo(-.4f, .44f)
        lineTo(-.065f, .41f)
        lineTo(-.19f, 1.01f)
        lineTo(.42f, .14f)
        lineTo(.105f, .16f)
        lineTo(.31f, -.29f)
        close()
    }
    paper(bolt, gold, .034f)
    inkLine(Path().apply {
        moveTo(-.04f, -.06f)
        lineTo(-.26f, .345f)
        lineTo(.03f, .32f)
    }, gold.sunlit(.74f), .045f)
    drawCloud(Offset(x - .11f, -.29f), .88f, p.accent2)
    drawCloud(Offset(x - .14f, -.36f), .82f, p.accent2.sunlit(.2f + .22f * light))
    for (side in -1..1 step 2) {
        val t = (m.progress2 + if (side < 0) .24f else .72f) % 1f
        drawLine(p.accent2.copy(alpha = loopEnvelope(t)), Offset(.69f * side, .44f * t),
            Offset(.69f * side - .115f, .44f * t + .27f), .065f, StrokeCap.Round)
    }
}

/** 春分。竹篾交点为轴，两片纸翼和绸带一起迎风偏转。 */
private fun DrawScope.drawPaperKite(p: DecorPalette, m: DecorMotion) {
    rotate(m.sway * 8f, Offset.Zero) {
        val knot = Offset(0f, .47f)
        val bow = Offset(.23f * m.sway2, .76f)
        val ribbon = Path().apply {
            moveTo(knot.x, knot.y)
            quadraticTo(.24f, .58f, bow.x, bow.y)
            quadraticTo(-.27f, .91f, -.04f + .2f * m.sway, 1.03f)
        }
        inkLine(ribbon, p.accent2.ink(), .046f)
        val vertices = arrayOf(Offset(0f, -.98f), Offset(.81f, -.37f), knot, Offset(-.81f, -.37f))
        val center = Offset(0f, -.37f)
        repeat(4) { i ->
            val a = vertices[i]
            val b = vertices[(i + 1) % 4]
            paper(Path().apply {
                moveTo(center.x, center.y)
                lineTo(a.x, a.y)
                lineTo(b.x, b.y)
                close()
            }, if (i % 2 == 0) p.accent else p.accent2)
        }
        val bamboo = Color(0xFFFFDFA1)
        drawLine(bamboo, vertices[0], knot, .034f)
        drawLine(bamboo, vertices[1], vertices[3], .034f)
        for (side in -1..1 step 2) {
            val eye = Offset(.36f * side, -.45f)
            drawCircle(bamboo, .096f, eye)
            drawCircle(p.accent2.ink(.65f), .055f, eye)
            foldedPetal(bow, 74f * side, .23f, .163f, p.accent)
        }
        drawCircle(bamboo, .059f, bow)
        drawCircle(p.accent.ink(.52f), .061f, center)
    }
}

/** 谷雨。一芽两叶的春茶，雨滴顺叶尖滑落。 */
private fun DrawScope.drawTeaShoot(p: DecorPalette, m: DecorMotion) {
    val leaf = p.accent
    drawRain(Offset.Zero, .78f, p.overlay, m.progress2, count = 5)
    rotate(5f * m.sway, Offset(0f, .8f)) {
        val branch = Path().apply {
            moveTo(-.13f, .89f)
            quadraticTo(.14f, .28f, -.035f, -.44f)
        }
        inkLine(branch, leaf.ink(), .077f)
        val left = Offset(.004f, .23f)
        val right = Offset(.01f, .036f)
        foldedPetal(left, -54f, 1f, .52f, leaf)
        foldedPetal(right, 62f, .94f, .458f, leaf.sunlit(.18f))
        foldedPetal(Offset(.006f, -.11f), -9f, .76f, .296f, leaf.sunlit(.39f))
        val t = m.progress2
        val drop = right + Offset(.825f, -.43f + .92f * t * t)
        drawDrop(drop, .156f, p.overlay.copy(alpha = loopEnvelope(t, .1f, .34f)))
    }
}
