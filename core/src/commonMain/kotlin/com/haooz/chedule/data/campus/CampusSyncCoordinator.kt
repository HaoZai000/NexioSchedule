package com.haooz.chedule.data.campus

import com.haooz.chedule.data.repo.CourseRepository
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 前台与自动同步共用一道提交门。等待确认、请求和解析期间不占用数据库事务。 */
object CampusSyncCoordinator {
    private val gate = Mutex()

    fun needsOverwriteConfirmation(first: Boolean, count: Int) = first && count > 0

    suspend fun sync(
        pack: CampusPack,
        credentials: Map<String, String>,
        target: String,
        changedMessage: String,
        confirm: suspend (Int) -> Boolean,
        runtime: CampusPackRuntime = CampusPackRuntime(),
        saveTimes: (List<CampusTimeSlot>) -> Unit,
    ): CampusTimetableSyncResult? = gate.withLock {
        val repo = CourseRepository.getInstance()
        val source = CampusPackStore.sourceKey(pack.id)
        fun validSource(): Boolean {
            val packs = CampusPackRepository.shared
            return !packs.isDebugPack(pack.id) && packs.selectedPackId() == pack.id &&
                packs.installedPack(pack.id)?.version == pack.version &&
                source == CampusPackStore.sourceKey(pack.id) &&
                CampusUpdateStore.load().targetScheduleId == target && target in repo.getScheduleNames()
        }
        // 请求可能续期会话。开始时核对凭据，提交时核对稳定的账号来源。
        check(validSource() && CampusPackStore.get(pack.id) == credentials) { changedMessage }
        val old = repo.syncSnapshot(target)
        val first = !CampusUpdateStore.hasSynced(target)
        if (needsOverwriteConfirmation(first, old.size) && !confirm(old.size)) return@withLock null
        val (next, result) = runtime.syncTimetable(
            pack, credentials, if (first) emptyList() else old, target,
        )
        val start = CourseRepository.normalizeClassStartDate(result.startDate)
        check(result.startDate.isNullOrBlank() || start != null) { changedMessage }
        currentCoroutineContext().ensureActive()
        check(validSource()) { changedMessage }
        repo.commitSync(target, old, next, result.totalWeeks, start, changedMessage) {
            if (result.timeSlots.isNotEmpty()) saveTimes(result.timeSlots)
            CampusUpdateStore.markUpdated(CampusUpdateStore.diff(old, next), target, source = source)
        }
        result
    }
}
