package com.haooz.chedule.ui.mascot

import com.haooz.chedule.data.calendar.ChineseCalendar
import com.haooz.chedule.data.calendar.SolarTerm
import com.haooz.chedule.i18n.L10n
import com.haooz.chedule.i18n.MascotChatStr
import com.haooz.chedule.i18n.MascotStr
import com.haooz.chedule.i18n.SeasonalCostumeStr
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number

internal enum class Outfit(val label: L10n, val remarks: List<L10n>, val showLines: List<L10n>) {
    Plain(MascotStr.plain, MascotChatStr.plain, MascotChatStr.plainShow),
    Party(MascotStr.partyHat, MascotChatStr.party, MascotChatStr.partyShow),
    Lantern(MascotStr.lantern, MascotChatStr.lantern, MascotChatStr.lanternShow),
    Bamboo(MascotStr.bamboo, MascotChatStr.bamboo, MascotChatStr.bambooShow),
    Rabbit(MascotStr.moon, MascotChatStr.rabbit, MascotChatStr.rabbitShow),
    Santa(MascotStr.santa, MascotChatStr.santa, MascotChatStr.santaShow),
    Wizard(MascotStr.magic, MascotChatStr.wizard, MascotChatStr.wizardShow),
    Graduate(MascotStr.graduate, MascotChatStr.graduate, MascotChatStr.graduateShow),
    Midnight(SeasonalCostumeStr.midnight, SeasonalCostumeStr.midnightLines, SeasonalCostumeStr.midnightShow),
    Lion(SeasonalCostumeStr.lion, SeasonalCostumeStr.lionLines, SeasonalCostumeStr.lionShow),
    Fortune(SeasonalCostumeStr.fortune, SeasonalCostumeStr.fortuneLines, SeasonalCostumeStr.fortuneShow),
    Cupid(SeasonalCostumeStr.cupid, SeasonalCostumeStr.cupidLines, SeasonalCostumeStr.cupidShow),
    Blossom(SeasonalCostumeStr.blossom, SeasonalCostumeStr.blossomLines, SeasonalCostumeStr.blossomShow),
    Sprout(SeasonalCostumeStr.sprout, SeasonalCostumeStr.sproutLines, SeasonalCostumeStr.sproutShow),
    Jester(SeasonalCostumeStr.jester, SeasonalCostumeStr.jesterLines, SeasonalCostumeStr.jesterShow),
    Rain(SeasonalCostumeStr.rain, SeasonalCostumeStr.rainLines, SeasonalCostumeStr.rainShow),
    Reader(SeasonalCostumeStr.reader, SeasonalCostumeStr.readerLines, SeasonalCostumeStr.readerShow),
    Builder(SeasonalCostumeStr.builder, SeasonalCostumeStr.builderLines, SeasonalCostumeStr.builderShow),
    Pinwheel(SeasonalCostumeStr.pinwheel, SeasonalCostumeStr.pinwheelLines, SeasonalCostumeStr.pinwheelShow),
    Magpie(SeasonalCostumeStr.magpie, SeasonalCostumeStr.magpieLines, SeasonalCostumeStr.magpieShow),
    Voyager(SeasonalCostumeStr.voyager, SeasonalCostumeStr.voyagerLines, SeasonalCostumeStr.voyagerShow),
    Harvest(SeasonalCostumeStr.harvest, SeasonalCostumeStr.harvestLines, SeasonalCostumeStr.harvestShow),
    Solstice(SeasonalCostumeStr.solstice, SeasonalCostumeStr.solsticeLines, SeasonalCostumeStr.solsticeShow),
    Reindeer(SeasonalCostumeStr.reindeer, SeasonalCostumeStr.reindeerLines, SeasonalCostumeStr.reindeerShow),
}

internal data class DailyCostume(val outfit: Outfit, val event: String?)

internal fun dailyCostume(date: LocalDate): DailyCostume {
    val outfit = seasonalOutfit(date)
    return DailyCostume(outfit, showKey(date, outfit))
}

// 阴历节日优先于连续多天的假期，避免国庆假期吞掉中秋。闰月不重复。
internal fun seasonalOutfit(date: LocalDate): Outfit {
    val lunar = ChineseCalendar.toLunar(date)?.takeUnless { it.isLeapMonth }
    val month = date.month.number
    val day = date.day
    val weekday = date.dayOfWeek.isoDayNumber
    return when {
        month == 12 && day == 31 -> Outfit.Midnight
        month == 1 && day <= 3 -> Outfit.Party
        lunar?.month == 12 && lunar.day >= 29 &&
            ChineseCalendar.lunarNewYearOnOrAfter(date)?.let { date.daysUntil(it) == 1 } == true -> Outfit.Lion
        lunar?.month == 1 && lunar.day == 15 -> Outfit.Lantern
        lunar?.month == 5 && lunar.day == 5 -> Outfit.Bamboo
        lunar?.month == 7 && lunar.day == 7 -> Outfit.Magpie
        lunar?.month == 8 && lunar.day == 15 -> Outfit.Rabbit
        lunar?.month == 9 && lunar.day == 9 -> Outfit.Harvest
        lunar?.month == 1 && lunar.day == 1 -> Outfit.Fortune
        month == 2 && day == 14 -> Outfit.Cupid
        lunar?.month == 1 && lunar.day <= 7 -> Outfit.Fortune
        month == 3 && day == 8 || month == 5 && day in 8..14 && weekday == 7 -> Outfit.Blossom
        month == 3 && day == 12 -> Outfit.Sprout
        month == 4 && day == 1 -> Outfit.Jester
        month == 4 && day == 23 || month == 9 && day == 10 -> Outfit.Reader
        month == 5 && day == 1 -> Outfit.Builder
        month == 6 && day == 1 -> Outfit.Pinwheel
        month == 6 && day >= 24 -> Outfit.Graduate
        month == 10 && day in 1..7 -> Outfit.Voyager
        month == 10 && day == 31 -> Outfit.Wizard
        month == 11 && day in 22..28 && weekday == 4 -> Outfit.Harvest
        month == 12 && day == 24 -> Outfit.Reindeer
        month == 12 && day in 25..26 -> Outfit.Santa
        else -> when (ChineseCalendar.solarTermOn(date)) {
            SolarTerm.GUYU -> Outfit.Rain
            SolarTerm.DONGZHI -> Outfit.Solstice
            else -> Outfit.Plain
        }
    }
}

// 同一段假期只登场一次。复用造型的不同节日按月份独立计次，保留原有跨年和春节记录。
internal fun showKey(date: LocalDate, costume: Outfit): String? = when (costume) {
    Outfit.Plain -> null
    Outfit.Party -> "last_year"
    Outfit.Midnight -> "eve"
    Outfit.Lion -> "lunar_eve"
    Outfit.Fortune -> "spring"
    Outfit.Lantern -> "lantern"
    Outfit.Blossom, Outfit.Reader, Outfit.Harvest -> "${costume.name}_${date.month.number}"
    else -> costume.name
}

internal fun shouldPerform(date: LocalDate, key: String?, seenYear: Int, motion: Boolean) =
    key != null && motion && date.year > seenYear
