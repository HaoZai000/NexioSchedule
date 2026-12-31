package com.haooz.chedule.ui.mascot

import com.haooz.chedule.data.calendar.ChineseCalendar
import com.haooz.chedule.data.calendar.DailyBriefingResolver
import com.haooz.chedule.data.util.minusDays
import com.haooz.chedule.i18n.MascotStr
import com.haooz.chedule.i18n.AppLanguage
import com.haooz.chedule.i18n.LanguagePref
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.*

class CompanionDayTest {
    @BeforeTest fun useFixedLocale() { AppLanguage.init(LanguagePref.ZH) }
    @Test fun lunarDatesAndGregorianEvents() {
        val first = assertNotNull(ChineseCalendar.lunarNewYearDate(2027))
        assertEquals(Outfit.Lion, seasonalOutfit(first.minusDays(1)))
        assertEquals(Outfit.Fortune, seasonalOutfit(first))
        assertEquals(Outfit.Bamboo, seasonalOutfit(LocalDate(2025, 5, 31)))
        assertEquals(Outfit.Rabbit, seasonalOutfit(LocalDate(2025, 10, 6)))
        assertEquals(Outfit.Santa, seasonalOutfit(LocalDate(2026, 12, 25)))
        assertEquals(Outfit.Wizard, seasonalOutfit(LocalDate(2027, 10, 31)))
        assertEquals(Outfit.Party, seasonalOutfit(LocalDate(2027, 1, 1)))
        assertEquals(Outfit.Plain, seasonalOutfit(LocalDate(2027, 1, 4)))
    }

    @Test fun classNameOnlyOnRequestAndEarliestFirst() {
        val now = LocalDateTime(2026, 10, 12, 9, 51)
        val day = CompanionDay(listOf(Lesson("later", 780, 850), Lesson("near", 600, 665)),
            DailyBriefingResolver.resolve(now.date, emptyList()), true)
        assertEquals(MascotStr.next("near","10:00"), day.facts(now).firstOrNull()?.text())
        assertEquals(MascotStr.soon(9), CompanionTalk().greet(day, now))
        assertEquals(MascotStr.last("14:10"), day.facts(LocalDateTime(2026,10,12,13,1)).first().text())
        assertEquals("00:30", timeLabel(1470))
    }

    @Test fun unknownTimesDoNotClaimFreeDay() {
        val now = LocalDateTime(2027, 1, 11, 9, 0)
        val day = CompanionDay(emptyList(), DailyBriefingResolver.resolve(now.date, emptyList()), false)
        assertNotEquals(MascotStr.free(), day.facts(now).firstOrNull()?.text())
        assertEquals(MascotStr.free(), day.copy(complete = true).facts(now).first().text())
    }
}
