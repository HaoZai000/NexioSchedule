// Copyright (C) 2026 Haooz · AGPL-3.0-only

package com.haooz.chedule.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.haooz.softglass.backdrop.backdrops.emptyBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberCombinedBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.blur
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals

class BackdropTransformTest {
    @Test fun movingSource() = verify(sourceMoves = true)
    @Test fun fixedPivot() = verify()
    @Test fun combinedLayers() = verify(combined = true)
    @Test fun rotatedParent() = verify(rotated = true)

    private fun verify(sourceMoves: Boolean = false, combined: Boolean = false, rotated: Boolean = false) {
        val progress = mutableStateOf(0f)
        val scene = ImageComposeScene(300, 300, Density(1f)) {
            val layer = rememberLayerBackdrop {
                drawRect(Color.Blue)
                drawRect(Color.Red, Offset(160f, 0f), Size(140f, 300f))
            }
            val source = if (combined) rememberCombinedBackdrop(layer, emptyBackdrop()) else layer
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        if (sourceMoves) translationX = progress.value * 30f
                    }.layerBackdrop(layer),
                )
                Box(
                    Modifier.offset(80.dp, 80.dp).size(140.dp).graphicsLayer {
                        if (rotated) {
                            rotationZ = progress.value * 45f
                        } else if (!sourceMoves) {
                            transformOrigin = TransformOrigin(0f, 0f)
                            scaleX = 1f + progress.value * 0.5f
                        }
                    }.drawBackdrop(source, { RectangleShape }, { blur(3f) }, shadow = null),
                )
            }
        }
        try {
            for (fraction in listOf(0f, 0.5f, 1f, 0f)) {
                progress.value = fraction
                val edge = 160 + if (sourceMoves) (30 * fraction).toInt() else 0
                scene.render().use { img ->
                    Bitmap.makeFromImage(img).use { pixels ->
                        for (y in 130..170 step 20) {
                            assertEquals(Color.Blue.toArgb(), pixels.getColor(edge - 14, y), "t=$fraction y=$y")
                            assertEquals(Color.Red.toArgb(), pixels.getColor(edge + 14, y), "t=$fraction y=$y")
                        }
                    }
                }
            }
        } finally {
            scene.close()
        }
    }
}
