package com.haooz.chedule.ui.utils

import com.haooz.chedule.data.IosCourseLiveActivity
import com.haooz.chedule.data.IosCourseNotifier
import com.haooz.chedule.data.platform.ReminderController

/**
 * iOS [ReminderController] over local notifications + Live Activity. No iOS counterpart → report "not granted" so the
 * shared page uses its guidance branch (true would show a no-op "authorized" state). Capability differences:
 * pre-class/tomorrow exact alarms → local notices (may fire late); permission runtime → system dialog on first schedule;
 * in-class island ongoing notice+Shizuku → Live Activity (tap/foreground only); exact alarm/battery/DND/Shizuku/promoted → no system API.
 */
class IosReminderController : ReminderController {

    override fun startReminderService() = IosCourseNotifier.reschedule()

    override fun stopReminderService() = IosCourseNotifier.stop()

    /**
     * iOS's in-class reminder is the Live Activity switch, which lands on the same
     * `in_class_reminder_enabled` key as Android's. Behaviour differs because the
     * island can only start from a tap or while foregrounded.
     */
    override fun isInClassEnabled(): Boolean = IosCourseNotifier.isLiveActivityEnabled()

    override fun getInClassTimingMode(): Int = IosCourseNotifier.getInClassTimingMode()

    override fun getInClassLeadMinutes(): Int = IosCourseNotifier.getInClassLeadMinutes()

    /** No promoted-notification counterpart. */
    override fun canPostPromotedNotifications(): Boolean = false

    override fun hasNotificationPermission(): Boolean = IosCourseNotifier.isAuthorized()

    /** iOS forbids third-party DND control. */
    override fun isDndPermissionGranted(): Boolean = false

    /** HyperOS island probe kept false so the shared page hides Shizuku rows; the island container is reported by [supportsLiveActivity]. */
    override fun isIslandSupported(): Boolean = false

    override fun isShizukuRunning(): Boolean = false

    override fun isShizukuAuthorized(): Boolean = false

    override fun requestShizukuPermission(onResult: (Boolean) -> Unit) = onResult(false)

    /** iOS has no exact-alarm grant; notices are dispatched by the system. */
    override fun canScheduleExactAlarms(): Boolean = false

    override fun isIgnoringBatteryOptimizations(): Boolean = false

    override val supportsPromotedNotifications: Boolean get() = false

    /**
     * Requests notification permission. Already-granted calls back immediately,
     * otherwise the system dialog appears; a previously denied state never prompts
     * again and reports false.
     */
    override fun requestNotificationPermission(onResult: (granted: Boolean) -> Unit) {
        IosCourseNotifier.ensureAuthorization { granted -> onResult(granted) }
    }

    /** DND access is Android-only; just calls back so the page shows its own guidance. */
    override fun openNotificationAccessSettings(onResult: () -> Unit) = onResult()

    override fun openPromotedNotificationSettings(onResult: () -> Unit) = onResult()

    override fun openExactAlarmSettings(onResult: () -> Unit) = onResult()

    override fun openBatteryOptimizationSettings(onResult: () -> Unit) = onResult()

    override fun openAppDetailsSettings(onResult: () -> Unit) = onResult()

    /**
     * Whether this device can show a Live Activity. Always true at the 26.1 minimum;
     * hardware without an island falls back to lock-screen-only, decided by the system.
     */
    override fun supportsLiveActivity(): Boolean = true
}
