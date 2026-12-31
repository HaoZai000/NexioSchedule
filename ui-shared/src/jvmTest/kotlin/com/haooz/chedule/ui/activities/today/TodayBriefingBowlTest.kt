package com.haooz.chedule.ui.activities.today

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertTrue

class TodayBriefingBowlTest {
    @Test
    fun changingFoodOnlyRepaintsInsideTheRim() {
        val scene = ImageComposeScene(1, 1, density = Density(1f)) {}
        try {
            scene.render(0L).close()
            for (radius in listOf(31f, 93f)) verifyRim(radius)
        } finally {
            scene.close()
        }
    }

    private fun verifyRim(r: Float) {
        val width = (2.5f * r).toInt()
        val c = Offset(width / 2f, width / 2f)
        val p = DecorPalette(Color.Red, .3f, Color(0xFFD9644A), Color(0xFFFFE8CC), Color.White)
        fun draw(food: BowlFilling, m: DecorMotion): IntArray {
            val image = ImageBitmap(width, width)
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(width.toFloat(), width.toFloat())) {
                drawBowl(c, r, p, m, food)
            }
            return IntArray(width * width).also { image.readPixels(it) }
        }
        // 每颗汤圆的起伏峰值、谷值都包含在采样点内。留一像素给抗锯齿。
        repeat(24) { frame ->
            val m = DecorMotion(frame / 24f)
            val tangyuan = draw(BowlFilling.Tangyuan, m)
            val laba = draw(BowlFilling.Laba, m)
            var white = 0
            for (i in tangyuan.indices) {
                if (tangyuan[i] == laba[i]) continue
                val x = (i % width + .5f - c.x) / (.82f * r + 1f)
                val y = (i / width + .5f - c.y + .035f * r) / (.32f * r + 1f)
                if (x * x + y * y > 1f) error("Food outside bowl at frame=$frame x=$x y=$y")
                if ((tangyuan[i] and 255) > 210) white++
            }
            assertTrue(white > .12f * r * r, "Missing dumplings at frame=$frame")
        }
    }
}
