package com.haooz.chedule.ui.utils

/** 一张卡在叠压序里需要的最小信息：稳定 id、真实起止分钟、本周是否生效。 */
internal data class CardLayerItem(
    val id: String,
    val startMinute: Int,
    val endMinute: Int,
    val isActive: Boolean,
)

/**
 * 全应用唯一的卡片叠压规则（从底到顶）：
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

/** 同上，但保留调用方自己的对象（今日页时间轴、展开链用它排序后再取原对象）。 */
internal fun <T> cardLayerComparatorBy(toItem: (T) -> CardLayerItem): Comparator<T> {
    val base = cardLayerComparator()
    return Comparator { a, b -> base.compare(toItem(a), toItem(b)) }
}

/** id → 层级（0 起，越大越靠上），直接喂 zIndex / sourceOrder。 */
internal fun cardLayerRanks(items: List<CardLayerItem>): Map<String, Int> =
    cardLayerOrder(items).withIndex().associate { (index, id) -> id to index }
