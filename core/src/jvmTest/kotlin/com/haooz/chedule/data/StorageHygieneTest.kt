package com.haooz.chedule.data

import com.haooz.chedule.data.db.NexioDatabase
import com.haooz.chedule.data.storage.CourseRowAnchor
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import com.haooz.chedule.data.storage.SqliteCourseRowStore
import com.haooz.chedule.data.storage.StorageHygiene
import com.haooz.chedule.data.storage.StoredTimeConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 版本升级后的数据体检（[StorageHygiene]）。
 *
 * 「越升级越卡」的根子是历史残留没人清：死键、已删课表的残留键、孤儿配置/行。
 * 这里固化「清什么」和**最要紧的「不清什么」** —— 全局目录键被前缀规则误删等于
 * 把用户所有课表从目录里抹掉。
 */
class StorageHygieneTest {

    private val liveSchedule = "我的课表"
    private val deletedSchedule = "已删课表"

    private fun hygiene(
        prefs: InMemoryKeyValueStore,
        rows: SqliteCourseRowStore,
        names: () -> List<String> = { listOf(liveSchedule) },
    ) = StorageHygiene(
        prefs = prefs,
        rows = rows,
        scheduleNames = names,
        scheduleKeyPrefix = { "schedule_${it}_" },
    )

    private fun rows(): SqliteCourseRowStore {
        val driver = openInMemoryDriver()
        NexioDatabase.Schema.create(driver)
        return SqliteCourseRowStore(NexioDatabase(driver))
    }

    private fun seed(scheduleId: String, system: SqliteCourseRowStore) {
        system.upsertTimeConfig(StoredTimeConfig(1L, "作息", "{}"))
        system.setBinding(
            CourseRowAnchor(
                scheduleId = scheduleId,
                timeConfigId = 1L,
                timeConfigName = "作息",
                timeConfigPayload = "{}",
                sortOrder = 0,
                currentWeek = 1,
                totalWeeks = 20,
                classStart = null,
            )
        )
    }

    @Test
    fun `清掉已删课表与死键，保留现存课表、活键和全局目录键`() {
        val prefs = InMemoryKeyValueStore(
            mapOf(
                // 全局目录键：以 schedule_ 开头，必须白名单保护
                "schedule_names" to "[\"$liveSchedule\"]",
                "schedule_folders" to "[]",
                "schedule_folder_map" to "{}",
                "current_schedule_id" to liveSchedule,
                "time_config_ids" to "1",
                // 作息：1 在用，9 是被删课表留下的镜像
                "time_config_1" to "{}",
                "time_config_9" to "{}",
                // 现存课表
                "schedule_${liveSchedule}_current_week" to 13,
                "schedule_${liveSchedule}_active_routine" to "1:1",
                // 现存课表身上的 1.6.7 死键
                "schedule_${liveSchedule}_morning_sections" to 4,
                "schedule_${liveSchedule}_class_duration" to 45,
                // 已删课表的残留
                "schedule_${deletedSchedule}_current_week" to 3,
                "schedule_${deletedSchedule}_class_start_time" to "2026/09/01",
                // 绑定：现存的留，已删的删
                "schedule_time_config_$liveSchedule" to 1L,
                "schedule_time_config_$deletedSchedule" to 2L,
                // 坏 JSON 留档
                "courses_corrupt" to "[{\"name\":\"坏的\"}]",
            )
        )
        val system = rows()
        seed(liveSchedule, system)
        seed(deletedSchedule, system)

        val report = hygiene(prefs, system).run()

        val left = prefs.all().keys
        // 该留下的
        assertTrue("schedule_names" in left, "全局目录键不能被当成残留删掉")
        assertTrue("schedule_folders" in left, "全局目录键不能被当成残留删掉")
        assertTrue("schedule_folder_map" in left)
        assertTrue("current_schedule_id" in left)
        assertTrue("time_config_ids" in left)
        assertTrue("time_config_1" in left, "在用作息要留")
        assertTrue("schedule_${liveSchedule}_current_week" in left, "现存课表的设置要留")
        assertTrue("schedule_${liveSchedule}_active_routine" in left, "active_routine 是活键")
        assertTrue("schedule_time_config_$liveSchedule" in left, "现存课表的作息绑定要留")

        // 该清掉的
        assertFalse("time_config_9" in left, "孤儿作息镜像")
        assertFalse("schedule_${liveSchedule}_morning_sections" in left, "1.6.7 死键")
        assertFalse("schedule_${liveSchedule}_class_duration" in left, "1.6.7 死键")
        assertFalse("schedule_${deletedSchedule}_current_week" in left, "已删课表残留")
        assertFalse("schedule_${deletedSchedule}_class_start_time" in left, "已删课表残留")
        assertFalse("schedule_time_config_$deletedSchedule" in left, "已删课表绑定")
        assertFalse("courses_corrupt" in left, "坏 JSON 留档")

        assertEquals(7, report.droppedPrefKeys)
        assertFalse(report.isEmpty)
    }

    @Test
    fun `已删课表的行与孤儿课程行被清掉，现存课表不动`() {
        val prefs = InMemoryKeyValueStore(
            mapOf(
                "schedule_names" to "[\"$liveSchedule\"]",
                "time_config_ids" to "1",
                "time_config_1" to "{}",
            )
        )
        val system = rows()
        seed(liveSchedule, system)
        seed(deletedSchedule, system)

        val report = hygiene(prefs, system).run()

        assertEquals(listOf(liveSchedule), system.allScheduleIds(), "已删课表的行必须清掉")
        assertEquals(1, report.droppedSchedules)
        // 现存课表还在，能读出设置
        assertEquals(1, system.settingsOf(liveSchedule)?.currentWeek)
    }

    @Test
    fun `课表名单为空时整轮跳过，绝不按空名单当孤儿`() {
        val prefs = InMemoryKeyValueStore(
            mapOf(
                "schedule_names" to "[]",
                "schedule_${liveSchedule}_current_week" to 13,
            )
        )
        val system = rows()
        seed(liveSchedule, system)

        val report = hygiene(prefs, system) { emptyList() }.run()

        assertTrue(report.isEmpty)
        assertTrue("schedule_${liveSchedule}_current_week" in prefs.all(), "判据不足时不许动手")
        assertEquals(listOf(liveSchedule), system.allScheduleIds(), "判据不足时不许删行")
    }

    @Test
    fun `重复跑是幂等的`() {
        val prefs = InMemoryKeyValueStore(
            mapOf(
                "schedule_names" to "[\"$liveSchedule\"]",
                "time_config_ids" to "1",
                "time_config_1" to "{}",
                "schedule_${deletedSchedule}_current_week" to 3,
            )
        )
        val system = rows()
        seed(liveSchedule, system)

        val first = hygiene(prefs, system).run()
        val second = hygiene(prefs, system).run()

        assertEquals(1, first.droppedPrefKeys)
        assertTrue(second.isEmpty, "第二轮不该再有东西可清：$second")
    }
}
