package com.haooz.chedule.ui.mascot

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.*

class MascotRulesTest {
    @Test fun countdownOnlyOnLastTenSeconds() {
        fun count(second: Int) = festival(LocalDateTime(2026, 12, 31, 23, 59, second)).countdown
        assertEquals(0, count(49))
        assertEquals(10, count(50))
        assertEquals(1, count(59))
        assertEquals(0, festival(LocalDateTime(2026, 12, 30, 23, 59, 51)).countdown)
    }

    @Test fun oncePerYearWithLateArrivalAndClockRollback() {
        fun plays(year: Int, day: Int, last: Int): Boolean {
            val date = LocalDate(year, 1, day)
            return shouldPerform(date, showKey(date, seasonalOutfit(date)), last, motion = true)
        }
        assertTrue(plays(2027, 1, 0))
        assertTrue(plays(2027, 3, 2026))
        assertFalse(plays(2027, 2, 2027))
        assertFalse(plays(2027, 4, 2026))
        assertFalse(plays(2027, 1, 2028))
        assertTrue(plays(2028, 1, 2027))
    }

    @Test fun overlappingClassesAndBoundaryMinutes() {
        val ranges = listOf(540 to 580, 575 to 610, 660 to 690)
        assertEquals(Rhythm.Normal, rhythm(529, ranges))
        assertEquals(Rhythm.Soon, rhythm(530, ranges))
        assertEquals(Rhythm.Class, rhythm(540, ranges))
        assertEquals(Rhythm.Class, rhythm(574, ranges))
        assertEquals(Rhythm.Class, rhythm(580, ranges))
        assertEquals(Rhythm.Normal, rhythm(610, ranges))
        assertEquals(Rhythm.Done, rhythm(690, ranges))
        assertEquals(Rhythm.Normal, rhythm(720, emptyList()))
    }

    @Test fun proactiveBudgetAndCooldown() {
        val sixHours = 21_600_000L
        assertTrue(canGreet(0, 1, 0))
        assertFalse(canGreet(1, sixHours, 1))
        assertTrue(canGreet(1, sixHours + 1, 1))
        assertFalse(canGreet(1, sixHours * 2, 2))
        assertFalse(canGreet(2000, 1000, 0))
    }
}
