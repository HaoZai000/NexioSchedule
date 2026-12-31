package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.PI
import kotlin.math.cos

private object Keepsake {
    val branch = motifPath("M0 82 Q40 77 76 43")
    val pot = motifPath("M-48 47 L-39 83 Q-37 91 -26 91 H26 Q37 91 39 83 L48 47Z")
    val tree = motifPath("M0 40 Q-7 -14 4 -56 M-3 4 L-39 -27 M-1 -17 L28 -39")
    val handle = motifPath("M-21 6 L-12 79 Q-11 88 1 88 Q11 88 12 79 L21 6Z")
    val bowl = motifPath("M-44 -5 L-25 24 Q0 32 25 24 L44 -5Z")
    val flame = motifPath("M0 9 C-60 -12 -14 -50 -19 -65 Q-3 -57 -7 -44 Q14 -59 8 -95 C61 -44 28 -38 33 -29 L43 -41 Q49 -4 0 9Z")
    val blade = motifPath("M-2 3 L-62 -68 Q-62 -73 -56 -73 L-2 -73 Q32 -72 -2 3Z")
    val fold = motifPath("M-2 3 L-24 -24 Q-9 -64 3 -72 Q26 -56 -2 3Z")
    val page = motifPath("M0 12 Q38 -8 81 -5 L81 52 Q44 51 0 69Z")
    val cover = motifPath("M-90 0 Q-47 -4 0 18 Q47 -4 90 0 L90 62 Q58 58 0 79 Q-58 58 -90 62Z")
    val nib = motifPath("M0 0 L-12 -25 H12Z")
    val fir = motifPath("M0 -63 C-14 -53 -33 -13 -74 15 Q-83 24 -65 28 Q-7 38 0 33 Q31 38 68 28 Q84 24 74 15 C36 -18 16 -51 0 -63Z")
    val flock = motifPath("M-62 6 Q-41 20 -26 7 Q-13 20 0 12 Q17 23 34 10 Q53 16 65 5")
    val tinsel = motifPath("M-44 -15 Q-6 18 52 -8")
    val love = motifPath("M0 43 C-8 43 -58 10 -53 -21 C-50 -49 -16 -53 0 -31 C14 -55 52 -49 53 -19 C55 8 9 43 0 43Z")
    val flap = motifPath("M-76 3 L-15 -57 Q0 -69 15 -57 L76 3 L0 61Z")
    val front = motifPath("M-76 76 L-8 24 Q0 18 8 24 L76 76Z")
    val cap = motifPath("M-54 39 Q-56 -35 -91 -49 Q-29 -61 0 -9 Q36 -71 87 -57 Q53 -31 54 39Z")
    val peak = motifPath("M-35 22 Q-35 -51 6 -79 Q30 -61 31 20Z")
    val rhombus = motifPath("M0 -11 L9 0 L0 11 L-9 0Z")
}

internal fun DrawScope.drawLaborDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val metal = p.accent.mixWith(Color(0xffeb9936), .38f)
    val brass = metal.mixWith(Color.Black, .22f)
    translate(0f, -20f) {
        repeat(8) { i -> rotate(m.spin / 4f + 45f * i, Offset.Zero) {
            drawDecorRect(metal, Offset(-12f, -74f), Size(24f, 31f), 5f)
        } }
        drawMatteCircle(Offset.Zero, 59f, metal, .2f, .26f)
        drawCircle(brass, 48f, Offset.Zero, style = Stroke(4f))
        drawMatteCircle(Offset.Zero, 31f, Color(0xff465b7a))
        drawCircle(Color(0xffffda84), 18f, Offset.Zero, style = Stroke(7f))
        repeat(4) { i -> rotate(m.spin / 4f + 90f * i, Offset.Zero) {
            drawCircle(Color(0xffffe0a2), 4f, Offset(38f, 0f))
        } }
    }
    for (dir in -1..1 step 2) scale(dir.toFloat(), 1f, Offset.Zero) {
        rotate(m.sway * 3f, Offset(0f, 82f)) {
            traceMotif(Keepsake.branch, p.accent2, 4.5f)
            for (i in 0..2) {
                val t = .2f + .275f * i
                val root = Offset(80f * t - 4f * t * t, 82f - 10f * t - 29f * t * t)
                drawLeaf(root, 27f, p.accent2, 109f - 12f * i, .48f)
                drawLeaf(root, 25f, p.accent2.mixWith(Color.Black, .18f), 6f + 8f * i, .53f)
            }
        }
    }
}

internal fun DrawScope.drawTreePlanting(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val clay = p.accent2.mixWith(Color(0xffdf8152), .53f)
    val bark = clay.mixWith(Color.Black, .35f)
    rotate(4f * m.sway, Offset(0f, 39f)) {
        for (i in -1..1) {
            val center = Offset(40f * i, if (i == 0) -52f else -18f)
            val color = p.accent.mixWith(Color(0xff16725a), .26f - i * .14f)
            drawMatteCircle(center, if (i == 0) 44f else 36f, color, .21f, .2f)
            drawMatteCircle(center - Offset(16f, 6f), 23f, color, .08f, .19f)
        }
        traceMotif(Keepsake.tree, bark, 7f)
        drawLeaf(Offset(-3f, 14f), 31f, p.accent, 55f, .54f, Color(0x9bddff9d))
        drawLeaf(Offset(-27f, -36f), 22f, Color(0xffbfdf69), -55f, .49f)
    }
    paintMotif(Keepsake.pot, clay)
    drawDecorRect(clay.mixWith(Color.White, .2f), Offset(-56f, 36f), Size(112f, 17f), 5f)
    drawLeaf(Offset(-8f, 81f), 29f, Color(0xffffe0b6), 42f, .63f, clay)
    val t = m.progress
    val seed = Offset(78f + 10f * m.sway2, -17f + 99f * t)
    drawLeaf(seed, 25f, p.accent.copy(alpha = loopEnvelope(t)), m.spin, .53f)
}

internal fun DrawScope.drawYouthDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val gold = p.accent2.mixWith(Color(0xffffdd84), .55f)
    rotate(12f, Offset.Zero) {
        paintMotif(Keepsake.handle, Color(0xff995537))
        clipPath(Keepsake.handle) {
            repeat(4) { i -> drawLine(gold, Offset(-23f, 41f + i * 11), Offset(22f, 23f + i * 11), 4f) }
        }
        rotate(m.sway2 * 6f, Offset.Zero) {
            scale(1f, .97f + .07f * m.sway2, Offset.Zero) {
                paintMotif(Keepsake.flame, p.accent, .2f, .17f)
                scale(.54f, .59f, Offset.Zero) { drawPath(Keepsake.flame, gold) }
            }
        }
        paintMotif(Keepsake.bowl, gold, .29f)
        drawDecorRect(p.accent, Offset(-46f, -6f), Size(92f, 12f), 5f)
    }
    for (i in -1..1 step 2) drawStar(Offset(i * 69f, -30f + 22f * i), 10f + m.breath * 6f, gold)
}

internal fun DrawScope.drawChildrensDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val hub = Offset(0f, -12f)
    drawLine(Color(0xffbd8256), Offset(0f, 92f), hub, 9f, StrokeCap.Round)
    translate(0f, hub.y) {
        val turn = m.spin + 15f * m.sway2
        repeat(4) { i ->
            val paper = when (i) { 0 -> p.accent; 1 -> Color(0xff52bcb6); 2 -> p.accent2; else -> Color(0xff8c83e9) }
            rotate(turn + 90f * i, Offset.Zero) {
                paintMotif(Keepsake.blade, paper, .11f, .12f)
                paintMotif(Keepsake.fold, paper.mixWith(Color.White, .42f), .21f)
            }
        }
        drawMatteCircle(Offset.Zero, 13f, Color(0xffffedbb))
        drawCircle(Color(0xffef8755), 5f, Offset.Zero)
    }
}

internal fun DrawScope.drawTeachersDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val cover = p.accent.mixWith(Color(0xff99452b), .45f)
    paintMotif(Keepsake.cover, cover)
    drawDecorRect(Color(0xffe25254), Offset(-59f, 43f), Size(15f, 44f), 3f)
    for (i in -1..1 step 2) scale(i.toFloat(), 1f, Offset.Zero) {
        paintMotif(Keepsake.page, if (i == -1) Color(0xffffe6ba) else Color(0xfffff6da), .11f)
        clipPath(Keepsake.page) {
            repeat(3) { line ->
                val y = 20f + 13f * line
                drawLine(Color(0x77b17c66), Offset(13f, y), Offset(69f, y - 12f), 3.4f, StrokeCap.Round)
            }
        }
    }
    // 笔尖和墨迹使用同一条页内基线，右行落笔，返回时抬笔。
    val t = m.progress2
    val u = .5f - .5f * cos(t * 2f * PI.toFloat())
    val ink = Color(0xff455784)
    val start = Offset(13f, 33f)
    val line = Offset(40f, -60f / 7f)
    val tip = start + line * u
    // 落笔后留下整行墨迹，回程末段才淡去。
    val end = if (t < .5f) tip else start + line
    drawLine(ink.copy(alpha = loopEnvelope(t, .035f, .23f)), start, end, 4.8f, StrokeCap.Round)
    val lift = (-m.sway2).coerceAtLeast(0f)
    translate(tip.x, tip.y - 12f * lift * lift) {
        rotate(19f + 3f * m.sway2, Offset.Zero) {
            drawDecorRect(p.accent2, Offset(-12f, -106f), Size(24f, 82f), 3f)
            drawLine(Color(0xffffdf7b), Offset(-5f, -87f), Offset(-5f, -29f), 5f)
            drawDecorRect(Color(0xffec7278), Offset(-12f, -113f), Size(24f, 17f), 5f)
            drawDecorRect(ink, Offset(-12f, -98f), Size(24f, 7f), 2f)
            drawPath(Keepsake.nib, Color(0xffedbd84))
            scale(.39f, .38f, Offset.Zero) { drawPath(Keepsake.nib, ink) }
        }
    }
}

internal fun DrawScope.drawChristmas(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val snow = Color(0xfffffcf2)
    val red = Color(0xffef4a50)
    val gold = p.accent2.mixWith(Color(0xffffd05b), .6f)
    drawDecorRect(Color(0xff985a3e), Offset(-27f, 42f), Size(30f, 46f), 5f)
    translate(-12f, 0f) {
        for (i in 0..2) {
            val k = 1f - i * .201f
            translate(0f, 29f - 36f * i) {
                scale(k, k, Offset.Zero) {
                    paintMotif(Keepsake.fir, p.accent.mixWith(Color(0xff114941), .35f - .16f * i))
                    clipPath(Keepsake.fir) {
                        traceMotif(Keepsake.tinsel, gold, 4.5f)
                        traceMotif(Keepsake.flock, snow.copy(alpha = .9f), 9f)
                        for (side in -1..1 step 2) {
                            val point = Offset(side * 26f, -2f)
                            drawMatteCircle(point, 8.8f, if (side == 1) gold else red)
                            drawCircle(snow, 3f, point - Offset(2f, 3f), alpha = .61f + side * .39f * m.sway2)
                        }
                    }
                }
            }
        }
        drawStar(Offset(0f, -80f), 21f + 4f * m.breath, gold)
        drawSparkle(Offset(-3f, -84f), 12f * m.breath, Color.White)
    }
    drawDecorRect(red, Offset(27f, 49f), Size(59f, 43f), 6f)
    drawDecorRect(red.mixWith(Color.White, .15f), Offset(23f, 40f), Size(67f, 14f), 4f)
    drawDecorRect(gold, Offset(50f, 40f), Size(12f, 52f), 1f)
    for (i in -1..1 step 2) drawLeaf(Offset(56f, 41f), 23f, gold, 50f * i + 4f * m.sway, .52f)
}

internal fun DrawScope.drawValentines(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val paper = Color(0xffffc6bc)
    val flap = p.accent.mixWith(paper, .42f)
    paintMotif(Keepsake.flap, flap)
    drawDecorRect(flap, Offset(-76f, 0f), Size(152f, 79f), 9f)
    translate(0f, -28f - 18f * m.breath) {
        rotate(5f * m.sway2, Offset.Zero) {
            paintMotif(Keepsake.love, p.accent)
            drawArc(Color(0xffffb2bd), 192f, 70f, false, Offset(-43f, -35f), Size(37f, 34f),
                style = Stroke(6f, cap = StrokeCap.Round))
        }
    }
    // 信封两侧折页压住爱心下端，封蜡最后盖上。
    for (dir in -1..1 step 2) scale(dir.toFloat(), 1f, Offset.Zero) {
        drawLine(paper, Offset(-66f, 15f), Offset(-11f, 46f), 17f, StrokeCap.Round)
    }
    paintMotif(Keepsake.front, paper, .09f)
    drawMatteCircle(Offset(0f, 34f), 14f, p.accent)
    drawSparkle(Offset(0f, 34f), 9f, Color(0xffffedb7))
    drawHeart(Offset(68f, -49f + m.sway2 * 7f), 15f, p.accent)
}

internal fun DrawScope.drawAprilFools(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val red = p.accent2
    val gold = p.accent.mixWith(Color(0xffffdc62), .42f)
    val iris = Color(0xff7553c8)
    rotate(m.sway * 6f, Offset(0f, 35f)) {
        paintMotif(Keepsake.cap, red)
        paintMotif(Keepsake.peak, iris)
        clipPath(Keepsake.peak) {
            repeat(3) { i -> translate(2f, -45f + i * 26f) { drawPath(Keepsake.rhombus, gold) } }
        }
        for (point in listOf(Offset(-88f, -49f), Offset(6f, -79f), Offset(86f, -57f))) {
            drawMatteCircle(point, 12f, gold, .2f, .31f)
            drawCircle(Color(0xfffff8c8), 3f, point - Offset(3f, 4f))
        }
        drawDecorRect(gold, Offset(-62f, 18f), Size(124f, 28f), 10f)
        repeat(5) { i -> translate((i - 2) * 23f, 32f) {
            drawPath(Keepsake.rhombus, if (i % 2 == 0) iris else red)
        } }
    }
    for (i in 0..4) {
        val t = (m.progress + i * .2f) % 1f
        val tip = Offset((i - 2f) * 35f + m.sway * 4f, 51f + 49f * t)
        rotate(180f * t, tip) {
            drawLine(if (i % 2 == 0) iris else red, tip, tip + Offset(10f, 0f), 6f, alpha = loopEnvelope(t))
        }
    }
}
