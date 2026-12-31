package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*

private object Relief {
    val sickle = motifPath("M7 -33 C30 -13 23 11 5 18 Q-8 23 -24 10 L-29 16 Q-12 38 12 28 C44 15 40 -16 7 -33Z")
    val hammer = motifPath("M-31 -6 L-13 -25 L-2 -23 L-11 -13 L22 20 L16 26 L-17 -7 L-24 1Z")
    val fold = motifPath("M18 -95 Q22 -40 9 38 H47 Q61 -40 57 -95Z")
    val ear = motifPath("M-4 83 C43 83 82 50 82 1 Q82 -39 51 -63")
    val beam = motifPath("M0 0 L0 -56 L15 -21Z")
    val ribbon = motifPath("M-59 40 Q0 65 59 40 L55 65 Q0 91 -55 65Z")
    val hose = motifPath("M-6 -55 C102 -62 37 17 79 36")
    val cylinder = motifPath("M-27 -44 C-52 -44 -61 -32 -61 -9 V61 Q-61 85 -39 85 H8 Q30 85 30 60 V-9 Q30 -44 -3 -44Z")
    val plinth = motifPath("M-25 -59 L-31 51 H31 L25 -59Z")
    val cap = motifPath("M-35 -75 L-24 -88 L24 -88 L35 -75Z")
    val drip = motifPath("M-25 -8 Q-13 -21 26 -8 V14 Q21 27 15 15 V6 Q10 -2 5 9 V27 C5 38 -8 38 -8 27 V10 Q-10 4 -15 12 Q-22 20 -25 9Z")
    val bookmark = motifPath("M-11 0 H11 V56 L0 46 L-11 56Z")
    val page = motifPath("M0 0 Q-42 -29 -69 -18 L-69 11 Q-31 5 0 26Z")
    val line = motifPath("M-55 -7 Q-36 -10 -12 2 M-55 2 Q-36 -1 -12 11")
    val pediment = motifPath("M-90 -34 L-6 -87 Q0 -91 6 -87 L90 -34Z")
    val dentil = motifPath("M-60 -42 L0 -78 L60 -42Z")
}

internal fun DrawScope.drawCpcFounding(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val gold = p.accent2.mixWith(Color(0xffffd753), .75f)
    val a = 13f * m.sway
    val b = 8f * m.sway2
    // 旗面与阴影共用一条裁切边，旗杆左侧始终固定。
    val flag = Path().apply {
        moveTo(-72f, -72f)
        cubicTo(-12f, -94f + a, 27f, -41f - a, 89f, -69f + b)
        lineTo(86f, 32f + b)
        cubicTo(28f, 59f - a, -12f, 7f + a, -72f, 29f)
        close()
    }
    paintMotif(flag, p.accent, .19f, .15f)
    clipPath(flag) {
        translate(a * .7f, 0f) {
            drawPath(Relief.fold, Color(0x21ffebc3))
            translate(21f, 0f) { drawPath(Relief.fold, Color(0x150d0918)) }
        }
        translate(-20f, -27f + a * .22f) {
            drawPath(Relief.sickle, gold)
            drawLine(gold, Offset(-10f, 10f), Offset(-31f, 31f), 9f, StrokeCap.Round)
            drawPath(Relief.hammer, gold)
        }
    }
    drawLine(gold.mixWith(Color.Black, .3f), Offset(-73f, -83f), Offset(-73f, 90f), 8f, StrokeCap.Round)
    drawMatteCircle(Offset(-73f, -86f), 10f, gold)
}

internal fun DrawScope.drawArmyDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val gold = p.accent
    val green = p.accent2
    repeat(2) { side -> scale(if (side == 0) 1f else -1f, 1f, Offset.Zero) {
        traceMotif(Relief.ear, green, 5f)
        repeat(6) { i ->
            rotate(-51f + i * 16f, Offset(0f, 1f)) {
                drawLeaf(Offset(82f, 0f), 38f, green, -26f, .44f)
                drawLeaf(Offset(82f, 0f), 34f, green.mixWith(gold, .28f), 22f, .42f)
            }
        }
    } }
    translate(0f, -22f) {
        val scale = 1f + .035f * m.breath
        scale(scale, scale, Offset.Zero) {
            drawStar(Offset.Zero, 66f, gold.mixWith(Color(0xffffed97), .6f))
            drawStar(Offset.Zero, 57f, gold)
            repeat(5) { i ->
                rotate(i * 72f, Offset.Zero) { drawPath(Relief.beam, Color(0x54ffedb4)) }
            }
        }
    }
    paintMotif(Relief.ribbon, Color(0xffd94538))
    repeat(3) { i -> drawStar(Offset(32f * (i - 1), if (i == 1) 63f else 59f), 8f, Color(0xffffdc85)) }
}

internal fun DrawScope.drawFireSafety(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val red = p.accent
    val metal = p.accent2.mixWith(Color(0xff374456), .55f)
    val grip = Offset(-17f, -72f)
    traceMotif(Relief.hose, metal, 10f)
    drawLine(metal, Offset(73f, 26f), Offset(87f, 42f), 19f, StrokeCap.Round)
    repeat(3) { i ->
        val t = (m.progress2 + i / 3f) % 1f
        drawCircle(Color.White.copy(.68f * loopEnvelope(t)), 6f + 5f * t, Offset(87f + (i - 1) * 12f * t, 57f + 31f * t))
    }
    drawDecorRect(metal, Offset(-32f, -66f), Size(30f, 34f), 7f)
    drawLine(metal, grip - Offset(0f, 4f), grip + Offset(0f, 24f), 9f, StrokeCap.Round)
    drawLine(metal, grip - Offset(31f, -6f), grip + Offset(38f, 6f), 8f, StrokeCap.Round)
    rotate(6f * m.sway2, grip) {
        drawLine(red, grip - Offset(34f, -2f), grip + Offset(38f, -15f), 9f, StrokeCap.Round)
    }
    paintMotif(Relief.cylinder, red, .28f, .25f)
    clipPath(Relief.cylinder) {
        drawDecorRect(Color.White.copy(.27f), Offset(-51f, -33f), Size(10f, 93f), 5f)
        drawLine(metal, Offset(-61f, 79f), Offset(32f, 79f), 14f)
    }
    val dial = Offset(4f, -48f)
    drawMatteCircle(dial, 18f, metal)
    drawCircle(Color(0xfff8f7e8), 13f, dial)
    rotate(13f * m.sway2, dial) { drawLine(red, dial, dial + Offset(5f, -7f), 4f, StrokeCap.Round) }
    drawDecorRect(Color(0xfffff6e3), Offset(-41f, -10f), Size(54f, 58f), 7f)
    drawFlame(Offset(-14f, 33f), 33f, red)
    drawLine(metal, Offset(-29f, 35f), Offset(1f, 3f), 5f, StrokeCap.Round)
}

private fun DrawScope.drawWhiteFlowers(c: Offset, size: Float, foliage: Color, sway: Float) {
    translate(c.x, c.y) {
        scale(size, size, Offset.Zero) {
            drawLeaf(Offset.Zero, 38f, foliage, -62f + 4f * sway)
            drawLeaf(Offset.Zero, 34f, foliage, 49f + 6f * sway)
            repeat(8) { i -> rotate(45f * i, Offset.Zero) {
                drawMatteOval(Offset(-6f, -19f), Size(12f, 20f), Color(0xfff8faff))
            } }
            drawMatteCircle(Offset.Zero, 7f, Color(0xffd6b46d))
        }
    }
}

internal fun DrawScope.drawMartyrs(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val stone = p.accent
    val light = stone.mixWith(Color.White, .32f)
    val edge = stone.mixWith(Color(0xff243854), .46f)
    paintMotif(Relief.cap, light)
    paintMotif(Relief.plinth, stone)
    drawDecorRect(edge, Offset(-38f, -76f), Size(76f, 15f), 3f)
    drawLine(light, Offset(-30f, -69f), Offset(30f, -69f), 3f)
    drawDecorRect(light, Offset(-16f, -51f), Size(32f, 82f), 3f)
    drawStar(Offset(0f, -31f), 13f, Color(0xfff7db96))
    repeat(3) { i ->
        val w = 42f + i * 18f
        drawDecorRect(if (i == 1) stone else edge, Offset(-w, 41f + 15f * i), Size(w * 2f, 16f), 3f)
    }
    for (side in -1..1 step 2) {
        drawWhiteFlowers(Offset(58f * side, 52f), 1.14f, edge, m.sway)
        drawWhiteFlowers(Offset(36f * side, 64f), .74f, edge, m.sway2)
    }
}

internal fun DrawScope.drawMemorialCandle(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val wax = p.accent.mixWith(Color(0xfffaf9ff), .58f)
    val gold = p.accent2
    val glow = Offset(0f, -48f)
    drawCircle(
        Brush.radialGradient(listOf(gold.copy(.48f), gold.copy(0f)), glow, 60f),
        radius = 60f, center = glow,
    )
    drawDecorRect(wax, Offset(-25f, -9f), Size(51f, 80f), 6f)
    paintMotif(Relief.drip, Color(0xfffaf8f2), .09f)
    drawMatteOval(Offset(-25f, -17f), Size(51f, 15f), Color(0xffffeecb))
    drawLine(Color(0xff614941), Offset(0f, -11f), Offset(0f, -29f), 4f, StrokeCap.Round)
    rotate(m.sway * 8f + m.sway2 * 3f, Offset(0f, -27f)) {
        drawFlame(Offset(0f, -28f), 55f + 5f * m.sway2, gold)
        drawFlame(Offset(0f, -27f), 34f, Color(0xfffff4c7))
    }
    val trim = p.accent.mixWith(Color(0xff565470), .62f)
    drawMatteOval(Offset(-66f, 63f), Size(132f, 22f), trim)
    drawWhiteFlowers(Offset(34f, 62f), 1.22f, trim, m.sway)
    drawWhiteFlowers(Offset(7f, 73f), .75f, trim, m.sway2)
}

internal fun DrawScope.drawBookStack(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val ink = p.accent.mixWith(Color(0xff164054), .32f)
    val paper = Color(0xffffefc9)
    repeat(3) { i ->
        val cover = when (i) {
            0 -> ink
            1 -> p.accent2
            else -> p.accent
        }
        translate(if (i == 1) 11f else -6f, 61f - 36f * i) {
            scale(if (i == 1) -1f else 1f, 1f, Offset.Zero) {
                val w = 80f - 6f * i
                drawDecorRect(cover, Offset(-w, -19f), Size(2f * w, 37f), 9f)
                drawDecorRect(paper, Offset(-w + 15f, -12f), Size(2f * w - 14f, 23f), 5f)
                drawLine(Color(0x44845230), Offset(-w + 35f, 1f), Offset(w - 2f, 1f), 3f)
            }
        }
    }
    translate(29f, -16f) {
        rotate(6f * m.sway, Offset.Zero) { paintMotif(Relief.bookmark, Color(0xffe3583c)) }
    }
    translate(0f, -56f) {
        repeat(2) { i ->
            scale(if (i == 1) -1f else 1f, 1f, Offset.Zero) {
                rotate(5f + 4f * m.sway, Offset(0f, 26f)) {
                    translate(0f, 5f) { drawPath(Relief.page, ink) }
                    paintMotif(Relief.page, paper, .11f)
                    traceMotif(Relief.line, ink.copy(.48f), 3f)
                }
            }
        }
    }
}

internal fun DrawScope.drawMuseum(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val gold = p.accent
    val shadow = p.accent2.mixWith(Color(0xff665038), .69f)
    val ivory = gold.mixWith(Color(0xfffff0cd), .72f)
    drawDecorRect(shadow, Offset(-73f, -30f), Size(146f, 86f), 3f)
    repeat(4) { i ->
        val x = i * 41f - 61.5f
        drawDecorRect(ivory, Offset(x - 10f, -18f), Size(20f, 72f), 3f)
        drawLine(shadow.copy(.32f), Offset(x + 4f, -15f), Offset(x + 4f, 46f), 5f)
        drawLine(Color.White.copy(.68f), Offset(x - 5f, -15f), Offset(x - 5f, 46f), 3f)
        drawDecorRect(gold, Offset(x - 15f, -23f), Size(30f, 10f), 3f)
        drawDecorRect(gold, Offset(x - 15f, 45f), Size(30f, 10f), 3f)
    }
    paintMotif(Relief.pediment, gold)
    paintMotif(Relief.dentil, shadow)
    drawMatteCircle(Offset(0f, -56f), 12f, ivory)
    drawDecorRect(ivory, Offset(-92f, -36f), Size(184f, 13f), 4f)
    repeat(3) { i ->
        val w = 76f + i * 9f
        drawDecorRect(if (i == 1) ivory else gold, Offset(-w, 55f + 10f * i), Size(w * 2f, 10f), 3f)
    }
    // 只让立柱接住走过廊下的光，屋顶和台阶保持静止。
    val x = -91f + m.progress * 182f
    for (i in 0..3) {
        val center = i * 41f - 61.5f
        val light = (1f - kotlin.math.abs(center - x) / 38f).coerceAtLeast(0f) * loopEnvelope(m.progress)
        if (light > 0f) drawDecorRect(Color.White.copy(.6f * light), Offset(center - 10f, -13f), Size(20f, 58f), 2f)
    }
}
