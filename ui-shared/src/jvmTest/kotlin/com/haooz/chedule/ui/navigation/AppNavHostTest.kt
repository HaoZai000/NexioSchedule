package com.haooz.chedule.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppNavHostTest {
    @Test
    fun nestedPopNeverBringsTheExitingPageBackOnScreen() = checkNestedPop(false)

    @Test
    fun progressResetBeforeLayerRemovalKeepsTheRevealedPage() = checkNestedPop(true)

    private fun checkNestedPop(resetBeforeRemoval: Boolean) {
        val router = AppRouter().apply {
            navigate(AppRoute.Communication)
            navigate(AppRoute.Feedback)
        }
        val progress = NavTransitionState(1f)
        val scene = ImageComposeScene(160, 120, density = Density(1f)) {
            AppNavHost(router, rememberNavTransitionState(1f), transitionState = progress) { _, route ->
                val color = if (route == AppRoute.Feedback) Color.Red else Color.Blue
                Box(Modifier.fillMaxSize().background(color))
            }
        }
        var time = 0L
        fun frame(): Int = scene.render(time.also { time += 16_000_000L }).use { image ->
            Bitmap.makeFromImage(image).use { pixels ->
                (0 until 160).count { pixels.getColor(it, 60) == Color.Red.toArgb() }
            }
        }
        try {
            repeat(45) { frame() }
            assertEquals(160, frame())
            router.popBack()
            val widths = List(32) { index ->
                // 模拟旧层尚未从组合移除，栈顶进度已被复位的绘制帧。
                if (resetBeforeRemoval && index == 19) progress.snapTo(1f)
                frame()
            }
            assertTrue(widths.any { it in 1..159 })
            assertTrue(widths.zipWithNext().all { (before, after) -> after <= before }, widths.toString())
            assertEquals(0, widths.last())
            scene.render(time).use { image ->
                Bitmap.makeFromImage(image).use { pixels ->
                    assertEquals(Color.Blue.toArgb(), pixels.getColor(80, 60))
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun tapRevealedEntryBeforeLastPageHasLeft() {
        val router = AppRouter().apply { navigate(AppRoute.Feedback) }
        val main = NavTransitionState(1f)
        val scene = ImageComposeScene(320, 180, density = Density(1f)) {
            Box(Modifier.fillMaxSize()) {
                MainLayerTransition(main) {
                    Box(Modifier.fillMaxSize().background(Color.Blue).clickable {
                        router.navigate(AppRoute.Feedback)
                    })
                }
                AppNavHost(router, main) { _, _ ->
                    Box(
                        Modifier.fillMaxSize().graphicsLayer().background(Color.Red)
                            // 点击波纹会改变取样点的颜色。
                            .clickable(interactionSource = null, indication = null) { router.popBack() }
                    )
                }
            }
        }
        var time = 0L
        fun advance(count: Int) {
            repeat(count) {
                scene.render(time).close()
                time += 16_000_000L
            }
        }
        fun tap(x: Float) {
            val at = Offset(x, 90f)
            scene.sendPointerEvent(PointerEventType.Press, at, type = PointerType.Touch)
            scene.sendPointerEvent(PointerEventType.Release, at, type = PointerType.Touch)
        }
        try {
            advance(4)
            tap(160f)
            advance(9)
            assertTrue(!router.hasOverlay && router.hasVisibleOverlay)
            val before = main.value
            assertTrue(before in 0.01f..0.99f)
            scene.render(time.also { time += 16_000_000L }).use { image ->
                Bitmap.makeFromImage(image).use { pixels ->
                    assertEquals(Color.Red.toArgb(), pixels.getColor(300, 90))
                }
            }
            tap(20f)
            advance(5)
            assertEquals(AppRoute.Feedback, router.current)
            assertTrue(main.value > before)
            advance(45)
            assertEquals(1, router.depth)
            assertEquals(1f, main.value)
        } finally {
            scene.close()
        }
    }
}
