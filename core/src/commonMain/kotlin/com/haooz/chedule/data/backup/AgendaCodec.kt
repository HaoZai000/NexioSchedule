package com.haooz.chedule.data.backup

import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.AgendaRepeat
import com.haooz.chedule.data.model.ExamCourseLink
import com.haooz.chedule.data.model.ExamInfo
import com.haooz.chedule.data.model.truncateAgendaLocation
import com.haooz.chedule.data.model.truncateAgendaTitle
import com.haooz.chedule.data.model.truncateNote
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.util.parseHmMinutes
import com.haooz.chedule.data.util.parseJsonArray
import com.haooz.chedule.data.util.parseJsonElement
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * 日程落库与备份共用同一份字段清单。
 *
 * 日程是**全局数据**：不挂课表、不随课表切换，只在全量备份里出现（单课表备份与分享都不带它）。
 * 字段名是备份格式契约，改名等于换格式，旧备份就读不回来了。
 */

/** 全量备份里的日程键；值与 [encodeAgendaItems] 的输出逐字相同。 */
const val AGENDA_ITEMS_KEY = "agenda_items"

internal fun encodeAgendaItems(items: List<AgendaItem>): String {
    val array = JsonArray(items.map { item ->
        val fields = buildMap {
            put("id", JsonPrimitive(item.id))
            put("title", JsonPrimitive(item.title))
            put("date", JsonPrimitive(item.date))
            put("start", JsonPrimitive(item.startTime))
            put("end", JsonPrimitive(item.endTime))
            // 后加字段：老数据缺键，读时兜空串
            put("location", JsonPrimitive(item.location))
            put("note", JsonPrimitive(item.note))
            // 后加字段：缺键 = NO_COLOR（跟随主题）
            put("color", JsonPrimitive(item.color))
            // 后加字段：缺键 / null = 不提醒
            put("reminder", item.reminderMinutes?.let { JsonPrimitive(it) } ?: JsonNull)
            item.exam?.let { exam ->
                put("exam", JsonObject(buildMap {
                    put("seat", JsonPrimitive(exam.seat))
                    // 后加字段：缺键 = 空串（继续用地点/座位拼第一行）
                    if (exam.summary.isNotBlank()) put("summary", JsonPrimitive(exam.summary))
                    exam.linkedCourse?.let { course ->
                        put("linkedCourse", JsonObject(mapOf(
                            "id" to JsonPrimitive(course.id),
                            "name" to JsonPrimitive(course.name),
                        )))
                    }
                }))
            }
            // 后加字段：缺键 / null = 不重复；普通日程与老格式逐字一致
            item.repeat?.takeIf { item.exam == null }?.let { repeat ->
                put(
                    "repeat",
                    JsonObject(
                        buildMap {
                            put("unit", JsonPrimitive(repeat.unit))
                            put("interval", JsonPrimitive(repeat.interval))
                            if (repeat.days.isNotEmpty()) {
                                put("days", JsonArray(repeat.days.map { JsonPrimitive(it) }))
                            }
                            if (repeat.monthDays.isNotEmpty()) {
                                put("monthDays", JsonArray(repeat.monthDays.map { JsonPrimitive(it) }))
                            }
                            if (repeat.unit == AgendaRepeat.MONTHLY_WEEKDAY) {
                                put("ordinal", JsonPrimitive(repeat.ordinal))
                            }
                            repeat.until?.let { put("until", JsonPrimitive(it)) }
                            repeat.count?.let { put("count", JsonPrimitive(it)) }
                            if (repeat.unit == AgendaRepeat.YEARLY) {
                                put("month", JsonPrimitive(repeat.month))
                                if (repeat.months.isNotEmpty()) {
                                    put("months", JsonArray(repeat.months.map { JsonPrimitive(it) }))
                                }
                            }
                        }
                    )
                )
            }
            put("modified", JsonPrimitive(item.lastModified))
        }
        JsonObject(fields)
    })
    return array.toString()
}

/** 读盘与恢复共用：坏一条丢一条 —— 日程是附加数据，不能因为它让整个今日页或整份备份起不来。 */
internal fun decodeAgendaItems(text: String): List<AgendaItem> {
    if (text.isBlank()) return emptyList()
    val parsed = runCatching { parseJsonArray(text) }.getOrElse { error ->
        NexioLog.w(TAG, "agenda decode failed: ${error.message}")
        return emptyList()
    }
    return parsed.mapNotNull { element ->
        val obj = element as? JsonObject ?: return@mapNotNull null
        obj.toAgendaItem()
    }.distinctBy { it.id }
}

/** 恢复前的容器校验：必须是一段 JSON 数组、元素都是对象；坏条目留给 [decodeAgendaItems] 逐条丢。 */
internal fun validateAgendaItemsValue(raw: Any?) {
    val text = raw as? String
        ?: throw IllegalArgumentException("Invalid agenda backup entry")
    require(isAgendaItemsTextValid(text)) {
        "Invalid agenda backup entry"
    }
}

/** 容器本身是否合法（数组 + 元素为对象）。导出时用它判断原样快照能不能直接用。 */
internal fun isAgendaItemsTextValid(text: String): Boolean = runCatching {
    val parsed = parseJsonElement(text)
    parsed is JsonArray && parsed.all { it is JsonObject }
}.getOrDefault(false)

/** 备份里的日程条数，供恢复确认摘要使用；解析不出来按 0。 */
fun agendaItemsCountInBackup(data: Map<String, Any>): Int =
    (data[AGENDA_ITEMS_KEY] as? String)?.let { decodeAgendaItems(it).size } ?: 0

private const val TAG = "AgendaCodec"

private fun JsonObject.toAgendaItem(): AgendaItem? {
    val id = runCatching { this["id"]!!.jsonPrimitive.content }.getOrNull()
        ?.takeIf { it.isNotBlank() } ?: return null
    val date = runCatching { this["date"]!!.jsonPrimitive.content }.getOrNull()
        ?: return null
    // 日期解析不过说明这条是脏数据，直接丢；保留它只会在分组时炸
    val anchor = runCatching { LocalDate.parse(date) }.getOrNull() ?: return null
    // 只要有 exam 对象就是考试；忽略旧版 scheduleId，原课表已删除也照常保留。
    val exam = when (val raw = this["exam"]) {
        null, JsonNull -> null
        is JsonObject -> ExamInfo(
            seat = (raw["seat"] as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty(),
            summary = (raw["summary"] as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty(),
            linkedCourse = (raw["linkedCourse"] as? JsonObject)?.toExamCourseLink(),
        )
        else -> return null
    }
    val start = runCatching { this["start"]!!.jsonPrimitive.content }.getOrNull()
        ?.takeIf { parseHmMinutes(it) != null } ?: return null
    val end = runCatching { this["end"]!!.jsonPrimitive.content }.getOrNull()
        ?.takeIf { parseHmMinutes(it) != null } ?: start
    return AgendaItem(
        id = id,
        title = runCatching { this["title"]!!.jsonPrimitive.content }.getOrNull()
            .orEmpty().truncateAgendaTitle(),
        date = date,
        startTime = start,
        endTime = end,
        location = runCatching { this["location"]!!.jsonPrimitive.content }.getOrNull()
            .orEmpty().truncateAgendaLocation(),
        note = runCatching { this["note"]!!.jsonPrimitive.content }.getOrNull()
            .orEmpty().truncateNote(),
        // 老数据无 color 键：按 NO_COLOR，别把 0 当黑色
        color = runCatching { this["color"]!!.jsonPrimitive.content.toLong() }.getOrNull()
            ?: AgendaItem.NO_COLOR,
        // 老数据无 reminder 键，或存的是 JsonNull：都是「不提醒」
        reminderMinutes = runCatching { this["reminder"]?.jsonPrimitive?.content?.toInt() }
            .getOrNull()?.takeIf { it >= 0 },
        // 老数据无 repeat 键 = 不重复；坏规则按不重复处理，规则本身不该拖垮整条日程
        repeat = if (exam == null) (this["repeat"] as? JsonObject)?.toAgendaRepeat(anchor) else null,
        lastModified = runCatching { this["modified"]!!.jsonPrimitive.content.toLong() }
            .getOrNull() ?: 0L,
        exam = exam,
    ).takeIf { exam == null || it.minuteRange() != null }
}

private fun JsonObject.toExamCourseLink(): ExamCourseLink? {
    val id = (this["id"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return null
    val name = (this["name"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return null
    if (id.isBlank() || name.isBlank()) return null
    return ExamCourseLink(id, name)
}

/** 重复规则容错读：字段缺失/越界由 [AgendaRepeat.normalized] 夹回，单位不认识则整条丢掉。 */
private fun JsonObject.toAgendaRepeat(anchor: LocalDate): AgendaRepeat? {
    val unit = runCatching { this["unit"]!!.jsonPrimitive.content.toInt() }.getOrNull()
        ?: return null
    return AgendaRepeat(
        unit = unit,
        interval = runCatching { this["interval"]!!.jsonPrimitive.content.toInt() }.getOrNull() ?: 1,
        days = (this["days"] as? JsonArray).orEmpty()
            .mapNotNull { runCatching { it.jsonPrimitive.content.toInt() }.getOrNull() },
        monthDays = (this["monthDays"] as? JsonArray).orEmpty()
            .mapNotNull { runCatching { it.jsonPrimitive.content.toInt() }.getOrNull() },
        ordinal = runCatching { this["ordinal"]!!.jsonPrimitive.content.toInt() }.getOrNull() ?: 1,
        month = runCatching { this["month"]!!.jsonPrimitive.content.toInt() }.getOrNull() ?: 0,
        months = (this["months"] as? JsonArray).orEmpty()
            .mapNotNull { runCatching { it.jsonPrimitive.content.toInt() }.getOrNull() },
        until = (this["until"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() },
        count = runCatching { this["count"]!!.jsonPrimitive.content.toInt() }.getOrNull(),
    ).normalized(anchor)
}
