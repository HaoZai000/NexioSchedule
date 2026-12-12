package com.haooz.chedule.data.model

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CampusTermTest {
    @Test
    fun termsFollowCalendarBoundariesAndUseTheStartingYear() {
        val spring = CampusTerm(2026, CampusTerm.Season.SpringSummer)
        val autumn = CampusTerm(2026, CampusTerm.Season.AutumnWinter)
        assertEquals(spring, CampusTerm.of(LocalDate(2026, 2, 1)))
        assertEquals(spring, CampusTerm.of(LocalDate(2026, 7, 31)))
        assertEquals(autumn, CampusTerm.of(LocalDate(2026, 8, 1)))
        assertEquals(autumn, CampusTerm.of(LocalDate(2026, 12, 31)))
        assertEquals(autumn, CampusTerm.of(LocalDate(2027, 1, 1)))
        assertEquals(autumn, CampusTerm.of(LocalDate(2027, 1, 31)))
        assertTrue(spring < autumn)
        assertTrue(autumn < CampusTerm.of(LocalDate(2027, 2, 1)))
        assertEquals(CampusTerm(2028, CampusTerm.Season.SpringSummer), CampusTerm.of(LocalDate(2028, 2, 29)))
    }
}
