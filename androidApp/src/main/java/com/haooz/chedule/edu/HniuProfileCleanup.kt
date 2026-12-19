package com.haooz.chedule.edu

import java.io.File
import java.util.UUID

/** Only the private, single-process grade activity owns this no-backup directory. */
internal class HniuProfileCleanup(private val directory: File, private val erase: (String) -> Boolean) {
    companion object {
        private val active = mutableSetOf<String>()
        private val owned = Regex("hniu-grade-[a-f0-9]{8}-[a-f0-9]{4}-4[a-f0-9]{3}-[89ab][a-f0-9]{3}-[a-f0-9]{12}")
    }

    // UI thread only. Persist ownership before allowing WebView to create the profile.
    fun acquire(): String {
        check(directory.isDirectory || directory.mkdirs())
        retry()
        val name = "hniu-grade-" + UUID.randomUUID()
        check(File(directory, name).createNewFile())
        active.add(name)
        return name
    }

    fun release(name: String) {
        if (active.remove(name)) clean(File(directory, name))
    }

    fun retry() {
        directory.listFiles()?.forEach(::clean)
    }

    private fun clean(marker: File) {
        val name = marker.name
        if (!owned.matches(name) || name in active || !marker.isFile || marker.length() != 0L) return
        // A failed deletion (including a loaded profile) remains pending across restarts.
        if (runCatching { erase(name) }.getOrDefault(false)) marker.delete()
    }
}
