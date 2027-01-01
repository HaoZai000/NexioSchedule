package com.haooz.chedule.ui.activities.oobe

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ActivationLayoutTest {
    @Test
    fun portraitPreservesTheOriginalButtonAndMorphTarget() {
        val layout = ActivationLayout(640.dp, 24.dp, 24.dp)
        assertFalse(layout.compact)
        assertEquals(46.dp, layout.barTop)
        assertEquals(188.dp, layout.titleTop)
        assertEquals(304.dp, layout.listTop)
        assertEquals(100.dp, layout.buttonPadding)
    }

    @Test
    fun landscapeKeepsTheWelcomeButtonBelowTheWordmarkAndTheTargetAboveTheFooter() {
        val layout = ActivationLayout(360.dp, 24.dp, 24.dp)
        assertTrue(layout.compact)
        assertEquals(layout.barTop, layout.titleTop)
        assertEquals(92.dp, layout.listTop)
        assertEquals(72.dp, layout.buttonPadding)
        assertTrue(360.dp - layout.buttonPadding - 96.dp >= 180.dp + 12.dp)
        assertTrue(layout.listTop + 60.dp <= 360.dp - 24.dp - 88.dp - 24.dp)
    }

    @Test
    fun compactLayoutStartsOnlyWhenTheFirstCardWouldBeObscured() {
        for (top in listOf(0, 24, 46, 56)) {
            for (bottom in listOf(0, 24, 34, 48)) {
                val minimum = maxOf(46, top) + 56 + 86 + 96 + 20 + 60 + 112 + bottom
                for (height in maxOf(320, top + bottom + 240)..800) {
                    val layout = ActivationLayout(height.dp, top.dp, bottom.dp)
                    assertEquals(height < minimum, layout.compact)
                    assertTrue(layout.titleTop >= top.dp)
                    assertTrue(layout.titleTop + layout.titleHeight <= layout.listTop)
                    assertTrue(layout.listTop + 60.dp <= (height - bottom - 112).dp)
                    assertTrue(layout.buttonPadding >= (bottom + 12).dp)
                }
            }
        }
    }
}
