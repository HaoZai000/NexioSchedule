package com.haooz.chedule.data.backup

import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.holiday.TeachingWeekReorganizationRule
import com.haooz.chedule.data.model.TeachingWeekReorganization
import com.haooz.chedule.data.platform.displayText
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.util.jsonToPlainValue
import com.haooz.chedule.data.util.parseJsonObject
import kotlin.collections.get
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * 本地备份恢复门禁：强校验必须是本应用导出的备份，否则抛异常，防止误选 JSON 清空课表。
 * 解析值类型与 Gson 逐类一致，下游判断不受影响。
 */

/** 备份体：要么是单课表备份，要么是覆盖式全量备份 */
sealed interface BackupPayload {
    data class Single(
        val scheduleName: String,
        val courses: List<Map<String, Any>>,
        val timeConfig: Any?,
        val semesterSettings: SemesterSettings?,
        val teachingWeekReorganizations: List<TeachingWeekReorganizationRule>?,
        val holiday: Map<String, Any?>? = null,
    ) : BackupPayload

    data class Full(val data: Map<String, Any>) : BackupPayload
}

data class SemesterSettings(
    val classStartTime: String?,
    val currentWeek: Int?,
    val totalWeeks: Int?,
    val smartWeekend: Boolean? = null,
    val showNonCurrentWeek: Boolean? = null,
)

/**
 * 解析并校验备份内容（恢复门禁）。
 *
 * @throws IllegalArgumentException 不是本应用导出的备份 / 结构非法时抛出。
 */
fun parseBackupPayload(json: String): BackupPayload {
    // jsonToPlainValue 产出的 plain Map（String/Double/Boolean/LinkedHashMap/List）与
    // 原 Gson TypeToken<Map<String,Any>> 逐类一致，下游 as? Number/String 判断不受影响。
    @Suppress("UNCHECKED_CAST")
    val root = (jsonToPlainValue(parseJsonObject(json)) as? Map<String, Any>)
        ?: throw IllegalArgumentException(
            displayText("文件内容不是有效的 JSON 对象", "The file is not a valid JSON object", "檔案內容不是有效的 JSON 物件", "檔案內容不是有效的 JSON 物件", "ファイルの内容が有効な JSON オブジェクトではありません")
        )
    // 读侧边界归一化（拆云端封装 + 旧格式归一）集中在 BackupLegacyCompat，下游只见新规范
    val data = normalizeBackupRoot(root)

    val scheduleName = data["schedule_name"]
    val courses = data["courses"]
    if (scheduleName is String && courses is List<*>) {
        require(!data.containsKey("settings")) {
            displayText("这是普通课表 JSON，请使用课表 JSON 导入入口，不能按本地备份恢复", "This is a plain schedule JSON. Use the schedule JSON import entry instead of restoring it as a local backup.", "這是一般課表 JSON，請使用課表 JSON 匯入入口，不能當成本機備份還原", "這是普通課表 JSON，請使用課表 JSON 匯入入口，不能當作本機備份還原", "これは通常の時間割 JSON です。時間割 JSON のインポートを使用してください。ローカルバックアップから復元することはできません")
        }
        val courseList = courses.map { rawCourse ->
            val fields = rawCourse as? Map<*, *>
                ?: throw IllegalArgumentException(
                    displayText("单课表备份包含无效课程数据", "The single-schedule backup contains invalid course data", "單一課表備份包含無效課程資料", "單課表備份包含無效課程數據", "単一時間割のバックアップに無効な授業データが含まれています")
                )
            require(fields.keys.all { it is String }) {
                displayText("单课表备份包含无效课程字段", "The single-schedule backup contains invalid course fields", "單一課表備份包含無效課程欄位", "單課表備份包含無效課程字段", "単一時間割のバックアップに無効な授業フィールドが含まれています")
            }
            @Suppress("UNCHECKED_CAST")
            fields as Map<String, Any>
        }
        // 整份 JSON 字符串（现行格式）或早期备份的扁平 Map，两种都要能读
        val timeConfig = data["time_config"]
        val semesterSettings = if (!data.containsKey("semester_settings")) {
            null
        } else {
            val rawSettings = data["semester_settings"] as? Map<*, *>
                ?: throw IllegalArgumentException(
                    displayText("单课表备份的学期设置无效", "Invalid semester settings in the single-schedule backup", "單一課表備份的學期設定無效", "單課表備份的學期設定無效", "単一時間割バックアップの学期設定が無効です")
                )
            fun exactInteger(key: String, positive: Boolean = false): Int? {
                if (!rawSettings.containsKey(key)) return null
                val number = (rawSettings[key] as? Number)?.toDouble()
                    ?: throw IllegalArgumentException(
                        displayText("单课表备份的\${key}无效", "Invalid \$key in the single-schedule backup", "單一課程表備份的\${key}無效", "單一課程表備份的\${key}無效", "単一時間割のバックアップの\${key}が無効です")
                    )
                require(number.isFinite() && number % 1.0 == 0.0 &&
                    number >= Int.MIN_VALUE.toDouble() && number <= Int.MAX_VALUE.toDouble()
                ) {
                    displayText("单课表备份的\${key}无效", "Invalid \$key in the single-schedule backup", "單一課程表備份的\${key}無效", "單一課程表備份的\${key}無效", "単一時間割のバックアップの\${key}が無効です")
                }
                val value = number.toInt()
                require(!positive || value > 0) {
                    displayText("单课表备份的\${key}无效", "Invalid \$key in the single-schedule backup", "單一課程表備份的\${key}無效", "單一課程表備份的\${key}無效", "単一時間割のバックアップの\${key}が無効です")
                }
                require(key != "total_weeks" || value <= CourseRepository.MAX_TOTAL_WEEKS) {
                    displayText("单课表备份的总周数超出支持范围", "Total weeks in the single-schedule backup exceed the supported range", "單一課表備份的總週數超出支援範圍", "單課表備份的總週數超出支援範圍", "単一時間割バックアップの合計週数がサポート範囲を超えています")
                }
                return value
            }
            val classStartTime = if (rawSettings.containsKey("class_start_time")) {
                val raw = rawSettings["class_start_time"] as? String
                    ?: throw IllegalArgumentException(
                        displayText("单课表备份的开学日期无效", "Invalid semester start date in the single-schedule backup", "單一課表備份的開學日期無效", "單課表備份的開學日期無效", "単一時間割バックアップの学期開始日が無効です")
                    )
                CourseRepository.normalizeClassStartDate(raw)
                    ?: throw IllegalArgumentException(
                        displayText("单课表备份的开学日期无效", "Invalid semester start date in the single-schedule backup", "單一課表備份的開學日期無效", "單課表備份的開學日期無效", "単一時間割バックアップの学期開始日が無効です")
                    )
            } else null
            SemesterSettings(
                classStartTime = classStartTime,
                currentWeek = exactInteger("current_week"),
                totalWeeks = exactInteger("total_weeks", positive = true),
                smartWeekend = rawSettings["smart_weekend"] as? Boolean,
                showNonCurrentWeek = rawSettings["show_non_current_week"] as? Boolean,
            )
        }
        val reorganizationFieldPresent = data.containsKey("teaching_week_reorganizations")
        validateSingleScheduleCourseData(courseList, CourseRepository.MAX_TOTAL_WEEKS)
        val rules = TeachingWeekReorganization.fromBackupValue(
            value = data["teaching_week_reorganizations"],
            present = reorganizationFieldPresent,
            totalWeeks = semesterSettings?.totalWeeks ?: 20,
            preserveOutOfRangeRules = true,
        ).takeIf { reorganizationFieldPresent }
        if (reorganizationFieldPresent) {
            require(semesterSettings?.classStartTime != null) {
                displayText("包含教学周重组的单课表备份必须有有效开学日期", "A single-schedule backup with teaching-week reorganization must have a valid semester start date", "包含教學週重組的單一課表備份必須有有效開學日期", "包含教學週重組的單課表備份必須有有效開學日期", "授業週の再編成を含む単一時間割バックアップでは、有効な学期開始日が必要です")
            }
        }
        return BackupPayload.Single(
            scheduleName = scheduleName,
            courses = courseList,
            timeConfig = timeConfig,
            semesterSettings = semesterSettings,
            teachingWeekReorganizations = rules,
            holiday = (data["holiday"] as? Map<*, *>)
                ?.entries?.associate { (k, v) -> k.toString() to v },
        )
    }

    val looksLikeFullBackup =
        data.containsKey("schedule_names") || data.keys.any { it.startsWith("schedule_") }
    if (!looksLikeFullBackup) {
        throw IllegalArgumentException(
            displayText("不是本应用导出的备份文件", "This backup was not exported by Nexio Schedule", "不是本應用程式匯出的備份檔案", "不是本應用程式匯出的備份檔案", "このアプリがエクスポートしたバックアップファイルではありません")
        )
    }
    validateFullScheduleBackupStructure(data)
    HolidayManager.decodeAllSchedulesBackupData(data)
    return BackupPayload.Full(data)
}

// ── 备份 JSON 序列化（R2 写侧）──────────────────────────────────────

/** pretty 备份编码：2 空格缩进（与 Gson setPrettyPrinting 一致）。 */
private val prettyBackupJson = Json { prettyPrint = true }

/**
 * 备份 Map → JSON 文本（跳过 null + pretty）。**等价原 `GsonBuilder().setPrettyPrinting().toJson(data)`**。
 *
 * Gson 默认**跳过值为 null 的字段**，故用 [toJsonElementWithoutNulls] 递归剔除 null 再
 * pretty 打印。落盘后仍是合法 JSON，能被 [parseBackupPayload]（恢复门禁，已 round-trip
 * 回归）与旧版 Gson 正确读回 —— 唯一差异是极少数空白/数组缩进的排版，跨版本读写兼容。
 */
fun encodeBackupJson(data: Map<String, Any?>): String =
    prettyBackupJson.encodeToString(
        JsonElement.serializer(),
        toJsonElementWithoutNulls(data),
    )
