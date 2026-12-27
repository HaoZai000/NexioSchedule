package com.haooz.chedule.ui.activities.main

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CampusPullTest {
    private fun gesture() = CampusPullState().apply { begin(heightPx = 800f, reservePx = 120f) }

    private fun CampusPullState.pull(y: Float, consumedY: Float = 0f) = onPostScroll(
        Offset(0f, consumedY), Offset(0f, y), NestedScrollSource.UserInput,
    )

    @Test
    fun onlyFingerDrivenVerticalRemainderCounts() {
        val pull = CampusPullState()
        assertEquals(Offset.Zero, pull.pull(300f))
        pull.begin(800f, 120f)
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
        below.pull(191f)
        below.finish(released = true)
        assertEquals(CampusPhase.Rebounding, below.phase)
        val exact = gesture()
        exact.pull(100f)
        exact.pull(92f)
        assertTrue(exact.armed)
        assertEquals(CampusPhase.Pulling, exact.phase)
        // 跟手：拉下 0.24f 高度时页面进度就是 0.24。
        assertEquals(0.24f, exact.fraction)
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
        pull.pull(202f)
        assertTrue(pull.armed)
        assertEquals(Offset.Zero, pull.onPreScroll(Offset(0f, -20f), NestedScrollSource.SideEffect))
        assertTrue(pull.armed)
        assertEquals(Offset(0f, -20f), pull.onPreScroll(Offset(12f, -20f), NestedScrollSource.UserInput))
        assertFalse(pull.armed)
        assertEquals(Offset(0f, -182f), pull.onPreScroll(Offset(0f, -250f), NestedScrollSource.UserInput))
        assertEquals(0f, pull.fraction)
        pull.finish(released = true)
        assertEquals(CampusPhase.Home, pull.phase)
    }

    @Test
    fun cancelledGestureNeverOpensAndStretchIsBounded() {
        val pull = gesture()
        pull.pull(1000f)
        val limit = pull.fraction
        assertEquals(1f, limit)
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
    fun thresholdIsTwentyFourPercentOfWindowHeight() {
        val pull = CampusPullState()
        pull.begin(heightPx = 300f)
        pull.pull(71f)
        assertFalse(pull.armed)
        pull.pull(1f)
        assertTrue(pull.armed)
        assertEquals(0.24f, pull.fraction)
        pull.finish(released = true)
        assertEquals(CampusPhase.Entering, pull.phase)
    }

    // 停在校园页：退场拖拽只能从 Campus 发起，高度取布局写入的那份。
    private fun campus(heightPx: Float = 800f) = CampusPullState().apply {
        setViewport(heightPx)
        assertTrue(open())
        arrive()
    }

    @Test
    fun dismissStartsOnCampusAndFollowsFingerOneToOne() {
        val pull = campus()
        assertTrue(pull.beginDismiss(120f))
        assertEquals(CampusPhase.Dismissing, pull.phase)
        assertTrue(pull.showingCampus)
        assertEquals(1f, pull.fraction)
        assertFalse(pull.beginDismiss(120f))

        // 800 高、返回区 120：前半屏按整屏走，后半屏扣掉返回区，和 homeTop 的分段一致。
        pull.dismissBy(140f)
        assertEquals(0.75f, pull.fraction)
        pull.dismissBy(140f)
        assertEquals(0.5f, pull.fraction)
        // 再拖满 400 就把页面从屏幕上缘推出去，进度归零。
        pull.dismissBy(400f)
        assertEquals(0f, pull.fraction)
        pull.dismissBy(100f)
        assertEquals(0f, pull.fraction)

        // 往回拖仍跟手，回到起点就是停稳时的进度。
        pull.dismissBy(-800f)
        assertEquals(1f, pull.fraction)
        assertEquals(CampusPhase.Dismissing, pull.phase)
    }

    @Test
    fun releasePastHalfLeavesOtherwiseRebounds() {
        val far = campus()
        far.beginDismiss(120f)
        far.dismissBy(300f)
        far.endDismiss(velocityY = 0f)
        assertEquals(CampusPhase.Leaving, far.phase)
        assertTrue(far.showingCampus)

        val near = campus()
        near.beginDismiss(120f)
        near.dismissBy(240f)
        assertTrue(near.fraction > 0.5f)
        near.endDismiss(velocityY = 0f)
        assertEquals(CampusPhase.Entering, near.phase)
    }

    @Test
    fun flingOverridesDistanceInBothDirections() {
        val up = campus()
        up.beginDismiss(120f)
        up.dismissBy(40f)
        up.endDismiss(velocityY = -1500f, flingPx = 600f)
        assertEquals(CampusPhase.Leaving, up.phase)

        val down = campus()
        down.beginDismiss(120f)
        down.dismissBy(300f)
        assertTrue(down.fraction < 0.5f)
        down.endDismiss(velocityY = 1500f, flingPx = 600f)
        assertEquals(CampusPhase.Entering, down.phase)

        // 速度没过阈值仍按距离判断。
        val slow = campus()
        slow.beginDismiss(120f)
        slow.dismissBy(300f)
        slow.endDismiss(velocityY = -300f, flingPx = 600f)
        assertEquals(CampusPhase.Leaving, slow.phase)
    }

    @Test
    fun pressWithoutTravelKeepsThePageInteractive() {
        val pull = campus()
        assertTrue(pull.beginDismiss(120f))
        pull.endDismiss(velocityY = -100f, flingPx = 600f)
        assertEquals(CampusPhase.Campus, pull.phase)
        assertEquals(1f, pull.fraction)
    }

    @Test
    fun dismissOnlyAppliesWhileTracking() {
        val home = CampusPullState().apply { setViewport(800f) }
        assertFalse(home.beginDismiss(120f))
        home.dismissBy(200f)
        home.endDismiss(velocityY = -2000f, flingPx = 600f)
        assertEquals(CampusPhase.Home, home.phase)
        assertEquals(0f, home.fraction)

        val pull = campus()
        pull.beginDismiss(120f)
        pull.dismissBy(300f)
        val held = pull.fraction
        pull.endDismiss(velocityY = 0f)
        assertEquals(CampusPhase.Leaving, pull.phase)
        pull.dismissBy(-100f)
        assertEquals(held, pull.fraction)
        pull.endDismiss(velocityY = -2000f, flingPx = 600f)
        assertEquals(CampusPhase.Leaving, pull.phase)
    }

    @Test
    fun backGestureDuringDragEndsTheDismiss() {
        val pull = campus()
        pull.beginDismiss(120f)
        pull.dismissBy(300f)
        pull.close()
        assertEquals(CampusPhase.Leaving, pull.phase)
        pull.endDismiss(velocityY = -2000f, flingPx = 600f)
        val held = pull.fraction
        pull.dismissBy(-100f)
        assertEquals(CampusPhase.Leaving, pull.phase)
        assertEquals(held, pull.fraction)
    }

    @Test
    fun arrivedOnlyFromEnteringAndGrantsDismiss() {
        val pull = gesture()
        pull.pull(192f)
        pull.finish(released = true)
        pull.arrive()
        assertEquals(CampusPhase.Campus, pull.phase)
        assertEquals(1f, pull.fraction)
        assertTrue(pull.beginDismiss(120f))
        assertEquals(CampusPhase.Dismissing, pull.phase)
    }

    @Test
    fun shortWindowClampsTheReturnReserve() {
        val pull = campus(heightPx = 300f)
        assertTrue(pull.beginDismiss(400f))
        pull.dismissBy(150f)
        assertEquals(0f, pull.fraction)
        pull.dismissBy(-50f)
        assertEquals(50f / 300f, pull.fraction)
    }
}
