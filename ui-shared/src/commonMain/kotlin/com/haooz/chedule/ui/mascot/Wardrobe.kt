package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser

private fun vector(d: String): Path = PathParser().parsePathString(d).toPath()

// 固定配饰只解析一次。轮廓优先，细线和高光在放大演出时才能看清。
private object Clothes {
    val hat = vector("M315 329 L411 88 Q415 75 428 89 L588 278 Q481 336 315 329Z")
    val santa = vector("M294 319 Q333 33 159 192 Q278 -32 499 74 Q589 115 631 262Z")
    val cap = vector("M192 206 L424 77 L718 130 L480 268Z")
    val brim = vector("M318 223 L349 341 Q435 378 603 293 L580 170Z")
    val leaf = vector("M0 0 Q-122 -133 8 -265 Q133 -128 0 0Z")
    val wizard = vector("M300 296 Q360 141 274 87 Q425 36 591 245Z")
    // 缎带随锥面弯曲。用帽身的内轮廓预裁出两端，留一线红边，避免粗笔画伸出帽沿。
    private val hatInside = Path().apply {
        addPath(hat)
        transform(Matrix().apply {
            translate(442f, 226f)
            scale(.923f, .923f)
            translate(-442f, -226f)
        })
    }
    val ribbons = Path.combine(PathOperation.Intersect, hatInside, vector(
        "M337 186 Q426 193 524 148 L533 173 Q440 221 330 214Z " +
            "M306 256 Q447 263 593 191 L601 222 Q454 295 300 287Z",
    ))
    val ribbonGold = Brush.linearGradient(
        listOf(Color(0xffffba53), Color(0xffffedac), Color(0xffffda78), Color(0xfff6a446)),
        Offset(357f, 235f), Offset(550f, 216f),
    )
    val hatFold = Path.combine(PathOperation.Intersect, hat, vector("M423 111 Q492 239 485 317 Q542 302 588 278Z"))
    val trim = vector("M336 308 Q456 309 563 272")
    val wizardBelt = Path.combine(PathOperation.Intersect, wizard,
        vector("M299 213 Q424 214 562 171 L574 202 Q448 244 297 245Z"))
    val velvetFold = vector("M274 119 Q311 54 429 82 Q324 84 327 279 Q332 139 274 119Z")
    val capSeam = vector("M230 199 L426 92 L683 137 M224 214 L479 252 L657 156")
    val capBand = vector("M336 267 Q447 332 597 243 L600 266 Q461 352 340 290Z")
    val wizardFold = vector("M308 98 Q423 83 514 198 L458 200 Q405 107 308 98Z")
    val moon = vector("M-6 -32 C-58 -13 -26 58 21 26 Q33 16 35 3 C7 28 -32 0 -6 -32Z")
    val leafShade = vector("M0 0 Q-122 -133 8 -265 Q-14 -152 0 0Z")
    val veins = vector("M0 -11 Q-8 -118 4 -230 M-3 -89 L-40 -128 M-3 -116 L43 -159 M-2 -164 L-29 -192")
    // 耳尖与追月演出的接触点一致，保留 56 单位的外弧，耳根稍收。
    val ear = vector("M-42 8 C-53 -70 -56 -126 -56 -179 C-56 -254 56 -254 56 -179 C56 -114 47 -37 40 10 C35 55 -36 56 -42 8Z")
    val earLining = vector("M-16 -12 C-28 -59 -34 -127 -25 -170 C-17 -207 24 -206 27 -163 C32 -111 20 -47 14 -11 C11 11 -8 14 -16 -12Z")
    val earRim = vector("M-43 -147 Q-50 -218 -7 -221 M-41 -123 L-40 -106")
    val earFur = Brush.linearGradient(listOf(Color.White, Color(0xfffff6fb), Color(0xffd9d6ff)),
        Offset(-24f, -207f), Offset(22f, 47f))
    val blush = Brush.verticalGradient(listOf(Color(0xfff592b1), Color(0xffffc7d7), Color(0xffffedf4)), -172f, 4f)
    val leafGreen = Brush.verticalGradient(listOf(Color(0xffa3e67a), Color(0xff38c995), Color(0xff0a9483)), -255f, 14f)
    val silk = Brush.linearGradient(listOf(Color(0xffff9275), Color(0xfff25151), Color(0xffc8314f)),
        Offset(410f, 727f), Offset(424f, 811f))
    val wool = Brush.linearGradient(listOf(Color.White, Color(0xfff5fcff), Color(0xffd2e8ff)),
        Offset(449f, 256f), Offset(461f, 337f))
    val pom = Brush.radialGradient(listOf(Color.White, Color(0xfff9fdff), Color(0xffd0e7fb)), Offset(-15f, -18f), 75f)
    val gold = Brush.radialGradient(
        listOf(Color(0xfffff7cb), Color(0xffffd267), Color(0xfff39541)), Offset(-.33f, -.47f), 1.48f,
    )
    val lampRib = vector("M-.29 -.8 C-.74 -.5 -.71 .51 -.29 .8 M.29 -.8 C.74 -.5 .71 .51 .29 .8")
    val fine = Stroke(7f, cap = StrokeCap.Round)
    val piping = Stroke(10f, cap = StrokeCap.Round)
    val fluting = Stroke(.044f, cap = StrokeCap.Round)
    val velvet = Brush.linearGradient(
        listOf(Color(0xffff896a), Color(0xfff7525a), Color(0xffbf2951)),
        Offset(301f, 142f), Offset(572f, 259f),
    )
    val magic = Brush.linearGradient(
        listOf(Color(0xffa68cff), Color(0xff7146ce), Color(0xff442a8c)),
        Offset(309f, 133f), Offset(554f, 272f),
    )
    val cloth = Brush.linearGradient(
        listOf(Color(0xff687bc0), Color(0xff354679)), Offset(283f, 101f), Offset(607f, 238f),
    )
    val lamp = Brush.radialGradient(
        listOf(Color(0xffffdb86), Color(0xffff7d47), Color(0xffdf3442)), Offset(-.109f, -.047f), 1.09f,
    )
}

internal val honey = Color(0xffffd579)
private val midnight = Color(0xff27355b)
private val scarlet = Color(0xffe54a53)

private fun DrawScope.goldButton(at: Offset, radius: Float) {
    translate(at.x, at.y) {
        scale(radius, radius, Offset.Zero) {
            drawCircle(Color(0x85b76946), 1.03f, Offset(.02f, .081f))
            drawCircle(Clothes.gold, 1f, Offset.Zero)
            drawCircle(Color.White, .21f, Offset(-.33f, -.434f))
        }
    }
}

internal fun DrawScope.drawOutfit(outfit: Outfit, sway: Float, lampScale: Float = 1f, detail: Float = 1f, progress: Float = 0f) {
    if (outfit == Outfit.Plain) return
    if (outfit == Outfit.Solstice || outfit == Outfit.Reindeer) seasonScarf(outfit, sway)
    if (outfit == Outfit.Lantern) {
        // 围巾固定在下沿，只有垂下的一端摆动。
        rotate(sway * 1.35f, Offset(347f, 777f)) {
            drawLine(scarlet, Offset(347f, 782f), Offset(310f, 887f), 86f, StrokeCap.Round)
            drawLine(honey, Offset(281f, 848f), Offset(357f, 875f), 15f)
            drawLine(Color(0xffffbe72), Offset(276f, 870f), Offset(351f, 897f), 8f, alpha = detail)
            if (detail > 0f) for (i in -1..1) drawLine(scarlet, Offset(310f + i * 23, 904f + i * 8),
                Offset(299f + i * 25 - sway, 937f + i * 8), 11f, StrokeCap.Round, alpha = detail)
        }
        drawLine(Color(0x3b494298), Offset(315f, 790f), Offset(595f, 740f), 97f, StrokeCap.Round)
        drawLine(Clothes.silk, Offset(312f, 778f), Offset(593f, 728f), 90f, StrokeCap.Round)
        drawLine(Color(0xffff9070), Offset(331f, 749f), Offset(557f, 709f), 11f, StrokeCap.Round)
        goldButton(Offset(360f, 772f), 23f)
    }
    rotate(sway, Offset(453f, 300f)) {
        when (outfit) {
            Outfit.Party -> {
                translate(0f, 13f) { drawPath(Clothes.hat, Color(0x322e4799)) }
                drawPath(Clothes.hat, Clothes.velvet)
                drawPath(Clothes.hatFold, Color(0x34ad2152))
                drawPath(Clothes.ribbons, Clothes.ribbonGold)
                drawPath(Clothes.trim, Color(0xffffad7f), alpha = detail, style = Clothes.fine)
                sparkle(Offset(446f, 230f), 18f * detail, Color.White)
                sparkle(Offset(415f, 148f), 12f * detail, Color.White)
                goldButton(Offset(418f, 78f), 41f)
            }
            Outfit.Lantern -> if (lampScale > 0f) {
                scale(lampScale, lampScale, Offset(315f, 302f)) {
                    drawLine(honey, Offset(310f, 300f), Offset(210f, 202f), 21f, StrokeCap.Round)
                    rotate(-sway * 1.55f, Offset(210f, 202f)) { lantern(Offset(207f, 310f), 97f) }
                }
            }
            Outfit.Bamboo -> {
                for (i in -1..1) rotate(i * 46f + i * sway * .31f, Offset(437f, 305f)) {
                    translate(437f, 305f) {
                        drawPath(Clothes.leaf, Clothes.leafGreen)
                        drawPath(Clothes.leafShade, if (i == 0) Color(0x56e6ff8c) else Color(0x47028376))
                        drawPath(Clothes.veins, Color(0xcce2ffb7), style = Clothes.piping)
                        if (i == 1 && detail > 0f) {
                            drawCircle(Color(0xa4c4fafd), 14f, Offset(-26f, -96f), alpha = detail)
                            drawCircle(Color.White, 6f, Offset(-31f, -101f), alpha = detail)
                        }
                    }
                }
                goldButton(Offset(437f, 305f), 32f)
            }
            Outfit.Rabbit -> {
                for (i in -1..1 step 2) {
                    val (x, y) = earBase(i)
                    // 两只耳朵的惯性不同，起跳和刹车时不完全平行。
                    rotate(earBend(i, sway), Offset(x, y)) {
                        translate(x, y) {
                            drawPath(Clothes.ear, Color(0x879e88c9), style = Clothes.piping)
                            drawPath(Clothes.ear, Clothes.earFur)
                            drawPath(Clothes.earLining, Clothes.blush)
                            drawPath(Clothes.earRim, Color.White, style = Clothes.fine, alpha = detail)
                        }
                    }
                }
                goldButton(Offset(640f, 234f), 53f)
                translate(639f, 231f) { drawPath(Clothes.moon, Color(0xfffffae4)) }
                sparkle(Offset(655f, 214f), 19f, Color.White)
            }
            Outfit.Santa -> {
                drawPath(Clothes.santa, Clothes.velvet)
                drawPath(Clothes.velvetFold, Color(0x67a52a48))
                drawLine(Color(0xffd3e5ff), Offset(300f, 335f), Offset(636f, 278f), 94f, StrokeCap.Round)
                drawLine(Clothes.wool, Offset(300f, 324f), Offset(636f, 267f), 88f, StrokeCap.Round)
                if (detail > 0f) for (i in 0..6) {
                    drawCircle(Clothes.wool, 31f, Offset(309f + 52f * i, 307f - 9f * i), alpha = detail)
                }
                val puff = Offset(160f - sway * .82f, 190f + sway * 1.17f)
                translate(puff.x, puff.y) {
                    drawCircle(Color(0xccb6d8fc), 62f, Offset(0f, 3f))
                    drawCircle(Clothes.pom, 60f, Offset.Zero)
                    sparkle(Offset(-23f, -23f), 24f * detail, Color.White)
                }
            }
            Outfit.Wizard -> {
                drawPath(Clothes.wizard, Clothes.magic)
                drawPath(Clothes.wizardFold, Color(0x4adac6ff))
                drawPath(Clothes.wizardBelt, Clothes.ribbonGold)
                drawLine(Color(0x42492e82), Offset(235f, 324f), Offset(671f, 249f), 76f, StrokeCap.Round)
                drawLine(Color(0xff453189), Offset(231f, 309f), Offset(667f, 234f), 71f, StrokeCap.Round)
                drawLine(Color(0xff9170de), Offset(231f, 287f), Offset(667f, 212f), 14f, StrokeCap.Round)
                translate(397f, 147f) { drawPath(Clothes.moon, Color(0xfffff1bd)) }
                sparkle(Offset(457f, 153f), 23f, Color.White)
                sparkle(Offset(353f, 188f), 12f * detail, Color.White)
                goldButton(Offset(287f, 91f), 31f)
                goldButton(Offset(453f, 227f), 26f)
            }
            Outfit.Graduate -> {
                drawPath(Clothes.brim, midnight)
                drawPath(Clothes.capBand, Color(0xff4b5c9a))
                translate(0f, 13f) { drawPath(Clothes.cap, Color(0x61334080)) }
                drawPath(Clothes.cap, Clothes.cloth)
                drawPath(Clothes.capSeam, Color(0x888eafff), style = Clothes.fine, alpha = detail)
                val pivot = Offset(670f, 150f)
                val eyelet = Offset(448f, 163f)
                drawLine(honey, eyelet, pivot, 15f)
                goldButton(eyelet, 20f)
                rotate(-sway * 1.84f, pivot) {
                    val tassel = Offset(688f, 327f)
                    drawLine(honey, pivot, tassel, 17f)
                    for (i in -1..1) drawLine(if (i == 0) honey else seaGold,
                        tassel + Offset(i * 5f, 10f), tassel + Offset(5f + i * 18f, 52f - i * i * 5f),
                        17f, StrokeCap.Round)
                    goldButton(tassel, 21f)
                }
            }
            Outfit.Plain -> Unit
            else -> seasonHat(outfit, sway, progress, detail)
        }
    }
}

internal fun DrawScope.lantern(at: Offset, radius: Float) {
    if (radius <= 0f) return
    translate(at.x, at.y) {
        scale(radius, radius, Offset.Zero) {
            drawLine(honey, Offset(0f, .8f), Offset(0f, 1.57f), .142f, StrokeCap.Round)
            drawCircle(seaGold, .151f, Offset(0f, 1.281f))
            drawOval(Clothes.lamp, Offset(-1f, -.886f), Size(2f, 1.772f))
            drawOval(Color(0x72ffd073), Offset(-.521f, -.883f), Size(1.042f, 1.766f))
            drawOval(Color(0x90fff4b4), Offset(-.197f, -.796f), Size(.394f, 1.592f))
            drawPath(Clothes.lampRib, Color(0xcaffdf8c), style = Clothes.fluting)
            drawCircle(Color(0xbcfffbd0), .107f, Offset(-.333f, -.344f))
            for (i in -1..1 step 2) {
                val y = .852f * i
                drawLine(honey, Offset(-.398f, y), Offset(.398f, y), .19f, StrokeCap.Round)
            }
        }
    }
}
