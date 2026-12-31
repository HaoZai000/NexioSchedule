package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import kotlin.math.*

internal data class ShowStart(
    val outfit: Outfit,
    val face: SmallPose = SmallPose(),
    val warp: DragWarp = DragWarp(),
    val resting: Mood = Mood.Awake,
)

internal data class ShowFrame(
    val stage: Offset, val at: Offset, val side: Float, val progress: Float,
    val enter: Float, val fade: Float, val pose: Pose, val launch: Float,
)

internal fun entrance(clock: Float) = clock.ease(0f, .14f) * (1 - clock.ease(.86f, 1f))

// 绘制、脚下阴影和击掌命中都从同一帧求值，拖起时沿用内层图标被拉到的位置。
internal fun showFrame(
    scene: Outfit, clock: Float, center: Offset, h: Float, origin: Offset?, side: Float, warp: DragWarp,
): ShowFrame {
    val stage = if (origin == null) center else Offset(center.x, max(h * .522f, center.y * .68f))
    val t = clock.section(.14f, .86f)
    val pose = scene.pose(t)
    val enter = entrance(clock)
    val launch = 1f - clock.ease(0f, .14f)
    val start = origin ?: center
    val focus = stage + pose.at * h
    val lift = h * (if (origin == null) .146f else .344f) * enter * (1f - enter)
    val at = start + (focus - start) * enter - Offset(0f, lift) + warp.offset * launch
    return ShowFrame(stage, at, mix(side, h * ACTOR, enter), t, enter, t.window(0f, .082f, .904f, 1f), pose, launch)
}

private fun DrawScope.landingShadow(at: Offset, spread: Float, strength: Float) {
    if (strength <= 0f || spread <= 0f) return
    val v = Offset(spread, spread * .119f)
    drawOval(ink, at - v, Size(v.x * 2, v.y * 2), alpha = .069f * strength)
    drawOval(ink, at - v * .81f, Size(v.x * 1.62f, v.y * 1.62f), alpha = .08f * strength)
}

private fun ShowFrame.bodyPose(clock: Float, start: ShowStart, highFive: Float): SmallPose {
    val t = progress
    val sparkle = t * 2f % 1f
    val tap = highFive.pulse(0f, .19f, .41f)
    val pose = SmallPose(
        gaze = pose.gaze, gazeY = pose.gazeY,
        tilt = pose.angle - pose.gaze * 5.5f,
        squash = pose.squash + .129f * tap,
        sway = pose.sway + pose.gaze * 4.5f,
        mood = if (highFive < .668f) Mood.Smile else pose.mood,
        blink = 1f - .88f * t.pulse(.811f, .835f, .869f),
        t = sparkle, shine = sparkle.pulse(0f, .5f, 1f),
    )
    if (enter >= 1f) return pose
    val incoming = clock < .14f
    val still = if (incoming) start.face else SmallPose(mood = start.resting)
    val weight = enter * (1f - enter) * 4
    val directed = still.towards(pose, enter)
    val arrival = if (incoming) -.052f * weight else .087f * clock.pulse(.928f, .962f, 1f)
    return directed.copy(
        squash = directed.squash + arrival,
        tilt = directed.tilt + (if (incoming) 8f else -7f) * weight * (if (this.pose.x > 0f) 1f else -1f),
        shine = weight * .731f, t = if (incoming) enter else 1f - enter,
    )
}

internal fun DrawScope.performance(
    scene: Outfit, clock: Float, origin: Offset?, side: Float, year: Int?,
    highFive: Float = -1f, start: ShowStart = ShowStart(scene),
) {
    val h = minOf(size.height * .927f, size.width * .55f, 204.dp.toPx())
    if (h <= 0f || side <= 0f) return
    val frame = showFrame(scene, clock, center, h, origin, side, start.warp)
    val (stage, at, actorSide, t, enter, fade, pose, launch) = frame
    val spark = if (highFive < 0f || highFive >= 1f) 1f else clock.section(highFive, min(highFive + .16f, 1f))
    if (fade > 0f) {
        when (scene) {
            Outfit.Party -> fireworks(t, stage, h, year != null)
            Outfit.Midnight -> fireworks(t, stage, h, confetti = false, midnight = true)
            Outfit.Wizard -> seasonShow(scene, t, stage + pose.prop * h)
            else -> seasonShow(scene, t, at)
        }
    }
    val ground = if (scene == Outfit.Party) .221f else .349f
    val gap = (ground - pose.y - .16f).coerceIn(0f, .47f)
    val landing = Offset(at.x, mix(center.y + .397f * side, stage.y + h * ground, enter))
    val shadow = if (origin == null) 1f else enter * enter
    landingShadow(landing, mix(side * .354f, h * (.178f - .168f * gap), enter), shadow * (1f - gap))

    if (fade > 0f) translate(stage.x, stage.y) {
        scale(h, h, Offset.Zero) { drawScenery(scene, t, pose, fade) }
    }
    val outfit = when {
        scene == Outfit.Graduate && t in .26f.. .84f -> Outfit.Plain
        enter < .5f -> start.outfit
        else -> scene
    }
    val wear = if (start.outfit != scene) abs(enter - .5f).ease(0f, .36f) else 1f
    val body = frame.bodyPose(clock, start, spark)
    // 登场用原姿态起跳，收尾换回用户选的装扮。灯笼脱手后随回程再戴回去。
    val lantern = if (scene != Outfit.Lantern || clock <= .14f) 1f else clock.ease(.888f, .979f)
    withTransform({
        rotate(start.warp.tilt * launch, at)
        val stretch = start.warp.squash * launch
        scale(1 + stretch * .65f, 1 - stretch, at)
    }) {
        drawPet(at, actorSide, body, outfit, wear, lantern)
    }
    if (fade > 0f) translate(stage.x, stage.y) {
        scale(h, h, Offset.Zero) { drawHandProps(scene, t, pose, fade) }
    }
    if (spark > 0f && spark < 1f) translate(at.x, at.y) {
        scale(h, h, Offset.Zero) { glitter(Offset.Zero, spark, peach) }
    }
}
