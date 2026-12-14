package com.haooz.chedule.data.backup

import com.haooz.chedule.data.model.TimeConfig
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.util.parseJsonElement
import com.haooz.chedule.data.util.toJsonElement
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/**
 * 旧备份/分享格式的**读侧边界归一化层**：全部历史形态兼容逻辑集中在本文件。
 *
 * 新规范（写侧唯一产出，见 [Course.toJsonMap] / courseToShareMap / BackupTransfer 物化）：
 * - 不再写 `current_week`：它是派生缓存，恢复时按开学日重算（realignCurrentWeekToToday）；
 * - 自定义时间课（isCustomTime=true）不再写 `startSection/endSection`：节次只是占位，
 *   真实时间来自 customStartTime/customEndTime，内存规范值恒为 0/0。
 *
 * 读侧所有入口（[parseBackupPayload]、[restoreFullBackup]、WebDAV 下载）先过
 * [normalizeBackupRoot] / [normalizeBackupData]，下游校验与写库只见新规范。
 * 归一化是幂等的：新格式数据原样通过。
 *
 * 退役条件：当需要支持的最旧备份/分享包版本 ≥ 新规范引入版（2026-12）时，
 * 删除本文件 + BackupLegacyCompatTest.kt，并移除各入口的一行归一化调用即可。
 */

/** 紧凑 JSON：courses 字符串归一化重编码用，保持其余字段字面量不变。 */
private val compactCompatJson = Json { encodeDefaults = true }

/**
 * 单一入口：解析后的 JSON 根 Map → 新规范扁平 Map。
 * 先拆云端封装（2026 起 WebDAV/网盘落盘形态 {version,backupTime,backupId,data}），
 * 再做字段级归一化。本地文件恢复与云端下载恢复都走这里。
 */
fun normalizeBackupRoot(root: Map<String, Any>): Map<String, Any> =
    normalizeBackupData(unwrapCloudBackupEnvelope(root))

/**
 * 拆云端备份封装。旧格式年代：云端同步上线起至今（封装仍是现行云端落盘形态，
 * 本地直出备份则是扁平 Map，两种都要认）。退役条件：云端落盘改为扁平格式且
 * 存量封装备份全部过期。
 */
internal fun unwrapCloudBackupEnvelope(root: Map<String, Any>): Map<String, Any> {
    // 已经是扁平格式（全量含 schedule_names，单课表含 schedule_name）就不用拆
    if (root.containsKey("schedule_names") || root.containsKey("schedule_name")) return root
    if (!root.containsKey("version") && !root.containsKey("backupId")) return root
    val inner = root["data"] as? Map<*, *> ?: return root
    return buildMap {
        inner.forEach { (key, value) ->
            if (key != null && value != null) put(key.toString(), value)
        }
    }
}

/**
 * 扁平备份 Map 的字段级归一化（幂等）。按单课表 / 全量两种口径分别处理：
 * - 自定义课节次：缺键 / 0/0 / 真实节次（旧数据里出现过 1/2、10/10）一律归一为 0/0；
 * - current_week：有有效开学日时剥离（可推导，恢复时 realign 重算）；
 *   无开学日时保留 —— 那是旧备份唯一的周次锚点，剥了就只剩默认第 1 周；
 * - schedule_folder_map：老版本一次性归档镜像键，下游从不读取，直接丢弃。
 */
fun normalizeBackupData(data: Map<String, Any>): Map<String, Any> {
    val scheduleName = data["schedule_name"]
    val courses = data["courses"]
    if (scheduleName is String && courses is List<*>) {
        return normalizeSingleScheduleData(data, courses)
    }
    return normalizeFullScheduleData(data)
}

// ── 单课表备份 ────────────────────────────────────────────────────────────────

private fun normalizeSingleScheduleData(
    data: Map<String, Any>,
    courses: List<*>,
): Map<String, Any> {
    val result = data.toMutableMap()
    result["courses"] = courses.map { raw ->
        @Suppress("UNCHECKED_CAST")
        (raw as? Map<String, Any>)?.let(::normalizeCustomCourseSections) ?: raw
    }
    val settings = data["semester_settings"] as? Map<*, *>
    if (settings != null && settings.containsKey("current_week")) {
        val classStart = settings["class_start_time"] as? String
        if (classStart != null && CourseRepository.normalizeClassStartDate(classStart) != null) {
            @Suppress("UNCHECKED_CAST")
            result["semester_settings"] = (settings as Map<String, Any>) - "current_week"
        }
    }
    return result
}

// ── 全量备份 ──────────────────────────────────────────────────────────────────

private fun normalizeFullScheduleData(data: Map<String, Any>): Map<String, Any> {
    val result = data.toMutableMap()
    // 遗留键年代：文件夹功能早期的一次性归档镜像；现行真相在 schedule_folders 与行表。
    // 下游（结构校验/恢复）从不读它，归一化层直接丢弃，校验豁免随之收编到本文件。
    result.remove("schedule_folder_map")

    data.keys.forEach { key ->
        if (key.startsWith("schedule_") && !key.startsWith("schedule_time_config_") &&
            key.endsWith("_courses")
        ) {
            val raw = data[key] as? String ?: return@forEach
            val normalized = normalizeCoursesJson(raw)
            if (normalized !== raw) result[key] = normalized
        }
        if (key.startsWith("schedule_") && key.endsWith("_current_week")) {
            val name = key.removePrefix("schedule_").removeSuffix("_current_week")
            val classStart = data["schedule_${name}_class_start_time"] as? String
            if (classStart != null && CourseRepository.normalizeClassStartDate(classStart) != null) {
                result.remove(key)
            }
        }
    }
    return result
}

/**
 * 课程 Map 归一化：自定义时间课的节次一律写成 0/0（内存规范值）。
 * 旧格式年代：自定义时间功能上线（节次 0/0）之前转换来的课带真实节次（1/2、10/10），
 * 新规范导出则完全缺键。普通课原样返回，节次校验保持 >=1 不变。
 */
private fun normalizeCustomCourseSections(course: Map<String, Any>): Map<String, Any> {
    if (course["isCustomTime"] != true) return course
    val start = (course["startSection"] as? Number)?.toInt()
    val end = (course["endSection"] as? Number)?.toInt()
    if (start == 0 && end == 0) return course
    return course + mapOf("startSection" to 0, "endSection" to 0)
}

/**
 * 全量备份的 courses 是 JSON **字符串**：在 JsonElement 层改写自定义课节次为 0，
 * 其余字段字面量（数字精度、键序）原样保留；没有改动就不重编码，保证幂等与零开销。
 */
private fun normalizeCoursesJson(raw: String): String {
    val array = runCatching { parseJsonElement(raw) as? JsonArray }.getOrNull() ?: return raw
    var changed = false
    val normalized = JsonArray(
        array.map { element ->
            val obj = element as? JsonObject ?: return@map element
            if ((obj["isCustomTime"] as? JsonPrimitive)?.booleanOrNull != true) return@map element
            val startZero = (obj["startSection"] as? JsonPrimitive)?.content == "0"
            val endZero = (obj["endSection"] as? JsonPrimitive)?.content == "0"
            if (startZero && endZero) return@map element
            changed = true
            JsonObject(
                obj.toMutableMap().apply {
                    put("startSection", JsonPrimitive(0))
                    put("endSection", JsonPrimitive(0))
                }
            )
        }
    )
    return if (changed) compactCompatJson.encodeToString(JsonElement.serializer(), normalized) else raw
}

// ── 单课表备份的作息快照 ──────────────────────────────────────────────────────

/**
 * 作息快照双形态解析：整份 JSON **字符串**（现行全量备份格式），或扁平 **Map**
 * （早期单课表备份/现行分享导出格式）。认不出返回 null，调用方退回复制当前作息。
 * 旧格式年代：备份作息从扁平 Map 迁到 JSON 字符串之前；退役条件：存量 Map 形态
 * 单课表备份不再需要支持。字符串必须按 JSON 文本解析 —— 走 toJsonElement 会被包成
 * 字符串字面量，解析出来是 primitive 而不是对象，所有字符串形态都会被判成损坏。
 */
fun parseLegacyTimeConfigSnapshot(raw: Any): TimeConfig? {
    val json = raw as? String
        ?: (runCatching { toJsonElement(raw).toString() }.getOrNull() ?: return null)
    val parsed = parseTimeConfigSnapshotOrNull(json) ?: return null
    return TimeConfig.sanitize(0L, parsed)
}