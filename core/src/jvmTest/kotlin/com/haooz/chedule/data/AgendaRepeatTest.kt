package com.haooz.chedule.data

import com.haooz.chedule.data.backup.decodeAgendaItems
import com.haooz.chedule.data.backup.encodeAgendaItems
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.AgendaRepeat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 重复规则的命中判定与 RRULE 必须是同一套语义：界面上的「每天/每周…」、时间轴上的展开、
 * 写进系统日历的那一条，三处不能各自算各自的。
 */
class AgendaRepeatTest {

    private fun d(iso: String): LocalDate = LocalDate.parse(iso)

    @Test
    fun dailyIntervalSkipsOffDays() {
        val repeat = AgendaRepeat(AgendaRepeat.DAILY, interval = 2)
        val anchor = d("2026-01-01")
        assertTrue(repeat.occurs(anchor, d("2026-01-01")))
        assertFalse(repeat.occurs(anchor, d("2026-01-02")))
        assertTrue(repeat.occurs(anchor, d("2026-01-03")))
        assertTrue(repeat.occurs(anchor, d("2026-01-31")))
        assertFalse(repeat.occurs(anchor, d("2025-12-31")))
    }

    @Test
    fun weeklyUsesMondayAsWeekBoundary() {
        // 锚点是周三 2026-01-07，选周一 + 周三：同一周的周一（1/5）在锚点之前，不算
        val repeat = AgendaRepeat(AgendaRepeat.WEEKLY, days = listOf(1, 3))
        val anchor = d("2026-01-07")
        assertTrue(repeat.occurs(anchor, d("2026-01-07")))
        assertFalse(repeat.occurs(anchor, d("2026-01-05")))
        assertTrue(repeat.occurs(anchor, d("2026-01-12")))
        assertTrue(repeat.occurs(anchor, d("2026-01-14")))
        assertFalse(repeat.occurs(anchor, d("2026-01-13")))
    }

    @Test
    fun weeklyIntervalCountsWeeksFromAnchorWeek() {
        val repeat = AgendaRepeat(AgendaRepeat.WEEKLY, interval = 2, days = listOf(1))
        val anchor = d("2026-01-05")
        assertTrue(repeat.occurs(anchor, d("2026-01-05")))
        assertFalse(repeat.occurs(anchor, d("2026-01-12")))
        assertTrue(repeat.occurs(anchor, d("2026-01-19")))
        // 跨年也要按周数连续，而不是按周号重置
        assertFalse(repeat.occurs(anchor, d("2026-12-28")))
        assertTrue(repeat.occurs(anchor, d("2027-01-04")))
    }

    @Test
    fun monthlySkipsMissingDayInsteadOfClamping() {
        val repeat = AgendaRepeat(AgendaRepeat.MONTHLY, monthDays = listOf(31))
        val anchor = d("2026-01-31")
        assertTrue(repeat.occurs(anchor, d("2026-01-31")))
        assertFalse(repeat.occurs(anchor, d("2026-02-28")))
        assertFalse(repeat.occurs(anchor, d("2026-03-30")))
        assertTrue(repeat.occurs(anchor, d("2026-03-31")))
        assertTrue(repeat.occurs(anchor, d("2026-05-31")))
        assertFalse(repeat.occurs(anchor, d("2026-06-30")))
    }

    @Test
    fun monthlyIntervalSkipsWholeMonths() {
        val repeat = AgendaRepeat(AgendaRepeat.MONTHLY, interval = 3, monthDays = listOf(15))
        val anchor = d("2026-01-15")
        assertTrue(repeat.occurs(anchor, d("2026-04-15")))
        assertFalse(repeat.occurs(anchor, d("2026-05-15")))
        assertTrue(repeat.occurs(anchor, d("2026-07-15")))
        assertFalse(repeat.occurs(anchor, d("2026-02-15")))
    }

    @Test
    fun monthlyOrdinalPicksNthWeek() {
        val repeat = AgendaRepeat(
            AgendaRepeat.MONTHLY_WEEKDAY,
            days = listOf(2),
            ordinal = 2,
        )
        val anchor = d("2026-01-13")
        assertTrue(repeat.occurs(anchor, d("2026-01-13")))
        assertFalse(repeat.occurs(anchor, d("2026-01-06")))
        assertFalse(repeat.occurs(anchor, d("2026-01-20")))
        assertTrue(repeat.occurs(anchor, d("2026-02-10")))
        assertFalse(repeat.occurs(anchor, d("2026-02-03")))
    }

    @Test
    fun monthlyOrdinalLastHandlesMonthLength() {
        val repeat = AgendaRepeat(
            AgendaRepeat.MONTHLY_WEEKDAY,
            days = listOf(1),
            ordinal = AgendaRepeat.ORDINAL_LAST,
        )
        val anchor = d("2026-01-26")
        assertTrue(repeat.occurs(anchor, d("2026-01-26")))
        assertFalse(repeat.occurs(anchor, d("2026-01-19")))
        // 2026-02-23 是二月最后一个周一
        assertTrue(repeat.occurs(anchor, d("2026-02-23")))
        assertFalse(repeat.occurs(anchor, d("2026-02-16")))
        // 2026-03-30 是三月最后一个周一（3/31 是周二）
        assertTrue(repeat.occurs(anchor, d("2026-03-30")))
    }

    @Test
    fun monthlyWeekdayGroupMatchesAnyListedWeekday() {
        // 「每月第二个周一至周五」= 该月 8..14 号里的任一天
        val repeat = AgendaRepeat(
            AgendaRepeat.MONTHLY_WEEKDAY,
            days = listOf(1, 2, 3, 4, 5),
            ordinal = 2,
        )
        val anchor = d("2026-01-08")
        assertTrue(repeat.occurs(anchor, d("2026-01-08")))
        assertTrue(repeat.occurs(anchor, d("2026-01-09")))
        assertFalse(repeat.occurs(anchor, d("2026-01-10"))) // 周六
        assertFalse(repeat.occurs(anchor, d("2026-01-15"))) // 第三周
        assertTrue(repeat.occurs(anchor, d("2026-02-13")))
    }

    @Test
    fun yearlyUsesAnchorMonthAndDay() {
        val repeat = AgendaRepeat(AgendaRepeat.YEARLY, interval = 1, month = 2)
        val anchor = d("2026-01-15")
        assertFalse(repeat.occurs(anchor, d("2026-01-15")))
        assertTrue(repeat.occurs(anchor, d("2027-02-15")))
        assertFalse(repeat.occurs(anchor, d("2027-01-15")))
        assertTrue(repeat.occurs(anchor, d("2028-02-15")))
    }

    @Test
    fun yearlyIntervalSkipsYears() {
        val repeat = AgendaRepeat(AgendaRepeat.YEARLY, interval = 2, month = 6)
        val anchor = d("2026-01-01")
        assertTrue(repeat.occurs(anchor, d("2026-06-01")))
        assertFalse(repeat.occurs(anchor, d("2027-06-01")))
        assertTrue(repeat.occurs(anchor, d("2028-06-01")))
    }

    @Test
    fun rruleMatchesOccursForEveryUnit() {
        val anchor = d("2026-01-07")
        assertEquals("FREQ=DAILY;INTERVAL=3", AgendaRepeat(AgendaRepeat.DAILY, 3).toRrule(anchor))
        assertEquals(
            "FREQ=WEEKLY;INTERVAL=2;BYDAY=MO,WE",
            AgendaRepeat(AgendaRepeat.WEEKLY, 2, days = listOf(3, 1, 1)).toRrule(anchor),
        )
        assertEquals(
            "FREQ=MONTHLY;INTERVAL=1;BYMONTHDAY=5,20",
            AgendaRepeat(AgendaRepeat.MONTHLY, 1, monthDays = listOf(20, 5)).toRrule(anchor),
        )
        assertEquals(
            "FREQ=MONTHLY;INTERVAL=1;BYDAY=-1MO",
            AgendaRepeat(
                AgendaRepeat.MONTHLY_WEEKDAY,
                days = listOf(1),
                ordinal = AgendaRepeat.ORDINAL_LAST,
            ).toRrule(anchor),
        )
        assertEquals(
            "FREQ=YEARLY;INTERVAL=1;BYMONTH=3;BYMONTHDAY=7",
            AgendaRepeat(AgendaRepeat.YEARLY, 1, month = 3).toRrule(anchor),
        )
    }

    @Test
    fun normalizedFillsDefaultsAndRejectsUnknownUnit() {
        val anchor = d("2026-01-07") // 周三
        val weekly = AgendaRepeat(AgendaRepeat.WEEKLY, interval = 0).normalized(anchor)
        assertNotNull(weekly)
        assertEquals(1, weekly.interval)
        assertEquals(listOf(3), weekly.days)

        val monthly = AgendaRepeat(AgendaRepeat.MONTHLY, interval = 500).normalized(anchor)
        assertNotNull(monthly)
        assertEquals(AgendaRepeat.MAX_INTERVAL, monthly.interval)
        assertEquals(listOf(7), monthly.monthDays)

        val last = AgendaRepeat(
            AgendaRepeat.MONTHLY_WEEKDAY,
            days = listOf(9),
            ordinal = 0,
        ).normalized(anchor)
        assertNotNull(last)
        assertEquals(1, last.ordinal)
        assertEquals(listOf(3), last.days)

        assertNull(AgendaRepeat(99).normalized(anchor))
    }

    @Test
    fun repeatSurvivesEncodeDecodeRoundTrip() {
        val items = listOf(
            AgendaItem(
                id = "a",
                title = "每周例会",
                date = "2026-01-07",
                startTime = "09:00",
                endTime = "10:00",
                repeat = AgendaRepeat(AgendaRepeat.WEEKLY, 2, days = listOf(1, 4)),
            ),
            AgendaItem(
                id = "b",
                title = "月末结算",
                date = "2026-01-31",
                startTime = "18:00",
                endTime = "19:00",
                repeat = AgendaRepeat(AgendaRepeat.MONTHLY, 1, monthDays = listOf(31)),
            ),
            AgendaItem(
                id = "c",
                title = "最后一个周一",
                date = "2026-01-26",
                startTime = "08:00",
                endTime = "09:00",
                repeat = AgendaRepeat(
                    AgendaRepeat.MONTHLY_WEEKDAY,
                    days = listOf(1),
                    ordinal = AgendaRepeat.ORDINAL_LAST,
                ),
            ),
            AgendaItem(
                id = "d",
                title = "年度复盘",
                date = "2026-01-15",
                startTime = "14:00",
                endTime = "16:00",
                // 读盘会按清洗口径把单月 month 铺成 months，所以期望值两边一起写全
                repeat = AgendaRepeat(AgendaRepeat.YEARLY, 1, month = 2, months = listOf(2)),
            ),
            AgendaItem(
                id = "e",
                title = "一次性事项",
                date = "2026-01-02",
                startTime = "10:00",
                endTime = "11:00",
            ),
        )
        val decoded = decodeAgendaItems(encodeAgendaItems(items))
        assertEquals(items.size, decoded.size)
        assertEquals(items.map { it.repeat }, decoded.map { it.repeat })
    }

    @Test
    fun repeatFromBackupDrivesOccursOn() {
        val item = AgendaItem(
            id = "a",
            title = "跑步",
            date = "2026-01-01",
            startTime = "07:00",
            endTime = "08:00",
            repeat = AgendaRepeat(AgendaRepeat.DAILY, 1),
        )
        val decoded = decodeAgendaItems(encodeAgendaItems(listOf(item))).single()
        assertTrue(decoded.occursOn(d("2026-01-05")))
        assertTrue(decoded.occursOn(d("2027-01-05")))
        assertFalse(decoded.occursOn(d("2025-12-31")))
    }

    @Test
    fun oldBackupWithoutRepeatStillReads() {
        val json = """[{"id":"x","title":"旧日程","date":"2026-01-03","start":"12:00","end":"13:00"}]"""
        val decoded = decodeAgendaItems(json).single()
        assertNull(decoded.repeat)
        assertTrue(decoded.occursOn(d("2026-01-03")))
        assertFalse(decoded.occursOn(d("2026-01-04")))
    }

    @Test
    fun untilCutsTheTail() {
        val repeat = AgendaRepeat(AgendaRepeat.DAILY, 1, until = "2026-01-05")
        val anchor = d("2026-01-01")
        assertTrue(repeat.occurs(anchor, d("2026-01-05")))
        assertFalse(repeat.occurs(anchor, d("2026-01-06")))
    }

    @Test
    fun countStopsAfterNthOccurrence() {
        // 每 2 周、周一周四，共 5 次：锚点当周只有周四，之后每周隔一周的两天
        val repeat = AgendaRepeat(
            AgendaRepeat.WEEKLY, 2,
            days = listOf(1, 4),
            count = 5,
        )
        val anchor = d("2026-01-01") // 周四
        val hits = listOf(
            "2026-01-01", "2026-01-12", "2026-01-15", "2026-01-26", "2026-01-29",
        ).map(::d)
        hits.forEachIndexed { index, date ->
            assertTrue(repeat.occurs(anchor, date), "第 ${index + 1} 次应命中 $date")
        }
        assertFalse(repeat.occurs(anchor, d("2026-02-02")))
    }

    @Test
    fun rruleCarriesUntilOrCount() {
        val anchor = d("2026-01-01")
        // UNTIL 按 RFC 5545 写成 UTC 时刻：只写日期时东八区终点当天那一次会被日历漏掉
        val until = AgendaRepeat(AgendaRepeat.DAILY, 1, until = "2026-03-01")
        assertEquals(
            "FREQ=DAILY;INTERVAL=1;UNTIL=20260301T235959Z",
            until.toRrule(anchor, TimeZone.UTC),
        )
        assertEquals(
            "FREQ=DAILY;INTERVAL=1;UNTIL=20260301T155959Z",
            until.toRrule(anchor, TimeZone.of("Asia/Shanghai")),
        )
        val count = AgendaRepeat(AgendaRepeat.DAILY, 3, count = 8)
        assertEquals("FREQ=DAILY;INTERVAL=3;COUNT=8", count.toRrule(anchor))
    }

    @Test
    fun countStartsAtFirstOccurrenceAfterAnchorForMonthly() {
        // 锚点 12-20、每月 5 号：锚点所在月的那次（12-05）早于锚点，不算第一次
        val repeat = AgendaRepeat(AgendaRepeat.MONTHLY, 1, monthDays = listOf(5), count = 3)
        val anchor = d("2026-12-20")
        assertTrue(repeat.occurs(anchor, d("2027-01-05")))
        assertTrue(repeat.occurs(anchor, d("2027-02-05")))
        assertTrue(repeat.occurs(anchor, d("2027-03-05")))
        assertFalse(repeat.occurs(anchor, d("2027-04-05")))
    }

    @Test
    fun countStartsAtFirstOccurrenceAfterAnchorForYearly() {
        // 锚点 2026-06-01、每年 2 月 1 日：唯一一次应是 2027-02-01
        val repeat = AgendaRepeat(AgendaRepeat.YEARLY, 1, month = 2, count = 1)
        val anchor = d("2026-06-01")
        assertTrue(repeat.occurs(anchor, d("2027-02-01")))
        assertFalse(repeat.occurs(anchor, d("2028-02-01")))
    }

    @Test
    fun untilBeforeAnchorKeepsAnchorDayOnly() {
        val repeat = AgendaRepeat(AgendaRepeat.DAILY, 1, until = "2026-01-01").normalized(d("2026-01-20"))
        assertNotNull(repeat)
        val anchor = d("2026-01-20")
        assertTrue(repeat.occurs(anchor, anchor), "终点早于锚点时应保留锚点当天，而不是整条消失")
        assertFalse(repeat.occurs(anchor, d("2026-01-21")))
    }
}
