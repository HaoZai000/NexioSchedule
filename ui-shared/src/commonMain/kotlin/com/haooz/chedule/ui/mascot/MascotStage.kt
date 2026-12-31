package com.haooz.chedule.ui.mascot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.i18n.MascotStr
import com.haooz.chedule.data.util.nowLocalDateTime
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime

internal object MascotPrefs {
    val store get() = AppStorage.store("nexi_companion")
    var enabled by mutableStateOf(store.getBoolean("enabled", true))
        private set

    fun enable(value: Boolean) {
        enabled = value
        store.edit { putBoolean("enabled", value) }
    }
}

// 只保留陪伴总开关。是否播放动效跟随系统，不再读取旧版本的分项开关。
@Composable
internal fun mascotMotionEnabled() =
    rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor != 0f

@Composable
internal fun rememberMascotTime(active: Boolean): LocalDateTime {
    val localTime = LocalMascot.current?.localTime ?: ::nowLocalDateTime
    // 回到前台的第一帧就用新日期，避免先按昨天的节日触发再切换。
    var now by remember(active, localTime) { mutableStateOf(localTime()) }
    LaunchedEffect(active, localTime) {
        if (!active) return@LaunchedEffect
        while (true) {
            now = localTime()
            delay(nextMascotTickMillis(now))
        }
    }
    return now
}

internal val LocalMascot = staticCompositionLocalOf<MascotStage?> { null }
internal val LocalTodayActive = compositionLocalOf { false }

// 以各自的全屏页面为参照，剔除外层翻页的平移，以及平板转场中的缩放。
// 卡片在页内的滚动、避让和布局变化仍然反映到锚点上。
internal class MascotPage {
    var coordinates: LayoutCoordinates? = null
    val frame = Modifier.fillMaxSize().onPlaced { coordinates = it }
}

internal val LocalMascotPage = staticCompositionLocalOf<MascotPage?> { null }

internal class MascotStage(val localTime: () -> LocalDateTime = ::nowLocalDateTime) {
    val talk = CompanionTalk()
    val games = CornerGames()
    var attention: Attention? = null
    var home: LayoutCoordinates? = null
    val departure = FaceMemory()
    var start = Rect.Zero
    var origin = Offset.Zero
    var flying by mutableStateOf(false)
    var arrived by mutableStateOf(false)
    var lastTab = -1
    var greeted = false
    var announced: String? = null
    var onboarding by mutableStateOf(false)
    val anchors = mutableStateMapOf<Int, Rect>()
    val owners = mutableMapOf<Int, Any>()

    fun takeOff(motion: Boolean = true) {
        if (MascotPrefs.enabled && motion && start.width > 0f) flying = true
        else arrived = true
    }
}

// 目标在主页内部测量，排除首启预加载时外层 1.36 倍的缩放。
@Composable
internal fun MascotAnchor(tab: Int, modifier: Modifier, active: Boolean = true) {
    val stage = LocalMascot.current
    if (stage == null || !active || !MascotPrefs.enabled) {
        Spacer(modifier)
        return
    }
    val owner = remember { Any() }
    val page = LocalMascotPage.current
    DisposableEffect(stage, tab) {
        onDispose {
            if (stage.owners[tab] === owner) {
                stage.owners.remove(tab)
                stage.anchors.remove(tab)
            }
        }
    }
    Spacer(modifier.onGloballyPositioned { child ->
        val parent = page?.coordinates ?: stage.home ?: return@onGloballyPositioned
        if (parent.isAttached && child.isAttached) {
            val center = parent.localPositionOf(child, Offset(child.size.width / 2f, child.size.height / 2f))
            val side = minOf(child.size.width, child.size.height).toFloat()
            stage.owners[tab] = owner
            stage.anchors[tab] = Rect(center, side / 2f)
        }
    })
}

@Composable
internal fun BoxWithConstraintsScope.HeroPet(active: Boolean, finish: Boolean, alpha: () -> Float) {
    val stage = LocalMascot.current
    if (!MascotPrefs.enabled || maxHeight < 310.dp || (finish && stage?.flying == true)) return
    val side = minOf(maxHeight * .16f, maxWidth * .29f, 124.dp)
    val awake = active && LocalWindowInfo.current.isWindowFocused
    val motion = awake && mascotMotionEnabled()
    val memory = remember(stage, finish) { if (finish && stage != null) stage.departure else FaceMemory() }
    val intro = remember { Animatable(0f) }
    var taps by remember { mutableIntStateOf(0) }
    var mood by remember { mutableStateOf(Mood.Awake) }
    LaunchedEffect(awake, motion, taps) {
        if (!awake) return@LaunchedEffect
        if (motion && taps == 0 && intro.value < 1f) {
            intro.animateTo(1f, tween(if (finish) 1080 else 1440, easing = LinearEasing))
        } else if (taps > 0) {
            delay(960)
            mood = Mood.Awake
        }
    }
    MascotFace(
        Modifier.align(Alignment.TopCenter)
            .offset(y = (maxHeight * .41f - side - 48.dp).coerceAtLeast(8.dp))
            .size(side)
            .then(if (finish && stage != null) Modifier.onGloballyPositioned {
                stage.start = it.boundsInRoot()
            } else Modifier)
            .graphicsLayer { this.alpha = alpha() }
            .clickable(interactionSource = null, indication = null, enabled = active, onClickLabel = MascotStr.pet()) {
                taps++
                mood = when (taps % 4) {
                    1 -> Mood.Smile
                    2 -> Mood.Shy
                    3 -> Mood.Stars
                    else -> Mood.Wink
                }
            },
        mood = mood, motion = motion, reaction = taps, memory = memory,
        smallMotion = { if (taps == 0 && intro.value < 1f) welcomePose(intro.value, finish) else null },
    )
}

@Composable
internal fun MascotFlight(stage: MascotStage, tab: Int) {
    if (!stage.flying) return
    val source = remember { stage.start.translate(-stage.origin) }
    val initial = remember { stage.departure.last }
    val progress = remember { Animatable(0f) }
    val outfit = remember(stage) { seasonalOutfit(stage.localTime().date) }
    var target by remember { mutableStateOf(stage.anchors[tab]) }
    LaunchedEffect(Unit) {
        // 预加载页可能还在切换到用户选择的首页，等有效锚点再起跳。
        var remaining = 12
        while (target == null && remaining-- > 0) {
            withFrameNanos { }
            target = stage.anchors[tab]
        }
        if (target != null) progress.animateTo(1f, tween(794, easing = LinearEasing))
        else progress.animateTo(1f, tween(220))
        stage.flying = false
        stage.arrived = true
    }
    Canvas(Modifier.fillMaxSize().graphicsLayer {
        if (target == null) alpha = 1f - progress.value
    }) {
        val end = target ?: source
        val t = progress.value
        val frame = flightFrame(source, end, t, initial)
        val light = t.window(.16f, .36f, .61f, .88f)
        if (light > 0f) {
            ribbon(t, .185f, source.width * .055f * light, Color(0x8a98d6ff)) {
                flightFrame(source, end, it).at
            }
            repeat(5) { i ->
                val u = t - i * .038f
                val p = flightFrame(source, end, u)
                val drift = Offset(if (i % 2 == 0) -.17f else .14f, .045f * i)
                sparkle(p.at + drift * p.side, p.side * light * (.072f - i * .008f),
                    if (i % 2 == 0) honey else Color.White)
            }
        }
        drawPet(frame.at, frame.side, frame.body, outfit, wear = t.ease(.47f, .79f))
    }
}
