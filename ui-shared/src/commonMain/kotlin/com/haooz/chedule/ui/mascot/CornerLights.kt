package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import kotlin.math.*

private object Pond {
    val water = Brush.linearGradient(listOf(Color(0xff74e0e3), Color(0xff578fea)), Offset(-10f,-34f), Offset(10f,89f))
    val pool = Path().apply { addOval(androidx.compose.ui.geometry.Rect(-285f,-24f,285f,98f)) }
    val fish = Trinket.cut("M-82 0 Q-143 -61 -131 -15 L-119 1 Q-151 69 -84 22 Q-15 78 53 43 Q86 27 97 1 Q87 -32 52 -44 Q-16 -77 -82 0Z")
    val patch = Trinket.cut("M-44 -43 Q5 -72 43 -39 Q26 -14 3 -8 Q-35 -6 -44 -43Z")
    val pad = Trinket.cut("M29 -6 C25 -29 -49 -18 -43 3 Q-33 26 31 11Z")
    val ripple = Stroke(4f, cap = StrokeCap.Round)
    val cork = Path().apply { addOval(androidx.compose.ui.geometry.Rect(-24f,-40f,24f,33f)) }
}

private fun DrawScope.koi(at: Offset, size: Float, tilt: Float) = ornament(at, size) {
    rotate(tilt, Offset.Zero) {
        drawPath(Pond.fish, Trinket.cream)
        drawPath(Pond.patch, Trinket.red)
        drawPath(Pond.fish, Color(0xffca5631), style = Stroke(4f))
        drawCircle(Trinket.red, 17f, Offset(-51f,18f))
        drawCircle(ink, 10f, Offset(55f,-4f))
        drawCircle(Color.White, 4f, Offset(57f,-7f))
    }
}

internal fun DrawScope.drawPond(round: CornerRound, phase: Float, motion: Boolean) =
    ornament(center, 20.dp.toPx()) {
        val time = round.beat.value
        val jump = if (round.finished) time else 0f
        val wave = sin(phase * TURN)
        val dip = if (round.ready) time.ease(.08f, .32f) else 0f
        val lift = jump.arc(.04f, .78f)
        val splash = jump.section(.68f, 1f)
        val nibble = if (round.ready && !round.finished) wave * wave else 0f
        val floatY = -26f + 4f * wave + 26f * dip + 10f * nibble - 56f * lift
        drawPath(Pond.pool, Pond.water)
        drawPath(Pond.pool, Color(0x884e86dc), style = Pond.ripple)
        clipPath(Pond.pool) {
            if (!round.finished) {
                val x = if (round.ready) 26f else -73f + wave * 57f
                koi(Offset(x, 50f), 44f, -9f + 6f * wave)
                drawPath(Pond.pool, Color(0x6337bbdf))
            }
            repeat(3) { i ->
                val f = (phase * 2 + i / 3f) % 1f
                val w = 35f + 156f * f
                drawOval(Color.White, Offset(-w, 23f - w * .18f), Size(w * 2, w * .36f),
                    alpha = .74f * f.arc(0f, 1f), style = Pond.ripple)
            }
        }
        translate(-188f, 24f + wave * 4f) {
            drawPath(Pond.pad, Trinket.vine)
            translate(0f,-6f) { drawPath(Pond.pad, Color(0xff7ad09c)) }
            flower(Offset(-11f, -18f), 27f, Color(0xffffb2d0))
        }
        translate(193f, 25f - wave * 6f) {
            drawPath(Pond.pad, Trinket.green)
            drawCircle(Trinket.cream, 5f, Offset(3f,-6f))
        }
        if (!round.finished) {
            if (round.ready) {
                halo(Offset(0f, floatY), 119f, honey)
                sparkle(Offset(49f,-45f), 22f + 11f * nibble, honey)
            }
            val tilt = if (round.missed) 12f * (1 - time) * sin(2f * TURN * time) else 0f
            translate(0f, floatY) {
                rotate(tilt + 6f * wave, Offset.Zero) {
                    drawLine(Trinket.blue, Offset(0f,-67f), Offset(0f,39f), 9f, StrokeCap.Round)
                    drawPath(Pond.cork, Color.White)
                    clipPath(Pond.cork) { drawRect(Trinket.silk, Offset(-30f,-44f), Size(60f,40f)) }
                    drawPath(Pond.cork, ink, style = Pond.ripple)
                    drawCircle(Trinket.cream, 6f, Offset(-9f,-21f))
                }
            }
        } else if (!motion) {
            koi(Offset(0f,-14f), 73f, -18f)
        } else {
            val travel = jump.section(.03f, .8f)
            val radius = 76f * jump.window(0f, .14f, .65f, .82f)
            koi(Offset(-101f + 204f * travel, 29f - 106f * lift), radius, -49f + travel * 102f)
            if (splash > 0f) repeat(7) { i ->
                val at = Offset(98f, 26f) + radial(-2.92f + .41f * i) * (23f + splash * 82f)
                drawCircle(if (i % 2 == 0) ice else Color.White, 9f * splash.arc(0f,1f), at)
            }
        }
    }

private object Lamp {
    val shell = Trinket.box(173f, 176f, 73f)
    val cap = Trinket.box(89f, 22f, 10f)
    val moon = Trinket.cut("M-9 -98 C-20 -8 18 29 94 12 C77 101 -44 120 -85 36 Q-119 -50 -9 -98Z")
    val colors = listOf(Trinket.gold, ice, Trinket.rose)
    val enamel = Brush.linearGradient(listOf(Color(0xff7368c5), Color(0xff242d67)), Offset(-68f,-103f), Offset(65f,80f))
}

internal fun DrawScope.drawLamp(round: CornerRound, i: Int, wave: Float) {
    val lit = round.light == i || round.spent(i)
    val t = round.beat.value
    val intensity = when {
        round.finished -> 1f
        !lit -> 0f
        round.ready -> 1f
        else -> .78f + .22f * t.arc(0f, 1f)
    }
    val glow = Lamp.colors[i]
    val kick = if (round.light == i || round.choice == i && !round.missed) t.pulse(0f, .32f, 1f) else 0f
    val at = center - Offset(0f, (intensity * 2 + kick * 2).dp.toPx())
    halo(at, 31.dp.toPx(), glow, intensity)
    ornament(at, (17.6f + kick * 1.6f).dp.toPx()) {
        rotate(3f * wave + 8f * kick, Offset.Zero) {
            for (sign in -1..1 step 2) translate(0f, sign * 85f) {
                drawPath(Lamp.cap, Trinket.gold)
            }
            drawPath(Lamp.shell, Lamp.enamel)
            drawPath(Lamp.shell, glow, alpha = intensity)
            drawPath(Lamp.shell, if (lit) Trinket.cream else Color(0xff9fabe8), style = Stroke(5f))
            ornament(Offset.Zero, 55f) {
                val token = when (i) { 0 -> Trinket.star; 1 -> Lamp.moon; else -> Trinket.heart }
                drawPath(token, if (lit) Color.White else glow)
            }
            if (lit) {
                sparkle(Offset(76f,-72f), 19f + 8f * kick, Trinket.cream)
                sparkle(Offset(-80f,49f), 13f, glow)
            }
        }
    }
}
