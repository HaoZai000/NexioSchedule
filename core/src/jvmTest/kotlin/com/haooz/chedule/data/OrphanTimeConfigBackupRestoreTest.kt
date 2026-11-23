package com.haooz.chedule.data

import com.haooz.chedule.data.backup.normalizeFullScheduleBackup
import com.haooz.chedule.data.backup.validateFullScheduleBackupStructure
import com.haooz.chedule.data.backup.withValidatedFullScheduleBackup
import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.util.jsonToPlainValue
import com.haooz.chedule.data.util.parseJsonObject
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 孤儿时间配置绑定备份的恢复回归：绑定名不在 `schedule_names` 中也不应被结构校验拒绝。
 * 课表删除只清 `schedule_{名}_*` 前缀键，`schedule_time_config_{名}` 绑定键残留属正常；校验只要求格式合理（非空），不再要求名字已知。
 * 修复点在 [com.haooz.chedule.data.backup.validateFullScheduleBackupStructure]，本类只断言纯函数层，避免 CourseRepository 单例 prefs store 污染其他测试。
 */
class OrphanTimeConfigBackupRestoreTest {

    /** 与真实备份同构的最小样例：孤儿绑定 + 单课表 + 文件夹。 */
    private val fixtureJson = """
        {
          "schedule_names": "[\"大二上\"]",
          "schedule_folders": "[{\"id\":\"folder_default\",\"name\":\"默认文件夹\",\"schedules\":[\"大二上\"]}]",
          "current_schedule_id": "大二上",
          "schedule_大二上_courses": "[{\"name\":\"高等数学\",\"dayOfWeek\":1,\"startSection\":1,\"endSection\":2,\"selectedWeeks\":[1,2],\"classroom\":\"A101\",\"teacher\":\"张三\"}]",
          "schedule_大二上_total_weeks": 18,
          "schedule_time_config_大二上": 0,
          "schedule_time_config_默认课表": 0,
          "time_config_ids": 0,
          "current_time_config_id": 0
        }
    """.trimIndent()

    @Suppress("UNCHECKED_CAST")
    private fun parse(text: String): Map<String, Any> =
        jsonToPlainValue(parseJsonObject(text)) as Map<String, Any>

    @Test
    fun `孤儿时间配置绑定不被结构校验拒绝`() {
        val root = parse(fixtureJson)

        // 旧版在这里抛 "time configuration belongs to an unknown schedule" —— 本用例守住修复
        val names = validateFullScheduleBackupStructure(root)
        assertEquals(listOf("大二上"), names)

        // normalize 不丢孤儿绑定（恢复写回依赖它）
        val normalized = normalizeFullScheduleBackup(root)
        assertEquals(0, (normalized["schedule_time_config_默认课表"] as Number).toInt())

        // 节假日三件套 + 校验回调同链路走通（与 importAllPreferences 内部管线一致）
        HolidayManager.decodeBackupData(root)
        withValidatedFullScheduleBackup(normalized) { holidayBackup ->
            assertEquals(setOf<String>(), holidayBackup.values.single().entries.keys, "样例无节假日条目")
        }
    }

    /**
     * 真实报障文件的校验全链路（41 键，2026-10-10 报障的那份）。
     * 文件不在时打印警告并跳过，不静默通过；与 RealBackupRoundTripTest 同惯例。
     */
    @Test
    fun `真实备份_20261009_155910 结构校验与解码通过`() {
        val backupFile = File("C:/Users/43908/Downloads/全部备份_20261009_155910.json")
        if (!backupFile.exists()) {
            println("⚠ 跳过：本机没有 ${backupFile.absolutePath}（这份用例依赖真实报障备份）")
            return
        }
        val root = parse(backupFile.readText())
        assertEquals(41, root.size, "报障备份应为 41 键（键数漂了说明样本换了，用例要跟）")

        val names = validateFullScheduleBackupStructure(root)
        assertEquals(listOf("大二上"), names)

        val holiday = HolidayManager.decodeBackupData(root)
        assertEquals(setOf("entries_2026"), holiday.entries.keys)
    }
}
