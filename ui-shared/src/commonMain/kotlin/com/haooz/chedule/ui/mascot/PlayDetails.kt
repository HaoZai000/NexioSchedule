package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val amber = Color(0xffffb637)
private val sky = Color(0xff51bef7)
private val pearl = Color(0xfff1faff)

private object Toys {
    val ball = Brush.radialGradient(
        listOf(Color(0xfffff3a4), amber, Color(0xffff8159)), Offset(-.38f, -.4f), 1.54f,
    )
    val bubble = Brush.linearGradient(
        listOf(Color(0xbdd4fffb), Color(0x197ccfff), Color(0x80f6a5ff)),
        Offset(-.6f, -.85f), Offset(.61f, .91f),
    )
    val leaf = Path().apply {
        moveTo(-1f, .23f)
        cubicTo(-.62f, -.61f, -.15f, -.88f, 1f, -.23f)
        cubicTo(.46f, .39f, -.04f, .89f, -1f, .23f)
        close()
    }
    val ring = Stroke(.119f, cap = StrokeCap.Round)
    val rim = Stroke(.088f, cap = StrokeCap.Round)
}

internal fun DrawScope.drawExtras(pose: SmallPose) {
    val t = pose.t
    val side = size.minDimension
    if (t <= 0f || t >= 1f || side <= 0f) return
    translate(center.x, center.y) {
        scale(side, side, Offset.Zero) {
            when (pose.play) {
                LittlePlay.Catch -> drawBall(pose.prop, t)
                LittlePlay.Bubble -> drawBubble(pose.prop, t)
                LittlePlay.Sneeze -> drawLeaf(pose.prop, t)
                LittlePlay.Dream -> dream(t)
                LittlePlay.Dance -> repeat(4) { i ->
                    val f = t.section(.025f + i * .22f, .311f + i * .22f)
                    val sideSign = if (i % 2 == 0) 1f else -1f
                    val p = Offset(sideSign * (.31f + f * .105f), -.25f - f * .238f)
                    sparkle(p, .103f * f.pulse(0f, .35f, 1f), if (i % 2 == 0) amber else sky)
                }
                LittlePlay.Page -> {
                    val f = t.section(.089f, .66f)
                    val dir = if (pose.gaze > 0f) 1 else -1
                    repeat(2) { i ->
                        val at = Offset(-dir * (.27f + .146f * f), -.15f + .114f * i)
                        val a = f.pulse(0f, .32f, 1f)
                        if (a > 0f) drawLine(if (i == 0) sky else amber, at, at + Offset(-dir * .112f * a, .024f),
                            .041f * a, StrokeCap.Round, alpha = a)
                    }
                }
                LittlePlay.Home -> cheer(t, true)
                LittlePlay.Flurry -> dizzy(t)
                LittlePlay.Stretch, null -> Unit
            }
        }
    }
}

private fun DrawScope.drawBall(at: Offset, t: Float) {
    val r = .096f * t.window(.02f, .098f, .836f, .954f)
    if (r <= 0f) return
    val impact = t.pulse(.45f, .49f, .549f) + t.pulse(.808f, .845f, .894f)
    ribbon(t, .068f, .54f * r, Color(0x93ffd774), steps = 6, sample = ::ballPosition)
    translate(at.x, at.y) {
        scale(r * (1f + .25f * impact), r * (1f - .25f * impact), Offset.Zero) {
            drawCircle(Toys.ball, 1f, Offset.Zero)
            drawCircle(Color.White, .266f, Offset(-.363f, -.39f))
        }
    }
    sparkle(at + Offset(.128f, -.117f), impact * .066f, amber)
}

internal fun DrawScope.drawBubble(at: Offset, t: Float) {
    val r = .166f * t.ease(.067f, .555f)
    if (r <= 0f) return
    if (t < .72f) {
        translate(at.x, at.y) {
            val wobble = .077f * sin(t * TURN * 3)
            scale(r * (1f - wobble), r * (1f + wobble), Offset.Zero) {
                drawCircle(Toys.bubble, 1f, Offset.Zero)
                drawCircle(sky, 1f, Offset.Zero, style = Toys.rim)
                drawArc(Color.White, 199f, 60f, false, Offset(-.76f, -.76f), Size(1.52f, 1.52f), style = Toys.ring)
                drawArc(Color(0xffffabde), 20f, 50f, false, Offset(-.94f, -.94f), Size(1.88f, 1.88f), style = Toys.rim)
                drawCircle(Color.White, .112f, Offset(.42f, .38f))
            }
        }
        sparkle(at - Offset(.104f, .112f), .068f * t.pulse(.39f, .586f, .72f), Color.White)
        return
    }
    val u = t.section(.72f, .977f)
    if (u >= 1f) return
    repeat(7) { i ->
        val ray = radial(i * TURN / 7 + .13f)
        val dist = (.136f + (i % 3) * .039f) * u * (2f - u)
        val point = at + ray * (r + dist) + Offset(0f, .113f * u * u)
        if (i % 3 == 0) sparkle(point, .064f * (1f - u), amber)
        else drawCircle(if (i % 2 == 0) sky else Color(0xffef94d7), .036f * (1f - u), point)
    }
}

private fun DrawScope.drawLeaf(at: Offset, t: Float) {
    val r = .124f * t.window(.013f, .174f, .8f, .98f)
    if (r <= 0f) return
    val breeze = t.section(.68f, .935f)
    if (breeze > 0f && breeze < 1f) repeat(3) { i ->
        val v = radial(-1.26f + i * .48f)
        val p = Offset(.049f, -.033f) + v * (.193f + .265f * breeze)
        drawLine(pearl, p, p + v * (.129f * breeze.arc(0f, 1f)), .038f * (1f - breeze), StrokeCap.Round)
    }
    translate(at.x, at.y) {
        rotate(59f * sin(t * TURN * 2) + 287f * breeze, Offset.Zero) {
            scale(r, r * (.81f + .18f * cos(t * TURN * 3)), Offset.Zero) {
                drawPath(Toys.leaf, Color(0xff4cc88a))
                drawLine(Color(0xffc6ffad), Offset(-1.18f, .31f), Offset(.52f, -.135f), .132f, StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.dream(t: Float) {
    repeat(2) { i ->
        val u = t.section(i * .293f, .707f + i * .293f)
        val r = .079f * u.window(0f, .31f, .595f, 1f)
        if (r <= 0f) return@repeat
        val p = Offset(.278f + .073f * sin(u * TURN), -.128f - .558f * u)
        val x = Offset(r, 0f)
        val y = Offset(0f, r)
        rotate(-15f + u * 26f, p) {
            drawLine(sky, p - x - y, p + x - y, r * .428f, StrokeCap.Round)
            drawLine(sky, p + x - y, p - x + y, r * .428f, StrokeCap.Round)
            drawLine(sky, p - x + y, p + x + y, r * .428f, StrokeCap.Round)
        }
    }
    sparkle(Offset(-.225f, -.389f), .075f * t.pulse(.25f, .525f, .837f), honey)
}

private fun DrawScope.dizzy(t: Float) {
    val strength = t.window(.017f, .19f, .687f, .969f)
    if (strength <= 0f) return
    repeat(3) { i ->
        fun orbit(f: Float): Offset {
            val a = TURN * (i / 3f + 1.35f * f)
            return Offset(.392f * cos(a), -.406f + .106f * sin(a))
        }
        ribbon(t, .054f, .024f * strength, Color(0xa6ffe197), 5, ::orbit)
        sparkle(orbit(t), .088f * strength, if (i == 1) sky else amber)
    }
}

private fun DrawScope.cheer(t: Float, high: Boolean) {
    repeat(5) { i ->
        val u = t.section(.109f + .029f * (i % 3), .82f + .05f * (i % 3))
        val f = u.pulse(0f, .335f, 1f)
        if (f <= 0f) return@repeat
        val a = TURN * (.498f + .124f * i)
        val at = radial(a) * (.31f + .254f * u) - Offset(0f, (if (high) .169f else .064f) * f)
        val tint = if (i % 2 == 0) amber else sky
        rotate(u * 45f, at) { sparkle(at, f * if (i % 2 == 0) .106f else .071f, tint) }
    }
}

internal fun DrawScope.drawPetAccents(mood: Mood, t: Float, finger: Float) {
    val s = size.minDimension
    if (s <= 0f || (abs(finger) < .08f && t >= 1f)) return
    translate(center.x, center.y) {
        scale(s, s, Offset.Zero) {
            if (abs(finger) > .08f) {
                val amount = abs(finger).coerceAtMost(1f)
                val side = if (finger > 0f) -1f else 1f
                repeat(3) { i ->
                    val at = Offset(side * .383f, -.115f + i * .126f)
                    val length = if (i == 1) .205f else .105f
                    drawLine(sky, at, at + Offset(side * length * amount, 0f),
                        .04f * amount, StrokeCap.Round, alpha = amount * .86f)
                }
            }
            if (t < 1f) when (mood) {
                Mood.Dizzy -> dizzy(t)
                Mood.Smile, Mood.Wink, Mood.Stars -> cheer(t, mood == Mood.Stars)
                Mood.Proud -> repeat(3) { i ->
                    val f = t.section(.12f + i * .054f, .716f + i * .054f)
                    val w = f.pulse(0f, .414f, 1f)
                    val pos = radial(TURN * (f + .33f * i)) * .445f - Offset(0f, .102f)
                    sparkle(pos, .103f * w, if (i == 2) sky else amber)
                }
                Mood.Surprise -> repeat(3) { i ->
                    val ray = radial(-1.09f + i * .44f)
                    val w = t.pulse(.17f, .401f, .731f)
                    if (w > 0f) drawLine(amber, ray * .456f, ray * (.456f + .157f * w),
                        .055f * w, StrokeCap.Round)
                }
                else -> Unit
            }
        }
    }
}
