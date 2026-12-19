package com.haooz.chedule.edu

import com.haooz.chedule.edu.HniuAcademicPreview as Preview

/**
 * Offline contract for a single visible results table. No registered WebView caller.
 * A future host must independently establish transport, frame and session continuity.
 * Never derive that assurance from page text or a user-selected filter.
 */
internal object HniuVisibleResults {
    enum class Phase { NOT_QUERIED, LOADING, EXPIRED, COMPLETE }
    sealed interface Outcome
    enum class State : Outcome { NOT_QUERIED, LOADING, EMPTY, EXPIRED, MISMATCH, UNVERIFIED, MALFORMED }

    class Grades(val items: List<Preview.Grade>) : Outcome
    class Exams(val items: List<Exam>) : Outcome
    // Keep time verbatim until a nonempty example establishes the school's format.
    class Exam(val course: String, val timeText: String, val room: String?, val seat: String?)

    // Call only for visible, structurally aligned cells. Never serialize the whole row.
    class Row(val width: Int, val readVisible: (Int) -> String?)
    class Table(
        val title: String,
        val termLabel: String,
        val selectedTerm: String,
        val headers: List<String>,
        val rows: List<Row>,
        val message: String? = null,
    )

    private val gradeHeaders = listOf(
        "序号", "开课学期", "课程编号", "课程名称", "成绩", "成绩标识", "学分", "总学时", "绩点",
        "补重学期", "考核方式", "考试性质", "课程属性", "课程性质", "通选课类别",
    )
    private val examHeaders = listOf(
        "序号", "校区", "考试场次", "课程编号", "课程名称", "授课教师", "考试时间", "考场",
        "座位号", "准考证号", "备注", "操作",
    )

    class Delivery(
        val boundary: HniuQueryBoundary,
        val attempt: HniuQueryBoundary.Attempt,
        val sender: HniuQueryBoundary.Frame,
    )

    fun inspect(
        school: String, adapter: String, expected: Preview.Kind, term: String,
        phase: Phase, tables: List<Table>, delivery: Delivery? = null,
    ): Outcome {
        if (school != "HNIU" || adapter != "HNIU_01" || phase != Phase.COMPLETE) {
            delivery?.boundary?.invalidate()
            if (school != "HNIU" || adapter != "HNIU_01") return State.MISMATCH
            return when (phase) {
                Phase.NOT_QUERIED -> State.NOT_QUERIED
                Phase.LOADING -> State.LOADING
                Phase.EXPIRED -> State.EXPIRED
                Phase.COMPLETE -> State.MISMATCH
            }
        }
        if (delivery == null) return State.UNVERIFIED
        return delivery.boundary.consume(delivery.attempt, delivery.sender) {
            match(expected, term, tables)
        } ?: State.UNVERIFIED
    }

    private fun match(expected: Preview.Kind, term: String, tables: List<Table>): Outcome {
        val table = tables.singleOrNull() ?: return State.MISMATCH
        val grades = expected == Preview.Kind.GRADES
        val headers = if (grades) gradeHeaders else examHeaders
        val title = if (grades) "课程成绩查询" else "考试安排查询"
        val label = if (grades) "开课时间" else "学年学期"
        if (table.title != title || table.termLabel != label || table.headers != headers ||
            table.selectedTerm != term || !Preview.validTerm(term)
        ) return State.MISMATCH

        if (table.message == "未查询到数据" && table.rows.isEmpty()) return State.EMPTY
        if (table.message != null || table.rows.isEmpty() || table.rows.any { it.width != headers.size }) {
            return State.MALFORMED
        }
        return try {
            fun Row.cell(name: String) = requireNotNull(readVisible(headers.indexOf(name)))
            fun Row.optional(name: String) = cell(name).takeUnless(String::isBlank)?.let(Preview::field)
            if (grades) Grades(table.rows.map { row ->
                require(row.cell("开课学期").trim() == term)
                Preview.Grade(Preview.course(row.cell("课程名称")), Preview.score(row.cell("成绩")))
            }) else Exams(table.rows.map { row ->
                Exam(Preview.course(row.cell("课程名称")), Preview.field(row.cell("考试时间")),
                    row.optional("考场"), row.optional("座位号"))
            })
        } catch (_: IllegalArgumentException) {
            State.MALFORMED
        }
    }
}
