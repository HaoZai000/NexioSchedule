package com.haooz.chedule.data.calendar

import com.haooz.chedule.data.util.localDateFromEpochDays
import kotlin.math.floor
import kotlinx.datetime.LocalDate

/**
 * 农历与二十四节气：1900–2100 压缩查表，纯 Kotlin、无平台 API。
 * 农历表沿用通行的 201 项位压缩表（闰月月份 + 12 月大小 + 闰月大小）；
 * 节气用 1900 起算的分钟偏移近似式，与常见 JS 实现同口径（取 UTC 日期即中国日期）。
 */
data class LunarDate(
    val year: Int,
    val month: Int,
    val day: Int,
    val isLeapMonth: Boolean,
)

enum class SolarTerm(val index: Int) {
    XIAOHAN(0), DAHAN(1), LICHUN(2), YUSHUI(3), JINGZHE(4), CHUNFEN(5),
    QINGMING(6), GUYU(7), LIXIA(8), XIAOMAN(9), MANGZHONG(10), XIAZHI(11),
    XIAOSHU(12), DASHU(13), LIQIU(14), CHUSHU(15), BAILU(16), QIUFEN(17),
    HANLU(18), SHUANGJIANG(19), LIDONG(20), XIAOXUE(21), DAXUE(22), DONGZHI(23),
}

data class SolarTermOccurrence(val term: SolarTerm, val date: LocalDate)

object ChineseCalendar {

    private val LUNAR_INFO = intArrayOf(
        0x04bd8, 0x04ae0, 0x0a570, 0x054d5, 0x0d260, 0x0d950, 0x16554, 0x056a0, 0x09ad0, 0x055d2, // 1900-1909
        0x04ae0, 0x0a5b6, 0x0a4d0, 0x0d250, 0x1d255, 0x0b540, 0x0d6a0, 0x0ada2, 0x095b0, 0x14977, // 1910-1919
        0x04970, 0x0a4b0, 0x0b4b5, 0x06a50, 0x06d40, 0x1ab54, 0x02b60, 0x09570, 0x052f2, 0x04970, // 1920-1929
        0x06566, 0x0d4a0, 0x0ea50, 0x16a95, 0x05ad0, 0x02b60, 0x186e3, 0x092e0, 0x1c8d7, 0x0c950, // 1930-1939
        0x0d4a0, 0x1d8a6, 0x0b550, 0x056a0, 0x1a5b4, 0x025d0, 0x092d0, 0x0d2b2, 0x0a950, 0x0b557, // 1940-1949
        0x06ca0, 0x0b550, 0x15355, 0x04da0, 0x0a5b0, 0x14573, 0x052b0, 0x0a9a8, 0x0e950, 0x06aa0, // 1950-1959
        0x0aea6, 0x0ab50, 0x04b60, 0x0aae4, 0x0a570, 0x05260, 0x0f263, 0x0d950, 0x05b57, 0x056a0, // 1960-1969
        0x096d0, 0x04dd5, 0x04ad0, 0x0a4d0, 0x0d4d4, 0x0d250, 0x0d558, 0x0b540, 0x0b6a0, 0x195a6, // 1970-1979
        0x095b0, 0x049b0, 0x0a974, 0x0a4b0, 0x0b27a, 0x06a50, 0x06d40, 0x0af46, 0x0ab60, 0x09570, // 1980-1989
        0x04af5, 0x04970, 0x064b0, 0x074a3, 0x0ea50, 0x06b58, 0x055c0, 0x0ab60, 0x096d5, 0x092e0, // 1990-1999
        0x0c960, 0x0d954, 0x0d4a0, 0x0da50, 0x07552, 0x056a0, 0x0abb7, 0x025d0, 0x092d0, 0x0cab5, // 2000-2009
        0x0a950, 0x0b4a0, 0x0baa4, 0x0ad50, 0x055d9, 0x04ba0, 0x0a5b0, 0x15176, 0x052b0, 0x0a930, // 2010-2019
        0x07954, 0x06aa0, 0x0ad50, 0x05b52, 0x04b60, 0x0a6e6, 0x0a4e0, 0x0d260, 0x0ea65, 0x0d530, // 2020-2029
        0x05aa0, 0x076a3, 0x096d0, 0x04afb, 0x04ad0, 0x0a4d0, 0x1d0b6, 0x0d250, 0x0d520, 0x0dd45, // 2030-2039
        0x0b5a0, 0x056d0, 0x055b2, 0x049b0, 0x0a577, 0x0a4b0, 0x0aa50, 0x1b255, 0x06d20, 0x0ada0, // 2040-2049
        0x14b63, 0x09370, 0x049f8, 0x04970, 0x064b0, 0x168a6, 0x0ea50, 0x06aa0, 0x1a6c4, 0x0aae0, // 2050-2059
        0x0a2e0, 0x0d2e3, 0x0c960, 0x0d557, 0x0d4a0, 0x0da50, 0x05d55, 0x056a0, 0x0a6d0, 0x055d4, // 2060-2069
        0x052d0, 0x0a9b8, 0x0a950, 0x0b4a0, 0x0b6a6, 0x0ad50, 0x055a0, 0x0aba4, 0x0a5b0, 0x052b0, // 2070-2079
        0x0b273, 0x06930, 0x07337, 0x06aa0, 0x0ad50, 0x14b55, 0x04b60, 0x0a570, 0x054e4, 0x0d160, // 2080-2089
        0x0e968, 0x0d520, 0x0daa0, 0x16aa6, 0x056d0, 0x04ae0, 0x0a9d4, 0x0a2d0, 0x0d150, 0x0f252, // 2090-2099
        0x0d520, // 2100
    )

    private const val MIN_YEAR = 1900
    private const val MAX_YEAR = 2100
    private val BASE_EPOCH_DAY: Long = LocalDate(1900, 1, 31).toEpochDays() // 农历 1900 年正月初一

    // 1900-01-06T02:05:00Z，节气近似式的时间原点。
    private const val SOLAR_TERM_BASE_MS = -2208549300000.0
    private const val TROPICAL_YEAR_MS = 31556925974.7
    private const val DAY_MS = 86_400_000.0
    private val SOLAR_TERM_OFFSETS = intArrayOf(
        0, 21208, 42467, 63836, 85337, 107014, 128867, 150921,
        173149, 195551, 218072, 240693, 263343, 285989, 308563, 331033,
        353350, 375494, 397447, 419210, 440795, 462224, 483532, 504758,
    )

    private fun leapMonth(year: Int): Int = LUNAR_INFO[year - MIN_YEAR] and 0xf

    private fun leapDays(year: Int): Int =
        if (leapMonth(year) != 0) (if (LUNAR_INFO[year - MIN_YEAR] and 0x10000 != 0) 30 else 29) else 0

    private fun monthDays(year: Int, month: Int): Int =
        if (LUNAR_INFO[year - MIN_YEAR] and (0x10000 shr month) != 0) 30 else 29

    private fun yearDays(year: Int): Int {
        var sum = 0
        for (m in 1..12) sum += monthDays(year, m)
        return sum + leapDays(year)
    }

    /** 公历转农历；超出 1900–2100 表范围返回 null。 */
    fun toLunar(date: LocalDate): LunarDate? {
        if (date.year < MIN_YEAR || date.year > MAX_YEAR) return null
        var offset = date.toEpochDays() - BASE_EPOCH_DAY
        if (offset < 0) return null
        var year = MIN_YEAR
        while (year <= MAX_YEAR && offset >= yearDays(year)) {
            offset -= yearDays(year)
            year++
        }
        if (year > MAX_YEAR) return null
        val leap = leapMonth(year)
        var month = 1
        var isLeap = false
        while (true) {
            val days = if (isLeap) leapDays(year) else monthDays(year, month)
            if (offset < days) break
            offset -= days
            if (isLeap) {
                isLeap = false
                month++
            } else if (month == leap) {
                isLeap = true
            } else {
                month++
            }
        }
        return LunarDate(year, month, (offset + 1).toInt(), isLeap)
    }

    /** 农历某年正月初一对应的公历日期；超出表范围返回 null。 */
    fun lunarNewYearDate(lunarYear: Int): LocalDate? {
        if (lunarYear < MIN_YEAR || lunarYear > MAX_YEAR) return null
        var days = 0
        for (y in MIN_YEAR until lunarYear) days += yearDays(y)
        return localDateFromEpochDays(BASE_EPOCH_DAY + days.toLong())
    }

    /** 含当天的下一个春节。 */
    fun lunarNewYearOnOrAfter(date: LocalDate): LocalDate? {
        if (date.year < MIN_YEAR || date.year > MAX_YEAR) return null
        for (y in date.year..minOf(date.year + 1, MAX_YEAR)) {
            val newYear = lunarNewYearDate(y) ?: continue
            if (newYear >= date) return newYear
        }
        return null
    }

    /** 节气公历日期（近似式取 UTC 日期，即中国所在日期）。 */
    fun solarTermDate(year: Int, term: SolarTerm): LocalDate? {
        if (year < MIN_YEAR || year > MAX_YEAR) return null
        val ms = TROPICAL_YEAR_MS * (year - MIN_YEAR) +
            SOLAR_TERM_OFFSETS[term.index] * 60_000.0 + SOLAR_TERM_BASE_MS
        return localDateFromEpochDays(floor(ms / DAY_MS).toLong())
    }

    /** 当天恰好是节气则返回它。 */
    fun solarTermOn(date: LocalDate): SolarTerm? {
        if (date.year < MIN_YEAR || date.year > MAX_YEAR) return null
        for (term in SolarTerm.entries) {
            if (solarTermDate(date.year, term) == date) return term
        }
        return null
    }

    /** 严格晚于当天的下一个节气。 */
    fun nextSolarTermAfter(date: LocalDate): SolarTermOccurrence? {
        if (date.year < MIN_YEAR || date.year > MAX_YEAR) return null
        for (term in SolarTerm.entries) {
            val d = solarTermDate(date.year, term) ?: continue
            if (d > date) return SolarTermOccurrence(term, d)
        }
        if (date.year + 1 > MAX_YEAR) return null
        val first = solarTermDate(date.year + 1, SolarTerm.XIAOHAN) ?: return null
        return SolarTermOccurrence(SolarTerm.XIAOHAN, first)
    }
}