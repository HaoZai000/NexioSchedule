package com.haooz.chedule.ui.mascot

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import com.haooz.chedule.ui.activities.today.BriefingMascotAnchor
import com.haooz.chedule.ui.components.HorizontalPageSwitch
import com.haooz.chedule.ui.components.PageSwitchState
import com.haooz.nexioui.theme.NexioTheme
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import org.jetbrains.skia.Bitmap
import kotlin.test.*

class MascotTransitionTest {
    private class Sample(val pixels: Int, val centerX: Float, val peak: Int)

    private class Screen : AutoCloseable {
        val stage = MascotStage { LocalDateTime(2027, 1, 11, 15, 32) }.apply { greeted = true }
        val pager = PageSwitchState(1000)
        var paused by mutableStateOf(false)
        var rail by mutableStateOf(false)
        var alpha by mutableFloatStateOf(1f)
        var mounted by mutableStateOf(true)
        var top by mutableIntStateOf(110)
        private var time = 0L
        private val window = object : WindowInfo {
            override val isWindowFocused = true
            override val containerSize = IntSize(360, 540)
        }
        private val scene: ImageComposeScene

        init {
            if (!AppStorage.isReady) AppStorage.init { InMemoryKeyValueStore() }
            scene = ImageComposeScene(360, 540, density = Density(1f)) {
                NexioTheme(isDark = false) {
                    CompositionLocalProvider(LocalMascot provides stage, LocalWindowInfo provides window) {
                        Box(Modifier.fillMaxSize()) {
                            HorizontalPageSwitch(pager, pageCount = 2000, modifier = Modifier.fillMaxSize()) { slot ->
                                val root = remember(slot) { MascotPage() }
                                CompositionLocalProvider(LocalMascotPage provides root,
                                    LocalTodayActive provides (slot == pager.currentPage)) {
                                    Box(root.frame.padding(start = 16.dp, top = top.dp)) {
                                        if (mounted) BriefingMascotAnchor(Modifier)
                                    }
                                }
                            }
                            MascotHome(tab = 0, pager = pager, homePage = 1000, scrolling = false, paused = paused,
                                switching = rail, tabPosition = { 0f }, notice = null, onNotice = {},
                                dataVersion = 0, times = emptyMap(),
                                tabFade = if (rail) CompanionTabFade(.98f) { alpha } else null)
                        }
                    }
                }
            }
            repeat(5) { frame() }
        }

        fun frame(): Sample {
            var total = 0
            var xSum = 0
            var peak = 0
            scene.render(time).use { image ->
                Bitmap.makeFromImage(image).use { b ->
                    for (y in 34..150 step 2) for (x in 0 until 360 step 2) {
                        val alpha = b.getColor(x, y) ushr 24
                        peak = maxOf(peak, alpha)
                        if (alpha > 24) {
                            xSum += x
                            total++
                        }
                    }
                }
            }
            time += 16_000_000
            return Sample(total, xSum.toFloat() / total.coerceAtLeast(1), peak)
        }

        fun assertHere(tag: String) {
            val sample = frame()
            assertTrue(sample.pixels > 95, "$tag area=${sample.pixels}")
            assertTrue(sample.peak > 244, "$tag alpha=${sample.peak}")
            assertEquals(29f, sample.centerX, 4f, tag)
        }

        fun rightPull() {
            val at = Offset(29f, 111f)
            scene.sendPointerEvent(PointerEventType.Press, at, type = PointerType.Touch)
            scene.sendPointerEvent(PointerEventType.Move, at + Offset(55f,0f), type = PointerType.Touch)
            scene.sendPointerEvent(PointerEventType.Move, at + Offset(114f,0f), type = PointerType.Touch)
            scene.sendPointerEvent(PointerEventType.Release, at + Offset(114f,0f), type = PointerType.Touch)
        }

        override fun close() = scene.close()
    }

    @Test fun acrossDaysAndBorrowedDatesTheActorNeverLeavesTheCorner() = Screen().use { screen ->
        val pager = screen.pager
        pager.beginDrag()
        for (p in listOf(.1f, .24f, .49f, .51f, .66f, .43f, .09f, -.17f, -.54f, -.91f, -1f)) {
            pager.dragRaw = 1000 + p
            repeat(3) { screen.assertHere("date $p frame $it") }
        }
        // 跨日跳转归还借位槽时，有一帧所有者已经换了、目标卡片还没摆放。
        screen.mounted = false
        repeat(3) { screen.assertHere("handoff $it") }
        runBlocking { pager.snapTo(1172) }
        screen.assertHere("jump")
        screen.mounted = true
        repeat(14) { screen.assertHere("return $it") }
    }

    @Test fun settingsCoverKeepsTheActorButSuspendsTouch() = Screen().use { screen ->
        repeat(3) {
            screen.paused = true
            repeat(6) { screen.assertHere("covered $it") }
            screen.rightPull()
            assertNull(screen.stage.games.last)
            screen.paused = false
            repeat(4) { screen.assertHere("uncover $it") }
        }
        screen.rightPull()
        assertTrue(screen.stage.games.last != null)
    }

    @Test fun railUsesTheActualCrossfadeInBothDirections() = Screen().use { screen ->
        screen.rail = true
        for (p in listOf(1f, .88f, .52f, .33f, .64f, .32f, 0f, .16f, .71f, 1f)) {
            screen.alpha = p
            assertEquals(p, screen.frame().peak / 255f, .04f, "rail $p")
        }
        screen.rail = false
        screen.assertHere("land")
    }

    @Test fun aRealRemovalFadesOutAndScrollingUnderTheDateBarStaysHidden() = Screen().use { screen ->
        screen.mounted = false
        val out = List(17) { screen.frame().peak }
        assertTrue(out.first() > 245 && out.last() == 0, out.toString())
        assertTrue(out.any { it in 45..210 }, out.toString())
        screen.mounted = true
        val back = List(21) { screen.frame().peak }
        assertTrue(back.last() > 245 && back.any { it in 45..210 }, back.toString())
        screen.top = 18
        repeat(5) { screen.frame() }
        assertEquals(0, screen.frame().pixels)
        screen.rightPull()
        assertNull(screen.stage.games.last)
    }
}
