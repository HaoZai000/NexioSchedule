package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class TodayBriefingDecorTest {
    // 在卡片四周留一圈透明像素，越过右侧或底部的图元也会被探测到。
    private val margin = 9
    private val width = 260 + 2 * margin

    private fun render(decor: BriefingDecor, phase: Float, stacked: Boolean, dark: Boolean = stacked): IntArray {
        val height = (if (stacked) 164 else 76) + 2 * margin
        val image = ImageBitmap(width, height)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(width.toFloat(), height.toFloat())) {
            inset(margin.toFloat()) {
                drawBriefingDecor(decor, isDark = dark, dayIndex = 2, totalDays = 7, phase = phase, stacked = stacked)
            }
        }
        return IntArray(width * height).also { image.readPixels(it) }
    }

    @Test
    fun motifsAreVisibleAndMoveInsideTheReservedSpace() = withGraphics {
        verifyMotifs()
        verifyLoopSeams()
    }

    @Test
    fun bothPumpkinsKeepRoundShouldersAndALowStemWhileBreathing() = withGraphics {
        // 只采瓜身的轮廓，排除梗、卷须、阴影和灯光。
        val p = DecorPalette(Color.Red, .2f, Color(0xffff9a3d), Color(0xff408834), Color.White)
        val side = 240
        for (lit in listOf(false, true)) for (phase in listOf(0f, .25f, .75f)) {
            val image = ImageBitmap(side, side)
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(240f, 240f)) {
                drawAutumnPumpkin(Offset(120f, 120f), 100f, p, DecorMotion(phase), lit)
            }
            val pixels = IntArray(side * side).also { image.readPixels(it) }
            val orange = pixels.indices.filter { i ->
                val pixel = pixels[i]
                val red = pixel ushr 16 and 255
                (pixel ushr 24) > 192 && red > 145 && red - (pixel and 255) > 80
            }
            fun shoulder(x: Int) = orange.first { it % side == 120 + x } / side
            val span = orange.maxOf { it % side } - orange.minOf { it % side }
            val height = orange.last() / side - orange.first() / side
            val info = "lit=$lit phase=$phase size=$span x $height"
            assertTrue(span > height * 1.45f, info)
            assertTrue(maxOf(shoulder(-42), shoulder(42)) + 6 < shoulder(0), info)
        }
    }

    // 单独执行本测试时，也要先让桌面 Compose 注册图形实现。
    private fun withGraphics(test: () -> Unit) {
        val scene = ImageComposeScene(1, 1, density = Density(1f)) {}
        try {
            scene.render(0L).close()
            test()
        } finally {
            scene.close()
        }
    }

    // 允许路径栅格化的微小舍入差。对称图元旋转后，抗锯齿边缘可能变化一档。
    private fun verifyLoopSeams() {
        val failures = mutableListOf<String>()
        for (decor in BriefingDecor.entries) {
            val start = render(decor, 0f, true)
            val end = render(decor, 1f, true)
            var changed = 0
            for (i in start.indices) {
                val a = start[i]
                val b = end[i]
                if (a == b) continue
                for (shift in 0..24 step 8) {
                    if (abs((a ushr shift and 255) - (b ushr shift and 255)) > 24) {
                        changed++
                        break
                    }
                }
            }
            if (changed > 8) failures += "$decor changed=$changed"
        }
        assertTrue(failures.isEmpty(), failures.joinToString())
    }

    private fun verifyMotifs() {
        val failures = mutableListOf<String>()
        for (dark in listOf(false, true)) for (stacked in listOf(false, true)) {
            val right = width - margin
            val bottom = margin + if (stacked) 164 else 76
            val columns = (right - 76) until right
            val rows = (bottom - 76) until bottom
            for (decor in BriefingDecor.entries) {
                val first = render(decor, .13f, stacked, dark)
                var visible = 0
                var moving = 0
                var outside = 0
                // 飘带、摆锤和叶尖的极值不在同一帧。分段检查完整循环，不能只取起始静帧。
                repeat(12) { step ->
                    val frame = render(decor, step / 12f, stacked, dark)
                    for (i in frame.indices) {
                        val alpha = frame[i] ushr 24
                        if (i / width !in rows || i % width !in columns) {
                            // 环境晕染允许延伸到正文，实色插画不可越界。
                            if (alpha >= 192) outside++
                        } else {
                            if (alpha >= 150) visible++
                            if (first[i] != frame[i]) moving++
                        }
                    }
                }
                if (visible <= 18 * 12 || moving <= 3 * 12 || outside > 0) {
                    failures += "$decor dark=$dark stacked=$stacked visible=$visible moving=$moving outside=$outside"
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.joinToString())
    }
}
