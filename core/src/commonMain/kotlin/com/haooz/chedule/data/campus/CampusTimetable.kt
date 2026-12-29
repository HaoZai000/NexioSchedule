package com.haooz.chedule.data.campus

import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.truncateNote
import com.haooz.chedule.data.platform.displayText

internal const val MAX_WEEKS = 30

/** 整学期和按周返回的课表共用行映射、相邻节次合并和课程标识规则。 */
internal class CampusTimetable(
    private val pack: CampusPack,
    private val spec: CampusTimetableSpec,
    private val maxSections: Int,
    private val term: String,
) {
    private val occurrences = mutableListOf<Occurrence>()
    var skippedRows = 0
        private set

    fun semester(rows: List<*>, env: Map<String, Any?>, totalWeeks: Int?): Int {
        var lastWeek = 0
        for (raw in rows) {
            val row = env + ("row" to raw)
            val day = day(row) ?: continue
            val weeks = spec.row.weeks?.evalIn(pack, row) as? List<*> ?: continue
            val valid = weeks.mapNotNull(::toIntOrNull).filter { it in 1..(totalWeeks ?: MAX_WEEKS) }.distinct()
            if (valid.isEmpty()) continue
            lastWeek = maxOf(lastWeek, valid.max())
            // once 不向行表达式注入 week。同一行的名称、节次等字段只需求值一次。
            val item = occurrence(day, valid.first(), row)
            if (item == null) {
                skippedRows += valid.size
                continue
            }
            for (week in valid) occurrences += item.copy(week = week)
        }
        return totalWeeks ?: lastWeek
    }

    fun week(week: Int, total: Int, env: Map<String, Any?>) {
        val reportedWeek = spec.weekNumber?.let { toInt(it.evalIn(pack, env), "weekNumber") } ?: week
        val reportedTotal = toInt(checkNotNull(spec.totalWeeks).evalIn(pack, env), "totalWeeks")
        val reportedTerm = toText(spec.term.evalIn(pack, env)).trim()
        check(reportedWeek == week && reportedTotal == total && reportedTerm == term) {
            displayText("第 $week 周课表数据不一致，请稍后重试", "Week $week data is inconsistent, try again later",
                "第 $week 週課表資料不一致，請稍後再試", "第 $week 週課表資料不一致，請稍後再試",
                "第 $week 週の時間割データが一致しません。後でもう一度お試しください")
        }
        fun append(rows: List<*>, bucket: Int? = null) {
            for (raw in rows) {
                val row = env + ("row" to raw)
                val day = bucket ?: day(row) ?: continue
                val item = occurrence(day, week, row)
                if (item == null) skippedRows++ else occurrences += item
            }
        }

        val body = env["body"]
        if (spec.rows != null) {
            val rows = spec.rows.evalIn(pack, env)
            // 允许整周返回 JSON null。对象缺少列表节点仍是协议错误。
            if (body == null && rows == null) return
            append(rows as? List<*> ?: invalidTimetable())
        } else {
            val days = body as? Map<*, *> ?: invalidTimetable()
            spec.days.forEachIndexed { index, key ->
                val rows = days[key] ?: return@forEachIndexed
                append(rows as? List<*> ?: invalidTimetable(), index + 1)
            }
        }
    }

    private fun day(row: Map<String, Any?>) =
        toIntOrNull(spec.row.day?.evalIn(pack, row))?.takeIf { it in 1..7 }

    private data class Occurrence(
        val dayOfWeek: Int,
        val startSection: Int,
        val endSection: Int,
        val week: Int,
        val name: String,
        val code: String,
        val group: String,
        val teacher: String,
        val room: String,
        val note: String,
        val customStartTime: String? = null,
        val customEndTime: String? = null,
    )

    private fun occurrence(dayOfWeek: Int, week: Int, rowEnv: Map<String, Any?>): Occurrence? {
        val row = spec.row
        val name = toText(row.name.evalIn(pack, rowEnv)).trim()
        if (name.isEmpty()) return null
        val sections = row.sections.evalIn(pack, rowEnv) as? List<*> ?: return null
        if (sections.size < 2) return null
        val start = toIntOrNull(sections[0]) ?: return null
        val end = toIntOrNull(sections[1]) ?: return null
        if (start !in 1..end || end > maxSections) return null
        val rawStart = row.startTime?.let { normalizeClock(toText(it.evalIn(pack, rowEnv)).trim()) }
        val rawEnd = row.endTime?.let { normalizeClock(toText(it.evalIn(pack, rowEnv)).trim()) }
        val customStart = rawStart?.takeIf { s -> rawEnd != null && s < rawEnd }
        val customEnd = if (customStart != null) rawEnd else null
        return Occurrence(
            dayOfWeek = dayOfWeek,
            startSection = start,
            endSection = end,
            week = week,
            name = name,
            code = toText(row.code.evalIn(pack, rowEnv)).trim(),
            group = toText(row.group.evalIn(pack, rowEnv)).trim(),
            teacher = toText(row.teacher.evalIn(pack, rowEnv)).trim(),
            room = toText(row.room.evalIn(pack, rowEnv)).trim(),
            note = toText(row.note.evalIn(pack, rowEnv)).trim().truncateNote(),
            customStartTime = customStart,
            customEndTime = customEnd,
        )
    }

    /** 把同一天、同一课程且首尾相接的节次（如第 1 节与第 2 节）合并成 1-2 节；带真实时间时仅时间连续的才合并。 */
    private fun mergeAdjacent(occurrences: List<Occurrence>): List<Occurrence> {
        val keyed = occurrences.groupBy { o ->
            listOf(o.dayOfWeek, o.week, o.name, o.code, o.group, o.teacher, o.room, o.note)
        }
        val out = ArrayList<Occurrence>()
        for (group in keyed.values) {
            val sorted = group.sortedWith(compareBy({ it.startSection }, { it.endSection }))
            var current: Occurrence? = null
            for (o in sorted) {
                val cur = current
                if (cur != null && o.startSection <= cur.endSection + 1 && canMergeAdjacent(cur, o)) {
                    current = cur.copy(
                        endSection = maxOf(cur.endSection, o.endSection),
                        customEndTime = o.customEndTime ?: cur.customEndTime,
                    )
                } else {
                    cur?.let { out += it }
                    current = o
                }
            }
            current?.let { out += it }
        }
        return out
    }

    /** 均无真实时间按节次直接合并；都有真实时间时要求前一段结束时刻等于后一段开始时刻。 */
    private fun canMergeAdjacent(a: Occurrence, b: Occurrence): Boolean {
        // 行映射保证起止时间成对出现，普通课两端都为 null。
        return a.customEndTime == b.customStartTime
    }

    fun courses(now: Long, importId: String = pack.id): List<Course> {
        val items = if (spec.mergeAdjacent) mergeAdjacent(occurrences) else occurrences
        // 同一键同时用于跨周合并和生成持久 ID，保持既有字段顺序。
        val grouped = items.groupBy { item ->
            listOf(pack.id, term, item.code.ifBlank { "name:${item.name}" }, item.group, item.dayOfWeek,
                item.startSection, item.endSection, item.room, item.teacher,
                item.customStartTime.orEmpty(), item.customEndTime.orEmpty()).joinToString("|")
        }
        return grouped.map { (key, group) ->
            val slot = group.first()
            val weeks = group.map { it.week }.distinct().sorted()
            val id = CampusCourseMerger.prefixFor(importId) + md5Hex(key).take(16)
            val customTime = slot.customStartTime != null && slot.customEndTime != null
            Course(
                id = id,
                name = slot.name.take(60),
                classroom = slot.room.take(40),
                teacher = slot.teacher.take(40),
                dayOfWeek = slot.dayOfWeek,
                startSection = slot.startSection,
                endSection = slot.endSection,
                startWeek = weeks.first(),
                endWeek = weeks.last(),
                weekType = Course.WEEK_TYPE_ALL,
                colorRes = Course.colorForName(slot.name),
                selectedWeeks = weeks,
                lastModified = now,
                isCustomTime = customTime,
                customStartTime = slot.customStartTime,
                customEndTime = slot.customEndTime,
                note = group.firstNotNullOfOrNull { it.note.takeIf(String::isNotEmpty) }.orEmpty(),
            )
        }
    }
}

internal fun invalidTimetable(): Nothing = error(
    displayText("课表响应格式不正确", "Unexpected timetable response", "課表回應格式不正確",
        "課表回應格式不正確", "時間割の応答形式が不正です")
)

/** 支持字符串 `HH:mm-HH:mm` 与 `{number, start/startTime, end/endTime}` 两种包内格式。 */
internal fun parseTimeSlots(value: Any?): List<CampusTimeSlot> {
    val raw = value as? List<*> ?: return emptyList()
    val out = LinkedHashMap<Int, CampusTimeSlot>()
    raw.forEachIndexed { index, item ->
        val slot = when (item) {
            is String -> parseTimeSlot(index + 1, item)
            is Map<*, *> -> {
                val number = toIntOrNull(item["number"]) ?: (index + 1)
                val start = toText(item["start"] ?: item["startTime"]).trim()
                val end = toText(item["end"] ?: item["endTime"]).trim()
                normalizeTimeSlot(number, start, end)
            }
            else -> null
        }
        if (slot != null) out[slot.number] = slot
    }
    return out.values.sortedBy { it.number }
}

private fun parseTimeSlot(number: Int, raw: String): CampusTimeSlot? {
    val match = Regex("^\\s*(\\d{1,2}:\\d{2})\\s*[-—~]\\s*(\\d{1,2}:\\d{2})\\s*$").find(raw) ?: return null
    return normalizeTimeSlot(number, match.groupValues[1], match.groupValues[2])
}

private fun normalizeTimeSlot(number: Int, rawStart: String, rawEnd: String): CampusTimeSlot? {
    val start = normalizeClock(rawStart) ?: return null
    val end = normalizeClock(rawEnd) ?: return null
    if (number !in 1..30 || start >= end) return null
    return CampusTimeSlot(number, start, end)
}

private val clockPattern = Regex("""([01]?[0-9]|2[0-3]):?([0-5][0-9])""")

internal fun normalizeClock(raw: String): String? {
    val (hour, minute) = clockPattern.matchEntire(raw.trim())?.destructured ?: return null
    return hour.padStart(2, '0') + ":" + minute
}
