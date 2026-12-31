package com.haooz.chedule.data.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** 校园服务按自然日期归档，不受课表起始周、调休或教学周重排影响。年份取开学年份。 */
data class CampusTerm(val year: Int, val season: Season) : Comparable<CampusTerm> {
    enum class Season { SpringSummer, AutumnWinter }

    override fun compareTo(other: CampusTerm): Int =
        compareValuesBy(this, other, CampusTerm::year, CampusTerm::season)

    val startYear get() = if (season == Season.AutumnWinter) year else year - 1
    val number get() = if (season == Season.AutumnWinter) 1 else 2

    companion object {
        // 学年写法与单年写法都取学年开始年份，避免把「2026-2027」的第二个年份误读成第 2 学期。
        private val termPattern = Regex(
            """(?:^|\D)(\d{4})(?:\s*[-–—~至/]\s*\d{4}\D*|\D+|0?)([12一二])(?!\d)"""
        )

        fun parse(raw: String): CampusTerm? {
            val match = termPattern.find(raw) ?: return null
            val year = match.groupValues[1].toInt()
            return when (match.groupValues[2]) {
                "1", "一" -> CampusTerm(year, Season.AutumnWinter)
                else -> CampusTerm(year + 1, Season.SpringSummer)
            }
        }

        fun of(date: LocalDate, offset: Int = 0, spring: Int = 2, autumn: Int = 8): CampusTerm {
            require(spring in 1 until autumn && autumn <= 12)
            val month = date.month.number
            val start = if (month >= autumn) date.year else date.year - 1
            val index = offset + if (month in spring until autumn) 1 else 0
            val year = start + index.floorDiv(2)
            return if (index % 2 == 0) CampusTerm(year, Season.AutumnWinter)
            else CampusTerm(year + 1, Season.SpringSummer)
        }
    }
}
