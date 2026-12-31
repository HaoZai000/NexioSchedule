package com.haooz.chedule.ui.mascot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlin.math.*

private val CornerToy.finishMillis get() = when (this) {
    CornerToy.Star, CornerToy.Garden, CornerToy.Pond -> 1650L
    CornerToy.Snack, CornerToy.Echo -> 1140L
    else -> 580L
}

@Composable
private fun RoundTiming(round: CornerRound, motion: Boolean, dismiss: () -> Unit): State<Float> {
    val close by rememberUpdatedState(dismiss)
    val toy = round.toy
    val visibility = remember(round, motion) { Animatable(if (motion) 0f else 1f) }
    var leaving by remember(visibility) { mutableStateOf(false) }
    LaunchedEffect(visibility) {
        if (motion) visibility.animateTo(1f, tween(439, easing = LinearEasing))
    }
    LaunchedEffect(round, motion) {
        when (toy) {
            CornerToy.Star -> {
                delay(1820)
                round.hideStar()
            }
            CornerToy.Pond -> {
                // 有咬钩的时机，没有抢点的时限。读完提示再提竿也能钓到。
                if (motion) delay(round.nibbleDelay)
                round.invite()
            }
            CornerToy.Echo -> {
                round.showOrder = !motion
                if (!round.ready && motion) {
                    delay(540)
                    for (i in round.order) {
                        round.signal(i)
                        delay(530)
                        round.signal(-1)
                        delay(135)
                    }
                }
                round.invite()
            }
            else -> Unit
        }
    }
    LaunchedEffect(visibility, round.attempts, round.ready, round.covered, round.holding) {
        // 恰在收起时接到一次操作，未完成的这一局仍能接着玩。
        if (leaving) {
            visibility.animateTo(1f, tween(130))
            leaving = false
        }
        if (round.holding && !round.finished) return@LaunchedEffect
        delay(if (round.finished) toy.finishMillis else 16000L)
        if (motion) {
            leaving = true
            visibility.animateTo(0f, tween(179, easing = LinearEasing))
        }
        close()
    }
    LaunchedEffect(round, round.attempts, round.light, round.ready, round.covered, motion) {
        if (!motion) round.beat.snapTo(1f) else {
            val duration = when {
                round.missed -> 430
                round.finished -> (toy.finishMillis - 120).toInt()
                toy == CornerToy.Echo -> 492
                else -> 625
            }
            round.beat.snapTo(0f)
            round.beat.animateTo(1f, tween(duration, easing = LinearEasing))
        }
    }
    return visibility.asState()
}

@Composable
internal fun CornerToys(
    round: CornerRound, anchor: Offset, motion: Boolean,
    onHit: (finished: Boolean) -> Unit, dismiss: () -> Unit,
) {
    val visibility = RoundTiming(round, motion, dismiss)
    val toy = round.toy
    val shots = round.hits
    val commit by rememberUpdatedState(onHit)
    fun hit(index: Int) {
        if (round.hit(index)) commit(round.finished)
    }
    val breath = round.breath
    LaunchedEffect(round, motion, round.finished) {
        // 仅在道具可见时推进一条共用时间轴，帧值只在绘制中读取。
        if (motion && !round.finished) while (true) {
            breath.snapTo(0f)
            breath.animateTo(1f, tween(2590, easing = LinearEasing))
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val density = LocalDensity.current.density
        val radius = 24f * density
        val cell = min(54f * density, ((width - anchor.x - 31f * density) / toy.slots).coerceAtLeast(1f))
        val x0 = anchor.x + 26f * density + cell * .5f
        fun point(i: Int) = Offset(x0 + i * cell, anchor.y)
        val flip = remember(round) { Animatable(0f) }
        LaunchedEffect(round.covered, round.finished, motion) {
            if (toy != CornerToy.Star) return@LaunchedEffect
            val to = if (round.covered && !round.finished) 1f else 0f
            if (motion) flip.animateTo(to, tween(263)) else flip.snapTo(to)
        }
        val travel = remember(round, shots) { Animatable(if (motion) 0f else 1f) }
        LaunchedEffect(travel, motion) {
            if (motion && toy == CornerToy.Ball) travel.animateTo(1f, tween(498, easing = LinearEasing))
        }
        repeat(toy.slots) { i ->
            if (toy == CornerToy.Ball && i != round.ballSlot || toy == CornerToy.Pond && i != 1) return@repeat
            key(round, i) {
                val target = when (toy) {
                    CornerToy.Garden -> point(round.flowerPot)
                    CornerToy.Snack -> anchor
                    else -> null
                }
                val source = point(i)
                val enabled = round.available(i)
                val used = when (toy) {
                    CornerToy.Garden, CornerToy.Bubbles -> round.spent(i)
                    CornerToy.Snack -> round.finished && round.choice == i
                    else -> false
                }
                val effect = remember(used, motion) { Animatable(if (used && motion) 0f else 1f) }
                LaunchedEffect(effect) {
                    if (used && motion) effect.animateTo(1f, tween(452, easing = LinearEasing))
                }
                val label = round.label(i)
                val touch = rememberPetTouch(motion)
                var drop by remember { mutableStateOf(Offset.Zero) }
                val draggable = target != null || toy == CornerToy.Bubbles
                val input = if (!draggable || !(enabled || touch.dragging)) Modifier else
                    Modifier.pointerInput(round, source, target) {
                        val tolerance = 37.dp.toPx()
                        fun near() = target != null && (source + touch.drag - target).getDistance() <= tolerance
                        try {
                            detectDragGestures(
                                onDragStart = {
                                    touch.begin()
                                    round.holding = true
                                    if (toy == CornerToy.Bubbles) hit(i)
                                },
                                onDragCancel = {
                                    round.holding = false
                                    round.approaching = false
                                    touch.end()
                                },
                                onDragEnd = {
                                    if (near()) {
                                        drop = touch.drag
                                        hit(i)
                                    }
                                    round.holding = false
                                    round.approaching = false
                                    touch.end()
                                },
                            ) { change, delta ->
                                change.consume()
                                val previous = touch.drag
                                touch.drag = previous + delta
                                if (toy == CornerToy.Bubbles) {
                                    // 取整条手指轨迹，快速一划即便相邻两帧跨过了泡泡也不会漏掉。
                                    for (j in 0 until toy.slots) {
                                        if (sweptOver(previous, touch.drag, Offset((j - i) * cell, 0f), radius)) hit(j)
                                    }
                                } else round.approaching = near()
                            }
                        } finally {
                            if (touch.dragging) {
                                round.holding = false
                                round.approaching = false
                            }
                            touch.end()
                        }
                    }
                val answer = when {
                    enabled -> Modifier.clickable(interactionSource = null, indication = null) { hit(i) }
                    // 翻牌或亮灯时挡住道具下的课程点击。已消失的道具立即归还触控区域。
                    !round.finished && (toy == CornerToy.Star || toy == CornerToy.Echo) ->
                        Modifier.pointerInput(round) { detectTapGestures(onTap = {}) }
                    else -> Modifier
                }
                Canvas(Modifier.offset {
                    val to = if (toy != CornerToy.Ball || round.finished) source else {
                        val from = when (shots) {
                            0 -> anchor
                            1 -> point(2 - i)
                            else -> point(if (round.first) 0 else 2)
                        }
                        lerp(from, source, travel.value) - Offset(0f, travel.value.arc(0f, 1f) * 26.dp.toPx())
                    }
                    IntOffset((to.x - radius).coerceIn(0f, (width - 2 * radius).coerceAtLeast(0f)).roundToInt(),
                        (to.y - radius).coerceIn(0f, (height - 2 * radius).coerceAtLeast(0f)).roundToInt())
                }.size(48.dp).zIndex(if (touch.dragging || used && target != null) 1f else 0f)
                    .then(if (used) Modifier else Modifier.semantics {
                        contentDescription = label
                        if (toy == CornerToy.Echo && round.ready) stateDescription = round.instruction
                    }).then(input).then(answer)) {
                    val u = effect.value
                    val shift = when {
                        target == null -> Offset.Zero
                        !used -> touch.shift
                        else -> {
                            val to = target - source
                            val arc = min(18.dp.toPx(), (to - drop).getDistance() * .21f)
                            lerp(drop, to, u.ease(0f, .78f)) - Offset(0f, arc * u.arc(0f, .78f))
                        }
                    }
                    val delay = if (toy == CornerToy.Ball) 0f else .096f * i
                    val opening = visibility.value.section(delay, 1f)
                    val amount = opening.ease(0f, .74f) + .064f * opening.pulse(.41f, .71f, 1f)
                    if (amount > 0f) translate(shift.x, shift.y) {
                        scale(amount, center) {
                            drawCornerToy(round, i, used, u, if (motion) breath.value else 0f,
                                travel.value, flip.value, touch.dragging, motion)
                        }
                    }
                }
            }
        }
    }
}

internal fun sweptOver(from: Offset, to: Offset, at: Offset, radius: Float): Boolean {
    val vector = to - from
    val relative = at - from
    val part = (relative.x * vector.x + relative.y * vector.y) / vector.getDistanceSquared().coerceAtLeast(.001f)
    return (lerp(from, to, part.coerceIn(0f, 1f)) - at).getDistanceSquared() <= radius * radius
}
