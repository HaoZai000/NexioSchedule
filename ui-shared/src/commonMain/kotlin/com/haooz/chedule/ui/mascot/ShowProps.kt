package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.*

// 道具的尺寸以舞台高度为单位。景物在身后，手持物和抛出的帽子在身前。
internal fun DrawScope.drawScenery(scene: Outfit, t: Float, pose: Pose, fade: Float) {
    when (scene) {
        Outfit.Plain -> heartTrail(t, fade)
        Outfit.Rabbit -> moon(t, pose.prop, fade)
        Outfit.Wizard -> spell(t, pose, fade)
        Outfit.Bamboo -> waves(t, pose, fade)
        Outfit.Santa -> snowman(t, pose.prop, fade)
        Outfit.Graduate -> if (t in .26f.. .84f) {
            val air = t.section(.26f, .84f)
            val p = pose.prop - Offset(0f, .156f)
            halo(p, .174f * air.arc(0f, 1f), honey, .72f)
            ribbon(t, .092f, .017f * air.arc(0f, 1f), honey, steps = 7) {
                Outfit.Graduate.pose(max(it, .26f)).prop - Offset(0f, .157f)
            }
            sparkle(p + Offset(-.145f, -.049f), .046f * air.pulse(.1f, .37f, .69f), seaGold)
            sparkle(p + Offset(.178f, .034f), .037f * air.pulse(.271f, .603f, .86f), honey)
        }
        Outfit.Lantern, Outfit.Party -> Unit
        else -> festivalScenery(scene, t, pose, fade)
    }
}

internal fun DrawScope.drawHandProps(scene: Outfit, t: Float, pose: Pose, fade: Float) {
    when (scene) {
        Outfit.Wizard -> {
            val tip = pose.wandTip(t)
            val handle = pose.attachment(849f, 643f, accessory = false)
            val end = handle + (tip - handle) * fade
            drawLine(ink, handle, end, .026f * fade, StrokeCap.Round)
            drawLine(honey, handle, end, .012f * fade, StrokeCap.Round)
            val power = t.pulse(.048f, .417f, .597f)
            val radius = fade * (.042f + power * .042f)
            halo(end, radius * 1.62f, violet)
            sparkle(end, radius, honey)
            sparkle(end, radius * .627f, Color.White)
        }
        Outfit.Lantern -> {
            val p = pose.prop
            val free = t.ease(.406f, .498f)
            val glow = t.pulse(.184f, .469f, .713f)
            val weight = 1f - t.ease(.835f, .97f)
            val r = (.0516f + .019f * t.ease(.154f, .426f)) * weight
            val hand = pose.attachment(310f, 300f)
            val hook = p - Offset(0f, r * 1.055f)
            if (free < 1f) drawLine(seaGold, hand, hand + (hook - hand) * (1 - free),
                .011f * (1f - free), StrokeCap.Round)
            halo(p, r * (2.6f + glow), honey, .61f + .339f * glow)
            rotate(9f * sin(TURN * t * 2), p) { lantern(p, r) }
            repeat(4) { i ->
                val u = t.section(.424f + .034f * i, .717f + .036f * i)
                val v = radial(-.59f - i * .59f)
                sparkle(p + v * (.083f + u * .114f), u.pulse(0f, .29f, 1f) * .033f, seaGold)
            }
        }
        Outfit.Bamboo -> {
            val kick = t.pulse(.214f, .326f, .49f) + t.pulse(.647f, .721f, .915f)
            repeat(12) { i ->
                val seed = particles[i]
                val f = (t * 3 + seed.delay) % 1f
                val reach = .117f + .227f * f
                val y = (.034f + .144f * seed.depth) * f.arc(0f, 1f) * (.518f + kick)
                val spray = pose.prop - Offset(reach, y - .041f)
                drawCircle(if (i % 3 == 0) Color.White else ice, (.008f + .011f * seed.x) * (1f - f) * fade, spray)
            }
        }
        Outfit.Graduate -> if (t in .26f.. .84f) {
            val turn = t.ease(.26f, .84f)
            withTransform({
                translate(pose.prop.x, pose.prop.y + pose.squash * ACTOR * .34f)
                rotate(pose.angle, Offset.Zero)
                scale(ACTOR / 880f * (1 + pose.squash * .65f), ACTOR / 880f * (1 - pose.squash), Offset.Zero)
                translate(-512f, -512f)
                rotate(360f * turn, Offset(452f, 218f))
            }) { drawOutfit(Outfit.Graduate, pose.sway + 11f * sin(TURN * turn)) }
        } else if (t > .84f) {
            sparkle(pose.attachment(652f, 154f), .053f * t.pulse(.84f, .886f, .948f), honey)
        }
        else -> festivalForeground(scene, t, pose, fade)
    }
}

private object Props {
    val moon = Brush.radialGradient(
        listOf(Color(0xffffffea), Color(0xffffe59d), Color(0xffffbe56)), Offset(-.38f, -.34f), 1.556f,
    )
    val leaf = PathParser().parsePathString(
        "M-265 -20 Q-23 47 284 -56 Q218 72 -8 51 Q-196 58 -265 -20Z",
    ).toPath()
    val boat = Brush.verticalGradient(listOf(Color(0xff7ada87), teal, Color(0xff128378)), -43f, 58f)
    val snow = Brush.radialGradient(
        listOf(Color.White, Color(0xfff2faff), Color(0xffbedfff)), Offset(-.33f, -.376f), 1.633f,
    )
}

private fun DrawScope.moon(t: Float, target: Offset, fade: Float) {
    val touch = t.pulse(.628f, .677f, .806f)
    val radius = moonRadius(t) * fade
    halo(target, radius * (2.049f + .61f * touch), honey)
    translate(target.x, target.y) {
        scale(radius, radius, Offset.Zero) {
            drawCircle(Props.moon, 1f, Offset.Zero)
            drawCircle(seaGold, 1f, Offset.Zero, style = Stroke(.043f))
            drawCircle(Color(0x61ebae5e), .174f, Offset(-.413f, -.28f))
            drawCircle(Color(0x51ec9e44), .104f, Offset(-.239f, -.491f))
            drawCircle(Color(0x51ec9e44), .127f, Offset(.338f, .411f))
            drawArc(Color(0xbefffde8), 281f, 52f, false, Offset(-.834f, -.834f),
                Size(1.668f, 1.668f), style = Stroke(.079f, cap = StrokeCap.Round))
        }
    }
    sparkle(target + Offset(.067f, -.079f), .047f * t.pulse(.229f, .363f, .479f), Color.White)
    glitter(target, t.section(.661f, .956f), honey, .69f)
}

private fun DrawScope.spell(t: Float, pose: Pose, fade: Float) {
    val tip = pose.wandTip(t)
    val charge = t.section(.025f, .419f)
    if (charge < 1f) {
        val inward = charge.ease(0f, 1f)
        val reach = .203f * (1f - inward) + .029f
        val alpha = charge.window(0f, .169f, .789f, 1f)
        drawCircle(violet, reach, tip, alpha = .39f * alpha, style = Stroke(.006f))
        repeat(10) { i ->
            val a = (i / 10f + charge * .848f) * TURN
            val r = reach * (.845f + .155f * sin(a * 2 + charge * 14))
            val color = if (i % 2 == 0) violet else honey
            val p = tip + radial(a) * r
            sparkle(p, (.016f + (i % 3) * .006f) * alpha, color)
        }
        halo(tip, (.048f + .106f * charge) * fade, violet)
    }
    if (t < .42f) return
    val fly = t.section(.42f, .715f)
    val flame = t.window(.42f, .482f, .707f, .83f)
    if (flame > 0f) {
        ribbon(t, .119f, .051f * flame, violet, 13) { Outfit.Wizard.pose(max(it, .42f)).prop }
        ribbon(t, .081f, .019f * flame, Color(0xfffff1c8), 9) { Outfit.Wizard.pose(max(it, .42f)).prop }
    }
    val hit = t.section(.71f, .991f)
    val burst = hit.arc(0f, 1f)
    val star = pose.prop
    val r = (.056f + .032f * fly + .046f * burst) * (1 - hit.ease(.432f, 1f))
    halo(star, r * 2.38f, violet)
    rotate(121f * fly, star) {
        sparkle(star, r, violet)
        sparkle(star, .724f * r, Color.White)
    }
    if (burst > 0f) {
        drawCircle(violet, .222f * hit * (2 - hit), star, alpha = .66f * (1f - hit), style = Stroke(.007f))
        glitter(star, hit, violet)
    }
}

private fun DrawScope.waves(t: Float, pose: Pose, fade: Float) {
    for (i in 0..1) {
        val color = if (i == 0) Color(0xff78cae8) else Color(0xff29aca6)
        fun position(u: Float): Offset {
            val x = u * 1.62f - .81f
            val y = .323f + .026f * sin((x * 1.628f + t * 1.73f) * TURN + i * 2) + .047f * i
            return Offset(x, y)
        }
        var prev = position(0f)
        for (j in 1..36) {
            val u = j / 36f
            val next = position(u)
            drawLine(color, prev, next, .012f, StrokeCap.Round, alpha = u.arc(0f, 1f) * fade * .684f)
            prev = next
        }
    }
    val at = pose.prop
    translate(at.x, at.y) {
        rotate(pose.angle * .61f, Offset.Zero) {
            scale(.001f * fade, .001f * fade, Offset.Zero) {
                drawPath(Props.leaf, Props.boat)
                drawLine(Color(0xffd4ffad), Offset(-177f, 14f), Offset(203f, -6f), 11f, StrokeCap.Round)
                drawCircle(honey, 21f, Offset(222f, -11f))
            }
        }
    }
}

private fun DrawScope.snowman(t: Float, target: Offset, fade: Float) {
    val push = t.ease(.055f, .628f)
    val r = (.051f + .094f * push) * fade
    val drop = t.ease(.557f, .757f)
    val bounce = t.arc(.757f, .86f)
    val thump = t.pulse(.733f, .768f, .847f)
    translate(target.x, target.y) {
        scale(r * (1f + .061f * thump), r * (1f - .081f * thump), Offset.Zero) {
            drawCircle(Props.snow, 1f, Offset.Zero)
            drawCircle(ice, 1f, Offset.Zero, style = Stroke(.047f))
            rotate(367f * push, Offset.Zero) {
                drawCircle(Color(0x895dbfff), .088f, Offset(.286f, .329f))
                drawCircle(Color(0x5771c7ff), .137f, Offset(-.428f, -.318f))
            }
            if (drop > .973f) for (i in 0..1) drawCircle(ink, .086f, Offset(0f, -.235f + .397f * i))
        }
    }
    if (t <= .557f) return
    val head = target - Offset(-.068f * (1 - drop), .197f + .308f * (1 - drop) + .042f * bounce - .023f * thump)
    val radius = r * .72f * t.ease(.557f, .616f)
    translate(head.x, head.y) {
        scale(radius, radius * (1f - .105f * thump), Offset.Zero) {
            rotate((drop - 1) * 23f, Offset.Zero) {
                drawCircle(Props.snow, 1f, Offset.Zero)
                drawCircle(ice, 1f, Offset.Zero, style = Stroke(.055f))
                drawCircle(ink, .106f, Offset(-.362f, -.105f))
                drawCircle(ink, .106f, Offset(.316f, -.105f))
                drawLine(Color(0xffff9148), Offset(-.02f, .077f), Offset(-.336f, .156f), .135f, StrokeCap.Round)
                drawLine(Color(0xffe64d5e), Offset(-.728f, .705f), Offset(.724f, .705f), .323f, StrokeCap.Round)
                drawLine(Color(0xffe64d5e), Offset(.457f, .8f), Offset(.727f, 1.38f), .289f, StrokeCap.Round)
            }
        }
    }
    snowflake(head - Offset(-.142f, .119f), t.pulse(.749f, .813f, .917f) * .058f, 1f)
}

private fun DrawScope.heartTrail(t: Float, fade: Float) {
    ribbon(t, .152f, .063f * fade, Color(0xb073cfff)) { Outfit.Plain.pose(it).at }
    ribbon(t, .109f, .02f * fade, pearlBlue) { Outfit.Plain.pose(it).at }
    if (t <= .589f) return
    val trace = t.ease(.589f, .877f)
    fun heart(s: Float): Offset {
        val a = s * PI.toFloat()
        val x = .013f * 16 * sin(a).pow(3)
        val y = -.013f * (13 * cos(a) - 5 * cos(2 * a) - 2 * cos(3 * a) - cos(4 * a))
        return Offset(x, y - .121f)
    }
    for (dir in -1..1 step 2) {
        var last = heart(0f)
        for (i in 1..24) {
            val q = i / 24f
            val p = heart(min(trace, q) * dir)
            drawLine(peach, last, p, .022f * fade, StrokeCap.Round, alpha = fade)
            last = p
            if (q >= trace) break
        }
        halo(last, .051f * fade, peach)
        sparkle(last, .027f * fade, Color.White)
    }
    sparkle(Offset(.166f, -.233f), .061f * t.pulse(.743f, .855f, .954f), honey)
}

private val pearlBlue = Color(0xffedfbff)

internal fun DrawScope.glitter(center: Offset, f: Float, tint: Color, spread: Float = 1f) {
    if (f <= 0f || f >= 1f) return
    repeat(16) { i ->
        val seed = particles[i]
        val u = f.section(seed.delay * .085f, .724f + .275f * seed.depth)
        if (u <= 0f || u >= 1f) return@repeat
        val dir = radial(TURN * i / 16 + seed.spin * .105f)
        val distance = (.163f + .171f * seed.x) * u * (2 - u) * spread
        val p = center + dir * distance + Offset(0f, .127f * u * u * spread)
        val r = .04f * u.pulse(0f, .207f, 1f)
        if (i % 3 == 0) drawCircle(tint, r * .47f, p)
        else sparkle(p, r, if (i % 2 == 0) tint else honey)
    }
}
