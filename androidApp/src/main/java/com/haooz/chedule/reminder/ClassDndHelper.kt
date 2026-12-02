// 上课勿扰，只有四个动作：
// 1. 上课：记下当前铃声 + 勿扰（课前快照），切到设定档位，再记下切换后的实测值
// 2. 课中：什么都不做——不检查、不对账、不重写
// 3. 下课：逐通道比对。当前值仍等于切换后的值，说明用户没动过，还原成课前快照；
//    被改过的那条就跳过，交给用户自己
// 4. 还原写不回去就保留会话重试：
//    - 权限还在、只是写失败（Android 17 后台限制）：5 分钟一次，从第一次失败算起超过 15 分钟
//      仍未成功就强制写回「响铃 + 允许全部」；强写也失败就继续留着会话自愈
//    - 权限被收回：写什么都不会生效，不排闹钟也不强写，留会话等下一次对账
package com.haooz.chedule.reminder

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.KeyValueEditor
import com.haooz.chedule.data.storage.KeyValueStore
import com.haooz.chedule.data.util.DndSessionPolicy
import com.haooz.chedule.i18n.AndroidNotifStr
import com.haooz.chedule.shizuku.ShizukuManager
import com.haooz.chedule.ui.utils.ApiCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object ClassDndHelper {

    private const val TAG = "ClassDndHelper"
    private const val PREFS_NAME = "course_reminder_prefs"

    // —— 会话：`KEY_MODE` 存在即表示有会话 ——
    private const val KEY_MODE = "dnd_mode"
    /** 会话该结束的时刻：真实下课时间，或手动开启的保持期限 */
    private const val KEY_ENDS_AT = "dnd_ends_at"
    /** 课前快照，下课还原到这里 */
    private const val KEY_BEFORE_RINGER = "dnd_before_ringer"
    private const val KEY_BEFORE_FILTER = "dnd_before_filter"
    /** 切换后实测值，下课拿它和当前值比对 */
    private const val KEY_AFTER_RINGER = "dnd_after_ringer"
    private const val KEY_AFTER_FILTER = "dnd_after_filter"

    /** 手动关掉后本节课内不再自动开启的时刻 */
    private const val KEY_SUPPRESS_UNTIL = "dnd_suppress_until"
    /** 第一次还原失败的时刻；从这一刻起算强制写回默认的期限 */
    private const val KEY_RETRY_FROM = "dnd_retry_from"
    /** 日志去重：`yyyyMMdd:原因` */
    private const val KEY_WARN_SENT = "dnd_warn_sent"

    // —— 旧版本的会话键，只在升级时读一次，迁移完就删 ——
    private const val KEY_LEGACY_APPLIED = "dnd_applied_by_app"
    private const val KEY_LEGACY_MODE = "dnd_applied_mode"
    private const val KEY_LEGACY_ORIG_RINGER = "dnd_original_ringer_mode"
    private const val KEY_LEGACY_ORIG_FILTER = "dnd_original_interruption_filter"
    private const val KEY_LEGACY_SET_RINGER = "dnd_set_ringer"
    private const val KEY_LEGACY_SET_FILTER = "dnd_set_filter"
    private const val KEY_LEGACY_SET_STATE = "dnd_set_state"
    private const val KEY_LEGACY_CLASS_END = "dnd_class_end_at"
    // 下面几个旧键迁移时顺手清掉：新实现不读，留着只会误导下一个改这段的人
    private const val KEY_LEGACY_APPLIED_AT = "dnd_applied_at"
    private const val KEY_LEGACY_TEMP = "dnd_temp_session"
    private const val KEY_LEGACY_MANUAL = "dnd_manual_by_user"
    private const val KEY_LEGACY_MANUAL_AT = "dnd_manual_at"
    private const val KEY_LEGACY_DEFER_AT = "dnd_defer_at"

    /** 手动接管最多保持这么久，避免一次误触把勿扰挂一整天 */
    private const val MANUAL_HOLD_MS = 8 * 60 * 60 * 1000L
    /** 还原失败后隔这么久再试一次 */
    private const val RESTORE_RETRY_MS = 5 * 60 * 1000L
    /** 从第一次还原失败算起，超过这么久还没成功就强制写回默认，不再等 */
    private const val RESTORE_FORCE_MS = 15 * 60 * 1000L

    private const val RC_DND_START_BASE = 30000
    private const val RC_DND_END_BASE = 40000
    private const val RC_SLOT = 10000
    private const val RC_DND_TEST_START = 50001
    private const val RC_DND_TEST_END = 50002
    private const val RC_DND_SESSION_END = 50003
    private const val RC_DND_RESTORE_RETRY = 50004
    private const val PREF_ALARM_REGISTRY = "reminder_alarm_registry"
    private const val KEY_DND_RCS = "class_dnd_rcs"

    private const val DAY_MS = 24 * 60 * 60 * 1000L

    const val MODE_DND = 0
    const val MODE_SILENT = 1
    const val MODE_PRIORITY = 2

    private fun prefs(): KeyValueStore = AppStorage.store(PREFS_NAME)

    private fun notificationManager(context: Context) =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun audioManager(context: Context) =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private fun currentMode(): Int = CourseRepository().getClassDndMode()

    fun isDndPermissionGranted(context: Context): Boolean = try {
        notificationManager(context).isNotificationPolicyAccessGranted
    } catch (e: Exception) {
        NexioLog.e(TAG, "Failed to query notification policy access", e)
        false
    }

    /**
     * 三个档位都要「免打扰访问权限」：DND/PRIORITY 走 setInterruptionFilter（M 起受限），
     * SILENT 走 setRingerMode，N 起同样被判定为「切换勿扰」而未授权直接抛 SecurityException。
     */
    private fun canWriteState(context: Context): Boolean = isDndPermissionGranted(context)

    // ————————————————————————— 会话 —————————————————————————

    /** 一次接管：切到哪个档位、什么时候结束、课前是什么、切换后是什么。 */
    private class Session(
        val mode: Int,
        val endsAt: Long,
        val before: Pair<Int?, Int?>,
        val after: Pair<Int?, Int?>,
    ) {
        fun beforeOf(silent: Boolean) = if (silent) before.first else before.second
        fun afterOf(silent: Boolean) = if (silent) after.first else after.second

        /** `after` 两条都为空 = 不确定我们写没写成（接管未验证） */
        val unverified get() = after.first == null && after.second == null
    }

    private fun readSession(): Session? {
        val p = prefs()
        if (!p.contains(KEY_MODE)) return null
        fun intOrNull(key: String) = if (p.contains(key)) p.getInt(key, 0) else null
        return Session(
            mode = p.getInt(KEY_MODE, MODE_SILENT),
            endsAt = p.getLong(KEY_ENDS_AT, 0L),
            before = intOrNull(KEY_BEFORE_RINGER) to intOrNull(KEY_BEFORE_FILTER),
            after = intOrNull(KEY_AFTER_RINGER) to intOrNull(KEY_AFTER_FILTER),
        )
    }

    /** 清掉旧版本残留的会话 */
    private fun sweepLegacySession(context: Context): Boolean {
        val p = prefs()
        if (!p.getBoolean(KEY_LEGACY_APPLIED, false)) return true
        // 已经有新会话就不可能还留着旧标记，防御性清一下旧键就行
        if (p.contains(KEY_MODE)) {
            clearLegacyKeys(p)
            return true
        }
        if (!canWriteState(context)) {
            warnOnce("legacy_sweep_blocked", "legacy session pending: notification policy access revoked")
            return false
        }

        NexioLog.w(TAG, "legacy session found, forcing defaults")
        // 顺序：先关勿扰，再写铃声。关勿扰时系统会自己恢复铃声，先写会被随后的联动覆盖
        val filterOk = writeFilter(context, NotificationManager.INTERRUPTION_FILTER_ALL)
        val ringerOk = writeRingerMode(context, AudioManager.RINGER_MODE_NORMAL)
        if (!filterOk || !ringerOk) {
            warnOnce("legacy_sweep_failed", "legacy session: forcing defaults ignored by system, retry later")
            return false
        }
        clearLegacyKeys(p)
        return true
    }

    private fun clearLegacyKeys(p: KeyValueStore) {
        p.edit {
            remove(KEY_LEGACY_APPLIED)
            remove(KEY_LEGACY_MODE)
            remove(KEY_LEGACY_ORIG_RINGER)
            remove(KEY_LEGACY_ORIG_FILTER)
            remove(KEY_LEGACY_SET_RINGER)
            remove(KEY_LEGACY_SET_FILTER)
            remove(KEY_LEGACY_SET_STATE)
            remove(KEY_LEGACY_CLASS_END)
            remove(KEY_LEGACY_APPLIED_AT)
            remove(KEY_LEGACY_TEMP)
            remove(KEY_LEGACY_MANUAL)
            remove(KEY_LEGACY_MANUAL_AT)
            remove(KEY_LEGACY_DEFER_AT)
        }
    }

    private fun commitSession(
        mode: Int,
        endsAt: Long,
        before: Pair<Int?, Int?>,
        after: Pair<Int?, Int?>,
    ) {
        prefs().edit {
            putInt(KEY_MODE, mode)
            putLong(KEY_ENDS_AT, endsAt)
            putPair(KEY_BEFORE_RINGER, KEY_BEFORE_FILTER, before)
            putPair(KEY_AFTER_RINGER, KEY_AFTER_FILTER, after)
            remove(KEY_SUPPRESS_UNTIL)
            remove(KEY_RETRY_FROM)
        }
    }

    private fun KeyValueEditor.putPair(ringerKey: String, filterKey: String, values: Pair<Int?, Int?>) {
        remove(ringerKey)
        remove(filterKey)
        values.first?.let { putInt(ringerKey, it) }
        values.second?.let { putInt(filterKey, it) }
    }

    private fun clearSession() {
        prefs().edit {
            remove(KEY_MODE)
            remove(KEY_ENDS_AT)
            remove(KEY_BEFORE_RINGER)
            remove(KEY_BEFORE_FILTER)
            remove(KEY_AFTER_RINGER)
            remove(KEY_AFTER_FILTER)
            remove(KEY_RETRY_FROM)
        }
    }

    /**
     * 本应用是否（可能）正持有系统状态。
     *
     * 旧版本残留的标记也算：那时手机多半正被我们静音，只是新版本还不知道。
     * 返回 true 才能让界面回到前台时把 [applyCurrentState] 叫起来做清理。
     */
    fun isDndAppliedByApp(): Boolean {
        val p = prefs()
        return p.contains(KEY_MODE) || p.getBoolean(KEY_LEGACY_APPLIED, false)
    }

    // ————————————————————————— 读写两条通道 —————————————————————————

    private fun readRingerMode(context: Context): Int? = try {
        audioManager(context).ringerMode
    } catch (e: Exception) {
        NexioLog.w(TAG, "Failed to read ringer mode", e)
        null
    }

    private fun readFilter(context: Context): Int? = try {
        notificationManager(context).currentInterruptionFilter
    } catch (e: Exception) {
        NexioLog.w(TAG, "Failed to read interruption filter", e)
        null
    }

    private fun targetState(mode: Int): Int = when (mode) {
        MODE_SILENT -> AudioManager.RINGER_MODE_SILENT
        MODE_DND -> NotificationManager.INTERRUPTION_FILTER_NONE
        MODE_PRIORITY -> NotificationManager.INTERRUPTION_FILTER_PRIORITY
        else -> AudioManager.RINGER_MODE_SILENT
    }

    /**
     * 写铃声模式并确认真的生效。
     *
     * Android 17 起，应用在后台且没有合格的 while-in-use 前台服务时，`setRingerMode` 会被系统
     * **静默忽略且不抛异常**——只看「没报错」会把失败当成功，快照随即被清掉，铃声就永久停在静音。
     * 所以写完必须读回；读不回来且系统是 17+ 时再走一次 Shizuku。
     */
    private fun writeRingerMode(context: Context, target: Int): Boolean {
        if (readRingerMode(context) == target) return true
        try {
            audioManager(context).ringerMode = target
        } catch (e: RuntimeException) {
            NexioLog.w(TAG, "Failed to write ringer mode $target", e)
            return false
        }
        if (readRingerMode(context) == target) return true
        // 17 以下没有那条后台限制，读不回来是真的没写成（多半权限被回收）
        if (Build.VERSION.SDK_INT < 37) return false

        val commandOk = ShizukuManager.setRingerMode(target)
        val applied = readRingerMode(context) == target
        if (applied) {
            NexioLog.d(TAG, "Ringer mode $target verified after Shizuku fallback (commandOk=$commandOk)")
        } else {
            NexioLog.w(TAG, "Shizuku fallback did not set ringer mode $target (commandOk=$commandOk)")
        }
        return applied
    }

    /**
     * 写勿扰过滤器并确认真的生效。
     *
     * 和铃声一样读回确认：只看「没抛异常」的话，权限被回收的机型上会静默失败，
     * 快照随即被清掉，手机就一直挂在勿扰里——这正是用户报的「下课了还静音」。
     * 读不到就当成功，别把一次读失败放大成整轮重试。
     */
    private fun writeFilter(context: Context, target: Int): Boolean {
        // 已经是目标值就别写：既省一次系统调用，也避免「还原未改动的通道」被误判成失败
        return readFilter(context) == target || try {
            notificationManager(context).setInterruptionFilter(target)
            readFilter(context)?.let { it == target } ?: true
        } catch (e: Exception) {
            NexioLog.w(TAG, "Failed to write interruption filter $target", e)
            false
        }
    }

    private fun writeMode(context: Context, mode: Int): Boolean =
        if (mode == MODE_SILENT) {
            writeRingerMode(context, AudioManager.RINGER_MODE_SILENT)
        } else {
            writeFilter(context, targetState(mode))
        }

    // ————————————————————————— 接管 —————————————————————————

    /**
     * 上课：快照 → 先落会话 → 切档位 → 补实测值。
     *
     * 顺序很重要：`setInterruptionFilter` 是跨进程调用，`currentInterruptionFilter` 的读回会滞后
     * （旧实现专门留了 1.5s 的观测窗口）。如果先写再记账，一旦「写进去了但读回还是旧值」，
     * 就会返回失败、不落会话，而下课没有任何代码会去还原——手机会永久停在勿扰里。
     *
     * 所以先把会话写进去，`after` 留空表示「不确定写没写成」。留空的会话在下课时不比对、
     * 一律按快照还原：写成了就还原回去，没写成就是空操作，两种结果都安全。
     *
     * 两条通道都要记。看起来只需要记写入的那条，但 `setInterruptionFilter(NONE)` 会**连带**把铃声
     * 改成静音，只还原过滤器会把被带起来的铃声留在静音态。
     */
    private fun takeOver(context: Context, endsAt: Long): Boolean {
        val mode = currentMode()
        if (!canWriteState(context)) {
            NexioLog.d(TAG, "takeOver skipped: mode=$mode requires notification policy access")
            return false
        }
        val before = readRingerMode(context) to readFilter(context)
        commitSession(mode, endsAt, before, after = null to null)

        if (writeMode(context, mode)) {
            val after = readRingerMode(context) to readFilter(context)
            commitSession(mode, endsAt, before, after)
            NexioLog.d(TAG, "takeOver mode=$mode before=$before after=$after endsAt=$endsAt")
            return true
        }
        // 没写成：会话留着（after 为空），下次对账按同一份快照补写，下课也一定能还原
        NexioLog.w(TAG, "takeOver unverified: mode=$mode before=$before, keep session for release")
        return false
    }

    /** 上次接管没写成（`after` 为空）：沿用同一个课前快照补写一次，成功后再补实测值。 */
    private fun finishTakeOver(context: Context, session: Session): Boolean {
        if (!writeMode(context, session.mode)) return false
        val after = readRingerMode(context) to readFilter(context)
        commitSession(session.mode, session.endsAt, session.before, after)
        NexioLog.d(TAG, "takeOver finished on retry mode=${session.mode} after=$after")
        return true
    }

    /**
     * 下课：逐通道比对后还原。
     *
     * 当前值仍等于切换后的值 → 用户没动过，还原成课前快照；被改过 → 跳过这条，交给用户。
     * 两条通道各判一次，因为切勿扰会连带改铃声，只看主通道会漏掉被带起来的那条。
     *
     * @param force true 用于用户在应用内的明确指令（关开关 / 改档位），不比对，直接还原。
     * @return 会话是否已结束
     */
    private fun release(context: Context, force: Boolean): Boolean {
        val session = readSession() ?: return true

        val filterOk = restoreChannel(context, session, silent = false, force = force)
        val ringerOk = restoreChannel(context, session, silent = true, force = force)
        if (filterOk && ringerOk) {
            NexioLog.d(TAG, "release restored pre-class state (mode=${session.mode}, force=$force)")
            clearSession()
            cancelRestoreRetry(context)
            return true
        }

        // 权限被收回：写什么都会被拒，强写和重试都没有意义。只留会话，
        // 等下一次对账（打开 App / 小组件刷新 / 下一节课的闹钟）在权限恢复后还原。
        if (!canWriteState(context)) {
            warnOnce("release_no_permission", "release blocked: notification policy access revoked, keep session")
            return false
        }

        // 从第一次失败起算，5 分钟一次共试 3 次；到 15 分钟还没成功就认输，强制写回默认
        val now = System.currentTimeMillis()
        val p = prefs()
        val firstFailure = p.getLong(KEY_RETRY_FROM, 0L).takeIf { it > 0L }
            ?: now.also { p.edit { putLong(KEY_RETRY_FROM, it) } }

        if (now - firstFailure >= RESTORE_FORCE_MS) {
            // 顺序不能反：关勿扰时系统会自己把铃声恢复成它记的值，先写铃声会被随后的联动覆盖
            val filterOk = writeFilter(context, NotificationManager.INTERRUPTION_FILTER_ALL)
            val ringerOk = writeRingerMode(context, AudioManager.RINGER_MODE_NORMAL)
            if (filterOk && ringerOk) {
                NexioLog.w(TAG, "release forced defaults after ${RESTORE_FORCE_MS / 60_000}min of failures")
                clearSession()
                cancelRestoreRetry(context)
                return true
            }
            // 强写也被静默吞掉（Android 17 后台限制）：别清会话，下一轮进来会立刻再强写一次，
            // 权限/前台条件一恢复就能自愈
            warnOnce("release_force_failed", "release force-write ignored by system, keep session and retry")
            scheduleRestoreRetry(context, nextRetryAt(firstFailure, now))
            return false
        }
        warnOnce("release_deferred", "release deferred: retrying in ${RESTORE_RETRY_MS / 60_000}min")
        scheduleRestoreRetry(context, nextRetryAt(firstFailure, now))
        return false
    }

    /**
     * 下一个 [RESTORE_RETRY_MS] 网格点。
     *
     * 用「首次失败 + n×5 分钟」而不是「现在 + 5 分钟」：同一时刻反复对账（小组件刷新、回到前台）
     * 只会算出同一个时刻，不会把待触发的闹钟越推越远。
     */
    private fun nextRetryAt(firstFailure: Long, now: Long): Long =
        firstFailure + ((now - firstFailure) / RESTORE_RETRY_MS + 1) * RESTORE_RETRY_MS

    /**
     * 还原一条通道。
     *
     * `after` 有值才比对——当前值仍等于我们切换后的值，说明用户没动过，才写回快照。
     * `after` 为空表示「不确定我们写没写成」（接管未验证），此时不比对，一律还原：
     * 写成了就还原回去，没写成就是空操作，两种结果都安全。
     */
    private fun restoreChannel(context: Context, session: Session, silent: Boolean, force: Boolean): Boolean {
        val after = session.afterOf(silent)
        if (!force && after != null) {
            val current = if (silent) readRingerMode(context) else readFilter(context)
            if (current != after) {
                NexioLog.d(TAG, "restore ${if (silent) "ringer" else "filter"} skipped: now=$current set=$after")
                return true
            }
        }
        // 课前没读到原值就退回默认：宁可覆盖用户设置，也不把手机留在静音里
        val target = session.beforeOf(silent)
            ?: if (silent) AudioManager.RINGER_MODE_NORMAL else NotificationManager.INTERRUPTION_FILTER_ALL
        return if (silent) writeRingerMode(context, target) else writeFilter(context, target)
    }

    // ————————————————————————— 入口 —————————————————————————

    /** 受课程提醒总开关约束 */
    private fun isFeatureAvailable(): Boolean {
        val repository = CourseRepository()
        val masterEnabled = repository.getPreClassReminder() || repository.getNextDayReminder()
        return masterEnabled && repository.getClassDndEnabled()
    }

    /**
     * 对账入口。加了 Shizuku 回退之后单次最坏要阻塞几秒，而闹钟、小组件刷新、界面回到前台
     * 会从不同线程同时打进来，必须串行，否则两条链路会各写一次状态、各清一次快照。
     *
     * 课堂中只在「还没有会话」「上次没写成」或「档位设置被改了」时才动作，其余一概不碰系统状态。
     */
    @Synchronized
    fun applyCurrentState(context: Context) {
        // 先清旧版本残留：清不干净就别在它上面叠新会话，否则会把泄漏出来的静音当成课前快照继承
        if (!sweepLegacySession(context)) return

        if (prefs().getLong(KEY_SUPPRESS_UNTIL, 0L) > System.currentTimeMillis()) return

        val session = readSession()
        if (!isFeatureAvailable() || !canWriteState(context)) {
            // 功能被关 / 权限被收回：有会话就收尾（收不掉会保留会话等重试）
            if (session != null) release(context, force = false)
            return
        }

        val now = System.currentTimeMillis()
        val realEnd = classEndMillis(context)

        // 不在真实课堂里：手动保持期内的会话继续挂着，其余一律收尾
        if (realEnd <= now) {
            when {
                session == null -> release(context, force = false)
                session.endsAt <= now -> release(context, force = false)
                // 课间手动开启没写成（after 为空）：保持期内也要补写，
                // 否则会一直 unverified 挂到 8 小时保持期结束
                session.unverified -> finishTakeOver(context, session)
            }
            return
        }

        if (session == null) {
            takeOver(context, realEnd)
            return
        }

        // 课间点开的会话保持期比这节课长（endsAt = 开启时刻 + 8h）：收紧到下课，
        // 否则下课铃响时 endsAt 还在未来，会被当成「还在课堂」而一直挂到保持期结束
        if (session.endsAt > realEnd) {
            prefs().edit { putLong(KEY_ENDS_AT, realEnd) }
            NexioLog.d(TAG, "session endsAt tightened to class end $realEnd")
        }

        when {
            // 课中改了档位设置：先按旧档位收尾，再按新档位重新接管，快照就是刚还原的状态。
            // 放在 unverified 之前，否则会把旧档位补写一遍
            session.mode != currentMode() -> {
                if (release(context, force = true)) takeOver(context, realEnd)
            }
            // 上次接管没写成：按同一份课前快照补写，别重新快照（当前值可能已经是改了一半的状态）
            session.unverified -> finishTakeOver(context, session)
            // 档位没变就什么都不做：课中不检查、不对账、不重写
        }
    }

    /** 接收器现在跑在后台线程，Toast 必须显式投回主线程。 */
    private fun showToast(context: Context, text: String, duration: Int) {
        val app = context.applicationContext
        Handler(Looper.getMainLooper()).post { Toast.makeText(app, text, duration).show() }
    }

    @Synchronized
    fun toggleFromNotification(context: Context) {
        // 旧版本残留先清掉；清不掉说明权限被收回或系统吞了写入，这时点开关也没意义
        if (!sweepLegacySession(context)) {
            val message = if (!canWriteState(context)) {
                AndroidNotifStr.dndNeedPermission()
            } else {
                AndroidNotifStr.dndRestoreFailed()
            }
            showToast(context, message, Toast.LENGTH_LONG)
            return
        }

        if (isDndAppliedByApp()) {
            if (!release(context, force = true)) {
                val message = if (!canWriteState(context)) {
                    AndroidNotifStr.dndNeedPermission()
                } else {
                    AndroidNotifStr.dndRestoreFailed()
                }
                showToast(context, message, Toast.LENGTH_LONG)
                return
            }
            // 本节课内不再自动开启；下一条闹钟 / 下次对账都不该把它翻回来
            prefs().edit { putLong(KEY_SUPPRESS_UNTIL, classEndMillis(context)) }
            showToast(context, AndroidNotifStr.dndDisabled(), Toast.LENGTH_SHORT)
            return
        }

        val repository = CourseRepository()
        if (!repository.getPreClassReminder() && !repository.getNextDayReminder()) {
            showToast(context, AndroidNotifStr.dndNeedReminderOn(), Toast.LENGTH_LONG)
            return
        }
        if (!canWriteState(context)) {
            showToast(context, AndroidNotifStr.dndNeedPermission(), Toast.LENGTH_LONG)
            return
        }

        // 课堂内手动开启跟随课堂结束；课堂外保持一段时间，等用户再点一次
        val inClass = isInClass(context)
        val endsAt = if (inClass) classEndMillis(context) else System.currentTimeMillis() + MANUAL_HOLD_MS
        val taken = takeOver(context, endsAt)
        // 即使接管没验证成功也要排闹钟：会话已经落下了（下课一定会还原），
        // 不排的话课堂外的手动会话没有结束闹钟，会一直挂到下一次对账
        scheduleClassDndAlarms(context, context.getSystemService(Context.ALARM_SERVICE) as AlarmManager)
        if (!taken) {
            showToast(context, AndroidNotifStr.dndEnableFailed(), Toast.LENGTH_SHORT)
            return
        }

        val what = when (currentMode()) {
            MODE_SILENT -> AndroidNotifStr.dndModeSilent()
            MODE_PRIORITY -> AndroidNotifStr.dndModePriority()
            else -> AndroidNotifStr.dndModeNormal()
        }
        val tail = if (inClass) AndroidNotifStr.dndTailInClass() else AndroidNotifStr.dndTailManual()
        showToast(context, AndroidNotifStr.dndEnabledN(what, tail), Toast.LENGTH_SHORT)
    }

    /**
     * 开机 / 改时间后对账：会话还在但系统状态被改过，说明会话期间系统重启过。
     * 走同一条下课逻辑——对得上就还原，对不上就清掉会话（重启后系统本来就不是静音）。
     */
    @Synchronized
    fun reconcileAfterSystemEvent(context: Context) {
        if (!sweepLegacySession(context)) return
        if (isDndAppliedByApp()) release(context, force = false)
    }

    /** 是否处于「该开勿扰」的窗口：真实课堂，或手动开启的保持期 */
    fun isInClass(context: Context): Boolean {
        if (classEndMillis(context) > System.currentTimeMillis()) return true
        val session = readSession() ?: return false
        return session.endsAt > System.currentTimeMillis()
    }

    // ————————————————————————— 课堂窗口 —————————————————————————

    /**
     * 测试课（「测试小米超级岛」/「测试实时活动」）的课堂时间窗。
     * 测试课不在真实课表里，并进来才能让勿扰链路在测试中跑通。
     */
    private fun testClassWindow(context: Context): Pair<Long, Long>? {
        val countdown = AppStorage.store("countdown_state")
        if (countdown.getBoolean("active", false) && countdown.getBoolean("test_mode", false)) {
            val s = countdown.getLong("startMillis", 0L)
            val e = countdown.getLong("endMillis", 0L)
            if (s in 1..<e) return s to e
        }
        val island = IslandNotificationHelper.IslandState.snapshot(context, testMode = true)
        if (island != null && island.startMillis > 0L && island.endMillis > island.startMillis) {
            return island.startMillis to island.endMillis
        }
        return null
    }

    /** 今天（含跨零点）仍在进行的最后一节课的结束时刻；不在课堂返回 0 */
    private fun classEndMillis(context: Context): Long {
        val now = System.currentTimeMillis()
        val currentMinutes = Calendar.getInstance().let {
            it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE)
        }
        val repository = CourseRepository()
        val base = CourseReminderHelper.parseTimeToTodayMillis("00:00")
        var end = 0L
        for (course in CourseReminderHelper.getTodayCourses()) {
            val start = CourseReminderHelper.getCourseStartTime(course, repository)?.toMinutes() ?: continue
            val stop = CourseReminderHelper.getCourseEndTime(course, repository)?.toMinutes() ?: continue
            val offset = DndSessionPolicy.windowEndOffset(start, stop, currentMinutes) ?: continue
            val candidate = base + offset * 60_000L
            if (candidate > end) end = candidate
        }
        testClassWindow(context)?.let { (start, stop) ->
            if (now in start..<stop && stop > end) end = stop
        }
        return end
    }

    // ————————————————————————— 日志去重 —————————————————————————

    /**
     * 同一原因的告警每天只记一条 w。
     *
     * 权限被回收这类永久性条件每次对账都会命中，全提到 w 会把真正的异常刷没；但整条链路
     * 全是 d 的话，报「勿扰关不掉」时日志里什么都查不到。每天一条 w 保证可自查，当天其余降回 d。
     */
    private fun warnOnce(reason: String, message: String) {
        val p = prefs()
        val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) + ":" + reason
        if (p.getString(KEY_WARN_SENT, "") == stamp) {
            NexioLog.d(TAG, message)
            return
        }
        p.edit { putString(KEY_WARN_SENT, stamp) }
        NexioLog.w(TAG, message)
    }

    // ————————————————————————— 还原重试 —————————————————————————

    /**
     * 还原失败时挂一个重试闹钟。
     *
     * 下课闹钟已经触发过，不会再来第二次；没有这个重试，会话就只能等小组件刷新或用户回到前台
     * 才会被捡回来——那正是「下课了还静音」的来源。固定 RC，永远最多只有一个待触发。
     *
     * @param triggerAt 绝对触发时刻。传绝对时间而不是延迟，是为了让重复调用幂等：
     *                  同一时刻反复对账只会覆盖同一个闹钟，不会越推越远。
     */
    private fun scheduleRestoreRetry(context: Context, triggerAt: Long) {
        if (triggerAt <= System.currentTimeMillis()) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = dndPendingIntent(context, RC_DND_RESTORE_RETRY, ClassDndReceiver.ACTION_CLASS_END)
        try {
            if (ApiCompat.canScheduleExactAlarms(alarmManager)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
            NexioLog.d(TAG, "restore retry at " +
                SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(triggerAt)))
        } catch (e: Exception) {
            NexioLog.w(TAG, "Failed to schedule restore retry", e)
        }
    }

    private fun cancelRestoreRetry(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(dndPendingIntent(context, RC_DND_RESTORE_RETRY, ClassDndReceiver.ACTION_CLASS_END))
    }

    // ————————————————————————— 闹钟排期 —————————————————————————

    // 与课前提醒闹钟独立：只要总开关开着就按课表生效
    fun scheduleClassDndAlarms(context: Context, alarmManager: AlarmManager) {
        cancelClassDndAlarms(context, alarmManager)
        val repository = CourseRepository()
        if (!repository.getClassDndEnabled() && !isDndAppliedByApp()) {
            writeRcSet(emptySet())
            return
        }

        val rcs = mutableSetOf<Int>()
        for (course in CourseReminderHelper.getTodayCourses()) {
            // 与岛/课前提醒共用时间戳，避免两边上课时刻错开
            val startMillis = CourseReminderHelper.parseTimeToTodayMillis(
                CourseReminderHelper.getCourseStartTime(course, repository)
            )
            val parsedEnd = CourseReminderHelper.parseTimeToTodayMillis(
                CourseReminderHelper.getCourseEndTime(course, repository)
            )
            if (startMillis <= 0L || parsedEnd <= 0L) continue
            // 跨零点的课（如 23:00-01:00）下课点落在次日
            val endMillis = if (parsedEnd <= startMillis) parsedEnd + DAY_MS else parsedEnd

            val startRc = courseRc(RC_DND_START_BASE, course.id)
            val endRc = courseRc(RC_DND_END_BASE, course.id)
            scheduleOne(context, alarmManager, startRc, ClassDndReceiver.ACTION_CLASS_START, startMillis)
            scheduleOne(context, alarmManager, endRc, ClassDndReceiver.ACTION_CLASS_END, endMillis)
            rcs += startRc
            rcs += endRc
        }

        testClassWindow(context)?.let { (start, end) ->
            scheduleOne(context, alarmManager, RC_DND_TEST_START, ClassDndReceiver.ACTION_CLASS_START, start)
            scheduleOne(context, alarmManager, RC_DND_TEST_END, ClassDndReceiver.ACTION_CLASS_END, end)
            rcs += RC_DND_TEST_START
            rcs += RC_DND_TEST_END
        }

        // 会话自己的结束时刻（跨零点 / 手动保持 / 闹钟丢失时的兜底）
        val sessionEnd = readSession()?.endsAt ?: 0L
        if (sessionEnd > System.currentTimeMillis()) {
            scheduleOne(context, alarmManager, RC_DND_SESSION_END, ClassDndReceiver.ACTION_CLASS_END, sessionEnd)
            rcs += RC_DND_SESSION_END
        }
        writeRcSet(rcs)
    }

    /** 测试课启动后同步勿扰闹钟，让「上课自动开启 / 下课自动关闭」在测试里也能验证 */
    fun syncTestClassDndAlarms(context: Context) {
        if (!CourseRepository().getClassDndEnabled()) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        scheduleClassDndAlarms(context, alarmManager)
        applyCurrentState(context)
    }

    // 已过去的时间点不注册，避免 AlarmManager 立即触发一堆历史闹钟
    private fun scheduleOne(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        action: String,
        triggerAt: Long
    ) {
        if (triggerAt <= System.currentTimeMillis()) return

        // 上课/下课属于课表边界，走 setAlarmClock 保证 Doze 下也准点
        CourseReminderHelper.setCourseBoundaryAlarm(
            alarmManager, triggerAt, dndPendingIntent(context, requestCode, action)
        )
        NexioLog.d(TAG, "scheduleOne OK action=$action at=" +
            SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(Date(triggerAt)) +
            " rc=$requestCode")
    }

    /**
     * 取消全部上课勿扰闹钟。
     * 先按登记表取消（覆盖已删除 / 已换 id 的课程），再按当前课程兜底，最后清登记表；
     * 只按当前课程取消会留下孤儿闹钟。
     *
     * 不含 `RC_DND_RESTORE_RETRY`：它不是课程边界闹钟。改课表 / 改开关 / 起测试课都会走到这里，
     * 顺手把它打掉会让待还原的会话失去唯一的定时重试。它只在会话收尾时撤（[cancelRestoreRetry]）。
     */
    fun cancelClassDndAlarms(context: Context, alarmManager: AlarmManager) {
        for (rc in readRcSet()) {
            cancelOne(context, alarmManager, rc, ClassDndReceiver.ACTION_CLASS_START)
            cancelOne(context, alarmManager, rc, ClassDndReceiver.ACTION_CLASS_END)
        }
        writeRcSet(emptySet())

        for (course in CourseRepository().getAllCourses()) {
            cancelOne(context, alarmManager, courseRc(RC_DND_START_BASE, course.id), ClassDndReceiver.ACTION_CLASS_START)
            cancelOne(context, alarmManager, courseRc(RC_DND_END_BASE, course.id), ClassDndReceiver.ACTION_CLASS_END)
        }
        cancelOne(context, alarmManager, RC_DND_TEST_START, ClassDndReceiver.ACTION_CLASS_START)
        cancelOne(context, alarmManager, RC_DND_TEST_END, ClassDndReceiver.ACTION_CLASS_END)
        cancelOne(context, alarmManager, RC_DND_SESSION_END, ClassDndReceiver.ACTION_CLASS_END)
    }

    private fun courseRc(base: Int, id: String): Int =
        base + ((id.hashCode() and 0x7fffffff) % RC_SLOT)

    private fun cancelOne(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        action: String
    ) {
        alarmManager.cancel(dndPendingIntent(context, requestCode, action))
    }

    private fun dndPendingIntent(context: Context, requestCode: Int, action: String): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, ClassDndReceiver::class.java).apply { setAction(action) },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun readRcSet(): Set<Int> =
        AppStorage.store(PREF_ALARM_REGISTRY)
            .getStringSet(KEY_DND_RCS, emptySet())
            .mapNotNull { it.toIntOrNull() }.toSet()

    private fun writeRcSet(rcs: Set<Int>) {
        AppStorage.store(PREF_ALARM_REGISTRY).edit {
            putStringSet(KEY_DND_RCS, rcs.map { it.toString() }.toSet())
        }
    }

    private fun String.toMinutes(): Int? {
        val parts = split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return h * 60 + m
    }
}
