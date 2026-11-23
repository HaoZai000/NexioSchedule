package com.haooz.chedule.data

import com.haooz.chedule.data.db.NexioDatabase
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.TeachingWeekReorganization
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.CourseStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import com.haooz.chedule.data.storage.SqliteCourseRowStore
import com.haooz.chedule.data.util.todayLocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

/**
 * 用户反馈回归：WebDAV 备份 → 另一台设备恢复 → 当前周被重置为第 1 周。
 *
 * 根因在「当前周」的语义：它是**派生缓存**（`loadEssentialData` 每次按开学日重算覆盖），
 * 但备份把它当成独立字段搬运。跨设备恢复时这一份经常对不上 —— 老备份没这个键、
 * 迁移空窗期被写成默认 1、或旧设备手动选过周 —— 恢复后就直接停在第 1 周。
 *
 * 现在恢复完成后一律按开学日 + 今天重算；开学日缺失时靠导出侧回退 prefs 保住。
 */
class BackupRestoreWeekResetTest {

    @BeforeTest
    fun setUp() {
        // 单例构造时要读 AppStorage，必须先接线
        AppStorage.init { InMemoryKeyValueStore() }
    }

    @AfterTest
    fun tearDown() {
        CourseStorage.install { null }
        com.haooz.chedule.data.repo.CourseRepository.getInstance().invalidateAllCaches()
    }

    @Test
    fun `旧设备停在第一周时，新设备恢复后应回到今天的教学周`() {
        val repository = com.haooz.chedule.data.repo.CourseRepository.getInstance()
        installDevice(repository) { repo ->
            repo.addSchedule(SCHEDULE)
            repo.switchToSchedule(SCHEDULE)
            repo.saveCourses(listOf(course()))
            repo.setClassStartTime(CLASS_START)
            repo.setTotalWeeks(TOTAL_WEEKS)
            // 旧设备上次手动停在第一周（备份里就是 1）
            repo.setCurrentWeek(1)
        }
        val backup = repository.exportAllPreferences()
        assertEquals(1, (backup["schedule_${SCHEDULE}_current_week"] as Number).toInt(), "备份里确实是坏值 1")

        restoreOnFreshDevice(repository, backup)

        assertEquals(
            expectedWeek(),
            repository.getCurrentWeek(SCHEDULE),
            "恢复后当前周必须按开学日对齐到今天",
        )
        assertEquals(CLASS_START, repository.getClassStartTime(SCHEDULE), "恢复后开学日必须与备份一致")
        assertEquals(TOTAL_WEEKS, repository.getTotalWeeks(SCHEDULE), "恢复后总周数必须与备份一致")
        assertEquals(1, repository.getAllCourses().size, "课程也不能丢")
    }

    @Test
    fun `备份里缺当前周时，新设备恢复后仍按开学日算出正确周次`() {
        val repository = com.haooz.chedule.data.repo.CourseRepository.getInstance()
        installDevice(repository) { repo ->
            repo.addSchedule(SCHEDULE)
            repo.switchToSchedule(SCHEDULE)
            repo.saveCourses(listOf(course()))
            repo.setClassStartTime(CLASS_START)
            repo.setTotalWeeks(TOTAL_WEEKS)
            repo.setCurrentWeek(expectedWeek())
        }
        val backup = repository.exportAllPreferences().toMutableMap()
        // 老备份形态：没有 current_week 这个键
        backup.remove("schedule_${SCHEDULE}_current_week")
        backup.remove("schedule_${SCHEDULE}_total_weeks")

        restoreOnFreshDevice(repository, backup)

        assertEquals(
            expectedWeek(),
            repository.getCurrentWeek(SCHEDULE),
            "缺 current_week 时也要按开学日算出周次，而不是默认第 1 周",
        )
        assertEquals(CLASS_START, repository.getClassStartTime(SCHEDULE), "开学日不能丢")
    }

    @Test
    fun `新设备上已有同名课表时恢复仍以备份为准`() {
        val repository = com.haooz.chedule.data.repo.CourseRepository.getInstance()
        installDevice(repository) { repo ->
            repo.addSchedule(SCHEDULE)
            repo.switchToSchedule(SCHEDULE)
            repo.saveCourses(listOf(course()))
            repo.setClassStartTime(CLASS_START)
            repo.setTotalWeeks(TOTAL_WEEKS)
            repo.setCurrentWeek(expectedWeek())
        }
        val backup = repository.exportAllPreferences()

        installDevice(repository) { repo ->
            repo.addSchedule(SCHEDULE)
            repo.switchToSchedule(SCHEDULE)
            repo.saveCourses(emptyList())
            repo.setCurrentWeek(1)
            repo.setTotalWeeks(18)
            repo.migrateLegacyEntitiesOnce()
        }
        repository.importAllPreferences(backup)

        assertEquals(expectedWeek(), repository.getCurrentWeek(SCHEDULE), "恢复后当前周必须按开学日对齐")
        assertEquals(TOTAL_WEEKS, repository.getTotalWeeks(SCHEDULE), "恢复后总周数必须与备份一致")
        assertEquals(CLASS_START, repository.getClassStartTime(SCHEDULE), "恢复后开学日必须与备份一致")
    }

    // ── 工具 ──────────────────────────────────────────────────────────────────

    private fun installDevice(
        repository: com.haooz.chedule.data.repo.CourseRepository,
        block: (com.haooz.chedule.data.repo.CourseRepository) -> Unit,
    ) {
        val driver = openInMemoryDriver()
        NexioDatabase.Schema.create(driver)
        AppStorage.init { InMemoryKeyValueStore() }
        CourseStorage.install { SqliteCourseRowStore(NexioDatabase(driver)) }
        repository.invalidateAllCaches()
        block(repository)
    }

    /** 全新设备：启动时的一次性迁移已经跑过，之后才去恢复备份。 */
    private fun restoreOnFreshDevice(
        repository: com.haooz.chedule.data.repo.CourseRepository,
        backup: Map<String, Any>,
    ) {
        installDevice(repository) { repo -> repo.migrateLegacyEntitiesOnce() }
        repository.importAllPreferences(backup)
    }

    private fun expectedWeek(): Int = TeachingWeekReorganization.mapDate(
        semesterStartDate = LocalDate.parse(CLASS_START.replace("/", "-")),
        date = todayLocalDate(),
        rules = emptyList(),
    ).week.toInt()

    private fun course() = Course(
        id = "seed-course",
        scheduleId = SCHEDULE,
        name = "高等数学",
        classroom = "科学楼1205",
        teacher = "李雪淋",
        dayOfWeek = 1,
        startSection = 3,
        endSection = 4,
        startWeek = 1,
        endWeek = TOTAL_WEEKS,
        weekType = Course.WEEK_TYPE_ALL,
        colorRes = Course.courseColors.first(),
    )

    private companion object {
        const val SCHEDULE = "我的课表"
        const val CLASS_START = "2026/08/31"
        const val TOTAL_WEEKS = 20
    }
}
