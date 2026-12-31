package com.haooz.chedule.ui.mascot

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import com.haooz.chedule.ui.glass.ScheduleSoftGlassStyle
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import org.jetbrains.skia.Bitmap
import kotlin.test.*

class CornerSurfaceTest {
    private fun ImageComposeScene.tap(at: Offset) {
        sendPointerEvent(PointerEventType.Press, at, type = PointerType.Touch)
        sendPointerEvent(PointerEventType.Release, at, type = PointerType.Touch)
    }

    @Test fun onlyLiveTargetsCaptureCourseTaps() {
        val talk = CompanionTalk()
        val round = CornerRound(CornerToy.Bubbles, talk)
        var page = 0
        var completed = 0
        val scene = ImageComposeScene(360, 480, density = Density(1f)) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null) { page++ })
                CornerToys(round, Offset(29f, 108f), false, { if (it) completed++ }, {})
            }
        }
        try {
            scene.render(0L).close()
            scene.tap(Offset(150f, 175f))
            assertEquals(1, page)
            repeat(4) { i ->
                val at = Offset(82f + i * 54f, 108f)
                scene.tap(at)
                scene.render((i + 1) * 24_000_000L).close()
                assertEquals(i + 1, round.hits)
                scene.tap(at)
                assertEquals(i + 2, page)
            }
            assertEquals(1, completed)
        } finally { scene.close() }
    }

    @Test fun capsuleUsesTheProvidedSourceAndKeepsItsEndsClearWhenWrapping() {
        if (!AppStorage.isReady) AppStorage.init { InMemoryKeyValueStore() }
        var reads = 0
        val backdrop = object : GlassBackdrop {
            override val isCoordinatesDependent = false
            override fun DrawScope.drawBackdrop(
                density: Density, coordinates: LayoutCoordinates?, layerBlock: (GraphicsLayerScope.() -> Unit)?,
            ) {
                reads++
                drawRect(Color(0xff3a7dda))
            }
        }
        val glass = SpeechGlass(backdrop, ScheduleSoftGlassStyle)
        val live = mutableStateOf(true)
        val line = mutableStateOf("小奈")
        var bounds = Rect.Zero
        var tapped = 0
        val scene = ImageComposeScene(280, 230, density = Density(1f)) {
            NexioTheme(isDark = false) {
                Box(Modifier.fillMaxSize()) {
                    SpeechPill(line.value, glass.takeIf { live.value },
                        Modifier.offset(12.dp, 12.dp).widthIn(max = 234.dp).onGloballyPositioned { bounds = it.boundsInRoot() },
                        onTap = { tapped++ })
                }
            }
        }
        try {
            fun verify(t: Long): Float {
                scene.render(t).use { image ->
                    Bitmap.makeFromImage(image).use { bmp ->
                        val x = bounds.left.toInt()
                        val y = bounds.top.toInt()
                        val h = bounds.height.toInt()
                        assertTrue(h >= 40)
                        assertTrue(bmp.getColor(x + 1, y + 1) ushr 24 < 24)
                        assertTrue(bmp.getColor(x + 3, y + h / 2) ushr 24 > 100)
                        assertTrue(bmp.getColor(bounds.right.toInt() - 2, y + 1) ushr 24 < 24)
                    }
                }
                scene.tap(bounds.center)
                return bounds.height
            }
            scene.render(0L).close()
            val firstHeight = verify(20_000_000L)
            assertTrue(reads > 0)
            line.value = "下一节课程的名字很长，一行文字放不下，胶囊应该自动长高。"
            // 等待文字变更后的布局回调，下一帧读取新轮廓。
            scene.render(35_000_000L).close()
            assertTrue(verify(40_000_000L) > firstHeight)
            live.value = false
            val before = reads
            scene.render(55_000_000L).close()
            verify(60_000_000L)
            assertEquals(before, reads)
            assertEquals(3, tapped)
        } finally { scene.close() }
    }
}
