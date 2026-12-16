package com.haooz.chedule.edu

import java.io.File
import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class HniuProfileCleanupTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun retryFailureAndExceptionWithoutTouchingActiveOrUnownedProfiles() {
        val dir = temp.newFolder()
        val attempts = mutableListOf<String>()
        val manager = HniuProfileCleanup(dir) { attempts.add(it); false }
        val first = manager.acquire()
        val second = manager.acquire()
        File(dir, "Default").createNewFile()
        File(dir, "hniu-grade-not-ours").createNewFile()
        assertTrue(attempts.isEmpty())
        manager.release(first)
        assertEquals(listOf(first), attempts)
        assertEquals(0L, Files.size(File(dir, first).toPath()))
        HniuProfileCleanup(dir) { attempts.add(it); error("busy") }.retry()
        assertTrue(File(dir, first).exists())
        val retry = HniuProfileCleanup(dir) { attempts.add(it); true }
        retry.retry()
        assertEquals(listOf(first, first, first), attempts)
        assertFalse(File(dir, first).exists())
        assertTrue(File(dir, second).exists())
        manager.release(second)
        retry.retry()
        assertEquals(setOf("Default", "hniu-grade-not-ours"), dir.list()!!.toSet())
    }

    @Test fun noProfileWithoutMarker() {
        val manager = HniuProfileCleanup(temp.newFile()) { error("unexpected delete") }
        assertTrue(runCatching { manager.acquire() }.isFailure)
    }
}
