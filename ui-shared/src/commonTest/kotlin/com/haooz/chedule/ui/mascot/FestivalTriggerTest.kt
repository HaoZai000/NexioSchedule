package com.haooz.chedule.ui.mascot

import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import com.haooz.chedule.data.util.plusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.*

class FestivalTriggerTest {
    // 独立的月日样本，避免拿产品里的日期算法验证自己。农历及节气取香港天文台各年对照表。
    // https://www.hko.gov.hk/tc/gts/time/conversion.htm
    private class CalendarYear(
        val year: Int, val spring: Int, val lantern: Int, val dragon: Int, val qixi: Int,
        val moon: Int, val ninth: Int, val rain: Int, val winter: Int, val mother: Int, val thanks: Int,
    )

    private val calendars = listOf(
        CalendarYear(2025,  129,  212,  531,  829, 1006, 1029,  420, 1221,  511, 1127),
        CalendarYear(2026,  217,  303,  619,  819,  925, 1018,  420, 1222,  510, 1126),
        CalendarYear(2027,  206,  220,  609,  808,  915, 1008,  420, 1222,  509, 1125),
        CalendarYear(2028,  126,  209,  528,  826, 1003, 1026,  419, 1221,  514, 1123),
        CalendarYear(2029,  213,  227,  616,  816,  922, 1016,  420, 1221,  513, 1122),
        CalendarYear(2030,  203,  217,  605,  805,  912, 1005,  420, 1222,  512, 1128),
        CalendarYear(2031,  123,  206,  624,  824, 1001, 1024,  420, 1222,  511, 1127),
        CalendarYear(2032,  211,  225,  612,  812,  919, 1012,  419, 1221,  509, 1125),
        CalendarYear(2033,  131,  214,  601,  801,  908, 1001,  420, 1221,  508, 1124),
        CalendarYear(2034,  219,  305,  620,  820,  927, 1020,  420, 1222,  514, 1123),
        CalendarYear(2035,  208,  222,  610,  810,  916, 1009,  420, 1222,  513, 1122),
    )

    private fun CalendarYear.expected() = buildMap {
        fun putDays(mmdd: Int, outfit: Outfit, days: Int = 1) {
            val start = LocalDate(year, mmdd / 100, mmdd % 100)
            repeat(days) { put(start.plusDays(it.toLong()), outfit) }
        }
        putDays(101, Outfit.Party, 3)
        putDays(spring, Outfit.Fortune, 7)
        putDays(214, Outfit.Cupid)
        putDays(308, Outfit.Blossom)
        putDays(312, Outfit.Sprout)
        putDays(401, Outfit.Jester)
        putDays(rain, Outfit.Rain)
        putDays(423, Outfit.Reader)
        putDays(501, Outfit.Builder)
        putDays(mother, Outfit.Blossom)
        putDays(601, Outfit.Pinwheel)
        putDays(624, Outfit.Graduate, 7)
        putDays(910, Outfit.Reader)
        putDays(1001, Outfit.Voyager, 7)
        putDays(1031, Outfit.Wizard)
        putDays(thanks, Outfit.Harvest)
        putDays(winter, Outfit.Solstice)
        putDays(1224, Outfit.Reindeer)
        putDays(1225, Outfit.Santa, 2)
        putDays(1231, Outfit.Midnight)
        // 除夕、初一及单日农历节日优先。同月的其他节日不会覆盖掉它们。
        put(LocalDate(year, spring / 100, spring % 100).plusDays(-1), Outfit.Lion)
        putDays(spring, Outfit.Fortune)
        putDays(lantern, Outfit.Lantern)
        putDays(dragon, Outfit.Bamboo)
        putDays(qixi, Outfit.Magpie)
        putDays(moon, Outfit.Rabbit)
        putDays(ninth, Outfit.Harvest)
    }

    @Test fun eachDayMatchesTheIndependentCalendarIncludingOrdinaryDays() {
        for (calendar in calendars) {
            val expected = calendar.expected()
            var date = LocalDate(calendar.year, 1, 1)
            while (date.year == calendar.year) {
                assertEquals(expected[date] ?: Outfit.Plain, dailyCostume(date).outfit, date.toString())
                date = date.plusDays(1)
            }
        }
    }

    @Test fun allLooksIn2027AndExactlyOneOpeningPerOccasion() {
        val calendar = calendars.single { it.year == 2027 }
        val expected = calendar.expected()
        val store = InMemoryKeyValueStore()
        val openings = mutableListOf<Outfit>()
        var day = LocalDate(2027, 1, 1)
        while (day.year == 2027) {
            val now = LocalDateTime(day, LocalTime(8, 0))
            val costume = dailyCostume(day)
            assertNull(costume.opening(now, store, motion = false))
            val opening = costume.opening(now, store, motion = true)
            assertEquals(day in expected && expected[day] != expected[day.plusDays(-1)], opening != null, day.toString())
            opening?.start(now, store) { openings += costume.outfit }
            assertNull(costume.opening(now, store, motion = true))
            day = day.plusDays(1)
        }
        assertEquals(Outfit.entries.toSet(), openings.toSet() + Outfit.Plain)
        assertEquals(26, openings.size)
    }

    @Test fun midnightAndNewYearsEveHaveIndependentOpenings() {
        val store = InMemoryKeyValueStore()
        val eve = LocalDateTime(2026, 12, 31, 22, 0)
        val midnight = LocalDateTime(2027, 1, 1, 0, 0)
        val automatic = dailyCostume(eve.date)
        assertEquals(Outfit.Midnight, automatic.outfit)
        assertNotNull(automatic.opening(eve, store, true)).start(eve, store) {}
        val next = dailyCostume(midnight.date)
        assertEquals(Outfit.Party, next.outfit)
        val opening = assertNotNull(next.opening(midnight, store, true))
        assertEquals(0L, opening.waitMillis)
        opening.start(midnight, store) {}
        assertEquals(2026, store.getInt("eve", 0))
        assertEquals(2027, store.getInt("last_year", 0))
    }

    @Test fun cancelledOrStaleOpeningNeverClaimsASecondShow() {
        val store = InMemoryKeyValueStore()
        val first = LocalDateTime(2027, 2, 6, 10, 15)
        val next = LocalDateTime(2027, 2, 7, 10, 15)
        val costume = dailyCostume(first.date)
        val cancelled = assertNotNull(costume.opening(first, store, true))
        cancelled.start(next, store) { fail("expired") }
        assertTrue(store.all().isEmpty())
        val late = dailyCostume(next.date)
        val left = assertNotNull(late.opening(next, store, true))
        val right = assertNotNull(late.opening(next, store, true))
        var performances = 0
        left.start(next, store) { performances++ }
        right.start(next, store) { performances++ }
        assertEquals(1, performances)
        assertNull(late.opening(next, store, true))
    }

    @Test fun clockAlignsToTheNextSecondAndProtectsTheWholeCountdown() {
        val store = InMemoryKeyValueStore()
        fun at(second: Int, ms: Int = 0) = LocalDateTime(2026, 12, 31, 23, 59, second, ms * 1_000_000)
        val costume = dailyCostume(at(0).date)
        assertEquals(50_000L, nextMascotTickMillis(at(0)))
        assertEquals(1L, nextMascotTickMillis(at(49, 999)))
        val early = assertNotNull(costume.opening(at(44), store, true))
        early.start(at(46), store) { fail("overlaps countdown") }
        assertNull(costume.opening(at(46), store, true))
        for (s in 50..59) {
            assertEquals(60 - s, festival(at(s)).countdown)
            assertEquals(817L, nextMascotTickMillis(at(s, 183)))
            assertNull(costume.opening(at(s), store, true))
        }
        assertTrue(store.all().isEmpty())
        assertEquals(60_000L, nextMascotTickMillis(LocalDateTime(2027, 1, 1, 0, 0)))
    }

    @Test fun leapMonthsAndInterruptedHolidaysDoNotReplay() {
        assertEquals(Outfit.Bamboo, seasonalOutfit(LocalDate(2028, 5, 28)))
        assertEquals(Outfit.Graduate, seasonalOutfit(LocalDate(2028, 6, 27))) // 闰五月初五
        assertEquals(Outfit.Cupid, seasonalOutfit(LocalDate(2029, 2, 14))) // 初二
        assertEquals(Outfit.Lantern, seasonalOutfit(LocalDate(2033, 2, 14))) // 正月十五
        assertEquals(Outfit.Bamboo, seasonalOutfit(LocalDate(2033, 6, 1)))
        val first = LocalDate(2025, 10, 1)
        val midAutumn = LocalDate(2025, 10, 6)
        val last = LocalDate(2025, 10, 7)
        fun key(day: LocalDate) = showKey(day, seasonalOutfit(day))
        assertNotEquals(key(first), key(midAutumn))
        assertEquals(key(first), key(last))
        assertTrue(shouldPerform(last, key(last), 2024, true))
        assertFalse(shouldPerform(last, key(last), 2025, true))
    }
}
