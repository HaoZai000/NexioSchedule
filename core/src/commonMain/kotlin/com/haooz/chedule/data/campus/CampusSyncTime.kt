package com.haooz.chedule.data.campus

import com.haooz.chedule.data.storage.AppStorage
import kotlin.time.Clock

/** 校园功能包各能力的最近同步时间；用于「24 小时内不重复自动刷新」判断。 */
object CampusSyncTime {
    const val GRADES = "grades_all_terms"
    const val EXAMS = "exams"
    const val CREDITS = "credits"
    const val MAX_AGE_MS = 24L * 60 * 60 * 1000

    private const val PREFS_NAME = "campus_sync"

    private val prefs get() = AppStorage.store(PREFS_NAME)

    fun lastSyncedAt(key: String): Long = prefs.getLong(key, 0L)

    fun markSynced(key: String, at: Long = Clock.System.now().toEpochMilliseconds()) {
        prefs.edit { putLong(key, at) }
    }

    fun isStale(
        key: String,
        now: Long = Clock.System.now().toEpochMilliseconds(),
        maxAgeMs: Long = MAX_AGE_MS,
    ): Boolean {
        val last = lastSyncedAt(key)
        return last <= 0L || now - last >= maxAgeMs
    }

    fun clear(key: String) {
        prefs.edit { remove(key) }
    }
}
