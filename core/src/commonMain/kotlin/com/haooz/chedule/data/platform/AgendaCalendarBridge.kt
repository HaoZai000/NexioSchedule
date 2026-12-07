package com.haooz.chedule.data.platform

import com.haooz.chedule.data.model.AgendaItem
import kotlin.concurrent.Volatile

/**
 * 日程 ↔ 系统日历的桥。
 *
 * 日程的提醒不归本应用调度：它作为一条 `Reminders` 挂在系统日历事件上，由日历应用负责响。
 * 因此「写日历」是日程保存的一部分，不是可选导出 —— 没有日历权限就没有提醒，
 * 界面据此在保存前拦一道（见 `AddCourseDialog` 的保存分支）。
 *
 * Android 在 `NexioApplication`（读写）与 `MainActivity`（权限请求，需要 Activity）里装配；
 * 其它平台保持默认的「不支持」，日程照常存在本地，只是不出提醒卡片。
 */
object AgendaCalendarBridge {

    /** 当前平台是否接入系统日历。false 时界面不显示提醒项，保存也不校验权限。 */
    @Volatile
    var supported: Boolean = false

    /** 是否已拿到日历读写权限。 */
    @Volatile
    var hasPermission: () -> Boolean = { false }

    /** 申请权限，结果回调可能不在主线程，调用方自行切回。 */
    @Volatile
    var requestPermission: ((Boolean) -> Unit) -> Unit = { onResult -> onResult(false) }

    /** 覆盖写入：同一日程 id 的旧事件先删后插，失败静默（权限在保存前已校验过）。 */
    @Volatile
    var upsertEvent: (AgendaItem) -> Unit = {}

    /** 删除该日程对应的日历事件。 */
    @Volatile
    var deleteEvent: (String) -> Unit = {}
}
