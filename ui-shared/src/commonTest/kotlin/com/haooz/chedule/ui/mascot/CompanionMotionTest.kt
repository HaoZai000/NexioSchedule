package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.test.*

class CompanionMotionTest {
    @Test fun returnHomeTakesPriorityOverFastPaging() {
        assertEquals(LittlePlay.Page, landing(false, 2))
        assertEquals(LittlePlay.Flurry, landing(false, 3))
        assertEquals(LittlePlay.Home, landing(true, 4))
        assertTrue(LittlePlay.Home.frame(.34f).lift > LittlePlay.Page.frame(.34f).lift)
    }

    @Test fun cancellingOrCompletingTheDragReleasesTheLean() {
        for (i in 0..120) {
            val p = i / 100f
            val forward = pageLean(p)
            val backward = pageLean(-p)
            assertTrue(abs(forward.gaze + backward.gaze) < .001f)
            assertTrue(abs(forward.tilt + backward.tilt) < .001f)
            assertEquals(forward.squash, backward.squash)
            if (i == 0 || i >= 100) {
                assertNull(forward.mood)
                assertTrue(abs(forward.tilt) + abs(forward.gaze) + abs(forward.squash) < .001f)
            }
        }
        assertEquals(Mood.Curious, pageLean(.35f).mood)
    }

    @Test fun petsCompressWhileScrollAndTapAreFollowedAtADistance() {
        val center = Offset(18f,110f)
        fun follow(start: Offset, point: Offset) = followFinger(start, point, center, 48f, 1f)
        val press = follow(center, center)
        assertTrue(press.squash > .1f)
        val far = Offset(250f, 400f)
        assertTrue(follow(far, far).gaze > 0)
        assertEquals(0f, follow(far, far).squash)
        assertTrue(follow(far, far + Offset(0f,120f)).lift < 0)
        assertTrue(follow(far, far - Offset(0f,120f)).lift > 0)
    }

    @Test fun classIsQuietNightsAreSleepyAndNoActRepeats() {
        assertTrue(idleChoices(Mood.Serious, null).isEmpty())
        val night = listOf(LittlePlay.Dream, LittlePlay.Stretch)
        assertEquals(night, idleChoices(Mood.Sleep, null))
        assertEquals(night, idleChoices(Mood.Drowsy, null))
        assertEquals(5, idleChoices(Mood.Awake, null).size)
        for (mood in Mood.entries) for (last in LittlePlay.entries) {
            assertFalse(last in idleChoices(mood, last))
        }
    }

    @Test fun everyActionIsBoundedAndReturnsToRest() {
        for (act in LittlePlay.entries) {
            assertEquals(SmallPose(), act.frame(0f))
            assertEquals(SmallPose(), act.frame(1f))
            for (i in 1..99) {
                val p = act.frame(i / 100f)
                assertTrue(abs(p.lift) <= .2f && abs(p.squash) <= .2f && abs(p.tilt) <= 20f, act.name)
                assertTrue(abs(p.prop.x) <= .51f && abs(p.prop.y) <= .71f)
                assertTrue(abs(p.gaze) <= 1.1f && abs(p.gazeY) <= 1.1f)
            }
        }
    }
}
