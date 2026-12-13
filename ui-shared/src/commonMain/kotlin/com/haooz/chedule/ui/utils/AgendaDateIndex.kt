package com.haooz.chedule.ui.utils

import com.haooz.chedule.data.model.AgendaItem
import kotlinx.datetime.LocalDate

/** 只索引源数据，不随翻页缓存查询日期或展开无限重复的日程。 */
internal class AgendaDateIndex(agendaItems: List<AgendaItem>) {
    private class Entry(val position: Int, val item: AgendaItem, val anchor: LocalDate)

    private val byDate = mutableMapOf<LocalDate, MutableList<Entry>>()
    private val repeating = mutableListOf<Entry>()

    init {
        agendaItems.forEachIndexed { position, item ->
            val anchor = item.anchorDate() ?: return@forEachIndexed
            val entry = Entry(position, item, anchor)
            if (item.exam != null || item.repeat == null) {
                byDate.getOrPut(anchor) { mutableListOf() }.add(entry)
            } else {
                repeating.add(entry)
            }
        }
    }

    fun hasExamOn(date: LocalDate?): Boolean =
        date != null && byDate[date]?.any { it.item.exam != null } == true

    fun on(date: LocalDate): List<AgendaItem> {
        val fixed = byDate[date].orEmpty()
        if (fixed.isEmpty() && repeating.isEmpty()) return emptyList()
        // 两组本来就按源顺序排列，按原位置合并，避免同日卡片因重复规则改变层级。
        return buildList {
            var next = 0
            for (entry in repeating) {
                if (date < entry.anchor || !entry.item.occursOn(date)) continue
                while (next < fixed.size && fixed[next].position < entry.position) {
                    add(fixed[next++].item)
                }
                add(entry.item)
            }
            while (next < fixed.size) add(fixed[next++].item)
        }
    }
}
