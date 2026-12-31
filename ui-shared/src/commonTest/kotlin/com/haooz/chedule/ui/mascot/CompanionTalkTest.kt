package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import com.haooz.chedule.data.calendar.ChineseCalendar
import com.haooz.chedule.data.calendar.DailyBriefingResolver
import com.haooz.chedule.data.calendar.SolarTerm
import com.haooz.chedule.data.util.plusDays
import com.haooz.chedule.i18n.AppLanguage
import com.haooz.chedule.i18n.LanguagePref
import com.haooz.chedule.i18n.MascotStr
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.random.Random
import kotlin.test.*

class CompanionTalkTest {
    private val language = AppLanguage.pref
    @AfterTest fun restoreLanguage() = AppLanguage.init(language)

    @Test fun eachDeckShufflesWithoutRepeatingAcrossReopenOrCycleBoundaries() {
        for (lang in LanguagePref.entries.filter { it != LanguagePref.SYSTEM }) {
            AppLanguage.init(lang)
            val stage = MascotStage()
            val decks = listOf(MascotStr.lines, MascotStr.strokeLines, MascotStr.heartLines) +
                Outfit.entries.flatMap { listOf(it.remarks, it.showLines) }
            assertTrue(MascotStr.lines.size >= 64)
            assertEquals(Outfit.entries.size, Outfit.entries.map { it.label() }.toSet().size, lang.name)
            for (deck in decks) {
                val lines = List(deck.size * 3) { stage.talk.pick(deck) }
                assertTrue(lines.none { it.isBlank() || it.contains("%d") || it.contains("%s") })
                assertTrue(lines.zipWithNext().none { (a, b) -> a == b }, "$lang ${lines.first()}")
                for (group in lines.chunked(deck.size)) assertEquals(deck.size, group.toSet().size)
            }
        }
    }

    @Test fun repeatedTapsDoNotEchoTheTimetableOrExposeNamesInGreetings() {
        AppLanguage.init(LanguagePref.ZH)
        val now = LocalDateTime(2027, 3, 3, 9, 45)
        val day = CompanionDay(listOf(Lesson("private-name", 600, 665), Lesson("second", 720, 750)),
            DailyBriefingResolver.resolve(now.date, emptyList()), true)
        val chat = CompanionTalk(Random(42))
        assertFalse("private-name" in chat.greet(day, now))
        val lines = List(36) { chat.chat(day, now, Outfit.Reader) }
        assertTrue("private-name" in lines.first())
        assertTrue(lines.indices.filter { "private-name" in lines[it] }.zipWithNext().all { (a,b) -> b - a >= 12 })
        val facts = day.facts(now).map { it.text() }.toSet()
        assertTrue(lines.indices.filter { lines[it] in facts }.zipWithNext().all { (a,b) -> b - a >= 4 })
        val free = day.copy(lessons = emptyList())
        val blank = List(32) { chat.chat(free, now, Outfit.Plain) }
        val replies = blank.filter { line -> MascotStr.freeLines.any { it() == line } }
        assertEquals(3, replies.size)
        assertEquals(3, replies.toSet().size)
        assertTrue(day.copy(complete = false).facts(now).none { it.text() in facts })
        val overlap = day.copy(lessons = day.lessons + Lesson("overlap", 573, 680))
        assertFalse(overlap.facts(now).any { it.template == MascotStr.between || it.template == MascotStr.gap })
    }

    @Test fun everyCostumeIsReachableAndSharedLooksKeepSeparatePerformances() {
        val reached = mutableSetOf<Outfit>()
        for (i in 0..730) {
            val date = LocalDate(2026, 1, 1).plusDays(i.toLong())
            val outfit = seasonalOutfit(date)
            reached.add(outfit)
            assertEquals(outfit != Outfit.Plain, showKey(date, outfit) != null)
        }
        assertEquals(Outfit.entries.toSet(), reached)
        assertEquals(Outfit.Solstice, seasonalOutfit(assertNotNull(ChineseCalendar.solarTermDate(2027, SolarTerm.DONGZHI))))
        assertEquals(Outfit.Rain, seasonalOutfit(assertNotNull(ChineseCalendar.solarTermDate(2027, SolarTerm.GUYU))))
        assertEquals(Outfit.Midnight, seasonalOutfit(LocalDate(2026,12,31)))
        assertEquals(Outfit.Reindeer, seasonalOutfit(LocalDate(2026,12,24)))
        assertEquals(Outfit.Rabbit, seasonalOutfit(LocalDate(2025,10,6)))
        val flowers = LocalDate(2027, 3, 8)
        val mother = LocalDate(2027, 5, 9)
        assertEquals(Outfit.Blossom, seasonalOutfit(mother))
        assertNotEquals(showKey(flowers, seasonalOutfit(flowers)), showKey(mother, seasonalOutfit(mother)))
    }

    @Test fun smallStrokesStayGentleAndEachToyRequiresTheRightTargets() {
        val talk = CompanionTalk(Random(9))
        assertEquals(PetGesture.Play, releaseGesture(Offset(70f, 14f)))
        assertEquals(PetGesture.Stroke, releaseGesture(Offset(54f, 0f)))
        assertEquals(PetGesture.Pull, releaseGesture(Offset(68f, 85f)))
        val ball = CornerRound(CornerToy.Ball, talk)
        val slots = List(3) {
            val i = ball.ballSlot
            assertTrue(ball.hit(i))
            assertFalse(ball.hit(i))
            i
        }
        assertEquals(3, slots.toSet().size)
        assertTrue(ball.finished && ball.correct)
        val bubbles = CornerRound(CornerToy.Bubbles, talk)
        for (i in listOf(3, 1, 2, 0)) {
            assertTrue(bubbles.hit(i))
            assertFalse(bubbles.hit(i))
        }
        assertTrue(bubbles.finished && bubbles.correct)
        for (right in listOf(false,true)) {
            val star = CornerRound(CornerToy.Star, talk)
            assertFalse(star.hit(star.star))
            star.hideStar()
            assertTrue(star.hit(if (right) star.star else (star.star + 1) % 3))
            assertTrue(star.finished)
            assertEquals(right, star.correct)
            assertFalse(star.hit(star.star))
        }
    }
}
