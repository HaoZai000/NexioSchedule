package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.cos
import kotlin.math.sin

private object FestivalProps {
    val packet = Trinket.box(152f, 207f, 18f)
    val flap = Trinket.cut("M-75 -63 Q0 16 75 -63 V-95 H-75Z")
    val mail = Trinket.box(205f, 139f, 15f)
    val letter = Trinket.cut("M-100 -62 L-17 3 Q0 14 17 3 L100 -62Z")
    val ridge = Trinket.cut("M-71 17 L-41 -7 L-19 10 L14 -28 L38 5 L50 -7 L73 17Z")
    val step = Trinket.box(30f, 8f, 2f)
    val gear = Trinket.box(37f, 47f, 5f)
    val book = Trinket.cut("M0 24 Q-56 -14 -103 -8 V58 Q-48 56 0 84 Q48 56 103 58 V-8 Q48 -11 0 24Z")
    val line = Trinket.cut("M-88 13 Q-56 13 -17 32 M-88 32 Q-56 32 -17 51")
    val plane = Trinket.cut("M-99 -23 L101 -46 L-57 77 L-49 15Z")
    val fold = Trinket.cut("M-49 15 L101 -46 L-42 34 L-57 77Z")
    val drop = Trinket.cut("M0 -108 C-31 -59 -76 -22 -76 20 A76 76 0 1 0 76 20 Q77 -25 0 -108Z")
    val cloud = Trinket.cut("M-66 32 C-113 30 -112 -21 -64 -21 Q-48 -84 7 -61 Q41 -66 52 -26 C109 -31 117 31 67 32Z")
    val bird = Trinket.cut("M0 0 L-82 39 L-37 -1 Q-61 -42 -72 -72 Q-18 -67 0 -25 Q22 -80 48 -48 Q68 -31 48 -8 Q21 23 0 0Z")
    val bowl = Trinket.cut("M-100 0 Q-84 75 0 78 Q84 75 100 0 Q94 30 0 30 Q-94 30 -100 0Z")
    val steam = Trinket.cut("M0 0 C-37 -52 41 -66 0 -121")
    val box = Trinket.box(167f, 135f, 19f)
    val lid = Trinket.box(184f, 45f, 10f)
    val bow = Trinket.cut("M0 0 C-65 14 -75 -68 -29 -43 Q-14 -36 0 -12 Q32 -60 52 -41 C70 -15 40 3 0 0Z")
}

private fun DrawScope.spinGear(at: Offset, r: Float, angle: Float, color: Color) = ornament(at, r) {
    rotate(angle, Offset.Zero) {
        repeat(8) { i -> rotate(i * 45f, Offset.Zero) {
            translate(0f, -80f) { drawPath(FestivalProps.gear, color) }
        } }
        drawCircle(color, 84f, Offset.Zero)
        drawCircle(Trinket.blue, 55f, Offset.Zero)
        drawCircle(Trinket.cream, 27f, Offset.Zero)
        drawLine(Trinket.blue, Offset(-14f, 0f), Offset(14f, 0f), 11f, StrokeCap.Round)
    }
}

private fun DrawScope.bloom(at: Offset, growth: Float, color: Color) {
    if (growth <= 0f) return
    val bud = at - Offset(.025f * growth, .152f * growth)
    drawLine(Trinket.green, at, bud, .016f, StrokeCap.Round)
    ornament(at - Offset(0f, .028f), .07f * growth) { drawPath(Trinket.leaf, Trinket.green) }
    flower(bud, .086f * growth, color)
}

private fun DrawScope.duskStars(t: Float, fade: Float, color: Color, count: Int = 13) {
    repeat(count) { i ->
        val u = (t + i * .407f) % 1f
        val x = ((i * .619f) % 1f - .5f) * 1.51f
        val y = -.206f - (i * .129f % .149f) - .094f * u
        sparkle(Offset(x, y), (.013f + i % 4 * .007f) * u.arc(0f, 1f) * fade, color)
    }
}

/** 先画远景，手边的道具和遮住角色的散落物在 festivalForeground 单独合成。 */
internal fun DrawScope.festivalScenery(scene: Outfit, t: Float, pose: Pose, fade: Float) {
    val a = Trinket
    val beat = t * TURN
    val point = pose.prop
    when (scene) {
        Outfit.Midnight -> {
            val center = Offset(.221f, -.103f)
            duskStars(t, fade, honey)
            halo(center, .425f, honey, .8f * fade)
            dial(center, .259f * fade, (t.ease(.08f, .69f) - 1f) * 244.8f)
            sparkle(point, .041f * fade, Color.White)
            repeat(3) { i ->
                val u = t.section(.634f + .068f * i, .859f + .068f * i)
                if (u in .001f.. .999f) {
                    drawCircle(honey, .254f + u * .154f, center, (1 - u) * fade, style = Stroke(.013f))
                }
            }
            glitter(center, t.section(.63f, .97f), honey, .87f)
        }
        Outfit.Lion -> {
            repeat(4) { i ->
                val x = (i - 1.5f) * .372f
                val y = -.31f + i % 2 * .081f + .027f * sin(beat + i)
                lantern(Offset(x, y), (.051f + .024f * (i % 2)) * fade)
            }
            ribbon(t, .101f, .025f * fade, a.red, 9, ::lionBall)
            glitter(lionBall(.37f), t.section(.37f, .56f), honey, .53f)
            glitter(lionBall(.755f), t.section(.755f, .934f), honey, .42f)
        }
        Outfit.Fortune -> {
            repeat(7) { i ->
                val u = t.section(.49f + i % 3 * .022f, .87f + i % 4 * .036f)
                val dir = i - 3f
                val coin = Offset(.14f + dir * .2f * u, -.076f + .3f * u - .42f * u.arc(0f, 1f))
                ornament(coin, .061f * u.arc(0f, 1f)) {
                    scale(.12f + .88f * kotlin.math.abs(cos(u * TURN + i)), 1f, Offset.Zero) {
                        drawCircle(a.gold, 99f, Offset.Zero)
                        drawCircle(honey, 70f, Offset.Zero)
                        drawCircle(Color(0xffdb8627), 25f, Offset.Zero)
                    }
                }
            }
            duskStars(t, fade, a.gold)
        }
        Outfit.Cupid -> {
            val stamp = Offset(.319f, .201f)
            ornament(stamp, .182f * fade) {
                drawPath(FestivalProps.mail, a.berry)
                drawPath(FestivalProps.letter, Color(0xffffc6c0))
                ornament(Offset.Zero, 27f) { drawPath(a.heart, a.red) }
            }
            for (i in 0..4) {
                val u = t.section(.512f + .048f * i, .866f + .029f * i)
                ornament(Offset(.333f + (i - 2) * u * .145f, .079f - .442f * u), .061f * u.arc(0f, 1f)) {
                    drawPath(a.heart, a.berry)
                }
            }
        }
        Outfit.Blossom -> {
            repeat(7) { i ->
                val x = -.59f + i * .184f
                val tint = when (i % 3) { 1 -> a.rose; 2 -> a.gold; else -> Color(0xffffa4b7) }
                bloom(Offset(x, .258f + i % 2 * .077f), t.ease(.145f + i * .089f, .347f + i * .089f) * fade, tint)
            }
        }
        Outfit.Sprout -> {
            val root = Offset(.246f, .296f)
            val grow = t.ease(.398f, .8f)
            val top = root - Offset(.022f * sin(beat), .531f * grow)
            drawOval(a.green.copy(.38f * fade), root - Offset(.19f, .045f), Size(.38f, .087f))
            drawLine(a.vine.copy(fade), root, top, .034f, StrokeCap.Round)
            repeat(6) { i ->
                val base = root + (top - root) * (.21f + .127f * i)
                val size = t.ease(.421f + i * .049f, .645f + i * .049f) * fade
                ornament(base, .166f * size) {
                    scale(if (i % 2 == 0) 1f else -1f, 1f, Offset.Zero) {
                        rotate(13f + 6f * sin(beat * 2 + i), Offset.Zero) {
                            drawPath(a.leaf, if (i % 2 == 0) a.green else Color(0xff91ca48))
                            drawLine(a.cream, Offset.Zero, Offset(69f, -57f), 6f, StrokeCap.Round)
                        }
                    }
                }
            }
            flower(top, .09f * t.ease(.741f, .836f) * fade, a.gold)
            glitter(top, t.section(.728f, .984f), honey, .62f)
        }
        Outfit.Jester -> repeat(3) { i ->
            val color = when (i) { 0 -> a.gold; 1 -> a.rose; else -> Color(0xff8173f7) }
            ribbon(t, .069f, .025f * fade, color.copy(.69f)) { juggle(it, i) }
        }
        Outfit.Rain -> {
            repeat(18) { i ->
                val u = (t * 2f + i * .421f) % 1f
                val at = Offset(-.687f + .081f * i - .041f * u, -.433f + .696f * u)
                drawLine(Color(0xff50accf), at, at + Offset(-.011f, .055f), .009f,
                    StrokeCap.Round, alpha = fade * u.arc(0f, 1f))
            }
            repeat(2) { i ->
                val u = if (i == 0) t.section(.462f, .759f) else t.section(.772f, .995f)
                val base = Offset(if (i == 0) .026f else .323f, .311f)
                val r = .064f + .203f * u
                drawOval(Color(0xff59bdd9), base - Offset(r, .19f * r), Size(r * 2f, .38f * r),
                    alpha = fade * (1f - u), style = Stroke(.011f))
                repeat(6) { j ->
                    val d = j - 2.5f
                    val splash = base + Offset(.117f * d * u, -(.157f + j % 3 * .071f) * u.arc(0f, 1f))
                    drawCircle(Color(0xff6dd7e7), .028f * u.arc(0f, 1f), splash)
                }
            }
        }
        Outfit.Reader -> {
            ornament(Offset(.213f, .19f), .217f * fade) {
                translate(0f, 10f) { drawPath(FestivalProps.book, a.blue) }
                drawPath(FestivalProps.book, a.cream)
                for (i in -1..1 step 2) scale(i.toFloat(), 1f, Offset.Zero) {
                    drawPath(FestivalProps.line, a.blue.copy(.47f), style = Stroke(6f, cap = StrokeCap.Round))
                }
            }
            ribbon(t, .129f, .012f * fade, Color(0xff68baff)) { Outfit.Reader.pose(it).prop }
        }
        Outfit.Builder -> {
            val spin = t.ease(.11f, .689f) * 209f
            spinGear(Offset(.527f, .057f), .149f * fade, 24f - spin, a.blue)
            spinGear(point, .182f * fade, spin, a.gold)
            glitter(Offset(.384f, .051f), t.section(.593f, .893f), a.gold, .63f)
        }
        Outfit.Pinwheel -> {
            repeat(5) { i ->
                val u = (t + i * .237f) % 1f
                val p = Offset(-.582f + i * .286f, -.332f + .696f * u)
                ornament(p, (.107f + .049f * (i % 2)) * u.arc(0f, 1f) * fade) {
                    drawPath(FestivalProps.cloud, Color(0x9d83caff))
                    translate(0f, -12f) { drawPath(FestivalProps.cloud, Color(0xfff1faff)) }
                }
            }
        }
        Outfit.Magpie -> {
            duskStars(t, fade, honey)
            for (i in -8..8) {
                val x = i * .062f
                val y = .178f + .158f * x * x / .172f
                val pointOnBridge = Offset(x, y)
                val proximity = (1f - kotlin.math.abs(x - pose.x) / .147f).coerceAtLeast(0f)
                halo(pointOnBridge, .108f * fade, honey, .42f + .5f * proximity)
                sparkle(pointOnBridge, fade * (.032f + .031f * proximity), if (i % 2 == 0) honey else Color.White)
            }
        }
        Outfit.Voyager -> {
            halo(point, .218f * fade, honey)
            drawCircle(a.gold, .124f * fade, point)
            translate(0f, .073f) { scale(.01f, .01f, Offset.Zero) { drawPath(FestivalProps.ridge, Color(0xff7098ba), alpha = fade) } }
            repeat(3) { i ->
                val top = Offset(-.46f + i * .276f, .38f - i * .083f)
                ornament(top, fade) { drawPath(FestivalProps.step, if (i == 1) a.green else a.vine) }
            }
        }
        Outfit.Harvest -> {
            repeat(9) { i ->
                val u = (t + i * .343f) % 1f
                val pos = Offset(-.632f + i * .162f + .093f * sin(u * TURN + i), -.413f + .783f * u)
                ornament(pos, .064f * fade * u.arc(0f, 1f)) {
                    rotate(i * 36f + 278f * u, Offset.Zero) { drawPath(a.leaf, if (i % 2 == 0) a.gold else a.red) }
                }
            }
        }
        Outfit.Solstice -> {
            val bowl = Offset(.269f, .141f)
            // 先画碗内壁和汤水，汤圆从上方落到汤面，前沿最后覆盖。
            ornament(bowl, .247f * fade) {
                drawOval(a.blue, Offset(-100f, -33f), Size(200f, 65f))
                drawOval(honey, Offset(-91f, -24f), Size(182f, 55f))
                for (dir in -1..1 step 2) drawCircle(a.cream, 23f, Offset(dir * 48f, 2f))
            }
            repeat(3) { i ->
                val u = (t + i / 3f) % 1f
                val at = bowl + Offset((i - 1) * .147f + .014f * sin(beat), -.094f - .204f * u)
                ornament(at, .097f) { drawPath(FestivalProps.steam, Color.White, alpha = .84f * fade * u.arc(0f, 1f), style = a.hands) }
            }
        }
        Outfit.Reindeer -> {
            duskStars(t, fade, honey)
            ornament(Offset(.292f, .213f), .172f * fade) {
                drawPath(FestivalProps.box, a.silk)
                drawLine(a.gold, Offset(0f, -67f), Offset(0f, 67f), 27f)
            }
            repeat(5) { i ->
                val u = t.section(.56f + .016f * i, .87f + i * .028f)
                val star = Offset(.29f + .155f * (i - 2) * u, .151f - .391f * u)
                ornament(star, .062f * u.arc(0f, 1f)) { drawPath(a.star, a.gold) }
            }
        }
        else -> Unit
    }
}

internal fun DrawScope.festivalForeground(scene: Outfit, t: Float, pose: Pose, fade: Float) {
    val a = Trinket
    val point = pose.prop
    val beat = t * TURN
    when (scene) {
        Outfit.Lion -> ornament(point, .09f * fade) {
            rotate(480f * t, Offset.Zero) {
                drawCircle(a.red, 96f, Offset.Zero)
                drawOval(honey, Offset(-45f, -96f), Size(90f, 192f), style = Stroke(13f))
                drawLine(a.cream, Offset(-90f, 0f), Offset(90f, 0f), 15f)
                drawCircle(a.gold, 24f, Offset.Zero)
            }
        }
        Outfit.Fortune -> ornament(point, .103f * t.window(0f, .15f, .493f, .594f)) {
            rotate(16f * sin(beat * 2), Offset.Zero) {
                drawPath(FestivalProps.packet, a.silk)
                drawPath(FestivalProps.flap, Color(0xffff8465))
                drawCircle(a.gold, 38f, Offset(0f, 3f))
            }
        }
        Outfit.Cupid -> ornament(point, .096f * fade) {
            rotate(17f * sin(beat), Offset.Zero) {
                drawPath(a.heart, a.berry)
                sparkle(Offset(-36f, -37f), 24f, Color.White)
            }
        }
        Outfit.Blossom -> repeat(11) { i ->
            val u = (t * 1.26f + .173f * i) % 1f
            val at = Offset(-.68f + .128f * i + .085f * sin(u * TURN + i), -.361f + .802f * u)
            ornament(at, .061f * u.arc(0f, 1f) * fade) {
                rotate(450f * u + i * 32f, Offset.Zero) { drawPath(a.petal, a.berry) }
            }
        }
        Outfit.Sprout -> ornament(point, .053f * t.window(.178f, .222f, .398f, .463f)) {
            drawPath(FestivalProps.drop, Color(0xff3ba5ef))
            drawCircle(Color.White, 18f, Offset(-24f, -5f))
        }
        Outfit.Jester -> repeat(3) { i ->
            val ball = juggle(t, i)
            val tint = when (i) { 0 -> a.gold; 1 -> a.rose; else -> Color(0xff8173f7) }
            drawCircle(tint, .061f * fade, ball)
            drawCircle(Color.White, .016f * fade, ball - Offset(.021f, .024f))
        }
        Outfit.Reader -> ornament(point, .116f * fade) {
            rotate(-15f + 22f * sin(beat), Offset.Zero) {
                drawPath(FestivalProps.plane, Color(0xff689fed))
                drawPath(FestivalProps.fold, Color(0xffd5f5ff))
            }
        }
        Outfit.Pinwheel -> {
            repeat(3) { i ->
                val u = (t * 2f + i / 3f) % 1f
                val wind = pose.at + Offset(-.266f, .105f + .026f * i + .114f * u)
                drawArc(Color(0xff85d4ff), 8f, 164f, false, wind, Size(.532f, .071f),
                    alpha = fade * u.arc(0f, 1f), style = Stroke(.012f, cap = StrokeCap.Round))
            }
        }
        Outfit.Magpie -> ornament(point, .131f * fade) {
            drawPath(FestivalProps.bird, ink)
            rotate(21f * sin(beat * 5f), Offset.Zero) {
                scale(-.65f, .72f, Offset.Zero) { drawPath(a.wing, Color(0xff78baf5)) }
            }
            drawCircle(Color.White, 8f, Offset(37f, -41f))
            drawLine(honey, Offset(54f, -29f), Offset(72f, -24f), 12f, StrokeCap.Round)
        }
        Outfit.Harvest -> rotate(190f * t.ease(.094f, .734f) - 190f, point) {
            littlePumpkin(point, .189f * fade)
        }
        Outfit.Solstice -> {
            drawCircle(a.cream, .058f * fade, point)
            ornament(Offset(.269f, .141f), .247f * fade) {
                drawPath(FestivalProps.bowl, a.feltBlue)
                drawArc(a.cream, 15f, 150f, false, Offset(-100f, -31f), Size(200f, 63f), style = Stroke(6f))
                flower(Offset(0f, 52f), 18f, honey)
            }
        }
        Outfit.Reindeer -> ornament(point, .172f * fade) {
            rotate(-29f * t.ease(.54f, .81f), Offset.Zero) {
                drawPath(FestivalProps.lid, a.red)
                translate(0f, -23f) { drawPath(FestivalProps.bow, a.gold) }
            }
        }
        else -> Unit
    }
}
