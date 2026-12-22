package com.haooz.chedule.data.calendar

import com.haooz.chedule.data.holiday.HolidayEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class ChineseCalendarTest {

    @Test
    fun lunarConversionMatchesKnownDates() {
        // 2026 春节正月初一
        assertEquals(LunarDate(2026, 1, 1, false), ChineseCalendar.toLunar(LocalDate(2026, 2, 17)))
        // 2026 除夕（腊月廿九，大年三十没过）
        assertEquals(LunarDate(2025, 12, 29, false), ChineseCalendar.toLunar(LocalDate(2026, 2, 16)))
        // 2025 闰六月初一
        assertEquals(LunarDate(2025, 6, 1, true), ChineseCalendar.toLunar(LocalDate(2025, 7, 25)))
        // 2026-12-22 = 冬月十四
        assertEquals(LunarDate(2026, 11, 14, false), ChineseCalendar.toLunar(LocalDate(2026, 12, 22)))
        // 表范围外降级
        assertNull(ChineseCalendar.toLunar(LocalDate(1899, 12, 31)))
        assertNull(ChineseCalendar.toLunar(LocalDate(2101, 1, 1)))
    }

    @Test
    fun lunarNewYearDates() {
        assertEquals(LocalDate(2025, 1, 29), ChineseCalendar.lunarNewYearDate(2025))
        assertEquals(LocalDate(2026, 2, 17), ChineseCalendar.lunarNewYearDate(2026))
        assertEquals(LocalDate(2027, 2, 6), ChineseCalendar.lunarNewYearDate(2027))
        assertEquals(LocalDate(2026, 2, 17), ChineseCalendar.lunarNewYearOnOrAfter(LocalDate(2026, 1, 1)))
        assertEquals(LocalDate(2027, 2, 6), ChineseCalendar.lunarNewYearOnOrAfter(LocalDate(2026, 2, 18)))
        assertEquals(LocalDate(2026, 2, 17), ChineseCalendar.lunarNewYearOnOrAfter(LocalDate(2026, 2, 17)))
    }

    @Test
    fun solarTermsMatchKnownDates() {
        assertEquals(LocalDate(2026, 2, 4), ChineseCalendar.solarTermDate(2026, SolarTerm.LICHUN))
        assertEquals(LocalDate(2026, 4, 5), ChineseCalendar.solarTermDate(2026, SolarTerm.QINGMING))
        assertEquals(LocalDate(2026, 11, 7), ChineseCalendar.solarTermDate(2026, SolarTerm.LIDONG))
        assertEquals(LocalDate(2026, 12, 7), ChineseCalendar.solarTermDate(2026, SolarTerm.DAXUE))
        assertEquals(LocalDate(2026, 12, 22), ChineseCalendar.solarTermDate(2026, SolarTerm.DONGZHI))

        assertEquals(SolarTerm.DONGZHI, ChineseCalendar.solarTermOn(LocalDate(2026, 12, 22)))
        assertNull(ChineseCalendar.solarTermOn(LocalDate(2026, 12, 23)))

        val next = ChineseCalendar.nextSolarTermAfter(LocalDate(2026, 12, 22))
        assertEquals(SolarTerm.XIAOHAN, next?.term)
        assertEquals(LocalDate(2027, 1, 5), next?.date)
    }

    @Test
    fun briefingCombinesCalendarHolidaysAndCountdowns() {
        val holidays = listOf(
            HolidayEntry("2026-10-01", "2026-10-07", "国庆节", HolidayEntry.TYPE_HOLIDAY),
            HolidayEntry("2027-01-01", "", "元旦", HolidayEntry.TYPE_HOLIDAY),
        )
        val nationalDay = DailyBriefingResolver.resolve(LocalDate(2026, 10, 3), holidays)
        assertEquals(BriefingHolidayToday("国庆节", 3, 7), nationalDay.holidayToday)
        assertEquals(BriefingUpcomingHoliday("元旦", 90), nationalDay.nextHoliday)
        assertEquals(90, nationalDay.daysToNewYear)

        val winterSolstice = DailyBriefingResolver.resolve(LocalDate(2026, 12, 22), holidays)
        assertEquals(SolarTerm.DONGZHI, winterSolstice.solarTermToday)
        assertEquals(10, winterSolstice.daysToNewYear)
        assertEquals(LocalDate(2027, 2, 6), winterSolstice.lunarNewYearDate)
        assertEquals(46, winterSolstice.daysToLunarNewYear)
        assertEquals(BriefingUpcomingHoliday("元旦", 10), winterSolstice.nextHoliday)
        assertTrue(winterSolstice.holidayToday == null)

        val swap = DailyBriefingResolver.resolve(
            LocalDate(2026, 10, 10),
            listOf(HolidayEntry("2026-10-10", name = "补班", type = HolidayEntry.TYPE_WORKSWAP)),
        )
        assertTrue(swap.workswapToday)
    }
}