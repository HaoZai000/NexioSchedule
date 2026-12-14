package com.haooz.chedule.reminder

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.haooz.chedule.R
import com.haooz.chedule.data.holiday.HolidayEntry
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.CourseTimeResolver
import com.haooz.chedule.data.platform.LOG_LEVEL_DEBUG
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.logMinLevel
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.repo.DayScheduleResolver
import com.haooz.chedule.data.repo.DayScheduleResolver.DayScheduleResolution
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.getStringOrNull
import com.haooz.chedule.data.util.CourseTimeSpan
import com.haooz.chedule.data.util.localDateTimeAt
import com.haooz.chedule.data.util.ignoreFailure
import com.haooz.chedule.data.util.minusDays
import com.haooz.chedule.data.util.plusDays
import com.haooz.chedule.data.util.todayLocalDate
import com.haooz.chedule.i18n.AndroidNotifStr
import com.haooz.chedule.ui.activities.MainActivity
import com.haooz.chedule.ui.utils.ApiCompat
import com.haooz.chedule.widget.WidgetUpdateCache
import java.util.Calendar
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

object CourseReminderHelper {

    private const val TAG = "CourseReminder"

    // ── startReminderService 合并窗口状态 ──
    // 初值取 -SERVICE_START_COALESCE_MS 而非 Long.MIN_VALUE：后者参与减法会溢出为负，
    // 首个调用会被误判为落在窗口内而永不执行。
    @Volatile
    private var lastServiceStartAt = -SERVICE_START_COALESCE_MS
    private val coalesceLock = Any()
    // cancelAllAlarms 为全局清场，须串行化，否则并发重排会互相取消闹钟
    private val rescheduleLock = java.util.concurrent.locks.ReentrantLock()
    // 主线程有界等待：超时说明已在排期，交由合并补跑
    private const val RESCHEDULE_WAIT_MS = 500L
    @Volatile
    private var coalescePending = false
    private val coalesceHandler by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        android.os.Handler(android.os.Looper.getMainLooper())
    }

    @Volatile
    private var debugLogs: Boolean? = null

    /** 仅 debug 包输出热路径日志，并把门面级别放开到 DEBUG。 */
    private fun debugEnabled(context: Context): Boolean {
        debugLogs?.let { return it }
        val enabled = try {
            val debuggable =
                (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
            if (debuggable && logMinLevel > LOG_LEVEL_DEBUG) logMinLevel = LOG_LEVEL_DEBUG
            debuggable
        } catch (_: Exception) {
            false
        }
        debugLogs = enabled
        return enabled
    }

    private fun logD(context: Context, message: String) {
        if (debugEnabled(context)) NexioLog.d(TAG, message)
    }

    const val EXTRA_REMINDER_TYPE = "reminder_type"
    const val EXTRA_COURSE_NAME = "course_name"
    const val EXTRA_COURSE_SECTION = "course_section"
    const val EXTRA_COURSE_START_TIME = "course_start_time"
    const val EXTRA_OPEN_REMINDER_SETTINGS = "open_reminder_settings"
    // 闹钟触发时回查课表，校验课程仍存在且时间未变
    const val EXTRA_COURSE_ID = "course_id"

    const val TYPE_PRE_CLASS = 1
    const val TYPE_NEXT_DAY = 2

    const val WIDGET_REFRESH_REQUEST_CODE = 88888

    // 课前倒计时与「已上课」共用同一 ID，否则两态会同时停留在岛上
    const val ISLAND_NOTIFICATION_ID = IslandNotificationHelper.ISLAND_NOTIFICATION_ID

    // 每节课的 expand RC 由上课时刻派生，避免互相覆盖
    private const val ISLAND_EXPAND_RC_BASE = 70000

    // 滞后超过此值视为隔夜或重启残留，直接收起而不补发过期的上课态
    private const val ISLAND_LATE_TOLERANCE_MS = 5 * 60_000L

    // 开课后补发「已上课」的宽限期，超出则不再提醒
    private const val ISLAND_START_GRACE_MS = 2 * 60_000L

    // 原生实况三态固定 ID，不随课程名变化
    const val LIVE_COUNTDOWN_ID = 2003
    const val LIVE_STARTED_ID = 2004
    const val LIVE_IN_CLASS_ID = 2005
    // 测试用独立 ID，不覆盖真实课提醒
    const val LIVE_TEST_COUNTDOWN_ID = 5100
    const val LIVE_TEST_STARTED_ID = 5101
    const val LIVE_TEST_IN_CLASS_ID = 5102

    private fun liveCountdownId(testMode: Boolean): Int =
        if (testMode) LIVE_TEST_COUNTDOWN_ID else LIVE_COUNTDOWN_ID

    private fun liveStartedId(testMode: Boolean): Int =
        if (testMode) LIVE_TEST_STARTED_ID else LIVE_STARTED_ID

    private fun liveInClassId(testMode: Boolean): Int =
        if (testMode) LIVE_TEST_IN_CLASS_ID else LIVE_IN_CLASS_ID

    // 课中提醒统一开关（超级岛 / 原生实况共用）
    const val KEY_IN_CLASS = "in_class_reminder_enabled"
    // 提醒时机：0=全程，1=距下课 N 分钟（N 不小于课程总时长时按全程）
    const val KEY_IN_CLASS_TIMING_MODE = "in_class_timing_mode"
    const val KEY_IN_CLASS_LEAD_MINUTES = "in_class_lead_minutes"
    const val IN_CLASS_TIMING_FULL = 0

    fun isInClassEnabled(): Boolean {
        val prefs = AppStorage.store("course_reminder_prefs")
        if (prefs.contains(KEY_IN_CLASS)) {
            return prefs.getBoolean(KEY_IN_CLASS, false)
        }
        // 兼容旧版本键：任一为 true 即视为开启
        return prefs.getBoolean(IslandNotificationHelper.KEY_IN_CLASS_REMINDER, false) ||
            prefs.getBoolean("live_in_class_enabled", false)
    }

    fun isInClassLiveEnabled(): Boolean = isInClassEnabled()

    fun getInClassTimingMode(): Int {
        return AppStorage.store("course_reminder_prefs")
            .getInt(KEY_IN_CLASS_TIMING_MODE, IN_CLASS_TIMING_FULL)
    }

    fun getInClassLeadMinutes(): Int {
        return AppStorage.store("course_reminder_prefs")
            .getInt(KEY_IN_CLASS_LEAD_MINUTES, 10).coerceIn(0, 60)
    }

    /**
     * 当前是否应展示课中进度。
     * 距下课模式下剩余时长不超过 N 分钟才展示；N 不小于总时长时按全程处理。
     */
    fun shouldShowInClassNow(
        startMillis: Long,
        endMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (!isInClassEnabled()) return false
        if (endMillis <= startMillis) return false
        if (nowMillis !in startMillis..<endMillis) return false
        if (getInClassTimingMode() == IN_CLASS_TIMING_FULL) return true
        val leadMs = getInClassLeadMinutes() * 60_000L
        val totalMs = endMillis - startMillis
        // 课总时长不足 lead → 等价全程
        return leadMs >= totalMs || (endMillis - nowMillis) <= leadMs
    }

    const val CHANNEL_REMINDER_ID = "course_reminder_alert"

    /** 渠道名，展示在系统设置中，随语言变化。 */
    val CHANNEL_REMINDER_NAME: String get() = AndroidNotifStr.channelReminder()
    const val CHANNEL_LIVE_ID = "course_reminder_live"
    val CHANNEL_LIVE_NAME: String get() = AndroidNotifStr.channelLiveName()

    // 发送去重：JSON map(courseId → 时间戳) + 日期，跨日失效。
    // 常规提醒 60 分钟内不重发；超级岛每天只发一次，重发会重新弹出岛。
    private const val PREF_SENT_HISTORY = "reminder_sent_history"
    private const val KEY_SENT_DAY = "reminder_sent_day"
    private const val KEY_SENT_MAP = "reminder_sent_map"
    private const val SENT_DEDUP_WINDOW_MS = 60 * 60 * 1000L

    private const val PREF_DAY_CHANGE = "day_change_state"
    private const val KEY_LAST_SCHEDULE_DATE = "last_schedule_date"

    // requestCode 登记表：课程删除或换课后旧闹钟已不在当前列表中，
    // 仅按课程取消会残留孤儿闹钟。
    private const val PREF_ALARM_REGISTRY = "reminder_alarm_registry"
    private const val KEY_PRE_CLASS_RCS = "pre_class_rcs"
    private const val KEY_EXPAND_RCS = "expand_rcs"
    private const val PI_FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    // 登记表为「读集合 → 改 → 写回」，并发下会丢失刚登记的 RC，需加锁。
    private val registryLock = Any()

    private fun readRcSet(key: String): Set<Int> = synchronized(registryLock) {
        val prefs = AppStorage.store(PREF_ALARM_REGISTRY)
        prefs.getStringSet(key, emptySet()).mapNotNull { it.toIntOrNull() }.toSet()
    }

    private fun writeRcSet(key: String, rcs: Set<Int>) {
        synchronized(registryLock) {
            AppStorage.store(PREF_ALARM_REGISTRY).edit {
                putStringSet(key, rcs.map { it.toString() }.toSet())
            }
        }
    }

    /** 追加登记：读改写整体加锁，不可拆成两次调用。 */
    private fun addRc(key: String, rc: Int) {
        // read/write 内部同样持锁，依赖重入保证整体原子
        synchronized(registryLock) { writeRcSet(key, readRcSet(key) + rc) }
    }

    // 跨日后整份记录失效，次日可重新提醒。
    // 记录为「读 JSON → 改 → 写回」，闹钟线程与合并补跑线程会并发命中，需加锁避免同课双发。
    private val sentLock = Any()

    fun recordPreClassSent(courseId: String) {
        synchronized(sentLock) {
            val prefs = AppStorage.store(PREF_SENT_HISTORY)
            val today = getTodayDateString()
            val day = prefs.getStringOrNull(KEY_SENT_DAY)
            val mapStr = prefs.getStringOrNull(KEY_SENT_MAP)
            val json = if (day == today && !mapStr.isNullOrEmpty()) {
                try {
                    org.json.JSONObject(mapStr)
                } catch (_: Exception) {
                    org.json.JSONObject()
                }
            } else {
                org.json.JSONObject()
            }
            json.put(courseId, System.currentTimeMillis())
            prefs.edit {
                putString(KEY_SENT_DAY, today)
                putString(KEY_SENT_MAP, json.toString())
            }
        }
    }

    // 按 courseId 匹配 60 分钟窗口；跨日整份重置以便次日重发
    fun isPreClassSentRecently(courseId: String): Boolean = synchronized(sentLock) {
        val prefs = AppStorage.store(PREF_SENT_HISTORY)
        if (prefs.getStringOrNull(KEY_SENT_DAY) != getTodayDateString()) return@synchronized false
        val mapStr = prefs.getStringOrNull(KEY_SENT_MAP) ?: return@synchronized false
        val lastTime = try {
            org.json.JSONObject(mapStr).optLong(courseId, 0L)
        } catch (_: Exception) {
            0L
        }
        if (lastTime <= 0L) return@synchronized false
        System.currentTimeMillis() - lastTime < SENT_DEDUP_WINDOW_MS
    }

    // 岛倒计时由原生 ChronometerCountDown 驱动，当天发一次即可，重发会重新弹出岛
    fun hasIslandPreClassSentToday(courseId: String): Boolean = synchronized(sentLock) {
        val prefs = AppStorage.store(PREF_SENT_HISTORY)
        if (prefs.getStringOrNull(KEY_SENT_DAY) != getTodayDateString()) return@synchronized false
        val mapStr = prefs.getStringOrNull(KEY_SENT_MAP) ?: return@synchronized false
        try {
            org.json.JSONObject(mapStr).has(courseId)
        } catch (_: Exception) {
            false
        }
    }

    /** 原子占位：true 表示可发送并已登记，「查重 + 记录」须在同一把锁内完成。 */
    private fun claimPreClassSend(dedupId: String, useIsland: Boolean): Boolean =
        synchronized(sentLock) {
            if (isPreClassSentRecently(dedupId)) return@synchronized false
            if (useIsland && hasIslandPreClassSentToday(dedupId)) return@synchronized false
            recordPreClassSent(dedupId)
            true
        }

    /**
     * 跨日重调度：原调度仅覆盖当天，需为新一天重新注册闹钟。
     *
     * 先排期成功再记日期，避免异常或进程被杀导致当天不再重试；绕过合并窗口直接排，
     * 因广播返回后进程随时可能被回收。
     */
    fun checkAndRescheduleOnDayChange(context: Context) {
        val today = getTodayDateString()
        val prefs = AppStorage.store(PREF_DAY_CHANGE)
        val lastDate = prefs.getStringOrNull(KEY_LAST_SCHEDULE_DATE)

        if (lastDate == today) return

        // 未排成则保留旧日期，由下一次刷新链重试，避免当天被静默跳过
        if (!rescheduleNow(context)) return
        prefs.edit { putString(KEY_LAST_SCHEDULE_DATE, today) }
    }

    /**
     * 立即全量重排，跳过合并窗口。
     * 仅用于跨日、开机、更新、改时间等必须当场生效的路径。
     *
     * @return true 表示已排完；false 表示被并发重排挡住（已安排补跑）或执行失败
     */
    fun rescheduleNow(context: Context): Boolean {
        synchronized(coalesceLock) { coalescePending = false }
        return doStartReminderService(context, CourseRepository())
    }

    private fun getTodayDateString(): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(year, month, day)
    }

    // 课程起止时间戳统一走下列函数，禁止另算一套

    fun parseTimeToTodayMillis(time: String?): Long {
        if (time.isNullOrBlank()) return -1L
        val parts = time.split(":")
        if (parts.size < 2) return -1L
        val hour = parts[0].trim().toIntOrNull() ?: return -1L
        val minute = parts[1].trim().toIntOrNull() ?: return -1L
        if (hour !in 0..23 || minute !in 0..59) return -1L
        return todayMillis(hour, minute)
    }

    internal fun hasSameLocalMinute(time: String?, timestampMillis: Long): Boolean {
        if (time.isNullOrBlank()) return false
        val parts = time.trim().split(":")
        if (parts.size != 2) return false
        val hour = parts[0].trim().toIntOrNull() ?: return false
        val minute = parts[1].trim().toIntOrNull() ?: return false
        if (hour !in 0..23 || minute !in 0..59) return false
        val expected = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        return hour == expected.get(Calendar.HOUR_OF_DAY) && minute == expected.get(Calendar.MINUTE)
    }

    // 向上取整，与系统倒计时剩余秒数保持一致
    private fun ceilMinutesUntil(startMillis: Long, now: Long = System.currentTimeMillis()): Int {
        val remain = startMillis - now
        if (remain <= 0) return 0
        return ((remain + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
    }

    private fun formatClock(millis: Long): String {
        if (millis <= 0L) return ""
        return java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(millis))
    }

    /** 课前实况正文：首行为上课倒计时与时间区间，次行为上课地点。 */
    private fun buildPreClassBigText(
        minutesUntilStart: Int,
        startTime: String,
        endTime: String,
        classroom: String
    ): String = buildString {
        val timeRange = when {
            startTime.isNotEmpty() && endTime.isNotEmpty() -> "$startTime - $endTime"
            startTime.isNotEmpty() -> startTime
            endTime.isNotEmpty() -> endTime
            else -> ""
        }
        if (timeRange.isEmpty()) {
            append(AndroidNotifStr.classInN(minutesUntilStart))
        } else {
            append(AndroidNotifStr.classInNAt(minutesUntilStart, timeRange))
        }
        if (classroom.isNotEmpty()) {
            append('\n')
            append(classroom)
        }
    }

    fun todayMillis(hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /**
     * 课程结束时刻时间戳；结束不晚于开始（跨午夜）时顺延一天。
     * 否则 `23:00 - 00:30` 的下课时刻会早于上课，导致进度与剩余分钟为负。
     */
    fun courseEndMillis(startTime: String?, endTime: String?): Long {
        val end = parseTimeToTodayMillis(endTime)
        if (end <= 0L) return end
        val start = parseTimeToTodayMillis(startTime)
        // 结束不晚于开始即跨午夜，顺延一天；同日课原样返回。
        return if (start > 0L && end <= start) end + 24L * 60L * 60L * 1000L else end
    }

    /**
     * 课表边界闹钟（课前提醒点 / 上课 / 下课）使用 setAlarmClock。
     *
     * 不受 Doze「每应用每 9 分钟一次」配额限制，可准点触发；代价是状态栏显示闹钟图标，
     * 因此每分钟对账刷新链不得使用，见 [scheduleNextWidgetRefresh]。
     */
    fun setCourseBoundaryAlarm(
        alarmManager: AlarmManager,
        triggerAt: Long,
        pendingIntent: PendingIntent
    ) {
        if (ApiCompat.canScheduleExactAlarms(alarmManager)) {
            try {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAt, null),
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
            }
        }
        // 无精准闹钟权限或被拒：退回非精准闹钟，保证提醒仍会触发
        try {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } catch (_: Exception) {
        }
    }

    /** 精准闹钟（不显示状态栏闹钟图标）：无权限时退回非精准 set，避免静默丢失。 */
    fun setExactOrInexactAlarm(
        alarmManager: AlarmManager,
        triggerAt: Long,
        pendingIntent: PendingIntent
    ) {
        if (ApiCompat.canScheduleExactAlarms(alarmManager)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
            }
        }
        try {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } catch (_: Exception) {
        }
    }

    /** 合并窗口：切换课表会触发多次 startReminderService，窗口内仅真正执行一次。 */
    private const val SERVICE_START_COALESCE_MS = 400L

    fun startReminderService(context: Context) {
        startReminderService(context, CourseRepository())
    }

    fun startReminderService(context: Context, repository: CourseRepository) {
        val now = android.os.SystemClock.elapsedRealtime()
        synchronized(coalesceLock) {
            if (now - lastServiceStartAt < SERVICE_START_COALESCE_MS) {
                // 命中窗口：不立即执行，仅在窗口末尾补跑一次，保证最终状态生效
                scheduleCoalescedStartLocked(context)
                com.haooz.chedule.ui.utils.FeatureLog.reminderFlow("service_start_coalesced") {
                    "sinceLast=${now - lastServiceStartAt}ms from=${callSite()}"
                }
                return
            }
            // 立即占位：检查与更新须原子，否则并发线程会同时通过判断各重排一次
            lastServiceStartAt = now
        }
        doStartReminderService(context, repository)
    }

    /** 调用来源：跳过自身与抓栈内部帧，返回第一个外部调用点。 */
    private fun callSite(): String {
        val st = Thread.currentThread().stackTrace
        for (i in st.indices) {
            val e = st[i]
            val cn = e.className
            // 跳过自身与抓栈产生的内部帧
            if (cn.contains("CourseReminderHelper") || cn.contains("VMStack") ||
                cn == "java.lang.Thread"
            ) continue
            return "${e.fileName}:${e.lineNumber} ${e.methodName}"
        }
        return "unknown"
    }

    private fun scheduleCoalescedStartLocked(context: Context) {
        val app = context.applicationContext
        if (coalescePending) return
        // 必须置位：补发回调据此判断是否执行，否则补发会被永久跳过
        coalescePending = true
        coalesceHandler.postDelayed({
            synchronized(coalesceLock) {
                if (!coalescePending) return@postDelayed
                coalescePending = false
            }
            // 全量重排与写 SP 放到后台线程
            Thread {
                ignoreFailure { doStartReminderService(app, CourseRepository(), fromCoalesced = true) }
            }.apply {
                isDaemon = true
                name = "reminder-coalesced"
            }.start()
        }, SERVICE_START_COALESCE_MS)
    }

    /** 关闭提醒时取消待补发，否则延迟任务会把刚取消的闹钟重新排上。 */
    private fun cancelCoalescedStart() {
        synchronized(coalesceLock) {
            coalescePending = false
        }
    }

    /**
     * 全量重排入口：串行化 + 有界等待。
     *
     * 串行化：跨日、开机、闹钟收尾、合并补跑分属不同线程，并发会经 `cancelAllAlarms` 互相清掉闹钟。
     * 有界等待：主线程不能无限等锁，拿不到说明已在排期，交由合并补跑即可。
     *
     * @return true 表示本次完成排期
     */
    private fun doStartReminderService(
        context: Context,
        repository: CourseRepository,
        fromCoalesced: Boolean = false
    ): Boolean {
        val app = context.applicationContext
        val acquired = try {
            rescheduleLock.tryLock(RESCHEDULE_WAIT_MS, java.util.concurrent.TimeUnit.MILLISECONDS)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            false
        }
        if (!acquired) {
            NexioLog.d(TAG, "reschedule skipped: another one in flight")
            // 补跑线程抢不到锁时不再补跑，避免递归互相触发
            if (!fromCoalesced) synchronized(coalesceLock) { scheduleCoalescedStartLocked(app) }
            return false
        }
        var ok = true
        try {
            startReminderServiceLocked(context, repository, fromCoalesced)
        } catch (e: Exception) {
            // 半途失败可能只清场未重装，保留一次补跑
            NexioLog.e(TAG, "reschedule failed", e)
            ok = false
        } finally {
            rescheduleLock.unlock()
        }
        if (!ok && !fromCoalesced) synchronized(coalesceLock) { scheduleCoalescedStartLocked(app) }
        return ok
    }

    private fun startReminderServiceLocked(
        context: Context,
        repository: CourseRepository,
        fromCoalesced: Boolean
    ) {
        lastServiceStartAt = android.os.SystemClock.elapsedRealtime()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pre = repository.getPreClassReminder()
        val next = repository.getNextDayReminder()
        // detail 惰性求值：未录制时不读 SP、不抓栈
        com.haooz.chedule.ui.utils.FeatureLog.reminderFlow("service_start") {
            "pre=$pre next=$next dnd=${repository.getClassDndEnabled()} " +
                "coalesced=$fromCoalesced from=${callSite()}"
        }
        if (!pre && !next) {
            // 提醒关闭：取消闹钟与通知，但保留 widget 刷新闹钟
            com.haooz.chedule.ui.utils.FeatureLog.reminderFlow("service_start_path", "all_off_cleanup")
            cancelAllAlarms(context, alarmManager)
            cancelIslandExpandAlarms(context, alarmManager)
            cancelCourseStartAlarms(context, alarmManager)
            cancelAllReminderNotifications(context)
            ClassDndHelper.cancelClassDndAlarms(context, alarmManager)
            ClassDndHelper.applyCurrentState(context)
            scheduleNextWidgetRefresh(context, alarmManager)
            return
        }
        com.haooz.chedule.ui.utils.FeatureLog.reminderFlow("service_start_path", "schedule_all")
        // 仅关闭「上课提醒」时不会走全清路径，需收起已发出的课前倒计时/岛。
        // 只收「还没上课」的那份，课中态归「课中提醒」开关管理。
        if (!pre) cancelPendingPreClassDisplay(context)
        reconcileActiveCourseDisplay(context)
        scheduleAllAlarms(context, repository, alarmManager)
        scheduleWidgetRefresh(context, alarmManager)
        // 显示方式切换（岛 ↔ 实况）当场生效：先对账岛状态，再收起多余的实况残卡
        reconcileIslandCountdown(context)
        updateActiveCountdown(context)
        // 开关切换后立即对账勿扰状态
        ClassDndHelper.applyCurrentState(context)
    }

    /**
     * 收起「还没上课」的课前展示（实况倒计时 / 倒计时岛）。
     *
     * 关闭「上课提醒」时调用；已切换到课中或已上课的那份不动，归「课中提醒」管理。
     */
    private fun cancelPendingPreClassDisplay(context: Context) {
        val now = System.currentTimeMillis()
        val countdownPrefs = AppStorage.store("countdown_state")
        if (countdownPrefs.getBoolean("active", false) &&
            !countdownPrefs.getBoolean("in_class_active", false) &&
            // 测试倒计时由用户手动触发，不随本次关闭取消
            !countdownPrefs.getBoolean("test_mode", false)
        ) {
            val start = countdownPrefs.getLong("startMillis", 0L)
            if (start > now) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel(LIVE_COUNTDOWN_ID)
                countdownPrefs.edit {
                    putBoolean("active", false)
                    remove("last_displayed_minutes")
                }
                // 一并撤销到点切换「已上课」的闹钟
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                cancelCourseStartAlarms(context, alarmManager)
            }
        }

        val island = IslandNotificationHelper.IslandState.snapshot(context, testMode = false)
        if (island != null && !island.switched && island.startMillis > now) {
            IslandNotificationHelper.cancelIslandState(context, island.notificationId)
            IslandNotificationHelper.IslandState.clear(context, testMode = false)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            cancelIslandExpandAlarms(context, alarmManager)
        }
    }

    /**
     * 闹钟触发后的轻量收尾：仅维护 widget 刷新链与勿扰对账。
     *
     * 今日课程闹钟在调度时已一次性注册，无需每次触发全量重装；课表变更仍走 [startReminderService]。
     */
    fun onAlarmProcessed(context: Context, fullReschedule: Boolean = false) {
        if (fullReschedule) {
            // 清理路径：接收器返回后进程随时被回收，走合并窗口会丢掉清理，故直接重排
            rescheduleNow(context)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        scheduleNextWidgetRefresh(context, alarmManager)
        ClassDndHelper.applyCurrentState(context)
    }

    /** 次日提醒触发后仅注册下一个次日闹钟，避免全量重调度。 */
    fun scheduleNextDayOnly(context: Context) {
        val repository = CourseRepository()
        if (!repository.getNextDayReminder()) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        scheduleNextDayAlarm(context, repository, alarmManager)
    }

    /**
     * 判定是否排期次日提醒。
     *
     * 学期已开始：周次须落在 1..totalWeeks 且不超过最后有课周。
     * 学期未开始：仅当明天确有课才排；调休与节假日例外由 [resolveDaySchedule] 处理。
     */
    fun shouldScheduleNextDayReminder(repository: CourseRepository): Boolean {
        if (isSemesterStarted(repository)) {
            val currentWeek = repository.getLiveTeachingWeek()
            return currentWeek >= 1 &&
                currentWeek <= repository.getTotalWeeks() &&
                currentWeek <= repository.getLastWeekWithCourses()
        }
        return resolveDaySchedule(todayLocalDate().plusDays(1), repository).courses.isNotEmpty()
    }

    // 开学日期所在周的周一起算已开始；解析失败时保守放行
    fun isSemesterStarted(repository: CourseRepository): Boolean {
        return try {
            val start = LocalDate.parse(repository.getClassStartTime().replace("/", "-"))
            val startMonday = start.minusDays((start.dayOfWeek.isoDayNumber - 1).toLong())
            todayLocalDate() >= startMonday
        } catch (_: Exception) {
            true
        }
    }

    fun stopReminderService(context: Context) {
        com.haooz.chedule.ui.utils.FeatureLog.reminderFlow("service_stop")
        cancelCoalescedStart()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // 与全量重排互斥，避免进行中的重排在停用后重新排上闹钟
        rescheduleLock.lock()
        try {
            cancelAllAlarms(context, alarmManager)
            cancelIslandExpandAlarms(context, alarmManager)
            cancelCourseStartAlarms(context, alarmManager)
            ClassDndHelper.cancelClassDndAlarms(context, alarmManager)
            ClassDndHelper.applyCurrentState(context)
            cancelAllReminderNotifications(context)
        } finally {
            rescheduleLock.unlock()
        }
        // 保留 widget 刷新闹钟，避免桌面小部件停止刷新
    }

    private fun scheduleAllAlarms(context: Context, repository: CourseRepository, alarmManager: AlarmManager) {
        cancelAllAlarms(context, alarmManager)
        if (repository.getPreClassReminder()) {
            schedulePreClassAlarms(context, repository, alarmManager)
        }
        if (repository.getNextDayReminder()) {
            scheduleNextDayAlarm(context, repository, alarmManager)
        }
        ClassDndHelper.scheduleClassDndAlarms(context, alarmManager)
    }

    private fun cancelAllAlarms(context: Context, alarmManager: AlarmManager) {
        // 先按登记表取消，覆盖已删除或更换 ID 的孤儿闹钟
        for (rc in readRcSet(KEY_PRE_CLASS_RCS)) {
            val pendingIntent = PendingIntent.getBroadcast(
                context, rc, Intent(context, AlarmReceiver::class.java), PI_FLAGS
            )
            alarmManager.cancel(pendingIntent)
        }
        writeRcSet(KEY_PRE_CLASS_RCS, emptySet())

        val allCourses = CourseRepository().getAllCourses()
        for (course in allCourses) {
            val intent = Intent(context, AlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                course.id.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        }
        val nextDayIntent = Intent(context, AlarmReceiver::class.java)
        val nextDayPendingIntent = PendingIntent.getBroadcast(
            context,
            99999,
            nextDayIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(nextDayPendingIntent)
    }

    private fun cancelIslandExpandAlarms(context: Context, alarmManager: AlarmManager) {
        // 「读表 → 逐个 cancel → 清表」须整体原子：否则并发 addRc 登记会被 writeRcSet(empty) 抹掉，
        // 留下无法收回的 expand 闹钟。
        synchronized(registryLock) {
            for (rc in readRcSet(KEY_EXPAND_RCS)) {
                val pendingIntent = PendingIntent.getBroadcast(
                    context, rc, Intent(context, IslandExpandReceiver::class.java), PI_FLAGS
                )
                alarmManager.cancel(pendingIntent)
            }
            writeRcSet(KEY_EXPAND_RCS, emptySet())
        }

        // 兜底清理历史版本的固定 ID
        val knownIds = listOf(1001, 1002, 1003, 5000)
        for (id in knownIds) {
            val intent = Intent(context, IslandExpandReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        }
    }

    private fun cancelCourseStartAlarms(context: Context, alarmManager: AlarmManager) {
        val intent = Intent(context, CourseStartReceiver::class.java)
        // 固定 ID 的到点闹钟（真实与测试）
        for (rc in intArrayOf(LIVE_COUNTDOWN_ID, LIVE_TEST_COUNTDOWN_ID)) {
            val pending = PendingIntent.getBroadcast(
                context,
                rc,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pending)
        }
    }

    private fun schedulePreClassAlarms(
        context: Context,
        repository: CourseRepository,
        alarmManager: AlarmManager
    ) {
        if (!isSemesterStarted(repository)) {
            writeRcSet(KEY_PRE_CLASS_RCS, emptySet())
            return
        }

        val minutesBefore = repository.getPreClassReminderMinutes()

        logD(context, "schedulePre: semesterStarted=true minuteBefore=$minutesBefore")

        // 复用 getTodayCourses，不再内联调休/周次/节假日过滤
        val todayCourses = getTodayCourses()
        if (todayCourses.isEmpty()) {
            logD(context, "schedulePre: noCoursesForToday")
            writeRcSet(KEY_PRE_CLASS_RCS, emptySet())
            return
        }
        logD(context, "schedulePre: todayCourses=${todayCourses.size}")

        // 提醒节次范围：用户可指定某些节次不提醒
        val reminderStartSection = repository.getPreClassReminderStartSection()
        val reminderEndSection = repository.getPreClassReminderEndSection()
        val rangeLimited = reminderStartSection > 1 || reminderEndSection > 0
        val reminderIds = if (!rangeLimited) {
            emptySet()
        } else {
            todayCourses
                .filter {
                    isCourseInReminderSections(it, repository, reminderStartSection, reminderEndSection)
                }
                .mapTo(mutableSetOf()) { it.id }
        }
        if (rangeLimited && reminderIds.isEmpty()) {
            logD(context, "schedulePre: noCourseInReminderSections")
            writeRcSet(KEY_PRE_CLASS_RCS, emptySet())
            return
        }

        // 登记本次注册的 RC，供 cancelAllAlarms 清理孤儿闹钟
        val scheduledRcs = mutableSetOf<Int>()

        val useIsland = repository.getIslandNotification() && IslandNotificationHelper.isIslandSupported(context)

        for ((index, course) in todayCourses.withIndex()) {
            // 范围外的课不发提醒，但仍参与「上一节」连堂判断，避免提前量落进上一节课中
            if (rangeLimited && course.id !in reminderIds) continue
            val startTime = getCourseStartTime(course, repository) ?: continue
            val startParts = startTime.split(":")
            if (startParts.size != 2) continue
            val startHour = startParts[0].toIntOrNull() ?: continue
            val startMinute = startParts[1].toIntOrNull() ?: continue
            // 与 toMinutes() 同口径：非法时间会被 Calendar 归一成次日，注册错误闹钟
            if (startHour !in 0..23 || startMinute !in 0..59) continue
            val startTotalMinutes = startHour * 60 + startMinute

            // 找紧邻前一节课：同一时段可能有多门课，不能用 index-1
            val prevCourse = todayCourses.take(index).lastOrNull { prev ->
                isConsecutiveCourse(prev, course)
            }

            val triggerMinutes = if (prevCourse != null) {
                // 上一节下课时间无法解析时退回普通提前量，不能用 continue 吞掉本节提醒
                val prevEnd = getCourseEndTime(prevCourse, repository).toMinutes()
                val prevEndTotalMinutes = if (prevEnd == Int.MAX_VALUE) null else prevEnd

                val plainTrigger = startTotalMinutes - minutesBefore
                if (prevEndTotalMinutes == null) {
                    plainTrigger
                } else {
                    val breakMinutes = startTotalMinutes - prevEndTotalMinutes
                    if (breakMinutes < minutesBefore) {
                        // 课间短于提前量：改为上一节下课时立即提醒，避免落进上一节课中
                        maxOf(0, prevEndTotalMinutes)
                    } else {
                        plainTrigger
                    }
                }
            } else {
                startTotalMinutes - minutesBefore
            }

            val now = Calendar.getInstance()
            val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

            val alarmTime = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, triggerMinutes / 60)
                set(Calendar.MINUTE, triggerMinutes % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            if (currentMinutes >= triggerMinutes) {
                // 已过触发时间且未上课：立即补发，用统一 dedupId 去重
                logD(context, "schedulePre: immediate ${course.name} cur=$currentMinutes trigger=$triggerMinutes")
                if (currentMinutes < startTotalMinutes) {
                    val dedupId = "${course.name}|${course.getTimeDisplayText()}|$startTime"
                    val alreadySent = isPreClassSentRecently(dedupId) ||
                        (useIsland && hasIslandPreClassSentToday(dedupId))
                    if (!alreadySent) {
                        val startMillis = todayMillis(startHour, startMinute)
                        val endMillis = courseEndMillis(startTime, getCourseEndTime(course, repository))
                        sendPreClassNotification(
                            context, alarmManager, repository, course, startTime,
                            useIsland, startMillis, endMillis
                        )
                        logD(context, "schedulePre: immediate-SENT ${course.name}")
                    }
                }
                continue
            }
            logD(context, "schedulePre: alarm ${course.name} trigger=$triggerMinutes")

            val intent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra(EXTRA_REMINDER_TYPE, TYPE_PRE_CLASS)
                putExtra(EXTRA_COURSE_NAME, course.name)
                putExtra(EXTRA_COURSE_SECTION, course.getTimeDisplayText())
                // START_TIME 作为闹钟内的课程时间快照，回查失败时用它拼 dedupId
                putExtra(EXTRA_COURSE_START_TIME, startTime)
                putExtra(EXTRA_COURSE_ID, course.id)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                course.id.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            setCourseBoundaryAlarm(alarmManager, alarmTime.timeInMillis, pendingIntent)
            scheduledRcs.add(course.id.hashCode())
        }

        writeRcSet(KEY_PRE_CLASS_RCS, scheduledRcs)
    }

    private fun scheduleNextDayAlarm(
        context: Context,
        repository: CourseRepository,
        alarmManager: AlarmManager
    ) {
        if (!shouldScheduleNextDayReminder(repository)) return

        val hour = repository.getNextDayReminderHour()
        val minute = repository.getNextDayReminderMinute()

        val now = Calendar.getInstance()
        val alarmTime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DATE, 1)
            }
        }

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TYPE, TYPE_NEXT_DAY)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            99999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        setExactOrInexactAlarm(alarmManager, alarmTime.timeInMillis, pendingIntent)
    }

    private fun scheduleWidgetRefresh(context: Context, alarmManager: AlarmManager) {
        // 链式调度：每次触发后由 WidgetRefreshReceiver 注册下一次
        scheduleNextWidgetRefresh(context, alarmManager)
    }

    internal fun capRefreshAtMidnight(result: Long, now: Long, nextMidnight: Long): Long =
        maxOf(minOf(result, nextMidnight), now + 1_000L)

    // 有课进行中或临近上课时对齐下一分钟；否则取下次课程前或 30 分钟后
    fun computeNextWidgetRefreshTime(context: Context): Long {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val currentMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val repository = CourseRepository()
        val todayCourses = getTodayCourses()

        // 倒计时或岛激活时每分钟刷新，便于更新文案与对账补切
        val countdownPrefs = AppStorage.store("countdown_state")
        val hasActiveCountdown = countdownPrefs.getBoolean("active", false) ||
            IslandNotificationHelper.IslandState.isActiveAny(context)

        // 课中剩余分钟与进度按整分钟量化，只需对齐分钟边界，更密的轮询不会产生新值。
        val inClassEndMillis = if (IslandNotificationHelper.isInClassReminderEnabled(context)) {
            // 真实岛与测试岛互斥，取任一处于课中态的快照
            IslandNotificationHelper.IslandState.snapshot(context, testMode = false)
                ?.takeIf { it.switched && it.endMillis > now }?.endMillis
                ?: IslandNotificationHelper.IslandState.snapshot(context, testMode = true)
                    ?.takeIf { it.switched && it.endMillis > now }?.endMillis
        } else null

        // 课前提醒窗口内同样每分钟刷新，驱动补发与倒计时
        val minutesBefore = repository.getPreClassReminderMinutes()
        logD(context, "computeNext: courses=${todayCourses.size} countdown=$hasActiveCountdown inClassEnd=$inClassEndMillis")
        var hasActiveCourse = hasActiveCountdown
        var nextEventTime: Long? = null
        // 对齐上课瞬间，避免倒计时归零后等满一分钟才切换「已上课」
        var imminentStartMillis: Long? = null

        for (course in todayCourses) {
            val startTime = getCourseStartTime(course, repository)
            val endTime = getCourseEndTime(course, repository)
            if (startTime == null || endTime == null) continue

            val startParts = startTime.split(":")
            val endParts = endTime.split(":")
            if (startParts.size != 2 || endParts.size != 2) continue

            val startMin = (startParts[0].toIntOrNull() ?: 0) * 60 + (startParts[1].toIntOrNull() ?: 0)
            val endMin = (endParts[0].toIntOrNull() ?: 0) * 60 + (endParts[1].toIntOrNull() ?: 0)

            // 跨午夜课的 `startMin until endMin` 为空区间，需按跨日处理；0 点后的尾巴属于昨日课程
            if (CourseTimeSpan.isActiveAt(startMin, endMin, currentMinutes)) {
                hasActiveCourse = true
                break
            }

            val minutesToStart = startMin - currentMinutes
            if (minutesToStart in 0..minutesBefore) {
                hasActiveCourse = true
                imminentStartMillis = parseTimeToTodayMillis(startTime).takeIf { it > 0 }
                break
            }

            if (minutesToStart > 0) {
                val startCal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, startParts[0].toInt())
                    set(Calendar.MINUTE, startParts[1].toInt())
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (startCal.timeInMillis > now) {
                    if (nextEventTime == null || startCal.timeInMillis < nextEventTime) {
                        nextEventTime = startCal.timeInMillis
                    }
                }
            }
        }

        val result = if (inClassEndMillis != null) {
            // 统一对齐分钟边界，跨分钟时自然重算剩余时间与进度
            now + IslandNotificationHelper.msUntilNextMinuteBoundary(inClassEndMillis - now)
        } else if (hasActiveCourse) {
            val nextMinute = Calendar.getInstance().apply {
                add(Calendar.MINUTE, 1)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val start = imminentStartMillis
            if (start != null && start > now) minOf(nextMinute, start + 1_000L) else nextMinute
        } else if (nextEventTime != null) {
            // 下次课程前 5 分钟刷新，最迟 30 分钟，避免跨日检测延迟
            val earlyRefresh = nextEventTime - 5 * 60 * 1000L
            val maxRefresh = now + 30 * 60 * 1000L
            minOf(earlyRefresh, maxRefresh)
        } else {
            now + 30 * 60 * 1000L
        }
        // 收敛到 now+1s，避免过去时间导致立即触发连刷
        val nextMidnight = Calendar.getInstance().apply {
            add(Calendar.DATE, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val safe = capRefreshAtMidnight(result, now, nextMidnight)
        logD(context, "computeNext: active=$hasActiveCourse ret=$safe")
        return safe
    }

    // 刷新链不可降级为 setAndAllowWhileIdle，否则触发点漂移会累积。

    /**
     * 刷新链必须始终精确唤醒，不得降级为 setAndAllowWhileIdle。
     *
     * 链式调度一旦掺入非精确闹钟，触发点漂移会逐次累积，Doze 深处延迟可达数小时，
     * 导致跨日重调度与课前补发失效。
     */
    fun scheduleNextWidgetRefresh(context: Context, alarmManager: AlarmManager) {
        val intent = Intent(context, WidgetRefreshReceiver::class.java).apply {
            action = WidgetRefreshReceiver.ACTION_REFRESH_WIDGET
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            WIDGET_REFRESH_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)

        val triggerAt = computeNextWidgetRefreshTime(context)
        setExactOrInexactAlarm(alarmManager, triggerAt, pendingIntent)
    }

    // 仅按节次相邻判断，不区分上午/下午，否则跨段连堂识别不出
    private fun isConsecutiveCourse(prev: Course, current: Course): Boolean {
        return prev.endSection + 1 == current.startSection
    }

    /** 课程是否落在上课提醒节次范围内，规则见 [CourseTimeResolver.isInReminderSections]。 */
    internal fun isCourseInReminderSections(
        course: Course,
        repository: CourseRepository,
        startSection: Int,
        endSection: Int
    ): Boolean = CourseTimeResolver.isInReminderSections(course, repository, startSection, endSection)

    fun getCourseStartTime(course: Course, repository: CourseRepository): String? =
        CourseTimeResolver.getStartTime(course, repository)

    fun getCourseEndTime(course: Course, repository: CourseRepository): String? =
        CourseTimeResolver.getEndTime(course, repository)

    fun getLatestCourseEndTime(courses: List<Course>, repository: CourseRepository): String? =
        latestCourseEndTime(courses) { getCourseEndTime(it, repository) }

    internal fun latestCourseEndTime(
        courses: List<Course>,
        endTimeForCourse: (Course) -> String?,
    ): String? = courses.mapNotNull { course ->
        val rawTime = endTimeForCourse(course) ?: return@mapNotNull null
        val parts = rawTime.split(":")
        if (parts.size != 2) return@mapNotNull null
        val hour = parts[0].toIntOrNull() ?: return@mapNotNull null
        val minute = parts[1].toIntOrNull() ?: return@mapNotNull null
        if (hour !in 0..23 || minute !in 0..59) return@mapNotNull null
        (hour * 60 + minute) to rawTime
    }.maxByOrNull { it.first }?.second

    /** 某日课表解析委托给平台中立的 [DayScheduleResolver]。 */

    fun resolveDaySchedule(forTomorrow: Boolean): DayScheduleResolution {
        val today = todayLocalDate()
        return resolveDaySchedule(if (forTomorrow) today.plusDays(1) else today)
    }

    fun resolveDaySchedule(date: LocalDate): DayScheduleResolution =
        resolveDaySchedule(date, CourseRepository())

    /** 复用 repository 的当日课表解析，供多日期计算使用。 */
    fun resolveDaySchedule(
        date: LocalDate,
        repository: CourseRepository,
    ): DayScheduleResolution = resolveDaySchedule(date, repository, null)

    /** 带按年份缓存的节假日数据的当日课表解析，供多日期计算使用。 */
    fun resolveDaySchedule(
        date: LocalDate,
        repository: CourseRepository,
        holidayEntriesByYear: Map<Int, List<HolidayEntry>>?,
    ): DayScheduleResolution = DayScheduleResolver.resolveDaySchedule(
        // context 未被使用，保留签名以兼容既有调用方。
        date = date,
        repository = repository,
        holidayEntriesByYear = holidayEntriesByYear,
    )

    /** 节假日/调休数据变更后重排提醒并刷新已放置的小部件。 */
    fun onHolidayDataChanged(context: Context) {
        startReminderService(context)
        reconcileActiveCourseDisplay(context)
        ClassDndHelper.applyCurrentState(context)
        com.haooz.chedule.provider.TodayCoursesProvider.notifyScheduleChanged(context)
        WidgetUpdateCache.updateInstalledWidgets(context)
    }

    /**
     * 用当前课表回查正在展示的实况/岛：课程已不存在或时间地点变化则收起。
     *
     * 每次全量重排都会经过此处；仅靠闹钟失效不够，改时间后旧倒计时仍会走到旧的上课时刻。
     */
    private fun reconcileActiveCourseDisplay(context: Context) {
        val now = System.currentTimeMillis()
        val repository = CourseRepository()
        val countdownPrefs = AppStorage.store("countdown_state")
        val countdownStart = countdownPrefs.getLong("startMillis", 0L)
        val countdownEnd = countdownPrefs.getLong("endMillis", 0L)
        val countdownIsReal = !countdownPrefs.getBoolean("test_mode", false)
        if (countdownIsReal && countdownEnd > now && (countdownStart > 0L)) {
            val stillScheduled = isResolvedCourse(
                repository = repository,
                startMillis = countdownStart,
                endMillis = countdownEnd,
                courseName = countdownPrefs.getString("courseName", ""),
                classroom = countdownPrefs.getString("classroom", ""),
                section = countdownPrefs.getString("section", ""),
            )
            if (!stillScheduled) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel(LIVE_COUNTDOWN_ID)
                manager.cancel(LIVE_STARTED_ID)
                manager.cancel(LIVE_IN_CLASS_ID)
                countdownPrefs.edit {
                    putBoolean("active", false)
                    putBoolean("in_class_active", false)
                    remove("last_displayed_minutes")
                    remove("last_in_class_minutes")
                    remove("last_in_class_progress")
                }
            }
        }

        val islandState = IslandNotificationHelper.IslandState.snapshot(context, testMode = false)
        if (islandState != null && islandState.endMillis > now && !isResolvedCourse(
                repository = repository,
                startMillis = islandState.startMillis,
                endMillis = islandState.endMillis,
                courseName = islandState.courseName,
                classroom = islandState.classroom,
                section = islandState.section,
            )
        ) {
            IslandNotificationHelper.cancelIslandState(context, islandState.notificationId)
            IslandNotificationHelper.IslandState.clear(context, testMode = false)
        }
    }

    private fun isResolvedCourse(
        repository: CourseRepository,
        startMillis: Long,
        endMillis: Long,
        courseName: String,
        classroom: String,
        section: String,
    ): Boolean {
        val date = runCatching {
            localDateTimeAt(startMillis).date
        }.getOrNull() ?: return false
        val resolution = resolveDaySchedule(date, repository)
        return resolution.courses.any { course ->
            course.name == courseName &&
                course.classroom == classroom &&
                course.getTimeDisplayText() == section &&
                hasSameLocalMinute(getCourseStartTime(course, repository), startMillis) &&
                hasSameLocalMinute(getCourseEndTime(course, repository), endMillis)
        }
    }

    fun getTomorrowCourses(): List<Course> =
        resolveDaySchedule(forTomorrow = true).courses

    fun getTodayCourses(): List<Course> =
        resolveDaySchedule(forTomorrow = false).courses

    fun canPostPromotedNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return manager.canPostPromotedNotifications()
    }

    // 与超级岛同口径：剩余分钟向上取整，进度按已上课比例（0→100）
    private fun inClassRemainMinutes(endMillis: Long, now: Long): Int {
        val remainMs = endMillis - now
        if (remainMs <= 0L) return 0
        return ((remainMs + 59_999L) / 60_000L).toInt().coerceAtLeast(0)
    }

    private fun inClassProgressPercent(startMillis: Long, endMillis: Long, remainMinutes: Int): Int {
        val totalMs = endMillis - startMillis
        if (totalMs <= 0L) return 0
        val remainMs = remainMinutes * 60_000L
        val elapsedMs = (totalMs - remainMs).coerceIn(0L, totalMs)
        return ((elapsedMs * 100L) / totalMs).toInt().coerceIn(0, 100)
    }

    /** ColorOS（OPPO/realme/OnePlus）会偏移进度条标头，课中进度改用系统默认 tracker。 */
    private fun isColorOs(): Boolean {
        val manufacturer = Build.MANUFACTURER.lowercase(java.util.Locale.ROOT)
        val brand = Build.BRAND.lowercase(java.util.Locale.ROOT)
        val colorOsBrands = setOf("oppo", "realme", "oneplus")
        return manufacturer in colorOsBrands || brand in colorOsBrands || runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val get = clazz.getMethod("get", String::class.java)
            val rom = (get.invoke(null, "ro.build.version.oplusrom") as? String).orEmpty()
            rom.isNotBlank()
        }.getOrDefault(false)
    }

    /**
     * 原生实况课中进度：API 36+ 使用 ProgressStyle 并提升为 ongoing。
     * 仅在剩余分钟或进度变化时重推，下课后自动结束。
     */
    @SuppressLint("NewApi")
    fun showOrUpdateInClassLiveNotification(
        context: Context,
        courseName: String,
        classroom: String,
        endTime: String,
        startMillis: Long,
        endMillis: Long,
        testMode: Boolean = false
    ) {
        ensureNotificationChannels(context)
        val now = System.currentTimeMillis()
        if (endMillis <= now) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val inClassId = liveInClassId(testMode)
        val startedId = liveStartedId(testMode)
        val countdownId = liveCountdownId(testMode)

        val prefs = AppStorage.store("countdown_state")
        val wasInClass = prefs.getBoolean("in_class_active", false)
        val remainMin = inClassRemainMinutes(endMillis, now)
        val progress = inClassProgressPercent(startMillis, endMillis, remainMin)
        val lastMin = prefs.getInt("last_in_class_minutes", -1)
        val lastProgress = prefs.getInt("last_in_class_progress", -1)

        // 首次切入课中：收起倒计时与已上课，避免三态并存
        if (!wasInClass) {
            manager.cancel(countdownId)
            manager.cancel(startedId)
            // 清掉另一套（真实/测试）残留，避免双通道并存
            if (testMode) {
                manager.cancel(LIVE_COUNTDOWN_ID)
                manager.cancel(LIVE_STARTED_ID)
            } else {
                manager.cancel(LIVE_TEST_COUNTDOWN_ID)
                manager.cancel(LIVE_TEST_STARTED_ID)
            }
        } else if (remainMin == lastMin && progress == lastProgress) {
            // 同分钟无变化则不重推，避免岛/胶囊闪烁
            return
        }

        val contentIntent = PendingIntent.getActivity(
            context, courseName.hashCode(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val infoLine = if (endTime.isNotEmpty()) {
            AndroidNotifStr.infoWithRemaining(AndroidNotifStr.endsAt(endTime), remainMin)
        } else {
            AndroidNotifStr.infoRemaining(remainMin)
        }
        // 展开态地点跟随「通知精简」，课程名保持原文
        val shortClassroom = AppStorage.store("course_reminder_prefs").shortClassroom(classroom)
        val expandedText = if (shortClassroom.isBlank()) infoLine else "$infoLine\n$shortClassroom"
        val shortCriticalText = AndroidNotifStr.minutesShort(remainMin)

        // 课中只保留进度卡片，不挂动作按钮
        val notification = if (Build.VERSION.SDK_INT >= 36) {
            val builder = Notification.Builder(context, CHANNEL_LIVE_ID)
                .setSmallIcon(R.drawable.ic_notification_calendar)
                .setContentTitle(courseName)
                .setContentText(infoLine)
                .setStyle(Notification.BigTextStyle().bigText(expandedText))
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_PROGRESS)
                .setTimeoutAfter(endMillis - now)
            val progressStyle = Notification.ProgressStyle()
                .setProgressSegments(listOf(Notification.ProgressStyle.Segment(100)))
                .setProgress(progress)
            // ColorOS 会挤偏自定义标头，改用系统默认 tracker
            if (!isColorOs()) {
                progressStyle.setProgressTrackerIcon(
                    android.graphics.drawable.Icon.createWithResource(context, R.drawable.ic_live_dot)
                )
            }
            builder.setStyle(progressStyle)
            ignoreFailure { builder.setRequestPromotedOngoing(true) }
            ignoreFailure { builder.setShortCriticalText(shortCriticalText) }
            builder.build().apply {
                flags = flags or Notification.FLAG_ONLY_ALERT_ONCE
            }
        } else {
            // 低版本无 ProgressStyle：改用普通进度条并请求提升
            NotificationCompat.Builder(context, CHANNEL_LIVE_ID)
                .setSmallIcon(R.drawable.ic_notification_calendar)
                .setContentTitle(courseName)
                .setContentText(expandedText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(expandedText))
                .setProgress(100, progress, false)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setContentIntent(contentIntent)
                .setCategory(Notification.CATEGORY_PROGRESS)
                .setTimeoutAfter(endMillis - now)
                .setShortCriticalText(shortCriticalText)
                .setRequestPromotedOngoing(true)
                .build()
                .apply {
                    flags = flags or Notification.FLAG_ONLY_ALERT_ONCE
                }
        }

        manager.notify(inClassId, notification)
        prefs.edit {
            putBoolean("in_class_active", true)
            putInt("in_class_notification_id", inClassId)
            putInt("last_in_class_minutes", remainMin)
            putInt("last_in_class_progress", progress)
        }
    }

    private fun cancelInClassLiveNotification(
        context: Context,
        testMode: Boolean = false
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(liveInClassId(testMode))
        val prefs = AppStorage.store("countdown_state")
        prefs.edit {
            putBoolean("in_class_active", false)
            remove("last_in_class_minutes")
            remove("last_in_class_progress")
        }
    }

    /** 15 秒「已上课」实况；独立 ID，与倒计时和课中错开。 */
    private fun showStartedLiveNotification(
        context: Context,
        courseName: String,
        startTime: String,
        testMode: Boolean = false
    ) {
        ensureNotificationChannels(context)
        val startedIntent = PendingIntent.getActivity(
            context, courseName.hashCode(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val dndIntent = Intent(context, ClassDndToggleReceiver::class.java).apply {
            action = ClassDndToggleReceiver.ACTION_TOGGLE
        }
        val dndPendingIntent = PendingIntent.getBroadcast(
            context,
            courseName.hashCode() + 100,
            dndIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val bigText = buildString {
            if (startTime.isNotEmpty()) {
                append(startTime)
                append("｜")
            }
            append(AndroidNotifStr.classStartedNow())
        }
        val startedNotification = NotificationCompat.Builder(context, CHANNEL_LIVE_ID)
            .setSmallIcon(R.drawable.ic_notification_calendar)
            .setContentTitle(courseName)
            .setShortCriticalText(courseName)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(bigText)
            )
            .setOngoing(true)
            .setContentIntent(startedIntent)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setRequestPromotedOngoing(true)
            .addAction(R.drawable.ic_notification_calendar, AndroidNotifStr.viewSchedule(), startedIntent)
            .addAction(R.drawable.ic_notification_mute, AndroidNotifStr.dndAction(), dndPendingIntent)
            .setTimeoutAfter(15_000L)
            .build()
            .apply {
                flags = flags or Notification.FLAG_ONLY_ALERT_ONCE
            }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val startedNotificationId = liveStartedId(testMode)
        AppStorage.store("countdown_state")
            .edit { putInt("started_notification_id", startedNotificationId) }
        manager.notify(startedNotificationId, startedNotification)
    }

    private fun ensureNotificationChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val alertChannel = NotificationChannel(
            CHANNEL_REMINDER_ID,
            CHANNEL_REMINDER_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = AndroidNotifStr.channelReminder()
            setShowBadge(true)
        }
        val liveChannel = NotificationChannel(
            CHANNEL_LIVE_ID,
            CHANNEL_LIVE_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = AndroidNotifStr.channelLiveDesc()
            setShowBadge(true)
            enableLights(false)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            // 本频道承载倒计时/已上课/课中进度，需绕过勿扰才能在「上课勿扰」下可见。
            // 仅对 PRIORITY 档生效；完全勿扰（INTERRUPTION_FILTER_NONE）无法绕过。
            setBypassDnd(true)
        }
        manager.createNotificationChannel(alertChannel)
        manager.createNotificationChannel(liveChannel)
    }

    fun showReminderNotification(context: Context, id: Int, title: String, message: String) {
        ensureNotificationChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDER_ID)
            .setSmallIcon(R.drawable.ic_notification_calendar)
            .setContentTitle(title)
            .setContentText(message.replace("\n", " "))
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(id, notification)
    }

    /**
     * 构建课前倒计时通知。
     *
     * 普通通知档不申请实况；实况档才写 shortCriticalText 与 requestPromotedOngoing，
     * 二者是系统判定实况的开关。
     */
    private fun buildCountdownNotification(
        context: Context,
        courseName: String,
        classroom: String,
        startTime: String,
        endMillis: Long,
        minutesUntilStart: Int,
    ): Notification {
        // 缩略态显示模式：0=课程名称，1=上课地点，2=倒计时
        val reminderPrefs = AppStorage.store("course_reminder_prefs")
        val collapsedMode = reminderPrefs.getInt("live_right_mode", 0)
        val shortCriticalText = when (collapsedMode) {
            // 缩略态宽度有限，课程名与地点先按用户规则精简
            0 -> reminderPrefs.shortCourse(courseName).ifEmpty { courseName }
            1 -> reminderPrefs.shortClassroom(classroom).ifEmpty { courseName }
            2 -> AndroidNotifStr.minutesShort(minutesUntilStart)
            else -> reminderPrefs.shortCourse(courseName).ifEmpty { courseName }
        }

        val bigText = buildPreClassBigText(
            minutesUntilStart = minutesUntilStart,
            startTime = startTime,
            endTime = formatClock(endMillis),
            // 展开态地点跟随「通知精简」
            classroom = reminderPrefs.shortClassroom(classroom)
        )

        val contentIntent = PendingIntent.getActivity(
            context, courseName.hashCode(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dndIntent = Intent(context, ClassDndToggleReceiver::class.java).apply {
            action = ClassDndToggleReceiver.ACTION_TOGGLE
        }
        val dndPendingIntent = PendingIntent.getBroadcast(
            context,
            courseName.hashCode() + 100,
            dndIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val plain = CourseRepository().getNotificationStyle() == CourseRepository.STYLE_PLAIN
        val builder = NotificationCompat.Builder(context, CHANNEL_LIVE_ID)
            .setSmallIcon(R.drawable.ic_notification_calendar)
            .setContentTitle(courseName)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(bigText)
            )
            .setShowWhen(false)
            .setOngoing(!plain)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .setCategory(Notification.CATEGORY_REMINDER)
            .addAction(R.drawable.ic_notification_calendar, AndroidNotifStr.viewSchedule(), contentIntent)
            .addAction(R.drawable.ic_notification_mute, AndroidNotifStr.dndAction(), dndPendingIntent)
            .apply {
                val timeout = endMillis - System.currentTimeMillis()
                if (timeout > 0) setTimeoutAfter(timeout)
            }
        if (!plain) {
            builder.setShortCriticalText(shortCriticalText)
            builder.setRequestPromotedOngoing(true)
        }
        return builder
            .build()
            .apply {
                flags = flags or Notification.FLAG_ONLY_ALERT_ONCE
            }
    }

    fun showPreClassCountdownNotification(
        context: Context,
        courseName: String,
        classroom: String,
        section: String,
        startTime: String,
        startMillis: Long,
        endMillis: Long,
        testMode: Boolean = false,
        isCustomTime: Boolean = false
    ) {
        ensureNotificationChannels(context)

        val notificationId = liveCountdownId(testMode)
        // 向上取整，与系统倒计时剩余秒数一致
        val minutesUntilStart = ceilMinutesUntil(startMillis)
        val notification = buildCountdownNotification(
            context = context,
            courseName = courseName,
            classroom = classroom,
            startTime = startTime,
            endMillis = endMillis,
            minutesUntilStart = minutesUntilStart,
        )

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // 互斥：发真实课时清测试，反之亦然，避免双通道并存
        if (testMode) {
            manager.cancel(LIVE_COUNTDOWN_ID)
            manager.cancel(LIVE_STARTED_ID)
            manager.cancel(LIVE_IN_CLASS_ID)
        } else {
            manager.cancel(LIVE_TEST_COUNTDOWN_ID)
            manager.cancel(LIVE_TEST_STARTED_ID)
            manager.cancel(LIVE_TEST_IN_CLASS_ID)
        }
        // 一并收起本通道的课中/已上课卡片，避免连堂时两张卡并存。
        // 前提：课前提醒触发点被 clamp 在上一节下课及之后，此处收起的必是已下课的卡。
        manager.cancel(liveInClassId(testMode))
        manager.cancel(liveStartedId(testMode))
        manager.notify(notificationId, notification)

        // 倒计时状态供 WidgetRefreshReceiver 每分钟更新
        val prefs = AppStorage.store("countdown_state")
        prefs.edit {
            putBoolean("active", true)
            putBoolean("test_mode", testMode)
            putString("courseName", courseName)
            putString("classroom", classroom)
            putString("section", section)
            putString("startTime", startTime)
            putLong("startMillis", startMillis)
            putLong("endMillis", endMillis)
            putBoolean("custom_time", isCustomTime)
            putInt("notificationId", notificationId)
            putBoolean("in_class_active", false)
            remove("last_displayed_minutes")
            remove("last_in_class_minutes")
            remove("last_in_class_progress")
            remove("started_shown")
        }

        // 精确闹钟保证到点可靠切换
        val delay = startMillis - System.currentTimeMillis()
        if (delay > 0) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val triggerAt = startMillis + 100L
            val alarmIntent = Intent(context, CourseStartReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId,
                alarmIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setCourseBoundaryAlarm(alarmManager, triggerAt, pendingIntent)
        }

        // 启动 widget 刷新链，确保倒计时每分钟更新
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        scheduleNextWidgetRefresh(context, alarmManager)
    }

    /**
     * 测试实时活动：使用固定课程，不依赖真实课表，覆盖倒计时 / 已上课 / 课中进度全链路。
     */
    fun sendTestLiveNotification(context: Context) {
        val courseName = AndroidNotifStr.testCourseName()
        val classroom = AndroidNotifStr.testClassroom()
        val section = AndroidNotifStr.testSection()
        val startMillis = System.currentTimeMillis() + 70_000L
        val endMillis = startMillis + 120_000L
        val startTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(startMillis))
        showPreClassCountdownNotification(
            context = context,
            courseName = courseName,
            classroom = classroom,
            section = section,
            startTime = startTime,
            startMillis = startMillis,
            endMillis = endMillis,
            testMode = true
        )
        // 测试课同样走「上课开启、下课关闭」的勿扰链路
        ClassDndHelper.syncTestClassDndAlarms(context)
    }

    // 每分钟由 WidgetRefreshReceiver 驱动；同 ID 重复 notify 为无痕更新
    fun updateActiveCountdown(context: Context) {
        val prefs = AppStorage.store("countdown_state")
        if (!prefs.getBoolean("active", false)) return

        // 岛模式下不显示实况通知：收起残留实况，交由岛状态对账
        val repository = CourseRepository()
        if (repository.getIslandNotification() && IslandNotificationHelper.isIslandSupported(context)) {
            if (prefs.getBoolean("active", false)) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel(LIVE_COUNTDOWN_ID)
                manager.cancel(LIVE_STARTED_ID)
                manager.cancel(LIVE_IN_CLASS_ID)
                manager.cancel(LIVE_TEST_COUNTDOWN_ID)
                manager.cancel(LIVE_TEST_STARTED_ID)
                manager.cancel(LIVE_TEST_IN_CLASS_ID)
                prefs.edit {
                    putBoolean("active", false)
                    putBoolean("in_class_active", false)
                }
            }
            reconcileIslandCountdown(context)
            return
        }

        val testMode = prefs.getBoolean("test_mode", false)
        val startMillis = prefs.getLong("startMillis", 0L)
        val endMillis = prefs.getLong("endMillis", 0L)
        val notificationId = liveCountdownId(testMode)
        val courseName = prefs.getString("courseName", "")
        val classroom = prefs.getString("classroom", "")
        val startTime = prefs.getString("startTime", "")

        val now = System.currentTimeMillis()

        // 课程结束：取消通知并清状态
        if (endMillis in 1..now) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.cancel(liveCountdownId(testMode))
            manager.cancel(liveStartedId(testMode))
            cancelInClassLiveNotification(context, testMode)
            IslandNotificationHelper.cancelIslandState(context, ISLAND_NOTIFICATION_ID)
            prefs.edit { putBoolean("active", false) }
            return
        }

        // 到点：优先课中进度，否则发 15 秒「已上课」
        if (now >= startMillis) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val inClassOn = isInClassLiveEnabled() && endMillis > now
            val inClassNow = inClassOn && shouldShowInClassNow(startMillis, endMillis, now)

            if (inClassNow) {
                // 课中：保持 countdown_state active，挂到下课由每分钟刷新驱动
                if (!prefs.getBoolean("in_class_active", false)) {
                    manager.cancel(liveCountdownId(testMode))
                    IslandNotificationHelper.cancelIslandState(context, ISLAND_NOTIFICATION_ID)
                }
                val endTimeText = if (endMillis > 0L) {
                    java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                        .format(java.util.Date(endMillis))
                } else {
                    ""
                }
                showOrUpdateInClassLiveNotification(
                    context = context,
                    courseName = courseName,
                    classroom = classroom,
                    endTime = endTimeText,
                    startMillis = startMillis,
                    endMillis = endMillis,
                    testMode = testMode
                )
                return
            }

            if (inClassOn) {
                // 课中已开但未进入距下课窗口：不发「已上课」，收起失去意义的倒计时卡
                manager.cancel(liveCountdownId(testMode))
                IslandNotificationHelper.cancelIslandState(context, ISLAND_NOTIFICATION_ID)
                return
            }

            // 课中未开：到点闪一次「已上课」
            manager.cancel(liveCountdownId(testMode))
            IslandNotificationHelper.cancelIslandState(context, ISLAND_NOTIFICATION_ID)
            cancelInClassLiveNotification(context, testMode)
            prefs.edit { putBoolean("active", false) }
            showStartedLiveNotification(
                context = context,
                courseName = courseName,
                startTime = startTime,
                testMode = testMode
            )
            return
        }

        val minutesUntilStart = ceilMinutesUntil(startMillis, now)

        // 仅在分钟数变化时重建
        val lastDisplayedMinutes = prefs.getInt("last_displayed_minutes", -1)
        if (minutesUntilStart == lastDisplayedMinutes) return

        val notification = buildCountdownNotification(
            context = context,
            courseName = courseName,
            classroom = classroom,
            startTime = startTime,
            endMillis = endMillis,
            minutesUntilStart = minutesUntilStart,
        )

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, notification)

        prefs.edit { putInt("last_displayed_minutes", minutesUntilStart) }
    }

    // 立即补发课前提醒（含去重），调用方负责判断是否在提醒窗口内。
    // courseStartMillis 是岛倒计时、文案与切换闹钟的唯一真源。
    fun sendPreClassNotification(
        context: Context,
        alarmManager: AlarmManager,
        repository: CourseRepository,
        course: Course,
        startTime: String,
        useIsland: Boolean,
        courseStartMillis: Long,
        courseEndMillis: Long = 0L
    ) {
        // 校验通过后再记录去重，避免无效时间污染 60 分钟窗口
        if (courseStartMillis <= 0L) return
        val dedupId = "${course.name}|${course.getTimeDisplayText()}|$startTime"
        // 查重与记录需原子化：「查」与「记」之间的窗口会让闹钟与补跑线程同时命中而双发
        if (!claimPreClassSend(dedupId, useIsland)) {
            logD(context, "sendPreClass: ${course.name} already sent, skip")
            return
        }

        val safeEndMillis = courseEndMillis.coerceAtLeast(0L)
        val nowMs = System.currentTimeMillis()

        if (courseStartMillis <= nowMs) {
            // 连堂课间为 0 时触发点可能已过上课时刻：落「已上课」，超出宽限期则跳过
            val elapsed = nowMs - courseStartMillis
            if (elapsed > ISLAND_START_GRACE_MS) {
                NexioLog.d(TAG, "sendPreClass: ${course.name} started ${elapsed}ms ago, too late, skip")
                return
            }
            NexioLog.d(TAG, "sendPreClass: ${course.name} just started, show started state")
            if (useIsland) {
                IslandNotificationHelper.sendPreClassIslandNotification(
                    context = context,
                    courseName = course.name,
                    classroom = course.classroom,
                    section = course.getTimeDisplayText(),
                    startTime = startTime,
                    endTime = getCourseEndTime(course, repository),
                    teacher = course.teacher,
                    courseStartMillis = courseStartMillis,
                    courseEndMillis = safeEndMillis,
                    notificationId = ISLAND_NOTIFICATION_ID,
                    isCustomTime = course.hasValidCustomTime()
                )
            } else {
                showPreClassCountdownNotification(
                    context, course.name, course.classroom, course.getTimeDisplayText(),
                    startTime, courseStartMillis, safeEndMillis,
                    isCustomTime = course.hasValidCustomTime()
                )
                updateActiveCountdown(context)
            }
            return
        }

        if (useIsland) {
            val endTime = getCourseEndTime(course, repository)
            IslandNotificationHelper.sendPreClassIslandNotification(
                context = context,
                courseName = course.name,
                classroom = course.classroom,
                section = course.getTimeDisplayText(),
                startTime = startTime,
                endTime = endTime,
                teacher = course.teacher,
                courseStartMillis = courseStartMillis,
                courseEndMillis = safeEndMillis,
                notificationId = ISLAND_NOTIFICATION_ID,
                isCustomTime = course.hasValidCustomTime()
            )
            scheduleIslandExpandAlarm(
                context, alarmManager, course.name, course.classroom,
                course.getTimeDisplayText(), startTime, endTime, courseStartMillis,
                isCustomTime = course.hasValidCustomTime()
            )
        } else {
            showPreClassCountdownNotification(
                context, course.name, course.classroom, course.getTimeDisplayText(),
                startTime, courseStartMillis, safeEndMillis,
                isCustomTime = course.hasValidCustomTime()
            )
        }
    }

    // RC 由上课时刻的分钟数 mod 100000 派生，同一天不会撞号
    private fun expandRequestCode(courseStartMillis: Long): Int =
        ISLAND_EXPAND_RC_BASE +
            kotlin.math.abs((courseStartMillis / 60_000L % 100_000L).toInt())

    fun scheduleIslandExpandAlarm(
        context: Context,
        alarmManager: AlarmManager,
        courseName: String,
        classroom: String,
        section: String,
        startTime: String,
        endTime: String?,
        courseStartMillis: Long,
        notificationId: Int = ISLAND_NOTIFICATION_ID,
        isCustomTime: Boolean = false
    ) {
        val expandIntent = Intent(context, IslandExpandReceiver::class.java).apply {
            putExtra(IslandExpandReceiver.EXTRA_COURSE_NAME, courseName)
            putExtra(IslandExpandReceiver.EXTRA_CLASSROOM, classroom)
            putExtra(IslandExpandReceiver.EXTRA_SECTION, section)
            putExtra(IslandExpandReceiver.EXTRA_START_TIME, startTime)
            putExtra(IslandExpandReceiver.EXTRA_END_TIME, endTime ?: "")
            putExtra(IslandExpandReceiver.EXTRA_IS_CUSTOM_TIME, isCustomTime)
            // 必须与倒计时岛同 ID，「已上课」才能原地替换而非另起一个岛
            putExtra(IslandExpandReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(IslandExpandReceiver.EXTRA_COURSE_START_MILLIS, courseStartMillis)
        }
        val rc = expandRequestCode(courseStartMillis)
        val expandPending = PendingIntent.getBroadcast(
            context, rc, expandIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setCourseBoundaryAlarm(alarmManager, courseStartMillis, expandPending)
        addRc(KEY_EXPAND_RCS, rc)
    }

    // 每分钟对账：兜底闹钟丢失/Doze 延迟、岛残留与开关关闭后的清理。
    // 需同时扫描真实岛与测试岛。
    fun reconcileIslandCountdown(context: Context) {
        val repository = CourseRepository()
        val islandEnabled = repository.getIslandNotification() &&
            IslandNotificationHelper.isIslandSupported(context)

        if (!islandEnabled) {
            if (IslandNotificationHelper.IslandState.isActiveAny(context)) {
                IslandNotificationHelper.cancelIslandNotifications(context)
                IslandNotificationHelper.IslandState.clear(context)
                IslandNotificationHelper.IslandState.clear(context, testMode = true)
                NexioLog.d(TAG, "reconcileIsland: island disabled, dismissed")
            }
            return
        }

        reconcileIslandState(context, testMode = false)
        reconcileIslandState(context, testMode = true)
    }

    private fun reconcileIslandState(context: Context, testMode: Boolean) {
        val state = IslandNotificationHelper.IslandState.snapshot(context, testMode) ?: return
        val now = System.currentTimeMillis()

        val inClassEnabled = IslandNotificationHelper.isInClassReminderEnabled(context)
        // 课中开启时不按 15 秒「已上课」收起，对账只负责进课中、刷进度、下课收起
        val keepForInClass = inClassEnabled && state.endMillis > now
        val shouldShowInClass = keepForInClass &&
            shouldShowInClassNow(state.startMillis, state.endMillis, now)

        val expiredByEnd = state.endMillis in 1..now
        val expiredByShow = !inClassEnabled && state.switched &&
            now - state.switchedAt >= IslandNotificationHelper.ISLAND_STARTED_VISIBLE_MS
        // 已切「上课」但 end<=start：课中态进不去也不会命中 expiredByEnd，
        // 属无法收起的僵尸状态，宽限期后直接收起。
        val expiredByBrokenWindow = state.switched &&
            state.endMillis <= state.startMillis &&
            now - state.startMillis > ISLAND_START_GRACE_MS
        if (expiredByEnd || expiredByShow || expiredByBrokenWindow) {
            // 连带收起另一半（倒计时/已上课），避免残留岛停在 00:00
            IslandNotificationHelper.cancelIslandState(context, state.notificationId)
            IslandNotificationHelper.IslandState.clear(context, testMode)
            NexioLog.d(
                TAG,
                "reconcileIsland: dismissed test=$testMode end=$expiredByEnd " +
                    "show=$expiredByShow broken=$expiredByBrokenWindow"
            )
            return
        }

        // 到点但未切换（闹钟丢失或延迟）：立即补切
        if (!state.switched && now >= state.startMillis) {
            if (now - state.startMillis > ISLAND_LATE_TOLERANCE_MS) {
                // 隔夜或重启残留：不补发过期的「已上课」，直接收起
                IslandNotificationHelper.cancelIslandState(context, state.notificationId)
                IslandNotificationHelper.IslandState.clear(context, testMode)
                NexioLog.d(TAG, "reconcileIsland: stale state dismissed for ${state.courseName}")
                return
            }
            NexioLog.d(TAG, "reconcileIsland: late switch for ${state.courseName}")
            IslandNotificationHelper.onClassStart(
                context = context,
                courseName = state.courseName,
                classroom = state.classroom,
                section = state.section,
                startTime = state.startTime,
                endTime = state.endTime.ifEmpty { null },
                notificationId = state.notificationId,
                testMode = testMode,
                isCustomTime = state.isCustomTime
            )
            return
        }

        // 课中提醒：仅 [shouldShowInClassNow] 为真时切课中卡；已在课中无需重推。
        if (inClassEnabled && now >= state.startMillis) {
            val alreadyInClass = IslandNotificationHelper.isInClassNotificationId(state.notificationId)
            if (state.endMillis > now && !alreadyInClass && shouldShowInClass) {
                // 仅进窗后切课中，不能用 `|| end > now` 短路「距下课 N 分钟」
                IslandNotificationHelper.sendInClassIslandNotification(
                    context = context,
                    courseName = state.courseName,
                    classroom = state.classroom,
                    section = state.section,
                    startTime = state.startTime,
                    endTime = state.endTime,
                    notificationId = state.notificationId,
                    testMode = testMode,
                    isCustomTime = state.isCustomTime
                )
            }
            return
        }

        // 此处 shouldShowInClass 必为假：now ∈ [start, end) 的状态已在上一分支 return。
    }

    // 关闭提醒时清理实况与岛残留
    fun cancelAllReminderNotifications(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val countdownPrefs = AppStorage.store("countdown_state")
        manager.cancel(LIVE_COUNTDOWN_ID)
        manager.cancel(LIVE_STARTED_ID)
        manager.cancel(LIVE_IN_CLASS_ID)
        manager.cancel(LIVE_TEST_COUNTDOWN_ID)
        manager.cancel(LIVE_TEST_STARTED_ID)
        manager.cancel(LIVE_TEST_IN_CLASS_ID)
        countdownPrefs.edit {
            putBoolean("active", false)
            putBoolean("in_class_active", false)
            remove("test_mode")
            remove("last_in_class_minutes")
            remove("last_in_class_progress")
            // 清除残留的「上一分钟」，否则重新开启后首次 notify 会被判定为无变化而跳过
            remove("last_displayed_minutes")
            remove("started_shown")
        }
        IslandNotificationHelper.cancelIslandNotifications(context)
        IslandNotificationHelper.IslandState.clear(context)
        // 测试岛写入独立 PREF，需一并清理，否则关掉提醒后会被对账重新拉起
        IslandNotificationHelper.IslandState.clear(context, testMode = true)
    }

    // 每分钟兜底补发：窗口内且未发送的课立即补发
    fun checkPendingPreClassReminders(context: Context) {
        val repository = CourseRepository()
        if (!repository.getPreClassReminder()) {
            return
        }
        if (!isSemesterStarted(repository)) {
            return
        }

        // 复用 getTodayCourses，不再内联过滤逻辑
        val allCourses = getTodayCourses()
        // 与 schedulePreClassAlarms 一致：仅处理用户设定节次范围内的课
        val reminderStartSection = repository.getPreClassReminderStartSection()
        val reminderEndSection = repository.getPreClassReminderEndSection()
        val rangeLimited = reminderStartSection > 1 || reminderEndSection > 0
        val reminderIds = if (!rangeLimited) {
            emptySet()
        } else {
            allCourses
                .filter {
                    isCourseInReminderSections(it, repository, reminderStartSection, reminderEndSection)
                }
                .mapTo(mutableSetOf()) { it.id }
        }
        if (rangeLimited && reminderIds.isEmpty()) {
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val minutesBefore = repository.getPreClassReminderMinutes()
        val useIsland = repository.getIslandNotification() && IslandNotificationHelper.isIslandSupported(context)
        val now = Calendar.getInstance()
        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        for ((index, course) in allCourses.withIndex()) {
            // 范围外的课不发提醒，但仍参与「上一节」判定，见 [schedulePreClassAlarms]
            if (rangeLimited && course.id !in reminderIds) continue
            val startTime = getCourseStartTime(course, repository) ?: continue
            val startTotal = startTime.toMinutes()
            if (startTotal == Int.MAX_VALUE) continue

            // 连堂时窗口起点后移到上一节下课，与 [schedulePreClassAlarms] 一致
            var windowStart = startTotal - minutesBefore
            val prevCourse = allCourses.take(index).lastOrNull { isConsecutiveCourse(it, course) }
            if (prevCourse != null) {
                val prevEnd = getCourseEndTime(prevCourse, repository)?.toMinutes()
                if (prevEnd != null && prevEnd != Int.MAX_VALUE && startTotal - prevEnd < minutesBefore) {
                    windowStart = prevEnd
                }
            }
            val inWindow = currentMinutes in windowStart until startTotal
            val dedupId11 = "${course.name}|${course.getTimeDisplayText()}|$startTime"
            val dedupHit = isPreClassSentRecently(dedupId11)
            // 岛当天已发过则跳过，重发会重新弹出岛
            val islandHit = useIsland && hasIslandPreClassSentToday(dedupId11)
            if (!inWindow || dedupHit || islandHit) continue
            val startMillis = parseTimeToTodayMillis(startTime)
            val endMillis = courseEndMillis(startTime, getCourseEndTime(course, repository))
            sendPreClassNotification(
                context, alarmManager, repository, course, startTime,
                useIsland, startMillis, endMillis
            )
            logD(context, "checkPending: SENT ${course.name}")
        }
    }

    // 非法时间返回 Int.MAX_VALUE，排序时置于末尾
    private fun String?.toMinutes(): Int {
        if (this.isNullOrBlank()) return Int.MAX_VALUE
        val parts = this.split(":")
        if (parts.size != 2) return Int.MAX_VALUE
        val h = parts[0].toIntOrNull() ?: return Int.MAX_VALUE
        val m = parts[1].toIntOrNull() ?: return Int.MAX_VALUE
        // 非法时间不能折算成分钟数，否则会注册永远等不到的触发点
        if (h !in 0..23 || m !in 0..59) return Int.MAX_VALUE
        return h * 60 + m
    }
}
