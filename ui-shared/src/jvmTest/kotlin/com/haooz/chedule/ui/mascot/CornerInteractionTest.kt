package com.haooz.chedule.ui.mascot

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.Bitmap
import kotlin.random.Random
import kotlin.test.*

class CornerInteractionTest {
    private class Game(toy: CornerToy, seed: Int, val motion: Boolean) : AutoCloseable {
        val round = CornerRound(toy, CompanionTalk(), Random(seed))
        var finished = 0
        var courseClicks = 0
        val home = Offset(29f, 108f)
        private var clock = 0L
        private val scene = ImageComposeScene(320, 270, density = Density(1f)) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null) { courseClicks++ })
                CornerToys(round, home, motion, { if (it) finished++ }, {})
            }
        }
        init { settle() }
        fun at(i: Int) = Offset(82f + i * 54f, 108f)
        fun frame() = scene.render(clock.also { clock += 16_000_000L })
        fun settle() {
            repeat(3) { frame().close() }
            clock += 720_000_000L
            repeat(2) { frame().close() }
        }
        private fun touch(kind: PointerEventType, at: Offset) =
            scene.sendPointerEvent(kind, at, type = PointerType.Touch)
        fun drag(from: Offset, to: Offset) {
            touch(PointerEventType.Press, from)
            touch(PointerEventType.Move, from + (to - from) * .56f)
            frame().close()
            touch(PointerEventType.Move, to)
            frame().close()
            touch(PointerEventType.Release, to)
            settle()
        }
        fun tap(at: Offset) {
            touch(PointerEventType.Press, at)
            touch(PointerEventType.Release, at)
            settle()
        }
        override fun close() = scene.close()
    }

    @Test fun tapAndDragFeedTheMascotWithoutCountingANearMiss() {
        for (motion in listOf(false, true)) for (seed in 0..4) Game(CornerToy.Snack, seed, motion).use { game ->
            val round = game.round
            val food = game.at(round.star)
            game.drag(food, food + Offset(20f, 81f))
            assertEquals(0, round.attempts)
            game.tap(game.at((round.star + 1) % 3))
            assertTrue(round.missed)
            assertEquals(0, game.finished)
            if (seed % 2 == 0) game.drag(food, game.home) else game.tap(food)
            assertEquals(1, game.finished, "food at $food, motion $motion")
            assertFalse(round.approaching)
            assertEquals(0, game.courseClicks)
        }
    }

    @Test fun waterCanBePouredFromEitherSideAndSpentDropsReleaseThePage() {
        val sides = mutableSetOf<Int>()
        for (seed in 0..9) Game(CornerToy.Garden, seed, true).use { game ->
            val round = game.round
            val pot = round.flowerPot
            sides.add(pot)
            val drops = (0..3).filter { it != pot }
            game.drag(game.at(drops.first()), game.at(pot))
            assertEquals(1, round.hits, "pot $pot seed $seed")
            game.tap(game.at(drops.first()))
            assertEquals(1, game.courseClicks)
            game.tap(game.at(drops[1]))
            game.drag(game.at(drops.last()), game.at(pot))
            assertEquals(1, game.finished)
        }
        assertEquals(setOf(0, 3), sides)
    }

    @Test fun aSingleFastStrokePopsAllBubblesInEitherDirection() {
        for (i in listOf(0, 3)) Game(CornerToy.Bubbles, i, true).use { game ->
            game.drag(game.at(i), game.at(3 - i))
            assertEquals(4, game.round.hits)
            assertEquals(1, game.finished)
            assertEquals(0, game.courseClicks)
            game.tap(game.at(i))
            assertEquals(1, game.courseClicks)
        }
    }

    @Test fun reducedMotionHasNoTimedBarrierOrColorOnlyClues() {
        Game(CornerToy.Echo, 11, false).use { game ->
            assertTrue(game.round.ready)
            assertEquals(game.round.instruction, game.round.prompt())
            for (i in game.round.order) game.tap(game.at(i))
            assertEquals(1, game.finished)
        }
        Game(CornerToy.Pond, 9, false).use { game ->
            assertTrue(game.round.ready)
            game.tap(game.at(1))
            assertEquals(1, game.finished)
        }
    }

    @Test fun tappingDuringTheDemonstrationDoesNotOpenTheCourseUnderneath() {
        for (toy in listOf(CornerToy.Echo, CornerToy.Star)) Game(toy, 14, true).use { game ->
            val round = game.round
            game.tap(game.at(0))
            assertEquals(0, round.attempts)
            assertEquals(0, game.courseClicks)
            if (toy == CornerToy.Star) {
                round.hideStar()
                game.settle()
                game.tap(game.at(round.star))
            } else {
                round.invite()
                game.settle()
                game.tap(game.at(round.order.last()))
                assertTrue(round.missed)
                round.order.forEach { game.tap(game.at(it)) }
            }
            assertTrue(round.finished && round.correct)
            assertEquals(1, game.finished)
            assertEquals(0, game.courseClicks)
        }
    }

    @Test fun thePropsStayAboveTheSpeechCapsuleAndAwayFromTheWindowEdge() {
        for (toy in CornerToy.entries) Game(toy, 17, true).use { game ->
            game.frame().use { image ->
                Bitmap.makeFromImage(image).use { b ->
                    var ink = 0
                    for (y in 0 until b.height step 2) for (x in 0 until b.width step 2) {
                        if (b.getColor(x,y) ushr 24 < 24) continue
                        assertTrue(x > 4 && x < 316 && y in 40..135, "$toy at $x, $y")
                        ink++
                    }
                    assertTrue(ink > 86, "$toy $ink")
                }
            }
        }
    }
}
