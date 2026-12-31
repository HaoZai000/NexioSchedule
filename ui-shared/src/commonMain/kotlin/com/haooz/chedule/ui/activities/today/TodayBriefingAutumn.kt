package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawAutumnTerm(decor: BriefingDecor, p: DecorPalette, m: DecorMotion) {
    when (decor) {
        BriefingDecor.TERM_LIQIU -> drawGinkgo(p, m)
        BriefingDecor.TERM_CHUSHU -> drawSilkFan(p, m)
        BriefingDecor.TERM_BAILU -> drawMorningDew(p, m)
        BriefingDecor.TERM_QIUFEN -> drawEquinox(p, m)
        BriefingDecor.TERM_HANLU -> drawWildGeese(p, m)
        BriefingDecor.TERM_SHUANGJIANG -> drawMaple(p, m)
        else -> Unit
    }
}

/** 立秋。银杏叶的两片扇面有一处深缺口，叶脉从同一柄端放射。 */
private fun DrawScope.drawGinkgo(p: DecorPalette, m: DecorMotion) {
    val t = m.progress
    drawLeaf(Offset(.646f + .145f * m.sway2, -.72f + 1.51f * t), .304f,
        p.accent.copy(alpha = loopEnvelope(t)), 45f + m.spin, .61f)
    withTransform({
        translate(-.074f + .07f * m.sway, .083f * m.sway2)
        rotate(-14f + 10f * m.sway, Offset.Zero)
    }) {
        val base = Offset(0f, .43f)
        inkLine(Path().apply {
            moveTo(0f, .36f)
            quadraticTo(.017f, .797f, .25f, .978f)
        }, p.accent.ink(), .055f)
        val leaf = Path().apply {
            moveTo(base.x, base.y)
            quadraticTo(-.29f, .06f, -.89f, -.28f)
            quadraticTo(-.92f, -.518f, -.69f, -.54f)
            quadraticTo(-.63f, -.78f, -.402f, -.725f)
            quadraticTo(-.18f, -.925f, -.057f, -.759f)
            lineTo(.01f, -.302f)
            lineTo(.11f, -.747f)
            quadraticTo(.289f, -.88f, .4f, -.72f)
            quadraticTo(.71f, -.794f, .762f, -.524f)
            quadraticTo(.965f, -.418f, .844f, -.204f)
            quadraticTo(.35f, .043f, base.x, base.y)
            close()
        }
        paper(leaf, p.accent.mixWith(p.accent2, .54f), .025f)
        clipPath(leaf) {
            for (i in -4..4) {
                val x = .24f * i
                val vein = Path().apply {
                    moveTo(base.x, base.y)
                    quadraticTo(.51f * x, -.34f, x, -.91f + .534f * x * x)
                }
                inkLine(vein, p.accent.ink(.32f).copy(alpha = .51f), .026f)
            }
        }
    }
}

/** 处暑。每片纸褶共用相邻扇骨的角度，收扇时图案和弧形包边同步收拢。 */
private fun DrawScope.drawSilkFan(p: DecorPalette, m: DecorMotion) {
    val pivot = Offset(0f, .54f)
    val half = 52f + m.sway * 11f
    val wood = p.accent.ink(.35f)
    fun ray(i: Int, r: Float): Offset {
        val a = (i - 5) * half * PI.toFloat() / 900f
        return pivot + Offset(sin(a), -cos(a)) * r
    }
    for (i in 0..10) drawLine(wood, ray(i, -.18f), ray(i, 1.153f), .037f, StrokeCap.Round)
    for (i in 0 until 10) {
        val a = ray(i, .415f)
        val b = ray(i, 1.16f)
        val d = ray(i + 1, 1.16f)
        val e = ray(i + 1, .415f)
        val fold = Path().apply {
            moveTo(a.x, a.y)
            lineTo(b.x, b.y)
            lineTo(d.x, d.y)
            lineTo(e.x, e.y)
            close()
        }
        drawPath(fold, if (i % 2 == 0) p.accent2 else p.accent2.ink(.23f))
        drawLine(p.accent.sunlit(.64f), ray(i, 1.025f), ray(i + 1, 1.025f), .043f, StrokeCap.Round)
        drawLine(wood, b, d, .036f, StrokeCap.Round)
    }
    for (i in 0..10 step 10) drawLine(wood, pivot, ray(i, 1.16f), .069f, StrokeCap.Round)
    val end = pivot + Offset(.107f * m.sway2, .285f)
    drawLine(wood, pivot, end, .032f, StrokeCap.Round)
    foldedPetal(end, 180f - m.sway2 * 14f, .215f, .154f, p.accent)
    drawCircle(wood, .104f, pivot)
    drawCircle(p.accent.sunlit(.56f), .058f, pivot)
}

/** 白露。叶脊是一条二次曲线，三颗水珠取叶脊上的点做支撑，阴影跟着接触点走。 */
private fun DrawScope.drawMorningDew(p: DecorPalette, m: DecorMotion) {
    val leaf = p.accent
    rotate(-4f + 4f * m.sway, Offset.Zero) {
        val blade = Path().apply {
            moveTo(-.978f, .593f)
            quadraticTo(-.4f, -.478f, 1.015f, -.31f)
            quadraticTo(.324f, .65f, -.978f, .593f)
            close()
        }
        paper(blade, leaf)
        val ridge = Path().apply {
            moveTo(-.978f, .593f)
            quadraticTo(-.15f, .095f, 1.015f, -.31f)
        }
        inkLine(ridge, leaf.sunlit(.6f), .036f)
        repeat(3) { i ->
            val t = .235f + .265f * i + .036f * m.sway2
            val u = 1f - t
            val foot = Offset(-.978f * u * u - .3f * u * t + 1.015f * t * t, .593f * u * u + .19f * u * t - .31f * t * t)
            val r = when (i) {
                0 -> .159f
                1 -> .295f
                else -> .131f
            }
            val center = foot - Offset(.24f, .77f) * r
            drawOval(leaf.ink(.54f).copy(alpha = .48f), foot - Offset(.78f, .2f) * r, Size(1.74f * r, .51f * r))
            val light = center - Offset(.34f, .39f) * r
            val glass = Brush.radialGradient(listOf(Color.White, p.overlay, leaf.ink(.14f)), light, 1.46f * r)
            drawCircle(glass, r, center)
            drawCircle(leaf.ink(.39f), r, center, style = Stroke(.018f))
            drawCircle(Color.White, .213f * r, light)
        }
    }
}

/** 秋分。圆形的昼夜两侧各有山色，日月的高度相反，山脊压在前面。 */
private fun DrawScope.drawEquinox(p: DecorPalette, m: DecorMotion) {
    val disc = Path().apply { addOval(Rect(-.9f, -.9f, .9f, .9f)) }
    clipPath(disc) {
        val sky = Path().apply {
            moveTo(-1f, .27f)
            lineTo(-.51f, -.056f)
            lineTo(-.18f, .16f)
            lineTo(.33f, -.19f)
            lineTo(.64f, .035f)
            lineTo(1f, -.11f)
            lineTo(1f, 1f)
            lineTo(-1f, 1f)
            close()
        }
        for (day in listOf(true, false)) {
            val tone = if (day) p.accent else p.accent2
            clipRect(if (day) -1f else 0f, -1f, if (day) 0f else 1f, 1f) {
                drawCircle(if (day) tone.sunlit(.45f) else tone.ink(.21f), .93f, Offset.Zero)
                if (day) {
                    drawCircle(Color(0xFFFFFAE2), .206f, Offset(-.415f, -.378f - .076f * m.sway))
                } else {
                    val y = -.42f + .076f * m.sway
                    drawPath(Path().apply {
                        moveTo(.333f, y - .19f)
                        cubicTo(.057f, y - .05f, .318f, y + .33f, .53f, y + .094f)
                        cubicTo(.322f, y + .157f, .254f, y - .055f, .333f, y - .19f)
                        close()
                    }, Color.White)
                    drawSparkle(Offset(.62f, -.29f), .055f + .034f * m.breath, Color.White)
                }
                drawPath(sky, tone.ink(.23f))
                drawPath(Path().apply {
                    moveTo(-1f, .09f)
                    cubicTo(-.45f, .52f, .47f, .06f, 1f, .34f)
                    lineTo(1f, 1f)
                    lineTo(-1f, 1f)
                    close()
                }, tone.ink(.52f))
            }
        }
        drawLine(Color.White.copy(alpha = .54f), Offset(0f, -.9f), Offset(0f, .9f), .024f)
    }
    inkLine(disc, p.accent2.ink(.26f), .032f)
}

/** 寒露。三只雁的翼尖相位错开，远雁在后，领雁的长颈从翅膀下面伸出。 */
private fun DrawScope.drawWildGeese(p: DecorPalette, m: DecorMotion) {
    drawMatteCircle(Offset(.41f, -.53f), .377f, p.accent2)
    fun goose(x: Float, y: Float, size: Float, phase: Float, body: Color) {
        val flap = sin(8f * PI.toFloat() * m.progress + phase)
        withTransform({
            translate(x, y + .047f * flap)
            scale(size, size, Offset.Zero)
        }) {
            val tip = -.55f - .371f * flap
            paper(Path().apply {
                moveTo(-.22f, 0f)
                quadraticTo(.03f, tip, .197f, tip - .028f)
                quadraticTo(.248f, -.25f, .112f, .05f)
                close()
            }, body.sunlit(.23f))
            paper(Path().apply {
                moveTo(-.78f, -.046f)
                cubicTo(-.26f, -.045f, -.176f, -.148f, .35f, -.046f)
                quadraticTo(.71f, -.364f, .89f, -.172f)
                lineTo(1f, -.12f)
                lineTo(.735f, -.098f)
                quadraticTo(.04f, .432f, -.78f, -.046f)
                close()
            }, body)
            paper(Path().apply {
                moveTo(.176f, .04f)
                cubicTo(-.137f, tip * .86f, -.485f, tip * .81f, -.928f, tip)
                quadraticTo(-.55f, tip * .35f, -.419f, .019f)
                quadraticTo(-.083f, .173f, .176f, .04f)
                close()
            }, body.ink(.29f))
            drawCircle(Color.White, .04f, Offset(.785f, -.20f))
        }
    }
    goose(-.62f, -.4f, .401f, 1.4f, p.accent)
    goose(-.48f, .717f, .436f, 2.2f, p.accent)
    goose(.383f + .067f * m.sway, .184f, .648f, 0f, p.accent.ink(.16f))
}

/** 霜降。锯齿枫叶两侧的霜晶沿主脉生长，冰亮边只出现在朝光的一侧。 */
private fun DrawScope.drawMaple(p: DecorPalette, m: DecorMotion) {
    rotate(12f + 6f * m.sway, Offset.Zero) {
        val base = Offset(0f, .49f)
        inkLine(Path().apply {
            moveTo(0f, .35f)
            quadraticTo(.06f, .75f, -.16f, 1.02f)
        }, p.accent.ink(), .063f)
        val leaf = Path().apply {
            moveTo(0f, -.96f)
            lineTo(.19f, -.535f)
            lineTo(.357f, -.65f)
            lineTo(.293f, -.145f)
            lineTo(.681f, -.487f)
            lineTo(.662f, -.274f)
            lineTo(.975f, -.238f)
            lineTo(.678f, .098f)
            lineTo(.865f, .18f)
            lineTo(.475f, .305f)
            lineTo(.504f, .556f)
            lineTo(base.x, base.y)
            lineTo(-.504f, .556f)
            lineTo(-.475f, .305f)
            lineTo(-.865f, .18f)
            lineTo(-.678f, .098f)
            lineTo(-.975f, -.238f)
            lineTo(-.662f, -.274f)
            lineTo(-.681f, -.487f)
            lineTo(-.293f, -.145f)
            lineTo(-.357f, -.65f)
            lineTo(-.19f, -.535f)
            close()
        }
        paper(leaf, p.accent)
        clipPath(leaf) {
            clipRect(-1f, -1f, 0f, 1f) {
                inkLine(leaf, p.overlay.copy(alpha = .8f), .114f)
            }
            val vein = p.accent.sunlit(.72f)
            drawLine(vein, base, Offset(0f, -.818f), .037f)
            for (side in -1..1 step 2) {
                drawLine(vein, Offset(0f, .28f), Offset(side * .802f, -.153f), .033f)
                drawLine(vein, Offset(0f, .03f), Offset(side * .243f, -.346f), .028f)
            }
            drawSparkle(Offset(-.39f, .062f), .12f + .052f * m.breath, Color.White)
            drawSparkle(Offset(.158f, -.318f), .083f + .06f * (1f - m.breath), Color.White)
        }
    }
}
