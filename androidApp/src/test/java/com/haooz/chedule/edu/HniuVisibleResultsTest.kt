package com.haooz.chedule.edu

import com.haooz.chedule.edu.HniuAcademicPreview.Kind
import com.haooz.chedule.edu.HniuVisibleResults as Visible
import com.haooz.chedule.edu.HniuVisibleResults.Phase
import com.haooz.chedule.edu.HniuVisibleResults.State
import org.junit.Assert.*
import org.junit.Test

class HniuVisibleResultsTest {
    private val term = "2026-2027-1"
    private val grade = "序号 开课学期 课程编号 课程名称 成绩 成绩标识 学分 总学时 绩点 补重学期 考核方式 考试性质 课程属性 课程性质 通选课类别".split(" ")
    private val exam = "序号 校区 考试场次 课程编号 课程名称 授课教师 考试时间 考场 座位号 准考证号 备注 操作".split(" ")

    private fun inspect(
        kind: Kind = Kind.GRADES, phase: Phase = Phase.COMPLETE,
        title: String = if (kind == Kind.GRADES) "课程成绩查询" else "考试安排查询",
        headers: List<String> = if (kind == Kind.GRADES) grade else exam,
        selected: String = term, message: String? = null, rows: List<Visible.Row> = emptyList(),
        verified: Boolean = true, adapter: String = "HNIU_01", copies: Int = 1,
    ): Visible.Outcome {
        val label = if (kind == Kind.GRADES) "开课时间" else "学年学期"
        val table = Visible.Table(title, label, selected, headers, rows, message)
        val gate = checkNotNull(HniuQueryBoundary.create("HNIU", "HNIU_01"))
        val frame = HniuQueryBoundary.Frame("https://jw.hniu.cn", true, Any(), Any())
        gate.bind(frame)
        val delivery = Visible.Delivery(gate, checkNotNull(gate.manualRequest()), frame)
        return Visible.inspect("HNIU", adapter, kind, term, phase, List(copies) { table },
            delivery.takeIf { verified })
    }

    @Test fun bothScreenshotEmptyStatesRequireExplicitCompletion() {
        for (kind in Kind.entries) {
            assertEquals(State.EMPTY, inspect(kind, message = "未查询到数据"))
            assertEquals(State.MALFORMED, inspect(kind))
            assertEquals(State.MALFORMED, inspect(kind, message = "请重新登录"))
            assertEquals(State.NOT_QUERIED, inspect(kind, Phase.NOT_QUERIED, message = "未查询到数据"))
            assertEquals(State.LOADING, inspect(kind, Phase.LOADING, message = "未查询到数据"))
        }
    }

    @Test fun ambiguousOrWrongPagesReadNothing() {
        val trap = listOf(Visible.Row(15) { error("unexpected read") })
        assertEquals(State.MISMATCH, inspect(title = "成绩认定", rows = trap))
        assertEquals(State.MISMATCH, inspect(Kind.EXAMS, title = "随堂考试查询"))
        assertEquals(State.MISMATCH, inspect(headers = exam, rows = trap))
        assertEquals(State.MISMATCH, inspect(headers = grade.dropLast(1) + "成绩", rows = trap))
        assertEquals(State.MISMATCH, inspect(selected = "2026-2027-2", rows = trap))
        assertEquals(State.MISMATCH, inspect(copies = 2, rows = trap))
        assertEquals(State.MISMATCH, inspect(adapter = "OTHER", rows = trap))
        assertEquals(State.UNVERIFIED, inspect(verified = false, rows = trap))
        assertEquals(State.EXPIRED, inspect(phase = Phase.EXPIRED, rows = trap))
        assertEquals(State.MALFORMED, inspect(message = "未查询到数据", rows = trap))
    }

    @Test fun readOnlyGradeAndCourseAfterCheckingRowTerm() {
        fun row(period: String, score: String) = Visible.Row(15) {
            when (it) {
                1 -> period
                3 -> "合成课程"
                4 -> score
                else -> error("unnecessary column")
            }
        }
        val valid = row(term, "缺考")
        val item = (inspect(rows = listOf(valid)) as Visible.Grades).items.single()
        assertEquals("合成课程", item.course)
        assertEquals("缺考", item.score)
        for (bad in listOf(row("2025-2026-1", "70"), row(term, "成绩"), row(term, "请重新登录"))) {
            assertEquals(State.MALFORMED, inspect(rows = listOf(valid, bad)))
        }
    }

    @Test fun examReadsNoTicketOrTeacherAndDoesNotInferDate() {
        fun row(room: String?) = Visible.Row(12) {
            when (it) {
                4 -> "合成考试"
                6 -> "示例时段"
                7 -> room
                8 -> "03"
                else -> error("unnecessary column")
            }
        }
        val items = (inspect(Kind.EXAMS, rows = listOf(row(""), row("模拟楼"))) as Visible.Exams).items
        assertNull(items.first().room)
        assertEquals("03", items.first().seat)
        assertEquals("模拟楼", items.last().room)
        assertEquals("示例时段", items.last().timeText)
        assertEquals(State.MALFORMED, inspect(Kind.EXAMS, rows = listOf(row(null))))
        val short = Visible.Row(11) { error("shifted row") }
        assertEquals(State.MALFORMED, inspect(Kind.EXAMS, rows = listOf(short)))
    }

    @Test fun subframeCannotTriggerCellAccessEvenWithValidMainDocument() {
        val gate = checkNotNull(HniuQueryBoundary.create("HNIU", "HNIU_01"))
        val main = HniuQueryBoundary.Frame("https://jw.hniu.cn", true, Any(), Any())
        gate.bind(main)
        val child = HniuQueryBoundary.Frame(main.origin, false, main.document, main.session)
        val delivery = Visible.Delivery(gate, checkNotNull(gate.manualRequest()), child)
        val trap = Visible.Row(15) { error("unexpected cell access") }
        val table = Visible.Table("课程成绩查询", "开课时间", term, grade, listOf(trap))
        assertEquals(State.UNVERIFIED, Visible.inspect("HNIU", "HNIU_01", Kind.GRADES, term,
            Phase.COMPLETE, listOf(table), delivery))
    }
}
