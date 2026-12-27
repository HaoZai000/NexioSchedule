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
