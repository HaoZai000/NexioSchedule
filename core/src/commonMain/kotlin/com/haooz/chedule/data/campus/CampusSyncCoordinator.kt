package com.haooz.chedule.data.campus

import com.haooz.chedule.data.platform.ScheduleEffects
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
        account: CampusAccount,
        target: String,
        changedMessage: String,
        confirm: suspend (Int) -> Boolean,
        manual: Boolean = false,
        runtime: CampusPackRuntime = account.runtime(),
        saveTimes: (String, List<CampusTimeSlot>) -> Unit,
    ): CampusTimetableSyncResult? = gate.withLock {
        val repo = CourseRepository.getInstance()
        val pack = account.pack
        val source = account.source
        val packs = CampusPackRepository.shared
        fun validSource(): Boolean {
            val validAccount = if (account.temporary) {
                manual && packs.activeDebug === account
            } else {
                packs.activeDebug == null && !packs.isDebugPack(pack.id) &&
                    packs.selectedPackId() == pack.id && packs.installedPack(pack.id)?.version == pack.version &&
                    source == CampusPackStore.sourceKey(pack.id)
            }
            return validAccount && CampusUpdateStore.load().targetScheduleId == target && target in repo.getScheduleNames()
        }
        // 请求可能续期会话。开始时核对凭据，提交时核对稳定的账号来源。
        check(validSource() && (account.temporary || CampusPackStore.get(pack.id) == account.credentials)) { changedMessage }
        val old = repo.syncSnapshot(target)
        val first = !CampusUpdateStore.hasSynced(target) &&
            !(account.temporary && old.any { CampusCourseMerger.owns(it.id, account.importId) })
        if (needsOverwriteConfirmation(first, old.size) && !confirm(old.size)) return@withLock null
        check(validSource()) { changedMessage }
        val (incoming, result) = runtime.fetchTimetable(pack, account.credentials, account.importId)
        val start = CourseRepository.normalizeClassStartDate(result.startDate)
        check(result.startDate.isNullOrBlank() || start != null) { changedMessage }
        currentCoroutineContext().ensureActive()
        check(validSource()) { changedMessage }
        val change = if (!manual && CampusUpdateStore.isBoundTo(source, target)) {
            campusSemesterChange(
                CampusUpdateStore.boundTerm(),
                CampusUpdateStore.boundStart().ifBlank { repo.storedClassStart(target) },
                result, old.filter { CampusCourseMerger.owns(it.id, account.importId) }, incoming,
            )
        } else CampusSemesterChange.SAME
        // 教务接口偶尔回退到上一学期，不能用旧数据反向覆盖或反复建表。
        if (change == CampusSemesterChange.OLDER) return@withLock null
        val newSchedule = if (change == CampusSemesterChange.NEXT) {
            newSemesterName(result, repo.getScheduleNames())
        } else null
        val destination = newSchedule ?: target
        val previous = if (newSchedule == null) old else emptyList()
        val next = CampusCourseMerger.merge(account.importId, if (first) emptyList() else previous, incoming, destination)
        repo.commitSync(target, old, next, result.totalWeeks, start, changedMessage, destination) {
            if (result.timeSlots.isNotEmpty()) saveTimes(destination, result.timeSlots)
            check(CampusUpdateStore.load().targetScheduleId == target) { changedMessage }
            CampusUpdateStore.markUpdated(account, CampusUpdateStore.diff(previous, next), destination, result.term, start)
        }
        if (newSchedule != null) ScheduleEffects.rescheduleReminders()
        result.copy(newScheduleId = newSchedule)
    }
}
