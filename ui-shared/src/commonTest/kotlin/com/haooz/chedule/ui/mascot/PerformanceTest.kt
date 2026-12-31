package com.haooz.chedule.ui.mascot

import androidx.compose.ui.geometry.Offset
import com.haooz.chedule.data.calendar.ChineseCalendar
import com.haooz.chedule.data.util.minusDays
import com.haooz.chedule.data.util.plusDays
import kotlinx.datetime.LocalDate
import kotlin.math.abs
import kotlin.test.*

class PerformanceTest {
    @Test fun windowsShareOneOpeningButSeparateFestivalsHaveSeparateKeys() {
        fun key(day: LocalDate) = showKey(day, seasonalOutfit(day))
        val spring = assertNotNull(ChineseCalendar.lunarNewYearDate(2027))
        assertEquals("spring", key(spring))
        assertEquals(key(spring), key(spring.plusDays(6)))
        assertEquals("lunar_eve", key(spring.minusDays(1)))
        assertEquals("lantern", key(spring.plusDays(14)))
        assertNotEquals(key(LocalDate(2026,12,31)), key(LocalDate(2027,1,1)))
        assertEquals("last_year", key(LocalDate(2027,1,3)))
        assertNotEquals(key(LocalDate(2026,12,24)), key(LocalDate(2026,12,25)))
        assertEquals(key(LocalDate(2026,12,25)), key(LocalDate(2026,12,26)))
        assertNull(key(LocalDate(2027,1,4)))
        val day = LocalDate(2025,10,6)
        assertTrue(shouldPerform(day,key(day),2024,true))
        assertFalse(shouldPerform(day,key(day),2025,true))
        assertFalse(shouldPerform(day,key(day),2026,true))
        assertFalse(shouldPerform(day,key(day),0,false))
    }

    @Test fun dragDirectionsStayDistinct() {
        assertEquals(PetGesture.Stroke, releaseGesture(Offset(42f,-30f)))
        assertEquals(PetGesture.Stroke, releaseGesture(Offset(0f,15f)))
        assertEquals(PetGesture.Toss, releaseGesture(Offset(-10f,-43f)))
        assertEquals(PetGesture.Pull, releaseGesture(Offset(8f,42f)))
    }

    @Test fun eachCharacterHasItsOwnContinuousTrack() {
        val paths = Outfit.entries.map { character ->
            val poses = (0..180).map { character.pose(it / 180f) }
            for ((prev, next) in poses.zipWithNext()) {
                assertTrue(abs(next.x - prev.x) < .06f && abs(next.y - prev.y) < .06f, character.name)
                assertTrue(abs(next.x) <= .58f && abs(next.y) <= .25f)
            }
            assertTrue(poses.map { it.mood }.distinct().size > 1)
            poses.map { it.x to it.y }
        }
        assertEquals(Outfit.entries.size, paths.distinct().size)
        assertTrue(Outfit.Rabbit.pose(.63f).y < Outfit.Rabbit.pose(.25f).y)
        assertTrue(Outfit.Wizard.pose(.72f).prop.x > Outfit.Wizard.pose(.42f).prop.x)
        assertTrue(Outfit.Graduate.pose(.55f).prop.y < Outfit.Graduate.pose(.55f).y - .3f)
    }
}
