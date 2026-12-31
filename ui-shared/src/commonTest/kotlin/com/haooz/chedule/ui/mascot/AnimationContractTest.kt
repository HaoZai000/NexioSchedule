package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.math.*
import kotlin.test.*

class AnimationContractTest {
    @Test fun nearbyTabAnchorsGiveThePetRoomToHopWithoutCoveringTheTitle() {
        val today = Rect(Offset(29f, 109f), 20f)
        val week = Rect(Offset(25f, 112f), 18f)
        for (i in 0..64) {
            val p = i / 64f
            val forward = tabFlightFrame(today, week, 0, p, SmallPose())
            val back = tabFlightFrame(week, today, 1, p, SmallPose())
            assertTrue((forward.at - back.at).getDistance() < .001f)
            assertTrue(forward.at.x >= 24 && forward.at.x < 36)
            assertTrue(forward.at.y - forward.side * .57f > 78)
            if (i == 32) {
                assertTrue(forward.at.x > today.center.x)
                assertTrue(forward.at.y < today.center.y)
            }
        }
    }

    @Test fun tabFlightTracksThePagerEvenIfItChangesDirection() {
        val week = Rect(Offset(25f, 112f), 18f)
        val today = Rect(Offset(305f, 194f), 27f)
        val pose = reactionPose(Mood.Curious, .52f)
        assertEquals(pose, tabFlightFrame(week, today, 1, 1f, pose).body)
        for (i in -4..104) {
            val position = i / 100f
            val there = tabFlightFrame(today, week, 0, position, pose)
            val back = tabFlightFrame(week, today, 1, position, pose)
            val f = position.coerceIn(0f, 1f)
            assertEquals(mix(today.center.x, week.center.x, f), there.at.x, .001f)
            assertEquals(mix(today.width, week.width, f), there.side, .001f)
            assertTrue((there.at - back.at).getDistance() < .001f)
            assertTrue(there.at.y <= mix(today.center.y, week.center.y, f) + .001f)
        }
    }

    @Test fun interruptedGreetingKeepsItsPoseAndLandsOnEitherEdge() {
        val source = Rect(Offset(180f, 163f), 52f)
        for (target in listOf(Rect(Offset(18f, 107f), 18f), Rect(Offset(317f, 156f), 23f))) {
            for (initial in listOf(welcomePose(.537f, true), reactionPose(Mood.Proud, .57f))) {
                var last = flightFrame(source, target, 0f, initial)
                assertEquals(source.center, last.at)
                assertEquals(initial, last.body)
                for (i in 1..120) {
                    val frame = flightFrame(source, target, i / 120f, initial)
                    assertTrue(frame.at.y > frame.side * .5f)
                    assertTrue(frame.side in target.width - .01f..source.width + .01f)
                    assertTrue((last.at - frame.at).getDistance() < 5f)
                    last = frame
                }
                assertTrue((last.at - target.center).getDistance() < .01f)
                assertEquals(target.width, last.side, .01f)
                assertEquals(0f, last.body.squash, .001f)
            }
        }
    }

    @Test fun rapidTapNeverRewindsThePreviousFlip() {
        val end = SmallPose(tilt = -8f)
        val transition = SmallPose(tilt = 348f).towards(end, .5f)
        assertEquals(350f, transition.tilt, .001f)
        for (mood in Mood.entries) {
            for (i in 0..120) {
                val pose = reactionPose(mood, i / 120f)
                assertTrue(abs(pose.lift) <= .16f)
                assertTrue(abs(pose.squash) <= .16f)
                assertTrue(pose.shine in 0f..1f)
            }
            assertEquals(SmallPose(), reactionPose(mood, 1f))
        }
    }

    @Test fun fittingCanBeInterruptedWithoutFlashingAnEntireHat() {
        val start = Fitting(Outfit.Rabbit)
        assertEquals(start, fit(start, Outfit.Party, 0f))
        assertEquals(0f, fit(start, Outfit.Party, .32f).scale, .001f)
        for (i in 0..60) {
            val first = fit(start, Outfit.Party, i / 60f)
            val next = fit(first, Outfit.Santa, 0f)
            assertEquals(first, next)
            assertTrue(first.scale in 0f..1.08f)
        }
        assertEquals(Fitting(Outfit.Party), fit(start, Outfit.Party, 1f))
    }

    @Test fun throwStartsAtTheFingerAndReturnsOnlyToItsOriginalSeat() {
        val size = Size(360f, 780f)
        val home = Offset(18f, 121f)
        val warp = dragWarp(Offset(62f, -97f), home, size.width, 36f, 72f)
        val farLeft = dragWarp(Offset(-120f, 0f), home, size.width, 36f, 72f)
        assertTrue(home.x + farLeft.offset.x >= 36f * .4f - .001f)
        assertTrue(warp.offset.y < -22f)
        for (outfit in Outfit.entries) {
            val begin = showFrame(outfit, 0f, size.centerPoint(), 198f, home, 36f, warp)
            assertEquals(home + warp.offset, begin.at)
            assertEquals(36f, begin.side)
            val end = showFrame(outfit, 1f, size.centerPoint(), 198f, home, 36f, warp)
            assertEquals(home, end.at)
            assertEquals(36f, end.side)
            assertEquals(0f, end.fade)
        }
    }

    @Test fun fireworksLaunchFromActualHatAndRemainInsideTheFrame() {
        for (size in listOf(Size(233f, 158f), Size(342f, 112f), Size(360f, 780f), Size(920f, 311f))) {
            val h = minOf(size.width * .55f, size.height * .927f, 204f)
            for (i in 0..2) {
                val t = .086f + .27f * i
                val frame = showFrame(Outfit.Party, .14f + .72f * t, size.centerPoint(), h,
                    if (size.height < 200f) null else Offset(18f, 128f), 36f, DragWarp())
                val burst = newYearBurst(i, size, frame.stage, h)
                val pom = frame.stage + frame.pose.attachment(418f, 78f) * h
                assertTrue((burst.start - pom).getDistance() < .01f)
                assertTrue(burst.end.y >= burst.radius)
                assertTrue(burst.end.x in burst.radius..(size.width - burst.radius))
                for (j in 0..60) {
                    val p = burst.rocket(j / 60f)
                    assertTrue(p.x in 0f..size.width && p.y in 0f..size.height, "at $p for $size")
                }
            }
        }
    }

    @Test fun castReleasesFromTheWandAndDoesNotSnapBackWithRecoil() {
        val release = Outfit.Wizard.pose(.42f)
        assertEquals(release.wandTip(.42f), release.prop)
        assertTrue((Outfit.Wizard.pose(.42001f).prop - release.prop).getDistance() < .0002f)
        val flight = Outfit.Wizard.pose(.541f)
        assertTrue((flight.prop - flight.wandTip(.541f)).getDistance() > .129f)
        assertEquals(Offset(.393f, -.092f).x, Outfit.Wizard.pose(.75f).prop.x, .001f)
    }

    @Test fun moonLightsWhenReachedByTheSecondLeap() {
        fun gap(t: Float): Float {
            val pose = Outfit.Rabbit.pose(t)
            val angle = earBend(1, pose.sway) * TURN / 360f
            val base = earBase(1)
            val ear = pose.attachment(base.x + sin(angle) * EAR_LENGTH, base.y - cos(angle) * EAR_LENGTH)
            return (ear - pose.prop).getDistance() - moonRadius(t) - EAR_RADIUS * ACTOR / 880f
        }
        assertTrue((120..380).minOf { gap(it / 1000f) } > .01f)
        val contact = (480..780).minBy { gap(it / 1000f) }
        val distance = gap(contact / 1000f)
        assertTrue(contact in 657..685 && distance in -.014f.. .004f, "contact at $contact gap $distance")
    }

    @Test fun countdownAccentsLastThreeSecondsWithoutLeakingAJumpAcrossMidnight() {
        val early = assertNotNull(countdownPose(5, .41f))
        val final = assertNotNull(countdownPose(3, .41f))
        assertTrue(final.lift > 1.5f * early.lift)
        assertEquals(Mood.Stars, final.mood)
        assertNull(countdownPose(0, .37f))
        assertNull(countdownPose(1, 1f))
    }

    private fun Size.centerPoint() = Offset(width * .5f, height * .5f)
}
