package com.haooz.chedule.ui.activities.classschedule

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * 自定义时间课纵向几何的边界回归。
 *
 * 第 11/12 节只有节次号没有时间（没有时间锚点），列底却仍到第 12 节底。
 * 19:00-20:50 的自定义时间课结束分钟恰好等于最后一个锚点（第 10 节结束 20:50）：
 * 之前 timeToY 的 `minutes >= anchors.last().first` 分支直接返回列底，
 * 底边从「第 10 节底」被拉到「第 12 节底」，2 行卡变成 4 行。
 */
class CustomTimeSpanTest {

    private val cardHeight = 54f

    private val sectionTimes = mapOf(
        1 to "08:00-08:45",
        2 to "08:55-09:40",
        3 to "10:10-11:00",
        4 to "11:10-12:00",
        5 to "14:00-14:50",
        6 to "15:00-15:50",
        7 to "16:10-17:00",
        8 to "17:10-18:00",
        9 to "19:00-19:50",
        10 to "20:00-20:50",
    )

    private val sectionTop: Map<Int, Float> = run {
        var y = 0f
        val tops = mutableMapOf<Int, Float>()
        for (section in 1..12) {
            tops[section] = y
            y += cardHeight
            // 午休/晚休分界留缝（具体值不影响本测试的断言）
            if (section == 4 || section == 8) y += 24f
        }
        tops
    }

    private val columnBottom = sectionTop.getValue(12) + cardHeight

    private fun span(startMinute: Int, endMinute: Int) = customTimeVerticalSpanDp(
        startMinute = startMinute,
        endMinute = endMinute,
        totalSections = 12,
        sectionTimes = sectionTimes,
        sectionTopDp = sectionTop,
        cardHeightPerSection = cardHeight,
        columnBottomDp = columnBottom,
    )

    @Test
    fun `结束时间等于最后一个锚点时不落到列底`() {
        val (top, height) = assertNotNull(span(startMinute = 19 * 60, endMinute = 20 * 60 + 50))
        assertEquals(sectionTop.getValue(9), top)
        assertEquals(sectionTop.getValue(10) + cardHeight, top + height)
        assertEquals(cardHeight * 2, height)
    }

    @Test
    fun `超出最后一个锚点按末段斜率延伸`() {
        val (top, height) = assertNotNull(span(startMinute = 19 * 60, endMinute = 21 * 60 + 30))
        val rate = cardHeight / 50f // 末段 20:00→20:50，高差一节
        assertEquals(sectionTop.getValue(9), top)
        assertEquals(sectionTop.getValue(10) + cardHeight + 40f * rate, top + height, 0.01f)
    }

    @Test
    fun `首尾之外仍被限制在列内`() {
        val (top, height) = assertNotNull(span(startMinute = 6 * 60, endMinute = 23 * 60))
        assertEquals(0f, top)
        assertEquals(columnBottom, top + height)
    }
}
