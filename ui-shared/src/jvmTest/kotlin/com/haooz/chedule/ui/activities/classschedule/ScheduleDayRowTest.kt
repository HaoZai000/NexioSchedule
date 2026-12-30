package com.haooz.chedule.ui.activities.classschedule

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import com.haooz.nexioui.theme.NexioTheme
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertTrue

class ScheduleDayRowTest {
    @Test
    fun everyColumnKeepsItsDateWhenTheHeaderChangesLayers() {
        val layered = mutableStateOf(false)
        val dates = (7..13).map { LocalDate(2026, 12, it) }
        val scene = ImageComposeScene(388, 40, density = Density(1f)) {
            NexioTheme(isDark = false) {
                Box(Modifier.background(Color.White).then(if (layered.value) Modifier.graphicsLayer() else Modifier)) {
                    DayOfWeekRow((1..7).toList(), 3, true, dates, false, false)
                }
            }
        }
        try {
            for (active in listOf(false, true, false)) {
                layered.value = active
                scene.render().use { image ->
                    Bitmap.makeFromImage(image).use { pixels ->
                        for (column in 0..6) {
                            val left = 36 + 50 * column
                            assertTrue((23..36).any { y ->
                                (left until left + 50).any { x -> pixels.getColor(x, y) != Color.White.toArgb() }
                            }, "Missing date in column $column, layered=$active")
                        }
                    }
                }
            }
        } finally {
            scene.close()
        }
    }
}
