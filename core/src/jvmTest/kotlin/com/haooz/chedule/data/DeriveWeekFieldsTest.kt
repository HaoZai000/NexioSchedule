package com.haooz.chedule.data

import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.deriveWeekFields
import kotlin.test.Test
import kotlin.test.assertEquals

/** 周次派生：连续区间压成 min/max + weekType，非连续存明细。 */
class DeriveWeekFieldsTest {

    @Test
    fun `连续全周压成区间且不存明细`() {
        val (weekType, weeks) = deriveWeekFields((3..9).toSet())
        assertEquals(Course.WEEK_TYPE_ALL, weekType)
        assertEquals(emptyList(), weeks)
    }

    @Test
    fun `单双周识别为对应 weekType 且保留明细`() {
        // 单/双周没填满 min..max 区间，isContiguous=false，按原设计仍存明细。
        val odd = deriveWeekFields(setOf(1, 3, 5, 7))
        assertEquals(Course.WEEK_TYPE_ODD, odd.first)
        assertEquals(listOf(1, 3, 5, 7), odd.second)

        val even = deriveWeekFields(setOf(2, 4, 6, 8))
        assertEquals(Course.WEEK_TYPE_EVEN, even.first)
        assertEquals(listOf(2, 4, 6, 8), even.second)
    }

    @Test
    fun `填满区间的单周压成全周类型不存明细`() {
        // {1,2,3,4} 填满 1..4，压成区间且 weekType=ALL。
        val (weekType, weeks) = deriveWeekFields(setOf(1, 2, 3, 4))
        assertEquals(Course.WEEK_TYPE_ALL, weekType)
        assertEquals(emptyList(), weeks)
    }

    @Test
    fun `非连续周存明细且 weekType 归为全周`() {
        val (weekType, weeks) = deriveWeekFields(setOf(1, 2, 5, 9))
        assertEquals(Course.WEEK_TYPE_ALL, weekType)
        assertEquals(listOf(1, 2, 5, 9), weeks)
    }

    @Test
    fun `单周视为连续全周区间`() {
        val (weekType, weeks) = deriveWeekFields(setOf(7))
        assertEquals(Course.WEEK_TYPE_ALL, weekType)
        assertEquals(emptyList(), weeks)
    }
}
