package com.haooz.chedule.ui.utils

import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 网格卡片、时间轴卡片、今日页时间轴、展开浮层的并排列与列表 —— 全都吃这一份顺序。
 *
 * 这里锁的是「几个界面看到的是同一摞」：叠压序（底→顶）由 [cardLayerRanksOf] 算，
 * 摊开序（顶→底）就是它的镜像，不许任何一处另行拼比较公式。
 */
class CardLayerOrderTest {

    private val sectionTimes = Course.defaultSectionTimes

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

    // ── 摊开序：叠压序的镜像 ─────────────────────────────────────────

    @Test
    fun `摊开序把压在最上面的那张排在首位`() {
        val bottom = CardLayerItem("bottom", 480, 600, isActive = true)
        val middle = CardLayerItem("middle", 540, 660, isActive = true)
        val top = CardLayerItem("top", 600, 660, isActive = true)
        val order = cardLayerOrder(listOf(bottom, middle, top))

        val displayed = listOf(bottom, middle, top)
            .sortedWith(cardLayerDisplayComparatorBy(order) { it.id })
            .map { it.id }

        assertEquals(order.asReversed(), displayed)
    }

    @Test
    fun `摊开序里没有层级的卡排在最后`() {
        val known = CardLayerItem("known", 480, 600, isActive = true)
        val order = cardLayerOrder(listOf(known))

        val displayed = listOf("stray", "known")
            .sortedWith(cardLayerDisplayComparatorBy(order) { it })

        assertEquals(listOf("known", "stray"), displayed)
    }

    // ── 取值口径：课程 / 日程混算 ────────────────────────────────────

    @Test
    fun `课程按真实起止分钟参与层序`() {
        // 同为第 3-4 节，但自定义时间课从 09:30 开始、节次课从 10:00 开始
        val custom = course("custom", startSection = 3, endSection = 4)
            .copy(isCustomTime = true, customStartTime = "09:30", customEndTime = "10:30")
        val section = course("section", startSection = 3, endSection = 4)

        val ranks = cardLayerRanksOf(
            courses = listOf(custom, section),
            agenda = emptyList(),
            week = 5,
            sectionTimes = sectionTimes,
        )

        assertTrue(ranks.getValue("custom") > ranks.getValue("section"), "开始早的压在上面")
    }

    @Test
    fun `日程与课程同一张层序表`() {
        val earlyCourse = course("course", startSection = 1, endSection = 2) // 08:00-09:30
        val laterAgenda = agenda("agenda", "08:20", "09:00")

        val ranks = cardLayerRanksOf(
            courses = listOf(earlyCourse),
            agenda = listOf(laterAgenda),
            week = 5,
            sectionTimes = sectionTimes,
        )

        assertTrue(ranks.getValue("course") > ranks.getValue("agenda"), "日程不永远压住课")
    }

    @Test
    fun `时间写坏的日程不进层序且排序垫底`() {
        val good = agenda("good", "08:00", "09:00")
        val broken = agenda("broken", "八点", "九点")

        val ranks = cardLayerRanksOf(
            courses = emptyList(),
            agenda = listOf(good, broken),
            week = 5,
            sectionTimes = sectionTimes,
        )

        assertEquals(setOf("good"), ranks.keys)
        // 叠压序是「底 → 顶」：垫底 = 排在前面
        val ordered = listOf(good, broken)
            .sortedWith(cardLayerComparatorBy { it.cardLayerItem() })
            .map { it.id }
        assertEquals(listOf("broken", "good"), ordered)
    }

    // ── 同格折叠：露出的那张必须是顶层 ───────────────────────────────

    @Test
    fun `同格露出的就是摊开后最前面那张`() {
        val a = course("a", startSection = 3, endSection = 4)
        val b = course("b", startSection = 3, endSection = 4)
        val c = course("c", startSection = 3, endSection = 4)

        val representative = pickCardRepresentative(listOf(a, b, c), 5, emptySet(), sectionTimes)
        val order = cardLayerRanksOf(listOf(a, b, c), emptyList(), 5, sectionTimes)
        val first = listOf(a, b, c)
            .sortedWith(cardLayerDisplayComparatorBy(cardLayerOrder(listOf(a, b, c).map { it.cardLayerItem(5, sectionTimes) })) { it.id })
            .first()

        assertEquals(representative.id, first.id)
        assertEquals(2, order.getValue(representative.id), "同格里露出的那张必须是层级最高的一张")
    }

    @Test
    fun `调休取消的课不占同格位置`() {
        val a = course("a", startSection = 3, endSection = 4)
        val b = course("b", startSection = 3, endSection = 4)

        val representative = pickCardRepresentative(listOf(a, b), 5, cancelledIds = setOf("b"), sectionTimes)

        assertEquals("a", representative.id)
    }

    @Test
    fun `同格只有取消课时仍露一张`() {
        val a = course("a", startSection = 3, endSection = 4)
        val b = course("b", startSection = 3, endSection = 4)

        val representative = pickCardRepresentative(listOf(a, b), 5, setOf("a", "b"), sectionTimes)

        assertEquals("b", representative.id, "都没了也不能空着，按叠压序露顶层")
    }

    private fun course(id: String, startSection: Int, endSection: Int) = Course(
        id = id,
        name = id,
        classroom = "",
        teacher = "",
        dayOfWeek = 1,
        startSection = startSection,
        endSection = endSection,
        startWeek = 1,
        endWeek = 16,
        weekType = Course.WEEK_TYPE_ALL,
        colorRes = 0L,
    )

    private fun agenda(id: String, start: String, end: String) = AgendaItem(
        id = id,
        title = id,
        date = "2026-09-01",
        startTime = start,
        endTime = end,
    )
}
