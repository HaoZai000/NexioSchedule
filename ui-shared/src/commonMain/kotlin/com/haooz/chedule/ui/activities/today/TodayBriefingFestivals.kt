package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.haooz.softglass.shape.addContinuousRoundRect

private object FestivalArt {
    val popper = motifPath("M-88 77 Q-91 86 -80 83 L9 49 Q-29 37 -54 -12Z")
    val wrap = motifPath("M-82 40 Q-71 61 -41 71 M-66 10 Q-47 48 -10 59")
    val streamer = motifPath("M-20 16 C0 -12 53 9 66 26 C79 43 52 45 50 29 Q48 20 63 16")
    val roof = motifPath("M-89 8 Q-49 9 -18 -13 Q0 -23 18 -13 Q49 9 89 8 L74 22 L-74 22Z")
    val lintel = motifPath("M-89 8 Q-49 9 -18 -13 Q0 -23 18 -13 Q49 9 89 8")
    val packet = Path().apply {
        addContinuousRoundRect(128f, 145f, 11f)
        translate(Offset(-64f, -61f))
    }
    val flap = motifPath("M-71 -62 H71 V-38 Q0 51 -71 -38Z")
    val ear = motifPath("M0 3 C-10 -10 -13 -44 -2 -46 C10 -48 12 -12 0 3Z")
    val rice = motifPath("M-82 43 Q-47 -17 -14 -66 Q0 -88 17 -65 Q45 -23 81 45 Q90 63 66 66 Q0 70 -66 65 Q-94 62 -82 43Z")
    val leftWrap = motifPath("M-62 -45 Q-12 -12 79 30 L95 86 H-99Z")
    val rightWrap = motifPath("M65 -43 Q5 13 -85 43 L-102 79 L99 81Z")
    val bow = motifPath("M0 0 C-30 -32 -47 1 0 0 C32 -33 44 3 0 0 M0 0 Q-8 15 -19 22 M0 0 Q11 6 16 22")
    val petal = motifPath("M-3 3 C-16 -30 -10 -74 0 -73 C11 -71 17 -40 3 3Z")
    val willow = motifPath("M-97 -75 Q-68 -98 -10 -84 C-46 -66 -6 -45 -37 -4 M-52 -86 C-67 -52 -38 -35 -63 -6")
    val plane = motifPath("M-40 -5 L40 -23 L11 25 L-5 6 L-16 14 L-17 2Z")
    val paperFold = motifPath("M-17 2 L40 -23 L-5 6 L-16 14Z")
    val ice = Color(0xffececff)
    val gold = Color(0xffffcd62)
}

/** 日历顶端的代表插画。半径依照卡片的实测宽高换算，所有缎带和图案在底形内裁切。 */
internal fun DrawScope.drawFestiveMotif(
    decor: BriefingDecor, c: Offset, r: Float, p: DecorPalette, m: DecorMotion,
    isDark: Boolean, dayIndex: Int, totalDays: Int,
) = drawInMotif(c, r) {
    val gold = FestivalArt.gold
    when (decor) {
        BriefingDecor.NEW_YEAR -> {
            val t = (m.progress2 + .34f) % 1f
            drawBurst(Offset(18f, -28f), 78f, p.accent2, 13, t)
            drawBurst(Offset(-50f, -52f), 43f, p.accent, 8, (t + .53f) % 1f)
            rotate(6f * m.sway2, Offset(-80f, 76f)) {
                rotate(8f * m.sway, Offset(-20f, 16f)) {
                    traceMotif(FestivalArt.streamer, p.accent.mixWith(Color(0xffff7548), .37f), 5.5f)
                }
                paintMotif(FestivalArt.popper, p.accent)
                clipPath(FestivalArt.popper) { traceMotif(FestivalArt.wrap, gold, 15f) }
                val lip = Offset(-22f, 19f)
                rotate(43f, lip) {
                    drawMatteOval(lip - Offset(44f, 12f), Size(88f, 24f), gold)
                    drawOval(Color(0xffaf3140), lip - Offset(38f, 7f), Size(76f, 14f))
                }
            }
            repeat(5) { i ->
                val u = (t + .2f * i) % 1f
                val spark = Offset(-21f + (23 + i * 16) * u, 14f - 215f * u * (1f - u) + 34f * u)
                drawSparkle(spark, (8f + i) * loopEnvelope(u), if (i % 2 == 0) gold else p.accent)
            }
        }
        BriefingDecor.NEW_YEARS_EVE -> {
            val dial = Offset(-8f, -7f)
            drawBurst(dial, 95f, p.accent, 16, (m.progress2 + .12f) % 1f, hollow = true)
            drawBurst(Offset(61f, 48f), 39f, p.accent2, 8, (m.progress2 + .58f) % 1f)
            drawMatteCircle(dial + Offset(2f, 5f), 57f, Color(0xffb5774e))
            drawMatteCircle(dial, 56f, gold)
            drawMidnightClock(dial, 48f, p, m)
            drawArc(Color(0xaffeecd5), 206f, 58f, false, dial - Offset(53f, 53f),
                Size(106f, 106f), style = Stroke(3.2f, cap = StrokeCap.Round))
            drawSparkle(Offset(-49f, -44f), 7f + m.breath * 7f, Color.White)
        }
        BriefingDecor.NATIONAL_DAY -> {
            drawBurst(Offset(-49f, -48f), 54f, p.accent2, 12, (m.progress2 + .3f) % 1f)
            drawBurst(Offset(57f, -33f), 48f, p.accent, 8, (m.progress2 + .8f) % 1f)
            drawStar(Offset(0f, -55f), 25f + 4f * m.breath, p.accent2)
            val wall = p.accent.mixWith(Color(0xffbf2c33), .34f)
            drawDecorRect(wall, Offset(-65f, 15f), Size(130f, 45f), 4f)
            for (i in -2..2) drawLine(gold, Offset(24f * i, 21f), Offset(24f * i, 49f), 4f)
            paintMotif(FestivalArt.roof, Color(0xffeb9032))
            traceMotif(FestivalArt.lintel, gold, 6f)
            drawDecorRect(wall.mixWith(Color.Black, .11f), Offset(-91f, 49f), Size(182f, 39f), 6f)
            drawLine(gold, Offset(-92f, 48f), Offset(92f, 48f), 6f, StrokeCap.Round)
            for (i in -2..2) {
                val x = i * 32f
                drawLine(Color(0xff81252c), Offset(x, 67f + 3f * kotlin.math.abs(i)), Offset(x, 78f),
                    if (i == 0) 19f else 14f, StrokeCap.Round)
            }
        }
        BriefingDecor.LUNAR_EVE -> {
            val knot = Offset(68f, -67f)
            rotate(m.sway * 7f, knot) {
                repeat(5) { i -> drawLeaf(knot, 28f, p.accent, i * 72f, .76f) }
                drawCircle(gold, 7f, knot)
            }
            drawCloud(Offset(-51f, 59f), 48f, p.overlay, .6f)
            drawLantern(Offset(-6f, -1f), 82f, p.accent, p.accent2, m.sway, m.sway2)
        }
        BriefingDecor.SPRING_FESTIVAL -> {
            drawBurst(Offset(-51f, -55f), 50f, p.accent2, 9, (m.progress2 + .3f) % 1f)
            rotate(-12f + 3f * m.sway, Offset.Zero) {
                // 露出红包的金币在袋口之后，袋盖的金线只落在红纸上。
                val coin = Offset(23f, -59f - m.breath * 15f)
                drawMatteCircle(coin, 31f, gold)
                drawCircle(Color(0xffd18a36), 23f, coin, style = Stroke(3f))
                drawDecorRect(Color(0xffce7936), coin - Offset(7f, 7f), Size(14f, 14f), 3f)
                paintMotif(FestivalArt.packet, p.accent)
                clipPath(FestivalArt.packet) {
                    drawPath(FestivalArt.flap, Color(0xfff85a42))
                    traceMotif(FestivalArt.flap, gold.copy(alpha = .8f), 4f)
                }
                val seal = Offset(0f, 1f)
                drawMatteCircle(seal, 19f, gold)
                drawSparkle(seal, 13f, Color(0xfffff4b8))
                repeat(3) { i -> drawLeaf(Offset(0f, 62f), 22f, gold, (i - 1) * 56f, .47f) }
            }
        }
        BriefingDecor.LANTERN -> {
            drawMatteCircle(Offset(43f, -72f), 29f, p.accent2.mixWith(Color.White, .47f))
            drawLantern(Offset(55f, 22f), 53f, p.accent, gold, .8f * m.sway2, -m.sway)
            drawLantern(Offset(-37f, -5f), 73f, p.accent, gold, m.sway, m.sway2)
        }
        BriefingDecor.DRAGON_BOAT -> drawLeafParcel(p, m)
        BriefingDecor.MID_AUTUMN -> drawMoonRabbit(p, m, isDark)
        BriefingDecor.DOUBLE_NINTH -> drawGoldenFlower(p, m)
        BriefingDecor.LABA -> drawBowl(Offset.Zero, 100f, p, m, BowlFilling.Laba)
        BriefingDecor.QINGMING -> {
            drawRain(Offset.Zero, 97f, p.overlay, m.progress2)
            val branch = Color(0xff4c815e)
            rotate(-m.sway * 6f, Offset(-77f, -79f)) {
                traceMotif(FestivalArt.willow, branch, 3.8f)
                drawLeaf(Offset(-36f, -67f), 42f, p.accent, 142f + m.sway * 6f, .26f)
                drawLeaf(Offset(-59f, -55f), 42f, branch, -149f + m.sway * 7f, .23f)
            }
            drawSprout(Offset(16f, 9f), 84f, p.accent, branch, m.sway)
            drawWave(Offset(16f, 84f), 60f, 4f + 2f * m.sway2, branch.copy(alpha = .45f), 4f)
        }
        BriefingDecor.HOLIDAY -> {
            drawSun(Offset(-28f, -31f), 56f, p.accent, p.accent2, 10, .27f, m.spin)
            drawCloud(Offset(14f + 14f * m.sway, 3f), 68f, p.overlay)
            translate(53f + 7f * m.sway, -28f + 11f * m.sway2) {
                rotate(-9f + 7f * m.sway, Offset.Zero) {
                    paintMotif(FestivalArt.plane, Color(0xffedf9ff))
                    drawPath(FestivalArt.paperFold, Color(0xff77a5e0))
                }
            }
            drawHolidayDots(Offset(0f, 66f), 91f, p.accent, p.accent2, dayIndex, totalDays, m.breath)
        }
        else -> Unit
    }
}

private fun DrawScope.drawLeafParcel(p: DecorPalette, m: DecorMotion) {
    val dark = p.accent.mixWith(Color(0xff104939), .55f)
    val cord = Color(0xffffe5ae)
    rotate(4f * m.sway2, Offset.Zero) {
        translate(0f, 4f * m.sway) {
            // 露出糯米的一角，左右两层箬叶在正面交叠。叶脉、绑绳全部裁进粽身。
            paintMotif(FestivalArt.rice, Color(0xfffff1cf))
            clipPath(FestivalArt.rice) {
                for (i in -1..1) {
                    val rice = Offset(10f * i, -63f + 8f * kotlin.math.abs(i))
                    rotate(-28f, rice) { drawOval(Color(0xffffda98), rice, Size(6f, 10f)) }
                }
                paintMotif(FestivalArt.leftWrap, p.accent)
                for (i in 0..3) drawLine(p.accent2.copy(alpha = .65f), Offset(-60f, -29f + i * 10),
                    Offset(58f, 25f + i * 10), 2.8f)
                paintMotif(FestivalArt.rightWrap, dark)
                for (i in 0..3) drawLine(p.accent2.copy(alpha = .52f), Offset(61f, -29f + i * 12),
                    Offset(-72f, 47f + i * 12), 3f)
                drawLine(Color(0x772b4026), Offset(-95f, 28f), Offset(92f, 22f), 11f)
                drawLine(cord, Offset(-95f, 25f), Offset(92f, 19f), 7f)
            }
            translate(18f, 21f) {
                rotate(m.sway * 6f, Offset.Zero) {
                    traceMotif(FestivalArt.bow, cord, 5.5f)
                    drawMatteCircle(Offset.Zero, 6f, Color(0xffffc264))
                }
            }
        }
    }
    drawWave(Offset(7f * m.sway, 84f), 88f, 7f, p.accent.copy(alpha = .55f), 5f)
}

private fun DrawScope.drawMoonRabbit(p: DecorPalette, m: DecorMotion, dark: Boolean) {
    val moon = Offset(13f, -14f)
    val cloud = if (dark) p.overlay else p.overlay.mixWith(Color.White, .68f)
    val white = Color(0xfffffcf6)
    drawCircle(Brush.radialGradient(listOf(p.accent.copy(alpha = .41f), p.accent.copy(alpha = 0f)), moon, 108f),
        108f, moon, alpha = .6f + .35f * m.breath)
    drawMatteCircle(moon, 72f, p.accent.mixWith(Color(0xffffdd80), .4f), .11f, .28f)
    val spot = Color(0x3cd78843)
    drawCircle(spot, 13f, Offset(38f, -52f))
    drawCircle(spot, 6f, Offset(55f, -38f))
    drawCircle(spot, 9f, Offset(58f, 10f))
    drawCloud(Offset(47f - 7f * m.sway, 58f), 54f, cloud, .77f)
    val rabbit = Offset(-24f + 5f * m.sway, 7f)
    translate(rabbit.x, rabbit.y) {
        drawMatteOval(Offset(-38f, 13f), Size(54f, 49f), FestivalArt.ice)
        drawMatteCircle(Offset(-38f, 29f), 11f, white)
        for (i in -1..1 step 2) translate(-7f + i * 9f, -8f) {
            rotate(-13f + 16f * i + (if (i == 1) m.sway2 else m.sway) * 7f, Offset.Zero) {
                paintMotif(FestivalArt.ear, white, .05f)
                scale(.46f, .8f, Offset.Zero) { drawPath(FestivalArt.ear, Color(0xffffb1ab)) }
            }
        }
        drawMatteCircle(Offset.Zero, 24f, white, .085f)
        drawCircle(Color(0xff584056), 3.6f, Offset(9f, -5f))
        drawCircle(Color(0xffffb2ac), 4.7f, Offset(5f, 4f))
        drawCircle(Color(0xffc1847d), 2.4f, Offset(22f, 0f))
    }
    // 最前的云只托住身体下缘，留出完整脸颊。
    drawCloud(Offset(-36f + 5f * m.sway, 72f), 66f, cloud)
    drawSparkle(Offset(-76f, -63f), 8f + m.breath * 7f, Color.White)
}

private fun DrawScope.drawGoldenFlower(p: DecorPalette, m: DecorMotion) {
    val root = Offset(-3f, 93f)
    val bloom = Offset(-7f + 7f * m.sway, -17f)
    val green = Color(0xff638055)
    drawLine(green, root, bloom, 6f, StrokeCap.Round)
    drawLeaf(root, 73f, green, 58f + m.sway * 5f, .43f, Color(0x88d5e78a))
    drawLeaf(root, 57f, green.mixWith(Color.White, .1f), -56f + m.sway2 * 6f, .48f)
    translate(bloom.x, bloom.y) {
        // 三轮花瓣依次向内。每圈交错半瓣，外轮的暗金边留在相邻花瓣之间。
        for (ring in 0..2) {
            val k = 1f - .23f * ring + .03f * m.sway
            val color = p.accent.mixWith(p.accent2, ring * .27f)
            scale(k, k, Offset.Zero) {
                repeat(12) { i ->
                    rotate(i * 30f + ring * 15f + (6f - ring * 2f) * m.sway2, Offset.Zero) {
                        paintMotif(FestivalArt.petal, color, .16f, .26f)
                    }
                }
            }
        }
        drawMatteCircle(Offset.Zero, 19f, Color(0xffbd622a))
        repeat(7) { i -> rotate(i * 360f / 7f, Offset.Zero) { drawCircle(FestivalArt.gold, 3.8f, Offset(0f, 11f)) } }
    }
}
