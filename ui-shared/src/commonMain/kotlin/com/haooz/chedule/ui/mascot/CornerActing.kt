package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import kotlin.math.sin

private object Cards {
    val back = Trinket.box(158f, 183f, 39f)
    val border = Trinket.box(125f, 151f, 32f)
}

private fun DrawScope.drawStarCard(hasStar: Boolean, chosen: Boolean, flip: Float) {
    ornament(center, size.minDimension * .44f) {
        scale(kotlin.math.abs(1f - flip * 2f).coerceAtLeast(.034f), 1f, Offset.Zero) {
            if (chosen && !hasStar) drawPath(Cards.back, Color(0xff8197bf))
            else drawPath(Cards.back, Trinket.feltBlue)
            drawPath(Cards.border, if (chosen) honey else Color(0x9dbadeff), style = Stroke(6f))
            if (flip < .5f && hasStar) {
                ornament(Offset.Zero, 60f) { drawPath(Trinket.star, honey) }
            } else if (flip >= .5f) {
                sparkle(Offset.Zero, 39f, Color(0xff9fc1ff))
            } else {
                drawCircle(Color(0xff85a6df), 16f, Offset.Zero)
            }
        }
    }
}

internal fun DrawScope.drawCornerToy(
    round: CornerRound, index: Int, used: Boolean, effect: Float, phase: Float, travel: Float,
    flip: Float, dragging: Boolean, motion: Boolean,
) {
    val i = index
    val t = round.beat.value
    val wave = if (motion) sin(TURN * phase + 1.87f * i) else 0f
    val jiggle = if (round.missed && round.choice == i) sin(t * TURN * 2f) * (1f - t) else 0f
    val bob = if (dragging || used || round.toy == CornerToy.Ball) 0f else wave * 1.75f
    translate((jiggle * 4).dp.toPx(), bob.dp.toPx()) {
        when (round.toy) {
            CornerToy.Star -> {
                drawStarCard(i == round.star, i == round.choice, flip)
                if (round.finished && i == round.star) {
                    sparkle(center + Offset(13.dp.toPx(), -14.dp.toPx()), 8.dp.toPx() * t.arc(.16f, .93f), honey)
                }
            }
            CornerToy.Ball -> {
                val amount = if (round.finished) 1f - travel else if (round.hits == 0) travel.ease(0f, .31f) else 1f
                if (amount > 0f) ornament(center, 16.dp.toPx() * amount) {
                    rotate(220f * travel, Offset.Zero) {
                        drawCircle(Trinket.amber, 98f, Offset.Zero)
                        drawCircle(Color.White, 27f, Offset(-38f, -31f))
                        drawArc(Trinket.red, 22f, 127f, false, Offset(-75f, -63f),
                            Size(150f, 123f), style = Trinket.hands)
                    }
                }
                if (round.finished) sparkle(center, 23.dp.toPx() * travel.arc(0f, 1f), honey)
            }
            CornerToy.Bubbles -> {
                val unit = (if (i % 2 == 0) 94.dp else 113.dp).toPx()
                translate(center.x, center.y) {
                    scale(unit, unit, Offset.Zero) { drawBubble(Offset.Zero, if (used) .72f + effect * .26f else .58f) }
                }
            }
            CornerToy.Snack -> {
                val scale = when {
                    used -> 1f - effect.ease(.42f, .84f)
                    round.finished -> 1f - t.ease(.16f, .45f)
                    dragging -> 1.1f
                    else -> 1f
                }
                drawSnack(round.order[i], scale, 4f * wave + 19f * jiggle, dragging)
                if (used) {
                    val kiss = t.section(.28f, .89f)
                    val at = center + Offset((29 + 6 * kiss).dp.toPx(), (-20 * kiss).dp.toPx())
                    ornament(at, 9.dp.toPx() * kiss.arc(0f, 1f)) { drawPath(Trinket.heart, Trinket.berry) }
                }
            }
            CornerToy.Garden -> if (i == round.flowerPot) drawPot(round, wave) else drawDew(effect, used, dragging)
            CornerToy.Echo -> drawLamp(round, i, wave)
            CornerToy.Pond -> drawPond(round, phase, motion)
        }
    }
}

// 小奈与道具共用同一段动作进度，亮灯、抛接和吃到点心的时机落在同一帧。
internal fun CornerRound.actorPose(): SmallPose {
    val t = beat.value
    val jump = t.pulse(.04f, .38f, .83f)
    val nod = t.pulse(0f, .17f, .43f)
    val target = when (toy) {
        CornerToy.Echo -> if (light >= 0) light else choice
        CornerToy.Ball -> ballSlot
        CornerToy.Garden -> flowerPot
        else -> choice
    }
    val gaze = if (target < 0) .77f else .62f + target * .118f
    if (approaching) return SmallPose(gaze = .96f, tilt = 8f, slide = .065f, mood = Mood.Surprise)
    if (missed) return SmallPose(gaze = gaze, tilt = 5f + 8f * (1f - t) * sin(TURN * t), mood = Mood.Curious)
    if (finished) {
        if (toy == CornerToy.Snack) {
            val chew = t.pulse(.24f, .36f, .52f) + .68f * t.pulse(.51f, .61f, .75f)
            return SmallPose(gaze = .7f * (1f - t), slide = .064f * jump, squash = .115f * chew,
                tilt = 6f * jump - 5f * chew, lift = .071f * t.arc(.56f, .92f),
                mood = if (t < .32f) Mood.Surprise else if (t < .74f) Mood.Smile else Mood.Shy)
        }
        if (toy == CornerToy.Pond) {
            val splash = t.pulse(.69f, .78f, .92f)
            return SmallPose(gaze = .96f, gazeY = .28f - 1.14f * t.arc(.04f, .78f),
                tilt = 6f * jump - 9f * splash, lift = .09f * jump, squash = .075f * splash,
                mood = if (splash > .5f) Mood.Wink else if (t > .78f) Mood.Smile else Mood.Surprise)
        }
        if (!correct) return SmallPose(gaze = .81f, tilt = -7f * jump, mood = Mood.Wink)
        return SmallPose(gaze = gaze * (1 - t), lift = .138f * jump, tilt = -9f * jump,
            squash = .073f * nod + .05f * t.pulse(.69f, .82f, 1f), mood = Mood.Stars)
    }
    val following = when (toy) {
        CornerToy.Pond -> SmallPose(gaze = .92f, gazeY = .44f, tilt = if (ready) 8f else 3f,
            lift = if (ready) .08f * jump else 0f, mood = if (ready) Mood.Surprise else Mood.Serious)
        CornerToy.Ball -> SmallPose(gaze = gaze, gazeY = -.88f * jump, lift = .078f * jump,
            squash = .062f * nod, tilt = 6f * jump, mood = Mood.Curious)
        CornerToy.Echo -> SmallPose(gaze = gaze, tilt = 4f + 7f * nod, lift = .061f * jump,
            mood = if (ready && hits > 0 && jump > .5f) Mood.Wink else Mood.Curious)
        else -> SmallPose(gaze = gaze, tilt = 4f + 4f * nod, lift = .055f * jump,
            mood = if (hits > 0 && jump > .5f) Mood.Smile else Mood.Curious)
    }
    val phase = breath.value
    val idle = t.ease(.78f, 1f)
    return following.copy(
        blink = 1f - idle * .91f * phase.pulse(.67f, .698f, .745f),
        tilt = following.tilt + idle * 1.25f * sin(phase * TURN),
        lift = following.lift + idle * .023f * phase.arc(0f, 1f),
    )
}
