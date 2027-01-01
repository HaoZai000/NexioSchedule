package com.haooz.chedule.data

import com.haooz.chedule.data.backup.AGENDA_ITEMS_KEY
import com.haooz.chedule.data.backup.BackupPayload
import com.haooz.chedule.data.backup.agendaItemsCountInBackup
import com.haooz.chedule.data.backup.decodeAgendaItems
import com.haooz.chedule.data.backup.encodeAgendaItems
import com.haooz.chedule.data.backup.encodeBackupJson
import com.haooz.chedule.data.backup.encodeStringList
import com.haooz.chedule.data.backup.parseBackupPayload
import com.haooz.chedule.data.backup.restoreFullBackup
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.model.AgendaRepeat
import com.haooz.chedule.data.model.ExamCourseLink
import com.haooz.chedule.data.model.ExamInfo
import com.haooz.chedule.data.platform.AgendaCalendarBridge
import com.haooz.chedule.data.repo.AgendaRepository
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.repo.ScheduleWeekContent
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

/**
 * 日程的全量备份契约：日程是全局数据，只随全量备份走，恢复时整份替换并逐条写日历。
 * 单课表导入与「不带日程的老备份」都不能碰本机日程，否则用户只是导一张课表就丢了日程。
 */
class AgendaBackupTest {

    private lateinit var repository: CourseRepository

    @BeforeTest
    fun setUp() {
        AppStorage.init { InMemoryKeyValueStore() }
        installInMemoryCourseRows()
        repository = CourseRepository.getInstance()
        repository.invalidateAllCaches()
        AgendaRepository().replaceAll(emptyList())
    }

    private val sample = listOf(
        AgendaItem(
            id = "agenda-1",
            title = "交实验报告",
            date = "2026-12-11",
            startTime = "15:00",
            endTime = "16:00",
            location = "实验楼 302",
            note = "带纸质版",
            color = 0xFF4CAF50,
            reminderMinutes = 30,
            lastModified = 1_800_000_000_000L,
        ),
        // 不提醒、跟随主题色：空值字段也要能原样回来
        AgendaItem(
            id = "agenda-2",
            title = "组会",
            date = "2026-12-12",
            startTime = "09:00",
            endTime = "10:00",
            color = AgendaItem.NO_COLOR,
            reminderMinutes = null,
            lastModified = 1_800_000_100_000L,
        ),
    )

    /** 与备份页「全部备份」同构：清单 + 课表键 + 日程键，课程留空。 */
    private fun fullBackup(name: String): MutableMap<String, Any> {
        val cleaned = repository.exportAllPreferences()
            .filterKeys { !it.startsWith("schedule_") && !it.startsWith("time_config_") }
            .toMutableMap()
        cleaned["schedule_names"] = encodeStringList(listOf(name))
        cleaned["schedule_folders"] = "[]"
        cleaned["current_schedule_id"] = name
        cleaned["schedule_${name}_courses"] = "[]"
        return cleaned
    }

    private val examA = sample.first().copy(
        id = "exam-a", title = "高数", date = "2026-12-18", exam = ExamInfo("A-09"),
    )
    private val examB = examA.copy(id = "exam-b", date = "2026-12-25", exam = ExamInfo())

    @Test
    fun linkedExamSurvivesBackupAndRefreshUntilUnlinked() {
        val agenda = AgendaRepository()
        val link = ExamCourseLink("math-id", "高等数学")
        val linked = examA.copy(exam = ExamInfo("A-09", "期末", link))
        agenda.upsert(linked)
        assertEquals(listOf(linked), decodeAgendaItems(agenda.rawJsonForBackup()))

        val refreshed = examA.copy(exam = ExamInfo("A-10", "闭卷"))
        agenda.replacePrefix("exam-", listOf(refreshed, examB))
        assertEquals(listOf(refreshed.copy(exam = ExamInfo("A-10", "闭卷", link)), examB), agenda.getAll())

        agenda.upsert(refreshed)
        agenda.replacePrefix("exam-", listOf(examA))
        assertEquals(listOf(examA), decodeAgendaItems(agenda.rawJsonForBackup()))
        assertTrue("linkedCourse" !in agenda.rawJsonForBackup())
    }

    @Test
    fun malformedCourseLinkKeepsExam() {
        val items = decodeAgendaItems("""[{
            "id":"exam-a","date":"2026-12-18","start":"15:00","end":"16:00",
            "exam":{"seat":"A-09","linkedCourse":{"id":[],"name":"高等数学"}}
        }]""")
        assertEquals(ExamInfo("A-09"), items.single().exam)
    }

    @Test
    fun `兼容旧日程和带课表的考试且重编码只保留座位`() {
        val items = decodeAgendaItems("""[
            {"id":"old","date":"2026-12-11","start":"23:00","end":"01:00"},
            {"id":"bad","date":"2026-12-11","start":"09:00","end":"10:00","exam":true},
            {"id":"late","date":"2026-12-11","start":"23:00","end":"01:00","exam":{"scheduleId":"甲表"}},
            {"id":"blank","date":"2026-12-11","start":"09:00","end":"10:00","exam":{"scheduleId":" "}},
            {"id":"empty","date":"2026-12-11","start":"09:00","end":"10:00","exam":{}},
            {"id":"ok","date":"2026-12-11","start":"09:00","end":"10:00","exam":{"scheduleId":"甲表","seat":"A-09"},"repeat":{"unit":1}}
        ]""")
        assertEquals(listOf("old", "blank", "empty", "ok"), items.map { it.id })
        assertEquals(listOf(null, ExamInfo(), ExamInfo(), ExamInfo("A-09")), items.map { it.exam })
        assertEquals(23 * 60 to 24 * 60, items.first().minuteRange())
        assertEquals(null, items.last().repeat)
        val encoded = encodeAgendaItems(items)
        assertTrue("scheduleId" !in encoded)
        assertEquals(items, decodeAgendaItems(encoded))
    }

    @Test
    fun `考试不重复且不能跨午夜或起止相同`() {
        val agenda = AgendaRepository()
        agenda.upsert(examA.copy(repeat = AgendaRepeat(AgendaRepeat.DAILY, 1)))
        assertEquals(examA, agenda.getAll().single())
        assertTrue(!agenda.getAll().single().occursOn(LocalDate.parse("2026-12-19")))
        assertFailsWith<IllegalArgumentException> { agenda.upsert(examA.copy(endTime = "01:00")) }
        assertFailsWith<IllegalArgumentException> { agenda.upsert(examA.copy(endTime = examA.startTime)) }
        assertEquals(listOf(examA), decodeAgendaItems(agenda.rawJsonForBackup()))
    }

    @Test
    fun `切换课表时考试按同一日期展示并按各自开学日计入周次`() {
        repository.importAllPreferences(fullBackup("甲表"))
        repository.addSchedule("乙表")
        repository.setClassStartTime("甲表", "2026/12/07")
        repository.setClassStartTime("乙表", "2026/11/30")
        val agenda = AgendaRepository()
        agenda.replaceAll(sample + examA + examB)
        val date = LocalDate.parse(examA.date)
        assertEquals(listOf(examA), agenda.itemsOn(date))
        assertEquals(setOf(1, 2, 3), ScheduleWeekContent.weeksWithContent(repository))
        repository.setCurrentScheduleId("乙表")
        assertEquals(listOf(examA), agenda.itemsOn(date))
        assertEquals(setOf(2, 3, 4), ScheduleWeekContent.weeksWithContent(repository))
    }

    @Test
    fun `开新学期和课表改名删除均不改变考试及其日历事件`() {
        repository.importAllPreferences(fullBackup("甲表"))
        val agenda = AgendaRepository()
        val expected = sample + examA + examB
        agenda.replaceAll(expected)
        val deleted = mutableListOf<String>()
        val previous = AgendaCalendarBridge.deleteEvent
        AgendaCalendarBridge.deleteEvent = { deleted.add(it) }
        try {
            repository.createNewSemesterSchedule("新学期")
            repository.setCurrentScheduleId("新学期")
            assertEquals(listOf(examA), agenda.itemsOn(LocalDate.parse(examA.date)))
            repository.renameSchedule("甲表", "改名表")
            assertEquals(expected, agenda.getAll())
            repository.deleteSchedule("改名表")
            assertEquals(expected, agenda.getAll())
            assertEquals(expected, decodeAgendaItems(agenda.rawJsonForBackup()))
            assertTrue(deleted.isEmpty())
        } finally {
            AgendaCalendarBridge.deleteEvent = previous
        }
    }

    @Test
    fun `原课表已不存在时全量恢复仍保留旧考试及日历提醒`() = runTest {
        val legacy = fullBackup("新表").apply {
            this[AGENDA_ITEMS_KEY] = """[{
                "id":"exam-a","title":"高数","date":"2026-12-18","start":"15:00","end":"16:00",
                "reminder":30,"exam":{"scheduleId":"已删表","seat":"A-09"}
            }]"""
        }
        val backup = parseBackupPayload(encodeBackupJson(legacy)) as BackupPayload.Full
        val expected = listOf(AgendaItem(
            id = "exam-a", title = "高数", date = "2026-12-18", startTime = "15:00", endTime = "16:00",
            reminderMinutes = 30, exam = ExamInfo("A-09"), lastModified = 0L,
        ))
        val agenda = AgendaRepository()
        val written = mutableListOf<AgendaItem>()
        val previousClear = AgendaCalendarBridge.clearAllEvents
        val previousUpsert = AgendaCalendarBridge.upsertEvent
        var cleared = 0
        AgendaCalendarBridge.clearAllEvents = { cleared++; written.clear() }
        AgendaCalendarBridge.upsertEvent = { written.add(it) }
        try {
            restoreFullBackup(backup.data, repository)
            assertEquals(expected, agenda.getAll())
            assertEquals(1, cleared)
            assertEquals(expected, written)
            assertTrue("scheduleId" !in agenda.rawJsonForBackup())
        } finally {
            AgendaCalendarBridge.clearAllEvents = previousClear
            AgendaCalendarBridge.upsertEvent = previousUpsert
        }
    }

    @Test
    fun `日程编解码往返保留全部字段`() {
        val encoded = encodeAgendaItems(sample)
        assertEquals(sample, decodeAgendaItems(encoded))
    }

    @Test
    fun `全量导出带日程，日程条数可统计`() {
        AgendaRepository().replaceAll(sample)
        val backup = repository.exportAllPreferences()
        assertTrue(AGENDA_ITEMS_KEY in backup, "全量备份必须带 $AGENDA_ITEMS_KEY")
        assertEquals(sample.size, agendaItemsCountInBackup(backup))
    }

    @Test
    fun `全量恢复整份写回日程和考试`() = runTest {
        val expected = sample + examA + examB
        AgendaRepository().replaceAll(expected)
        val backup = fullBackup("备份表")
        AgendaRepository().replaceAll(emptyList())

        restoreFullBackup(backup, repository)

        assertEquals(expected, AgendaRepository().getAll(), "恢复后日程应与备份逐条一致")
        assertEquals(listOf("备份表"), repository.getScheduleNames())
    }

    @Test
    fun `不带日程的老备份不碰本机日程`() = runTest {
        AgendaRepository().replaceAll(sample)
        val legacy = fullBackup("旧表").apply { remove(AGENDA_ITEMS_KEY) }

        restoreFullBackup(legacy, repository)

        assertEquals(sample, AgendaRepository().getAll(), "老备份没有日程段，本机日程必须原样保留")
    }

    @Test
    fun `单课表导入不影响全局日程和已有考试也不引入其他考试`() {
        val agenda = AgendaRepository()
        agenda.replaceAll(sample + examA)
        val payload = parseBackupPayload(encodeBackupJson(mapOf(
            "schedule_name" to "乙表",
            "courses" to emptyList<Any>(),
            AGENDA_ITEMS_KEY to encodeAgendaItems(listOf(examB)),
        ))) as BackupPayload.Single
        repository.importSingleSchedule(payload.scheduleName, payload.courses)

        assertEquals(sample + examA, agenda.getAll())
    }

    @Test
    fun `日程容器损坏时整份备份被拒`() {
        val backup = fullBackup("坏日程表")
        backup[AGENDA_ITEMS_KEY] = "{}"

        assertFailsWith<IllegalArgumentException> {
            parseBackupPayload(encodeBackupJson(backup))
        }
    }

    @Test
    fun `恢复门禁接受带日程的全量备份`() {
        AgendaRepository().replaceAll(sample)
        val payload = parseBackupPayload(encodeBackupJson(fullBackup("备份表")))
        val full = payload as? BackupPayload.Full
        assertTrue(full != null, "实际：$payload")
        assertEquals(sample.size, agendaItemsCountInBackup(full.data))
    }

    @Test
    fun `itemsOn 按开始时间排序而不是锚点日期`() {
        AgendaRepository().replaceAll(
            listOf(
                AgendaItem(
                    id = "nightly",
                    title = "晚间复盘",
                    date = "2026-01-01",
                    startTime = "20:00",
                    endTime = "21:00",
                    repeat = AgendaRepeat(AgendaRepeat.DAILY, 1),
                ),
                AgendaItem(
                    id = "morning",
                    title = "体检",
                    date = "2026-12-11",
                    startTime = "08:00",
                    endTime = "09:00",
                ),
            )
        )

        val today = AgendaRepository().itemsOn(LocalDate.parse("2026-12-11"))
        assertEquals(listOf("morning", "nightly"), today.map { it.id }, "同一天应按时刻排，而不是按锚点日期")
    }

    @Test
    fun `库里日程损坏时导出的备份仍能过门禁`() {
        AppStorage.store("agenda_items").edit { putString("items", "{oops") }

        val backup = fullBackup("坏库表")

        // 导出的日程段必须是合法数组，否则整份备份会在恢复时被拒
        assertTrue(parseBackupPayload(encodeBackupJson(backup)) is BackupPayload.Full)
    }
}
