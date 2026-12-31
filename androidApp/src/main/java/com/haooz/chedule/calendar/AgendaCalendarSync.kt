package com.haooz.chedule.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.haooz.chedule.data.model.AgendaItem
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.platform.synchronizedOn
import com.haooz.chedule.data.util.parseHmMinutes
import com.haooz.chedule.ui.activities.calendarLocation
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import java.time.ZoneId

/**
 * 日程 → 系统日历。
 *
 * 提醒不走本应用的闹钟，而是作为 `Reminders` 挂在日历事件上：日程保存即写事件，
 * 每次编辑先删后插（按 `CUSTOM_APP_URI = nexio://agenda/{id}` 认领），所以不存在「旧提醒残留」。
 *
 * 与 [CalendarScheduleSync] 共用日历选择逻辑，但归属标记分属 `nexio://class/` 与 `nexio://agenda/`
 * 两个前缀 —— 课表全量重写时按前缀删，不会连日程一起清掉。
 */
object AgendaCalendarSync {

    private const val TAG = "AgendaCalendarSync"

    private val PERMISSIONS = arrayOf(
        Manifest.permission.READ_CALENDAR,
        Manifest.permission.WRITE_CALENDAR,
    )

    /** 写日历是「读一遍旧行 → 删 → 插」，两条日程同时保存会互相插队，串行化兜住。 */
    private val lock = Any()

    fun hasPermission(context: Context): Boolean = missingPermissions(context).isEmpty()

    fun missingPermissions(context: Context): Array<String> =
        PERMISSIONS.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }.toTypedArray()

    /** 覆盖写入一条日程。没有权限或没有可写日历时静默返回（保存前已校验过权限）。 */
    fun upsert(context: Context, item: AgendaItem) {
        if (!hasPermission(context)) return
        synchronizedOn(lock) {
            val calendarId = CalendarScheduleSync.writableCalendarId(context) ?: return@synchronizedOn
            val times = eventTimes(item) ?: return@synchronizedOn
            val ownerUri = eventUri(item.id)
            deleteByUri(context, ownerUri)
            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, item.title)
                put(CalendarContract.Events.DESCRIPTION, item.note)
                val location = item.calendarLocation()
                if (location.isNotBlank()) {
                    put(CalendarContract.Events.EVENT_LOCATION, location)
                }
                put(CalendarContract.Events.DTSTART, times.first)
                put(CalendarContract.Events.DTEND, times.second)
                put(CalendarContract.Events.EVENT_TIMEZONE, ZoneId.systemDefault().id)
                put(CalendarContract.Events.HAS_ALARM, if (item.reminderMinutes != null) 1 else 0)
                // 重复日程只写一条带 RRULE 的事件，由日历应用展开每一次；逐条插会写爆日历且改一次要删一堆
                item.repeat?.let { rule ->
                    runCatching { LocalDate.parse(item.date) }.getOrNull()?.let { anchor ->
                        rule.toRrule(anchor)?.let { put(CalendarContract.Events.RRULE, it) }
                    }
                }
                put(CalendarContract.Events.CUSTOM_APP_PACKAGE, context.packageName)
                put(CalendarContract.Events.CUSTOM_APP_URI, ownerUri)
            }
            val row = runCatching {
                context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            }.getOrNull() ?: return@synchronizedOn
            val eventId = runCatching { ContentUris.parseId(row) }.getOrNull()
                ?: return@synchronizedOn
            item.reminderMinutes?.let { ensureReminder(context, eventId, it) }
        }
    }

    fun delete(context: Context, id: String) {
        if (!hasPermission(context)) return
        synchronizedOn(lock) { deleteByUri(context, eventUri(id)) }
    }

    /**
     * 清掉本应用写过的全部日程事件（`nexio://agenda/` 前缀）。
     *
     * 全量恢复前先清一次再逐条重写：备份里已不存在的旧日程，其事件与提醒不该继续留在日历里。
     * 只按归属前缀删，不会碰用户自己建的、或课表写入的事件。
     */
    fun clearAll(context: Context) {
        if (!hasPermission(context)) return
        synchronizedOn(lock) {
            runCatching {
                context.contentResolver.delete(
                    CalendarContract.Events.CONTENT_URI,
                    "${CalendarContract.Events.CUSTOM_APP_URI} LIKE ?",
                    arrayOf("nexio://agenda/%"),
                )
            }.onFailure { NexioLog.w(TAG, "clear failed: ${it.message}") }
        }
    }

    private fun eventUri(id: String): String = "nexio://agenda/$id"

    private fun deleteByUri(context: Context, ownerUri: String) {
        runCatching {
            context.contentResolver.delete(
                CalendarContract.Events.CONTENT_URI,
                "${CalendarContract.Events.CUSTOM_APP_URI} = ?",
                arrayOf(ownerUri),
            )
        }.onFailure { NexioLog.w(TAG, "delete failed: ${it.message}") }
    }

    /**
     * 补一条提醒。部分日历（只读订阅源、企业日历）拒写 `Reminders`，
     * 不能因为提醒失败就把整条日程判成没写进去 —— 事件本身已经在日历里了。
     */
    private fun ensureReminder(context: Context, eventId: Long, minutes: Int) {
        runCatching {
            context.contentResolver.insert(
                CalendarContract.Reminders.CONTENT_URI,
                ContentValues().apply {
                    put(CalendarContract.Reminders.EVENT_ID, eventId)
                    put(CalendarContract.Reminders.MINUTES, minutes)
                    put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
                },
            ) ?: return@runCatching
            // 事件行上的 HAS_ALARM 不跟着置 1，部分日历应用不显示这条提醒
            context.contentResolver.update(
                ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId),
                ContentValues().apply { put(CalendarContract.Events.HAS_ALARM, 1) },
                null,
                null,
            )
        }.onFailure { NexioLog.w(TAG, "reminder failed: ${it.message}") }
    }

    /**
     * 起止毫秒。结束不晚于开始按次日算，与时间轴上的跨午夜口径一致。
     *
     * 日期或时间解析不过返回 null（脏数据不写日历，别把事件落到错误的日子上）。
     */
    private fun eventTimes(item: AgendaItem): Pair<Long, Long>? {
        val date = runCatching { LocalDate.parse(item.date) }.getOrNull() ?: return null
        val startMinutes = parseHmMinutes(item.startTime) ?: return null
        val endMinutes = parseHmMinutes(item.endTime) ?: return null
        val duration = if (endMinutes <= startMinutes) 24 * 60 - startMinutes + endMinutes
        else endMinutes - startMinutes
        val start = java.time.LocalDateTime.of(
            date.year, date.month.number, date.day, startMinutes / 60, startMinutes % 60
        )
        val zone = ZoneId.systemDefault()
        return start.atZone(zone).toInstant().toEpochMilli() to
            start.plusMinutes(duration.toLong()).atZone(zone).toInstant().toEpochMilli()
    }
}
