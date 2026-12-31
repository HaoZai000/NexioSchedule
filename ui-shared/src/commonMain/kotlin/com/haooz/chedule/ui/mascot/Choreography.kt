package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal const val TURN = (2 * PI).toFloat()
internal const val ACTOR = .468f
internal fun Float.section(start: Float, end: Float) = ((this - start) / (end - start)).coerceIn(0f, 1f)
internal fun Float.ease(start: Float, end: Float): Float {
    val u = section(start, end)
    return u * u * (3 - 2 * u)
}
internal fun Float.arc(start: Float, end: Float): Float {
    val u = section(start, end)
    return 4 * u * (1 - u)
}

private fun Offset.turn(degrees: Float): Offset {
    val rad = degrees * TURN / 360f
    val c = cos(rad)
    val s = sin(rad)
    return Offset(x * c - y * s, x * s + y * c)
}

// 以舞台高度为单位，中心为原点。每个动作同时给出身体、视线和道具的位置。
internal data class Pose(
    val x: Float, val y: Float, val angle: Float, val squash: Float,
    val gaze: Float, val mood: Mood, val prop: Offset = Offset.Zero,
    val sway: Float = 0f, val gazeY: Float = 0f,
) {
    val at get() = Offset(x, y)

    // 先算配饰的局部转轴，再算身体。与 drawOutfit、drawMascotArt 的变换顺序一致。
    fun attachment(px: Float, py: Float, accessory: Boolean = true): Offset {
        val pivot = Offset(453f, 300f)
        val local = Offset(px, py)
        val point = if (accessory) pivot + (local - pivot).turn(sway) else local
        val delta = Offset((point.x - 512) * (1 + squash * .65f), (point.y - 512) * (1 - squash))
        return at + Offset(0f, squash * ACTOR * .34f) + delta.turn(angle) * (ACTOR / 880f)
    }
}

internal const val EAR_LENGTH = 179f
internal const val EAR_RADIUS = 56f
internal fun earBase(side: Int) = Offset(455f + side * 97, 299f - side * 20)
internal fun earBend(side: Int, sway: Float) = side * 17f + sway * (if (side == 1) .75f else .44f)
internal fun moonRadius(t: Float) = .089f + .017f * t.pulse(.623f, .674f, .806f)

internal fun Outfit.durationMs() = when (this) {
    Outfit.Plain -> 3040
    Outfit.Party -> 4180
    Outfit.Wizard, Outfit.Lantern -> 3840
    Outfit.Rabbit, Outfit.Santa -> 3700
    Outfit.Bamboo, Outfit.Graduate -> 3490
    Outfit.Midnight, Outfit.Lion, Outfit.Sprout, Outfit.Reindeer -> 4140
    Outfit.Harvest, Outfit.Cupid, Outfit.Magpie, Outfit.Solstice -> 3960
    Outfit.Fortune, Outfit.Jester, Outfit.Rain, Outfit.Voyager -> 3790
    Outfit.Builder, Outfit.Reader, Outfit.Blossom, Outfit.Pinwheel -> 3630
}

internal fun Pose.wandTip(t: Float): Offset {
    val sweep = t.pulse(.08f, .305f, .439f)
    val flick = t.pulse(.33f, .426f, .69f)
    val hand = attachment(849f, 643f, accessory = false)
    return hand + Offset(.149f, -.281f).turn(-24f * sweep + 38f * flick)
}

private fun castingPose(t: Float): Pose {
    val charge = t.pulse(.022f, .286f, .436f)
    val recoil = t.pulse(.361f, .45f, .625f)
    val hover = t.window(.038f, .31f, .595f, .917f)
    return Pose(-.302f - .085f * recoil, .108f - .119f * hover + .018f * sin(t * TURN * 2),
        -13f * charge + 19f * recoil - 5f * t.pulse(.623f, .764f, .942f),
        .079f * recoil - .033f * charge, .94f, when {
            t < .411f -> Mood.Serious
            t < .706f -> Mood.Surprise
            t < .84f -> Mood.Stars
            else -> Mood.Proud
        }, sway = 10f * charge - 15f * t.pulse(.389f, .489f, .72f), gazeY = -.57f)
}

private val wandRelease = castingPose(.42f).wandTip(.42f)

internal fun Outfit.pose(t: Float): Pose {
    val beat = t * TURN
    return when (this) {
        Outfit.Rabbit -> {
            // 落第一次时月亮又溜走，第二跳用耳尖把它顶亮。
            val a = t.section(.119f, .381f)
            val b = t.section(.477f, .786f)
            val hop = .202f * t.arc(.119f, .381f) + .364f * t.arc(.477f, .786f)
            val load = t.pulse(.016f, .088f, .139f) + t.pulse(.352f, .418f, .497f) +
                t.pulse(.764f, .819f, .907f) - .24f * t.pulse(.879f, .926f, .997f)
            val chase = t.ease(.095f, .299f) + t.ease(.374f, .573f)
            val nudge = t.ease(.656f, .802f)
            val moon = Offset(-.076f + .2f * chase + .137f * nudge,
                -.197f - .063f * chase - .071f * t.arc(.656f, .877f))
            val x = -.461f + .354f * a + .477f * b
            val gaze = ((moon.x - x) * 3.8f).coerceIn(-1f, 1f)
            Pose(x, .182f - hop, 6f * load - 28f * hop,
                .165f * load - .19f * hop, gaze, when {
                    t in .648f.. .786f -> Mood.Stars
                    t > .786f -> Mood.Smile
                    load > .54f -> Mood.Serious
                    else -> Mood.Curious
                }, moon, 12f * t.pulse(.144f, .268f, .444f) - 10f * t.pulse(.381f, .46f, .57f) +
                    11f * t.pulse(.58f, .653f, .715f) - 16f * t.pulse(.65f, .71f, .83f) + 9f * load, -.76f)
        }
        Outfit.Wizard -> {
            val pose = castingPose(t)
            // 发射后从发射瞬间的杖尖出发，后坐力不会拖着已经飞出的星星走。
            val tip = if (t <= .42f) pose.wandTip(t) else wandRelease
            val shot = t.section(.42f, .715f)
            pose.copy(prop = tip + (Offset(.393f, -.092f) - tip) * shot - Offset(0f, .168f * shot.arc(0f, 1f)))
        }
        Outfit.Lantern -> {
            val lift = t.ease(.114f, .445f)
            val release = t.ease(.455f, .976f)
            val hover = lift - t.ease(.55f, .857f)
            val p = Pose(.103f + .081f * sin(beat), .172f - .224f * hover, -8f * sin(beat),
                .109f * t.pulse(.019f, .121f, .229f) + .079f * t.pulse(.81f, .868f, .97f),
                -.78f, if (t in .46f.. .659f || t > .847f) Mood.Smile else Mood.Curious,
                sway = 6f * sin(beat), gazeY = -.42f - .567f * release)
            val held = p.attachment(207f, 310f)
            val air = Offset(-.182f - .136f * release + .039f * sin(beat * 1.6f), -.192f - .454f * release)
            p.copy(prop = held + (air - held) * lift)
        }
        Outfit.Bamboo -> {
            val crest = t.arc(.302f, .674f)
            val wake = sin(beat * 2)
            val land = t.pulse(.657f, .722f, .804f)
            val x = -.526f + 1.052f * t.ease(0f, 1f)
            val y = .124f + .036f * wake - .247f * crest
            Pose(x, y, 11f * cos(beat * 2) - 16f * crest + 8f * land,
                .115f * land + .083f * t.pulse(.19f, .26f, .33f) - .05f * crest, .86f,
                if (crest > .5f) Mood.Wink else if (t > .754f) Mood.Smile else Mood.Serious,
                Offset(x, y + .157f), 10f * sin(beat * 2 - .48f))
        }
        Outfit.Santa -> {
            val push = t.ease(.055f, .628f)
            val step = sin(push * TURN * 3.5f)
            val jump = t.arc(.666f, .887f)
            val ball = Offset(-.316f + .602f * push, .318f - .096f * push)
            Pose(-.547f + .498f * push - .095f * jump,
                .167f - .033f * abs(step) - .174f * jump,
                10f * t.window(0f, .16f, .56f, .728f) + 6f * step - 21f * jump,
                .071f * step + .115f * t.pulse(.576f, .64f, .691f) + .103f * t.pulse(.866f, .927f, .989f),
                .938f, when {
                    t < .617f -> Mood.Serious
                    t < .775f -> Mood.Surprise
                    else -> Mood.Smile
                }, ball, -7f * step + 11f * jump, .396f - jump)
        }
        Outfit.Graduate -> {
            val jump = t.arc(.16f, .514f)
            val toss = t.arc(.26f, .84f)
            val load = t.pulse(.03f, .117f, .178f) + t.pulse(.486f, .553f, .625f) + t.pulse(.836f, .88f, .96f)
            val x = .072f * sin(beat)
            val y = .178f - .103f * jump
            Pose(x, y, -10f * jump + load * 6f, .162f * load,
                .59f * sin(beat), if (t in .26f.. .83f) Mood.Surprise else Mood.Smile,
                Offset(x + .061f * toss, y - .318f * toss), 9f * load, -toss)
        }
        Outfit.Party -> {
            val fire = t.arc(.026f, .228f) + t.arc(.296f, .498f) + t.arc(.566f, .768f)
            val x = -.328f + .324f * (t.ease(.15f, .35f) + t.ease(.42f, .62f)) - .32f * t.ease(.755f, .988f)
            val load = t.pulse(.192f, .242f, .305f) + t.pulse(.464f, .512f, .577f) +
                t.pulse(.74f, .79f, .856f)
            val p = Pose(x, .047f - fire * .128f, 11f * sin(beat * 3),
                .114f * load - .062f * fire, (x * 2.5f).coerceIn(-1f, 1f),
                if (fire > .55f) Mood.Stars else Mood.Smile, sway = -11f * sin(beat * 3 - .37f), gazeY = -fire)
            p.copy(prop = p.attachment(418f, 78f))
        }
        Outfit.Plain -> {
            val flip = t.ease(.235f, .685f)
            val hop = t.arc(.206f, .719f)
            val lift = t.pulse(.066f, .161f, .224f) + t.pulse(.699f, .758f, .847f)
            Pose(-.365f * sin(beat), .157f - .293f * hop, 360f * flip,
                .147f * lift - .049f * hop, -.73f * cos(beat),
                if (t < .705f) Mood.Wink else Mood.Shy, Offset(0f, -.161f), gazeY = -.35f)
        }
        else -> festivalPose(this, t)
    }
}
