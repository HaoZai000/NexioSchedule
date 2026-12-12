package com.haooz.chedule.ui.activities.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.haooz.nexioui.window.ScreenCornerRadiiPx
import com.haooz.nexioui.window.toShape
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals

class CampusHomeMotionTest {
    @Test
    fun movingPixelsKeepsCardOriginStableAndClipsOnlyWhileDisplaced() {
        val fraction = mutableFloatStateOf(0f)
        val density = Density(1f)
        val shape = ScreenCornerRadiiPx(topLeft = 24f, topRight = 16f).toShape(density)
        lateinit var card: LayoutCoordinates
        var origin = Offset.Unspecified
        val scene = ImageComposeScene(width = 120, height = 160, density = density) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                Box(Modifier.fillMaxSize().campusHomeMotion(shape) { fraction.floatValue }
                    .graphicsLayer {}.background(Color.White)) {
                    Box(Modifier.offset(20.dp, 32.dp).size(16.dp).onGloballyPositioned { card = it }
                        .drawBehind {
                            // 模拟转场中卡片因内容变化重绘，重新读取玻璃采样原点。
                            fraction.floatValue
                            origin = card.positionInWindow()
                            drawRect(Color.Red)
                        })
                }
            }
        }
        try {
            for (dy in listOf(0, 24, 0, 40, 96, 160, 72, 0)) {
                origin = Offset.Unspecified
                fraction.floatValue = dy / 160f
                scene.render().use { image ->
                    Bitmap.makeFromImage(image).use { bitmap ->
                        if (dy == 160) {
                            assertEquals(Color.Black.toArgb(), bitmap.getColor(60, 159))
                        } else {
                            assertEquals(Offset(20f, 32f), origin)
                            assertEquals(Color.Red.toArgb(), bitmap.getColor(28, dy + 40))
                            assertEquals(Color.White.toArgb(), bitmap.getColor(60, dy + 1))
                            val corner = if (dy == 0) Color.White else Color.Black
                            assertEquals(corner.toArgb(), bitmap.getColor(1, dy + 1))
                            assertEquals(corner.toArgb(), bitmap.getColor(118, dy + 1))
                        }
                    }
                }
            }
        } finally {
            scene.close()
        }
    }
}
