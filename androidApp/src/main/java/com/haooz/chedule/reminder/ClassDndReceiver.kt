/** 上课勿扰闹钟接收器：仅接收本应用排期的上课 / 下课广播。 */
package com.haooz.chedule.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.haooz.chedule.data.platform.NexioLog
import kotlin.concurrent.thread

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
        val app = context.applicationContext
        val result = goAsync()
        // 下课还原在 Android 17+ 可能要经 Shizuku 起子进程，绝不能占着主线程
        thread(name = "class-dnd-alarm") {
            try {
                if (action == ClassDndToggleReceiver.ACTION_TOGGLE) {
                    ClassDndHelper.toggleFromNotification(app)
                } else {
                    NexioLog.d(TAG, "Class ${if (action == ACTION_CLASS_START) "start" else "end"} alarm, syncing DND state")
                    ClassDndHelper.applyCurrentState(app)
                }
            } finally {
                result.finish()
            }
        }
    }
}
