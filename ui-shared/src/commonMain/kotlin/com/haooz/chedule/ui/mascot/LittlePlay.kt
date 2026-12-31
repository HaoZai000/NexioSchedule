package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sign

// 小动作的坐标以图标边长为单位，原点在中心。道具和目光共用同一条轨迹。
internal enum class LittlePlay(val ms: Int) {
    Catch(2370), Bubble(2670), Sneeze(2260), Dance(2110), Stretch(2570), Dream(3240),
    Page(560), Home(790), Flurry(825)
}

internal fun idleChoices(mood: Mood, last: LittlePlay?): List<LittlePlay> = when (mood) {
    Mood.Awake -> listOf(LittlePlay.Catch, LittlePlay.Bubble, LittlePlay.Sneeze, LittlePlay.Dance, LittlePlay.Stretch)
    Mood.Sleep, Mood.Drowsy -> listOf(LittlePlay.Dream, LittlePlay.Stretch)
    else -> emptyList()
}.filterNot { it == last }

internal fun landing(home: Boolean, streak: Int) = when {
    home -> LittlePlay.Home
    streak >= 3 -> LittlePlay.Flurry
    else -> LittlePlay.Page
}

internal fun pageLean(delta: Float): SmallPose {
    // 视线先看向新页，身体和配饰依次跟上。越界或半途松手时沿原路退回。
    val u = abs(delta)
    val look = sign(delta) * u.window(0f, .18f, .65f, 1f)
    val lean = sign(delta) * u.window(.025f, .39f, .58f, 1f)
    val sway = sign(delta) * u.pulse(.08f, .52f, 1f)
    return SmallPose(look, -.33f * abs(look), 8f * lean, .087f * abs(lean),
        sway = -13f * sway, mood = if (abs(look) > .33f) Mood.Curious else null,
        slide = .037f * lean, t = u.coerceAtMost(1f), shine = abs(sway) * .86f)
}

internal fun ballPosition(t: Float): Offset {
    val x = -.235f + .47f * (t.section(.105f, .49f) - t.section(.49f, .842f))
    val flight = t.arc(.105f, .49f) + .68f * t.arc(.49f, .842f)
    return Offset(x, -.272f - .398f * flight - x * .15f)
}

internal fun LittlePlay.frame(t: Float, dir: Float = 1f): SmallPose {
    if (t <= 0f || t >= 1f) return SmallPose()
    val wave = t.pulse(0f, .5f, 1f)
    val beat = TURN * t
    val pose = when (this) {
        LittlePlay.Catch -> {
            val ball = ballPosition(t)
            // 落球前眼神已经在等它；接住时身体下沉，第二次弹起的高度更低。
            val look = ballPosition((t + .028f).coerceAtMost(1f))
            val weight = t.window(0f, .11f, .83f, .98f)
            val bump = t.pulse(.428f, .507f, .57f) + t.pulse(.79f, .853f, .938f)
            val hop = t.arc(.10f, .265f) + .66f * t.arc(.505f, .67f)
            SmallPose(look.x * 3.9f * weight, (look.y + .2f) * 1.9f * weight,
                ball.x * 27f * weight, .12f * (bump + t.pulse(0f, .075f, .142f)) - .061f * hop,
                .08f * hop, -9f * bump + 7f * hop,
                if (t > .845f) Mood.Smile else Mood.Curious, ball, blink = 1f - .66f * bump)
        }
        LittlePlay.Bubble -> {
            val grow = t.ease(.07f, .69f)
            val pop = t.arc(.72f, .91f)
            val breath = t.pulse(.05f, .21f, .42f)
            val bubble = Offset(.283f + .113f * sin(beat * 1.365f), -.035f - .511f * grow)
            val follow = t.window(0f, .18f, .78f, 1f)
            SmallPose(bubble.x * 2.3f * follow, -grow * follow, -7f * breath - 12f * pop,
                .094f * breath - .078f * pop + .075f * t.pulse(.895f, .923f, .984f), .091f * pop,
                11f * t.pulse(.73f, .86f, .97f), when {
                    t > .896f -> Mood.Smile
                    t > .726f -> Mood.Surprise
                    else -> Mood.Curious
                }, bubble, blink = 1f - .86f * t.pulse(.666f, .716f, .761f))
        }
        LittlePlay.Sneeze -> {
            val tickle = t.pulse(.287f, .59f, .69f)
            val sneeze = t.arc(.678f, .826f)
            val puff = t.ease(.687f, .96f)
            val leaf = Offset(.315f * cos(beat * 1.55f) * (1 - t.ease(.2f, .55f)) + puff * .464f,
                -.606f + .476f * t.ease(0f, .5f) - .443f * puff)
            SmallPose(leaf.x * 2.9f * t.window(0f, .12f, .67f, .88f), -wave, tickle * sin(beat * 7) * 6 - 16 * sneeze,
                .148f * tickle - .097f * sneeze + .1f * t.pulse(.818f, .867f, .955f), .117f * sneeze,
                16 * t.pulse(.69f, .803f, .89f), when {
                    t > .84f -> Mood.Wink
                    t > .567f -> Mood.Sleep
                    else -> Mood.Curious
                }, leaf)
        }
        LittlePlay.Dance -> {
            val dance = t.window(0f, .13f, .805f, 1f)
            val swing = sin(beat * 2) * dance
            val step = abs(swing)
            SmallPose(swing * .65f, -step * .45f, 12 * swing, (.095f - .186f * step) * dance,
                .103f * step, -14 * sin(beat * 2 - .68f) * dance,
                if (t < .48f) Mood.Wink else Mood.Smile, slide = .058f * swing)
        }
        LittlePlay.Stretch -> {
            val stretch = t.window(.13f, .42f, .62f, .89f)
            SmallPose(tilt = -11f * sin(beat) * wave, squash = .093f * t.pulse(0f, .1f, .2f) -
                .138f * stretch + .083f * t.pulse(.82f, .893f, .987f), lift = stretch * .028f,
                sway = 12 * sin(beat - .48f) * wave, mood = if (stretch > .2f) Mood.Sleep else null,
                blink = 1f - .92f * stretch)
        }
        LittlePlay.Dream -> SmallPose(tilt = -9f * wave, squash = .073f * sin(beat * 1.5f) * wave,
            mood = Mood.Sleep, sway = 7f * wave)
        LittlePlay.Page, LittlePlay.Home, LittlePlay.Flurry -> {
            val hop = t.arc(.102f, .618f)
            val settle = t.pulse(.58f, .685f, .793f) - .32f * t.pulse(.774f, .842f, .97f)
            val flurry = this == LittlePlay.Flurry
            val height = when (this) {
                LittlePlay.Home -> .166f
                LittlePlay.Flurry -> .063f
                else -> .084f
            }
            SmallPose(dir * wave, -.72f * hop,
                dir * if (flurry) sin(beat * 2.6f) * wave * 16 else 8f * (settle - hop),
                .056f * t.pulse(0f, .074f, .135f) + .129f * settle - .06f * hop, hop * height,
                dir * 12 * (t.pulse(.1f, .44f, .68f) - settle), when (this) {
                    LittlePlay.Home -> if (t < .615f) Mood.Stars else Mood.Smile
                    LittlePlay.Flurry -> Mood.Dizzy
                    else -> Mood.Wink
                }, blink = 1f - .75f * t.pulse(.61f, .682f, .781f), slide = .047f * dir * hop)
        }
    }
    val emphasis = when (this) {
        LittlePlay.Dream, LittlePlay.Stretch -> 0f
        LittlePlay.Catch -> .87f * t.pulse(.1f, .3f, .49f)
        else -> .79f * wave
    }
    return pose.copy(play = this, t = t, shine = emphasis,
        mood = pose.mood.takeIf { t in .045f.. .956f })
}
