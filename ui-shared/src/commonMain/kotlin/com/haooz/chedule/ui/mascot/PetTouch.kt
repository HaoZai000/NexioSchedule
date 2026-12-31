package com.haooz.chedule.ui.mascot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.tanh

internal enum class PetGesture { Stroke, Toss, Pull, Play }

internal fun releaseGesture(dp: Offset): PetGesture = when {
    dp.x >= 62f && dp.x > abs(dp.y) * 1.4f -> PetGesture.Play
    abs(dp.y) < 28 || abs(dp.y) <= abs(dp.x) -> PetGesture.Stroke
    dp.y < 0 -> PetGesture.Toss
    else -> PetGesture.Pull
}

@Stable
internal class PetTouch {
    var dragging by mutableStateOf(false)
        private set
    var drag by mutableStateOf(Offset.Zero)
    var releases by mutableIntStateOf(0)
        private set
    private val springBack = Animatable(Offset.Zero, Offset.VectorConverter)
    private var returning by mutableStateOf(false)

    // 松手和弹簧协程启动可能分属两帧。弹簧接住位置之前仍然画最后一个手势采样。
    val shift get() = if (returning) springBack.value else drag

    fun begin() {
        drag = shift
        returning = false
        dragging = true
    }

    fun end() {
        if (!dragging) return
        dragging = false
        // 极快的划动可在同一帧开始和结束，单独观察 dragging 会漏掉这次松手。
        releases++
    }

    suspend fun settle(motion: Boolean) {
        if (dragging) return
        if (motion && drag != Offset.Zero) {
            springBack.snapTo(drag)
            returning = true
            springBack.animateTo(Offset.Zero, spring(dampingRatio = .59f, stiffness = 278f))
        }
        drag = Offset.Zero
        returning = false
    }
}

@Composable
internal fun rememberPetTouch(motion: Boolean = true): PetTouch {
    val touch = remember { PetTouch() }
    LaunchedEffect(touch.dragging, touch.releases, motion) { touch.settle(motion) }
    return touch
}

// 手势只从小奈的命中区开始。位移作用在内层图形上，触摸坐标始终保持在原点。
@Composable
internal fun Modifier.petDrag(touch: PetTouch, active: Boolean, onStart: () -> Unit, onEnd: (PetGesture) -> Unit): Modifier {
    val start by rememberUpdatedState(onStart)
    val end by rememberUpdatedState(onEnd)
    return pointerInput(active) {
        if (!active) return@pointerInput
        try {
            detectDragGestures(
                onDragStart = {
                    touch.begin()
                    start()
                },
                onDragEnd = {
                    val gesture = releaseGesture(touch.drag / density)
                    touch.end()
                    end(gesture)
                },
                onDragCancel = { touch.end() },
            ) { change, delta ->
                change.consume()
                val limit = 120.dp.toPx()
                val next = touch.drag + delta
                touch.drag = Offset(next.x.coerceIn(-limit, limit), next.y.coerceIn(-limit, limit))
            }
        } finally {
            touch.end()
        }
    }
}

internal data class DragWarp(val offset: Offset = Offset.Zero, val tilt: Float = 0f, val squash: Float = 0f)

internal fun dragWarp(delta: Offset, center: Offset, width: Float, side: Float, reach: Float): DragWarp {
    val x = tanh(delta.x / reach)
    val y = tanh(delta.y / reach)
    val margin = side * .4f
    val dx = (x * reach * .65f).coerceIn(minOf(0f, margin - center.x), maxOf(0f, width - center.x - margin))
    return DragWarp(Offset(dx, y * reach * .55f), x * 15f, y * .19f)
}

internal fun Modifier.petStretch(touch: PetTouch, motion: Boolean, center: Offset, width: Float): Modifier =
    graphicsLayer {
        val warp = if (motion) dragWarp(touch.shift, center, width, size.width, 72.dp.toPx()) else DragWarp()
        translationX = warp.offset.x
        translationY = warp.offset.y
        rotationZ = warp.tilt
        scaleX = 1 + warp.squash * .65f
        scaleY = 1 - warp.squash
    }
