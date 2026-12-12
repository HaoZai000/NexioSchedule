package com.haooz.chedule.ui.screens

import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.ExamInfo
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.ui.activities.classschedule.toCardCourse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 点击展开的范围：按「时间连通」的一整摞，不是「与点中这张直接相交」的那几张。
 *
 * 1-2、2-3、3-4 依次搭着，点 3-4 时 1-2 与 3-4 本身并不相交，必须靠 2-3 连过去才收得全。
 */
class ExpandCardChainTest {

    private val sectionTimes = Course.defaultSectionTimes

    @Test
    fun `链式叠压点末尾也要整串展开`() {
        val first = base("12", startSection = 1, endSection = 2)
        val middle = base("23", startSection = 2, endSection = 3)
        val last = base("34", startSection = 3, endSection = 4)

        val chain = buildExpandCardChain(
            target = last,
            courses = listOf(first, middle, last),
            agenda = emptyList(),
            week = 5,
            sectionTimes = sectionTimes,
        )

        assertEquals("34", chain.courses.first().id, "点中的那张必须在首位")
        assertEquals(setOf("12", "23", "34"), chain.courses.map { it.id }.toSet())
    }

    @Test
    fun `不相接的课不会被带出来`() {
        val first = base("12", startSection = 1, endSection = 2)
        val middle = base("23", startSection = 2, endSection = 3)
        val last = base("34", startSection = 3, endSection = 4)
        val unrelated = base("56", startSection = 5, endSection = 6)

        val chain = buildExpandCardChain(
            target = last,
            courses = listOf(first, middle, last, unrelated),
            agenda = emptyList(),
            week = 5,
            sectionTimes = sectionTimes,
        )

        assertEquals(setOf("12", "23", "34"), chain.courses.map { it.id }.toSet())
        assertTrue("56" !in chain.sourceOrder)
    }

    @Test
    fun `别周的课也留在这一摞里`() {
        val current = base("now", startSection = 3, endSection = 4, startWeek = 1, endWeek = 9)
        val other = base("later", startSection = 3, endSection = 4, startWeek = 10, endWeek = 16)

        val chain = buildExpandCardChain(
            target = current,
            courses = listOf(current, other),
            agenda = emptyList(),
            week = 5,
            sectionTimes = sectionTimes,
        )

        assertEquals(2, chain.courses.size, "别周同格课在源界面淡显，展开时必须一起还原")
    }

    @Test
    fun `除点中那张外，链内顺序与叠压序一致`() {
        val first = base("12", startSection = 1, endSection = 2) // 08:00 起
        val middle = base("23", startSection = 2, endSection = 3) // 08:55 起
        val last = base("34", startSection = 3, endSection = 4) // 10:00 起

        val chain = buildExpandCardChain(
            target = first,
            courses = listOf(first, middle, last),
            agenda = emptyList(),
            week = 5,
            sectionTimes = sectionTimes,
        )

        // 开始越早越压在上面：叠压序（底 → 顶）= 34、23、12
        assertEquals(listOf("34", "23", "12"), chain.sourceOrder)
        // 点中的那张永远在首位当形变起点，其余按同一份叠压序
        assertEquals(listOf("12", "34", "23"), chain.courses.map { it.id })
    }

    @Test
    fun `重叠考试卡和详情只显示科目原名且保留本地化座位`() {
        val exam = AgendaItem(
            id = "exam", title = "Math", date = "2026-12-12", startTime = "08:15", endTime = "09:30",
            location = "B203", note = "Calculator", exam = ExamInfo(seat = "07"),
        )
        val course = base("12", startSection = 1, endSection = 2)
        val detail = buildExpandCardChain(
            target = course, courses = listOf(course), agenda = listOf(exam),
            week = 5, sectionTimes = sectionTimes,
        ).courses.single { it.id == exam.id }

        assertEquals(exam.title, detail.name)
        assertEquals(CampusStr.examCardSeat("07"), detail.teacher)
        assertEquals(exam.toCardCourse().name, detail.name)
        assertEquals("B203", detail.classroom)
        assertEquals("Math", exam.title)
        assertEquals("", exam.copy(exam = ExamInfo(seat = " ")).toExpandCourse(5).teacher)

        val event = exam.copy(exam = null)
        assertEquals(event.title, event.toCardCourse().name)
        assertEquals(event.note, event.toCardCourse().teacher)
        assertEquals("", event.toExpandCourse(5).teacher)
    }

    private fun base(
        id: String,
        startSection: Int,
        endSection: Int,
        startWeek: Int = 1,
        endWeek: Int = 16,
    ) = Course(
        id = id,
        name = id,
        classroom = "",
        teacher = "",
        dayOfWeek = 1,
        startSection = startSection,
        endSection = endSection,
        startWeek = startWeek,
        endWeek = endWeek,
        weekType = Course.WEEK_TYPE_ALL,
        colorRes = 0L,
    )
}
