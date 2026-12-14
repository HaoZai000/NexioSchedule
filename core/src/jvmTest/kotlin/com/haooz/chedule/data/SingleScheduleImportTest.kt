package com.haooz.chedule.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.haooz.chedule.data.db.NexioDatabase
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.CourseStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import com.haooz.chedule.data.storage.SqliteCourseRowStore
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 单课表导入：**直接写实体表**，prefs 里不留课程副本。
 */
class SingleScheduleImportTest {

    private lateinit var repository: com.haooz.chedule.data.repo.CourseRepository
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var store: SqliteCourseRowStore

    @BeforeTest
    fun setUp() {
        AppStorage.init { InMemoryKeyValueStore() }
        repository = com.haooz.chedule.data.repo.CourseRepository.getInstance()
        repository.invalidateAllCaches()
        driver = openInMemoryDriver()
        NexioDatabase.Schema.create(driver)
        store = SqliteCourseRowStore(NexioDatabase(driver))
        CourseStorage.install { store }
    }

    @AfterTest
    fun tearDown() {
        CourseStorage.install { null }
        repository.invalidateAllCaches()
        driver.close()
    }

    @Test
    fun `导入直接写行，课程与设置都不经过 prefs`() {
        val name = schedule()

        repository.importSingleSchedule(
            scheduleName = name,
            coursesData = listOf(courseMap("高等数学", dayOfWeek = 1, startSection = 1, endSection = 2)),
            timeConfigData = null,
            classStartTime = "2026/09/01",
            currentWeek = 3,
            totalWeeks = 18,
            teachingWeekReorganizations = emptyList(),
            smartWeekend = true,
            showNonCurrentWeek = false,
        )

        assertEquals(1, store.load(name).size, "导入完就该有行，不该等下次读取")
        assertEquals(listOf("高等数学"), store.load(name).map { it.name })
        // current_week 是派生缓存：导入后按开学日对齐到今天（与全量恢复同口径），
        // 备份里的快照值 3 只是旧格式兜底，有开学日就被重算覆盖
        val expectedWeek = com.haooz.chedule.data.model.TeachingWeekReorganization.mapDate(
            semesterStartDate = kotlinx.datetime.LocalDate.parse("2026-09-01"),
            date = com.haooz.chedule.data.util.todayLocalDate(),
            rules = emptyList(),
        ).week.toInt().coerceIn(1, 18)
        assertEquals(expectedWeek, store.settingsOf(name)?.currentWeek, "当前周按开学日重算后落在行上")
        assertEquals(18, store.settingsOf(name)?.totalWeeks)
        assertEquals("2026/09/01", store.settingsOf(name)?.classStart)
        assertEquals(true, store.displaySettingsOf(name)?.smartWeekend)
        assertEquals(false, store.displaySettingsOf(name)?.showNonCurrentWeek)

        // 卸掉行表后读不到课，说明 prefs 里没有课程副本
        repository.invalidateAllCaches()
        CourseStorage.install { null }
        assertEquals(
            emptyList(),
            repository.getCoursesForSchedule(name),
            "prefs 里不该留课程副本：那是会过期的第二真相",
        )
    }

    @Test
    fun `导入自带作息时新配置独立，不串改别的课表`() {
        val other = schedule("原有")
        repository.importSingleSchedule(
            scheduleName = other,
            coursesData = emptyList(),
            timeConfigData = null,
            classStartTime = "2026/09/01",
            currentWeek = 1,
            totalWeeks = 18,
        )
        val otherConfigBefore = repository.getScheduleTimeConfigId(other)

        val name = schedule("导入")
        repository.importSingleSchedule(
            scheduleName = name,
            coursesData = emptyList(),
            timeConfigData = """
                {"name":"导入作息","morningSections":5,"afternoonSections":3,"eveningSections":2}
            """.trimIndent(),
            classStartTime = "2026/09/01",
            currentWeek = 2,
            totalWeeks = 16,
        )

        val imported = repository.getScheduleTimeConfigId(name)
        assertTrue(imported != otherConfigBefore, "导入必须建自己的配置，不能共用")
        assertEquals(5, repository.getTimeConfig(imported).morningSections, "用的是备份里那份作息")
        assertEquals(
            repository.getTimeConfig(otherConfigBefore).morningSections,
            repository.getScheduleTimeConfigId(other).let { repository.getTimeConfig(it).morningSections },
            "另一张课表的作息不能被改",
        )
    }

    // ── 工具 ──────────────────────────────────────────────────────────────────

    private fun schedule(tag: String = "单表") = "$tag-${System.nanoTime()}"

    private fun courseMap(name: String, dayOfWeek: Int, startSection: Int, endSection: Int) = mapOf(
        "name" to name,
        "classroom" to "A101",
        "teacher" to "张老师",
        "dayOfWeek" to dayOfWeek,
        "startSection" to startSection,
        "endSection" to endSection,
        "selectedWeeks" to listOf(1, 2, 3),
        "weekType" to 0,
    )
}
