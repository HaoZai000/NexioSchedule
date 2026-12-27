package com.haooz.chedule.data.campus

import com.haooz.chedule.data.InMemoryAppFile
import com.haooz.chedule.data.db.NexioDatabase
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.openInMemoryDriver
import com.haooz.chedule.data.platform.AppFiles
import com.haooz.chedule.data.platform.HttpResult
import com.haooz.chedule.data.platform.HttpService
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.CourseStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import com.haooz.chedule.data.storage.SqliteCourseRowStore
import kotlin.test.*
import kotlinx.coroutines.test.runTest

class CampusSyncCoordinatorTest {
    @Test
    fun cancelThenOverwriteThenMergeAndRejectStaleResult() = runTest {
        val driver = openInMemoryDriver()
        NexioDatabase.Schema.create(driver)
        val rows = SqliteCourseRowStore(NexioDatabase(driver))
        CourseStorage.install { rows }
        AppStorage.init { InMemoryKeyValueStore() }
        AppFiles.init(InMemoryAppFile.root())
        val repository = CourseRepository.getInstance()
        repository.invalidateAllCaches()
        try {
            val json = """
                {"protocol_version":2,"id":"test","version":"1.0.0","capabilities":[{
                "id":"timetable","kind":"timetable","once":true,"term":"'term'","maxSections":"12",
                "request":{"url":"'https://example.test/list'"},"check":"body['ok']","rows":"body['items']",
                "row":{"name":"row","code":"''","sections":"[1,2]","day":"1","weeks":"[1,2]"}}]}
            """.trimIndent()
            val pack = CampusPackParser.parsePack(json)
            CampusPackRepository.packFile("test").writeBytes(json.encodeToByteArray())
            AppStorage.store("campus_packs").edit { putStringSet("installed", setOf("test")) }
            CampusPackRepository.shared.selectPack("test")
            val target = repository.getCurrentScheduleId()
            CampusUpdateStore.setTargetSchedule(target)
            val manual = Course(
                id = "manual", name = "Manual", classroom = "Room", teacher = "Teacher",
                dayOfWeek = 2, startSection = 1, endSection = 2, startWeek = 1, endWeek = 2,
                weekType = Course.WEEK_TYPE_ALL, colorRes = 0xFF3355FF, selectedWeeks = listOf(1, 2),
            )
            repository.saveCourses(listOf(manual))
            var requests = 0
            var ok = false
            var edit = false
            var onRequest = {}
            val http = object : HttpService {
                override suspend fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult {
                    requests++
                    onRequest()
                    if (edit) repository.saveCourses(listOf(manual.copy(name = "Edited")))
                    return HttpResult(200, """{"ok":$ok,"items":["Incoming"]}""".encodeToByteArray(), finalUrl = url)
                }
                override suspend fun request(method: String, url: String, body: String?, contentType: String?, headers: Map<String, String>) =
                    get(url, headers, -1)
                override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>) =
                    error("unexpected POST")
            }
            var prompts = 0
            suspend fun sync(yes: Boolean) = CampusSyncCoordinator.sync(
                pack, CampusPackStore.get(pack.id), target, "changed",
                confirm = { count -> assertEquals(repository.syncSnapshot(target).size, count); prompts++; yes },
                runtime = CampusPackRuntime(http), saveTimes = {},
            )
            assertNull(sync(false))
            assertEquals(0, requests)
            assertFalse(CampusUpdateStore.hasSynced(target))
            assertFailsWith<IllegalStateException> { sync(true) }
            assertEquals("Manual", rows.load(target).single().name)
            assertFalse(CampusUpdateStore.hasSynced(target))
            ok = true
            assertEquals(1, sync(true)?.courseCount)
            assertEquals("Incoming", rows.load(target).single().name)
            assertTrue(CampusUpdateStore.hasSynced(target))
            repository.saveCourses(rows.load(target) + manual)
            sync(false)
            assertEquals(3, prompts)
            assertEquals(setOf("Manual", "Incoming"), rows.load(target).map { it.name }.toSet())
            val before = mapOf("cookie" to "dummy=before")
            CampusPackStore.save(pack.id, before)
            onRequest = { CampusPackStore.renew(pack.id, before, "dummy=after") }
            assertNotNull(sync(true))
            assertEquals("dummy=after", CampusPackStore.get(pack.id)["cookie"])
            onRequest = { CampusPackStore.save(pack.id, mapOf("cookie" to "dummy=other")) }
            assertFailsWith<IllegalStateException> { sync(true) }
            onRequest = {}
            edit = true
            assertFailsWith<IllegalStateException> { sync(true) }
            assertEquals("Edited", rows.load(target).single().name)
        } finally {
            CourseStorage.install { null }
            repository.invalidateAllCaches()
            driver.close()
        }
    }
}
