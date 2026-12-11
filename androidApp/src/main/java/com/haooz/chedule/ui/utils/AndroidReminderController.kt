package com.haooz.chedule.ui.utils

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContracts
import com.haooz.chedule.data.platform.ReminderController
import com.haooz.chedule.reminder.ClassDndHelper
import com.haooz.chedule.reminder.CourseReminderHelper
import com.haooz.chedule.reminder.IslandNotificationHelper
import com.haooz.chedule.shizuku.ShizukuManager

private const val ACTION_MANAGE_APP_PROMOTED_NOTIFICATIONS =
    "android.settings.MANAGE_APP_PROMOTED_NOTIFICATIONS"

/**
 * [ReminderController] 的 Android 实现，包装提醒相关的单例与系统服务。
 *
 * 权限与设置页结果通过固定 key 注册到 [ActivityResultRegistry]，Activity 重建后仍能接回挂起的结果。
 */
class AndroidReminderController(private val context: Context) : ReminderController {

    private val activity: Activity? by lazy { context.findActivity() }

    private var settingsResult: (() -> Unit)? = null
    private var notificationPermissionResult: ((Boolean) -> Unit)? = null

    // 所有设置页共用一个槽位：同时只打开一个系统页，回调按到达顺序覆盖或清空。
    private val settingsLauncher: ActivityResultLauncher<Intent>? by lazy {
        (activity as? ActivityResultRegistryOwner)?.activityResultRegistry?.register(
            KEY_SETTINGS_RESULT,
            ActivityResultContracts.StartActivityForResult()
        ) { settingsResult?.invoke() }
    }

    private val notificationPermissionLauncher: ActivityResultLauncher<String>? by lazy {
        (activity as? ActivityResultRegistryOwner)?.activityResultRegistry?.register(
            KEY_NOTIFICATION_PERMISSION,
            ActivityResultContracts.RequestPermission()
        ) { granted -> notificationPermissionResult?.invoke(granted) }
    }

    override fun startReminderService() = CourseReminderHelper.startReminderService(context)

    override fun stopReminderService() = CourseReminderHelper.stopReminderService(context)

    override fun isInClassEnabled(): Boolean = CourseReminderHelper.isInClassEnabled()

    override fun getInClassTimingMode(): Int = CourseReminderHelper.getInClassTimingMode()

    override fun getInClassLeadMinutes(): Int = CourseReminderHelper.getInClassLeadMinutes()

    override fun canPostPromotedNotifications(): Boolean =
        CourseReminderHelper.canPostPromotedNotifications(context)

    override fun hasNotificationPermission(): Boolean =
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    override fun isDndPermissionGranted(): Boolean = ClassDndHelper.isDndPermissionGranted(context)

    override fun supportsDnd(): Boolean = true

    override val supportsPermissionChecklist: Boolean get() = true

    override fun isIslandSupported(): Boolean = IslandNotificationHelper.isIslandSupported(context)

    override fun isShizukuRunning(): Boolean = ShizukuManager.isShizukuRunning()

    override fun isShizukuAuthorized(): Boolean = ShizukuManager.checkSelfPermission()

    override fun requestShizukuPermission(onResult: (Boolean) -> Unit) =
        IslandNotificationHelper.requestShizukuPermission(onResult)

    // Android 17 起后台 setRingerMode 会被系统忽略，静音档需要 Shizuku。
    override fun silentModeNeedsShizuku(): Boolean = Build.VERSION.SDK_INT >= 37

    override fun canScheduleExactAlarms(): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return false
        return ApiCompat.canScheduleExactAlarms(alarmManager)
    }

    override fun isIgnoringBatteryOptimizations(): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return false
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    override val supportsPromotedNotifications: Boolean
        get() = Build.VERSION.SDK_INT >= 36

    // 先取 launcher 触发注册，再更新槽位，避免注册回调先于赋值执行。
    override fun requestNotificationPermission(onResult: (granted: Boolean) -> Unit) {
        val launcher = notificationPermissionLauncher
        notificationPermissionResult = onResult
        if (launcher == null) {
            onResult(false)
            return
        }
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun openNotificationAccessSettings(onResult: () -> Unit) =
        launchSettings(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS), onResult)

    override fun openPromotedNotificationSettings(onResult: () -> Unit) {
        // 优先「实况通知管理页」，失败退回「应用通知设置」。
        try {
            launchSettings(
                Intent(ACTION_MANAGE_APP_PROMOTED_NOTIFICATIONS).apply { data = packageUri() },
                onResult
            )
        } catch (_: Exception) {
            launchSettings(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                },
                onResult
            )
        }
    }

    override fun openExactAlarmSettings(onResult: () -> Unit) =
        launchSettings(
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply { data = packageUri() },
            onResult
        )

    override fun openBatteryOptimizationSettings(onResult: () -> Unit) {
        // 优先「请求忽略电池优化」，失败退回白名单列表。
        try {
            launchSettings(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = packageUri()
                },
                onResult
            )
        } catch (_: Exception) {
            launchSettings(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS), onResult)
        }
    }

    override fun openAppDetailsSettings(onResult: () -> Unit) =
        launchSettings(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply { data = packageUri() },
            onResult
        )

    /** 无 launcher 时直接拉起页面并立即回调；有 launcher 时等 Activity 返回再回调。 */
    private fun launchSettings(intent: Intent, onResult: () -> Unit) {
        val launcher = settingsLauncher
        settingsResult = onResult
        if (launcher == null) {
            startOutside(intent)
            onResult()
            return
        }
        launcher.launch(intent)
    }

    private fun startOutside(intent: Intent) {
        // 非 Activity Context 启动页面必须带 NEW_TASK。
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    private fun packageUri(): Uri = Uri.parse("package:${context.packageName}")

    private companion object {
        const val KEY_SETTINGS_RESULT = "com.haooz.chedule.reminder.settings_result"
        const val KEY_NOTIFICATION_PERMISSION = "com.haooz.chedule.reminder.notification_permission"
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
