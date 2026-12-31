package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// 舞台坐标与 ShowFrame 一致。道具相对于同一条轨迹计算，动作领先接触点少许，便于看清预备动作。
internal fun festivalPose(outfit: Outfit, t: Float): Pose {
    val beat = TURN * t
    val idle = sin(beat)
    return when (outfit) {
        Outfit.Midnight -> {
            val turn = t.ease(.08f, .69f)
            val chime = t.arc(.62f, .86f)
            val hand = (turn - 1f) * TURN * .68f
            val tip = Offset(.221f, -.103f) + Offset(sin(hand), -cos(hand)) * .202f
            Pose(-.254f + .102f * sin(beat - .5f), .096f - .188f * chime,
                -13f + 29f * turn - chime * 15f, .096f * t.pulse(.52f, .60f, .70f) - .058f * chime,
                .88f, if (turn < .95f) Mood.Curious else Mood.Stars, tip, 11f * idle, tip.y * 2.6f)
        }
        Outfit.Lion -> {
            val leap = t.arc(.16f, .49f) + .74f * t.arc(.519f, .81f)
            val stomp = t.pulse(.03f, .104f, .168f) + t.pulse(.414f, .509f, .568f) + t.pulse(.776f, .845f, .938f)
            val chase = t.ease(.12f, .49f) - t.ease(.51f, .84f)
            val x = -.34f + chase * .66f
            val ball = lionBall(t)
            Pose(x, .158f - .291f * leap, cos(beat) * (13f + 9f * stomp), .17f * stomp - .072f * leap,
                ((ball.x - x) * 2f).coerceIn(-1f, 1f), if (leap > .63f) Mood.Stars else Mood.Proud,
                ball, 13f * sin(beat * 3f), -.5f * leap)
        }
        Outfit.Fortune -> {
            val catch = t.pulse(.42f, .553f, .69f)
            val jump = t.arc(.535f, .82f)
            val x = -.247f + .424f * t.ease(.053f, .48f) - .188f * t.ease(.71f, .95f)
            val packet = Offset(.21f - .048f * t.ease(.24f, .54f), -.4f + .322f * t.ease(.11f, .55f))
            Pose(x, .133f - .212f * jump, 14f * idle - 11f * catch, .138f * catch - .047f * jump,
                .62f * cos(beat), if (t < .54f) Mood.Curious else Mood.Smile, packet, 12f * sin(beat * 3), -.87f + .84f * jump)
        }
        Outfit.Cupid -> {
            val send = t.ease(.314f, .805f)
            val flutter = sin(beat * 4)
            Pose(-.304f + .21f * t.ease(.06f, .32f) - .24f * send, .07f + .047f * flutter - .084f * idle,
                -9f * idle + 11f * flutter, .063f * flutter, .8f,
                if (send < .87f) Mood.Shy else Mood.Wink, Offset(.014f + .385f * send, .076f - .273f * t.arc(.32f, .82f)),
                8f * flutter, -.64f * t.arc(.32f, .82f))
        }
        Outfit.Blossom -> {
            val minuet = t.ease(.094f, .84f)
            val tiptoe = abs(sin(beat * 2))
            Pose(-.423f + .836f * minuet, .149f - .138f * tiptoe,
                13f * sin(beat * 2) + 360f * t.ease(.368f, .634f), .11f - .159f * tiptoe,
                .77f - 1.49f * t.ease(.74f, .867f), if (tiptoe > .52f) Mood.Smile else Mood.Wink,
                sway = 11f * sin(beat * 2 - .4f), gazeY = .51f)
        }
        Outfit.Sprout -> {
            val lean = t.window(.115f, .299f, .41f, .555f)
            val grow = t.ease(.383f, .84f)
            val drop = t.section(.215f, .427f)
            Pose(-.321f + .112f * lean, .132f - .125f * t.arc(.558f, .813f),
                28f * lean - 12f * grow, .089f * lean, .82f, if (grow > .55f) Mood.Stars else Mood.Curious,
                Offset(.018f + .23f * drop, -.045f + .276f * drop * drop - .188f * drop * (1 - drop)),
                12f * idle, .61f - 1.5f * grow)
        }
        Outfit.Jester -> {
            val track = juggle(t, 1)
            val bounce = abs(sin(beat * 3))
            Pose(.102f * sin(beat * 3), .157f - .075f * bounce,
                16f * sin(beat * 3 + .32f), .117f - .159f * bounce, track.x * 2,
                if (bounce > .64f) Mood.Surprise else Mood.Smile, track, 15f * cos(beat * 3), -.8f)
        }
        Outfit.Rain -> {
            val hop = t.arc(.209f, .474f) + t.arc(.561f, .789f) * .64f
            val splash = t.pulse(.434f, .51f, .569f) + t.pulse(.764f, .826f, .927f)
            Pose(-.392f + .416f * t.ease(.17f, .48f) + .304f * t.ease(.534f, .8f),
                .159f - .223f * hop, 11f * idle - 19f * hop, .146f * splash - .07f * hop,
                .67f * idle, if (splash > .21f) Mood.Smile else Mood.Curious,
                sway = -11f * sin(beat * 2), gazeY = .64f * (1 - hop))
        }
        Outfit.Reader -> {
            val lift = t.ease(.24f, .859f)
            val flutter = sin(lift * TURN)
            val jet = Offset(.034f + .55f * lift, .13f - .37f * lift - .158f * flutter)
            Pose(-.293f + .116f * idle, .132f - .103f * t.arc(.321f, .583f),
                18f - 35f * lift + 5f * flutter, .071f * t.pulse(.1f, .239f, .34f),
                .764f, if (lift < .16f) Mood.Serious else Mood.Wink, jet, -6f * idle, .41f - 1.4f * lift)
        }
        Outfit.Builder -> {
            val push = t.ease(.11f, .689f)
            val strain = t.window(.08f, .22f, .55f, .758f)
            val step = sin(beat * 5) * strain
            val end = t.arc(.673f, .886f)
            Pose(-.503f + .378f * push, .153f - .029f * abs(step) - .183f * end,
                19f * strain + 6f * step - 12f * end, .089f * strain - .042f * step, .79f,
                if (push < .91f) Mood.Serious else Mood.Proud,
                Offset(-.146f + .378f * push, .139f), 5f * step, .22f - .94f * end)
        }
        Outfit.Pinwheel -> {
            val flight = t.window(.153f, .459f, .661f, .913f)
            val spin = t.pulse(.07f, .184f, .289f) + t.pulse(.85f, .918f, .981f)
            Pose(-.361f + .721f * t.ease(.2f, .87f), .157f - .284f * flight + .019f * sin(beat * 3),
                -14f * idle, .104f * spin - .062f * flight, .7f * cos(beat),
                if (flight < .58f) Mood.Curious else Mood.Smile, sway = 5f * sin(beat * 4), gazeY = -.79f * idle)
        }
        Outfit.Magpie -> {
            val x = -.414f + .828f * t.ease(.09f, .91f)
            val tiptoe = abs(sin(beat * 3f))
            val bird = Offset(x + .164f * cos(beat), -.235f - .073f * sin(beat * 2))
            Pose(x, .16f - .162f * (1f - x * x / .172f) - .046f * tiptoe, 8f * sin(beat * 3),
                .069f - .095f * tiptoe, (bird.x - x) * 5, if (t in .38f.. .658f) Mood.Stars else Mood.Curious,
                bird, 7f * idle, -.75f)
        }
        Outfit.Voyager -> {
            val up = t.ease(.087f, .331f) + t.ease(.396f, .635f)
            val climb = t.arc(.101f, .325f) + t.arc(.41f, .631f)
            Pose(-.46f + .276f * up, .169f - .083f * up - .145f * climb,
                18f * climb - 9f * t.ease(.625f, .817f), .094f - .118f * climb,
                .88f, if (up > 1.89f) Mood.Proud else Mood.Serious,
                Offset(.424f, .085f - .329f * t.ease(.36f, .884f)), -8f * climb, -.5f)
        }
        Outfit.Harvest -> {
            val roll = t.ease(.097f, .741f)
            val trip = t.arc(.569f, .848f)
            val x = -.521f + .562f * roll
            val step = sin(beat * 4) * roll
            Pose(x, .144f - .022f * abs(step) - .17f * trip,
                15f + 5f * step - 31f * trip, .052f * step + .14f * t.pulse(.805f, .861f, .95f),
                .826f, if (trip > .36f) Mood.Surprise else Mood.Smile,
                Offset(x + .361f + .076f * trip, .172f - .08f * trip), -10f * step, .37f)
        }
        Outfit.Solstice -> {
            val scoop = t.ease(.08f, .471f)
            val catch = t.pulse(.34f, .467f, .557f)
            val ball = Offset(-.08f + .343f * scoop, -.254f + .374f * scoop * scoop)
            Pose(-.388f + .232f * scoop - .163f * t.ease(.56f, .87f), .136f - .064f * idle,
                13f * catch - 9f * sin(beat * 2), .117f * catch, .73f,
                if (t < .46f) Mood.Curious else Mood.Smile, ball, 8f * idle, -.84f + 1.07f * scoop)
        }
        Outfit.Reindeer -> {
            val jump = t.arc(.132f, .436f)
            val step = t.ease(.091f, .482f)
            val reveal = t.ease(.54f, .81f)
            Pose(-.466f + .376f * step - .184f * reveal, .155f - .23f * jump,
                -21f * jump + 16f * sin(beat) - 17f * reveal, .138f * t.pulse(.389f, .451f, .552f),
                .78f, if (reveal < .52f) Mood.Proud else Mood.Stars,
                Offset(.247f - .148f * reveal, .116f - .312f * reveal - .055f * t.arc(.54f, .81f)),
                12f * jump, .36f - 1.39f * reveal)
        }
        else -> error("Missing festival choreography: $outfit")
    }
}

// 两个弹跳弧分别越过额头。第二次小奈跳得低，绣球也少回弹一点。
internal fun lionBall(t: Float) = Offset(
    .448f * sin(t * TURN + .32f),
    .122f - .492f * (t.arc(.171f, .56f) + .91f * t.arc(.561f, .995f)),
)

internal fun juggle(t: Float, index: Int): Offset {
    val phase = t * 1.42f + index / 3f
    val x = cos(phase * TURN)
    val air = abs(sin(phase * TURN))
    return Offset(x * .409f, .121f - .479f * air)
}
