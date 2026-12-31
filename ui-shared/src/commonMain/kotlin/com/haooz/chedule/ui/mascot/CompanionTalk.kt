package com.haooz.chedule.ui.mascot

import com.haooz.chedule.i18n.L10n
import com.haooz.chedule.i18n.MascotChatStr
import com.haooz.chedule.i18n.MascotStr
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.random.Random

/** 一次主界面会话共用。只记录模板和顺序，不持有课名、课表或已经填过参数的句子。 */
internal class CompanionTalk(private val random: Random = Random.Default) {
    private class Bag {
        val remaining = ArrayDeque<L10n>()
        var previous: L10n? = null
    }

    private val bags = mutableMapOf<List<L10n>, Bag>()
    private val lastFact = mutableMapOf<L10n, Int>()
    private var turn = 0
    private var date: LocalDate? = null

    fun pick(lines: List<L10n>): String {
        val bag = bags.getOrPut(lines) { Bag() }
        if (bag.remaining.isEmpty()) {
            bag.remaining.addAll(lines.shuffled(random))
            // 两轮之间也不让上一轮的末句变成第一句。
            if (lines.size > 1 && bag.remaining.first() === bag.previous) {
                bag.remaining.addLast(bag.remaining.removeFirst())
            }
        }
        val phrase = bag.remaining.removeFirst()
        bag.previous = phrase
        return phrase()
    }

    private fun casual() = pick(MascotStr.lines)

    /** 主动问候不传课名，也不增加用户主动聊天的轮次。 */
    fun greet(day: CompanionDay, now: LocalDateTime): String {
        val minute = now.hour * 60 + now.minute
        val ranges = if (day.complete) day.ranges else emptyList()
        return when (rhythm(minute, ranges)) {
            Rhythm.Class -> MascotStr.busy()
            Rhythm.Soon -> MascotStr.soon(ranges.filter { it.first > minute }.minOf { it.first } - minute)
            Rhythm.Done -> pick(MascotStr.finishedLines)
            Rhythm.Normal -> {
                val holiday = day.calendar.holidayToday
                val upcoming = day.calendar.nextHoliday
                when {
                    holiday != null -> MascotStr.festivalHi(holiday.name)
                    upcoming != null && upcoming.daysAway in 1..7 -> MascotStr.holidaySoon(upcoming.daysAway, upcoming.name)
                    else -> timeOfDay(now.hour) ?: casual()
                }
            }
        }
    }

    private fun timeOfDay(hour: Int): String? = when (hour) {
        in 0..5, 23 -> pick(MascotStr.lateLines)
        in 6..9 -> pick(MascotStr.earlyLines)
        in 11..12 -> pick(MascotStr.restLines)
        in 20..22 -> MascotStr.evening()
        else -> null
    }

    /** 每四次至多给一条日程提示。相同信息至少隔十二轮，信息不足时宁可闲聊。 */
    fun chat(day: CompanionDay?, now: LocalDateTime, outfit: Outfit): String {
        if (date != now.date) {
            date = now.date
            lastFact.clear()
            turn = 0
        }
        val index = turn++
        if (index % 4 == 0 && day != null && day.calendar.date == now.date) {
            val fact = day.facts(now).firstOrNull { index - (lastFact[it.template] ?: -12) >= 12 }
            if (fact != null) {
                lastFact[fact.template] = index
                return when (fact.template) {
                    MascotStr.free -> pick(MascotStr.freeLines)
                    MascotStr.done -> pick(MascotStr.finishedLines)
                    else -> fact.text()
                }
            }
        }
        if (index % 24 == 1) return pick(MascotChatStr.hints)
        return when (index % 12) {
            2 -> pick(outfit.remarks)
            6 -> timeOfDay(now.hour) ?: casual()
            else -> casual()
        }
    }
}
