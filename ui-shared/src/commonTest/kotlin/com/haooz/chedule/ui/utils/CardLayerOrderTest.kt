package com.haooz.chedule.ui.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 全应用唯一的卡片叠压规则。网格、时间轴、今日页、展开浮层、逐卡截图都吃这一份，
 * 这里锁死四条：本周压非本周、开始越早越靠上、同开始短卡靠上、最后按 id 稳定。
 */
class CardLayerOrderTest {

    @Test
    fun `本周永远压在本周之外的卡上面`() {
        val otherWeek = CardLayerItem("other", startMinute = 480, endMinute = 600, isActive = false)
        val current = CardLayerItem("current", startMinute = 480, endMinute = 600, isActive = true)

        val ranks = cardLayerRanks(listOf(otherWeek, current))

        assertTrue(ranks.getValue("current") > ranks.getValue("other"))
    }

    @Test
    fun `开始越早越靠上`() {
        val early = CardLayerItem("early", startMinute = 480, endMinute = 600, isActive = true)
        val late = CardLayerItem("late", startMinute = 600, endMinute = 660, isActive = true)

        val ranks = cardLayerRanks(listOf(early, late))

        assertTrue(ranks.getValue("early") > ranks.getValue("late"))
    }

    @Test
    fun `同开始短卡靠上`() {
        val long = CardLayerItem("long", startMinute = 480, endMinute = 660, isActive = true)
        val short = CardLayerItem("short", startMinute = 480, endMinute = 540, isActive = true)

        val ranks = cardLayerRanks(listOf(long, short))

        assertTrue(ranks.getValue("short") > ranks.getValue("long"), "短卡完整可见，长卡向下延伸")
    }

    @Test
    fun `完全同时间按 id 稳定`() {
        val a = CardLayerItem("a", startMinute = 480, endMinute = 600, isActive = true)
        val b = CardLayerItem("b", startMinute = 480, endMinute = 600, isActive = true)

        // 顺序与传入顺序无关，任何页面同一份数据都得到同一层序
        assertEquals(
            cardLayerRanks(listOf(a, b)),
            cardLayerRanks(listOf(b, a)),
        )
        assertEquals(cardLayerOrder(listOf(a, b)), listOf("a", "b"))
    }

    @Test
    fun `层级从 0 起且唯一`() {
        val items = listOf(
            CardLayerItem("a", 480, 600, isActive = true),
            CardLayerItem("b", 480, 600, isActive = true),
            CardLayerItem("c", 540, 660, isActive = false),
        )

        val ranks = cardLayerRanks(items)

        assertEquals(items.map { it.id }.toSet(), ranks.keys)
        assertEquals(listOf(0, 1, 2), ranks.values.sorted())
    }
}
