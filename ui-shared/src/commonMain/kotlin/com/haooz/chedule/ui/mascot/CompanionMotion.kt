package com.haooz.chedule.ui.mascot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.haooz.chedule.ui.components.PageSwitchState
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random
import kotlin.time.TimeSource

internal class Attention {
    var down by mutableStateOf(false)
    var sequence by mutableIntStateOf(0)
    var paged = -1
    var start = Offset.Zero
    var point by mutableStateOf(Offset.Zero)
}

// 和锚点使用同一个坐标系。只旁听首指，不消费点击、滚动、拖课或翻页事件。
internal fun Modifier.observeCompanionInput(stage: MascotStage) = pointerInput(stage) {
    awaitEachGesture {
        val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val eye = stage.attention ?: return@awaitEachGesture
        eye.start = first.position
        eye.point = first.position
        eye.sequence++
        eye.down = true
        try {
            while (stage.attention === eye) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val finger = event.changes.firstOrNull { it.id == first.id } ?: break
                eye.point = finger.position
                if (!finger.pressed) break
            }
        } finally {
            eye.down = false
        }
    }
}

internal fun followFinger(start: Offset, point: Offset, center: Offset, side: Float, strength: Float): SmallPose {
    val origin = (start - center) / side
    val relative = (point - center) / side
    val x = relative.x.coerceIn(-1f, 1f) * strength
    if (abs(origin.x) <= .5f && abs(origin.y) <= .5f) {
        return SmallPose(x * 1.6f, relative.y.coerceIn(-1f, 1f) * strength, x * 9f,
            .14f * strength, sway = -14f * x, mood = Mood.Curious)
    }
    val slide = ((point.y - start.y) / (side * 2f)).coerceIn(-1f, 1f) * strength
    return SmallPose(x * .82f, relative.y.coerceIn(-1f, 1f) * strength * .75f,
        slide * 4f, slide * .085f, -slide * .065f, -slide * 11f)
}

private class PlayHistory(var page: Int) {
    var lastLanding = TimeSource.Monotonic.markNow()
    var streak = 0
}

// 等待期间不订阅帧时钟，离开或接到新手势立即停止。
private class PlayClock {
    private var last: LittlePlay? = null
    private val time = Animatable(0f)
    private var play by mutableStateOf<LittlePlay?>(null)

    fun sample(dir: Float = 1f) = play?.frame(time.value, dir)

    suspend fun perform(act: LittlePlay) {
        time.snapTo(0f)
        play = act
        try {
            time.animateTo(1f, tween(act.ms, easing = LinearEasing))
        } finally {
            play = null
        }
    }

    suspend fun idle(mood: Mood, firstDelay: Long) {
        if (mood == Mood.Serious) return
        delay(firstDelay)
        while (true) {
            val act = idleChoices(mood, last).randomOrNull() ?: return
            last = act
            perform(act)
            delay(Random.nextLong(22000, 39000))
        }
    }
}

@Composable
internal fun rememberCompanionMotion(
    stage: MascotStage, pager: PageSwitchState, home: Int, center: Offset, hitSize: Float,
    mood: Mood, memory: FaceMemory, enabled: Boolean, quiet: Boolean, scrolling: Boolean,
): () -> SmallPose? {
    val eye = remember(enabled, pager) { Attention() }
    DisposableEffect(stage, eye) {
        if (enabled) stage.attention = eye
        onDispose { if (stage.attention === eye) stage.attention = null }
    }
    val attention = remember(eye) { Animatable(0f) }
    val beforePress = remember(eye, eye.sequence) { memory.last }
    LaunchedEffect(eye, eye.down, eye.sequence, pager.isAnimating) {
        if (pager.isAnimating) {
            eye.paged = eye.sequence
            attention.snapTo(0f)
            return@LaunchedEffect
        }
        if (eye.sequence == 0 || eye.sequence == eye.paged) return@LaunchedEffect
        if (eye.down) attention.animateTo(1f, tween(92))
        else {
            // 很短的点按可能在同一帧按下、抬起。
            if (attention.value < .55f) attention.animateTo(.55f, tween(65))
            attention.animateTo(0f, tween(340))
        }
    }

    val history = remember(pager) { PlayHistory(pager.settledPage) }
    val clock = remember { PlayClock() }
    var dir by remember { mutableFloatStateOf(1f) }
    val page = pager.settledPage
    val paging = pager.isAnimating
    val busy = eye.down || scrolling || paging
    LaunchedEffect(history, page, busy, eye.sequence, enabled, quiet, mood) {
        if (!enabled || !quiet) {
            history.page = page
            history.streak = 0
            return@LaunchedEffect
        }
        if (busy) return@LaunchedEffect
        if (history.page != page) {
            // 等相邻借位页替换为真实页，跨周跳转只庆祝一次。
            delay(36)
            dir = if (page > history.page) 1f else -1f
            history.page = page
            history.streak = if (history.lastLanding.elapsedNow().inWholeMilliseconds < 1100)
                history.streak + 1 else 1
            history.lastLanding = TimeSource.Monotonic.markNow()
            clock.perform(landing(page == home, history.streak))
        }
        clock.idle(mood, Random.nextLong(9000, 15000))
    }
    // 连续坐标、页偏移和动画时钟只在 Canvas 绘制时读取。
    return {
        when {
            !enabled -> null
            paging && quiet -> pageLean(pager.visual - pager.settledPage)
            eye.sequence > 0 && (eye.down || (quiet && attention.value > 0f)) -> {
                val a = attention.value
                val follow = followFinger(eye.start, eye.point, center, hitSize, a)
                if (eye.down) beforePress.towards(follow, a.ease(0f, .881f)) else follow
            }
            quiet && !busy -> clock.sample(dir)
            else -> null
        }
    }
}
