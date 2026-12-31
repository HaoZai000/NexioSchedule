package com.haooz.chedule.widget

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.haooz.chedule.provider.TodayCoursesProvider
import java.io.File
import java.io.IOException
import java.security.SecureRandom

/**
 * 主题商店旧布局能回显本机的码，但没有提供订单信息。
 * 只把成功凭据留在本次安装，课程备份、偏好导入和换机均不能代为解锁。
 */
internal object ThemeWidgetUnlock {
    private const val VALID_MS = 5 * 60_000L
    private val handler by lazy { Handler(Looper.getMainLooper()) }
    private val random = SecureRandom()
    private var pending: Request? = null

    private class Request(val expiresAt: Long) {
        var code: String? = null
        var attempts = 5
    }

    private fun receipt(context: Context) = File(context.noBackupFilesDir, "xiaomi_widget_glass_unlocked")

    fun isUnlocked(context: Context): Boolean = receipt(context).isFile

    fun request(context: Context) {
        if (isUnlocked(context)) return
        val app = context.applicationContext
        synchronized(this) {
            // 这个 Handler 仅用于清理待显示的码。重新申请时取消上一次的过期通知。
            handler.removeCallbacksAndMessages(null)
            pending = Request(SystemClock.elapsedRealtime() + VALID_MS)
            handler.postDelayed({ cancel(app) }, VALID_MS)
        }
        TodayCoursesProvider.notifyUnlockChanged(app)
    }

    /** 仅在系统桌面实际查询旧小部件时发码，刷新同一请求不会换码。 */
    @Synchronized
    fun codeForHost(): String? {
        val current = pending ?: return null
        if (SystemClock.elapsedRealtime() >= current.expiresAt) return null
        return current.code ?: (100000 + random.nextInt(900000)).toString().also { current.code = it }
    }

    fun cancel(context: Context) {
        synchronized(this) {
            handler.removeCallbacksAndMessages(null)
            pending = null
        }
        TodayCoursesProvider.notifyUnlockChanged(context)
    }

    enum class Result { Unlocked, NotDisplayed, Invalid, Expired, SaveFailed }

    fun verify(context: Context, input: String): Result {
        val result = synchronized(this) {
            val current = pending
            when {
                current == null || SystemClock.elapsedRealtime() >= current.expiresAt -> Result.Expired
                current.code == null -> Result.NotDisplayed
                input != current.code -> if (--current.attempts > 0) Result.Invalid else Result.Expired
                else -> try {
                    if (receipt(context).createNewFile() || isUnlocked(context)) Result.Unlocked else Result.SaveFailed
                } catch (_: IOException) {
                    Result.SaveFailed
                }
            }.also {
                if (it == Result.Unlocked || it == Result.Expired) {
                    handler.removeCallbacksAndMessages(null)
                    pending = null
                }
            }
        }
        if (result == Result.Unlocked) XiaomiWidgetGlass.setEnabled(context, true)
        if (result == Result.Unlocked || result == Result.Expired) TodayCoursesProvider.notifyUnlockChanged(context)
        return result
    }
}
