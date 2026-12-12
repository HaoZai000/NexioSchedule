package com.haooz.chedule.reminder

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.haooz.chedule.data.platform.NexioLog
import kotlin.concurrent.thread

/** 上下课闹钟与旧通知的勿扰操作。 */
class ClassDndReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "ClassDndReceiver"

        const val ACTION_CLASS_START = "com.haooz.chedule.ACTION_CLASS_DND_START"
        const val ACTION_CLASS_END = "com.haooz.chedule.ACTION_CLASS_DND_END"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != ACTION_CLASS_START &&
            action != ACTION_CLASS_END &&
            action != ClassDndToggleReceiver.ACTION_TOGGLE
        ) {
            return
        }
        runDndAsync(context, "class-dnd-alarm") { app ->
            if (action == ClassDndToggleReceiver.ACTION_TOGGLE) {
                ClassDndHelper.toggleFromNotification(app)
            } else {
                NexioLog.d(TAG, "Class ${if (action == ACTION_CLASS_START) "start" else "end"} alarm, syncing DND state")
                ClassDndHelper.applyCurrentState(app)
            }
        }
    }
}

/** 通知栏入口需先确认仍有有效通知或上课状态。 */
class ClassDndToggleReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "ClassDndToggleReceiver"
        const val ACTION_TOGGLE = "com.haooz.chedule.ACTION_CLASS_DND_TOGGLE"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TOGGLE) return
        runDndAsync(context, "class-dnd-toggle", ::toggleIfActive)
    }

    private fun toggleIfActive(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val hasLiveNotice = try {
            manager?.activeNotifications?.isNotEmpty() == true
        } catch (_: Exception) {
            true
        }
        if (!hasLiveNotice &&
            !IslandNotificationHelper.IslandState.isActiveAny(context) &&
            !ClassDndHelper.isInClass(context)
        ) return
        NexioLog.d(TAG, "Toggle class DND from notification")
        ClassDndHelper.toggleFromNotification(context)
    }
}

// 下课还原在 Android 17+ 可能经 Shizuku 起子进程，不能占用广播主线程。
private fun BroadcastReceiver.runDndAsync(context: Context, name: String, block: (Context) -> Unit) {
    val app = context.applicationContext
    val result = goAsync()
    thread(name = name) {
        try {
            block(app)
        } finally {
            result.finish()
        }
    }
}
