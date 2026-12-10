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
    val agendaText = data[AGENDA_ITEMS_KEY] as? String
    val agendaItems = agendaText?.let(::decodeAgendaItems).orEmpty()

    // 结构校验放在任何写入之前：坏备份不能动本地数据，也不能先弹权限框再报错
    validateFullScheduleBackupStructure(data)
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

    repository.importAllPreferences(data)
    if (agendaText != null) {
        // 日程是全局数据：整份替换，不跟当前课表走
        AgendaRepository().replaceAll(agendaItems)
        // 先清本应用的旧事件，已删日程的提醒才不会留在日历里
        AgendaCalendarBridge.clearAllEvents()
        // 逐条写入：upsert 按 `CUSTOM_APP_URI` 认领同 id 事件，重复恢复不会产生重复条目
        agendaItems.forEach { AgendaCalendarBridge.upsertEvent(it) }
    }
}
