package com.haooz.chedule.ui.mascot

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import com.haooz.chedule.ui.activities.today.TodayBriefingCard
import com.haooz.chedule.ui.components.PageSwitchState
import com.haooz.nexioui.theme.NexioTheme
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.*

class MascotRenderTest {
    @Test fun cornerPerchLeavesTheWholeBriefingUnchangedWhenToggled() {
        if (!AppStorage.isReady) AppStorage.init { InMemoryKeyValueStore() }
        val original = MascotPrefs.enabled
        try {
            for ((width, fontScale) in listOf(360 to 1f, 294 to 1.48f, 640 to 1f)) {
                val stage = MascotStage()
                val scene = ImageComposeScene(width, 650, density = Density(1f, fontScale)) {
                    NexioTheme(isDark = false) {
                        CompositionLocalProvider(LocalMascot provides stage, LocalTodayActive provides true) {
                            Box(Modifier.fillMaxSize().onPlaced { stage.home = it }
                                .padding(start = 16.dp, top = 108.dp, end = 16.dp)) {
                                TodayBriefingCard(LocalDate(2026, 12, 31), surfaceOpacity = 1f)
                            }
                        }
                    }
                }
                try {
                    // 只渲染卡片层。人物在主页浮层上，因此开关前后卡内文字和插画应该逐像素相同。
                    fun card(enabled: Boolean): Int {
                        MascotPrefs.enable(enabled)
                        assertEquals(enabled, MascotPrefs.store.getBoolean("enabled", !enabled))
                        repeat(2) { scene.render(0).close() }
                        return scene.render(0).use { image ->
                            image.encodeToData()!!.use { it.bytes.contentHashCode() }
                        }
                    }
                    val shown = card(true)
                    val bounds = assertNotNull(stage.anchors[0])
                    assertEquals(Offset(29f, 109f), bounds.center)
                    assertEquals(40f, bounds.width)
                    assertTrue(bounds.center.x >= 24)
                    assertEquals(shown, card(false), "Card reflowed at $width dp")
                    assertNull(stage.anchors[0])
                    assertEquals(shown, card(true))
                    assertEquals(bounds, stage.anchors[0])
                } finally { scene.close() }
            }
        } finally { MascotPrefs.enable(original) }
    }

    @Test fun goldBandsStayInsideThePartyHatDuringSwayAndFitting() {
        val sway = mutableStateOf(0f)
        val wear = mutableStateOf(1f)
        val scene = ImageComposeScene(440, 390, density = Density(1f)) {
            Canvas(Modifier.fillMaxSize()) {
                translate(-233f, 0f) {
                    scale(wear.value, wear.value, Offset(453f, 300f)) {
                        drawOutfit(Outfit.Party, sway.value)
                    }
                }
            }
        }
        try {
            for (angle in listOf(-22f, 0f, 19f)) for (size in listOf(.36f, .68f, 1f, 1.07f)) {
                sway.value = angle
                wear.value = size
                val turn = angle * kotlin.math.PI / 180
                val c = cos(turn) / size
                val s = sin(turn) / size
                val bands = IntArray(2)
                scene.render().use { frame ->
                    Bitmap.makeFromImage(frame).use { bitmap ->
                        for (j in 0 until bitmap.height) for (i in 0 until bitmap.width) {
                            val pixel = bitmap.getColor(i, j)
                            if ((pixel ushr 24) < 160 || (pixel shr 16 and 255) < 212 ||
                                (pixel shr 8 and 255) < 168 || (pixel and 255) > 184) continue
                            // 将实际金色像素反变换回帽子局部坐标，与锥面的两条斜边对照。
                            val x = 453 + (i + .5 - 220) * c + (j + .5 - 300) * s
                            val y = 300 + (j + .5 - 300) * c - (i + .5 - 220) * s
                            if (y !in 137.0..289.0) continue
                            val left = 411 - (y - 88) * 96 / 241
                            val right = 428 + (y - 89) * 160 / 189
                            assertTrue(x > left + 1 && x < right - 1, "Ribbon at ($x, $y), $angle°, scale=$size")
                            bands[if (y < 215) 0 else 1]++
                        }
                    }
                }
                assertTrue(bands.all { it > 100 }, "Both bands must be visible")
            }
        } finally { scene.close() }
    }

    @Test fun petTravelsWithPhysicalPagesAndDoesNotFlyAgainAfterTheySettle() {
        if (!AppStorage.isReady) AppStorage.init { InMemoryKeyValueStore() }
        val stage = MascotStage()
        val dayPager = PageSwitchState(0)
        val pages = List(2) { MascotPage() }
        val selected = mutableStateOf(1)
        val moving = mutableStateOf(false)
        val position = mutableStateOf(1f)
        val scene = ImageComposeScene(360, 620, density = Density(1f)) {
            NexioTheme(isDark = false) {
                CompositionLocalProvider(LocalMascot provides stage) {
                    Box(Modifier.fillMaxSize().background(Color.White).onPlaced { stage.home = it }) {
                        pages.forEachIndexed { tab, page ->
                            CompositionLocalProvider(LocalMascotPage provides page) {
                                Box(Modifier.fillMaxSize().graphicsLayer {
                                    translationX = (tab - position.value) * size.width
                                    scaleX = 1f - abs(tab - position.value) * .07f
                                    scaleY = scaleX
                                }.onPlaced { page.coordinates = it }) {
                                    val slot = if (tab == 0) Modifier.offset(278.dp, 167.dp).size(54.dp)
                                        else Modifier.offset(7.dp, 92.dp).size(36.dp, 40.dp)
                                    MascotAnchor(tab, slot)
                                }
                            }
                        }
                        MascotHome(selected.value, dayPager, 0, scrolling = false, paused = false,
                            switching = moving.value, tabPosition = { position.value },
                            notice = null, onNotice = {}, dataVersion = 0, times = emptyMap())
                    }
                }
            }
        }
        try {
            var time = 0L
            fun frame() = scene.render(time.also { time += 16_000_000L })
            fun centerX() = frame().use { image ->
                Bitmap.makeFromImage(image).use { bmp ->
                    var xSum = 0
                    var count = 0
                    for (y in 55..240 step 2) for (x in 0 until 360 step 2) {
                        val color = bmp.getColor(x, y)
                        if ((color and 255) - (color shr 16 and 255) > 58) {
                            count++
                            xSum += x
                        }
                    }
                    assertTrue(count > 44, "Hidden at ${position.value}")
                    xSum.toFloat() / count
                }
            }
            repeat(3) { frame().close() }
            assertEquals(25f, centerX(), 4f)
            moving.value = true
            for (p in listOf(.94f, .67f, .48f, .59f, .84f, .43f, .25f, .04f, 0f)) {
                selected.value = if (p in .59f.. .84f && position.value < p) 1 else 0
                position.value = p
                assertEquals(305f - 280f * p, centerX(), 5f, "Page position $p")
            }
            moving.value = false
            repeat(12) { assertEquals(305f, centerX(), 5f) }
        } finally { scene.close() }
    }

    @Test fun flightStaysVisibleAndLandsOnUnscaledHome() {
        if (!AppStorage.isReady) AppStorage.init { InMemoryKeyValueStore() }
        val stage = MascotStage()
        val scene = ImageComposeScene(360, 760, density = Density(1f)) {
            CompositionLocalProvider(LocalMascot provides stage) {
                BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
                    Box(Modifier.fillMaxSize().graphicsLayer { scaleX = 1.36f; scaleY = 1.36f }
                        .onPlaced { stage.home = it }) {
                        MascotAnchor(1, Modifier.offset(y = 96.dp).size(36.dp, 40.dp))
                    }
                    if (!stage.arrived && !stage.flying) HeroPet(true, true) { 1f }
                    MascotFlight(stage, 1)
                    if (stage.arrived) MascotFace(Modifier.offset(y = 98.dp).size(36.dp), motion = false)
                }
            }
        }
        try {
            var time = 0L
            fun center(): Offset = scene.render(time.also { time += 16_000_000L }).use { image ->
                Bitmap.makeFromImage(image).use { bmp ->
                    var sx = 0
                    var sy = 0
                    var n = 0
                    for (y in 0 until 760 step 2) for (x in 0 until 360 step 2) {
                        val c = bmp.getColor(x, y)
                        if ((c and 255) - (c shr 16 and 255) > 48) {
                            sx += x
                            sy += y
                            n++
                        }
                    }
                    assertTrue(n > 35, "Mascot missing at $time")
                    Offset(sx.toFloat() / n, sy.toFloat() / n)
                }
            }
            var last = center()
            assertEquals(Offset(18f, 116f), stage.anchors[1]?.center)
            assertTrue(abs(last.x - 180) < 8)
            stage.takeOff()
            repeat(54) {
                val current = center()
                assertTrue((current - last).getDistance() < 24f, "Jump at $time: $last -> $current")
                last = current
            }
            assertTrue(stage.arrived)
            assertTrue((last - Offset(18f, 116f)).getDistance() < 4f)
        } finally { scene.close() }
    }

    @Test fun everyOutfitAndItsShowPaintAtSmallAndLargeSizes() {
        val costume = mutableStateOf(Outfit.Plain)
        val time = mutableStateOf(-1f)
        for (side in listOf(36, 160)) {
            val scene = ImageComposeScene(side, side, density = Density(1f)) {
                Box(Modifier.fillMaxSize()) {
                    if (time.value < 0) MascotFace(Modifier.fillMaxSize(), motion = false, outfit = costume.value)
                    else Canvas(Modifier.fillMaxSize()) {
                        performance(costume.value, time.value, null, size.width, 2027)
                    }
                }
            }
            try {
                fun hash() = scene.render().use { image -> image.encodeToData()!!.use { it.bytes.contentHashCode() } }
                val outfits = Outfit.entries.map {
                    costume.value = it
                    time.value = -1f
                    val base = hash()
                    val frames = (1..9).map { i ->
                        time.value = .14f + i * .072f
                        hash()
                    }
                    assertEquals(9, frames.distinct().size, it.name)
                    assertFalse(base in frames)
                    base
                }
                assertEquals(Outfit.entries.size, outfits.distinct().size)
            } finally { scene.close() }
        }
    }

    @Test fun smallActionsAnimateAtScheduleSizeAndRespectReducedMotion() {
        val pose = mutableStateOf<SmallPose?>(null)
        val enabled = mutableStateOf(true)
        val scene = ImageComposeScene(64, 64, density = Density(1f)) {
            MascotFace(Modifier.offset(x = 14.dp, y = 14.dp).size(36.dp),
                motion = enabled.value, smallMotion = { pose.value })
        }
        try {
            fun hash() = scene.render().use { image -> image.encodeToData()!!.use { it.bytes.contentHashCode() } }
            val baseline = hash()
            for (act in LittlePlay.entries) {
                val frames = (1..9).map {
                    pose.value = act.frame(it / 10f)
                    hash()
                }
                assertTrue(frames.distinct().size >= 7, act.name)
                pose.value = act.frame(1f)
                assertEquals(baseline, hash(), act.name)
            }
            enabled.value = false
            pose.value = LittlePlay.Catch.frame(.32f)
            assertEquals(baseline, hash())
        } finally { scene.close() }
    }

    @Test fun expressionsHaveDistinctPaintedFrames() {
        val mood = mutableStateOf(Mood.Awake)
        val scene = ImageComposeScene(120, 120, density = Density(1f)) {
            MascotFace(Modifier.fillMaxSize(), mood.value, motion = false)
        }
        try {
            val hashes = Mood.entries.map {
                mood.value = it
                scene.render().use { image -> image.encodeToData()!!.use { data -> data.bytes.contentHashCode() } }
            }
            assertEquals(Mood.entries.size, hashes.distinct().size)
        } finally { scene.close() }
    }

    @Test fun idlePropsStayOnScreenAtTheLeftCorner() {
        val pose = mutableStateOf<SmallPose?>(null)
        val outfit = mutableStateOf(Outfit.Plain)
        // 以主页 40dp 的小奈为准，在屏幕左侧额外留出 8px 采样越界的道具和帽檐。
        val scene = ImageComposeScene(104, 160, density = Density(1f)) {
            key(outfit.value) {
                MascotFace(Modifier.offset(17.dp, 89.dp).size(40.dp), outfit = outfit.value,
                    smallMotion = { pose.value })
            }
        }
        try {
            for (costume in Outfit.entries) for (act in LittlePlay.entries) {
                outfit.value = costume
                repeat(30) { frame ->
                    pose.value = act.frame((frame + 1) / 31f)
                    scene.render().use { image ->
                        Bitmap.makeFromImage(image).use { pixels ->
                            assertFalse((0..7).any { x ->
                                (0 until pixels.height).any { y -> pixels.getColor(x, y) ushr 24 > 32 }
                            }, "$costume $act frame $frame")
                        }
                    }
                }
            }
        } finally { scene.close() }
    }
}
