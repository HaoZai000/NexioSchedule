package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

// 抛物线用于腾空。手势、表情和配饰在峰值两侧分别缓动，端点速度为零。
internal fun Float.pulse(start: Float, peak: Float, end: Float) =
    ease(start, peak) - ease(peak, end)

internal fun Float.window(start: Float, open: Float, close: Float, end: Float) =
    ease(start, open) - ease(close, end)

internal fun mix(a: Float, b: Float, progress: Float) = a + (b - a) * progress

internal data class SmallPose(
    val gaze: Float = 0f, val gazeY: Float = 0f, val tilt: Float = 0f,
    val squash: Float = 0f, val lift: Float = 0f, val sway: Float = 0f,
    val mood: Mood? = null, val prop: Offset = Offset.Zero,
    val play: LittlePlay? = null, val t: Float = 0f, val blink: Float = 1f,
    val shine: Float = 0f, val slide: Float = 0f,
) {
    // 连击或飞行中断时沿最近的角度接住当前姿态，避免翻完一圈再倒转一圈。
    fun towards(to: SmallPose, amount: Float): SmallPose {
        if (amount >= 1f) return to
        if (amount <= 0f) return this
        val turn = (to.tilt - tilt + 540f) % 360f - 180f
        return to.copy(
            gaze = mix(gaze, to.gaze, amount), gazeY = mix(gazeY, to.gazeY, amount),
            tilt = tilt + turn * amount, squash = mix(squash, to.squash, amount),
            lift = mix(lift, to.lift, amount), sway = mix(sway, to.sway, amount),
            mood = if (amount < .45f) mood else to.mood,
            blink = mix(blink, to.blink, amount), slide = mix(slide, to.slide, amount),
        )
    }
}

internal fun welcomePose(t: Float, finish: Boolean): SmallPose {
    val wake = if (finish) 1f else t.ease(.09f, .25f)
    val prepare = t.pulse(.17f, .255f, .33f)
    val hop = t.arc(.30f, .65f)
    val settle = t.pulse(.63f, .69f, .79f) - .32f * t.pulse(.75f, .82f, .95f)
    val peek = t.pulse(.09f, .32f, .54f) - .72f * t.pulse(.5f, .68f, .98f)
    val wink = t.window(.4f, .49f, .61f, .73f)
    return SmallPose(
        gaze = if (finish) -.68f * peek else .64f * peek,
        gazeY = .34f * prepare - .5f * hop, tilt = -6f * (1 - wake) + (if (finish) -9 else 8) * hop,
        squash = .09f * (1 - wake) + .105f * prepare - .055f * hop + .106f * settle,
        lift = hop * (if (finish) .072f else .105f), sway = -9f * t.pulse(.33f, .54f, .79f) + 6f * settle,
        mood = when {
            !finish && t < .12f -> Mood.Sleep
            wink > .42f -> if (finish) Mood.Smile else Mood.Wink
            else -> Mood.Awake
        },
        blink = .12f + .88f * wake, shine = t.window(.22f, .43f, .58f, .82f),
        t = t.ease(.22f, .82f),
    )
}

internal fun reactionDuration(mood: Mood) = when (mood) {
    Mood.Dizzy -> 1140
    Mood.Shy -> 980
    Mood.Proud -> 910
    Mood.Curious, Mood.Wink -> 700
    else -> 800
}

internal fun reactionPose(mood: Mood, t: Float): SmallPose {
    if (t <= 0f || t >= 1f) return SmallPose()
    val liftOff = t.pulse(.0f, .115f, .205f)
    val hop = t.arc(.17f, .65f)
    val land = t.pulse(.625f, .696f, .79f) - .32f * t.pulse(.77f, .832f, .96f)
    val lag = t.pulse(.15f, .25f, .43f) - t.pulse(.5f, .68f, .84f) + .26f * t.pulse(.8f, .9f, 1f)
    val glow = t.window(.135f, .33f, .52f, .81f)
    val look = t.pulse(.04f, .34f, .6f) - .52f * t.pulse(.51f, .71f, .99f)
    return when (mood) {
        Mood.Shy -> {
            val tuck = t.window(0f, .24f, .46f, .94f)
            SmallPose(-.38f * tuck, .48f * tuck, -10f * tuck, .14f * tuck, sway = 8f * look,
                t = t.ease(.06f, .97f), shine = t.window(.06f, .32f, .61f, .97f))
        }
        Mood.Dizzy -> {
            val swing = t.window(0f, .16f, .46f, 1f) * sin(TURN * (t * 3.2f - .12f))
            SmallPose(tilt = 18f * swing, squash = .065f * t.arc(0f, 1f), sway = -12f * swing,
                slide = .045f * swing, t = t, shine = glow)
        }
        Mood.Curious -> SmallPose(.8f * look, -.38f * hop, 9f * look, .06f * liftOff + .05f * land,
            hop * .033f, -8f * lag, t = t, shine = glow)
        else -> {
            val high = mood == Mood.Surprise || mood == Mood.Stars
            val turn = when (mood) {
                Mood.Proud -> 360f * t.ease(.165f, .655f)
                Mood.Surprise -> -14f * hop + 5f * land
                Mood.Wink -> -11f * look
                else -> 8f * look
            }
            val height = when {
                high -> .156f
                mood == Mood.Wink -> .066f
                mood == Mood.Proud -> .155f
                else -> .1f
            }
            SmallPose(.28f * look, -.6f * hop, turn,
                .11f * liftOff - .068f * hop + .113f * land,
                height * hop, -10f * lag, t = t.ease(.13f, .82f), shine = glow)
        }
    }
}

internal data class FlightFrame(val at: Offset, val side: Float, val body: SmallPose)

internal fun tabFlightFrame(
    source: Rect, target: Rect, originTab: Int, position: Float, initial: SmallPose,
): FlightFrame {
    val t = (if (originTab == 0) position else 1f - position).coerceIn(0f, 1f)
    return flightFrame(source, target, t, initial, compact = true)
}

// 轨迹、缩放和视线共用一条时钟。弧线高度随实际行程变化，横屏也不会先跃出屏幕。
internal fun flightFrame(
    source: Rect, target: Rect, t: Float, initial: SmallPose = SmallPose(), compact: Boolean = false,
): FlightFrame {
    val delta = target.center - source.center
    val direction = if (delta.x < 0f) -1f else 1f
    // 主页面已经做了缓动，再缓动一次会让小奈在起步和收尾时落后于页面。
    val f = if (compact) t else t.ease(.115f, .8f)
    val air = 4f * f * (1 - f)
    val distance = delta.getDistance()
    val available = (min(source.top, target.top) * .85f).coerceAtLeast(0f)
    // 简报左上角和星期行在手机上只差几 dp。短途朝卡片内侧轻跳一次，
    // 反向切页复用相同曲线，长途仍跟着页面横向位移。
    val span = maxOf(source.width, target.width)
    val near = if (compact) 1f - distance.ease(span * .5f, span * 1.5f) else 0f
    val reach = if (compact) span * .54f else source.width * .56f
    val height = min(available, maxOf(span * .12f * near, min(distance * .28f, reach)))
    val bend = if (compact) span * .15f * near else -direction * min(abs(delta.x) * .12f, source.width * .17f)
    val at = source.center + delta * f + Offset(bend, -height) * air
    val crouch = if (compact) 0f else t.pulse(0f, .093f, .17f)
    val land = if (compact) t.pulse(.84f, .91f, 1f) * .59f else
        t.pulse(.76f, .835f, .906f) - .33f * t.pulse(.885f, .93f, 1f)
    val pose = SmallPose(
        gaze = direction * .82f * air, gazeY = -.5f * air + .35f * land,
        tilt = direction * (9f * air - 5.5f * land),
        squash = .105f * crouch - .055f * air + .127f * land,
        sway = -direction * (13f * air - 8f * land),
        mood = if (t in .265f.. .60f) Mood.Wink else Mood.Awake,
        blink = 1f - .85f * land.coerceAtLeast(0f), shine = air, t = f,
    )
    return FlightFrame(at, mix(source.width, target.width, f), initial.towards(pose, t.ease(0f, .16f)))
}
