package com.haooz.chedule.data

import com.haooz.chedule.data.holiday.HolidayEndCourseExclusion
import com.haooz.chedule.data.holiday.HolidayManager
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 推送到手环时读的是「被推送的那张课表」，不是当前正在编辑的那张。
 *
 * 回归点：`DayScheduleResolver` 为整表渲染构造 overrides 时，节假日排除范围若走无参重载，
 * 就会读到当前界面课表的设置，导致推给手环的假期规则和当前表串味。
 */
class HolidayWatchIsolationTest {

    @BeforeTest
    fun setUp() {
        // 每个用例从空存储起步；AppStorage 是工程单例，不这样做会读到上一个用例的分区。
        AppStorage.init { InMemoryKeyValueStore() }
    }

    @Test
    fun `non-current schedule does not inherit current exclusion settings`() {
        val target = "手表课表"

        // 只改「当前课表」：无参重载读写 currentScheduleId() 对应的分区。
        HolidayManager.saveEndCourseExclusion(
            HolidayEndCourseExclusion(enabled = true, startSection = 1, endSection = 2),
        )
        assertTrue(HolidayManager.loadEndCourseExclusion().enabled, "当前课表应已生效")

        // 同一时刻按 scheduleId 读另一张表：必须是它自己的空设置，不能跟着当前表走。
        assertFalse(
            HolidayManager.loadEndCourseExclusion(target).enabled,
            "别的课表不该继承当前课表的放假剔除设置",
        )
        assertTrue(
            HolidayManager.loadFor(2026, target).isEmpty(),
            "别的课表不该读到当前课表的节假日",
        )
    }
}
