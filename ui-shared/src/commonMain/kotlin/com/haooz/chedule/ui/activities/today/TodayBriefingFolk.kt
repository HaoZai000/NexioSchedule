package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.*

private object Folk {
    val petal = motifPath("M0 0 C-30 -8 -33 -45 0 -76 C31 -47 30 -12 0 0Z")
    val edge = motifPath("M0 -11 Q-6 -34 0 -64")
    val coat = motifPath("M-23 -70 H23 L65 -52 L97 7 Q99 11 93 14 L62 31 L46 3 L58 77 Q0 96 -58 77 L-46 3 L-63 31 L-97 12 L-65 -52Z")
    val cuff = motifPath("M60 28 L93 10 M49 9 L82 -8")
    val lapel = motifPath("M-21 -70 L33 15 M21 -70 L0 -37")
    val collar = motifPath("M-22 -69 L0 -36 L22 -69Z")
    val trim = motifPath("M-62 63 Q0 82 62 63 M-60 74 Q0 93 60 74")
    val tie = motifPath("M30 16 Q14 46 47 49 M30 16 Q52 18 34 37")
    val lantern = motifPath("M-52 -54 C-49 -84 49 -84 52 -54 L39 59 Q0 75 -39 59Z")
    val gussets = motifPath("M-28 -78 L-19 63 H-44 L-59 -59Z M29 -78 L19 63 H48 L58 -59Z")
    val rib = motifPath("M-28 -78 L-19 63 M29 -78 L19 63 M-52 -46 Q0 -71 52 -46")
    val branch = motifPath("M-95 -44 Q-42 -94 75 -85")
    val twig = motifPath("M0 0 Q12 19 2 50 Q-8 75 4 96")
    val cup = motifPath("M-39 0 Q-32 37 0 37 Q32 37 39 0Z")
    val rim = motifPath("M-96 46 C-95 98 95 98 96 46 C87 75 -87 75 -96 46Z")
    val bun = motifPath("M-36 5 C-36 -45 36 -43 36 5 C36 37 -36 37 -36 5Z")
    val glint = motifPath("M-23 -5 Q-19 -17 -8 -20")
}

internal fun DrawScope.drawWaterLantern(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val amber = p.accent
    val water = p.accent2
    val ivory = Color(0xffffefbd)
    repeat(3) { i ->
        val d = if (i == 1) 1f else -1f
        val at = Offset((9f + 6f * m.sway2) * d, 53f + i * 16f)
        drawWave(at, 82f - i * 14f, 9f, water.copy(.68f - .1f * i), 5f)
        drawWave(at, 24f - i * 6f, 3f, amber.copy(.72f - .14f * i), 6f)
    }
    translate(6f * m.sway, 39f + 4f * m.sway2) {
        rotate(3f * m.sway2, Offset.Zero) {
            for (side in -1..1 step 2) {
                rotate(side * 37f, Offset.Zero) { paintMotif(Folk.petal, amber) }
            }
            drawCircle(Brush.radialGradient(listOf(amber.copy(.7f), amber.copy(0f)), Offset(0f, -80f), 60f),
                radius = 60f, center = Offset(0f, -80f))
            drawDecorRect(ivory, Offset(-17f, -62f), Size(34f, 54f), 6f)
            rotate(-7f * m.sway, Offset(0f, -63f)) {
                drawFlame(Offset(0f, -65f), 49f + 5f * m.sway2, amber)
                drawFlame(Offset(0f, -64f), 31f, ivory)
            }
            for (side in -1..1 step 2) rotate(side * (69f + 3f * m.sway), Offset.Zero) {
                scale(1f, 1.2f, Offset.Zero) {
                    paintMotif(Folk.petal, amber.mixWith(Color(0xffff8c6a), .6f))
                    traceMotif(Folk.edge, ivory.copy(.58f), 3.4f)
                }
            }
            scale(.94f, .72f, Offset.Zero) {
                paintMotif(Folk.petal, amber.mixWith(ivory, .32f))
                traceMotif(Folk.edge, ivory.copy(.68f), 4f)
            }
        }
    }
}

internal fun DrawScope.drawRobe(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val cloth = p.accent
    val fold = cloth.mixWith(Color(0xff24185b), .44f)
    val lining = cloth.mixWith(Color.White, .7f)
    val gold = p.accent2
    drawMatteCircle(Offset(73f, -64f), 20f, gold)
    rotate(m.sway * 3f, Offset(0f, -69f)) {
        paintMotif(Folk.coat, cloth, .21f, .24f)
        clipPath(Folk.coat) {
            for (side in -1..1 step 2) scale(side.toFloat(), 1f, Offset.Zero) {
                traceMotif(Folk.cuff, lining, 8f)
                drawLine(fold.copy(.54f), Offset(49f, -28f), Offset(43f, 10f), 6f)
            }
            drawPath(Folk.collar, fold)
            traceMotif(Folk.lapel, fold, 18f)
            traceMotif(Folk.lapel, lining, 9f)
            drawLine(fold, Offset(29f, 16f), Offset(39f, 91f), 5f)
            traceMotif(Folk.trim, lining, 4f)
            drawDecorRect(fold, Offset(-56f, 7f), Size(112f, 19f), 3f)
        }
        rotate(9f * m.sway2, Offset(30f, 16f)) { traceMotif(Folk.tie, gold, 5f) }
        drawMatteCircle(Offset(30f, 16f), 10f, gold)
        drawMatteCircle(Offset(30f, 16f), 6f, Color(0xff70cca6))
    }
}

internal fun DrawScope.drawSkyLantern(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val light = p.accent2.mixWith(Color(0xffffd568), .6f)
    val paper = p.accent
    for (side in -1..1 step 2) {
        translate(side * 80f, side * -42f + 15f * m.sway2) {
            scale(.28f, .28f, Offset.Zero) {
                paintMotif(Folk.lantern, paper.copy(.65f))
                drawMatteCircle(Offset(0f, 29f), 18f, light.copy(.83f))
            }
        }
    }
    translate(m.sway2 * 6f, 9f - m.sway * 14f) {
        rotate(m.sway * 6f, Offset.Zero) {
            drawPath(Folk.lantern, Brush.verticalGradient(listOf(paper, light), -73f, 55f))
            clipPath(Folk.lantern) {
                drawPath(Folk.gussets, paper.copy(.41f))
                traceMotif(Folk.rib, Color(0x7affefbd), 3f)
                val flame = Offset(0f, 42f)
                drawCircle(Brush.radialGradient(listOf(Color(0xfffff4bc), light.copy(0f)), flame, 67f),
                    radius = 67f, center = flame)
                drawStar(Offset.Zero, 18f, Color(0xffffedab))
            }
            drawMatteOval(Offset(-39f, 49f), Size(78f, 20f), paper.mixWith(Color.Black, .35f))
            drawFlame(Offset(0f, 59f), 28f + 4f * m.sway2, Color(0xffffed9a))
        }
    }
}

internal fun DrawScope.drawWillow(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val leaf = p.accent
    val bark = leaf.mixWith(Color(0xff72511e), .54f)
    val water = p.accent2
    traceMotif(Folk.branch, bark, 7f)
    repeat(4) { i ->
        // 从同一条二次曲线上取枝根，风吹时整枝绕根转。
        val t = .14f + i * .27f
        val u = 1f - t
        val x = -95f * u * u - 84f * u * t + 75f * t * t
        val y = -44f * u * u - 188f * u * t - 85f * t * t
        translate(x, y) {
            val len = when (i) { 1 -> .68f; 2 -> .54f; else -> .91f }
            rotate(-7f + 8f * m.sway + i * 1.6f * m.sway2, Offset.Zero) {
                scale(1f, len, Offset.Zero) {
                    traceMotif(Folk.twig, leaf, 3.8f)
                    repeat(5) { j ->
                        val side = if ((i + j) % 2 == 0) 1f else -1f
                        val root = Offset(if (j == 0) 4f else if (j == 1) 5f else 0f, 14f + j * 19f)
                        val green = if (j % 2 == 0) leaf else leaf.mixWith(Color(0xffb1d654), .5f)
                        drawLeaf(root, 35f, green, side * (147f + m.sway2 * 6f), .38f)
                    }
                }
            }
        }
    }
    drawWave(Offset(-6f * m.sway, 58f), 92f, 11f, water.copy(.7f), 5f)
    // 曲水流觞，双耳杯落在前后两道水纹之间。
    translate(9f + 22f * m.sway, 28f + m.sway2 * 3f) {
        rotate(6f * m.sway2, Offset.Zero) {
            for (side in -1..1 step 2) {
                drawMatteOval(Offset(36f * side - 15f, -4f), Size(30f, 15f), Color(0xffdb8b42))
            }
            paintMotif(Folk.cup, Color(0xffc75a3f))
            drawMatteOval(Offset(-39f, -10f), Size(78f, 21f), Color(0xffffd37a))
            drawMatteOval(Offset(-31f, -5f), Size(62f, 14f), Color(0xff934535))
        }
    }
    drawWave(Offset(4f + 8f * m.sway2, 69f), 64f, 8f, water, 5f)
    drawWave(Offset(-13f - m.sway * 13f, 85f), 47f, 7f, water.copy(.45f), 4f)
}

internal fun DrawScope.drawQingtuan(c: Offset, r: Float, p: DecorPalette, m: DecorMotion) = drawInMotif(c, r) {
    val jade = p.accent
    val leaf = jade.mixWith(Color(0xff155436), .56f)
    val porcelain = p.accent2.mixWith(Color(0xfff4f9df), .64f)
    drawMatteOval(Offset(-96f, 15f), Size(192f, 62f), porcelain)
    drawMatteOval(Offset(-84f, 21f), Size(168f, 45f), porcelain.mixWith(leaf, .27f))
    for (side in -1..1 step 2) {
        drawLeaf(Offset(30f * side, 39f), 88f, leaf, side * (42f + 5f * m.sway), .45f, porcelain.copy(.52f))
        drawLeaf(Offset(25f * side, 29f), 89f, jade, side * (18f + 6f * m.sway2), .38f, leaf)
    }
    repeat(3) { i ->
        val last = i == 2
        val center = when (i) {
            0 -> Offset(0f, -19f)
            1 -> Offset(-33f, 26f)
            else -> Offset(33f, 26f)
        }
        translate(center.x, center.y) {
            if (i > 0) drawOval(leaf.copy(.52f), Offset(-34f, 16f), Size(68f, 15f))
            paintMotif(Folk.bun, if (i == 0) jade else jade.mixWith(Color(0xffb0dc51), .23f), .22f, .25f)
            if (last) {
                rotate(17f, Offset.Zero) {
                    drawMatteOval(Offset(-21f, -20f), Size(51f, 43f), jade.mixWith(porcelain, .62f))
                    drawMatteOval(Offset(-15f, -14f), Size(39f, 32f), Color(0xff843f31))
                    drawMatteCircle(Offset(0f, -3f), 4f, Color(0xffbc7251))
                }
            } else {
                traceMotif(Folk.glint, Color(0x8afffec6), 5f)
                drawCircle(leaf.copy(.44f), 2.5f, Offset(13f, -7f))
                drawCircle(leaf.copy(.44f), 2.5f, Offset(20f, 1f))
            }
        }
    }
    paintMotif(Folk.rim, porcelain, .24f)
}
