package com.haooz.chedule.edu

import com.haooz.chedule.edu.HniuAcademicPreview as Preview
import org.junit.Assert.*
import org.junit.Test

class HniuAcademicPreviewTest {
    private val grades = Preview.Request("HNIU", "HNIU_01", Preview.Kind.GRADES, "000001", "2026-2027-1")
    private val exams = Preview.Request("HNIU", "HNIU_01", Preview.Kind.EXAMS, grades.student, grades.term)
    private val exam = listOf("数学", "2026-12-12", "09:00", "11:00", "A201", "07")

    private fun results(context: Preview.Request, vararg rows: List<String>) =
        Preview.Page(Preview.Status.RESULTS, context, rows.toList())

    private fun rejected(reason: Preview.Failure, result: Preview.Result) =
        assertEquals(reason, (result as Preview.Rejected).reason)

    @Test fun loginWinsEvenWithStaleRows() {
        for (request in listOf(grades, exams)) {
            rejected(Preview.Failure.LOGIN_REQUIRED, Preview.parse(request,
                Preview.Page(Preview.Status.SIGN_IN, request, listOf(exam))))
        }
    }

    @Test fun rejectMissingOrMismatchedIdentityBeforeEmpty() {
        for (context in listOf(null, grades, Preview.Request("HNIU", "HNIU_01", exams.kind, "000002", exams.term),
            Preview.Request("HNIU", "HNIU_01", exams.kind, exams.student, "2026-2027-2"))) {
            rejected(Preview.Failure.UNVERIFIED,
                Preview.parse(exams, Preview.Page(Preview.Status.EMPTY, context)))
        }
    }

    @Test fun otherAdaptersCannotReadEvenMatchingRows() {
        for ((school, adapter) in listOf("OTHER" to "HNIU_01", "HNIU" to "OTHER")) {
            val other = Preview.Request(school, adapter, exams.kind, exams.student, exams.term)
            rejected(Preview.Failure.UNVERIFIED, Preview.parse(other, results(other, exam)))
        }
    }

    @Test fun requireExplicitEmpty() {
        val g = Preview.parse(grades, Preview.Page(Preview.Status.EMPTY, grades)) as Preview.Grades
        val e = Preview.parse(exams, Preview.Page(Preview.Status.EMPTY, exams)) as Preview.Exams
        assertTrue(g.items.isEmpty() && e.items.isEmpty())
        rejected(Preview.Failure.MALFORMED, Preview.parse(grades, results(grades)))
        rejected(Preview.Failure.MALFORMED, Preview.parse(exams,
            Preview.Page(Preview.Status.EMPTY, exams, listOf(exam))))
    }

    @Test fun preserveGradeTextAndRepeatAttempts() {
        val result = Preview.parse(grades, results(grades, listOf(" 数学 ", "0"),
            listOf("数学", "87.50"), listOf("体育", "合格"))) as Preview.Grades
        assertEquals(listOf("0", "87.50", "合格"), result.items.map { it.score })
        assertEquals("数学", result.items.first().course)
        assertFalse(result.items.toString().contains("87.50"))
    }

    @Test fun neverInventLocationOrLoseLeadingZero() {
        val page = results(exams, exam, exam.take(4) + listOf(" ", "07"))
        val items = (Preview.parse(exams, page) as Preview.Exams).items
        assertEquals("A201", items[0].previewItem(0).location)
        assertNull(items[1].location)
        assertEquals("", items[1].previewItem(1).location)
        assertEquals("07", items[1].previewItem(1).exam?.seat)
    }

    @Test fun rejectWholeBatchOnMalformedRow() {
        for (bad in listOf(exam.dropLast(1), exam + "?") +
            listOf("2026-02-30", "2026/12/12").map { exam.toMutableList().apply { set(1, it) } } +
            listOf("24:00", "09:00", "08:00", "9:30", "10:01:00").map {
                exam.toMutableList().apply { set(3, it) }
            }) {
            rejected(Preview.Failure.MALFORMED, Preview.parse(exams, results(exams, exam, bad)))
        }
        for (bad in listOf(listOf("", "90"), listOf("数学", " "), listOf("数学"))) {
            rejected(Preview.Failure.MALFORMED, Preview.parse(grades, results(grades, bad)))
        }
    }

    @Test fun rejectMisclassifiedGradeRows() {
        for (value in listOf("成绩", "请重新登录", "\u200B", "9\u200D0", "\uFEFF", "未知", "90分?")) {
            rejected(Preview.Failure.MALFORMED, Preview.parse(grades,
                results(grades, listOf("数学", "70"), listOf("语文", value))))
        }
        for (name in listOf("课程名称", "请重新登录", "\u200B")) {
            rejected(Preview.Failure.MALFORMED, Preview.parse(grades, results(grades, listOf(name, "80"))))
        }
    }

    @Test fun preserveFailuresAbsencesAndLetterGrades() {
        val scores = listOf("0", "39.50", "挂科", "不及格", "缺考", "不合格", "优秀", "A-", "F")
        val page = Preview.Page(Preview.Status.RESULTS, grades, scores.map { listOf("数学", it) })
        assertEquals(scores, (Preview.parse(grades, page) as Preview.Grades).items.map { it.score })
    }

    @Test fun rejectNonEmptyForeignResponsesAndStaleLogin() {
        for (request in listOf(grades, exams)) {
            val row = if (request == grades) listOf("数学", "80") else exam
            for (other in listOf(
                Preview.Request("HNIU", "HNIU_01", request.kind, "000002", request.term),
                Preview.Request("HNIU", "HNIU_01", request.kind, request.student, "2026-2027-2"),
            )) {
                rejected(Preview.Failure.UNVERIFIED, Preview.parse(request, results(other, row)))
            }
            rejected(Preview.Failure.LOGIN_REQUIRED, Preview.parse(request,
                Preview.Page(Preview.Status.SIGN_IN, request, listOf(row))))
        }
    }

    private fun dated(request: Preview.Request, day: String): Preview.Result {
        val row = exam.toMutableList().apply { set(1, day) }
        return Preview.parse(request, results(request, row))
    }

    @Test fun crossYearAndHolidayBoundariesUseCampusGrouping() {
        val spring = Preview.Request("HNIU", "HNIU_01", exams.kind, exams.student, "2026-2027-2")
        for (day in listOf("2026-08-01", "2026-12-31", "2027-01-01", "2027-01-31")) {
            assertTrue(dated(exams, day) is Preview.Exams)
            rejected(Preview.Failure.MALFORMED, dated(spring, day))
        }
        for (day in listOf("2027-02-01", "2027-07-31")) {
            assertTrue(dated(spring, day) is Preview.Exams)
            rejected(Preview.Failure.MALFORMED, dated(exams, day))
        }
        for (day in listOf("0000-01-01", "2026-07-31", "2027-08-01", "2027-02-29")) {
            rejected(Preview.Failure.MALFORMED, dated(exams, day))
            rejected(Preview.Failure.MALFORMED, dated(spring, day))
        }
    }

    @Test fun rejectMissingColumnInsteadOfShiftingSeat() {
        val short = exam.take(4) + "07"
        rejected(Preview.Failure.MALFORMED, Preview.parse(exams, results(exams, short)))
        val page = results(exams, exam.take(4) + listOf("", "07"))
        val item = (Preview.parse(exams, page) as Preview.Exams).items.single().previewItem(0)
        assertEquals("", item.location)
        assertEquals("07", item.exam?.seat)
    }
}
