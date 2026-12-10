package com.haooz.chedule.data.platform

import com.haooz.chedule.data.model.AgendaItem
import kotlin.concurrent.Volatile
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 日程 ↔ 系统日历的桥。
 *
 * 日程的提醒不归本应用调度：它作为一条 `Reminders` 挂在系统日历事件上，由日历应用负责响。
 * 因此「写日历」是日程保存的一部分，不是可选导出 —— 没有日历权限就没有提醒，
 * 界面据此在保存前拦一道（见 `AddCourseDialog` 的保存分支），
 * 全量恢复同样先过 [ensureWritePermission] 再逐条重写事件。
 *
 * Android 在 `NexioApplication`（读写）与 `MainActivity`（权限请求，需要 Activity）里装配；
 * 其它平台保持默认的「不支持」，日程照常存在本地，只是不出提醒卡片。
 */
object AgendaCalendarBridge {

    /** 申请权限后等用户操作的时长；超时按拒绝处理，避免恢复协程无限挂住。 */
    private const val PERMISSION_TIMEOUT_MS = 30_000L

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

    /** 清掉本应用写过的全部日程事件：恢复前先清，再按备份逐条重写。 */
    @Volatile
    var clearAllEvents: () -> Unit = {}

    /**
     * 恢复日程前的授权闸。
     *
     * 平台没接系统日历时直接放行（日程只落本地，没有提醒可写）；接了日历但没授权时
     * 在主线程拉起系统权限框并等待结果 —— 用户拒绝或超时都返回 false，调用方据此中止恢复，
     * 不让「课表回来了、日程提醒却没回来」这种半截状态落地。
     */
    suspend fun ensureWritePermission(): Boolean {
        if (!supported) return true
        if (hasPermission()) return true
        // 权限框必须从主线程拉起；回调同样回到主线程后再续协程
        return withContext(Dispatchers.Main) {
            withTimeoutOrNull(PERMISSION_TIMEOUT_MS) {
                suspendCancellableCoroutine { continuation ->
                    requestPermission { granted ->
                        if (continuation.isActive) continuation.resume(granted)
                    }
                }
            } ?: false
        }
    }
}
