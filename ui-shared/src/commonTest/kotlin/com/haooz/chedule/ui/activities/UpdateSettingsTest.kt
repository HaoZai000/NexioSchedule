package com.haooz.chedule.ui.activities

import com.haooz.chedule.data.platform.NoopUpdateController
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UpdateSettingsTest {
    private val prefs = InMemoryKeyValueStore(
        mapOf("has_update" to true, "latest_tag" to "v2.2.0", "latest_url" to "release")
    )

    @Test
    fun startupReleaseIsActionableEvenBeforeAnApkUrlIsPublished() {
        val release = cachedUpdate(prefs, NoopUpdateController, "2.1.0-1229")
        assertEquals("v2.2.0", release?.tagName)
        assertEquals(UpdateActionStage.UpdateAvailable, updateActionStage(release, false, false, null))
        assertEquals(UpdateActionStage.Checking, updateActionStage(release, true, false, null))
        assertEquals(UpdateActionStage.Downloading, updateActionStage(release, false, true, null))
        assertEquals(UpdateActionStage.Install, updateActionStage(release, false, false, "app.apk"))
    }

    @Test
    fun staleAndIncompleteCachesLeaveTheCheckButtonAvailable() {
        assertNull(cachedUpdate(prefs, NoopUpdateController, "2.2.0-1230"))
        assertNull(cachedUpdate(prefs, NoopUpdateController, "2.3.0"))
        prefs.edit { putBoolean("has_update", false) }
        assertNull(cachedUpdate(prefs, NoopUpdateController, "2.1.0"))
        prefs.edit {
            putBoolean("has_update", true)
            remove("latest_tag")
        }
        val missing = cachedUpdate(prefs, NoopUpdateController, "2.1.0")
        assertEquals(UpdateActionStage.Check, updateActionStage(missing, false, false, null))
    }
}
