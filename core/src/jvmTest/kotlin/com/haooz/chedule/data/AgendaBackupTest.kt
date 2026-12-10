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
import com.haooz.chedule.data.repo.AgendaRepository
import com.haooz.chedule.data.repo.CourseRepository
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
    fun `全量恢复整份写回日程`() = runTest {
        AgendaRepository().replaceAll(sample)
        val backup = fullBackup("备份表")
        AgendaRepository().replaceAll(emptyList())

        restoreFullBackup(backup, repository)

        assertEquals(sample, AgendaRepository().getAll(), "恢复后日程应与备份逐条一致")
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
    fun `单课表导入不影响全局日程`() = runTest {
        AgendaRepository().replaceAll(sample)

        repository.importSingleSchedule(scheduleName = "新课表", coursesData = emptyList())

        assertEquals(sample, AgendaRepository().getAll(), "单课表导入不能动日程")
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
        assertEquals(sample.size, agendaItemsCountInBackup(full!!.data))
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
