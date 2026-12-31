package com.haooz.chedule.ui.mascot

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import com.haooz.nexioui.theme.NexioTheme
import kotlin.test.*

class CompanionInputTest {
    @Test fun watchingAPointerDoesNotStealCourseClicksOrDrags() {
        val attention = Attention()
        val stage = MascotStage().apply { this.attention = attention }
        var clicks = 0
        var travel = 0f
        val scene = ImageComposeScene(360, 560, density = Density(1f)) {
            Box(Modifier.fillMaxSize().observeCompanionInput(stage)) {
                Box(Modifier.fillMaxSize().pointerInput(Unit) {
                    detectDragGestures { change, delta ->
                        travel += delta.x
                        change.consume()
                    }
                }.clickable(interactionSource = null, indication = null) { clicks++ })
            }
        }
        try {
            scene.render(0L).close()
            val start = Offset(300f, 148f)
            scene.touch(PointerEventType.Press, start)
            assertTrue(attention.down)
            scene.touch(PointerEventType.Release, start)
            assertEquals(1, clicks)
            assertFalse(attention.down)
            scene.touch(PointerEventType.Press, start)
            val end = Offset(54f, 140f)
            scene.touch(PointerEventType.Move, Offset(172f, 146f))
            scene.touch(PointerEventType.Move, end)
            assertEquals(end, attention.point)
            scene.touch(PointerEventType.Release, end)
            assertTrue(travel < -150f)
            assertEquals(1, clicks)
            assertEquals(2, attention.sequence)
            assertFalse(attention.down)
            stage.attention = null
            scene.touch(PointerEventType.Press, start)
            scene.touch(PointerEventType.Release, start)
            assertEquals(2, clicks)
            assertEquals(2, attention.sequence)
        } finally { scene.close() }
    }

    @Test fun petTossReleasesAtCurrentDisplacementAndSpringsHome() {
        lateinit var touch: PetTouch
        var gesture: PetGesture? = null
        var taps = 0
        val scene = ImageComposeScene(320, 320, density = Density(1f)) {
            touch = rememberPetTouch()
            Box(Modifier.fillMaxSize()
                .petDrag(touch, true, onStart = {}) { gesture = it }
                .clickable(interactionSource = null, indication = null) { taps++ })
        }
        try {
            scene.render(0L).close()
            val start = Offset(164f, 221f)
            val end = Offset(182f, 106f)
            scene.touch(PointerEventType.Press, start)
            scene.touch(PointerEventType.Move, Offset(177f, 162f))
            scene.touch(PointerEventType.Move, end)
            assertTrue(touch.dragging)
            val held = touch.shift
            scene.touch(PointerEventType.Release, end)
            assertEquals(PetGesture.Toss, gesture)
            assertFalse(touch.dragging)
            assertEquals(0, taps)
            assertEquals(held, touch.shift)
            scene.render(16_000_000L).close()
            assertTrue(touch.shift.y < -50f)
            repeat(64) { scene.render((it + 2) * 16_000_000L).close() }
            assertEquals(Offset.Zero, touch.shift)
            scene.touch(PointerEventType.Press, start)
            scene.touch(PointerEventType.Release, start)
            assertEquals(1, taps)
        } finally { scene.close() }
    }

    @Test fun highFiveFollowsTheActorAndOnlyCoversItsCurrentHitArea() {
        if (!AppStorage.isReady) AppStorage.init { InMemoryKeyValueStore() }
        val home = Offset(39f, 98f)
        var courses = 0
        var ended = 0
        val scene = ImageComposeScene(360, 660, density = Density(1f)) {
            NexioTheme(isDark = false) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null) { courses++ })
                    Celebration(home, 2027, Outfit.Party, actorSize = 36.dp) { ended++ }
                }
            }
        }
        fun tap(at: Offset) {
            scene.touch(PointerEventType.Press, at)
            scene.touch(PointerEventType.Release, at)
        }
        try {
            scene.render(0L).close()
            tap(home)
            assertEquals(0, courses)
            tap(home + Offset(34f, 0f))
            assertEquals(1, courses)
            val duration = Outfit.Party.durationMs()
            val midpoint = Offset(180f, 330f)
            for (fraction in listOf(.283f, .504f, .692f)) {
                scene.render((duration * 1_000_000L * fraction).toLong()).close()
                val frame = showFrame(Outfit.Party, fraction, midpoint, 198f, home, 36f, DragWarp())
                val old = courses
                tap(frame.at)
                assertEquals(old, courses, "missed at $fraction")
                tap(home)
                assertEquals(old + 1, courses)
            }
            repeat(4) { scene.render((duration + 100L + it * 20) * 1_000_000L).close() }
            assertEquals(1, ended)
        } finally { scene.close() }
    }

    private fun ImageComposeScene.touch(type: PointerEventType, position: Offset) {
        sendPointerEvent(type, position, type = PointerType.Touch)
    }
}
