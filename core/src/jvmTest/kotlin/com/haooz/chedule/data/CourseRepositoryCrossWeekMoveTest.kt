package com.haooz.chedule.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.haooz.chedule.data.db.NexioDatabase
import com.haooz.chedule.data.model.Course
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
 * 调课语义回归。
 * `moveWeekInPlace` 的四个分支（同位置跨周 / 合并同源 / 单周改位 / 多周拆分）及无操作路径都在此覆盖；
 * 语义为移动：源周少一节、目标周多一节；允许课程冲突，落点已有课一律保留。
 */
class CourseRepositoryCrossWeekMoveTest {

    private lateinit var repository: com.haooz.chedule.data.repo.CourseRepository
    private lateinit var driver: JdbcSqliteDriver

    @BeforeTest
    fun setUp() {
        AppStorage.init { InMemoryKeyValueStore() }
        // 课程只写行表（写失败就抛，没有 JSON 副本可退），所以必须有真库
        driver = openInMemoryDriver()
        NexioDatabase.Schema.create(driver)
        CourseStorage.install { SqliteCourseRowStore(NexioDatabase(driver)) }
        repository = com.haooz.chedule.data.repo.CourseRepository.getInstance()
        repository.invalidateAllCaches()
        // 每个用例都从空课表起步：覆盖掉行表里上一轮留下的课
        repository.saveCourses(emptyList(), notify = false)
    }

    @AfterTest
    fun tearDown() {
        CourseStorage.install { null }
        repository.invalidateAllCaches()
        driver.close()
    }

    private fun course(
        id: String,
        name: String,
        day: Int,
        start: Int,
        end: Int,
        weeks: List<Int> = (1..16).toList(),
    ): Course = Course(
        id = id,
        name = name,
        classroom = "A101",
        teacher = "张老师",
        dayOfWeek = day,
        startSection = start,
        endSection = end,
        startWeek = weeks.min(),
        endWeek = weeks.max(),
        weekType = Course.WEEK_TYPE_ALL,
        colorRes = 0xFF3355FF,
        selectedWeeks = weeks,
    )

    /** 第 [week] 周 [day] 星期 [start]-[end] 节上的课 */
    private fun List<Course>.at(
        week: Int,
        day: Int,
        start: Int,
        end: Int,
    ): List<Course> = filter {
        it.isActiveInWeek(week) &&
            it.dayOfWeek == day &&
            it.startSection == start &&
            it.endSection == end
    }

    @Test
    fun moveAcrossWeeks_sourceWeekLosesOne_targetWeekGainsOne() {
        val math = course("math", "高数", day = 1, start = 1, end = 2)
        repository.saveCourses(listOf(math), notify = false)

        // 第 3 周周一 1-2 节 → 第 8 周周三 5-6 节
        val result = repository.moveCourseForWeek(
            sourceCourseId = "math",
            week = 3,
            targetDayOfWeek = 3,
            targetStartSection = 5,
            targetEndSection = 6,
            targetWeek = 8,
        )

        // 源周这一格空出来
        assertTrue(
            result.at(week = 3, day = 1, start = 1, end = 2).isEmpty(),
            "第 3 周原位置应为空",
        )
        // 目标周多出一节
        val moved = result.at(week = 8, day = 3, start = 5, end = 6)
        assertEquals(1, moved.size, "第 8 周目标格应恰有一节课")
        assertEquals("高数", moved.first().name)
        // 其余周次（含第 8 周的原格）不受影响
        assertEquals(1, result.at(week = 8, day = 1, start = 1, end = 2).size)
        assertEquals(1, result.at(week = 4, day = 1, start = 1, end = 2).size)
        // 拆出来的那条只覆盖第 8 周
        assertEquals(listOf(8), moved.first().selectedWeeks)
        // 原课把第 3 周摘掉后仍覆盖其余 15 周
        val source = result.first { it.id == "math" }
        assertEquals(15, source.selectedWeeks.size)
        assertTrue(3 !in source.selectedWeeks)
    }

    @Test
    fun swapAcrossWeeks_eachSideTakesTheOtherSlotInItsOwnWeek() {
        val math = course("math", "高数", day = 1, start = 1, end = 2)
        val english = course("english", "英语", day = 3, start = 5, end = 6)
        repository.saveCourses(listOf(math, english), notify = false)

        // 高数第 3 周 ↔ 英语第 8 周
        val result = repository.swapCoursesForWeek(
            sourceCourseId = "math",
            targetCourseId = "english",
            week = 3,
            targetWeek = 8,
        )

        val mathNames = result.at(week = 8, day = 3, start = 5, end = 6).map { it.name }
        assertEquals(listOf("高数"), mathNames, "高数第 3 周应落到第 8 周的英语格")

        val englishNames = result.at(week = 3, day = 1, start = 1, end = 2).map { it.name }
        assertEquals(listOf("英语"), englishNames, "英语第 8 周应落到第 3 周的高数格")
    }

    @Test
    fun moveIntoOccupiedSlotAcrossWeeks_keepsBothCourses() {
        // 允许课程冲突：落到已有课的格子只把源课挪过去，目标格那节课一周都不该丢
        val math = course("math", "高数", day = 1, start = 1, end = 2)
        val english = course("english", "英语", day = 3, start = 5, end = 6)
        repository.saveCourses(listOf(math, english), notify = false)

        val result = repository.moveCourseForWeek(
            sourceCourseId = "math",
            week = 3,
            targetDayOfWeek = 3,
            targetStartSection = 5,
            targetEndSection = 6,
            targetWeek = 8,
        )

        val atTarget = result.at(week = 8, day = 3, start = 5, end = 6)
        assertEquals(
            setOf("高数", "英语"),
            atTarget.map { it.name }.toSet(),
            "目标格应两节课并存（实际 ${atTarget.map { it.name }}）",
        )

        val englishAfter = result.first { it.id == "english" }
        assertEquals(16, englishAfter.selectedWeeks.size, "冲突课一周都不该被删")
    }

    @Test
    fun moveIdenticalCourseOntoItsTwin_keepsBothCourses() {
        // 同名同教室的 twin 已占该周 → 不能合并，必须并存。
        val thursday = course("thu", "英语", day = 4, start = 4, end = 5, weeks = (1..14).toList())
        val friday = course("fri", "英语", day = 5, start = 4, end = 5, weeks = (1..14).toList())
        repository.saveCourses(listOf(thursday, friday), notify = false)

        val result = repository.moveCourseForWeek(
            sourceCourseId = "thu",
            week = 10,
            targetDayOfWeek = 5,
            targetStartSection = 4,
            targetEndSection = 5,
            targetWeek = 10,
        )

        val atTarget = result.at(week = 10, day = 5, start = 4, end = 5)
        assertEquals(2, atTarget.size, "周五第 10 周应两节课并存（实际 ${atTarget.size} 条）")
        assertEquals(0, result.at(week = 10, day = 4, start = 4, end = 5).size, "周四第 10 周应清空")

        val source = result.first { it.id == "thu" }
        assertEquals(13, source.selectedWeeks.size, "源课只该少掉第 10 周")
        assertTrue(10 !in source.selectedWeeks)
        // 周五那门课不该被改动
        assertEquals((1..14).toList(), result.first { it.id == "fri" }.selectedWeeks)
    }

    @Test
    fun moveOntoSameIdentityCourseMissingThatWeek_mergesIntoIt() {
        // 对方那一周没课 → 正常合并周次，不新增重复课程
        val mathA = course("a", "数学", day = 1, start = 1, end = 2, weeks = (1..5).toList())
        val mathB = course("b", "数学", day = 1, start = 3, end = 4, weeks = (8..16).toList())
        repository.saveCourses(listOf(mathA, mathB), notify = false)

        val result = repository.moveCourseForWeek(
            sourceCourseId = "a",
            week = 3,
            targetDayOfWeek = 1,
            targetStartSection = 3,
            targetEndSection = 4,
            targetWeek = 3,
        )

        val atTarget = result.at(week = 3, day = 1, start = 3, end = 4)
        assertEquals(1, atTarget.size, "同源课缺那一周时应合并，不该多出一条")
        assertEquals("b", atTarget.first().id, "合并进已存在的那条")
        assertTrue(3 in atTarget.first().selectedWeeks)
        assertEquals(listOf(1, 2, 4, 5), result.first { it.id == "a" }.selectedWeeks)
    }

    @Test
    fun moveToSameSlotInAnotherWeek_onlyShiftsThatWeek() {
        // 同星期同节次、只换周次（1..5 周 → 第 3 周挪到第 8 周）：
        // 不该拆成两条同槽记录，而是原地改周次集合
        val math = course("math", "高数", day = 1, start = 1, end = 2, weeks = (1..5).toList())
        repository.saveCourses(listOf(math), notify = false)

        val result = repository.moveCourseForWeek(
            sourceCourseId = "math",
            week = 3,
            targetDayOfWeek = 1,
            targetStartSection = 1,
            targetEndSection = 2,
            targetWeek = 8,
        )

        assertEquals(1, result.size, "同位置跨周是挪周次，不该拆出新记录")
        assertEquals(
            listOf(1, 2, 4, 5, 8),
            result.first().selectedWeeks,
            "第 3 周换成第 8 周，其余周次不动",
        )
    }

    @Test
    fun moveToSameSlotOfWeekThatAlreadyHasIt_isNoOp() {
        // 目标周已有同一节课：拖过去等于把源周那节删掉 → 判为无事可做
        val math = course("math", "高数", day = 1, start = 1, end = 2)
        repository.saveCourses(listOf(math), notify = false)

        val result = repository.moveCourseForWeek(
            sourceCourseId = "math",
            week = 3,
            targetDayOfWeek = 1,
            targetStartSection = 1,
            targetEndSection = 2,
            targetWeek = 8,
        )

        assertEquals(1, result.size)
        assertEquals(
            (1..16).toList(),
            result.first().selectedWeeks,
            "第 8 周已有这节课，整次拖拽应无效果",
        )
    }
}
