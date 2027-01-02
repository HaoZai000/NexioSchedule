package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.campus.CampusRecord
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.CampusTerm
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.ExamCourseLink
import com.haooz.chedule.data.model.ExamInfo
import com.haooz.chedule.i18n.AppLanguage
import com.haooz.chedule.i18n.LanguagePref
import com.haooz.chedule.ui.activities.calendarLocation
import com.haooz.chedule.ui.screens.AgendaFormState
import com.haooz.chedule.ui.screens.examCourseOptions
import com.haooz.nexioui.theme.NexioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.Bitmap

class CampusScheduleTest {
    @Test
    fun syncTraceKeepsSourceLocationWithoutMessagesOrCauses() {
        val error = IllegalStateException("https://school.test/?token=secret\nCookie: secret", Exception("password=secret"))
        error.addSuppressed(Exception("sessionid=secret"))
        val trace = campusSyncTrace(error)
        assertTrue(trace.contains("IllegalStateException"))
        assertTrue(trace.contains("CampusScheduleTest.kt:"))
        assertFalse(trace.contains("secret"))
        assertFalse(trace.contains("school.test"))
    }

    private val date = LocalDate(2026, 12, 12)
    private val exam = AgendaItem("id", "Math", date.toString(), "09:00", "11:00", exam = ExamInfo())

    @Test
    fun examCalendarLocationUsesIcsColumnsAndKeepsNotesSeparate() {
        val previous = AppLanguage.pref
        try {
            AppLanguage.set(LanguagePref.ZH)
            val item = exam.copy(location = "B203", exam = ExamInfo(seat = " 07 "), note = "带证件")
            assertEquals("B203｜座位 07", item.calendarLocation())
            assertEquals("｜座位 07", item.copy(location = "").calendarLocation())
            assertEquals("B203｜", item.copy(exam = ExamInfo(seat = " ")).calendarLocation())
            assertEquals("", exam.calendarLocation())
            assertEquals("B203", item.copy(exam = null).calendarLocation())
        } finally {
            AppLanguage.set(previous)
        }
    }

    @Test
    fun editingFromAnotherEntryKeepsExamAndSeat() {
        val item = exam.copy(exam = ExamInfo(seat = "12B"))
        val form = AgendaFormState(item, date, null, null)
        assertTrue(form.isExam)
        assertEquals("12B", form.seat)
        assertEquals(item.title, form.title)
    }

    @Test
    fun selectingACourseFillsAnEmptySubjectAndPreservesCustomText() {
        val form = AgendaFormState(null, date, null, null, newExam = true)
        val math = ExamCourseLink("math", "高等数学")
        val physics = ExamCourseLink("physics", "物理")
        form.selectExamCourse(math)
        assertEquals(math.name, form.title)
        form.selectExamCourse(physics)
        assertEquals(physics.name, form.title)
        form.title = "期末补考"
        form.selectExamCourse(math)
        assertEquals("期末补考", form.title)
        assertEquals(math, form.examForSave(emptyList())?.linkedCourse)
        form.selectExamCourse(null)
        assertEquals("期末补考", form.title)
        assertNull(form.examForSave(emptyList())?.linkedCourse)
    }

    @Test
    fun coursePickerGroupsTimesAndKeepsTheSelectedIdWhenEditing() {
        val course = Course(
            id = "first", name = "数学2", classroom = "", teacher = "", dayOfWeek = 1,
            startSection = 1, endSection = 2, startWeek = 1, endWeek = 12, weekType = 0,
            colorRes = Course.courseColors.first(),
        )
        val courses = listOf(
            course.copy(id = "other", name = "数学10"), course,
            course.copy(id = "selected", dayOfWeek = 3), course.copy(id = "blank", name = " "),
        )
        val link = ExamCourseLink("selected", "数学")
        val info = ExamInfo("12B", "闭卷", link)
        val form = AgendaFormState(exam.copy(exam = info), date, null, null)
        val options = examCourseOptions(courses, form.linkedCourse?.id)
        assertEquals(listOf(link.copy(name = "数学2"), ExamCourseLink("other", "数学10")), options)
        assertEquals(info, form.examForSave(emptyList()))
        assertEquals(info.copy(linkedCourse = options.first()), form.examForSave(courses))
        assertEquals(exam.title, form.title)
    }

    @Test
    fun onlyRegularEventsCanCrossMidnight() {
        val form = AgendaFormState(null, date, null, null, newExam = true)
        assertFalse(form.acceptsTimeRange("23:00", "01:00"))
        assertFalse(form.acceptsTimeRange("09:00", "09:00"))
        assertTrue(form.acceptsTimeRange("09:00", "11:00"))
        val event = AgendaFormState(null, date, null, null)
        assertTrue(event.acceptsTimeRange("23:00", "01:00"))
    }

    @Test
    fun startIsInclusiveAndEndIsExclusive() {
        fun status(minute: Int) = examSchedule(listOf(exam), date, minute).single().status
        assertEquals(ExamStatus.Upcoming, status(539))
        assertEquals(ExamStatus.Ongoing, status(540))
        assertEquals(ExamStatus.Ongoing, status(659))
        assertEquals(ExamStatus.Ended, status(660))
    }

    @Test
    fun nearestExamsFirstAndGlobalEventsExcluded() {
        val items = listOf(
            exam.copy(id = "global", exam = null),
            exam.copy(id = "nextYear", date = "2027-01-02"),
            exam.copy(id = "yesterday", date = "2026-12-11"),
            exam.copy(id = "later", startTime = "10:45"),
            exam.copy(id = "earlier", startTime = "07:30", endTime = "08:30"),
            exam,
        )
        assertEquals(listOf("id", "later", "nextYear", "earlier", "yesterday"),
            examSchedule(items, date, 600).map { it.item.id })
    }

    private fun examOn(name: String, date: String) = exam.copy(
        id = name, title = name, date = date, location = "B203", exam = ExamInfo(seat = "07"),
    )

    @Test
    fun januarySharesAutumnAndOnlyCurrentTermSkipsItsHeading() {
        val previous = AppLanguage.pref
        try {
            AppLanguage.set(LanguagePref.ZH)
            val today = LocalDate(2027, 1, 20)
            val exams = examSchedule(listOf(
                examOn("程序设计", "2027-01-20"), examOn("高等数学", "2027-01-31"), examOn("线性代数", "2026-12-28"),
                examOn("大学英语", "2026-07-31"), examOn("微观经济学", "2026-02-01"),
                examOn("概率论", "2026-01-31"), examOn("大学物理", "2027-02-01"),
            ), today, 600)
            val sections = campusSections(exams, today, ExamSlot::date)
            assertEquals(listOf(null, "2026-2027 第2学期", "2025-2026 第2学期", "2025-2026 第1学期"),
                sections.map { it.heading })
            assertEquals(listOf("程序设计", "高等数学", "线性代数"), sections.first().records.map { it.item.title })
            assertEquals(listOf("大学英语", "微观经济学"), sections[2].records.map { it.item.title })
            for (dark in listOf(false, true)) for (width in listOf(380, 480)) {
                val state = LazyListState()
                var primary = 0
                val scene = ImageComposeScene(width, 1280, density = Density(1f)) {
                    NexioTheme(isDark = dark) {
                        primary = NexioTheme.colorScheme.primary.toArgb()
                        LazyColumn(Modifier.fillMaxSize().background(NexioTheme.colorScheme.surface),
                            state = state, contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            examSections(sections, today, 600) {}
                        }
                    }
                }
                try {
                    scene.render().use { image ->
                        // 标题与卡片共用列表项，状态变化不画线，只有切换学期才画线。
                        assertEquals(exams.size, state.layoutInfo.totalItemsCount)
                        Bitmap.makeFromImage(image).use { pixels ->
                            val surface = pixels.getColor(0, 0)
                            val upcoming = state.layoutInfo.visibleItemsInfo[1]
                            // 首场进行中的考试没有小标题，描边只在卡片内侧。
                            assertEquals(surface, pixels.getColor(15, 60))
                            assertEquals(primary, pixels.getColor(16, 60))
                            assertEquals(primary, pixels.getColor(image.width / 2, 16))
                            assertNotEquals(primary, pixels.getColor(16, upcoming.offset + 80))
                            val starts = sections.drop(1).map { "exam:${it.records.first().item.id}" }
                            for (item in state.layoutInfo.visibleItemsInfo) {
                                val top = item.offset + state.layoutInfo.beforeContentPadding
                                if (item.key !in starts) {
                                    assertEquals(surface, pixels.getColor(20, top))
                                    continue
                                }
                                val y = top + 12
                                // 16dp 列表边距 + 8dp 分隔线内缩；标题上下仍用 SmallTitle 自身留白。
                                assertEquals(surface, pixels.getColor(23, y))
                                assertNotEquals(surface, pixels.getColor(24, y))
                                assertNotEquals(surface, pixels.getColor(image.width - 25, y))
                                assertEquals(surface, pixels.getColor(image.width - 24, y))
                                // 窄屏跨年日期会换行，只比较标题到卡片顶边的距离。
                                fun cardTop(offset: Int, from: Int): Int = (from..100).first { dy ->
                                    pixels.getColor(image.width / 2, offset + dy) != surface
                                }
                                val baseline = cardTop(upcoming.offset + state.layoutInfo.beforeContentPadding, 0)
                                assertEquals(baseline + 12 + 1 + 12, cardTop(top, 25))
                            }
                        }
                    }
                } finally {
                    scene.close()
                }
            }
            val afterRollover = campusSections(exams, LocalDate(2027, 2, 1), ExamSlot::date)
            assertNull(afterRollover.first().heading)
            assertEquals("2026-2027 第1学期", afterRollover[1].heading)
        } finally {
            AppLanguage.set(previous)
        }
    }

    @Test
    fun movingAnExamAcrossAugustRegroupsTheSameRecord() {
        val today = LocalDate(2026, 8, 1)
        val original = examOn("数学", "2026-07-31")
        fun section(item: AgendaItem) = campusSections(examSchedule(listOf(item), today, 0), today, ExamSlot::date).single()
        assertEquals(false, section(original).isCurrent)
        val moved = section(original.copy(date = "2026-08-01"))
        assertNull(moved.heading)
        assertEquals(original.id, moved.records.single().item.id)
    }

    @Test
    fun gradeSectionsGroupByTermNewestFirst() {
        val previous = AppLanguage.pref
        try {
        AppLanguage.set(LanguagePref.ZH)
        val records = listOf(
            CampusRecord("数学", listOf("成绩 90"), mapOf("term" to "2024-2025-2")),
            CampusRecord("英语", listOf("成绩 80"), mapOf("term" to "2025-2026-1")),
            CampusRecord("体育", listOf("成绩 85"), mapOf("term" to "2025-2026-1")),
            CampusRecord("物理", emptyList(), emptyMap()),
        )
        val sections = gradeSections(records, LocalDate(2026, 12, 16))
        assertEquals(listOf("2026-2027 第1学期", "2025-2026-1", "2024-2025-2"), sections.map { it.label })
        assertEquals(listOf("英语", "体育"), sections[1].records.map { it.title })
        assertEquals(CampusTerm(2025, CampusTerm.Season.SpringSummer), parseGradeTerm("2024-2025-2"))
        assertEquals(CampusTerm(2025, CampusTerm.Season.AutumnWinter), parseGradeTerm("2025-2026学年第一学期"))
        } finally { AppLanguage.set(previous) }
    }
}
