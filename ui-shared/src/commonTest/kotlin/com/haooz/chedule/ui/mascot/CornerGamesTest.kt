package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import com.haooz.chedule.i18n.AppLanguage
import com.haooz.chedule.i18n.LanguagePref
import com.haooz.chedule.i18n.MascotChatStr
import kotlin.random.Random
import kotlin.test.*

class CornerGamesTest {
    private val before = AppLanguage.pref
    @AfterTest fun reset() = AppLanguage.init(before)

    @Test fun drawsExhaustARoundBeforeRepeatingAcrossPageChanges() {
        for (seed in 0..16) {
            val queue = CornerGames(Random(seed))
            var last: CornerToy? = null
            repeat(16) {
                val draws = List(CornerToy.entries.size) { queue.draw() }
                assertEquals(CornerToy.entries.toSet(), draws.toSet())
                assertNotEquals(last, draws.first())
                last = draws.last()
            }
            assertEquals(CornerToy.Garden, queue.draw(CornerToy.Garden))
            assertNotEquals(CornerToy.Garden, queue.draw())
        }
    }

    @Test fun everyGameCanFinishInEveryLanguageEvenAfterAnIncorrectMove() {
        for (language in LanguagePref.entries.filter { it != LanguagePref.SYSTEM }) {
            AppLanguage.init(language)
            val talk = CompanionTalk(Random(21))
            fun verify(text: String) {
                assertTrue(text.isNotBlank() && "%s" !in text && "%d" !in text, text)
            }
            for (hint in MascotChatStr.hints) {
                assertFalse(Regex("三种|三種|three games|三つの遊び|[0-9]").containsMatchIn(hint()))
            }
            for (toy in CornerToy.entries) for (seed in 0 until 24) {
                val round = CornerRound(toy, talk, Random(seed))
                verify(toy.title())
                verify(round.prompt())
                assertFalse(round.hit(-1))
                assertFalse(round.hit(toy.slots))
                assertEquals(0, round.attempts)
                repeat(toy.slots) { verify(round.label(it)) }
                when (toy) {
                    CornerToy.Snack -> {
                        assertTrue(round.hit((round.star + 1) % 3))
                        assertTrue(round.missed)
                        assertFalse(round.finished)
                        verify(round.prompt())
                        assertTrue(round.hit(round.star))
                    }
                    CornerToy.Echo -> {
                        for (i in round.order) {
                            round.signal(i)
                            verify(round.label(i))
                            assertFalse(round.hit(i))
                        }
                        assertEquals(0, round.attempts)
                        round.invite()
                        verify(round.instruction)
                        assertTrue(round.hit(round.order.last()))
                        assertTrue(round.missed)
                        verify(round.prompt())
                        assertEquals(0, round.hits)
                        for (i in round.order) {
                            assertTrue(round.hit(i))
                            assertFalse(round.hit(i))
                        }
                    }
                    CornerToy.Pond -> {
                        assertFalse(round.hit(0))
                        assertTrue(round.hit(1))
                        assertTrue(round.missed)
                        verify(round.prompt())
                        round.invite()
                        assertFalse(round.missed)
                        verify(round.prompt())
                        assertTrue(round.hit(1))
                    }
                    CornerToy.Garden, CornerToy.Bubbles -> {
                        if (toy == CornerToy.Garden) assertFalse(round.hit(round.flowerPot))
                        for (i in (0 until toy.slots).shuffled(Random(seed))) {
                            if (toy == CornerToy.Garden && i == round.flowerPot) continue
                            verify(round.prompt())
                            assertTrue(round.hit(i))
                            assertFalse(round.hit(i))
                        }
                    }
                    CornerToy.Ball -> repeat(3) {
                        verify(round.prompt())
                        assertTrue(round.hit(round.ballSlot))
                    }
                    CornerToy.Star -> {
                        assertFalse(round.hit(round.star))
                        round.hideStar()
                        verify(round.prompt())
                        assertTrue(round.hit(round.star))
                    }
                }
                assertTrue(round.finished && round.correct && !round.missed, "$language $toy $seed")
                val attempts = round.attempts
                repeat(toy.slots) { assertFalse(round.hit(it)) }
                assertEquals(attempts, round.attempts)
                verify(round.result(talk))
            }
        }
    }

    @Test fun fastBubbleSwipesCoverTheSegmentWithoutPoppingOtherRows() {
        val a = Offset.Zero
        val b = Offset(174f, 3f)
        repeat(4) { i ->
            val at = Offset(i * 54f, 0f)
            assertTrue(sweptOver(a, b, at, 24f))
            assertTrue(sweptOver(b, a, at, 24f))
            assertFalse(sweptOver(a, b, at + Offset(0f, 31f), 24f))
        }
        assertTrue(sweptOver(a, a, a, 24f))
        assertFalse(sweptOver(a, a, b, 24f))
        assertFalse(sweptOver(a, b, Offset(230f, 0f), 24f))
    }
}
