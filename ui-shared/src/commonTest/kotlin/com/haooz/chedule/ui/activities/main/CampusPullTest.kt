package com.haooz.chedule.ui.activities.main

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CampusPullTest {
    private fun gesture() = CampusPullState().apply { begin(heightPx = 800f, thresholdPx = 168f) }

    private fun CampusPullState.pull(y: Float, consumedY: Float = 0f) = onPostScroll(
        Offset(0f, consumedY), Offset(0f, y), NestedScrollSource.UserInput,
    )

    @Test
    fun onlyFingerDrivenVerticalRemainderCounts() {
        val pull = CampusPullState()
        assertEquals(Offset.Zero, pull.pull(300f))
        pull.begin(800f, 168f)
        assertEquals(Offset.Zero, pull.onPostScroll(Offset.Zero, Offset(0f, 400f), NestedScrollSource.SideEffect))
        assertEquals(Offset.Zero, pull.onPostScroll(Offset.Zero, Offset(500f, 300f), NestedScrollSource.UserInput))
        assertEquals(Offset.Zero, pull.pull(-40f))
        assertEquals(Offset.Zero, pull.pull(0f, consumedY = 400f))
        assertEquals(0f, pull.fraction)
        assertEquals(Offset(0f, 20f), pull.pull(20f, consumedY = 300f))
        assertFalse(pull.armed)
        pull.finish(released = true)
        assertEquals(CampusPhase.Rebounding, pull.phase)
        assertEquals(Offset.Zero, pull.pull(300f))
    }

    @Test
    fun releaseAtThresholdEntersButOnePixelBelowRebounds() {
        val below = gesture()
        below.pull(167f)
        below.finish(released = true)
        assertEquals(CampusPhase.Rebounding, below.phase)
        val exact = gesture()
        exact.pull(100f)
        exact.pull(68f)
        assertTrue(exact.armed)
        assertEquals(CampusPhase.Pulling, exact.phase)
        assertTrue(exact.fraction * 800f in 100f..101f)
        exact.finish(released = true)
        assertEquals(CampusPhase.Entering, exact.phase)
        assertTrue(exact.showingCampus)
        exact.close()
        assertEquals(CampusPhase.Leaving, exact.phase)
        assertFalse(exact.open())
    }

    @Test
    fun reversingDisarmsAndReturnsExcessMotionToList() {
        val pull = gesture()
        pull.pull(180f)
        assertTrue(pull.armed)
        assertEquals(Offset.Zero, pull.onPreScroll(Offset(0f, -20f), NestedScrollSource.SideEffect))
        assertTrue(pull.armed)
        assertEquals(Offset(0f, -20f), pull.onPreScroll(Offset(12f, -20f), NestedScrollSource.UserInput))
        assertFalse(pull.armed)
        assertEquals(Offset(0f, -160f), pull.onPreScroll(Offset(0f, -250f), NestedScrollSource.UserInput))
        assertEquals(0f, pull.fraction)
        pull.finish(released = true)
        assertEquals(CampusPhase.Home, pull.phase)
    }

    @Test
    fun cancelledGestureNeverOpensAndStretchIsBounded() {
        val pull = gesture()
        pull.pull(336f)
        val limit = pull.fraction
        pull.pull(1000f)
        assertEquals(limit, pull.fraction)
        pull.onPreScroll(Offset(0f, -1f), NestedScrollSource.UserInput)
        assertTrue(pull.fraction < limit)
        assertTrue(pull.armed)
        pull.finish(released = false)
        assertEquals(CampusPhase.Rebounding, pull.phase)
        assertFalse(pull.showingCampus)
    }

    @Test
    fun thresholdScalesForShortWindows() {
        val pull = CampusPullState()
        pull.begin(heightPx = 300f, thresholdPx = 168f)
        pull.pull(125f)
        assertFalse(pull.armed)
        pull.pull(1f)
        assertTrue(pull.armed)
        pull.finish(released = true)
        assertEquals(CampusPhase.Entering, pull.phase)
    }
}
