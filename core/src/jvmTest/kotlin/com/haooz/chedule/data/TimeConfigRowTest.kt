package com.haooz.chedule.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.haooz.chedule.data.backup.encodeStringList
import com.haooz.chedule.data.backup.encodeTimeConfig
import com.haooz.chedule.data.backup.parseTimeConfigSnapshotOrNull
import com.haooz.chedule.data.db.NexioDatabase
import com.haooz.chedule.data.model.TimeConfig
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.CourseStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import com.haooz.chedule.data.storage.SqliteCourseRowStore
import com.haooz.chedule.data.storage.StoredTimeConfig
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * 作息配置：`time_config` 表是真相，prefs 的 `time_config_{id}` 与 `time_config_ids` 是镜像。
 * 重点是老 payload 的一次性同步、删除时必须连表行一起删。
 */
class TimeConfigRowTest {

    private lateinit var repository: com.haooz.chedule.data.repo.CourseRepository
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var store: SqliteCourseRowStore

    @BeforeTest
    fun setUp() {
        AppStorage.init { InMemoryKeyValueStore() }
        repository = com.haooz.chedule.data.repo.CourseRepository.getInstance()
        driver = openInMemoryDriver()
        NexioDatabase.Schema.create(driver)
        store = SqliteCourseRowStore(NexioDatabase(driver))
        CourseStorage.install { store }
        repository.invalidateAllCaches()
    }

    @AfterTest
    fun tearDown() {
        CourseStorage.install { null }
        repository.invalidateAllCaches()
        driver.close()
    }

    @Test
    fun `新增配置同时落表与镜像`() {
        val name = schedule("作息")
        val id = repository.addTimeConfig(config(name, morning = 6))

        val row = assertNotNull(
            store.timeConfigs().firstOrNull { it.id == id },
            "作息必须落进 time_config 表",
        )
        assertEquals(6, configOf(row.payload).morningSections)
        assertEquals(6, repository.getTimeConfig(id).morningSections)
        // 镜像不能省：备份是全量遍历 prefs 的
        assertEquals(6, mirrorOf(id).morningSections)
    }

    @Test
    fun `表是真相，镜像被改也不影响读取`() {
        val name = schedule("真相")
        val id = repository.addTimeConfig(config(name, morning = 6))

        // 直接改表，镜像不动；读路径若回头信镜像就会拿到 6
        store.upsertTimeConfig(
            StoredTimeConfig(
                id,
                name,
                encodeTimeConfig(config(name, morning = 5))
            )
        )
        repository.invalidateAllCaches()

        assertEquals(5, repository.getTimeConfig(id).morningSections)
    }

    @Test
    fun `改作息会同时更新表与镜像`() {
        val name = schedule("改写")
        val id = repository.addTimeConfig(config(name, morning = 4))
        repository.saveTimeConfig(repository.getTimeConfig(id).copy(morningSections = 5))

        assertEquals(5, store.timeConfigs().first { it.id == id }.let { configOf(it.payload).morningSections })
        assertEquals(5, mirrorOf(id).morningSections)
        // 清缓存后从表重建，仍然一致
        repository.invalidateAllCaches()
        assertEquals(5, repository.getTimeConfig(id).morningSections)
    }

    @Test
    fun `恢复备份时把 prefs 里的作息搬进表`() {
        val name = schedule("老作息")
        // 表里先放一份过期快照（建锚点那一刻写进去的）
        store.upsertTimeConfig(
            StoredTimeConfig(
                SEED_ID,
                name,
                encodeTimeConfig(config(name, morning = 1))
            )
        )
        // prefs 里是用户后来改过的值。importAllPreferences 恢复完会当场重建表
        writeOnlyPrefs(name, morning = 6)

        repository.invalidateAllCaches()

        assertEquals(6, repository.getTimeConfig(SEED_ID).morningSections, "迁移要用 prefs 的值覆盖表的旧快照")
        assertEquals(
            6,
            store.timeConfigs().first { it.id == SEED_ID }.let { configOf(it.payload).morningSections },
        )
    }

    @Test
    fun `清理孤儿配置时连表行一起删`() {
        val name = schedule("孤儿")
        freshState(name)
        val bound = repository.addTimeConfig(config(name, morning = 4))
        repository.setScheduleTimeConfigId(name, bound)
        val orphan = repository.addTimeConfig(config("$name-未绑定", morning = 3))

        repository.pruneOrphanTimeConfigsIfNeeded()

        assertNull(
            store.timeConfigs().firstOrNull { it.id == orphan },
            "只删 prefs 键不删表行，配置会在下次读取时复活",
        )
        assertNotNull(store.timeConfigs().firstOrNull { it.id == bound }, "在用配置不能删")
    }

    @Test
    fun `hydrate 直读表`() {
        store.upsertTimeConfig(
            StoredTimeConfig(
                SEED_ID,
                "x",
                encodeTimeConfig(config("x", morning = 5))
            )
        )

        repository.invalidateAllCaches()

        assertEquals(5, repository.getTimeConfig(SEED_ID).morningSections)
    }

    // ── 工具 ──────────────────────────────────────────────────────────────────

    private fun schedule(prefix: String) = "$prefix-${System.nanoTime()}"

    private fun freshState(name: String) {
        val cleaned = repository.exportAllPreferences()
            // 作息也从零开始：留着上一轮的 time_config_* 会被恢复进表
            .filterKeys { !it.startsWith("schedule_") && !it.startsWith("time_config_") }
            .toMutableMap()
        cleaned["schedule_names"] = encodeStringList(listOf(name))
        cleaned["schedule_folders"] = "[]"
        cleaned["current_schedule_id"] = name
        cleaned["schedule_${name}_courses"] = "[]"
        repository.importAllPreferences(cleaned)
    }

    private fun config(name: String, morning: Int) = TimeConfig(
        id = 0L,
        name = name,
        morningSections = morning,
        afternoonSections = 4,
        eveningSections = 4,
    )

    private fun configOf(payload: String): TimeConfig =
        TimeConfig.sanitize(0L, assertNotNull(parseTimeConfigSnapshotOrNull(payload)))

    private fun mirrorOf(id: Long): TimeConfig =
        configOf(assertNotNull(repository.exportAllPreferences()["time_config_$id"] as? String))

    /** 只写 prefs 镜像（含 ids），不碰表。用来模拟旧版本留下的数据。 */
    private fun writeOnlyPrefs(name: String, morning: Int) {
        // 过滤掉所有旧课表的键，否则结构校验会报「course data belongs to an unknown schedule」
        val backup = repository.exportAllPreferences()
            .filterKeys { !it.startsWith("schedule_") && !it.startsWith("time_config_") }
            .toMutableMap()
        backup["schedule_names"] = encodeStringList(listOf(name))
        backup["schedule_folders"] = "[]"
        backup["current_schedule_id"] = name
        backup["schedule_${name}_courses"] = "[]"
        backup["current_time_config_id"] = SEED_ID
        backup["time_config_ids"] = SEED_ID.toString()
        backup["time_config_$SEED_ID"] = encodeTimeConfig(config(name, morning))
        repository.importAllPreferences(backup)
    }

    private companion object {
        const val SEED_ID = 7L
    }
}
