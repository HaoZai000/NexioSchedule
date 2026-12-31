package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.PI
import kotlin.math.sin

private object Gift {
    val stem = motifPath("M7 91 Q-10 45 1 -17")
    val ruffle = motifPath("M0 0 Q-22 -10 -24 -38 L-18 -37 Q-17 -52 -8 -45 L-4 -51 Q2 -54 6 -45 Q16 -52 17 -40 Q29 -46 21 -29 Q18 -13 0 0Z")
    val calyx = motifPath("M-32 -20 L-12 -16 L-4 -24 L7 -16 L27 -22 Q18 4 -2 9 Q-19 5 -32 -20Z")
    val shirt = motifPath("M-39 -83 L-78 -66 Q-86 -63 -86 -49 L-86 64 Q-86 77 -70 77 H70 Q86 77 86 64 V-49 Q86 -63 78 -66 L39 -83Z")
    val neck = motifPath("M-41 -83 H41 L0 -38Z")
    val collar = motifPath("M1 -58 L39 -83 L62 -72 L38 -23Z")
    val pocket = motifPath("M38 8 H73 V38 L55 46 L38 38Z")
    val tie = motifPath("M-10 -37 L-25 65 L0 89 L25 65 L10 -37Z")
    val knot = motifPath("M-24 -55 Q0 -64 24 -55 L11 -32 Q0 -26 -11 -32Z")
    val bridge = motifPath("M-86 76 Q0 12 86 76")
    val tail = motifPath("M0 7 Q-25 34 -53 34 L-45 26 L-55 25 L-9 -2Z")
    val wing = motifPath("M4 5 Q-32 13 -45 -36 Q-30 -27 -21 -29 Q-5 -25 4 5Z")
    val feather = motifPath("M0 4 Q-19 5 -29 -19 Q-10 -16 0 4Z")
    val beak = motifPath("M24 -15 L40 -11 L23 -6Z")
    val bristles = motifPath("M-21 5 Q-26 48 -51 79 Q-18 98 53 80 Q23 48 21 5Z")
    val blade = motifPath("M-6 4 Q-12 -61 4 -97 Q9 -76 9 -35 L7 5Z")
    val shank = motifPath("M0 -2 Q3 28 -16 49")
    val bag = motifPath("M-57 -36 H57 L72 68 Q74 81 61 81 H-61 Q-74 81 -72 68Z")
    val side = motifPath("M41 -36 H57 L72 68 Q74 81 61 81 H50Z")
    val handle = motifPath("M-32 -21 C-35 -112 35 -112 32 -21")
    val string = motifPath("M32 -21 Q56 -22 67 0")
    val tag = motifPath("M0 0 L22 16 V55 H-22 V16Z")
    val loop = motifPath("M0 0 C28 -43 61 2 35 7 Q26 10 0 0Z")
    val ribbon = motifPath("M0 0 Q9 22 32 27 L19 32 L16 44 Q3 31 0 0Z")
    val cap = motifPath("M-76 13 L-63 -57 Q0 -81 63 -57 L76 13Z")
    val piping = motifPath("M-56 -48 Q0 -68 56 -48")
    val pulse = motifPath("M-78 62 H-39 L-25 45 L-10 84 L6 38 L19 62 H54")
}

internal fun DrawScope.drawMothersDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val pink = p.accent
    val green = p.accent2
    rotate(6f * m.sway, Offset(7f, 91f)) {
        traceMotif(Gift.stem, green, 7f)
        drawLeaf(Offset(2f, 69f), 85f, green, -51f, .34f, Color.White.copy(.4f))
        drawLeaf(Offset(-2f, 46f), 70f, green.mixWith(Color(0xffadd148), .35f), 53f + 6f * m.sway2, .38f, green)
        paintMotif(Gift.calyx, green)
        translate(-2f, -9f) {
            // 每层花瓣从同一花托向外翻，中心的短瓣始终遮住根部。
            repeat(3) { row ->
                val h = 1.58f - row * .38f
                repeat(5 - row) { i ->
                    rotate((i - (4 - row) * .5f) * (32f + m.sway2 * 2.5f) - 5f, Offset.Zero) {
                        scale(h * .93f, h, Offset.Zero) {
                            paintMotif(Gift.ruffle, pink.mixWith(Color(0xffffd2ce), row * .24f + i % 2 * .12f))
                        }
                    }
                }
            }
        }
    }
    drawHeart(Offset(79f, -66f + 7f * m.sway2), 14f + m.breath * 4f, pink)
}

internal fun DrawScope.drawFathersDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val cloth = p.accent2.mixWith(Color(0xffb8dafa), .56f)
    val navy = p.accent.mixWith(Color(0xff183870), .44f)
    paintMotif(Gift.shirt, cloth)
    paintMotif(Gift.neck, navy)
    paintMotif(Gift.pocket, cloth.mixWith(Color.White, .23f))
    drawLine(navy.copy(.36f), Offset(38f, 12f), Offset(73f, 12f), 4f)
    drawCircle(Color.White, 4f, Offset(56f, 25f))
    rotate(m.sway * -7f, Offset(0f, -45f)) {
        translate(5f, 5f) { drawPath(Gift.tie, navy.copy(.18f)) }
        paintMotif(Gift.tie, navy)
        clipPath(Gift.tie) {
            repeat(4) { i ->
                val y = -9f + i * 26f
                drawLine(cloth.copy(.55f), Offset(-26f, y), Offset(26f, y - 18f), 7f)
                drawLine(cloth.copy(.45f), Offset(-26f, y + 8f), Offset(26f, y - 10f), 2f)
            }
        }
        drawDecorRect(Color(0xffffcb68), Offset(-16f, 24f), Size(34f, 6f), 2f)
    }
    paintMotif(Gift.knot, navy.mixWith(Color.White, .13f))
    repeat(2) { side -> scale(if (side == 0) 1f else -1f, 1f, Offset.Zero) {
        translate(0f, 6f) { drawPath(Gift.collar, navy.copy(.17f)) }
        paintMotif(Gift.collar, Color(0xfff9fcff), .12f)
    } }
}

internal fun DrawScope.drawQixi(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val gold = p.accent2.mixWith(Color(0xffffe99c), .5f)
    val ink = Color(0xff212853)
    val plumage = p.accent.mixWith(Color(0xff557ad3), .66f)
    drawCircle(gold.copy(.14f), 40f + 6f * m.breath, Offset(0f, -52f))
    drawMatteCircle(Offset(0f, -52f), 30f, gold)
    traceMotif(Gift.bridge, gold.copy(.58f), 4f)
    repeat(7) { i ->
        val x = (i - 3) * 25f
        drawSparkle(Offset(x, 44f + x * x * .00433f), 7f + 4f * sin(m.spin * PI.toFloat() / 180f + i), gold)
    }
    repeat(2) { side ->
        val direction = if (side == 0) 1f else -1f
        scale(direction, 1f, Offset.Zero) {
            translate(-46f + 4f * m.sway, 7f + direction * (8f + 6f * m.sway2)) {
                paintMotif(Gift.tail, plumage)
                drawMatteOval(Offset(-24f, -9f), Size(49f, 32f), Color(0xfff9f5ff))
                drawPath(Gift.beak, gold)
                drawMatteCircle(Offset(15f, -10f), 16f, ink)
                drawCircle(Color.White, 3.6f, Offset(21f, -13f))
                drawCircle(Color(0xffffa3ad), 4f, Offset(13f, -5f))
                rotate(-8f + 21f * m.sway2 * direction, Offset.Zero) {
                    paintMotif(Gift.wing, ink)
                    paintMotif(Gift.feather, plumage)
                }
            }
        }
    }
}

internal fun DrawScope.drawXiaonian(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val straw = p.accent.mixWith(Color(0xffffbd57), .56f)
    val wood = straw.mixWith(Color(0xff743216), .65f)
    repeat(3) { i ->
        val t = (m.progress2 + i / 3f) % 1f
        drawSparkle(Offset(56f + t * 40f, 55f - i * 16f - t * 28f), 12f * loopEnvelope(t), straw)
    }
    // 糖瓜的糖丝收在两端，扫帚停在下方。
    repeat(2) { i ->
        val sugar = p.accent2.mixWith(Color(0xffffd78b), .6f)
        translate(36f + 32f * i, -56f + 16f * i) {
            drawMatteOval(Offset(-27f, -20f), Size(54f, 40f), sugar)
            drawMatteOval(Offset(-16f, -21f), Size(32f, 42f), sugar, .17f, .19f)
            drawMatteOval(Offset(-6f, -21f), Size(12f, 42f), sugar, .14f, .38f)
        }
    }
    translate(-6f + m.sway2 * 9f, -6f) {
        rotate(-28f + 12f * m.sway2, Offset.Zero) {
            drawLine(wood, Offset(0f, -94f), Offset(0f, 14f), 12f, StrokeCap.Round)
            drawCircle(Color(0xffde4831), 8f, Offset(0f, -90f))
            paintMotif(Gift.bristles, straw)
            clipPath(Gift.bristles) {
                for (i in -3..3) drawLine(wood.copy(.52f), Offset(i * 4f, 8f), Offset(i * 15f, 91f), 3.4f)
            }
            drawDecorRect(Color(0xffd84933), Offset(-26f, -2f), Size(52f, 24f), 7f)
            drawLine(Color(0xffffbd62), Offset(-26f, 9f), Offset(26f, 9f), 4f)
        }
    }
}

internal fun DrawScope.drawLongtaitou(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val steel = p.accent.mixWith(Color(0xffa5deec), .48f)
    val gold = p.accent2
    rotate(-19f + m.sway * 4f, Offset.Zero) {
        repeat(2) { i ->
            scale(if (i == 0) 1f else -1f, 1f, Offset.Zero) {
                rotate(18f + 14f * m.sway2, Offset.Zero) {
                    traceMotif(Gift.shank, gold, 11f)
                    val grip = Offset(-22f, 66f)
                    drawCircle(gold, 20f, grip, style = Stroke(10f))
                    drawArc(Color.White.copy(.45f), 170f, 91f, false, grip - Offset(20f, 20f), Size(40f, 40f), style = Stroke(3f))
                    paintMotif(Gift.blade, steel, .28f, .32f)
                    clipPath(Gift.blade) {
                        drawLine(Color.White.copy(.7f), Offset(1f, -95f), Offset(7f, 0f), 6f)
                    }
                }
            }
        }
        drawMatteCircle(Offset.Zero, 12f, gold)
        drawCircle(steel.mixWith(Color.Black, .44f), 5f, Offset.Zero)
    }
    drawSparkle(Offset(66f, -48f), 9f + 7f * m.sway2, gold)
}

internal fun DrawScope.drawDoubleEleven(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val paper = p.accent
    val gold = p.accent2.mixWith(Color(0xffffce5b), .55f)
    val fold = paper.mixWith(Color.Black, .27f)
    paintMotif(Gift.bag, paper)
    drawPath(Gift.side, fold.copy(.58f))
    drawLine(fold.copy(.6f), Offset(-56f, -31f), Offset(56f, -31f), 7f)
    repeat(2) { i ->
        drawMatteCircle(Offset(i * 64f - 32f, -21f), 8f, fold)
    }
    traceMotif(Gift.handle, gold, 8f)
    drawHeart(Offset(-11f, 20f), 30f, Color(0xffffedca))
    traceMotif(Gift.string, gold, 4f)
    translate(67f, 0f) {
        rotate(6f + 15f * m.sway2, Offset.Zero) {
            translate(-3f, 5f) { drawPath(Gift.tag, fold.copy(.26f)) }
            paintMotif(Gift.tag, gold)
            drawCircle(fold, 4.5f, Offset(0f, 14f))
            drawLine(fold, Offset(-8f, 42f), Offset(8f, 26f), 4f, StrokeCap.Round)
            drawCircle(fold, 3.6f, Offset(-9f, 27f))
            drawCircle(fold, 3.6f, Offset(9f, 41f))
        }
    }
    drawSparkle(Offset(-80f, -60f), 11f + 5f * m.sway2, gold)
}

internal fun DrawScope.drawWomensDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val green = Color(0xff59aa73)
    val bow = Offset(0f, 52f)
    rotate(4f * m.sway, bow) {
        drawLeaf(bow, 111f, green, -52f, .32f, Color(0xffaed974))
        drawLeaf(bow, 105f, green, 56f, .38f, Color(0xffaed974))
        repeat(3) { i ->
            val head = Offset((i - 1) * 45f, if (i == 1) -54f else -14f + m.sway2 * 5f * (i - 1))
            drawLine(green, bow + Offset((1 - i) * 9f, 30f), head, 7f, StrokeCap.Round)
            val flower = when (i) {
                0 -> p.accent.mixWith(Color.White, .48f)
                1 -> p.accent
                else -> p.accent.mixWith(Color(0xffffab57), .66f)
            }
            val h = if (i == 1) 1f else .78f
            repeat(5) { j ->
                rotate(72f * j + m.sway2 * 8f, head) {
                    drawMatteCircle(head - Offset(0f, 22f * h), 18f * h, flower)
                }
            }
            drawMatteCircle(head, 12f * h, Color(0xffffdf78))
        }
    }
    translate(bow.x, bow.y) {
        repeat(2) { i -> scale(if (i == 0) 1f else -1f, 1f, Offset.Zero) {
            rotate(6f * m.sway2, Offset.Zero) { paintMotif(Gift.ribbon, p.accent2) }
            paintMotif(Gift.loop, p.accent2, .13f, .36f)
        } }
        drawMatteCircle(Offset.Zero, 11f, p.accent2)
    }
}

internal fun DrawScope.drawNursesDay(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val trim = p.accent.mixWith(Color(0xff5087ce), .63f)
    val beat = m.sway2.coerceAtLeast(0f)
    paintMotif(Gift.cap, p.accent.mixWith(Color.White, .42f))
    clipPath(Gift.cap) {
        traceMotif(Gift.piping, trim, 4f)
        translate(0f, -21f) {
            val s = 1f + .12f * beat
            scale(s, s, Offset.Zero) {
                repeat(2) { i -> rotate(i * 90f, Offset.Zero) {
                    drawDecorRect(p.accent2, Offset(-8f, -22f), Size(16f, 44f), 3f)
                } }
            }
        }
    }
    drawDecorRect(trim, Offset(-82f, 6f), Size(164f, 21f), 8f)
    traceMotif(Gift.pulse, trim, 5f)
    drawHeart(Offset(63f, 59f), 20f + 7f * beat, p.accent2)
}
