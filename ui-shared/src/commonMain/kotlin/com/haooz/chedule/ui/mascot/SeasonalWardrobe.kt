package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import com.haooz.softglass.shape.addContinuousRoundRect

// 帽檐以额头为原点。用同一套零件画帽饰和手中道具，前后两层分别跟随身体和帽轴。
internal object Trinket {
    fun cut(d: String) = PathParser().parsePathString(d).toPath()
    fun box(w: Float, h: Float, r: Float) = Path().addContinuousRoundRect(w, h, r).apply {
        translate(Offset(-w / 2f, -h / 2f))
    }
    val gold = Color(0xffffbb39)
    val red = Color(0xffe84043)
    val cream = Color(0xfffff3cc)
    val green = Color(0xff309f79)
    val blue = Color(0xff27468a)
    val vine = Color(0xff175f58)
    val rose = Color(0xffff638b)
    val star = cut("M0 -100 L29 -36 L96 -31 L47 15 L59 81 L0 50 L-59 81 L-47 15 L-96 -31 L-29 -36Z")
    val heart = cut("M0 83 C-24 77 -111 -7 -82 -56 Q-51 -99 0 -52 Q51 -99 82 -56 C111 -7 24 77 0 83Z")
    val petal = cut("M0 3 C-70 -45 -32 -111 0 -84 C35 -104 69 -49 0 3Z")
    val leaf = cut("M0 0 Q-16 -94 110 -88 Q109 4 0 0Z")
    val wing = cut("M0 0 C36 -11 31 -81 128 -83 Q123 -47 96 -34 L119 -35 Q106 -3 78 0 L94 5 Q57 35 0 0Z")
    val cap = cut("M-177 2 C-197 -203 184 -205 177 2 Q4 52 -177 2Z")
    val brim = cut("M-191 -25 Q0 -3 191 -25 Q219 3 187 19 Q0 53 -187 19 Q-220 7 -191 -25Z")
    val felt = cut("M-145 12 L-172 -173 Q-174 -211 -135 -211 H135 Q174 -211 172 -173 L145 12Z")
    val chin = cut("M-177 0 Q-216 -222 0 -196 Q216 -222 177 0 L117 31 L-117 31Z")
    val swirl = cut("M-32 -29 Q0 -67 30 -26 C47 7 14 36 -19 19 C-47 1 -3 -31 2 -4")
    val ingot = cut("M-100 -29 Q0 -10 100 -29 L74 25 Q0 57 -74 25Z")
    val fold = cut("M0 2 L-74 -79 Q-73 -83 -64 -83 L0 -83 Q39 -83 0 2Z")
    val curl = cut("M-141 2 Q-129 -123 -237 -132 Q-104 -183 -28 -35 L-16 -17 L0 -211 Q76 -174 55 -59 Q132 -198 238 -130 Q136 -114 155 2Z")
    val umbrella = cut("M-228 -30 Q-194 -178 0 -193 Q197 -177 228 -30 Q181 -67 127 -24 Q80 -65 0 -22 Q-59 -66 -124 -23 Q-166 -60 -228 -30Z")
    val canopy = cut("M0 -193 Q-99 -148 -124 -23 Q-51 -65 0 -22 Q65 -67 127 -24 Q98 -145 0 -193Z")
    val beret = cut("M-154 -4 C-350 -98 46 -258 172 -115 Q242 -42 155 -4Z")
    val pen = box(232f, 48f, 9f)
    val nib = cut("M-115 -24 L-168 0 L-115 24Z")
    val plume = cut("M-15 0 Q8 -178 197 -191 L138 -122 L179 -137 Q151 -32 -15 0Z")
    val antler = cut("M96 19 Q209 -81 181 -212 M168 -88 Q231 -93 252 -134 M186 -139 Q139 -138 123 -175")
    val band = cut("M-267 95 C-274 -173 280 -186 287 62")
    val scarf = cut("M-261 4 Q3 45 252 -7")
    val lip = cut("M-30 -3 Q-140 40 -223 -19 Q-248 -60 -187 -61 L-47 -59Z")
    val stalk = cut("M-5 -31 Q25 -70 0 -94")
    val silk = Brush.linearGradient(listOf(Color(0xffff995e), red, Color(0xff9b1e46)), Offset(-131f, -156f), Offset(94f, 32f))
    val feltBlue = Brush.linearGradient(listOf(Color(0xff6177db), blue, Color(0xff202654)), Offset(-90f, -190f), Offset(152f, 19f))
    val amber = Brush.linearGradient(listOf(cream, gold, Color(0xffe97f1a)), Offset(-112f, -154f), Offset(105f, 0f))
    val berry = Brush.linearGradient(listOf(Color(0xffffc7bb), rose, Color(0xffb42c71)), Offset(-59f, -79f), Offset(77f, 83f))
    val hands = Stroke(10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
}

internal inline fun DrawScope.ornament(at: Offset, radius: Float, content: DrawScope.() -> Unit) {
    if (radius <= 0f) return
    withTransform({
        translate(at.x, at.y)
        scale(radius / 100f, radius / 100f, Offset.Zero)
    }, content)
}

internal fun DrawScope.dial(at: Offset, radius: Float, hand: Float) = ornament(at, radius) {
    drawCircle(Trinket.gold, 100f, Offset.Zero)
    drawCircle(Trinket.cream, 82f, Offset.Zero)
    repeat(12) { i -> rotate(i * 30f, Offset.Zero) {
        drawCircle(Trinket.blue, if (i % 3 == 0) 7f else 4f, Offset(0f, -67f))
    } }
    rotate(hand * .25f, Offset.Zero) { drawLine(Trinket.blue, Offset.Zero, Offset(0f, -37f), 14f, StrokeCap.Round) }
    rotate(hand, Offset.Zero) { drawLine(Trinket.red, Offset.Zero, Offset(0f, -57f), 12f, StrokeCap.Round) }
    drawCircle(Trinket.blue, 10f, Offset.Zero)
}

internal fun DrawScope.flower(at: Offset, radius: Float, color: Color) = ornament(at, radius) {
    repeat(5) { i -> rotate(i * 72f, Offset.Zero) { drawPath(Trinket.petal, color) } }
    drawCircle(Trinket.cream, 28f, Offset.Zero)
    drawCircle(Trinket.gold, 17f, Offset.Zero)
}

internal fun DrawScope.littlePumpkin(at: Offset, r: Float) = ornament(at, r) {
    val flesh = Color(0xffff8a27)
    drawPath(Trinket.stalk, Trinket.vine, style = Stroke(17f, cap = StrokeCap.Round))
    ornament(Offset(1f, -69f), 38f) { drawPath(Trinket.leaf, Trinket.green) }
    for (side in -1..1 step 2) {
        val x = side * 52f
        drawOval(Color(0xffda5f16), Offset(x - 48, -49f), Size(96f, 110f))
        drawOval(flesh, Offset(x * .62f - 46f, -57f), Size(92f, 126f))
    }
    drawOval(Color(0xffffb83e), Offset(-41f, -43f), Size(82f, 118f))
    drawArc(Trinket.cream, 192f, 47f, false, Offset(-66f, -44f), Size(68f, 91f), style = Trinket.hands)
}

internal fun DrawScope.seasonHat(outfit: Outfit, sway: Float, progress: Float, detail: Float) {
    translate(453f, 300f) {
        rotate(-9.5f, Offset.Zero) {
            val a = Trinket
            when (outfit) {
                Outfit.Midnight -> {
                    drawPath(a.felt, a.feltBlue)
                    clipPath(a.felt) { drawLine(a.gold, Offset(-180f, -58f), Offset(180f, -58f), 37f) }
                    drawPath(a.brim, a.blue)
                    dial(Offset(0f, -113f), 82f, 360f * progress - 58f)
                    sparkle(Offset(116f, -167f), 31f, a.cream)
                }
                Outfit.Lion -> {
                    drawPath(a.chin, a.silk)
                    for (side in -1..1 step 2) {
                        val ear = Offset(side * 169f, -114f)
                        drawCircle(a.cream, 68f, ear)
                        drawCircle(a.red, 47f, ear)
                        val eye = Offset(side * 100f, -62f)
                        drawCircle(a.cream, 91f, eye)
                        drawCircle(a.gold, 73f, eye)
                        drawCircle(ink, 58f, eye)
                        drawCircle(Color.White, 21f, eye - Offset(18f, 16f))
                        drawCircle(a.red, 28f, Offset(side * 115f, -153f))
                    }
                    drawCircle(a.gold, 52f, Offset(0f, -178f))
                    translate(0f, -175f) { drawPath(a.swirl, a.red, style = a.hands) }
                    drawOval(a.red, Offset(-51f, -49f), Size(102f, 84f))
                    drawOval(a.cream, Offset(-29f, -33f), Size(58f, 22f))
                }
                Outfit.Fortune -> {
                    for (side in -1..1 step 2) scale(side.toFloat(), 1f, Offset.Zero) {
                        translate(-88f, -26f) {
                            rotate(sway * side * .55f, Offset.Zero) {
                                drawPath(a.lip, a.red)
                                drawCircle(a.gold, 22f, Offset(-166f, -13f))
                            }
                        }
                    }
                    drawPath(a.chin, a.silk)
                    drawPath(a.brim, a.amber)
                    translate(0f, -97f) {
                        drawOval(a.cream, Offset(-62f, -60f), Size(124f, 77f))
                        drawPath(a.ingot, a.amber)
                    }
                }
                Outfit.Cupid -> {
                    for (side in -1..1 step 2) scale(side.toFloat(), 1f, Offset.Zero) {
                        translate(42f, -44f) {
                            rotate(-8f + side * sway, Offset.Zero) {
                                scale(1.56f, 1.48f, Offset.Zero) {
                                    translate(0f, 13f) { drawPath(a.wing, Color(0xfff1bcda)) }
                                    drawPath(a.wing, Color.White)
                                }
                            }
                        }
                    }
                    ornament(Offset(0f, -65f), 128f) { drawPath(a.heart, a.berry) }
                    sparkle(Offset(-50f, -105f), 26f, Color.White)
                }
                Outfit.Blossom -> {
                    for (side in -1..1 step 2) scale(side.toFloat(), 1f, Offset.Zero) {
                        translate(132f, 0f) { drawPath(a.leaf, a.green) }
                        flower(Offset(127f, -60f), 87f, if (side > 0) a.gold else Color(0xffffa590))
                    }
                    flower(Offset(0f, -97f), 126f, a.rose)
                }
                Outfit.Sprout -> {
                    drawLine(a.vine, Offset.Zero, Offset(0f, -104f), 32f, StrokeCap.Round)
                    for (side in -1..1 step 2) {
                        val leaf = if (side < 0) a.green else Color(0xff91ce35)
                        translate(0f, -74f) {
                            scale(side * 1.66f, 1.5f, Offset.Zero) {
                                rotate(side * (12f + sway * .4f), Offset.Zero) {
                                    drawPath(a.leaf, leaf)
                                    drawLine(a.cream, Offset(4f, -5f), Offset(68f, -57f), 10f, StrokeCap.Round)
                                }
                            }
                        }
                    }
                    drawOval(Color(0xff87522d), Offset(-89f, -23f), Size(178f, 43f))
                }
                Outfit.Jester -> {
                    drawPath(a.curl, a.silk)
                    clipPath(a.curl) {
                        drawLine(Color(0xff7f55d9), Offset(-29f, 19f), Offset(10f, -248f), 146f)
                    }
                    drawPath(a.brim, a.gold)
                    for (i in -1..1) {
                        val at = Offset(i * 225f, if (i == 0) -191f else -127f)
                        drawCircle(a.gold, 39f, at)
                        drawCircle(a.cream, 13f, at - Offset(11f, 10f))
                    }
                }
                Outfit.Rain -> {
                    drawLine(a.vine, Offset(0f, -28f), Offset(0f, -203f), 24f, StrokeCap.Round)
                    drawPath(a.umbrella, Color(0xff1fa5ab))
                    drawPath(a.canopy, Color(0xff6cdcc6))
                    drawCircle(a.gold, 27f, Offset(0f, -198f))
                }
                else -> drawFestivalHat(outfit, sway, progress, detail)
            }
        }
    }
}

private fun DrawScope.drawFestivalHat(outfit: Outfit, sway: Float, progress: Float, detail: Float) {
    val a = Trinket
    when (outfit) {
        Outfit.Reader -> {
            drawLine(a.blue, Offset(0f, -118f), Offset(-23f, -192f), 32f, StrokeCap.Round)
            drawPath(a.beret, a.feltBlue)
            drawPath(a.brim, a.blue)
            translate(-93f, -45f) {
                rotate(19f, Offset.Zero) {
                    drawPath(a.pen, a.gold)
                    drawPath(a.nib, a.cream)
                    drawLine(a.red, Offset(90f, -24f), Offset(90f, 24f), 40f)
                }
            }
        }
        Outfit.Builder -> {
            drawPath(a.cap, a.amber)
            drawLine(Color(0xfff5991d), Offset(0f, -151f), Offset(0f, -24f), 70f, StrokeCap.Round)
            drawLine(a.cream, Offset(-12f, -156f), Offset(-12f, -63f), 13f, StrokeCap.Round)
            drawPath(a.brim, a.gold)
            drawCircle(a.blue, 50f, Offset(0f, -38f))
            drawCircle(a.cream, 32f, Offset(0f, -38f))
            drawCircle(a.blue, 14f, Offset(0f, -38f))
        }
        Outfit.Pinwheel -> {
            drawLine(a.blue, Offset.Zero, Offset(0f, -127f), 29f, StrokeCap.Round)
            translate(0f, -117f) {
                repeat(4) { i ->
                    val tint = when (i) { 0 -> a.red; 1 -> a.gold; 2 -> a.green; else -> Color(0xff8050ef) }
                    rotate(360f * progress + 90f * i + sway * 2f, Offset.Zero) {
                        scale(1.31f, 1.31f, Offset.Zero) {
                            drawPath(a.fold, tint)
                            drawLine(Color(0x89fffdea), Offset.Zero, Offset(-27f, -59f), 10f, StrokeCap.Round)
                        }
                    }
                }
                drawCircle(a.cream, 26f, Offset.Zero)
                drawCircle(a.gold, 13f, Offset.Zero)
            }
        }
        Outfit.Magpie -> {
            drawPath(a.plume, a.feltBlue)
            rotate(26f + sway * .6f, Offset.Zero) { drawPath(a.plume, Color(0xff66bbdc)) }
            drawLine(Color.White, Offset(25f, -24f), Offset(117f, -118f), 13f, StrokeCap.Round)
            drawCircle(ink, 82f, Offset(-45f, -68f))
            drawCircle(a.cream, 49f, Offset(-70f, -41f))
            drawCircle(Color.White, 13f, Offset(-85f, -95f))
            drawLine(a.gold, Offset(-118f, -66f), Offset(-163f, -60f), 25f, StrokeCap.Round)
            sparkle(Offset(165f, -180f), 39f, honey)
        }
        Outfit.Voyager -> {
            drawPath(a.cap, a.silk)
            clipPath(a.cap) { drawLine(a.cream, Offset(-90f, -188f), Offset(32f, 4f), 38f) }
            drawPath(a.brim, Color(0xffa5283b))
            ornament(Offset(45f, -74f), 64f) { drawPath(a.star, honey) }
            drawCircle(a.gold, 23f, Offset(-5f, -156f))
        }
        Outfit.Harvest -> littlePumpkin(Offset(0f, -96f), 151f)
        Outfit.Solstice -> {
            drawPath(a.band, a.blue, style = Stroke(43f, cap = StrokeCap.Round))
            drawPath(a.band, honey, style = Stroke(12f, cap = StrokeCap.Round), alpha = detail)
            for (side in -1..1 step 2) {
                val at = Offset(side * 278f, 84f)
                drawCircle(Color(0xffcc4260), 91f, at)
                drawCircle(Color(0xfffe9382), 69f, at)
                sparkle(at, 38f, Color.White)
            }
        }
        Outfit.Reindeer -> {
            for (side in -1..1 step 2) scale(side.toFloat(), 1f, Offset.Zero) {
                drawPath(a.antler, Color(0xff93472c), style = Stroke(44f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(a.antler, Color(0xffffc675), style = Stroke(18f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                translate(170f, 0f) { drawPath(a.leaf, Color(0xffc65f38)) }
            }
            sparkle(Offset(187f, -180f), 50f, honey)
            drawCircle(a.red, 65f, Offset(0f, -36f))
            drawCircle(Color.White, 19f, Offset(-15f, -56f))
        }
        else -> Unit
    }
}

internal fun DrawScope.seasonScarf(outfit: Outfit, sway: Float) {
    val a = Trinket
    translate(487f, 790f) {
        rotate(-9f, Offset.Zero) {
            val wool = if (outfit == Outfit.Solstice) Color(0xffd23358) else a.green
            drawPath(a.scarf, wool, style = Stroke(76f, cap = StrokeCap.Round))
            drawPath(a.scarf, honey, style = Stroke(12f, cap = StrokeCap.Round))
            translate(-108f, 18f) {
                rotate(-sway * 1.5f, Offset.Zero) {
                    if (outfit == Outfit.Solstice) {
                        drawLine(wool, Offset.Zero, Offset(-12f, 89f), 76f, StrokeCap.Round)
                        drawLine(honey, Offset(-46f, 71f), Offset(20f, 80f), 14f, StrokeCap.Round)
                    } else {
                        drawCircle(a.gold, 55f, Offset(0f, 46f))
                        drawCircle(a.cream, 19f, Offset(-12f, 30f))
                        drawCircle(a.blue, 11f, Offset(0f, 78f))
                    }
                }
            }
        }
    }
}
