package com.haooz.chedule.data

import com.haooz.chedule.data.backup.BackupPayload
import com.haooz.chedule.data.backup.countSchedulesInBackupJson
import com.haooz.chedule.data.backup.encodeBackupJson
import com.haooz.chedule.data.backup.encodeCourses
import com.haooz.chedule.data.backup.encodeStringList
import com.haooz.chedule.data.backup.encodeTimeConfig
import com.haooz.chedule.data.backup.parseBackupPayload
import com.haooz.chedule.data.backup.restoreFullBackup
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.TimeConfig
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.CourseStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/**
 * 自定义时间课的备份往返：加课/ICS 导入产出的自定义时间课节次是 0/0，新规范导出不再写节次键，
 * 旧备份里的 0/0 由读侧归一化层（BackupLegacyCompat）兼容；
 * 恢复门禁若按「节次必须 > 0」卡，就会出现「应用自己导出的备份恢复不回来」。
 * 这里同时锁住云端封装（version/backupId/data）在本地文件恢复入口的识别，
 * 以及非自定义时间课的 0 节次仍然被拒绝。
 */
class BackupCustomTimeRestoreTest {

    private lateinit var repository: CourseRepository

    @BeforeTest
    fun setUp() {
        AppStorage.init { InMemoryKeyValueStore() }
        installInMemoryCourseRows()
        repository = CourseRepository.getInstance()
        repository.invalidateAllCaches()
    }

    @AfterTest
    fun tearDown() {
        CourseStorage.install { null }
        repository.invalidateAllCaches()
    }

    private val customCourse = Course(
        id = "custom-1",
        name = "泉北(南)一站式值班",
        classroom = "泉北（南）",
        teacher = "",
        dayOfWeek = 4,
        startSection = 0,
        endSection = 0,
        startWeek = 1,
        endWeek = 13,
        weekType = Course.WEEK_TYPE_ALL,
        colorRes = 4281019179L,
        isCustomTime = true,
        customStartTime = "14:00",
        customEndTime = "15:30",
    )

    private val normalCourse = Course(
        id = "normal-1",
        name = "高等数学",
        classroom = "A101",
        teacher = "张三",
        dayOfWeek = 1,
        startSection = 1,
        endSection = 2,
        startWeek = 1,
        endWeek = 16,
        weekType = Course.WEEK_TYPE_ALL,
        colorRes = 4281019179L,
    )

    private fun fullBackup(courses: List<Course>): Map<String, Any> = mutableMapOf(
        "schedule_names" to encodeStringList(listOf("测试表")),
        "current_schedule_id" to "测试表",
        "time_config_ids" to "1",
        "time_config_1" to encodeTimeConfig(TimeConfig(id = 1L, name = "默认配置")),
        "schedule_time_config_测试表" to 1,
        "schedule_测试表_current_week" to 3,
        "schedule_测试表_total_weeks" to 20,
        "schedule_测试表_class_start_time" to "2026-09-07",
        "schedule_测试表_smart_weekend" to false,
        "schedule_测试表_show_non_current_week" to true,
        "schedule_测试表_courses" to encodeCourses(courses),
        "schedule_folders" to "[]",
        "holiday_by_schedule" to emptyMap<String, Any>(),
    )

    /** 云端备份（WebDAV）落盘形态：{version, backupTime, backupId, data}。 */
    private fun cloudEnvelope(data: Map<String, Any>): String =
        "{\"version\":1,\"backupTime\":\"2026-11-13 17:52:18\"," +
            "\"backupId\":\"backup_20261113_175218\",\"data\":${encodeBackupJson(data)}}"

    @Test
    fun `云端封装的全量备份能被本地文件恢复入口识别`() {
        val payload = parseBackupPayload(cloudEnvelope(fullBackup(listOf(customCourse))))
        assertTrue(payload is BackupPayload.Full, "云端封装应拆成 Full，实际：$payload")
        assertEquals(1, countSchedulesInBackupJson(cloudEnvelope(fullBackup(listOf(customCourse)))))
    }

    @Test
    fun `自定义时间课节次为 0 的全量备份能完整恢复`() = runTest {
        val payload = parseBackupPayload(cloudEnvelope(fullBackup(listOf(customCourse, normalCourse))))
        assertTrue(payload is BackupPayload.Full)
        restoreFullBackup(payload.data, repository)

        assertEquals(listOf("测试表"), repository.getScheduleNames())
        val courses = repository.getCoursesForSchedule("测试表")
        assertEquals(2, courses.size, "两门课都应恢复")
        val restoredCustom = courses.single { it.isCustomTime }
        assertEquals(0, restoredCustom.startSection, "自定义时间课的占位节次应原样回来")
        assertEquals(0, restoredCustom.endSection)
        assertEquals("14:00", restoredCustom.customStartTime)
        assertEquals("15:30", restoredCustom.customEndTime)
        assertEquals("泉北(南)一站式值班", restoredCustom.name)
        val restoredNormal = courses.single { !it.isCustomTime }
        assertEquals(1, restoredNormal.startSection)
        assertEquals(2, restoredNormal.endSection)
    }

    @Test
    fun `自定义时间课节次为 0 的单课表备份也能通过门禁`() {
        val single = mapOf<String, Any>(
            "schedule_name" to "测试表",
            "courses" to listOf(
                mapOf(
                    "name" to "值班", "dayOfWeek" to 4,
                    "startSection" to 0, "endSection" to 0,
                    "startWeek" to 1, "endWeek" to 13, "weekType" to 0,
                    "isCustomTime" to true,
                    "customStartTime" to "14:00", "customEndTime" to "15:30",
                ),
            ),
            "semester_settings" to mapOf("total_weeks" to 20, "current_week" to 3),
        )
        val payload = parseBackupPayload(encodeBackupJson(single))
        assertTrue(payload is BackupPayload.Single, "实际：$payload")
    }

    @Test
    fun `非自定义时间课的 0 节次仍然被拒绝`() {
        val broken = normalCourse.copy(startSection = 0, endSection = 0)
        assertFailsWith<IllegalArgumentException> {
            parseBackupPayload(cloudEnvelope(fullBackup(listOf(broken))))
        }
    }
}