package com.haooz.chedule.data.backup

import com.haooz.chedule.data.util.jsonToPlainValue
import com.haooz.chedule.data.util.parseJsonObject

/**
 * 「导入课表」JSON 解析 —— 跨平台（kotlinx-serialization）实现。
 *
 * ## 兼容性红线
 * **落盘/输入 JSON 格式一个字节都不改**，只把「Gson 库调用」换成 `JsonSupport` 的
 * `parseJsonObject` + `jsonToPlainValue`。后者的 plain 值类型（String/Double/Boolean/
 * LinkedHashMap/List/null）与 Gson `Map<String,Any>` 的 plain 值**逐类一致**，
 * 故下游 `applyScheduleData` 消费 Map 值的逻辑（`as? Number`/`as? String`/`as? List`）不受影响。
 * round-trip 回归见 `core/src/jvmTest/.../ScheduleImportCodecTest.kt`（真实备份夹具）。
 */

/**
 * 解析「导入课表」粘贴的 JSON 文本。
 *
 * 返回 `Triple(是否成功, 提示消息, 课表数据 Map)`；数据供后续 `applyScheduleData` 写入。
 * 三类输入的判别逻辑与迁移前逐字一致：
 *  - 含 `semester_settings` / `teaching_week_reorganizations` → 本地单课表备份（走错入口，拒绝）
 *  - 含 `settings` / `courses` → 课表数据（其中「拾光格式」再经 [parseShiguangScheduleJson] 归一化）
 *  - 其他 → 无效格式
 */
fun parseFullScheduleJson(text: String): Triple<Boolean, String, Map<String, Any>?> {
    try {
        // Gson().fromJson(text, TypeToken<Map<String,Any>>) → parseJsonObject + jsonToPlainValue
        // （plain 值类型与 Gson 的 Map<String,Any> 一致）
        @Suppress("UNCHECKED_CAST")
        val data = jsonToPlainValue(parseJsonObject(text)) as Map<String, Any>

        if (data.containsKey("semester_settings") || data.containsKey("teaching_week_reorganizations")) {
            return Triple(false, "这是本地单课表备份，请使用本地备份恢复入口", null)
        }

        if (data.containsKey("settings") || data.containsKey("courses")) {
            // 拾光格式：有 courses + config（无 settings）
            if (data.containsKey("config") && data.containsKey("courses") && !data.containsKey("settings")) {
                return parseShiguangScheduleJson(data)
            }
            return Triple(true, "解析成功", data)
        }

        return Triple(false, "无效的课表数据格式", null)
    } catch (e: Exception) {
        return Triple(false, "解析失败: ${e.message}", null)
    }
}

/** 拾光 timeSlots 的一节（时间已解析成分钟，便于判断时段边界） */
private data class ShiguangSlot(
    val number: Int,
    val startTime: String,
    val endTime: String,
    val startMinutes: Int,
    val endMinutes: Int
)

/**
 * 相邻两节间隔超过这个分钟数即认为跨了时段（午休 / 晚休）。
 * 普通课间 5~20 分钟，午休一般 60 分钟以上，取 30 分钟两边都留余量。
 */
private const val SHIGUANG_PERIOD_GAP_MINUTES = 30

/** "HH:mm" → 当日分钟数；非法返回 null */
private fun parseShiguangClock(value: String): Int? {
    val parts = value.split(":")
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}

private fun parseShiguangSlots(raw: List<Map<String, Any>>?): List<ShiguangSlot> {
    if (raw.isNullOrEmpty()) return emptyList()
    return raw.mapNotNull { slot ->
        val number = (slot["number"] as? Number)?.toInt() ?: return@mapNotNull null
        val startTime = (slot["startTime"] as? String)?.trim() ?: return@mapNotNull null
        val endTime = (slot["endTime"] as? String)?.trim() ?: return@mapNotNull null
        val startMinutes = parseShiguangClock(startTime) ?: return@mapNotNull null
        val endMinutes = parseShiguangClock(endTime) ?: return@mapNotNull null
        if (number <= 0) return@mapNotNull null
        ShiguangSlot(number, startTime, endTime, startMinutes, endMinutes)
    }.sortedBy { it.number }
}

/**
 * 把扁平的节次表切成「上午 / 下午 / 晚上」三段，返回每段的节次列表（1~3 段）
 */
private fun splitShiguangPeriods(slots: List<ShiguangSlot>): List<List<ShiguangSlot>>? {
    if (slots.isEmpty()) return null
    // 全局节次按「第一段第一格 = 第 1 节」拼，源编号必须恰好是 1..N，否则整表错位
    if (slots.withIndex().any { (index, slot) -> slot.number != index + 1 }) return null

    val groups = mutableListOf<MutableList<ShiguangSlot>>()
    groups.add(mutableListOf(slots.first()))
    for (slot in slots.drop(1)) {
        val gap = slot.startMinutes - groups.last().last().endMinutes
        if (gap > SHIGUANG_PERIOD_GAP_MINUTES) {
            // 三段之后还有大间隔：一天其实是四段（如再加晚自习），骨架装不下
            if (groups.size >= 3) return null
            groups.add(mutableListOf(slot))
        } else {
            groups.last().add(slot)
        }
    }
    // TimeConfig 骨架单段上限 6 节（sanitize 会 coerceIn(0,6)），超了必然错位
    if (groups.any { it.size > 6 }) return null
    return groups
}

// 拾光格式 { courses, timeSlots, config } → 内部通用课表 map（纯逻辑，与 JSON 库无关）
private fun parseShiguangScheduleJson(data: Map<String, Any>): Triple<Boolean, String, Map<String, Any>?> {
    try {
        @Suppress("UNCHECKED_CAST")
        val shiguangCourses = data["courses"] as? List<Map<String, Any>>
        if (shiguangCourses.isNullOrEmpty()) {
            return Triple(false, "未找到课程数据", null)
        }

        @Suppress("UNCHECKED_CAST")
        val slots = parseShiguangSlots(data["timeSlots"] as? List<Map<String, Any>>)
        val slotByNumber = slots.associateBy { it.number }
        val periods = splitShiguangPeriods(slots)

        val courses = mutableListOf<Map<String, Any>>()
        for (sg in shiguangCourses) {
            val name = sg["name"] as? String ?: continue
            val teacher = sg["teacher"] as? String ?: ""
            val position = sg["position"] as? String ?: ""
            val day = (sg["day"] as? Number)?.toInt() ?: continue
            val startSection = (sg["startSection"] as? Number)?.toInt() ?: continue
            val endSection = (sg["endSection"] as? Number)?.toInt() ?: startSection
            @Suppress("UNCHECKED_CAST")
            val weeks = (sg["weeks"] as? List<Number>)?.map { it.toInt() } ?: emptyList()
            val color = (sg["color"] as? Number)?.toInt()

            if (weeks.isEmpty()) continue

            val courseMap = mutableMapOf<String, Any>(
                "name" to name,
                "teacher" to teacher,
                "classroom" to position,
                "dayOfWeek" to day,
                "startSection" to startSection,
                "endSection" to endSection,
                "selectedWeeks" to weeks,
                "shiguangColor" to (color ?: -1)
            )
            if (periods == null) {
                val startSlot = slotByNumber[startSection]
                val endSlot = slotByNumber[endSection]
                if (startSlot != null && endSlot != null) {
                    courseMap["isCustomTime"] = true
                    courseMap["customStartTime"] = startSlot.startTime
                    courseMap["customEndTime"] = endSlot.endTime
                }
            }
            courses.add(courseMap)
        }

        @Suppress("UNCHECKED_CAST")
        val config = data["config"] as? Map<String, Any>
        val settings = mutableMapOf<String, Any>()
        if (config != null) {
            (config["semesterStartDate"] as? String)?.let { settings["class_start_time"] = it }
            (config["semesterTotalWeeks"] as? Number)?.toInt()?.let { settings["total_weeks"] = it }
            (config["firstDayOfWeek"] as? Number)?.toInt()?.let { settings["first_day_of_week"] = it }
            (config["defaultClassDuration"] as? Number)?.toInt()?.let { settings["class_duration"] = it }
            (config["defaultBreakDuration"] as? Number)?.toInt()?.let { settings["break_duration"] = it }
        }

        val times = mutableMapOf<String, Any>()
        if (periods != null) {
            val periodKeys = listOf("morning", "afternoon", "evening")
            val periodSections = mutableMapOf<String, Any>()
            periods.forEachIndexed { groupIndex, group ->
                val period = periodKeys[groupIndex]
                val periodTimes = mutableMapOf<String, String>()
                group.forEachIndexed { relIndex, slot ->
                    periodTimes[(relIndex + 1).toString()] = "${slot.startTime}-${slot.endTime}"
                }
                times[period] = periodTimes
                // 三段都要显式声明（缺的段记 0）：apply 侧按「上午 + 下午 + 晚上」累加拼全局节次
                periodSections[period] = group.size
            }
            for (period in periodKeys) {
                if (!periodSections.containsKey(period)) periodSections[period] = 0
            }
            times["period_sections"] = periodSections
        }

        val result = mutableMapOf<String, Any>(
            "schedule_name" to "拾光课程表导入",
            "courses" to courses,
            "settings" to settings
        )
        if (times.isNotEmpty()) result["times"] = times

        return Triple(true, "解析成功", result)
    } catch (e: Exception) {
        return Triple(false, "拾光课程表解析失败: ${e.message}", null)
    }
}
