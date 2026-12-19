package com.haooz.chedule.edu

import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.ExamInfo
import com.haooz.chedule.data.model.CampusTerm
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException

/**
 * Offline HNIU_01 contract only. No live page decoder or registered caller.
 * A future decoder must verify the response owner and term independently of form inputs.
 * Only explicit empty results count as empty. Incomplete pages must be rejected upstream.
 */
internal object HniuAcademicPreview {
    enum class Kind { GRADES, EXAMS }
    enum class Status { SIGN_IN, EMPTY, RESULTS }
    enum class Failure { LOGIN_REQUIRED, UNVERIFIED, MALFORMED }

    class Request(
        val school: String, val adapter: String, val kind: Kind, val student: String, val term: String,
    )
    class Page(
        val status: Status,
        val context: Request? = null,
        val rows: List<List<String>> = emptyList(),
    )

    sealed interface Result
    class Rejected(val reason: Failure) : Result
    class Grades(val items: List<Grade>) : Result
    class Exams(val items: List<Exam>) : Result

    class Grade(val course: String, val score: String)
    class Exam(
        val course: String, val date: LocalDate, val start: LocalTime, val end: LocalTime,
        val location: String?, val seat: String?,
    ) {
        // For in-memory rendering only. Do not pass to upsertAgenda or sync.
        fun previewItem(index: Int) = AgendaItem(
            id = "hniu-preview-$index", title = course, date = date.toString(),
            startTime = start.toString(), endTime = end.toString(),
            location = location.orEmpty(), exam = ExamInfo(seat.orEmpty()),
        )
    }

    internal fun validTerm(term: String) =
        term.matches(Regex("20[0-9]{2}-20[0-9]{2}-[12]")) &&
            term.take(4).toInt() + 1 == term.substring(5, 9).toInt()

    fun parse(request: Request, page: Page): Result {
        if (page.status == Status.SIGN_IN) return Rejected(Failure.LOGIN_REQUIRED)
        val owner = page.context ?: return Rejected(Failure.UNVERIFIED)
        if (request.school != "HNIU" || request.adapter != "HNIU_01" ||
            owner.school != request.school || owner.adapter != request.adapter ||
            owner.kind != request.kind || owner.student != request.student ||
            owner.term != request.term || !request.student.matches(Regex("[0-9]{6,20}")) ||
            !validTerm(request.term)
        ) return Rejected(Failure.UNVERIFIED)

        if ((page.status == Status.EMPTY) != page.rows.isEmpty()) return Rejected(Failure.MALFORMED)
        return try {
            when (request.kind) {
                Kind.GRADES -> Grades(page.rows.map { row ->
                    require(row.size == 2)
                    Grade(course(row[0]), score(row[1]))
                })
                Kind.EXAMS -> Exams(page.rows.map { exam(it, request.term) })
            }
        } catch (_: DateTimeParseException) {
            Rejected(Failure.MALFORMED)
        } catch (_: IllegalArgumentException) {
            Rejected(Failure.MALFORMED)
        }
    }

    internal fun field(value: String): String = value.trim().also {
        require(it.isNotBlank() && it.none { ch ->
            ch.isISOControl() || ch.category == CharCategory.FORMAT
        })
    }

    // Synthetic preview vocabulary only. Unknown labels reject the entire page.
    private val gradeText = setOf(
        "优", "良", "中", "优秀", "良好", "中等", "及格", "不及格", "合格", "不合格",
        "通过", "未通过", "挂科", "缺考", "缓考", "免考", "旷考", "作弊", "违纪",
    )
    private val gradePattern = Regex("""[0-9]+(?:[.][0-9]+)?|[A-F][+-]?""")

    internal fun score(raw: String) = field(raw).also {
        require(it in gradeText || gradePattern.matches(it))
    }

    internal fun course(raw: String) = field(raw).also {
        require(it.any(Char::isLetterOrDigit))
        require(it !in setOf("课程名称", "课程名", "课程", "成绩"))
        require("登录" !in it && "登陆" !in it)
    }

    // Match Nexio's local grouping only. This does not establish school holiday dates.
    private fun exam(row: List<String>, term: String): Exam {
        require(row.size == 6)
        val date = field(row[1])
        require(date.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")))
        fun time(value: String): LocalTime {
            val text = field(value)
            require(text.matches(Regex("[0-9]{2}:[0-9]{2}")))
            return LocalTime.parse(text)
        }
        val start = time(row[2])
        val end = time(row[3])
        require(end > start)
        val day = LocalDate.parse(date)
        val year = term.take(4).toInt()
        val expected = if (term.endsWith("-1")) {
            CampusTerm(year, CampusTerm.Season.AutumnWinter)
        } else {
            CampusTerm(year + 1, CampusTerm.Season.SpringSummer)
        }
        require(CampusTerm.of(kotlinx.datetime.LocalDate.parse(date)) == expected)
        return Exam(course(row[0]), day, start, end,
            row[4].takeUnless(String::isBlank)?.let(::field),
            row[5].takeUnless(String::isBlank)?.let(::field))
    }
}
