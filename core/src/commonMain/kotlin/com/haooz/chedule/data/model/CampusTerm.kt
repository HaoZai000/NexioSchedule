package com.haooz.chedule.data.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** 校园服务按自然日期归档，不受课表起始周、调休或教学周重排影响。年份取开学年份。 */
data class CampusTerm(val year: Int, val season: Season) : Comparable<CampusTerm> {
    enum class Season { SpringSummer, AutumnWinter }

    override fun compareTo(other: CampusTerm): Int =
        compareValuesBy(this, other, CampusTerm::year, CampusTerm::season)

    companion object {
        fun of(date: LocalDate): CampusTerm = when (date.month.number) {
            1 -> CampusTerm(date.year - 1, Season.AutumnWinter)
            in 2..7 -> CampusTerm(date.year, Season.SpringSummer)
            else -> CampusTerm(date.year, Season.AutumnWinter)
        }
    }
}
