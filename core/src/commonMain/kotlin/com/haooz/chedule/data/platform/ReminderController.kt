package com.haooz.chedule.data.platform

/**
 * 课程提醒的平台能力抽象。
 *
 * companion 中的 KEY_/IN_CLASS_TIMING_/MODE_ 常量须与 Android 侧实现同值。
 */
interface ReminderController {

    /** 启动或刷新提醒服务；内部按当前开关对账，多余的提醒会被清掉。 */
    fun startReminderService()

    /** 停止提醒服务并清除已排期的提醒与通知。 */
    fun stopReminderService()

    /** 课中提醒总开关（超级岛 / 原生实况共用）。 */
    fun isInClassEnabled(): Boolean

    /** 提醒时机：0=全程，1=距下课。 */
    fun getInClassTimingMode(): Int

    /** 距下课提醒的分钟数，范围 0..60。 */
    fun getInClassLeadMinutes(): Int

    /** 能否发布 API 36+ 的实况通知。 */
    fun canPostPromotedNotifications(): Boolean

    /** 是否已授予 POST_NOTIFICATIONS 权限。 */
    fun hasNotificationPermission(): Boolean

    /** 是否已授予免打扰访问权限。 */
    fun isDndPermissionGranted(): Boolean

    /** 该平台能否改写系统勿扰状态。 */
    fun supportsDnd(): Boolean = false

    /**
     * 是否有「去系统设置页授权」的权限清单：通知 / 精确闹钟 / 电池优化 / 勿扰 / 自启动。
     *
     * 只有 Android 有这些系统开关。iOS / 桌面 / 鸿蒙没有可授予项，若仍渲染这张卡，
     * 就等于永久挂着一行排不掉的「N 项待处理」，点进去也没有任何系统页可跳。
     */
    val supportsPermissionChecklist: Boolean get() = false

    /** 设备是否支持超级岛（非 HyperOS 返回 false）。 */
    fun isIslandSupported(): Boolean

    /** 平台是否有实时活动容器（iOS 26+），与超级岛探测独立。 */
    fun supportsLiveActivity(): Boolean = false

    /** Shizuku 服务是否在运行。 */
    fun isShizukuRunning(): Boolean

    /** Shizuku 是否已授权本应用。 */
    fun isShizukuAuthorized(): Boolean

    /** 请求 Shizuku 授权，true 表示已授权。 */
    fun requestShizukuPermission(onResult: (Boolean) -> Unit)

    /** 静音档是否需要 Shizuku 才能写入。 */
    fun silentModeNeedsShizuku(): Boolean = false

    /** 是否允许设置精确闹钟。 */
    fun canScheduleExactAlarms(): Boolean

    /** 本应用是否已加入电池优化白名单。 */
    fun isIgnoringBatteryOptimizations(): Boolean

    /** 当前系统是否有「实况通知」设置入口（Android = SDK 36+）。 */
    val supportsPromotedNotifications: Boolean

    /** 申请通知权限，回调是否授予。 */
    fun requestNotificationPermission(onResult: (granted: Boolean) -> Unit)

    /** 打开免打扰访问权限设置页。 */
    fun openNotificationAccessSettings(onResult: () -> Unit)

    /** 打开实况通知设置页。 */
    fun openPromotedNotificationSettings(onResult: () -> Unit)

    /** 打开精确闹钟授权页。 */
    fun openExactAlarmSettings(onResult: () -> Unit)

    /** 打开电池优化授权页。 */
    fun openBatteryOptimizationSettings(onResult: () -> Unit)

    /** 打开应用详情设置页。 */
    fun openAppDetailsSettings(onResult: () -> Unit)

    companion object {
        const val KEY_IN_CLASS = "in_class_reminder_enabled"
        const val KEY_IN_CLASS_TIMING_MODE = "in_class_timing_mode"
        const val KEY_IN_CLASS_LEAD_MINUTES = "in_class_lead_minutes"

        const val IN_CLASS_TIMING_FULL = 0
        const val IN_CLASS_TIMING_BEFORE_END = 1

        const val MODE_DND = 0
        const val MODE_SILENT = 1
        const val MODE_PRIORITY = 2
    }
}

/** 桌面 / iOS 的空实现：探测恒为 false，动作类方法不生效，权限回调按拒绝处理。 */
object NoopReminderController : ReminderController {
    override fun startReminderService() = Unit
    override fun stopReminderService() = Unit
    override fun isInClassEnabled(): Boolean = false
    override fun getInClassTimingMode(): Int = ReminderController.IN_CLASS_TIMING_FULL
    override fun getInClassLeadMinutes(): Int = 10
    override fun canPostPromotedNotifications(): Boolean = false
    override fun hasNotificationPermission(): Boolean = false
    override fun isDndPermissionGranted(): Boolean = false
    override fun isIslandSupported(): Boolean = false
    override fun isShizukuRunning(): Boolean = false
    override fun isShizukuAuthorized(): Boolean = false
    override fun requestShizukuPermission(onResult: (Boolean) -> Unit) = onResult(false)
    override fun canScheduleExactAlarms(): Boolean = false
    override fun isIgnoringBatteryOptimizations(): Boolean = false
    override val supportsPromotedNotifications: Boolean get() = false
    override fun requestNotificationPermission(onResult: (granted: Boolean) -> Unit) = onResult(false)
    override fun openNotificationAccessSettings(onResult: () -> Unit) = Unit
    override fun openPromotedNotificationSettings(onResult: () -> Unit) = Unit
    override fun openExactAlarmSettings(onResult: () -> Unit) = Unit
    override fun openBatteryOptimizationSettings(onResult: () -> Unit) = Unit
    override fun openAppDetailsSettings(onResult: () -> Unit) = Unit
}
