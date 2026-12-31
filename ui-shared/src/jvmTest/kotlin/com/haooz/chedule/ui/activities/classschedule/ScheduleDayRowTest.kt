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
import com.haooz.chedule.ui.activities.main.PagerJumpNeighbor
import com.haooz.chedule.ui.components.PageSwitchState
import com.haooz.nexioui.theme.NexioTheme
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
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

    @Test
    fun slidingHeaderTranslatesWithPagerPosition() {
        val pageState = PageSwitchState(initialPage = 0).also { it.pageCount = 3 }
        val jumpNeighbor = PagerJumpNeighbor()
        val headers = mapOf(
            1 to ScheduleWeekHeader(listOf(1, 2, 3, 4, 5), (7..13).map { LocalDate(2026, 12, it) }),
            2 to ScheduleWeekHeader((1..7).toList(), (14..20).map { LocalDate(2026, 12, it) }),
            3 to ScheduleWeekHeader((1..7).toList(), (21..27).map { LocalDate(2026, 12, it) }),
        )
        val scene = ImageComposeScene(388, 40, density = Density(1f)) {
            NexioTheme(isDark = false) {
                Box(Modifier.background(Color.White)) {
                    SlidingDayOfWeekRow(
                        pageState = pageState,
                        pageCount = 3,
                        jumpNeighbor = jumpNeighbor,
                        weekHeaderFor = { week -> headers.getValue(week) },
                        currentDayOfWeek = 1,
                        currentWeek = 1,
                        isReorganized = false,
                        isTablet = false,
                    )
                }
            }
        }
        try {
            // Find the leftmost non-white pixel in the top weekday row across drag positions.
            fun firstInkX(): Int {
                scene.render().use { image ->
                    Bitmap.makeFromImage(image).use { pixels ->
                        return (0 until pixels.width).firstOrNull { x ->
                            (8..20).any { y -> pixels.getColor(x, y) != Color.White.toArgb() }
                        } ?: -1
                    }
                }
            }

            // At rest on page 0, the row starts in the first day column after the 36dp section column.
            val restX = firstInkX()
            assertTrue(restX in 36..106, "Unexpected rest ink x=$restX")

            // Sliding halfway to page 1 shifts page 0 left past the viewport start and brings page 1 into view.
            pageState.beginDrag()
            pageState.dragBy(0.5f)
            val midX = firstInkX()
            assertTrue(midX in 0 until restX, "Expected shifted ink x before restX=$restX, got $midX")

            // Reaching page 1 settles cleanly back to the start of the first day column.
            runBlocking {
                pageState.snapTo(1)
            }
            val page1X = firstInkX()
            assertTrue(page1X in 36..86, "Unexpected settled page 1 ink x=$page1X")

            // Borrowed neighbor renders target week 3 while dragging from page 0 toward page 1.
            jumpNeighbor.borrow(index = 1, displayPage = 2)
            assertEquals(2, jumpNeighbor.resolve(1))
            runBlocking { pageState.snapTo(0) }
            pageState.beginDrag()
            pageState.dragBy(0.4f)
            scene.render().use { image ->
                Bitmap.makeFromImage(image).use { pixels ->
                    assertTrue(
                        (23..36).any { y ->
                            (250 until 388).any { x -> pixels.getColor(x, y) != Color.White.toArgb() }
                        },
                        "Expected borrowed week 3 dates to slide in from the right",
                    )
                }
            }
        } finally {
            scene.close()
        }
    }
}
