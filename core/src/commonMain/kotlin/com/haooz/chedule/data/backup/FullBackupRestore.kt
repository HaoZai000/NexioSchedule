package com.haooz.chedule.data.backup

import com.haooz.chedule.data.platform.AgendaCalendarBridge
import com.haooz.chedule.data.platform.displayText
import com.haooz.chedule.data.repo.AgendaRepository
import com.haooz.chedule.data.repo.CourseRepository

/**
 * 全量恢复的唯一入口：本机文件、WebDAV 云端、WebDAV 页的「立即恢复」都走这里。
 *
 * 日程只在全量备份里出现。恢复前先过日历授权闸 —— 用户拒绝就整体中止，
 * 不留下「课表回来了、日程提醒却没回来」的半截状态；授权通过后先清掉本应用写过的
 * 日程事件，再按备份逐条重写，重复恢复不会堆叠出重复提醒。
 *
 * 旧备份没有 `agenda_items` 键：那是不带日程的年代，恢复时**保持本机日程不动**，
 * 也不要求日历权限；既有课表恢复语义不受影响。
 */
suspend fun restoreFullBackup(data: Map<String, Any>, repository: CourseRepository) {
    // 读侧边界归一化：本机文件路径已在 parseBackupPayload 归一过，WebDAV 直传 Map 在这里兜住（幂等）
    val normalized = normalizeBackupData(data)
    val agendaText = normalized[AGENDA_ITEMS_KEY] as? String
    // 结构校验放在任何写入之前：坏备份不能动本地数据，也不能先弹权限框再报错
    validateFullScheduleBackupStructure(normalized)
    // 只要备份带日程段就要权限：即便这段是空的，也意味着本机日程与本应用写进日历的事件都要清掉
    if (agendaText != null && !AgendaCalendarBridge.ensureWritePermission()) {
        throw IllegalStateException(
            displayText(
                "需要日历权限才能恢复日程，已取消恢复",
                "Calendar access is required to restore events; restore cancelled",
                "需要日曆權限才能恢復日程，已取消恢復",
                "需要日曆權限才能恢復日程，已取消恢復",
                "予定の復元にはカレンダーへのアクセス権限が必要です。復元を中止しました",
            )
        )
    }

    val agendaItems = agendaText?.let(::decodeAgendaItems)
    repository.importAllPreferences(normalized)
    if (agendaItems != null) {
        val agenda = AgendaRepository()
        agenda.replaceAll(agendaItems)
        // 先清本应用的旧事件，已删日程的提醒才不会留在日历里
        AgendaCalendarBridge.clearAllEvents()
        // 逐条写入：upsert 按 `CUSTOM_APP_URI` 认领同 id 事件，重复恢复不会产生重复条目
        agenda.getAll().forEach { AgendaCalendarBridge.upsertEvent(it) }
    }
}
