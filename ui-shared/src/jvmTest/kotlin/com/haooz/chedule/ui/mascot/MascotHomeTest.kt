package com.haooz.chedule.ui.mascot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import com.haooz.chedule.data.platform.Notice
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import com.haooz.chedule.ui.components.PageSwitchState
import com.haooz.nexioui.theme.NexioTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import org.jetbrains.skia.Bitmap
import kotlin.test.*

class MascotHomeTest {
    private val focused = mutableStateOf(true)
    private val window = object : WindowInfo {
        override val isWindowFocused get() = focused.value
        override val containerSize = IntSize(360, 620)
    }
    private var now = LocalDateTime(2026, 12, 30, 18, 30)
    private val stage = MascotStage { now }.apply { anchors[0] = Rect(9f, 89f, 49f, 129f) }
    private val pager = PageSwitchState(0)
    private val notice = mutableStateOf<Notice?>(null)
    private var opened = 0

    private fun scene(): ImageComposeScene {
        if (!AppStorage.isReady) AppStorage.init { InMemoryKeyValueStore() }
        return ImageComposeScene(360, 620, density = Density(1f)) {
            NexioTheme(isDark = false) {
                CompositionLocalProvider(LocalMascot provides stage, LocalWindowInfo provides window) {
                    Box(Modifier.fillMaxSize()) {
                        MascotHome(0, pager, 0, scrolling = false, paused = false, switching = false,
                            tabPosition = { 0f }, notice = notice.value, onNotice = { opened++ },
                            dataVersion = 0, times = emptyMap())
                    }
                }
            }
        }
    }

    @Test fun returningAfterMidnightPlaysOnlyOnce() {
        val scene = scene()
        val store = MascotPrefs.store
        val key = "last_year"
        val old = if (store.contains(key)) store.getInt(key, 0) else null
        try {
            store.remove(key)
            var clock = 0L
            fun frame() = scene.render(clock.also { clock += 16_000_000L }).close()
            repeat(3) { frame() }
            focused.value = false
            frame()
            now = LocalDateTime(2027, 1, 1, 0, 0)
            stage.arrived = true
            frame()
            assertFalse(store.contains(key))
            focused.value = true
            repeat(4) { frame() }
            assertEquals(2027, store.getInt(key, 0))
            assertFalse(stage.arrived)
            assertTrue(stage.greeted)
            focused.value = false
            frame()
            stage.greeted = false
            focused.value = true
            repeat(4) { frame() }
            assertFalse(stage.greeted)
        } finally {
            scene.close()
            if (old != null) store.edit { putInt(key, old) } else store.remove(key)
        }
    }

    @Test fun tappingTheDisplayedCapsuleDismissesItAndKeepsTheMascotInPlace() {
        val scene = scene()
        var clock = 0L
        fun draw() = scene.render(clock.also { clock += 16_000_000L })
        fun settle() {
            repeat(3) { draw().close() }
            clock += 380_000_000L
            repeat(2) { draw().close() }
        }
        fun tap(at: Offset) {
            scene.sendPointerEvent(PointerEventType.Press, at, type = PointerType.Touch)
            scene.sendPointerEvent(PointerEventType.Release, at, type = PointerType.Touch)
        }
        fun opacityAt(x: Int, y: Int) = draw().use { image ->
            Bitmap.makeFromImage(image).use { it.getColor(x, y) ushr 24 }
        }
        try {
            settle()
            assertEquals(0, opacityAt(36, 154))
            tap(Offset(29f, 109f))
            settle()
            assertTrue(opacityAt(36, 154) > 150)
            tap(Offset(36f, 154f))
            settle()
            assertEquals(0, opacityAt(36, 154))
            assertTrue(opacityAt(29, 109) > 150)
        } finally { scene.close() }
    }

    @Test fun longPressHugsInPlaceBeforeTheFingerIsReleased() {
        val scene = scene()
        val home = Offset(29f, 109f)
        try {
            repeat(4) { scene.render(it * 16_000_000L).close() }
            scene.sendPointerEvent(PointerEventType.Press, home, type = PointerType.Touch)
            runBlocking {
                repeat(45) {
                    if (stage.greeted) return@runBlocking
                    delay(20)
                    scene.render((it + 4) * 20_000_000L).close()
                }
            }
            assertTrue(stage.greeted)
            scene.sendPointerEvent(PointerEventType.Release, home, type = PointerType.Touch)
            repeat(4) { scene.render(1_000_000_000L + it * 16_000_000L).close() }
            scene.render(1_520_000_000L).use { image ->
                Bitmap.makeFromImage(image).use { pixels ->
                    assertTrue(pixels.getColor(36, 154) ushr 24 > 150)
                    assertEquals(0, pixels.getColor(180, 310) ushr 24)
                }
            }
            assertNull(stage.games.last)
        } finally { scene.close() }
    }

    @Test fun realCornerGesturesCycleToysAndNoticeKeepsPriority() {
        val scene = scene()
        val home = Offset(29f, 109f)
        var clock = 0L
        fun draw() = scene.render(clock.also { clock += 16_000_000L }).close()
        fun touch(kind: PointerEventType, dx: Float = 0f) =
            scene.sendPointerEvent(kind, home + Offset(dx, 0f), type = PointerType.Touch)
        fun slide(dx: Float) {
            touch(PointerEventType.Press)
            touch(PointerEventType.Move, dx / 2)
            touch(PointerEventType.Move, dx)
            touch(PointerEventType.Release, dx)
            draw()
            clock += 900_000_000L
            repeat(2) { draw() }
        }
        try {
            repeat(3) { draw() }
            slide(41f)
            assertNull(stage.games.last)
            val seen = mutableSetOf<CornerToy>()
            repeat(CornerToy.entries.size) {
                slide(102f)
                assertTrue(seen.add(assertNotNull(stage.games.last)))
            }
            val last = stage.games.last
            notice.value = Notice("mail", "Notice", "Message")
            repeat(2) { draw() }
            slide(102f)
            assertEquals(last, stage.games.last)
            touch(PointerEventType.Press)
            touch(PointerEventType.Release)
            assertEquals(1, opened)
        } finally { scene.close() }
    }
}
