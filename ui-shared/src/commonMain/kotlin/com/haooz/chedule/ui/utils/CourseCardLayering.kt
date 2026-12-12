package com.haooz.chedule.ui.utils

import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.CourseTimeResolver
import com.haooz.chedule.data.model.pickNonCurrentWeekCourse

/**
 * 全应用的卡片顺序只有两种语义，且都从本文件推导：
 *
 * 1. **叠压序**（[cardLayerOrder]，从底到顶）—— 两张卡在同一格上叠住时谁压谁；
 * 2. **摊开序**（[cardLayerDisplayComparatorBy]）—— 叠压序的镜像，最上面那张排最前，
 *    给展开浮层的并排列与列表用。
 */

/** 一张卡在叠压序里需要的最小信息：稳定 id、真实起止分钟、本周是否生效。 */
internal data class CardLayerItem(
    val id: String,
    val startMinute: Int,
    val endMinute: Int,
    val isActive: Boolean,
)

/**
 * 唯一的叠压规则（从底到顶）：
 * 1. 本周压非本周；
 * 2. 开始越早越靠上（晚开始的先画，被早开始的盖住半截时仍能露出来）；
 * 3. 同开始：结束越早（越短）越靠上，短卡完整可见，长卡向下延伸；
 * 4. 最后按 id，保证同一时刻的卡在任何页面顺序都一致。
 */
internal fun cardLayerComparator(): Comparator<CardLayerItem> = Comparator { a, b ->
    compareValuesBy(
        a,
        b,
        { if (it.isActive) 1 else 0 },
        { -it.startMinute },
        { -it.endMinute },
        { it.id },
    )
}

/** 从底到顶的 id 序列。 */
internal fun cardLayerOrder(items: List<CardLayerItem>): List<String> =
    items.sortedWith(cardLayerComparator()).map { it.id }

/**
 * 同上，但保留调用方自己的对象（今日页时间轴、展开链用它排序后再取原对象）。
 *
 * 取不到 [CardLayerItem] 的（时间写坏的脏数据）一律垫底 —— 它本来也画不出位置。
 */
internal fun <T> cardLayerComparatorBy(toItem: (T) -> CardLayerItem?): Comparator<T> {
    val base = cardLayerComparator()
    return Comparator { a, b ->
        val itemA = toItem(a)
        val itemB = toItem(b)
        when {
            itemA == null && itemB == null -> 0
            itemA == null -> -1
            itemB == null -> 1
            else -> base.compare(itemA, itemB)
        }
    }
}

/** id → 层级（0 起，越大越靠上），直接喂 zIndex。 */
internal fun cardLayerRanks(items: List<CardLayerItem>): Map<String, Int> =
    cardLayerOrder(items).withIndex().associate { (index, id) -> id to index }

/**
 * 摊开序：叠压序的镜像，最上面的一张排最前。
 *
 * 展开浮层摊开一摞时，用户的参照是「刚才压在最上面的是哪张」，不是「哪张开始得早」，
 * 所以并排列从左到右、列表从上到下都走这一份。传进来的 [order] 必须是同一摞卡的
 * [cardLayerOrder]；里面没有的 id 排在最后，再按 id 收口。
 */
internal fun <T> cardLayerDisplayComparatorBy(
    order: List<String>,
    idOf: (T) -> String,
): Comparator<T> {
    val ranks = order.withIndex().associate { (index, id) -> id to index }
    return Comparator { a, b ->
        val rankA = ranks[idOf(a)] ?: -1
        val rankB = ranks[idOf(b)] ?: -1
        // 层级大的在前；缺层级的都算 -1，退回按 id 收口
        if (rankA != rankB) rankB.compareTo(rankA) else idOf(a).compareTo(idOf(b))
    }
}

// ── 取值口径：课程 / 日程 → 层序项 ───────────────────────────────────

/**
 * 课程的层序项。时间一律走 [CourseTimeResolver]（自定义时间优先、跨午夜补到次日）；
 * 节次表缺这一节时退回节次折算，保证排序永远有值、不会因为脏数据翻脸。
 */
internal fun Course.cardLayerItem(week: Int, sectionTimes: Map<Int, String>): CardLayerItem {
    val range = CourseTimeResolver.minuteRange(this, sectionTimes)
    return CardLayerItem(
        id = id,
        startMinute = range?.first ?: (startSection * 60),
        endMinute = range?.second ?: ((endSection + 1) * 60),
        isActive = isActiveInWeek(week),
    )
}

/** 日程只活在当天，一律算本周；时间写坏的日程没有位置，也就不进层序。 */
internal fun AgendaItem.cardLayerItem(): CardLayerItem? =
    minuteRange()?.let { (start, end) -> CardLayerItem(id, start, end, isActive = true) }

/**
 * 一天（一列）的层序表：课程与日程混算，同一份公式。
 * 视图拿到它只查表喂 `zIndex`，不自己再算一遍。
 */
internal fun cardLayerRanksOf(
    courses: List<Course>,
    agenda: List<AgendaItem>,
    week: Int,
    sectionTimes: Map<Int, String>,
): Map<String, Int> = cardLayerRanks(
    buildList {
        courses.forEach { add(it.cardLayerItem(week, sectionTimes)) }
        agenda.forEach { item -> item.cardLayerItem()?.let(::add) }
    }
)

/**
 * 同一格叠着的几张里该露出哪一张：**叠压序最上面那张**。
 */
internal fun pickCardRepresentative(
    group: List<Course>,
    week: Int,
    cancelledIds: Set<String>,
    sectionTimes: Map<Int, String>,
): Course {
    val currentWeek = group.filter { it.isActiveInWeek(week) }
    if (currentWeek.isEmpty()) return pickNonCurrentWeekCourse(group, week) ?: group.first()
    val visible = currentWeek.filterNot { it.id in cancelledIds }.ifEmpty { currentWeek }
    return visible.maxWith(cardLayerComparatorBy { it.cardLayerItem(week, sectionTimes) })
}
