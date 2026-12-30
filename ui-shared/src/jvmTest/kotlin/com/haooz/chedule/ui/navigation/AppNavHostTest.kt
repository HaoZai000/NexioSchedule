package com.haooz.chedule.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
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
}
