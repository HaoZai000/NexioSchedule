package com.haooz.chedule.data.platform

import kotlin.concurrent.Volatile

/**
 * 课程/课表变更后的平台副作用：重排提醒、同步手表、刷新小组件。
 * 接口只描述「发生了什么」不暴露实现机制，便于 iOS 等非 Android 平台实现。
 * 未注入时静默丢弃。
 */
interface ScheduleChangeSink {
    /** 课程或课表数据已变更，需要重新调度提醒。 */
    fun rescheduleReminders()

    /** 通知手表同步。`reason` 仅用于日志归因（如 `"course-mutate"`）。 */
    fun syncWearable(reason: String)

    /** 刷新已添加到桌面的小组件。 */
    fun refreshWidgets()
}

/**
 * 全局副作用出口。
 *
 * 用**全局注入**而不是构造器参数：调用方普遍用 AndroidX 的 `viewModel()` 拿实例
 *（默认工厂只认无参构造），构造器注入要为每个调用点写自定义 Factory。
 */
object ScheduleEffects {
    // 必须用 kotlin.concurrent.Volatile：不限定的 @Volatile 在 Kotlin/Native 上 Unresolved
    @Volatile
    private var sink: ScheduleChangeSink? = null

    fun init(sink: ScheduleChangeSink) {
        this.sink = sink
    }

    fun rescheduleReminders() {
        sink?.rescheduleReminders()
    }

    fun syncWearable(reason: String) {
        sink?.syncWearable(reason)
    }

    fun refreshWidgets() {
        sink?.refreshWidgets()
    }
}
