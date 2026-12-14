package com.haooz.chedule.data

import com.haooz.chedule.data.backup.BackupPayload
import com.haooz.chedule.data.backup.countSchedulesInBackupJson
import com.haooz.chedule.data.backup.encodeBackupJson
import com.haooz.chedule.data.backup.encodeCourses
import com.haooz.chedule.data.backup.encodeStringList
import com.haooz.chedule.data.backup.encodeTimeConfig
import com.haooz.chedule.data.backup.normalizeBackupData
import com.haooz.chedule.data.backup.parseBackupPayload
import com.haooz.chedule.data.backup.parseLegacyTimeConfigSnapshot
import com.haooz.chedule.data.backup.restoreFullBackup
import com.haooz.chedule.data.backup.toJsonMap
import com.haooz.chedule.data.backup.validateFullScheduleBackupStructure
import com.haooz.chedule.data.backup.validateSingleScheduleCourseData
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.TeachingWeekReorganization
import com.haooz.chedule.data.model.TimeConfig
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.CourseStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import com.haooz.chedule.data.util.todayLocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

/**
 * BackupLegacyCompat 读侧边界归一化的**旧格式夹具矩阵**（独立成文件，退役时与兼容层一起删）。
 *
 * 覆盖的历史形态：
 * - 云端封装 {version,backupTime,backupId,data}（WebDAV/网盘落盘）；
 * - 自定义时间课节次三态：缺键（新规范）/ 0/0（自定义功能上线起）/ 真实节次 1/2、10/10（更早转换来的课）；
 * - current_week 快照键：有开学日 → 剥离（派生缓存可重算）；无开学日 → 保留（唯一周次锚点）；
 * - schedule_folder_map 遗留键（早期文件夹一次性归档镜像）；
 * - 单课表作息扁平 Map / JSON 字符串双形态。
 *
 * 不变量：普通课节次 >=1 硬校验保持不变；归一化幂等；新格式数据原样通过。
 * 注意：写侧 encodeCourses 已不再给自定义课写节次键，所以旧格式夹具必须手工构造 JSON。
 */
class BackupLegacyCompatTest {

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

    // ── 夹具工厂 ──────────────────────────────────────────────────────────────

    private fun customCourseMap(sections: String = "missing") = buildMap<String, Any> {
        put("name", "值班")
        put("dayOfWeek", 4)
        when (sections) {
            "zero" -> { put("startSection", 0); put("endSection", 0) }
            "real" -> { put("startSection", 1); put("endSection", 2) }
            "ten" -> { put("startSection", 10); put("endSection", 10) }
        }
        put("startWeek", 1)
        put("endWeek", 13)
        put("weekType", 0)
        put("isCustomTime", true)
        put("customStartTime", "14:00")
        put("customEndTime", "15:30")
    }

    private fun normalCourseMap(start: Int = 1, end: Int = 2) = mapOf(
        "name" to "高等数学", "dayOfWeek" to 1,
        "startSection" to start, "endSection" to end,
        "startWeek" to 1, "endWeek" to 16, "weekType" to 0,
    )

    private fun singleBackup(
        courses: List<Map<String, Any>>,
        classStart: String? = "2026-09-07",
        currentWeek: Int? = 3,
    ) = buildMap<String, Any> {
        put("schedule_name", "测试表")
        put("courses", courses)
        put("semester_settings", buildMap<String, Any> {
            classStart?.let { put("class_start_time", it) }
            currentWeek?.let { put("current_week", it) }
            put("total_weeks", 20)
        })
    }

    /** 旧格式全量备份：courses 是带节次键的 JSON 字符串（自定义课三态混合 + 一门普通课）。 */
    private val legacyCoursesJson = """[
        {"id":"custom-legacy","name":"学工办公室值班","classroom":"学工209","teacher":"","dayOfWeek":2,"startSection":1,"endSection":2,"startWeek":11,"endWeek":12,"weekType":0,"colorRes":4278196787,"selectedWeeks":[],"scheduleId":"测试表","lastModified":1789374442533,"isCustomTime":true,"customStartTime":"08:00","customEndTime":"11:30"},
        {"id":"custom-zero","name":"泉北(南)一站式值班","classroom":"泉北（南）","teacher":"","dayOfWeek":4,"startSection":0,"endSection":0,"startWeek":1,"endWeek":13,"weekType":0,"colorRes":4281019179,"selectedWeeks":[],"scheduleId":"测试表","lastModified":1793058348464,"isCustomTime":true,"customStartTime":"14:00","customEndTime":"15:30"},
        {"id":"custom-ten","name":"旧转换值班","classroom":"","teacher":"","dayOfWeek":6,"startSection":10,"endSection":10,"startWeek":1,"endWeek":13,"weekType":0,"colorRes":4281019179,"selectedWeeks":[],"scheduleId":"测试表","lastModified":1793058348465,"isCustomTime":true,"customStartTime":"19:00","customEndTime":"20:30"},
        {"id":"custom-missing","name":"缺节次值班","classroom":"","teacher":"","dayOfWeek":7,"startWeek":1,"endWeek":13,"weekType":0,"colorRes":4281019179,"selectedWeeks":[],"scheduleId":"测试表","lastModified":1793058348466,"isCustomTime":true,"customStartTime":"09:00","customEndTime":"10:00"},
        {"id":"normal-1","name":"高等数学","classroom":"A101","teacher":"张三","dayOfWeek":1,"startSection":1,"endSection":2,"startWeek":1,"endWeek":16,"weekType":0,"colorRes":4281019179,"selectedWeeks":[],"scheduleId":"测试表","lastModified":1793058348467,"isCustomTime":false}
    ]""".trimIndent()

    private fun fullBackup(
        coursesJson: String = legacyCoursesJson,
        classStart: String? = "2026-09-07",
        currentWeek: Int? = 3,
    ) = buildMap<String, Any> {
        put("schedule_names", encodeStringList(listOf("测试表")))
        put("current_schedule_id", "测试表")
        put("time_config_ids", "1")
        put("time_config_1", encodeTimeConfig(TimeConfig(id = 1L, name = "默认配置")))
        put("schedule_time_config_测试表", 1)
        currentWeek?.let { put("schedule_测试表_current_week", it) }
        put("schedule_测试表_total_weeks", 20)
        classStart?.let { put("schedule_测试表_class_start_time", it) }
        put("schedule_测试表_courses", coursesJson)
        put("schedule_folders", "[]")
    }

    private fun cloudEnvelope(data: Map<String, Any>): String =
        "{\"version\":1,\"backupTime\":\"2026-11-13 17:52:18\"," +
            "\"backupId\":\"backup_20261113_175218\",\"data\":${encodeBackupJson(data)}}"

    private val normal = Course(
        id = "normal-1", name = "高等数学", classroom = "A101", teacher = "张三",
        dayOfWeek = 1, startSection = 1, endSection = 2,
        startWeek = 1, endWeek = 16, weekType = Course.WEEK_TYPE_ALL,
        colorRes = 4281019179L,
    )

    // ── 云端封装 ──────────────────────────────────────────────────────────────

    @Test
    fun `云端封装全量备份拆封并归一化`() {
        val json = cloudEnvelope(fullBackup())
        val payload = parseBackupPayload(json)
        assertTrue(payload is BackupPayload.Full)
        assertEquals(1, countSchedulesInBackupJson(json))
        // 有开学日：current_week 快照被剥离
        assertFalse(payload.data.containsKey("schedule_测试表_current_week"))
    }

    @Test
    fun `云端封装单课表备份拆封并归一化`() {
        val json = cloudEnvelope(singleBackup(listOf(customCourseMap("real"))))
        val payload = parseBackupPayload(json)
        assertTrue(payload is BackupPayload.Single)
        assertEquals(0, payload.courses[0]["startSection"])
        assertEquals(0, payload.courses[0]["endSection"])
        assertNull(payload.semesterSettings?.currentWeek, "有开学日时 current_week 应被剥离")
    }

    // ── 自定义课节次三态归一 ──────────────────────────────────────────────────

    @Test
    fun `单课表自定义课节次三态都归一为 0-0`() {
        listOf("missing", "zero", "real", "ten").forEach { form ->
            val normalized = normalizeBackupData(singleBackup(listOf(customCourseMap(form))))
            @Suppress("UNCHECKED_CAST")
            val courses = normalized["courses"] as List<Map<String, Any>>
            assertEquals(0, courses[0]["startSection"], "形态 $form 应归一为 0")
            assertEquals(0, courses[0]["endSection"], "形态 $form 应归一为 0")
        }
    }

    @Test
    fun `全量备份 courses 字符串里的自定义课归一为 0 且其余字面量保留`() {
        val normalized = normalizeBackupData(fullBackup())
        val coursesJson = normalized["schedule_测试表_courses"] as String
        // 旧真实节次 1/2、10/10 都被归一为 0
        assertFalse(coursesJson.contains("\"startSection\":10"), "旧真实节次 10 应被归一：$coursesJson")
        assertFalse(coursesJson.contains("\"endSection\":2,\"startWeek\":11"), "旧真实节次 1/2 应被归一")
        assertTrue(coursesJson.contains("\"startSection\":0"), "自定义课节次应写 0")
        // 普通课与长整数字面量原样保留
        assertTrue(coursesJson.contains("\"colorRes\":4278196787"), "colorRes 字面量不能漂移")
        assertTrue(coursesJson.contains("\"lastModified\":1789374442533"), "lastModified 字面量不能漂移")
        assertTrue(coursesJson.contains("\"startSection\":1"), "普通课节次必须保留")
        // 归一化后能过门禁
        validateFullScheduleBackupStructure(normalized)
    }

    @Test
    fun `普通课缺节次或 0 节次仍然被拒`() {
        val brokenZero = normalizeBackupData(singleBackup(listOf(normalCourseMap(0, 0))))
        @Suppress("UNCHECKED_CAST")
        val courses = brokenZero["courses"] as List<Map<String, Any>>
        assertFailsWith<IllegalArgumentException> { validateSingleScheduleCourseData(courses) }

        val missing = mapOf("name" to "坏课", "dayOfWeek" to 1)
        assertFailsWith<IllegalArgumentException> {
            validateSingleScheduleCourseData(listOf(missing))
        }
    }

    @Test
    fun `自定义课缺节次键直接过门禁（新规范）`() {
        validateSingleScheduleCourseData(listOf(customCourseMap("missing")))
    }

    // ── current_week 快照 ─────────────────────────────────────────────────────

    @Test
    fun `有开学日时 current_week 快照被剥离（单课表与全量）`() {
        val single = normalizeBackupData(singleBackup(listOf(normalCourseMap()), classStart = "2026-09-07", currentWeek = 6))
        @Suppress("UNCHECKED_CAST")
        val settings = single["semester_settings"] as Map<String, Any>
        assertFalse(settings.containsKey("current_week"))

        val full = normalizeBackupData(fullBackup(classStart = "2026-09-07", currentWeek = 6))
        assertFalse(full.containsKey("schedule_测试表_current_week"))
    }

    @Test
    fun `无开学日时 current_week 保留为唯一周次锚点`() {
        val single = normalizeBackupData(singleBackup(listOf(normalCourseMap()), classStart = null, currentWeek = 6))
        @Suppress("UNCHECKED_CAST")
        val settings = single["semester_settings"] as Map<String, Any>
        assertEquals(6, settings["current_week"])

        val full = normalizeBackupData(fullBackup(classStart = null, currentWeek = 6))
        assertEquals(6, full["schedule_测试表_current_week"])
    }

    // ── 遗留键与作息双形态 ────────────────────────────────────────────────────

    @Test
    fun `schedule_folder_map 遗留键被丢弃且结构校验通过`() {
        val data = fullBackup() + ("schedule_folder_map" to "{\"旧文件夹\":[\"测试表\"]}")
        val normalized = normalizeBackupData(data)
        assertFalse(normalized.containsKey("schedule_folder_map"))
        validateFullScheduleBackupStructure(normalized)
    }

    @Test
    fun `作息快照扁平 Map 与 JSON 字符串双形态都能解析`() {
        val config = TimeConfig(id = 1L, name = "默认配置", morningSections = 5)
        val fromMap = parseLegacyTimeConfigSnapshot(config.toJsonMap())
        val fromString = parseLegacyTimeConfigSnapshot(encodeTimeConfig(config))
        assertNotNull(fromMap)
        assertNotNull(fromString)
        assertEquals(5, fromMap.morningSections)
        assertEquals(5, fromString.morningSections)
        assertNull(parseLegacyTimeConfigSnapshot("不是 JSON"))
    }

    // ── 幂等与新格式直通 ──────────────────────────────────────────────────────

    @Test
    fun `归一化幂等且新格式数据原样通过`() {
        val legacy = fullBackup() + ("schedule_folder_map" to "{}")
        val once = normalizeBackupData(legacy)
        val twice = normalizeBackupData(once)
        assertEquals(once, twice, "归一化必须幂等")

        // 新规范：无 current_week；encodeCourses 写侧已不给自定义课写节次键
        val newFormat = fullBackup(
            coursesJson = encodeCourses(listOf(normal)),
            currentWeek = null,
        )
        val normalizedNew = normalizeBackupData(newFormat)
        assertEquals(newFormat, normalizedNew, "新格式数据应原样通过（零改写）")
        assertEquals(normalizedNew, normalizeBackupData(normalizedNew))
    }

    // ── 端到端恢复 ────────────────────────────────────────────────────────────

    @Test
    fun `旧格式云端封装全量备份完整恢复（自定义课三态混合）`() = runTest {
        val payload = parseBackupPayload(cloudEnvelope(fullBackup()))
        assertTrue(payload is BackupPayload.Full)
        restoreFullBackup(payload.data, repository)

        val courses = repository.getCoursesForSchedule("测试表")
        assertEquals(5, courses.size, "五门课都必须恢复")
        courses.filter { it.isCustomTime }.forEach { course ->
            assertEquals(0, course.startSection, "自定义课节次归一 0：${course.name}")
            assertEquals(0, course.endSection)
        }
        assertEquals("08:00", courses.single { it.name == "学工办公室值班" }.customStartTime)
        assertEquals("14:00", courses.single { it.name == "泉北(南)一站式值班" }.customStartTime)
        assertEquals("19:00", courses.single { it.name == "旧转换值班" }.customStartTime)
        assertEquals(1, courses.single { !it.isCustomTime }.startSection)
    }

    @Test
    fun `单课表导入缺 current_week 时按开学日重算当前周`() {
        val start = "2026-09-07"
        repository.importSingleSchedule(
            scheduleName = "单表重算",
            coursesData = listOf(normalCourseMap(), customCourseMap("missing")),
            classStartTime = start,
            currentWeek = null,
            totalWeeks = 20,
        )
        val expected = TeachingWeekReorganization.mapDate(
            semesterStartDate = LocalDate.parse(start),
            date = todayLocalDate(),
            rules = emptyList(),
        ).week.toInt().coerceIn(1, 20)
        assertEquals(expected, repository.getCurrentWeek("单表重算"), "缺 current_week 必须按开学日重算")
        val courses = repository.getCoursesForSchedule("单表重算")
        assertEquals(2, courses.size, "自定义课缺节次不能丢课")
        assertEquals(0, courses.single { it.isCustomTime }.startSection)
    }

    @Test
    fun `恢复后再导出为新规范且能再次完整恢复`() = runTest {
        restoreFullBackup(normalizeBackupData(fullBackup()), repository)

        val exported = repository.exportAllPreferences()
        assertFalse(exported.containsKey("schedule_测试表_current_week"), "新规范导出不含 current_week")
        val coursesJson = exported["schedule_测试表_courses"] as String
        // 自定义课不再携带节次键（0/0 也不写）：取第一门自定义课 name 到 isCustomTime 之间的片段检查
        val customBlock = coursesJson.substringAfter("学工办公室值班").substringBefore("isCustomTime")
        assertFalse(customBlock.contains("startSection"), "自定义课导出不应携带节次键：$customBlock")
        // 普通课节次仍在
        assertTrue(coursesJson.contains("\"startSection\":1"), "普通课节次必须保留")

        // 新格式再恢复一遍：课程数与自定义时间稳定
        val payload = parseBackupPayload(encodeBackupJson(exported))
        assertTrue(payload is BackupPayload.Full)
        restoreFullBackup(payload.data, repository)
        val courses = repository.getCoursesForSchedule("测试表")
        assertEquals(5, courses.size)
        assertEquals(4, courses.count { it.isCustomTime })
    }
}