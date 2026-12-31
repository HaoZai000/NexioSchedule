package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp

private object Picnic {
    val berry = Trinket.cut("M-76 -14 C-83 -82 -30 -74 0 -61 C32 -75 89 -71 75 -6 Q52 71 5 88 Q-44 94 -76 -14Z")
    val crown = Trinket.cut("M-7 -70 Q-2 -98 35 -96 L25 -71 Q58 -82 76 -56 Q49 -43 26 -48 Q28 -30 9 -19 L-9 -43 Q-27 -32 -51 -38 L-35 -56 Q-58 -55 -68 -74 Q-38 -85 -7 -70Z")
    val cake = Trinket.cut("M-61 -28 Q-56 -59 0 -56 Q60 -57 63 -28 L83 40 C87 84 -82 82 -82 41Z")
    val sauce = Trinket.cut("M-62 -23 C-59 -69 63 -64 64 -21 L69 2 Q58 -7 50 8 Q35 28 25 4 Q20 -4 10 2 Q-7 14 -26 6 Q-37 0 -40 18 Q-51 34 -57 11 L-65 -6Z")
    val biscuit = Brush.radialGradient(listOf(Color(0xffffdd89), Color(0xffffb246)), Offset(-24f, -33f), 114f)
    val caramel = Brush.linearGradient(listOf(Color(0xffffa140), Color(0xffbc4d1a)), Offset(0f,-52f), Offset(0f,16f))
    val cocoa = Color(0xff85432b)
    val edge = Stroke(4f, cap = StrokeCap.Round)
    val pip = arrayOf(Offset(-39f,-8f), Offset(4f,1f), Offset(42f,-17f), Offset(-17f,27f), Offset(24f,34f), Offset(3f,58f))
    val chips = arrayOf(Offset(-40f, -33f), Offset(17f, -45f), Offset(-5f, 0f), Offset(44f, 19f), Offset(-25f, 45f))
}

internal fun DrawScope.drawSnack(kind: Int, scale: Float, tilt: Float, highlight: Boolean) {
    if (scale <= 0f) return
    if (highlight) halo(center, 26.dp.toPx(), honey)
    ornament(center, 18.dp.toPx() * scale) {
        rotate(tilt, Offset.Zero) {
            drawCircle(Color(0x33352b6b), 109f, Offset(0f, 7f))
            drawCircle(Color(0xfffffff4), 108f, Offset.Zero)
            drawCircle(Color(0xffffdca6), 98f, Offset.Zero, style = Picnic.edge)
            when (kind) {
                0 -> rotate(13f, Offset.Zero) {
                    drawPath(Picnic.berry, Trinket.silk)
                    drawPath(Picnic.berry, Color(0xffc12e46), style = Picnic.edge)
                    for (point in Picnic.pip) drawOval(Trinket.cream, point - Offset(4f, 7f), Size(8f, 14f))
                    drawPath(Picnic.crown, Trinket.green)
                    drawArc(Color.White, 177f, 55f, false, Offset(-65f, -47f), Size(44f, 63f), style = Trinket.hands)
                }
                1 -> {
                    drawCircle(Picnic.cocoa, 85f, Offset(0f, 4f))
                    drawCircle(Picnic.biscuit, 84f, Offset(0f, -3f))
                    drawArc(Trinket.cream, 201f, 65f, false, Offset(-74f,-77f), Size(144f,144f), style = Picnic.edge)
                    Picnic.chips.forEachIndexed { i, pos ->
                        rotate(i * 47f, pos) {
                            drawOval(Trinket.cream, pos - Offset(16f, 10f), Size(32f, 24f))
                            drawOval(Picnic.cocoa, pos - Offset(16f, 13f), Size(32f, 24f))
                            drawCircle(Color(0xffbb7440), 4f, pos - Offset(5f, 4f))
                        }
                    }
                }
                else -> {
                    drawPath(Picnic.cake, Trinket.amber)
                    drawPath(Picnic.cake, Color(0xffe88e26), style = Picnic.edge)
                    drawPath(Picnic.sauce, Picnic.caramel)
                    drawOval(Trinket.cream, Offset(-34f, -66f), Size(68f, 31f))
                    drawCircle(Trinket.red, 19f, Offset(4f, -68f))
                    drawCircle(Color.White, 6f, Offset(-1f, -75f))
                    drawLine(Trinket.cream, Offset(-37f, 20f), Offset(-40f, 38f), 9f, StrokeCap.Round)
                }
            }
        }
    }
}

private object Garden {
    val pot = Trinket.cut("M-57 39 L-45 84 Q-40 99 0 99 Q42 99 46 84 L57 39Z")
    val lip = Trinket.box(135f, 27f, 12f)
    val dew = Trinket.cut("M-8 -88 Q0 -102 8 -88 C19 -66 70 -17 70 23 A70 69 0 0 1 -70 23 C-70 -17 -19 -66 -8 -88Z")
    val water = Brush.linearGradient(listOf(Color(0xffc9fcff), Color(0xff54d4fc), Color(0xff3686f8)), Offset(-18f,-66f), Offset(20f,76f))
    val terra = Brush.linearGradient(listOf(Color(0xffffbe7c), Color(0xffc4594b)), Offset(-55f,42f), Offset(62f,88f))
    val flowers = listOf(Trinket.rose, violet, Color(0xffff9241))
}

internal fun DrawScope.drawDew(u: Float, used: Boolean, held: Boolean) {
    val shrink = if (used) 1 - u.ease(.48f, .8f) else 1f
    ornament(center, (if (held) 19.dp else 16.dp).toPx() * shrink) {
        drawPath(Garden.dew, Garden.water)
        drawPath(Garden.dew, Color(0xff438cef), style = Stroke(5f))
        drawArc(Color.White, 132f, 70f, false, Offset(-49f,-25f), Size(92f,94f), style = Trinket.hands)
        drawCircle(Color.White, 9f, Offset(30f, 46f))
    }
    if (used && u < 1f) {
        val splash = u.section(.65f, 1f)
        for (i in 0..4) drawCircle(ice, 3.dp.toPx() * splash.arc(0f, 1f),
            center + radial(-2.75f + i * .59f) * (20.dp.toPx() * splash))
    }
}

internal fun DrawScope.drawPot(round: CornerRound, wave: Float) = ornament(center, 21.dp.toPx()) {
    val t = round.beat.value
    val fill = if (round.finished) t.ease(.16f, .48f) else t.ease(.38f, .9f)
    val growth = if (round.hits == 0) 0f else round.hits - 1 + fill
    if (round.approaching) halo(Offset.Zero, 122f, honey)
    drawOval(Color(0x38312974), Offset(-66f,78f), Size(132f,28f))
    drawPath(Garden.pot, Garden.terra)
    drawOval(Picnic.cocoa, Offset(-62f, 12f), Size(124f, 28f))
    val bud = Offset(5f * wave, 24f - 49f * growth.coerceAtMost(1f) - 27f * (growth - 1f).coerceIn(0f, 1f))
    if (growth > 0f) {
        drawLine(Trinket.vine, Offset(0f, 32f), bud, 10f, StrokeCap.Round)
        for (side in -1..1 step 2) {
            val leaf = (growth - (if (side == 1) .26f else 0f)).coerceIn(0f, 1f)
            ornament(Offset(0f, if (side == 1) 18f else 12f), 46f * leaf) {
                scale(side.toFloat(), 1f, Offset.Zero) {
                    rotate(16f + 5f * wave, Offset.Zero) {
                        drawPath(Trinket.leaf, if (side == 1) Trinket.green else Color(0xff77ca5b))
                        drawLine(Trinket.vine, Offset.Zero, Offset(62f, -45f), 9f, StrokeCap.Round)
                    }
                }
            }
        }
        val bloom = (growth - 2f).coerceIn(0f, 1f)
        val budSize = (growth - 1f).coerceIn(0f, 1f)
        val petals = Garden.flowers[round.star]
        if (budSize > 0f) {
            drawCircle(petals, 18f * budSize, bud)
            rotate(-54f * (1 - bloom) + 4f * wave, bud) {
                flower(bud, 51f * bloom, petals)
            }
            drawCircle(Color.White, 6f * budSize, bud - Offset(7f + 16f * bloom, 8f + 16f * bloom))
        }
        if (round.finished) for (i in 0..4) {
            val f = t.section(.34f + i * .03f, .83f + i * .03f)
            sparkle(bud + radial(i * TURN / 5) * (44f + 42f * f), 14f * f.arc(0f, 1f), honey)
        }
    }
    translate(0f, 38f) {
        drawPath(Garden.lip, Color(0xffdf7754))
        translate(0f, -5f) { drawPath(Garden.lip, Color(0xffffaa74)) }
    }
    drawCircle(Trinket.cream, 7f, Offset(0f, 70f))
}
